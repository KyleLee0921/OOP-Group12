package com.onlinebank.exception;

/**
 * 嘗試對已凍結的銀行帳戶進行存款、提款或轉帳時拋出。
 */
public class AccountFrozenException extends BankException {
    private static final long serialVersionUID = 1L;

    public AccountFrozenException(String message) {
        super(message);
    }
}
