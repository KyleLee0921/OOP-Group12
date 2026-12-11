package com.onlinebank.service;

import com.onlinebank.model.BankData;

import java.io.IOException;

/**
 * 資料持久化介面（供開發 C 使用 Java 原生 Serializable 實作）。
 * 建議實作類別名稱：FileStorageService（使用 ObjectOutputStream / ObjectInputStream）。
 */
public interface StorageService {

    /**
     * 將整個系統資料（BankData）序列化儲存至指定檔案路徑。
     */
    void save(BankData data, String filePath) throws IOException;

    /**
     * 從指定檔案路徑反序列化讀取系統資料（BankData）。
     */
    BankData load(String filePath) throws IOException, ClassNotFoundException;
}
