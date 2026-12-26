package com.example.game.world

import com.example.game.geometry.MonsterArchetype
import com.example.game.math.Vec3

enum class GamePhase {
    TITLE,
    EXPLORE,
    CUTSCENE,
    BATTLE_INTRO,
    BATTLE,
    VICTORY,
    DEFEAT,
    PAUSED,
}

enum class WorldZone {
    BEACH,
    LABYRINTH,
    GROTTO,
    WORLD_MAP,
    CAVERN,
    HIGHLAND_WORLD_MAP,
    VILLAGE,
    MOUNTAIN_CITY,
    INTERIOR,
    TEST_ROOM,
}

enum class DebugStage(val label: String) {
    TITLE("Título"),
    BEACH("Praia"),
    LABYRINTH("Floresta"),
    GROTTO("Gruta"),
    WORLD_MAP("Mapa Mundial"),
    CAVERN("Caverna"),
    NORMAL_BATTLE("Batalha"),
    BOSS_DRYAD("Boss Dríade"),
    TEST_ROOM("Sala de Testes"),
    VICTORY("Vitória"),
    DEFEAT("Derrota"),
}

enum class DebugTeleport(val label: String) {
    BEACH_START("Praia: Início"),
    BEACH_GATE("Praia: Entrada Floresta"),
    FOREST_START("Começo (Floresta)"),
    FOREST_CENTER("Centro (Runa)"),
    FOREST_DOOR("Porta / Velho"),
    GROTTO_ENTRANCE("Fim (Gruta)"),
    GROTTO_SAVE("Cristal Save"),
    GROTTO_CHEST("Baú da Arma"),
    GROTTO_BOSS_DOOR("Frente do Boss"),
    GROTTO_EXIT_DOOR("Porta Pós-Dríade"),
    WORLD_MAP("Mapa Mundial (Costa)"),
    CAVERN_ENTRANCE("Caverna: Entrada (A1)"),
    CAVERN_SAVE("Caverna: Cristal"),
    CAVERN_CHEST("Caverna: Baú (A3)"),
    CAVERN_FLOOR_2("Caverna: Andar 2 (Lina)"),
    CAVERN_FLOOR_3("Caverna: Andar 3"),
    CAVERN_EXIT("Caverna: Saída Iluminada (A3)"),
    HIGHLAND_MAP("Mapa Mundial (Montanhas)"),
    VILLAGE_SQUARE("Vila de Cinzabruna"),
    MOUNTAIN_CITY_GATE("Cidadela de Alta Pedra"),
}

enum class PartyActor {
    HERO,
    LINA,
    RAFAH,
}

enum class AutoBattleMode(val label: String, val shortLabel: String) {
    OFF("Desligado", "Auto"),
    ATTACK("Ataque", "Auto ATQ"),
    MAGIC("Magia", "Auto MAG"),
}

enum class BattleTransitionPhase {
    NONE,
    FREEZE,
    BLUR_SHATTER,
    REVEAL,
}

data class BuffState(
    val atkTurns: Int = 0, // Fire +ATK
    val defTurns: Int = 0, // Earth +DEF
    val spdTurns: Int = 0, // Wind +IP speed
) {
    val anyActive: Boolean
        get() = atkTurns > 0 || defTurns > 0 || spdTurns > 0
}

enum class OldManState {
    WAITING_AT_DOOR,
    GIVING_KEY,
    WALKING_AWAY,
    WHISPERING_LINE1,
    WHISPERING_DOTS,
    GONE,
}

enum class InitiativeType {
    BACKSTAB_PLAYER,
    AMBUSH_ENEMY,
    NEUTRAL,
}

/**
 * Grandia II inspired combat commands.
 */
enum class BattleAction(
    val displayName: String,
    val castSpeed: Float,   // How fast icon moves from COM (75) to ACT (100)
    val furyCost: Int = 0,
    val canCancel: Boolean = false,
) {
    COMBO(displayName = "Combo", castSpeed = 14f, furyCost = 0, canCancel = false),
    CRITICAL(displayName = "Crítico", castSpeed = 21f, furyCost = 0, canCancel = true),
    SPECIAL(displayName = "Téc. SP", castSpeed = 21f, furyCost = 0, canCancel = true),
    MAGIC(displayName = "Magia MP", castSpeed = 22f, furyCost = 0, canCancel = false),
    GUARD(displayName = "Guarda", castSpeed = 58f, furyCost = 0, canCancel = false),
    POTION(displayName = "Elixir", castSpeed = 46f, furyCost = 0, canCancel = false),
    FLEE(displayName = "Recuar", castSpeed = 38f, furyCost = 0, canCancel = false),
}

