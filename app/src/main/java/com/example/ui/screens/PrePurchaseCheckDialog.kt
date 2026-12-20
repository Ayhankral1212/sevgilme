package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyDisplay
import com.example.domain.PrePurchaseAnalysis
import com.example.domain.PrePurchaseRisk
import com.example.ui.components.DatePickerField
import com.example.ui.components.PriorityBadge
import com.example.ui.theme.DengeTheme
import com.example.util.DateUtils
import com.example.util.MoneyFormatter

@Composable
fun PrePurchaseCheckDialog(
    analysis: PrePurchaseAnalysis,
    currencyDisplay: CurrencyDisplay,
    onCancel: () -> Unit,
    onBuyLater: () -> Unit,
    onConfirmPurchase: (actualPriceKurus: Long, dateKey: String, note: String) -> Unit,
) {
    var confirmStep by remember { mutableStateOf(false) }
    var actualPriceText by remember { mutableStateOf(MoneyFormatter.toEditableInput(analysis.item.estimatedPriceKurus)) }
    var dateKey by remember { mutableStateOf(DateUtils.todayKey()) }
    var noteText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val (bg, fg, icon) = when (analysis.risk) {
        PrePurchaseRisk.SAFE -> Triple(DengeTheme.colors.incomeBg, DengeTheme.colors.income, Icons.Rounded.CheckCircle)
        PrePurchaseRisk.RISKS_IMPORTANT -> Triple(DengeTheme.colors.importantBg, DengeTheme.colors.important, Icons.Rounded.WarningAmber)
        PrePurchaseRisk.RISKS_URGENT -> Triple(DengeTheme.colors.urgentBg, DengeTheme.colors.urgent, Icons.Rounded.ErrorOutline)
        PrePurchaseRisk.INSUFFICIENT_BALANCE -> Triple(DengeTheme.colors.expenseBg, DengeTheme.colors.expense, Icons.Rounded.ErrorOutline)
    }

    val isInsufficient = analysis.risk == PrePurchaseRisk.INSUFFICIENT_BALANCE

    AlertDialog(
        onDismissRequest = onCancel,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.ShoppingBag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = if (confirmStep) "Gerçek Satın Alma Tutarı" else "Satın Almadan Önce Düşün",
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                if (!confirmStep) {
                    // Product Header
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = analysis.item.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                PriorityBadge(priority = analysis.item.priority)
                            }
                            Text(
                                text = "Tahmini Fiyat: ${MoneyFormatter.format(analysis.item.estimatedPriceKurus, currencyDisplay)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Numbers breakdown
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(14.dp),
                        ) {
                            CheckMetricRow(
                                label = "Mevcut paran",
                                value = MoneyFormatter.format(analysis.currentBalanceKurus, currencyDisplay),
                                valueColor = MaterialTheme.colorScheme.onSurface,
                            )
                            CheckMetricRow(
                                label = "Satın aldıktan sonra kalan",
                                value = MoneyFormatter.format(analysis.remainingAfterPurchaseKurus, currencyDisplay),
                                valueColor = if (analysis.remainingAfterPurchaseKurus < 0L) DengeTheme.colors.expense else DengeTheme.colors.info,
                                bold = true,
                            )
                            HorizontalDivider()
                            CheckMetricRow(
                                label = "Bekleyen acil ihtiyaç toplamı",
                                value = MoneyFormatter.format(analysis.otherUrgentCostKurus, currencyDisplay),
                                valueColor = DengeTheme.colors.urgent,
                            )
                            CheckMetricRow(
                                label = "Bekleyen önemli ihtiyaç toplamı",
                                value = MoneyFormatter.format(analysis.otherImportantCostKurus, currencyDisplay),
                                valueColor = DengeTheme.colors.important,
                            )
                        }
                    }

                    // Evaluation Banner
                    Surface(
                        color = bg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pre_purchase_risk_banner"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = analysis.headline,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = fg,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = analysis.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                )
                            }
                        }
                    }

                    // Action buttons inside stacked layout so all 3 Turkish labels fit cleanly
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (!isInsufficient) {
                                    confirmStep = true
                                }
                            },
                            enabled = !isInsufficient,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (analysis.risk == PrePurchaseRisk.SAFE) DengeTheme.colors.income else fg,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pre_purchase_proceed_button"),
                        ) {
                            Text(if (analysis.risk == PrePurchaseRisk.SAFE) "Satın Almaya Devam Et" else "Yine de Satın Al")
                        }
                        OutlinedButton(
                            onClick = onBuyLater,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pre_purchase_defer_button"),
                        ) {
                            Text("Daha Sonra Al (Ertele)")
                        }
                        TextButton(
                            onClick = onCancel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pre_purchase_cancel_button"),
                        ) {
                            Text("Alışverişi İptal Et")
                        }
                    }
                } else {
                    Text(
                        text = "Tahmini fiyat ile ödediğin gerçek tutar farklı olabilir. Gerçekten ödediğin tutarı gir; bakiye yalnızca bu tutar kadar azalacaktır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = actualPriceText,
                        onValueChange = {
                            actualPriceText = it
                            errorText = null
                        },
                        label = { Text("Gerçek satın alma tutarı (₺)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = errorText != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pre_purchase_actual_price_input"),
                    )
                    DatePickerField(
                        label = "Satın alma tarihi",
                        dateKey = dateKey,
                        onDateSelected = { if (it != null) dateKey = it },
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Not (isteğe bağlı)") },
                        placeholder = { Text("Örn: İndirimli alındı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val parsed = MoneyFormatter.parseToKurus(actualPriceText)
                    if (parsed != null && parsed > 0L) {
                        val after = analysis.currentBalanceKurus - parsed
                        Surface(
                            color = if (after < 0L) DengeTheme.colors.expenseBg else DengeTheme.colors.infoBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (after < 0L) {
                                    "Uyarı: Girilen tutar mevcut bakiyenden fazla!"
                                } else {
                                    "İşlem sonrası yeni bakiyen: ${MoneyFormatter.format(after, currencyDisplay)}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (after < 0L) DengeTheme.colors.expense else DengeTheme.colors.info,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                    if (errorText != null) {
                        Text(errorText!!, style = MaterialTheme.typography.bodySmall, color = DengeTheme.colors.expense)
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            val amount = MoneyFormatter.parseToKurus(actualPriceText)
                            when {
                                amount == null || amount <= 0L -> errorText = "Sıfırdan büyük geçerli bir tutar gir."
                                amount > analysis.currentBalanceKurus -> errorText = "Bakiyenden fazla ödeme kaydedilemez."
                                else -> onConfirmPurchase(amount, dateKey, noteText)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DengeTheme.colors.income, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pre_purchase_confirm_button"),
                    ) {
                        Text("Satın Almayı Onayla")
                    }
                    TextButton(
                        onClick = { confirmStep = false },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Geri Dön")
                    }
                }
            }
        },
        confirmButton = {},
    )
}

@Composable
private fun CheckMetricRow(
    label: String,
    value: String,
    valueColor: Color,
    bold: Boolean = false,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor,
        )
    }
}
