package com.truthscan.ai.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.truthscan.ai.data.model.EvidenceItem
import com.truthscan.ai.data.model.SourceExecutionStatus
import com.truthscan.ai.data.model.SourceState
import com.truthscan.ai.data.model.Verdict
import com.truthscan.ai.ui.theme.LocalGlassPalette
import com.truthscan.ai.ui.theme.TruthColors
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlassScaffoldBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    // Pure AMOLED black in dark mode (clean off-white in light mode) — crisp, real-world production surface
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glass.bgTop),
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    accentColor: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val useSemanticTint = accentColor != null &&
        accentColor != TruthColors.ElectricBlue &&
        accentColor != TruthColors.CyanHighlight

    val borderBrush = Brush.verticalGradient(
        colors = if (useSemanticTint) {
            listOf(accentColor!!.copy(alpha = 0.42f), glass.borderEnd)
        } else {
            listOf(glass.borderStart, glass.borderEnd)
        }
    )

    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Column(
        modifier = modifier
            .clip(shape)
            .background(glass.cardFill)
            .border(width = 0.9.dp, brush = borderBrush, shape = shape)
            .then(clickMod)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun IconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp
) {
    val glass = LocalGlassPalette.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(glass.iconBadgeFill),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: glass.textPrimary,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GlowActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val glass = LocalGlassPalette.current
    val shape = RoundedCornerShape(50)
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = glass.ctaBackground,
            contentColor = glass.ctaContent,
            disabledContainerColor = glass.elevatedFill,
            disabledContentColor = glass.textSecondary
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = modifier.height(50.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun truthTextFieldColors(): TextFieldColors {
    val glass = LocalGlassPalette.current
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = glass.elevatedFill,
        unfocusedContainerColor = glass.elevatedFill,
        focusedBorderColor = glass.textPrimary,
        unfocusedBorderColor = glass.borderStart,
        focusedTextColor = glass.textPrimary,
        unfocusedTextColor = glass.textPrimary,
        focusedPlaceholderColor = glass.textSecondary,
        unfocusedPlaceholderColor = glass.textSecondary,
        focusedLabelColor = glass.textPrimary,
        unfocusedLabelColor = glass.textSecondary,
        cursorColor = glass.textPrimary
    )
}

@Composable
fun truthChipColors(): SelectableChipColors {
    val glass = LocalGlassPalette.current
    return FilterChipDefaults.filterChipColors(
        containerColor = glass.elevatedFill,
        labelColor = glass.textSecondary,
        iconColor = glass.textSecondary,
        selectedContainerColor = if (glass.isDark) Color(0xFF28282D) else Color(0xFFE5E5EA),
        selectedLabelColor = glass.textPrimary,
        selectedLeadingIconColor = glass.textPrimary
    )
}

@Composable
fun truthChipBorder(selected: Boolean): BorderStroke {
    val glass = LocalGlassPalette.current
    return BorderStroke(
        width = if (selected) 1.dp else 0.8.dp,
        color = if (selected) glass.textPrimary.copy(alpha = 0.85f) else glass.borderStart
    )
}

@Composable
fun VerdictBadge(verdict: Verdict, modifier: Modifier = Modifier) {
    val color = TruthColors.forVerdict(verdict)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = verdict.label,
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.6.sp
            )
        }
    }
}

@Composable
fun RadarScanIndicator(
    progressText: String,
    completedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    val infinite = rememberInfiniteTransition(label = "radar")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "sweep"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
        label = "pulse"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(132.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f - 8f

                listOf(1f, 0.72f, 0.44f).forEach { factor ->
                    drawCircle(
                        color = glass.textPrimary.copy(alpha = 0.12f),
                        radius = r * factor,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.Transparent,
                            glass.textPrimary.copy(alpha = 0.25f),
                            glass.textPrimary.copy(alpha = 0.9f)
                        )
                    ),
                    startAngle = angle,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                val rad = Math.toRadians(angle.toDouble() + 100.0)
                val dotX = center.x + (r * 0.72f) * cos(rad).toFloat()
                val dotY = center.y + (r * 0.72f) * sin(rad).toFloat()
                drawCircle(
                    color = TruthColors.MintAccent.copy(alpha = pulse),
                    radius = 4.dp.toPx(),
                    center = Offset(dotX, dotY)
                )
            }
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = glass.textPrimary,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = progressText,
            style = MaterialTheme.typography.titleMedium,
            color = glass.textPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Sources checked: $completedCount / $totalCount",
            style = MaterialTheme.typography.bodyMedium,
            color = glass.textSecondary
        )
    }
}

