package com.example.game.geometry

import android.opengl.GLES30
import com.example.game.math.Rgb
import com.example.game.math.Vec3
import com.example.game.math.hashFloat
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Holds compiled flat-shaded low-poly geometry uploaded to OpenGL ES 3.0 VAO/VBO.
 * Vertex layout: [px, py, pz, nx, ny, nz, r, g, b, a] (10 floats = 40 bytes per vertex).
 */
class GpuMesh(
    val vao: Int,
    val vbo: Int,
    val vertexCount: Int,
) {
    fun draw() {
        if (vertexCount <= 0) return
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, vertexCount)
    }

    fun release() {
        val vaos = intArrayOf(vao)
        val vbos = intArrayOf(vbo)
        GLES30.glDeleteVertexArrays(1, vaos, 0)
        GLES30.glDeleteBuffers(1, vbos, 0)
    }
}

/**
 * Procedural flat-shaded low-poly mesh builder.
 * Strictly avoids plain whole cubes: offers lathe profiles, tapered twisted prisms,
 * displaced icospheres/octahedra, curved horns/claws, organic moss-capped rock clusters,
 * and beveled multi-faceted blades.
 */
class LowPolyBuilder {
    private val data = ArrayList<Float>(4096)
    private var triSeed = 17

    val vertexCount: Int
        get() = data.size / 10

    fun addTri(
        a: Vec3,
        b: Vec3,
        c: Vec3,
        color: Rgb,
        alpha: Float = 1f,
        colorJitter: Float = 0.025f,
    ) {
        val n = (b - a).cross(c - a).normalized()
        val col = if (colorJitter > 0f) color.jitter(colorJitter, triSeed++) else color
        pushVertex(a, n, col, alpha)
        pushVertex(b, n, col, alpha)
        pushVertex(c, n, col, alpha)
    }

    fun addTriVertColors(
        a: Vec3, ca: Rgb,
        b: Vec3, cb: Rgb,
        c: Vec3, cc: Rgb,
        alpha: Float = 1f,
    ) {
        val n = (b - a).cross(c - a).normalized()
        pushVertex(a, n, ca, alpha)
        pushVertex(b, n, cb, alpha)
        pushVertex(c, n, cc, alpha)
    }

    fun addTriTopBlended(
        a: Vec3,
        b: Vec3,
        c: Vec3,
        baseColor: Rgb,
        topColor: Rgb,
        topThreshold: Float = 0.55f,
        colorJitter: Float = 0.03f,
    ) {
        val n = (b - a).cross(c - a).normalized()
        val col = if (n.y >= topThreshold) {
            val t = ((n.y - topThreshold) / (1f - topThreshold)).coerceIn(0f, 1f)
            baseColor.mix(topColor, 0.45f + t * 0.55f)
        } else {
            val shade = (0.78f + (n.y * 0.22f)).coerceIn(0.62f, 1.08f)
            baseColor.scale(shade)
        }
        val finalCol = if (colorJitter > 0f) col.jitter(colorJitter, triSeed++) else col
        pushVertex(a, n, finalCol, 1f)
        pushVertex(b, n, finalCol, 1f)
        pushVertex(c, n, finalCol, 1f)
    }

    fun addQuad(
        a: Vec3,
        b: Vec3,
        c: Vec3,
        d: Vec3,
        color: Rgb,
        alpha: Float = 1f,
        colorJitter: Float = 0.02f,
        flipDiag: Boolean = false,
    ) {
        if (flipDiag) {
            addTri(a, b, d, color, alpha, colorJitter)
            addTri(b, c, d, color, alpha, colorJitter)
        } else {
            addTri(a, b, c, color, alpha, colorJitter)
            addTri(a, c, d, color, alpha, colorJitter)
        }
    }

    private fun pushVertex(p: Vec3, n: Vec3, c: Rgb, a: Float) {
        data.add(p.x); data.add(p.y); data.add(p.z)
        data.add(n.x); data.add(n.y); data.add(n.z)
        data.add(c.r); data.add(c.g); data.add(c.b); data.add(a)
    }

