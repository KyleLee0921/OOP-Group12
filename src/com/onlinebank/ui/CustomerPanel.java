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

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * Customer dashboard panel in Swing UI.
 * Supports account overview, deposit, withdrawal, transfer, interest calculation,
 * transaction history filtering, and password changes.
 */
public class CustomerPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TX_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SwingUI parentUI;
    private final TransactionService transactionService;
    private final TransactionHistoryService historyService;

    private Customer currentCustomer;

    private final JLabel welcomeLabel;
    private final DefaultTableModel accountTableModel;
    private final JTable accountTable;
    private final DefaultTableModel txTableModel;
    private final JTable txTable;
    private final JComboBox<String> txFilterCombo;
    private final JLabel txHeaderLabel;

    public CustomerPanel(SwingUI parentUI,
                         TransactionService transactionService,
                         TransactionHistoryService historyService) {
        this.parentUI = parentUI;
        this.transactionService = transactionService;
        this.historyService = historyService;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        // 1. Top bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(24, 64, 118));
        topBar.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        welcomeLabel = new JLabel("Welcome to Online Bank");
        welcomeLabel.setForeground(Color.WHITE);
        welcomeLabel.setFont(SwingUI.uiFont(Font.BOLD, 16));

        JPanel topActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topActions.setOpaque(false);
        JButton changePwdBtn = new JButton("Change Password");
        JButton logoutBtn = new JButton("Logout");
        changePwdBtn.setFont(SwingUI.uiFont(Font.PLAIN, 13));
        logoutBtn.setFont(SwingUI.uiFont(Font.PLAIN, 13));
        changePwdBtn.addActionListener(e -> handleChangePassword());
        logoutBtn.addActionListener(e -> parentUI.logout());
        topActions.add(changePwdBtn);
        topActions.add(logoutBtn);

        topBar.add(welcomeLabel, BorderLayout.WEST);
        topBar.add(topActions, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // 2. Upper section: Account table + action buttons
        String[] accountCols = {"Account No.", "Type", "Balance", "Rate / Overdraft Limit", "Status"};
        accountTableModel = new DefaultTableModel(accountCols, 0) {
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
        accountTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                refreshTransactions();
            }
        });

        JPanel accountActionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        JButton depositBtn = new JButton("Deposit");
        JButton withdrawBtn = new JButton("Withdraw");
        JButton transferBtn = new JButton("Transfer");
        JButton interestBtn = new JButton("Calculate Interest");
        JButton refreshBtn = new JButton("Refresh");

        for (JButton btn : new JButton[]{depositBtn, withdrawBtn, transferBtn, interestBtn, refreshBtn}) {
            btn.setFont(SwingUI.uiFont(Font.PLAIN, 13));
            accountActionPanel.add(btn);
        }

        depositBtn.addActionListener(e -> handleDeposit());
        withdrawBtn.addActionListener(e -> handleWithdraw());
        transferBtn.addActionListener(e -> handleTransfer());
        interestBtn.addActionListener(e -> handleCalculateInterest());
        refreshBtn.addActionListener(e -> refreshAll());

        JPanel upperPanel = new JPanel(new BorderLayout(6, 6));
        JLabel accTitle = new JLabel("My Bank Accounts (Select an account to operate or view transactions)");
        accTitle.setFont(SwingUI.uiFont(Font.BOLD, 14));
        upperPanel.add(accTitle, BorderLayout.NORTH);
        upperPanel.add(new JScrollPane(accountTable), BorderLayout.CENTER);
        upperPanel.add(accountActionPanel, BorderLayout.SOUTH);

        // 3. Lower section: Transaction history table + filter
        String[] txCols = {"Transaction ID", "Timestamp", "Type", "Amount", "Balance After", "Counterparty", "Description"};
        txTableModel = new DefaultTableModel(txCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        txTable = new JTable(txTableModel);
        txTable.setRowHeight(24);
        txTable.setFont(SwingUI.uiFont(Font.PLAIN, 12));
        txTable.getTableHeader().setFont(SwingUI.uiFont(Font.BOLD, 12));

        JPanel txHeaderPanel = new JPanel(new BorderLayout());
        txHeaderLabel = new JLabel("Transaction History (Select an account above)");
        txHeaderLabel.setFont(SwingUI.uiFont(Font.BOLD, 14));

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JLabel filterLbl = new JLabel("Filter by Type:");
        filterLbl.setFont(SwingUI.uiFont(Font.PLAIN, 13));
        txFilterCombo = new JComboBox<>(new String[]{
                "ALL", "DEPOSIT", "WITHDRAWAL", "TRANSFER_OUT", "TRANSFER_IN", "INTEREST"
        });
        txFilterCombo.setFont(SwingUI.uiFont(Font.PLAIN, 13));
        txFilterCombo.addActionListener(e -> refreshTransactions());
        filterPanel.add(filterLbl);
        filterPanel.add(txFilterCombo);

        txHeaderPanel.add(txHeaderLabel, BorderLayout.WEST);
        txHeaderPanel.add(filterPanel, BorderLayout.EAST);

        JPanel lowerPanel = new JPanel(new BorderLayout(6, 6));
        lowerPanel.add(txHeaderPanel, BorderLayout.NORTH);
        lowerPanel.add(new JScrollPane(txTable), BorderLayout.CENTER);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, upperPanel, lowerPanel);
        splitPane.setResizeWeight(0.45);
        splitPane.setDividerLocation(240);
        add(splitPane, BorderLayout.CENTER);
    }

    public void setCustomer(Customer customer) {
        this.currentCustomer = customer;
        welcomeLabel.setText(String.format("Customer Portal — %s (%s)", customer.getName(), customer.getUserId()));
        refreshAll();
    }

    public void refreshAll() {
        if (currentCustomer == null) {
            return;
        }
        String selectedAccNo = getSelectedAccountNumber();
        accountTableModel.setRowCount(0);

        List<Account> accounts = currentCustomer.getAccounts();
        int rowToSelect = -1;
        for (int i = 0; i < accounts.size(); i++) {
            Account acc = accounts.get(i);
            String extraInfo = "-";
            if (acc instanceof SavingsAccount) {
                extraInfo = String.format("Interest Rate %.2f%%", ((SavingsAccount) acc).getInterestRate() * 100);
            } else if (acc instanceof CheckingAccount) {
                extraInfo = String.format("Overdraft Limit %.2f", ((CheckingAccount) acc).getOverdraftLimit());
            }
            accountTableModel.addRow(new Object[]{
                    acc.getAccountNumber(),
                    acc.getAccountType(),
                    String.format("%.2f", acc.getBalance()),
                    extraInfo,
                    acc.isFrozen() ? "FROZEN" : "ACTIVE"
            });
            if (acc.getAccountNumber().equals(selectedAccNo)) {
                rowToSelect = i;
            }
        }

        if (rowToSelect >= 0) {
            accountTable.setRowSelectionInterval(rowToSelect, rowToSelect);
        } else if (!accounts.isEmpty()) {
            accountTable.setRowSelectionInterval(0, 0);
        }
        refreshTransactions();
    }

    private void refreshTransactions() {
        txTableModel.setRowCount(0);
        Account selected = getSelectedOwnedAccount();
        if (selected == null) {
            txHeaderLabel.setText("Transaction History (Select an account above)");
            return;
        }

        txHeaderLabel.setText("Transaction History — Account " + selected.getAccountNumber());
        String filter = (String) txFilterCombo.getSelectedItem();
        List<Transaction> list;
        if (filter == null || "ALL".equals(filter)) {
            list = historyService.getAll(selected);
        } else {
            list = historyService.filterByType(selected, TransactionType.valueOf(filter));
        }

        for (Transaction tx : list) {
            String related = "";
            if (tx.getSourceAccountNumber() != null && tx.getTargetAccountNumber() != null) {
                related = tx.getSourceAccountNumber() + " -> " + tx.getTargetAccountNumber();
            } else if (tx.getTargetAccountNumber() != null) {
                related = "To " + tx.getTargetAccountNumber();
            } else if (tx.getSourceAccountNumber() != null) {
                related = "From " + tx.getSourceAccountNumber();
            }
            txTableModel.addRow(new Object[]{
                    tx.getTransactionId(),
                    tx.getTimestamp().format(TX_TIME_FMT),
                    tx.getType(),
                    String.format("%.2f", tx.getAmount()),
                    String.format("%.2f", tx.getBalanceAfter()),
                    related,
                    tx.getDescription()
            });
        }
    }

    private String getSelectedAccountNumber() {
        int row = accountTable.getSelectedRow();
        if (row < 0) {
            return null;
        }
        return (String) accountTableModel.getValueAt(row, 0);
    }

    /**
     * Ownership check: only allows operating on accounts belonging to the logged-in customer.
     */
    private Account getSelectedOwnedAccount() {
        if (currentCustomer == null) {
            return null;
        }
        String accNo = getSelectedAccountNumber();
        if (accNo == null) {
            return null;
        }
        Optional<Account> owned = currentCustomer.findAccount(accNo);
        return owned.orElse(null);
    }

    private Account requireSelectedAccountWithPrompt() {
        Account acc = getSelectedOwnedAccount();
        if (acc == null) {
            JOptionPane.showMessageDialog(this, "Please select one of your bank accounts from the table above.",
                    "Notice", JOptionPane.INFORMATION_MESSAGE);
        }
        return acc;
    }

    private Double promptPositiveAmount(String title, String message) {
        String input = JOptionPane.showInputDialog(this, message, title, JOptionPane.QUESTION_MESSAGE);
        if (input == null) {
            return null;
        }
        try {
            return Double.parseDouble(input.trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric amount.",
                    "Input Error", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    private void handleDeposit() {
        Account acc = requireSelectedAccountWithPrompt();
        if (acc == null) {
            return;
        }
        Double amount = promptPositiveAmount("Deposit", "Account: " + acc.getAccountNumber() + "\nEnter deposit amount:");
        if (amount == null) {
            return;
        }
        try {
            transactionService.deposit(acc.getAccountNumber(), amount);
            parentUI.saveData();
            refreshAll();
            JOptionPane.showMessageDialog(this,
                    String.format("Deposit successful! Current balance: %.2f", acc.getBalance()),
                    "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (BankException ex) {
            JOptionPane.showMessageDialog(this, "Deposit failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleWithdraw() {
        Account acc = requireSelectedAccountWithPrompt();
        if (acc == null) {
            return;
        }
        Double amount = promptPositiveAmount("Withdraw", "Account: " + acc.getAccountNumber() + "\nEnter withdrawal amount:");
        if (amount == null) {
            return;
        }
        try {
            transactionService.withdraw(acc.getAccountNumber(), amount);
            parentUI.saveData();
            refreshAll();
            JOptionPane.showMessageDialog(this,
                    String.format("Withdrawal successful! Current balance: %.2f", acc.getBalance()),
                    "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (BankException ex) {
            JOptionPane.showMessageDialog(this, "Withdrawal failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleTransfer() {
        Account source = requireSelectedAccountWithPrompt();
        if (source == null) {
            return;
        }

        JTextField targetField = new JTextField(15);
        JTextField amountField = new JTextField(15);
        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("From Account (Yours):"));
        form.add(new JLabel(source.getAccountNumber()));
        form.add(new JLabel("To Account Number:"));
        form.add(targetField);
        form.add(new JLabel("Transfer Amount:"));
        form.add(amountField);

        int res = JOptionPane.showConfirmDialog(this, form, "Fund Transfer", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }

        String targetAccNo = targetField.getText().trim();
        if (targetAccNo.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Target account number cannot be empty.",
                    "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric amount.",
                    "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            transactionService.transfer(source.getAccountNumber(), targetAccNo, amount);
            parentUI.saveData();
            refreshAll();
            JOptionPane.showMessageDialog(this,
                    String.format("Transfer successful! Sent %.2f to %s. Current balance: %.2f",
                            amount, targetAccNo, source.getBalance()),
                    "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (BankException ex) {
            JOptionPane.showMessageDialog(this, "Transfer failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleCalculateInterest() {
        Account acc = requireSelectedAccountWithPrompt();
        if (acc == null) {
            return;
        }
        double interest = acc.calculateInterest();
        JOptionPane.showMessageDialog(this,
                String.format("Account: %s (%s)\nEstimated Annual Interest: %.2f",
                        acc.getAccountNumber(), acc.getAccountType(), interest),
                "Interest Calculation (Polymorphism)", JOptionPane.INFORMATION_MESSAGE);
    }

    private void handleChangePassword() {
        if (currentCustomer == null) {
            return;
        }
        JPasswordField oldPwd = new JPasswordField(14);
        JPasswordField newPwd = new JPasswordField(14);
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(new JLabel("Current Password:"));
        form.add(oldPwd);
        form.add(Box.createVerticalStrut(6));
        form.add(new JLabel("New Password:"));
        form.add(newPwd);

        int res = JOptionPane.showConfirmDialog(this, form, "Change Password", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }
        String oldStr = new String(oldPwd.getPassword());
        String newStr = new String(newPwd.getPassword());

        if (!currentCustomer.verifyPassword(oldStr)) {
            JOptionPane.showMessageDialog(this, "Current password is incorrect.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (newStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "New password cannot be empty.", "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        currentCustomer.changePassword(newStr);
        parentUI.saveData();
        JOptionPane.showMessageDialog(this, "Password changed successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
    }
}
