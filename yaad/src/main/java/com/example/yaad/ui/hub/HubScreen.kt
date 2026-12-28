package com.example.yaad.ui.hub

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.yaad.ui.yaad.YaadTab

data class HubItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tab: YaadTab,
)

@Composable
fun HubScreen(
    onTabSelected: (YaadTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = listOf(
        HubItem("Search by Meaning", "Semantic and keyword hybrid search across notes", Icons.Default.Search, YaadTab.SEARCH),
        HubItem("Ask Your Notes (RAG)", "Grounded AI answers with exact source citations", Icons.Default.Psychology, YaadTab.ASK),
        HubItem("Meaning Lab", "Cosine similarity testing and comparison playground", Icons.Default.Science, YaadTab.MEANING_LAB),
        HubItem("AI Agent Goals", "Autonomous planning, task creation, and reminders", Icons.Default.AutoAwesome, YaadTab.AGENT),
        HubItem("Agent Memory", "Review and manage saved user preferences", Icons.Default.Storage, YaadTab.MEMORY),
        HubItem("AI Quality Exam", "Evaluate hallucination rate, evals, and regressions", Icons.Default.Assessment, YaadTab.EXAM),
        HubItem("Attack Lab & Guardrails", "Test prompt injection, fence escapes, and safe RAG", Icons.Default.Security, YaadTab.ATTACK),
        HubItem("Token Costs & Caching", "Monitor API spend, usage limits, and cache hit rates", Icons.Default.MonetizationOn, YaadTab.COSTS),
        HubItem("AI Health & Observability", "Monitor call telemetry, error rates, latencies, and metrics", Icons.Default.HealthAndSafety, YaadTab.HEALTH),
        HubItem("This Week (Generative UI)", "AI-designed dynamic UI blocks from your notes", Icons.Default.Dashboard, YaadTab.WEEK),
        HubItem("Production Dashboard", "Demo mode, production metrics, and debug screens", Icons.Default.RocketLaunch, YaadTab.PRODUCTION),
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "AI & Tools Hub",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Explore experimental AI features, semantic search, and agent tools.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                items(items.size) { index ->
                    val item = items[index]
                    HubCard(item = item, onClick = { onTabSelected(item.tab) })
                }
            }
        }
    }
}

@Composable
private fun HubCard(
    item: HubItem,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(44.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
