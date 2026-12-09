package kz.lab.bank;

/** Base class for all business errors of the bank domain. */
public class BankException extends RuntimeException {
    public BankException(String message) {
        super(message);
    }
}
