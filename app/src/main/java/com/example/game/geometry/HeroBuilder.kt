package com.example.game.geometry

import com.example.game.math.Rgb
import com.example.game.math.Vec3
import kotlin.math.sin

/**
 * Full hierarchical articulated Berserker hero rig:
 * - Pelvis root -> Chest (real breathing expansion + counter-twist) -> Head
 * - 2-segment Left/Right Arms (Upper Arm -> Elbow -> Forearm + Gauntlet)
 * - 2-segment Left/Right Legs (Thigh -> Knee -> Shin + Sabaton Boot)
 * - 5-segment hinged physics cloth cape (flows, ripples, and reacts to movement/turning!)
 * - Diagonal back scabbard sheath + colossal Berserker Greatsword (sheathed on back in exploration,
 *   drawn dynamically in combat!)
 * Zero plain whole cubes anywhere.
 */
class HeroMeshes(
    val pelvis: GpuMesh,
    val chest: GpuMesh,
    val head: GpuMesh,
    val leftUpperArm: GpuMesh,
    val leftForearm: GpuMesh,
    val rightUpperArm: GpuMesh,
    val rightForearm: GpuMesh,
    val leftThigh: GpuMesh,
    val leftShin: GpuMesh,
    val rightThigh: GpuMesh,
    val rightShin: GpuMesh,
    val capeSegments: List<GpuMesh>,
    val scabbard: GpuMesh,
    val sword: GpuMesh,
) {
    fun release() {
        pelvis.release()
        chest.release()
        head.release()
        leftUpperArm.release()
        leftForearm.release()
        rightUpperArm.release()
        rightForearm.release()
        leftThigh.release()
        leftShin.release()
        rightThigh.release()
        rightShin.release()
        capeSegments.forEach { it.release() }
        scabbard.release()
        sword.release()
    }
}

object HeroBuilder {
    private val steelDark = Rgb.fromHex(0x2B3138)
    private val steelMid = Rgb.fromHex(0x4F5964)
    private val steelBright = Rgb.fromHex(0x9BAAB8)
    private val ironCharcoal = Rgb.fromHex(0x1E2227)
    private val leatherDark = Rgb.fromHex(0x3B271D)
    private val leatherWarm = Rgb.fromHex(0x61402B)
    private val cloakBase = Rgb.fromHex(0x521C1D)
    private val cloakMid = Rgb.fromHex(0x3A1415)
    private val cloakTrim = Rgb.fromHex(0x220B0C)
    private val skinTone = Rgb.fromHex(0xCCA082)
    private val skinShadow = Rgb.fromHex(0xA4775C)
    private val hairColor = Rgb.fromHex(0x1D202A)
    private val hairHighlight = Rgb.fromHex(0x363E52)
    private val hairShadow = Rgb.fromHex(0x12141B)
    private val amberAccent = Rgb.fromHex(0xF0B24C)
    private val brassDark = Rgb.fromHex(0x8C6B32)

    const val CAPE_SEGMENTS = 5

    fun build(): HeroMeshes {
        val pelvis = LowPolyBuilder().apply { buildPelvis() }.buildGpuMesh()
        val chest = LowPolyBuilder().apply { buildChest() }.buildGpuMesh()
        val head = LowPolyBuilder().apply { buildHead() }.buildGpuMesh()
        val leftUpperArm = LowPolyBuilder().apply { buildUpperArm(isRight = false) }.buildGpuMesh()
        val leftForearm = LowPolyBuilder().apply { buildForearm(isRight = false) }.buildGpuMesh()
        val rightUpperArm = LowPolyBuilder().apply { buildUpperArm(isRight = true) }.buildGpuMesh()
        val rightForearm = LowPolyBuilder().apply { buildForearm(isRight = true) }.buildGpuMesh()
        val leftThigh = LowPolyBuilder().apply { buildThigh(isRight = false) }.buildGpuMesh()
        val leftShin = LowPolyBuilder().apply { buildShin(isRight = false) }.buildGpuMesh()
        val rightThigh = LowPolyBuilder().apply { buildThigh(isRight = true) }.buildGpuMesh()
        val rightShin = LowPolyBuilder().apply { buildShin(isRight = true) }.buildGpuMesh()
        val capeSegs = (0 until CAPE_SEGMENTS).map { idx ->
            LowPolyBuilder().apply { buildCapeSegment(idx, CAPE_SEGMENTS) }.buildGpuMesh()
        }
        val scabbard = LowPolyBuilder().apply { buildBackScabbard() }.buildGpuMesh()
        val sword = LowPolyBuilder().apply { buildBerserkerGreatsword() }.buildGpuMesh()

        return HeroMeshes(
            pelvis = pelvis,
            chest = chest,
            head = head,
            leftUpperArm = leftUpperArm,
            leftForearm = leftForearm,
            rightUpperArm = rightUpperArm,
            rightForearm = rightForearm,
            leftThigh = leftThigh,
            leftShin = leftShin,
            rightThigh = rightThigh,
            rightShin = rightShin,
            capeSegments = capeSegs,
            scabbard = scabbard,
            sword = sword,
        )
    }

