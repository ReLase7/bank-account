package kz.lab.bank;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * Limits the total amount an account can withdraw or send per calendar day.
 * The day is taken from the injected Clock, so tests can control time.
 */
public class DailyLimitPolicy {
    public static final BigDecimal DEFAULT_LIMIT = Money.of(500_000);

    private final BigDecimal limit;
    private final Clock clock;
    private final Map<String, BigDecimal> spentToday = new HashMap<>();
    private LocalDate currentDay;

    public DailyLimitPolicy(Clock clock) {
        this(DEFAULT_LIMIT, clock);
    }

    public DailyLimitPolicy(BigDecimal limit, Clock clock) {
        this.limit = Money.scale(limit);
        this.clock = clock;
    }

    /** Checks the limit and records the amount if it fits. */
    public synchronized void register(String accountId, BigDecimal amount) {
        resetIfNewDay();
        BigDecimal total = spentToday.getOrDefault(accountId, Money.of(0)).add(amount);
        if (total.compareTo(limit) > 0) {
            throw new LimitExceededException("Daily limit " + limit + " exceeded for " + accountId);
        }
        spentToday.put(accountId, total);
    }

    public synchronized BigDecimal remaining(String accountId) {
        resetIfNewDay();
        return limit.subtract(spentToday.getOrDefault(accountId, Money.of(0)));
    }

    private void resetIfNewDay() {
        LocalDate today = LocalDate.now(clock);
        if (!today.equals(currentDay)) {
            currentDay = today;
            spentToday.clear();
        }
    }
}
