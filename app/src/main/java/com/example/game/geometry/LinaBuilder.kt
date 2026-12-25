package com.example.game.geometry

import com.example.game.math.Rgb
import com.example.game.math.Vec3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hero-grade articulated procedural low-poly 3D rig for Lina:
 * - Pelvis root (hip sockets + solid inner shorts) + independent flowing pleated Skirt mesh
 * - Seamless anatomical Chest (sculpted waist & midriff -> cropped navy sailor bodice,
 *   curved suspenders, draped red/gold sailor collar, sculpted crimson bow, shoulder caps, neck)
 * - Anime-proportion Head (fitted layered navy-black hair cap + 16 solid tapered hair blades,
 *   sharp crimson front streak, flush sapphire-blue eyes, fierce brows, cheek bandages, smirk)
 * - 2-segment Left/Right Arms (Upper Arm -> Elbow -> Forearm + fingerless red/black gloves & fists)
 * - 2-segment Left/Right Legs (sculpted Thighs -> Knee -> contoured Calves -> rounded white high-top sneakers)
 * - Split articulated Giant Scissor Blade (upper blade + lower blade + panda-face pivot medallion)
 *   so the colossal bronze-gold blades physically snap OPEN & SHUT during attacks and materialize
 *   magically when entering combat (vanishing completely while exploring!).
 *
 * OpenGL local handedness matches HeroBuilder (+Z forward, +Y up, RIGHT = -X, LEFT = +X).
 * Leg ground contact: pelvis at world y = 0.86 -> hip offset -0.02 -> thigh -0.39 -> shin/sole -0.45 => y = 0.00!
 * Zero plain whole cubes anywhere.
 */
class LinaMeshes(
    val pelvis: GpuMesh,
    val skirtUpperPanels: Array<GpuMesh>,
    val skirtLowerPanels: Array<GpuMesh>,
    val chest: GpuMesh,
    val head: GpuMesh,
    val leftUpperArm: GpuMesh,
    val leftForearm: GpuMesh,
    val leftForearmWrist: GpuMesh,
    val leftGripHand: GpuMesh,
    val rightUpperArm: GpuMesh,
    val rightForearm: GpuMesh,
    val rightForearmWrist: GpuMesh,
    val rightGripHand: GpuMesh,
    val leftThigh: GpuMesh,
    val leftShin: GpuMesh,
    val rightThigh: GpuMesh,
    val rightShin: GpuMesh,
    val scissorPivot: GpuMesh,
    val scissorUpper: GpuMesh,
    val scissorLower: GpuMesh,
) {
    fun release() {
        pelvis.release()
        skirtUpperPanels.forEach { it.release() }
        skirtLowerPanels.forEach { it.release() }
        chest.release()
        head.release()
        leftUpperArm.release()
        leftForearm.release()
        leftForearmWrist.release()
        leftGripHand.release()
        rightUpperArm.release()
        rightForearm.release()
        rightForearmWrist.release()
        rightGripHand.release()
        leftThigh.release()
        leftShin.release()
        rightThigh.release()
        rightShin.release()
        scissorPivot.release()
        scissorUpper.release()
        scissorLower.release()
    }
}

object LinaBuilder {
    private val navyUniform = Rgb.fromHex(0x25304F)
    private val navyMid = Rgb.fromHex(0x1C243D)
    private val navyDark = Rgb.fromHex(0x12182B)
    private val navyHighlight = Rgb.fromHex(0x3D4C78)
    private val crimson = Rgb.fromHex(0xC92634)
    private val crimsonBright = Rgb.fromHex(0xF54250)
    private val crimsonDeep = Rgb.fromHex(0x881520)
    private val goldTrim = Rgb.fromHex(0xF4CD55)
    private val skin = Rgb.fromHex(0xF3CFB8)
    private val skinWarm = Rgb.fromHex(0xE8BC9F)
    private val skinShadow = Rgb.fromHex(0xCC9C80)
    private val hairBase = Rgb.fromHex(0x161B2A)
    private val hairMid = Rgb.fromHex(0x222B42)
    private val hairHighlight = Rgb.fromHex(0x354366)
    private val hairShadow = Rgb.fromHex(0x0D111C)
    private val eyeBlue = Rgb.fromHex(0x3E9FFF)
    private val eyeBlueBright = Rgb.fromHex(0x9CE0FF)
    private val eyeNavy = Rgb.fromHex(0x16397A)
    private val whiteClean = Rgb.fromHex(0xF4F6FB)
    private val shoeShadow = Rgb.fromHex(0xCDD4E2)
    private val soleGrey = Rgb.fromHex(0x6D7586)
    private val soleDark = Rgb.fromHex(0x414754)
    private val bandageWhite = Rgb.fromHex(0xFCFBF5)
    private val leatherBlack = Rgb.fromHex(0x1F232B)
    private val buckleSilver = Rgb.fromHex(0xBFCAD8)
    private val gloveRed = Rgb.fromHex(0xC42B36)
    private val gloveRedDark = Rgb.fromHex(0x8C1922)
    private val bronzeMain = Rgb.fromHex(0xA67E3B)
    private val bronzeDark = Rgb.fromHex(0x5E431A)
    private val bladeGold = Rgb.fromHex(0xE6BD5E)
    private val bladeEdge = Rgb.fromHex(0xFFF3BF)
    private val pandaBlack = Rgb.fromHex(0x141418)

    const val SKIRT_PANEL_COUNT = 8
    const val SKIRT_UPPER_LEN = 0.195f
    const val SKIRT_LOWER_LEN = 0.205f
    const val SKIRT_BELT_Y = 0.064f
    const val SKIRT_BELT_RX = 0.156f
    const val SKIRT_BELT_RZ = 0.124f

