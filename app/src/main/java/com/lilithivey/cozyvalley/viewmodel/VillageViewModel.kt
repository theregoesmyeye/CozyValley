package com.lilithivey.cozyvalley.viewmodel

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lilithivey.cozyvalley.data.AccessoryStyle
import com.lilithivey.cozyvalley.data.CropType
import com.lilithivey.cozyvalley.data.DayPhase
import com.lilithivey.cozyvalley.data.Facing
import com.lilithivey.cozyvalley.data.FarmPlot
import com.lilithivey.cozyvalley.data.FishCatalog
import com.lilithivey.cozyvalley.data.FishRecord
import com.lilithivey.cozyvalley.data.FishSpecies
import com.lilithivey.cozyvalley.data.FurnitureCatalog
import com.lilithivey.cozyvalley.data.HairColor
import com.lilithivey.cozyvalley.data.HairStyle
import com.lilithivey.cozyvalley.data.HatStyle
import com.lilithivey.cozyvalley.data.OutfitColor
import com.lilithivey.cozyvalley.data.OutfitStyle
import com.lilithivey.cozyvalley.data.PlacedFurniture
import com.lilithivey.cozyvalley.data.PlotStage
import com.lilithivey.cozyvalley.data.SkinTone
import com.lilithivey.cozyvalley.data.VillageProfile
import com.lilithivey.cozyvalley.data.VillageRepository
import com.lilithivey.cozyvalley.engine.CozyAudioEngine
import com.lilithivey.cozyvalley.engine.CozySfx
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

enum class VillageScene {
    OUTDOOR,
    HOUSE_INTERIOR
}

enum class ActivePanel {
    NONE,
    SKY_TIME,
    AUDIO,
    FARM,
    FISH,
    DECOR,
    AVATAR
}

enum class FishingStage {
    IDLE,
    WAITING,
    BITE,
    REELING,
    CAUGHT
}

data class FishingState(
    val stage: FishingStage = FishingStage.IDLE,
    val tensionPos: Float = 0.25f,
    val tensionDir: Float = 1f,
    val sweetSpotCenter: Float = 0.55f,
    val sweetSpotWidth: Float = 0.24f,
    val hookedSpecies: FishSpecies? = null,
    val caughtLengthCm: Float = 0f,
    val isNewRecord: Boolean = false
)

data class WorldParticle(
    val id: Long,
    val gridX: Float,
    val gridY: Float,
    val heightOffset: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val label: String? = null,
    val life: Float = 1f
)

data class VillageUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val profile: VillageProfile = VillageProfile(),
    val plots: List<FarmPlot> = emptyList(),
    val furniture: List<PlacedFurniture> = emptyList(),
    val fishJournal: List<FishRecord> = emptyList(),
    val scene: VillageScene = VillageScene.OUTDOOR,
    val activePanel: ActivePanel = ActivePanel.NONE,
    val liveHour: Float = 17.1f,
    val dayCount: Int = 1,
    val playerX: Float = 5.4f,
    val playerY: Float = 5.8f,
    val playerFacing: Facing = Facing.SOUTH,
    val isWalking: Boolean = false,
    val selectedSeed: CropType = CropType.STRAWBERRY,
    val selectedFurnitureCatalogId: String? = null,
    val selectedPlacedFurnitureId: String? = null,
    val decorRotatePreview: Int = 0,
    val fishingState: FishingState = FishingState(),
    val particles: List<WorldParticle> = emptyList(),
    val toastMessage: String? = null,
    val isSyncing: Boolean = false
)

