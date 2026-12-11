package com.onlinebank.exception;

/**
 * 銀行帳戶餘額不足（含透支額度不足）時拋出（供開發 B 使用）。
 */
public class InsufficientBalanceException extends BankException {
    private static final long serialVersionUID = 1L;

    public InsufficientBalanceException(String message) {
        super(message);
    }
}
