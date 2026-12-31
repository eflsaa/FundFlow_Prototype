package com.example.model;

import androidx.annotation.Keep;
import com.google.firebase.firestore.IgnoreExtraProperties;
import java.util.Date;

/**
 * Matches Class Diagram entity Subscription and ERD table SUBSCRIPTIONS.
 */
@Keep
@IgnoreExtraProperties
public class Subscription {
    private String subscriptionId;
    private String holderId;
    private SubscriptionTier planType;
    private SubscriptionStatus status;
    private Date startDate;
    private Date endDate;

    public Subscription() {
        this("", "", SubscriptionTier.FREE, SubscriptionStatus.ACTIVE, new Date(), null);
    }

    public Subscription(String subscriptionId, String holderId, SubscriptionTier planType,
                        SubscriptionStatus status, Date startDate, Date endDate) {
        this.subscriptionId = subscriptionId != null ? subscriptionId : "";
        this.holderId = holderId != null ? holderId : "";
        this.planType = planType != null ? planType : SubscriptionTier.FREE;
        this.status = status != null ? status : SubscriptionStatus.ACTIVE;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public void activate() {
        this.status = SubscriptionStatus.ACTIVE;
        if (this.startDate == null) {
            this.startDate = new Date();
        }
    }

    public void cancel() {
        this.status = SubscriptionStatus.CANCELLED;
        this.endDate = new Date();
    }

    public boolean isActive() {
        return this.status == SubscriptionStatus.ACTIVE &&
                (this.endDate == null || !this.endDate.before(new Date()));
    }

    public String getSubscriptionId() { return subscriptionId; }
    public void setSubscriptionId(String subscriptionId) { this.subscriptionId = subscriptionId != null ? subscriptionId : ""; }

    public String getHolderId() { return holderId; }
    public void setHolderId(String holderId) { this.holderId = holderId != null ? holderId : ""; }

    public SubscriptionTier getPlanType() { return planType; }
    public void setPlanType(SubscriptionTier planType) { this.planType = planType != null ? planType : SubscriptionTier.FREE; }

    public SubscriptionStatus getStatus() { return status; }
    public void setStatus(SubscriptionStatus status) { this.status = status != null ? status : SubscriptionStatus.ACTIVE; }

    public Date getStartDate() { return startDate; }
    public void setStartDate(Date startDate) { this.startDate = startDate; }

    public Date getEndDate() { return endDate; }
    public void setEndDate(Date endDate) { this.endDate = endDate; }
}
