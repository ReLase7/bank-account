package kz.lab.bank.ui;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/** Explicit waits instead of Thread.sleep(): a typical cause of flaky UI tests. */
final class Pages {
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private Pages() {
    }

    /** Clicks a submit button and waits until the old page is replaced by the new one. */
    static void clickAndWaitForReload(WebDriver driver, By button) {
        WebElement oldPage = driver.findElement(By.tagName("html"));
        driver.findElement(button).click();
        WebDriverWait wait = new WebDriverWait(driver, TIMEOUT);
        wait.until(ExpectedConditions.stalenessOf(oldPage));
        wait.until(d -> "complete".equals(((org.openqa.selenium.JavascriptExecutor) d)
                .executeScript("return document.readyState")));
    }
}
