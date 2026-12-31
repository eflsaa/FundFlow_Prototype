package com.example.repository;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.example.R;
import com.example.model.ApplicationDocument;
import com.example.model.Budget;
import com.example.model.ChatMessage;
import com.example.model.ConsultantApplication;
import com.example.model.Consultation;
import com.example.model.ConsultationStatus;
import com.example.model.CurrentBalance;
import com.example.model.ExpenseForecast;
import com.example.model.ExpenseRecord;
import com.example.model.FinancialConsultant;
import com.example.model.GoalPriority;
import com.example.model.Payment;
import com.example.model.PaymentStatus;
import com.example.model.Qualification;
import com.example.model.RegulatoryCategory;
import com.example.model.RequestStatus;
import com.example.model.SavingsBalance;
import com.example.model.SavingsGoal;
import com.example.model.SharedDataType;
import com.example.model.StudentSubscriptionRequest;
import com.example.model.Subscription;
import com.example.model.SubscriptionStatus;
import com.example.model.SubscriptionTier;
import com.example.model.User;
import com.example.model.UserRole;
import com.example.service.FundFlowFormatters;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Pure Java Firestore data layer aligned 1:1 with the latest FundFlow ERD (17 collections).
 * ALWAYS connects to the named database defined by R.string.firestore_database_id.
 */
public class FundFlowDatabase {

    public interface DataCallback<T> {
        void onData(@NonNull T data);
        void onError(@NonNull Exception error);
    }

    private final FirebaseFirestore db;
    private final FirebaseAuth auth;

    public FundFlowDatabase(@NonNull Context context) {
        String dbId = context.getApplicationContext().getString(R.string.firestore_database_id);
        this.db = FirebaseFirestore.getInstance(dbId);
        this.auth = FirebaseAuth.getInstance();
    }

    public FundFlowDatabase(@NonNull FirebaseFirestore db) {
        this.db = db;
        this.auth = FirebaseAuth.getInstance();
    }

