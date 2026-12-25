package com.example.game.geometry

import com.example.game.math.Rgb
import com.example.game.math.Vec3
import com.example.game.math.hashFloat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class WorldAndCavernMeshes(
    // Post-Dryad exit portal arch
    val exitArchFrame: GpuMesh,
    val exitPortalVeil: GpuMesh,
    // World Map diorama
    val worldOceanPlane: GpuMesh,
    val worldContinent: GpuMesh,
    val worldRoadPath: GpuMesh,
    val worldRiverAndBridge: GpuMesh,
    val worldMountainCluster: GpuMesh,
    val worldForestCluster: GpuMesh,
    val worldCavernEntranceNode: GpuMesh,
    val worldBeaconRing: GpuMesh,
    // Damp Cavern dungeon & battle clearing
    val cavernFloorTile: GpuMesh,
    val cavernWallClusterA: GpuMesh,
    val cavernWallClusterB: GpuMesh,
    val cavernStalagmite: GpuMesh,
    val cavernCrystalCluster: GpuMesh,
    val cavernWaterPool: GpuMesh,
    val cavernExitArch: GpuMesh,
    val cavernBattleFloor: GpuMesh,
    val cavernStairsDown: GpuMesh,
    val cavernStairsUp: GpuMesh,
    val cavernSunlitExit: GpuMesh,
    val cavernSunbeamShaft: GpuMesh,
) {
    fun release() {
        exitArchFrame.release()
        exitPortalVeil.release()
        worldOceanPlane.release()
        worldContinent.release()
        worldRoadPath.release()
        worldRiverAndBridge.release()
        worldMountainCluster.release()
        worldForestCluster.release()
        worldCavernEntranceNode.release()
        worldBeaconRing.release()
        cavernFloorTile.release()
        cavernWallClusterA.release()
        cavernWallClusterB.release()
        cavernStalagmite.release()
        cavernCrystalCluster.release()
        cavernWaterPool.release()
        cavernExitArch.release()
        cavernBattleFloor.release()
        cavernStairsDown.release()
        cavernStairsUp.release()
        cavernSunlitExit.release()
        cavernSunbeamShaft.release()
    }
}

/**
 * Procedural low-poly builder for:
 * - Post-Dryad Ancient Exit Portal Door
 * - Stylized JRPG 3D World Map diorama
 * - Damp Underground Cavern ("Caverna Úmida") & dedicated circular battle arena
 *
 * Strictly zero plain whole cubes — every form uses faceted lathes, displaced icospheres,
 * organic rock tubes, beveled flagstones, and crystal diamonds.
 */
object WorldAndCavernBuilder {
    // World map palette
    private val oceanDeep = Rgb.fromHex(0x0D2B3E)
    private val oceanMid = Rgb.fromHex(0x164761)
    private val sandEdge = Rgb.fromHex(0x5E523A)
    private val grassLow = Rgb.fromHex(0x2B4F32)
    private val grassHigh = Rgb.fromHex(0x3D6E41)
    private val highlandStone = Rgb.fromHex(0x47524E)
    private val mountainDark = Rgb.fromHex(0x2D383C)
    private val mountainSnow = Rgb.fromHex(0xB8C7CE)
    private val roadDirt = Rgb.fromHex(0x7A6547)
    private val roadEdge = Rgb.fromHex(0x584935)
    private val riverBlue = Rgb.fromHex(0x2F9EC9)
    private val bridgeWood = Rgb.fromHex(0x5F4128)
    private val pineWorldDark = Rgb.fromHex(0x193627)
    private val pineWorldTop = Rgb.fromHex(0x2E5D3D)

    // Damp Cavern palette
    private val slateDeep = Rgb.fromHex(0x182329)
    private val slateMid = Rgb.fromHex(0x263842)
    private val slateWet = Rgb.fromHex(0x334D59)
    private val mossDamp = Rgb.fromHex(0x244A42)
    private val poolGlow = Rgb.fromHex(0x1E6C7A)
    private val crystalCore = Rgb.fromHex(0x5CE6F5)
    private val crystalDeep = Rgb.fromHex(0x1C7C96)
    private val archCarved = Rgb.fromHex(0x3D4C52)
    private val archGoldTrim = Rgb.fromHex(0x9FD8C8)

