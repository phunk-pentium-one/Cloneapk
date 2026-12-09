package com.example.clone.edit

import android.content.Context
import android.content.Intent
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.SurfaceTexture
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.view.Surface
import android.view.TextureView
import android.view.View
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import com.example.clone.model.CanvasBackground
import com.example.clone.model.ColorAdjustments
import com.example.clone.model.MediaClip
import com.example.clone.model.TextStyle
import com.example.clone.model.TrackType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.media3.common.MediaItem as Media3Item

data class EditorTool(
    val id: BottomSheetType,
    val title: String,
    val icon: ImageVector
)

private enum class AdjustmentParam(val label: String, val range: ClosedFloatingPointRange<Float>) {
    BRIGHTNESS("Kecerahan", -100f..100f),
    CONTRAST("Kontras", -100f..100f),
    SATURATION("Saturasi", -100f..100f),
    EXPOSURE("Eksposur", -100f..100f),
    SHARPEN("Pertajam", 0f..100f),
    VIGNETTE("Vinyet", 0f..100f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(
    onBackClick: () -> Unit = {},
    onExportClick: () -> Unit = {},
    viewModel: EditViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()

    // Text Editor Dialog State (supports both Add & Edit)
    var showTextDialog by remember { mutableStateOf(false) }
    var editingTextClipId by remember { mutableStateOf<String?>(null) }
    var textInput by remember { mutableStateOf("") }
    var selectedTextColor by remember { mutableStateOf("#FFFFFF") }
    var selectedTextBgColor by remember { mutableStateOf<String?>(null) }
    var selectedFontSizeSp by remember { mutableStateOf(20) }
    var selectedTextBold by remember { mutableStateOf(true) }

    // Adjustment sub-tab state
    var selectedAdjustmentParam by remember { mutableStateOf(AdjustmentParam.BRIGHTNESS) }

    LaunchedEffect(Unit) {
        viewModel.checkAndLoadImportedMedia()
    }

    // Hydrate any preset audio clips with real synthesized WAV URIs
    LaunchedEffect(uiState.project.tracks) {
        val audioClips = uiState.project.tracks
            .firstOrNull { it.type == TrackType.AUDIO }
            ?.clips.orEmpty()
        audioClips.filter { it.mediaUri.isEmpty() }.forEach { clip ->
            val generatedUri = withContext(Dispatchers.IO) {
                PresetAudioGenerator.ensurePresetAudioUri(context, clip.name)
            }
            viewModel.updateAudioClipUri(clip.clipId, generatedUri)
        }
    }

    // Auto-dismiss non-blocking feedback pill
    LaunchedEffect(uiState.feedbackMessage) {
        if (uiState.feedbackMessage != null) {
            delay(1800L)
            viewModel.clearFeedbackMessage()
        }
    }

    // System Audio Picker for "Musik"
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            val (name, durationMs) = queryAudioMetadata(context, uri)
            viewModel.addAudioTrack(
                audioName = name,
                mediaUri = uri.toString(),
                durationMs = durationMs.coerceAtLeast(3000L)
            )
            viewModel.openBottomSheet(null)
        }
    }

    val videoTrack = uiState.project.tracks.firstOrNull { it.type == TrackType.VIDEO }
    val audioTrack = uiState.project.tracks.firstOrNull { it.type == TrackType.AUDIO }
    val textTrack = uiState.project.tracks.firstOrNull { it.type == TrackType.TEXT }

    val activeVideoClip = videoTrack?.clips?.firstOrNull {
        uiState.currentPositionMs >= it.startTimeMs && uiState.currentPositionMs < it.endTimeMs
    } ?: videoTrack?.clips?.lastOrNull()?.takeIf { uiState.currentPositionMs >= it.endTimeMs }
    ?: videoTrack?.clips?.firstOrNull()

    val activeAudioClip = audioTrack?.clips?.firstOrNull {
        uiState.currentPositionMs >= it.startTimeMs && uiState.currentPositionMs < it.endTimeMs
    }

    val selectedClip = remember(uiState.project, uiState.selectedClipId) {
        uiState.project.tracks.flatMap { it.clips }.firstOrNull { it.clipId == uiState.selectedClipId }
    } ?: activeVideoClip

    val isActiveVideoImage = remember(activeVideoClip?.clipId, activeVideoClip?.mediaUri, activeVideoClip?.isImage) {
        activeVideoClip != null && isMediaImage(context, activeVideoClip)
    }
    val hasPlayableVideo = activeVideoClip != null && activeVideoClip.mediaUri.isNotEmpty() && !isActiveVideoImage

    // Unified Timeline Playback Timer for Images & Demo Clips (when ExoPlayer isn't driving time)
    LaunchedEffect(uiState.isPlaying, hasPlayableVideo, activeVideoClip?.clipId, activeVideoClip?.speed) {
        if (uiState.isPlaying && !hasPlayableVideo) {
            var lastTick = System.currentTimeMillis()
            while (isActive) {
                delay(33L)
                val now = System.currentTimeMillis()
                val elapsed = (now - lastTick).coerceAtLeast(16L)
                lastTick = now
                val speed = activeVideoClip?.speed ?: 1.0f
                val totalDur = uiState.project.durationMs.coerceAtLeast(1000L)
                val nextPos = uiState.currentPositionMs + (elapsed * speed).toLong()
                if (nextPos >= totalDur) {
                    viewModel.seekTo(0L)
                } else {
                    viewModel.seekTo(nextPos)
                }
            }
        }
    }

    // Background Music Audio Player synced to Timeline
    AudioTrackPlayerEffect(
        audioClip = activeAudioClip,
        isTrackMuted = audioTrack?.isMuted == true,
        isPlaying = uiState.isPlaying,
        currentPositionMs = uiState.currentPositionMs
    )

    val tools = listOf(
        EditorTool(BottomSheetType.SPLIT, "Bagi", Icons.Default.ContentCut),
        EditorTool(BottomSheetType.SPEED, "Kecepatan", Icons.Default.Speed),
        EditorTool(BottomSheetType.VOLUME, "Volume", Icons.AutoMirrored.Filled.VolumeUp),
        EditorTool(BottomSheetType.FILTERS, "Filter", Icons.Default.ColorLens),
        EditorTool(BottomSheetType.ADJUSTMENTS, "Penyesuaian", Icons.Default.Tune),
        EditorTool(BottomSheetType.TEXT_EDITOR, "Teks", Icons.Default.TextFields),
        EditorTool(BottomSheetType.AUDIO_PICKER, "Musik", Icons.Default.MusicNote),
        EditorTool(BottomSheetType.CANVAS_RATIO, "Rasio", Icons.Default.AspectRatio),
        EditorTool(BottomSheetType.EFFECTS, "Hapus", Icons.Default.Delete)
    )

