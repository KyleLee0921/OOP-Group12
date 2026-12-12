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
 * CLI Customer menu.
 * Enforces ownership validation before operating on any customer account.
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

    public void show(Customer customer) {
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println("\n=== Customer Menu [" + customer.getName() + " / " + customer.getUserId() + "] ===");
            System.out.println("1. View My Accounts & Balances");
            System.out.println("2. Deposit");
            System.out.println("3. Withdraw");
            System.out.println("4. Transfer Funds");
            System.out.println("5. View Transaction History");
            System.out.println("6. Change Password");
            System.out.println("0. Logout");

            String choice = ui.readLine("Select an option: ");
            if (choice == null || "0".equals(choice)) {
                System.out.println("Logged out of customer session.");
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
                    System.out.println("Invalid option. Please try again.");
                    break;
            }
        }
    }

    private void showMyAccounts(Customer customer) {
        List<Account> accounts = customer.getAccounts();
        System.out.println("\n--- My Accounts ---");
        if (accounts.isEmpty()) {
            System.out.println("You have no bank accounts yet. Please contact an administrator.");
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
            return String.format(" | Interest Rate=%.2f%%, Est. Annual Interest=%.2f",
                    sa.getInterestRate() * 100, sa.calculateInterest());
        } else if (account instanceof CheckingAccount) {
            CheckingAccount ca = (CheckingAccount) account;
            return String.format(" | Overdraft Limit=%.2f", ca.getOverdraftLimit());
        }
        return "";
    }

    private void handleDeposit(Customer customer) {
        Account account = promptOwnedAccount(customer, "Enter account number to deposit");
        if (account == null) {
            return;
        }
        Double amount = ui.readPositiveAmount("Enter deposit amount");
        if (amount == null) {
            return;
        }

        try {
            transactionService.deposit(account.getAccountNumber(), amount);
            ui.saveData();
            System.out.printf("Deposit successful! Account %s current balance: %.2f%n",
                    account.getAccountNumber(),
                    transactionService.getBalance(account.getAccountNumber()));
        } catch (BankException e) {
            System.out.println("Deposit failed: " + e.getMessage());
        }
    }

    private void handleWithdraw(Customer customer) {
        Account account = promptOwnedAccount(customer, "Enter account number to withdraw from");
        if (account == null) {
            return;
        }
        Double amount = ui.readPositiveAmount("Enter withdrawal amount");
        if (amount == null) {
            return;
        }

        try {
            transactionService.withdraw(account.getAccountNumber(), amount);
            ui.saveData();
            System.out.printf("Withdrawal successful! Account %s current balance: %.2f%n",
                    account.getAccountNumber(),
                    transactionService.getBalance(account.getAccountNumber()));
        } catch (BankException e) {
            System.out.println("Withdrawal failed: " + e.getMessage());
        }
    }

    private void handleTransfer(Customer customer) {
        Account source = promptOwnedAccount(customer, "Enter source account number");
        if (source == null) {
            return;
        }
        String targetAccountNumber = ui.readNonEmptyLine("Enter destination account number (0 to cancel): ");
        if (targetAccountNumber == null || "0".equals(targetAccountNumber)) {
            return;
        }
        Double amount = ui.readPositiveAmount("Enter transfer amount");
        if (amount == null) {
            return;
        }

        try {
            transactionService.transfer(source.getAccountNumber(), targetAccountNumber, amount);
            ui.saveData();
            System.out.printf("Transfer successful! Sent %.2f from %s to %s. Current balance: %.2f%n",
                    amount,
                    source.getAccountNumber(),
                    targetAccountNumber,
                    transactionService.getBalance(source.getAccountNumber()));
        } catch (BankException e) {
            System.out.println("Transfer failed: " + e.getMessage());
        }
    }

    private void handleTransactionHistory(Customer customer) {
        Account account = promptOwnedAccount(customer, "Enter account number to inspect");
        if (account == null) {
            return;
        }

        System.out.println("\n--- History Query Mode ---");
        System.out.println("1. View All Transactions (Newest First)");
        System.out.println("2. Filter by Transaction Type");
        System.out.println("3. View Recent N Transactions");
        System.out.println("0. Back");

        String choice = ui.readLine("Select query mode: ");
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
                Integer n = ui.readPositiveInt("Enter number of records N");
                if (n == null) {
                    return;
                }
                records = historyService.getRecent(account, n);
                break;
            default:
                System.out.println("Invalid option.");
                return;
        }

        System.out.println("\n--- Transaction History for " + account.getAccountNumber() + " ---");
        if (records.isEmpty()) {
            System.out.println("No matching transaction records found.");
            return;
        }
        for (Transaction tx : records) {
            System.out.println("  " + tx.toString());
        }
    }

    private TransactionType promptTransactionType() {
        System.out.println("Select Transaction Type:");
        System.out.println("1. DEPOSIT");
        System.out.println("2. WITHDRAWAL");
        System.out.println("3. TRANSFER_IN");
        System.out.println("4. TRANSFER_OUT");
        System.out.println("5. INTEREST");
        System.out.println("0. Cancel");

        String input = ui.readLine("Select: ");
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
                System.out.println("Invalid transaction type option.");
                return null;
        }
    }

    private void handleChangePassword(Customer customer) {
        System.out.println("\n--- Change Password ---");
        String currentPassword = ui.readNonEmptyLine("Enter current password (0 to cancel): ");
        if (currentPassword == null || "0".equals(currentPassword)) {
            return;
        }
        if (!customer.verifyPassword(currentPassword)) {
            System.out.println("Current password is incorrect.");
            return;
        }

        String newPassword = ui.readNonEmptyLine("Enter new password: ");
        if (newPassword == null) {
            return;
        }
        String confirmPassword = ui.readNonEmptyLine("Confirm new password: ");
        if (confirmPassword == null) {
            return;
        }
        if (!newPassword.equals(confirmPassword)) {
            System.out.println("Passwords do not match. Cancelled.");
            return;
        }

        try {
            customer.changePassword(newPassword);
            ui.saveData();
            System.out.println("Password changed successfully!");
        } catch (IllegalArgumentException e) {
            System.out.println("Failed to change password: " + e.getMessage());
        }
    }

    private Account promptOwnedAccount(Customer customer, String prompt) {
        if (customer.getAccounts().isEmpty()) {
            System.out.println("You have no accounts to operate on.");
            return null;
        }
        showMyAccounts(customer);
        String accountNumber = ui.readNonEmptyLine(prompt + " (0 to cancel): ");
        if (accountNumber == null || "0".equals(accountNumber)) {
            return null;
        }

        Optional<Account> owned = customer.findAccount(accountNumber);
        if (!owned.isPresent()) {
            System.out.println("Access denied: Account " + accountNumber + " does not exist or does not belong to you.");
            return null;
        }
        return owned.get();
    }
}
