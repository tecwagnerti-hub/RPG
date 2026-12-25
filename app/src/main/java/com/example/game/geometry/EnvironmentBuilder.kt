package com.example.game.geometry

import com.example.game.math.Rgb
import com.example.game.math.Vec3
import com.example.game.math.hashFloat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class EnvironmentMeshes(
    val wallRockA: GpuMesh,
    val wallRockB: GpuMesh,
    val pineTreeA: GpuMesh,
    val pineTreeB: GpuMesh,
    val deadTree: GpuMesh,
    val groundTile: GpuMesh,
    val shrub: GpuMesh,
    val mushrooms: GpuMesh,
    val waystone: GpuMesh,
    val visionCone: GpuMesh,
    val backstabArc: GpuMesh,
    val heroRing: GpuMesh,
    val slashArc: GpuMesh,
    val emberShard: GpuMesh,
    val entranceArch: GpuMesh,
    val exitDoorFrame: GpuMesh,
    val exitDoorLeaf: GpuMesh,
    val voidPortal: GpuMesh,
    val magicCircle: GpuMesh,
    val magicOrb: GpuMesh,
    val waveRing: GpuMesh,
    val magicPillar: GpuMesh,
    val rockSpike: GpuMesh,
    val boltPrism: GpuMesh,
    val battleArenaFloor: GpuMesh,
    val targetReticle: GpuMesh,
) {
    fun release() {
        wallRockA.release()
        wallRockB.release()
        pineTreeA.release()
        pineTreeB.release()
        deadTree.release()
        groundTile.release()
        shrub.release()
        mushrooms.release()
        waystone.release()
        visionCone.release()
        backstabArc.release()
        heroRing.release()
        slashArc.release()
        emberShard.release()
        entranceArch.release()
        exitDoorFrame.release()
        exitDoorLeaf.release()
        voidPortal.release()
        magicCircle.release()
        magicOrb.release()
        waveRing.release()
        magicPillar.release()
        rockSpike.release()
        boltPrism.release()
        battleArenaFloor.release()
        targetReticle.release()
    }
}

object EnvironmentBuilder {
    private val barkDark = Rgb.fromHex(0x2F2218)
    private val barkWarm = Rgb.fromHex(0x473325)
    private val pineDeep = Rgb.fromHex(0x162F24)
    private val pineMid = Rgb.fromHex(0x234A34)
    private val pineTop = Rgb.fromHex(0x366843)
    private val mossBright = Rgb.fromHex(0x3D6E41)
    private val mossDark = Rgb.fromHex(0x223E29)
    private val rockDark = Rgb.fromHex(0x2A312F)
    private val rockMid = Rgb.fromHex(0x404B46)
    private val floorDark = Rgb.fromHex(0x1C281E)
    private val floorMoss = Rgb.fromHex(0x2B412C)
    private val floorDirt = Rgb.fromHex(0x3B3023)
    private val runeAmber = Rgb.fromHex(0xF5B54D)

    fun buildAll(tileSize: Float): EnvironmentMeshes = EnvironmentMeshes(
        wallRockA = buildCliffCluster(seed = 101, tileSize = tileSize),
        wallRockB = buildCliffCluster(seed = 211, tileSize = tileSize),
        pineTreeA = buildPineTree(seed = 17, heightScale = 1.0f),
        pineTreeB = buildPineTree(seed = 43, heightScale = 1.18f),
        deadTree = buildDeadTree(seed = 88),
        groundTile = buildGroundTile(tileSize = tileSize),
        shrub = buildShrub(seed = 33),
        mushrooms = buildMushroomCluster(),
        waystone = buildWaystone(),
        visionCone = buildVisionCone(),
        backstabArc = buildBackstabArc(),
        heroRing = buildHeroRing(),
        slashArc = buildSlashArc(),
        emberShard = buildEmberShard(),
        entranceArch = buildEntranceArch(),
        exitDoorFrame = buildExitDoorFrame(),
        exitDoorLeaf = buildExitDoorLeaf(),
        voidPortal = buildVoidPortal(),
        magicCircle = buildMagicCircle(),
        magicOrb = buildMagicOrb(),
        waveRing = buildWaveRing(),
        magicPillar = buildMagicPillar(),
        rockSpike = buildRockSpike(),
        boltPrism = buildBoltPrism(),
        battleArenaFloor = buildBattleArenaFloor(),
        targetReticle = buildTargetReticle(),
    )

