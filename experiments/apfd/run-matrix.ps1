# Stage 8: builds the "test - fault" matrix and computes APFD.
# Every fault (experiments/faults/*.patch) is applied separately, the 10 selected
# regression tests are run, failed tests are recorded, then the fault is reverted.
#   powershell -ExecutionPolicy Bypass -File experiments\apfd\run-matrix.ps1
$ErrorActionPreference = 'Continue'   # native tools write to stderr; exit codes are checked instead
$Project = Resolve-Path (Join-Path $PSScriptRoot '..\..')
Set-Location $Project
$Out = Join-Path $PSScriptRoot 'results'
New-Item -ItemType Directory -Force $Out | Out-Null

# 10 regression tests in their ORIGINAL order (Class#method)
$Tests = Get-Content (Join-Path $PSScriptRoot 'tests.txt') | Where-Object { $_ -and -not $_.StartsWith('#') }
$Faults = Get-ChildItem (Join-Path $Project 'experiments\faults') -Filter '*.patch' | Sort-Object Name

# Surefire filter: Class#m1+m2,Class2#m3
$filter = ($Tests | Group-Object { $_.Split('#')[0] } | ForEach-Object {
  $_.Name + '#' + (($_.Group | ForEach-Object { $_.Split('#')[1] }) -join '+')
}) -join ','

function Get-FailedTests {
  $failed = @{}
  foreach ($f in Get-ChildItem 'target\surefire-reports' -Filter 'TEST-*.xml') {
    [xml]$x = Get-Content $f.FullName -Raw
    foreach ($tc in $x.testsuite.testcase) {
      if ($tc.failure -or $tc.error -or $tc.rerunFailure -or $tc.rerunError -or $tc.flakyFailure) {
        $cls = $tc.classname.Split('.')[-1]
        $m = ($tc.name -split '[\(\[\s]')[0]
        $failed["$cls#$m"] = $true
      }
    }
  }
  $failed
}

$matrix = [ordered]@{}
foreach ($t in $Tests) { $matrix[$t] = @() }

& mvn -B -ntp -q test-compile
foreach ($fault in $Faults) {
  Write-Host "=== $($fault.BaseName)"
  & git apply $fault.FullName
  if ($LASTEXITCODE -ne 0) { throw "cannot apply $($fault.Name)" }
  try {
    & mvn -B -ntp -q compile 2>&1 | Out-Null
    Remove-Item 'target\surefire-reports' -Recurse -ErrorAction SilentlyContinue
    & mvn -B -ntp -q surefire:test "-Dtest=$filter" '-Drerun.count=0' '-Djacoco.skip=true' '-Dsurefire.failIfNoSpecifiedTests=false' 2>&1 | Out-Null
    $failed = Get-FailedTests
  } finally {
    & git apply -R $fault.FullName
    & mvn -B -ntp -q compile 2>&1 | Out-Null
  }
  foreach ($t in $Tests) { $matrix[$t] += $(if ($failed.ContainsKey($t)) { 1 } else { 0 }) }
  Write-Host ("  detected by: " + (($failed.Keys | Where-Object { $matrix.Contains($_) }) -join ', '))
}

$ids = $Faults | ForEach-Object { $_.BaseName.Split('-')[0] }
$csv = @('test,' + ($ids -join ','))
foreach ($t in $Tests) { $csv += "$t," + ($matrix[$t] -join ',') }
$csv | Set-Content -Encoding ascii (Join-Path $Out 'matrix.csv')

# Fault-detection history from PIT (run it if there is no report yet)
$pit = Join-Path $Project 'target\pit-reports\mutations.xml'
if (-not (Test-Path $pit)) { & mvn -B -ntp -q org.pitest:pitest-maven:mutationCoverage }
& java (Join-Path $PSScriptRoot 'Apfd.java') (Join-Path $Out 'matrix.csv') $pit $Out
Copy-Item (Join-Path $Out 'fault-history.properties') 'src\test\resources\fault-history.properties' -Force
Write-Host "Report: $Out\apfd-report.md"
