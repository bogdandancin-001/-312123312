package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LinearScale
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.ToolMode
import com.example.ui.theme.AbyssVoid
import com.example.ui.theme.BiolumCyan
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GlassDeck
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PrismCoral
import com.example.ui.theme.StarlightIvory
import com.example.viewmodel.EchosphereViewModel

@Composable
fun EchosphereScreen(viewModel: EchosphereViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val world by viewModel.world.collectAsStateWithLifecycle()
    val waveform by viewModel.waveform.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    // Drive smooth 60fps physics simulation loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    viewModel.stepFrame(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    // Subtle tactile feedback on resonant note hits
    LaunchedEffect(Unit) {
        viewModel.hapticPulse.collect { intensity ->
            val type = if (intensity > 0.65f) {
                HapticFeedbackType.LongPress
            } else {
                HapticFeedbackType.TextHandleMove
            }
            haptics.performHapticFeedback(type)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssVoid)
    ) {
        // Full-bleed interactive acoustic physics universe
        EchosphereCanvas(
            world = world,
            toolMode = state.toolMode,
            gravityMode = state.gravityMode,
            symmetryMode = state.symmetryMode,
            onAspectChanged = viewModel::updateWorldAspect,
            onLaunchOrb = viewModel::launchOrb,
            onTapPlace = viewModel::handleTapPlaceOrCycle,
            onAddString = viewModel::addHarmonicString,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle top gradient vignette so floating header reads crisply
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(AbyssVoid.copy(alpha = 0.78f), Color.Transparent)
                    )
                )
        )

        // Subtle bottom gradient vignette behind floating deck
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, AbyssVoid.copy(alpha = 0.84f))
                    )
                )
        )

        // Floating Header HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    color = StarlightIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (state.isPaused) PrismCoral else BiolumCyan)
                    )
                    Text(
                        text = "${state.activeSceneName} · ${gravityLabel(state.gravityMode)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = viewModel::toggleMute,
                    modifier = Modifier.testTag("mute_toggle_button")
                ) {
                    Icon(
                        imageVector = if (state.isMuted) {
                            Icons.AutoMirrored.Outlined.VolumeOff
                        } else {
                            Icons.AutoMirrored.Outlined.VolumeUp
                        },
                        contentDescription = stringResource(
                            if (state.isMuted) R.string.action_sound_off else R.string.action_sound_on
                        ),
                        tint = if (state.isMuted) PrismCoral else ChampagneGold
                    )
                }
                IconButton(
                    onClick = viewModel::togglePause,
                    modifier = Modifier.testTag("pause_toggle_button")
                ) {
                    Icon(
                        imageVector = if (state.isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                        contentDescription = stringResource(
                            if (state.isPaused) R.string.action_play else R.string.action_pause
                        ),
                        tint = StarlightIvory
                    )
                }
                IconButton(
                    onClick = viewModel::openScenesSheet,
                    modifier = Modifier.testTag("scenes_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GridView,
                        contentDescription = stringResource(R.string.content_desc_scenes),
                        tint = BiolumCyan
                    )
                }
            }
        }

        // Bottom Floating Instrument Deck + Contextual Tool Hint
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(GlassDeck.copy(alpha = 0.72f))
                        .border(1.dp, HairlineGlow, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = toolHint(state.toolMode),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (state.resonanceCounter > 0) {
                        Text(
                            text = "· ${state.resonanceCounter}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Tactile Floating Hardware Deck
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .border(1.dp, HairlineGlow, RoundedCornerShape(26.dp)),
                shape = RoundedCornerShape(26.dp),
                color = GlassDeck,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    // Upper strip: live waveform + burst + symmetry + synth panel
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MidnightSlate.copy(alpha = 0.65f))
                                .border(1.dp, HairlineGlow.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            WaveformRibbon(samples = waveform, muted = state.isMuted)
                        }

                        // Burst spheres button
                        DeckActionPill(
                            icon = Icons.Outlined.AutoAwesome,
                            contentDescription = stringResource(R.string.action_pulse_burst),
                            tint = ChampagneGold,
                            onClick = viewModel::spawnPulseBurst,
                            testTag = "pulse_burst_button"
                        )

                        // Mirror symmetry toggle
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (state.symmetryMode.factor > 1) BiolumCyan.copy(alpha = 0.22f)
                                    else MidnightSlate
                                )
                                .border(
                                    1.dp,
                                    if (state.symmetryMode.factor > 1) BiolumCyan.copy(alpha = 0.7f)
                                    else HairlineGlow,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable(onClick = viewModel::cycleSymmetry)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("symmetry_toggle_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${state.symmetryMode.factor}×",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.symmetryMode.factor > 1) BiolumCyan else StarlightIvory
                            )
                        }

                        // Synth drawer trigger
                        DeckActionPill(
                            icon = Icons.Outlined.Tune,
                            contentDescription = stringResource(R.string.content_desc_synth),
                            tint = BiolumCyan,
                            onClick = viewModel::openSynthSheet,
                            testTag = "synth_button"
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Lower strip: 5 creative tools
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToolTabItem(
                            icon = Icons.Outlined.BlurOn,
                            label = stringResource(R.string.tool_orb),
                            selected = state.toolMode == ToolMode.ORB,
                            accent = BiolumCyan,
                            onClick = { viewModel.setToolMode(ToolMode.ORB) },
                            testTag = "tool_orb",
                            modifier = Modifier.weight(1f)
                        )
                        ToolTabItem(
                            icon = Icons.Outlined.RadioButtonChecked,
                            label = stringResource(R.string.tool_node),
                            selected = state.toolMode == ToolMode.NODE,
                            accent = state.selectedVoice.accentColor(),
                            onClick = { viewModel.setToolMode(ToolMode.NODE) },
                            testTag = "tool_node",
                            modifier = Modifier.weight(1f)
                        )
                        ToolTabItem(
                            icon = Icons.Outlined.LinearScale,
                            label = stringResource(R.string.tool_string),
                            selected = state.toolMode == ToolMode.STRING,
                            accent = ChampagneGold,
                            onClick = { viewModel.setToolMode(ToolMode.STRING) },
                            testTag = "tool_string",
                            modifier = Modifier.weight(1f)
                        )
                        ToolTabItem(
                            icon = Icons.Outlined.Explore,
                            label = stringResource(R.string.tool_well),
                            selected = state.toolMode == ToolMode.WELL,
                            accent = BiolumCyan,
                            onClick = { viewModel.setToolMode(ToolMode.WELL) },
                            testTag = "tool_well",
                            modifier = Modifier.weight(1f)
                        )
                        ToolTabItem(
                            icon = Icons.Outlined.DeleteSweep,
                            label = stringResource(R.string.tool_erase),
                            selected = state.toolMode == ToolMode.ERASE,
                            accent = PrismCoral,
                            onClick = { viewModel.setToolMode(ToolMode.ERASE) },
                            testTag = "tool_erase",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (state.showScenesSheet) {
        ScenesBottomSheet(
            activeSceneId = state.activeSceneId,
            builtInScenes = viewModel.builtInScenes,
            savedScenes = state.savedScenes,
            onSelectScene = viewModel::loadScene,
            onDeleteScene = viewModel::deleteSavedScene,
            onSaveClicked = viewModel::openSaveDialog,
            onDismiss = viewModel::closeScenesSheet
        )
    }

    if (state.showSynthSheet) {
        SynthBottomSheet(
            state = state,
            onGravityModeChange = viewModel::setGravityMode,
            onScaleChange = viewModel::setScale,
            onVoiceChange = viewModel::setSelectedVoice,
            onSymmetryChange = viewModel::setSymmetry,
            onGravityStrengthChange = viewModel::setGravityStrength,
            onEchoChange = viewModel::setEchoMix,
            onSpeedChange = viewModel::setSpeedScale,
            onVolumeChange = viewModel::setMasterVolume,
            onToggleHaptics = viewModel::toggleHaptics,
            onToggleAutoPulse = viewModel::toggleAutoPulse,
            onClearOrbs = viewModel::clearOrbs,
            onClearAll = viewModel::clearAll,
            onDismiss = viewModel::closeSynthSheet
        )
    }

    if (state.showSaveDialog) {
        SaveSceneDialog(
            initialName = state.activeSceneName,
            errorText = state.saveDialogError,
            onDismiss = viewModel::closeSaveDialog,
            onConfirm = viewModel::saveCurrentScene
        )
    }
}

@Composable
private fun DeckActionPill(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(MidnightSlate)
            .border(1.dp, HairlineGlow, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ToolTabItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.55f) else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) accent else MutedSilver,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) StarlightIvory else MutedSilver,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun toolHint(mode: ToolMode): String = when (mode) {
    ToolMode.ORB -> stringResource(R.string.hint_drag_launch)
    ToolMode.NODE -> stringResource(R.string.hint_place_node)
    ToolMode.STRING -> stringResource(R.string.hint_draw_string)
    ToolMode.WELL -> stringResource(R.string.hint_place_well)
    ToolMode.ERASE -> stringResource(R.string.hint_erase)
}
