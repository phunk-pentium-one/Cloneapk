package com.example.clone.edit

import androidx.lifecycle.ViewModel
import com.example.clone.gallery.SelectedMediaManager
import com.example.clone.model.CanvasBackground
import com.example.clone.model.ColorAdjustments
import com.example.clone.model.FilterPreset
import com.example.clone.model.MediaClip
import com.example.clone.model.MediaItem
import com.example.clone.model.MediaTrack
import com.example.clone.model.TextStyle
import com.example.clone.model.TrackType
import com.example.clone.model.TransitionPreset
import com.example.clone.model.VideoProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Stack

data class EditUiState(
    val project: VideoProject = VideoProject(title = "Proyek Baru"),
    val currentPositionMs: Long = 0,
    val isPlaying: Boolean = false,
    val selectedClipId: String? = null,
    val selectedTrackId: String? = null,
    val activeBottomSheet: BottomSheetType? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val activeFilterCategory: String = "Popular"
)

enum class BottomSheetType {
    SPLIT,
    SPEED,
    VOLUME,
    FILTERS,
    ADJUSTMENTS,
    TEXT_EDITOR,
    CANVAS_RATIO,
    AUDIO_PICKER,
    TRANSITIONS,
    EFFECTS
}

class EditViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(EditUiState())
    val uiState: StateFlow<EditUiState> = _uiState.asStateFlow()

    private val undoStack = Stack<VideoProject>()
    private val redoStack = Stack<VideoProject>()

    val availableFilters = listOf(
        FilterPreset("none", "Normal", "Popular"),
        FilterPreset("vivid", "Vivid", "Popular"),
        FilterPreset("vintage", "Vintage", "Retro"),
        FilterPreset("cinematic", "Cinematic", "Movie"),
        FilterPreset("bw", "Hitam Putih", "Mono"),
        FilterPreset("warm", "Kehangatan", "Popular"),
        FilterPreset("cool", "Sejuk", "Popular"),
        FilterPreset("retro_film", "Retro Film", "Retro"),
        FilterPreset("cyberpunk", "Cyberpunk", "Movie")
    )

    val availableTransitions = listOf(
        TransitionPreset("none", "Tanpa Transisi"),
        TransitionPreset("fade", "Pudar (Fade)"),
        TransitionPreset("dissolve", "Dissolve"),
        TransitionPreset("wipe_right", "Usap Kanan"),
        TransitionPreset("zoom_in", "Perbesar (Zoom In)"),
        TransitionPreset("slide_left", "Geser Kiri")
    )

    init {
        checkAndLoadImportedMedia()
    }

    fun checkAndLoadImportedMedia() {
        val importedItems = SelectedMediaManager.selectedItems
        if (importedItems.isNotEmpty()) {
            importMediaItems(importedItems)
            SelectedMediaManager.selectedItems = emptyList()
        } else if (_uiState.value.project.tracks.firstOrNull { it.type == TrackType.VIDEO }?.clips.isNullOrEmpty()) {
            loadDefaultDemoProject()
        }
    }

    fun importMediaItems(mediaList: List<MediaItem>) {
        var currentOffsetMs = 0L
        val videoClips = mutableListOf<MediaClip>()

        mediaList.forEach { item ->
            val startMs = currentOffsetMs
            val durMs = if (item.durationMs > 0) item.durationMs else 5000L
            val endMs = startMs + durMs

            videoClips.add(
                MediaClip(
                    name = item.name,
                    mediaUri = item.uri,
                    startTimeMs = startMs,
                    endTimeMs = endMs,
                    durationMs = durMs
                )
            )
            currentOffsetMs = endMs
        }

        val projectDuration = if (currentOffsetMs > 0) currentOffsetMs else 15000L

        val tracks = listOf(
            MediaTrack(type = TrackType.VIDEO, title = "Trek Video Utama", clips = videoClips),
            MediaTrack(type = TrackType.AUDIO, title = "Musik Latar", clips = emptyList()),
            MediaTrack(type = TrackType.TEXT, title = "Teks & Subtitle", clips = emptyList())
        )

        _uiState.value = EditUiState(
            project = VideoProject(
                title = if (mediaList.isNotEmpty()) mediaList.first().name else "Proyek Impor Baru",
                durationMs = projectDuration,
                tracks = tracks
            ),
            selectedClipId = videoClips.firstOrNull()?.clipId,
            currentPositionMs = 0L
        )
    }

    private fun loadDefaultDemoProject() {
        val defaultClips = listOf(
            MediaClip(name = "Klip_Utama_01.mp4", mediaUri = "", startTimeMs = 0, endTimeMs = 6000, durationMs = 6000),
            MediaClip(name = "Klip_Utama_02.mp4", mediaUri = "", startTimeMs = 6000, endTimeMs = 12000, durationMs = 6000)
        )
        val defaultTracks = listOf(
            MediaTrack(type = TrackType.VIDEO, title = "Trek Video Utama", clips = defaultClips),
            MediaTrack(type = TrackType.AUDIO, title = "Musik Latar", clips = listOf(
                MediaClip(name = "Pop_Beat_Trending.mp3", mediaUri = "", startTimeMs = 0, endTimeMs = 12000, durationMs = 12000, volume = 0.8f)
            )),
            MediaTrack(type = TrackType.TEXT, title = "Teks & Subtitle", clips = listOf(
                MediaClip(name = "Judul Video", textContent = "Tutorial Edit CapCut Pro", mediaUri = "", startTimeMs = 1000, endTimeMs = 7000, durationMs = 6000)
            ))
        )
        _uiState.value = EditUiState(
            project = VideoProject(
                title = "Video Kreatif Baru",
                durationMs = 12000,
                tracks = defaultTracks
            )
        )
    }

    private fun pushHistoryState() {
        undoStack.push(_uiState.value.project.copy())
        redoStack.clear()
        updateHistoryFlags()
    }

    private fun updateHistoryFlags() {
        _uiState.value = _uiState.value.copy(
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty()
        )
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _uiState.value.project
        redoStack.push(current)
        val previous = undoStack.pop()
        _uiState.value = _uiState.value.copy(project = previous)
        updateHistoryFlags()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _uiState.value.project
        undoStack.push(current)
        val next = redoStack.pop()
        _uiState.value = _uiState.value.copy(project = next)
        updateHistoryFlags()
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

    fun openBottomSheet(sheetType: BottomSheetType?) {
        _uiState.value = _uiState.value.copy(activeBottomSheet = sheetType)
    }

    fun splitSelectedClip() {
        val clipId = _uiState.value.selectedClipId ?: return
        val pos = _uiState.value.currentPositionMs

        pushHistoryState()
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
        _uiState.value = _uiState.value.copy(project = _uiState.value.project.copy(tracks = updatedTracks))
    }

    fun deleteSelectedClip() {
        val clipId = _uiState.value.selectedClipId ?: return
        pushHistoryState()
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            track.copy(clips = track.clips.filterNot { it.clipId == clipId })
        }
        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(tracks = updatedTracks),
            selectedClipId = null,
            activeBottomSheet = null
        )
    }

    fun updateSelectedClipSpeed(speed: Float) {
        val clipId = _uiState.value.selectedClipId ?: return
        pushHistoryState()
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            val updatedClips = track.clips.map { clip ->
                if (clip.clipId == clipId) {
                    val newDuration = (clip.durationMs / speed).toLong()
                    clip.copy(speed = speed, durationMs = newDuration, endTimeMs = clip.startTimeMs + newDuration)
                } else clip
            }
            track.copy(clips = updatedClips)
        }
        _uiState.value = _uiState.value.copy(project = _uiState.value.project.copy(tracks = updatedTracks))
    }

    fun updateSelectedClipVolume(volume: Float) {
        val clipId = _uiState.value.selectedClipId ?: return
        pushHistoryState()
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            val updatedClips = track.clips.map { clip ->
                if (clip.clipId == clipId) clip.copy(volume = volume) else clip
            }
            track.copy(clips = updatedClips)
        }
        _uiState.value = _uiState.value.copy(project = _uiState.value.project.copy(tracks = updatedTracks))
    }

    fun applyFilterToSelectedClip(filter: FilterPreset) {
        val clipId = _uiState.value.selectedClipId ?: return
        pushHistoryState()
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            val updatedClips = track.clips.map { clip ->
                if (clip.clipId == clipId) clip.copy(selectedFilter = filter) else clip
            }
            track.copy(clips = updatedClips)
        }
        _uiState.value = _uiState.value.copy(project = _uiState.value.project.copy(tracks = updatedTracks))
    }

    fun updateColorAdjustments(adjustments: ColorAdjustments) {
        val clipId = _uiState.value.selectedClipId ?: return
        pushHistoryState()
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            val updatedClips = track.clips.map { clip ->
                if (clip.clipId == clipId) clip.copy(colorAdjustments = adjustments) else clip
            }
            track.copy(clips = updatedClips)
        }
        _uiState.value = _uiState.value.copy(project = _uiState.value.project.copy(tracks = updatedTracks))
    }

    fun changeAspectRatio(ratio: String) {
        pushHistoryState()
        _uiState.value = _uiState.value.copy(project = _uiState.value.project.copy(aspectRatio = ratio))
    }

    fun changeCanvasBackground(canvasBackground: CanvasBackground) {
        pushHistoryState()
        _uiState.value = _uiState.value.copy(project = _uiState.value.project.copy(canvasBackground = canvasBackground))
    }

    fun addTextOverlay(text: String, style: TextStyle = TextStyle()) {
        pushHistoryState()
        val newClip = MediaClip(
            name = text,
            textContent = text,
            textStyle = style,
            mediaUri = "",
            startTimeMs = _uiState.value.currentPositionMs,
            endTimeMs = (_uiState.value.currentPositionMs + 4000).coerceAtMost(_uiState.value.project.durationMs),
            durationMs = 4000
        )
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            if (track.type == TrackType.TEXT) track.copy(clips = track.clips + newClip) else track
        }
        _uiState.value = _uiState.value.copy(project = _uiState.value.project.copy(tracks = updatedTracks))
    }

    fun addAudioTrack(audioName: String) {
        pushHistoryState()
        val newClip = MediaClip(
            name = audioName,
            mediaUri = "",
            startTimeMs = _uiState.value.currentPositionMs,
            endTimeMs = (_uiState.value.currentPositionMs + 10000).coerceAtMost(_uiState.value.project.durationMs),
            durationMs = 10000,
            volume = 1.0f
        )
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            if (track.type == TrackType.AUDIO) track.copy(clips = track.clips + newClip) else track
        }
        _uiState.value = _uiState.value.copy(project = _uiState.value.project.copy(tracks = updatedTracks))
    }

    fun toggleTrackMute(trackId: String) {
        pushHistoryState()
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            if (track.trackId == trackId) track.copy(isMuted = !track.isMuted) else track
        }
        _uiState.value = _uiState.value.copy(project = _uiState.value.project.copy(tracks = updatedTracks))
    }
}