    fun buildAll(cavernTileSize: Float): WorldAndCavernMeshes = WorldAndCavernMeshes(
        exitArchFrame = buildPortalArch(frameColor = Rgb.fromHex(0x453A31), trimColor = Rgb.fromHex(0x88D9A2)),
        exitPortalVeil = buildPortalVeil(inner = Rgb.fromHex(0x6FF7C2), outer = Rgb.fromHex(0x218C6D)),
        worldOceanPlane = buildOceanPlane(),
        worldContinent = buildWorldContinent(),
        worldRoadPath = buildWorldRoad(),
        worldRiverAndBridge = buildRiverAndBridge(),
        worldMountainCluster = buildMountainCluster(seed = 501),
        worldForestCluster = buildWorldForestCluster(seed = 613),
        worldCavernEntranceNode = buildCavernEntranceNode(),
        worldBeaconRing = buildBeaconRing(),
        cavernFloorTile = buildCavernFloorTile(cavernTileSize),
        cavernWallClusterA = buildCavernWallCluster(cavernTileSize, seed = 701),
        cavernWallClusterB = buildCavernWallCluster(cavernTileSize, seed = 823),
        cavernStalagmite = buildStalagmite(seed = 911),
        cavernCrystalCluster = buildCrystalCluster(seed = 955),
        cavernWaterPool = buildWaterPool(),
        cavernExitArch = buildPortalArch(frameColor = archCarved, trimColor = crystalCore),
        cavernBattleFloor = buildCavernBattleArenaFloor(),
        cavernStairsDown = buildNaturalCavernDoorway(glowColor = Rgb.fromHex(0xC27DFF), descending = true),
        cavernStairsUp = buildNaturalCavernDoorway(glowColor = Rgb.fromHex(0x5CE6F5), descending = false),
        cavernSunlitExit = buildSunlitCavernExit(),
        cavernSunbeamShaft = buildSunbeamShaft(),
    )

    /**
     * Carved natural cavern rock doorway (replaces staircases completely!).
     * Layered jagged stone arch + recessed dark mysterious tunnel mouth + glowing rune crystals.
     */
    private fun buildNaturalCavernDoorway(glowColor: Rgb, descending: Boolean): GpuMesh {
        val b = LowPolyBuilder()
        // Outer irregular rock cliff shoulder hugging the tunnel
        for (sx in listOf(-2.05f, 2.05f)) {
            b.addDisplacedIcosphere(
                center = Vec3(sx, 1.55f, -0.55f),
                rx = 1.15f,
                ry = 1.95f,
                rz = 1.10f,
                subdivisions = 1,
                baseColor = slateDeep,
                topColor = if (descending) Rgb.fromHex(0x3B2A52) else mossDamp,
                noiseAmount = 0.24f,
                seed = if (sx < 0) 311 else 389,
                flattenBottom = 0.65f,
            )
        }
        // Jagged overhead rock brow crowning the doorway
        b.addDisplacedIcosphere(
            center = Vec3(0f, 3.65f, -0.45f),
            rx = 2.65f,
            ry = 1.05f,
            rz = 1.25f,
            subdivisions = 1,
            baseColor = slateMid,
            topColor = slateWet,
            noiseAmount = 0.26f,
            seed = if (descending) 503 else 607,
        )
        // Natural carved archway ribs receding slightly inward
        for (layer in 0..1) {
            val zOff = -layer * 0.42f
            val rX = 1.55f - layer * 0.16f
            val rY = 2.45f - layer * 0.22f
            val archPts = (0..10).map { i ->
                val t = i.toFloat() / 10f
                val ang = t * PI.toFloat()
                Vec3(cos(ang) * rX, 0.05f + sin(ang) * rY, zOff)
            }
            b.addTubeAlongPoints(
                points = archPts,
                radii = List(11) { 0.42f - layer * 0.05f },
                colors = List(11) { i ->
                    val s = sin((i / 10f) * PI.toFloat())
                    slateMid.mix(glowColor, s * (if (layer == 0) 0.22f else 0.42f))
                },
                sides = 6,
                radialJitter = 0.16f,
                seed = 701 + layer * 47,
            )
        }
        // Solid stone threshold slab grounding the doorway cleanly on the cave floor
        b.addBeveledPlate(
            center = Vec3(0f, 0.05f, 0.25f),
            widthBottom = 3.5f,
            widthTop = 3.2f,
            depthBottom = 1.65f,
            depthTop = 1.35f,
            height = 0.10f,
            bevel = 0.03f,
            color = slateWet,
        )
        // Recessed deep mysterious interior portal veil (suggests depth going deeper/higher!)
        val innerColor = if (descending) Rgb.fromHex(0x090414) else Rgb.fromHex(0x04161E)
        val rimColor = glowColor.scale(0.55f)
        val center = Vec3(0f, 1.15f, -0.52f)
        for (i in 0 until 10) {
            val a0 = (i.toFloat() / 10f) * PI.toFloat()
            val a1 = ((i + 1).toFloat() / 10f) * PI.toFloat()
            val p0 = Vec3(cos(a0) * 1.42f, 0.02f + sin(a0) * 2.28f, -0.45f)
            val p1 = Vec3(cos(a1) * 1.42f, 0.02f + sin(a1) * 2.28f, -0.45f)
            b.addTriVertColors(center, innerColor, p0, rimColor, p1, rimColor)
            b.addTriVertColors(center, innerColor, p1, rimColor, p0, rimColor)
        }
        // Flanking crystal clusters & keystone signifier (descending = purple down, ascending = cyan up)
        for (sx in listOf(-1.92f, 1.92f)) {
            b.addLathe(
                rings = listOf(
                    LatheRing(0f, 0.26f, 0.26f, glowColor.scale(0.5f)),
                    LatheRing(0.85f, 0.20f, 0.18f, glowColor),
                    LatheRing(1.42f, 0.03f, 0.03f, glowColor.mix(Rgb.fromHex(0xFFFFFF), 0.45f)),
                ),
                sides = 5,
                center = Vec3(sx, 0f, 0.42f),
                radialJitter = 0.08f,
                seed = if (sx < 0) 91 else 137,
            )
        }
        b.addDiamond(
            center = Vec3(0f, 2.98f, 0.36f),
            r = 0.26f,
            h = 0.62f,
            color = glowColor,
            sides = 6,
        )
        return b.buildGpuMesh()
    }

