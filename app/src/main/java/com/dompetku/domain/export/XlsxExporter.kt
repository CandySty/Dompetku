package com.dompetku.domain.export

import com.dompetku.data.entity.TransactionType
import com.dompetku.domain.BudgetAlertLevel
import com.dompetku.domain.BudgetSummary
import com.dompetku.domain.Formatters
import com.dompetku.domain.TransactionDetail
import com.dompetku.domain.WalletWithBalance
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExcelReportData(
    val periodTitle: String,
    val totalIncome: Long,
    val totalExpense: Long,
    val totalBalance: Long,
    val wallets: List<WalletWithBalance>,
    val transactions: List<TransactionDetail>,
    val budgets: List<BudgetSummary>
)

/**
 * Lightweight, zero-dependency Microsoft Excel (.xlsx) OpenXML generator.
 * Produces valid OOXML workbooks compatible with Microsoft Excel and Google Sheets.
 */
object XlsxExporter {

    private sealed class CellValue {
        data class Text(val value: String, val styleId: Int = 0) : CellValue()
        data class Number(val value: Long, val styleId: Int = 3) : CellValue()
        data class Percent(val value: Int, val styleId: Int = 0) : CellValue()
    }

    private data class SheetSpec(
        val name: String,
        val colWidths: List<Int>,
        val rows: List<List<CellValue>>
    )

