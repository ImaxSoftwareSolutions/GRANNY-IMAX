package com.example.engine

import android.content.Context
import android.opengl.Matrix
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class BoneData(
    val index: Int,
    val name: String,
    val parentIndex: Int,
    val bindWorld: FloatArray,
    val invBindWorld: FloatArray
) {
    val bindPosX: Float get() = bindWorld[12]
    val bindPosY: Float get() = bindWorld[13]
    val bindPosZ: Float get() = bindWorld[14]
}

class MeshPartData(
    val id: String,
    val displayName: String,
    val textureName: String,
    val diffuseRgb: FloatArray,
    val vertexCount: Int,
    val positions: FloatArray,
    val normals: FloatArray,
    val uvs: FloatArray,
    val boneIndices: IntArray,
    val boneWeights: FloatArray,
    val deltaSmile: FloatArray,
    val deltaOpen: FloatArray,
    val triangleIndices: IntArray,
    val wireframeIndices: IntArray
)

class CharacterModelData(
    val bones: List<BoneData>,
    val boneIndexByName: Map<String, Int>,
    val parts: List<MeshPartData>,
    val totalVertices: Int,
    val totalTriangles: Int
)

object GmaxModelLoader {

    fun loadFromAssets(context: Context, assetPath: String = "character/man_in_dhoti.gmax"): CharacterModelData {
        val rawBytes = context.assets.open(assetPath).use { input ->
            BufferedInputStream(input, 65536).readBytes()
        }
        val buf = ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN)

        val magic = ByteArray(5)
        buf.get(magic)
        val header = String(magic, Charsets.UTF_8)
        require(header == "GMAX1") { "Invalid model header: $header" }

        val numBones = buf.int
        val bones = ArrayList<BoneData>(numBones)
        val boneIndexByName = HashMap<String, Int>(numBones * 2)

        for (i in 0 until numBones) {
            val name = readString(buf)
            val parentIdx = buf.int
            val bindWorld = FloatArray(16)
            for (m in 0 until 16) {
                bindWorld[m] = buf.float
            }
            val invBindWorld = FloatArray(16)
            Matrix.invertM(invBindWorld, 0, bindWorld, 0)
            bones.add(BoneData(i, name, parentIdx, bindWorld, invBindWorld))
            boneIndexByName[name] = i
        }

        val numParts = buf.int
        val parts = ArrayList<MeshPartData>(numParts)
        var totalVerts = 0
        var totalTris = 0

        for (p in 0 until numParts) {
            val id = readString(buf)
            val displayName = readString(buf)
            val textureName = readString(buf)
            val diffRgb = floatArrayOf(buf.float, buf.float, buf.float)

            val vCount = buf.int
            val positions = FloatArray(vCount * 3)
            val normals = FloatArray(vCount * 3)
            val uvs = FloatArray(vCount * 2)
            val boneIndices = IntArray(vCount * 4)
            val boneWeights = FloatArray(vCount * 4)
            val deltaSmile = FloatArray(vCount * 3)
            val deltaOpen = FloatArray(vCount * 3)

            for (v in 0 until vCount) {
                val v3 = v * 3
                val v2 = v * 2
                val v4 = v * 4

                positions[v3] = buf.float
                positions[v3 + 1] = buf.float
                positions[v3 + 2] = buf.float

                normals[v3] = buf.float
                normals[v3 + 1] = buf.float
                normals[v3 + 2] = buf.float

                uvs[v2] = buf.float
                uvs[v2 + 1] = buf.float

                boneIndices[v4] = buf.get().toInt() and 0xFF
                boneIndices[v4 + 1] = buf.get().toInt() and 0xFF
                boneIndices[v4 + 2] = buf.get().toInt() and 0xFF
                boneIndices[v4 + 3] = buf.get().toInt() and 0xFF

                boneWeights[v4] = buf.float
                boneWeights[v4 + 1] = buf.float
                boneWeights[v4 + 2] = buf.float
                boneWeights[v4 + 3] = buf.float

                deltaSmile[v3] = buf.float
                deltaSmile[v3 + 1] = buf.float
                deltaSmile[v3 + 2] = buf.float

                deltaOpen[v3] = buf.float
                deltaOpen[v3 + 1] = buf.float
                deltaOpen[v3 + 2] = buf.float
            }

            val iCount = buf.int
            val triIndices = IntArray(iCount)
            for (k in 0 until iCount) {
                triIndices[k] = buf.int
            }

            val wireIndices = buildWireframeIndices(triIndices)

            totalVerts += vCount
            totalTris += iCount / 3

            parts.add(
                MeshPartData(
                    id = id,
                    displayName = displayName,
                    textureName = textureName,
                    diffuseRgb = diffRgb,
                    vertexCount = vCount,
                    positions = positions,
                    normals = normals,
                    uvs = uvs,
                    boneIndices = boneIndices,
                    boneWeights = boneWeights,
                    deltaSmile = deltaSmile,
                    deltaOpen = deltaOpen,
                    triangleIndices = triIndices,
                    wireframeIndices = wireIndices
                )
            )
        }

        return CharacterModelData(
            bones = bones,
            boneIndexByName = boneIndexByName,
            parts = parts,
            totalVertices = totalVerts,
            totalTriangles = totalTris
        )
    }

    private fun readString(buf: ByteBuffer): String {
        val len = buf.short.toInt() and 0xFFFF
        val bytes = ByteArray(len)
        buf.get(bytes)
        return String(bytes, Charsets.UTF_8)
    }

    private fun buildWireframeIndices(tris: IntArray): IntArray {
        val edgeSet = HashSet<Long>(tris.size)
        val out = IntArray(tris.size * 2)
        var count = 0
        var i = 0
        while (i + 2 < tris.size) {
            val a = tris[i]
            val b = tris[i + 1]
            val c = tris[i + 2]
            count = addEdge(a, b, edgeSet, out, count)
            count = addEdge(b, c, edgeSet, out, count)
            count = addEdge(c, a, edgeSet, out, count)
            i += 3
        }
        return out.copyOf(count)
    }

    private fun addEdge(a: Int, b: Int, seen: HashSet<Long>, out: IntArray, count: Int): Int {
        val minV = minOf(a, b).toLong()
        val maxV = maxOf(a, b).toLong()
        val key = (minV shl 32) or (maxV and 0xFFFFFFFFL)
        if (seen.add(key)) {
            out[count] = a
            out[count + 1] = b
            return count + 2
        }
        return count
    }
}
