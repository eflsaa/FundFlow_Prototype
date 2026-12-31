package com.example.model;

import androidx.annotation.Keep;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.IgnoreExtraProperties;
import java.math.BigDecimal;
import java.util.Date;

/**
 * Matches Class Diagram entity ExpenseForecast and ERD table EXPENSE_FORECASTS.
 */
@Keep
@IgnoreExtraProperties
public class ExpenseForecast {
    private String forecastId;
    private String holderId;
    private BigDecimal predictedAmount;
    private Date periodStart;
    private Date periodEnd;
    private String aiSummary;
    private String savingTips;
    private Timestamp generatedAt;

    public ExpenseForecast() {
        this("", "", BigDecimal.ZERO, new Date(), new Date());
    }

    public ExpenseForecast(String forecastId, String holderId, BigDecimal predictedAmount,
                           Date periodStart, Date periodEnd) {
        this.forecastId = forecastId != null ? forecastId : "";
        this.holderId = holderId != null ? holderId : "";
        this.predictedAmount = predictedAmount != null ? predictedAmount : BigDecimal.ZERO;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.aiSummary = "";
        this.savingTips = "";
    }

    public BigDecimal getEstAmount() {
        return predictedAmount != null ? predictedAmount : BigDecimal.ZERO;
    }

    public String getForecastId() { return forecastId; }
    public void setForecastId(String forecastId) { this.forecastId = forecastId != null ? forecastId : ""; }

    public String getHolderId() { return holderId; }
    public void setHolderId(String holderId) { this.holderId = holderId != null ? holderId : ""; }

    public BigDecimal getPredictedAmount() { return getEstAmount(); }
    public void setPredictedAmount(BigDecimal predictedAmount) {
        this.predictedAmount = predictedAmount != null ? predictedAmount : BigDecimal.ZERO;
    }

    public double getPredictedDouble() { return getEstAmount().doubleValue(); }

    public Date getPeriodStart() { return periodStart; }
    public void setPeriodStart(Date periodStart) { this.periodStart = periodStart; }

    public Date getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(Date periodEnd) { this.periodEnd = periodEnd; }

    public String getAiSummary() { return aiSummary; }
    public void setAiSummary(String aiSummary) { this.aiSummary = aiSummary != null ? aiSummary : ""; }

    public String getSavingTips() { return savingTips; }
    public void setSavingTips(String savingTips) { this.savingTips = savingTips != null ? savingTips : ""; }

    public Timestamp getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(Timestamp generatedAt) { this.generatedAt = generatedAt; }
}