    fun build(): LinaMeshes = LinaMeshes(
        pelvis = LowPolyBuilder().apply { buildPelvisCore() }.buildGpuMesh(),
        skirtUpperPanels = Array(SKIRT_PANEL_COUNT) { idx ->
            LowPolyBuilder().apply { buildSkirtUpperPanel(idx) }.buildGpuMesh()
        },
        skirtLowerPanels = Array(SKIRT_PANEL_COUNT) { idx ->
            LowPolyBuilder().apply { buildSkirtLowerPanel(idx) }.buildGpuMesh()
        },
        chest = LowPolyBuilder().apply { buildSailorChest() }.buildGpuMesh(),
        head = LowPolyBuilder().apply { buildHead() }.buildGpuMesh(),
        leftUpperArm = LowPolyBuilder().apply { buildUpperArm(isRight = false) }.buildGpuMesh(),
        leftForearm = LowPolyBuilder().apply { buildForearm(isRight = false) }.buildGpuMesh(),
        leftForearmWrist = LowPolyBuilder().apply { buildForearmWristOnly(isRight = false) }.buildGpuMesh(),
        leftGripHand = LowPolyBuilder().apply { buildClosedGripHand(isRight = false) }.buildGpuMesh(),
        rightUpperArm = LowPolyBuilder().apply { buildUpperArm(isRight = true) }.buildGpuMesh(),
        rightForearm = LowPolyBuilder().apply { buildForearm(isRight = true) }.buildGpuMesh(),
        rightForearmWrist = LowPolyBuilder().apply { buildForearmWristOnly(isRight = true) }.buildGpuMesh(),
        rightGripHand = LowPolyBuilder().apply { buildClosedGripHand(isRight = true) }.buildGpuMesh(),
        leftThigh = LowPolyBuilder().apply { buildThigh(isRight = false) }.buildGpuMesh(),
        leftShin = LowPolyBuilder().apply { buildShinSneaker(isRight = false) }.buildGpuMesh(),
        rightThigh = LowPolyBuilder().apply { buildThigh(isRight = true) }.buildGpuMesh(),
        rightShin = LowPolyBuilder().apply { buildShinSneaker(isRight = true) }.buildGpuMesh(),
        scissorPivot = LowPolyBuilder().apply { buildScissorPivotMedallion() }.buildGpuMesh(),
        scissorUpper = LowPolyBuilder().apply { buildScissorHalf(isUpper = true) }.buildGpuMesh(),
        scissorLower = LowPolyBuilder().apply { buildScissorHalf(isUpper = false) }.buildGpuMesh(),
    )

    /**
     * Exact same outward-verified closed 4-sided low-poly hair blade lock used by HeroBuilder!
     * Eliminates lumpy icospheres and floating sausage tubes completely.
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
            center + normal * (-t * 0.52f),
        )

        val r0 = ring(root, halfWidth, thickness)
        val r1 = ring(mid, halfWidth * 0.78f, thickness * 0.85f)
        val midCol = baseColor.mix(tipColor, 0.5f)

        fun outwardTri(a: Vec3, b: Vec3, c: Vec3, refCenter: Vec3, col: Rgb) {
            val n = (b - a).cross(c - a)
            val fc = (a + b + c) * (1f / 3f)
            if (n.dot(fc - refCenter) >= 0f) {
                addTri(a, b, c, col, 1f, 0.008f)
            } else {
                addTri(a, c, b, col, 1f, 0.008f)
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
            outwardQuad(r0[i], r0[ni], r1[ni], r1[i], c01, if (i < 2) midCol else baseColor)
            outwardTri(r1[i], r1[ni], tip, c1t, if (i < 2) tipColor else baseColor)
        }
        for (i in 0 until 4) {
            val ni = (i + 1) % 4
            outwardTri(r0[ni], r0[i], root, mid, baseColor.scale(0.85f))
        }
    }

    /**
     * Local origin at hip/pelvis pivot (y = 0 -> placed at world y = 0.86f).
     * Houses solid fitted inner hip shorts + sleek waist belt + silver suspender clasps.
     */
    private fun LowPolyBuilder.buildPelvisCore() {
        addLathe(
            rings = listOf(
                LatheRing(-0.11f, 0.145f, 0.125f, navyDark, capBulge = -0.01f),
                LatheRing(-0.02f, 0.165f, 0.132f, navyDark),
                LatheRing(0.055f, 0.155f, 0.122f, leatherBlack), // Main waist belt
                LatheRing(0.095f, 0.146f, 0.114f, leatherBlack, capBulge = 0.01f),
            ),
            sides = 10,
            colorJitter = 0.014f,
        )
        // Center belt buckle + twin front suspender clips
        addBeveledPlate(Vec3(0f, 0.072f, 0.124f), 0.052f, 0.052f, 0.018f, 0.018f, 0.044f, 0.008f, buckleSilver)
        for (side in listOf(-1f, 1f)) {
            addBeveledPlate(Vec3(side * 0.072f, 0.088f, 0.118f), 0.028f, 0.026f, 0.016f, 0.016f, 0.040f, 0.006f, buckleSilver)
        }
    }

    /**
     * One articulated upper pleated skirt fabric panel in local belt-hinge space:
     * - Origin (0, 0, 0) sits flush on the waist belt ring.
     * - Local +Z points outward away from the hips, +X is tangential width, -Y hangs downward.
     * - Includes 4 crisp folded knife-pleat facets + double-sided dark inner lining + radial stagger
     *   so overlapping panels flow smoothly with zero cardboard stiffness, gaps, or Z-fighting!
     */
    private fun LowPolyBuilder.buildSkirtUpperPanel(panelIndex: Int) {
        val stagger = if (panelIndex % 2 == 0) 0.009f else -0.004f
        val cols = 4
        val wTop = 0.082f
        val wBot = 0.118f
        val len = SKIRT_UPPER_LEN
        val outerBase = if (panelIndex % 2 == 0) navyUniform else navyMid
        val outerLit = navyHighlight.mix(outerBase, 0.55f)
        val innerCol = navyDark.scale(0.84f)

        val topPts = Array(cols + 1) { c ->
            val u = c.toFloat() / cols
            val x = (u * 2f - 1f) * wTop
            val pleat = if (c % 2 == 0) 0.015f else -0.004f
            val curve = (1f - (u * 2f - 1f) * (u * 2f - 1f)) * 0.012f
            Vec3(x, 0.006f, stagger + pleat + curve)
        }
        val botPts = Array(cols + 1) { c ->
            val u = c.toFloat() / cols
            val x = (u * 2f - 1f) * wBot
            val pleat = if (c % 2 == 0) 0.026f else -0.007f
            val curve = (1f - (u * 2f - 1f) * (u * 2f - 1f)) * 0.018f
            Vec3(x, -len, stagger + pleat + curve + 0.014f)
        }
        val thickness = 0.010f
        for (c in 0 until cols) {
            val col = if (c % 2 == 0) outerLit else outerBase
            // Outer pleated cloth face
            addQuad(botPts[c], botPts[c + 1], topPts[c + 1], topPts[c], col, colorJitter = 0.012f)
            // Inner dark lining offset slightly inward so spinning kicks show thick layered fabric
            val iT0 = topPts[c] + Vec3(0f, 0f, -thickness)
            val iT1 = topPts[c + 1] + Vec3(0f, 0f, -thickness)
            val iB0 = botPts[c] + Vec3(0f, 0f, -thickness)
            val iB1 = botPts[c + 1] + Vec3(0f, 0f, -thickness)
            addQuad(iT0, iT1, iB1, iB0, innerCol, colorJitter = 0.008f)
        }
        // Closed bevelled side edges
        addQuad(topPts[0] + Vec3(0f, 0f, -thickness), botPts[0] + Vec3(0f, 0f, -thickness), botPts[0], topPts[0], navyDark)
        addQuad(botPts[cols], botPts[cols] + Vec3(0f, 0f, -thickness), topPts[cols] + Vec3(0f, 0f, -thickness), topPts[cols], navyDark)
    }