    /**
     * Multi-ring sculpted lathe / loft surface along Y axis.
     * Supports elliptical cross-section (rx vs rz), twist, forward/side bend, and organic jitter.
     */
    fun addLathe(
        rings: List<LatheRing>,
        sides: Int,
        center: Vec3 = Vec3.ZERO,
        capBottom: Boolean = true,
        capTop: Boolean = true,
        colorJitter: Float = 0.03f,
        radialJitter: Float = 0f,
        seed: Int = 1,
    ) {
        if (rings.size < 2 || sides < 3) return
        val twoPi = (2.0 * PI).toFloat()
        val ringPts = Array(rings.size) { rIdx ->
            val ring = rings[rIdx]
            Array(sides) { sIdx ->
                val baseAngle = (sIdx.toFloat() / sides) * twoPi + ring.twist
                val j = if (radialJitter > 0f) {
                    1f + (hashFloat(seed * 73 + rIdx * 31 + sIdx * 17) - 0.5f) * 2f * radialJitter
                } else 1f
                val x = cos(baseAngle) * ring.rx * j + ring.offsetX + center.x
                val z = sin(baseAngle) * ring.rz * j + ring.offsetZ + center.z
                Vec3(x, ring.y + center.y, z)
            }
        }

        for (r in 0 until rings.size - 1) {
            val cMid = rings[r].color.mix(rings[r + 1].color, 0.5f)
            val flip = (r % 2 == 1)
            for (s in 0 until sides) {
                val ns = (s + 1) % sides
                val a = ringPts[r][s]
                val b = ringPts[r][ns]
                val c = ringPts[r + 1][ns]
                val d = ringPts[r + 1][s]
                // Wind outward CCW: right-hand rule for (b-a)x(c-a) pointing outward
                addQuad(a, d, c, b, cMid, 1f, colorJitter, flipDiag = flip)
            }
        }

        if (capBottom) {
            val r0 = rings.first()
            val c0 = Vec3(r0.offsetX + center.x, r0.y + center.y - r0.capBulge, r0.offsetZ + center.z)
            for (s in 0 until sides) {
                val ns = (s + 1) % sides
                addTri(c0, ringPts[0][s], ringPts[0][ns], r0.color.scale(0.84f), 1f, colorJitter)
            }
        }
        if (capTop) {
            val rl = rings.last()
            val cl = Vec3(rl.offsetX + center.x, rl.y + center.y + rl.capBulge, rl.offsetZ + center.z)
            val lastIdx = rings.size - 1
            for (s in 0 until sides) {
                val ns = (s + 1) % sides
                addTri(cl, ringPts[lastIdx][ns], ringPts[lastIdx][s], rl.color.scale(1.06f), 1f, colorJitter)
            }
        }
    }

    /**
     * Sweeps a faceted polygon ring along an arbitrary 3D spline of centers & radii.
     * Perfect for twisted branches, horns, claws, tails, curved limbs, and tree roots.
     */
    fun addTubeAlongPoints(
        points: List<Vec3>,
        radii: List<Float>,
        colors: List<Rgb>,
        sides: Int = 6,
        capStart: Boolean = true,
        capEnd: Boolean = true,
        radialJitter: Float = 0f,
        colorJitter: Float = 0.03f,
        seed: Int = 7,
    ) {
        if (points.size < 2) return
        val twoPi = (2.0 * PI).toFloat()
        val rings = Array(points.size) { i ->
            val prev = if (i > 0) points[i - 1] else points[i]
            val next = if (i < points.size - 1) points[i + 1] else points[i]
            val tangent = (next - prev).normalized()
            val ref = if (abs(tangent.y) < 0.92f) Vec3(0f, 1f, 0f) else Vec3(1f, 0f, 0f)
            val right = tangent.cross(ref).normalized()
            val forward = right.cross(tangent).normalized()
            val r = radii[i]
            Array(sides) { s ->
                val ang = (s.toFloat() / sides) * twoPi
                val j = if (radialJitter > 0f) {
                    1f + (hashFloat(seed * 97 + i * 29 + s * 13) - 0.5f) * 2f * radialJitter
                } else 1f
                points[i] + (right * cos(ang) + forward * sin(ang)) * (r * j)
            }
        }

        for (i in 0 until points.size - 1) {
            val col = colors[i].mix(colors[i + 1], 0.5f)
            for (s in 0 until sides) {
                val ns = (s + 1) % sides
                addQuad(rings[i][s], rings[i + 1][s], rings[i + 1][ns], rings[i][ns], col, 1f, colorJitter, flipDiag = (i + s) % 2 == 0)
            }
        }
        if (capStart) {
            val p0 = points[0]
            for (s in 0 until sides) {
                val ns = (s + 1) % sides
                addTri(p0, rings[0][s], rings[0][ns], colors[0].scale(0.85f), 1f, colorJitter)
            }
        }
        if (capEnd) {
            val last = points.size - 1
            val pl = points[last]
            val dir = (points[last] - points[last - 1]).normalized() * (radii[last] * 0.9f)
            val tip = pl + dir
            for (s in 0 until sides) {
                val ns = (s + 1) % sides
                addTri(tip, rings[last][ns], rings[last][s], colors[last].scale(1.05f), 1f, colorJitter)
            }
        }
    }