enum class InputDeviceMode {
    TOUCH,
    KEYBOARD,
    GAMEPAD,
}

/**
 * Grandia II IP Gauge flow states.
 */
enum class BattleFlowState {
    INTRO,          // Dramatic camera swoop + sword draw + stealth banner
    RUNNING_IP,     // Live timeline: both Hero and Enemy glide along WAIT -> COM -> ACT!
    PLAYER_COMMAND, // Timeline FROZEN while Hero stands at COM (75f) choosing radial command
    HERO_ACTING,    // Hero dashed in executing Combo (3 varied hits), Critical (Cancel!), Special, Guard, Elixir
    ENEMY_ACTING,   // Enemy executes attack
    OUTCOME_WIN,
    OUTCOME_LOSE,
}

class MonsterEntity(
    val id: Int,
    val archetype: MonsterArchetype,
    var pos: Vec3,
    var yaw: Float,
    val waypoints: List<Vec3>,
    var hp: Int = archetype.baseHp,
    var maxHp: Int = archetype.baseHp,
    var alive: Boolean = true,
    var alertLevel: Float = 0f,
    var waypointIndex: Int = 0,
    var waitTimer: Float = 0f,
    var animPhase: Float = 0f,
    var hitFlash: Float = 0f,
    var defeatScale: Float = 1f,
    var fleeCooldown: Float = 0f,
    var level: Int = 1,
    // Grandia-style field alert, hop, red flash, '!'/'?' mark, and territory leash state
    var alertJumpY: Float = 0f,
    var alertJumpVel: Float = 0f,
    var alertPopTimer: Float = 0f,
    var deaggroTimer: Float = 0f,
    var alertRedTint: Float = 0f,
    var alertOriginPos: Vec3? = null,
    var chaseStuckTimer: Float = 0f,
    var isChasing: Boolean = false,
    var returningHome: Boolean = false,
    var alertFreezeTimer: Float = 0f,
) {
    val isAlert: Boolean
        get() = isChasing || alertLevel >= 0.45f
}

data class PlayerStats(
    val hp: Int = 150,
    val maxHp: Int = 150,
    val fury: Int = 50,       // SP
    val maxFury: Int = 100,   // Max SP
    val mp: Int = 65,
    val maxMp: Int = 65,
    val level: Int = 1,
    val xp: Int = 0,
    val xpToNext: Int = 60,
    val coins: Int = 0,
    val potions: Int = 3,     // Elixir da Floresta
    val ethers: Int = 2,      // Éter de Mana
    val baseAtk: Int = 12,
    val baseDef: Int = 5,
    val baseMaxHp: Int = 130,
    val baseMaxFury: Int = 100,
    val baseMaxMp: Int = 50,
    val atk: Int = 26,
    val def: Int = 14,
    val isGuarding: Boolean = false,
    val hasIceGland: Boolean = false,
    val hasDoorKey: Boolean = false,
    val drops: Map<String, Int> = emptyMap(),
    val ownedEquipmentIds: Set<String> = RpgCatalog.starterOwnedEquipmentIds,
    val equippedWeaponId: String? = "wpn_berserker",
    val equippedArmorId: String? = "arm_leather",
    val equippedNecklaceId: String? = "nck_bone",
    val equippedBraceletId: String? = "brc_iron",
    val spSkillProgress: Map<String, Float> = emptyMap(),
    val elementMastery: Map<ElementType, Float> = emptyMap(),
    val mpDirectProgress: Map<String, Float> = emptyMap(),
    val knownEnemyArchetypes: Set<MonsterArchetype> = emptySet(),
) {
    fun equippedIdFor(slot: EquipSlot): String? = when (slot) {
        EquipSlot.WEAPON -> equippedWeaponId
        EquipSlot.ARMOR -> equippedArmorId
        EquipSlot.NECKLACE -> equippedNecklaceId
        EquipSlot.BRACELET -> equippedBraceletId
    }

    fun starProgressOf(skill: SkillDef): Float =
        RpgCatalog.computeSkillStarProgress(skill, spSkillProgress, elementMastery, mpDirectProgress)

    fun starsOf(skill: SkillDef): Int = RpgCatalog.computeFullStars(starProgressOf(skill))

    fun effectiveCastSpeed(skill: SkillDef): Float =
        RpgCatalog.effectiveCastSpeed(skill, starsOf(skill))

    fun effectivePowerMult(skill: SkillDef): Float =
        skill.powerMult * RpgCatalog.starPowerMultiplier(starsOf(skill))

    fun withRecomputedGear(preserveFullRatios: Boolean = false): PlayerStats {
        val gear = listOfNotNull(
            RpgCatalog.equipById(equippedWeaponId),
            RpgCatalog.equipById(equippedArmorId),
            RpgCatalog.equipById(equippedNecklaceId),
            RpgCatalog.equipById(equippedBraceletId),
        )
        val newMaxHp = (baseMaxHp + gear.sumOf { it.bonusMaxHp }).coerceAtLeast(1)
        val newMaxSp = (baseMaxFury + gear.sumOf { it.bonusMaxSp }).coerceAtLeast(1)
        val newMaxMp = (baseMaxMp + gear.sumOf { it.bonusMaxMp }).coerceAtLeast(1)
        val newAtk = (baseAtk + gear.sumOf { it.bonusAtk }).coerceAtLeast(1)
        val newDef = (baseDef + gear.sumOf { it.bonusDef }).coerceAtLeast(0)
        return copy(
            maxHp = newMaxHp,
            maxFury = newMaxSp,
            maxMp = newMaxMp,
            hp = if (preserveFullRatios) newMaxHp else hp.coerceIn(0, newMaxHp),
            fury = if (preserveFullRatios) fury.coerceAtMost(newMaxSp) else fury.coerceIn(0, newMaxSp),
            mp = if (preserveFullRatios) newMaxMp else mp.coerceIn(0, newMaxMp),
            atk = newAtk,
            def = newDef,
        )
    }
}

