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
 * 銀行管理員 Swing 圖形介面面板。
 * 提供新增客戶、開立活存/支票帳戶、凍結/解凍帳戶、解鎖使用者與全系統檢視功能。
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

        // 1. 頂部標題與登出列
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(44, 62, 80));
        topBar.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        welcomeLabel = new JLabel("銀行管理員後台");
        welcomeLabel.setForeground(Color.WHITE);
        welcomeLabel.setFont(SwingUI.uiFont(Font.BOLD, 16));

        JButton logoutBtn = new JButton("登出");
        logoutBtn.setFont(SwingUI.uiFont(Font.PLAIN, 13));
        logoutBtn.addActionListener(e -> parentUI.logout());

        topBar.add(welcomeLabel, BorderLayout.WEST);
        topBar.add(logoutBtn, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // 2. 分頁：使用者管理 / 銀行帳戶管理
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(SwingUI.uiFont(Font.BOLD, 13));

        // --- Tab 1: 使用者管理 ---
        String[] userCols = {"使用者 ID", "姓名", "角色", "狀態", "失敗次數", "持有帳戶數"};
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
        JButton addCustomerBtn = new JButton("新增客戶");
        JButton unlockUserBtn = new JButton("解鎖選取使用者");
        JButton refreshUsersBtn = new JButton("重新整理");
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

        // --- Tab 2: 銀行帳戶管理 ---
        String[] accCols = {"銀行帳號", "類型", "戶主 ID", "餘額", "狀態"};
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
        JButton openAccBtn = new JButton("為客戶開立新帳戶");
        JButton freezeBtn = new JButton("凍結選取帳戶");
        JButton unfreezeBtn = new JButton("解凍選取帳戶");
        JButton refreshAccBtn = new JButton("重新整理");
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

        tabbedPane.addTab("使用者與權限管理", userTab);
        tabbedPane.addTab("銀行帳戶管理", accTab);
        add(tabbedPane, BorderLayout.CENTER);
    }

    public void setAdmin(Admin admin) {
        this.currentAdmin = admin;
        welcomeLabel.setText(String.format("銀行管理員後台 — %s (%s / %s)",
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
                        u.isLocked() ? "已鎖定 (LOCKED)" : "正常 (ACTIVE)",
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
                        a.isFrozen() ? "已凍結 (FROZEN)" : "正常 (ACTIVE)"
                });
            }
        } catch (BankException ex) {
            JOptionPane.showMessageDialog(this, "載入資料失敗：" + ex.getMessage(), "錯誤", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleRegisterCustomer() {
        JTextField idField = new JTextField(14);
        JTextField nameField = new JTextField(14);
        JPasswordField pwdField = new JPasswordField(14);

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("新客戶 ID："));
        form.add(idField);
        form.add(new JLabel("姓名："));
        form.add(nameField);
        form.add(new JLabel("登入密碼："));
        form.add(pwdField);

        int res = JOptionPane.showConfirmDialog(this, form, "新增客戶帳號", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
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
            JOptionPane.showMessageDialog(this, "客戶建立成功！", "成功", JOptionPane.INFORMATION_MESSAGE);
        } catch (BankException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "建立失敗：" + ex.getMessage(), "錯誤", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleUnlockUser() {
        int row = userTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "請先在表格中點選要解鎖的使用者。", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String targetUserId = (String) userTableModel.getValueAt(row, 0);
        try {
            adminService.unlockUser(currentAdmin, targetUserId);
            parentUI.saveData();
            refreshAll();
            JOptionPane.showMessageDialog(this, "已成功解鎖使用者：" + targetUserId, "成功", JOptionPane.INFORMATION_MESSAGE);
        } catch (BankException ex) {
            JOptionPane.showMessageDialog(this, "解鎖失敗：" + ex.getMessage(), "錯誤", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleOpenAccount() {
        JTextField customerIdField = new JTextField(14);
        JTextField accNoField = new JTextField("ACC-" + (1000 + (int) (Math.random() * 9000)), 14);
        JComboBox<String> typeCombo = new JComboBox<>(new String[]{"活存帳戶 (SAVINGS)", "支票帳戶 (CHECKING)"});
        JTextField initBalanceField = new JTextField("1000", 14);
        JTextField extraField = new JTextField("0.02", 14);
        JLabel extraLabel = new JLabel("年利率（例如 0.02）：");

        typeCombo.addActionListener(e -> {
            if (typeCombo.getSelectedIndex() == 0) {
                extraLabel.setText("年利率（例如 0.02）：");
                extraField.setText("0.02");
            } else {
                extraLabel.setText("透支額度（例如 5000）：");
                extraField.setText("5000");
            }
        });

        JPanel form = new JPanel(new GridLayout(5, 2, 8, 8));
        form.add(new JLabel("客戶 ID："));
        form.add(customerIdField);
        form.add(new JLabel("新銀行帳號："));
        form.add(accNoField);
        form.add(new JLabel("帳戶類型："));
        form.add(typeCombo);
        form.add(new JLabel("初始餘額："));
        form.add(initBalanceField);
        form.add(extraLabel);
        form.add(extraField);

        int res = JOptionPane.showConfirmDialog(this, form, "為客戶開立新帳戶", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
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
            JOptionPane.showMessageDialog(this, "開戶成功！帳號：" + accNo, "成功", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "初始餘額與利率/透支額度必須是有效數字！", "輸入錯誤", JOptionPane.WARNING_MESSAGE);
        } catch (BankException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "開戶失敗：" + ex.getMessage(), "錯誤", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleSetFrozen(boolean freeze) {
        int row = accountTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "請先在表格中點選一個銀行帳戶。", "提示", JOptionPane.INFORMATION_MESSAGE);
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
                    (freeze ? "已凍結帳戶：" : "已解凍帳戶：") + accNo,
                    "成功", JOptionPane.INFORMATION_MESSAGE);
        } catch (BankException ex) {
            JOptionPane.showMessageDialog(this, "操作失敗：" + ex.getMessage(), "錯誤", JOptionPane.ERROR_MESSAGE);
        }
    }
}
