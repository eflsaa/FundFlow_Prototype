package com.example.model;

import androidx.annotation.Keep;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.IgnoreExtraProperties;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Matches Class Diagram entity Consultation and ERD tables CONSULTATION + CONSULTATION_SHARED_DATA.
 */
@Keep
@IgnoreExtraProperties
public class Consultation {
    private String consultationId;
    private String holderId;
    private String holderName;
    private String consultantId;
    private String consultantName;
    private String topic;
    private String question;
    private Set<SharedDataType> sharedData;
    private String sharedDataSummary;
    private Timestamp consentAt;
    private ConsultationStatus status;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public Consultation() {
        this("", "", "", "", "");
    }

    public Consultation(String consultationId, String holderId, String holderName, String topic, String question) {
        this.consultationId = consultationId != null ? consultationId : "";
        this.holderId = holderId != null ? holderId : "";
        this.holderName = holderName != null ? holderName : "";
        this.consultantId = "";
        this.consultantName = "";
        this.topic = topic != null ? topic : "";
        this.question = question != null ? question : "";
        this.sharedData = new HashSet<>();
        this.sharedDataSummary = "";
        this.status = ConsultationStatus.OPEN;
    }

    public void asgnConsultant(FinancialConsultant consultant) {
        if (consultant == null || !consultant.canAccept()) {
            throw new IllegalStateException("Consultant must be approved before assignment.");
        }
        this.consultantId = consultant.getConsultantId();
        this.consultantName = consultant.getFullName();
        this.status = ConsultationStatus.ACTIVE;
    }

    public void close() {
        this.status = ConsultationStatus.CLOSED;
    }

    public boolean isOpen() {
        return this.status == ConsultationStatus.OPEN;
    }

    public Set<SharedDataType> getSharedData() {
        return sharedData == null ? Collections.emptySet() : Collections.unmodifiableSet(sharedData);
    }

    public void setSharedData(Set<SharedDataType> sharedData) {
        this.sharedData = sharedData != null ? new HashSet<>(sharedData) : new HashSet<>();
    }

    public String getSharedDataSummary() { return sharedDataSummary != null ? sharedDataSummary : ""; }
    public void setSharedDataSummary(String sharedDataSummary) {
        this.sharedDataSummary = sharedDataSummary != null ? sharedDataSummary : "";
    }

    public Timestamp getConsentAt() { return consentAt; }
    public void setConsentAt(Timestamp consentAt) { this.consentAt = consentAt; }

    public String getConsultationId() { return consultationId; }
    public void setConsultationId(String consultationId) { this.consultationId = consultationId != null ? consultationId : ""; }

    public String getHolderId() { return holderId; }
    public void setHolderId(String holderId) { this.holderId = holderId != null ? holderId : ""; }

    public String getHolderName() { return holderName; }
    public void setHolderName(String holderName) { this.holderName = holderName != null ? holderName : ""; }

    public String getConsultantId() { return consultantId; }
    public void setConsultantId(String consultantId) { this.consultantId = consultantId != null ? consultantId : ""; }

    public String getConsultantName() { return consultantName; }
    public void setConsultantName(String consultantName) { this.consultantName = consultantName != null ? consultantName : ""; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic != null ? topic : ""; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question != null ? question : ""; }

    public ConsultationStatus getStatus() { return status != null ? status : ConsultationStatus.OPEN; }
    public void setStatus(ConsultationStatus status) { this.status = status != null ? status : ConsultationStatus.OPEN; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}
