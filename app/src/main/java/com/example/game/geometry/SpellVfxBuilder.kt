package com.example.game.geometry

import com.example.game.math.Rgb
import com.example.game.math.Vec3
import com.example.game.math.hashFloat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class SpellVfxMeshes(
    val giantSword: GpuMesh,
    val volcanoCone: GpuMesh,
    val meteorRock: GpuMesh,
    val floorSlab: GpuMesh,
    val dragonHead: GpuMesh,
    val dragonSegment: GpuMesh,
    val cycloneFunnel: GpuMesh,
    val iceShard: GpuMesh,
    val leafShard: GpuMesh,
    val dragonFissure: GpuMesh,
    val dragonPillar: GpuMesh,
    val heart: GpuMesh,
) {
    fun release() {
        giantSword.release()
        volcanoCone.release()
        meteorRock.release()
        floorSlab.release()
        dragonHead.release()
        dragonSegment.release()
        cycloneFunnel.release()
        iceShard.release()
        leafShard.release()
        dragonFissure.release()
        dragonPillar.release()
        heart.release()
    }
}

/**
 * Procedural flat-shaded 3D meshes powering Grandia-inspired signature spells & SP finishers:
 * - Colossal sky greatsword (Lâmina Negra & Execução Vulcânica)
 * - Erupting volcano cone with glowing molten crater (Fúria de Vulcão)
 * - Cragged apocalyptic meteor boulder (Meteoro do Juízo)
 * - Shattered stone floor slabs (Círculo Glacial)
 * - Horned fiery dragon head + body segments (Dragão de Fogo)
 * - Swirling funnel cyclone cone + emerald leaves (Redemoinho & Ciclone)
 * - Diagonal razor ice lances (Jato Abissal & Nevasca)
 */
object SpellVfxBuilder {
    fun build(): SpellVfxMeshes = SpellVfxMeshes(
        giantSword = buildGiantSword(),
        volcanoCone = buildVolcanoCone(),
        meteorRock = buildMeteorRock(),
        floorSlab = buildFloorSlab(),
        dragonHead = buildDragonHead(),
        dragonSegment = buildDragonSegment(),
        cycloneFunnel = buildCycloneFunnel(),
        iceShard = buildIceShard(),
        leafShard = buildLeafShard(),
        dragonFissure = buildDragonFissure(),
        dragonPillar = buildDragonPillar(),
        heart = buildHeart(),
    )

    private fun buildGiantSword(): GpuMesh {
        val m = LowPolyBuilder()
        val bladeBright = Rgb(0.95f, 0.96f, 1.0f)
        val bladeCore = Rgb(0.56f, 0.64f, 0.80f)
        val guardGold = Rgb(0.98f, 0.76f, 0.28f)
        val hiltDark = Rgb(0.28f, 0.20f, 0.24f)

        // Tip pointing DOWN at y = 0 so grounding onto enemy pos hits cleanly
        m.addLathe(
            rings = listOf(
                LatheRing(0.0f, 0.04f, 0.02f, bladeBright, capBulge = 0.02f),
                LatheRing(0.85f, 0.56f, 0.14f, bladeBright),
                LatheRing(2.85f, 0.62f, 0.16f, bladeCore),
                LatheRing(4.35f, 0.50f, 0.14f, bladeCore),
            ),
            sides = 4,
            capBottom = true,
            capTop = true,
        )
        // Beveled central fuller & ornate crossguard
        m.addBeveledPlate(Vec3(0f, 4.48f, 0f), 2.30f, 2.05f, 0.42f, 0.36f, 0.38f, 0.08f, guardGold)
        m.addBeveledPlate(Vec3(-1.12f, 4.62f, 0f), 0.30f, 0.24f, 0.34f, 0.28f, 0.62f, 0.06f, guardGold, tiltZ = 0.22f)
        m.addBeveledPlate(Vec3(1.12f, 4.62f, 0f), 0.30f, 0.24f, 0.34f, 0.28f, 0.62f, 0.06f, guardGold, tiltZ = -0.22f)
        // Hilt & faceted pommel
        m.addLathe(
            rings = listOf(
                LatheRing(4.65f, 0.16f, 0.16f, hiltDark),
                LatheRing(6.15f, 0.14f, 0.14f, hiltDark),
            ),
            sides = 6,
            capBottom = false,
            capTop = true,
        )
        m.addDiamond(Vec3(0f, 6.45f, 0f), 0.34f, 0.64f, guardGold, sides = 6)
        return m.buildGpuMesh()
    }

