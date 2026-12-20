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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.NeedItemEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.model.CurrencyDisplay
import com.example.data.model.NeedSortOption
import com.example.data.model.NeedStatus
import com.example.data.model.PriorityLevel
import com.example.domain.BudgetCalculator
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DengeEmptyState
import com.example.ui.components.PriorityBadge
import com.example.ui.components.categoryIcon
import com.example.ui.components.priorityBgColor
import com.example.ui.components.priorityColor
import com.example.ui.theme.DengeTheme
import com.example.util.DateUtils
import com.example.util.MoneyFormatter

@Composable
fun NeedsScreen(
    needItems: List<NeedItemEntity>,
    savingsGoals: List<SavingsGoalEntity>,
    selectedTab: Int,
    defaultSort: NeedSortOption,
    currencyDisplay: CurrencyDisplay,
    onSelectTab: (Int) -> Unit,
    onAddNeed: (PriorityLevel) -> Unit,
    onEditNeed: (NeedItemEntity) -> Unit,
    onChangePriority: (Long, PriorityLevel) -> Unit,
    onUpdateSavings: (NeedItemEntity) -> Unit,
    onPurchaseClick: (NeedItemEntity) -> Unit,
    onToggleDefer: (Long, Boolean) -> Unit,
    onDeleteNeed: (NeedItemEntity) -> Unit,
    onAddGoal: () -> Unit,
    onEditGoal: (SavingsGoalEntity) -> Unit,
    onAdjustGoal: (SavingsGoalEntity) -> Unit,
    onToggleGoalCompleted: (Long, Boolean) -> Unit,
    onDeleteGoal: (SavingsGoalEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var sortOption by remember(defaultSort) { mutableStateOf(defaultSort) }
    var compactListView by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<NeedItemEntity?>(null) }
    var goalToDelete by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    val isGoalsTab = selectedTab == 5

    itemToDelete?.let { item ->
        ConfirmActionDialog(
            title = "Ürünü Sil",
            message = "'${item.name}' ürününü ihtiyaç listenden silmek istediğine emin misin?",
            confirmText = "Sil",
            isDestructive = true,
            onConfirm = {
                itemToDelete = null
                onDeleteNeed(item)
            },
            onDismiss = { itemToDelete = null },
        )
    }

    goalToDelete?.let { goal ->
        ConfirmActionDialog(
            title = "Hedefi Sil",
            message = "'${goal.name}' birikim hedefini silmek istediğine emin misin?",
            confirmText = "Sil",
            isDestructive = true,
            onConfirm = {
                goalToDelete = null
                onDeleteGoal(goal)
            },
            onDismiss = { goalToDelete = null },
        )
    }

    val filteredNeeds = remember(needItems, selectedTab, searchQuery, sortOption) {
        val base = when (selectedTab) {
            1 -> needItems.filter { it.status == NeedStatus.ACTIVE && it.priority == PriorityLevel.URGENT }
            2 -> needItems.filter { it.status == NeedStatus.ACTIVE && it.priority == PriorityLevel.IMPORTANT }
            3 -> needItems.filter { it.status == NeedStatus.ACTIVE && it.priority == PriorityLevel.DEFERRABLE }
            4 -> needItems.filter { it.status == NeedStatus.DEFERRED }
            else -> needItems.filter { it.status == NeedStatus.ACTIVE }
        }
        val searched = if (searchQuery.isBlank()) base else {
            val q = searchQuery.trim().lowercase()
            base.filter {
                it.name.lowercase().contains(q) ||
                    it.category.lowercase().contains(q) ||
                    it.description.lowercase().contains(q)
            }
        }
        when (sortOption) {
            NeedSortOption.PRIORITY -> searched.sortedWith(compareBy({ it.priority.levelNumber }, { it.sortOrder }, { -it.createdAtMillis }))
            NeedSortOption.NEWEST -> searched.sortedByDescending { it.createdAtMillis }
            NeedSortOption.TARGET_DATE -> searched.sortedWith(compareBy({ it.targetDateKey ?: "9999-12-31" }, { it.priority.levelNumber }))
            NeedSortOption.PRICE_ASC -> searched.sortedBy { it.estimatedPriceKurus }
            NeedSortOption.PRICE_DESC -> searched.sortedByDescending { it.estimatedPriceKurus }
        }
    }

    val tabSummaryTotal = remember(filteredNeeds) { filteredNeeds.sumOf { it.estimatedPriceKurus } }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
        ) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Column {
                    Text(
                        text = if (isGoalsTab) "Birikim Hedefleri" else "İhtiyaçlarım",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isGoalsTab) {
                            "${savingsGoals.size} hedef kayıtlı"
                        } else {
                            "${filteredNeeds.size} ürün · ${MoneyFormatter.format(tabSummaryTotal, currencyDisplay)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!isGoalsTab) {
                    IconButton(onClick = { compactListView = !compactListView }) {
                        Icon(
                            imageVector = if (compactListView) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                            contentDescription = "Görünümü değiştir",
                        )
                    }
                }
            }

            // Segmented filter chips
            val tabs = listOf(
                0 to "Tümü",
                1 to "Acil",
                2 to "Önemli",
                3 to "Bekleyebilir",
                4 to "Ertelenen",
                5 to "Hedefler",
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                tabs.forEach { (idx, label) ->
                    val chipColor = when (idx) {
                        1 -> DengeTheme.colors.urgent
                        2 -> DengeTheme.colors.important
                        3 -> DengeTheme.colors.deferrable
                        5 -> DengeTheme.colors.income
                        else -> MaterialTheme.colorScheme.primary
                    }
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { onSelectTab(idx) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = chipColor.copy(alpha = 0.14f),
                            selectedLabelColor = chipColor,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (!isGoalsTab) {
                // Search & Sort row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Ürün veya kategori ara...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle", modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    var sortMenuOpen by remember { mutableStateOf(false) }
                    Box {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.clickable { sortMenuOpen = true },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            ) {
                                Icon(Icons.Rounded.SwapVert, contentDescription = "Sırala", modifier = Modifier.size(18.dp))
                            }
                        }
                        DropdownMenu(
                            expanded = sortMenuOpen,
                            onDismissRequest = { sortMenuOpen = false },
                        ) {
                            NeedSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.labelTr,
                                            fontWeight = if (sortOption == option) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    onClick = {
                                        sortOption = option
                                        sortMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (filteredNeeds.isEmpty()) {
                    DengeEmptyState(
                        icon = Icons.Rounded.ShoppingCart,
                        title = "Bu listede ürün yok",
                        subtitle = "Almak istediğin ürünleri önem sırasına göre ekleyerek bütçe kontrolünü başlat.",
                        actionLabel = "Yeni Ürün Ekle",
                        onAction = {
                            val defaultPrio = when (selectedTab) {
                                2 -> PriorityLevel.IMPORTANT
                                3 -> PriorityLevel.DEFERRABLE
                                else -> PriorityLevel.URGENT
                            }
                            onAddNeed(defaultPrio)
                        },
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filteredNeeds, key = { it.id }) { item ->
                            NeedItemCard(
                                item = item,
                                compact = compactListView,
                                currencyDisplay = currencyDisplay,
                                onEdit = { onEditNeed(item) },
                                onChangePriority = { newPrio -> onChangePriority(item.id, newPrio) },
                                onUpdateSavings = { onUpdateSavings(item) },
                                onPurchase = { onPurchaseClick(item) },
                                onToggleDefer = { onToggleDefer(item.id, item.status != NeedStatus.DEFERRED) },
                                onDelete = { itemToDelete = item },
                            )
                        }
                    }
                }
            } else {
                // Savings Goals Tab
                val filteredGoals = remember(savingsGoals, searchQuery) {
                    if (searchQuery.isBlank()) savingsGoals
                    else savingsGoals.filter { it.name.contains(searchQuery, ignoreCase = true) }
                }
                if (filteredGoals.isEmpty()) {
                    DengeEmptyState(
                        icon = Icons.Rounded.Savings,
                        title = "Henüz birikim hedefin yok",
                        subtitle = "Yeni telefon, tatil veya acil durum fonu gibi hedefler oluşturarak tasarrufunu takip et.",
                        actionLabel = "Hedef Oluştur",
                        onAction = onAddGoal,
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filteredGoals, key = { it.id }) { goal ->
                            SavingsGoalCard(
                                goal = goal,
                                currencyDisplay = currencyDisplay,
                                onAdjust = { onAdjustGoal(goal) },
                                onEdit = { onEditGoal(goal) },
                                onToggleCompleted = { onToggleGoalCompleted(goal.id, !goal.isCompleted) },
                                onDelete = { goalToDelete = goal },
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                if (isGoalsTab) {
                    onAddGoal()
                } else {
                    val defaultPrio = when (selectedTab) {
                        2 -> PriorityLevel.IMPORTANT
                        3 -> PriorityLevel.DEFERRABLE
                        else -> PriorityLevel.URGENT
                    }
                    onAddNeed(defaultPrio)
                }
            },
            containerColor = DengeTheme.colors.heroStart,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag(if (isGoalsTab) "add_goal_fab" else "add_need_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = if (isGoalsTab) "Yeni hedef ekle" else "Yeni ürün ekle")
        }
    }
}

@Composable
private fun NeedItemCard(
    item: NeedItemEntity,
    compact: Boolean,
    currencyDisplay: CurrencyDisplay,
    onEdit: () -> Unit,
    onChangePriority: (PriorityLevel) -> Unit,
    onUpdateSavings: () -> Unit,
    onPurchase: () -> Unit,
    onToggleDefer: () -> Unit,
    onDelete: () -> Unit,
) {
    val pct = BudgetCalculator.calculateNeedProgressPercent(item)
    val remaining = (item.estimatedPriceKurus - item.allocatedSavingsKurus).coerceAtLeast(0L)
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.imageUri != null) {
                    AsyncImage(
                        model = item.imageUri,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (compact) 44.dp else 54.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(if (compact) 44.dp else 54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(priorityBgColor(item.priority)),
                    ) {
                        Icon(
                            imageVector = categoryIcon(item.category),
                            contentDescription = item.category,
                            tint = priorityColor(item.priority),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PriorityBadge(priority = item.priority, compact = true)
                        Text(
                            text = item.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = MoneyFormatter.format(item.estimatedPriceKurus, currencyDisplay),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (item.targetDateKey != null) {
                        Text(
                            text = DateUtils.formatDateShort(item.targetDateKey),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Ürün menüsü")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Düzenle") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = { menuExpanded = false; onEdit() },
                        )
                        PriorityLevel.entries.filter { it != item.priority }.forEach { level ->
                            DropdownMenuItem(
                                text = { Text("Seviyeyi '${level.shortTitleTr}' yap") },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(priorityColor(level)),
                                    )
                                },
                                onClick = { menuExpanded = false; onChangePriority(level) },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(if (item.status == NeedStatus.DEFERRED) "Aktif Listeye Al" else "Ertele") },
                            leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = { menuExpanded = false; onToggleDefer() },
                        )
                        DropdownMenuItem(
                            text = { Text("Sil", color = DengeTheme.colors.expense) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = DengeTheme.colors.expense, modifier = Modifier.size(18.dp)) },
                            onClick = { menuExpanded = false; onDelete() },
                        )
                    }
                }
            }

            if (!compact) {
                if (item.description.isNotBlank()) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Savings progress bar for item
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Birikim: ${MoneyFormatter.format(item.allocatedSavingsKurus, currencyDisplay)} (%$pct)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Kalan: ${MoneyFormatter.format(remaining, currencyDisplay)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = priorityColor(item.priority),
                        )
                    }
                    LinearProgressIndicator(
                        progress = { pct / 100f },
                        color = priorityColor(item.priority),
                        trackColor = priorityBgColor(item.priority),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp)),
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = onUpdateSavings,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Savings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Birikim")
                    }
                    Button(
                        onClick = onPurchase,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DengeTheme.colors.heroStart,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("need_buy_button_${item.id}"),
                    ) {
                        Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Satın Al")
                    }
                }
            }
        }
    }
}

