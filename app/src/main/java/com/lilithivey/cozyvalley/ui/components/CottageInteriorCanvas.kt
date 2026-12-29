package com.lilithivey.cozyvalley.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import com.lilithivey.cozyvalley.data.FurnitureCatalog
import com.lilithivey.cozyvalley.data.PlacedFurniture
import com.lilithivey.cozyvalley.engine.LightingFrame
import kotlin.math.sin

@Composable
fun CottageInteriorCanvas(
    lighting: LightingFrame,
    furniture: List<PlacedFurniture>,
    placingCatalogId: String?,
    selectedPlacedId: String?,
    onTileTapped: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var animTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { nanos ->
                animTime = ((nanos - start) / 1_000_000_000f)
            }
        }
    }

    var originX by remember { mutableFloatStateOf(0f) }
    var originY by remember { mutableFloatStateOf(0f) }
    var tileW by remember { mutableFloatStateOf(72f) }
    var tileH by remember { mutableFloatStateOf(36f) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(placingCatalogId, selectedPlacedId) {
                detectTapGestures { tap ->
                    if (tileW > 0f && tileH > 0f) {
                        val sx = tap.x - originX
                        val sy = tap.y - originY
                        val gx = ((sx / (tileW / 2f) + sy / (tileH / 2f)) / 2f).toInt()
                        val gy = ((sy / (tileH / 2f) - sx / (tileW / 2f)) / 2f).toInt()
                        if (gx in 0..5 && gy in 0..5) {
                            onTileTapped(gx, gy)
                        }
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height

        // Cozy surrounding dusk/day backdrop outside cutaway walls
        drawRect(
            brush = Brush.verticalGradient(
                0f to lerp(lighting.skyTop, Color(0xFF1A1F29), 0.35f),
                1f to lerp(lighting.skyMid, Color(0xFF23242E), 0.45f)
            ),
            size = size
        )

        val tw = minOf(w / 6.8f, h / 5.6f).coerceIn(50f, 108f)
        val th = tw * 0.5f
        val ox = w / 2f
        val oy = h * 0.36f
        originX = ox
        originY = oy
        tileW = tw
        tileH = th

        fun toIso(gx: Float, gy: Float, elev: Float = 0f): Offset = Offset(
            ox + (gx - gy) * (tw / 2f),
            oy + (gx + gy) * (th / 2f) - elev
        )

        val wallH = th * 3.4f
        val cTop = toIso(0f, 0f)
        val cRight = toIso(6f, 0f)
        val cBottom = toIso(6f, 6f)
        val cLeft = toIso(0f, 6f)

        // Left back plaster wall
        val leftWallCol = lerp(Color(0xFFF3E9D7), Color(0xFF7B7680), lighting.windowGlow * 0.45f)
        val rightWallCol = lerp(Color(0xFFE4D6C0), Color(0xFF63606B), lighting.windowGlow * 0.50f)

        drawPath(
            Path().apply {
                moveTo(cTop.x, cTop.y)
                lineTo(cLeft.x, cLeft.y)
                lineTo(cLeft.x, cLeft.y - wallH)
                lineTo(cTop.x, cTop.y - wallH)
                close()
            },
            leftWallCol
        )

        // Right back plaster wall
        drawPath(
            Path().apply {
                moveTo(cTop.x, cTop.y)
                lineTo(cRight.x, cRight.y)
                lineTo(cRight.x, cRight.y - wallH)
                lineTo(cTop.x, cTop.y - wallH)
                close()
            },
            rightWallCol
        )

        // Windows looking out directly at live dynamic sky!
        val skyPaneTop = lighting.skyMid
        val skyPaneBot = lighting.skyHorizon
        drawInteriorWindow(toIso(3.2f, 0f, wallH * 0.54f), tw * 1.1f, th * 1.45f, skyPaneTop, skyPaneBot, lighting.starAlpha)
        drawInteriorWindow(toIso(0f, 2.8f, wallH * 0.54f), tw * 1.1f, th * 1.45f, skyPaneTop, skyPaneBot, lighting.starAlpha)

        // Thick wooden floor platform base
        val slab = th * 0.65f
        drawPath(
            Path().apply {
                moveTo(cLeft.x, cLeft.y)
                lineTo(cBottom.x, cBottom.y)
                lineTo(cBottom.x, cBottom.y + slab)
                lineTo(cLeft.x, cLeft.y + slab)
                close()
            },
            Color(0xFF69482E)
        )
        drawPath(
            Path().apply {
                moveTo(cBottom.x, cBottom.y)
                lineTo(cRight.x, cRight.y)
                lineTo(cRight.x, cRight.y + slab)
                lineTo(cBottom.x, cBottom.y + slab)
                close()
            },
            Color(0xFF4F3420)
        )

        // Floorboard isometric tiles
        val editHighlight = placingCatalogId != null || selectedPlacedId != null
        for (gx in 0..5) {
            for (gy in 0..5) {
                val baseFloor = if ((gx + gy) % 2 == 0) Color(0xFFC2956A) else Color(0xFFB5865B)
                val tinted = lerp(baseFloor, Color(0xFF534857), lighting.windowGlow * 0.42f)
                val pTop = toIso(gx.toFloat(), gy.toFloat())
                val path = Path().apply {
                    moveTo(pTop.x, pTop.y)
                    lineTo(pTop.x + tw / 2f, pTop.y + th / 2f)
                    lineTo(pTop.x, pTop.y + th)
                    lineTo(pTop.x - tw / 2f, pTop.y + th / 2f)
                    close()
                }
                drawPath(path, tinted)
                if (editHighlight) {
                    drawPath(path, Color.White.copy(alpha = 0.25f), style = Stroke(width = 1.6f))
                }
            }
        }

        // Welcome exit doorway mat
        val matTop = toIso(2.5f, 5.15f)
        drawPath(
            Path().apply {
                moveTo(matTop.x, matTop.y)
                lineTo(matTop.x + tw * 0.48f, matTop.y + th * 0.48f)
                lineTo(matTop.x, matTop.y + th * 0.96f)
                lineTo(matTop.x - tw * 0.48f, matTop.y + th * 0.48f)
                close()
            },
            Color(0xFFC96F4B)
        )

        // Warm light pools cast by hearth fireplace, lamps, and garlands!
        val flicker = 0.92f + 0.08f * sin(animTime * 6.5f)
        furniture.forEach { placed ->
            val item = FurnitureCatalog.byId(placed.catalogId) ?: return@forEach
            if (item.emitsWarmLight) {
                val c = toIso(placed.roomX + 0.5f, placed.roomY + 0.5f)
                val alpha = (0.28f + lighting.windowGlow * 0.42f) * flicker
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFCF70).copy(alpha = alpha), Color.Transparent),
                        center = c,
                        radius = tw * 1.9f
                    ),
                    radius = tw * 1.9f,
                    center = c
                )
            }
        }

        // Depth-sort rugs beneath standing furniture
        val sorted = furniture.sortedWith(
            compareBy({ if (it.catalogId == "woven_rug") 0 else 1 }, { it.roomX + it.roomY })
        )
        sorted.forEach { placed ->
            val item = FurnitureCatalog.byId(placed.catalogId) ?: return@forEach
            val base = toIso(placed.roomX + 0.5f, placed.roomY + 0.5f)
            drawFurniturePiece(base, tw, th, item.id, item.primaryColor, item.accentColor, selectedPlacedId == placed.id, animTime, lighting.windowGlow)
        }
    }
}

