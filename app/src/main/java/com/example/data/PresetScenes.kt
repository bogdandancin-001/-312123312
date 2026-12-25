package com.example.data

import com.example.model.EchosphereScene
import com.example.model.GravityMode
import com.example.model.GravityWell
import com.example.model.HarmonicString
import com.example.model.InitialOrbSpec
import com.example.model.MusicalScale
import com.example.model.ResonatorNode
import com.example.model.VoiceType

object PresetScenes {

    fun all(): List<EchosphereScene> = listOf(
        keplerClock(),
        glassRain(),
        etherealBilliard(),
        twinPulsar()
    )

    fun defaultScene(): EchosphereScene = keplerClock()

    private fun keplerClock(): EchosphereScene = EchosphereScene(
        id = "preset_kepler",
        name = "Часы Кеплера",
        description = "Орбитальный полиритм хрусталя",
        isBuiltIn = true,
        gravityMode = GravityMode.ORBIT,
        scale = MusicalScale.PENTATONIC,
        gravityStrength = 0.72f,
        echoMix = 0.58f,
        speedScale = 1.0f,
        wells = listOf(
            GravityWell(id = 1L, x = 0.50f, y = 0.48f, strength = 1.05f, isRepulsor = false)
        ),
        nodes = listOf(
            ResonatorNode(id = 10L, x = 0.50f, y = 0.23f, radius = 0.042f, noteIndex = 7, voice = VoiceType.CRYSTAL),
            ResonatorNode(id = 11L, x = 0.76f, y = 0.36f, radius = 0.046f, noteIndex = 5, voice = VoiceType.BELL),
            ResonatorNode(id = 12L, x = 0.74f, y = 0.62f, radius = 0.040f, noteIndex = 3, voice = VoiceType.MARIMBA),
            ResonatorNode(id = 13L, x = 0.50f, y = 0.74f, radius = 0.050f, noteIndex = 0, voice = VoiceType.BASS),
            ResonatorNode(id = 14L, x = 0.26f, y = 0.62f, radius = 0.042f, noteIndex = 4, voice = VoiceType.BELL),
            ResonatorNode(id = 15L, x = 0.24f, y = 0.36f, radius = 0.040f, noteIndex = 6, voice = VoiceType.CRYSTAL),
            ResonatorNode(id = 16L, x = 0.63f, y = 0.48f, radius = 0.032f, noteIndex = 9, voice = VoiceType.CRYSTAL),
            ResonatorNode(id = 17L, x = 0.37f, y = 0.48f, radius = 0.032f, noteIndex = 8, voice = VoiceType.MARIMBA)
        ),
        strings = listOf(
            HarmonicString(id = 50L, x1 = 0.14f, y1 = 0.48f, x2 = 0.22f, y2 = 0.73f, noteIndex = 2),
            HarmonicString(id = 51L, x1 = 0.86f, y1 = 0.48f, x2 = 0.78f, y2 = 0.73f, noteIndex = 6)
        ),
        initialOrbs = listOf(
            InitialOrbSpec(x = 0.50f, y = 0.29f, vx = 0.30f, vy = 0.02f, colorIndex = 0),
            InitialOrbSpec(x = 0.50f, y = 0.68f, vx = -0.28f, vy = 0.01f, colorIndex = 1),
            InitialOrbSpec(x = 0.29f, y = 0.48f, vx = -0.02f, vy = -0.27f, colorIndex = 2),
            InitialOrbSpec(x = 0.71f, y = 0.48f, vx = 0.02f, vy = 0.25f, colorIndex = 3)
        )
    )

