package com.lilithivey.cozyvalley.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import com.lilithivey.cozyvalley.data.AccessoryStyle
import com.lilithivey.cozyvalley.data.CropType
import com.lilithivey.cozyvalley.data.FarmPlot
import com.lilithivey.cozyvalley.data.HairColor
import com.lilithivey.cozyvalley.data.HairStyle
import com.lilithivey.cozyvalley.data.HatStyle
import com.lilithivey.cozyvalley.data.OutfitColor
import com.lilithivey.cozyvalley.data.OutfitStyle
import com.lilithivey.cozyvalley.data.PlotStage
import com.lilithivey.cozyvalley.data.SkinTone
import com.lilithivey.cozyvalley.data.VillageProfile
import com.lilithivey.cozyvalley.engine.LightingFrame
import com.lilithivey.cozyvalley.viewmodel.FishingStage
import com.lilithivey.cozyvalley.viewmodel.FishingState
import com.lilithivey.cozyvalley.viewmodel.WorldParticle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class CottageSpec(
    val x: Float,
    val y: Float,
    val w: Float,
    val d: Float,
    val wallColor: Color,
    val wallSideColor: Color,
    val roofColor: Color,
    val roofSideColor: Color,
    val shutterColor: Color,
    val isPlayerHome: Boolean = false
)

private data class TreeSpec(
    val x: Float,
    val y: Float,
    val isPine: Boolean,
    val scale: Float
)

