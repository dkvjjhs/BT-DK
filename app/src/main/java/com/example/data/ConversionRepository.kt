package com.example.data

import android.content.Context
import com.example.braille.BraillePdfExtractor
import com.example.pdf.AccessiblePdfGenerator
import com.example.pdf.TextPdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class ConversionRepository(
    private val context: Context,
    private val dao: ConversionDao
) {

    val allRecords: Flow<List<ConversionRecord>> = dao.getAllRecords()

    suspend fun getRecordById(id: Long): ConversionRecord? = dao.getRecordById(id)

    suspend fun deleteRecord(record: ConversionRecord) = withContext(Dispatchers.IO) {
        dao.deleteRecordById(record.id)
        val fileAcc = File(record.accessiblePdfPath)
        if (fileAcc.exists()) fileAcc.delete()

        val fileTxt = File(record.textPdfPath)
        if (fileTxt.exists()) fileTxt.delete()
    }

    suspend fun renameRecord(record: ConversionRecord, newName: String) = withContext(Dispatchers.IO) {
        val updated = record.copy(fileName = newName)
        dao.updateRecord(updated)
    }

    /**
     * Executes conversion pipeline:
     * 1. Extract Braille lines and translate per page.
     * 2. Generate Accessible PDF.
     * 3. Generate Text-only PDF.
     * 4. Save record to Room DB.
     */
    suspend fun convertPdfDocument(
        sourceFile: File,
        useAiOcr: Boolean = false,
        onProgress: (currentPage: Int, totalPages: Int, message: String) -> Unit
    ): ConversionRecord = withContext(Dispatchers.IO) {
        val baseName = sourceFile.nameWithoutExtension

        // Output directories requirement: BrailleConverter/Accessible/ and BrailleConverter/Text/
        val baseDir = File(context.filesDir, "BrailleConverter")
        val accessibleDir = File(baseDir, "Accessible").apply { mkdirs() }
        val textDir = File(baseDir, "Text").apply { mkdirs() }

        val timestamp = System.currentTimeMillis()
        val accOutputFile = File(accessibleDir, "${baseName}_Accessible_$timestamp.pdf")
        val txtOutputFile = File(textDir, "${baseName}_Text_$timestamp.pdf")

        // Step 1: Extract and translate per page
        val pagesData = BraillePdfExtractor.extractAndTranslatePdf(
            context = context,
            pdfFile = sourceFile,
            useAiOcr = useAiOcr
        ) { currentPage, totalPages ->
            onProgress(currentPage, totalPages, "Processing Page $currentPage of $totalPages...")
        }

        val totalPages = pagesData.size

        // Step 2: Generate Accessible PDF
        onProgress(totalPages, totalPages, "Generating Accessible Layout PDF...")
        AccessiblePdfGenerator.generateAccessiblePdf(
            outputFile = accOutputFile,
            documentTitle = baseName,
            pagesData = pagesData
        )

        // Step 3: Generate Text PDF
        onProgress(totalPages, totalPages, "Generating Text-Only PDF...")
        TextPdfGenerator.generateTextPdf(
            outputFile = txtOutputFile,
            documentTitle = baseName,
            pagesData = pagesData
        )

        // Summary snippet
        val summarySnippet = pagesData.flatMap { it.translatedLines }
            .filter { it.isNotBlank() }
            .take(3)
            .joinToString(" • ")

        val record = ConversionRecord(
            fileName = sourceFile.name,
            sourcePdfPath = sourceFile.absolutePath,
            accessiblePdfPath = accOutputFile.absolutePath,
            textPdfPath = txtOutputFile.absolutePath,
            fileSizeBytes = sourceFile.length(),
            pageCount = totalPages,
            timestamp = timestamp,
            status = "SUCCESS",
            summarySnippet = if (summarySnippet.length > 120) summarySnippet.take(120) + "..." else summarySnippet
        )

        val newId = dao.insertRecord(record)
        record.copy(id = newId)
    }
}
