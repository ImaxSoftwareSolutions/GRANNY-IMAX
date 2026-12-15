package com.example.engine

import android.opengl.Matrix
import com.example.model.CharacterPose
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Computes character-space skeletal poses on the 67-bone hierarchy extracted from MAN IN DHOTI.fbx.
 * Character space: +X = character's left, +Y = up, +Z = facing forward.
 */
class SkeletonAnimator(private val model: CharacterModelData) {

    private val boneCount = model.bones.size

    // Current smoothed Euler angles (deg) in character space per bone [pitchX, yawY, rollZ]
    private val currentEuler = FloatArray(boneCount * 3)
    private val targetEuler = FloatArray(boneCount * 3)
    private var currentHipOffsetY = 0f
    private var targetHipOffsetY = 0f

    // Reusable matrix scratchpad per bone
    private val worldMatrices = Array(boneCount) { FloatArray(16) }
    val skinMatrices = Array(boneCount) { FloatArray(16) }

    private val tempPivot = FloatArray(16)
    private val tempRot = FloatArray(16)
    private val tempCombined = FloatArray(16)
    private val identity = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }

    init {
        for (i in 0 until boneCount) {
            Matrix.setIdentityM(skinMatrices[i], 0)
        }
    }

    fun update(pose: CharacterPose, timeSec: Float, dtSec: Float) {
        targetEuler.fill(0f)
        targetHipOffsetY = 0f

        when (pose) {
            CharacterPose.IDLE -> computeIdlePose(timeSec)
            CharacterPose.NAMASTE -> computeNamastePose(timeSec)
            CharacterPose.WALK -> computeWalkPose(timeSec)
            CharacterPose.WAVE -> computeWavePose(timeSec)
            CharacterPose.CELEBRATE -> computeCelebratePose(timeSec)
        }

        // Exponential damping for silky pose transitions
        val alpha = 1f - kotlin.math.exp(-9f * dtSec.coerceIn(0.001f, 0.05f))
        for (i in currentEuler.indices) {
            currentEuler[i] += (targetEuler[i] - currentEuler[i]) * alpha
        }
        currentHipOffsetY += (targetHipOffsetY - currentHipOffsetY) * alpha

        // Hierarchical forward kinematics in character space:
        // W_i = D_parent * T(B_i.pos) * R_char * T(-B_i.pos) * B_i
        // Skin_i = W_i * inv(B_i)
        for (i in 0 until boneCount) {
            val bone = model.bones[i]
            val parentDelta = if (bone.parentIndex >= 0) skinMatrices[bone.parentIndex] else identity

            val eIdx = i * 3
            val rx = currentEuler[eIdx]
            val ry = currentEuler[eIdx + 1]
            val rz = currentEuler[eIdx + 2]

            if (bone.parentIndex < 0 && kotlin.math.abs(currentHipOffsetY) > 1e-5f) {
                Matrix.setIdentityM(tempPivot, 0)
                Matrix.translateM(tempPivot, 0, bone.bindPosX, bone.bindPosY + currentHipOffsetY, bone.bindPosZ)
            } else {
                Matrix.setIdentityM(tempPivot, 0)
                Matrix.translateM(tempPivot, 0, bone.bindPosX, bone.bindPosY, bone.bindPosZ)
            }

            setEulerXYZ(tempRot, rx, ry, rz)
            Matrix.multiplyMM(tempCombined, 0, tempPivot, 0, tempRot, 0)
            Matrix.translateM(tempCombined, 0, -bone.bindPosX, -bone.bindPosY, -bone.bindPosZ)

            // Delta_local_in_bind = T(p) * R * T(-p)
            // W_i = parentDelta * Delta_local * B_i
            Matrix.multiplyMM(tempRot, 0, parentDelta, 0, tempCombined, 0)
            Matrix.multiplyMM(worldMatrices[i], 0, tempRot, 0, bone.bindWorld, 0)
            Matrix.multiplyMM(skinMatrices[i], 0, worldMatrices[i], 0, bone.invBindWorld, 0)
        }
    }

    private fun setTarget(boneName: String, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
        val idx = model.boneIndexByName[boneName] ?: return
        val e = idx * 3
        targetEuler[e] = rx
        targetEuler[e + 1] = ry
        targetEuler[e + 2] = rz
    }

    private fun computeIdlePose(t: Float) {
        val breath = sin(t * 2.1f)
        val sway = sin(t * 1.05f)
        targetHipOffsetY = breath * 0.004f
        setTarget("Spine", rx = 1.5f + breath * 1.2f, ry = sway * 1.8f)
        setTarget("Spine2", rx = breath * 1.8f)
        setTarget("Neck", rx = -breath * 1.0f, ry = sway * 2.5f)
        setTarget("Head", rx = 2.0f + sin(t * 1.4f) * 2.2f, ry = sway * 4.5f)

        // Relaxed natural arms slightly closer to body
        setTarget("LeftArm", rx = -4f + breath * 1.5f, rz = 8f)
        setTarget("LeftForeArm", rx = -14f - breath * 2f, rz = -4f)
        setTarget("RightArm", rx = -4f + breath * 1.5f, rz = -8f)
        setTarget("RightForeArm", rx = -14f - breath * 2f, rz = 4f)
    }

    private fun computeNamastePose(t: Float) {
        val breath = sin(t * 2.0f)
        val bow = 6.5f + breath * 1.0f
        targetHipOffsetY = -0.008f
        setTarget("Spine", rx = bow * 0.55f)
        setTarget("Spine1", rx = bow * 0.45f)
        setTarget("Neck", rx = bow * 0.35f)
        setTarget("Head", rx = bow * 0.8f)

        // Bring shoulders slightly forward, upper arms forward & inward, forearms bent up so palms meet at chest
        setTarget("LeftShoulder", ry = -10f, rz = -6f)
        setTarget("RightShoulder", ry = 10f, rz = 6f)

        setTarget("LeftArm", rx = -46f, ry = -22f, rz = 16f)
        setTarget("RightArm", rx = -46f, ry = 22f, rz = -16f)

        setTarget("LeftForeArm", rx = -78f, ry = -32f, rz = -22f)
        setTarget("RightForeArm", rx = -78f, ry = 32f, rz = 22f)

        setTarget("LeftHand", rx = 10f, ry = 14f, rz = 25f)
        setTarget("RightHand", rx = 10f, ry = -14f, rz = -25f)
    }

    private fun computeWalkPose(t: Float) {
        val w = t * 4.6f
        val s = sin(w)
        val c = cos(w)

        // Vertical double-frequency stride bounce
        targetHipOffsetY = -0.025f + kotlin.math.abs(c) * 0.028f
        setTarget("Hips", ry = s * 5.5f, rz = c * 2.5f)
        setTarget("Spine", rx = 4f, ry = -s * 5.0f)
        setTarget("Spine2", rx = 2f, ry = -s * 6.0f)
        setTarget("Head", rx = -3f, ry = s * 3.0f)

        // Legs: Left swings forward when s > 0 (-X pitch moves leg forward toward +Z)
        val leftHip = -s * 26f
        val rightHip = s * 26f
        // Knees bend backward (+X) mostly during swing recovery
        val leftKnee = (kotlin.math.max(0f, -c) * 34f) + 6f
        val rightKnee = (kotlin.math.max(0f, c) * 34f) + 6f

        setTarget("LeftUpLeg", rx = leftHip, rz = -1.5f)
        setTarget("LeftLeg", rx = leftKnee)
        setTarget("LeftFoot", rx = -leftHip * 0.25f - leftKnee * 0.45f)

        setTarget("RightUpLeg", rx = rightHip, rz = 1.5f)
        setTarget("RightLeg", rx = rightKnee)
        setTarget("RightFoot", rx = -rightHip * 0.25f - rightKnee * 0.45f)

        // Opposing arm swing
        setTarget("LeftArm", rx = s * 24f - 5f, rz = 8f)
        setTarget("LeftForeArm", rx = -22f - kotlin.math.max(0f, -s) * 18f)

        setTarget("RightArm", rx = -s * 24f - 5f, rz = -8f)
        setTarget("RightForeArm", rx = -22f - kotlin.math.max(0f, s) * 18f)
    }

    private fun computeWavePose(t: Float) {
        val wave = sin(t * 6.0f)
        val breath = sin(t * 2.0f)
        targetHipOffsetY = breath * 0.005f
        setTarget("Spine", ry = -5f, rz = -3f)
        setTarget("Spine2", ry = -4f, rz = -3f)
        setTarget("Head", rx = -3f, ry = 7f, rz = -5f)

        // Left arm relaxed
        setTarget("LeftArm", rx = -5f, rz = 10f)
        setTarget("LeftForeArm", rx = -16f)

        // Right arm raised up & waving cheerfully
        setTarget("RightShoulder", rz = 14f)
        setTarget("RightArm", rx = -28f, ry = -12f, rz = 76f)
        setTarget("RightForeArm", rx = -55f, ry = 10f, rz = 18f + wave * 24f)
        setTarget("RightHand", rz = wave * 16f)
    }

    private fun computeCelebratePose(t: Float) {
        val bounce = sin(t * 5.2f)
        val sway = sin(t * 2.6f)
        targetHipOffsetY = -0.02f + kotlin.math.abs(bounce) * 0.045f

        setTarget("Hips", ry = sway * 6f)
        setTarget("Spine", rx = -4f + bounce * 3f, ry = -sway * 4f)
        setTarget("Spine2", rx = -5f)
        setTarget("Head", rx = -8f + bounce * 3f, ry = sway * 6f)

        // Slight celebratory knee bend on downbeat
        val kneeBend = kotlin.math.max(0f, -bounce) * 14f + 4f
        setTarget("LeftUpLeg", rx = -kneeBend * 0.5f, rz = 3f)
        setTarget("LeftLeg", rx = kneeBend)
        setTarget("RightUpLeg", rx = -kneeBend * 0.5f, rz = -3f)
        setTarget("RightLeg", rx = kneeBend)

        // Both arms raised joyfully
        setTarget("LeftShoulder", rz = -16f)
        setTarget("LeftArm", rx = -24f, rz = -88f + bounce * 10f)
        setTarget("LeftForeArm", rx = -28f, rz = -18f - bounce * 8f)

        setTarget("RightShoulder", rz = 16f)
        setTarget("RightArm", rx = -24f, rz = 88f - bounce * 10f)
        setTarget("RightForeArm", rx = -28f, rz = 18f + bounce * 8f)
    }

    private fun setEulerXYZ(m: FloatArray, rxDeg: Float, ryDeg: Float, rzDeg: Float) {
        val rx = (rxDeg * PI / 180.0).toFloat()
        val ry = (ryDeg * PI / 180.0).toFloat()
        val rz = (rzDeg * PI / 180.0).toFloat()

        val cx = cos(rx); val sx = sin(rx)
        val cy = cos(ry); val sy = sin(ry)
        val cz = cos(rz); val sz = sin(rz)

        // R = Rz * Ry * Rx in column-major OpenGL
        m[0] = cy * cz
        m[1] = cy * sz
        m[2] = -sy
        m[3] = 0f

        m[4] = sx * sy * cz - cx * sz
        m[5] = sx * sy * sz + cx * cz
        m[6] = sx * cy
        m[7] = 0f

        m[8] = cx * sy * cz + sx * sz
        m[9] = cx * sy * sz - sx * cz
        m[10] = cx * cy
        m[11] = 0f

        m[12] = 0f
        m[13] = 0f
        m[14] = 0f
        m[15] = 1f
    }
}
