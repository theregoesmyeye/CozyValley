package com.lilithivey.cozyvalley.engine

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.lilithivey.cozyvalley.data.DayPhase
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

data class LightingFrame(
    val hour: Float,
    val phase: DayPhase,
    val skyTop: Color,
    val skyMid: Color,
    val skyHorizon: Color,
    val ambientOverlay: Color,
    val ambientAlpha: Float,
    val grassTint: Color,
    val waterDeep: Color,
    val waterSurface: Color,
    val waterGlint: Color,
    val shadowDx: Float,
    val shadowDy: Float,
    val shadowLength: Float,
    val shadowOpacity: Float,
    val shadowColor: Color,
    val windowGlow: Float,
    val lanternGlow: Float,
    val starAlpha: Float,
    val fireflyAlpha: Float,
    val sunElevation: Float,
    val isNightUi: Boolean
) {
    val formattedClock: String
        get() {
            val wrapped = ((hour % 24f) + 24f) % 24f
            val h24 = wrapped.toInt()
            val minutes = ((wrapped - h24) * 60f).toInt().coerceIn(0, 59)
            val suffix = if (h24 < 12) "AM" else "PM"
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            return "$h12:${minutes.toString().padStart(2, '0')} $suffix"
        }
}

private data class LightingKeyframe(
    val hour: Float,
    val skyTop: Color,
    val skyMid: Color,
    val skyHorizon: Color,
    val ambientOverlay: Color,
    val ambientAlpha: Float,
    val grassTint: Color,
    val waterDeep: Color,
    val waterSurface: Color,
    val waterGlint: Color,
    val windowGlow: Float,
    val lanternGlow: Float,
    val starAlpha: Float,
    val fireflyAlpha: Float,
    val shadowColor: Color
)

object DayNightLighting {

