package com.example.data.backup

import com.example.data.local.NeedItemEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.SavingsHistoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.NeedStatus
import com.example.data.model.PriorityLevel
import com.example.data.model.TransactionType
import com.example.domain.BudgetCalculator
import com.example.util.MoneyFormatter
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val transactions: List<TransactionEntity>,
    val needItems: List<NeedItemEntity>,
    val savingsGoals: List<SavingsGoalEntity>,
    val savingsHistory: List<SavingsHistoryEntity>,
)

object BackupManager {
    private const val SCHEMA_VERSION = 1

    fun serializeToJson(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("app", "DENGE")
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val txArr = JSONArray()
        for (tx in payload.transactions) {
            txArr.put(
                JSONObject().apply {
                    put("id", tx.id)
                    put("type", tx.type.name)
                    put("amountKurus", tx.amountKurus)
                    put("category", tx.category)
                    put("title", tx.title)
                    put("note", tx.note)
                    put("timestampMillis", tx.timestampMillis)
                    put("dateKey", tx.dateKey)
                    if (tx.linkedNeedItemId != null) put("linkedNeedItemId", tx.linkedNeedItemId)
                    put("createdAtMillis", tx.createdAtMillis)
                },
            )
        }
        root.put("transactions", txArr)

        val needArr = JSONArray()
        for (item in payload.needItems) {
            needArr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("estimatedPriceKurus", item.estimatedPriceKurus)
                    put("priority", item.priority.name)
                    put("category", item.category)
                    put("allocatedSavingsKurus", item.allocatedSavingsKurus)
                    put("description", item.description)
                    if (item.targetDateKey != null) put("targetDateKey", item.targetDateKey)
                    if (item.imageUri != null) put("imageUri", item.imageUri)
                    put("note", item.note)
                    put("status", item.status.name)
                    put("sortOrder", item.sortOrder)
                    if (item.actualPaidKurus != null) put("actualPaidKurus", item.actualPaidKurus)
                    if (item.purchasedAtMillis != null) put("purchasedAtMillis", item.purchasedAtMillis)
                    if (item.purchasedDateKey != null) put("purchasedDateKey", item.purchasedDateKey)
                    if (item.purchasedTransactionId != null) put("purchasedTransactionId", item.purchasedTransactionId)
                    put("createdAtMillis", item.createdAtMillis)
                },
            )
        }
        root.put("needItems", needArr)

        val goalArr = JSONArray()
        for (goal in payload.savingsGoals) {
            goalArr.put(
                JSONObject().apply {
                    put("id", goal.id)
                    put("name", goal.name)
                    put("targetAmountKurus", goal.targetAmountKurus)
                    put("savedAmountKurus", goal.savedAmountKurus)
                    if (goal.targetDateKey != null) put("targetDateKey", goal.targetDateKey)
                    put("note", goal.note)
                    put("isCompleted", goal.isCompleted)
                    put("createdAtMillis", goal.createdAtMillis)
                },
            )
        }
        root.put("savingsGoals", goalArr)

        val histArr = JSONArray()
        for (h in payload.savingsHistory) {
            histArr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("goalId", h.goalId)
                    put("deltaKurus", h.deltaKurus)
                    put("note", h.note)
                    put("timestampMillis", h.timestampMillis)
                    put("dateKey", h.dateKey)
                },
            )
        }
        root.put("savingsHistory", histArr)

        return root.toString(2)
    }

    fun parseFromJson(rawJson: String): Result<BackupPayload> = runCatching {
        val root = JSONObject(rawJson)
        val appName = root.optString("app", "")
        require(appName == "DENGE") { "Geçersiz yedek dosyası: Bu dosya DENGE yedeği değil." }

        val transactions = mutableListOf<TransactionEntity>()
        val txArr = root.optJSONArray("transactions") ?: JSONArray()
        for (i in 0 until txArr.length()) {
            val o = txArr.getJSONObject(i)
            transactions.add(
                TransactionEntity(
                    id = o.getLong("id"),
                    type = TransactionType.valueOf(o.getString("type")),
                    amountKurus = o.getLong("amountKurus"),
                    category = o.optString("category", "Diğer"),
                    title = o.optString("title", ""),
                    note = o.optString("note", ""),
                    timestampMillis = o.getLong("timestampMillis"),
                    dateKey = o.getString("dateKey"),
                    linkedNeedItemId = if (o.has("linkedNeedItemId") && !o.isNull("linkedNeedItemId")) o.getLong("linkedNeedItemId") else null,
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                ),
            )
        }

        val needItems = mutableListOf<NeedItemEntity>()
        val needArr = root.optJSONArray("needItems") ?: JSONArray()
        for (i in 0 until needArr.length()) {
            val o = needArr.getJSONObject(i)
            needItems.add(
                NeedItemEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    estimatedPriceKurus = o.getLong("estimatedPriceKurus"),
                    priority = PriorityLevel.valueOf(o.getString("priority")),
                    category = o.optString("category", "Diğer"),
                    allocatedSavingsKurus = o.optLong("allocatedSavingsKurus", 0L),
                    description = o.optString("description", ""),
                    targetDateKey = if (o.has("targetDateKey") && !o.isNull("targetDateKey")) o.getString("targetDateKey") else null,
                    imageUri = if (o.has("imageUri") && !o.isNull("imageUri")) o.getString("imageUri") else null,
                    note = o.optString("note", ""),
                    status = NeedStatus.valueOf(o.optString("status", NeedStatus.ACTIVE.name)),
                    sortOrder = o.optInt("sortOrder", 0),
                    actualPaidKurus = if (o.has("actualPaidKurus") && !o.isNull("actualPaidKurus")) o.getLong("actualPaidKurus") else null,
                    purchasedAtMillis = if (o.has("purchasedAtMillis") && !o.isNull("purchasedAtMillis")) o.getLong("purchasedAtMillis") else null,
                    purchasedDateKey = if (o.has("purchasedDateKey") && !o.isNull("purchasedDateKey")) o.getString("purchasedDateKey") else null,
                    purchasedTransactionId = if (o.has("purchasedTransactionId") && !o.isNull("purchasedTransactionId")) o.getLong("purchasedTransactionId") else null,
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                ),
            )
        }

        val goals = mutableListOf<SavingsGoalEntity>()
        val goalArr = root.optJSONArray("savingsGoals") ?: JSONArray()
        for (i in 0 until goalArr.length()) {
            val o = goalArr.getJSONObject(i)
            goals.add(
                SavingsGoalEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    targetAmountKurus = o.getLong("targetAmountKurus"),
                    savedAmountKurus = o.optLong("savedAmountKurus", 0L),
                    targetDateKey = if (o.has("targetDateKey") && !o.isNull("targetDateKey")) o.getString("targetDateKey") else null,
                    note = o.optString("note", ""),
                    isCompleted = o.optBoolean("isCompleted", false),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                ),
            )
        }

        val history = mutableListOf<SavingsHistoryEntity>()
        val histArr = root.optJSONArray("savingsHistory") ?: JSONArray()
        for (i in 0 until histArr.length()) {
            val o = histArr.getJSONObject(i)
            history.add(
                SavingsHistoryEntity(
                    id = o.getLong("id"),
                    goalId = o.getLong("goalId"),
                    deltaKurus = o.getLong("deltaKurus"),
                    note = o.optString("note", ""),
                    timestampMillis = o.getLong("timestampMillis"),
                    dateKey = o.getString("dateKey"),
                ),
            )
        }

        BackupPayload(
            transactions = transactions,
            needItems = needItems,
            savingsGoals = goals,
            savingsHistory = history,
        )
    }

    /** Generates UTF-8 CSV with BOM so Microsoft Excel renders Turkish characters cleanly. */
    fun transactionsToCsv(transactions: List<TransactionEntity>): String {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM
        sb.appendLine("ID;Tarih;Tür;Kategori;Açıklama;Tutar (TL);Not")
        for (tx in transactions.sortedWith(compareBy({ it.dateKey }, { it.timestampMillis }, { it.id }))) {
            val signed = BudgetCalculator.signedDelta(tx)
            val amountStr = MoneyFormatter.formatNumberOnly(signed)
            sb.append(tx.id).append(';')
                .append(tx.dateKey).append(';')
                .append(escapeCsv(tx.type.labelTr)).append(';')
                .append(escapeCsv(tx.category)).append(';')
                .append(escapeCsv(tx.title)).append(';')
                .append(escapeCsv(amountStr)).append(';')
                .append(escapeCsv(tx.note))
                .appendLine()
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\r", " ").replace("\n", " ")
        return if (cleaned.contains(';') || cleaned.contains('"')) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }
}
