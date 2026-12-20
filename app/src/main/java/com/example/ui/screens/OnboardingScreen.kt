package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CurrencyDisplay
import com.example.ui.theme.DengeTheme
import com.example.ui.theme.HeroEmerald
import com.example.ui.theme.HeroTextMuted
import com.example.util.MoneyFormatter

@Composable
fun OnboardingScreen(
    currencyDisplay: CurrencyDisplay,
    onSaveInitialBalance: (Long, String) -> Unit,
) {
    var balanceText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val parsed = remember(balanceText) { MoneyFormatter.parseToKurus(balanceText) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DengeTheme.colors.heroStart, DengeTheme.colors.heroEnd, MaterialTheme.colorScheme.background),
                    startY = 0f,
                    endY = 1200f,
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
        ) {
            Spacer(Modifier.height(16.dp))
            Image(
                painter = painterResource(id = R.drawable.ic_denge_logo_1797760747505),
                contentDescription = "DENGE Logosu",
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(24.dp)),
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "DENGE",
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Akıllı kişisel bütçe, para ve öncelikli ihtiyaç yönetimin",
                style = MaterialTheme.typography.bodyLarge,
                color = HeroTextMuted,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(28.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(22.dp),
                ) {
                    Text(
                        text = "Bugün toplam kaç TL paran var?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Cüzdanında ve hesaplarında bulunan başlangıç bakiyeni gir. Tüm gelir, gider ve alışverişlerin bu bakiye üzerinden takip edilecek.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = balanceText,
                        onValueChange = {
                            balanceText = it
                            errorText = null
                        },
                        label = { Text("Başlangıç Bakiyesi (TL)") },
                        placeholder = { Text("Örn: 15.000,00") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = errorText != null,
                        suffix = { Text(currencyDisplay.suffix, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_balance_input"),
                    )

                    if (parsed != null && parsed >= 0L) {
                        Surface(
                            color = DengeTheme.colors.incomeBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Kaydedilecek tutar: ${MoneyFormatter.format(parsed, currencyDisplay)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = DengeTheme.colors.income,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Not (isteğe bağlı)") },
                        placeholder = { Text("Örn: Nakit + banka toplamı") },
                        singleLine = true,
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

                    Button(
                        onClick = {
                            val amount = MoneyFormatter.parseToKurus(balanceText)
                            if (amount == null || amount < 0L) {
                                errorText = "Lütfen geçerli bir başlangıç bakiyesi gir (0 veya üzeri)."
                            } else {
                                onSaveInitialBalance(amount, noteText)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DengeTheme.colors.heroStart,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("onboarding_save_button"),
                    ) {
                        Text("Kaydet ve Başla", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FeatureHintRow(Icons.Rounded.Lock, "Tamamen çevrimdışı çalışır; verilerin sadece telefonunda saklanır.")
                FeatureHintRow(Icons.Rounded.VerifiedUser, "Satın almadan önce acil ihtiyaçlarını kontrol eden akıllı koruma.")
                FeatureHintRow(Icons.Rounded.Savings, "Çift sayım olmadan ürün bazlı ve genel birikim hedefi takibi.")
            }
        }
    }
}

@Composable
private fun FeatureHintRow(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = HeroEmerald,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
