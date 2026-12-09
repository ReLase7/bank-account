package kz.lab.bank;

public class LimitExceededException extends BankException {
    public LimitExceededException(String message) {
        super(message);
    }
}
