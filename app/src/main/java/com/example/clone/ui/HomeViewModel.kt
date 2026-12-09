package com.example.clone.ui

import androidx.lifecycle.ViewModel
import com.example.clone.model.MediaClip
import com.example.clone.model.MediaTrack
import com.example.clone.model.TemplateItem
import com.example.clone.model.TrackType
import com.example.clone.model.VideoProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class QuickTool(
    val title: String,
    val iconName: String,
    val route: String
)

data class HomeUiState(
    val draftProjects: List<VideoProject> = emptyList(),
    val quickTools: List<QuickTool> = emptyList(),
    val templates: List<TemplateItem> = emptyList(),
    val selectedTab: Int = 0
)

class HomeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        val sampleProjects = listOf(
            VideoProject(
                title = "Vlog Liburan Bali 2025",
                durationMs = 45000,
                aspectRatio = "9:16",
                resolution = "1080p",
                tracks = listOf(
                    MediaTrack(
                        type = TrackType.VIDEO,
                        title = "Video Principal",
                        clips = listOf(
                            MediaClip(name = "Sunset Beach.mp4", mediaUri = "", durationMs = 15000),
                            MediaClip(name = "Hotel Resort.mp4", mediaUri = "", durationMs = 30000)
                        )
                    ),
                    MediaTrack(type = TrackType.AUDIO, title = "Background Music"),
                    MediaTrack(type = TrackType.TEXT, title = "Subtitles & Captions")
                )
            ),
            VideoProject(
                title = "Tutorial Edit CapCut Clone",
                durationMs = 30000,
                aspectRatio = "16:9",
                resolution = "4K"
            ),
            VideoProject(
                title = "Reels Aesthetic Dance",
                durationMs = 15000,
                aspectRatio = "9:16",
                resolution = "1080p"
            )
        )

        val sampleTools = listOf(
            QuickTool("Kamera", "Camera", "camera"),
            QuickTool("Retouch", "Face", "retouch"),
            QuickTool("Hapus BG", "ContentCut", "remove_bg"),
            QuickTool("AutoCut", "AutoAwesome", "autocut"),
            QuickTool("Teks Otomatis", "Subtitles", "captions"),
            QuickTool("Efek AI", "Psychology", "ai_effects")
        )

        val sampleTemplates = listOf(
            TemplateItem(title = "Velocity Beat Sync", author = "@editor_pro", category = "Trending", usageCount = "1.2M", durationFormatted = "00:12"),
            TemplateItem(title = "Cinematic Travel Intro", author = "@vlog_master", category = "Travel", usageCount = "850K", durationFormatted = "00:25"),
            TemplateItem(title = "3D Zoom Photo Transition", author = "@effects_guru", category = "Visuals", usageCount = "2.4M", durationFormatted = "00:15"),
            TemplateItem(title = "Lyric Video Neon Glow", author = "@music_beats", category = "Music", usageCount = "500K", durationFormatted = "00:30")
        )

        _uiState.value = HomeUiState(
            draftProjects = sampleProjects,
            quickTools = sampleTools,
            templates = sampleTemplates
        )
    }

    fun selectTab(index: Int) {
        _uiState.value = _uiState.value.copy(selectedTab = index)
    }

    fun deleteProject(projectId: String) {
        val updated = _uiState.value.draftProjects.filterNot { it.id == projectId }
        _uiState.value = _uiState.value.copy(draftProjects = updated)
    }

    fun duplicateProject(project: VideoProject) {
        val copy = project.copy(
            id = java.util.UUID.randomUUID().toString(),
            title = "${project.title} (Salinan)",
            lastModifiedTimestamp = System.currentTimeMillis()
        )
        val list = _uiState.value.draftProjects.toMutableList().apply { add(0, copy) }
        _uiState.value = _uiState.value.copy(draftProjects = list)
    }
}
