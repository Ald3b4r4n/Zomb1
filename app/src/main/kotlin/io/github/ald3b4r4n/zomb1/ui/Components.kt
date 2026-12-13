package io.github.ald3b4r4n.zomb1.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ald3b4r4n.zomb1.ui.theme.Brand
import io.github.ald3b4r4n.zomb1.ui.theme.LocalZomb1Colors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Emblema do Zomb1: uma serra circular de aço com cubo verde tóxico, uma caveira no
 * centro e respingos de sangue. É o mesmo desenho do ícone (art/generate_icon.py).
 */
@Composable
fun Emblem(size: Dp, modifier: Modifier = Modifier, spinning: Boolean = false) {
    val angle = if (spinning) {
        val t = rememberInfiniteTransition(label = "saw")
        val a by t.animateFloat(0f, 360f, infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart), label = "a")
        a
    } else 0f
    Canvas(modifier.size(size)) { drawEmblem(angle) }
}

fun DrawScope.drawEmblem(bladeAngle: Float = 0f) {
    val s = size.minDimension
    val c = Offset(size.width / 2, size.height / 2)
    // Brilho tóxico atrás da serra
    drawCircle(Brush.radialGradient(listOf(Brand.Toxic.copy(alpha = 0.35f), Color.Transparent), c, s * 0.5f), s * 0.5f, c)

    rotate(bladeAngle, c) {
        val teeth = 18
        val outer = s * 0.46f
        val inner = s * 0.385f
        val blade = Path()
        for (i in 0 until teeth) {
            val a0 = (2 * PI * i / teeth).toFloat()
            val a1 = (2 * PI * (i + 0.62f) / teeth).toFloat()
            val a2 = (2 * PI * (i + 1) / teeth).toFloat()
            val p0 = Offset(c.x + inner * cos(a0), c.y + inner * sin(a0))
            val p1 = Offset(c.x + outer * cos(a1), c.y + outer * sin(a1))
            val p2 = Offset(c.x + inner * 1.02f * cos(a2), c.y + inner * 1.02f * sin(a2))
            if (i == 0) blade.moveTo(p0.x, p0.y) else blade.lineTo(p0.x, p0.y)
            blade.lineTo(p1.x, p1.y)
            blade.lineTo(p2.x, p2.y)
        }
        blade.close()
        drawPath(blade, Brush.linearGradient(listOf(Color(0xFFDDE3E8), Color(0xFF7D8892), Color(0xFFC5CDD3), Color(0xFF5E6870)), Offset(c.x - outer, c.y - outer), Offset(c.x + outer, c.y + outer)))
        drawPath(blade, Color(0xFF2B3036), style = Stroke(s * 0.012f))
        // Furos de alívio da serra
        for (i in 0 until 6) {
            val a = (2 * PI * i / 6 + PI / 6).toFloat()
            drawCircle(Color(0xFF2B3036), s * 0.022f, Offset(c.x + s * 0.33f * cos(a), c.y + s * 0.33f * sin(a)))
        }
    }

    // Cubo verde
    drawCircle(Brush.radialGradient(listOf(Brand.ToxicLight, Brand.Toxic, Brand.ToxicDark), c, s * 0.28f), s * 0.27f, c)
    drawCircle(Color(0xFF16240C), s * 0.27f, c, style = Stroke(s * 0.014f))

    // Caveira
    val bone = Brand.Bone
    val sk = c.copy(y = c.y - s * 0.02f)
    drawCircle(bone, s * 0.145f, sk)
    drawRoundRect(bone, Offset(sk.x - s * 0.09f, sk.y + s * 0.05f), Size(s * 0.18f, s * 0.12f), CornerRadius(s * 0.03f))
    val eye = Color(0xFF101010)
    drawCircle(eye, s * 0.042f, Offset(sk.x - s * 0.055f, sk.y + s * 0.01f))
    drawCircle(eye, s * 0.042f, Offset(sk.x + s * 0.055f, sk.y + s * 0.01f))
    drawCircle(Brand.Toxic, s * 0.014f, Offset(sk.x - s * 0.055f, sk.y + s * 0.012f))
    drawCircle(Brand.Toxic, s * 0.014f, Offset(sk.x + s * 0.055f, sk.y + s * 0.012f))
    val nose = Path().apply {
        moveTo(sk.x, sk.y + s * 0.05f)
        lineTo(sk.x - s * 0.02f, sk.y + s * 0.085f)
        lineTo(sk.x + s * 0.02f, sk.y + s * 0.085f)
        close()
    }
    drawPath(nose, eye)
    for (i in -2..2) {
        val x = sk.x + i * s * 0.03f
        drawLine(eye, Offset(x, sk.y + s * 0.115f), Offset(x, sk.y + s * 0.16f), s * 0.008f, StrokeCap.Round)
    }

    // Sangue sobre os dentes, escorrendo
    val dark = Color(0xFF96121A)
    val rr = s * 0.405f
    val arcTopLeft = Offset(c.x - rr, c.y - rr)
    drawArc(dark, -5f, 85f, false, arcTopLeft, Size(rr * 2, rr * 2), style = Stroke(s * 0.05f))
    drawArc(Brand.Blood, 5f, 55f, false, arcTopLeft, Size(rr * 2, rr * 2), style = Stroke(s * 0.022f))
    for ((ang, len) in listOf(20.0 to 0.16f, 42.0 to 0.22f, 64.0 to 0.12f)) {
        val a = Math.toRadians(ang)
        val x = c.x + rr * cos(a).toFloat()
        val y = c.y + rr * sin(a).toFloat()
        val drip = Path().apply {
            moveTo(x - s * 0.02f, y); lineTo(x + s * 0.02f, y)
            lineTo(x + s * 0.007f, y + s * len); lineTo(x - s * 0.007f, y + s * len); close()
        }
        drawPath(drip, dark)
        drawCircle(dark, s * 0.018f, Offset(x, y + s * len + s * 0.012f))
    }
}