@Composable
fun IsometricVillageCanvas(
    lighting: LightingFrame,
    profile: VillageProfile,
    plots: List<FarmPlot>,
    playerX: Float,
    playerY: Float,
    isWalking: Boolean,
    fishingState: FishingState,
    particles: List<WorldParticle>,
    onTileTapped: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var animTime by remember { mutableFloatStateOf(0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var zoom by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { nanos ->
                animTime = ((nanos - start) / 1_000_000_000f)
            }
        }
    }

    val cottages = remember {
        listOf(
            CottageSpec(
                x = 2.6f, y = 2.0f, w = 2.1f, d = 1.9f,
                wallColor = Color(0xFFF6EEDF),
                wallSideColor = Color(0xFFE3D5BF),
                roofColor = Color(0xFFC96B47),
                roofSideColor = Color(0xFF9E4E31),
                shutterColor = Color(0xFF4F7A5A),
                isPlayerHome = true
            ),
            CottageSpec(
                x = 6.2f, y = 1.5f, w = 1.9f, d = 1.7f,
                wallColor = Color(0xFFF3E6CF),
                wallSideColor = Color(0xFFDCCBB0),
                roofColor = Color(0xFFD69A42),
                roofSideColor = Color(0xFFAD7428),
                shutterColor = Color(0xFF7D5342)
            ),
            CottageSpec(
                x = 8.4f, y = 3.5f, w = 1.8f, d = 1.7f,
                wallColor = Color(0xFFEDE7DC),
                wallSideColor = Color(0xFFD4CCC0),
                roofColor = Color(0xFF5D768C),
                roofSideColor = Color(0xFF415669),
                shutterColor = Color(0xFFC96B47)
            )
        )
    }

    val trees = remember {
        listOf(
            TreeSpec(1.2f, 1.3f, true, 1.15f),
            TreeSpec(1.0f, 3.3f, false, 0.95f),
            TreeSpec(5.2f, 1.2f, true, 1.0f),
            TreeSpec(9.1f, 1.4f, true, 1.12f),
            TreeSpec(10.5f, 2.2f, false, 0.9f),
            TreeSpec(1.1f, 6.2f, true, 1.05f),
            TreeSpec(1.1f, 9.2f, false, 1.05f),
            TreeSpec(6.2f, 9.8f, true, 0.92f),
            TreeSpec(10.7f, 5.7f, false, 0.85f)
        )
    }

    val lampPosts = remember {
        listOf(
            Offset(4.9f, 4.3f),
            Offset(6.8f, 4.3f),
            Offset(5.4f, 6.9f),
            Offset(7.9f, 6.3f)
        )
    }

    // Track last computed projection params for accurate tap hit-testing
    var lastOriginX by remember { mutableFloatStateOf(0f) }
    var lastOriginY by remember { mutableFloatStateOf(0f) }
    var lastTileW by remember { mutableFloatStateOf(64f) }
    var lastTileH by remember { mutableFloatStateOf(32f) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    zoom = (zoom * gestureZoom).coerceIn(0.8f, 1.65f)
                    panOffset = Offset(
                        (panOffset.x + pan.x).coerceIn(-220f, 220f),
                        (panOffset.y + pan.y).coerceIn(-180f, 180f)
                    )
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    val tw = lastTileW
                    val th = lastTileH
                    if (tw > 0f && th > 0f) {
                        val sx = tap.x - lastOriginX
                        val sy = tap.y - lastOriginY
                        val gx = (sx / (tw / 2f) + sy / (th / 2f)) / 2f
                        val gy = (sy / (th / 2f) - sx / (tw / 2f)) / 2f
                        onTileTapped(gx, gy)
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height

        // 1. Dynamic sky gradient backdrop
        drawRect(
            brush = Brush.verticalGradient(
                0f to lighting.skyTop,
                0.52f to lighting.skyMid,
                1f to lighting.skyHorizon
            ),
            size = size
        )

        // 2. Twinkling night stars
        if (lighting.starAlpha > 0.02f) {
            drawStars(w, h, animTime, lighting.starAlpha)
        }

        // 3. Sun or Crescent Moon arc
        drawCelestialBody(w, h, lighting)

        // 4. Soft drifting clouds
        drawClouds(w, h, animTime, lighting)

        // Compute isometric scale to fit 12x12 village diorama gracefully
        val gridCount = 12f
        val baseTileW = (minOf(w / 10.6f, h / 8.8f)).coerceIn(38f, 82f) * zoom
        val tileW = baseTileW
        val tileH = baseTileW * 0.5f
        val originX = w / 2f + panOffset.x
        val originY = h * 0.25f + panOffset.y

        lastOriginX = originX
        lastOriginY = originY
        lastTileW = tileW
        lastTileH = tileH

        fun toIso(gx: Float, gy: Float, elev: Float = 0f): Offset = Offset(
            x = originX + (gx - gy) * (tileW / 2f),
            y = originY + (gx + gy) * (tileH / 2f) - elev
        )

        // 5. Island floating drop shadow
        val cliffDepth = tileH * 1.15f
        val southTip = toIso(gridCount, gridCount)
        val eastTip = toIso(gridCount, 0f)
        val westTip = toIso(0f, gridCount)

        // Left earthen cliff side
        val leftCliff = Path().apply {
            moveTo(westTip.x, westTip.y)
            lineTo(southTip.x, southTip.y)
            lineTo(southTip.x, southTip.y + cliffDepth)
            lineTo(westTip.x, westTip.y + cliffDepth)
            close()
        }
        drawPath(leftCliff, lerp(Color(0xFF8C6B4A), Color(0xFF2B2C38), lighting.ambientAlpha * 0.85f))

        // Right earthen cliff side
        val rightCliff = Path().apply {
            moveTo(southTip.x, southTip.y)
            lineTo(eastTip.x, eastTip.y)
            lineTo(eastTip.x, eastTip.y + cliffDepth)
            lineTo(southTip.x, southTip.y + cliffDepth)
            close()
        }
        drawPath(rightCliff, lerp(Color(0xFF6E5136), Color(0xFF20222E), lighting.ambientAlpha * 0.85f))

        // 6. Terrain Tiles (Grass, Cobblestone Paths, Farm Soil, Pond Water)
        val grassBase = lighting.grassTint
        for (gx in 0 until 12) {
            for (gy in 0 until 12) {
                val isPond = gx >= 8 && gy >= 7
                val isPath = (gx == 5 && gy in 3..8) ||
                    (gy == 4 && gx in 2..8) ||
                    (gy == 7 && gx in 5..8)
                val isDockArea = gx in 7..8 && gy == 7

                val checker = ((gx + gy) % 2 == 0)
                val tileColor = when {
                    isPond -> if (checker) lighting.waterDeep else lighting.waterSurface
                    isPath -> lerp(
                        if (checker) Color(0xFFCBBBA0) else Color(0xFFBFAEA0),
                        lighting.ambientOverlay,
                        lighting.ambientAlpha * 0.65f
                    )
                    else -> if (checker) grassBase else lerp(grassBase, Color.Black, 0.055f)
                }

                drawIsoDiamond(toIso(gx.toFloat(), gy.toFloat()), tileW, tileH, tileColor)

                if (isPath && !isPond) {
                    // Subtle cobblestone highlights
                    val c = toIso(gx + 0.5f, gy + 0.5f)
                    drawOval(
                        color = Color.White.copy(alpha = 0.14f * (1f - lighting.ambientAlpha)),
                        topLeft = Offset(c.x - tileW * 0.14f, c.y - tileH * 0.12f),
                        size = Size(tileW * 0.28f, tileH * 0.22f)
                    )
                }

                if (!isPond && !isPath && ((gx * 7 + gy * 13) % 5 == 0)) {
                    // Tiny wildflower specks
                    val c = toIso(gx + 0.35f, gy + 0.65f)
                    val flowerCol = if ((gx + gy) % 3 == 0) Color(0xFFF6D55C) else Color(0xFFF7F2EB)
                    drawCircle(
                        color = lerp(flowerCol, lighting.ambientOverlay, lighting.ambientAlpha * 0.5f),
                        radius = tileW * 0.042f,
                        center = c
                    )
                }

                if (isDockArea && gx == 8) {
                    // Wooden fishing dock planks
                    drawWoodenDock(toIso(gx.toFloat(), gy.toFloat()), tileW, tileH, lighting)
                }
            }
        }

        // Animated water shimmer ripples across the pond
        drawPondRipples(::toIso, tileW, tileH, animTime, lighting, fishingState)

        // Farm soil beds & fences
        drawFarmPlotsBase(::toIso, tileW, tileH, plots, lighting)

        // 7. Directional soft ground shadows (track sun arc smoothly!)
        drawDynamicShadows(
            toIso = ::toIso,
            tw = tileW,
            th = tileH,
            lighting = lighting,
            cottages = cottages,
            trees = trees,
            lampPosts = lampPosts,
            playerX = playerX,
            playerY = playerY
        )

        // 8. Warm radial lantern & cottage window light pools projected on ground (Dusk -> Night!)
        if (lighting.windowGlow > 0.04f || lighting.lanternGlow > 0.04f) {
            drawGroundLightPools(::toIso, tileW, tileH, lighting, cottages, lampPosts, animTime)
        }

        // 9. Depth-sorted standing objects (painter's algorithm by x+y)
        data class DrawableEntry(val sortKey: Float, val draw: () -> Unit)
        val entries = mutableListOf<DrawableEntry>()

        cottages.forEach { c ->
            entries.add(DrawableEntry(c.x + c.y + c.w * 0.55f + c.d * 0.55f) {
                drawCottage(::toIso, tileW, tileH, c, lighting, animTime)
            })
        }

        trees.forEach { t ->
            entries.add(DrawableEntry(t.x + t.y + 0.1f) {
                drawTree(::toIso, tileW, tileH, t, lighting, animTime)
            })
        }

        lampPosts.forEachIndexed { idx, pos ->
            entries.add(DrawableEntry(pos.x + pos.y) {
                drawLampPost(::toIso, tileW, tileH, pos, lighting, animTime, idx)
            })
        }

        // Cozy stone well in village square
        entries.add(DrawableEntry(5.8f + 4.8f) {
            drawVillageWell(::toIso, tileW, tileH, Offset(6.2f, 4.9f), lighting)
        })

        // Crops on farm plots
        plots.forEach { plot ->
            entries.add(DrawableEntry(plot.gridX + plot.gridY + 0.85f) {
                drawCrop(::toIso, tileW, tileH, plot, lighting, animTime)
            })
        }

        // Player villager
        entries.add(DrawableEntry(playerX + playerY + 0.2f) {
            drawVillager(
                base = toIso(playerX, playerY),
                tileW = tileW,
                profile = profile,
                isWalking = isWalking,
                animTime = animTime,
                lighting = lighting,
                isFishing = fishingState.stage != FishingStage.IDLE,
                bobberTarget = toIso(9.35f, 8.25f)
            )
        })

        entries.sortBy { it.sortKey }
        entries.forEach { it.draw() }

        // 10. Drifting warm fireflies above pond and meadow during dusk & night
        if (lighting.fireflyAlpha > 0.05f) {
            drawFireflies(::toIso, animTime, lighting.fireflyAlpha)
        }

        // 11. Subtle ambient atmosphere tint (very light so warm windows pop!)
        if (lighting.ambientAlpha > 0.01f) {
            drawRect(
                color = lighting.ambientOverlay.copy(alpha = lighting.ambientAlpha * 0.28f),
                size = size
            )
        }

        // 12. Foreground particles & floating coin popups
        drawParticles(::toIso, tileW, particles)
    }
}

private fun DrawScope.drawStars(w: Float, h: Float, time: Float, alpha: Float) {
    for (i in 0 until 42) {
        val sx = ((i * 197 + 43) % 997) / 997f * w
        val sy = ((i * 131 + 17) % 457) / 457f * (h * 0.42f)
        val twinkle = 0.5f + 0.5f * sin(time * (1.8f + (i % 5) * 0.35f) + i * 1.7f)
        drawCircle(
            color = Color(0xFFFFF8E1).copy(alpha = alpha * (0.35f + 0.65f * twinkle)),
            radius = if (i % 6 == 0) 2.8f else 1.7f,
            center = Offset(sx, sy)
        )
    }
}

private fun DrawScope.drawCelestialBody(w: Float, h: Float, lighting: LightingFrame) {
    val hour = lighting.hour
    if (hour in 5.2f..19.3f) {
        val p = ((hour - 5.2f) / 14.1f).coerceIn(0f, 1f)
        val x = w * (0.12f + 0.76f * p)
        val y = h * (0.28f - sin(p * PI.toFloat()) * 0.20f)
        val sunCol = lerp(Color(0xFFFFB76B), Color(0xFFFFF6CF), lighting.sunElevation)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(sunCol.copy(alpha = 0.45f), Color.Transparent),
                center = Offset(x, y),
                radius = 74f
            ),
            radius = 74f,
            center = Offset(x, y)
        )
        drawCircle(color = sunCol, radius = 24f, center = Offset(x, y))
    } else {
        val mp = if (hour > 19.3f) (hour - 19.3f) / 9.9f else (hour + 4.7f) / 9.9f
        val x = w * (0.16f + 0.68f * mp.coerceIn(0f, 1f))
        val y = h * (0.25f - sin(mp.coerceIn(0f, 1f) * PI.toFloat()) * 0.14f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFCDE4FF).copy(alpha = 0.30f), Color.Transparent),
                center = Offset(x, y),
                radius = 58f
            ),
            radius = 58f,
            center = Offset(x, y)
        )
        drawCircle(color = Color(0xFFF3F6FA), radius = 19f, center = Offset(x, y))
        drawCircle(color = lighting.skyTop.copy(alpha = 0.92f), radius = 16f, center = Offset(x + 7f, y - 4f))
    }
}

