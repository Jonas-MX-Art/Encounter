package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.LocationHelper
import com.example.data.PublicProfile
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.PulseViolet
import com.example.ui.theme.StatusAway
import com.example.ui.theme.StatusEncrypted
import com.example.ui.theme.StatusOnline
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PulsoAvatar(
    name: String,
    photoUrl: String?,
    size: Dp = 56.dp,
    onlineStatus: String = "online",
    showStatus: Boolean = true,
    verified: Boolean = false,
) {
    val initials = name.trim().split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }.ifBlank { "P" }
    val statusColor = when (onlineStatus) {
        "online" -> StatusOnline
        "away" -> StatusAway
        else -> MaterialTheme.colorScheme.outline
    }
    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(PulseCoral, PulseViolet))),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            if (!photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        if (showStatus) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.27f).coerceAtLeast(12.dp))
                    .clip(CircleShape)
                    .background(statusColor)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
            )
        }
        if (verified) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = "Verified",
                tint = PulseAmber,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size((size * 0.3f).coerceAtLeast(14.dp))
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
            )
        }
    }
}

@Composable
fun E2eeBadge(label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = StatusEncrypted.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = label,
                tint = StatusEncrypted,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = StatusEncrypted)
        }
    }
}

@Composable
fun TierPill(tier: String) {
    val color = when (tier) {
        "PRO" -> PulseAmber
        "PLUS" -> PulseViolet
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = tier,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun SectionHeader(title: String, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        trailing?.invoke()
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction, shape = RoundedCornerShape(14.dp)) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun SparklineChart(
    values: List<Float>,
    lineColor: Color = PulseCoral,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(110.dp),
) {
    val safeValues = if (values.size >= 2) values else listOf(0.2f, 0.4f, 0.35f, 0.7f)
    val maxVal = (safeValues.maxOrNull() ?: 1f).coerceAtLeast(1f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 12f
        val step = (w - pad * 2) / (safeValues.size - 1).coerceAtLeast(1)

        // Subtle horizontal guides
        for (i in 0..2) {
            val y = pad + (h - pad * 2) * (i / 2f)
            drawLine(
                color = lineColor.copy(alpha = 0.12f),
                start = Offset(pad, y),
                end = Offset(w - pad, y),
                strokeWidth = 1.5f,
            )
        }

        val path = Path()
        val fillPath = Path()
        safeValues.forEachIndexed { idx, v ->
            val x = pad + idx * step
            val y = h - pad - ((v / maxVal) * (h - pad * 2))
            if (idx == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, h - pad)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == safeValues.lastIndex) {
                fillPath.lineTo(x, h - pad)
                fillPath.close()
            }
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)),
        )
        drawPath(path = path, color = lineColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
        safeValues.forEachIndexed { idx, v ->
            val x = pad + idx * step
            val y = h - pad - ((v / maxVal) * (h - pad * 2))
            drawCircle(color = lineColor, radius = 6f, center = Offset(x, y))
        }
    }
}

@Composable
fun BarDistributionChart(
    items: List<Triple<String, Int, Color>>,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val maxVal = (items.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { (label, count, color) ->
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        count.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = color,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                ) {
                    drawRoundRect(
                        color = color.copy(alpha = 0.16f),
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                    val fraction = (count.toFloat() / maxVal).coerceIn(0.05f, 1f)
                    drawRoundRect(
                        color = color,
                        size = Size(size.width * fraction, size.height),
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                }
            }
        }
    }
}

@Composable
fun LiveRadarCanvas(
    myLat: Double,
    myLon: Double,
    profiles: List<PublicProfile>,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(290.dp),
) {
    val transition = rememberInfiniteTransition(label = "radar")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep",
    )
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(surfaceColor),
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = minOf(size.width, size.height) * 0.44f

        listOf(0.33f, 0.66f, 1f).forEach { factor ->
            drawCircle(
                color = PulseCoral.copy(alpha = 0.22f),
                radius = maxR * factor,
                center = center,
                style = Stroke(width = 2f),
            )
        }
        drawLine(
            color = PulseCoral.copy(alpha = 0.12f),
            start = Offset(center.x - maxR, center.y),
            end = Offset(center.x + maxR, center.y),
            strokeWidth = 1.5f,
        )
        drawLine(
            color = PulseCoral.copy(alpha = 0.12f),
            start = Offset(center.x, center.y - maxR),
            end = Offset(center.x, center.y + maxR),
            strokeWidth = 1.5f,
        )

        drawArc(
            brush = Brush.radialGradient(
                listOf(PulseCoral.copy(alpha = 0.32f), Color.Transparent),
                center = center,
                radius = maxR,
            ),
            startAngle = sweep,
            sweepAngle = 55f,
            useCenter = true,
            topLeft = Offset(center.x - maxR, center.y - maxR),
            size = Size(maxR * 2, maxR * 2),
        )

        // Center dot = current user
        drawCircle(color = PulseAmber, radius = 11f, center = center)
        drawCircle(color = Color.White, radius = 5f, center = center)

        profiles.forEachIndexed { idx, p ->
            val distKm = LocationHelper.haversineKm(myLat, myLon, p.latitude, p.longitude)
            val norm = (distKm / 30.0).coerceIn(0.18, 0.94).toFloat()
            val angle = Math.toRadians(((idx * 73 + p.userId.hashCode()) % 360).toDouble())
            val pt = Offset(
                center.x + (cos(angle) * maxR * norm).toFloat(),
                center.y + (sin(angle) * maxR * norm).toFloat(),
            )
            val dotColor = if (p.onlineStatus == "online") StatusOnline else PulseViolet
            drawCircle(color = dotColor.copy(alpha = 0.25f), radius = 18f, center = pt)
            drawCircle(color = dotColor, radius = 8f, center = pt)
        }
    }
}
