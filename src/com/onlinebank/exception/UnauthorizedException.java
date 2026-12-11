package com.onlinebank.exception;

/**
 * 非管理員或無權限的使用者嘗試執行受限操作時拋出。
 */
public class UnauthorizedException extends BankException {
    private static final long serialVersionUID = 1L;

    public UnauthorizedException(String message) {
        super(message);
    }
}
