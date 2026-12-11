package com.onlinebank.exception;

/**
 * 登入失敗時拋出（使用者 ID 不存在或密碼錯誤）。
 */
public class InvalidLoginException extends BankException {
    private static final long serialVersionUID = 1L;

    public InvalidLoginException(String message) {
        super(message);
    }
}
