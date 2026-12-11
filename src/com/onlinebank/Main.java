package com.onlinebank;

import com.onlinebank.exception.AccountFrozenException;
import com.onlinebank.exception.AccountLockedException;
import com.onlinebank.exception.BankException;
import com.onlinebank.exception.InsufficientBalanceException;
import com.onlinebank.exception.InvalidAmountException;
import com.onlinebank.exception.InvalidLoginException;
import com.onlinebank.exception.UnauthorizedException;
import com.onlinebank.model.Account;
import com.onlinebank.model.Admin;
import com.onlinebank.model.BankData;
import com.onlinebank.model.Customer;
import com.onlinebank.model.Transaction;
import com.onlinebank.model.TransactionType;
import com.onlinebank.model.User;
import com.onlinebank.service.AdminService;
import com.onlinebank.service.AuthService;

/**
 * 系統主程式入口（開發 A 初始整合與驗證版本）。
 * 建立預設測試資料，並驗證：登入、3 次錯誤鎖定、非管理員無法解鎖、管理員解鎖、1 對多開戶與凍結/解凍功能。
 * 未來開發 C 完成 CLI 選單後，可在此直接啟動 CLI 介面。
 */
public class Main {

    /**
     * 暫時測試用帳戶子類別（待開發 B 完成 SavingsAccount / CheckingAccount 後即可替換）。
     */
    private static class BasicTestAccount extends Account {
        private static final long serialVersionUID = 1L;
        private final String typeLabel;

        public BasicTestAccount(String accountNumber, String ownerUserId, double initialBalance, String typeLabel) {
            super(accountNumber, ownerUserId, initialBalance);
            this.typeLabel = typeLabel;
        }

        @Override
        public String getAccountType() {
            return typeLabel;
        }

        @Override
        public void withdraw(double amount)
                throws AccountFrozenException, InvalidAmountException, InsufficientBalanceException {
            validateActive();
            validatePositiveAmount(amount);
            if (getBalance() < amount) {
                throw new InsufficientBalanceException("餘額不足，目前餘額: " + getBalance());
            }
            adjustBalance(-amount);
            addTransaction(new Transaction(
                    TransactionType.WITHDRAWAL,
                    amount,
                    getAccountNumber(),
                    null,
                    getBalance(),
                    "測試帳戶提款"
            ));
        }

        @Override
        public double calculateInterest() {
            return 0.0;
        }
    }

    public static void main(String[] args) {
        System.out.println("=== Online Bank Administration System — 開發 A 基礎架構驗證 ===");

        // 1. 建立共用資料容器與預設測試帳號
        BankData bankData = new BankData();
        Admin defaultAdmin = new Admin("admin01", "王管理員", "admin123", "EMP-001");
        Customer defaultCustomer1 = new Customer("cust01", "林小明", "pass123");
        Customer defaultCustomer2 = new Customer("cust02", "陳小華", "pass456");

        bankData.addUser(defaultAdmin);
        bankData.addUser(defaultCustomer1);
        bankData.addUser(defaultCustomer2);

        AuthService authService = new AuthService(bankData);
        AdminService adminService = new AdminService(bankData);

        try {
            // 2. 驗證管理員登入
            User loggedInAdmin = authService.login("admin01", "admin123");
            System.out.println("\n[測試 1] 管理員登入成功: " + loggedInAdmin);

            // 3. 驗證 1 對多開戶（為 cust01 開立 2 個帳戶）
            Account acc1 = new BasicTestAccount("ACC-1001", "cust01", 5000.0, "TEST_SAVINGS");
            Account acc2 = new BasicTestAccount("ACC-1002", "cust01", 2000.0, "TEST_CHECKING");
            adminService.openAccountForCustomer(loggedInAdmin, "cust01", acc1);
            adminService.openAccountForCustomer(loggedInAdmin, "cust01", acc2);
            System.out.println("[測試 2] 已為 cust01 開立 2 個帳戶，目前持有帳戶數: "
                    + defaultCustomer1.getAccounts().size());

            // 4. 驗證密碼連續錯誤 3 次自動鎖定
            System.out.println("\n[測試 3] 測試 cust01 連續輸入錯誤密碼 3 次:");
            for (int i = 1; i <= 3; i++) {
                try {
                    authService.login("cust01", "wrong_pass");
                } catch (InvalidLoginException | AccountLockedException e) {
                    System.out.println("  第 " + i + " 次失敗 -> " + e.getMessage());
                }
            }

            // 5. 驗證非管理員（cust02）不可解鎖帳號
            System.out.println("\n[測試 4] 測試非管理員嘗試解鎖 cust01:");
            try {
                adminService.unlockUser(defaultCustomer2, "cust01");
            } catch (UnauthorizedException e) {
                System.out.println("  成功攔截 -> " + e.getMessage());
            }

            // 6. 驗證管理員解鎖後，cust01 可正常登入
            adminService.unlockUser(loggedInAdmin, "cust01");
            User unlockedCustomer = authService.login("cust01", "pass123");
            System.out.println("[測試 5] 管理員解鎖後 cust01 登入成功: " + unlockedCustomer);

            // 7. 驗證凍結 / 解凍帳戶
            System.out.println("\n[測試 6] 測試凍結與解凍帳戶 ACC-1001:");
            adminService.freezeAccount(loggedInAdmin, "ACC-1001");
            try {
                acc1.deposit(1000.0);
            } catch (AccountFrozenException e) {
                System.out.println("  凍結中存款被攔截 -> " + e.getMessage());
            }
            adminService.unfreezeAccount(loggedInAdmin, "ACC-1001");
            acc1.deposit(1000.0);
            System.out.println("  解凍後存款 1000 成功，最新餘額: " + acc1.getBalance());

            // 8. 檢視全系統使用者與帳戶清單
            System.out.println("\n[測試 7] 管理員檢視全系統使用者清單:");
            for (User u : adminService.getAllUsers(loggedInAdmin)) {
                System.out.println("  - " + u);
            }
            System.out.println("[測試 8] 管理員檢視全系統帳戶清單:");
            for (Account a : adminService.getAllAccounts(loggedInAdmin)) {
                System.out.println("  - " + a);
            }

            System.out.println("\n=== 所有開發 A 基礎架構驗證通過！ ===");

        } catch (BankException e) {
            System.err.println("驗證過程中發生未預期錯誤: " + e.getMessage());
        }
    }
}