    /**
     * Grand sunlit cavern exit tunnel crowning the end of Floor 3.
     * Mossy carved limestone frame opening directly into warm golden daylight!
     */
    private fun buildSunlitCavernExit(): GpuMesh {
        val b = LowPolyBuilder()
        val warmGold = Rgb.fromHex(0xFFE7A0)
        val sunCore = Rgb.fromHex(0xFFFBE0)
        val skyRim = Rgb.fromHex(0x9EE2FF)
        val sunMoss = Rgb.fromHex(0x4D8F52)
        // Wide rocky frame covered with vibrant emerald moss catching sunlight
        for (sx in listOf(-2.8f, 2.8f)) {
            b.addDisplacedIcosphere(
                center = Vec3(sx, 1.85f, -0.4f),
                rx = 1.45f, ry = 2.45f, rz = 1.35f,
                subdivisions = 1,
                baseColor = slateMid,
                topColor = sunMoss,
                noiseAmount = 0.24f,
                seed = if (sx < 0) 809 else 811,
                flattenBottom = 0.6f,
            )
        }
        b.addDisplacedIcosphere(
            center = Vec3(0f, 4.45f, -0.35f),
            rx = 3.65f, ry = 1.15f, rz = 1.45f,
            subdivisions = 1,
            baseColor = slateWet,
            topColor = sunMoss,
            noiseAmount = 0.22f,
            seed = 823,
        )
        val archPts = (0..12).map { i ->
            val t = i.toFloat() / 12f
            val ang = t * PI.toFloat()
            Vec3(cos(ang) * 2.35f, 0.08f + sin(ang) * 3.55f, 0.15f)
        }
        b.addTubeAlongPoints(
            points = archPts,
            radii = List(13) { 0.48f },
            colors = List(13) { i ->
                val s = sin((i / 12f) * PI.toFloat())
                archCarved.mix(warmGold, 0.25f + s * 0.45f)
            },
            sides = 7,
            radialJitter = 0.12f,
            seed = 829,
        )
        // Bright sunlit exterior opening (golden morning core fading into crisp sky blue rim)
        val center = Vec3(0f, 1.55f, -0.48f)
        for (i in 0 until 12) {
            val a0 = (i.toFloat() / 12f) * PI.toFloat()
            val a1 = ((i + 1).toFloat() / 12f) * PI.toFloat()
            val p0 = Vec3(cos(a0) * 2.20f, 0.02f + sin(a0) * 3.25f, -0.42f)
            val p1 = Vec3(cos(a1) * 2.20f, 0.02f + sin(a1) * 3.25f, -0.42f)
            val rimCol = skyRim.mix(warmGold, 0.55f)
            b.addTriVertColors(center, sunCore, p0, rimCol, p1, rimCol)
            b.addTriVertColors(center, sunCore, p1, rimCol, p0, rimCol)
        }
        // Sunlit mossy stone threshold spilling toward the hero
        b.addBeveledPlate(
            center = Vec3(0f, 0.055f, 0.9f),
            widthBottom = 4.6f, widthTop = 4.0f,
            depthBottom = 2.6f, depthTop = 2.1f,
            height = 0.10f, bevel = 0.035f,
            color = Rgb.fromHex(0x8D9F78),
        )
        return b.buildGpuMesh()
    }

