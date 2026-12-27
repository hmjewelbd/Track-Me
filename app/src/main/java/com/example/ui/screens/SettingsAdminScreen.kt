package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.DarkModePref
import com.example.data.model.SUPER_ADMIN_EMAIL
import com.example.data.model.SystemConfig
import com.example.data.model.UserProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAdminScreen(
    userEmail: String,
    profile: UserProfile?,
    darkModePref: DarkModePref,
    isSuperAdmin: Boolean,
    systemConfig: SystemConfig,
    onBack: () -> Unit,
    onChangeDarkMode: (DarkModePref) -> Unit,
    onSaveProfile: (String, Double, Double, Double) -> Unit,
    onSetPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onLockNow: () -> Unit,
    onSaveSystemConfig: (SystemConfig) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)

    var showPinDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    var nameInput by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var budgetInput by remember(profile?.monthlyBudget) { mutableStateOf((profile?.monthlyBudget ?: 25000.0).toInt().toString()) }
    var cashInput by remember(profile?.cashBalance) { mutableStateOf((profile?.cashBalance ?: 0.0).toInt().toString()) }
    var savingsInput by remember(profile?.savingsBalance) { mutableStateOf((profile?.savingsBalance ?: 0.0).toInt().toString()) }

    // Super Admin editable fields
    var bannerInput by remember(systemConfig.appBannerMessage) { mutableStateOf(systemConfig.appBannerMessage) }
    var maintenanceInput by remember(systemConfig.maintenanceNotice) { mutableStateOf(systemConfig.maintenanceNotice ?: "") }
    var defaultBudgetInput by remember(systemConfig.defaultMonthlyBudget) { mutableStateOf(systemConfig.defaultMonthlyBudget.toInt().toString()) }
    var tasksEnabled by remember(systemConfig.tasksEnabled) { mutableStateOf(systemConfig.tasksEnabled) }
    var financeEnabled by remember(systemConfig.financeEnabled) { mutableStateOf(systemConfig.financeEnabled) }
    var prayerEnabled by remember(systemConfig.prayerEnabled) { mutableStateOf(systemConfig.prayerEnabled) }
    var parentEnabled by remember(systemConfig.parentChecklistEnabled) { mutableStateOf(systemConfig.parentChecklistEnabled) }
    var backupEnabled by remember(systemConfig.cloudBackupEnabled) { mutableStateOf(systemConfig.cloudBackupEnabled) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("সেটিংস ও এডমিন প্যানেল") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "ফিরে যান")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Account & Cloud Backup Card
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSuperAdmin) Icons.Rounded.VerifiedUser else Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.displayName ?: "ব্যবহারকারী",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = if (isSuperAdmin) "সুপার এডমিন • ক্লাউড সিংক সক্রিয়" else "ক্লাউড সিংক ও ব্যাকআপ সক্রিয়",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Dark Mode Selector
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("থিম ও ডার্ক মোড", style = MaterialTheme.typography.titleMedium)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DarkModePref.entries.forEach { pref ->
                                    FilterChip(
                                        selected = darkModePref == pref,
                                        onClick = { onChangeDarkMode(pref) },
                                        label = { Text(pref.labelBn) },
                                        modifier = Modifier.testTag("theme_chip_${pref.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Security PIN Card
                item {
                    val pinActive = profile?.pinEnabled == true
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("সিকিউরিটি পিন সুরক্ষা", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (pinActive) "পিন লক চালু আছে (এনক্রিপ্টেড হ্যাশ)" else "সব ডেটা নিরাপদ রাখতে ৪-৬ ডিজিটের পিন সেট করুন",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { showPinDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("setup_pin_button")
                                ) {
                                    Text(if (pinActive) "পিন পরিবর্তন" else "পিন চালু করুন")
                                }
                                if (pinActive) {
                                    OutlinedButton(
                                        onClick = onLockNow,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("এখনই লক করুন")
                                    }
                                }
                            }
                            if (pinActive) {
                                TextButton(onClick = onDisablePin) {
                                    Text("পিন লক বন্ধ করুন", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                // Profile & Monthly Budget Defaults
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("প্রোফাইল ও মাসিক বাজেট", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                label = { Text("আপনার নাম") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = budgetInput,
                                    onValueChange = { budgetInput = it.filter { c -> c.isDigit() } },
                                    label = { Text("মাসিক বাজেট (৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = cashInput,
                                    onValueChange = { cashInput = it.filter { c -> c.isDigit() || c == '-' } },
                                    label = { Text("শুরুর নগদ (৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = savingsInput,
                                onValueChange = { savingsInput = it.filter { c -> c.isDigit() } },
                                label = { Text("পূর্বের সঞ্চয় (৳)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onSaveProfile(
                                        nameInput,
                                        budgetInput.toDoubleOrNull() ?: 25000.0,
                                        cashInput.toDoubleOrNull() ?: 0.0,
                                        savingsInput.toDoubleOrNull() ?: 0.0
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("প্রোফাইল আপডেট করুন") }
                        }
                    }
                }

                // Super Admin Control Panel (only active for verified hmjewelbd@gmail.com)
                item {
                    Surface(
                        color = if (isSuperAdmin) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Column {
                                    Text("সুপার এডমিন কন্ট্রোল প্যানেল", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "অনুমোদিত ইমেইল: $SUPER_ADMIN_EMAIL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (!isSuperAdmin) {
                                Text(
                                    text = "এই প্যানেলটি শুধুমাত্র ভেরিফাইড সুপার এডমিন ($SUPER_ADMIN_EMAIL) অ্যাকাউন্ট দিয়ে পরিবর্তন করা যাবে।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                OutlinedTextField(
                                    value = bannerInput,
                                    onValueChange = { bannerInput = it },
                                    label = { Text("ড্যাশবোর্ড স্বাগতম বার্তা") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = maintenanceInput,
                                    onValueChange = { maintenanceInput = it },
                                    label = { Text("জরুরি নোটিশ (ঐচ্ছিক)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = defaultBudgetInput,
                                    onValueChange = { defaultBudgetInput = it.filter { c -> c.isDigit() } },
                                    label = { Text("ডিফল্ট মাসিক বাজেট (৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                AdminToggleRow("দৈনন্দিন কাজ মডিউল", tasksEnabled) { tasksEnabled = it }
                                AdminToggleRow("আয়-ব্যয় ও বাজেট মডিউল", financeEnabled) { financeEnabled = it }
                                AdminToggleRow("নামাজ ও আযান অ্যালার্ট", prayerEnabled) { prayerEnabled = it }
                                AdminToggleRow("অভিভাবক পকেট চেকলিস্ট", parentEnabled) { parentEnabled = it }
                                AdminToggleRow("ক্লাউড ব্যাকআপ সিংক", backupEnabled) { backupEnabled = it }

                                Button(
                                    onClick = {
                                        onSaveSystemConfig(
                                            systemConfig.copy(
                                                appBannerMessage = bannerInput.trim(),
                                                maintenanceNotice = maintenanceInput.trim().ifBlank { null },
                                                defaultMonthlyBudget = defaultBudgetInput.toDoubleOrNull() ?: 25000.0,
                                                tasksEnabled = tasksEnabled,
                                                financeEnabled = financeEnabled,
                                                prayerEnabled = prayerEnabled,
                                                parentChecklistEnabled = parentEnabled,
                                                cloudBackupEnabled = backupEnabled
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    modifier = Modifier.fillMaxWidth().testTag("save_admin_config_button")
                                ) {
                                    Text("গ্লোবাল এডমিন সেটিংস সেভ করুন")
                                }
                            }
                        }
                    }
                }

                // Sign Out
                item {
                    OutlinedButton(
                        onClick = { showSignOutDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("গুগল অ্যাকাউন্ট থেকে সাইন আউট")
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }

    if (showPinDialog) {
        var pin1 by remember { mutableStateOf("") }
        var pin2 by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("নতুন সিকিউরিটি পিন সেট করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pin1,
                        onValueChange = { if (it.length <= 6) pin1 = it.filter { c -> c.isDigit() }; err = null },
                        label = { Text("নতুন পিন (৪-৬ সংখ্যা)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = pin2,
                        onValueChange = { if (it.length <= 6) pin2 = it.filter { c -> c.isDigit() }; err = null },
                        label = { Text("পিন নিশ্চিত করুন") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pin1.length !in 4..6) {
                        err = "৪ থেকে ৬ ডিজিটের সংখ্যা দিন"
                    } else if (pin1 != pin2) {
                        err = "দুটি পিন মিলছে না"
                    } else {
                        onSetPin(pin1)
                        showPinDialog = false
                    }
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("বাতিল") } }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("সাইন আউট করবেন?") },
            text = { Text("আপনার সব ডেটা ক্লাউডে নিরাপদে ব্যাকআপ থাকবে। পুনরায় গুগল দিয়ে সাইন ইন করলেই সব ফিরে পাবেন।") },
            confirmButton = {
                Button(
                    onClick = { showSignOutDialog = false; onSignOut() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("সাইন আউট") }
            },
            dismissButton = { TextButton(onClick = { showSignOutDialog = false }) { Text("থাকুক") } }
        )
    }
}

@Composable
private fun AdminToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
