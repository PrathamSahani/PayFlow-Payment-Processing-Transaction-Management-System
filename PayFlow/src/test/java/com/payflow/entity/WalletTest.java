package com.payflow.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class WalletTest {
    
    private Wallet wallet;
    
    @BeforeEach
    void setUp() {
        wallet = new Wallet();
        wallet.setWalletNumber("WAL12345678");
        wallet.setBalance(BigDecimal.valueOf(10000.00));
        wallet.setCurrency("INR");
    }
    
    @Test
    void testDebit_Success() {
        wallet.debit(BigDecimal.valueOf(500.00));
        assertEquals(BigDecimal.valueOf(9500.00), wallet.getBalance());
    }
    
    @Test
    void testDebit_InsufficientBalance() {
        assertThrows(IllegalArgumentException.class, () -> 
            wallet.debit(BigDecimal.valueOf(15000.00))
        );
        assertEquals(BigDecimal.valueOf(10000.00), wallet.getBalance());
    }
    
    @Test
    void testDebit_ExactBalance() {
        wallet.debit(BigDecimal.valueOf(10000.00));
        assertEquals(0, wallet.getBalance().compareTo(BigDecimal.ZERO));
    }
    
    @Test
    void testCredit_Success() {
        wallet.credit(BigDecimal.valueOf(500.00));
        assertEquals(BigDecimal.valueOf(10500.00), wallet.getBalance());
    }
    
    @Test
    void testCredit_ZeroAmount() {
        wallet.credit(BigDecimal.ZERO);
        assertEquals(BigDecimal.valueOf(10000.00), wallet.getBalance());
    }
}
