package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Texture
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CameraPreset
import com.example.model.CharacterPose
import com.example.model.DhotiAccentColor
import com.example.model.LightingPreset
import com.example.model.MeshPartInfo
import com.example.model.RenderMode
import com.example.model.StudioTab
import com.example.model.StudioUiState
import kotlin.math.roundToInt

@Composable
fun StudioControlPanel(
    uiState: StudioUiState,
    onSelectTab: (StudioTab) -> Unit,
    onSelectPose: (CharacterPose) -> Unit,
    onSmileChange: (Float) -> Unit,
    onMouthOpenChange: (Float) -> Unit,
    onSelectCameraPreset: (CameraPreset) -> Unit,
    onSelectLighting: (LightingPreset) -> Unit,
    onSelectRenderMode: (RenderMode) -> Unit,
    onSelectDhotiAccent: (DhotiAccentColor) -> Unit,
    onToggleMeshVisibility: (String) -> Unit,
    onShowAllMeshes: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            StudioTabStrip(
                selectedTab = uiState.selectedTab,
                onSelectTab = onSelectTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (uiState.selectedTab) {
                    StudioTab.POSES -> PosesAndExpressionsTab(
                        activePose = uiState.activePose,
                        smileWeight = uiState.smileWeight,
                        mouthOpenWeight = uiState.mouthOpenWeight,
                        onSelectPose = onSelectPose,
                        onSmileChange = onSmileChange,
                        onMouthOpenChange = onMouthOpenChange
                    )

                    StudioTab.LOOK -> LookAndLightingTab(
                        cameraPreset = uiState.cameraPreset,
                        lightingPreset = uiState.lightingPreset,
                        renderMode = uiState.renderMode,
                        dhotiAccent = uiState.dhotiAccent,
                        onSelectCameraPreset = onSelectCameraPreset,
                        onSelectLighting = onSelectLighting,
                        onSelectRenderMode = onSelectRenderMode,
                        onSelectDhotiAccent = onSelectDhotiAccent
                    )

                    StudioTab.PARTS -> MeshPartsTab(
                        meshParts = uiState.meshParts,
                        onToggleMeshVisibility = onToggleMeshVisibility,
                        onShowAllMeshes = onShowAllMeshes
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioTabStrip(
    selectedTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StudioTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val icon = when (tab) {
                    StudioTab.POSES -> Icons.Rounded.AccessibilityNew
                    StudioTab.LOOK -> Icons.Rounded.Palette
                    StudioTab.PARTS -> Icons.Rounded.ViewInAr
                }
                val label = when (tab) {
                    StudioTab.POSES -> stringResource(R.string.tab_poses)
                    StudioTab.LOOK -> stringResource(R.string.tab_look)
                    StudioTab.PARTS -> stringResource(R.string.tab_meshes)
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("tab_${tab.name.lowercase()}")
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectTab(tab) },
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PosesAndExpressionsTab(
    activePose: CharacterPose,
    smileWeight: Float,
    mouthOpenWeight: Float,
    onSelectPose: (CharacterPose) -> Unit,
    onSmileChange: (Float) -> Unit,
    onMouthOpenChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionLabel(
            text = stringResource(R.string.pose_section_title),
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(CharacterPose.entries) { pose ->
                val selected = pose == activePose
                val icon = poseIcon(pose)
                Surface(
                    modifier = Modifier
                        .width(122.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("pose_chip_${pose.name.lowercase()}")
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectPose(pose) },
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = pose.label,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = pose.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = pose.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionLabel(text = stringResource(R.string.expression_section_title))

            MorphSliderCard(
                label = stringResource(R.string.label_smile),
                icon = Icons.Rounded.SentimentSatisfiedAlt,
                value = smileWeight,
                onValueChange = onSmileChange,
                testTag = "smile_slider"
            )

            MorphSliderCard(
                label = stringResource(R.string.label_mouth_open),
                icon = Icons.Rounded.Face,
                value = mouthOpenWeight,
                onValueChange = onMouthOpenChange,
                testTag = "mouth_open_slider"
            )
        }
    }
}

@Composable
private fun MorphSliderCard(
    label: String,
    icon: ImageVector,
    value: Float,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${(value * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outline
                )
            )
        }
    }
}

@Composable
private fun LookAndLightingTab(
    cameraPreset: CameraPreset,
    lightingPreset: LightingPreset,
    renderMode: RenderMode,
    dhotiAccent: DhotiAccentColor,
    onSelectCameraPreset: (CameraPreset) -> Unit,
    onSelectLighting: (LightingPreset) -> Unit,
    onSelectRenderMode: (RenderMode) -> Unit,
    onSelectDhotiAccent: (DhotiAccentColor) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionLabel(text = stringResource(R.string.camera_section_title))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CameraPreset.entries.forEach { preset ->
                val selected = preset == cameraPreset
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCameraPreset(preset) },
                    label = {
                        Text(
                            text = preset.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("camera_chip_${preset.name.lowercase()}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }

        SectionLabel(text = stringResource(R.string.lighting_section_title))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LightingPreset.entries.forEach { preset ->
                val selected = preset == lightingPreset
                val icon = when (preset) {
                    LightingPreset.WARM_STUDIO -> Icons.Rounded.LightMode
                    LightingPreset.GOLDEN_HOUR -> Icons.Rounded.WbTwilight
                    LightingPreset.DRAMATIC_RIM -> Icons.Rounded.AutoAwesome
                }
                FilterChip(
                    selected = selected,
                    onClick = { onSelectLighting(preset) },
                    label = {
                        Text(
                            text = preset.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lighting_chip_${preset.name.lowercase()}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.tertiary
                    )
                )
            }
        }

        SectionLabel(text = stringResource(R.string.render_mode_section_title))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RenderMode.entries.forEach { mode ->
                val selected = mode == renderMode
                val icon = when (mode) {
                    RenderMode.TEXTURED -> Icons.Rounded.Texture
                    RenderMode.CLAY -> Icons.Rounded.ViewInAr
                    RenderMode.WIREFRAME -> Icons.Rounded.GridOn
                }
                FilterChip(
                    selected = selected,
                    onClick = { onSelectRenderMode(mode) },
                    label = {
                        Text(
                            text = mode.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("render_mode_chip_${mode.name.lowercase()}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.secondary
                    )
                )
            }
        }

        SectionLabel(text = stringResource(R.string.dhoti_palette_title))
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DhotiAccentColor.entries.forEach { swatch ->
                    val selected = swatch == dhotiAccent
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("accent_swatch_${swatch.name.lowercase()}")
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectDhotiAccent(swatch) }
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatch.color)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = swatch.label,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = swatch.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MeshPartsTab(
    meshParts: List<MeshPartInfo>,
    onToggleMeshVisibility: (String) -> Unit,
    onShowAllMeshes: () -> Unit
) {
    val anyHidden = meshParts.any { !it.visible }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel(text = stringResource(R.string.meshes_section_title))
                Text(
                    text = stringResource(R.string.meshes_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (anyHidden) {
                TextButton(
                    onClick = onShowAllMeshes,
                    modifier = Modifier.testTag("show_all_meshes_button")
                ) {
                    Text("Show All")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(meshParts, key = { it.id }) { part ->
                Surface(
                    color = if (part.visible) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (part.visible) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = part.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (part.visible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${part.triangleCount} tris · ${part.vertexCount} verts" +
                                    if (part.hasTexture) " · Textured" else " · Material",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onToggleMeshVisibility(part.id) },
                            modifier = Modifier.testTag("mesh_toggle_${part.id}")
                        ) {
                            Icon(
                                imageVector = if (part.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (part.visible) "Hide ${part.displayName}" else "Show ${part.displayName}",
                                tint = if (part.visible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

private fun poseIcon(pose: CharacterPose): ImageVector = when (pose) {
    CharacterPose.IDLE -> Icons.Rounded.AccessibilityNew
    CharacterPose.NAMASTE -> Icons.Rounded.VolunteerActivism
    CharacterPose.WALK -> Icons.AutoMirrored.Rounded.DirectionsWalk
    CharacterPose.WAVE -> Icons.Rounded.WavingHand
    CharacterPose.CELEBRATE -> Icons.Rounded.Celebration
}
