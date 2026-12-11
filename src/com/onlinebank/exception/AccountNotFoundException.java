package com.onlinebank.exception;

/**
 * 查無指定的使用者或銀行帳戶時拋出。
 */
public class AccountNotFoundException extends BankException {
    private static final long serialVersionUID = 1L;

    public AccountNotFoundException(String message) {
        super(message);
    }
}
