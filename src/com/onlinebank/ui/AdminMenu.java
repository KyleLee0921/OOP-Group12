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
 * CLI Administrator menu.
 * Supports customer registration, account opening, freezing/unfreezing, user unlocking, and listing.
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

    public void show(Admin admin) {
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println("\n=== Admin Menu [" + admin.getName() + " / " + admin.getEmployeeId() + "] ===");
            System.out.println("1. Register New Customer");
            System.out.println("2. Open Bank Account for Customer");
            System.out.println("3. Freeze Account");
            System.out.println("4. Unfreeze Account");
            System.out.println("5. Unlock Locked User");
            System.out.println("6. View All Users");
            System.out.println("7. View All Accounts");
            System.out.println("0. Logout");

            String choice = ui.readLine("Select an option: ");
            if (choice == null || "0".equals(choice)) {
                System.out.println("Logged out of admin session.");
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
                    System.out.println("Invalid option. Please try again.");
                    break;
            }
        }
    }

    private void handleRegisterCustomer(Admin admin) {
        System.out.println("\n--- Register New Customer ---");
        String userId = ui.readNonEmptyLine("Enter Customer ID (0 to cancel): ");
        if (userId == null || "0".equals(userId)) {
            return;
        }
        String name = ui.readNonEmptyLine("Enter Customer Name: ");
        if (name == null) {
            return;
        }
        String password = ui.readNonEmptyLine("Enter Initial Password: ");
        if (password == null) {
            return;
        }

        try {
            User customer = adminService.registerCustomer(admin, userId, name, password);
            ui.saveData();
            System.out.println("Customer registered: " + customer);
        } catch (BankException | IllegalArgumentException e) {
            System.out.println("Registration failed: " + e.getMessage());
        }
    }

    private void handleOpenAccount(Admin admin) {
        System.out.println("\n--- Open Bank Account ---");
        String customerUserId = ui.readNonEmptyLine("Enter Customer ID (0 to cancel): ");
        if (customerUserId == null || "0".equals(customerUserId)) {
            return;
        }

        System.out.println("Select Account Type:");
        System.out.println("1. Savings Account (SavingsAccount)");
        System.out.println("2. Checking Account (CheckingAccount)");
        System.out.println("0. Cancel");
        String typeChoice = ui.readLine("Select: ");
        if (typeChoice == null || "0".equals(typeChoice)) {
            return;
        }
        if (!"1".equals(typeChoice) && !"2".equals(typeChoice)) {
            System.out.println("Invalid account type.");
            return;
        }

        String suggestedNumber;
        try {
            suggestedNumber = generateNextAccountNumber(admin);
        } catch (BankException e) {
            System.out.println("Operation failed: " + e.getMessage());
            return;
        }

        String inputAccountNo = ui.readLine("Enter Account Number (press Enter for " + suggestedNumber + "): ");
        if (inputAccountNo == null) {
            return;
        }
        String accountNumber = inputAccountNo.isEmpty() ? suggestedNumber : inputAccountNo;

        Double initialBalance = ui.readNonNegativeDouble("Enter Initial Balance");
        if (initialBalance == null) {
            return;
        }

        try {
            Account newAccount;
            if ("1".equals(typeChoice)) {
                Double interestRate = ui.readNonNegativeDouble("Enter Annual Interest Rate (e.g. 0.02 for 2%)");
                if (interestRate == null) {
                    return;
                }
                newAccount = new SavingsAccount(accountNumber, customerUserId, initialBalance, interestRate);
            } else {
                Double overdraftLimit = ui.readNonNegativeDouble("Enter Overdraft Limit (e.g. 5000)");
                if (overdraftLimit == null) {
                    return;
                }
                newAccount = new CheckingAccount(accountNumber, customerUserId, initialBalance, overdraftLimit);
            }

            Account created = adminService.openAccountForCustomer(admin, customerUserId, newAccount);
            ui.saveData();
            System.out.println("Account opened: " + created);
        } catch (BankException | IllegalArgumentException e) {
            System.out.println("Failed to open account: " + e.getMessage());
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
                    // Ignore non-numeric suffixes
                }
            }
        }
        return ACCOUNT_PREFIX + (maxNumber + 1);
    }

    private void handleFreezeAccount(Admin admin) {
        System.out.println("\n--- Freeze Account ---");
        String accountNumber = ui.readNonEmptyLine("Enter Account Number to freeze (0 to cancel): ");
        if (accountNumber == null || "0".equals(accountNumber)) {
            return;
        }

        try {
            adminService.freezeAccount(admin, accountNumber);
            ui.saveData();
            System.out.println("Account " + accountNumber + " has been frozen.");
        } catch (BankException e) {
            System.out.println("Freeze failed: " + e.getMessage());
        }
    }

    private void handleUnfreezeAccount(Admin admin) {
        System.out.println("\n--- Unfreeze Account ---");
        String accountNumber = ui.readNonEmptyLine("Enter Account Number to unfreeze (0 to cancel): ");
        if (accountNumber == null || "0".equals(accountNumber)) {
            return;
        }

        try {
            adminService.unfreezeAccount(admin, accountNumber);
            ui.saveData();
            System.out.println("Account " + accountNumber + " has been unfrozen.");
        } catch (BankException e) {
            System.out.println("Unfreeze failed: " + e.getMessage());
        }
    }

    private void handleUnlockUser(Admin admin) {
        System.out.println("\n--- Unlock User ---");
        String userId = ui.readNonEmptyLine("Enter User ID to unlock (0 to cancel): ");
        if (userId == null || "0".equals(userId)) {
            return;
        }

        try {
            adminService.unlockUser(admin, userId);
            ui.saveData();
            System.out.println("User " + userId + " has been unlocked.");
        } catch (BankException e) {
            System.out.println("Unlock failed: " + e.getMessage());
        }
    }

    private void handleListUsers(Admin admin) {
        try {
            List<User> users = adminService.getAllUsers(admin);
            System.out.println("\n--- All Users (" + users.size() + ") ---");
            for (User u : users) {
                System.out.println("  " + u);
            }
        } catch (BankException e) {
            System.out.println("Query failed: " + e.getMessage());
        }
    }

    private void handleListAccounts(Admin admin) {
        try {
            List<Account> accounts = adminService.getAllAccounts(admin);
            System.out.println("\n--- All Accounts (" + accounts.size() + ") ---");
            if (accounts.isEmpty()) {
                System.out.println("  No bank accounts found.");
                return;
            }
            for (Account acc : accounts) {
                System.out.println("  " + acc);
            }
        } catch (BankException e) {
            System.out.println("Query failed: " + e.getMessage());
        }
    }
}
