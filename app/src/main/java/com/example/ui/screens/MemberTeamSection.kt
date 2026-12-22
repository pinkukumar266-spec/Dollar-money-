package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.ReferralLevelEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletTransactionEntity
import com.example.domain.LiveGrowthEvent
import com.example.domain.LiveGrowthEventType
import com.example.domain.MemberNetworkStats
import com.example.domain.ReferralMatrixEngine
import com.example.ui.util.formatDateTime
import com.example.ui.util.formatInr

@Composable
fun MemberTeamTab(
    user: UserEntity,
    allMembers: List<UserEntity>,
    referralLevels: List<ReferralLevelEntity>,
    directReferralBonusInr: Int,
    fundedMemberIds: Set<Long>,
    walletTransactions: List<WalletTransactionEntity> = emptyList(),
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    val memberMap = remember(allMembers) { allMembers.associateBy { it.id } }
    var inspectedMemberId by remember(user.id) { mutableStateOf(user.id) }
    val inspectedUser = memberMap[inspectedMemberId] ?: user

    val ownReferralCode = user.referralCode.ifBlank {
        ReferralMatrixEngine.defaultReferralCodeForUser(user.id)
    }
    val referralLink = ReferralMatrixEngine.buildReferralLink(ownReferralCode)

    val inspectedCode = inspectedUser.referralCode.ifBlank {
        ReferralMatrixEngine.defaultReferralCodeForUser(inspectedUser.id)
    }

    val ownStats = remember(user.id, allMembers, fundedMemberIds, referralLevels) {
        ReferralMatrixEngine.computeMemberNetworkStats(
            memberId = user.id,
            members = allMembers,
            fundedUserIds = fundedMemberIds,
            levels = referralLevels
        )
    }

    val inspectedStats = remember(inspectedUser.id, allMembers, fundedMemberIds, referralLevels) {
        ReferralMatrixEngine.computeMemberNetworkStats(
            memberId = inspectedUser.id,
            members = allMembers,
            fundedUserIds = fundedMemberIds,
            levels = referralLevels
        )
    }

    val inspectedUplineChain = remember(inspectedUser.id, allMembers) {
        ReferralMatrixEngine.getUplineAncestors(inspectedUser.id, allMembers)
            .reversed()
            .mapNotNull { id -> memberMap[id] }
    }

    val inspectedSubtree = remember(inspectedUser.id, allMembers, fundedMemberIds) {
        ReferralMatrixEngine.getSubtreeMembers(inspectedUser.id, allMembers, fundedMemberIds)
    }

    val liveGrowthEvents = remember(
        inspectedUser.id,
        allMembers,
        fundedMemberIds,
        referralLevels,
        walletTransactions,
        directReferralBonusInr
    ) {
        ReferralMatrixEngine.buildLiveGrowthEvents(
            memberId = inspectedUser.id,
            members = allMembers,
            fundedUserIds = fundedMemberIds,
            levels = referralLevels,
            walletTransactions = walletTransactions,
            directBonusInr = directReferralBonusInr
        )
    }

    val sponsorUser = remember(user.referredByUserId, memberMap) {
        user.referredByUserId?.let { sid -> memberMap[sid] }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Team & Level Cycle",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Track your 1 → 3 → 9 team build, upline support, and live level growth per Member ID.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                LivePulseChip(label = "LIVE")
            }
        }

        // Referral Link & Share Card with Top 1x3 Matrix Photo
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_team_matrix_banner),
                        contentDescription = "1-to-3 Matrix Team Growth",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x66022217), Color(0xD8043B28))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Your Member Referral ID",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFFFEBC2)
                                )
                                Text(
                                    text = ownReferralCode,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color(0xFFF5B727),
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.testTag("member_referral_code")
                                )
                            }
                            Surface(
                                color = Color(0xFFF5B727),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = "+${formatInr(directReferralBonusInr)} / deposit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF2B1B00),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Link,
                                    contentDescription = null,
                                    tint = Color(0xFFF5B727),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = referralLink,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("member_referral_link")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(referralLink))
                                    onNotify("Referral link copied! Share it to invite members.")
                                },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White
                                ),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    Color.White.copy(alpha = 0.55f)
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("copy_referral_link_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Link")
                            }

                            Button(
                                onClick = {
                                    val shareText =
                                        "Join Dollar Money with my Referral Code $ownReferralCode and earn daily returns on Hindi courses! Register here: $referralLink"
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Join Dollar Money")
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(sendIntent, "Share Referral Link")
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFF5B727),
                                    contentColor = Color(0xFF2B1B00)
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_referral_link_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share Link", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (sponsorUser != null) {
                            Text(
                                text = "Direct Sponsor: ${sponsorUser.fullName} (${sponsorUser.referralCode})",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFEBC2)
                            )
                        }
                    }
                }
            }
        }

        // Logged-in Member KPI Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TeamMetricCard(
                    title = "1x3 Team",
                    value = "${ownStats.totalMatrixTeamCount}",
                    subtitle = "${ownStats.fundedMatrixTeamCount} funded",
                    icon = Icons.Filled.AccountTree,
                    modifier = Modifier.weight(1f)
                )
                TeamMetricCard(
                    title = "Direct Refs",
                    value = "${ownStats.directReferrals.size}",
                    subtitle = "${ownStats.fundedDirectCount} funded",
                    icon = Icons.Filled.PersonAdd,
                    modifier = Modifier.weight(1f)
                )
                TeamMetricCard(
                    title = "Your Level",
                    value = ownStats.unlockedLevels.lastOrNull()?.let { "L${it.levelNumber}" } ?: "L0",
                    subtitle = "${ownStats.earnedGifts.size} gifts",
                    icon = Icons.Filled.EmojiEvents,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Inspecting another Member ID banner (if user drilled into a downline or upline)
        item {
            AnimatedVisibility(visible = inspectedUser.id != user.id) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Inspecting Member Cycle",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "${inspectedUser.fullName} ($inspectedCode)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        OutlinedButton(
                            onClick = { inspectedMemberId = user.id },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reset_inspected_member_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("My ID ($ownReferralCode)")
                        }
                    }
                }
            }
        }

        // Live Level Growth Cycle Gauge + Horizontal 10-Level Cycle Rail for Inspected Member ID
        item {
            LiveLevelGrowthCycleCard(
                inspectedUser = inspectedUser,
                inspectedCode = inspectedCode,
                isOwnId = inspectedUser.id == user.id,
                stats = inspectedStats,
                referralLevels = referralLevels,
                uplineChain = inspectedUplineChain,
                onSelectMemberId = { targetId -> inspectedMemberId = targetId }
            )
        }

        // Interactive Per-Member 1 -> 3 -> 9 Live Matrix Cycle Visual Tree
        item {
            LiveMatrixCycleTreeCard(
                inspectedUser = inspectedUser,
                inspectedCode = inspectedCode,
                stats = inspectedStats,
                allMembers = allMembers,
                fundedMemberIds = fundedMemberIds,
                uplineParent = inspectedUplineChain.lastOrNull(),
                onSelectMemberId = { targetId -> inspectedMemberId = targetId }
            )
        }

        // Live Team Build & Level Growth Activity Feed
        item {
            LiveGrowthActivityCard(
                inspectedCode = inspectedCode,
                events = liveGrowthEvents
            )
        }

        // Per-Member Downline Explorer (tap any member in the 1x3 matrix to inspect their live cycle)
        if (inspectedSubtree.isNotEmpty()) {
            item {
                Text(
                    text = "Matrix Downline Members under $inspectedCode (${inspectedSubtree.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(inspectedSubtree.take(25), key = { "sub_${it.user.id}" }) { node ->
                val nodeCode = node.user.referralCode.ifBlank {
                    ReferralMatrixEngine.defaultReferralCodeForUser(node.user.id)
                }
                val nodeStats = remember(node.user.id, allMembers, referralLevels, fundedMemberIds) {
                    ReferralMatrixEngine.computeMemberNetworkStats(
                        memberId = node.user.id,
                        members = allMembers,
                        fundedUserIds = fundedMemberIds,
                        levels = referralLevels
                    )
                }
                val nodeLevel = nodeStats.unlockedLevels.lastOrNull()?.let { "L${it.levelNumber}" } ?: "L0"
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { inspectedMemberId = node.user.id }
                        .testTag("subtree_member_card_${node.user.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (node.isFunded) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = nodeLevel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (node.isFunded) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${node.user.fullName} ($nodeCode)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Tier ${node.depth} • Slot ${node.slot} • ${node.directSlotCount}/3 direct • ${node.downlineCount} team",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = "Inspect Cycle",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Full 10-Level Rewards & Gifts Roadmap
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_digital_rewards_prize),
                        contentDescription = "Team Level Rewards & Gifts",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x28021E14), Color(0xD0043B28))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Team Level Milestones & Rewards (${referralLevels.size} Levels)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Achieve team sizes from 20 to 1,000 members & unlock cash incentives + gifts (Cycle, Cooker, Washing Machine, Fridge, Bike)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFEBC2)
                        )
                    }
                }
            }
        }

        items(referralLevels.sortedBy { it.levelNumber }, key = { it.levelNumber }) { level ->
            val unlocked = inspectedStats.totalMatrixTeamCount >= level.requiredMembers
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = if (unlocked) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (unlocked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (unlocked) {
                                Icons.Filled.CheckCircle
                            } else {
                                giftIconFor(level.giftReward)
                            },
                            contentDescription = null,
                            tint = if (unlocked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Level ${level.levelNumber} • ${level.requiredMembers} Members",
                            style = MaterialTheme.typography.titleSmall
                        )
                        val giftLabel = level.giftReward.trim()
                        Text(
                            text = if (giftLabel.isNotEmpty()) {
                                "Reward: ${formatInr(level.incentiveInr)} + $giftLabel"
                            } else {
                                "Reward: ${formatInr(level.incentiveInr)} Wallet Incentive"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Surface(
                        color = if (unlocked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = if (unlocked) {
                                "Unlocked"
                            } else {
                                "${(level.requiredMembers - inspectedStats.totalMatrixTeamCount).coerceAtLeast(0)} left"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (unlocked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Direct Referrals List for Logged-In Member
        item {
            Text(
                text = "Your Direct Referrals (${ownStats.directReferrals.size})",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (ownStats.directReferrals.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No direct referrals yet. Share your link ($ownReferralCode) — when a referred member makes their first Course Fund Deposit, you earn ${formatInr(directReferralBonusInr)}!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(ownStats.directReferrals, key = { it.id }) { refUser ->
                val isFunded = refUser.id in fundedMemberIds
                val refCode = refUser.referralCode.ifBlank {
                    ReferralMatrixEngine.defaultReferralCodeForUser(refUser.id)
                }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { inspectedMemberId = refUser.id }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = refUser.fullName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "$refCode • Joined ${formatDateTime(refUser.createdAt)} • Tap to view cycle",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = if (isFunded) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color(0xFFFFF3CD)
                            },
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = if (isFunded) {
                                    "+${formatInr(directReferralBonusInr)} Credited"
                                } else {
                                    "Pending Deposit"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isFunded) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    Color(0xFF664D03)
                                },
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LivePulseChip(
    label: String,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )
    Surface(
        color = Color(0xFF043B28),
        shape = RoundedCornerShape(50.dp),
        modifier = modifier.border(1.dp, Color(0xFFF5B727), RoundedCornerShape(50.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(Color(0xFF39E58C))
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFF5B727),
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveLevelGrowthCycleCard(
    inspectedUser: UserEntity,
    inspectedCode: String,
    isOwnId: Boolean,
    stats: MemberNetworkStats,
    referralLevels: List<ReferralLevelEntity>,
    uplineChain: List<UserEntity>,
    onSelectMemberId: (Long) -> Unit
) {
    val currentLevelNumber = stats.unlockedLevels.lastOrNull()?.levelNumber ?: 0
    val nextLevel = stats.nextLevel
    val prevThreshold = stats.unlockedLevels.lastOrNull()?.requiredMembers ?: 0
    val rawProgress = if (nextLevel != null) {
        val span = (nextLevel.requiredMembers - prevThreshold).coerceAtLeast(1)
        ((stats.totalMatrixTeamCount - prevThreshold).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(stiffness = 220f),
        label = "level_cycle_arc"
    )
    val sortedLevels = remember(referralLevels) { referralLevels.sortedBy { it.levelNumber } }
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val goldAccent = Color(0xFFF5B727)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_level_growth_cycle_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(MaterialTheme.shapes.medium)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_level_growth_banner),
                    contentDescription = "Live Level Growth Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x28021E14), Color(0xC8043B28))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Live Level Growth & Portfolio",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Track team milestones from Level 1 to 10 with live cycle progress",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFFEBC2)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isOwnId) {
                            "Your Live Level Cycle ($inspectedCode)"
                        } else {
                            "${inspectedUser.fullName}'s Live Cycle ($inspectedCode)"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Live upper-level progress & team milestone tracker",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Filled.AutoGraph,
                    contentDescription = null,
                    tint = primaryColor
                )
            }

            // Animated Circular Growth Cycle + Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(124.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 12.dp.toPx()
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
                            brush = Brush.sweepGradient(
                                colors = listOf(primaryColor, goldAccent, primaryColor)
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "L$currentLevelNumber",
                            style = MaterialTheme.typography.headlineMedium,
                            color = primaryColor,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("live_cycle_current_level")
                        )
                        Text(
                            text = "${(animatedProgress * 100).toInt()}% Cycle",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${stats.totalMatrixTeamCount} Team Members",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${stats.fundedMatrixTeamCount} funded • ${stats.directReferrals.size} direct referrals",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (nextLevel != null) {
                        val remaining = (nextLevel.requiredMembers - stats.totalMatrixTeamCount).coerceAtLeast(0)
                        val giftNote = nextLevel.giftReward.trim().takeIf { it.isNotEmpty() }?.let { " + $it" } ?: ""
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                Text(
                                    text = "Next: Level ${nextLevel.levelNumber} (${formatInr(nextLevel.incentiveInr)}$giftNote)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$remaining more needed (${stats.totalMatrixTeamCount}/${nextLevel.requiredMembers})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = Color(0xFFF5B727).copy(alpha = 0.25f),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = "All 10 Levels Completed!",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF4A3100),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Upper Level Support Chain ("Upr Level")
            if (uplineChain.isNotEmpty()) {
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Upper Level Upline Support Chain (Tap ID to inspect)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uplineChain.forEachIndexed { idx, upUser ->
                            val upCode = upUser.referralCode.ifBlank {
                                ReferralMatrixEngine.defaultReferralCodeForUser(upUser.id)
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(50.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable { onSelectMemberId(upUser.id) }
                                    .testTag("upline_chip_${upUser.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "U${idx + 1} • ${upUser.fullName} ($upCode)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Surface(
                            color = primaryColor,
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$inspectedCode (Selected)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Horizontal 10-Level Growth Cycle Stepper
            HorizontalDivider()
            Text(
                text = "Live 10-Level Growth Cycle",
                style = MaterialTheme.typography.labelLarge
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(sortedLevels, key = { it.levelNumber }) { lvl ->
                    val isUnlocked = stats.totalMatrixTeamCount >= lvl.requiredMembers
                    val isNextTarget = nextLevel?.levelNumber == lvl.levelNumber
                    val bgColor = when {
                        isUnlocked -> primaryColor
                        isNextTarget -> Color(0xFFF5B727).copy(alpha = 0.22f)
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    }
                    val borderColor = when {
                        isUnlocked -> primaryColor
                        isNextTarget -> Color(0xFFF5B727)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                    Surface(
                        color = bgColor,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .width(86.dp)
                            .border(1.5.dp, borderColor, MaterialTheme.shapes.medium)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "L${lvl.levelNumber}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isUnlocked) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${lvl.requiredMembers} IDs",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUnlocked) Color(0xFFFFEBC2) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatInr(lvl.incentiveInr),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUnlocked) Color(0xFFF5B727) else primaryColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveMatrixCycleTreeCard(
    inspectedUser: UserEntity,
    inspectedCode: String,
    stats: MemberNetworkStats,
    allMembers: List<UserEntity>,
    fundedMemberIds: Set<Long>,
    uplineParent: UserEntity?,
    onSelectMemberId: (Long) -> Unit
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val subtleLineColor = MaterialTheme.colorScheme.outlineVariant

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_matrix_tree_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .clip(MaterialTheme.shapes.medium)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_team_matrix_banner),
                    contentDescription = "1-to-3 Forced Matrix Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x28021A11), Color(0xC8032E1F))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "1 → 3 → 9 Live Matrix Tree",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap any slot node to inspect live growth ($inspectedCode)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFEBC2)
                        )
                    }
                    Surface(
                        color = Color(0xFFF5B727),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = "Auto Spillover",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF2B1B00),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Optional Matrix Upline Root Connector
            if (uplineParent != null) {
                val parentCode = uplineParent.referralCode.ifBlank {
                    ReferralMatrixEngine.defaultReferralCodeForUser(uplineParent.id)
                }
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { onSelectMemberId(uplineParent.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowUpward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Upline: ${uplineParent.fullName} ($parentCode)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                ) {
                    val cx = size.width / 2f
                    drawLine(
                        color = lineColor,
                        start = Offset(cx, 0f),
                        end = Offset(cx, size.height),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Inspected Member Center Node
            Surface(
                color = Color(0xFF043B28),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, Color(0xFFF5B727), MaterialTheme.shapes.medium)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${inspectedUser.fullName} • $inspectedCode",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${stats.directMatrixChildren.size}/3 direct slots filled • ${stats.totalMatrixTeamCount} total downline",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFEBC2)
                        )
                    }
                    val currentLvl = stats.unlockedLevels.lastOrNull()?.let { "L${it.levelNumber}" } ?: "L0"
                    Surface(
                        color = Color(0xFFF5B727),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = currentLvl,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF2B1B00),
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Branching 1 -> 3 SVG/Canvas Connectors
            val slotOccupants = (1..3).map { slotNum ->
                stats.directMatrixChildren.firstOrNull { it.matrixSlot == slotNum }
                    ?: stats.directMatrixChildren.getOrNull(slotNum - 1)
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            ) {
                val topCenter = Offset(size.width / 2f, 0f)
                val targetXs = listOf(size.width * 0.165f, size.width * 0.5f, size.width * 0.835f)
                targetXs.forEachIndexed { idx, tx ->
                    val branchColor = if (slotOccupants[idx] != null) lineColor else subtleLineColor
                    val path = Path().apply {
                        moveTo(topCenter.x, topCenter.y)
                        cubicTo(
                            topCenter.x,
                            size.height * 0.55f,
                            tx,
                            size.height * 0.45f,
                            tx,
                            size.height
                        )
                    }
                    drawPath(
                        path = path,
                        color = branchColor,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // 3 Matrix Slot Cards with 3 -> 9 Sub-Slot Dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (1..3).forEach { slotNum ->
                    val occupant = slotOccupants[slotNum - 1]
                    val occupantChildren = remember(occupant?.id, allMembers) {
                        if (occupant == null) {
                            emptyList()
                        } else {
                            allMembers
                                .filter { it.matrixParentId == occupant.id }
                                .sortedWith(compareBy({ it.matrixSlot }, { it.createdAt }, { it.id }))
                        }
                    }
                    val occupantTeamCount = occupant?.let {
                        ReferralMatrixEngine.countMatrixDownline(it.id, allMembers)
                    } ?: 0
                    val isOccupantFunded = occupant != null && occupant.id in fundedMemberIds

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (occupant != null) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 128.dp)
                            .border(
                                width = 1.dp,
                                color = if (occupant != null) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = MaterialTheme.shapes.medium
                            )
                            .then(
                                if (occupant != null) {
                                    Modifier.clickable { onSelectMemberId(occupant.id) }
                                } else {
                                    Modifier
                                }
                            )
                            .testTag("matrix_slot_card_$slotNum")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Slot $slotNum",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            if (occupant != null) {
                                val occCode = occupant.referralCode.ifBlank {
                                    ReferralMatrixEngine.defaultReferralCodeForUser(occupant.id)
                                }
                                Text(
                                    text = occupant.fullName,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = occCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOccupantFunded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "+$occupantTeamCount team",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                // 3 -> 9 Sub-Slot Dots indicator
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    (1..3).forEach { subIdx ->
                                        val hasSub = occupantChildren.any { it.matrixSlot == subIdx } ||
                                            occupantChildren.size >= subIdx
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (hasSub) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.outlineVariant
                                                    }
                                                )
                                        )
                                    }
                                }
                                Text(
                                    text = "${occupantChildren.size}/3 sub",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Open Slot",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Spillover Ready",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "Matrix Layer Breakdown (3 → 9 → 27 ...)",
                style = MaterialTheme.typography.labelLarge
            )

            stats.depthStats.forEach { layer ->
                val ratio = if (layer.capacity > 0) {
                    (layer.filledCount.toFloat() / layer.capacity.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Tier ${layer.depth}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${layer.filledCount} / ${layer.capacity} IDs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveGrowthActivityCard(
    inspectedCode: String,
    events: List<LiveGrowthEvent>
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_growth_activity_card")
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
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = Color(0xFFD49200)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Live Growth Feed ($inspectedCode)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = "${events.size} events",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (events.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No growth events recorded under $inspectedCode yet. As team members join via referral or spillover and unlock levels, live updates will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                events.take(8).forEachIndexed { idx, event ->
                    val badgeBg = when (event.type) {
                        LiveGrowthEventType.LEVEL_UNLOCKED -> Color(0xFFF5B727)
                        LiveGrowthEventType.DEPOSIT_ACTIVE -> MaterialTheme.colorScheme.primary
                        LiveGrowthEventType.TEAM_JOIN -> MaterialTheme.colorScheme.primaryContainer
                    }
                    val badgeFg = when (event.type) {
                        LiveGrowthEventType.LEVEL_UNLOCKED -> Color(0xFF2B1B00)
                        LiveGrowthEventType.DEPOSIT_ACTIVE -> Color.White
                        LiveGrowthEventType.TEAM_JOIN -> MaterialTheme.colorScheme.onPrimaryContainer
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = badgeBg,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = event.badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeFg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = event.title,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${event.subtitle} • ${formatDateTime(event.timestamp)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (idx < events.take(8).lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamMetricCard(
    title: String,
    value: String,
    subtitle: String,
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
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

fun giftIconFor(giftReward: String): ImageVector {
    val g = giftReward.lowercase()
    return when {
        "bike" in g || "motor" in g || "scooter" in g -> Icons.Filled.TwoWheeler
        "cycle" in g || "bicycle" in g -> Icons.Filled.DirectionsBike
        "wash" in g -> Icons.Filled.LocalLaundryService
        "fridge" in g || "freeze" in g || "refrigerator" in g -> Icons.Filled.Kitchen
        "cooker" in g || "kitchen" in g -> Icons.Filled.SoupKitchen
        else -> Icons.Filled.CardGiftcard
    }
}
