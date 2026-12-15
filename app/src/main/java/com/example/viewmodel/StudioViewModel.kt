package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.CharacterModelData
import com.example.engine.GmaxModelLoader
import com.example.model.CameraPreset
import com.example.model.CharacterPose
import com.example.model.CharacterStats
import com.example.model.DhotiAccentColor
import com.example.model.LightingPreset
import com.example.model.MeshPartInfo
import com.example.model.RenderMode
import com.example.model.StudioTab
import com.example.model.StudioUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private val _modelData = MutableStateFlow<CharacterModelData?>(null)
    val modelData: StateFlow<CharacterModelData?> = _modelData.asStateFlow()

    init {
        loadCharacterAsset()
    }

    private fun loadCharacterAsset() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val loaded = GmaxModelLoader.loadFromAssets(getApplication())
                val partInfos = loaded.parts.map { part ->
                    MeshPartInfo(
                        id = part.id,
                        displayName = part.displayName,
                        vertexCount = part.vertexCount,
                        triangleCount = part.triangleIndices.size / 3,
                        hasTexture = part.textureName.isNotEmpty(),
                        visible = true
                    )
                }
                _modelData.value = loaded
                _uiState.update {
                    it.copy(
                        isLoaded = true,
                        loadError = null,
                        meshParts = partInfos,
                        stats = CharacterStats(
                            totalVertices = loaded.totalVertices,
                            totalTriangles = loaded.totalTriangles,
                            totalBones = loaded.bones.size,
                            partCount = loaded.parts.size
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoaded = false, loadError = e.message ?: "Unable to load 3D character asset")
                }
            }
        }
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectPose(pose: CharacterPose) {
        _uiState.update { state ->
            val suggestedSmile = when (pose) {
                CharacterPose.NAMASTE -> maxOf(state.smileWeight, 0.45f)
                CharacterPose.CELEBRATE -> maxOf(state.smileWeight, 0.75f)
                CharacterPose.WAVE -> maxOf(state.smileWeight, 0.55f)
                else -> state.smileWeight
            }
            state.copy(activePose = pose, smileWeight = suggestedSmile)
        }
    }

    fun updateSmile(value: Float) {
        _uiState.update { it.copy(smileWeight = value.coerceIn(0f, 1f)) }
    }

    fun updateMouthOpen(value: Float) {
        _uiState.update { it.copy(mouthOpenWeight = value.coerceIn(0f, 1f)) }
    }

    fun selectLighting(preset: LightingPreset) {
        _uiState.update { it.copy(lightingPreset = preset) }
    }

    fun selectRenderMode(mode: RenderMode) {
        _uiState.update { it.copy(renderMode = mode) }
    }

    fun selectCameraPreset(preset: CameraPreset) {
        _uiState.update {
            it.copy(
                cameraPreset = preset,
                cameraResetToken = it.cameraResetToken + 1
            )
        }
    }

    fun resetCamera() {
        _uiState.update {
            it.copy(
                cameraPreset = CameraPreset.FULL_BODY,
                cameraResetToken = it.cameraResetToken + 1
            )
        }
    }

    fun toggleTurntable() {
        _uiState.update { it.copy(autoTurntable = !it.autoTurntable) }
    }

    fun pauseTurntableOnDrag() {
        if (_uiState.value.autoTurntable) {
            _uiState.update { it.copy(autoTurntable = false) }
        }
    }

    fun selectDhotiAccent(accent: DhotiAccentColor) {
        _uiState.update { it.copy(dhotiAccent = accent) }
    }

    fun toggleMeshVisibility(partId: String) {
        _uiState.update { state ->
            state.copy(
                meshParts = state.meshParts.map { part ->
                    if (part.id == partId) part.copy(visible = !part.visible) else part
                }
            )
        }
    }

    fun showAllMeshes() {
        _uiState.update { state ->
            state.copy(meshParts = state.meshParts.map { it.copy(visible = true) })
        }
    }

    fun setShowInfoSheet(show: Boolean) {
        _uiState.update { it.copy(showInfoSheet = show) }
    }
}
