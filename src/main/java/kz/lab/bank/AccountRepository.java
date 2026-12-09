package kz.lab.bank;

import java.util.Collection;
import java.util.Optional;

public interface AccountRepository {
    void save(Account account);

    Optional<Account> findById(String id);

    Collection<Account> findAll();
}
