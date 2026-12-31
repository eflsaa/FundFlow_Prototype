package com.example.model;

import androidx.annotation.Keep;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.IgnoreExtraProperties;
import java.math.BigDecimal;

/**
 * Matches Class Diagram entity SavingsBalance and ERD table SAVINGS_BALANCES.
 */
@Keep
@IgnoreExtraProperties
public class SavingsBalance {
    private String balanceId;
    private String holderId;
    private BigDecimal amount;
    private Timestamp updatedAt;

    public SavingsBalance() {
        this("", "", BigDecimal.ZERO);
    }

    public SavingsBalance(String balanceId, String holderId, BigDecimal amount) {
        this.balanceId = balanceId != null ? balanceId : "";
        this.holderId = holderId != null ? holderId : "";
        this.amount = amount != null ? amount : BigDecimal.ZERO;
    }

    public void updBalance(BigDecimal newAmount) {
        if (newAmount == null || newAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Current balance cannot be negative.");
        }
        this.amount = newAmount;
    }

    /**
     * Class Diagram method: +addBalance(amount: Decimal): Decimal
     */
    public BigDecimal addBalance(BigDecimal delta) {
        if (delta == null || delta.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount to add must be greater than zero.");
        }
        this.amount = getBalance().add(delta);
        return this.amount;
    }

    public BigDecimal getBalance() {
        return amount != null ? amount : BigDecimal.ZERO;
    }

    public String getBalanceId() { return balanceId; }
    public void setBalanceId(String balanceId) { this.balanceId = balanceId != null ? balanceId : ""; }

    public String getHolderId() { return holderId; }
    public void setHolderId(String holderId) { this.holderId = holderId != null ? holderId : ""; }

    public BigDecimal getAmount() { return getBalance(); }
    public void setAmount(BigDecimal amount) { this.amount = amount != null ? amount : BigDecimal.ZERO; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}
