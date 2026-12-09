package kz.lab.bank;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static kz.lab.bank.Money.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("regression")
class FeeCalculatorTest {
    private final FeeCalculator calc = new FeeCalculator();

    @Test
    @Tag("smoke")
    void smallTransferIsFree() {
        assertThat(calc.transferFee(of(5000), false)).isEqualByComparingTo("0");
    }

    @Test
    @Tag("smoke")
    void feeIsHalfPercentFromThreshold() {
        assertThat(calc.transferFee(of(20_000), false)).isEqualByComparingTo("100.00");
    }

    @Test
    void justBelowThresholdIsFree() {
        assertThat(calc.transferFee(of("19999.99"), false)).isEqualByComparingTo("0");
    }

    @Test
    void sameOwnerTransferIsFree() {
        assertThat(calc.transferFee(of(1_000_000), true)).isEqualByComparingTo("0");
    }

    @ParameterizedTest(name = "{0} -> fee {1}")
    @CsvSource({"50000, 250.00", "200000, 1000.00", "300000, 1500.00", "1000000, 1500.00"})
    void feeIsCappedAtMaximum(String amount, String fee) {
        assertThat(calc.transferFee(of(amount), false)).isEqualByComparingTo(fee);
    }

    @Test
    void feeIsRoundedHalfUp() {
        // 20 001.01 * 0.005 = 100.00505 -> 100.01
        assertThat(calc.transferFee(of("20001.01"), false)).isEqualByComparingTo("100.01");
    }

    @Test
    void invalidAmountIsRejected() {
        assertThatThrownBy(() -> calc.transferFee(of(0), false)).isInstanceOf(InvalidAmountException.class);
    }
}
