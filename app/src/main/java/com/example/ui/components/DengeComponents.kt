package com.example.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.PriorityLevel
import com.example.data.model.TransactionType
import com.example.ui.theme.DengeTheme
import com.example.util.DateUtils
import java.util.Calendar

@Composable
fun priorityColor(priority: PriorityLevel): Color = when (priority) {
    PriorityLevel.URGENT -> DengeTheme.colors.urgent
    PriorityLevel.IMPORTANT -> DengeTheme.colors.important
    PriorityLevel.DEFERRABLE -> DengeTheme.colors.deferrable
}

@Composable
fun priorityBgColor(priority: PriorityLevel): Color = when (priority) {
    PriorityLevel.URGENT -> DengeTheme.colors.urgentBg
    PriorityLevel.IMPORTANT -> DengeTheme.colors.importantBg
    PriorityLevel.DEFERRABLE -> DengeTheme.colors.deferrableBg
}

fun priorityIcon(priority: PriorityLevel): ImageVector = when (priority) {
    PriorityLevel.URGENT -> Icons.Rounded.PriorityHigh
    PriorityLevel.IMPORTANT -> Icons.Rounded.WarningAmber
    PriorityLevel.DEFERRABLE -> Icons.Rounded.Schedule
}

fun categoryIcon(category: String): ImageVector = when (category.lowercase()) {
    "maaş" -> Icons.Rounded.Payments
    "harçlık" -> Icons.Rounded.AccountBalanceWallet
    "hediye" -> Icons.Rounded.CardGiftcard
    "ek gelir" -> Icons.Rounded.TrendingUp
    "satış geliri" -> Icons.Rounded.Sell
    "yiyecek" -> Icons.Rounded.Fastfood
    "ulaşım" -> Icons.Rounded.DirectionsBus
    "giyim" -> Icons.Rounded.Checkroom
    "ayakkabı" -> Icons.Rounded.LocalMall
    "kişisel bakım" -> Icons.Rounded.Spa
    "eğitim" -> Icons.Rounded.School
    "eğlence" -> Icons.Rounded.SportsEsports
    "alışveriş" -> Icons.Rounded.LocalMall
    "elektronik" -> Icons.Rounded.Devices
    "sağlık ve günlük ihtiyaçlar" -> Icons.Rounded.Favorite
    "ev ve yaşam" -> Icons.Rounded.Home
    "hobi" -> Icons.Rounded.SportsEsports
    "bakiye düzeltme" -> Icons.Rounded.Tune
    else -> Icons.Rounded.Inventory2
}

@Composable
fun transactionAccentColor(type: TransactionType, signedAmount: Long): Color = when {
    type == TransactionType.INCOME || type == TransactionType.INITIAL -> DengeTheme.colors.income
    type == TransactionType.ADJUSTMENT -> if (signedAmount >= 0L) DengeTheme.colors.income else DengeTheme.colors.expense
    else -> DengeTheme.colors.expense
}

@Composable
fun PriorityBadge(
    priority: PriorityLevel,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val fg = priorityColor(priority)
    val bg = priorityBgColor(priority)
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg),
            )
            Text(
                text = if (compact) priority.shortTitleTr else "${priority.levelNumber}. ${priority.shortTitleTr}",
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun DatePickerField(
    label: String,
    dateKey: String?,
    placeholder: String = "Tarih seç",
    allowClear: Boolean = false,
    onDateSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    OutlinedCard(
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                val cal = Calendar.getInstance()
                if (dateKey != null && DateUtils.isValidDateKey(dateKey)) {
                    cal.timeInMillis = DateUtils.dateKeyToMillis(dateKey)
                }
                DatePickerDialog(
                    context,
                    { _, year, month, day ->
                        val picked = String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                        onDateSelected(picked)
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH),
                ).show()
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = dateKey?.let { DateUtils.formatDateLong(it) } ?: placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (dateKey != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (allowClear && dateKey != null) {
                TextButton(
                    onClick = { onDateSelected(null) },
                ) {
                    Text("Temizle")
                }
            }
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmText: String,
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = DengeTheme.colors.expense,
                        contentColor = Color.White,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier.testTag("confirm_dialog_button"),
            ) {
                Text(confirmText)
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
fun DengeEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
