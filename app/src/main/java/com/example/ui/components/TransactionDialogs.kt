package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.model.CurrencyDisplay
import com.example.data.model.DengeCategories
import com.example.data.model.TransactionType
import com.example.ui.theme.DengeTheme
import com.example.util.DateUtils
import com.example.util.MoneyFormatter

@Composable
fun AddMoneyDialog(
    isIncome: Boolean,
    currentBalanceKurus: Long,
    currencyDisplay: CurrencyDisplay,
    onDismiss: () -> Unit,
    onSave: (amountKurus: Long, category: String, title: String, dateKey: String, note: String) -> Unit,
) {
    val categories = if (isIncome) DengeCategories.incomeCategories else DengeCategories.expenseCategories
    var amountText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var titleText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var dateKey by remember { mutableStateOf(DateUtils.todayKey()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val parsedAmount = remember(amountText) { MoneyFormatter.parseToKurus(amountText) }
    val exceedsBalance = !isIncome && parsedAmount != null && parsedAmount > currentBalanceKurus

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isIncome) "Para Ekle (Gelir)" else "Harcama Yap (Gider)",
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
                if (!isIncome) {
                    Surface(
                        color = if (exceedsBalance) DengeTheme.colors.expenseBg else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Mevcut Bakiye: ${MoneyFormatter.format(currentBalanceKurus, currencyDisplay)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (exceedsBalance) DengeTheme.colors.expense else MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            if (exceedsBalance) {
                                Text(
                                    text = "Uyarı: Harcama tutarı mevcut bakiyenden fazla. İşlem kaydedilemez.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DengeTheme.colors.expense,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorText = null
                    },
                    label = { Text(if (isIncome) "Eklenecek tutar (₺)" else "Harcama tutarı (₺)") },
                    placeholder = { Text("Örn: 500,00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = errorText != null || exceedsBalance,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(if (isIncome) "income_amount_input" else "expense_amount_input"),
                )

                Text(
                    text = if (isIncome) "Gelir Kategorisi" else "Harcama Kategorisi",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                        )
                    }
                }

                DatePickerField(
                    label = "İşlem Tarihi",
                    dateKey = dateKey,
                    onDateSelected = { if (it != null) dateKey = it },
                )

                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("Açıklama") },
                    placeholder = { Text(if (isIncome) "Örn: Haftalık harçlık" else "Örn: Market alışverişi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Not (isteğe bağlı)") },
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
                    val amount = MoneyFormatter.parseToKurus(amountText)
                    when {
                        amount == null || amount <= 0L -> errorText = "Lütfen sıfırdan büyük geçerli bir tutar gir."
                        !isIncome && amount > currentBalanceKurus -> errorText = "Mevcut bakiyenden fazla harcama yapılamaz."
                        else -> onSave(amount, selectedCategory, titleText, dateKey, noteText)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isIncome) DengeTheme.colors.income else DengeTheme.colors.expense,
                    contentColor = Color.White,
                ),
                modifier = Modifier.testTag(if (isIncome) "save_income_button" else "save_expense_button"),
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        },
    )
}

