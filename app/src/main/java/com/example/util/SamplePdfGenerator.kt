package com.example.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.braille.BrailleTranslator
import java.io.File
import java.io.FileOutputStream

object SamplePdfGenerator {

    /**
     * Generates a sample multi-page digital Braille PDF in the app's cache directory.
     * Returns the generated File object.
     */
    fun createSampleBraillePdf(context: Context, fileName: String = "sample_braille_document.pdf"): File {
        val outputFile = File(context.cacheDir, fileName)
        if (outputFile.exists()) {
            outputFile.delete()
        }

        val pdfDocument = PdfDocument()

        val samplePageContents = listOf(
            listOf(
                "CHAPTER 1: ACCESSIBLE BRAILLE DOCUMENT CONVERSION",
                "Hello World. Welcome to BT DK Braille Converter.",
                "This document is written in Grade 1 Braille cells.",
                "Numbers test: 12345 67890.",
                "Punctuation test: Hello, World! How are you?",
                "End of page 1."
            ),
            listOf(
                "CHAPTER 2: MULTI PAGE PDF PROCESSING",
                "Processing large multi-page PDFs efficiently requires clean paragraph parsing.",
                "The application generates two outputs:",
                "Output 1 preserves the original Braille layout with translated text below each line.",
                "Output 2 generates a text-only PDF formatted cleanly.",
                "Braille is a tactile writing system used by people who are visually impaired."
            ),
            listOf(
                "CHAPTER 3: ACCESSIBILITY AND INCLUSION",
                "Digital accessibility empowers everyone to read and learn independently.",
                "Grade 1 Braille maps each letter, number, and punctuation cell directly.",
                "Future modules will support Grade 2 contractions, Nemeth math, and Music Braille.",
                "Thank you for using BT DK Braille Converter."
            )
        )

        val pageWidth = 595 // A4 standard width in points
        val pageHeight = 842 // A4 standard height in points

        samplePageContents.forEachIndexed { pageIndex, lineList ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            // Paint for title / header
            val headerPaint = Paint().apply {
                color = Color.DKGRAY
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                isAntiAlias = true
            }

            // Paint for Braille cells
            val braillePaint = Paint().apply {
                color = Color.BLACK
                textSize = 16f
                typeface = Typeface.DEFAULT
                isAntiAlias = true
            }

            // Draw header
            canvas.drawText("SAMPLE BRAILLE PDF - PAGE ${pageIndex + 1}", 40f, 40f, headerPaint)
            canvas.drawLine(40f, 50f, pageWidth - 40f, 50f, headerPaint)

            var yPos = 80f
            val lineSpacing = 32f

            for (englishText in lineList) {
                val brailleLine = BrailleTranslator.translateTextToBraille(englishText)
                canvas.drawText(brailleLine, 40f, yPos, braillePaint)
                yPos += lineSpacing
            }

            // Footer
            canvas.drawText("Page ${pageIndex + 1} of ${samplePageContents.size}", pageWidth / 2f - 30f, pageHeight - 30f, headerPaint)

            pdfDocument.finishPage(page)
        }

        FileOutputStream(outputFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return outputFile
    }
}
