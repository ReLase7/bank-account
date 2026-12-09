package kz.lab.bank;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;

import static kz.lab.bank.Money.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Integration test: real repository, fee/interest calculators and limit policy working together. */
@Tag("regression")
class AccountServiceIT {
    private final AccountService service =
            new AccountService(new InMemoryAccountRepository(), Clock.systemUTC());

    @Test
    void fullCustomerScenario() {
        Account salary = service.open("Erlan", AccountType.CURRENT);
        Account deposit = service.open("Erlan", AccountType.SAVINGS);
        Account landlord = service.open("Saule", AccountType.CURRENT);

        service.deposit(salary.getId(), of(450_000));
        BigDecimal rentFee = service.transfer(salary.getId(), landlord.getId(), of(150_000));
        BigDecimal ownFee = service.transfer(salary.getId(), deposit.getId(), of(200_000));
        BigDecimal interest = service.applyMonthlyInterest();

        assertThat(rentFee).isEqualByComparingTo("750.00");
        assertThat(ownFee).isEqualByComparingTo("0");
        assertThat(salary.getBalance()).isEqualByComparingTo("99250.00");
        assertThat(landlord.getBalance()).isEqualByComparingTo("150000.00");
        assertThat(interest).isEqualByComparingTo("2000.00");
        assertThat(deposit.getBalance()).isEqualByComparingTo("202000.00");
        assertThat(service.all()).hasSize(3);
    }

    @Test
    void moneyIsConservedAcrossManyTransfers() {
        Account a = service.open("A", AccountType.CURRENT);
        Account b = service.open("B", AccountType.CURRENT);
        service.deposit(a.getId(), of(10_000));
        for (int i = 0; i < 50; i++) {
            service.transfer(a.getId(), b.getId(), of(100));
            service.transfer(b.getId(), a.getId(), of(50));
        }
        assertThat(a.getBalance().add(b.getBalance())).isEqualByComparingTo("10000");
        assertThat(b.getBalance()).isEqualByComparingTo("2500");
    }

    @Test
    void dailyLimitCoversWithdrawalsAndTransfersTogether() {
        Account a = service.open("A", AccountType.CURRENT);
        Account b = service.open("B", AccountType.CURRENT);
        service.deposit(a.getId(), of(900_000));
        service.withdraw(a.getId(), of(300_000));
        service.transfer(a.getId(), b.getId(), of(150_000));
        assertThatThrownBy(() -> service.transfer(a.getId(), b.getId(), of(60_000)))
                .isInstanceOf(LimitExceededException.class);
        assertThat(service.remainingDailyLimit(a.getId())).isEqualByComparingTo("50000");
    }
}
