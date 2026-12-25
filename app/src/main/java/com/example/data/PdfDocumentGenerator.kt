package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object PdfDocumentGenerator {
    private const val PAGE_WIDTH = 595 // A4 width in PostScript points
    private const val PAGE_HEIGHT = 842 // A4 height in PostScript points
    private const val MARGIN = 44f

    suspend fun generateCoursePdf(
        context: Context,
        course: Course,
        orderNumber: String,
        recipientEmail: String,
        secureToken: String,
        fileName: String,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val sanitized = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").let {
            if (it.endsWith(".pdf", ignoreCase = true)) it else "$it.pdf"
        }
        val outputFile = File(dir, sanitized)

        val document = PdfDocument()
        try {
            // Page 1: Editorial Cover Page
            val coverInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val coverPage = document.startPage(coverInfo)
            val c = coverPage.canvas

            val bgPaint = Paint().apply { color = Color.parseColor("#FBF9F5") }
            c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

            val emeraldBand = Paint().apply { color = Color.parseColor("#0B4F3A") }
            c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 320f, emeraldBand)

            val goldRule = Paint().apply { color = Color.parseColor("#C88A2E") }
            c.drawRect(0f, 320f, PAGE_WIDTH.toFloat(), 326f, goldRule)

            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E8B45E")
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.14f
            }
            c.drawText("JITU DIGITAL  •  ${course.edition.uppercase()}", MARGIN, 78f, brandPaint)

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 32f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            drawWrappedText(c, course.title, titlePaint, MARGIN, 126f, (PAGE_WIDTH - MARGIN * 2).toInt())

            val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D6EDE3")
                textSize = 15f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            drawWrappedText(c, course.subtitle, subtitlePaint, MARGIN, 232f, (PAGE_WIDTH - MARGIN * 2).toInt())

            // Metadata Card on Cover
            val metaBg = Paint().apply { color = Color.WHITE }
            val metaBorder = Paint().apply {
                color = Color.parseColor("#DBD4C7")
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            c.drawRoundRect(MARGIN, 372f, PAGE_WIDTH - MARGIN, 520f, 12f, 12f, metaBg)
            c.drawRoundRect(MARGIN, 372f, PAGE_WIDTH - MARGIN, 520f, 12f, 12f, metaBorder)

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#5D6560")
                textSize = 10f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#141A17")
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0B4F3A")
                textSize = 11f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }

            c.drawText("LICENSED TO", MARGIN + 24f, 408f, labelPaint)
            c.drawText(recipientEmail, MARGIN + 24f, 428f, valuePaint)
            c.drawText("ORDER NUMBER", MARGIN + 290f, 408f, labelPaint)
            c.drawText(orderNumber, MARGIN + 290f, 428f, monoPaint)

            c.drawText("FORMAT & SPECS", MARGIN + 24f, 468f, labelPaint)
            c.drawText("${course.pageCount} pp • ${course.categoryEnum.label}", MARGIN + 24f, 488f, valuePaint)
            c.drawText("SECURE TOKEN", MARGIN + 290f, 468f, labelPaint)
            c.drawText(secureToken.take(18), MARGIN + 290f, 488f, monoPaint)

            val descPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2B332F")
                textSize = 12.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            c.drawText("EXECUTIVE OVERVIEW", MARGIN, 578f, labelPaint)
            drawWrappedText(c, course.description, descPaint, MARGIN, 600f, (PAGE_WIDTH - MARGIN * 2).toInt())

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#7A827D")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            c.drawText("© Jitu Digital Marketing  •  Personal Licensed PDF Copy  •  Do Not Redistribute", MARGIN, PAGE_HEIGHT - 36f, footerPaint)
            document.finishPage(coverPage)

            // Page 2: Curriculum & Core Playbook Notes
            val bodyInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create()
            val bodyPage = document.startPage(bodyInfo)
            val b = bodyPage.canvas
            b.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

            b.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 6f, emeraldBand)
            val h2Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0B4F3A")
                textSize = 20f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            b.drawText("Playbook Modules & Field Notes", MARGIN, 66f, h2Paint)
            b.drawLine(MARGIN, 82f, PAGE_WIDTH - MARGIN, 82f, goldRule)

            var y = 112f
            val highlights = CatalogSeedData.chapterHighlightsFor(course)
            val modTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#141A17")
                textSize = 13.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val modBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#474F4A")
                textSize = 11.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }

            highlights.forEach { (title, summary) ->
                if (y > PAGE_HEIGHT - 120f) return@forEach
                b.drawText(title, MARGIN, y, modTitlePaint)
                y += 18f
                val usedHeight = drawWrappedText(b, summary, modBodyPaint, MARGIN + 10f, y, (PAGE_WIDTH - MARGIN * 2 - 10f).toInt())
                y += usedHeight + 22f
            }

            b.drawText("Licensed to $recipientEmail  •  Ref $orderNumber  •  Page 2 of 3", MARGIN, PAGE_HEIGHT - 36f, footerPaint)
            document.finishPage(bodyPage)

            // Page 3: 30-Day Execution Checklist
            val checkInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 3).create()
            val checkPage = document.startPage(checkInfo)
            val k = checkPage.canvas
            k.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)
            k.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 6f, emeraldBand)

            k.drawText("30-Day Launch & Execution Checklist", MARGIN, 66f, h2Paint)
            k.drawLine(MARGIN, 82f, PAGE_WIDTH - MARGIN, 82f, goldRule)

            val steps = listOf(
                "Week 1 — Audit baselines, UTM tracking, and conversion event accuracy.",
                "Week 1 — Define one core North Star metric and target payback window.",
                "Week 2 — Launch structured creative or keyword cluster test sprints.",
                "Week 2 — Verify landing page message-match and mobile speed scores.",
                "Week 3 — Activate automated welcome and abandoned-checkout email flows.",
                "Week 3 — Pause bottom-quartile spend and double down on winning angles.",
                "Week 4 — Review cohort conversion, retention, and revenue attribution.",
                "Week 4 — Archive winning SOPs inside your team's operating manual.",
            )
            var cy = 126f
            val boxPaint = Paint().apply {
                color = Color.parseColor("#0B4F3A")
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            }
            steps.forEach { step ->
                k.drawRoundRect(MARGIN, cy - 12f, MARGIN + 14f, cy + 2f, 3f, 3f, boxPaint)
                val h = drawWrappedText(k, step, descPaint, MARGIN + 28f, cy - 13f, (PAGE_WIDTH - MARGIN * 2 - 28f).toInt())
                cy += maxOf(h + 26f, 44f)
            }

            k.drawRoundRect(MARGIN, 560f, PAGE_WIDTH - MARGIN, 670f, 12f, 12f, metaBg)
            k.drawRoundRect(MARGIN, 560f, PAGE_WIDTH - MARGIN, 670f, 12f, 12f, metaBorder)
            k.drawText("AUTOMATED DELIVERY & SUPPORT", MARGIN + 22f, 594f, labelPaint)
            k.drawText("Sent by delivery@jitudigital.com", MARGIN + 22f, 616f, valuePaint)
            k.drawText("Need a refreshed download link? Open Dashboard → Secure Links in Jitu Digital.", MARGIN + 22f, 642f, modBodyPaint)

            k.drawText("Licensed to $recipientEmail  •  Ref $orderNumber  •  Page 3 of 3", MARGIN, PAGE_HEIGHT - 36f, footerPaint)
            document.finishPage(checkPage)

            FileOutputStream(outputFile).use { stream ->
                document.writeTo(stream)
            }
        } finally {
            document.close()
        }
        outputFile
    }

    suspend fun copyFileToUri(context: Context, source: File, destination: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openOutputStream(destination)?.use { out ->
                    source.inputStream().use { input -> input.copyTo(out) }
                } ?: error("Unable to open destination file stream.")
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun getShareUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun createOpenPdfIntent(context: Context, file: File): Intent {
        val uri = getShareUri(context, file)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun createSharePdfIntent(context: Context, file: File, courseTitle: String): Intent {
        val uri = getShareUri(context, file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Jitu Digital PDF: $courseTitle")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun createEmailReceiptIntent(delivery: EmailDelivery): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "message/rfc822"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(delivery.recipientEmail))
            putExtra(Intent.EXTRA_SUBJECT, delivery.subject)
            putExtra(
                Intent.EXTRA_TEXT,
                buildString {
                    appendLine(delivery.bodyPreview)
                    appendLine()
                    appendLine("Order Reference: ${delivery.orderNumber}")
                    appendLine("Secure Download Link: ${delivery.secureUrl}")
                    appendLine()
                    append("— Jitu Digital Automated Delivery (${delivery.senderEmail})")
                }
            )
        }
    }

    private fun drawWrappedText(
        canvas: android.graphics.Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Int,
    ): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.15f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }
}
