package com.truthscan.ai.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.truthscan.ai.data.model.SourceCategory
import com.truthscan.ai.data.model.VerificationReport
import com.truthscan.ai.ui.components.CredibilityArcChart
import com.truthscan.ai.ui.components.EvidenceBalanceBar
import com.truthscan.ai.ui.components.EvidenceItemCard
import com.truthscan.ai.ui.components.GlassCard
import com.truthscan.ai.ui.components.GlowActionButton
import com.truthscan.ai.ui.components.SourceStatusRow
import com.truthscan.ai.ui.components.VerdictBadge
import com.truthscan.ai.ui.theme.LocalGlassPalette
import com.truthscan.ai.ui.theme.TruthColors
import com.truthscan.ai.ui.viewmodel.TruthScanUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ResultScreen(
    state: TruthScanUiState,
    onBack: () -> Unit,
    onToggleBookmark: (String) -> Unit,
    onOpenComparison: () -> Unit,
    onReverify: (VerificationReport) -> Unit
) {
    val glass = LocalGlassPalette.current
    val context = LocalContext.current
    val report = state.currentReport

    if (report == null) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("No verification report loaded.", color = glass.textPrimary)
        }
        return
    }

    val verdictColor = TruthColors.forVerdict(report.verdict)
    val formattedTime = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(report.timestampMs))

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Action Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = glass.textPrimary)
                    }
                    Text("Verification Briefing", style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
                }
                Row {
                    IconButton(onClick = { onToggleBookmark(report.id) }) {
                        Icon(
                            imageVector = if (report.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (report.isBookmarked) TruthColors.CyanHighlight else glass.textPrimary
                        )
                    }
                    IconButton(onClick = { shareReport(context, report) }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = glass.textPrimary)
                    }
                    IconButton(onClick = { onReverify(report) }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Re-verify", tint = glass.textPrimary)
                    }
                }
            }
        }

        // Hero Verdict + Separate Confidence Gauge Card
        item {
            GlassCard(accentColor = verdictColor) {
                Text(
                    text = report.headline,
                    style = MaterialTheme.typography.titleLarge,
                    color = glass.textPrimary
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        VerdictBadge(report.verdict)
                        Spacer(Modifier.height(8.dp))
                        Text(report.verdict.shortDesc, style = MaterialTheme.typography.bodyMedium, color = glass.textSecondary)
                        Spacer(Modifier.height(8.dp))
                        Text("Engine: ${report.analysisEngine}", fontSize = 11.sp, color = TruthColors.CyanHighlight, fontWeight = FontWeight.SemiBold)
                        Text("Verified: $formattedTime", fontSize = 11.sp, color = glass.textSecondary)
                    }
                    Spacer(Modifier.width(12.dp))
                    CredibilityArcChart(
                        confidenceScore = report.confidenceScore,
                        confidenceLabel = report.confidenceLabel,
                        accentColor = verdictColor
                    )
                }
                Spacer(Modifier.height(14.dp))
                EvidenceBalanceBar(
                    supporting = report.supportingEvidence.size,
                    contradicting = report.contradictingEvidence.size,
                    factChecks = report.factCheckReferences.size,
                    related = report.relatedNews.size
                )
                Spacer(Modifier.height(12.dp))
                GlowActionButton(
                    text = "Open Side-by-Side Evidence Comparison",
                    icon = Icons.Rounded.CompareArrows,
                    onClick = onOpenComparison,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Explanation & Misleading Context
        item {
            GlassCard(accentColor = TruthColors.ElectricBlue) {
                Text("Evidence-Based Explanation", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                Spacer(Modifier.height(6.dp))
                Text(report.explanation, style = MaterialTheme.typography.bodyLarge, color = glass.textPrimary)
                if (report.misleadingContext.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.WarningAmber, null, tint = TruthColors.AmberWarn)
                        Spacer(Modifier.width(8.dp))
                        Text(report.misleadingContext, style = MaterialTheme.typography.bodyMedium, color = TruthColors.AmberWarn)
                    }
                }
            }
        }

        // Fact-Check References
        if (report.factCheckReferences.isNotEmpty()) {
            item {
                Text("Fact-Check References (${report.factCheckReferences.size})", style = MaterialTheme.typography.titleMedium, color = TruthColors.VioletGlow)
            }
            items(report.factCheckReferences, key = { "fc_${it.id}" }) { item ->
                EvidenceItemCard(item = item, accentColor = TruthColors.VioletGlow)
            }
        }

        // Supporting Evidence
        if (report.supportingEvidence.isNotEmpty()) {
            item {
                Text("Supporting Evidence (${report.supportingEvidence.size})", style = MaterialTheme.typography.titleMedium, color = TruthColors.MintAccent)
            }
            items(report.supportingEvidence, key = { "sup_${it.id}" }) { item ->
                EvidenceItemCard(item = item, accentColor = TruthColors.MintAccent)
            }
        }

        // Contradicting Evidence
        if (report.contradictingEvidence.isNotEmpty()) {
            item {
                Text("Contradicting Evidence (${report.contradictingEvidence.size})", style = MaterialTheme.typography.titleMedium, color = TruthColors.CrimsonFalse)
            }
            items(report.contradictingEvidence, key = { "con_${it.id}" }) { item ->
                EvidenceItemCard(item = item, accentColor = TruthColors.CrimsonFalse)
            }
        }

        // Related News
        if (report.relatedNews.isNotEmpty()) {
            item {
                Text("Related Coverage & Reference (${report.relatedNews.size})", style = MaterialTheme.typography.titleMedium, color = TruthColors.ElectricBlue)
            }
            items(report.relatedNews, key = { "rel_${it.id}" }) { item ->
                EvidenceItemCard(item = item, accentColor = TruthColors.ElectricBlue)
            }
        }

        // Sources Checked vs Sources Unavailable
        item {
            GlassCard {
                Text("Sources Checked (${report.sourcesChecked.size})", style = MaterialTheme.typography.titleMedium, color = TruthColors.MintAccent)
                Spacer(Modifier.height(6.dp))
                report.sourcesChecked.forEach { SourceStatusRow(it) }

                if (report.sourcesUnavailable.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = glass.textSecondary.copy(alpha = 0.2f))
                    Spacer(Modifier.height(10.dp))
                    Text("Sources Unavailable / Unconfigured (${report.sourcesUnavailable.size})", style = MaterialTheme.typography.titleMedium, color = TruthColors.AmberWarn)
                    Spacer(Modifier.height(6.dp))
                    report.sourcesUnavailable.forEach { SourceStatusRow(it) }
                }
            }
        }
    }
}

