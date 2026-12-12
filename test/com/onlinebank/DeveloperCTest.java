package com.onlinebank;

import com.onlinebank.model.Account;
import com.onlinebank.model.Admin;
import com.onlinebank.model.BankData;
import com.onlinebank.model.CheckingAccount;
import com.onlinebank.model.Customer;
import com.onlinebank.model.SavingsAccount;
import com.onlinebank.model.Transaction;
import com.onlinebank.model.TransactionType;
import com.onlinebank.service.AdminService;
import com.onlinebank.service.FileStorageService;
import com.onlinebank.service.TransactionHistoryService;
import com.onlinebank.service.TransactionService;

import java.io.File;
import java.util.List;

/**
 * 開發 C 模組驗證測試：FileStorageService 與 TransactionHistoryService。
 */
public class DeveloperCTest {
    private static int checks = 0;

    private static void check(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError("FAILED: " + label);
        }
        checks++;
        System.out.println("PASS: " + label);
    }

    public static void main(String[] args) throws Exception {
        BankData data = new BankData();
        Admin admin = new Admin("admin01", "王管理員", "admin123", "EMP-001");
        Customer cust1 = new Customer("cust01", "林小明", "pass123");
        Customer cust2 = new Customer("cust02", "陳小華", "pass456");
        data.addUser(admin);
        data.addUser(cust1);
        data.addUser(cust2);

        AdminService adminService = new AdminService(data);
        Account acc1 = new SavingsAccount("ACC-1001", "cust01", 5000.0, 0.02);
        Account acc2 = new CheckingAccount("ACC-1002", "cust02", 2000.0, 500.0);
        adminService.openAccountForCustomer(admin, "cust01", acc1);
        adminService.openAccountForCustomer(admin, "cust02", acc2);

        TransactionService txService = new TransactionService(data);
        txService.deposit("ACC-1001", 1000.0);
        txService.withdraw("ACC-1001", 300.0);
        txService.transfer("ACC-1001", "ACC-1002", 500.0);
        txService.deposit("ACC-1001", 200.0);

        TransactionHistoryService historyService = new TransactionHistoryService();

        List<Transaction> all = historyService.getAll(acc1);
        check(all.size() == 4, "getAll count == 4");
        check(all.get(0).getType() == TransactionType.DEPOSIT && all.get(0).getAmount() == 200.0,
                "getAll returns newest first");
        check(all.get(3).getType() == TransactionType.DEPOSIT && all.get(3).getAmount() == 1000.0,
                "getAll returns oldest last");

        List<Transaction> deposits = historyService.filterByType(acc1, TransactionType.DEPOSIT);
        check(deposits.size() == 2, "filterByType DEPOSIT count == 2");
        check(deposits.get(0).getAmount() == 200.0, "filterByType preserves newest-first order");

        List<Transaction> recent2 = historyService.getRecent(acc1, 2);
        check(recent2.size() == 2, "getRecent(2) count == 2");
        check(recent2.get(1).getType() == TransactionType.TRANSFER_OUT, "getRecent(2) second is TRANSFER_OUT");
        check(historyService.getRecent(acc1, 10).size() == 4, "getRecent(10) caps at size");
        check(historyService.getRecent(acc1, 0).isEmpty(), "getRecent(0) is empty");

        File tempFile = File.createTempFile("bank_test_", ".dat");
        tempFile.deleteOnExit();
        FileStorageService storage = new FileStorageService();
        storage.save(data, tempFile.getAbsolutePath());

        BankData loaded = storage.load(tempFile.getAbsolutePath());
        check(loaded.getUser("admin01") instanceof Admin, "loaded admin exists");
        check(loaded.getAccount("ACC-1001").getBalance() == 5400.0, "loaded ACC-1001 balance == 5400.0");
        check(loaded.getAccount("ACC-1002").getBalance() == 2500.0, "loaded ACC-1002 balance == 2500.0");
        check(loaded.getAccount("ACC-1001").getTransactions().size() == 4, "loaded transactions preserved");

        System.out.println("ALL " + checks + " DEVELOPER C CHECKS PASSED");
    }
}