    /**
     * Sculpted labyrinth wall formation: cluster of displaced mossy cliffs, stacked stone slabs,
     * ancient carved monolith edge, and entangled roots. Zero plain cubes!
     */
    private fun buildCliffCluster(seed: Int, tileSize: Float): GpuMesh = LowPolyBuilder().apply {
        val half = tileSize * 0.48f
        // Central massive sculpted boulder cliff pillar
        addDisplacedIcosphere(
            center = Vec3(0f, 1.55f, 0f),
            rx = half * 0.86f,
            ry = 2.05f,
            rz = half * 0.86f,
            subdivisions = 2,
            baseColor = rockDark,
            topColor = mossBright,
            noiseAmount = 0.24f,
            seed = seed,
            flattenBottom = 0.35f,
            colorJitter = 0.04f,
        )
        // Surrounding buttress rocks to seal corridor sightlines cleanly without boxy walls
        val offsets = listOf(
            Triple(-half * 0.46f, 0.92f, -half * 0.42f),
            Triple(half * 0.45f, 1.10f, -half * 0.38f),
            Triple(-half * 0.40f, 0.85f, half * 0.44f),
            Triple(half * 0.44f, 0.98f, half * 0.42f),
        )
        offsets.forEachIndexed { i, (ox, h, oz) ->
            addDisplacedIcosphere(
                center = Vec3(ox, h * 0.72f, oz),
                rx = half * 0.56f,
                ry = h * 1.12f,
                rz = half * 0.54f,
                subdivisions = 1,
                baseColor = rockMid.scale(0.88f),
                topColor = mossDark,
                noiseAmount = 0.25f,
                seed = seed + i * 19 + 7,
                flattenBottom = 0.30f,
            )
        }
        // Perched twisted root tendrils wrapping over stone
        addTubeAlongPoints(
            points = listOf(
                Vec3(-half * 0.55f, 0.0f, half * 0.55f),
                Vec3(-half * 0.35f, 0.85f, half * 0.48f),
                Vec3(0.05f, 1.45f, half * 0.32f),
            ),
            radii = listOf(0.14f, 0.10f, 0.05f),
            colors = listOf(barkDark, barkWarm, barkDark),
            sides = 5,
        )
        // Perched mini pine / bush crest on top of the cliff for dense forest canopy feel
        addPineFrondTier(
            centerY = 3.15f + hashFloat(seed + 5) * 0.4f,
            radiusOuter = half * 0.95f,
            radiusInner = half * 0.48f,
            height = 1.65f,
            droop = 0.22f,
            points = 6,
            colorTop = pineTop,
            colorUnder = pineDeep,
            twist = hashFloat(seed) * 1.4f,
            seed = seed + 3,
        )
        addPineFrondTier(
            centerY = 4.25f + hashFloat(seed + 9) * 0.3f,
            radiusOuter = half * 0.62f,
            radiusInner = half * 0.32f,
            height = 1.45f,
            droop = 0.16f,
            points = 5,
            colorTop = pineMid,
            colorUnder = pineDeep,
            twist = 0.7f,
            seed = seed + 11,
        )
    }.buildGpuMesh()

    /**
     * Gnarled tall evergreen pine tree with buttress roots, curved bark trunk,
     * and 4 star-shaped drooping frond tiers.
     */
    private fun buildPineTree(seed: Int, heightScale: Float): GpuMesh = LowPolyBuilder().apply {
        val leanX = (hashFloat(seed + 1) - 0.5f) * 0.28f
        val leanZ = (hashFloat(seed + 2) - 0.5f) * 0.28f
        // Sinuous tapered trunk
        addTubeAlongPoints(
            points = listOf(
                Vec3(0f, -0.08f, 0f),
                Vec3(leanX * 0.3f, 1.3f * heightScale, leanZ * 0.3f),
                Vec3(leanX * 0.8f, 2.9f * heightScale, leanZ * 0.8f),
                Vec3(leanX, 4.4f * heightScale, leanZ),
            ),
            radii = listOf(0.32f, 0.22f, 0.15f, 0.08f),
            colors = listOf(barkDark, barkWarm, barkDark, barkDark),
            sides = 6,
            radialJitter = 0.10f,
            seed = seed,
        )
        // Flared roots gripping the mossy floor
        val twoPi = (2.0 * PI).toFloat()
        for (i in 0 until 4) {
            val ang = (i.toFloat() / 4) * twoPi + hashFloat(seed + i * 7) * 0.5f
            addTubeAlongPoints(
                points = listOf(
                    Vec3(cos(ang) * 0.16f, 0.42f, sin(ang) * 0.16f),
                    Vec3(cos(ang) * 0.52f, 0.14f, sin(ang) * 0.52f),
                    Vec3(cos(ang) * 0.80f, -0.04f, sin(ang) * 0.80f),
                ),
                radii = listOf(0.11f, 0.08f, 0.03f),
                colors = listOf(barkWarm, barkDark, mossDark),
                sides = 4,
            )
        }
        // Layered drooping evergreen frond tiers
        val tiers = listOf(
            Triple(1.75f * heightScale, 1.72f, 1.55f),
            Triple(2.75f * heightScale, 1.40f, 1.45f),
            Triple(3.65f * heightScale, 1.05f, 1.35f),
            Triple(4.45f * heightScale, 0.68f, 1.25f),
        )
        tiers.forEachIndexed { idx, (cy, outerR, h) ->
            addPineFrondTier(
                centerY = cy,
                radiusOuter = outerR,
                radiusInner = outerR * 0.52f,
                height = h,
                droop = 0.25f - idx * 0.03f,
                points = if (idx < 2) 7 else 5,
                colorTop = if (idx % 2 == 0) pineMid else pineTop,
                colorUnder = pineDeep,
                twist = idx * 0.48f + hashFloat(seed + idx) * 0.8f,
                seed = seed + idx * 13,
            )
        }
    }.buildGpuMesh()

