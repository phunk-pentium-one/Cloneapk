package com.example.clone.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.clone.model.ColorAdjustments
import com.example.clone.model.FilterPreset
import com.example.clone.model.TrackType

data class EditorTool(
    val id: BottomSheetType,
    val title: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(
    onBackClick: () -> Unit = {},
    onExportClick: () -> Unit = {},
    viewModel: EditViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showTextDialog by remember { mutableStateOf(false) }
    var textInput by remember { mutableStateOf("") }
    var selectedTextColor by remember { mutableStateOf("#FFFFFF") }

    val tools = listOf(
        EditorTool(BottomSheetType.SPLIT, "Bagi", Icons.Default.ContentCut),
        EditorTool(BottomSheetType.SPEED, "Kecepatan", Icons.Default.Speed),
        EditorTool(BottomSheetType.VOLUME, "Volume", Icons.Default.VolumeUp),
        EditorTool(BottomSheetType.FILTERS, "Filter", Icons.Default.ColorLens),
        EditorTool(BottomSheetType.ADJUSTMENTS, "Penyesuaian", Icons.Default.Tune),
        EditorTool(BottomSheetType.TEXT_EDITOR, "Teks", Icons.Default.TextFields),
        EditorTool(BottomSheetType.AUDIO_PICKER, "Musik", Icons.Default.MusicNote),
        EditorTool(BottomSheetType.CANVAS_RATIO, "Rasio", Icons.Default.AspectRatio),
        EditorTool(BottomSheetType.EFFECTS, "Hapus", Icons.Default.Delete)
    )

    // Text Editor Dialog
    if (showTextDialog) {
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            title = { Text("Tambah Teks Overlay", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        label = { Text("Tulis teks di sini...") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Warna Teks:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("#FFFFFF", "#FF0000", "#00FF00", "#0000FF", "#FFFF00", "#FF00FF").forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(android.graphics.Color.parseColor(hex)))
                                    .border(
                                        width = if (selectedTextColor == hex) 2.dp else 0.dp,
                                        color = if (selectedTextColor == hex) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedTextColor = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            viewModel.addTextOverlay(textInput)
                            textInput = ""
                        }
                        showTextDialog = false
                    }
                ) {
                    Text("Tambah Teks")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTextDialog = false }) {
                    Text("Batal")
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
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.undo() },
                        enabled = uiState.canUndo
                    ) {
                        Icon(Icons.Default.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        onClick = { viewModel.redo() },
                        enabled = uiState.canRedo
                    ) {
                        Icon(Icons.Default.Redo, contentDescription = "Redo")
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF1C1C1E)),
                contentAlignment = Alignment.Center
            ) {
                // Aspect Ratio Container Frame
                val frameModifier = when (uiState.project.aspectRatio) {
                    "9:16" -> Modifier.fillMaxHeight(0.9f).aspectRatio(9f / 16f)
                    "16:9" -> Modifier.fillMaxWidth(0.9f).aspectRatio(16f / 9f)
                    "1:1" -> Modifier.fillMaxHeight(0.7f).aspectRatio(1f)
                    "4:5" -> Modifier.fillMaxHeight(0.8f).aspectRatio(4f / 5f)
                    else -> Modifier.fillMaxWidth(0.9f).aspectRatio(2.35f)
                }

                Box(
                    modifier = frameModifier
                        .background(Color.DarkGray)
                        .border(1.dp, Color.Gray, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Movie,
                            contentDescription = null,
                            tint = Color.LightGray,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = uiState.project.title,
                            color = Color.White,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                    }

                    // Play / Pause Button Overlay
                    FloatingActionButton(
                        onClick = { viewModel.togglePlayPause() },
                        shape = CircleShape,
                        containerColor = Color.Black.copy(alpha = 0.6f),
                        contentColor = Color.White,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Current Timecode Badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.7f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "${uiState.currentPositionMs / 1000}s / ${uiState.project.durationMs / 1000}s",
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Timeline Tracks Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(Color(0xFF121212))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    uiState.project.tracks.forEach { track ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .width(90.dp)
                                    .clickable { viewModel.toggleTrackMute(track.trackId) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (track.isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                    contentDescription = null,
                                    tint = if (track.isMuted) Color.Red else Color.Gray,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = track.title,
                                    color = if (track.isMuted) Color.Red else Color.Gray,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(Color(0xFF242426), RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    track.clips.forEach { clip ->
                                        val isSelected = uiState.selectedClipId == clip.clipId
                                        val clipColor = when (track.type) {
                                            TrackType.VIDEO -> Color(0xFF3F51B5)
                                            TrackType.AUDIO -> Color(0xFF4CAF50)
                                            TrackType.TEXT -> Color(0xFFFF9800)
                                            else -> Color(0xFF9C27B0)
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .width((clip.durationMs / 200).toInt().dp.coerceAtLeast(60.dp))
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (isSelected) Color.White else clipColor)
                                                .border(
                                                    width = if (isSelected) 2.dp else 0.dp,
                                                    color = Color.Yellow,
                                                    shape = RoundedCornerShape(4.dp)
                                                )
                                                .clickable {
                                                    viewModel.selectClip(clip.clipId, track.trackId)
                                                }
                                                .padding(horizontal = 6.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Text(
                                                text = if (clip.textContent.isNotBlank()) clip.textContent else clip.name,
                                                color = if (isSelected) Color.Black else Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Red Vertical Playhead Bar
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(2.dp)
                        .align(Alignment.Center)
                        .background(Color.Red)
                )
            }

            // Contextual Tool Settings Bottom Sheet / Bar
            if (uiState.activeBottomSheet != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (uiState.activeBottomSheet) {
                                    BottomSheetType.SPEED -> "Atur Kecepatan Clip"
                                    BottomSheetType.VOLUME -> "Atur Volume Audio"
                                    BottomSheetType.FILTERS -> "Pilih Filter Color Preset"
                                    BottomSheetType.ADJUSTMENTS -> "Penyesuaian Warna"
                                    BottomSheetType.CANVAS_RATIO -> "Rasio Aspek Kanvas"
                                    BottomSheetType.AUDIO_PICKER -> "Tambah Musik & Efek Suara"
                                    else -> "Pengaturan Alat"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            IconButton(onClick = { viewModel.openBottomSheet(null) }) {
                                Icon(Icons.Default.Close, contentDescription = "Tutup")
                            }
                        }

                        when (uiState.activeBottomSheet) {
                            BottomSheetType.SPEED -> {
                                var speedVal by remember { mutableStateOf(1.0f) }
                                Text("Kecepatan: ${"%.1f".format(speedVal)}x", fontSize = 12.sp)
                                Slider(
                                    value = speedVal,
                                    onValueChange = {
                                        speedVal = it
                                        viewModel.updateSelectedClipSpeed(it)
                                    },
                                    valueRange = 0.1f..5.0f
                                )
                            }
                            BottomSheetType.VOLUME -> {
                                var volVal by remember { mutableStateOf(1.0f) }
                                Text("Volume: ${(volVal * 100).toInt()}%", fontSize = 12.sp)
                                Slider(
                                    value = volVal,
                                    onValueChange = {
                                        volVal = it
                                        viewModel.updateSelectedClipVolume(it)
                                    },
                                    valueRange = 0f..2f
                                )
                            }
                            BottomSheetType.FILTERS -> {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(viewModel.availableFilters) { filter ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { viewModel.applyFilterToSelectedClip(filter) },
                                            label = { Text(filter.name) }
                                        )
                                    }
                                }
                            }
                            BottomSheetType.CANVAS_RATIO -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("9:16", "16:9", "1:1", "4:5", "2.35:1").forEach { ratio ->
                                        FilterChip(
                                            selected = uiState.project.aspectRatio == ratio,
                                            onClick = { viewModel.changeAspectRatio(ratio) },
                                            label = { Text(ratio) }
                                        )
                                    }
                                }
                            }
                            BottomSheetType.AUDIO_PICKER -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Pop Energy Beat.mp3", "LoFi Chill Vibe.mp3", "Aesthetic Acoustic.mp3").forEach { music ->
                                        OutlinedButton(
                                            onClick = { viewModel.addAudioTrack(music) },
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

            // Bottom Tools Toolbar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(tools) { tool ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                when (tool.id) {
                                    BottomSheetType.SPLIT -> viewModel.splitSelectedClip()
                                    BottomSheetType.EFFECTS -> viewModel.deleteSelectedClip()
                                    BottomSheetType.TEXT_EDITOR -> showTextDialog = true
                                    else -> viewModel.openBottomSheet(tool.id)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = tool.title,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = tool.title, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
