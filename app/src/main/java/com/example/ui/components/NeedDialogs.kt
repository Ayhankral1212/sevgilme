package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.NeedItemEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.SavingsHistoryEntity
import com.example.data.model.CurrencyDisplay
import com.example.data.model.DengeCategories
import com.example.data.model.PriorityLevel
import com.example.domain.BudgetCalculator
import com.example.ui.theme.DengeTheme
import com.example.util.DateUtils
import com.example.util.MoneyFormatter

@Composable
fun AddEditNeedItemDialog(
    initialItem: NeedItemEntity? = null,
    defaultPriority: PriorityLevel = PriorityLevel.URGENT,
    onDismiss: () -> Unit,
    onSave: (NeedItemEntity) -> Unit,
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initialItem?.name ?: "") }
    var priceText by remember { mutableStateOf(initialItem?.let { MoneyFormatter.toEditableInput(it.estimatedPriceKurus) } ?: "") }
    var priority by remember { mutableStateOf(initialItem?.priority ?: defaultPriority) }
    var category by remember { mutableStateOf(initialItem?.category ?: DengeCategories.productCategories.first()) }
    var savingsText by remember { mutableStateOf(initialItem?.let { MoneyFormatter.toEditableInput(it.allocatedSavingsKurus) } ?: "") }
    var description by remember { mutableStateOf(initialItem?.description ?: "") }
    var targetDateKey by remember { mutableStateOf(initialItem?.targetDateKey) }
    var imageUri by remember { mutableStateOf(initialItem?.imageUri) }
    var note by remember { mutableStateOf(initialItem?.note ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            imageUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialItem == null) "Yeni İhtiyaç / Ürün Ekle" else "Ürünü Düzenle",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorText = null
                    },
                    label = { Text("Ürün adı *") },
                    placeholder = { Text("Örn: Günlük spor ayakkabı") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("need_name_input"),
                )

                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = it
                        errorText = null
                    },
                    label = { Text("Tahmini fiyat (₺) *") },
                    placeholder = { Text("Örn: 2.500,00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("need_price_input"),
                )

                Text(
                    text = "İhtiyaç Seviyesi",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    PriorityLevel.entries.forEach { level ->
                        val activeColor = priorityColor(level)
                        FilterChip(
                            selected = priority == level,
                            onClick = { priority = level },
                            label = { Text(level.shortTitleTr) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = priorityBgColor(level),
                                selectedLabelColor = activeColor,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text(
                    text = priority.descriptionTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = priorityColor(priority),
                )

                Text(
                    text = "Kategori",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    DengeCategories.productCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) },
                        )
                    }
                }

                OutlinedTextField(
                    value = savingsText,
                    onValueChange = {
                        savingsText = it
                        errorText = null
                    },
                    label = { Text("Bu ürün için ayrılan birikim (₺)") },
                    supportingText = { Text("Toplam bakiyeye tekrar eklenmez; yalnızca hedef ilerlemesini gösterir.") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )

                DatePickerField(
                    label = "Almak istediğim tarih (isteğe bağlı)",
                    dateKey = targetDateKey,
                    placeholder = "Hedef tarih seçilmedi",
                    allowClear = true,
                    onDateSelected = { targetDateKey = it },
                )

                // Zero-permission Photo Picker
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (imageUri != null) {
                        Box {
                            AsyncImage(
                                model = imageUri,
                                contentDescription = "Ürün görseli",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            IconButton(
                                onClick = { imageUri = null },
                                modifier = Modifier.align(Alignment.TopEnd),
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Görseli kaldır",
                                    tint = DengeTheme.colors.expense,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(99.dp)),
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (imageUri == null) "Görsel Ekle (İsteğe Bağlı)" else "Görseli Değiştir")
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Kısa açıklama") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Özel not") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = DengeTheme.colors.expense,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = MoneyFormatter.parseToKurus(priceText)
                    val savings = if (savingsText.isBlank()) 0L else MoneyFormatter.parseToKurus(savingsText)
                    when {
                        name.trim().isEmpty() -> errorText = "Ürün adı boş bırakılamaz."
                        price == null || price <= 0L -> errorText = "Geçerli ve sıfırdan büyük bir fiyat gir."
                        savings == null || savings < 0L -> errorText = "Birikim tutarı geçersiz."
                        else -> onSave(
                            (initialItem ?: NeedItemEntity(
                                name = name.trim(),
                                estimatedPriceKurus = price,
                                priority = priority,
                                category = category,
                            )).copy(
                                name = name.trim(),
                                estimatedPriceKurus = price,
                                priority = priority,
                                category = category,
                                allocatedSavingsKurus = savings.coerceAtMost(price),
                                description = description.trim(),
                                targetDateKey = targetDateKey,
                                imageUri = imageUri,
                                note = note.trim(),
                            ),
                        )
                    }
                },
                modifier = Modifier.testTag("save_need_button"),
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        },
    )
}

