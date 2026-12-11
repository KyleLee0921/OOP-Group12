# 開發 B 與開發 C 介面交接說明（由開發 A 提供）

這份文件說明開發 A 已經建置完成的專案骨架與共用規格，方便 **開發 B（帳戶與交易邏輯）** 與 **開發 C（存檔、交易紀錄與 CLI 介面）** 直接平行開發並無痛整合。

---

## 1. 目前專案結構

```text
src/com/onlinebank/
├── Main.java                       # 主程式入口（含預設測試資料與開發 A 驗證流程）
├── exception/
│   ├── BankException.java          # 基礎自訂例外（所有業務例外皆繼承此類）
│   ├── InvalidLoginException.java  # 登入帳號或密碼錯誤
│   ├── AccountLockedException.java # 連續錯誤 3 次觸發鎖定
│   ├── UnauthorizedException.java  # 非管理員執行管理操作
│   ├── AccountNotFoundException.java # 查無使用者或帳戶
│   ├── AccountFrozenException.java # 帳戶已凍結，禁止交易
│   ├── InsufficientBalanceException.java # 餘額（含透支額度）不足
│   └── InvalidAmountException.java # 金額 <= 0
├── model/
│   ├── User.java                   # 抽象父類別（Serializable）
│   ├── Customer.java               # 客戶（繼承 User，1 對多 List<Account>）
│   ├── Admin.java                  # 管理員（繼承 User）
│   ├── Account.java                # 銀行帳戶抽象父類別（Serializable，供開發 B 繼承）
│   ├── TransactionType.java        # 交易類型 enum
│   ├── Transaction.java            # 交易紀錄骨架（Serializable，供開發 C 擴充）
│   └── BankData.java               # 系統資料容器（Serializable，集中存 users 與 accounts）
└── service/
    ├── AuthService.java            # 登入與 3 次失敗鎖定邏輯
    ├── AdminService.java           # 開戶、凍結/解凍、解鎖使用者、檢視清單
    └── StorageService.java         # 存檔/讀檔介面（供開發 C 實作）
```

---

## 2. 給「開發 B」的實作與對接指南（帳戶多型與交易核心）

### 你需要建立的類別
1. **`com.onlinebank.model.SavingsAccount`**（繼承 `Account`）
   - 須加上 `private static final long serialVersionUID = 1L;`。
   - 新增欄位：`private double interestRate;`（例如年利率 `0.02`）。
   - 實作抽象方法：
     - `getAccountType()` → 回傳 `"SAVINGS"`。
     - `withdraw(double amount)` → 先呼叫父類別 `validateActive()` 與 `validatePositiveAmount(amount)`，檢查 `getBalance() < amount` 拋出 `InsufficientBalanceException`，再透過 `adjustBalance(-amount)` 扣款並呼叫 `addTransaction(...)` 記錄 `TransactionType.WITHDRAWAL`。
     - `calculateInterest()` → 回傳 `getBalance() * interestRate`（或自行定義利息公式）。
2. **`com.onlinebank.model.CheckingAccount`**（繼承 `Account`）
   - 須加上 `private static final long serialVersionUID = 1L;`。
   - 新增欄位：`private double overdraftLimit;`（透支額度，例如 `5000.0`）。
   - 實作抽象方法：
     - `getAccountType()` → 回傳 `"CHECKING"`。
     - `withdraw(double amount)` → 呼叫 `validateActive()` 與 `validatePositiveAmount(amount)`，允許扣款至 `-overdraftLimit`（若 `getBalance() + overdraftLimit < amount` 才拋出 `InsufficientBalanceException`），透過 `adjustBalance(-amount)` 扣款並寫入 `Transaction`。
     - `calculateInterest()` → 回傳 `0.0`。
3. **`com.onlinebank.service.TransactionService`**（交易服務）
   - 建構子接收 `BankData bankData`。
   - 提供方法（**不可寫 `System.out.println` 或 `Scanner`**，一律透過回傳值或拋出 `BankException` 子類）：
     - `deposit(String accountNumber, double amount)`
     - `withdraw(String accountNumber, double amount)`
     - `transfer(String fromAccountNumber, String toAccountNumber, double amount)`
       - **防呆重點**：檢查不可自己轉給自己、檢查雙方帳號存在、檢查雙方帳戶皆未凍結（`isFrozen()`）、金額 > 0、扣款成功後才入帳，並為雙方各寫入一筆 `TRANSFER_OUT` / `TRANSFER_IN` 的 `Transaction`。
     - `getBalance(String accountNumber)`

### 如何接上開發 A 的架構
- 當你完成 `SavingsAccount` 與 `CheckingAccount` 後，可直接呼叫開發 A 的 `AdminService.openAccountForCustomer(admin, "cust01", new SavingsAccount(...))` 開戶，並把 `Main.java` 裡的 `BasicTestAccount` 替換掉。

---

## 3. 給「開發 C」的實作與對接指南（資料持久化、紀錄與 CLI 選單）

### 你需要建立的類別
1. **`com.onlinebank.service.FileStorageService`**（實作 `StorageService` 介面）
   - 使用 Java 原生 `ObjectOutputStream` 與 `ObjectInputStream` 實作：
     - `save(BankData data, String filePath)`：將整個 `BankData` 寫入 `.dat` 檔案（例如 `bank_data.dat`）。
     - `load(String filePath)`：若檔案存在則反序列化回傳 `BankData`；若檔案不存在可由 `Main` 初始化預設測試資料。
   - 因為 `BankData`、`User`、`Customer`、`Admin`、`Account`、`Transaction` 都已實作 `Serializable`，整包物件關聯會自動保存。
2. **交易紀錄查詢功能**（可擴充於 `Transaction` 或新增 `TransactionHistoryService`）
   - 透過 `account.getTransactions()` 取得該帳戶所有 `Transaction` 清單。
   - 提供依交易類型（`TransactionType`）或時間排序/篩選的查詢方法。
3. **`com.onlinebank.ui.ConsoleUI`**（CLI 終端機互動選單）
   - 負責所有 `Scanner` 輸入讀取、防呆（輸入非數字時捕捉 `NumberFormatException` 不閃退）與 `System.out.println` 畫面排版。
   - **登入畫面**：呼叫 `authService.login(userId, password)`，並 `catch (InvalidLoginException | AccountLockedException e)` 顯示錯誤訊息。
   - **依登入角色切換選單**：
     - 若 `loggedInUser instanceof Customer`：顯示客戶選單（查看名下所有帳戶與餘額、存款、提款、轉帳、查看交易明細、登出）。
     - 若 `loggedInUser instanceof Admin`：顯示管理員選單（新增客戶、為客戶開立活存/支票帳戶、凍結/解凍帳戶、解鎖被鎖定使用者、檢視所有使用者與帳戶、登出）。
   - **自動存檔**：每次重要操作完成或離開系統時呼叫 `storageService.save(bankData, "bank_data.dat")`。

---

## 4. 編譯與執行指令（純 Java）

在專案根目錄 `online_bank_systems` 執行（PowerShell）：

```powershell
# 編譯所有 .java 檔到 out/
New-Item -ItemType Directory -Force -Path out | Out-Null
$files = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d out $files

# 執行主程式
java "-Dfile.encoding=UTF-8" -cp out com.onlinebank.Main
```
