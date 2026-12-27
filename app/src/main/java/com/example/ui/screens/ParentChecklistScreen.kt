package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.ParentCheckCategory
import com.example.data.model.ParentCheckItem
import com.example.data.model.formatBanglaDigits
import com.example.data.model.formatBengaliDateLabel
import com.example.data.model.todayDateKey
import com.example.ui.theme.LocalSemanticFinanceColors
import com.example.ui.theme.PlusJakartaFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentChecklistScreen(
    items: List<ParentCheckItem>,
    onSaveItem: (ParentCheckItem) -> Unit,
    onToggleItem: (ParentCheckItem, Boolean) -> Unit,
    onDeleteItem: (String) -> Unit,
    onSeedStarter: (String) -> Unit
) {
    val semantic = LocalSemanticFinanceColors.current
    val childNames = remember(items) {
        items.map { it.childName }.distinct().ifEmpty { listOf("আরিফ") }
    }
    var selectedChild by remember(childNames) { mutableStateOf(childNames.firstOrNull() ?: "আরিফ") }
    var selectedCategory by remember { mutableStateOf<ParentCheckCategory?>(null) }
    var showSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ParentCheckItem?>(null) }

    val childItems = remember(items, selectedChild, selectedCategory) {
        items.filter { item ->
            val matchChild = childNames.size <= 1 || item.childName == selectedChild
            val matchCat = selectedCategory == null || item.category == selectedCategory?.name
            matchChild && matchCat
        }
    }
    val doneCount = childItems.count { it.completed }
    val earnedStars = childItems.filter { it.completed }.sumOf { it.rewardPoints }
    val progress = if (childItems.isEmpty()) 0f else doneCount.toFloat() / childItems.size.toFloat()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Reward Stars Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF2B4C7E), Color(0xFF0E6E52))
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "অভিভাবক পকেট চেকলিস্ট",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                    Text(
                                        text = "পড়াশোনা ও ইবাদত মনিটরিং",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                }
                                Surface(
                                    color = Color(0xFFF2C15A),
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFF3E2900), modifier = Modifier.size(16.dp))
                                        Text(
                                            text = formatBanglaDigits(earnedStars.toString()),
                                            fontFamily = PlusJakartaFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF3E2900)
                                        )
                                    }
                                }
                            }
                            LinearProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                color = Color(0xFFF2C15A),
                                trackColor = Color.White.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50.dp))
                            )
                            Text(
                                text = "সম্পন্ন হয়েছে ${formatBanglaDigits("$doneCount/${childItems.size}")}টি কাজ",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            // Child Selector & Category Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (items.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            childNames.forEach { name ->
                                FilterChip(
                                    selected = selectedChild == name,
                                    onClick = { selectedChild = name },
                                    label = { Text(name) }
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("সব") }
                        )
                        ParentCheckCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = { Text(cat.labelBn) }
                            )
                        }
                    }
                }
            }

            if (childItems.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.FamilyRestroom,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = "সন্তানের জন্য আজকের চেকলিস্ট এখনো খালি",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "এক ক্লিকে পড়াশোনা ও ইবাদতের স্টার্টার চেকলিস্ট তৈরি করুন অথবা '+' দিয়ে নিজের মতো যোগ করুন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { onSeedStarter(selectedChild) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("seed_parent_checklist_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("স্টার্টার চেকলিস্ট তৈরি করুন")
                            }
                        }
                    }
                }
            } else {
                items(childItems, key = { it.id.ifBlank { it.hashCode().toString() } }) { item ->
                    val cat = ParentCheckCategory.fromRaw(item.category)
                    Surface(
                        color = if (item.completed) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = if (item.completed) 0.dp else 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                editingItem = item
                                showSheet = true
                            }
                            .testTag("parent_check_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onToggleItem(item, !item.completed) }) {
                                Icon(
                                    imageVector = if (item.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (item.completed) "সম্পন্ন" else "বাকি",
                                    tint = if (item.completed) semantic.income else MaterialTheme.colorScheme.outline
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${item.childName} • ${cat.labelBn} • ${formatBengaliDateLabel(item.dateKey)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                item.parentNote?.takeIf { it.isNotBlank() }?.let { n ->
                                    Text(
                                        text = "মন্তব্য: $n",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = formatBanglaDigits(item.rewardPoints.toString()),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteItem(item.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "মুছুন",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingItem = null
                showSheet = true
            },
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_parent_check_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "নতুন চেকলিস্ট যোগ করুন")
        }
    }

    if (showSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { showSheet = false }, sheetState = sheetState) {
            ParentCheckEditorSheet(
                defaultChildName = selectedChild,
                initial = editingItem,
                onDismiss = { showSheet = false },
                onSave = { item ->
                    onSaveItem(item)
                    selectedChild = item.childName
                    showSheet = false
                }
            )
        }
    }
}

@Composable
private fun ParentCheckEditorSheet(
    defaultChildName: String,
    initial: ParentCheckItem?,
    onDismiss: () -> Unit,
    onSave: (ParentCheckItem) -> Unit
) {
    var childName by remember { mutableStateOf(initial?.childName ?: defaultChildName) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var category by remember { mutableStateOf(ParentCheckCategory.fromRaw(initial?.category)) }
    var pointsText by remember { mutableStateOf((initial?.rewardPoints ?: 10L).toString()) }
    var note by remember { mutableStateOf(initial?.parentNote ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (initial == null) "নতুন অভিভাবক চেকলিস্ট" else "চেকলিস্ট সম্পাদনা",
            style = MaterialTheme.typography.headlineMedium
        )
        OutlinedTextField(
            value = childName,
            onValueChange = { childName = it },
            label = { Text("সন্তানের নাম *") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = title,
            onValueChange = { title = it; errorMsg = null },
            label = { Text("পড়াশোনা / ইবাদতের কাজ *") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("parent_check_title_input")
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ParentCheckCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat.labelBn) }
                )
            }
        }
        OutlinedTextField(
            value = pointsText,
            onValueChange = { pointsText = it.filter { c -> c.isDigit() } },
            label = { Text("রিওয়ার্ড স্টার পয়েন্ট (০-১০০০)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("অভিভাবকের মন্তব্য (ঐচ্ছিক)") },
            maxLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("বাতিল") }
            Button(
                onClick = {
                    if (title.isBlank()) {
                        errorMsg = "অনুগ্রহ করে কাজের বিবরণ লিখুন"
                        return@Button
                    }
                    onSave(
                        ParentCheckItem(
                            id = initial?.id ?: "",
                            userId = initial?.userId ?: "",
                            childName = childName.trim().ifBlank { "সন্তান" },
                            title = title.trim(),
                            category = category.name,
                            dateKey = initial?.dateKey ?: todayDateKey(),
                            completed = initial?.completed ?: false,
                            rewardPoints = (pointsText.toLongOrNull() ?: 10L).coerceIn(0L, 1000L),
                            parentNote = note.trim().ifBlank { null }
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("save_parent_check_button")
            ) {
                Text("সংরক্ষণ করুন")
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}