    /**
     * Articulated lower hem pleated panel hinged directly onto the bottom edge of its upper panel.
     * Bends with a phase-delayed cloth wave and carries crimson + gold duelist hem embroidery!
     */
    private fun LowPolyBuilder.buildSkirtLowerPanel(panelIndex: Int) {
        val stagger = if (panelIndex % 2 == 0) 0.009f else -0.004f
        val cols = 4
        val wTop = 0.118f
        val wBot = 0.156f
        val len = SKIRT_LOWER_LEN
        val trimY = -len * 0.72f
        val hemY = -len * 0.87f
        val outerBase = if (panelIndex % 2 == 0) navyUniform else navyMid
        val outerLit = navyHighlight.mix(outerBase, 0.48f)
        val innerCol = navyDark.scale(0.76f)
        val thickness = 0.010f

        fun rowPts(y: Float, halfW: Float, pleatPeak: Float, pleatVal: Float, arch: Float, zBias: Float): Array<Vec3> =
            Array(cols + 1) { c ->
                val u = c.toFloat() / cols
                val t = u * 2f - 1f
                val x = t * halfW
                val pleat = if (c % 2 == 0) pleatPeak else pleatVal
                val curve = (1f - t * t) * arch
                Vec3(x, y, stagger + pleat + curve + zBias)
            }

        val r0 = rowPts(0.010f, wTop, 0.026f, -0.007f, 0.018f, 0.014f)
        val r1 = rowPts(trimY, wTop + (wBot - wTop) * 0.72f, 0.036f, -0.010f, 0.024f, 0.024f)
        val r2 = rowPts(hemY, wTop + (wBot - wTop) * 0.87f, 0.039f, -0.011f, 0.026f, 0.026f)
        val r3 = rowPts(-len, wBot, 0.042f, -0.012f, 0.028f, 0.028f)

        val rows = arrayOf(r0, r1, r2, r3)
        val bandCols = arrayOf(outerLit, goldTrim, crimson)
        val bandAltCols = arrayOf(outerBase, bladeGold, crimsonDeep)

        for (b in 0 until 3) {
            val top = rows[b]
            val bot = rows[b + 1]
            for (c in 0 until cols) {
                val outerCol = if (c % 2 == 0) bandCols[b] else bandAltCols[b]
                addQuad(bot[c], bot[c + 1], top[c + 1], top[c], outerCol, colorJitter = 0.010f)
                val iT0 = top[c] + Vec3(0f, 0f, -thickness)
                val iT1 = top[c + 1] + Vec3(0f, 0f, -thickness)
                val iB0 = bot[c] + Vec3(0f, 0f, -thickness)
                val iB1 = bot[c + 1] + Vec3(0f, 0f, -thickness)
                addQuad(iT0, iT1, iB1, iB0, if (b == 2) crimsonDeep else innerCol, colorJitter = 0.008f)
            }
            addQuad(top[0] + Vec3(0f, 0f, -thickness), bot[0] + Vec3(0f, 0f, -thickness), bot[0], top[0], navyDark)
            addQuad(bot[cols], bot[cols] + Vec3(0f, 0f, -thickness), top[cols] + Vec3(0f, 0f, -thickness), top[cols], navyDark)
        }
        // Close bottom hem edge cleanly so underside looks solid
        for (c in 0 until cols) {
            addQuad(r3[c] + Vec3(0f, 0f, -thickness), r3[c + 1] + Vec3(0f, 0f, -thickness), r3[c + 1], r3[c], crimsonDeep)
        }
    }

