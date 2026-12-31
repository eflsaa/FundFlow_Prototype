package com.example.model;

import androidx.annotation.Keep;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.IgnoreExtraProperties;
import java.math.BigDecimal;
import java.util.Date;

/**
 * Matches Class Diagram entity ExpenseRecord and ERD table EXPENSE_RECORDS.
 */
@Keep
@IgnoreExtraProperties
public class ExpenseRecord {
    private String expenseId;
    private String holderId;
    private BigDecimal amount;
    private String category;
    private String paymentMethod;
    private String note;
    private Date expenseDate;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public ExpenseRecord() {
        this("", "", BigDecimal.ZERO, "Other", "E-Wallet", "", new Date());
    }

    public ExpenseRecord(String expenseId, String holderId, BigDecimal amount,
                         String category, String paymentMethod, String note, Date expenseDate) {
        this.expenseId = expenseId != null ? expenseId : "";
        this.holderId = holderId != null ? holderId : "";
        this.amount = amount != null ? amount : BigDecimal.ZERO;
        this.category = category != null ? category : "Other";
        this.paymentMethod = paymentMethod != null ? paymentMethod : "E-Wallet";
        this.note = note != null ? note : "";
        this.expenseDate = expenseDate != null ? expenseDate : new Date();
    }

    public void updAmount(BigDecimal newAmount) {
        if (newAmount == null || newAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Expense amount must be greater than zero.");
        }
        this.amount = newAmount;
    }

    public void updCategory(String newCategory) {
        if (newCategory == null || newCategory.trim().isEmpty()) {
            throw new IllegalArgumentException("Category cannot be empty.");
        }
        this.category = newCategory.trim();
    }

    public boolean isValid() {
        return amount != null
                && amount.compareTo(BigDecimal.ZERO) > 0
                && amount.compareTo(BigDecimal.valueOf(100_000_000L)) <= 0
                && category != null && !category.trim().isEmpty() && category.trim().length() <= 50
                && expenseDate != null && expenseDate.getTime() > 0L;
    }

    public String getExpenseId() { return expenseId; }
    public void setExpenseId(String expenseId) { this.expenseId = expenseId != null ? expenseId : ""; }

    public String getHolderId() { return holderId; }
    public void setHolderId(String holderId) { this.holderId = holderId != null ? holderId : ""; }

    public BigDecimal getAmount() { return amount != null ? amount : BigDecimal.ZERO; }
    public void setAmount(BigDecimal amount) { this.amount = amount != null ? amount : BigDecimal.ZERO; }

    public double getAmountDouble() { return getAmount().doubleValue(); }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category != null ? category : "Other"; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod != null ? paymentMethod : "E-Wallet"; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note != null ? note : ""; }

    public Date getExpenseDate() { return expenseDate; }
    public void setExpenseDate(Date expenseDate) { this.expenseDate = expenseDate != null ? expenseDate : new Date(); }

    public long getExpenseDateMillis() { return expenseDate != null ? expenseDate.getTime() : 0L; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}
