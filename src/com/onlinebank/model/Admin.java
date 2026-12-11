package com.onlinebank.model;

/**
 * 銀行管理員類別（繼承 User）。
 * 擁有開戶、凍結/解凍帳戶、解鎖使用者與檢視全系統帳戶的權限。
 */
public class Admin extends User {
    private static final long serialVersionUID = 1L;

    private final String employeeId;

    public Admin(String userId, String name, String password, String employeeId) {
        super(userId, name, password);
        this.employeeId = (employeeId == null || employeeId.trim().isEmpty())
                ? "EMP-" + userId
                : employeeId.trim();
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }

    public String getEmployeeId() {
        return employeeId;
    }

    @Override
    public String toString() {
        return super.toString() + String.format(", EmployeeID=%s", employeeId);
    }
}