    /**
     * Local origin at lower waist spine pivot (y = 0 -> placed at pelvis y = +0.06f).
     * Includes bare athletic midriff + curved suspenders + cropped sailor uniform bodice + collar + bow + shoulder caps + neck!
     */
    private fun LowPolyBuilder.buildSailorChest() {
        // Seamless bare midriff & waist curve rising into cropped sailor uniform
        addLathe(
            rings = listOf(
                LatheRing(-0.01f, 0.132f, 0.104f, skinShadow, capBulge = 0.01f),
                LatheRing(0.08f, 0.122f, 0.098f, skinWarm),
                LatheRing(0.16f, 0.138f, 0.112f, skin),
            ),
            sides = 10,
            colorJitter = 0.008f,
        )
        // Twin curved black suspender straps hugging the front midriff tightly
        for (side in listOf(-1f, 1f)) {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(side * 0.072f, 0.00f, 0.108f),
                    Vec3(side * 0.070f, 0.08f, 0.104f),
                    Vec3(side * 0.076f, 0.17f, 0.118f),
                ),
                radii = listOf(0.014f, 0.014f, 0.015f),
                colors = List(3) { leatherBlack },
                sides = 5,
            )
            // Rear suspender straps
            addTubeAlongPoints(
                points = listOf(
                    Vec3(side * 0.068f, 0.00f, -0.106f),
                    Vec3(side * 0.068f, 0.08f, -0.102f),
                    Vec3(side * 0.074f, 0.17f, -0.115f),
                ),
                radii = listOf(0.013f, 0.013f, 0.014f),
                colors = List(3) { leatherBlack },
                sides = 5,
            )
        }
        // Cropped dark navy sailor uniform bodice (12-sided crisp silhouette)
        addLathe(
            rings = listOf(
                LatheRing(0.145f, 0.148f, 0.122f, navyDark, capBulge = 0.01f),
                LatheRing(0.24f, 0.178f, 0.145f, navyUniform, offsetZ = 0.018f),
                LatheRing(0.35f, 0.194f, 0.148f, navyHighlight, offsetZ = 0.014f),
                LatheRing(0.45f, 0.198f, 0.132f, navyUniform, offsetZ = 0.0f),
                LatheRing(0.49f, 0.120f, 0.100f, navyDark, capBulge = 0.01f),
            ),
            sides = 12,
            colorJitter = 0.012f,
        )
        // Exposed front chest skin V-neck triangle under the bow
        addTri(
            Vec3(-0.075f, 0.455f, 0.124f),
            Vec3(0.075f, 0.455f, 0.124f),
            Vec3(0.0f, 0.30f, 0.158f),
            skin,
        )
        // Original fantasy wrapped crimson scarf collar + flowing rear tails (replaces school sailor collar & bow!)
        addLathe(
            rings = listOf(
                LatheRing(0.415f, 0.145f, 0.125f, crimsonDeep, offsetZ = 0.005f),
                LatheRing(0.455f, 0.132f, 0.118f, crimson, offsetZ = 0.010f),
                LatheRing(0.495f, 0.112f, 0.104f, crimsonBright, offsetZ = 0.008f, capBulge = 0.012f),
            ),
            sides = 10,
            colorJitter = 0.012f,
        )
        // Gold embroidered center trim & bronze chest buckle clasp
        addBeveledPlate(Vec3(0f, 0.285f, 0.156f), 0.044f, 0.056f, 0.018f, 0.018f, 0.20f, 0.005f, goldTrim)
        addDiamond(Vec3(0f, 0.34f, 0.168f), r = 0.026f, h = 0.022f, color = bladeGold, sides = 6)
        // Flowing layered crimson scarf tails swept dynamically off her back
        for (side in listOf(-1f, 1f)) {
            addBeveledPlate(
                center = Vec3(side * 0.068f, 0.33f, -0.158f),
                widthBottom = 0.052f, widthTop = 0.068f,
                depthBottom = 0.016f, depthTop = 0.020f,
                height = 0.24f, bevel = 0.006f,
                color = if (side > 0) crimson else crimsonBright,
                tiltX = -0.26f, tiltZ = side * 0.22f,
            )
            // Gold jacket hem piping across front ribs
            addTubeAlongPoints(
                points = listOf(
                    Vec3(side * 0.142f, 0.16f, 0.095f),
                    Vec3(side * 0.092f, 0.24f, 0.145f),
                    Vec3(side * 0.036f, 0.38f, 0.152f),
                ),
                radii = listOf(0.011f, 0.012f, 0.011f),
                colors = List(3) { goldTrim },
                sides = 5,
            )
        }
        // Asymmetric sculpted bronze-leather duelist shoulder pauldron on RIGHT (-X) shoulder!
        addBeveledPlate(
            center = Vec3(-0.215f, 0.468f, 0.004f),
            widthBottom = 0.118f, widthTop = 0.088f,
            depthBottom = 0.132f, depthTop = 0.104f,
            height = 0.052f, bevel = 0.014f,
            color = bronzeMain, tiltZ = 0.34f,
        )
        addBeveledPlate(
            center = Vec3(-0.232f, 0.458f, 0.004f),
            widthBottom = 0.104f, widthTop = 0.080f,
            depthBottom = 0.114f, depthTop = 0.092f,
            height = 0.018f, bevel = 0.005f,
            color = goldTrim, tiltZ = 0.34f,
        )
        // Rounded navy deltoid shoulder socket caps so arms NEVER detach!
        for (side in listOf(-1f, 1f)) {
            addDisplacedIcosphere(
                center = Vec3(side * 0.21f, 0.435f, 0.0f),
                rx = 0.075f, ry = 0.072f, rz = 0.076f,
                subdivisions = 1,
                baseColor = navyUniform,
                topColor = navyHighlight,
                noiseAmount = 0.04f,
                seed = if (side < 0) 51 else 67,
            )
        }
        // Slender tapered neck column
        addLathe(
            rings = listOf(
                LatheRing(0.455f, 0.064f, 0.060f, skinShadow),
                LatheRing(0.55f, 0.056f, 0.054f, skin),
            ),
            sides = 8,
            colorJitter = 0.008f,
        )
    }

    /**
     * Local origin at neck base pivot (y = 0 -> placed at chest y = +0.52f).
     * Clean anime-proportion head matching HeroBuilder quality:
     * - Smooth fitted navy-black hair cap (ZERO lumpy icosphere!)
     * - 16 outward-verified 4-sided tapered hair blades + signature sharp crimson streak!
     * - Flush sapphire blue eyes, dark angled lashes, fierce brows, cheek bandages, confident smirk!
     */
    private fun LowPolyBuilder.buildHead() {
        // Sculpted anime face & jawline (10-sided smooth lathe)
        addLathe(
            rings = listOf(
                LatheRing(0.01f, 0.072f, 0.088f, skinShadow, offsetZ = 0.028f, capBulge = 0.015f),
                LatheRing(0.09f, 0.125f, 0.134f, skin, offsetZ = 0.012f),
                LatheRing(0.19f, 0.144f, 0.146f, skin),
                LatheRing(0.28f, 0.138f, 0.140f, hairBase, offsetZ = -0.005f),
                LatheRing(0.36f, 0.082f, 0.094f, hairBase, offsetZ = -0.012f, capBulge = 0.016f),
            ),
            sides = 10,
            colorJitter = 0.010f,
        )
        // Subtle cute nose tip wedge
        addBeveledPlate(
            center = Vec3(0f, 0.145f, 0.145f),
            widthBottom = 0.020f, widthTop = 0.012f,
            depthBottom = 0.028f, depthTop = 0.016f,
            height = 0.042f, bevel = 0.004f,
            color = skinWarm, tiltX = -0.22f,
        )
        // Flush sapphire-blue anime eyes + upper dark lash arches + bright glints + confident eyebrows
        for (side in listOf(-1f, 1f)) {
            // Sclera slightly recessed/flush on face surface (never bulging bricks!)
            addBeveledPlate(
                center = Vec3(side * 0.056f, 0.172f, 0.131f),
                widthBottom = 0.046f, widthTop = 0.052f,
                depthBottom = 0.010f, depthTop = 0.010f,
                height = 0.036f, bevel = 0.003f,
                color = whiteClean, tiltZ = -side * 0.08f, tiltY = side * 0.22f,
            )
            // Deep navy upper iris + bright azure lower iris
            addBeveledPlate(
                center = Vec3(side * 0.055f, 0.170f, 0.135f),
                widthBottom = 0.028f, widthTop = 0.030f,
                depthBottom = 0.008f, depthTop = 0.008f,
                height = 0.032f, bevel = 0.002f,
                color = eyeBlue, tiltY = side * 0.22f,
            )
            addDiamond(Vec3(side * 0.055f, 0.176f, 0.139f), r = 0.011f, h = 0.012f, color = eyeNavy, sides = 4)
            addDiamond(Vec3(side * 0.062f, 0.181f, 0.141f), r = 0.006f, h = 0.007f, color = eyeBlueBright, sides = 4)
            // Sleek upper eyelash curve
            addBeveledPlate(
                center = Vec3(side * 0.056f, 0.193f, 0.137f),
                widthBottom = 0.054f, widthTop = 0.056f,
                depthBottom = 0.010f, depthTop = 0.010f,
                height = 0.011f, bevel = 0.002f,
                color = hairShadow, tiltZ = -side * 0.12f, tiltY = side * 0.22f,
            )
            // Fierce confident eyebrow
            addBeveledPlate(
                center = Vec3(side * 0.056f, 0.218f, 0.134f),
                widthBottom = 0.050f, widthTop = 0.046f,
                depthBottom = 0.010f, depthTop = 0.009f,
                height = 0.010f, bevel = 0.002f,
                color = hairShadow, tiltZ = -side * 0.24f, tiltY = side * 0.20f,
            )
        }
        // Subtle bright fierce grin line flush on face
        addBeveledPlate(Vec3(0f, 0.084f, 0.133f), 0.040f, 0.046f, 0.008f, 0.008f, 0.012f, 0.002f, whiteClean)

        // Smooth fitted layered navy-black bob hair cap (EXACT HeroBuilder method — ZERO lumpy sphere!)
        addLathe(
            rings = listOf(
                LatheRing(0.20f, 0.156f, 0.158f, hairShadow, offsetZ = -0.022f),
                LatheRing(0.26f, 0.168f, 0.172f, hairBase, offsetZ = -0.022f),
                LatheRing(0.325f, 0.158f, 0.164f, hairMid, offsetZ = -0.022f),
                LatheRing(0.378f, 0.112f, 0.120f, hairHighlight, offsetZ = -0.024f),
                LatheRing(0.405f, 0.042f, 0.046f, hairHighlight, offsetZ = -0.025f, capBulge = 0.008f),
            ),
            sides = 12,
            colorJitter = 0.010f,
        )

        data class LockSpec(val root: Vec3, val mid: Vec3, val tip: Vec3, val out: Vec3, val w: Float, val t: Float, val lit: Boolean = false)

        // Sweeping choppy bob back & nape flared locks (faithful silhouette from behind!)
        val backLocks = listOf(
            LockSpec(Vec3(0.00f, 0.30f, -0.155f), Vec3(0.00f, 0.15f, -0.208f), Vec3(0.00f, -0.02f, -0.235f), Vec3(0f, 0.12f, -1f), 0.062f, 0.040f, lit = true),
            LockSpec(Vec3(-0.068f, 0.295f, -0.145f), Vec3(-0.095f, 0.145f, -0.195f), Vec3(-0.115f, -0.01f, -0.220f), Vec3(-0.42f, 0.12f, -0.90f), 0.058f, 0.036f),
            LockSpec(Vec3(0.068f, 0.295f, -0.145f), Vec3(0.095f, 0.145f, -0.195f), Vec3(0.115f, -0.01f, -0.220f), Vec3(0.42f, 0.12f, -0.90f), 0.058f, 0.036f),
            LockSpec(Vec3(-0.128f, 0.285f, -0.102f), Vec3(-0.172f, 0.14f, -0.135f), Vec3(-0.215f, 0.01f, -0.145f), Vec3(-0.78f, 0.10f, -0.62f), 0.054f, 0.034f, lit = true),
            LockSpec(Vec3(0.128f, 0.285f, -0.102f), Vec3(0.172f, 0.14f, -0.135f), Vec3(0.215f, 0.01f, -0.145f), Vec3(0.78f, 0.10f, -0.62f), 0.054f, 0.034f, lit = true),
            LockSpec(Vec3(-0.158f, 0.265f, -0.030f), Vec3(-0.205f, 0.135f, -0.035f), Vec3(-0.238f, 0.04f, -0.015f), Vec3(-0.96f, 0.08f, -0.24f), 0.046f, 0.030f, lit = true),
            LockSpec(Vec3(0.158f, 0.265f, -0.030f), Vec3(0.205f, 0.135f, -0.035f), Vec3(0.238f, 0.04f, -0.015f), Vec3(0.96f, 0.08f, -0.24f), 0.046f, 0.030f, lit = true),
        )
        for (l in backLocks) {
            addHairLock(
                root = l.root, mid = l.mid, tip = l.tip, outDir = l.out,
                halfWidth = l.w, thickness = l.t,
                baseColor = if (l.lit) hairBase else hairShadow,
                tipColor = if (l.lit) hairHighlight else hairMid,
            )
        }

        // Cheek-framing bob locks curving forward
        for (side in listOf(-1f, 1f)) {
            addHairLock(
                root = Vec3(side * 0.148f, 0.275f, 0.042f),
                mid = Vec3(side * 0.172f, 0.165f, 0.072f),
                tip = Vec3(side * 0.146f, 0.055f, 0.098f),
                outDir = Vec3(side * 0.88f, 0.06f, 0.48f),
                halfWidth = 0.040f, thickness = 0.024f,
                baseColor = hairBase, tipColor = hairHighlight,
            )
        }

        // Choppy crown lift tufts
        val crownLocks = listOf(
            LockSpec(Vec3(0.00f, 0.38f, 0.04f), Vec3(-0.01f, 0.422f, -0.07f), Vec3(-0.02f, 0.355f, -0.18f), Vec3(0f, 0.85f, -0.52f), 0.050f, 0.032f, lit = true),
            LockSpec(Vec3(-0.08f, 0.36f, 0.02f), Vec3(-0.12f, 0.382f, -0.08f), Vec3(-0.145f, 0.305f, -0.17f), Vec3(-0.55f, 0.72f, -0.42f), 0.044f, 0.028f),
            LockSpec(Vec3(0.08f, 0.36f, 0.02f), Vec3(0.12f, 0.382f, -0.08f), Vec3(0.145f, 0.305f, -0.17f), Vec3(0.55f, 0.72f, -0.42f), 0.044f, 0.028f),
        )
        for (l in crownLocks) {
            addHairLock(
                root = l.root, mid = l.mid, tip = l.tip, outDir = l.out,
                halfWidth = l.w, thickness = l.t,
                baseColor = hairMid, tipColor = hairHighlight,
            )
        }

        // Wispy dark navy front bangs keeping both sapphire eyes clear
        val bangs = listOf(
            LockSpec(Vec3(-0.07f, 0.315f, 0.112f), Vec3(-0.115f, 0.258f, 0.145f), Vec3(-0.130f, 0.205f, 0.142f), Vec3(-0.55f, 0.22f, 0.82f), 0.038f, 0.022f),
            LockSpec(Vec3(0.00f, 0.320f, 0.118f), Vec3(-0.015f, 0.255f, 0.154f), Vec3(-0.028f, 0.205f, 0.152f), Vec3(-0.12f, 0.22f, 0.96f), 0.034f, 0.020f, lit = true),
            LockSpec(Vec3(0.068f, 0.315f, 0.112f), Vec3(0.110f, 0.255f, 0.144f), Vec3(0.125f, 0.200f, 0.138f), Vec3(0.52f, 0.22f, 0.82f), 0.038f, 0.022f),
        )
        for (l in bangs) {
            addHairLock(
                root = l.root, mid = l.mid, tip = l.tip, outDir = l.out,
                halfWidth = l.w, thickness = l.t,
                baseColor = hairBase, tipColor = hairHighlight,
            )
        }

        // Original swept high midnight-indigo ponytail + golden hair clasps (distinct original silhouette!)
        addDiamond(Vec3(0f, 0.365f, -0.150f), r = 0.048f, h = 0.036f, color = goldTrim, sides = 8)
        val ponytailLocks = listOf(
            LockSpec(Vec3(0.00f, 0.36f, -0.16f), Vec3(0.00f, 0.44f, -0.29f), Vec3(0.00f, 0.28f, -0.44f), Vec3(0f, 0.55f, -0.84f), 0.068f, 0.046f, lit = true),
            LockSpec(Vec3(-0.042f, 0.355f, -0.16f), Vec3(-0.085f, 0.41f, -0.27f), Vec3(-0.11f, 0.25f, -0.40f), Vec3(-0.42f, 0.42f, -0.80f), 0.052f, 0.034f),
            LockSpec(Vec3(0.042f, 0.355f, -0.16f), Vec3(0.085f, 0.41f, -0.27f), Vec3(0.11f, 0.25f, -0.40f), Vec3(0.42f, 0.42f, -0.80f), 0.052f, 0.034f),
        )
        for (l in ponytailLocks) {
            addHairLock(
                root = l.root, mid = l.mid, tip = l.tip, outDir = l.out,
                halfWidth = l.w, thickness = l.t,
                baseColor = if (l.lit) hairMid else hairBase,
                tipColor = hairHighlight,
            )
        }
        // Small golden temple hairpin clasp on left side
        addBeveledPlate(Vec3(0.106f, 0.282f, 0.106f), 0.034f, 0.024f, 0.014f, 0.012f, 0.014f, 0.003f, goldTrim, tiltZ = -0.35f, tiltY = 0.55f)
        // Subtle swept slate-blue accent front lock
        addHairLock(
            root = Vec3(0.032f, 0.325f, 0.116f),
            mid = Vec3(0.095f, 0.245f, 0.165f),
            tip = Vec3(0.148f, 0.158f, 0.158f),
            outDir = Vec3(0.45f, 0.18f, 0.88f),
            halfWidth = 0.032f, thickness = 0.020f,
            baseColor = hairMid, tipColor = hairHighlight,
        )
    }

    /**
     * Upper arm from shoulder socket (0,0,0) down to elbow joint (0, -0.27, 0).
     * Sailor sleeve with crimson & gold cuff bands transitioning smoothly to skin!
     */
    private fun LowPolyBuilder.buildUpperArm(isRight: Boolean) {
        val sleeve = if (isRight) navyUniform else navyMid
        addLathe(
            rings = listOf(
                LatheRing(-0.27f, 0.044f, 0.044f, skinWarm, capBulge = 0.01f),
                LatheRing(-0.20f, 0.050f, 0.050f, skin),
                LatheRing(-0.18f, 0.062f, 0.062f, navyDark), // Rolled sleeve cuff edge
                LatheRing(-0.10f, 0.064f, 0.064f, sleeve),
                LatheRing(-0.02f, 0.068f, 0.068f, sleeve, capBulge = 0.016f),
            ),
            sides = 8,
            colorJitter = 0.012f,
        )
        // Red & gold sailor sleeve trim stripes
        addLathe(
            rings = listOf(
                LatheRing(-0.172f, 0.065f, 0.065f, crimsonBright),
                LatheRing(-0.156f, 0.066f, 0.066f, crimsonBright),
            ),
            sides = 8, capBottom = false, capTop = false,
        )
        addLathe(
            rings = listOf(
                LatheRing(-0.145f, 0.066f, 0.066f, goldTrim),
                LatheRing(-0.132f, 0.066f, 0.066f, goldTrim),
            ),
            sides = 8, capBottom = false, capTop = false,
        )
    }

    /**
     * Forearm + fingerless combat glove + rounded fist from elbow pivot (0,0,0) to hand grip (0, -0.28, 0.015).
     * Faithful to reference image: RIGHT (-X) glove is crimson-red, LEFT (+X) glove is matte black!
     */
    private fun LowPolyBuilder.buildForearm(isRight: Boolean) {
        val gloveMain = if (isRight) gloveRed else leatherBlack
        val gloveShade = if (isRight) gloveRedDark else navyDark
        val sx = if (isRight) -0.008f else 0.008f
        addLathe(
            rings = listOf(
                LatheRing(-0.24f, 0.042f, 0.039f, gloveShade, offsetX = sx),
                LatheRing(-0.16f, 0.046f, 0.043f, gloveMain, offsetX = sx * 0.5f),
                LatheRing(-0.135f, 0.044f, 0.042f, skin),
                LatheRing(-0.02f, 0.045f, 0.044f, skinWarm, capBulge = 0.01f),
            ),
            sides = 8,
            colorJitter = 0.010f,
        )
        // Silver wrist strap buckle
        addLathe(
            rings = listOf(
                LatheRing(-0.165f, 0.048f, 0.046f, buckleSilver),
                LatheRing(-0.150f, 0.048f, 0.046f, buckleSilver),
            ),
            sides = 8, capBottom = false, capTop = false,
        )
        // Sculpted fingerless glove fist
        addDisplacedIcosphere(
            center = Vec3(sx, -0.278f, 0.015f),
            rx = 0.052f, ry = 0.048f, rz = 0.058f,
            subdivisions = 1,
            baseColor = gloveMain,
            topColor = skin,
            noiseAmount = 0.07f,
            seed = if (isRight) 73 else 89,
        )
    }

    /**
     * Forearm ending at a rounded gloved wrist sphere so the closed grip hand locks
     * seamlessly onto the scissor handle shaft with zero gap or clipping.
     */
    private fun LowPolyBuilder.buildForearmWristOnly(isRight: Boolean) {
        val gloveMain = if (isRight) gloveRed else leatherBlack
        val gloveShade = if (isRight) gloveRedDark else navyDark
        val sx = if (isRight) -0.006f else 0.006f
        addLathe(
            rings = listOf(
                LatheRing(-0.245f, 0.042f, 0.040f, gloveShade, offsetX = sx),
                LatheRing(-0.16f, 0.046f, 0.043f, gloveMain, offsetX = sx * 0.5f),
                LatheRing(-0.135f, 0.044f, 0.042f, skin),
                LatheRing(-0.02f, 0.045f, 0.044f, skinWarm, capBulge = 0.01f),
            ),
            sides = 8,
            colorJitter = 0.010f,
        )
        addLathe(
            rings = listOf(
                LatheRing(-0.165f, 0.048f, 0.046f, buckleSilver),
                LatheRing(-0.150f, 0.048f, 0.046f, buckleSilver),
            ),
            sides = 8, capBottom = false, capTop = false,
        )
        addDisplacedIcosphere(
            center = Vec3(sx, -0.258f, 0.010f),
            rx = 0.044f, ry = 0.042f, rz = 0.046f,
            subdivisions = 1,
            baseColor = gloveMain,
            topColor = gloveShade,
            noiseAmount = 0.05f,
            seed = if (isRight) 91 else 97,
        )
    }

    /**
     * Closed gloved fist built in the scissor handle grip frame (origin = handle grip center).
     * Fingers wrap tightly around the circular bronze shaft circumference.
     */
    private fun LowPolyBuilder.buildClosedGripHand(isRight: Boolean) {
        val gloveMain = if (isRight) gloveRed else leatherBlack
        val side = if (isRight) -1f else 1f
        addBeveledPlate(
            center = Vec3(side * 0.048f, 0f, -0.008f),
            widthBottom = 0.028f, widthTop = 0.030f,
            depthBottom = 0.058f, depthTop = 0.058f,
            height = 0.098f, bevel = 0.012f,
            color = gloveMain,
        )
        for (fy in listOf(-0.034f, -0.011f, 0.012f, 0.035f)) {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(side * 0.042f, fy, 0.034f),
                    Vec3(0f, fy, 0.058f),
                    Vec3(-side * 0.046f, fy, 0.034f),
                    Vec3(-side * 0.048f, fy, -0.024f),
                ),
                radii = listOf(0.015f, 0.014f, 0.013f, 0.011f),
                colors = listOf(gloveMain, skinWarm, skin, skinShadow),
                sides = 5,
            )
        }
        addTubeAlongPoints(
            points = listOf(
                Vec3(side * 0.040f, 0.034f, -0.030f),
                Vec3(0f, 0.048f, -0.054f),
                Vec3(-side * 0.042f, 0.036f, -0.034f),
            ),
            radii = listOf(0.016f, 0.014f, 0.012f),
            colors = listOf(gloveMain, skinWarm, skin),
            sides = 5,
        )
    }

    /**
     * Thigh from hip pivot (0,0,0) down to knee pivot (0, -0.39, 0).
     * Natural fuller anatomical curve so Lina NEVER looks like she has peg-legs!
     */
    private fun LowPolyBuilder.buildThigh(isRight: Boolean) {
        val baseCol = if (isRight) skin else skin.mix(skinWarm, 0.45f)
        addLathe(
            rings = listOf(
                LatheRing(-0.39f, 0.068f, 0.070f, skinWarm, capBulge = 0.012f),
                LatheRing(-0.29f, 0.082f, 0.084f, baseCol),
                LatheRing(-0.15f, 0.098f, 0.100f, baseCol),
                LatheRing(-0.02f, 0.104f, 0.106f, skinShadow.mix(baseCol, 0.65f), capBulge = 0.018f),
            ),
            sides = 9,
            colorJitter = 0.008f,
        )
    }

    /**
     * Sculpted athletic calf + rounded ankle + contoured white high-top sneaker!
     * Bottom rubber tread sits EXACTLY at y = -0.45f.
     */
    private fun LowPolyBuilder.buildShinSneaker(isRight: Boolean) {
        val sx = if (isRight) -0.006f else 0.006f
        addLathe(
            rings = listOf(
                LatheRing(-0.30f, 0.056f, 0.058f, skinWarm),
                LatheRing(-0.22f, 0.064f, 0.068f, skin),
                LatheRing(-0.12f, 0.074f, 0.078f, skin), // Athletic calf contour!
                LatheRing(-0.02f, 0.066f, 0.068f, skinWarm, capBulge = 0.012f),
            ),
            sides = 9,
            colorJitter = 0.008f,
        )
        // Padded white high-top ankle collar & tongue
        addLathe(
            rings = listOf(
                LatheRing(-0.39f, 0.074f, 0.092f, whiteClean, offsetX = sx, offsetZ = 0.016f),
                LatheRing(-0.32f, 0.072f, 0.080f, shoeShadow, offsetX = sx, offsetZ = 0.008f),
                LatheRing(-0.275f, 0.068f, 0.072f, whiteClean, offsetX = sx, offsetZ = 0.004f, capBulge = 0.01f),
            ),
            sides = 9,
            colorJitter = 0.010f,
        )
        // Rounded low-poly sneaker upper & contoured toe box (zero brick cubes!)
        addLathe(
            rings = listOf(
                LatheRing(-0.432f, 0.080f, 0.148f, whiteClean, offsetX = sx, offsetZ = 0.056f, capBulge = 0.006f),
                LatheRing(-0.390f, 0.076f, 0.132f, whiteClean, offsetX = sx, offsetZ = 0.048f),
                LatheRing(-0.352f, 0.068f, 0.096f, shoeShadow, offsetX = sx, offsetZ = 0.022f),
            ),
            sides = 8,
            colorJitter = 0.010f,
        )
        // Dark-grey treaded rubber sneaker sole sitting flush at y = -0.45f
        addLathe(
            rings = listOf(
                LatheRing(-0.450f, 0.083f, 0.154f, soleDark, offsetX = sx, offsetZ = 0.058f),
                LatheRing(-0.428f, 0.085f, 0.156f, soleGrey, offsetX = sx, offsetZ = 0.058f),
            ),
            sides = 8,
            colorJitter = 0.008f,
        )
        // Tiny lace-tab accent stripes on sneaker vamp
        addBeveledPlate(Vec3(sx, -0.352f, 0.086f), 0.052f, 0.048f, 0.022f, 0.018f, 0.016f, 0.004f, crimsonDeep)
        addBeveledPlate(Vec3(sx, -0.326f, 0.074f), 0.054f, 0.052f, 0.018f, 0.016f, 0.016f, 0.004f, leatherBlack)
    }

    /**
     * Ornate golden-bronze compass rose / sun crest medallion at the mechanical shear pivot
     * matching Lina's original dark-fantasy JRPG banner artwork.
     */
    private fun LowPolyBuilder.buildScissorPivotMedallion() {
        addLathe(
            rings = listOf(
                LatheRing(-0.072f, 0.122f, 0.122f, bronzeDark, capBulge = 0.01f),
                LatheRing(0.0f, 0.148f, 0.148f, bronzeMain),
                LatheRing(0.072f, 0.122f, 0.122f, bladeGold, capBulge = 0.01f),
            ),
            sides = 12,
            center = Vec3.ZERO,
        )
        for (sz in listOf(0.084f, -0.084f)) {
            val out = if (sz > 0) 0.012f else -0.012f
            addDiamond(Vec3(0f, 0f, sz), r = 0.088f, h = 0.014f, color = bladeEdge, sides = 8)
            addDiamond(Vec3(0f, 0f, sz + out), r = 0.036f, h = 0.016f, color = crimsonBright, sides = 6)
            for (k in 0 until 4) {
                val a = k * (PI.toFloat() * 0.5f)
                addBeveledPlate(
                    center = Vec3(cos(a) * 0.054f, sin(a) * 0.054f, sz + out * 0.6f),
                    widthBottom = 0.016f, widthTop = 0.006f,
                    depthBottom = 0.012f, depthTop = 0.010f,
                    height = 0.048f, bevel = 0.003f,
                    color = goldTrim, tiltZ = a - PI.toFloat() * 0.5f,
                )
            }
        }
    }

    /**
     * One articulated half of the colossal antique bronze-gold Giant Scissor Blade!
     * Origin at the panda pivot disc so both halves rotate open & shut smoothly during combat.
     * Extends forward-up along +Y in weapon local space (like HeroBuilder greatsword!) for effortless hand attachment.
     */
    private fun LowPolyBuilder.buildScissorHalf(isUpper: Boolean) {
        val zOff = if (isUpper) 0.036f else -0.036f
        val sideSign = if (isUpper) 1f else -1f

        // Bevelled gold blade extending up (+Y) from pivot
        val p0s = Vec3(-0.11f * sideSign, -0.14f, zOff - 0.026f)
        val p0f = Vec3(-0.11f * sideSign, -0.14f, zOff + 0.026f)
        val p0e = Vec3(0.10f * sideSign, -0.14f, zOff)
        val p1s = Vec3(-0.13f * sideSign, 1.05f, zOff - 0.024f)
        val p1f = Vec3(-0.13f * sideSign, 1.05f, zOff + 0.024f)
        val p1e = Vec3(0.09f * sideSign, 1.05f, zOff)
        val pTip = Vec3(-0.08f * sideSign, 1.72f, zOff)

        addQuad(p0s, p1s, p1f, p0f, bronzeMain)
        addQuad(p0f, p1f, p1e, p0e, bladeGold)
        addQuad(p0e, p1e, p1s, p0s, bladeGold.scale(0.86f))
        addTri(p1f, pTip, p1e, bladeEdge)
        addTri(p1s, p1e, pTip, bladeEdge.scale(0.90f))
        addTri(p1s, p1f, pTip, bronzeMain)

        // Tapered bronze neck connecting pivot down to hollow octagonal handle loop
        addTubeAlongPoints(
            points = listOf(Vec3(0f, -0.14f, zOff), Vec3(sideSign * 0.14f, -0.48f, zOff)),
            radii = listOf(0.078f, 0.054f),
            colors = listOf(bronzeDark, bronzeMain),
            sides = 6,
            capStart = true,
            capEnd = true,
        )

        // Hollow octagonal antique-bronze finger loop
        val loopCx = sideSign * 0.22f
        val loopCy = -0.68f
        val loopRx = 0.145f
        val loopRy = 0.22f
        val loopPts = mutableListOf<Vec3>()
        val loopRads = mutableListOf<Float>()
        val loopCols = mutableListOf<Rgb>()
        val segs = 8
        for (i in 0..segs) {
            val a = (i.toFloat() / segs) * (2f * PI.toFloat())
            loopPts.add(Vec3(loopCx + cos(a) * loopRx, loopCy + sin(a) * loopRy, zOff))
            loopRads.add(0.042f)
            loopCols.add(if (i % 2 == 0) bronzeMain else bronzeDark)
        }
        addTubeAlongPoints(loopPts, loopRads, loopCols, sides = 6)
    }
}
