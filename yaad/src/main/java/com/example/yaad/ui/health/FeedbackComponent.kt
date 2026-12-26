package com.example.yaad.ui.health

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.yaad.data.ai.observability.answerFeedback

/**
 * Thumbs up / thumbs down feedback component placed under AI answers.
 */
@Composable
fun FeedbackWidget(
    feature: String,
    modifier: Modifier = Modifier,
) {
    var voted by remember { mutableStateOf(false) }
    var showReasons by remember { mutableStateOf(false) }
    var selectedReason by remember { mutableStateOf<String?>(null) }

    if (voted) {
        Text(
            text = "Thanks for your feedback!",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = modifier.padding(vertical = 4.dp),
        )
        return
    }

    Column(modifier = modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "Was this helpful?", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(onClick = {
                voted = true
                answerFeedback(feature, true, null)
            }) {
                Icon(imageVector = Icons.Default.ThumbUp, contentDescription = "Helpful", modifier = Modifier.padding(4.dp))
            }
            IconButton(onClick = {
                showReasons = true
            }) {
                Icon(imageVector = Icons.Default.ThumbDown, contentDescription = "Not helpful", modifier = Modifier.padding(4.dp))
            }
        }

        if (showReasons) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val reasons = listOf("Wrong", "Too long", "Not in notes", "Other")
                reasons.forEach { reason ->
                    FilterChip(
                        selected = selectedReason == reason,
                        onClick = {
                            selectedReason = reason
                            voted = true
                            answerFeedback(feature, false, reason)
                        },
                        label = { Text(reason) },
                    )
                }
            }
        }
    }
}
