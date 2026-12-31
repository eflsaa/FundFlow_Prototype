package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ForecastAiRepository
import com.example.data.ForecastGuidanceResult
import com.example.data.OperationType
import com.example.data.friendlyFirestoreMessage
import com.example.data.handleFirestoreError
import com.example.model.ApplicationDocument
import com.example.model.Budget
import com.example.model.ChatMessage
import com.example.model.ConsultantApplication
import com.example.model.Consultation
import com.example.model.ExpenseForecast
import com.example.model.ExpenseRecord
import com.example.model.FinancialConsultant
import com.example.model.GoalPriority
import com.example.model.Payment
import com.example.model.RequestStatus
import com.example.model.SavingsBalance
import com.example.model.SavingsGoal
import com.example.model.SharedDataType
import com.example.model.StudentSubscriptionRequest
import com.example.model.Subscription
import com.example.model.SubscriptionStatus
import com.example.model.SubscriptionTier
import com.example.model.User
import com.example.repository.FundFlowDatabase
import com.example.service.ForecastModel
import com.example.service.FundFlowFormatters.formatMoney
import com.example.ui.auth.PendingRegistrationStore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.math.BigDecimal
import java.util.Date

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface ForecastUiState {
    data object Idle : ForecastUiState
    data object Loading : ForecastUiState
    data class NeedsIncome(val reason: String) : ForecastUiState
    data class StarterRule(val allocation: ForecastModel.StarterAllocation, val reason: String) : ForecastUiState
    data class LocalForecast(
        val forecastRecord: ExpenseForecast,
        val methodLabel: String,
        val summary: String,
        val savedToCloud: Boolean
    ) : ForecastUiState
    data class Success(val result: ForecastGuidanceResult, val forecastRecord: ExpenseForecast) : ForecastUiState
    data class Error(val message: String) : ForecastUiState
}

/**
 * ViewModel bridging pure Java domain classes, ForecastModel, and FundFlowDatabase into Compose UI.
 */
