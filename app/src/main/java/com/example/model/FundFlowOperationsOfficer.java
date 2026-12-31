package com.example.model;

/**
 * Matches Class Diagram entity FundFlowOperationsOfficer and ERD table OPERATIONS_OFFICERS.
 */
public class FundFlowOperationsOfficer {
    private String officerId;
    private String userId;

    public FundFlowOperationsOfficer() {
        this("", "");
    }

    public FundFlowOperationsOfficer(String officerId, String userId) {
        this.officerId = officerId != null ? officerId : "";
        this.userId = userId != null ? userId : "";
    }

    public void reviewStudReq(StudentSubscriptionRequest request) {
        if (request == null) throw new IllegalArgumentException("Request cannot be null.");
        request.setReviewedBy(this.officerId);
    }

    public void approveStudReq(StudentSubscriptionRequest request, String reason) {
        reviewStudReq(request);
        request.approve();
        request.setReviewReason(reason != null && !reason.trim().isEmpty()
                ? reason.trim() : "Enrolment proof verified.");
    }

    public void rejectStudReq(StudentSubscriptionRequest request, String reason) {
        reviewStudReq(request);
        request.reject();
        request.setReviewReason(reason != null && !reason.trim().isEmpty()
                ? reason.trim() : "Unable to verify enrolment proof.");
    }

    public void reviewApplication(ConsultantApplication application) {
        if (application == null) throw new IllegalArgumentException("Application cannot be null.");
        application.setReviewedBy(this.officerId);
    }

    public void approveApplication(ConsultantApplication application, String reason) {
        reviewApplication(application);
        application.approve();
        application.setReviewReason(reason != null && !reason.trim().isEmpty()
                ? reason.trim() : "Credentials verified and account activated.");
    }

    public void rejectApplication(ConsultantApplication application, String reason) {
        reviewApplication(application);
        application.reject();
        application.setReviewReason(reason != null && !reason.trim().isEmpty()
                ? reason.trim() : "Credentials could not be verified.");
    }

    /**
     * Class Diagram method: +removeConsultant(FinancialConsultant consultant): void
     */
    public void removeConsultant(FinancialConsultant consultant) {
        removeConsultant(consultant, "Removed by Operations Officer.");
    }

    public void removeConsultant(FinancialConsultant consultant, String reason) {
        if (consultant == null) throw new IllegalArgumentException("Consultant cannot be null.");
        consultant.setApprovalStatus(RequestStatus.REMOVED);
        consultant.setRemovedAt(com.google.firebase.Timestamp.now());
        consultant.setRemovedReason(reason != null && !reason.trim().isEmpty()
                ? reason.trim() : "Removed by Operations Officer.");
    }

    public String getOfficerId() { return officerId; }
    public void setOfficerId(String officerId) { this.officerId = officerId != null ? officerId : ""; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId != null ? userId : ""; }
}
