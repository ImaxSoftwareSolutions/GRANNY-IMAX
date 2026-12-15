package com.example.model

import androidx.compose.ui.graphics.Color

enum class CharacterPose(
    val label: String,
    val description: String
) {
    IDLE("Idle", "Calm breathing & gentle stance"),
    NAMASTE("Namaste", "Traditional folded-hands greeting"),
    WALK("Walk", "Natural rhythmic stride"),
    WAVE("Wave", "Friendly right-hand wave"),
    CELEBRATE("Celebrate", "Joyful raised-arms cheer")
}

enum class LightingPreset(
    val label: String,
    val keyColor: Triple<Float, Float, Float>,
    val fillColor: Triple<Float, Float, Float>,
    val rimColor: Triple<Float, Float, Float>,
    val bgTop: Triple<Float, Float, Float>,
    val bgBottom: Triple<Float, Float, Float>
) {
    WARM_STUDIO(
        label = "Warm Studio",
        keyColor = Triple(1.05f, 0.96f, 0.86f),
        fillColor = Triple(0.35f, 0.42f, 0.56f),
        rimColor = Triple(0.95f, 0.62f, 0.30f),
        bgTop = Triple(0.08f, 0.09f, 0.13f),
        bgBottom = Triple(0.04f, 0.05f, 0.07f)
    ),
    GOLDEN_HOUR(
        label = "Golden Hour",
        keyColor = Triple(1.15f, 0.78f, 0.45f),
        fillColor = Triple(0.32f, 0.30f, 0.44f),
        rimColor = Triple(1.0f, 0.55f, 0.18f),
        bgTop = Triple(0.14f, 0.09f, 0.07f),
        bgBottom = Triple(0.05f, 0.04f, 0.05f)
    ),
    DRAMATIC_RIM(
        label = "Dramatic Rim",
        keyColor = Triple(0.85f, 0.90f, 1.0f),
        fillColor = Triple(0.18f, 0.22f, 0.32f),
        rimColor = Triple(1.0f, 0.45f, 0.14f),
        bgTop = Triple(0.05f, 0.06f, 0.10f),
        bgBottom = Triple(0.02f, 0.02f, 0.04f)
    )
}

enum class RenderMode(val label: String) {
    TEXTURED("Textured"),
    CLAY("Clay Sculpt"),
    WIREFRAME("Wireframe")
}

enum class CameraPreset(
    val label: String,
    val yawDeg: Float,
    val pitchDeg: Float,
    val distance: Float,
    val targetY: Float
) {
    FULL_BODY("Full Body", 18f, 8f, 2.75f, 0.94f),
    PORTRAIT("Portrait", 14f, 5f, 0.95f, 1.66f),
    DHOTI_DETAIL("Dhoti Detail", 28f, 10f, 1.55f, 0.60f)
}

enum class StudioTab(val label: String) {
    POSES("Poses"),
    LOOK("Look & Light"),
    PARTS("Parts")
}

enum class DhotiAccentColor(
    val label: String,
    val color: Color,
    val r: Float,
    val g: Float,
    val b: Float
) {
    SAFFRON("Saffron", Color(0xFFD96414), 0.85f, 0.39f, 0.08f),
    CRIMSON("Crimson", Color(0xFFB7242A), 0.72f, 0.14f, 0.16f),
    TEMPLE_GOLD("Temple Gold", Color(0xFFD9A326), 0.85f, 0.64f, 0.15f),
    PEACOCK("Peacock", Color(0xFF147D82), 0.08f, 0.49f, 0.51f),
    EMERALD("Emerald", Color(0xFF1E784B), 0.12f, 0.47f, 0.29f)
}

data class MeshPartInfo(
    val id: String,
    val displayName: String,
    val vertexCount: Int,
    val triangleCount: Int,
    val hasTexture: Boolean,
    val visible: Boolean = true
)

data class CharacterStats(
    val totalVertices: Int = 0,
    val totalTriangles: Int = 0,
    val totalBones: Int = 0,
    val partCount: Int = 0
)

data class StudioUiState(
    val isLoaded: Boolean = false,
    val loadError: String? = null,
    val selectedTab: StudioTab = StudioTab.POSES,
    val activePose: CharacterPose = CharacterPose.IDLE,
    val smileWeight: Float = 0.25f,
    val mouthOpenWeight: Float = 0.0f,
    val lightingPreset: LightingPreset = LightingPreset.WARM_STUDIO,
    val renderMode: RenderMode = RenderMode.TEXTURED,
    val cameraPreset: CameraPreset = CameraPreset.FULL_BODY,
    val cameraResetToken: Int = 0,
    val autoTurntable: Boolean = true,
    val dhotiAccent: DhotiAccentColor = DhotiAccentColor.SAFFRON,
    val meshParts: List<MeshPartInfo> = emptyList(),
    val stats: CharacterStats = CharacterStats(),
    val showInfoSheet: Boolean = false
)
