package kz.lab.bank;

import java.math.BigDecimal;
import java.util.Objects;

/** A bank account. Balance can never become negative. */
public class Account {
    private final String id;
    private final String owner;
    private final AccountType type;
    private BigDecimal balance = Money.of(0);
    private boolean blocked;

    public Account(String id, String owner, AccountType type) {
        if (owner == null || owner.isBlank()) {
            throw new BankException("Owner name is required");
        }
        this.id = Objects.requireNonNull(id);
        this.owner = owner.trim();
        this.type = Objects.requireNonNull(type);
    }

    public void deposit(BigDecimal amount) {
        BigDecimal value = Money.requirePositive(amount);
        ensureActive();
        balance = balance.add(value);
    }

    public void withdraw(BigDecimal amount) {
        BigDecimal value = Money.requirePositive(amount);
        ensureActive();
        if (balance.compareTo(value) < 0) {
            throw new InsufficientFundsException("Insufficient funds on " + id);
        }
        balance = balance.subtract(value);
    }

    void ensureActive() {
        if (blocked) {
            throw new AccountBlockedException("Account " + id + " is blocked");
        }
    }

    public void block() {
        blocked = true;
    }

    public void unblock() {
        blocked = false;
    }

    public String getId() {
        return id;
    }

    public String getOwner() {
        return owner;
    }

    public AccountType getType() {
        return type;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public boolean isBlocked() {
        return blocked;
    }
}
