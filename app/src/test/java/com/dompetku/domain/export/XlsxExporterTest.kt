package com.dompetku.domain.export

import com.dompetku.data.entity.BudgetEntity
import com.dompetku.data.entity.CategoryEntity
import com.dompetku.data.entity.CategoryType
import com.dompetku.data.entity.TransactionEntity
import com.dompetku.data.entity.TransactionType
import com.dompetku.data.entity.WalletEntity
import com.dompetku.domain.BudgetAlertLevel
import com.dompetku.domain.BudgetSummary
import com.dompetku.domain.TransactionDetail
import com.dompetku.domain.WalletWithBalance
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class XlsxExporterTest {

    @Test
    fun `exported xlsx contains all 6 sheets and valid xml`() {
        val wallet = WalletEntity("w1", "Dompet Utama & Cash", 1_000_000L, 0L, 0L)
        val cat = CategoryEntity("c1", "Makanan", CategoryType.EXPENSE, "restaurant", 0xFFF59E0B)
        val tx = TransactionEntity(
            id = "tx-12345678",
            walletId = "w1",
            destinationWalletId = null,
            type = TransactionType.EXPENSE,
            categoryId = "c1",
            amount = 55_000L,
            description = "Bakso & Es Teh <Spesial>",
            transactionDate = 1_700_000_000_000L,
            createdAt = 1_700_000_000_000L,
            updatedAt = 1_700_000_000_000L
        )
        val detail = TransactionDetail(tx, wallet.name, null, cat.name, cat.icon, cat.color)
        val budget = BudgetSummary(
            budget = BudgetEntity("b1", "c1", 500_000L, 12, 2026, 0L),
            category = cat,
            spent = 55_000L,
            remaining = 445_000L,
            percentage = 11,
            alertLevel = BudgetAlertLevel.NORMAL
        )

        val reportData = ExcelReportData(
            periodTitle = "Desember 2026",
            totalIncome = 0L,
            totalExpense = 55_000L,
            totalBalance = 945_000L,
            wallets = listOf(WalletWithBalance(wallet, 945_000L, 1)),
            transactions = listOf(detail),
            budgets = listOf(budget)
        )

        val out = ByteArrayOutputStream()
        XlsxExporter.writeXlsx(reportData, out)
        val bytes = out.toByteArray()
        assertTrue(bytes.isNotEmpty())

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val expectedPaths = listOf(
            "[Content_Types].xml",
            "_rels/.rels",
            "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels",
            "xl/styles.xml",
            "xl/worksheets/sheet1.xml",
            "xl/worksheets/sheet2.xml",
            "xl/worksheets/sheet3.xml",
            "xl/worksheets/sheet4.xml",
            "xl/worksheets/sheet5.xml",
            "xl/worksheets/sheet6.xml"
        )
        expectedPaths.forEach { path ->
            assertTrue("Missing entry $path", entries.containsKey(path))
        }

        val workbookXml = entries.getValue("xl/workbook.xml")
        listOf(
            "Ringkasan Keuangan",
            "Pemasukan",
            "Pengeluaran",
            "Transfer",
            "Detail Transaksi",
            "Anggaran"
        ).forEach { sheetName ->
            assertTrue("Missing sheet $sheetName", workbookXml.contains(sheetName))
        }

        // Verify every XML file parses cleanly with standard DOM parser
        val dbf = DocumentBuilderFactory.newInstance()
        dbf.isNamespaceAware = true
        entries.values.forEach { xml ->
            val builder = dbf.newDocumentBuilder()
            builder.parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        }
    }
}
