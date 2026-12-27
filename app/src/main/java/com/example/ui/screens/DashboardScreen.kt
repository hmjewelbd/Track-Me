package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.alarm.PrayerSchedule
import com.example.data.model.DailyTask
import com.example.data.model.ParentCheckItem
import com.example.data.model.PrayerLog
import com.example.data.model.SystemConfig
import com.example.data.model.formatBanglaDigits
import com.example.data.model.formatBdt
import com.example.data.model.formatBengaliDateLabel
import com.example.data.model.formatBengaliMonthLabel
import com.example.data.model.formatBengaliTime12h
import com.example.data.model.todayDateKey
import com.example.ui.theme.LocalSemanticFinanceColors
import com.example.ui.theme.PlusJakartaFamily
import com.example.ui.viewmodel.FinanceSummary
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
    onQuickAddTask: () -> Unit
) {
    val semantic = LocalSemanticFinanceColors.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val nextPrayer = remember(prayerLog, nowMillis / 1000L) {
        PrayerSchedule.calculateNextPrayer(prayerLog, nowMillis)
    }

    val todayKey = todayDateKey()
    val pendingTasks = tasks.count { !it.completed }
    val completedTasks = tasks.count { it.completed }
    val todayChecks = parentChecks.filter { it.dateKey == todayKey }
    val checksDone = todayChecks.count { it.completed }
    val totalStars = parentChecks.filter { it.completed }.sumOf { it.rewardPoints }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Greeting + Admin Notice Banner
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "আসসালামু আলাইকুম,",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = displayName.ifBlank { "সম্মানিত ব্যবহারকারী" },
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = formatBengaliDateLabel(todayKey),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (systemConfig.appBannerMessage.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = systemConfig.appBannerMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                    systemConfig.maintenanceNotice?.takeIf { it.isNotBlank() }?.let { notice ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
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

            // Monthly Budget Hero Card with Radial Progress Canvas
            if (systemConfig.financeEnabled) {
                item {
                    BudgetHeroCard(
                        summary = summary,
                        onClick = onNavigateToFinance
                    )
                }

                // 2x2 Smart Interactive Stat Cards (নগদ, জমা/সঞ্চয়, পাওনা, দেনা/বকেয়া)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTileCard(
                                title = "নগদ ব্যালেন্স",
                                amount = formatBdt(summary.netCashOnHand),
                                icon = Icons.Rounded.AccountBalanceWallet,
                                tint = semantic.income,
                                containerTint = semantic.incomeContainer,
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateToFinance
                            )
                            StatTileCard(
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
                            StatTileCard(
                                title = "মোট পাওনা (পাবো)",
                                amount = formatBdt(summary.unpaidReceivable),
                                icon = Icons.Rounded.TrendingUp,
                                tint = MaterialTheme.colorScheme.tertiary,
                                containerTint = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateToFinance
                            )
                            StatTileCard(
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

            // Quick Actions Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (systemConfig.financeEnabled) {
                        Button(
                            onClick = onQuickAddTransaction,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("dashboard_quick_add_tx")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("নতুন হিসাব", maxLines = 1)
                        }
                    }
                    if (systemConfig.tasksEnabled) {
                        Button(
                            onClick = onQuickAddTask,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("dashboard_quick_add_task")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("নতুন কাজ", maxLines = 1)
                        }
                    }
                }
            }

            // Live Next Prayer Countdown Banner
            if (systemConfig.prayerEnabled) {
                item {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_prayer_banner)
                    } else null

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onNavigateToPrayer)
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
                                                Color(0xD9062C20),
                                                Color(0x990A3E2D),
                                                Color(0x22062C20)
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
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NightsStay,
                                        contentDescription = null,
                                        tint = Color(0xFFF2C15A),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "পরবর্তী ওয়াক্ত: ${nextPrayer.waqt.labelBn} (${formatBengaliTime12h(nextPrayer.timeHHmm)})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Column {
                                        Text(
                                            text = "বাকি সময়",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                        Text(
                                            text = PrayerSchedule.formatCountdown(nextPrayer.remainingMillis),
                                            fontFamily = PlusJakartaFamily,
                                            style = MaterialTheme.typography.displayLarge,
                                            color = Color(0xFFF2C15A)
                                        )
                                    }
                                    Surface(
                                        color = Color.White.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = "আজ ${formatBanglaDigits("${prayerLog.completedCount()}/5")}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tasks & Parent Pocket Checklist Summary Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (systemConfig.tasksEnabled) {
                        val total = (pendingTasks + completedTasks).coerceAtLeast(1)
                        val progress = completedTasks.toFloat() / total.toFloat()
                        SummaryProgressCard(
                            icon = Icons.Rounded.PendingActions,
                            title = "দৈনন্দিন কাজের অগ্রগতি",
                            subtitle = "বাকি ${formatBanglaDigits(pendingTasks.toString())}টি • সম্পন্ন ${formatBanglaDigits(completedTasks.toString())}টি",
                            progress = progress,
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = onNavigateToTasks,
                            testTag = "dashboard_tasks_summary"
                        )
                    }

                    if (systemConfig.parentChecklistEnabled) {
                        val totalC = todayChecks.size.coerceAtLeast(1)
                        val progressC = checksDone.toFloat() / totalC.toFloat()
                        SummaryProgressCard(
                            icon = Icons.Rounded.FamilyRestroom,
                            title = "অভিভাবক পকেট চেকলিস্ট",
                            subtitle = "আজ সম্পন্ন ${formatBanglaDigits("$checksDone/${todayChecks.size}")} • মোট স্টার ${formatBanglaDigits(totalStars.toString())}",
                            progress = if (todayChecks.isEmpty()) 0f else progressC,
                            tint = MaterialTheme.colorScheme.secondary,
                            trailingIcon = Icons.Rounded.Star,
                            onClick = onNavigateToParent,
                            testTag = "dashboard_parent_summary"
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun BudgetHeroCard(
    summary: FinanceSummary,
    onClick: () -> Unit
) {
    val semantic = LocalSemanticFinanceColors.current
    val animatedSweep by animateFloatAsState(
        targetValue = (summary.budgetUsedRatio.coerceIn(0f, 1f)) * 360f,
        animationSpec = tween(durationMillis = 700),
        label = "budget_sweep"
    )
    val isOver = summary.budgetRemaining < 0.0
    val ringColor = if (isOver) Color(0xFFFFB4AB) else Color(0xFFF2C15A)

    Surface(
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .testTag("dashboard_budget_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0A5C42),
                            Color(0xFF0E7857),
                            Color(0xFF124637)
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${formatBengaliMonthLabel(summary.monthKey)} • মাসিক বাজেট",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = formatBdt(summary.budgetRemaining),
                        fontFamily = PlusJakartaFamily,
                        style = MaterialTheme.typography.displayLarge,
                        color = if (isOver) Color(0xFFFFCFC9) else Color.White
                    )
                    Text(
                        text = if (isOver) "বাজেট অতিক্রম করেছে" else "বাজেট থেকে অবশিষ্ট আছে",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFF2C15A)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column {
                            Text(
                                text = "মোট বাজেট",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Text(
                                text = formatBdt(summary.monthlyBudget),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = "মোট খরচ",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Text(
                                text = formatBdt(summary.totalExpense),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFFFE0A3)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = Color(0xFFB3F7DB),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "আয়: ${formatBdt(summary.totalIncome)}  •  জমা: ${formatBdt(summary.totalDeposit)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier.size(96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 10.dp.toPx()
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                        drawArc(
                            color = Color.White.copy(alpha = 0.2f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val pct = (summary.budgetUsedRatio * 100).toInt().coerceAtMost(999)
                        Text(
                            text = "${formatBanglaDigits(pct.toString())}%",
                            fontFamily = PlusJakartaFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "ব্যয়",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTileCard(
    title: String,
    amount: String,
    icon: ImageVector,
    tint: Color,
    containerTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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

@Composable
private fun SummaryProgressCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    progress: Float,
    tint: Color,
    trailingIcon: ImageVector = Icons.AutoMirrored.Rounded.ArrowForward,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = tint,
                trackColor = tint.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50.dp))
            )
        }
    }
}
