package com.example.yaad.data.ai.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.Locale

@Composable
fun GeneratedScreen(
    screen: Screen,
    onOpenNote: (Long) -> Unit,
    onAction: (Block.Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (block in screen.blocks) {
            when (block) {
                is Block.Heading -> Text(block.text, style = MaterialTheme.typography.headlineSmall)
                is Block.Line -> Text(block.text, style = MaterialTheme.typography.bodyLarge)
                is Block.Bill -> BillCard(block, onOpenNote)
                is Block.Checklist -> ChecklistCard(block)
                is Block.NoteLink -> AssistChip(onClick = { onOpenNote(block.noteId) }, label = { Text(block.label) })
                is Block.Action -> AssistChip(onClick = { onAction(block) }, label = { Text(block.label) })
            }
        }
    }
}

@Composable
private fun BillCard(bill: Block.Bill, onOpenNote: (Long) -> Unit) {
    val money = remember { NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")) }
    Card(onClick = { onOpenNote(bill.noteId) }, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(bill.label, style = MaterialTheme.typography.titleMedium)
                Text(bill.due?.let { "Due $it" } ?: "No due date", style = MaterialTheme.typography.bodyMedium)
            }
            Text(money.format(bill.amount), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun ChecklistCard(list: Block.Checklist) {
    val done = remember(list) { mutableStateMapOf<Int, Boolean>() }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(list.title, style = MaterialTheme.typography.titleMedium)
            list.items.forEachIndexed { i, item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = done[i] == true, onCheckedChange = { done[i] = it })
                    Text(item)
                }
            }
        }
    }
}
