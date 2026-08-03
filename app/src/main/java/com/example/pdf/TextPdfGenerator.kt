package com.example.pdf

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.braille.PageBrailleData
import java.io.File
import java.io.FileOutputStream

object TextPdfGenerator {

    /**
     * Generates Output 2: Text-only PDF.
     * Contains only translated text extracted from the document, cleanly formatted into readable paragraphs.
     */
    fun generateTextPdf(
        outputFile: File,
        documentTitle: String,
        pagesData: List<PageBrailleData>
    ): File {
        if (outputFile.exists()) {
            outputFile.delete()
        }

        val pdfDocument = PdfDocument()

        val pageWidth = 595
        val pageHeight = 842
        val marginX = 45f
        val marginY = 50f
        val usableWidth = pageWidth - (marginX * 2)

        val titlePaint = Paint().apply {
            color = Color.parseColor("#111827")
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            isAntiAlias = true
        }

        val headerPaint = Paint().apply {
            color = Color.parseColor("#6B7280")
            textSize = 10f
            typeface = Typeface.DEFAULT
            isAntiAlias = true
        }

        val textPaint = Paint().apply {
            color = Color.parseColor("#1F2937")
            textSize = 13f
            typeface = Typeface.DEFAULT
            isAntiAlias = true
        }

        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E5E7EB")
            strokeWidth = 1f
        }

        // Collect all translated text paragraphs across pages
        val allParagraphs = mutableListOf<String>()
        for (page in pagesData) {
            val pageText = page.translatedLines.filter { it.isNotBlank() }.joinToString(" ")
            if (pageText.isNotBlank()) {
                allParagraphs.add(pageText)
            }
        }

        var currentPageIndex = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, currentPageIndex).create()
        var currentPage = pdfDocument.startPage(pageInfo)
        var canvas = currentPage.canvas

        // Header on First Page
        canvas.drawText(documentTitle.uppercase(), marginX, 45f, titlePaint)
        canvas.drawText("TEXT-ONLY TRANSLATION SUMMARY", marginX, 65f, headerPaint)
        canvas.drawLine(marginX, 75f, pageWidth - marginX, 75f, dividerPaint)

        var currentY = 100f
        val lineHeight = 20f

        for (paragraph in allParagraphs) {
            val lines = wrapText(paragraph, textPaint, usableWidth)

            for (line in lines) {
                if (currentY > pageHeight - marginY - 30f) {
                    // Draw Footer for current page
                    canvas.drawText("Page $currentPageIndex", pageWidth / 2f - 20f, pageHeight - 25f, headerPaint)
                    pdfDocument.finishPage(currentPage)

                    // Start New Page
                    currentPageIndex++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, currentPageIndex).create()
                    currentPage = pdfDocument.startPage(pageInfo)
                    canvas = currentPage.canvas

                    // Top header for subsequent pages
                    canvas.drawText(documentTitle, marginX, 40f, headerPaint)
                    canvas.drawLine(marginX, 48f, pageWidth - marginX, 48f, dividerPaint)
                    currentY = 70f
                }

                canvas.drawText(line, marginX, currentY, textPaint)
                currentY += lineHeight
            }

            // Paragraph spacing
            currentY += 12f
        }

        // Final page footer
        canvas.drawText("Page $currentPageIndex", pageWidth / 2f - 20f, pageHeight - 25f, headerPaint)
        pdfDocument.finishPage(currentPage)

        FileOutputStream(outputFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return outputFile
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = StringBuilder()

        for (word in words) {
            val testLine = if (currentLine.isEmpty()) word else "${currentLine} $word"
            val width = paint.measureText(testLine)

            if (width > maxWidth) {
                if (currentLine.isNotEmpty()) {
                    lines.add(currentLine.toString())
                    currentLine = StringBuilder(word)
                } else {
                    lines.add(word) // Single word longer than width
                }
            } else {
                currentLine = StringBuilder(testLine)
            }
        }

        if (currentLine.isNotEmpty()) {
            lines.add(currentLine.toString())
        }

        return lines
    }
}