    /**
     * Local origin at hip/pelvis pivot (y = 0 in local space -> placed at world y = 0.90).
     */
    private fun LowPolyBuilder.buildPelvis() {
        addLathe(
            rings = listOf(
                LatheRing(-0.20f, 0.25f, 0.19f, leatherDark, capBulge = 0.02f),
                LatheRing(-0.06f, 0.22f, 0.165f, ironCharcoal),
                LatheRing(0.05f, 0.225f, 0.165f, leatherWarm), // Main waist belt
                LatheRing(0.11f, 0.21f, 0.155f, ironCharcoal, capBulge = 0.02f),
            ),
            sides = 8,
            colorJitter = 0.02f,
        )
        // Secondary diagonal hip utility belt
        addBeveledPlate(
            center = Vec3(0f, 0.045f, 0.17f),
            widthBottom = 0.11f, widthTop = 0.12f,
            depthBottom = 0.05f, depthTop = 0.05f,
            height = 0.085f, bevel = 0.014f,
            color = amberAccent,
        )
        // Side armor tassets & pouches
        for (side in listOf(-1f, 1f)) {
            addBeveledPlate(
                center = Vec3(side * 0.24f, -0.10f, 0.04f),
                widthBottom = 0.19f, widthTop = 0.14f,
                depthBottom = 0.045f, depthTop = 0.045f,
                height = 0.29f, bevel = 0.014f,
                color = steelDark,
                tiltZ = side * 0.24f,
                tiltX = 0.06f,
            )
            addBeveledPlate(
                center = Vec3(side * 0.26f, -0.05f, 0.05f),
                widthBottom = 0.09f, widthTop = 0.08f,
                depthBottom = 0.02f, depthTop = 0.02f,
                height = 0.06f, bevel = 0.008f,
                color = brassDark,
                tiltZ = side * 0.24f,
            )
            // Rear fauld
            addBeveledPlate(
                center = Vec3(side * 0.15f, -0.11f, -0.15f),
                widthBottom = 0.17f, widthTop = 0.14f,
                depthBottom = 0.04f, depthTop = 0.04f,
                height = 0.26f, bevel = 0.012f,
                color = leatherDark,
                tiltZ = side * 0.14f,
                tiltX = -0.16f,
            )
        }
        // Small iron hip pouch on hero's true LEFT belt (+X when facing +Z)
        addDisplacedIcosphere(
            center = Vec3(0.22f, 0.01f, 0.10f),
            rx = 0.065f, ry = 0.07f, rz = 0.055f,
            subdivisions = 1,
            baseColor = leatherWarm,
            noiseAmount = 0.12f,
            seed = 19,
        )
    }

