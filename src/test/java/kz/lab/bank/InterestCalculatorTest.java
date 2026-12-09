package kz.lab.bank;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static kz.lab.bank.Money.of;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("regression")
class InterestCalculatorTest {
    private final InterestCalculator calc = new InterestCalculator();

    private static Account savings(long balance) {
        Account a = new Account("S1", "Dana", AccountType.SAVINGS);
        if (balance > 0) {
            a.deposit(of(balance));
        }
        return a;
    }

    @Test
    @Tag("smoke")
    void savingsBelowFirstTierGetsTenPercent() {
        assertThat(calc.monthlyInterest(savings(12_000))).isEqualByComparingTo("100.00");
    }

    @Test
    void secondTierGetsTwelvePercent() {
        assertThat(calc.monthlyInterest(savings(120_000))).isEqualByComparingTo("1200.00");
    }

    @Test
    void thirdTierGetsFourteenPercent() {
        assertThat(calc.monthlyInterest(savings(1_200_000))).isEqualByComparingTo("14000.00");
    }

    @Test
    void exactlyFirstTierBoundaryUsesSecondRate() {
        assertThat(calc.annualRate(of(100_000))).isEqualByComparingTo("0.12");
        assertThat(calc.annualRate(of("99999.99"))).isEqualByComparingTo("0.10");
    }

    @Test
    void exactlySecondTierBoundaryUsesThirdRate() {
        assertThat(calc.monthlyInterest(savings(1_000_000))).isEqualByComparingTo("11666.67");
    }

    @Test
    void currentAccountGetsNoInterest() {
        Account current = new Account("C1", "Dana", AccountType.CURRENT);
        current.deposit(of(50_000));
        assertThat(calc.monthlyInterest(current)).isEqualByComparingTo("0");
    }

    @Test
    void emptySavingsGetsNoInterest() {
        assertThat(calc.monthlyInterest(savings(0))).isEqualByComparingTo("0");
    }
}
