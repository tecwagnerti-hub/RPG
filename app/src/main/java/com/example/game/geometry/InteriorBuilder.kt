package com.example.game.geometry

import com.example.game.math.Rgb
import com.example.game.math.Vec3
import com.example.game.math.hashFloat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class InteriorTheme {
    COTTAGE,
    INN,
    FORGE,
    ARCANE_SHOP,
    CASTLE_HALL,
}

enum class InteriorPropKind {
    SHOP_COUNTER,
    TAVERN_TABLE,
    COZY_BED,
    FIREPLACE,
    FORGE_FURNACE,
    ANVIL_STATION,
    WEAPON_RACK,
    ARMOR_STAND,
    BOOKSHELF,
    POTION_TABLE,
    ROYAL_THRONE,
    WAR_TABLE,
    ROYAL_PILLAR,
    HANGING_BANNER,
    BRAZIER,
    CRATE_BARREL,
    DOOR_MAT,
    RUG_WARM,
    RUG_ROYAL,
    RUG_ARCANE,
    RUG_HERB,
    CHANDELIER,
    STAIRS_UP,
}

/**
 * Rich procedural low-poly interior architecture & furniture set (zero plain whole cubes!).
 * Every room uses cutaway JRPG framing: tall north/west/east walls with timber beams,
 * leaded glowing windows, stone foundations, and a low open southern sill so the camera
 * always enjoys an unobstructed warm view of the entire furnished room.
 */
class InteriorMeshes(
    val cottageShell: GpuMesh,
    val innShell: GpuMesh,
    val forgeShell: GpuMesh,
    val arcaneShell: GpuMesh,
    val castleHallShell: GpuMesh,
    val props: Map<InteriorPropKind, GpuMesh>,
    val doorPortalRing: GpuMesh,
) {
    fun shellFor(theme: InteriorTheme): GpuMesh = when (theme) {
        InteriorTheme.COTTAGE -> cottageShell
        InteriorTheme.INN -> innShell
        InteriorTheme.FORGE -> forgeShell
        InteriorTheme.ARCANE_SHOP -> arcaneShell
        InteriorTheme.CASTLE_HALL -> castleHallShell
    }

    fun release() {
        cottageShell.release()
        innShell.release()
        forgeShell.release()
        arcaneShell.release()
        castleHallShell.release()
        props.values.forEach { it.release() }
        doorPortalRing.release()
    }
}

object InteriorBuilder {
    private val woodFloorA = Rgb.fromHex(0x6C492C)
    private val woodFloorB = Rgb.fromHex(0x5B3C23)
    private val woodDark = Rgb.fromHex(0x3B2616)
    private val woodMid = Rgb.fromHex(0x5D3D24)
    private val plasterWarm = Rgb.fromHex(0xC8B79A)
    private val plasterSage = Rgb.fromHex(0xAEB8A8)
    private val stoneDark = Rgb.fromHex(0x373F47)
    private val stoneMid = Rgb.fromHex(0x55606A)
    private val stoneLight = Rgb.fromHex(0x7F8A94)
    private val marbleLight = Rgb.fromHex(0xB8C0C6)
    private val marbleDark = Rgb.fromHex(0x4B5560)
    private val goldTrim = Rgb.fromHex(0xE0B358)
    private val crimson = Rgb.fromHex(0x912929)
    private val royalBlue = Rgb.fromHex(0x28456A)
    private val arcanePurple = Rgb.fromHex(0x553A7E)
    private val herbTeal = Rgb.fromHex(0x2C6A68)
    private val clothCream = Rgb.fromHex(0xE7DEC5)
    private val ironDark = Rgb.fromHex(0x272C32)
    private val steelMid = Rgb.fromHex(0x7B8794)
    private val steelLight = Rgb.fromHex(0xBCC6D0)
    private val emberOrange = Rgb.fromHex(0xFF7B29)
    private val emberGold = Rgb.fromHex(0xFFD166)
    private val windowGlow = Rgb.fromHex(0xFFD27D)
    private val potionGreen = Rgb.fromHex(0x50E890)
    private val potionCyan = Rgb.fromHex(0x54D0F5)
    private val potionViolet = Rgb.fromHex(0xB87AFF)

