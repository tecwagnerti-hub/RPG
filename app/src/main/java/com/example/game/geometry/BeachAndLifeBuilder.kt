package com.example.game.geometry

import com.example.game.math.Rgb
import com.example.game.math.Vec3
import com.example.game.math.hashFloat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class BeachAndLifeMeshes(
    val cliffWall: GpuMesh,
    val beachTerrain: GpuMesh,
    val oceanPlane: GpuMesh,
    val foamRibbon: GpuMesh,
    val driftwood: GpuMesh,
    val coastalBoulder: GpuMesh,
    val seaShell: GpuMesh,
    val coastalTree: GpuMesh,
    val forestArchway: GpuMesh,
    val fallenSword: GpuMesh,
    val targetArrow: GpuMesh,
    val owlBody: GpuMesh,
    val owlWingLeft: GpuMesh,
    val owlWingRight: GpuMesh,
    val batBody: GpuMesh,
    val batWingLeft: GpuMesh,
    val batWingRight: GpuMesh,
    val insectMote: GpuMesh,
) {
    fun release() {
        cliffWall.release()
        beachTerrain.release()
        oceanPlane.release()
        foamRibbon.release()
        driftwood.release()
        coastalBoulder.release()
        seaShell.release()
        coastalTree.release()
        forestArchway.release()
        fallenSword.release()
        targetArrow.release()
        owlBody.release()
        owlWingLeft.release()
        owlWingRight.release()
        batBody.release()
        batWingLeft.release()
        batWingRight.release()
        insectMote.release()
    }
}

/**
 * Procedural low-poly meshes for the Beach Opening (towering cliff, shoreline, ocean,
 * forest edge, entry archway, fallen greatsword), Grandia-style 3D battle target arrow,
 * and subtle nocturnal forest life (owl, bat, tiny insects).
 * Zero plain whole cubes used anywhere.
 */
object BeachAndLifeBuilder {

    fun buildAll(): BeachAndLifeMeshes = BeachAndLifeMeshes(
        cliffWall = buildCliffWall(),
        beachTerrain = buildBeachTerrain(),
        oceanPlane = buildOceanPlane(),
        foamRibbon = buildFoamRibbon(),
        driftwood = buildDriftwood(),
        coastalBoulder = buildCoastalBoulder(),
        seaShell = buildSeaShell(),
        coastalTree = buildCoastalTree(),
        forestArchway = buildForestArchway(),
        fallenSword = buildFallenSword(),
        targetArrow = buildTargetArrow(),
        owlBody = buildOwlBody(),
        owlWingLeft = buildOwlWing(isLeft = true),
        owlWingRight = buildOwlWing(isLeft = false),
        batBody = buildBatBody(),
        batWingLeft = buildBatWing(isLeft = true),
        batWingRight = buildBatWing(isLeft = false),
        insectMote = buildInsectMote(),
    )

