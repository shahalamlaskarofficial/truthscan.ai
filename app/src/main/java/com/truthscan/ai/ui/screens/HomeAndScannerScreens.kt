package com.truthscan.ai.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.truthscan.ai.data.model.RegionScope
import com.truthscan.ai.data.model.VerificationReport
import com.truthscan.ai.domain.ClaimAnalyzer
import com.truthscan.ai.ui.components.GlassCard
import com.truthscan.ai.ui.components.GlowActionButton
import com.truthscan.ai.ui.components.RadarScanIndicator
import com.truthscan.ai.ui.components.SourceStatusRow
import com.truthscan.ai.ui.components.VerdictBadge
import com.truthscan.ai.ui.navigation.Routes
import com.truthscan.ai.ui.theme.LocalGlassPalette
import com.truthscan.ai.ui.theme.TruthColors
import com.truthscan.ai.ui.viewmodel.TruthScanUiState

@Composable
fun HomeScreen(
    state: TruthScanUiState,
    onNavigate: (String) -> Unit,
    onQuickVerify: (String) -> Unit,
    onOpenReport: (VerificationReport) -> Unit
) {
    val glass = LocalGlassPalette.current
    val clipboard = LocalClipboardManager.current
    var quickInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Futuristic Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(TruthColors.ElectricBlue, TruthColors.VioletGlow))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("TRUTHSCAN AI", style = MaterialTheme.typography.headlineMedium, color = glass.textPrimary)
                        Text("Evidence Intelligence Engine", fontSize = 12.sp, color = TruthColors.CyanHighlight)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { onNavigate(Routes.HISTORY) }) {
                        Icon(Icons.Rounded.History, contentDescription = "History", tint = glass.textPrimary)
                    }
                    IconButton(onClick = { onNavigate(Routes.DEVELOPER) }) {
                        Icon(Icons.Rounded.Person, contentDescription = "Developer", tint = glass.textPrimary)
                    }
                    IconButton(onClick = { onNavigate(Routes.SETTINGS) }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = glass.textPrimary)
                    }
                }
            }
        }

        // Quick Verification Bar
        item {
            GlassCard(accentColor = TruthColors.ElectricBlue) {
                Text("Instant Fact Verification", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Paste a headline, suspicious forward, or article URL to cross-check across ${state.totalActiveSources} sources.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = quickInput,
                    onValueChange = { quickInput = it },
                    placeholder = { Text("Paste headline, claim, or https:// link...") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    trailingIcon = {
                        IconButton(onClick = {
                            clipboard.getText()?.text?.let { quickInput = it }
                        }) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste")
                        }
                    }
                )
                Spacer(Modifier.height(10.dp))
                if (state.isScanning) {
                    RadarScanIndicator(
                        progressText = state.scanProgressMessage,
                        completedCount = state.liveSourceProgress.size,
                        totalCount = state.totalActiveSources
                    )
                } else {
                    GlowActionButton(
                        text = "Verify Across Live Sources",
                        icon = Icons.Rounded.Radar,
                        enabled = quickInput.trim().length >= 4,
                        onClick = { onQuickVerify(quickInput) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 4 Specialized Verification Tools Grid
        item {
            Text("Verification Modules", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickModuleTile(
                    title = "URL Inspector",
                    subtitle = "HTTPS & Article Check",
                    icon = Icons.Rounded.Link,
                    accent = TruthColors.CyanHighlight,
                    onClick = { onNavigate(Routes.URL_VERIFY) },
                    modifier = Modifier.weight(1f)
                )
                QuickModuleTile(
                    title = "Claim & Article",
                    subtitle = "Full Text Analysis",
                    icon = Icons.Rounded.Article,
                    accent = TruthColors.ElectricBlue,
                    onClick = { onNavigate(Routes.CLAIM_VERIFY) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickModuleTile(
                    title = "Screenshot OCR",
                    subtitle = "Offline On-Device Scan",
                    icon = Icons.Rounded.DocumentScanner,
                    accent = TruthColors.VioletGlow,
                    onClick = { onNavigate(Routes.OCR) },
                    modifier = Modifier.weight(1f)
                )
                QuickModuleTile(
                    title = "Live Web Search",
                    subtitle = "India & Global Feeds",
                    icon = Icons.Rounded.TravelExplore,
                    accent = TruthColors.MintAccent,
                    onClick = { onNavigate(Routes.LIVE_SEARCH) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Telemetry Status Strip
        item {
            GlassCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Source Network Ready", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = glass.textPrimary)
                        Text(
                            "${state.totalActiveSources} adapters active • ${state.history.size} saved reports • ${state.cacheEntryCount} cached",
                            fontSize = 12.sp,
                            color = glass.textSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(TruthColors.MintAccent)
                    )
                }
            }
        }

        // Recent Scans
        if (state.history.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Verifications", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                    Text(
                        "View All",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TruthColors.CyanHighlight,
                        modifier = Modifier.clickable { onNavigate(Routes.HISTORY) }
                    )
                }
            }
            items(state.history.take(4), key = { it.id }) { report ->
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
                        Text("${report.confidenceScore}% conf.", fontSize = 12.sp, color = glass.textSecondary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = report.headline,
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${report.sourcesChecked.size} sources checked • ${report.analysisEngine}",
                        fontSize = 11.sp,
                        color = glass.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    GlassCard(
        modifier = modifier,
        accentColor = accent,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = glass.textPrimary)
        Text(subtitle, fontSize = 11.sp, color = glass.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun ScannerScreen(
    state: TruthScanUiState,
    onRegionChange: (RegionScope) -> Unit,
    onToggleAi: (Boolean) -> Unit,
    onClearError: () -> Unit,
    onStartScan: (String, String) -> Unit,
    onNavigate: (String) -> Unit
) {
    val glass = LocalGlassPalette.current
    val clipboard = LocalClipboardManager.current
    var input by remember { mutableStateOf("") }

    LaunchedEffect(state.pendingScanInput) {
        if (state.pendingScanInput.isNotBlank()) {
            input = state.pendingScanInput
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("AI News Scanner", style = MaterialTheme.typography.headlineMedium, color = glass.textPrimary)
            Text(
                "Auto-detects URLs, headlines, or full articles and verifies against live independent sources.",
                style = MaterialTheme.typography.bodyMedium,
                color = glass.textSecondary
            )
        }

        if (state.errorBanner != null) {
            item {
                GlassCard(accentColor = TruthColors.CrimsonFalse, onClick = onClearError) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = TruthColors.CrimsonFalse)
                        Spacer(Modifier.width(8.dp))
                        Text(state.errorBanner, color = glass.textPrimary, fontSize = 13.sp)
                    }
                }
            }
        }

        item {
            GlassCard(accentColor = TruthColors.CyanHighlight) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Headline, claim, article, or URL") },
                    modifier = Modifier.fillMaxWidth().height(140.dp),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = false,
                        onClick = { clipboard.getText()?.text?.let { input = it } },
                        label = { Text("Paste") },
                        leadingIcon = { Icon(Icons.Rounded.ContentPaste, null, Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = false,
                        onClick = { onNavigate(Routes.OCR) },
                        label = { Text("Scan Screenshot") },
                        leadingIcon = { Icon(Icons.Rounded.DocumentScanner, null, Modifier.size(16.dp)) }
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text("News Scope", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = glass.textSecondary)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RegionScope.entries.forEach { scope ->
                        FilterChip(
                            selected = state.selectedRegion == scope,
                            onClick = { onRegionChange(scope) },
                            label = { Text(scope.label) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gemini Grounded Analysis", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = glass.textPrimary)
                        Text("Falls back to Local Evidence Engine if unconfigured", fontSize = 11.sp, color = glass.textSecondary)
                    }
                    Switch(checked = state.useAiAnalysis, onCheckedChange = onToggleAi)
                }

                Spacer(Modifier.height(12.dp))
                GlowActionButton(
                    text = if (state.isScanning) "Scanning Sources..." else "Run Deep Verification",
                    icon = Icons.Rounded.Radar,
                    enabled = !state.isScanning && input.trim().length >= 4,
                    onClick = {
                        val type = if (input.length > 260) "ARTICLE" else "CLAIM"
                        onStartScan(input, type)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (state.isScanning || state.liveSourceProgress.isNotEmpty()) {
            item {
                GlassCard(accentColor = TruthColors.VioletGlow) {
                    if (state.isScanning) {
                        RadarScanIndicator(
                            progressText = state.scanProgressMessage,
                            completedCount = state.liveSourceProgress.size,
                            totalCount = state.totalActiveSources
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    Text("Live Source Telemetry", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    state.liveSourceProgress.forEach { st ->
                        SourceStatusRow(st)
                    }
                }
            }
        }
    }
}

@Composable
fun UrlVerifyScreen(
    state: TruthScanUiState,
    onBack: () -> Unit,
    onInspectUrl: (String) -> Unit,
    onVerifyArticle: (String, String, String) -> Unit
) {
    val glass = LocalGlassPalette.current
    var urlInput by remember { mutableStateOf("") }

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
                    Text("URL Verification", style = MaterialTheme.typography.headlineMedium, color = glass.textPrimary)
                    Text("Link safety audit & article claim extraction", fontSize = 12.sp, color = TruthColors.CyanHighlight)
                }
            }
        }

        item {
            GlassCard(accentColor = TruthColors.CyanHighlight) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Enter news article URL (https://...)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(12.dp))
                GlowActionButton(
                    text = if (state.isExtractingUrl) "Inspecting & Extracting..." else "Inspect URL & Fetch Metadata",
                    icon = Icons.Rounded.Security,
                    enabled = !state.isExtractingUrl && urlInput.isNotBlank(),
                    onClick = { onInspectUrl(urlInput) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        state.urlSecurityReport?.let { sec ->
            item {
                val accent = if (!sec.isValid) TruthColors.CrimsonFalse else if (sec.warnings.isNotEmpty()) TruthColors.AmberWarn else TruthColors.MintAccent
                GlassCard(accentColor = accent) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (!sec.isValid) Icons.Rounded.ErrorOutline else if (sec.warnings.isNotEmpty()) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = accent
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (!sec.isValid) "Link Blocked" else "Domain: ${sec.host}",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    if (sec.blockedReason != null) {
                        Text(sec.blockedReason, color = TruthColors.CrimsonFalse, fontSize = 13.sp)
                    } else if (sec.warnings.isEmpty()) {
                        Text("HTTPS verified. No phishing, punycode, or private-network anomalies detected.", color = TruthColors.MintAccent, fontSize = 13.sp)
                    } else {
                        sec.warnings.forEach { w ->
                            Text("• $w", color = TruthColors.AmberWarn, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        state.extractedArticle?.let { article ->
            item {
                GlassCard(accentColor = TruthColors.ElectricBlue) {
                    Text(article.siteName.ifBlank { "Extracted Web Page" }, fontSize = 12.sp, color = TruthColors.CyanHighlight, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(article.title, style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
                    if (article.publishedDate.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Published: ${article.publishedDate}", fontSize = 11.sp, color = glass.textSecondary)
                    }
                    if (article.bodyPreview.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(article.bodyPreview, style = MaterialTheme.typography.bodyMedium, color = glass.textSecondary, maxLines = 6, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(12.dp))
                    GlowActionButton(
                        text = if (state.isScanning) "Verifying..." else "Verify Extracted Story",
                        icon = Icons.Rounded.Radar,
                        enabled = !state.isScanning,
                        onClick = {
                            onVerifyArticle("${article.title}. ${article.description}", article.url, article.title)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun ClaimVerifyScreen(
    state: TruthScanUiState,
    onBack: () -> Unit,
    onRegionChange: (RegionScope) -> Unit,
    onVerifyClaim: (String, String) -> Unit
) {
    val glass = LocalGlassPalette.current
    var text by remember { mutableStateOf("") }
    val preview = remember(text) { if (text.trim().length >= 12) ClaimAnalyzer.analyze(text) else null }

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
                    Text("Text & Claim Verification", style = MaterialTheme.typography.headlineMedium, color = glass.textPrimary)
                    Text("Paste complete articles, WhatsApp forwards, or claims", fontSize = 12.sp, color = TruthColors.CyanHighlight)
                }
            }
        }

        item {
            GlassCard(accentColor = TruthColors.ElectricBlue) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Paste complete article or suspicious claim") },
                    modifier = Modifier.fillMaxWidth().height(190.dp),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${text.trim().split(Regex("\\s+")).count { it.isNotBlank() }} words",
                    fontSize = 11.sp,
                    color = glass.textSecondary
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
                Spacer(Modifier.height(12.dp))
                GlowActionButton(
                    text = if (state.isScanning) "Analyzing..." else "Investigate Claim",
                    icon = Icons.Rounded.Radar,
                    enabled = !state.isScanning && text.trim().length >= 8,
                    onClick = {
                        val type = if (text.length > 260) "ARTICLE" else "CLAIM"
                        onVerifyClaim(text, type)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (preview != null) {
            item {
                GlassCard(accentColor = TruthColors.VioletGlow) {
                    Text("Live Claim Extraction Preview", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text("Central Claim:", fontSize = 11.sp, color = TruthColors.CyanHighlight, fontWeight = FontWeight.Bold)
                    Text(preview.centralClaim, style = MaterialTheme.typography.bodyMedium, color = glass.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text("Extracted Keywords:", fontSize = 11.sp, color = TruthColors.CyanHighlight, fontWeight = FontWeight.Bold)
                    Text(preview.keywords.joinToString("  •  "), fontSize = 12.sp, color = glass.textSecondary)
                }
            }
        }
    }
}
