package kz.lab.bank.ui;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;

import java.net.MalformedURLException;
import java.net.URI;
import java.time.Duration;

/**
 * Creates the WebDriver.
 * SELENIUM_GRID_URL set  -> RemoteWebDriver to the Grid / standalone server (pipeline);
 * not set                -> local Chrome in headless mode (student's computer).
 */
public final class DriverFactory {
    private DriverFactory() {
    }

    public static WebDriver create() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--window-size=1280,900", "--disable-gpu", "--no-sandbox");
        String grid = setting("SELENIUM_GRID_URL", "selenium.grid.url");
        WebDriver driver;
        if (grid != null && !grid.isBlank()) {
            try {
                driver = new RemoteWebDriver(URI.create(grid).toURL(), options);
            } catch (MalformedURLException e) {
                throw new IllegalStateException("Bad SELENIUM_GRID_URL: " + grid, e);
            }
        } else {
            driver = new ChromeDriver(options);
        }
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(2));
        return driver;
    }

    /** Environment variable first, then system property. */
    public static String setting(String env, String property) {
        String v = System.getenv(env);
        return (v == null || v.isBlank()) ? System.getProperty(property) : v;
    }
}
