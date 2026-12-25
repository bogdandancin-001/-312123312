package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.BiolumCyan
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.PrismCoral
import com.example.ui.theme.RepulsorViolet
import com.example.ui.theme.WarmAmber
import kotlin.math.pow

enum class ToolMode {
    ORB,
    NODE,
    STRING,
    WELL,
    ERASE
}

enum class GravityMode {
    ORBIT,
    CASCADE,
    ZERO,
    TILT
}

enum class VoiceType {
    BELL,
    CRYSTAL,
    MARIMBA,
    BASS;

    fun accentColor(): Color = when (this) {
        BELL -> ChampagneGold
        CRYSTAL -> BiolumCyan
        MARIMBA -> AuroraMint
        BASS -> PrismCoral
    }

    fun next(): VoiceType {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class MusicalScale(val rootHz: Double, val semitones: IntArray) {
    // Warm C major pentatonic spread across octaves
    PENTATONIC(196.0, intArrayOf(0, 2, 4, 7, 9, 12, 14, 16, 19, 21, 24, 28)),
    // Dreamy Lydian mode (celestial)
    LYDIAN(174.61, intArrayOf(0, 2, 4, 6, 7, 9, 11, 12, 14, 16, 18, 19)),
    // Contemplative Japanese Hirajoshi
    HIRAJOSHI(220.0, intArrayOf(0, 2, 3, 7, 8, 12, 14, 15, 19, 20, 24, 27)),
    // Deep Dorian mode
    DORIAN(146.83, intArrayOf(0, 2, 3, 5, 7, 9, 10, 12, 14, 15, 17, 19)),
    // Ethereal ambient fifths & ninths
    AMBIENT(130.81, intArrayOf(0, 7, 12, 14, 19, 24, 26, 31, 36, 38, 43, 48));

    fun frequencyFor(index: Int, octaveShift: Int = 0): Double {
        val safeIdx = ((index % semitones.size) + semitones.size) % semitones.size
        val semis = semitones[safeIdx] + octaveShift * 12
        return rootHz * 2.0.pow(semis / 12.0)
    }
}

enum class SymmetryMode(val factor: Int) {
    OFF(1),
    TWO(2),
    FOUR(4);

    fun next(): SymmetryMode = when (this) {
        OFF -> TWO
        TWO -> FOUR
        FOUR -> OFF
    }
}

data class TrailPoint(
    val x: Float,
    val y: Float
)

data class Orb(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float = 0.014f,
    val colorIndex: Int = 0,
    val energy: Float = 1f,
    val trail: List<TrailPoint> = emptyList(),
    val age: Float = 0f,
    val maxLife: Float = 42f
)

data class ResonatorNode(
    val id: Long,
    val x: Float,
    val y: Float,
    val radius: Float = 0.044f,
    val noteIndex: Int = 0,
    val voice: VoiceType = VoiceType.BELL,
    val pulse: Float = 0f,
    val cooldown: Float = 0f
)

data class HarmonicString(
    val id: Long,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val vibration: Float = 0f,
    val vibPhase: Float = 0f,
    val noteIndex: Int = 2,
    val cooldown: Float = 0f
)

data class GravityWell(
    val id: Long,
    val x: Float,
    val y: Float,
    val strength: Float = 1f,
    val isRepulsor: Boolean = false,
    val phase: Float = 0f
)

data class RippleWave(
    val id: Long,
    val x: Float,
    val y: Float,
    val radius: Float,
    val maxRadius: Float,
    val alpha: Float,
    val voice: VoiceType
)

data class SparkParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val colorIndex: Int
)

data class InitialOrbSpec(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val colorIndex: Int
)

data class EchosphereScene(
    val id: String,
    val name: String,
    val description: String,
    val isBuiltIn: Boolean,
    val gravityMode: GravityMode,
    val scale: MusicalScale,
    val gravityStrength: Float,
    val echoMix: Float,
    val speedScale: Float = 1f,
    val nodes: List<ResonatorNode>,
    val strings: List<HarmonicString>,
    val wells: List<GravityWell>,
    val initialOrbs: List<InitialOrbSpec>,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class SynthEvent(
    val frequencyHz: Double,
    val velocity: Float,
    val pan: Float,
    val voice: VoiceType,
    val isString: Boolean = false
)

object OrbPalette {
    val colors: List<Color> = listOf(
        ChampagneGold,
        BiolumCyan,
        AuroraMint,
        PrismCoral,
        WarmAmber,
        RepulsorViolet
    )

    fun colorFor(index: Int): Color = colors[((index % colors.size) + colors.size) % colors.size]
}

data class EchosphereUiState(
    val activeSceneId: String = "preset_kepler",
    val activeSceneName: String = "Часы Кеплера",
    val toolMode: ToolMode = ToolMode.ORB,
    val gravityMode: GravityMode = GravityMode.ORBIT,
    val scale: MusicalScale = MusicalScale.PENTATONIC,
    val selectedVoice: VoiceType = VoiceType.CRYSTAL,
    val symmetryMode: SymmetryMode = SymmetryMode.OFF,
    val gravityStrength: Float = 0.72f,
    val echoMix: Float = 0.56f,
    val speedScale: Float = 1.0f,
    val masterVolume: Float = 0.78f,
    val isMuted: Boolean = false,
    val isPaused: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val autoPulseEnabled: Boolean = true,
    val tiltSensorAvailable: Boolean = true,
    val orbCount: Int = 0,
    val resonanceCounter: Int = 0,
    val savedScenes: List<EchosphereScene> = emptyList(),
    val showScenesSheet: Boolean = false,
    val showSynthSheet: Boolean = false,
    val showSaveDialog: Boolean = false,
    val saveDialogError: String? = null
)
