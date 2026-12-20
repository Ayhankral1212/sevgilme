package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.CurrencyDisplay
import com.example.data.model.NeedSortOption
import com.example.data.model.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.theme.DengeTheme
import com.example.util.DateUtils
import com.example.util.MoneyFormatter
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    initialBalanceKurus: Long,
    currentBalanceKurus: Long,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetCurrencyDisplay: (CurrencyDisplay) -> Unit,
    onSetDefaultSort: (NeedSortOption) -> Unit,
    onSetRemindersEnabled: (Boolean) -> Unit,
    onSetDailyControlReminder: (Boolean) -> Unit,
    onSetExpenseLogReminder: (Boolean) -> Unit,
    onSetUrgentNeedReminder: (Boolean) -> Unit,
    onSetSavingsGoalReminder: (Boolean) -> Unit,
    onSetReminderTime: (Int, Int) -> Unit,
    onAdjustBalance: () -> Unit,
    onExportJson: suspend () -> String,
    onExportCsv: suspend () -> String,
    onImportJson: (String) -> Unit,
    onClearAllData: () -> Unit,
    onNotifyMessage: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var confirmClearStep1 by remember { mutableStateOf(false) }
    var confirmClearStep2 by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onSetRemindersEnabled(true)
        } else {
            onSetRemindersEnabled(false)
            onNotifyMessage("Bildirim izni verilmedi. Ayarlardan tekrar açabilirsin.", true)
        }
    }

    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Dosya yazılamadı.")
                }.onSuccess {
                    onNotifyMessage("JSON yedeği başarıyla kaydedildi.", false)
                }.onFailure {
                    onNotifyMessage("Yedek kaydedilemedi: ${it.message}", true)
                }
            }
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val csv = onExportCsv()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Dosya yazılamadı.")
                }.onSuccess {
                    onNotifyMessage("İşlem geçmişi CSV olarak dışa aktarıldı.", false)
                }.onFailure {
                    onNotifyMessage("CSV oluşturulamadı: ${it.message}", true)
                }
            }
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Dosya okunamadı.")
                }.onSuccess { raw ->
                    pendingRestoreJson = raw
                }.onFailure {
                    onNotifyMessage("Dosya okunamadı: ${it.message}", true)
                }
            }
        }
    }

    pendingRestoreJson?.let { raw ->
        ConfirmActionDialog(
            title = "Yedekten Geri Yükle",
            message = "Dikkat: Geri yükleme işlemi mevcut bütün verilerinin üzerine yazacaktır. Devam etmek istiyor musun?",
            confirmText = "Geri Yükle",
            isDestructive = true,
            onConfirm = {
                pendingRestoreJson = null
                onImportJson(raw)
            },
            onDismiss = { pendingRestoreJson = null },
        )
    }

    if (confirmClearStep1) {
        ConfirmActionDialog(
            title = "Tüm Verileri Temizle",
            message = "Bütün işlemlerin, ihtiyaç ürünlerin ve birikim hedeflerin kalıcı olarak silinecek. Önce JSON yedeği alman önerilir.",
            confirmText = "Devam Et",
            isDestructive = true,
            onConfirm = {
                confirmClearStep1 = false
                confirmClearStep2 = true
            },
            onDismiss = { confirmClearStep1 = false },
        )
    }

    if (confirmClearStep2) {
        ConfirmActionDialog(
            title = "Son Onay",
            message = "Bu işlem geri alınamaz. Bütün veriler gerçekten silinsin mi?",
            confirmText = "Evet, Hepsini Sil",
            isDestructive = true,
            onConfirm = {
                confirmClearStep2 = false
                onClearAllData()
            },
            onDismiss = { confirmClearStep2 = false },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
        ) {
            item {
                Text("Ayarlar", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }

            // Appearance & Format
            item {
                SettingsSectionCard(title = "Görünüm ve Biçim", icon = Icons.Rounded.Palette) {
                    Text("Tema Seçimi", style = MaterialTheme.typography.labelLarge)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.labelTr) },
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Text("Para Birimi Gösterimi", style = MaterialTheme.typography.labelLarge)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        CurrencyDisplay.entries.forEach { disp ->
                            FilterChip(
                                selected = preferences.currencyDisplay == disp,
                                onClick = { onSetCurrencyDisplay(disp) },
                                label = { Text(disp.labelTr) },
                            )
                        }
                    }
                }
            }

            // Default Needs Sort
            item {
                SettingsSectionCard(title = "Varsayılan Ürün Sıralaması", icon = Icons.Rounded.Sort) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        NeedSortOption.entries.forEach { sort ->
                            FilterChip(
                                selected = preferences.defaultNeedSort == sort,
                                onClick = { onSetDefaultSort(sort) },
                                label = { Text(sort.labelTr) },
                            )
                        }
                    }
                }
            }

            // Balance info
            item {
                SettingsSectionCard(title = "Bakiye Bilgileri", icon = Icons.Rounded.AccountBalanceWallet) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Başlangıç Bakiyesi", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(MoneyFormatter.format(initialBalanceKurus, preferences.currencyDisplay), style = MaterialTheme.typography.labelLarge)
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Güncel Toplam Bakiye", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(MoneyFormatter.format(currentBalanceKurus, preferences.currencyDisplay), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    OutlinedButton(onClick = onAdjustBalance, modifier = Modifier.fillMaxWidth()) {
                        Text("Bakiyeyi Elle Güncelle (Düzeltme Kaydı Oluştur)")
                    }
                }
            }

            // Notifications & Reminders
            item {
                SettingsSectionCard(title = "Hatırlatıcılar ve Bildirimler", icon = Icons.Rounded.NotificationsActive) {
                    SettingSwitchRow(
                        title = "Günlük Hatırlatıcılar",
                        subtitle = "İsteğe bağlı olarak bütçe ve harcama hatırlatması gönderir",
                        checked = preferences.remindersEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    onSetRemindersEnabled(true)
                                } else {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                onSetRemindersEnabled(enable)
                            }
                        },
                    )
                    if (preferences.remindersEnabled) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute -> onSetReminderTime(hour, minute) },
                                        preferences.reminderHour,
                                        preferences.reminderMinute,
                                        true,
                                    ).show()
                                }
                                .padding(vertical = 6.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Hatırlatma Saati", style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(
                                text = DateUtils.formatTime(preferences.reminderHour, preferences.reminderMinute),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        SettingSwitchRow("Günlük para kontrolü", null, preferences.dailyControlReminder, onSetDailyControlReminder)
                        SettingSwitchRow("Günlük harcama kaydetme", null, preferences.expenseLogReminder, onSetExpenseLogReminder)
                        SettingSwitchRow("Acil ihtiyaç hatırlatması", null, preferences.urgentNeedReminder, onSetUrgentNeedReminder)
                        SettingSwitchRow("Birikim hedefi hatırlatması", null, preferences.savingsGoalReminder, onSetSavingsGoalReminder)
                    }
                }
            }

            // Backup & Restore
            item {
                SettingsSectionCard(title = "Veri Yedekleme ve Dışa Aktarma", icon = Icons.Rounded.Backup) {
                    Surface(
                        color = DengeTheme.colors.warningBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Önemli: Verilerin tamamen telefonunun yerel veri tabanında (Room) saklanır. Uygulama kaldırıldığında veriler silinebilir; düzenli olarak JSON yedeği alman önerilir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DengeTheme.colors.warning,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                    OutlinedButton(
                        onClick = { createJsonLauncher.launch("DENGE_Yedek_${DateUtils.todayKey()}.json") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_backup_json_button"),
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Verileri Yedekle (JSON)")
                    }
                    OutlinedButton(
                        onClick = { openJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_restore_json_button"),
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Yedekten Geri Yükle (JSON)")
                    }
                    OutlinedButton(
                        onClick = { createCsvLauncher.launch("DENGE_Islemler_${DateUtils.todayKey()}.csv") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_export_csv_button"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("İşlem Geçmişini Dışa Aktar (CSV)")
                    }
                    OutlinedButton(
                        onClick = { confirmClearStep1 = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = DengeTheme.colors.expense, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Verileri Temizle", color = DengeTheme.colors.expense)
                    }
                }
            }

            // App Info
            item {
                SettingsSectionCard(title = "Uygulama Bilgileri", icon = Icons.Rounded.Info) {
                    Text("DENGE – Akıllı Kişisel Bütçe Yönetimi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Sürüm: 1.0", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "Çevrimdışı öncelikli, reklamsız ve gizlilik odaklı yerel bütçe uygulaması. Tüm parasal hesaplamalar kuruş hassasiyetiyle yapılır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
