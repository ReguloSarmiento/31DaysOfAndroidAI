package com.example.a31daysofandroidai.ui.devicecheck

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a31daysofandroidai.R
import com.example.a31daysofandroidai.data.devicecheck.DeviceFacts
import com.example.a31daysofandroidai.data.devicecheck.Fit
import com.example.a31daysofandroidai.data.devicecheck.LocalModel
import com.example.a31daysofandroidai.data.devicecheck.NanoStatus
import com.example.a31daysofandroidai.data.devicecheck.catalogue
import com.example.a31daysofandroidai.data.devicecheck.fitOf
import com.example.a31daysofandroidai.ui.theme.A31DaysOfAndroidAITheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private val StatusGreenContainer = Color(0xFFD8F3DC)
private val StatusGreenContent = Color(0xFF1B4332)
private val StatusAmberContainer = Color(0xFFFFE8CC)
private val StatusAmberContent = Color(0xFF7A3E00)
private val StatusRedContainer = Color(0xFFFFD6D6)
private val StatusRedContent = Color(0xFF7F1D1D)
private val StatusGreyContainer = Color(0xFFE5E7EB)
private val StatusGreyContent = Color(0xFF374151)

/**
 * Stateful entry point for the "Can my phone run AI?" screen.
 */
@Composable
fun DeviceCheckScreen(
    modifier: Modifier = Modifier,
    viewModel: DeviceCheckViewModel = viewModel(factory = DeviceCheckViewModel.factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DeviceCheckScreenContent(
        uiState = uiState,
        modifier = modifier,
    )
}

/**
 * Stateless presentation of device specs, Gemini Nano badge, model fit catalogue,
 * and the shareable report card captured via [rememberGraphicsLayer].
 */
@Composable
fun DeviceCheckScreenContent(
    uiState: DeviceCheckUiState,
    modifier: Modifier = Modifier,
) {
    val graphicsLayer = rememberGraphicsLayer()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.device_check_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )

        val facts = uiState.deviceFacts
        if (facts == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Column
        }

        DeviceHeaderCard(facts = facts)

        DeviceStatsRow(facts = facts)

        NanoStatusBadgeCard(
            status = uiState.nanoStatus,
            isChecking = uiState.isCheckingNano,
        )

        Text(
            text = stringResource(R.string.device_check_catalogue_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            uiState.models.forEach { item ->
                ModelCatalogueRow(item = item)
            }
        }

        Text(
            text = stringResource(R.string.device_check_report_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )

        // Record only the report card into graphicsLayer so the Share button and list aren't exported.
        DeviceReportCard(
            deviceName = facts.name,
            nanoStatus = uiState.nanoStatus,
            isCheckingNano = uiState.isCheckingNano,
            biggestFitModel = uiState.biggestFitModel,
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
                    val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                    shareReportBitmap(context, bitmap)
                }
            },
            enabled = !uiState.isCheckingNano,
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
            Text(text = stringResource(R.string.device_check_share_btn))
        }

        Text(
            text = stringResource(R.string.device_check_rule_of_thumb),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start,
        )
    }
}

