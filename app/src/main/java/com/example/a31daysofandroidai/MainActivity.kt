package com.example.a31daysofandroidai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.a31daysofandroidai.ui.chat.ChatScreen
import com.example.a31daysofandroidai.ui.devicecheck.DeviceCheckScreen
import com.example.a31daysofandroidai.ui.harness.HarnessScreen
import com.example.a31daysofandroidai.ui.interview.InterviewScreen
import com.example.a31daysofandroidai.ui.localllm.LocalLlmScreen
import com.example.a31daysofandroidai.ui.roast.RoastScreen
import com.example.a31daysofandroidai.ui.router.RouterScreen
import com.example.a31daysofandroidai.ui.sampling.SamplingPlaygroundScreen
import com.example.a31daysofandroidai.ui.summarizer.OfflineSummarizerScreen
import com.example.a31daysofandroidai.ui.theme.A31DaysOfAndroidAITheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            A31DaysOfAndroidAITheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.statusBarsPadding(),
            ) {
                tabs.forEachIndexed { index, tab ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(tab.title) },
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .consumeWindowInsets(WindowInsets.statusBars),
        ) {
            when (selectedTab) {
                0 -> ChatScreen()
                1 -> SamplingPlaygroundScreen(topBarWindowInsets = WindowInsets(0))
                2 -> RoastScreen()
                3 -> InterviewScreen()
                4 -> LocalLlmScreen()
                5 -> HarnessScreen()
                6 -> RouterScreen()
                7 -> DeviceCheckScreen()
                else -> OfflineSummarizerScreen()
            }
        }
    }
}

enum class Tabs(val title: String) {
    GEMINI_CHAT(title = "Gemini Chat"),
    PLAYGROUND(title = "Sampling"),
    ROAST_CODE(title = "Roast my code"),
    INTERVIEW(title = "AI Interviewer"),
    LITERT_LLM(title = "LiteRT-LM Chat"),
    HARNESS(title = "Inference Harness"),
    HYBRID_ROUTER(title = "Hybrid Router"),
    DEVICE_CHECK(title = "Can my phone run AI?"),
    SUMMARIZER(title = "Offline Summariser"),
}

val tabs = listOf(Tabs.GEMINI_CHAT, Tabs.PLAYGROUND, Tabs.ROAST_CODE, Tabs.INTERVIEW, Tabs.LITERT_LLM, Tabs.HARNESS, Tabs.HYBRID_ROUTER, Tabs.DEVICE_CHECK, Tabs.SUMMARIZER)
