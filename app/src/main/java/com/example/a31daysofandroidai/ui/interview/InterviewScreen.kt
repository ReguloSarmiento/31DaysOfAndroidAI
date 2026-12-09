package com.example.a31daysofandroidai.ui.interview

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a31daysofandroidai.data.interview.MemoryComparison
import com.example.a31daysofandroidai.data.interview.Usage

@Composable
fun InterviewScreen(
    modifier: Modifier = Modifier,
    viewModel: InterviewViewModel = viewModel(factory = InterviewViewModel.factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NotebookTheme {
        InterviewScreenContent(
            uiState = uiState,
            onEvent = viewModel::onEvent,
            modifier = modifier,
        )
    }
}

@Composable
fun InterviewScreenContent(
    uiState: InterviewUiState,
    onEvent: (InterviewUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        when (uiState.screen) {
            is Screen.Setup -> SetupScreen(uiState = uiState, onEvent = onEvent)
            is Screen.Interview -> InterviewSessionScreen(uiState = uiState, onEvent = onEvent)
            is Screen.Scorecard -> ScorecardScreen(uiState = uiState, onEvent = onEvent)
        }
    }
}

@Preview(name = "Setup Light", group = "Setup")
@Preview(name = "Setup Dark", group = "Setup", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SetupScreenPreview() {
    NotebookTheme {
        InterviewScreenContent(
            uiState = InterviewUiState(screen = Screen.Setup),
            onEvent = {},
        )
    }
}

@Preview(name = "Interview Light", group = "Interview")
@Preview(name = "Interview Dark", group = "Interview", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun InterviewSessionPreview() {
    NotebookTheme {
        InterviewScreenContent(
            uiState = InterviewUiState(
                screen = Screen.Interview,
                topic = "Coroutines",
                level = "Senior",
                questionNumber = 3,
                messages = listOf(
                    InterviewMessage(
                        id = "1",
                        sender = Sender.INTERVIEWER,
                        text = "Can you explain how Kotlin Coroutines manage thread switching without blocking threads?",
                    ),
                    InterviewMessage(
                        id = "2",
                        sender = Sender.USER,
                        text = "Coroutines use suspending functions and Dispatchers to switch execution contexts cooperatively.",
                    ),
                    InterviewMessage(
                        id = "3",
                        sender = Sender.INTERVIEWER,
                        text = "Good. What happens under the hood when a coroutine suspends?",
                    ),
                ),
                tokenRecords = listOf(
                    Usage(450, 120),
                    Usage(600, 180),
                    Usage(720, 210),
                ),
                totalUsage = Usage(1770, 510),
            ),
            onEvent = {},
        )
    }
}

@Preview(name = "Scorecard Light", group = "Scorecard")
@Preview(name = "Scorecard Dark", group = "Scorecard", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScorecardScreenPreview() {
    NotebookTheme {
        InterviewScreenContent(
            uiState = InterviewUiState(
                screen = Screen.Scorecard,
                topic = "Coroutines",
                level = "Senior",
                finalScore = 8,
                strongest = "Answer 2: Great explanation of cooperative cancellation.",
                weakest = "Answer 4: Unclear supervisor scope distinction.",
                studyNext = "SupervisorJob and exception handling propagation",
                memoryComparison = MemoryComparison(
                    fullMemoryResponse = "Score: 8/10. Strong candidate with deep understanding of cancellation.",
                    fullMemoryUsage = Usage(1250, 320),
                    last3Response = "Score: 7/10. Good answers but missed earlier context.",
                    last3Usage = Usage(850, 240),
                ),
                totalUsage = Usage(4200, 1100),
            ),
            onEvent = {},
        )
    }
}