    private fun buildCliffWall(): GpuMesh {
        val b = LowPolyBuilder()
        val rockDark = Rgb(0.24f, 0.22f, 0.21f)
        val rockMid = Rgb(0.36f, 0.31f, 0.27f)
        val rockWarm = Rgb(0.47f, 0.39f, 0.31f)
        val cliffMoss = Rgb(0.18f, 0.29f, 0.19f)

        // Towering vertiginous stratified coastal cliff rising 48m above the deserted beach
        val cols = 18
        val rows = 14
        val width = 44f
        val maxH = 48f
        val grid = Array(rows + 1) { r ->
            val v = r.toFloat() / rows
            Array(cols + 1) { c ->
                val u = c.toFloat() / cols
                val x = (u - 0.5f) * width
                val arch = 1f - ((u - 0.5f) * 2f) * ((u - 0.5f) * 2f) * 0.20f
                val hBase = v * maxH * (0.88f + 0.14f * sin(u * 9.5f)) * arch
                val crag = (hashFloat(r * 53 + c * 31 + 19) - 0.5f) * 2.1f
                val ledge = sin(v * 16f + u * 3f) * 1.15f
                val z = -v * 5.2f + crag + ledge + kotlin.math.abs(u - 0.5f) * 5.8f
                Vec3(x, (hBase + (hashFloat(r * 17 + c * 43) - 0.5f) * 0.75f).coerceAtLeast(-1f), z)
            }
        }

        for (r in 0 until rows) {
            val v = r.toFloat() / rows
            for (c in 0 until cols) {
                val p0 = grid[r][c]
                val p1 = grid[r][c + 1]
                val p2 = grid[r + 1][c + 1]
                val p3 = grid[r + 1][c]
                val baseCol = when {
                    v < 0.18f -> rockDark.mix(rockMid, v / 0.18f)
                    v < 0.62f -> rockMid.mix(rockWarm, (v - 0.18f) / 0.44f)
                    else -> rockWarm.mix(rockMid.scale(0.85f), (v - 0.62f) / 0.38f)
                }
                b.addTriTopBlended(p0, p1, p2, baseCol, cliffMoss, topThreshold = 0.60f, colorJitter = 0.045f)
                b.addTriTopBlended(p0, p2, p3, baseCol, cliffMoss, topThreshold = 0.60f, colorJitter = 0.045f)
            }
        }

        // Dramatic rock buttresses & mid-cliff ledges matching the flashback hero bounce heights
        val spurs = listOf(
            Triple(-12.5f, 0.2f, 2.5f),
            Triple(-5.0f, 0.1f, 3.0f),
            Triple(2.8f, 0.0f, 2.6f),
            Triple(10.8f, 0.3f, 2.2f),
            Triple(-8.2f, 10.5f, 2.2f), // Lower impact outcrop (~9-11m)
            Triple(4.8f, 12.2f, 1.9f),
            Triple(-2.6f, 21.8f, 2.4f), // Mid-cliff impact ledge (~21-22m)
            Triple(7.2f, 25.5f, 1.8f),
            Triple(-9.4f, 33.8f, 2.0f),
        )
        spurs.forEachIndexed { idx, (sx, sy, sz) ->
            b.addDisplacedIcosphere(
                center = Vec3(sx, sy + 2.6f, sz * 0.45f),
                rx = 2.8f + (idx % 3) * 0.72f,
                ry = if (idx in 4..7) 2.2f else 4.8f + (idx % 2) * 1.6f,
                rz = 2.6f,
                subdivisions = 1,
                baseColor = if (idx % 2 == 0) rockMid else rockDark,
                topColor = cliffMoss,
                noiseAmount = 0.24f,
                seed = 71 + idx * 17,
                flattenBottom = 0.25f,
            )
        }

        // High overhanging plateau rim shelf where the flashback starts (y ~ 44m)
        for (i in 0..8) {
            val x = -16f + i * 4f
            b.addDisplacedIcosphere(
                center = Vec3(x, maxH * 0.90f + sin(i * 1.15f) * 0.9f, -4.4f),
                rx = 3.5f,
                ry = 1.9f,
                rz = 3.6f,
                subdivisions = 1,
                baseColor = rockWarm.scale(0.86f),
                topColor = cliffMoss,
                noiseAmount = 0.22f,
                seed = 150 + i * 11,
                flattenBottom = 0.3f,
            )
        }

        // Talus / fallen stones at cliff base where the hero rolled
        for (i in 0..10) {
            val u = i / 10f
            val x = -13f + u * 26f + (hashFloat(i * 37) - 0.5f) * 1.8f
            val z = 1.8f + hashFloat(i * 71) * 2.5f
            val rad = 0.6f + hashFloat(i * 23) * 0.95f
            b.addDisplacedIcosphere(
                center = Vec3(x, rad * 0.35f, z),
                rx = rad * 1.25f,
                ry = rad * 0.72f,
                rz = rad,
                subdivisions = 1,
                baseColor = rockDark.mix(rockMid, hashFloat(i * 13)),
                topColor = rockWarm.scale(0.9f),
                noiseAmount = 0.24f,
                seed = 210 + i * 13,
                flattenBottom = 0.42f,
            )
        }

        return b.buildGpuMesh()
    }

