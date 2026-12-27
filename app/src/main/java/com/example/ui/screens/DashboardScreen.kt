package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.alarm.PrayerSchedule
import com.example.data.model.DailyTask
import com.example.data.model.ParentCheckItem
import com.example.data.model.PrayerLog
import com.example.data.model.PrayerWaqt
import com.example.data.model.SystemConfig
import com.example.data.model.TaskPriority
import com.example.data.model.formatBanglaDigits
import com.example.data.model.formatBdt
import com.example.data.model.formatBengaliDateLabel
import com.example.data.model.formatBengaliMonthLabel
import com.example.data.model.formatBengaliTime12h
import com.example.data.model.todayDateKey
import com.example.ui.theme.LocalSemanticFinanceColors
import com.example.ui.theme.PlusJakartaFamily
import com.example.ui.viewmodel.FinanceSummary
import java.util.Calendar
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    displayName: String,
    systemConfig: SystemConfig,
    summary: FinanceSummary,
    tasks: List<DailyTask>,
    prayerLog: PrayerLog,
    parentChecks: List<ParentCheckItem>,
    onNavigateToTasks: () -> Unit,
    onNavigateToFinance: () -> Unit,
    onNavigateToPrayer: () -> Unit,
    onNavigateToParent: () -> Unit,
    onQuickAddTransaction: () -> Unit,
    onQuickAddTask: () -> Unit,
    onToggleTask: (DailyTask, Boolean) -> Unit = { _, _ -> },
    onOpenSettings: () -> Unit = {}
) {
    val semantic = LocalSemanticFinanceColors.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var appeared by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        appeared = true
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val nextPrayer = remember(prayerLog, nowMillis / 1000L) {
        PrayerSchedule.calculateNextPrayer(prayerLog, nowMillis)
    }

    val greetingText = remember(nowMillis / 60000L) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour in 5..11 -> "শুভ সকাল"
            hour in 12..14 -> "শুভ দুপুর"
            hour in 15..17 -> "শুভ বিকাল"
            hour in 18..20 -> "শুভ সন্ধ্যা"
            else -> "শুভ রাত্রি"
        }
    }

    val todayKey = todayDateKey()
    val pendingTasksList = remember(tasks) { tasks.filter { !it.completed } }
    val pendingTasks = pendingTasksList.size
    val completedTasks = tasks.count { it.completed }
    val todayChecks = remember(parentChecks, todayKey) { parentChecks.filter { it.dateKey == todayKey } }
    val checksDone = todayChecks.count { it.completed }
    val totalStars = remember(parentChecks) { parentChecks.filter { it.completed }.sumOf { it.rewardPoints } }
    val initials = remember(displayName) {
        displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "দ"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    ),
                    endY = 720f
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Airy Sanctuary Greeting Header
            item {
                GentleReveal(visible = appeared, delayMillis = 0, slideFromTop = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondary)
                                    )
                                    Text(
                                        text = "আসসালামু আলাইকুম • $greetingText",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = displayName.ifBlank { "সম্মানিত ব্যবহারকারী" },
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarToday,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "${formatBengaliDateLabel(todayKey)} • ${formatBengaliMonthLabel(summary.monthKey)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            // Soft halo monogram badge
                            val avatarInteraction = remember { MutableInteractionSource() }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.48f)),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(52.dp)
                                    .gentlePressScale(avatarInteraction)
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = avatarInteraction,
                                        indication = androidx.compose.material3.ripple(),
                                        onClick = onOpenSettings
                                    )
                                    .testTag("dashboard_profile_avatar")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = initials,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        // Gentle Daily Banner / Quote Strip
                        if (systemConfig.appBannerMessage.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = systemConfig.appBannerMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        systemConfig.maintenanceNotice?.takeIf { it.isNotBlank() }?.let { notice ->
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "নোটিশ: $notice",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Velvet Emerald Budget Sanctuary Hero Card
            if (systemConfig.financeEnabled) {
                item {
                    GentleReveal(visible = appeared, delayMillis = 45) {
                        GentleBudgetHeroCard(
                            summary = summary,
                            onClick = onNavigateToFinance
                        )
                    }
                }
            }

            // 3. Sleek 4-Action Gentle Quick Dock
            item {
                GentleReveal(visible = appeared, delayMillis = 90) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                    if (systemConfig.financeEnabled) {
                        QuickDockAction(
                            icon = Icons.Rounded.AddCard,
                            label = "নতুন হিসাব",
                            tint = semantic.income,
                            container = semantic.incomeContainer,
                            modifier = Modifier.weight(1f),
                            testTag = "dashboard_quick_add_tx",
                            onClick = onQuickAddTransaction
                        )
                    }
                    if (systemConfig.tasksEnabled) {
                        QuickDockAction(
                            icon = Icons.Rounded.AddTask,
                            label = "নতুন কাজ",
                            tint = MaterialTheme.colorScheme.primary,
                            container = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.weight(1f),
                            testTag = "dashboard_quick_add_task",
                            onClick = onQuickAddTask
                        )
                    }
                    if (systemConfig.prayerEnabled) {
                        QuickDockAction(
                            icon = Icons.Rounded.NotificationsActive,
                            label = "আযান সময়",
                            tint = MaterialTheme.colorScheme.secondary,
                            container = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.weight(1f),
                            testTag = "dashboard_quick_prayer",
                            onClick = onNavigateToPrayer
                        )
                    }
                    if (systemConfig.parentChecklistEnabled) {
                        QuickDockAction(
                            icon = Icons.Rounded.ChildCare,
                            label = "সন্তান",
                            tint = MaterialTheme.colorScheme.tertiary,
                            container = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.weight(1f),
                            testTag = "dashboard_quick_parent",
                            onClick = onNavigateToParent
                        )
                    }
                    }
                }
            }

            // 4. Serene Live Prayer Sanctuary Banner with 5-Waqt Status Pills
            if (systemConfig.prayerEnabled) {
                item {
                    GentleReveal(visible = appeared, delayMillis = 135) {
                        PrayerSanctuaryBanner(
                            prayerLog = prayerLog,
                            nextPrayerWaqtLabel = nextPrayer.waqt.labelBn,
                            nextPrayerTimeLabel = formatBengaliTime12h(nextPrayer.timeHHmm),
                            countdownText = PrayerSchedule.formatCountdown(nextPrayer.remainingMillis),
                            onClick = onNavigateToPrayer
                        )
                    }
                }
            }

            // 5. Soft-Bordered 2×2 Financial Bento Grid
            if (systemConfig.financeEnabled) {
                item {
                    GentleReveal(visible = appeared, delayMillis = 175) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(
                                title = "আর্থিক সারসংক্ষেপ",
                                actionLabel = "সব দেখুন",
                                onAction = onNavigateToFinance
                            )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GentleStatBentoCard(
                                title = "নগদ ব্যালেন্স",
                                amount = formatBdt(summary.netCashOnHand),
                                icon = Icons.Rounded.AccountBalanceWallet,
                                tint = semantic.income,
                                containerTint = semantic.incomeContainer,
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateToFinance
                            )
                            GentleStatBentoCard(
                                title = "মোট সঞ্চয়",
                                amount = formatBdt(summary.cumulativeSavings),
                                icon = Icons.Rounded.Savings,
                                tint = semantic.savings,
                                containerTint = semantic.savingsContainer,
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateToFinance
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GentleStatBentoCard(
                                title = "মোট পাওনা",
                                amount = formatBdt(summary.unpaidReceivable),
                                icon = Icons.Rounded.TrendingUp,
                                tint = MaterialTheme.colorScheme.tertiary,
                                containerTint = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateToFinance
                            )
                            GentleStatBentoCard(
                                title = "দেনা / বকেয়া",
                                amount = formatBdt(summary.unpaidPayable),
                                icon = Icons.Rounded.TrendingDown,
                                tint = semantic.due,
                                containerTint = semantic.dueContainer,
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateToFinance
                            )
                        }
                        }
                    }
                }
            }

            // 6. Dual Mini Progress Ring Bento Cards (Tasks + Parent Checklist)
            if (systemConfig.tasksEnabled || systemConfig.parentChecklistEnabled) {
                item {
                    GentleReveal(visible = appeared, delayMillis = 215) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(title = "আজকের অগ্রগতি")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                            if (systemConfig.tasksEnabled) {
                                val total = (pendingTasks + completedTasks).coerceAtLeast(1)
                                val ratio = if (pendingTasks + completedTasks == 0) 0f
                                else completedTasks.toFloat() / total.toFloat()
                                ProgressRingBentoCard(
                                    title = "দৈনন্দিন কাজ",
                                    centerText = formatBanglaDigits("$completedTasks/${pendingTasks + completedTasks}"),
                                    subtitle = if (pendingTasks == 0 && completedTasks > 0) "সব কাজ সম্পন্ন!"
                                    else "বাকি ${formatBanglaDigits(pendingTasks.toString())}টি কাজ",
                                    icon = Icons.Rounded.PendingActions,
                                    progress = ratio,
                                    tint = MaterialTheme.colorScheme.primary,
                                    badgeText = null,
                                    modifier = Modifier.weight(1f),
                                    testTag = "dashboard_tasks_summary",
                                    onClick = onNavigateToTasks
                                )
                            }
                            if (systemConfig.parentChecklistEnabled) {
                                val totalC = todayChecks.size.coerceAtLeast(1)
                                val ratioC = if (todayChecks.isEmpty()) 0f
                                else checksDone.toFloat() / totalC.toFloat()
                                ProgressRingBentoCard(
                                    title = "অভিভাবক চেকলিস্ট",
                                    centerText = formatBanglaDigits("$checksDone/${todayChecks.size}"),
                                    subtitle = "পড়াশোনা ও ইবাদত",
                                    icon = Icons.Rounded.FamilyRestroom,
                                    progress = ratioC,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    badgeText = formatBanglaDigits(totalStars.toString()),
                                    modifier = Modifier.weight(1f),
                                    testTag = "dashboard_parent_summary",
                                    onClick = onNavigateToParent
                                )
                            }
                            }
                        }
                    }
                }
            }

            // 7. Smart Today's Focus Tasks Preview (Interactive One-Tap Check-off!)
            if (systemConfig.tasksEnabled) {
                item {
                    GentleReveal(visible = appeared, delayMillis = 250) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(
                                title = "আজকের অগ্রাধিকার",
                                actionLabel = "সকল কাজ",
                                onAction = onNavigateToTasks
                            )
                        if (pendingTasksList.isEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable(onClick = onQuickAddTask)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(semantic.incomeContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.TaskAlt,
                                            contentDescription = null,
                                            tint = semantic.income,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "অসাধারণ! কোনো বাকি কাজ নেই",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "নতুন কাজ যোগ করতে এখানে ট্যাপ করুন",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            pendingTasksList.take(2).forEach { task ->
                                val priority = TaskPriority.fromRaw(task.priority)
                                val priorityTint = when (priority) {
                                    TaskPriority.HIGH -> semantic.expense
                                    TaskPriority.MEDIUM -> semantic.due
                                    TaskPriority.LOW -> MaterialTheme.colorScheme.primary
                                }
                                val taskInteraction = remember(task.id) { MutableInteractionSource() }
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
                                    shadowElevation = 1.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .gentlePressScale(taskInteraction)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable(
                                            interactionSource = taskInteraction,
                                            indication = androidx.compose.material3.ripple(),
                                            onClick = onNavigateToTasks
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { onToggleTask(task, true) },
                                            modifier = Modifier.testTag("dashboard_task_toggle_${task.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = "কাজ সম্পন্ন করুন",
                                                tint = priorityTint
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = task.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = priority.labelBn,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = priorityTint
                                                )
                                                task.dueTime?.takeIf { it.isNotBlank() }?.let { t ->
                                                    Text(
                                                        text = "• ${formatBengaliTime12h(t)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        task.linkedAmount?.takeIf { it > 0.0 }?.let { amt ->
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text(
                                                    text = formatBdt(amt),
                                                    fontFamily = PlusJakartaFamily,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
        }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun GentleReveal(
    visible: Boolean,
    delayMillis: Int = 0,
    slideFromTop: Boolean = false,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 280, delayMillis = delayMillis)) +
            slideInVertically(
                animationSpec = tween(durationMillis = 290, delayMillis = delayMillis)
            ) { fullHeight -> if (slideFromTop) -fullHeight / 5 else fullHeight / 7 }
    ) {
        content()
    }
}

private fun Modifier.gentlePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun GentleBudgetHeroCard(
    summary: FinanceSummary,
    onClick: () -> Unit
) {
    val animatedSweep by animateFloatAsState(
        targetValue = (summary.budgetUsedRatio.coerceIn(0f, 1f)) * 360f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "budget_sweep"
    )
    val isOver = summary.budgetRemaining < 0.0
    val statusText = when {
        isOver -> "বাজেট অতিক্রান্ত"
        summary.budgetUsedRatio > 0.8f -> "সতর্ক থাকুন"
        else -> "নিয়ন্ত্রণে আছে"
    }
    val statusTint = when {
        isOver -> Color(0xFFFFB4AB)
        summary.budgetUsedRatio > 0.8f -> Color(0xFFFDE68A)
        else -> Color(0xFFA7F3D0)
    }

    val heroInteraction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
            .fillMaxWidth()
            .gentlePressScale(heroInteraction, pressedScale = 0.985f)
            .clip(RoundedCornerShape(28.dp))
            .clickable(
                interactionSource = heroInteraction,
                indication = androidx.compose.material3.ripple(color = Color.White),
                onClick = onClick
            )
            .testTag("dashboard_budget_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0E6148),
                            Color(0xFF157B5C),
                            Color(0xFF0C4837)
                        )
                    )
                )
        ) {
            // Subtle architectural glow & gentle arc decoration
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color(0xFFF2C15A).copy(alpha = 0.08f),
                    radius = size.width * 0.45f,
                    center = Offset(size.width * 0.92f, size.height * 0.1f)
                )
                drawCircle(
                    color = Color(0xFF4CD6A2).copy(alpha = 0.09f),
                    radius = size.width * 0.38f,
                    center = Offset(size.width * 0.08f, size.height * 0.95f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.95f, size.height * 0.95f),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "মাসিক বাজেট অবশিষ্ট",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(0.5.dp, statusTint.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(statusTint)
                            )
                            AnimatedContent(
                                targetState = statusText,
                                transitionSpec = {
                                    (fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 2 })
                                        .togetherWith(fadeOut(tween(140)) + slideOutVertically(tween(160)) { -it / 2 })
                                },
                                label = "budget_status_text"
                            ) { label ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusTint
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = formatBdt(summary.budgetRemaining),
                            fontFamily = PlusJakartaFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 34.sp,
                            lineHeight = 40.sp,
                            color = if (isOver) Color(0xFFFFCFC9) else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isOver) "নির্ধারিত সীমা অতিক্রম করেছে"
                            else "মোট ${formatBdt(summary.monthlyBudget)} বাজেটের মধ্যে",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Delicate double-ring animated gauge
                    Box(
                        modifier = Modifier.size(86.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 7.dp.toPx()
                            val inset = strokeW / 2f + 2.dp.toPx()
                            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                            drawCircle(
                                color = Color.White.copy(alpha = 0.08f),
                                radius = size.minDimension / 2f - 1.dp.toPx(),
                                style = Stroke(width = 1.dp.toPx())
                            )
                            drawArc(
                                color = Color.White.copy(alpha = 0.18f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            val effectiveSweep = animatedSweep.coerceAtLeast(if (summary.totalExpense > 0) 6f else 0f)
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color(0xFFF3CE7C),
                                        if (isOver) Color(0xFFFF9B91) else Color(0xFF9DF5CD),
                                        Color(0xFFF3CE7C)
                                    )
                                ),
                                startAngle = -90f,
                                sweepAngle = effectiveSweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            if (effectiveSweep > 4f) {
                                val tipRad = ((effectiveSweep - 90f) * PI / 180.0)
                                val radius = arcSize.width / 2f
                                val centerX = inset + radius + (radius * cos(tipRad)).toFloat()
                                val centerY = inset + radius + (radius * sin(tipRad)).toFloat()
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.92f),
                                    radius = strokeW * 0.34f,
                                    center = Offset(centerX, centerY)
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val pct = (summary.budgetUsedRatio * 100).toInt().coerceAtMost(999)
                            AnimatedContent(
                                targetState = pct,
                                transitionSpec = {
                                    (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 2 })
                                        .togetherWith(fadeOut(tween(140)))
                                },
                                label = "budget_pct_text"
                            ) { targetPct ->
                                Text(
                                    text = "${formatBanglaDigits(targetPct.toString())}%",
                                    fontFamily = PlusJakartaFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "খরচ",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }

                // Glassmorphic 3-column summary pill strip
                Surface(
                    color = Color.White.copy(alpha = 0.11f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroMiniMetric("মোট আয়", formatBdt(summary.totalIncome), Color(0xFF9DF2CA), Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(26.dp)
                                .background(Color.White.copy(alpha = 0.18f))
                        )
                        HeroMiniMetric("মোট খরচ", formatBdt(summary.totalExpense), Color(0xFFFFE1A1), Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(26.dp)
                                .background(Color.White.copy(alpha = 0.18f))
                        )
                        HeroMiniMetric("মোট জমা", formatBdt(summary.totalDeposit), Color(0xFFD0E4FF), Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMiniMetric(
    label: String,
    value: String,
    valueTint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.74f),
            maxLines = 1
        )
        Text(
            text = value,
            fontFamily = PlusJakartaFamily,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = valueTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickDockAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    container: Color,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f)),
        shadowElevation = 1.dp,
        modifier = modifier
            .gentlePressScale(interactionSource, pressedScale = 0.94f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 13.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PrayerSanctuaryBanner(
    prayerLog: PrayerLog,
    nextPrayerWaqtLabel: String,
    nextPrayerTimeLabel: String,
    countdownText: String,
    onClick: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_prayer_banner)
    } else null

    val cardInteraction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(26.dp),
        tonalElevation = 2.dp,
        shadowElevation = 5.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(166.dp)
            .gentlePressScale(cardInteraction, pressedScale = 0.985f)
            .clip(RoundedCornerShape(26.dp))
            .clickable(
                interactionSource = cardInteraction,
                indication = androidx.compose.material3.ripple(color = Color.White),
                onClick = onClick
            )
            .testTag("dashboard_prayer_card")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = R.drawable.img_prayer_banner,
                contentDescription = "নামাজ ও আযান ব্যানার",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xE605281D),
                                Color(0xB3093A2B),
                                Color(0x3305281D)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NightsStay,
                                contentDescription = null,
                                tint = Color(0xFFF2C15A),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "$nextPrayerWaqtLabel • $nextPrayerTimeLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                    Surface(
                        color = Color(0xFFF0C66B).copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(0.5.dp, Color(0xFFFFEBBE).copy(alpha = 0.35f))
                    ) {
                        val doneCount = prayerLog.completedCount()
                        AnimatedContent(
                            targetState = doneCount,
                            transitionSpec = {
                                (fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 2 })
                                    .togetherWith(fadeOut(tween(140)))
                            },
                            label = "prayer_count_pill"
                        ) { count ->
                            Text(
                                text = "${formatBanglaDigits("$count/5")} ওয়াক্ত",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFEBBE),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "পরবর্তী আযান হতে বাকি",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Text(
                            text = countdownText,
                            fontFamily = PlusJakartaFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            lineHeight = 36.sp,
                            color = Color(0xFFF2C15A)
                        )
                    }

                    // Minimalist 5-waqt animated pill indicator strip
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val shortLabels = listOf("ফ", "যো", "আ", "মা", "এ")
                        PrayerWaqt.entries.forEachIndexed { idx, waqt ->
                            val done = prayerLog.doneFor(waqt)
                            val dotBg by animateColorAsState(
                                targetValue = if (done) Color(0xFF5CD9AB) else Color.White.copy(alpha = 0.16f),
                                animationSpec = tween(250),
                                label = "waqt_bg_$idx"
                            )
                            val dotBorder by animateColorAsState(
                                targetValue = if (done) Color(0xFFBDF8E0) else Color.White.copy(alpha = 0.35f),
                                animationSpec = tween(250),
                                label = "waqt_border_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .size(27.dp)
                                    .clip(CircleShape)
                                    .background(dotBg)
                                    .border(
                                        width = 0.8.dp,
                                        color = dotBorder,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedContent(
                                    targetState = done,
                                    transitionSpec = { fadeIn(tween(200)).togetherWith(fadeOut(tween(150))) },
                                    label = "waqt_icon_$idx"
                                ) { isDone ->
                                    if (isDone) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "${waqt.labelBn} সম্পন্ন",
                                            tint = Color(0xFF043425),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else {
                                        Text(
                                            text = shortLabels[idx],
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = Color.White.copy(alpha = 0.9f)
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
}

@Composable
private fun GentleStatBentoCard(
    title: String,
    amount: String,
    icon: ImageVector,
    tint: Color,
    containerTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val statInteraction = remember { MutableInteractionSource() }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f)),
        shadowElevation = 1.dp,
        modifier = modifier
            .gentlePressScale(statInteraction, pressedScale = 0.965f)
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = statInteraction,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(containerTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(13.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = amount,
                    fontFamily = PlusJakartaFamily,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ProgressRingBentoCard(
    title: String,
    centerText: String,
    subtitle: String,
    icon: ImageVector,
    progress: Float,
    tint: Color,
    badgeText: String?,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    val animatedSweep by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f) * 360f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "mini_ring_sweep"
    )
    val ringInteraction = remember { MutableInteractionSource() }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f)),
        shadowElevation = 1.dp,
        modifier = modifier
            .gentlePressScale(ringInteraction, pressedScale = 0.965f)
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = ringInteraction,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier.size(54.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MiniProgressRing(
                        sweepAngle = animatedSweep,
                        color = tint,
                        trackColor = tint.copy(alpha = 0.14f),
                        strokeWidth = 5.dp
                    )
                    Text(
                        text = centerText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (badgeText != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "মোট স্টার",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tint.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MiniProgressRing(
    sweepAngle: Float,
    color: Color,
    trackColor: Color,
    strokeWidth: Dp
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokePx = strokeWidth.toPx()
        val arcSize = Size(size.width - strokePx, size.height - strokePx)
        val topLeft = Offset(strokePx / 2f, strokePx / 2f)
        drawArc(
            color = trackColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}
