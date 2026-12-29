package com.lilithivey.cozyvalley.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Phishing
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lilithivey.cozyvalley.R
import com.lilithivey.cozyvalley.data.DayPhase
import com.lilithivey.cozyvalley.engine.DayNightLighting
import com.lilithivey.cozyvalley.ui.components.AudioSettingsPanel
import com.lilithivey.cozyvalley.ui.components.AvatarCustomizerPanel
import com.lilithivey.cozyvalley.ui.components.CottageInteriorCanvas
import com.lilithivey.cozyvalley.ui.components.DecorCatalogPanel
import com.lilithivey.cozyvalley.ui.components.FarmSeedsPanel
import com.lilithivey.cozyvalley.ui.components.FishJournalPanel
import com.lilithivey.cozyvalley.ui.components.FishingOverlayCard
import com.lilithivey.cozyvalley.ui.components.IsometricVillageCanvas
import com.lilithivey.cozyvalley.ui.components.SkyTimePanel
import com.lilithivey.cozyvalley.ui.theme.CozyValleyTheme
import com.lilithivey.cozyvalley.viewmodel.ActivePanel
import com.lilithivey.cozyvalley.viewmodel.FishingStage
import com.lilithivey.cozyvalley.viewmodel.VillageScene
import com.lilithivey.cozyvalley.viewmodel.VillageViewModel
import kotlinx.coroutines.delay