    /** Translucent golden diagonal sunbeam shafts spilling out of the sunlit exit tunnel. */
    private fun buildSunbeamShaft(): GpuMesh {
        val b = LowPolyBuilder()
        val beamColor = Rgb.fromHex(0xFFE9A8)
        for (lane in listOf(-1.25f, 0f, 1.25f)) {
            val wTop = 0.55f
            val wBot = 1.45f
            b.addQuad(
                Vec3(lane - wTop, 3.25f, -0.2f),
                Vec3(lane + wTop, 3.25f, -0.2f),
                Vec3(lane + wBot, 0.06f, 5.4f),
                Vec3(lane - wBot, 0.06f, 5.4f),
                color = beamColor,
                alpha = 0.18f,
                colorJitter = 0f,
            )
            b.addQuad(
                Vec3(lane + wTop, 3.25f, -0.2f),
                Vec3(lane - wTop, 3.25f, -0.2f),
                Vec3(lane - wBot, 0.06f, 5.4f),
                Vec3(lane + wBot, 0.06f, 5.4f),
                color = beamColor,
                alpha = 0.18f,
                colorJitter = 0f,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildPortalArch(frameColor: Rgb, trimColor: Rgb): GpuMesh {
        val b = LowPolyBuilder()
        val archPts = mutableListOf<Vec3>()
        val archRadii = mutableListOf<Float>()
        val archCols = mutableListOf<Rgb>()
        val steps = 11
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val ang = t * PI.toFloat()
            val x = cos(ang) * 1.95f
            val y = if (i == 0 || i == steps) 0f else 1.45f + sin(ang) * 2.15f
            archPts.add(Vec3(x, y, 0f))
            archRadii.add(0.46f - sin(t * PI.toFloat()) * 0.08f)
            archCols.add(frameColor.mix(trimColor, sin(t * PI.toFloat()) * 0.35f))
        }
        b.addTubeAlongPoints(
            points = archPts,
            radii = archRadii,
            colors = archCols,
            sides = 7,
            capStart = true,
            capEnd = true,
            radialJitter = 0.09f,
            seed = 313,
        )
        // Left & right carved pedestals + glowing rune diamonds
        for (sx in listOf(-1.95f, 1.95f)) {
            b.addLathe(
                rings = listOf(
                    LatheRing(0.0f, 0.72f, 0.72f, frameColor.scale(0.8f)),
                    LatheRing(0.5f, 0.56f, 0.56f, frameColor),
                    LatheRing(1.55f, 0.44f, 0.44f, frameColor.mix(trimColor, 0.25f)),
                ),
                sides = 7,
                center = Vec3(sx, 0f, 0f),
                radialJitter = 0.06f,
                seed = if (sx < 0) 41 else 79,
            )
            b.addDiamond(Vec3(sx, 1.72f, 0.48f), r = 0.14f, h = 0.36f, color = trimColor, sides = 5)
        }
        // Keystone diamond at apex
        b.addDiamond(Vec3(0f, 3.85f, 0.32f), r = 0.24f, h = 0.56f, color = trimColor, sides = 6)
        return b.buildGpuMesh()
    }

    private fun buildPortalVeil(inner: Rgb, outer: Rgb): GpuMesh {
        val b = LowPolyBuilder()
        val segs = 12
        val center = Vec3(0f, 1.55f, 0f)
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            val p0 = Vec3(cos(a0) * 1.62f, (1.55f + sin(a0) * 1.85f).coerceAtLeast(0.02f), 0f)
            val p1 = Vec3(cos(a1) * 1.62f, (1.55f + sin(a1) * 1.85f).coerceAtLeast(0.02f), 0f)
            b.addTriVertColors(center, inner, p0, outer, p1, outer, alpha = 0.72f)
            b.addTriVertColors(center, inner, p1, outer, p0, outer, alpha = 0.72f)
        }
        return b.buildGpuMesh()
    }

    private fun buildOceanPlane(): GpuMesh {
        val b = LowPolyBuilder()
        val segs = 20
        val innerR = 0.1f
        val outerR = 72f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            val p0 = Vec3(cos(a0) * innerR, -0.72f, sin(a0) * innerR)
            val p1 = Vec3(cos(a1) * outerR, -0.72f, sin(a1) * outerR)
            val p2 = Vec3(cos(a0) * outerR, -0.72f, sin(a0) * outerR)
            val col = if (i % 2 == 0) oceanDeep else oceanMid.mix(oceanDeep, 0.45f)
            b.addTri(p0, p1, p2, col, colorJitter = 0.02f)
        }
        return b.buildGpuMesh()
    }

