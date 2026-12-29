package com.lilithivey.cozyvalley.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Phishing
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lilithivey.cozyvalley.R
import com.lilithivey.cozyvalley.viewmodel.FishingStage
import com.lilithivey.cozyvalley.viewmodel.FishingState

@Composable
fun FishingOverlayCard(
    fishingState: FishingState,
    onActionTap: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = fishingState.stage != FishingStage.IDLE,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            tonalElevation = 8.dp,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Phishing,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = when (fishingState.stage) {
                                FishingStage.WAITING -> "Waiting for a nibble..."
                                FishingStage.BITE -> "A fish is biting!"
                                FishingStage.REELING -> "Tap inside the honey zone!"
                                FishingStage.CAUGHT -> "Caught ${fishingState.hookedSpecies?.name ?: "Fish"}!"
                                FishingStage.IDLE -> ""
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onCancel, modifier = Modifier.testTag("fishing_close_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_sheet)
                        )
                    }
                }

                when (fishingState.stage) {
                    FishingStage.WAITING -> {
                        Text(
                            text = "Watch the bobber ripple on the pond. Rare glowing fish appear after sunset!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FishingStage.BITE -> {
                        Button(
                            onClick = onActionTap,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("fishing_hook_button")
                        ) {
                            Text("Hook It!", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    FishingStage.REELING -> {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                        ) {
                            val trackH = size.height
                            drawRoundRect(
                                color = Color(0xFF2E3C48),
                                topLeft = Offset.Zero,
                                size = Size(size.width, trackH),
                                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                            )
                            val zoneStart = (fishingState.sweetSpotCenter - fishingState.sweetSpotWidth / 2f) * size.width
                            val zoneWidth = fishingState.sweetSpotWidth * size.width
                            drawRoundRect(
                                color = Color(0xFFE09F3E),
                                topLeft = Offset(zoneStart, 2f),
                                size = Size(zoneWidth, trackH - 4f),
                                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                            )
                            val markerX = (fishingState.tensionPos * size.width).coerceIn(8f, size.width - 8f)
                            drawRoundRect(
                                color = Color(0xFFFFF8E8),
                                topLeft = Offset(markerX - 6f, -2f),
                                size = Size(12f, trackH + 4f),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                        }
                        Button(
                            onClick = onActionTap,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("fishing_reel_button")
                        ) {
                            Text("Reel In!", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    FishingStage.CAUGHT -> {
                        val sp = fishingState.hookedSpecies
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "${sp?.rarity ?: ""} · ${fishingState.caughtLengthCm} cm · +${sp?.value ?: 0} coins",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (fishingState.isNewRecord) {
                            Text(
                                text = "New Journal Best!",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Button(
                            onClick = onActionTap,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("fishing_done_button")
                        ) {
                            Text("Nice Catch!", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    FishingStage.IDLE -> Unit
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}