    /**
     * Local origin at lower waist spine pivot (y = 0 -> placed at pelvis y = +0.10).
     * Scales gently with breathing cycle!
     */
    private fun LowPolyBuilder.buildChest() {
        addLathe(
            rings = listOf(
                LatheRing(0.0f, 0.20f, 0.145f, ironCharcoal, capBulge = 0.02f),
                LatheRing(0.14f, 0.25f, 0.175f, leatherDark),
                LatheRing(0.28f, 0.31f, 0.215f, steelDark),
                LatheRing(0.42f, 0.355f, 0.240f, steelMid),
                LatheRing(0.51f, 0.295f, 0.195f, steelDark),
                LatheRing(0.56f, 0.145f, 0.130f, ironCharcoal, capBulge = 0.02f),
            ),
            sides = 8,
            colorJitter = 0.022f,
        )

        // Sculpted layered steel cuirass front plates
        addBeveledPlate(
            center = Vec3(0f, 0.34f, 0.19f),
            widthBottom = 0.26f, widthTop = 0.45f,
            depthBottom = 0.09f, depthTop = 0.12f,
            height = 0.31f, bevel = 0.03f,
            color = steelMid, tiltX = -0.10f,
        )
        // Raised pectoral ridge & central sternum keel
        addBeveledPlate(
            center = Vec3(0f, 0.39f, 0.245f),
            widthBottom = 0.06f, widthTop = 0.11f,
            depthBottom = 0.045f, depthTop = 0.055f,
            height = 0.23f, bevel = 0.015f,
            color = steelBright.scale(0.84f), tiltX = -0.11f,
        )
        // Amber chest sigil diamond
        addDiamond(Vec3(0f, 0.42f, 0.27f), 0.032f, 0.055f, amberAccent, 4)

        // Gorget scarf collar hugging the neck
        addLathe(
            rings = listOf(
                LatheRing(0.49f, 0.27f, 0.22f, cloakMid),
                LatheRing(0.56f, 0.23f, 0.19f, cloakBase),
                LatheRing(0.61f, 0.19f, 0.165f, cloakTrim),
            ),
            sides = 7,
            capBottom = false,
            capTop = false,
        )

        // Layered Berserker Shoulder Pauldrons (curved multi-tier blades)
        for (side in listOf(-1f, 1f)) {
            addDisplacedIcosphere(
                center = Vec3(side * 0.38f, 0.46f, 0.0f),
                rx = 0.20f, ry = 0.145f, rz = 0.21f,
                subdivisions = 1,
                baseColor = steelDark,
                topColor = steelMid,
                noiseAmount = 0.08f,
                seed = if (side < 0) 21 else 29,
                flattenBottom = 0.45f,
            )
            addBeveledPlate(
                center = Vec3(side * 0.45f, 0.39f, 0.0f),
                widthBottom = 0.18f, widthTop = 0.13f,
                depthBottom = 0.26f, depthTop = 0.20f,
                height = 0.11f, bevel = 0.018f,
                color = steelBright.scale(0.76f),
                tiltZ = side * 0.56f,
            )
            addDiamond(Vec3(side * 0.29f, 0.50f, 0.17f), 0.028f, 0.048f, brassDark, 4)
        }

        // Cross-chest diagonal leather baldric strap supporting the back scabbard (RIGHT shoulder -X -> LEFT hip +X)
        addTubeAlongPoints(
            points = listOf(
                Vec3(-0.24f, 0.50f, 0.15f),
                Vec3(-0.02f, 0.28f, 0.26f),
                Vec3(0.22f, 0.02f, 0.19f),
                Vec3(0.21f, 0.00f, -0.17f),
                Vec3(-0.02f, 0.27f, -0.23f),
                Vec3(-0.24f, 0.50f, -0.13f),
            ),
            radii = listOf(0.036f, 0.038f, 0.034f, 0.034f, 0.038f, 0.036f),
            colors = List(6) { leatherWarm },
            sides = 5,
            capStart = false,
            capEnd = false,
        )
        // Brass clasp on the front baldric
        addBeveledPlate(
            center = Vec3(-0.11f, 0.39f, 0.25f),
            widthBottom = 0.075f, widthTop = 0.075f,
            depthBottom = 0.03f, depthTop = 0.03f,
            height = 0.065f, bevel = 0.01f,
            color = brassDark, tiltZ = -0.65f,
        )
    }

    /**
     * Adds a solid closed 4-sided tapered low-poly hair blade lock along [root] -> [mid] -> [tip],
     * with outward-verified triangle winding so back-face culling never removes a facet.
     */
    private fun LowPolyBuilder.addHairLock(
        root: Vec3,
        mid: Vec3,
        tip: Vec3,
        outDir: Vec3,
        halfWidth: Float,
        thickness: Float,
        baseColor: Rgb,
        tipColor: Rgb,
    ) {
        val out = outDir.normalized()
        val tang = (tip - root).let { if (it.lengthSq() > 1e-6f) it.normalized() else Vec3(0f, -1f, 0f) }
        val side = out.cross(tang).let { if (it.lengthSq() > 1e-6f) it.normalized() else Vec3(1f, 0f, 0f) }
        val normal = tang.cross(side).normalized()

        fun ring(center: Vec3, w: Float, t: Float): Array<Vec3> = arrayOf(
            center + side * (-w),
            center + normal * t,
            center + side * w,
            center + normal * (-t * 0.55f),
        )

        val r0 = ring(root, halfWidth, thickness)
        val r1 = ring(mid, halfWidth * 0.72f, thickness * 0.85f)
        val midCol = Rgb(
            (baseColor.r + tipColor.r) * 0.5f,
            (baseColor.g + tipColor.g) * 0.5f,
            (baseColor.b + tipColor.b) * 0.5f,
        )

        fun outwardTri(a: Vec3, b: Vec3, c: Vec3, refCenter: Vec3, col: Rgb) {
            val n = (b - a).cross(c - a)
            val fc = (a + b + c) * (1f / 3f)
            if (n.dot(fc - refCenter) >= 0f) {
                addTri(a, b, c, col, 1f, 0.01f)
            } else {
                addTri(a, c, b, col, 1f, 0.01f)
            }
        }

        fun outwardQuad(a: Vec3, b: Vec3, c: Vec3, d: Vec3, refCenter: Vec3, col: Rgb) {
            outwardTri(a, b, c, refCenter, col)
            outwardTri(a, c, d, refCenter, col)
        }

        val c01 = (root + mid) * 0.5f
        val c1t = (mid + tip) * 0.5f
        for (i in 0 until 4) {
            val ni = (i + 1) % 4
            val facetShade = when (i) {
                0, 1 -> tipColor
                else -> baseColor
            }
            outwardQuad(r0[i], r0[ni], r1[ni], r1[i], c01, if (i < 2) midCol else baseColor)
            outwardTri(r1[i], r1[ni], tip, c1t, facetShade)
        }
        // Cap root so base never looks hollow from underneath
        for (i in 0 until 4) {
            val ni = (i + 1) % 4
            outwardTri(r0[ni], r0[i], root, mid, hairShadow)
        }
    }