    /**
     * Subdivided icosahedron with seeded organic vertex displacement — produces gorgeous
     * faceted boulders, moss canopies, gnarled crowns, and skull forms (zero cubes!).
     */
    fun addDisplacedIcosphere(
        center: Vec3,
        rx: Float,
        ry: Float,
        rz: Float,
        subdivisions: Int,
        baseColor: Rgb,
        topColor: Rgb? = null,
        noiseAmount: Float = 0.18f,
        seed: Int = 11,
        flattenBottom: Float = 0f,
        colorJitter: Float = 0.04f,
    ) {
        val t = (1f + kotlin.math.sqrt(5f)) / 2f
        val baseVerts = mutableListOf(
            Vec3(-1f, t, 0f), Vec3(1f, t, 0f), Vec3(-1f, -t, 0f), Vec3(1f, -t, 0f),
            Vec3(0f, -1f, t), Vec3(0f, 1f, t), Vec3(0f, -1f, -t), Vec3(0f, 1f, -t),
            Vec3(t, 0f, -1f), Vec3(t, 0f, 1f), Vec3(-t, 0f, -1f), Vec3(-t, 0f, 1f),
        ).map { it.normalized() }.toMutableList()

        var tris = listOf(
            Triple(0, 11, 5), Triple(0, 5, 1), Triple(0, 1, 7), Triple(0, 7, 10), Triple(0, 10, 11),
            Triple(1, 5, 9), Triple(5, 11, 4), Triple(11, 10, 2), Triple(10, 7, 6), Triple(7, 1, 8),
            Triple(3, 9, 4), Triple(3, 4, 2), Triple(3, 2, 6), Triple(3, 6, 8), Triple(3, 8, 9),
            Triple(4, 9, 5), Triple(2, 4, 11), Triple(6, 2, 10), Triple(8, 6, 7), Triple(9, 8, 1),
        )

        repeat(subdivisions) {
            val midCache = HashMap<Long, Int>()
            fun midpoint(a: Int, b: Int): Int {
                val lo = minOf(a, b)
                val hi = maxOf(a, b)
                val key = (lo.toLong() shl 32) or hi.toLong()
                midCache[key]?.let { return it }
                val m = (baseVerts[a] + baseVerts[b]).normalized()
                val idx = baseVerts.size
                baseVerts.add(m)
                midCache[key] = idx
                return idx
            }
            val nextTris = ArrayList<Triple<Int, Int, Int>>(tris.size * 4)
            for ((a, b, c) in tris) {
                val ab = midpoint(a, b)
                val bc = midpoint(b, c)
                val ca = midpoint(c, a)
                nextTris.add(Triple(a, ab, ca))
                nextTris.add(Triple(b, bc, ab))
                nextTris.add(Triple(c, ca, bc))
                nextTris.add(Triple(ab, bc, ca))
            }
            tris = nextTris
        }

        val displaced = baseVerts.mapIndexed { idx, v ->
            val n1 = sin(v.x * 3.7f + seed * 1.13f) * cos(v.z * 4.1f - seed * 0.71f)
            val n2 = (hashFloat(seed * 131 + idx * 17) - 0.5f) * 2f
            val disp = 1f + (n1 * 0.6f + n2 * 0.4f) * noiseAmount
            var y = v.y * ry * disp
            if (flattenBottom > 0f && y < -ry * (1f - flattenBottom)) {
                y = -ry * (1f - flattenBottom) + (y + ry * (1f - flattenBottom)) * 0.25f
            }
            Vec3(v.x * rx * disp + center.x, y + center.y, v.z * rz * disp + center.z)
        }

        for ((a, b, c) in tris) {
            if (topColor != null) {
                addTriTopBlended(displaced[a], displaced[b], displaced[c], baseColor, topColor, 0.48f, colorJitter)
            } else {
                addTri(displaced[a], displaced[b], displaced[c], baseColor, 1f, colorJitter)
            }
        }
    }

