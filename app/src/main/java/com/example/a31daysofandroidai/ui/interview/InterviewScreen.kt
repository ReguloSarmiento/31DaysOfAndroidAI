package com.example.a31daysofandroidai.ui.interview

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a31daysofandroidai.data.interview.Usage
import java.util.Locale
import kotlin.math.roundToInt

// ---- Notebook Theme Colors ----
private val NotebookBgLight = Color(0xFFFBF7EE)
private val NotebookSurfaceLight = Color(0xFFFFFDF9)
private val NotebookTextLight = Color(0xFF073042)
private val NotebookPrimaryLight = Color(0xFF157447)
private val NotebookAccentLight = Color(0xFF2747D4)
private val NotebookWarningLight = Color(0xFFB3541E)
private val NotebookBorderLight = Color(0xFFE5DEC9)

private val NotebookBgDark = Color(0xFF121816)
private val NotebookSurfaceDark = Color(0xFF1B2421)
private val NotebookTextDark = Color(0xFFFBF7EE)
private val NotebookPrimaryDark = Color(0xFF22A063)
private val NotebookAccentDark = Color(0xFF5271FF)
private val NotebookWarningDark = Color(0xFFE67E42)
private val NotebookBorderDark = Color(0xFF2C3833)

@Composable
fun NotebookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            background = NotebookBgDark,
            surface = NotebookSurfaceDark,
            onSurface = NotebookTextDark,
            primary = NotebookPrimaryDark,
            secondary = NotebookAccentDark,
            error = NotebookWarningDark,
            outline = NotebookBorderDark,
        )
    } else {
        lightColorScheme(
            background = NotebookBgLight,
            surface = NotebookSurfaceLight,
            onSurface = NotebookTextLight,
            primary = NotebookPrimaryLight,
            secondary = NotebookAccentLight,
            error = NotebookWarningLight,
            outline = NotebookBorderLight,
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}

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

// ============================================================================
// SCREEN 1: SETUP
// ============================================================================

@Composable
fun SetupScreen(
    uiState: InterviewUiState,
    onEvent: (InterviewUiEvent) -> Unit,
) {
    var selectedTopic by rememberSaveable { mutableStateOf(uiState.topic) }
    var selectedLevel by rememberSaveable { mutableStateOf(uiState.level) }

    val topics = listOf("Compose", "Coroutines", "Architecture", "Performance", "Testing")
    val levels = listOf("Junior", "Mid", "Senior")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Ready for your interview?",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 28.sp,
            )
            Text(
                text = "Select your topic and level to begin a tailored mock interview session.",
                style = MaterialTheme.typography.bodyLarge,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            )

            Spacer(Modifier.height(12.dp))

            // Topic Selection
            Text(
                text = "Topic",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                topics.forEach { topic ->
                    FilterChip(
                        selected = selectedTopic == topic,
                        onClick = { selectedTopic = topic },
                        label = { Text(topic, fontSize = 16.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Level Selection
            Text(
                text = "Level",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                levels.forEach { level ->
                    FilterChip(
                        selected = selectedLevel == level,
                        onClick = { selectedLevel = level },
                        label = { Text(level, fontSize = 16.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.secondary,
                        ),
                    )
                }
            }
        }

        Button(
            onClick = { onEvent(InterviewUiEvent.StartInterview(selectedTopic, selectedLevel)) },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
            Text(text = "Start interview", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// ============================================================================
// SCREEN 2: INTERVIEW SESSION
// ============================================================================

@Composable
fun InterviewSessionScreen(
    uiState: InterviewUiState,
    onEvent: (InterviewUiEvent) -> Unit,
) {
    var answerInput by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top: Question Progress
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Question ${uiState.questionNumber} of 5",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
            Text(
                text = "${uiState.topic} • ${uiState.level}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            )
        }

        // 5-step progress bar
        LinearProgressIndicator(
            progress = { uiState.questionNumber / 5f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = MaterialTheme.colorScheme.primary,
        )

        // Slim Token Meter
        TokenMeterBar(uiState = uiState)

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(uiState.messages) { message ->
                NotebookMessageCard(message = message)
            }
        }

        // Bottom Input Area
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = answerInput,
                onValueChange = { answerInput = it },
                placeholder = { Text("Type your answer...", fontSize = 16.sp) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                minLines = 1,
                maxLines = 4,
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                ),
            )

            Button(
                onClick = {
                    onEvent(InterviewUiEvent.SubmitAnswer(answerInput))
                    answerInput = ""
                },
                enabled = answerInput.isNotBlank() && !uiState.isGenerating,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .height(56.dp)
                    .width(88.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                if (uiState.isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = Color.White,
                    )
                } else {
                    Text(text = "Send", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun TokenMeterBar(uiState: InterviewUiState) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = String.format(Locale.getDefault(), "%,d tokens", uiState.totalUsage.input + uiState.totalUsage.output),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = String.format(Locale.getDefault(), "$%.4f", uiState.totalUsage.usd),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Small bar per request growing left to right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val totalTokens = (uiState.totalUsage.input + uiState.totalUsage.output).coerceAtLeast(1)
                uiState.tokenRecords.forEach { record ->
                    val requestTokens = record.usage.input + record.usage.output
                    val weight = (requestTokens.toFloat() / totalTokens).coerceIn(0.1f, 1f)
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .height(6.dp)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }
        }
    }
}

@Composable
fun NotebookMessageCard(message: InterviewMessage) {
    val isUser = message.sender == Sender.USER
    val cardBg = if (isUser) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (isUser) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }
    val alignment = if (isUser) Alignment.End else Alignment.Start

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment,
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = cardBg),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth(0.9f),
        ) {
            if (message.text == "...") {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Interviewer is thinking...",
                        style = MaterialTheme.typography.bodyLarge,
                        fontSize = 16.sp,
                    )
                }
            } else {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

// ============================================================================
// SCREEN 3: SCORECARD
// ============================================================================

@Composable
fun ScorecardScreen(
    uiState: InterviewUiState,
    onEvent: (InterviewUiEvent) -> Unit,
) {
    val displayedScore = remember { Animatable(0f) }
    LaunchedEffect(uiState.finalScore) {
        displayedScore.animateTo(
            targetValue = uiState.finalScore.toFloat(),
            animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(8.dp))

        // Huge Score Counter
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Interview Score",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = displayedScore.value.roundToInt().toString(),
                        fontSize = 80.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        lineHeight = 80.sp,
                    )
                    Text(
                        text = "/10",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }
        }

        // 3 Cards: Strongest, Weakest, Study Next
        ScorecardFeedbackCard(title = "Strongest Answer", text = uiState.strongest)
        ScorecardFeedbackCard(title = "Weakest Answer", text = uiState.weakest)
        ScorecardFeedbackCard(title = "Study Next", text = uiState.studyNext)

        // Memory Comparison Card
        if (uiState.memoryComparison != null) {
            MemoryComparisonSection(comparison = uiState.memoryComparison)
        }

        Spacer(Modifier.height(8.dp))

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = { /* Share action */ },
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            ) {
                Text(text = "Share", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }

            Button(
                onClick = { onEvent(InterviewUiEvent.Reset) },
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Text(text = "New interview", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun ScorecardFeedbackCard(title: String, text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title.uppercase(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary,
                letterSpacing = 1.2.sp,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                fontSize = 16.sp,
            )
        }
    }
}

@Composable
fun MemoryComparisonSection(comparison: MemoryComparison) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "MEMORY COMPARISON (ANSWER 5)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary,
                letterSpacing = 1.2.sp,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Full Memory Column
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(text = "Full Memory", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        text = "${comparison.fullMemoryUsage.input + comparison.fullMemoryUsage.output} tokens",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    )
                    Text(
                        text = comparison.fullMemoryResponse.take(120) + "...",
                        fontSize = 13.sp,
                    )
                }

                // Last 3 Turns Column
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(text = "Last 3 Turns", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        text = "${comparison.last3Usage.input + comparison.last3Usage.output} tokens",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    )
                    Text(
                        text = comparison.last3Response.take(120) + "...",
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

// ============================================================================
// PREVIEWS (Light & Dark for every screen)
// ============================================================================

@Preview(name = "Setup Light", group = "Setup")
@Preview(name = "Setup Dark", group = "Setup", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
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
@Preview(name = "Interview Dark", group = "Interview", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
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
                    InterviewMessage(Sender.INTERVIEWER, "Can you explain how Kotlin Coroutines manage thread switching without blocking threads?"),
                    InterviewMessage(Sender.USER, "Coroutines use suspending functions and Dispatchers to switch execution contexts cooperatively."),
                    InterviewMessage(Sender.INTERVIEWER, "Good. What happens under the hood when a coroutine suspends?"),
                ),
                tokenRecords = listOf(
                    RequestTokenRecord(1, Usage(450, 120)),
                    RequestTokenRecord(2, Usage(600, 180)),
                    RequestTokenRecord(3, Usage(720, 210)),
                ),
                totalUsage = Usage(1770, 510),
            ),
            onEvent = {},
        )
    }
}

@Preview(name = "Scorecard Light", group = "Scorecard")
@Preview(name = "Scorecard Dark", group = "Scorecard", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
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
