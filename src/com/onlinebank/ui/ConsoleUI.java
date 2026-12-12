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
 * CLI Console Interface for the Online Bank Administration System.
 * Manages Scanner input, validation, login flow, role menus, and auto-saving.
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
     * Starts the CLI main loop.
     */
    public void start() {
        System.out.println("==========================================");
        System.out.println("   Welcome to Online Bank Admin System    ");
        System.out.println("==========================================");

        boolean running = true;
        while (running) {
            System.out.println("\n--- Main Menu ---");
            System.out.println("1. Sign In");
            System.out.println("0. Exit");
            String choice = readLine("Select an option: ");

            if (choice == null || "0".equals(choice)) {
                saveData();
                System.out.println("Thank you for using Online Bank System. Goodbye!");
                running = false;
            } else if ("1".equals(choice)) {
                handleLogin();
            } else {
                System.out.println("Invalid option. Please enter 1 or 0.");
            }
        }
    }

    private void handleLogin() {
        System.out.println("\n--- User Login ---");
        String userId = readNonEmptyLine("Enter User ID (0 to cancel): ");
        if (userId == null || "0".equals(userId)) {
            return;
        }
        String password = readNonEmptyLine("Enter Password: ");
        if (password == null) {
            return;
        }

        try {
            User loggedInUser = authService.login(userId, password);
            saveData();
            System.out.println("\nLogin successful! Welcome, " + loggedInUser.getName() + " (" + loggedInUser.getRole() + ")");

            if (loggedInUser instanceof Customer) {
                customerMenu.show((Customer) loggedInUser);
            } else if (loggedInUser instanceof Admin) {
                adminMenu.show((Admin) loggedInUser);
            } else {
                System.out.println("Unsupported user role. Logged out.");
            }
        } catch (InvalidLoginException | AccountLockedException e) {
            saveData();
            System.out.println("Login failed: " + e.getMessage());
        }
    }

    void saveData() {
        try {
            storageService.save(bankData, dataFilePath);
        } catch (IOException e) {
            System.out.println("Warning: Failed to save system data (" + e.getMessage() + ")");
        }
    }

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

    String readNonEmptyLine(String prompt) {
        while (true) {
            String input = readLine(prompt);
            if (input == null) {
                return null;
            }
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("Input cannot be empty. Please try again.");
        }
    }

    Double readPositiveAmount(String prompt) {
        while (true) {
            String input = readLine(prompt + " (0 to cancel): ");
            if (input == null || "0".equals(input)) {
                return null;
            }
            if (input.isEmpty()) {
                System.out.println("Amount cannot be empty. Please try again.");
                continue;
            }
            try {
                double value = Double.parseDouble(input);
                if (!Double.isFinite(value) || value <= 0) {
                    System.out.println("Amount must be a finite number greater than 0.");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("Invalid format: please enter a valid numeric value.");
            }
        }
    }

    Double readNonNegativeDouble(String prompt) {
        while (true) {
            String input = readLine(prompt + " (enter 'cancel' to abort): ");
            if (input == null || "cancel".equalsIgnoreCase(input)) {
                return null;
            }
            if (input.isEmpty()) {
                System.out.println("Value cannot be empty. Please try again.");
                continue;
            }
            try {
                double value = Double.parseDouble(input);
                if (!Double.isFinite(value) || value < 0) {
                    System.out.println("Value must be a finite number >= 0.");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("Invalid format: please enter a valid number.");
            }
        }
    }

    Integer readPositiveInt(String prompt) {
        while (true) {
            String input = readLine(prompt + " (0 to cancel): ");
            if (input == null || "0".equals(input)) {
                return null;
            }
            if (input.isEmpty()) {
                System.out.println("Input cannot be empty. Please try again.");
                continue;
            }
            try {
                int value = Integer.parseInt(input);
                if (value <= 0) {
                    System.out.println("Please enter an integer greater than 0.");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("Invalid format: please enter a positive integer.");
            }
        }
    }
}
