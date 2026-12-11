package com.onlinebank.exception;

/**
 * 線上銀行系統的基礎自訂例外類別（Checked Exception）。
 * 所有業務邏輯相關的例外都繼承此類別，方便 UI 層統一攔截處理。
 */
public class BankException extends Exception {
    private static final long serialVersionUID = 1L;

    public BankException(String message) {
        super(message);
    }

    public BankException(String message, Throwable cause) {
        super(message, cause);
    }
}
