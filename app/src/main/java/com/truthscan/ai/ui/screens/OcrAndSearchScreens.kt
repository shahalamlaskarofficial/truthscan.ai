package com.truthscan.ai.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.truthscan.ai.data.model.EvidenceItem
import com.truthscan.ai.data.model.RegionScope
import com.truthscan.ai.data.model.SourceState
import com.truthscan.ai.ui.components.EvidenceItemCard
import com.truthscan.ai.ui.components.GlassCard
import com.truthscan.ai.ui.components.GlowActionButton
import com.truthscan.ai.ui.components.RadarScanIndicator
import com.truthscan.ai.ui.theme.LocalGlassPalette
import com.truthscan.ai.ui.theme.TruthColors
import com.truthscan.ai.ui.viewmodel.TruthScanUiState

@Composable
fun OcrScreen(
    state: TruthScanUiState,
    onBack: () -> Unit,
    onImageSelected: (Uri) -> Unit,
    onTextEdited: (String) -> Unit,
    onVerifyText: (String) -> Unit
) {
    val glass = LocalGlassPalette.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImageSelected(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = glass.textPrimary)
                }
                Column {
                    Text("Screenshot OCR Scanner", style = MaterialTheme.typography.headlineMedium, color = glass.textPrimary)
                    Text("100% On-Device ML Kit • Zero storage permissions", fontSize = 12.sp, color = TruthColors.CyanHighlight)
                }
            }
        }

        item {
            GlassCard(accentColor = TruthColors.VioletGlow) {
                Text(
                    "Select a screenshot of a news headline, social media post, or forwarded graphic. Text extraction runs privately on your phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary
                )
                Spacer(Modifier.height(12.dp))
                GlowActionButton(
                    text = if (state.isRunningOcr) "Extracting Text..." else "Pick Screenshot From Gallery",
                    icon = Icons.Rounded.DocumentScanner,
                    enabled = !state.isRunningOcr,
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.ocrImageUri != null) {
                    Spacer(Modifier.height(12.dp))
                    AsyncImage(
                        model = state.ocrImageUri,
                        contentDescription = "Selected screenshot",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
            }
        }

        if (state.ocrError != null) {
            item {
                GlassCard(accentColor = TruthColors.CrimsonFalse) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ErrorOutline, null, tint = TruthColors.CrimsonFalse)
                        Spacer(Modifier.width(8.dp))
                        Text(state.ocrError, color = glass.textPrimary, fontSize = 13.sp)
                    }
                }
            }
        }

        if (state.ocrExtractedText.isNotBlank()) {
            item {
                GlassCard(accentColor = TruthColors.ElectricBlue) {
                    Text("Extracted Text (Editable)", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.ocrExtractedText,
                        onValueChange = onTextEdited,
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    if (state.isScanning) {
                        RadarScanIndicator(state.scanProgressMessage, state.liveSourceProgress.size, state.totalActiveSources)
                    } else {
                        GlowActionButton(
                            text = "Verify Extracted Claim",
                            icon = Icons.Rounded.Radar,
                            onClick = { onVerifyText(state.ocrExtractedText) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiveSearchScreen(
    state: TruthScanUiState,
    onRegionChange: (RegionScope) -> Unit,
    onSearch: (String) -> Unit,
    onVerifyStory: (EvidenceItem) -> Unit
) {
    val glass = LocalGlassPalette.current
    var query by remember { mutableStateOf(state.searchQuery) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Live Multi-Source Search", style = MaterialTheme.typography.headlineMedium, color = glass.textPrimary)
            Text(
                "Cross-searches active news APIs, public RSS feeds, and reference graphs (not the entire web).",
                style = MaterialTheme.typography.bodyMedium,
                color = glass.textSecondary
            )
        }

        item {
            GlassCard(accentColor = TruthColors.MintAccent) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search breaking news or claims...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RegionScope.entries.forEach { scope ->
                        FilterChip(
                            selected = state.selectedRegion == scope,
                            onClick = { onRegionChange(scope) },
                            label = { Text(scope.label) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                GlowActionButton(
                    text = if (state.isSearching) "Searching Live Sources..." else "Search Breaking News",
                    icon = Icons.Rounded.Search,
                    enabled = !state.isSearching && query.trim().length >= 2,
                    onClick = { onSearch(query) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (state.isSearching) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(color = TruthColors.CyanHighlight, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Querying Indian & international sources...", color = glass.textPrimary)
                }
            }
        }

        if (state.searchStatuses.isNotEmpty() && !state.isSearching) {
            item {
                val responded = state.searchStatuses.count { it.state == SourceState.RESPONDED }
                Text(
                    text = "${state.searchResults.size} articles returned from $responded active sources",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TruthColors.CyanHighlight
                )
            }
        }

        items(state.searchResults, key = { it.id }) { item ->
            EvidenceItemCard(
                item = item,
                accentColor = TruthColors.ElectricBlue,
                onVerifyClick = onVerifyStory
            )
        }
    }
}

@Composable
fun FactCheckExplorerScreen(
    state: TruthScanUiState,
    onRefresh: () -> Unit,
    onVerifyFactCheck: (EvidenceItem) -> Unit
) {
    val glass = LocalGlassPalette.current
    var filterQuery by remember { mutableStateOf("") }

    val filtered = remember(state.factCheckFeed, filterQuery) {
        if (filterQuery.isBlank()) state.factCheckFeed
        else state.factCheckFeed.filter {
            it.title.contains(filterQuery, ignoreCase = true) ||
                it.sourceName.contains(filterQuery, ignoreCase = true) ||
                it.factCheckRating.contains(filterQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Fact-Check Explorer", style = MaterialTheme.typography.headlineMedium, color = glass.textPrimary)
                    Text("Live public debunks from Alt News, BOOM Live & Factly", fontSize = 12.sp, color = TruthColors.CyanHighlight)
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = TruthColors.CyanHighlight)
                }
            }
        }

        item {
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text("Filter debunks by topic or outlet...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.isLoadingFactChecks) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(color = TruthColors.VioletGlow, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Fetching latest fact-checks...", color = glass.textPrimary)
                }
            }
        } else if (filtered.isEmpty()) {
            item {
                GlassCard {
                    Text(
                        "No live fact-check articles loaded yet. Check your internet connection and tap Refresh.",
                        color = glass.textSecondary
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { item ->
            val accent = when {
                item.factCheckRating.contains("False", true) -> TruthColors.CrimsonFalse
                item.factCheckRating.contains("Misleading", true) -> TruthColors.AmberWarn
                else -> TruthColors.VioletGlow
            }
            EvidenceItemCard(
                item = item,
                accentColor = accent,
                onVerifyClick = onVerifyFactCheck
            )
        }
    }
}
