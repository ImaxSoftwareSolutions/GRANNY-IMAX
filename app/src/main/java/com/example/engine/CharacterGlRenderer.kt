package com.example.engine

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.model.CameraPreset
import com.example.model.CharacterPose
import com.example.model.DhotiAccentColor
import com.example.model.LightingPreset
import com.example.model.RenderMode
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class CharacterGlRenderer(
    private val context: Context,
    private val model: CharacterModelData
) : GLSurfaceView.Renderer {

    private val animator = SkeletonAnimator(model)

    // Render parameters updated from Compose UI thread (volatile / synchronized)
    @Volatile var activePose: CharacterPose = CharacterPose.IDLE
    @Volatile var smileWeight: Float = 0.25f
    @Volatile var mouthOpenWeight: Float = 0.0f
    @Volatile var lightingPreset: LightingPreset = LightingPreset.WARM_STUDIO
    @Volatile var renderMode: RenderMode = RenderMode.TEXTURED
    @Volatile var autoTurntable: Boolean = true
    @Volatile var dhotiAccent: DhotiAccentColor = DhotiAccentColor.SAFFRON
    @Volatile var hiddenPartIds: Set<String> = emptySet()

    // Orbit camera state (thread-safe lock for gesture updates)
    private val camLock = Any()
    private var camYawDeg = CameraPreset.FULL_BODY.yawDeg
    private var camPitchDeg = CameraPreset.FULL_BODY.pitchDeg
    private var camDistance = CameraPreset.FULL_BODY.distance
    private var camTargetY = CameraPreset.FULL_BODY.targetY

    private var targetCamYawDeg = camYawDeg
    private var targetCamPitchDeg = camPitchDeg
    private var targetCamDistance = camDistance
    private var targetCamY = camTargetY
    private var lastResetToken = -1

    // GL handles
    private var charProgram = 0
    private var stageProgram = 0
    private val textures = HashMap<String, Int>()
    private var whiteTextureId = 0

    // Per-part GPU buffers & CPU skinning scratchpads
    private class GpuPart(
        val data: MeshPartData,
        val vao: Int,
        val dynVbo: Int,
        val uvVbo: Int,
        val triEbo: Int,
        val wireEbo: Int,
        val dynArray: FloatArray,
        val dynBuffer: FloatBuffer
    )

    private val gpuParts = ArrayList<GpuPart>()
    private var stageVao = 0
    private var stageVbo = 0
    private var stageVertexCount = 0

    // Matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val camPos = FloatArray(3)

    private var animTimeSec = 0f
    private var lastFrameNs = 0L

    fun applyCameraPreset(preset: CameraPreset, resetToken: Int) {
        synchronized(camLock) {
            if (resetToken != lastResetToken) {
                lastResetToken = resetToken
                targetCamYawDeg = preset.yawDeg
                targetCamPitchDeg = preset.pitchDeg
                targetCamDistance = preset.distance
                targetCamY = preset.targetY
            }
        }
    }

    fun onOrbitDelta(dx: Float, dy: Float) {
        synchronized(camLock) {
            targetCamYawDeg += dx * 0.35f
            targetCamPitchDeg = (targetCamPitchDeg + dy * 0.25f).coerceIn(-25f, 65f)
            camYawDeg = targetCamYawDeg
            camPitchDeg = targetCamPitchDeg
        }
    }

    fun onZoomFactor(scale: Float) {
        synchronized(camLock) {
            targetCamDistance = (targetCamDistance / scale).coerceIn(0.65f, 4.8f)
            camDistance = targetCamDistance
        }
    }

    fun onPanDelta(dy: Float) {
        synchronized(camLock) {
            targetCamY = (targetCamY + dy * 0.0022f).coerceIn(0.15f, 1.80f)
            camTargetY = targetCamY
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        charProgram = buildProgram(CHAR_VERT_SHADER, CHAR_FRAG_SHADER)
        stageProgram = buildProgram(STAGE_VERT_SHADER, STAGE_FRAG_SHADER)

        whiteTextureId = createWhiteTexture()
        loadAllTextures()
        setupMeshBuffers()
        setupStagePedestal()

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 38f, aspect, 0.08f, 30f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000.0f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        animTimeSec += dt

        val lighting = lightingPreset
        GLES30.glClearColor(lighting.bgBottom.first, lighting.bgBottom.second, lighting.bgBottom.third, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        // Update camera smoothly
        val yawRad: Float
        val pitchRad: Float
        val dist: Float
        val ty: Float
        synchronized(camLock) {
            if (autoTurntable) {
                targetCamYawDeg += dt * 18f
            }
            val camAlpha = 1f - kotlin.math.exp(-10f * dt)
            camYawDeg += (targetCamYawDeg - camYawDeg) * camAlpha
            camPitchDeg += (targetCamPitchDeg - camPitchDeg) * camAlpha
            camDistance += (targetCamDistance - camDistance) * camAlpha
            camTargetY += (targetCamY - camTargetY) * camAlpha

            yawRad = (camYawDeg * PI / 180.0).toFloat()
            pitchRad = (camPitchDeg * PI / 180.0).toFloat()
            dist = camDistance
            ty = camTargetY
        }

        val cosP = cos(pitchRad)
        camPos[0] = dist * cosP * sin(yawRad)
        camPos[1] = ty + dist * sin(pitchRad)
        camPos[2] = dist * cosP * cos(yawRad)

        Matrix.setLookAtM(
            viewMatrix, 0,
            camPos[0], camPos[1], camPos[2],
            0f, ty, 0f,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Draw studio stage floor & subtle contact shadow
        drawStage(lighting)

        // Update skeletal pose and skinning
        animator.update(activePose, animTimeSec, dt)
        val hidden = hiddenPartIds
        val mode = renderMode
        val smile = smileWeight
        val mouthOpen = mouthOpenWeight

        GLES30.glUseProgram(charProgram)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(charProgram, "uMvp"), 1, false, mvpMatrix, 0)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(charProgram, "uCamPos"), camPos[0], camPos[1], camPos[2])
        GLES30.glUniform3f(GLES30.glGetUniformLocation(charProgram, "uKeyColor"), lighting.keyColor.first, lighting.keyColor.second, lighting.keyColor.third)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(charProgram, "uFillColor"), lighting.fillColor.first, lighting.fillColor.second, lighting.fillColor.third)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(charProgram, "uRimColor"), lighting.rimColor.first, lighting.rimColor.second, lighting.rimColor.third)

        val renderModeInt = when (mode) {
            RenderMode.TEXTURED -> 0
            RenderMode.CLAY -> 1
            RenderMode.WIREFRAME -> 2
        }
        GLES30.glUniform1i(GLES30.glGetUniformLocation(charProgram, "uRenderMode"), renderModeInt)

        val accent = dhotiAccent
        val diffuseLoc = GLES30.glGetUniformLocation(charProgram, "uDiffuse")
        val specLoc = GLES30.glGetUniformLocation(charProgram, "uSpecPower")
        val texLoc = GLES30.glGetUniformLocation(charProgram, "uTex")

        for (gp in gpuParts) {
            if (gp.data.id in hidden) continue

            skinAndUploadPart(gp, smile, mouthOpen)

            val texId = if (gp.data.textureName.isNotEmpty()) {
                textures[gp.data.textureName] ?: whiteTextureId
            } else {
                whiteTextureId
            }
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
            GLES30.glUniform1i(texLoc, 0)

            if (gp.data.id == "dhoti_border") {
                GLES30.glUniform3f(diffuseLoc, accent.r, accent.g, accent.b)
            } else {
                GLES30.glUniform3f(diffuseLoc, gp.data.diffuseRgb[0], gp.data.diffuseRgb[1], gp.data.diffuseRgb[2])
            }

            val spec = when (gp.data.id) {
                "eye_left", "eye_right" -> 0.85f
                "footwear" -> 0.45f
                "teeth" -> 0.55f
                "dhoti_fabric", "dhoti_border", "shirt" -> 0.12f
                else -> 0.20f
            }
            GLES30.glUniform1f(specLoc, spec)

            GLES30.glBindVertexArray(gp.vao)
            if (mode == RenderMode.WIREFRAME) {
                GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, gp.wireEbo)
                GLES30.glDrawElements(GLES30.GL_LINES, gp.data.wireframeIndices.size, GLES30.GL_UNSIGNED_INT, 0)
            } else {
                GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, gp.triEbo)
                GLES30.glDrawElements(GLES30.GL_TRIANGLES, gp.data.triangleIndices.size, GLES30.GL_UNSIGNED_INT, 0)
            }
            GLES30.glBindVertexArray(0)
        }
    }

    private fun skinAndUploadPart(gp: GpuPart, smile: Float, mouthOpen: Float) {
        val part = gp.data
        val pos = part.positions
        val nrm = part.normals
        val bIdx = part.boneIndices
        val bW = part.boneWeights
        val dSmile = part.deltaSmile
        val dOpen = part.deltaOpen
        val skinMats = animator.skinMatrices
        val out = gp.dynArray
        val vCount = part.vertexCount

        for (v in 0 until vCount) {
            val v3 = v * 3
            val v4 = v * 4

            val px = pos[v3] + dSmile[v3] * smile + dOpen[v3] * mouthOpen
            val py = pos[v3 + 1] + dSmile[v3 + 1] * smile + dOpen[v3 + 1] * mouthOpen
            val pz = pos[v3 + 2] + dSmile[v3 + 2] * smile + dOpen[v3 + 2] * mouthOpen

            val nx = nrm[v3]
            val ny = nrm[v3 + 1]
            val nz = nrm[v3 + 2]

            var sx = 0f; var sy = 0f; var sz = 0f
            var snx = 0f; var sny = 0f; var snz = 0f

            for (k in 0 until 4) {
                val w = bW[v4 + k]
                if (w <= 0.0001f) continue
                val m = skinMats[bIdx[v4 + k]]
                sx += w * (m[0] * px + m[4] * py + m[8] * pz + m[12])
                sy += w * (m[1] * px + m[5] * py + m[9] * pz + m[13])
                sz += w * (m[2] * px + m[6] * py + m[10] * pz + m[14])

                snx += w * (m[0] * nx + m[4] * ny + m[8] * nz)
                sny += w * (m[1] * nx + m[5] * ny + m[9] * nz)
                snz += w * (m[2] * nx + m[6] * ny + m[10] * nz)
            }

            val len = sqrt(snx * snx + sny * sny + snz * snz)
            if (len > 1e-6f) {
                snx /= len; sny /= len; snz /= len
            } else {
                snx = 0f; sny = 1f; snz = 0f
            }

            val o6 = v * 6
            out[o6] = sx
            out[o6 + 1] = sy
            out[o6 + 2] = sz
            out[o6 + 3] = snx
            out[o6 + 4] = sny
            out[o6 + 5] = snz
        }

        gp.dynBuffer.clear()
        gp.dynBuffer.put(out)
        gp.dynBuffer.flip()

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, gp.dynVbo)
        GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, out.size * 4, gp.dynBuffer)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    private fun drawStage(lighting: LightingPreset) {
        GLES30.glUseProgram(stageProgram)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(stageProgram, "uMvp"), 1, false, mvpMatrix, 0)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(stageProgram, "uAccent"), lighting.rimColor.first, lighting.rimColor.second, lighting.rimColor.third)
        GLES30.glBindVertexArray(stageVao)
        GLES30.glDepthMask(false)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_FAN, 0, stageVertexCount)
        GLES30.glDepthMask(true)
        GLES30.glBindVertexArray(0)
    }

    private fun setupMeshBuffers() {
        val vaos = IntArray(model.parts.size)
        GLES30.glGenVertexArrays(vaos.size, vaos, 0)

        for ((idx, part) in model.parts.withIndex()) {
            val vao = vaos[idx]
            val bufs = IntArray(4)
            GLES30.glGenBuffers(4, bufs, 0)
            val dynVbo = bufs[0]
            val uvVbo = bufs[1]
            val triEbo = bufs[2]
            val wireEbo = bufs[3]

            val dynArray = FloatArray(part.vertexCount * 6)
            val dynBuffer = ByteBuffer.allocateDirect(dynArray.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()

            val uvBuffer = ByteBuffer.allocateDirect(part.uvs.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .put(part.uvs)
            uvBuffer.flip()

            val triBuffer = ByteBuffer.allocateDirect(part.triangleIndices.size * 4)
                .order(ByteOrder.nativeOrder())
                .asIntBuffer()
                .put(part.triangleIndices)
            triBuffer.flip()

            val wireBuffer = ByteBuffer.allocateDirect(part.wireframeIndices.size * 4)
                .order(ByteOrder.nativeOrder())
                .asIntBuffer()
                .put(part.wireframeIndices)
            wireBuffer.flip()

            GLES30.glBindVertexArray(vao)

            // Dynamic pos+normal VBO
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, dynVbo)
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, dynArray.size * 4, null, GLES30.GL_DYNAMIC_DRAW)
            GLES30.glEnableVertexAttribArray(0)
            GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 24, 0)
            GLES30.glEnableVertexAttribArray(1)
            GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, 24, 12)

            // Static UV VBO
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, uvVbo)
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, part.uvs.size * 4, uvBuffer, GLES30.GL_STATIC_DRAW)
            GLES30.glEnableVertexAttribArray(2)
            GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, 8, 0)

            // Triangle EBO
            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, triEbo)
            GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, part.triangleIndices.size * 4, triBuffer, GLES30.GL_STATIC_DRAW)

            // Wireframe EBO
            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, wireEbo)
            GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, part.wireframeIndices.size * 4, wireBuffer, GLES30.GL_STATIC_DRAW)

            GLES30.glBindVertexArray(0)

            gpuParts.add(GpuPart(part, vao, dynVbo, uvVbo, triEbo, wireEbo, dynArray, dynBuffer))
        }
    }

    private fun setupStagePedestal() {
        val segments = 48
        val radius = 1.15f
        val verts = FloatArray((segments + 2) * 3)
        verts[0] = 0f; verts[1] = -0.002f; verts[2] = 0f
        for (i in 0..segments) {
            val a = (i.toDouble() / segments) * 2.0 * PI
            val idx = (i + 1) * 3
            verts[idx] = (radius * cos(a)).toFloat()
            verts[idx + 1] = -0.002f
            verts[idx + 2] = (radius * sin(a)).toFloat()
        }
        stageVertexCount = segments + 2

        val vaos = IntArray(1)
        val vbos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(1, vbos, 0)
        stageVao = vaos[0]
        stageVbo = vbos[0]

        val fb = ByteBuffer.allocateDirect(verts.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(verts)
        fb.flip()

        GLES30.glBindVertexArray(stageVao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, stageVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, verts.size * 4, fb, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 12, 0)
        GLES30.glBindVertexArray(0)
    }

    private fun loadAllTextures() {
        val names = model.parts.map { it.textureName }.filter { it.isNotEmpty() }.distinct()
        for (name in names) {
            try {
                val bmp = context.assets.open("textures/$name").use { BitmapFactory.decodeStream(it) }
                if (bmp != null) {
                    val tex = IntArray(1)
                    GLES30.glGenTextures(1, tex, 0)
                    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[0])
                    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
                    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
                    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
                    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
                    GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
                    GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
                    bmp.recycle()
                    textures[name] = tex[0]
                }
            } catch (_: Exception) {
                // Fallback to white texture
            }
        }
    }

    private fun createWhiteTexture(): Int {
        val tex = IntArray(1)
        GLES30.glGenTextures(1, tex, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[0])
        val pixel = ByteBuffer.allocateDirect(4).apply {
            put(0xFF.toByte()); put(0xFF.toByte()); put(0xFF.toByte()); put(0xFF.toByte())
            flip()
        }
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, 1, 1, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, pixel)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)
        return tex[0]
    }

    private fun buildProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragSrc)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val CHAR_VERT_SHADER = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNorm;
            layout(location = 2) in vec2 aUv;

            uniform mat4 uMvp;

            out vec3 vWorldPos;
            out vec3 vNormal;
            out vec2 vUv;

            void main() {
                vWorldPos = aPos;
                vNormal = aNorm;
                vUv = aUv;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val CHAR_FRAG_SHADER = """#version 300 es
            precision mediump float;

            in vec3 vWorldPos;
            in vec3 vNormal;
            in vec2 vUv;

            uniform sampler2D uTex;
            uniform vec3 uDiffuse;
            uniform float uSpecPower;
            uniform vec3 uCamPos;
            uniform vec3 uKeyColor;
            uniform vec3 uFillColor;
            uniform vec3 uRimColor;
            uniform int uRenderMode;

            out vec4 fragColor;

            void main() {
                if (uRenderMode == 2) {
                    fragColor = vec4(uRimColor * 0.95 + vec3(0.15), 0.92);
                    return;
                }

                vec3 N = normalize(vNormal);
                vec3 V = normalize(uCamPos - vWorldPos);

                vec3 baseColor;
                if (uRenderMode == 1) {
                    baseColor = vec3(0.82, 0.78, 0.73);
                } else {
                    vec3 texSample = texture(uTex, vUv).rgb;
                    baseColor = texSample * uDiffuse;
                }

                vec3 Lkey = normalize(vec3(0.65, 0.85, 0.75));
                vec3 Lfill = normalize(vec3(-0.75, 0.25, 0.45));
                vec3 Lrim = normalize(vec3(-0.25, 0.55, -0.85));

                float diffKey = max(dot(N, Lkey), 0.0);
                float diffFill = max(dot(N, Lfill), 0.0);
                float hemi = 0.5 + 0.5 * N.y;

                vec3 H = normalize(Lkey + V);
                float spec = pow(max(dot(N, H), 0.0), 28.0) * uSpecPower;

                float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.0);
                float rimMask = max(dot(N, Lrim) * 0.5 + 0.5, 0.0);

                vec3 ambient = mix(vec3(0.10, 0.10, 0.13), vec3(0.24, 0.23, 0.25), hemi);
                vec3 lit = baseColor * (ambient + uKeyColor * diffKey * 0.92 + uFillColor * diffFill * 0.65)
                         + uKeyColor * spec * 0.45
                         + uRimColor * fresnel * rimMask * 0.55;

                // Soft ACES-style highlight rolloff
                lit = lit / (lit + vec3(0.32)) * 1.28;
                fragColor = vec4(clamp(lit, 0.0, 1.0), 1.0);
            }
        """

        private const val STAGE_VERT_SHADER = """#version 300 es
            layout(location = 0) in vec3 aPos;
            uniform mat4 uMvp;
            out vec3 vLocalPos;
            void main() {
                vLocalPos = aPos;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val STAGE_FRAG_SHADER = """#version 300 es
            precision mediump float;
            in vec3 vLocalPos;
            uniform vec3 uAccent;
            out vec4 fragColor;

            void main() {
                float r = length(vLocalPos.xz);
                float edgeFade = 1.0 - smoothstep(0.60, 1.15, r);

                // Ground contact shadow + concentric studio rings
                float contactShadow = 1.0 - smoothstep(0.05, 0.36, r);
                float ring1 = smoothstep(0.012, 0.0, abs(r - 0.52));
                float ring2 = smoothstep(0.008, 0.0, abs(r - 0.88));

                // Subtle grid lines
                float gx = abs(fract(vLocalPos.x * 4.0 - 0.5) - 0.5) / 4.0;
                float gz = abs(fract(vLocalPos.z * 4.0 - 0.5) - 0.5) / 4.0;
                float grid = (gx < 0.004 || gz < 0.004) ? 0.14 : 0.0;

                vec3 col = mix(vec3(0.10, 0.11, 0.16), vec3(0.01, 0.01, 0.02), contactShadow * 0.85);
                col += uAccent * (ring1 * 0.45 + ring2 * 0.25 + grid * 0.35);
                float alpha = (0.55 * edgeFade) + contactShadow * 0.38;
                fragColor = vec4(col, clamp(alpha, 0.0, 0.88));
            }
        """
    }
}
