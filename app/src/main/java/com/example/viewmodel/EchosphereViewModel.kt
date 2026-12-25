package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.EchoAudioEngine
import com.example.data.PresetScenes
import com.example.data.SceneRepository
import com.example.model.EchosphereScene
import com.example.model.EchosphereUiState
import com.example.model.GravityMode
import com.example.model.GravityWell
import com.example.model.HarmonicString
import com.example.model.InitialOrbSpec
import com.example.model.MusicalScale
import com.example.model.Orb
import com.example.model.ResonatorNode
import com.example.model.RippleWave
import com.example.model.SparkParticle
import com.example.model.SymmetryMode
import com.example.model.SynthEvent
import com.example.model.ToolMode
import com.example.model.TrailPoint
import com.example.model.VoiceType
import com.example.sensor.TiltSensorController
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class WorldSnapshot(
    val orbs: List<Orb>,
    val nodes: List<ResonatorNode>,
    val strings: List<HarmonicString>,
    val wells: List<GravityWell>,
    val ripples: List<RippleWave>,
    val sparks: List<SparkParticle>,
    val tick: Long
)

class EchosphereViewModel(application: Application) : AndroidViewModel(application) {

    private val audioEngine = EchoAudioEngine()
    private val sceneRepository = SceneRepository(application)
    private val tiltController = TiltSensorController(application)

    val builtInScenes: List<EchosphereScene> = PresetScenes.all()

    private val _uiState = MutableStateFlow(
        EchosphereUiState(tiltSensorAvailable = tiltController.isAvailable)
    )
    val uiState: StateFlow<EchosphereUiState> = _uiState.asStateFlow()

    private val _hapticPulse = MutableSharedFlow<Float>(extraBufferCapacity = 8)
    val hapticPulse: SharedFlow<Float> = _hapticPulse.asSharedFlow()

    // Mutable simulation lists (single-threaded on Main frame loop)
    private var nextId = 1000L
    private val orbs = mutableListOf<Orb>()
    private val nodes = mutableListOf<ResonatorNode>()
    private val strings = mutableListOf<HarmonicString>()
    private val wells = mutableListOf<GravityWell>()
    private val ripples = mutableListOf<RippleWave>()
    private val sparks = mutableListOf<SparkParticle>()

    private var frameTick = 0L
    private var autoPulseTimer = 0f
    private var worldAspect = 1.8f // height / width, updated dynamically by Canvas
    private var noteCycle = 0
    private var colorCycle = 0
    private var lastHapticNanos = 0L
    private var resonanceCount = 0

    private val _world = MutableStateFlow(snapshot())
    val world: StateFlow<WorldSnapshot> = _world.asStateFlow()

    private val waveformBuffer = FloatArray(64)
    private val _waveform = MutableStateFlow(FloatArray(64))
    val waveform: StateFlow<FloatArray> = _waveform.asStateFlow()

    init {
        loadScene(PresetScenes.defaultScene())
        audioEngine.start()
        audioEngine.echoMix = _uiState.value.echoMix
        audioEngine.masterVolume = _uiState.value.masterVolume
        viewModelScope.launch {
            val saved = sceneRepository.loadSavedScenes()
            _uiState.update { it.copy(savedScenes = saved) }
        }
    }

    fun onHostResume() {
        audioEngine.start()
        if (_uiState.value.gravityMode == GravityMode.TILT) {
            tiltController.start()
        }
    }

    fun onHostPause() {
        tiltController.stop()
    }

    override fun onCleared() {
        tiltController.stop()
        audioEngine.release()
        super.onCleared()
    }

    fun updateWorldAspect(aspectHeightOverWidth: Float) {
        if (aspectHeightOverWidth in 0.35f..4.0f) {
            worldAspect = aspectHeightOverWidth
        }
    }

