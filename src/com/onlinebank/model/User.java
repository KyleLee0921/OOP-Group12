package com.onlinebank.model;

import java.io.Serializable;

/**
 * 使用者抽象父類別（展現封裝與繼承）。
 * 所有系統使用者（Customer、Admin）皆繼承此類別。
 */
public abstract class User implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final int MAX_FAILED_ATTEMPTS = 3;

    private final String userId;
    private String name;
    private String password;
    private boolean locked;
    private int failedLoginAttempts;

    public User(String userId, String name, String password) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("userId cannot be empty");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("name cannot be empty");
        }
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("password cannot be empty");
        }
        this.userId = userId.trim();
        this.name = name.trim();
        this.password = password;
        this.locked = false;
        this.failedLoginAttempts = 0;
    }

    /**
     * 取得使用者角色名稱（多型方法，由子類別實作）。
     */
    public abstract String getRole();

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.trim().isEmpty()) {
            this.name = name.trim();
        }
    }

    /**
     * 驗證密碼是否正確（不直接暴露原始密碼 getter，保護封裝性）。
     */
    public boolean verifyPassword(String inputPassword) {
        return this.password.equals(inputPassword);
    }

    public void changePassword(String newPassword) {
        if (newPassword == null || newPassword.isEmpty()) {
            throw new IllegalArgumentException("New password cannot be empty");
        }
        this.password = newPassword;
    }

    public boolean isLocked() {
        return locked;
    }

    public int getFailedLoginAttempts() {
        return failedLoginAttempts;
    }

    /**
     * 記錄一次登入失敗；若連續失敗達 MAX_FAILED_ATTEMPTS（3 次）則自動鎖定帳號。
     *
     * @return 是否因此次失敗而進入鎖定狀態
     */
    public boolean recordFailedLogin() {
        this.failedLoginAttempts++;
        if (this.failedLoginAttempts >= MAX_FAILED_ATTEMPTS) {
            this.locked = true;
        }
        return this.locked;
    }

    /**
     * 登入成功時重設失敗次數。
     */
    public void resetFailedLoginAttempts() {
        this.failedLoginAttempts = 0;
    }

    /**
     * 解除帳號鎖定並重設失敗次數。
     * 業務規則：此方法僅應由 AdminService 在驗證管理員權限後呼叫。
     */
    public void unlockAccount() {
        this.locked = false;
        this.failedLoginAttempts = 0;
    }

    @Override
    public String toString() {
        return String.format("[%s] ID=%s, Name=%s, Status=%s",
                getRole(), userId, name, locked ? "LOCKED" : "ACTIVE");
    }
}
