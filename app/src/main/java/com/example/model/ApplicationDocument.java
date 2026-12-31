package com.example.model;

import androidx.annotation.Keep;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.IgnoreExtraProperties;

/**
 * Matches ERD child table APPLICATION_DOCUMENTS under CONSULTANT_APPLICATIONS.
 * Supports uploading separate verification documents per consultant application.
 */
@Keep
@IgnoreExtraProperties
public class ApplicationDocument {
    private String documentId;
    private String applicationId;
    private String docType;
    private String fileKey;
    private String fileData;
    private Timestamp uploadedAt;

    public ApplicationDocument() {
        this("", "", "LICENSE_CERT", "", "");
    }

    public ApplicationDocument(String documentId, String applicationId, String docType,
                               String fileKey, String fileData) {
        this.documentId = documentId != null ? documentId : "";
        this.applicationId = applicationId != null ? applicationId : "";
        this.docType = docType != null ? docType : "LICENSE_CERT";
        this.fileKey = fileKey != null ? fileKey : "";
        this.fileData = fileData != null ? fileData : "";
    }

    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId != null ? documentId : ""; }

    public String getApplicationId() { return applicationId; }
    public void setApplicationId(String applicationId) { this.applicationId = applicationId != null ? applicationId : ""; }

    public String getDocType() { return docType; }
    public void setDocType(String docType) { this.docType = docType != null ? docType : "LICENSE_CERT"; }

    public String getFileKey() { return fileKey; }
    public void setFileKey(String fileKey) { this.fileKey = fileKey != null ? fileKey : ""; }

    public String getFileData() { return fileData; }
    public void setFileData(String fileData) { this.fileData = fileData != null ? fileData : ""; }

    public Timestamp getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(Timestamp uploadedAt) { this.uploadedAt = uploadedAt; }
}
