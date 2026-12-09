package kz.lab.bank.ui;

import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Bank web UI")
@Feature("Account operations")
class BankUiTest extends BaseUiTest {

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Home page shows the open-account form")
    void homePageShowsOpenForm() {
        HomePage home = new HomePage(driver, baseUrl).open();
        assertThat(driver.getTitle()).isEqualTo("Bank");
        assertThat(home.heading()).isEqualTo("Open an account");
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Opened account has zero balance")
    void openAccountShowsZeroBalance() {
        AccountPage page = new HomePage(driver, baseUrl).open().openAccount("Aruzhan", "SAVINGS");
        assertThat(page.owner()).isEqualTo("Aruzhan");
        assertThat(page.balance()).isEqualTo("0.00");
        assertThat(page.status()).isEqualTo("ACTIVE");
        assertThat(page.message()).isEqualTo("Account opened");
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Deposit updates the balance")
    void depositUpdatesBalance() {
        AccountPage page = new HomePage(driver, baseUrl).open().openAccount("Bauyrzhan", "CURRENT");
        page.deposit("2500.50");
        assertThat(page.balance()).isEqualTo("2500.50");
        assertThat(page.messageClass()).isEqualTo("success");
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @Description("Withdrawing more than the balance shows a red error message and keeps the balance")
    @DisplayName("Withdraw over balance shows an error")
    void withdrawTooMuchShowsError() {
        AccountPage page = new HomePage(driver, baseUrl).open().openAccount("Gulnar", "CURRENT");
        page.deposit("100");
        page.withdraw("500");
        assertThat(page.messageClass()).isEqualTo("error");
        assertThat(page.message()).contains("Insufficient funds");
        assertThat(page.balance()).isEqualTo("100.00");
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Transfer charges the fee and shows it")
    void transferShowsFee() {
        String target = new HomePage(driver, baseUrl).open().openAccount("Nurlan", "CURRENT").accountId();
        AccountPage page = new HomePage(driver, baseUrl).open().openAccount("Madina", "CURRENT");
        page.deposit("50000");
        page.transfer(target, "30000");
        assertThat(page.message()).isEqualTo("Transfer done. Fee 150.00");
        assertThat(page.balance()).isEqualTo("19850.00");
    }
}
