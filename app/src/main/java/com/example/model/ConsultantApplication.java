package com.example.model;

import androidx.annotation.Keep;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.IgnoreExtraProperties;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Matches Class Diagram entity ConsultantApplication and ERD tables
 * CONSULTANT_APPLICATION + APPLICATION_QUALIFICATION.
 */
@Keep
@IgnoreExtraProperties
public class ConsultantApplication {
    private String applicationId;
    private String userId;
    private String reviewedBy;
    private String fullName;
    private String identityNo;
    private String email;
    private String phoneNumber;
    private String photoKey;
    private String photoData;
    private String idDocumentKey;
    private String idDocumentData;
    private RegulatoryCategory regulatoryCategory;
    private String licenseNo;
    private long licenseExpiryMillis;
    private String firmName;
    private String licenseCertKey;
    private String licenseCertData;
    private int yearsExperience;
    private String bio;
    private String specialization;
    private Set<Qualification> qualifications;
    private String qualificationDocKey;
    private String qualificationDocData;
    private boolean fitProperDeclared;
    private boolean termsAccepted;
    private boolean accuracyConfirmed;
    private List<ApplicationDocument> documents;
    private RequestStatus status;
    private String reviewReason;
    private Timestamp submittedAt;

    public ConsultantApplication() {
        this.applicationId = "";
        this.userId = "";
        this.reviewedBy = "";
        this.fullName = "";
        this.identityNo = "";
        this.email = "";
        this.phoneNumber = "";
        this.photoKey = "";
        this.photoData = "";
        this.idDocumentKey = "";
        this.idDocumentData = "";
        this.regulatoryCategory = RegulatoryCategory.SC_CMSRL;
        this.licenseNo = "";
        this.licenseExpiryMillis = 0L;
        this.firmName = "";
        this.licenseCertKey = "";
        this.licenseCertData = "";
        this.yearsExperience = 0;
        this.bio = "";
        this.specialization = "Personal Budgeting";
        this.qualifications = new HashSet<>();
        this.qualificationDocKey = "";
        this.qualificationDocData = "";
        this.fitProperDeclared = false;
        this.termsAccepted = false;
        this.accuracyConfirmed = false;
        this.documents = new ArrayList<>();
        this.status = RequestStatus.PENDING;
        this.reviewReason = "";
    }

    /** Class Diagram method: +submit(): void */
    public void submit() {
        this.status = RequestStatus.PENDING;
    }

    /** Class Diagram method: +isLicenseActive(): Boolean */
    public boolean isLicenseActive() {
        return licenseNo != null
                && !licenseNo.trim().isEmpty()
                && licenseExpiryMillis > System.currentTimeMillis();
    }

    /** Class Diagram method: +approve(): void */
    public void approve() {
        this.status = RequestStatus.APPROVED;
    }

    /** Class Diagram method: +reject(): void */
    public void reject() {
        this.status = RequestStatus.REJECTED;
    }

    public String getApplicationId() { return applicationId; }
    public void setApplicationId(String applicationId) { this.applicationId = applicationId != null ? applicationId : ""; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId != null ? userId : ""; }

