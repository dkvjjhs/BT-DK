package com.example.pdf

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.braille.PageBrailleData
import java.io.File
import java.io.FileOutputStream

object AccessiblePdfGenerator {

    /**
     * Generates Output 1: Accessible Braille PDF.
     * Preserves Braille layout and inserts translated text directly beneath each Braille line.
     */
    fun generateAccessiblePdf(
        outputFile: File,
        documentTitle: String,
        pagesData: List<PageBrailleData>
    ): File {
        if (outputFile.exists()) {
            outputFile.delete()
        }

        val pdfDocument = PdfDocument()

        val pageWidth = 595  // Standard A4 width in points
        val pageHeight = 842 // Standard A4 height in points
        val marginX = 40f
        val marginY = 50f

        val headerPaint = Paint().apply {
            color = Color.parseColor("#1A237E") // Deep Indigo
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            isAntiAlias = true
        }

        val braillePaint = Paint().apply {
            color = Color.parseColor("#212121") // Dark charcoal for Braille
            textSize = 15f
            typeface = Typeface.DEFAULT
            isAntiAlias = true
        }

        val textPaint = Paint().apply {
            color = Color.parseColor("#0D47A1") // Contrast Blue for translated text
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E0E0E0")
            strokeWidth = 0.5f
        }

        pagesData.forEachIndexed { index, pageData ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            // Top Header Bar
            canvas.drawText("ACCESSIBLE BRAILLE DOCUMENT | $documentTitle", marginX, 35f, headerPaint)
            canvas.drawLine(marginX, 42f, pageWidth - marginX, 42f, dividerPaint)

            var currentY = marginY + 20f
            val brailleLines = pageData.brailleLines
            val translatedLines = pageData.translatedLines

            val maxLines = maxOf(brailleLines.size, translatedLines.size)

            for (i in 0 until maxLines) {
                val brailleStr = brailleLines.getOrNull(i) ?: ""
                val textStr = translatedLines.getOrNull(i) ?: ""

                // Draw Braille line
                if (brailleStr.isNotBlank()) {
                    canvas.drawText(brailleStr, marginX, currentY, braillePaint)
                    currentY += 18f
                }

                // Draw Translated text line directly beneath
                if (textStr.isNotBlank()) {
                    canvas.drawText(textStr, marginX + 8f, currentY, textPaint)
                    currentY += 26f // Space between pairs
                } else {
                    currentY += 10f
                }

                // Page overflow guard
                if (currentY > pageHeight - marginY - 40f) {
                    break
                }
            }

            // Footer Page Number
            val pageNumStr = "Page ${index + 1} of ${pagesData.size}"
            canvas.drawText(pageNumStr, pageWidth / 2f - 30f, pageHeight - 25f, headerPaint)

            pdfDocument.finishPage(page)
        }

        FileOutputStream(outputFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return outputFile
    }
}
