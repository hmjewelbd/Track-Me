package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.alarm.PrayerAlarmReceiver
import com.example.alarm.PrayerAlarmScheduler
import com.example.alarm.PrayerSchedule
import com.example.data.model.PrayerLog
import com.example.data.model.PrayerWaqt
import com.example.data.model.formatBanglaDigits
import com.example.data.model.formatBengaliDateLabel
import com.example.data.model.formatBengaliTime12h
import com.example.ui.theme.LocalSemanticFinanceColors
import com.example.ui.theme.PlusJakartaFamily
import kotlinx.coroutines.delay

@Composable
fun PrayerScreen(
    cityName: String,
    todayLog: PrayerLog,
    recentLogs: List<PrayerLog>,
    onSaveLog: (PrayerLog, String?) -> Unit,
    onToggleDone: (PrayerWaqt, Boolean) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticFinanceColors.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var editingWaqt by remember { mutableStateOf<PrayerWaqt?>(null) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            PrayerAlarmReceiver.showPrayerNotification(
                context = context,
                title = "আযান অ্যালার্ট চালু হয়েছে",
                body = "প্রতিদিন পাঁচ ওয়াক্তে সময়মতো রিমাইন্ডার পাঠানো হবে।",
                notificationId = 1999
            )
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val nextPrayer = remember(todayLog, nowMillis / 1000L) {
        PrayerSchedule.calculateNextPrayer(todayLog, nowMillis)
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_prayer_banner)
    } else null

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Twilight Hero Banner with Live Countdown
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = R.drawable.img_prayer_banner,
                            contentDescription = "নামাজ সময়সূচি ব্যানার",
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
                                        colors = listOf(Color(0xE005281C), Color(0x990A3E2D), Color(0x2805281C))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Color(0xFFF2C15A), modifier = Modifier.size(16.dp))
                                    Text(cityName, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                                Surface(
                                    color = Color.White.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        text = "সম্পন্ন ${formatBanglaDigits("${todayLog.completedCount()}/5")}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "পরবর্তী আযান: ${nextPrayer.waqt.labelBn} • ${formatBengaliTime12h(nextPrayer.timeHHmm)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = PrayerSchedule.formatCountdown(nextPrayer.remainingMillis),
                                    fontFamily = PlusJakartaFamily,
                                    style = MaterialTheme.typography.displayLarge,
                                    color = Color(0xFFF2C15A)
                                )
                            }
                        }
                    }
                }
            }

            // City Selector Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("জেলা নির্বাচন করুন (অটো সময়সূচি)", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PrayerSchedule.bangladeshCities.forEach { preset ->
                            FilterChip(
                                selected = cityName == preset.cityNameBn,
                                onClick = {
                                    val updated = todayLog.copy(
                                        fajrTime = preset.fajr,
                                        dhuhrTime = preset.dhuhr,
                                        asrTime = preset.asr,
                                        maghribTime = preset.maghrib,
                                        ishaTime = preset.isha
                                    )
                                    onSaveLog(updated, preset.cityNameBn)
                                    PrayerAlarmScheduler.scheduleAll(context, updated)
                                },
                                label = { Text(preset.cityNameBn) }
                            )
                        }
                    }
                }
            }

            // Auto Tracking Switch + Test Alert
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("ওয়াক্ত শেষে স্বয়ংক্রিয় ট্র্যাকার", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "প্রতিদিন ওয়াক্ত শেষ হলে ট্র্যাকার স্বয়ংক্রিয়ভাবে আপডেট হবে",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = todayLog.autoTrackEnabled,
                                onCheckedChange = { checked ->
                                    onSaveLog(todayLog.copy(autoTrackEnabled = checked), cityName)
                                },
                                modifier = Modifier.testTag("prayer_auto_track_switch")
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                if (needsPerm) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    PrayerAlarmScheduler.scheduleAll(context, todayLog)
                                    PrayerAlarmReceiver.showPrayerNotification(
                                        context = context,
                                        title = "আযান অ্যালার্ট টেস্ট সফল",
                                        body = "আপনার সব চালু ওয়াক্তের অ্যালার্ম সেট করা হয়েছে।",
                                        notificationId = 1998
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("test_prayer_alarm_button")
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("সব অ্যালার্ম সক্রিয় ও টেস্ট নোটিফিকেশন পাঠান")
                        }
                    }
                }
            }

            // 5 Waqt Cards
            items(PrayerWaqt.entries) { waqt ->
                val done = todayLog.doneFor(waqt)
                val timeStr = todayLog.timeFor(waqt)
                val alarmOn = todayLog.alarmFor(waqt)
                val isNext = nextPrayer.waqt == waqt

                Surface(
                    color = if (isNext) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onToggleDone(waqt, !done) },
                            modifier = Modifier.testTag("prayer_done_${waqt.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "${waqt.labelBn} সম্পন্ন",
                                tint = if (done) semantic.income else MaterialTheme.colorScheme.outline
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = waqt.labelBn,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (isNext) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.secondary)
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text("পরবর্তী", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    }
                                }
                            }
                            Text(
                                text = "${formatBengaliTime12h(timeStr)} ($timeStr)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editingWaqt = waqt }) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "${waqt.labelBn} সময় পরিবর্তন",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextAlarm = !alarmOn
                                val updated = when (waqt) {
                                    PrayerWaqt.FAJR -> todayLog.copy(fajrAlarm = nextAlarm)
                                    PrayerWaqt.DHUHR -> todayLog.copy(dhuhrAlarm = nextAlarm)
                                    PrayerWaqt.ASR -> todayLog.copy(asrAlarm = nextAlarm)
                                    PrayerWaqt.MAGHRIB -> todayLog.copy(maghribAlarm = nextAlarm)
                                    PrayerWaqt.ISHA -> todayLog.copy(ishaAlarm = nextAlarm)
                                }
                                onSaveLog(updated, null)
                                if (nextAlarm) {
                                    val needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    if (needsPerm) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    PrayerAlarmScheduler.scheduleSingle(context, waqt, timeStr)
                                } else {
                                    PrayerAlarmScheduler.cancelSingle(context, waqt)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (alarmOn) Icons.Rounded.Alarm else Icons.Rounded.AlarmOff,
                                contentDescription = if (alarmOn) "অ্যালার্ম চালু" else "অ্যালার্ম বন্ধ",
                                tint = if (alarmOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }

            // Recent Prayer History Strip
            if (recentLogs.isNotEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("সাম্প্রতিক নামাজের হিসাব", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                recentLogs.take(7).forEach { log ->
                                    val count = log.completedCount()
                                    Surface(
                                        color = if (count == 5) semantic.incomeContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(if (count == 5) semantic.income else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = formatBanglaDigits("$count/5"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (count == 5) Color.White else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = formatBengaliDateLabel(log.dateKey),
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

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    editingWaqt?.let { waqt ->
        var timeText by remember(waqt) { mutableStateOf(todayLog.timeFor(waqt)) }
        var invalid by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { editingWaqt = null },
            icon = { Icon(Icons.Rounded.NightsStay, contentDescription = null) },
            title = { Text("${waqt.labelBn} ওয়াক্তের ম্যানুয়াল সময়") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "২৪ ঘণ্টা ফরম্যাটে লিখুন (যেমন 05:15 বা 17:25)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it; invalid = false },
                        label = { Text("সময় (HH:mm)") },
                        singleLine = true,
                        isError = invalid
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val trimmed = timeText.trim()
                    if (!trimmed.matches(Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$"))) {
                        invalid = true
                        return@Button
                    }
                    val updated = when (waqt) {
                        PrayerWaqt.FAJR -> todayLog.copy(fajrTime = trimmed)
                        PrayerWaqt.DHUHR -> todayLog.copy(dhuhrTime = trimmed)
                        PrayerWaqt.ASR -> todayLog.copy(asrTime = trimmed)
                        PrayerWaqt.MAGHRIB -> todayLog.copy(maghribTime = trimmed)
                        PrayerWaqt.ISHA -> todayLog.copy(ishaTime = trimmed)
                    }
                    onSaveLog(updated, null)
                    if (updated.alarmFor(waqt)) {
                        PrayerAlarmScheduler.scheduleSingle(context, waqt, trimmed)
                    }
                    editingWaqt = null
                }) { Text("সেভ করুন") }
            },
            dismissButton = { TextButton(onClick = { editingWaqt = null }) { Text("বাতিল") } }
        )
    }
}
