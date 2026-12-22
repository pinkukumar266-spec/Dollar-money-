package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.EnrollmentEntity
import com.example.data.local.entity.LessonEntity
import com.example.security.BankValidator
import com.example.ui.util.courseImageRes
import com.example.ui.util.formatInr

const val OFFICIAL_UPI_ID = "8168793732@ptyes"
const val OFFICIAL_UPI_PAYEE_NAME = "Dollar Money"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailScreen(
    course: CourseEntity,
    lessons: List<LessonEntity>,
    isEnrolled: Boolean,
    enrollmentStatus: String? = null,
    enrollmentUtr: String = "",
    completedLessonIds: Set<Long>,
    onBack: () -> Unit,
    onOpenLesson: (LessonEntity) -> Unit,
    onBuyClick: () -> Unit
) {
    BackHandler { onBack() }
    val isPending = enrollmentStatus == com.example.data.repository.DollarMoneyRepository.ENROLLMENT_PENDING
    val isRejected = enrollmentStatus == com.example.data.repository.DollarMoneyRepository.ENROLLMENT_REJECTED

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            TopAppBar(
                title = { Text(text = course.titleEnglish, maxLines = 1) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("course_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            if (!isEnrolled) {
                Surface(
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = when {
                                    isPending -> "Pending Admin Approval"
                                    isRejected -> "Rejected • Resubmit UTR"
                                    else -> "Course Fund Deposit"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isPending -> Color(0xFF9A6700)
                                    isRejected -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = formatInr(course.priceInr),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (isPending) {
                            FilledTonalButton(
                                onClick = {},
                                enabled = false,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("detail_pending_approval_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Waiting Approval")
                            }
                        } else {
                            Button(
                                onClick = onBuyClick,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("detail_buy_now_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LockOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isRejected) "Resubmit UTR" else "Course Fund Deposit")
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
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
                                        colors = listOf(Color.Transparent, Color(0xDD04281B))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(20.dp)
                        ) {
                            Surface(
                                color = Color(0xFFF5B727),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = "${course.titleEnglish} • ${formatInr(course.priceInr)} • +${formatInr(course.dailyIncentiveInr)}/day",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF2B1B00),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = course.titleHindi,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "${course.instructorName} • ${course.durationHindi}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFEBC2)
                            )
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "About This Course (Hindi)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = course.descriptionHindi,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (isPending || isRejected) {
                            Surface(
                                color = if (isPending) Color(0xFFFFF3CD) else MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("course_approval_status_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPending) Icons.Filled.Schedule else Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = if (isPending) Color(0xFF664D03) else MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isPending) {
                                                "Waiting for Admin Approval"
                                            } else {
                                                "Request Rejected by Admin"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isPending) Color(0xFF664D03) else MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = if (isPending) {
                                                "Aapka UTR${if (enrollmentUtr.isNotBlank()) " ($enrollmentUtr)" else ""} Admin ko bhej diya gaya hai. Approve hone ke baad hi sabhi lessons aur daily incentive open honge."
                                            } else {
                                                "Kripya sahi UTR Number ke sath dubara request bhejein."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isPending) Color(0xFF664D03) else MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "What You Will Learn:",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                course.highlightsHindi.split("|").forEach { point ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = point,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Curriculum (${lessons.size} Hindi Lessons)",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                items(lessons, key = { it.id }) { lesson ->
                    val isUnlocked = isEnrolled || lesson.isFreePreview
                    val isCompleted = completedLessonIds.contains(lesson.id)

                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clickable {
                                if (isUnlocked) {
                                    onOpenLesson(lesson)
                                } else if (!isPending) {
                                    onBuyClick()
                                }
                            }
                            .testTag("lesson_item_${lesson.lessonNumber}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isCompleted -> MaterialTheme.colorScheme.primaryContainer
                                            isUnlocked -> MaterialTheme.colorScheme.secondaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        isCompleted -> Icons.Filled.CheckCircle
                                        isUnlocked -> Icons.Filled.PlayCircle
                                        else -> Icons.Filled.Lock
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        isCompleted -> MaterialTheme.colorScheme.primary
                                        isUnlocked -> MaterialTheme.colorScheme.onSecondaryContainer
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Lesson ${lesson.lessonNumber}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (lesson.isFreePreview && !isEnrolled) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "FREE DEMO",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(
                                                    horizontal = 6.dp,
                                                    vertical = 2.dp
                                                )
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = lesson.titleHindi,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${lesson.durationMinutes} min",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonReaderScreen(
    course: CourseEntity,
    lesson: LessonEntity,
    isCompleted: Boolean,
    isEnrolled: Boolean,
    enrollmentStatus: String? = null,
    onToggleComplete: () -> Unit,
    onBuyCourse: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val isPending = enrollmentStatus == com.example.data.repository.DollarMoneyRepository.ENROLLMENT_PENDING

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            TopAppBar(
                title = { Text("Lesson ${lesson.lessonNumber} • ${course.titleEnglish}", maxLines = 1) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("lesson_reader_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = "Module ${lesson.lessonNumber} • ${lesson.durationMinutes} min • Hindi",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Text(
                    text = lesson.titleHindi,
                    style = MaterialTheme.typography.headlineSmall
                )

                Text(
                    text = lesson.summaryHindi,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = lesson.contentHindi,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(18.dp)
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Practical Action Task (Hindi)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = lesson.actionTaskHindi,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                if (isEnrolled) {
                    FilledTonalButton(
                        onClick = onToggleComplete,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("toggle_lesson_complete_button")
                    ) {
                        Icon(
                            imageVector = if (isCompleted) {
                                Icons.Filled.TaskAlt
                            } else {
                                Icons.Filled.RadioButtonUnchecked
                            },
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (isCompleted) {
                                "Lesson Completed (Tap to Undo)"
                            } else {
                                "Mark Lesson Complete"
                            }
                        )
                    }
                } else if (isPending) {
                    FilledTonalButton(
                        onClick = {},
                        enabled = false,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pending Admin Approval")
                    }
                } else {
                    Button(
                        onClick = onBuyCourse,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Course Fund Deposit (${formatInr(course.priceInr)})")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutModalSheet(
    course: CourseEntity,
    onDismiss: () -> Unit,
    onConfirmPayment: (method: String, utrNumber: String, setError: (String) -> Unit) -> Unit
) {
    val methods = listOf(
        "UPI (PhonePe / GPay / Paytm)" to Icons.Filled.QrCode2,
        "Debit / Credit Card" to Icons.Filled.CreditCard,
        "Net Banking" to Icons.Filled.AccountBalance
    )
    var selectedMethod by remember { mutableStateOf(methods.first().first) }
    var utrNumber by remember { mutableStateOf("") }
    var utrError by remember { mutableStateOf<String?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_deposit_banner),
                    contentDescription = "Course Fund Deposit Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x55032116), Color(0xDC043B28))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = "Course Fund Deposit",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pay via UPI • Course unlocks after Admin approval",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFEBC2)
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Image(
                        painter = painterResource(id = courseImageRes(course.id)),
                        contentDescription = course.titleEnglish,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(MaterialTheme.shapes.small)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${course.titleEnglish} (Hindi)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Daily Wallet Return: +${formatInr(course.dailyIncentiveInr)}/day",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = formatInr(course.priceInr),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "Select Payment Method",
                style = MaterialTheme.typography.titleSmall
            )

            methods.forEach { (label, icon: ImageVector) ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (selectedMethod == label) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedMethod = label }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedMethod == label,
                            onClick = { selectedMethod = label }
                        )
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(text = label, style = MaterialTheme.typography.bodyMedium)
                            if (label.startsWith("UPI")) {
                                Text(
                                    text = "Direct secure redirect to UPI app",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (selectedMethod.startsWith("UPI")) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = Color(0xFFEAF7F1),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                            shape = MaterialTheme.shapes.medium
                        )
                        .testTag("official_upi_payment_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Direct UPI Payment",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF043B28),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Tap the button below to pay ${formatInr(course.priceInr)} directly via PhonePe, GPay, or Paytm, then enter your 12-digit UTR number below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF1F4E3B)
                        )
                        Button(
                            onClick = {
                                val note = Uri.encode("Dollar Money ${course.titleEnglish}")
                                val payee = Uri.encode(OFFICIAL_UPI_PAYEE_NAME)
                                val upiUri = Uri.parse(
                                    "upi://pay?pa=$OFFICIAL_UPI_ID&pn=$payee&am=${course.priceInr}&cu=INR&tn=$note"
                                )
                                val intent = Intent(Intent.ACTION_VIEW, upiUri)
                                try {
                                    context.startActivity(
                                        Intent.createChooser(intent, "Pay with UPI App")
                                    )
                                } catch (_: ActivityNotFoundException) {
                                    Toast.makeText(
                                        context,
                                        "No UPI app found. Please install PhonePe, GPay, or Paytm.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pay_now_upi_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenInNew,
                                contentDescription = "Pay via UPI App",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Pay ${formatInr(course.priceInr)} via UPI App")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = utrNumber,
                onValueChange = { raw ->
                    utrNumber = raw.uppercase().filter { it.isLetterOrDigit() }.take(22)
                    utrError = null
                },
                label = { Text("UTR Number") },
                placeholder = { Text("Enter 12-digit UTR / Reference No.") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.ReceiptLong,
                        contentDescription = null
                    )
                },
                isError = utrError != null,
                supportingText = {
                    Text(
                        text = utrError
                            ?: "Enter your UPI / Bank UTR number (10–22 letters or digits, e.g. 435219876543)"
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_utr_input")
            )

            Button(
                onClick = {
                    val normalized = BankValidator.normalizeUtr(utrNumber)
                    if (!BankValidator.isValidUtr(normalized)) {
                        utrError =
                            "Please enter a valid UTR Number (10 to 22 letters/digits, e.g. 12-digit UPI UTR)."
                    } else {
                        onConfirmPayment(selectedMethod, normalized) { err ->
                            utrError = err
                        }
                    }
                },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_checkout_payment_button")
            ) {
                Text("Submit Deposit for Admin Approval (${formatInr(course.priceInr)})")
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun PurchaseSuccessDialog(
    enrollment: EnrollmentEntity,
    courseTitle: String,
    onDismiss: () -> Unit,
    onStartLearning: () -> Unit
) {
    val isApproved = enrollment.status == com.example.data.repository.DollarMoneyRepository.ENROLLMENT_APPROVED
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (isApproved) Icons.Filled.CheckCircle else Icons.Filled.Schedule,
                contentDescription = null,
                tint = if (isApproved) MaterialTheme.colorScheme.primary else Color(0xFFD99000),
                modifier = Modifier.size(44.dp)
            )
        },
        title = {
            Text(
                if (isApproved) "Course Unlocked!" else "Sent for Admin Approval!"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isApproved) {
                        "$courseTitle is now active in your Member account."
                    } else {
                        "Aapki $courseTitle Course Fund Deposit request Admin ko approval ke liye bhej di gayi hai. Admin approve karne ke baad hi course aur daily incentive open honge."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Course Fund Deposit: ${formatInr(enrollment.amountPaidInr)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isApproved) {
                        "Daily Wallet Return: +${formatInr(enrollment.dailyIncentiveInr)}/day (Active)"
                    } else {
                        "Daily Wallet Return: +${formatInr(enrollment.dailyIncentiveInr)}/day (Starts after approval)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isApproved) MaterialTheme.colorScheme.primary else Color(0xFF9A6700),
                    fontWeight = FontWeight.Bold
                )
                if (enrollment.utrNumber.isNotBlank()) {
                    Text(
                        text = "UTR No: ${enrollment.utrNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Status: ${enrollment.status} • Ref: ${enrollment.transactionRef}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = if (isApproved) onStartLearning else onDismiss,
                modifier = Modifier.testTag("purchase_success_start_button")
            ) {
                Text(if (isApproved) "Start Learning" else "OK, Got It")
            }
        },
        dismissButton = if (isApproved) {
            {
                FilledTonalButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        } else {
            null
        }
    )
}
