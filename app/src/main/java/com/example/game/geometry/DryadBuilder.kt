package com.example.game.geometry

import com.example.game.math.Rgb
import com.example.game.math.Vec3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class DryadMeshes(
    val trunkBody: GpuMesh,
    val headCrown: GpuMesh,
    val leftRootArm: GpuMesh,
    val rightRootArm: GpuMesh,
    val blockingRoot: GpuMesh,
    val savePedestal: GpuMesh,
    val saveCrystal: GpuMesh,
    val chestBase: GpuMesh,
    val chestLid: GpuMesh,
    val woodShard: GpuMesh,
    val grottoFloor: GpuMesh,
    val grottoPillar: GpuMesh,
    val mushroomCluster: GpuMesh,
) {
    fun release() {
        trunkBody.release()
        headCrown.release()
        leftRootArm.release()
        rightRootArm.release()
        blockingRoot.release()
        savePedestal.release()
        saveCrystal.release()
        chestBase.release()
        chestLid.release()
        woodShard.release()
        grottoFloor.release()
        grottoPillar.release()
        mushroomCluster.release()
    }
}

object DryadBuilder {

    fun build(): DryadMeshes {
        val barkVoid = Rgb.fromHex(0x1B1416)
        val barkDark = Rgb.fromHex(0x2E211D)
        val barkMid = Rgb.fromHex(0x49352A)
        val mossRot = Rgb.fromHex(0x2C472F)
        val veinGlow = Rgb.fromHex(0xA6F24B)
        val crimsonCore = Rgb.fromHex(0xFF4252)
        val bonePale = Rgb.fromHex(0xCFC3A8)
        val stoneObsidian = Rgb.fromHex(0x1D1926)
        val stoneHighlight = Rgb.fromHex(0x362C42)
        val crystalCyan = Rgb.fromHex(0x52F2FF)
        val crystalGold = Rgb.fromHex(0xFFE07D)
        val ironTrim = Rgb.fromHex(0x4F5661)
        val chestWood = Rgb.fromHex(0x633D22)
        val chestWoodDark = Rgb.fromHex(0x3C2312)
        val capViolet = Rgb.fromHex(0xB83280)
        val capGlow = Rgb.fromHex(0xFF5FA2)

        // Towering colossal twisted Dryad trunk (~4.6m tall body)
        val trunkBody = LowPolyBuilder().apply {
            // Splaying massive ground anchor roots
            val rootCount = 7
            val twoPi = (2.0 * PI).toFloat()
            for (i in 0 until rootCount) {
                val ang = (i.toFloat() / rootCount) * twoPi + 0.15f
                val cx = cos(ang)
                val sz = sin(ang)
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(cx * 0.72f, 1.35f, sz * 0.65f),
                        Vec3(cx * 1.45f, 0.68f, sz * 1.32f),
                        Vec3(cx * 2.15f, 0.08f, sz * 1.96f),
                    ),
                    radii = listOf(0.42f, 0.28f, 0.09f),
                    colors = listOf(barkDark, barkVoid, mossRot),
                    sides = 5,
                    radialJitter = 0.16f,
                    seed = 300 + i * 7,
                )
            }
            // Main gnarled hourglass torso rising high above the hero
            addLathe(
                rings = listOf(
                    LatheRing(0.0f, 1.40f, 1.15f, barkVoid),
                    LatheRing(0.95f, 1.05f, 0.88f, barkDark),
                    LatheRing(1.90f, 0.82f, 0.70f, barkMid),
                    LatheRing(2.85f, 1.16f, 0.88f, barkDark),
                    LatheRing(3.55f, 1.46f, 0.96f, barkMid),
                    LatheRing(4.15f, 0.92f, 0.70f, barkVoid, capBulge = 0.12f),
                ),
                sides = 9,
                radialJitter = 0.18f,
                seed = 351,
            )
            // Ribcage bark arches exposing glowing corrupted heart-core
            addDiamond(Vec3(0f, 2.75f, 0.86f), 0.34f, 0.62f, crimsonCore, 6)
            addDiamond(Vec3(0f, 2.75f, 0.94f), 0.19f, 0.38f, veinGlow, 5)
            for (side in listOf(-1f, 1f)) {
                for (r in 0..2) {
                    val y = 2.25f + r * 0.48f
                    addTubeAlongPoints(
                        points = listOf(
                            Vec3(side * 0.82f, y + 0.12f, 0.35f),
                            Vec3(side * 0.62f, y, 0.88f),
                            Vec3(side * 0.24f, y - 0.14f, 0.92f),
                        ),
                        radii = listOf(0.11f, 0.085f, 0.045f),
                        colors = listOf(barkMid, barkDark, bonePale),
                        sides = 4,
                    )
                }
                // Grotesque knotted shoulder pauldrons
                addDisplacedIcosphere(
                    center = Vec3(side * 1.42f, 3.48f, -0.05f),
                    rx = 0.56f, ry = 0.46f, rz = 0.48f,
                    subdivisions = 1,
                    baseColor = barkVoid,
                    topColor = mossRot,
                    noiseAmount = 0.26f,
                    seed = if (side < 0) 361 else 367,
                )
            }
            // Glowing sap veins climbing up the front & back
            for (i in -1..1) {
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(i * 0.42f, 0.90f, 0.82f),
                        Vec3(i * 0.28f, 1.85f, 0.72f),
                        Vec3(i * 0.18f, 2.62f, 0.84f),
                    ),
                    radii = listOf(0.055f, 0.042f, 0.025f),
                    colors = listOf(mossRot, veinGlow.scale(0.8f), veinGlow),
                    sides = 3,
                )
            }
        }.buildGpuMesh()

        // Eerie carved wooden skull face & towering antler-root crown (origin at neck pivot y=4.05)
        val headCrown = LowPolyBuilder().apply {
            addDisplacedIcosphere(
                center = Vec3(0f, 0.48f, 0.12f),
                rx = 0.52f, ry = 0.62f, rz = 0.48f,
                subdivisions = 1,
                baseColor = barkDark,
                topColor = barkMid,
                noiseAmount = 0.22f,
                seed = 379,
            )
            // Pale bone-bark mask
            addBeveledPlate(
                center = Vec3(0f, 0.44f, 0.52f),
                widthBottom = 0.34f, widthTop = 0.62f,
                depthBottom = 0.12f, depthTop = 0.16f,
                height = 0.72f, bevel = 0.04f,
                color = bonePale.scale(0.86f),
                tiltX = 0.10f,
            )
            // Hollow glowing eyes & maw
            for (side in listOf(-1f, 1f)) {
                addDiamond(Vec3(side * 0.20f, 0.54f, 0.63f), 0.09f, 0.08f, crimsonCore, 4)
                addDiamond(Vec3(side * 0.20f, 0.54f, 0.66f), 0.04f, 0.04f, veinGlow, 4)
                // Colossal twisting crown branches
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(side * 0.34f, 0.88f, -0.04f),
                        Vec3(side * 0.86f, 1.52f, -0.18f),
                        Vec3(side * 1.18f, 2.24f, 0.08f),
                        Vec3(side * 0.92f, 2.75f, 0.24f),
                    ),
                    radii = listOf(0.14f, 0.09f, 0.055f, 0.015f),
                    colors = listOf(barkVoid, barkMid, barkDark, mossRot),
                    sides = 5,
                )
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(side * 0.68f, 1.32f, -0.12f),
                        Vec3(side * 0.42f, 2.02f, 0.22f),
                    ),
                    radii = listOf(0.07f, 0.014f),
                    colors = listOf(barkDark, bonePale),
                    sides = 4,
                )
            }
            addDiamond(Vec3(0f, 0.22f, 0.62f), 0.16f, 0.09f, barkVoid, 4)
            addDiamond(Vec3(0f, 0.98f, 0.38f), 0.11f, 0.20f, veinGlow, 4)
        }.buildGpuMesh()

        fun buildClawArm(side: Float) = LowPolyBuilder().apply {
            // Origin at shoulder pivot
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(side * 0.65f, -0.85f, 0.38f),
                    Vec3(side * 0.92f, -1.85f, 0.96f),
                    Vec3(side * 0.68f, -2.55f, 1.48f),
                ),
                radii = listOf(0.32f, 0.28f, 0.36f, 0.30f),
                colors = listOf(barkVoid, barkDark, barkMid, barkDark),
                sides = 6,
                radialJitter = 0.18f,
                seed = if (side < 0) 401 else 419,
            )
            // Glowing poison/sap veins along forearm
            addDiamond(Vec3(side * 0.86f, -1.82f, 1.24f), 0.12f, 0.22f, veinGlow, 4)
            // Jagged massive wooden claw palm + 4 wicked talons
            addDisplacedIcosphere(
                center = Vec3(side * 0.68f, -2.58f, 1.54f),
                rx = 0.36f, ry = 0.28f, rz = 0.38f,
                subdivisions = 1,
                baseColor = barkDark,
                topColor = mossRot,
                noiseAmount = 0.22f,
                seed = if (side < 0) 431 else 439,
            )
            for (c in -1..2) {
                val spread = (c - 0.5f) * 0.19f
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(side * 0.68f + spread, -2.56f, 1.80f),
                        Vec3(side * 0.66f + spread * 1.2f, -2.72f, 2.28f),
                        Vec3(side * 0.62f + spread * 1.1f, -3.02f, 2.52f),
                    ),
                    radii = listOf(0.068f, 0.042f, 0.008f),
                    colors = listOf(barkDark, bonePale.scale(0.8f), bonePale),
                    sides = 4,
                )
            }
        }.buildGpuMesh()

        // Erupting giant barrier root spike (scales Y from 0 -> 1 during Dryad cutscene!)
        val blockingRoot = LowPolyBuilder().apply {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, -0.2f, 0f),
                    Vec3(0.18f, 1.15f, 0.12f),
                    Vec3(-0.14f, 2.55f, -0.08f),
                    Vec3(0.08f, 3.85f, 0.16f),
                    Vec3(0.0f, 4.65f, 0.0f),
                ),
                radii = listOf(0.46f, 0.36f, 0.26f, 0.14f, 0.02f),
                colors = listOf(barkVoid, barkDark, barkMid, mossRot, veinGlow.scale(0.6f)),
                sides = 6,
                radialJitter = 0.18f,
                seed = 461,
            )
            addTubeAlongPoints(
                points = listOf(Vec3(0.12f, 1.1f, 0.08f), Vec3(0.75f, 2.1f, 0.32f), Vec3(0.95f, 2.75f, 0.18f)),
                radii = listOf(0.16f, 0.09f, 0.015f),
                colors = listOf(barkDark, barkMid, barkVoid),
                sides = 4,
            )
        }.buildGpuMesh()

        // Save point pedestal (obsidian runic altar) + floating glowing crystal
        val savePedestal = LowPolyBuilder().apply {
            addLathe(
                rings = listOf(
                    LatheRing(0.0f, 0.88f, 0.88f, stoneObsidian),
                    LatheRing(0.22f, 0.72f, 0.72f, stoneHighlight),
                    LatheRing(0.48f, 0.42f, 0.42f, stoneObsidian),
                    LatheRing(0.86f, 0.56f, 0.56f, stoneHighlight, capBulge = 0.04f),
                ),
                sides = 6,
                radialJitter = 0.04f,
                seed = 479,
            )
        }.buildGpuMesh()

        val saveCrystal = LowPolyBuilder().apply {
            addDiamond(Vec3(0f, 0f, 0f), 0.30f, 0.68f, crystalCyan, 6)
            addDiamond(Vec3(0f, 0f, 0f), 0.18f, 0.44f, crystalGold, 4)
        }.buildGpuMesh()

        // Wooden treasure chest base & hinged lid (origin at hinge back-edge for smooth opening!)
        val chestBase = LowPolyBuilder().apply {
            addBeveledPlate(
                center = Vec3(0f, 0.30f, 0f),
                widthBottom = 1.06f, widthTop = 1.10f,
                depthBottom = 0.68f, depthTop = 0.70f,
                height = 0.58f, bevel = 0.04f,
                color = chestWood,
            )
            // Iron corner straps
            for (side in listOf(-0.46f, 0.46f)) {
                addBeveledPlate(
                    center = Vec3(side, 0.31f, 0f),
                    widthBottom = 0.10f, widthTop = 0.10f,
                    depthBottom = 0.72f, depthTop = 0.74f,
                    height = 0.60f, bevel = 0.01f,
                    color = ironTrim,
                )
            }
            // Gold lock plate on front
            addBeveledPlate(
                center = Vec3(0f, 0.42f, 0.37f),
                widthBottom = 0.18f, widthTop = 0.18f,
                depthBottom = 0.06f, depthTop = 0.06f,
                height = 0.22f, bevel = 0.01f,
                color = crystalGold,
            )
        }.buildGpuMesh()

        val chestLid = LowPolyBuilder().apply {
            // Hinge pivot at (0, 0, 0) extending forward (+Z)
            addBeveledPlate(
                center = Vec3(0f, 0.13f, 0.35f),
                widthBottom = 1.12f, widthTop = 1.00f,
                depthBottom = 0.72f, depthTop = 0.58f,
                height = 0.28f, bevel = 0.05f,
                color = chestWoodDark,
            )
            for (side in listOf(-0.46f, 0.46f)) {
                addBeveledPlate(
                    center = Vec3(side, 0.14f, 0.35f),
                    widthBottom = 0.11f, widthTop = 0.10f,
                    depthBottom = 0.75f, depthTop = 0.62f,
                    height = 0.30f, bevel = 0.01f,
                    color = ironTrim,
                )
            }
        }.buildGpuMesh()

        // Flying wood/bark debris shard for Dryad death explosion
        val woodShard = LowPolyBuilder().apply {
            addBeveledPlate(
                center = Vec3.ZERO,
                widthBottom = 0.32f, widthTop = 0.12f,
                depthBottom = 0.10f, depthTop = 0.06f,
                height = 0.46f, bevel = 0.02f,
                color = barkMid,
            )
        }.buildGpuMesh()

        // Grotesque dark grotto chamber floor (18m x 36m)
        val grottoFloor = LowPolyBuilder().apply {
            val cols = 9
            val rows = 18
            val w = 18f
            val d = 36f
            val startX = -w * 0.5f
            val startZ = -16f
            val stepX = w / cols
            val stepZ = d / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val x0 = startX + c * stepX
                    val z0 = startZ + r * stepZ
                    val x1 = x0 + stepX
                    val z1 = z0 + stepZ
                    val checker = ((r * 7 + c * 13) % 5)
                    val col = when {
                        r < 7 && (c in 2..6) -> stoneHighlight.scale(0.82f + checker * 0.03f)
                        checker == 0 -> barkVoid.scale(1.1f)
                        checker == 1 -> mossRot.scale(0.45f)
                        else -> stoneObsidian.scale(0.95f + checker * 0.05f)
                    }
                    val p00 = Vec3(x0, 0f, z0)
                    val p10 = Vec3(x1, 0f, z0)
                    val p11 = Vec3(x1, 0f, z1)
                    val p01 = Vec3(x0, 0f, z1)
                    addTri(p00, p01, p11, col)
                    addTri(p00, p11, p10, col.scale(0.94f))
                }
            }
        }.buildGpuMesh()

        // Jagged obsidian cavern spire / twisted dead pillar
        val grottoPillar = LowPolyBuilder().apply {
            addLathe(
                rings = listOf(
                    LatheRing(0.0f, 1.55f, 1.45f, stoneObsidian),
                    LatheRing(2.2f, 1.15f, 1.05f, barkVoid),
                    LatheRing(4.8f, 0.88f, 0.82f, stoneHighlight),
                    LatheRing(7.4f, 0.58f, 0.52f, stoneObsidian, capBulge = 0.25f),
                ),
                sides = 7,
                radialJitter = 0.24f,
                seed = 509,
            )
            addTubeAlongPoints(
                points = listOf(Vec3(0.4f, 2.2f, 0.3f), Vec3(1.25f, 3.6f, 0.8f), Vec3(1.55f, 4.9f, 0.5f)),
                radii = listOf(0.24f, 0.14f, 0.02f),
                colors = listOf(barkVoid, barkDark, mossRot),
                sides = 5,
            )
        }.buildGpuMesh()

        // Bioluminescent grotesque mushroom cluster
        val mushroomCluster = LowPolyBuilder().apply {
            val offsets = listOf(
                Triple(Vec3(0f, 0f, 0f), 0.72f, 0.34f),
                Triple(Vec3(0.38f, 0f, 0.18f), 0.48f, 0.24f),
                Triple(Vec3(-0.34f, 0f, 0.22f), 0.38f, 0.20f),
            )
            for ((idx, t) in offsets.withIndex()) {
                val (base, h, capR) = t
                addTubeAlongPoints(
                    points = listOf(base, Vec3(base.x * 1.1f, h * 0.6f, base.z), Vec3(base.x, h, base.z)),
                    radii = listOf(capR * 0.22f, capR * 0.16f, capR * 0.14f),
                    colors = listOf(bonePale.scale(0.5f), bonePale.scale(0.7f), bonePale),
                    sides = 5,
                )
                addDisplacedIcosphere(
                    center = Vec3(base.x, h + capR * 0.16f, base.z),
                    rx = capR, ry = capR * 0.45f, rz = capR,
                    subdivisions = 1,
                    baseColor = capViolet,
                    topColor = capGlow,
                    noiseAmount = 0.12f,
                    seed = 540 + idx * 11,
                )
            }
        }.buildGpuMesh()

        return DryadMeshes(
            trunkBody = trunkBody,
            headCrown = headCrown,
            leftRootArm = buildClawArm(-1f),
            rightRootArm = buildClawArm(1f),
            blockingRoot = blockingRoot,
            savePedestal = savePedestal,
            saveCrystal = saveCrystal,
            chestBase = chestBase,
            chestLid = chestLid,
            woodShard = woodShard,
            grottoFloor = grottoFloor,
            grottoPillar = grottoPillar,
            mushroomCluster = mushroomCluster,
        )
    }
}
