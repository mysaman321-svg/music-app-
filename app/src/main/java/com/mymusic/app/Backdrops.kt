package com.mymusic.app

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

// Painted scenes for the colour palettes. ang goes 0..2*PI and then loops.
fun DrawScope.drawScenery(palette: Int, ang: Float) {
    when (palette) {
        1 -> moonlit(ang)
        2 -> midnight(ang)
        3 -> tulip(ang)
        4 -> roseGarden(ang)
    }
}

// Same number every time for the same i and k, so stars stay in place.
private fun rnd(i: Int, k: Int): Float {
    val v = sin(i * 12.9898f + k * 78.233f) * 43758.547f
    return v - floor(v)
}

private fun DrawScope.stars(count: Int, maxY: Float, ang: Float, color: Color) {
    for (i in 0 until count) {
        val x = rnd(i, 1) * size.width
        val y = rnd(i, 2) * maxY
        val r = (0.6f + rnd(i, 3) * 1.4f).dp.toPx()
        val twinkle = 0.55f + 0.45f * sin(ang * (1 + i % 3) + i)
        drawCircle(color.copy(alpha = (0.25f + 0.6f * rnd(i, 4)) * twinkle), r, Offset(x, y))
    }
}

private fun DrawScope.sparkle(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticBezierTo(c.x, c.y, c.x + r, c.y)
        quadraticBezierTo(c.x, c.y, c.x, c.y + r)
        quadraticBezierTo(c.x, c.y, c.x - r, c.y)
        quadraticBezierTo(c.x, c.y, c.x, c.y - r)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.cloud(cx: Float, cy: Float, r: Float, color: Color) {
    drawCircle(color, r, Offset(cx, cy))
    drawCircle(color, r * 0.8f, Offset(cx - r * 0.9f, cy + r * 0.25f))
    drawCircle(color, r * 0.85f, Offset(cx + r * 0.95f, cy + r * 0.2f))
    drawCircle(color, r * 0.6f, Offset(cx - r * 1.6f, cy + r * 0.45f))
    drawCircle(color, r * 0.65f, Offset(cx + r * 1.7f, cy + r * 0.4f))
    drawRect(color, Offset(cx - r * 1.7f, cy + r * 0.4f), Size(r * 3.4f, r * 0.8f))
}

// A bright streak that crosses the sky. slot shifts when it happens and where.
private fun DrawScope.shootingStar(ang: Float, slot: Int, color: Color) {
    val cycle = ang / (2f * PI.toFloat()) + slot * 0.5f
    val t = cycle - floor(cycle)
    if (t > 0.22f) return
    val k = t / 0.22f
    val w = size.width
    val h = size.height
    val dx = -w * 0.35f
    val dy = h * 0.14f
    val head = Offset(w * (0.55f + 0.4f * rnd(slot, 11)) + dx * k, h * (0.05f + 0.2f * rnd(slot, 12)) + dy * k)
    val tail = Offset(head.x - dx * 0.35f, head.y - dy * 0.35f)
    val fade = sin(k * PI.toFloat())
    drawLine(
        Brush.linearGradient(
            listOf(Color.Transparent, color.copy(alpha = 0.9f * fade)),
            start = tail, end = head
        ),
        tail, head, 2.dp.toPx(), StrokeCap.Round
    )
    drawCircle(color.copy(alpha = fade), 2.5.dp.toPx(), head)
}

// A butterfly that drifts around and flaps.
private fun DrawScope.butterfly(ang: Float, wing: Color, body: Color) {
    val w = size.width
    val h = size.height
    val c = Offset(w * (0.5f + 0.32f * sin(ang)), h * (0.3f + 0.1f * sin(ang * 2f + 1f)))
    val flap = 0.25f + 0.75f * abs(sin(ang * 30f))
    val r = 14.dp.toPx()
    rotate(cos(ang) * 18f, c) {
        drawOval(wing, Offset(c.x - r * 1.5f * flap, c.y - r * 1.0f), Size(r * 1.5f * flap, r * 1.5f))
        drawOval(wing, Offset(c.x, c.y - r * 1.0f), Size(r * 1.5f * flap, r * 1.5f))
        drawOval(wing.copy(alpha = wing.alpha * 0.8f), Offset(c.x - r * 1.0f * flap, c.y + r * 0.1f), Size(r * 1.0f * flap, r * 1.0f))
        drawOval(wing.copy(alpha = wing.alpha * 0.8f), Offset(c.x, c.y + r * 0.1f), Size(r * 1.0f * flap, r * 1.0f))
        drawLine(body, Offset(c.x, c.y - r * 0.9f), Offset(c.x, c.y + r * 0.9f), 2.dp.toPx(), StrokeCap.Round)
    }
}

// Petals that fall slowly, sway and turn.
private fun DrawScope.petals(ang: Float, count: Int, color: Color, seed: Int) {
    val w = size.width
    val h = size.height
    for (i in 0 until count) {
        val x = rnd(i, 21 + seed) * w + sin(ang * 2f + i) * 18.dp.toPx()
        val y = (rnd(i, 22 + seed) * h + ang / (2f * PI.toFloat()) * h) % h
        val s = (5f + rnd(i, 23) * 6f).dp.toPx()
        rotate(ang * 57.2958f * 2f + i * 47f, Offset(x, y)) {
            drawOval(
                color.copy(alpha = 0.35f + 0.4f * rnd(i, 24)),
                Offset(x - s * 0.5f, y - s), Size(s, s * 2f)
            )
        }
    }
}

// Crescent moon, stars and soft clouds.
private fun DrawScope.moonlit(ang: Float) {
    val w = size.width
    val h = size.height
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFF1B1720), Color(0xFF2A222B), Color(0xFF3A2D30)))
    )
    stars(70, h * 0.6f, ang, Color(0xFFF2DFC0))
    val mc = Offset(w * 0.34f, h * 0.15f)
    val mr = w * 0.2f
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFF2DFC0).copy(alpha = 0.28f), Color.Transparent),
            center = mc, radius = mr * 2.2f
        ),
        mr * 2.2f, mc
    )
    val full = Path().apply { addOval(Rect(mc, mr)) }
    val bite = Path().apply { addOval(Rect(Offset(mc.x + mr * 0.42f, mc.y - mr * 0.12f), mr * 0.92f)) }
    drawPath(Path.combine(PathOperation.Difference, full, bite), Color(0xFFF4E2C4))
    sparkle(Offset(w * 0.62f, h * 0.17f), 12.dp.toPx() * (0.8f + 0.2f * sin(ang * 2f)), Color(0xFFFFF1D6))
    shootingStar(ang, 0, Color(0xFFFFF1D6))
    shootingStar(ang, 1, Color(0xFFFFF1D6))
    val drift = sin(ang) * w * 0.03f
    cloud(w * 0.15f + drift, h * 0.62f, w * 0.16f, Color(0xFF4A3B3B).copy(alpha = 0.55f))
    cloud(w * 0.85f - drift, h * 0.56f, w * 0.15f, Color(0xFF5A4A48).copy(alpha = 0.5f))
    cloud(w * 0.7f + drift, h * 0.78f, w * 0.22f, Color(0xFFD9C3A0).copy(alpha = 0.28f))
    cloud(w * 0.2f - drift, h * 0.88f, w * 0.2f, Color(0xFFB89F82).copy(alpha = 0.35f))
    cloud(w * 0.6f - drift, h * 0.99f, w * 0.26f, Color(0xFF6B5A55).copy(alpha = 0.6f))
}

