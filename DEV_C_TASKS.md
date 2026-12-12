# 組員 C 任務清單：存檔、交易紀錄查詢、CLI 介面

> 你的分支：請從最新的 `main` 開 `feature/developer-c`，完成後發 Pull Request，**不要直接推 `main`**。
> 先 `git pull origin main`，A 與 B 的程式都已經在裡面了。

## 0. 你要做的事（總覽）

| # | 項目 | 新增的檔案 | 優先度 |
| :-- | :--- | :--- | :--- |
| 1 | 存檔 / 讀檔 | `service/FileStorageService.java` | 最先做 |
| 2 | 交易紀錄查詢 | `service/TransactionHistoryService.java` | 第二 |
| 3 | CLI 介面 | `ui/ConsoleUI.java`（可拆 `CustomerMenu` / `AdminMenu`） | 第三 |
| 4 | 主程式串接 | 修改 `Main.java` | 最後 |

做完 1、2 就能先用簡單的程式測試，不用等 CLI 全部完成。

---

## 1. FileStorageService（存檔 / 讀檔）

實作現成的介面 `com.onlinebank.service.StorageService`：

```java
void save(BankData data, String filePath) throws IOException;
BankData load(String filePath) throws IOException, ClassNotFoundException;
```

- 用 `ObjectOutputStream` / `ObjectInputStream` 存整個 `BankData`（所有 Model 都已實作 `Serializable`，不需要另外處理）。
- 檔名固定用 `bank_data.dat`（已在 `.gitignore`，不會被推上 GitHub）。
- 存檔失敗時不可讓程式閃退，要拋出 `IOException` 給 UI 顯示訊息。
- **建議先寫入暫存檔再改名**，避免存到一半當機把舊資料毀掉。

**完成標準**：存檔後重開程式，使用者、帳戶、餘額、交易紀錄都還在。

---

## 2. TransactionHistoryService（交易紀錄查詢）

資料來源是 `account.getTransactions()`（回傳 `List<Transaction>`，不可修改）。請提供：

- `List<Transaction> getAll(Account account)`：依時間由新到舊。
- `List<Transaction> filterByType(Account account, TransactionType type)`：依類型篩選。
- `List<Transaction> getRecent(Account account, int n)`：最近 n 筆。

不要在這個類別裡 `System.out.println`，只回傳資料，顯示交給 UI。

---

## 3. ConsoleUI（CLI 選單）

### 規則（很重要）
- **所有 `Scanner` 與 `System.out` 只能寫在 `ui` 套件裡**，service 層已經是乾淨的，不要改。
- 輸入防呆：金額輸入非數字、空白、負數都不能讓程式閃退（捕捉 `NumberFormatException`）。
- 所有 service 方法都會拋 `BankException` 的子類，UI 一律 `catch (BankException e)` 後印出 `e.getMessage()`（訊息已經是中文）。

### 3.1 登入畫面
呼叫 `authService.login(userId, password)`，回傳 `User`：

- 成功 → 用 `instanceof Customer` / `instanceof Admin` 決定顯示哪個選單。
- 失敗 → 捕捉 `InvalidLoginException`、`AccountLockedException`，顯示訊息後回到登入畫面。
- 要有「離開系統」選項。

### 3.2 客戶選單（Customer）
| 功能 | 呼叫 |
| :--- | :--- |
| 查看名下所有帳戶與餘額 | `customer.getAccounts()` |
| 存款 | `transactionService.deposit(帳號, 金額)` |
| 提款 | `transactionService.withdraw(帳號, 金額)` |
| 轉帳 | `transactionService.transfer(來源, 目標, 金額)` |
| 查詢交易明細 | 你的 `TransactionHistoryService` |
| 修改密碼 | `customer.changePassword(新密碼)` |
| 登出 | 回到登入畫面 |

> ⚠️ **安全重點**：`TransactionService` **不會**檢查帳戶是不是登入者的。
> 存款、提款、轉帳的「來源帳號」、查餘額、查明細，都必須先確認 `customer.findAccount(帳號).isPresent()`，不是自己的帳戶就拒絕。
> 轉帳的「目標帳號」可以是別人的，不需要檢查。

### 3.3 管理員選單（Admin）
全部在 `AdminService`，第一個參數都是登入的 `Admin`：

| 功能 | 呼叫 |
| :--- | :--- |
| 新增客戶 | `registerCustomer(admin, userId, name, password)` |
| 為客戶開戶 | `openAccountForCustomer(admin, customerUserId, account)` |
| 凍結帳戶 | `freezeAccount(admin, 帳號)` |
| 解凍帳戶 | `unfreezeAccount(admin, 帳號)` |
| 解鎖被鎖定的使用者 | `unlockUser(admin, userId)` |
| 檢視所有使用者 | `getAllUsers(admin)` |
| 檢視所有帳戶 | `getAllAccounts(admin)` |

開戶時讓管理員選帳戶類型：

```java
new SavingsAccount(帳號, 戶主userId, 初始餘額, 年利率)      // 例如 0.02
new CheckingAccount(帳號, 戶主userId, 初始餘額, 透支額度)   // 例如 5000
```

帳號不可重複。可以自動產生（例如 `ACC-` + 流水號），也可以讓管理員輸入，擇一即可。

---

## 4. 修改 Main.java

目前 `Main` 是 A 寫的自動驗證流程。請改成：

1. 啟動時如果 `bank_data.dat` 存在 → `load()`。
2. 不存在 → 建立預設資料（至少 1 個 Admin、2 個 Customer、各有帳戶）。**一定要有預設 Admin，否則沒人能登入管理。**
3. 建立 `AuthService`、`AdminService`、`TransactionService`，交給 `ConsoleUI`。
4. 每次重要操作成功後、以及離開系統時 `save()`。

原本的自動驗證流程請**搬到 `test/` 底下保留**，不要直接刪掉（報告時可以展示）。

---

## 5. 驗收清單（做完請逐項勾選）

- [ ] 用 `admin01` / `admin123` 登入，進入管理員選單
- [ ] 新增客戶、開活存與支票兩個帳戶（1 對多）
- [ ] 客戶登入後存款、提款、轉帳，餘額正確
- [ ] 支票帳戶可透支到額度上限，超過會顯示錯誤訊息
- [ ] 密碼連續錯 3 次被鎖定，只有管理員能解鎖
- [ ] 帳戶被凍結後存提轉都被拒絕
- [ ] 客戶**不能**操作別人的帳戶（轉出、查詢）
- [ ] 輸入英文字母當金額，程式不會當掉
- [ ] 離開再重開，資料還在

## 6. 編譯與執行（Windows PowerShell）

```powershell
$files = Get-ChildItem src,test -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d out $files
java "-Dfile.encoding=UTF-8" -cp out com.onlinebank.Main
```

> 注意：電腦若只有 JRE 8，`javac` 會找不到。請安裝 JDK 17 或在 IDE 指定 JDK。

## 7. 有問題找誰

- 登入、鎖定、管理員功能：組員 A
- 帳戶、存提轉、例外：組員 B（說明見 `docs/DeveloperB-README.md`）
- 整體架構：`HANDOFF_DEV_B_C.md`
