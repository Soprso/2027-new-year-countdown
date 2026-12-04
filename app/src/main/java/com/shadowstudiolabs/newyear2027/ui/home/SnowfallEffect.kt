package com.shadowstudiolabs.newyear2027.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.shadowstudiolabs.newyear2027.core.theme.Gold
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class SnowParticle(
    val baseX: Float,
    val sizeDp: Float,
    val speed: Float,
    val phaseOffset: Float,
    val swayAmplitude: Float,
    val swaySpeed: Float,
    val phase: Float,
    val alpha: Float,
    val gold: Boolean
)

/**
 * A single Canvas draws every particle. Only the draw phase invalidates on each
 * frame: no per-flake composables, no parent recomposition, and the loop is
 * stopped whenever the lifecycle is not STARTED.
 */
@Composable
fun SnowfallEffect(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    particleCount: Int = 88,
    flakeColor: Color = Color.White,
    accentColor: Color = Gold
) {
    val particles = remember(particleCount) { createParticles(particleCount) }
    var timeSeconds by remember { mutableDoubleStateOf(0.0) }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(enabled, lifecycleOwner, particleCount) {
        if (!enabled) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lastFrame = withFrameNanos { it }
            while (isActive) {
                val frame = withFrameNanos { it }
                val delta = ((frame - lastFrame) / 1_000_000_000.0).coerceIn(0.0, 0.05)
                lastFrame = frame
                timeSeconds += delta
            }
        }
    }

    Canvas(modifier.fillMaxSize()) {
        val t = timeSeconds
        drawSnow(particles, t, flakeColor, accentColor)
    }
}

private fun DrawScope.drawSnow(
    particles: List<SnowParticle>,
    t: Double,
    flakeColor: Color,
    accentColor: Color
) {
    val height = size.height + 60f
    val width = size.width
    particles.forEach { particle ->
        val progress = ((t * particle.speed + particle.phaseOffset) % 1.0).toFloat()
        val y = progress * height - 30f
        val sway = sin(t * particle.swaySpeed + particle.phase).toFloat() *
            particle.swayAmplitude * width
        val x = particle.baseX * width + sway
        val radius = particle.sizeDp.dp.toPx() / 2f
        val twinkle = 0.78f + 0.22f * sin(t * 0.9 + particle.phase).toFloat()
        val alpha = (particle.alpha * twinkle).coerceIn(0f, 1f)

        if (particle.gold && radius > 1.2f) {
            drawCircle(
                color = accentColor.copy(alpha = alpha * 0.16f),
                radius = radius * 3.2f,
                center = Offset(x, y)
            )
        }
        drawCircle(
            color = if (particle.gold) {
                accentColor.copy(alpha = alpha)
            } else {
                flakeColor.copy(alpha = alpha)
            },
            radius = radius,
            center = Offset(x, y)
        )
    }
}

private fun createParticles(count: Int): List<SnowParticle> {
    val random = Random(2027)
    return List(count) { index ->
        SnowParticle(
            baseX = random.nextFloat(),
            sizeDp = 0.9f + random.nextFloat() * 2.7f,
            speed = 0.020f + random.nextFloat() * 0.055f,
            phaseOffset = random.nextFloat(),
            swayAmplitude = 0.006f + random.nextFloat() * 0.028f,
            swaySpeed = 0.25f + random.nextFloat() * 0.9f,
            phase = (random.nextDouble() * 2 * PI).toFloat(),
            alpha = 0.22f + random.nextFloat() * 0.6f,
            gold = index % 9 == 0
        )
    }
}
