package com.example.game.geometry

import com.example.game.math.Rgb
import com.example.game.math.Vec3
import com.example.game.math.hashFloat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Procedural low-poly meshes for:
 * - Cavern architectural structures (braziers, timber mine arches, ore carts, bridges, rubble, rune switches, sealed stone gates)
 * - World Map settlement nodes (Vila de Cinzabruna & Cidadela de Alta Pedra)
 * - Full-scale walkable settlements (cottages, inn, blacksmith forge, market stalls, well, citadel keep, walls, watchtowers, gatehouse, fountain, lanterns, fences, flowers, crates)
 * - Articulated villager/guard/scholar NPCs (zero plain whole cubes!)
 */
class SettlementMeshes(
    // Cavern structures & puzzles
    val cavernBrazier: GpuMesh,
    val cavernBrazierFlame: GpuMesh,
    val cavernTimberArch: GpuMesh,
    val cavernMineCart: GpuMesh,
    val cavernWoodenBridge: GpuMesh,
    val cavernRubblePile: GpuMesh,
    val runeSwitchPillar: GpuMesh,
    val runeSwitchCrystal: GpuMesh,
    val sealedStoneGate: GpuMesh,
    // World Map miniature nodes
    val worldVillageNode: GpuMesh,
    val worldCityNode: GpuMesh,
    // Village & Mountain City architecture
    val villageGround: GpuMesh,
    val cityGround: GpuMesh,
    val cottageA: GpuMesh,
    val cottageB: GpuMesh,
    val innBuilding: GpuMesh,
    val blacksmithForge: GpuMesh,
    val marketStall: GpuMesh,
    val stoneWell: GpuMesh,
    val cityKeep: GpuMesh,
    val cityWallSegment: GpuMesh,
    val cityWatchtower: GpuMesh,
    val cityGatehouse: GpuMesh,
    val cityFountain: GpuMesh,
    val streetLantern: GpuMesh,
    val woodenFence: GpuMesh,
    val flowerBed: GpuMesh,
    val crateBarrelCluster: GpuMesh,
    val pineTreeTown: GpuMesh,
) {
    fun release() {
        cavernBrazier.release()
        cavernBrazierFlame.release()
        cavernTimberArch.release()
        cavernMineCart.release()
        cavernWoodenBridge.release()
        cavernRubblePile.release()
        runeSwitchPillar.release()
        runeSwitchCrystal.release()
        sealedStoneGate.release()
        worldVillageNode.release()
        worldCityNode.release()
        villageGround.release()
        cityGround.release()
        cottageA.release()
        cottageB.release()
        innBuilding.release()
        blacksmithForge.release()
        marketStall.release()
        stoneWell.release()
        cityKeep.release()
        cityWallSegment.release()
        cityWatchtower.release()
        cityGatehouse.release()
        cityFountain.release()
        streetLantern.release()
        woodenFence.release()
        flowerBed.release()
        crateBarrelCluster.release()
        pineTreeTown.release()
    }
}

object SettlementBuilder {
    private val stoneDark = Rgb.fromHex(0x3B434A)
    private val stoneMid = Rgb.fromHex(0x5E6870)
    private val stoneLight = Rgb.fromHex(0x88939B)
    private val plasterWarm = Rgb.fromHex(0xC9B99B)
    private val plasterCool = Rgb.fromHex(0xAEB6BE)
    private val timberDark = Rgb.fromHex(0x4A3321)
    private val timberMid = Rgb.fromHex(0x6E4C32)
    private val roofRed = Rgb.fromHex(0x7E3830)
    private val roofSlate = Rgb.fromHex(0x2F4152)
    private val roofBlueGold = Rgb.fromHex(0x284763)
    private val goldTrim = Rgb.fromHex(0xDFB15B)
    private val ironDark = Rgb.fromHex(0x2B3036)
    private val emberOrange = Rgb.fromHex(0xFF7B29)
    private val emberGold = Rgb.fromHex(0xFFD166)
    private val windowGlow = Rgb.fromHex(0xFFCB6B)
    private val grassValley = Rgb.fromHex(0x3B663D)
    private val grassDry = Rgb.fromHex(0x537345)
    private val cobble = Rgb.fromHex(0x747A7E)
    private val cobbleLight = Rgb.fromHex(0x969C9E)
    private val pineDark = Rgb.fromHex(0x1E3D2D)
    private val pineTop = Rgb.fromHex(0x366B49)
    private val bannerCrimson = Rgb.fromHex(0x9C2B2B)
    private val waterCyan = Rgb.fromHex(0x4CC2E6)