data class MinimapMonster(
    val x: Float,
    val z: Float,
    val yaw: Float,
    val alert: Boolean,
    val behindReady: Boolean,
    val isBoss: Boolean,
    val isSpectralWolf: Boolean = false,
)

data class IpCombatantState(
    val ipProgress: Float,    // 0..100 (COM = 75, ACT = 100)
    val inActZone: Boolean,   // true when between COM and ACT (charging/vulnerable to CANCEL!)
    val queuedLabel: String,  // e.g. "Combo", "Crítico", "Investida"
    val stalled: Boolean,     // momentarily halted by Combo hit
)

data class BattleEnemyHudInfo(
    val slotId: Int,
    val archetype: MonsterArchetype,
    val name: String,
    val hp: Int,
    val maxHp: Int,
    val alive: Boolean,
    val ip: IpCombatantState,
    val element: ElementType,
    val weakness: ElementType,
    val hpKnown: Boolean,
    val buffs: BuffState = BuffState(),
    val isBossCore: Boolean = false,
    val isMissStunned: Boolean = false,
    val stunTurns: Int = 0,
    val level: Int = 1,
)

data class GroundDropHudTag(
    val id: Int,
    val label: String,
    val kindName: String,
    val normX: Float,
    val normY: Float,
    val isHighlight: Boolean = false,
)

data class BattleVictoryResult(
    val enemyName: String,
    val enemyCount: Int = 1,
    val coinsGained: Int,
    val totalCoins: Int,
    val xpGained: Int,
    val xp: Int,
    val xpToNext: Int,
    val leveledUp: Boolean,
    val oldLevel: Int,
    val newLevel: Int,
    val spGained: Int,
    val mpGained: Int,
    val maxHpGained: Int,
    val dropsGained: List<String>,
    val unlockedSpSkillName: String? = null,
)

