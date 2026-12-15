package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SyncDisabled
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.engine.CharacterModelData
import com.example.engine.CharacterViewport
import com.example.model.StudioUiState
import com.example.viewmodel.StudioViewModel

@Composable
fun StudioScreen(
    viewModel: StudioViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val modelData by viewModel.modelData.collectAsStateWithLifecycle()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWideLayout = maxWidth >= 700.dp && maxWidth > maxHeight

        if (isWideLayout) {
            Row(modifier = Modifier.fillMaxSize()) {
                ViewportPane(
                    modelData = modelData,
                    uiState = uiState,
                    onUserInteracted = viewModel::pauseTurntableOnDrag,
                    onToggleTurntable = viewModel::toggleTurntable,
                    onResetCamera = viewModel::resetCamera,
                    onOpenInfo = { viewModel.setShowInfoSheet(true) },
                    modifier = Modifier
                        .weight(1.25f)
                        .fillMaxHeight()
                )
                StudioControlPanel(
                    uiState = uiState,
                    onSelectTab = viewModel::selectTab,
                    onSelectPose = viewModel::selectPose,
                    onSmileChange = viewModel::updateSmile,
                    onMouthOpenChange = viewModel::updateMouthOpen,
                    onSelectCameraPreset = viewModel::selectCameraPreset,
                    onSelectLighting = viewModel::selectLighting,
                    onSelectRenderMode = viewModel::selectRenderMode,
                    onSelectDhotiAccent = viewModel::selectDhotiAccent,
                    onToggleMeshVisibility = viewModel::toggleMeshVisibility,
                    onShowAllMeshes = viewModel::showAllMeshes,
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                ViewportPane(
                    modelData = modelData,
                    uiState = uiState,
                    onUserInteracted = viewModel::pauseTurntableOnDrag,
                    onToggleTurntable = viewModel::toggleTurntable,
                    onResetCamera = viewModel::resetCamera,
                    onOpenInfo = { viewModel.setShowInfoSheet(true) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.32f)
                )
                StudioControlPanel(
                    uiState = uiState,
                    onSelectTab = viewModel::selectTab,
                    onSelectPose = viewModel::selectPose,
                    onSmileChange = viewModel::updateSmile,
                    onMouthOpenChange = viewModel::updateMouthOpen,
                    onSelectCameraPreset = viewModel::selectCameraPreset,
                    onSelectLighting = viewModel::selectLighting,
                    onSelectRenderMode = viewModel::selectRenderMode,
                    onSelectDhotiAccent = viewModel::selectDhotiAccent,
                    onToggleMeshVisibility = viewModel::toggleMeshVisibility,
                    onShowAllMeshes = viewModel::showAllMeshes,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .navigationBarsPadding()
                )
            }
        }

        if (uiState.showInfoSheet) {
            AssetInfoSheet(
                stats = uiState.stats,
                onDismiss = { viewModel.setShowInfoSheet(false) }
            )
        }
    }
}

@Composable
private fun ViewportPane(
    modelData: CharacterModelData?,
    uiState: StudioUiState,
    onUserInteracted: () -> Unit,
    onToggleTurntable: () -> Unit,
    onResetCamera: () -> Unit,
    onOpenInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        if (modelData != null && uiState.isLoaded) {
            CharacterViewport(
                model = modelData,
                uiState = uiState,
                onUserInteracted = onUserInteracted,
                modifier = Modifier.fillMaxSize()
            )
        } else if (uiState.loadError != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = uiState.loadError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.loading_model),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Top floating studio HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${uiState.activePose.label} · ${uiState.lightingPreset.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ViewportHudButton(
                    icon = if (uiState.autoTurntable) Icons.Rounded.Sync else Icons.Rounded.SyncDisabled,
                    contentDescription = stringResource(R.string.action_turntable),
                    active = uiState.autoTurntable,
                    onClick = onToggleTurntable,
                    testTag = "turntable_button"
                )
                ViewportHudButton(
                    icon = Icons.Rounded.CenterFocusStrong,
                    contentDescription = stringResource(R.string.action_reset_camera),
                    active = false,
                    onClick = onResetCamera,
                    testTag = "reset_camera_button"
                )
                ViewportHudButton(
                    icon = Icons.Rounded.Info,
                    contentDescription = stringResource(R.string.action_info),
                    active = false,
                    onClick = onOpenInfo,
                    testTag = "info_button"
                )
            }
        }

        // Subtle gesture hint pill at bottom-left of viewport
        if (uiState.isLoaded) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "Drag to orbit · Pinch to zoom",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun ViewportHudButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
        shape = CircleShape,
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)
        )
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
