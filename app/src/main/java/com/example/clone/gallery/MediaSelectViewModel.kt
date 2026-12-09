package com.example.clone.gallery

import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.clone.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MediaSelectUiState(
    val hasPermission: Boolean = false,
    val isLoading: Boolean = false,
    val allMedia: List<MediaItem> = emptyList(),
    val filteredMedia: List<MediaItem> = emptyList(),
    val selectedMedia: List<MediaItem> = emptyList(),
    val currentTab: Int = 0 // 0: Video, 1: Foto, 2: Semua
)

class MediaSelectViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(MediaSelectUiState())
    val uiState: StateFlow<MediaSelectUiState> = _uiState.asStateFlow()

    fun checkAndLoadMedia(context: Context) {
        val permissionGranted = checkPermissions(context)
        _uiState.value = _uiState.value.copy(hasPermission = permissionGranted)

        if (permissionGranted) {
            scanDeviceMedia(context)
        }
    }

    fun onPermissionResult(isGranted: Boolean, context: Context) {
        _uiState.value = _uiState.value.copy(hasPermission = isGranted)
        if (isGranted) {
            scanDeviceMedia(context)
        }
    }

    private fun checkPermissions(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val videoPerm = ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
            val imagePerm = ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
            videoPerm || imagePerm
        } else {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun scanDeviceMedia(context: Context) {
        _uiState.value = _uiState.value.copy(isLoading = true)

        viewModelScope.launch {
            val mediaList = withContext(Dispatchers.IO) {
                queryMediaStore(context)
            }

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                allMedia = mediaList,
                filteredMedia = filterMediaByTab(mediaList, _uiState.value.currentTab)
            )
        }
    }

    private fun queryMediaStore(context: Context): List<MediaItem> {
        val list = mutableListOf<MediaItem>()

        // 1. Query Videos from MediaStore
        val videoUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val videoProjection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION
        )

        try {
            context.contentResolver.query(
                videoUri,
                videoProjection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "Video"
                    val durationMs = cursor.getLong(durCol)
                    val contentUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)

                    val minutes = (durationMs / 1000) / 60
                    val seconds = (durationMs / 1000) % 60
                    val formatted = String.format("%02d:%02d", minutes, seconds)

                    list.add(
                        MediaItem(
                            id = "vid_$id",
                            uri = contentUri.toString(),
                            name = name,
                            durationFormatted = formatted,
                            durationMs = durationMs,
                            isVideo = true,
                            category = "Videos"
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 2. Query Images from MediaStore
        val imageUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val imageProjection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME
        )

        try {
            context.contentResolver.query(
                imageUri,
                imageProjection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "Foto"
                    val contentUri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)

                    list.add(
                        MediaItem(
                            id = "img_$id",
                            uri = contentUri.toString(),
                            name = name,
                            durationFormatted = "FOTO",
                            durationMs = 3000,
                            isVideo = false,
                            category = "Photos"
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return list
    }

    private fun filterMediaByTab(all: List<MediaItem>, tabIndex: Int): List<MediaItem> {
        return when (tabIndex) {
            0 -> all.filter { it.isVideo }
            1 -> all.filter { !it.isVideo }
            else -> all
        }
    }

    fun selectTab(tabIndex: Int) {
        val filtered = filterMediaByTab(_uiState.value.allMedia, tabIndex)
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
