package com.example.model;

import androidx.annotation.Keep;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.IgnoreExtraProperties;

/**
 * Matches Class Diagram entity StudentSubscriptionRequest and ERD table STUDENT_SUBSCRIPTION_REQUESTS.
 */
@Keep
@IgnoreExtraProperties
public class StudentSubscriptionRequest {
    private String requestId;
    private String holderId;
    private String applicantName;
    private String institutionName;
    private String matricId;
    private String studentIdNumber;
    private String studentEmail;
    private String reviewedBy;
    private RequestStatus status;
    private String documentKey;
    private String proofImageData;
    private String reviewReason;
    private Timestamp submittedAt;

    public StudentSubscriptionRequest() {
        this.requestId = "";
        this.holderId = "";
        this.applicantName = "";
        this.institutionName = "";
        this.matricId = "";
        this.studentIdNumber = "";
        this.studentEmail = "";
        this.reviewedBy = "";
        this.status = RequestStatus.PENDING;
        this.documentKey = "";
        this.proofImageData = "";
        this.reviewReason = "";
    }

    public void submit() {
        this.status = RequestStatus.PENDING;
    }

    public void approve() {
        this.status = RequestStatus.APPROVED;
    }

    public void reject() {
        this.status = RequestStatus.REJECTED;
    }

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId != null ? requestId : ""; }

    public String getHolderId() { return holderId; }
    public void setHolderId(String holderId) { this.holderId = holderId != null ? holderId : ""; }

    public String getApplicantName() { return applicantName; }
    public void setApplicantName(String applicantName) { this.applicantName = applicantName != null ? applicantName : ""; }

    public String getInstitutionName() { return institutionName; }
    public void setInstitutionName(String institutionName) { this.institutionName = institutionName != null ? institutionName : ""; }

    public String getMatricId() { return matricId != null && !matricId.isEmpty() ? matricId : studentIdNumber; }
    public void setMatricId(String matricId) {
        String v = matricId != null ? matricId : "";
        this.matricId = v;
        if (this.studentIdNumber == null || this.studentIdNumber.isEmpty()) this.studentIdNumber = v;
    }

    public String getStudentIdNumber() { return studentIdNumber != null && !studentIdNumber.isEmpty() ? studentIdNumber : matricId; }
    public void setStudentIdNumber(String studentIdNumber) { this.studentIdNumber = studentIdNumber != null ? studentIdNumber : ""; }

    public String getStudentEmail() { return studentEmail; }
    public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail != null ? studentEmail : ""; }

    public String getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy != null ? reviewedBy : ""; }

    public RequestStatus getStatus() { return status != null ? status : RequestStatus.PENDING; }
    public void setStatus(RequestStatus status) { this.status = status != null ? status : RequestStatus.PENDING; }

    public String getDocumentKey() { return documentKey; }
    public void setDocumentKey(String documentKey) { this.documentKey = documentKey != null ? documentKey : ""; }

    public String getProofImageData() { return proofImageData; }
    public void setProofImageData(String proofImageData) { this.proofImageData = proofImageData != null ? proofImageData : ""; }

    public String getReviewReason() { return reviewReason; }
    public void setReviewReason(String reviewReason) { this.reviewReason = reviewReason != null ? reviewReason : ""; }

    public Timestamp getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Timestamp submittedAt) { this.submittedAt = submittedAt; }
}