    private fun buildDeadTree(seed: Int): GpuMesh = LowPolyBuilder().apply {
        val ashBark = Rgb.fromHex(0x3B342D)
        val ashLight = Rgb.fromHex(0x564B41)
        addTubeAlongPoints(
            points = listOf(
                Vec3(0f, -0.08f, 0f),
                Vec3(0.15f, 1.2f, 0.08f),
                Vec3(-0.08f, 2.5f, -0.14f),
                Vec3(0.22f, 3.6f, 0.04f),
            ),
            radii = listOf(0.30f, 0.20f, 0.13f, 0.05f),
            colors = listOf(ashBark, ashLight, ashBark, ashLight),
            sides = 6,
            radialJitter = 0.12f,
            seed = seed,
        )
        val branches = listOf(
            listOf(Vec3(0.08f, 1.75f, 0.0f), Vec3(0.85f, 2.45f, 0.48f), Vec3(1.32f, 3.10f, 0.72f)),
            listOf(Vec3(-0.04f, 2.25f, -0.10f), Vec3(-0.78f, 2.85f, -0.45f), Vec3(-1.24f, 3.55f, -0.60f)),
            listOf(Vec3(0.10f, 2.95f, -0.05f), Vec3(-0.42f, 3.55f, 0.56f), Vec3(-0.62f, 4.05f, 0.84f)),
        )
        for (pts in branches) {
            addTubeAlongPoints(
                points = pts,
                radii = listOf(0.10f, 0.06f, 0.018f),
                colors = listOf(ashBark, ashLight, ashLight),
                sides = 4,
            )
        }
    }.buildGpuMesh()

    /**
     * Subdivided slightly undulating mossy forest floor tile with embedded stepping stones.
     */
    private fun buildGroundTile(tileSize: Float): GpuMesh = LowPolyBuilder().apply {
        val cells = 4
        val step = tileSize / cells
        val half = tileSize * 0.5f
        val pts = Array(cells + 1) { gz ->
            Array(cells + 1) { gx ->
                val x = -half + gx * step
                val z = -half + gz * step
                val isEdge = gx == 0 || gx == cells || gz == 0 || gz == cells
                val y = if (isEdge) 0f else (sin(x * 1.1f) * cos(z * 1.2f)) * 0.06f
                Vec3(x, y, z)
            }
        }
        for (gz in 0 until cells) {
            for (gx in 0 until cells) {
                val centerDist = kotlin.math.hypot((gx - 1.5f).toDouble(), (gz - 1.5f).toDouble()).toFloat()
                val col = when {
                    centerDist < 0.9f -> floorDirt.mix(floorMoss, 0.35f)
                    (gx + gz) % 2 == 0 -> floorMoss
                    else -> floorDark
                }
                addQuad(
                    pts[gz][gx], pts[gz + 1][gx], pts[gz + 1][gx + 1], pts[gz][gx + 1],
                    col, 1f, 0.025f, flipDiag = (gx + gz) % 2 == 1,
                )
            }
        }
        // Embedded irregular flat mossy flagstones
        addLathe(
            rings = listOf(
                LatheRing(-0.02f, 0.52f, 0.44f, rockDark, offsetX = 0.25f, offsetZ = -0.18f),
                LatheRing(0.05f, 0.45f, 0.37f, rockMid, offsetX = 0.25f, offsetZ = -0.18f),
            ),
            sides = 6,
            radialJitter = 0.14f,
            seed = 55,
            capBottom = false,
        )
    }.buildGpuMesh()

    private fun buildShrub(seed: Int): GpuMesh = LowPolyBuilder().apply {
        addDisplacedIcosphere(Vec3(0f, 0.28f, 0f), 0.46f, 0.34f, 0.44f, 1, mossDark, mossBright, 0.24f, seed, flattenBottom = 0.4f)
        addDisplacedIcosphere(Vec3(0.30f, 0.20f, 0.18f), 0.32f, 0.24f, 0.30f, 1, pineDeep, mossBright, 0.22f, seed + 5, flattenBottom = 0.3f)
        addDisplacedIcosphere(Vec3(-0.26f, 0.22f, -0.16f), 0.28f, 0.26f, 0.28f, 1, pineMid, pineTop, 0.20f, seed + 9, flattenBottom = 0.3f)
    }.buildGpuMesh()

    private fun buildMushroomCluster(): GpuMesh = LowPolyBuilder().apply {
        val stem = Rgb.fromHex(0xC7BFA9)
        val capGlow = Rgb.fromHex(0xE89B45)
        val specs = listOf(
            Triple(Vec3(0f, 0f, 0f), 0.34f, 0.22f),
            Triple(Vec3(0.24f, 0f, 0.14f), 0.24f, 0.15f),
            Triple(Vec3(-0.18f, 0f, 0.18f), 0.19f, 0.12f),
        )
        for ((pos, h, r) in specs) {
            addTubeAlongPoints(
                points = listOf(pos, pos + Vec3(0.03f, h, -0.02f)),
                radii = listOf(r * 0.26f, r * 0.18f),
                colors = listOf(stem.scale(0.8f), stem),
                sides = 5,
            )
            addPineFrondTier(
                centerY = h - 0.02f,
                radiusOuter = r,
                radiusInner = r * 0.85f,
                height = r * 0.72f,
                droop = 0.04f,
                points = 4,
                colorTop = capGlow,
                colorUnder = stem.scale(0.7f),
                twist = pos.x * 2f,
                seed = 7,
            )
        }
    }.buildGpuMesh()

