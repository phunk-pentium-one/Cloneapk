package com.example.clone.export

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    val isCompleted: Boolean = false,
    val exportedFilePath: String = ""
)

class ExportViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ExportUiState())
    val uiState: StateFlow<ExportUiState> = _uiState.asStateFlow()

    fun updateResolution(resolution: ExportResolution) {
        val size = when (resolution) {
            ExportResolution.RES_720P -> 25.5f
            ExportResolution.RES_1080P -> 45.2f
            ExportResolution.RES_4K -> 120.0f
        }
        _uiState.value = _uiState.value.copy(
            config = _uiState.value.config.copy(resolution = resolution, estimatedSizeMb = size)
        )
    }

    fun updateFps(fps: ExportFps) {
        _uiState.value = _uiState.value.copy(
            config = _uiState.value.config.copy(fps = fps)
        )
    }

    fun startExport() {
        if (_uiState.value.isExporting) return
        _uiState.value = _uiState.value.copy(isExporting = true, progress = 0f, isCompleted = false)

        viewModelScope.launch {
            for (i in 1..100) {
                delay(40)
                _uiState.value = _uiState.value.copy(progress = i / 100f)
            }
            _uiState.value = _uiState.value.copy(
                isExporting = false,
                isCompleted = true,
                exportedFilePath = "/storage/emulated/0/DCIM/CapCut/Exported_Video_${System.currentTimeMillis()}.mp4"
            )
        }
    }
}
