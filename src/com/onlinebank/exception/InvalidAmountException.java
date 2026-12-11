package com.onlinebank.exception;

/**
 * 交易金額不合法（例如小於或等於 0）時拋出（供開發 B 使用）。
 */
public class InvalidAmountException extends BankException {
    private static final long serialVersionUID = 1L;

    public InvalidAmountException(String message) {
        super(message);
    }
}
