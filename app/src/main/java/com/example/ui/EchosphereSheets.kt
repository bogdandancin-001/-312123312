package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LayersClear
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EchosphereScene
import com.example.model.EchosphereUiState
import com.example.model.GravityMode
import com.example.model.MusicalScale
import com.example.model.SymmetryMode
import com.example.model.VoiceType
import com.example.ui.theme.AbyssVoid
import com.example.ui.theme.BiolumCyan
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.GlassDeckElevated
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PrismCoral
import com.example.ui.theme.StarlightIvory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScenesBottomSheet(
    activeSceneId: String,
    builtInScenes: List<EchosphereScene>,
    savedScenes: List<EchosphereScene>,
    onSelectScene: (EchosphereScene) -> Unit,
    onDeleteScene: (String) -> Unit,
    onSaveClicked: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepObsidian,
        contentColor = StarlightIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.sheet_scenes_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = StarlightIvory
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("scenes_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MutedSilver
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onSaveClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("open_save_scene_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChampagneGold,
                    contentColor = AbyssVoid
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkAdd,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_save_scene),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.sheet_curated_section),
                style = MaterialTheme.typography.labelMedium,
                color = BiolumCyan
            )
            Spacer(modifier = Modifier.height(10.dp))

            builtInScenes.forEach { scene ->
                SceneRowCard(
                    scene = scene,
                    isActive = scene.id == activeSceneId,
                    canDelete = false,
                    onClick = { onSelectScene(scene) },
                    onDelete = {}
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = HairlineGlow)
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.sheet_saved_section),
                style = MaterialTheme.typography.labelMedium,
                color = ChampagneGold
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (savedScenes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MidnightSlate.copy(alpha = 0.55f))
                        .border(1.dp, HairlineGlow, RoundedCornerShape(18.dp))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MutedSilver,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.sheet_saved_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                    }
                }
            } else {
                savedScenes.forEach { scene ->
                    SceneRowCard(
                        scene = scene,
                        isActive = scene.id == activeSceneId,
                        canDelete = true,
                        onClick = { onSelectScene(scene) },
                        onDelete = { onDeleteScene(scene.id) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun SceneRowCard(
    scene: EchosphereScene,
    isActive: Boolean,
    canDelete: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val borderColor = if (isActive) ChampagneGold.copy(alpha = 0.85f) else HairlineGlow
    val bgColor = if (isActive) GlassDeckElevated else MidnightSlate.copy(alpha = 0.65f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("scene_card_${scene.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScenePreviewThumbnail(scene = scene)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = scene.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (isActive) ChampagneGold else StarlightIvory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = scene.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${gravityLabel(scene.gravityMode)} · ${scaleLabel(scene.scale)}",
                style = MaterialTheme.typography.labelSmall,
                color = BiolumCyan.copy(alpha = 0.85f)
            )
        }
        if (canDelete) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_scene_${scene.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = PrismCoral.copy(alpha = 0.88f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SynthBottomSheet(
    state: EchosphereUiState,
    onGravityModeChange: (GravityMode) -> Unit,
    onScaleChange: (MusicalScale) -> Unit,
    onVoiceChange: (VoiceType) -> Unit,
    onSymmetryChange: (SymmetryMode) -> Unit,
    onGravityStrengthChange: (Float) -> Unit,
    onEchoChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleAutoPulse: () -> Unit,
    onClearOrbs: () -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepObsidian,
        contentColor = StarlightIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.sheet_sound_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = StarlightIvory
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("synth_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MutedSilver
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Gravity physics mode
            SectionLabel(stringResource(R.string.label_gravity_mode))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GravityMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.gravityMode == mode,
                        onClick = { onGravityModeChange(mode) },
                        label = {
                            Text(
                                text = gravityLabel(mode),
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BiolumCyan.copy(alpha = 0.22f),
                            selectedLabelColor = BiolumCyan,
                            containerColor = MidnightSlate,
                            labelColor = MutedSilver
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.gravityMode == mode,
                            borderColor = HairlineGlow,
                            selectedBorderColor = BiolumCyan.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.testTag("gravity_chip_${mode.name.lowercase()}")
                    )
                }
            }
            if (state.gravityMode == GravityMode.TILT && !state.tiltSensorAvailable) {
                Text(
                    text = stringResource(R.string.badge_tilt_unavailable),
                    style = MaterialTheme.typography.labelSmall,
                    color = PrismCoral,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Musical scale
            SectionLabel(stringResource(R.string.label_scale))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MusicalScale.entries.forEach { scale ->
                    FilterChip(
                        selected = state.scale == scale,
                        onClick = { onScaleChange(scale) },
                        label = {
                            Text(
                                text = scaleLabel(scale),
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ChampagneGold.copy(alpha = 0.22f),
                            selectedLabelColor = ChampagneGold,
                            containerColor = MidnightSlate,
                            labelColor = MutedSilver
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.scale == scale,
                            borderColor = HairlineGlow,
                            selectedBorderColor = ChampagneGold.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.testTag("scale_chip_${scale.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Voice selector for new resonators
            SectionLabel(stringResource(R.string.label_voice))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceType.entries.forEach { voice ->
                    val accent = voice.accentColor()
                    FilterChip(
                        selected = state.selectedVoice == voice,
                        onClick = { onVoiceChange(voice) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                        },
                        label = {
                            Text(
                                text = voiceLabel(voice),
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.20f),
                            selectedLabelColor = accent,
                            containerColor = MidnightSlate,
                            labelColor = MutedSilver
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.selectedVoice == voice,
                            borderColor = HairlineGlow,
                            selectedBorderColor = accent.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.testTag("voice_chip_${voice.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Symmetry selector
            SectionLabel(stringResource(R.string.label_symmetry))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SymmetryMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.symmetryMode == mode,
                        onClick = { onSymmetryChange(mode) },
                        label = {
                            Text(
                                text = "${mode.factor}×",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BiolumCyan.copy(alpha = 0.22f),
                            selectedLabelColor = BiolumCyan,
                            containerColor = MidnightSlate,
                            labelColor = MutedSilver
                        ),
                        modifier = Modifier.testTag("symmetry_chip_${mode.factor}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = HairlineGlow)
            Spacer(modifier = Modifier.height(14.dp))

            // Faders
            SynthSliderRow(
                label = stringResource(R.string.label_gravity_strength),
                valueText = "${(state.gravityStrength * 100).toInt()}%",
                value = state.gravityStrength,
                valueRange = 0.1f..1.5f,
                onValueChange = onGravityStrengthChange
            )
            SynthSliderRow(
                label = stringResource(R.string.label_echo),
                valueText = "${(state.echoMix * 100).toInt()}%",
                value = state.echoMix,
                valueRange = 0f..0.9f,
                onValueChange = onEchoChange
            )
            SynthSliderRow(
                label = stringResource(R.string.label_speed),
                valueText = String.format("%.1f×", state.speedScale),
                value = state.speedScale,
                valueRange = 0.3f..1.9f,
                onValueChange = onSpeedChange
            )
            SynthSliderRow(
                label = stringResource(R.string.label_master_volume),
                valueText = "${(state.masterVolume * 100).toInt()}%",
                value = state.masterVolume,
                valueRange = 0f..1f,
                onValueChange = onVolumeChange
            )

            Spacer(modifier = Modifier.height(8.dp))

            ToggleRow(
                label = stringResource(R.string.label_haptics),
                checked = state.hapticsEnabled,
                onCheckedChange = { onToggleHaptics() }
            )
            ToggleRow(
                label = stringResource(R.string.label_autopulse),
                checked = state.autoPulseEnabled,
                onCheckedChange = { onToggleAutoPulse() }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onClearOrbs()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("clear_orbs_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CleaningServices,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = BiolumCyan
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_clear_orbs),
                        style = MaterialTheme.typography.labelLarge,
                        color = BiolumCyan,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = {
                        onClearAll()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("clear_all_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LayersClear,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = PrismCoral
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_clear),
                        style = MaterialTheme.typography.labelLarge,
                        color = PrismCoral,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun SaveSceneDialog(
    initialName: String,
    errorText: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepObsidian,
        titleContentColor = StarlightIvory,
        textContentColor = StarlightIvory,
        title = {
            Text(
                text = stringResource(R.string.dialog_save_title),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 30) name = it },
                singleLine = true,
                label = { Text(stringResource(R.string.label_scene_name)) },
                placeholder = { Text(stringResource(R.string.hint_scene_name)) },
                isError = errorText != null,
                supportingText = if (errorText != null) {
                    { Text(errorText, color = PrismCoral) }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_scene_name_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChampagneGold,
                    contentColor = AbyssVoid
                ),
                modifier = Modifier.testTag("confirm_save_scene_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MutedSilver)
            }
        }
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MutedSilver,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SynthSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = StarlightIvory
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = ChampagneGold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = ChampagneGold,
                activeTrackColor = ChampagneGold,
                inactiveTrackColor = MidnightSlate
            )
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = StarlightIvory
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AbyssVoid,
                checkedTrackColor = BiolumCyan,
                uncheckedThumbColor = MutedSilver,
                uncheckedTrackColor = MidnightSlate
            )
        )
    }
}

@Composable
fun gravityLabel(mode: GravityMode): String = when (mode) {
    GravityMode.ORBIT -> stringResource(R.string.gravity_orbit)
    GravityMode.CASCADE -> stringResource(R.string.gravity_cascade)
    GravityMode.ZERO -> stringResource(R.string.gravity_zero)
    GravityMode.TILT -> stringResource(R.string.gravity_tilt)
}

@Composable
fun scaleLabel(scale: MusicalScale): String = when (scale) {
    MusicalScale.PENTATONIC -> stringResource(R.string.scale_pentatonic)
    MusicalScale.LYDIAN -> stringResource(R.string.scale_lydian)
    MusicalScale.HIRAJOSHI -> stringResource(R.string.scale_hirajoshi)
    MusicalScale.DORIAN -> stringResource(R.string.scale_dorian)
    MusicalScale.AMBIENT -> stringResource(R.string.scale_ambient)
}

@Composable
fun voiceLabel(voice: VoiceType): String = when (voice) {
    VoiceType.BELL -> stringResource(R.string.voice_bell)
    VoiceType.CRYSTAL -> stringResource(R.string.voice_crystal)
    VoiceType.MARIMBA -> stringResource(R.string.voice_marimba)
    VoiceType.BASS -> stringResource(R.string.voice_bass)
}
