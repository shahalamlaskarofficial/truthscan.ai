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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(glass.bgTop, glass.bgBottom)))
    ) {
        // Ambient futuristic radial glow orbs (hardware-accelerated, zero jank)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val orbAlpha = if (glass.isDark) 0.20f else 0.12f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(TruthColors.ElectricBlue.copy(alpha = orbAlpha), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.10f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.15f, size.height * 0.10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(TruthColors.VioletGlow.copy(alpha = orbAlpha), Color.Transparent),
                    center = Offset(size.width * 0.90f, size.height * 0.35f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.90f, size.height * 0.35f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(TruthColors.CyanHighlight.copy(alpha = orbAlpha * 0.65f), Color.Transparent),
                    center = Offset(size.width * 0.25f, size.height * 0.88f),
                    radius = size.width * 0.58f
                ),
                radius = size.width * 0.58f,
                center = Offset(size.width * 0.25f, size.height * 0.88f)
            )
        }
        content()
    }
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
    val borderBrush = Brush.linearGradient(
        colors = if (accentColor != null) {
            listOf(accentColor.copy(alpha = 0.75f), accentColor.copy(alpha = 0.18f))
        } else {
            listOf(glass.borderStart, glass.borderEnd)
        }
    )

    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Column(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        glass.cardFill,
                        glass.cardFill.copy(alpha = if (glass.isDark) 0.52f else 0.78f)
                    )
                )
            )
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(clickMod)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun GlowActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(16.dp)
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.height(52.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = if (enabled) {
                        Brush.horizontalGradient(listOf(TruthColors.ElectricBlue, TruthColors.VioletGlow))
                    } else {
                        Brush.horizontalGradient(listOf(Color.Gray.copy(0.35f), Color.Gray.copy(0.25f)))
                    },
                    shape = shape
                )
                .border(
                    width = 1.dp,
                    color = TruthColors.CyanHighlight.copy(alpha = if (enabled) 0.5f else 0.1f),
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun VerdictBadge(verdict: Verdict, modifier: Modifier = Modifier) {
    val color = TruthColors.forVerdict(verdict)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.2.dp, color.copy(alpha = 0.75f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = verdict.label,
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 0.8.sp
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
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "sweep"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "pulse"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(148.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f - 8f

                listOf(1f, 0.72f, 0.44f).forEach { factor ->
                    drawCircle(
                        color = TruthColors.CyanHighlight.copy(alpha = 0.22f),
                        radius = r * factor,
                        center = center,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }

                // Rotating sweep arc
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.Transparent,
                            TruthColors.ElectricBlue.copy(alpha = 0.45f),
                            TruthColors.CyanHighlight.copy(alpha = 0.85f)
                        )
                    ),
                    startAngle = angle,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )

                // Orbiting telemetry dot
                val rad = Math.toRadians(angle.toDouble() + 110.0)
                val dotX = center.x + (r * 0.72f) * cos(rad).toFloat()
                val dotY = center.y + (r * 0.72f) * sin(rad).toFloat()
                drawCircle(
                    color = TruthColors.MintAccent.copy(alpha = pulse),
                    radius = 5.dp.toPx(),
                    center = Offset(dotX, dotY)
                )
            }
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = TruthColors.CyanHighlight,
                modifier = Modifier.size(34.dp)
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
            color = TruthColors.CyanHighlight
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
        animationSpec = tween(durationMillis = 850),
        label = "confidenceSweep"
    )

    Box(modifier = modifier.size(118.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx()
            val inset = stroke / 2f + 4f
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            drawArc(
                color = glass.textSecondary.copy(alpha = 0.22f),
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(TruthColors.ElectricBlue, accentColor, TruthColors.CyanHighlight)),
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
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = glass.textPrimary
            )
            Text(
                text = "CONFIDENCE",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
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
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(glass.textSecondary.copy(alpha = 0.16f))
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
                Box(Modifier.weight(related.toFloat() / total).fillMaxSize().background(TruthColors.ElectricBlue))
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
            LegendDot("Related ($related)", TruthColors.ElectricBlue)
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
    accentColor: Color = TruthColors.ElectricBlue,
    onVerifyClick: ((EvidenceItem) -> Unit)? = null
) {
    val glass = LocalGlassPalette.current
    val context = LocalContext.current

    GlassCard(
        cornerRadius = 16.dp,
        accentColor = accentColor.copy(alpha = 0.55f),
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
                fontWeight = FontWeight.SemiBold,
                color = TruthColors.CyanHighlight,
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
        Spacer(Modifier.height(5.dp))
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
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.factCheckRating.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = item.factCheckRating,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
                Text(
                    text = "Verify Claim",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TruthColors.ElectricBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onVerifyClick(item) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun SourceStatusRow(status: SourceExecutionStatus) {
    val glass = LocalGlassPalette.current
    val (color, icon, label) = when (status.state) {
        SourceState.RESPONDED -> Triple(TruthColors.MintAccent, Icons.Rounded.CheckCircle, "${status.itemCount} hits • ${status.latencyMs}ms")
        SourceState.NO_MATCH -> Triple(TruthColors.CyanHighlight, Icons.Rounded.CheckCircle, "Checked (0 hits)")
        SourceState.UNCONFIGURED -> Triple(TruthColors.AmberWarn, Icons.Rounded.WarningAmber, status.detail.ifBlank { "Needs Gateway" })
        SourceState.RATE_LIMITED -> Triple(TruthColors.OrangePartial, Icons.Rounded.HourglassTop, "Rate Limited")
        SourceState.UNAVAILABLE -> Triple(TruthColors.CrimsonFalse, Icons.Rounded.ErrorOutline, status.detail.ifBlank { "Unavailable" })
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(status.sourceName, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = glass.textPrimary)
            Text(status.category.displayName, fontSize = 11.sp, color = glass.textSecondary)
        }
        Text(label, fontSize = 11.sp, color = color, fontWeight = FontWeight.SemiBold)
    }
}

fun openExternalUrl(context: Context, url: String) {
    if (!url.startsWith("https://", ignoreCase = true) && !url.startsWith("http://", ignoreCase = true)) return
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
