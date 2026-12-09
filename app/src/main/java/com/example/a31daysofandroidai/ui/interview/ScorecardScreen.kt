package com.example.a31daysofandroidai.ui.interview

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a31daysofandroidai.R
import com.example.a31daysofandroidai.data.interview.MemoryComparison
import com.example.a31daysofandroidai.data.interview.TOTAL_INTERVIEW_QUESTIONS
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ScorecardScreen(
    uiState: InterviewUiState,
    onEvent: (InterviewUiEvent) -> Unit,
) {
    val context = LocalContext.current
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
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(8.dp))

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
                    text = stringResource(R.string.interview_scorecard_title),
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
                        text = stringResource(R.string.interview_scorecard_out_of),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }
        }

        val hasStructuredFeedback =
            uiState.strongest.isNotBlank() || uiState.weakest.isNotBlank() || uiState.studyNext.isNotBlank()

        if (hasStructuredFeedback) {
            if (uiState.strongest.isNotBlank()) {
                ScorecardFeedbackCard(
                    title = stringResource(R.string.interview_scorecard_strongest),
                    text = uiState.strongest,
                )
            }
            if (uiState.weakest.isNotBlank()) {
                ScorecardFeedbackCard(
                    title = stringResource(R.string.interview_scorecard_weakest),
                    text = uiState.weakest,
                )
            }
            if (uiState.studyNext.isNotBlank()) {
                ScorecardFeedbackCard(
                    title = stringResource(R.string.interview_scorecard_study_next),
                    text = uiState.studyNext,
                )
            }
        } else if (uiState.rawScorecardSummary.isNotBlank()) {
            ScorecardFeedbackCard(
                title = stringResource(R.string.interview_scorecard_summary),
                text = uiState.rawScorecardSummary,
            )
        }

        if (uiState.memoryComparison != null) {
            MemoryComparisonSection(comparison = uiState.memoryComparison)
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = { shareScorecard(context, uiState) },
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            ) {
                Text(
                    text = stringResource(R.string.interview_share_btn),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Button(
                onClick = { onEvent(InterviewUiEvent.Reset) },
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Text(
                    text = stringResource(R.string.interview_new_btn),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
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
                text = title.uppercase(Locale.getDefault()),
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
                text = stringResource(R.string.interview_memory_comparison_title, TOTAL_INTERVIEW_QUESTIONS),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary,
                letterSpacing = 1.2.sp,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MemoryComparisonColumn(
                    title = stringResource(R.string.interview_memory_full),
                    tokens = comparison.fullMemoryUsage.input + comparison.fullMemoryUsage.output,
                    responsePreview = comparison.fullMemoryResponse,
                    modifier = Modifier.weight(1f),
                )
                MemoryComparisonColumn(
                    title = stringResource(R.string.interview_memory_last3),
                    tokens = comparison.last3Usage.input + comparison.last3Usage.output,
                    responsePreview = comparison.last3Response,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MemoryComparisonColumn(
    title: String,
    tokens: Int,
    responsePreview: String,
    modifier: Modifier = Modifier,
) {
    val preview = if (responsePreview.length > 120) {
        responsePreview.take(120) + "…"
    } else {
        responsePreview
    }
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(
            text = String.format(Locale.getDefault(), stringResource(R.string.interview_token_count), tokens),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )
        Text(
            text = preview,
            fontSize = 13.sp,
        )
    }
}

private fun shareScorecard(context: Context, uiState: InterviewUiState) {
    val summaryText = if (
        uiState.strongest.isNotBlank() || uiState.weakest.isNotBlank() || uiState.studyNext.isNotBlank()
    ) {
        context.getString(
            R.string.interview_share_text,
            uiState.topic,
            uiState.level,
            uiState.finalScore,
            uiState.strongest,
            uiState.weakest,
            uiState.studyNext,
        )
    } else {
        uiState.rawScorecardSummary
    }

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, summaryText)
    }
    val chooserTitle = context.getString(R.string.interview_share_chooser)
    context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
}
