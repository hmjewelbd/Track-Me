package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.PrayerSchedule
import com.example.data.firebase.DoinondinRepository
import com.example.data.local.AppPreferences
import com.example.data.model.DailyTask
import com.example.data.model.DarkModePref
import com.example.data.model.LedgerTransaction
import com.example.data.model.ParentCheckCategory
import com.example.data.model.ParentCheckItem
import com.example.data.model.PaymentMethod
import com.example.data.model.PrayerLog
import com.example.data.model.PrayerWaqt
import com.example.data.model.SUPER_ADMIN_EMAIL
import com.example.data.model.SystemConfig
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.data.model.currentMonthKey
import com.example.data.model.todayDateKey
import com.example.data.security.PinSecurity
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class FinanceSummary(
    val monthKey: String,
    val monthlyBudget: Double,
    val totalIncome: Double,
    val totalExpense: Double,
    val totalDeposit: Double,
    val totalSavings: Double,
    val unpaidReceivable: Double,
    val unpaidPayable: Double,
    val openingCash: Double,
    val openingSavings: Double
) {
    val budgetRemaining: Double get() = monthlyBudget - totalExpense
    val budgetUsedRatio: Float
        get() = if (monthlyBudget > 0.0) (totalExpense / monthlyBudget).toFloat().coerceIn(0f, 1.5f) else 0f
    val netCashOnHand: Double get() = openingCash + totalIncome + totalDeposit - totalExpense
    val cumulativeSavings: Double get() = openingSavings + totalSavings
}

