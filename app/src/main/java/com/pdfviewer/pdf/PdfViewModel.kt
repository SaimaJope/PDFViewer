package com.pdfviewer.pdf

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PdfState(
    val isLoading: Boolean = false,
    val isOpen: Boolean = false,
    val currentPage: Int = 0,
    val pageCount: Int = 0,
    val currentBitmap: Bitmap? = null,
    val error: String? = null,
    val fileName: String = ""
)

class PdfViewModel : ViewModel() {

    private val _state = MutableStateFlow(PdfState())
    val state: StateFlow<PdfState> = _state.asStateFlow()

    private var pdfHelper: PdfRendererHelper? = null
    private var screenWidth: Int = 1080

    fun setScreenWidth(width: Int) {
        screenWidth = width
    }

    fun openPdf(context: Context, uri: Uri, fileName: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)

            if (pdfHelper == null) {
                pdfHelper = PdfRendererHelper(context)
            }

            val success = pdfHelper?.openPdf(uri) ?: false

            if (success) {
                val pageCount = pdfHelper?.pageCount ?: 0
                _state.value = _state.value.copy(
                    isLoading = false,
                    isOpen = true,
                    currentPage = 0,
                    pageCount = pageCount,
                    fileName = fileName
                )
                loadCurrentPage()
            } else {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = "error_loading_pdf"
                )
            }
        }
    }

    fun goToPage(page: Int) {
        val state = _state.value
        if (page in 0 until state.pageCount) {
            _state.value = state.copy(currentPage = page)
            loadCurrentPage()
        }
    }

    fun nextPage() {
        val state = _state.value
        if (state.currentPage < state.pageCount - 1) {
            goToPage(state.currentPage + 1)
        }
    }

    fun previousPage() {
        val state = _state.value
        if (state.currentPage > 0) {
            goToPage(state.currentPage - 1)
        }
    }

    private fun loadCurrentPage() {
        viewModelScope.launch {
            val bitmap = pdfHelper?.renderPage(_state.value.currentPage, screenWidth)
            _state.value = _state.value.copy(currentBitmap = bitmap)
        }
    }

    fun closePdf() {
        pdfHelper?.close()
        _state.value = PdfState()
    }

    override fun onCleared() {
        super.onCleared()
        pdfHelper?.close()
    }
}
