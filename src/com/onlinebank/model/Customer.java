package com.onlinebank.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * 銀行客戶類別（繼承 User）。
 * 支援 1 對多關係：一位客戶可以擁有多個銀行帳戶（例如活存 + 支票帳戶）。
 */
public class Customer extends User {
    private static final long serialVersionUID = 1L;

    private final List<Account> accounts;

    public Customer(String userId, String name, String password) {
        super(userId, name, password);
        this.accounts = new ArrayList<>();
    }

    @Override
    public String getRole() {
        return "CUSTOMER";
    }

    /**
     * 為此客戶新增一個銀行帳戶。
     */
    public void addAccount(Account account) {
        if (account == null) {
            throw new IllegalArgumentException("account cannot be null");
        }
        this.accounts.add(account);
    }

    /**
     * 取得客戶名下所有帳戶（回傳不可修改清單以維護封裝性）。
     */
    public List<Account> getAccounts() {
        return Collections.unmodifiableList(accounts);
    }

    /**
     * 依帳號查詢客戶名下的特定帳戶。
     */
    public Optional<Account> findAccount(String accountNumber) {
        return accounts.stream()
                .filter(acc -> acc.getAccountNumber().equals(accountNumber))
                .findFirst();
    }

    @Override
    public String toString() {
        return super.toString() + String.format(", Accounts=%d", accounts.size());
    }
}
