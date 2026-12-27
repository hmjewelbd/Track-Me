package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.DailyTask
import com.example.data.model.DarkModePref
import com.example.data.model.GLOBAL_CONFIG_DOC_ID
import com.example.data.model.LedgerTransaction
import com.example.data.model.ParentCheckItem
import com.example.data.model.PrayerLog
import com.example.data.model.PrayerWaqt
import com.example.data.model.SUPER_ADMIN_EMAIL
import com.example.data.model.SystemConfig
import com.example.data.model.UserProfile
import com.example.data.model.todayDateKey
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DoinondinRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("ব্যবহারকারীকে আগে গুগল দিয়ে সাইন ইন করতে হবে।")

    private fun requireMatchingUser(userId: String): String {
        val uid = requireUserId()
        check(uid == userId) { "সাইন-ইন করা অ্যাকাউন্ট পরিবর্তিত হয়েছে।" }
        return uid
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        userId: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // ---- User Profile ----
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireMatchingUser(userId)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "ব্যবহারকারী" }.take(100)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.trim().take(160),
                    "monthlyBudget" to 25000.0,
                    "cashBalance" to 0.0,
                    "savingsBalance" to 0.0,
                    "pinEnabled" to false,
                    "prayerLocationName" to "ঢাকা",
                    "autoPrayerEnabled" to true,
                    "darkModePreference" to DarkModePref.SYSTEM.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(userId: String, fields: Map<String, Any>): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireMatchingUser(userId)
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Tasks ----
    fun observeTasks(userId: String): Flow<List<DailyTask>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/tasks"
        emitAll(
            db.collection("users").document(uid).collection("tasks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DailyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveTask(userId: String, task: DailyTask): Result<Unit> {
        val isCreate = task.id.isBlank()
        var path = "users/$userId/tasks"
        return try {
            val uid = requireMatchingUser(userId)
            val cleanTitle = task.title.trim().take(160)
            require(cleanTitle.isNotEmpty()) { "কাজের শিরোনাম লিখুন" }
            val collection = db.collection("users").document(uid).collection("tasks")
            val docRef = if (isCreate) collection.document() else collection.document(task.id)
            path = docRef.path

            val base = mutableMapOf<String, Any?>(
                "title" to cleanTitle,
                "notes" to task.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
                "category" to task.category,
                "priority" to task.priority,
                "dueDate" to task.dueDate,
                "dueTime" to task.dueTime?.takeIf { it.matches(Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$")) },
                "completed" to task.completed,
                "linkedAmount" to task.linkedAmount?.takeIf { it >= 0.0 && it <= 100_000_000.0 },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                base["userId"] = uid
                base["createdAt"] = FieldValue.serverTimestamp()
                val createPayload = base.filterValues { it != null }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = base.filterValues { it != null }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(userId: String, taskId: String, completed: Boolean): Result<Unit> {
        val path = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireMatchingUser(userId)
            require(taskId.isNotBlank())
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .update(mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val path = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireMatchingUser(userId)
            require(taskId.isNotBlank())
            db.collection("users").document(uid).collection("tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Transactions ----
    fun observeTransactions(userId: String): Flow<List<LedgerTransaction>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/transactions"
        emitAll(
            db.collection("users").document(uid).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveTransaction(userId: String, tx: LedgerTransaction): Result<Unit> {
        val isCreate = tx.id.isBlank()
        var path = "users/$userId/transactions"
        return try {
            val uid = requireMatchingUser(userId)
            val cleanTitle = tx.title.trim().take(160)
            require(cleanTitle.isNotEmpty()) { "লেনদেনের বিবরণ লিখুন" }
            require(tx.amount > 0.0 && tx.amount <= 1_000_000_000.0) { "সঠিক পরিমাণ লিখুন" }
            val cleanCategory = tx.category.trim().ifBlank { "সাধারণ" }.take(60)
            val collection = db.collection("users").document(uid).collection("transactions")
            val docRef = if (isCreate) collection.document() else collection.document(tx.id)
            path = docRef.path

            val base = mutableMapOf<String, Any?>(
                "title" to cleanTitle,
                "type" to tx.type,
                "amount" to tx.amount,
                "category" to cleanCategory,
                "paymentMethod" to tx.paymentMethod,
                "settled" to tx.settled,
                "dateKey" to tx.dateKey,
                "monthKey" to tx.monthKey,
                "note" to tx.note?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                base["userId"] = uid
                base["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(base.filterValues { it != null }).await()
            } else {
                docRef.update(base.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTransactionSettled(userId: String, txId: String, settled: Boolean): Result<Unit> {
        val path = "users/$userId/transactions/$txId"
        return try {
            val uid = requireMatchingUser(userId)
            require(txId.isNotBlank())
            db.collection("users").document(uid).collection("transactions").document(txId)
                .update(mapOf("settled" to settled, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(userId: String, txId: String): Result<Unit> {
        val path = "users/$userId/transactions/$txId"
        return try {
            val uid = requireMatchingUser(userId)
            require(txId.isNotBlank())
            db.collection("users").document(uid).collection("transactions").document(txId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Prayer Logs ----
    fun observePrayerLogs(userId: String): Flow<List<PrayerLog>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/prayer_logs"
        emitAll(
            db.collection("users").document(uid).collection("prayer_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PrayerLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun upsertPrayerLog(userId: String, log: PrayerLog): Result<Unit> {
        val dateKey = log.dateKey.ifBlank { todayDateKey() }
        val path = "users/$userId/prayer_logs/$dateKey"
        return try {
            val uid = requireMatchingUser(userId)
            val docRef = db.collection("users").document(uid).collection("prayer_logs").document(dateKey)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "fajr" to log.fajr,
                    "dhuhr" to log.dhuhr,
                    "asr" to log.asr,
                    "maghrib" to log.maghrib,
                    "isha" to log.isha,
                    "fajrTime" to log.fajrTime,
                    "dhuhrTime" to log.dhuhrTime,
                    "asrTime" to log.asrTime,
                    "maghribTime" to log.maghribTime,
                    "ishaTime" to log.ishaTime,
                    "fajrAlarm" to log.fajrAlarm,
                    "dhuhrAlarm" to log.dhuhrAlarm,
                    "asrAlarm" to log.asrAlarm,
                    "maghribAlarm" to log.maghribAlarm,
                    "ishaAlarm" to log.ishaAlarm,
                    "autoTrackEnabled" to log.autoTrackEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "fajr" to log.fajr,
                    "dhuhr" to log.dhuhr,
                    "asr" to log.asr,
                    "maghrib" to log.maghrib,
                    "isha" to log.isha,
                    "fajrTime" to log.fajrTime,
                    "dhuhrTime" to log.dhuhrTime,
                    "asrTime" to log.asrTime,
                    "maghribTime" to log.maghribTime,
                    "ishaTime" to log.ishaTime,
                    "fajrAlarm" to log.fajrAlarm,
                    "dhuhrAlarm" to log.dhuhrAlarm,
                    "asrAlarm" to log.asrAlarm,
                    "maghribAlarm" to log.maghribAlarm,
                    "ishaAlarm" to log.ishaAlarm,
                    "autoTrackEnabled" to log.autoTrackEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePrayerWaqtStatus(
        userId: String,
        currentLog: PrayerLog,
        waqt: PrayerWaqt,
        done: Boolean
    ): Result<Unit> {
        val updated = when (waqt) {
            PrayerWaqt.FAJR -> currentLog.copy(fajr = done)
            PrayerWaqt.DHUHR -> currentLog.copy(dhuhr = done)
            PrayerWaqt.ASR -> currentLog.copy(asr = done)
            PrayerWaqt.MAGHRIB -> currentLog.copy(maghrib = done)
            PrayerWaqt.ISHA -> currentLog.copy(isha = done)
        }
        return upsertPrayerLog(userId, updated)
    }

    // ---- Parent Pocket Checklist ----
    fun observeParentChecks(userId: String): Flow<List<ParentCheckItem>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/parent_checks"
        emitAll(
            db.collection("users").document(uid).collection("parent_checks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ParentCheckItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveParentCheck(userId: String, item: ParentCheckItem): Result<Unit> {
        val isCreate = item.id.isBlank()
        var path = "users/$userId/parent_checks"
        return try {
            val uid = requireMatchingUser(userId)
            val cleanChild = item.childName.trim().ifBlank { "সন্তান" }.take(80)
            val cleanTitle = item.title.trim().take(160)
            require(cleanTitle.isNotEmpty()) { "চেকলিস্টের বিবরণ লিখুন" }
            val safePoints = item.rewardPoints.coerceIn(0L, 1000L)
            val collection = db.collection("users").document(uid).collection("parent_checks")
            val docRef = if (isCreate) collection.document() else collection.document(item.id)
            path = docRef.path

            val base = mutableMapOf<String, Any?>(
                "childName" to cleanChild,
                "title" to cleanTitle,
                "category" to item.category,
                "dateKey" to item.dateKey,
                "completed" to item.completed,
                "rewardPoints" to safePoints,
                "parentNote" to item.parentNote?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                base["userId"] = uid
                base["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(base.filterValues { it != null }).await()
            } else {
                docRef.update(base.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleParentCheck(userId: String, checkId: String, completed: Boolean): Result<Unit> {
        val path = "users/$userId/parent_checks/$checkId"
        return try {
            val uid = requireMatchingUser(userId)
            require(checkId.isNotBlank())
            db.collection("users").document(uid).collection("parent_checks").document(checkId)
                .update(mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteParentCheck(userId: String, checkId: String): Result<Unit> {
        val path = "users/$userId/parent_checks/$checkId"
        return try {
            val uid = requireMatchingUser(userId)
            require(checkId.isNotBlank())
            db.collection("users").document(uid).collection("parent_checks").document(checkId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Super Admin System Config ----
    fun observeSystemConfig(userId: String): Flow<SystemConfig> = flow {
        val uid = requireMatchingUser(userId)
        val path = "system_config/$GLOBAL_CONFIG_DOC_ID"
        emitAll(
            db.collection("system_config").document(GLOBAL_CONFIG_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) SystemConfig()
                    else snapshot.toObject(SystemConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: SystemConfig()
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun saveSystemConfig(config: SystemConfig): Result<Unit> {
        val path = "system_config/$GLOBAL_CONFIG_DOC_ID"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("সাইন ইন প্রয়োজন")
            val email = user.email ?: ""
            check(email == SUPER_ADMIN_EMAIL && user.isEmailVerified) {
                "শুধুমাত্র ভেরিফাইড সুপার এডমিন ($SUPER_ADMIN_EMAIL) এই সেটিংস পরিবর্তন করতে পারবেন।"
            }
            val docRef = db.collection("system_config").document(GLOBAL_CONFIG_DOC_ID)
            val existing = docRef.get().await()
            val base = mutableMapOf<String, Any?>(
                "appBannerMessage" to config.appBannerMessage.trim().take(200),
                "defaultMonthlyBudget" to config.defaultMonthlyBudget.coerceIn(0.0, 1_000_000_000.0),
                "tasksEnabled" to config.tasksEnabled,
                "financeEnabled" to config.financeEnabled,
                "prayerEnabled" to config.prayerEnabled,
                "parentChecklistEnabled" to config.parentChecklistEnabled,
                "cloudBackupEnabled" to config.cloudBackupEnabled,
                "maintenanceNotice" to config.maintenanceNotice?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "updatedByEmail" to email.take(160),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                base["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(base.filterValues { it != null }).await()
            } else {
                docRef.update(base.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
