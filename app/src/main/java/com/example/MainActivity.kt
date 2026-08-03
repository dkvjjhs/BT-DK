package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import com.example.ui.ConversionState
import com.example.ui.MainViewModel
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProcessingScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.theme.BTDKTheme
import java.io.File

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: MainViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val factory = MainViewModel.Factory(applicationContext)
        viewModel = ViewModelProvider(this, factory)[MainViewModel::class.java]

        setContent {
            val isHighContrast by viewModel.isHighContrast.collectAsState()
            val conversionState by viewModel.conversionState.collectAsState()

            BTDKTheme(isHighContrast = isHighContrast) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    when (val state = conversionState) {
                        is ConversionState.Processing -> {
                            ProcessingScreen(
                                processingState = state,
                                onCancel = { viewModel.cancelConversion() }
                            )
                        }

                        is ConversionState.Success -> {
                            ResultsScreen(
                                record = state.record,
                                onBackToHome = { viewModel.resetState() },
                                onOpenFile = { filePath -> openPdfFile(filePath) },
                                onShareFile = { filePath -> sharePdfFile(filePath) }
                            )
                        }

                        else -> {
                            HomeScreen(
                                viewModel = viewModel,
                                onViewRecord = { record -> viewModel.viewRecord(record) },
                                onShareFile = { filePath -> sharePdfFile(filePath) }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun openPdfFile(filePath: String) {
        val file = File(filePath)
        if (!file.exists()) {
            Toast.makeText(this, "File not found", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val uri: Uri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Open PDF"))
        } catch (e: Exception) {
            Toast.makeText(this, "No app available to open PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun sharePdfFile(filePath: String) {
        val file = File(filePath)
        if (!file.exists()) {
            Toast.makeText(this, "File not found", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val uri: Uri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Share PDF Document"))
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to share file: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
