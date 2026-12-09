package kz.lab.bank;

import kz.lab.bank.support.MutableClock;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static kz.lab.bank.Money.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("regression")
class DailyLimitPolicyTest {
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-09T10:00:00Z"));
    private final DailyLimitPolicy policy = new DailyLimitPolicy(of(1000), clock);

    @Test
    void amountsWithinLimitAreAccepted() {
        policy.register("A", of(600));
        policy.register("A", of(400));
        assertThat(policy.remaining("A")).isEqualByComparingTo("0");
    }

    @Test
    void exceedingLimitIsRejected() {
        policy.register("A", of(900));
        assertThatThrownBy(() -> policy.register("A", of("100.01"))).isInstanceOf(LimitExceededException.class);
        assertThat(policy.remaining("A")).isEqualByComparingTo("100");
    }

    @Test
    void limitIsPerAccount() {
        policy.register("A", of(1000));
        policy.register("B", of(1000));
        assertThat(policy.remaining("B")).isEqualByComparingTo("0");
    }

    @Test
    void limitResetsOnNextDay() {
        policy.register("A", of(1000));
        clock.advance(Duration.ofHours(14));
        assertThat(policy.remaining("A")).isEqualByComparingTo("1000");
    }

    @Test
    void defaultLimitIsFiveHundredThousand() {
        assertThat(new DailyLimitPolicy(clock).remaining("X")).isEqualByComparingTo("500000");
    }
}