    private fun buildWorldContinent(): GpuMesh {
        val b = LowPolyBuilder()
        // Coastal peninsula connecting the Dryad Grotto (south) to Damp Cavern entrance (north)
        b.addLathe(
            rings = listOf(
                LatheRing(-0.85f, 19.8f, 22.8f, sandEdge.scale(0.8f)),
                LatheRing(-0.22f, 17.6f, 20.6f, sandEdge),
                LatheRing(0.0f, 16.0f, 19.0f, grassLow),
            ),
            sides = 20,
            center = Vec3(0f, 0f, 0f),
            radialJitter = 0.08f,
            seed = 109,
        )
        val segs = 20
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            val r0 = 16.0f * (1f + (hashFloat(109 * 73 + 62 + i * 17) - 0.5f) * 0.16f)
            val r1 = 16.0f * (1f + (hashFloat(109 * 73 + 62 + ((i + 1) % segs) * 17) - 0.5f) * 0.16f)
            val rz0 = 19.0f * (1f + (hashFloat(109 * 73 + 62 + i * 17) - 0.5f) * 0.16f)
            val rz1 = 19.0f * (1f + (hashFloat(109 * 73 + 62 + ((i + 1) % segs) * 17) - 0.5f) * 0.16f)
            val col = grassLow.mix(grassHigh, if (i % 3 == 0) 0.65f else 0.3f)
            b.addTri(Vec3(0f, 0.02f, 0f), Vec3(cos(a1) * r1, 0.02f, sin(a1) * rz1), Vec3(cos(a0) * r0, 0.02f, sin(a0) * rz0), col)
        }
        // Rocky cliffs framing north & western shore behind Caverna Úmida
        for ((sx, sz) in listOf(-6.8f to -13.2f, 7.2f to -12.6f, -11.5f to -5.5f, 11.4f to -4.2f)) {
            b.addDisplacedIcosphere(
                center = Vec3(sx, -0.1f, sz),
                rx = 3.2f, ry = 1.8f, rz = 2.6f,
                subdivisions = 1,
                baseColor = highlandStone,
                topColor = grassLow,
                noiseAmount = 0.25f,
                seed = sx.toInt() + 131,
                flattenBottom = 0.5f,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildWorldRoad(): GpuMesh {
        val b = LowPolyBuilder()
        val pts = listOf(
            Vec3(0f, 0f, 11.4f),
            Vec3(1.2f, 0f, 6.2f),
            Vec3(0.4f, 0f, 1.0f),
            Vec3(-0.6f, 0f, -4.4f),
            Vec3(0f, 0f, -9.6f),
        )
        for (seg in 0 until pts.size - 1) {
            val a = pts[seg]
            val c = pts[seg + 1]
            val sub = 5
            for (i in 0 until sub) {
                val t = i.toFloat() / sub
                val p = a + (c - a) * t
                b.addBeveledPlate(
                    center = Vec3(p.x, 0.045f, p.z),
                    widthBottom = 1.95f, widthTop = 1.72f,
                    depthBottom = 1.75f, depthTop = 1.54f,
                    height = 0.075f, bevel = 0.028f,
                    color = roadDirt.mix(roadEdge, (i % 2) * 0.22f),
                )
            }
        }
        return b.buildGpuMesh()
    }

    private fun buildRiverAndBridge(): GpuMesh {
        val b = LowPolyBuilder()
        val segs = 16
        for (i in 0 until segs) {
            val t0 = i.toFloat() / segs
            val t1 = (i + 1).toFloat() / segs
            val x0 = -17.0f + t0 * 34.0f
            val x1 = -17.0f + t1 * 34.0f
            val z0 = -1.6f + sin(t0 * PI.toFloat() * 2.0f) * 1.15f
            val z1 = -1.6f + sin(t1 * PI.toFloat() * 2.0f) * 1.15f
            b.addQuad(
                Vec3(x0, 0.055f, z0 - 1.15f),
                Vec3(x1, 0.055f, z1 - 1.15f),
                Vec3(x1, 0.055f, z1 + 1.15f),
                Vec3(x0, 0.055f, z0 + 1.15f),
                color = riverBlue.mix(oceanMid, (i % 2) * 0.25f),
                alpha = 0.88f,
                colorJitter = 0.03f,
            )
        }
        // Single arched wooden bridge linking Forest Gate to Caverna Úmida
        val bx = 0.0f
        val bz = -1.6f
        for (p in -2..2) {
            val z = bz + p * 0.56f
            val archY = 0.14f + (1f - (p * p) / 6f) * 0.22f
            b.addBeveledPlate(
                center = Vec3(bx, archY, z),
                widthBottom = 2.65f, widthTop = 2.48f,
                depthBottom = 0.54f, depthTop = 0.46f,
                height = 0.10f, bevel = 0.03f,
                color = bridgeWood,
            )
        }
        for (sx in listOf(bx - 1.28f, bx + 1.28f)) {
            b.addTubeAlongPoints(
                points = listOf(Vec3(sx, 0.1f, bz - 1.35f), Vec3(sx, 0.72f, bz), Vec3(sx, 0.1f, bz + 1.35f)),
                radii = listOf(0.08f, 0.09f, 0.08f),
                colors = listOf(bridgeWood.scale(0.8f), bridgeWood, bridgeWood.scale(0.8f)),
                sides = 5,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildMountainCluster(seed: Int): GpuMesh {
        val b = LowPolyBuilder()
        val peaks = listOf(
            Triple(Vec3(0f, 0f, 0f), 2.3f, 4.9f),
            Triple(Vec3(-1.8f, 0f, 0.8f), 1.6f, 3.2f),
            Triple(Vec3(1.75f, 0f, 0.5f), 1.7f, 3.5f),
        )
        for ((idx, peak) in peaks.withIndex()) {
            val (center, r, h) = peak
            b.addLathe(
                rings = listOf(
                    LatheRing(0f, r, r * 0.92f, mountainDark),
                    LatheRing(h * 0.48f, r * 0.62f, r * 0.56f, highlandStone),
                    LatheRing(h * 0.76f, r * 0.30f, r * 0.28f, mountainSnow.mix(highlandStone, 0.35f)),
                    LatheRing(h, 0.08f, 0.08f, mountainSnow),
                ),
                sides = 6,
                center = center,
                radialJitter = 0.18f,
                seed = seed + idx * 31,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildWorldForestCluster(seed: Int): GpuMesh {
        val b = LowPolyBuilder()
        val offsets = listOf(
            Vec3(0f, 0f, 0f) to 1.0f,
            Vec3(-1.1f, 0f, 0.65f) to 0.82f,
            Vec3(1.05f, 0f, 0.55f) to 0.88f,
            Vec3(-0.55f, 0f, -0.95f) to 0.76f,
            Vec3(0.70f, 0f, -0.80f) to 0.72f,
        )
        for ((idx, pair) in offsets.withIndex()) {
            val (p, s) = pair
            b.addLathe(
                rings = listOf(
                    LatheRing(0f, 0.14f * s, 0.14f * s, bridgeWood.scale(0.6f)),
                    LatheRing(0.45f * s, 0.10f * s, 0.10f * s, bridgeWood.scale(0.7f)),
                ),
                sides = 5,
                center = p,
            )
            for (tier in 0..2) {
                val baseY = (0.38f + tier * 0.48f) * s
                val r = (0.82f - tier * 0.20f) * s
                b.addLathe(
                    rings = listOf(
                        LatheRing(baseY, r, r, pineWorldDark.mix(pineWorldTop, tier * 0.25f)),
                        LatheRing(baseY + 0.78f * s, 0.06f, 0.06f, pineWorldTop),
                    ),
                    sides = 6,
                    center = p,
                    radialJitter = 0.14f,
                    seed = seed + idx * 19 + tier * 7,
                )
            }
        }
        return b.buildGpuMesh()
    }

    private fun buildCavernEntranceNode(): GpuMesh {
        val b = LowPolyBuilder()
        // Jagged cliff dome carved with a humid aqua cavern mouth facing south!
        b.addDisplacedIcosphere(
            center = Vec3(0f, 1.35f, -1.35f),
            rx = 3.25f,
            ry = 2.45f,
            rz = 2.35f,
            subdivisions = 1,
            baseColor = slateDeep,
            topColor = mossDamp,
            noiseAmount = 0.26f,
            seed = 777,
            flattenBottom = 0.75f,
        )
        val archPts = (0..10).map { i ->
            val t = i.toFloat() / 10f
            val ang = t * PI.toFloat()
            Vec3(cos(ang) * 1.65f, 0.1f + sin(ang) * 2.15f, 0.25f)
        }
        b.addTubeAlongPoints(
            points = archPts,
            radii = List(11) { 0.42f },
            colors = List(11) { i -> slateMid.mix(crystalCore, sin((i / 10f) * PI.toFloat()) * 0.28f) },
            sides = 6,
            radialJitter = 0.14f,
            seed = 409,
        )
        // Dark humid void mouth inside the arch
        val center = Vec3(0f, 0.95f, -0.05f)
        for (i in 0 until 8) {
            val a0 = (i.toFloat() / 8f) * PI.toFloat()
            val a1 = ((i + 1).toFloat() / 8f) * PI.toFloat()
            b.addTriVertColors(
                center, Rgb.fromHex(0x06131A),
                Vec3(cos(a0) * 1.35f, 0.05f + sin(a0) * 1.75f, -0.05f), Rgb.fromHex(0x134B5E),
                Vec3(cos(a1) * 1.35f, 0.05f + sin(a1) * 1.75f, -0.05f), Rgb.fromHex(0x134B5E),
            )
        }
        // Aqua glowing crystals flanking the entrance
        for (sx in listOf(-2.05f, 2.05f)) {
            b.addDiamond(Vec3(sx, 0.85f, 0.45f), r = 0.26f, h = 1.15f, color = crystalCore, sides = 5)
            b.addDiamond(Vec3(sx * 0.82f, 0.55f, 0.85f), r = 0.18f, h = 0.72f, color = crystalDeep, sides = 5)
        }
        return b.buildGpuMesh()
    }

    private fun buildBeaconRing(): GpuMesh {
        val b = LowPolyBuilder()
        val segs = 20
        val rIn = 1.65f
        val rOut = 2.05f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            b.addQuad(
                Vec3(cos(a0) * rIn, 0.08f, sin(a0) * rIn),
                Vec3(cos(a1) * rIn, 0.08f, sin(a1) * rIn),
                Vec3(cos(a1) * rOut, 0.08f, sin(a1) * rOut),
                Vec3(cos(a0) * rOut, 0.08f, sin(a0) * rOut),
                color = crystalCore,
                alpha = 0.72f,
                colorJitter = 0f,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildCavernFloorTile(tileSize: Float): GpuMesh {
        val b = LowPolyBuilder()
        // Exact tile footprint with zero overlap to eliminate Z-fighting flicker across all 3 cavern floors!
        val h = tileSize * 0.5005f
        b.addQuad(
            Vec3(-h, 0f, -h),
            Vec3(h, 0f, -h),
            Vec3(h, 0f, h),
            Vec3(-h, 0f, h),
            color = slateDeep.mix(slateMid, 0.45f),
            colorJitter = 0.035f,
        )
        // Low-relief wet limestone stepping stones embedded cleanly above y = 0
        for (k in 0..2) {
            val ox = (hashFloat(k * 17 + 3) - 0.5f) * tileSize * 0.46f
            val oz = (hashFloat(k * 29 + 11) - 0.5f) * tileSize * 0.46f
            val w = (0.48f + hashFloat(k * 13) * 0.24f) * 2f
            val d = (0.42f + hashFloat(k * 7) * 0.22f) * 2f
            b.addBeveledPlate(
                center = Vec3(ox, 0.024f + k * 0.002f, oz),
                widthBottom = w, widthTop = w * 0.86f,
                depthBottom = d, depthTop = d * 0.86f,
                height = 0.036f, bevel = 0.014f,
                color = slateWet.mix(mossDamp, if (k == 1) 0.30f else 0.12f),
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildCavernWallCluster(tileSize: Float, seed: Int): GpuMesh {
        val b = LowPolyBuilder()
        val r = tileSize * 0.51f
        // Main jagged limestone cavern pillar kept cleanly within tile bounds so corridors stay crisp
        b.addLathe(
            rings = listOf(
                LatheRing(0f, r * 1.02f, r * 0.96f, slateDeep),
                LatheRing(2.2f, r * 0.90f, r * 0.86f, slateMid),
                LatheRing(4.8f, r * 0.78f, r * 0.82f, slateWet.mix(mossDamp, 0.22f)),
                LatheRing(6.6f, r * 0.98f, r * 0.94f, slateDeep),
            ),
            sides = 7,
            radialJitter = 0.12f,
            seed = seed,
        )
        // Subtle tucked mossy boulder buttresses (never jutting into walkable floor!)
        for (k in 0..1) {
            val ang = hashFloat(seed + k * 53) * 2f * PI.toFloat()
            b.addDisplacedIcosphere(
                center = Vec3(cos(ang) * r * 0.34f, 0.85f + k * 0.55f, sin(ang) * r * 0.34f),
                rx = r * 0.42f, ry = 1.15f, rz = r * 0.40f,
                subdivisions = 1,
                baseColor = slateMid,
                topColor = mossDamp,
                noiseAmount = 0.18f,
                seed = seed + 17 + k * 31,
                flattenBottom = 0.55f,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildStalagmite(seed: Int): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(0f, 0.62f, 0.58f, slateDeep),
                LatheRing(0.85f, 0.40f, 0.36f, slateMid),
                LatheRing(1.85f, 0.18f, 0.16f, slateWet),
                LatheRing(2.45f, 0.04f, 0.04f, archGoldTrim),
            ),
            sides = 6,
            radialJitter = 0.18f,
            seed = seed,
        )
        return b.buildGpuMesh()
    }

    private fun buildCrystalCluster(seed: Int): GpuMesh {
        val b = LowPolyBuilder()
        val spires = listOf(
            Triple(Vec3(0f, 0f, 0f), 0.26f, 1.45f),
            Triple(Vec3(-0.34f, 0f, 0.18f), 0.18f, 0.95f),
            Triple(Vec3(0.30f, 0f, -0.14f), 0.20f, 1.12f),
        )
        for ((idx, sp) in spires.withIndex()) {
            val (p, r, h) = sp
            b.addLathe(
                rings = listOf(
                    LatheRing(0f, r, r, crystalDeep),
                    LatheRing(h * 0.72f, r * 0.78f, r * 0.72f, crystalCore),
                    LatheRing(h, 0.02f, 0.02f, Rgb.fromHex(0xC9FBFF)),
                ),
                sides = 5,
                center = p,
                radialJitter = 0.08f,
                seed = seed + idx * 13,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildWaterPool(): GpuMesh {
        val b = LowPolyBuilder()
        val segs = 12
        val center = Vec3(0f, 0.04f, 0f)
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            val r0 = 1.45f + (hashFloat(i * 19 + 5) - 0.5f) * 0.42f
            val r1 = 1.45f + (hashFloat(((i + 1) % segs) * 19 + 5) - 0.5f) * 0.42f
            b.addTriVertColors(
                center, crystalCore.mix(poolGlow, 0.35f),
                Vec3(cos(a1) * r1, 0.04f, sin(a1) * r1), poolGlow,
                Vec3(cos(a0) * r0, 0.04f, sin(a0) * r0), poolGlow,
                alpha = 0.74f,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildCavernBattleArenaFloor(): GpuMesh {
        val b = LowPolyBuilder()
        val segs = 28
        val innerR = 9.5f
        val outerR = 23.0f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            val col = slateDeep.mix(slateMid, if (i % 2 == 0) 0.55f else 0.32f)
            b.addTri(Vec3.ZERO, Vec3(cos(a1) * innerR, 0f, sin(a1) * innerR), Vec3(cos(a0) * innerR, 0f, sin(a0) * innerR), col)
            b.addQuad(
                Vec3(cos(a0) * innerR, 0f, sin(a0) * innerR),
                Vec3(cos(a1) * innerR, 0f, sin(a1) * innerR),
                Vec3(cos(a1) * outerR, 0.12f, sin(a1) * outerR),
                Vec3(cos(a0) * outerR, 0.12f, sin(a0) * outerR),
                color = slateDeep.mix(mossDamp, 0.25f),
            )
        }
        // Subtle wet tactical ring plates around the Grandia clearing
        for (k in 0 until 12) {
            val ang = (k.toFloat() / 12f) * (2f * PI.toFloat())
            b.addBeveledPlate(
                center = Vec3(cos(ang) * 7.8f, 0.03f, sin(ang) * 7.8f),
                widthBottom = 1.44f,
                widthTop = 1.24f,
                depthBottom = 1.04f,
                depthTop = 0.88f,
                height = 0.05f,
                bevel = 0.018f,
                color = slateWet,
            )
        }
        return b.buildGpuMesh()
    }
}
