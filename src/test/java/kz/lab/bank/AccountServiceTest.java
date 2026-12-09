package kz.lab.bank;

import kz.lab.bank.support.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static kz.lab.bank.Money.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("regression")
class AccountServiceTest {
    private AccountService service;
    private Account alice;
    private Account bob;

    @BeforeEach
    void setUp() {
        service = new AccountService(new InMemoryAccountRepository(),
                new MutableClock(Instant.parse("2026-12-09T09:00:00Z")));
        alice = service.open("Alice", AccountType.CURRENT);
        bob = service.open("Bob", AccountType.CURRENT);
    }

    @Test
    @Tag("smoke")
    void openedAccountsGetUniqueIds() {
        assertThat(alice.getId()).startsWith("KZ").isNotEqualTo(bob.getId());
        assertThat(service.get(alice.getId())).isSameAs(alice);
    }

    @Test
    @Tag("smoke")
    void depositThroughServiceUpdatesBalance() {
        assertThat(service.deposit(alice.getId(), of(700))).isEqualByComparingTo("700");
    }

    @Test
    @Tag("smoke")
    void transferMovesMoneyAndChargesFee() {
        service.deposit(alice.getId(), of(50_000));
        BigDecimalAssert fee = new BigDecimalAssert(service.transfer(alice.getId(), bob.getId(), of(30_000)));
        fee.is("150.00");
        assertThat(alice.getBalance()).isEqualByComparingTo("19850.00");
        assertThat(bob.getBalance()).isEqualByComparingTo("30000.00");
    }

    @Test
    void transferNeedsMoneyForFeeToo() {
        service.deposit(alice.getId(), of(20_000));
        assertThatThrownBy(() -> service.transfer(alice.getId(), bob.getId(), of(20_000)))
                .isInstanceOf(InsufficientFundsException.class);
        assertThat(alice.getBalance()).isEqualByComparingTo("20000");
        assertThat(bob.getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void transferBetweenOwnAccountsIsFree() {
        Account aliceSavings = service.open("alice", AccountType.SAVINGS);
        service.deposit(alice.getId(), of(100_000));
        assertThat(service.transfer(alice.getId(), aliceSavings.getId(), of(100_000))).isEqualByComparingTo("0");
    }

    @Test
    void transferToSameAccountIsRejected() {
        assertThatThrownBy(() -> service.transfer(alice.getId(), alice.getId(), of(1)))
                .isInstanceOf(BankException.class);
    }

    @Test
    void transferToBlockedAccountIsRejected() {
        service.deposit(alice.getId(), of(100));
        service.block(bob.getId());
        assertThatThrownBy(() -> service.transfer(alice.getId(), bob.getId(), of(10)))
                .isInstanceOf(AccountBlockedException.class);
        assertThat(alice.getBalance()).isEqualByComparingTo("100");
    }

    @Test
    void unknownAccountIsReported() {
        assertThatThrownBy(() -> service.get("NOPE")).isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    @Tag("smoke")
    void withdrawRespectsDailyLimit() {
        service.deposit(alice.getId(), of(600_000));
        service.withdraw(alice.getId(), of(500_000));
        assertThatThrownBy(() -> service.withdraw(alice.getId(), of(1)))
                .isInstanceOf(LimitExceededException.class);
        assertThat(service.remainingDailyLimit(alice.getId())).isEqualByComparingTo("0");
    }

    @Test
    void failedWithdrawDoesNotUseLimit() {
        assertThatThrownBy(() -> service.withdraw(alice.getId(), of(10)))
                .isInstanceOf(InsufficientFundsException.class);
        assertThat(service.remainingDailyLimit(alice.getId())).isEqualByComparingTo("500000");
    }

    @Test
    void monthlyInterestIsPaidOnlyToSavings() {
        Account savings = service.open("Dana", AccountType.SAVINGS);
        service.deposit(savings.getId(), of(12_000));
        service.deposit(alice.getId(), of(12_000));
        assertThat(service.applyMonthlyInterest()).isEqualByComparingTo("100.00");
        assertThat(savings.getBalance()).isEqualByComparingTo("12100.00");
        assertThat(alice.getBalance()).isEqualByComparingTo("12000.00");
    }

    @Test
    void blockedSavingsGetsNoInterest() {
        Account savings = service.open("Dana", AccountType.SAVINGS);
        service.deposit(savings.getId(), of(12_000));
        service.block(savings.getId());
        assertThat(service.applyMonthlyInterest()).isEqualByComparingTo("0");
    }

    @Test
    void statementListsAllOperations() {
        service.deposit(alice.getId(), of(50_000));
        service.withdraw(alice.getId(), of(1_000));
        service.transfer(alice.getId(), bob.getId(), of(20_000));
        assertThat(service.statement(alice.getId())).extracting(Transaction::type).containsExactly(
                TransactionType.DEPOSIT, TransactionType.WITHDRAW, TransactionType.TRANSFER_OUT, TransactionType.FEE);
        assertThat(service.statement(bob.getId())).extracting(Transaction::type)
                .containsExactly(TransactionType.TRANSFER_IN);
    }

    /** Tiny helper to keep the smoke test readable. */
    private record BigDecimalAssert(java.math.BigDecimal actual) {
        void is(String expected) {
            assertThat(actual).isEqualByComparingTo(expected);
        }
    }
}
