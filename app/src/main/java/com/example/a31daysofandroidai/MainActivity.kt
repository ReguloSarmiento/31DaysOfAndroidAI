package com.example.a31daysofandroidai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.a31daysofandroidai.ui.theme.A31DaysOfAndroidAITheme
import com.example.a31daysofandroidai.ui.chat.ChatViewModel
import com.example.a31daysofandroidai.ui.chat.ChatScreen

class MainActivity : ComponentActivity() {
    private val chatViewModel: ChatViewModel by viewModels { ChatViewModel.factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            A31DaysOfAndroidAITheme {
                    ChatScreen(chatViewModel = chatViewModel)
            }
        }
    }
}