@Composable
fun ComparisonScreen(
    report: VerificationReport?,
    onBack: () -> Unit
) {
    val glass = LocalGlassPalette.current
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
                    Text("Evidence Comparison", style = MaterialTheme.typography.headlineMedium, color = glass.textPrimary)
                    Text("Cross-source alignment & date verification", fontSize = 12.sp, color = TruthColors.CyanHighlight)
                }
            }
        }

        if (report == null) {
            item { GlassCard { Text("Run a verification scan to compare sources side-by-side.", color = glass.textSecondary) } }
            return@LazyColumn
        }

        // Source Category Breakdown
        item {
            val all = report.allEvidence
            val apiCount = all.count { it.sourceCategory == SourceCategory.PUBLIC_API || it.sourceCategory == SourceCategory.KEYED_API }
            val rssCount = all.count { it.sourceCategory == SourceCategory.RSS_FEED }
            val fcCount = all.count { it.sourceCategory == SourceCategory.FACT_CHECK_FEED }
            val dates = all.mapNotNull { it.publishedDate.takeIf { d -> d.isNotBlank() } }.distinct().take(6)

            GlassCard(accentColor = TruthColors.CyanHighlight) {
                Text("Independent Source Matrix", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                Spacer(Modifier.height(8.dp))
                EvidenceBalanceBar(
                    supporting = report.supportingEvidence.size,
                    contradicting = report.contradictingEvidence.size,
                    factChecks = report.factCheckReferences.size,
                    related = report.relatedNews.size
                )
                Spacer(Modifier.height(10.dp))
                Text("Source Channels: APIs ($apiCount) • Public RSS ($rssCount) • Fact-Checkers ($fcCount)", fontSize = 12.sp, color = glass.textPrimary)
                if (dates.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Publication Dates Found: ${dates.joinToString(" | ")}", fontSize = 12.sp, color = glass.textSecondary)
                }
            }
        }

        // Side-by-side Supporting vs Contradicting
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassCard(modifier = Modifier.weight(1f), accentColor = TruthColors.MintAccent, contentPadding = PaddingValues(12.dp)) {
                    Text("Supporting (${report.supportingEvidence.size})", fontWeight = FontWeight.Bold, color = TruthColors.MintAccent, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    if (report.supportingEvidence.isEmpty()) {
                        Text("None retrieved", fontSize = 12.sp, color = glass.textSecondary)
                    } else {
                        report.supportingEvidence.take(5).forEach { e ->
                            Text("• ${e.sourceName}: ${e.title}", fontSize = 11.sp, color = glass.textPrimary, modifier = Modifier.padding(bottom = 6.dp))
                        }
                    }
                }
                GlassCard(modifier = Modifier.weight(1f), accentColor = TruthColors.CrimsonFalse, contentPadding = PaddingValues(12.dp)) {
                    Text("Contradicting (${report.contradictingEvidence.size})", fontWeight = FontWeight.Bold, color = TruthColors.CrimsonFalse, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    if (report.contradictingEvidence.isEmpty()) {
                        Text("None retrieved", fontSize = 12.sp, color = glass.textSecondary)
                    } else {
                        report.contradictingEvidence.take(5).forEach { e ->
                            Text("• ${e.sourceName}: ${e.title}", fontSize = 11.sp, color = glass.textPrimary, modifier = Modifier.padding(bottom = 6.dp))
                        }
                    }
                }
            }
        }

        // All distinct sources timeline list
        item {
            Text("All Retrieved Sources (${report.allEvidence.size})", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
        }
        items(report.allEvidence, key = { "cmp_${it.id}" }) { item ->
            EvidenceItemCard(item = item, accentColor = TruthColors.ElectricBlue)
        }
    }
}

private fun shareReport(context: Context, report: VerificationReport) {
    val text = buildString {
        appendLine("TRUTHSCAN AI — Verification Report")
        appendLine("Headline: ${report.headline}")
        appendLine("Verdict: ${report.verdict.label} | Confidence: ${report.confidenceScore}% (${report.confidenceLabel})")
        appendLine("Explanation: ${report.explanation}")
        if (report.factCheckReferences.isNotEmpty()) {
            appendLine("\nFact-Checks:")
            report.factCheckReferences.take(3).forEach { appendLine("- ${it.sourceName}: ${it.url}") }
        }
        if (report.supportingEvidence.isNotEmpty()) {
            appendLine("\nSupporting Sources:")
            report.supportingEvidence.take(3).forEach { appendLine("- ${it.sourceName}: ${it.url}") }
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share Verification Report"))
}
