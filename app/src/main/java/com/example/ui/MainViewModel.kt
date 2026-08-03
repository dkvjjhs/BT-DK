package com.example.ui

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.ConversionRecord
import com.example.data.ConversionRepository
import com.example.util.SamplePdfGenerator
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

sealed class ConversionState {
    object Idle : ConversionState()
    data class SelectedFile(
        val file: File,
        val fileName: String,
        val pageCount: Int,
        val sizeBytes: Long
    ) : ConversionState()

    data class Processing(
        val currentPage: Int,
        val totalPages: Int,
        val progressPercent: Float,
        val statusMessage: String,
        val estimatedRemainingSeconds: Long
    ) : ConversionState()

    data class Success(val record: ConversionRecord) : ConversionState()
    data class Error(val message: String) : ConversionState()
}

class MainViewModel(
    private val repository: ConversionRepository
) : ViewModel() {

    val historyList: StateFlow<List<ConversionRecord>> = repository.allRecords
        .stateInViewModel(emptyList())

    private val _conversionState = MutableStateFlow<ConversionState>(ConversionState.Idle)
    val conversionState: StateFlow<ConversionState> = _conversionState.asStateFlow()

    private val _isHighContrast = MutableStateFlow(false)
    val isHighContrast: StateFlow<Boolean> = _isHighContrast.asStateFlow()

    private val _useAiOcr = MutableStateFlow(false)
    val useAiOcr: StateFlow<Boolean> = _useAiOcr.asStateFlow()

    private val _selectedRecordForView = MutableStateFlow<ConversionRecord?>(null)
    val selectedRecordForView: StateFlow<ConversionRecord?> = _selectedRecordForView.asStateFlow()

    private var conversionJob: Job? = null

    fun selectPdfFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val fileName = getFileNameFromUri(context, uri) ?: "selected_document.pdf"
                val cacheFile = File(context.cacheDir, "input_$fileName")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(cacheFile).use { output ->
                        input.copyTo(output)
                    }
                }

                if (!cacheFile.exists() || cacheFile.length() == 0L) {
                    _conversionState.value = ConversionState.Error("Selected file is empty or unreadable.")
                    return@launch
                }

                val pageCount = getPdfPageCount(cacheFile)
                if (pageCount <= 0) {
                    _conversionState.value = ConversionState.Error("Invalid or corrupted PDF file.")
                    return@launch
                }

                _conversionState.value = ConversionState.SelectedFile(
                    file = cacheFile,
                    fileName = fileName,
                    pageCount = pageCount,
                    sizeBytes = cacheFile.length()
                )
            } catch (e: Exception) {
                _conversionState.value = ConversionState.Error("Failed to load selected PDF: ${e.message}")
            }
        }
    }

    fun loadSamplePdf(context: Context) {
        viewModelScope.launch {
            try {
                val sampleFile = SamplePdfGenerator.createSampleBraillePdf(context)
                val pageCount = getPdfPageCount(sampleFile)
                _conversionState.value = ConversionState.SelectedFile(
                    file = sampleFile,
                    fileName = sampleFile.name,
                    pageCount = pageCount,
                    sizeBytes = sampleFile.length()
                )
            } catch (e: Exception) {
                _conversionState.value = ConversionState.Error("Failed to generate sample PDF: ${e.message}")
            }
        }
    }

    fun startConversion(context: Context) {
        val currentState = _conversionState.value as? ConversionState.SelectedFile ?: return
        val startTime = System.currentTimeMillis()

        conversionJob = viewModelScope.launch {
            try {
                val record = repository.convertPdfDocument(
                    sourceFile = currentState.file,
                    useAiOcr = _useAiOcr.value
                ) { currentPage, totalPages, msg ->
                    val progress = currentPage.toFloat() / totalPages.coerceAtLeast(1)
                    val elapsedMs = System.currentTimeMillis() - startTime
                    val msPerPage = if (currentPage > 0) elapsedMs / currentPage else 500L
                    val remainingPages = (totalPages - currentPage).coerceAtLeast(0)
                    val estRemainingSec = (remainingPages * msPerPage) / 1000L

                    _conversionState.value = ConversionState.Processing(
                        currentPage = currentPage,
                        totalPages = totalPages,
                        progressPercent = progress,
                        statusMessage = msg,
                        estimatedRemainingSeconds = estRemainingSec
                    )
                }

                _conversionState.value = ConversionState.Success(record)
                _selectedRecordForView.value = record
            } catch (e: Exception) {
                _conversionState.value = ConversionState.Error(e.message ?: "Conversion failed unexpectedly.")
            }
        }
    }

    fun cancelConversion() {
        conversionJob?.cancel()
        _conversionState.value = ConversionState.Idle
    }

    fun resetState() {
        _conversionState.value = ConversionState.Idle
    }

    fun viewRecord(record: ConversionRecord) {
        _selectedRecordForView.value = record
        _conversionState.value = ConversionState.Success(record)
    }

    fun deleteRecord(record: ConversionRecord) {
        viewModelScope.launch {
            repository.deleteRecord(record)
            if (_selectedRecordForView.value?.id == record.id) {
                _selectedRecordForView.value = null
                _conversionState.value = ConversionState.Idle
            }
        }
    }

    fun renameRecord(record: ConversionRecord, newName: String) {
        viewModelScope.launch {
            repository.renameRecord(record, newName)
        }
    }

    fun toggleHighContrast() {
        _isHighContrast.value = !_isHighContrast.value
    }

    fun toggleAiOcr() {
        _useAiOcr.value = !_useAiOcr.value
    }

    private fun getPdfPageCount(file: File): Int {
        return try {
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(descriptor)
            val count = renderer.pageCount
            renderer.close()
            descriptor.close()
            count
        } catch (e: Exception) {
            -1
        }
    }

    private fun getFileNameFromUri(context: Context, uri: Uri): String? {
        var name: String? = null
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1) {
                    name = it.getString(nameIndex)
                }
            }
        }
        return name ?: uri.lastPathSegment
    }

    private fun <T> kotlinx.coroutines.flow.Flow<T>.stateInViewModel(initialValue: T): StateFlow<T> {
        return this.stateIn(
            scope = viewModelScope,
            started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000),
            initialValue = initialValue
        )
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = AppDatabase.getDatabase(context)
            val repo = ConversionRepository(context, db.conversionDao())
            return MainViewModel(repo) as T
        }
    }
}