data class BattleHudInfo(
    val enemyName: String,
    val enemyHp: Int,
    val enemyMaxHp: Int,
    val enemyArchetype: MonsterArchetype,
    val initiative: InitiativeType,
    val flowState: BattleFlowState,
    val heroIp: IpCombatantState,
    val enemyIp: IpCombatantState,
    val bannerText: String,
    val cancelFlashText: String, // "CANCEL!" / "COMBO x2!" / "CRÍTICO!"
    val lastDamageText: String,
    val lastDamageToEnemy: Boolean,
    val turnCount: Int,
    val selectedWheelIndex: Int, // Highlighted command for keyboard/gamepad radial navigation
    val arenaPhaseHint: String = "",
    val victoryResult: BattleVictoryResult? = null,
    val enemyElement: ElementType = ElementType.WATER,
    val enemyWeakness: ElementType = ElementType.EARTH,
    val enemyHpKnown: Boolean = false,
    val enemies: List<BattleEnemyHudInfo> = emptyList(),
    val selectedEnemySlotId: Int = 0,
    val heroBuffs: BuffState = BuffState(),
    val isBossBattle: Boolean = false,
    val comboCount: Int = 0,
    val comboDamage: Int = 0,
    val isTimelineFrozen: Boolean = false,
    val activeCommandActor: PartyActor = PartyActor.HERO,
    val activeHeroActing: PartyActor? = null,
    val linaInBattle: Boolean = false,
    val linaIp: IpCombatantState? = null,
    val linaBuffs: BuffState = BuffState(),
    val rafahInBattle: Boolean = false,
    val rafahIp: IpCombatantState? = null,
    val rafahBuffs: BuffState = BuffState(),
    val isTestRoomBattle: Boolean = false,
)

data class HudSnapshot(
    val phase: GamePhase = GamePhase.TITLE,
    val stats: PlayerStats = PlayerStats(),
    val monstersAlive: Int = 0,
    val monstersTotal: Int = 0,
    val inputMode: InputDeviceMode = InputDeviceMode.TOUCH,
    val stealthHint: String = "",
    val stealthHintPositive: Boolean = false,
    val canAmbushNow: Boolean = false,
    val alertWarning: Boolean = false,
    val heroX: Float = 0f,
    val heroZ: Float = 0f,
    val heroYaw: Float = 0f,
    val worldSize: Float = 1f,
    val mapGrid: List<Boolean> = emptyList(),
    val mapCols: Int = 0,
    val mapRows: Int = 0,
    val tileSize: Float = 4.2f,
    val minimapMonsters: List<MinimapMonster> = emptyList(),
    val battle: BattleHudInfo? = null,
    val damageFlashAlpha: Float = 0f,
    val screenShake: Float = 0f,
    val joystickConnected: Boolean = false,
    // Quest, Entrance, Exit Door & Mysterious Old Man state
    val spectralWolvesAlive: Int = 0,
    val spectralWolvesTotal: Int = 0,
    val iceGlandDropChancePct: Int = 12,
    val entranceX: Float = 0f,
    val entranceZ: Float = 0f,
    val exitDoorX: Float = 0f,
    val exitDoorZ: Float = 0f,
    val doorOpened: Boolean = false,
    val oldManX: Float = 0f,
    val oldManZ: Float = 0f,
    val oldManVisible: Boolean = true,
    val interactPrompt: String = "",
    val dialogueSpeaker: String = "",
    val dialogueText: String = "",
    val dialogueSubtle: Boolean = false,
    val showDoorThresholdOverlay: Boolean = false,
    val dropBannerText: String = "",
    val compassAngleRad: Float = 0f,
    // Battle transitions, Save & Grotto state
    val battleTransitionAlpha: Float = 0f,
    val battleTransitionLabel: String = "",
    val battleTransitionPhase: BattleTransitionPhase = BattleTransitionPhase.NONE,
    val battleBlurFactor: Float = 0f,
    val battleShatterProgress: Float = 0f,
    val autoBattleEnabled: Boolean = false,
    val autoBattleMode: AutoBattleMode = AutoBattleMode.OFF,
    val hasSavedGame: Boolean = false,
    val worldZone: WorldZone = WorldZone.LABYRINTH,
    val chestOpened: Boolean = false,
    val cavernChestOpened: Boolean = false,
    val dryadDefeated: Boolean = false,
    val saveBannerText: String = "",
    val bossIntroActive: Boolean = false,
    val debugMonsterLevel: Int = 1,
    val debugInfiniteMpSp: Boolean = false,
    // Opening story cutscene & seamless zone transitions
    val storyFadeAlpha: Float = 0f,
    val storyFlashbackSepia: Float = 0f,
    val storyCaptionText: String = "",
    val storySubtitleText: String = "",
    val isOpeningCutscene: Boolean = false,
    val fpsEstimate: Int = 60,
    val groundDropTags: List<GroundDropHudTag> = emptyList(),
    val superCutIn: SuperCutInState? = null,
    val cavernFloor: Int = 1,
    val linaJoined: Boolean = false,
    val linaHp: Int = 190,
    val linaMaxHp: Int = 190,
    val linaSp: Int = 80,
    val linaMaxSp: Int = 100,
    val linaMp: Int = 60,
    val linaMaxMp: Int = 60,
    val linaLevel: Int = 10,
    val linaSpProgress: Map<String, Float> = emptyMap(),
    val linaElementMastery: Map<ElementType, Float> = emptyMap(),
    val linaMpDirectProgress: Map<String, Float> = emptyMap(),
    val rafahJoined: Boolean = false,
    val rafahHp: Int = 240,
    val rafahMaxHp: Int = 240,
    val rafahSp: Int = 90,
    val rafahMaxSp: Int = 100,
    val rafahMp: Int = 55,
    val rafahMaxMp: Int = 55,
    val rafahLevel: Int = 12,
    val rafahSpProgress: Map<String, Float> = emptyMap(),
    val rafahElementMastery: Map<ElementType, Float> = emptyMap(),
    val rafahMpDirectProgress: Map<String, Float> = emptyMap(),
    val fieldLeader: PartyActor = PartyActor.HERO,
    val dialogueHasMore: Boolean = false,
    val dialogueCanDismiss: Boolean = false,
    val shopState: ShopState? = null,
    val innState: InnState? = null,
    val cavernPuzzlesSolved: Int = 0,
    val cavernPuzzlesTotal: Int = 0,
    val cavernChestsOpenedCount: Int = 0,
    val cavernChestsTotalCount: Int = 0,
    val worldExitUnlocked: Boolean = false,
    val interiorTitle: String = "",
) {
    fun linaAsPlayerStats(): PlayerStats = PlayerStats(
        hp = linaHp,
        maxHp = linaMaxHp,
        fury = linaSp,
        maxFury = linaMaxSp,
        mp = linaMp,
        maxMp = linaMaxMp,
        level = linaLevel,
        spSkillProgress = linaSpProgress,
        elementMastery = linaElementMastery,
        mpDirectProgress = linaMpDirectProgress,
    )

    fun rafahAsPlayerStats(): PlayerStats = PlayerStats(
        hp = rafahHp,
        maxHp = rafahMaxHp,
        fury = rafahSp,
        maxFury = rafahMaxSp,
        mp = rafahMp,
        maxMp = rafahMaxMp,
        level = rafahLevel,
        spSkillProgress = rafahSpProgress,
        elementMastery = rafahElementMastery,
        mpDirectProgress = rafahMpDirectProgress,
    )
}