    fun openTextEditorFor(existingClip: MediaClip?) {
        if (existingClip != null) {
            editingTextClipId = existingClip.clipId
            textInput = existingClip.textContent
            selectedTextColor = existingClip.textStyle.textColorHex
            selectedTextBgColor = existingClip.textStyle.backgroundColorHex
            selectedFontSizeSp = existingClip.textStyle.fontSizeSp
            selectedTextBold = existingClip.textStyle.isBold
        } else {
            editingTextClipId = null
            textInput = ""
            selectedTextColor = "#FFFFFF"
            selectedTextBgColor = null
            selectedFontSizeSp = 20
            selectedTextBold = true
        }
        showTextDialog = true
    }

    // Text Editor Dialog (Add or Edit)
    if (showTextDialog) {
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            title = {
                Text(
                    text = if (editingTextClipId != null) "Edit Teks Overlay" else "Tambah Teks Overlay",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        label = { Text("Tulis teks di sini...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = false,
                        maxLines = 3
                    )

                    Text("Warna Teks:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("#FFFFFF", "#000000", "#FF3B30", "#34C759", "#007AFF", "#FFCC00", "#AF52DE").forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(parseColorSafe(hex, Color.White))
                                    .border(
                                        width = if (selectedTextColor == hex) 2.5.dp else 1.dp,
                                        color = if (selectedTextColor == hex) MaterialTheme.colorScheme.primary else Color.Gray,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedTextColor = hex }
                            )
                        }
                    }

                    Text("Latar Belakang Teks:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.Transparent)
                                .border(
                                    width = if (selectedTextBgColor == null) 2.5.dp else 1.dp,
                                    color = if (selectedTextBgColor == null) MaterialTheme.colorScheme.primary else Color.Gray,
                                    shape = CircleShape
                                )
                                .clickable { selectedTextBgColor = null },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Block, contentDescription = "Tanpa Latar", modifier = Modifier.size(16.dp))
                        }
                        listOf("#000000", "#FFFFFF", "#FF3B30", "#FFCC00", "#007AFF").forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(parseColorSafe(hex, Color.Black))
                                    .border(
                                        width = if (selectedTextBgColor == hex) 2.5.dp else 1.dp,
                                        color = if (selectedTextBgColor == hex) MaterialTheme.colorScheme.primary else Color.Gray,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedTextBgColor = hex }
                            )
                        }
                    }

                    Column {
                        Text("Ukuran Huruf: ${selectedFontSizeSp}sp", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Slider(
                            value = selectedFontSizeSp.toFloat(),
                            onValueChange = { selectedFontSizeSp = it.roundToInt() },
                            valueRange = 12f..42f
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Teks Tebal (Bold)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Switch(
                            checked = selectedTextBold,
                            onCheckedChange = { selectedTextBold = it }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            val existingId = editingTextClipId
                            val existingStyle = if (existingId != null) {
                                textTrack?.clips?.firstOrNull { it.clipId == existingId }?.textStyle ?: TextStyle()
                            } else {
                                TextStyle()
                            }
                            val style = existingStyle.copy(
                                fontSizeSp = selectedFontSizeSp,
                                textColorHex = selectedTextColor,
                                backgroundColorHex = selectedTextBgColor,
                                isBold = selectedTextBold
                            )
                            if (existingId != null) {
                                viewModel.updateTextOverlay(existingId, textInput.trim(), style)
                            } else {
                                viewModel.addTextOverlay(textInput.trim(), style)
                            }
                        }
                        showTextDialog = false
                    }
                ) {
                    Text(if (editingTextClipId != null) "Simpan" else "Tambah Teks")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editingTextClipId != null) {
                        TextButton(
                            onClick = {
                                val id = editingTextClipId
                                showTextDialog = false
                                if (id != null && textTrack != null) {
                                    viewModel.selectClip(id, textTrack.trackId)
                                    viewModel.deleteSelectedClip()
                                }
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Hapus")
                        }
                    }
                    TextButton(onClick = { showTextDialog = false }) {
                        Text("Batal")
                    }
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable {
                                viewModel.openBottomSheet(BottomSheetType.CANVAS_RATIO)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.AspectRatio, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = uiState.project.aspectRatio,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.undo() },
                        enabled = uiState.canUndo
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        onClick = { viewModel.redo() },
                        enabled = uiState.canRedo
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                    }
                    Button(
                        onClick = onExportClick,
                        modifier = Modifier.padding(end = 8.dp),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text("Ekspor", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color.Black)
        ) {
            // Player Preview Area
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF1C1C1E)),
                contentAlignment = Alignment.Center
            ) {
                val targetRatio = when (uiState.project.aspectRatio) {
                    "9:16" -> 9f / 16f
                    "16:9" -> 16f / 9f
                    "1:1" -> 1f
                    "4:5" -> 4f / 5f
                    else -> 2.35f
                }
                val containerRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 1f
                val frameModifier = if (containerRatio > targetRatio) {
                    Modifier.fillMaxHeight(0.92f).aspectRatio(targetRatio)
                } else {
                    Modifier.fillMaxWidth(0.92f).aspectRatio(targetRatio)
                }

                val canvasBgColor = parseColorSafe(uiState.project.canvasBackground.colorHex, Color.Black)
                val combinedAndroidMatrix = remember(
                    activeVideoClip?.selectedFilter,
                    activeVideoClip?.colorAdjustments
                ) {
                    EditorEffectsHelper.buildCombinedColorMatrix(
                        filter = activeVideoClip?.selectedFilter ?: com.example.clone.model.FilterPreset("none", "Normal"),
                        adjustments = activeVideoClip?.colorAdjustments ?: ColorAdjustments()
                    )
                }

                BoxWithConstraints(
                    modifier = frameModifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(canvasBgColor)
                        .border(1.dp, Color.Gray.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .clickable { viewModel.togglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    val previewWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
                    val previewHeightPx = with(LocalDensity.current) { maxHeight.toPx() }

                    if (activeVideoClip != null && activeVideoClip.mediaUri.isNotEmpty()) {
                        VideoPlayerPreview(
                            clip = activeVideoClip,
                            isImage = isActiveVideoImage,
                            isPlaying = uiState.isPlaying,
                            isTrackMuted = videoTrack?.isMuted == true,
                            currentTimelinePosMs = uiState.currentPositionMs,
                            colorMatrix = combinedAndroidMatrix,
                            onTimelinePositionTick = { newTimelinePos ->
                                if (newTimelinePos >= activeVideoClip.endTimeMs) {
                                    val nextClip = videoTrack?.clips?.firstOrNull {
                                        it.startTimeMs >= activeVideoClip.endTimeMs
                                    }
                                    if (nextClip != null) {
                                        viewModel.seekTo(nextClip.startTimeMs)
                                    } else {
                                        viewModel.seekTo(0L)
                                    }
                                } else {
                                    viewModel.seekTo(newTimelinePos)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        // Visual Demo Clip Preview (reflects filter + color adjustments too!)
                        val demoComposeMatrix = remember(combinedAndroidMatrix) {
                            ColorMatrix(combinedAndroidMatrix.array)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF2E3B55), Color(0xFF4A6FA5), Color(0xFF1F2A40))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            // Tinted layer to preview color filters/adjustments on demo clips
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Movie,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = activeVideoClip?.name ?: uiState.project.title,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                    if (activeVideoClip != null) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Filter: ${activeVideoClip.selectedFilter.name} • ${"%.1f".format(activeVideoClip.speed)}x",
                                            color = Color.White.copy(alpha = 0.75f),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                            // Apply simple tint visualization when filter/adjustments active on demo
                            val filterTint = demoPreviewTintOverlay(activeVideoClip, demoComposeMatrix)
                            if (filterTint != Color.Transparent) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(filterTint)
                                )
                            }
                        }
                    }

                    // Vignette Overlay (0..100)
                    val vignetteStrength = (activeVideoClip?.colorAdjustments?.vignette ?: 0f) / 100f
                    if (vignetteStrength > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = (vignetteStrength * 0.85f).coerceIn(0f, 0.9f))
                                        )
                                    )
                                )
                        )
                    }

                    // Active Text Overlays Layer (Draggable & Tappable!)
                    val activeTextClips = textTrack?.clips?.filter {
                        uiState.currentPositionMs in it.startTimeMs..it.endTimeMs
                    }.orEmpty()

                    activeTextClips.forEach { textClip ->
                        val isTextSelected = uiState.selectedClipId == textClip.clipId
                        val textColor = parseColorSafe(textClip.textStyle.textColorHex, Color.White)
                        val bgColor = textClip.textStyle.backgroundColorHex?.let {
                            parseColorSafe(it, Color.Black.copy(alpha = 0.6f)).copy(alpha = 0.75f)
                        } ?: Color.Transparent

                        val latestClip by rememberUpdatedState(textClip)
                        val latestWidth by rememberUpdatedState(previewWidthPx)
                        val latestHeight by rememberUpdatedState(previewHeightPx)

                        val posX = (textClip.textStyle.positionX * previewWidthPx)
                        val posY = (textClip.textStyle.positionY * previewHeightPx)

                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset {
                                    IntOffset(
                                        x = (posX - 60f).roundToInt(),
                                        y = (posY - 24f).roundToInt()
                                    )
                                }
                                .clip(RoundedCornerShape(6.dp))
                                .background(bgColor)
                                .then(
                                    if (isTextSelected) {
                                        Modifier.border(1.5.dp, Color.Yellow, RoundedCornerShape(6.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .pointerInput(textClip.clipId) {
                                    detectDragGestures(
                                        onDragStart = {
                                            viewModel.beginContinuousEdit()
                                            if (textTrack != null) {
                                                viewModel.selectClip(latestClip.clipId, textTrack.trackId)
                                            }
                                        },
                                        onDragEnd = { viewModel.commitContinuousEdit() },
                                        onDragCancel = { viewModel.commitContinuousEdit() },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val w = latestWidth.coerceAtLeast(1f)
                                            val h = latestHeight.coerceAtLeast(1f)
                                            val newNormX = (latestClip.textStyle.positionX + (dragAmount.x / w)).coerceIn(0.1f, 0.9f)
                                            val newNormY = (latestClip.textStyle.positionY + (dragAmount.y / h)).coerceIn(0.1f, 0.9f)
                                            viewModel.updateTextPosition(
                                                clipId = latestClip.clipId,
                                                normX = newNormX,
                                                normY = newNormY,
                                                continuous = true
                                            )
                                        }
                                    )
                                }
                                .clickable {
                                    if (textTrack != null) {
                                        viewModel.selectClip(textClip.clipId, textTrack.trackId)
                                    }
                                    openTextEditorFor(textClip)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = textClip.textContent,
                                color = textColor,
                                fontSize = textClip.textStyle.fontSizeSp.sp,
                                fontWeight = if (textClip.textStyle.isBold) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    // Play / Pause Button Overlay
                    if (!uiState.isPlaying) {
                        FloatingActionButton(
                            onClick = { viewModel.togglePlayPause() },
                            shape = CircleShape,
                            containerColor = Color.Black.copy(alpha = 0.6f),
                            contentColor = Color.White,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                // Non-blocking Top Feedback Pill (never overlaps the bottom toolbar)
                uiState.feedbackMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.8f),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                    ) {
                        Text(
                            text = msg,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                // Current Timecode Badge + Quick Play/Pause Toggle
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.7f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "${formatTimecode(uiState.currentPositionMs)} / ${formatTimecode(uiState.project.durationMs)}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Quick Playhead Scrubber Bar (makes seeking to exact split/text point effortless)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF18181A))
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.togglePlayPause() },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Putar/Jeda",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Slider(
                    value = uiState.currentPositionMs.toFloat().coerceIn(0f, uiState.project.durationMs.coerceAtLeast(1L).toFloat()),
                    onValueChange = { pos ->
                        if (uiState.isPlaying) viewModel.setPlaying(false)
                        viewModel.seekTo(pos.toLong())
                    },
                    valueRange = 0f..uiState.project.durationMs.coerceAtLeast(1L).toFloat(),
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.Red,
                        activeTrackColor = Color.Red,
                        inactiveTrackColor = Color.DarkGray
                    )
                )
            }

            // Interactive Multi-Track Timeline
            TimelineSection(
                project = uiState.project,
                currentPositionMs = uiState.currentPositionMs,
                selectedClipId = uiState.selectedClipId,
                onSeek = { newPos ->
                    if (uiState.isPlaying) viewModel.setPlaying(false)
                    viewModel.seekTo(newPos)
                },
                onSelectClip = { clipId, trackId ->
                    viewModel.selectClip(clipId, trackId)
                },
                onToggleTrackMute = { trackId ->
                    viewModel.toggleTrackMute(trackId)
                }
            )

            // Contextual Tool Settings Bottom Sheet / Bar
            if (uiState.activeBottomSheet != null) {
                ContextualToolSheet(
                    activeSheet = uiState.activeBottomSheet!!,
                    selectedClip = selectedClip,
                    uiState = uiState,
                    viewModel = viewModel,
                    selectedAdjustmentParam = selectedAdjustmentParam,
                    onSelectAdjustmentParam = { selectedAdjustmentParam = it },
                    onPickLocalAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    onAddPresetAudio = { musicTitle ->
                        coroutineScope.launch {
                            val uri = withContext(Dispatchers.IO) {
                                PresetAudioGenerator.ensurePresetAudioUri(context, musicTitle)
                            }
                            viewModel.addAudioTrack(musicTitle, mediaUri = uri, durationMs = 8000L)
                        }
                    },
                    onDismiss = { viewModel.openBottomSheet(null) }
                )
            }

            // Bottom Tools Toolbar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    items(tools) { tool ->
                        val isActiveTool = uiState.activeBottomSheet == tool.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    when (tool.id) {
                                        BottomSheetType.SPLIT -> viewModel.splitSelectedClip()
                                        BottomSheetType.EFFECTS -> viewModel.deleteSelectedClip()
                                        BottomSheetType.TEXT_EDITOR -> {
                                            val selectedText = if (viewModel.getSelectedTrackType() == TrackType.TEXT) {
                                                viewModel.getSelectedClip()
                                            } else null
                                            openTextEditorFor(selectedText)
                                        }
                                        else -> {
                                            if (isActiveTool) {
                                                viewModel.openBottomSheet(null)
                                            } else {
                                                viewModel.openBottomSheet(tool.id)
                                            }
                                        }
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = tool.title,
                                tint = if (isActiveTool) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tool.title,
                                fontSize = 11.sp,
                                fontWeight = if (isActiveTool) FontWeight.Bold else FontWeight.Normal,
                                color = if (isActiveTool) MaterialTheme.colorScheme.primary else Color.Unspecified
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineSection(
    project: com.example.clone.model.VideoProject,
    currentPositionMs: Long,
    selectedClipId: String?,
    onSeek: (Long) -> Unit,
    onSelectClip: (String, String) -> Unit,
    onToggleTrackMute: (String) -> Unit
) {
    val pxPerMs = 0.048f // 48dp per second
    val dpPerMs = 0.048f
    val totalTimelineDp = ((project.durationMs.coerceAtLeast(3000L)) * dpPerMs).dp.coerceAtLeast(280.dp)
    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .background(Color(0xFF121212))
            .padding(vertical = 6.dp)
    ) {
        // Fixed Track Labels Column
        Column(
            modifier = Modifier
                .width(86.dp)
                .fillMaxHeight()
                .padding(start = 6.dp)
        ) {
            // Spacer matching Time Ruler height
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text("Timeline", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Medium)
            }
            project.tracks.forEach { track ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clickable { onToggleTrackMute(track.trackId) }
                        .padding(end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (track.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = if (track.isMuted) Color.Red else Color.Gray,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = track.title,
                        color = if (track.isMuted) Color.Red else Color.LightGray,
                        fontSize = 10.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 12.sp
                    )
                }
            }
        }

        // Horizontally Scrollable Tracks + Scrubbable Playhead
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(scrollState)
                .padding(end = 24.dp)
        ) {
            val timelineWidthPx = with(density) { totalTimelineDp.toPx() }
            val durationMs = project.durationMs.coerceAtLeast(1L)

            Column(
                modifier = Modifier
                    .width(totalTimelineDp)
                    .fillMaxHeight()
            ) {
                // Time Ruler (Tap or Drag to Scrub Playhead)
                val totalSeconds = (durationMs / 1000L).toInt() + 1
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .background(Color(0xFF1E1E20))
                        .pointerInput(durationMs, timelineWidthPx) {
                            detectTapGestures { offset ->
                                val ratio = (offset.x / timelineWidthPx).coerceIn(0f, 1f)
                                onSeek((ratio * durationMs).toLong())
                            }
                        }
                        .pointerInput(durationMs, timelineWidthPx) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val ratio = (change.position.x / timelineWidthPx).coerceIn(0f, 1f)
                                onSeek((ratio * durationMs).toLong())
                            }
                        }
                ) {
                    for (sec in 0..totalSeconds) {
                        val xDp = (sec * 1000L * dpPerMs).dp
                        Text(
                            text = "${sec}s",
                            color = Color.Gray,
                            fontSize = 9.sp,
                            modifier = Modifier
                                .offset(x = xDp)
                                .align(Alignment.CenterStart)
                                .padding(start = 2.dp)
                        )
                    }
                }

                // Track Lanes
                project.tracks.forEach { track ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .padding(vertical = 2.dp)
                            .background(Color(0xFF242426), RoundedCornerShape(6.dp))
                    ) {
                        track.clips.forEach { clip ->
                            val isSelected = selectedClipId == clip.clipId
                            val clipColor = when (track.type) {
                                TrackType.VIDEO -> Color(0xFF3F51B5)
                                TrackType.AUDIO -> Color(0xFF2E7D32)
                                TrackType.TEXT -> Color(0xFFEF6C00)
                                else -> Color(0xFF8E24AA)
                            }
                            val startDp = (clip.startTimeMs * pxPerMs).dp
                            val widthDp = (clip.durationMs * dpPerMs).dp.coerceAtLeast(34.dp)

                            Box(
                                modifier = Modifier
                                    .offset(x = startDp)
                                    .width(widthDp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isSelected) Color.White else clipColor)
                                    .border(
                                        width = if (isSelected) 2.dp else 0.5.dp,
                                        color = if (isSelected) Color.Yellow else Color.Black.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .clickable {
                                        onSelectClip(clip.clipId, track.trackId)
                                    }
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = if (clip.textContent.isNotBlank()) clip.textContent else clip.name,
                                    color = if (isSelected) Color.Black else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Red Vertical Playhead Line + Top Handle
            val playheadX = (currentPositionMs * dpPerMs).dp
            Column(
                modifier = Modifier
                    .offset(x = playheadX - 5.dp)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 12.dp, height = 10.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.Red)
                )
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(Color.Red)
                )
            }
        }
    }
}

