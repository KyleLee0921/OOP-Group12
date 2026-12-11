package com.onlinebank.model;

/**
 * 交易類型列舉（供開發 B 與開發 C 共用）。
 */
public enum TransactionType {
    DEPOSIT,
    WITHDRAWAL,
    TRANSFER_IN,
    TRANSFER_OUT,
    INTEREST
}
