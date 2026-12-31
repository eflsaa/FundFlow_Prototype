package com.example.model;

import com.google.firebase.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Matches Class Diagram entity FinancialConsultant and ERD table FINANCIAL_CONSULTANTS.
 * Updated for UC-05 resignation and 2-month inactivity paths.
 */
public class FinancialConsultant {
    public static final long INACTIVITY_THRESHOLD_MILLIS = 60L * 24L * 60L * 60L * 1000L; // 2 months (60 days)

    private String consultantId;
    private String userId;
    private String applicationId;
    private String fullName;
    private String specialization;
    private String bio;
    private int yearsExperience;
    private RequestStatus approvalStatus;
    private Timestamp lastActiveAt;
    private boolean resignationRequested;
    private String resignationReason;
    private Timestamp resignationRequestedAt;
    private Timestamp inactivityNoticeSentAt;
    private Timestamp removedAt;
    private String removedReason;

    public FinancialConsultant() {
        this("", "", "", RequestStatus.PENDING);
    }

    public FinancialConsultant(String consultantId, String userId, String fullName, RequestStatus approvalStatus) {
        this.consultantId = consultantId != null ? consultantId : "";
        this.userId = userId != null ? userId : "";
        this.applicationId = "";
        this.fullName = fullName != null ? fullName : "";
        this.specialization = "";
        this.bio = "";
        this.yearsExperience = 0;
        this.approvalStatus = approvalStatus != null ? approvalStatus : RequestStatus.PENDING;
        this.lastActiveAt = Timestamp.now();
        this.resignationRequested = false;
        this.resignationReason = "";
        this.removedReason = "";
    }

    public boolean canAccept() {
        return this.approvalStatus == RequestStatus.APPROVED && !this.resignationRequested;
    }

    /**
     * Class Diagram method: +requestResignation(): void
     */
    public void requestResignation() {
        requestResignation("Consultant requested account resignation.");
    }

    public void requestResignation(String reason) {
        if (this.approvalStatus == RequestStatus.REMOVED) {
            throw new IllegalStateException("Consultant account is already removed.");
        }
        this.resignationRequested = true;
        this.resignationReason = reason != null ? reason.trim() : "";
        this.resignationRequestedAt = Timestamp.now();
    }

    /**
     * Class Diagram method: +confirmActive(): void
     */
    public void confirmActive() {
        this.lastActiveAt = Timestamp.now();
        this.inactivityNoticeSentAt = null;
    }

    public boolean isInactiveOverTwoMonths() {
        if (this.approvalStatus != RequestStatus.APPROVED || this.lastActiveAt == null) {
            return false;
        }
        long elapsed = System.currentTimeMillis() - this.lastActiveAt.toDate().getTime();
        return elapsed >= INACTIVITY_THRESHOLD_MILLIS;
    }

    public void acceptConsult(Consultation consultation) {
        if (!canAccept()) {
            throw new IllegalStateException("Only active approved consultants can accept consultations.");
        }
        if (consultation == null || !consultation.isOpen()) {
            throw new IllegalStateException("Consultation is not open for assignment.");
        }
        consultation.asgnConsultant(this);
        this.lastActiveAt = Timestamp.now();
    }

    public ChatMessage sendMessage(Consultation consultation, String content) {
        if (consultation == null || consultation.getStatus() != ConsultationStatus.ACTIVE) {
            throw new IllegalStateException("Messages can only be sent in an active consultation.");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("Message content cannot be empty.");
        }
        List<String> participants = new ArrayList<>();
        if (consultation.getHolderId() != null && !consultation.getHolderId().isEmpty()) {
            participants.add(consultation.getHolderId());
        }
        participants.add(this.userId);
        this.lastActiveAt = Timestamp.now();
        return new ChatMessage(
                UUID.randomUUID().toString(),
                consultation.getConsultationId(),
                this.userId,
                this.fullName,
                "CONSULTANT",
                content.trim(),
                participants
        );
    }

    public String getConsultantId() { return consultantId; }
    public void setConsultantId(String consultantId) { this.consultantId = consultantId != null ? consultantId : ""; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId != null ? userId : ""; }

    public String getApplicationId() { return applicationId; }
    public void setApplicationId(String applicationId) { this.applicationId = applicationId != null ? applicationId : ""; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName != null ? fullName : ""; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization != null ? specialization : ""; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio != null ? bio : ""; }

    public int getYearsExperience() { return yearsExperience; }
    public void setYearsExperience(int yearsExperience) { this.yearsExperience = Math.max(0, yearsExperience); }

    public RequestStatus getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(RequestStatus approvalStatus) {
        this.approvalStatus = approvalStatus != null ? approvalStatus : RequestStatus.PENDING;
    }

    public Timestamp getLastActiveAt() { return lastActiveAt; }
    public void setLastActiveAt(Timestamp lastActiveAt) { this.lastActiveAt = lastActiveAt; }

    public boolean isResignationRequested() { return resignationRequested; }
    public void setResignationRequested(boolean resignationRequested) { this.resignationRequested = resignationRequested; }

    public String getResignationReason() { return resignationReason; }
    public void setResignationReason(String resignationReason) { this.resignationReason = resignationReason != null ? resignationReason : ""; }

    public Timestamp getResignationRequestedAt() { return resignationRequestedAt; }
    public void setResignationRequestedAt(Timestamp resignationRequestedAt) { this.resignationRequestedAt = resignationRequestedAt; }

    public Timestamp getInactivityNoticeSentAt() { return inactivityNoticeSentAt; }
    public void setInactivityNoticeSentAt(Timestamp inactivityNoticeSentAt) { this.inactivityNoticeSentAt = inactivityNoticeSentAt; }

    public Timestamp getRemovedAt() { return removedAt; }
    public void setRemovedAt(Timestamp removedAt) { this.removedAt = removedAt; }

    public String getRemovedReason() { return removedReason; }
    public void setRemovedReason(String removedReason) { this.removedReason = removedReason != null ? removedReason : ""; }
}
