package com.onlinebank.ui;

import com.onlinebank.exception.AccountLockedException;
import com.onlinebank.exception.InvalidLoginException;
import com.onlinebank.model.Admin;
import com.onlinebank.model.BankData;
import com.onlinebank.model.Customer;
import com.onlinebank.model.User;
import com.onlinebank.service.AdminService;
import com.onlinebank.service.AuthService;
import com.onlinebank.service.StorageService;
import com.onlinebank.service.TransactionHistoryService;
import com.onlinebank.service.TransactionService;

import java.io.IOException;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * 終端機互動介面（開發 C 負責）。
 * 統一管理 Scanner 輸入、輸入防呆、登入畫面、角色選單切換與自動存檔。
 */
public class ConsoleUI {
    private final BankData bankData;
    private final AuthService authService;
    private final AdminService adminService;
    private final TransactionService transactionService;
    private final TransactionHistoryService historyService;
    private final StorageService storageService;
    private final String dataFilePath;

    private final Scanner scanner;
    private final CustomerMenu customerMenu;
    private final AdminMenu adminMenu;

    public ConsoleUI(BankData bankData,
                     AuthService authService,
                     AdminService adminService,
                     TransactionService transactionService,
                     TransactionHistoryService historyService,
                     StorageService storageService,
                     String dataFilePath) {
        this.bankData = bankData;
        this.authService = authService;
        this.adminService = adminService;
        this.transactionService = transactionService;
        this.historyService = historyService;
        this.storageService = storageService;
        this.dataFilePath = dataFilePath;
        this.scanner = new Scanner(System.in);
        this.customerMenu = new CustomerMenu(this, transactionService, historyService);
        this.adminMenu = new AdminMenu(this, adminService);
    }

    /**
     * 啟動 CLI 主迴圈：登入 -> 依角色進入對應選單 -> 登出後回到登入畫面或離開系統。
     */
    public void start() {
        System.out.println("==========================================");
        System.out.println("     歡迎使用網路銀行管理系統 (Online Bank)   ");
        System.out.println("==========================================");

        boolean running = true;
        while (running) {
            System.out.println("\n--- 主畫面 ---");
            System.out.println("1. 登入系統");
            System.out.println("0. 離開系統");
            String choice = readLine("請選擇功能: ");

            if (choice == null || "0".equals(choice)) {
                saveData();
                System.out.println("感謝使用網路銀行管理系統，再見！");
                running = false;
            } else if ("1".equals(choice)) {
                handleLogin();
            } else {
                System.out.println("無效的選項，請輸入 1 或 0。");
            }
        }
    }

    private void handleLogin() {
        System.out.println("\n--- 使用者登入 ---");
        String userId = readNonEmptyLine("請輸入使用者 ID (輸入 0 返回): ");
        if (userId == null || "0".equals(userId)) {
            return;
        }
        String password = readNonEmptyLine("請輸入密碼: ");
        if (password == null) {
            return;
        }

        try {
            User loggedInUser = authService.login(userId, password);
            // 登入成功會重設失敗次數，先儲存狀態
            saveData();
            System.out.println("\n登入成功！歡迎，" + loggedInUser.getName() + " (" + loggedInUser.getRole() + ")");

            if (loggedInUser instanceof Customer) {
                customerMenu.show((Customer) loggedInUser);
            } else if (loggedInUser instanceof Admin) {
                adminMenu.show((Admin) loggedInUser);
            } else {
                System.out.println("不支援的使用者角色，已自動登出。");
            }
        } catch (InvalidLoginException | AccountLockedException e) {
            // 登入失敗會累計失敗次數或鎖定帳號，需即時寫入檔案保留狀態
            saveData();
            System.out.println("登入失敗：" + e.getMessage());
        }
    }

    /**
     * 將目前系統資料寫入檔案；若存檔失敗僅顯示錯誤訊息，不讓程式閃退。
     */
    void saveData() {
        try {
            storageService.save(bankData, dataFilePath);
        } catch (IOException e) {
            System.out.println("警告：系統資料存檔失敗（" + e.getMessage() + "）");
        }
    }

    /**
     * 讀取單行輸入並去除前後空白；若輸入串流結束則回傳 null。
     */
    String readLine(String prompt) {
        System.out.print(prompt);
        try {
            if (!scanner.hasNextLine()) {
                return null;
            }
            return scanner.nextLine().trim();
        } catch (NoSuchElementException | IllegalStateException e) {
            return null;
        }
    }

    /**
     * 讀取不可為空白的字串，允許輸入 0 取消（由呼叫端決定是否支援）。
     */
    String readNonEmptyLine(String prompt) {
        while (true) {
            String input = readLine(prompt);
            if (input == null) {
                return null;
            }
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("輸入不可為空白，請重新輸入。");
        }
    }

    /**
     * 讀取正數金額（> 0），捕捉非數字與空白輸入，回傳 null 代表使用者取消或串流結束。
     */
    Double readPositiveAmount(String prompt) {
        while (true) {
            String input = readLine(prompt + " (輸入 0 取消): ");
            if (input == null || "0".equals(input)) {
                return null;
            }
            if (input.isEmpty()) {
                System.out.println("金額不可為空白，請重新輸入。");
                continue;
            }
            try {
                double value = Double.parseDouble(input);
                if (!Double.isFinite(value) || value <= 0) {
                    System.out.println("金額必須為大於 0 的有效數字，請重新輸入。");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("輸入格式錯誤：請輸入有效數字（不可包含英文字母或符號）。");
            }
        }
    }

    /**
     * 讀取非負數值（>= 0），適用於初始餘額、年利率與透支額度。
     */
    Double readNonNegativeDouble(String prompt) {
        while (true) {
            String input = readLine(prompt + " (輸入 cancel 取消): ");
            if (input == null || "cancel".equalsIgnoreCase(input)) {
                return null;
            }
            if (input.isEmpty()) {
                System.out.println("數值不可為空白，請重新輸入。");
                continue;
            }
            try {
                double value = Double.parseDouble(input);
                if (!Double.isFinite(value) || value < 0) {
                    System.out.println("數值必須為大於或等於 0 的有效數字，請重新輸入。");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("輸入格式錯誤：請輸入有效數字。");
            }
        }
    }

    /**
     * 讀取正整數（> 0），回傳 null 代表取消或串流結束。
     */
    Integer readPositiveInt(String prompt) {
        while (true) {
            String input = readLine(prompt + " (輸入 0 取消): ");
            if (input == null || "0".equals(input)) {
                return null;
            }
            if (input.isEmpty()) {
                System.out.println("輸入不可為空白，請重新輸入。");
                continue;
            }
            try {
                int value = Integer.parseInt(input);
                if (value <= 0) {
                    System.out.println("請輸入大於 0 的整數。");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("輸入格式錯誤：請輸入正整數。");
            }
        }
    }
}
