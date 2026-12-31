package com.example.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Matches Class Diagram entity PersonalAccountHolder and ERD table PERSONAL_ACCOUNT_HOLDER.
 */
public class PersonalAccountHolder {
    private String holderId;
    private String userId;
    private String displayName;
    private CurrentBalance currentBalance;
    private final List<ExpenseRecord> expenseRecords = new ArrayList<>();
    private final List<FinancialPlan> financialPlans = new ArrayList<>();

    public PersonalAccountHolder() {
        this("", "", "");
    }

    public PersonalAccountHolder(String holderId, String userId, String displayName) {
        this.holderId = holderId != null ? holderId : "";
        this.userId = userId != null ? userId : "";
        this.displayName = displayName != null ? displayName : "";
        this.currentBalance = new CurrentBalance(this.holderId, this.holderId, BigDecimal.ZERO);
    }

    public void rcdExpense(ExpenseRecord record) {
        if (record == null || !record.isValid()) {
            throw new IllegalArgumentException("Expense record must have a positive amount, category, and valid date.");
        }
        record.setHolderId(this.holderId);
        this.expenseRecords.add(record);
    }

    public void updSavings(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Current balance cannot be negative.");
        }
        if (this.currentBalance == null) {
            this.currentBalance = new CurrentBalance(this.holderId, this.holderId, amount);
        } else {
            this.currentBalance.updBalance(amount);
        }
    }

    public void crtFinancialPlan(FinancialPlan plan) {
        if (plan == null) {
            throw new IllegalArgumentException("Financial plan cannot be null.");
        }
        plan.setHolderId(this.holderId);
        this.financialPlans.add(plan);
    }

    /** Class Diagram method: +reqConsultation(topic, question, data: Set<SharedDataType>): Consultation */
    public Consultation reqConsultation(String topic, String question, Set<SharedDataType> data) {
        if (question == null || question.trim().isEmpty()) {
            throw new IllegalArgumentException("Consultation question is required.");
        }
        String cleanTopic = (topic == null || topic.trim().isEmpty()) ? "General Planning" : topic.trim();
        Set<SharedDataType> shared = data != null ? new HashSet<>(data) : new HashSet<>();
        Consultation c = new Consultation(
                UUID.randomUUID().toString(),
                this.holderId,
                this.displayName,
                cleanTopic,
                question.trim()
        );
        c.setSharedData(shared);
        return c;
    }

    public Consultation reqConsultation(String topic, String question) {
        return reqConsultation(topic, question, Collections.emptySet());
    }

    public ChatMessage sendMessage(Consultation consultation, String content) {
        if (consultation == null || consultation.getStatus() != ConsultationStatus.ACTIVE) {
            throw new IllegalStateException("Messages can only be sent in an active consultation.");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("Message content cannot be empty.");
        }
        List<String> participants = new ArrayList<>();
        participants.add(this.userId);
        if (consultation.getConsultantId() != null && !consultation.getConsultantId().isEmpty()) {
            participants.add(consultation.getConsultantId());
        }
        return new ChatMessage(
                UUID.randomUUID().toString(),
                consultation.getConsultationId(),
                this.userId,
                this.displayName,
                "CLIENT",
                content.trim(),
                participants
        );
    }

    public String getHolderId() { return holderId; }
    public void setHolderId(String holderId) { this.holderId = holderId != null ? holderId : ""; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId != null ? userId : ""; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName != null ? displayName : ""; }

    public CurrentBalance getCurrentBalance() { return currentBalance; }
    public void setCurrentBalance(CurrentBalance currentBalance) { this.currentBalance = currentBalance; }

    public SavingsBalance getSavingsBalance() { return currentBalance; }
    public void setSavingsBalance(SavingsBalance savingsBalance) {
        if (savingsBalance instanceof CurrentBalance) {
            this.currentBalance = (CurrentBalance) savingsBalance;
        } else if (savingsBalance != null) {
            this.currentBalance = new CurrentBalance(savingsBalance.getBalanceId(), savingsBalance.getHolderId(), savingsBalance.getAmount());
        }
    }

    public List<ExpenseRecord> getExpenseRecords() { return Collections.unmodifiableList(expenseRecords); }
    public List<FinancialPlan> getFinancialPlans() { return Collections.unmodifiableList(financialPlans); }
}
