package com.example.model;

import java.util.Date;

/**
 * Matches Class Diagram <<Abstract>> FinancialPlan and ERD table FINANCIAL_PLANS.
 */
public abstract class FinancialPlan {
    private String planId;
    private String holderId;
    private String forecastId;
    private String planType;
    private String title;
    private Date startDate;
    private Date endDate;

    protected FinancialPlan() {
        this("", "", "", "BUDGET", "", new Date(), new Date());
    }

    protected FinancialPlan(String planId, String holderId, String forecastId,
                            String planType, String title, Date startDate, Date endDate) {
        this.planId = planId != null ? planId : "";
        this.holderId = holderId != null ? holderId : "";
        this.forecastId = forecastId != null ? forecastId : "";
        this.planType = planType != null ? planType : "BUDGET";
        this.title = title != null ? title : "";
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public void updPeriod(Date start, Date end) {
        if (start == null || end == null || end.before(start)) {
            throw new IllegalArgumentException("End date must be on or after start date.");
        }
        this.startDate = start;
        this.endDate = end;
    }

    public String getTitle() {
        return title != null ? title : "";
    }

    public void setTitle(String title) { this.title = title != null ? title : ""; }

    public String getPlanId() { return planId; }
    public void setPlanId(String planId) { this.planId = planId != null ? planId : ""; }

    public String getHolderId() { return holderId; }
    public void setHolderId(String holderId) { this.holderId = holderId != null ? holderId : ""; }

    public String getForecastId() { return forecastId; }
    public void setForecastId(String forecastId) { this.forecastId = forecastId != null ? forecastId : ""; }

    public String getPlanType() { return planType; }
    public void setPlanType(String planType) { this.planType = planType != null ? planType : "BUDGET"; }

    public Date getStartDate() { return startDate; }
    public void setStartDate(Date startDate) { this.startDate = startDate; }

    public Date getEndDate() { return endDate; }
    public void setEndDate(Date endDate) { this.endDate = endDate; }
}
