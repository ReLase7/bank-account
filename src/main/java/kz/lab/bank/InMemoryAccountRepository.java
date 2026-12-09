package kz.lab.bank;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryAccountRepository implements AccountRepository {
    private final Map<String, Account> accounts = new LinkedHashMap<>();

    @Override
    public synchronized void save(Account account) {
        accounts.put(account.getId(), account);
    }

    @Override
    public synchronized Optional<Account> findById(String id) {
        return Optional.ofNullable(accounts.get(id));
    }

    @Override
    public synchronized Collection<Account> findAll() {
        return new ArrayList<>(accounts.values());
    }
}
