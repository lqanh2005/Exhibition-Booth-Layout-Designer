package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lqanh.exhibitionboothlayoutdesigner.data.BoothRepository
import com.lqanh.exhibitionboothlayoutdesigner.domain.Booth
import com.lqanh.exhibitionboothlayoutdesigner.domain.cols
import com.lqanh.exhibitionboothlayoutdesigner.domain.rows
import com.lqanh.exhibitionboothlayoutdesigner.domain.validate
import kotlinx.coroutines.launch

private val Accents = listOf(Palette.Primary, Palette.Teal, Palette.Purple, Palette.Orange)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BoothListScreen(repo: BoothRepository, onOpen: (Long) -> Unit, onNew: () -> Unit, onError: (String) -> Unit = {}) {
    val booths by remember(repo) { repo.booths() }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    var toDelete by remember { mutableStateOf<Booth?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = booths.filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { BackTopBar("Exhibition Booth Designer", onBack = null, subtitle = "Pick a booth to edit its layout") },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNew, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Add booth") },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White,
            )
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 320.dp),
            modifier = Modifier.fillMaxSize().padding(padding).keyboardPadding(),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) { Hero(booths) }
            if (booths.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(Icons.Default.Storefront, "No booths yet",
                        "Tap \"Add booth\" to enter the size, grid and entrance position.", Modifier.fillMaxWidth())
                }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }) { SearchBar(query) { query = it } }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(Modifier.padding(start = 4.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Your booths", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("  ${shown.size} of ${booths.size}", style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (shown.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(Icons.Default.SearchOff, "No booth matches \"${query.trim()}\"", "Try another name.", Modifier.fillMaxWidth())
                }
                items(shown, key = { it.id }) { b ->
                    BoothCard(repo, b, Accents[(b.id % Accents.size).toInt()], onOpen = { onOpen(b.id) }, onDelete = { toDelete = b })
                }
            }
        }
    }

    toDelete?.let { b ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Delete booth?") },
            text = { Text("Booth \"${b.name}\" and its layout, checklist and versions will be deleted permanently.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { runCatching { repo.deleteBooth(b.id) }.onFailure { onError("Could not delete the booth. ${it.message ?: ""}".trim()) } }
                    toDelete = null
                }) { Text("Delete", color = ErrorRed) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Hero(booths: List<Booth>) {
    HeroCard(Gradients.Ocean) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Storefront, null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text("Welcome!", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                Text("Exhibition booths", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Arrange · validate · track setup", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroStat("${booths.size}", "Booths", Modifier.weight(1f))
            HeroStat("${booths.sumOf { it.widthCm.toLong() * it.depthCm } / 10000} m²", "Area", Modifier.weight(1f))
            HeroStat("${booths.sumOf { it.cols * it.rows }}", "Cells", Modifier.weight(1f))
        }
    }
}

/** Rounded search pill, like the search bar at the top of Google Drive. */
@Composable
private fun SearchBar(query: String, onQuery: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text("Search booths") },
        leadingIcon = { Icon(Icons.Default.Search, null, tint = Palette.Primary) },
        trailingIcon = if (query.isNotEmpty()) ({ IconButton(onClick = { onQuery("") }) { Icon(Icons.Default.Close, "Clear search") } }) else null,
        singleLine = true,
        shape = RoundedCornerShape(50),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedBorderColor = Color.Transparent,
        ),
    )
}

/** Booth card: big layout thumbnail on top (with the placed items), details and status below. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoothCard(repo: BoothRepository, b: Booth, accent: Color, onOpen: () -> Unit, onDelete: () -> Unit) {
    val types by remember(b.id) { repo.types(b.id) }.collectAsState(emptyList())
    val items by remember(b.id) { repo.items(b.id) }.collectAsState(emptyList())
    val issues = validate(b, types, items)
    Card(
        Modifier.fillMaxWidth().combinedClickable(onClick = onOpen, onLongClick = onDelete),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(170.dp)
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(accent.copy(alpha = 0.16f), accent.copy(alpha = 0.04f))))
                .padding(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val ratio = b.cols.coerceAtLeast(1).toFloat() / b.rows.coerceAtLeast(1)
                val w = minOf(maxWidth, maxHeight * ratio)
                GridPreview(b, Modifier.size(w, w / ratio), types, items, showLabel = false)
            }
            Row(Modifier.align(Alignment.TopEnd)) {
                if (items.isNotEmpty()) {
                    if (issues.isEmpty()) TintChip("Valid", Palette.Ok) else TintChip(count(issues.size, "issue"), ErrorRed)
                }
            }
        }
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(b.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${metres(b.widthCm)} × ${metres(b.depthCm)} · grid ${b.gridCm} cm", maxLines = 1,
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TintChip(count(items.size, "item"), accent, Icons.Default.Inventory2)
                    TintChip(b.entranceSide.label(), Palette.Purple, Icons.Default.MeetingRoom)
                    val cost = com.lqanh.exhibitionboothlayoutdesigner.domain.layoutCost(types, items)
                    if (cost > 0) TintChip(com.lqanh.exhibitionboothlayoutdesigner.domain.formatMoney(cost), Palette.Ok)
                }
            }
            IconButton(onClick = onDelete) { Icon(Icons.Default.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Open", tint = accent, modifier = Modifier.padding(end = 8.dp))
        }
    }
}