    private fun buildBeachTerrain(): GpuMesh {
        val b = LowPolyBuilder()
        val drySand = Rgb(0.74f, 0.65f, 0.49f)
        val warmSand = Rgb(0.67f, 0.56f, 0.40f)
        val wetSand = Rgb(0.45f, 0.38f, 0.29f)
        val grassEdge = Rgb(0.22f, 0.33f, 0.20f)
        val pathSand = Rgb(0.60f, 0.51f, 0.38f)

        // Beach stretches X: -18..+24 (left cliff -> right forest gate)
        // Z: -14 (cliff/forest back) to +16 (sloping into sea)
        val cols = 28
        val rows = 20
        val xMin = -18f; val xMax = 24f
        val zMin = -14f; val zMax = 16f

        val grid = Array(rows + 1) { r ->
            val v = r.toFloat() / rows
            val z = zMin + v * (zMax - zMin)
            Array(cols + 1) { c ->
                val u = c.toFloat() / cols
                val x = xMin + u * (xMax - xMin)
                // Gentle slope downward toward sea (+Z)
                var y = when {
                    z < -4f -> 0.55f + (-4f - z) * 0.09f
                    z < 6.5f -> 0.08f + (6.5f - z) * 0.045f
                    else -> -0.02f - (z - 6.5f) * 0.16f
                }
                // Soft low-poly coastal dunes & organic ripples
                y += sin(x * 0.24f + z * 0.19f) * 0.12f
                y += (hashFloat(r * 41 + c * 29 + 5) - 0.5f) * 0.07f
                // Keep playable central strip relatively flat
                val pathZ = -1.2f + sin(x * 0.14f) * 1.1f
                val distPath = kotlin.math.abs(z - pathZ)
                if (distPath < 3.2f && x in -8f..20f) {
                    y = y * 0.35f + 0.03f
                }
                Vec3(x, y, z)
            }
        }

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val p0 = grid[r][c]
                val p1 = grid[r][c + 1]
                val p2 = grid[r + 1][c + 1]
                val p3 = grid[r + 1][c]
                val midX = (p0.x + p2.x) * 0.5f
                val midZ = (p0.z + p2.z) * 0.5f
                val pathZ = -1.2f + sin(midX * 0.14f) * 1.1f
                val col = when {
                    midZ > 6.6f -> wetSand
                    midZ > 4.6f -> warmSand.mix(wetSand, (midZ - 4.6f) / 2.0f)
                    midZ < -5.8f && midX > -4f -> grassEdge.mix(warmSand, 0.22f)
                    midZ < -4.2f && midX > 2f -> warmSand.mix(grassEdge, (-4.2f - midZ) / 2.0f)
                    kotlin.math.abs(midZ - pathZ) < 1.6f && midX in -6f..21f -> pathSand.mix(drySand, 0.35f)
                    else -> drySand.mix(warmSand, hashFloat(r * 17 + c * 31) * 0.55f)
                }
                val flip = (r + c) % 2 == 0
                if (flip) {
                    b.addTri(p0, p2, p1, col, 1f, 0.028f)
                    b.addTri(p0, p3, p2, col, 1f, 0.028f)
                } else {
                    b.addTri(p0, p3, p1, col, 1f, 0.028f)
                    b.addTri(p1, p3, p2, col, 1f, 0.028f)
                }
            }
        }
        return b.buildGpuMesh()
    }

    private fun buildOceanPlane(): GpuMesh {
        val b = LowPolyBuilder()
        val deepSea = Rgb(0.08f, 0.20f, 0.31f)
        val shallowSea = Rgb(0.16f, 0.38f, 0.48f)
        val crestSea = Rgb(0.24f, 0.48f, 0.58f)

        val cols = 22
        val rows = 14
        val xMin = -42f; val xMax = 48f
        val zMin = 5.4f; val zMax = 42f
        val grid = Array(rows + 1) { r ->
            val v = r.toFloat() / rows
            val z = zMin + v * (zMax - zMin)
            Array(cols + 1) { c ->
                val u = c.toFloat() / cols
                val x = xMin + u * (xMax - xMin)
                val wave = sin(x * 0.35f + z * 0.65f) * 0.14f + cos(x * 0.22f - z * 0.42f) * 0.09f
                Vec3(x, -0.18f + wave, z)
            }
        }
        for (r in 0 until rows) {
            val v = r.toFloat() / rows
            for (c in 0 until cols) {
                val p0 = grid[r][c]
                val p1 = grid[r][c + 1]
                val p2 = grid[r + 1][c + 1]
                val p3 = grid[r + 1][c]
                val col = when {
                    v < 0.22f -> shallowSea.mix(crestSea, (hashFloat(r * 19 + c * 7) * 0.45f))
                    v < 0.58f -> shallowSea.mix(deepSea, (v - 0.22f) / 0.36f)
                    else -> deepSea
                }
                b.addTri(p0, p2, p1, col, 0.90f, 0.025f)
                b.addTri(p0, p3, p2, col, 0.90f, 0.025f)
            }
        }
        return b.buildGpuMesh()
    }

    private fun buildFoamRibbon(): GpuMesh {
        val b = LowPolyBuilder()
        val foamCol = Rgb(0.84f, 0.92f, 0.95f)
        val segs = 28
        for (i in 0 until segs) {
            val u0 = i.toFloat() / segs
            val u1 = (i + 1).toFloat() / segs
            val x0 = -24f + u0 * 52f
            val x1 = -24f + u1 * 52f
            val zOff0 = sin(x0 * 0.32f) * 0.45f
            val zOff1 = sin(x1 * 0.32f) * 0.45f
            val w0 = 0.55f + 0.32f * sin(x0 * 0.7f + 0.8f)
            val w1 = 0.55f + 0.32f * sin(x1 * 0.7f + 0.8f)
            b.addQuad(
                Vec3(x0, 0.03f, 6.2f + zOff0),
                Vec3(x1, 0.03f, 6.2f + zOff1),
                Vec3(x1, 0.02f, 6.2f + zOff1 + w1),
                Vec3(x0, 0.02f, 6.2f + zOff0 + w0),
                foamCol,
                alpha = 0.78f,
                colorJitter = 0.02f,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildDriftwood(): GpuMesh {
        val b = LowPolyBuilder()
        val woodLight = Rgb(0.46f, 0.39f, 0.30f)
        val woodDark = Rgb(0.30f, 0.25f, 0.19f)
        b.addTubeAlongPoints(
            points = listOf(
                Vec3(-1.1f, 0.10f, 0.1f),
                Vec3(-0.4f, 0.18f, -0.05f),
                Vec3(0.35f, 0.15f, 0.08f),
                Vec3(1.15f, 0.09f, -0.04f),
            ),
            radii = listOf(0.16f, 0.21f, 0.17f, 0.10f),
            colors = listOf(woodDark, woodLight, woodLight.scale(0.92f), woodDark),
            sides = 6,
            radialJitter = 0.12f,
            seed = 19,
        )
        // Broken side stub
        b.addTubeAlongPoints(
            points = listOf(
                Vec3(-0.2f, 0.18f, -0.04f),
                Vec3(0.18f, 0.36f, -0.35f),
                Vec3(0.45f, 0.44f, -0.52f),
            ),
            radii = listOf(0.11f, 0.07f, 0.03f),
            colors = listOf(woodDark, woodLight, woodDark),
            sides = 5,
            seed = 23,
        )
        return b.buildGpuMesh()
    }

    private fun buildCoastalBoulder(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDisplacedIcosphere(
            center = Vec3(0f, 0.42f, 0f),
            rx = 1.0f,
            ry = 0.68f,
            rz = 0.85f,
            subdivisions = 1,
            baseColor = Rgb(0.32f, 0.30f, 0.28f),
            topColor = Rgb(0.49f, 0.46f, 0.41f),
            noiseAmount = 0.22f,
            seed = 59,
            flattenBottom = 0.45f,
        )
        return b.buildGpuMesh()
    }

    private fun buildSeaShell(): GpuMesh {
        val b = LowPolyBuilder()
        val shellCol = Rgb(0.88f, 0.80f, 0.72f)
        val innerCol = Rgb(0.76f, 0.62f, 0.56f)
        b.addLathe(
            rings = listOf(
                LatheRing(0.0f, 0.04f, 0.04f, innerCol),
                LatheRing(0.05f, 0.12f, 0.09f, shellCol, offsetX = 0.02f),
                LatheRing(0.11f, 0.14f, 0.08f, shellCol.scale(1.06f), offsetX = 0.04f),
                LatheRing(0.16f, 0.06f, 0.04f, innerCol, offsetX = 0.06f),
            ),
            sides = 6,
            seed = 13,
        )
        return b.buildGpuMesh()
    }

    private fun buildCoastalTree(): GpuMesh {
        val b = LowPolyBuilder()
        val bark = Rgb(0.28f, 0.20f, 0.14f)
        val barkLight = Rgb(0.36f, 0.26f, 0.18f)
        val leafDeep = Rgb(0.11f, 0.24f, 0.14f)
        val leafMid = Rgb(0.17f, 0.34f, 0.18f)
        val leafSun = Rgb(0.24f, 0.43f, 0.22f)

        // Slightly wind-swept gnarled coastal pine trunk
        b.addTubeAlongPoints(
            points = listOf(
                Vec3(0f, -0.15f, 0f),
                Vec3(-0.08f, 1.3f, 0.06f),
                Vec3(-0.22f, 2.8f, 0.12f),
                Vec3(-0.18f, 4.4f, 0.05f),
                Vec3(-0.12f, 5.6f, -0.04f),
            ),
            radii = listOf(0.46f, 0.32f, 0.24f, 0.16f, 0.08f),
            colors = listOf(bark, barkLight, bark, barkLight, bark),
            sides = 6,
            radialJitter = 0.14f,
            seed = 31,
        )
        // Exposed root claws
        for (i in 0..3) {
            val ang = i * (PI.toFloat() * 0.5f) + 0.35f
            b.addTubeAlongPoints(
                points = listOf(
                    Vec3(cos(ang) * 0.25f, 0.5f, sin(ang) * 0.25f),
                    Vec3(cos(ang) * 0.72f, 0.08f, sin(ang) * 0.72f),
                    Vec3(cos(ang) * 1.05f, -0.12f, sin(ang) * 1.05f),
                ),
                radii = listOf(0.18f, 0.11f, 0.05f),
                colors = listOf(bark, bark, bark.scale(0.8f)),
                sides = 5,
                seed = 40 + i,
            )
        }
        // Layered jagged evergreen canopy tiers
        b.addPineFrondTier(2.5f, 2.55f, 1.55f, 1.7f, 0.32f, 7, leafMid, leafDeep, twist = 0.1f, seed = 61)
        b.addPineFrondTier(3.7f, 2.10f, 1.25f, 1.6f, 0.26f, 7, leafMid.mix(leafSun, 0.4f), leafDeep, twist = 0.5f, seed = 67)
        b.addPineFrondTier(4.8f, 1.48f, 0.85f, 1.5f, 0.20f, 6, leafSun, leafMid, twist = 0.9f, seed = 73)
        return b.buildGpuMesh()
    }

    private fun buildForestArchway(): GpuMesh {
        val b = LowPolyBuilder()
        val stoneDark = Rgb(0.24f, 0.25f, 0.26f)
        val stoneLight = Rgb(0.40f, 0.40f, 0.38f)
        val moss = Rgb(0.18f, 0.35f, 0.20f)
        val runeCyan = Rgb(0.32f, 0.78f, 0.62f)
        val bark = Rgb(0.24f, 0.17f, 0.12f)

        // Left & right carved stone pillars built from beveled tapered blocks (no raw cubes)
        for (side in listOf(-1f, 1f)) {
            val px = side * 2.15f
            b.addBeveledPlate(Vec3(px, 0.35f, 0f), 1.35f, 1.15f, 1.30f, 1.10f, 0.70f, 0.10f, stoneDark)
            b.addBeveledPlate(Vec3(px, 1.45f, 0f), 1.05f, 0.92f, 1.05f, 0.92f, 1.65f, 0.10f, stoneLight, tiltZ = side * 0.04f)
            b.addBeveledPlate(Vec3(px, 2.85f, 0f), 0.98f, 1.12f, 0.98f, 1.10f, 1.30f, 0.12f, stoneDark.mix(moss, 0.22f))
            // Glowing emerald rune diamond embedded on pillar face
            b.addDiamond(Vec3(px, 1.85f, 0.56f), 0.16f, 0.36f, runeCyan, sides = 4)
            // Twisting ancient root climbing up each pillar
            b.addTubeAlongPoints(
                points = listOf(
                    Vec3(px + side * 0.65f, -0.1f, 0.45f),
                    Vec3(px + side * 0.52f, 1.1f, 0.35f),
                    Vec3(px + side * 0.38f, 2.4f, 0.25f),
                    Vec3(px * 0.55f, 3.65f, 0.15f),
                    Vec3(0f, 4.15f, 0.08f),
                ),
                radii = listOf(0.24f, 0.18f, 0.14f, 0.11f, 0.09f),
                colors = listOf(bark, bark, bark.mix(moss, 0.25f), bark, bark),
                sides = 5,
                seed = if (side < 0) 91 else 97,
            )
        }

        // Curved lintel arch spanning across front portal
        b.addBeveledPlate(Vec3(0f, 3.72f, 0f), 5.3f, 4.9f, 1.25f, 1.10f, 0.72f, 0.14f, stoneLight.mix(moss, 0.18f))
        b.addDisplacedIcosphere(
            center = Vec3(0f, 4.25f, 0f),
            rx = 1.65f,
            ry = 0.52f,
            rz = 0.75f,
            subdivisions = 1,
            baseColor = stoneDark,
            topColor = moss,
            noiseAmount = 0.2f,
            seed = 109,
        )
        b.addDiamond(Vec3(0f, 3.72f, 0.66f), 0.22f, 0.44f, runeCyan, sides = 5)

        // Stepping-stone threshold trail leading from sand directly into the shadowed tunnel
        val stepCoords = listOf(
            Triple(-0.22f, 0.04f, 1.85f),
            Triple(0.18f, 0.04f, 0.95f),
            Triple(-0.08f, 0.04f, -0.15f),
            Triple(0.24f, 0.04f, -1.35f),
            Triple(0.55f, 0.04f, -2.55f),
            Triple(0.82f, 0.04f, -3.75f),
        )
        stepCoords.forEachIndexed { idx, (sx, sy, sz) ->
            b.addBeveledPlate(
                Vec3(sx, sy, sz),
                1.05f - idx * 0.04f, 0.92f - idx * 0.04f,
                0.76f, 0.68f, 0.10f, 0.04f,
                stoneDark.mix(moss, 0.28f + idx * 0.05f),
                tiltZ = (idx % 2 * 2 - 1) * 0.03f,
            )
        }

        // Deep receding vaulted forest-root tunnel behind the archway (curves slightly right into darkness)
        val deepBark = Rgb(0.11f, 0.09f, 0.07f)
        val deepMoss = Rgb(0.06f, 0.14f, 0.09f)
        val voidFloor = Rgb(0.025f, 0.04f, 0.03f)
        val ribZs = listOf(-1.6f, -3.4f, -5.2f, -6.9f)
        ribZs.forEachIndexed { idx, rz ->
            val curveX = idx * 0.28f
            val halfW = 1.95f - idx * 0.14f
            val topH = 3.65f - idx * 0.18f
            val ribColor = stoneDark.mix(deepBark, 0.35f + idx * 0.18f)
            // Curved gnarled root/rock arch framing the deep passage
            b.addTubeAlongPoints(
                points = listOf(
                    Vec3(curveX - halfW - 0.18f, -0.1f, rz),
                    Vec3(curveX - halfW, topH * 0.56f, rz),
                    Vec3(curveX - halfW * 0.55f, topH * 0.96f, rz - 0.12f),
                    Vec3(curveX, topH + 0.18f, rz - 0.15f),
                    Vec3(curveX + halfW * 0.55f, topH * 0.96f, rz - 0.12f),
                    Vec3(curveX + halfW, topH * 0.56f, rz),
                    Vec3(curveX + halfW + 0.18f, -0.1f, rz),
                ),
                radii = listOf(0.55f, 0.44f, 0.40f, 0.46f, 0.40f, 0.44f, 0.55f),
                colors = listOf(deepBark, ribColor, deepMoss, deepBark, deepMoss, ribColor, deepBark),
                sides = 6,
                radialJitter = 0.16f,
                seed = 120 + idx * 19,
            )
        }

        // Solid dark mossy tunnel shell (left wall, right wall, floor, vaulted ceiling) sealing all sky leaks
        for (i in 0..3) {
            val z0 = -i * 1.9f
            val z1 = -(i + 1) * 1.95f
            val x0 = i * 0.26f
            val x1 = (i + 1) * 0.26f
            val w0 = 2.15f - i * 0.14f
            val w1 = 2.15f - (i + 1) * 0.14f
            val h0 = 3.85f - i * 0.16f
            val h1 = 3.85f - (i + 1) * 0.16f
            val shade = Rgb(0.03f, 0.055f, 0.042f).mix(deepBark, (3 - i) * 0.22f)
            // Floor receding into pitch forest shadow
            b.addQuad(
                Vec3(x0 - w0, 0.01f, z0),
                Vec3(x0 + w0, 0.01f, z0),
                Vec3(x1 + w1, 0.01f, z1),
                Vec3(x1 - w1, 0.01f, z1),
                voidFloor.mix(moss, (3 - i) * 0.08f),
            )
            // Left inner tunnel wall (double-walled faces oriented inward)
            b.addQuad(
                Vec3(x0 - w0, 0f, z0),
                Vec3(x1 - w1, 0f, z1),
                Vec3(x1 - w1, h1, z1),
                Vec3(x0 - w0, h0, z0),
                shade,
            )
            // Right inner tunnel wall
            b.addQuad(
                Vec3(x1 + w1, 0f, z1),
                Vec3(x0 + w0, 0f, z0),
                Vec3(x0 + w0, h0, z0),
                Vec3(x1 + w1, h1, z1),
                shade,
            )
            // Thick overhead root canopy ceiling
            b.addQuad(
                Vec3(x0 - w0, h0, z0),
                Vec3(x1 - w1, h1, z1),
                Vec3(x1 + w1, h1, z1),
                Vec3(x0 + w0, h0, z0),
                deepMoss.scale(0.65f - i * 0.12f),
            )
        }

        // Far curved obsidian-forest shadow wall sealing the end of the winding passage
        val backZ = -7.65f
        val backX = 1.05f
        val deepShadow = Rgb(0.015f, 0.032f, 0.025f)
        b.addQuad(
            Vec3(backX - 2.6f, -0.1f, backZ),
            Vec3(backX + 2.6f, -0.1f, backZ),
            Vec3(backX + 2.6f, 4.2f, backZ),
            Vec3(backX - 2.6f, 4.2f, backZ),
            deepShadow,
        )
        // Outer mossy hill mound cloaking the rear & flanks so no sky shows from side angles
        b.addDisplacedIcosphere(
            center = Vec3(0.5f, 2.2f, -6.8f),
            rx = 4.6f,
            ry = 3.2f,
            rz = 2.6f,
            subdivisions = 1,
            baseColor = deepBark,
            topColor = deepMoss,
            noiseAmount = 0.25f,
            seed = 188,
            flattenBottom = 0.35f,
        )

        // Floating eerie inner rune wisps tucked inside the shadowed threshold
        b.addDiamond(Vec3(-0.35f, 2.15f, -3.1f), 0.10f, 0.24f, runeCyan, sides = 4)
        b.addDiamond(Vec3(0.62f, 1.55f, -4.1f), 0.09f, 0.20f, runeCyan, sides = 4)

        return b.buildGpuMesh()
    }

    private fun buildFallenSword(): GpuMesh {
        val b = LowPolyBuilder()
        val bladeLight = Rgb(0.76f, 0.80f, 0.86f)
        val bladeDark = Rgb(0.42f, 0.46f, 0.52f)
        val guardGold = Rgb(0.72f, 0.56f, 0.26f)
        val grip = Rgb(0.26f, 0.18f, 0.14f)
        val coreRune = Rgb(0.32f, 0.78f, 0.96f)

        // Centered horizontal sword lying flat on the sand along +X axis
        // Beveled blade body with tapered tip
        b.addBeveledPlate(Vec3(0.42f, 0.04f, 0f), 1.48f, 1.44f, 0.19f, 0.15f, 0.06f, 0.015f, bladeLight)
        b.addBeveledPlate(Vec3(0.42f, 0.045f, 0f), 1.38f, 1.36f, 0.07f, 0.05f, 0.07f, 0.01f, bladeDark)
        // Sharp tip diamond
        val tipBaseL = Vec3(1.14f, 0.04f, -0.08f)
        val tipBaseR = Vec3(1.14f, 0.04f, 0.08f)
        val tipTop = Vec3(1.14f, 0.08f, 0f)
        val tipBot = Vec3(1.14f, 0.00f, 0f)
        val tipEnd = Vec3(1.56f, 0.04f, 0f)
        b.addTri(tipTop, tipBaseR, tipEnd, bladeLight)
        b.addTri(tipTop, tipEnd, tipBaseL, bladeLight.scale(1.06f))
        b.addTri(tipBot, tipEnd, tipBaseR, bladeDark)
        b.addTri(tipBot, tipBaseL, tipEnd, bladeDark)

        // Crossguard with subtle swept tips
        b.addBeveledPlate(Vec3(-0.32f, 0.05f, 0f), 0.14f, 0.12f, 0.54f, 0.48f, 0.09f, 0.02f, guardGold)
        b.addDiamond(Vec3(-0.32f, 0.10f, 0f), 0.05f, 0.07f, coreRune, sides = 4)

        // Wrapped hilt + pommel
        b.addTubeAlongPoints(
            points = listOf(Vec3(-0.38f, 0.05f, 0f), Vec3(-0.78f, 0.055f, 0f)),
            radii = listOf(0.045f, 0.042f),
            colors = listOf(grip, grip.scale(1.15f)),
            sides = 6,
            seed = 7,
        )
        b.addDiamond(Vec3(-0.84f, 0.055f, 0f), 0.075f, 0.11f, guardGold, sides = 6)
        return b.buildGpuMesh()
    }

    /**
     * Grandia II HD style floating 3D golden target chevron arrow hovering above the selected enemy.
     */
    private fun buildTargetArrow(): GpuMesh {
        val b = LowPolyBuilder()
        val goldBright = Rgb(1.0f, 0.86f, 0.28f)
        val goldWarm = Rgb(0.95f, 0.62f, 0.14f)
        val coreWhite = Rgb(1.0f, 0.97f, 0.82f)

        // Downward-pointing faceted 4-sided arrow pyramid
        val tip = Vec3(0f, 0f, 0f)
        val midY = 0.52f
        val topY = 0.62f
        val r = 0.34f
        val rim = Array(4) { i ->
            val ang = i * (PI.toFloat() * 0.5f)
            Vec3(cos(ang) * r, midY, sin(ang) * r)
        }
        val innerTop = Vec3(0f, topY, 0f)
        for (i in 0..3) {
            val ni = (i + 1) % 4
            val cSide = if (i % 2 == 0) goldBright else goldWarm
            b.addTri(tip, rim[i], rim[ni], cSide, 1f, 0.01f)
            b.addTri(innerTop, rim[ni], rim[i], coreWhite, 1f, 0.01f)
        }

        // Upper floating chevron shaft diamond
        b.addDiamond(Vec3(0f, 0.94f, 0f), 0.16f, 0.42f, goldBright, sides = 4)

        // Thin orbiting diamond ring halo around waist
        val ringR = 0.46f
        val segs = 8
        for (i in 0 until segs) {
            val a0 = i * (2f * PI.toFloat() / segs)
            val a1 = (i + 1) * (2f * PI.toFloat() / segs)
            val p0 = Vec3(cos(a0) * ringR, 0.54f, sin(a0) * ringR)
            val p1 = Vec3(cos(a1) * ringR, 0.54f, sin(a1) * ringR)
            val p2 = Vec3(cos(a1) * (ringR + 0.07f), 0.57f, sin(a1) * (ringR + 0.07f))
            val p3 = Vec3(cos(a0) * (ringR + 0.07f), 0.57f, sin(a0) * (ringR + 0.07f))
            b.addQuad(p0, p1, p2, p3, coreWhite, 0.92f, 0.01f)
            b.addQuad(p3, p2, p1, p0, goldWarm, 0.92f, 0.01f)
        }

        return b.buildGpuMesh()
    }

    private fun buildOwlBody(): GpuMesh {
        val b = LowPolyBuilder()
        val featherDark = Rgb(0.28f, 0.22f, 0.17f)
        val featherChest = Rgb(0.56f, 0.48f, 0.37f)
        val beak = Rgb(0.84f, 0.64f, 0.22f)
        val eye = Rgb(0.98f, 0.80f, 0.24f)

        // Sculpted torpedo owl torso pointing along +Z
        b.addLathe(
            rings = listOf(
                LatheRing(-0.28f, 0.08f, 0.06f, featherDark, offsetZ = -0.34f),
                LatheRing(-0.10f, 0.20f, 0.24f, featherChest, offsetZ = -0.10f),
                LatheRing(0.08f, 0.22f, 0.26f, featherDark, offsetZ = 0.08f),
                LatheRing(0.24f, 0.17f, 0.18f, featherChest, offsetZ = 0.26f),
                LatheRing(0.32f, 0.12f, 0.12f, featherDark, offsetZ = 0.34f),
            ),
            sides = 6,
            seed = 101,
        )
        // Beak + eyes + ear tufts
        b.addDiamond(Vec3(0f, 0.22f, 0.44f), 0.05f, 0.10f, beak, sides = 4)
        b.addDiamond(Vec3(-0.08f, 0.27f, 0.39f), 0.032f, 0.05f, eye, sides = 4)
        b.addDiamond(Vec3(0.08f, 0.27f, 0.39f), 0.032f, 0.05f, eye, sides = 4)
        for (side in listOf(-1f, 1f)) {
            b.addTubeAlongPoints(
                points = listOf(Vec3(side * 0.10f, 0.30f, 0.26f), Vec3(side * 0.17f, 0.42f, 0.22f)),
                radii = listOf(0.045f, 0.015f),
                colors = listOf(featherDark, featherChest),
                sides = 4,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildOwlWing(isLeft: Boolean): GpuMesh {
        val b = LowPolyBuilder()
        val s = if (isLeft) -1f else 1f
        val topCol = Rgb(0.34f, 0.26f, 0.19f)
        val underCol = Rgb(0.54f, 0.46f, 0.35f)
        val tipCol = Rgb(0.22f, 0.18f, 0.14f)

        val rootF = Vec3(0f, 0.02f, 0.18f)
        val rootB = Vec3(0f, 0.0f, -0.22f)
        val midF = Vec3(s * 0.48f, 0.08f, 0.14f)
        val midB = Vec3(s * 0.44f, 0.03f, -0.24f)
        val tipF = Vec3(s * 0.96f, 0.02f, -0.02f)
        val tipB = Vec3(s * 0.88f, -0.02f, -0.28f)

        b.addQuad(rootF, midF, midB, rootB, topCol, 1f, 0.025f)
        b.addQuad(midF, tipF, tipB, midB, tipCol, 1f, 0.025f)
        // Underside for double-sided visibility from below
        b.addQuad(rootB, midB, midF, rootF, underCol, 1f, 0.025f)
        b.addQuad(midB, tipB, tipF, midF, tipCol, 1f, 0.025f)
        return b.buildGpuMesh()
    }

    private fun buildBatBody(): GpuMesh {
        val b = LowPolyBuilder()
        val bodyCol = Rgb(0.16f, 0.14f, 0.20f)
        val earCol = Rgb(0.26f, 0.20f, 0.28f)
        val eyeCol = Rgb(0.92f, 0.28f, 0.24f)

        b.addDisplacedIcosphere(
            center = Vec3(0f, 0f, 0f),
            rx = 0.10f,
            ry = 0.09f,
            rz = 0.16f,
            subdivisions = 1,
            baseColor = bodyCol,
            noiseAmount = 0.10f,
            seed = 123,
        )
        for (side in listOf(-1f, 1f)) {
            b.addDiamond(Vec3(side * 0.055f, 0.095f, 0.08f), 0.03f, 0.09f, earCol, sides = 4)
            b.addDiamond(Vec3(side * 0.04f, 0.03f, 0.14f), 0.016f, 0.022f, eyeCol, sides = 4)
        }
        return b.buildGpuMesh()
    }

    private fun buildBatWing(isLeft: Boolean): GpuMesh {
        val b = LowPolyBuilder()
        val s = if (isLeft) -1f else 1f
        val mem = Rgb(0.20f, 0.17f, 0.25f)
        val bone = Rgb(0.12f, 0.10f, 0.15f)

        val p0 = Vec3(0f, 0.0f, 0.08f)
        val p1 = Vec3(s * 0.24f, 0.09f, 0.12f)
        val p2 = Vec3(s * 0.56f, 0.02f, -0.04f)
        val p3 = Vec3(s * 0.34f, -0.02f, -0.14f)
        val p4 = Vec3(s * 0.16f, 0.0f, -0.08f)
        val p5 = Vec3(0f, -0.01f, -0.12f)

        b.addTri(p0, p1, p4, mem, 1f, 0.02f)
        b.addTri(p1, p2, p3, bone, 1f, 0.02f)
        b.addTri(p1, p3, p4, mem, 1f, 0.02f)
        b.addTri(p0, p4, p5, mem, 1f, 0.02f)
        // Underside
        b.addTri(p4, p1, p0, mem, 1f, 0.02f)
        b.addTri(p3, p2, p1, bone, 1f, 0.02f)
        b.addTri(p4, p3, p1, mem, 1f, 0.02f)
        b.addTri(p5, p4, p0, mem, 1f, 0.02f)
        return b.buildGpuMesh()
    }

    private fun buildInsectMote(): GpuMesh {
        val b = LowPolyBuilder()
        // Tiny translucent low-poly insect / gnat diamond speck with pair of tiny wings
        val body = Rgb(0.28f, 0.30f, 0.26f)
        val wing = Rgb(0.76f, 0.82f, 0.72f)
        b.addDiamond(Vec3.ZERO, 0.032f, 0.045f, body, sides = 4)
        b.addTri(Vec3.ZERO, Vec3(-0.09f, 0.03f, 0.02f), Vec3(-0.07f, 0.01f, -0.04f), wing, 0.75f, 0.01f)
        b.addTri(Vec3.ZERO, Vec3(0.07f, 0.01f, -0.04f), Vec3(0.09f, 0.03f, 0.02f), wing, 0.75f, 0.01f)
        return b.buildGpuMesh()
    }
}
