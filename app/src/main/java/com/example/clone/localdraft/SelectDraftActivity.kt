package com.example.clone.localdraft

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.clone.edit.EditActivity
import com.example.clone.ui.HomeScreen
import com.example.clone.ui.theme.CloneTheme

class SelectDraftActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CloneTheme {
                HomeScreen(
                    onOpenProjectClick = { projectId ->
                        val intent = Intent(this, EditActivity::class.java)
                        startActivity(intent)
                    }
                )
            }
        }
    }
}
