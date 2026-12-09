package kz.lab.bank;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static kz.lab.bank.Money.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("regression")
class AccountTest {
    private Account account;

    @BeforeEach
    void setUp() {
        account = new Account("KZ1", "Aigerim", AccountType.CURRENT);
    }

    @Test
    @Tag("smoke")
    @DisplayName("New account starts with zero balance")
    void newAccountHasZeroBalance() {
        assertThat(account.getBalance()).isEqualByComparingTo("0");
        assertThat(account.isBlocked()).isFalse();
    }

    @Test
    @Tag("smoke")
    void depositIncreasesBalance() {
        account.deposit(of(1500));
        assertThat(account.getBalance()).isEqualByComparingTo("1500.00");
    }

    @Test
    @Tag("smoke")
    void withdrawDecreasesBalance() {
        account.deposit(of(1000));
        account.withdraw(of("250.50"));
        assertThat(account.getBalance()).isEqualByComparingTo("749.50");
    }

    @Test
    @Tag("smoke")
    void withdrawMoreThanBalanceIsRejected() {
        account.deposit(of(100));
        assertThatThrownBy(() -> account.withdraw(of("100.01")))
                .isInstanceOf(InsufficientFundsException.class);
        assertThat(account.getBalance()).isEqualByComparingTo("100");
    }

    @Test
    void withdrawWholeBalanceIsAllowed() {
        account.deposit(of(100));
        account.withdraw(of(100));
        assertThat(account.getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void negativeDepositIsRejected() {
        assertThatThrownBy(() -> account.deposit(of(-5))).isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void zeroDepositIsRejected() {
        assertThatThrownBy(() -> account.deposit(of(0))).isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void amountWithThreeDecimalsIsRejected() {
        assertThatThrownBy(() -> account.deposit(new java.math.BigDecimal("1.005")))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void blockedAccountRejectsOperations() {
        account.deposit(of(50));
        account.block();
        assertThatThrownBy(() -> account.deposit(of(1))).isInstanceOf(AccountBlockedException.class);
        assertThatThrownBy(() -> account.withdraw(of(1))).isInstanceOf(AccountBlockedException.class);
    }

    @Test
    void unblockRestoresOperations() {
        account.block();
        account.unblock();
        account.deposit(of(10));
        assertThat(account.getBalance()).isEqualByComparingTo("10");
    }

    @Test
    void ownerIsRequired() {
        assertThatThrownBy(() -> new Account("KZ2", "  ", AccountType.SAVINGS)).isInstanceOf(BankException.class);
    }
}
