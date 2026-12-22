package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.remote.BroadcastUpdateItem
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.BankAccountEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.EnrollmentEntity
import com.example.data.local.entity.LessonEntity
import com.example.data.local.entity.ReferralLevelEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletTransactionEntity
import com.example.data.local.entity.WithdrawalRequestEntity
import com.example.data.repository.DollarMoneyRepository
import com.example.domain.MemberNetworkStats
import com.example.domain.ReferralMatrixEngine
import com.example.ui.util.courseImageRes
import com.example.ui.util.formatDateTime
import com.example.ui.util.formatInr
import com.example.ui.viewmodel.MemberNavTab
import com.example.ui.viewmodel.WithdrawalFormState

@Composable
fun MemberHomeScreen(
    user: UserEntity,
    courses: List<CourseEntity>,
    lessons: List<LessonEntity>,
    enrollments: List<EnrollmentEntity>,
    walletTransactions: List<WalletTransactionEntity>,
    savedBankAccount: BankAccountEntity?,
    withdrawals: List<WithdrawalRequestEntity>,
    allMembers: List<UserEntity>,
    referralLevels: List<ReferralLevelEntity>,
    directReferralBonusInr: Int,
    fundedMemberIds: Set<Long>,
    walletBalanceInr: Int,
    totalEarnedInr: Int,
    reservedWithdrawalsInr: Int,
    dailyIncentiveTotalInr: Int,
    completedLessonIds: Set<Long>,
    selectedTab: MemberNavTab,
    withdrawalForm: WithdrawalFormState,
    onSelectTab: (MemberNavTab) -> Unit,
    onOpenCourse: (String) -> Unit,
    onBuyCourse: (CourseEntity) -> Unit,
    onRefreshWallet: () -> Unit,
    onOpenWithdrawPanel: () -> Unit,
    onCloseWithdrawPanel: () -> Unit,
    onWithdrawBankingNameChange: (String) -> Unit,
    onWithdrawAccountNumberChange: (String) -> Unit,
    onWithdrawIfscChange: (String) -> Unit,
    onWithdrawAmountChange: (String) -> Unit,
    onSubmitWithdrawal: () -> Unit,
    onSaveBankDetails: (
        bankingName: String,
        accountNumber: String,
        ifscCode: String,
        onResult: (String?) -> Unit
    ) -> Unit,
    onNotify: (String) -> Unit,
    onLogout: () -> Unit,
    broadcastUpdates: List<BroadcastUpdateItem> = emptyList()
) {
    var showUpdatesDialog by remember { mutableStateOf(false) }
    val enrollmentByCourseId = enrollments.associateBy { it.courseId }
    val enrolledCourseIds = enrollments
        .filter { it.status == DollarMoneyRepository.ENROLLMENT_APPROVED }
        .map { it.courseId }
        .toSet()
    val ownNetworkStats = remember(user.id, allMembers, fundedMemberIds, referralLevels) {
        ReferralMatrixEngine.computeMemberNetworkStats(
            memberId = user.id,
            members = allMembers,
            fundedUserIds = fundedMemberIds,
            levels = referralLevels
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == MemberNavTab.EXPLORE,
                            onClick = { onSelectTab(MemberNavTab.EXPLORE) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == MemberNavTab.EXPLORE) {
                                        Icons.Filled.School
                                    } else {
                                        Icons.Outlined.School
                                    },
                                    contentDescription = "Courses"
                                )
                            },
                            label = { Text("Courses") },
                            modifier = Modifier.testTag("nav_tab_explore")
                        )
                        NavigationBarItem(
                            selected = selectedTab == MemberNavTab.MY_COURSES,
                            onClick = { onSelectTab(MemberNavTab.MY_COURSES) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == MemberNavTab.MY_COURSES) {
                                        Icons.Filled.ShoppingCart
                                    } else {
                                        Icons.Outlined.ShoppingCart
                                    },
                                    contentDescription = "My Courses"
                                )
                            },
                            label = { Text("My Courses") },
                            modifier = Modifier.testTag("nav_tab_my_courses")
                        )
                        NavigationBarItem(
                            selected = selectedTab == MemberNavTab.TEAM,
                            onClick = { onSelectTab(MemberNavTab.TEAM) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == MemberNavTab.TEAM) {
                                        Icons.Filled.Groups
                                    } else {
                                        Icons.Outlined.Groups
                                    },
                                    contentDescription = "Team"
                                )
                            },
                            label = { Text("Team") },
                            modifier = Modifier.testTag("nav_tab_team")
                        )
                        NavigationBarItem(
                            selected = selectedTab == MemberNavTab.WALLET,
                            onClick = { onSelectTab(MemberNavTab.WALLET) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == MemberNavTab.WALLET) {
                                        Icons.Filled.AccountBalanceWallet
                                    } else {
                                        Icons.Outlined.AccountBalanceWallet
                                    },
                                    contentDescription = "Wallet"
                                )
                            },
                            label = { Text("Wallet") },
                            modifier = Modifier.testTag("nav_tab_wallet")
                        )
                        NavigationBarItem(
                            selected = selectedTab == MemberNavTab.PROFILE,
                            onClick = { onSelectTab(MemberNavTab.PROFILE) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == MemberNavTab.PROFILE) {
                                        Icons.Filled.Person
                                    } else {
                                        Icons.Outlined.Person
                                    },
                                    contentDescription = "Profile"
                                )
                            },
                            label = { Text("Profile") },
                            modifier = Modifier.testTag("nav_tab_profile")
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
                            selected = selectedTab == MemberNavTab.EXPLORE,
                            onClick = { onSelectTab(MemberNavTab.EXPLORE) },
                            icon = { Icon(Icons.Filled.School, contentDescription = "Courses") },
                            label = { Text("Courses") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == MemberNavTab.MY_COURSES,
                            onClick = { onSelectTab(MemberNavTab.MY_COURSES) },
                            icon = {
                                Icon(Icons.Filled.ShoppingCart, contentDescription = "My Courses")
                            },
                            label = { Text("My Courses") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == MemberNavTab.TEAM,
                            onClick = { onSelectTab(MemberNavTab.TEAM) },
                            icon = { Icon(Icons.Filled.Groups, contentDescription = "Team") },
                            label = { Text("Team") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == MemberNavTab.WALLET,
                            onClick = { onSelectTab(MemberNavTab.WALLET) },
                            icon = {
                                Icon(
                                    Icons.Filled.AccountBalanceWallet,
                                    contentDescription = "Wallet"
                                )
                            },
                            label = { Text("Wallet") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == MemberNavTab.PROFILE,
                            onClick = { onSelectTab(MemberNavTab.PROFILE) },
                            icon = { Icon(Icons.Filled.Person, contentDescription = "Profile") },
                            label = { Text("Profile") }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (selectedTab) {
                        MemberNavTab.EXPLORE -> ExploreCoursesTab(
                            user = user,
                            courses = courses,
                            lessons = lessons,
                            enrolledCourseIds = enrolledCourseIds,
                            enrollmentStatusByCourseId = enrollmentByCourseId.mapValues { it.value.status },
                            walletBalanceInr = walletBalanceInr,
                            dailyIncentiveTotalInr = dailyIncentiveTotalInr,
                            completedLessonIds = completedLessonIds,
                            ownNetworkStats = ownNetworkStats,
                            broadcastUpdates = broadcastUpdates,
                            onOpenUpdates = { showUpdatesDialog = true },
                            onOpenCourse = onOpenCourse,
                            onBuyCourse = onBuyCourse,
                            onOpenWallet = { onSelectTab(MemberNavTab.WALLET) },
                            onOpenTeam = { onSelectTab(MemberNavTab.TEAM) },
                            onLogout = onLogout
                        )
                        MemberNavTab.MY_COURSES -> MyCoursesTab(
                            courses = courses,
                            lessons = lessons,
                            enrollments = enrollments,
                            completedLessonIds = completedLessonIds,
                            onOpenCourse = onOpenCourse,
                            onBrowseCourses = { onSelectTab(MemberNavTab.EXPLORE) }
                        )
                        MemberNavTab.TEAM -> MemberTeamTab(
                            user = user,
                            allMembers = allMembers,
                            referralLevels = referralLevels,
                            directReferralBonusInr = directReferralBonusInr,
                            fundedMemberIds = fundedMemberIds,
                            walletTransactions = walletTransactions,
                            onNotify = onNotify
                        )
                        MemberNavTab.WALLET -> MemberWalletTab(
                            user = user,
                            courses = courses,
                            enrollments = enrollments,
                            walletTransactions = walletTransactions,
                            savedBankAccount = savedBankAccount,
                            withdrawals = withdrawals,
                            walletBalanceInr = walletBalanceInr,
                            totalEarnedInr = totalEarnedInr,
                            reservedWithdrawalsInr = reservedWithdrawalsInr,
                            dailyIncentiveTotalInr = dailyIncentiveTotalInr,
                            onRefreshWallet = onRefreshWallet,
                            onOpenWithdrawPanel = onOpenWithdrawPanel,
                            onSaveBankDetails = onSaveBankDetails,
                            onBrowseCourses = { onSelectTab(MemberNavTab.EXPLORE) }
                        )
                        MemberNavTab.PROFILE -> MemberProfileTab(
                            user = user,
                            courses = courses,
                            enrollments = enrollments,
                            walletBalanceInr = walletBalanceInr,
                            dailyIncentiveTotalInr = dailyIncentiveTotalInr,
                            completedLessonIds = completedLessonIds,
                            directReferralBonusInr = directReferralBonusInr,
                            ownNetworkStats = ownNetworkStats,
                            onOpenWallet = { onSelectTab(MemberNavTab.WALLET) },
                            onOpenTeam = { onSelectTab(MemberNavTab.TEAM) },
                            onLogout = onLogout
                        )
                    }
                }
            }
        }
    }

    if (withdrawalForm.isSheetOpen) {
        WithdrawModalSheet(
            formState = withdrawalForm,
            availableBalanceInr = walletBalanceInr,
            onDismiss = onCloseWithdrawPanel,
            onBankingNameChange = onWithdrawBankingNameChange,
            onAccountNumberChange = onWithdrawAccountNumberChange,
            onIfscChange = onWithdrawIfscChange,
            onAmountChange = onWithdrawAmountChange,
            onSubmitWithdrawal = onSubmitWithdrawal
        )
    }

    if (showUpdatesDialog) {
        LiveUpdatesFeedDialog(
            updates = broadcastUpdates,
            onDismiss = { showUpdatesDialog = false }
        )
    }
}