private fun DrawScope.drawClouds(w: Float, h: Float, time: Float, lighting: LightingFrame) {
    val cloudColor = lerp(Color.White, lighting.skyHorizon, 0.35f).copy(
        alpha = (0.55f - lighting.starAlpha * 0.38f).coerceAtLeast(0.12f)
    )
    for (i in 0 until 4) {
        val speed = 8f + i * 3f
        val cx = ((i * w * 0.32f + time * speed) % (w + 220f)) - 110f
        val cy = h * (0.10f + (i % 2) * 0.08f)
        drawOval(cloudColor, Offset(cx, cy), Size(86f, 26f))
        drawOval(cloudColor, Offset(cx + 22f, cy - 12f), Size(54f, 26f))
    }
}

private fun DrawScope.drawIsoDiamond(top: Offset, tw: Float, th: Float, color: Color) {
    val p = Path().apply {
        moveTo(top.x, top.y)
        lineTo(top.x + tw / 2f, top.y + th / 2f)
        lineTo(top.x, top.y + th)
        lineTo(top.x - tw / 2f, top.y + th / 2f)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.drawWoodenDock(top: Offset, tw: Float, th: Float, lighting: LightingFrame) {
    val woodTop = lerp(Color(0xFF9E7047), lighting.ambientOverlay, lighting.ambientAlpha * 0.5f)
    val woodSide = lerp(Color(0xFF69462B), lighting.ambientOverlay, lighting.ambientAlpha * 0.5f)
    val c = Path().apply {
        moveTo(top.x, top.y + th * 0.08f)
        lineTo(top.x + tw * 0.45f, top.y + th * 0.52f)
        lineTo(top.x, top.y + th * 0.92f)
        lineTo(top.x - tw * 0.45f, top.y + th * 0.48f)
        close()
    }
    drawPath(c, woodTop)
    // Dock side posts
    drawRect(woodSide, Offset(top.x - tw * 0.32f, top.y + th * 0.45f), Size(tw * 0.09f, th * 0.55f))
    drawRect(woodSide, Offset(top.x + tw * 0.22f, top.y + th * 0.45f), Size(tw * 0.09f, th * 0.55f))
}

private fun DrawScope.drawPondRipples(
    toIso: (Float, Float, Float) -> Offset,
    tw: Float,
    th: Float,
    time: Float,
    lighting: LightingFrame,
    fishingState: FishingState
) {
    for (i in 0 until 4) {
        val phase = (time * 0.7f + i * 0.35f) % 1f
        val rCenter = toIso(9.1f + (i % 2) * 1.15f, 8.2f + (i / 2) * 1.35f, 0f)
        drawOval(
            color = lighting.waterGlint.copy(alpha = (1f - phase) * 0.28f),
            topLeft = Offset(rCenter.x - tw * 0.28f * phase, rCenter.y - th * 0.22f * phase),
            size = Size(tw * 0.56f * phase, th * 0.44f * phase),
            style = Stroke(width = 1.8f)
        )
    }

    if (fishingState.stage != FishingStage.IDLE) {
        val bobber = toIso(9.35f, 8.25f, 0f)
        val dip = if (fishingState.stage == FishingStage.BITE) sin(time * 24f) * 6f else sin(time * 3.5f) * 2f
        val ripplePhase = (time * if (fishingState.stage == FishingStage.BITE) 2.2f else 0.9f) % 1f
        drawOval(
            color = Color.White.copy(alpha = (1f - ripplePhase) * 0.55f),
            topLeft = Offset(bobber.x - tw * 0.3f * ripplePhase, bobber.y - th * 0.24f * ripplePhase),
            size = Size(tw * 0.6f * ripplePhase, th * 0.48f * ripplePhase),
            style = Stroke(width = 2.4f)
        )
        drawCircle(Color(0xFFE05263), radius = tw * 0.08f, center = Offset(bobber.x, bobber.y + dip))
        drawCircle(Color.White, radius = tw * 0.04f, center = Offset(bobber.x - 1f, bobber.y + dip - 1.5f))
    }
}

private fun DrawScope.drawFarmPlotsBase(
    toIso: (Float, Float, Float) -> Offset,
    tw: Float,
    th: Float,
    plots: List<FarmPlot>,
    lighting: LightingFrame
) {
    plots.forEach { plot ->
        val top = toIso(plot.gridX.toFloat(), plot.gridY.toFloat(), 0f)
        val soilBase = if (plot.watered) Color(0xFF543C29) else Color(0xFF8A6749)
        val soil = lerp(soilBase, lighting.ambientOverlay, lighting.ambientAlpha * 0.45f)
        drawIsoDiamond(top, tw * 0.92f, th * 0.92f, soil)
        // Subtle soil furrows
        val center = toIso(plot.gridX + 0.5f, plot.gridY + 0.5f, 0f)
        for (row in -1..1) {
            drawLine(
                color = Color.Black.copy(alpha = 0.18f),
                start = Offset(center.x - tw * 0.20f, center.y + row * th * 0.16f - th * 0.06f),
                end = Offset(center.x + tw * 0.20f, center.y + row * th * 0.16f + th * 0.06f),
                strokeWidth = 2f
            )
        }
        if (plot.stage == PlotStage.READY.name) {
            drawOval(
                color = Color(0xFFFFE58A).copy(alpha = 0.42f),
                topLeft = Offset(center.x - tw * 0.36f, center.y - th * 0.26f),
                size = Size(tw * 0.72f, th * 0.52f),
                style = Stroke(width = 2.5f)
            )
        }
    }
}

private fun DrawScope.drawDynamicShadows(
    toIso: (Float, Float, Float) -> Offset,
    tw: Float,
    th: Float,
    lighting: LightingFrame,
    cottages: List<CottageSpec>,
    trees: List<TreeSpec>,
    lampPosts: List<Offset>,
    playerX: Float,
    playerY: Float
) {
    val sc = lighting.shadowColor.copy(alpha = lighting.shadowOpacity)
    val dx = lighting.shadowDx * tw * 0.62f
    val dy = lighting.shadowDy * th * 0.85f

    cottages.forEach { c ->
        val p1 = toIso(c.x, c.y + c.d, 0f)
        val p2 = toIso(c.x + c.w, c.y + c.d, 0f)
        val p3 = toIso(c.x + c.w, c.y, 0f)
        val p4 = toIso(c.x, c.y, 0f)
        val shadowPath = Path().apply {
            moveTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
            lineTo(p3.x, p3.y)
            lineTo(p3.x + dx * 1.35f, p3.y + dy * 1.35f)
            lineTo(p2.x + dx * 1.35f, p2.y + dy * 1.35f)
            lineTo(p1.x + dx * 1.35f, p1.y + dy * 1.35f)
            lineTo(p4.x + dx * 1.15f, p4.y + dy * 1.15f)
            close()
        }
        drawPath(shadowPath, sc)
    }

    trees.forEach { t ->
        val base = toIso(t.x, t.y, 0f)
        val rW = tw * 0.48f * t.scale * (0.85f + lighting.shadowLength * 0.42f)
        val rH = th * 0.46f * t.scale
        drawOval(
            color = sc,
            topLeft = Offset(base.x + dx * 0.48f - rW / 2f, base.y + dy * 0.35f - rH / 2f),
            size = Size(rW, rH)
        )
    }

    lampPosts.forEach { l ->
        val base = toIso(l.x, l.y, 0f)
        drawOval(
            color = sc.copy(alpha = sc.alpha * 0.75f),
            topLeft = Offset(base.x + dx * 0.25f - tw * 0.14f, base.y + dy * 0.2f - th * 0.12f),
            size = Size(tw * 0.28f, th * 0.24f)
        )
    }

    val pBase = toIso(playerX, playerY, 0f)
    drawOval(
        color = sc.copy(alpha = sc.alpha * 0.95f),
        topLeft = Offset(pBase.x + dx * 0.22f - tw * 0.18f, pBase.y + dy * 0.16f - th * 0.14f),
        size = Size(tw * 0.36f, th * 0.26f)
    )
}

private fun DrawScope.drawGroundLightPools(
    toIso: (Float, Float, Float) -> Offset,
    tw: Float,
    th: Float,
    lighting: LightingFrame,
    cottages: List<CottageSpec>,
    lampPosts: List<Offset>,
    time: Float
) {
    val flicker = 0.94f + 0.06f * sin(time * 6.2f)
    val warm = Color(0xFFFFCA68)

    cottages.forEach { c ->
        val frontCenter = toIso(c.x + c.w * 0.5f, c.y + c.d + 0.25f, 0f)
        val sideCenter = toIso(c.x + c.w + 0.25f, c.y + c.d * 0.5f, 0f)
        val radius = tw * 1.45f
        val strength = lighting.windowGlow * flicker * 0.42f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(warm.copy(alpha = strength), Color.Transparent),
                center = frontCenter,
                radius = radius
            ),
            radius = radius,
            center = frontCenter
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(warm.copy(alpha = strength * 0.85f), Color.Transparent),
                center = sideCenter,
                radius = radius * 0.85f
            ),
            radius = radius * 0.85f,
            center = sideCenter
        )
    }

    lampPosts.forEachIndexed { idx, pos ->
        val base = toIso(pos.x, pos.y, 0f)
        val lFlick = 0.92f + 0.08f * sin(time * 5.3f + idx * 2.1f)
        val r = tw * 1.25f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFD87A).copy(alpha = lighting.lanternGlow * lFlick * 0.46f), Color.Transparent),
                center = base,
                radius = r
            ),
            radius = r,
            center = base
        )
    }
}

