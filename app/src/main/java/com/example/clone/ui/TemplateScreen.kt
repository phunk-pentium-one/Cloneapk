package com.example.clone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.clone.model.TemplateItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateScreen(
    onBackClick: () -> Unit = {},
    onSelectTemplate: (TemplateItem) -> Unit = {}
) {
    val templates = remember {
        listOf(
            TemplateItem(title = "Velocity Beat Sync", author = "@editor_pro", category = "Trending", usageCount = "1.2M", durationFormatted = "00:12"),
            TemplateItem(title = "Cinematic Travel Intro", author = "@vlog_master", category = "Travel", usageCount = "850K", durationFormatted = "00:25"),
            TemplateItem(title = "3D Zoom Photo Transition", author = "@effects_guru", category = "Visuals", usageCount = "2.4M", durationFormatted = "00:15"),
            TemplateItem(title = "Lyric Video Neon Glow", author = "@music_beats", category = "Music", usageCount = "500K", durationFormatted = "00:30"),
            TemplateItem(title = "Aesthetic Retro Camera", author = "@retro_vibes", category = "Retro", usageCount = "1.8M", durationFormatted = "00:18"),
            TemplateItem(title = "Fast Cuts Beat Drop", author = "@action_edit", category = "Action", usageCount = "920K", durationFormatted = "00:10")
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Galeri Templat", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(templates) { template ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clickable { onSelectTemplate(template) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Thumbnail Placeholder
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(48.dp)
                            )
                        }

                        // Info Details at bottom
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = template.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = template.author, fontSize = 11.sp, color = Color.Gray)
                                Text(text = "🔥 ${template.usageCount}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
