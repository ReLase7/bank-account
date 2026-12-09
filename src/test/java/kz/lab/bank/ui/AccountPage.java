package kz.lab.bank.ui;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Page object for "/account?id=...". */
public class AccountPage {
    private final WebDriver driver;

    public AccountPage(WebDriver driver) {
        this.driver = driver;
    }

    public String accountId() {
        return driver.findElement(By.id("account-id")).getText();
    }

    public String owner() {
        return driver.findElement(By.id("owner-name")).getText();
    }

    public String balance() {
        return driver.findElement(By.id("balance")).getText();
    }

    public String status() {
        return driver.findElement(By.id("status")).getText();
    }

    public String message() {
        return driver.findElement(By.id("message")).getText();
    }

    public String messageClass() {
        return driver.findElement(By.id("message")).getAttribute("class");
    }

    @Step("Deposit {amount}")
    public AccountPage deposit(String amount) {
        return submit("deposit", amount);
    }

    @Step("Withdraw {amount}")
    public AccountPage withdraw(String amount) {
        return submit("withdraw", amount);
    }

    @Step("Transfer {amount} to {to}")
    public AccountPage transfer(String to, String amount) {
        driver.findElement(By.id("transfer-to")).sendKeys(to);
        return submit("transfer", amount);
    }

    private AccountPage submit(String action, String amount) {
        driver.findElement(By.id(action + "-amount")).sendKeys(amount);
        Pages.clickAndWaitForReload(driver, By.id(action + "-btn"));
        return this;
    }
}
