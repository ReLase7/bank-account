package kz.lab.bank;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Application service: all operations with accounts go through here. */
public class AccountService {
    private final AccountRepository repository;
    private final FeeCalculator feeCalculator;
    private final InterestCalculator interestCalculator;
    private final DailyLimitPolicy limitPolicy;
    private final Clock clock;
    private final List<Transaction> journal = new ArrayList<>();
    private final AtomicInteger sequence = new AtomicInteger(1000);

    public AccountService(AccountRepository repository, Clock clock) {
        this(repository, new FeeCalculator(), new InterestCalculator(), new DailyLimitPolicy(clock), clock);
    }

    public AccountService(AccountRepository repository, FeeCalculator feeCalculator,
                          InterestCalculator interestCalculator, DailyLimitPolicy limitPolicy, Clock clock) {
        this.repository = repository;
        this.feeCalculator = feeCalculator;
        this.interestCalculator = interestCalculator;
        this.limitPolicy = limitPolicy;
        this.clock = clock;
    }

    public Account open(String owner, AccountType type) {
        Account account = new Account("KZ" + sequence.incrementAndGet(), owner, type);
        repository.save(account);
        return account;
    }

    public Account get(String id) {
        return repository.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
    }

    public Collection<Account> all() {
        return repository.findAll();
    }

    public synchronized BigDecimal deposit(String id, BigDecimal amount) {
        Account account = get(id);
        account.deposit(amount);
        log(id, TransactionType.DEPOSIT, amount);
        return account.getBalance();
    }

    public synchronized BigDecimal withdraw(String id, BigDecimal amount) {
        Account account = get(id);
        BigDecimal value = Money.requirePositive(amount);
        account.ensureActive();
        if (account.getBalance().compareTo(value) < 0) {
            throw new InsufficientFundsException("Insufficient funds on " + id);
        }
        limitPolicy.register(id, value);
        account.withdraw(value);
        log(id, TransactionType.WITHDRAW, value);
        return account.getBalance();
    }

    /** Moves money between accounts; the fee is paid by the sender. Returns the fee. */
    public synchronized BigDecimal transfer(String fromId, String toId, BigDecimal amount) {
        if (fromId.equals(toId)) {
            throw new BankException("Cannot transfer to the same account");
        }
        Account from = get(fromId);
        Account to = get(toId);
        BigDecimal value = Money.requirePositive(amount);
        from.ensureActive();
        to.ensureActive();

        BigDecimal fee = feeCalculator.transferFee(value, from.getOwner().equalsIgnoreCase(to.getOwner()));
        BigDecimal total = value.add(fee);
        if (from.getBalance().compareTo(total) < 0) {
            throw new InsufficientFundsException("Insufficient funds on " + fromId + " (need " + total + ")");
        }
        limitPolicy.register(fromId, value);

        from.withdraw(total);
        to.deposit(value);
        log(fromId, TransactionType.TRANSFER_OUT, value);
        log(toId, TransactionType.TRANSFER_IN, value);
        if (fee.signum() > 0) {
            log(fromId, TransactionType.FEE, fee);
        }
        return fee;
    }

    /** Adds monthly interest to every SAVINGS account. Returns the total interest paid. */
    public synchronized BigDecimal applyMonthlyInterest() {
        BigDecimal total = Money.of(0);
        for (Account account : repository.findAll()) {
            if (account.isBlocked()) {
                continue;
            }
            BigDecimal interest = interestCalculator.monthlyInterest(account);
            if (interest.signum() > 0) {
                account.deposit(interest);
                log(account.getId(), TransactionType.INTEREST, interest);
                total = total.add(interest);
            }
        }
        return total;
    }

    public void block(String id) {
        get(id).block();
    }

    public void unblock(String id) {
        get(id).unblock();
    }

    public BigDecimal remainingDailyLimit(String id) {
        get(id);
        return limitPolicy.remaining(id);
    }

    public synchronized List<Transaction> statement(String id) {
        get(id);
        return journal.stream().filter(t -> t.accountId().equals(id)).toList();
    }

    private void log(String id, TransactionType type, BigDecimal amount) {
        journal.add(new Transaction(id, type, Money.scale(amount), clock.instant()));
    }
}