    /**
     * Local origin at neck base pivot (y = 0 -> placed at chest y = +0.56).
     */
    private fun LowPolyBuilder.buildHead() {
        // Neck column
        addLathe(
            rings = listOf(
                LatheRing(-0.02f, 0.105f, 0.10f, skinShadow),
                LatheRing(0.10f, 0.095f, 0.09f, skinTone),
            ),
            sides = 6,
        )
        // Chiseled Berserker head silhouette
        addLathe(
            rings = listOf(
                LatheRing(0.08f, 0.088f, 0.110f, skinShadow, offsetZ = 0.030f, capBulge = 0.02f),
                LatheRing(0.17f, 0.132f, 0.145f, skinTone, offsetZ = 0.012f),
                LatheRing(0.26f, 0.144f, 0.150f, skinTone),
                LatheRing(0.34f, 0.138f, 0.144f, hairColor, offsetZ = -0.006f),
                LatheRing(0.41f, 0.080f, 0.092f, hairColor, offsetZ = -0.012f, capBulge = 0.018f),
            ),
            sides = 8,
            colorJitter = 0.014f,
        )
        // Defined nose wedge
        addBeveledPlate(
            center = Vec3(0f, 0.218f, 0.152f),
            widthBottom = 0.032f, widthTop = 0.020f,
            depthBottom = 0.046f, depthTop = 0.026f,
            height = 0.072f, bevel = 0.007f,
            color = skinTone.scale(1.04f), tiltX = -0.18f,
        )
        // Two fierce angled eyebrows (replaces flat unibrow bar) + subtle amber eyes
        for (side in listOf(-1f, 1f)) {
            addBeveledPlate(
                center = Vec3(side * 0.056f, 0.278f, 0.138f),
                widthBottom = 0.058f, widthTop = 0.052f,
                depthBottom = 0.022f, depthTop = 0.020f,
                height = 0.016f, bevel = 0.004f,
                color = hairShadow,
                tiltZ = -side * 0.22f,
            )
            addDiamond(Vec3(side * 0.052f, 0.246f, 0.136f), 0.018f, 0.020f, Rgb.fromHex(0xFFD57D), 4)
        }

        // Smooth, crisp fitted hair cap (replaces lumpy noisy icosphere!)
        addLathe(
            rings = listOf(
                LatheRing(0.272f, 0.154f, 0.160f, hairShadow, offsetZ = -0.018f),
                LatheRing(0.325f, 0.162f, 0.168f, hairColor, offsetZ = -0.018f),
                LatheRing(0.382f, 0.146f, 0.152f, hairColor, offsetZ = -0.018f),
                LatheRing(0.425f, 0.095f, 0.104f, hairHighlight, offsetZ = -0.020f),
                LatheRing(0.448f, 0.032f, 0.036f, hairHighlight, offsetZ = -0.022f, capBulge = 0.008f),
            ),
            sides = 10,
            colorJitter = 0.012f,
        )

        // Back & nape layered hair skirt (covers the entire rear skull & neck cleanly from behind!)
        data class LockSpec(val root: Vec3, val mid: Vec3, val tip: Vec3, val out: Vec3, val w: Float, val t: Float, val lit: Boolean = false)
        val backLocks = listOf(
            LockSpec(Vec3(0.00f, 0.34f, -0.145f), Vec3(0.00f, 0.21f, -0.192f), Vec3(0.00f, 0.06f, -0.172f), Vec3(0f, 0.15f, -1f), 0.056f, 0.038f, lit = true),
            LockSpec(Vec3(-0.065f, 0.335f, -0.132f), Vec3(-0.082f, 0.21f, -0.180f), Vec3(-0.070f, 0.075f, -0.158f), Vec3(-0.42f, 0.15f, -0.90f), 0.054f, 0.036f),
            LockSpec(Vec3(0.065f, 0.335f, -0.132f), Vec3(0.082f, 0.21f, -0.180f), Vec3(0.070f, 0.075f, -0.158f), Vec3(0.42f, 0.15f, -0.90f), 0.054f, 0.036f),
            LockSpec(Vec3(-0.118f, 0.32f, -0.095f), Vec3(-0.142f, 0.205f, -0.138f), Vec3(-0.125f, 0.095f, -0.122f), Vec3(-0.76f, 0.12f, -0.64f), 0.050f, 0.034f, lit = true),
            LockSpec(Vec3(0.118f, 0.32f, -0.095f), Vec3(0.142f, 0.205f, -0.138f), Vec3(0.125f, 0.095f, -0.122f), Vec3(0.76f, 0.12f, -0.64f), 0.050f, 0.034f, lit = true),
            LockSpec(Vec3(-0.148f, 0.305f, -0.035f), Vec3(-0.165f, 0.205f, -0.062f), Vec3(-0.148f, 0.12f, -0.042f), Vec3(-0.95f, 0.10f, -0.30f), 0.044f, 0.030f),
            LockSpec(Vec3(0.148f, 0.305f, -0.035f), Vec3(0.165f, 0.205f, -0.062f), Vec3(0.148f, 0.12f, -0.042f), Vec3(0.95f, 0.10f, -0.30f), 0.044f, 0.030f),
        )
        for (l in backLocks) {
            addHairLock(
                root = l.root, mid = l.mid, tip = l.tip, outDir = l.out,
                halfWidth = l.w, thickness = l.t,
                baseColor = if (l.lit) hairColor else hairShadow,
                tipColor = if (l.lit) hairHighlight else hairColor,
            )
        }

        // Sleek swept-back crown crest tufts (tight heroic JRPG silhouette — zero floating tentacles!)
        val crownLocks = listOf(
            LockSpec(Vec3(0.00f, 0.42f, 0.06f), Vec3(0.00f, 0.468f, -0.06f), Vec3(0.00f, 0.39f, -0.20f), Vec3(0f, 0.85f, -0.52f), 0.052f, 0.038f, lit = true),
            LockSpec(Vec3(-0.072f, 0.405f, 0.04f), Vec3(-0.095f, 0.448f, -0.075f), Vec3(-0.090f, 0.365f, -0.195f), Vec3(-0.45f, 0.78f, -0.44f), 0.046f, 0.034f),
            LockSpec(Vec3(0.072f, 0.405f, 0.04f), Vec3(0.095f, 0.448f, -0.075f), Vec3(0.090f, 0.365f, -0.195f), Vec3(0.45f, 0.78f, -0.44f), 0.046f, 0.034f),
            LockSpec(Vec3(-0.115f, 0.375f, 0.00f), Vec3(-0.152f, 0.395f, -0.09f), Vec3(-0.155f, 0.31f, -0.185f), Vec3(-0.78f, 0.48f, -0.40f), 0.042f, 0.030f, lit = true),
            LockSpec(Vec3(0.115f, 0.375f, 0.00f), Vec3(0.152f, 0.395f, -0.09f), Vec3(0.155f, 0.31f, -0.185f), Vec3(0.78f, 0.48f, -0.40f), 0.042f, 0.030f, lit = true),
        )
        for (l in crownLocks) {
            addHairLock(
                root = l.root, mid = l.mid, tip = l.tip, outDir = l.out,
                halfWidth = l.w, thickness = l.t,
                baseColor = hairColor,
                tipColor = hairHighlight,
            )
        }

        // Temple sideburns framing the jawline smoothly on both sides
        for (side in listOf(-1f, 1f)) {
            addHairLock(
                root = Vec3(side * 0.145f, 0.305f, 0.032f),
                mid = Vec3(side * 0.156f, 0.225f, 0.056f),
                tip = Vec3(side * 0.132f, 0.148f, 0.068f),
                outDir = Vec3(side * 0.90f, 0.08f, 0.42f),
                halfWidth = 0.034f,
                thickness = 0.022f,
                baseColor = hairColor,
                tipColor = hairHighlight,
            )
        }

        // Asymmetrical windswept front bangs keeping both glowing amber eyes clear!
        val bangs = listOf(
            LockSpec(Vec3(-0.04f, 0.365f, 0.118f), Vec3(-0.09f, 0.320f, 0.146f), Vec3(-0.11f, 0.268f, 0.140f), Vec3(-0.45f, 0.25f, 0.86f), 0.038f, 0.022f, lit = true),
            LockSpec(Vec3(0.02f, 0.368f, 0.122f), Vec3(-0.01f, 0.316f, 0.156f), Vec3(-0.028f, 0.264f, 0.154f), Vec3(-0.12f, 0.25f, 0.96f), 0.034f, 0.020f, lit = true),
            LockSpec(Vec3(0.065f, 0.360f, 0.115f), Vec3(0.105f, 0.315f, 0.142f), Vec3(0.122f, 0.266f, 0.132f), Vec3(0.48f, 0.25f, 0.84f), 0.036f, 0.022f),
        )
        for (l in bangs) {
            addHairLock(
                root = l.root, mid = l.mid, tip = l.tip, outDir = l.out,
                halfWidth = l.w, thickness = l.t,
                baseColor = hairColor,
                tipColor = hairHighlight,
            )
        }
    }

