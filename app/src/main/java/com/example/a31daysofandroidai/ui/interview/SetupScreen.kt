package com.example.a31daysofandroidai.ui.interview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a31daysofandroidai.R

private val TOPICS = listOf("Compose", "Coroutines", "Architecture", "Performance", "Testing")
private val LEVELS = listOf("Junior", "Mid", "Senior")

@Composable
fun SetupScreen(
    uiState: InterviewUiState,
    onEvent: (InterviewUiEvent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.interview_setup_title),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 28.sp,
            )
            Text(
                text = stringResource(R.string.interview_setup_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.interview_setup_topic_label),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TOPICS.forEach { topic ->
                    FilterChip(
                        selected = uiState.topic == topic,
                        enabled = !uiState.isGenerating,
                        onClick = { onEvent(InterviewUiEvent.SelectTopic(topic)) },
                        label = { Text(topic, fontSize = 16.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.interview_setup_level_label),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LEVELS.forEach { level ->
                    FilterChip(
                        selected = uiState.level == level,
                        enabled = !uiState.isGenerating,
                        onClick = { onEvent(InterviewUiEvent.SelectLevel(level)) },
                        label = { Text(level, fontSize = 16.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.secondary,
                        ),
                    )
                }
            }

            if (uiState.errorMessage != null) {
                InterviewErrorBanner(
                    message = uiState.errorMessage,
                    canRetry = uiState.errorCanRetry && !uiState.isGenerating,
                    onRetry = { onEvent(InterviewUiEvent.RetryLastRequest) },
                    onDismiss = { onEvent(InterviewUiEvent.DismissError) },
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = { onEvent(InterviewUiEvent.StartInterview) },
            enabled = !uiState.isGenerating,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
            if (uiState.isGenerating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text(
                    text = stringResource(R.string.interview_setup_start_btn),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
