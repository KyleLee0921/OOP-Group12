package com.onlinebank.service;

import com.onlinebank.exception.AccountLockedException;
import com.onlinebank.exception.InvalidLoginException;
import com.onlinebank.model.BankData;
import com.onlinebank.model.User;

/**
 * 身分驗證服務（開發 A 負責）。
 * 負責登入驗證、記錄連續密碼錯誤次數，以及達 3 次時自動鎖定帳號。
 * 注意：本類別不直接操作 System.out 或 Scanner，僅透過回傳值與例外與 UI 層互動。
 */
public class AuthService {
    private final BankData bankData;

    public AuthService(BankData bankData) {
        if (bankData == null) {
            throw new IllegalArgumentException("bankData 不可為 null");
        }
        this.bankData = bankData;
    }

    /**
     * 驗證使用者登入。
     *
     * @param userId   使用者 ID
     * @param password 密碼
     * @return 登入成功的 User 物件（可能是 Customer 或 Admin）
     * @throws InvalidLoginException  帳號不存在或密碼錯誤（未達鎖定上限）
     * @throws AccountLockedException 帳號已鎖定，或此次錯誤使失敗次數達 3 次而觸發鎖定
     */
    public User login(String userId, String password)
            throws InvalidLoginException, AccountLockedException {
        if (userId == null || userId.trim().isEmpty() || password == null) {
            throw new InvalidLoginException("使用者 ID 或密碼不可為空");
        }

        User user = bankData.getUser(userId.trim());
        if (user == null) {
            throw new InvalidLoginException("查無此使用者 ID: " + userId);
        }

        if (user.isLocked()) {
            throw new AccountLockedException(
                    "使用者帳號 " + user.getUserId() + " 已被鎖定，只能由管理員（Admin）解除鎖定");
        }

        if (user.verifyPassword(password)) {
            user.resetFailedLoginAttempts();
            return user;
        }

        boolean nowLocked = user.recordFailedLogin();
        if (nowLocked) {
            throw new AccountLockedException(
                    "密碼連續錯誤已達 " + User.MAX_FAILED_ATTEMPTS + " 次，帳號 " + user.getUserId()
                            + " 已被鎖定，請聯繫管理員解鎖");
        }

        int remaining = User.MAX_FAILED_ATTEMPTS - user.getFailedLoginAttempts();
        throw new InvalidLoginException("密碼錯誤，剩餘嘗試次數: " + remaining);
    }
}
