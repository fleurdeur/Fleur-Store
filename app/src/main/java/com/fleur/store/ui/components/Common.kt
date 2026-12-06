package com.fleur.store.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.fleur.store.data.StoreApp
import com.fleur.store.data.formatCount
import com.fleur.store.ui.AbiLabel
import com.fleur.store.ui.languageColor
import kotlin.math.absoluteValue

@Composable
fun MonogramIcon(app: StoreApp, size: Dp, corner: Dp = size * 0.24f) {
    val seed = app.repo.name.hashCode().absoluteValue
    val hue = (seed % 360).toFloat()
    val base = Color.hsl(hue, 0.42f, 0.58f)
    val deep = Color.hsl((hue + 24f) % 360f, 0.46f, 0.38f)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(base, deep))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = app.repo.name.take(1).uppercase(),
            style = MaterialTheme.typography.displaySmall,
            color = Color.White.copy(alpha = 0.95f),
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun AppIcon(app: StoreApp, size: Dp, modifier: Modifier = Modifier) {
    val motion = LocalMotionEnabled.current
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val iconScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.9f,
        animationSpec = tween(if (motion) 300 else 0),
        label = "iconScale",
    )
    Box(modifier.size(size).graphicsLayer { scaleX = iconScale; scaleY = iconScale }) {
        MonogramIcon(app, size)
        val url = app.iconUrl
        if (!url.isNullOrBlank()) {
            var loaded by remember(url) { mutableStateOf(false) }
            val alpha by animateFloatAsState(
                if (loaded) 1f else 0f,
                tween(if (motion) 320 else 0),
                label = "iconAlpha",
            )
            AsyncImage(
                model = url,
                contentDescription = "${app.repo.name} icon",
                contentScale = ContentScale.Crop,
                onSuccess = { loaded = true },
                onError = { loaded = false },
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(size * 0.24f))
                    .alpha(alpha),
            )
        }
    }
}

@Composable
fun FleurLogo(modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.primary) {
    val animated = if (LocalMotionEnabled.current) {
        modifier.softSway(degrees = 3.5f, periodMs = 4_600).softFloat(amplitude = 1.5.dp, periodMs = 5_400)
    } else {
        modifier
    }
    Icon(
        imageVector = Icons.Rounded.LocalFlorist,
        contentDescription = "Fleur Store",
        tint = tint,
        modifier = animated,
    )
}

@Composable
fun LanguageDot(language: String?, modifier: Modifier = Modifier) {
    Box(
        modifier.size(9.dp).clip(CircleShape).background(Color(languageColor(language))),
    )
}

@Composable
fun LanguageBadge(language: String?, modifier: Modifier = Modifier) {
    Surface(
        color = Color(languageColor(language)).copy(alpha = 0.14f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(50),
        modifier = modifier,
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LanguageDot(language)
            Text(language ?: "Code", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun StarMeta(stars: Int, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.tertiary)
        Spacer(Modifier.width(4.dp))
        Text(formatCount(stars), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun DownloadMeta(downloads: Int, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(4.dp))
        Text(formatCount(downloads), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A short count-up that only runs while decorative motion is enabled. */
@Composable
fun AnimatedCount(
    value: Int,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    if (!LocalMotionEnabled.current) {
        Text(formatCount(value), style = style, color = color, modifier = modifier)
        return
    }
    val animated by animateIntAsState(
        targetValue = value,
        animationSpec = tween(650),
        label = "count",
    )
    Text(formatCount(animated), style = style, color = color, modifier = modifier)
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null, action: (@Composable () -> Unit)? = null, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        action?.invoke()
    }
}

@Composable
fun ShimmerBox(modifier: Modifier = Modifier, shape: RoundedCornerShape = RoundedCornerShape(18.dp)) {
    if (!LocalMotionEnabled.current) {
        Box(modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)))
        return
    }
    val transition = rememberInfiniteTransition(label = "shimmer")
    val pulse = transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(tween(1_200), RepeatMode.Reverse),
        label = "shimmerAlpha",
    )
    Box(
        modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .graphicsLayer { alpha = pulse.value },
    )
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FleurIllustration(Modifier.size(132.dp))
        Spacer(Modifier.height(18.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}

@Composable
fun FleurIllustration(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.primaryContainer
    val tertiary = MaterialTheme.colorScheme.tertiary
    Canvas(modifier) {
        val cx = size.width / 2
        val cy = size.height / 2
        drawCircle(container.copy(alpha = 0.55f), radius = size.minDimension * 0.46f, center = Offset(cx, cy))
        drawCircle(primary.copy(alpha = 0.16f), radius = size.minDimension * 0.34f, center = Offset(cx, cy))
        val petal = size.minDimension * 0.2f
        listOf(-90f, -18f, 54f, 126f, 198f).forEach { angle ->
            val rad = Math.toRadians(angle.toDouble())
            drawCircle(
                color = primary.copy(alpha = 0.75f),
                radius = petal,
                center = Offset(
                    cx + (size.minDimension * 0.16f * kotlin.math.cos(rad)).toFloat(),
                    cy + (size.minDimension * 0.16f * kotlin.math.sin(rad)).toFloat(),
                ),
            )
        }
        drawCircle(tertiary.copy(alpha = 0.8f), radius = petal * 0.42f, center = Offset(cx, cy))
    }
}

@Composable
fun PrimaryPillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(),
        shape = RoundedCornerShape(50),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun StatusPill(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(50),
        modifier = modifier,
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(text, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun AbiNote(abi: String, isRecommended: Boolean) {
    Text(
        AbiLabel(abi),
        style = MaterialTheme.typography.labelMedium,
        color = if (isRecommended) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}