@Composable
private fun SavingsGoalCard(
    goal: SavingsGoalEntity,
    currencyDisplay: CurrencyDisplay,
    onAdjust: () -> Unit,
    onEdit: () -> Unit,
    onToggleCompleted: () -> Unit,
    onDelete: () -> Unit,
) {
    val pct = BudgetCalculator.calculateGoalProgressPercent(goal)
    val remaining = (goal.targetAmountKurus - goal.savedAmountKurus).coerceAtLeast(0L)
    var menuOpen by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAdjust),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (goal.isCompleted) DengeTheme.colors.incomeBg else DengeTheme.colors.infoBg),
                ) {
                    Icon(
                        imageVector = if (goal.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.Savings,
                        contentDescription = null,
                        tint = if (goal.isCompleted) DengeTheme.colors.income else DengeTheme.colors.info,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(goal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (goal.isCompleted) {
                            "Tamamlandı"
                        } else {
                            goal.targetDateKey?.let { "Hedef tarih: ${DateUtils.formatDateLong(it)}" } ?: "Aktif hedef"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (goal.isCompleted) DengeTheme.colors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "%$pct",
                    style = MaterialTheme.typography.titleMedium,
                    color = DengeTheme.colors.income,
                    fontWeight = FontWeight.Bold,
                )
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Hedef menüsü")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text("Düzenle") }, onClick = { menuOpen = false; onEdit() })
                        DropdownMenuItem(
                            text = { Text(if (goal.isCompleted) "Aktifleştir" else "Tamamlandı İşaretle") },
                            onClick = { menuOpen = false; onToggleCompleted() },
                        )
                        DropdownMenuItem(
                            text = { Text("Sil", color = DengeTheme.colors.expense) },
                            onClick = { menuOpen = false; onDelete() },
                        )
                    }
                }
            }
            LinearProgressIndicator(
                progress = { pct / 100f },
                color = DengeTheme.colors.income,
                trackColor = DengeTheme.colors.incomeBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(99.dp)),
            )
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Biriken: ${MoneyFormatter.format(goal.savedAmountKurus, currencyDisplay)}",
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = "Kalan: ${MoneyFormatter.format(remaining, currencyDisplay)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onAdjust,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Birikim Ekle / Geçmişi Gör")
            }
        }
    }
}
