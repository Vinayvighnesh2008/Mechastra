package com.mechastra.app.ui.screens.manuals

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mechastra.app.data.model.DocumentCategory
import com.mechastra.app.data.model.TechnicalDocument
import com.mechastra.app.data.repository.MachineRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ManualsUiState {
    object Loading : ManualsUiState
    data class Success(
        val allDocuments: List<TechnicalDocument>,
        val filteredDocuments: List<TechnicalDocument>,
        val selectedCategory: DocumentCategory,
        val searchQuery: String,
        val downloadedDocIds: Set<String> = emptySet(),
        val viewerDoc: TechnicalDocument? = null,
        val viewerBitmap: Bitmap? = null,
        val viewerPage: Int = 1,
        val viewerTotalPages: Int = 1,
        val isViewerLoading: Boolean = false,
        val viewerError: String? = null
    ) : ManualsUiState
    data class Error(val message: String) : ManualsUiState
}

class ManualsViewModel @JvmOverloads constructor(
    application: Application,
    private val machineRepository: MachineRepository = MachineRepository()
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<ManualsUiState>(ManualsUiState.Loading)
    val uiState: StateFlow<ManualsUiState> = _uiState.asStateFlow()

    private var rawDocuments: List<TechnicalDocument> = emptyList()
    private var currentCategory = DocumentCategory.ALL
    private var currentQuery = ""
    private val cachedFiles = mutableMapOf<String, File>()

    fun loadDocuments(machineId: String) {
        _uiState.value = ManualsUiState.Loading
        viewModelScope.launch {
            val result = machineRepository.getMachineDocuments(machineId)
            if (result.isSuccess) {
                rawDocuments = result.getOrThrow()
                applyFilter()
            } else {
                _uiState.value = ManualsUiState.Error(
                    result.exceptionOrNull()?.message ?: "Failed to load technical documents."
                )
            }
        }
    }

    fun selectCategory(category: DocumentCategory) {
        currentCategory = category
        applyFilter()
    }

    fun updateSearchQuery(query: String) {
        currentQuery = query
        applyFilter()
    }

    fun downloadOnly(doc: TechnicalDocument) {
        viewModelScope.launch {
            val res = machineRepository.downloadDocumentToCache(getApplication(), doc)
            if (res.isSuccess) {
                cachedFiles[doc.id] = res.getOrThrow()
                val cur = _uiState.value
                if (cur is ManualsUiState.Success) {
                    _uiState.value = cur.copy(downloadedDocIds = cachedFiles.keys.toSet())
                }
            }
        }
    }

    fun openDocument(doc: TechnicalDocument, page: Int = 1) {
        val cur = _uiState.value as? ManualsUiState.Success ?: return
        _uiState.value = cur.copy(
            viewerDoc = doc,
            viewerBitmap = null,
            viewerPage = page,
            isViewerLoading = true,
            viewerError = null
        )

        viewModelScope.launch {
            val file = cachedFiles[doc.id] ?: run {
                val res = machineRepository.downloadDocumentToCache(getApplication(), doc)
                if (res.isSuccess) {
                    res.getOrThrow().also { cachedFiles[doc.id] = it }
                } else {
                    val curErr = _uiState.value as? ManualsUiState.Success
                    if (curErr != null) {
                        _uiState.value = curErr.copy(
                            isViewerLoading = false,
                            viewerError = res.exceptionOrNull()?.message ?: "Could not download file."
                        )
                    }
                    return@launch
                }
            }

            val renderRes = renderFilePageToBitmap(file, doc.mimeType, page)
            val curAfter = _uiState.value as? ManualsUiState.Success ?: return@launch
            if (renderRes != null) {
                val (bmp, totalPages) = renderRes
                _uiState.value = curAfter.copy(
                    downloadedDocIds = cachedFiles.keys.toSet(),
                    viewerBitmap = bmp,
                    viewerPage = page.coerceIn(1, totalPages),
                    viewerTotalPages = totalPages,
                    isViewerLoading = false,
                    viewerError = null
                )
            } else {
                _uiState.value = curAfter.copy(
                    isViewerLoading = false,
                    viewerError = "Unable to render document sheet."
                )
            }
        }
    }

    fun closeViewer() {
        val cur = _uiState.value as? ManualsUiState.Success ?: return
        _uiState.value = cur.copy(viewerDoc = null, viewerBitmap = null, viewerError = null)
    }

    private suspend fun renderFilePageToBitmap(file: File, mimeType: String, pageNo: Int): Pair<Bitmap, Int>? =
        withContext(Dispatchers.IO) {
            try {
                if (file.extension.equals("pdf", true) || mimeType.contains("pdf")) {
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            val count = renderer.pageCount.coerceAtLeast(1)
                            val targetIdx = (pageNo - 1).coerceIn(0, count - 1)
                            renderer.openPage(targetIdx).use { page ->
                                val scale = 2
                                val bmp = Bitmap.createBitmap(
                                    page.width * scale,
                                    page.height * scale,
                                    Bitmap.Config.ARGB_8888
                                )
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                return@withContext bmp to count
                            }
                        }
                    }
                } else {
                    val bmp = BitmapFactory.decodeFile(file.absolutePath)
                    if (bmp != null) bmp to 1 else null
                }
            } catch (_: Exception) {
                null
            }
        }

    private fun applyFilter() {
        var filtered = rawDocuments
        if (currentCategory != DocumentCategory.ALL) {
            filtered = filtered.filter { it.category == currentCategory.name }
        }
        if (currentQuery.isNotBlank()) {
            val q = currentQuery.trim().lowercase()
            filtered = filtered.filter {
                it.title.lowercase().contains(q) ||
                it.version.lowercase().contains(q) ||
                it.category.lowercase().contains(q)
            }
        }
        val prev = _uiState.value as? ManualsUiState.Success
        _uiState.value = ManualsUiState.Success(
            allDocuments = rawDocuments,
            filteredDocuments = filtered,
            selectedCategory = currentCategory,
            searchQuery = currentQuery,
            downloadedDocIds = cachedFiles.keys.toSet(),
            viewerDoc = prev?.viewerDoc,
            viewerBitmap = prev?.viewerBitmap,
            viewerPage = prev?.viewerPage ?: 1,
            viewerTotalPages = prev?.viewerTotalPages ?: 1
        )
    }
}
