package com.example.a31daysofandroidai.ui.interview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.a31daysofandroidai.R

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
            onPrimary = Color.White,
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
            onPrimary = Color.White,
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
fun InterviewErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    canRetry: Boolean = false,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
        ),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
            Row {
                if (canRetry && onRetry != null) {
                    TextButton(onClick = onRetry) {
                        Text(
                            text = stringResource(R.string.action_retry),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.interview_error_dismiss),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
