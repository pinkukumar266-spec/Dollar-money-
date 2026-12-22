package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.ReferralLevelEntity
import com.example.data.local.entity.UserEntity
import com.example.domain.ReferralMatrixEngine
import com.example.ui.util.formatInr

fun LazyListScope.adminTeamControlItems(
    members: List<UserEntity>,
    referralLevels: List<ReferralLevelEntity>,
    directReferralBonusInr: Int,
    fundedMemberIds: Set<Long>,
    onSaveDirectBonus: (Int, (String?) -> Unit) -> Unit,
    onAddLevel: () -> Unit,
    onEditLevel: (ReferralLevelEntity) -> Unit,
    onDeleteLevel: (ReferralLevelEntity) -> Unit,
    onResetDefaultLevels: () -> Unit,
    onEditMemberNetwork: (UserEntity) -> Unit
) {
    item {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(112.dp)
                .clip(MaterialTheme.shapes.large)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_team_matrix_banner),
                contentDescription = "Team & Matrix Control Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0x55021C12), Color(0xDC043B28))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            ) {
                Text(
                    text = "Referral, 1x3 Matrix & Level Control",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Manage direct bonus, all 10 achievement gifts, and member upline placement",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFEBC2)
                )
            }
        }
    }

    item {
        AdminDirectCommissionCard(
            currentBonusInr = directReferralBonusInr,
            onSave = onSaveDirectBonus,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }

    item {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Team Level Rewards (${referralLevels.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                Button(
                    onClick = onAddLevel,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_add_level_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Level")
                }
            }
            OutlinedButton(
                onClick = onResetDefaultLevels,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_reset_levels_button")
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Restore Default 10-Level Plan")
            }
        }
    }

    items(referralLevels.sortedBy { it.levelNumber }, key = { "lvl_${it.levelNumber}" }) { level ->
        AdminReferralLevelCard(
            level = level,
            onEdit = { onEditLevel(level) },
            onDelete = { onDeleteLevel(level) },
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }

    item {
        Text(
            text = "Member Referral & 1x3 Matrix Control (${members.size})",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }

    if (members.isEmpty()) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "No members registered yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    } else {
        items(members, key = { "net_${it.id}" }) { member ->
            val sponsor = member.referredByUserId?.let { sid ->
                members.firstOrNull { it.id == sid }
            }
            val matrixParent = member.matrixParentId?.let { pid ->
                members.firstOrNull { it.id == pid }
            }
            val directRefCount = members.count { it.referredByUserId == member.id }
            val matrixTeamCount = ReferralMatrixEngine.countMatrixDownline(member.id, members)
            val isFunded = member.id in fundedMemberIds

            AdminMemberNetworkCard(
                member = member,
                sponsorName = sponsor?.let { "${it.fullName} (${it.referralCode})" } ?: "Direct / None",
                matrixParentName = matrixParent?.let {
                    "${it.fullName} (${it.referralCode} • Slot ${member.matrixSlot})"
                } ?: "Root Top Node",
                directRefCount = directRefCount,
                matrixTeamCount = matrixTeamCount,
                isFunded = isFunded,
                onEditNetwork = { onEditMemberNetwork(member) },
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}

@Composable
private fun AdminDirectCommissionCard(
    currentBonusInr: Int,
    onSave: (Int, (String?) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var bonusStr by remember(currentBonusInr) { mutableStateOf(currentBonusInr.toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentBonusInr) {
        bonusStr = currentBonusInr.toString()
    }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Direct Referral Commission (Per Depositing ID)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Credited to Sponsor Wallet after a referred member makes their 1st Course Fund Deposit.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        val curr = bonusStr.toIntOrNull() ?: 0
                        bonusStr = (curr - 10).coerceAtLeast(0).toString()
                        errorMsg = null
                    }
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease commission by ₹10")
                }
                OutlinedTextField(
                    value = bonusStr,
                    onValueChange = {
                        bonusStr = it.filter { ch -> ch.isDigit() }
                        errorMsg = null
                    },
                    label = { Text("Commission per ID (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_direct_commission_input")
                )
                IconButton(
                    onClick = {
                        val curr = bonusStr.toIntOrNull() ?: 0
                        bonusStr = (curr + 10).toString()
                        errorMsg = null
                    }
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Increase commission by ₹10")
                }
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val parsed = bonusStr.toIntOrNull() ?: -1
                    onSave(parsed) { err -> errorMsg = err }
                },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_save_direct_commission_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Direct Commission")
            }
        }
    }
}

@Composable
private fun AdminReferralLevelCard(
    level: ReferralLevelEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (level.giftReward.isNotBlank()) {
                    giftIconFor(level.giftReward)
                } else {
                    Icons.Filled.EmojiEvents
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Level ${level.levelNumber} • ${level.requiredMembers} Team Members",
                    style = MaterialTheme.typography.titleSmall
                )
                val gift = level.giftReward.trim()
                Text(
                    text = if (gift.isNotEmpty()) {
                        "${formatInr(level.incentiveInr)} Incentive + $gift"
                    } else {
                        "${formatInr(level.incentiveInr)} Incentive"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("admin_edit_level_${level.levelNumber}")
            ) {
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = "Edit Level ${level.levelNumber}",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("admin_delete_level_${level.levelNumber}")
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Delete Level ${level.levelNumber}",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun AdminMemberNetworkCard(
    member: UserEntity,
    sponsorName: String,
    matrixParentName: String,
    directRefCount: Int,
    matrixTeamCount: Int,
    isFunded: Boolean,
    onEditNetwork: () -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${member.fullName} (${member.referralCode})",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Sponsor: $sponsorName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "1x3 Matrix Upline: $matrixParentName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = if (isFunded) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = if (isFunded) "Funded" else "Unfunded",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isFunded) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Direct Refs: $directRefCount • 1x3 Team: $matrixTeamCount",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                FilledTonalButton(
                    onClick = onEditNetwork,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_edit_network_${member.id}")
                ) {
                    Icon(
                        Icons.Filled.AccountTree,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit Team / Code")
                }
            }
        }
    }
}