    private val keyframes = listOf(
        // Midnight
        LightingKeyframe(
            hour = 0f,
            skyTop = Color(0xFF0B1324),
            skyMid = Color(0xFF152238),
            skyHorizon = Color(0xFF23324D),
            ambientOverlay = Color(0xFF0E1B33),
            ambientAlpha = 0.42f,
            grassTint = Color(0xFF42595E),
            waterDeep = Color(0xFF152942),
            waterSurface = Color(0xFF254566),
            waterGlint = Color(0xFFBBD6F2),
            windowGlow = 1.0f,
            lanternGlow = 1.0f,
            starAlpha = 1.0f,
            fireflyAlpha = 1.0f,
            shadowColor = Color(0xFF070C17)
        ),
        // Pre-dawn
        LightingKeyframe(
            hour = 4.6f,
            skyTop = Color(0xFF16203B),
            skyMid = Color(0xFF2E385C),
            skyHorizon = Color(0xFF5D5270),
            ambientOverlay = Color(0xFF242442),
            ambientAlpha = 0.30f,
            grassTint = Color(0xFF566B6B),
            waterDeep = Color(0xFF1E3654),
            waterSurface = Color(0xFF395878),
            waterGlint = Color(0xFFE0CBE3),
            windowGlow = 0.90f,
            lanternGlow = 0.85f,
            starAlpha = 0.65f,
            fireflyAlpha = 0.6f,
            shadowColor = Color(0xFF171E33)
        ),
        // Dawn glow
        LightingKeyframe(
            hour = 6.2f,
            skyTop = Color(0xFF6985B0),
            skyMid = Color(0xFFCFA2B3),
            skyHorizon = Color(0xFFF7C9A4),
            ambientOverlay = Color(0xFFFFC599),
            ambientAlpha = 0.14f,
            grassTint = Color(0xFF8FB07C),
            waterDeep = Color(0xFF427392),
            waterSurface = Color(0xFF7CA7BD),
            waterGlint = Color(0xFFFFE5C7),
            windowGlow = 0.35f,
            lanternGlow = 0.25f,
            starAlpha = 0.08f,
            fireflyAlpha = 0.1f,
            shadowColor = Color(0xFF3F405C)
        ),
        // Crisp morning
        LightingKeyframe(
            hour = 8.8f,
            skyTop = Color(0xFF5DA0D6),
            skyMid = Color(0xFF8CC5EC),
            skyHorizon = Color(0xFFD6ECF7),
            ambientOverlay = Color(0xFFFFF4DC),
            ambientAlpha = 0.03f,
            grassTint = Color(0xFF7BB369),
            waterDeep = Color(0xFF3D7F9E),
            waterSurface = Color(0xFF6BB2CC),
            waterGlint = Color(0xFFFFFFFF),
            windowGlow = 0.0f,
            lanternGlow = 0.0f,
            starAlpha = 0.0f,
            fireflyAlpha = 0.0f,
            shadowColor = Color(0xFF284231)
        ),
        // High noon
        LightingKeyframe(
            hour = 12.5f,
            skyTop = Color(0xFF4E98D4),
            skyMid = Color(0xFF86C5ED),
            skyHorizon = Color(0xFFE0F1FA),
            ambientOverlay = Color(0xFFFFFBE8),
            ambientAlpha = 0.0f,
            grassTint = Color(0xFF7AB562),
            waterDeep = Color(0xFF367D9E),
            waterSurface = Color(0xFF68B6D4),
            waterGlint = Color(0xFFFFFFFF),
            windowGlow = 0.0f,
            lanternGlow = 0.0f,
            starAlpha = 0.0f,
            fireflyAlpha = 0.0f,
            shadowColor = Color(0xFF263E2E)
        ),
        // Late afternoon
        LightingKeyframe(
            hour = 15.8f,
            skyTop = Color(0xFF5B99CC),
            skyMid = Color(0xFF9AC0D9),
            skyHorizon = Color(0xFFF2DFBE),
            ambientOverlay = Color(0xFFFFDDA6),
            ambientAlpha = 0.08f,
            grassTint = Color(0xFF87B05C),
            waterDeep = Color(0xFF3B7B91),
            waterSurface = Color(0xFF76B2C2),
            waterGlint = Color(0xFFFFF2CF),
            windowGlow = 0.08f,
            lanternGlow = 0.05f,
            starAlpha = 0.0f,
            fireflyAlpha = 0.0f,
            shadowColor = Color(0xFF333D2E)
        ),
        // Golden hour
        LightingKeyframe(
            hour = 17.6f,
            skyTop = Color(0xFF5D6EA3),
            skyMid = Color(0xFFD68D78),
            skyHorizon = Color(0xFFFCC686),
            ambientOverlay = Color(0xFFFFA552),
            ambientAlpha = 0.18f,
            grassTint = Color(0xFF8E9C52),
            waterDeep = Color(0xFF3E5E7A),
            waterSurface = Color(0xFFAD8A82),
            waterGlint = Color(0xFFFFE09E),
            windowGlow = 0.58f,
            lanternGlow = 0.52f,
            starAlpha = 0.08f,
            fireflyAlpha = 0.25f,
            shadowColor = Color(0xFF2F283B)
        ),
        // Dusk twilight
        LightingKeyframe(
            hour = 19.2f,
            skyTop = Color(0xFF222E54),
            skyMid = Color(0xFF5C4B78),
            skyHorizon = Color(0xFFC27876),
            ambientOverlay = Color(0xFF2B2C59),
            ambientAlpha = 0.30f,
            grassTint = Color(0xFF516663),
            waterDeep = Color(0xFF213757),
            waterSurface = Color(0xFF42587D),
            waterGlint = Color(0xFFFFD09C),
            windowGlow = 0.94f,
            lanternGlow = 0.96f,
            starAlpha = 0.62f,
            fireflyAlpha = 0.85f,
            shadowColor = Color(0xFF141729)
        ),
        // Cozy night
        LightingKeyframe(
            hour = 21.0f,
            skyTop = Color(0xFF0E182D),
            skyMid = Color(0xFF1A2945),
            skyHorizon = Color(0xFF2A3B5C),
            ambientOverlay = Color(0xFF0E1B33),
            ambientAlpha = 0.40f,
            grassTint = Color(0xFF435B61),
            waterDeep = Color(0xFF162C47),
            waterSurface = Color(0xFF28486B),
            waterGlint = Color(0xFFC4DCF7),
            windowGlow = 1.0f,
            lanternGlow = 1.0f,
            starAlpha = 0.96f,
            fireflyAlpha = 1.0f,
            shadowColor = Color(0xFF080D1A)
        ),
        // Wrap midnight
        LightingKeyframe(
            hour = 24f,
            skyTop = Color(0xFF0B1324),
            skyMid = Color(0xFF152238),
            skyHorizon = Color(0xFF23324D),
            ambientOverlay = Color(0xFF0E1B33),
            ambientAlpha = 0.42f,
            grassTint = Color(0xFF42595E),
            waterDeep = Color(0xFF152942),
            waterSurface = Color(0xFF254566),
            waterGlint = Color(0xFFBBD6F2),
            windowGlow = 1.0f,
            lanternGlow = 1.0f,
            starAlpha = 1.0f,
            fireflyAlpha = 1.0f,
            shadowColor = Color(0xFF070C17)
        )
    )

