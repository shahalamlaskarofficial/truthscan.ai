package com.truthscan.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.truthscan.ai.config.DeveloperConfig
import com.truthscan.ai.data.model.RegionScope
import com.truthscan.ai.data.model.VerificationReport
import com.truthscan.ai.data.sources.NewsSourceAdapter
import com.truthscan.ai.ui.components.GlassCard
import com.truthscan.ai.ui.components.IconBadge
import com.truthscan.ai.ui.components.VerdictBadge
import com.truthscan.ai.ui.components.openExternalUrl
import com.truthscan.ai.ui.components.truthChipBorder
import com.truthscan.ai.ui.components.truthChipColors
import com.truthscan.ai.ui.components.truthTextFieldColors
import com.truthscan.ai.ui.theme.LocalGlassPalette
import com.truthscan.ai.ui.theme.TruthColors
import com.truthscan.ai.ui.viewmodel.TruthScanUiState

@Composable
fun HistoryScreen(
    reports: List<VerificationReport>,
    onBack: () -> Unit,
    onOpenReport: (VerificationReport) -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit
) {
    val glass = LocalGlassPalette.current
    var search by remember { mutableStateOf("") }
    val filtered = remember(reports, search) {
        if (search.isBlank()) reports
        else reports.filter {
            it.headline.contains(search, true) || it.verdict.label.contains(search, true)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = glass.textPrimary)
                    }
                    Column {
                        Text("History", style = MaterialTheme.typography.headlineMedium, color = glass.textPrimary)
                        Text("Stored offline in SQLite", fontSize = 12.sp, color = glass.textSecondary)
                    }
                }
                if (reports.isNotEmpty()) {
                    OutlinedButton(onClick = onClearAll) {
                        Text("Clear", fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search saved scans...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = glass.textSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = truthTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard {
                    Text("No scan history recorded yet. Verify a headline or URL to build your offline archive.", color = glass.textSecondary)
                }
            }
        }

        items(filtered, key = { it.id }) { report ->
            GlassCard(
                accentColor = TruthColors.forVerdict(report.verdict),
                onClick = { onOpenReport(report) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VerdictBadge(report.verdict)
                    IconButton(onClick = { onDelete(report.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, "Delete", tint = glass.textSecondary)
                    }
                }
                Text(report.headline, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text("${report.confidenceScore}% confidence • ${report.sourcesChecked.size} sources", fontSize = 12.sp, color = glass.textSecondary)
            }
        }
    }
}

@Composable
fun BookmarksScreen(
    bookmarks: List<VerificationReport>,
    onOpenReport: (VerificationReport) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val glass = LocalGlassPalette.current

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
                Column {
                    Text("Library", style = MaterialTheme.typography.headlineLarge, color = glass.textPrimary)
                    Text("Saved offline reports", fontSize = 13.sp, color = glass.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconBadge(
                        icon = Icons.Rounded.History,
                        size = 38.dp,
                        iconSize = 19.dp,
                        modifier = Modifier.clickable(onClick = onOpenHistory)
                    )
                    IconBadge(
                        icon = Icons.Rounded.Settings,
                        size = 38.dp,
                        iconSize = 19.dp,
                        modifier = Modifier.clickable(onClick = onOpenSettings)
                    )
                }
            }
        }

        if (bookmarks.isEmpty()) {
            item {
                GlassCard {
                    Text("No bookmarked reports yet. Tap the bookmark icon on any Verification Result to save it offline.", color = glass.textSecondary)
                }
            }
        }

        items(bookmarks, key = { it.id }) { report ->
            GlassCard(
                accentColor = TruthColors.forVerdict(report.verdict),
                onClick = { onOpenReport(report) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VerdictBadge(report.verdict)
                    IconButton(onClick = { onRemoveBookmark(report.id) }) {
                        Icon(Icons.Rounded.Bookmark, "Remove Bookmark", tint = glass.textPrimary)
                    }
                }
                Text(report.headline, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text("${report.confidenceScore}% • ${report.analysisEngine}", fontSize = 12.sp, color = glass.textSecondary)
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: TruthScanUiState,
    adapters: List<NewsSourceAdapter>,
    onBack: () -> Unit,
    onToggleDark: (Boolean) -> Unit,
    onRegionChange: (RegionScope) -> Unit,
    onUpdateWorkerUrl: (String) -> Unit,
    onUpdateGeminiKey: (String) -> Unit,
    onToggleAi: (Boolean) -> Unit,
    onChangeCacheTtl: (Int) -> Unit,
    onClearCache: () -> Unit,
    onToggleSource: (String, Boolean) -> Unit,
    onOpenDeveloper: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val glass = LocalGlassPalette.current
    var workerDraft by remember(state.workerBaseUrl) { mutableStateOf(state.workerBaseUrl) }
    var geminiDraft by remember(state.optionalGeminiKey) { mutableStateOf(state.optionalGeminiKey) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = glass.textPrimary)
                }
                Text("Settings", style = MaterialTheme.typography.headlineLarge, color = glass.textPrimary)
            }
        }

        // Grouped Profile & Info Card (Matches exact Settings list look)
        item {
            GlassCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                SettingsNavRow(
                    icon = Icons.Rounded.Person,
                    title = DeveloperConfig.DEVELOPER_NAME,
                    subtitle = DeveloperConfig.DEVELOPER_WEBSITE_DISPLAY,
                    onClick = onOpenDeveloper
                )
                HorizontalDivider(color = glass.borderStart)
                SettingsNavRow(
                    icon = Icons.Rounded.Info,
                    title = "About & Privacy",
                    subtitle = "Methodology, privacy & free-tier limits",
                    onClick = onOpenAbout
                )
            }
        }

        // Appearance & News Scope
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconBadge(
                            icon = if (state.isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            size = 38.dp,
                            iconSize = 19.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("AMOLED Dark Mode", fontWeight = FontWeight.SemiBold, color = glass.textPrimary)
                            Text("Pure black & light glass themes", fontSize = 12.sp, color = glass.textSecondary)
                        }
                    }
                    Switch(checked = state.isDarkMode, onCheckedChange = onToggleDark)
                }
                Spacer(Modifier.height(14.dp))
                Text("Default News Scope", fontSize = 12.sp, color = glass.textSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RegionScope.entries.forEach { scope ->
                        val selected = state.selectedRegion == scope
                        FilterChip(
                            selected = selected,
                            onClick = { onRegionChange(scope) },
                            label = { Text(scope.label) },
                            colors = truthChipColors(),
                            border = truthChipBorder(selected)
                        )
                    }
                }
            }
        }

        // Gateway & AI
        item {
            GlassCard {
                Text("Cloudflare Worker Gateway", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Keeps API keys safely on Cloudflare — never inside the APK.",
                    fontSize = 12.sp,
                    color = glass.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = workerDraft,
                    onValueChange = { workerDraft = it },
                    placeholder = { Text("https://truthscan-ai-proxy.<user>.workers.dev") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = truthTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { onUpdateWorkerUrl(workerDraft) }) {
                    Text("Save Worker URL")
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = glass.borderStart)
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gemini Grounded AI", fontWeight = FontWeight.SemiBold, color = glass.textPrimary)
                        Text("Today's AI requests: ${state.dailyGeminiCalls} / 45 safety cap", fontSize = 11.sp, color = glass.textSecondary)
                    }
                    Switch(checked = state.useAiAnalysis, onCheckedChange = onToggleAi)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = geminiDraft,
                    onValueChange = { geminiDraft = it },
                    placeholder = { Text("Optional local Gemini key (device-only)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = truthTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { onUpdateGeminiKey(geminiDraft) }) {
                    Text("Save Local Key")
                }
            }
        }

        // Cache
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("API Response Cache", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                        Text("${state.cacheEntryCount} cached entries • TTL ${state.cacheTtlMinutes} min", fontSize = 12.sp, color = glass.textSecondary)
                    }
                    OutlinedButton(onClick = onClearCache) {
                        Icon(Icons.Rounded.Cached, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Purge")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 15, 30, 60).forEach { mins ->
                        val selected = state.cacheTtlMinutes == mins
                        FilterChip(
                            selected = selected,
                            onClick = { onChangeCacheTtl(mins) },
                            label = { Text("${mins}m") },
                            colors = truthChipColors(),
                            border = truthChipBorder(selected)
                        )
                    }
                }
            }
        }

        // Source Adapters
        item {
            GlassCard {
                Text("Source Integrations (${adapters.size})", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                Spacer(Modifier.height(6.dp))
                adapters.forEach { adapter ->
                    val enabled = state.enabledSources[adapter.id] ?: true
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(adapter.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = glass.textPrimary)
                            Text("${adapter.category.displayName} • ${adapter.regionTag}", fontSize = 11.sp, color = glass.textSecondary)
                        }
                        Switch(checked = enabled, onCheckedChange = { onToggleSource(adapter.id, it) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val glass = LocalGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon = icon, size = 40.dp, iconSize = 20.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = glass.textPrimary)
            Text(subtitle, fontSize = 12.sp, color = glass.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = glass.textSecondary)
    }
}

@Composable
fun DeveloperScreen(onBack: () -> Unit) {
    val glass = LocalGlassPalette.current
    val context = LocalContext.current
    val hasProfileUrl = DeveloperConfig.PROFILE_PICTURE_URL.startsWith("https://", ignoreCase = true)

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = glass.textPrimary)
                }
                Text("Developer", style = MaterialTheme.typography.headlineLarge, color = glass.textPrimary)
            }
        }

        // Clean Production Developer Profile Card
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasProfileUrl) {
                        AsyncImage(
                            model = DeveloperConfig.PROFILE_PICTURE_URL,
                            contentDescription = DeveloperConfig.DEVELOPER_NAME,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(68.dp).clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(glass.iconBadgeFill)
                                .border(1.dp, glass.borderStart, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "SL",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = glass.textPrimary
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(DeveloperConfig.DEVELOPER_NAME, style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
                        Spacer(Modifier.height(3.dp))
                        Text(DeveloperConfig.DEVELOPER_BIO, style = MaterialTheme.typography.bodyMedium, color = glass.textSecondary)
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = glass.borderStart)
                Spacer(Modifier.height(6.dp))
                DeveloperLinkRow(
                    icon = Icons.Rounded.Language,
                    label = "Website",
                    value = DeveloperConfig.DEVELOPER_WEBSITE_DISPLAY
                ) {
                    openExternalUrl(context, DeveloperConfig.DEVELOPER_WEBSITE)
                }
                DeveloperLinkRow(
                    icon = Icons.Rounded.Email,
                    label = "Email",
                    value = DeveloperConfig.DEVELOPER_EMAIL
                ) {
                    openExternalUrl(context, "mailto:${DeveloperConfig.DEVELOPER_EMAIL}")
                }
                DeveloperLinkRow(
                    icon = Icons.Rounded.Code,
                    label = "GitHub",
                    value = DeveloperConfig.DEVELOPER_GITHUB.removePrefix("https://")
                ) {
                    openExternalUrl(context, DeveloperConfig.DEVELOPER_GITHUB)
                }
            }
        }

        // Project Details
        item {
            GlassCard {
                Text("${DeveloperConfig.PROJECT_NAME}  v${DeveloperConfig.PROJECT_VERSION}", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(DeveloperConfig.PROJECT_TAGLINE, style = MaterialTheme.typography.bodyMedium, color = glass.textSecondary)
            }
        }

        item {
            GlassCard {
                Text("Technologies Used", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                Spacer(Modifier.height(6.dp))
                DeveloperConfig.TECHNOLOGIES.forEach { tech ->
                    Text("• $tech", fontSize = 13.sp, color = glass.textSecondary, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
        }

        item {
            GlassCard {
                Text("Source & API Credits", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                Spacer(Modifier.height(6.dp))
                DeveloperConfig.API_CREDITS.forEach { api ->
                    Text("• $api", fontSize = 13.sp, color = glass.textSecondary, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
        }

        item {
            GlassCard {
                Text("Open-Source Acknowledgements", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                Spacer(Modifier.height(6.dp))
                DeveloperConfig.OPEN_SOURCE_ACKNOWLEDGEMENTS.forEach { oss ->
                    Text("• $oss", fontSize = 13.sp, color = glass.textSecondary, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
        }
    }
}

@Composable
private fun DeveloperLinkRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    val glass = LocalGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon = icon, size = 34.dp, iconSize = 17.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 11.sp, color = glass.textSecondary)
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = glass.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = glass.textSecondary)
    }
}

@Composable
fun AboutPrivacyScreen(onBack: () -> Unit) {
    val glass = LocalGlassPalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = glass.textPrimary)
                }
                Text("About & Privacy", style = MaterialTheme.typography.headlineMedium, color = glass.textPrimary)
            }
        }

        item {
            GlassCard {
                Text("Verification Methodology", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "TRUTHSCAN AI queries up to 14 independent public APIs, RSS news feeds, and IFCN-aligned fact-checking websites. It does NOT claim to search the entire internet. Absence of retrieved coverage never produces a FALSE verdict; unconfirmed claims are marked UNVERIFIED or DEVELOPING. When Gemini AI is enabled, it is strictly constrained to cite only retrieved URLs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary
                )
            }
        }

        item {
            GlassCard {
                Text("Privacy & Security", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                Spacer(Modifier.height(6.dp))
                val points = listOf(
                    "Local-First Storage: Scan history, bookmarks, and API cache stay on your device in SQLite.",
                    "Zero Tracking: No analytics SDKs, no ad networks, no account login required.",
                    "On-Device OCR: Screenshot text extraction runs completely offline via Google ML Kit.",
                    "Minimal Permissions: Only INTERNET and ACCESS_NETWORK_STATE are requested.",
                    "HTTPS Enforced: Cleartext HTTP traffic and private/local SSRF links are blocked.",
                    "Zero Hardcoded Secrets: API keys belong exclusively in Cloudflare Worker Secrets."
                )
                points.forEach { p ->
                    Text("• $p", fontSize = 13.sp, color = glass.textSecondary, modifier = Modifier.padding(vertical = 3.dp))
                }
            }
        }

        item {
            GlassCard {
                Text("Free-Tier Limits", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                Spacer(Modifier.height(6.dp))
                val limits = listOf(
                    "Cloudflare Workers Free Tier: 100,000 requests/day.",
                    "Gemini API Free Tier: Subject to Google AI Studio RPM/RPD quotas; local fallback runs automatically if quota is exhausted.",
                    "NewsData.io Free Tier: ~200 credits/day.",
                    "Currents API Free Tier: ~600 requests/day.",
                    "The Guardian Public Test Key: Strict rate limits; register a free developer key for higher volume.",
                    "Public RSS & Fact-Check Feeds: Free public access subject to fair-use caching."
                )
                limits.forEach { l ->
                    Text("• $l", fontSize = 13.sp, color = glass.textSecondary, modifier = Modifier.padding(vertical = 3.dp))
                }
            }
        }
    }
}
