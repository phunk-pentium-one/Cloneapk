package com.example.clone.model

import java.util.UUID

enum class TrackType {
    VIDEO,
    AUDIO,
    TEXT,
    STICKER,
    EFFECT,
    PIP // Picture in Picture
}

data class ColorAdjustments(
    val brightness: Float = 0f, // -100 to 100
    val contrast: Float = 0f,   // -100 to 100
    val saturation: Float = 0f, // -100 to 100
    val exposure: Float = 0f,   // -100 to 100
    val sharpen: Float = 0f,    // 0 to 100
    val vignette: Float = 0f    // 0 to 100
)

data class FilterPreset(
    val id: String,
    val name: String,
    val category: String = "Popular",
    val intensity: Float = 1.0f
)

data class TransitionPreset(
    val id: String,
    val name: String,
    val durationMs: Long = 1000,
    val iconName: String = "Fade"
)

data class TextStyle(
    val fontName: String = "Roboto",
    val fontSizeSp: Int = 20,
    val textColorHex: String = "#FFFFFF",
    val backgroundColorHex: String? = null,
    val isBold: Boolean = true,
    val animationType: String = "Fade In",
    val positionX: Float = 0.5f,
    val positionY: Float = 0.8f
)

data class CanvasBackground(
    val type: String = "SOLID_COLOR", // BLUR, SOLID_COLOR, PATTERN
    val colorHex: String = "#000000",
    val blurRadius: Int = 15
)

data class MediaClip(
    val clipId: String = UUID.randomUUID().toString(),
    val name: String,
    val mediaUri: String,
    val startTimeMs: Long = 0,
    val endTimeMs: Long = 5000,
    val durationMs: Long = 5000,
    val originalDurationMs: Long = durationMs,
    val startOffsetMs: Long = 0,
    val isImage: Boolean = false,
    val volume: Float = 1.0f,
    val speed: Float = 1.0f,
    val selectedFilter: FilterPreset = FilterPreset("none", "Normal"),
    val colorAdjustments: ColorAdjustments = ColorAdjustments(),
    val textContent: String = "",
    val textStyle: TextStyle = TextStyle(),
    val transitionIn: TransitionPreset? = null,
    val transitionOut: TransitionPreset? = null,
    val isFlippedHorizontal: Boolean = false,
    val rotationDegrees: Int = 0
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
    val canvasBackground: CanvasBackground = CanvasBackground(),
    val tracks: List<MediaTrack> = listOf(
        MediaTrack(type = TrackType.VIDEO, title = "Main Video Track"),
        MediaTrack(type = TrackType.AUDIO, title = "Audio Track"),
        MediaTrack(type = TrackType.TEXT, title = "Text Overlay Track")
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
    val folderName: String = "Kamera"
)

data class TemplateItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val author: String,
    val category: String,
    val usageCount: String,
    val durationFormatted: String,
    val aspectRatio: String = "9:16",
    val clipSlotsCount: Int = 3,
    val musicName: String = "Popular Audio Beat"
)

enum class ExportResolution(val label: String, val width: Int, val height: Int) {
    RES_480P("480p", 480, 854),
    RES_720P("720p", 720, 1280),
    RES_1080P("1080p", 1080, 1920),
    RES_4K("2K/4K", 2160, 3840)
}

enum class ExportFps(val label: String, val fps: Int) {
    FPS_24("24 fps", 24),
    FPS_30("30 fps", 30),
    FPS_60("60 fps", 60)
}

enum class ExportBitrate(val label: String, val multiplier: Float) {
    LOW("Rendah", 0.7f),
    MEDIUM("Standar", 1.0f),
    HIGH("Tinggi (HQ)", 1.5f)
}

data class ExportConfig(
    val resolution: ExportResolution = ExportResolution.RES_1080P,
    val fps: ExportFps = ExportFps.FPS_30,
    val bitrate: ExportBitrate = ExportBitrate.MEDIUM,
    val format: String = "MP4",
    val estimatedSizeMb: Float = 45.2f
)
