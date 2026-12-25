package com.example.game.geometry

import com.example.game.math.Rgb
import com.example.game.math.Vec3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hero-grade articulated procedural low-poly 3D rig for Rafah:
 * Werewolf brawler inspired by dark feral anatomy wielding the colossal
 * emerald-jade battle axe "Esmeralda".
 *
 * Proportions:
 * - Lean, defined fast thighs in shredded purple trousers with golden belt sash
 * - Tucked athletic waist flaring into an imposing broad silver-furred chest & dark shaggy mane
 * - Muscular upper arms & pale silver forearms with curved amber-gold claws
 * - Sculpted wolf head with sharp ears, fierce snout, fangs, and swappable blue/red emissive eyes
 * - Bushy curved dark-indigo wolf tail
 *
 * OpenGL local handedness matches HeroBuilder/LinaBuilder (+Z forward, +Y up, RIGHT = -X, LEFT = +X).
 * Leg ground contact: pelvis at world y = 0.90 -> hip offset -0.02 -> thigh -0.41 -> shin/foot -0.47 => y = 0.00.
 * Zero raw whole cubes anywhere.
 */
class RafahMeshes(
    val pelvis: GpuMesh,
    val tail: GpuMesh,
    val chest: GpuMesh,
    val head: GpuMesh,
    val eyesBlue: GpuMesh,
    val eyesRed: GpuMesh,
    val leftUpperArm: GpuMesh,
    val leftForearm: GpuMesh,
    val rightUpperArm: GpuMesh,
    val rightForearm: GpuMesh,
    val rightForearmWrist: GpuMesh,
    val rightGripHand: GpuMesh,
    val leftThigh: GpuMesh,
    val leftShin: GpuMesh,
    val leftPaw: GpuMesh,
    val rightThigh: GpuMesh,
    val rightShin: GpuMesh,
    val rightPaw: GpuMesh,
    val axeEsmeralda: GpuMesh,
) {
    fun release() {
        pelvis.release()
        tail.release()
        chest.release()
        head.release()
        eyesBlue.release()
        eyesRed.release()
        leftUpperArm.release()
        leftForearm.release()
        rightUpperArm.release()
        rightForearm.release()
        rightForearmWrist.release()
        rightGripHand.release()
        leftThigh.release()
        leftShin.release()
        leftPaw.release()
        rightThigh.release()
        rightShin.release()
        rightPaw.release()
        axeEsmeralda.release()
    }
}

object RafahBuilder {
    const val THIGH_LEN = 0.42f
    const val SHIN_LEN = 0.40f
    const val HIP_X = 0.195f

    // Werewolf fur & shredded trouser palette
    private val furSlate = Rgb.fromHex(0x3B4C66)
    private val furDark = Rgb.fromHex(0x232F42)
    private val furDeep = Rgb.fromHex(0x161F2D)
    private val furMid = Rgb.fromHex(0x4E617D)
    private val furSilver = Rgb.fromHex(0xCBD0DF)
    private val furSilverShade = Rgb.fromHex(0x9BA3B8)
    private val furSilverBright = Rgb.fromHex(0xE2E6F2)
    private val pantsPurple = Rgb.fromHex(0x521C94)
    private val pantsPurpleDark = Rgb.fromHex(0x321061)
    private val pantsPurpleBright = Rgb.fromHex(0x6D2CC0)
    private val goldBelt = Rgb.fromHex(0xF2A81D)
    private val goldBright = Rgb.fromHex(0xFFD654)
    private val goldDeep = Rgb.fromHex(0x9E670E)
    private val clawGold = Rgb.fromHex(0xF5A823)
    private val clawTip = Rgb.fromHex(0xFFE07D)
    private val eyeBlue = Rgb.fromHex(0x44CEFF)
    private val eyeBlueCore = Rgb.fromHex(0xC2F3FF)
    private val eyeRed = Rgb.fromHex(0xFF2036)
    private val eyeRedCore = Rgb.fromHex(0xFF9EA6)
    private val noseDark = Rgb.fromHex(0x11151E)
    private val fangIvory = Rgb.fromHex(0xF2EFE6)
    private val mouthDark = Rgb.fromHex(0x2E121B)
    // Colossal Emerald battle axe "Esmeralda" palette
    private val axeShaft = Rgb.fromHex(0x1B2622)
    private val axeGrip = Rgb.fromHex(0x234A3B)
    private val axeTrim = Rgb.fromHex(0x7ABBA5)
    private val axeTrimDark = Rgb.fromHex(0x264D40)
    private val axeEmerald = Rgb.fromHex(0x10B96B)
    private val axeEmeraldDeep = Rgb.fromHex(0x065A35)
    private val axeEmeraldEdge = Rgb.fromHex(0x88FFCC)
    private val axeCoreGlow = Rgb.fromHex(0x32FFA8)

