package com.example.clone.model

import java.util.UUID

enum class TrackType {
    VIDEO,
    AUDIO,
    TEXT,
    STICKER,
    EFFECT
}

data class MediaClip(
    val clipId: String = UUID.randomUUID().toString(),
    val name: String,
    val mediaUri: String,
    val startTimeMs: Long = 0,
    val endTimeMs: Long = 5000,
    val durationMs: Long = 5000,
    val startOffsetMs: Long = 0,
    val volume: Float = 1.0f,
    val speed: Float = 1.0f,
    val filterName: String = "Normal",
    val textContent: String = ""
)

data class MediaTrack(
    val trackId: String = UUID.randomUUID().toString(),
    val type: TrackType,
    val title: String,
    val clips: List<MediaClip> = emptyList(),
    val isMuted: Boolean = false,
    val isLocked: Boolean = false
)

data class VideoProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val durationMs: Long = 15000,
    val aspectRatio: String = "9:16",
    val createdTimestamp: Long = System.currentTimeMillis(),
    val lastModifiedTimestamp: Long = System.currentTimeMillis(),
    val thumbnailUri: String = "",
    val resolution: String = "1080p",
    val fps: Int = 30,
    val tracks: List<MediaTrack> = listOf(
        MediaTrack(type = TrackType.VIDEO, title = "Main Video"),
        MediaTrack(type = TrackType.AUDIO, title = "Audio Track"),
        MediaTrack(type = TrackType.TEXT, title = "Text Overlay")
    )
)

data class MediaItem(
    val id: String = UUID.randomUUID().toString(),
    val uri: String,
    val name: String,
    val durationFormatted: String = "00:15",
    val durationMs: Long = 15000,
    val isVideo: Boolean = true,
    val category: String = "Videos",
    val thumbnailResId: Int? = null
)

data class TemplateItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val author: String,
    val category: String,
    val usageCount: String,
    val durationFormatted: String,
    val aspectRatio: String = "9:16"
)

enum class ExportResolution(val label: String, val width: Int, val height: Int) {
    RES_720P("720p", 720, 1280),
    RES_1080P("1080p", 1080, 1920),
    RES_4K("2K/4K", 2160, 3840)
}

enum class ExportFps(val label: String, val fps: Int) {
    FPS_24("24 fps", 24),
    FPS_30("30 fps", 30),
    FPS_60("60 fps", 60)
}

data class ExportConfig(
    val resolution: ExportResolution = ExportResolution.RES_1080P,
    val fps: ExportFps = ExportFps.FPS_30,
    val format: String = "MP4",
    val estimatedSizeMb: Float = 45.2f
)
