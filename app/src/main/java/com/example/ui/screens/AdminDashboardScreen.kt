package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.NotificationsActive
import com.example.data.local.dao.EnrollmentWithDetails
import com.example.data.local.dao.WithdrawalWithMember
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.LessonEntity
import com.example.data.local.entity.ReferralLevelEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletTransactionEntity
import com.example.data.remote.BroadcastUpdateItem
import com.example.data.repository.DollarMoneyRepository
import com.example.ui.util.formatDateTime
import com.example.ui.util.formatInr

private sealed interface AdminDeleteTarget {
    data class CourseTarget(val course: CourseEntity) : AdminDeleteTarget
    data class LessonTarget(val lesson: LessonEntity) : AdminDeleteTarget
    data class MemberTarget(val member: UserEntity) : AdminDeleteTarget
    data class PaymentTarget(val sale: EnrollmentWithDetails) : AdminDeleteTarget
    data class WithdrawalTarget(val withdrawal: WithdrawalWithMember) : AdminDeleteTarget
    data class LevelTarget(val level: ReferralLevelEntity) : AdminDeleteTarget
}

@Composable
fun AdminDashboardScreen(
    adminUser: UserEntity,
    courses: List<CourseEntity>,
    lessons: List<LessonEntity>,
    members: List<UserEntity>,
    enrollmentsWithDetails: List<EnrollmentWithDetails>,
    withdrawalsWithMembers: List<WithdrawalWithMember>,
    allWalletTransactions: List<WalletTransactionEntity>,
    referralLevels: List<ReferralLevelEntity>,
    directReferralBonusInr: Int,
    fundedMemberIds: Set<Long>,
    onProcessWithdrawal: (withdrawalId: Long, approve: Boolean) -> Unit,
    onUpdateWithdrawal: (
        withdrawalId: Long,
        bankingName: String,
        accountNumber: String,
        ifscCode: String,
        amountInr: Int,
        status: String,
        onResult: (String?) -> Unit
    ) -> Unit,
    onDeleteWithdrawal: (Long) -> Unit,
    onGrantEnrollment: (
        userId: Long,
        course: CourseEntity,
        amountPaidInr: Int,
        dailyIncentiveInr: Int,
        paymentMethod: String,
        utrNumber: String,
        onResult: (String?) -> Unit
    ) -> Unit,
    onProcessEnrollment: (enrollmentId: Long, approve: Boolean) -> Unit = { _, _ -> },
    onUpdateEnrollmentPayment: (
        enrollmentId: Long,
        amountPaidInr: Int,
        dailyIncentiveInr: Int,
        paymentMethod: String,
        transactionRef: String,
        utrNumber: String,
        status: String,
        onResult: (String?) -> Unit
    ) -> Unit,
    onDeleteEnrollment: (Long) -> Unit,
    onUpdateMember: (
        userId: Long,
        fullName: String,
        emailOrMobile: String,
        newPasswordOptional: String,
        onResult: (String?) -> Unit
    ) -> Unit,
    onDeleteMember: (Long) -> Unit,
    onAdjustMemberWallet: (
        userId: Long,
        amountDeltaInr: Int,
        reasonNote: String,
        onResult: (String?) -> Unit
    ) -> Unit,
    onCreateCourse: (
        titleEnglish: String,
        titleHindi: String,
        subtitleHindi: String,
        priceInr: Int,
        dailyIncentiveInr: Int,
        onResult: (String?) -> Unit
    ) -> Unit,
    onUpdateCourse: (
        courseId: String,
        titleEnglish: String,
        titleHindi: String,
        subtitleHindi: String,
        priceInr: Int,
        dailyIncentiveInr: Int,
        applyToExistingEnrollments: Boolean,
        onResult: (String?) -> Unit
    ) -> Unit,
    onDeleteCourse: (String) -> Unit,
    onAddLesson: (
        courseId: String,
        titleHindi: String,
        durationMinutes: Int,
        summaryHindi: String,
        contentHindi: String,
        actionTaskHindi: String,
        onResult: (String?) -> Unit
    ) -> Unit,
    onUpdateLesson: (
        lessonId: Long,
        titleHindi: String,
        durationMinutes: Int,
        summaryHindi: String,
        contentHindi: String,
        actionTaskHindi: String,
        isFreePreview: Boolean,
        onResult: (String?) -> Unit
    ) -> Unit,
    onDeleteLesson: (Long) -> Unit,
    onUpdateDirectReferralBonus: (Int, (String?) -> Unit) -> Unit,
    onUpsertReferralLevel: (
        levelNumber: Int,
        requiredMembers: Int,
        incentiveInr: Int,
        giftReward: String,
        onResult: (String?) -> Unit
    ) -> Unit,
    onDeleteReferralLevel: (Int) -> Unit,
    onResetDefaultReferralLevels: () -> Unit,
    onUpdateMemberNetwork: (
        userId: Long,
        referralCode: String,
        sponsorId: Long?,
        matrixParentId: Long?,
        onResult: (String?) -> Unit
    ) -> Unit,
    onLogout: () -> Unit,
    broadcastUpdates: List<BroadcastUpdateItem> = emptyList(),
    onSendBroadcast: (
        title: String,
        message: String,
        category: String,
        onResult: (String?) -> Unit
    ) -> Unit = { _, _, _, cb -> cb(null) },
    onWithdrawAdminFunds: (Int, String, (String?) -> Unit) -> Unit = { _, _, cb -> cb(null) }
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Sales, 1: Members, 2: Courses, 3: Team, 4: Payouts
    var expandedCourseLessonsId by remember { mutableStateOf<String?>(null) }

    // Dialog states
    var showCreateCourseDialog by remember { mutableStateOf(false) }
    var showBroadcastDialog by remember { mutableStateOf(false) }
    var showUpdatesFeedDialog by remember { mutableStateOf(false) }
    var courseToEdit by remember { mutableStateOf<CourseEntity?>(null) }
    var courseForNewLesson by remember { mutableStateOf<CourseEntity?>(null) }
    var lessonToEdit by remember { mutableStateOf<Pair<CourseEntity, LessonEntity>?>(null) }
    var memberToEdit by remember { mutableStateOf<UserEntity?>(null) }
    var memberToAdjustWallet by remember { mutableStateOf<Pair<UserEntity, Int>?>(null) }
    var memberNetworkToEdit by remember { mutableStateOf<UserEntity?>(null) }
    var showCreateLevelDialog by remember { mutableStateOf(false) }
    var levelToEdit by remember { mutableStateOf<ReferralLevelEntity?>(null) }
    var showGrantPaymentDialog by remember { mutableStateOf(false) }
    var saleToEdit by remember { mutableStateOf<EnrollmentWithDetails?>(null) }
    var withdrawalToEdit by remember { mutableStateOf<WithdrawalWithMember?>(null) }
    var deleteTarget by remember { mutableStateOf<AdminDeleteTarget?>(null) }

    val approvedEnrollments = enrollmentsWithDetails.filter {
        it.status == DollarMoneyRepository.ENROLLMENT_APPROVED
    }
    val pendingEnrollments = enrollmentsWithDetails.filter {
        it.status == DollarMoneyRepository.ENROLLMENT_PENDING
    }
    val totalRevenue = approvedEnrollments.sumOf { it.amountPaidInr }
    val pendingWithdrawals = withdrawalsWithMembers.filter {
        it.status == DollarMoneyRepository.WITHDRAWAL_PENDING
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (pendingEnrollments.isNotEmpty()) {
                                            Badge { Text("${pendingEnrollments.size}") }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.Receipt, contentDescription = "Sales")
                                }
                            },
                            label = { Text("Fund Deposit") },
                            modifier = Modifier.testTag("admin_tab_sales")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Filled.Group, contentDescription = "Members") },
                            label = { Text("Members") },
                            modifier = Modifier.testTag("admin_tab_members")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Filled.School, contentDescription = "Courses") },
                            label = { Text("Courses") },
                            modifier = Modifier.testTag("admin_tab_courses")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = { Icon(Icons.Filled.AccountTree, contentDescription = "Team") },
                            label = { Text("Team") },
                            modifier = Modifier.testTag("admin_tab_team")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 4,
                            onClick = { selectedTab = 4 },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (pendingWithdrawals.isNotEmpty()) {
                                            Badge { Text("${pendingWithdrawals.size}") }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.Payments, contentDescription = "Withdrawals")
                                }
                            },
                            label = { Text("Payouts") },
                            modifier = Modifier.testTag("admin_tab_withdrawals")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        NavigationRailItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (pendingEnrollments.isNotEmpty()) {
                                            Badge { Text("${pendingEnrollments.size}") }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.Receipt, contentDescription = "Sales")
                                }
                            },
                            label = { Text("Fund Deposit") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Filled.Group, contentDescription = "Members") },
                            label = { Text("Members") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Filled.School, contentDescription = "Courses") },
                            label = { Text("Courses") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = { Icon(Icons.Filled.AccountTree, contentDescription = "Team") },
                            label = { Text("Team") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 4,
                            onClick = { selectedTab = 4 },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (pendingWithdrawals.isNotEmpty()) {
                                            Badge { Text("${pendingWithdrawals.size}") }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.Payments, contentDescription = "Payouts")
                                }
                            },
                            label = { Text("Payouts") }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 780.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            AdminHeaderBanner(
                                adminUser = adminUser,
                                onLogout = onLogout
                            )
                        }

                        item {
                            AdminKpiGrid(
                                totalRevenue = totalRevenue,
                                memberCount = members.size,
                                salesCount = enrollmentsWithDetails.size,
                                pendingCount = pendingWithdrawals.size,
                                pendingAmount = pendingWithdrawals.sumOf { it.amountInr }
                            )
                        }

                        item {
                            AdminWalletPayoutCard(
                                totalRevenue = totalRevenue,
                                onWithdrawAdminFunds = onWithdrawAdminFunds
                            )
                        }

                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Live Cloud Broadcast (${broadcastUpdates.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "All edits sync automatically + push custom alerts to all members.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { showUpdatesFeedDialog = true },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.NotificationsActive,
                                            contentDescription = "View live feed",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Button(
                                        onClick = { showBroadcastDialog = true },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("admin_push_broadcast_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.Campaign,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Update All")
                                    }
                                }
                            }
                        }

                        when (selectedTab) {
                            0 -> {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Course Fund Deposits (${enrollmentsWithDetails.size})",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Button(
                                            onClick = { showGrantPaymentDialog = true },
                                            shape = MaterialTheme.shapes.medium,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("admin_grant_payment_button")
                                        ) {
                                            Icon(
                                                Icons.Filled.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Approve Fund Deposit")
                                        }
                                    }
                                }

                                if (enrollmentsWithDetails.isEmpty()) {
                                    item {
                                        AdminEmptyCard(
                                            text = "No course fund deposits yet. Members can make a Course Fund Deposit or Admin can tap Approve Fund Deposit above.",
                                            modifier = Modifier.padding(horizontal = 20.dp)
                                        )
                                    }
                                } else {
                                    items(enrollmentsWithDetails, key = { it.enrollmentId }) { sale ->
                                        AdminSaleCard(
                                            sale = sale,
                                            onApprove = { onProcessEnrollment(sale.enrollmentId, true) },
                                            onReject = { onProcessEnrollment(sale.enrollmentId, false) },
                                            onEdit = { saleToEdit = sale },
                                            onDelete = {
                                                deleteTarget = AdminDeleteTarget.PaymentTarget(sale)
                                            },
                                            modifier = Modifier.padding(horizontal = 20.dp)
                                        )
                                    }
                                }
                            }

                            1 -> {
                                item {
                                    Text(
                                        text = "Members & Wallet Control (${members.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(horizontal = 20.dp)
                                    )
                                }

                                if (members.isEmpty()) {
                                    item {
                                        AdminEmptyCard(
                                            text = "No registered members yet.",
                                            modifier = Modifier.padding(horizontal = 20.dp)
                                        )
                                    }
                                } else {
                                    items(members, key = { it.id }) { member ->
                                        val memberTx = allWalletTransactions.filter { it.userId == member.id }
                                        val totalEarned = memberTx.sumOf { it.amountInr }
                                        val reserved = withdrawalsWithMembers
                                            .filter {
                                                it.userId == member.id &&
                                                    it.status != DollarMoneyRepository.WITHDRAWAL_REJECTED
                                            }
                                            .sumOf { it.amountInr }
                                        val availableBalance = (totalEarned - reserved).coerceAtLeast(0)
                                        val memberEnrollments = enrollmentsWithDetails.filter {
                                            it.userId == member.id
                                        }
                                        val dailyRate = memberEnrollments.sumOf { it.dailyIncentiveInr }

                                        AdminMemberControlCard(
                                            member = member,
                                            availableBalanceInr = availableBalance,
                                            dailyRateInr = dailyRate,
                                            coursesCount = memberEnrollments.size,
                                            onAdjustWallet = {
                                                memberToAdjustWallet = member to availableBalance
                                            },
                                            onEdit = { memberToEdit = member },
                                            onDelete = {
                                                deleteTarget = AdminDeleteTarget.MemberTarget(member)
                                            },
                                            modifier = Modifier.padding(horizontal = 20.dp)
                                        )
                                    }
                                }
                            }

                            2 -> {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Courses & Incentives (${courses.size})",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Button(
                                            onClick = { showCreateCourseDialog = true },
                                            shape = MaterialTheme.shapes.medium,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("admin_add_course_button")
                                        ) {
                                            Icon(
                                                Icons.Filled.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Add Course")
                                        }
                                    }
                                }

                                items(courses, key = { it.id }) { course ->
                                    val courseLessons = lessons.filter { it.courseId == course.id }
                                    val salesCount = enrollmentsWithDetails.count { it.courseId == course.id }
                                    val isExpanded = expandedCourseLessonsId == course.id

                                    AdminCourseControlCard(
                                        course = course,
                                        courseLessons = courseLessons,
                                        salesCount = salesCount,
                                        isLessonsExpanded = isExpanded,
                                        onToggleExpandLessons = {
                                            expandedCourseLessonsId = if (isExpanded) null else course.id
                                        },
                                        onEditCourse = { courseToEdit = course },
                                        onDeleteCourse = {
                                            deleteTarget = AdminDeleteTarget.CourseTarget(course)
                                        },
                                        onAddLesson = { courseForNewLesson = course },
                                        onEditLesson = { lesson ->
                                            lessonToEdit = course to lesson
                                        },
                                        onDeleteLesson = { lesson ->
                                            deleteTarget = AdminDeleteTarget.LessonTarget(lesson)
                                        },
                                        modifier = Modifier.padding(horizontal = 20.dp)
                                    )
                                }
                            }

                            3 -> {
                                adminTeamControlItems(
                                    members = members,
                                    referralLevels = referralLevels,
                                    directReferralBonusInr = directReferralBonusInr,
                                    fundedMemberIds = fundedMemberIds,
                                    onSaveDirectBonus = onUpdateDirectReferralBonus,
                                    onAddLevel = { showCreateLevelDialog = true },
                                    onEditLevel = { levelToEdit = it },
                                    onDeleteLevel = { lvl ->
                                        deleteTarget = AdminDeleteTarget.LevelTarget(lvl)
                                    },
                                    onResetDefaultLevels = onResetDefaultReferralLevels,
                                    onEditMemberNetwork = { memberNetworkToEdit = it }
                                )
                            }

                            else -> {
                                item {
                                    Text(
                                        text = "Withdrawal Requests (${withdrawalsWithMembers.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(horizontal = 20.dp)
                                    )
                                }

                                if (withdrawalsWithMembers.isEmpty()) {
                                    item {
                                        AdminEmptyCard(
                                            text = "No withdrawal requests yet. When members submit bank withdrawals, they will appear here.",
                                            modifier = Modifier.padding(horizontal = 20.dp)
                                        )
                                    }
                                } else {
                                    items(withdrawalsWithMembers, key = { it.withdrawalId }) { withdrawal ->
                                        AdminWithdrawalCard(
                                            withdrawal = withdrawal,
                                            onApprove = { onProcessWithdrawal(withdrawal.withdrawalId, true) },
                                            onReject = { onProcessWithdrawal(withdrawal.withdrawalId, false) },
                                            onEdit = { withdrawalToEdit = withdrawal },
                                            onDelete = {
                                                deleteTarget = AdminDeleteTarget.WithdrawalTarget(withdrawal)
                                            },
                                            modifier = Modifier.padding(horizontal = 20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (showCreateCourseDialog) {
        CourseEditorDialog(
            existingCourse = null,
            onDismiss = { showCreateCourseDialog = false },
            onSave = { titleEn, titleHi, subHi, price, incentive, _, setError ->
                onCreateCourse(titleEn, titleHi, subHi, price, incentive) { err ->
                    if (err == null) showCreateCourseDialog = false else setError(err)
                }
            }
        )
    }

    courseToEdit?.let { target ->
        CourseEditorDialog(
            existingCourse = target,
            onDismiss = { courseToEdit = null },
            onSave = { titleEn, titleHi, subHi, price, incentive, applyToExisting, setError ->
                onUpdateCourse(
                    target.id,
                    titleEn,
                    titleHi,
                    subHi,
                    price,
                    incentive,
                    applyToExisting
                ) { err ->
                    if (err == null) courseToEdit = null else setError(err)
                }
            }
        )
    }

    courseForNewLesson?.let { targetCourse ->
        LessonEditorDialog(
            course = targetCourse,
            existingLesson = null,
            onDismiss = { courseForNewLesson = null },
            onSave = { title, duration, summary, content, task, _, setError ->
                onAddLesson(targetCourse.id, title, duration, summary, content, task) { err ->
                    if (err == null) courseForNewLesson = null else setError(err)
                }
            }
        )
    }

    lessonToEdit?.let { (course, lesson) ->
        LessonEditorDialog(
            course = course,
            existingLesson = lesson,
            onDismiss = { lessonToEdit = null },
            onSave = { title, duration, summary, content, task, isFree, setError ->
                onUpdateLesson(lesson.id, title, duration, summary, content, task, isFree) { err ->
                    if (err == null) lessonToEdit = null else setError(err)
                }
            }
        )
    }

    memberToEdit?.let { member ->
        MemberEditorDialog(
            member = member,
            onDismiss = { memberToEdit = null },
            onSave = { name, contact, newPass, setError ->
                onUpdateMember(member.id, name, contact, newPass) { err ->
                    if (err == null) memberToEdit = null else setError(err)
                }
            }
        )
    }

    memberToAdjustWallet?.let { (member, availableBalance) ->
        WalletIncentiveAdjustDialog(
            member = member,
            currentAvailableBalanceInr = availableBalance,
            onDismiss = { memberToAdjustWallet = null },
            onApply = { delta, note, setError ->
                onAdjustMemberWallet(member.id, delta, note) { err ->
                    if (err == null) memberToAdjustWallet = null else setError(err)
                }
            }
        )
    }

    if (showGrantPaymentDialog) {
        GrantCoursePaymentDialog(
            members = members,
            courses = courses,
            onDismiss = { showGrantPaymentDialog = false },
            onGrant = { userId, course, amount, incentive, method, utr, setError ->
                onGrantEnrollment(userId, course, amount, incentive, method, utr) { err ->
                    if (err == null) showGrantPaymentDialog = false else setError(err)
                }
            }
        )
    }

    saleToEdit?.let { sale ->
        EditPaymentDialog(
            sale = sale,
            onDismiss = { saleToEdit = null },
            onSave = { amount, incentive, method, ref, utr, status, setError ->
                onUpdateEnrollmentPayment(sale.enrollmentId, amount, incentive, method, ref, utr, status) { err ->
                    if (err == null) saleToEdit = null else setError(err)
                }
            }
        )
    }

    withdrawalToEdit?.let { wd ->
        EditWithdrawalDialog(
            withdrawal = wd,
            onDismiss = { withdrawalToEdit = null },
            onSave = { name, acc, ifsc, amount, status, setError ->
                onUpdateWithdrawal(wd.withdrawalId, name, acc, ifsc, amount, status) { err ->
                    if (err == null) withdrawalToEdit = null else setError(err)
                }
            }
        )
    }

    if (showCreateLevelDialog) {
        val nextNum = (referralLevels.maxOfOrNull { it.levelNumber } ?: 0) + 1
        ReferralLevelEditorDialog(
            existingLevel = null,
            suggestedNextLevelNumber = nextNum,
            onDismiss = { showCreateLevelDialog = false },
            onSave = { levelNum, reqMembers, incentive, gift, setError ->
                onUpsertReferralLevel(levelNum, reqMembers, incentive, gift) { err ->
                    if (err == null) showCreateLevelDialog = false else setError(err)
                }
            }
        )
    }

    levelToEdit?.let { lvl ->
        ReferralLevelEditorDialog(
            existingLevel = lvl,
            suggestedNextLevelNumber = lvl.levelNumber,
            onDismiss = { levelToEdit = null },
            onSave = { levelNum, reqMembers, incentive, gift, setError ->
                onUpsertReferralLevel(levelNum, reqMembers, incentive, gift) { err ->
                    if (err == null) levelToEdit = null else setError(err)
                }
            }
        )
    }

    memberNetworkToEdit?.let { member ->
        EditMemberNetworkDialog(
            member = member,
            allMembers = members,
            onDismiss = { memberNetworkToEdit = null },
            onSave = { refCode, sponsorId, matrixParentId, setError ->
                onUpdateMemberNetwork(member.id, refCode, sponsorId, matrixParentId) { err ->
                    if (err == null) memberNetworkToEdit = null else setError(err)
                }
            }
        )
    }

    deleteTarget?.let { target ->
        val (title, msg) = when (target) {
            is AdminDeleteTarget.CourseTarget ->
                "Delete Course?" to "Delete ${target.course.titleEnglish} and all its lessons & enrollments?"
            is AdminDeleteTarget.LessonTarget ->
                "Delete Lesson?" to "Delete Lesson ${target.lesson.lessonNumber}: ${target.lesson.titleHindi}?"
            is AdminDeleteTarget.MemberTarget ->
                "Delete Member?" to "Delete ${target.member.fullName} and all their wallet/course records?"
            is AdminDeleteTarget.PaymentTarget ->
                "Delete Fund Deposit Record?" to "Remove ${target.sale.memberName}'s fund deposit for ${target.sale.courseTitleHindi}?"
            is AdminDeleteTarget.WithdrawalTarget ->
                "Delete Withdrawal?" to "Delete withdrawal request ${target.withdrawal.referenceId} (${formatInr(target.withdrawal.amountInr)})?"
            is AdminDeleteTarget.LevelTarget ->
                "Delete Level ${target.level.levelNumber}?" to "Delete Level ${target.level.levelNumber} (${target.level.requiredMembers} members • ${formatInr(target.level.incentiveInr)})?"
        }
        AdminDeleteConfirmDialog(
            title = title,
            message = msg,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                when (target) {
                    is AdminDeleteTarget.CourseTarget -> onDeleteCourse(target.course.id)
                    is AdminDeleteTarget.LessonTarget -> onDeleteLesson(target.lesson.id)
                    is AdminDeleteTarget.MemberTarget -> onDeleteMember(target.member.id)
                    is AdminDeleteTarget.PaymentTarget -> onDeleteEnrollment(target.sale.enrollmentId)
                    is AdminDeleteTarget.WithdrawalTarget -> onDeleteWithdrawal(target.withdrawal.withdrawalId)
                    is AdminDeleteTarget.LevelTarget -> onDeleteReferralLevel(target.level.levelNumber)
                }
                deleteTarget = null
            }
        )
    }

    if (showBroadcastDialog) {
        BroadcastUpdateDialog(
            onDismiss = { showBroadcastDialog = false },
            onSend = { title, message, category, setError ->
                onSendBroadcast(title, message, category) { err ->
                    if (err == null) showBroadcastDialog = false else setError(err)
                }
            }
        )
    }

    if (showUpdatesFeedDialog) {
        LiveUpdatesFeedDialog(
            updates = broadcastUpdates,
            onDismiss = { showUpdatesFeedDialog = false }
        )
    }
}

@Composable
private fun AdminHeaderBanner(adminUser: UserEntity, onLogout: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Image(
            painter = painterResource(id = R.drawable.img_admin_command_banner),
            contentDescription = "Admin Command Banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(colors = listOf(Color(0xB8021D13), Color(0xEB055237)))
                )
        )
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_dollar_money_logo),
                        contentDescription = "Dollar Money Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, Color(0xFFF5B727), RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Dollar Money Admin",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${adminUser.fullName} (${adminUser.mobile ?: adminUser.email})",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFEBC2)
                        )
                    }
                }
                IconButton(
                    onClick = onLogout,
                    modifier = Modifier.testTag("admin_logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Admin Logout",
                        tint = Color.White
                    )
                }
            }
            Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = Color(0xFFF5B727),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Full Admin Control Active • Single Admin ID Locked",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminKpiGrid(
    totalRevenue: Int,
    memberCount: Int,
    salesCount: Int,
    pendingCount: Int,
    pendingAmount: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AdminKpiCard(
                title = "Total Revenue",
                value = formatInr(totalRevenue),
                icon = Icons.Filled.CurrencyRupee,
                modifier = Modifier.weight(1f)
            )
            AdminKpiCard(
                title = "Total Members",
                value = "$memberCount",
                icon = Icons.Filled.Group,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AdminKpiCard(
                title = "Course Fund Deposits",
                value = "$salesCount",
                icon = Icons.Filled.Receipt,
                modifier = Modifier.weight(1f)
            )
            AdminKpiCard(
                title = "Pending Payouts",
                value = "$pendingCount (${formatInr(pendingAmount)})",
                icon = Icons.Filled.Payments,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AdminSaleCard(
    sale: EnrollmentWithDetails,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPending = sale.status == DollarMoneyRepository.ENROLLMENT_PENDING
    val isRejected = sale.status == DollarMoneyRepository.ENROLLMENT_REJECTED
    val (badgeBg, badgeFg) = when {
        isPending -> Color(0xFFFFF3CD) to Color(0xFF664D03)
        isRejected -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = sale.memberName, style = MaterialTheme.typography.titleSmall)
                        Surface(
                            color = badgeBg,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = sale.status,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeFg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${sale.courseTitleHindi} • ${sale.memberContact}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val utrPart = if (sale.utrNumber.isNotBlank()) "UTR: ${sale.utrNumber} • " else ""
                    Text(
                        text = "${sale.paymentMethod} • ${utrPart}Ref: ${sale.transactionRef} • +${formatInr(sale.dailyIncentiveInr)}/day",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = formatDateTime(sale.purchasedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = formatInr(sale.amountPaidInr),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            if (isPending) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onApprove,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("admin_approve_enrollment_${sale.enrollmentId}")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Approve & Unlock")
                    }
                    OutlinedButton(
                        onClick = onReject,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(0.9f)
                            .height(48.dp)
                            .testTag("admin_reject_enrollment_${sale.enrollmentId}")
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reject", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onEdit,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_edit_payment_${sale.enrollmentId}")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit Fund Deposit / Incentive")
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("admin_delete_payment_${sale.enrollmentId}")
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete payment",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminMemberControlCard(
    member: UserEntity,
    availableBalanceInr: Int,
    dailyRateInr: Int,
    coursesCount: Int,
    onAdjustWallet: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = member.fullName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${member.mobile ?: member.email ?: ""} • #DM-${1000 + member.id}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatInr(availableBalanceInr),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "+${formatInr(dailyRateInr)}/day • $coursesCount plan(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onAdjustWallet,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("admin_adjust_wallet_${member.id}")
                ) {
                    Icon(Icons.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+/- Incentive", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = onEdit,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                        .testTag("admin_edit_member_${member.id}")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit")
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("admin_delete_member_${member.id}")
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete member",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminCourseControlCard(
    course: CourseEntity,
    courseLessons: List<LessonEntity>,
    salesCount: Int,
    isLessonsExpanded: Boolean,
    onToggleExpandLessons: () -> Unit,
    onEditCourse: () -> Unit,
    onDeleteCourse: () -> Unit,
    onAddLesson: () -> Unit,
    onEditLesson: (LessonEntity) -> Unit,
    onDeleteLesson: (LessonEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = course.titleEnglish, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${course.titleHindi} • ${courseLessons.size} Lessons • $salesCount Sales",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = formatInr(course.priceInr),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "+${formatInr(course.dailyIncentiveInr)}/day",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onEditCourse,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("admin_edit_course_${course.id}")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit Price / Incentive", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = onAddLesson,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                        .testTag("admin_add_lesson_${course.id}")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Lesson")
                }
                IconButton(
                    onClick = onDeleteCourse,
                    modifier = Modifier.testTag("admin_delete_course_${course.id}")
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete course",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            OutlinedButton(
                onClick = onToggleExpandLessons,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(if (isLessonsExpanded) "Hide Hindi Lessons (${courseLessons.size})" else "Manage Hindi Lessons (${courseLessons.size})")
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (isLessonsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null
                )
            }

            AnimatedVisibility(visible = isLessonsExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider()
                    if (courseLessons.isEmpty()) {
                        Text(
                            text = "No lessons yet. Tap + Lesson above to add one.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        courseLessons.forEach { lesson ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${lesson.lessonNumber}. ${lesson.titleHindi}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${lesson.durationMinutes} min" + if (lesson.isFreePreview) " • Free Demo" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onEditLesson(lesson) },
                                    modifier = Modifier.testTag("admin_edit_lesson_${lesson.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "Edit lesson",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteLesson(lesson) },
                                    modifier = Modifier.testTag("admin_delete_lesson_${lesson.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete lesson",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminWithdrawalCard(
    withdrawal: WithdrawalWithMember,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (badgeBg, badgeTextColor, statusLabel) = when (withdrawal.status) {
        DollarMoneyRepository.WITHDRAWAL_APPROVED -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            "APPROVED & PAID"
        )
        DollarMoneyRepository.WITHDRAWAL_REJECTED -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "REJECTED"
        )
        else -> Triple(Color(0xFFFFF3CD), Color(0xFF664D03), "PENDING")
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_withdrawal_card_${withdrawal.withdrawalId}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = withdrawal.memberName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${withdrawal.memberContact} • Ref: ${withdrawal.referenceId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatInr(withdrawal.amountInr),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(color = badgeBg, shape = RoundedCornerShape(50.dp)) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeTextColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Banking Name: ${withdrawal.bankingName}",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = "Account No: ${withdrawal.accountNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "IFSC Code: ${withdrawal.ifscCode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = "Requested: ${formatDateTime(withdrawal.requestedAt)}" +
                    (withdrawal.processedAt?.let { " • Processed: ${formatDateTime(it)}" } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (withdrawal.status == DollarMoneyRepository.WITHDRAWAL_PENDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_reject_withdrawal_${withdrawal.withdrawalId}")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reject")
                    }
                    Button(
                        onClick = onApprove,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("admin_approve_withdrawal_${withdrawal.withdrawalId}")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Approve & Pay")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onEdit,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_edit_withdrawal_${withdrawal.withdrawalId}")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit Amount / Bank / Status")
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("admin_delete_withdrawal_${withdrawal.withdrawalId}")
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete withdrawal",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminEmptyCard(text: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun AdminKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AdminWalletPayoutCard(
    totalRevenue: Int,
    onWithdrawAdminFunds: (Int, String, (String?) -> Unit) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var amountInput by remember { mutableStateOf("") }
    var bankInfoInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("admin_wallet_payout_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Admin Collected Wallet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Member fund deposits accumulate here automatically",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
                Text(
                    text = formatInr(totalRevenue),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Button(
                onClick = { showDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_withdraw_funds_button")
            ) {
                Icon(Icons.Filled.AccountBalance, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Withdraw Admin Collected Funds")
            }
        }
    }

    if (showDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Withdraw Admin Wallet Funds") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Available Admin Wallet: ${formatInr(totalRevenue)}")
                    androidx.compose.material3.OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Withdrawal Amount (₹)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = bankInfoInput,
                        onValueChange = { bankInfoInput = it },
                        label = { Text("Bank Account / IFSC / UPI ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    errorMsg?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    successMsg?.let {
                        Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountInput.toIntOrNull() ?: 0
                        if (amt <= 0) {
                            errorMsg = "Enter valid amount"
                            return@Button
                        }
                        if (amt > totalRevenue) {
                            errorMsg = "Amount exceeds available admin wallet balance"
                            return@Button
                        }
                        if (bankInfoInput.isBlank()) {
                            errorMsg = "Enter bank or UPI details"
                            return@Button
                        }
                        onWithdrawAdminFunds(amt, bankInfoInput.trim()) { err ->
                            if (err == null) {
                                successMsg = "Withdrawal successful!"
                                amountInput = ""
                                bankInfoInput = ""
                                errorMsg = null
                                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                                    showDialog = false
                                    successMsg = null
                                }, 1200)
                            } else {
                                errorMsg = err
                            }
                        }
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Confirm Payout")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDialog = false },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