// Night sky, stars, windy grass and a small glowing figure.
private fun DrawScope.midnight(ang: Float) {
    val w = size.width
    val h = size.height
    drawRect(
        Brush.verticalGradient(
            0f to Color(0xFF0B0F2E),
            0.45f to Color(0xFF2B2A6B),
            0.72f to Color(0xFF3C5A99),
            0.74f to Color(0xFF0F2220),
            1f to Color(0xFF0A1412)
        )
    )
    val glowAt = Offset(w * 0.08f, h * 0.73f)
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFFFB070).copy(alpha = 0.35f), Color.Transparent),
            center = glowAt, radius = w * 0.6f
        ),
        w * 0.6f, glowAt
    )
    stars(110, h * 0.68f, ang, Color(0xFFDDEBFF))
    shootingStar(ang, 0, Color(0xFFDDEBFF))
    shootingStar(ang, 1, Color(0xFFBFE9FF))
    for (i in 0 until 46) {
        val x = i / 46f * w
        val baseY = h * 0.76f + rnd(i, 5) * h * 0.22f
        val len = h * 0.05f + rnd(i, 6) * h * 0.07f
        val sway = sin(ang + i * 0.5f) * 8.dp.toPx()
        drawLine(
            Color(0xFF6FBF8F).copy(alpha = 0.12f + 0.2f * rnd(i, 7)),
            Offset(x, baseY), Offset(x + sway, baseY - len),
            2.dp.toPx(), StrokeCap.Round
        )
    }
    val f = Offset(w * 0.5f, h * 0.745f)
    val pulse = 0.65f + 0.35f * sin(ang * 2f)
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFBFE9FF).copy(alpha = 0.45f * pulse), Color.Transparent),
            center = Offset(f.x, f.y - 28.dp.toPx()), radius = w * 0.22f
        ),
        w * 0.22f, Offset(f.x, f.y - 28.dp.toPx())
    )
    drawRoundRect(
        Color(0xFFEAF8FF).copy(alpha = 0.6f),
        Offset(f.x - 8.dp.toPx(), f.y - 46.dp.toPx()),
        Size(16.dp.toPx(), 46.dp.toPx()),
        CornerRadius(8.dp.toPx())
    )
    drawCircle(Color(0xFFEAF8FF).copy(alpha = 0.7f), 5.dp.toPx(), Offset(f.x, f.y - 54.dp.toPx()))
}