@Composable
fun ManualBalanceAdjustDialog(
    currentBalanceKurus: Long,
    currencyDisplay: CurrencyDisplay,
    onDismiss: () -> Unit,
    onSave: (newBalanceKurus: Long, note: String, dateKey: String) -> Unit,
) {
    var balanceText by remember { mutableStateOf(MoneyFormatter.toEditableInput(currentBalanceKurus)) }
    var noteText by remember { mutableStateOf("") }
    var dateKey by remember { mutableStateOf(DateUtils.todayKey()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val parsed = remember(balanceText) { MoneyFormatter.parseToKurus(balanceText) }
    val delta = if (parsed != null && parsed >= 0L) parsed - currentBalanceKurus else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mevcut Parayı Elle Güncelle", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Eski kayıtların silinmez. Girdiğin yeni tutar ile mevcut bakiye arasındaki fark otomatik olarak 'Bakiye Düzeltme' işlemi şeklinde kaydedilir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = {
                        balanceText = it
                        errorText = null
                    },
                    label = { Text("Yeni toplam bakiye (₺)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = errorText != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adjust_balance_input"),
                )
                if (delta != null && delta != 0L) {
                    Surface(
                        color = if (delta > 0) DengeTheme.colors.incomeBg else DengeTheme.colors.expenseBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Fark: ${MoneyFormatter.format(delta, currencyDisplay, showPlus = true)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (delta > 0) DengeTheme.colors.income else DengeTheme.colors.expense,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
                DatePickerField(
                    label = "Tarih",
                    dateKey = dateKey,
                    onDateSelected = { if (it != null) dateKey = it },
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Düzeltme notu (isteğe bağlı)") },
                    placeholder = { Text("Örn: Cüzdan sayımı farkı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = DengeTheme.colors.expense,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = MoneyFormatter.parseToKurus(balanceText)
                    if (value == null || value < 0L) {
                        errorText = "Geçerli ve sıfırdan küçük olmayan bir tutar gir."
                    } else {
                        onSave(value, noteText, dateKey)
                    }
                },
                modifier = Modifier.testTag("save_adjust_balance_button"),
            ) {
                Text("Güncelle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç")
            }
        },
    )
}

@Composable
fun EditTransactionDialog(
    transaction: TransactionEntity,
    onDismiss: () -> Unit,
    onSave: (TransactionEntity) -> Unit,
    onDelete: (TransactionEntity) -> Unit,
) {
    val isAdjustment = transaction.type == TransactionType.ADJUSTMENT
    val isInitial = transaction.type == TransactionType.INITIAL
    val categories = when (transaction.type) {
        TransactionType.INCOME -> DengeCategories.incomeCategories
        TransactionType.EXPENSE -> DengeCategories.expenseCategories
        TransactionType.PURCHASE -> DengeCategories.productCategories
        else -> listOf(transaction.category)
    }

    var amountText by remember { mutableStateOf(MoneyFormatter.toEditableInput(transaction.amountKurus)) }
    var titleText by remember { mutableStateOf(transaction.title) }
    var selectedCategory by remember { mutableStateOf(transaction.category) }
    var noteText by remember { mutableStateOf(transaction.note) }
    var dateKey by remember { mutableStateOf(transaction.dateKey) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        val extra = if (transaction.type == TransactionType.PURCHASE && transaction.linkedNeedItemId != null) {
            " Bu satın alma kaydı silindiğinde ilgili ürün tekrar aktif ihtiyaç listene alınacak."
        } else {
            ""
        }
        ConfirmActionDialog(
            title = "İşlemi Sil",
            message = "Bu işlemi silmek istediğine emin misin? Bakiye otomatik yeniden hesaplanacaktır.$extra",
            confirmText = "Sil",
            isDestructive = true,
            onConfirm = {
                confirmDelete = false
                onDelete(transaction)
            },
            onDismiss = { confirmDelete = false },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${transaction.type.labelTr} Detayı",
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
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorText = null
                    },
                    label = { Text(if (isAdjustment) "Düzeltme farkı (+/- ₺)" else "Tutar (₺)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = errorText != null,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (categories.size > 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) },
                            )
                        }
                    }
                }
                DatePickerField(
                    label = "Tarih",
                    dateKey = dateKey,
                    onDateSelected = { if (it != null) dateKey = it },
                )
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("Açıklama") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Not") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorText != null) {
                    Text(errorText!!, style = MaterialTheme.typography.bodySmall, color = DengeTheme.colors.expense)
                }
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = { confirmDelete = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = DengeTheme.colors.expense),
                ) {
                    Text("Bu işlemi sil")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = MoneyFormatter.parseToKurus(amountText)
                    when {
                        amount == null -> errorText = "Geçerli bir tutar gir."
                        isInitial && amount < 0L -> errorText = "Başlangıç bakiyesi negatif olamaz."
                        !isInitial && !isAdjustment && amount <= 0L -> errorText = "Tutar sıfırdan büyük olmalıdır."
                        else -> onSave(
                            transaction.copy(
                                amountKurus = amount,
                                title = titleText.trim(),
                                category = selectedCategory,
                                note = noteText.trim(),
                                dateKey = dateKey,
                                timestampMillis = DateUtils.dateKeyToMillis(dateKey, preserveCurrentTime = false),
                            ),
                        )
                    }
                },
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        },
    )
}
