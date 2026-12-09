package com.example.clone.edit.videocapture

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoCaptureScreen(
    onBackClick: () -> Unit = {},
    onCaptureComplete: () -> Unit = {}
) {
    var isRecording by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kamera Video", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { }) {
                        Icon(Icons.Default.FlashOn, contentDescription = "Flash", tint = Color.White)
                    }
                    IconButton(onClick = { }) {
                        Icon(Icons.Default.Timer, contentDescription = "Timer", tint = Color.White)
                    }
                    IconButton(onClick = { }) {
                        Icon(Icons.Default.Cameraswitch, contentDescription = "Kamera Flip", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color.Black
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Camera Viewfinder Simulation
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.Center),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isRecording) "Merekam Video..." else "Tampilan Kamera Siap",
                    color = if (isRecording) Color.Red else Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }

            // Bottom Shutter Button Controls
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 36.dp)
                    .align(Alignment.BottomCenter),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = {
                        if (isRecording) {
                            isRecording = false
                            onCaptureComplete()
                        } else {
                            isRecording = true
                        }
                    },
                    modifier = Modifier
                        .size(72.dp)
                        .background(if (isRecording) Color.Red else Color.White, CircleShape)
                        .border(4.dp, Color.LightGray, CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isRecording) 24.dp else 56.dp)
                            .background(
                                if (isRecording) Color.White else Color.Red,
                                if (isRecording) RoundedCornerShape(4.dp) else CircleShape
                            )
                    )
                }
            }
        }
    }
}
