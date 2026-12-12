package com.onlinebank.model;

import com.onlinebank.exception.AccountFrozenException;
import com.onlinebank.exception.InvalidAmountException;
import com.onlinebank.exception.InsufficientBalanceException;

public class SavingsAccount extends Account {
    private static final long serialVersionUID = 1L;
    private double interestRate;

    public SavingsAccount(String accountNumber, String ownerUserId,
                         double initialBalance, double interestRate) {
        super(accountNumber, ownerUserId, initialBalance);
        if (!Double.isFinite(interestRate) || interestRate < 0) {
            throw new IllegalArgumentException("Interest rate must be finite and non-negative");
        }
        this.interestRate = interestRate;
    }

    public double getInterestRate() { return interestRate; }

    @Override
    public String getAccountType() { return "SAVINGS"; }


    @Override
    public void withdraw(double amount) throws AccountFrozenException,
            InvalidAmountException, InsufficientBalanceException {
        validateActive();
        validatePositiveAmount(amount);
        double after = getBalance() - amount;
        if (after < minimumBalance()) {
            throw new InsufficientBalanceException("Insufficient balance");
        }
        if (!Double.isFinite(after)) {
            throw new InvalidAmountException("Balance overflow");
        }
        Transaction record = new Transaction(TransactionType.WITHDRAWAL,
                amount, getAccountNumber(), null, after, "Savings withdrawal");
        adjustBalance(-amount);
        addTransaction(record);
    }

    @Override
    public double calculateInterest() { return getBalance() * interestRate; }
}