@Composable
private fun ContextualToolSheet(
    activeSheet: BottomSheetType,
    selectedClip: MediaClip?,
    uiState: EditUiState,
    viewModel: EditViewModel,
    selectedAdjustmentParam: AdjustmentParam,
    onSelectAdjustmentParam: (AdjustmentParam) -> Unit,
    onPickLocalAudio: () -> Unit,
    onAddPresetAudio: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (activeSheet) {
                        BottomSheetType.SPEED -> "Atur Kecepatan (${selectedClip?.name ?: "Klip"})"
                        BottomSheetType.VOLUME -> "Atur Volume (${selectedClip?.name ?: "Klip"})"
                        BottomSheetType.FILTERS -> "Pilih Filter (${selectedClip?.name ?: "Klip"})"
                        BottomSheetType.ADJUSTMENTS -> "Penyesuaian Warna (${selectedClip?.name ?: "Klip"})"
                        BottomSheetType.CANVAS_RATIO -> "Rasio Aspek & Latar Kanvas"
                        BottomSheetType.AUDIO_PICKER -> "Tambah Musik & Audio"
                        else -> "Pengaturan Alat"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup")
                }
            }

            when (activeSheet) {
                BottomSheetType.SPEED -> {
                    val currentSpeed = selectedClip?.speed ?: 1.0f
                    Text("Kecepatan: ${"%.1f".format(currentSpeed)}x", fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(0.5f, 1.0f, 1.5f, 2.0f, 3.0f)) { preset ->
                            FilterChip(
                                selected = abs(currentSpeed - preset) < 0.05f,
                                onClick = { viewModel.updateSelectedClipSpeed(preset, continuous = false) },
                                label = { Text("${preset}x") }
                            )
                        }
                    }
                    Slider(
                        value = currentSpeed.coerceIn(0.2f, 4.0f),
                        onValueChange = { viewModel.updateSelectedClipSpeed(it, continuous = true) },
                        onValueChangeFinished = { viewModel.commitContinuousEdit() },
                        valueRange = 0.2f..4.0f
                    )
                }

                BottomSheetType.VOLUME -> {
                    val currentVol = selectedClip?.volume ?: 1.0f
                    Text("Volume: ${(currentVol * 100).roundToInt()}%", fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(0f, 0.5f, 1.0f, 1.5f, 2.0f)) { preset ->
                            FilterChip(
                                selected = abs(currentVol - preset) < 0.05f,
                                onClick = { viewModel.updateSelectedClipVolume(preset, continuous = false) },
                                label = { Text(if (preset == 0f) "Bisu" else "${(preset * 100).toInt()}%") }
                            )
                        }
                    }
                    Slider(
                        value = currentVol.coerceIn(0f, 2f),
                        onValueChange = { viewModel.updateSelectedClipVolume(it, continuous = true) },
                        onValueChangeFinished = { viewModel.commitContinuousEdit() },
                        valueRange = 0f..2f
                    )
                }

                BottomSheetType.FILTERS -> {
                    val activeFilter = selectedClip?.selectedFilter ?: viewModel.availableFilters.first()
                    val filteredPresets = if (uiState.activeFilterCategory == "Semua") {
                        viewModel.availableFilters
                    } else {
                        viewModel.availableFilters.filter { it.category == uiState.activeFilterCategory }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(viewModel.filterCategories) { category ->
                            FilterChip(
                                selected = uiState.activeFilterCategory == category,
                                onClick = { viewModel.setFilterCategory(category) },
                                label = { Text(category, fontSize = 11.sp) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredPresets) { filter ->
                            FilterChip(
                                selected = activeFilter.id == filter.id,
                                onClick = {
                                    viewModel.applyFilterToSelectedClip(
                                        filter.copy(intensity = if (filter.id == "none") 1f else activeFilter.intensity),
                                        continuous = false
                                    )
                                },
                                label = { Text(filter.name) }
                            )
                        }
                    }
                    if (activeFilter.id != "none") {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Intensitas: ${(activeFilter.intensity * 100).roundToInt()}%", fontSize = 12.sp)
                        Slider(
                            value = activeFilter.intensity.coerceIn(0f, 1f),
                            onValueChange = { intensity ->
                                viewModel.applyFilterToSelectedClip(
                                    activeFilter.copy(intensity = intensity),
                                    continuous = true
                                )
                            },
                            onValueChangeFinished = { viewModel.commitContinuousEdit() },
                            valueRange = 0f..1f
                        )
                    }
                }

                BottomSheetType.ADJUSTMENTS -> {
                    val adjustments = selectedClip?.colorAdjustments ?: ColorAdjustments()
                    val currentValue = when (selectedAdjustmentParam) {
                        AdjustmentParam.BRIGHTNESS -> adjustments.brightness
                        AdjustmentParam.CONTRAST -> adjustments.contrast
                        AdjustmentParam.SATURATION -> adjustments.saturation
                        AdjustmentParam.EXPOSURE -> adjustments.exposure
                        AdjustmentParam.SHARPEN -> adjustments.sharpen
                        AdjustmentParam.VIGNETTE -> adjustments.vignette
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedAdjustmentParam.label}: ${currentValue.roundToInt()}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        TextButton(
                            onClick = { viewModel.resetColorAdjustments() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset", fontSize = 12.sp)
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AdjustmentParam.entries) { param ->
                            FilterChip(
                                selected = selectedAdjustmentParam == param,
                                onClick = { onSelectAdjustmentParam(param) },
                                label = { Text(param.label, fontSize = 12.sp) }
                            )
                        }
                    }

                    Slider(
                        value = currentValue.coerceIn(
                            selectedAdjustmentParam.range.start,
                            selectedAdjustmentParam.range.endInclusive
                        ),
                        onValueChange = { newVal ->
                            val updated = when (selectedAdjustmentParam) {
                                AdjustmentParam.BRIGHTNESS -> adjustments.copy(brightness = newVal)
                                AdjustmentParam.CONTRAST -> adjustments.copy(contrast = newVal)
                                AdjustmentParam.SATURATION -> adjustments.copy(saturation = newVal)
                                AdjustmentParam.EXPOSURE -> adjustments.copy(exposure = newVal)
                                AdjustmentParam.SHARPEN -> adjustments.copy(sharpen = newVal)
                                AdjustmentParam.VIGNETTE -> adjustments.copy(vignette = newVal)
                            }
                            viewModel.updateColorAdjustments(updated, continuous = true)
                        },
                        onValueChangeFinished = { viewModel.commitContinuousEdit() },
                        valueRange = selectedAdjustmentParam.range
                    )
                }

                BottomSheetType.CANVAS_RATIO -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("9:16", "16:9", "1:1", "4:5", "2.35:1")) { ratio ->
                            FilterChip(
                                selected = uiState.project.aspectRatio == ratio,
                                onClick = { viewModel.changeAspectRatio(ratio) },
                                label = { Text(ratio) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Warna Latar Kanvas:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("#000000", "#1C1C1E", "#FFFFFF", "#0D47A1", "#4A148C", "#B71C1C").forEach { hex ->
                            val selected = uiState.project.canvasBackground.colorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(parseColorSafe(hex, Color.Black))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        viewModel.changeCanvasBackground(
                                            CanvasBackground(type = "SOLID_COLOR", colorHex = hex)
                                        )
                                    }
                            )
                        }
                    }
                }

                BottomSheetType.AUDIO_PICKER -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = onPickLocalAudio,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Pilih Audio dari Perangkat")
                        }
                        listOf("Pop Energy Beat.mp3", "LoFi Chill Vibe.mp3", "Aesthetic Acoustic.mp3").forEach { music ->
                            OutlinedButton(
                                onClick = { onAddPresetAudio(music) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(music)
                            }
                        }
                    }
                }

                else -> {}
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun VideoPlayerPreview(
    clip: MediaClip,
    isImage: Boolean,
    isPlaying: Boolean,
    isTrackMuted: Boolean,
    currentTimelinePosMs: Long,
    colorMatrix: android.graphics.ColorMatrix,
    onTimelinePositionTick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasPlaybackError by remember(clip.clipId, clip.mediaUri) { mutableStateOf(false) }
    var videoAspectRatio by remember(clip.mediaUri) { mutableStateOf(16f / 9f) }

    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .build()
    }

    if (isImage) {
        val composeMatrix = remember(colorMatrix) { ColorMatrix(colorMatrix.array) }
        AsyncImage(
            model = clip.mediaUri,
            imageLoader = imageLoader,
            contentDescription = clip.name,
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.colorMatrix(composeMatrix),
            modifier = modifier
        )
    } else {
        val parsedUri = remember(clip.mediaUri) {
            val uri = Uri.parse(clip.mediaUri)
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            uri
        }

        val exoPlayer = remember {
            val renderersFactory = DefaultRenderersFactory(context)
                .setEnableDecoderFallback(true)
                .forceDisableMediaCodecAsynchronousQueueing()
            ExoPlayer.Builder(context, renderersFactory).build()
        }

        var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }
        var isTextureReady by remember { mutableStateOf(false) }

        // Fallback MediaPlayer + TextureView state (used if ExoPlayer hits device codec error)
        val fallbackMediaPlayer = remember(hasPlaybackError, clip.mediaUri) {
            if (hasPlaybackError) MediaPlayer() else null
        }
        var fallbackPrepared by remember(hasPlaybackError, clip.mediaUri) { mutableStateOf(false) }
        var fallbackSurface by remember(hasPlaybackError) { mutableStateOf<Surface?>(null) }
        var fallbackEnhancer by remember(hasPlaybackError, clip.mediaUri) { mutableStateOf<LoudnessEnhancer?>(null) }

        DisposableEffect(Unit) {
            onDispose {
                try {
                    loudnessEnhancer?.release()
                } catch (_: Exception) {
                }
                exoPlayer.release()
            }
        }

        DisposableEffect(fallbackMediaPlayer) {
            onDispose {
                try {
                    fallbackEnhancer?.release()
                } catch (_: Exception) {
                }
                try {
                    fallbackMediaPlayer?.release()
                } catch (_: Exception) {
                }
                fallbackPrepared = false
            }
        }

        // Load or switch media source only after TextureView surface is ready
        LaunchedEffect(clip.mediaUri, isTextureReady, hasPlaybackError) {
            if (hasPlaybackError || !isTextureReady) return@LaunchedEffect
            val dataSourceFactory = DefaultDataSource.Factory(context)
            val mediaSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                .createMediaSource(Media3Item.fromUri(parsedUri))
            exoPlayer.setMediaSource(mediaSource)
            exoPlayer.prepare()
            exoPlayer.repeatMode = Player.REPEAT_MODE_OFF

            val initialMediaOffset = clip.startOffsetMs +
                ((currentTimelinePosMs - clip.startTimeMs).coerceAtLeast(0L) * clip.speed).toLong()
            if (initialMediaOffset > 0L) {
                exoPlayer.seekTo(initialMediaOffset)
            }
        }

        // Prepare fallback MediaPlayer with TextureView surface
        LaunchedEffect(fallbackMediaPlayer, fallbackSurface, clip.mediaUri) {
            val mp = fallbackMediaPlayer ?: return@LaunchedEffect
            val surface = fallbackSurface ?: return@LaunchedEffect
            fallbackPrepared = false
            try {
                mp.reset()
                mp.setDataSource(context, parsedUri)
                mp.setSurface(surface)
                mp.setOnVideoSizeChangedListener { _, w, h ->
                    if (w > 0 && h > 0) {
                        videoAspectRatio = w.toFloat() / h.toFloat()
                    }
                }
                mp.setOnPreparedListener { preparedMp ->
                    fallbackPrepared = true
                    try {
                        fallbackEnhancer?.release()
                        fallbackEnhancer = LoudnessEnhancer(preparedMp.audioSessionId)
                    } catch (_: Exception) {
                    }
                    val targetStart = clip.startOffsetMs +
                        ((currentTimelinePosMs - clip.startTimeMs).coerceAtLeast(0L) * clip.speed).toLong()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        preparedMp.seekTo(targetStart.coerceAtLeast(0L), MediaPlayer.SEEK_CLOSEST)
                    } else {
                        preparedMp.seekTo(targetStart.toInt().coerceAtLeast(0))
                    }
                }
                mp.prepareAsync()
            } catch (_: Exception) {
            }
        }

        // Listen for video size & errors on ExoPlayer
        DisposableEffect(exoPlayer) {
            val listener = object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    hasPlaybackError = true
                }

                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    if (videoSize.width > 0 && videoSize.height > 0) {
                        videoAspectRatio = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) /
                            videoSize.height.toFloat()
                    }
                }

                override fun onAudioSessionIdChanged(audioSessionId: Int) {
                    if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                        try {
                            loudnessEnhancer?.release()
                            loudnessEnhancer = LoudnessEnhancer(audioSessionId)
                        } catch (_: Exception) {
                        }
                    }
                }
            }
            exoPlayer.addListener(listener)
            onDispose { exoPlayer.removeListener(listener) }
        }

        // Sync speed & volume + boost for ExoPlayer and fallback MediaPlayer
        LaunchedEffect(clip.speed, clip.volume, isTrackMuted, hasPlaybackError, fallbackPrepared, isPlaying) {
            val clampedSpeed = clip.speed.coerceIn(0.2f, 4.0f)
            val effectiveVol = if (isTrackMuted) 0f else clip.volume
            if (!hasPlaybackError) {
                exoPlayer.setPlaybackSpeed(clampedSpeed)
                exoPlayer.volume = effectiveVol.coerceIn(0f, 1f)
                try {
                    loudnessEnhancer?.let { enhancer ->
                        if (!isTrackMuted && effectiveVol > 1.0f) {
                            enhancer.setTargetGain(((effectiveVol - 1.0f) * 1500).toInt())
                            enhancer.enabled = true
                        } else {
                            enhancer.enabled = false
                        }
                    }
                } catch (_: Exception) {
                }
            } else if (fallbackPrepared) {
                fallbackMediaPlayer?.let { mp ->
                    try {
                        val v = effectiveVol.coerceIn(0f, 1f)
                        mp.setVolume(v, v)
                        fallbackEnhancer?.let { enhancer ->
                            if (!isTrackMuted && effectiveVol > 1.0f) {
                                enhancer.setTargetGain(((effectiveVol - 1.0f) * 1500).toInt())
                                enhancer.enabled = true
                            } else {
                                enhancer.enabled = false
                            }
                        }
                        if (isPlaying) {
                            mp.playbackParams = mp.playbackParams.apply { speed = clampedSpeed }
                        }
                    } catch (_: Exception) {
                    }
                }
            }
        }

        // When paused (user scrubbed timeline or switched clip), seek accurately
        LaunchedEffect(isPlaying, currentTimelinePosMs, clip.clipId, hasPlaybackError, isTextureReady, fallbackPrepared) {
            if (!isPlaying) {
                val targetMediaPos = clip.startOffsetMs +
                    ((currentTimelinePosMs - clip.startTimeMs).coerceAtLeast(0L) * clip.speed).toLong()
                if (!hasPlaybackError && isTextureReady) {
                    if (abs(exoPlayer.currentPosition - targetMediaPos) > 60L) {
                        exoPlayer.seekTo(targetMediaPos.coerceAtLeast(0L))
                    }
                } else if (hasPlaybackError && fallbackPrepared) {
                    fallbackMediaPlayer?.let { mp ->
                        try {
                            if (abs(mp.currentPosition.toLong() - targetMediaPos) > 80L) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    mp.seekTo(targetMediaPos.coerceAtLeast(0L), MediaPlayer.SEEK_CLOSEST)
                                } else {
                                    mp.seekTo(targetMediaPos.toInt().coerceAtLeast(0))
                                }
                            }
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        }

        // Drive play / pause and emit timeline ticks when playing
        LaunchedEffect(isPlaying, clip.clipId, clip.speed, clip.startOffsetMs, clip.startTimeMs, hasPlaybackError, isTextureReady, fallbackPrepared) {
            if (!hasPlaybackError) {
                if (!isTextureReady) return@LaunchedEffect
                exoPlayer.playWhenReady = isPlaying
                if (isPlaying) {
                    val targetStartMediaPos = clip.startOffsetMs +
                        ((currentTimelinePosMs - clip.startTimeMs).coerceAtLeast(0L) * clip.speed).toLong()
                    if (abs(exoPlayer.currentPosition - targetStartMediaPos) > 120L) {
                        exoPlayer.seekTo(targetStartMediaPos.coerceAtLeast(0L))
                    }
                    exoPlayer.play()
                    while (isActive) {
                        val mediaPos = exoPlayer.currentPosition
                        val timelinePos = clip.startTimeMs + ((mediaPos - clip.startOffsetMs) / clip.speed).toLong()
                        onTimelinePositionTick(timelinePos.coerceAtLeast(clip.startTimeMs))
                        delay(33L)
                    }
                } else {
                    exoPlayer.pause()
                }
            } else if (fallbackPrepared) {
                val mp = fallbackMediaPlayer
                if (mp != null) {
                    try {
                        if (isPlaying) {
                            val targetStart = clip.startOffsetMs +
                                ((currentTimelinePosMs - clip.startTimeMs).coerceAtLeast(0L) * clip.speed).toLong()
                            if (abs(mp.currentPosition.toLong() - targetStart) > 150L) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    mp.seekTo(targetStart.coerceAtLeast(0L), MediaPlayer.SEEK_CLOSEST)
                                } else {
                                    mp.seekTo(targetStart.toInt().coerceAtLeast(0))
                                }
                            }
                            mp.playbackParams = mp.playbackParams.apply {
                                speed = clip.speed.coerceIn(0.2f, 4.0f)
                            }
                            if (!mp.isPlaying) mp.start()
                            while (isActive) {
                                val mediaPos = mp.currentPosition.toLong()
                                val timelinePos = clip.startTimeMs + ((mediaPos - clip.startOffsetMs) / clip.speed).toLong()
                                onTimelinePositionTick(timelinePos.coerceAtLeast(clip.startTimeMs))
                                delay(33L)
                            }
                        } else {
                            if (mp.isPlaying) mp.pause()
                        }
                    } catch (_: Exception) {
                    }
                }
            }
        }

        BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
            val containerRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 1f
            val videoModifier = if (containerRatio > videoAspectRatio) {
                Modifier.fillMaxHeight().aspectRatio(videoAspectRatio)
            } else {
                Modifier.fillMaxWidth().aspectRatio(videoAspectRatio)
            }

            if (hasPlaybackError) {
                AndroidView(
                    factory = { ctx ->
                        TextureView(ctx).apply {
                            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                                    fallbackSurface?.release()
                                    fallbackSurface = Surface(surface)
                                }

                                override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {}

                                override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                    fallbackSurface?.release()
                                    fallbackSurface = null
                                    return true
                                }

                                override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                            }
                            if (isAvailable && surfaceTexture != null) {
                                fallbackSurface?.release()
                                fallbackSurface = Surface(surfaceTexture)
                            }
                        }
                    },
                    update = { textureView ->
                        applyColorMatrixToTextureView(textureView, colorMatrix)
                    },
                    modifier = videoModifier
                )
            } else {
                AndroidView(
                    factory = { ctx ->
                        TextureView(ctx).apply {
                            exoPlayer.setVideoTextureView(this)
                            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                                    isTextureReady = true
                                }

                                override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {}

                                override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                    isTextureReady = false
                                    return true
                                }

                                override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                            }
                            if (isAvailable) {
                                isTextureReady = true
                            }
                        }
                    },
                    update = { textureView ->
                        applyColorMatrixToTextureView(textureView, colorMatrix)
                    },
                    modifier = videoModifier
                )
            }
        }
    }
}