    /**
     * Ancient forest runic waystone shrine marking clearing / goal.
     */
    private fun buildWaystone(): GpuMesh = LowPolyBuilder().apply {
        // Stepped stone dais
        addLathe(
            rings = listOf(
                LatheRing(0.0f, 1.05f, 1.05f, rockDark),
                LatheRing(0.18f, 0.92f, 0.92f, rockMid),
                LatheRing(0.32f, 0.68f, 0.68f, mossDark),
            ),
            sides = 7,
            radialJitter = 0.08f,
            seed = 66,
            capBottom = false,
        )
        // Tapered monolith obelisk
        addLathe(
            rings = listOf(
                LatheRing(0.28f, 0.42f, 0.30f, rockMid),
                LatheRing(1.25f, 0.34f, 0.24f, rockDark),
                LatheRing(2.15f, 0.24f, 0.18f, rockMid),
                LatheRing(2.58f, 0.06f, 0.05f, rockMid.scale(1.1f), capBulge = 0.12f),
            ),
            sides = 6,
            radialJitter = 0.10f,
            seed = 72,
        )
        // Glowing amber rune crystals embedded front & back
        addDiamond(Vec3(0f, 1.38f, 0.28f), 0.11f, 0.42f, runeAmber, 4)
        addDiamond(Vec3(0f, 1.38f, -0.28f), 0.11f, 0.42f, runeAmber, 4)
        addDiamond(Vec3(0f, 2.95f, 0f), 0.16f, 0.36f, runeAmber, 5)
    }.buildGpuMesh()

    /**
     * Monster field-of-view ground sector wedge (front + sides, ~215° arc).
     * Local forward is +Z.
     */
    private fun buildVisionCone(): GpuMesh = LowPolyBuilder().apply {
        addGroundArcSector(
            centerY = 0.06f,
            innerRadius = 0.65f,
            outerRadius = 1.0f, // Scaled dynamically per monster visionRange
            halfAngleRad = 1.88f, // ~108 deg half angle => 216 deg front+sides!
            centerAngleRad = 0f,
            segments = 24,
            colorInner = Rgb.fromHex(0xF5B54D),
            colorOuter = Rgb.fromHex(0xE07A38),
            alphaInner = 0.34f,
            alphaOuter = 0.02f,
        )
    }.buildGpuMesh()

    /**
     * Subtle emerald stealth backstab arc directly behind a monster (-Z).
     */
    private fun buildBackstabArc(): GpuMesh = LowPolyBuilder().apply {
        addGroundArcSector(
            centerY = 0.07f,
            innerRadius = 0.55f,
            outerRadius = 1.45f,
            halfAngleRad = 1.15f,
            centerAngleRad = PI.toFloat(),
            segments = 16,
            colorInner = Rgb.fromHex(0x52C281),
            colorOuter = Rgb.fromHex(0x52C281),
            alphaInner = 0.42f,
            alphaOuter = 0.04f,
        )
    }.buildGpuMesh()

    private fun buildHeroRing(): GpuMesh = LowPolyBuilder().apply {
        addGroundArcSector(
            centerY = 0.05f,
            innerRadius = 0.52f,
            outerRadius = 0.72f,
            halfAngleRad = PI.toFloat(),
            centerAngleRad = 0f,
            segments = 24,
            colorInner = Rgb.fromHex(0xE5A94C),
            colorOuter = Rgb.fromHex(0xE5A94C),
            alphaInner = 0.38f,
            alphaOuter = 0.05f,
        )
    }.buildGpuMesh()

    /**
     * Dynamic sweeping greatsword cleave arc ribbon rendered during combat swings.
     */
    private fun buildSlashArc(): GpuMesh = LowPolyBuilder().apply {
        addGroundArcSector(
            centerY = 0f,
            innerRadius = 0.95f,
            outerRadius = 2.35f,
            halfAngleRad = 1.35f,
            centerAngleRad = 0f,
            segments = 18,
            colorInner = Rgb.fromHex(0xFFD27D),
            colorOuter = Rgb.fromHex(0xEB574C),
            alphaInner = 0.90f,
            alphaOuter = 0.0f,
        )
    }.buildGpuMesh()

    private fun buildEmberShard(): GpuMesh = LowPolyBuilder().apply {
        addDiamond(Vec3.ZERO, 0.07f, 0.14f, Rgb.fromHex(0xFFD37A), 4)
    }.buildGpuMesh()