    fun loadScene(scene: EchosphereScene) {
        orbs.clear()
        nodes.clear()
        strings.clear()
        wells.clear()
        ripples.clear()
        sparks.clear()

        nodes.addAll(scene.nodes.map { it.copy(id = nextId++, pulse = 0f, cooldown = 0f) })
        strings.addAll(scene.strings.map { it.copy(id = nextId++, vibration = 0f, cooldown = 0f) })
        wells.addAll(scene.wells.map { it.copy(id = nextId++) })
        scene.initialOrbs.forEach { spec ->
            orbs.add(
                Orb(
                    id = nextId++,
                    x = spec.x,
                    y = spec.y,
                    vx = spec.vx,
                    vy = spec.vy,
                    colorIndex = spec.colorIndex
                )
            )
        }

        if (scene.gravityMode == GravityMode.TILT) {
            tiltController.start()
        } else {
            tiltController.stop()
        }

        audioEngine.echoMix = scene.echoMix
        autoPulseTimer = 0f
        resonanceCount = 0

        _uiState.update {
            it.copy(
                activeSceneId = scene.id,
                activeSceneName = scene.name,
                gravityMode = scene.gravityMode,
                scale = scene.scale,
                gravityStrength = scene.gravityStrength,
                echoMix = scene.echoMix,
                speedScale = scene.speedScale,
                orbCount = orbs.size,
                resonanceCounter = 0,
                isPaused = false,
                showScenesSheet = false
            )
        }
        emitSnapshot()
    }

    fun setToolMode(mode: ToolMode) {
        _uiState.update { it.copy(toolMode = mode) }
    }

    fun setGravityMode(mode: GravityMode) {
        if (mode == GravityMode.TILT && tiltController.isAvailable) {
            tiltController.start()
        } else {
            tiltController.stop()
        }
        _uiState.update { it.copy(gravityMode = mode) }
    }

    fun setScale(scale: MusicalScale) {
        _uiState.update { it.copy(scale = scale) }
    }

    fun setSelectedVoice(voice: VoiceType) {
        _uiState.update { it.copy(selectedVoice = voice) }
    }

    fun cycleSymmetry() {
        _uiState.update { it.copy(symmetryMode = it.symmetryMode.next()) }
    }

    fun setSymmetry(mode: SymmetryMode) {
        _uiState.update { it.copy(symmetryMode = mode) }
    }

    fun setGravityStrength(value: Float) {
        _uiState.update { it.copy(gravityStrength = value.coerceIn(0.05f, 1.5f)) }
    }

    fun setEchoMix(value: Float) {
        val clamped = value.coerceIn(0f, 0.9f)
        audioEngine.echoMix = clamped
        _uiState.update { it.copy(echoMix = clamped) }
    }

    fun setSpeedScale(value: Float) {
        _uiState.update { it.copy(speedScale = value.coerceIn(0.3f, 1.9f)) }
    }

    fun setMasterVolume(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        audioEngine.masterVolume = clamped
        _uiState.update { it.copy(masterVolume = clamped, isMuted = clamped <= 0.01f) }
    }

    fun toggleMute() {
        val next = !_uiState.value.isMuted
        audioEngine.isMuted = next
        _uiState.update { it.copy(isMuted = next) }
    }

    fun togglePause() {
        _uiState.update { it.copy(isPaused = !it.isPaused) }
    }

    fun toggleHaptics() {
        _uiState.update { it.copy(hapticsEnabled = !it.hapticsEnabled) }
    }

    fun toggleAutoPulse() {
        _uiState.update { it.copy(autoPulseEnabled = !it.autoPulseEnabled) }
    }

    fun openScenesSheet() = _uiState.update { it.copy(showScenesSheet = true, showSynthSheet = false) }
    fun closeScenesSheet() = _uiState.update { it.copy(showScenesSheet = false) }
    fun openSynthSheet() = _uiState.update { it.copy(showSynthSheet = true, showScenesSheet = false) }
    fun closeSynthSheet() = _uiState.update { it.copy(showSynthSheet = false) }
    fun openSaveDialog() = _uiState.update { it.copy(showSaveDialog = true, saveDialogError = null) }
    fun closeSaveDialog() = _uiState.update { it.copy(showSaveDialog = false, saveDialogError = null) }