    fun evaluate(rawHour: Float): LightingFrame {
        val hour = ((rawHour % 24f) + 24f) % 24f
        var prev = keyframes.first()
        var next = keyframes.last()
        for (i in 0 until keyframes.lastIndex) {
            if (hour >= keyframes[i].hour && hour <= keyframes[i + 1].hour) {
                prev = keyframes[i]
                next = keyframes[i + 1]
                break
            }
        }
        val span = max(0.001f, next.hour - prev.hour)
        val linearT = ((hour - prev.hour) / span).coerceIn(0f, 1f)
        // Smoothstep easing for ultra-silky lighting transitions
        val t = linearT * linearT * (3f - 2f * linearT)

        // Sun arc across 05:30 -> 19:00
        val dayProgress = ((hour - 5.5f) / 13.5f).coerceIn(0f, 1f)
        val sunAngle = dayProgress * PI.toFloat()
        val sunElevation = if (hour in 5.2f..19.3f) sin(sunAngle).coerceIn(0f, 1f) else 0f

        // Directional soft shadow tracking sun position
        // Morning (dayProgress ~ 0): shadows stretch far WEST (negative X)
        // Noon (dayProgress ~ 0.5): shadows are compact & right underneath
        // Golden Hour (dayProgress ~ 1): shadows stretch far EAST (positive X)
        val shadowDirX = if (hour in 5.2f..19.3f) {
            -cos(sunAngle) * 1.15f
        } else {
            // Subtle cool moon shadow drifting gently
            val moonT = if (hour >= 19.3f) (hour - 19.3f) / 10f else (hour + 4.7f) / 10f
            -cos(moonT.coerceIn(0f, 1f) * PI.toFloat()) * 0.45f
        }
        val shadowLength = if (hour in 5.2f..19.3f) {
            val lowSun = 1f - sunElevation
            0.35f + lowSun * 1.15f
        } else {
            0.42f
        }
        val shadowDx = shadowDirX * shadowLength
        val shadowDy = (0.28f + 0.16f * (1f - abs(shadowDirX).coerceAtMost(1f))) * shadowLength

        val shadowOpacity = when {
            hour in 7.0f..17.8f -> 0.30f + 0.08f * (1f - sunElevation)
            hour in 5.2f..7.0f -> 0.12f + 0.22f * ((hour - 5.2f) / 1.8f)
            hour in 17.8f..19.8f -> 0.34f * (1f - ((hour - 17.8f) / 2.0f)) + 0.09f
            else -> 0.11f // Soft moonlight shadow
        }.coerceIn(0.08f, 0.38f)

        val windowGlow = lerpFloat(prev.windowGlow, next.windowGlow, t)
        val lanternGlow = lerpFloat(prev.lanternGlow, next.lanternGlow, t)
        val starAlpha = lerpFloat(prev.starAlpha, next.starAlpha, t)
        val fireflyAlpha = lerpFloat(prev.fireflyAlpha, next.fireflyAlpha, t)
        val ambientAlpha = lerpFloat(prev.ambientAlpha, next.ambientAlpha, t)
        val isNightUi = hour >= 18.9f || hour < 5.9f

        return LightingFrame(
            hour = hour,
            phase = DayPhase.fromHour(hour),
            skyTop = lerp(prev.skyTop, next.skyTop, t),
            skyMid = lerp(prev.skyMid, next.skyMid, t),
            skyHorizon = lerp(prev.skyHorizon, next.skyHorizon, t),
            ambientOverlay = lerp(prev.ambientOverlay, next.ambientOverlay, t),
            ambientAlpha = ambientAlpha,
            grassTint = lerp(prev.grassTint, next.grassTint, t),
            waterDeep = lerp(prev.waterDeep, next.waterDeep, t),
            waterSurface = lerp(prev.waterSurface, next.waterSurface, t),
            waterGlint = lerp(prev.waterGlint, next.waterGlint, t),
            shadowDx = shadowDx,
            shadowDy = shadowDy,
            shadowLength = shadowLength,
            shadowOpacity = shadowOpacity,
            shadowColor = lerp(prev.shadowColor, next.shadowColor, t),
            windowGlow = windowGlow,
            lanternGlow = lanternGlow,
            starAlpha = starAlpha,
            fireflyAlpha = fireflyAlpha,
            sunElevation = sunElevation,
            isNightUi = isNightUi
        )
    }

    private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
