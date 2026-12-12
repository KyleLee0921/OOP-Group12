package com.onlinebank.ui;

import com.onlinebank.exception.BankException;
import com.onlinebank.model.Account;
import com.onlinebank.model.Admin;
import com.onlinebank.model.CheckingAccount;
import com.onlinebank.model.SavingsAccount;
import com.onlinebank.model.User;
import com.onlinebank.service.AdminService;

import java.util.List;

/**
 * 管理員功能選單（開發 C 負責）。
 * 提供新增客戶、開立活存/支票帳戶、凍結/解凍帳戶、解鎖使用者與檢視清單等功能。
 */
public class AdminMenu {
    private static final String ACCOUNT_PREFIX = "ACC-";
    private static final int DEFAULT_START_NUMBER = 1001;

    private final ConsoleUI ui;
    private final AdminService adminService;

    public AdminMenu(ConsoleUI ui, AdminService adminService) {
        this.ui = ui;
        this.adminService = adminService;
    }

    /**
     * 顯示管理員選單並處理操作直到登出。
     */
    public void show(Admin admin) {
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println("\n=== 管理員選單 [" + admin.getName() + " / " + admin.getEmployeeId() + "] ===");
            System.out.println("1. 新增客戶");
            System.out.println("2. 為客戶開立銀行帳戶");
            System.out.println("3. 凍結帳戶");
            System.out.println("4. 解凍帳戶");
            System.out.println("5. 解鎖被鎖定的使用者");
            System.out.println("6. 檢視所有使用者");
            System.out.println("7. 檢視所有帳戶");
            System.out.println("0. 登出");

            String choice = ui.readLine("請選擇功能: ");
            if (choice == null || "0".equals(choice)) {
                System.out.println("已登出管理員帳號。");
                loggedIn = false;
                continue;
            }

            switch (choice) {
                case "1":
                    handleRegisterCustomer(admin);
                    break;
                case "2":
                    handleOpenAccount(admin);
                    break;
                case "3":
                    handleFreezeAccount(admin);
                    break;
                case "4":
                    handleUnfreezeAccount(admin);
                    break;
                case "5":
                    handleUnlockUser(admin);
                    break;
                case "6":
                    handleListUsers(admin);
                    break;
                case "7":
                    handleListAccounts(admin);
                    break;
                default:
                    System.out.println("無效的選項，請重新輸入。");
                    break;
            }
        }
    }

    private void handleRegisterCustomer(Admin admin) {
        System.out.println("\n--- 新增客戶 ---");
        String userId = ui.readNonEmptyLine("請輸入客戶 ID (輸入 0 取消): ");
        if (userId == null || "0".equals(userId)) {
            return;
        }
        String name = ui.readNonEmptyLine("請輸入客戶姓名: ");
        if (name == null) {
            return;
        }
        String password = ui.readNonEmptyLine("請輸入初始密碼: ");
        if (password == null) {
            return;
        }

        try {
            User customer = adminService.registerCustomer(admin, userId, name, password);
            ui.saveData();
            System.out.println("新增客戶成功：" + customer);
        } catch (BankException | IllegalArgumentException e) {
            System.out.println("新增客戶失敗：" + e.getMessage());
        }
    }

    private void handleOpenAccount(Admin admin) {
        System.out.println("\n--- 為客戶開立銀行帳戶 ---");
        String customerUserId = ui.readNonEmptyLine("請輸入客戶 ID (輸入 0 取消): ");
        if (customerUserId == null || "0".equals(customerUserId)) {
            return;
        }

        System.out.println("請選擇帳戶類型：");
        System.out.println("1. 活期存款帳戶 (SavingsAccount)");
        System.out.println("2. 支票帳戶 (CheckingAccount)");
        System.out.println("0. 取消");
        String typeChoice = ui.readLine("請選擇: ");
        if (typeChoice == null || "0".equals(typeChoice)) {
            return;
        }
        if (!"1".equals(typeChoice) && !"2".equals(typeChoice)) {
            System.out.println("無效的帳戶類型。");
            return;
        }

        String suggestedNumber;
        try {
            suggestedNumber = generateNextAccountNumber(admin);
        } catch (BankException e) {
            System.out.println("操作失敗：" + e.getMessage());
            return;
        }

        String inputAccountNo = ui.readLine("請輸入銀行帳號 (直接按 Enter 自動產生 " + suggestedNumber + "): ");
        if (inputAccountNo == null) {
            return;
        }
        String accountNumber = inputAccountNo.isEmpty() ? suggestedNumber : inputAccountNo;

        Double initialBalance = ui.readNonNegativeDouble("請輸入初始餘額");
        if (initialBalance == null) {
            return;
        }

        try {
            Account newAccount;
            if ("1".equals(typeChoice)) {
                Double interestRate = ui.readNonNegativeDouble("請輸入年利率 (例如 0.02 代表 2%)");
                if (interestRate == null) {
                    return;
                }
                newAccount = new SavingsAccount(accountNumber, customerUserId, initialBalance, interestRate);
            } else {
                Double overdraftLimit = ui.readNonNegativeDouble("請輸入透支額度 (例如 5000)");
                if (overdraftLimit == null) {
                    return;
                }
                newAccount = new CheckingAccount(accountNumber, customerUserId, initialBalance, overdraftLimit);
            }

            Account created = adminService.openAccountForCustomer(admin, customerUserId, newAccount);
            ui.saveData();
            System.out.println("開戶成功：" + created);
        } catch (BankException | IllegalArgumentException e) {
            System.out.println("開戶失敗：" + e.getMessage());
        }
    }

    private String generateNextAccountNumber(Admin admin) throws BankException {
        List<Account> accounts = adminService.getAllAccounts(admin);
        int maxNumber = DEFAULT_START_NUMBER - 1;
        for (Account acc : accounts) {
            String accNo = acc.getAccountNumber();
            if (accNo.startsWith(ACCOUNT_PREFIX)) {
                String suffix = accNo.substring(ACCOUNT_PREFIX.length());
                try {
                    int num = Integer.parseInt(suffix);
                    if (num > maxNumber) {
                        maxNumber = num;
                    }
                } catch (NumberFormatException ignored) {
                    // 非純數字流水號略過
                }
            }
        }
        return ACCOUNT_PREFIX + (maxNumber + 1);
    }

    private void handleFreezeAccount(Admin admin) {
        System.out.println("\n--- 凍結帳戶 ---");
        String accountNumber = ui.readNonEmptyLine("請輸入欲凍結的帳號 (輸入 0 取消): ");
        if (accountNumber == null || "0".equals(accountNumber)) {
            return;
        }

        try {
            adminService.freezeAccount(admin, accountNumber);
            ui.saveData();
            System.out.println("帳戶 " + accountNumber + " 已成功凍結。");
        } catch (BankException e) {
            System.out.println("凍結失敗：" + e.getMessage());
        }
    }

    private void handleUnfreezeAccount(Admin admin) {
        System.out.println("\n--- 解凍帳戶 ---");
        String accountNumber = ui.readNonEmptyLine("請輸入欲解凍的帳號 (輸入 0 取消): ");
        if (accountNumber == null || "0".equals(accountNumber)) {
            return;
        }

        try {
            adminService.unfreezeAccount(admin, accountNumber);
            ui.saveData();
            System.out.println("帳戶 " + accountNumber + " 已成功解除凍結。");
        } catch (BankException e) {
            System.out.println("解凍失敗：" + e.getMessage());
        }
    }

    private void handleUnlockUser(Admin admin) {
        System.out.println("\n--- 解鎖使用者 ---");
        String userId = ui.readNonEmptyLine("請輸入欲解鎖的使用者 ID (輸入 0 取消): ");
        if (userId == null || "0".equals(userId)) {
            return;
        }

        try {
            adminService.unlockUser(admin, userId);
            ui.saveData();
            System.out.println("使用者 " + userId + " 已成功解除鎖定。");
        } catch (BankException e) {
            System.out.println("解鎖失敗：" + e.getMessage());
        }
    }

    private void handleListUsers(Admin admin) {
        try {
            List<User> users = adminService.getAllUsers(admin);
            System.out.println("\n--- 全系統使用者清單 (共 " + users.size() + " 筆) ---");
            for (User u : users) {
                System.out.println("  " + u);
            }
        } catch (BankException e) {
            System.out.println("查詢失敗：" + e.getMessage());
        }
    }

    private void handleListAccounts(Admin admin) {
        try {
            List<Account> accounts = adminService.getAllAccounts(admin);
            System.out.println("\n--- 全系統帳戶清單 (共 " + accounts.size() + " 筆) ---");
            if (accounts.isEmpty()) {
                System.out.println("  目前尚無任何銀行帳戶。");
                return;
            }
            for (Account acc : accounts) {
                System.out.println("  " + acc);
            }
        } catch (BankException e) {
            System.out.println("查詢失敗：" + e.getMessage());
        }
    }
}
