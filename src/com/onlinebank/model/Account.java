package com.onlinebank.model;

import com.onlinebank.exception.AccountFrozenException;
import com.onlinebank.exception.InsufficientBalanceException;
import com.onlinebank.exception.InvalidAmountException;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 銀行帳戶抽象父類別（展現封裝、抽象化與多型基礎）。
 * 供開發 B 繼承並實作 SavingsAccount（活存帳戶）與 CheckingAccount（支票帳戶）。
 */
public abstract class Account implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String accountNumber;
    private final String ownerUserId;
    private double balance;
    private boolean frozen;
    private final List<Transaction> transactions;

    public Account(String accountNumber, String ownerUserId, double initialBalance) {
        if (accountNumber == null || accountNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("accountNumber cannot be empty");
        }
        if (ownerUserId == null || ownerUserId.trim().isEmpty()) {
            throw new IllegalArgumentException("ownerUserId cannot be empty");
        }
        if (!Double.isFinite(initialBalance) || initialBalance < 0) {
            throw new IllegalArgumentException("Initial balance must be finite and non-negative");
        }
        this.accountNumber = accountNumber.trim();
        this.ownerUserId = ownerUserId.trim();
        this.balance = initialBalance;
        this.frozen = false;
        this.transactions = new ArrayList<>();
    }

    /**
     * 取得帳戶類型名稱（例如 "SAVINGS" 或 "CHECKING"），由子類別實作。
     */
    public abstract String getAccountType();

    /**
     * 提款（多型方法）：由開發 B 在各子類別實作不同規則（如活存不可透支、支票帳戶有透支額度）。
     */
    public abstract void withdraw(double amount)
            throws AccountFrozenException, InvalidAmountException, InsufficientBalanceException;

    /**
     * 計算利息（多型方法）：由開發 B 在各子類別實作不同利率或 0 利息邏輯。
     */
    public abstract double calculateInterest();

    /**
     * 存款（共用邏輯）：檢查凍結狀態與正數金額後增加餘額，並寫入交易紀錄。
     */
    public void deposit(double amount) throws AccountFrozenException, InvalidAmountException {
        validateActive();
        validatePositiveAmount(amount);
        if (!Double.isFinite(balance + amount)) {
            throw new InvalidAmountException("Balance overflow");
        }
        adjustBalance(amount);
        addTransaction(new Transaction(
                TransactionType.DEPOSIT,
                amount,
                null,
                this.accountNumber,
                this.balance,
                "Account deposit"
        ));
    }

    /**
     * 供子類別安全調整餘額的受保護方法（維持 balance 欄位為 private 的封裝性）。
     */
    protected void adjustBalance(double delta) {
        this.balance += delta;
    }

    /**
     * 檢查帳戶是否處於凍結狀態，若已凍結則拋出 AccountFrozenException。
     */
    protected void validateActive() throws AccountFrozenException {
        if (this.frozen) {
            throw new AccountFrozenException("Account " + accountNumber + " is frozen and cannot perform transactions");
        }
    }

    /**
     * 檢查交易金額必須大於 0。
     */
    protected void validatePositiveAmount(double amount) throws InvalidAmountException {
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new InvalidAmountException("Amount must be greater than 0, received: " + amount);
        }
    }

    /** Default debit rule for accounts without overdraft. */
    protected double minimumBalance() { return 0.0; }

    /** Single-threaded in-memory transfer; no duplicate deposit/withdraw records. */
    public final void transferTo(Account target, double amount)
            throws com.onlinebank.exception.BankException {
        if (target == null || accountNumber.equals(target.accountNumber)) {
            throw new com.onlinebank.exception.BankException("Invalid transfer destination");
        }
        validateActive();
        target.validateActive();
        validatePositiveAmount(amount);
        double sourceAfter = balance - amount;
        double targetAfter = target.balance + amount;
        if (sourceAfter < minimumBalance()) {
            throw new InsufficientBalanceException("Insufficient available funds");
        }
        if (!Double.isFinite(sourceAfter) || !Double.isFinite(targetAfter)) {
            throw new InvalidAmountException("Balance overflow");
        }
        Transaction outgoing = new Transaction(TransactionType.TRANSFER_OUT, amount,
                accountNumber, target.accountNumber, sourceAfter, "Transfer out");
        Transaction incoming = new Transaction(TransactionType.TRANSFER_IN, amount,
                accountNumber, target.accountNumber, targetAfter, "Transfer in");
        balance = sourceAfter;
        target.balance = targetAfter;
        transactions.add(outgoing);
        target.transactions.add(incoming);
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getOwnerUserId() {
        return ownerUserId;
    }

    public double getBalance() {
        return balance;
    }

    public boolean isFrozen() {
        return frozen;
    }

    public void setFrozen(boolean frozen) {
        this.frozen = frozen;
    }

    public void addTransaction(Transaction transaction) {
        if (transaction != null) {
            this.transactions.add(transaction);
        }
    }

    public List<Transaction> getTransactions() {
        return Collections.unmodifiableList(transactions);
    }

    @Override
    public String toString() {
        return String.format("[%s] Account=%s, Owner=%s, Balance=%.2f, Status=%s",
                getAccountType(), accountNumber, ownerUserId, balance, frozen ? "FROZEN" : "ACTIVE");
    }
}