    /**
     * Multi-tiered chamfered plate / bevel armor slab with tapered sides (never a raw cube).
     */
    fun addBeveledPlate(
        center: Vec3,
        widthBottom: Float,
        widthTop: Float,
        depthBottom: Float,
        depthTop: Float,
        height: Float,
        bevel: Float,
        color: Rgb,
        tiltZ: Float = 0f,
        tiltX: Float = 0f,
        tiltY: Float = 0f,
        colorJitter: Float = 0.025f,
    ) {
        val hw0 = widthBottom * 0.5f
        val hw1 = widthTop * 0.5f
        val hd0 = depthBottom * 0.5f
        val hd1 = depthTop * 0.5f
        val hh = height * 0.5f
        val b = bevel.coerceAtMost(minOf(hw0, hd0, hh) * 0.5f)

        fun xform(x: Float, y: Float, z: Float): Vec3 {
            val cz = cos(tiltZ); val sz = sin(tiltZ)
            val cx = cos(tiltX); val sx = sin(tiltX)
            val cy = cos(tiltY); val sy = sin(tiltY)
            val x1 = x * cz - y * sz
            val y1 = x * sz + y * cz
            val y2 = y1 * cx - z * sx
            val z2 = y1 * sx + z * cx
            val x3 = x1 * cy + z2 * sy
            val z3 = -x1 * sy + z2 * cy
            return Vec3(x3 + center.x, y2 + center.y, z3 + center.z)
        }

        val rings = listOf(
            // Bottom chamfer
            arrayOf(
                xform(-(hw0 - b), -hh, -(hd0 - b)),
                xform(hw0 - b, -hh, -(hd0 - b)),
                xform(hw0 - b, -hh, hd0 - b),
                xform(-(hw0 - b), -hh, hd0 - b),
            ),
            // Lower body
            arrayOf(
                xform(-hw0, -hh + b, -hd0),
                xform(hw0, -hh + b, -hd0),
                xform(hw0, -hh + b, hd0),
                xform(-hw0, -hh + b, hd0),
            ),
            // Upper body
            arrayOf(
                xform(-hw1, hh - b, -hd1),
                xform(hw1, hh - b, -hd1),
                xform(hw1, hh - b, hd1),
                xform(-hw1, hh - b, hd1),
            ),
            // Top chamfer
            arrayOf(
                xform(-(hw1 - b), hh, -(hd1 - b)),
                xform(hw1 - b, hh, -(hd1 - b)),
                xform(hw1 - b, hh, hd1 - b),
                xform(-(hw1 - b), hh, hd1 - b),
            ),
        )

        for (r in 0 until rings.size - 1) {
            val col = when (r) {
                0 -> color.scale(0.82f)
                1 -> color
                else -> color.scale(1.12f)
            }
            for (s in 0 until 4) {
                val ns = (s + 1) % 4
                addQuad(rings[r][s], rings[r + 1][s], rings[r + 1][ns], rings[r][ns], col, 1f, colorJitter)
            }
        }
        // Caps
        addQuad(rings[0][0], rings[0][1], rings[0][2], rings[0][3], color.scale(0.75f), 1f, colorJitter)
        addQuad(rings[3][0], rings[3][3], rings[3][2], rings[3][1], color.scale(1.15f), 1f, colorJitter)
    }

    /**
     * Tapered jagged evergreen canopy tier with star-like alternating peaks and drooping tips.
     */
    fun addPineFrondTier(
        centerY: Float,
        radiusOuter: Float,
        radiusInner: Float,
        height: Float,
        droop: Float,
        points: Int,
        colorTop: Rgb,
        colorUnder: Rgb,
        twist: Float = 0f,
        seed: Int = 5,
    ) {
        val total = points * 2
        val twoPi = (2.0 * PI).toFloat()
        val apex = Vec3(0f, centerY + height, 0f)
        val under = Vec3(0f, centerY + height * 0.25f, 0f)
        val rim = Array(total) { i ->
            val ang = (i.toFloat() / total) * twoPi + twist
            val isPeak = (i % 2 == 0)
            val jitter = 0.88f + hashFloat(seed * 41 + i * 19) * 0.26f
            val r = (if (isPeak) radiusOuter else radiusInner) * jitter
            val y = centerY + (if (isPeak) -droop else height * 0.14f) +
                (hashFloat(seed * 23 + i * 37) - 0.5f) * 0.16f
            Vec3(cos(ang) * r, y, sin(ang) * r)
        }

        for (i in 0 until total) {
            val ni = (i + 1) % total
            val cTop = if (i % 2 == 0) colorTop else colorTop.scale(0.88f)
            addTri(apex, rim[ni], rim[i], cTop, 1f, 0.035f)
            addTri(under, rim[i], rim[ni], colorUnder, 1f, 0.025f)
        }
    }