// Cream paper, pink corner glow, sparkles and tulips at the bottom.
private fun DrawScope.tulip(ang: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFFF6EDE3), Color(0xFFF0E2D6))))
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFE58F9A).copy(alpha = 0.55f), Color.Transparent),
            center = Offset(w, 0f), radius = w * 0.95f
        ),
        w * 0.95f, Offset(w, 0f)
    )
    val tw = 0.7f + 0.3f * sin(ang * 2f)
    sparkle(Offset(w * 0.2f, h * 0.16f), 11.dp.toPx() * tw, Color.White)
    sparkle(Offset(w * 0.84f, h * 0.4f), 9.dp.toPx() * tw, Color.White)
    sparkle(Offset(w * 0.5f, h * 0.29f), 7.dp.toPx() * tw, Color(0xFFF7D6DB))
    petals(ang, 10, Color(0xFFE58F9A), 0)
    for (i in 0 until 5) {
        val x = w * (0.08f + i * 0.21f)
        val r = w * 0.085f
        val topY = h * (0.865f - 0.04f * (i % 2))
        val sway = sin(ang + i) * 6.dp.toPx()
        val c = Offset(x + sway, topY)
        drawLine(
            Color(0xFFB9BFA8), Offset(x, h), Offset(c.x, c.y + r),
            4.dp.toPx(), StrokeCap.Round
        )
        val leaf = Path().apply {
            moveTo(x, h)
            quadraticBezierTo(x - w * 0.13f, h * 0.95f, x - w * 0.05f, topY + r * 2.2f)
            quadraticBezierTo(x - w * 0.01f, h * 0.95f, x, h)
            close()
        }
        drawPath(leaf, Color(0xFFC5CAB5))
        val petal = Color(0xFFF0B0BA)
        drawOval(petal, Offset(c.x - r, c.y - r * 1.2f), Size(r * 2f, r * 2.4f))
        drawCircle(petal, r * 0.45f, Offset(c.x - r * 0.6f, c.y - r * 1.1f))
        drawCircle(petal, r * 0.5f, Offset(c.x, c.y - r * 1.3f))
        drawCircle(petal, r * 0.45f, Offset(c.x + r * 0.6f, c.y - r * 1.1f))
        drawOval(
            Color.White.copy(alpha = 0.3f),
            Offset(c.x - r * 0.55f, c.y - r * 0.6f), Size(r * 0.35f, r * 1.2f)
        )
    }
    butterfly(ang, Color(0xFFE58F9A).copy(alpha = 0.85f), Color(0xFF9E4A5A))
}

// Dark room, window light with rays, floating petals and soft roses.
private fun DrawScope.roseGarden(ang: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0A100D), Color(0xFF12201A), Color(0xFF0B130F))))
    val warm = Color(0xFFFFE9B0)
    val pulse = 0.7f + 0.3f * sin(ang)
    drawRect(
        Brush.horizontalGradient(
            listOf(warm.copy(alpha = 0.5f * pulse), Color.Transparent),
            startX = 0f, endX = w * 0.55f
        ),
        Offset(0f, h * 0.1f), Size(w * 0.5f, h * 0.22f)
    )
    val sx = w * 0.04f
    val sy = h * 0.2f
    for (i in 0 until 5) {
        val ex = w * (0.35f + 0.17f * i)
        val ey = h * 0.9f
        val ray = Path().apply {
            moveTo(sx, sy - h * 0.07f + i * h * 0.03f)
            lineTo(sx, sy - h * 0.04f + i * h * 0.03f)
            lineTo(ex + w * 0.08f, ey)
            lineTo(ex - w * 0.04f, ey)
            close()
        }
        drawPath(
            ray,
            Brush.linearGradient(
                listOf(warm.copy(alpha = 0.16f * pulse), Color.Transparent),
                start = Offset(sx, sy), end = Offset(ex, ey)
            )
        )
    }
    for (i in 0 until 14) {
        val x = rnd(i, 1) * w + sin(ang + i) * 10.dp.toPx()
        val raw = rnd(i, 2) * h - ang / (2f * PI.toFloat()) * h
        val y = ((raw % h) + h) % h
        val r = (5f + rnd(i, 3) * 16f).dp.toPx()
        val tint = if (i % 2 == 0) Color(0xFFF0A58C) else Color(0xFFF6DFA8)
        drawCircle(
            Brush.radialGradient(
                listOf(tint.copy(alpha = 0.22f + 0.12f * rnd(i, 4)), Color.Transparent),
                center = Offset(x, y), radius = r
            ),
            r, Offset(x, y)
        )
    }
    petals(ang, 9, Color(0xFFF0A58C), 5)
    for (i in 0 until 5) {
        val c = Offset(w * (0.15f + 0.18f * i), h * (0.8f + 0.12f * rnd(i, 9)))
        val r = w * 0.07f
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFFF0A58C).copy(alpha = 0.5f), Color.Transparent),
                center = c, radius = r * 1.7f
            ),
            r * 1.7f, c
        )
        drawCircle(Color(0xFFF6DFA8).copy(alpha = 0.14f), r * 0.55f, c, style = Stroke(2.dp.toPx()))
    }
}
