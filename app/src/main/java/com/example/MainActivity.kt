package com.example

import android.app.Application
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.authStateFlow
import com.example.data.remote.signOutGoogle
import com.example.data.repository.DollarMoneyRepository
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CheckoutModalSheet
import com.example.ui.screens.CourseDetailScreen
import com.example.ui.screens.LessonReaderScreen
import com.example.ui.screens.MemberHomeScreen
import com.example.ui.screens.PurchaseSuccessDialog
import com.example.ui.theme.DollarMoneyTheme
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.DollarMoneyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private val pendingDeepLinkRef = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleReferralIntent(intent)
        setContent {
            DollarMoneyTheme {
                DollarMoneyAuthGateRoot(
                    pendingReferralCode = pendingDeepLinkRef.value,
                    onConsumePendingReferral = { pendingDeepLinkRef.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleReferralIntent(intent)
    }

    private fun handleReferralIntent(intent: Intent?) {
        val ref = intent?.data?.getQueryParameter("ref")?.trim()
        if (!ref.isNullOrEmpty()) {
            pendingDeepLinkRef.value = ref
        }
    }
}

@Composable
fun DollarMoneyAuthGateRoot(
    pendingReferralCode: String?,
    onConsumePendingReferral: () -> Unit
) {
    val authFlow = remember { Firebase.auth.authStateFlow() }
    val firebaseUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val uid = firebaseUser?.uid.orEmpty()
    val vmKey = if (uid.isNotBlank()) uid else "local_auth"

    key(vmKey) {
        val viewModel: DollarMoneyViewModel = viewModel(
            key = vmKey,
            factory = DollarMoneyViewModel.factory(application, uid)
        )
        LaunchedEffect(pendingReferralCode) {
            val ref = pendingReferralCode ?: return@LaunchedEffect
            viewModel.prefillReferralFromDeepLink(ref)
            onConsumePendingReferral()
        }
        DollarMoneyAppRoot(
            viewModel = viewModel,
            googleEmail = firebaseUser?.email,
            onSwitchGoogleAccount = {
                viewModel.logout()
                signOutGoogle(credentialManager, scope)
            }
        )
    }
}

@Composable
fun DollarMoneyAppRoot(
    viewModel: DollarMoneyViewModel,
    googleEmail: String? = null,
    onSwitchGoogleAccount: () -> Unit = {}
) {
    val appData by viewModel.appData.collectAsStateWithLifecycle()
    val authForm by viewModel.authForm.collectAsStateWithLifecycle()
    val forgotPassword by viewModel.forgotPassword.collectAsStateWithLifecycle()
    val withdrawalForm by viewModel.withdrawalForm.collectAsStateWithLifecycle()
    val memberTab by viewModel.memberTab.collectAsStateWithLifecycle()
    val subScreen by viewModel.subScreen.collectAsStateWithLifecycle()
    val checkoutCourse by viewModel.checkoutCourse.collectAsStateWithLifecycle()
    val lastReceipt by viewModel.lastPurchaseReceipt.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { _ ->
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            if (!appData.isReady) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                val currentUser = appData.currentUser
                if (currentUser == null) {
                    AuthScreen(
                        formState = authForm,
                        hasAdminAccount = appData.hasAdminAccount,
                        forgotState = forgotPassword,
                        onSelectRole = viewModel::selectRoleTab,
                        onSelectMode = viewModel::selectAuthMode,
                        onFullNameChange = viewModel::updateFullName,
                        onEmailOrMobileChange = viewModel::updateEmailOrMobile,
                        onPasswordChange = viewModel::updatePassword,
                        onConfirmPasswordChange = viewModel::updateConfirmPassword,
                        onReferralInputChange = viewModel::updateReferralInput,
                        onSubmit = viewModel::submitAuth,
                        onOpenForgotPassword = viewModel::openForgotPassword,
                        onCloseForgotPassword = viewModel::closeForgotPassword,
                        onForgotIdentifierChange = viewModel::updateForgotIdentifier,
                        onForgotCodeChange = viewModel::updateForgotCode,
                        onForgotNewPasswordChange = viewModel::updateForgotNewPassword,
                        onForgotConfirmPasswordChange = viewModel::updateForgotConfirmPassword,
                        onLookupForgotAccount = viewModel::lookupAccountForReset,
                        onConfirmPasswordReset = viewModel::confirmPasswordReset,
                        googleEmail = googleEmail,
                        onSwitchGoogleAccount = onSwitchGoogleAccount
                    )
                } else if (currentUser.role == DollarMoneyRepository.ROLE_ADMIN) {
                    AdminDashboardScreen(
                        adminUser = currentUser,
                        courses = appData.courses,
                        lessons = appData.lessons,
                        members = appData.allMembers,
                        enrollmentsWithDetails = appData.allEnrollmentsWithDetails,
                        withdrawalsWithMembers = appData.allWithdrawalsWithMembers,
                        allWalletTransactions = appData.allWalletTransactions,
                        referralLevels = appData.referralLevels,
                        directReferralBonusInr = appData.directReferralBonusInr,
                        fundedMemberIds = appData.fundedMemberIds,
                        onProcessWithdrawal = viewModel::processAdminWithdrawal,
                        onUpdateWithdrawal = viewModel::updateAdminWithdrawal,
                        onDeleteWithdrawal = viewModel::deleteAdminWithdrawal,
                        onGrantEnrollment = viewModel::grantAdminCourseEnrollment,
                        onProcessEnrollment = viewModel::processAdminEnrollment,
                        onUpdateEnrollmentPayment = viewModel::updateAdminEnrollmentPayment,
                        onDeleteEnrollment = viewModel::deleteAdminEnrollment,
                        onUpdateMember = viewModel::updateAdminMember,
                        onDeleteMember = viewModel::deleteAdminMember,
                        onAdjustMemberWallet = viewModel::adjustMemberWalletIncentive,
                        onCreateCourse = viewModel::createAdminCourse,
                        onUpdateCourse = viewModel::updateAdminCourse,
                        onDeleteCourse = viewModel::deleteAdminCourse,
                        onAddLesson = viewModel::addAdminLesson,
                        onUpdateLesson = viewModel::updateAdminLesson,
                        onDeleteLesson = viewModel::deleteAdminLesson,
                        onUpdateDirectReferralBonus = viewModel::updateDirectReferralBonus,
                        onUpsertReferralLevel = viewModel::upsertReferralLevel,
                        onDeleteReferralLevel = viewModel::deleteReferralLevel,
                        onResetDefaultReferralLevels = viewModel::resetDefaultReferralLevels,
                        onUpdateMemberNetwork = viewModel::updateMemberNetwork,
                        onLogout = viewModel::logout,
                        broadcastUpdates = appData.broadcastUpdates,
                        onSendBroadcast = viewModel::sendAdminBroadcast,
                        onWithdrawAdminFunds = viewModel::adminWithdrawCollectedFunds
                    )
                } else {
                    when (val destination = subScreen) {
                        is AppDestination.CourseDetail -> {
                            val course = appData.courses.firstOrNull { it.id == destination.courseId }
                            if (course != null) {
                                val courseLessons = appData.lessons.filter { it.courseId == course.id }
                                val enrollment = appData.enrollments.firstOrNull { it.courseId == course.id }
                                val isEnrolled = enrollment?.status == DollarMoneyRepository.ENROLLMENT_APPROVED
                                CourseDetailScreen(
                                    course = course,
                                    lessons = courseLessons,
                                    isEnrolled = isEnrolled,
                                    enrollmentStatus = enrollment?.status,
                                    enrollmentUtr = enrollment?.utrNumber.orEmpty(),
                                    completedLessonIds = appData.completedLessonIds,
                                    onBack = viewModel::navigateBack,
                                    onOpenLesson = { lesson ->
                                        viewModel.openLessonReader(course.id, lesson.id)
                                    },
                                    onBuyClick = { viewModel.openCheckout(course) }
                                )
                            } else {
                                viewModel.navigateBack()
                            }
                        }

                        is AppDestination.LessonReader -> {
                            val course = appData.courses.firstOrNull { it.id == destination.courseId }
                            val lesson = appData.lessons.firstOrNull { it.id == destination.lessonId }
                            if (course != null && lesson != null) {
                                val enrollment = appData.enrollments.firstOrNull { it.courseId == course.id }
                                val isEnrolled = enrollment?.status == DollarMoneyRepository.ENROLLMENT_APPROVED
                                val isCompleted = appData.completedLessonIds.contains(lesson.id)
                                LessonReaderScreen(
                                    course = course,
                                    lesson = lesson,
                                    isCompleted = isCompleted,
                                    isEnrolled = isEnrolled,
                                    enrollmentStatus = enrollment?.status,
                                    onToggleComplete = {
                                        viewModel.toggleLessonComplete(
                                            courseId = course.id,
                                            lessonId = lesson.id,
                                            currentlyCompleted = isCompleted
                                        )
                                    },
                                    onBuyCourse = { viewModel.openCheckout(course) },
                                    onBack = viewModel::navigateBack
                                )
                            } else {
                                viewModel.navigateBack()
                            }
                        }

                        else -> {
                            MemberHomeScreen(
                                user = currentUser,
                                courses = appData.courses,
                                lessons = appData.lessons,
                                enrollments = appData.enrollments,
                                walletTransactions = appData.walletTransactions,
                                savedBankAccount = appData.savedBankAccount,
                                withdrawals = appData.withdrawals,
                                allMembers = appData.allMembers,
                                referralLevels = appData.referralLevels,
                                directReferralBonusInr = appData.directReferralBonusInr,
                                fundedMemberIds = appData.fundedMemberIds,
                                walletBalanceInr = appData.walletBalanceInr,
                                totalEarnedInr = appData.totalEarnedInr,
                                reservedWithdrawalsInr = appData.reservedWithdrawalsInr,
                                dailyIncentiveTotalInr = appData.dailyIncentiveTotalInr,
                                completedLessonIds = appData.completedLessonIds,
                                selectedTab = memberTab,
                                withdrawalForm = withdrawalForm,
                                onSelectTab = viewModel::selectMemberTab,
                                onOpenCourse = viewModel::openCourseDetail,
                                onBuyCourse = viewModel::openCheckout,
                                onRefreshWallet = viewModel::refreshWalletIncentives,
                                onOpenWithdrawPanel = viewModel::openWithdrawPanel,
                                onCloseWithdrawPanel = viewModel::closeWithdrawPanel,
                                onWithdrawBankingNameChange = viewModel::updateWithdrawBankingName,
                                onWithdrawAccountNumberChange = viewModel::updateWithdrawAccountNumber,
                                onWithdrawIfscChange = viewModel::updateWithdrawIfsc,
                                onWithdrawAmountChange = viewModel::updateWithdrawAmount,
                                onSubmitWithdrawal = viewModel::submitWithdrawalRequest,
                                onSaveBankDetails = viewModel::saveBankDetailsOnly,
                                onNotify = viewModel::showMessage,
                                onLogout = viewModel::logout,
                                broadcastUpdates = appData.broadcastUpdates
                            )
                        }
                    }

                    checkoutCourse?.let { course ->
                        CheckoutModalSheet(
                            course = course,
                            onDismiss = viewModel::dismissCheckout,
                            onConfirmPayment = { method, utrNumber, setError ->
                                viewModel.confirmCoursePurchase(course, method, utrNumber, setError)
                            }
                        )
                    }

                    lastReceipt?.let { enrollment ->
                        val title = appData.courses
                            .firstOrNull { it.id == enrollment.courseId }
                            ?.titleEnglish ?: "Course"
                        PurchaseSuccessDialog(
                            enrollment = enrollment,
                            courseTitle = title,
                            onDismiss = viewModel::dismissPurchaseReceipt,
                            onStartLearning = {
                                viewModel.dismissPurchaseReceipt()
                                viewModel.openCourseDetail(enrollment.courseId)
                            }
                        )
                    }
                }
            }
        }
    }
}
