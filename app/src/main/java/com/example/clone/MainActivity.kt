package com.example.clone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.clone.edit.EditScreen
import com.example.clone.edit.videocapture.VideoCaptureScreen
import com.example.clone.export.ExportScreen
import com.example.clone.gallery.MediaSelectScreen
import com.example.clone.profile.ProfileScreen
import com.example.clone.ui.HomeScreen
import com.example.clone.ui.TemplateScreen
import com.example.clone.ui.theme.CloneTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CloneTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            HomeScreen(
                onNewProjectClick = { navController.navigate("media_select") },
                onOpenProjectClick = { projectId -> navController.navigate("edit/$projectId") },
                onOpenTemplatesClick = { navController.navigate("templates") },
                onOpenProfileClick = { navController.navigate("profile") },
                onOpenToolsClick = { route ->
                    when (route) {
                        "camera" -> navController.navigate("camera")
                        else -> navController.navigate("media_select")
                    }
                }
            )
        }

        composable("media_select") {
            MediaSelectScreen(
                onBackClick = { navController.popBackStack() },
                onImportClick = { selectedMedia ->
                    navController.navigate("edit/new_project") {
                        popUpTo("home")
                    }
                }
            )
        }

        composable("edit/{projectId}") {
            EditScreen(
                onBackClick = { navController.popBackStack() },
                onExportClick = { navController.navigate("export") }
            )
        }

        composable("export") {
            ExportScreen(
                onBackClick = { navController.popBackStack() },
                onDoneClick = {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = true }
                    }
                }
            )
        }

        composable("camera") {
            VideoCaptureScreen(
                onBackClick = { navController.popBackStack() },
                onCaptureComplete = {
                    navController.navigate("edit/captured_video") {
                        popUpTo("home")
                    }
                }
            )
        }

        composable("profile") {
            ProfileScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable("templates") {
            TemplateScreen(
                onBackClick = { navController.popBackStack() },
                onSelectTemplate = { template ->
                    navController.navigate("media_select")
                }
            )
        }
    }
}
