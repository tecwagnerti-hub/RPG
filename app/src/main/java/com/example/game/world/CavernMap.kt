package com.example.game.world

import com.example.game.geometry.MonsterArchetype
import com.example.game.math.Vec3
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Deterministic 3-floor expanded damp cavern labyrinth ("Caverna Úmida").
 * Each floor is 35x35 (1,225 tiles) with winding tunnels, side alcoves,
 * ambush corners, treasure chests, ancient rune puzzles & sealed stone gates,
 * mine architecture (braziers, timber arches, ore carts, wooden bridges, rubble),
 * natural carved rock doorways between floors, and a brightly sunlit exit tunnel
 * at the northern sanctuary of Floor 3 leading out to the expanded World Map!
 */
class CavernMap(
    val floor: Int = 1,
    val tileSize: Float = 4.4f,
) {
    val rows: Int = GRID_SIZE
    val cols: Int = GRID_SIZE
    val worldWidth: Float = cols * tileSize
    val worldDepth: Float = rows * tileSize

    val wallGrid: BooleanArray = BooleanArray(rows * cols) { true }
    val poolPositions: List<Vec3>
    val crystalPositions: List<Vec3>
    val stalagmitePositions: List<Vec3>
    val entrancePos: Vec3
    /** Carved natural cavern rock doorway ascending to previous floor (null on Floor 1). */
    val stairsUpPos: Vec3?
    /** Carved natural cavern rock doorway descending to next floor (null on Floor 3). */
    val stairsDownPos: Vec3?
    /** Brightly sunlit cavern exit tunnel at the end of Floor 3 leading out to the World Map. */
    val sunlitExitPos: Vec3?
    val savePointPos: Vec3
    /** Primary chest on this floor (Floor 3 holds the Abyssal Weapon vault chest). */
    val chestPos: Vec3
    val chests: List<CavernChestDef>
    val puzzles: List<CavernPuzzleDef>
    val linaEventPos: Vec3?
    val monsterSpawns: List<CavernMonsterSpawn>
    val brazierPositions: List<Vec3>
    val archPositions: List<PropPlacement>
    val mineCartPositions: List<PropPlacement>
    val bridgePositions: List<PropPlacement>
    val rubblePositions: List<PropPlacement>
    val mapGridList: List<Boolean>

    enum class ChestRewardKind {
        GOLD,
        EQUIP,
        ELIXIR,
        ETHER,
    }

    data class CavernChestDef(
        val id: String,
        val floor: Int,
        val pos: Vec3,
        val yawDeg: Float,
        val rewardKind: ChestRewardKind,
        val rewardId: String = "",
        val amount: Int = 1,
        val label: String,
    )

    data class CavernPuzzleDef(
        val id: String,
        val floor: Int,
        val title: String,
        val hint: String,
        val switchPositions: List<Vec3>,
        val ordered: Boolean,
        val gatePos: Vec3,
        val gateHalfWidth: Float,
        val gateHalfDepth: Float,
        val gateYawDeg: Float,
        val colorHex: Int,
    )

    data class PropPlacement(
        val pos: Vec3,
        val yawDeg: Float = 0f,
        val scale: Float = 1f,
    )

    data class CavernMonsterSpawn(
        val id: Int,
        val archetype: MonsterArchetype,
        val waypoints: List<Vec3>,
        val baseLevel: Int = 7,
        val isAmbush: Boolean = false,
        val ambushTriggerRadius: Float = 6.2f,
    )

    init {
        val pools = mutableListOf<Vec3>()
        val crystals = mutableListOf<Vec3>()
        val stalagmites = mutableListOf<Vec3>()
        val safeTiles = BooleanArray(rows * cols) { false }

        fun carveRoom(cx: Int, cz: Int, rx: Int, rz: Int, markSafe: Boolean = false) {
            for (r in max(1, cz - rz)..min(rows - 2, cz + rz)) {
                for (c in max(1, cx - rx)..min(cols - 2, cx + rx)) {
                    val dx = abs(c - cx).toFloat() / rx.coerceAtLeast(1)
                    val dz = abs(r - cz).toFloat() / rz.coerceAtLeast(1)
                    if (rx >= 3 && rz >= 3 && dx * dx + dz * dz > 1.38f) continue
                    wallGrid[r * cols + c] = false
                    if (markSafe) safeTiles[r * cols + c] = true
                }
            }
        }

        fun carveCorridor(x1: Int, z1: Int, x2: Int, z2: Int, halfWidth: Int = 1) {
            var cx = x1
            var cz = z1
            fun openBrush(bx: Int, bz: Int) {
                for (r in max(1, bz - halfWidth)..min(rows - 2, bz + halfWidth)) {
                    for (c in max(1, bx - halfWidth)..min(cols - 2, bx + halfWidth)) {
                        wallGrid[r * cols + c] = false
                    }
                }
            }
            openBrush(cx, cz)
            while (cx != x2) {
                cx += if (x2 > cx) 1 else -1
                openBrush(cx, cz)
            }
            while (cz != z2) {
                cz += if (z2 > cz) 1 else -1
                openBrush(cx, cz)
            }
        }

        fun carveBox(cMin: Int, rMin: Int, cMax: Int, rMax: Int, markSafe: Boolean = false) {
            for (r in max(1, rMin)..min(rows - 2, rMax)) {
                for (c in max(1, cMin)..min(cols - 2, cMax)) {
                    wallGrid[r * cols + c] = false
                    if (markSafe) safeTiles[r * cols + c] = true
                }
            }
        }

        val ePos: Vec3
        val sUp: Vec3?
        val sDown: Vec3?
        val sunExit: Vec3?
        val saveP: Vec3
        val chestP: Vec3
        val linaP: Vec3?
        val floorChests: List<CavernChestDef>
        val floorPuzzles: List<CavernPuzzleDef>
        val spawns: List<CavernMonsterSpawn>
        val poolCoords: List<Pair<Int, Int>>
        val braziers: List<Vec3>
        val arches: List<PropPlacement>
        val carts: List<PropPlacement>
        val bridges: List<PropPlacement>
        val rubbles: List<PropPlacement>

        when (floor.coerceIn(1, 3)) {
            1 -> {
                // Andar 1 — Caverna Úmida (Túneis Estreitos das Minas & Selo das Águas)
                carveRoom(17, 30, 3, 2, markSafe = true) // Entrance foyer (14..20 x 28..32)
                carveRoom(17, 23, 2, 2)                  // Small mine crossroads (15..19 x 21..25)
                carveRoom(7, 26, 2, 2)                   // SW ambush pocket
                carveRoom(27, 26, 2, 2)                  // SE supply pocket (gold chest)
                carveRoom(4, 20, 1, 1, markSafe = true)  // Hidden western Elixir nook
                carveRoom(6, 16, 2, 2)                   // West ore pocket (switch 1)
                carveRoom(28, 16, 2, 2)                  // East shaft pocket (switch 2)
                carveRoom(17, 14, 3, 2, markSafe = true) // Save Crystal alcove
                carveRoom(9, 6, 2, 1, markSafe = true)   // NW treasure vault (sealed by Puzzle 1)
                carveRoom(26, 7, 2, 2)                   // NE rubble pocket (necklace chest)
                carveRoom(17, 4, 3, 2, markSafe = true)  // North natural doorway to Floor 2

                // Narrow 1-tile winding tunnels (halfWidth = 0) so walls close in like a real cavern!
                carveCorridor(17, 30, 17, 25, halfWidth = 0)
                carveCorridor(15, 23, 11, 23, halfWidth = 0)
                carveCorridor(11, 23, 11, 27, halfWidth = 0)
                carveCorridor(11, 27, 9, 27, halfWidth = 0)
                carveCorridor(19, 23, 23, 23, halfWidth = 0)
                carveCorridor(23, 23, 23, 27, halfWidth = 0)
                carveCorridor(23, 27, 25, 27, halfWidth = 0)
                // Western alleys to hidden nook and Switch 1
                carveCorridor(7, 24, 7, 20, halfWidth = 0)
                carveCorridor(7, 20, 5, 20, halfWidth = 0)
                carveCorridor(7, 20, 7, 18, halfWidth = 0)
                // Eastern winding alley to Switch 2 & NE pocket
                carveCorridor(27, 24, 27, 20, halfWidth = 0)
                carveCorridor(27, 20, 28, 20, halfWidth = 0)
                carveCorridor(28, 20, 28, 18, halfWidth = 0)
                carveCorridor(28, 14, 28, 10, halfWidth = 0)
                carveCorridor(28, 10, 26, 10, halfWidth = 0)
                carveCorridor(26, 10, 26, 9, halfWidth = 0)
                // Winding central S-bend shaft to Save Crystal
                carveCorridor(17, 21, 17, 19, halfWidth = 0)
                carveCorridor(17, 19, 14, 19, halfWidth = 0)
                carveCorridor(14, 19, 14, 16, halfWidth = 0)
                // Side tunnels joining Switches to Save alcove
                carveCorridor(8, 16, 12, 16, halfWidth = 0)
                carveCorridor(12, 16, 12, 14, halfWidth = 0)
                carveCorridor(12, 14, 14, 14, halfWidth = 0)
                carveCorridor(26, 16, 22, 16, halfWidth = 0)
                carveCorridor(22, 16, 22, 14, halfWidth = 0)
                carveCorridor(22, 14, 20, 14, halfWidth = 0)
                // Narrow single-tile approach to NW Sealed Vault (stone gate fits flush between rock walls!)
                carveCorridor(14, 13, 9, 13, halfWidth = 0)
                carveCorridor(9, 13, 9, 7, halfWidth = 0)
                // Winding northern route to Floor 2 doorway
                carveCorridor(17, 12, 17, 9, halfWidth = 0)
                carveCorridor(17, 9, 20, 9, halfWidth = 0)
                carveCorridor(20, 9, 20, 5, halfWidth = 0)
                carveCorridor(24, 6, 20, 6, halfWidth = 0)

                ePos = tileCenter(17, 31)
                sUp = null
                sDown = tileCenter(17, 3)
                sunExit = null
                saveP = tileCenter(17, 14)
                chestP = tileCenter(9, 6)
                linaP = null

                floorChests = listOf(
                    CavernChestDef(
                        id = "cav_f1_gold", floor = 1,
                        pos = tileCenter(28, 26), yawDeg = -90f,
                        rewardKind = ChestRewardKind.GOLD, amount = 140,
                        label = "140 Moedas de Ouro",
                    ),
                    CavernChestDef(
                        id = "cav_f1_elixir", floor = 1,
                        pos = tileCenter(3, 20), yawDeg = 90f,
                        rewardKind = ChestRewardKind.ELIXIR, amount = 2,
                        label = "2× Elixir da Floresta",
                    ),
                    CavernChestDef(
                        id = "cav_f1_neck", floor = 1,
                        pos = tileCenter(27, 6), yawDeg = -135f,
                        rewardKind = ChestRewardKind.EQUIP, rewardId = "nck_amber_ward",
                        label = "Medalhão de Âmbar Antigo",
                    ),
                    CavernChestDef(
                        id = "cav_f1_armor", floor = 1,
                        pos = tileCenter(9, 6), yawDeg = 0f,
                        rewardKind = ChestRewardKind.EQUIP, rewardId = "arm_cavern_scale",
                        label = "Couraça Escama-de-Rocha",
                    ),
                )

                floorPuzzles = listOf(
                    CavernPuzzleDef(
                        id = "puz_f1_water",
                        floor = 1,
                        title = "Selo das Águas",
                        hint = "Ative as 2 Runas Ciano nos salões leste e oeste para abrir o cofre selado.",
                        switchPositions = listOf(tileCenter(6, 16), tileCenter(28, 16)),
                        ordered = false,
                        gatePos = tileCenter(9, 10),
                        gateHalfWidth = tileSize * 0.56f,
                        gateHalfDepth = 0.72f,
                        gateYawDeg = 0f,
                        colorHex = 0x52F2FF,
                    ),
                )

                poolCoords = listOf(
                    15 to 29, 19 to 29, 15 to 22, 19 to 22,
                    5 to 15, 29 to 15, 14 to 13, 20 to 13,
                    25 to 8, 15 to 5, 19 to 5,
                )
                braziers = listOf(
                    tileCenter(15, 29), tileCenter(19, 29),
                    tileCenter(16, 26) + Vec3(-1.3f, 0f, 0f),
                    tileCenter(15, 24), tileCenter(19, 24),
                    tileCenter(11, 24) + Vec3(-1.2f, 0f, 0f),
                    tileCenter(23, 24) + Vec3(1.2f, 0f, 0f),
                    tileCenter(7, 22) + Vec3(-1.2f, 0f, 0f),
                    tileCenter(27, 22) + Vec3(1.2f, 0f, 0f),
                    tileCenter(6, 17) + Vec3(-1.2f, 0f, 0f),
                    tileCenter(28, 17) + Vec3(1.2f, 0f, 0f),
                    tileCenter(14, 18) + Vec3(-1.1f, 0f, 0f),
                    tileCenter(14, 15), tileCenter(20, 15),
                    tileCenter(9, 12) + Vec3(-1.1f, 0f, 0f),
                    tileCenter(20, 8) + Vec3(1.1f, 0f, 0f),
                    tileCenter(15, 4), tileCenter(19, 4),
                )
                // Removed standalone open-area wooden arches & dry bridges with no side walls/water underneath
                arches = emptyList()
                bridges = emptyList()
                carts = listOf(
                    PropPlacement(tileCenter(18, 22) + Vec3(0.9f, 0f, 0f), 25f, 0.96f),
                    PropPlacement(tileCenter(26, 27) + Vec3(-0.7f, 0f, 0.6f), -42f, 0.94f),
                    PropPlacement(tileCenter(6, 25) + Vec3(0.7f, 0f, -0.7f), 115f, 0.92f),
                )
                rubbles = listOf(
                    PropPlacement(tileCenter(15, 31) + Vec3(-1.0f, 0f, 0.5f), 20f, 0.96f),
                    PropPlacement(tileCenter(25, 25) + Vec3(-0.9f, 0f, -0.8f), 130f, 0.90f),
                    PropPlacement(tileCenter(8, 27) + Vec3(0.8f, 0f, 0.6f), 64f, 0.95f),
                    PropPlacement(tileCenter(25, 8) + Vec3(-0.9f, 0f, 0.6f), 210f, 0.92f),
                )
                spawns = listOf(
                    CavernMonsterSpawn(501, MonsterArchetype.CAVE_CRAWLER, listOf(tileCenter(16, 23), tileCenter(18, 23), tileCenter(17, 21)), baseLevel = 7),
                    CavernMonsterSpawn(502, MonsterArchetype.ABYSSAL_BAT, listOf(tileCenter(7, 26), tileCenter(9, 25), tileCenter(6, 25)), baseLevel = 7),
                    CavernMonsterSpawn(503, MonsterArchetype.CAVE_CRAWLER, listOf(tileCenter(27, 26), tileCenter(25, 25), tileCenter(27, 25)), baseLevel = 8),
                    CavernMonsterSpawn(504, MonsterArchetype.STONE_GOLEM, listOf(tileCenter(6, 16), tileCenter(7, 15)), baseLevel = 8),
                    CavernMonsterSpawn(505, MonsterArchetype.ABYSSAL_BAT, listOf(tileCenter(28, 16), tileCenter(26, 15)), baseLevel = 8),
                    CavernMonsterSpawn(506, MonsterArchetype.STONE_GOLEM, listOf(tileCenter(26, 7), tileCenter(25, 8)), baseLevel = 9),
                    CavernMonsterSpawn(507, MonsterArchetype.ABYSSAL_BAT, listOf(tileCenter(16, 5), tileCenter(18, 5)), baseLevel = 9),
                    CavernMonsterSpawn(508, MonsterArchetype.CAVE_CRAWLER, listOf(tileCenter(17, 19), tileCenter(14, 19)), baseLevel = 8),
                    // Ambushers tucked in narrow side nooks!
                    CavernMonsterSpawn(509, MonsterArchetype.CAVE_CRAWLER, listOf(tileCenter(4, 20)), baseLevel = 8, isAmbush = true, ambushTriggerRadius = 6.2f),
                    CavernMonsterSpawn(510, MonsterArchetype.ABYSSAL_BAT, listOf(tileCenter(27, 21)), baseLevel = 8, isAmbush = true, ambushTriggerRadius = 6.6f),
                    CavernMonsterSpawn(511, MonsterArchetype.STONE_GOLEM, listOf(tileCenter(9, 6)), baseLevel = 9, isAmbush = true, ambushTriggerRadius = 6.4f),
                )
            }
            2 -> {
                // Andar 2 — Abismo de Ametista (Túneis Sombrios & Arena da Lina visível à distância!)
                carveRoom(17, 30, 3, 2, markSafe = true) // Arrival from Floor 1
                carveRoom(8, 27, 2, 2)                   // SW pocket (switch 1)
                carveRoom(26, 27, 2, 2)                  // SE pocket (gold chest)
                carveRoom(5, 17, 2, 2)                   // West deep pocket (switch 2)
                carveRoom(4, 11, 1, 1, markSafe = true)  // Hidden western bracelet nook
                carveRoom(29, 17, 2, 2)                  // East deep pocket (ether chest)
                carveRoom(17, 17, 5, 4, markSafe = true) // Grand Lina Rescue Arena (salão contrastante!)
                carveRoom(8, 8, 2, 2)                    // NW pocket (switch 3)
                carveRoom(26, 8, 2, 2)                   // NE sealed vault (wpn_slate_blade)
                carveRoom(17, 4, 3, 2, markSafe = true)  // North natural doorway to Floor 3

                // Straight narrow sightline tunnel south of Lina's Arena so players see her from afar!
                carveCorridor(17, 28, 17, 20, halfWidth = 0)
                // Winding narrow outer tunnels
                carveCorridor(17, 27, 12, 27, halfWidth = 0)
                carveCorridor(12, 27, 12, 28, halfWidth = 0)
                carveCorridor(12, 28, 10, 28, halfWidth = 0)
                carveCorridor(17, 27, 22, 27, halfWidth = 0)
                carveCorridor(22, 27, 22, 28, halfWidth = 0)
                carveCorridor(22, 28, 24, 28, halfWidth = 0)
                carveCorridor(8, 25, 8, 21, halfWidth = 0)
                carveCorridor(8, 21, 5, 21, halfWidth = 0)
                carveCorridor(5, 21, 5, 19, halfWidth = 0)
                carveCorridor(26, 25, 26, 21, halfWidth = 0)
                carveCorridor(26, 21, 29, 21, halfWidth = 0)
                carveCorridor(29, 21, 29, 19, halfWidth = 0)
                carveCorridor(7, 17, 12, 17, halfWidth = 0)
                carveCorridor(22, 17, 27, 17, halfWidth = 0)
                // Hidden western bracelet alley
                carveCorridor(5, 15, 5, 12, halfWidth = 0)
                carveCorridor(5, 15, 8, 15, halfWidth = 0)
                carveCorridor(8, 15, 8, 10, halfWidth = 0)
                // North sightline & NW loop
                carveCorridor(17, 13, 17, 6, halfWidth = 0)
                carveCorridor(10, 8, 14, 8, halfWidth = 0)
                carveCorridor(14, 8, 14, 5, halfWidth = 0)
                // Single flush-walled gated corridor to NE sealed vault
                carveCorridor(17, 9, 24, 9, halfWidth = 0)

                ePos = tileCenter(17, 30)
                sUp = tileCenter(17, 32)
                sDown = tileCenter(17, 3)
                sunExit = null
                saveP = tileCenter(20, 19)
                chestP = tileCenter(26, 7)
                linaP = tileCenter(17, 17)

                floorChests = listOf(
                    CavernChestDef(
                        id = "cav_f2_gold", floor = 2,
                        pos = tileCenter(27, 28), yawDeg = -90f,
                        rewardKind = ChestRewardKind.GOLD, amount = 220,
                        label = "220 Moedas de Ouro",
                    ),
                    CavernChestDef(
                        id = "cav_f2_ether", floor = 2,
                        pos = tileCenter(30, 17), yawDeg = -90f,
                        rewardKind = ChestRewardKind.ETHER, amount = 2,
                        label = "2× Éter de Mana",
                    ),
                    CavernChestDef(
                        id = "cav_f2_brc", floor = 2,
                        pos = tileCenter(3, 11), yawDeg = 90f,
                        rewardKind = ChestRewardKind.EQUIP, rewardId = "brc_hunter_guard",
                        label = "Braçadeira do Batedor",
                    ),
                    CavernChestDef(
                        id = "cav_f2_weapon", floor = 2,
                        pos = tileCenter(26, 7), yawDeg = -90f,
                        rewardKind = ChestRewardKind.EQUIP, rewardId = "wpn_slate_blade",
                        label = "Lâmina de Ardósia Afiada",
                    ),
                )

                floorPuzzles = listOf(
                    CavernPuzzleDef(
                        id = "puz_f2_amethyst",
                        floor = 2,
                        title = "Selo de Ametista",
                        hint = "Desperte as 3 Runas Ametista nos salões externos para abrir a câmara da espada.",
                        switchPositions = listOf(
                            tileCenter(8, 27),
                            tileCenter(5, 17),
                            tileCenter(8, 8),
                        ),
                        ordered = false,
                        gatePos = tileCenter(22, 9),
                        gateHalfWidth = 0.72f,
                        gateHalfDepth = tileSize * 0.56f,
                        gateYawDeg = 90f,
                        colorHex = 0xC27DFF,
                    ),
                )

                poolCoords = listOf(
                    15 to 29, 19 to 29, 7 to 26, 27 to 26, 4 to 16, 30 to 16,
                    13 to 15, 21 to 15, 9 to 7, 15 to 5, 19 to 5,
                )
                braziers = listOf(
                    tileCenter(15, 29), tileCenter(19, 29),
                    tileCenter(17, 25) + Vec3(-1.35f, 0f, 0f),
                    tileCenter(17, 22) + Vec3(1.35f, 0f, 0f),
                    // Warm framing braziers around Lina's Arena so she shines clearly from down the tunnel!
                    tileCenter(15, 19), tileCenter(19, 19),
                    tileCenter(14, 17), tileCenter(20, 17),
                    tileCenter(15, 15), tileCenter(19, 15),
                    tileCenter(9, 26) + Vec3(-0.8f, 0f, 0f),
                    tileCenter(25, 26) + Vec3(0.8f, 0f, 0f),
                    tileCenter(8, 21) + Vec3(-1.1f, 0f, 0f),
                    tileCenter(26, 21) + Vec3(1.1f, 0f, 0f),
                    tileCenter(17, 11) + Vec3(-1.2f, 0f, 0f),
                    tileCenter(15, 4), tileCenter(19, 4),
                )
                arches = emptyList()
                bridges = emptyList()
                carts = listOf(
                    PropPlacement(tileCenter(25, 26) + Vec3(0.7f, 0f, 0.4f), -28f, 0.94f),
                    PropPlacement(tileCenter(9, 28) + Vec3(-0.6f, 0f, 0.5f), 45f, 0.92f),
                    PropPlacement(tileCenter(28, 18) + Vec3(0.7f, 0f, -0.4f), 110f, 0.92f),
                )
                rubbles = listOf(
                    PropPlacement(tileCenter(14, 29) + Vec3(-0.9f, 0f, 0.5f), 18f, 0.95f),
                    PropPlacement(tileCenter(20, 29) + Vec3(0.9f, 0f, -0.4f), 94f, 0.90f),
                    PropPlacement(tileCenter(6, 18) + Vec3(-0.8f, 0f, 0.7f), 210f, 0.94f),
                )
                spawns = listOf(
                    CavernMonsterSpawn(601, MonsterArchetype.CAVE_CRAWLER, listOf(tileCenter(8, 27), tileCenter(9, 26)), baseLevel = 10),
                    CavernMonsterSpawn(602, MonsterArchetype.ABYSSAL_BAT, listOf(tileCenter(26, 27), tileCenter(25, 26)), baseLevel = 10),
                    CavernMonsterSpawn(603, MonsterArchetype.STONE_GOLEM, listOf(tileCenter(5, 17), tileCenter(6, 16)), baseLevel = 11),
                    CavernMonsterSpawn(604, MonsterArchetype.CAVE_CRAWLER, listOf(tileCenter(29, 17), tileCenter(28, 16)), baseLevel = 11),
                    CavernMonsterSpawn(605, MonsterArchetype.ABYSSAL_BAT, listOf(tileCenter(8, 8), tileCenter(9, 8)), baseLevel = 12),
                    CavernMonsterSpawn(606, MonsterArchetype.STONE_GOLEM, listOf(tileCenter(17, 26), tileCenter(17, 24)), baseLevel = 11),
                    CavernMonsterSpawn(607, MonsterArchetype.ABYSSAL_BAT, listOf(tileCenter(16, 5), tileCenter(18, 5)), baseLevel = 13),
                    CavernMonsterSpawn(608, MonsterArchetype.CAVE_CRAWLER, listOf(tileCenter(17, 11), tileCenter(17, 13)), baseLevel = 12),
                    CavernMonsterSpawn(609, MonsterArchetype.STONE_GOLEM, listOf(tileCenter(17, 6), tileCenter(19, 6)), baseLevel = 13),
                    // Ambushes!
                    CavernMonsterSpawn(610, MonsterArchetype.CAVE_CRAWLER, listOf(tileCenter(4, 11)), baseLevel = 12, isAmbush = true, ambushTriggerRadius = 6.2f),
                    CavernMonsterSpawn(611, MonsterArchetype.ABYSSAL_BAT, listOf(tileCenter(26, 21)), baseLevel = 11, isAmbush = true, ambushTriggerRadius = 6.4f),
                    CavernMonsterSpawn(612, MonsterArchetype.STONE_GOLEM, listOf(tileCenter(26, 8)), baseLevel = 13, isAmbush = true, ambushTriggerRadius = 6.5f),
                )
            }
            else -> {
                // Andar 3 — Santuário Abissal (Túneis Estreitos & Grande Saída Iluminada!)
                carveRoom(17, 30, 3, 2, markSafe = true) // Arrival from Floor 2
                carveRoom(8, 24, 2, 2)                   // SW watchroom (gold chest)
                carveRoom(26, 24, 2, 2)                  // SE watchroom (elixir chest)
                carveRoom(17, 22, 2, 2)                  // Small central hall
                carveRoom(5, 13, 2, 2)                   // West sanctuary wing (switch 1)
                carveRoom(29, 13, 2, 2)                  // East sanctuary wing (switch 2)
                carveRoom(17, 14, 3, 2, markSafe = true) // Save Crystal sanctuary
                carveRoom(11, 10, 1, 1)                  // West ambush alcove
                carveRoom(23, 10, 1, 1)                  // East ambush alcove
                carveRoom(17, 5, 5, 3, markSafe = true)  // Grand Abyssal Vault & Sunlit Exit Chamber!

                // Tight winding tunnels (halfWidth = 0)
                carveCorridor(17, 28, 17, 24, halfWidth = 0)
                carveCorridor(17, 27, 12, 27, halfWidth = 0)
                carveCorridor(12, 27, 12, 24, halfWidth = 0)
                carveCorridor(12, 24, 10, 24, halfWidth = 0)
                carveCorridor(17, 27, 22, 27, halfWidth = 0)
                carveCorridor(22, 27, 22, 24, halfWidth = 0)
                carveCorridor(22, 24, 24, 24, halfWidth = 0)
                carveCorridor(10, 23, 15, 23, halfWidth = 0)
                carveCorridor(24, 23, 19, 23, halfWidth = 0)
                carveCorridor(8, 22, 8, 17, halfWidth = 0)
                carveCorridor(8, 17, 5, 17, halfWidth = 0)
                carveCorridor(5, 17, 5, 15, halfWidth = 0)
                carveCorridor(26, 22, 26, 17, halfWidth = 0)
                carveCorridor(26, 17, 29, 17, halfWidth = 0)
                carveCorridor(29, 17, 29, 15, halfWidth = 0)
                carveCorridor(17, 20, 17, 16, halfWidth = 0)
                carveCorridor(7, 13, 14, 13, halfWidth = 0)
                carveCorridor(27, 13, 20, 13, halfWidth = 0)
                // Ambush side pockets off save sanctuary
                carveCorridor(14, 12, 11, 12, halfWidth = 0)
                carveCorridor(11, 12, 11, 11, halfWidth = 0)
                carveCorridor(20, 12, 23, 12, halfWidth = 0)
                carveCorridor(23, 12, 23, 11, halfWidth = 0)
                // Single monumental flush-walled gated tunnel straight to the Sunlit Exit!
                carveCorridor(17, 12, 17, 8, halfWidth = 0)

                ePos = tileCenter(17, 30)
                sUp = tileCenter(17, 32)
                sDown = null
                sunExit = tileCenter(17, 2)
                saveP = tileCenter(17, 14)
                chestP = tileCenter(14, 5)
                linaP = null

                floorChests = listOf(
                    CavernChestDef(
                        id = "cav_f3_gold", floor = 3,
                        pos = tileCenter(6, 25), yawDeg = 90f,
                        rewardKind = ChestRewardKind.GOLD, amount = 340,
                        label = "340 Moedas de Ouro",
                    ),
                    CavernChestDef(
                        id = "cav_f3_elixir", floor = 3,
                        pos = tileCenter(28, 25), yawDeg = -90f,
                        rewardKind = ChestRewardKind.ELIXIR, amount = 3,
                        label = "3× Elixir da Floresta",
                    ),
                    CavernChestDef(
                        id = "cav_f3_armor", floor = 3,
                        pos = tileCenter(20, 5), yawDeg = -35f,
                        rewardKind = ChestRewardKind.EQUIP, rewardId = "arm_iron_brigandine",
                        label = "Brigantina de Cinzabruna",
                    ),
                    CavernChestDef(
                        id = "cav_f3_abyss_wpn", floor = 3,
                        pos = tileCenter(14, 5), yawDeg = 35f,
                        rewardKind = ChestRewardKind.EQUIP, rewardId = RpgCatalog.CAVERN_CHEST_WEAPON_ID,
                        label = "Lâmina do Abismo Úmido",
                    ),
                )

                floorPuzzles = listOf(
                    CavernPuzzleDef(
                        id = "puz_f3_dawn",
                        floor = 3,
                        title = "Selo da Aurora",
                        hint = "Acenda as 3 Runas Douradas (alas oeste, leste e sul da fonte) para abrir a Saída Iluminada!",
                        switchPositions = listOf(
                            tileCenter(5, 13),
                            tileCenter(29, 13),
                            tileCenter(17, 18),
                        ),
                        ordered = false,
                        gatePos = tileCenter(17, 10),
                        gateHalfWidth = tileSize * 0.56f,
                        gateHalfDepth = 0.75f,
                        gateYawDeg = 0f,
                        colorHex = 0xFFD166,
                    ),
                )

                poolCoords = listOf(
                    15 to 29, 19 to 29, 7 to 23, 27 to 23, 4 to 13, 30 to 13,
                    14 to 13, 20 to 13, 13 to 6, 21 to 6,
                )
                braziers = listOf(
                    tileCenter(15, 29), tileCenter(19, 29),
                    tileCenter(17, 25) + Vec3(-1.3f, 0f, 0f),
                    tileCenter(15, 22), tileCenter(19, 22),
                    tileCenter(8, 17) + Vec3(-1.1f, 0f, 0f),
                    tileCenter(26, 17) + Vec3(1.1f, 0f, 0f),
                    tileCenter(14, 15), tileCenter(20, 15),
                    tileCenter(17, 11) + Vec3(-1.2f, 0f, 0f),
                    tileCenter(17, 9) + Vec3(1.2f, 0f, 0f),
                    tileCenter(14, 4), tileCenter(20, 4),
                    tileCenter(15, 3), tileCenter(19, 3),
                )
                arches = emptyList()
                bridges = emptyList()
                carts = listOf(
                    PropPlacement(tileCenter(9, 25) + Vec3(-0.6f, 0f, 0.4f), 32f, 0.94f),
                    PropPlacement(tileCenter(25, 25) + Vec3(0.6f, 0f, 0.4f), -35f, 0.94f),
                )
                rubbles = listOf(
                    PropPlacement(tileCenter(7, 26) + Vec3(-0.8f, 0f, 0.6f), 14f, 0.96f),
                    PropPlacement(tileCenter(27, 26) + Vec3(0.8f, 0f, 0.6f), 160f, 0.94f),
                    PropPlacement(tileCenter(14, 15) + Vec3(-0.9f, 0f, 0.3f), 78f, 0.90f),
                )
                spawns = listOf(
                    CavernMonsterSpawn(701, MonsterArchetype.STONE_GOLEM, listOf(tileCenter(16, 22), tileCenter(18, 22)), baseLevel = 14),
                    CavernMonsterSpawn(702, MonsterArchetype.ABYSSAL_BAT, listOf(tileCenter(8, 24), tileCenter(9, 23)), baseLevel = 14),
                    CavernMonsterSpawn(703, MonsterArchetype.CAVE_CRAWLER, listOf(tileCenter(26, 24), tileCenter(25, 23)), baseLevel = 15),
                    CavernMonsterSpawn(704, MonsterArchetype.STONE_GOLEM, listOf(tileCenter(5, 13), tileCenter(6, 13)), baseLevel = 15),
                    CavernMonsterSpawn(705, MonsterArchetype.STONE_GOLEM, listOf(tileCenter(29, 13), tileCenter(28, 13)), baseLevel = 16),
                    CavernMonsterSpawn(706, MonsterArchetype.ABYSSAL_BAT, listOf(tileCenter(15, 6), tileCenter(19, 6)), baseLevel = 17),
                    CavernMonsterSpawn(707, MonsterArchetype.STONE_GOLEM, listOf(tileCenter(17, 6), tileCenter(17, 4)), baseLevel = 18),
                    CavernMonsterSpawn(708, MonsterArchetype.CAVE_CRAWLER, listOf(tileCenter(16, 21), tileCenter(17, 20)), baseLevel = 15),
                    CavernMonsterSpawn(709, MonsterArchetype.CAVE_CRAWLER, listOf(tileCenter(18, 21), tileCenter(17, 20)), baseLevel = 15),
                    // Ambushes guarding wings & sanctuary approach!
                    CavernMonsterSpawn(710, MonsterArchetype.ABYSSAL_BAT, listOf(tileCenter(11, 10)), baseLevel = 16, isAmbush = true, ambushTriggerRadius = 6.6f),
                    CavernMonsterSpawn(711, MonsterArchetype.ABYSSAL_BAT, listOf(tileCenter(23, 10)), baseLevel = 16, isAmbush = true, ambushTriggerRadius = 6.6f),
                    CavernMonsterSpawn(712, MonsterArchetype.STONE_GOLEM, listOf(tileCenter(6, 23)), baseLevel = 15, isAmbush = true, ambushTriggerRadius = 6.4f),
                    CavernMonsterSpawn(713, MonsterArchetype.CAVE_CRAWLER, listOf(tileCenter(28, 23)), baseLevel = 15, isAmbush = true, ambushTriggerRadius = 6.4f),
                )
            }
        }

        // Populate glowing pools on walkable tiles
        for ((pc, pr) in poolCoords) {
            if (!isWallTile(pc, pr)) {
                pools.add(tileCenter(pc, pr))
            }
        }

        // Scatter crystals & stalagmites on interior walls facing open chambers
        val seedMix = floor * 73 + 19
        for (r in 1 until rows - 1) {
            for (c in 1 until cols - 1) {
                val isWall = isWallTile(c, r)
                if (!isWall) continue
                val hasFloorNeighbor =
                    !isWallTile(c, r - 1) || !isWallTile(c, r + 1) ||
                        !isWallTile(c - 1, r) || !isWallTile(c + 1, r)
                if (!hasFloorNeighbor) continue
                val h = (r * 31 + c * 17 + seedMix) % 11
                val center = tileCenter(c, r)
                if (h == 0 || h == 6) {
                    crystals.add(center)
                } else if (h == 2 || h == 8) {
                    stalagmites.add(center)
                }
            }
        }

        // Edge stalagmites away from main corridors
        for (r in 2 until rows - 2 step 4) {
            for (c in 2 until cols - 2 step 5) {
                if (isWallTile(c, r) || safeTiles[r * cols + c]) continue
                if ((r + c + floor) % 3 == 0 && (isWallTile(c - 1, r) || isWallTile(c + 1, r))) {
                    val offX = if (isWallTile(c - 1, r)) -1.55f else 1.55f
                    stalagmites.add(tileCenter(c, r) + Vec3(offX, 0f, 0.35f))
                }
            }
        }

        entrancePos = ePos
        stairsUpPos = sUp
        stairsDownPos = sDown
        sunlitExitPos = sunExit
        savePointPos = saveP
        chestPos = chestP
        chests = floorChests
        puzzles = floorPuzzles
        linaEventPos = linaP
        poolPositions = pools
        crystalPositions = crystals
        stalagmitePositions = stalagmites
        brazierPositions = braziers
        archPositions = arches
        mineCartPositions = carts
        bridgePositions = bridges
        rubblePositions = rubbles
        monsterSpawns = spawns
        mapGridList = wallGrid.toList()
    }

    fun isWallTile(col: Int, row: Int): Boolean {
        if (col < 0 || col >= cols || row < 0 || row >= rows) return true
        return wallGrid[row * cols + col]
    }

    fun tileCenter(col: Int, row: Int): Vec3 {
        val x = (col - cols / 2f + 0.5f) * tileSize
        val z = (row - rows / 2f + 0.5f) * tileSize
        return Vec3(x, 0f, z)
    }

    fun worldToCol(x: Float): Int = floor(x / tileSize + cols / 2f).toInt()
    fun worldToRow(z: Float): Int = floor(z / tileSize + rows / 2f).toInt()

    fun resolveCollision(
        pos: Vec3,
        radius: Float,
        solvedPuzzleIds: Set<String> = emptySet(),
    ): Vec3 {
        var x = pos.x
        var z = pos.z
        val centerCol = worldToCol(x)
        val centerRow = worldToRow(z)
        val half = tileSize * 0.5f

        for (r in (centerRow - 1)..(centerRow + 1)) {
            for (c in (centerCol - 1)..(centerCol + 1)) {
                if (!isWallTile(c, r)) continue
                val boxCenter = tileCenter(c, r)
                val minX = boxCenter.x - half
                val maxX = boxCenter.x + half
                val minZ = boxCenter.z - half
                val maxZ = boxCenter.z + half

                val closestX = x.coerceIn(minX, maxX)
                val closestZ = z.coerceIn(minZ, maxZ)
                val dx = x - closestX
                val dz = z - closestZ
                val distSq = dx * dx + dz * dz
                if (distSq < radius * radius) {
                    if (distSq > 1e-6f) {
                        val dist = kotlin.math.sqrt(distSq)
                        val push = radius - dist
                        x += (dx / dist) * push
                        z += (dz / dist) * push
                    } else {
                        val penLeft = abs(x - minX)
                        val penRight = abs(maxX - x)
                        val penTop = abs(z - minZ)
                        val penBot = abs(maxZ - z)
                        when (minOf(penLeft, penRight, penTop, penBot)) {
                            penLeft -> x = minX - radius
                            penRight -> x = maxX + radius
                            penTop -> z = minZ - radius
                            else -> z = maxZ + radius
                        }
                    }
                }
            }
        }

        // Dynamic collision against unopened Sealed Stone Gates
        for (puz in puzzles) {
            if (puz.id in solvedPuzzleIds) continue
            val minX = puz.gatePos.x - puz.gateHalfWidth
            val maxX = puz.gatePos.x + puz.gateHalfWidth
            val minZ = puz.gatePos.z - puz.gateHalfDepth
            val maxZ = puz.gatePos.z + puz.gateHalfDepth
            val closestX = x.coerceIn(minX, maxX)
            val closestZ = z.coerceIn(minZ, maxZ)
            val dx = x - closestX
            val dz = z - closestZ
            val distSq = dx * dx + dz * dz
            if (distSq < radius * radius) {
                if (distSq > 1e-6f) {
                    val dist = kotlin.math.sqrt(distSq)
                    val push = radius - dist
                    x += (dx / dist) * push
                    z += (dz / dist) * push
                } else {
                    val penLeft = abs(x - minX)
                    val penRight = abs(maxX - x)
                    val penTop = abs(z - minZ)
                    val penBot = abs(maxZ - z)
                    when (minOf(penLeft, penRight, penTop, penBot)) {
                        penLeft -> x = minX - radius
                        penRight -> x = maxX + radius
                        penTop -> z = minZ - radius
                        else -> z = maxZ + radius
                    }
                }
            }
        }

        return Vec3(x, 0f, z)
    }

    fun hasLineOfSight(a: Vec3, b: Vec3): Boolean {
        val dist = hypot((b.x - a.x).toDouble(), (b.z - a.z).toDouble()).toFloat()
        if (dist < 0.25f) return true
        val steps = (dist / (tileSize * 0.24f)).toInt().coerceIn(2, 40)
        for (i in 1 until steps) {
            val t = i.toFloat() / steps
            val px = a.x + (b.x - a.x) * t
            val pz = a.z + (b.z - a.z) * t
            if (isWallTile(worldToCol(px), worldToRow(pz))) return false
        }
        return true
    }

    fun clipCameraPos(origin: Vec3, desired: Vec3): Vec3 {
        val dx = desired.x - origin.x
        val dz = desired.z - origin.z
        val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat()
        if (dist < 0.2f) return desired
        val steps = 16
        var lastSafe = 1f
        for (i in 1..steps) {
            val t = i.toFloat() / steps
            val px = origin.x + dx * t
            val pz = origin.z + dz * t
            if (isWallTile(worldToCol(px), worldToRow(pz))) {
                lastSafe = ((i - 1).toFloat() / steps).coerceAtLeast(0.32f)
                break
            }
        }
        return Vec3(
            origin.x + dx * lastSafe,
            origin.y + (desired.y - origin.y) * lastSafe,
            origin.z + dz * lastSafe,
        )
    }

    companion object {
        const val GRID_SIZE = 35
        const val FLOOR_COUNT = 3
    }
}