@Composable
fun CozyVillageScreen(
    viewModel: VillageViewModel,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lighting = remember(state.liveHour) { DayNightLighting.evaluate(state.liveHour) }

    // Dismiss toast gently after 2.6 seconds
    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2600L)
            viewModel.clearToast()
        }
    }

    // Handle Back button gracefully inside overlays / cottage interior
    BackHandler(
        enabled = state.activePanel != ActivePanel.NONE ||
            state.fishingState.stage != FishingStage.IDLE ||
            state.scene == VillageScene.HOUSE_INTERIOR
    ) {
        when {
            state.activePanel != ActivePanel.NONE -> viewModel.closePanel()
            state.fishingState.stage != FishingStage.IDLE -> viewModel.cancelFishing()
            state.scene == VillageScene.HOUSE_INTERIOR -> viewModel.exitCottage()
        }
    }

    CozyValleyTheme(darkTheme = lighting.isNightUi) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 700.dp

            // 1. Live full-bleed isometric village OR cutaway cottage interior
            AnimatedContent(
                targetState = state.scene,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "scene_switch",
                modifier = Modifier.fillMaxSize()
            ) { scene ->
                if (scene == VillageScene.OUTDOOR) {
                    IsometricVillageCanvas(
                        lighting = lighting,
                        profile = state.profile,
                        plots = state.plots,
                        playerX = state.playerX,
                        playerY = state.playerY,
                        isWalking = state.isWalking,
                        fishingState = state.fishingState,
                        particles = state.particles,
                        onTileTapped = viewModel::onOutdoorTileTapped,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    CottageInteriorCanvas(
                        lighting = lighting,
                        furniture = state.furniture,
                        placingCatalogId = state.selectedFurnitureCatalogId,
                        selectedPlacedId = state.selectedPlacedFurnitureId,
                        onTileTapped = viewModel::onInteriorTileTapped,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // 2. Loading or error overlay before initial Firestore village loads
            if (state.isLoading) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Opening Cozy Valley...", style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else if (state.errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                        .widthIn(max = 360.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Could not load your village", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            state.errorMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = viewModel::retryLoad, modifier = Modifier.testTag("retry_load_button")) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                }
            }

            // 3. Adaptive Side Rail for tablets/foldables
            if (isWideScreen) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    NavigationRail(containerColor = Color.Transparent) {
                        NavItems.forEach { item ->
                            NavigationRailItem(
                                selected = state.activePanel == item.panel ||
                                    (item.panel == ActivePanel.NONE && state.activePanel == ActivePanel.NONE && state.scene == VillageScene.OUTDOOR),
                                onClick = {
                                    if (item.panel == ActivePanel.NONE) {
                                        viewModel.closePanel()
                                        if (state.scene == VillageScene.HOUSE_INTERIOR) viewModel.exitCottage()
                                    } else {
                                        viewModel.setActivePanel(item.panel)
                                    }
                                },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }
            }

            // 4. Translucent Floating Top HUD Strip
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Coins pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    tonalElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Paid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${state.profile.coins}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Dynamic Clock & Sky Phase Pill (taps open Sky & Daylight Controls)
                Surface(
                    onClick = { viewModel.setActivePanel(ActivePanel.SKY_TIME) },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    border = BorderStroke(
                        width = if (state.activePanel == ActivePanel.SKY_TIME) 1.8.dp else 1.dp,
                        color = if (state.activePanel == ActivePanel.SKY_TIME) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                    ),
                    tonalElevation = 6.dp,
                    modifier = Modifier.testTag("sky_time_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = when (lighting.phase) {
                                DayPhase.NIGHT -> Icons.Rounded.NightsStay
                                DayPhase.DAWN, DayPhase.GOLDEN_HOUR, DayPhase.DUSK -> Icons.Rounded.WbTwilight
                                DayPhase.DAY -> Icons.Rounded.LightMode
                            },
                            contentDescription = stringResource(R.string.cd_time_controls),
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${lighting.formattedClock} · ${lighting.phase.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Quick Audio + Account icons
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Row {
                            IconButton(
                                onClick = { viewModel.setActivePanel(ActivePanel.AUDIO) },
                                modifier = Modifier.testTag("audio_settings_button")
                            ) {
                                Icon(
                                    imageVector = if (state.profile.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                                    contentDescription = stringResource(R.string.cd_audio_settings),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = onSignOutClick,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = stringResource(R.string.cd_sign_out),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 5. Scene Context Chip (Enter / Step Outside Cottage) & Floating Toast
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 68.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        if (state.scene == VillageScene.OUTDOOR) viewModel.enterCottage()
                        else viewModel.exitCottage()
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("cottage_toggle_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DoorFront,
                            contentDescription = if (state.scene == VillageScene.OUTDOOR) stringResource(R.string.cd_enter_cottage) else stringResource(R.string.cd_exit_cottage),
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (state.scene == VillageScene.OUTDOOR) "Enter Cottage" else "Step Outside",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                AnimatedVisibility(
                    visible = state.toastMessage != null,
                    enter = fadeIn() + slideInVertically { -it / 2 },
                    exit = fadeOut() + slideOutVertically { -it / 2 }
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        tonalElevation = 6.dp
                    ) {
                        Text(
                            text = state.toastMessage ?: "",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // 6. Bottom Interactive Panels, Fishing Overlay & Bottom Navigation Bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FishingOverlayCard(
                    fishingState = state.fishingState,
                    onActionTap = viewModel::onFishingActionTap,
                    onCancel = viewModel::cancelFishing
                )

                AnimatedVisibility(
                    visible = state.activePanel != ActivePanel.NONE,
                    enter = slideInVertically { it / 2 } + fadeIn(),
                    exit = slideOutVertically { it / 2 } + fadeOut()
                ) {
                    when (state.activePanel) {
                        ActivePanel.SKY_TIME -> SkyTimePanel(
                            lighting = lighting,
                            isPaused = state.profile.timePaused,
                            speedMultiplier = state.profile.timeSpeedMultiplier.toInt(),
                            onScrubHour = viewModel::scrubTimeOfDay,
                            onCommitHour = viewModel::commitTimeOfDay,
                            onJumpPhase = viewModel::jumpToPhase,
                            onTogglePause = viewModel::toggleTimePaused,
                            onSetSpeed = viewModel::setTimeSpeed,
                            onClose = viewModel::closePanel
                        )
                        ActivePanel.AUDIO -> AudioSettingsPanel(
                            profile = state.profile,
                            phase = lighting.phase,
                            onMusicToggle = viewModel::setMusicEnabled,
                            onSfxToggle = viewModel::setSfxEnabled,
                            onMusicVolume = viewModel::setMusicVolume,
                            onMusicVolumeDone = viewModel::commitMusicVolume,
                            onSfxVolume = viewModel::setSfxVolume,
                            onSfxVolumeDone = viewModel::commitSfxVolume,
                            onClose = viewModel::closePanel
                        )
                        ActivePanel.FARM -> FarmSeedsPanel(
                            profile = state.profile,
                            selectedSeed = state.selectedSeed,
                            onSelectSeed = viewModel::selectSeed,
                            onBuySeed = viewModel::buySeed,
                            onClose = viewModel::closePanel
                        )
                        ActivePanel.FISH -> FishJournalPanel(
                            phase = lighting.phase,
                            records = state.fishJournal,
                            onCastClick = viewModel::startFishingAtDock,
                            onClose = viewModel::closePanel
                        )
                        ActivePanel.DECOR -> DecorCatalogPanel(
                            profile = state.profile,
                            selectedCatalogId = state.selectedFurnitureCatalogId,
                            hasSelectedPlaced = state.selectedPlacedFurnitureId != null,
                            onSelectCatalog = viewModel::selectFurnitureToPlace,
                            onRotate = viewModel::rotateSelectedDecor,
                            onRemove = viewModel::removeSelectedFurniture,
                            onClose = viewModel::closePanel
                        )
                        ActivePanel.AVATAR -> AvatarCustomizerPanel(
                            profile = state.profile,
                            onSkin = viewModel::updateSkin,
                            onHairStyle = viewModel::updateHairStyle,
                            onHairColor = viewModel::updateHairColor,
                            onOutfit = viewModel::updateOutfit,
                            onOutfitColor = viewModel::updateOutfitColor,
                            onHat = viewModel::updateHat,
                            onAccessory = viewModel::updateAccessory,
                            onClose = viewModel::closePanel
                        )
                        ActivePanel.NONE -> Unit
                    }
                }

                if (!isWideScreen) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        tonalElevation = 8.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        NavigationBar(
                            containerColor = Color.Transparent,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NavItems.forEach { item ->
                                val selected = state.activePanel == item.panel ||
                                    (item.panel == ActivePanel.NONE && state.activePanel == ActivePanel.NONE && state.scene == VillageScene.OUTDOOR)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (item.panel == ActivePanel.NONE) {
                                            viewModel.closePanel()
                                            if (state.scene == VillageScene.HOUSE_INTERIOR) viewModel.exitCottage()
                                        } else {
                                            viewModel.setActivePanel(item.panel)
                                        }
                                    },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("nav_${item.tag}")
                                )
                            }
                        }
                    }
                } else {
                    Spacer(
                        modifier = Modifier
                            .height(10.dp)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    )
                }
            }
        }
    }
}

private data class VillageNavItem(
    val panel: ActivePanel,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

private val NavItems = listOf(
    VillageNavItem(ActivePanel.NONE, "Village", Icons.Rounded.Home, "village"),
    VillageNavItem(ActivePanel.FARM, "Farm", Icons.Rounded.Agriculture, "farm"),
    VillageNavItem(ActivePanel.FISH, "Fish", Icons.Rounded.Phishing, "fish"),
    VillageNavItem(ActivePanel.DECOR, "Decor", Icons.Rounded.Chair, "decor"),
    VillageNavItem(ActivePanel.AVATAR, "Avatar", Icons.Rounded.FaceRetouchingNatural, "avatar")
)
