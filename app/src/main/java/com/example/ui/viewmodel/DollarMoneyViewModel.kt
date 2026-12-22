package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DollarMoneyDatabase
import com.example.data.local.SessionPreferences
import com.example.data.local.dao.EnrollmentWithDetails
import com.example.data.local.dao.WithdrawalWithMember
import com.example.data.local.entity.BankAccountEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.EnrollmentEntity
import com.example.data.local.entity.LessonEntity
import com.example.data.local.entity.LessonProgressEntity
import com.example.data.local.entity.ReferralLevelEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletTransactionEntity
import com.example.data.local.entity.WithdrawalRequestEntity
import com.example.data.remote.BroadcastUpdateItem
import com.example.data.remote.CloudSyncRepository
import com.example.data.remote.isVerifiedAdminGoogleUser
import com.example.data.repository.AuthResult
import com.example.data.repository.DollarMoneyRepository
import com.example.data.repository.PurchaseResult
import com.example.data.repository.ResetLookupResult
import com.example.data.repository.WithdrawalResult
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthRoleTab {
    MEMBER,
    ADMIN
}

enum class AuthFormMode {
    LOGIN,
    REGISTER
}

enum class MemberNavTab {
    EXPLORE,
    MY_COURSES,
    TEAM,
    WALLET,
    PROFILE
}

sealed interface AppDestination {
    data object Auth : AppDestination
    data object MemberHome : AppDestination
    data object AdminDashboard : AppDestination
    data class CourseDetail(val courseId: String) : AppDestination
    data class LessonReader(val courseId: String, val lessonId: Long) : AppDestination
}

data class ForgotPasswordUiState(
    val isOpen: Boolean = false,
    val step: Int = 1,
    val identifierInput: String = "",
    val targetUserId: Long? = null,
    val accountName: String = "",
    val maskedContact: String = "",
    val generatedCode: String = "",
    val codeInput: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val errorMessage: String? = null
)

