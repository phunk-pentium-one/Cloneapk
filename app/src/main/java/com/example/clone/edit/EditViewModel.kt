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
import java.util.UUID

data class EditUiState(
    val project: VideoProject = VideoProject(title = "Proyek Baru"),
    val currentPositionMs: Long = 0,
    val isPlaying: Boolean = false,
    val selectedClipId: String? = null,
    val selectedTrackId: String? = null,
    val activeBottomSheet: BottomSheetType? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val activeFilterCategory: String = "Semua",
    val feedbackMessage: String? = null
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
    private var pendingUndoProject: VideoProject? = null

    val filterCategories = listOf("Semua", "Popular", "Retro", "Movie", "Mono")

    val availableFilters = listOf(
        FilterPreset("none", "Normal", "Popular"),
        FilterPreset("vivid", "Vivid", "Popular"),
        FilterPreset("warm", "Kehangatan", "Popular"),
        FilterPreset("cool", "Sejuk", "Popular"),
        FilterPreset("vintage", "Vintage", "Retro"),
        FilterPreset("retro_film", "Retro Film", "Retro"),
        FilterPreset("cinematic", "Cinematic", "Movie"),
        FilterPreset("cyberpunk", "Cyberpunk", "Movie"),
        FilterPreset("bw", "Hitam Putih", "Mono")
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
                    durationMs = durMs,
                    originalDurationMs = durMs,
                    isImage = !item.isVideo
                )
            )
            currentOffsetMs = endMs
        }

        val projectDuration = if (currentOffsetMs > 0) currentOffsetMs else 15000L
        val videoTrack = MediaTrack(type = TrackType.VIDEO, title = "Trek Video Utama", clips = videoClips)
        val tracks = listOf(
            videoTrack,
            MediaTrack(type = TrackType.AUDIO, title = "Musik Latar", clips = emptyList()),
            MediaTrack(type = TrackType.TEXT, title = "Teks & Subtitle", clips = emptyList())
        )

        undoStack.clear()
        redoStack.clear()
        pendingUndoProject = null

        _uiState.value = EditUiState(
            project = VideoProject(
                title = if (mediaList.isNotEmpty()) mediaList.first().name else "Proyek Impor Baru",
                durationMs = projectDuration,
                tracks = tracks
            ),
            selectedClipId = videoClips.firstOrNull()?.clipId,
            selectedTrackId = videoTrack.trackId,
            currentPositionMs = 0L
        )
    }

    private fun loadDefaultDemoProject() {
        val defaultClips = listOf(
            MediaClip(
                name = "Klip_Utama_01.mp4",
                mediaUri = "",
                startTimeMs = 0,
                endTimeMs = 6000,
                durationMs = 6000,
                originalDurationMs = 6000
            ),
            MediaClip(
                name = "Klip_Utama_02.mp4",
                mediaUri = "",
                startTimeMs = 6000,
                endTimeMs = 12000,
                durationMs = 6000,
                originalDurationMs = 6000
            )
        )
        val videoTrack = MediaTrack(type = TrackType.VIDEO, title = "Trek Video Utama", clips = defaultClips)
        val defaultTracks = listOf(
            videoTrack,
            MediaTrack(
                type = TrackType.AUDIO,
                title = "Musik Latar",
                clips = listOf(
                    MediaClip(
                        name = "Pop Energy Beat.mp3",
                        mediaUri = "",
                        startTimeMs = 0,
                        endTimeMs = 12000,
                        durationMs = 12000,
                        originalDurationMs = 12000,
                        volume = 0.8f
                    )
                )
            ),
            MediaTrack(
                type = TrackType.TEXT,
                title = "Teks & Subtitle",
                clips = listOf(
                    MediaClip(
                        name = "Judul Video",
                        textContent = "Tutorial Edit CapCut Pro",
                        mediaUri = "",
                        startTimeMs = 1000,
                        endTimeMs = 7000,
                        durationMs = 6000,
                        originalDurationMs = 6000
                    )
                )
            )
        )
        _uiState.value = EditUiState(
            project = VideoProject(
                title = "Video Kreatif Baru",
                durationMs = 12000,
                tracks = defaultTracks
            ),
            selectedClipId = defaultClips.firstOrNull()?.clipId,
            selectedTrackId = videoTrack.trackId
        )
    }

    private fun pushHistoryState() {
        undoStack.push(_uiState.value.project.copy())
        redoStack.clear()
        updateHistoryFlags()
    }

    fun beginContinuousEdit() {
        if (pendingUndoProject == null) {
            pendingUndoProject = _uiState.value.project.copy()
        }
    }

    fun commitContinuousEdit() {
        pendingUndoProject?.let { snapshot ->
            if (snapshot != _uiState.value.project) {
                undoStack.push(snapshot)
                redoStack.clear()
                updateHistoryFlags()
            }
            pendingUndoProject = null
        }
    }

    private fun updateHistoryFlags() {
        _uiState.value = _uiState.value.copy(
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty()
        )
    }

    fun undo() {
        pendingUndoProject = null
        if (undoStack.isEmpty()) return
        val current = _uiState.value.project
        redoStack.push(current)
        val previous = undoStack.pop()
        val validSelection = resolveValidSelection(previous, _uiState.value.selectedClipId)
        _uiState.value = _uiState.value.copy(
            project = previous,
            selectedClipId = validSelection.first,
            selectedTrackId = validSelection.second,
            currentPositionMs = _uiState.value.currentPositionMs.coerceIn(0L, previous.durationMs)
        )
        updateHistoryFlags()
    }

    fun redo() {
        pendingUndoProject = null
        if (redoStack.isEmpty()) return
        val current = _uiState.value.project
        undoStack.push(current)
        val next = redoStack.pop()
        val validSelection = resolveValidSelection(next, _uiState.value.selectedClipId)
        _uiState.value = _uiState.value.copy(
            project = next,
            selectedClipId = validSelection.first,
            selectedTrackId = validSelection.second,
            currentPositionMs = _uiState.value.currentPositionMs.coerceIn(0L, next.durationMs)
        )
        updateHistoryFlags()
    }

    private fun resolveValidSelection(project: VideoProject, currentClipId: String?): Pair<String?, String?> {
        if (currentClipId != null) {
            project.tracks.forEach { track ->
                if (track.clips.any { it.clipId == currentClipId }) {
                    return currentClipId to track.trackId
                }
            }
        }
        val firstTrack = project.tracks.firstOrNull { it.type == TrackType.VIDEO && it.clips.isNotEmpty() }
            ?: project.tracks.firstOrNull { it.clips.isNotEmpty() }
        return firstTrack?.clips?.firstOrNull()?.clipId to firstTrack?.trackId
    }

    fun togglePlayPause() {
        _uiState.value = _uiState.value.copy(isPlaying = !_uiState.value.isPlaying)
    }

    fun setPlaying(playing: Boolean) {
        if (_uiState.value.isPlaying != playing) {
            _uiState.value = _uiState.value.copy(isPlaying = playing)
        }
    }

    fun seekTo(positionMs: Long) {
        val bounded = positionMs.coerceIn(0L, _uiState.value.project.durationMs.coerceAtLeast(1L))
        _uiState.value = _uiState.value.copy(currentPositionMs = bounded)
    }

    fun selectClip(clipId: String?, trackId: String?) {
        _uiState.value = _uiState.value.copy(selectedClipId = clipId, selectedTrackId = trackId)
    }

    fun ensureClipSelected(): MediaClip? {
        val current = getSelectedClip()
        if (current != null) return current

        val pos = _uiState.value.currentPositionMs
        val videoTrack = _uiState.value.project.tracks.firstOrNull { it.type == TrackType.VIDEO }
        val fallbackClip = videoTrack?.clips?.firstOrNull { pos in it.startTimeMs..it.endTimeMs }
            ?: videoTrack?.clips?.firstOrNull()

        if (fallbackClip != null && videoTrack != null) {
            _uiState.value = _uiState.value.copy(
                selectedClipId = fallbackClip.clipId,
                selectedTrackId = videoTrack.trackId
            )
        }
        return fallbackClip
    }

    fun getSelectedClip(): MediaClip? {
        val clipId = _uiState.value.selectedClipId ?: return null
        return _uiState.value.project.tracks
            .flatMap { it.clips }
            .firstOrNull { it.clipId == clipId }
    }

    fun getSelectedTrackType(): TrackType? {
        val clipId = _uiState.value.selectedClipId ?: return null
        return _uiState.value.project.tracks
            .firstOrNull { track -> track.clips.any { it.clipId == clipId } }
            ?.type
    }

    fun openBottomSheet(sheetType: BottomSheetType?) {
        if (sheetType in listOf(
                BottomSheetType.SPEED,
                BottomSheetType.VOLUME,
                BottomSheetType.FILTERS,
                BottomSheetType.ADJUSTMENTS
            )
        ) {
            val clip = ensureClipSelected()
            if (clip == null) {
                showFeedback("Tambahkan atau pilih klip terlebih dahulu")
                return
            }
        }
        _uiState.value = _uiState.value.copy(activeBottomSheet = sheetType)
    }

    fun setFilterCategory(category: String) {
        _uiState.value = _uiState.value.copy(activeFilterCategory = category)
    }

    fun showFeedback(message: String) {
        _uiState.value = _uiState.value.copy(feedbackMessage = message)
    }

    fun clearFeedbackMessage() {
        _uiState.value = _uiState.value.copy(feedbackMessage = null)
    }

    private fun recalculateProjectDuration(tracks: List<MediaTrack>): Long {
        val maxEnd = tracks.flatMap { it.clips }.maxOfOrNull { it.endTimeMs } ?: 0L
        return maxEnd.coerceAtLeast(3000L)
    }

    fun splitSelectedClip() {
        val pos = _uiState.value.currentPositionMs
        val targetClip = getSelectedClip()?.takeIf { pos > it.startTimeMs + 100 && pos < it.endTimeMs - 100 }
            ?: _uiState.value.project.tracks
                .firstOrNull { it.type == TrackType.VIDEO }
                ?.clips
                ?.firstOrNull { pos > it.startTimeMs + 100 && pos < it.endTimeMs - 100 }

        if (targetClip == null) {
            showFeedback("Geser playhead ke bagian tengah klip untuk membagi")
            return
        }

        pushHistoryState()
        var newSelectedId: String? = null
        var newTrackId: String? = null

        val updatedTracks = _uiState.value.project.tracks.map { track ->
            val updatedClips = mutableListOf<MediaClip>()
            track.clips.forEach { clip ->
                if (clip.clipId == targetClip.clipId) {
                    val firstDuration = pos - clip.startTimeMs
                    val secondDuration = clip.endTimeMs - pos
                    val firstOriginal = (firstDuration * clip.speed).toLong().coerceAtLeast(100L)
                    val secondOriginal = (clip.originalDurationMs - firstOriginal).coerceAtLeast(100L)

                    val firstHalf = clip.copy(
                        clipId = UUID.randomUUID().toString(),
                        endTimeMs = pos,
                        durationMs = firstDuration,
                        originalDurationMs = firstOriginal
                    )
                    val secondHalf = clip.copy(
                        clipId = UUID.randomUUID().toString(),
                        startTimeMs = pos,
                        endTimeMs = clip.endTimeMs,
                        durationMs = secondDuration,
                        originalDurationMs = secondOriginal,
                        startOffsetMs = clip.startOffsetMs + firstOriginal
                    )
                    updatedClips.add(firstHalf)
                    updatedClips.add(secondHalf)
                    newSelectedId = secondHalf.clipId
                    newTrackId = track.trackId
                } else {
                    updatedClips.add(clip)
                }
            }
            track.copy(clips = updatedClips)
        }

        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(tracks = updatedTracks),
            selectedClipId = newSelectedId,
            selectedTrackId = newTrackId,
            feedbackMessage = "Klip berhasil dibagi"
        )
    }

    fun deleteSelectedClip() {
        val clipId = _uiState.value.selectedClipId
        if (clipId == null) {
            showFeedback("Pilih klip di timeline terlebih dahulu untuk dihapus")
            return
        }

        pushHistoryState()
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            val filtered = track.clips.filterNot { it.clipId == clipId }
            if (track.type == TrackType.VIDEO) {
                var cursor = 0L
                val compacted = filtered.map { clip ->
                    val shifted = clip.copy(
                        startTimeMs = cursor,
                        endTimeMs = cursor + clip.durationMs
                    )
                    cursor = shifted.endTimeMs
                    shifted
                }
                track.copy(clips = compacted)
            } else {
                track.copy(clips = filtered)
            }
        }

        val newDuration = recalculateProjectDuration(updatedTracks)
        val nextVideoTrack = updatedTracks.firstOrNull { it.type == TrackType.VIDEO }
        val nextClip = nextVideoTrack?.clips?.firstOrNull()

        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(
                tracks = updatedTracks,
                durationMs = newDuration
            ),
            currentPositionMs = _uiState.value.currentPositionMs.coerceIn(0L, newDuration),
            selectedClipId = nextClip?.clipId,
            selectedTrackId = nextVideoTrack?.trackId,
            activeBottomSheet = null,
            feedbackMessage = "Klip dihapus"
        )
    }

    fun updateSelectedClipSpeed(speed: Float, continuous: Boolean = false) {
        val clipId = _uiState.value.selectedClipId ?: return
        val clampedSpeed = speed.coerceIn(0.2f, 4.0f)
        if (continuous) beginContinuousEdit() else pushHistoryState()

        val updatedTracks = _uiState.value.project.tracks.map { track ->
            var shiftDelta = 0L
            val updatedClips = track.clips.map { clip ->
                if (clip.clipId == clipId) {
                    val baseDur = clip.originalDurationMs.coerceAtLeast(200L)
                    val newDuration = (baseDur / clampedSpeed).toLong().coerceAtLeast(200L)
                    shiftDelta = newDuration - clip.durationMs
                    clip.copy(
                        speed = clampedSpeed,
                        durationMs = newDuration,
                        endTimeMs = clip.startTimeMs + newDuration
                    )
                } else if (shiftDelta != 0L && track.type == TrackType.VIDEO) {
                    clip.copy(
                        startTimeMs = (clip.startTimeMs + shiftDelta).coerceAtLeast(0L),
                        endTimeMs = (clip.endTimeMs + shiftDelta).coerceAtLeast(0L)
                    )
                } else {
                    clip
                }
            }
            track.copy(clips = updatedClips)
        }

        val newDuration = recalculateProjectDuration(updatedTracks)
        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(
                tracks = updatedTracks,
                durationMs = newDuration
            ),
            currentPositionMs = _uiState.value.currentPositionMs.coerceIn(0L, newDuration)
        )
    }

    fun updateSelectedClipVolume(volume: Float, continuous: Boolean = false) {
        val clipId = _uiState.value.selectedClipId ?: return
        val clampedVol = volume.coerceIn(0f, 2f)
        if (continuous) beginContinuousEdit() else pushHistoryState()

        val updatedTracks = _uiState.value.project.tracks.map { track ->
            val updatedClips = track.clips.map { clip ->
                if (clip.clipId == clipId) clip.copy(volume = clampedVol) else clip
            }
            track.copy(clips = updatedClips)
        }
        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(tracks = updatedTracks)
        )
    }

    fun applyFilterToSelectedClip(filter: FilterPreset, continuous: Boolean = false) {
        val clipId = _uiState.value.selectedClipId ?: return
        if (continuous) beginContinuousEdit() else pushHistoryState()

        val updatedTracks = _uiState.value.project.tracks.map { track ->
            val updatedClips = track.clips.map { clip ->
                if (clip.clipId == clipId) clip.copy(selectedFilter = filter) else clip
            }
            track.copy(clips = updatedClips)
        }
        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(tracks = updatedTracks)
        )
    }

    fun updateColorAdjustments(adjustments: ColorAdjustments, continuous: Boolean = false) {
        val clipId = _uiState.value.selectedClipId ?: return
        if (continuous) beginContinuousEdit() else pushHistoryState()

        val updatedTracks = _uiState.value.project.tracks.map { track ->
            val updatedClips = track.clips.map { clip ->
                if (clip.clipId == clipId) clip.copy(colorAdjustments = adjustments) else clip
            }
            track.copy(clips = updatedClips)
        }
        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(tracks = updatedTracks)
        )
    }

    fun resetColorAdjustments() {
        updateColorAdjustments(ColorAdjustments(), continuous = false)
        showFeedback("Penyesuaian warna direset")
    }

    fun changeAspectRatio(ratio: String) {
        pushHistoryState()
        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(aspectRatio = ratio)
        )
    }

    fun changeCanvasBackground(canvasBackground: CanvasBackground) {
        pushHistoryState()
        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(canvasBackground = canvasBackground)
        )
    }

    fun addTextOverlay(text: String, style: TextStyle = TextStyle()) {
        pushHistoryState()
        val startMs = _uiState.value.currentPositionMs
        val projDuration = _uiState.value.project.durationMs.coerceAtLeast(4000L)
        val endMs = (startMs + 4000L).coerceAtMost(projDuration)
        val actualStart = if (endMs - startMs < 1000L) (projDuration - 4000L).coerceAtLeast(0L) else startMs
        val duration = (endMs - actualStart).coerceAtLeast(1000L)

        val newClip = MediaClip(
            name = text,
            textContent = text,
            textStyle = style,
            mediaUri = "",
            startTimeMs = actualStart,
            endTimeMs = actualStart + duration,
            durationMs = duration,
            originalDurationMs = duration
        )
        var textTrackId: String? = null
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            if (track.type == TrackType.TEXT) {
                textTrackId = track.trackId
                track.copy(clips = track.clips + newClip)
            } else {
                track
            }
        }
        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(tracks = updatedTracks),
            selectedClipId = newClip.clipId,
            selectedTrackId = textTrackId,
            feedbackMessage = "Teks ditambahkan"
        )
    }

    fun updateTextOverlay(clipId: String, text: String, style: TextStyle) {
        pushHistoryState()
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            if (track.type == TrackType.TEXT) {
                track.copy(
                    clips = track.clips.map { clip ->
                        if (clip.clipId == clipId) {
                            clip.copy(name = text, textContent = text, textStyle = style)
                        } else {
                            clip
                        }
                    }
                )
            } else {
                track
            }
        }
        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(tracks = updatedTracks),
            feedbackMessage = "Teks diperbarui"
        )
    }

    fun updateTextPosition(clipId: String, normX: Float, normY: Float, continuous: Boolean = true) {
        if (continuous) beginContinuousEdit() else pushHistoryState()
        val clampedX = normX.coerceIn(0.1f, 0.9f)
        val clampedY = normY.coerceIn(0.1f, 0.9f)
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            if (track.type == TrackType.TEXT) {
                track.copy(
                    clips = track.clips.map { clip ->
                        if (clip.clipId == clipId) {
                            clip.copy(textStyle = clip.textStyle.copy(positionX = clampedX, positionY = clampedY))
                        } else {
                            clip
                        }
                    }
                )
            } else {
                track
            }
        }
        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(tracks = updatedTracks)
        )
    }

    fun addAudioTrack(audioName: String, mediaUri: String = "", durationMs: Long = 10000L) {
        pushHistoryState()
        val projDuration = _uiState.value.project.durationMs.coerceAtLeast(3000L)
        val startMs = _uiState.value.currentPositionMs.coerceIn(0L, (projDuration - 1000L).coerceAtLeast(0L))
        val endMs = (startMs + durationMs).coerceAtMost(projDuration)
        val actualDur = (endMs - startMs).coerceAtLeast(1000L)

        val newClip = MediaClip(
            name = audioName,
            mediaUri = mediaUri,
            startTimeMs = startMs,
            endTimeMs = startMs + actualDur,
            durationMs = actualDur,
            originalDurationMs = actualDur,
            volume = 1.0f
        )
        var audioTrackId: String? = null
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            if (track.type == TrackType.AUDIO) {
                audioTrackId = track.trackId
                track.copy(clips = track.clips + newClip)
            } else {
                track
            }
        }
        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(tracks = updatedTracks),
            selectedClipId = newClip.clipId,
            selectedTrackId = audioTrackId,
            feedbackMessage = "Musik \"$audioName\" ditambahkan"
        )
    }

    fun updateAudioClipUri(clipId: String, mediaUri: String) {
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            if (track.type == TrackType.AUDIO) {
                track.copy(
                    clips = track.clips.map { clip ->
                        if (clip.clipId == clipId && clip.mediaUri.isEmpty()) {
                            clip.copy(mediaUri = mediaUri)
                        } else clip
                    }
                )
            } else track
        }
        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(tracks = updatedTracks)
        )
    }

    fun toggleTrackMute(trackId: String) {
        pushHistoryState()
        val updatedTracks = _uiState.value.project.tracks.map { track ->
            if (track.trackId == trackId) track.copy(isMuted = !track.isMuted) else track
        }
        _uiState.value = _uiState.value.copy(
            project = _uiState.value.project.copy(tracks = updatedTracks)
        )
    }
}
