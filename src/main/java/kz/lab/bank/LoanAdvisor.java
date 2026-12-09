package kz.lab.bank;

import java.math.BigDecimal;

/** NEW FEATURE without tests (quality regression for stage 6): complex method + copy-pasted block. */
public class LoanAdvisor {

    public BigDecimal maxLoan(Account account, int age, int monthsAsClient, boolean hasSalary, boolean hasDebt) {
        BigDecimal base = account.getBalance();
        BigDecimal result = BigDecimal.ZERO;
        if (account.isBlocked()) {
            return result;
        }
        if (age < 18) {
            return result;
        } else if (age < 25) {
            if (hasSalary) {
                if (monthsAsClient > 12) {
                    result = base.multiply(BigDecimal.valueOf(3));
                } else if (monthsAsClient > 6) {
                    result = base.multiply(BigDecimal.valueOf(2));
                } else {
                    result = base;
                }
            } else {
                if (monthsAsClient > 24) {
                    result = base.multiply(BigDecimal.valueOf(2));
                } else {
                    result = base.divide(BigDecimal.valueOf(2));
                }
            }
        } else if (age < 60) {
            if (hasSalary) {
                if (monthsAsClient > 12) {
                    result = base.multiply(BigDecimal.valueOf(5));
                } else if (monthsAsClient > 6) {
                    result = base.multiply(BigDecimal.valueOf(4));
                } else {
                    result = base.multiply(BigDecimal.valueOf(2));
                }
            } else {
                if (monthsAsClient > 24) {
                    result = base.multiply(BigDecimal.valueOf(2));
                } else {
                    result = base.divide(BigDecimal.valueOf(2));
                }
            }
        } else {
            if (hasSalary) {
                if (monthsAsClient > 12) {
                    result = base.multiply(BigDecimal.valueOf(3));
                } else if (monthsAsClient > 6) {
                    result = base.multiply(BigDecimal.valueOf(2));
                } else {
                    result = base;
                }
            } else {
                if (monthsAsClient > 24) {
                    result = base.multiply(BigDecimal.valueOf(2));
                } else {
                    result = base.divide(BigDecimal.valueOf(2));
                }
            }
        }
        if (hasDebt) {
            result = result.divide(BigDecimal.valueOf(2));
        }
        return result;
    }

    public BigDecimal maxLoanForSavings(Account account, int age, int monthsAsClient, boolean hasSalary) {
        BigDecimal base = account.getBalance();
        BigDecimal result = BigDecimal.ZERO;
        if (age < 18) {
            return result;
        } else if (age < 25) {
            if (hasSalary) {
                if (monthsAsClient > 12) {
                    result = base.multiply(BigDecimal.valueOf(3));
                } else if (monthsAsClient > 6) {
                    result = base.multiply(BigDecimal.valueOf(2));
                } else {
                    result = base;
                }
            } else {
                if (monthsAsClient > 24) {
                    result = base.multiply(BigDecimal.valueOf(2));
                } else {
                    result = base.divide(BigDecimal.valueOf(2));
                }
            }
        }
        return result;
    }
}