    fun buildAll(): InteriorMeshes = InteriorMeshes(
        cottageShell = buildRoomShell(
            halfW = 5.4f, halfD = 4.6f, wallH = 3.8f,
            floorA = woodFloorA, floorB = woodFloorB,
            wallCol = plasterWarm, baseCol = stoneMid, beamCol = woodDark,
            checkerMarble = false, windowsOnSides = true, isCastle = false,
        ),
        innShell = buildRoomShell(
            halfW = 6.8f, halfD = 5.4f, wallH = 4.3f,
            floorA = woodFloorA, floorB = woodFloorB,
            wallCol = plasterWarm, baseCol = stoneDark, beamCol = woodDark,
            checkerMarble = false, windowsOnSides = true, isCastle = false,
        ),
        forgeShell = buildRoomShell(
            halfW = 5.8f, halfD = 4.8f, wallH = 4.0f,
            floorA = stoneDark, floorB = stoneMid,
            wallCol = stoneDark.mix(stoneMid, 0.45f), baseCol = ironDark, beamCol = woodDark,
            checkerMarble = false, windowsOnSides = false, isCastle = false,
        ),
        arcaneShell = buildRoomShell(
            halfW = 5.6f, halfD = 4.8f, wallH = 4.2f,
            floorA = marbleDark, floorB = woodFloorB.mix(arcanePurple, 0.25f),
            wallCol = plasterSage.mix(arcanePurple, 0.22f), baseCol = stoneDark, beamCol = woodDark,
            checkerMarble = true, windowsOnSides = true, isCastle = false,
        ),
        castleHallShell = buildRoomShell(
            halfW = 8.4f, halfD = 8.8f, wallH = 5.8f,
            floorA = marbleLight, floorB = marbleDark,
            wallCol = stoneMid.mix(stoneLight, 0.35f), baseCol = stoneDark, beamCol = stoneLight,
            checkerMarble = true, windowsOnSides = true, isCastle = true,
        ),
        props = mapOf(
            InteriorPropKind.SHOP_COUNTER to buildShopCounter(),
            InteriorPropKind.TAVERN_TABLE to buildTavernTable(),
            InteriorPropKind.COZY_BED to buildCozyBed(),
            InteriorPropKind.FIREPLACE to buildFireplace(),
            InteriorPropKind.FORGE_FURNACE to buildForgeFurnace(),
            InteriorPropKind.ANVIL_STATION to buildAnvilStation(),
            InteriorPropKind.WEAPON_RACK to buildWeaponRack(),
            InteriorPropKind.ARMOR_STAND to buildArmorStand(),
            InteriorPropKind.BOOKSHELF to buildBookshelf(),
            InteriorPropKind.POTION_TABLE to buildPotionTable(),
            InteriorPropKind.ROYAL_THRONE to buildRoyalThrone(),
            InteriorPropKind.WAR_TABLE to buildWarTable(),
            InteriorPropKind.ROYAL_PILLAR to buildRoyalPillar(),
            InteriorPropKind.HANGING_BANNER to buildHangingBanner(),
            InteriorPropKind.BRAZIER to buildInteriorBrazier(),
            InteriorPropKind.CRATE_BARREL to buildCrateBarrel(),
            InteriorPropKind.DOOR_MAT to buildDoorMat(),
            InteriorPropKind.RUG_WARM to buildRug(crimson, goldTrim, 3.8f, 2.5f),
            InteriorPropKind.RUG_ROYAL to buildRug(crimson, goldTrim, 3.4f, 11.4f),
            InteriorPropKind.RUG_ARCANE to buildRug(arcanePurple, goldTrim, 3.6f, 3.0f),
            InteriorPropKind.RUG_HERB to buildRug(herbTeal, clothCream, 3.4f, 2.4f),
            InteriorPropKind.CHANDELIER to buildChandelier(),
            InteriorPropKind.STAIRS_UP to buildStairsUp(),
        ),
        doorPortalRing = buildDoorPortalRing(),
    )