    fun buildAll(): SettlementMeshes = SettlementMeshes(
        cavernBrazier = buildCavernBrazier(),
        cavernBrazierFlame = buildBrazierFlame(),
        cavernTimberArch = buildTimberMineArch(),
        cavernMineCart = buildMineCart(),
        cavernWoodenBridge = buildWoodenBridge(),
        cavernRubblePile = buildRubblePile(),
        runeSwitchPillar = buildRuneSwitchPillar(),
        runeSwitchCrystal = buildRuneSwitchCrystal(),
        sealedStoneGate = buildSealedStoneGate(),
        worldVillageNode = buildWorldVillageNode(),
        worldCityNode = buildWorldCityNode(),
        villageGround = buildSettlementGround(radius = 29f, isCity = false),
        cityGround = buildSettlementGround(radius = 35f, isCity = true),
        cottageA = buildCottage(roofRed, plasterWarm, seed = 17),
        cottageB = buildCottage(roofSlate, plasterCool, seed = 43),
        innBuilding = buildInnBuilding(),
        blacksmithForge = buildBlacksmithForge(),
        marketStall = buildMarketStall(),
        stoneWell = buildStoneWell(),
        cityKeep = buildCityKeep(),
        cityWallSegment = buildCityWallSegment(),
        cityWatchtower = buildCityWatchtower(),
        cityGatehouse = buildCityGatehouse(),
        cityFountain = buildCityFountain(),
        streetLantern = buildStreetLantern(),
        woodenFence = buildWoodenFence(),
        flowerBed = buildFlowerBed(),
        crateBarrelCluster = buildCrateBarrelCluster(),
        pineTreeTown = buildTownPine(),
    )

    // ─── Cavern structures & puzzles ─────────────────────────────────────────

    private fun buildCavernBrazier(): GpuMesh {
        val b = LowPolyBuilder()
        // Flared forged iron pedestal + riveted bowl
        b.addLathe(
            rings = listOf(
                LatheRing(0f, 0.44f, 0.44f, ironDark),
                LatheRing(0.18f, 0.28f, 0.28f, ironDark.scale(1.1f)),
                LatheRing(0.88f, 0.14f, 0.14f, ironDark),
                LatheRing(1.06f, 0.42f, 0.42f, ironDark.scale(1.15f)),
                LatheRing(1.30f, 0.50f, 0.50f, stoneDark),
            ),
            sides = 7,
            radialJitter = 0.03f,
            seed = 11,
        )
        // Glowing coal bed
        b.addDisplacedIcosphere(
            center = Vec3(0f, 1.28f, 0f),
            rx = 0.34f, ry = 0.14f, rz = 0.34f,
            subdivisions = 1,
            baseColor = emberOrange.scale(0.75f),
            topColor = emberGold,
            noiseAmount = 0.18f,
            seed = 23,
        )
        return b.buildGpuMesh()
    }

    private fun buildBrazierFlame(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDiamond(Vec3(0f, 0.34f, 0f), r = 0.24f, h = 0.70f, color = emberOrange, sides = 5)
        b.addDiamond(Vec3(0f, 0.44f, 0f), r = 0.13f, h = 0.44f, color = emberGold, sides = 5)
        return b.buildGpuMesh()
    }

    private fun buildTimberMineArch(): GpuMesh {
        val b = LowPolyBuilder()
        // Twin tapered timber support posts + curved crossbeam & diagonal braces
        for (sx in listOf(-2.05f, 2.05f)) {
            b.addLathe(
                rings = listOf(
                    LatheRing(0f, 0.26f, 0.26f, timberDark),
                    LatheRing(3.55f, 0.21f, 0.21f, timberMid),
                ),
                sides = 6,
                center = Vec3(sx, 0f, 0f),
                radialJitter = 0.06f,
                seed = if (sx < 0) 31 else 37,
            )
            // Diagonal knee brace
            b.addTubeAlongPoints(
                points = listOf(Vec3(sx, 2.55f, 0f), Vec3(sx * 0.56f, 3.45f, 0f)),
                radii = listOf(0.11f, 0.11f),
                colors = listOf(timberDark, timberMid),
                sides = 5,
            )
        }
        b.addBeveledPlate(
            center = Vec3(0f, 3.65f, 0f),
            widthBottom = 4.9f, widthTop = 4.65f,
            depthBottom = 0.44f, depthTop = 0.36f,
            height = 0.38f, bevel = 0.06f,
            color = timberMid,
        )
        return b.buildGpuMesh()
    }