private fun DrawScope.drawInteriorWindow(
    center: Offset,
    w: Float,
    h: Float,
    skyTop: Color,
    skyBot: Color,
    starAlpha: Float
) {
    drawRoundRect(Color(0xFF7A5638), Offset(center.x - w / 2f - 5f, center.y - h / 2f - 5f), Size(w + 10f, h + 10f), CornerRadius(8f, 8f))
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(skyTop, skyBot), center.y - h / 2f, center.y + h / 2f),
        topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
        size = Size(w, h),
        cornerRadius = CornerRadius(6f, 6f)
    )
    if (starAlpha > 0.1f) {
        drawCircle(Color(0xFFFFF8DC).copy(alpha = starAlpha), 2.5f, Offset(center.x - w * 0.22f, center.y - h * 0.18f))
        drawCircle(Color(0xFFFFF8DC).copy(alpha = starAlpha), 2f, Offset(center.x + w * 0.25f, center.y - h * 0.1f))
    }
    drawLine(Color(0xFF7A5638), Offset(center.x, center.y - h / 2f), Offset(center.x, center.y + h / 2f), strokeWidth = 4f)
    drawLine(Color(0xFF7A5638), Offset(center.x - w / 2f, center.y), Offset(center.x + w / 2f, center.y), strokeWidth = 4f)
}