    private fun glassRain(): EchosphereScene = EchosphereScene(
        id = "preset_glass_rain",
        name = "Стеклянный дождь",
        description = "Каскад капель по медным струнам",
        isBuiltIn = true,
        gravityMode = GravityMode.CASCADE,
        scale = MusicalScale.LYDIAN,
        gravityStrength = 0.68f,
        echoMix = 0.64f,
        speedScale = 0.96f,
        wells = emptyList(),
        nodes = listOf(
            ResonatorNode(id = 20L, x = 0.30f, y = 0.32f, radius = 0.042f, noteIndex = 6, voice = VoiceType.MARIMBA),
            ResonatorNode(id = 21L, x = 0.68f, y = 0.34f, radius = 0.044f, noteIndex = 4, voice = VoiceType.CRYSTAL),
            ResonatorNode(id = 22L, x = 0.50f, y = 0.49f, radius = 0.048f, noteIndex = 2, voice = VoiceType.BELL),
            ResonatorNode(id = 23L, x = 0.26f, y = 0.62f, radius = 0.044f, noteIndex = 5, voice = VoiceType.CRYSTAL),
            ResonatorNode(id = 24L, x = 0.74f, y = 0.64f, radius = 0.044f, noteIndex = 1, voice = VoiceType.BELL),
            ResonatorNode(id = 25L, x = 0.50f, y = 0.76f, radius = 0.052f, noteIndex = 0, voice = VoiceType.BASS)
        ),
        strings = listOf(
            HarmonicString(id = 60L, x1 = 0.14f, y1 = 0.40f, x2 = 0.44f, y2 = 0.47f, noteIndex = 7),
            HarmonicString(id = 61L, x1 = 0.86f, y1 = 0.40f, x2 = 0.56f, y2 = 0.47f, noteIndex = 5),
            HarmonicString(id = 62L, x1 = 0.16f, y1 = 0.71f, x2 = 0.46f, y2 = 0.68f, noteIndex = 3),
            HarmonicString(id = 63L, x1 = 0.84f, y1 = 0.71f, x2 = 0.54f, y2 = 0.68f, noteIndex = 9)
        ),
        initialOrbs = listOf(
            InitialOrbSpec(x = 0.26f, y = 0.16f, vx = 0.05f, vy = 0.0f, colorIndex = 1),
            InitialOrbSpec(x = 0.51f, y = 0.13f, vx = -0.02f, vy = 0.0f, colorIndex = 0),
            InitialOrbSpec(x = 0.72f, y = 0.18f, vx = -0.04f, vy = 0.0f, colorIndex = 2),
            InitialOrbSpec(x = 0.40f, y = 0.22f, vx = 0.03f, vy = 0.0f, colorIndex = 3)
        )
    )

    private fun etherealBilliard(): EchosphereScene = EchosphereScene(
        id = "preset_billiard",
        name = "Эфирный бильярд",
        description = "Невесомость и призмы эха",
        isBuiltIn = true,
        gravityMode = GravityMode.ZERO,
        scale = MusicalScale.HIRAJOSHI,
        gravityStrength = 0.45f,
        echoMix = 0.62f,
        speedScale = 1.05f,
        wells = emptyList(),
        nodes = listOf(
            ResonatorNode(id = 30L, x = 0.50f, y = 0.48f, radius = 0.055f, noteIndex = 0, voice = VoiceType.BASS),
            ResonatorNode(id = 31L, x = 0.26f, y = 0.28f, radius = 0.042f, noteIndex = 5, voice = VoiceType.CRYSTAL),
            ResonatorNode(id = 32L, x = 0.74f, y = 0.28f, radius = 0.042f, noteIndex = 7, voice = VoiceType.BELL),
            ResonatorNode(id = 33L, x = 0.26f, y = 0.69f, radius = 0.042f, noteIndex = 3, voice = VoiceType.MARIMBA),
            ResonatorNode(id = 34L, x = 0.74f, y = 0.69f, radius = 0.042f, noteIndex = 9, voice = VoiceType.CRYSTAL)
        ),
        strings = listOf(
            HarmonicString(id = 70L, x1 = 0.34f, y1 = 0.18f, x2 = 0.66f, y2 = 0.18f, noteIndex = 8),
            HarmonicString(id = 71L, x1 = 0.34f, y1 = 0.78f, x2 = 0.66f, y2 = 0.78f, noteIndex = 4),
            HarmonicString(id = 72L, x1 = 0.12f, y1 = 0.36f, x2 = 0.12f, y2 = 0.60f, noteIndex = 6),
            HarmonicString(id = 73L, x1 = 0.88f, y1 = 0.36f, x2 = 0.88f, y2 = 0.60f, noteIndex = 2)
        ),
        initialOrbs = listOf(
            InitialOrbSpec(x = 0.34f, y = 0.36f, vx = 0.26f, vy = 0.20f, colorIndex = 0),
            InitialOrbSpec(x = 0.66f, y = 0.36f, vx = -0.22f, vy = 0.24f, colorIndex = 1),
            InitialOrbSpec(x = 0.36f, y = 0.60f, vx = 0.21f, vy = -0.26f, colorIndex = 3),
            InitialOrbSpec(x = 0.64f, y = 0.58f, vx = -0.25f, vy = -0.19f, colorIndex = 5),
            InitialOrbSpec(x = 0.50f, y = 0.24f, vx = 0.18f, vy = 0.16f, colorIndex = 2)
        )
    )

