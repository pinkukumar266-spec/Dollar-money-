package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.BankAccountEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.EnrollmentEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletTransactionEntity
import com.example.data.local.entity.WithdrawalRequestEntity
import com.example.data.repository.DollarMoneyRepository
import com.example.security.BankValidator
import com.example.ui.util.formatDateTime
import com.example.ui.util.formatInr
import com.example.ui.viewmodel.WithdrawalFormState

@Composable
fun MemberWalletTab(
    user: UserEntity,
    courses: List<CourseEntity>,
    enrollments: List<EnrollmentEntity>,
    walletTransactions: List<WalletTransactionEntity>,
    savedBankAccount: BankAccountEntity?,
    withdrawals: List<WithdrawalRequestEntity>,
    walletBalanceInr: Int,
    totalEarnedInr: Int,
    reservedWithdrawalsInr: Int,
    dailyIncentiveTotalInr: Int,
    onRefreshWallet: () -> Unit,
    onOpenWithdrawPanel: () -> Unit,
    onSaveBankDetails: (
        bankingName: String,
        accountNumber: String,
        ifscCode: String,
        onResult: (String?) -> Unit
    ) -> Unit,
    onBrowseCourses: () -> Unit
) {
    val courseMap = courses.associateBy { it.id }
    var showBankDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Member Wallet",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Daily return incentives & bank withdrawals for ${user.fullName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Hero Balance & Withdrawal Action Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_wallet_balance_card")
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallet_rewards_banner),
                        contentDescription = "Member Wallet Vault",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x6E032C1E), Color(0xDC06593D))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Available Wallet Balance",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFFFEBC2)
                                )
                                Text(
                                    text = formatInr(walletBalanceInr),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF5B727)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = "Wallet",
                                    tint = Color(0xFF2B1B00),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Total Earned",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFEBC2)
                                )
                                Text(
                                    text = formatInr(totalEarnedInr),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Withdrawn / Pending",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFEBC2)
                                )
                                Text(
                                    text = formatInr(reservedWithdrawalsInr),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Daily Rate",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFEBC2)
                                )
                                Text(
                                    text = "+${formatInr(dailyIncentiveTotalInr)}/d",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color(0xFFF5B727),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.18f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onOpenWithdrawPanel,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFF5B727),
                                    contentColor = Color(0xFF2B1B00)
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("open_withdraw_panel_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Payments,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Withdraw", fontWeight = FontWeight.Bold)
                            }

                            FilledTonalButton(
                                onClick = onRefreshWallet,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(48.dp)
                                    .testTag("sync_wallet_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sync Daily")
                            }
                        }
                    }
                }
            }
        }

        // Saved Bank Account Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saved_bank_account_card")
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalance,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Bank Account for Withdrawal",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        TextButton(
                            onClick = { showBankDialog = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("edit_bank_details_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (savedBankAccount == null) "Add Bank" else "Edit")
                        }
                    }

                    if (savedBankAccount == null) {
                        Text(
                            text = "No bank account linked yet. Add your Banking Name, Account Number, and IFSC Code to request withdrawals.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { showBankDialog = true },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_bank_details_cta")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalance,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add Bank Account Details")
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Banking Name: ${savedBankAccount.bankingName}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Account No: ${BankValidator.maskAccountNumber(savedBankAccount.accountNumber)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "IFSC Code: ${savedBankAccount.ifscCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Withdrawal Requests History
        item {
            Text(
                text = "Withdrawal Requests (${withdrawals.size})",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (withdrawals.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No withdrawal requests yet. Tap Withdraw above to transfer wallet earnings to your bank account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(withdrawals, key = { it.id }) { wd ->
                WithdrawalHistoryCard(withdrawal = wd)
            }
        }

        // Active Daily Return Plans OR Incentive Tier Guide
        item {
            Text(
                text = if (enrollments.isNotEmpty()) {
                    "Active Daily Return Plans (${enrollments.size})"
                } else {
                    "Daily Return Incentive Tiers"
                },
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (enrollments.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        courses.forEach { course ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${course.titleEnglish} (${formatInr(course.priceInr)})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = course.titleHindi,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        text = "+${formatInr(course.dailyIncentiveInr)}/day",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(
                                            horizontal = 12.dp,
                                            vertical = 5.dp
                                        )
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onBrowseCourses,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Make a Course Fund Deposit to Start Earning Daily")
                        }
                    }
                }
            }
        } else {
            items(enrollments, key = { it.id }) { enrollment ->
                val course = courseMap[enrollment.courseId]
                val isApproved = enrollment.status == DollarMoneyRepository.ENROLLMENT_APPROVED
                val planTotalEarned = walletTransactions
                    .filter { it.courseId == enrollment.courseId }
                    .sumOf { it.amountInr }
                val daysCredited = walletTransactions.count { it.courseId == enrollment.courseId }

                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = course?.titleEnglish ?: enrollment.courseId,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                if (!isApproved) {
                                    Surface(
                                        color = if (enrollment.status == DollarMoneyRepository.ENROLLMENT_PENDING) {
                                            Color(0xFFFFF3CD)
                                        } else {
                                            MaterialTheme.colorScheme.errorContainer
                                        },
                                        shape = RoundedCornerShape(50.dp)
                                    ) {
                                        Text(
                                            text = enrollment.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (enrollment.status == DollarMoneyRepository.ENROLLMENT_PENDING) {
                                                Color(0xFF664D03)
                                            } else {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            },
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (isApproved) {
                                    "Plan: ${formatInr(enrollment.amountPaidInr)} • Credited: $daysCredited day(s)"
                                } else {
                                    "Plan: ${formatInr(enrollment.amountPaidInr)} • Waiting Admin Approval"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isApproved) "+${formatInr(enrollment.dailyIncentiveInr)}/day" else "Locked",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isApproved) MaterialTheme.colorScheme.primary else Color(0xFF9A6700),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Earned: ${formatInr(planTotalEarned)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Wallet Transaction Ledger
        item {
            Text(
                text = "Incentive Credit History (${walletTransactions.size})",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (walletTransactions.isEmpty()) {
            item {
                Text(
                    text = "No daily incentives credited yet. Make a Course Fund Deposit to activate daily credits.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(walletTransactions, key = { it.id }) { tx ->
                val isDeduction = tx.amountInr < 0
                val iconBg = if (isDeduction) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                }
                val iconTint = if (isDeduction) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
                val amountLabel = if (isDeduction) {
                    "-${formatInr(-tx.amountInr)}"
                } else {
                    "+${formatInr(tx.amountInr)}"
                }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(iconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDeduction) {
                                    Icons.Filled.ArrowUpward
                                } else {
                                    Icons.Filled.ArrowDownward
                                },
                                contentDescription = if (isDeduction) "Debit" else "Credit",
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = tx.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = formatDateTime(tx.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = amountLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = iconTint,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showBankDialog) {
        BankDetailsDialog(
            initialAccount = savedBankAccount,
            onDismiss = { showBankDialog = false },
            onSave = { bankingName, accountNumber, ifscCode, setError ->
                onSaveBankDetails(bankingName, accountNumber, ifscCode) { error ->
                    if (error == null) {
                        showBankDialog = false
                    } else {
                        setError(error)
                    }
                }
            }
        )
    }
}

@Composable
private fun WithdrawalHistoryCard(withdrawal: WithdrawalRequestEntity) {
    val (badgeBg, badgeTextColor, statusLabel) = when (withdrawal.status) {
        DollarMoneyRepository.WITHDRAWAL_APPROVED -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            "APPROVED"
        )
        DollarMoneyRepository.WITHDRAWAL_REJECTED -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "REJECTED (REFUNDED)"
        )
        else -> Triple(
            Color(0xFFFFF3CD),
            Color(0xFF664D03),
            "PENDING"
        )
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("withdrawal_history_card_${withdrawal.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowUpward,
                    contentDescription = "Withdrawal",
                    tint = badgeTextColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = withdrawal.bankingName,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeTextColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "A/C ${BankValidator.maskAccountNumber(withdrawal.accountNumber)} • IFSC: ${withdrawal.ifscCode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Ref: ${withdrawal.referenceId} • ${formatDateTime(withdrawal.requestedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formatInr(withdrawal.amountInr),
                style = MaterialTheme.typography.titleMedium,
                color = if (withdrawal.status == DollarMoneyRepository.WITHDRAWAL_REJECTED) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary
                },
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun BankDetailsDialog(
    initialAccount: BankAccountEntity?,
    onDismiss: () -> Unit,
    onSave: (
        bankingName: String,
        accountNumber: String,
        ifscCode: String,
        setError: (String) -> Unit
    ) -> Unit
) {
    var bankingName by remember { mutableStateOf(initialAccount?.bankingName ?: "") }
    var accountNumber by remember { mutableStateOf(initialAccount?.accountNumber ?: "") }
    var ifscCode by remember { mutableStateOf(initialAccount?.ifscCode ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Filled.AccountBalance, contentDescription = null)
        },
        title = {
            Text(if (initialAccount == null) "Add Bank Details" else "Update Bank Details")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = bankingName,
                    onValueChange = { bankingName = it; errorMsg = null },
                    label = { Text("Banking Name (Account Holder)") },
                    placeholder = { Text("e.g. Rajesh Kumar") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_dialog_name_input")
                )
                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = {
                        accountNumber = it.filter { ch -> ch.isDigit() }
                        errorMsg = null
                    },
                    label = { Text("Bank Account Number") },
                    placeholder = { Text("9 to 18 digits") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_dialog_account_input")
                )
                OutlinedTextField(
                    value = ifscCode,
                    onValueChange = {
                        ifscCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(11)
                        errorMsg = null
                    },
                    label = { Text("IFSC Code") },
                    placeholder = { Text("e.g. SBIN0001234") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_dialog_ifsc_input")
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
                    onSave(bankingName, accountNumber, ifscCode) { err ->
                        errorMsg = err
                    }
                },
                modifier = Modifier.testTag("save_bank_details_button")
            ) {
                Text("Save Bank Details")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithdrawModalSheet(
    formState: WithdrawalFormState,
    availableBalanceInr: Int,
    onDismiss: () -> Unit,
    onBankingNameChange: (String) -> Unit,
    onAccountNumberChange: (String) -> Unit,
    onIfscChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onSubmitWithdrawal: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalance,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column {
                    Text(
                        text = "Withdraw Wallet Balance",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Enter bank account details & withdrawal amount",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        MaterialTheme.shapes.medium
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Available Balance",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = formatInr(availableBalanceInr),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            OutlinedTextField(
                value = formState.bankingName,
                onValueChange = onBankingNameChange,
                label = { Text("Banking Name (Account Holder Name)") },
                placeholder = { Text("e.g. Rajesh Kumar") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("withdraw_banking_name_input")
            )

            OutlinedTextField(
                value = formState.accountNumber,
                onValueChange = onAccountNumberChange,
                label = { Text("Bank Account Number") },
                placeholder = { Text("Enter 9 to 18 digit account number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("withdraw_account_number_input")
            )

            OutlinedTextField(
                value = formState.ifscCode,
                onValueChange = onIfscChange,
                label = { Text("IFSC Code") },
                placeholder = { Text("11 characters, e.g. SBIN0001234") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("withdraw_ifsc_input")
            )

            OutlinedTextField(
                value = formState.amountText,
                onValueChange = onAmountChange,
                label = { Text("Withdrawal Amount (₹)") },
                placeholder = { Text("Enter amount up to ${formatInr(availableBalanceInr)}") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("withdraw_amount_input")
            )

            if (availableBalanceInr > 0) {
                val quickAmounts = listOf(100, 500, availableBalanceInr)
                    .filter { it in 1..availableBalanceInr }
                    .distinct()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickAmounts.forEach { amt ->
                        val isMax = amt == availableBalanceInr && amt !in listOf(100, 500)
                        FilterChip(
                            selected = formState.amountText == amt.toString(),
                            onClick = { onAmountChange(amt.toString()) },
                            label = {
                                Text(if (isMax) "Max (${formatInr(amt)})" else formatInr(amt))
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }

            if (formState.errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = onSubmitWithdrawal,
                enabled = !formState.isSubmitting && availableBalanceInr > 0,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_withdrawal_button")
            ) {
                Text(
                    text = if (availableBalanceInr <= 0) {
                        "No Balance Available to Withdraw"
                    } else if (formState.isSubmitting) {
                        "Submitting..."
                    } else {
                        "Submit Withdrawal Request"
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