    /**
     * Sculpted mossy stone & timber Entrance Archway marking the bottom entry to the forest labyrinth.
     * Local origin at ground center, facing -Z (north into the maze).
     */
    private fun buildEntranceArch(): GpuMesh = LowPolyBuilder().apply {
        for (side in listOf(-1f, 1f)) {
            // Tapered stone buttress pillar flanking the bottom entrance
            addBeveledPlate(
                center = Vec3(side * 1.48f, 1.55f, 0f),
                widthBottom = 0.72f, widthTop = 0.58f,
                depthBottom = 0.78f, depthTop = 0.64f,
                height = 3.10f, bevel = 0.09f,
                color = rockMid,
                tiltZ = -side * 0.05f,
            )
            // Mossy stone cap & warm hanging amber beacon crystal
            addDisplacedIcosphere(
                center = Vec3(side * 1.48f, 3.18f, 0f),
                rx = 0.52f, ry = 0.28f, rz = 0.48f,
                subdivisions = 1,
                baseColor = rockDark,
                topColor = mossBright,
                noiseAmount = 0.22f,
                seed = if (side < 0) 521 else 531,
            )
            addDiamond(Vec3(side * 1.18f, 2.42f, 0.42f), 0.10f, 0.22f, runeAmber, 4)
            addDiamond(Vec3(side * 1.18f, 2.42f, -0.42f), 0.10f, 0.22f, runeAmber, 4)
        }
        // Arched gnarled timber lintel spanning between pillars
        addTubeAlongPoints(
            points = listOf(
                Vec3(-1.72f, 3.05f, 0f),
                Vec3(-0.92f, 3.55f, 0f),
                Vec3(0f, 3.78f, 0f),
                Vec3(0.92f, 3.55f, 0f),
                Vec3(1.72f, 3.05f, 0f),
            ),
            radii = listOf(0.24f, 0.26f, 0.30f, 0.26f, 0.24f),
            colors = listOf(barkDark, barkWarm, barkDark, barkWarm, barkDark),
            sides = 6,
            radialJitter = 0.10f,
            seed = 541,
        )
        // Carved stone keystone at crown
        addBeveledPlate(
            center = Vec3(0f, 3.78f, 0.08f),
            widthBottom = 0.38f, widthTop = 0.54f,
            depthBottom = 0.48f, depthTop = 0.52f,
            height = 0.56f, bevel = 0.05f,
            color = rockMid,
        )
        addDiamond(Vec3(0f, 3.78f, 0.36f), 0.09f, 0.16f, mossBright, 4)
    }.buildGpuMesh()

    /**
     * Heavy carved stone exit doorway frame recessed against the northern cliff wall.
     * Opening spans x in [-0.95, +0.95], y in [0, 2.55], facing +Z toward the player.
     */
    private fun buildExitDoorFrame(): GpuMesh = LowPolyBuilder().apply {
        val frameDark = Rgb.fromHex(0x282E2D)
        val frameMid = Rgb.fromHex(0x474E4A)
        val ironRing = Rgb.fromHex(0x23262B)
        // Left & right sculpted stone jamb columns
        for (side in listOf(-1f, 1f)) {
            addBeveledPlate(
                center = Vec3(side * 1.18f, 1.38f, 0.06f),
                widthBottom = 0.58f, widthTop = 0.48f,
                depthBottom = 0.82f, depthTop = 0.72f,
                height = 2.76f, bevel = 0.08f,
                color = frameMid,
            )
            // Plinth base
            addBeveledPlate(
                center = Vec3(side * 1.20f, 0.22f, 0.10f),
                widthBottom = 0.72f, widthTop = 0.62f,
                depthBottom = 0.96f, depthTop = 0.86f,
                height = 0.44f, bevel = 0.07f,
                color = frameDark,
            )
            // Hanging weathered torch bracket on each flank
            addTubeAlongPoints(
                points = listOf(Vec3(side * 1.18f, 2.10f, 0.46f), Vec3(side * 1.18f, 2.28f, 0.68f)),
                radii = listOf(0.055f, 0.045f),
                colors = listOf(ironRing, ironRing),
                sides = 5,
            )
            addDiamond(Vec3(side * 1.18f, 2.38f, 0.68f), 0.10f, 0.22f, runeAmber, 4)
        }
        // Sculpted curved stone archway lintel
        val archPts = listOf(
            Vec3(-1.42f, 2.55f, 0.08f),
            Vec3(-1.02f, 2.95f, 0.08f),
            Vec3(-0.48f, 3.20f, 0.08f),
            Vec3(0f, 3.28f, 0.08f),
            Vec3(0.48f, 3.20f, 0.08f),
            Vec3(1.02f, 2.95f, 0.08f),
            Vec3(1.42f, 2.55f, 0.08f),
        )
        addTubeAlongPoints(
            points = archPts,
            radii = listOf(0.32f, 0.30f, 0.29f, 0.34f, 0.29f, 0.30f, 0.32f),
            colors = List(archPts.size) { i -> if (i % 2 == 0) frameDark else frameMid },
            sides = 6,
            radialJitter = 0.08f,
            seed = 613,
        )
        // Mossy overhang cliff mound crowning the doorway
        addDisplacedIcosphere(
            center = Vec3(0f, 3.45f, -0.18f),
            rx = 1.95f, ry = 0.72f, rz = 0.95f,
            subdivisions = 1,
            baseColor = rockDark,
            topColor = mossDark,
            noiseAmount = 0.24f,
            seed = 619,
            flattenBottom = 0.4f,
        )
        // Flagstone threshold step
        addBeveledPlate(
            center = Vec3(0f, 0.08f, 0.36f),
            widthBottom = 2.65f, widthTop = 2.38f,
            depthBottom = 0.96f, depthTop = 0.80f,
            height = 0.16f, bevel = 0.04f,
            color = frameDark,
        )
        // Carved emblem diamond at archway peak
        addDiamond(Vec3(0f, 3.32f, 0.40f), 0.12f, 0.22f, runeAmber, 4)
    }.buildGpuMesh()

