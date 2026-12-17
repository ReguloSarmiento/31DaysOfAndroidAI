package com.example.yaad

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.yaad.ui.theme.YaadTheme
import com.example.yaad.ui.yaad.YaadApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YaadTheme {
                YaadApp()
            }
        }
    }
}
