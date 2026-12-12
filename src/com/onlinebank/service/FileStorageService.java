package com.onlinebank.service;

import com.onlinebank.model.BankData;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * 負責將整個系統的資料 (BankData) 存成實體檔案，以及從檔案讀回資料。
 * 實作 StorageService 介面。
 */
public class FileStorageService implements StorageService {

    // 預設的存檔檔名（任務規定固定為 bank_data.dat）
    public static final String DEFAULT_FILE_PATH = "bank_data.dat";

    /**
     * 存檔功能：將 BankData 物件序列化並寫入指定檔案。
     * 為了避免寫到一半程式當機導致原本的舊檔毀損，採用「先寫入暫存檔，成功後再改名覆蓋」的做法。
     *
     * @param data     要儲存的銀行總資料
     * @param filePath 目標檔案路徑（若沒傳或傳空白，則使用預設檔名 bank_data.dat）
     * @throws IOException 當寫檔失敗時拋出例外，交給 UI 層顯示錯誤訊息
     */
    @Override
    public void save(BankData data, String filePath) throws IOException {
        // 1. 防呆檢查：如果傳進來的資料是空的，直接丟出錯誤
        if (data == null) {
            throw new IllegalArgumentException("BankData to save cannot be null");
        }

        // 2. 決定實際要存檔的路徑（如果呼叫者傳 null 或空字串，就用預設檔名）
        String actualPath = (filePath == null || filePath.trim().isEmpty())
                ? DEFAULT_FILE_PATH
                : filePath.trim();

        File targetFile = new File(actualPath);
        // 建立一個暫存檔物件，檔名例如 "bank_data.dat.tmp"
        File tempFile = new File(actualPath + ".tmp");

        // 3. 如果目標檔案放在某個資料夾內（例如 "data/bank_data.dat"），先確保該資料夾存在
        File parentDir = targetFile.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs(); // 自動建立不存在的資料夾
        }

        try {
            // 4. 開啟檔案輸出串流，把 Java 物件轉成位元組寫進「暫存檔」
            // 使用 try (...) 語法，結束時 Java 會自動幫我們關閉檔案串流，不用手動寫 close()
            // BufferedOutputStream 的作用是加上緩衝區，讓寫入硬碟的速度更快
            try (ObjectOutputStream oos = new ObjectOutputStream(
                    new BufferedOutputStream(new FileOutputStream(tempFile)))) {

                oos.writeObject(data); // 將整個 BankData 物件寫入暫存檔
                oos.flush();           // 強制把緩衝區內剩餘的資料全部寫進硬碟
            }

            // 5. 暫存檔已經完整寫好了，現在把「暫存檔」改名並覆蓋掉原本的「正式檔案」
            // REPLACE_EXISTING 代表如果原本已經有 bank_data.dat，就直接覆蓋它
            Files.move(tempFile.toPath(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);

        } catch (IOException e) {
            // 6. 如果存檔過程中發生任何硬碟錯誤，把寫到一半的垃圾暫存檔刪掉，保持目錄乾淨
            if (tempFile.exists()) {
                tempFile.delete();
            }
            // 把例外往外拋給 UI 層處理（任務規定：不可讓程式直接閃退，要拋出 IOException）
            throw e;
        }
    }

    /**
     * 讀檔功能：從指定檔案讀取位元組，並還原成 BankData 物件。
     *
     * @param filePath 要讀取的檔案路徑
     * @return 還原後的 BankData 物件
     * @throws IOException            當檔案不存在或讀取失敗時拋出
     * @throws ClassNotFoundException 當檔案內的類別版本與目前程式不符時拋出
     */
    @Override
    public BankData load(String filePath) throws IOException, ClassNotFoundException {
        // 1. 決定實際要讀取的檔案路徑
        String actualPath = (filePath == null || filePath.trim().isEmpty())
                ? DEFAULT_FILE_PATH
                : filePath.trim();

        File targetFile = new File(actualPath);

        // 2. 開啟檔案輸入串流，從硬碟讀取檔案並還原成 Java 物件
        // try (...) 會在讀取完畢後自動關閉檔案
        try (ObjectInputStream ois = new ObjectInputStream(
                new BufferedInputStream(new FileInputStream(targetFile)))) {

            // readObject() 回傳的是最上層的 Object 型態
            Object obj = ois.readObject();

            // 3. 檢查讀出來的東西是不是我們要的 BankData 型態，避免讀錯檔案導致轉型當機
            if (obj instanceof BankData) {
                return (BankData) obj; // 強制轉型成 BankData 並回傳
            } else {
                throw new IOException("Invalid file format: content is not a valid BankData object");
            }
        }
    }
}
