package com.example.a31daysofandroidai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.a31daysofandroidai.ui.theme.A31DaysOfAndroidAITheme
import com.example.a31daysofandroidai.ui.chat.ChatScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            A31DaysOfAndroidAITheme {
                ChatScreen()
            }
        }
    }
}