    /**
     * Upper arm from shoulder socket (0,0,0) down to elbow joint (0, -0.31, 0).
     */
    private fun LowPolyBuilder.buildUpperArm(isRight: Boolean) {
        addLathe(
            rings = listOf(
                LatheRing(-0.31f, 0.078f, 0.078f, ironCharcoal, capBulge = 0.01f),
                LatheRing(-0.20f, 0.098f, 0.092f, leatherDark),
                LatheRing(-0.04f, 0.110f, 0.105f, steelDark, capBulge = 0.02f),
            ),
            sides = 7,
        )
        // Bicep iron band strap
        addLathe(
            rings = listOf(
                LatheRing(-0.22f, 0.102f, 0.098f, steelMid),
                LatheRing(-0.18f, 0.104f, 0.099f, steelMid),
            ),
            sides = 7,
            capBottom = false,
            capTop = false,
        )
        // Elbow couter guard spike (outer side: RIGHT=-X, LEFT=+X)
        addBeveledPlate(
            center = Vec3(if (isRight) -0.065f else 0.065f, -0.30f, -0.045f),
            widthBottom = 0.055f, widthTop = 0.045f,
            depthBottom = 0.07f, depthTop = 0.055f,
            height = 0.09f, bevel = 0.014f,
            color = steelBright.scale(0.78f),
            tiltX = -0.35f,
        )
    }

