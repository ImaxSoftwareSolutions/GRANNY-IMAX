package com.example.engine

import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.StudioUiState
import kotlin.math.hypot

@Composable
fun CharacterViewport(
    model: CharacterModelData,
    uiState: StudioUiState,
    onUserInteracted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val renderer = remember(model) {
        CharacterGlRenderer(context, model)
    }

    val glView = remember(renderer) {
        InteractiveGlSurfaceView(context, renderer, onUserInteracted)
    }

    // Sync Compose UI state to GL renderer
    LaunchedEffect(
        uiState.activePose,
        uiState.smileWeight,
        uiState.mouthOpenWeight,
        uiState.lightingPreset,
        uiState.renderMode,
        uiState.autoTurntable,
        uiState.dhotiAccent,
        uiState.meshParts
    ) {
        renderer.activePose = uiState.activePose
        renderer.smileWeight = uiState.smileWeight
        renderer.mouthOpenWeight = uiState.mouthOpenWeight
        renderer.lightingPreset = uiState.lightingPreset
        renderer.renderMode = uiState.renderMode
        renderer.autoTurntable = uiState.autoTurntable
        renderer.dhotiAccent = uiState.dhotiAccent
        renderer.hiddenPartIds = uiState.meshParts.filter { !it.visible }.map { it.id }.toSet()
    }

    LaunchedEffect(uiState.cameraPreset, uiState.cameraResetToken) {
        renderer.applyCameraPreset(uiState.cameraPreset, uiState.cameraResetToken)
    }

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    AndroidView(
        factory = { glView },
        modifier = modifier
    )
}

private class InteractiveGlSurfaceView(
    context: android.content.Context,
    private val renderer: CharacterGlRenderer,
    private val onUserInteracted: () -> Unit
) : GLSurfaceView(context) {

    private var prevX1 = 0f
    private var prevY1 = 0f
    private var prevDist = 0f
    private var prevMidY = 0f

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 24, 0)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                prevX1 = event.x
                prevY1 = event.y
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (event.pointerCount >= 2) {
                    prevDist = pointerDistance(event)
                    prevMidY = (event.getY(0) + event.getY(1)) * 0.5f
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount == 1) {
                    val dx = event.x - prevX1
                    val dy = event.y - prevY1
                    if (hypot(dx, dy) > 2f) {
                        onUserInteracted()
                    }
                    renderer.onOrbitDelta(dx, dy)
                    prevX1 = event.x
                    prevY1 = event.y
                } else if (event.pointerCount >= 2) {
                    val dist = pointerDistance(event)
                    val midY = (event.getY(0) + event.getY(1)) * 0.5f
                    if (prevDist > 10f && dist > 10f) {
                        renderer.onZoomFactor(dist / prevDist)
                    }
                    renderer.onPanDelta(midY - prevMidY)
                    prevDist = dist
                    prevMidY = midY
                }
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                if (event.pointerCount == 2) {
                    val remainingIdx = if (event.actionIndex == 0) 1 else 0
                    prevX1 = event.getX(remainingIdx)
                    prevY1 = event.getY(remainingIdx)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun pointerDistance(e: MotionEvent): Float {
        val dx = e.getX(0) - e.getX(1)
        val dy = e.getY(0) - e.getY(1)
        return hypot(dx, dy)
    }
}