    /**
     * Heavy iron-bound wooden exit door leaf.
     * Local origin sits directly on the LEFT HINGE (x = 0) so rotating around Y swings it open!
     * Spans x in [0.0, 1.90], y in [0.10, 2.72].
     */
    private fun buildExitDoorLeaf(): GpuMesh = LowPolyBuilder().apply {
        val plankDark = Rgb.fromHex(0x3B2618)
        val plankMid = Rgb.fromHex(0x523420)
        val plankWarm = Rgb.fromHex(0x634026)
        val ironBand = Rgb.fromHex(0x23262C)
        val ironEdge = Rgb.fromHex(0x464C56)
        val brassHandle = Rgb.fromHex(0xC99A46)

        // 5 vertical sculpted chamfered wooden planks (slight arch height variation!)
        val plankW = 0.38f
        val heights = listOf(2.50f, 2.66f, 2.74f, 2.66f, 2.50f)
        val colors = listOf(plankDark, plankMid, plankWarm, plankMid, plankDark)
        for (i in 0 until 5) {
            val h = heights[i]
            val cx = (i + 0.5f) * plankW
            addBeveledPlate(
                center = Vec3(cx, 0.10f + h * 0.5f, 0f),
                widthBottom = plankW - 0.015f,
                widthTop = plankW - 0.015f,
                depthBottom = 0.15f,
                depthTop = 0.13f,
                height = h,
                bevel = 0.024f,
                color = colors[i],
            )
        }
        // Horizontal wrought-iron reinforcing straps across front & back
        for (hy in listOf(0.58f, 1.48f, 2.26f)) {
            addBeveledPlate(
                center = Vec3(0.95f, hy, 0.088f),
                widthBottom = 1.88f, widthTop = 1.88f,
                depthBottom = 0.045f, depthTop = 0.040f,
                height = 0.13f, bevel = 0.015f,
                color = ironBand,
            )
            addBeveledPlate(
                center = Vec3(0.95f, hy, -0.088f),
                widthBottom = 1.88f, widthTop = 1.88f,
                depthBottom = 0.045f, depthTop = 0.040f,
                height = 0.13f, bevel = 0.015f,
                color = ironBand,
            )
            // Iron rivets along strap
            for (rx in listOf(0.18f, 0.56f, 0.95f, 1.34f, 1.72f)) {
                addDiamond(Vec3(rx, hy, 0.118f), 0.030f, 0.036f, ironEdge, 4)
            }
        }
        // Heavy left hinge barrels
        for (hy in listOf(0.58f, 2.26f)) {
            addLathe(
                rings = listOf(
                    LatheRing(hy - 0.16f, 0.068f, 0.068f, ironEdge),
                    LatheRing(hy + 0.16f, 0.068f, 0.068f, ironEdge),
                ),
                sides = 6,
            )
        }
        // Lock escutcheon plate + keyhole & sculpted brass PULL RING handle (maçaneta!) on right side
        addBeveledPlate(
            center = Vec3(1.56f, 1.24f, 0.105f),
            widthBottom = 0.18f, widthTop = 0.14f,
            depthBottom = 0.04f, depthTop = 0.035f,
            height = 0.34f, bevel = 0.014f,
            color = ironBand,
        )
        addDiamond(Vec3(1.56f, 1.18f, 0.132f), 0.032f, 0.052f, Rgb.fromHex(0x050506), 4)
        // Curved brass pull handle ring (maçaneta) hanging down
        val ringPts = (0..6).map { k ->
            val a = (k.toFloat() / 6f) * (2f * PI.toFloat())
            Vec3(1.56f + cos(a) * 0.10f, 1.34f + sin(a) * 0.10f - 0.04f, 0.165f)
        }
        addTubeAlongPoints(
            points = ringPts,
            radii = List(ringPts.size) { 0.024f },
            colors = List(ringPts.size) { brassHandle },
            sides = 5,
            capStart = false,
            capEnd = false,
        )
    }.buildGpuMesh()

    /**
     * Pure pitch-black threshold void plane set just behind the exit door frame.
     * Rendered with the unlit shader in #000000 so opening the wooden door reveals absolute darkness!
     */
    private fun buildVoidPortal(): GpuMesh = LowPolyBuilder().apply {
        val black = Rgb(0f, 0f, 0f)
        val p0 = Vec3(-1.02f, 0.04f, -0.08f)
        val p1 = Vec3(1.02f, 0.04f, -0.08f)
        val p2 = Vec3(1.02f, 2.86f, -0.08f)
        val p3 = Vec3(-1.02f, 2.86f, -0.08f)
        addQuad(p0, p1, p2, p3, black, 1f, 0f)
        // Deep dark tunnel recess wings so angled cameras never peek past the void!
        addQuad(Vec3(-1.02f, 0.04f, 0.25f), Vec3(-1.02f, 0.04f, -0.10f), Vec3(-1.02f, 2.86f, -0.10f), Vec3(-1.02f, 2.86f, 0.25f), black, 1f, 0f)
        addQuad(Vec3(1.02f, 0.04f, -0.10f), Vec3(1.02f, 0.04f, 0.25f), Vec3(1.02f, 2.86f, 0.25f), Vec3(1.02f, 2.86f, -0.10f), black, 1f, 0f)
        addQuad(Vec3(-1.02f, 2.86f, -0.10f), Vec3(1.02f, 2.86f, -0.10f), Vec3(1.02f, 2.86f, 0.25f), Vec3(-1.02f, 2.86f, 0.25f), black, 1f, 0f)
    }.buildGpuMesh()

