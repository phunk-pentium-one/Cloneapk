package com.example.clone.export

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.clone.model.ExportBitrate
import com.example.clone.model.ExportConfig
import com.example.clone.model.ExportFps
import com.example.clone.model.ExportResolution
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ExportUiState(
    val config: ExportConfig = ExportConfig(),
    val isExporting: Boolean = false,
    val progress: Float = 0f,
    val statusText: String = "Menyiapkan render...",
    val isCompleted: Boolean = false,
    val exportedFilePath: String = ""
)

class ExportViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ExportUiState())
    val uiState: StateFlow<ExportUiState> = _uiState.asStateFlow()

    fun updateResolution(resolution: ExportResolution) {
        val baseSize = when (resolution) {
            ExportResolution.RES_480P -> 12.0f
            ExportResolution.RES_720P -> 25.5f
            ExportResolution.RES_1080P -> 45.2f
            ExportResolution.RES_4K -> 120.0f
        }
        val finalSize = baseSize * _uiState.value.config.bitrate.multiplier
        _uiState.value = _uiState.value.copy(
            config = _uiState.value.config.copy(resolution = resolution, estimatedSizeMb = finalSize)
        )
    }

    fun updateFps(fps: ExportFps) {
        _uiState.value = _uiState.value.copy(
            config = _uiState.value.config.copy(fps = fps)
        )
    }

    fun updateBitrate(bitrate: ExportBitrate) {
        val baseSize = when (_uiState.value.config.resolution) {
            ExportResolution.RES_480P -> 12.0f
            ExportResolution.RES_720P -> 25.5f
            ExportResolution.RES_1080P -> 45.2f
            ExportResolution.RES_4K -> 120.0f
        }
        val finalSize = baseSize * bitrate.multiplier
        _uiState.value = _uiState.value.copy(
            config = _uiState.value.config.copy(bitrate = bitrate, estimatedSizeMb = finalSize)
        )
    }

    fun startExport() {
        if (_uiState.value.isExporting) return
        _uiState.value = _uiState.value.copy(isExporting = true, progress = 0f, isCompleted = false)

        viewModelScope.launch {
            for (i in 1..100) {
                delay(30)
                val status = when {
                    i < 30 -> "Mengurai bingkai media..."
                    i < 70 -> "Menerapkan filter & efek visual..."
                    i < 90 -> "Mengkodekan trek audio..."
                    else -> "Finalisasi wadah MP4..."
                }
                _uiState.value = _uiState.value.copy(progress = i / 100f, statusText = status)
            }
            _uiState.value = _uiState.value.copy(
                isExporting = false,
                isCompleted = true,
                exportedFilePath = "/storage/emulated/0/DCIM/CapCut/Exported_Video_${System.currentTimeMillis()}.mp4"
            )
        }
    }
}