    /**
     * Forearm + gauntleted fist from elbow pivot (0,0,0) down to hand grip (0, -0.33, 0.02).
     */
    private fun LowPolyBuilder.buildForearm(isRight: Boolean) {
        val sx = if (isRight) -0.015f else 0.015f
        addLathe(
            rings = listOf(
                LatheRing(-0.29f, 0.068f, 0.068f, steelMid, offsetX = sx),
                LatheRing(-0.16f, 0.090f, 0.088f, steelDark, offsetX = sx * 0.6f),
                LatheRing(-0.02f, 0.082f, 0.082f, ironCharcoal, capBulge = 0.015f),
            ),
            sides = 6,
        )
        // Raised forearm vambrace ridge on true outer side (RIGHT=-X, LEFT=+X)
        addBeveledPlate(
            center = Vec3(if (isRight) -0.06f else 0.06f, -0.15f, 0.015f),
            widthBottom = 0.032f, widthTop = 0.042f,
            depthBottom = 0.09f, depthTop = 0.11f,
            height = 0.22f, bevel = 0.010f,
            color = steelBright.scale(0.72f),
        )
        // Sculpted gauntleted fist
        addDisplacedIcosphere(
            center = Vec3(sx, -0.34f, 0.02f),
            rx = 0.078f, ry = 0.072f, rz = 0.084f,
            subdivisions = 1,
            baseColor = ironCharcoal,
            topColor = steelMid,
            noiseAmount = 0.10f,
            seed = if (isRight) 33 else 41,
        )
    }

    /**
     * Thigh from hip pivot (0,0,0) down to knee pivot (0, -0.43, 0).
     */
    private fun LowPolyBuilder.buildThigh(isRight: Boolean) {
        val sx = if (isRight) -0.01f else 0.01f
        addLathe(
            rings = listOf(
                LatheRing(-0.43f, 0.098f, 0.098f, ironCharcoal, capBulge = 0.01f),
                LatheRing(-0.24f, 0.122f, 0.120f, leatherDark),
                LatheRing(-0.02f, 0.128f, 0.124f, ironCharcoal, capBulge = 0.02f),
            ),
            sides = 7,
        )
        // Sculpted knee poleyn armor cap
        addBeveledPlate(
            center = Vec3(sx, -0.42f, 0.092f),
            widthBottom = 0.095f, widthTop = 0.115f,
            depthBottom = 0.055f, depthTop = 0.06f,
            height = 0.125f, bevel = 0.016f,
            color = steelMid,
            tiltX = 0.12f,
        )
    }

    /**
     * Shin + sabaton boot from knee pivot (0,0,0) down to floor (0, -0.46, 0).
     */
    private fun LowPolyBuilder.buildShin(isRight: Boolean) {
        val sx = if (isRight) -0.01f else 0.01f
        addLathe(
            rings = listOf(
                LatheRing(-0.37f, 0.078f, 0.088f, steelDark),
                LatheRing(-0.20f, 0.098f, 0.104f, steelMid),
                LatheRing(-0.02f, 0.094f, 0.094f, steelDark, capBulge = 0.01f),
            ),
            sides = 7,
        )
        // Leather cuff band
        addLathe(
            rings = listOf(
                LatheRing(-0.08f, 0.105f, 0.106f, leatherWarm),
                LatheRing(-0.03f, 0.102f, 0.104f, leatherDark),
            ),
            sides = 7,
            capBottom = false,
            capTop = false,
        )
        // Tapered flanged sabaton boot
        addLathe(
            rings = listOf(
                LatheRing(-0.46f, 0.098f, 0.180f, ironCharcoal, offsetX = sx, offsetZ = 0.070f, capBulge = 0.01f),
                LatheRing(-0.39f, 0.086f, 0.140f, steelDark, offsetX = sx, offsetZ = 0.042f),
                LatheRing(-0.34f, 0.074f, 0.092f, steelMid, offsetX = sx, offsetZ = 0.010f),
            ),
            sides = 6,
            colorJitter = 0.02f,
        )
    }

