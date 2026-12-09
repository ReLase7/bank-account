package kz.lab.bank;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Monthly interest for SAVINGS accounts (annual rate / 12):
 * balance below 100 000 - 10 %; below 1 000 000 - 12 %; from 1 000 000 - 14 %.
 * CURRENT accounts get no interest.
 */
public class InterestCalculator {
    static final BigDecimal TIER_1 = Money.of(100_000);
    static final BigDecimal TIER_2 = Money.of(1_000_000);

    public BigDecimal annualRate(BigDecimal balance) {
        if (balance.compareTo(TIER_1) <= 0) {
            return new BigDecimal("0.10");
        }
        if (balance.compareTo(TIER_2) < 0) {
            return new BigDecimal("0.12");
        }
        return new BigDecimal("0.14");
    }

    public BigDecimal monthlyInterest(Account account) {
        if (account.getType() != AccountType.SAVINGS || account.getBalance().signum() <= 0) {
            return Money.of(0);
        }
        BigDecimal balance = account.getBalance();
        return balance.multiply(annualRate(balance))
                .divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
    }
}
