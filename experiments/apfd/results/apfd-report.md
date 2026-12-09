# APFD (variant 10 - fault-detection history)

n = 10 tests, m = 5 faults

APFD = 1 - (TF1 + ... + TFm) / (n*m) + 1/(2n)

## Test - fault matrix (original order)

| # | Test | PIT kills | F1 | F2 | F3 | F4 | F5 |
|---|---|---|---|---|---|---|---|
| T1 | AccountTest#depositIncreasesBalance | 10 |   |   |   |   |   |
| T2 | AccountTest#withdrawWholeBalanceIsAllowed | 12 |   |   | X |   |   |
| T3 | AccountTest#withdrawMoreThanBalanceIsRejected | 13 |   |   |   |   |   |
| T4 | FeeCalculatorTest#smallTransferIsFree | 8 |   |   |   |   |   |
| T5 | FeeCalculatorTest#feeIsHalfPercentFromThreshold | 10 | X |   |   |   |   |
| T6 | FeeCalculatorTest#feeIsCappedAtMaximum | 9 |   | X |   |   |   |
| T7 | InterestCalculatorTest#secondTierGetsTwelvePercent | 17 |   |   |   |   |   |
| T8 | DailyLimitPolicyTest#limitResetsOnNextDay | 8 |   |   |   |   | X |
| T9 | AccountServiceTest#transferNeedsMoneyForFeeToo | 22 | X |   |   | X |   |
| T10 | AccountServiceTest#transferMovesMoneyAndChargesFee | 27 |   |   |   | X |   |

## 1) Original order

Order: AccountTest#depositIncreasesBalance, AccountTest#withdrawWholeBalanceIsAllowed, AccountTest#withdrawMoreThanBalanceIsRejected, FeeCalculatorTest#smallTransferIsFree, FeeCalculatorTest#feeIsHalfPercentFromThreshold, FeeCalculatorTest#feeIsCappedAtMaximum, InterestCalculatorTest#secondTierGetsTwelvePercent, DailyLimitPolicyTest#limitResetsOnNextDay, AccountServiceTest#transferNeedsMoneyForFeeToo, AccountServiceTest#transferMovesMoneyAndChargesFee

TF(F1) = 5; TF(F2) = 6; TF(F3) = 2; TF(F4) = 9; TF(F5) = 8; 

APFD = 1 - (5 + 6 + 2 + 9 + 8) / (10*5) + 1/(2*10) = 1 - 30/50 + 0.0500 = **0.4500**

## 2.1) Random order (seed 1)

Order: InterestCalculatorTest#secondTierGetsTwelvePercent, AccountServiceTest#transferMovesMoneyAndChargesFee, DailyLimitPolicyTest#limitResetsOnNextDay, AccountServiceTest#transferNeedsMoneyForFeeToo, FeeCalculatorTest#feeIsHalfPercentFromThreshold, AccountTest#withdrawMoreThanBalanceIsRejected, AccountTest#depositIncreasesBalance, FeeCalculatorTest#smallTransferIsFree, AccountTest#withdrawWholeBalanceIsAllowed, FeeCalculatorTest#feeIsCappedAtMaximum

TF(F1) = 4; TF(F2) = 10; TF(F3) = 9; TF(F4) = 2; TF(F5) = 3; 

APFD = 1 - (4 + 10 + 9 + 2 + 3) / (10*5) + 1/(2*10) = 1 - 28/50 + 0.0500 = **0.4900**

## 2.2) Random order (seed 2)

Order: AccountTest#withdrawMoreThanBalanceIsRejected, AccountTest#withdrawWholeBalanceIsAllowed, AccountServiceTest#transferMovesMoneyAndChargesFee, FeeCalculatorTest#feeIsCappedAtMaximum, AccountTest#depositIncreasesBalance, FeeCalculatorTest#smallTransferIsFree, FeeCalculatorTest#feeIsHalfPercentFromThreshold, DailyLimitPolicyTest#limitResetsOnNextDay, InterestCalculatorTest#secondTierGetsTwelvePercent, AccountServiceTest#transferNeedsMoneyForFeeToo

TF(F1) = 7; TF(F2) = 4; TF(F3) = 2; TF(F4) = 3; TF(F5) = 8; 

APFD = 1 - (7 + 4 + 2 + 3 + 8) / (10*5) + 1/(2*10) = 1 - 24/50 + 0.0500 = **0.5700**

## 2.3) Random order (seed 3)

Order: InterestCalculatorTest#secondTierGetsTwelvePercent, FeeCalculatorTest#feeIsCappedAtMaximum, AccountTest#withdrawWholeBalanceIsAllowed, FeeCalculatorTest#smallTransferIsFree, AccountServiceTest#transferNeedsMoneyForFeeToo, DailyLimitPolicyTest#limitResetsOnNextDay, AccountServiceTest#transferMovesMoneyAndChargesFee, AccountTest#depositIncreasesBalance, AccountTest#withdrawMoreThanBalanceIsRejected, FeeCalculatorTest#feeIsHalfPercentFromThreshold

TF(F1) = 5; TF(F2) = 2; TF(F3) = 3; TF(F4) = 5; TF(F5) = 6; 

APFD = 1 - (5 + 2 + 3 + 5 + 6) / (10*5) + 1/(2*10) = 1 - 21/50 + 0.0500 = **0.6300**

Average of random orders: APFD = 0.5633

## 3) Prioritised by fault-detection history (PIT kills, descending)

Order: AccountServiceTest#transferMovesMoneyAndChargesFee, AccountServiceTest#transferNeedsMoneyForFeeToo, InterestCalculatorTest#secondTierGetsTwelvePercent, AccountTest#withdrawMoreThanBalanceIsRejected, AccountTest#withdrawWholeBalanceIsAllowed, AccountTest#depositIncreasesBalance, FeeCalculatorTest#feeIsHalfPercentFromThreshold, FeeCalculatorTest#feeIsCappedAtMaximum, FeeCalculatorTest#smallTransferIsFree, DailyLimitPolicyTest#limitResetsOnNextDay

TF(F1) = 2; TF(F2) = 8; TF(F3) = 5; TF(F4) = 1; TF(F5) = 10; 

APFD = 1 - (2 + 8 + 5 + 1 + 10) / (10*5) + 1/(2*10) = 1 - 26/50 + 0.0500 = **0.5300**

## Summary

| Order | APFD |
|---|---|
| Original | 0.4500 |
| Random (avg of 3) | 0.5633 |
| Prioritised | 0.5300 |