private fun applyColorMatrixToTextureView(
    textureView: TextureView,
    colorMatrix: android.graphics.ColorMatrix
) {
    val colorFilter = ColorMatrixColorFilter(colorMatrix)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        textureView.setRenderEffect(RenderEffect.createColorFilterEffect(colorFilter))
    } else {
        val paint = Paint().apply { this.colorFilter = colorFilter }
        textureView.setLayerPaint(paint)
    }
    textureView.invalidate()
}

@Composable
private fun AudioTrackPlayerEffect(
    audioClip: MediaClip?,
    isTrackMuted: Boolean,
    isPlaying: Boolean,
    currentPositionMs: Long
) {
    val context = LocalContext.current
    val audioPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }
    var loadedUri by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            audioPlayer.release()
        }
    }

    LaunchedEffect(audioClip?.mediaUri) {
        val uriStr = audioClip?.mediaUri
        if (!uriStr.isNullOrEmpty() && uriStr != loadedUri) {
            try {
                val dataSourceFactory = DefaultDataSource.Factory(context)
                val source = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(Media3Item.fromUri(Uri.parse(uriStr)))
                audioPlayer.setMediaSource(source)
                audioPlayer.prepare()
                loadedUri = uriStr
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(audioClip?.volume, isTrackMuted) {
        val vol = if (isTrackMuted || audioClip == null) 0f else audioClip.volume.coerceIn(0f, 1f)
        audioPlayer.volume = vol
    }

    LaunchedEffect(isPlaying, audioClip?.clipId, audioClip?.mediaUri) {
        if (isPlaying && audioClip != null && audioClip.mediaUri.isNotEmpty()) {
            val offset = (currentPositionMs - audioClip.startTimeMs).coerceAtLeast(0L)
            if (abs(audioPlayer.currentPosition - offset) > 150L) {
                audioPlayer.seekTo(offset)
            }
            audioPlayer.playWhenReady = true
            audioPlayer.play()
        } else {
            audioPlayer.playWhenReady = false
            audioPlayer.pause()
        }
    }
}

private fun isMediaImage(context: Context, clip: MediaClip): Boolean {
    if (clip.isImage) return true
    val uriStr = clip.mediaUri
    if (uriStr.isEmpty()) return false
    val lower = uriStr.lowercase()
    if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp")) {
        return true
    }
    return try {
        val mime = context.contentResolver.getType(Uri.parse(uriStr))
        mime?.startsWith("image/") == true
    } catch (_: Exception) {
        false
    }
}

private fun queryAudioMetadata(context: Context, uri: Uri): Pair<String, Long> {
    var displayName = "Musik_Lokal.mp3"
    try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    displayName = cursor.getString(idx) ?: displayName
                }
            }
        }
    } catch (_: Exception) {
    }

    var durationMs = 15000L
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, uri)
        val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
        if (!durStr.isNullOrEmpty()) {
            durationMs = durStr.toLongOrNull() ?: durationMs
        }
    } catch (_: Exception) {
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }
    return displayName to durationMs
}