class MainViewModel(
    private val repository: DoinondinRepository,
    private val preferences: AppPreferences,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserDisplayName: String,
    val isEmailVerified: Boolean
) : ViewModel() {

    val isSuperAdmin: Boolean =
        currentUserEmail.equals(SUPER_ADMIN_EMAIL, ignoreCase = true) && isEmailVerified

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _isPinUnlockedThisSession = MutableStateFlow(false)
    val isPinUnlockedThisSession: StateFlow<Boolean> = _isPinUnlockedThisSession.asStateFlow()

    private val _manualPinLockRequested = MutableStateFlow(false)
    val manualPinLockRequested: StateFlow<Boolean> = _manualPinLockRequested.asStateFlow()

    private fun <T> unwrapAndCatch(tag: String): suspend kotlinx.coroutines.flow.FlowCollector<UiState<T>>.(Throwable) -> Unit =
        { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(tag, "Stream error", rootError)
            emit(UiState.Error(rootError.message ?: "ডেটা লোড করা যায়নি"))
        }

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch(unwrapAndCatch("ProfileVM"))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val tasksState: StateFlow<UiState<List<DailyTask>>> =
        repository.observeTasks(currentUserId)
            .map<List<DailyTask>, UiState<List<DailyTask>>> { list ->
                val sorted = list.sortedWith(
                    compareBy<DailyTask> { it.completed }
                        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
                UiState.Success(sorted)
            }
            .catch(unwrapAndCatch("TasksVM"))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val transactionsState: StateFlow<UiState<List<LedgerTransaction>>> =
        repository.observeTransactions(currentUserId)
            .map<List<LedgerTransaction>, UiState<List<LedgerTransaction>>> { list ->
                val sorted = list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                UiState.Success(sorted)
            }
            .catch(unwrapAndCatch("TxVM"))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val prayerLogsState: StateFlow<UiState<List<PrayerLog>>> =
        repository.observePrayerLogs(currentUserId)
            .map<List<PrayerLog>, UiState<List<PrayerLog>>> { list ->
                UiState.Success(list.sortedByDescending { it.dateKey })
            }
            .catch(unwrapAndCatch("PrayerVM"))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val parentChecksState: StateFlow<UiState<List<ParentCheckItem>>> =
        repository.observeParentChecks(currentUserId)
            .map<List<ParentCheckItem>, UiState<List<ParentCheckItem>>> { list ->
                val sorted = list.sortedWith(
                    compareBy<ParentCheckItem> { it.completed }
                        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
                UiState.Success(sorted)
            }
            .catch(unwrapAndCatch("ParentVM"))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val systemConfigState: StateFlow<UiState<SystemConfig>> =
        repository.observeSystemConfig(currentUserId)
            .map<SystemConfig, UiState<SystemConfig>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                // Gracefully fall back to default config if doc isn't created yet
                emit(UiState.Success(SystemConfig()))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(SystemConfig()))

    val financeSummary: StateFlow<FinanceSummary> = combine(
        profileState,
        transactionsState,
        systemConfigState
    ) { profState, txState, sysState ->
        val profile = (profState as? UiState.Success)?.data
        val txs = (txState as? UiState.Success)?.data.orEmpty()
        val sys = (sysState as? UiState.Success)?.data ?: SystemConfig()
        val monthKey = currentMonthKey()
        val monthTxs = txs.filter { it.monthKey == monthKey }

        var income = 0.0
        var expense = 0.0
        var deposit = 0.0
        var savings = 0.0
        var unpaidReceivable = 0.0
        var unpaidPayable = 0.0

        monthTxs.forEach { tx ->
            when (TransactionType.fromRaw(tx.type)) {
                TransactionType.INCOME -> income += tx.amount
                TransactionType.EXPENSE -> expense += tx.amount
                TransactionType.DEPOSIT -> deposit += tx.amount
                TransactionType.SAVINGS -> savings += tx.amount
                TransactionType.DUE_RECEIVABLE -> if (!tx.settled) unpaidReceivable += tx.amount
                TransactionType.DUE_PAYABLE -> if (!tx.settled) unpaidPayable += tx.amount
            }
        }

        // Also count unsettled dues from previous months so user never misses baki
        txs.filter { it.monthKey != monthKey && !it.settled }.forEach { tx ->
            when (TransactionType.fromRaw(tx.type)) {
                TransactionType.DUE_RECEIVABLE -> unpaidReceivable += tx.amount
                TransactionType.DUE_PAYABLE -> unpaidPayable += tx.amount
                else -> Unit
            }
        }

        FinanceSummary(
            monthKey = monthKey,
            monthlyBudget = profile?.monthlyBudget ?: sys.defaultMonthlyBudget,
            totalIncome = income,
            totalExpense = expense,
            totalDeposit = deposit,
            totalSavings = savings,
            unpaidReceivable = unpaidReceivable,
            unpaidPayable = unpaidPayable,
            openingCash = profile?.cashBalance ?: 0.0,
            openingSavings = profile?.savingsBalance ?: 0.0
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        FinanceSummary(currentMonthKey(), 25000.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                userId = currentUserId,
                displayName = currentUserDisplayName,
                email = currentUserEmail
            )
        }
    }

    // ---- PIN Lock ----
    fun verifyAndUnlockPin(candidatePin: String): Boolean {
        val profile = (profileState.value as? UiState.Success)?.data ?: return false
        val ok = PinSecurity.verifyPin(candidatePin, profile.pinSalt, profile.pinHash)
        if (ok) {
            _isPinUnlockedThisSession.value = true
            _manualPinLockRequested.value = false
        }
        return ok
    }

    fun lockAppNow() {
        _isPinUnlockedThisSession.value = false
        _manualPinLockRequested.value = true
    }

    fun setOrUpdatePin(newPin: String) {
        if (newPin.length !in 4..6 || !newPin.all { it.isDigit() }) {
            emitToast("৪ থেকে ৬ ডিজিটের সংখ্যা পিন দিন")
            return
        }
        viewModelScope.launch {
            val salt = PinSecurity.generateSalt()
            val hash = PinSecurity.hashPin(newPin, salt)
            val result = repository.updateProfileFields(
                currentUserId,
                mapOf("pinSalt" to salt, "pinHash" to hash, "pinEnabled" to true)
            )
            if (result.isSuccess) {
                _isPinUnlockedThisSession.value = true
                emitToast("সিকিউরিটি পিন চালু ও সংরক্ষণ হয়েছে")
            } else {
                emitToast("পিন সংরক্ষণ ব্যর্থ হয়েছে")
            }
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            val result = repository.updateProfileFields(
                currentUserId,
                mapOf("pinEnabled" to false)
            )
            if (result.isSuccess) {
                _isPinUnlockedThisSession.value = true
                _manualPinLockRequested.value = false
                emitToast("সিকিউরিটি পিন বন্ধ করা হয়েছে")
            } else {
                emitToast("আপডেট ব্যর্থ হয়েছে")
            }
        }
    }

    // ---- Profile & Theme ----
    fun updateDarkMode(pref: DarkModePref) {
        viewModelScope.launch {
            preferences.setDarkMode(pref)
            repository.updateProfileFields(currentUserId, mapOf("darkModePreference" to pref.name))
        }
    }

    fun updateBudgetAndBalances(displayName: String, monthlyBudget: Double, cashBalance: Double, savingsBalance: Double) {
        viewModelScope.launch {
            val res = repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "displayName" to displayName.trim().ifBlank { "ব্যবহারকারী" }.take(100),
                    "monthlyBudget" to monthlyBudget.coerceAtLeast(0.0),
                    "cashBalance" to cashBalance,
                    "savingsBalance" to savingsBalance.coerceAtLeast(0.0)
                )
            )
            emitToast(if (res.isSuccess) "বাজেট ও প্রোফাইল আপডেট হয়েছে" else "আপডেট করা যায়নি")
        }
    }

    // ---- Tasks ----
    fun saveTask(task: DailyTask) {
        viewModelScope.launch {
            val res = repository.saveTask(currentUserId, task)
            emitToast(if (res.isSuccess) "কাজ সংরক্ষণ হয়েছে" else "কাজ সংরক্ষণ করা যায়নি")
        }
    }

    fun toggleTask(task: DailyTask, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(currentUserId, task.id, completed)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            val res = repository.deleteTask(currentUserId, taskId)
            if (res.isSuccess) emitToast("কাজ মুছে ফেলা হয়েছে")
        }
    }

    fun logTaskAsExpense(task: DailyTask) {
        val amount = task.linkedAmount ?: return
        if (amount <= 0.0) return
        viewModelScope.launch {
            val tx = LedgerTransaction(
                title = task.title,
                type = TransactionType.EXPENSE.name,
                amount = amount,
                category = "দৈনন্দিন কাজ",
                paymentMethod = PaymentMethod.CASH.name,
                settled = true,
                dateKey = todayDateKey(),
                monthKey = currentMonthKey(),
                note = "কাজ থেকে স্বয়ংক্রিয়ভাবে যুক্ত"
            )
            val res = repository.saveTransaction(currentUserId, tx)
            if (res.isSuccess) {
                repository.toggleTaskCompleted(currentUserId, task.id, true)
                emitToast("খরচের হিসাবে ৳${amount.toInt()} যুক্ত ও কাজ সম্পন্ন হয়েছে")
            } else {
                emitToast("খরচ যুক্ত করা যায়নি")
            }
        }
    }

    // ---- Transactions ----
    fun saveTransaction(tx: LedgerTransaction) {
        viewModelScope.launch {
            val res = repository.saveTransaction(currentUserId, tx)
            emitToast(if (res.isSuccess) "হিসাব সংরক্ষণ হয়েছে" else "হিসাব সংরক্ষণ করা যায়নি")
        }
    }

    fun toggleSettled(tx: LedgerTransaction) {
        viewModelScope.launch {
            val newSettled = !tx.settled
            val res = repository.toggleTransactionSettled(currentUserId, tx.id, newSettled)
            if (res.isSuccess) {
                emitToast(if (newSettled) "বকেয়া পরিশোধিত চিহ্নিত হয়েছে" else "বকেয়া হিসেবে চিহ্নিত হয়েছে")
            }
        }
    }

    fun deleteTransaction(txId: String) {
        viewModelScope.launch {
            val res = repository.deleteTransaction(currentUserId, txId)
            if (res.isSuccess) emitToast("লেনদেন মুছে ফেলা হয়েছে")
        }
    }

    // ---- Prayer Logs & Automatic End-of-Waqt Sync ----
    fun getTodayPrayerLog(): PrayerLog {
        val logs = (prayerLogsState.value as? UiState.Success)?.data.orEmpty()
        val today = todayDateKey()
        val existing = logs.firstOrNull { it.dateKey == today }
        if (existing != null) return existing
        val city = (profileState.value as? UiState.Success)?.data?.prayerLocationName ?: "ঢাকা"
        val preset = PrayerSchedule.presetForCity(city)
        val autoTrack = (profileState.value as? UiState.Success)?.data?.autoPrayerEnabled ?: true
        return PrayerLog(
            userId = currentUserId,
            dateKey = today,
            fajrTime = preset.fajr,
            dhuhrTime = preset.dhuhr,
            asrTime = preset.asr,
            maghribTime = preset.maghrib,
            ishaTime = preset.isha,
            autoTrackEnabled = autoTrack
        )
    }

    fun savePrayerLog(log: PrayerLog, cityName: String? = null, onSaved: ((PrayerLog) -> Unit)? = null) {
        viewModelScope.launch {
            val target = log.copy(userId = currentUserId, dateKey = log.dateKey.ifBlank { todayDateKey() })
            val res = repository.upsertPrayerLog(currentUserId, target)
            if (res.isSuccess) {
                val resolvedCity = cityName ?: (profileState.value as? UiState.Success)?.data?.prayerLocationName ?: "ঢাকা"
                preferences.savePrayerScheduleCache(
                    cityName = resolvedCity,
                    autoTrack = target.autoTrackEnabled,
                    times = PrayerWaqt.entries.associateWith { target.timeFor(it) },
                    alarms = PrayerWaqt.entries.associateWith { target.alarmFor(it) }
                )
                if (cityName != null) {
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf("prayerLocationName" to cityName, "autoPrayerEnabled" to target.autoTrackEnabled)
                    )
                }
                onSaved?.invoke(target)
            } else {
                emitToast("নামাজের সময় আপডেট করা যায়নি")
            }
        }
    }

    fun togglePrayerDone(current: PrayerLog, waqt: PrayerWaqt, done: Boolean) {
        viewModelScope.launch {
            repository.updatePrayerWaqtStatus(currentUserId, current, waqt, done)
        }
    }

    fun syncAutoEndOfWaqtIfNeeded(current: PrayerLog) {
        if (!current.autoTrackEnabled) return
        val ended = PrayerSchedule.endedWaqtsToday(current)
        val today = todayDateKey()
        viewModelScope.launch {
            var changed = false
            var updated = current
            ended.forEach { waqt ->
                val marker = "${today}_${waqt.name}"
                val last = preferences.getLastAutoMarked()
                if (!updated.doneFor(waqt) && last != marker) {
                    // Only initialize today's tracker doc automatically without overwriting manual unchecks
                    preferences.setLastAutoMarked(marker)
                    updated = when (waqt) {
                        PrayerWaqt.FAJR -> updated.copy(fajr = true)
                        PrayerWaqt.DHUHR -> updated.copy(dhuhr = true)
                        PrayerWaqt.ASR -> updated.copy(asr = true)
                        PrayerWaqt.MAGHRIB -> updated.copy(maghrib = true)
                        PrayerWaqt.ISHA -> updated.copy(isha = true)
                    }
                    changed = true
                }
            }
            if (changed) {
                repository.upsertPrayerLog(currentUserId, updated)
            }
        }
    }

    // ---- Parent Pocket Checklist ----
    fun saveParentCheck(item: ParentCheckItem) {
        viewModelScope.launch {
            val res = repository.saveParentCheck(currentUserId, item)
            emitToast(if (res.isSuccess) "অভিভাবক চেকলিস্ট আপডেট হয়েছে" else "সংরক্ষণ করা যায়নি")
        }
    }

    fun toggleParentCheck(item: ParentCheckItem, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleParentCheck(currentUserId, item.id, completed)
        }
    }

    fun deleteParentCheck(checkId: String) {
        viewModelScope.launch {
            val res = repository.deleteParentCheck(currentUserId, checkId)
            if (res.isSuccess) emitToast("আইটেম মুছে ফেলা হয়েছে")
        }
    }

    fun seedStarterParentChecklist(childName: String) {
        val cleanName = childName.trim().ifBlank { "সন্তান" }
        val today = todayDateKey()
        val starters = listOf(
            Triple("ফজর নামাজ ও কুরআন তিলাওয়াত", ParentCheckCategory.IBADAH, 20L),
            Triple("স্কুলের হোমওয়ার্ক সম্পন্ন করা", ParentCheckCategory.STUDY, 20L),
            Triple("মা-বাবাকে সালাম ও সম্মান করা", ParentCheckCategory.MANNERS, 15L),
            Triple("দাঁত ব্রাশ ও পরিষ্কার-পরিচ্ছন্নতা", ParentCheckCategory.HEALTH, 10L),
            Triple("মাগরিবের পরে পড়া রিভিশন", ParentCheckCategory.STUDY, 15L)
        )
        viewModelScope.launch {
            starters.forEach { (title, cat, pts) ->
                repository.saveParentCheck(
                    currentUserId,
                    ParentCheckItem(
                        childName = cleanName,
                        title = title,
                        category = cat.name,
                        dateKey = today,
                        completed = false,
                        rewardPoints = pts
                    )
                )
            }
            emitToast("$cleanName-এর জন্য স্টার্টার চেকলিস্ট তৈরি হয়েছে")
        }
    }

    // ---- Super Admin Global Controls ----
    fun saveSystemConfig(config: SystemConfig) {
        if (!isSuperAdmin) {
            emitToast("শুধুমাত্র সুপার এডমিন পরিবর্তন করতে পারবেন")
            return
        }
        viewModelScope.launch {
            val res = repository.saveSystemConfig(config)
            emitToast(if (res.isSuccess) "সুপার এডমিন সেটিংস সফলভাবে আপডেট হয়েছে" else "সেটিংস আপডেট ব্যর্থ হয়েছে")
        }
    }

    private fun emitToast(msg: String) {
        _toastMessage.tryEmit(msg)
    }
}