/** Cartão padrão das telas. */
@Composable
fun Card(modifier: Modifier = Modifier, padding: Dp = 18.dp, content: @Composable ColumnScope.() -> Unit) {
    val x = LocalZomb1Colors.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(x.card).border(1.dp, x.cardBorder, shape).padding(padding),
        content = content,
    )
}

@Composable
fun SectionTitle(icon: ImageVector, title: String, subtitle: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = LocalZomb1Colors.current.muted)
        }
    }
}

@Composable
fun ToggleRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, enabled: Boolean = true, accent: Color = MaterialTheme.colorScheme.primary, onChange: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (checked) accent.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(enabled = enabled) { onChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (checked) accent else LocalZomb1Colors.current.muted)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = LocalZomb1Colors.current.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked, onChange, enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = Color.White),
        )
    }
}

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(CircleShape).background(color.copy(alpha = 0.15f)).border(1.dp, color.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) { Text(text, style = MaterialTheme.typography.labelMedium, color = color) }
}

@Composable
fun Progress(value: Float?) {
    val track = LocalZomb1Colors.current.track
    if (value == null) {
        LinearProgressIndicator(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = MaterialTheme.colorScheme.primary, trackColor = track)
    } else {
        LinearProgressIndicator({ value }, Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = MaterialTheme.colorScheme.primary, trackColor = track, gapSize = 0.dp, drawStopIndicator = {})
    }
}

/** Linha de etapas: 1 Sistema · 2 Ambiente · 3 Jogo. */
@Composable
fun Steps(current: Int, done: Set<Int>, labels: List<String>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, label ->
            val n = i + 1
            val ok = n in done
            val active = n == current
            val color = when {
                ok -> Brand.Toxic
                active -> Brand.Rust
                else -> LocalZomb1Colors.current.muted
            }
            Column(Modifier.weight(1f)) {
                Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(color.copy(alpha = if (ok || active) 1f else 0.3f)))
                Spacer(Modifier.height(6.dp))
                Text("$n · $label", style = MaterialTheme.typography.labelMedium, color = color)
            }
        }
    }
}

@Composable
fun Modifier.spin(enabled: Boolean): Modifier {
    if (!enabled) return this
    val t = rememberInfiniteTransition(label = "spin")
    val a by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "a")
    return this.rotate(a)
}

object Format {
    fun bytes(n: Long): String = when {
        n >= 1L shl 30 -> "%.1f GB".format(n / (1L shl 30).toDouble())
        n >= 1L shl 20 -> "%.0f MB".format(n / (1L shl 20).toDouble())
        n >= 1L shl 10 -> "%.0f KB".format(n / 1024.0)
        else -> "$n B"
    }
    fun percent(p: Float) = "${(p * 100).toInt()}%"
}
