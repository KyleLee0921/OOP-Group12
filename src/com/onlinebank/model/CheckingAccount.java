package com.onlinebank.model;

import com.onlinebank.exception.AccountFrozenException;
import com.onlinebank.exception.InvalidAmountException;
import com.onlinebank.exception.InsufficientBalanceException;

public class CheckingAccount extends Account {
    private static final long serialVersionUID = 1L;
    private double overdraftLimit;

    public CheckingAccount(String accountNumber, String ownerUserId,
                         double initialBalance, double overdraftLimit) {
        super(accountNumber, ownerUserId, initialBalance);
        if (!Double.isFinite(overdraftLimit) || overdraftLimit < 0) {
            throw new IllegalArgumentException("透支額度必須為有限的非負數");
        }
        this.overdraftLimit = overdraftLimit;
    }

    public double getOverdraftLimit() { return overdraftLimit; }

    @Override
    public String getAccountType() { return "CHECKING"; }

    @Override
    protected double minimumBalance() { return -overdraftLimit; }

    @Override
    public void withdraw(double amount) throws AccountFrozenException,
            InvalidAmountException, InsufficientBalanceException {
        validateActive();
        validatePositiveAmount(amount);
        double after = getBalance() - amount;
        if (after < minimumBalance()) {
            throw new InsufficientBalanceException("可用餘額不足（已超過透支額度）");
        }
        if (!Double.isFinite(after)) {
            throw new InvalidAmountException("餘額超出可處理範圍（溢位）");
        }
        Transaction record = new Transaction(TransactionType.WITHDRAWAL,
                amount, getAccountNumber(), null, after, "支票帳戶提款");
        adjustBalance(-amount);
        addTransaction(record);
    }

    @Override
    public double calculateInterest() { return 0.0; }
}