@Composable
private fun DeviceHeaderCard(facts: DeviceFacts) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = facts.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = facts.chip,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.device_check_android_version, facts.android),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun DeviceStatsRow(facts: DeviceFacts) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DeviceStatTile(
            label = stringResource(R.string.device_check_total_ram),
            valueGb = facts.totalRamGb,
            modifier = Modifier.weight(1f),
        )
        DeviceStatTile(
            label = stringResource(R.string.device_check_free_ram),
            valueGb = facts.freeRamGb,
            modifier = Modifier.weight(1f),
        )
        DeviceStatTile(
            label = stringResource(R.string.device_check_free_storage),
            valueGb = facts.freeStorageGb,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DeviceStatTile(
    label: String,
    valueGb: Double,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = String.format(
                    Locale.getDefault(),
                    stringResource(R.string.device_check_gb_one_decimal),
                    valueGb,
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun NanoStatusBadgeCard(
    status: NanoStatus?,
    isChecking: Boolean,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.device_check_nano_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            NanoBadge(status = status, isChecking = isChecking, large = true)
            Text(
                text = if (isChecking || status == null) {
                    stringResource(R.string.device_check_nano_checking)
                } else {
                    status.label
                },
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NanoBadge(
    status: NanoStatus?,
    isChecking: Boolean,
    large: Boolean = false,
) {
    val (containerColor, contentColor) = nanoBadgeColors(status, isChecking)
    val badgeLabel = when {
        isChecking || status == null -> stringResource(R.string.device_check_nano_checking)
        else -> status.name
    }

    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(if (large) 20.dp else 14.dp),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (large) 20.dp else 12.dp,
                vertical = if (large) 12.dp else 6.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isChecking || status == null) {
                CircularProgressIndicator(
                    modifier = Modifier.size(if (large) 18.dp else 14.dp),
                    strokeWidth = 2.dp,
                    color = contentColor,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(if (large) 10.dp else 8.dp)
                        .background(contentColor, CircleShape),
                )
            }
            Text(
                text = badgeLabel,
                style = if (large) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun ModelCatalogueRow(item: ModelFitItem) {
    val (chipContainer, chipContent, chipText) = when (item.fit) {
        Fit.FITS -> Triple(
            StatusGreenContainer,
            StatusGreenContent,
            stringResource(R.string.device_check_fit_fits),
        )
        Fit.TIGHT -> Triple(
            StatusAmberContainer,
            StatusAmberContent,
            stringResource(R.string.device_check_fit_tight),
        )
        Fit.NO_ROOM -> Triple(
            StatusRedContainer,
            StatusRedContent,
            stringResource(R.string.device_check_fit_no_room),
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = item.model.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = String.format(
                            Locale.getDefault(),
                            stringResource(R.string.device_check_gb_two_decimals),
                            item.model.fileGb,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = item.model.measured,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.width(8.dp))

            Surface(
                color = chipContainer,
                contentColor = chipContent,
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = chipText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

/**
 * Self-contained card rendered into [rememberGraphicsLayer] and exported as a PNG share image.
 */
@Composable
fun DeviceReportCard(
    deviceName: String,
    nanoStatus: NanoStatus?,
    isCheckingNano: Boolean,
    biggestFitModel: LocalModel?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = deviceName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.device_check_nano_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                NanoBadge(status = nanoStatus, isChecking = isCheckingNano)
                if (!isCheckingNano && nanoStatus != null) {
                    Text(
                        text = nanoStatus.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.device_check_biggest_fit_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = biggestFitModel?.let {
                        "${it.name} (${String.format(Locale.getDefault(), stringResource(R.string.device_check_gb_two_decimals), it.fileGb)})"
                    } ?: stringResource(R.string.device_check_no_model_fits),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (biggestFitModel != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            Text(
                text = stringResource(R.string.device_check_report_footer),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun nanoBadgeColors(
    status: NanoStatus?,
    isChecking: Boolean,
): Pair<Color, Color> = when {
    isChecking || status == null -> StatusGreyContainer to StatusGreyContent
    status == NanoStatus.AVAILABLE -> StatusGreenContainer to StatusGreenContent
    status == NanoStatus.DOWNLOADABLE || status == NanoStatus.DOWNLOADING ->
        StatusAmberContainer to StatusAmberContent
    else -> StatusGreyContainer to StatusGreyContent
}

/**
 * Writes [bitmap] under `cacheDir/images/` (matching `res/xml/file_paths.xml`) and opens
 * the Android share sheet via [FileProvider].
 */
private suspend fun shareReportBitmap(context: Context, bitmap: Bitmap) {
    val contentUri = withContext(Dispatchers.IO) {
        val imagesDir = File(context.cacheDir, "images").apply { mkdirs() }
        val imageFile = File(imagesDir, "device_ai_report_card.png")
        FileOutputStream(imageFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile,
        )
    }

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, contentUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooserTitle = context.getString(R.string.device_check_share_chooser)
    context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
}

@Preview(name = "Device Check Light", showBackground = true)
@Preview(name = "Device Check Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun DeviceCheckScreenPreview() {
    val sampleFacts = DeviceFacts(
        name = "Google Pixel 9 Pro",
        chip = "Google Tensor G4",
        android = 35,
        totalRamGb = 16.0,
        freeRamGb = 6.4,
        freeStorageGb = 84.2,
        lowRam = false,
    )
    val modelFits = catalogue.map { ModelFitItem(it, fitOf(it, sampleFacts)) }
    A31DaysOfAndroidAITheme {
        Surface {
            DeviceCheckScreenContent(
                uiState = DeviceCheckUiState(
                    deviceFacts = sampleFacts,
                    nanoStatus = NanoStatus.AVAILABLE,
                    isCheckingNano = false,
                    models = modelFits,
                    biggestFitModel = modelFits.filter { it.fit == Fit.FITS }.maxByOrNull { it.model.fileGb }?.model,
                ),
            )
        }
    }
}