    /**
     * Uploads built triangles to an OpenGL ES 3.0 VAO + VBO. Must be called on the GL thread.
     */
    fun buildGpuMesh(): GpuMesh {
        val count = vertexCount
        val floatArray = FloatArray(data.size) { data[it] }
        val buffer: FloatBuffer = ByteBuffer
            .allocateDirect(floatArray.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(floatArray)
                position(0)
            }

        val vaos = IntArray(1)
        val vbos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(1, vbos, 0)

        val vao = vaos[0]
        val vbo = vbos[0]
        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, floatArray.size * 4, buffer, GLES30.GL_STATIC_DRAW)

        val stride = 10 * 4
        // location 0: position (3 floats)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        // location 1: normal (3 floats)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        // location 2: color (4 floats)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 4, GLES30.GL_FLOAT, false, stride, 6 * 4)

        GLES30.glBindVertexArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        return GpuMesh(vao, vbo, count)
    }

    /**
     * Quick helper to build a glowing faceted crystal/diamond/shard (used for runes, embers, eyes).
     */
    fun addDiamond(center: Vec3, r: Float, h: Float, color: Rgb, sides: Int = 5) {
        val twoPi = (2.0 * PI).toFloat()
        val top = Vec3(center.x, center.y + h * 0.6f, center.z)
        val bot = Vec3(center.x, center.y - h * 0.4f, center.z)
        val mid = Array(sides) { i ->
            val ang = (i.toFloat() / sides) * twoPi
            Vec3(center.x + cos(ang) * r, center.y, center.z + sin(ang) * r)
        }
        for (i in 0 until sides) {
            val ni = (i + 1) % sides
            addTri(top, mid[ni], mid[i], color.scale(1.1f), 1f, 0.02f)
            addTri(bot, mid[i], mid[ni], color.scale(0.85f), 1f, 0.02f)
        }
    }

    /**
     * Builds a flat horizontal annular sector (vision cone or stealth arc wedge).
     */
    fun addGroundArcSector(
        centerY: Float,
        innerRadius: Float,
        outerRadius: Float,
        halfAngleRad: Float,
        centerAngleRad: Float,
        segments: Int,
        colorInner: Rgb,
        colorOuter: Rgb,
        alphaInner: Float,
        alphaOuter: Float,
    ) {
        val step = (halfAngleRad * 2f) / segments
        for (i in 0 until segments) {
            val a0 = centerAngleRad - halfAngleRad + i * step
            val a1 = a0 + step
            val c0 = sin(a0); val z0 = cos(a0)
            val c1 = sin(a1); val z1 = cos(a1)
            val pIn0 = Vec3(c0 * innerRadius, centerY, z0 * innerRadius)
            val pIn1 = Vec3(c1 * innerRadius, centerY, z1 * innerRadius)
            val pOut0 = Vec3(c0 * outerRadius, centerY, z0 * outerRadius)
            val pOut1 = Vec3(c1 * outerRadius, centerY, z1 * outerRadius)
            val n = Vec3(0f, 1f, 0f)
            pushVertex(pIn0, n, colorInner, alphaInner)
            pushVertex(pOut0, n, colorOuter, alphaOuter)
            pushVertex(pOut1, n, colorOuter, alphaOuter)
            pushVertex(pIn0, n, colorInner, alphaInner)
            pushVertex(pOut1, n, colorOuter, alphaOuter)
            pushVertex(pIn1, n, colorInner, alphaInner)
        }
    }
}

data class LatheRing(
    val y: Float,
    val rx: Float,
    val rz: Float = rx,
    val color: Rgb,
    val offsetX: Float = 0f,
    val offsetZ: Float = 0f,
    val twist: Float = 0f,
    val capBulge: Float = 0f,
)

fun mergeLowPoly(vararg actions: LowPolyBuilder.() -> Unit): GpuMesh {
    val b = LowPolyBuilder()
    for (act in actions) b.act()
    return b.buildGpuMesh()
}
