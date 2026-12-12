package com.onlinebank.ui;

import com.onlinebank.exception.BankException;
import com.onlinebank.model.Account;
import com.onlinebank.model.CheckingAccount;
import com.onlinebank.model.Customer;
import com.onlinebank.model.SavingsAccount;
import com.onlinebank.model.Transaction;
import com.onlinebank.model.TransactionType;
import com.onlinebank.service.TransactionHistoryService;
import com.onlinebank.service.TransactionService;

import java.util.List;
import java.util.Optional;

/**
 * 客戶功能選單（開發 C 負責）。
 * 所有帳戶操作前皆嚴格檢查目標/來源帳戶是否屬於當前登入客戶。
 */
public class CustomerMenu {
    private final ConsoleUI ui;
    private final TransactionService transactionService;
    private final TransactionHistoryService historyService;

    public CustomerMenu(ConsoleUI ui,
                        TransactionService transactionService,
                        TransactionHistoryService historyService) {
        this.ui = ui;
        this.transactionService = transactionService;
        this.historyService = historyService;
    }

    /**
     * 顯示客戶選單並處理操作直到登出。
     */
    public void show(Customer customer) {
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println("\n=== 客戶選單 [" + customer.getName() + " / " + customer.getUserId() + "] ===");
            System.out.println("1. 查看名下所有帳戶與餘額");
            System.out.println("2. 存款");
            System.out.println("3. 提款");
            System.out.println("4. 轉帳");
            System.out.println("5. 查詢交易明細");
            System.out.println("6. 修改密碼");
            System.out.println("0. 登出");

            String choice = ui.readLine("請選擇功能: ");
            if (choice == null || "0".equals(choice)) {
                System.out.println("已登出客戶帳號。");
                loggedIn = false;
                continue;
            }

            switch (choice) {
                case "1":
                    showMyAccounts(customer);
                    break;
                case "2":
                    handleDeposit(customer);
                    break;
                case "3":
                    handleWithdraw(customer);
                    break;
                case "4":
                    handleTransfer(customer);
                    break;
                case "5":
                    handleTransactionHistory(customer);
                    break;
                case "6":
                    handleChangePassword(customer);
                    break;
                default:
                    System.out.println("無效的選項，請重新輸入。");
                    break;
            }
        }
    }

    private void showMyAccounts(Customer customer) {
        List<Account> accounts = customer.getAccounts();
        System.out.println("\n--- 我的帳戶清單 ---");
        if (accounts.isEmpty()) {
            System.out.println("您目前尚無任何銀行帳戶，請聯繫管理員開戶。");
            return;
        }
        for (Account acc : accounts) {
            String extraInfo = formatAccountExtraInfo(acc);
            System.out.printf("  %s%s%n", acc.toString(), extraInfo);
        }
    }

    private String formatAccountExtraInfo(Account account) {
        if (account instanceof SavingsAccount) {
            SavingsAccount sa = (SavingsAccount) account;
            return String.format(" | 年利率=%.2f%%, 預估年息=%.2f",
                    sa.getInterestRate() * 100, sa.calculateInterest());
        } else if (account instanceof CheckingAccount) {
            CheckingAccount ca = (CheckingAccount) account;
            return String.format(" | 透支額度=%.2f", ca.getOverdraftLimit());
        }
        return "";
    }

    private void handleDeposit(Customer customer) {
        Account account = promptOwnedAccount(customer, "請輸入欲存款的帳號");
        if (account == null) {
            return;
        }
        Double amount = ui.readPositiveAmount("請輸入存款金額");
        if (amount == null) {
            return;
        }

        try {
            transactionService.deposit(account.getAccountNumber(), amount);
            ui.saveData();
            System.out.printf("存款成功！帳號 %s 目前餘額：%.2f%n",
                    account.getAccountNumber(),
                    transactionService.getBalance(account.getAccountNumber()));
        } catch (BankException e) {
            System.out.println("存款失敗：" + e.getMessage());
        }
    }

    private void handleWithdraw(Customer customer) {
        Account account = promptOwnedAccount(customer, "請輸入欲提款的帳號");
        if (account == null) {
            return;
        }
        Double amount = ui.readPositiveAmount("請輸入提款金額");
        if (amount == null) {
            return;
        }

        try {
            transactionService.withdraw(account.getAccountNumber(), amount);
            ui.saveData();
            System.out.printf("提款成功！帳號 %s 目前餘額：%.2f%n",
                    account.getAccountNumber(),
                    transactionService.getBalance(account.getAccountNumber()));
        } catch (BankException e) {
            System.out.println("提款失敗：" + e.getMessage());
        }
    }

    private void handleTransfer(Customer customer) {
        Account source = promptOwnedAccount(customer, "請輸入轉出（來源）帳號");
        if (source == null) {
            return;
        }
        String targetAccountNumber = ui.readNonEmptyLine("請輸入轉入（目標）帳號 (輸入 0 取消): ");
        if (targetAccountNumber == null || "0".equals(targetAccountNumber)) {
            return;
        }
        Double amount = ui.readPositiveAmount("請輸入轉帳金額");
        if (amount == null) {
            return;
        }

        try {
            transactionService.transfer(source.getAccountNumber(), targetAccountNumber, amount);
            ui.saveData();
            System.out.printf("轉帳成功！已從 %s 轉出 %.2f 至 %s，目前餘額：%.2f%n",
                    source.getAccountNumber(),
                    amount,
                    targetAccountNumber,
                    transactionService.getBalance(source.getAccountNumber()));
        } catch (BankException e) {
            System.out.println("轉帳失敗：" + e.getMessage());
        }
    }

    private void handleTransactionHistory(Customer customer) {
        Account account = promptOwnedAccount(customer, "請輸入欲查詢明細的帳號");
        if (account == null) {
            return;
        }

        System.out.println("\n--- 明細查詢方式 ---");
        System.out.println("1. 查看全部交易紀錄（由新到舊）");
        System.out.println("2. 依交易類型篩選");
        System.out.println("3. 查看最近 N 筆紀錄");
        System.out.println("0. 返回");

        String choice = ui.readLine("請選擇查詢方式: ");
        if (choice == null || "0".equals(choice)) {
            return;
        }

        List<Transaction> records;
        switch (choice) {
            case "1":
                records = historyService.getAll(account);
                break;
            case "2":
                TransactionType type = promptTransactionType();
                if (type == null) {
                    return;
                }
                records = historyService.filterByType(account, type);
                break;
            case "3":
                Integer n = ui.readPositiveInt("請輸入欲查詢的筆數 N");
                if (n == null) {
                    return;
                }
                records = historyService.getRecent(account, n);
                break;
            default:
                System.out.println("無效的選項。");
                return;
        }

        System.out.println("\n--- 帳號 " + account.getAccountNumber() + " 交易明細 ---");
        if (records.isEmpty()) {
            System.out.println("查無符合條件的交易紀錄。");
            return;
        }
        for (Transaction tx : records) {
            System.out.println("  " + tx.toString());
        }
    }

    private TransactionType promptTransactionType() {
        System.out.println("請選擇交易類型：");
        System.out.println("1. 存款 (DEPOSIT)");
        System.out.println("2. 提款 (WITHDRAWAL)");
        System.out.println("3. 轉入 (TRANSFER_IN)");
        System.out.println("4. 轉出 (TRANSFER_OUT)");
        System.out.println("5. 利息 (INTEREST)");
        System.out.println("0. 取消");

        String input = ui.readLine("請選擇: ");
        if (input == null || "0".equals(input)) {
            return null;
        }
        switch (input) {
            case "1":
                return TransactionType.DEPOSIT;
            case "2":
                return TransactionType.WITHDRAWAL;
            case "3":
                return TransactionType.TRANSFER_IN;
            case "4":
                return TransactionType.TRANSFER_OUT;
            case "5":
                return TransactionType.INTEREST;
            default:
                System.out.println("無效的交易類型選項。");
                return null;
        }
    }

    private void handleChangePassword(Customer customer) {
        System.out.println("\n--- 修改密碼 ---");
        String currentPassword = ui.readNonEmptyLine("請輸入目前密碼 (輸入 0 取消): ");
        if (currentPassword == null || "0".equals(currentPassword)) {
            return;
        }
        if (!customer.verifyPassword(currentPassword)) {
            System.out.println("目前密碼不正確，修改密碼失敗。");
            return;
        }

        String newPassword = ui.readNonEmptyLine("請輸入新密碼: ");
        if (newPassword == null) {
            return;
        }
        String confirmPassword = ui.readNonEmptyLine("請再次輸入新密碼以確認: ");
        if (confirmPassword == null) {
            return;
        }
        if (!newPassword.equals(confirmPassword)) {
            System.out.println("兩次輸入的新密碼不一致，修改已取消。");
            return;
        }

        try {
            customer.changePassword(newPassword);
            ui.saveData();
            System.out.println("密碼修改成功！");
        } catch (IllegalArgumentException e) {
            System.out.println("修改密碼失敗：" + e.getMessage());
        }
    }

    /**
     * 安全檢查：先確認客戶名下擁有帳戶，再確認輸入的帳號確實屬於該客戶。
     */
    private Account promptOwnedAccount(Customer customer, String prompt) {
        if (customer.getAccounts().isEmpty()) {
            System.out.println("您目前沒有任何帳戶，無法執行此操作。");
            return null;
        }
        showMyAccounts(customer);
        String accountNumber = ui.readNonEmptyLine(prompt + " (輸入 0 取消): ");
        if (accountNumber == null || "0".equals(accountNumber)) {
            return null;
        }

        Optional<Account> owned = customer.findAccount(accountNumber);
        if (!owned.isPresent()) {
            System.out.println("操作拒絕：帳號 " + accountNumber + " 不存在，或非您名下的帳戶。");
            return null;
        }
        return owned.get();
    }
}
