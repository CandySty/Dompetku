package com.dompetku.domain.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.dompetku.data.entity.TransactionType
import com.dompetku.domain.CategoryExpenseSummary
import com.dompetku.domain.Formatters
import com.dompetku.domain.TransactionDetail
import java.io.ByteArrayOutputStream
import java.io.FileOutputStream
import java.io.OutputStream

data class PdfReportData(
    val periodTitle: String,
    val totalIncome: Long,
    val totalExpense: Long,
    val totalBalance: Long,
    val categoryBreakdown: List<CategoryExpenseSummary>,
    val transactions: List<TransactionDetail>
)

object PdfExporter {

    private const val PAGE_WIDTH = 595 // A4 width in points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in points
    private const val MARGIN = 40f

    fun writePdf(data: PdfReportData, outputStream: OutputStream) {
        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN + 10f

        val titlePaint = Paint().apply {
            color = Color.rgb(79, 70, 229)
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 11f
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(17, 24, 39)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(31, 41, 55)
            textSize = 10f
        }
        val linePaint = Paint().apply {
            color = Color.rgb(229, 231, 235)
            strokeWidth = 1f
        }

        fun nextPageIfNeeded(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - MARGIN) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN + 10f
            }
        }

        // Header
        canvas.drawText("Laporan Keuangan DompetKu", MARGIN, y, titlePaint)
        y += 18f
        canvas.drawText("Periode: ${data.periodTitle}", MARGIN, y, subtitlePaint)
        y += 12f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 22f

        // Summary
        canvas.drawText("Ringkasan Keuangan", MARGIN, y, sectionPaint)
        y += 18f
        canvas.drawText("Total Pemasukan : ${Formatters.formatRupiah(data.totalIncome)}", MARGIN, y, bodyPaint)
        y += 15f
        canvas.drawText("Total Pengeluaran : ${Formatters.formatRupiah(data.totalExpense)}", MARGIN, y, bodyPaint)
        y += 15f
        canvas.drawText("Selisih : ${Formatters.formatRupiah(data.totalIncome - data.totalExpense)}", MARGIN, y, bodyPaint)
        y += 15f
        canvas.drawText("Total Saldo Dompet : ${Formatters.formatRupiah(data.totalBalance)}", MARGIN, y, bodyPaint)
        y += 24f

        // Category breakdown
        if (data.categoryBreakdown.isNotEmpty()) {
            nextPageIfNeeded(40f)
            canvas.drawText("Pengeluaran per Kategori", MARGIN, y, sectionPaint)
            y += 18f
            for (cat in data.categoryBreakdown) {
                nextPageIfNeeded(18f)
                canvas.drawText(
                    "- ${cat.categoryName}: ${Formatters.formatRupiah(cat.totalAmount)} (${cat.percentage}%)",
                    MARGIN + 6f,
                    y,
                    bodyPaint
                )
                y += 14f
            }
            y += 14f
        }

        // Transaction details
        nextPageIfNeeded(40f)
        canvas.drawText("Detail Transaksi (${data.transactions.size})", MARGIN, y, sectionPaint)
        y += 18f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 14f

        for (item in data.transactions) {
            nextPageIfNeeded(24f)
            val tx = item.transaction
            val dateStr = Formatters.formatDate(tx.transactionDate)
            val typeStr = when (tx.type) {
                TransactionType.INCOME -> "+"
                TransactionType.EXPENSE -> "-"
                TransactionType.TRANSFER -> "<->"
            }
            val desc = item.descriptionOrCategory()
            val line = "$dateStr | ${item.walletName} | $desc"
            val clipped = if (line.length > 52) line.take(49) + "..." else line
            canvas.drawText(clipped, MARGIN, y, bodyPaint)

            val amountText = "$typeStr ${Formatters.formatRupiah(tx.amount)}"
            val amountWidth = bodyPaint.measureText(amountText)
            canvas.drawText(amountText, PAGE_WIDTH - MARGIN - amountWidth, y, bodyPaint)
            y += 16f
        }

        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    fun printPdf(context: Context, data: PdfReportData, jobName: String = "Laporan_DompetKu") {
        val bytes = ByteArrayOutputStream().use { out ->
            writePdf(data, out)
            out.toByteArray()
        }
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (destination == null) {
                    callback.onWriteFailed("Tujuan cetak tidak tersedia")
                    return
                }
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        out.write(bytes)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    private fun TransactionDetail.descriptionOrCategory(): String {
        val cat = if (transaction.type == TransactionType.TRANSFER) "Transfer" else categoryName
        return if (transaction.description.isNotBlank()) "$cat (${transaction.description})" else cat
    }
}
