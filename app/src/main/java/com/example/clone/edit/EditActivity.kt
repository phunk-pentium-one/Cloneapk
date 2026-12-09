package com.example.clone.edit

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.clone.export.ExportActivity
import com.example.clone.ui.theme.CloneTheme

class EditActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CloneTheme {
                EditScreen(
                    onBackClick = { finish() },
                    onExportClick = {
                        val intent = Intent(this, ExportActivity::class.java)
                        startActivity(intent)
                    }
                )
            }
        }
    }
}