    /**
     * One hinged cloth segment of the light flowing Berserker cape (local origin at top hinge y = 0,
     * length = 0.25f hanging down along -Y). Multiple segments chain together with spring wave physics!
     */
    private fun LowPolyBuilder.buildCapeSegment(idx: Int, total: Int) {
        val t0 = idx.toFloat() / total
        val t1 = (idx + 1).toFloat() / total
        val segLen = 0.26f
        val w0 = 0.30f + t0 * 0.24f
        val w1 = 0.30f + t1 * 0.24f
        val cols = 4
        val topPts = Array(cols) { c ->
            val u = (c.toFloat() / (cols - 1)) * 2f - 1f
            val curveZ = -kotlin.math.cos(u * 1.4f) * 0.045f
            Vec3(u * w0, 0f, curveZ)
        }
        val botPts = Array(cols) { c ->
            val u = (c.toFloat() / (cols - 1)) * 2f - 1f
            val curveZ = -kotlin.math.cos(u * 1.4f) * 0.055f - 0.018f
            val notchY = if (idx == total - 1 && (c == 1 || c == 2)) -0.10f else if (idx == total - 1 && (c == 0 || c == 3)) 0.03f else 0f
            Vec3(u * w1, -segLen + notchY, curveZ)
        }
        val colOuter = if (idx < 2) cloakBase else if (idx < 4) cloakMid else cloakTrim
        val colInner = cloakTrim.scale(0.85f)
        for (c in 0 until cols - 1) {
            // Outer back-facing crimson cloth (faces -Z)
            addQuad(topPts[c], botPts[c], botPts[c + 1], topPts[c + 1], colOuter, 1f, 0.025f, flipDiag = (idx + c) % 2 == 0)
            // Inner lining facing +Z so cape looks double-sided & substantial from every angle
            val off = Vec3(0f, 0f, 0.018f)
            addQuad(topPts[c] + off, topPts[c + 1] + off, botPts[c + 1] + off, botPts[c] + off, colInner, 1f, 0.02f, flipDiag = (idx + c) % 2 == 0)
        }
    }

    /**
     * Sculpted iron-and-leather scabbard sheath mounted diagonally across the hero's back!
     * Origin at mid-scabbard throat mouth; sheath descends along -Y toward left hip.
     */
    private fun LowPolyBuilder.buildBackScabbard() {
        val leatherBody = Rgb.fromHex(0x2D1F17)
        val ironBand = Rgb.fromHex(0x46505B)
        // Hollow beveled leather sheath housing the broad slab blade (extended cleanly to cover tip)
        addBeveledPlate(
            center = Vec3(0f, -0.88f, 0f),
            widthBottom = 0.25f, widthTop = 0.35f,
            depthBottom = 0.09f, depthTop = 0.115f,
            height = 1.76f, bevel = 0.025f,
            color = leatherBody,
        )
        // Iron throat mouth collar
        addBeveledPlate(
            center = Vec3(0f, -0.02f, 0f),
            widthBottom = 0.37f, widthTop = 0.39f,
            depthBottom = 0.13f, depthTop = 0.14f,
            height = 0.12f, bevel = 0.02f,
            color = ironBand,
        )
        // Two embossed steel binding rings + brass strap studs
        for (ry in listOf(-0.56f, -1.18f)) {
            addBeveledPlate(
                center = Vec3(0f, ry, 0f),
                widthBottom = 0.33f, widthTop = 0.34f,
                depthBottom = 0.12f, depthTop = 0.12f,
                height = 0.08f, bevel = 0.015f,
                color = ironBand,
            )
            addDiamond(Vec3(0f, ry, -0.068f), 0.032f, 0.048f, amberAccent, 4)
        }
        // Tapered metal chape tip cap at bottom
        addTubeAlongPoints(
            points = listOf(Vec3(0f, -1.72f, 0f), Vec3(0f, -2.02f, 0f)),
            radii = listOf(0.115f, 0.02f),
            colors = listOf(ironBand, steelBright),
            sides = 4,
        )
    }

