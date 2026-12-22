package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.EmojiEvents
import com.example.data.local.dao.EnrollmentWithDetails
import com.example.data.local.dao.WithdrawalWithMember
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.LessonEntity
import com.example.data.local.entity.ReferralLevelEntity
import com.example.data.local.entity.UserEntity
import com.example.data.repository.DollarMoneyRepository
import com.example.domain.ReferralMatrixEngine
import com.example.ui.util.formatInr

@Composable
fun CourseEditorDialog(
    existingCourse: CourseEntity?,
    onDismiss: () -> Unit,
    onSave: (
        titleEnglish: String,
        titleHindi: String,
        subtitleHindi: String,
        priceInr: Int,
        dailyIncentiveInr: Int,
        applyToExistingEnrollments: Boolean,
        setError: (String) -> Unit
    ) -> Unit
) {
    var titleEnglish by remember { mutableStateOf(existingCourse?.titleEnglish ?: "") }
    var titleHindi by remember { mutableStateOf(existingCourse?.titleHindi ?: "") }
    var subtitleHindi by remember { mutableStateOf(existingCourse?.subtitleHindi ?: "") }
    var priceStr by remember { mutableStateOf((existingCourse?.priceInr ?: 1099).toString()) }
    var incentiveStr by remember {
        mutableStateOf((existingCourse?.dailyIncentiveInr ?: 30).toString())
    }
    var applyToExisting by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.School, contentDescription = null) },
        title = {
            Text(
                if (existingCourse == null) "Add New Course Plan" else "Edit ${existingCourse.titleEnglish}"
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titleEnglish,
                    onValueChange = { titleEnglish = it; errorMsg = null },
                    label = { Text("Course Title (English)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_course_title_en_input")
                )
                OutlinedTextField(
                    value = titleHindi,
                    onValueChange = { titleHindi = it; errorMsg = null },
                    label = { Text("Course Title (Hindi)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_course_title_hi_input")
                )
                OutlinedTextField(
                    value = subtitleHindi,
                    onValueChange = { subtitleHindi = it; errorMsg = null },
                    label = { Text("Short Subtitle (Hindi)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                // Course Price with - / + steppers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            val current = priceStr.toIntOrNull() ?: 0
                            priceStr = (current - 100).coerceAtLeast(1).toString()
                            errorMsg = null
                        }
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease price by ₹100")
                    }
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = {
                            priceStr = it.filter { ch -> ch.isDigit() }
                            errorMsg = null
                        },
                        label = { Text("Course Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_course_price_input")
                    )
                    IconButton(
                        onClick = {
                            val current = priceStr.toIntOrNull() ?: 0
                            priceStr = (current + 100).toString()
                            errorMsg = null
                        }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase price by ₹100")
                    }
                }

                // Daily Return Incentive with - / + steppers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            val current = incentiveStr.toIntOrNull() ?: 0
                            incentiveStr = (current - 10).coerceAtLeast(0).toString()
                            errorMsg = null
                        }
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease incentive by ₹10")
                    }
                    OutlinedTextField(
                        value = incentiveStr,
                        onValueChange = {
                            incentiveStr = it.filter { ch -> ch.isDigit() }
                            errorMsg = null
                        },
                        label = { Text("Daily Incentive (₹/day)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_course_incentive_input")
                    )
                    IconButton(
                        onClick = {
                            val current = incentiveStr.toIntOrNull() ?: 0
                            incentiveStr = (current + 10).toString()
                            errorMsg = null
                        }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase incentive by ₹10")
                    }
                }

                if (existingCourse != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = applyToExisting,
                            onCheckedChange = { applyToExisting = it }
                        )
                        Text(
                            text = "Apply new daily incentive to already enrolled members",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceStr.toIntOrNull() ?: 0
                    val incentive = incentiveStr.toIntOrNull() ?: 0
                    onSave(
                        titleEnglish,
                        titleHindi,
                        subtitleHindi,
                        price,
                        incentive,
                        applyToExisting
                    ) { err -> errorMsg = err }
                },
                modifier = Modifier.testTag("admin_save_course_button")
            ) {
                Text(if (existingCourse == null) "Create Course" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun LessonEditorDialog(
    course: CourseEntity,
    existingLesson: LessonEntity?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        durationMinutes: Int,
        summary: String,
        content: String,
        actionTask: String,
        isFreePreview: Boolean,
        setError: (String) -> Unit
    ) -> Unit
) {
    var title by remember { mutableStateOf(existingLesson?.titleHindi ?: "") }
    var durationStr by remember {
        mutableStateOf((existingLesson?.durationMinutes ?: 35).toString())
    }
    var summary by remember { mutableStateOf(existingLesson?.summaryHindi ?: "") }
    var content by remember { mutableStateOf(existingLesson?.contentHindi ?: "") }
    var actionTask by remember { mutableStateOf(existingLesson?.actionTaskHindi ?: "") }
    var isFreePreview by remember { mutableStateOf(existingLesson?.isFreePreview ?: false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null) },
        title = {
            Text(
                if (existingLesson == null) {
                    "Add Hindi Lesson to ${course.titleEnglish}"
                } else {
                    "Edit Lesson ${existingLesson.lessonNumber}"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Lesson Title (in Hindi)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = durationStr,
                    onValueChange = { durationStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Duration (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it; errorMsg = null },
                    label = { Text("Short Summary (in Hindi)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it; errorMsg = null },
                    label = { Text("Full Lesson Content (in Hindi)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = actionTask,
                    onValueChange = { actionTask = it },
                    label = { Text("Practical Task (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (existingLesson != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Free Demo Preview", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isFreePreview, onCheckedChange = { isFreePreview = it })
                    }
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minutes = durationStr.toIntOrNull() ?: 30
                    onSave(title, minutes, summary, content, actionTask, isFreePreview) { err ->
                        errorMsg = err
                    }
                }
            ) {
                Text(if (existingLesson == null) "Add Lesson" else "Save Lesson")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun MemberEditorDialog(
    member: UserEntity,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        emailOrMobile: String,
        newPasswordOptional: String,
        setError: (String) -> Unit
    ) -> Unit
) {
    var fullName by remember { mutableStateOf(member.fullName) }
    var contact by remember { mutableStateOf(member.mobile ?: member.email ?: "") }
    var newPassword by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Person, contentDescription = null) },
        title = { Text("Edit Member (#DM-${1000 + member.id})") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; errorMsg = null },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it; errorMsg = null },
                    label = { Text("Email or 10-digit Mobile") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; errorMsg = null },
                    label = { Text("Reset Password (leave blank to keep)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(fullName, contact, newPassword) { err -> errorMsg = err }
                },
                modifier = Modifier.testTag("admin_save_member_button")
            ) {
                Text("Save Member")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun WalletIncentiveAdjustDialog(
    member: UserEntity,
    currentAvailableBalanceInr: Int,
    onDismiss: () -> Unit,
    onApply: (amountDeltaInr: Int, reasonNote: String, setError: (String) -> Unit) -> Unit
) {
    var modeIndex by remember { mutableIntStateOf(0) } // 0 = Increase (+), 1 = Decrease (-)
    var amountStr by remember { mutableStateOf("100") }
    var reason by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.TrendingUp, contentDescription = null) },
        title = { Text("Adjust Incentive for ${member.fullName}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Current Available Wallet Balance: ${formatInr(currentAvailableBalanceInr)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = modeIndex == 0,
                        onClick = { modeIndex = 0; errorMsg = null },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) {
                        Text("Increase (+)")
                    }
                    SegmentedButton(
                        selected = modeIndex == 1,
                        onClick = { modeIndex = 1; errorMsg = null },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) {
                        Text("Decrease (-)")
                    }
                }

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = {
                        amountStr = it.filter { ch -> ch.isDigit() }
                        errorMsg = null
                    },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_wallet_adjust_amount_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(50, 100, 500).forEach { preset ->
                        FilterChip(
                            selected = amountStr == preset.toString(),
                            onClick = { amountStr = preset.toString(); errorMsg = null },
                            label = { Text(if (modeIndex == 0) "+₹$preset" else "-₹$preset") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it; errorMsg = null },
                    label = { Text("Reason / Note (Optional)") },
                    placeholder = { Text("e.g. Performance bonus or correction") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val raw = amountStr.toIntOrNull() ?: 0
                    val delta = if (modeIndex == 0) raw else -raw
                    onApply(delta, reason) { err -> errorMsg = err }
                },
                modifier = Modifier.testTag("admin_apply_wallet_adjust_button")
            ) {
                Text(if (modeIndex == 0) "Credit Incentive" else "Deduct Balance")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrantCoursePaymentDialog(
    members: List<UserEntity>,
    courses: List<CourseEntity>,
    onDismiss: () -> Unit,
    onGrant: (
        userId: Long,
        course: CourseEntity,
        amountPaidInr: Int,
        dailyIncentiveInr: Int,
        paymentMethod: String,
        utrNumber: String,
        setError: (String) -> Unit
    ) -> Unit
) {
    var selectedMember by remember { mutableStateOf(members.firstOrNull()) }
    var selectedCourse by remember { mutableStateOf(courses.firstOrNull()) }
    var memberMenuExpanded by remember { mutableStateOf(false) }
    var courseMenuExpanded by remember { mutableStateOf(false) }
    var amountStr by remember { mutableStateOf((courses.firstOrNull()?.priceInr ?: 1099).toString()) }
    var incentiveStr by remember {
        mutableStateOf((courses.firstOrNull()?.dailyIncentiveInr ?: 30).toString())
    }
    var paymentMethod by remember { mutableStateOf("Admin Approved") }
    var utrNumber by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Payments, contentDescription = null) },
        title = { Text("Approve / Record Course Fund Deposit") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (members.isEmpty() || courses.isEmpty()) {
                    Text("At least one registered member and one course are required.")
                } else {
                    ExposedDropdownMenuBox(
                        expanded = memberMenuExpanded,
                        onExpandedChange = { memberMenuExpanded = !memberMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedMember?.let { "${it.fullName} (#DM-${1000 + it.id})" } ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select Member") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberMenuExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = memberMenuExpanded,
                            onDismissRequest = { memberMenuExpanded = false }
                        ) {
                            members.forEach { member ->
                                DropdownMenuItem(
                                    text = { Text("${member.fullName} (${member.mobile ?: member.email})") },
                                    onClick = {
                                        selectedMember = member
                                        memberMenuExpanded = false
                                        errorMsg = null
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = courseMenuExpanded,
                        onExpandedChange = { courseMenuExpanded = !courseMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCourse?.let { "${it.titleEnglish} (${formatInr(it.priceInr)})" } ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select Course") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseMenuExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = courseMenuExpanded,
                            onDismissRequest = { courseMenuExpanded = false }
                        ) {
                            courses.forEach { course ->
                                DropdownMenuItem(
                                    text = { Text("${course.titleEnglish} (${formatInr(course.priceInr)})") },
                                    onClick = {
                                        selectedCourse = course
                                        amountStr = course.priceInr.toString()
                                        incentiveStr = course.dailyIncentiveInr.toString()
                                        courseMenuExpanded = false
                                        errorMsg = null
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { c -> c.isDigit() }; errorMsg = null },
                        label = { Text("Payment Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = incentiveStr,
                        onValueChange = {
                            incentiveStr = it.filter { c -> c.isDigit() }
                            errorMsg = null
                        },
                        label = { Text("Daily Incentive Rate (₹/day)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = paymentMethod,
                        onValueChange = { paymentMethod = it; errorMsg = null },
                        label = { Text("Payment Method") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = utrNumber,
                        onValueChange = {
                            utrNumber = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(22)
                            errorMsg = null
                        },
                        label = { Text("UTR Number (Optional)") },
                        placeholder = { Text("e.g. 435219876543") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedMember != null && selectedCourse != null,
                onClick = {
                    val m = selectedMember ?: return@Button
                    val c = selectedCourse ?: return@Button
                    onGrant(
                        m.id,
                        c,
                        amountStr.toIntOrNull() ?: c.priceInr,
                        incentiveStr.toIntOrNull() ?: c.dailyIncentiveInr,
                        paymentMethod,
                        utrNumber
                    ) { err -> errorMsg = err }
                }
            ) {
                Text("Approve & Unlock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun EditPaymentDialog(
    sale: EnrollmentWithDetails,
    onDismiss: () -> Unit,
    onSave: (
        amountPaidInr: Int,
        dailyIncentiveInr: Int,
        paymentMethod: String,
        transactionRef: String,
        utrNumber: String,
        status: String,
        setError: (String) -> Unit
    ) -> Unit
) {
    var amountStr by remember { mutableStateOf(sale.amountPaidInr.toString()) }
    var incentiveStr by remember { mutableStateOf(sale.dailyIncentiveInr.toString()) }
    var method by remember { mutableStateOf(sale.paymentMethod) }
    var ref by remember { mutableStateOf(sale.transactionRef) }
    var utr by remember { mutableStateOf(sale.utrNumber) }
    var status by remember { mutableStateOf(sale.status) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
        title = { Text("Edit Fund Deposit • ${sale.memberName}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = sale.courseTitleHindi,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Approval Status",
                    style = MaterialTheme.typography.labelMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        DollarMoneyRepository.ENROLLMENT_PENDING,
                        DollarMoneyRepository.ENROLLMENT_APPROVED,
                        DollarMoneyRepository.ENROLLMENT_REJECTED
                    ).forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st; errorMsg = null },
                            label = { Text(st) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { c -> c.isDigit() }; errorMsg = null },
                    label = { Text("Payment Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = incentiveStr,
                    onValueChange = {
                        incentiveStr = it.filter { c -> c.isDigit() }
                        errorMsg = null
                    },
                    label = { Text("Daily Return Incentive (₹/day)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = method,
                    onValueChange = { method = it; errorMsg = null },
                    label = { Text("Payment Method") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = utr,
                    onValueChange = {
                        utr = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(22)
                        errorMsg = null
                    },
                    label = { Text("UTR Number") },
                    placeholder = { Text("e.g. 435219876543") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_edit_payment_utr_input")
                )
                OutlinedTextField(
                    value = ref,
                    onValueChange = { ref = it; errorMsg = null },
                    label = { Text("Transaction Ref") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        amountStr.toIntOrNull() ?: 0,
                        incentiveStr.toIntOrNull() ?: 0,
                        method,
                        ref,
                        utr,
                        status
                    ) { err -> errorMsg = err }
                }
            ) {
                Text("Save Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun EditWithdrawalDialog(
    withdrawal: WithdrawalWithMember,
    onDismiss: () -> Unit,
    onSave: (
        bankingName: String,
        accountNumber: String,
        ifscCode: String,
        amountInr: Int,
        status: String,
        setError: (String) -> Unit
    ) -> Unit
) {
    var bankingName by remember { mutableStateOf(withdrawal.bankingName) }
    var accountNumber by remember { mutableStateOf(withdrawal.accountNumber) }
    var ifscCode by remember { mutableStateOf(withdrawal.ifscCode) }
    var amountStr by remember { mutableStateOf(withdrawal.amountInr.toString()) }
    var status by remember { mutableStateOf(withdrawal.status) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val statuses = listOf(
        DollarMoneyRepository.WITHDRAWAL_PENDING,
        DollarMoneyRepository.WITHDRAWAL_APPROVED,
        DollarMoneyRepository.WITHDRAWAL_REJECTED
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.AccountBalance, contentDescription = null) },
        title = { Text("Edit Withdrawal (${withdrawal.referenceId})") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = bankingName,
                    onValueChange = { bankingName = it; errorMsg = null },
                    label = { Text("Banking Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = {
                        accountNumber = it.filter { c -> c.isDigit() }
                        errorMsg = null
                    },
                    label = { Text("Bank Account Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ifscCode,
                    onValueChange = {
                        ifscCode = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(11)
                        errorMsg = null
                    },
                    label = { Text("IFSC Code") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { c -> c.isDigit() }; errorMsg = null },
                    label = { Text("Withdrawal Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Status", style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    statuses.forEachIndexed { idx, s ->
                        SegmentedButton(
                            selected = status == s,
                            onClick = { status = s },
                            shape = SegmentedButtonDefaults.itemShape(idx, statuses.size)
                        ) {
                            Text(
                                text = when (s) {
                                    DollarMoneyRepository.WITHDRAWAL_APPROVED -> "Approve"
                                    DollarMoneyRepository.WITHDRAWAL_REJECTED -> "Reject"
                                    else -> "Pending"
                                },
                                maxLines = 1
                            )
                        }
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        bankingName,
                        accountNumber,
                        ifscCode,
                        amountStr.toIntOrNull() ?: 0,
                        status
                    ) { err -> errorMsg = err }
                }
            ) {
                Text("Save Withdrawal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AdminDeleteConfirmDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text(title) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReferralLevelEditorDialog(
    existingLevel: ReferralLevelEntity?,
    suggestedNextLevelNumber: Int,
    onDismiss: () -> Unit,
    onSave: (
        levelNumber: Int,
        requiredMembers: Int,
        incentiveInr: Int,
        giftReward: String,
        setError: (String) -> Unit
    ) -> Unit
) {
    var levelNumStr by remember {
        mutableStateOf((existingLevel?.levelNumber ?: suggestedNextLevelNumber).toString())
    }
    var membersStr by remember {
        mutableStateOf((existingLevel?.requiredMembers ?: 20).toString())
    }
    var incentiveStr by remember {
        mutableStateOf((existingLevel?.incentiveInr ?: 1000).toString())
    }
    var giftReward by remember { mutableStateOf(existingLevel?.giftReward ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val giftPresets = listOf("", "Cycle", "Cooker", "Washing Machine", "Fridge", "Bike")

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.EmojiEvents, contentDescription = null) },
        title = {
            Text(
                if (existingLevel == null) {
                    "Add Team Level Milestone"
                } else {
                    "Edit Level ${existingLevel.levelNumber}"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = levelNumStr,
                    onValueChange = {
                        if (existingLevel == null) {
                            levelNumStr = it.filter { ch -> ch.isDigit() }
                            errorMsg = null
                        }
                    },
                    readOnly = existingLevel != null,
                    label = { Text("Level Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            val cur = membersStr.toIntOrNull() ?: 1
                            membersStr = (cur - 10).coerceAtLeast(1).toString()
                            errorMsg = null
                        }
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease required members")
                    }
                    OutlinedTextField(
                        value = membersStr,
                        onValueChange = {
                            membersStr = it.filter { ch -> ch.isDigit() }
                            errorMsg = null
                        },
                        label = { Text("Required Team Members") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_level_members_input")
                    )
                    IconButton(
                        onClick = {
                            val cur = membersStr.toIntOrNull() ?: 0
                            membersStr = (cur + 10).toString()
                            errorMsg = null
                        }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase required members")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            val cur = incentiveStr.toIntOrNull() ?: 0
                            incentiveStr = (cur - 500).coerceAtLeast(0).toString()
                            errorMsg = null
                        }
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease incentive")
                    }
                    OutlinedTextField(
                        value = incentiveStr,
                        onValueChange = {
                            incentiveStr = it.filter { ch -> ch.isDigit() }
                            errorMsg = null
                        },
                        label = { Text("Incentive (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_level_incentive_input")
                    )
                    IconButton(
                        onClick = {
                            val cur = incentiveStr.toIntOrNull() ?: 0
                            incentiveStr = (cur + 500).toString()
                            errorMsg = null
                        }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase incentive")
                    }
                }

                OutlinedTextField(
                    value = giftReward,
                    onValueChange = { giftReward = it; errorMsg = null },
                    label = { Text("Bonus Gift (Optional)") },
                    placeholder = { Text("e.g. Cycle, Cooker, Washing Machine, Fridge, Bike") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_level_gift_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    giftPresets.forEach { preset ->
                        FilterChip(
                            selected = giftReward.trim().equals(preset, ignoreCase = true),
                            onClick = { giftReward = preset },
                            label = { Text(if (preset.isEmpty()) "Cash Only" else preset) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        levelNumStr.toIntOrNull() ?: 0,
                        membersStr.toIntOrNull() ?: 0,
                        incentiveStr.toIntOrNull() ?: 0,
                        giftReward
                    ) { err -> errorMsg = err }
                },
                modifier = Modifier.testTag("admin_save_level_button")
            ) {
                Text("Save Level")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditMemberNetworkDialog(
    member: UserEntity,
    allMembers: List<UserEntity>,
    onDismiss: () -> Unit,
    onSave: (
        referralCode: String,
        sponsorId: Long?,
        matrixParentId: Long?,
        setError: (String) -> Unit
    ) -> Unit
) {
    val candidates = remember(member.id, allMembers) {
        allMembers.filter { it.id != member.id }
    }
    var referralCode by remember {
        mutableStateOf(
            member.referralCode.ifBlank { ReferralMatrixEngine.defaultReferralCodeForUser(member.id) }
        )
    }
    var sponsorId by remember { mutableStateOf(member.referredByUserId) }
    var matrixParentId by remember { mutableStateOf(member.matrixParentId) }
    var sponsorMenuExpanded by remember { mutableStateOf(false) }
    var parentMenuExpanded by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val selectedSponsorLabel = sponsorId?.let { sid ->
        candidates.firstOrNull { it.id == sid }?.let { "${it.fullName} (${it.referralCode})" }
    } ?: "None (Direct)"

    val selectedParentLabel = matrixParentId?.let { pid ->
        candidates.firstOrNull { it.id == pid }?.let { "${it.fullName} (${it.referralCode})" }
    } ?: "Root Top Node"

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.AccountTree, contentDescription = null) },
        title = { Text("Edit Team • ${member.fullName}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = referralCode,
                    onValueChange = {
                        referralCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(16)
                        errorMsg = null
                    },
                    label = { Text("Member Referral Code") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_edit_member_ref_code_input")
                )

                ExposedDropdownMenuBox(
                    expanded = sponsorMenuExpanded,
                    onExpandedChange = { sponsorMenuExpanded = !sponsorMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedSponsorLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Direct Sponsor (Gets Direct Commission)") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = sponsorMenuExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = sponsorMenuExpanded,
                        onDismissRequest = { sponsorMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("None (Direct)") },
                            onClick = {
                                sponsorId = null
                                sponsorMenuExpanded = false
                                errorMsg = null
                            }
                        )
                        candidates.forEach { cand ->
                            DropdownMenuItem(
                                text = { Text("${cand.fullName} (${cand.referralCode})") },
                                onClick = {
                                    sponsorId = cand.id
                                    sponsorMenuExpanded = false
                                    errorMsg = null
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = parentMenuExpanded,
                    onExpandedChange = { parentMenuExpanded = !parentMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedParentLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("1x3 Matrix Upline Parent") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = parentMenuExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = parentMenuExpanded,
                        onDismissRequest = { parentMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Root Top Node") },
                            onClick = {
                                matrixParentId = null
                                parentMenuExpanded = false
                                errorMsg = null
                            }
                        )
                        candidates.forEach { cand ->
                            DropdownMenuItem(
                                text = { Text("${cand.fullName} (${cand.referralCode})") },
                                onClick = {
                                    matrixParentId = cand.id
                                    parentMenuExpanded = false
                                    errorMsg = null
                                }
                            )
                        }
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(referralCode, sponsorId, matrixParentId) { err -> errorMsg = err }
                },
                modifier = Modifier.testTag("admin_save_member_network_button")
            ) {
                Text("Save Team")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