@Composable
fun NeedSavingsDialog(
    item: NeedItemEntity,
    currencyDisplay: CurrencyDisplay,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
) {
    var modeAdd by remember { mutableStateOf(true) }
    var amountText by remember { mutableStateOf("") }
    var directSetText by remember { mutableStateOf(MoneyFormatter.toEditableInput(item.allocatedSavingsKurus)) }
    var directMode by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val percent = BudgetCalculator.calculateNeedProgressPercent(item)
    val remaining = (item.estimatedPriceKurus - item.allocatedSavingsKurus).coerceAtLeast(0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ürün Birikimi: ${item.name}", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Hedef: ${MoneyFormatter.format(item.estimatedPriceKurus, currencyDisplay)}",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = "Ayrılan: ${MoneyFormatter.format(item.allocatedSavingsKurus, currencyDisplay)} (%$percent) · Kalan: ${MoneyFormatter.format(remaining, currencyDisplay)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        LinearProgressIndicator(
                            progress = { percent / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp)),
                        )
                    }
                }
                Text(
                    text = "Not: Ayrılan para toplam bakiyenin içindedir; bakiyeye ikinci kez eklenmez.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = !directMode && modeAdd,
                        onClick = { directMode = false; modeAdd = true; errorText = null },
                        label = { Text("Ekle") },
                    )
                    FilterChip(
                        selected = !directMode && !modeAdd,
                        onClick = { directMode = false; modeAdd = false; errorText = null },
                        label = { Text("Azalt") },
                    )
                    FilterChip(
                        selected = directMode,
                        onClick = { directMode = true; errorText = null },
                        label = { Text("Düzenle") },
                    )
                }

                if (directMode) {
                    OutlinedTextField(
                        value = directSetText,
                        onValueChange = { directSetText = it; errorText = null },
                        label = { Text("Yeni ayrılan birikim (₺)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; errorText = null },
                        label = { Text(if (modeAdd) "Eklenecek tutar (₺)" else "Azaltılacak tutar (₺)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (errorText != null) {
                    Text(errorText!!, style = MaterialTheme.typography.bodySmall, color = DengeTheme.colors.expense)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val newVal = if (directMode) {
                        MoneyFormatter.parseToKurus(directSetText)
                    } else {
                        val delta = MoneyFormatter.parseToKurus(amountText)
                        if (delta == null || delta <= 0L) null
                        else if (modeAdd) item.allocatedSavingsKurus + delta else item.allocatedSavingsKurus - delta
                    }
                    when {
                        newVal == null -> errorText = "Geçerli bir tutar gir."
                        newVal < 0L -> errorText = "Birikim sıfırdan küçük olamaz."
                        else -> onSave(newVal.coerceAtMost(item.estimatedPriceKurus))
                    }
                },
            ) {
                Text("Güncelle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        },
    )
}

@Composable
fun AddEditSavingsGoalDialog(
    initialGoal: SavingsGoalEntity? = null,
    onDismiss: () -> Unit,
    onSave: (SavingsGoalEntity) -> Unit,
) {
    var name by remember { mutableStateOf(initialGoal?.name ?: "") }
    var targetText by remember { mutableStateOf(initialGoal?.let { MoneyFormatter.toEditableInput(it.targetAmountKurus) } ?: "") }
    var savedText by remember { mutableStateOf(initialGoal?.let { MoneyFormatter.toEditableInput(it.savedAmountKurus) } ?: "") }
    var targetDateKey by remember { mutableStateOf(initialGoal?.targetDateKey) }
    var note by remember { mutableStateOf(initialGoal?.note ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialGoal == null) "Yeni Birikim Hedefi" else "Hedefi Düzenle", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("Hedef adı *") },
                    placeholder = { Text("Örn: Yeni telefon") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it; errorText = null },
                    label = { Text("Hedef tutarı (₺) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = savedText,
                    onValueChange = { savedText = it; errorText = null },
                    label = { Text("Şu ana kadar biriken (₺)") },
                    supportingText = { Text("Planlanan tutar toplam bakiyeye ikinci kez eklenmez.") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                DatePickerField(
                    label = "Hedef tarih (isteğe bağlı)",
                    dateKey = targetDateKey,
                    allowClear = true,
                    onDateSelected = { targetDateKey = it },
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Not") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorText != null) {
                    Text(errorText!!, style = MaterialTheme.typography.bodySmall, color = DengeTheme.colors.expense)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = MoneyFormatter.parseToKurus(targetText)
                    val saved = if (savedText.isBlank()) 0L else MoneyFormatter.parseToKurus(savedText)
                    when {
                        name.trim().isEmpty() -> errorText = "Hedef adı boş olamaz."
                        target == null || target <= 0L -> errorText = "Hedef tutarı sıfırdan büyük olmalıdır."
                        saved == null || saved < 0L -> errorText = "Biriken tutar geçersiz."
                        else -> onSave(
                            (initialGoal ?: SavingsGoalEntity(name = name.trim(), targetAmountKurus = target)).copy(
                                name = name.trim(),
                                targetAmountKurus = target,
                                savedAmountKurus = saved,
                                targetDateKey = targetDateKey,
                                note = note.trim(),
                            ),
                        )
                    }
                },
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } },
    )
}

@Composable
fun AdjustGoalSavingsDialog(
    goal: SavingsGoalEntity,
    history: List<SavingsHistoryEntity>,
    currencyDisplay: CurrencyDisplay,
    onDismiss: () -> Unit,
    onApply: (deltaKurus: Long, note: String, recordAsExpenseTransfer: Boolean) -> Unit,
) {
    var isAdd by remember { mutableStateOf(true) }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var recordTransfer by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(goal.name, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                val pct = BudgetCalculator.calculateGoalProgressPercent(goal)
                Text(
                    text = "Biriken: ${MoneyFormatter.format(goal.savedAmountKurus, currencyDisplay)} / ${MoneyFormatter.format(goal.targetAmountKurus, currencyDisplay)} (%$pct)",
                    style = MaterialTheme.typography.labelLarge,
                )
                LinearProgressIndicator(
                    progress = { pct / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(99.dp)),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = isAdd, onClick = { isAdd = true; errorText = null }, label = { Text("Birikim Ekle") })
                    FilterChip(selected = !isAdd, onClick = { isAdd = false; recordTransfer = false; errorText = null }, label = { Text("Azalt") })
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorText = null },
                    label = { Text("Tutar (₺)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Not (isteğe bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (isAdd) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { recordTransfer = !recordTransfer },
                    ) {
                        Checkbox(checked = recordTransfer, onCheckedChange = { recordTransfer = it })
                        Text(
                            text = "Ayrı hesaba aktarıldı olarak gidere işle (işaretsizse toplam bakiye değişmez)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (errorText != null) {
                    Text(errorText!!, style = MaterialTheme.typography.bodySmall, color = DengeTheme.colors.expense)
                }

                if (history.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Birikim Geçmişi", style = MaterialTheme.typography.titleSmall)
                    history.take(8).forEach { h ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(h.note, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text(DateUtils.formatDateShort(h.dateKey), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = MoneyFormatter.format(h.deltaKurus, currencyDisplay, showPlus = true),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (h.deltaKurus >= 0) DengeTheme.colors.income else DengeTheme.colors.expense,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = MoneyFormatter.parseToKurus(amountText)
                    when {
                        amount == null || amount <= 0L -> errorText = "Sıfırdan büyük geçerli bir tutar gir."
                        !isAdd && amount > goal.savedAmountKurus -> errorText = "Biriken tutardan fazla azaltamazsın."
                        else -> onApply(if (isAdd) amount else -amount, noteText, recordTransfer)
                    }
                },
            ) {
                Text("Uygula")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kapat") } },
    )
}