    /**
     * Iconic colossal Berserker Greatsword ("Lâmina Negra").
     * Origin at grip center. Used BOTH inside the back scabbard (showing hilt + guard rising over shoulder!)
     * and drawn into the hero's hand during Grandia II-style combat!
     */
    private fun LowPolyBuilder.buildBerserkerGreatsword() {
        val coreIron = Rgb.fromHex(0x1D2127)
        val bladeEdge = Rgb.fromHex(0xA4B3C2)
        val fullerDark = Rgb.fromHex(0x12151A)
        val guardSteel = Rgb.fromHex(0x3E4650)

        // Octagonal pommel + amber rune core
        addDiamond(Vec3(0f, -0.35f, 0f), 0.078f, 0.125f, guardSteel, 6)
        addDiamond(Vec3(0f, -0.35f, 0f), 0.046f, 0.075f, amberAccent, 4)

        // Leather-ribbed two-handed grip
        addLathe(
            rings = listOf(
                LatheRing(-0.29f, 0.038f, 0.032f, leatherDark),
                LatheRing(-0.18f, 0.034f, 0.029f, leatherWarm),
                LatheRing(-0.08f, 0.040f, 0.033f, leatherDark),
                LatheRing(0.03f, 0.034f, 0.029f, leatherWarm),
                LatheRing(0.15f, 0.044f, 0.035f, leatherDark),
            ),
            sides = 6,
        )

        // Gothic spiked wing crossguard
        addBeveledPlate(
            center = Vec3(0f, 0.20f, 0f),
            widthBottom = 0.26f, widthTop = 0.44f,
            depthBottom = 0.095f, depthTop = 0.115f,
            height = 0.105f, bevel = 0.022f,
            color = guardSteel,
        )
        for (side in listOf(-1f, 1f)) {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(side * 0.17f, 0.20f, 0f),
                    Vec3(side * 0.27f, 0.23f, 0f),
                    Vec3(side * 0.33f, 0.31f, 0f),
                ),
                radii = listOf(0.044f, 0.032f, 0.008f),
                colors = listOf(guardSteel, steelBright, steelBright),
                sides = 4,
            )
        }
        addDiamond(Vec3(0f, 0.22f, 0.064f), 0.036f, 0.058f, amberAccent, 4)
        addDiamond(Vec3(0f, 0.22f, -0.064f), 0.036f, 0.058f, amberAccent, 4)

        data class BladeSlice(val y: Float, val halfW: Float, val halfT: Float, val edgeW: Float, val notchRight: Float = 0f)
        val slices = listOf(
            BladeSlice(0.25f, 0.135f, 0.044f, 0.038f),
            BladeSlice(0.44f, 0.178f, 0.044f, 0.046f),
            BladeSlice(0.84f, 0.170f, 0.040f, 0.045f),
            BladeSlice(1.14f, 0.162f, 0.037f, 0.042f, notchRight = 0.048f),
            BladeSlice(1.26f, 0.158f, 0.036f, 0.042f),
            BladeSlice(1.64f, 0.146f, 0.032f, 0.040f),
            BladeSlice(1.88f, 0.120f, 0.025f, 0.036f),
            BladeSlice(2.06f, 0.060f, 0.015f, 0.024f),
        )
        val tip = Vec3(0f, 2.24f, 0f)

        fun ringVerts(s: BladeSlice): Array<Vec3> {
            val wL = -s.halfW
            val wR = s.halfW - s.notchRight
            val innerL = wL + s.edgeW
            val innerR = wR - s.edgeW * 0.85f
            return arrayOf(
                Vec3(wL, s.y, 0f),
                Vec3(innerL, s.y, s.halfT),
                Vec3(0f, s.y, s.halfT * 0.62f),
                Vec3(innerR, s.y, s.halfT),
                Vec3(wR, s.y, 0f),
                Vec3(innerR, s.y, -s.halfT),
                Vec3(0f, s.y, -s.halfT * 0.62f),
                Vec3(innerL, s.y, -s.halfT),
            )
        }

        val rings = slices.map { ringVerts(it) }
        for (i in 0 until rings.size - 1) {
            val r0 = rings[i]
            val r1 = rings[i + 1]
            val facetColors = arrayOf(
                bladeEdge,
                coreIron,
                fullerDark,
                bladeEdge,
                bladeEdge.scale(0.88f),
                fullerDark,
                coreIron,
                bladeEdge.scale(0.92f),
            )
            for (k in 0 until 8) {
                val nk = (k + 1) % 8
                addQuad(r0[k], r0[nk], r1[nk], r1[k], facetColors[k], 1f, 0.015f)
            }
        }
        val topRing = rings.last()
        for (k in 0 until 8) {
            val nk = (k + 1) % 8
            val col = if (k == 0 || k == 3 || k == 4 || k == 7) bladeEdge.scale(1.06f) else coreIron
            addTri(topRing[k], topRing[nk], tip, col, 1f, 0.012f)
        }
    }
}
