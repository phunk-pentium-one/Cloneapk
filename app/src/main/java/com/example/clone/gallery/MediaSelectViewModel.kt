package com.example.clone.gallery

import androidx.lifecycle.ViewModel
import com.example.clone.model.MediaItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MediaSelectUiState(
    val allMedia: List<MediaItem> = emptyList(),
    val filteredMedia: List<MediaItem> = emptyList(),
    val selectedMedia: List<MediaItem> = emptyList(),
    val currentTab: Int = 0 // 0: Video, 1: Foto, 2: Semua
)

class MediaSelectViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(MediaSelectUiState())
    val uiState: StateFlow<MediaSelectUiState> = _uiState.asStateFlow()

    init {
        loadMockMedia()
    }

    private fun loadMockMedia() {
        val mediaList = listOf(
            MediaItem(name = "Beach_Vlog_01.mp4", uri = "content://media/1", durationFormatted = "00:15", durationMs = 15000, isVideo = true, category = "Videos"),
            MediaItem(name = "Sunset_Photo_02.jpg", uri = "content://media/2", durationFormatted = "00:03", durationMs = 3000, isVideo = false, category = "Photos"),
            MediaItem(name = "Party_Dance_03.mp4", uri = "content://media/3", durationFormatted = "00:22", durationMs = 22000, isVideo = true, category = "Videos"),
            MediaItem(name = "Mountain_Peak.jpg", uri = "content://media/4", durationFormatted = "00:03", durationMs = 3000, isVideo = false, category = "Photos"),
            MediaItem(name = "Drone_Shot_Forest.mp4", uri = "content://media/5", durationFormatted = "00:45", durationMs = 45000, isVideo = true, category = "Videos"),
            MediaItem(name = "Portrait_Model.jpg", uri = "content://media/6", durationFormatted = "00:03", durationMs = 3000, isVideo = false, category = "Photos"),
            MediaItem(name = "Street_Food_Market.mp4", uri = "content://media/7", durationFormatted = "00:18", durationMs = 18000, isVideo = true, category = "Videos"),
            MediaItem(name = "City_Night_Lights.mp4", uri = "content://media/8", durationFormatted = "00:30", durationMs = 30000, isVideo = true, category = "Videos")
        )

        _uiState.value = MediaSelectUiState(
            allMedia = mediaList,
            filteredMedia = mediaList.filter { it.isVideo }
        )
    }

    fun selectTab(tabIndex: Int) {
        val all = _uiState.value.allMedia
        val filtered = when (tabIndex) {
            0 -> all.filter { it.isVideo }
            1 -> all.filter { !it.isVideo }
            else -> all
        }
        _uiState.value = _uiState.value.copy(currentTab = tabIndex, filteredMedia = filtered)
    }

    fun toggleMediaSelection(mediaItem: MediaItem) {
        val currentSelected = _uiState.value.selectedMedia.toMutableList()
        val index = currentSelected.indexOfFirst { it.id == mediaItem.id }
        if (index >= 0) {
            currentSelected.removeAt(index)
        } else {
            currentSelected.add(mediaItem)
        }
        _uiState.value = _uiState.value.copy(selectedMedia = currentSelected)
    }

    fun clearSelection() {
        _uiState.value = _uiState.value.copy(selectedMedia = emptyList())
    }
}
