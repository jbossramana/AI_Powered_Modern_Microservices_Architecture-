package com.example.savings.usecase.port;

public interface AccountDataPort {
    boolean exists(String accountId);
    String getBalance(String accountId);
    String getTransactionHistory(String accountId);
}
