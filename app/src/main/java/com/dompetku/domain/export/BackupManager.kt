package com.dompetku.domain.export

import com.dompetku.data.entity.BudgetEntity
import com.dompetku.data.entity.CategoryEntity
import com.dompetku.data.entity.CategoryType
import com.dompetku.data.entity.RecurringFrequency
import com.dompetku.data.entity.RecurringTransactionEntity
import com.dompetku.data.entity.SavingsGoalEntity
import com.dompetku.data.entity.TransactionEntity
import com.dompetku.data.entity.TransactionType
import com.dompetku.data.entity.WalletEntity
import com.dompetku.data.repository.DatabaseSnapshot
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {
    private const val BACKUP_VERSION = 1

    fun toJson(snapshot: DatabaseSnapshot): String {
        val root = JSONObject()
        root.put("version", BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("wallets", JSONArray().apply {
            snapshot.wallets.forEach { w ->
                put(JSONObject().apply {
                    put("id", w.id)
                    put("name", w.name)
                    put("initialBalance", w.initialBalance)
                    put("createdAt", w.createdAt)
                    put("updatedAt", w.updatedAt)
                })
            }
        })

        root.put("categories", JSONArray().apply {
            snapshot.categories.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("type", c.type.name)
                    put("icon", c.icon)
                    put("color", c.color)
                })
            }
        })

        root.put("transactions", JSONArray().apply {
            snapshot.transactions.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("walletId", t.walletId)
                    put("destinationWalletId", t.destinationWalletId ?: JSONObject.NULL)
                    put("type", t.type.name)
                    put("categoryId", t.categoryId ?: JSONObject.NULL)
                    put("amount", t.amount)
                    put("description", t.description)
                    put("transactionDate", t.transactionDate)
                    put("createdAt", t.createdAt)
                    put("updatedAt", t.updatedAt)
                })
            }
        })

        root.put("budgets", JSONArray().apply {
            snapshot.budgets.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("categoryId", b.categoryId)
                    put("amount", b.amount)
                    put("month", b.month)
                    put("year", b.year)
                    put("createdAt", b.createdAt)
                })
            }
        })

        root.put("savingsGoals", JSONArray().apply {
            snapshot.savingsGoals.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("targetAmount", g.targetAmount)
                    put("savedAmount", g.savedAmount)
                    put("targetDate", g.targetDate)
                    put("createdAt", g.createdAt)
                })
            }
        })

        root.put("recurringTransactions", JSONArray().apply {
            snapshot.recurringTransactions.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("walletId", r.walletId)
                    put("categoryId", r.categoryId)
                    put("type", r.type.name)
                    put("amount", r.amount)
                    put("description", r.description)
                    put("frequency", r.frequency.name)
                    put("nextExecutionDate", r.nextExecutionDate)
                    put("isActive", r.isActive)
                })
            }
        })

        return root.toString(2)
    }

    fun fromJson(jsonString: String): DatabaseSnapshot {
        val root = JSONObject(jsonString)
        val wallets = mutableListOf<WalletEntity>()
        val wArr = root.optJSONArray("wallets") ?: JSONArray()
        for (i in 0 until wArr.length()) {
            val o = wArr.getJSONObject(i)
            wallets.add(
                WalletEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    initialBalance = o.getLong("initialBalance"),
                    createdAt = o.getLong("createdAt"),
                    updatedAt = o.getLong("updatedAt")
                )
            )
        }

        val categories = mutableListOf<CategoryEntity>()
        val cArr = root.optJSONArray("categories") ?: JSONArray()
        for (i in 0 until cArr.length()) {
            val o = cArr.getJSONObject(i)
            categories.add(
                CategoryEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    type = CategoryType.valueOf(o.getString("type")),
                    icon = o.getString("icon"),
                    color = o.getLong("color")
                )
            )
        }

        val transactions = mutableListOf<TransactionEntity>()
        val tArr = root.optJSONArray("transactions") ?: JSONArray()
        for (i in 0 until tArr.length()) {
            val o = tArr.getJSONObject(i)
            transactions.add(
                TransactionEntity(
                    id = o.getString("id"),
                    walletId = o.getString("walletId"),
                    destinationWalletId = if (o.isNull("destinationWalletId")) null else o.getString("destinationWalletId"),
                    type = TransactionType.valueOf(o.getString("type")),
                    categoryId = if (o.isNull("categoryId")) null else o.getString("categoryId"),
                    amount = o.getLong("amount"),
                    description = o.optString("description", ""),
                    transactionDate = o.getLong("transactionDate"),
                    createdAt = o.getLong("createdAt"),
                    updatedAt = o.getLong("updatedAt")
                )
            )
        }

        val budgets = mutableListOf<BudgetEntity>()
        val bArr = root.optJSONArray("budgets") ?: JSONArray()
        for (i in 0 until bArr.length()) {
            val o = bArr.getJSONObject(i)
            budgets.add(
                BudgetEntity(
                    id = o.getString("id"),
                    categoryId = o.getString("categoryId"),
                    amount = o.getLong("amount"),
                    month = o.getInt("month"),
                    year = o.getInt("year"),
                    createdAt = o.getLong("createdAt")
                )
            )
        }

        val goals = mutableListOf<SavingsGoalEntity>()
        val gArr = root.optJSONArray("savingsGoals") ?: JSONArray()
        for (i in 0 until gArr.length()) {
            val o = gArr.getJSONObject(i)
            goals.add(
                SavingsGoalEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    targetAmount = o.getLong("targetAmount"),
                    savedAmount = o.getLong("savedAmount"),
                    targetDate = o.getLong("targetDate"),
                    createdAt = o.getLong("createdAt")
                )
            )
        }

        val recurring = mutableListOf<RecurringTransactionEntity>()
        val rArr = root.optJSONArray("recurringTransactions") ?: JSONArray()
        for (i in 0 until rArr.length()) {
            val o = rArr.getJSONObject(i)
            recurring.add(
                RecurringTransactionEntity(
                    id = o.getString("id"),
                    walletId = o.getString("walletId"),
                    categoryId = o.getString("categoryId"),
                    type = TransactionType.valueOf(o.getString("type")),
                    amount = o.getLong("amount"),
                    description = o.optString("description", ""),
                    frequency = RecurringFrequency.valueOf(o.getString("frequency")),
                    nextExecutionDate = o.getLong("nextExecutionDate"),
                    isActive = o.getBoolean("isActive")
                )
            )
        }

        require(wallets.isNotEmpty()) { "File backup tidak memiliki data dompet yang valid." }

        return DatabaseSnapshot(
            wallets = wallets,
            categories = categories,
            transactions = transactions,
            budgets = budgets,
            savingsGoals = goals,
            recurringTransactions = recurring
        )
    }
}
