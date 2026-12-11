package com.onlinebank;
import com.onlinebank.model.*;
import com.onlinebank.service.*;
import com.onlinebank.exception.*;
import java.io.*;

public class DeveloperBTest {
    private static int checks;
    interface Action { void run() throws Exception; }
    static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
        checks++; System.out.println("PASS: " + label);
    }
    static void reject(Class<? extends Exception> type, Action action, String label) throws Exception {
        try { action.run(); } catch (Exception e) { check(type.isInstance(e), label); return; }
        throw new AssertionError("Expected rejection: " + label);
    }
    public static void main(String[] args) throws Exception {
        BankData data = new BankData();
        Account s = new SavingsAccount("S", "c1", 1000, .02);
        Account c = new CheckingAccount("C", "c2", 1000, 500);
        data.addAccount(s); data.addAccount(c);
        TransactionService service = new TransactionService(data);
        check(s.getAccountType().equals("SAVINGS"), "savings type");
        check(c.getAccountType().equals("CHECKING"), "checking type");
        check(s.calculateInterest()==20 && c.calculateInterest()==0,"polymorphic interest");
        reject(InsufficientBalanceException.class, ()->service.withdraw("S",1300),"savings rejects overdraft");
        service.withdraw("C",1300); check(c.getBalance()==-300,"checking permits overdraft");
        service.withdraw("C",200); check(c.getBalance()==-500,"exact overdraft limit");
        reject(InsufficientBalanceException.class,()->service.withdraw("C",1),"overdraft exceeded");
        service.deposit("C",1500); check(c.getBalance()==1000,"deposit restores balance");
        int sn=s.getTransactions().size(), cn=c.getTransactions().size();
        service.transfer("S","C",250);
        check(s.getBalance()==750 && c.getBalance()==1250,"transfer balances");
        check(s.getTransactions().size()==sn+1 && c.getTransactions().size()==cn+1,"exactly two transfer records");
        Transaction out=s.getTransactions().get(sn), in=c.getTransactions().get(cn);
        check(out.getType()==TransactionType.TRANSFER_OUT && in.getType()==TransactionType.TRANSFER_IN,"transfer record types");
        check(out.getBalanceAfter()==750 && in.getBalanceAfter()==1250 && out.getAmount()==250 && in.getAmount()==250,"transfer record values");
        check("S".equals(out.getSourceAccountNumber()) && "C".equals(in.getTargetAccountNumber()),"transfer record accounts");
        sn++; cn++;
        c.setFrozen(true);
        reject(AccountFrozenException.class,()->service.transfer("S","C",100),"frozen destination");
        reject(AccountFrozenException.class,()->service.transfer("C","S",100),"frozen source");
        reject(AccountFrozenException.class,()->service.deposit("C",100),"frozen deposit");
        c.setFrozen(false);
        reject(BankException.class,()->service.transfer("S","S",1),"self transfer");
        reject(AccountNotFoundException.class,()->service.transfer("S","missing",1),"missing destination");
        reject(InsufficientBalanceException.class,()->service.transfer("S","C",751),"insufficient transfer funds");
        for(double invalid : new double[]{0,-1,Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY}) {
            reject(InvalidAmountException.class,()->service.deposit("S",invalid),"invalid deposit "+invalid);
            reject(InvalidAmountException.class,()->service.withdraw("C",invalid),"invalid withdrawal "+invalid);
            reject(InvalidAmountException.class,()->service.transfer("S","C",invalid),"invalid transfer "+invalid);
        }
        check(s.getBalance()==750 && c.getBalance()==1250 && s.getTransactions().size()==sn && c.getTransactions().size()==cn,"all rejected operations preserve balances and records");
        service.transfer("C","S",1750); check(c.getBalance()==-500 && s.getBalance()==2500,"transfer uses overdraft rule");
        check(service.getBalance("S")==2500,"balance inquiry");
        Account huge=new SavingsAccount("H","c1",Double.MAX_VALUE,0); data.addAccount(huge);
        reject(InvalidAmountException.class,()->service.deposit("H",Double.MAX_VALUE),"deposit overflow");
        Account huge2=new SavingsAccount("H2","c1",Double.MAX_VALUE,0); data.addAccount(huge2);
        reject(InvalidAmountException.class,()->service.transfer("H2","H",Double.MAX_VALUE),"transfer overflow");
        check(huge.getBalance()==Double.MAX_VALUE && huge2.getBalance()==Double.MAX_VALUE,"overflow preserves balances");
        reject(IllegalArgumentException.class,()->new SavingsAccount("X","c1",Double.NaN,0),"invalid initial balance");
        reject(IllegalArgumentException.class,()->new CheckingAccount("X","c1",0,-1),"invalid overdraft");
        reject(IllegalArgumentException.class,()->new SavingsAccount("X","c1",0,Double.NaN),"invalid interest rate");
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(ObjectOutputStream stream=new ObjectOutputStream(bytes)){stream.writeObject(data);}
        try(ObjectInputStream stream=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){
            BankData restored=(BankData)stream.readObject();
            check(restored.getAccount("C") instanceof CheckingAccount && restored.getAccount("C").getBalance()==-500 && restored.getAccount("C").getTransactions().size()==c.getTransactions().size(),"serialization round trip");
        }
        System.out.println("ALL "+checks+" CHECKS PASSED");
    }
}
