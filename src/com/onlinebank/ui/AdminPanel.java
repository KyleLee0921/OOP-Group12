package com.onlinebank.ui;

import com.onlinebank.exception.BankException;
import com.onlinebank.model.Account;
import com.onlinebank.model.Admin;
import com.onlinebank.model.CheckingAccount;
import com.onlinebank.model.Customer;
import com.onlinebank.model.SavingsAccount;
import com.onlinebank.model.User;
import com.onlinebank.service.AdminService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

/**
 * Bank Administrator dashboard panel in Swing UI.
 * Supports registering customers, opening Savings/Checking accounts,
 * freezing/unfreezing accounts, unlocking users, and viewing system-wide records.
 */
public class AdminPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final SwingUI parentUI;
    private final AdminService adminService;

    private Admin currentAdmin;

    private final JLabel welcomeLabel;
    private final DefaultTableModel userTableModel;
    private final JTable userTable;
    private final DefaultTableModel accountTableModel;
    private final JTable accountTable;

    public AdminPanel(SwingUI parentUI, AdminService adminService) {
        this.parentUI = parentUI;
        this.adminService = adminService;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        // 1. Top bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(44, 62, 80));
        topBar.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        welcomeLabel = new JLabel("Admin Console");
        welcomeLabel.setForeground(Color.WHITE);
        welcomeLabel.setFont(SwingUI.uiFont(Font.BOLD, 16));

        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setFont(SwingUI.uiFont(Font.PLAIN, 13));
        logoutBtn.addActionListener(e -> parentUI.logout());

        topBar.add(welcomeLabel, BorderLayout.WEST);
        topBar.add(logoutBtn, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // 2. Tabs: User Management / Account Management
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(SwingUI.uiFont(Font.BOLD, 13));

        // --- Tab 1: Users ---
        String[] userCols = {"User ID", "Name", "Role", "Status", "Failed Attempts", "Accounts"};
        userTableModel = new DefaultTableModel(userCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        userTable = new JTable(userTableModel);
        userTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        userTable.setRowHeight(26);
        userTable.setFont(SwingUI.uiFont(Font.PLAIN, 13));
        userTable.getTableHeader().setFont(SwingUI.uiFont(Font.BOLD, 13));

        JPanel userActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        JButton addCustomerBtn = new JButton("Register Customer");
        JButton unlockUserBtn = new JButton("Unlock Selected User");
        JButton refreshUsersBtn = new JButton("Refresh");
        for (JButton b : new JButton[]{addCustomerBtn, unlockUserBtn, refreshUsersBtn}) {
            b.setFont(SwingUI.uiFont(Font.PLAIN, 13));
            userActions.add(b);
        }
        addCustomerBtn.addActionListener(e -> handleRegisterCustomer());
        unlockUserBtn.addActionListener(e -> handleUnlockUser());
        refreshUsersBtn.addActionListener(e -> refreshAll());

        JPanel userTab = new JPanel(new BorderLayout(6, 6));
        userTab.add(new JScrollPane(userTable), BorderLayout.CENTER);
        userTab.add(userActions, BorderLayout.SOUTH);

        // --- Tab 2: Accounts ---
        String[] accCols = {"Account No.", "Type", "Owner ID", "Balance", "Status"};
        accountTableModel = new DefaultTableModel(accCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        accountTable = new JTable(accountTableModel);
        accountTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        accountTable.setRowHeight(26);
        accountTable.setFont(SwingUI.uiFont(Font.PLAIN, 13));
        accountTable.getTableHeader().setFont(SwingUI.uiFont(Font.BOLD, 13));

        JPanel accActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        JButton openAccBtn = new JButton("Open New Account");
        JButton freezeBtn = new JButton("Freeze Selected");
        JButton unfreezeBtn = new JButton("Unfreeze Selected");
        JButton refreshAccBtn = new JButton("Refresh");
        for (JButton b : new JButton[]{openAccBtn, freezeBtn, unfreezeBtn, refreshAccBtn}) {
            b.setFont(SwingUI.uiFont(Font.PLAIN, 13));
            accActions.add(b);
        }
        openAccBtn.addActionListener(e -> handleOpenAccount());
        freezeBtn.addActionListener(e -> handleSetFrozen(true));
        unfreezeBtn.addActionListener(e -> handleSetFrozen(false));
        refreshAccBtn.addActionListener(e -> refreshAll());

        JPanel accTab = new JPanel(new BorderLayout(6, 6));
        accTab.add(new JScrollPane(accountTable), BorderLayout.CENTER);
        accTab.add(accActions, BorderLayout.SOUTH);

        tabbedPane.addTab("User & Security Management", userTab);
        tabbedPane.addTab("Bank Account Management", accTab);
        add(tabbedPane, BorderLayout.CENTER);
    }

    public void setAdmin(Admin admin) {
        this.currentAdmin = admin;
        welcomeLabel.setText(String.format("Admin Console — %s (%s / %s)",
                admin.getName(), admin.getUserId(), admin.getEmployeeId()));
        refreshAll();
    }

    public void refreshAll() {
        if (currentAdmin == null) {
            return;
        }
        try {
            userTableModel.setRowCount(0);
            List<User> users = adminService.getAllUsers(currentAdmin);
            for (User u : users) {
                String accCount = (u instanceof Customer)
                        ? String.valueOf(((Customer) u).getAccounts().size())
                        : "-";
                userTableModel.addRow(new Object[]{
                        u.getUserId(),
                        u.getName(),
                        u.getRole(),
                        u.isLocked() ? "LOCKED" : "ACTIVE",
                        u.getFailedLoginAttempts(),
                        accCount
                });
            }

            accountTableModel.setRowCount(0);
            List<Account> accounts = adminService.getAllAccounts(currentAdmin);
            for (Account a : accounts) {
                accountTableModel.addRow(new Object[]{
                        a.getAccountNumber(),
                        a.getAccountType(),
                        a.getOwnerUserId(),
                        String.format("%.2f", a.getBalance()),
                        a.isFrozen() ? "FROZEN" : "ACTIVE"
                });
            }
        } catch (BankException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load data: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleRegisterCustomer() {
        JTextField idField = new JTextField(14);
        JTextField nameField = new JTextField(14);
        JPasswordField pwdField = new JPasswordField(14);

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("Customer User ID:"));
        form.add(idField);
        form.add(new JLabel("Full Name:"));
        form.add(nameField);
        form.add(new JLabel("Initial Password:"));
        form.add(pwdField);

        int res = JOptionPane.showConfirmDialog(this, form, "Register New Customer",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            adminService.registerCustomer(
                    currentAdmin,
                    idField.getText().trim(),
                    nameField.getText().trim(),
                    new String(pwdField.getPassword())
            );
            parentUI.saveData();
            refreshAll();
            JOptionPane.showMessageDialog(this, "Customer registered successfully!",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (BankException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "Registration failed: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleUnlockUser() {
        int row = userTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a user from the table first.",
                    "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String targetUserId = (String) userTableModel.getValueAt(row, 0);
        try {
            adminService.unlockUser(currentAdmin, targetUserId);
            parentUI.saveData();
            refreshAll();
            JOptionPane.showMessageDialog(this, "Successfully unlocked user: " + targetUserId,
                    "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (BankException ex) {
            JOptionPane.showMessageDialog(this, "Unlock failed: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleOpenAccount() {
        JTextField customerIdField = new JTextField(14);
        JTextField accNoField = new JTextField("ACC-" + (1000 + (int) (Math.random() * 9000)), 14);
        JComboBox<String> typeCombo = new JComboBox<>(new String[]{"Savings Account (SAVINGS)", "Checking Account (CHECKING)"});
        JTextField initBalanceField = new JTextField("1000", 14);
        JTextField extraField = new JTextField("0.02", 14);
        JLabel extraLabel = new JLabel("Interest Rate (e.g. 0.02):");

        typeCombo.addActionListener(e -> {
            if (typeCombo.getSelectedIndex() == 0) {
                extraLabel.setText("Interest Rate (e.g. 0.02):");
                extraField.setText("0.02");
            } else {
                extraLabel.setText("Overdraft Limit (e.g. 5000):");
                extraField.setText("5000");
            }
        });

        JPanel form = new JPanel(new GridLayout(5, 2, 8, 8));
        form.add(new JLabel("Customer ID:"));
        form.add(customerIdField);
        form.add(new JLabel("New Account No.:"));
        form.add(accNoField);
        form.add(new JLabel("Account Type:"));
        form.add(typeCombo);
        form.add(new JLabel("Initial Balance:"));
        form.add(initBalanceField);
        form.add(extraLabel);
        form.add(extraField);

        int res = JOptionPane.showConfirmDialog(this, form, "Open New Bank Account",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            String custId = customerIdField.getText().trim();
            String accNo = accNoField.getText().trim();
            double initBal = Double.parseDouble(initBalanceField.getText().trim());
            double extraVal = Double.parseDouble(extraField.getText().trim());

            Account newAccount = (typeCombo.getSelectedIndex() == 0)
                    ? new SavingsAccount(accNo, custId, initBal, extraVal)
                    : new CheckingAccount(accNo, custId, initBal, extraVal);

            adminService.openAccountForCustomer(currentAdmin, custId, newAccount);
            parentUI.saveData();
            refreshAll();
            JOptionPane.showMessageDialog(this, "Account opened successfully! Account No.: " + accNo,
                    "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Initial balance and rate/overdraft limit must be valid numbers.",
                    "Input Error", JOptionPane.WARNING_MESSAGE);
        } catch (BankException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "Failed to open account: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleSetFrozen(boolean freeze) {
        int row = accountTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a bank account from the table first.",
                    "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String accNo = (String) accountTableModel.getValueAt(row, 0);
        try {
            if (freeze) {
                adminService.freezeAccount(currentAdmin, accNo);
            } else {
                adminService.unfreezeAccount(currentAdmin, accNo);
            }
            parentUI.saveData();
            refreshAll();
            JOptionPane.showMessageDialog(this,
                    (freeze ? "Account frozen: " : "Account unfrozen: ") + accNo,
                    "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (BankException ex) {
            JOptionPane.showMessageDialog(this, "Operation failed: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
