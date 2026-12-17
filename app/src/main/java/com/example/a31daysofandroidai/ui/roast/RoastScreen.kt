package com.example.a31daysofandroidai.ui.roast

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a31daysofandroidai.R
import com.example.a31daysofandroidai.data.roast.Style
import com.example.a31daysofandroidai.ui.roast.components.RoastCard


@Composable
fun RoastScreen(
    modifier: Modifier = Modifier,
    viewModel: RoastViewModel = viewModel(factory = RoastViewModel.factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var code by rememberSaveable { mutableStateOf("") }
    var style by rememberSaveable { mutableStateOf(Style.EXAMPLES) }

    RoastScreenContent(
        code = code,
        style = style,
        uiState = uiState,
        onEvent = { event ->
            when (event) {
                is RoastUiEvent.CodeChanged -> code = event.code
                is RoastUiEvent.StyleChanged -> style = event.style
                is RoastUiEvent.SubmitRoast -> viewModel.roastCode(code, style)
                is RoastUiEvent.Retry -> viewModel.retry()
                is RoastUiEvent.Reset -> viewModel.reset()
            }
        },
        modifier = modifier,
    )
}

@Composable
fun RoastScreenContent(
    code: String,
    style: Style,
    uiState: RoastUiState,
    onEvent: (RoastUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        is RoastUiState.Idle -> {
            RoastScreenIdle(
                code = code,
                style = style,
                onEvent = onEvent,
            )
        }

        is RoastUiState.Loading -> {
            RoastLoadingContent(modifier = modifier)
        }

        is RoastUiState.Error -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = uiState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = { onEvent(RoastUiEvent.Reset) }) {
                                Text(text = stringResource(R.string.action_back))
                            }
                            if (uiState.canRetry) {
                                Button(onClick = { onEvent(RoastUiEvent.Retry) }) {
                                    Text(text = stringResource(R.string.action_retry))
                                }
                            }
                        }
                    }
                }
            }
        }

        is RoastUiState.Success -> {
            BackHandler {
                onEvent(RoastUiEvent.Reset)
            }

            val parsed = remember(uiState.result, uiState.isStreaming) {
                if (uiState.isStreaming) null else parseRoastResponse(uiState.result)
            }

            val graphicsLayer = rememberGraphicsLayer()
            val coroutineScope = rememberCoroutineScope()
            val context = LocalContext.current

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (parsed != null) {
                    RoastCard(
                        code = code,
                        roast = parsed.roast,
                        fix = parsed.fix,
                        score = parsed.score,
                        onReset = { onEvent(RoastUiEvent.Reset) },
                        modifier = Modifier.drawWithContent {
                            graphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(graphicsLayer)
                        },
                    )

                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                try {
                                    val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                                    shareRoastBitmap(context, bitmap)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(text = stringResource(R.string.roast_btn_share))
                    }
                } else {
                    Text(
                        text = uiState.result,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}

@Composable
fun RoastScreenContent(
    code: String,
    onCodeChanged: (String) -> Unit,
    style: Style,
    onStyleChanged: (Style) -> Unit,
    onRoast: () -> Unit,
    onReset: () -> Unit,
    uiState: RoastUiState,
    modifier: Modifier = Modifier,
) {
    RoastScreenContent(
        code = code,
        style = style,
        uiState = uiState,
        onEvent = { event ->
            when (event) {
                is RoastUiEvent.CodeChanged -> onCodeChanged(event.code)
                is RoastUiEvent.StyleChanged -> onStyleChanged(event.style)
                is RoastUiEvent.SubmitRoast -> onRoast()
                is RoastUiEvent.Retry -> onRoast()
                is RoastUiEvent.Reset -> onReset()
            }
        },
        modifier = modifier,
    )
}

@Composable
fun RoastScreenIdle(
    code: String,
    style: Style,
    onEvent: (RoastUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
            ) {
                Button(
                    onClick = { onEvent(RoastUiEvent.SubmitRoast) },
                    enabled = code.isNotBlank(),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF9E3C14),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(16.dp)
                        .height(56.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Whatshot,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.roast_btn_roast_me),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(
                    text = stringResource(R.string.roast_title),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.roast_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.roast_your_kotlin_code),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = code,
                    onValueChange = { onEvent(RoastUiEvent.CodeChanged(it)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.roast_style_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Style.entries.forEach { option ->
                        val selected = option == style
                        FilterChip(
                            selected = selected,
                            onClick = { onEvent(RoastUiEvent.StyleChanged(option)) },
                            label = { Text(text = stringResource(option.label)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFFFD4C4),
                                selectedLabelColor = Color(0xFF5C1C06),
                                selectedLeadingIconColor = Color(0xFF5C1C06),
                            ),
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RoastLoadingContent(modifier: Modifier = Modifier) {

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(48.dp),
                color = Color(0xFF9E3C14),
                strokeWidth = 4.dp,
            )
            Text(
                text = stringResource(R.string.roast_in_progress),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

private suspend fun shareRoastBitmap(context: Context, bitmap: Bitmap) {
    withContext(Dispatchers.IO) {
        val imagesDir = File(context.cacheDir, "images").apply { mkdirs() }
        val imageFile = File(imagesDir, "roast_card.png")
        FileOutputStream(imageFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }

        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile,
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooserTitle = context.getString(R.string.roast_share_title)
        val chooserIntent = Intent.createChooser(shareIntent, chooserTitle)
        context.startActivity(chooserIntent)
    }
}

@Preview(showBackground = true)
@Composable
private fun RoastScreenPreview() {
    RoastScreenContent(
        code = "fun main() {\n    println(\"hi\")\n}",
        onCodeChanged = {},
        style = Style.PERSONA,
        onStyleChanged = {},
        onRoast = {},
        onReset = {},
        uiState = RoastUiState.Idle,
    )
}
