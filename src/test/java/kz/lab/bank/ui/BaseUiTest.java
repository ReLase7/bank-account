package kz.lab.bank.ui;

import kz.lab.bank.AccountService;
import kz.lab.bank.InMemoryAccountRepository;
import kz.lab.bank.web.BankWebApp;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openqa.selenium.WebDriver;

import java.time.Clock;

/**
 * Base class of UI tests.
 * APP_URL set     -> tests use an already running application;
 * APP_URL not set -> the application is started in-process on a free port.
 */
@Tag("ui")
@ExtendWith(ScreenshotOnFailure.class)
public abstract class BaseUiTest {
    private static BankWebApp app;
    protected static String baseUrl;
    protected WebDriver driver;

    @BeforeAll
    static void startApp() throws Exception {
        String configured = DriverFactory.setting("APP_URL", "app.url");
        if (configured != null && !configured.isBlank()) {
            baseUrl = configured.replaceAll("/+$", "");
            return;
        }
        app = new BankWebApp(new AccountService(new InMemoryAccountRepository(), Clock.systemDefaultZone()));
        app.start(0);
        baseUrl = "http://localhost:" + app.port();
    }

    @AfterAll
    static void stopApp() {
        if (app != null) {
            app.stop();
            app = null;
        }
    }

    @BeforeEach
    void openBrowser() {
        driver = DriverFactory.create();
    }

    @AfterEach
    void closeBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }
}