    fun saveCurrentScene(rawName: String) {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(saveDialogError = "Введите название") }
            return
        }
        val state = _uiState.value
        val saved = EchosphereScene(
            id = "user_${System.currentTimeMillis()}",
            name = trimmed.take(30),
            description = "${nodes.size} резон. · ${strings.size} струн",
            isBuiltIn = false,
            gravityMode = state.gravityMode,
            scale = state.scale,
            gravityStrength = state.gravityStrength,
            echoMix = state.echoMix,
            speedScale = state.speedScale,
            nodes = nodes.map { it.copy(pulse = 0f, cooldown = 0f) },
            strings = strings.map { it.copy(vibration = 0f, cooldown = 0f) },
            wells = wells.toList(),
            initialOrbs = orbs.take(16).map { InitialOrbSpec(it.x, it.y, it.vx, it.vy, it.colorIndex) }
        )
        viewModelScope.launch {
            val updated = sceneRepository.saveScene(saved)
            _uiState.update {
                it.copy(
                    savedScenes = updated,
                    activeSceneId = saved.id,
                    activeSceneName = saved.name,
                    showSaveDialog = false,
                    saveDialogError = null
                )
            }
        }
    }

    fun deleteSavedScene(sceneId: String) {
        viewModelScope.launch {
            val updated = sceneRepository.deleteScene(sceneId)
            _uiState.update { it.copy(savedScenes = updated) }
        }
    }

    fun clearOrbs() {
        orbs.clear()
        ripples.clear()
        sparks.clear()
        _uiState.update { it.copy(orbCount = 0) }
        emitSnapshot()
    }

    fun clearAll() {
        orbs.clear()
        nodes.clear()
        strings.clear()
        wells.clear()
        ripples.clear()
        sparks.clear()
        resonanceCount = 0
        _uiState.update { it.copy(orbCount = 0, resonanceCounter = 0, activeSceneName = "Чистый космос") }
        emitSnapshot()
    }

    fun spawnPulseBurst() {
        val count = 5
        val baseAngle = Random.nextFloat() * 2f * PI.toFloat()
        val state = _uiState.value
        val centerWell = wells.firstOrNull()
        val cx = centerWell?.x ?: 0.5f
        val cy = centerWell?.y ?: 0.48f

        repeat(count) { i ->
            val angle = baseAngle + (i.toFloat() / count) * 2f * PI.toFloat()
            val radius = if (state.gravityMode == GravityMode.CASCADE) 0f else 0.14f
            val x = if (state.gravityMode == GravityMode.CASCADE) 0.18f + i * 0.16f else (cx + cos(angle) * radius).coerceIn(0.08f, 0.92f)
            val y = if (state.gravityMode == GravityMode.CASCADE) 0.14f + (i % 2) * 0.04f else (cy + sin(angle) * (radius / worldAspect)).coerceIn(0.14f, 0.84f)
            val speed = 0.25f + Random.nextFloat() * 0.09f
            val vx = if (state.gravityMode == GravityMode.CASCADE) (Random.nextFloat() - 0.5f) * 0.09f else -sin(angle) * speed
            val vy = if (state.gravityMode == GravityMode.CASCADE) 0.02f else cos(angle) * speed
            addOrb(x, y, vx, vy, colorCycle++)
        }
        emitRipple(cx, cy, 0.22f, state.selectedVoice)
        triggerHaptic(0.6f)
        emitSnapshot()
    }

    fun launchOrb(x: Float, y: Float, vx: Float, vy: Float) {
        val clampedVx = vx.coerceIn(-0.85f, 0.85f)
        val clampedVy = vy.coerceIn(-0.85f, 0.85f)
        val sym = _uiState.value.symmetryMode

        val points = symmetricTransforms(x, y, clampedVx, clampedVy, sym)
        points.forEach { (px, py, pvx, pvy) ->
            addOrb(px, py, pvx, pvy, colorCycle)
        }
        colorCycle++

        // Audible soft launch ping so touching immediately feels alive & musical
        val freq = _uiState.value.scale.frequencyFor((1f - y).let { (it * 8f).toInt() }, octaveShift = 1)
        audioEngine.triggerNote(
            frequencyHz = freq,
            velocity = 0.35f,
            pan = (x * 2f - 1f),
            voiceType = VoiceType.CRYSTAL
        )
        emitRipple(x, y, 0.09f, VoiceType.CRYSTAL)
        triggerHaptic(0.3f)
        emitSnapshot()
    }

    fun handleTapPlaceOrCycle(x: Float, y: Float) {
        val mode = _uiState.value.toolMode
        when (mode) {
            ToolMode.NODE -> placeOrCycleNode(x, y)
            ToolMode.WELL -> placeOrToggleWell(x, y)
            ToolMode.ERASE -> eraseNear(x, y)
            else -> Unit
        }
    }

    fun addHarmonicString(x1: Float, y1: Float, x2: Float, y2: Float) {
        val dx = x2 - x1
        val dy = (y2 - y1) * worldAspect
        val len = hypot(dx, dy)
        if (len < 0.07f) return

        val sym = _uiState.value.symmetryMode
        val baseNote = noteIndexForLength(len)

        val pairs = symmetricStringTransforms(x1, y1, x2, y2, sym)
        pairs.forEach { (ax, ay, bx, by) ->
            if (strings.size >= 24) strings.removeAt(0)
            strings.add(
                HarmonicString(
                    id = nextId++,
                    x1 = ax.coerceIn(0.05f, 0.95f),
                    y1 = ay.coerceIn(0.10f, 0.88f),
                    x2 = bx.coerceIn(0.05f, 0.95f),
                    y2 = by.coerceIn(0.10f, 0.88f),
                    vibration = 0.9f,
                    vibPhase = 0f,
                    noteIndex = baseNote
                )
            )
        }
        val freq = _uiState.value.scale.frequencyFor(baseNote)
        audioEngine.triggerNote(freq, 0.55f, ((x1 + x2) - 1f), VoiceType.BELL, isString = true)
        triggerHaptic(0.45f)
        emitSnapshot()
    }

    private fun placeOrCycleNode(x: Float, y: Float) {
        val hitIdx = nodes.indexOfFirst { distanceIso(it.x, it.y, x, y) <= it.radius + 0.032f }
        if (hitIdx >= 0) {
            val existing = nodes[hitIdx]
            val nextVoice = existing.voice.next()
            val nextNote = (existing.noteIndex + 1) % _uiState.value.scale.semitones.size
            nodes[hitIdx] = existing.copy(voice = nextVoice, noteIndex = nextNote, pulse = 1f)
            playNodeEvent(nodes[hitIdx], 0.65f)
            triggerHaptic(0.4f)
            emitSnapshot()
            return
        }

        val state = _uiState.value
        val sym = state.symmetryMode
        val note = ((1f - y) * 9f).toInt().coerceIn(0, 11) + (noteCycle % 2)
        noteCycle++
        val radius = when (state.selectedVoice) {
            VoiceType.BASS -> 0.052f
            VoiceType.BELL -> 0.044f
            VoiceType.CRYSTAL -> 0.038f
            VoiceType.MARIMBA -> 0.042f
        }

        symmetricPoints(x, y, sym).forEach { (px, py) ->
            if (nodes.size >= 24) nodes.removeAt(0)
            val newNode = ResonatorNode(
                id = nextId++,
                x = px.coerceIn(0.08f, 0.92f),
                y = py.coerceIn(0.14f, 0.84f),
                radius = radius,
                noteIndex = note % state.scale.semitones.size,
                voice = state.selectedVoice,
                pulse = 1f
            )
            nodes.add(newNode)
            playNodeEvent(newNode, 0.58f)
        }
        triggerHaptic(0.45f)
        emitSnapshot()
    }

    private fun placeOrToggleWell(x: Float, y: Float) {
        val hitIdx = wells.indexOfFirst { distanceIso(it.x, it.y, x, y) <= 0.07f }
        if (hitIdx >= 0) {
            val w = wells[hitIdx]
            wells[hitIdx] = w.copy(isRepulsor = !w.isRepulsor)
            emitRipple(w.x, w.y, 0.16f, if (wells[hitIdx].isRepulsor) VoiceType.BASS else VoiceType.CRYSTAL)
            triggerHaptic(0.5f)
            emitSnapshot()
            return
        }
        if (wells.size >= 4) wells.removeAt(0)
        wells.add(
            GravityWell(
                id = nextId++,
                x = x.coerceIn(0.12f, 0.88f),
                y = y.coerceIn(0.16f, 0.82f),
                strength = 1.0f,
                isRepulsor = false
            )
        )
        emitRipple(x, y, 0.18f, VoiceType.CRYSTAL)
        triggerHaptic(0.55f)
        emitSnapshot()
    }

    private fun eraseNear(x: Float, y: Float) {
        val nodeIdx = nodes.indexOfFirst { distanceIso(it.x, it.y, x, y) <= it.radius + 0.04f }
        if (nodeIdx >= 0) {
            val n = nodes.removeAt(nodeIdx)
            emitRipple(n.x, n.y, 0.11f, n.voice)
            triggerHaptic(0.35f)
            emitSnapshot()
            return
        }
        val wellIdx = wells.indexOfFirst { distanceIso(it.x, it.y, x, y) <= 0.075f }
        if (wellIdx >= 0) {
            val w = wells.removeAt(wellIdx)
            emitRipple(w.x, w.y, 0.13f, VoiceType.BASS)
            triggerHaptic(0.35f)
            emitSnapshot()
            return
        }
        val strIdx = strings.indexOfFirst { pointToSegmentDistIso(x, y, it.x1, it.y1, it.x2, it.y2) <= 0.045f }
        if (strIdx >= 0) {
            strings.removeAt(strIdx)
            triggerHaptic(0.35f)
            emitSnapshot()
        }
    }

    fun stepFrame(deltaSeconds: Float) {
        val clampedDt = deltaSeconds.coerceIn(0.001f, 0.035f)
        // Always refresh waveform subtly even if paused
        audioEngine.readWaveform(waveformBuffer)
        _waveform.value = waveformBuffer.copyOf()

        val state = _uiState.value
        if (state.isPaused) return

        val dt = clampedDt * state.speedScale
        val gravMode = state.gravityMode
        val gravStrength = state.gravityStrength
        val scale = state.scale
        val aspect = worldAspect

        // Advance node pulses & cooldowns
        for (i in nodes.indices) {
            val n = nodes[i]
            val newPulse = (n.pulse - clampedDt * 2.2f).coerceAtLeast(0f)
            val newCool = (n.cooldown - clampedDt).coerceAtLeast(0f)
            if (newPulse != n.pulse || newCool != n.cooldown) {
                nodes[i] = n.copy(pulse = newPulse, cooldown = newCool)
            }
        }

        // Advance strings vibration & cooldowns
        for (i in strings.indices) {
            val s = strings[i]
            val newVib = (s.vibration - clampedDt * 2.0f).coerceAtLeast(0f)
            val newCool = (s.cooldown - clampedDt).coerceAtLeast(0f)
            val newPhase = s.vibPhase + clampedDt * 42f
            if (newVib > 0.001f || s.vibration != 0f || newCool != s.cooldown) {
                strings[i] = s.copy(vibration = newVib, vibPhase = newPhase, cooldown = newCool)
            }
        }

        // Advance gravity well breathing animation
        for (i in wells.indices) {
            val w = wells[i]
            wells[i] = w.copy(phase = (w.phase + clampedDt * 1.4f) % (2f * PI.toFloat()))
        }

        // Advance orbs in isotropic coordinates (x scaled by 1, y scaled by aspect)
        val topWall = 0.09f
        val bottomWall = 0.89f
        val leftWall = 0.03f
        val rightWall = 0.97f

        val iterator = orbs.listIterator()
        while (iterator.hasNext()) {
            var o = iterator.next()
            var ax = 0f
            var ay = 0f

            when (gravMode) {
                GravityMode.ORBIT -> {
                    val activeWells = if (wells.isNotEmpty()) wells else listOf(
                        GravityWell(0L, 0.50f, 0.48f, strength = 1f, isRepulsor = false)
                    )
                    for (w in activeWells) {
                        val dx = w.x - o.x
                        val dy = (w.y - o.y) * aspect
                        val distSq = (dx * dx + dy * dy).coerceAtLeast(0.012f)
                        val dist = sqrt(distSq)
                        val force = (0.048f * gravStrength * w.strength) / distSq
                        val clampedForce = force.coerceIn(0f, 0.85f)
                        val sign = if (w.isRepulsor) -1f else 1f
                        ax += sign * (dx / dist) * clampedForce
                        ay += sign * (dy / dist) * clampedForce
                    }
                    // Prevent extreme speeds while preserving natural orbital rhythm
                    val sp = hypot(o.vx, o.vy)
                    if (sp > 0.62f) {
                        val drag = 0.985f
                        o = o.copy(vx = o.vx * drag, vy = o.vy * drag)
                    } else if (sp < 0.14f) {
                        val boost = 1.008f
                        o = o.copy(vx = o.vx * boost, vy = o.vy * boost)
                    }
                }

                GravityMode.CASCADE -> {
                    ay = 0.34f * (0.45f + gravStrength)
                }

                GravityMode.ZERO -> {
                    val sp = hypot(o.vx, o.vy)
                    if (sp > 0.58f) {
                        o = o.copy(vx = o.vx * 0.992f, vy = o.vy * 0.992f)
                    } else if (sp < 0.12f && sp > 0.001f) {
                        o = o.copy(vx = o.vx * 1.006f, vy = o.vy * 1.006f)
                    }
                }

                GravityMode.TILT -> {
                    ax = tiltController.gravityX * 0.55f * (0.4f + gravStrength)
                    ay = tiltController.gravityY * 0.55f * (0.4f + gravStrength)
                }
            }

            var nvx = o.vx + ax * dt
            var nvy = o.vy + ay * dt

            // Integrate using isotropic y conversion
            var nx = o.x + nvx * dt
            var ny = o.y + (nvy / aspect) * dt

            // Wall handling
            if (gravMode == GravityMode.CASCADE && ny > bottomWall + 0.04f) {
                ny = topWall + 0.01f
                nx = (0.14f + Random.nextFloat() * 0.72f)
                nvx = (Random.nextFloat() - 0.5f) * 0.10f
                nvy = 0.04f
            } else {
                if (nx < leftWall + o.radius) {
                    nx = leftWall + o.radius
                    nvx = kotlin.math.abs(nvx) * 0.95f
                } else if (nx > rightWall - o.radius) {
                    nx = rightWall - o.radius
                    nvx = -kotlin.math.abs(nvx) * 0.95f
                }
                if (ny < topWall + o.radius / aspect) {
                    ny = topWall + o.radius / aspect
                    nvy = kotlin.math.abs(nvy) * 0.95f
                } else if (ny > bottomWall - o.radius / aspect) {
                    ny = bottomWall - o.radius / aspect
                    nvy = -kotlin.math.abs(nvy) * 0.92f
                }
            }

            // Collide with Resonator Nodes
            for (ni in nodes.indices) {
                val node = nodes[ni]
                val dx = nx - node.x
                val dy = (ny - node.y) * aspect
                val dist = hypot(dx, dy)
                val minDist = node.radius + o.radius
                if (dist in 0.0001f..minDist) {
                    val normX = dx / dist
                    val normY = dy / dist
                    // Push out
                    nx = node.x + normX * (minDist + 0.002f)
                    ny = node.y + (normY * (minDist + 0.002f)) / aspect

                    val dot = nvx * normX + nvy * normY
                    if (dot < 0f) {
                        val restitution = if (gravMode == GravityMode.CASCADE) 0.88f else 1.02f
                        nvx -= (1f + restitution) * dot * normX
                        nvy -= (1f + restitution) * dot * normY

                        val impact = (-dot).coerceIn(0.18f, 0.9f)
                        if (node.cooldown <= 0f) {
                            nodes[ni] = node.copy(pulse = 1f, cooldown = 0.11f)
                            playNodeEvent(node, impact / 0.9f)
                            spawnSparks(node.x + normX * node.radius, node.y + (normY * node.radius) / aspect, o.colorIndex)
                            triggerHaptic((impact / 0.9f).coerceIn(0.25f, 0.85f))
                        }
                    }
                }
            }

            // Collide with Harmonic Strings
            for (si in strings.indices) {
                val s = strings[si]
                val closest = closestPointOnSegmentIso(nx, ny, s.x1, s.y1, s.x2, s.y2)
                val dx = nx - closest.first
                val dy = (ny - closest.second) * aspect
                val dist = hypot(dx, dy)
                val minDist = o.radius + 0.008f
                if (dist in 0.0001f..minDist) {
                    val normX = dx / dist
                    val normY = dy / dist
                    nx = closest.first + normX * (minDist + 0.002f)
                    ny = closest.second + (normY * (minDist + 0.002f)) / aspect

                    val dot = nvx * normX + nvy * normY
                    if (dot < 0f) {
                        val restitution = if (gravMode == GravityMode.CASCADE) 0.90f else 1.01f
                        nvx -= (1f + restitution) * dot * normX
                        nvy -= (1f + restitution) * dot * normY

                        if (s.cooldown <= 0f) {
                            val impact = (-dot).coerceIn(0.22f, 0.95f)
                            strings[si] = s.copy(vibration = 1f, cooldown = 0.10f)
                            val freq = scale.frequencyFor(s.noteIndex)
                            audioEngine.triggerNote(
                                frequencyHz = freq,
                                velocity = (impact / 0.95f).coerceIn(0.28f, 0.95f),
                                pan = closest.first * 2f - 1f,
                                voiceType = VoiceType.BELL,
                                isString = true
                            )
                            emitRipple(closest.first, closest.second, 0.11f, VoiceType.BELL)
                            spawnSparks(closest.first, closest.second, o.colorIndex)
                            resonanceCount++
                            triggerHaptic(0.45f)
                        }
                    }
                }
            }

            // Clamp runaway speed
            val finalSpeed = hypot(nvx, nvy)
            if (finalSpeed > 0.85f) {
                val factor = 0.85f / finalSpeed
                nvx *= factor
                nvy *= factor
            }

            val updatedTrail = ArrayList<TrailPoint>(min(o.trail.size + 1, 20))
            updatedTrail.add(TrailPoint(nx, ny))
            val copyCount = min(o.trail.size, 19)
            for (t in 0 until copyCount) {
                updatedTrail.add(o.trail[t])
            }

            val newAge = o.age + clampedDt
            if (newAge > o.maxLife && state.autoPulseEnabled) {
                iterator.remove()
            } else {
                iterator.set(
                    o.copy(
                        x = nx,
                        y = ny,
                        vx = nvx,
                        vy = nvy,
                        trail = updatedTrail,
                        age = newAge
                    )
                )
            }
        }

        // Advance ripples
        val ripIt = ripples.listIterator()
        while (ripIt.hasNext()) {
            val r = ripIt.next()
            val nr = r.radius + clampedDt * 0.28f
            val na = (r.alpha - clampedDt * 1.45f).coerceAtLeast(0f)
            if (na <= 0.01f || nr >= r.maxRadius) {
                ripIt.remove()
            } else {
                ripIt.set(r.copy(radius = nr, alpha = na))
            }
        }

        // Advance sparks
        val spIt = sparks.listIterator()
        while (spIt.hasNext()) {
            val sp = spIt.next()
            val nl = sp.life - clampedDt
            if (nl <= 0f) {
                spIt.remove()
            } else {
                spIt.set(
                    sp.copy(
                        x = sp.x + sp.vx * clampedDt,
                        y = sp.y + (sp.vy / aspect) * clampedDt,
                        life = nl
                    )
                )
            }
        }

        // Autopulse breathing spawner
        if (state.autoPulseEnabled && orbs.size < 3 && (nodes.isNotEmpty() || strings.isNotEmpty())) {
            autoPulseTimer += clampedDt
            if (autoPulseTimer >= 2.2f) {
                autoPulseTimer = 0f
                val w = wells.firstOrNull()
                val x = if (gravMode == GravityMode.CASCADE) 0.25f + Random.nextFloat() * 0.50f else (w?.x ?: 0.5f)
                val y = if (gravMode == GravityMode.CASCADE) 0.14f else ((w?.y ?: 0.48f) - 0.17f).coerceAtLeast(0.16f)
                val vx = if (gravMode == GravityMode.CASCADE) (Random.nextFloat() - 0.5f) * 0.08f else 0.27f
                val vy = if (gravMode == GravityMode.CASCADE) 0.02f else 0.03f
                addOrb(x, y, vx, vy, colorCycle++)
            }
        } else {
            autoPulseTimer = 0f
        }

        frameTick++
        if (frameTick % 12L == 0L) {
            _uiState.update {
                if (it.orbCount != orbs.size || it.resonanceCounter != resonanceCount) {
                    it.copy(orbCount = orbs.size, resonanceCounter = resonanceCount)
                } else it
            }
        }
        emitSnapshot()
    }

    private fun playNodeEvent(node: ResonatorNode, velocity: Float) {
        val scale = _uiState.value.scale
        val octaveShift = when (node.voice) {
            VoiceType.BASS -> -1
            VoiceType.CRYSTAL -> 1
            else -> 0
        }
        val freq = scale.frequencyFor(node.noteIndex, octaveShift)
        audioEngine.triggerNote(
            frequencyHz = freq,
            velocity = velocity.coerceIn(0.25f, 1.0f),
            pan = (node.x * 2f - 1f),
            voiceType = node.voice
        )
        emitRipple(node.x, node.y, node.radius * 3.4f, node.voice)
        resonanceCount++
    }

    private fun emitRipple(x: Float, y: Float, maxRadius: Float, voice: VoiceType) {
        if (ripples.size >= 28) ripples.removeAt(0)
        ripples.add(
            RippleWave(
                id = nextId++,
                x = x,
                y = y,
                radius = 0.02f,
                maxRadius = maxRadius,
                alpha = 0.85f,
                voice = voice
            )
        )
    }

    private fun spawnSparks(x: Float, y: Float, colorIndex: Int) {
        val count = 6
        repeat(count) {
            if (sparks.size >= 90) sparks.removeAt(0)
            val ang = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 0.08f + Random.nextFloat() * 0.18f
            val maxLife = 0.28f + Random.nextFloat() * 0.24f
            sparks.add(
                SparkParticle(
                    x = x,
                    y = y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd,
                    life = maxLife,
                    maxLife = maxLife,
                    colorIndex = colorIndex
                )
            )
        }
    }

    private fun addOrb(x: Float, y: Float, vx: Float, vy: Float, colorIndex: Int) {
        if (orbs.size >= 22) orbs.removeAt(0)
        orbs.add(
            Orb(
                id = nextId++,
                x = x.coerceIn(0.05f, 0.95f),
                y = y.coerceIn(0.11f, 0.87f),
                vx = vx,
                vy = vy,
                colorIndex = colorIndex,
                maxLife = 45f + Random.nextFloat() * 20f
            )
        )
    }

    private fun triggerHaptic(intensity: Float) {
        if (!_uiState.value.hapticsEnabled) return
        val now = System.nanoTime()
        if (now - lastHapticNanos < 75_000_000L) return
        lastHapticNanos = now
        _hapticPulse.tryEmit(intensity)
    }

    private fun noteIndexForLength(len: Float): Int {
        // Shorter string -> higher pitch, longer string -> lower resonant pitch
        val normalized = (1f - ((len - 0.08f) / 0.55f)).coerceIn(0f, 1f)
        return (normalized * 9f).toInt()
    }

    private fun distanceIso(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        return hypot(x2 - x1, (y2 - y1) * worldAspect)
    }

    private fun closestPointOnSegmentIso(
        px: Float,
        py: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float
    ): Pair<Float, Float> {
        val sx = x2 - x1
        val sy = (y2 - y1) * worldAspect
        val lenSq = sx * sx + sy * sy
        if (lenSq < 0.00001f) return x1 to y1
        val t = (((px - x1) * sx + ((py - y1) * worldAspect) * sy) / lenSq).coerceIn(0f, 1f)
        return (x1 + t * (x2 - x1)) to (y1 + t * (y2 - y1))
    }

    private fun pointToSegmentDistIso(
        px: Float,
        py: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float
    ): Float {
        val (cx, cy) = closestPointOnSegmentIso(px, py, x1, y1, x2, y2)
        return distanceIso(px, py, cx, cy)
    }

    private fun symmetricPoints(x: Float, y: Float, mode: SymmetryMode): List<Pair<Float, Float>> =
        when (mode) {
            SymmetryMode.OFF -> listOf(x to y)
            SymmetryMode.TWO -> listOf(x to y, (1f - x) to y)
            SymmetryMode.FOUR -> listOf(
                x to y,
                (1f - x) to y,
                x to (0.96f - y),
                (1f - x) to (0.96f - y)
            )
        }

    private fun symmetricTransforms(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        mode: SymmetryMode
    ): List<OrbTransform> = when (mode) {
        SymmetryMode.OFF -> listOf(OrbTransform(x, y, vx, vy))
        SymmetryMode.TWO -> listOf(
            OrbTransform(x, y, vx, vy),
            OrbTransform(1f - x, y, -vx, vy)
        )
        SymmetryMode.FOUR -> listOf(
            OrbTransform(x, y, vx, vy),
            OrbTransform(1f - x, y, -vx, vy),
            OrbTransform(x, 0.96f - y, vx, -vy),
            OrbTransform(1f - x, 0.96f - y, -vx, -vy)
        )
    }

    private fun symmetricStringTransforms(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        mode: SymmetryMode
    ): List<StringTransform> = when (mode) {
        SymmetryMode.OFF -> listOf(StringTransform(x1, y1, x2, y2))
        SymmetryMode.TWO -> listOf(
            StringTransform(x1, y1, x2, y2),
            StringTransform(1f - x1, y1, 1f - x2, y2)
        )
        SymmetryMode.FOUR -> listOf(
            StringTransform(x1, y1, x2, y2),
            StringTransform(1f - x1, y1, 1f - x2, y2),
            StringTransform(x1, 0.96f - y1, x2, 0.96f - y2),
            StringTransform(1f - x1, 0.96f - y1, 1f - x2, 0.96f - y2)
        )
    }

    private fun emitSnapshot() {
        _world.value = snapshot()
    }

    private fun snapshot(): WorldSnapshot = WorldSnapshot(
        orbs = ArrayList(orbs),
        nodes = ArrayList(nodes),
        strings = ArrayList(strings),
        wells = ArrayList(wells),
        ripples = ArrayList(ripples),
        sparks = ArrayList(sparks),
        tick = frameTick
    )

    private data class OrbTransform(val x: Float, val y: Float, val vx: Float, val vy: Float)
    private data class StringTransform(val x1: Float, val y1: Float, val x2: Float, val y2: Float)
}
