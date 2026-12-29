package com.lilithivey.cozyvalley.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Phishing
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lilithivey.cozyvalley.R
import com.lilithivey.cozyvalley.data.AccessoryStyle
import com.lilithivey.cozyvalley.data.CropType
import com.lilithivey.cozyvalley.data.DayPhase
import com.lilithivey.cozyvalley.data.FishCatalog
import com.lilithivey.cozyvalley.data.FishRecord
import com.lilithivey.cozyvalley.data.FurnitureCatalog
import com.lilithivey.cozyvalley.data.HairColor
import com.lilithivey.cozyvalley.data.HairStyle
import com.lilithivey.cozyvalley.data.HatStyle
import com.lilithivey.cozyvalley.data.OutfitColor
import com.lilithivey.cozyvalley.data.OutfitStyle
import com.lilithivey.cozyvalley.data.SkinTone
import com.lilithivey.cozyvalley.data.VillageProfile
import com.lilithivey.cozyvalley.engine.LightingFrame
import kotlin.math.roundToInt

@Composable
fun CozyPanelContainer(
    title: String,
    subtitle: String? = null,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 22.dp, bottomEnd = 22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .padding(horizontal = 10.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("panel_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
fun SkyTimePanel(
    lighting: LightingFrame,
    isPaused: Boolean,
    speedMultiplier: Int,
    onScrubHour: (Float) -> Unit,
    onCommitHour: (Float) -> Unit,
    onJumpPhase: (DayPhase) -> Unit,
    onTogglePause: () -> Unit,
    onSetSpeed: (Int) -> Unit,
    onClose: () -> Unit
) {
    CozyPanelContainer(
        title = stringResource(R.string.sky_sheet_title),
        subtitle = stringResource(R.string.sky_sheet_subtitle),
        onClose = onClose
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        imageVector = when (lighting.phase) {
                            DayPhase.NIGHT -> Icons.Rounded.NightsStay
                            DayPhase.DUSK, DayPhase.GOLDEN_HOUR, DayPhase.DAWN -> Icons.Rounded.WbTwilight
                            DayPhase.DAY -> Icons.Rounded.LightMode
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "${lighting.formattedClock} · ${lighting.phase.label}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Window Glow ${(lighting.windowGlow * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Slider(
                value = lighting.hour,
                onValueChange = onScrubHour,
                onValueChangeFinished = { onCommitHour(lighting.hour) },
                valueRange = 0f..23.95f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.secondary,
                    activeTrackColor = MaterialTheme.colorScheme.secondary
                ),
                modifier = Modifier.testTag("time_of_day_slider")
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(DayPhase.entries) { phase ->
                    FilterChip(
                        selected = lighting.phase == phase,
                        onClick = { onJumpPhase(phase) },
                        label = { Text(phase.label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("phase_chip_${phase.name.lowercase()}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onTogglePause,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("time_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isPaused) "Resume" else "Pause")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 3, 10).forEach { speed ->
                        FilterChip(
                            selected = speedMultiplier == speed,
                            onClick = { onSetSpeed(speed) },
                            label = { Text("${speed}x") },
                            modifier = Modifier.testTag("speed_chip_${speed}x")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AudioSettingsPanel(
    profile: VillageProfile,
    phase: DayPhase,
    onMusicToggle: (Boolean) -> Unit,
    onSfxToggle: (Boolean) -> Unit,
    onMusicVolume: (Float) -> Unit,
    onMusicVolumeDone: (Float) -> Unit,
    onSfxVolume: (Float) -> Unit,
    onSfxVolumeDone: (Float) -> Unit,
    onClose: () -> Unit
) {
    val moodLabel = when (phase) {
        DayPhase.NIGHT -> "Moonlit Lullaby & Crickets"
        DayPhase.DUSK, DayPhase.GOLDEN_HOUR -> "Warm Sunset Chords"
        else -> "Sunlit Meadow Harp"
    }
    CozyPanelContainer(
        title = stringResource(R.string.audio_sheet_title),
        subtitle = "Now playing: $moodLabel",
        onClose = onClose
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.audio_music_label), style = MaterialTheme.typography.titleSmall)
                }
                Switch(
                    checked = profile.musicEnabled,
                    onCheckedChange = onMusicToggle,
                    modifier = Modifier.testTag("music_toggle")
                )
            }
            Slider(
                value = profile.musicVolume.toFloat(),
                onValueChange = onMusicVolume,
                onValueChangeFinished = { onMusicVolumeDone(profile.musicVolume.toFloat()) },
                enabled = profile.musicEnabled,
                modifier = Modifier.testTag("music_volume_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.audio_sfx_label), style = MaterialTheme.typography.titleSmall)
                }
                Switch(
                    checked = profile.sfxEnabled,
                    onCheckedChange = onSfxToggle,
                    modifier = Modifier.testTag("sfx_toggle")
                )
            }
            Slider(
                value = profile.sfxVolume.toFloat(),
                onValueChange = onSfxVolume,
                onValueChangeFinished = { onSfxVolumeDone(profile.sfxVolume.toFloat()) },
                enabled = profile.sfxEnabled,
                modifier = Modifier.testTag("sfx_volume_slider")
            )
        }
    }
}

@Composable
fun FarmSeedsPanel(
    profile: VillageProfile,
    selectedSeed: CropType,
    onSelectSeed: (CropType) -> Unit,
    onBuySeed: (CropType) -> Unit,
    onClose: () -> Unit
) {
    CozyPanelContainer(
        title = stringResource(R.string.farm_sheet_title),
        subtitle = "Tap empty soil to plant, dry sprouts to water, and glowing blooms to harvest.",
        onClose = onClose
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(CropType.plantable) { crop ->
                val isSelected = selectedSeed == crop
                val stock = profile.seedCount(crop)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .width(128.dp)
                        .clickable { onSelectSeed(crop) }
                        .testTag("seed_card_${crop.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(crop.bloomColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF222A22), modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(crop.displayName, style = MaterialTheme.typography.titleSmall)
                        Text("Owned: $stock · +${crop.sellValue}c", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(
                            onClick = { onBuySeed(crop) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${crop.seedCost}c", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FishJournalPanel(
    phase: DayPhase,
    records: List<FishRecord>,
    onCastClick: () -> Unit,
    onClose: () -> Unit
) {
    CozyPanelContainer(
        title = stringResource(R.string.fish_sheet_title),
        subtitle = "Active right now during ${phase.label}. Different species surface after dusk!",
        onClose = onClose
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onCastClick,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("cast_line_button")
            ) {
                Icon(Icons.Rounded.Phishing, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Walk to Dock & Cast Line", style = MaterialTheme.typography.labelLarge)
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(FishCatalog.all) { species ->
                    val rec = records.firstOrNull { it.speciesId == species.id }
                    val activeNow = phase in species.activePhases
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (activeNow) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, if (activeNow) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(species.primaryColor)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(species.name, style = MaterialTheme.typography.titleSmall)
                                    if (activeNow) {
                                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(999.dp)) {
                                            Text(
                                                "Active",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (rec != null) "Caught ${rec.caughtCount} · Best ${rec.bestLengthCm} cm" else species.note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "+${species.value}c",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DecorCatalogPanel(
    profile: VillageProfile,
    selectedCatalogId: String?,
    hasSelectedPlaced: Boolean,
    onSelectCatalog: (String) -> Unit,
    onRotate: () -> Unit,
    onRemove: () -> Unit,
    onClose: () -> Unit
) {
    CozyPanelContainer(
        title = stringResource(R.string.decor_sheet_title),
        subtitle = if (selectedCatalogId != null) "Tap any cottage floor tile to place it." else "Tap an item to place or select placed furniture to move/rotate.",
        onClose = onClose
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (hasSelectedPlaced) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRotate,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("decor_rotate_button")
                    ) {
                        Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Rotate")
                    }
                    OutlinedButton(
                        onClick = onRemove,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("decor_remove_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Store Away")
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(FurnitureCatalog.all) { item ->
                    val owned = item.id in profile.ownedFurniture
                    val selected = selectedCatalogId == item.id
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .width(126.dp)
                            .clickable { onSelectCatalog(item.id) }
                            .testTag("decor_card_${item.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(item.primaryColor),
                                contentAlignment = Alignment.Center
                            ) {
                                if (item.emitsWarmLight) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFE590))
                                    )
                                }
                            }
                            Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            Text(
                                text = when {
                                    owned && item.emitsWarmLight -> "Warm Light"
                                    owned -> "Owned"
                                    else -> "Buy · ${item.cost}c"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (owned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AvatarCustomizerPanel(
    profile: VillageProfile,
    onSkin: (SkinTone) -> Unit,
    onHairStyle: (HairStyle) -> Unit,
    onHairColor: (HairColor) -> Unit,
    onOutfit: (OutfitStyle) -> Unit,
    onOutfitColor: (OutfitColor) -> Unit,
    onHat: (HatStyle) -> Unit,
    onAccessory: (AccessoryStyle) -> Unit,
    onClose: () -> Unit
) {
    CozyPanelContainer(
        title = stringResource(R.string.avatar_sheet_title),
        subtitle = "Style your villager—changes appear live in the village.",
        onClose = onClose
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(84.dp)
                    ) {
                        MiniAvatarPreview(profile)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Skin Tone", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SkinTone.entries.forEach { tone ->
                                ColorSwatch(
                                    color = tone.color,
                                    selected = profile.avatarSkin == tone.name,
                                    onClick = { onSkin(tone) },
                                    tag = "skin_${tone.name.lowercase()}"
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("Hairstyle", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(HairStyle.entries) { style ->
                        FilterChip(
                            selected = profile.avatarHairStyle == style.name,
                            onClick = { onHairStyle(style) },
                            label = { Text(style.label) }
                        )
                    }
                }
            }

            item {
                Text("Hair Color", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HairColor.entries.forEach { hc ->
                        ColorSwatch(hc.color, profile.avatarHairColor == hc.name, { onHairColor(hc) }, "hair_${hc.name.lowercase()}")
                    }
                }
            }

            item {
                Text("Outfit", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(OutfitStyle.entries) { outfit ->
                        FilterChip(
                            selected = profile.avatarOutfit == outfit.name,
                            onClick = { onOutfit(outfit) },
                            label = { Text(outfit.label) }
                        )
                    }
                }
            }

            item {
                Text("Outfit Color", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutfitColor.entries.forEach { oc ->
                        ColorSwatch(oc.color, profile.avatarOutfitColor == oc.name, { onOutfitColor(oc) }, "outfit_${oc.name.lowercase()}")
                    }
                }
            }

            item {
                Text("Hat", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(HatStyle.entries) { hat ->
                        FilterChip(
                            selected = profile.avatarHat == hat.name,
                            onClick = { onHat(hat) },
                            label = { Text(hat.label) }
                        )
                    }
                }
            }

            item {
                Text("Accessory", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AccessoryStyle.entries) { acc ->
                        FilterChip(
                            selected = profile.avatarAccessory == acc.name,
                            onClick = { onAccessory(acc) },
                            label = { Text(acc.label) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun MiniAvatarPreview(profile: VillageProfile) {
    Canvas(modifier = Modifier.padding(8.dp)) {
        val cx = size.width / 2f
        val skin = SkinTone.fromName(profile.avatarSkin).color
        val hair = HairColor.fromName(profile.avatarHairColor).color
        val outfit = OutfitColor.fromName(profile.avatarOutfitColor).color
        val hat = HatStyle.fromName(profile.avatarHat)

        drawRoundRect(
            color = outfit,
            topLeft = Offset(cx - 22f, size.height * 0.56f),
            size = Size(44f, 40f),
            cornerRadius = CornerRadius(14f, 14f)
        )
        drawCircle(hair, radius = 26f, center = Offset(cx, size.height * 0.34f))
        drawCircle(skin, radius = 21f, center = Offset(cx, size.height * 0.38f))
        drawCircle(Color(0xFF282220), radius = 2.6f, center = Offset(cx - 7f, size.height * 0.39f))
        drawCircle(Color(0xFF282220), radius = 2.6f, center = Offset(cx + 7f, size.height * 0.39f))
        if (hat == HatStyle.SUNHAT) {
            drawOval(Color(0xFFEBD08A), Offset(cx - 32f, size.height * 0.14f), Size(64f, 16f))
            drawRoundRect(Color(0xFFDAB666), Offset(cx - 18f, size.height * 0.04f), Size(36f, 14f), CornerRadius(6f, 6f))
        } else if (hat == HatStyle.BEANIE) {
            drawRoundRect(Color(0xFFC96F4B), Offset(cx - 22f, size.height * 0.06f), Size(44f, 18f), CornerRadius(12f, 12f))
        } else if (hat == HatStyle.FLOWER_CROWN) {
            drawCircle(Color(0xFFF4B6C2), 6f, Offset(cx - 14f, size.height * 0.18f))
            drawCircle(Color(0xFFFFE58A), 6f, Offset(cx, size.height * 0.16f))
            drawCircle(Color(0xFF9ED2A6), 6f, Offset(cx + 14f, size.height * 0.18f))
        }
        if (AccessoryStyle.fromName(profile.avatarAccessory) == AccessoryStyle.GLASSES) {
            drawCircle(Color(0xFF2B2420), 6f, Offset(cx - 7f, size.height * 0.39f), style = Stroke(2f))
            drawCircle(Color(0xFF2B2420), 6f, Offset(cx + 7f, size.height * 0.39f), style = Stroke(2f))
        }
    }
}
