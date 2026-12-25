package com.example.game.geometry

import com.example.game.math.Rgb
import com.example.game.math.Vec3
import com.example.game.math.hashFloat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class HighlandWorldMeshes(
    val valleyMistSea: GpuMesh,
    val terrainPlateau: GpuMesh,
    val limestoneRoads: GpuMesh,
    val alpineRiverAndBridges: GpuMesh,
    val cavernExitNode: GpuMesh,
    val snowPeakCluster: GpuMesh,
    val alpinePineCluster: GpuMesh,
    val windmillTower: GpuMesh,
    val windmillBlades: GpuMesh,
    val cloudPuff: GpuMesh,
) {
    fun release() {
        valleyMistSea.release()
        terrainPlateau.release()
        limestoneRoads.release()
        alpineRiverAndBridges.release()
        cavernExitNode.release()
        snowPeakCluster.release()
        alpinePineCluster.release()
        windmillTower.release()
        windmillBlades.release()
        cloudPuff.release()
    }
}

/**
 * Separate sunlit alpine World Map region ("Planalto das Montanhas Altas")
 * reached ONLY after emerging through the sunlit Floor 3 exit of Caverna Úmida!
 * Strictly zero whole cubes — every asset uses faceted lathes, displaced icospheres,
 * organic tubes, beveled flagstones, and layered pine fronds.
 */
object HighlandWorldMapBuilder {
    private val mistDeep = Rgb.fromHex(0x6D9EB8)
    private val mistLight = Rgb.fromHex(0xA9CFEA)
    private val cliffDark = Rgb.fromHex(0x3D4954)
    private val cliffMid = Rgb.fromHex(0x5B6975)
    private val cliffLight = Rgb.fromHex(0x7D8B96)
    private val meadowLow = Rgb.fromHex(0x3E7D44)
    private val meadowSun = Rgb.fromHex(0x5E9E4C)
    private val alpineMoss = Rgb.fromHex(0x4E8254)
    private val snowPure = Rgb.fromHex(0xEEF5FA)
    private val snowShade = Rgb.fromHex(0xBFD0DE)
    private val roadStone = Rgb.fromHex(0xC2B295)
    private val roadTrim = Rgb.fromHex(0x9C8F78)
    private val riverTurq = Rgb.fromHex(0x3DBAD9)
    private val riverFoam = Rgb.fromHex(0xD8F4FC)
    private val pineDark = Rgb.fromHex(0x1E4A36)
    private val pineSun = Rgb.fromHex(0x3A7A4E)
    private val timberMid = Rgb.fromHex(0x6E492D)
    private val plasterWarm = Rgb.fromHex(0xD9CBB0)
    private val roofWarm = Rgb.fromHex(0x8C3D32)
    private val clothSail = Rgb.fromHex(0xF0E6D0)
    private val sunGold = Rgb.fromHex(0xFFE07D)

    fun buildAll(): HighlandWorldMeshes = HighlandWorldMeshes(
        valleyMistSea = buildValleyMistSea(),
        terrainPlateau = buildTerrainPlateau(),
        limestoneRoads = buildLimestoneRoads(),
        alpineRiverAndBridges = buildAlpineRiverAndBridges(),
        cavernExitNode = buildSunlitCavernExitNode(),
        snowPeakCluster = buildSnowPeakCluster(),
        alpinePineCluster = buildAlpinePineCluster(),
        windmillTower = buildWindmillTower(),
        windmillBlades = buildWindmillBlades(),
        cloudPuff = buildCloudPuff(),
    )