    private fun twinPulsar(): EchosphereScene = EchosphereScene(
        id = "preset_pulsar",
        name = "Двойной пульсар",
        description = "Восьмёрка вокруг двух гравитаций",
        isBuiltIn = true,
        gravityMode = GravityMode.ORBIT,
        scale = MusicalScale.AMBIENT,
        gravityStrength = 0.80f,
        echoMix = 0.70f,
        speedScale = 0.94f,
        wells = listOf(
            GravityWell(id = 2L, x = 0.31f, y = 0.48f, strength = 0.88f, isRepulsor = false),
            GravityWell(id = 3L, x = 0.69f, y = 0.48f, strength = 0.88f, isRepulsor = false)
        ),
        nodes = listOf(
            ResonatorNode(id = 40L, x = 0.50f, y = 0.31f, radius = 0.044f, noteIndex = 5, voice = VoiceType.BELL),
            ResonatorNode(id = 41L, x = 0.50f, y = 0.48f, radius = 0.052f, noteIndex = 0, voice = VoiceType.BASS),
            ResonatorNode(id = 42L, x = 0.50f, y = 0.65f, radius = 0.044f, noteIndex = 4, voice = VoiceType.BELL),
            ResonatorNode(id = 43L, x = 0.18f, y = 0.34f, radius = 0.038f, noteIndex = 7, voice = VoiceType.CRYSTAL),
            ResonatorNode(id = 44L, x = 0.82f, y = 0.34f, radius = 0.038f, noteIndex = 8, voice = VoiceType.CRYSTAL),
            ResonatorNode(id = 45L, x = 0.18f, y = 0.62f, radius = 0.038f, noteIndex = 3, voice = VoiceType.MARIMBA),
            ResonatorNode(id = 46L, x = 0.82f, y = 0.62f, radius = 0.038f, noteIndex = 6, voice = VoiceType.MARIMBA)
        ),
        strings = listOf(
            HarmonicString(id = 80L, x1 = 0.36f, y1 = 0.22f, x2 = 0.64f, y2 = 0.22f, noteIndex = 9),
            HarmonicString(id = 81L, x1 = 0.36f, y1 = 0.74f, x2 = 0.64f, y2 = 0.74f, noteIndex = 2)
        ),
        initialOrbs = listOf(
            InitialOrbSpec(x = 0.31f, y = 0.29f, vx = 0.28f, vy = 0.06f, colorIndex = 1),
            InitialOrbSpec(x = 0.69f, y = 0.67f, vx = -0.28f, vy = -0.06f, colorIndex = 0),
            InitialOrbSpec(x = 0.50f, y = 0.38f, vx = -0.22f, vy = 0.22f, colorIndex = 5),
            InitialOrbSpec(x = 0.50f, y = 0.58f, vx = 0.22f, vy = -0.22f, colorIndex = 2)
        )
    )
}
