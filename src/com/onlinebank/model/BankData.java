package com.onlinebank.model;

import java.io.Serializable;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 系統資料容器（實作 Serializable）。
 * 集中管理所有使用者與銀行帳戶，方便開發 C 使用 ObjectOutputStream / ObjectInputStream 整包存檔與讀取。
 */
public class BankData implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, User> users;
    private final Map<String, Account> accounts;

    public BankData() {
        this.users = new LinkedHashMap<>();
        this.accounts = new LinkedHashMap<>();
    }

    public void addUser(User user) {
        if (user == null) {
            throw new IllegalArgumentException("user cannot be null");
        }
        users.put(user.getUserId(), user);
    }

    public User getUser(String userId) {
        return users.get(userId);
    }

    public boolean hasUser(String userId) {
        return users.containsKey(userId);
    }

    public Collection<User> getAllUsers() {
        return Collections.unmodifiableCollection(users.values());
    }

    public void addAccount(Account account) {
        if (account == null) {
            throw new IllegalArgumentException("account cannot be null");
        }
        accounts.put(account.getAccountNumber(), account);
    }

    public Account getAccount(String accountNumber) {
        return accounts.get(accountNumber);
    }

    public boolean hasAccount(String accountNumber) {
        return accounts.containsKey(accountNumber);
    }

    public Collection<Account> getAllAccounts() {
        return Collections.unmodifiableCollection(accounts.values());
    }
}
