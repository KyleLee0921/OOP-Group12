package com.onlinebank.service;

import com.onlinebank.model.Account;
import com.onlinebank.model.Transaction;
import com.onlinebank.model.TransactionType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 交易紀錄查詢服務（開發 C 負責）。
 * 提供依時間排序（由新到舊）、依交易類型篩選與取得最近 N 筆紀錄的純查詢功能。
 * 不直接輸出至終端機，僅回傳資料清單供 UI 層顯示。
 */
public class TransactionHistoryService {

    /**
     * 取得指定帳戶的所有交易紀錄，依時間由新到舊排序。
     * 若多筆交易時間戳記相同，保留較晚加入的紀錄在前面。
     *
     * @param account 目標銀行帳戶
     * @return 由新到舊排序的不可修改交易紀錄清單
     */
    public List<Transaction> getAll(Account account) {
        if (account == null) {
            throw new IllegalArgumentException("Account cannot be null");
        }

        List<Transaction> result = new ArrayList<>(account.getTransactions());
        // 先反轉讓較晚加入的紀錄在前，再進行穩定排序確保同一時間點的新紀錄維持在前
        Collections.reverse(result);
        result.sort(Comparator.comparing(Transaction::getTimestamp).reversed());
        return Collections.unmodifiableList(result);
    }

    /**
     * 依指定交易類型篩選帳戶交易紀錄，依時間由新到舊排序。
     *
     * @param account 目標銀行帳戶
     * @param type    交易類型（如 DEPOSIT、WITHDRAWAL 等）
     * @return 符合類型的不可修改交易紀錄清單
     */
    public List<Transaction> filterByType(Account account, TransactionType type) {
        if (type == null) {
            throw new IllegalArgumentException("TransactionType cannot be null");
        }

        List<Transaction> all = getAll(account);
        List<Transaction> filtered = new ArrayList<>();
        for (Transaction tx : all) {
            if (tx.getType() == type) {
                filtered.add(tx);
            }
        }
        return Collections.unmodifiableList(filtered);
    }

    /**
     * 取得指定帳戶最近 n 筆交易紀錄（由新到舊）。
     *
     * @param account 目標銀行帳戶
     * @param n       欲取得的筆數（若 <= 0 則回傳空清單）
     * @return 最近 n 筆的不可修改交易紀錄清單
     */
    public List<Transaction> getRecent(Account account, int n) {
        if (account == null) {
            throw new IllegalArgumentException("Account cannot be null");
        }
        if (n <= 0) {
            return Collections.emptyList();
        }

        List<Transaction> all = getAll(account);
        int count = Math.min(n, all.size());
        return Collections.unmodifiableList(new ArrayList<>(all.subList(0, count)));
    }
}
