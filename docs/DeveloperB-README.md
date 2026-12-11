# Developer B — integration notes

Based on the uploaded OOP-Group12 snapshot and HANDOFF_DEV_B_C.md.

## Files to copy into the existing Git checkout (only these files)
- src/com/onlinebank/model/Account.java (modified)
- src/com/onlinebank/model/SavingsAccount.java (new)
- src/com/onlinebank/model/CheckingAccount.java (new)
- src/com/onlinebank/service/TransactionService.java (new)
- src/com/onlinebank/Main.java (modified: replace BasicTestAccount with actual subclasses)
- test/com/onlinebank/DeveloperBTest.java
- docs/DeveloperB-README.md
- docs/DeveloperB-TEST_RESULTS.txt
- docs/DeveloperB-MAIN_RESULTS.txt

Do not overwrite newer A/C changes to Account.java or Main.java; compare and merge instead. No .git metadata is included. All other source files are the original snapshot, provided only for standalone compilation.

## PowerShell (from repository root)
```powershell
$files = Get-ChildItem src,test -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d out $files
java -cp out com.onlinebank.DeveloperBTest
java '-Dfile.encoding=UTF-8' -cp out com.onlinebank.Main
```

## API for Developer C
`new TransactionService(bankData)`; `deposit(String,double)`, `withdraw(String,double)`, `transfer(String,String,double)`, `getBalance(String)`; operations declare BankException. The caller must enforce authenticated ownership of source accounts (and balance inquiries) before calling these APIs. No UI or file I/O in service. Catch BankException in UI. Transfer writes exactly one TRANSFER_OUT and one TRANSFER_IN; do not add duplicate records in UI. Save using C's StorageService after successful operations.

## Design and limitations
- Existing double signatures retained per handoff; floating-point rounding is not eliminated. Not a real-money banking engine.
- Account validates finite initial balance and finite positive transaction amounts; deposits reject overflow.
- Account.transferTo validates both accounts, debit rules, and resulting balances before mutation; minimumBalance() is overridden by CheckingAccount. This provides consistency for expected validation failures in single-threaded memory, not database/crash/concurrency atomicity.
- Savings interest is simple annual calculation, not automatic credit. Frozen accounts reject fund movements but permit balance inquiry (caller must authorize). Initial balances remain nonnegative per A's constructor.
- Same-account transfer uses existing BankException rather than adding a new exception class.
- Authentication/authorization and persistent save/UI integration remain A/C responsibilities. Serialization round-trip tested; no C implementation available in snapshot.
- Main remains A's baseline demo with actual subclasses substituted. If C has since changed Main, preserve C's entry point and integrate account construction manually.
- 44 standalone checks passed; Java source compiled with --release 8 on installed JDK. See result files.
