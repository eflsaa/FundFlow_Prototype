package com.example.model;

import androidx.annotation.Keep;
import com.google.firebase.firestore.IgnoreExtraProperties;
import java.math.BigDecimal;

/**
 * Matches Class Diagram entity CurrentBalance and ERD table CURRENT_BALANCE.
 * Implements getBalance(), addBalance(amount), and updBalance(amount) from Sequence 3.
 */
@Keep
@IgnoreExtraProperties
public class CurrentBalance extends SavingsBalance {

    public CurrentBalance() {
        super();
    }

    public CurrentBalance(String balanceId, String holderId, BigDecimal amount) {
        super(balanceId, holderId, amount);
    }

    @Override
    public BigDecimal addBalance(BigDecimal delta) {
        return super.addBalance(delta);
    }
}