    private fun buildMineCart(): GpuMesh {
        val b = LowPolyBuilder()
        // Faceted rail sleepers under the cart
        for (rz in listOf(-0.68f, 0f, 0.68f)) {
            b.addBeveledPlate(
                center = Vec3(0f, 0.04f, rz),
                widthBottom = 1.48f, widthTop = 1.34f,
                depthBottom = 0.18f, depthTop = 0.14f,
                height = 0.07f, bevel = 0.02f,
                color = timberDark,
            )
        }
        // Tapered trapezoidal iron ore tub (never a plain cube!)
        b.addBeveledPlate(
            center = Vec3(0f, 0.58f, 0f),
            widthBottom = 0.88f, widthTop = 1.24f,
            depthBottom = 1.28f, depthTop = 1.66f,
            height = 0.68f, bevel = 0.06f,
            color = ironDark.mix(stoneDark, 0.35f),
        )
        // Four faceted iron wheels
        for (sx in listOf(-0.50f, 0.50f)) {
            for (sz in listOf(-0.48f, 0.48f)) {
                b.addLathe(
                    rings = listOf(
                        LatheRing(-0.08f, 0.22f, 0.22f, ironDark),
                        LatheRing(0.08f, 0.22f, 0.22f, ironDark.scale(1.25f)),
                    ),
                    sides = 8,
                    center = Vec3(sx, 0.26f, sz),
                    capBottom = true, capTop = true,
                )
            }
        }
        // Mound of glowing raw mineral crystals piled inside
        for ((ox, oz, s) in listOf(Triple(-0.18f, -0.22f, 0.26f), Triple(0.22f, 0.14f, 0.30f), Triple(-0.05f, 0.30f, 0.24f))) {
            b.addDisplacedIcosphere(
                center = Vec3(ox, 0.96f, oz),
                rx = s, ry = s * 0.82f, rz = s,
                subdivisions = 0,
                baseColor = stoneMid,
                topColor = waterCyan,
                noiseAmount = 0.22f,
                seed = (ox * 100).toInt() + 73,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildWoodenBridge(): GpuMesh {
        val b = LowPolyBuilder()
        // Slightly arched planked wooden bridge spanning damp cavern pools
        for (i in -3..3) {
            val z = i * 0.56f
            val y = 0.08f + (1f - (i * i) / 14f) * 0.16f
            b.addBeveledPlate(
                center = Vec3(0f, y, z),
                widthBottom = 3.25f, widthTop = 3.12f,
                depthBottom = 0.50f, depthTop = 0.44f,
                height = 0.09f, bevel = 0.025f,
                color = if (i % 2 == 0) timberMid else timberDark.mix(timberMid, 0.5f),
            )
        }
        for (sx in listOf(-1.55f, 1.55f)) {
            b.addTubeAlongPoints(
                points = listOf(Vec3(sx, 0.08f, -1.9f), Vec3(sx, 0.72f, 0f), Vec3(sx, 0.08f, 1.9f)),
                radii = listOf(0.08f, 0.09f, 0.08f),
                colors = listOf(timberDark, timberMid, timberDark),
                sides = 5,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildRubblePile(): GpuMesh {
        val b = LowPolyBuilder()
        val rocks = listOf(
            Triple(Vec3(0f, 0.35f, 0f), 0.78f, 0.52f),
            Triple(Vec3(-0.62f, 0.22f, 0.36f), 0.52f, 0.36f),
            Triple(Vec3(0.58f, 0.24f, -0.30f), 0.48f, 0.38f),
            Triple(Vec3(0.18f, 0.58f, 0.16f), 0.34f, 0.28f),
        )
        for ((idx, r) in rocks.withIndex()) {
            b.addDisplacedIcosphere(
                center = r.first,
                rx = r.second, ry = r.third, rz = r.second * 0.88f,
                subdivisions = 1,
                baseColor = stoneDark,
                topColor = stoneMid,
                noiseAmount = 0.26f,
                seed = 61 + idx * 17,
                flattenBottom = 0.6f,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildRuneSwitchPillar(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(0f, 0.78f, 0.78f, stoneDark),
                LatheRing(0.24f, 0.62f, 0.62f, stoneMid),
                LatheRing(1.18f, 0.42f, 0.42f, stoneLight.mix(stoneMid, 0.45f)),
                LatheRing(1.36f, 0.56f, 0.56f, stoneDark),
            ),
            sides = 6,
            radialJitter = 0.04f,
            seed = 97,
        )
        return b.buildGpuMesh()
    }

    private fun buildRuneSwitchCrystal(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDiamond(Vec3(0f, 0f, 0f), r = 0.28f, h = 0.78f, color = Rgb.fromHex(0xFFFFFF), sides = 6)
        return b.buildGpuMesh()
    }

    private fun buildSealedStoneGate(): GpuMesh {
        val b = LowPolyBuilder()
        // Heavy carved stone slab with beveled arch frame and glowing central rune seal
        b.addBeveledPlate(
            center = Vec3(0f, 2.05f, 0f),
            widthBottom = 5.4f, widthTop = 4.9f,
            depthBottom = 0.95f, depthTop = 0.78f,
            height = 4.1f, bevel = 0.14f,
            color = stoneDark.mix(stoneMid, 0.4f),
        )
        // Carved stone ribs
        for (sx in listOf(-1.65f, 0f, 1.65f)) {
            b.addBeveledPlate(
                center = Vec3(sx, 2.1f, 0.45f),
                widthBottom = 0.42f, widthTop = 0.34f,
                depthBottom = 0.24f, depthTop = 0.18f,
                height = 3.8f, bevel = 0.05f,
                color = stoneLight,
            )
        }
        // Central glowing diamond seal
        b.addDiamond(Vec3(0f, 2.1f, 0.62f), r = 0.56f, h = 1.25f, color = Rgb.fromHex(0xFFFFFF), sides = 6)
        return b.buildGpuMesh()
    }

    // ─── World Map miniature nodes ───────────────────────────────────────────

    private fun buildWorldVillageNode(): GpuMesh {
        val b = LowPolyBuilder()
        // Cluster of 3 cozy low-poly cottages + central well beacon on the world map!
        val specs = listOf(
            Triple(Vec3(0f, 0f, -0.5f), 0.34f, roofRed),
            Triple(Vec3(-1.15f, 0f, 0.55f), 0.28f, roofSlate),
            Triple(Vec3(1.18f, 0f, 0.48f), 0.30f, roofRed.scale(1.1f)),
        )
        for ((p, s, rCol) in specs) {
            b.addBeveledPlate(
                center = Vec3(p.x, 0.45f * s * 2f, p.z),
                widthBottom = 2.6f * s, widthTop = 2.4f * s,
                depthBottom = 2.2f * s, depthTop = 2.0f * s,
                height = 1.8f * s, bevel = 0.08f * s,
                color = plasterWarm,
            )
            // Pitched triangular gable roof
            val w = 1.55f * s; val d = 1.4f * s; val y0 = 1.72f * s; val y1 = 3.15f * s
            b.addQuad(Vec3(-w, y0, d), Vec3(w, y0, d), Vec3(w, y1, 0f), Vec3(-w, y1, 0f), rCol)
            b.addQuad(Vec3(w, y0, -d), Vec3(-w, y0, -d), Vec3(-w, y1, 0f), Vec3(w, y1, 0f), rCol.scale(0.88f))
            b.addTri(Vec3(-w, y0, -d), Vec3(-w, y0, d), Vec3(-w, y1, 0f), plasterWarm.scale(0.9f))
            b.addTri(Vec3(w, y0, d), Vec3(w, y0, -d), Vec3(w, y1, 0f), plasterWarm.scale(0.9f))
            // Tiny warm door glow
            b.addDiamond(Vec3(p.x, 0.65f * s, p.z + 1.15f * s), r = 0.14f, h = 0.28f, color = windowGlow, sides = 4)
        }
        return b.buildGpuMesh()
    }

    private fun buildWorldCityNode(): GpuMesh {
        val b = LowPolyBuilder()
        // Miniature walled mountain citadel with grand central spire & corner towers!
        b.addLathe(
            rings = listOf(
                LatheRing(0f, 2.55f, 2.15f, stoneDark),
                LatheRing(0.85f, 2.35f, 1.98f, stoneMid),
            ),
            sides = 8,
            radialJitter = 0.04f,
            seed = 313,
        )
        // Central grand keep spire
        b.addLathe(
            rings = listOf(
                LatheRing(0.80f, 1.18f, 1.05f, stoneLight),
                LatheRing(2.15f, 0.92f, 0.86f, stoneLight),
                LatheRing(2.25f, 1.15f, 1.08f, roofBlueGold),
                LatheRing(3.95f, 0.06f, 0.06f, goldTrim),
            ),
            sides = 6,
            seed = 317,
        )
        // Four flanking watchtowers
        for ((tx, tz) in listOf(-1.85f to -1.1f, 1.85f to -1.1f, -1.65f to 1.25f, 1.65f to 1.25f)) {
            b.addLathe(
                rings = listOf(
                    LatheRing(0f, 0.56f, 0.56f, stoneMid),
                    LatheRing(1.75f, 0.46f, 0.46f, stoneLight),
                    LatheRing(1.85f, 0.62f, 0.62f, roofBlueGold),
                    LatheRing(2.85f, 0.05f, 0.05f, goldTrim),
                ),
                sides = 6,
                center = Vec3(tx, 0f, tz),
                seed = (tx * 10 + tz).toInt() + 19,
            )
        }
        b.addDiamond(Vec3(0f, 4.15f, 0f), r = 0.22f, h = 0.48f, color = goldTrim, sides = 5)
        return b.buildGpuMesh()
    }

    // ─── Settlement grounds & full-scale architecture ────────────────────────

    private fun buildSettlementGround(radius: Float, isCity: Boolean): GpuMesh {
        val b = LowPolyBuilder()
        val segs = 24
        val outerCol = if (isCity) stoneMid.mix(grassDry, 0.35f) else grassValley
        val innerCol = if (isCity) cobble else grassDry.mix(cobble, 0.45f)
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            val rMid = radius * 0.48f
            b.addTri(
                Vec3(0f, 0f, 0f),
                Vec3(cos(a1) * rMid, 0f, sin(a1) * rMid),
                Vec3(cos(a0) * rMid, 0f, sin(a0) * rMid),
                innerCol.mix(cobbleLight, if (i % 2 == 0) 0.35f else 0.12f),
            )
            b.addQuad(
                Vec3(cos(a0) * rMid, 0f, sin(a0) * rMid),
                Vec3(cos(a1) * rMid, 0f, sin(a1) * rMid),
                Vec3(cos(a1) * radius, 0f, sin(a1) * radius),
                Vec3(cos(a0) * radius, 0f, sin(a0) * radius),
                color = outerCol.mix(grassValley, (i % 3) * 0.18f),
            )
        }
        // Central cobble plaza flagstones (beveled low relief)
        for (k in 0 until 16) {
            val ang = (k.toFloat() / 16f) * (2f * PI.toFloat())
            val dist = if (isCity) 7.5f else 6.2f
            b.addBeveledPlate(
                center = Vec3(cos(ang) * dist, 0.024f, sin(ang) * dist),
                widthBottom = 1.9f, widthTop = 1.65f,
                depthBottom = 1.4f, depthTop = 1.2f,
                height = 0.042f, bevel = 0.015f,
                color = if (k % 2 == 0) cobbleLight else cobble,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildCottage(roofCol: Rgb, wallCol: Rgb, seed: Int): GpuMesh {
        val b = LowPolyBuilder()
        // Stone plinth foundation
        b.addBeveledPlate(
            center = Vec3(0f, 0.32f, 0f),
            widthBottom = 5.6f, widthTop = 5.3f,
            depthBottom = 4.7f, depthTop = 4.4f,
            height = 0.64f, bevel = 0.08f,
            color = stoneMid,
        )
        // Tapered stucco walls
        b.addBeveledPlate(
            center = Vec3(0f, 2.0f, 0f),
            widthBottom = 5.15f, widthTop = 5.35f,
            depthBottom = 4.25f, depthTop = 4.40f,
            height = 2.75f, bevel = 0.10f,
            color = wallCol,
        )
        // Exposed timber corner pilasters & mid beam
        for (sx in listOf(-2.58f, 2.58f)) {
            for (sz in listOf(-2.12f, 2.12f)) {
                b.addLathe(
                    rings = listOf(LatheRing(0.55f, 0.17f, 0.17f, timberDark), LatheRing(3.38f, 0.16f, 0.16f, timberMid)),
                    sides = 5, center = Vec3(sx, 0f, sz), seed = seed + (sx * 10 + sz).toInt(),
                )
            }
        }
        // Overhanging pitched roof with ridge beam
        val w = 3.25f; val d = 2.85f; val y0 = 3.12f; val y1 = 5.45f
        b.addQuad(Vec3(-w, y0, d), Vec3(w, y0, d), Vec3(w, y1, 0f), Vec3(-w, y1, 0f), roofCol)
        b.addQuad(Vec3(w, y0, -d), Vec3(-w, y0, -d), Vec3(-w, y1, 0f), Vec3(w, y1, 0f), roofCol.scale(0.84f))
        b.addTri(Vec3(-2.62f, y0 + 0.1f, -2.18f), Vec3(-2.62f, y0 + 0.1f, 2.18f), Vec3(-2.62f, y1 - 0.1f, 0f), wallCol.scale(0.92f))
        b.addTri(Vec3(2.62f, y0 + 0.1f, 2.18f), Vec3(2.62f, y0 + 0.1f, -2.18f), Vec3(2.62f, y1 - 0.1f, 0f), wallCol.scale(0.92f))
        b.addBeveledPlate(Vec3(0f, y1 + 0.05f, 0f), 6.6f, 6.45f, 0.36f, 0.22f, 0.28f, 0.05f, timberDark)
        // Tapered stone chimney
        b.addLathe(
            rings = listOf(
                LatheRing(3.5f, 0.56f, 0.52f, stoneDark),
                LatheRing(5.85f, 0.42f, 0.40f, stoneMid),
                LatheRing(6.10f, 0.50f, 0.48f, stoneLight),
            ),
            sides = 6,
            center = Vec3(1.55f, 0f, -1.05f),
            seed = seed + 9,
        )
        // Arched wooden front door + warm glowing leaded windows
        b.addBeveledPlate(Vec3(0f, 1.38f, 2.18f), 1.05f, 0.96f, 0.24f, 0.20f, 1.85f, 0.04f, timberDark)
        b.addDiamond(Vec3(0.28f, 1.32f, 2.32f), 0.08f, 0.14f, goldTrim, 4)
        for (wx in listOf(-1.55f, 1.55f)) {
            b.addBeveledPlate(Vec3(wx, 2.05f, 2.22f), 0.88f, 0.82f, 0.16f, 0.14f, 0.92f, 0.03f, timberDark)
            b.addBeveledPlate(Vec3(wx, 2.05f, 2.27f), 0.68f, 0.68f, 0.08f, 0.08f, 0.72f, 0.02f, windowGlow)
        }
        return b.buildGpuMesh()
    }

    private fun buildInnBuilding(): GpuMesh {
        val b = LowPolyBuilder()
        // Grand 2-story tavern & inn with overhanging upper timber level + sign bracket!
        b.addBeveledPlate(Vec3(0f, 0.35f, 0f), 8.2f, 7.9f, 6.2f, 5.9f, 0.7f, 0.1f, stoneDark)
        b.addBeveledPlate(Vec3(0f, 1.95f, 0f), 7.6f, 7.5f, 5.5f, 5.4f, 2.6f, 0.1f, stoneMid)
        // Jetty second story slightly wider for classic fantasy inn silhouette
        b.addBeveledPlate(Vec3(0f, 4.45f, 0f), 8.1f, 8.3f, 6.0f, 6.2f, 2.5f, 0.12f, plasterWarm)
        // Warm pitched roof
        val w = 4.65f; val d = 3.65f; val y0 = 5.60f; val y1 = 8.45f
        b.addQuad(Vec3(-w, y0, d), Vec3(w, y0, d), Vec3(w, y1, 0f), Vec3(-w, y1, 0f), roofRed.mix(timberDark, 0.15f))
        b.addQuad(Vec3(w, y0, -d), Vec3(-w, y0, -d), Vec3(-w, y1, 0f), Vec3(w, y1, 0f), roofRed.scale(0.8f))
        b.addTri(Vec3(-4.1f, y0 + 0.1f, -3.0f), Vec3(-4.1f, y0 + 0.1f, 3.0f), Vec3(-4.1f, y1 - 0.1f, 0f), plasterWarm.scale(0.9f))
        b.addTri(Vec3(4.1f, y0 + 0.1f, 3.0f), Vec3(4.1f, y0 + 0.1f, -3.0f), Vec3(4.1f, y1 - 0.1f, 0f), plasterWarm.scale(0.9f))
        // Glowing arched front doorway + warm upstairs tavern windows
        b.addBeveledPlate(Vec3(0f, 1.55f, 2.86f), 1.48f, 1.32f, 0.28f, 0.22f, 2.2f, 0.05f, timberDark)
        b.addBeveledPlate(Vec3(0f, 1.62f, 2.94f), 0.96f, 0.92f, 0.10f, 0.10f, 1.65f, 0.03f, windowGlow.scale(0.85f))
        for (wx in listOf(-2.55f, 0f, 2.55f)) {
            b.addBeveledPlate(Vec3(wx, 4.5f, 3.12f), 0.95f, 0.88f, 0.12f, 0.12f, 0.98f, 0.03f, windowGlow)
        }
        // Porch awning & hanging tavern sign
        b.addBeveledPlate(Vec3(0f, 2.92f, 3.42f), 3.4f, 2.9f, 1.5f, 1.0f, 0.18f, 0.04f, roofSlate, tiltX = 0.28f)
        b.addTubeAlongPoints(listOf(Vec3(2.2f, 3.0f, 3.0f), Vec3(2.2f, 3.0f, 4.35f)), listOf(0.08f, 0.07f), listOf(ironDark, ironDark), sides = 5)
        b.addBeveledPlate(Vec3(2.2f, 2.48f, 4.05f), 0.92f, 0.82f, 0.12f, 0.10f, 0.72f, 0.03f, goldTrim)
        return b.buildGpuMesh()
    }

    private fun buildBlacksmithForge(): GpuMesh {
        val b = LowPolyBuilder()
        // Open stone forge deck + roaring hearth + chimney + anvil
        b.addBeveledPlate(Vec3(0f, 0.2f, 0f), 6.2f, 5.9f, 4.8f, 4.5f, 0.4f, 0.08f, stoneDark)
        // Rear hearth furnace
        b.addLathe(
            rings = listOf(
                LatheRing(0.38f, 1.45f, 1.15f, stoneDark),
                LatheRing(1.85f, 1.15f, 0.92f, stoneMid),
                LatheRing(4.65f, 0.56f, 0.48f, stoneDark),
            ),
            sides = 6, center = Vec3(-1.35f, 0f, -1.05f), seed = 67,
        )
        // Glowing furnace coals
        b.addDisplacedIcosphere(Vec3(-1.35f, 1.12f, -0.22f), 0.65f, 0.34f, 0.48f, 1, emberOrange, emberGold, 0.22f, seed = 69)
        // Timber posts + slanted open canopy roof
        for (sx in listOf(-2.55f, 2.55f)) {
            b.addLathe(listOf(LatheRing(0.38f, 0.18f, 0.18f, timberDark), LatheRing(3.0f, 0.16f, 0.16f, timberMid)), 5, Vec3(sx, 0f, 1.75f))
            b.addLathe(listOf(LatheRing(0.38f, 0.18f, 0.18f, timberDark), LatheRing(3.6f, 0.16f, 0.16f, timberMid)), 5, Vec3(sx, 0f, -1.65f))
        }
        b.addBeveledPlate(Vec3(0f, 3.35f, 0.08f), 6.3f, 6.0f, 4.4f, 4.1f, 0.26f, 0.05f, roofSlate, tiltX = 0.18f)
        // Forged iron anvil on wooden stump
        b.addLathe(listOf(LatheRing(0.38f, 0.38f, 0.38f, timberDark), LatheRing(0.95f, 0.34f, 0.34f, timberMid)), 6, Vec3(1.15f, 0f, 0.6f))
        b.addBeveledPlate(Vec3(1.15f, 1.16f, 0.6f), 0.56f, 0.88f, 0.38f, 0.42f, 0.38f, 0.05f, ironDark.scale(1.35f))
        return b.buildGpuMesh()
    }

    private fun buildMarketStall(): GpuMesh {
        val b = LowPolyBuilder()
        b.addBeveledPlate(Vec3(0f, 0.52f, 0f), 3.6f, 3.5f, 1.45f, 1.40f, 1.04f, 0.06f, timberMid)
        for (sx in listOf(-1.62f, 1.62f)) {
            b.addLathe(listOf(LatheRing(0f, 0.10f, 0.10f, timberDark), LatheRing(2.45f, 0.09f, 0.09f, timberMid)), 5, Vec3(sx, 0f, -0.58f))
            b.addLathe(listOf(LatheRing(0f, 0.10f, 0.10f, timberDark), LatheRing(2.15f, 0.09f, 0.09f, timberMid)), 5, Vec3(sx, 0f, 0.58f))
        }
        // Striped scalloped cloth awning
        for (s in -2..2) {
            val col = if (s % 2 == 0) bannerCrimson else plasterWarm
            b.addBeveledPlate(Vec3(s * 0.72f, 2.38f, 0.05f), 0.74f, 0.74f, 1.95f, 1.95f, 0.10f, 0.02f, col, tiltX = 0.22f)
        }
        // Potion bottles / wares on counter
        b.addDiamond(Vec3(-0.75f, 1.24f, 0.15f), 0.14f, 0.34f, Rgb.fromHex(0x4EE88C), 5)
        b.addDiamond(Vec3(-0.35f, 1.24f, 0.18f), 0.14f, 0.34f, waterCyan, 5)
        b.addDiamond(Vec3(0.55f, 1.26f, 0.1f), 0.18f, 0.38f, goldTrim, 5)
        return b.buildGpuMesh()
    }

    private fun buildStoneWell(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(0f, 1.38f, 1.38f, stoneDark),
                LatheRing(0.95f, 1.28f, 1.28f, stoneMid),
                LatheRing(1.06f, 1.42f, 1.42f, stoneLight),
            ),
            sides = 10, radialJitter = 0.04f, seed = 101,
        )
        // Dark shimmering well water cap
        b.addLathe(listOf(LatheRing(0.75f, 1.04f, 1.04f, waterCyan.scale(0.55f)), LatheRing(0.78f, 1.02f, 1.02f, waterCyan)), 10)
        for (sx in listOf(-1.22f, 1.22f)) {
            b.addLathe(listOf(LatheRing(0.95f, 0.12f, 0.12f, timberDark), LatheRing(2.65f, 0.10f, 0.10f, timberMid)), 5, Vec3(sx, 0f, 0f))
        }
        val w = 1.65f; val d = 1.15f; val y0 = 2.48f; val y1 = 3.35f
        b.addQuad(Vec3(-w, y0, d), Vec3(w, y0, d), Vec3(w, y1, 0f), Vec3(-w, y1, 0f), roofRed)
        b.addQuad(Vec3(w, y0, -d), Vec3(-w, y0, -d), Vec3(-w, y1, 0f), Vec3(w, y1, 0f), roofRed.scale(0.84f))
        return b.buildGpuMesh()
    }

    private fun buildCityKeep(): GpuMesh {
        val b = LowPolyBuilder()
        // Stepped mountain citadel hall with twin buttressed wings, arched colonnade & grand spire!
        b.addBeveledPlate(Vec3(0f, 0.7f, 0f), 14.5f, 13.8f, 9.6f, 9.0f, 1.4f, 0.18f, stoneDark)
        b.addBeveledPlate(Vec3(0f, 4.4f, 0f), 12.6f, 12.0f, 7.8f, 7.4f, 6.2f, 0.22f, stoneMid)
        // Central grand tower
        b.addLathe(
            rings = listOf(
                LatheRing(7.2f, 3.6f, 3.2f, stoneLight),
                LatheRing(11.4f, 3.1f, 2.8f, stoneLight),
                LatheRing(11.7f, 4.0f, 3.6f, roofBlueGold),
                LatheRing(16.8f, 0.16f, 0.16f, goldTrim),
            ),
            sides = 8, seed = 401,
        )
        // Twin flanking spire towers
        for (sx in listOf(-6.2f, 6.2f)) {
            b.addLathe(
                rings = listOf(
                    LatheRing(0.8f, 2.0f, 2.0f, stoneMid),
                    LatheRing(8.8f, 1.75f, 1.75f, stoneLight),
                    LatheRing(9.0f, 2.3f, 2.3f, roofBlueGold),
                    LatheRing(13.2f, 0.10f, 0.10f, goldTrim),
                ),
                sides = 7, center = Vec3(sx, 0f, 1.2f), seed = 409 + sx.toInt(),
            )
            // Crimson citadel banners
            b.addBeveledPlate(Vec3(sx, 5.4f, 3.05f), 0.72f, 0.85f, 0.08f, 0.08f, 2.8f, 0.02f, bannerCrimson)
        }
        // Grand arched entrance + glowing rose window
        b.addBeveledPlate(Vec3(0f, 2.6f, 4.05f), 3.4f, 2.9f, 0.45f, 0.35f, 4.2f, 0.08f, ironDark)
        b.addDiamond(Vec3(0f, 5.9f, 4.10f), r = 1.05f, h = 2.05f, color = windowGlow, sides = 8)
        return b.buildGpuMesh()
    }

    private fun buildCityWallSegment(): GpuMesh {
        val b = LowPolyBuilder()
        b.addBeveledPlate(Vec3(0f, 2.3f, 0f), 8.2f, 7.8f, 1.85f, 1.55f, 4.6f, 0.12f, stoneMid)
        // Faceted crenelations along top parapet
        for (cx in listOf(-3.1f, -1.55f, 0f, 1.55f, 3.1f)) {
            b.addBeveledPlate(Vec3(cx, 4.92f, 0.56f), 0.92f, 0.78f, 0.55f, 0.45f, 0.78f, 0.05f, stoneLight)
        }
        return b.buildGpuMesh()
    }

    private fun buildCityWatchtower(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(0f, 2.35f, 2.35f, stoneDark),
                LatheRing(5.8f, 1.88f, 1.88f, stoneMid),
                LatheRing(6.1f, 2.25f, 2.25f, stoneLight),
                LatheRing(6.4f, 2.55f, 2.55f, roofBlueGold),
                LatheRing(10.2f, 0.08f, 0.08f, goldTrim),
            ),
            sides = 8, radialJitter = 0.03f, seed = 431,
        )
        return b.buildGpuMesh()
    }

    private fun buildCityGatehouse(): GpuMesh {
        val b = LowPolyBuilder()
        for (sx in listOf(-4.2f, 4.2f)) {
            b.addLathe(
                rings = listOf(
                    LatheRing(0f, 2.0f, 2.0f, stoneDark),
                    LatheRing(6.4f, 1.72f, 1.72f, stoneMid),
                    LatheRing(6.7f, 2.2f, 2.2f, roofBlueGold),
                    LatheRing(9.4f, 0.08f, 0.08f, goldTrim),
                ),
                sides = 7, center = Vec3(sx, 0f, 0f), seed = 443 + sx.toInt(),
            )
            b.addBeveledPlate(Vec3(sx, 4.4f, 1.9f), 0.56f, 0.66f, 0.06f, 0.06f, 2.1f, 0.02f, bannerCrimson)
        }
        // Overhead gatehouse bridge connecting twin towers
        b.addBeveledPlate(Vec3(0f, 5.15f, 0f), 7.6f, 7.2f, 2.6f, 2.3f, 2.2f, 0.14f, stoneLight)
        return b.buildGpuMesh()
    }

    private fun buildCityFountain(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(0f, 3.35f, 3.35f, stoneDark),
                LatheRing(0.55f, 3.05f, 3.05f, stoneLight),
                LatheRing(0.76f, 3.28f, 3.28f, stoneLight),
            ),
            sides = 12, seed = 457,
        )
        b.addLathe(listOf(LatheRing(0.58f, 2.75f, 2.75f, waterCyan.scale(0.8f)), LatheRing(0.62f, 2.72f, 2.72f, waterCyan)), 12)
        // Central monument obelisk holding a radiant crystal sword crest
        b.addLathe(
            rings = listOf(
                LatheRing(0.55f, 0.85f, 0.85f, stoneMid),
                LatheRing(2.85f, 0.44f, 0.44f, stoneLight),
                LatheRing(3.15f, 0.62f, 0.62f, goldTrim),
            ),
            sides = 6,
        )
        b.addDiamond(Vec3(0f, 3.85f, 0f), r = 0.36f, h = 1.25f, color = waterCyan, sides = 6)
        return b.buildGpuMesh()
    }

    private fun buildStreetLantern(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(0f, 0.24f, 0.24f, ironDark),
                LatheRing(0.32f, 0.11f, 0.11f, ironDark),
                LatheRing(2.75f, 0.08f, 0.08f, ironDark),
            ),
            sides = 6,
        )
        b.addTubeAlongPoints(
            points = listOf(Vec3(0f, 2.65f, 0f), Vec3(0.38f, 2.95f, 0f), Vec3(0.58f, 2.75f, 0f)),
            radii = listOf(0.06f, 0.06f, 0.05f),
            colors = listOf(ironDark, ironDark, ironDark),
            sides = 5,
        )
        b.addDiamond(Vec3(0.58f, 2.48f, 0f), r = 0.19f, h = 0.46f, color = windowGlow, sides = 5)
        return b.buildGpuMesh()
    }

    private fun buildWoodenFence(): GpuMesh {
        val b = LowPolyBuilder()
        for (sx in listOf(-1.6f, 0f, 1.6f)) {
            b.addLathe(listOf(LatheRing(0f, 0.11f, 0.11f, timberDark), LatheRing(1.05f, 0.09f, 0.09f, timberMid)), 5, Vec3(sx, 0f, 0f))
        }
        for (ry in listOf(0.38f, 0.78f)) {
            b.addBeveledPlate(Vec3(0f, ry, 0f), 3.45f, 3.40f, 0.12f, 0.10f, 0.14f, 0.02f, timberMid)
        }
        return b.buildGpuMesh()
    }

    private fun buildFlowerBed(): GpuMesh {
        val b = LowPolyBuilder()
        b.addBeveledPlate(Vec3(0f, 0.10f, 0f), 2.1f, 1.95f, 1.25f, 1.15f, 0.20f, 0.04f, timberDark)
        val colors = listOf(Rgb.fromHex(0xE85D75), Rgb.fromHex(0xFFD166), Rgb.fromHex(0xA682FF), Rgb.fromHex(0xFF9F68))
        for (i in 0..5) {
            val ox = (hashFloat(i * 19 + 3) - 0.5f) * 1.45f
            val oz = (hashFloat(i * 29 + 7) - 0.5f) * 0.72f
            b.addDisplacedIcosphere(Vec3(ox, 0.28f, oz), 0.18f, 0.16f, 0.18f, 0, colors[i % colors.size], null, 0.18f, seed = i * 13)
        }
        return b.buildGpuMesh()
    }

    private fun buildCrateBarrelCluster(): GpuMesh {
        val b = LowPolyBuilder()
        for ((bx, bz) in listOf(-0.42f to -0.15f, 0.40f to 0.12f, -0.05f to 0.52f)) {
            b.addLathe(
                rings = listOf(
                    LatheRing(0f, 0.30f, 0.30f, timberDark),
                    LatheRing(0.45f, 0.38f, 0.38f, timberMid),
                    LatheRing(0.88f, 0.30f, 0.30f, timberDark),
                ),
                sides = 7, center = Vec3(bx, 0f, bz), seed = (bx * 100).toInt() + 17,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildTownPine(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(0f, 0.36f, 0.36f, timberDark),
                LatheRing(1.9f, 0.24f, 0.24f, timberMid),
            ),
            sides = 6,
        )
        for (tier in 0..2) {
            val y = 1.45f + tier * 1.25f
            val r = 2.05f - tier * 0.46f
            b.addPineFrondTier(y, r, r * 0.62f, 2.05f, 0.26f, 6, pineTop.mix(pineDark, 0.25f - tier * 0.1f), pineDark, tier * 0.5f, 83 + tier * 17)
        }
        return b.buildGpuMesh()
    }

}