private fun DrawScope.drawCottage(
    toIso: (Float, Float, Float) -> Offset,
    tw: Float,
    th: Float,
    c: CottageSpec,
    lighting: LightingFrame,
    time: Float
) {
    val wallH = th * 2.15f
    val ridgeH = wallH + th * 1.55f

    val bFL = toIso(c.x, c.y + c.d, 0f)
    val bFR = toIso(c.x + c.w, c.y + c.d, 0f)
    val bBR = toIso(c.x + c.w, c.y, 0f)
    val bBL = toIso(c.x, c.y, 0f)

    val tFL = bFL.copy(y = bFL.y - wallH)
    val tFR = bFR.copy(y = bFR.y - wallH)
    val tBR = bBR.copy(y = bBR.y - wallH)
    val tBL = bBL.copy(y = bBL.y - wallH)

    val ridgeFront = toIso(c.x + c.w * 0.5f, c.y + c.d, ridgeH)
    val ridgeBack = toIso(c.x + c.w * 0.5f, c.y, ridgeH)

    val frontWallColor = lerp(c.wallColor, lighting.ambientOverlay, lighting.ambientAlpha * 0.48f)
    val sideWallColor = lerp(c.wallSideColor, lighting.ambientOverlay, lighting.ambientAlpha * 0.54f)
    val roofFrontCol = lerp(c.roofColor, lighting.ambientOverlay, lighting.ambientAlpha * 0.46f)
    val roofSideCol = lerp(c.roofSideColor, lighting.ambientOverlay, lighting.ambientAlpha * 0.52f)

    // Left (front) wall with gable triangle
    val leftWall = Path().apply {
        moveTo(bFL.x, bFL.y)
        lineTo(bFR.x, bFR.y)
        lineTo(tFR.x, tFR.y)
        lineTo(ridgeFront.x, ridgeFront.y)
        lineTo(tFL.x, tFL.y)
        close()
    }
    drawPath(leftWall, frontWallColor)

    // Right wall
    val rightWall = Path().apply {
        moveTo(bFR.x, bFR.y)
        lineTo(bBR.x, bBR.y)
        lineTo(tBR.x, tBR.y)
        lineTo(tFR.x, tFR.y)
        close()
    }
    drawPath(rightWall, sideWallColor)

    // Left roof slope (overhanging slightly)
    val overhang = tw * 0.14f
    val leftRoof = Path().apply {
        moveTo(tFL.x - overhang, tFL.y + th * 0.08f)
        lineTo(ridgeFront.x, ridgeFront.y - th * 0.1f)
        lineTo(ridgeBack.x, ridgeBack.y - th * 0.1f)
        lineTo(tBL.x - overhang, tBL.y + th * 0.08f)
        close()
    }
    drawPath(leftRoof, roofFrontCol)

    // Right roof slope
    val rightRoof = Path().apply {
        moveTo(ridgeFront.x, ridgeFront.y - th * 0.1f)
        lineTo(tFR.x + overhang, tFR.y + th * 0.1f)
        lineTo(tBR.x + overhang, tBR.y + th * 0.1f)
        lineTo(ridgeBack.x, ridgeBack.y - th * 0.1f)
        close()
    }
    drawPath(rightRoof, roofSideCol)

    // Stone chimney + curling smoke
    val chimneyBase = toIso(c.x + c.w * 0.72f, c.y + c.d * 0.35f, ridgeH * 0.85f)
    drawRect(
        color = lerp(Color(0xFF9C958B), lighting.ambientOverlay, lighting.ambientAlpha * 0.5f),
        topLeft = Offset(chimneyBase.x - tw * 0.14f, chimneyBase.y - th * 0.65f),
        size = Size(tw * 0.28f, th * 0.8f)
    )
    for (s in 0 until 4) {
        val sp = ((time * 0.38f + s * 0.25f) % 1f)
        val driftX = sin(time * 1.4f + s * 2f) * tw * 0.12f + sp * tw * 0.32f
        val puffCenter = Offset(chimneyBase.x + driftX, chimneyBase.y - th * 0.85f - sp * th * 2.2f)
        drawCircle(
            color = lerp(Color.White, Color(0xFFFFD8A8), lighting.windowGlow * 0.35f)
                .copy(alpha = (1f - sp) * 0.38f),
            radius = tw * (0.09f + sp * 0.16f),
            center = puffCenter
        )
    }

    // Wooden door
    val doorBase = toIso(c.x + c.w * 0.5f, c.y + c.d, 0f)
    val doorW = tw * 0.26f
    val doorH = th * 1.05f
    drawRoundRect(
        color = lerp(Color(0xFF6B472E), lighting.ambientOverlay, lighting.ambientAlpha * 0.4f),
        topLeft = Offset(doorBase.x - doorW / 2f, doorBase.y - doorH),
        size = Size(doorW, doorH),
        cornerRadius = CornerRadius(6f, 6f)
    )
    if (c.isPlayerHome) {
        // Warm brass doorknob + subtle player home marker wreath
        drawCircle(Color(0xFFFFD166), radius = 3.5f, center = Offset(doorBase.x + doorW * 0.28f, doorBase.y - doorH * 0.44f))
        drawCircle(Color(0xFF5D9E5C), radius = 5.5f, center = Offset(doorBase.x, doorBase.y - doorH * 0.72f), style = Stroke(width = 2.6f))
    }

    // Glowing cottage windows! Smooth cool sky glass -> warm glowing honey light as night falls
    val flicker = 0.94f + 0.06f * sin(time * 5.8f + c.x * 3f)
    val windowGlassDay = Color(0xFFA9CDE6)
    val windowGlassNight = Color(0xFFFFD873)
    val windowColor = lerp(windowGlassDay, windowGlassNight, (lighting.windowGlow * flicker).coerceIn(0f, 1f))
    val glowAlpha = lighting.windowGlow * flicker

    val frontWinCenter = Offset(
        (bFL.x + bFR.x) / 2f - tw * 0.25f,
        (bFL.y + bFR.y) / 2f - wallH * 0.52f
    )
    val gableWinCenter = Offset(ridgeFront.x, ridgeFront.y + th * 0.85f)
    val sideWinCenter = Offset(
        (bFR.x + bBR.x) / 2f,
        (bFR.y + bBR.y) / 2f - wallH * 0.50f
    )

    drawGlowingWindow(frontWinCenter, tw * 0.26f, th * 0.62f, windowColor, c.shutterColor, glowAlpha)
    drawGlowingWindow(gableWinCenter, tw * 0.22f, th * 0.50f, windowColor, c.shutterColor, glowAlpha)
    drawGlowingWindow(sideWinCenter, tw * 0.28f, th * 0.62f, windowColor, c.shutterColor, glowAlpha)
}

