package com.onlinebank;

import com.onlinebank.exception.BankException;
import com.onlinebank.model.Account;
import com.onlinebank.model.Admin;
import com.onlinebank.model.BankData;
import com.onlinebank.model.CheckingAccount;
import com.onlinebank.model.Customer;
import com.onlinebank.model.SavingsAccount;
import com.onlinebank.service.AdminService;
import com.onlinebank.service.AuthService;
import com.onlinebank.service.FileStorageService;
import com.onlinebank.service.StorageService;
import com.onlinebank.service.TransactionHistoryService;
import com.onlinebank.service.TransactionService;
import com.onlinebank.ui.ConsoleUI;
import com.onlinebank.ui.SwingUI;

import java.io.File;
import java.io.IOException;

/**
 * 系統主程式入口（開發 C 整合版本）。
 * 啟動時讀取 bank_data.dat（若不存在則初始化預設資料），再啟動 ConsoleUI 互動選單。
 */
public class Main {
    private static final String DATA_FILE_PATH = FileStorageService.DEFAULT_FILE_PATH;

    public static void main(String[] args) {
        StorageService storageService = new FileStorageService();
        BankData bankData = loadOrInitializeData(storageService, DATA_FILE_PATH);

        AuthService authService = new AuthService(bankData);
        AdminService adminService = new AdminService(bankData);
        TransactionService transactionService = new TransactionService(bankData);
        TransactionHistoryService historyService = new TransactionHistoryService();

        boolean useCli = args != null && args.length > 0 && "--cli".equalsIgnoreCase(args[0]);
        if (useCli) {
            ConsoleUI ui = new ConsoleUI(
                    bankData,
                    authService,
                    adminService,
                    transactionService,
                    historyService,
                    storageService,
                    DATA_FILE_PATH
            );
            ui.start();
        } else {
            SwingUI ui = new SwingUI(
                    bankData,
                    authService,
                    adminService,
                    transactionService,
                    historyService,
                    storageService,
                    DATA_FILE_PATH
            );
            ui.start();
        }
    }

    private static BankData loadOrInitializeData(StorageService storageService, String filePath) {
        File dataFile = new File(filePath);
        if (dataFile.exists()) {
            try {
                return storageService.load(filePath);
            } catch (IOException | ClassNotFoundException e) {
                System.err.println("Warning: Failed to load data file " + filePath + " (" + e.getMessage() + "). Using default data.");
            }
        }

        BankData defaultData = createDefaultBankData();
        if (!dataFile.exists()) {
            try {
                storageService.save(defaultData, filePath);
            } catch (IOException e) {
                System.err.println("Warning: Failed to save initial data file (" + e.getMessage() + ").");
            }
        }
        return defaultData;
    }

    private static BankData createDefaultBankData() {
        BankData bankData = new BankData();
        Admin defaultAdmin = new Admin("admin01", "Admin Wang", "admin123", "EMP-001");
        Customer cust1 = new Customer("cust01", "Ming Lin", "pass123");
        Customer cust2 = new Customer("cust02", "Hua Chen", "pass456");

        bankData.addUser(defaultAdmin);
        bankData.addUser(cust1);
        bankData.addUser(cust2);

        AdminService adminService = new AdminService(bankData);
        try {
            Account acc1 = new SavingsAccount("ACC-1001", "cust01", 5000.0, 0.02);
            Account acc2 = new CheckingAccount("ACC-1002", "cust01", 2000.0, 500.0);
            Account acc3 = new SavingsAccount("ACC-1003", "cust02", 3000.0, 0.02);

            adminService.openAccountForCustomer(defaultAdmin, "cust01", acc1);
            adminService.openAccountForCustomer(defaultAdmin, "cust01", acc2);
            adminService.openAccountForCustomer(defaultAdmin, "cust02", acc3);
        } catch (BankException e) {
            throw new IllegalStateException("Failed to initialize default accounts: " + e.getMessage(), e);
        }

        return bankData;
    }
}