private fun parseColorSafe(hex: String, fallback: Color): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

private fun formatTimecode(ms: Long): String {
    val totalTenths = (ms.coerceAtLeast(0L) / 100L)
    val seconds = totalTenths / 10L
    val tenths = totalTenths % 10L
    val mins = seconds / 60L
    val secs = seconds % 60L
    return if (mins > 0) {
        "%d:%02d.%d".format(mins, secs, tenths)
    } else {
        "%d.%ds".format(secs, tenths)
    }
}

private fun demoPreviewTintOverlay(clip: MediaClip?, @Suppress("UNUSED_PARAMETER") matrix: ColorMatrix): Color {
    if (clip == null) return Color.Transparent
    val filterColor = when (clip.selectedFilter.id) {
        "vivid" -> Color(0x22FF4081)
        "vintage" -> Color(0x448D6E63)
        "cinematic" -> Color(0x33006064)
        "bw" -> Color(0x88424242)
        "warm" -> Color(0x33FF9800)
        "cool" -> Color(0x332196F3)
        "retro_film" -> Color(0x38D4A373)
        "cyberpunk" -> Color(0x40AA00FF)
        else -> Color.Transparent
    }
    val brightAlpha = (abs(clip.colorAdjustments.brightness) / 200f).coerceIn(0f, 0.45f)
    return when {
        clip.colorAdjustments.brightness > 5f -> Color.White.copy(alpha = brightAlpha)
        clip.colorAdjustments.brightness < -5f -> Color.Black.copy(alpha = brightAlpha)
        else -> filterColor
    }
}