    private fun buildVolcanoCone(): GpuMesh {
        val m = LowPolyBuilder()
        val rockDark = Rgb(0.24f, 0.18f, 0.17f)
        val rockWarm = Rgb(0.46f, 0.23f, 0.15f)
        val lavaBright = Rgb(1.0f, 0.48f, 0.12f)
        val lavaCore = Rgb(1.0f, 0.90f, 0.32f)
        val segs = 12
        val baseR = 3.25f
        val topR = 1.15f
        val height = 3.05f

        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            val j0 = 0.88f + hashFloat(i * 19 + 3) * 0.24f
            val j1 = 0.88f + hashFloat((i + 1) % segs * 19 + 3) * 0.24f
            val b0 = Vec3(sin(a0) * baseR * j0, -0.08f, cos(a0) * baseR * j0)
            val b1 = Vec3(sin(a1) * baseR * j1, -0.08f, cos(a1) * baseR * j1)
            val t0 = Vec3(sin(a0) * topR * (0.94f + hashFloat(i * 7) * 0.12f), height, cos(a0) * topR * (0.94f + hashFloat(i * 7) * 0.12f))
            val t1 = Vec3(sin(a1) * topR * (0.94f + hashFloat((i + 1) % segs * 7) * 0.12f), height, cos(a1) * topR * (0.94f + hashFloat((i + 1) % segs * 7) * 0.12f))
            val col = if (i % 3 == 0) rockWarm else rockDark
            m.addQuad(b0, b1, t1, t0, col)
            if (i % 3 == 0) {
                val vm0 = Vec3(sin(a0) * 1.98f, height * 0.50f, cos(a0) * 1.98f)
                val vm1 = Vec3(sin(a1) * 1.98f, height * 0.50f, cos(a1) * 1.98f)
                m.addQuad(vm0, vm1, t1, t0, lavaBright)
            }
            val center = Vec3(0f, height - 0.14f, 0f)
            m.addTri(t0, t1, center, if (i % 2 == 0) lavaCore else lavaBright)
        }
        return m.buildGpuMesh()
    }

    private fun buildMeteorRock(): GpuMesh {
        val m = LowPolyBuilder()
        val rock = Rgb(0.32f, 0.20f, 0.16f)
        val magma = Rgb(1.0f, 0.44f, 0.12f)
        val core = Rgb(1.0f, 0.88f, 0.34f)
        m.addDisplacedIcosphere(
            center = Vec3.ZERO,
            rx = 1.65f, ry = 1.45f, rz = 1.65f,
            subdivisions = 1,
            baseColor = rock,
            topColor = magma,
            noiseAmount = 0.24f,
            seed = 41,
        )
        for (i in 0 until 6) {
            val a = i * (2f * PI.toFloat() / 6f)
            val ox = sin(a) * 1.10f
            val oy = (hashFloat(i * 17) - 0.5f) * 1.0f
            val oz = cos(a) * 1.10f
            m.addDiamond(Vec3(ox, oy, oz), 0.48f, 0.82f, if (i % 2 == 0) magma else core, sides = 5)
        }
        return m.buildGpuMesh()
    }

    private fun buildFloorSlab(): GpuMesh {
        val m = LowPolyBuilder()
        val stoneSide = Rgb(0.30f, 0.38f, 0.46f)
        val stoneTop = Rgb(0.62f, 0.72f, 0.82f)
        m.addBeveledPlate(Vec3(0f, 0f, 0f), 1.24f, 1.08f, 0.94f, 0.82f, 0.30f, 0.06f, stoneSide)
        m.addBeveledPlate(Vec3(0f, 0.16f, 0f), 1.02f, 0.90f, 0.76f, 0.66f, 0.10f, 0.03f, stoneTop)
        return m.buildGpuMesh()
    }

    private fun buildDragonHead(): GpuMesh {
        val m = LowPolyBuilder()
        val scaleHot = Rgb(1.0f, 0.38f, 0.10f)
        val crestGold = Rgb(1.0f, 0.84f, 0.28f)
        val jawDark = Rgb(0.75f, 0.16f, 0.08f)
        // Elongated fierce snout pointing +Z
        m.addBeveledPlate(Vec3(0f, 0.14f, 0.36f), 0.96f, 0.68f, 1.42f, 1.08f, 0.68f, 0.12f, scaleHot)
        m.addBeveledPlate(Vec3(0f, -0.26f, 0.50f), 0.76f, 0.56f, 1.18f, 0.90f, 0.28f, 0.06f, jawDark, tiltX = 0.12f)
        // Fiery snout spike
        m.addDiamond(Vec3(0f, 0.22f, 1.16f), 0.28f, 0.62f, crestGold, sides = 4)
        // Twin swept-back dragon horns
        m.addTubeAlongPoints(
            points = listOf(Vec3(-0.36f, 0.38f, -0.10f), Vec3(-0.56f, 0.66f, -0.62f), Vec3(-0.62f, 0.92f, -1.10f)),
            radii = listOf(0.16f, 0.11f, 0.04f),
            colors = listOf(crestGold, scaleHot, crestGold),
            sides = 5,
        )
        m.addTubeAlongPoints(
            points = listOf(Vec3(0.36f, 0.38f, -0.10f), Vec3(0.56f, 0.66f, -0.62f), Vec3(0.62f, 0.92f, -1.10f)),
            radii = listOf(0.16f, 0.11f, 0.04f),
            colors = listOf(crestGold, scaleHot, crestGold),
            sides = 5,
        )
        // Glowing white-yellow eyes
        m.addDiamond(Vec3(-0.42f, 0.26f, 0.55f), 0.14f, 0.24f, Rgb(1.0f, 0.98f, 0.78f), sides = 4)
        m.addDiamond(Vec3(0.42f, 0.26f, 0.55f), 0.14f, 0.24f, Rgb(1.0f, 0.98f, 0.78f), sides = 4)
        return m.buildGpuMesh()
    }

    private fun buildDragonSegment(): GpuMesh {
        val m = LowPolyBuilder()
        val body = Rgb(1.0f, 0.42f, 0.10f)
        val spine = Rgb(1.0f, 0.88f, 0.28f)
        m.addDisplacedIcosphere(Vec3.ZERO, 0.62f, 0.54f, 0.82f, 0, body, spine, noiseAmount = 0.14f, seed = 23)
        m.addDiamond(Vec3(0f, 0.56f, 0f), 0.18f, 0.54f, spine, sides = 4)
        return m.buildGpuMesh()
    }

    private fun buildCycloneFunnel(): GpuMesh {
        val m = LowPolyBuilder()
        val outer = Rgb(0.58f, 1.0f, 0.88f)
        val inner = Rgb(0.86f, 1.0f, 0.98f)
        val segs = 14
        val rings = 5
        for (r in 0 until rings) {
            val t0 = r.toFloat() / rings
            val t1 = (r + 1).toFloat() / rings
            val y0 = t0 * 5.2f
            val y1 = t1 * 5.2f
            val rad0 = 0.65f + t0 * t0 * 2.55f
            val rad1 = 0.65f + t1 * t1 * 2.55f
            val twist0 = t0 * 2.2f
            val twist1 = t1 * 2.2f
            for (s in 0 until segs) {
                val a0 = (s.toFloat() / segs) * 2f * PI.toFloat()
                val a1 = ((s + 1).toFloat() / segs) * 2f * PI.toFloat()
                val p00 = Vec3(sin(a0 + twist0) * rad0, y0, cos(a0 + twist0) * rad0)
                val p10 = Vec3(sin(a1 + twist0) * rad0, y0, cos(a1 + twist0) * rad0)
                val p11 = Vec3(sin(a1 + twist1) * rad1, y1, cos(a1 + twist1) * rad1)
                val p01 = Vec3(sin(a0 + twist1) * rad1, y1, cos(a0 + twist1) * rad1)
                if ((s + r) % 2 == 0) {
                    m.addQuad(p00, p10, p11, p01, if (r % 2 == 0) outer else inner)
                }
            }
        }
        return m.buildGpuMesh()
    }

    private fun buildIceShard(): GpuMesh {
        val m = LowPolyBuilder()
        val tip = Rgb(0.88f, 0.98f, 1.0f)
        val body = Rgb(0.32f, 0.84f, 1.0f)
        m.addDiamond(Vec3(0f, 0.25f, 0f), 0.28f, 2.35f, body, sides = 5)
        m.addDiamond(Vec3(0f, -0.35f, 0f), 0.16f, 1.15f, tip, sides = 5)
        return m.buildGpuMesh()
    }

    private fun buildLeafShard(): GpuMesh {
        val m = LowPolyBuilder()
        val green = Rgb(0.38f, 0.92f, 0.56f)
        val light = Rgb(0.76f, 1.0f, 0.68f)
        m.addBeveledPlate(Vec3(0f, 0f, 0f), 0.42f, 0.12f, 0.78f, 0.34f, 0.06f, 0.02f, green)
        m.addBeveledPlate(Vec3(0f, 0.03f, 0f), 0.20f, 0.08f, 0.52f, 0.22f, 0.04f, 0.01f, light)
        return m.buildGpuMesh()
    }

    /** Jagged multi-segment glowing ground fissure radiating along +Z for Fúria do Dragão. */
    private fun buildDragonFissure(): GpuMesh {
        val m = LowPolyBuilder()
        val coreHot = Rgb(1.0f, 0.96f, 0.72f)
        val edgeFire = Rgb(1.0f, 0.46f, 0.10f)
        val segs = 7
        val segLen = 0.92f
        for (i in 0 until segs) {
            val z0 = i * segLen
            val z1 = (i + 1) * segLen
            val taper0 = (1f - i.toFloat() / segs * 0.72f)
            val taper1 = (1f - (i + 1).toFloat() / segs * 0.85f).coerceAtLeast(0.10f)
            val zig0 = if (i == 0) 0f else (hashFloat(i * 19 + 5) - 0.5f) * 0.46f
            val zig1 = if (i == segs - 1) 0f else (hashFloat((i + 1) * 19 + 5) - 0.5f) * 0.46f
            val wCore0 = 0.18f * taper0
            val wCore1 = 0.18f * taper1
            val wOuter0 = 0.52f * taper0
            val wOuter1 = 0.52f * taper1
            val cL0 = Vec3(zig0 - wCore0, 0.07f, z0)
            val cR0 = Vec3(zig0 + wCore0, 0.07f, z0)
            val cL1 = Vec3(zig1 - wCore1, 0.07f, z1)
            val cR1 = Vec3(zig1 + wCore1, 0.07f, z1)
            val oL0 = Vec3(zig0 - wOuter0, 0.02f, z0)
            val oR0 = Vec3(zig0 + wOuter0, 0.02f, z0)
            val oL1 = Vec3(zig1 - wOuter1, 0.02f, z1)
            val oR1 = Vec3(zig1 + wOuter1, 0.02f, z1)
            m.addQuad(cL0, cR0, cR1, cL1, coreHot)
            m.addQuad(oL0, cL0, cL1, oL1, edgeFire)
            m.addQuad(cR0, oR0, oR1, cR1, edgeFire)
            if (i % 2 == 1 && i < segs - 1) {
                val side = if (i % 4 == 1) 1f else -1f
                m.addTri(
                    Vec3(zig1, 0.06f, z1),
                    Vec3(zig1 + side * 0.65f * taper0, 0.02f, z1 + 0.55f),
                    Vec3(zig1 + side * 0.18f, 0.05f, z1 + 0.18f),
                    edgeFire,
                )
            }
        }
        return m.buildGpuMesh()
    }

    /** Multi-faceted tapered octagonal flame/energy pillar with spiraling diagonal fins. */
    private fun buildDragonPillar(): GpuMesh {
        val m = LowPolyBuilder()
        val baseWhite = Rgb(1.0f, 0.96f, 0.78f)
        val midGold = Rgb(1.0f, 0.72f, 0.22f)
        val topOrange = Rgb(1.0f, 0.36f, 0.08f)
        m.addLathe(
            rings = listOf(
                LatheRing(0.0f, 1.38f, 1.38f, baseWhite),
                LatheRing(0.95f, 0.88f, 0.88f, midGold),
                LatheRing(2.80f, 0.68f, 0.68f, topOrange),
                LatheRing(5.40f, 0.96f, 0.96f, midGold),
                LatheRing(7.80f, 0.42f, 0.42f, topOrange, capBulge = 0.25f),
            ),
            sides = 8,
            capBottom = false,
            capTop = true,
        )
        // Four spiraling tapered diamond energy blades around the pillar base/shaft
        for (k in 0 until 4) {
            val a = k * (PI.toFloat() * 0.5f)
            val cx = sin(a) * 0.92f
            val cz = cos(a) * 0.92f
            m.addDiamond(Vec3(cx, 1.45f, cz), 0.34f, 2.2f, baseWhite, sides = 4)
            val a2 = a + 0.65f
            m.addDiamond(Vec3(sin(a2) * 0.78f, 3.65f, cos(a2) * 0.78f), 0.26f, 1.85f, midGold, sides = 4)
        }
        return m.buildGpuMesh()
    }

    /** Crisp 3D puffy low-poly heart sculpted from parametric contour + front/back apex fans. */
    private fun buildHeart(): GpuMesh {
        val m = LowPolyBuilder()
        val segs = 20
        val scale = 0.0125f
        val depth = 0.068f
        val pinkEdge = Rgb(1.0f, 0.42f, 0.64f)
        val roseCore = Rgb(1.0f, 0.72f, 0.84f)
        val rimPts = Array(segs) { i ->
            val t = (i.toFloat() / segs) * (2f * PI.toFloat())
            val s = sin(t)
            val x = 16f * s * s * s * scale
            val y = (13f * cos(t) - 5f * cos(2f * t) - 2f * cos(3f * t) - cos(4f * t)) * scale + 0.03f
            Vec3(x, y, 0f)
        }
        val frontApex = Vec3(0f, 0.035f, depth)
        val backApex = Vec3(0f, 0.035f, -depth)
        for (i in 0 until segs) {
            val ni = (i + 1) % segs
            val cFront = if (i % 2 == 0) roseCore else pinkEdge
            val cBack = pinkEdge.scale(0.92f)
            // Parametric heart runs clockwise as t increases; wind triangles outward
            m.addTri(rimPts[ni], rimPts[i], frontApex, cFront)
            m.addTri(rimPts[i], rimPts[ni], backApex, cBack)
        }
        return m.buildGpuMesh()
    }
}