private fun DrawScope.drawGlowingWindow(
    center: Offset,
    w: Float,
    h: Float,
    glassColor: Color,
    frameColor: Color,
    glowAlpha: Float
) {
    if (glowAlpha > 0.05f) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFCC66).copy(alpha = glowAlpha * 0.68f), Color.Transparent),
                center = center,
                radius = maxOf(w, h) * 1.9f
            ),
            radius = maxOf(w, h) * 1.9f,
            center = center
        )
    }
    drawRoundRect(
        color = frameColor,
        topLeft = Offset(center.x - w / 2f - 3f, center.y - h / 2f - 3f),
        size = Size(w + 6f, h + 6f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = glassColor,
        topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
        size = Size(w, h),
        cornerRadius = CornerRadius(3f, 3f)
    )
    // Window cross mullions
    drawLine(frameColor, Offset(center.x, center.y - h / 2f), Offset(center.x, center.y + h / 2f), strokeWidth = 2f)
    drawLine(frameColor, Offset(center.x - w / 2f, center.y), Offset(center.x + w / 2f, center.y), strokeWidth = 2f)
}

private fun DrawScope.drawTree(
    toIso: (Float, Float, Float) -> Offset,
    tw: Float,
    th: Float,
    t: TreeSpec,
    lighting: LightingFrame,
    time: Float
) {
    val base = toIso(t.x, t.y, 0f)
    val sway = sin(time * 1.6f + t.x * 2.1f) * tw * 0.04f * t.scale
    val trunkCol = lerp(Color(0xFF6B4E37), lighting.ambientOverlay, lighting.ambientAlpha * 0.5f)
    drawRect(
        color = trunkCol,
        topLeft = Offset(base.x - tw * 0.08f * t.scale, base.y - th * 0.9f * t.scale),
        size = Size(tw * 0.16f * t.scale, th * 0.9f * t.scale)
    )
    if (t.isPine) {
        val pineDark = lerp(Color(0xFF355E44), lighting.ambientOverlay, lighting.ambientAlpha * 0.55f)
        val pineLight = lerp(Color(0xFF4F8259), lighting.ambientOverlay, lighting.ambientAlpha * 0.45f)
        for (tier in 0..2) {
            val tierY = base.y - th * (0.75f + tier * 0.72f) * t.scale
            val tierW = tw * (0.55f - tier * 0.13f) * t.scale
            val tierH = th * 1.15f * t.scale
            val swayAmt = sway * (tier + 1) * 0.4f
            val path = Path().apply {
                moveTo(base.x + swayAmt, tierY - tierH)
                lineTo(base.x + tierW, tierY)
                lineTo(base.x - tierW, tierY)
                close()
            }
            drawPath(path, if (tier == 2) pineLight else pineDark)
        }
    } else {
        val foliageMain = lerp(Color(0xFF5D9655), lighting.ambientOverlay, lighting.ambientAlpha * 0.48f)
        val foliageHi = lerp(Color(0xFF83B86A), lighting.ambientOverlay, lighting.ambientAlpha * 0.35f)
        drawCircle(foliageMain, tw * 0.40f * t.scale, Offset(base.x + sway, base.y - th * 1.65f * t.scale))
        drawCircle(foliageHi, tw * 0.25f * t.scale, Offset(base.x + sway - tw * 0.12f * t.scale, base.y - th * 1.85f * t.scale))
        drawCircle(foliageMain, tw * 0.28f * t.scale, Offset(base.x + sway + tw * 0.2f * t.scale, base.y - th * 1.45f * t.scale))
    }
}