@Composable
private fun ExploreCoursesTab(
    user: UserEntity,
    courses: List<CourseEntity>,
    lessons: List<LessonEntity>,
    enrolledCourseIds: Set<String>,
    enrollmentStatusByCourseId: Map<String, String>,
    walletBalanceInr: Int,
    dailyIncentiveTotalInr: Int,
    completedLessonIds: Set<Long>,
    ownNetworkStats: MemberNetworkStats,
    broadcastUpdates: List<BroadcastUpdateItem>,
    onOpenUpdates: () -> Unit,
    onOpenCourse: (String) -> Unit,
    onBuyCourse: (CourseEntity) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenTeam: () -> Unit,
    onLogout: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.img_brand_hero),
                    contentDescription = "Dollar Money Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x6603291B), Color(0xDC055439))
                            )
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
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.5.dp, Color(0xFFF5B727), RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Dollar Money",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "Welcome, ${user.fullName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFFEBC2)
                                )
                            }
                        }

                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier.testTag("member_logout_icon_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Logout",
                                tint = Color.White
                            )
                        }
                    }

                    // Clickable Member Wallet Summary Strip
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenWallet)
                            .testTag("home_wallet_strip")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = Color(0xFFF5B727),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Member Wallet: ${formatInr(walletBalanceInr)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Daily Incentive: +${formatInr(dailyIncentiveTotalInr)}/day • Active: ${enrolledCourseIds.size}/${courses.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFFFEBC2)
                                    )
                                }
                            }
                            Surface(
                                color = Color(0xFFF5B727),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = "View Wallet",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF2B1B00),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    // Clickable Live Team & Level Growth Cycle Strip
                    LiveHomeCycleStrip(
                        referralCode = user.referralCode.ifBlank {
                            ReferralMatrixEngine.defaultReferralCodeForUser(user.id)
                        },
                        stats = ownNetworkStats,
                        onOpenTeam = onOpenTeam
                    )
                }
            }
        }

        item {
            LiveUpdatesBannerCard(
                updates = broadcastUpdates,
                onOpenAllUpdates = onOpenUpdates,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .clickable(onClick = onOpenTeam)
                    .testTag("home_prizes_showcase_card")
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_prizes_showcase),
                            contentDescription = "Team Level Prizes: Fridge, Washing Machine, Bike and Bicycle",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            color = Color(0xFF043D29),
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                                .border(1.dp, Color(0xFFF5B727), RoundedCornerShape(50.dp))
                        ) {
                            Text(
                                text = "TEAM REWARDS & PRIZES",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF5B727),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF043B28))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bike, Fridge, Washing Machine & Bicycle",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Build your team to unlock cash bonuses & grand gifts",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFEBC2)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = Color(0xFFF5B727),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = "View Prizes",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF2B1B00),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = "Courses & Daily Return Plans",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Make a Course Fund Deposit to unlock Hindi lessons and earn daily return incentives in your Wallet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(courses, key = { it.id }) { course ->
            val courseLessons = lessons.filter { it.courseId == course.id }
            val completedCount = courseLessons.count { completedLessonIds.contains(it.id) }
            val isEnrolled = enrolledCourseIds.contains(course.id)
            val enrollmentStatus = enrollmentStatusByCourseId[course.id]

            CourseCatalogCard(
                course = course,
                lessonCount = courseLessons.size,
                completedCount = completedCount,
                isEnrolled = isEnrolled,
                enrollmentStatus = enrollmentStatus,
                onOpenCourse = { onOpenCourse(course.id) },
                onBuyCourse = { onBuyCourse(course) },
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}

@Composable
private fun CourseCatalogCard(
    course: CourseEntity,
    lessonCount: Int,
    completedCount: Int,
    isEnrolled: Boolean,
    enrollmentStatus: String? = null,
    onOpenCourse: () -> Unit,
    onBuyCourse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPending = enrollmentStatus == DollarMoneyRepository.ENROLLMENT_PENDING
    val isRejected = enrollmentStatus == DollarMoneyRepository.ENROLLMENT_REJECTED
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenCourse)
            .testTag("course_card_${course.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
            ) {
                Image(
                    painter = painterResource(id = courseImageRes(course.id)),
                    contentDescription = course.titleEnglish,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xCC061A12))
                            )
                        )
                )

                // Daily Incentive Badge (top-left)
                Surface(
                    color = Color(0xFF043D29),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .border(1.dp, Color(0xFFF5B727), RoundedCornerShape(50.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TrendingUp,
                            contentDescription = null,
                            tint = Color(0xFFF5B727),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+${formatInr(course.dailyIncentiveInr)}/day",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFF5B727),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Price or Enrolled/Pending Pill (top-right)
                Surface(
                    color = when {
                        isEnrolled -> MaterialTheme.colorScheme.primary
                        isPending -> Color(0xFFFFF3CD)
                        isRejected -> MaterialTheme.colorScheme.errorContainer
                        else -> Color(0xFFF5B727)
                    },
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when {
                            isEnrolled -> {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Unlocked",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            isPending -> {
                                Text(
                                    text = "Pending Approval",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF664D03),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            isRejected -> {
                                Text(
                                    text = "Rejected",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            else -> {
                                Text(
                                    text = formatInr(course.priceInr),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF2B1B00),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Title overlay
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "${course.titleEnglish.uppercase()} • HINDI COURSE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF5B727),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = course.titleHindi,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = course.subtitleHindi,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "$lessonCount Hindi Lessons",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Daily Return: ${formatInr(course.dailyIncentiveInr)}/day",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                if (isEnrolled && lessonCount > 0) {
                    val progress = completedCount.toFloat() / lessonCount.toFloat()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Course Progress",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "$completedCount / $lessonCount Completed",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenCourse,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(48.dp)
                            .testTag("view_course_${course.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isEnrolled) "Open" else "Free Demo",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isPending) {
                        FilledTonalButton(
                            onClick = onOpenCourse,
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1.45f)
                                .height(48.dp)
                                .testTag("pending_course_${course.id}")
                        ) {
                            Text(
                                text = "Waiting Approval",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (!isEnrolled) {
                        Button(
                            onClick = onBuyCourse,
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1.45f)
                                .height(48.dp)
                                .testTag("buy_course_${course.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isRejected) "Resubmit UTR" else "Course Fund Deposit",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onOpenCourse,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1.15f)
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Continue")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyCoursesTab(
    courses: List<CourseEntity>,
    lessons: List<LessonEntity>,
    enrollments: List<EnrollmentEntity>,
    completedLessonIds: Set<Long>,
    onOpenCourse: (String) -> Unit,
    onBrowseCourses: () -> Unit
) {
    val enrolledMap = enrollments.associateBy { it.courseId }
    val ownedCourses = courses.filter { enrolledMap.containsKey(it.id) }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_team_build_network),
                    contentDescription = "Course Fund Deposits Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x26021E14), Color(0xCC043B28))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "My Course Fund Deposits",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "All your unlocked Hindi courses and UTR deposit receipts",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFFEBC2)
                    )
                }
            }
        }

        if (ownedCourses.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Text(
                            text = "No Course Fund Deposits Yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Choose from Digital Marketing (₹1,099), Share Market (₹2,099), Team Work (₹2,999), or Save Money (₹3,999) in Hindi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onBrowseCourses,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Browse Courses")
                        }
                    }
                }
            }
        } else {
            items(ownedCourses, key = { it.id }) { course ->
                val enrollment = enrolledMap[course.id]
                val isApproved = enrollment?.status == DollarMoneyRepository.ENROLLMENT_APPROVED
                val isPending = enrollment?.status == DollarMoneyRepository.ENROLLMENT_PENDING
                val courseLessons = lessons.filter { it.courseId == course.id }
                val completedCount = courseLessons.count { completedLessonIds.contains(it.id) }
                val progress = if (courseLessons.isEmpty() || !isApproved) 0f else {
                    completedCount.toFloat() / courseLessons.size.toFloat()
                }

                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCourse(course.id) }
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = courseImageRes(course.id)),
                                contentDescription = course.titleEnglish,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(MaterialTheme.shapes.medium)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${course.titleEnglish} (${course.titleHindi})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Surface(
                                    color = when {
                                        isApproved -> MaterialTheme.colorScheme.primaryContainer
                                        isPending -> Color(0xFFFFF3CD)
                                        else -> MaterialTheme.colorScheme.errorContainer
                                    },
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isApproved -> "APPROVED • UNLOCKED"
                                            isPending -> "PENDING ADMIN APPROVAL"
                                            else -> "REJECTED • RESUBMIT UTR"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            isApproved -> MaterialTheme.colorScheme.onPrimaryContainer
                                            isPending -> Color(0xFF664D03)
                                            else -> MaterialTheme.colorScheme.onErrorContainer
                                        },
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = if (isApproved) {
                                        "$completedCount / ${courseLessons.size} Lessons Completed"
                                    } else {
                                        "Admin approve hone ke baad course open hoga"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isApproved) MaterialTheme.colorScheme.primary else Color(0xFF9A6700)
                                )
                                if (enrollment != null) {
                                    val utrPart = if (enrollment.utrNumber.isNotBlank()) {
                                        "UTR: ${enrollment.utrNumber} • "
                                    } else {
                                        ""
                                    }
                                    Text(
                                        text = "${utrPart}Receipt: ${enrollment.transactionRef} • +${formatInr(enrollment.dailyIncentiveInr)}/day",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (isApproved) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Button(
                                onClick = { onOpenCourse(course.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Continue Learning")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onOpenCourse(course.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(if (isPending) "View Request Status" else "Open & Resubmit UTR")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberProfileTab(
    user: UserEntity,
    courses: List<CourseEntity>,
    enrollments: List<EnrollmentEntity>,
    walletBalanceInr: Int,
    dailyIncentiveTotalInr: Int,
    completedLessonIds: Set<Long>,
    directReferralBonusInr: Int,
    ownNetworkStats: MemberNetworkStats,
    onOpenWallet: () -> Unit,
    onOpenTeam: () -> Unit,
    onLogout: () -> Unit
) {
    val courseMap = courses.associateBy { it.id }
    val referralCode = user.referralCode.ifBlank {
        ReferralMatrixEngine.defaultReferralCodeForUser(user.id)
    }
    val currentLevelNum = ownNetworkStats.unlockedLevels.lastOrNull()?.levelNumber ?: 0

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallet_rewards_banner),
                        contentDescription = "Member Profile Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x66032C1E), Color(0xDC06593D))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF5B727)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = user.fullName.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFF2B1B00),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = user.fullName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified Member",
                                    tint = Color(0xFFF5B727),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = user.mobile ?: user.email ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFFFEBC2)
                            )
                            Text(
                                text = "Member ID: #DM-${1000 + user.id} • Ref: $referralCode",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.2f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatInr(walletBalanceInr),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFFF5B727)
                            )
                            Text(
                                text = "Wallet (+${formatInr(dailyIncentiveTotalInr)}/d)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val approvedCount = enrollments.count {
                                it.status == DollarMoneyRepository.ENROLLMENT_APPROVED
                            }
                            Text(
                                text = "$approvedCount",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFFF5B727)
                            )
                            Text(
                                text = "Courses Owned",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "L$currentLevelNum",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFFF5B727)
                            )
                            Text(
                                text = "${ownNetworkStats.totalMatrixTeamCount} Team",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
                }
            }
        }

        item {
            LiveHomeCycleStrip(
                referralCode = referralCode,
                stats = ownNetworkStats,
                onOpenTeam = onOpenTeam,
                darkContainer = false
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = onOpenWallet,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Member Wallet (${formatInr(walletBalanceInr)})")
                }

                Button(
                    onClick = onOpenTeam,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Referral Link (+${formatInr(directReferralBonusInr)}/deposit)")
                }
            }
        }

        item {
            Text(
                text = "Course Fund Deposit Receipts",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (enrollments.isEmpty()) {
            item {
                Text(
                    text = "No course fund deposit receipts yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(enrollments, key = { it.id }) { item ->
                val courseTitle = courseMap[item.courseId]?.titleEnglish ?: item.courseId
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(text = courseTitle, style = MaterialTheme.typography.titleSmall)
                                Surface(
                                    color = when (item.status) {
                                        DollarMoneyRepository.ENROLLMENT_APPROVED -> MaterialTheme.colorScheme.primaryContainer
                                        DollarMoneyRepository.ENROLLMENT_PENDING -> Color(0xFFFFF3CD)
                                        else -> MaterialTheme.colorScheme.errorContainer
                                    },
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        text = item.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when (item.status) {
                                            DollarMoneyRepository.ENROLLMENT_APPROVED -> MaterialTheme.colorScheme.onPrimaryContainer
                                            DollarMoneyRepository.ENROLLMENT_PENDING -> Color(0xFF664D03)
                                            else -> MaterialTheme.colorScheme.onErrorContainer
                                        },
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            val utrPart = if (item.utrNumber.isNotBlank()) {
                                "UTR: ${item.utrNumber} • "
                            } else {
                                ""
                            }
                            Text(
                                text = "${item.paymentMethod} • ${utrPart}Ref: ${item.transactionRef} • +${formatInr(item.dailyIncentiveInr)}/day",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatDateTime(item.purchasedAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = formatInr(item.amountPaidInr),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onLogout,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("member_logout_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Logout")
            }
        }
    }
}

@Composable
private fun LiveHomeCycleStrip(
    referralCode: String,
    stats: MemberNetworkStats,
    onOpenTeam: () -> Unit,
    darkContainer: Boolean = true
) {
    val currentLevelNum = stats.unlockedLevels.lastOrNull()?.levelNumber ?: 0
    val nextLevel = stats.nextLevel
    val prevReq = stats.unlockedLevels.lastOrNull()?.requiredMembers ?: 0
    val rawProgress = if (nextLevel != null) {
        val span = (nextLevel.requiredMembers - prevReq).coerceAtLeast(1)
        ((stats.totalMatrixTeamCount - prevReq).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(stiffness = 220f),
        label = "home_live_cycle"
    )
    val bgColor = if (darkContainer) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
    val titleColor = if (darkContainer) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (darkContainer) Color(0xFFFFEBC2) else MaterialTheme.colorScheme.onSurfaceVariant
    val ringColor = if (darkContainer) Color(0xFFF5B727) else MaterialTheme.colorScheme.primary
    val trackColor = if (darkContainer) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant

    Surface(
        color = bgColor,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = if (darkContainer) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenTeam)
            .testTag("home_live_team_cycle_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 5.dp.toPx()
                        val inset = strokeWidth / 2f
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "L$currentLevelNum",
                        style = MaterialTheme.typography.labelMedium,
                        color = ringColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Live Team Cycle • $referralCode",
                            style = MaterialTheme.typography.titleSmall,
                            color = titleColor,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        LivePulseChip(label = "LIVE")
                    }
                    val nextNote = if (nextLevel != null) {
                        "Next L${nextLevel.levelNumber}: ${stats.totalMatrixTeamCount}/${nextLevel.requiredMembers}"
                    } else {
                        "All 10 Levels Complete!"
                    }
                    Text(
                        text = "Team: ${stats.totalMatrixTeamCount} • Slots: ${stats.directMatrixChildren.size}/3 • $nextNote",
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = Color(0xFFF5B727),
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(
                    text = "Cycle",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF2B1B00),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}
