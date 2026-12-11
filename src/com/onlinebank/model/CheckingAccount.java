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
            throw new IllegalArgumentException("Invalid overdraftLimit");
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
            throw new InsufficientBalanceException("Insufficient available funds");
        }
        if (!Double.isFinite(after)) {
            throw new InvalidAmountException("Balance overflow");
        }
        Transaction record = new Transaction(TransactionType.WITHDRAWAL,
                amount, getAccountNumber(), null, after, "CHECKING withdrawal");
        adjustBalance(-amount);
        addTransaction(record);
    }

    @Override
    public double calculateInterest() { return 0.0; }
}