    /**
     * Ornate flat ritual magic circle with concentric rune rings, hexagram star bands, and perimeter diamond glyphs.
     * Rendered with the unlit additive shader so element tints shine vibrantly over darkened ground.
     */
    private fun buildMagicCircle(): GpuMesh = LowPolyBuilder().apply {
        val white = Rgb(1f, 1f, 1f)
        // Outer luminous seal band
        addGroundArcSector(0.06f, 1.32f, 1.56f, PI.toFloat(), 0f, 32, white, white, 0.96f, 0.20f)
        // Thin crisp inner rune band
        addGroundArcSector(0.065f, 0.88f, 0.98f, PI.toFloat(), 0f, 28, white, white, 0.92f, 0.60f)
        // Subtle core floor aura glow
        addGroundArcSector(0.055f, 0.08f, 0.88f, PI.toFloat(), 0f, 24, white, white, 0.36f, 0.06f)

        // Two interlocking equilateral triangles forming a sacred hexagram star
        for (offsetDeg in listOf(0f, 60f)) {
            for (k in 0 until 3) {
                val a0 = Math.toRadians((offsetDeg + k * 120f).toDouble()).toFloat()
                val a1 = Math.toRadians((offsetDeg + (k + 1) * 120f).toDouble()).toFloat()
                val p0 = Vec3(sin(a0) * 1.38f, 0.072f, cos(a0) * 1.38f)
                val p1 = Vec3(sin(a1) * 1.38f, 0.072f, cos(a1) * 1.38f)
                val dir = (p1 - p0).normalized()
                val perp = Vec3(-dir.z, 0f, dir.x) * 0.052f
                addQuad(p0 - perp, p0 + perp, p1 + perp, p1 - perp, white, 0.95f, 0f)
            }
        }
        // 6 glowing floating glyph diamonds around the outer ring
        for (k in 0 until 6) {
            val a = k * (PI.toFloat() / 3f)
            val cx = sin(a) * 1.62f
            val cz = cos(a) * 1.62f
            addDiamond(Vec3(cx, 0.22f, cz), 0.09f, 0.19f, white, 4)
        }
    }.buildGpuMesh()

    /**
     * Faceted glowing energy sphere used for growing conjured spell cores & projectiles (Water/Fire/Magma).
     */
    private fun buildMagicOrb(): GpuMesh = LowPolyBuilder().apply {
        val white = Rgb(1f, 1f, 1f)
        addDisplacedIcosphere(
            center = Vec3.ZERO,
            rx = 0.42f, ry = 0.42f, rz = 0.42f,
            subdivisions = 1,
            baseColor = white,
            topColor = white,
            noiseAmount = 0.14f,
            seed = 909,
        )
    }.buildGpuMesh()

    /**
     * Expanding horizontal energy shockwave / wind cyclone / water ripple band.
     */
    private fun buildWaveRing(): GpuMesh = LowPolyBuilder().apply {
        val white = Rgb(1f, 1f, 1f)
        addGroundArcSector(0.08f, 0.72f, 1.18f, PI.toFloat(), 0f, 28, white, white, 0.95f, 0.02f)
        // Slight raised lip so ring catches dramatic side cameras
        addLathe(
            rings = listOf(
                LatheRing(0.0f, 0.96f, 0.96f, white),
                LatheRing(0.24f, 1.06f, 1.06f, white),
            ),
            sides = 14,
            capBottom = false,
            capTop = false,
        )
    }.buildGpuMesh()

    /**
     * Hollow tapered hexagonal arcane pillar / firestorm / water spout surging upward.
     */
    private fun buildMagicPillar(): GpuMesh = LowPolyBuilder().apply {
        val white = Rgb(1f, 1f, 1f)
        addLathe(
            rings = listOf(
                LatheRing(0.0f, 0.85f, 0.85f, white),
                LatheRing(1.6f, 0.62f, 0.62f, white),
                LatheRing(3.4f, 0.98f, 0.98f, white),
                LatheRing(5.2f, 1.28f, 1.28f, white),
            ),
            sides = 8,
            radialJitter = 0.12f,
            seed = 777,
            capBottom = false,
            capTop = false,
        )
    }.buildGpuMesh()

    /**
     * Jagged low-poly stone monolith spike erupting from the earth (Terra / Lama / Vulcão).
     */
    private fun buildRockSpike(): GpuMesh = LowPolyBuilder().apply {
        val base = Rgb(0.45f, 0.36f, 0.28f)
        val tip = Rgb(0.84f, 0.72f, 0.56f)
        addLathe(
            rings = listOf(
                LatheRing(0.0f, 0.48f, 0.42f, base),
                LatheRing(0.75f, 0.38f, 0.32f, base.mix(tip, 0.35f)),
                LatheRing(1.65f, 0.22f, 0.18f, base.mix(tip, 0.75f)),
                LatheRing(2.35f, 0.03f, 0.03f, tip, capBulge = 0.08f),
            ),
            sides = 5,
            radialJitter = 0.22f,
            seed = 412,
            capBottom = false,
        )
    }.buildGpuMesh()

    /**
     * Sharp zig-zag lightning bolt / crystal lance prism for Raio, Água, and Neve attacks.
     */
    private fun buildBoltPrism(): GpuMesh = LowPolyBuilder().apply {
        val white = Rgb(1f, 1f, 1f)
        addTubeAlongPoints(
            points = listOf(
                Vec3(0f, 5.2f, 0f),
                Vec3(0.42f, 3.8f, -0.18f),
                Vec3(-0.34f, 2.5f, 0.22f),
                Vec3(0.32f, 1.3f, -0.12f),
                Vec3(0f, 0.0f, 0f),
            ),
            radii = List(5) { 0.14f }.mapIndexed { i, _ -> listOf(0.18f, 0.15f, 0.16f, 0.14f, 0.06f)[i] },
            colors = List(5) { white },
            sides = 5,
        )
    }.buildGpuMesh()