    private fun buildRoomShell(
        halfW: Float,
        halfD: Float,
        wallH: Float,
        floorA: Rgb,
        floorB: Rgb,
        wallCol: Rgb,
        baseCol: Rgb,
        beamCol: Rgb,
        checkerMarble: Boolean,
        windowsOnSides: Boolean,
        isCastle: Boolean,
    ): GpuMesh {
        val b = LowPolyBuilder()
        // Outer plinth apron under the floor so there's zero void peeking at edges
        b.addBeveledPlate(
            Vec3(0f, -0.26f, 0f),
            widthBottom = halfW * 2f + 1.4f, widthTop = halfW * 2f + 1.1f,
            depthBottom = halfD * 2f + 1.4f, depthTop = halfD * 2f + 1.1f,
            height = 0.52f, bevel = 0.12f, color = baseCol.scale(0.8f),
        )
        // Tiled planks or checkered marble flagstones
        val cols = (halfW * 2f / 1.6f).toInt().coerceAtLeast(4)
        val rows = (halfD * 2f / 1.6f).toInt().coerceAtLeast(4)
        val tileW = (halfW * 2f) / cols
        val tileD = (halfD * 2f) / rows
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val tx = -halfW + (c + 0.5f) * tileW
                val tz = -halfD + (r + 0.5f) * tileD
                val col = if (checkerMarble) {
                    if ((r + c) % 2 == 0) floorA else floorB
                } else {
                    floorA.mix(floorB, if ((r + c) % 2 == 0) 0.18f else 0.72f)
                }
                b.addBeveledPlate(
                    Vec3(tx, 0.0f, tz),
                    widthBottom = tileW * 0.99f, widthTop = tileW * 0.97f,
                    depthBottom = tileD * 0.99f, depthTop = tileD * 0.97f,
                    height = 0.05f, bevel = 0.012f, color = col,
                )
            }
        }

        // North back wall (full height with stone wainscot & bevel crown)
        val t = 0.55f
        b.addBeveledPlate(Vec3(0f, 0.55f, -halfD - t * 0.4f), halfW * 2f + 1.0f, halfW * 2f + 0.9f, t + 0.18f, t + 0.08f, 1.1f, 0.08f, baseCol)
        b.addBeveledPlate(Vec3(0f, wallH * 0.5f + 0.25f, -halfD - t * 0.4f), halfW * 2f + 0.9f, halfW * 2f + 0.8f, t, t * 0.92f, wallH - 0.5f, 0.08f, wallCol)
        b.addBeveledPlate(Vec3(0f, wallH + 0.14f, -halfD - t * 0.35f), halfW * 2f + 1.25f, halfW * 2f + 1.15f, t + 0.32f, t + 0.24f, 0.32f, 0.06f, beamCol)

        // West & East side walls
        for (sx in listOf(-1f, 1f)) {
            val wx = sx * (halfW + t * 0.4f)
            b.addBeveledPlate(Vec3(wx, 0.55f, 0f), t + 0.18f, t + 0.08f, halfD * 2f + 1.0f, halfD * 2f + 0.9f, 1.1f, 0.08f, baseCol)
            b.addBeveledPlate(Vec3(wx, wallH * 0.5f + 0.25f, 0f), t, t * 0.92f, halfD * 2f + 0.9f, halfD * 2f + 0.8f, wallH - 0.5f, 0.08f, wallCol)
            b.addBeveledPlate(Vec3(wx, wallH + 0.14f, 0f), t + 0.32f, t + 0.24f, halfD * 2f + 1.2f, halfD * 2f + 1.1f, 0.32f, 0.06f, beamCol)

            // Timber/stone vertical pilasters along side walls
            val pCount = if (isCastle) 4 else 3
            for (i in 0 until pCount) {
                val pz = -halfD + (i + 0.5f) * (halfD * 2f / pCount)
                b.addLathe(
                    rings = listOf(LatheRing(0f, 0.24f, 0.24f, beamCol), LatheRing(wallH, 0.20f, 0.20f, beamCol)),
                    sides = 6, center = Vec3(sx * (halfW - 0.02f), 0f, pz),
                )
            }

            // Warm glowing arched windows on side walls
            if (windowsOnSides) {
                val winPositions = if (isCastle) listOf(-4.5f, 0f, 4.5f) else listOf(-1.2f, 1.8f)
                for (wz in winPositions) {
                    val winW = if (isCastle) 1.6f else 1.2f
                    val winH = if (isCastle) 2.5f else 1.35f
                    val winY = if (isCastle) 3.1f else 2.2f
                    b.addBeveledPlate(Vec3(sx * (halfW + 0.02f), winY, wz), 0.22f, 0.20f, winW + 0.26f, winW + 0.20f, winH + 0.26f, 0.04f, beamCol)
                    b.addBeveledPlate(Vec3(sx * (halfW + 0.05f), winY, wz), 0.14f, 0.14f, winW, winW * 0.94f, winH, 0.03f, if (isCastle) potionCyan.mix(windowGlow, 0.65f) else windowGlow)
                }
            }
        }

        // Rear corner pillars framing the open camera wall cleanly
        for (sx in listOf(-1f, 1f)) {
            b.addLathe(
                rings = listOf(LatheRing(0f, 0.34f, 0.34f, baseCol), LatheRing(wallH + 0.2f, 0.26f, 0.26f, beamCol)),
                sides = 6, center = Vec3(sx * halfW, 0f, -halfD),
            )
            // Low south cutaway sill flanking the exit doorway (never blocks camera!)
            b.addBeveledPlate(
                Vec3(sx * (halfW * 0.56f + 0.65f), 0.22f, halfD + 0.18f),
                widthBottom = halfW * 0.85f, widthTop = halfW * 0.80f,
                depthBottom = 0.48f, depthTop = 0.38f,
                height = 0.44f, bevel = 0.06f, color = baseCol,
            )
        }
        // Grand rose window high on the castle north wall
        if (isCastle) {
            b.addDiamond(Vec3(0f, 3.85f, -halfD + 0.04f), r = 1.45f, h = 2.65f, color = windowGlow.mix(potionCyan, 0.3f), sides = 8)
            b.addLathe(
                rings = listOf(
                    LatheRing(0f, 1.5f, 1.5f, goldTrim),
                    LatheRing(0.18f, 1.38f, 1.38f, goldTrim),
                ),
                sides = 8, center = Vec3(0f, 3.85f, -halfD - 0.08f),
            )
        }
        // Stone threshold framing the southern exit doorway
        b.addBeveledPlate(Vec3(0f, 0.06f, halfD + 0.12f), 2.8f, 2.6f, 0.9f, 0.82f, 0.12f, 0.03f, stoneLight)
        return b.buildGpuMesh()
    }

    // ─── Furniture & Architectural Props ─────────────────────────────────────

    private fun buildShopCounter(): GpuMesh {
        val b = LowPolyBuilder()
        b.addBeveledPlate(Vec3(0f, 0.48f, 0f), 3.4f, 3.25f, 0.92f, 0.84f, 0.96f, 0.06f, woodMid)
        b.addBeveledPlate(Vec3(0f, 1.00f, 0f), 3.65f, 3.55f, 1.15f, 1.08f, 0.14f, 0.03f, woodDark.mix(goldTrim, 0.18f))
        // Ledger book, coin pouch & goblet on top
        b.addBeveledPlate(Vec3(-0.95f, 1.11f, 0.06f), 0.46f, 0.42f, 0.34f, 0.30f, 0.08f, 0.015f, crimson)
        b.addDisplacedIcosphere(Vec3(0.85f, 1.16f, -0.05f), 0.18f, 0.16f, 0.16f, 0, goldTrim, emberGold, 0.12f, seed = 17)
        b.addDiamond(Vec3(0.32f, 1.24f, 0.12f), 0.12f, 0.32f, potionCyan, 5)
        return b.buildGpuMesh()
    }

    const val TAVERN_STOOL_RADIUS = 1.42f
    const val TAVERN_STOOL_TOP_Y = 0.42f

    fun tavernStoolAngleRad(index: Int): Float = index * (2f * PI.toFloat() / 3f) + 0.4f

    /**
     * Exact world position of a tavern table's stool #index using OpenGL right-handed
     * Y-rotation (matching Matrix.rotateM(yawDeg, 0, 1, 0)).
     */
    fun tavernStoolWorldPos(tablePos: Vec3, tableYawDeg: Float, index: Int): Vec3 {
        val ang = tavernStoolAngleRad(index)
        val lx = cos(ang) * TAVERN_STOOL_RADIUS
        val lz = sin(ang) * TAVERN_STOOL_RADIUS
        val rad = Math.toRadians(tableYawDeg.toDouble())
        val cosY = cos(rad).toFloat()
        val sinY = sin(rad).toFloat()
        val wx = lx * cosY + lz * sinY
        val wz = -lx * sinY + lz * cosY
        return Vec3(tablePos.x + wx, 0f, tablePos.z + wz)
    }

    fun yawDegFacing(from: Vec3, to: Vec3): Float =
        Math.toDegrees(kotlin.math.atan2((to.x - from.x).toDouble(), (to.z - from.z).toDouble())).toFloat()

    private fun buildTavernTable(): GpuMesh {
        val b = LowPolyBuilder()
        // Round tabletop with pedestal & 3 sturdy stools
        b.addLathe(
            rings = listOf(
                LatheRing(0f, 0.56f, 0.56f, woodDark),
                LatheRing(0.76f, 0.20f, 0.20f, woodDark),
                LatheRing(0.84f, 1.12f, 1.12f, woodMid),
                LatheRing(0.94f, 1.15f, 1.15f, woodDark),
            ),
            sides = 8,
        )
        // Warm candle & mugs
        b.addLathe(listOf(LatheRing(0.92f, 0.09f, 0.09f, clothCream), LatheRing(1.22f, 0.08f, 0.08f, clothCream)), 6, Vec3(0f, 0f, 0f))
        b.addDiamond(Vec3(0f, 1.32f, 0f), 0.08f, 0.22f, emberGold, 5)
        b.addLathe(listOf(LatheRing(0.92f, 0.08f, 0.08f, steelMid), LatheRing(1.10f, 0.09f, 0.09f, goldTrim)), 6, Vec3(-0.55f, 0f, 0.25f))
        b.addLathe(listOf(LatheRing(0.92f, 0.08f, 0.08f, steelMid), LatheRing(1.10f, 0.09f, 0.09f, goldTrim)), 6, Vec3(0.48f, 0f, -0.32f))
        // Stools around table (height matches seated NPC pelvis height exactly!)
        for (i in 0..2) {
            val ang = tavernStoolAngleRad(i)
            val sx = cos(ang) * TAVERN_STOOL_RADIUS
            val sz = sin(ang) * TAVERN_STOOL_RADIUS
            b.addLathe(
                rings = listOf(
                    LatheRing(0f, 0.24f, 0.24f, woodDark),
                    LatheRing(0.32f, 0.14f, 0.14f, woodDark),
                    LatheRing(TAVERN_STOOL_TOP_Y - 0.06f, 0.32f, 0.32f, woodDark),
                    LatheRing(TAVERN_STOOL_TOP_Y, 0.35f, 0.35f, woodMid.mix(goldTrim, 0.12f)),
                ),
                sides = 8,
                center = Vec3(sx, 0f, sz),
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildCozyBed(): GpuMesh {
        val b = LowPolyBuilder()
        // Sculpted wooden frame + headboard + plump quilt + pillow
        b.addBeveledPlate(Vec3(0f, 0.26f, 0f), 1.48f, 1.42f, 2.25f, 2.18f, 0.52f, 0.06f, woodDark)
        b.addBeveledPlate(Vec3(0f, 0.72f, -1.04f), 1.56f, 1.48f, 0.22f, 0.16f, 1.05f, 0.05f, woodMid)
        b.addBeveledPlate(Vec3(0f, 0.58f, 0.08f), 1.32f, 1.24f, 1.88f, 1.78f, 0.28f, 0.08f, clothCream)
        b.addBeveledPlate(Vec3(0f, 0.63f, 0.35f), 1.34f, 1.26f, 1.32f, 1.22f, 0.26f, 0.07f, crimson)
        b.addDisplacedIcosphere(Vec3(0f, 0.78f, -0.68f), 0.52f, 0.18f, 0.28f, 1, clothCream, clothCream, 0.08f, seed = 41)
        return b.buildGpuMesh()
    }

    private fun buildFireplace(): GpuMesh {
        val b = LowPolyBuilder()
        // Tapered stone hearth + mantle + glowing logs & embers
        b.addBeveledPlate(Vec3(0f, 1.05f, 0f), 2.85f, 2.45f, 1.15f, 0.92f, 2.1f, 0.10f, stoneDark)
        b.addBeveledPlate(Vec3(0f, 2.15f, 0.08f), 3.15f, 3.0f, 1.38f, 1.25f, 0.28f, 0.06f, woodDark)
        b.addLathe(
            rings = listOf(LatheRing(2.2f, 0.86f, 0.62f, stoneMid), LatheRing(4.2f, 0.58f, 0.45f, stoneDark)),
            sides = 6, center = Vec3(0f, 0f, -0.15f),
        )
        b.addDisplacedIcosphere(Vec3(0f, 0.48f, 0.42f), 0.72f, 0.34f, 0.42f, 1, emberOrange, emberGold, 0.22f, seed = 53)
        b.addDiamond(Vec3(-0.22f, 0.92f, 0.46f), 0.18f, 0.55f, emberGold, 5)
        b.addDiamond(Vec3(0.24f, 0.84f, 0.44f), 0.16f, 0.48f, emberOrange, 5)
        return b.buildGpuMesh()
    }

    private fun buildForgeFurnace(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(0f, 1.65f, 1.35f, stoneDark),
                LatheRing(1.65f, 1.42f, 1.12f, ironDark.mix(stoneDark, 0.4f)),
                LatheRing(4.2f, 0.76f, 0.64f, stoneDark),
            ),
            sides = 7, seed = 67,
        )
        b.addDisplacedIcosphere(Vec3(0f, 0.95f, 0.82f), 0.85f, 0.46f, 0.52f, 1, emberOrange, emberGold, 0.22f, seed = 71)
        b.addDiamond(Vec3(0f, 1.42f, 0.88f), 0.26f, 0.68f, emberGold, 5)
        return b.buildGpuMesh()
    }

    private fun buildAnvilStation(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(listOf(LatheRing(0f, 0.48f, 0.48f, woodDark), LatheRing(0.72f, 0.42f, 0.42f, woodMid)), 7)
        b.addBeveledPlate(Vec3(0f, 0.96f, 0f), 0.68f, 1.18f, 0.42f, 0.48f, 0.48f, 0.06f, ironDark.scale(1.3f))
        // Cooling water tub beside anvil
        b.addLathe(listOf(LatheRing(0f, 0.44f, 0.44f, woodDark), LatheRing(0.62f, 0.50f, 0.50f, woodMid)), 8, Vec3(1.15f, 0f, -0.2f))
        b.addLathe(listOf(LatheRing(0.50f, 0.42f, 0.42f, potionCyan.scale(0.65f)), LatheRing(0.54f, 0.42f, 0.42f, potionCyan)), 8, Vec3(1.15f, 0f, -0.2f))
        return b.buildGpuMesh()
    }

    private fun buildWeaponRack(): GpuMesh {
        val b = LowPolyBuilder()
        b.addBeveledPlate(Vec3(0f, 0.14f, 0f), 2.15f, 2.0f, 0.56f, 0.48f, 0.28f, 0.04f, woodDark)
        for (sx in listOf(-0.88f, 0.88f)) {
            b.addLathe(listOf(LatheRing(0.24f, 0.09f, 0.09f, woodDark), LatheRing(1.95f, 0.08f, 0.08f, woodMid)), 5, Vec3(sx, 0f, 0f))
        }
        b.addBeveledPlate(Vec3(0f, 1.48f, 0f), 2.0f, 1.95f, 0.22f, 0.18f, 0.16f, 0.03f, woodMid)
        // Three gleaming forged blades upright on rack
        for (i in -1..1) {
            val bx = i * 0.52f
            b.addBeveledPlate(Vec3(bx, 0.96f, 0.10f), 0.10f, 0.15f, 0.04f, 0.04f, 1.15f, 0.01f, steelLight)
            b.addBeveledPlate(Vec3(bx, 1.50f, 0.10f), 0.34f, 0.32f, 0.08f, 0.08f, 0.08f, 0.02f, goldTrim)
            b.addDiamond(Vec3(bx, 0.34f, 0.10f), 0.08f, 0.22f, steelMid, 4)
        }
        return b.buildGpuMesh()
    }

    private fun buildArmorStand(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(listOf(LatheRing(0f, 0.50f, 0.50f, woodDark), LatheRing(0.18f, 0.12f, 0.12f, woodDark), LatheRing(1.75f, 0.10f, 0.10f, woodMid)), 6)
        b.addLathe(listOf(LatheRing(0.95f, 0.26f, 0.20f, ironDark), LatheRing(1.48f, 0.34f, 0.25f, steelMid), LatheRing(1.62f, 0.16f, 0.15f, goldTrim)), 8)
        b.addDisplacedIcosphere(Vec3(-0.34f, 1.50f, 0f), 0.16f, 0.12f, 0.16f, 0, steelLight, steelMid, 0.05f, seed = 83)
        b.addDisplacedIcosphere(Vec3(0.34f, 1.50f, 0f), 0.16f, 0.12f, 0.16f, 0, steelLight, steelMid, 0.05f, seed = 85)
        b.addLathe(listOf(LatheRing(1.75f, 0.18f, 0.18f, ironDark), LatheRing(2.05f, 0.14f, 0.14f, steelLight)), 8)
        return b.buildGpuMesh()
    }

    private fun buildBookshelf(): GpuMesh {
        val b = LowPolyBuilder()
        b.addBeveledPlate(Vec3(0f, 1.35f, 0f), 2.35f, 2.25f, 0.72f, 0.66f, 2.7f, 0.06f, woodDark)
        val bookColors = listOf(crimson, royalBlue, herbTeal, goldTrim, arcanePurple, woodMid)
        for (row in 0..2) {
            val sy = 0.56f + row * 0.76f
            b.addBeveledPlate(Vec3(0f, sy, 0.28f), 2.15f, 2.10f, 0.26f, 0.24f, 0.10f, 0.02f, woodMid)
            for (i in 0..5) {
                val bx = -0.78f + i * 0.31f
                val h = 0.36f + hashFloat(row * 17 + i * 31) * 0.16f
                b.addBeveledPlate(Vec3(bx, sy + 0.05f + h * 0.5f, 0.28f), 0.22f, 0.20f, 0.28f, 0.26f, h, 0.015f, bookColors[(row * 5 + i) % bookColors.size])
            }
        }
        return b.buildGpuMesh()
    }

    private fun buildPotionTable(): GpuMesh {
        val b = LowPolyBuilder()
        b.addBeveledPlate(Vec3(0f, 0.45f, 0f), 2.4f, 2.35f, 1.05f, 1.0f, 0.9f, 0.06f, woodDark)
        b.addBeveledPlate(Vec3(0f, 0.94f, 0f), 2.6f, 2.52f, 1.24f, 1.18f, 0.12f, 0.03f, woodMid)
        // Glowing potion vials & crystal orb
        b.addDiamond(Vec3(-0.78f, 1.20f, 0.10f), 0.14f, 0.38f, potionGreen, 6)
        b.addDiamond(Vec3(-0.38f, 1.18f, -0.08f), 0.12f, 0.34f, potionCyan, 6)
        b.addDiamond(Vec3(0.12f, 1.22f, 0.16f), 0.15f, 0.42f, potionViolet, 6)
        b.addLathe(listOf(LatheRing(1.0f, 0.16f, 0.16f, goldTrim), LatheRing(1.22f, 0.10f, 0.10f, goldTrim)), 6, Vec3(0.76f, 0f, 0f))
        b.addDisplacedIcosphere(Vec3(0.76f, 1.44f, 0f), 0.24f, 0.24f, 0.24f, 1, potionCyan, potionViolet, 0.04f, seed = 91)
        return b.buildGpuMesh()
    }

    private fun buildRoyalThrone(): GpuMesh {
        val b = LowPolyBuilder()
        // Raised marble dais step + golden carved throne
        b.addBeveledPlate(Vec3(0f, 0.18f, 0.1f), 4.8f, 4.4f, 2.9f, 2.5f, 0.36f, 0.08f, stoneLight)
        b.addBeveledPlate(Vec3(0f, 0.42f, 0.1f), 3.6f, 3.3f, 2.1f, 1.9f, 0.16f, 0.05f, crimson)
        b.addBeveledPlate(Vec3(0f, 0.85f, 0f), 1.45f, 1.38f, 1.15f, 1.08f, 0.72f, 0.06f, woodDark)
        b.addBeveledPlate(Vec3(0f, 1.24f, 0.04f), 1.28f, 1.20f, 0.98f, 0.90f, 0.22f, 0.06f, crimson)
        // Tall sculpted backrest with golden spire crown
        b.addBeveledPlate(Vec3(0f, 2.15f, -0.45f), 1.42f, 1.18f, 0.28f, 0.22f, 2.25f, 0.06f, goldTrim)
        b.addBeveledPlate(Vec3(0f, 2.08f, -0.36f), 1.08f, 0.92f, 0.18f, 0.16f, 1.85f, 0.04f, crimson)
        b.addDiamond(Vec3(0f, 3.55f, -0.45f), 0.24f, 0.62f, goldTrim, 5)
        for (sx in listOf(-0.68f, 0.68f)) {
            b.addBeveledPlate(Vec3(sx, 1.28f, 0.02f), 0.22f, 0.20f, 1.02f, 0.92f, 0.36f, 0.04f, goldTrim)
        }
        return b.buildGpuMesh()
    }

    private fun buildWarTable(): GpuMesh {
        val b = LowPolyBuilder()
        b.addBeveledPlate(Vec3(0f, 0.42f, 0f), 3.1f, 2.95f, 1.85f, 1.72f, 0.84f, 0.08f, woodDark)
        b.addBeveledPlate(Vec3(0f, 0.88f, 0f), 3.35f, 3.25f, 2.05f, 1.96f, 0.12f, 0.03f, woodMid)
        // Relief mountain map parchment laid across tabletop
        b.addBeveledPlate(Vec3(0f, 0.96f, 0f), 2.65f, 2.58f, 1.50f, 1.44f, 0.06f, 0.01f, clothCream)
        b.addDiamond(Vec3(-0.35f, 1.15f, -0.18f), 0.28f, 0.42f, stoneMid, 5)
        b.addDiamond(Vec3(0.45f, 1.10f, 0.22f), 0.20f, 0.34f, crimson, 5)
        return b.buildGpuMesh()
    }

    private fun buildRoyalPillar(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(0f, 0.72f, 0.72f, stoneDark),
                LatheRing(0.42f, 0.52f, 0.52f, stoneLight),
                LatheRing(4.8f, 0.44f, 0.44f, marbleLight),
                LatheRing(5.25f, 0.66f, 0.66f, goldTrim),
                LatheRing(5.7f, 0.74f, 0.74f, stoneDark),
            ),
            sides = 8,
        )
        return b.buildGpuMesh()
    }

    private fun buildHangingBanner(): GpuMesh {
        val b = LowPolyBuilder()
        b.addBeveledPlate(Vec3(0f, 2.8f, 0f), 1.42f, 1.38f, 0.14f, 0.12f, 0.14f, 0.03f, goldTrim)
        b.addBeveledPlate(Vec3(0f, 1.55f, 0.04f), 1.10f, 1.24f, 0.08f, 0.08f, 2.45f, 0.02f, crimson)
        b.addDiamond(Vec3(0f, 1.65f, 0.10f), 0.32f, 0.74f, goldTrim, 4)
        return b.buildGpuMesh()
    }

    private fun buildInteriorBrazier(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(0f, 0.42f, 0.42f, ironDark),
                LatheRing(0.95f, 0.16f, 0.16f, ironDark),
                LatheRing(1.22f, 0.44f, 0.44f, stoneDark),
            ),
            sides = 7,
        )
        b.addDisplacedIcosphere(Vec3(0f, 1.24f, 0f), 0.32f, 0.18f, 0.32f, 1, emberOrange, emberGold, 0.22f, seed = 97)
        b.addDiamond(Vec3(0f, 1.54f, 0f), 0.18f, 0.52f, emberGold, 5)
        return b.buildGpuMesh()
    }

    private fun buildCrateBarrel(): GpuMesh {
        val b = LowPolyBuilder()
        for ((bx, bz) in listOf(-0.38f to -0.14f, 0.36f to 0.12f)) {
            b.addLathe(
                rings = listOf(LatheRing(0f, 0.28f, 0.28f, woodDark), LatheRing(0.45f, 0.36f, 0.36f, woodMid), LatheRing(0.86f, 0.28f, 0.28f, woodDark)),
                sides = 7, center = Vec3(bx, 0f, bz),
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildDoorMat(): GpuMesh {
        val b = LowPolyBuilder()
        b.addBeveledPlate(Vec3(0f, 0.045f, 0f), 2.15f, 2.02f, 1.15f, 1.05f, 0.055f, 0.015f, goldTrim.mix(emberGold, 0.35f))
        b.addBeveledPlate(Vec3(0f, 0.06f, 0f), 1.72f, 1.62f, 0.82f, 0.76f, 0.04f, 0.01f, crimson)
        return b.buildGpuMesh()
    }

    private fun buildRug(mainCol: Rgb, trimCol: Rgb, w: Float, d: Float): GpuMesh {
        val b = LowPolyBuilder()
        b.addBeveledPlate(Vec3(0f, 0.036f, 0f), w, w - 0.10f, d, d - 0.10f, 0.045f, 0.012f, trimCol)
        b.addBeveledPlate(Vec3(0f, 0.046f, 0f), w - 0.34f, w - 0.42f, d - 0.34f, d - 0.42f, 0.04f, 0.010f, mainCol)
        return b.buildGpuMesh()
    }

    private fun buildChandelier(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(listOf(LatheRing(0f, 0.08f, 0.08f, ironDark), LatheRing(1.1f, 0.06f, 0.06f, ironDark)), 5)
        b.addLathe(listOf(LatheRing(0.0f, 0.95f, 0.95f, goldTrim), LatheRing(0.14f, 0.95f, 0.95f, ironDark)), 8)
        for (i in 0 until 6) {
            val ang = i * (2f * PI.toFloat() / 6f)
            val cx = cos(ang) * 0.88f; val cz = sin(ang) * 0.88f
            b.addDiamond(Vec3(cx, 0.30f, cz), 0.09f, 0.28f, emberGold, 5)
        }
        return b.buildGpuMesh()
    }

    private fun buildStairsUp(): GpuMesh {
        val b = LowPolyBuilder()
        for (i in 0..4) {
            b.addBeveledPlate(
                Vec3(0f, 0.18f + i * 0.36f, -i * 0.44f),
                widthBottom = 2.0f, widthTop = 1.92f,
                depthBottom = 0.56f, depthTop = 0.50f,
                height = 0.36f, bevel = 0.03f, color = if (i % 2 == 0) woodMid else woodDark,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildDoorPortalRing(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDiamond(Vec3(0f, 0f, 0f), r = 0.34f, h = 0.66f, color = Rgb.fromHex(0xFFFFFF), sides = 6)
        return b.buildGpuMesh()
    }
}
