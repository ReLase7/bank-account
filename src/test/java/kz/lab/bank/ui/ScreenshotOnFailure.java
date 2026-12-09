package kz.lab.bank.ui;

import io.qameta.allure.Allure;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import java.io.ByteArrayInputStream;

/**
 * Attaches a screenshot and the page source to the Allure report when a UI test fails.
 * AfterTestExecutionCallback runs before @AfterEach, so the browser is still open.
 */
public class ScreenshotOnFailure implements AfterTestExecutionCallback {
    @Override
    public void afterTestExecution(ExtensionContext context) {
        if (context.getExecutionException().isEmpty()) {
            return;
        }
        context.getTestInstance()
                .filter(BaseUiTest.class::isInstance)
                .map(t -> ((BaseUiTest) t).driver)
                .ifPresent(ScreenshotOnFailure::attach);
    }

    private static void attach(WebDriver driver) {
        if (driver instanceof TakesScreenshot ts) {
            Allure.addAttachment("screenshot", "image/png",
                    new ByteArrayInputStream(ts.getScreenshotAs(OutputType.BYTES)), ".png");
        }
        Allure.addAttachment("page source", "text/html", driver.getPageSource(), ".html");
    }
}