    fun build(): RafahMeshes = RafahMeshes(
        pelvis = LowPolyBuilder().apply { buildPelvis() }.buildGpuMesh(),
        tail = LowPolyBuilder().apply { buildBushyTail() }.buildGpuMesh(),
        chest = LowPolyBuilder().apply { buildChestAndMane() }.buildGpuMesh(),
        head = LowPolyBuilder().apply { buildWolfHead() }.buildGpuMesh(),
        eyesBlue = LowPolyBuilder().apply { buildEyes(eyeBlue, eyeBlueCore) }.buildGpuMesh(),
        eyesRed = LowPolyBuilder().apply { buildEyes(eyeRed, eyeRedCore) }.buildGpuMesh(),
        leftUpperArm = LowPolyBuilder().apply { buildUpperArm(isRight = false) }.buildGpuMesh(),
        leftForearm = LowPolyBuilder().apply { buildForearmAndClaws(isRight = false) }.buildGpuMesh(),
        rightUpperArm = LowPolyBuilder().apply { buildUpperArm(isRight = true) }.buildGpuMesh(),
        rightForearm = LowPolyBuilder().apply { buildForearmAndClaws(isRight = true) }.buildGpuMesh(),
        rightForearmWrist = LowPolyBuilder().apply { buildForearmWristOnly(isRight = true) }.buildGpuMesh(),
        rightGripHand = LowPolyBuilder().apply { buildClosedAxeGripHand() }.buildGpuMesh(),
        leftThigh = LowPolyBuilder().apply { buildThigh(isRight = false) }.buildGpuMesh(),
        leftShin = LowPolyBuilder().apply { buildDigitigradeCalf(isRight = false) }.buildGpuMesh(),
        leftPaw = LowPolyBuilder().apply { buildDigitigradePaw(isRight = false) }.buildGpuMesh(),
        rightThigh = LowPolyBuilder().apply { buildThigh(isRight = true) }.buildGpuMesh(),
        rightShin = LowPolyBuilder().apply { buildDigitigradeCalf(isRight = true) }.buildGpuMesh(),
        rightPaw = LowPolyBuilder().apply { buildDigitigradePaw(isRight = true) }.buildGpuMesh(),
        axeEsmeralda = LowPolyBuilder().apply { buildEsmeraldaAxe() }.buildGpuMesh(),
    )

    private fun LowPolyBuilder.addLatheCompat(
        center: Vec3,
        radii: List<Float>,
        heights: List<Float>,
        colors: List<Rgb>,
        sides: Int,
        stretchX: Float = 1f,
        stretchZ: Float = 1f,
    ) {
        val rings = heights.indices.map { i ->
            LatheRing(
                y = heights[i],
                rx = radii[i] * stretchX,
                rz = radii[i] * stretchZ,
                color = colors[i],
            )
        }
        addLathe(rings = rings, sides = sides, center = center)
    }

    private fun LowPolyBuilder.addPlateCompat(
        center: Vec3,
        halfSize: Vec3,
        bevel: Float,
        color: Rgb,
    ) {
        addBeveledPlate(
            center = center,
            widthBottom = halfSize.x * 2f,
            widthTop = halfSize.x * 2f,
            depthBottom = halfSize.z * 2f,
            depthTop = halfSize.z * 2f,
            height = halfSize.y * 2f,
            bevel = bevel,
            color = color,
        )
    }

    private fun LowPolyBuilder.addSphereCompat(
        center: Vec3,
        radius: Float,
        subdivisions: Int,
        jitter: Float,
        color: Rgb,
    ) {
        addDisplacedIcosphere(
            center = center,
            rx = radius,
            ry = radius,
            rz = radius,
            subdivisions = subdivisions,
            baseColor = color,
            noiseAmount = if (radius > 0f) (jitter / radius).coerceIn(0f, 0.35f) else 0f,
        )
    }

    private fun LowPolyBuilder.addSpikeLock(
        root: Vec3,
        mid: Vec3,
        tip: Vec3,
        width: Float,
        depth: Float,
        colRoot: Rgb,
        colTip: Rgb,
    ) {
        val dir = (mid - root).normalized()
        val side = if (kotlin.math.abs(dir.y) > 0.9f) Vec3(1f, 0f, 0f) else dir.cross(Vec3(0f, 1f, 0f)).normalized()
        val norm = side.cross(dir).normalized()
        val r0 = root + side * width
        val r1 = root + norm * depth
        val r2 = root - side * width
        val r3 = root - norm * depth
        val m0 = mid + side * (width * 0.56f)
        val m1 = mid + norm * (depth * 0.56f)
        val m2 = mid - side * (width * 0.56f)
        val m3 = mid - norm * (depth * 0.56f)

        val rRing = listOf(r0, r1, r2, r3)
        val mRing = listOf(m0, m1, m2, m3)
        for (i in 0 until 4) {
            val j = (i + 1) % 4
            addQuad(rRing[i], rRing[j], mRing[j], mRing[i], colRoot, colorJitter = 0.02f)
            addTri(mRing[i], mRing[j], tip, colTip, colorJitter = 0.02f)
        }
        // Cap root
        addTri(r0, r2, r1, colRoot, colorJitter = 0.01f)
        addTri(r0, r3, r2, colRoot, colorJitter = 0.01f)
    }

