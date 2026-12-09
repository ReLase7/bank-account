package kz.lab.bank;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Transfer fee rules:
 * transfers between accounts of the same owner are free;
 * transfers below 20 000 are free;
 * otherwise 0.5 % of the amount, but not more than 1 500.
 */
public class FeeCalculator {
    static final BigDecimal FREE_THRESHOLD = Money.of(20_000);
    static final BigDecimal RATE = new BigDecimal("0.005");
    static final BigDecimal MAX_FEE = Money.of(1_500);

    public BigDecimal transferFee(BigDecimal amount, boolean sameOwner) {
        BigDecimal value = Money.requirePositive(amount);
        if (sameOwner || value.compareTo(FREE_THRESHOLD) < 0) {
            return Money.of(0);
        }
        BigDecimal fee = value.multiply(RATE).setScale(2, RoundingMode.HALF_UP);
        return fee.min(MAX_FEE);
    }
}
