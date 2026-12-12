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

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;

/**
 * Main Java Swing window for the Online Bank Administration System.
 * Uses CardLayout to switch between Login, CustomerPanel, and AdminPanel.
 */
public class SwingUI extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final String CARD_LOGIN = "LOGIN";
    private static final String CARD_CUSTOMER = "CUSTOMER";
    private static final String CARD_ADMIN = "ADMIN";

    private final BankData bankData;
    private final AuthService authService;
    private final StorageService storageService;
    private final String dataFilePath;

    private final CardLayout cardLayout;
    private final JPanel cardContainer;
    private final CustomerPanel customerPanel;
    private final AdminPanel adminPanel;

    private JTextField userIdField;
    private JPasswordField passwordField;
    private JLabel loginStatusLabel;

    public SwingUI(BankData bankData,
                   AuthService authService,
                   AdminService adminService,
                   TransactionService transactionService,
                   TransactionHistoryService historyService,
                   StorageService storageService,
                   String dataFilePath) {
        this.bankData = bankData;
        this.authService = authService;
        this.storageService = storageService;
        this.dataFilePath = dataFilePath;

        setTitle("Online Bank Administration System");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(940, 640);
        setMinimumSize(new Dimension(780, 520));
        setLocationRelativeTo(null);

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to default LookAndFeel
        }

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveData();
                dispose();
                System.exit(0);
            }
        });

        cardLayout = new CardLayout();
        cardContainer = new JPanel(cardLayout);

        JPanel loginPanel = buildLoginPanel();
        customerPanel = new CustomerPanel(this, transactionService, historyService);
        adminPanel = new AdminPanel(this, adminService);

        cardContainer.add(loginPanel, CARD_LOGIN);
        cardContainer.add(customerPanel, CARD_CUSTOMER);
        cardContainer.add(adminPanel, CARD_ADMIN);

        add(cardContainer);
        cardLayout.show(cardContainer, CARD_LOGIN);
    }

    public static Font uiFont(int style, int size) {
        return new Font("Segoe UI", style, size);
    }

    /**
     * Builds a high-contrast solid-color button that renders consistently under Windows LookAndFeel.
     */
    public static JButton createPrimaryButton(String text, Color bgColor) {
        JButton btn = new JButton(text) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill = getModel().isPressed()
                        ? bgColor.darker()
                        : (getModel().isRollover() ? bgColor.brighter() : bgColor);
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(uiFont(Font.BOLD, 14));
        btn.setForeground(Color.WHITE);
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        return btn;
    }

    public void start() {
        SwingUtilities.invokeLater(() -> setVisible(true));
    }

    private JPanel buildLoginPanel() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(new Color(240, 244, 248));

        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 220, 232), 1),
                BorderFactory.createEmptyBorder(28, 36, 28, 36)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Online Bank System", SwingConstants.CENTER);
        title.setFont(uiFont(Font.BOLD, 22));
        title.setForeground(new Color(24, 64, 118));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        card.add(title, gbc);

        JLabel subtitle = new JLabel("Online Bank Administration Portal — Sign In", SwingConstants.CENTER);
        subtitle.setFont(uiFont(Font.PLAIN, 14));
        subtitle.setForeground(new Color(71, 85, 105));
        gbc.gridy = 1;
        card.add(subtitle, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 2;
        gbc.gridx = 0;
        JLabel idLabel = new JLabel("User ID:");
        idLabel.setFont(uiFont(Font.PLAIN, 14));
        card.add(idLabel, gbc);

        gbc.gridx = 1;
        userIdField = new JTextField(18);
        userIdField.setFont(uiFont(Font.PLAIN, 14));
        card.add(userIdField, gbc);

        gbc.gridy = 3;
        gbc.gridx = 0;
        JLabel pwdLabel = new JLabel("Password:");
        pwdLabel.setFont(uiFont(Font.PLAIN, 14));
        card.add(pwdLabel, gbc);

        gbc.gridx = 1;
        passwordField = new JPasswordField(18);
        passwordField.setFont(uiFont(Font.PLAIN, 14));
        card.add(passwordField, gbc);

        JButton loginBtn = createPrimaryButton("Sign In", new Color(24, 64, 118));
        loginBtn.addActionListener(e -> handleLogin());
        passwordField.addActionListener(e -> handleLogin());

        gbc.gridy = 4;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(14, 8, 6, 8);
        card.add(loginBtn, gbc);

        loginStatusLabel = new JLabel(" ", SwingConstants.CENTER);
        loginStatusLabel.setFont(uiFont(Font.PLAIN, 12));
        loginStatusLabel.setForeground(new Color(185, 28, 28));
        gbc.gridy = 5;
        gbc.insets = new Insets(4, 8, 4, 8);
        card.add(loginStatusLabel, gbc);

        JLabel hintLabel = new JLabel(
                "<html><center>Default Demo Accounts — Admin: admin01 / admin123<br>Customers: cust01 / pass123 &nbsp;|&nbsp; cust02 / pass456</center></html>",
                SwingConstants.CENTER
        );
        hintLabel.setFont(uiFont(Font.PLAIN, 12));
        hintLabel.setForeground(new Color(71, 85, 105));
        gbc.gridy = 6;
        card.add(hintLabel, gbc);

        wrapper.add(card);
        return wrapper;
    }

    private void handleLogin() {
        String userId = userIdField.getText().trim();
        String password = new String(passwordField.getPassword());

        try {
            User loggedIn = authService.login(userId, password);
            saveData();
            loginStatusLabel.setText(" ");
            passwordField.setText("");

            if (loggedIn instanceof Customer) {
                customerPanel.setCustomer((Customer) loggedIn);
                cardLayout.show(cardContainer, CARD_CUSTOMER);
            } else if (loggedIn instanceof Admin) {
                adminPanel.setAdmin((Admin) loggedIn);
                cardLayout.show(cardContainer, CARD_ADMIN);
            } else {
                JOptionPane.showMessageDialog(this, "Unsupported user role.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (InvalidLoginException | AccountLockedException ex) {
            saveData();
            loginStatusLabel.setText(ex.getMessage());
        }
    }

    public void logout() {
        saveData();
        userIdField.setText("");
        passwordField.setText("");
        loginStatusLabel.setText(" ");
        cardLayout.show(cardContainer, CARD_LOGIN);
    }

    void saveData() {
        try {
            storageService.save(bankData, dataFilePath);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Warning: Failed to save data (" + ex.getMessage() + ")",
                    "Save Warning", JOptionPane.WARNING_MESSAGE);
        }
    }
}