data class SuperCutInState(
    val skillName: String = "",
    val subtitle: String = "",
    val accentColorHex: Long = 0xFFFF6D00L,
    val secondaryColorHex: Long = 0xFF7CE8FFL,
    val progress: Float = 0f,
    val isUltimate: Boolean = false,
    val isMagic: Boolean = false,
    val isLina: Boolean = false,
    val isRafah: Boolean = false,
)

const val IP_COM_POINT = 75f
const val IP_ACT_POINT = 100f

/**
 * Computes Glândula de Gelo drop chance from a Lobo-Espectral:
 * - Very low when many spectral wolves are still roaming (~4% at 7 wolves)
 * - Rises steeply only on the final wolves (~40% near the end)
 * - Guaranteed 100% on the very last wolf!
 */
fun computeIceGlandDropChance(aliveWolvesBeforeKill: Int, totalWolves: Int): Float {
    if (aliveWolvesBeforeKill <= 1) return 1.0f
    val span = (totalWolves.coerceAtLeast(2) - 1).toFloat()
    val progress = (1f - (aliveWolvesBeforeKill - 1).toFloat() / span).coerceIn(0f, 1f)
    return (0.04f + progress * progress * progress * 0.36f).coerceIn(0.04f, 0.45f)
}

enum class ShopOfferKind {
    EQUIPMENT,
    ELIXIR,
    ETHER,
}

data class ShopOffer(
    val id: String,
    val kind: ShopOfferKind,
    val name: String,
    val description: String,
    val price: Int,
    val equipSlot: EquipSlot? = null,
    val statSummary: String = "",
)

data class ShopState(
    val shopId: String,
    val shopName: String,
    val keeperName: String,
    val greeting: String,
    val offers: List<ShopOffer>,
    val statusMessage: String = "",
)

data class InnState(
    val innId: String,
    val innName: String,
    val keeperName: String,
    val description: String,
    val costCoins: Int,
    val statusMessage: String = "",
)

