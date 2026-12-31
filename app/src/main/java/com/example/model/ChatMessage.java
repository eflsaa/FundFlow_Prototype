package com.example.model;

import androidx.annotation.Keep;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.IgnoreExtraProperties;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Matches Class Diagram entity ChatMessage and ERD table CHAT_MESSAGES.
 */
@Keep
@IgnoreExtraProperties
public class ChatMessage {
    private String messageId;
    private String consultationId;
    private String senderId;
    private String senderName;
    private String senderRole;
    private String content;
    private List<String> participantUids;
    private Timestamp timestamp;

    public ChatMessage() {
        this("", "", "", "", "CLIENT", "", Collections.emptyList());
    }

    public ChatMessage(String messageId, String consultationId, String senderId, String senderName,
                       String senderRole, String content, List<String> participantUids) {
        this.messageId = messageId != null ? messageId : "";
        this.consultationId = consultationId != null ? consultationId : "";
        this.senderId = senderId != null ? senderId : "";
        this.senderName = senderName != null ? senderName : "";
        this.senderRole = senderRole != null ? senderRole : "CLIENT";
        this.content = content != null ? content : "";
        this.participantUids = participantUids != null ? new ArrayList<>(participantUids) : new ArrayList<>();
    }

    public String getContent() {
        return content != null ? content : "";
    }

    public void setContent(String content) { this.content = content != null ? content : ""; }

    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId != null ? messageId : ""; }

    public String getConsultationId() { return consultationId; }
    public void setConsultationId(String consultationId) { this.consultationId = consultationId != null ? consultationId : ""; }

    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId != null ? senderId : ""; }

    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName != null ? senderName : ""; }

    public String getSenderRole() { return senderRole; }
    public void setSenderRole(String senderRole) { this.senderRole = senderRole != null ? senderRole : "CLIENT"; }

    public List<String> getParticipantUids() {
        return participantUids == null ? Collections.emptyList() : participantUids;
    }

    public void setParticipantUids(List<String> participantUids) {
        this.participantUids = participantUids != null ? new ArrayList<>(participantUids) : new ArrayList<>();
    }

    public Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }
}
