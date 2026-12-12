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
 * 客戶端 Swing 圖形介面面板。
 * 提供帳戶總覽、存款、提款、轉帳、試算利息、交易明細篩選查詢與修改密碼功能。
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

        // 1. 頂部標題與登出列
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(24, 64, 118));
        topBar.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        welcomeLabel = new JLabel("歡迎使用線上銀行");
        welcomeLabel.setForeground(Color.WHITE);
        welcomeLabel.setFont(SwingUI.uiFont(Font.BOLD, 16));

        JPanel topActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topActions.setOpaque(false);
        JButton changePwdBtn = new JButton("修改密碼");
        JButton logoutBtn = new JButton("登出");
        changePwdBtn.setFont(SwingUI.uiFont(Font.PLAIN, 13));
        logoutBtn.setFont(SwingUI.uiFont(Font.PLAIN, 13));
        changePwdBtn.addActionListener(e -> handleChangePassword());
        logoutBtn.addActionListener(e -> parentUI.logout());
        topActions.add(changePwdBtn);
        topActions.add(logoutBtn);

        topBar.add(welcomeLabel, BorderLayout.WEST);
        topBar.add(topActions, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // 2. 上半部：名下帳戶清單 + 操作按鈕
        String[] accountCols = {"銀行帳號", "帳戶類型", "目前餘額", "利率 / 透支額度", "狀態"};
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
        JButton depositBtn = new JButton("存款");
        JButton withdrawBtn = new JButton("提款");
        JButton transferBtn = new JButton("轉帳");
        JButton interestBtn = new JButton("試算利息");
        JButton refreshBtn = new JButton("重新整理");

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
        JLabel accTitle = new JLabel("我的銀行帳戶（請點選任一帳戶進行操作或查看明細）");
        accTitle.setFont(SwingUI.uiFont(Font.BOLD, 14));
        upperPanel.add(accTitle, BorderLayout.NORTH);
        upperPanel.add(new JScrollPane(accountTable), BorderLayout.CENTER);
        upperPanel.add(accountActionPanel, BorderLayout.SOUTH);

        // 3. 下半部：交易明細表格 + 類型篩選
        String[] txCols = {"交易編號", "時間", "類型", "金額", "交易後餘額", "來源 / 目標", "備註"};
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
        txHeaderLabel = new JLabel("交易明細（請先選擇上方帳戶）");
        txHeaderLabel.setFont(SwingUI.uiFont(Font.BOLD, 14));

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JLabel filterLbl = new JLabel("篩選類型:");
        filterLbl.setFont(SwingUI.uiFont(Font.PLAIN, 13));
        txFilterCombo = new JComboBox<>(new String[]{
                "全部", "DEPOSIT", "WITHDRAWAL", "TRANSFER_OUT", "TRANSFER_IN", "INTEREST"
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
        welcomeLabel.setText(String.format("客戶系統 — %s (%s)", customer.getName(), customer.getUserId()));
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
                extraInfo = String.format("年利率 %.2f%%", ((SavingsAccount) acc).getInterestRate() * 100);
            } else if (acc instanceof CheckingAccount) {
                extraInfo = String.format("透支額度 %.2f", ((CheckingAccount) acc).getOverdraftLimit());
            }
            accountTableModel.addRow(new Object[]{
                    acc.getAccountNumber(),
                    acc.getAccountType(),
                    String.format("%.2f", acc.getBalance()),
                    extraInfo,
                    acc.isFrozen() ? "已凍結 (FROZEN)" : "正常 (ACTIVE)"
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
            txHeaderLabel.setText("交易明細（請先選擇上方帳戶）");
            return;
        }

        txHeaderLabel.setText("交易明細 — 帳號 " + selected.getAccountNumber());
        String filter = (String) txFilterCombo.getSelectedItem();
        List<Transaction> list;
        if (filter == null || "全部".equals(filter)) {
            list = historyService.getAll(selected);
        } else {
            list = historyService.filterByType(selected, TransactionType.valueOf(filter));
        }

        for (Transaction tx : list) {
            String related = "";
            if (tx.getSourceAccountNumber() != null && tx.getTargetAccountNumber() != null) {
                related = tx.getSourceAccountNumber() + " -> " + tx.getTargetAccountNumber();
            } else if (tx.getTargetAccountNumber() != null) {
                related = "轉入 " + tx.getTargetAccountNumber();
            } else if (tx.getSourceAccountNumber() != null) {
                related = "來自 " + tx.getSourceAccountNumber();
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
     * 安全檢查：只允許操作當前登入客戶名下的帳戶。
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
            JOptionPane.showMessageDialog(this, "請先在上方表格點選一個您的銀行帳戶。", "提示", JOptionPane.INFORMATION_MESSAGE);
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
            JOptionPane.showMessageDialog(this, "請輸入有效的數字金額！", "輸入錯誤", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    private void handleDeposit() {
        Account acc = requireSelectedAccountWithPrompt();
        if (acc == null) {
            return;
        }
        Double amount = promptPositiveAmount("存款", "帳號：" + acc.getAccountNumber() + "\n請輸入存款金額：");
        if (amount == null) {
            return;
        }
        try {
            transactionService.deposit(acc.getAccountNumber(), amount);
            parentUI.saveData();
            refreshAll();
            JOptionPane.showMessageDialog(this,
                    String.format("存款成功！目前餘額：%.2f", acc.getBalance()),
                    "成功", JOptionPane.INFORMATION_MESSAGE);
        } catch (BankException ex) {
            JOptionPane.showMessageDialog(this, "存款失敗：" + ex.getMessage(), "錯誤", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleWithdraw() {
        Account acc = requireSelectedAccountWithPrompt();
        if (acc == null) {
            return;
        }
        Double amount = promptPositiveAmount("提款", "帳號：" + acc.getAccountNumber() + "\n請輸入提款金額：");
        if (amount == null) {
            return;
        }
        try {
            transactionService.withdraw(acc.getAccountNumber(), amount);
            parentUI.saveData();
            refreshAll();
            JOptionPane.showMessageDialog(this,
                    String.format("提款成功！目前餘額：%.2f", acc.getBalance()),
                    "成功", JOptionPane.INFORMATION_MESSAGE);
        } catch (BankException ex) {
            JOptionPane.showMessageDialog(this, "提款失敗：" + ex.getMessage(), "錯誤", JOptionPane.ERROR_MESSAGE);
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
        form.add(new JLabel("轉出帳號（您的帳戶）："));
        form.add(new JLabel(source.getAccountNumber()));
        form.add(new JLabel("轉入目標帳號："));
        form.add(targetField);
        form.add(new JLabel("轉帳金額："));
        form.add(amountField);

        int res = JOptionPane.showConfirmDialog(this, form, "跨帳戶轉帳", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }

        String targetAccNo = targetField.getText().trim();
        if (targetAccNo.isEmpty()) {
            JOptionPane.showMessageDialog(this, "目標帳號不可為空！", "輸入錯誤", JOptionPane.WARNING_MESSAGE);
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "請輸入有效的數字金額！", "輸入錯誤", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            transactionService.transfer(source.getAccountNumber(), targetAccNo, amount);
            parentUI.saveData();
            refreshAll();
            JOptionPane.showMessageDialog(this,
                    String.format("轉帳成功！已轉出 %.2f 至 %s，目前餘額：%.2f",
                            amount, targetAccNo, source.getBalance()),
                    "成功", JOptionPane.INFORMATION_MESSAGE);
        } catch (BankException ex) {
            JOptionPane.showMessageDialog(this, "轉帳失敗：" + ex.getMessage(), "錯誤", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleCalculateInterest() {
        Account acc = requireSelectedAccountWithPrompt();
        if (acc == null) {
            return;
        }
        double interest = acc.calculateInterest();
        JOptionPane.showMessageDialog(this,
                String.format("帳號：%s（%s）\n預估年利息：%.2f",
                        acc.getAccountNumber(), acc.getAccountType(), interest),
                "利息試算（多型示範）", JOptionPane.INFORMATION_MESSAGE);
    }

    private void handleChangePassword() {
        if (currentCustomer == null) {
            return;
        }
        JPasswordField oldPwd = new JPasswordField(14);
        JPasswordField newPwd = new JPasswordField(14);
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(new JLabel("請輸入舊密碼："));
        form.add(oldPwd);
        form.add(Box.createVerticalStrut(6));
        form.add(new JLabel("請輸入新密碼："));
        form.add(newPwd);

        int res = JOptionPane.showConfirmDialog(this, form, "修改密碼", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }
        String oldStr = new String(oldPwd.getPassword());
        String newStr = new String(newPwd.getPassword());

        if (!currentCustomer.verifyPassword(oldStr)) {
            JOptionPane.showMessageDialog(this, "舊密碼不正確！", "錯誤", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (newStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "新密碼不可為空！", "錯誤", JOptionPane.WARNING_MESSAGE);
            return;
        }
        currentCustomer.changePassword(newStr);
        parentUI.saveData();
        JOptionPane.showMessageDialog(this, "密碼修改成功！", "成功", JOptionPane.INFORMATION_MESSAGE);
    }
}
