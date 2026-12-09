package com.example.clone.edit

import androidx.lifecycle.ViewModel
import com.example.clone.model.MediaClip
import com.example.clone.model.MediaTrack
import com.example.clone.model.TrackType
import com.example.clone.model.VideoProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EditUiState(
    val project: VideoProject = VideoProject(title = "Proyek Baru"),
    val currentPositionMs: Long = 0,
    val isPlaying: Boolean = false,
    val selectedClipId: String? = null,
    val selectedTrackId: String? = null,
    val selectedTool: String? = null,
    val activeAspectRatio: String = "9:16",
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
)

class EditViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(EditUiState())
    val uiState: StateFlow<EditUiState> = _uiState.asStateFlow()

    init {
        // Initialize default project clips if empty
        val defaultClips = listOf(
            MediaClip(name = "Clip_01.mp4", mediaUri = "", startTimeMs = 0, endTimeMs = 5000, durationMs = 5000),
            MediaClip(name = "Clip_02.mp4", mediaUri = "", startTimeMs = 5000, endTimeMs = 10000, durationMs = 5000)
        )
        val defaultTracks = listOf(
            MediaTrack(type = TrackType.VIDEO, title = "Video Track", clips = defaultClips),
            MediaTrack(type = TrackType.AUDIO, title = "Audio Track", clips = listOf(
                MediaClip(name = "Pop_Beat.mp3", mediaUri = "", startTimeMs = 0, endTimeMs = 10000, durationMs = 10000)
            )),
            MediaTrack(type = TrackType.TEXT, title = "Text Track", clips = listOf(
                MediaClip(name = "Teks 1", textContent = "CapCut Clone Editor", mediaUri = "", startTimeMs = 1000, endTimeMs = 6000, durationMs = 5000)
            ))
        )
        _uiState.value = EditUiState(
            project = VideoProject(
                title = "Video Baru",
                durationMs = 10000,
                tracks = defaultTracks
            )
        )
    }

    fun togglePlayPause() {
        _uiState.value = _uiState.value.copy(isPlaying = !_uiState.value.isPlaying)
    }

    fun seekTo(positionMs: Long) {
        val bounded = positionMs.coerceIn(0, _uiState.value.project.durationMs)
        _uiState.value = _uiState.value.copy(currentPositionMs = bounded)
    }

    fun selectClip(clipId: String?, trackId: String?) {
        _uiState.value = _uiState.value.copy(selectedClipId = clipId, selectedTrackId = trackId)
    }

    fun splitSelectedClip() {
        val clipId = _uiState.value.selectedClipId ?: return
        val pos = _uiState.value.currentPositionMs

        val updatedTracks = _uiState.value.project.tracks.map { track ->
            val updatedClips = mutableListOf<MediaClip>()
            track.clips.forEach { clip ->
                if (clip.clipId == clipId && pos > clip.startTimeMs && pos < clip.endTimeMs) {
                    val firstHalf = clip.copy(
                        clipId = java.util.UUID.randomUUID().toString(),
                        endTimeMs = pos,
                        durationMs = pos - clip.startTimeMs
                    )
                    val secondHalf = clip.copy(
                        clipId = java.util.UUID.randomUUID().toString(),
                        startTimeMs = pos,
                        durationMs = clip.endTimeMs - pos
                    )
                    updatedClips.add(firstHalf)
                    updatedClips.add(secondHalf)
                } else {
                    updatedClips.add(clip)
                }
            }
            track.copy(clips = updatedClips)
        }

        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(tracks = updatedTracks),
            canUndo = true
        )
    }

    fun deleteSelectedClip() {
        val clipId = _uiState.value.selectedClipId ?: return
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            track.copy(clips = track.clips.filterNot { it.clipId == clipId })
        }
        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(tracks = updatedTracks),
            selectedClipId = null,
            canUndo = true
        )
    }

    fun changeAspectRatio(ratio: String) {
        _uiState.value = _uiState.value.copy(
            activeAspectRatio = ratio,
            project = _uiState.value.project.copy(aspectRatio = ratio)
        )
    }

    fun addTextOverlay(text: String) {
        val newClip = MediaClip(
            name = text,
            textContent = text,
            mediaUri = "",
            startTimeMs = _uiState.value.currentPositionMs,
            endTimeMs = (_uiState.value.currentPositionMs + 3000).coerceAtMost(_uiState.value.project.durationMs),
            durationMs = 3000
        )
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            if (track.type == TrackType.TEXT) {
                track.copy(clips = track.clips + newClip)
            } else track
        }
        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(tracks = updatedTracks),
            canUndo = true
        )
    }
}