    fun writeXlsx(data: ExcelReportData, outputStream: OutputStream) {
        val sheets = buildSheets(data)
        ZipOutputStream(outputStream).use { zip ->
            writeEntry(zip, "[Content_Types].xml", contentTypesXml(sheets.size))
            writeEntry(zip, "_rels/.rels", rootRelsXml())
            writeEntry(zip, "xl/workbook.xml", workbookXml(sheets))
            writeEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml(sheets.size))
            writeEntry(zip, "xl/styles.xml", stylesXml())
            sheets.forEachIndexed { idx, sheet ->
                writeEntry(zip, "xl/worksheets/sheet${idx + 1}.xml", sheetXml(sheet))
            }
        }
    }

    private fun buildSheets(data: ExcelReportData): List<SheetSpec> {
        val net = data.totalIncome - data.totalExpense
        val summaryRows = mutableListOf<List<CellValue>>(
            listOf(CellValue.Text("DOMPETKU - RINGKASAN KEUANGAN", styleId = 1)),
            listOf(CellValue.Text("Periode: ${data.periodTitle}", styleId = 0)),
            emptyList(),
            listOf(CellValue.Text("Indikator", styleId = 2), CellValue.Text("Nilai", styleId = 2)),
            listOf(CellValue.Text("Total Pemasukan"), CellValue.Number(data.totalIncome, styleId = 3)),
            listOf(CellValue.Text("Total Pengeluaran"), CellValue.Number(data.totalExpense, styleId = 3)),
            listOf(CellValue.Text("Selisih (Pemasukan - Pengeluaran)", styleId = 4), CellValue.Number(net, styleId = 4)),
            listOf(CellValue.Text("Total Saldo Seluruh Dompet", styleId = 4), CellValue.Number(data.totalBalance, styleId = 4)),
            emptyList(),
            listOf(CellValue.Text("RINGKASAN DOMPET", styleId = 1)),
            listOf(
                CellValue.Text("Nama Dompet", styleId = 2),
                CellValue.Text("Saldo Awal", styleId = 2),
                CellValue.Text("Saldo Terkini", styleId = 2),
                CellValue.Text("Jumlah Transaksi", styleId = 2)
            )
        )
        data.wallets.forEach { w ->
            summaryRows.add(
                listOf(
                    CellValue.Text(w.wallet.name),
                    CellValue.Number(w.wallet.initialBalance, styleId = 3),
                    CellValue.Number(w.currentBalance, styleId = 3),
                    CellValue.Number(w.transactionCount.toLong(), styleId = 0)
                )
            )
        }

        val incomeTx = data.transactions.filter { it.transaction.type == TransactionType.INCOME }
        val expenseTx = data.transactions.filter { it.transaction.type == TransactionType.EXPENSE }
        val transferTx = data.transactions.filter { it.transaction.type == TransactionType.TRANSFER }

        fun txSheet(title: String, list: List<TransactionDetail>, includeTransferDest: Boolean = false): List<List<CellValue>> {
            val rows = mutableListOf<List<CellValue>>(
                listOf(CellValue.Text(title, styleId = 1)),
                listOf(CellValue.Text("Periode: ${data.periodTitle}")),
                emptyList(),
                listOf(
                    CellValue.Text("Tanggal", styleId = 2),
                    CellValue.Text("Nomor Transaksi", styleId = 2),
                    CellValue.Text("Jenis Transaksi", styleId = 2),
                    CellValue.Text("Kategori", styleId = 2),
                    CellValue.Text("Dompet", styleId = 2),
                    CellValue.Text("Keterangan", styleId = 2),
                    CellValue.Text("Nominal", styleId = 2)
                )
            )
            list.forEach { d ->
                val tx = d.transaction
                val typeLabel = when (tx.type) {
                    TransactionType.INCOME -> "Pemasukan"
                    TransactionType.EXPENSE -> "Pengeluaran"
                    TransactionType.TRANSFER -> "Transfer"
                }
                val walletLabel = if (includeTransferDest && tx.type == TransactionType.TRANSFER && d.destinationWalletName != null) {
                    "${d.walletName} -> ${d.destinationWalletName}"
                } else {
                    d.walletName
                }
                val catLabel = if (tx.type == TransactionType.TRANSFER) "Transfer Antar-Dompet" else d.categoryName
                rows.add(
                    listOf(
                        CellValue.Text(Formatters.formatDate(tx.transactionDate)),
                        CellValue.Text(tx.id.take(8).uppercase()),
                        CellValue.Text(typeLabel),
                        CellValue.Text(catLabel),
                        CellValue.Text(walletLabel),
                        CellValue.Text(tx.description.ifBlank { "-" }),
                        CellValue.Number(tx.amount, styleId = 3)
                    )
                )
            }
            return rows
        }

        val budgetRows = mutableListOf<List<CellValue>>(
            listOf(CellValue.Text("ANGGARAN KEUANGAN", styleId = 1)),
            listOf(CellValue.Text("Periode: ${data.periodTitle}")),
            emptyList(),
            listOf(
                CellValue.Text("Kategori", styleId = 2),
                CellValue.Text("Periode", styleId = 2),
                CellValue.Text("Batas Anggaran", styleId = 2),
                CellValue.Text("Terpakai", styleId = 2),
                CellValue.Text("Sisa", styleId = 2),
                CellValue.Text("Persentase", styleId = 2),
                CellValue.Text("Status", styleId = 2)
            )
        )
        data.budgets.forEach { b ->
            val statusLabel = when (b.alertLevel) {
                BudgetAlertLevel.NORMAL -> "Aman"
                BudgetAlertLevel.WARNING -> "Mendekati Batas"
                BudgetAlertLevel.REACHED -> "Mencapai Batas"
                BudgetAlertLevel.EXCEEDED -> "Melebihi Batas"
            }
            budgetRows.add(
                listOf(
                    CellValue.Text(b.category?.name ?: "Kategori"),
                    CellValue.Text(Formatters.formatMonthYear(b.budget.month, b.budget.year)),
                    CellValue.Number(b.budget.amount, styleId = 3),
                    CellValue.Number(b.spent, styleId = 3),
                    CellValue.Number(b.remaining, styleId = 3),
                    CellValue.Text("${b.percentage}%"),
                    CellValue.Text(statusLabel)
                )
            )
        }

        return listOf(
            SheetSpec("Ringkasan Keuangan", listOf(34, 24, 24, 18), summaryRows),
            SheetSpec("Pemasukan", listOf(16, 18, 16, 18, 22, 30, 20), txSheet("LAPORAN PEMASUKAN", incomeTx)),
            SheetSpec("Pengeluaran", listOf(16, 18, 16, 18, 22, 30, 20), txSheet("LAPORAN PENGELUARAN", expenseTx)),
            SheetSpec("Transfer", listOf(16, 18, 16, 22, 28, 30, 20), txSheet("LAPORAN TRANSFER", transferTx, includeTransferDest = true)),
            SheetSpec("Detail Transaksi", listOf(16, 18, 16, 20, 26, 32, 20), txSheet("DETAIL SELURUH TRANSAKSI", data.transactions, includeTransferDest = true)),
            SheetSpec("Anggaran", listOf(20, 18, 20, 20, 20, 14, 18), budgetRows)
        )
    }

    private fun writeEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun contentTypesXml(sheetCount: Int): String {
        val overrides = (1..sheetCount).joinToString("\n") { i ->
            """  <Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
$overrides
</Types>"""
    }

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml(sheets: List<SheetSpec>): String {
        val sheetTags = sheets.mapIndexed { idx, s ->
            """    <sheet name="${escapeXml(s.name)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>"""
        }.joinToString("\n")
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
$sheetTags
  </sheets>
</workbook>"""
    }

    private fun workbookRelsXml(sheetCount: Int): String {
        val sheetRels = (1..sheetCount).joinToString("\n") { i ->
            """  <Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
$sheetRels
  <Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
    }

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="1">
    <numFmt numFmtId="164" formatCode="&quot;Rp&quot;#,##0"/>
  </numFmts>
  <fonts count="4">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="14"/><color rgb="FF4F46E5"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF4F46E5"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFD1D5DB"/></left>
      <right style="thin"><color rgb="FFD1D5DB"/></right>
      <top style="thin"><color rgb="FFD1D5DB"/></top>
      <bottom style="thin"><color rgb="FFD1D5DB"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="5">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
    <xf numFmtId="0" fontId="2" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
    <xf numFmtId="164" fontId="3" fillId="0" borderId="0" xfId="0" applyFont="1" applyNumberFormat="1"/>
  </cellXfs>
</styleSheet>"""

    private fun sheetXml(sheet: SheetSpec): String {
        val colsXml = if (sheet.colWidths.isNotEmpty()) {
            val cols = sheet.colWidths.mapIndexed { idx, w ->
                """    <col min="${idx + 1}" max="${idx + 1}" width="$w" customWidth="1"/>"""
            }.joinToString("\n")
            "  <cols>\n$cols\n  </cols>\n"
        } else ""

        val rowsXml = sheet.rows.mapIndexed { rowIdx, cells ->
            val rNum = rowIdx + 1
            if (cells.isEmpty()) {
                """    <row r="$rNum"/>"""
            } else {
                val cellsXml = cells.mapIndexed { colIdx, cell ->
                    val ref = "${colLetter(colIdx)}$rNum"
                    when (cell) {
                        is CellValue.Text -> """      <c r="$ref" s="${cell.styleId}" t="inlineStr"><is><t>${escapeXml(cell.value)}</t></is></c>"""
                        is CellValue.Number -> """      <c r="$ref" s="${cell.styleId}" t="n"><v>${cell.value}</v></c>"""
                        is CellValue.Percent -> """      <c r="$ref" s="${cell.styleId}" t="n"><v>${cell.value}</v></c>"""
                    }
                }.joinToString("\n")
                """    <row r="$rNum">
$cellsXml
    </row>"""
            }
        }.joinToString("\n")

        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
$colsXml  <sheetData>
$rowsXml
  </sheetData>
</worksheet>"""
    }

    private fun colLetter(index: Int): String {
        var idx = index
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.append(('A' + (idx % 26)))
            idx = (idx / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> {
                    if (ch.code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }
}