class FundFlowViewModel(
    private val db: FundFlowDatabase,
    private val forecastAiRepository: ForecastAiRepository
) : ViewModel() {

    private val forecastModel = ForecastModel()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isOfficer = MutableStateFlow(db.isBootstrapOfficer())
    val isOfficer: StateFlow<Boolean> = _isOfficer.asStateFlow()

    private val _forecastState = MutableStateFlow<ForecastUiState>(ForecastUiState.Idle)
    val forecastState: StateFlow<ForecastUiState> = _forecastState.asStateFlow()

    private val _activeConsultationId = MutableStateFlow<String?>(null)
    private var lastAutoSavedSignature: String? = null

    init {
        viewModelScope.launch {
            try {
                db.ensureUserInitialized().await()
                val pending = PendingRegistrationStore.consume()
                if (pending != null) {
                    db.applyPendingRegistrationProfile(
                        pending.username,
                        pending.fullName,
                        pending.phoneNumber,
                        pending.dateOfBirth,
                        pending.gender
                    ).await()
                    _statusMessage.value = "Account profile saved!"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "users")
                _statusMessage.value = e.friendlyFirestoreMessage("Could not initialize profile.")
            }
            try {
                _isOfficer.value = db.checkIsOfficer().await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _isOfficer.value = db.isBootstrapOfficer()
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun <T : Any> observeJava(
        path: String,
        register: (FundFlowDatabase.DataCallback<T>) -> ListenerRegistration
    ): Flow<T> = callbackFlow {
        val reg = try {
            register(object : FundFlowDatabase.DataCallback<T> {
                override fun onData(data: T) {
                    trySend(data)
                }

                override fun onError(error: Exception) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                }
            })
        } catch (e: Exception) {
            close(e)
            return@callbackFlow
        }
        awaitClose { reg.remove() }
    }

    private fun <T> Flow<T>.toUiStateFlow(
        initial: UiState<T> = UiState.Loading,
        fallback: String
    ): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error((fsErr ?: error).friendlyFirestoreMessage(fallback)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val userState: StateFlow<UiState<User?>> =
        observeJava("users") { db.observeUser(it) }
            .map<User, User?> { it }
            .toUiStateFlow(fallback = "Failed to load profile.")

    val savingsBalanceState: StateFlow<UiState<SavingsBalance>> =
        observeJava("savings_balances") { db.observeSavingsBalance(it) }
            .toUiStateFlow(fallback = "Failed to load savings balance.")

    val expenseRecordsState: StateFlow<UiState<List<ExpenseRecord>>> =
        observeJava("expense_records") { db.observeExpenseRecords(it) }
            .toUiStateFlow(fallback = "Failed to load expense records.")

    val budgetsState: StateFlow<UiState<List<Budget>>> =
        observeJava("budgets") { db.observeBudgets(it) }
            .toUiStateFlow(fallback = "Failed to load budgets.")

    val goalsState: StateFlow<UiState<List<SavingsGoal>>> =
        observeJava("savings_goals") { db.observeSavingsGoals(it) }
            .toUiStateFlow(fallback = "Failed to load savings goals.")

    val forecastsState: StateFlow<UiState<List<ExpenseForecast>>> =
        observeJava("expense_forecasts") { db.observeExpenseForecasts(it) }
            .toUiStateFlow(fallback = "Failed to load forecasts.")

    val subscriptionState: StateFlow<UiState<Subscription>> =
        observeJava("subscriptions") { db.observeActiveSubscription(it) }
            .toUiStateFlow(
                initial = UiState.Success(Subscription("", "", SubscriptionTier.FREE, SubscriptionStatus.ACTIVE, Date(), null)),
                fallback = "Failed to load subscription."
            )

    val paymentsState: StateFlow<UiState<List<Payment>>> =
        observeJava("payments") { db.observeMyPayments(it) }
            .toUiStateFlow(fallback = "Failed to load payments.")

    val myStudentRequestsState: StateFlow<UiState<List<StudentSubscriptionRequest>>> =
        observeJava("student_subscription_requests") { db.observeMyStudentRequests(it) }
            .toUiStateFlow(fallback = "Failed to load student requests.")

    val myConsultantAppState: StateFlow<UiState<ConsultantApplication?>> =
        observeJava("consultant_applications") { db.observeMyConsultantApplication(it) }
            .map<ConsultantApplication, ConsultantApplication?> { if (it.userId.isBlank()) null else it }
            .toUiStateFlow(fallback = "Failed to load consultant profile.")

    val myConsultationsState: StateFlow<UiState<List<Consultation>>> =
        observeJava("consultations") { db.observeMyConsultations(it) }
            .toUiStateFlow(fallback = "Failed to load consultations.")

    val approvedConsultantsState: StateFlow<UiState<List<FinancialConsultant>>> =
        observeJava("financial_consultants") { db.observeApprovedConsultantsDirectory(it) }
            .toUiStateFlow(
                initial = UiState.Success(emptyList()),
                fallback = "Failed to load consultants directory."
            )

    val statsState: StateFlow<ForecastModel.HistoricalStats> = combine(
        savingsBalanceState,
        expenseRecordsState,
        budgetsState,
        goalsState
    ) { sbState, expState, bState, gState ->
        val sb = (sbState as? UiState.Success)?.data ?: SavingsBalance("", "", BigDecimal.ZERO)
        val records = (expState as? UiState.Success)?.data.orEmpty()
        val budgets = (bState as? UiState.Success)?.data.orEmpty()
        val goals = (gState as? UiState.Success)?.data.orEmpty()
        forecastModel.computeStats(sb, records, budgets, goals)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        forecastModel.computeStats(SavingsBalance("", "", BigDecimal.ZERO), emptyList(), emptyList(), emptyList())
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val officerStudentQueue: StateFlow<UiState<List<StudentSubscriptionRequest>>> =
        isOfficer.flatMapLatest { off ->
            if (!off) flowOf(emptyList())
            else observeJava("student_subscription_requests") { db.observeAllStudentRequestsForOfficer(it) }
        }.toUiStateFlow(fallback = "Failed to load student verification queue.")

    @OptIn(ExperimentalCoroutinesApi::class)
    val officerConsultantQueue: StateFlow<UiState<List<ConsultantApplication>>> =
        isOfficer.flatMapLatest { off ->
            if (!off) flowOf(emptyList())
            else observeJava("consultant_applications") { db.observeAllConsultantApplicationsForOfficer(it) }
        }.toUiStateFlow(fallback = "Failed to load consultant applications.")

    @OptIn(ExperimentalCoroutinesApi::class)
    val consultantOpenQueue: StateFlow<UiState<List<Consultation>>> =
        myConsultantAppState.flatMapLatest { appState ->
            val app = (appState as? UiState.Success)?.data
            if (app?.status == RequestStatus.APPROVED) observeJava("consultations") { db.observeOpenConsultationsQueue(it) }
            else flowOf(emptyList())
        }.toUiStateFlow(fallback = "Failed to load open consultations.")

    @OptIn(ExperimentalCoroutinesApi::class)
    val consultantAssignedQueue: StateFlow<UiState<List<Consultation>>> =
        myConsultantAppState.flatMapLatest { appState ->
            val app = (appState as? UiState.Success)?.data
            if (app?.status == RequestStatus.APPROVED) observeJava("consultations") { db.observeConsultantAssignedConsultations(it) }
            else flowOf(emptyList())
        }.toUiStateFlow(fallback = "Failed to load assigned consultations.")

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _activeConsultationId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList())
            else observeJava("consultations/$id/chat_messages") { db.observeChatMessages(id, it) }
        }.toUiStateFlow(fallback = "Failed to load messages.")

    fun selectConsultationForChat(id: String?) {
        _activeConsultationId.value = id
    }

    // --- MUTATIONS (all persisted via pure Java FundFlowDatabase) ---
    private fun runMutation(op: OperationType, path: String, successMsg: String?, block: suspend () -> Unit, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                block()
                if (successMsg != null) _statusMessage.value = successMsg
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, op, path)
                _statusMessage.value = e.friendlyFirestoreMessage("Operation failed. Please try again.")
            }
        }
    }

    fun updateProfile(
        name: String,
        username: String? = null,
        phoneNumber: String? = null,
        dateOfBirth: String? = null,
        gender: String? = null,
        currency: String,
        monthlyIncomeTarget: Double
    ) {
        runMutation(OperationType.UPDATE, "users", "Profile updated.", {
            db.updProfile(name, username, phoneNumber, dateOfBirth, gender, currency, monthlyIncomeTarget).await()
        })
    }

    fun updateProfilePhoto(base64Photo: String) {
        runMutation(OperationType.UPDATE, "users", "Profile photo updated.", {
            db.updateProfilePhoto(base64Photo).await()
        })
    }

    fun deleteAccountData(onComplete: () -> Unit) {
        runMutation(OperationType.DELETE, "users", "Your FundFlow account data has been deleted.", {
            db.delAccount().await()
        }, onDone = onComplete)
    }

    fun updateSavingsBalance(amount: Double, onDone: () -> Unit = {}) {
        runMutation(OperationType.WRITE, "current_balances", "Current balance updated.", {
            db.updSavings(BigDecimal.valueOf(amount)).await()
        }, onDone = onDone)
    }

    fun addBalance(amount: Double, onDone: () -> Unit = {}) {
        runMutation(OperationType.UPDATE, "current_balances", "Money added to current balance.", {
            db.addBalance(BigDecimal.valueOf(amount)).await()
        }, onDone = onDone)
    }

    fun saveExpenseRecord(
        existingId: String?,
        amount: Double,
        category: String,
        paymentMethod: String,
        note: String,
        dateMillis: Long,
        onDone: () -> Unit
    ) {
        val isNew = existingId.isNullOrBlank()
        val record = ExpenseRecord(
            existingId.orEmpty(),
            db.currentUserId.orEmpty(),
            BigDecimal.valueOf(amount),
            category,
            paymentMethod,
            note,
            Date(dateMillis)
        )
        runMutation(
            OperationType.WRITE,
            "expense_records",
            if (isNew) "Expense recorded." else "Expense updated.",
            { db.saveExpenseRecord(record, isNew).await() },
            onDone = onDone
        )
    }

    fun deleteExpenseRecord(id: String) {
        runMutation(OperationType.DELETE, "expense_records/$id", "Expense deleted.", {
            db.deleteExpenseRecord(id).await()
        })
    }

    fun saveBudget(existingPlanId: String?, category: String, limitAmount: Double, periodKey: String, onDone: () -> Unit) {
        runMutation(OperationType.WRITE, "budgets", "Budget saved.", {
            db.saveBudget(existingPlanId, category, limitAmount, periodKey).await()
        }, onDone = onDone)
    }

    fun deleteBudget(planId: String) {
        runMutation(OperationType.DELETE, "budgets/$planId", "Budget removed.", {
            db.deleteBudget(planId).await()
        })
    }

    fun saveSavingsGoal(
        existingPlanId: String?,
        title: String,
        targetAmount: Double,
        allocatedSavings: Double,
        targetDateMillis: Long,
        priority: GoalPriority,
        note: String,
        forecastId: String? = null,
        onDone: () -> Unit
    ) {
        runMutation(
            OperationType.WRITE,
            "savings_goals",
            if (existingPlanId == null) "Savings goal created." else "Savings goal updated.",
            { db.saveSavingsGoal(existingPlanId, title, targetAmount, allocatedSavings, targetDateMillis, priority, note, forecastId).await() },
            onDone = onDone
        )
    }

    fun deleteSavingsGoal(planId: String) {
        runMutation(OperationType.DELETE, "savings_goals/$planId", "Savings goal deleted.", {
            db.deleteSavingsGoal(planId).await()
        })
    }

    /**
     * Aligns strictly with UC-04 Activity & Sequence diagrams:
     * When the user opens Financial Plans, automatically evaluate expense history:
     * - [Yes]: run ForecastModel.predict(records), save ExpenseForecast (deduplicated per signature), and display it.
     * - [No]: ask for monthly income (if unset) or apply the 50/30/20 starter rule.
     */
    fun autoEvaluateForecastOnOpen() {
        val expState = expenseRecordsState.value
        if (expState !is UiState.Success) return
        val records = expState.data
        val userIncome = (userState.value as? UiState.Success)?.data?.monthlyIncomeTarget ?: 0.0

        if (!forecastModel.hasEnoughHistory(records)) {
            if (_forecastState.value is ForecastUiState.StarterRule ||
                _forecastState.value is ForecastUiState.NeedsIncome
            ) return
            if (userIncome > 0.0) {
                applyStarterRule503020(userIncome)
            } else {
                _forecastState.value = ForecastUiState.NeedsIncome(
                    reason = "Not enough expense history yet (need at least ${ForecastModel.MIN_RECORDS_FOR_HISTORY_FORECAST} records across ${ForecastModel.MIN_MONTHS_FOR_HISTORY_FORECAST}+ months). Enter your monthly income to generate a 50/30/20 starter budget."
                )
            }
            return
        }

        val currentTotalCents = (records.sumOf { it.amountDouble } * 100).toLong()
        val signature = "${records.size}:$currentTotalCents"
        if (signature == lastAutoSavedSignature &&
            (_forecastState.value is ForecastUiState.LocalForecast || _forecastState.value is ForecastUiState.Success)
        ) {
            return
        }

        val predicted = forecastModel.predict(db.currentUserId.orEmpty(), records)
        val methodLabel = forecastModel.describeMethod(records)
        val summary = "$methodLabel predicted next month's spending at ${predicted.estAmount.toPlainString()} based on ${records.size} expense record(s)."

        // Display immediately while saving to Firestore in the background
        _forecastState.value = ForecastUiState.LocalForecast(
            forecastRecord = predicted,
            methodLabel = methodLabel,
            summary = summary,
            savedToCloud = false
        )
        lastAutoSavedSignature = signature

        viewModelScope.launch {
            try {
                val savedId = db.saveExpenseForecast(predicted, summary).await()
                predicted.forecastId = savedId
                val current = _forecastState.value
                if (current is ForecastUiState.LocalForecast &&
                    current.forecastRecord.predictedDouble == predicted.predictedDouble
                ) {
                    _forecastState.value = current.copy(
                        forecastRecord = predicted,
                        savedToCloud = true
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, "expense_forecasts")
            }
        }
    }

    fun applyStarterRule503020(monthlyIncome: Double) {
        if (monthlyIncome <= 0.0) {
            _forecastState.value = ForecastUiState.NeedsIncome(
                reason = "Enter a monthly income greater than 0 to calculate your 50% Needs / 30% Wants / 20% Savings starter plan."
            )
            return
        }
        val alloc = forecastModel.applyStarterRule503020(BigDecimal.valueOf(monthlyIncome))
        _forecastState.value = ForecastUiState.StarterRule(
            allocation = alloc,
            reason = "Not enough multi-month expense history yet, so FundFlow applied the 50/30/20 starter rule (50% Needs, 30% Wants, 20% Savings)."
        )
    }

    fun generateForecastGuidance(
        goalName: String,
        goalTarget: Double,
        allocatedSavings: Double,
        periodMonths: Int,
        monthlyIncomeForStarter: Double
    ) {
        val records = (expenseRecordsState.value as? UiState.Success)?.data.orEmpty()
        val stats = statsState.value
        val currency = (userState.value as? UiState.Success)?.data?.currency ?: "MYR"
        val budgets = (budgetsState.value as? UiState.Success)?.data.orEmpty()

        // Follow Sequence 4 strictly: check history first; fall back to 50/30/20 starter rule if insufficient
        if (!forecastModel.hasEnoughHistory(records)) {
            val incomeBase = monthlyIncomeForStarter.takeIf { it > 0.0 }
                ?: (userState.value as? UiState.Success)?.data?.monthlyIncomeTarget?.takeIf { it > 0.0 }
                ?: 0.0
            applyStarterRule503020(incomeBase)
            return
        }

        viewModelScope.launch {
            _forecastState.value = ForecastUiState.Loading
            try {
                val predicted = forecastModel.predict(db.currentUserId.orEmpty(), records)
                val result = forecastAiRepository.generateForecastGuidance(
                    stats = stats,
                    currency = currency,
                    goalName = goalName,
                    goalTarget = goalTarget,
                    allocatedSavings = allocatedSavings,
                    periodMonths = periodMonths,
                    budgets = budgets
                )
                val savingTipsText = buildString {
                    if (result.categoryAlerts.isNotEmpty()) {
                        appendLine("Alerts:")
                        result.categoryAlerts.forEach { appendLine("- $it") }
                    }
                    if (result.actionSteps.isNotEmpty()) {
                        appendLine("Tips:")
                        result.actionSteps.forEach { appendLine("- $it") }
                    }
                }.trim()
                val savedId = db.saveExpenseForecast(
                    predicted,
                    result.summary,
                    result.summary,
                    savingTipsText
                ).await()
                predicted.forecastId = savedId
                predicted.aiSummary = result.summary
                predicted.savingTips = savingTipsText
                _forecastState.value = ForecastUiState.Success(result, predicted)
            } catch (e: TimeoutCancellationException) {
                Log.e("ForecastVM", "Forecast timed out", e)
                _forecastState.value = ForecastUiState.Error("Forecast request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ForecastVM", "Forecast failed", e)
                _forecastState.value = ForecastUiState.Error(e.localizedMessage ?: "Unable to generate forecast guidance right now.")
            }
        }
    }

    // --- SUBSCRIPTIONS & PAYMENTS (UC-002) ---
    fun activateSubscription(tier: SubscriptionTier, amount: Double) {
        val msg = when (tier) {
            SubscriptionTier.FREE -> "Switched to Free plan."
            SubscriptionTier.PRO -> "Pro plan activated (Demo payment recorded)."
            SubscriptionTier.STUDENT -> "Student plan activated (Demo payment recorded)."
        }
        runMutation(OperationType.WRITE, "subscriptions", msg, {
            db.activateSubscriptionWithPayment(tier, amount).await()
        })
    }

    fun submitStudentRequest(
        applicantName: String,
        institutionName: String,
        matricId: String,
        studentEmail: String,
        documentKey: String?,
        proofImageData: String?,
        onDone: () -> Unit
    ) {
        runMutation(OperationType.WRITE, "student_subscription_requests", "Student verification submitted for Operations Officer review.", {
            db.submitStudentSubscriptionRequest(applicantName, institutionName, matricId, studentEmail, documentKey, proofImageData).await()
        }, onDone = onDone)
    }

    fun reviewStudentRequest(request: StudentSubscriptionRequest, approve: Boolean, reason: String) {
        runMutation(OperationType.UPDATE, "student_subscription_requests", if (approve) "Student request approved." else "Student request rejected.", {
            db.reviewStudentSubscriptionRequest(request, approve, reason).await()
        })
    }

    // --- CONSULTANT & OFFICER (UC-005) ---
    fun submitConsultantApplication(
        app: ConsultantApplication,
        extraDocuments: List<ApplicationDocument>,
        isResubmission: Boolean,
        onDone: () -> Unit
    ) {
        runMutation(OperationType.WRITE, "consultant_applications", "Consultant application submitted for review.", {
            db.submitConsultantApplication(app, extraDocuments, isResubmission).await()
        }, onDone = onDone)
    }

    fun reviewConsultantApplication(app: ConsultantApplication, approve: Boolean, reason: String) {
        runMutation(OperationType.UPDATE, "consultant_applications", if (approve) "Consultant account activated." else "Application rejected.", {
            db.reviewConsultantApplication(app, approve, reason).await()
        })
    }

    // --- CONSULTATIONS & CHAT (UC-004) ---
    fun buildSharedDataSummary(sharedData: Set<SharedDataType>): String {
        if (sharedData.isEmpty()) return ""
        val currency = (userState.value as? UiState.Success)?.data?.currency ?: "MYR"
        val sb = (savingsBalanceState.value as? UiState.Success)?.data
        val expenses = (expenseRecordsState.value as? UiState.Success)?.data.orEmpty()
        val budgets = (budgetsState.value as? UiState.Success)?.data.orEmpty()
        val goals = (goalsState.value as? UiState.Success)?.data.orEmpty()
        val forecasts = (forecastsState.value as? UiState.Success)?.data.orEmpty()
        val lines = mutableListOf<String>()

        if (SharedDataType.CURRENT_BALANCE in sharedData) {
            lines.add("Current Balance: ${formatMoney(sb?.balance?.toDouble() ?: 0.0, currency)}")
        }
        if (SharedDataType.EXPENSE_RECORDS in sharedData) {
            val totalExp = expenses.sumOf { it.amountDouble }
            lines.add("Expenses (${expenses.size} records): ${formatMoney(totalExp, currency)} total")
        }
        if (SharedDataType.FINANCIAL_PLANS in sharedData) {
            lines.add("Financial Plans: ${budgets.size} budget(s), ${goals.size} savings goal(s)")
        }
        if (SharedDataType.BUDGETS in sharedData) {
            if (budgets.isEmpty()) lines.add("Budgets: none configured")
            else budgets.take(4).forEach { b ->
                lines.add("Budget [${b.category}]: ${formatMoney(b.limitDouble, currency)} (${b.periodKey})")
            }
        }
        if (SharedDataType.SAVINGS_GOALS in sharedData) {
            if (goals.isEmpty()) lines.add("Savings Goals: none configured")
            else goals.take(4).forEach { g ->
                lines.add("Goal [${g.title}]: ${formatMoney(g.allocatedDouble, currency)} / ${formatMoney(g.targetDouble, currency)}")
            }
        }
        if (SharedDataType.EXPENSE_FORECASTS in sharedData) {
            val latest = forecasts.firstOrNull()
            if (latest == null) lines.add("Expense Forecast: none generated yet")
            else lines.add("Latest Forecast: ${formatMoney(latest.predictedDouble, currency)} predicted next month")
        }
        return lines.joinToString("\n")
    }

    fun createConsultationRequest(
        holderName: String,
        topic: String,
        question: String,
        sharedData: Set<SharedDataType> = emptySet(),
        onDone: () -> Unit
    ) {
        val summary = buildSharedDataSummary(sharedData)
        runMutation(OperationType.CREATE, "consultations", "Consultation request sent to consultants.", {
            db.createConsultationRequest(holderName, topic, question, sharedData, summary).await()
        }, onDone = onDone)
    }

    fun respondToConsultation(consultationId: String, consultantName: String, accept: Boolean) {
        runMutation(OperationType.UPDATE, "consultations/$consultationId", if (accept) "Consultation accepted. Chat is open." else "Request declined.", {
            db.respondToConsultation(consultationId, consultantName, accept).await()
        })
    }

    fun closeConsultation(consultationId: String) {
        runMutation(OperationType.UPDATE, "consultations/$consultationId", "Consultation session closed.", {
            db.closeConsultation(consultationId).await()
        })
    }

    fun sendChatMessage(consultation: Consultation, senderName: String, content: String, onDone: () -> Unit) {
        runMutation(OperationType.CREATE, "chat_messages", null, {
            db.sendChatMessage(consultation, senderName, content).await()
        }, onDone = onDone)
    }
}