private fun DrawScope.drawLampPost(
    toIso: (Float, Float, Float) -> Offset,
    tw: Float,
    th: Float,
    pos: Offset,
    lighting: LightingFrame,
    time: Float,
    idx: Int
) {
    val base = toIso(pos.x, pos.y, 0f)
    val postH = th * 1.85f
    drawLine(
        color = Color(0xFF2D3338),
        start = base,
        end = Offset(base.x, base.y - postH),
        strokeWidth = 4.2f,
        cap = StrokeCap.Round
    )
    val lampCenter = Offset(base.x, base.y - postH - 2f)
    val flicker = 0.92f + 0.08f * sin(time * 6.5f + idx * 1.7f)
    val glow = lighting.lanternGlow * flicker
    if (glow > 0.05f) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFD873).copy(alpha = glow * 0.72f), Color.Transparent),
                center = lampCenter,
                radius = tw * 0.75f
            ),
            radius = tw * 0.75f,
            center = lampCenter
        )
    }
    drawCircle(
        color = lerp(Color(0xFFD6E0E8), Color(0xFFFFEA99), glow),
        radius = tw * 0.10f,
        center = lampCenter
    )
}

private fun DrawScope.drawVillageWell(
    toIso: (Float, Float, Float) -> Offset,
    tw: Float,
    th: Float,
    pos: Offset,
    lighting: LightingFrame
) {
    val base = toIso(pos.x, pos.y, 0f)
    val stone = lerp(Color(0xFF9C9891), lighting.ambientOverlay, lighting.ambientAlpha * 0.5f)
    val roof = lerp(Color(0xFFA86240), lighting.ambientOverlay, lighting.ambientAlpha * 0.45f)
    drawOval(stone, Offset(base.x - tw * 0.30f, base.y - th * 0.36f), Size(tw * 0.60f, th * 0.42f))
    drawOval(lighting.waterSurface, Offset(base.x - tw * 0.21f, base.y - th * 0.30f), Size(tw * 0.42f, th * 0.26f))
    drawLine(Color(0xFF6B4E37), Offset(base.x - tw * 0.22f, base.y - th * 0.22f), Offset(base.x - tw * 0.22f, base.y - th * 1.1f), strokeWidth = 3.5f)
    drawLine(Color(0xFF6B4E37), Offset(base.x + tw * 0.22f, base.y - th * 0.22f), Offset(base.x + tw * 0.22f, base.y - th * 1.1f), strokeWidth = 3.5f)
    val path = Path().apply {
        moveTo(base.x, base.y - th * 1.55f)
        lineTo(base.x + tw * 0.34f, base.y - th * 1.0f)
        lineTo(base.x - tw * 0.34f, base.y - th * 1.0f)
        close()
    }
    drawPath(path, roof)
}

