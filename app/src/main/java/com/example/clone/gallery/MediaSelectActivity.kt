package com.example.clone.gallery

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.clone.edit.EditActivity
import com.example.clone.ui.theme.CloneTheme

class MediaSelectActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CloneTheme {
                MediaSelectScreen(
                    onBackClick = { finish() },
                    onImportClick = {
                        val intent = Intent(this, EditActivity::class.java)
                        startActivity(intent)
                        finish()
                    }
                )
            }
        }
    }
}