    private fun LowPolyBuilder.buildPelvis() {
        // Sculpted purple trouser pelvis with tucked athletic waist
        addLatheCompat(
            center = Vec3.ZERO,
            radii = listOf(0.21f, 0.235f, 0.215f, 0.165f),
            heights = listOf(-0.14f, -0.02f, 0.09f, 0.15f),
            colors = listOf(pantsPurpleDark, pantsPurple, pantsPurple, pantsPurpleBright),
            sides = 10,
            stretchX = 1.18f,
            stretchZ = 0.86f,
        )
        // Golden martial-arts sash belt wrapped cleanly around waist
        addLatheCompat(
            center = Vec3(0f, 0.105f, 0f),
            radii = listOf(0.228f, 0.235f, 0.222f),
            heights = listOf(-0.042f, 0.0f, 0.042f),
            colors = listOf(goldDeep, goldBelt, goldBright),
            sides = 12,
            stretchX = 1.18f,
            stretchZ = 0.90f,
        )
        // Front belt knot medallion
        addPlateCompat(
            center = Vec3(0f, 0.105f, 0.205f),
            halfSize = Vec3(0.056f, 0.050f, 0.032f),
            bevel = 0.014f,
            color = goldBright,
        )
        // Twin hanging golden sash tails (iconic Jon Talbain silhouette)
        for (side in listOf(-1f, 1f)) {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(side * 0.035f, 0.08f, 0.21f),
                    Vec3(side * 0.068f, -0.10f, 0.235f),
                    Vec3(side * 0.090f, -0.32f, 0.22f),
                ),
                radii = listOf(0.034f, 0.040f, 0.026f),
                colors = listOf(goldBelt, goldBright, goldDeep),
                sides = 4,
            )
        }
    }

    private fun LowPolyBuilder.buildBushyTail() {
        // Thick sweeping curved slate-blue wolf tail pivoting from rear pelvis (0, 0, 0)
        addTubeAlongPoints(
            points = listOf(
                Vec3(0f, 0.00f, 0.00f),
                Vec3(0f, 0.06f, -0.22f),
                Vec3(0f, 0.22f, -0.44f),
                Vec3(0f, 0.36f, -0.68f),
                Vec3(0f, 0.28f, -0.92f),
                Vec3(0f, 0.12f, -1.06f),
            ),
            radii = listOf(0.085f, 0.155f, 0.215f, 0.205f, 0.125f, 0.022f),
            colors = listOf(furDark, furSlate, furSlate, furMid, furSilverShade, furDark),
            sides = 7,
        )
        // Jagged fur tufts along tail spine & belly for ferocious silhouette
        addSpikeLock(Vec3(0f, 0.24f, -0.46f), Vec3(0f, 0.39f, -0.64f), Vec3(0f, 0.44f, -0.82f), 0.09f, 0.06f, furDark, furMid)
        addSpikeLock(Vec3(0f, 0.14f, -0.60f), Vec3(0f, 0.00f, -0.78f), Vec3(0f, -0.06f, -0.92f), 0.08f, 0.05f, furDark, furSlate)
    }

    private fun LowPolyBuilder.buildChestAndMane() {
        // Tucked narrow athletic waist (belly drawn in) flaring dramatically into broad imposing wolf chest!
        addLatheCompat(
            center = Vec3.ZERO,
            radii = listOf(0.155f, 0.148f, 0.215f, 0.295f, 0.285f, 0.145f),
            heights = listOf(0.00f, 0.12f, 0.28f, 0.46f, 0.60f, 0.72f),
            colors = listOf(furDark, furSlate, furSlate, furSilverShade, furSilver, furDark),
            sides = 10,
            stretchX = 1.24f,
            stretchZ = 0.88f,
        )
        // Imposing broad sculpted silver-furred pectoral plates & defined ab ridge
        for (side in listOf(-1f, 1f)) {
            addPlateCompat(
                center = Vec3(side * 0.145f, 0.44f, 0.185f),
                halfSize = Vec3(0.125f, 0.105f, 0.075f),
                bevel = 0.032f,
                color = furSilverBright,
            )
            // Lateral rib/oblique wedge tapering cleanly inward to narrow waist
            addPlateCompat(
                center = Vec3(side * 0.135f, 0.26f, 0.115f),
                halfSize = Vec3(0.075f, 0.105f, 0.055f),
                bevel = 0.020f,
                color = furSilver,
            )
            // Broad powerful shoulder fur pads
            addPlateCompat(
                center = Vec3(side * 0.28f, 0.56f, 0.02f),
                halfSize = Vec3(0.11f, 0.088f, 0.11f),
                bevel = 0.030f,
                color = furSlate,
            )
        }
        // Central pale fur chest ruff tuft
        addSpikeLock(Vec3(0f, 0.54f, 0.22f), Vec3(0f, 0.42f, 0.29f), Vec3(0f, 0.29f, 0.26f), 0.095f, 0.048f, furSilverBright, furSilverShade)

        // Muscular neck angled slightly forward in a predator crouch
        addTubeAlongPoints(
            points = listOf(Vec3(0f, 0.62f, 0.00f), Vec3(0f, 0.74f, 0.05f), Vec3(0f, 0.80f, 0.07f)),
            radii = listOf(0.145f, 0.128f, 0.112f),
            colors = listOf(furDark, furSlate, furSlate),
            sides = 8,
        )

        // Dramatic sweeping dark-indigo werewolf mane flowing back down the shoulders!
        val maneSpikes = listOf(
            Triple(Vec3(0f, 0.68f, -0.10f), Vec3(0f, 0.64f, -0.34f), Vec3(0f, 0.42f, -0.46f)),
            Triple(Vec3(-0.15f, 0.64f, -0.10f), Vec3(-0.22f, 0.56f, -0.32f), Vec3(-0.24f, 0.34f, -0.40f)),
            Triple(Vec3(0.15f, 0.64f, -0.10f), Vec3(0.22f, 0.56f, -0.32f), Vec3(0.24f, 0.34f, -0.40f)),
            Triple(Vec3(-0.24f, 0.58f, -0.06f), Vec3(-0.34f, 0.46f, -0.24f), Vec3(-0.36f, 0.26f, -0.28f)),
            Triple(Vec3(0.24f, 0.58f, -0.06f), Vec3(0.34f, 0.46f, -0.24f), Vec3(0.36f, 0.26f, -0.28f)),
            Triple(Vec3(0f, 0.54f, -0.16f), Vec3(0f, 0.38f, -0.34f), Vec3(0f, 0.18f, -0.32f)),
            Triple(Vec3(-0.12f, 0.48f, -0.14f), Vec3(-0.16f, 0.32f, -0.30f), Vec3(-0.14f, 0.14f, -0.26f)),
            Triple(Vec3(0.12f, 0.48f, -0.14f), Vec3(0.16f, 0.32f, -0.30f), Vec3(0.14f, 0.14f, -0.26f)),
        )
        for ((r, m, t) in maneSpikes) {
            addSpikeLock(r, m, t, 0.088f, 0.055f, furDeep, furMid)
        }
    }

    private fun LowPolyBuilder.buildWolfHead() {
        // Cranium
        addLatheCompat(
            center = Vec3(0f, 0.08f, 0.02f),
            radii = listOf(0.11f, 0.175f, 0.188f, 0.160f, 0.095f),
            heights = listOf(-0.10f, -0.02f, 0.08f, 0.17f, 0.23f),
            colors = listOf(furDark, furSlate, furSlate, furMid, furDark),
            sides = 9,
            stretchX = 0.98f,
            stretchZ = 1.15f,
        )
        // Upper snarling muzzle / snout (silver highlight)
        addTubeAlongPoints(
            points = listOf(
                Vec3(0f, 0.08f, 0.14f),
                Vec3(0f, 0.06f, 0.29f),
                Vec3(0f, 0.045f, 0.41f),
            ),
            radii = listOf(0.115f, 0.084f, 0.052f),
            colors = listOf(furSlate, furSilver, furSilverBright),
            sides = 6,
        )
        // Dark sculpted nose tip
        addDiamond(Vec3(0f, 0.058f, 0.435f), 0.042f, 0.036f, noseDark, 5)
        // Lower jaw slightly open in fierce wolf snarl / ready for howl!
        addTubeAlongPoints(
            points = listOf(
                Vec3(0f, -0.015f, 0.10f),
                Vec3(0f, -0.050f, 0.24f),
                Vec3(0f, -0.055f, 0.35f),
            ),
            radii = listOf(0.086f, 0.064f, 0.040f),
            colors = listOf(furDark, furSilverShade, furSilver),
            sides = 5,
        )
        // Inner dark mouth recess
        addPlateCompat(Vec3(0f, 0.008f, 0.25f), Vec3(0.058f, 0.024f, 0.095f), 0.008f, mouthDark)
        // Sharp upper & lower fangs
        for (side in listOf(-1f, 1f)) {
            addTubeAlongPoints(
                points = listOf(Vec3(side * 0.044f, 0.028f, 0.34f), Vec3(side * 0.042f, -0.025f, 0.355f)),
                radii = listOf(0.014f, 0.003f),
                colors = listOf(fangIvory, fangIvory),
                sides = 3,
            )
            addTubeAlongPoints(
                points = listOf(Vec3(side * 0.036f, -0.040f, 0.32f), Vec3(side * 0.034f, 0.008f, 0.335f)),
                radii = listOf(0.011f, 0.003f),
                colors = listOf(fangIvory, fangIvory),
                sides = 3,
            )
            // Pointed fierce wolf ears swept slightly back
            addSpikeLock(
                root = Vec3(side * 0.105f, 0.21f, -0.02f),
                mid = Vec3(side * 0.165f, 0.35f, -0.06f),
                tip = Vec3(side * 0.205f, 0.48f, -0.14f),
                width = 0.060f,
                depth = 0.036f,
                colRoot = furDark,
                colTip = furMid,
            )
            // Inner silver ear fuzz
            addSpikeLock(
                root = Vec3(side * 0.108f, 0.22f, 0.01f),
                mid = Vec3(side * 0.150f, 0.33f, -0.02f),
                tip = Vec3(side * 0.175f, 0.40f, -0.07f),
                width = 0.032f,
                depth = 0.016f,
                colRoot = furSilver,
                colTip = furSilverShade,
            )
            // Jagged pale cheek ruffs flaring out sideways
            addSpikeLock(
                root = Vec3(side * 0.15f, 0.04f, 0.04f),
                mid = Vec3(side * 0.25f, 0.02f, -0.04f),
                tip = Vec3(side * 0.30f, -0.04f, -0.12f),
                width = 0.056f,
                depth = 0.032f,
                colRoot = furSilver,
                colTip = furSilverShade,
            )
            // Heavy fierce brow ridges
            addPlateCompat(
                center = Vec3(side * 0.078f, 0.155f, 0.165f),
                halfSize = Vec3(0.055f, 0.018f, 0.036f),
                bevel = 0.006f,
                color = furDeep,
            )
        }
        // Swept-back savage wolf crown crest hair spikes
        val crest = listOf(
            Triple(Vec3(0f, 0.24f, 0.04f), Vec3(0f, 0.30f, -0.14f), Vec3(0f, 0.24f, -0.34f)),
            Triple(Vec3(-0.08f, 0.22f, 0.00f), Vec3(-0.13f, 0.27f, -0.18f), Vec3(-0.14f, 0.18f, -0.36f)),
            Triple(Vec3(0.08f, 0.22f, 0.00f), Vec3(0.13f, 0.27f, -0.18f), Vec3(0.14f, 0.18f, -0.36f)),
            Triple(Vec3(0f, 0.18f, -0.08f), Vec3(0f, 0.16f, -0.26f), Vec3(0f, 0.02f, -0.40f)),
        )
        for ((r, m, t) in crest) {
            addSpikeLock(r, m, t, 0.068f, 0.042f, furDeep, furSlate)
        }
    }

    private fun LowPolyBuilder.buildEyes(outerColor: Rgb, coreColor: Rgb) {
        for (side in listOf(-1f, 1f)) {
            // Fierce slanted predator eye plates slightly proud of skull socket
            val inner = Vec3(side * 0.046f, 0.122f, 0.196f)
            val outer = Vec3(side * 0.118f, 0.146f, 0.158f)
            val top = Vec3(side * 0.082f, 0.154f, 0.188f)
            val bot = Vec3(side * 0.082f, 0.114f, 0.186f)
            if (side > 0) {
                addTri(inner, bot, outer, outerColor, colorJitter = 0f)
                addTri(inner, outer, top, outerColor, colorJitter = 0f)
            } else {
                addTri(inner, outer, bot, outerColor, colorJitter = 0f)
                addTri(inner, top, outer, outerColor, colorJitter = 0f)
            }
            addDiamond(Vec3(side * 0.078f, 0.134f, 0.196f), 0.018f, 0.022f, coreColor, 4)
        }
    }

    private fun LowPolyBuilder.buildUpperArm(isRight: Boolean) {
        val sx = if (isRight) -1f else 1f
        // Defined muscular deltoid cap
        addSphereCompat(
            center = Vec3(0f, -0.02f, 0f),
            radius = 0.118f,
            subdivisions = 1,
            jitter = 0.010f,
            color = furSlate,
        )
        // Sculpted muscular bicep/tricep tapering to elbow at y = -0.34
        addLatheCompat(
            center = Vec3.ZERO,
            radii = listOf(0.080f, 0.104f, 0.112f, 0.095f),
            heights = listOf(-0.34f, -0.22f, -0.10f, -0.02f),
            colors = listOf(furSilverShade, furSlate, furSlate, furDark),
            sides = 8,
            stretchX = 1.04f,
            stretchZ = 1.12f,
        )
        // Jagged fur tuft off elbow back
        addSpikeLock(
            Vec3(sx * 0.02f, -0.28f, -0.06f),
            Vec3(sx * 0.05f, -0.31f, -0.15f),
            Vec3(sx * 0.06f, -0.33f, -0.22f),
            0.036f,
            0.025f,
            furSilverShade,
            furDark,
        )
    }

    private fun LowPolyBuilder.buildForearmAndClaws(isRight: Boolean) {
        val sx = if (isRight) -1f else 1f
        // Pale silver-lavender muscular forearm (Jon Talbain signature!)
        addLatheCompat(
            center = Vec3.ZERO,
            radii = listOf(0.068f, 0.096f, 0.106f, 0.080f),
            heights = listOf(-0.32f, -0.20f, -0.09f, 0.00f),
            colors = listOf(furSilverBright, furSilver, furSilver, furSilverShade),
            sides = 8,
            stretchX = 1.08f,
            stretchZ = 1.06f,
        )
        // Bristling forearm fur crest on outer back
        addSpikeLock(
            Vec3(sx * 0.07f, -0.09f, -0.04f),
            Vec3(sx * 0.13f, -0.16f, -0.09f),
            Vec3(sx * 0.14f, -0.24f, -0.12f),
            0.040f,
            0.026f,
            furSilver,
            furSilverShade,
        )
        // Broad clawed werewolf paw hand
        addPlateCompat(
            center = Vec3(0f, -0.365f, 0.015f),
            halfSize = Vec3(0.076f, 0.060f, 0.060f),
            bevel = 0.018f,
            color = furSilverBright,
        )
        // 4 curved golden-amber razor claws extending from fingers + thumb claw!
        val clawOffsets = listOf(-0.052f, -0.017f, 0.017f, 0.052f)
        for (ox in clawOffsets) {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(ox, -0.405f, 0.048f),
                    Vec3(ox * 1.15f, -0.475f, 0.078f),
                    Vec3(ox * 1.22f, -0.535f, 0.048f),
                ),
                radii = listOf(0.017f, 0.013f, 0.003f),
                colors = listOf(clawGold, clawGold, clawTip),
                sides = 4,
            )
        }
        // Opposable side thumb claw
        addTubeAlongPoints(
            points = listOf(
                Vec3(-sx * 0.066f, -0.355f, 0.055f),
                Vec3(-sx * 0.105f, -0.405f, 0.092f),
                Vec3(-sx * 0.118f, -0.445f, 0.075f),
            ),
            radii = listOf(0.016f, 0.012f, 0.003f),
            colors = listOf(clawGold, clawGold, clawTip),
            sides = 4,
        )
    }

    /**
     * Forearm tapering cleanly to a rounded wrist ball socket so a closed-grip hand
     * mesh can lock directly onto the axe shaft circumference with zero gap.
     */
    private fun LowPolyBuilder.buildForearmWristOnly(isRight: Boolean) {
        val sx = if (isRight) -1f else 1f
        addLatheCompat(
            center = Vec3.ZERO,
            radii = listOf(0.066f, 0.096f, 0.106f, 0.080f),
            heights = listOf(-0.33f, -0.20f, -0.09f, 0.00f),
            colors = listOf(furSilverBright, furSilver, furSilver, furSilverShade),
            sides = 8,
            stretchX = 1.08f,
            stretchZ = 1.06f,
        )
        addSpikeLock(
            Vec3(sx * 0.07f, -0.09f, -0.04f),
            Vec3(sx * 0.13f, -0.16f, -0.09f),
            Vec3(sx * 0.14f, -0.24f, -0.12f),
            0.040f,
            0.026f,
            furSilver,
            furSilverShade,
        )
        // Rounded silver-furred wrist joint cap seamlessly bridging into closed fist
        addSphereCompat(
            center = Vec3(0f, -0.34f, 0.008f),
            radius = 0.064f,
            subdivisions = 1,
            jitter = 0.004f,
            color = furSilverBright,
        )
    }

    /**
     * Closed right wolf paw built in the axe shaft's local frame (origin = grip center 0,0,0,
     * shaft runs along +Y with radius ~0.040). All four clawed fingers and opposable thumb wrap
     * snugly around the circular circumference of the handle so it never floats or disconnects.
     */
    private fun LowPolyBuilder.buildClosedAxeGripHand() {
        // Broad athletic palm cradling the outer-right (-X) arc of the shaft
        addPlateCompat(
            center = Vec3(-0.056f, 0.002f, -0.010f),
            halfSize = Vec3(0.028f, 0.070f, 0.054f),
            bevel = 0.018f,
            color = furSilverBright,
        )
        // Knuckle ridge slightly proud on outer right edge
        addPlateCompat(
            center = Vec3(-0.066f, 0.002f, 0.036f),
            halfSize = Vec3(0.022f, 0.066f, 0.024f),
            bevel = 0.012f,
            color = furSilver,
        )
        // 4 curved clawed fingers wrapping tightly around the front (+Z) and left (+X) circumference
        val fingerYs = listOf(-0.048f, -0.016f, 0.016f, 0.048f)
        for (fy in fingerYs) {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(-0.052f, fy, 0.036f),
                    Vec3(-0.012f, fy, 0.059f),
                    Vec3(0.042f, fy, 0.044f),
                    Vec3(0.056f, fy, -0.004f),
                    Vec3(0.040f, fy, -0.044f),
                ),
                radii = listOf(0.017f, 0.016f, 0.015f, 0.012f, 0.004f),
                colors = listOf(furSilverBright, furSilverBright, furSilver, clawGold, clawTip),
                sides = 5,
            )
        }
        // Opposable upper thumb wrapping around rear (-Z) locking the handle inside the palm!
        addTubeAlongPoints(
            points = listOf(
                Vec3(-0.050f, 0.044f, -0.036f),
                Vec3(-0.008f, 0.058f, -0.058f),
                Vec3(0.042f, 0.048f, -0.046f),
                Vec3(0.056f, 0.034f, -0.016f),
            ),
            radii = listOf(0.018f, 0.016f, 0.013f, 0.004f),
            colors = listOf(furSilverBright, furSilver, clawGold, clawTip),
            sides = 5,
        )
    }

    private fun LowPolyBuilder.buildThigh(isRight: Boolean) {
        // Lean, sculpted, powerful werewolf quad/hamstring in shredded purple trousers!
        // Origin (0,0,0) = hip ball; ends at knee (0, -0.42, 0).
        addSphereCompat(
            center = Vec3(0f, -0.02f, 0f),
            radius = 0.132f,
            subdivisions = 1,
            jitter = 0.008f,
            color = pantsPurple,
        )
        addLatheCompat(
            center = Vec3.ZERO,
            radii = listOf(0.095f, 0.122f, 0.148f, 0.142f, 0.125f),
            heights = listOf(-0.42f, -0.29f, -0.17f, -0.06f, 0.02f),
            colors = listOf(pantsPurpleDark, pantsPurple, pantsPurpleBright, pantsPurple, pantsPurpleDark),
            sides = 8,
            stretchX = 0.94f,
            stretchZ = 1.18f, // Strong front quad / rear hamstring silhouette
        )
        // Exposed sculpted knee cap peeking beneath shredded cloth
        addPlateCompat(
            center = Vec3(0f, -0.39f, 0.072f),
            halfSize = Vec3(0.064f, 0.054f, 0.050f),
            bevel = 0.018f,
            color = furSilverShade,
        )
        // Shredded purple hem spikes around knee cuff
        val spikes = 6
        val sx = if (isRight) -1f else 1f
        for (i in 0 until spikes) {
            val a = (i / spikes.toFloat()) * (2f * PI.toFloat()) + (if (isRight) 0.2f else 0f)
            val rx = cos(a) * 0.098f
            val rz = sin(a) * 0.112f
            val len = 0.068f + (i % 2) * 0.036f
            addSpikeLock(
                Vec3(rx, -0.36f, rz),
                Vec3(rx * 1.16f, -0.36f - len * 0.5f, rz * 1.16f),
                Vec3(rx * 1.24f + sx * 0.01f, -0.36f - len, rz * 1.24f),
                0.040f,
                0.018f,
                pantsPurple,
                pantsPurpleDark,
            )
        }
    }

    /**
     * Digitigrade werewolf lower leg (tibia/calf) spanning from knee (0, 0, 0) to elevated hock/ankle (0, -0.40, 0).
     * Pitched strongly backward (+Z negative) relative to the forward-leaning thigh.
     */
    private fun LowPolyBuilder.buildDigitigradeCalf(isRight: Boolean) {
        val sx = if (isRight) -1f else 1f
        // Sculpted wolf knee joint sphere
        addSphereCompat(
            center = Vec3(0f, 0f, 0.01f),
            radius = 0.092f,
            subdivisions = 1,
            jitter = 0.008f,
            color = furSilverShade,
        )
        // Tapered muscular calf tapering sharply into the Achilles tendon at the hock (y = -0.40)
        addTubeAlongPoints(
            points = listOf(
                Vec3(0f, 0.01f, 0.00f),
                Vec3(0f, -0.11f, -0.025f),
                Vec3(0f, -0.24f, -0.020f),
                Vec3(0f, -0.40f, 0.00f),
            ),
            radii = listOf(0.088f, 0.104f, 0.072f, 0.060f),
            colors = listOf(furSilverShade, furSilver, furSlate, furSilverShade),
            sides = 8,
        )
        // Fierce sweeping calf fur ridge behind the leg
        addSpikeLock(
            Vec3(sx * 0.01f, -0.09f, -0.075f),
            Vec3(sx * 0.02f, -0.17f, -0.145f),
            Vec3(sx * 0.02f, -0.26f, -0.165f),
            0.036f,
            0.026f,
            furSilverShade,
            furDark,
        )
        // Defined hock/heel bone spur protruding behind ankle joint
        addSpikeLock(
            Vec3(0f, -0.37f, -0.02f),
            Vec3(0f, -0.39f, -0.095f),
            Vec3(0f, -0.415f, -0.125f),
            0.038f,
            0.030f,
            furSlate,
            furSilverBright,
        )
    }

    /**
     * Digitigrade werewolf metatarsal + splayed 3-clawed paw.
     * Origin (0,0,0) = hock/ankle joint.
     * In neutral horizontal world pitch (0 deg), the metatarsal slopes forward-down
     * from hock (0,0,0) to the ball of the paw (0,-0.24,0.16), and the splayed toes + claws
     * rest completely flat on y = -0.265.
     */
    private fun LowPolyBuilder.buildDigitigradePaw(isRight: Boolean) {
        val sx = if (isRight) -1f else 1f
        // Elevated ankle joint cap
        addSphereCompat(
            center = Vec3(0f, 0f, 0f),
            radius = 0.060f,
            subdivisions = 1,
            jitter = 0.005f,
            color = furSilverShade,
        )
        // Elongated angled wolf metatarsal column sloping forward toward ground!
        addTubeAlongPoints(
            points = listOf(
                Vec3(0f, 0.00f, 0.00f),
                Vec3(0f, -0.11f, 0.075f),
                Vec3(0f, -0.225f, 0.145f),
            ),
            radii = listOf(0.056f, 0.052f, 0.068f),
            colors = listOf(furSlate, furSilver, furSilverBright),
            sides = 7,
        )
        // Broad athletic paw arch resting solidly at y = -0.265
        addPlateCompat(
            center = Vec3(0f, -0.236f, 0.175f),
            halfSize = Vec3(0.094f, 0.029f, 0.112f),
            bevel = 0.015f,
            color = furSilverBright,
        )
        // 3 wide splayed wolf toes with curved heavy amber-gold claws gripping the earth!
        val toeConfigs = listOf(
            Triple(-0.072f, 0.255f, -0.18f),
            Triple(0.0f, 0.275f, 0.0f),
            Triple(0.072f, 0.255f, 0.18f),
        )
        for ((ox, zBase, spread) in toeConfigs) {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(ox * 0.85f, -0.238f, 0.21f),
                    Vec3(ox * 1.15f + spread * 0.05f, -0.242f, zBase + 0.055f),
                    Vec3(ox * 1.24f + spread * 0.08f, -0.265f, zBase + 0.105f),
                ),
                radii = listOf(0.028f, 0.020f, 0.005f),
                colors = listOf(furSilverBright, clawGold, clawTip),
                sides = 4,
            )
        }
        // Rear inner dewclaw near ankle
        addTubeAlongPoints(
            points = listOf(
                Vec3(-sx * 0.048f, -0.15f, 0.06f),
                Vec3(-sx * 0.068f, -0.18f, 0.025f),
            ),
            radii = listOf(0.014f, 0.004f),
            colors = listOf(clawGold, clawTip),
            sides = 3,
        )
    }

    /**
     * Colossal emerald-jade double-beveled battle axe "Esmeralda".
     * Origin (0,0,0) = main lower-middle right-hand grip point.
     * Shaft extends along +Y from -0.58 (pommel) to +1.68 (crown emerald spearhead).
     * Massive curved crescent emerald blade projects dramatically forward toward +Z!
     */
    private fun LowPolyBuilder.buildEsmeraldaAxe() {
        // Long imposing heavy obsidian-ironwood shaft
        addTubeAlongPoints(
            points = listOf(
                Vec3(0f, -0.58f, 0f),
                Vec3(0f, 0.00f, 0f),
                Vec3(0f, 0.56f, 0f), // Upper two-hand grip zone
                Vec3(0f, 1.02f, 0f),
                Vec3(0f, 1.50f, 0f),
            ),
            radii = listOf(0.050f, 0.038f, 0.042f, 0.050f, 0.064f),
            colors = listOf(axeTrimDark, axeGrip, axeShaft, axeShaft, axeTrim),
            sides = 7,
        )
        // Burnished silver-jade wrap rings reinforcing grip zones
        for (gy in listOf(-0.28f, 0.06f, 0.42f, 0.66f, 0.98f)) {
            addLatheCompat(
                center = Vec3(0f, gy, 0f),
                radii = listOf(0.052f, 0.058f, 0.052f),
                heights = listOf(-0.028f, 0f, 0.028f),
                colors = listOf(axeTrimDark, axeTrim, axeTrimDark),
                sides = 7,
            )
        }
        // Heavy emerald pommel counterweight spike
        addDiamond(Vec3(0f, -0.68f, 0f), 0.078f, 0.16f, axeEmeraldEdge, 6)
        // Towering crown emerald spearhead atop the shaft
        addDiamond(Vec3(0f, 1.72f, 0f), 0.095f, 0.28f, axeEmeraldEdge, 6)
        // Heavy central silver-jade collar housing a blazing faceted emerald heart crystal!
        addPlateCompat(
            center = Vec3(0f, 1.24f, 0.03f),
            halfSize = Vec3(0.098f, 0.22f, 0.175f),
            bevel = 0.034f,
            color = axeTrimDark,
        )
        for (sx in listOf(-1f, 1f)) {
            addDiamond(Vec3(sx * 0.11f, 1.24f, 0.05f), 0.088f, 0.105f, axeCoreGlow, 6)
            // Claw prongs framing the emerald core
            addSpikeLock(
                Vec3(sx * 0.09f, 1.38f, 0.02f),
                Vec3(sx * 0.12f, 1.32f, 0.14f),
                Vec3(sx * 0.095f, 1.25f, 0.22f),
                0.024f, 0.020f, axeTrim, axeEmeraldEdge,
            )
            addSpikeLock(
                Vec3(sx * 0.09f, 1.10f, 0.02f),
                Vec3(sx * 0.12f, 1.16f, 0.14f),
                Vec3(sx * 0.095f, 1.23f, 0.22f),
                0.024f, 0.020f, axeTrim, axeEmeraldEdge,
            )
        }

        // Massive curved crescent emerald-crystal axe blade (+Z cutting edge, double-bevel!)
        val innerPts = listOf(
            Vec3(0f, 1.62f, 0.14f),
            Vec3(0f, 1.44f, 0.30f),
            Vec3(0f, 1.22f, 0.36f),
            Vec3(0f, 1.00f, 0.30f),
            Vec3(0f, 0.80f, 0.14f),
        )
        val midPts = listOf(
            Vec3(0f, 1.82f, 0.44f),
            Vec3(0f, 1.56f, 0.66f),
            Vec3(0f, 1.22f, 0.76f),
            Vec3(0f, 0.88f, 0.66f),
            Vec3(0f, 0.60f, 0.42f),
        )
        val edgePts = listOf(
            Vec3(0f, 1.94f, 0.68f),
            Vec3(0f, 1.62f, 0.94f),
            Vec3(0f, 1.22f, 1.08f),
            Vec3(0f, 0.82f, 0.94f),
            Vec3(0f, 0.46f, 0.64f),
        )

        val bladeHalfThickInner = 0.076f
        val bladeHalfThickMid = 0.042f
        for (i in 0 until innerPts.size - 1) {
            val aL = innerPts[i] + Vec3(bladeHalfThickInner, 0f, 0f)
            val bL = innerPts[i + 1] + Vec3(bladeHalfThickInner, 0f, 0f)
            val cL = midPts[i + 1] + Vec3(bladeHalfThickMid, 0f, 0f)
            val dL = midPts[i] + Vec3(bladeHalfThickMid, 0f, 0f)

            val aR = innerPts[i] - Vec3(bladeHalfThickInner, 0f, 0f)
            val bR = innerPts[i + 1] - Vec3(bladeHalfThickInner, 0f, 0f)
            val cR = midPts[i + 1] - Vec3(bladeHalfThickMid, 0f, 0f)
            val dR = midPts[i] - Vec3(bladeHalfThickMid, 0f, 0f)

            val bodyColor = if (i == 1 || i == 2) axeEmerald else axeEmeraldDeep
            // Left double-bevel face
            addQuad(aL, bL, cL, dL, bodyColor, colorJitter = 0.025f)
            addQuad(dL, cL, edgePts[i + 1], edgePts[i], axeEmeraldEdge, colorJitter = 0.015f)
            // Right double-bevel face
            addQuad(bR, aR, dR, cR, bodyColor, colorJitter = 0.025f)
            addQuad(cR, dR, edgePts[i], edgePts[i + 1], axeEmeraldEdge, colorJitter = 0.015f)
        }
        // Top & bottom crescent spine caps closing the blade cleanly
        addTri(innerPts.first() + Vec3(bladeHalfThickInner, 0f, 0f), midPts.first() + Vec3(bladeHalfThickMid, 0f, 0f), midPts.first() - Vec3(bladeHalfThickMid, 0f, 0f), axeTrim)
        addTri(innerPts.first() + Vec3(bladeHalfThickInner, 0f, 0f), midPts.first() - Vec3(bladeHalfThickMid, 0f, 0f), innerPts.first() - Vec3(bladeHalfThickInner, 0f, 0f), axeTrimDark)
        addTri(midPts.first() + Vec3(bladeHalfThickMid, 0f, 0f), edgePts.first(), midPts.first() - Vec3(bladeHalfThickMid, 0f, 0f), axeEmeraldEdge)
        addTri(innerPts.last() - Vec3(bladeHalfThickInner, 0f, 0f), midPts.last() - Vec3(bladeHalfThickMid, 0f, 0f), midPts.last() + Vec3(bladeHalfThickMid, 0f, 0f), axeTrim)
        addTri(innerPts.last() - Vec3(bladeHalfThickInner, 0f, 0f), midPts.last() + Vec3(bladeHalfThickMid, 0f, 0f), innerPts.last() + Vec3(bladeHalfThickInner, 0f, 0f), axeTrimDark)
        addTri(midPts.last() - Vec3(bladeHalfThickMid, 0f, 0f), edgePts.last(), midPts.last() + Vec3(bladeHalfThickMid, 0f, 0f), axeEmeraldEdge)

        // Rear ornate counterweight emerald crystal horns (-Z side)
        addSpikeLock(
            Vec3(0f, 1.24f, -0.08f),
            Vec3(0f, 1.36f, -0.38f),
            Vec3(0f, 1.46f, -0.62f),
            0.064f,
            0.082f,
            axeTrimDark,
            axeEmeraldEdge,
        )
        addSpikeLock(
            Vec3(0f, 1.10f, -0.08f),
            Vec3(0f, 1.00f, -0.30f),
            Vec3(0f, 0.94f, -0.48f),
            0.048f,
            0.056f,
            axeTrimDark,
            axeEmerald,
        )
    }
}