private fun DrawScope.drawCrop(
    toIso: (Float, Float, Float) -> Offset,
    tw: Float,
    th: Float,
    plot: FarmPlot,
    lighting: LightingFrame,
    time: Float
) {
    val stage = PlotStage.fromName(plot.stage)
    val crop = CropType.fromName(plot.cropType)
    if (stage == PlotStage.EMPTY || crop == CropType.NONE) return
    val center = toIso(plot.gridX + 0.5f, plot.gridY + 0.5f, 0f)
    val progress = plot.growthProgress.toFloat().coerceIn(0.15f, 1f)
    val bounce = if (stage == PlotStage.READY) sin(time * 4.5f + plot.gridX) * 2.5f else 0f
    val stemH = th * (0.35f + progress * 0.85f)
    val stemColor = lerp(crop.color, lighting.ambientOverlay, lighting.ambientAlpha * 0.35f)
    drawLine(stemColor, center, Offset(center.x, center.y - stemH + bounce), strokeWidth = 3.5f, cap = StrokeCap.Round)
    val bloomR = tw * (0.07f + progress * 0.13f)
    val bloomColor = lerp(crop.bloomColor, lighting.ambientOverlay, lighting.ambientAlpha * 0.3f)
    if (stage == PlotStage.READY || progress > 0.55f) {
        drawCircle(bloomColor, bloomR, Offset(center.x, center.y - stemH + bounce))
        drawCircle(stemColor, bloomR * 0.52f, Offset(center.x - bloomR * 0.9f, center.y - stemH * 0.55f + bounce))
        drawCircle(stemColor, bloomR * 0.52f, Offset(center.x + bloomR * 0.9f, center.y - stemH * 0.55f + bounce))
    } else {
        drawCircle(stemColor, bloomR, Offset(center.x - bloomR * 0.6f, center.y - stemH + bounce))
        drawCircle(stemColor, bloomR, Offset(center.x + bloomR * 0.6f, center.y - stemH + bounce))
    }
}