@Composable
fun CredibilityArcChart(
    confidenceScore: Int,
    confidenceLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    val animatedSweep by animateFloatAsState(
        targetValue = (confidenceScore.coerceIn(0, 100) / 100f) * 240f,
        animationSpec = tween(durationMillis = 800),
        label = "confidenceSweep"
    )

    Box(modifier = modifier.size(114.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val inset = stroke / 2f + 4f
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            drawArc(
                color = glass.textSecondary.copy(alpha = 0.2f),
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = accentColor,
                startAngle = 150f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$confidenceScore%",
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = glass.textPrimary
            )
            Text(
                text = "CONFIDENCE",
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                color = glass.textSecondary
            )
            Text(
                text = confidenceLabel.replace(" Confidence", ""),
                fontSize = 10.sp,
                color = accentColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun EvidenceBalanceBar(
    supporting: Int,
    contradicting: Int,
    factChecks: Int,
    related: Int,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    val total = (supporting + contradicting + factChecks + related).coerceAtLeast(1)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(glass.elevatedFill)
        ) {
            if (supporting > 0) {
                Box(Modifier.weight(supporting.toFloat() / total).fillMaxSize().background(TruthColors.MintAccent))
            }
            if (factChecks > 0) {
                Box(Modifier.weight(factChecks.toFloat() / total).fillMaxSize().background(TruthColors.VioletGlow))
            }
            if (contradicting > 0) {
                Box(Modifier.weight(contradicting.toFloat() / total).fillMaxSize().background(TruthColors.CrimsonFalse))
            }
            if (related > 0) {
                Box(Modifier.weight(related.toFloat() / total).fillMaxSize().background(TruthColors.SlateNeutral))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LegendDot("Support ($supporting)", TruthColors.MintAccent)
            LegendDot("Fact-Check ($factChecks)", TruthColors.VioletGlow)
            LegendDot("Contra ($contradicting)", TruthColors.CrimsonFalse)
            LegendDot("Related ($related)", TruthColors.SlateNeutral)
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val glass = LocalGlassPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 11.sp, color = glass.textSecondary)
    }
}

@Composable
fun EvidenceItemCard(
    item: EvidenceItem,
    accentColor: Color = TruthColors.SlateNeutral,
    onVerifyClick: ((EvidenceItem) -> Unit)? = null
) {
    val glass = LocalGlassPalette.current
    val context = LocalContext.current

    GlassCard(
        cornerRadius = 18.dp,
        accentColor = null,
        contentPadding = PaddingValues(14.dp),
        onClick = { openExternalUrl(context, item.url) }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${item.sourceName}  •  ${item.sourceCategory.displayName}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = glass.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open source",
                tint = glass.textSecondary,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = glass.textPrimary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        if (item.snippet.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = item.snippet,
                style = MaterialTheme.typography.bodyMedium,
                color = glass.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.factCheckRating.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accentColor.copy(alpha = 0.14f),
                        border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = item.factCheckRating,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                if (item.publishedDate.isNotBlank()) {
                    Text(
                        text = item.publishedDate,
                        fontSize = 11.sp,
                        color = glass.textSecondary
                    )
                }
            }
            if (onVerifyClick != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = glass.ctaBackground,
                    modifier = Modifier.clickable { onVerifyClick(item) }
                ) {
                    Text(
                        text = "Verify",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = glass.ctaContent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SourceStatusRow(status: SourceExecutionStatus) {
    val glass = LocalGlassPalette.current
    val (color, icon, label) = when (status.state) {
        SourceState.RESPONDED -> Triple(TruthColors.MintAccent, Icons.Rounded.CheckCircle, "${status.itemCount} hits • ${status.latencyMs}ms")
        SourceState.NO_MATCH -> Triple(glass.textSecondary, Icons.Rounded.CheckCircle, "Checked (0 hits)")
        SourceState.UNCONFIGURED -> Triple(TruthColors.AmberWarn, Icons.Rounded.WarningAmber, status.detail.ifBlank { "Needs Gateway" })
        SourceState.RATE_LIMITED -> Triple(TruthColors.OrangePartial, Icons.Rounded.HourglassTop, "Rate Limited")
        SourceState.UNAVAILABLE -> Triple(TruthColors.CrimsonFalse, Icons.Rounded.ErrorOutline, status.detail.ifBlank { "Unavailable" })
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(status.sourceName, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = glass.textPrimary)
            Text(status.category.displayName, fontSize = 11.sp, color = glass.textSecondary)
        }
        Text(label, fontSize = 11.sp, color = color, fontWeight = FontWeight.Medium)
    }
}

fun openExternalUrl(context: Context, url: String) {
    if (!url.startsWith("https://", ignoreCase = true) && !url.startsWith("http://", ignoreCase = true) && !url.startsWith("mailto:", ignoreCase = true)) return
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
