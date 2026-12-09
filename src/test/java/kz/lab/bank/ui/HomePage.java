package kz.lab.bank.ui;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.Select;

/** Page object for "/". */
public class HomePage {
    private final WebDriver driver;
    private final String baseUrl;

    public HomePage(WebDriver driver, String baseUrl) {
        this.driver = driver;
        this.baseUrl = baseUrl;
    }

    @Step("Open home page")
    public HomePage open() {
        driver.get(baseUrl + "/");
        return this;
    }

    @Step("Open {type} account for {owner}")
    public AccountPage openAccount(String owner, String type) {
        driver.findElement(By.id("owner")).sendKeys(owner);
        new Select(driver.findElement(By.id("type"))).selectByValue(type);
        Pages.clickAndWaitForReload(driver, By.id("open-btn"));
        return new AccountPage(driver);
    }

    public String heading() {
        return driver.findElement(By.tagName("h1")).getText();
    }
}
