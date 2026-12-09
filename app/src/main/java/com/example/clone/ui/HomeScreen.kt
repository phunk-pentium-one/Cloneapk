package com.example.clone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.clone.model.VideoProject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNewProjectClick: () -> Unit = {},
    onOpenProjectClick: (String) -> Unit = {},
    onOpenTemplatesClick: () -> Unit = {},
    onOpenProfileClick: () -> Unit = {},
    onOpenToolsClick: (String) -> Unit = {},
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var activeToolDialog by remember { mutableStateOf<String?>(null) }

    if (activeToolDialog != null) {
        AlertDialog(
            onDismissRequest = { activeToolDialog = null },
            title = {
                Text(
                    text = when (activeToolDialog) {
                        "retouch" -> "Alat Retouch & Wajah AI"
                        "remove_bg" -> "Hapus Latar Belakang OTOMATIS"
                        "autocut" -> "AutoCut Templat Cepat"
                        "captions" -> "Generator Subtitle Otomatis"
                        "ai_effects" -> "Efek Gambar & Video AI"
                        else -> "Alat Cepat Video Editor"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = when (activeToolDialog) {
                        "retouch" -> "Pilih video/foto untuk melakukan penghalusan kulit, slimming wajah, dan penyesuaian estetika otomatis."
                        "remove_bg" -> "Fitur cutout otomatis berbasis AI untuk menghapus latar belakang tanpa butuh Chroma Key hijau."
                        "autocut" -> "Pilih Klip Anda, AI akan membuat video menarik dengan musik & transisi secara otomatis!"
                        "captions" -> "Deteksi ucapan suara dalam video dan hasilkan teks subtitle otomatis secara akurat."
                        "ai_effects" -> "Terapkan efek visual AI seperti Anime 3D, Zoom Dinamis, dan Gaya Seni Lukis."
                        else -> "Buka media untuk menerapkan fitur ini pada proyek Anda."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        activeToolDialog = null
                        onNewProjectClick()
                    }
                ) {
                    Text("Pilih Media")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeToolDialog = null }) {
                    Text("Tutup")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "CapCut Clone",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "PRO",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { }) {
                        Icon(Icons.Default.CloudQueue, contentDescription = "Cloud")
                    }
                    IconButton(onClick = { }) {
                        Icon(Icons.Default.Settings, contentDescription = "Pengaturan")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = uiState.selectedTab == 0,
                    onClick = { viewModel.selectTab(0) },
                    icon = { Icon(Icons.Default.MovieFilter, contentDescription = "Edit") },
                    label = { Text("Edit") }
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == 1,
                    onClick = {
                        viewModel.selectTab(1)
                        onOpenTemplatesClick()
                    },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = "Templat") },
                    label = { Text("Templat") }
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == 2,
                    onClick = { viewModel.selectTab(2) },
                    icon = { Icon(Icons.Default.Notifications, contentDescription = "Kotak Masuk") },
                    label = { Text("Pemberitahuan") }
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == 3,
                    onClick = {
                        viewModel.selectTab(3)
                        onOpenProfileClick()
                    },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Saya") },
                    label = { Text("Saya") }
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Prominent New Project Card
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clickable { onNewProjectClick() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Proyek Baru",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Proyek Baru",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            // Quick Tools Bar
            item {
                Text(
                    text = "Alat Cepat AI & Editor",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.quickTools) { tool ->
                        QuickToolItem(
                            tool = tool,
                            onClick = {
                                if (tool.route == "camera") {
                                    onOpenToolsClick("camera")
                                } else {
                                    activeToolDialog = tool.route
                                }
                            }
                        )
                    }
                }
            }

            // Section Header: Draft Projects
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Proyek & Draf",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    TextButton(onClick = { }) {
                        Text("Lihat Semua (${uiState.draftProjects.size})")
                    }
                }
            }

            // Drafts List
            if (uiState.draftProjects.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada draf. Mulai proyek baru!",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                items(uiState.draftProjects) { project ->
                    DraftProjectCard(
                        project = project,
                        onClick = { onOpenProjectClick(project.id) },
                        onDelete = { viewModel.deleteProject(project.id) },
                        onDuplicate = { viewModel.duplicateProject(project) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun QuickToolItem(tool: QuickTool, onClick: () -> Unit) {
    val icon = when (tool.iconName) {
        "Camera" -> Icons.Default.CameraAlt
        "Face" -> Icons.Default.Face
        "ContentCut" -> Icons.Default.ContentCut
        "AutoAwesome" -> Icons.Default.AutoAwesome
        "Subtitles" -> Icons.Default.Subtitles
        else -> Icons.Default.Psychology
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clickable { onClick() }
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = tool.title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = tool.title,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DraftProjectCard(
    project: VideoProject,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail placeholder
            Box(
                modifier = Modifier
                    .size(width = 64.dp, height = 64.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Text(
                            text = project.aspectRatio,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${project.durationMs / 1000} dtk",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "• ${project.resolution}",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Buka Edit") },
                        onClick = {
                            showMenu = false
                            onClick()
                        },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) }
                    )
                    DropdownMenuItem(
                        text = { Text("Duplikat Draf") },
                        onClick = {
                            showMenu = false
                            onDuplicate()
                        },
                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) }
                    )
                    DropdownMenuItem(
                        text = { Text("Hapus Draf") },
                        onClick = {
                            showMenu = false
                            onDelete()
                        },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Red) }
                    )
                }
            }
        }
    }
}
