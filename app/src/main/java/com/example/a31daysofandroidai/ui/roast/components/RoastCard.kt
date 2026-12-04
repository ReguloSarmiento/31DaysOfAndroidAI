package com.example.a31daysofandroidai.ui.roast.components


import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import com.example.a31daysofandroidai.R
import kotlin.math.roundToInt

// ---- Text ----
private const val MAX_SCORE = 10
private const val MAX_CODE_LINES = 12

@Composable
private fun scoreColor(score: Int): Color = when {
    score <= 4 -> colorResource(id = R.color.roast_score_red)
    score <= 7 -> colorResource(id = R.color.roast_score_amber)
    else -> colorResource(id = R.color.roast_score_green)
}

/**
 * Shareable roast card: code (max 6 lines), roast, fix, and a score that counts up from 0.
 * Always dark. Pass animate = false to draw the final frame (previews, image export).
 */
@Composable
fun RoastCard(
    code: String,
    roast: String,
    fix: String,
    score: Int,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    onReset: () -> Unit = {},
) {
    val finalScore = score.coerceIn(0, MAX_SCORE)
    val shown = remember { Animatable(0f) }
    LaunchedEffect(finalScore, animate) {
        shown.snapTo(0f)
        if (animate) {
            shown.animateTo(
                targetValue = finalScore.toFloat(),
                animationSpec = tween(durationMillis = 1_200, easing = FastOutSlowInEasing),
            )
        } else {
            shown.snapTo(finalScore.toFloat())
        }
    }

    Surface(
        modifier = modifier,
        color = colorResource(id = R.color.roast_card_background),
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            CodeBlock(
                text = code.trimEnd().lineSequence().take(MAX_CODE_LINES).joinToString("\n"),
                textColor = colorResource(id = R.color.roast_code_text),
                maxLines = MAX_CODE_LINES,
                softWrap = true,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = roast,
                color = colorResource(id = R.color.roast_text),
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.3).sp,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(id = R.string.roast_fix_label),
                    color = colorResource(id = R.color.roast_label_text),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.2.sp,
                )
                CodeBlock(text = fix, textColor = colorResource(id = R.color.roast_fix_text), bordered = true)
            }

            Spacer(Modifier.height(8.dp))

            // Read the final score once instead of every number during the count-up.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.clearAndSetSemantics {
                        contentDescription = "Score $finalScore out of $MAX_SCORE"
                    },
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = shown.value.roundToInt().toString(),
                        color = scoreColor(finalScore),
                        fontSize = 112.sp,
                        lineHeight = 112.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-4).sp,
                    )
                    Text(
                        text = "/$MAX_SCORE",
                        color = colorResource(id = R.color.roast_label_text),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 18.dp),
                    )
                }

                TextButton(
                    onClick = onReset,
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = Color(0xFFFFD4C4),
                        contentColor = Color(0xFF5C1C06),
                    ),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.roast_card_footer),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Text(
                text = stringResource(id = R.string.roast_footer_text),
                color = colorResource(id = R.color.roast_label_text),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun CodeBlock(
    text: String,
    textColor: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    softWrap: Boolean = true,
    overflow: TextOverflow = TextOverflow.Clip,
    bordered: Boolean = false,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colorResource(id = R.color.roast_code_background),
        shape = RoundedCornerShape(14.dp),
        border = if (bordered) BorderStroke(1.dp, colorResource(id = R.color.roast_code_border)) else null,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(16.dp),
            color = textColor,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.5.sp,
            lineHeight = 20.sp,
            maxLines = maxLines,
            softWrap = softWrap,
            overflow = overflow,
        )
    }
}

@Preview(widthDp = 390)
@Composable
private fun RoastCardPreview() {
    RoastCard(
        code = """
            fun getUser(id: Int): User? {
                var found: User? = null
                users.forEach { if (it.id == id) found = it }
                return found!!
            }
        """.trimIndent(),
        roast = "You looped through a list to do what firstOrNull does, then crashed it with !! anyway. Bold.",
        fix = "fun getUser(id: Int): User? =\n    users.firstOrNull { it.id == id }",
        score = 3,
        animate = false,
    )
}