private fun DrawScope.drawFurniturePiece(
    base: Offset,
    tw: Float,
    th: Float,
    catalogId: String,
    primary: Color,
    accent: Color,
    isSelected: Boolean,
    time: Float,
    nightFactor: Float
) {
    if (isSelected) {
        drawOval(
            color = Color(0xFFFFE58A),
            topLeft = Offset(base.x - tw * 0.45f, base.y - th * 0.35f),
            size = Size(tw * 0.9f, th * 0.7f),
            style = Stroke(width = 4f)
        )
    }

    when (catalogId) {
        "woven_rug" -> {
            drawOval(primary, Offset(base.x - tw * 0.85f, base.y - th * 0.65f), Size(tw * 1.7f, th * 1.3f))
            drawOval(accent, Offset(base.x - tw * 0.65f, base.y - th * 0.48f), Size(tw * 1.3f, th * 0.96f), style = Stroke(4f))
        }
        "hearth_fireplace" -> {
            drawRoundRect(primary, Offset(base.x - tw * 0.48f, base.y - th * 1.95f), Size(tw * 0.96f, th * 2.1f), CornerRadius(10f, 10f))
            drawRoundRect(Color(0xFF2B2220), Offset(base.x - tw * 0.28f, base.y - th * 0.95f), Size(tw * 0.56f, th * 1.0f), CornerRadius(10f, 10f))
            val f = 0.85f + 0.15f * sin(time * 9f)
            drawCircle(accent, tw * 0.2f * f, Offset(base.x, base.y - th * 0.35f))
            drawCircle(Color(0xFFFFF0A8), tw * 0.11f * f, Offset(base.x, base.y - th * 0.3f))
        }
        "oak_table" -> {
            drawRect(Color(0xFF6B4729), Offset(base.x - tw * 0.32f, base.y - th * 0.55f), Size(tw * 0.08f, th * 0.6f))
            drawRect(Color(0xFF6B4729), Offset(base.x + tw * 0.24f, base.y - th * 0.55f), Size(tw * 0.08f, th * 0.6f))
            drawOval(primary, Offset(base.x - tw * 0.46f, base.y - th * 0.85f), Size(tw * 0.92f, th * 0.65f))
            drawOval(accent, Offset(base.x - tw * 0.40f, base.y - th * 0.80f), Size(tw * 0.80f, th * 0.52f))
        }
        "table_lamp", "floor_lantern" -> {
            drawLine(Color(0xFF4F3828), base, Offset(base.x, base.y - th * 1.25f), strokeWidth = 5f)
            val shadeCol = lerp(accent, Color(0xFFFFF1A8), nightFactor)
            drawRoundRect(shadeCol, Offset(base.x - tw * 0.22f, base.y - th * 1.65f), Size(tw * 0.44f, th * 0.55f), CornerRadius(10f, 10f))
        }
        "monstera_plant" -> {
            drawRoundRect(accent, Offset(base.x - tw * 0.18f, base.y - th * 0.55f), Size(tw * 0.36f, th * 0.58f), CornerRadius(8f, 8f))
            drawCircle(primary, tw * 0.25f, Offset(base.x - tw * 0.12f, base.y - th * 0.95f))
            drawCircle(primary, tw * 0.22f, Offset(base.x + tw * 0.14f, base.y - th * 1.05f))
            drawCircle(Color(0xFF6DA678), tw * 0.2f, Offset(base.x, base.y - th * 1.25f))
        }
        "quilt_bed" -> {
            drawRoundRect(Color(0xFF7D583B), Offset(base.x - tw * 0.55f, base.y - th * 0.88f), Size(tw * 1.1f, th * 0.95f), CornerRadius(10f, 10f))
            drawRoundRect(primary, Offset(base.x - tw * 0.48f, base.y - th * 0.72f), Size(tw * 0.96f, th * 0.76f), CornerRadius(10f, 10f))
            drawRoundRect(accent, Offset(base.x - tw * 0.44f, base.y - th * 0.84f), Size(tw * 0.42f, th * 0.34f), CornerRadius(10f, 10f))
        }
        "armchair" -> {
            drawRoundRect(primary, Offset(base.x - tw * 0.34f, base.y - th * 1.15f), Size(tw * 0.68f, th * 1.1f), CornerRadius(14f, 14f))
            drawRoundRect(accent, Offset(base.x - tw * 0.24f, base.y - th * 0.62f), Size(tw * 0.48f, th * 0.42f), CornerRadius(10f, 10f))
        }
        "bookshelf" -> {
            drawRoundRect(primary, Offset(base.x - tw * 0.42f, base.y - th * 2.0f), Size(tw * 0.84f, th * 2.05f), CornerRadius(8f, 8f))
            for (r in 0..2) {
                val y = base.y - th * (0.48f + r * 0.52f)
                drawRect(Color(0xFF5A3B23), Offset(base.x - tw * 0.35f, y), Size(tw * 0.70f, th * 0.38f))
                drawRect(accent, Offset(base.x - tw * 0.3f, y + 4f), Size(tw * 0.14f, th * 0.28f))
                drawRect(Color(0xFFC96F4B), Offset(base.x - tw * 0.12f, y + 4f), Size(tw * 0.12f, th * 0.28f))
                drawRect(Color(0xFFD9AE5F), Offset(base.x + tw * 0.06f, y + 4f), Size(tw * 0.15f, th * 0.28f))
            }
        }
        else -> {
            drawRoundRect(primary, Offset(base.x - tw * 0.32f, base.y - th * 1.1f), Size(tw * 0.64f, th * 1.1f), CornerRadius(10f, 10f))
            drawCircle(accent, tw * 0.18f, Offset(base.x, base.y - th * 0.8f))
        }
    }
}