class VillageViewModel(
    private val repository: VillageRepository,
    val audioEngine: CozyAudioEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(VillageUiState())
    val uiState: StateFlow<VillageUiState> = _uiState.asStateFlow()

    private var targetX: Float? = null
    private var targetY: Float? = null
    private var pendingDoorEnter = false
    private var pendingFishCast = false
    private var nextParticleId = 1L
    private var simJob: Job? = null
    private var biteJob: Job? = null
    private var lastCloudSaveMs = 0L
    private var lastFootstepMs = 0L
    private var profileLoaded = false

    // Local plot progress cache for smooth visual crop growth between cloud checkpoints
    private val localPlotProgress = mutableMapOf<String, Double>()

    init {
        audioEngine.start()
        initializeVillage()
        startSimulationLoop()
    }

    private fun initializeVillage() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val seedRes = repository.ensureStarterVillageSeeded()
            if (seedRes.isFailure) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = seedRes.exceptionOrNull()?.message
                            ?: "Could not reach your cloud village. Please retry."
                    )
                }
                return@launch
            }
            observeStreams()
        }
    }

    fun retryLoad() {
        initializeVillage()
    }

    private fun observeStreams() {
        viewModelScope.launch {
            repository.observeProfile()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = firestoreError?.message ?: error.message ?: "Failed to load village."
                        )
                    }
                }
                .collect { profile ->
                    if (profile != null) {
                        val firstLoad = !profileLoaded
                        profileLoaded = true
                        _uiState.update { state ->
                            state.copy(
                                isLoading = false,
                                errorMessage = null,
                                profile = profile,
                                liveHour = if (firstLoad) profile.timeOfDayHours.toFloat() else state.liveHour,
                                dayCount = if (firstLoad) profile.dayCount.toInt() else state.dayCount,
                                playerX = if (firstLoad) profile.playerX.toFloat() else state.playerX,
                                playerY = if (firstLoad) profile.playerY.toFloat() else state.playerY,
                                playerFacing = if (firstLoad) Facing.fromName(profile.playerFacing) else state.playerFacing
                            )
                        }
                        syncAudio()
                    }
                }
        }

        viewModelScope.launch {
            repository.observePlots()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    showToast("Plot sync paused: ${firestoreError?.message ?: "offline"}")
                }
                .collect { plots ->
                    plots.forEach { p ->
                        val local = localPlotProgress[p.id]
                        if (local == null || p.stage == PlotStage.EMPTY.name || p.stage == PlotStage.READY.name) {
                            localPlotProgress[p.id] = p.growthProgress
                        }
                    }
                    _uiState.update { it.copy(plots = plots) }
                }
        }

        viewModelScope.launch {
            repository.observeFurniture()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    showToast("Decor sync paused.")
                }
                .collect { items ->
                    _uiState.update { it.copy(furniture = items) }
                }
        }

        viewModelScope.launch {
            repository.observeFishJournal()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                }
                .collect { records ->
                    _uiState.update { it.copy(fishJournal = records) }
                }
        }
    }

    private fun startSimulationLoop() {
        simJob?.cancel()
        simJob = viewModelScope.launch {
            var lastTick = System.currentTimeMillis()
            while (true) {
                delay(33L)
                val now = System.currentTimeMillis()
                val dt = ((now - lastTick) / 1000f).coerceIn(0.001f, 0.1f)
                lastTick = now

                val state = _uiState.value
                if (state.isLoading) continue

                // 1. Advance dynamic day/night clock (~4 minutes per full day at 1x)
                val speed = state.profile.timeSpeedMultiplier.toFloat().coerceIn(1f, 20f)
                var newHour = state.liveHour
                var newDay = state.dayCount
                if (!state.profile.timePaused) {
                    newHour += dt * (24f / 180f) * speed
                    if (newHour >= 24f) {
                        newHour -= 24f
                        newDay += 1
                    }
                }

                // 2. Smooth player walk movement
                var px = state.playerX
                var py = state.playerY
                var facing = state.playerFacing
                var walking = false
                val tx = targetX
                val ty = targetY
                if (tx != null && ty != null && state.scene == VillageScene.OUTDOOR && state.fishingState.stage == FishingStage.IDLE) {
                    val dx = tx - px
                    val dy = ty - py
                    val dist = hypot(dx, dy)
                    val moveSpeed = 3.1f * dt
                    if (dist <= moveSpeed) {
                        px = tx
                        py = ty
                        targetX = null
                        targetY = null
                        if (pendingDoorEnter) {
                            pendingDoorEnter = false
                            enterCottage()
                        }
                        if (pendingFishCast) {
                            pendingFishCast = false
                            startCastingInternal()
                        }
                    } else {
                        px += (dx / dist) * moveSpeed
                        py += (dy / dist) * moveSpeed
                        facing = facingFromVector(dx, dy)
                        walking = true
                        if (now - lastFootstepMs > 360L) {
                            lastFootstepMs = now
                            audioEngine.playSfx(CozySfx.FOOTSTEP)
                        }
                    }
                }

                // 3. Advance fishing tension bar
                var fishState = state.fishingState
                if (fishState.stage == FishingStage.REELING) {
                    var pos = fishState.tensionPos + fishState.tensionDir * dt * 1.15f
                    var dir = fishState.tensionDir
                    if (pos >= 0.96f) {
                        pos = 0.96f
                        dir = -1f
                    } else if (pos <= 0.04f) {
                        pos = 0.04f
                        dir = 1f
                    }
                    fishState = fishState.copy(tensionPos = pos, tensionDir = dir)
                }

                // 4. Advance crop growth
                val readyPromotions = mutableListOf<FarmPlot>()
                val updatedPlots = state.plots.map { plot ->
                    val stage = PlotStage.fromName(plot.stage)
                    val crop = CropType.fromName(plot.cropType)
                    if ((stage == PlotStage.PLANTED || stage == PlotStage.WATERED) && crop != CropType.NONE) {
                        val mult = if (plot.watered) 2.2f else 0.7f
                        val inc = (dt * mult) / crop.growthSeconds
                        val cur = (localPlotProgress[plot.id] ?: plot.growthProgress) + inc
                        if (cur >= 1.0) {
                            localPlotProgress[plot.id] = 1.0
                            val promoted = plot.copy(stage = PlotStage.READY.name, growthProgress = 1.0)
                            readyPromotions.add(promoted)
                            promoted
                        } else {
                            localPlotProgress[plot.id] = cur
                            plot.copy(growthProgress = cur)
                        }
                    } else {
                        plot
                    }
                }

                // 5. Update particles
                val updatedParticles = state.particles.mapNotNull { p ->
                    val newLife = p.life - dt * 1.15f
                    if (newLife <= 0f) null
                    else p.copy(
                        gridX = p.gridX + p.vx * dt,
                        gridY = p.gridY + p.vy * dt,
                        heightOffset = p.heightOffset + dt * 36f,
                        life = newLife
                    )
                }

                _uiState.update {
                    it.copy(
                        liveHour = newHour,
                        dayCount = newDay,
                        playerX = px,
                        playerY = py,
                        playerFacing = facing,
                        isWalking = walking,
                        plots = updatedPlots,
                        fishingState = fishState,
                        particles = updatedParticles
                    )
                }

                if (readyPromotions.isNotEmpty()) {
                    readyPromotions.forEach { plot ->
                        viewModelScope.launch {
                            repository.updatePlot(
                                plotId = plot.id,
                                stage = PlotStage.READY,
                                cropType = CropType.fromName(plot.cropType),
                                growthProgress = 1.0,
                                watered = true
                            )
                        }
                    }
                }

                // Periodically update audio phase & save clock checkpoint
                syncAudio()
                if (now - lastCloudSaveMs > 16000L && profileLoaded) {
                    lastCloudSaveMs = now
                    viewModelScope.launch {
                        repository.updateProfileFields(
                            mapOf(
                                "timeOfDayHours" to newHour.toDouble(),
                                "dayCount" to newDay.toLong(),
                                "playerX" to px.toDouble(),
                                "playerY" to py.toDouble(),
                                "playerFacing" to facing.name
                            )
                        )
                    }
                }
            }
        }
    }

    private fun syncAudio() {
        val state = _uiState.value
        val phase = DayPhase.fromHour(state.liveHour)
        audioEngine.updateSettings(
            musicEnabled = state.profile.musicEnabled,
            sfxEnabled = state.profile.sfxEnabled,
            musicVolume = state.profile.musicVolume.toFloat(),
            sfxVolume = state.profile.sfxVolume.toFloat(),
            phase = phase
        )
    }

    // ---- Navigation & Panels ----

    fun setActivePanel(panel: ActivePanel) {
        _uiState.update {
            val next = if (it.activePanel == panel && panel != ActivePanel.NONE) ActivePanel.NONE else panel
            it.copy(activePanel = next)
        }
        if (panel == ActivePanel.DECOR && _uiState.value.scene == VillageScene.OUTDOOR) {
            enterCottage()
        }
        if (panel == ActivePanel.FISH && _uiState.value.scene == VillageScene.HOUSE_INTERIOR) {
            exitCottage()
        }
    }

    fun closePanel() {
        _uiState.update { it.copy(activePanel = ActivePanel.NONE) }
    }

    fun enterCottage() {
        audioEngine.playSfx(CozySfx.DOOR)
        pendingDoorEnter = false
        targetX = null
        targetY = null
        _uiState.update {
            it.copy(
                scene = VillageScene.HOUSE_INTERIOR,
                activePanel = if (it.activePanel == ActivePanel.DECOR) ActivePanel.DECOR else ActivePanel.NONE,
                fishingState = FishingState()
            )
        }
    }

    fun exitCottage() {
        audioEngine.playSfx(CozySfx.DOOR)
        _uiState.update {
            it.copy(
                scene = VillageScene.OUTDOOR,
                playerX = 4.5f,
                playerY = 4.6f,
                playerFacing = Facing.SOUTH,
                selectedFurnitureCatalogId = null,
                selectedPlacedFurnitureId = null,
                activePanel = if (it.activePanel == ActivePanel.DECOR) ActivePanel.NONE else it.activePanel
            )
        }
    }

    // ---- Dynamic Day & Night Controls ----

    fun scrubTimeOfDay(hour: Float) {
        val clamped = ((hour % 24f) + 24f) % 24f
        _uiState.update { it.copy(liveHour = clamped) }
        syncAudio()
    }

    fun commitTimeOfDay(hour: Float) {
        val clamped = ((hour % 24f) + 24f) % 24f
        _uiState.update { it.copy(liveHour = clamped) }
        lastCloudSaveMs = System.currentTimeMillis()
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("timeOfDayHours" to clamped.toDouble()))
        }
    }

    fun jumpToPhase(phase: DayPhase) {
        val target = when (phase) {
            DayPhase.DAWN -> 6.1f
            DayPhase.DAY -> 12.2f
            DayPhase.GOLDEN_HOUR -> 17.6f
            DayPhase.DUSK -> 19.3f
            DayPhase.NIGHT -> 21.8f
        }
        commitTimeOfDay(target)
        showToast("Sky set to ${phase.label}")
    }

    fun toggleTimePaused() {
        val next = !_uiState.value.profile.timePaused
        _uiState.update { it.copy(profile = it.profile.copy(timePaused = next)) }
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("timePaused" to next))
        }
    }

    fun setTimeSpeed(multiplier: Int) {
        val safe = multiplier.coerceIn(1, 10)
        _uiState.update { it.copy(profile = it.profile.copy(timeSpeedMultiplier = safe.toLong())) }
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("timeSpeedMultiplier" to safe.toLong()))
        }
    }

    // ---- Outdoor World Interactions ----

    fun onOutdoorTileTapped(gridX: Float, gridY: Float) {
        val state = _uiState.value
        if (state.fishingState.stage != FishingStage.IDLE) {
            onFishingActionTap()
            return
        }

        // Check cottage doorway tap (player cottage around x: 3.3..4.7, y: 2.3..4.1)
        if (gridX in 2.6f..4.6f && gridY in 2.0f..4.2f) {
            targetX = 3.8f
            targetY = 4.3f
            pendingDoorEnter = true
            pendingFishCast = false
            return
        }

        // Check fishing dock / pond tap (x: 7.4..11.2, y: 6.4..10.5)
        if (gridX in 7.2f..11.5f && gridY in 6.2f..11.0f) {
            targetX = 7.8f
            targetY = 7.7f
            pendingFishCast = true
            pendingDoorEnter = false
            return
        }

        // Check farm plot tap
        val hitPlot = state.plots.firstOrNull {
            abs(gridX - (it.gridX + 0.5f)) <= 0.62f && abs(gridY - (it.gridY + 0.5f)) <= 0.62f
        }
        if (hitPlot != null) {
            interactWithPlot(hitPlot)
            return
        }

        // Otherwise smoothly walk to tapped tile (clamped away from pond water)
        val clampedX = gridX.coerceIn(0.8f, 10.6f)
        val clampedY = gridY.coerceIn(1.2f, 10.6f)
        if (clampedX > 8.1f && clampedY > 6.7f) {
            // Walk onto dock edge instead of water
            targetX = 7.9f
            targetY = 7.7f
        } else {
            targetX = clampedX
            targetY = clampedY
        }
        pendingDoorEnter = false
        pendingFishCast = false
    }

    fun applyJoystickDelta(delta: Offset) {
        if (delta == Offset.Zero || _uiState.value.scene != VillageScene.OUTDOOR) return
        if (_uiState.value.fishingState.stage != FishingStage.IDLE) return
        targetX = null
        targetY = null
        pendingDoorEnter = false
        pendingFishCast = false
        // Rotate screen joystick into isometric grid axes
        val isoDx = (delta.x + delta.y) * 0.08f
        val isoDy = (-delta.x + delta.y) * 0.08f
        _uiState.update { state ->
            var nx = (state.playerX + isoDx).coerceIn(0.8f, 10.6f)
            var ny = (state.playerY + isoDy).coerceIn(1.2f, 10.6f)
            if (nx > 8.2f && ny > 6.8f) {
                nx = state.playerX
                ny = state.playerY
            }
            state.copy(
                playerX = nx,
                playerY = ny,
                playerFacing = facingFromVector(isoDx, isoDy),
                isWalking = true
            )
        }
    }

    fun stopJoystick() {
        _uiState.update { it.copy(isWalking = false) }
    }

    // ---- Farming System ----

    fun selectSeed(crop: CropType) {
        if (crop == CropType.NONE) return
        _uiState.update { it.copy(selectedSeed = crop) }
    }

    fun buySeed(crop: CropType) {
        val profile = _uiState.value.profile
        if (profile.coins < crop.seedCost) {
            showToast("Need ${crop.seedCost} coins for ${crop.displayName} seeds.")
            return
        }
        val newCoins = profile.coins - crop.seedCost
        val newSeeds = profile.seedCount(crop) + 1
        audioEngine.playSfx(CozySfx.COIN)
        viewModelScope.launch {
            repository.updateProfileFields(
                mapOf(
                    "coins" to newCoins,
                    profile.seedFieldName(crop) to newSeeds.toLong()
                )
            )
        }
        showToast("Bought 1 ${crop.displayName} seed")
    }

    private fun interactWithPlot(plot: FarmPlot) {
        val state = _uiState.value
        val profile = state.profile
        val stage = PlotStage.fromName(plot.stage)
        val crop = CropType.fromName(plot.cropType)

        when (stage) {
            PlotStage.READY -> {
                val earned = crop.sellValue.toLong()
                audioEngine.playSfx(CozySfx.HARVEST)
                spawnParticles(
                    gridX = plot.gridX + 0.5f,
                    gridY = plot.gridY + 0.5f,
                    color = crop.bloomColor,
                    label = "+$earned"
                )
                localPlotProgress[plot.id] = 0.0
                viewModelScope.launch {
                    repository.updatePlot(plot.id, PlotStage.EMPTY, CropType.NONE, 0.0, false)
                    repository.updateProfileFields(
                        mapOf(
                            "coins" to (profile.coins + earned),
                            "harvestCount" to (profile.harvestCount + 1L)
                        )
                    )
                }
                showToast("Harvested ${crop.displayName} (+$earned coins)")
            }

            PlotStage.PLANTED -> {
                if (!plot.watered) {
                    audioEngine.playSfx(CozySfx.WATER)
                    spawnParticles(
                        gridX = plot.gridX + 0.5f,
                        gridY = plot.gridY + 0.5f,
                        color = Color(0xFF6BBEE6),
                        label = "Watered!"
                    )
                    viewModelScope.launch {
                        repository.updatePlot(
                            plot.id,
                            PlotStage.WATERED,
                            crop,
                            localPlotProgress[plot.id] ?: plot.growthProgress,
                            true
                        )
                    }
                }
            }

            PlotStage.WATERED -> {
                showToast("${crop.displayName} growing (${((localPlotProgress[plot.id] ?: plot.growthProgress) * 100).roundToInt()}%)")
            }

            PlotStage.EMPTY -> {
                val seed = state.selectedSeed
                val count = profile.seedCount(seed)
                if (count <= 0) {
                    if (profile.coins >= seed.seedCost) {
                        audioEngine.playSfx(CozySfx.PLANT)
                        localPlotProgress[plot.id] = 0.0
                        spawnParticles(
                            gridX = plot.gridX + 0.5f,
                            gridY = plot.gridY + 0.5f,
                            color = seed.color,
                            label = seed.displayName
                        )
                        viewModelScope.launch {
                            repository.updateProfileFields(
                                mapOf("coins" to (profile.coins - seed.seedCost))
                            )
                            repository.updatePlot(plot.id, PlotStage.PLANTED, seed, 0.0, false)
                        }
                        showToast("Planted ${seed.displayName} (-${seed.seedCost} coins)")
                    } else {
                        showToast("No ${seed.displayName} seeds! Harvest or fish for coins.")
                    }
                } else {
                    audioEngine.playSfx(CozySfx.PLANT)
                    localPlotProgress[plot.id] = 0.0
                    spawnParticles(
                        gridX = plot.gridX + 0.5f,
                        gridY = plot.gridY + 0.5f,
                        color = seed.color,
                        label = seed.displayName
                    )
                    viewModelScope.launch {
                        repository.updateProfileFields(
                            mapOf(profile.seedFieldName(seed) to (count - 1).toLong())
                        )
                        repository.updatePlot(plot.id, PlotStage.PLANTED, seed, 0.0, false)
                    }
                    showToast("Planted ${seed.displayName}!")
                }
            }
        }
    }

    // ---- Fishing Mini-Game ----

    fun startFishingAtDock() {
        if (_uiState.value.scene == VillageScene.HOUSE_INTERIOR) {
            exitCottage()
        }
        _uiState.update {
            it.copy(
                playerX = 7.8f,
                playerY = 7.7f,
                playerFacing = Facing.EAST,
                activePanel = ActivePanel.NONE
            )
        }
        startCastingInternal()
    }

    private fun startCastingInternal() {
        biteJob?.cancel()
        audioEngine.playSfx(CozySfx.CAST_BOBBER)
        val phase = DayPhase.fromHour(_uiState.value.liveHour)
        val candidates = FishCatalog.availableForPhase(phase)
        val chosen = candidates[Random.nextInt(candidates.size)]
        _uiState.update {
            it.copy(
                fishingState = FishingState(
                    stage = FishingStage.WAITING,
                    hookedSpecies = chosen,
                    sweetSpotCenter = 0.35f + Random.nextFloat() * 0.38f,
                    sweetSpotWidth = if (chosen.rarity == "Mythic") 0.18f else if (chosen.rarity == "Rare") 0.22f else 0.28f
                )
            )
        }
        biteJob = viewModelScope.launch {
            delay((1700L + Random.nextLong(1700L)))
            audioEngine.playSfx(CozySfx.FISH_BITE)
            _uiState.update {
                if (it.fishingState.stage == FishingStage.WAITING) {
                    it.copy(fishingState = it.fishingState.copy(stage = FishingStage.BITE))
                } else it
            }
        }
    }

    fun onFishingActionTap() {
        val state = _uiState.value
        when (state.fishingState.stage) {
            FishingStage.IDLE -> startFishingAtDock()
            FishingStage.WAITING -> {
                biteJob?.cancel()
                _uiState.update { it.copy(fishingState = FishingState()) }
                showToast("Reeled in early.")
            }
            FishingStage.BITE -> {
                _uiState.update {
                    it.copy(fishingState = it.fishingState.copy(stage = FishingStage.REELING))
                }
            }
            FishingStage.REELING -> {
                val f = state.fishingState
                val species = f.hookedSpecies ?: return
                val hit = abs(f.tensionPos - f.sweetSpotCenter) <= (f.sweetSpotWidth / 2f + 0.04f)
                if (hit) {
                    val length = species.minLengthCm + Random.nextFloat() * (species.maxLengthCm - species.minLengthCm)
                    val roundedLen = ((length * 10f).roundToInt() / 10f)
                    val existing = state.fishJournal.firstOrNull { it.speciesId == species.id }
                    val isNewBest = existing == null || roundedLen > existing.bestLengthCm
                    val phase = DayPhase.fromHour(state.liveHour)
                    audioEngine.playSfx(CozySfx.FISH_CATCH)
                    spawnParticles(8.8f, 8.2f, species.accentColor, "+${species.value}")
                    _uiState.update {
                        it.copy(
                            fishingState = f.copy(
                                stage = FishingStage.CAUGHT,
                                caughtLengthCm = roundedLen,
                                isNewRecord = isNewBest
                            )
                        )
                    }
                    viewModelScope.launch {
                        repository.recordFishCatch(species, roundedLen, phase, existing)
                        repository.updateProfileFields(
                            mapOf(
                                "coins" to (state.profile.coins + species.value.toLong()),
                                "totalFishCaught" to (state.profile.totalFishCaught + 1L)
                            )
                        )
                    }
                } else {
                    showToast("Ooh, it slipped away! Try casting again.")
                    _uiState.update { it.copy(fishingState = FishingState()) }
                }
            }
            FishingStage.CAUGHT -> {
                _uiState.update { it.copy(fishingState = FishingState()) }
            }
        }
    }

    fun cancelFishing() {
        biteJob?.cancel()
        _uiState.update { it.copy(fishingState = FishingState()) }
    }

    // ---- House Interior Decoration ----

    fun selectFurnitureToPlace(catalogId: String) {
        val state = _uiState.value
        val item = FurnitureCatalog.byId(catalogId) ?: return
        val owned = catalogId in state.profile.ownedFurniture
        if (!owned) {
            if (state.profile.coins < item.cost) {
                showToast("Need ${item.cost} coins to craft ${item.name}.")
                return
            }
            val updatedOwned = (state.profile.ownedFurniture + catalogId).distinct()
            audioEngine.playSfx(CozySfx.COIN)
            viewModelScope.launch {
                repository.updateProfileFields(
                    mapOf(
                        "coins" to (state.profile.coins - item.cost.toLong()),
                        "ownedFurniture" to updatedOwned
                    )
                )
            }
            showToast("Unlocked ${item.name}! Tap a floor tile to place it.")
        }
        _uiState.update {
            it.copy(
                selectedFurnitureCatalogId = catalogId,
                selectedPlacedFurnitureId = null
            )
        }
    }

    fun rotateSelectedDecor() {
        val state = _uiState.value
        val placedId = state.selectedPlacedFurnitureId
        if (placedId != null) {
            val existing = state.furniture.firstOrNull { it.id == placedId } ?: return
            val nextRot = ((existing.rotation + 1L) % 4L).toInt()
            audioEngine.playSfx(CozySfx.FURNITURE_PLACE)
            viewModelScope.launch {
                repository.updateFurniture(placedId, existing.roomX.toInt(), existing.roomY.toInt(), nextRot)
            }
        } else {
            _uiState.update { it.copy(decorRotatePreview = (it.decorRotatePreview + 1) % 4) }
        }
    }

    fun removeSelectedFurniture() {
        val placedId = _uiState.value.selectedPlacedFurnitureId ?: return
        _uiState.update { it.copy(selectedPlacedFurnitureId = null) }
        viewModelScope.launch {
            repository.removeFurniture(placedId)
        }
        showToast("Stored item away.")
    }

    fun onInteriorTileTapped(roomX: Int, roomY: Int) {
        val state = _uiState.value
        // Doorway tile to step outside (bottom center of room)
        if (roomX in 2..3 && roomY >= 5 && state.selectedFurnitureCatalogId == null) {
            exitCottage()
            return
        }
        val safeX = roomX.coerceIn(0, 5)
        val safeY = roomY.coerceIn(0, 5)

        val placingCatalog = state.selectedFurnitureCatalogId
        if (placingCatalog != null) {
            audioEngine.playSfx(CozySfx.FURNITURE_PLACE)
            viewModelScope.launch {
                repository.placeFurniture(placingCatalog, safeX, safeY, state.decorRotatePreview)
            }
            _uiState.update { it.copy(selectedFurnitureCatalogId = null) }
            showToast("Placed ${FurnitureCatalog.byId(placingCatalog)?.name ?: "decor"}!")
            return
        }

        val movingId = state.selectedPlacedFurnitureId
        val hitItem = state.furniture.firstOrNull { it.roomX.toInt() == safeX && it.roomY.toInt() == safeY }
        if (movingId != null && hitItem == null) {
            val moving = state.furniture.firstOrNull { it.id == movingId } ?: return
            audioEngine.playSfx(CozySfx.FURNITURE_PLACE)
            viewModelScope.launch {
                repository.updateFurniture(movingId, safeX, safeY, moving.rotation.toInt())
            }
            _uiState.update { it.copy(selectedPlacedFurnitureId = null) }
        } else if (hitItem != null) {
            _uiState.update {
                it.copy(
                    selectedPlacedFurnitureId = if (it.selectedPlacedFurnitureId == hitItem.id) null else hitItem.id
                )
            }
        } else {
            _uiState.update { it.copy(selectedPlacedFurnitureId = null) }
        }
    }

    // ---- Character Customization ----

    fun updateSkin(skin: SkinTone) = updateAvatarField("avatarSkin", skin.name) { it.copy(avatarSkin = skin.name) }
    fun updateHairStyle(style: HairStyle) = updateAvatarField("avatarHairStyle", style.name) { it.copy(avatarHairStyle = style.name) }
    fun updateHairColor(color: HairColor) = updateAvatarField("avatarHairColor", color.name) { it.copy(avatarHairColor = color.name) }
    fun updateOutfit(style: OutfitStyle) = updateAvatarField("avatarOutfit", style.name) { it.copy(avatarOutfit = style.name) }
    fun updateOutfitColor(color: OutfitColor) = updateAvatarField("avatarOutfitColor", color.name) { it.copy(avatarOutfitColor = color.name) }
    fun updateHat(hat: HatStyle) = updateAvatarField("avatarHat", hat.name) { it.copy(avatarHat = hat.name) }
    fun updateAccessory(acc: AccessoryStyle) = updateAvatarField("avatarAccessory", acc.name) { it.copy(avatarAccessory = acc.name) }

    private fun updateAvatarField(key: String, value: String, localUpdate: (VillageProfile) -> VillageProfile) {
        _uiState.update { it.copy(profile = localUpdate(it.profile)) }
        viewModelScope.launch {
            repository.updateProfileFields(mapOf(key to value))
        }
    }

    // ---- Audio Controls ----

    fun setMusicEnabled(enabled: Boolean) {
        _uiState.update { it.copy(profile = it.profile.copy(musicEnabled = enabled)) }
        syncAudio()
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("musicEnabled" to enabled))
        }
    }

    fun setSfxEnabled(enabled: Boolean) {
        _uiState.update { it.copy(profile = it.profile.copy(sfxEnabled = enabled)) }
        syncAudio()
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("sfxEnabled" to enabled))
        }
    }

    fun setMusicVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        _uiState.update { it.copy(profile = it.profile.copy(musicVolume = v.toDouble())) }
        syncAudio()
    }

    fun commitMusicVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("musicVolume" to v.toDouble()))
        }
    }

    fun setSfxVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        _uiState.update { it.copy(profile = it.profile.copy(sfxVolume = v.toDouble())) }
        syncAudio()
    }

    fun commitSfxVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("sfxVolume" to v.toDouble()))
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    private fun spawnParticles(gridX: Float, gridY: Float, color: Color, label: String?) {
        val burst = List(6) { idx ->
            val angle = idx * (Math.PI * 2.0 / 6.0)
            WorldParticle(
                id = nextParticleId++,
                gridX = gridX,
                gridY = gridY,
                heightOffset = 8f,
                vx = (kotlin.math.cos(angle) * 0.55).toFloat(),
                vy = (kotlin.math.sin(angle) * 0.55).toFloat(),
                color = color,
                label = if (idx == 0) label else null,
                life = 1f
            )
        }
        _uiState.update { it.copy(particles = it.particles + burst) }
    }

    private fun facingFromVector(dx: Float, dy: Float): Facing {
        val deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
        return when {
            deg in -45.0..45.0 -> Facing.EAST
            deg in 45.0..135.0 -> Facing.SOUTH
            deg in -135.0..-45.0 -> Facing.NORTH
            else -> Facing.WEST
        }
    }

    override fun onCleared() {
        super.onCleared()
        biteJob?.cancel()
        simJob?.cancel()
        audioEngine.release()
    }
}