    @NonNull
    public String requireUserId() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || user.getUid().trim().isEmpty()) {
            throw new IllegalStateException("Please sign in with Google to continue.");
        }
        return user.getUid();
    }

    @Nullable
    public String getCurrentUserId() {
        FirebaseUser user = auth.getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    public boolean isBootstrapOfficer() {
        FirebaseUser user = auth.getCurrentUser();
        return user != null
                && user.isEmailVerified()
                && FundFlowFormatters.isOfficerEmail(user.getEmail());
    }

    public Task<Boolean> checkIsOfficer() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return Tasks.forResult(false);
        if (isBootstrapOfficer()) return Tasks.forResult(true);
        return db.collection("operations_officers").document(user.getUid()).get()
                .continueWith(task -> task.isSuccessful() && task.getResult() != null && task.getResult().exists());
    }

    // --- 1. USERS, USER_ROLES, PERSONAL_ACCOUNT_HOLDERS (UC-001) ---
    public Task<Void> ensureUserInitialized() {
        FirebaseUser firebaseUser = auth.getCurrentUser();
        if (firebaseUser == null) {
            return Tasks.forException(new IllegalStateException("Not signed in."));
        }
        String uid = firebaseUser.getUid();
        DocumentReference userRef = db.collection("users").document(uid);
        return userRef.get().continueWithTask(task -> {
            if (!task.isSuccessful()) {
                throw task.getException() != null ? task.getException() : new IllegalStateException("User lookup failed.");
            }
            DocumentSnapshot snap = task.getResult();
            if (snap != null && snap.exists()) {
                return Tasks.forResult(null);
            }
            String displayName = firebaseUser.getDisplayName();
            if (displayName == null || displayName.trim().isEmpty()) {
                String email = firebaseUser.getEmail();
                displayName = (email != null && email.contains("@")) ? email.substring(0, email.indexOf('@')) : "FundFlow Member";
            }
            displayName = truncate(displayName.trim(), 80);

            WriteBatch batch = db.batch();
            Map<String, Object> userData = new HashMap<>();
            userData.put("user_id", uid);
            userData.put("name", displayName);
            userData.put("display_name", displayName);
            userData.put("full_name", displayName);
            if (firebaseUser.getEmail() != null && !firebaseUser.getEmail().isEmpty()) {
                userData.put("email", truncate(firebaseUser.getEmail(), 160));
            }
            userData.put("currency", "MYR");
            userData.put("monthly_income_target", 0.0);
            userData.put("created_at", FieldValue.serverTimestamp());
            userData.put("updated_at", FieldValue.serverTimestamp());
            batch.set(userRef, userData);

            Map<String, Object> roleData = new HashMap<>();
            roleData.put("user_id", uid);
            roleData.put("role", UserRole.PERSONAL_ACCOUNT_HOLDER.name());
            roleData.put("granted_at", FieldValue.serverTimestamp());
            batch.set(db.collection("user_roles").document(uid + "_PERSONAL_ACCOUNT_HOLDER"), roleData);

            Map<String, Object> holderData = new HashMap<>();
            holderData.put("holder_id", uid);
            holderData.put("user_id", uid);
            holderData.put("created_at", FieldValue.serverTimestamp());
            batch.set(db.collection("personal_account_holders").document(uid), holderData);

            Map<String, Object> balanceData = new HashMap<>();
            balanceData.put("balance_id", uid);
            balanceData.put("holder_id", uid);
            balanceData.put("amount", 0.0);
            balanceData.put("updated_at", FieldValue.serverTimestamp());
            batch.set(userRef.collection("current_balances").document(uid), balanceData);

            Map<String, Object> subData = new HashMap<>();
            subData.put("subscription_id", uid + "_active");
            subData.put("holder_id", uid);
            subData.put("plan_type", SubscriptionTier.FREE.name());
            subData.put("status", SubscriptionStatus.ACTIVE.name());
            subData.put("start_date_millis", System.currentTimeMillis());
            subData.put("updated_at", FieldValue.serverTimestamp());
            batch.set(userRef.collection("subscriptions").document(uid + "_active"), subData);

            return batch.commit();
        });
    }

    public ListenerRegistration observeUser(@NonNull DataCallback<User> callback) {
        String uid = requireUserId();
        return db.collection("users").document(uid).addSnapshotListener((snap, error) -> {
            if (error != null) {
                callback.onError(error);
                return;
            }
            if (snap == null || !snap.exists()) return;
            User user = mapUser(snap);
            if (isBootstrapOfficer()) {
                user.addRole(UserRole.OPERATIONS_OFFICER);
            }
            callback.onData(user);
        });
    }

    public Task<Void> updProfile(@NonNull String newName, @NonNull String currency, double monthlyIncomeTarget) {
        return updProfile(newName, null, null, null, null, currency, monthlyIncomeTarget);
    }

    public Task<Void> updProfile(@NonNull String newName,
                                 @Nullable String username,
                                 @Nullable String phoneNumber,
                                 @Nullable String dateOfBirth,
                                 @Nullable String gender,
                                 @NonNull String currency,
                                 double monthlyIncomeTarget) {
        String uid = requireUserId();
        String cleanName = truncate(newName.trim(), 80);
        if (cleanName.isEmpty()) return Tasks.forException(new IllegalArgumentException("Display name is required."));
        String cleanCurrency = currency.trim().toUpperCase(Locale.ROOT);
        if (cleanCurrency.length() < 3 || cleanCurrency.length() > 8) {
            return Tasks.forException(new IllegalArgumentException("Currency code must be 3–8 characters."));
        }
        double clampedIncome = Math.max(0.0, Math.min(100_000_000.0, monthlyIncomeTarget));
        Map<String, Object> updates = new HashMap<>();
        updates.put("name", cleanName);
        updates.put("display_name", cleanName);
        if (username != null) updates.put("username", truncate(username.trim(), 40));
        if (phoneNumber != null) updates.put("phone_number", truncate(phoneNumber.trim(), 24));
        if (dateOfBirth != null) updates.put("date_of_birth", truncate(dateOfBirth.trim(), 20));
        if (gender != null) updates.put("gender", truncate(gender.trim(), 24));
        updates.put("currency", cleanCurrency);
        updates.put("monthly_income_target", clampedIncome);
        updates.put("updated_at", FieldValue.serverTimestamp());
        return db.collection("users").document(uid).update(updates);
    }

    public Task<Void> updateProfilePhoto(@NonNull String base64Photo) {
        return updateProfilePhoto("avatar.jpg", base64Photo);
    }

    public Task<Void> updateProfilePhoto(@NonNull String photoKey, @NonNull String base64Photo) {
        String uid = requireUserId();
        Map<String, Object> updates = new HashMap<>();
        updates.put("profile_photo_key", truncate(photoKey.trim(), 160));
        updates.put("profile_photo_data", truncate(base64Photo, 450_000));
        updates.put("updated_at", FieldValue.serverTimestamp());
        return db.collection("users").document(uid).update(updates);
    }

    public Task<Void> applyPendingRegistrationProfile(@NonNull String username,
                                                      @NonNull String fullName,
                                                      @NonNull String phoneNumber,
                                                      @NonNull String dateOfBirth,
                                                      @NonNull String gender) {
        String uid = requireUserId();
        Map<String, Object> updates = new HashMap<>();
        if (!username.trim().isEmpty()) updates.put("username", truncate(username.trim(), 40));
        if (!fullName.trim().isEmpty()) {
            String clean = truncate(fullName.trim(), 80);
            updates.put("full_name", clean);
            updates.put("display_name", clean);
            updates.put("name", clean);
        }
        if (!phoneNumber.trim().isEmpty()) updates.put("phone_number", truncate(phoneNumber.trim(), 24));
        if (!dateOfBirth.trim().isEmpty()) updates.put("date_of_birth", truncate(dateOfBirth.trim(), 20));
        if (!gender.trim().isEmpty()) updates.put("gender", truncate(gender.trim(), 24));
        updates.put("updated_at", FieldValue.serverTimestamp());
        return db.collection("users").document(uid).update(updates);
    }

    public Task<Void> delAccount() {
        String uid = requireUserId();
        DocumentReference userRef = db.collection("users").document(uid);
        String[] subCols = {
                "subscriptions", "payments", "current_balances", "savings_balances", "expense_records",
                "financial_plans", "budgets", "savings_goals", "expense_forecasts"
        };
        List<Task<QuerySnapshot>> fetchTasks = new ArrayList<>();
        for (String sub : subCols) {
            fetchTasks.add(userRef.collection(sub).get());
        }
        return Tasks.whenAllSuccess(fetchTasks).continueWithTask(task -> {
            WriteBatch batch = db.batch();
            for (Object obj : task.getResult()) {
                QuerySnapshot qs = (QuerySnapshot) obj;
                for (DocumentSnapshot doc : qs.getDocuments()) {
                    batch.delete(doc.getReference());
                }
            }
            batch.delete(db.collection("personal_account_holders").document(uid));
            batch.delete(db.collection("user_roles").document(uid + "_PERSONAL_ACCOUNT_HOLDER"));
            batch.delete(userRef);
            return batch.commit();
        });
    }

    // --- 2. CURRENT_BALANCE & EXPENSE_RECORD (UC-003) ---
    public ListenerRegistration observeSavingsBalance(@NonNull DataCallback<SavingsBalance> callback) {
        String uid = requireUserId();
        return db.collection("users").document(uid).collection("current_balances").document(uid)
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    if (snap != null && snap.exists()) {
                        CurrentBalance cb = new CurrentBalance(
                                snap.getId(),
                                str(snap, "holder_id", uid),
                                decimal(snap, "amount")
                        );
                        cb.setUpdatedAt(snap.getTimestamp("updated_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
                        callback.onData(cb);
                    } else {
                        // Fall back to legacy savings_balances doc if present before first update
                        db.collection("users").document(uid).collection("savings_balances").document(uid).get()
                                .addOnSuccessListener(legacy -> {
                                    if (legacy != null && legacy.exists()) {
                                        CurrentBalance cb = new CurrentBalance(
                                                legacy.getId(),
                                                str(legacy, "holder_id", uid),
                                                decimal(legacy, "amount")
                                        );
                                        cb.setUpdatedAt(legacy.getTimestamp("updated_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
                                        callback.onData(cb);
                                    } else {
                                        callback.onData(new CurrentBalance(uid, uid, BigDecimal.ZERO));
                                    }
                                })
                                .addOnFailureListener(e -> callback.onData(new CurrentBalance(uid, uid, BigDecimal.ZERO)));
                    }
                });
    }

    public Task<Void> updSavings(@NonNull BigDecimal amount) {
        String uid = requireUserId();
        if (amount.compareTo(BigDecimal.ZERO) < 0 || amount.compareTo(BigDecimal.valueOf(1_000_000_000L)) > 0) {
            return Tasks.forException(new IllegalArgumentException("Current balance must be 0 or greater."));
        }
        Map<String, Object> data = new HashMap<>();
        data.put("balance_id", uid);
        data.put("holder_id", uid);
        data.put("amount", amount.doubleValue());
        data.put("updated_at", FieldValue.serverTimestamp());
        return db.collection("users").document(uid).collection("current_balances").document(uid).set(data);
    }

    /** Sequence 3 / Class Diagram: CurrentBalance.addBalance(amount) */
    public Task<Void> addBalance(@NonNull BigDecimal delta) {
        String uid = requireUserId();
        if (delta.compareTo(BigDecimal.ZERO) <= 0 || delta.compareTo(BigDecimal.valueOf(100_000_000L)) > 0) {
            return Tasks.forException(new IllegalArgumentException("Amount to add must be greater than 0."));
        }
        DocumentReference ref = db.collection("users").document(uid).collection("current_balances").document(uid);
        DocumentReference legacyRef = db.collection("users").document(uid).collection("savings_balances").document(uid);
        return db.runTransaction(tx -> {
            DocumentSnapshot cur = tx.get(ref);
            double base;
            if (cur.exists()) {
                base = dbl(cur, "amount", 0.0);
            } else {
                DocumentSnapshot leg = tx.get(legacyRef);
                base = leg.exists() ? dbl(leg, "amount", 0.0) : 0.0;
            }
            double next = Math.min(1_000_000_000.0, base + delta.doubleValue());
            Map<String, Object> data = new HashMap<>();
            data.put("balance_id", uid);
            data.put("holder_id", uid);
            data.put("amount", next);
            data.put("updated_at", FieldValue.serverTimestamp());
            tx.set(ref, data);
            return null;
        });
    }

    public ListenerRegistration observeExpenseRecords(@NonNull DataCallback<List<ExpenseRecord>> callback) {
        String uid = requireUserId();
        return db.collection("users").document(uid).collection("expense_records")
                .orderBy("expense_date_millis", Query.Direction.DESCENDING)
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    List<ExpenseRecord> out = new ArrayList<>();
                    if (snap != null) {
                        for (DocumentSnapshot doc : snap.getDocuments()) {
                            out.add(mapExpenseRecord(doc, uid));
                        }
                    }
                    callback.onData(out);
                });
    }

    public Task<Void> saveExpenseRecord(@NonNull ExpenseRecord record, boolean isNew) {
        String uid = requireUserId();
        if (!record.isValid()) {
            return Tasks.forException(new IllegalArgumentException("Enter a valid positive amount, category, and date."));
        }
        String docId = isNew || record.getExpenseId().isEmpty()
                ? db.collection("users").document(uid).collection("expense_records").document().getId()
                : record.getExpenseId();
        DocumentReference ref = db.collection("users").document(uid).collection("expense_records").document(docId);
        if (isNew || record.getExpenseId().isEmpty()) {
            Map<String, Object> data = new HashMap<>();
            data.put("expense_id", docId);
            data.put("holder_id", uid);
            data.put("amount", record.getAmountDouble());
            data.put("category", truncate(record.getCategory().trim(), 50));
            data.put("payment_method", truncate(record.getPaymentMethod().trim(), 40));
            String note = record.getNote() != null ? truncate(record.getNote().trim(), 240) : "";
            if (!note.isEmpty()) data.put("note", note);
            data.put("expense_date_millis", record.getExpenseDateMillis());
            data.put("created_at", FieldValue.serverTimestamp());
            data.put("updated_at", FieldValue.serverTimestamp());
            return ref.set(data);
        } else {
            Map<String, Object> updates = new HashMap<>();
            updates.put("amount", record.getAmountDouble());
            updates.put("category", truncate(record.getCategory().trim(), 50));
            updates.put("payment_method", truncate(record.getPaymentMethod().trim(), 40));
            String note = record.getNote() != null ? truncate(record.getNote().trim(), 240) : "";
            if (!note.isEmpty()) updates.put("note", note);
            else updates.put("note", FieldValue.delete());
            updates.put("expense_date_millis", record.getExpenseDateMillis());
            updates.put("updated_at", FieldValue.serverTimestamp());
            return ref.update(updates);
        }
    }

    public Task<Void> deleteExpenseRecord(@NonNull String expenseId) {
        String uid = requireUserId();
        return db.collection("users").document(uid).collection("expense_records").document(expenseId).delete();
    }

    // --- 3. FINANCIAL_PLANS + BUDGETS + SAVINGS_GOALS (UC-004) ---
    public ListenerRegistration observeBudgets(@NonNull DataCallback<List<Budget>> callback) {
        String uid = requireUserId();
        return db.collection("users").document(uid).collection("budgets")
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    List<Budget> out = new ArrayList<>();
                    if (snap != null) {
                        for (DocumentSnapshot doc : snap.getDocuments()) {
                            String planId = str(doc, "plan_id", doc.getId());
                            String cat = str(doc, "category", "OVERALL");
                            String period = str(doc, "period_key", FundFlowFormatters.currentPeriodKey());
                            out.add(new Budget(
                                    planId,
                                    uid,
                                    "",
                                    cat.equals("OVERALL") ? "Monthly Budget" : cat + " Budget",
                                    ForecastModelDates.firstOfMonth(),
                                    ForecastModelDates.endOfMonth(),
                                    cat,
                                    decimal(doc, "limit_amount"),
                                    period
                            ));
                        }
                    }
                    callback.onData(out);
                });
    }

    public Task<Void> saveBudget(@Nullable String existingPlanId, @NonNull String category,
                                 double limitAmount, @NonNull String periodKey) {
        String uid = requireUserId();
        if (limitAmount <= 0.0 || limitAmount > 100_000_000.0) {
            return Tasks.forException(new IllegalArgumentException("Budget limit must be greater than 0."));
        }
        String cleanCat = truncate(category.trim(), 50);
        String cleanPeriod = truncate(periodKey.trim(), 16);
        String planId = (existingPlanId != null && !existingPlanId.trim().isEmpty())
                ? existingPlanId.trim()
                : FundFlowFormatters.toSafeDocId(cleanPeriod + "_" + cleanCat);

        DocumentReference userRef = db.collection("users").document(uid);
        DocumentReference planRef = userRef.collection("financial_plans").document(planId);
        DocumentReference budgetRef = userRef.collection("budgets").document(planId);

        long startMs = FundFlowFormatters.startOfCurrentMonthMillis();
        long endMs = startMs + 30L * 86_400_000L;

        return planRef.get().continueWithTask(t -> {
            WriteBatch batch = db.batch();
            Map<String, Object> planData = new HashMap<>();
            planData.put("plan_id", planId);
            planData.put("holder_id", uid);
            planData.put("plan_type", "BUDGET");
            planData.put("title", cleanCat.equals("OVERALL") ? "Monthly Overall Budget" : cleanCat + " Budget");
            planData.put("start_date_millis", startMs);
            planData.put("end_date_millis", endMs);
            if (t.getResult() == null || !t.getResult().exists()) {
                planData.put("created_at", FieldValue.serverTimestamp());
            }
            planData.put("updated_at", FieldValue.serverTimestamp());
            if (t.getResult() != null && t.getResult().exists()) {
                batch.update(planRef, planData);
            } else {
                batch.set(planRef, planData);
            }

            Map<String, Object> budgetData = new HashMap<>();
            budgetData.put("plan_id", planId);
            budgetData.put("holder_id", uid);
            budgetData.put("category", cleanCat);
            budgetData.put("limit_amount", limitAmount);
            budgetData.put("period_key", cleanPeriod);
            budgetData.put("updated_at", FieldValue.serverTimestamp());
            batch.set(budgetRef, budgetData);
            return batch.commit();
        });
    }

    public Task<Void> deleteBudget(@NonNull String planId) {
        String uid = requireUserId();
        DocumentReference userRef = db.collection("users").document(uid);
        WriteBatch batch = db.batch();
        batch.delete(userRef.collection("budgets").document(planId));
        batch.delete(userRef.collection("financial_plans").document(planId));
        return batch.commit();
    }

    public ListenerRegistration observeSavingsGoals(@NonNull DataCallback<List<SavingsGoal>> callback) {
        String uid = requireUserId();
        DocumentReference userRef = db.collection("users").document(uid);
        return userRef.collection("savings_goals").addSnapshotListener((snap, error) -> {
            if (error != null) { callback.onError(error); return; }
            if (snap == null || snap.isEmpty()) {
                callback.onData(Collections.emptyList());
                return;
            }
            userRef.collection("financial_plans").get().addOnSuccessListener(plansSnap -> {
                Map<String, DocumentSnapshot> plansMap = new HashMap<>();
                for (DocumentSnapshot p : plansSnap.getDocuments()) {
                    plansMap.put(p.getId(), p);
                }
                List<SavingsGoal> out = new ArrayList<>();
                for (DocumentSnapshot doc : snap.getDocuments()) {
                    String planId = str(doc, "plan_id", doc.getId());
                    DocumentSnapshot base = plansMap.get(planId);
                    String title = base != null ? str(base, "title", "Savings Goal") : "Savings Goal";
                    long startMs = base != null ? lng(base, "start_date_millis", System.currentTimeMillis()) : System.currentTimeMillis();
                    long endMs = base != null ? lng(base, "end_date_millis", startMs + 90L * 86_400_000L) : startMs + 90L * 86_400_000L;
                    String forecastId = base != null ? str(base, "forecast_id", "") : "";
                    out.add(new SavingsGoal(
                            planId,
                            uid,
                            forecastId,
                            title,
                            new Date(startMs),
                            new Date(endMs),
                            decimal(doc, "target_amount"),
                            decimal(doc, "allocated_savings"),
                            GoalPriority.fromString(str(doc, "priority", "MEDIUM")),
                            str(doc, "note", "")
                    ));
                }
                callback.onData(out);
            }).addOnFailureListener(callback::onError);
        });
    }

    public Task<Void> saveSavingsGoal(@Nullable String existingPlanId, @NonNull String title,
                                      double targetAmount, double allocatedSavings,
                                      long targetDateMillis, @NonNull GoalPriority priority,
                                      @NonNull String note, @Nullable String forecastId) {
        String uid = requireUserId();
        String cleanTitle = truncate(title.trim(), 100);
        if (cleanTitle.isEmpty()) return Tasks.forException(new IllegalArgumentException("Goal title is required."));
        if (targetAmount <= 0.0) return Tasks.forException(new IllegalArgumentException("Target amount must be greater than 0."));

        DocumentReference userRef = db.collection("users").document(uid);
        String planId = (existingPlanId != null && !existingPlanId.trim().isEmpty())
                ? existingPlanId.trim()
                : userRef.collection("financial_plans").document().getId();
        long startMs = Math.min(System.currentTimeMillis(), targetDateMillis);
        long endMs = Math.max(startMs, targetDateMillis);

        DocumentReference planRef = userRef.collection("financial_plans").document(planId);
        DocumentReference goalRef = userRef.collection("savings_goals").document(planId);

        return planRef.get().continueWithTask(t -> {
            WriteBatch batch = db.batch();
            Map<String, Object> planData = new HashMap<>();
            planData.put("plan_id", planId);
            planData.put("holder_id", uid);
            if (forecastId != null && !forecastId.trim().isEmpty()) {
                planData.put("forecast_id", truncate(forecastId.trim(), 128));
            }
            planData.put("plan_type", "SAVINGS_GOAL");
            planData.put("title", cleanTitle);
            planData.put("start_date_millis", startMs);
            planData.put("end_date_millis", endMs);
            if (t.getResult() == null || !t.getResult().exists()) {
                planData.put("created_at", FieldValue.serverTimestamp());
            }
            planData.put("updated_at", FieldValue.serverTimestamp());
            if (t.getResult() != null && t.getResult().exists()) {
                batch.update(planRef, planData);
            } else {
                batch.set(planRef, planData);
            }

            Map<String, Object> goalData = new HashMap<>();
            goalData.put("plan_id", planId);
            goalData.put("holder_id", uid);
            goalData.put("target_amount", targetAmount);
            goalData.put("allocated_savings", Math.max(0.0, allocatedSavings));
            goalData.put("priority", priority.name());
            String cleanNote = truncate(note.trim(), 240);
            if (!cleanNote.isEmpty()) goalData.put("note", cleanNote);
            goalData.put("updated_at", FieldValue.serverTimestamp());
            batch.set(goalRef, goalData);
            return batch.commit();
        });
    }

    public Task<Void> deleteSavingsGoal(@NonNull String planId) {
        String uid = requireUserId();
        DocumentReference userRef = db.collection("users").document(uid);
        WriteBatch batch = db.batch();
        batch.delete(userRef.collection("savings_goals").document(planId));
        batch.delete(userRef.collection("financial_plans").document(planId));
        return batch.commit();
    }

    // --- 4. EXPENSE_FORECASTS & FINANCIAL_REPORTS (UC-004) ---
    public ListenerRegistration observeExpenseForecasts(@NonNull DataCallback<List<ExpenseForecast>> callback) {
        String uid = requireUserId();
        return db.collection("users").document(uid).collection("expense_forecasts")
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    List<ExpenseForecast> out = new ArrayList<>();
                    if (snap != null) {
                        for (DocumentSnapshot doc : snap.getDocuments()) {
                            ExpenseForecast ef = new ExpenseForecast(
                                    str(doc, "forecast_id", doc.getId()),
                                    uid,
                                    decimal(doc, "predicted_amount"),
                                    new Date(lng(doc, "period_start_millis", System.currentTimeMillis())),
                                    new Date(lng(doc, "period_end_millis", System.currentTimeMillis()))
                            );
                            ef.setAiSummary(str(doc, "ai_summary", str(doc, "summary", "")));
                            ef.setSavingTips(str(doc, "saving_tips", ""));
                            ef.setGeneratedAt(doc.getTimestamp("generated_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
                            out.add(ef);
                        }
                    }
                    out.sort((a, b) -> {
                        long ta = a.getGeneratedAt() != null ? a.getGeneratedAt().toDate().getTime() : 0L;
                        long tb = b.getGeneratedAt() != null ? b.getGeneratedAt().toDate().getTime() : 0L;
                        return Long.compare(tb, ta);
                    });
                    callback.onData(out);
                });
    }

    public Task<String> saveExpenseForecast(@NonNull ExpenseForecast forecast, @NonNull String summary) {
        return saveExpenseForecast(forecast, summary, "", "");
    }

    public Task<String> saveExpenseForecast(@NonNull ExpenseForecast forecast,
                                            @NonNull String summary,
                                            @Nullable String aiSummary,
                                            @Nullable String savingTips) {
        String uid = requireUserId();
        DocumentReference ref = db.collection("users").document(uid).collection("expense_forecasts").document();
        String id = ref.getId();
        Map<String, Object> data = new HashMap<>();
        data.put("forecast_id", id);
        data.put("holder_id", uid);
        data.put("predicted_amount", forecast.getPredictedDouble());
        data.put("period_start_millis", forecast.getPeriodStart() != null ? forecast.getPeriodStart().getTime() : System.currentTimeMillis());
        data.put("period_end_millis", forecast.getPeriodEnd() != null ? forecast.getPeriodEnd().getTime() : System.currentTimeMillis());
        data.put("summary", truncate(summary, 2000));
        if (aiSummary != null && !aiSummary.trim().isEmpty()) {
            data.put("ai_summary", truncate(aiSummary.trim(), 4000));
        }
        if (savingTips != null && !savingTips.trim().isEmpty()) {
            data.put("saving_tips", truncate(savingTips.trim(), 4000));
        }
        data.put("generated_at", FieldValue.serverTimestamp());
        return ref.set(data).continueWith(t -> {
            if (!t.isSuccessful() && t.getException() != null) throw t.getException();
            return id;
        });
    }

    // --- 5. SUBSCRIPTIONS, PAYMENTS & STUDENT_SUBSCRIPTION_REQUESTS (UC-002) ---
    public ListenerRegistration observeActiveSubscription(@NonNull DataCallback<Subscription> callback) {
        String uid = requireUserId();
        return db.collection("users").document(uid).collection("subscriptions")
                .document(uid + "_active")
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    if (snap != null && snap.exists()) {
                        long startMs = lng(snap, "start_date_millis", System.currentTimeMillis());
                        Long endMs = snap.getLong("end_date_millis");
                        Subscription sub = new Subscription(
                                str(snap, "subscription_id", uid + "_active"),
                                uid,
                                SubscriptionTier.fromString(str(snap, "plan_type", "FREE")),
                                SubscriptionStatus.fromString(str(snap, "status", "ACTIVE")),
                                new Date(startMs),
                                endMs != null && endMs > 0 ? new Date(endMs) : null
                        );
                        callback.onData(sub);
                    } else {
                        callback.onData(new Subscription(uid + "_active", uid, SubscriptionTier.FREE, SubscriptionStatus.ACTIVE, new Date(), null));
                    }
                });
    }

    public ListenerRegistration observeMyPayments(@NonNull DataCallback<List<Payment>> callback) {
        String uid = requireUserId();
        return db.collection("users").document(uid).collection("payments")
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    List<Payment> out = new ArrayList<>();
                    if (snap != null) {
                        for (DocumentSnapshot doc : snap.getDocuments()) {
                            Timestamp ts = doc.getTimestamp("payment_date", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
                            out.add(new Payment(
                                    str(doc, "payment_id", doc.getId()),
                                    str(doc, "subscription_id", ""),
                                    uid,
                                    str(doc, "payment_reference", ""),
                                    decimal(doc, "amount"),
                                    PaymentStatus.fromString(str(doc, "status", "SUCCESS")),
                                    ts != null ? ts.toDate() : new Date()
                            ));
                        }
                    }
                    out.sort((a, b) -> Long.compare(
                            b.getPaymentDate() != null ? b.getPaymentDate().getTime() : 0L,
                            a.getPaymentDate() != null ? a.getPaymentDate().getTime() : 0L
                    ));
                    callback.onData(out);
                });
    }

    /**
     * Records a Subscription change + Payment entry (for paid plans in Demo Billing mode).
     */
    public Task<Void> activateSubscriptionWithPayment(@NonNull SubscriptionTier tier, double amount) {
        String uid = requireUserId();
        DocumentReference userRef = db.collection("users").document(uid);
        String subId = uid + "_active";
        DocumentReference subRef = userRef.collection("subscriptions").document(subId);

        WriteBatch batch = db.batch();
        Map<String, Object> subData = new HashMap<>();
        subData.put("subscription_id", subId);
        subData.put("holder_id", uid);
        subData.put("plan_type", tier.name());
        subData.put("status", SubscriptionStatus.ACTIVE.name());
        subData.put("start_date_millis", System.currentTimeMillis());
        subData.put("updated_at", FieldValue.serverTimestamp());
        batch.set(subRef, subData);

        if (tier != SubscriptionTier.FREE) {
            DocumentReference payRef = userRef.collection("payments").document();
            Payment payment = new Payment(
                    payRef.getId(),
                    subId,
                    uid,
                    "DEMO-PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                    BigDecimal.valueOf(Math.max(0.0, amount)),
                    PaymentStatus.PENDING,
                    new Date()
            );
            payment.rcdResult(PaymentStatus.SUCCESS);
            if (payment.isSuccessful()) {
                Map<String, Object> payData = new HashMap<>();
                payData.put("payment_id", payment.getPaymentId());
                payData.put("subscription_id", payment.getSubscriptionId());
                payData.put("holder_id", uid);
                payData.put("payment_reference", payment.getPaymentReference());
                payData.put("amount", payment.getAmount().doubleValue());
                payData.put("status", payment.getStatus().name());
                payData.put("payment_date", FieldValue.serverTimestamp());
                batch.set(payRef, payData);
            }
        }
        return batch.commit();
    }

    public ListenerRegistration observeMyStudentRequests(@NonNull DataCallback<List<StudentSubscriptionRequest>> callback) {
        String uid = requireUserId();
        return db.collection("student_subscription_requests")
                .whereEqualTo("holder_id", uid)
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    callback.onData(mapStudentRequests(snap));
                });
    }

    public ListenerRegistration observeAllStudentRequestsForOfficer(@NonNull DataCallback<List<StudentSubscriptionRequest>> callback) {
        return db.collection("student_subscription_requests")
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    callback.onData(mapStudentRequests(snap));
                });
    }

    public Task<Void> submitStudentSubscriptionRequest(@NonNull String applicantName,
                                                       @NonNull String institutionName,
                                                       @NonNull String matricId,
                                                       @NonNull String studentEmail,
                                                       @Nullable String documentKey,
                                                       @Nullable String proofImageData) {
        String uid = requireUserId();
        String cleanInstitution = institutionName.trim();
        String cleanMatric = matricId.trim();
        String cleanEmail = studentEmail.trim();
        if (cleanInstitution.isEmpty() || cleanMatric.isEmpty() || cleanEmail.isEmpty()) {
            return Tasks.forException(new IllegalArgumentException("University/college, Matric ID, and student email are required."));
        }
        DocumentReference ref = db.collection("student_subscription_requests").document(uid);
        return ref.get().continueWithTask(t -> {
            DocumentSnapshot existing = t.getResult();
            if (existing != null && existing.exists()
                    && "REJECTED".equals(existing.getString("status"))) {
                Map<String, Object> updates = new HashMap<>();
                updates.put("institution_name", truncate(cleanInstitution, 120));
                updates.put("matric_id", truncate(cleanMatric, 40));
                updates.put("student_id_number", truncate(cleanMatric, 40));
                updates.put("student_email", truncate(cleanEmail, 160));
                if (documentKey != null && !documentKey.isEmpty()) updates.put("document_key", truncate(documentKey, 160));
                if (proofImageData != null && !proofImageData.isEmpty()) updates.put("proof_image_data", truncate(proofImageData, 450_000));
                updates.put("status", RequestStatus.PENDING.name());
                updates.put("review_reason", "");
                updates.put("updated_at", FieldValue.serverTimestamp());
                return ref.update(updates);
            }
            Map<String, Object> data = new HashMap<>();
            data.put("request_id", uid);
            data.put("holder_id", uid);
            data.put("applicant_name", truncate(applicantName.trim().isEmpty() ? "Student" : applicantName.trim(), 80));
            data.put("institution_name", truncate(cleanInstitution, 120));
            data.put("matric_id", truncate(cleanMatric, 40));
            data.put("student_id_number", truncate(cleanMatric, 40));
            data.put("student_email", truncate(cleanEmail, 160));
            if (documentKey != null && !documentKey.isEmpty()) data.put("document_key", truncate(documentKey, 160));
            if (proofImageData != null && !proofImageData.isEmpty()) data.put("proof_image_data", truncate(proofImageData, 450_000));
            data.put("status", RequestStatus.PENDING.name());
            data.put("submitted_at", FieldValue.serverTimestamp());
            data.put("updated_at", FieldValue.serverTimestamp());
            return ref.set(data);
        });
    }

    public Task<Void> reviewStudentSubscriptionRequest(@NonNull StudentSubscriptionRequest request,
                                                       boolean approve, @NonNull String reason) {
        String officerUid = requireUserId();
        String cleanReason = truncate(reason.trim().isEmpty()
                ? (approve ? "Enrolment proof verified." : "Unable to verify enrolment proof.")
                : reason.trim(), 300);
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", approve ? RequestStatus.APPROVED.name() : RequestStatus.REJECTED.name());
        updates.put("reviewed_by", officerUid);
        updates.put("review_reason", cleanReason);
        updates.put("updated_at", FieldValue.serverTimestamp());
        return db.collection("student_subscription_requests").document(request.getRequestId()).update(updates);
    }

    // --- 6. CONSULTANT_APPLICATIONS & FINANCIAL_CONSULTANTS (UC-005) ---
    public ListenerRegistration observeMyConsultantApplication(@NonNull DataCallback<ConsultantApplication> callback) {
        String uid = requireUserId();
        return db.collection("consultant_applications").document(uid)
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    callback.onData(snap != null && snap.exists() ? mapConsultantApplication(snap) : new ConsultantApplication());
                });
    }

    public ListenerRegistration observeAllConsultantApplicationsForOfficer(@NonNull DataCallback<List<ConsultantApplication>> callback) {
        return db.collection("consultant_applications")
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    List<ConsultantApplication> out = new ArrayList<>();
                    if (snap != null) {
                        for (DocumentSnapshot doc : snap.getDocuments()) {
                            out.add(mapConsultantApplication(doc));
                        }
                    }
                    callback.onData(out);
                });
    }

    public Task<Void> submitConsultantApplication(@NonNull ConsultantApplication app,
                                                  @NonNull List<ApplicationDocument> extraDocuments,
                                                  boolean isResubmission) {
        String uid = requireUserId();
        DocumentReference ref = db.collection("consultant_applications").document(uid);
        WriteBatch batch = db.batch();
        String cleanLicenseNo = truncate(app.getLicenseNo().trim(), 60);
        int clampedYears = Math.max(0, Math.min(80, app.getYearsExperience()));
        List<String> qualList = new ArrayList<>();
        for (Qualification q : app.getQualifications()) {
            qualList.add(q.name());
        }
        String joinedQuals = app.getQualification();

        Map<String, Object> payload = new HashMap<>();
        payload.put("full_name", truncate(app.getFullName().trim(), 80));
        payload.put("identity_no", truncate(app.getIdentityNo().trim(), 40));
        payload.put("email", truncate(app.getEmail().trim(), 160));
        payload.put("phone_number", truncate(app.getPhoneNumber().trim(), 24));
        if (!app.getPhotoKey().isEmpty()) payload.put("photo_key", truncate(app.getPhotoKey(), 160));
        if (!app.getPhotoData().isEmpty()) payload.put("photo_data", truncate(app.getPhotoData(), 350_000));
        if (!app.getIdDocumentKey().isEmpty()) payload.put("id_document_key", truncate(app.getIdDocumentKey(), 160));
        if (!app.getIdDocumentData().isEmpty()) payload.put("id_document_data", truncate(app.getIdDocumentData(), 350_000));
        payload.put("regulatory_category", app.getRegulatoryCategory().name());
        payload.put("license_type", truncate(app.getRegulatoryCategory().getDisplayName(), 60));
        payload.put("license_no", cleanLicenseNo);
        payload.put("license_number", cleanLicenseNo);
        payload.put("credential_number", cleanLicenseNo);
        if (app.getLicenseExpiryMillis() > 0L) payload.put("license_expiry_millis", app.getLicenseExpiryMillis());
        payload.put("firm_name", truncate(app.getFirmName().trim(), 120));
        payload.put("principal_firm", truncate(app.getFirmName().trim(), 120));
        if (!app.getLicenseCertKey().isEmpty()) {
            payload.put("license_cert_key", truncate(app.getLicenseCertKey(), 160));
            payload.put("document_key", truncate(app.getLicenseCertKey(), 160));
        }
        if (!app.getLicenseCertData().isEmpty()) {
            payload.put("license_cert_data", truncate(app.getLicenseCertData(), 350_000));
            payload.put("verification_image_data", truncate(app.getLicenseCertData(), 350_000));
        }
        payload.put("years_experience", clampedYears);
        payload.put("bio", truncate(app.getBio().trim(), 400));
        payload.put("specialization", truncate(app.getSpecialization().trim(), 80));
        payload.put("qualifications", qualList);
        payload.put("qualification", truncate(joinedQuals, 160));
        if (!app.getQualificationDocKey().isEmpty()) payload.put("qualification_doc_key", truncate(app.getQualificationDocKey(), 160));
        if (!app.getQualificationDocData().isEmpty()) payload.put("qualification_doc_data", truncate(app.getQualificationDocData(), 350_000));
        payload.put("fit_proper_declared", app.isFitProperDeclared());
        payload.put("terms_accepted", app.isTermsAccepted());
        payload.put("accuracy_confirmed", app.isAccuracyConfirmed());
        payload.put("status", RequestStatus.PENDING.name());
        payload.put("updated_at", FieldValue.serverTimestamp());

        if (isResubmission) {
            payload.put("review_reason", "");
            batch.update(ref, payload);
        } else {
            payload.put("application_id", uid);
            payload.put("user_id", uid);
            payload.put("submitted_at", FieldValue.serverTimestamp());
            batch.set(ref, payload);
        }

        // Write ERD child table: APPLICATION_QUALIFICATION
        for (Qualification q : app.getQualifications()) {
            DocumentReference qRef = ref.collection("application_qualifications").document(q.name());
            Map<String, Object> qMap = new HashMap<>();
            qMap.put("application_id", uid);
            qMap.put("qualification", q.name());
            batch.set(qRef, qMap);
        }

        // Write separate uploads to child table APPLICATION_DOCUMENTS
        for (ApplicationDocument ad : extraDocuments) {
            if (ad == null || ad.getFileKey().trim().isEmpty()) continue;
            DocumentReference docRef = ref.collection("application_documents").document();
            Map<String, Object> docMap = new HashMap<>();
            docMap.put("document_id", docRef.getId());
            docMap.put("application_id", uid);
            docMap.put("doc_type", truncate(ad.getDocType().trim().isEmpty() ? "LICENSE_CERT" : ad.getDocType().trim(), 60));
            docMap.put("file_key", truncate(ad.getFileKey().trim(), 160));
            if (!ad.getFileData().isEmpty()) {
                docMap.put("file_data", truncate(ad.getFileData(), 450_000));
            }
            docMap.put("uploaded_at", FieldValue.serverTimestamp());
            batch.set(docRef, docMap);
        }
        return batch.commit();
    }

    public Task<Void> reviewConsultantApplication(@NonNull ConsultantApplication app, boolean approve, @NonNull String reason) {
        String officerUid = requireUserId();
        String cleanReason = truncate(reason.trim().isEmpty()
                ? (approve ? "Credentials verified and account activated." : "Credentials could not be verified.")
                : reason.trim(), 300);
        WriteBatch batch = db.batch();
        Map<String, Object> appUpdates = new HashMap<>();
        appUpdates.put("status", approve ? RequestStatus.APPROVED.name() : RequestStatus.REJECTED.name());
        appUpdates.put("reviewed_by", officerUid);
        appUpdates.put("review_reason", cleanReason);
        appUpdates.put("updated_at", FieldValue.serverTimestamp());
        batch.update(db.collection("consultant_applications").document(app.getUserId()), appUpdates);

        Map<String, Object> fcData = new HashMap<>();
        fcData.put("consultant_id", app.getUserId());
        fcData.put("user_id", app.getUserId());
        fcData.put("application_id", app.getApplicationId().isEmpty() ? app.getUserId() : app.getApplicationId());
        fcData.put("full_name", truncate(app.getFullName(), 80));
        fcData.put("specialization", truncate(app.getSpecialization(), 80));
        fcData.put("bio", truncate(app.getBio(), 400));
        fcData.put("years_experience", Math.max(0, Math.min(80, app.getYearsExperience())));
        fcData.put("approval_status", approve ? RequestStatus.APPROVED.name() : RequestStatus.REJECTED.name());
        if (approve) {
            fcData.put("last_active_at", FieldValue.serverTimestamp());
            fcData.put("resignation_requested", false);
            fcData.put("resignation_reason", "");
            fcData.put("inactivity_notice_sent_at", null);
        }
        fcData.put("updated_at", FieldValue.serverTimestamp());
        batch.set(db.collection("financial_consultants").document(app.getUserId()), fcData);

        if (approve) {
            Map<String, Object> roleData = new HashMap<>();
            roleData.put("user_id", app.getUserId());
            roleData.put("role", UserRole.FINANCIAL_CONSULTANT.name());
            roleData.put("granted_at", FieldValue.serverTimestamp());
            batch.set(db.collection("user_roles").document(app.getUserId() + "_FINANCIAL_CONSULTANT"), roleData);
        }
        return batch.commit();
    }

    public ListenerRegistration observeMyFinancialConsultant(@NonNull DataCallback<FinancialConsultant> callback) {
        String uid = requireUserId();
        return db.collection("financial_consultants").document(uid)
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    if (snap != null && snap.exists()) {
                        callback.onData(mapFinancialConsultant(snap));
                    } else {
                        callback.onData(new FinancialConsultant());
                    }
                });
    }

    public ListenerRegistration observeApprovedConsultantsDirectory(@NonNull DataCallback<List<FinancialConsultant>> callback) {
        requireUserId();
        return db.collection("financial_consultants")
                .whereEqualTo("approval_status", RequestStatus.APPROVED.name())
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    List<FinancialConsultant> out = new ArrayList<>();
                    if (snap != null) {
                        for (DocumentSnapshot doc : snap.getDocuments()) {
                            out.add(mapFinancialConsultant(doc));
                        }
                    }
                    callback.onData(out);
                });
    }

    public ListenerRegistration observeAllFinancialConsultantsForOfficer(@NonNull DataCallback<List<FinancialConsultant>> callback) {
        return db.collection("financial_consultants")
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    List<FinancialConsultant> out = new ArrayList<>();
                    if (snap != null) {
                        for (DocumentSnapshot doc : snap.getDocuments()) {
                            out.add(mapFinancialConsultant(doc));
                        }
                    }
                    callback.onData(out);
                });
    }

    public Task<Void> confirmConsultantActive() {
        String uid = requireUserId();
        Map<String, Object> updates = new HashMap<>();
        updates.put("last_active_at", FieldValue.serverTimestamp());
        updates.put("inactivity_notice_sent_at", null);
        updates.put("updated_at", FieldValue.serverTimestamp());
        return db.collection("financial_consultants").document(uid).update(updates);
    }

    public Task<Void> requestConsultantResignation(@NonNull String reason) {
        String uid = requireUserId();
        Map<String, Object> updates = new HashMap<>();
        updates.put("resignation_requested", true);
        updates.put("resignation_reason", truncate(reason.trim().isEmpty()
                ? "Consultant requested account resignation." : reason.trim(), 300));
        updates.put("resignation_requested_at", FieldValue.serverTimestamp());
        updates.put("updated_at", FieldValue.serverTimestamp());
        return db.collection("financial_consultants").document(uid).update(updates);
    }

    public Task<Void> sendInactivityNotice(@NonNull String consultantId) {
        requireUserId();
        Map<String, Object> updates = new HashMap<>();
        updates.put("inactivity_notice_sent_at", FieldValue.serverTimestamp());
        updates.put("updated_at", FieldValue.serverTimestamp());
        return db.collection("financial_consultants").document(consultantId).update(updates);
    }

    public Task<Void> removeConsultant(@NonNull String consultantId, @NonNull String reason) {
        requireUserId();
        WriteBatch batch = db.batch();
        Map<String, Object> updates = new HashMap<>();
        updates.put("approval_status", RequestStatus.REMOVED.name());
        updates.put("removed_at", FieldValue.serverTimestamp());
        updates.put("removed_reason", truncate(reason.trim().isEmpty()
                ? "Removed by Operations Officer." : reason.trim(), 300));
        updates.put("updated_at", FieldValue.serverTimestamp());
        batch.update(db.collection("financial_consultants").document(consultantId), updates);
        batch.delete(db.collection("user_roles").document(consultantId + "_FINANCIAL_CONSULTANT"));
        return batch.commit();
    }

    // --- 7. CONSULTATIONS & CHAT_MESSAGES (UC-004) ---
    public ListenerRegistration observeMyConsultations(@NonNull DataCallback<List<Consultation>> callback) {
        String uid = requireUserId();
        return db.collection("consultations")
                .whereEqualTo("holder_id", uid)
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    deliverConsultations(snap, callback);
                });
    }

    public ListenerRegistration observeOpenConsultationsQueue(@NonNull DataCallback<List<Consultation>> callback) {
        return db.collection("consultations")
                .whereEqualTo("status", ConsultationStatus.OPEN.name())
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    deliverConsultations(snap, callback);
                });
    }

    public ListenerRegistration observeConsultantAssignedConsultations(@NonNull DataCallback<List<Consultation>> callback) {
        String uid = requireUserId();
        return db.collection("consultations")
                .whereEqualTo("consultant_id", uid)
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    deliverConsultations(snap, callback);
                });
    }

    public Task<Void> createConsultationRequest(@NonNull String holderName, @NonNull String topic,
                                                @NonNull String question) {
        return createConsultationRequest(holderName, topic, question, Collections.emptySet(), "");
    }

    public Task<Void> createConsultationRequest(@NonNull String holderName, @NonNull String topic,
                                                @NonNull String question,
                                                @NonNull Set<SharedDataType> sharedData,
                                                @NonNull String sharedDataSummary) {
        String uid = requireUserId();
        DocumentReference ref = db.collection("consultations").document();
        String id = ref.getId();
        WriteBatch batch = db.batch();
        List<String> sharedList = new ArrayList<>();
        for (SharedDataType t : sharedData) {
            sharedList.add(t.name());
        }
        Map<String, Object> conData = new HashMap<>();
        conData.put("consultation_id", id);
        conData.put("holder_id", uid);
        conData.put("holder_name", truncate(holderName.trim().isEmpty() ? "Account Holder" : holderName.trim(), 80));
        conData.put("topic", truncate(topic.trim(), 100));
        conData.put("question", truncate(question.trim(), 800));
        conData.put("shared_data", sharedList);
        if (!sharedDataSummary.trim().isEmpty()) {
            conData.put("shared_data_summary", truncate(sharedDataSummary.trim(), 4000));
        }
        if (!sharedList.isEmpty()) {
            conData.put("consent_at", FieldValue.serverTimestamp());
        }
        conData.put("status", ConsultationStatus.OPEN.name());
        conData.put("created_at", FieldValue.serverTimestamp());
        conData.put("updated_at", FieldValue.serverTimestamp());
        batch.set(ref, conData);

        // Write ERD child table: CONSULTATION_SHARED_DATA
        for (SharedDataType t : sharedData) {
            DocumentReference sdRef = ref.collection("consultation_shared_data").document(t.name());
            Map<String, Object> sdMap = new HashMap<>();
            sdMap.put("consultation_id", id);
            sdMap.put("data_type", t.name());
            sdMap.put("consented_at", FieldValue.serverTimestamp());
            batch.set(sdRef, sdMap);
        }
        return batch.commit();
    }

    public Task<Void> respondToConsultation(@NonNull String consultationId, @NonNull String consultantName, boolean accept) {
        String uid = requireUserId();
        WriteBatch batch = db.batch();
        Map<String, Object> updates = new HashMap<>();
        updates.put("consultant_id", uid);
        updates.put("consultant_name", truncate(consultantName.trim().isEmpty() ? "Financial Consultant" : consultantName.trim(), 80));
        updates.put("status", accept ? ConsultationStatus.ACTIVE.name() : ConsultationStatus.DECLINED.name());
        updates.put("updated_at", FieldValue.serverTimestamp());
        batch.update(db.collection("consultations").document(consultationId), updates);

        Map<String, Object> activeTouch = new HashMap<>();
        activeTouch.put("last_active_at", FieldValue.serverTimestamp());
        activeTouch.put("inactivity_notice_sent_at", null);
        activeTouch.put("updated_at", FieldValue.serverTimestamp());
        batch.update(db.collection("financial_consultants").document(uid), activeTouch);
        return batch.commit();
    }

    public Task<Void> closeConsultation(@NonNull String consultationId) {
        requireUserId();
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", ConsultationStatus.CLOSED.name());
        updates.put("updated_at", FieldValue.serverTimestamp());
        return db.collection("consultations").document(consultationId).update(updates);
    }

    public ListenerRegistration observeChatMessages(@NonNull String consultationId,
                                                    @NonNull DataCallback<List<ChatMessage>> callback) {
        String uid = requireUserId();
        return db.collection("consultations").document(consultationId).collection("chat_messages")
                .whereArrayContains("participant_uids", uid)
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onError(error); return; }
                    List<ChatMessage> out = new ArrayList<>();
                    if (snap != null) {
                        for (DocumentSnapshot doc : snap.getDocuments()) {
                            List<String> parts = new ArrayList<>();
                            Object raw = doc.get("participant_uids");
                            if (raw instanceof List<?>) {
                                for (Object item : (List<?>) raw) {
                                    if (item instanceof String) parts.add((String) item);
                                }
                            }
                            ChatMessage msg = new ChatMessage(
                                    str(doc, "message_id", doc.getId()),
                                    str(doc, "consultation_id", consultationId),
                                    str(doc, "sender_id", ""),
                                    str(doc, "sender_name", ""),
                                    str(doc, "sender_role", "CLIENT"),
                                    str(doc, "content", ""),
                                    parts
                            );
                            msg.setTimestamp(doc.getTimestamp("timestamp", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
                            out.add(msg);
                        }
                    }
                    out.sort((a, b) -> Long.compare(
                            a.getTimestamp() != null ? a.getTimestamp().toDate().getTime() : Long.MAX_VALUE,
                            b.getTimestamp() != null ? b.getTimestamp().toDate().getTime() : Long.MAX_VALUE
                    ));
                    callback.onData(out);
                });
    }

    public Task<Void> sendChatMessage(@NonNull Consultation consultation, @NonNull String senderName, @NonNull String content) {
        String uid = requireUserId();
        String clean = content.trim();
        if (clean.isEmpty() || clean.length() > 1000) {
            return Tasks.forException(new IllegalArgumentException("Message must be 1–1000 characters."));
        }
        String role = uid.equals(consultation.getHolderId()) ? "CLIENT" : "CONSULTANT";
        List<String> participants = new ArrayList<>();
        if (!consultation.getHolderId().isEmpty()) participants.add(consultation.getHolderId());
        if (!consultation.getConsultantId().isEmpty() && !participants.contains(consultation.getConsultantId())) {
            participants.add(consultation.getConsultantId());
        }
        DocumentReference ref = db.collection("consultations")
                .document(consultation.getConsultationId())
                .collection("chat_messages")
                .document();
        Map<String, Object> data = new HashMap<>();
        data.put("message_id", ref.getId());
        data.put("consultation_id", consultation.getConsultationId());
        data.put("sender_id", uid);
        data.put("sender_name", truncate(senderName.trim().isEmpty() ? role : senderName.trim(), 80));
        data.put("sender_role", role);
        data.put("content", clean);
        data.put("participant_uids", participants);
        data.put("timestamp", FieldValue.serverTimestamp());
        return ref.set(data);
    }

    // --- MAPPERS & HELPERS ---
    private void deliverConsultations(@Nullable QuerySnapshot snap,
                                      @NonNull DataCallback<List<Consultation>> callback) {
        if (snap == null || snap.isEmpty()) {
            callback.onData(Collections.emptyList());
            return;
        }
        List<Consultation> list = new ArrayList<>();
        for (DocumentSnapshot doc : snap.getDocuments()) {
            list.add(mapConsultation(doc));
        }
        list.sort((a, b) -> Long.compare(
                b.getUpdatedAt() != null ? b.getUpdatedAt().toDate().getTime() : 0L,
                a.getUpdatedAt() != null ? a.getUpdatedAt().toDate().getTime() : 0L
        ));
        callback.onData(list);
    }

    private User mapUser(DocumentSnapshot snap) {
        Set<UserRole> roles = new HashSet<>();
        roles.add(UserRole.PERSONAL_ACCOUNT_HOLDER);
        String display = str(snap, "display_name", str(snap, "name", "FundFlow Member"));
        User user = new User(
                str(snap, "user_id", snap.getId()),
                display,
                str(snap, "email", ""),
                roles
        );
        user.setFullName(str(snap, "full_name", display));
        user.setUsername(str(snap, "username", ""));
        user.setPhoneNumber(str(snap, "phone_number", ""));
        user.setDateOfBirth(str(snap, "date_of_birth", ""));
        user.setGender(str(snap, "gender", ""));
        user.setProfilePhotoKey(str(snap, "profile_photo_key", ""));
        user.setProfilePhotoData(str(snap, "profile_photo_data", ""));
        user.setCurrency(str(snap, "currency", "MYR"));
        user.setMonthlyIncomeTarget(dbl(snap, "monthly_income_target", 0.0));
        user.setCreatedAt(snap.getTimestamp("created_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
        user.setUpdatedAt(snap.getTimestamp("updated_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
        return user;
    }

    private ExpenseRecord mapExpenseRecord(DocumentSnapshot doc, String fallbackHolder) {
        long ms = lng(doc, "expense_date_millis", System.currentTimeMillis());
        ExpenseRecord r = new ExpenseRecord(
                str(doc, "expense_id", doc.getId()),
                str(doc, "holder_id", fallbackHolder),
                decimal(doc, "amount"),
                str(doc, "category", "Other"),
                str(doc, "payment_method", "E-Wallet"),
                str(doc, "note", ""),
                new Date(ms)
        );
        r.setCreatedAt(doc.getTimestamp("created_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
        r.setUpdatedAt(doc.getTimestamp("updated_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
        return r;
    }

    private List<StudentSubscriptionRequest> mapStudentRequests(@Nullable QuerySnapshot snap) {
        List<StudentSubscriptionRequest> out = new ArrayList<>();
        if (snap != null) {
            for (DocumentSnapshot doc : snap.getDocuments()) {
                StudentSubscriptionRequest r = new StudentSubscriptionRequest();
                r.setRequestId(str(doc, "request_id", doc.getId()));
                r.setHolderId(str(doc, "holder_id", ""));
                r.setApplicantName(str(doc, "applicant_name", ""));
                r.setInstitutionName(str(doc, "institution_name", ""));
                String legacyId = str(doc, "student_id_number", "");
                String matric = str(doc, "matric_id", legacyId);
                r.setMatricId(matric);
                r.setStudentIdNumber(legacyId.isEmpty() ? matric : legacyId);
                r.setStudentEmail(str(doc, "student_email", ""));
                r.setReviewedBy(str(doc, "reviewed_by", ""));
                r.setDocumentKey(str(doc, "document_key", ""));
                r.setProofImageData(str(doc, "proof_image_data", ""));
                r.setReviewReason(str(doc, "review_reason", ""));
                r.setStatus(RequestStatus.fromString(str(doc, "status", "PENDING")));
                r.setSubmittedAt(doc.getTimestamp("submitted_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
                out.add(r);
            }
        }
        return out;
    }

    private FinancialConsultant mapFinancialConsultant(DocumentSnapshot doc) {
        FinancialConsultant fc = new FinancialConsultant(
                str(doc, "consultant_id", doc.getId()),
                str(doc, "user_id", doc.getId()),
                str(doc, "full_name", ""),
                RequestStatus.fromString(str(doc, "approval_status", "PENDING"))
        );
        fc.setApplicationId(str(doc, "application_id", ""));
        fc.setSpecialization(str(doc, "specialization", ""));
        fc.setBio(str(doc, "bio", ""));
        fc.setYearsExperience((int) Math.max(0L, lng(doc, "years_experience", 0L)));
        fc.setLastActiveAt(doc.getTimestamp("last_active_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
        Boolean resignReq = doc.getBoolean("resignation_requested");
        fc.setResignationRequested(resignReq != null && resignReq);
        fc.setResignationReason(str(doc, "resignation_reason", ""));
        fc.setResignationRequestedAt(doc.getTimestamp("resignation_requested_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
        fc.setInactivityNoticeSentAt(doc.getTimestamp("inactivity_notice_sent_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
        fc.setRemovedAt(doc.getTimestamp("removed_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
        fc.setRemovedReason(str(doc, "removed_reason", ""));
        return fc;
    }

    private ConsultantApplication mapConsultantApplication(DocumentSnapshot doc) {
        ConsultantApplication a = new ConsultantApplication();
        a.setApplicationId(str(doc, "application_id", doc.getId()));
        a.setUserId(str(doc, "user_id", doc.getId()));
        a.setReviewedBy(str(doc, "reviewed_by", ""));
        a.setFullName(str(doc, "full_name", ""));
        a.setIdentityNo(str(doc, "identity_no", ""));
        a.setEmail(str(doc, "email", ""));
        a.setPhoneNumber(str(doc, "phone_number", ""));
        a.setPhotoKey(str(doc, "photo_key", ""));
        a.setPhotoData(str(doc, "photo_data", ""));
        a.setIdDocumentKey(str(doc, "id_document_key", ""));
        a.setIdDocumentData(str(doc, "id_document_data", ""));
        String regCat = str(doc, "regulatory_category", str(doc, "license_type", "SC_CMSRL"));
        a.setRegulatoryCategory(RegulatoryCategory.fromRaw(regCat));
        String legacyCred = str(doc, "credential_number", "");
        String licNo = str(doc, "license_no", str(doc, "license_number", legacyCred));
        a.setLicenseNo(licNo);
        a.setLicenseExpiryMillis(lng(doc, "license_expiry_millis", 0L));
        a.setFirmName(str(doc, "firm_name", str(doc, "principal_firm", "")));
        a.setLicenseCertKey(str(doc, "license_cert_key", str(doc, "document_key", "")));
        a.setLicenseCertData(str(doc, "license_cert_data", str(doc, "verification_image_data", "")));
        a.setYearsExperience((int) Math.max(0L, lng(doc, "years_experience", 0L)));
        a.setSpecialization(str(doc, "specialization", ""));
        a.setBio(str(doc, "bio", ""));
        Set<Qualification> quals = new HashSet<>();
        Object rawQuals = doc.get("qualifications");
        if (rawQuals instanceof List<?>) {
            for (Object item : (List<?>) rawQuals) {
                if (item instanceof String && !((String) item).trim().isEmpty()) {
                    quals.add(Qualification.fromRaw((String) item));
                }
            }
        }
        if (quals.isEmpty()) {
            String legacyQ = str(doc, "qualification", "");
            if (!legacyQ.trim().isEmpty()) {
                for (String token : legacyQ.split(",")) {
                    if (!token.trim().isEmpty()) quals.add(Qualification.fromRaw(token));
                }
            }
        }
        a.setQualifications(quals);
        a.setQualificationDocKey(str(doc, "qualification_doc_key", ""));
        a.setQualificationDocData(str(doc, "qualification_doc_data", ""));
        Boolean fp = doc.getBoolean("fit_proper_declared");
        a.setFitProperDeclared(fp != null && fp);
        Boolean ta = doc.getBoolean("terms_accepted");
        a.setTermsAccepted(ta != null && ta);
        Boolean ac = doc.getBoolean("accuracy_confirmed");
        a.setAccuracyConfirmed(ac != null && ac);
        a.setReviewReason(str(doc, "review_reason", ""));
        a.setStatus(RequestStatus.fromString(str(doc, "status", "PENDING")));
        a.setSubmittedAt(doc.getTimestamp("submitted_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
        return a;
    }

    private Consultation mapConsultation(DocumentSnapshot doc) {
        Consultation c = new Consultation(
                str(doc, "consultation_id", doc.getId()),
                str(doc, "holder_id", ""),
                str(doc, "holder_name", ""),
                str(doc, "topic", ""),
                str(doc, "question", "")
        );
        c.setConsultantId(str(doc, "consultant_id", ""));
        c.setConsultantName(str(doc, "consultant_name", ""));
        Set<SharedDataType> shared = new HashSet<>();
        Object rawShared = doc.get("shared_data");
        if (rawShared instanceof List<?>) {
            for (Object item : (List<?>) rawShared) {
                if (item instanceof String) {
                    try { shared.add(SharedDataType.valueOf((String) item)); } catch (IllegalArgumentException ignored) {}
                }
            }
        }
        c.setSharedData(shared);
        c.setSharedDataSummary(str(doc, "shared_data_summary", ""));
        c.setConsentAt(doc.getTimestamp("consent_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
        c.setStatus(ConsultationStatus.fromString(str(doc, "status", "OPEN")));
        c.setCreatedAt(doc.getTimestamp("created_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
        c.setUpdatedAt(doc.getTimestamp("updated_at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
        return c;
    }

    private static String str(DocumentSnapshot d, String key, String fallback) {
        String v = d.getString(key);
        return v != null ? v : fallback;
    }

    private static double dbl(DocumentSnapshot d, String key, double fallback) {
        Object v = d.get(key);
        return (v instanceof Number) ? ((Number) v).doubleValue() : fallback;
    }

    private static long lng(DocumentSnapshot d, String key, long fallback) {
        Object v = d.get(key);
        return (v instanceof Number) ? ((Number) v).longValue() : fallback;
    }

    private static BigDecimal decimal(DocumentSnapshot d, String key) {
        return BigDecimal.valueOf(dbl(d, key, 0.0));
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static class ForecastModelDates {
        static Date firstOfMonth() {
            return new Date(FundFlowFormatters.startOfCurrentMonthMillis());
        }

        static Date endOfMonth() {
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
            return cal.getTime();
        }
    }
}
