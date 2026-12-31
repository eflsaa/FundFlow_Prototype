package com.example.model;

import androidx.annotation.Keep;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.IgnoreExtraProperties;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Matches Class Diagram entity User and ERD tables USER + USER_ROLE.
 */
@Keep
@IgnoreExtraProperties
public class User {
    private String userId;
    private String username;
    private String fullName;
    private String name;          // displayName persisted as "name" / "display_name"
    private String email;
    private String phoneNumber;
    private String dateOfBirth;
    private String gender;
    private String profilePhotoKey;
    private String profilePhotoData;
    private Set<UserRole> roles;
    private String currency;
    private double monthlyIncomeTarget;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public User() {
        this.userId = "";
        this.username = "";
        this.fullName = "";
        this.name = "";
        this.email = "";
        this.phoneNumber = "";
        this.dateOfBirth = "";
        this.gender = "";
        this.profilePhotoKey = "";
        this.profilePhotoData = "";
        this.roles = new HashSet<>();
        this.currency = "MYR";
        this.monthlyIncomeTarget = 0.0;
    }

    public User(String userId, String name, String email, Set<UserRole> roles) {
        this.userId = userId != null ? userId : "";
        this.username = "";
        this.fullName = name != null ? name : "";
        this.name = name != null ? name : "";
        this.email = email != null ? email : "";
        this.phoneNumber = "";
        this.dateOfBirth = "";
        this.gender = "";
        this.profilePhotoKey = "";
        this.profilePhotoData = "";
        this.roles = roles != null ? new HashSet<>(roles) : new HashSet<>();
        this.currency = "MYR";
        this.monthlyIncomeTarget = 0.0;
    }

    /** Class Diagram method: +createProfile(): void */
    public void createProfile() {
        if (this.roles == null) this.roles = new HashSet<>();
        if (this.roles.isEmpty()) this.roles.add(UserRole.PERSONAL_ACCOUNT_HOLDER);
        if (this.name == null || this.name.trim().isEmpty()) {
            this.name = (this.fullName != null && !this.fullName.trim().isEmpty())
                    ? this.fullName.trim() : "FundFlow User";
        }
    }

    /** Class Diagram method: +updDisplayName(name: String): void */
    public void updDisplayName(String newName) {
        updProfile(newName);
    }

    public void updProfile(String newName) {
        if (newName == null || newName.trim().isEmpty()) {
            throw new IllegalArgumentException("Display name must not be empty.");
        }
        String trimmed = newName.trim();
        if (trimmed.length() > 80) {
            throw new IllegalArgumentException("Display name must be at most 80 characters.");
        }
        this.name = trimmed;
    }

    /** Class Diagram method: +updProfilePhoto(photo: File/Key): void */
    public void updProfilePhoto(String photoKey, String base64Photo) {
        this.profilePhotoKey = photoKey != null ? photoKey : "";
        this.profilePhotoData = base64Photo != null ? base64Photo : "";
    }

    public boolean hasRole(UserRole role) {
        return role != null && roles != null && roles.contains(role);
    }

    public void addRole(UserRole role) {
        if (role != null) {
            if (this.roles == null) this.roles = new HashSet<>();
            this.roles.add(role);
        }
    }

    public void delAccount() {
        this.username = "";
        this.fullName = "";
        this.name = "";
        this.email = "";
        this.phoneNumber = "";
        this.dateOfBirth = "";
        this.gender = "";
        this.profilePhotoKey = "";
        this.profilePhotoData = "";
        if (this.roles != null) {
            this.roles.clear();
        }
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId != null ? userId : ""; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username != null ? username : ""; }

    public String getFullName() { return fullName != null && !fullName.isEmpty() ? fullName : name; }
    public void setFullName(String fullName) { this.fullName = fullName != null ? fullName : ""; }

    public String getDisplayName() { return getName(); }
    public void setDisplayName(String displayName) { setName(displayName); }

    public String getName() { return name; }
    public void setName(String name) { this.name = name != null ? name : ""; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email != null ? email : ""; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber != null ? phoneNumber : ""; }

    public String getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(String dateOfBirth) { this.dateOfBirth = dateOfBirth != null ? dateOfBirth : ""; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender != null ? gender : ""; }

    public String getProfilePhotoKey() { return profilePhotoKey; }
    public void setProfilePhotoKey(String profilePhotoKey) { this.profilePhotoKey = profilePhotoKey != null ? profilePhotoKey : ""; }

    public String getProfilePhotoData() { return profilePhotoData; }
    public void setProfilePhotoData(String profilePhotoData) { this.profilePhotoData = profilePhotoData != null ? profilePhotoData : ""; }

    public Set<UserRole> getRoles() {
        return roles == null ? Collections.emptySet() : Collections.unmodifiableSet(roles);
    }

    public void setRoles(Set<UserRole> roles) {
        this.roles = roles != null ? new HashSet<>(roles) : new HashSet<>();
    }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency != null ? currency : "MYR"; }

    public double getMonthlyIncomeTarget() { return monthlyIncomeTarget; }
    public void setMonthlyIncomeTarget(double monthlyIncomeTarget) { this.monthlyIncomeTarget = monthlyIncomeTarget; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}
