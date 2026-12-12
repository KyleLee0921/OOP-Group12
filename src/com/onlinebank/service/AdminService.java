package com.onlinebank.service;

import com.onlinebank.exception.AccountNotFoundException;
import com.onlinebank.exception.BankException;
import com.onlinebank.exception.UnauthorizedException;
import com.onlinebank.model.Account;
import com.onlinebank.model.Admin;
import com.onlinebank.model.BankData;
import com.onlinebank.model.Customer;
import com.onlinebank.model.User;

import java.util.ArrayList;
import java.util.List;

/**
 * 銀行管理員服務（開發 A 負責）。
 * 提供開戶、凍結/解凍銀行帳戶、解鎖使用者帳號、檢視全系統使用者與帳戶清單等功能。
 * 所有操作皆會嚴格驗證操作者必須為 Admin。
 */
public class AdminService {
    private final BankData bankData;

    public AdminService(BankData bankData) {
        if (bankData == null) {
            throw new IllegalArgumentException("bankData cannot be null");
        }
        this.bankData = bankData;
    }

    /**
     * 權限檢查：確認操作者為 Admin。
     */
    private void requireAdmin(User operator) throws UnauthorizedException {
        if (!(operator instanceof Admin)) {
            throw new UnauthorizedException("Unauthorized: Only an Admin can perform this action");
        }
    }

    /**
     * 建立新客戶帳號。
     */
    public Customer registerCustomer(User operator, String userId, String name, String password)
            throws BankException {
        requireAdmin(operator);
        if (bankData.hasUser(userId)) {
            throw new BankException("User ID already exists: " + userId);
        }
        Customer customer = new Customer(userId, name, password);
        bankData.addUser(customer);
        return customer;
    }

    /**
     * 為指定客戶開立新銀行帳戶（支援 1 對多，同一客戶可開立多個帳戶）。
     * 開發 B 完成 SavingsAccount 與 CheckingAccount 後，即可直接傳入此方法完成開戶。
     */
    public Account openAccountForCustomer(User operator, String customerUserId, Account newAccount)
            throws BankException {
        requireAdmin(operator);
        if (newAccount == null) {
            throw new BankException("New account object cannot be null");
        }

        User targetUser = bankData.getUser(customerUserId);
        if (targetUser == null) {
            throw new AccountNotFoundException("Customer ID not found: " + customerUserId);
        }
        if (!(targetUser instanceof Customer)) {
            throw new BankException("Target user " + customerUserId + " is not a Customer and cannot open bank accounts");
        }
        if (!newAccount.getOwnerUserId().equals(customerUserId)) {
            throw new BankException("Account owner ID (" + newAccount.getOwnerUserId()
                    + ") does not match target Customer ID (" + customerUserId + ")");
        }
        if (bankData.hasAccount(newAccount.getAccountNumber())) {
            throw new BankException("Account number already exists: " + newAccount.getAccountNumber());
        }

        Customer customer = (Customer) targetUser;
        customer.addAccount(newAccount);
        bankData.addAccount(newAccount);
        return newAccount;
    }

    /**
     * 凍結指定的銀行帳戶。
     */
    public void freezeAccount(User operator, String accountNumber)
            throws UnauthorizedException, AccountNotFoundException {
        requireAdmin(operator);
        Account account = findAccountOrThrow(accountNumber);
        account.setFrozen(true);
    }

    /**
     * 解除凍結指定的銀行帳戶。
     */
    public void unfreezeAccount(User operator, String accountNumber)
            throws UnauthorizedException, AccountNotFoundException {
        requireAdmin(operator);
        Account account = findAccountOrThrow(accountNumber);
        account.setFrozen(false);
    }

    /**
     * 解除被鎖定的使用者帳號（規格限定：只能由 Admin 執行）。
     */
    public void unlockUser(User operator, String targetUserId)
            throws UnauthorizedException, AccountNotFoundException {
        requireAdmin(operator);
        User user = bankData.getUser(targetUserId);
        if (user == null) {
            throw new AccountNotFoundException("User ID not found: " + targetUserId);
        }
        user.unlockAccount();
    }

    /**
     * 檢視全系統所有使用者。
     */
    public List<User> getAllUsers(User operator) throws UnauthorizedException {
        requireAdmin(operator);
        return new ArrayList<>(bankData.getAllUsers());
    }

    /**
     * 檢視全系統所有銀行帳戶。
     */
    public List<Account> getAllAccounts(User operator) throws UnauthorizedException {
        requireAdmin(operator);
        return new ArrayList<>(bankData.getAllAccounts());
    }

    private Account findAccountOrThrow(String accountNumber) throws AccountNotFoundException {
        Account account = bankData.getAccount(accountNumber);
        if (account == null) {
            throw new AccountNotFoundException("Account number not found: " + accountNumber);
        }
        return account;
    }
}
