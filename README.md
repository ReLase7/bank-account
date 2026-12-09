# Bank Account — Зертханалық жұмыс №15 (10-нұсқа)

Jenkins CI/CD құбырында регрессиялық тесттерді автоматты іске қосу. Орта **Docker-сіз** жұмыс істейді:
Jenkins `jenkins.war` арқылы, SonarQube zip дистрибутивінен, ал Selenium `selenium-server.jar standalone` арқылы іске қосылады.
Әкімші құқығы да, компьютерді қайта жүктеу де керек емес.

## 10-нұсқа параметрлері

| Параметр | Мәні | Қай жерде |
|---|---|---|
| Түнгі толық регрессия | күн сайын 02:00–02:59 | `Jenkinsfile` → `cron('H 2 * * *')` |
| Құбыр уақытының шегі | 30 мин | `options { timeout(time: 30, unit: 'MINUTES') }` |
| Сақталатын жинақтар | 20 | `buildDiscarder(logRotator(numToKeepStr: '20'))` |
| Қайта іске қосу саны | 2 | `pom.xml` → `rerun.count` (Surefire/Failsafe `rerunFailingTestsCount`) |
| Приоритеттеу критерийі | ақау табу тарихы | `src/test/java/kz/lab/bank/prio`, `experiments/apfd` |

## Жоба

- `kz.lab.bank` — бизнес-логика: шот, аудару (комиссия 0,5%, ең көбі 1 500), айлық пайыз (10/12/14%), күндік лимит.
- `kz.lab.bank.web.BankWebApp` — JDK HttpServer негізіндегі шағын веб-интерфейс (`mvn exec:java`, порт 8081).

## Тест жиынтықтары

| Жиынтық | Белгі | Іске қосу | Плагин |
|---|---|---|---|
| Smoke (11 тест, < 5 с) | `@Tag("smoke")` | `mvn -Psmoke test` | Surefire |
| Регрессия: бірлік тесттер | `@Tag("regression")` | `mvn -Pregression verify` | Surefire |
| Регрессия: интеграциялық тесттер | `*IT.java` | (сол команда) | Failsafe |
| UI (Selenium + Allure) | `@Tag("ui")`, `*UiTest` | `mvn -Pui test` | Surefire |
| Толық | бәрі | `mvn -Pfull verify` | — |

UI тесттері `SELENIUM_GRID_URL` берілсе `RemoteWebDriver` арқылы Grid-ке қосылады, берілмесе жергілікті headless Chrome-ды іске қосады.
`APP_URL` берілмесе, қосымшаны тесттің өзі бос портта іске қосады.

## Құбыр (Jenkinsfile)

Checkout → Build → Smoke → Regression → Quality (SonarQube + сапа шлюзі) → Nightly (UI ∥ PIT).

## Эксперименттер

| Бума | Кезең | Мазмұны |
|---|---|---|
| `experiments/regressions` | 6 | 1) бизнес-логикадағы ақау, 2) тек UI-да көрінетін ақау, 3) сапалық регрессия |
| `experiments/flaky` | 7 | тұрақсыз тест (кездейсоқ дерек) және оны түзету (бекітілген seed) |
| `experiments/faults` | 8 | APFD үшін 5 ақау |
| `experiments/apfd` | 8 | «тест – ақау» матрицасы және APFD есептеу (`run-matrix.ps1`, `Apfd.java`) |

Регрессияны енгізу және жою:

```powershell
git apply experiments/regressions/1-business-logic.patch; git commit -am "regression 1"; git push
git apply -R experiments/regressions/1-business-logic.patch; git commit -am "fix regression 1"; git push
```
