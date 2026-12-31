package com.example.model;

import androidx.annotation.Keep;
import com.google.firebase.firestore.IgnoreExtraProperties;
import java.math.BigDecimal;
import java.util.Date;

/**
 * Matches Class Diagram entity Payment and ERD table PAYMENTS.
 */
@Keep
@IgnoreExtraProperties
public class Payment {
    private String paymentId;
    private String subscriptionId;
    private String holderId;
    private String paymentReference;
    private BigDecimal amount;
    private PaymentStatus status;
    private Date paymentDate;

    public Payment() {
        this("", "", "", "", BigDecimal.ZERO, PaymentStatus.PENDING, new Date());
    }

    public Payment(String paymentId, String subscriptionId, String holderId, String paymentReference,
                   BigDecimal amount, PaymentStatus status, Date paymentDate) {
        this.paymentId = paymentId != null ? paymentId : "";
        this.subscriptionId = subscriptionId != null ? subscriptionId : "";
        this.holderId = holderId != null ? holderId : "";
        this.paymentReference = paymentReference != null ? paymentReference : "";
        this.amount = amount != null ? amount : BigDecimal.ZERO;
        this.status = status != null ? status : PaymentStatus.PENDING;
        this.paymentDate = paymentDate != null ? paymentDate : new Date();
    }

    public void rcdResult(PaymentStatus result) {
        this.status = result != null ? result : PaymentStatus.FAILED;
        this.paymentDate = new Date();
    }

    public boolean isSuccessful() {
        return this.status == PaymentStatus.SUCCESS;
    }

    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String paymentId) { this.paymentId = paymentId != null ? paymentId : ""; }

    public String getSubscriptionId() { return subscriptionId; }
    public void setSubscriptionId(String subscriptionId) { this.subscriptionId = subscriptionId != null ? subscriptionId : ""; }

    public String getHolderId() { return holderId; }
    public void setHolderId(String holderId) { this.holderId = holderId != null ? holderId : ""; }

    public String getPaymentReference() { return paymentReference; }
    public void setPaymentReference(String paymentReference) { this.paymentReference = paymentReference != null ? paymentReference : ""; }

    public BigDecimal getAmount() { return amount != null ? amount : BigDecimal.ZERO; }
    public void setAmount(BigDecimal amount) { this.amount = amount != null ? amount : BigDecimal.ZERO; }

    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status != null ? status : PaymentStatus.PENDING; }

    public Date getPaymentDate() { return paymentDate; }
    public void setPaymentDate(Date paymentDate) { this.paymentDate = paymentDate; }
}