    public String getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy != null ? reviewedBy : ""; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName != null ? fullName : ""; }

    public String getIdentityNo() { return identityNo; }
    public void setIdentityNo(String identityNo) { this.identityNo = identityNo != null ? identityNo : ""; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email != null ? email : ""; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber != null ? phoneNumber : ""; }

    public String getPhotoKey() { return photoKey; }
    public void setPhotoKey(String photoKey) { this.photoKey = photoKey != null ? photoKey : ""; }

    public String getPhotoData() { return photoData; }
    public void setPhotoData(String photoData) { this.photoData = photoData != null ? photoData : ""; }

    public String getIdDocumentKey() { return idDocumentKey; }
    public void setIdDocumentKey(String idDocumentKey) { this.idDocumentKey = idDocumentKey != null ? idDocumentKey : ""; }

    public String getIdDocumentData() { return idDocumentData; }
    public void setIdDocumentData(String idDocumentData) { this.idDocumentData = idDocumentData != null ? idDocumentData : ""; }

    public RegulatoryCategory getRegulatoryCategory() {
        return regulatoryCategory != null ? regulatoryCategory : RegulatoryCategory.SC_CMSRL;
    }
    public void setRegulatoryCategory(RegulatoryCategory regulatoryCategory) {
        this.regulatoryCategory = regulatoryCategory != null ? regulatoryCategory : RegulatoryCategory.SC_CMSRL;
    }

    public String getLicenseType() { return getRegulatoryCategory().getDisplayName(); }
    public void setLicenseType(String licenseType) {
        this.regulatoryCategory = RegulatoryCategory.fromRaw(licenseType);
    }

    public String getLicenseNo() { return licenseNo; }
    public void setLicenseNo(String licenseNo) { this.licenseNo = licenseNo != null ? licenseNo : ""; }

    public String getLicenseNumber() { return licenseNo; }
    public void setLicenseNumber(String licenseNumber) { setLicenseNo(licenseNumber); }

    public String getCredentialNumber() { return licenseNo; }
    public void setCredentialNumber(String credentialNumber) { setLicenseNo(credentialNumber); }

    public long getLicenseExpiryMillis() { return licenseExpiryMillis; }
    public void setLicenseExpiryMillis(long licenseExpiryMillis) { this.licenseExpiryMillis = Math.max(0L, licenseExpiryMillis); }

    public String getFirmName() { return firmName; }
    public void setFirmName(String firmName) { this.firmName = firmName != null ? firmName : ""; }

    public String getPrincipalFirm() { return firmName; }
    public void setPrincipalFirm(String principalFirm) { setFirmName(principalFirm); }

    public String getLicenseCertKey() { return licenseCertKey; }
    public void setLicenseCertKey(String licenseCertKey) { this.licenseCertKey = licenseCertKey != null ? licenseCertKey : ""; }

    public String getLicenseCertData() { return licenseCertData; }
    public void setLicenseCertData(String licenseCertData) { this.licenseCertData = licenseCertData != null ? licenseCertData : ""; }

    public int getYearsExperience() { return yearsExperience; }
    public void setYearsExperience(int yearsExperience) { this.yearsExperience = Math.max(0, yearsExperience); }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio != null ? bio : ""; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization != null ? specialization : ""; }

    public Set<Qualification> getQualifications() {
        return qualifications == null ? Collections.emptySet() : Collections.unmodifiableSet(qualifications);
    }
    public void setQualifications(Set<Qualification> qualifications) {
        this.qualifications = qualifications != null ? new HashSet<>(qualifications) : new HashSet<>();
    }

    public String getQualification() {
        if (qualifications == null || qualifications.isEmpty()) return "CFP";
        StringBuilder sb = new StringBuilder();
        for (Qualification q : qualifications) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(q.name());
        }
        return sb.toString();
    }

    public String getQualificationDocKey() { return qualificationDocKey; }
    public void setQualificationDocKey(String qualificationDocKey) { this.qualificationDocKey = qualificationDocKey != null ? qualificationDocKey : ""; }

    public String getQualificationDocData() { return qualificationDocData; }
    public void setQualificationDocData(String qualificationDocData) { this.qualificationDocData = qualificationDocData != null ? qualificationDocData : ""; }

    public boolean isFitProperDeclared() { return fitProperDeclared; }
    public void setFitProperDeclared(boolean fitProperDeclared) { this.fitProperDeclared = fitProperDeclared; }

    public boolean isTermsAccepted() { return termsAccepted; }
    public void setTermsAccepted(boolean termsAccepted) { this.termsAccepted = termsAccepted; }

    public boolean isAccuracyConfirmed() { return accuracyConfirmed; }
    public void setAccuracyConfirmed(boolean accuracyConfirmed) { this.accuracyConfirmed = accuracyConfirmed; }

    public boolean allDeclarationsAccepted() {
        return fitProperDeclared && termsAccepted && accuracyConfirmed;
    }

    public String getDocumentKey() { return licenseCertKey; }
    public void setDocumentKey(String documentKey) { setLicenseCertKey(documentKey); }

    public String getVerificationImageData() { return licenseCertData; }
    public void setVerificationImageData(String verificationImageData) { setLicenseCertData(verificationImageData); }

    public List<ApplicationDocument> getDocuments() { return documents != null ? documents : new ArrayList<>(); }
    public void setDocuments(List<ApplicationDocument> documents) { this.documents = documents != null ? documents : new ArrayList<>(); }

    public RequestStatus getStatus() { return status != null ? status : RequestStatus.PENDING; }
    public void setStatus(RequestStatus status) { this.status = status != null ? status : RequestStatus.PENDING; }

    public String getReviewReason() { return reviewReason; }
    public void setReviewReason(String reviewReason) { this.reviewReason = reviewReason != null ? reviewReason : ""; }

    public Timestamp getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Timestamp submittedAt) { this.submittedAt = submittedAt; }
}