private fun DrawScope.drawVillager(
    base: Offset,
    tileW: Float,
    profile: VillageProfile,
    isWalking: Boolean,
    animTime: Float,
    lighting: LightingFrame,
    isFishing: Boolean,
    bobberTarget: Offset
) {
    val bob = if (isWalking) kotlin.math.abs(sin(animTime * 11f)) * tileW * 0.11f else sin(animTime * 2.5f) * tileW * 0.025f
    val skin = lerp(SkinTone.fromName(profile.avatarSkin).color, lighting.ambientOverlay, lighting.ambientAlpha * 0.25f)
    val hairCol = HairColor.fromName(profile.avatarHairColor).color
    val hairStyle = HairStyle.fromName(profile.avatarHairStyle)
    val outfitCol = OutfitColor.fromName(profile.avatarOutfitColor).color
    val outfitStyle = OutfitStyle.fromName(profile.avatarOutfit)
    val hat = HatStyle.fromName(profile.avatarHat)
    val acc = AccessoryStyle.fromName(profile.avatarAccessory)

    // Backpack behind body
    if (acc == AccessoryStyle.BACKPACK) {
        drawRoundRect(
            color = Color(0xFF9E6B40),
            topLeft = Offset(base.x - tileW * 0.22f, base.y - tileW * 0.52f - bob),
            size = Size(tileW * 0.18f, tileW * 0.28f),
            cornerRadius = CornerRadius(6f, 6f)
        )
    }

    // Little boots
    val legSwing = if (isWalking) sin(animTime * 11f) * tileW * 0.06f else 0f
    drawCircle(Color(0xFF4F3828), tileW * 0.065f, Offset(base.x - tileW * 0.08f, base.y - tileW * 0.04f - legSwing))
    drawCircle(Color(0xFF4F3828), tileW * 0.065f, Offset(base.x + tileW * 0.08f, base.y - tileW * 0.04f + legSwing))

    // Torso / outfit
    drawRoundRect(
        color = outfitCol,
        topLeft = Offset(base.x - tileW * 0.18f, base.y - tileW * 0.52f - bob),
        size = Size(tileW * 0.36f, tileW * 0.42f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    if (outfitStyle == OutfitStyle.OVERALLS || outfitStyle == OutfitStyle.APRON) {
        drawRoundRect(
            color = Color(0xFFFAF3E3),
            topLeft = Offset(base.x - tileW * 0.13f, base.y - tileW * 0.50f - bob),
            size = Size(tileW * 0.26f, tileW * 0.14f),
            cornerRadius = CornerRadius(5f, 5f)
        )
    }
    if (acc == AccessoryStyle.SCARF) {
        drawRoundRect(
            color = Color(0xFFC95E48),
            topLeft = Offset(base.x - tileW * 0.17f, base.y - tileW * 0.54f - bob),
            size = Size(tileW * 0.34f, tileW * 0.09f),
            cornerRadius = CornerRadius(6f, 6f)
        )
    }

    // Head
    val headCenter = Offset(base.x, base.y - tileW * 0.72f - bob)
    val headR = tileW * 0.20f
    drawCircle(skin, headR, headCenter)

    // Hair back/top
    drawCircle(hairCol, headR * 1.03f, Offset(headCenter.x, headCenter.y - headR * 0.25f))
    if (hairStyle == HairStyle.BUN) {
        drawCircle(hairCol, headR * 0.45f, Offset(headCenter.x, headCenter.y - headR * 1.15f))
    } else if (hairStyle == HairStyle.PONYTAIL) {
        drawOval(hairCol, Offset(headCenter.x + headR * 0.6f, headCenter.y - headR * 0.35f), Size(headR * 0.55f, headR * 1.0f))
    } else if (hairStyle == HairStyle.CURLS) {
        drawCircle(hairCol, headR * 0.42f, Offset(headCenter.x - headR * 0.85f, headCenter.y + headR * 0.1f))
        drawCircle(hairCol, headR * 0.42f, Offset(headCenter.x + headR * 0.85f, headCenter.y + headR * 0.1f))
    } else if (hairStyle == HairStyle.BOB) {
        drawRoundRect(
            hairCol,
            Offset(headCenter.x - headR * 1.05f, headCenter.y - headR * 0.2f),
            Size(headR * 2.1f, headR * 0.7f),
            CornerRadius(8f, 8f)
        )
    }

    // Face patch + cute eyes + rosy cheeks
    drawCircle(skin, headR * 0.82f, Offset(headCenter.x, headCenter.y + headR * 0.12f))
    drawCircle(Color(0xFF2B2624), headR * 0.11f, Offset(headCenter.x - headR * 0.3f, headCenter.y + headR * 0.16f))
    drawCircle(Color(0xFF2B2624), headR * 0.11f, Offset(headCenter.x + headR * 0.3f, headCenter.y + headR * 0.16f))
    drawCircle(Color(0xFFF29C8F).copy(alpha = 0.55f), headR * 0.14f, Offset(headCenter.x - headR * 0.5f, headCenter.y + headR * 0.34f))
    drawCircle(Color(0xFFF29C8F).copy(alpha = 0.55f), headR * 0.14f, Offset(headCenter.x + headR * 0.5f, headCenter.y + headR * 0.34f))

    if (acc == AccessoryStyle.GLASSES) {
        drawCircle(Color(0xFF2E2A27), headR * 0.22f, Offset(headCenter.x - headR * 0.3f, headCenter.y + headR * 0.16f), style = Stroke(2f))
        drawCircle(Color(0xFF2E2A27), headR * 0.22f, Offset(headCenter.x + headR * 0.3f, headCenter.y + headR * 0.16f), style = Stroke(2f))
    }

    // Hat
    when (hat) {
        HatStyle.SUNHAT -> {
            drawOval(Color(0xFFEBD08A), Offset(headCenter.x - headR * 1.45f, headCenter.y - headR * 0.72f), Size(headR * 2.9f, headR * 0.72f))
            drawRoundRect(Color(0xFFDAB666), Offset(headCenter.x - headR * 0.85f, headCenter.y - headR * 1.2f), Size(headR * 1.7f, headR * 0.65f), CornerRadius(10f, 10f))
            drawRect(Color(0xFFC96F4B), Offset(headCenter.x - headR * 0.85f, headCenter.y - headR * 0.68f), Size(headR * 1.7f, headR * 0.16f))
        }
        HatStyle.BEANIE -> {
            drawRoundRect(Color(0xFFC96F4B), Offset(headCenter.x - headR * 0.96f, headCenter.y - headR * 1.25f), Size(headR * 1.92f, headR * 0.82f), CornerRadius(16f, 16f))
            drawCircle(Color(0xFFFAF3E3), headR * 0.28f, Offset(headCenter.x, headCenter.y - headR * 1.32f))
        }
        HatStyle.FLOWER_CROWN -> {
            val colors = listOf(Color(0xFFF4B6C2), Color(0xFFFFE58A), Color(0xFF9ED2A6), Color(0xFFC5A3E0))
            colors.forEachIndexed { idx, col ->
                drawCircle(col, headR * 0.24f, Offset(headCenter.x - headR * 0.72f + idx * headR * 0.48f, headCenter.y - headR * 0.65f))
            }
        }
        HatStyle.BERET -> {
            drawOval(Color(0xFF5D465E), Offset(headCenter.x - headR * 1.15f, headCenter.y - headR * 1.18f), Size(headR * 2.3f, headR * 0.82f))
        }
        HatStyle.NONE -> Unit
    }

    // Fishing rod & shimmering line when fishing
    if (isFishing) {
        val hand = Offset(base.x + tileW * 0.18f, base.y - tileW * 0.36f - bob)
        val tip = Offset(base.x + tileW * 0.78f, base.y - tileW * 0.95f - bob)
        drawLine(Color(0xFF7D5332), hand, tip, strokeWidth = 3.5f, cap = StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.72f), tip, bobberTarget, strokeWidth = 1.6f)
    }
}

private fun DrawScope.drawFireflies(
    toIso: (Float, Float, Float) -> Offset,
    time: Float,
    alpha: Float
) {
    for (i in 0 until 14) {
        val gx = 1.8f + ((i * 2.3f) % 8.6f) + sin(time * 0.7f + i * 1.3f) * 0.35f
        val gy = 2.5f + ((i * 1.9f) % 7.5f) + cos(time * 0.55f + i * 1.7f) * 0.35f
        val elev = 18f + sin(time * 1.8f + i) * 14f
        val pos = toIso(gx, gy, elev)
        val pulse = (0.35f + 0.65f * (0.5f + 0.5f * sin(time * 3.1f + i * 2.3f))) * alpha
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFE985).copy(alpha = pulse), Color.Transparent),
                center = pos,
                radius = 16f
            ),
            radius = 16f,
            center = pos
        )
        drawCircle(Color(0xFFFFFBE0).copy(alpha = pulse), radius = 2.6f, center = pos)
    }
}

private fun DrawScope.drawParticles(
    toIso: (Float, Float, Float) -> Offset,
    tileW: Float,
    particles: List<WorldParticle>
) {
    particles.forEach { p ->
        val pos = toIso(p.gridX, p.gridY, p.heightOffset)
        drawCircle(p.color.copy(alpha = p.life), radius = tileW * 0.085f * p.life, center = pos)
        val label = p.label
        if (label != null) {
            drawIntoCanvas { canvas ->
                val paint = Paint().apply {
                    color = Color(0xFFFFF6D6).copy(alpha = p.life).toArgb()
                    textSize = (tileW * 0.34f).coerceIn(22f, 40f)
                    isAntiAlias = true
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    setShadowLayer(4f, 0f, 2f, Color.Black.copy(alpha = 0.65f * p.life).toArgb())
                }
                canvas.nativeCanvas.drawText(label, pos.x, pos.y - 14f, paint)
            }
        }
    }
}