    /**
     * Expansive Grandia 2 HD-style circular forest battle clearing (playable radius ~9.5m,
     * scenic floor extending to 26m so no camera edge ever clips into void).
     */
    private fun buildBattleArenaFloor(): GpuMesh = LowPolyBuilder().apply {
        val segs = 32
        val radii = listOf(0f, 3.0f, 6.2f, 9.6f, 13.8f, 18.5f, 25.5f)
        val heights = listOf(0.0f, 0.02f, -0.02f, 0.06f, 0.24f, 0.85f, 2.15f)
        val twoPi = (2.0 * PI).toFloat()

        fun ringColor(rIdx: Int, sIdx: Int): Rgb {
            val h = hashFloat(rIdx * 43 + sIdx * 19 + 7)
            return when (rIdx) {
                0, 1 -> floorDirt.mix(rockMid, 0.34f + h * 0.12f)
                2 -> floorDirt.mix(floorMoss, 0.42f + h * 0.18f)
                3 -> floorMoss.mix(rockDark, 0.24f + h * 0.14f)
                4 -> floorMoss.mix(floorDark, 0.35f + h * 0.18f)
                else -> floorDark.mix(mossDark, 0.30f + h * 0.20f)
            }
        }

        // Build concentric rings cleanly outward from center
        for (rIdx in 0 until radii.size - 1) {
            val r0 = radii[rIdx]
            val r1 = radii[rIdx + 1]
            val y0 = heights[rIdx]
            val y1 = heights[rIdx + 1]
            for (s in 0 until segs) {
                val a0 = (s.toFloat() / segs) * twoPi
                val a1 = ((s + 1).toFloat() / segs) * twoPi
                val jitter0 = if (rIdx >= 3) sin(a0 * 5f + rIdx) * 0.18f else 0f
                val jitter1 = if (rIdx >= 3) sin(a1 * 5f + rIdx) * 0.18f else 0f
                val c = ringColor(rIdx, s)
                if (rIdx == 0) {
                    val pCenter = Vec3(0f, y0, 0f)
                    val p1 = Vec3(sin(a0) * r1, y1 + jitter0 * 0.2f, cos(a0) * r1)
                    val p2 = Vec3(sin(a1) * r1, y1 + jitter1 * 0.2f, cos(a1) * r1)
                    addTri(pCenter, p1, p2, c, 1f, 0.02f)
                } else {
                    val p00 = Vec3(sin(a0) * r0, y0 + (if (rIdx > 3) jitter0 * 0.5f else 0f), cos(a0) * r0)
                    val p01 = Vec3(sin(a1) * r0, y0 + (if (rIdx > 3) jitter1 * 0.5f else 0f), cos(a1) * r0)
                    val p10 = Vec3(sin(a0) * r1, y1 + jitter0, cos(a0) * r1)
                    val p11 = Vec3(sin(a1) * r1, y1 + jitter1, cos(a1) * r1)
                    addQuad(p00, p10, p11, p01, c, 1f, 0.025f, flipDiag = (rIdx + s) % 2 == 1)
                }
            }
        }

        // Embedded ancient radial flagstone slabs marking the playable Grandia arena boundary!
        for (i in 0 until 16) {
            val a = (i.toFloat() / 16f) * twoPi
            val sx = sin(a) * 9.5f
            val sz = cos(a) * 9.5f
            addLathe(
                rings = listOf(
                    LatheRing(-0.02f, 0.72f, 0.58f, rockDark, offsetX = sx, offsetZ = sz),
                    LatheRing(0.08f, 0.58f, 0.44f, rockMid, offsetX = sx, offsetZ = sz),
                ),
                sides = 6,
                radialJitter = 0.12f,
                seed = 300 + i * 17,
                capBottom = false,
            )
        }
        // Subtle inlaid mossy stone compass ring at radius ~5.2m
        for (i in 0 until 8) {
            val a = (i.toFloat() / 8f) * twoPi + 0.2f
            val sx = sin(a) * 5.2f
            val sz = cos(a) * 5.2f
            addLathe(
                rings = listOf(
                    LatheRing(-0.01f, 0.60f, 0.50f, rockDark, offsetX = sx, offsetZ = sz),
                    LatheRing(0.045f, 0.48f, 0.40f, rockMid, offsetX = sx, offsetZ = sz),
                ),
                sides = 6,
                radialJitter = 0.10f,
                seed = 420 + i * 13,
                capBottom = false,
            )
        }
    }.buildGpuMesh()

    /**
     * Crisp pulsing multi-enemy targeting ring drawn beneath the selected enemy.
     */
    private fun buildTargetReticle(): GpuMesh = LowPolyBuilder().apply {
        val white = Rgb(1f, 1f, 1f)
        for (k in 0 until 4) {
            val centerAng = k * (PI.toFloat() / 2f)
            addGroundArcSector(
                centerY = 0.08f,
                innerRadius = 0.92f,
                outerRadius = 1.18f,
                halfAngleRad = 0.52f,
                centerAngleRad = centerAng,
                segments = 8,
                colorInner = white,
                colorOuter = white,
                alphaInner = 0.95f,
                alphaOuter = 0.25f,
            )
        }
    }.buildGpuMesh()
}
