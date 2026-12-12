package com.onlinebank.service;

import com.onlinebank.exception.*;
import com.onlinebank.model.Account;
import com.onlinebank.model.BankData;

/** Business operations only; caller must authenticate and authorize account access. */
public class TransactionService {
    private final BankData bankData;

    public TransactionService(BankData bankData) {
        if (bankData == null) throw new IllegalArgumentException("bankData cannot be null");
        this.bankData = bankData;
    }

    private Account findAccount(String accountNumber) throws AccountNotFoundException {
        Account account = bankData.getAccount(accountNumber);
        if (account == null) throw new AccountNotFoundException("Account not found: " + accountNumber);
        return account;
    }

    public void deposit(String accountNumber, double amount) throws BankException {
        findAccount(accountNumber).deposit(amount);
    }

    public void withdraw(String accountNumber, double amount) throws BankException {
        findAccount(accountNumber).withdraw(amount);
    }

    public void transfer(String fromAccountNumber, String toAccountNumber, double amount)
            throws BankException {
        Account source = findAccount(fromAccountNumber);
        Account target = findAccount(toAccountNumber);
        source.transferTo(target, amount);
    }

    public double getBalance(String accountNumber) throws BankException {
        return findAccount(accountNumber).getBalance();
    }
}
