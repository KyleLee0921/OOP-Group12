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
            throw new IllegalArgumentException("利率必須為有限的非負數");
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
            throw new InsufficientBalanceException("餘額不足");
        }
        if (!Double.isFinite(after)) {
            throw new InvalidAmountException("餘額超出可處理範圍（溢位）");
        }
        Transaction record = new Transaction(TransactionType.WITHDRAWAL,
                amount, getAccountNumber(), null, after, "活存帳戶提款");
        adjustBalance(-amount);
        addTransaction(record);
    }

    @Override
    public double calculateInterest() { return getBalance() * interestRate; }
}
