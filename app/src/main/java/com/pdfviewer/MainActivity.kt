package com.pdfviewer

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pdfviewer.pdf.PdfViewModel
import com.pdfviewer.ui.screens.HomeScreen
import com.pdfviewer.ui.screens.PdfViewerScreen
import com.pdfviewer.ui.theme.PDFViewerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            PDFViewerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PdfViewerApp()
                }
            }
        }

        // Handle intent if PDF was opened from file manager
        intent?.data?.let { uri ->
            // Will be handled in compose
        }
    }
}

@Composable
fun PdfViewerApp(
    viewModel: PdfViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()

    // Calculate screen width for PDF rendering
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx().toInt() }
    viewModel.setScreenWidth(screenWidthPx)

    // File picker launcher
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            // Get file name from URI
            val fileName = getFileName(context, it)
            viewModel.openPdf(context, it, fileName)
        }
    }

    // Show error toast
    state.error?.let { error ->
        val errorMessage = when (error) {
            "error_loading_pdf" -> context.getString(R.string.error_loading_pdf)
            "error_opening_file" -> context.getString(R.string.error_opening_file)
            else -> error
        }
        Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
    }

    // Main UI
    if (state.isOpen) {
        PdfViewerScreen(
            fileName = state.fileName,
            currentPage = state.currentPage,
            pageCount = state.pageCount,
            bitmap = state.currentBitmap,
            isLoading = state.isLoading,
            onBack = { viewModel.closePdf() },
            onPreviousPage = { viewModel.previousPage() },
            onNextPage = { viewModel.nextPage() },
            onGoToPage = { viewModel.goToPage(it) }
        )
    } else {
        HomeScreen(
            onOpenFileClick = {
                filePickerLauncher.launch(arrayOf("application/pdf"))
            }
        )
    }
}

private fun getFileName(context: android.content.Context, uri: Uri): String {
    var name = "PDF"
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (cursor.moveToFirst() && nameIndex >= 0) {
            name = cursor.getString(nameIndex) ?: "PDF"
        }
    }
    return name
}