data class AuthFormState(
    val roleTab: AuthRoleTab = AuthRoleTab.MEMBER,
    val formMode: AuthFormMode = AuthFormMode.LOGIN,
    val fullName: String = "",
    val emailOrMobile: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val referralInput: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

data class WithdrawalFormState(
    val isSheetOpen: Boolean = false,
    val bankingName: String = "",
    val accountNumber: String = "",
    val ifscCode: String = "",
    val amountText: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

data class AppDataSnapshot(
    val isReady: Boolean = false,
    val currentUser: UserEntity? = null,
    val hasAdminAccount: Boolean = false,
    val courses: List<CourseEntity> = emptyList(),
    val lessons: List<LessonEntity> = emptyList(),
    val enrollments: List<EnrollmentEntity> = emptyList(),
    val walletTransactions: List<WalletTransactionEntity> = emptyList(),
    val savedBankAccount: BankAccountEntity? = null,
    val withdrawals: List<WithdrawalRequestEntity> = emptyList(),
    val completedLessonIds: Set<Long> = emptySet(),
    val allMembers: List<UserEntity> = emptyList(),
    val allEnrollmentsWithDetails: List<EnrollmentWithDetails> = emptyList(),
    val allWithdrawalsWithMembers: List<WithdrawalWithMember> = emptyList(),
    val allWalletTransactions: List<WalletTransactionEntity> = emptyList(),
    val referralLevels: List<ReferralLevelEntity> = emptyList(),
    val directReferralBonusInr: Int = SessionPreferences.DEFAULT_DIRECT_REFERRAL_BONUS_INR,
    val fundedMemberIds: Set<Long> = emptySet(),
    val broadcastUpdates: List<BroadcastUpdateItem> = emptyList(),
    val cloudSyncError: String? = null
) {
    val totalEarnedInr: Int
        get() = walletTransactions.sumOf { it.amountInr }

    val reservedWithdrawalsInr: Int
        get() = withdrawals
            .filter { it.status != DollarMoneyRepository.WITHDRAWAL_REJECTED }
            .sumOf { it.amountInr }

    val walletBalanceInr: Int
        get() = (totalEarnedInr - reservedWithdrawalsInr).coerceAtLeast(0)

    val dailyIncentiveTotalInr: Int
        get() = enrollments
            .filter { it.status == DollarMoneyRepository.ENROLLMENT_APPROVED }
            .sumOf { it.dailyIncentiveInr }
}

@OptIn(ExperimentalCoroutinesApi::class)
class DollarMoneyViewModel @JvmOverloads constructor(
    application: Application,
    private val currentUserId: String = ""
) : AndroidViewModel(application) {

    companion object {
        fun factory(application: Application, currentUserId: String): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    DollarMoneyViewModel(application = application, currentUserId = currentUserId)
                }
            }
    }

    private val database = DollarMoneyDatabase.getInstance(application)
    private val sessionPreferences = SessionPreferences(application)
    private val cloudSync: CloudSyncRepository? = if (currentUserId.isNotBlank()) {
        CloudSyncRepository(
            context = application,
            userDao = database.userDao(),
            courseDao = database.courseDao(),
            enrollmentDao = database.enrollmentDao(),
            referralDao = database.referralDao(),
            sessionPreferences = sessionPreferences
        )
    } else {
        null
    }

    private val repository = DollarMoneyRepository(
        userDao = database.userDao(),
        courseDao = database.courseDao(),
        enrollmentDao = database.enrollmentDao(),
        referralDao = database.referralDao(),
        sessionPreferences = sessionPreferences,
        cloudSync = cloudSync
    )

    private val _isSeeded = MutableStateFlow(false)
    private val _cloudSyncError = MutableStateFlow<String?>(null)
    private val _isAdminCloudStreamsEnabled = MutableStateFlow(false)
    private val _authForm = MutableStateFlow(AuthFormState())
    val authForm: StateFlow<AuthFormState> = _authForm.asStateFlow()

    private val _forgotPassword = MutableStateFlow(ForgotPasswordUiState())
    val forgotPassword: StateFlow<ForgotPasswordUiState> = _forgotPassword.asStateFlow()

    private val _withdrawalForm = MutableStateFlow(WithdrawalFormState())
    val withdrawalForm: StateFlow<WithdrawalFormState> = _withdrawalForm.asStateFlow()

    private val _memberTab = MutableStateFlow(MemberNavTab.EXPLORE)
    val memberTab: StateFlow<MemberNavTab> = _memberTab.asStateFlow()

    private val _subScreen = MutableStateFlow<AppDestination?>(null)
    val subScreen: StateFlow<AppDestination?> = _subScreen.asStateFlow()

    private val _checkoutCourse = MutableStateFlow<CourseEntity?>(null)
    val checkoutCourse: StateFlow<CourseEntity?> = _checkoutCourse.asStateFlow()

    private val _lastPurchaseReceipt = MutableStateFlow<EnrollmentEntity?>(null)
    val lastPurchaseReceipt: StateFlow<EnrollmentEntity?> = _lastPurchaseReceipt.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val cloudAdminLockedFlow: StateFlow<Boolean> = if (cloudSync != null && currentUserId.isNotBlank()) {
        cloudSync.observeAdminLock(currentUserId)
            .catch { error ->
                val fsErr = unwrapFirestoreException(error)
                if (fsErr == null && error is CancellationException) throw error
                _cloudSyncError.value = fsErr?.localizedMessage ?: error.localizedMessage
                emit(false)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = false
            )
    } else {
        MutableStateFlow(false)
    }

    private val broadcastUpdatesFlow: StateFlow<List<BroadcastUpdateItem>> = if (cloudSync != null && currentUserId.isNotBlank()) {
        cloudSync.observeBroadcastUpdates(currentUserId)
            .catch { error ->
                val fsErr = unwrapFirestoreException(error)
                if (fsErr == null && error is CancellationException) throw error
                _cloudSyncError.value = fsErr?.localizedMessage ?: error.localizedMessage
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )
    } else {
        MutableStateFlow(emptyList())
    }

    private val baseDataFlow = combine(
        _isSeeded,
        repository.currentUser,
        combine(repository.hasAdminAccount, cloudAdminLockedFlow) { local, cloud -> local || cloud },
        repository.allCourses,
        repository.allLessons
    ) { seeded, user, hasAdmin, courses, lessons ->
        AppDataSnapshot(
            isReady = seeded,
            currentUser = user,
            hasAdminAccount = hasAdmin,
            courses = courses,
            lessons = lessons
        )
    }

    private val memberWalletFlow = combine(
        repository.currentUserEnrollments,
        repository.currentUserWalletTransactions,
        repository.currentUserBankAccount,
        repository.currentUserWithdrawals,
        repository.currentUserProgress
    ) { enrollments, walletTx, bank, withdrawals, progress ->
        MemberWalletBundle(enrollments, walletTx, bank, withdrawals, progress)
    }

    private val adminOverviewFlow = combine(
        repository.allMembers,
        repository.allEnrollmentsWithDetails,
        repository.allWithdrawalsWithMembers,
        repository.allWalletTransactions
    ) { members, allDetails, allWithdrawals, allWalletTx ->
        AdminOverviewBundle(members, allDetails, allWithdrawals, allWalletTx)
    }

    private val referralOverviewFlow = combine(
        repository.allReferralLevels,
        repository.directReferralBonusInr,
        repository.fundedMemberIds
    ) { levels, bonus, fundedIds ->
        ReferralOverviewBundle(levels, bonus, fundedIds.toSet())
    }

    private val cloudMetaFlow = combine(
        broadcastUpdatesFlow,
        _cloudSyncError
    ) { updates, syncErr ->
        updates to syncErr
    }

    val appData: StateFlow<AppDataSnapshot> = combine(
        baseDataFlow,
        memberWalletFlow,
        adminOverviewFlow,
        referralOverviewFlow,
        cloudMetaFlow
    ) { base, wallet, admin, referral, cloudMeta ->
        base.copy(
            enrollments = wallet.enrollments,
            walletTransactions = wallet.walletTransactions,
            savedBankAccount = wallet.savedBankAccount,
            withdrawals = wallet.withdrawals,
            completedLessonIds = wallet.progress.map { it.lessonId }.toSet(),
            allMembers = admin.members,
            allEnrollmentsWithDetails = admin.allDetails,
            allWithdrawalsWithMembers = admin.allWithdrawals,
            allWalletTransactions = admin.allWalletTransactions,
            referralLevels = referral.levels,
            directReferralBonusInr = referral.directBonusInr,
            fundedMemberIds = referral.fundedMemberIds,
            broadcastUpdates = cloudMeta.first,
            cloudSyncError = cloudMeta.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AppDataSnapshot()
    )

    init {
        viewModelScope.launch {
            repository.ensureCoursesSeeded()
            _isSeeded.value = true
        }

        if (cloudSync != null && currentUserId.isNotBlank()) {
            startCloudRealtimeSync(cloudSync, currentUserId)
        }

        viewModelScope.launch {
            repository.currentUser
                .map { if (it?.role == DollarMoneyRepository.ROLE_MEMBER) it.id else null }
                .distinctUntilChanged()
                .collect { memberId ->
                    if (memberId != null) {
                        repository.syncMemberWalletIncentives(memberId)
                    }
                }
        }

        viewModelScope.launch {
            combine(
                repository.currentUser,
                repository.allMembers,
                repository.fundedMemberIds
            ) { user, _, fundedIds ->
                if (user?.role == DollarMoneyRepository.ROLE_MEMBER) {
                    user.id to fundedIds.toSet()
                } else {
                    null
                }
            }
                .distinctUntilChanged()
                .collect { pair ->
                    if (pair != null) {
                        repository.claimReferralAndLevelRewardsForMember(pair.first, pair.second)
                    }
                }
        }
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    private fun Flow<Unit>.guardCloudSync(streamName: String): Flow<Unit> {
        return catch { error ->
            val fsErr = unwrapFirestoreException(error)
            if (fsErr == null && error is CancellationException) throw error
            _cloudSyncError.value = fsErr?.localizedMessage ?: "Sync paused ($streamName)"
        }
    }

    private fun startCloudRealtimeSync(sync: CloudSyncRepository, uid: String) {
        merge(
            sync.observeCatalogCoursesSync(uid).guardCloudSync("courses"),
            sync.observeCatalogLessonsSync(uid).guardCloudSync("lessons"),
            sync.observeReferralLevelsSync(uid).guardCloudSync("levels"),
            sync.observeReferralSettingsSync(uid).guardCloudSync("referral_settings"),
            sync.observeMemberDirectorySync(uid).guardCloudSync("member_directory"),
            sync.observeOwnUserProfileSync(uid).guardCloudSync("user_profile"),
            sync.observeOwnEnrollmentsSync(uid).guardCloudSync("enrollments"),
            sync.observeOwnWalletSync(uid).guardCloudSync("wallet"),
            sync.observeOwnBankAccountSync(uid).guardCloudSync("bank"),
            sync.observeOwnWithdrawalsSync(uid).guardCloudSync("withdrawals")
        ).launchIn(viewModelScope)

        viewModelScope.launch {
            val isVerifiedAdmin = isVerifiedAdminGoogleUser(Firebase.auth.currentUser) ||
                sync.checkIsCloudAdmin(uid)
            if (isVerifiedAdmin) {
                _isAdminCloudStreamsEnabled.value = true
                sync.bootstrapDefaultCatalogIfNeeded()
            }
            repository.currentUser
                .map { it?.role == DollarMoneyRepository.ROLE_ADMIN }
                .distinctUntilChanged()
                .collect { isLocalAdmin ->
                    if (isLocalAdmin && !_isAdminCloudStreamsEnabled.value) {
                        if (isVerifiedAdminGoogleUser(Firebase.auth.currentUser) ||
                            sync.checkIsCloudAdmin(uid)
                        ) {
                            _isAdminCloudStreamsEnabled.value = true
                            sync.bootstrapDefaultCatalogIfNeeded()
                        }
                    }
                }
        }

        _isAdminCloudStreamsEnabled
            .flatMapLatest { enabled ->
                if (!enabled) {
                    flowOf(Unit)
                } else {
                    merge(
                        sync.observeAdminAllUsersSync(uid).guardCloudSync("admin_users"),
                        sync.observeAdminAllEnrollmentsSync(uid).guardCloudSync("admin_enrollments"),
                        sync.observeAdminAllWalletTxSync(uid).guardCloudSync("admin_wallet"),
                        sync.observeAdminAllWithdrawalsSync(uid).guardCloudSync("admin_withdrawals")
                    )
                }
            }
            .launchIn(viewModelScope)

        var seenIds = emptySet<String>()
        var initialBatchProcessed = false
        broadcastUpdatesFlow
            .onEach { updates ->
                if (!initialBatchProcessed) {
                    seenIds = updates.map { it.id }.toSet()
                    initialBatchProcessed = true
                } else if (updates.isNotEmpty()) {
                    val newest = updates.firstOrNull { !seenIds.contains(it.id) }
                    seenIds = updates.map { it.id }.toSet()
                    if (newest != null && _snackbarMessage.value == null) {
                        _snackbarMessage.value = "Live Update: ${newest.title}"
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun selectRoleTab(roleTab: AuthRoleTab) {
        _authForm.update { state ->
            val nextMode = if (roleTab == AuthRoleTab.ADMIN && appData.value.hasAdminAccount) {
                AuthFormMode.LOGIN
            } else {
                state.formMode
            }
            state.copy(
                roleTab = roleTab,
                formMode = nextMode,
                errorMessage = null,
                infoMessage = null
            )
        }
    }

    fun selectAuthMode(mode: AuthFormMode) {
        if (_authForm.value.roleTab == AuthRoleTab.ADMIN &&
            mode == AuthFormMode.REGISTER &&
            appData.value.hasAdminAccount
        ) {
            _authForm.update {
                it.copy(
                    formMode = AuthFormMode.LOGIN,
                    errorMessage = "Admin ID is permanently locked. Only one Admin account can ever be created."
                )
            }
            return
        }
        _authForm.update { it.copy(formMode = mode, errorMessage = null, infoMessage = null) }
    }

    fun updateFullName(value: String) {
        _authForm.update { it.copy(fullName = value, errorMessage = null) }
    }

    fun updateEmailOrMobile(value: String) {
        _authForm.update { it.copy(emailOrMobile = value, errorMessage = null) }
    }

    fun updatePassword(value: String) {
        _authForm.update { it.copy(password = value, errorMessage = null) }
    }

    fun updateConfirmPassword(value: String) {
        _authForm.update { it.copy(confirmPassword = value, errorMessage = null) }
    }

    fun updateReferralInput(value: String) {
        _authForm.update { it.copy(referralInput = value, errorMessage = null) }
    }

    fun prefillReferralFromDeepLink(rawRef: String) {
        val clean = rawRef.trim()
        if (clean.isEmpty()) return
        _authForm.update {
            it.copy(
                roleTab = AuthRoleTab.MEMBER,
                formMode = AuthFormMode.REGISTER,
                referralInput = clean,
                errorMessage = null
            )
        }
    }

    fun submitAuth() {
        val state = _authForm.value
        if (state.isSubmitting) return

        viewModelScope.launch {
            _authForm.update { it.copy(isSubmitting = true, errorMessage = null, infoMessage = null) }
            val effectiveMode = if (state.roleTab == AuthRoleTab.ADMIN && appData.value.hasAdminAccount) {
                AuthFormMode.LOGIN
            } else {
                state.formMode
            }
            val result: AuthResult = when {
                state.roleTab == AuthRoleTab.MEMBER && effectiveMode == AuthFormMode.LOGIN -> {
                    repository.login(
                        emailOrMobile = state.emailOrMobile,
                        password = state.password,
                        expectedRole = DollarMoneyRepository.ROLE_MEMBER
                    )
                }
                state.roleTab == AuthRoleTab.MEMBER && effectiveMode == AuthFormMode.REGISTER -> {
                    if (state.password != state.confirmPassword) {
                        AuthResult.Error("Passwords do not match. Please enter the same password.")
                    } else {
                        repository.registerMember(
                            fullName = state.fullName,
                            emailOrMobile = state.emailOrMobile,
                            password = state.password,
                            referralCodeInput = state.referralInput
                        )
                    }
                }
                state.roleTab == AuthRoleTab.ADMIN && effectiveMode == AuthFormMode.LOGIN -> {
                    repository.login(
                        emailOrMobile = state.emailOrMobile,
                        password = state.password,
                        expectedRole = DollarMoneyRepository.ROLE_ADMIN
                    )
                }
                else -> {
                    if (state.password != state.confirmPassword) {
                        AuthResult.Error("Admin passwords do not match.")
                    } else {
                        repository.registerAdminOnce(
                            fullName = state.fullName,
                            emailOrMobile = state.emailOrMobile,
                            password = state.password,
                            cloudAdminLocked = cloudAdminLockedFlow.value
                        )
                    }
                }
            }

            when (result) {
                is AuthResult.Success -> {
                    _authForm.value = AuthFormState()
                    _subScreen.value = null
                    _memberTab.value = MemberNavTab.EXPLORE
                }
                is AuthResult.Error -> {
                    _authForm.update {
                        it.copy(isSubmitting = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun openForgotPassword() {
        _forgotPassword.value = ForgotPasswordUiState(
            isOpen = true,
            identifierInput = _authForm.value.emailOrMobile
        )
    }

    fun closeForgotPassword() {
        _forgotPassword.value = ForgotPasswordUiState(isOpen = false)
    }

    fun updateForgotIdentifier(value: String) {
        _forgotPassword.update { it.copy(identifierInput = value, errorMessage = null) }
    }

    fun updateForgotCode(value: String) {
        _forgotPassword.update { it.copy(codeInput = value, errorMessage = null) }
    }

    fun updateForgotNewPassword(value: String) {
        _forgotPassword.update { it.copy(newPassword = value, errorMessage = null) }
    }

    fun updateForgotConfirmPassword(value: String) {
        _forgotPassword.update { it.copy(confirmPassword = value, errorMessage = null) }
    }

    fun lookupAccountForReset() {
        val identifier = _forgotPassword.value.identifierInput
        viewModelScope.launch {
            when (val res = repository.initiateForgotPassword(identifier)) {
                is ResetLookupResult.CodeGenerated -> {
                    _forgotPassword.update {
                        it.copy(
                            step = 2,
                            targetUserId = res.userId,
                            accountName = res.accountName,
                            maskedContact = res.maskedContact,
                            generatedCode = res.verificationCode,
                            errorMessage = null
                        )
                    }
                }
                is ResetLookupResult.Error -> {
                    _forgotPassword.update { it.copy(errorMessage = res.message) }
                }
            }
        }
    }

    fun confirmPasswordReset() {
        val state = _forgotPassword.value
        val userId = state.targetUserId ?: return

        if (state.codeInput.trim() != state.generatedCode) {
            _forgotPassword.update {
                it.copy(errorMessage = "Invalid verification code. Enter the 6-digit code shown above.")
            }
            return
        }
        if (state.newPassword != state.confirmPassword) {
            _forgotPassword.update {
                it.copy(errorMessage = "New passwords do not match.")
            }
            return
        }

        viewModelScope.launch {
            val err = repository.resetPassword(userId, state.newPassword)
            if (err != null) {
                _forgotPassword.update { it.copy(errorMessage = err) }
            } else {
                _forgotPassword.value = ForgotPasswordUiState(isOpen = false)
                _authForm.update {
                    it.copy(
                        formMode = AuthFormMode.LOGIN,
                        password = "",
                        confirmPassword = "",
                        errorMessage = null,
                        infoMessage = "Password updated successfully! Please log in with your new password."
                    )
                }
            }
        }
    }

    fun openWithdrawPanel() {
        val saved = appData.value.savedBankAccount
        val balance = appData.value.walletBalanceInr
        _withdrawalForm.value = WithdrawalFormState(
            isSheetOpen = true,
            bankingName = saved?.bankingName ?: "",
            accountNumber = saved?.accountNumber ?: "",
            ifscCode = saved?.ifscCode ?: "",
            amountText = if (balance > 0) balance.toString() else ""
        )
    }

    fun closeWithdrawPanel() {
        _withdrawalForm.update { it.copy(isSheetOpen = false, errorMessage = null) }
    }

    fun updateWithdrawBankingName(value: String) {
        _withdrawalForm.update { it.copy(bankingName = value, errorMessage = null) }
    }

    fun updateWithdrawAccountNumber(value: String) {
        _withdrawalForm.update {
            it.copy(accountNumber = value.filter { ch -> ch.isDigit() }, errorMessage = null)
        }
    }

    fun updateWithdrawIfsc(value: String) {
        _withdrawalForm.update {
            it.copy(
                ifscCode = value.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(11),
                errorMessage = null
            )
        }
    }

    fun updateWithdrawAmount(value: String) {
        _withdrawalForm.update {
            it.copy(amountText = value.filter { ch -> ch.isDigit() }, errorMessage = null)
        }
    }

    fun saveBankDetailsOnly(
        bankingName: String,
        accountNumber: String,
        ifscCode: String,
        onResult: (String?) -> Unit
    ) {
        val user = appData.value.currentUser ?: return
        viewModelScope.launch {
            val err = repository.saveBankDetails(
                userId = user.id,
                bankingName = bankingName,
                accountNumber = accountNumber,
                ifscCode = ifscCode
            )
            if (err == null) {
                _snackbarMessage.value = "Bank account details saved!"
            }
            onResult(err)
        }
    }

    fun submitWithdrawalRequest() {
        val user = appData.value.currentUser ?: return
        val form = _withdrawalForm.value
        if (form.isSubmitting) return

        val amount = form.amountText.toIntOrNull() ?: 0
        viewModelScope.launch {
            _withdrawalForm.update { it.copy(isSubmitting = true, errorMessage = null) }
            when (val res = repository.submitWithdrawal(
                userId = user.id,
                bankingName = form.bankingName,
                accountNumber = form.accountNumber,
                ifscCode = form.ifscCode,
                amountInr = amount
            )) {
                is WithdrawalResult.Success -> {
                    _withdrawalForm.value = WithdrawalFormState(isSheetOpen = false)
                    _snackbarMessage.value =
                        "Withdrawal request of ₹${res.request.amountInr} submitted (Ref: ${res.request.referenceId})!"
                }
                is WithdrawalResult.Error -> {
                    _withdrawalForm.update {
                        it.copy(isSubmitting = false, errorMessage = res.message)
                    }
                }
            }
        }
    }

    fun processAdminWithdrawal(withdrawalId: Long, approve: Boolean) {
        viewModelScope.launch {
            repository.processWithdrawalStatus(withdrawalId, approve)
            _snackbarMessage.value = if (approve) {
                "Withdrawal marked as Approved & Paid!"
            } else {
                "Withdrawal rejected & balance refunded to Member Wallet."
            }
        }
    }

    fun selectMemberTab(tab: MemberNavTab) {
        _memberTab.value = tab
    }

    fun openCourseDetail(courseId: String) {
        _subScreen.value = AppDestination.CourseDetail(courseId)
    }

    fun openLessonReader(courseId: String, lessonId: Long) {
        _subScreen.value = AppDestination.LessonReader(courseId, lessonId)
    }

    fun navigateBack() {
        when (val current = _subScreen.value) {
            is AppDestination.LessonReader -> {
                _subScreen.value = AppDestination.CourseDetail(current.courseId)
            }
            is AppDestination.CourseDetail -> {
                _subScreen.value = null
            }
            else -> {
                _subScreen.value = null
            }
        }
    }

    fun openCheckout(course: CourseEntity) {
        _checkoutCourse.value = course
    }

    fun dismissCheckout() {
        _checkoutCourse.value = null
    }

    fun dismissPurchaseReceipt() {
        _lastPurchaseReceipt.value = null
    }

    fun confirmCoursePurchase(
        course: CourseEntity,
        paymentMethod: String,
        utrNumber: String,
        onError: (String) -> Unit = {}
    ) {
        val user = appData.value.currentUser ?: return
        viewModelScope.launch {
            when (val res = repository.purchaseCourse(user.id, course, paymentMethod, utrNumber)) {
                is PurchaseResult.Success -> {
                    _checkoutCourse.value = null
                    _lastPurchaseReceipt.value = res.enrollment
                    _snackbarMessage.value = if (res.enrollment.status == DollarMoneyRepository.ENROLLMENT_APPROVED) {
                        "${course.titleEnglish} is already unlocked!"
                    } else {
                        "Course Fund Deposit request sent! Admin approval ke baad course open hoga."
                    }
                }
                is PurchaseResult.Error -> {
                    onError(res.message)
                }
            }
        }
    }

    fun refreshWalletIncentives() {
        val user = appData.value.currentUser ?: return
        viewModelScope.launch {
            val credited = repository.syncMemberWalletIncentives(user.id)
            _snackbarMessage.value = if (credited > 0) {
                "₹$credited daily return incentive credited to your Wallet!"
            } else {
                "Wallet is up to date for today!"
            }
        }
    }

    fun toggleLessonComplete(courseId: String, lessonId: Long, currentlyCompleted: Boolean) {
        val user = appData.value.currentUser ?: return
        viewModelScope.launch {
            repository.toggleLessonProgress(
                userId = user.id,
                courseId = courseId,
                lessonId = lessonId,
                markComplete = !currentlyCompleted
            )
        }
    }

    fun addAdminLesson(
        courseId: String,
        titleHindi: String,
        durationMinutes: Int,
        summaryHindi: String,
        contentHindi: String,
        actionTaskHindi: String,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val err = repository.addHindiLesson(
                courseId = courseId,
                titleHindi = titleHindi,
                durationMinutes = durationMinutes,
                summaryHindi = summaryHindi,
                contentHindi = contentHindi,
                actionTaskHindi = actionTaskHindi
            )
            if (err == null) {
                _snackbarMessage.value = "New Hindi lesson added successfully!"
            }
            onResult(err)
        }
    }

    fun updateAdminLesson(
        lessonId: Long,
        titleHindi: String,
        durationMinutes: Int,
        summaryHindi: String,
        contentHindi: String,
        actionTaskHindi: String,
        isFreePreview: Boolean,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val err = repository.adminUpdateLesson(
                lessonId = lessonId,
                titleHindi = titleHindi,
                durationMinutes = durationMinutes,
                summaryHindi = summaryHindi,
                contentHindi = contentHindi,
                actionTaskHindi = actionTaskHindi,
                isFreePreview = isFreePreview
            )
            if (err == null) {
                _snackbarMessage.value = "Lesson updated successfully!"
            }
            onResult(err)
        }
    }

    fun deleteAdminLesson(lessonId: Long) {
        viewModelScope.launch {
            repository.adminDeleteLesson(lessonId)
            _snackbarMessage.value = "Lesson deleted."
        }
    }

    fun createAdminCourse(
        titleEnglish: String,
        titleHindi: String,
        subtitleHindi: String,
        priceInr: Int,
        dailyIncentiveInr: Int,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val err = repository.adminCreateCourse(
                titleEnglish = titleEnglish,
                titleHindi = titleHindi,
                subtitleHindi = subtitleHindi,
                priceInr = priceInr,
                dailyIncentiveInr = dailyIncentiveInr
            )
            if (err == null) {
                _snackbarMessage.value = "New course created!"
            }
            onResult(err)
        }
    }

    fun updateAdminCourse(
        courseId: String,
        titleEnglish: String,
        titleHindi: String,
        subtitleHindi: String,
        priceInr: Int,
        dailyIncentiveInr: Int,
        applyToExistingEnrollments: Boolean,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val err = repository.adminUpdateCourse(
                courseId = courseId,
                titleEnglish = titleEnglish,
                titleHindi = titleHindi,
                subtitleHindi = subtitleHindi,
                priceInr = priceInr,
                dailyIncentiveInr = dailyIncentiveInr,
                applyIncentiveToExistingEnrollments = applyToExistingEnrollments
            )
            if (err == null) {
                _snackbarMessage.value = "Course price & daily incentive updated!"
            }
            onResult(err)
        }
    }

    fun deleteAdminCourse(courseId: String) {
        viewModelScope.launch {
            repository.adminDeleteCourse(courseId)
            _snackbarMessage.value = "Course deleted."
        }
    }

    fun updateAdminMember(
        userId: Long,
        fullName: String,
        emailOrMobile: String,
        newPasswordOptional: String,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val err = repository.adminUpdateMember(
                userId = userId,
                fullName = fullName,
                emailOrMobile = emailOrMobile,
                newPasswordOptional = newPasswordOptional
            )
            if (err == null) {
                _snackbarMessage.value = "Member details updated!"
            }
            onResult(err)
        }
    }

    fun deleteAdminMember(userId: Long) {
        viewModelScope.launch {
            val err = repository.adminDeleteMember(userId)
            _snackbarMessage.value = err ?: "Member account deleted."
        }
    }

    fun adjustMemberWalletIncentive(
        userId: Long,
        amountDeltaInr: Int,
        reasonNote: String,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val err = repository.adminAdjustMemberWalletIncentive(
                userId = userId,
                amountDeltaInr = amountDeltaInr,
                reasonNote = reasonNote
            )
            if (err == null) {
                _snackbarMessage.value = if (amountDeltaInr > 0) {
                    "+₹$amountDeltaInr incentive added to member wallet!"
                } else {
                    "₹${-amountDeltaInr} deducted from member wallet!"
                }
            }
            onResult(err)
        }
    }

    fun grantAdminCourseEnrollment(
        userId: Long,
        course: CourseEntity,
        amountPaidInr: Int,
        dailyIncentiveInr: Int,
        paymentMethod: String,
        utrNumber: String,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val err = repository.adminGrantCourseEnrollment(
                userId = userId,
                course = course,
                amountPaidInr = amountPaidInr,
                dailyIncentiveInr = dailyIncentiveInr,
                paymentMethod = paymentMethod,
                utrNumber = utrNumber
            )
            if (err == null) {
                _snackbarMessage.value = "Course payment approved & unlocked for member!"
            }
            onResult(err)
        }
    }

    fun processAdminEnrollment(enrollmentId: Long, approve: Boolean) {
        viewModelScope.launch {
            val err = repository.processEnrollmentApproval(enrollmentId, approve)
            _snackbarMessage.value = err ?: if (approve) {
                "Course Fund Deposit Approved! Member ka course open & Day 1 incentive credit ho gaya."
            } else {
                "Course Fund Deposit request rejected."
            }
        }
    }

    fun updateAdminEnrollmentPayment(
        enrollmentId: Long,
        amountPaidInr: Int,
        dailyIncentiveInr: Int,
        paymentMethod: String,
        transactionRef: String,
        utrNumber: String,
        status: String,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val err = repository.adminUpdateEnrollmentPayment(
                enrollmentId = enrollmentId,
                amountPaidInr = amountPaidInr,
                dailyIncentiveInr = dailyIncentiveInr,
                paymentMethod = paymentMethod,
                transactionRef = transactionRef,
                utrNumber = utrNumber,
                status = status
            )
            if (err == null) {
                _snackbarMessage.value = "Payment & approval status updated!"
            }
            onResult(err)
        }
    }

    fun deleteAdminEnrollment(enrollmentId: Long) {
        viewModelScope.launch {
            repository.adminDeleteEnrollment(enrollmentId)
            _snackbarMessage.value = "Enrollment / payment record deleted."
        }
    }

    fun updateAdminWithdrawal(
        withdrawalId: Long,
        bankingName: String,
        accountNumber: String,
        ifscCode: String,
        amountInr: Int,
        status: String,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val err = repository.adminUpdateWithdrawal(
                withdrawalId = withdrawalId,
                bankingName = bankingName,
                accountNumber = accountNumber,
                ifscCode = ifscCode,
                amountInr = amountInr,
                status = status
            )
            if (err == null) {
                _snackbarMessage.value = "Withdrawal updated!"
            }
            onResult(err)
        }
    }

    fun deleteAdminWithdrawal(withdrawalId: Long) {
        viewModelScope.launch {
            repository.adminDeleteWithdrawal(withdrawalId)
            _snackbarMessage.value = "Withdrawal record deleted."
        }
    }

    fun updateDirectReferralBonus(amountInr: Int, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val err = repository.adminUpdateDirectReferralBonus(amountInr)
            if (err == null) {
                _snackbarMessage.value = "Direct referral commission updated to ₹$amountInr!"
            }
            onResult(err)
        }
    }

    fun upsertReferralLevel(
        levelNumber: Int,
        requiredMembers: Int,
        incentiveInr: Int,
        giftReward: String,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val err = repository.adminUpsertReferralLevel(
                levelNumber = levelNumber,
                requiredMembers = requiredMembers,
                incentiveInr = incentiveInr,
                giftReward = giftReward
            )
            if (err == null) {
                _snackbarMessage.value = "Level $levelNumber milestone saved & synced!"
            }
            onResult(err)
        }
    }

    fun deleteReferralLevel(levelNumber: Int) {
        viewModelScope.launch {
            repository.adminDeleteReferralLevel(levelNumber)
            _snackbarMessage.value = "Level $levelNumber deleted."
        }
    }

    fun resetDefaultReferralLevels() {
        viewModelScope.launch {
            repository.adminResetDefaultReferralLevels()
            _snackbarMessage.value = "Default 10-level plan restored!"
        }
    }

    fun updateMemberNetwork(
        userId: Long,
        referralCode: String,
        sponsorId: Long?,
        matrixParentId: Long?,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val err = repository.adminUpdateMemberNetwork(
                userId = userId,
                referralCode = referralCode,
                sponsorId = sponsorId,
                matrixParentId = matrixParentId
            )
            if (err == null) {
                _snackbarMessage.value = "Member referral & 1x3 matrix placement updated!"
            }
            onResult(err)
        }
    }

    fun sendAdminBroadcast(
        title: String,
        message: String,
        category: String = "ANNOUNCEMENT",
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val err = repository.adminSendBroadcastAnnouncement(title, message, category)
            if (err == null) {
                _snackbarMessage.value = "Live update pushed to all users!"
            }
            onResult(err)
        }
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun adminWithdrawCollectedFunds(
        amountInr: Int,
        bankingInfo: String,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val err = repository.adminWithdrawFunds(amountInr, bankingInfo)
            if (err == null) {
                _snackbarMessage.value = "Admin successfully withdrew ₹$amountInr from collected funds!"
                onResult(null)
            } else {
                onResult(err)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _subScreen.value = null
            _checkoutCourse.value = null
            _lastPurchaseReceipt.value = null
            _withdrawalForm.value = WithdrawalFormState()
            _authForm.value = AuthFormState()
        }
    }

    private data class MemberWalletBundle(
        val enrollments: List<EnrollmentEntity>,
        val walletTransactions: List<WalletTransactionEntity>,
        val savedBankAccount: BankAccountEntity?,
        val withdrawals: List<WithdrawalRequestEntity>,
        val progress: List<LessonProgressEntity>
    )

    private data class AdminOverviewBundle(
        val members: List<UserEntity>,
        val allDetails: List<EnrollmentWithDetails>,
        val allWithdrawals: List<WithdrawalWithMember>,
        val allWalletTransactions: List<WalletTransactionEntity>
    )

    private data class ReferralOverviewBundle(
        val levels: List<ReferralLevelEntity>,
        val directBonusInr: Int,
        val fundedMemberIds: Set<Long>
    )
}
