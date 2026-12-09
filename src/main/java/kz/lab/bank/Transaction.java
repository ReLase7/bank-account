package kz.lab.bank;

import java.math.BigDecimal;
import java.time.Instant;

/** One line of an account statement. */
public record Transaction(String accountId, TransactionType type, BigDecimal amount, Instant time) {
}
