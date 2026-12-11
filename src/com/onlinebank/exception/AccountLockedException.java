package com.onlinebank.exception;

/**
 * 使用者帳號因連續密碼錯誤達上限而被鎖定時拋出。
 */
public class AccountLockedException extends BankException {
    private static final long serialVersionUID = 1L;

    public AccountLockedException(String message) {
        super(message);
    }
}
