package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val SUPER_ADMIN_EMAIL = "hmjewelbd@gmail.com"
const val GLOBAL_CONFIG_DOC_ID = "global"

enum class DarkModePref(val labelBn: String) {
    SYSTEM("সিস্টেম"),
    LIGHT("লাইট"),
    DARK("ডার্ক");

    companion object {
        fun fromRaw(raw: String?): DarkModePref =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class TaskCategory(val labelBn: String) {
    PERSONAL("ব্যক্তিগত"),
    WORK("অফিস ও কাজ"),
    FAMILY("পরিবার"),
    IBADAH("ইবাদত"),
    FINANCE("আর্থিক");

    companion object {
        fun fromRaw(raw: String?): TaskCategory =
            entries.firstOrNull { it.name == raw } ?: PERSONAL
    }
}

enum class TaskPriority(val labelBn: String) {
    LOW("সাধারণ"),
    MEDIUM("মাঝারি"),
    HIGH("জরুরি");

    companion object {
        fun fromRaw(raw: String?): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class TransactionType(val labelBn: String) {
    INCOME("আয়"),
    EXPENSE("ব্যয়"),
    DEPOSIT("নগদ জমা"),
    SAVINGS("সঞ্চয়"),
    DUE_RECEIVABLE("পাওনা (পাবো)"),
    DUE_PAYABLE("দেনা / বকেয়া");

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class PaymentMethod(val labelBn: String) {
    CASH("নগদ"),
    BANK("ব্যাংক"),
    MOBILE_BANKING("মোবাইল ব্যাংকিং"),
    CARD("কার্ড");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class ParentCheckCategory(val labelBn: String) {
    STUDY("পড়াশোনা"),
    IBADAH("ইবাদত"),
    MANNERS("আখলাক ও শিষ্টাচার"),
    HEALTH("স্বাস্থ্য ও পরিচ্ছন্নতা");

    companion object {
        fun fromRaw(raw: String?): ParentCheckCategory =
            entries.firstOrNull { it.name == raw } ?: STUDY
    }
}

enum class PrayerWaqt(val labelBn: String, val requestCode: Int) {
    FAJR("ফজর", 1001),
    DHUHR("যোহর", 1002),
    ASR("আসর", 1003),
    MAGHRIB("মাগরিব", 1004),
    ISHA("এশা", 1005)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "ব্যবহারকারী",
    val email: String = "",
    val monthlyBudget: Double = 25000.0,
    val cashBalance: Double = 0.0,
    val savingsBalance: Double = 0.0,
    val pinSalt: String? = null,
    val pinHash: String? = null,
    val pinEnabled: Boolean = false,
    val prayerLocationName: String = "ঢাকা",
    val autoPrayerEnabled: Boolean = true,
    val darkModePreference: String = DarkModePref.SYSTEM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String? = null,
    val category: String = TaskCategory.PERSONAL.name,
    val priority: String = TaskPriority.MEDIUM.name,
    val dueDate: String = todayDateKey(),
    val dueTime: String? = null,
    val completed: Boolean = false,
    val linkedAmount: Double? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val type: String = TransactionType.EXPENSE.name,
    val amount: Double = 0.0,
    val category: String = "সাধারণ",
    val paymentMethod: String = PaymentMethod.CASH.name,
    val settled: Boolean = true,
    val dateKey: String = todayDateKey(),
    val monthKey: String = currentMonthKey(),
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrayerLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = todayDateKey(),
    val fajr: Boolean = false,
    val dhuhr: Boolean = false,
    val asr: Boolean = false,
    val maghrib: Boolean = false,
    val isha: Boolean = false,
    val fajrTime: String = "05:18",
    val dhuhrTime: String = "12:04",
    val asrTime: String = "15:44",
    val maghribTime: String = "17:22",
    val ishaTime: String = "18:43",
    val fajrAlarm: Boolean = true,
    val dhuhrAlarm: Boolean = true,
    val asrAlarm: Boolean = true,
    val maghribAlarm: Boolean = true,
    val ishaAlarm: Boolean = true,
    val autoTrackEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun completedCount(): Int = listOf(fajr, dhuhr, asr, maghrib, isha).count { it }

    fun timeFor(waqt: PrayerWaqt): String = when (waqt) {
        PrayerWaqt.FAJR -> fajrTime
        PrayerWaqt.DHUHR -> dhuhrTime
        PrayerWaqt.ASR -> asrTime
        PrayerWaqt.MAGHRIB -> maghribTime
        PrayerWaqt.ISHA -> ishaTime
    }

    fun alarmFor(waqt: PrayerWaqt): Boolean = when (waqt) {
        PrayerWaqt.FAJR -> fajrAlarm
        PrayerWaqt.DHUHR -> dhuhrAlarm
        PrayerWaqt.ASR -> asrAlarm
        PrayerWaqt.MAGHRIB -> maghribAlarm
        PrayerWaqt.ISHA -> ishaAlarm
    }

    fun doneFor(waqt: PrayerWaqt): Boolean = when (waqt) {
        PrayerWaqt.FAJR -> fajr
        PrayerWaqt.DHUHR -> dhuhr
        PrayerWaqt.ASR -> asr
        PrayerWaqt.MAGHRIB -> maghrib
        PrayerWaqt.ISHA -> isha
    }
}

@Keep
@IgnoreExtraProperties
data class ParentCheckItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val childName: String = "সন্তান",
    val title: String = "",
    val category: String = ParentCheckCategory.STUDY.name,
    val dateKey: String = todayDateKey(),
    val completed: Boolean = false,
    val rewardPoints: Long = 10L,
    val parentNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SystemConfig(
    @DocumentId val id: String = "",
    val appBannerMessage: String = "আজকের দিনটি বরকতময় ও ফলপ্রসূ হোক",
    val defaultMonthlyBudget: Double = 25000.0,
    val tasksEnabled: Boolean = true,
    val financeEnabled: Boolean = true,
    val prayerEnabled: Boolean = true,
    val parentChecklistEnabled: Boolean = true,
    val cloudBackupEnabled: Boolean = true,
    val maintenanceNotice: String? = null,
    val updatedByEmail: String = SUPER_ADMIN_EMAIL,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun todayDateKey(now: Date = Date()): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)

fun currentMonthKey(now: Date = Date()): String =
    SimpleDateFormat("yyyy-MM", Locale.US).format(now)

fun formatBdt(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        minimumFractionDigits = 0
    }
    return "৳${formatter.format(amount)}"
}

fun formatBanglaDigits(input: String): String {
    val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    return buildString {
        for (c in input) {
            if (c in '0'..'9') append(bnDigits[c - '0']) else append(c)
        }
    }
}

fun formatBengaliTime12h(hhmm: String): String {
    val parts = hhmm.split(":")
    if (parts.size != 2) return hhmm
    val hour24 = parts[0].toIntOrNull() ?: return hhmm
    val min = parts[1].toIntOrNull() ?: return hhmm
    val period = when {
        hour24 < 5 -> "রাত"
        hour24 < 12 -> "সকাল"
        hour24 < 15 -> "দুপুর"
        hour24 < 18 -> "বিকাল"
        hour24 < 20 -> "সন্ধ্যা"
        else -> "রাত"
    }
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    val timeText = String.format(Locale.US, "%d:%02d", hour12, min)
    return "$period ${formatBanglaDigits(timeText)}"
}

fun formatBengaliDateLabel(dateKey: String): String {
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey) ?: return dateKey
        val day = SimpleDateFormat("d", Locale.US).format(parsed)
        val monthIdx = SimpleDateFormat("M", Locale.US).format(parsed).toInt() - 1
        val monthsBn = listOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        "${formatBanglaDigits(day)} ${monthsBn.getOrElse(monthIdx) { "" }}"
    } catch (_: Exception) {
        dateKey
    }
}

fun formatBengaliMonthLabel(monthKey: String): String {
    return try {
        val parsed = SimpleDateFormat("yyyy-MM", Locale.US).parse(monthKey) ?: return monthKey
        val monthIdx = SimpleDateFormat("M", Locale.US).format(parsed).toInt() - 1
        val year = SimpleDateFormat("yyyy", Locale.US).format(parsed)
        val monthsBn = listOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        "${monthsBn.getOrElse(monthIdx) { "" }} ${formatBanglaDigits(year)}"
    } catch (_: Exception) {
        monthKey
    }
}
