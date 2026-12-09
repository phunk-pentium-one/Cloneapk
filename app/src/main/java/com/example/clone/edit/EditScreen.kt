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
import com.example.clone.model.TrackType

data class EditorTool(
    val id: String,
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

    val tools = listOf(
        EditorTool("split", "Bagi", Icons.Default.ContentCut),
        EditorTool("speed", "Kecepatan", Icons.Default.Speed),
        EditorTool("volume", "Volume", Icons.Default.VolumeUp),
        EditorTool("filter", "Filter", Icons.Default.ColorLens),
        EditorTool("text", "Teks", Icons.Default.TextFields),
        EditorTool("ratio", "Rasio", Icons.Default.AspectRatio),
        EditorTool("delete", "Hapus", Icons.Default.Delete)
    )

    if (showTextDialog) {
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            title = { Text("Tambah Teks") },
            text = {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    label = { Text("Tulis teks di sini...") },
                    modifier = Modifier.fillMaxWidth()
                )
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
                    Text("Tambah")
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
                                val nextRatio = if (uiState.activeAspectRatio == "9:16") "16:9" else "9:16"
                                viewModel.changeAspectRatio(nextRatio)
                            }
                        ) {
                            Text(
                                text = uiState.activeAspectRatio,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = { }, enabled = uiState.canUndo) {
                        Icon(Icons.Default.Undo, contentDescription = "Undo")
                    }
                    IconButton(onClick = { }, enabled = uiState.canRedo) {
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
                val frameModifier = if (uiState.activeAspectRatio == "9:16") {
                    Modifier
                        .fillMaxHeight(0.9f)
                        .aspectRatio(9f / 16f)
                } else {
                    Modifier
                        .fillMaxWidth(0.9f)
                        .aspectRatio(16f / 9f)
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
                            Text(
                                text = track.title,
                                color = Color.Gray,
                                fontSize = 11.sp,
                                modifier = Modifier.width(80.dp)
                            )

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
                                    "split" -> viewModel.splitSelectedClip()
                                    "delete" -> viewModel.deleteSelectedClip()
                                    "text" -> showTextDialog = true
                                    "ratio" -> {
                                        val next = if (uiState.activeAspectRatio == "9:16") "16:9" else "9:16"
                                        viewModel.changeAspectRatio(next)
                                    }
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