    private fun buildValleyMistSea(): GpuMesh {
        val b = LowPolyBuilder()
        val segs = 24
        val outerR = 88f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            val col = if (i % 2 == 0) mistDeep else mistLight.mix(mistDeep, 0.55f)
            b.addTri(
                Vec3(0f, -2.6f, 0f),
                Vec3(cos(a1) * outerR, -2.6f, sin(a1) * outerR),
                Vec3(cos(a0) * outerR, -2.6f, sin(a0) * outerR),
                col,
                colorJitter = 0.02f,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildTerrainPlateau(): GpuMesh {
        val b = LowPolyBuilder()
        // Expansive sunlit highland massif rising out of cloud sea
        b.addLathe(
            rings = listOf(
                LatheRing(-3.0f, 34.5f, 32.5f, cliffDark),
                LatheRing(-1.1f, 29.8f, 28.4f, cliffMid),
                LatheRing(-0.20f, 26.8f, 25.4f, cliffLight),
                LatheRing(0.0f, 25.5f, 24.2f, meadowLow),
            ),
            sides = 26,
            radialJitter = 0.065f,
            seed = 311,
        )
        // Sun-drenched rolling highland meadow top surface
        val segs = 26
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            val r0 = 25.5f * (1f + (hashFloat(311 * 73 + 62 + i * 17) - 0.5f) * 0.13f)
            val r1 = 25.5f * (1f + (hashFloat(311 * 73 + 62 + ((i + 1) % segs) * 17) - 0.5f) * 0.13f)
            val rz0 = 24.2f * (1f + (hashFloat(311 * 73 + 62 + i * 17) - 0.5f) * 0.13f)
            val rz1 = 24.2f * (1f + (hashFloat(311 * 73 + 62 + ((i + 1) % segs) * 17) - 0.5f) * 0.13f)
            val col = meadowLow.mix(meadowSun, if (i % 3 == 0) 0.78f else 0.42f)
            b.addTri(Vec3(0f, 0.02f, 0f), Vec3(cos(a1) * r1, 0.02f, sin(a1) * rz1), Vec3(cos(a0) * r0, 0.02f, sin(a0) * rz0), col)
        }
        // Raised rocky citadel terrace in the north supporting Cidadela de Alta Pedra (1.6, 0, -13.8)
        b.addLathe(
            rings = listOf(
                LatheRing(0.0f, 10.6f, 8.8f, cliffDark, offsetX = 1.6f, offsetZ = -14.2f),
                LatheRing(0.28f, 9.2f, 7.6f, cliffMid, offsetX = 1.6f, offsetZ = -14.2f),
                LatheRing(0.42f, 8.4f, 6.9f, alpineMoss.mix(cliffLight, 0.45f), offsetX = 1.6f, offsetZ = -14.2f),
            ),
            sides = 14,
            radialJitter = 0.08f,
            seed = 401,
        )
        // Southwest cliff backing behind the sunlit Cavern Floor 3 exit
        b.addDisplacedIcosphere(
            center = Vec3(-17.8f, 0.4f, 15.2f),
            rx = 5.4f, ry = 3.8f, rz = 4.6f,
            subdivisions = 1,
            baseColor = cliffDark,
            topColor = meadowLow,
            noiseAmount = 0.24f,
            seed = 419,
            flattenBottom = 0.55f,
        )
        // Gentle eastern meadow hillock framing Vila de Cinzabruna
        b.addDisplacedIcosphere(
            center = Vec3(17.5f, 0.1f, 10.5f),
            rx = 4.8f, ry = 2.0f, rz = 4.2f,
            subdivisions = 1,
            baseColor = meadowLow,
            topColor = meadowSun,
            noiseAmount = 0.18f,
            seed = 433,
            flattenBottom = 0.6f,
        )
        return b.buildGpuMesh()
    }

    private fun buildLimestoneRoads(): GpuMesh {
        val b = LowPolyBuilder()
        fun addRoad(pts: List<Vec3>) {
            for (seg in 0 until pts.size - 1) {
                val a = pts[seg]
                val c = pts[seg + 1]
                val sub = 6
                for (i in 0 until sub) {
                    val t = i.toFloat() / sub
                    val p = a + (c - a) * t
                    b.addBeveledPlate(
                        center = Vec3(p.x, 0.05f, p.z),
                        widthBottom = 2.15f, widthTop = 1.88f,
                        depthBottom = 1.90f, depthTop = 1.68f,
                        height = 0.08f, bevel = 0.03f,
                        color = roadStone.mix(roadTrim, (i % 2) * 0.24f),
                    )
                }
            }
        }
        // Sunlit Cavern Exit (-14.2, 12.6) -> Valley Crossroads (-1.5, 9.2) -> Vila de Cinzabruna (10.8, 8.6)
        addRoad(
            listOf(
                Vec3(-14.2f, 0f, 12.6f),
                Vec3(-8.4f, 0f, 11.4f),
                Vec3(-1.5f, 0f, 9.2f),
                Vec3(5.2f, 0f, 9.0f),
                Vec3(10.8f, 0f, 8.6f),
            ),
        )
        // Highland ascent: Crossroads (-1.5, 9.2) -> Stone Bridge -> Cidadela de Alta Pedra (1.6, -13.8)
        addRoad(
            listOf(
                Vec3(-1.5f, 0f, 9.2f),
                Vec3(-4.2f, 0f, 2.0f),
                Vec3(-2.6f, 0f, -4.8f),
                Vec3(1.6f, 0f, -13.8f),
            ),
        )
        // Scenic ridge trail: Vila de Cinzabruna (10.8, 8.6) -> East Bridge -> Cidadela (1.6, -13.8)
        addRoad(
            listOf(
                Vec3(10.8f, 0f, 8.6f),
                Vec3(10.2f, 0f, 0.5f),
                Vec3(7.4f, 0f, -7.2f),
                Vec3(1.6f, 0f, -13.8f),
            ),
        )
        return b.buildGpuMesh()
    }

    private fun buildAlpineRiverAndBridges(): GpuMesh {
        val b = LowPolyBuilder()
        val segs = 22
        for (i in 0 until segs) {
            val t0 = i.toFloat() / segs
            val t1 = (i + 1).toFloat() / segs
            val x0 = -24.5f + t0 * 49.0f
            val x1 = -24.5f + t1 * 49.0f
            val z0 = -2.2f + sin(t0 * PI.toFloat() * 1.9f) * 2.4f
            val z1 = -2.2f + sin(t1 * PI.toFloat() * 1.9f) * 2.4f
            b.addQuad(
                Vec3(x0, 0.06f, z0 - 1.35f),
                Vec3(x1, 0.06f, z1 - 1.35f),
                Vec3(x1, 0.06f, z1 + 1.35f),
                Vec3(x0, 0.06f, z0 + 1.35f),
                color = riverTurq.mix(riverFoam, if (i % 4 == 0) 0.35f else 0.06f),
                alpha = 0.88f,
                colorJitter = 0.03f,
            )
        }
        // Cascading waterfall pouring off the northern ridge into the eastern river bend
        b.addBeveledPlate(Vec3(18.5f, 2.2f, -3.5f), 2.8f, 2.4f, 0.7f, 0.5f, 4.4f, 0.14f, riverTurq)
        b.addDisplacedIcosphere(Vec3(18.5f, 0.25f, -2.6f), 2.0f, 0.55f, 1.5f, 0, riverFoam, riverFoam, 0.22f, seed = 463)

        // Two arched gray-stone bridges crossing the alpine river
        for ((bx, bz) in listOf(-3.4f to -1.2f, 9.6f to -3.6f)) {
            for (p in -2..2) {
                val z = bz + p * 0.65f
                val archY = 0.18f + (1f - (p * p) / 6f) * 0.28f
                b.addBeveledPlate(
                    center = Vec3(bx, archY, z),
                    widthBottom = 2.95f, widthTop = 2.75f,
                    depthBottom = 0.62f, depthTop = 0.54f,
                    height = 0.14f, bevel = 0.04f,
                    color = cliffLight,
                )
            }
            for (sx in listOf(bx - 1.42f, bx + 1.42f)) {
                b.addTubeAlongPoints(
                    points = listOf(Vec3(sx, 0.1f, bz - 1.55f), Vec3(sx, 0.88f, bz), Vec3(sx, 0.1f, bz + 1.55f)),
                    radii = listOf(0.11f, 0.12f, 0.11f),
                    colors = listOf(cliffMid, cliffLight, cliffMid),
                    sides = 5,
                )
            }
        }
        return b.buildGpuMesh()
    }

    private fun buildSunlitCavernExitNode(): GpuMesh {
        val b = LowPolyBuilder()
        // Natural rock mound with wide sunlit archway facing NE toward the valley road
        b.addDisplacedIcosphere(
            center = Vec3(0f, 1.15f, -0.75f),
            rx = 2.85f, ry = 2.15f, rz = 2.0f,
            subdivisions = 1,
            baseColor = cliffDark,
            topColor = meadowLow,
            noiseAmount = 0.22f,
            seed = 509,
            flattenBottom = 0.5f,
        )
        for (i in 0..8) {
            val ang = (i.toFloat() / 8f) * PI.toFloat()
            b.addDisplacedIcosphere(
                Vec3(cos(ang) * 1.48f, 0.25f + sin(ang) * 1.65f, 0.45f),
                0.48f, 0.44f, 0.42f, 0, cliffMid, cliffLight, 0.18f, seed = 521 + i * 11,
            )
        }
        // Bright sunlit inner glow disk
        b.addLathe(
            listOf(LatheRing(0.15f, 1.10f, 0.22f, sunGold), LatheRing(1.55f, 0.92f, 0.16f, sunGold)),
            8, Vec3(0f, 0f, 0.35f),
        )
        return b.buildGpuMesh()
    }

    private fun buildSnowPeakCluster(): GpuMesh {
        val b = LowPolyBuilder()
        val peaks = listOf(
            Triple(Vec3(0f, 0f, 0f), 3.1f, 7.6f),
            Triple(Vec3(-2.4f, 0f, 1.0f), 2.1f, 5.2f),
            Triple(Vec3(2.3f, 0f, 0.8f), 2.25f, 5.6f),
        )
        for ((idx, peak) in peaks.withIndex()) {
            val (center, r, h) = peak
            b.addLathe(
                rings = listOf(
                    LatheRing(0f, r, r * 0.92f, cliffDark),
                    LatheRing(h * 0.48f, r * 0.62f, r * 0.58f, cliffMid),
                    LatheRing(h * 0.68f, r * 0.42f, r * 0.40f, snowShade),
                    LatheRing(h * 0.94f, r * 0.14f, r * 0.14f, snowPure),
                    LatheRing(h, 0.06f, 0.06f, snowPure),
                ),
                sides = 7,
                center = center,
                radialJitter = 0.16f,
                seed = 601 + idx * 31,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildAlpinePineCluster(): GpuMesh {
        val b = LowPolyBuilder()
        val trees = listOf(
            Triple(0f, 0f, 1.0f),
            Triple(-1.1f, 0.65f, 0.82f),
            Triple(1.05f, 0.52f, 0.88f),
            Triple(0.18f, -1.0f, 0.78f),
        )
        for ((idx, tr) in trees.withIndex()) {
            val s = tr.third
            b.addLathe(listOf(LatheRing(0f, 0.16f * s, 0.16f * s, timberMid), LatheRing(0.95f * s, 0.10f * s, 0.10f * s, timberMid)), 5, Vec3(tr.first, 0f, tr.second))
            b.addPineFrondTier(0.65f * s, 0.85f * s, 0.52f * s, 0.95f * s, 0.18f * s, 6, pineSun, pineDark, idx * 0.4f, 641 + idx * 13)
            b.addPineFrondTier(1.32f * s, 0.62f * s, 0.36f * s, 0.88f * s, 0.14f * s, 6, pineSun.mix(snowShade, 0.28f), pineDark, idx * 0.6f, 653 + idx * 13)
        }
        return b.buildGpuMesh()
    }

    private fun buildWindmillTower(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(0f, 1.05f, 1.05f, cliffMid),
                LatheRing(0.75f, 0.95f, 0.95f, plasterWarm),
                LatheRing(2.45f, 0.68f, 0.68f, plasterWarm),
                LatheRing(2.60f, 0.88f, 0.88f, roofWarm),
                LatheRing(3.45f, 0.08f, 0.08f, roofWarm),
            ),
            sides = 8,
        )
        return b.buildGpuMesh()
    }

    private fun buildWindmillBlades(): GpuMesh {
        val b = LowPolyBuilder()
        for (i in 0..3) {
            val ang = i * (PI.toFloat() * 0.5f)
            val dx = cos(ang)
            val dy = sin(ang)
            b.addTubeAlongPoints(
                points = listOf(Vec3(0f, 0f, 0f), Vec3(dx * 1.85f, dy * 1.85f, 0f)),
                radii = listOf(0.055f, 0.042f),
                colors = listOf(timberMid, timberMid),
                sides = 4,
            )
            // Angled cloth sail vane
            val nx = -dy * 0.28f
            val ny = dx * 0.28f
            b.addQuad(
                Vec3(dx * 0.45f, dy * 0.45f, 0.03f),
                Vec3(dx * 1.80f, dy * 1.80f, 0.03f),
                Vec3(dx * 1.80f + nx, dy * 1.80f + ny, 0.06f),
                Vec3(dx * 0.45f + nx, dy * 0.45f + ny, 0.06f),
                color = clothSail,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildCloudPuff(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDisplacedIcosphere(Vec3(0f, 0f, 0f), 2.4f, 0.72f, 1.5f, 1, snowShade, snowPure, 0.16f, seed = 701)
        b.addDisplacedIcosphere(Vec3(-1.8f, -0.15f, 0.2f), 1.6f, 0.55f, 1.15f, 0, snowShade, snowPure, 0.15f, seed = 709)
        b.addDisplacedIcosphere(Vec3(1.75f, -0.10f, -0.2f), 1.7f, 0.60f, 1.25f, 0, snowShade, snowPure, 0.14f, seed = 719)
        return b.buildGpuMesh()
    }
}
