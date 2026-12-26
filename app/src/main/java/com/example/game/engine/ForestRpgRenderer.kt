package com.example.game.engine

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.audio.GameAudioEngine
import com.example.game.audio.MusicTrack
import com.example.game.geometry.BeachAndLifeBuilder
import com.example.game.geometry.BeachAndLifeMeshes
import com.example.game.geometry.DropKind
import com.example.game.geometry.DropMeshes
import com.example.game.geometry.DropPickupBuilder
import com.example.game.geometry.DryadBuilder
import com.example.game.geometry.DryadMeshes
import com.example.game.geometry.EnvironmentBuilder
import com.example.game.geometry.EnvironmentMeshes
import com.example.game.geometry.GpuMesh
import com.example.game.geometry.GroundDropEntity
import com.example.game.geometry.HighlandWorldMapBuilder
import com.example.game.geometry.HighlandWorldMeshes
import com.example.game.geometry.HeroBuilder
import com.example.game.geometry.HeroMeshes
import com.example.game.geometry.InteriorBuilder
import com.example.game.geometry.InteriorMeshes
import com.example.game.geometry.InteriorPropKind
import com.example.game.geometry.InteriorTheme
import com.example.game.geometry.LinaBuilder
import com.example.game.geometry.LinaMeshes
import com.example.game.geometry.MonsterArchetype
import com.example.game.geometry.MonsterBuilder
import com.example.game.geometry.MonsterMeshes
import com.example.game.geometry.NpcBodyStyle
import com.example.game.geometry.NpcBuilder
import com.example.game.geometry.NpcGender
import com.example.game.geometry.NpcHairStyle
import com.example.game.geometry.NpcMeshes
import com.example.game.geometry.NpcPoseAnimator
import com.example.game.geometry.NpcPosture
import com.example.game.geometry.NpcPropKind
import com.example.game.geometry.OldManMeshes
import com.example.game.geometry.RafahBuilder
import com.example.game.geometry.RafahMeshes
import com.example.game.geometry.SettlementBuilder
import com.example.game.geometry.SettlementMeshes
import com.example.game.geometry.SpellVfxBuilder
import com.example.game.geometry.SpellVfxMeshes
import com.example.game.geometry.WorldAndCavernBuilder
import com.example.game.geometry.WorldAndCavernMeshes
import com.example.game.world.BuildingDoorDef
import com.example.game.world.BuildingKind
import com.example.game.world.DialogueLine
import com.example.game.world.InnState
import com.example.game.world.InteriorData
import com.example.game.world.InteriorLayout
import com.example.game.world.NpcBeardKind
import com.example.game.world.NpcRole
import com.example.game.world.SettlementData
import com.example.game.world.SettlementLayout
import com.example.game.world.SettlementNpcDef
import com.example.game.world.ShopOfferKind
import com.example.game.world.ShopState
import com.example.game.input.GameInputController
import com.example.game.math.Vec3
import com.example.game.math.dirFromYaw
import com.example.game.math.hashFloat
import com.example.game.math.lerp
import com.example.game.math.lerpAngle
import com.example.game.math.normalizeAngle
import com.example.game.math.yawFromDir
import com.example.game.world.BATTLE_CAMERA_MAX_RADIUS
import com.example.game.world.BattleAction
import com.example.game.world.BattleEnemyHudInfo
import com.example.game.world.BattleEnemySlot
import com.example.game.world.BattleFlowState
import com.example.game.world.AutoBattleMode
import com.example.game.world.BattleFormationGenerator
import com.example.game.world.BattleHudInfo
import com.example.game.world.BattleTransitionPhase
import com.example.game.world.BattleVictoryResult
import com.example.game.world.BuffState
import com.example.game.world.BuffType
import com.example.game.world.CavernMap
import com.example.game.world.DebugStage
import com.example.game.world.DebugTeleport
import com.example.game.world.ElementType
import com.example.game.world.ForestLabyrinth
import com.example.game.world.GamePhase
import com.example.game.world.GameSaveStore
import com.example.game.world.GameSettings
import com.example.game.world.HudSnapshot
import com.example.game.world.ActorActMode
import com.example.game.world.CombatEvasion
import com.example.game.world.CombatHitRules
import com.example.game.world.FieldChaseRules
import com.example.game.world.GroundDropHudTag
import com.example.game.world.IP_ACT_POINT
import com.example.game.world.IP_COM_POINT
import com.example.game.world.InitiativeType
import com.example.game.world.IpCombatantState
import com.example.game.world.MinimapMonster
import com.example.game.world.MonsterEntity
import com.example.game.world.EquipSlot
import com.example.game.world.OldManState
import com.example.game.world.PartyActor
import com.example.game.world.PlayerStats
import com.example.game.world.PropKind
import com.example.game.world.RpgCatalog
import com.example.game.world.SavedGameData
import com.example.game.world.SkillDef
import com.example.game.world.SkillResource
import com.example.game.world.SuperCutInState
import com.example.game.world.WorldZone
import com.example.game.world.computeIceGlandDropChance
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.random.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

private class Particle(
    var pos: Vec3,
    var vel: Vec3,
    var life: Float,
    var maxLife: Float,
    var scale: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    val gravity: Float = 7.5f,
)

private class AmbientFirefly(
    val basePos: Vec3,
    val phase: Float,
    val speed: Float,
    val radius: Float,
)

private enum class ActorMoveSubState {
    RUN_TO_TARGET,
    STRIKE,
    RETREAT_RUN,
}

private enum class CutsceneMode {
    NONE,
    BEACH_AWAKENING,
    BEACH_FLASHBACK,
    NPC_TALK,
    OLD_MAN_DEPARTURE,
    OPEN_DOOR,
    DRYAD_INTRO,
    LINA_RESCUE,
}

private data class WoodDebris(
    var pos: Vec3,
    var vel: Vec3,
    var rotX: Float,
    var rotY: Float,
    var rotVelX: Float,
    var rotVelY: Float,
    var life: Float,
    var maxLife: Float,
    var scale: Float,
    var tintR: Float = 1.0f,
    var tintG: Float = 0.92f,
    var tintB: Float = 0.80f,
)

class ForestRpgRenderer(
    private val input: GameInputController,
    private val onHudUpdate: (HudSnapshot) -> Unit,
    private var saveStore: GameSaveStore? = null,
) : GLSurfaceView.Renderer {

    private var audioEngine: GameAudioEngine? = null
    private var onSavePickerRequested: (() -> Unit)? = null
    private var onSaveSlotsChanged: (() -> Unit)? = null

    fun attachSaveStore(store: GameSaveStore) {
        saveStore = store
        onSaveSlotsChanged?.invoke()
    }

    fun attachSaveCallbacks(onRequestPicker: () -> Unit, onSlotsChanged: () -> Unit) {
        onSavePickerRequested = onRequestPicker
        onSaveSlotsChanged = onSlotsChanged
    }

    fun attachAudioEngine(engine: GameAudioEngine) {
        audioEngine = engine
        syncMusicForCurrentState()
    }

    private fun syncMusicForCurrentState() {
        val ae = audioEngine ?: return
        val desired = when {
            phase == GamePhase.TITLE -> MusicTrack.TITLE
            inBattlePhase() && battleFlow == BattleFlowState.OUTCOME_WIN -> MusicTrack.VICTORY
            inBattlePhase() && isBossBattle -> MusicTrack.BOSS_DRYAD
            inBattlePhase() -> MusicTrack.BATTLE
            phase == GamePhase.VICTORY -> MusicTrack.VICTORY
            worldZone == WorldZone.BEACH -> MusicTrack.BEACH
            worldZone == WorldZone.WORLD_MAP -> MusicTrack.WORLD_MAP
            worldZone == WorldZone.HIGHLAND_WORLD_MAP -> MusicTrack.WORLD_MAP
            worldZone == WorldZone.VILLAGE -> MusicTrack.FOREST
            worldZone == WorldZone.MOUNTAIN_CITY -> MusicTrack.WORLD_MAP
            worldZone == WorldZone.INTERIOR -> {
                val parent = currentInterior()?.parentZone
                if (parent == WorldZone.MOUNTAIN_CITY) MusicTrack.WORLD_MAP else MusicTrack.FOREST
            }
            worldZone == WorldZone.CAVERN -> MusicTrack.CAVERN
            worldZone == WorldZone.GROTTO -> MusicTrack.GROTTO
            else -> MusicTrack.FOREST
        }
        ae.playMusic(desired)
    }

    private sealed class GlCommand {
        data object StartGame : GlCommand()
        data object StartStoryIntro : GlCommand()
        data object SkipOpeningCutscene : GlCommand()
        data class ApplySettings(val settings: GameSettings) : GlCommand()
        data object ContinueSavedGame : GlCommand()
        data class SaveToSlot(val slot: Int) : GlCommand()
        data class LoadFromSlot(val slot: Int) : GlCommand()
        data class DeleteSaveSlot(val slot: Int) : GlCommand()
        data object RestoreAutoResume : GlCommand()
        data object EnterGrotto : GlCommand()
        data object RestartGame : GlCommand()
        data object PrimaryAction : GlCommand()
        data class SelectBattleAction(val action: BattleAction) : GlCommand()
        data class SelectBattleSkill(val skillId: String) : GlCommand()
        data class SelectBattleTarget(val slotId: Int) : GlCommand()
        data class CycleBattleTarget(val delta: Int) : GlCommand()
        data object ConfirmBattleVictory : GlCommand()
        data object TogglePause : GlCommand()
        data object ToggleAutoBattle : GlCommand()
        data class CameraNudge(val deltaRad: Float) : GlCommand()
        data object RecenterCamera : GlCommand()
        data object DismissDoorOverlay : GlCommand()
        data class UseConsumable(val itemId: String) : GlCommand()
        data class UseSkillOutOfBattle(val skillId: String) : GlCommand()
        data class EquipGear(val slot: EquipSlot, val itemId: String?) : GlCommand()
        data class DebugSelectStage(val stage: DebugStage) : GlCommand()
        data class DebugTeleportTo(val target: DebugTeleport) : GlCommand()
        data object DebugKillAllMonsters : GlCommand()
        data object DebugRespawnMonsters : GlCommand()
        data object DebugGrantAllDrops : GlCommand()
        data object DebugMaxLevelSkills : GlCommand()
        data class DebugLevelUpBy(val amount: Int) : GlCommand()
        data class DebugMonsterLevelUpBy(val amount: Int) : GlCommand()
        data object DebugResetMonsterLevel : GlCommand()
        data object DebugToggleInfiniteMpSp : GlCommand()
        data object DebugRestoreAll : GlCommand()
        data object DebugOpenDoor : GlCommand()
        data object DebugWinBattle : GlCommand()
        data class DebugSetFieldLeader(val actor: PartyActor) : GlCommand()
        data class TapWorld(val normX: Float, val normY: Float) : GlCommand()
        data class ShopBuy(val offerId: String) : GlCommand()
        data class ShopSellEquip(val equipId: String) : GlCommand()
        data class ShopSellDrop(val dropId: String) : GlCommand()
        data object CloseShop : GlCommand()
        data object ConfirmInnRest : GlCommand()
        data object CloseInn : GlCommand()
        data object AdvanceDialogue : GlCommand()
    }

    private val commands = ConcurrentLinkedQueue<GlCommand>()

    private lateinit var litShader: LitShaderProgram
    private lateinit var unlitShader: UnlitEffectShader
    private lateinit var heroMeshes: HeroMeshes
    private lateinit var monsterMeshes: Map<MonsterArchetype, MonsterMeshes>
    private lateinit var envMeshes: EnvironmentMeshes
    private lateinit var oldManMeshes: OldManMeshes
    private lateinit var dryadMeshes: DryadMeshes
    private lateinit var spellVfxMeshes: SpellVfxMeshes
    private lateinit var worldCavernMeshes: WorldAndCavernMeshes
    private lateinit var settlementMeshes: SettlementMeshes
    private lateinit var interiorMeshes: InteriorMeshes
    private lateinit var npcMeshes: NpcMeshes
    private var activeInteriorId: String = ""

    private fun currentInterior(): InteriorLayout? = InteriorData.byId(activeInteriorId)
    private lateinit var highlandMeshes: HighlandWorldMeshes
    private lateinit var beachLifeMeshes: BeachAndLifeMeshes
    private lateinit var dropMeshes: DropMeshes
    private lateinit var linaMeshes: LinaMeshes
    private lateinit var rafahMeshes: RafahMeshes

    // Reusable matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val torchPosArr = FloatArray(8 * 3)
    private val torchColArr = FloatArray(8 * 3)
    private val mvpMatrix = FloatArray(16)
    private val pelvisMat = FloatArray(16)
    private val chestMat = FloatArray(16)
    private val headMat = FloatArray(16)
    private val upperMat = FloatArray(16)
    private val lowerMat = FloatArray(16)
    private val tempMat = FloatArray(16)
    private val tempMat2 = FloatArray(16)

    // World
    private var labyrinthSeed = 42
    private var labyrinth = ForestLabyrinth(seed = labyrinthSeed)
    private val cavernFloors: List<CavernMap> = listOf(
        CavernMap(floor = 1),
        CavernMap(floor = 2),
        CavernMap(floor = 3),
    )
    private var currentCavernFloor: Int = 1
    private val cavernMap: CavernMap
        get() = cavernFloors[(currentCavernFloor - 1).coerceIn(0, cavernFloors.lastIndex)]
    private val monsters = ArrayList<MonsterEntity>()
    private val cavernMonsters = ArrayList<MonsterEntity>()
    private val cavernMonstersByFloor = HashMap<Int, ArrayList<MonsterEntity>>()
    private val particles = ArrayList<Particle>()
    private val fireflies = ArrayList<AmbientFirefly>()
    private var cachedMapGrid: List<Boolean> = emptyList()

    private var phase: GamePhase = GamePhase.TITLE
    private var fieldLeader: PartyActor = PartyActor.HERO
    private var phaseBeforePause: GamePhase = GamePhase.EXPLORE
    private var stats = PlayerStats()

    // Hero locomotion & momentum physics
    private var heroPos = labyrinth.heroSpawn
    private var heroVel = Vec3.ZERO
    private var heroYaw = 0.65f
    private var heroPrevYaw = 0.65f
    private var heroTurnVel = 0f
    private var heroBankRoll = 0f
    private var heroWalkPhase = 0f
    private var heroLastFootstepSign = 1f
    private var heroGroundSpeed = 0f
    private var heroMoveSpeedNorm = 0f
    private var heroBreathPhase = 0f
    private var heroHitFlash = 0f
    private var heroHurtTimer = 0f
    private var heroHurtMaxTimer = 0.36f
    private var heroHurtSideSign = 1f
    private var heroGuardGlow = 0f
    private var heroSlashVisible = 0f
    private var heroActiveSlashMove: HeroAnimMove = HeroAnimMove.COMBO_DIAG_DOWN
    private var swordDrawnBlend = 0f
    private var swordDrawReach = 0f
    private var heroActiveMove: HeroAnimMove = HeroAnimMove.IDLE_OR_RUN
    private var heroActionAnimT = 0f
    private val heroAnimator = HeroPoseAnimator()
    private var enemySlashVisible = 0f
    private var wraithHaloAngle = 0f

    // 5-segment cloth cape spring-wave simulation
    private val capeAngleX = FloatArray(HeroBuilder.CAPE_SEGMENTS)
    private val capeVelX = FloatArray(HeroBuilder.CAPE_SEGMENTS)
    private val capeAngleZ = FloatArray(HeroBuilder.CAPE_SEGMENTS)
    private val capeVelZ = FloatArray(HeroBuilder.CAPE_SEGMENTS)

    // Smooth inertial spring camera
    private var camYaw = 0.65f
    private var camYawVel = 0f
    private var camPitchOffset = 0f
    private var camPos = Vec3(0f, 5f, -5f)
    private var camLook = Vec3(0f, 1.4f, 0f)
    private var camSafeDist = 5.8f
    private var screenShake = 0f
    private var damageFlashAlpha = 0f
    private var hitStopTimer = 0f
    private var globalTime = 0f
    private var lastFrameNanos = 0L
    private var hudEmitAccum = 0f

    // Grandia II Dynamic Spatial Arena Battle state (dedicated wide clearing at origin!)
    private var battleMapLeader: MonsterEntity? = null
    private val battleEnemies = mutableListOf<BattleEnemySlot>()
    private var selectedEnemySlotId = 0
    private var actingEnemySlotId: Int? = null
    private var battleEncounterCount = 0
    private var savedExploreHeroPos = Vec3.ZERO
    private var savedExploreHeroYaw = 0f
    private var savedExploreCamYaw = 0f
    private var savedExploreCamPos = Vec3.ZERO
    private var savedExploreCamLook = Vec3.ZERO
    private var battleArenaCenter = Vec3.ZERO
    private var battleInitiative: InitiativeType = InitiativeType.NEUTRAL
    private var battleFlow: BattleFlowState = BattleFlowState.INTRO
    private var actorSubState: ActorMoveSubState = ActorMoveSubState.RUN_TO_TARGET
    private var battleTimer = 0f
    private var battleTurnCount = 1
    private var heroIp = 40f
    private var heroIpSpeed = 9.8f
    private var heroAtkBuffTurns = 0
    private var heroDefBuffTurns = 0
    private var heroSpdBuffTurns = 0
    private var isBossBattle = false
    private var heroQueuedAction: BattleAction? = null
    private var heroQueuedSkill: SkillDef? = null
    private var heroActPhaseHits = 0
    private var heroFirstBackstabBonus = false
    private var victoryAnimElapsed = 0f
    private var victoryLandBurstDone = false
    private var battleVictoryResult: BattleVictoryResult? = null
    private val enemyDeathDuration = 1.75f
    private var pendingVictoryTransition = false
    private var pendingFleeTransition = false
    private var victoryDelayTimer = 0f
    private var autoBattleMode = AutoBattleMode.OFF
    private val autoBattleEnabled: Boolean
        get() = autoBattleMode != AutoBattleMode.OFF
    private var debugMonsterLevel = 1
    private var debugInfiniteMpSp = false
    private var autoAiDelayTimer = 0f
    private var battleBannerTimer = 0f
    private var battleBannerText = ""
        set(value) {
            field = value
            battleBannerTimer = if (value.isNotEmpty()) 2.15f else 0f
        }
    private var battleCancelFlashText = ""
    private var cancelFlashTimer = 0f
    private var battleLastDamageTimer = 0f
    private var battleLastDamageText = ""
        set(value) {
            field = value
            battleLastDamageTimer = if (value.isNotEmpty()) 1.35f else 0f
        }
    private var battleLastDamageToEnemy = true
    private var arenaPhaseHint = ""
    private var battleComboTimer = 0f
    private var battleComboCount = 0
        set(value) {
            field = value
            battleComboTimer = if (value > 0) 1.65f else 0f
        }
    private var battleComboDamage = 0

    // Cinematic Freeze -> Blur -> Shatter/Dissolve Battle Transition
    private var battleTransitionAlpha = 0f
    private var battleTransitionLabel = ""
    private var battleTransitionTimer = 0f
    private var battleTransitionDuration = 1.15f
    private var battleTransitionPhase: BattleTransitionPhase = BattleTransitionPhase.NONE
    private var battleBlurFactor = 0f
    private var battleShatterProgress = 0f
    private var pendingTransitionAction: (() -> Unit)? = null

    // Dynamic battlefield positions & knockback velocities
    private var heroHomePos = Vec3.ZERO
    private var actorDestPos = Vec3.ZERO
    private var heroKnockbackVel = Vec3.ZERO
    private var skirmishAngle = 0f
    private var skirmishDir = 1f
    // Concurrent non-blocking hero normal attack / dodge / miss state
    private var heroActMode: ActorActMode = ActorActMode.NONE
    private var heroNormalAction: BattleAction = BattleAction.COMBO
    private var heroNormalTargetSlotId: Int = 0
    private var heroNormalTimer: Float = 0f
    private var heroNormalStrikeDur: Float = 1.0f
    private var heroNormalHits: Int = 0
    private var heroLockedTargetPos: Vec3 = Vec3.ZERO
    private var heroDodgeOffset: Vec3 = Vec3.ZERO
    private var heroDodgeTimer: Float = 0f
    private var heroDodgeSideSign: Float = 1f
    private var heroDodgeLeanSign: Float = 1f
    private var heroDodgeDashYaw: Float = 0f
    private var heroDodgeFromPos: Vec3 = Vec3.ZERO
    private var heroDodgeToPos: Vec3 = Vec3.ZERO
    private var heroDodgeAttackerYaw: Float = 0f
    private val ULTRA_DODGE_DURATION: Float = 0.64f
    private var battleHadIceGlandDropThisFight: Boolean = false

    // Dramatic 3D spell casting, ACT-zone aura charging & darkening atmosphere
    private var battleDimFactor = 0f
    private var activeSpellSkill: SkillDef? = null
    private var activeSpellAnimT = 0f
    private var activeSpellStartPos = Vec3.ZERO
    private var activeSpellTargetPos = Vec3.ZERO
    private var activeSpellBurstTime = 0f
    private var chargeSparkAccum = 0f
    private var impactWaveAlpha = 0f
    private var impactWavePos = Vec3.ZERO
    private var impactWaveColor = Triple(1f, 0.78f, 0.36f)
    private var impactWaveScale = 1f
    private var heroSlashColorOverride: Triple<Float, Float, Float>? = null

    // Signature SP cinematic effects (shadow clones, giant sky sword, shattering circle, Akuma afterimages)
    private class HeroAfterimage(
        val pos: Vec3,
        val yawDeg: Float,
        val r: Float,
        val g: Float,
        val b: Float,
        var life: Float,
        val maxLife: Float,
    )
    private class EnemyAfterimage(
        val archetype: MonsterArchetype,
        val pos: Vec3,
        val yawDeg: Float,
        val r: Float,
        val g: Float,
        val b: Float,
        var life: Float,
        val maxLife: Float,
    )
    private val heroAfterimages = ArrayList<HeroAfterimage>()
    private val enemyAfterimages = ArrayList<EnemyAfterimage>()
    private var afterimageSpawnAccum = 0f
    private var spSkySwordTimer = 0f
    private var spSkySwordDuration = 1.15f
    private var spSkySwordPos = Vec3.ZERO
    private var spSkySwordColor = Triple(0.86f, 0.90f, 1.0f)
    private var spSkySwordScale = 1.1f
    private var spCircleTimer = 0f
    private var spCircleDuration = 1.65f
    private var spCirclePos = Vec3.ZERO
    private var spCircleColor = Triple(0.36f, 0.92f, 1.0f)
    private var spMagmaPillarTimer = 0f
    private var spMagmaPillarPos = Vec3.ZERO
    private var spActiveCloneFlashTimer = 0f
    private var spCloneTargetPos = Vec3.ZERO
    private var spCloneColor = Triple(0.75f, 0.32f, 1.0f)
    private var spCloneIndex = 0
    // Fúria do Dragão (sp_8, Lv 32): glowing ground fissures + erupting fire & cyan pillars + dragon spiral!
    private var spDragonFuryTimer = 0f
    private var spDragonFuryDuration = 2.45f
    private var spDragonFuryPos = Vec3.ZERO

    // Marvel vs Capcom style Super Flash freeze-frame cut-in state
    private var superCutInTimer = 0f
    private var superCutInDuration = 1.05f
    private var superCutInName = ""
    private var superCutInSubtitle = ""
    private var superCutInColorHex = 0xFFFF6D00L
    private var superCutInSecondaryHex = 0xFF7CE8FFL
    private var superCutInIsUltimate = false
    private var superCutInIsMagic = false
    private var superCutInIsLina = false
    private var superCutInIsRafah = false

    private enum class LinaAnimMove {
        IDLE_OR_RUN,
        COMBAT_STANCE,
        GUARD,
        DODGE_DASH,
        COMBO_DUAL_4HIT,
        CRIT_SCISSOR_GUILLOTINE,
        SP_BUMERANGUE,
        SP_CORTE_CAPOEIRA,
        SP_GRITO_RUBRO,
        SP_SOPRO_VITAL,
        MP_CAST_SPELL,
        HURT,
        KO,
        VICTORY_TWIRL,
    }
    private class LinaAfterimage(
        val pos: Vec3,
        val yawDeg: Float,
        val r: Float,
        val g: Float,
        val b: Float,
        var life: Float,
        val maxLife: Float,
    )
    private class DeferredLinaHit(
        var totalDmg: Int = 0,
        var didCancel: Boolean = false,
        var waitDelay: Float = 0f,
    )
    private class FloatingHeart(
        var pos: Vec3,
        val baseX: Float,
        val baseZ: Float,
        var life: Float,
        val maxLife: Float,
        val scale: Float,
        val phase: Float,
        val riseSpeed: Float,
        val r: Float,
        val g: Float,
        val b: Float,
    )

    // Deferred damage & defeat so ALL SP/MP animations finish every hit BEFORE HP drops or enemy dies!
    private class DeferredSlotHit(
        var totalDmg: Int = 0,
        var didCancel: Boolean = false,
        var elemRel: Int = 0,
        var burstColor: Triple<Float, Float, Float> = Triple(1f, 0.74f, 0.28f),
        var maxWaitDelay: Float = 0f,
        var maxActDelay: Float = 0f,
        var wasInActZone: Boolean = false,
        var lastHitLabel: String = "",
        var isPrimaryTarget: Boolean = false,
    )
    private var deferSpecialDamageActive = false
    private val deferredHeroHits = LinkedHashMap<Int, DeferredSlotHit>()
    private var deferredMonsterDamageToHero = 0
    private var deferredMonsterHitColor = Triple(1f, 0.5f, 0.2f)

    // Quest, Exit Wooden Door, Mysterious Old Man & Cutscene state
    private var initialSpectralWolves = 0
    private var oldManState: OldManState = OldManState.WAITING_AT_DOOR
    private var oldManPos = Vec3.ZERO
    private var oldManYaw = 0f
    private var oldManWalkPhase = 0f
    private var oldManPathIdx = 0
    private var oldManFade = 1f
    private var cutsceneMode: CutsceneMode = CutsceneMode.NONE
    private var cutsceneTimer = 0f
    private var doorOpenAngleDeg = 0f
    private var doorOpened = false
    private var doorDustSpawned = false
    private var showDoorThresholdOverlay = false
    private var dialogueSpeaker = ""
    private var dialogueText = ""
    private var dialogueSubtle = false
    private var dropBannerText = ""
    private var dropBannerTimer = 0f

    // Grotesque Grotto Zone behind the exit door + Giant Dryad Boss
    private var worldZone: WorldZone = WorldZone.LABYRINTH
    private var chestOpened = false
    private var chestLidAngleDeg = 0f
    private var dryadDefeated = false
    private var grottoRootsProgress = 0f
    private var grottoRootsDustDone = false
    private var grottoBossIntroActive = false
    private var saveBannerText = ""
    private var saveBannerTimer = 0f
    private val woodDebris = ArrayList<WoodDebris>()
    private val savePointPos = Vec3(-4.0f, 0f, 11.4f)
    private val chestPos = Vec3(4.8f, 0f, 10.6f)
    private val dryadStandPos = Vec3(0f, 0f, -4.6f)
    private val grottoExitDoorPos = Vec3(0f, 0f, -12.6f)
    private val worldForestNodePos = SettlementData.WORLD_FOREST_NODE
    private val worldCavernNodePos = SettlementData.WORLD_CAVERN_NODE
    private val highlandCavernExitNodePos = SettlementData.HIGHLAND_CAVERN_EXIT_NODE
    private val highlandVillageNodePos = SettlementData.HIGHLAND_VILLAGE_NODE
    private val highlandCityNodePos = SettlementData.HIGHLAND_CITY_NODE
    private var cavernChestOpened = false
    private var cavernChestLidAngleDeg = 0f
    private val openedCavernChestIds = HashSet<String>()
    private val cavernChestLidAngles = HashMap<String, Float>()
    private val activatedSwitchKeys = HashSet<String>()
    private val solvedCavernPuzzleIds = HashSet<String>()
    private val storyFlags = HashSet<String>()
    private var worldExitUnlocked = false
    private var activeShopState: ShopState? = null
    private var activeInnState: InnState? = null
    private var activeShopNpcRole: NpcRole? = null
    private var dialogueQueue: List<DialogueLine> = emptyList()
    private var dialogueQueueIdx = 0
    private var activeTalkNpcId: String? = null
    private var activeServiceNpcId: String? = null
    private var activeTalkFocusPos: Vec3 = Vec3.ZERO
    private val ambushSpawnIds = HashSet<Int>()
    private data class NpcRuntimeState(
        var pos: Vec3,
        var yaw: Float,
        var wpIndex: Int = 0,
        var waitTimer: Float = 0f,
        var walkPhase: Float = 0f,
        var moveNorm: Float = 0f,
        var spineYawDeg: Float = 0f,
        var headYawDeg: Float = 0f,
        var headPitchDeg: Float = 0f,
    )
    private val settlementNpcStates = HashMap<String, NpcRuntimeState>()
    private var linaJoined = false
    private var linaHp = 210
    private var linaMaxHp = 210
    private var linaSp = 85
    private var linaMaxSp = 140
    private var linaMp = 95
    private var linaMaxMp = 95
    private var linaLevel = 3
    private var linaPos = Vec3.ZERO
    private var linaHomePos = Vec3.ZERO
    private var linaYaw = PI.toFloat()
    private var linaWalkPhase = 0f
    private var linaMoveSpeedNorm = 0f
    private var linaIp = 28f
    private var linaIpSpeed = 8.4f
    private var linaInBattle = false
    private var linaActionTimer = 0f
    private var linaSlashAnimT = 0f
    private var linaHitFlash = 0f
    private var linaWeaponSummon = 0f       // 0f = vanished magically (unarmed exploration), 1f = materialized in hand!
    private var linaWeaponFxTimer = 0f      // Visual burst timer for golden-crimson summon / dismiss ring
    private var linaWeaponFxMode = 0        // +1 = summoning, -1 = dismissing
    private var linaWeaponHandWorld = Vec3.ZERO
    private var linaScissorSnapDeg = 18f    // Live opening angle between upper & lower scissor halves!
    private var linaSlashArcVis = 0f        // Golden-crimson 3D slash ribbon visibility
    private var linaAttackActive = false
    private var linaAttackElapsed = 0f
    private var linaAttackDuration = 0.88f
    private var linaAttackImpactDone = false
    private var linaAttackOriginPos = Vec3.ZERO
    private var linaAttackTargetPos = Vec3.ZERO
    private var linaAttackSkill: SkillDef? = null
    private var linaAttackAction: BattleAction? = null
    private var linaAttackTargetSlot: BattleEnemySlot? = null
    private var linaActMode: ActorActMode = ActorActMode.NONE
    private var linaActiveMove: LinaAnimMove = LinaAnimMove.COMBAT_STANCE
    private var linaAttackHitsDone = 0
    private var linaRetreatDestPos = Vec3.ZERO
    private var linaAfterimageAccum = 0f
    private var linaStepDustAccum = 0f
    private val linaAfterimages = ArrayList<LinaAfterimage>()
    private val linaVictoryHearts = ArrayList<FloatingHeart>()
    private var linaKissCycleCount: Int = 0
    private var linaChargeSparkAccum: Float = 0f
    private var linaDodgeOffset: Vec3 = Vec3.ZERO
    private var linaDodgeTimer: Float = 0f
    private var linaDodgeSideSign: Float = 1f
    private var linaDodgeLeanSign: Float = 1f
    private var linaDodgeDashYaw: Float = 0f
    private var linaDodgeFromPos: Vec3 = Vec3.ZERO
    private var linaDodgeToPos: Vec3 = Vec3.ZERO
    private var linaDodgeAttackerYaw: Float = 0f
    private var linaHurtTimer: Float = 0f
    private var linaHurtMaxTimer: Float = 0.36f
    private var linaHurtSideSign: Float = 1f
    private var linaGuardGlow: Float = 0f
    private var linaKnockbackVel: Vec3 = Vec3.ZERO
    private var linaJumpY: Float = 0f
    private var linaSpinYDeg: Float = 0f
    private var linaFlipXDeg: Float = 0f
    private var linaDualWield: Boolean = false
    private var linaWeaponThrown: Boolean = false
    private var linaBoomerangActive: Boolean = false
    private var linaBoomerangPos: Vec3 = Vec3.ZERO
    private var linaBoomerangSpinDeg: Float = 0f
    private var linaKickLegExtend: Float = 0f
    private var linaDoubleKickExtend: Float = 0f
    private var linaBackflipInitialized: Boolean = false
    private var linaBackflipStartPos: Vec3 = Vec3.ZERO
    private var linaBackflipAwayDir: Vec3 = Vec3(0f, 0f, 1f)
    private val linaSkirtUpperAngle = FloatArray(LinaBuilder.SKIRT_PANEL_COUNT) { 14f }
    private val linaSkirtUpperVel = FloatArray(LinaBuilder.SKIRT_PANEL_COUNT)
    private val linaSkirtLowerAngle = FloatArray(LinaBuilder.SKIRT_PANEL_COUNT) { 6f }
    private val linaSkirtLowerVel = FloatArray(LinaBuilder.SKIRT_PANEL_COUNT)
    private var linaSkirtLastTime: Float = -1f
    private var linaSkirtPrevSpinDeg: Float = 0f
    private var linaSkirtSwirlDeg: Float = 0f
    private var linaLeftSlashSwing: Float = 0f
    private var linaCastingMpSpell: Boolean = false
    private var linaScissorOrbitMode: Int = 0 // 0=held, 1=MP smooth orbit, 2=SP pulsing/flickering orbit
    private var linaScissorOrbitAngleDeg: Float = 0f
    private var lastVictoryAttacker: PartyActor = PartyActor.HERO
    private var linaPartyBuffFxTimer: Float = 0f
    private var linaPartyHealFxTimer: Float = 0f
    private val linaPartyFxDuration: Float = 1.45f
    private var linaKickWaveFxTimer: Float = 0f
    private var linaKickWaveFxPos: Vec3 = Vec3.ZERO
    private var linaComboSlashDir: Int = 0
    private var linaComboSlashTimer: Float = 0f
    private var linaComboSlashPos: Vec3 = Vec3.ZERO
    private var linaSpProgress: MutableMap<String, Float> = mutableMapOf()
    private var linaElementMastery: MutableMap<ElementType, Float> = mutableMapOf()
    private var linaMpDirectProgress: MutableMap<String, Float> = mutableMapOf()
    private var linaCrossFxTimer: Float = 0f
    private var linaCrossFxDuration: Float = 1.15f
    private var linaCrossFxPos: Vec3 = Vec3.ZERO
    private var linaGoldenWaveFxTimer: Float = 0f
    private var linaGoldenWaveFxDuration: Float = 1.25f
    private var linaGoldenWaveStartPos: Vec3 = Vec3.ZERO
    private var linaGoldenWaveTargetPos: Vec3 = Vec3.ZERO
    private var linaUltimateVfxTimer: Float = 0f
    private var linaUltimateVfxDuration: Float = 2.05f
    private var linaUltimateVfxPos: Vec3 = Vec3.ZERO
    private var linaCloneFlashTimer: Float = 0f
    private var linaCloneFlashPos: Vec3 = Vec3.ZERO
    private var linaCloneFlashAngleOffset: Float = 0f
    private val deferredLinaHits = LinkedHashMap<Int, DeferredLinaHit>()
    private var linaPendingSkill: SkillDef? = null
    private var linaPendingAction: BattleAction? = null
    private var linaPendingTargetSlotId = 0
    private var activeCommandActor: PartyActor = PartyActor.HERO
    private var isLinaRescueBattle = false
    private var pendingLinaPostRescueDialogue = false
    private var linaAtkBuffTurns = 0
    private var linaDefBuffTurns = 0
    private var linaSpdBuffTurns = 0
    private var linaCutsceneMonsters = ArrayList<MonsterEntity>()
    private var linaVictoryKissSparkDone = false
    private var linaVictoryTossDissolveDone = false
    private var linaVictoryLandBurstDone = false
    private var linaVictoryScissorTossY = 0f
    private var linaVictoryScissorSpin = 0f
    private var linaVictoryKissProgress = 0f

    // Rafah (Werewolf Brawler — Colossal Emerald Axe "Esmeralda" & Crimson Claws) & Debug Test Room state
    private enum class RafahAnimMove {
        IDLE_OR_RUN,
        COMBAT_STANCE,
        GUARD,
        DODGE_DASH,
        COMBO_AXE_3HIT,
        CRIT_ESMERALDA_CLEAVE,
        SP_FENDA_ESMERALDA,
        SP_GARRAS_CARMESIM,
        SP_SENTENCA_ESMERALDA,
        SP_RUGIDO_ALFA,
        SP_FRENESI_LUPINO,
        SP_JUIZO_ESMERALDA,
        MP_CAST_SPELL,
        HURT,
        KO,
        VICTORY_HOWL,
        VICTORY_LEVEL_UP,
    }
    private data class RafahPose(
        val pelvisDrop: Float = 0.08f,
        val lungeZ: Float = 0f,
        val pelvisTwist: Float = 0f,
        val pelvisRoll: Float = 0f,
        val chestPitch: Float = 12f,
        val chestTwist: Float = 0f,
        val headPitch: Float = -6f,
        val lThighPitch: Float = -34f,
        val lKneeBend: Float = 72f,
        val lHipRoll: Float = 11f,
        val lPawLift: Float = 0f,
        val rThighPitch: Float = -14f,
        val rKneeBend: Float = 54f,
        val rHipRoll: Float = -13f,
        val rPawLift: Float = 0f,
        val lShPitch: Float = -24f,
        val lShRoll: Float = 20f,
        val lElbow: Float = 42f,
        val rShPitch: Float = 14f,
        val rShRoll: Float = -16f,
        val rElbow: Float = 38f,
        val axePitch: Float = 62f,
        val axeRoll: Float = 12f,
        val axeYaw: Float = 0f,
    )
    private fun lerpRafahPose(a: RafahPose, b: RafahPose, tRaw: Float): RafahPose {
        val t = tRaw.coerceIn(0f, 1f)
        return RafahPose(
            pelvisDrop = lerp(a.pelvisDrop, b.pelvisDrop, t),
            lungeZ = lerp(a.lungeZ, b.lungeZ, t),
            pelvisTwist = lerp(a.pelvisTwist, b.pelvisTwist, t),
            pelvisRoll = lerp(a.pelvisRoll, b.pelvisRoll, t),
            chestPitch = lerp(a.chestPitch, b.chestPitch, t),
            chestTwist = lerp(a.chestTwist, b.chestTwist, t),
            headPitch = lerp(a.headPitch, b.headPitch, t),
            lThighPitch = lerp(a.lThighPitch, b.lThighPitch, t),
            lKneeBend = lerp(a.lKneeBend, b.lKneeBend, t),
            lHipRoll = lerp(a.lHipRoll, b.lHipRoll, t),
            lPawLift = lerp(a.lPawLift, b.lPawLift, t),
            rThighPitch = lerp(a.rThighPitch, b.rThighPitch, t),
            rKneeBend = lerp(a.rKneeBend, b.rKneeBend, t),
            rHipRoll = lerp(a.rHipRoll, b.rHipRoll, t),
            rPawLift = lerp(a.rPawLift, b.rPawLift, t),
            lShPitch = lerp(a.lShPitch, b.lShPitch, t),
            lShRoll = lerp(a.lShRoll, b.lShRoll, t),
            lElbow = lerp(a.lElbow, b.lElbow, t),
            rShPitch = lerp(a.rShPitch, b.rShPitch, t),
            rShRoll = lerp(a.rShRoll, b.rShRoll, t),
            rElbow = lerp(a.rElbow, b.rElbow, t),
            axePitch = lerp(a.axePitch, b.axePitch, t),
            axeRoll = lerp(a.axeRoll, b.axeRoll, t),
            axeYaw = lerp(a.axeYaw, b.axeYaw, t),
        )
    }
    private fun easeInPow(t: Float, p: Float): Float = t.coerceIn(0f, 1f).let { x ->
        if (p == 2f) x * x else if (p == 3f) x * x * x else x * x * x * x
    }
    private fun easeOutPow(t: Float, p: Float): Float = 1f - easeInPow(1f - t, p)
    private fun smooth01(t: Float): Float = t.coerceIn(0f, 1f).let { x -> x * x * (3f - 2f * x) }
    private class RafahAfterimage(
        val pos: Vec3,
        val yawDeg: Float,
        val r: Float,
        val g: Float,
        val b: Float,
        var life: Float,
        val maxLife: Float,
    )
    private var rafahJoined = false
    private var rafahInBattle = false
    private var rafahHp = 680
    private var rafahMaxHp = 680
    private var rafahSp = 180
    private var rafahMaxSp = 180
    private var rafahMp = 150
    private var rafahMaxMp = 150
    private var rafahLevel = 24
    private var rafahPos = Vec3.ZERO
    private var rafahHomePos = Vec3.ZERO
    private var rafahYaw = PI.toFloat()
    private var rafahWalkPhase = 0f
    private var rafahMoveSpeedNorm = 0f
    private var rafahRunStyle = 0 // 0 = dragging axe low leaning back, 1 = axe strapped on back running on all fours
    private var rafahIp = 34f
    private var rafahIpSpeed = 10.4f
    private var rafahActionTimer = 0f
    private var rafahSlashAnimT = 0f
    private var rafahHitFlash = 0f
    private var rafahHurtTimer = 0f
    private var rafahHurtMaxTimer = 0.36f
    private var rafahHurtSideSign = 1f
    private var rafahGuardGlow = 0f
    private var rafahKnockbackVel = Vec3.ZERO
    private var rafahJumpY = 0f
    private var rafahSpinYDeg = 0f
    private var rafahFlipXDeg = 0f
    private var rafahAttackActive = false
    private var rafahAttackElapsed = 0f
    private var rafahAttackDuration = 1.0f
    private var rafahAttackHitsDone = 0
    private var rafahAttackOriginPos = Vec3.ZERO
    private var rafahAttackTargetPos = Vec3.ZERO
    private var rafahRetreatDestPos = Vec3.ZERO
    private var rafahAttackSkill: SkillDef? = null
    private var rafahAttackAction: BattleAction? = null
    private var rafahAttackTargetSlot: BattleEnemySlot? = null
    private var rafahActMode: ActorActMode = ActorActMode.NONE
    private var rafahActiveMove: RafahAnimMove = RafahAnimMove.COMBAT_STANCE
    private var rafahRedEyes = false
    private var rafahAxePlanted = false
    private var rafahAxeOnBack = false
    private var rafahAxePlantedPos = Vec3.ZERO
    private var rafahCastingMpSpell = false
    private var rafahCastingSp = false
    private var rafahPendingSkill: SkillDef? = null
    private var rafahPendingAction: BattleAction? = null
    private var rafahPendingTargetSlotId: Int = 0
    private var rafahChargeSparkAccum: Float = 0f
    private var rafahAxeSmearTimer = 0f
    private var rafahAxeSmearPos = Vec3.ZERO
    private var rafahAxeSmearYaw = 0f
    private var rafahAxeSmearTiltX = -14f
    private var rafahAxeSmearTiltZ = 0f
    private var rafahAxeSmearScale = 2.05f
    private var rafahClawFxTimer = 0f
    private var rafahClawFxPos = Vec3.ZERO
    private var rafahClawFxYaw = 0f
    private var rafahClawFxComboIdx = 0
    private var rafahEmeraldPillarTimer = 0f
    private var rafahEmeraldPillarPos = Vec3.ZERO
    private var rafahRoarFxTimer = 0f
    private var rafahAfterimageAccum = 0f
    private val rafahAfterimages = ArrayList<RafahAfterimage>()
    private var rafahDodgeOffset = Vec3.ZERO
    private var rafahDodgeTimer = 0f
    private var rafahDodgeSideSign = 1f
    private var rafahDodgeLeanSign = 1f
    private var rafahDodgeDashYaw = 0f
    private var rafahDodgeFromPos = Vec3.ZERO
    private var rafahDodgeToPos = Vec3.ZERO
    private var rafahDodgeAttackerYaw = 0f
    private var rafahAtkBuffTurns = 0
    private var rafahDefBuffTurns = 0
    private var rafahSpdBuffTurns = 0
    private var rafahVictoryLandBurstDone = false
    private var rafahVictoryHowlBurstDone = false
    private var rafahSpProgress: MutableMap<String, Float> = mutableMapOf()
    private var rafahElementMastery: MutableMap<ElementType, Float> = mutableMapOf()
    private var rafahMpDirectProgress: MutableMap<String, Float> = mutableMapOf()
    private val deferredRafahHits = LinkedHashMap<Int, DeferredLinaHit>()

    // Debug-only Test Room (Lv. 99 Frogs — low damage + Straw Dummy Training Boss)
    private val testRoomMonsters = ArrayList<MonsterEntity>()
    private var isTestRoomBattle = false
    private var dummyAttackedThisRound = false
    private var dummyIdleActionsCount = 0
    private var dummyExploding = false
    private val CAVERN_BONUS_LEVEL = 5

    private fun isStrawDummyBattle(): Boolean =
        battleEnemies.any { it.entity.archetype == MonsterArchetype.STRAW_DUMMY }

    private fun livingPartyCount(): Int =
        (if (stats.hp > 0) 1 else 0) +
            (if (linaInBattle && linaHp > 0) 1 else 0) +
            (if (rafahInBattle && rafahHp > 0) 1 else 0)

    private fun triggerStrawDummyFullHeal(slot: BattleEnemySlot) {
        if (dummyExploding) return
        slot.entity.hp = slot.entity.maxHp
        slot.entity.alive = true
        slot.deathTimer = 0f
        slot.deathDustSpawned = false
        slot.entity.defeatScale = 1.0f
        slot.queuedIsSkill = true
        slot.queuedSkill = RpgCatalog.enemyFullHealSkill
        slot.queuedActionLabel = "Cura Total"
        slot.stunTurns = 0
        slot.stunTimer = 0f
        slot.ipStallTimer = 0f
        slot.missStunIndicator = false
        if (slot.actMode == ActorActMode.MISS_STUN) slot.actMode = ActorActMode.NONE
        triggerImpactWave(slot.entity.pos, 0.28f, 0.96f, 0.56f)
        spawnBurst(slot.entity.pos + Vec3(0f, 1.45f, 0f), 28, 0.28f, 0.96f, 0.56f)
        spawnBurst(slot.entity.pos + Vec3(0f, 1.45f, 0f), 14, 0.98f, 0.86f, 0.28f)
        audioEngine?.playBuff()
        battleLastDamageText = "+${slot.entity.maxHp}"
        battleLastDamageToEnemy = true
        battleCancelFlashText = "CURA TOTAL!"
        battleBannerText = "Boneco de Palha usou Cura Total! (100% PV)"
        cancelFlashTimer = 1.25f
        emitHudSnapshot()
    }

    private fun onDummyDamagedByParty(slot: BattleEnemySlot) {
        if (dummyExploding) return
        dummyIdleActionsCount = 0
        dummyAttackedThisRound = true
        if (slot.entity.hp <= 0) {
            triggerStrawDummyFullHeal(slot)
        }
    }

    private fun onPartyNonAttackActionAgainstDummy() {
        if (!isStrawDummyBattle() || dummyExploding || pendingVictoryTransition) return
        dummyIdleActionsCount++
        val needed = livingPartyCount().coerceAtLeast(1)
        if (dummyIdleActionsCount >= needed) {
            triggerStrawDummySelfDestruct()
        } else {
            battleBannerText = "Boneco de Palha: sem ataques ($dummyIdleActionsCount/$needed)"
        }
    }

    private fun triggerStrawDummySelfDestruct() {
        if (dummyExploding) return
        val dummy = battleEnemies.firstOrNull { it.entity.archetype == MonsterArchetype.STRAW_DUMMY } ?: return
        dummyExploding = true
        dummy.entity.hp = 0
        dummy.entity.alive = false
        dummy.deathTimer = 1.45f
        dummy.deathDustSpawned = false
        dummy.entity.defeatScale = 1.0f
        dummy.stunTurns = 0
        dummy.queuedIsSkill = false
        dummy.queuedSkill = null
        spawnWoodExplosion(dummy.entity.pos, 54)
        spawnBurst(dummy.entity.pos + Vec3(0f, 1.35f, 0f), 44, 1.0f, 0.72f, 0.18f)
        spawnBurst(dummy.entity.pos + Vec3(0f, 1.55f, 0f), 28, 1.0f, 0.34f, 0.10f)
        spawnDust(dummy.entity.pos + Vec3(0f, 0.12f, 0f), 22, 0.90f, 0.76f, 0.42f)
        triggerImpactWave(dummy.entity.pos, 1.0f, 0.56f, 0.16f)
        screenShake = 1.0f
        audioEngine?.playMonsterDie(MonsterArchetype.STRAW_DUMMY, isBoss = true)
        battleCancelFlashText = "BOOM!"
        battleLastDamageText = "EXPLODIU!"
        battleLastDamageToEnemy = true
        battleBannerText = "1 turno sem ataques! Boneco de Palha EXPLODIU!"
        cancelFlashTimer = 1.6f
        pendingVictoryTransition = true
        victoryDelayTimer = 1.65f
        emitHudSnapshot()
    }

    // Physical 3D ground drops (ejected from dissolving monsters & treasure chests)
    private val groundDrops = ArrayList<GroundDropEntity>()
    private val pendingBattleDrops = ArrayList<GroundDropEntity>()
    private val battleDissolveDrops = ArrayList<GroundDropEntity>()
    private var nextDropId = 1
    private var portalCooldown = 0f
    private var lastVictoryDropOrigin = Vec3.ZERO

    private fun zoneBaseMonsterLevel(archetype: MonsterArchetype): Int = when {
        archetype == MonsterArchetype.DRYAD_CORE ||
            archetype == MonsterArchetype.DRYAD_LEFT_ARM ||
            archetype == MonsterArchetype.DRYAD_RIGHT_ARM -> 5
        worldZone == WorldZone.CAVERN -> when (currentCavernFloor) {
            1 -> 8
            2 -> 12
            else -> 16
        }
        archetype == MonsterArchetype.STALKER -> 1
        archetype == MonsterArchetype.SPECTRAL_WOLF -> 2
        archetype == MonsterArchetype.BRUTE -> 3
        archetype == MonsterArchetype.WRAITH -> 3
        else -> 1
    }

    private fun effectiveMonsterLevel(baseLevel: Int = if (worldZone == WorldZone.CAVERN) when (currentCavernFloor) { 1 -> 8; 2 -> 12; else -> 16 } else 1): Int =
        (baseLevel + (debugMonsterLevel - 1).coerceAtLeast(0))
            .coerceIn(1, RpgCatalog.MAX_HERO_LEVEL)

    private val fogR = 0.068f
    private val fogG = 0.106f
    private val fogB = 0.095f
    private val fogDensity = 0.044f

    // Settings, Beach Opening Story & Nocturnal Wildlife state
    private var activeSettings: GameSettings = GameSettings()
    private var surfaceAspect: Float = 1.777f
    private var fpsSmooth: Float = 60f
    private var heroHasSword: Boolean = true
    private var heroLyingPitchDeg: Float = 0f
    private var heroLyingDropY: Float = 0f
    private var heroDizzyRollDeg: Float = 0f
    private var storyFadeAlpha: Float = 0f
    private var storyFlashbackSepia: Float = 0f
    private var storyCaptionText: String = ""
    private var storySubtitleText: String = ""
    private var beachSwordPickedUp: Boolean = true
    private var beachSwordBurstDone: Boolean = false
    private var flashbackBounce1Done: Boolean = false
    private var flashbackBounce2Done: Boolean = false
    private var flashbackCrashDone: Boolean = false
    private var useOpeningPoseOverride: Boolean = false
    private var skipHeroForFpv: Boolean = false
    private val beachStartPos = Vec3(-6.2f, 0f, -0.8f)
    private val beachSwordPos = Vec3(-2.8f, 0f, -1.1f)
    private val beachGatePos = Vec3(17.8f, 0f, -1.5f)
    private var onRenderScaleChanged: ((Float) -> Unit)? = null
    private var onLoadingProgress: ((Float, Boolean) -> Unit)? = null
    private var worldInitialized: Boolean = false
    @Volatile
    private var latestRecoverySnapshot: SavedGameData? = null
    private var lastRecoverySnapshotMs: Long = 0L
    private var lastRecoveryZone: WorldZone? = null
    private var lastRecoveryPhase: GamePhase? = null
    @Volatile private var assetsReady: Boolean = false
    @Volatile private var assetLoadProgress: Float = 0f
    private var loadStage: Int = 0
    private var framesSinceReady: Int = 0
    private var lastSentRenderScale: Float = 1.0f

    fun attachRenderScaleCallback(cb: (Float) -> Unit) {
        onRenderScaleChanged = cb
    }

    fun attachLoadingProgressCallback(cb: (Float, Boolean) -> Unit) {
        onLoadingProgress = cb
        cb(assetLoadProgress, assetsReady)
    }

    fun enqueueStart() { commands.add(GlCommand.StartGame) }
    fun enqueueStartStory() { commands.add(GlCommand.StartStoryIntro) }
    fun enqueueSkipOpening() { commands.add(GlCommand.SkipOpeningCutscene) }
    fun enqueueApplySettings(settings: GameSettings) { commands.add(GlCommand.ApplySettings(settings)) }
    fun enqueueContinueSaved() { commands.add(GlCommand.ContinueSavedGame) }
    fun enqueueSaveToSlot(slot: Int) { commands.add(GlCommand.SaveToSlot(slot)) }
    fun enqueueLoadFromSlot(slot: Int) { commands.add(GlCommand.LoadFromSlot(slot)) }
    fun enqueueDeleteSaveSlot(slot: Int) { commands.add(GlCommand.DeleteSaveSlot(slot)) }
    fun enqueueRestoreAutoResume() { commands.add(GlCommand.RestoreAutoResume) }
    fun getRecoverySnapshot(): SavedGameData? = latestRecoverySnapshot
    fun enqueueEnterGrotto() { commands.add(GlCommand.EnterGrotto) }
    fun enqueueRestart() { commands.add(GlCommand.RestartGame) }
    fun enqueuePrimaryAction() { commands.add(GlCommand.PrimaryAction) }
    fun enqueueBattleAction(action: BattleAction) { commands.add(GlCommand.SelectBattleAction(action)) }
    fun enqueueBattleSkill(skillId: String) { commands.add(GlCommand.SelectBattleSkill(skillId)) }
    fun enqueueSelectBattleTarget(slotId: Int) { commands.add(GlCommand.SelectBattleTarget(slotId)) }
    fun enqueueCycleBattleTarget(delta: Int) { commands.add(GlCommand.CycleBattleTarget(delta)) }
    fun enqueueConfirmVictory() { commands.add(GlCommand.ConfirmBattleVictory) }
    fun enqueueTogglePause() { commands.add(GlCommand.TogglePause) }
    fun enqueueToggleAutoBattle() { commands.add(GlCommand.ToggleAutoBattle) }
    fun enqueueCameraNudge(deltaRad: Float) { commands.add(GlCommand.CameraNudge(deltaRad)) }
    fun enqueueRecenterCamera() { commands.add(GlCommand.RecenterCamera) }
    fun enqueueDismissDoorOverlay() { commands.add(GlCommand.DismissDoorOverlay) }
    fun enqueueUseConsumable(itemId: String) { commands.add(GlCommand.UseConsumable(itemId)) }
    fun enqueueUseSkillInMenu(skillId: String) { commands.add(GlCommand.UseSkillOutOfBattle(skillId)) }
    fun enqueueEquipGear(slot: EquipSlot, itemId: String?) { commands.add(GlCommand.EquipGear(slot, itemId)) }
    fun enqueueDebugSelectStage(stage: DebugStage) { commands.add(GlCommand.DebugSelectStage(stage)) }
    fun enqueueDebugTeleport(target: DebugTeleport) { commands.add(GlCommand.DebugTeleportTo(target)) }
    fun enqueueDebugKillAllMonsters() { commands.add(GlCommand.DebugKillAllMonsters) }
    fun enqueueDebugRespawnMonsters() { commands.add(GlCommand.DebugRespawnMonsters) }
    fun enqueueDebugGrantAllDrops() { commands.add(GlCommand.DebugGrantAllDrops) }
    fun enqueueDebugMaxLevelSkills() { commands.add(GlCommand.DebugMaxLevelSkills) }
    fun enqueueDebugLevelUp(amount: Int = 10) { commands.add(GlCommand.DebugLevelUpBy(amount)) }
    fun enqueueDebugMonsterLevelUp(amount: Int = 10) { commands.add(GlCommand.DebugMonsterLevelUpBy(amount)) }
    fun enqueueDebugResetMonsterLevel() { commands.add(GlCommand.DebugResetMonsterLevel) }
    fun enqueueDebugToggleInfiniteMpSp() { commands.add(GlCommand.DebugToggleInfiniteMpSp) }
    fun enqueueDebugRestoreAll() { commands.add(GlCommand.DebugRestoreAll) }
    fun enqueueDebugOpenDoor() { commands.add(GlCommand.DebugOpenDoor) }
    fun enqueueDebugWinBattle() { commands.add(GlCommand.DebugWinBattle) }
    fun enqueueDebugSetFieldLeader(actor: PartyActor) { commands.add(GlCommand.DebugSetFieldLeader(actor)) }
    fun enqueueTapWorld(normX: Float, normY: Float) { commands.add(GlCommand.TapWorld(normX, normY)) }
    fun enqueueShopBuy(offerId: String) { commands.add(GlCommand.ShopBuy(offerId)) }
    fun enqueueShopSellEquip(equipId: String) { commands.add(GlCommand.ShopSellEquip(equipId)) }
    fun enqueueShopSellDrop(dropId: String) { commands.add(GlCommand.ShopSellDrop(dropId)) }
    fun enqueueCloseShop() { commands.add(GlCommand.CloseShop) }
    fun enqueueConfirmInnRest() { commands.add(GlCommand.ConfirmInnRest) }
    fun enqueueCloseInn() { commands.add(GlCommand.CloseInn) }
    fun enqueueAdvanceDialogue() { commands.add(GlCommand.AdvanceDialogue) }

    private fun inBattlePhase(): Boolean = phase == GamePhase.BATTLE_INTRO || phase == GamePhase.BATTLE
    private fun livingEnemySlots(): List<BattleEnemySlot> = battleEnemies.filter { !it.isDefeated }
    private fun selectedEnemySlot(): BattleEnemySlot? =
        battleEnemies.firstOrNull { it.slotId == selectedEnemySlotId && !it.isDefeated }
            ?: livingEnemySlots().firstOrNull()
            ?: battleEnemies.firstOrNull()
    private fun actingEnemySlot(): BattleEnemySlot? =
        actingEnemySlotId?.let { id -> battleEnemies.firstOrNull { it.slotId == id } } ?: selectedEnemySlot()
    private fun ensureValidTarget() {
        val cur = battleEnemies.firstOrNull { it.slotId == selectedEnemySlotId && !it.isDefeated }
        if (cur == null) {
            selectedEnemySlotId = livingEnemySlots().firstOrNull()?.slotId ?: 0
        }
    }
    private fun restoreExplorationState() {
        heroPos = savedExploreHeroPos
        heroYaw = savedExploreHeroYaw
        heroPrevYaw = savedExploreHeroYaw
        camYaw = savedExploreCamYaw
        camPos = savedExploreCamPos
        camLook = savedExploreCamLook
        heroVel = Vec3.ZERO
        heroKnockbackVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        heroTurnVel = 0f
        heroBankRoll = 0f
        battleEnemies.clear()
        battleMapLeader = null
        actingEnemySlotId = null
        selectedEnemySlotId = 0
        activeSpellSkill = null
        activeSpellBurstTime = 0f
        battleDimFactor = 0f
        heroDodgeOffset = Vec3.ZERO
        heroDodgeTimer = 0f
        heroAfterimages.clear()
        enemyAfterimages.clear()
        linaAfterimages.clear()
        linaDodgeOffset = Vec3.ZERO
        linaDodgeTimer = 0f
        linaActMode = ActorActMode.NONE
        linaActiveMove = LinaAnimMove.COMBAT_STANCE
        linaCrossFxTimer = 0f
        linaGoldenWaveFxTimer = 0f
        linaUltimateVfxTimer = 0f
        linaCloneFlashTimer = 0f
        linaJumpY = 0f; linaSpinYDeg = 0f; linaFlipXDeg = 0f
        deferredLinaHits.clear()
        spDragonFuryTimer = 0f
        superCutInTimer = 0f
        superCutInIsLina = false
        superCutInIsRafah = false
        rafahAfterimages.clear()
        rafahDodgeOffset = Vec3.ZERO
        rafahDodgeTimer = 0f
        rafahActMode = ActorActMode.NONE
        rafahActiveMove = RafahAnimMove.COMBAT_STANCE
        rafahAttackActive = false
        rafahRedEyes = false
        rafahAxePlanted = false
        rafahAxeOnBack = false
        rafahCastingMpSpell = false
        rafahCastingSp = false
        rafahPendingSkill = null
        rafahPendingAction = null
        rafahJumpY = 0f; rafahSpinYDeg = 0f; rafahFlipXDeg = 0f
        deferredRafahHits.clear()
        isTestRoomBattle = false
        pendingFleeTransition = false
        pendingVictoryTransition = false
        heroQueuedAction = null
        heroQueuedSkill = null
        heroActMode = ActorActMode.NONE
        activeCommandActor = PartyActor.HERO
        battleFlow = BattleFlowState.INTRO
        battleTimer = 0f
        hitStopTimer = 0f
        deferSpecialDamageActive = false
        deferredHeroHits.clear()
        deferredMonsterDamageToHero = 0
    }

    private fun damp(current: Float, target: Float, lambda: Float, dt: Float): Float =
        lerp(current, target, 1f - exp(-lambda * dt))

    private fun dampVec(current: Vec3, target: Vec3, lambda: Float, dt: Float): Vec3 {
        val t = 1f - exp(-lambda * dt)
        return Vec3(
            lerp(current.x, target.x, t),
            lerp(current.y, target.y, t),
            lerp(current.z, target.z, t),
        )
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(fogR, fogG, fogB, 1f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)

        // Defer heavy shader compilation & procedural mesh building out of onSurfaceCreated
        // so the very first eglSwapBuffers completes in milliseconds and never stalls SurfaceSyncGroup.
        loadStage = 0
        assetsReady = false
        assetLoadProgress = 0f
        framesSinceReady = 0
        if (!worldInitialized) {
            lastSentRenderScale = 1.0f
            resetWorld(newSeed = false, startInTitle = (phase == GamePhase.TITLE))
            worldInitialized = true
        } else {
            // Preserve current renderScale across EGL context rebuilds to avoid redundant surface resizes
            lastSentRenderScale = activeSettings.renderScale
        }
        onLoadingProgress?.invoke(0f, false)
        lastFrameNanos = System.nanoTime()
    }

    private fun adaptiveVerticalFov(baseVerticalFovDeg: Float, aspect: Float): Float {
        val safeAspect = aspect.coerceAtLeast(0.40f)
        if (safeAspect >= 1.45f) return baseVerticalFovDeg
        // Keep horizontal field of view comfortable when resized into square, split-screen, or portrait windows
        val targetHalfHorizRad = Math.toRadians((baseVerticalFovDeg * 0.78f).toDouble())
        val vFovRad = 2.0 * kotlin.math.atan(kotlin.math.tan(targetHalfHorizRad) / safeAspect)
        return Math.toDegrees(vFovRad).toFloat().coerceIn(baseVerticalFovDeg, 90f)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        surfaceAspect = if (height > 0) width.toFloat() / height.toFloat() else 1.777f
        val fov = adaptiveVerticalFov(52f, surfaceAspect)
        Matrix.perspectiveM(projMatrix, 0, fov, surfaceAspect, 0.25f, activeSettings.farDrawDistance)
    }

    private fun resetWorld(newSeed: Boolean, startInTitle: Boolean) {
        if (newSeed) {
            labyrinthSeed += 17
            labyrinth = ForestLabyrinth(seed = labyrinthSeed)
        }
        cachedMapGrid = labyrinth.walls.toList()
        stats = PlayerStats().withRecomputedGear(preserveFullRatios = true)
        heroPos = labyrinth.heroSpawn
        heroVel = Vec3.ZERO
        // Bottom entrance faces North (-Z) into the forest labyrinth
        heroYaw = PI.toFloat()
        heroPrevYaw = heroYaw
        heroTurnVel = 0f
        heroBankRoll = 0f
        camYaw = heroYaw
        camYawVel = 0f
        camSafeDist = 5.8f
        heroWalkPhase = 0f
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        heroBreathPhase = 0f
        heroHitFlash = 0f
        heroHurtTimer = 0f
        heroHurtSideSign = 1f
        linaHurtTimer = 0f
        linaHurtSideSign = 1f
        linaDoubleKickExtend = 0f
        linaBackflipInitialized = false
        rafahHurtTimer = 0f
        rafahHurtSideSign = 1f
        heroGuardGlow = 0f
        heroSlashVisible = 0f
        enemySlashVisible = 0f
        swordDrawnBlend = 0f
        swordDrawReach = 0f
        heroActiveMove = HeroAnimMove.IDLE_OR_RUN
        heroActionAnimT = 0f
        heroAnimator.reset()
        heroKnockbackVel = Vec3.ZERO
        heroActMode = ActorActMode.NONE
        heroNormalTimer = 0f
        heroNormalHits = 0
        heroDodgeOffset = Vec3.ZERO
        heroDodgeTimer = 0f
        heroAfterimages.clear()
        enemyAfterimages.clear()
        linaAfterimages.clear()
        linaDodgeOffset = Vec3.ZERO
        linaDodgeTimer = 0f
        linaActMode = ActorActMode.NONE
        linaActiveMove = LinaAnimMove.COMBAT_STANCE
        linaCrossFxTimer = 0f
        linaGoldenWaveFxTimer = 0f
        linaUltimateVfxTimer = 0f
        linaCloneFlashTimer = 0f
        linaJumpY = 0f; linaSpinYDeg = 0f; linaFlipXDeg = 0f
        deferredLinaHits.clear()
        spDragonFuryTimer = 0f
        superCutInTimer = 0f
        superCutInIsLina = false
        deferSpecialDamageActive = false
        deferredHeroHits.clear()
        deferredMonsterDamageToHero = 0
        capeAngleX.fill(0.18f); capeVelX.fill(0f)
        capeAngleZ.fill(0f); capeVelZ.fill(0f)
        damageFlashAlpha = 0f
        screenShake = 0f
        hitStopTimer = 0f
        battleMapLeader = null
        battleEnemies.clear()
        selectedEnemySlotId = 0
        actingEnemySlotId = null
        battleEncounterCount = 0
        battleDimFactor = 0f
        activeSpellSkill = null
        activeSpellAnimT = 0f
        activeSpellBurstTime = 0f
        impactWaveAlpha = 0f
        heroSlashColorOverride = null
        heroAtkBuffTurns = 0
        heroDefBuffTurns = 0
        heroSpdBuffTurns = 0
        pendingVictoryTransition = false
        pendingFleeTransition = false
        victoryDelayTimer = 0f
        autoAiDelayTimer = 0f
        battleTransitionTimer = 0f
        battleTransitionAlpha = 0f
        battleTransitionLabel = ""
        battleTransitionPhase = BattleTransitionPhase.NONE
        battleBlurFactor = 0f
        battleShatterProgress = 0f
        pendingTransitionAction = null
        isBossBattle = false
        battleTransitionAlpha = 0f
        battleTransitionTimer = 0f
        battleTransitionLabel = ""
        pendingTransitionAction = null
        worldZone = WorldZone.LABYRINTH
        fieldLeader = PartyActor.HERO
        chestOpened = false
        chestLidAngleDeg = 0f
        cavernChestOpened = false
        cavernChestLidAngleDeg = 0f
        dryadDefeated = false
        grottoRootsProgress = 0f
        grottoRootsDustDone = false
        grottoBossIntroActive = false
        saveBannerText = ""
        saveBannerTimer = 0f
        woodDebris.clear()
        particles.clear()
        groundDrops.clear()
        pendingBattleDrops.clear()
        battleDissolveDrops.clear()
        nextDropId = 1
        portalCooldown = 0f

        // Reset quest, Old Man & exit door state
        oldManState = OldManState.WAITING_AT_DOOR
        oldManPos = labyrinth.oldManHomePos
        oldManYaw = 0f // Facing South (+Z) toward approaching player
        oldManWalkPhase = 0f
        oldManPathIdx = 0
        oldManFade = 1f
        cutsceneMode = CutsceneMode.NONE
        cutsceneTimer = 0f
        doorOpenAngleDeg = 0f
        doorOpened = false
        doorDustSpawned = false
        showDoorThresholdOverlay = false
        dialogueSpeaker = ""
        dialogueText = ""
        dialogueSubtle = false
        dropBannerText = ""
        dropBannerTimer = 0f

        monsters.clear()
        labyrinth.monsterSpawns.forEachIndexed { idx, (type, startPos, wps) ->
            val initYaw = if (wps.size >= 2) yawFromDir(wps[1].x - startPos.x, wps[1].z - startPos.z) else 0f
            monsters.add(MonsterEntity(idx, type, startPos, initYaw, wps))
        }
        initialSpectralWolves = monsters.count { it.archetype == MonsterArchetype.SPECTRAL_WOLF }
        initCavernMonsters()

        fireflies.clear()
        for (i in 0 until 54) {
            val fx = hashFloat(i * 31 + 3) * labyrinth.worldWidth
            val fz = hashFloat(i * 59 + 11) * labyrinth.worldDepth
            val fy = 0.7f + hashFloat(i * 19 + 7) * 2.8f
            fireflies.add(AmbientFirefly(Vec3(fx, fy, fz), hashFloat(i * 13) * 6.28f, 0.6f + hashFloat(i * 23) * 0.9f, 0.45f + hashFloat(i * 41) * 0.85f))
        }

        phase = if (startInTitle) GamePhase.TITLE else GamePhase.EXPLORE
        emitHudSnapshot()
    }

    override fun onDrawFrame(gl: GL10?) {
        if (!assetsReady) {
            GLES30.glClearColor(fogR, fogG, fogB, 1f)
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
            stepAssetLoading()
            lastFrameNanos = System.nanoTime()
            return
        }

        val now = System.nanoTime()
        val rawDt = if (lastFrameNanos == 0L) 0.016f else (now - lastFrameNanos) * 1e-9f
        lastFrameNanos = now
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        if (rawDt > 0.0005f) {
            val instFps = (1f / rawDt).coerceIn(1f, 120f)
            fpsSmooth = fpsSmooth * 0.90f + instFps * 0.10f
        }

        processCommands()
        framesSinceReady = (framesSinceReady + 1).coerceAtMost(60)
        if (framesSinceReady >= 4 && abs(activeSettings.renderScale - lastSentRenderScale) > 0.01f) {
            lastSentRenderScale = activeSettings.renderScale
            onRenderScaleChanged?.invoke(lastSentRenderScale)
        }
        updateSimulation(dt)
        renderScene()

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.042f) {
            hudEmitAccum = 0f
            emitHudSnapshot()
        }
    }

    private fun stepAssetLoading() {
        when (loadStage) {
            0 -> {
                // First frame swaps an immediate cleared buffer to satisfy SurfaceSyncGroup within < 10ms.
                loadStage = 1
                assetLoadProgress = 0.04f
            }
            1 -> {
                litShader = LitShaderProgram()
                unlitShader = UnlitEffectShader()
                loadStage = 2
                assetLoadProgress = 0.16f
            }
            2 -> {
                heroMeshes = HeroBuilder.build()
                loadStage = 3
                assetLoadProgress = 0.28f
            }
            3 -> {
                envMeshes = EnvironmentBuilder.buildAll(labyrinth.tileSize)
                loadStage = 4
                assetLoadProgress = 0.44f
            }
            4 -> {
                monsterMeshes = MonsterBuilder.buildAll()
                loadStage = 5
                assetLoadProgress = 0.60f
            }
            5 -> {
                oldManMeshes = NpcBuilder.buildOldMan()
                dryadMeshes = DryadBuilder.build()
                loadStage = 6
                assetLoadProgress = 0.72f
            }
            6 -> {
                spellVfxMeshes = SpellVfxBuilder.build()
                dropMeshes = DropPickupBuilder.buildAll()
                loadStage = 7
                assetLoadProgress = 0.82f
            }
            7 -> {
                worldCavernMeshes = WorldAndCavernBuilder.buildAll(cavernMap.tileSize)
                settlementMeshes = SettlementBuilder.buildAll()
                interiorMeshes = InteriorBuilder.buildAll()
                npcMeshes = NpcBuilder.buildAll()
                highlandMeshes = HighlandWorldMapBuilder.buildAll()
                linaMeshes = LinaBuilder.build()
                rafahMeshes = RafahBuilder.build()
                loadStage = 8
                assetLoadProgress = 0.92f
            }
            8 -> {
                beachLifeMeshes = BeachAndLifeBuilder.buildAll()
                loadStage = 9
                assetLoadProgress = 1f
                assetsReady = true
            }
        }
        onLoadingProgress?.invoke(assetLoadProgress, assetsReady)
    }

    private fun processCommands() {
        while (true) {
            val cmd = commands.poll() ?: break
            when (cmd) {
                is GlCommand.StartGame -> {
                    if (phase == GamePhase.TITLE) {
                        beginBeachOpeningStory()
                    } else if (phase == GamePhase.PAUSED) {
                        phase = phaseBeforePause
                        emitHudSnapshot()
                    }
                }
                is GlCommand.StartStoryIntro -> {
                    beginBeachOpeningStory()
                }
                is GlCommand.SkipOpeningCutscene -> {
                    finishBeachOpeningToExplore()
                }
                is GlCommand.ApplySettings -> {
                    activeSettings = cmd.settings
                    val fov = adaptiveVerticalFov(52f, surfaceAspect)
                    Matrix.perspectiveM(projMatrix, 0, fov, surfaceAspect, 0.25f, activeSettings.farDrawDistance)
                    emitHudSnapshot()
                }
                is GlCommand.ContinueSavedGame -> {
                    loadSavedGame(1)
                }
                is GlCommand.SaveToSlot -> {
                    saveCurrentGame(cmd.slot)
                    saveBannerText = "Jogo salvo no Slot ${cmd.slot}!"
                    saveBannerTimer = 3.2f
                    audioEngine?.playSaveCrystal()
                    emitHudSnapshot()
                }
                is GlCommand.LoadFromSlot -> {
                    loadSavedGame(cmd.slot)
                }
                is GlCommand.DeleteSaveSlot -> {
                    saveStore?.deleteSlot(cmd.slot)
                    onSaveSlotsChanged?.invoke()
                    emitHudSnapshot()
                }
                is GlCommand.RestoreAutoResume -> {
                    val data = saveStore?.loadAutoResume()
                    if (data != null) {
                        applySavedGameData(data, "Progresso restaurado automaticamente!")
                    }
                }
                is GlCommand.EnterGrotto -> {
                    showDoorThresholdOverlay = false
                    cutsceneMode = CutsceneMode.NONE
                    dialogueSpeaker = ""
                    dialogueText = ""
                    dialogueSubtle = false
                    triggerTransition("GRUTA DAS RAÍZES", 0.90f) {
                        enterGrottoZone()
                    }
                }
                is GlCommand.RestartGame -> {
                    latestRecoverySnapshot = null
                    saveStore?.clearAutoResume()
                    resetWorld(newSeed = true, startInTitle = false)
                }
                is GlCommand.TogglePause -> {
                    if (phase == GamePhase.EXPLORE) {
                        phaseBeforePause = phase
                        phase = GamePhase.PAUSED
                        emitHudSnapshot()
                    } else if (phase == GamePhase.PAUSED) {
                        phase = phaseBeforePause
                        emitHudSnapshot()
                    }
                }
                is GlCommand.CameraNudge -> {
                    // Add smooth inertial impulse instead of harsh teleport snap!
                    if (phase == GamePhase.EXPLORE) {
                        camYawVel += cmd.deltaRad * 4.4f
                    }
                }
                is GlCommand.RecenterCamera -> {
                    if (phase == GamePhase.EXPLORE) {
                        camYaw = heroYaw
                        camYawVel = 0f
                        camPitchOffset = 0f
                    }
                }
                is GlCommand.DismissDoorOverlay -> {
                    showDoorThresholdOverlay = false
                    cutsceneMode = CutsceneMode.NONE
                    dialogueSpeaker = ""
                    dialogueText = ""
                    dialogueSubtle = false
                    heroActiveMove = HeroAnimMove.IDLE_OR_RUN
                    heroActionAnimT = 0f
                    if (phase == GamePhase.CUTSCENE) {
                        phase = GamePhase.EXPLORE
                    }
                    emitHudSnapshot()
                }
                is GlCommand.ToggleAutoBattle -> {
                    autoBattleMode = when (autoBattleMode) {
                        AutoBattleMode.OFF -> AutoBattleMode.ATTACK
                        AutoBattleMode.ATTACK -> AutoBattleMode.MAGIC
                        AutoBattleMode.MAGIC -> AutoBattleMode.OFF
                    }
                    autoAiDelayTimer = 0.25f
                    if (inBattlePhase()) {
                        battleBannerText = when (autoBattleMode) {
                            AutoBattleMode.OFF -> "Batalha Automática: DESLIGADA"
                            AutoBattleMode.ATTACK -> "Auto-Batalha: MODO ATAQUE (Normal/Crítico + Poções)"
                            AutoBattleMode.MAGIC -> "Auto-Batalha: MODO MAGIA (Cura, Buffs, SP/MP e Cancel!)"
                        }
                    }
                    emitHudSnapshot()
                }
                is GlCommand.PrimaryAction -> {
                    when (phase) {
                        GamePhase.TITLE -> { phase = GamePhase.EXPLORE; emitHudSnapshot() }
                        GamePhase.EXPLORE -> tryInteractOrAmbush()
                        GamePhase.CUTSCENE -> {
                            if (cutsceneMode == CutsceneMode.NPC_TALK) {
                                handleAdvanceDialogue()
                            }
                        }
                        GamePhase.BATTLE -> {
                            if (battleFlow == BattleFlowState.PLAYER_COMMAND) queuePlayerCommand(BattleAction.COMBO)
                            else if (battleFlow == BattleFlowState.OUTCOME_WIN && victoryAnimElapsed >= 0.55f) confirmBattleVictory()
                        }
                        GamePhase.VICTORY, GamePhase.DEFEAT -> resetWorld(newSeed = true, startInTitle = false)
                        GamePhase.PAUSED -> { phase = phaseBeforePause; emitHudSnapshot() }
                        else -> Unit
                    }
                }
                is GlCommand.SelectBattleAction -> {
                    if (phase == GamePhase.BATTLE && battleFlow == BattleFlowState.PLAYER_COMMAND) {
                        queuePlayerCommand(cmd.action)
                    }
                }
                is GlCommand.SelectBattleSkill -> {
                    if (phase == GamePhase.BATTLE && battleFlow == BattleFlowState.PLAYER_COMMAND) {
                        queuePlayerSkill(cmd.skillId)
                    }
                }
                is GlCommand.SelectBattleTarget -> {
                    if (inBattlePhase() && battleEnemies.any { it.slotId == cmd.slotId && !it.isDefeated }) {
                        if (selectedEnemySlotId != cmd.slotId) {
                            audioEngine?.playUiSelect()
                        }
                        selectedEnemySlotId = cmd.slotId
                        emitHudSnapshot()
                    }
                }
                is GlCommand.CycleBattleTarget -> {
                    if (inBattlePhase()) {
                        val alive = livingEnemySlots()
                        if (alive.size > 1) {
                            val idx = alive.indexOfFirst { it.slotId == selectedEnemySlotId }.coerceAtLeast(0)
                            val nextIdx = ((idx + cmd.delta) % alive.size + alive.size) % alive.size
                            selectedEnemySlotId = alive[nextIdx].slotId
                            audioEngine?.playUiSelect()
                            emitHudSnapshot()
                        }
                    }
                }
                is GlCommand.ConfirmBattleVictory -> {
                    if (phase == GamePhase.BATTLE && battleFlow == BattleFlowState.OUTCOME_WIN) {
                        confirmBattleVictory()
                    }
                }
                is GlCommand.UseConsumable -> {
                    handleMenuConsumable(cmd.itemId)
                }
                is GlCommand.UseSkillOutOfBattle -> {
                    handleMenuSkill(cmd.skillId)
                }
                is GlCommand.EquipGear -> {
                    handleEquipGear(cmd.slot, cmd.itemId)
                }
                is GlCommand.DebugSelectStage -> handleDebugSelectStage(cmd.stage)
                is GlCommand.DebugTeleportTo -> handleDebugTeleport(cmd.target)
                is GlCommand.DebugKillAllMonsters -> handleDebugKillAllMonsters()
                is GlCommand.DebugRespawnMonsters -> handleDebugRespawnMonsters()
                is GlCommand.DebugGrantAllDrops -> handleDebugGrantAllDrops()
                is GlCommand.DebugMaxLevelSkills -> handleDebugMaxLevelSkills()
                is GlCommand.DebugLevelUpBy -> handleDebugLevelUp(cmd.amount)
                is GlCommand.DebugMonsterLevelUpBy -> handleDebugMonsterLevelUp(cmd.amount)
                is GlCommand.DebugResetMonsterLevel -> handleDebugResetMonsterLevel()
                is GlCommand.DebugToggleInfiniteMpSp -> handleDebugToggleInfiniteMpSp()
                is GlCommand.DebugRestoreAll -> handleDebugRestoreAll()
                is GlCommand.DebugOpenDoor -> handleDebugOpenDoor()
                is GlCommand.DebugWinBattle -> handleDebugWinBattle()
                is GlCommand.DebugSetFieldLeader -> handleDebugSetFieldLeader(cmd.actor)
                is GlCommand.TapWorld -> handleTapWorld(cmd.normX, cmd.normY)
                is GlCommand.ShopBuy -> handleShopBuy(cmd.offerId)
                is GlCommand.ShopSellEquip -> handleShopSellEquip(cmd.equipId)
                is GlCommand.ShopSellDrop -> handleShopSellDrop(cmd.dropId)
                is GlCommand.CloseShop -> { activeShopState = null; activeShopNpcRole = null; activeServiceNpcId = null; emitHudSnapshot() }
                is GlCommand.ConfirmInnRest -> handleConfirmInnRest()
                is GlCommand.CloseInn -> { activeInnState = null; activeServiceNpcId = null; emitHudSnapshot() }
                is GlCommand.AdvanceDialogue -> handleAdvanceDialogue()
            }
        }
    }

    private fun clearTransientOverlaysForDebug() {
        showDoorThresholdOverlay = false
        cutsceneMode = CutsceneMode.NONE
        dialogueSpeaker = ""
        dialogueText = ""
        dialogueSubtle = false
        battleTransitionTimer = 0f
        battleTransitionAlpha = 0f
        battleTransitionLabel = ""
        battleTransitionPhase = BattleTransitionPhase.NONE
        battleBlurFactor = 0f
        battleShatterProgress = 0f
        pendingTransitionAction = null
        grottoBossIntroActive = false
        pendingVictoryTransition = false
        victoryDelayTimer = 0f
        battleVictoryResult = null
        activeSpellSkill = null
        activeSpellBurstTime = 0f
        battleDimFactor = 0f
        heroVel = Vec3.ZERO
        heroKnockbackVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        input.clearTransient()
    }

    private fun handleDebugSetFieldLeader(actor: PartyActor) {
        fieldLeader = actor
        when (actor) {
            PartyActor.HERO -> {
                heroActiveMove = if (inBattlePhase()) HeroAnimMove.COMBAT_STANCE else HeroAnimMove.IDLE_OR_RUN
            }
            PartyActor.LINA -> {
                if (linaMaxHp <= 0 || linaHp <= 0) syncLinaStatsWithHero(resetResources = true)
                linaPos = heroPos
                linaYaw = heroYaw
                linaWeaponSummon = 0f
                linaActiveMove = if (inBattlePhase()) LinaAnimMove.COMBAT_STANCE else LinaAnimMove.IDLE_OR_RUN
            }
            PartyActor.RAFAH -> {
                if (rafahMaxHp <= 0 || rafahHp <= 0) syncRafahStatsWithHero(resetResources = true)
                rafahPos = heroPos
                rafahYaw = heroYaw
                rafahRedEyes = false
                rafahAxeOnBack = false
                rafahAxePlanted = false
                rafahActiveMove = if (inBattlePhase()) RafahAnimMove.COMBAT_STANCE else RafahAnimMove.IDLE_OR_RUN
            }
        }
        val actorLabel = when (actor) {
            PartyActor.HERO -> "Kael"
            PartyActor.LINA -> "Lina"
            PartyActor.RAFAH -> "Rafah"
        }
        saveBannerText = "Protagonista (Debug): $actorLabel"
        saveBannerTimer = 2.6f
        emitHudSnapshot()
    }

    private fun handleDebugSelectStage(stage: DebugStage) {
        clearTransientOverlaysForDebug()
        when (stage) {
            DebugStage.TITLE -> {
                isBossBattle = false
                battleEnemies.clear()
                battleMapLeader = null
                swordDrawnBlend = 0f
                heroHasSword = true
                heroLyingPitchDeg = 0f
                heroLyingDropY = 0f
                heroDizzyRollDeg = 0f
                storyFadeAlpha = 0f
                storyFlashbackSepia = 0f
                storyCaptionText = ""
                storySubtitleText = ""
                heroActiveMove = HeroAnimMove.IDLE_OR_RUN
                phase = GamePhase.TITLE
            }
            DebugStage.BEACH -> {
                isBossBattle = false
                battleEnemies.clear()
                battleMapLeader = null
                enterBeachZoneExplore()
                saveBannerText = "DEBUG: Praia do Penhasco"
                saveBannerTimer = 2.6f
            }
            DebugStage.LABYRINTH -> {
                isBossBattle = false
                battleEnemies.clear()
                battleMapLeader = null
                worldZone = WorldZone.LABYRINTH
                heroPos = labyrinth.heroSpawn
                heroYaw = PI.toFloat()
                heroPrevYaw = heroYaw
                camYaw = heroYaw
                swordDrawnBlend = 0f
                heroActiveMove = HeroAnimMove.IDLE_OR_RUN
                phase = GamePhase.EXPLORE
                saveBannerText = "DEBUG: Floresta Labirinto"
                saveBannerTimer = 2.6f
            }
            DebugStage.GROTTO -> {
                enterGrottoZone()
                saveBannerText = "DEBUG: Gruta das Raízes"
                saveBannerTimer = 2.6f
            }
            DebugStage.WORLD_MAP -> {
                dryadDefeated = true
                doorOpened = true
                enterWorldMapZone(fromCavern = false)
                saveBannerText = "DEBUG: Mapa Mundial"
                saveBannerTimer = 2.6f
            }
            DebugStage.CAVERN -> {
                dryadDefeated = true
                doorOpened = true
                enterCavernZone()
                saveBannerText = "DEBUG: Caverna Úmida (+5 Nv.)"
                saveBannerTimer = 2.6f
            }
            DebugStage.TEST_ROOM -> {
                enterTestRoomZone()
                saveBannerText = "DEBUG: Sala de Testes — Kael, Lina & Rafah vs Sapos Nv.99"
                saveBannerTimer = 3.6f
            }
            DebugStage.NORMAL_BATTLE -> {
                worldZone = WorldZone.LABYRINTH
                val living = monsters.firstOrNull { it.alive }
                val leader = living ?: MonsterEntity(
                    id = -900,
                    archetype = MonsterArchetype.SPECTRAL_WOLF,
                    pos = heroPos,
                    yaw = 0f,
                    waypoints = emptyList(),
                )
                beginBattleImmediate(leader, InitiativeType.NEUTRAL)
            }
            DebugStage.BOSS_DRYAD -> {
                worldZone = WorldZone.GROTTO
                doorOpened = true
                dryadDefeated = false
                grottoRootsProgress = 1f
                beginDryadBossBattle()
            }
            DebugStage.VICTORY -> {
                isBossBattle = false
                battleEnemies.clear()
                battleMapLeader = null
                phase = GamePhase.VICTORY
            }
            DebugStage.DEFEAT -> {
                isBossBattle = false
                battleEnemies.clear()
                battleMapLeader = null
                phase = GamePhase.DEFEAT
            }
        }
        emitHudSnapshot()
    }

    private fun handleDebugTeleport(target: DebugTeleport) {
        clearTransientOverlaysForDebug()
        isBossBattle = false
        battleEnemies.clear()
        battleMapLeader = null
        swordDrawnBlend = 0f
        swordDrawReach = 0f
        heroActionAnimT = 0f
        heroActiveMove = HeroAnimMove.IDLE_OR_RUN

        when (target) {
            DebugTeleport.BEACH_START -> {
                enterBeachZoneExplore()
            }
            DebugTeleport.BEACH_GATE -> {
                worldZone = WorldZone.BEACH
                heroHasSword = true
                beachSwordPickedUp = true
                heroLyingPitchDeg = 0f
                heroLyingDropY = 0f
                heroDizzyRollDeg = 0f
                heroPos = Vec3(beachGatePos.x - 2.6f, 0f, beachGatePos.z + 0.3f)
                heroYaw = yawFromDir(beachGatePos.x - heroPos.x, beachGatePos.z - heroPos.z)
            }
            DebugTeleport.FOREST_START -> {
                worldZone = WorldZone.LABYRINTH
                heroPos = labyrinth.heroSpawn
                heroYaw = PI.toFloat()
            }
            DebugTeleport.FOREST_CENTER -> {
                worldZone = WorldZone.LABYRINTH
                heroPos = labyrinth.resolveCollision(labyrinth.waystonePos + Vec3(0f, 0f, 1.8f), 0.72f)
                heroYaw = PI.toFloat()
            }
            DebugTeleport.FOREST_DOOR -> {
                worldZone = WorldZone.LABYRINTH
                val nearDoor = Vec3(labyrinth.exitDoorPos.x, 0f, labyrinth.exitDoorPos.z + 3.4f)
                heroPos = labyrinth.resolveCollision(nearDoor, 0.72f)
                heroYaw = PI.toFloat()
            }
            DebugTeleport.GROTTO_ENTRANCE -> {
                worldZone = WorldZone.GROTTO
                doorOpened = true
                heroPos = Vec3(0f, 0f, 13.8f)
                heroYaw = PI.toFloat()
            }
            DebugTeleport.GROTTO_SAVE -> {
                worldZone = WorldZone.GROTTO
                doorOpened = true
                heroPos = Vec3(savePointPos.x + 1.8f, 0f, savePointPos.z + 0.6f)
                heroYaw = yawFromDir(savePointPos.x - heroPos.x, savePointPos.z - heroPos.z)
            }
            DebugTeleport.GROTTO_CHEST -> {
                worldZone = WorldZone.GROTTO
                doorOpened = true
                heroPos = Vec3(chestPos.x - 1.8f, 0f, chestPos.z + 0.6f)
                heroYaw = yawFromDir(chestPos.x - heroPos.x, chestPos.z - heroPos.z)
            }
            DebugTeleport.GROTTO_BOSS_DOOR -> {
                worldZone = WorldZone.GROTTO
                doorOpened = true
                grottoRootsProgress = 0f
                heroPos = Vec3(0f, 0f, 4.2f)
                heroYaw = PI.toFloat()
            }
            DebugTeleport.GROTTO_EXIT_DOOR -> {
                worldZone = WorldZone.GROTTO
                doorOpened = true
                dryadDefeated = true
                grottoRootsProgress = 0f
                heroPos = Vec3(grottoExitDoorPos.x, 0f, grottoExitDoorPos.z + 3.2f)
                heroYaw = PI.toFloat()
            }
            DebugTeleport.WORLD_MAP -> {
                worldZone = WorldZone.WORLD_MAP
                doorOpened = true
                dryadDefeated = true
                heroPos = worldForestNodePos + Vec3(0f, 0f, -1.6f)
                heroYaw = PI.toFloat()
            }
            DebugTeleport.CAVERN_ENTRANCE -> {
                worldZone = WorldZone.CAVERN
                switchCavernFloorMonsters(1)
                doorOpened = true
                dryadDefeated = true
                heroPos = cavernMap.entrancePos + Vec3(0f, 0f, -5.2f)
                heroYaw = PI.toFloat()
            }
            DebugTeleport.CAVERN_SAVE -> {
                worldZone = WorldZone.CAVERN
                doorOpened = true
                dryadDefeated = true
                heroPos = cavernMap.savePointPos + Vec3(1.5f, 0f, 1.0f)
                heroYaw = yawFromDir(cavernMap.savePointPos.x - heroPos.x, cavernMap.savePointPos.z - heroPos.z)
            }
            DebugTeleport.CAVERN_FLOOR_2 -> {
                worldZone = WorldZone.CAVERN
                switchCavernFloorMonsters(2)
                doorOpened = true
                dryadDefeated = true
                heroPos = cavernMap.stairsUpPos?.let { it + Vec3(0f, 0f, -4.6f) } ?: cavernMap.entrancePos
                heroYaw = PI.toFloat()
            }
            DebugTeleport.CAVERN_FLOOR_3 -> {
                worldZone = WorldZone.CAVERN
                switchCavernFloorMonsters(3)
                doorOpened = true
                dryadDefeated = true
                heroPos = cavernMap.stairsUpPos?.let { it + Vec3(0f, 0f, -4.6f) } ?: cavernMap.entrancePos
                heroYaw = PI.toFloat()
            }
            DebugTeleport.CAVERN_CHEST -> {
                worldZone = WorldZone.CAVERN
                switchCavernFloorMonsters(3)
                doorOpened = true
                dryadDefeated = true
                solvedCavernPuzzleIds.add("puz_f3_dawn")
                heroPos = cavernMap.chestPos + Vec3(-1.8f, 0f, 1.6f)
                heroYaw = yawFromDir(cavernMap.chestPos.x - heroPos.x, cavernMap.chestPos.z - heroPos.z)
            }
            DebugTeleport.CAVERN_EXIT -> {
                worldZone = WorldZone.CAVERN
                switchCavernFloorMonsters(3)
                doorOpened = true
                dryadDefeated = true
                solvedCavernPuzzleIds.add("puz_f3_dawn")
                worldExitUnlocked = true
                val ex = cavernMap.sunlitExitPos ?: cavernMap.chestPos
                heroPos = ex + Vec3(0f, 0f, 5.2f)
                heroYaw = PI.toFloat()
            }
            DebugTeleport.HIGHLAND_MAP -> {
                doorOpened = true
                dryadDefeated = true
                worldExitUnlocked = true
                enterHighlandWorldMapZone(fromZone = WorldZone.CAVERN)
                return
            }
            DebugTeleport.VILLAGE_SQUARE -> {
                doorOpened = true
                dryadDefeated = true
                worldExitUnlocked = true
                enterSettlementZone(WorldZone.VILLAGE)
                return
            }
            DebugTeleport.MOUNTAIN_CITY_GATE -> {
                doorOpened = true
                dryadDefeated = true
                worldExitUnlocked = true
                enterSettlementZone(WorldZone.MOUNTAIN_CITY)
                return
            }
        }
        heroPrevYaw = heroYaw
        camYaw = heroYaw
        val isOverworld = worldZone == WorldZone.WORLD_MAP || worldZone == WorldZone.HIGHLAND_WORLD_MAP
        val camDist = if (isOverworld) 9.8f else 5.8f
        val camH = if (isOverworld) 7.2f else 3.6f
        camPos = Vec3(heroPos.x - sin(camYaw) * camDist, camH, heroPos.z - cos(camYaw) * camDist)
        camLook = Vec3(heroPos.x, 1.35f, heroPos.z)
        phase = GamePhase.EXPLORE
        saveBannerText = "DEBUG: ${target.label}"
        saveBannerTimer = 2.6f
        emitHudSnapshot()
    }

    private fun handleDebugKillAllMonsters() {
        val activeList = if (worldZone == WorldZone.CAVERN) cavernMonsters else monsters
        activeList.forEach { m ->
            m.alive = false
            m.hp = 0
            m.defeatScale = 0f
        }
        if (inBattlePhase()) {
            handleDebugWinBattle()
        } else {
            saveBannerText = "DEBUG: Todos os monstros derrotados!"
            saveBannerTimer = 2.8f
            emitHudSnapshot()
        }
    }

    private fun handleDebugRespawnMonsters() {
        monsters.forEach { m ->
            m.alive = true
            m.hp = m.maxHp
            m.defeatScale = 1f
            m.alertLevel = 0f
        }
        cavernMonsters.forEach { m ->
            m.alive = true
            m.hp = m.maxHp
            m.defeatScale = 1f
            m.alertLevel = 0f
        }
        saveBannerText = "DEBUG: Monstros restaurados (${monsters.size + cavernMonsters.size})"
        saveBannerTimer = 2.8f
        emitHudSnapshot()
    }

    private fun handleDebugGrantAllDrops() {
        val allDrops = RpgCatalog.dropsMeta.keys.associateWith { 9 }
        val allEquip = RpgCatalog.equipment.map { it.id }.toSet()
        val allArchetypes = MonsterArchetype.entries.toSet()
        stats = stats.copy(
            hasIceGland = true,
            hasDoorKey = true,
            drops = allDrops,
            ownedEquipmentIds = allEquip,
            potions = 99,
            ethers = 99,
            coins = stats.coins.coerceAtLeast(5000),
            knownEnemyArchetypes = allArchetypes,
        ).withRecomputedGear()
        dropBannerText = "DEBUG: Todos os drops, itens e equipamentos liberados!"
        dropBannerTimer = 3.2f
        emitHudSnapshot()
    }

    private fun handleDebugMaxLevelSkills() {
        val maxElem = ElementType.entries.associateWith { RpgCatalog.MAX_STARS.toFloat() }
        val maxSp = RpgCatalog.spSkills.associate { it.id to RpgCatalog.MAX_STARS.toFloat() }
        val maxMp = RpgCatalog.mpSkills.associate { it.id to RpgCatalog.MAX_STARS.toFloat() }
        val targetLevel = stats.level.coerceAtLeast(6).coerceAtMost(RpgCatalog.MAX_HERO_LEVEL)
        val levelsToAdd = (targetLevel - stats.level).coerceAtLeast(0)
        stats = stats.copy(
            level = targetLevel,
            xp = 0,
            xpToNext = RpgCatalog.xpToNextLevel(targetLevel),
            baseAtk = stats.baseAtk + levelsToAdd * 5,
            baseDef = stats.baseDef + levelsToAdd * 2,
            baseMaxHp = stats.baseMaxHp + levelsToAdd * 22,
            baseMaxFury = stats.baseMaxFury.coerceAtLeast(150),
            baseMaxMp = (stats.baseMaxMp + levelsToAdd * 8).coerceAtLeast(140),
            spSkillProgress = maxSp,
            elementMastery = maxElem,
            mpDirectProgress = maxMp,
        ).withRecomputedGear(preserveFullRatios = true)
        saveBannerText = "DEBUG: Todas Skills/Magias 5★ (Nv. $targetLevel)!"
        saveBannerTimer = 2.8f
        emitHudSnapshot()
    }

    private fun handleDebugLevelUp(amount: Int) {
        if (amount <= 0) return
        val oldLevel = stats.level
        if (oldLevel >= RpgCatalog.MAX_HERO_LEVEL) {
            saveBannerText = "DEBUG: Nível máximo (${RpgCatalog.MAX_HERO_LEVEL}) atingido!"
            saveBannerTimer = 2.4f
            emitHudSnapshot()
            return
        }
        val newLevel = (oldLevel + amount).coerceAtMost(RpgCatalog.MAX_HERO_LEVEL)
        val gained = newLevel - oldLevel
        stats = stats.copy(
            level = newLevel,
            xp = 0,
            xpToNext = RpgCatalog.xpToNextLevel(newLevel),
            baseMaxHp = stats.baseMaxHp + gained * 22,
            baseMaxMp = stats.baseMaxMp + gained * 8,
            baseAtk = stats.baseAtk + gained * 5,
            baseDef = stats.baseDef + gained * 2,
        ).withRecomputedGear(preserveFullRatios = true)
        spawnBurst(heroPos + Vec3(0f, 1.3f, 0f), 28, 1.0f, 0.85f, 0.28f)
        saveBannerText = "DEBUG: Nível $oldLevel → $newLevel (máx. ${RpgCatalog.MAX_HERO_LEVEL})!"
        saveBannerTimer = 2.8f
        emitHudSnapshot()
    }

    private fun handleDebugMonsterLevelUp(amount: Int) {
        if (amount <= 0) return
        val oldLv = debugMonsterLevel
        if (oldLv >= RpgCatalog.MAX_HERO_LEVEL) {
            saveBannerText = "DEBUG: Monstros já estão no nível máx. (${RpgCatalog.MAX_HERO_LEVEL})!"
            saveBannerTimer = 2.4f
            emitHudSnapshot()
            return
        }
        debugMonsterLevel = (oldLv + amount).coerceAtMost(RpgCatalog.MAX_HERO_LEVEL)
        applyMonsterLevelScaleToActiveEnemies()
        saveBannerText = "DEBUG: Monstros Nv. $oldLv → $debugMonsterLevel (máx. ${RpgCatalog.MAX_HERO_LEVEL})!"
        saveBannerTimer = 2.8f
        emitHudSnapshot()
    }

    private fun handleDebugResetMonsterLevel() {
        debugMonsterLevel = 1
        applyMonsterLevelScaleToActiveEnemies()
        saveBannerText = "DEBUG: Nível dos monstros resetado para Nv. 1!"
        saveBannerTimer = 2.4f
        emitHudSnapshot()
    }

    private fun applyMonsterLevelScaleToActiveEnemies() {
        val hpMult = BattleFormationGenerator.monsterHpMultiplier(debugMonsterLevel)
        for (m in monsters) {
            if (!m.alive) continue
            val ratio = (m.hp.toFloat() / m.maxHp.coerceAtLeast(1)).coerceIn(0.05f, 1f)
            val newMax = (m.archetype.baseHp * hpMult).toInt().coerceAtLeast(32)
            m.maxHp = newMax
            m.hp = (newMax * ratio).toInt().coerceIn(1, newMax)
        }
        val cavHpMult = BattleFormationGenerator.monsterHpMultiplier((debugMonsterLevel + CAVERN_BONUS_LEVEL).coerceAtMost(RpgCatalog.MAX_HERO_LEVEL))
        for (m in cavernMonsters) {
            if (!m.alive) continue
            val ratio = (m.hp.toFloat() / m.maxHp.coerceAtLeast(1)).coerceIn(0.05f, 1f)
            val newMax = (m.archetype.baseHp * cavHpMult).toInt().coerceAtLeast(40)
            m.maxHp = newMax
            m.hp = (newMax * ratio).toInt().coerceIn(1, newMax)
        }
        val effHpMult = BattleFormationGenerator.monsterHpMultiplier(effectiveMonsterLevel())
        val groupSize = battleEnemies.size
        for (slot in battleEnemies) {
            if (slot.isDefeated) continue
            val ratio = (slot.entity.hp.toFloat() / slot.entity.maxHp.coerceAtLeast(1)).coerceIn(0.05f, 1f)
            val baseScaled = if (slot.isBossPart) {
                slot.entity.archetype.baseHp
            } else {
                BattleFormationGenerator.scaleEnemyHp(slot.entity.archetype.baseHp, slot.isLeader, groupSize)
            }
            val newMax = (baseScaled * effHpMult).toInt().coerceAtLeast(32)
            slot.entity.maxHp = newMax
            slot.entity.hp = (newMax * ratio).toInt().coerceIn(1, newMax)
        }
    }

    private fun handleDebugToggleInfiniteMpSp() {
        debugInfiniteMpSp = !debugInfiniteMpSp
        if (debugInfiniteMpSp) {
            stats = stats.copy(fury = stats.maxFury, mp = stats.maxMp)
            saveBannerText = "DEBUG: Barra de MP e SP INFINITA ativada!"
        } else {
            saveBannerText = "DEBUG: Barra de MP e SP infinita desativada."
        }
        saveBannerTimer = 2.6f
        emitHudSnapshot()
    }

    private fun handleDebugRestoreAll() {
        stats = stats.copy(
            hp = stats.maxHp,
            fury = stats.maxFury,
            mp = stats.maxMp,
            potions = stats.potions.coerceAtLeast(10),
            ethers = stats.ethers.coerceAtLeast(10),
        )
        saveBannerText = "DEBUG: HP / SP / MP restaurados!"
        saveBannerTimer = 2.5f
        emitHudSnapshot()
    }

    private fun handleDebugOpenDoor() {
        doorOpened = true
        doorOpenAngleDeg = 98f
        oldManState = OldManState.GONE
        oldManFade = 0f
        stats = stats.copy(hasDoorKey = true)
        saveBannerText = "DEBUG: Porta da Floresta aberta!"
        saveBannerTimer = 2.6f
        emitHudSnapshot()
    }

    private fun handleDebugWinBattle() {
        if (!inBattlePhase()) return
        battleEnemies.forEach { slot ->
            slot.entity.hp = 0
            slot.entity.alive = false
            slot.deathTimer = enemyDeathDuration
            slot.deathDustSpawned = true
            slot.entity.defeatScale = 0f
        }
        pendingVictoryTransition = false
        battleFlow = BattleFlowState.OUTCOME_WIN
        victoryAnimElapsed = 0.7f
        gainXpAfterVictory(monsters.count { it.alive && it.archetype == MonsterArchetype.SPECTRAL_WOLF })
        battleBannerText = "DEBUG: Vitória Instantânea!"
        emitHudSnapshot()
    }

    private fun handleMenuConsumable(itemId: String) {
        when (itemId) {
            RpgCatalog.CONSUMABLE_ELIXIR_ID -> {
                if (stats.potions > 0 && stats.hp < stats.maxHp) {
                    stats = stats.copy(
                        potions = stats.potions - 1,
                        hp = (stats.hp + 55).coerceAtMost(stats.maxHp),
                    )
                    emitHudSnapshot()
                }
            }
            RpgCatalog.CONSUMABLE_ETHER_ID -> {
                if (stats.ethers > 0 && stats.mp < stats.maxMp) {
                    stats = stats.copy(
                        ethers = stats.ethers - 1,
                        mp = (stats.mp + 36).coerceAtMost(stats.maxMp),
                    )
                    emitHudSnapshot()
                }
            }
        }
    }

    private fun handleMenuSkill(skillId: String) {
        val skill = RpgCatalog.skillById(skillId) ?: return
        if (!RpgCatalog.isSkillUnlocked(skill, stats)) return
        if (!skill.usableInMenu || skill.healHp <= 0) return
        if ((!debugInfiniteMpSp && stats.mp < skill.cost) || stats.hp >= stats.maxHp) return
        val healAmt = (skill.healHp * RpgCatalog.starPowerMultiplier(stats.starsOf(skill))).toInt()
        stats = applySkillMastery(
            stats.copy(
                mp = if (debugInfiniteMpSp) stats.maxMp else (stats.mp - skill.cost).coerceAtLeast(0),
                hp = (stats.hp + healAmt).coerceAtMost(stats.maxHp),
            ),
            skill,
        )
        emitHudSnapshot()
    }

    /**
     * Hard-to-earn mastery progression:
     * - SP skills train their own weapon technique (+0.22f per use -> ~23 uses to reach 5★!).
     * - MP skills train ALL of their required elements (+0.12f per element -> raises fraction of EVERY
     *   spell sharing those elements, while multi-element spells still wait for missing elements!)
     *   plus a small direct skill bonus (+0.16f).
     */
    private fun applySkillMastery(current: PlayerStats, skill: SkillDef): PlayerStats {
        return if (skill.resource == SkillResource.SP) {
            val spMap = current.spSkillProgress.toMutableMap()
            val next = ((spMap[skill.id] ?: 0f) + 0.22f).coerceAtMost(RpgCatalog.MAX_STARS.toFloat())
            spMap[skill.id] = next
            // Elemental SP weapon hybrids also nurture their fused elements!
            if (skill.elements.isNotEmpty()) {
                val elMap = current.elementMastery.toMutableMap()
                for (el in skill.elements) {
                    elMap[el] = ((elMap[el] ?: 0f) + 0.10f).coerceAtMost(RpgCatalog.MAX_STARS.toFloat())
                }
                current.copy(spSkillProgress = spMap, elementMastery = elMap)
            } else {
                current.copy(spSkillProgress = spMap)
            }
        } else {
            val elMap = current.elementMastery.toMutableMap()
            for (el in skill.elements) {
                elMap[el] = ((elMap[el] ?: 0f) + 0.12f).coerceAtMost(RpgCatalog.MAX_STARS.toFloat())
            }
            val directMap = current.mpDirectProgress.toMutableMap()
            directMap[skill.id] = ((directMap[skill.id] ?: 0f) + 0.16f).coerceAtMost(1.5f)
            current.copy(elementMastery = elMap, mpDirectProgress = directMap)
        }
    }

    private fun handleEquipGear(slot: EquipSlot, itemId: String?) {
        if (itemId != null && itemId !in stats.ownedEquipmentIds) return
        if (itemId != null && RpgCatalog.equipById(itemId)?.slot != slot) return
        val updated = when (slot) {
            EquipSlot.WEAPON -> stats.copy(equippedWeaponId = itemId)
            EquipSlot.ARMOR -> stats.copy(equippedArmorId = itemId)
            EquipSlot.NECKLACE -> stats.copy(equippedNecklaceId = itemId)
            EquipSlot.BRACELET -> stats.copy(equippedBraceletId = itemId)
        }
        stats = updated.withRecomputedGear()
        emitHudSnapshot()
    }

    private fun updateSimulation(dt: Float) {
        if (phase == GamePhase.PAUSED) return
        globalTime += dt
        syncMusicForCurrentState()

        // Marvel vs Capcom style Super Flash freeze-frame: pauses the ENTIRE battle while cut-in slices across!
        if (superCutInTimer > 0f) {
            superCutInTimer = (superCutInTimer - dt).coerceAtLeast(0f)
            if (superCutInTimer <= 0f) {
                screenShake = max(screenShake, 0.58f)
            }
            return
        }

        if (hitStopTimer > 0f) {
            hitStopTimer -= dt
            screenShake = (screenShake - dt * 1.4f).coerceAtLeast(0f)
            return
        }

        screenShake = (screenShake - dt * 2.5f).coerceAtLeast(0f)
        damageFlashAlpha = (damageFlashAlpha - dt * 2.4f).coerceAtLeast(0f)
        heroHitFlash = (heroHitFlash - dt * 4.5f).coerceAtLeast(0f)
        heroHurtTimer = (heroHurtTimer - dt).coerceAtLeast(0f)
        heroSlashVisible = (heroSlashVisible - dt * 3.1f).coerceAtLeast(0f)
        if (heroSlashVisible <= 0.02f) heroSlashColorOverride = null
        enemySlashVisible = (enemySlashVisible - dt * 3.2f).coerceAtLeast(0f)
        for (slot in battleEnemies) {
            slot.slashVisible = (slot.slashVisible - dt * 3.2f).coerceAtLeast(0f)
            if (slot.hurtTimer > 0f) {
                slot.hurtTimer = (slot.hurtTimer - dt).coerceAtLeast(0f)
            }
        }
        heroGuardGlow = (heroGuardGlow - dt * 1.1f).coerceAtLeast(0f)
        activeSpellBurstTime = (activeSpellBurstTime - dt * 1.05f).coerceAtLeast(0f)
        spSkySwordTimer = (spSkySwordTimer - dt).coerceAtLeast(0f)
        spCircleTimer = (spCircleTimer - dt).coerceAtLeast(0f)
        spMagmaPillarTimer = (spMagmaPillarTimer - dt).coerceAtLeast(0f)
        spDragonFuryTimer = (spDragonFuryTimer - dt).coerceAtLeast(0f)
        spActiveCloneFlashTimer = (spActiveCloneFlashTimer - dt).coerceAtLeast(0f)
        if (heroAfterimages.isNotEmpty()) {
            val it = heroAfterimages.iterator()
            while (it.hasNext()) {
                val img = it.next()
                img.life -= dt
                if (img.life <= 0f) it.remove()
            }
        }
        if (enemyAfterimages.isNotEmpty()) {
            val it = enemyAfterimages.iterator()
            while (it.hasNext()) {
                val img = it.next()
                img.life -= dt
                if (img.life <= 0f) it.remove()
            }
        }
        if (linaAfterimages.isNotEmpty()) {
            val it = linaAfterimages.iterator()
            while (it.hasNext()) {
                val img = it.next()
                img.life -= dt
                if (img.life <= 0f) it.remove()
            }
        }
        if (rafahAfterimages.isNotEmpty()) {
            val it = rafahAfterimages.iterator()
            while (it.hasNext()) {
                val img = it.next()
                img.life -= dt
                if (img.life <= 0f) it.remove()
            }
        }
        if (linaVictoryHearts.isNotEmpty()) {
            val it = linaVictoryHearts.iterator()
            while (it.hasNext()) {
                val h = it.next()
                h.life -= dt
                if (h.life <= 0f) {
                    it.remove()
                } else {
                    val age = h.maxLife - h.life
                    val swayX = sin(age * 3.1f + h.phase) * 0.20f
                    val swayZ = cos(age * 2.4f + h.phase) * 0.14f
                    h.pos = Vec3(h.baseX + swayX, h.pos.y + h.riseSpeed * dt, h.baseZ + swayZ)
                }
            }
        }
        rafahAxeSmearTimer = (rafahAxeSmearTimer - dt).coerceAtLeast(0f)
        rafahClawFxTimer = (rafahClawFxTimer - dt).coerceAtLeast(0f)
        rafahEmeraldPillarTimer = (rafahEmeraldPillarTimer - dt).coerceAtLeast(0f)
        rafahRoarFxTimer = (rafahRoarFxTimer - dt).coerceAtLeast(0f)
        rafahGuardGlow = (rafahGuardGlow - dt * 1.15f).coerceAtLeast(0f)
        rafahHurtTimer = (rafahHurtTimer - dt).coerceAtLeast(0f)
        linaCrossFxTimer = (linaCrossFxTimer - dt).coerceAtLeast(0f)
        linaGoldenWaveFxTimer = (linaGoldenWaveFxTimer - dt).coerceAtLeast(0f)
        linaUltimateVfxTimer = (linaUltimateVfxTimer - dt).coerceAtLeast(0f)
        linaCloneFlashTimer = (linaCloneFlashTimer - dt).coerceAtLeast(0f)
        linaPartyBuffFxTimer = (linaPartyBuffFxTimer - dt).coerceAtLeast(0f)
        linaPartyHealFxTimer = (linaPartyHealFxTimer - dt).coerceAtLeast(0f)
        linaKickWaveFxTimer = (linaKickWaveFxTimer - dt).coerceAtLeast(0f)
        linaComboSlashTimer = (linaComboSlashTimer - dt).coerceAtLeast(0f)
        linaGuardGlow = (linaGuardGlow - dt * 1.15f).coerceAtLeast(0f)
        linaHurtTimer = (linaHurtTimer - dt).coerceAtLeast(0f)
        impactWaveAlpha = (impactWaveAlpha - dt * 2.2f).coerceAtLeast(0f)
        impactWaveScale += dt * 3.2f
        val anyEnemyCharging = battleEnemies.any { it.isChargingAct }
        val actingUsesSkill = actingEnemySlot()?.queuedIsSkill == true
        val activeSpellId = heroQueuedSkill?.id
        val heroExecSkill = battleFlow == BattleFlowState.HERO_ACTING &&
            (heroQueuedAction == BattleAction.MAGIC || heroQueuedAction == BattleAction.SPECIAL)
        val linaExecSkill = linaInBattle && linaAttackActive && linaAttackSkill != null && linaActMode != ActorActMode.RETREAT_RUN
        val rafahExecSkill = rafahInBattle && rafahAttackActive && rafahAttackSkill != null && rafahActMode != ActorActMode.RETREAT_RUN
        val activeDimSkill = when {
            heroExecSkill -> heroQueuedSkill
            linaExecSkill -> linaAttackSkill
            rafahExecSkill -> rafahAttackSkill
            else -> activeSpellSkill
        }
        val activeDimId = activeDimSkill?.id ?: activeSpellId
        val isDarkCast = activeDimId == "mp2_lightning" || activeDimId == "mp3_storm" ||
            activeDimId == "mp3_magma" || activeDimId == "mp2_volcano" ||
            activeDimId == "mp2_dragon" || activeDimId == "mp3_primordial" ||
            activeDimId == "sp_3" || activeDimId == "sp_5" || activeDimId == "sp_6" || activeDimId == "sp_7" || activeDimId == "sp_8" ||
            activeDimId == "lina_2" || activeDimId == "lina_6" || activeDimId == "lina_7" ||
            activeDimId == "rafah_2" || activeDimId == "rafah_3" || activeDimId == "rafah_5" || activeDimId == "rafah_6" ||
            ((activeDimSkill?.resource == SkillResource.MP) && (activeDimSkill.grade >= 3))
        val anyPartyExecMp = (battleFlow == BattleFlowState.HERO_ACTING && heroQueuedAction == BattleAction.MAGIC) ||
            (linaExecSkill && linaCastingMpSpell) ||
            (rafahExecSkill && rafahCastingMpSpell)
        val anyPartyExecSp = (battleFlow == BattleFlowState.HERO_ACTING && heroQueuedAction == BattleAction.SPECIAL) ||
            (linaExecSkill && linaAttackSkill?.resource == SkillResource.SP) ||
            (rafahExecSkill && rafahAttackSkill?.resource == SkillResource.SP)
        val anyPartyChargingMp = battleFlow == BattleFlowState.RUNNING_IP && (
            (heroIp >= IP_COM_POINT && heroQueuedAction == BattleAction.MAGIC) ||
                (linaInBattle && !linaAttackActive && linaIp >= IP_COM_POINT && linaPendingSkill?.resource == SkillResource.MP) ||
                (rafahInBattle && !rafahAttackActive && rafahIp >= IP_COM_POINT && rafahPendingSkill?.resource == SkillResource.MP)
            )
        val anyPartyChargingSp = battleFlow == BattleFlowState.RUNNING_IP && (
            (heroIp >= IP_COM_POINT && heroQueuedAction == BattleAction.SPECIAL) ||
                (linaInBattle && !linaAttackActive && linaIp >= IP_COM_POINT && linaPendingSkill?.resource == SkillResource.SP) ||
                (rafahInBattle && !rafahAttackActive && rafahIp >= IP_COM_POINT && rafahPendingSkill?.resource == SkillResource.SP)
            )
        val targetDim = when {
            phase == GamePhase.BATTLE && anyPartyExecMp && isDarkCast -> 0.90f
            phase == GamePhase.BATTLE && anyPartyExecMp -> 0.78f
            phase == GamePhase.BATTLE && anyPartyExecSp && isDarkCast -> 0.84f
            phase == GamePhase.BATTLE && anyPartyExecSp -> 0.58f
            phase == GamePhase.BATTLE && anyPartyChargingMp -> 0.50f
            phase == GamePhase.BATTLE && anyPartyChargingSp -> 0.36f
            phase == GamePhase.BATTLE && battleFlow == BattleFlowState.RUNNING_IP && anyEnemyCharging -> 0.34f
            phase == GamePhase.BATTLE && battleFlow == BattleFlowState.ENEMY_ACTING && actingUsesSkill -> 0.68f
            phase == GamePhase.BATTLE && (activeSpellBurstTime > 0.1f || spSkySwordTimer > 0.1f || spCircleTimer > 0.1f || spDragonFuryTimer > 0.1f || linaUltimateVfxTimer > 0.1f || linaCrossFxTimer > 0.1f || rafahEmeraldPillarTimer > 0.1f || rafahRoarFxTimer > 0.1f) -> 0.68f
            else -> 0f
        }
        battleDimFactor = damp(battleDimFactor, targetDim, 6.4f, dt)
        if (cancelFlashTimer > 0f) {
            cancelFlashTimer -= dt
            if (cancelFlashTimer <= 0f) battleCancelFlashText = ""
        }
        if (battleBannerTimer > 0f) {
            battleBannerTimer -= dt
            if (battleBannerTimer <= 0f) battleBannerText = ""
        }
        if (battleLastDamageTimer > 0f) {
            battleLastDamageTimer -= dt
            if (battleLastDamageTimer <= 0f) battleLastDamageText = ""
        }
        if (battleComboTimer > 0f) {
            battleComboTimer -= dt
            if (battleComboTimer <= 0f) {
                battleComboCount = 0
                battleComboDamage = 0
            }
        }

        if (dropBannerTimer > 0f) {
            dropBannerTimer -= dt
            if (dropBannerTimer <= 0f) dropBannerText = ""
        }
        if (saveBannerTimer > 0f) {
            saveBannerTimer -= dt
            if (saveBannerTimer <= 0f) saveBannerText = ""
        }
        if (chestOpened && chestLidAngleDeg > -112f) {
            chestLidAngleDeg = damp(chestLidAngleDeg, -112f, 5.5f, dt)
        }
        if (cavernChestOpened && cavernChestLidAngleDeg > -112f) {
            cavernChestLidAngleDeg = damp(cavernChestLidAngleDeg, -112f, 5.5f, dt)
        }
        // Cinematic Freeze -> Blur -> Shatter/Dissolve transition ticker
        if (battleTransitionTimer > 0f) {
            val swapAt = battleTransitionDuration * 0.50f
            val prev = battleTransitionTimer
            battleTransitionTimer = (battleTransitionTimer - dt).coerceAtLeast(0f)
            if (prev > swapAt && battleTransitionTimer <= swapAt) {
                val callback = pendingTransitionAction
                pendingTransitionAction = null
                callback?.invoke()
            }
            val p = (1f - battleTransitionTimer / battleTransitionDuration).coerceIn(0f, 1f)
            when {
                p < 0.28f -> {
                    // Phase 1: JRPG hitstop freeze ("travada") with crisp rising blur & crack glint
                    val k = p / 0.28f
                    battleTransitionPhase = BattleTransitionPhase.FREEZE
                    battleBlurFactor = k * 0.38f
                    battleShatterProgress = k * 0.08f
                    battleTransitionAlpha = 0.16f + k * 0.34f
                    if (battleTransitionTimer > 0f) {
                        screenShake = max(screenShake, 0.18f * (1f - k * 0.5f))
                        return
                    }
                }
                p < 0.68f -> {
                    // Phase 2: Screen blurs deeply and shatters/dissolves into floating shards
                    val k = (p - 0.28f) / 0.40f
                    battleTransitionPhase = BattleTransitionPhase.BLUR_SHATTER
                    battleBlurFactor = if (k < 0.55f) lerp(0.38f, 1.0f, k / 0.55f) else lerp(1.0f, 0.65f, (k - 0.55f) / 0.45f)
                    battleShatterProgress = lerp(0.08f, 0.85f, k)
                    battleTransitionAlpha = if (k < 0.55f) lerp(0.50f, 0.96f, k / 0.55f) else lerp(0.96f, 0.72f, (k - 0.55f) / 0.45f)
                }
                else -> {
                    // Phase 3: Reveal new scene cleanly as shards dissolve and blur clears
                    val k = (p - 0.68f) / 0.32f
                    battleTransitionPhase = BattleTransitionPhase.REVEAL
                    battleBlurFactor = lerp(0.65f, 0f, k)
                    battleShatterProgress = lerp(0.85f, 1.35f, k)
                    battleTransitionAlpha = lerp(0.72f, 0f, k)
                }
            }
            if (battleTransitionTimer <= 0f) {
                battleTransitionAlpha = 0f
                battleTransitionLabel = ""
                battleTransitionPhase = BattleTransitionPhase.NONE
                battleBlurFactor = 0f
                battleShatterProgress = 0f
                emitHudSnapshot()
            }
        }
        updateWoodDebris(dt)
        if (portalCooldown > 0f) portalCooldown = (portalCooldown - dt).coerceAtLeast(0f)
        if (!inBattlePhase()) {
            updateGroundDrops(dt)
        } else {
            updateBattleDissolveDrops(dt)
        }

        // Smooth camera yaw inertia decay (paused during cutscenes so camera stays cinematic)
        val rawDrag = input.consumeTouchCameraDelta()
        if (phase == GamePhase.EXPLORE) {
            camYaw += rawDrag
            camYawVel = damp(camYawVel + rawDrag * 2.8f, 0f, 8.5f, dt)
            camYaw += camYawVel * dt
        } else {
            camYawVel = 0f
        }

        // Real breathing cadence reacts to effort & combat tension
        val breathRate = if (phase == GamePhase.BATTLE || phase == GamePhase.BATTLE_INTRO) 2.75f + heroMoveSpeedNorm * 1.2f else 1.55f + heroMoveSpeedNorm * 1.65f
        heroBreathPhase += dt * breathRate

        // Turning velocity drives bank lean & cape lateral whip
        val dYaw = normalizeAngle(heroYaw - heroPrevYaw)
        heroTurnVel = damp(heroTurnVel, (dYaw / dt).coerceIn(-6.5f, 6.5f), 11f, dt)
        heroBankRoll = damp(heroBankRoll, (-heroTurnVel * 0.085f * heroMoveSpeedNorm).coerceIn(-0.24f, 0.24f), 9f, dt)
        heroPrevYaw = heroYaw

        updateParticles(dt)

        when (phase) {
            GamePhase.TITLE -> updateTitleOrbit(dt)
            GamePhase.EXPLORE -> {
                updateExploration(dt)
                updateOldManIdle(dt)
            }
            GamePhase.CUTSCENE -> updateCutscene(dt)
            GamePhase.BATTLE_INTRO, GamePhase.BATTLE -> updateGrandiaBattle(dt)
            GamePhase.VICTORY, GamePhase.DEFEAT -> updateVictoryCamera(dt)
            GamePhase.PAUSED -> Unit
        }

        if (phase != GamePhase.CUTSCENE || (cutsceneMode != CutsceneMode.BEACH_AWAKENING && cutsceneMode != CutsceneMode.BEACH_FLASHBACK)) {
            useOpeningPoseOverride = false
            skipHeroForFpv = false
        }

        val inBattle = (phase == GamePhase.BATTLE || phase == GamePhase.BATTLE_INTRO)
        if (!useOpeningPoseOverride) {
            heroAnimator.update(
                dt = dt,
                move = heroMoveSpeedNorm,
                walkPhase = heroWalkPhase,
                breathPhase = heroBreathPhase,
                globalTime = globalTime,
                inBattle = inBattle,
                swordDrawnBlend = swordDrawnBlend,
                swordDrawReach = swordDrawReach,
                activeMove = heroActiveMove,
                moveT = heroActionAnimT,
                hurtTimer = heroHurtTimer,
                hurtMaxTimer = heroHurtMaxTimer,
                hurtSideSign = heroHurtSideSign,
            )
        }

        if (inBattle && battleEnemies.isNotEmpty()) {
            val activeId = actingEnemySlotId
            for (slot in battleEnemies) {
                val eAnim = when {
                    slot.deathTimer > 0f || slot.isDefeated -> EnemyAttackAnim.DEAD
                    battleFlow == BattleFlowState.ENEMY_ACTING && slot.slotId == activeId && actorSubState == ActorMoveSubState.STRIKE -> EnemyAttackAnim.ATTACKING
                    slot.runSpeedNorm > 0.14f -> EnemyAttackAnim.WALKING
                    slot.isChargingAct -> EnemyAttackAnim.CONJURING
                    else -> EnemyAttackAnim.IDLE_BREATHING
                }
                val deathDur = if (slot.isBossPart) 2.4f else enemyDeathDuration
                val dProg = when {
                    slot.deathTimer > 0f -> (1f - slot.deathTimer / deathDur).coerceIn(0f, 1f)
                    slot.isDefeated -> 1f
                    else -> 0f
                }
                MonsterPoseAnimator.computePose(
                    archetype = slot.entity.archetype,
                    animPhase = slot.entity.animPhase,
                    runNorm = slot.runSpeedNorm,
                    isAlert = true,
                    attackAnim = eAnim,
                    strikeProgress = slot.strikeProg,
                    hitFlash = slot.entity.hitFlash,
                    globalTime = globalTime,
                    out = slot.pose,
                    dt = dt,
                    deathProgress = dProg,
                    hurtTimer = slot.hurtTimer,
                    hurtMaxTimer = slot.hurtMaxTimer,
                    hurtIntensity = slot.hurtIntensity,
                    hurtSideSign = slot.hurtSideSign,
                )
                slot.haloAngle += slot.pose.haloSpinRate * dt
            }
            wraithHaloAngle += 48f * dt
        } else {
            wraithHaloAngle += 48f * dt
        }

        updateCapePhysics(dt)
    }

    /**
     * Smooth momentum-coupled cloth cape wave simulation.
     */
    private fun updateCapePhysics(dt: Float) {
        val velSpeed = (heroGroundSpeed / 5.8f).coerceIn(0f, 1.55f)
        val breeze = sin(globalTime * 1.75f) * 0.075f + sin(globalTime * 3.1f) * 0.032f
        val breathLift = (sin(heroBreathPhase) * 0.5f + 0.5f) * 0.03f

        for (i in 0 until HeroBuilder.CAPE_SEGMENTS) {
            val weight = 0.52f + i * 0.20f
            val wave = sin(globalTime * (3.9f + velSpeed * 7.2f) - i * 0.92f) * (0.06f + velSpeed * 0.16f)
            val parentX = if (i == 0) (0.14f + velSpeed * 0.58f + breeze + breathLift) else capeAngleX[i - 1]
            val targetX = (parentX * (0.94f - i * 0.035f) + wave * weight).coerceIn(0.05f, 1.25f)

            val springK = 32f - i * 3.0f
            val damping = 6.2f - i * 0.4f
            val accX = (targetX - capeAngleX[i]) * springK - capeVelX[i] * damping
            capeVelX[i] += accX * dt
            capeAngleX[i] = (capeAngleX[i] + capeVelX[i] * dt).coerceIn(0.02f, 1.32f)

            val turnWhip = -heroTurnVel * (0.11f + i * 0.04f)
            val sideWave = cos(globalTime * 2.3f - i * 0.78f) * (0.025f + velSpeed * 0.07f)
            val parentZ = if (i == 0) turnWhip else capeAngleZ[i - 1] * 0.88f
            val targetZ = (parentZ + sideWave).coerceIn(-0.72f, 0.72f)
            val accZ = (targetZ - capeAngleZ[i]) * (springK * 0.85f) - capeVelZ[i] * damping
            capeVelZ[i] += accZ * dt
            capeAngleZ[i] = (capeAngleZ[i] + capeVelZ[i] * dt).coerceIn(-0.78f, 0.78f)
        }
    }

    private fun updateTitleOrbit(dt: Float) {
        heroVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = damp(heroMoveSpeedNorm, 0f, 8f, dt)
        swordDrawnBlend = damp(swordDrawnBlend, 0f, 5f, dt)
        swordDrawReach = damp(swordDrawReach, 0f, 7f, dt)
        heroActiveMove = HeroAnimMove.IDLE_OR_RUN
        updateMonstersPatrolOnly(dt)
        val angle = globalTime * 0.22f + PI.toFloat() + 0.45f
        val focus = heroPos + Vec3(0f, 1.38f, 0f)
        val desired = Vec3(focus.x + sin(angle) * 5.2f, 2.3f, focus.z + cos(angle) * 5.2f)
        val safe = labyrinth.clipCameraPos(focus, desired)
        camPos = dampVec(camPos, safe, 4.5f, dt)
        camLook = dampVec(camLook, focus + Vec3(0f, 0.14f, 0f), 6f, dt)
    }

    private fun updateExploration(dt: Float) {
        swordDrawnBlend = damp(swordDrawnBlend, 0f, 5.5f, dt)
        swordDrawReach = damp(swordDrawReach, 0f, 8f, dt)
        heroActiveMove = HeroAnimMove.IDLE_OR_RUN

        camYaw -= input.getCameraTurnRate() * 2.15f * dt
        val pitchRate = input.getCameraPitchRate()
        if (kotlin.math.abs(pitchRate) > 0.01f) {
            camPitchOffset = (camPitchOffset + pitchRate * 1.45f * dt).coerceIn(-0.95f, 1.85f)
        }

        val moveX = input.getMoveX()
        val moveFwd = input.getMoveForward()
        val inputMag = hypot(moveX.toDouble(), moveFwd.toDouble()).toFloat().coerceAtMost(1f)

        val maxSpeed = if (input.isSprintHeld()) FieldChaseRules.HERO_SPRINT_SPEED else FieldChaseRules.HERO_WALK_SPEED
        val desiredVel = if (inputMag > 0.04f) {
            val camForward = dirFromYaw(camYaw)
            val camRight = Vec3(-camForward.z, 0f, camForward.x)
            val dir = (camForward * moveFwd + camRight * moveX).normalized()
            dir * (maxSpeed * (inputMag * inputMag * 0.35f + inputMag * 0.65f))
        } else {
            Vec3.ZERO
        }

        // Real acceleration / grounded deceleration curves eliminate robotic snap-stops!
        val response = if (inputMag > 0.04f) 11.5f else 13.0f
        heroVel = dampVec(heroVel, desiredVel, response, dt)
        val speed = heroVel.length()
        heroGroundSpeed = speed
        heroMoveSpeedNorm = (speed / maxSpeed).coerceIn(0f, 1f)

        if (speed > 0.06f) {
            val prevPos = heroPos
            heroPos = when (worldZone) {
                WorldZone.BEACH -> {
                    val raw = heroPos + heroVel * dt
                    // Strictly bounded corridor along sand: cliff on left (-X), ocean in front (+Z), forest edge behind (-Z), forest gate on right (+X)
                    Vec3(raw.x.coerceIn(-9.5f, 18.2f), 0f, raw.z.coerceIn(-3.5f, 4.7f))
                }
                WorldZone.GROTTO -> {
                    val raw = heroPos + heroVel * dt
                    val minZ = if (dryadDefeated) -13.0f else 1.2f
                    val maxZ = if (grottoRootsProgress > 0.1f && !dryadDefeated) 4.6f else 14.4f
                    Vec3(raw.x.coerceIn(-7.2f, 7.2f), 0f, raw.z.coerceIn(minZ, maxZ))
                }
                WorldZone.WORLD_MAP -> {
                    val raw = heroPos + heroVel * dt
                    val nx = raw.x / 14.5f
                    val nz = raw.z / 17.5f
                    val rad = hypot(nx.toDouble(), nz.toDouble()).toFloat()
                    if (rad > 1f) Vec3(raw.x / rad, 0f, raw.z / rad) else Vec3(raw.x, 0f, raw.z)
                }
                WorldZone.HIGHLAND_WORLD_MAP -> {
                    val raw = heroPos + heroVel * dt
                    val nx = raw.x / 22.8f
                    val nz = raw.z / 21.8f
                    val rad = hypot(nx.toDouble(), nz.toDouble()).toFloat()
                    if (rad > 1f) Vec3(raw.x / rad, 0f, raw.z / rad) else Vec3(raw.x, 0f, raw.z)
                }
                WorldZone.CAVERN -> cavernMap.resolveCollision(heroPos + heroVel * dt, 0.56f, solvedCavernPuzzleIds)
                WorldZone.VILLAGE -> SettlementData.villageLayout.resolveCollision(heroPos + heroVel * dt, 0.58f)
                WorldZone.MOUNTAIN_CITY -> SettlementData.cityLayout.resolveCollision(heroPos + heroVel * dt, 0.58f)
                WorldZone.INTERIOR -> currentInterior()?.resolveCollision(heroPos + heroVel * dt, 0.52f) ?: (heroPos + heroVel * dt)
                WorldZone.LABYRINTH -> labyrinth.resolveCollision(heroPos + heroVel * dt, 0.56f)
                WorldZone.TEST_ROOM -> {
                    val raw = heroPos + heroVel * dt
                    val dist = hypot(raw.x.toDouble(), raw.z.toDouble()).toFloat()
                    if (dist > 15.6f) Vec3(raw.x / dist * 15.6f, 0f, raw.z / dist * 15.6f) else Vec3(raw.x, 0f, raw.z)
                }
            }
            // Compute actual post-collision speed so hero doesn't run in place against cliffs
            val actualDisp = (heroPos - prevPos).length() / dt
            val actualNorm = (actualDisp / maxSpeed).coerceIn(0f, 1f)
            heroMoveSpeedNorm = damp(heroMoveSpeedNorm, actualNorm, 16f, dt)
            val targetYaw = yawFromDir(heroVel.x, heroVel.z)
            heroYaw = lerpAngle(heroYaw, targetYaw, 1f - exp(-11.5f * dt))
            advanceWalkCycleAndDust(actualDisp, dt)
        } else {
            heroMoveSpeedNorm = damp(heroMoveSpeedNorm, 0f, 12f, dt)
        }

        if (worldZone == WorldZone.BEACH) {
            // Auto-enter Forest Labyrinth upon reaching the shrouded archway — no confirmation prompt!
            if (portalCooldown <= 0f && battleTransitionTimer <= 0f && (beachGatePos - heroPos).length() <= 2.65f) {
                portalCooldown = 2.0f
                audioEngine?.playDoorOpen()
                triggerTransition("FLORESTA LABIRINTO", 0.95f) {
                    enterLabyrinthFromBeach()
                }
                return
            }
            // Sweeping coastal camera showing cliff behind, ocean on the side, and clear path to forest archway
            val camBack = -dirFromYaw(camYaw)
            val focus = heroPos + heroVel * 0.12f + Vec3(0f, 1.45f, 0f)
            val desiredCam = heroPos + camBack * 6.4f + Vec3(0f, (2.95f + camPitchOffset).coerceAtLeast(1.65f), 0f)
            val clamped = Vec3(desiredCam.x.coerceIn(-12.5f, 20.5f), desiredCam.y.coerceAtLeast(1.6f), desiredCam.z.coerceIn(-5.0f, 10.5f))
            camPos = dampVec(camPos, clamped, 7.5f, dt)
            camLook = dampVec(camLook, focus + dirFromYaw(camYaw) * 1.4f + Vec3(0f, -camPitchOffset * 0.22f, 0f), 9.5f, dt)
            return
        }

        if (worldZone == WorldZone.WORLD_MAP) {
            // Coastal peninsula links ONLY Forest Grotto <-> Caverna Úmida
            if (portalCooldown <= 0f && battleTransitionTimer <= 0f) {
                if ((worldCavernNodePos - heroPos).length() <= 2.85f) {
                    portalCooldown = 2.0f
                    audioEngine?.playDoorOpen()
                    triggerTransition("CAVERNA ÚMIDA", 0.92f) {
                        enterCavernZone()
                    }
                    return
                }
                if ((worldForestNodePos - heroPos).length() <= 2.85f) {
                    portalCooldown = 2.0f
                    audioEngine?.playDoorOpen()
                    triggerTransition("GRUTA DAS RAÍZES", 0.88f) {
                        enterGrottoFromWorldMap()
                    }
                    return
                }
            }
            if (linaJoined) updateLinaExplorationFollow(dt)
            if (rafahJoined) updateRafahExplorationFollow(dt)
            val camBack = -dirFromYaw(camYaw)
            val focus = heroPos + heroVel * 0.12f + Vec3(0f, 0.7f, 0f)
            val desiredCam = heroPos + camBack * 10.6f + Vec3(0f, (8.0f + camPitchOffset * 1.6f).coerceIn(4.6f, 12.2f), 0f)
            camPos = dampVec(camPos, desiredCam, 6.5f, dt)
            camLook = dampVec(camLook, focus + dirFromYaw(camYaw) * 1.5f + Vec3(0f, -camPitchOffset * 0.25f, 0f), 8.2f, dt)
            return
        }
        if (worldZone == WorldZone.HIGHLAND_WORLD_MAP) {
            // Separate sunlit alpine World Map linking Caverna Úmida (Floor 3 sunlit exit) <-> Vila de Cinzabruna <-> Cidadela de Alta Pedra
            if (portalCooldown <= 0f && battleTransitionTimer <= 0f) {
                if ((highlandCavernExitNodePos - heroPos).length() <= 2.95f) {
                    portalCooldown = 2.0f
                    audioEngine?.playDoorOpen()
                    triggerTransition("CAVERNA • ANDAR 3", 0.92f) {
                        enterCavernFloor3FromHighland()
                    }
                    return
                }
                if ((highlandVillageNodePos - heroPos).length() <= 3.05f) {
                    portalCooldown = 2.0f
                    audioEngine?.playDoorOpen()
                    triggerTransition("VILA DE CINZABRUNA", 0.92f) {
                        enterSettlementZone(WorldZone.VILLAGE)
                    }
                    return
                }
                if ((highlandCityNodePos - heroPos).length() <= 3.25f) {
                    portalCooldown = 2.0f
                    audioEngine?.playDoorOpen()
                    triggerTransition("CIDADELA DE ALTA PEDRA", 0.95f) {
                        enterSettlementZone(WorldZone.MOUNTAIN_CITY)
                    }
                    return
                }
            }
            if (linaJoined) updateLinaExplorationFollow(dt)
            if (rafahJoined) updateRafahExplorationFollow(dt)
            val camBack = -dirFromYaw(camYaw)
            val focus = heroPos + heroVel * 0.12f + Vec3(0f, 0.7f, 0f)
            val desiredCam = heroPos + camBack * 12.2f + Vec3(0f, (9.0f + camPitchOffset * 1.8f).coerceIn(5.0f, 13.6f), 0f)
            camPos = dampVec(camPos, desiredCam, 6.5f, dt)
            camLook = dampVec(camLook, focus + dirFromYaw(camYaw) * 1.6f + Vec3(0f, -camPitchOffset * 0.25f, 0f), 8.2f, dt)
            return
        }
        if (worldZone == WorldZone.VILLAGE || worldZone == WorldZone.MOUNTAIN_CITY) {
            val layout = SettlementData.layoutFor(worldZone)!!
            updateSettlementNpcs(layout, dt)
            if (linaJoined) updateLinaExplorationFollow(dt)
            if (rafahJoined) updateRafahExplorationFollow(dt)
            if (portalCooldown <= 0f && battleTransitionTimer <= 0f && (layout.exitPos - heroPos).length() <= 3.0f) {
                val fromZone = worldZone
                portalCooldown = 2.0f
                audioEngine?.playDoorOpen()
                triggerTransition("PLANALTO DAS MONTANHAS ALTAS", 0.88f) {
                    enterHighlandWorldMapZone(fromZone = fromZone)
                }
                return
            }
            val camBack = -dirFromYaw(camYaw)
            val lookAhead = heroVel * 0.14f
            val focus = heroPos + lookAhead + Vec3(0f, 1.55f, 0f)
            val desiredCam = heroPos + camBack * (6.8f + heroMoveSpeedNorm * 0.7f) + Vec3(0f, (3.65f + camPitchOffset).coerceAtLeast(1.9f), 0f)
            camPos = dampVec(camPos, desiredCam, 8.2f, dt)
            camLook = dampVec(camLook, focus + dirFromYaw(camYaw) * 1.5f + Vec3(0f, -camPitchOffset * 0.22f, 0f), 10.0f, dt)
            return
        }
        if (worldZone == WorldZone.INTERIOR) {
            val interior = currentInterior()
            if (interior == null) {
                enterSettlementZone(WorldZone.VILLAGE)
                return
            }
            updateNpcs(interior.npcs, dt)
            if (linaJoined) updateLinaExplorationFollow(dt)
            if (rafahJoined) updateRafahExplorationFollow(dt)
            if (portalCooldown <= 0f && battleTransitionTimer <= 0f && (interior.exitPos - heroPos).length() <= 1.55f) {
                portalCooldown = 1.8f
                audioEngine?.playDoorOpen()
                val parentLabel = if (interior.parentZone == WorldZone.MOUNTAIN_CITY) "CIDADELA DE ALTA PEDRA" else "VILA DE CINZABRUNA"
                triggerTransition(parentLabel, 0.72f) {
                    exitInterior()
                }
                return
            }
            // Cozy JRPG cutaway camera kept comfortably behind & above while clamped inside the room walls
            val camBack = -dirFromYaw(camYaw)
            val lookAhead = heroVel * 0.08f
            val focus = heroPos + lookAhead + Vec3(0f, 1.38f, 0f)
            val distBack = if (interior.theme == InteriorTheme.CASTLE_HALL) 5.8f else 4.9f
            val heightUp = if (interior.theme == InteriorTheme.CASTLE_HALL) 3.4f else 2.95f
            val rawCam = heroPos + camBack * distBack + Vec3(0f, (heightUp + camPitchOffset * 0.7f).coerceIn(2.05f, 4.4f), 0f)
            val clampedCam = Vec3(
                rawCam.x.coerceIn(-interior.halfW + 0.55f, interior.halfW - 0.55f),
                rawCam.y.coerceAtLeast(2.05f),
                rawCam.z.coerceIn(-interior.halfD + 0.75f, interior.halfD + 4.35f),
            )
            camPos = dampVec(camPos, clampedCam, 8.5f, dt)
            camLook = dampVec(camLook, focus + dirFromYaw(camYaw) * 0.85f, 10.5f, dt)
            return
        }

        if (worldZone == WorldZone.CAVERN) {
            // Return to World Map only from Floor 1 southern exit arch
            if (currentCavernFloor == 1 && portalCooldown <= 0f && battleTransitionTimer <= 0f &&
                (cavernMap.entrancePos - heroPos).length() <= 1.65f && heroPos.z >= cavernMap.entrancePos.z - 1.55f
            ) {
                portalCooldown = 2.0f
                audioEngine?.playDoorOpen()
                triggerTransition("MAPA MUNDIAL", 0.88f) {
                    enterWorldMapZone(fromCavern = true)
                }
                return
            }
            // Staircase down -> next cavern floor
            val downStairs = cavernMap.stairsDownPos
            if (downStairs != null && currentCavernFloor < CavernMap.FLOOR_COUNT &&
                portalCooldown <= 0f && battleTransitionTimer <= 0f &&
                (downStairs - heroPos).length() <= 2.25f
            ) {
                val nextFloor = currentCavernFloor + 1
                portalCooldown = 2.2f
                audioEngine?.playDoorOpen()
                triggerTransition("CAVERNA • ANDAR $nextFloor", 0.92f) {
                    enterCavernFloor(nextFloor, fromAbove = false)
                }
                return
            }
            // Natural rock doorway up -> previous cavern floor
            val upStairs = cavernMap.stairsUpPos
            if (upStairs != null && currentCavernFloor > 1 &&
                portalCooldown <= 0f && battleTransitionTimer <= 0f &&
                (upStairs - heroPos).length() <= 2.25f
            ) {
                val prevFloor = currentCavernFloor - 1
                portalCooldown = 2.2f
                audioEngine?.playDoorOpen()
                triggerTransition("CAVERNA • ANDAR $prevFloor", 0.92f) {
                    enterCavernFloor(prevFloor, fromAbove = true)
                }
                return
            }
            // Floor 3 brightly sunlit exit tunnel -> Separate Highland World Map!
            val sunlit = cavernMap.sunlitExitPos
            if (sunlit != null && currentCavernFloor == 3 &&
                portalCooldown <= 0f && battleTransitionTimer <= 0f &&
                (sunlit - heroPos).length() <= 3.1f
            ) {
                portalCooldown = 2.2f
                worldExitUnlocked = true
                audioEngine?.playDoorOpen()
                triggerTransition("PLANALTO DAS MONTANHAS ALTAS", 1.05f) {
                    enterHighlandWorldMapZone(fromZone = WorldZone.CAVERN)
                }
                return
            }
            // Smooth chest lid opening animation for all cavern chests
            for (ch in cavernMap.chests) {
                val targetAngle = if (ch.id in openedCavernChestIds) 112f else 0f
                val cur = cavernChestLidAngles[ch.id] ?: 0f
                cavernChestLidAngles[ch.id] = damp(cur, targetAngle, 7.5f, dt)
            }
            // Floor 2: Lina Rescue Cutscene trigger when approaching the central amphitheater!
            val linaSpot = cavernMap.linaEventPos
            if (currentCavernFloor == 2 && !linaJoined && linaSpot != null &&
                battleTransitionTimer <= 0f &&
                (linaSpot - heroPos).length() <= 12.0f
            ) {
                startLinaRescueCutscene()
                return
            }
            if (linaJoined) {
                updateLinaExplorationFollow(dt)
            }
            updateMonstersAI(dt)
            val camBack = -dirFromYaw(camYaw)
            val lookAhead = heroVel * 0.16f
            val focus = heroPos + lookAhead + Vec3(0f, 1.48f, 0f)
            val desiredCam = heroPos + camBack * (5.9f + heroMoveSpeedNorm * 0.65f) + Vec3(0f, (3.15f + heroMoveSpeedNorm * 0.25f + camPitchOffset).coerceAtLeast(1.75f), 0f)
            val clipped = cavernMap.clipCameraPos(focus, desiredCam)
            val clippedDist = (clipped - focus).length().coerceAtLeast(2.2f)
            camSafeDist = if (clippedDist < camSafeDist) damp(camSafeDist, clippedDist, 14f, dt) else damp(camSafeDist, clippedDist, 4.2f, dt)
            val finalCam = focus + (desiredCam - focus).normalized() * camSafeDist
            camPos = dampVec(camPos, finalCam, 9.0f, dt)
            camLook = dampVec(camLook, focus + dirFromYaw(camYaw) * 1.3f + Vec3(0f, -camPitchOffset * 0.22f, 0f), 11.0f, dt)
            return
        }
        if (worldZone == WorldZone.TEST_ROOM) {
            if (linaJoined) updateLinaExplorationFollow(dt)
            if (rafahJoined) updateRafahExplorationFollow(dt)
            updateMonstersAI(dt)
            val camBack = -dirFromYaw(camYaw)
            val lookAhead = heroVel * 0.16f
            val focus = heroPos + lookAhead + Vec3(0f, 1.50f, 0f)
            val desiredCam = heroPos + camBack * (6.4f + heroMoveSpeedNorm * 0.6f) + Vec3(0f, (3.4f + camPitchOffset).coerceAtLeast(1.8f), 0f)
            camPos = dampVec(camPos, desiredCam, 8.2f, dt)
            camLook = dampVec(camLook, focus + dirFromYaw(camYaw) * 1.4f + Vec3(0f, -camPitchOffset * 0.22f, 0f), 10.5f, dt)
            return
        }
        if (linaJoined && (worldZone == WorldZone.LABYRINTH || worldZone == WorldZone.GROTTO || worldZone == WorldZone.WORLD_MAP || worldZone == WorldZone.HIGHLAND_WORLD_MAP || worldZone == WorldZone.CAVERN || worldZone == WorldZone.VILLAGE || worldZone == WorldZone.MOUNTAIN_CITY || worldZone == WorldZone.INTERIOR)) {
            updateLinaExplorationFollow(dt)
        }
        if (rafahJoined && (worldZone == WorldZone.LABYRINTH || worldZone == WorldZone.GROTTO || worldZone == WorldZone.WORLD_MAP || worldZone == WorldZone.HIGHLAND_WORLD_MAP || worldZone == WorldZone.CAVERN || worldZone == WorldZone.VILLAGE || worldZone == WorldZone.MOUNTAIN_CITY || worldZone == WorldZone.INTERIOR)) {
            updateRafahExplorationFollow(dt)
        }

        if (worldZone == WorldZone.GROTTO) {
            if (portalCooldown <= 0f && battleTransitionTimer <= 0f && dryadDefeated && (grottoExitDoorPos - heroPos).length() <= 2.8f) {
                portalCooldown = 2.0f
                audioEngine?.playDoorOpen()
                triggerTransition("MAPA MUNDIAL", 0.92f) {
                    enterWorldMapZone(fromCavern = false)
                }
                return
            }
            // Trigger menacing Giant Dryad cutscene when player creeps deeper north!
            if (!dryadDefeated && !grottoBossIntroActive && heroPos.z <= 3.0f) {
                grottoBossIntroActive = true
                cutsceneMode = CutsceneMode.DRYAD_INTRO
                cutsceneTimer = 0f
                grottoRootsDustDone = false
                grottoRootsProgress = 0f
                heroVel = Vec3.ZERO
                heroGroundSpeed = 0f
                heroMoveSpeedNorm = 0f
                dialogueSpeaker = ""
                dialogueText = "*Um grunhido profundo e ancestral ecoa pelas raízes...*"
                dialogueSubtle = true
                screenShake = 0.65f
                phase = GamePhase.CUTSCENE
                input.clearTransient()
                emitHudSnapshot()
                return
            }
            // Gentle atmospheric grotto camera (no labyrinth walls!)
            val camBack = -dirFromYaw(camYaw)
            val focus = heroPos + heroVel * 0.14f + Vec3(0f, 1.52f, 0f)
            val desiredCam = heroPos + camBack * 6.4f + Vec3(0f, (3.35f + camPitchOffset).coerceAtLeast(1.8f), 0f)
            val clamped = Vec3(desiredCam.x.coerceIn(-7.8f, 7.8f), desiredCam.y, desiredCam.z.coerceIn(-14.2f, 15.6f))
            camPos = dampVec(camPos, clamped, 7.5f, dt)
            camLook = dampVec(camLook, focus + dirFromYaw(camYaw) * 1.6f + Vec3(0f, -camPitchOffset * 0.22f, 0f), 9.5f, dt)
            return
        }

        // Auto-open & enter the Labyrinth wooden exit door on walk-up (zero confirmation button!)
        if (worldZone == WorldZone.LABYRINTH && portalCooldown <= 0f && battleTransitionTimer <= 0f) {
            val doorDist = (labyrinth.exitDoorPos - heroPos).length()
            if (doorOpened && doorDist <= 2.65f) {
                portalCooldown = 2.0f
                audioEngine?.playDoorOpen()
                triggerTransition("GRUTA DAS RAÍZES", 0.88f) {
                    enterGrottoZone()
                }
                return
            } else if (stats.hasDoorKey && !doorOpened && doorDist <= 2.55f) {
                heroVel = Vec3.ZERO
                heroGroundSpeed = 0f
                heroMoveSpeedNorm = 0f
                input.clearTransient()
                cutsceneMode = CutsceneMode.OPEN_DOOR
                cutsceneTimer = 0f
                doorDustSpawned = false
                heroActiveMove = HeroAnimMove.DOOR_PULL
                heroActionAnimT = 0f
                dialogueSpeaker = ""
                dialogueText = ""
                dialogueSubtle = false
                phase = GamePhase.CUTSCENE
                emitHudSnapshot()
                return
            }
        }

        updateMonstersAI(dt)

        // Smooth spring-damped third-person chase camera with gentle look-ahead!
        val camBack = -dirFromYaw(camYaw)
        val lookAhead = heroVel * 0.16f
        val focus = heroPos + lookAhead + Vec3(0f, 1.48f, 0f)
        val desiredCam = heroPos + camBack * (5.9f + heroMoveSpeedNorm * 0.65f) + Vec3(0f, (3.15f + heroMoveSpeedNorm * 0.25f + camPitchOffset).coerceAtLeast(1.75f), 0f)
        val clipped = labyrinth.clipCameraPos(focus, desiredCam)
        val clippedDist = (clipped - focus).length().coerceAtLeast(2.2f)
        // Smooth distance shrink & relaxed expansion avoids jarring cliff wall pops!
        camSafeDist = if (clippedDist < camSafeDist) {
            damp(camSafeDist, clippedDist, 14f, dt)
        } else {
            damp(camSafeDist, clippedDist, 4.2f, dt)
        }
        val finalCam = focus + (desiredCam - focus).normalized() * camSafeDist
        camPos = dampVec(camPos, finalCam, 9.0f, dt)
        camLook = dampVec(camLook, focus + dirFromYaw(camYaw) * 1.3f + Vec3(0f, -camPitchOffset * 0.22f, 0f), 11.0f, dt)
    }

    private fun advanceWalkCycleAndDust(groundSpeed: Float, dt: Float) {
        heroWalkPhase += dt * (groundSpeed * 2.05f + 0.3f)
        val stepSign = if (sin(heroWalkPhase) >= 0f) 1f else -1f
        if (stepSign != heroLastFootstepSign && groundSpeed > 2.4f) {
            heroLastFootstepSign = stepSign
            // Subtle mossy dust puff on each footfall!
            val sideOff = Vec3(cos(heroYaw) * stepSign * 0.18f, 0.06f, -sin(heroYaw) * stepSign * 0.18f)
            spawnDust(heroPos + sideOff, 3, 0.56f, 0.52f, 0.42f)
            audioEngine?.playFootstep()
        }
    }

    private fun updateOldManIdle(dt: Float) {
        if (oldManState == OldManState.WAITING_AT_DOOR) {
            val d = (heroPos - oldManPos).length()
            val targetYaw = if (d < 8.5f) {
                yawFromDir(heroPos.x - oldManPos.x, heroPos.z - oldManPos.z)
            } else {
                0f
            }
            oldManYaw = lerpAngle(oldManYaw, targetYaw, 1f - exp(-3.8f * dt))
        }
    }

    private fun tryInteractOrAmbush() {
        // Priority 1: Collect nearest physical ground drop in the current zone
        val nearbyDrop = findNearestCollectibleDrop(2.9f)
        if (nearbyDrop != null) {
            collectGroundDrop(nearbyDrop)
            return
        }

        // Portals & zone exits auto-enter on touch (no manual confirmation button needed).
        if (worldZone == WorldZone.BEACH || worldZone == WorldZone.WORLD_MAP || worldZone == WorldZone.HIGHLAND_WORLD_MAP) {
            return
        }

        // 0. Grotto Save Crystal Altar & Chest (weapon leaps out onto the ground!)
        if (worldZone == WorldZone.GROTTO) {
            if ((savePointPos - heroPos).length() <= 3.1f) {
                stats = stats.copy(
                    hp = stats.maxHp,
                    fury = stats.maxFury,
                    mp = stats.maxMp,
                )
                saveBannerText = "PV/SP/MP restaurados • Escolha um slot para salvar!"
                saveBannerTimer = 3.8f
                spawnBurst(savePointPos + Vec3(0f, 1.45f, 0f), 28, 0.34f, 0.95f, 1.0f)
                triggerImpactWave(savePointPos, 0.38f, 0.94f, 1.0f)
                audioEngine?.playSaveCrystal()
                onSavePickerRequested?.invoke()
                emitHudSnapshot()
                return
            }
            if (!chestOpened && (chestPos - heroPos).length() <= 3.0f) {
                chestOpened = true
                spawnChestDrop(
                    zone = WorldZone.GROTTO,
                    origin = chestPos,
                    chestYawDeg = -35f,
                    itemId = RpgCatalog.CHEST_WEAPON_ID,
                    label = "Lâmina das Raízes Mortas",
                )
                dropBannerText = "Um tesouro saltou do baú! Toque nele ou aperte Coletar."
                dropBannerTimer = 4.6f
                spawnBurst(chestPos + Vec3(0f, 0.8f, 0f), 30, 1.0f, 0.84f, 0.28f)
                audioEngine?.playChestOpen()
                emitHudSnapshot()
                return
            }
            return
        }

        // 0c. Damp Cavern interactions (Save Crystal, Rune Puzzle Switches, Multiple Chests, Ambush Combat)
        if (worldZone == WorldZone.CAVERN) {
            if ((cavernMap.savePointPos - heroPos).length() <= 3.1f) {
                stats = stats.copy(hp = stats.maxHp, fury = stats.maxFury, mp = stats.maxMp)
                linaHp = linaMaxHp; linaSp = linaMaxSp; linaMp = linaMaxMp
                rafahHp = rafahMaxHp; rafahSp = rafahMaxSp; rafahMp = rafahMaxMp
                saveBannerText = "PV/SP/MP restaurados • Escolha um slot para salvar!"
                saveBannerTimer = 3.8f
                spawnBurst(cavernMap.savePointPos + Vec3(0f, 1.45f, 0f), 28, 0.36f, 0.95f, 1.0f)
                triggerImpactWave(cavernMap.savePointPos, 0.36f, 0.92f, 1.0f)
                audioEngine?.playSaveCrystal()
                onSavePickerRequested?.invoke()
                emitHudSnapshot()
                return
            }
            // Check Rune Puzzle Switch pillars on this floor
            for (puz in cavernMap.puzzles) {
                if (puz.id in solvedCavernPuzzleIds) continue
                puz.switchPositions.forEachIndexed { idx, swPos ->
                    val swKey = "${puz.id}_$idx"
                    if (swKey !in activatedSwitchKeys && (swPos - heroPos).length() <= 2.7f) {
                        activatedSwitchKeys.add(swKey)
                        val r = ((puz.colorHex shr 16) and 0xFF) / 255f
                        val g = ((puz.colorHex shr 8) and 0xFF) / 255f
                        val b = (puz.colorHex and 0xFF) / 255f
                        spawnBurst(swPos + Vec3(0f, 1.6f, 0f), 28, r, g, b)
                        triggerImpactWave(swPos, r, g, b)
                        audioEngine?.playSaveCrystal()
                        val doneCount = puz.switchPositions.indices.count { "${puz.id}_$it" in activatedSwitchKeys }
                        if (doneCount >= puz.switchPositions.size) {
                            solvedCavernPuzzleIds.add(puz.id)
                            screenShake = 0.45f
                            saveBannerText = "${puz.title} desfeito! Portão de pedra aberto!"
                            saveBannerTimer = 4.6f
                            spawnBurst(puz.gatePos + Vec3(0f, 2.0f, 0f), 42, r, g, b)
                            audioEngine?.playDoorOpen()
                        } else {
                            saveBannerText = "${puz.title}: Runa $doneCount/${puz.switchPositions.size} acesa!"
                            saveBannerTimer = 3.6f
                        }
                        emitHudSnapshot()
                        return
                    }
                }
            }
            // Check all treasure chests on the current floor (jumping drops!)
            for (ch in cavernMap.chests) {
                if (ch.id !in openedCavernChestIds && (ch.pos - heroPos).length() <= 2.95f) {
                    openedCavernChestIds.add(ch.id)
                    if (ch.rewardId == RpgCatalog.CAVERN_CHEST_WEAPON_ID) cavernChestOpened = true
                    spawnCavernChestReward(ch)
                    dropBannerText = "Um tesouro saltou do baú: ${ch.label}! Toque nele ou aperte Coletar."
                    dropBannerTimer = 4.8f
                    spawnBurst(ch.pos + Vec3(0f, 0.85f, 0f), 32, 1.0f, 0.86f, 0.34f)
                    audioEngine?.playChestOpen()
                    emitHudSnapshot()
                    return
                }
            }
            val hitCavernTarget = cavernMonsters.filter { it.alive }.minByOrNull { (it.pos - heroPos).length() }
            if (hitCavernTarget != null && (hitCavernTarget.pos - heroPos).length() <= 3.2f) {
                startBattle(hitCavernTarget, computeEngagementInitiative(hitCavernTarget))
            }
            return
        }

        // 0d. Village & Mountain City outdoor NPCs, enterable building doors, and landmark reflections
        if (worldZone == WorldZone.VILLAGE || worldZone == WorldZone.MOUNTAIN_CITY) {
            val layout = SettlementData.layoutFor(worldZone) ?: return
            // Check enterable building doors first
            val nearbyDoor = InteriorData.doorsFor(worldZone).minByOrNull { (it.doorPos - heroPos).length() }
            if (nearbyDoor != null && (nearbyDoor.doorPos - heroPos).length() <= 3.1f && portalCooldown <= 0f) {
                val targetRoom = InteriorData.byId(nearbyDoor.targetInteriorId)
                if (targetRoom != null) {
                    portalCooldown = 1.6f
                    audioEngine?.playDoorOpen()
                    triggerTransition(targetRoom.title.uppercase(), 0.72f) {
                        enterInterior(targetRoom.id)
                    }
                    return
                }
            }
            if (tryInteractWithNpcList(layout.npcs)) return
            // Landmark story reflections (Kael & Lina develop organically without cloned NPCs!)
            val centerDist = hypot(heroPos.x.toDouble(), heroPos.z.toDouble()).toFloat()
            val reflectionLines = when {
                worldZone == WorldZone.VILLAGE && centerDist <= 3.2f -> SettlementData.VILLAGE_WELL_REFLECTION
                worldZone == WorldZone.MOUNTAIN_CITY && centerDist <= 4.6f -> SettlementData.CITY_FOUNTAIN_REFLECTION
                else -> null
            }
            if (reflectionLines != null) {
                heroVel = Vec3.ZERO
                heroGroundSpeed = 0f
                heroMoveSpeedNorm = 0f
                input.clearTransient()
                dialogueQueue = reflectionLines
                dialogueQueueIdx = 0
                val first = reflectionLines.first()
                dialogueSpeaker = first.speaker
                dialogueText = first.text
                dialogueSubtle = false
                activeTalkNpcId = null
                activeTalkFocusPos = Vec3(0f, 0f, 0f)
                cutsceneMode = CutsceneMode.NPC_TALK
                phase = GamePhase.CUTSCENE
                storyFlags.add("reflected_${worldZone.name.lowercase()}")
                audioEngine?.playUiSelect()
                emitHudSnapshot()
            }
            return
        }

        // 0e. Walkable Interiors (houses, inns, forges, arcane shop, royal castle hall)
        if (worldZone == WorldZone.INTERIOR) {
            val interior = currentInterior() ?: return
            if (tryInteractWithNpcList(interior.npcs)) return
            if ((interior.exitPos - heroPos).length() <= 2.3f && portalCooldown <= 0f) {
                portalCooldown = 1.6f
                audioEngine?.playDoorOpen()
                val parentLabel = if (interior.parentZone == WorldZone.MOUNTAIN_CITY) "CIDADELA DE ALTA PEDRA" else "VILA DE CINZABRUNA"
                triggerTransition(parentLabel, 0.72f) {
                    exitInterior()
                }
            }
            return
        }

        // 1. Talk to / deliver Glândula de Gelo to the Mysterious Old Man in front of the wooden door
        if (oldManState == OldManState.WAITING_AT_DOOR && (oldManPos - heroPos).length() <= 3.35f) {
            heroVel = Vec3.ZERO
            heroGroundSpeed = 0f
            heroMoveSpeedNorm = 0f
            heroYaw = yawFromDir(oldManPos.x - heroPos.x, oldManPos.z - heroPos.z)
            oldManYaw = yawFromDir(heroPos.x - oldManPos.x, heroPos.z - oldManPos.z)
            input.clearTransient()

            if (stats.hasIceGland) {
                // Deliver Glândula de Gelo -> Receive Key -> Start silent departure cutscene!
                val updatedDrops = stats.drops.toMutableMap().apply {
                    remove(RpgCatalog.DROP_ICE_GLAND_ID)
                    this[RpgCatalog.DROP_DOOR_KEY_ID] = 1
                }
                stats = stats.copy(hasIceGland = false, hasDoorKey = true, drops = updatedDrops)
                oldManState = OldManState.GIVING_KEY
                oldManPathIdx = 0
                oldManFade = 1f
                cutsceneMode = CutsceneMode.OLD_MAN_DEPARTURE
                cutsceneTimer = 2.4f
                dialogueSpeaker = "Velho Misterioso"
                dialogueText = "Hmm... um corte limpo. Pegue esta chave."
                dialogueSubtle = false
                phase = GamePhase.CUTSCENE
                spawnBurst(oldManPos + Vec3(0f, 1.32f, 0.25f), 16, 0.96f, 0.80f, 0.36f)
            } else if (!stats.hasDoorKey) {
                val lines = listOf(
                    DialogueLine(
                        "Velho Misterioso",
                        "Uma espada pesada para quem parece ter acabado de despertar. Se pretende atravessar esta floresta, não há outro caminho além desta porta.",
                    ),
                    DialogueLine(
                        "Velho Misterioso",
                        "Meu cachorro está ardendo em febre lá na minha cabana, e só a Glândula de Gelo de um lobo da névoa pode salvá-lo. Traga isso para mim, e a passagem será sua.",
                    ),
                )
                activeTalkNpcId = null
                activeTalkFocusPos = oldManPos
                dialogueQueue = lines
                dialogueQueueIdx = 0
                cutsceneMode = CutsceneMode.NPC_TALK
                dialogueSpeaker = lines.first().speaker
                dialogueText = lines.first().text
                dialogueSubtle = false
                phase = GamePhase.CUTSCENE
            }
            emitHudSnapshot()
            return
        }

        // 2. Open the wooden exit door with the key (pull handle / maçaneta -> reveal pitch black void!)
        if (stats.hasDoorKey && !doorOpened && (labyrinth.exitDoorPos - heroPos).length() <= 3.35f) {
            heroVel = Vec3.ZERO
            heroGroundSpeed = 0f
            heroMoveSpeedNorm = 0f
            input.clearTransient()
            cutsceneMode = CutsceneMode.OPEN_DOOR
            cutsceneTimer = 0f
            doorDustSpawned = false
            heroActiveMove = HeroAnimMove.DOOR_PULL
            heroActionAnimT = 0f
            dialogueSpeaker = ""
            dialogueText = ""
            dialogueSubtle = false
            phase = GamePhase.CUTSCENE
            emitHudSnapshot()
            return
        }

        // 3. Otherwise execute quick ambush strike on nearest monster
        val hitTarget = monsters.filter { it.alive }.minByOrNull { (it.pos - heroPos).length() }
        if (hitTarget != null && (hitTarget.pos - heroPos).length() <= 3.2f) {
            startBattle(hitTarget, computeEngagementInitiative(hitTarget))
        } else {
            capeVelX[0] += 2.6f
        }
    }

    private fun updateCutscene(dt: Float) {
        swordDrawnBlend = damp(swordDrawnBlend, 0f, 6f, dt)
        swordDrawReach = damp(swordDrawReach, 0f, 8f, dt)
        heroVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = damp(heroMoveSpeedNorm, 0f, 10f, dt)
        useOpeningPoseOverride = false
        skipHeroForFpv = false

        when (cutsceneMode) {
            CutsceneMode.BEACH_AWAKENING -> {
                cutsceneTimer += dt
                val t = cutsceneTimer
                when {
                    t < 9.6f -> {
                        // Phases 1-5: Biomechanical awakening get-up
                        // Supine -> side-roll -> push to seated -> dizzy head-clutch -> hand-plant tripod -> half-kneel -> quad-drive stand
                        val fade = (1f - (t / 2.3f)).coerceIn(0f, 1f)
                        storyFadeAlpha = fade * fade
                        storyFlashbackSepia = 0f
                        storyCaptionText = when {
                            t < 4.0f -> "Capítulo 1: Cinzas na Maré"
                            t < 6.4f -> "Praia do Penhasco"
                            else -> ""
                        }
                        storySubtitleText = when {
                            t < 1.2f -> ""
                            t < 3.6f -> "Gosto de sal nos lábios... e o céu azul, alheio à dor latejando na minha cabeça."
                            t < 6.8f -> "Kael... esse é meu nome. Sei falar e andar, mas todo o resto foi varrido como pegadas na maré alta."
                            else -> "O que é aquilo brilhando sob o sol, perto da linha da maré...?"
                        }

                        heroPos = beachStartPos
                        val lookToSwordYaw = yawFromDir(beachSwordPos.x - beachStartPos.x, beachSwordPos.z - beachStartPos.z)
                        heroYaw = if (t < 6.8f) PI.toFloat() * 0.50f else lerpAngle(PI.toFloat() * 0.50f, lookToSwordYaw, ((t - 6.8f) / 2.2f).coerceIn(0f, 1f))
                        heroHasSword = false
                        beachSwordPickedUp = false
                        heroActiveMove = HeroAnimMove.IDLE_OR_RUN

                        val kp = OpeningCutsceneAnimator.evalGetUp(t)
                        OpeningCutsceneAnimator.applyToRig(kp, heroAnimator.pose)
                        useOpeningPoseOverride = true
                        heroLyingPitchDeg = kp.pelvisPitch
                        heroLyingDropY = 0f
                        heroDizzyRollDeg = kp.pelvisRoll

                        // Cinematic framing following the low ground-level struggle to stand up
                        when {
                            t < 3.4f -> {
                                camPos = dampVec(camPos, Vec3(beachStartPos.x + 1.4f, 1.05f, beachStartPos.z + 3.2f), 3.6f, dt)
                                camLook = dampVec(camLook, Vec3(beachStartPos.x + 0.1f, 0.28f, beachStartPos.z), 4.5f, dt)
                            }
                            t < 6.2f -> {
                                camPos = dampVec(camPos, Vec3(beachStartPos.x + 1.85f, 1.32f, beachStartPos.z + 2.85f), 3.8f, dt)
                                camLook = dampVec(camLook, Vec3(beachStartPos.x + 0.05f, 0.55f, beachStartPos.z), 4.5f, dt)
                            }
                            else -> {
                                camPos = dampVec(camPos, Vec3(beachStartPos.x - 1.95f, 1.78f, beachStartPos.z + 3.65f), 3.4f, dt)
                                camLook = dampVec(camLook, Vec3(beachSwordPos.x - 1.0f, 0.78f, beachSwordPos.z), 3.8f, dt)
                            }
                        }
                    }
                    t < 12.2f -> {
                        // Phase 6: Heavy, weary stagger walk toward the fallen sword
                        val k = ((t - 9.6f) / 2.6f).coerceIn(0f, 1f)
                        val targetStand = Vec3(beachSwordPos.x - 0.78f, 0f, beachSwordPos.z + 0.12f)
                        heroPos = Vec3(
                            lerp(beachStartPos.x, targetStand.x, k),
                            0f,
                            lerp(beachStartPos.z, targetStand.z, k),
                        )
                        heroYaw = yawFromDir(beachSwordPos.x - heroPos.x, beachSwordPos.z - heroPos.z)
                        heroLyingPitchDeg = 0f
                        heroLyingDropY = 0f
                        heroDizzyRollDeg = sin(t * 3.9f) * 4.5f
                        heroMoveSpeedNorm = 0.36f
                        heroWalkPhase += dt * 3.8f
                        storySubtitleText = "Uma espada de metal escuro... uma sensação estranha puxa meu olhar para ela."
                        camPos = dampVec(camPos, Vec3(heroPos.x - 2.3f, 1.88f, heroPos.z + 3.4f), 4.2f, dt)
                        camLook = dampVec(camLook, beachSwordPos + Vec3(-0.2f, 0.45f, 0f), 4.8f, dt)
                    }
                    t < 14.8f -> {
                        // Phase 7: True athletic half-kneel crouch to grasp the fallen greatsword hilt
                        val k = ((t - 12.2f) / 2.6f).coerceIn(0f, 1f)
                        heroMoveSpeedNorm = 0f
                        heroDizzyRollDeg = 0f
                        heroLyingPitchDeg = 0f
                        heroLyingDropY = 0f

                        val kp = OpeningCutsceneAnimator.evalPickUpSword(k)
                        OpeningCutsceneAnimator.applyToRig(kp, heroAnimator.pose)
                        useOpeningPoseOverride = true
                        heroLyingPitchDeg = kp.pelvisPitch
                        heroDizzyRollDeg = kp.pelvisRoll

                        storySubtitleText = if (k < 0.54f) "Assim que envolvo o cabo desgastado..." else "Uma dor aguda atravessa minha mente — e tudo some em um clarão!"
                        if (k >= 0.54f && !beachSwordBurstDone) {
                            beachSwordBurstDone = true
                            beachSwordPickedUp = true
                            heroHasSword = true
                            swordDrawnBlend = 0.85f
                            spawnBurst(beachSwordPos + Vec3(0f, 0.25f, 0f), 26, 0.96f, 0.88f, 0.55f)
                            audioEngine?.playSwordSwing(heavy = false)
                        }
                        camPos = dampVec(camPos, Vec3(beachSwordPos.x + 1.55f, 1.32f, beachSwordPos.z + 2.55f), 4.8f, dt)
                        camLook = dampVec(camLook, beachSwordPos + Vec3(-0.1f, 0.42f, 0f), 5.6f, dt)
                    }
                    else -> {
                        // Transition flash into 3-Act High-Cliff Flashback!
                        val k = ((t - 14.8f) / 0.72f).coerceIn(0f, 1f)
                        storyFadeAlpha = k
                        storyFlashbackSepia = k
                        if (t >= 15.52f) {
                            cutsceneMode = CutsceneMode.BEACH_FLASHBACK
                            cutsceneTimer = 0f
                            flashbackBounce1Done = false
                            flashbackBounce2Done = false
                            flashbackCrashDone = false
                            heroHasSword = true
                            swordDrawnBlend = 0f
                            heroPos = Vec3(-1.4f, 43.8f, -8.8f)
                            emitHudSnapshot()
                        }
                    }
                }
            }

            CutsceneMode.BEACH_FLASHBACK -> {
                cutsceneTimer += dt
                val t = cutsceneTimer
                storyFlashbackSepia = (1f - ((t - 6.6f) / 0.9f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
                when {
                    t < 2.2f -> {
                        // ACT 1: Hero's FIRST-PERSON POV at the vertiginous 44m cliff rim!
                        // Shows terrifying drop down to the tiny beach & foaming waves far below,
                        // then edge crumbles and player plunges forward/down past the rock face.
                        storyFadeAlpha = (1f - (t / 0.55f)).coerceIn(0f, 1f)
                        storyCaptionText = "FLASHBACK"
                        storySubtitleText = if (t < 1.15f) "Sob o céu tempestuoso, à beira daquele penhasco..." else "Uma figura encapuzada lá no alto... observando minha queda!"
                        skipHeroForFpv = true

                        val lurch = ((t - 1.15f) / 1.05f).coerceIn(0f, 1f)
                        val dropY = 44.8f - lurch * lurch * 10.5f
                        val edgeZ = -8.4f + lurch * 4.2f
                        val swayX = sin(t * 2.8f) * (0.14f + lurch * 0.35f)
                        val panicShake = if (t > 1.15f) sin(t * 26f) * 0.16f * lurch else sin(t * 5.2f) * 0.04f

                        heroPos = Vec3(-1.4f, (dropY - 1.6f).coerceAtLeast(32f), edgeZ - 0.6f)
                        camPos = Vec3(-1.4f + swayX + panicShake, dropY + panicShake * 0.6f, edgeZ)
                        // Look steeply downward over the sheer drop toward the tiny beach & sea
                        camLook = Vec3(
                            -2.2f + sin(t * 1.9f) * 1.4f,
                            lerp(10.5f, 0.0f, lurch),
                            lerp(7.5f, -3.5f, lurch),
                        )
                        if (t > 1.15f && (globalTime * 20f).toInt() % 3 == 0) {
                            spawnDust(camPos + Vec3(0f, -1.8f, 1.5f), 2, 0.62f, 0.55f, 0.46f)
                        }
                    }
                    t < 5.2f -> {
                        // ACT 2 & 3: Dramatic ocean-side pullback revealing the colossal 48m cliff,
                        // watching the hero's articulated ragdoll body plummet, hit two rock ledges, and slam onto the sand!
                        storyFadeAlpha = 0f
                        storyCaptionText = "FLASHBACK"
                        storySubtitleText = "Despencando na tempestade enquanto a figura encapuzada assistia lá do alto!"
                        skipHeroForFpv = false
                        val fallT = ((t - 2.2f) / 3.0f).coerceIn(0f, 1f)

                        // Realistic gravity drop from 36.5m -> ledge bounce at 21.8m -> ledge bounce at 10.5m -> beach crash 0.16m
                        val y = when {
                            fallT < 0.42f -> {
                                val u = fallT / 0.42f
                                lerp(36.5f, 21.8f, u * u)
                            }
                            fallT < 0.52f -> {
                                val u = (fallT - 0.42f) / 0.10f
                                lerp(21.8f, 20.6f, u) + sin(u * PI.toFloat()) * 1.9f
                            }
                            fallT < 0.70f -> {
                                val u = (fallT - 0.52f) / 0.18f
                                lerp(20.6f, 10.5f, u * u)
                            }
                            fallT < 0.79f -> {
                                val u = (fallT - 0.70f) / 0.09f
                                lerp(10.5f, 9.4f, u) + sin(u * PI.toFloat()) * 1.4f
                            }
                            fallT < 0.92f -> {
                                val u = (fallT - 0.79f) / 0.13f
                                lerp(9.4f, 0.16f, u * u)
                            }
                            else -> {
                                val u = (fallT - 0.92f) / 0.08f
                                0.16f + sin(u * PI.toFloat()) * 0.52f * (1f - u)
                            }
                        }
                        val x = lerp(-1.8f, beachStartPos.x, fallT)
                        val z = lerp(-7.2f, beachStartPos.z, fallT)
                        heroPos = Vec3(x, y, z)

                        // Articulated ragdoll limb flailing & protective impact curls
                        val kp = OpeningCutsceneAnimator.evalRagdollFall(fallT, t)
                        OpeningCutsceneAnimator.applyToRig(kp, heroAnimator.pose)
                        useOpeningPoseOverride = true

                        // Variable spin angular momentum reacting sharply to each cliff-ledge impact
                        heroLyingPitchDeg = when {
                            fallT < 0.42f -> lerp(-20f, 340f, fallT / 0.42f)
                            fallT < 0.70f -> lerp(340f, 610f, (fallT - 0.42f) / 0.28f)
                            fallT < 0.92f -> lerp(610f, 810f, (fallT - 0.70f) / 0.22f)
                            else -> lerp(810f, 630f, ((fallT - 0.92f) / 0.08f).coerceIn(0f, 1f)) // 630° ≡ -90° supine!
                        }
                        heroDizzyRollDeg = if (fallT < 0.92f) sin(t * 9.2f) * 32f * (1f - fallT * 0.25f) else 0f
                        heroLyingDropY = 0f

                        if (fallT >= 0.42f && !flashbackBounce1Done) {
                            flashbackBounce1Done = true
                            screenShake = 0.85f
                            spawnDust(heroPos, 20, 0.62f, 0.54f, 0.44f)
                            audioEngine?.playHeroHurt()
                        }
                        if (fallT >= 0.70f && !flashbackBounce2Done) {
                            flashbackBounce2Done = true
                            screenShake = 0.95f
                            spawnDust(heroPos, 22, 0.68f, 0.58f, 0.46f)
                            audioEngine?.playSwordHit(isCrit = false)
                        }
                        if (fallT >= 0.92f && !flashbackCrashDone) {
                            flashbackCrashDone = true
                            screenShake = 1.1f
                            spawnDust(heroPos, 28, 0.76f, 0.66f, 0.50f)
                            audioEngine?.playSwordHit(isCrit = true)
                        }

                        // Dramatic wide ocean-side pullback showing the sheer colossal 48m cliff scale!
                        val reveal = (fallT / 0.32f).coerceIn(0f, 1f)
                        val desiredCam = Vec3(
                            lerp(heroPos.x + 8.5f, 14.5f, reveal),
                            lerp(heroPos.y + 1.5f, (heroPos.y * 0.38f + 11.5f).coerceAtLeast(8.5f), reveal),
                            lerp(heroPos.z + 11.0f, 25.5f, reveal),
                        )
                        camPos = dampVec(camPos, desiredCam, 4.2f, dt)
                        camLook = dampVec(camLook, Vec3(heroPos.x * 0.7f - 1.8f, (heroPos.y * 0.78f + 7.2f).coerceAtLeast(4.5f), -6.5f), 5.2f, dt)
                    }
                    t < 6.7f -> {
                        // Lying limp unconscious at the foot of the towering 48m cliff beneath the hooded silhouette
                        storyFadeAlpha = 0f
                        storyCaptionText = "FLASHBACK"
                        storySubtitleText = "Aquela espada é minha... e minhas mãos sabem exatamente como usá-la."
                        heroPos = beachStartPos
                        val kp = OpeningCutsceneAnimator.POSE_SUPINE
                        OpeningCutsceneAnimator.applyToRig(kp, heroAnimator.pose)
                        useOpeningPoseOverride = true
                        heroLyingPitchDeg = kp.pelvisPitch
                        heroLyingDropY = 0f
                        heroDizzyRollDeg = kp.pelvisRoll
                        camPos = dampVec(camPos, Vec3(5.2f, 6.8f, 22.8f), 2.2f, dt)
                        camLook = dampVec(camLook, Vec3(-4.2f, 24.5f, -9.2f), 2.4f, dt)
                    }
                    t < 7.6f -> {
                        val k = ((t - 6.7f) / 0.9f).coerceIn(0f, 1f)
                        storyFadeAlpha = k
                        storySubtitleText = ""
                    }
                    else -> {
                        finishBeachOpeningToExplore()
                    }
                }
            }

            CutsceneMode.NPC_TALK -> {
                heroActiveMove = HeroAnimMove.IDLE_OR_RUN
                val targetPos = activeTalkNpcId?.let { settlementNpcStates[it]?.pos } ?: activeTalkFocusPos
                val delta = Vec3(targetPos.x - heroPos.x, 0f, targetPos.z - heroPos.z)
                val dist = delta.length()
                val dirToTarget = if (dist > 0.05f) delta * (1f / dist) else dirFromYaw(heroYaw)
                val side = Vec3(-dirToTarget.z, 0f, dirToTarget.x)
                val mid = (heroPos + targetPos) * 0.5f + Vec3(0f, 1.32f, 0f)
                val primaryDesired = mid + side * 3.15f - dirToTarget * 1.95f + Vec3(0f, 0.85f, 0f)
                val safe = if (worldZone == WorldZone.LABYRINTH) {
                    labyrinth.clipCameraPos(mid, primaryDesired)
                } else if (worldZone == WorldZone.CAVERN) {
                    cavernMap.clipCameraPos(mid, primaryDesired)
                } else if (worldZone == WorldZone.INTERIOR) {
                    val room = currentInterior()
                    if (room != null) {
                        val alt = mid - side * 2.8f - dirToTarget * 1.6f + Vec3(0f, 0.9f, 0f)
                        val pick = if (primaryDesired.z < alt.z) alt else primaryDesired
                        Vec3(
                            pick.x.coerceIn(-room.halfW + 0.55f, room.halfW - 0.55f),
                            pick.y.coerceAtLeast(1.95f),
                            pick.z.coerceIn(-room.halfD + 0.75f, room.halfD + 3.2f),
                        )
                    } else {
                        Vec3(primaryDesired.x, primaryDesired.y.coerceAtLeast(1.95f), primaryDesired.z)
                    }
                } else {
                    val layout = SettlementData.layoutFor(worldZone)
                    val blocked = layout?.colliders?.any { c ->
                        primaryDesired.x in (c.cx - c.halfW - 0.5f)..(c.cx + c.halfW + 0.5f) &&
                            primaryDesired.z in (c.cz - c.halfD - 0.5f)..(c.cz + c.halfD + 0.5f)
                    } == true
                    val picked = if (blocked) mid - side * 3.15f - dirToTarget * 1.95f + Vec3(0f, 0.85f, 0f) else primaryDesired
                    Vec3(picked.x, picked.y.coerceAtLeast(1.90f), picked.z)
                }
                camPos = dampVec(camPos, safe, 6.0f, dt)
                camLook = dampVec(camLook, mid + dirToTarget * 0.28f + Vec3(0f, 0.08f, 0f), 7.5f, dt)
                if (dist > 0.05f) {
                    heroYaw = lerpAngle(heroYaw, yawFromDir(dirToTarget.x, dirToTarget.z), 1f - exp(-7.5f * dt))
                }
            }

            CutsceneMode.OLD_MAN_DEPARTURE -> {
                heroActiveMove = HeroAnimMove.IDLE_OR_RUN
                // Player stands completely still watching the Old Man silently step away into the mist!
                heroYaw = lerpAngle(heroYaw, yawFromDir(oldManPos.x - heroPos.x, oldManPos.z - heroPos.z), 1f - exp(-4.5f * dt))

                when (oldManState) {
                    OldManState.GIVING_KEY -> {
                        cutsceneTimer -= dt
                        val focus = (heroPos + oldManPos) * 0.5f + Vec3(0f, 1.32f, 0f)
                        val desiredCam = heroPos + Vec3(2.15f, 2.05f, 2.55f)
                        camPos = dampVec(camPos, labyrinth.clipCameraPos(focus, desiredCam), 4.2f, dt)
                        camLook = dampVec(camLook, oldManPos + Vec3(0f, 1.35f, 0f), 5.5f, dt)
                        if (cutsceneTimer <= 0f) {
                            oldManState = OldManState.WALKING_AWAY
                            dialogueSpeaker = ""
                            dialogueText = ""
                            dialogueSubtle = false
                            emitHudSnapshot()
                        }
                    }

                    OldManState.WALKING_AWAY -> {
                        val path = labyrinth.oldManDeparturePath
                        val target = path.getOrNull(oldManPathIdx)
                        if (target != null) {
                            val diff = Vec3(target.x - oldManPos.x, 0f, target.z - oldManPos.z)
                            val dist = diff.length()
                            if (dist < 0.25f) {
                                oldManPathIdx++
                            } else {
                                val dir = diff * (1f / dist)
                                val walkSpeed = 1.42f
                                oldManPos = oldManPos + dir * (walkSpeed * dt)
                                oldManYaw = lerpAngle(oldManYaw, yawFromDir(dir.x, dir.z), 1f - exp(-3.5f * dt))
                                oldManWalkPhase += dt * 4.1f
                            }
                            // Subtle fade only during the final segment as he vanishes into fog
                            val progress = if (path.isNotEmpty()) oldManPathIdx.toFloat() / path.size.toFloat() else 1f
                            oldManFade = if (progress > 0.72f) lerp(1f, 0.35f, ((progress - 0.72f) / 0.28f).coerceIn(0f, 1f)) else 1f
                        } else {
                            // Just before disappearing completely, he looks over his shoulder with an enigmatic half-smile...
                            oldManState = OldManState.WHISPERING_LINE1
                            cutsceneTimer = 3.1f
                            dialogueSpeaker = ""
                            dialogueText = "Boa sorte, rapaz. Você vai precisar."
                            dialogueSubtle = true
                            emitHudSnapshot()
                        }
                        // Quiet cinematic framing over the immobile hero's shoulder watching him leave
                        val camBack = Vec3(0.95f, 2.35f, 3.35f)
                        val desiredCam = heroPos + camBack
                        camPos = dampVec(camPos, labyrinth.clipCameraPos(heroPos + Vec3(0f, 1.4f, 0f), desiredCam), 3.4f, dt)
                        camLook = dampVec(camLook, oldManPos + Vec3(0f, 1.28f, 0f), 4.0f, dt)
                    }

                    OldManState.WHISPERING_LINE1 -> {
                        cutsceneTimer -= dt
                        val glanceYaw = yawFromDir(heroPos.x - oldManPos.x, heroPos.z - oldManPos.z)
                        oldManYaw = lerpAngle(oldManYaw, glanceYaw, 1f - exp(-3.2f * dt))
                        oldManWalkPhase += dt * 0.8f
                        oldManFade = damp(oldManFade, 0.24f, 1.4f, dt)
                        camLook = dampVec(camLook, oldManPos + Vec3(0f, 1.25f, 0f), 3.5f, dt)
                        if (cutsceneTimer <= 0f) {
                            oldManState = OldManState.WHISPERING_DOTS
                            cutsceneTimer = 1.9f
                            dialogueText = "....."
                            dialogueSubtle = true
                            emitHudSnapshot()
                        }
                    }

                    OldManState.WHISPERING_DOTS -> {
                        cutsceneTimer -= dt
                        oldManFade = damp(oldManFade, 0f, 2.8f, dt)
                        if (cutsceneTimer <= 0f) {
                            oldManState = OldManState.GONE
                            cutsceneMode = CutsceneMode.NONE
                            dialogueSpeaker = ""
                            dialogueText = ""
                            dialogueSubtle = false
                            phase = GamePhase.EXPLORE
                            camYaw = PI.toFloat()
                            emitHudSnapshot()
                        }
                    }

                    else -> Unit
                }
            }

            CutsceneMode.OPEN_DOOR -> {
                cutsceneTimer += dt
                val doorPos = labyrinth.exitDoorPos
                heroYaw = lerpAngle(heroYaw, PI.toFloat(), 1f - exp(-9f * dt))

                if (cutsceneTimer < 1.95f) {
                    val handleSpot = Vec3(doorPos.x + 0.56f, 0f, doorPos.z + 1.06f)
                    heroPos = dampVec(heroPos, handleSpot, 6.5f, dt)
                    heroActiveMove = HeroAnimMove.DOOR_PULL
                    heroActionAnimT = (cutsceneTimer / 1.55f).coerceIn(0f, 1f)
                } else {
                    // Walk straight into the open dark doorway — no extra confirmation button!
                    val insideSpot = Vec3(doorPos.x, 0f, doorPos.z - 0.65f)
                    heroPos = dampVec(heroPos, insideSpot, 4.2f, dt)
                    heroMoveSpeedNorm = damp(heroMoveSpeedNorm, 0.55f, 8f, dt)
                    heroActiveMove = HeroAnimMove.IDLE_OR_RUN
                    advanceWalkCycleAndDust(2.4f, dt)
                }

                // Door swings OUTWARD (-Y rotation) as hero grabs & pulls the brass ring handle (maçaneta)!
                if (cutsceneTimer >= 0.48f) {
                    val openT = ((cutsceneTimer - 0.48f) / 1.25f).coerceIn(0f, 1f)
                    val eased = 1f - (1f - openT) * (1f - openT) * (1f - openT)
                    doorOpenAngleDeg = lerp(0f, -108f, eased)
                    if (!doorDustSpawned) {
                        doorDustSpawned = true
                        spawnDust(Vec3(doorPos.x, 0.2f, doorPos.z + 0.16f), 14, 0.52f, 0.45f, 0.36f)
                        audioEngine?.playDoorOpen()
                        screenShake = 0.26f
                    }
                }

                // Frame camera over hero's left shoulder following them right into the dark abyss!
                val desiredCam = Vec3(doorPos.x + 1.38f, 2.02f, doorPos.z + 3.25f)
                val lookTarget = Vec3(doorPos.x, 1.34f, doorPos.z - 0.35f)
                camPos = dampVec(camPos, labyrinth.clipCameraPos(lookTarget, desiredCam), 4.2f, dt)
                camLook = dampVec(camLook, lookTarget, 5.5f, dt)

                if (cutsceneTimer >= 2.55f && battleTransitionTimer <= 0f) {
                    doorOpened = true
                    showDoorThresholdOverlay = false
                    cutsceneMode = CutsceneMode.NONE
                    dialogueSpeaker = ""
                    dialogueText = ""
                    dialogueSubtle = false
                    triggerTransition("GRUTA DAS RAÍZES", 0.90f) {
                        enterGrottoZone()
                    }
                }
            }

            CutsceneMode.DRYAD_INTRO -> {
                cutsceneTimer += dt
                // Phase 1 (0..1.5s): Cautious creep forward hearing the Dryad's grunt
                if (cutsceneTimer < 1.55f) {
                    val p = (cutsceneTimer / 1.55f).coerceIn(0f, 1f)
                    val targetZ = lerp(3.0f, 1.0f, p)
                    heroPos = Vec3(damp(heroPos.x, 0f, 3.2f, dt), 0f, damp(heroPos.z, targetZ, 3.2f, dt))
                    heroYaw = lerpAngle(heroYaw, PI.toFloat(), 1f - exp(-7f * dt))
                    heroMoveSpeedNorm = 0.32f
                    heroWalkPhase += dt * 3.1f
                    heroActiveMove = HeroAnimMove.IDLE_OR_RUN
                    camPos = dampVec(camPos, Vec3(2.4f, 2.35f, heroPos.z + 4.4f), 3.6f, dt)
                    camLook = dampVec(camLook, Vec3(0f, 1.6f, -1.8f), 4.5f, dt)
                } else if (cutsceneTimer < 3.05f) {
                    // Phase 2 (1.55..3.05s): Giant roots erupt behind the hero blocking retreat!
                    heroMoveSpeedNorm = damp(heroMoveSpeedNorm, 0f, 8f, dt)
                    heroActiveMove = HeroAnimMove.COMBAT_STANCE
                    swordDrawnBlend = damp(swordDrawnBlend, 1f, 3.5f, dt)
                    val rp = ((cutsceneTimer - 1.55f) / 1.15f).coerceIn(0f, 1f)
                    grottoRootsProgress = 1f - (1f - rp) * (1f - rp) * (1f - rp)
                    if (!grottoRootsDustDone) {
                        grottoRootsDustDone = true
                        dialogueText = "Vinhas gigantescas e esporos brilhantes sufocam a clareira!"
                        dialogueSubtle = true
                        screenShake = 0.92f
                        spawnDust(Vec3(0f, 0.2f, 5.4f), 26, 0.42f, 0.34f, 0.28f)
                        audioEngine?.playBossRoar()
                        emitHudSnapshot()
                    }
                    // Hero glances nervously behind at the erupting wall of roots
                    heroYaw = lerpAngle(heroYaw, 0.25f, 1f - exp(-6f * dt))
                    camPos = dampVec(camPos, Vec3(-3.2f, 2.8f, 1.8f), 4.2f, dt)
                    camLook = dampVec(camLook, Vec3(0f, 1.85f, 5.4f), 5.0f, dt)
                } else if (cutsceneTimer < 5.35f) {
                    // Phase 3 (3.05..5.35s): Camera sweeps forward & tilts upward revealing the Giant Dryad!
                    heroMoveSpeedNorm = damp(heroMoveSpeedNorm, 0f, 10f, dt)
                    heroYaw = lerpAngle(heroYaw, PI.toFloat(), 1f - exp(-8f * dt))
                    swordDrawnBlend = 1f
                    if (cutsceneTimer < 3.25f) {
                        dialogueText = "DRÍADE — Guardiã Corrompida da Floresta"
                        dialogueSubtle = true
                        screenShake = 0.55f
                        audioEngine?.playBossRoar()
                        emitHudSnapshot()
                    }
                    camPos = dampVec(camPos, Vec3(3.4f, 2.85f, 3.4f), 2.8f, dt)
                    camLook = dampVec(camLook, Vec3(0f, 3.15f, -4.6f), 3.4f, dt)
                } else {
                    // Phase 4: Transition cleanly into the 3-part Giant Dryad boss battle!
                    dialogueText = ""
                    dialogueSpeaker = ""
                    dialogueSubtle = false
                    cutsceneMode = CutsceneMode.NONE
                    triggerTransition("DRÍADE ANCESTRAL", 1.25f) {
                        beginDryadBossBattle()
                    }
                }
            }

            CutsceneMode.LINA_RESCUE -> {
                cutsceneTimer += dt
                val arena = cavernMap.linaEventPos ?: Vec3.ZERO
                linaCutsceneMonsters.forEachIndexed { idx, m ->
                    m.animPhase += dt * (if (cutsceneTimer < 5.0f) 5.5f else 2.2f)
                    val ang = (idx - 1) * 0.95f + sin(cutsceneTimer * 1.6f + idx) * 0.25f
                    val dist = if (cutsceneTimer < 3.6f) 2.25f + sin(cutsceneTimer * 3.5f + idx) * 0.35f else 2.8f
                    m.pos = arena + Vec3(sin(ang) * dist, 0f, -cos(ang) * dist - 0.8f)
                    m.yaw = yawFromDir(linaPos.x - m.pos.x, linaPos.z - m.pos.z)
                    m.hitFlash = (m.hitFlash - dt * 4f).coerceAtLeast(0f)
                }

                when {
                    cutsceneTimer < 3.4f -> {
                        // Phase 1: Lina struggling heroically against 3 cavern monsters with her summoned Giant Scissor Blade!
                        val t = cutsceneTimer
                        linaWeaponSummon = (t * 2.2f).coerceIn(0f, 1f)
                        if (t < 0.08f && linaWeaponFxTimer <= 0f) {
                            linaWeaponFxTimer = 0.65f
                            linaWeaponFxMode = 1
                        }
                        val strideT = t * 5.2f
                        linaPos = arena + Vec3(sin(t * 2.1f) * 0.95f, 0f, 0.55f + cos(t * 1.9f) * 0.42f)
                        linaMoveSpeedNorm = 0.72f
                        linaWalkPhase = strideT
                        linaYaw = PI.toFloat() + sin(t * 3.1f) * 0.42f
                        val cycle = (t * 1.65f) % 1.0f
                        linaSlashAnimT = if (cycle < 0.62f) cycle / 0.62f else 0f
                        linaScissorSnapDeg = if (cycle < 0.30f) lerp(14f, 36f, cycle / 0.30f) else if (cycle < 0.46f) lerp(36f, 3f, (cycle - 0.30f) / 0.16f) else lerp(3f, 18f, (cycle - 0.46f) / 0.54f)
                        linaSlashArcVis = if (cycle in 0.28f..0.60f) 1f - (cycle - 0.28f) / 0.32f else 0f
                        if ((t * 1.65f).toInt() != ((t - dt) * 1.65f).toInt()) {
                            spawnBurst(linaPos + Vec3(0f, 1.15f, -1.25f), 16, 1.0f, 0.80f, 0.30f)
                            linaCutsceneMonsters.firstOrNull()?.hitFlash = 0.72f
                            audioEngine?.playSwordHit(false)
                        }
                        dialogueSpeaker = "Lina"
                        dialogueText = if (t < 1.8f) "Tch… eles não param de vir!" else "Com a minha Tesoura… eu ainda agu…!"
                        dialogueSubtle = false
                        camPos = dampVec(camPos, arena + Vec3(4.8f, 2.75f, 5.2f), 4.5f, dt)
                        camLook = dampVec(camLook, arena + Vec3(0f, 1.15f, -0.45f), 5.5f, dt)
                    }
                    cutsceneTimer < 5.6f -> {
                        // Phase 2: Camera cuts to Hero watching from tunnel entrance, drawing greatsword & deciding to jump in!
                        val s = ((cutsceneTimer - 3.4f) / 2.2f).coerceIn(0f, 1f)
                        linaWeaponSummon = 1f
                        linaMoveSpeedNorm = damp(linaMoveSpeedNorm, 0f, 8f, dt)
                        linaSlashAnimT = 0f
                        linaSlashArcVis = 0f
                        linaScissorSnapDeg = lerp(linaScissorSnapDeg, 18f, 8f * dt)
                        heroYaw = yawFromDir(arena.x - heroPos.x, arena.z - heroPos.z)
                        swordDrawnBlend = s
                        swordDrawReach = sin(s * PI.toFloat())
                        dialogueSpeaker = "Kael"
                        dialogueText = "Esses gritos e esse choque de lâminas… ela não vai aguentar sozinha!"
                        dialogueSubtle = false
                        val heroSpot = arena + Vec3(0f, 0f, 9.2f)
                        heroPos = dampVec(heroPos, heroSpot, 4.2f, dt)
                        camPos = dampVec(camPos, heroPos + Vec3(-2.6f, 2.3f, 2.9f), 5.5f, dt)
                        camLook = dampVec(camLook, arena + Vec3(0f, 1.3f, 1.5f), 6.0f, dt)
                    }
                    cutsceneTimer < 7.2f -> {
                        // Phase 3: Hero sprints straight to Lina's side!
                        swordDrawnBlend = 1f
                        heroActiveMove = HeroAnimMove.IDLE_OR_RUN
                        val sideSpot = arena + Vec3(-1.35f, 0f, 1.35f)
                        val diff = sideSpot - heroPos
                        if (diff.length() > 0.35f) {
                            val dir = diff.normalized()
                            heroPos = heroPos + dir * (9.5f * dt)
                            heroYaw = yawFromDir(dir.x, dir.z)
                            heroMoveSpeedNorm = 1f
                            heroWalkPhase += dt * 11f
                        } else {
                            heroMoveSpeedNorm = damp(heroMoveSpeedNorm, 0f, 12f, dt)
                        }
                        linaPos = dampVec(linaPos, arena + Vec3(1.35f, 0f, 1.35f), 6f, dt)
                        linaYaw = PI.toFloat()
                        dialogueSpeaker = "Kael"
                        dialogueText = "Aguenta firme! Eu te cubro!"
                        dialogueSubtle = false
                        camPos = dampVec(camPos, arena + Vec3(0.4f, 3.2f, 7.6f), 4.8f, dt)
                        camLook = dampVec(camLook, arena + Vec3(0f, 1.25f, -0.5f), 5.5f, dt)
                    }
                    else -> {
                        // Phase 4: Seamless transition into 2v3 rescue battle (Hero + Lina vs 3 Cavern Monsters Nv. 12!)
                        dialogueSpeaker = ""
                        dialogueText = ""
                        dialogueSubtle = false
                        linaCutsceneMonsters.clear()
                        cutsceneMode = CutsceneMode.NONE
                        triggerTransition("RESGATE DE LINA!", 1.15f) {
                            beginLinaRescueBattle()
                        }
                    }
                }
            }

            CutsceneMode.NONE -> {
                phase = GamePhase.EXPLORE
            }
        }
    }

    private fun triggerTransition(label: String, duration: Float = 1.15f, onMidpoint: () -> Unit) {
        battleTransitionLabel = label
        battleTransitionDuration = duration.coerceAtLeast(0.65f)
        battleTransitionTimer = battleTransitionDuration
        battleTransitionPhase = BattleTransitionPhase.FREEZE
        battleBlurFactor = 0.08f
        battleShatterProgress = 0f
        pendingTransitionAction = onMidpoint
        if (label.contains("BATALHA", ignoreCase = true) || label.contains("DRÍADE", ignoreCase = true)) {
            audioEngine?.playBattleStart()
        }
        emitHudSnapshot()
    }

    private fun initCavernMonsters() {
        cavernMonstersByFloor.clear()
        ambushSpawnIds.clear()
        for (floorMap in cavernFloors) {
            val list = ArrayList<MonsterEntity>()
            for (sp in floorMap.monsterSpawns) {
                val startPos = sp.waypoints.first()
                val initYaw = if (sp.waypoints.size >= 2) yawFromDir(sp.waypoints[1].x - startPos.x, sp.waypoints[1].z - startPos.z) else 0f
                val monLevel = effectiveMonsterLevel(sp.baseLevel)
                val hpMult = BattleFormationGenerator.monsterHpMultiplier(monLevel)
                val scaledHp = (sp.archetype.baseHp * hpMult).toInt().coerceAtLeast(48)
                if (sp.isAmbush) ambushSpawnIds.add(sp.id)
                list.add(
                    MonsterEntity(
                        id = sp.id,
                        archetype = sp.archetype,
                        pos = startPos,
                        yaw = initYaw,
                        waypoints = sp.waypoints,
                        hp = scaledHp,
                        maxHp = scaledHp,
                        level = monLevel,
                    )
                )
            }
            cavernMonstersByFloor[floorMap.floor] = list
        }
        switchCavernFloorMonsters(currentCavernFloor)
    }

    private fun switchCavernFloorMonsters(floor: Int) {
        currentCavernFloor = floor.coerceIn(1, CavernMap.FLOOR_COUNT)
        cavernMonsters.clear()
        cavernMonstersByFloor[currentCavernFloor]?.let { cavernMonsters.addAll(it) }
    }

    private fun startLinaRescueCutscene() {
        val arena = cavernMap.linaEventPos ?: return
        phase = GamePhase.CUTSCENE
        cutsceneMode = CutsceneMode.LINA_RESCUE
        cutsceneTimer = 0f
        heroVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroPos = arena + Vec3(0f, 0f, 10.6f)
        heroYaw = PI.toFloat()
        linaPos = arena + Vec3(0f, 0f, 0.7f)
        linaYaw = PI.toFloat()
        linaSlashAnimT = 0f
        linaCutsceneMonsters.clear()
        val rescueArchs = listOf(MonsterArchetype.CAVE_CRAWLER, MonsterArchetype.STONE_GOLEM, MonsterArchetype.ABYSSAL_BAT)
        rescueArchs.forEachIndexed { idx, arch ->
            val ang = (idx - 1) * 0.95f
            linaCutsceneMonsters.add(
                MonsterEntity(
                    id = -(800 + idx),
                    archetype = arch,
                    pos = arena + Vec3(sin(ang) * 2.6f, 0f, -cos(ang) * 2.2f - 0.8f),
                    yaw = 0f,
                    waypoints = emptyList(),
                    hp = arch.baseHp,
                    maxHp = arch.baseHp,
                    level = effectiveMonsterLevel(12),
                )
            )
        }
        audioEngine?.playBattleStart()
        emitHudSnapshot()
    }

    private fun updateLinaExplorationFollow(dt: Float) {
        // Lina ALWAYS walks completely unarmed outside combat — magically dismiss scissors if still visible!
        if (linaWeaponSummon > 0.01f) {
            if (linaWeaponFxMode != -1 && linaWeaponSummon > 0.65f) {
                linaWeaponFxTimer = 0.62f
                linaWeaponFxMode = -1
                spawnBurst(linaPos + Vec3(0f, 1.05f, 0f), 16, 1.0f, 0.78f, 0.32f)
            }
            linaWeaponSummon = (linaWeaponSummon - dt * 2.2f).coerceAtLeast(0f)
        }
        linaWeaponFxTimer = (linaWeaponFxTimer - dt).coerceAtLeast(0f)
        linaSlashArcVis = (linaSlashArcVis - dt * 4f).coerceAtLeast(0f)
        linaSlashAnimT = 0f
        linaHitFlash = (linaHitFlash - dt * 4f).coerceAtLeast(0f)
        linaAttackActive = false

        val backRight = Vec3(
            heroPos.x - sin(heroYaw) * 1.65f + cos(heroYaw) * 0.95f,
            0f,
            heroPos.z - cos(heroYaw) * 1.65f - sin(heroYaw) * 0.95f,
        )
        val safeTarget = when (worldZone) {
            WorldZone.CAVERN -> cavernMap.resolveCollision(backRight, 0.48f, solvedCavernPuzzleIds)
            WorldZone.VILLAGE -> SettlementData.villageLayout.resolveCollision(backRight, 0.48f)
            WorldZone.MOUNTAIN_CITY -> SettlementData.cityLayout.resolveCollision(backRight, 0.48f)
            WorldZone.INTERIOR -> currentInterior()?.resolveCollision(backRight, 0.46f) ?: backRight
            WorldZone.LABYRINTH -> labyrinth.resolveCollision(backRight, 0.48f)
            else -> backRight
        }
        val diff = safeTarget - linaPos
        val dist = diff.length()
        if (dist > 7.5f) {
            linaPos = safeTarget
            linaMoveSpeedNorm = 0f
        } else if (dist > 0.32f) {
            val dir = diff * (1f / dist)
            val spd = (dist * 4.5f).coerceIn(2.0f, 6.4f)
            linaPos = linaPos + dir * (spd * dt)
            linaYaw = lerpAngle(linaYaw, yawFromDir(dir.x, dir.z), 1f - exp(-9.5f * dt))
            linaMoveSpeedNorm = damp(linaMoveSpeedNorm, (spd / 5.4f).coerceIn(0f, 1f), 10f, dt)
            linaWalkPhase += dt * (4.8f + linaMoveSpeedNorm * 6.8f)
        } else {
            linaMoveSpeedNorm = damp(linaMoveSpeedNorm, 0f, 10f, dt)
            linaYaw = lerpAngle(linaYaw, heroYaw, 1f - exp(-5f * dt))
        }
    }

    private fun updateRafahExplorationFollow(dt: Float) {
        rafahHitFlash = (rafahHitFlash - dt * 4f).coerceAtLeast(0f)
        rafahAttackActive = false
        rafahRedEyes = false
        rafahAxePlanted = false
        rafahCastingMpSpell = false
        rafahCastingSp = false
        rafahAxeOnBack = (rafahRunStyle == 1 && rafahMoveSpeedNorm > 0.22f)
        val backLeft = Vec3(
            heroPos.x - sin(heroYaw) * 1.80f - cos(heroYaw) * 1.15f,
            0f,
            heroPos.z - cos(heroYaw) * 1.80f + sin(heroYaw) * 1.15f,
        )
        val safeTarget = when (worldZone) {
            WorldZone.CAVERN -> cavernMap.resolveCollision(backLeft, 0.52f, solvedCavernPuzzleIds)
            WorldZone.VILLAGE -> SettlementData.villageLayout.resolveCollision(backLeft, 0.52f)
            WorldZone.MOUNTAIN_CITY -> SettlementData.cityLayout.resolveCollision(backLeft, 0.52f)
            WorldZone.INTERIOR -> currentInterior()?.resolveCollision(backLeft, 0.48f) ?: backLeft
            WorldZone.LABYRINTH -> labyrinth.resolveCollision(backLeft, 0.52f)
            WorldZone.TEST_ROOM -> {
                val dist = hypot(backLeft.x.toDouble(), backLeft.z.toDouble()).toFloat()
                if (dist > 15.2f) Vec3(backLeft.x / dist * 15.2f, 0f, backLeft.z / dist * 15.2f) else backLeft
            }
            else -> backLeft
        }
        val diff = safeTarget - rafahPos
        val dist = diff.length()
        if (dist > 7.5f) {
            rafahPos = safeTarget
            rafahMoveSpeedNorm = 0f
        } else if (dist > 0.34f) {
            val dir = diff * (1f / dist)
            val spd = (dist * 4.6f).coerceIn(2.2f, 6.8f)
            rafahPos = rafahPos + dir * (spd * dt)
            rafahYaw = lerpAngle(rafahYaw, yawFromDir(dir.x, dir.z), 1f - exp(-10f * dt))
            rafahMoveSpeedNorm = damp(rafahMoveSpeedNorm, (spd / 5.4f).coerceIn(0f, 1f), 10f, dt)
            rafahWalkPhase += dt * (5.2f + rafahMoveSpeedNorm * 7.4f)
        } else {
            rafahMoveSpeedNorm = damp(rafahMoveSpeedNorm, 0f, 10f, dt)
            rafahYaw = lerpAngle(rafahYaw, heroYaw, 1f - exp(-5f * dt))
        }
    }

    private fun enterTestRoomZone() {
        isBossBattle = false
        isLinaRescueBattle = false
        pendingLinaPostRescueDialogue = false
        isTestRoomBattle = false
        battleEnemies.clear()
        battleMapLeader = null
        worldZone = WorldZone.TEST_ROOM
        linaJoined = true
        rafahJoined = true
        // Guarantee Kael, Lina & Rafah are at least Lv. 24 with full SP/MP mastery for full testing!
        val minTestLv = 24
        if (stats.level < minTestLv) {
            val extra = minTestLv - stats.level
            stats = stats.copy(
                level = minTestLv,
                baseMaxHp = (stats.baseMaxHp + extra * 24).coerceAtLeast(620),
                baseMaxMp = (stats.baseMaxMp + extra * 10).coerceAtLeast(220),
                baseAtk = (stats.baseAtk + extra * 4).coerceAtLeast(110),
                baseDef = (stats.baseDef + extra * 2).coerceAtLeast(52),
                maxFury = maxOf(stats.maxFury, 180),
            ).withRecomputedGear()
        }
        val fullMastery = ElementType.entries.associateWith { 120f }
        val fullSp = RpgCatalog.spSkills.associate { it.id to 100f }
        val fullMp = RpgCatalog.mpSkills.associate { it.id to 100f }
        stats = stats.copy(
            hp = stats.maxHp,
            mp = stats.maxMp,
            fury = stats.maxFury,
            elementMastery = fullMastery,
            spSkillProgress = fullSp,
            mpDirectProgress = fullMp,
        )
        syncLinaStatsWithHero(resetResources = true)
        linaElementMastery = fullMastery.toMutableMap()
        linaSpProgress = RpgCatalog.linaSkills.associate { it.id to 100f }.toMutableMap()
        linaMpDirectProgress = fullMp.toMutableMap()
        syncRafahStatsWithHero(resetResources = true)
        rafahElementMastery = fullMastery.toMutableMap()
        rafahSpProgress = RpgCatalog.rafahSkills.associate { it.id to 100f }.toMutableMap()
        rafahMpDirectProgress = fullMp.toMutableMap()

        heroPos = Vec3(0f, 0f, 8.8f)
        heroYaw = PI.toFloat()
        heroPrevYaw = heroYaw
        camYaw = heroYaw
        linaPos = Vec3(-1.8f, 0f, 10.2f)
        linaYaw = PI.toFloat()
        linaWeaponSummon = 0f
        rafahPos = Vec3(1.8f, 0f, 10.2f)
        rafahYaw = PI.toFloat()
        rafahRunStyle = 0
        rafahAxePlanted = false
        rafahRedEyes = false
        swordDrawnBlend = 0f
        heroActiveMove = HeroAnimMove.IDLE_OR_RUN

        // Spawn the Straw Dummy Training Boss right in front of the party + 6 Lv. 99 Frogs!
        testRoomMonsters.clear()
        val dummySpot = Vec3(0.0f, 0f, 3.2f)
        testRoomMonsters.add(
            MonsterEntity(
                id = -499,
                archetype = MonsterArchetype.STRAW_DUMMY,
                pos = dummySpot,
                yaw = 0f,
                waypoints = listOf(dummySpot),
                hp = 50000,
                maxHp = 50000,
                alive = true,
                level = 99,
            )
        )
        val spots = listOf(
            Vec3(-6.2f, 0f, -2.5f) to MonsterArchetype.FROG_AGILE,
            Vec3(0.0f, 0f, -5.2f) to MonsterArchetype.FROG_MAGIC_RES,
            Vec3(6.2f, 0f, -2.5f) to MonsterArchetype.FROG_AGILE,
            Vec3(-5.0f, 0f, -8.5f) to MonsterArchetype.FROG_MAGIC_RES,
            Vec3(5.0f, 0f, -8.5f) to MonsterArchetype.FROG_MAGIC_RES,
            Vec3(0.0f, 0f, -1.2f) to MonsterArchetype.FROG_AGILE,
        )
        spots.forEachIndexed { idx, (sp, arch) ->
            val maxHp = (arch.baseHp * 3.4f).toInt()
            testRoomMonsters.add(
                MonsterEntity(
                    id = -500 - idx,
                    archetype = arch,
                    pos = sp,
                    yaw = 0f,
                    waypoints = listOf(sp, sp + Vec3(2.4f, 0f, 1.4f), sp + Vec3(-2.4f, 0f, -1.2f)),
                    hp = maxHp,
                    maxHp = maxHp,
                    alive = true,
                    level = 99,
                )
            )
        }
        groundDrops.clear()
        pendingBattleDrops.clear()
        battleDissolveDrops.clear()
        phase = GamePhase.EXPLORE
    }

    private fun enterGrottoZone() {
        worldZone = WorldZone.GROTTO
        doorOpened = true
        portalCooldown = 1.8f
        heroPos = Vec3(0f, 0f, 13.8f)
        heroYaw = PI.toFloat()
        heroPrevYaw = heroYaw
        camYaw = PI.toFloat()
        camPos = Vec3(0f, 3.4f, 17.5f)
        camLook = Vec3(0f, 1.4f, 9.5f)
        heroVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        swordDrawnBlend = 0f
        grottoBossIntroActive = false
        if (!dryadDefeated) grottoRootsProgress = 0f
        phase = GamePhase.EXPLORE
        saveBannerText = "Gruta das Raízes • Procure o Cristal de Salvamento"
        saveBannerTimer = 4.2f
        emitHudSnapshot()
    }

    private fun enterGrottoFromWorldMap() {
        worldZone = WorldZone.GROTTO
        doorOpened = true
        portalCooldown = 1.8f
        heroPos = grottoExitDoorPos + Vec3(0f, 0f, 3.0f)
        heroYaw = 0f
        heroPrevYaw = 0f
        camYaw = 0f
        camPos = Vec3(0f, 3.4f, heroPos.z - 5.2f)
        camLook = Vec3(0f, 1.4f, heroPos.z + 3.0f)
        heroVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        swordDrawnBlend = 0f
        phase = GamePhase.EXPLORE
        saveBannerText = "Gruta das Raízes"
        saveBannerTimer = 2.6f
        emitHudSnapshot()
    }

    private fun enterWorldMapZone(fromCavern: Boolean) {
        worldZone = WorldZone.WORLD_MAP
        portalCooldown = 1.8f
        heroPos = if (fromCavern) {
            worldCavernNodePos + Vec3(0f, 0f, 3.2f)
        } else {
            worldForestNodePos + Vec3(0f, 0f, -3.0f)
        }
        heroYaw = if (fromCavern) 0f else PI.toFloat()
        heroPrevYaw = heroYaw
        camYaw = PI.toFloat()
        camPos = heroPos + Vec3(0f, 8.0f, 10.6f)
        camLook = heroPos + Vec3(0f, 0.7f, -2.0f)
        if (linaJoined) { linaPos = heroPos + Vec3(1.2f, 0f, 1.0f); linaYaw = heroYaw }
        if (rafahJoined) { rafahPos = heroPos + Vec3(-1.2f, 0f, 1.0f); rafahYaw = heroYaw }
        heroVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        swordDrawnBlend = 0f
        activeShopState = null
        activeInnState = null
        phase = GamePhase.EXPLORE
        saveBannerText = "Mapa Mundial (Costa) • Siga ao norte até a Caverna Úmida"
        saveBannerTimer = 3.8f
        emitHudSnapshot()
    }

    private fun enterHighlandWorldMapZone(fromZone: WorldZone) {
        worldZone = WorldZone.HIGHLAND_WORLD_MAP
        worldExitUnlocked = true
        portalCooldown = 2.0f
        heroPos = when (fromZone) {
            WorldZone.VILLAGE -> highlandVillageNodePos + Vec3(-3.3f, 0f, 0.4f)
            WorldZone.MOUNTAIN_CITY -> highlandCityNodePos + Vec3(0f, 0f, 3.8f)
            else -> highlandCavernExitNodePos + Vec3(2.8f, 0f, -1.6f)
        }
        heroYaw = when (fromZone) {
            WorldZone.VILLAGE -> -PI.toFloat() * 0.5f
            WorldZone.MOUNTAIN_CITY -> 0f
            else -> PI.toFloat() * 0.35f
        }
        heroPrevYaw = heroYaw
        camYaw = PI.toFloat()
        camPos = heroPos + Vec3(0f, 9.0f, 12.2f)
        camLook = heroPos + Vec3(0f, 0.7f, -2.0f)
        if (linaJoined) { linaPos = heroPos + Vec3(1.2f, 0f, 1.0f); linaYaw = heroYaw }
        if (rafahJoined) { rafahPos = heroPos + Vec3(-1.2f, 0f, 1.0f); rafahYaw = heroYaw }
        heroVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        swordDrawnBlend = 0f
        activeShopState = null
        activeInnState = null
        phase = GamePhase.EXPLORE
        saveBannerText = "Planalto das Montanhas Altas • Vila de Cinzabruna & Cidadela de Alta Pedra"
        saveBannerTimer = 4.6f
        emitHudSnapshot()
    }

    private fun enterCavernFloor3FromHighland() {
        worldZone = WorldZone.CAVERN
        switchCavernFloorMonsters(3)
        portalCooldown = 2.2f
        val ex = cavernMap.sunlitExitPos ?: cavernMap.entrancePos
        heroPos = ex + Vec3(0f, 0f, 4.4f)
        heroYaw = 0f
        heroPrevYaw = heroYaw
        camYaw = heroYaw
        camPos = heroPos + Vec3(0f, 3.4f, -5.8f)
        camLook = heroPos + Vec3(0f, 1.4f, 2.5f)
        if (linaJoined) { linaPos = heroPos + Vec3(1.25f, 0f, 1.1f); linaYaw = heroYaw }
        if (rafahJoined) { rafahPos = heroPos + Vec3(-1.25f, 0f, 1.1f); rafahYaw = heroYaw }
        heroVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        swordDrawnBlend = 0f
        phase = GamePhase.EXPLORE
        saveBannerText = "Santuário Abissal • Andar 3"
        saveBannerTimer = 3.2f
        emitHudSnapshot()
    }

    private fun enterSettlementZone(zone: WorldZone, overrideSpawnPos: Vec3? = null, overrideYawDeg: Float? = null) {
        val layout = SettlementData.layoutFor(zone) ?: return
        worldZone = zone
        activeInteriorId = ""
        portalCooldown = 2.0f
        settlementNpcStates.clear()
        layout.npcs.forEach { npc ->
            settlementNpcStates[npc.id] = NpcRuntimeState(
                pos = npc.startPos,
                yaw = Math.toRadians(npc.yawDeg.toDouble()).toFloat(),
            )
        }
        heroPos = overrideSpawnPos ?: layout.spawnPos
        heroYaw = if (overrideYawDeg != null) Math.toRadians(overrideYawDeg.toDouble()).toFloat() else PI.toFloat()
        heroPrevYaw = heroYaw
        camYaw = heroYaw
        val camBack = -dirFromYaw(camYaw)
        camPos = heroPos + camBack * 6.8f + Vec3(0f, 3.8f, 0f)
        camLook = heroPos + dirFromYaw(camYaw) * 2.5f + Vec3(0f, 1.45f, 0f)
        if (linaJoined) { linaPos = heroPos + camBack * 1.3f + Vec3(0.95f, 0f, 0f); linaYaw = heroYaw }
        if (rafahJoined) { rafahPos = heroPos + camBack * 1.3f + Vec3(-0.95f, 0f, 0f); rafahYaw = heroYaw }
        heroVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        swordDrawnBlend = 0f
        activeShopState = null
        activeInnState = null
        activeServiceNpcId = null
        phase = GamePhase.EXPLORE
        saveBannerText = layout.title
        saveBannerTimer = 3.8f
        emitHudSnapshot()
    }

    private fun enterInterior(interiorId: String) {
        val interior = InteriorData.byId(interiorId) ?: return
        worldZone = WorldZone.INTERIOR
        activeInteriorId = interior.id
        portalCooldown = 1.6f
        settlementNpcStates.clear()
        interior.npcs.forEach { npc ->
            settlementNpcStates[npc.id] = NpcRuntimeState(
                pos = npc.startPos,
                yaw = Math.toRadians(npc.yawDeg.toDouble()).toFloat(),
            )
        }
        heroPos = interior.spawnPos
        heroYaw = PI.toFloat()
        heroPrevYaw = heroYaw
        camYaw = heroYaw
        val distBack = if (interior.theme == InteriorTheme.CASTLE_HALL) 5.8f else 4.9f
        val heightUp = if (interior.theme == InteriorTheme.CASTLE_HALL) 3.4f else 2.95f
        camPos = Vec3(heroPos.x.coerceIn(-interior.halfW + 0.55f, interior.halfW - 0.55f), heightUp, heroPos.z + distBack)
        camLook = heroPos + Vec3(0f, 1.38f, -1.6f)
        if (linaJoined) { linaPos = interior.resolveCollision(heroPos + Vec3(1.1f, 0f, 0.9f), 0.46f); linaYaw = heroYaw }
        if (rafahJoined) { rafahPos = interior.resolveCollision(heroPos + Vec3(-1.1f, 0f, 0.9f), 0.48f); rafahYaw = heroYaw }
        heroVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        swordDrawnBlend = 0f
        activeShopState = null
        activeInnState = null
        activeServiceNpcId = null
        phase = GamePhase.EXPLORE
        saveBannerText = interior.title
        saveBannerTimer = 3.2f
        emitHudSnapshot()
    }

    private fun exitInterior() {
        val interior = currentInterior()
        if (interior == null) {
            enterSettlementZone(WorldZone.VILLAGE)
            return
        }
        val door = InteriorData.doorById(interior.parentZone, interior.returnDoorId)
        enterSettlementZone(
            zone = interior.parentZone,
            overrideSpawnPos = door?.returnSpawnPos,
            overrideYawDeg = door?.returnYawDeg,
        )
    }

    private fun tryInteractWithNpcList(npcs: List<SettlementNpcDef>): Boolean {
        val nearest = npcs.minByOrNull { npc ->
            val p = settlementNpcStates[npc.id]?.pos ?: npc.startPos
            (p - heroPos).length()
        } ?: return false
        val p = settlementNpcStates[nearest.id]?.pos ?: nearest.startPos
        if ((p - heroPos).length() > 3.65f) return false
        heroVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        heroYaw = yawFromDir(p.x - heroPos.x, p.z - heroPos.z)
        settlementNpcStates[nearest.id]?.let { st ->
            if (nearest.defaultPosture != NpcPosture.SIT) {
                // Standing NPCs turn squarely to face the hero right away with zero lingering neck offset
                st.yaw = yawFromDir(heroPos.x - p.x, heroPos.z - p.z)
                st.spineYawDeg = 0f
                st.headYawDeg = 0f
                st.headPitchDeg = 0f
            }
        }
        input.clearTransient()
        when (nearest.role) {
            NpcRole.SHOP_VILLAGE, NpcRole.SHOP_CITY_GEAR, NpcRole.SHOP_CITY_ARCANE -> {
                activeShopNpcRole = nearest.role
                activeServiceNpcId = nearest.id
                activeShopState = SettlementData.buildShopState(nearest.role, nearest.name)
                audioEngine?.playUiSelect()
            }
            NpcRole.INN_VILLAGE, NpcRole.INN_CITY -> {
                activeServiceNpcId = nearest.id
                activeInnState = SettlementData.buildInnState(nearest.role, nearest.name)
                audioEngine?.playUiSelect()
            }
            else -> {
                if (nearest.lines.isNotEmpty()) {
                    dialogueQueue = nearest.lines
                    dialogueQueueIdx = 0
                    val first = nearest.lines.first()
                    dialogueSpeaker = first.speaker
                    dialogueText = first.text
                    dialogueSubtle = false
                    activeTalkNpcId = nearest.id
                    activeTalkFocusPos = p
                    cutsceneMode = CutsceneMode.NPC_TALK
                    phase = GamePhase.CUTSCENE
                    storyFlags.add("talked_${nearest.id}")
                    audioEngine?.playUiSelect()
                }
            }
        }
        emitHudSnapshot()
        return true
    }

    private fun beginBeachOpeningStory() {
        resetWorld(newSeed = true, startInTitle = false)
        worldZone = WorldZone.BEACH
        phase = GamePhase.CUTSCENE
        cutsceneMode = CutsceneMode.BEACH_AWAKENING
        cutsceneTimer = 0f
        heroPos = beachStartPos
        heroYaw = PI.toFloat() * 0.50f
        heroPrevYaw = heroYaw
        camYaw = PI.toFloat() * 0.50f
        heroHasSword = false
        beachSwordPickedUp = false
        beachSwordBurstDone = false
        flashbackBounce1Done = false
        flashbackBounce2Done = false
        flashbackCrashDone = false
        skipHeroForFpv = false
        val kp = OpeningCutsceneAnimator.POSE_SUPINE
        OpeningCutsceneAnimator.applyToRig(kp, heroAnimator.pose)
        useOpeningPoseOverride = true
        heroLyingPitchDeg = kp.pelvisPitch
        heroLyingDropY = 0f
        heroDizzyRollDeg = kp.pelvisRoll
        swordDrawnBlend = 0f
        storyFadeAlpha = 1f
        storyFlashbackSepia = 0f
        storyCaptionText = "Capítulo 1: Cinzas na Maré"
        storySubtitleText = ""
        camPos = Vec3(beachStartPos.x + 1.4f, 1.05f, beachStartPos.z + 3.2f)
        camLook = Vec3(beachStartPos.x + 0.1f, 0.28f, beachStartPos.z)
        input.clearTransient()
        emitHudSnapshot()
    }

    private fun finishBeachOpeningToExplore() {
        enterBeachZoneExplore()
        saveBannerText = "Siga pela areia até a floresta — a Lâmina Negra é sua."
        saveBannerTimer = 4.6f
        emitHudSnapshot()
    }

    private fun enterBeachZoneExplore() {
        worldZone = WorldZone.BEACH
        cutsceneMode = CutsceneMode.NONE
        phase = GamePhase.EXPLORE
        portalCooldown = 1.2f
        heroPos = Vec3(beachSwordPos.x - 0.4f, 0f, beachSwordPos.z + 0.2f)
        heroYaw = PI.toFloat() * 0.5f
        heroPrevYaw = heroYaw
        camYaw = PI.toFloat() * 0.5f
        heroHasSword = true
        beachSwordPickedUp = true
        useOpeningPoseOverride = false
        skipHeroForFpv = false
        heroAnimator.pose.lThighRoll = 0f
        heroAnimator.pose.rThighRoll = 0f
        heroLyingPitchDeg = 0f
        heroLyingDropY = 0f
        heroDizzyRollDeg = 0f
        swordDrawnBlend = 0f
        storyFadeAlpha = 0f
        storyFlashbackSepia = 0f
        storyCaptionText = ""
        storySubtitleText = ""
        camPos = heroPos + Vec3(-6.2f, 2.95f, 1.4f)
        camLook = heroPos + Vec3(2.8f, 1.4f, 0f)
        heroVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        input.clearTransient()
    }

    private fun enterLabyrinthFromBeach() {
        worldZone = WorldZone.LABYRINTH
        portalCooldown = 1.8f
        heroPos = labyrinth.heroSpawn
        heroYaw = PI.toFloat()
        heroPrevYaw = heroYaw
        camYaw = PI.toFloat()
        camPos = heroPos + Vec3(0f, 3.3f, 5.8f)
        camLook = heroPos + Vec3(0f, 1.4f, -2.5f)
        heroVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        heroAnimator.pose.lThighRoll = 0f
        heroAnimator.pose.rThighRoll = 0f
        swordDrawnBlend = 0f
        heroHasSword = true
        heroLyingPitchDeg = 0f
        heroLyingDropY = 0f
        heroDizzyRollDeg = 0f
        phase = GamePhase.EXPLORE
        saveBannerText = "Floresta Labirinto"
        saveBannerTimer = 3.2f
        emitHudSnapshot()
    }

    private fun enterCavernZone() {
        enterCavernFloor(1, fromAbove = false, enteringFromWorld = true)
    }

    private fun enterCavernFloor(floor: Int, fromAbove: Boolean, enteringFromWorld: Boolean = false) {
        worldZone = WorldZone.CAVERN
        switchCavernFloorMonsters(floor)
        portalCooldown = 2.2f
        heroPos = when {
            enteringFromWorld -> cavernMap.entrancePos + Vec3(0f, 0f, -5.2f)
            fromAbove && cavernMap.stairsDownPos != null -> cavernMap.stairsDownPos!! + Vec3(0f, 0f, 4.4f)
            !fromAbove && cavernMap.stairsUpPos != null -> cavernMap.stairsUpPos!! + Vec3(0f, 0f, -4.4f)
            else -> cavernMap.entrancePos + Vec3(0f, 0f, -5.2f)
        }
        heroYaw = if (fromAbove) 0f else PI.toFloat()
        heroPrevYaw = heroYaw
        camYaw = heroYaw
        camPos = heroPos + Vec3(-sin(heroYaw) * 5.8f, 3.4f, -cos(heroYaw) * 5.8f)
        camLook = heroPos + Vec3(sin(heroYaw) * 2.5f, 1.4f, cos(heroYaw) * 2.5f)
        if (linaJoined) {
            linaPos = heroPos + Vec3(1.25f, 0f, 1.1f)
            linaYaw = heroYaw
        }
        heroVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        swordDrawnBlend = 0f
        phase = GamePhase.EXPLORE
        saveBannerText = when (currentCavernFloor) {
            1 -> "Caverna Úmida • Andar 1 (Monstros Nv. 7–9)"
            2 -> "Abismo de Ametista • Andar 2 (Monstros Nv. 10–13)"
            else -> "Santuário Abissal • Andar 3 (Monstros Nv. 14–18)"
        }
        saveBannerTimer = 4.2f
        emitHudSnapshot()
    }

    private fun buildCurrentSavedGameData(): SavedGameData {
        val allAliveCavern = cavernMonstersByFloor.values.flatten().filter { it.alive }.map { it.id }.toSet()
        return SavedGameData(
            stats = stats,
            zone = worldZone,
            heroX = heroPos.x,
            heroZ = heroPos.z,
            heroYaw = heroYaw,
            doorOpened = doorOpened,
            chestOpened = chestOpened,
            oldManState = oldManState,
            dryadDefeated = dryadDefeated,
            labyrinthSeed = labyrinthSeed.toLong(),
            aliveMonsterIds = monsters.filter { it.alive }.map { it.id }.toSet(),
            cavernChestOpened = cavernChestOpened,
            aliveCavernMonsterIds = allAliveCavern,
            cavernFloor = currentCavernFloor,
            linaJoined = linaJoined,
            linaHp = linaHp,
            linaMaxHp = linaMaxHp,
            linaSp = linaSp,
            linaMp = linaMp,
            linaLevel = linaLevel,
            openedCavernChestIds = openedCavernChestIds.toSet(),
            solvedCavernPuzzleIds = solvedCavernPuzzleIds.toSet(),
            storyFlags = storyFlags.toSet(),
            worldExitUnlocked = worldExitUnlocked,
            rafahJoined = rafahJoined,
            rafahHp = rafahHp,
            rafahMaxHp = rafahMaxHp,
            rafahSp = rafahSp,
            rafahMp = rafahMp,
            rafahLevel = rafahLevel,
            fieldLeader = fieldLeader,
            interiorId = activeInteriorId,
        )
    }

    private fun saveCurrentGame(slot: Int = 1) {
        saveStore?.save(buildCurrentSavedGameData(), slot = slot)
        onSaveSlotsChanged?.invoke()
    }

    private fun loadSavedGame(slot: Int = 1) {
        val data = saveStore?.load(slot) ?: return
        applySavedGameData(data, "Slot $slot carregado!")
    }

    private fun applySavedGameData(data: SavedGameData, bannerMessage: String) {
        labyrinthSeed = data.labyrinthSeed.toInt()
        labyrinth = ForestLabyrinth(seed = labyrinthSeed)
        cachedMapGrid = labyrinth.walls.toList()
        stats = data.stats.withRecomputedGear()
        worldZone = data.zone
        currentCavernFloor = data.cavernFloor.coerceIn(1, CavernMap.FLOOR_COUNT)
        linaJoined = data.linaJoined
        linaHp = data.linaHp
        linaMaxHp = data.linaMaxHp
        linaSp = data.linaSp
        linaMp = data.linaMp
        linaLevel = data.linaLevel
        rafahJoined = data.rafahJoined
        rafahHp = data.rafahHp
        rafahMaxHp = data.rafahMaxHp
        rafahSp = data.rafahSp
        rafahMp = data.rafahMp
        rafahLevel = data.rafahLevel
        fieldLeader = data.fieldLeader
        doorOpened = data.doorOpened
        chestOpened = data.chestOpened
        chestLidAngleDeg = if (chestOpened) -112f else 0f
        cavernChestOpened = data.cavernChestOpened
        cavernChestLidAngleDeg = if (cavernChestOpened) -112f else 0f
        openedCavernChestIds.clear(); openedCavernChestIds.addAll(data.openedCavernChestIds)
        if (cavernChestOpened) openedCavernChestIds.add("cav_f3_abyss_wpn")
        cavernChestLidAngles.clear()
        openedCavernChestIds.forEach { cavernChestLidAngles[it] = 112f }
        solvedCavernPuzzleIds.clear(); solvedCavernPuzzleIds.addAll(data.solvedCavernPuzzleIds)
        storyFlags.clear(); storyFlags.addAll(data.storyFlags)
        worldExitUnlocked = data.worldExitUnlocked
        activeInteriorId = if (worldZone == WorldZone.INTERIOR) data.interiorId else ""
        if (worldZone == WorldZone.INTERIOR) {
            val room = currentInterior()
            if (room != null) {
                settlementNpcStates.clear()
                room.npcs.forEach { npc ->
                    settlementNpcStates[npc.id] = NpcRuntimeState(
                        pos = npc.startPos,
                        yaw = Math.toRadians(npc.yawDeg.toDouble()).toFloat(),
                    )
                }
            } else {
                worldZone = WorldZone.VILLAGE
                activeInteriorId = ""
            }
        }
        if (worldZone == WorldZone.VILLAGE || worldZone == WorldZone.MOUNTAIN_CITY) {
            SettlementData.layoutFor(worldZone)?.let { layout ->
                settlementNpcStates.clear()
                layout.npcs.forEach { npc ->
                    settlementNpcStates[npc.id] = NpcRuntimeState(
                        pos = npc.startPos,
                        yaw = Math.toRadians(npc.yawDeg.toDouble()).toFloat(),
                    )
                }
            }
        }
        oldManState = data.oldManState
        dryadDefeated = data.dryadDefeated
        heroPos = Vec3(data.heroX, 0f, data.heroZ)
        heroYaw = data.heroYaw
        heroPrevYaw = heroYaw
        camYaw = heroYaw
        linaPos = heroPos + Vec3(1.25f, 0f, 1.1f)
        linaYaw = heroYaw
        rafahPos = heroPos + Vec3(-1.25f, 0f, 1.1f)
        rafahYaw = heroYaw
        heroVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        grottoBossIntroActive = false
        grottoRootsProgress = 0f
        cutsceneMode = CutsceneMode.NONE
        activeShopState = null
        activeInnState = null
        activeServiceNpcId = null
        monsters.forEach { m ->
            if (m.id !in data.aliveMonsterIds) {
                m.alive = false
                m.defeatScale = 0f
            }
        }
        initCavernMonsters()
        if (data.aliveCavernMonsterIds.isNotEmpty()) {
            cavernMonstersByFloor.values.forEach { list ->
                list.forEach { m ->
                    if (m.id !in data.aliveCavernMonsterIds) {
                        m.alive = false
                        m.defeatScale = 0f
                    }
                }
            }
            switchCavernFloorMonsters(currentCavernFloor)
        }
        groundDrops.clear()
        pendingBattleDrops.clear()
        battleDissolveDrops.clear()
        portalCooldown = 1.4f
        phase = GamePhase.EXPLORE
        saveBannerText = bannerMessage
        saveBannerTimer = 3.2f
        latestRecoverySnapshot = buildCurrentSavedGameData()
        emitHudSnapshot()
    }

    private fun spawnMonsterDisintegrateChunks(origin: Vec3, archetype: MonsterArchetype) {
        val (r, g, b, count) = when (archetype) {
            MonsterArchetype.STALKER -> listOf(0.28f, 0.30f, 0.38f, 18f)
            MonsterArchetype.SPECTRAL_WOLF -> listOf(0.45f, 0.88f, 1.0f, 20f)
            MonsterArchetype.BRUTE -> listOf(0.56f, 0.42f, 0.28f, 22f)
            MonsterArchetype.WRAITH -> listOf(0.42f, 0.30f, 0.62f, 18f)
            MonsterArchetype.CAVE_CRAWLER -> listOf(0.32f, 0.88f, 0.98f, 22f)
            MonsterArchetype.STONE_GOLEM -> listOf(0.24f, 0.30f, 0.42f, 26f)
            MonsterArchetype.ABYSSAL_BAT -> listOf(0.68f, 0.24f, 0.56f, 20f)
            MonsterArchetype.FROG_AGILE -> listOf(0.28f, 0.86f, 0.44f, 18f)
            MonsterArchetype.FROG_MAGIC_RES -> listOf(0.46f, 0.36f, 0.96f, 22f)
            MonsterArchetype.STRAW_DUMMY -> listOf(0.92f, 0.72f, 0.24f, 34f)
            MonsterArchetype.DRYAD_CORE,
            MonsterArchetype.DRYAD_LEFT_ARM,
            MonsterArchetype.DRYAD_RIGHT_ARM -> listOf(0.68f, 0.48f, 0.30f, 28f)
        }
        val n = count.toInt()
        for (i in 0 until n) {
            val ang = (i.toFloat() / n) * 6.283f + hashFloat(i * 19 + woodDebris.size) * 0.55f
            val spd = 1.9f + hashFloat(i * 31 + 7) * 4.4f
            val vy = 2.6f + hashFloat(i * 17 + 13) * 4.8f
            val brighten = if (i % 3 == 0) 1.28f else if (i % 3 == 1) 1.0f else 0.72f
            woodDebris.add(
                WoodDebris(
                    pos = origin + Vec3(cos(ang) * 0.45f, 0.55f + hashFloat(i * 13) * 1.15f, sin(ang) * 0.45f),
                    vel = Vec3(cos(ang) * spd, vy, sin(ang) * spd),
                    rotX = hashFloat(i * 7) * 360f,
                    rotY = hashFloat(i * 11) * 360f,
                    rotVelX = (hashFloat(i * 23) - 0.5f) * 620f,
                    rotVelY = (hashFloat(i * 29) - 0.5f) * 560f,
                    life = 1.15f + hashFloat(i * 5) * 0.55f,
                    maxLife = 1.7f,
                    scale = 0.42f + hashFloat(i * 3) * 0.52f,
                    tintR = (r * brighten).coerceAtMost(1.3f),
                    tintG = (g * brighten).coerceAtMost(1.3f),
                    tintB = (b * brighten).coerceAtMost(1.3f),
                ),
            )
        }
    }

    private fun spawnWoodExplosion(origin: Vec3, count: Int) {
        for (i in 0 until count) {
            val ang = (i.toFloat() / count) * 6.28f + hashFloat(i * 19 + woodDebris.size) * 0.5f
            val spd = 2.6f + hashFloat(i * 31 + 7) * 5.8f
            val vy = 2.4f + hashFloat(i * 17 + 13) * 5.6f
            woodDebris.add(
                WoodDebris(
                    pos = origin + Vec3(cos(ang) * 0.6f, 0.8f + hashFloat(i * 13) * 2.8f, sin(ang) * 0.6f),
                    vel = Vec3(cos(ang) * spd, vy, sin(ang) * spd),
                    rotX = hashFloat(i * 7) * 360f,
                    rotY = hashFloat(i * 11) * 360f,
                    rotVelX = (hashFloat(i * 23) - 0.5f) * 540f,
                    rotVelY = (hashFloat(i * 29) - 0.5f) * 480f,
                    life = 1.65f + hashFloat(i * 5) * 0.65f,
                    maxLife = 2.3f,
                    scale = 0.65f + hashFloat(i * 3) * 0.95f,
                    tintR = 1.0f,
                    tintG = 0.90f,
                    tintB = 0.74f,
                ),
            )
        }
    }

    private fun updateWoodDebris(dt: Float) {
        val it = woodDebris.iterator()
        while (it.hasNext()) {
            val d = it.next()
            d.life -= dt
            if (d.life <= 0f) it.remove()
            else {
                d.vel = Vec3(d.vel.x * (1f - 0.8f * dt), d.vel.y - 9.2f * dt, d.vel.z * (1f - 0.8f * dt))
                d.pos += d.vel * dt
                if (d.pos.y < 0.08f) {
                    d.pos = Vec3(d.pos.x, 0.08f, d.pos.z)
                    d.vel = Vec3(d.vel.x * 0.5f, -d.vel.y * 0.35f, d.vel.z * 0.5f)
                }
                d.rotX += d.rotVelX * dt
                d.rotY += d.rotVelY * dt
            }
        }
    }

    private fun beginDryadBossBattle() {
        savedExploreHeroPos = heroPos
        savedExploreHeroYaw = heroYaw
        savedExploreCamYaw = camYaw
        savedExploreCamPos = camPos
        savedExploreCamLook = camLook
        battleMapLeader = null
        isBossBattle = true
        battleInitiative = InitiativeType.NEUTRAL
        battleTurnCount = 1
        battleLastDamageText = ""
        battleCancelFlashText = ""
        cancelFlashTimer = 0f
        battleComboCount = 0
        battleComboDamage = 0
        heroQueuedAction = null
        heroQueuedSkill = null
        heroActiveMove = HeroAnimMove.COMBAT_STANCE
        heroActionAnimT = 0f
        heroVel = Vec3.ZERO
        heroKnockbackVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        heroAtkBuffTurns = 0
        heroDefBuffTurns = 0
        heroSpdBuffTurns = 0
        heroActMode = ActorActMode.NONE
        heroNormalTimer = 0f
        heroNormalHits = 0
        heroDodgeOffset = Vec3.ZERO
        heroDodgeTimer = 0f
        heroAfterimages.clear()
        enemyAfterimages.clear()
        linaAfterimages.clear()
        linaDodgeOffset = Vec3.ZERO
        linaDodgeTimer = 0f
        linaActMode = ActorActMode.NONE
        linaActiveMove = LinaAnimMove.COMBAT_STANCE
        linaCrossFxTimer = 0f
        linaGoldenWaveFxTimer = 0f
        linaUltimateVfxTimer = 0f
        linaCloneFlashTimer = 0f
        linaJumpY = 0f; linaSpinYDeg = 0f; linaFlipXDeg = 0f
        deferredLinaHits.clear()
        spDragonFuryTimer = 0f
        superCutInTimer = 0f
        superCutInIsLina = false
        linaScissorOrbitMode = 0
        lastVictoryAttacker = PartyActor.HERO
        deferSpecialDamageActive = false
        deferredHeroHits.clear()
        deferredMonsterDamageToHero = 0
        battleHadIceGlandDropThisFight = false
        enemySlashVisible = 0f
        actingEnemySlotId = null
        stats = stats.copy(isGuarding = false)
        input.clearTransient()

        pendingVictoryTransition = false
        victoryDelayTimer = 0f
        autoAiDelayTimer = 0.35f
        battleArenaCenter = Vec3.ZERO
        heroHomePos = Vec3(0f, 0f, 5.4f)
        heroPos = heroHomePos
        heroYaw = PI.toFloat()
        heroPrevYaw = heroYaw
        heroIp = 42f
        heroIpSpeed = 9.8f

        val formation = BattleFormationGenerator.buildDryadBossFormation()
        val partPositions = listOf(
            Vec3(0f, 0f, -5.0f),       // Tronco (Core)
            Vec3(-3.05f, 0f, -4.05f),  // Garra Esq.
            Vec3(3.05f, 0f, -4.05f),   // Garra Dir.
        )
        battleEnemies.clear()
        val dryadLv = effectiveMonsterLevel(5)
        val hpMult = BattleFormationGenerator.monsterHpMultiplier(dryadLv)
        formation.forEachIndexed { idx, arch ->
            val pos = partPositions[idx]
            val scaledBossHp = (arch.baseHp * hpMult).toInt().coerceAtLeast(arch.baseHp)
            val entity = MonsterEntity(
                id = -(100 + idx),
                archetype = arch,
                pos = pos,
                yaw = 0f,
                waypoints = emptyList(),
                hp = scaledBossHp,
                maxHp = scaledBossHp,
                alive = true,
                alertLevel = 1f,
                defeatScale = 1f,
                level = dryadLv,
            )
            val slot = BattleEnemySlot(
                slotId = idx,
                entity = entity,
                displayName = arch.displayName,
                isLeader = (idx == 0),
                homePos = pos,
                ip = when (idx) {
                    0 -> 28f
                    1 -> 46f
                    else -> 16f
                },
                ipSpeed = BattleFormationGenerator.baseIpSpeedFor(arch),
                turnToggle = idx,
                isBossPart = true,
                isBossCore = (arch == MonsterArchetype.DRYAD_CORE),
            )
            rollNextEnemyAction(slot)
            battleEnemies.add(slot)
        }
        selectedEnemySlotId = 0
        battleBannerText = "Chefe: Dríade Ancestral — Destrua o Tronco!"
        arenaPhaseHint = "3 partes agem na barra IP!"
        camPos = Vec3(7.0f, 4.6f, 12.2f)
        camLook = Vec3(0f, 2.5f, -3.6f)
        battleVictoryResult = null
        victoryAnimElapsed = 0f
        victoryLandBurstDone = false
        battleFlow = BattleFlowState.INTRO
        battleTimer = 1.05f
        phase = GamePhase.BATTLE_INTRO
        emitHudSnapshot()
    }

    private fun updateMonstersPatrolOnly(dt: Float) {
        for (m in monsters) {
            if (!m.alive) continue
            m.animPhase += dt * 3.1f
            val wp = m.waypoints[m.waypointIndex]
            val toWp = Vec3(wp.x - m.pos.x, 0f, wp.z - m.pos.z)
            if (toWp.length() < 0.25f) {
                m.waitTimer += dt
                if (m.waitTimer >= 1.2f) { m.waitTimer = 0f; m.waypointIndex = (m.waypointIndex + 1) % m.waypoints.size }
            } else {
                val dir = toWp.normalized()
                m.yaw = lerpAngle(m.yaw, yawFromDir(dir.x, dir.z), 1f - exp(-4.5f * dt))
                m.pos = labyrinth.resolveCollision(m.pos + dir * (m.archetype.moveSpeed * 0.48f * dt), m.archetype.hitRadius)
            }
        }
    }

    private fun updateMonstersAI(dt: Float) {
        val inCavern = (worldZone == WorldZone.CAVERN)
        val inTestRoom = (worldZone == WorldZone.TEST_ROOM)
        val activeList = when {
            inTestRoom -> testRoomMonsters
            inCavern -> cavernMonsters
            else -> monsters
        }
        fun clampMonsterPos(pos: Vec3, radius: Float): Vec3 = when {
            inTestRoom -> {
                val lim = 15.2f - radius
                val dist = hypot(pos.x.toDouble(), pos.z.toDouble()).toFloat()
                if (dist > lim && dist > 0.001f) Vec3(pos.x / dist * lim, 0f, pos.z / dist * lim) else Vec3(pos.x, 0f, pos.z)
            }
            inCavern -> cavernMap.resolveCollision(pos, radius, solvedCavernPuzzleIds)
            else -> labyrinth.resolveCollision(pos, radius)
        }
        for (m in activeList) {
            if (!m.alive) continue
            if (m.archetype == MonsterArchetype.STRAW_DUMMY) {
                // Stationary training boss — gentle idle sway only, never patrols or chases.
                m.animPhase += dt * 1.4f
                m.hitFlash = (m.hitFlash - dt * 4f).coerceAtLeast(0f)
                m.alertLevel = 0f
                m.isChasing = false
                if (m.fleeCooldown > 0f) m.fleeCooldown = (m.fleeCooldown - dt).coerceAtLeast(0f)
                continue
            }
            val isAmbushSpawn = inCavern && (m.id in ambushSpawnIds)
            val isAmbushIdle = isAmbushSpawn && !m.isChasing && m.alertLevel < 0.45f
            m.animPhase += dt * (if (m.isChasing) 9.8f else if (m.isAlert) 7.2f else if (isAmbushIdle) 1.4f else 3.4f)
            m.hitFlash = (m.hitFlash - dt * 4f).coerceAtLeast(0f)
            if (m.fleeCooldown > 0f) {
                m.fleeCooldown = (m.fleeCooldown - dt).coerceAtLeast(0f)
                m.alertLevel = (m.alertLevel - dt * 1.2f).coerceAtLeast(0f)
                m.isChasing = false
            }
            // Alert hop gravity & overhead '!' / '?' / red-tint timers
            if (m.alertJumpY > 0f || m.alertJumpVel > 0f) {
                m.alertJumpY += m.alertJumpVel * dt
                m.alertJumpVel -= 20.0f * dt
                if (m.alertJumpY <= 0f) {
                    m.alertJumpY = 0f
                    m.alertJumpVel = 0f
                }
            }
            if (m.alertPopTimer > 0f) m.alertPopTimer = (m.alertPopTimer - dt).coerceAtLeast(0f)
            if (m.deaggroTimer > 0f) m.deaggroTimer = (m.deaggroTimer - dt).coerceAtLeast(0f)
            if (m.alertFreezeTimer > 0f) m.alertFreezeTimer = (m.alertFreezeTimer - dt).coerceAtLeast(0f)
            m.alertRedTint = if (m.isChasing) {
                damp(m.alertRedTint, 0.58f, 3.2f, dt)
            } else {
                (m.alertRedTint - dt * 2.8f).coerceAtLeast(0f)
            }

            val diff = Vec3(heroPos.x - m.pos.x, 0f, heroPos.z - m.pos.z)
            val dist = diff.length()
            val dirToPlayer = if (dist > 0.001f) diff * (1f / dist) else Vec3(0f, 0f, 1f)
            val hasLos = inTestRoom || if (inCavern) cavernMap.hasLineOfSight(m.pos, heroPos) else labyrinth.hasLineOfSight(m.pos, heroPos)
            val frontDot = dirFromYaw(m.yaw).dot(dirToPlayer)
            val canSee = m.fleeCooldown <= 0f && hasLos && (
                (isAmbushIdle && ((frontDot >= -0.15f && dist <= 6.2f) || (frontDot >= 0.0f && dist <= 2.4f))) ||
                    (frontDot >= 0.25f && dist <= m.archetype.visionRange * 1.02f) ||
                    (frontDot >= -0.10f && dist <= 2.15f)
                )
            val origin = m.alertOriginPos ?: m.waypoints.firstOrNull() ?: m.pos
            val leashDist = FieldChaseRules.leashDistanceFor(isAmbushSpawn)
            val distFromOrigin = hypot((m.pos.x - origin.x).toDouble(), (m.pos.z - origin.z).toDouble()).toFloat()

            if (!m.isChasing && canSee && (!m.returningHome || distFromOrigin < leashDist * 0.72f)) {
                // Grandia-style alert detection: little hop, angry red tint, overhead '!' pop, chase!
                m.isChasing = true
                m.returningHome = false
                m.alertLevel = 1f
                m.alertJumpVel = FieldChaseRules.ALERT_HOP_VELOCITY
                m.alertJumpY = 0.04f
                m.alertPopTimer = FieldChaseRules.ALERT_POP_DURATION_SEC
                m.alertRedTint = 1.0f
                m.alertFreezeTimer = FieldChaseRules.ALERT_ANTICIPATION_SEC
                m.deaggroTimer = 0f
                m.chaseStuckTimer = 0f
                if (m.alertOriginPos == null) {
                    m.alertOriginPos = m.waypoints.firstOrNull() ?: m.pos
                }
                if (isAmbushSpawn) {
                    saveBannerText = "EMBOSCADA!"
                    saveBannerTimer = 1.6f
                }
                audioEngine?.playMonsterSound(m.archetype)
            } else if (!m.isChasing) {
                m.alertLevel = (m.alertLevel - dt * 1.1f).coerceAtLeast(0f)
            }

            if (m.isChasing && m.fleeCooldown <= 0f) {
                if (m.alertFreezeTimer <= 0f) {
                    m.yaw = lerpAngle(m.yaw, yawFromDir(dirToPlayer.x, dirToPlayer.z), 1f - exp(-5.2f * dt))
                }
                if (FieldChaseRules.shouldBreakChase(distFromOrigin, leashDist, hasLos, dist, m.archetype.visionRange, m.chaseStuckTimer)) {
                    // Hit territory leash limit or lost hero — give up with '?' and return home!
                    m.isChasing = false
                    m.returningHome = true
                    m.alertLevel = 0f
                    m.alertPopTimer = 0f
                    m.deaggroTimer = FieldChaseRules.DEAGGRO_POP_DURATION_SEC
                    m.chaseStuckTimer = 0f
                } else if (m.alertFreezeTimer <= 0f) {
                    val chaseSpeed = FieldChaseRules.chaseSpeedFor(isAmbushSpawn)
                    val totalStep = chaseSpeed * dt
                    val subSteps = ((totalStep / 0.40f).toInt() + 1).coerceIn(1, 4)
                    val subStepDist = totalStep / subSteps
                    val prevPos = m.pos
                    var curPos = m.pos
                    for (s in 0 until subSteps) {
                        curPos = clampMonsterPos(curPos + dirToPlayer * subStepDist, m.archetype.hitRadius)
                    }
                    m.pos = curPos
                    val actualStep = hypot((curPos.x - prevPos.x).toDouble(), (curPos.z - prevPos.z).toDouble()).toFloat()
                    if (actualStep < chaseSpeed * dt * 0.25f) {
                        m.chaseStuckTimer += dt
                    } else {
                        m.chaseStuckTimer = (m.chaseStuckTimer - dt * 2f).coerceAtLeast(0f)
                    }
                }
            } else if (m.returningHome) {
                val toHome = Vec3(origin.x - m.pos.x, 0f, origin.z - m.pos.z)
                if (toHome.length() < 0.55f) {
                    m.returningHome = false
                    m.chaseStuckTimer = 0f
                } else {
                    val dir = toHome.normalized()
                    m.yaw = lerpAngle(m.yaw, yawFromDir(dir.x, dir.z), 1f - exp(-6.0f * dt))
                    m.pos = clampMonsterPos(m.pos + dir * (m.archetype.moveSpeed * 0.82f * dt), m.archetype.hitRadius)
                }
            } else if (m.waypoints.isNotEmpty()) {
                val wp = m.waypoints[m.waypointIndex]
                val toWp = Vec3(wp.x - m.pos.x, 0f, wp.z - m.pos.z)
                if (toWp.length() < 0.28f) {
                    m.waitTimer += dt
                    if (m.waitTimer >= 1.5f) { m.waitTimer = 0f; m.waypointIndex = (m.waypointIndex + 1) % m.waypoints.size }
                } else {
                    val dir = toWp.normalized()
                    m.yaw = lerpAngle(m.yaw, yawFromDir(dir.x, dir.z), 1f - exp(-4.8f * dt))
                    m.pos = clampMonsterPos(m.pos + dir * (m.archetype.moveSpeed * 0.50f * dt), m.archetype.hitRadius)
                }
            }

            if (m.fleeCooldown <= 0f && dist <= m.archetype.hitRadius + 0.78f) {
                startBattle(m, computeEngagementInitiative(m))
                return
            }
        }
    }

    private fun computeEngagementInitiative(m: MonsterEntity): InitiativeType {
        val toPlayer = (heroPos - m.pos).normalized()
        val fromBehind = dirFromYaw(m.yaw).dot(toPlayer) < -0.20f
        if ((!m.isChasing || m.alertFreezeTimer > 0f) && fromBehind) return InitiativeType.BACKSTAB_PLAYER
        val toMonster = (m.pos - heroPos).normalized()
        if (dirFromYaw(heroYaw).dot(toMonster) < -0.25f) return InitiativeType.AMBUSH_ENEMY
        return InitiativeType.NEUTRAL
    }

    private fun startBattle(monster: MonsterEntity, initiative: InitiativeType) {
        if (battleTransitionTimer > 0f || inBattlePhase()) return
        triggerTransition("BATALHA!", 1.15f) {
            beginBattleImmediate(monster, initiative)
        }
    }

    private fun beginBattleImmediate(monster: MonsterEntity, initiative: InitiativeType) {
        // Save exploration transform so returning from the expanded battle arena is seamless
        savedExploreHeroPos = heroPos
        savedExploreHeroYaw = heroYaw
        savedExploreCamYaw = camYaw
        savedExploreCamPos = camPos
        savedExploreCamLook = camLook
        battleMapLeader = monster
        isBossBattle = false

        battleInitiative = initiative
        battleTurnCount = 1
        battleLastDamageText = ""
        battleCancelFlashText = ""
        cancelFlashTimer = 0f
        battleComboCount = 0
        battleComboDamage = 0
        heroQueuedAction = null
        heroQueuedSkill = null
        heroActiveMove = HeroAnimMove.COMBAT_STANCE
        heroActionAnimT = 0f
        heroVel = Vec3.ZERO
        heroKnockbackVel = Vec3.ZERO
        heroGroundSpeed = 0f
        heroMoveSpeedNorm = 0f
        heroAtkBuffTurns = 0
        heroDefBuffTurns = 0
        heroSpdBuffTurns = 0
        heroActMode = ActorActMode.NONE
        heroNormalTimer = 0f
        heroNormalHits = 0
        heroDodgeOffset = Vec3.ZERO
        heroDodgeTimer = 0f
        heroAfterimages.clear()
        enemyAfterimages.clear()
        linaAfterimages.clear()
        linaDodgeOffset = Vec3.ZERO
        linaDodgeTimer = 0f
        linaActMode = ActorActMode.NONE
        linaActiveMove = LinaAnimMove.COMBAT_STANCE
        linaCrossFxTimer = 0f
        linaGoldenWaveFxTimer = 0f
        linaUltimateVfxTimer = 0f
        linaCloneFlashTimer = 0f
        linaJumpY = 0f; linaSpinYDeg = 0f; linaFlipXDeg = 0f
        deferredLinaHits.clear()
        spDragonFuryTimer = 0f
        superCutInTimer = 0f
        superCutInIsLina = false
        superCutInIsRafah = false
        linaScissorOrbitMode = 0
        rafahAfterimages.clear()
        rafahDodgeOffset = Vec3.ZERO
        rafahDodgeTimer = 0f
        rafahActMode = ActorActMode.NONE
        rafahActiveMove = RafahAnimMove.COMBAT_STANCE
        rafahAttackActive = false
        rafahAttackSkill = null
        rafahAttackAction = null
        rafahRedEyes = false
        rafahAxePlanted = false
        rafahAxeOnBack = false
        rafahCastingMpSpell = false
        rafahCastingSp = false
        rafahPendingSkill = null
        rafahPendingAction = null
        rafahJumpY = 0f; rafahSpinYDeg = 0f; rafahFlipXDeg = 0f
        rafahAtkBuffTurns = 0; rafahDefBuffTurns = 0; rafahSpdBuffTurns = 0
        deferredRafahHits.clear()
        battleCancelFlashText = ""
        cancelFlashTimer = 0f
        battleLastDamageText = ""
        battleComboCount = 0
        battleComboDamage = 0
        linaVictoryKissSparkDone = false
        linaVictoryTossDissolveDone = false
        linaVictoryLandBurstDone = false
        linaVictoryScissorTossY = 0f
        linaVictoryScissorSpin = 0f
        linaVictoryKissProgress = 0f
        linaVictoryHearts.clear()
        linaKissCycleCount = 0
        rafahVictoryLandBurstDone = false
        rafahVictoryHowlBurstDone = false
        lastVictoryAttacker = PartyActor.HERO
        deferSpecialDamageActive = false
        deferredHeroHits.clear()
        deferredMonsterDamageToHero = 0
        battleHadIceGlandDropThisFight = false
        enemySlashVisible = 0f
        actingEnemySlotId = null
        pendingVictoryTransition = false
        victoryDelayTimer = 0f
        autoAiDelayTimer = 0.35f
        stats = stats.copy(isGuarding = false)
        input.clearTransient()

        // Expand single roaming monster into a Grandia 2 HD-style group (or Straw Dummy / Lv.99 Frogs in Test Room!)
        battleArenaCenter = Vec3.ZERO
        isTestRoomBattle = (worldZone == WorldZone.TEST_ROOM)
        dummyAttackedThisRound = false
        dummyIdleActionsCount = 0
        dummyExploding = false
        val isDummyEncounter = monster.archetype == MonsterArchetype.STRAW_DUMMY
        val formation = when {
            isDummyEncounter -> listOf(MonsterArchetype.STRAW_DUMMY)
            isTestRoomBattle -> BattleFormationGenerator.buildTestRoomFrogFormation()
            else -> BattleFormationGenerator.buildFormation(monster.archetype, battleEncounterCount++)
        }
        val labels = BattleFormationGenerator.buildDisplayLabels(formation)
        val enemyStarts = BattleFormationGenerator.initialEnemyPositions(formation.size)
        val groupSize = formation.size

        isLinaRescueBattle = false
        linaInBattle = linaJoined || isTestRoomBattle || fieldLeader == PartyActor.LINA
        rafahInBattle = rafahJoined || isTestRoomBattle || fieldLeader == PartyActor.RAFAH
        activeCommandActor = PartyActor.HERO
        linaIp = 32f
        linaPendingAction = null
        linaPendingSkill = null
        linaActionTimer = 0f
        linaSlashAnimT = 0f
        linaSlashArcVis = 0f
        linaAttackActive = false
        linaWeaponSummon = 0f // Starts unarmed — magically summons scissors during BATTLE_INTRO!
        linaWeaponFxTimer = 0.72f
        linaWeaponFxMode = 1
        linaScissorSnapDeg = 18f
        rafahIp = 36f
        rafahActionTimer = 0f
        rafahSlashAnimT = 0f
        when {
            linaInBattle && rafahInBattle -> {
                heroHomePos = Vec3(-2.35f, 0f, 3.85f)
                linaHomePos = Vec3(0.0f, 0f, 3.65f)
                rafahHomePos = Vec3(2.35f, 0f, 3.85f)
            }
            linaInBattle -> {
                heroHomePos = Vec3(-1.35f, 0f, 3.85f)
                linaHomePos = Vec3(1.55f, 0f, 3.65f)
            }
            else -> {
                heroHomePos = Vec3(0f, 0f, 3.85f)
            }
        }
        heroPos = heroHomePos
        linaPos = linaHomePos
        rafahPos = rafahHomePos
        linaYaw = PI.toFloat()
        rafahYaw = PI.toFloat()
        heroYaw = PI.toFloat()
        heroPrevYaw = heroYaw
        skirmishAngle = 0f
        skirmishDir = if (battleTurnCount % 2 == 0) 1f else -1f
        heroIpSpeed = 9.8f

        battleEnemies.clear()
        val monLv = if (isTestRoomBattle) 99 else effectiveMonsterLevel(
            if (monster.level > 1) monster.level else zoneBaseMonsterLevel(monster.archetype)
        )
        val hpMult = if (isTestRoomBattle) 3.4f else BattleFormationGenerator.monsterHpMultiplier(monLv)
        formation.forEachIndexed { idx, archetype ->
            val isLeader = idx == 0
            val scaledHp = if (archetype == MonsterArchetype.STRAW_DUMMY) {
                50000
            } else {
                (BattleFormationGenerator.scaleEnemyHp(archetype.baseHp, isLeader, groupSize) * hpMult).toInt().coerceAtLeast(32)
            }
            val startPos = enemyStarts[idx]
            val startYaw = yawFromDir(heroPos.x - startPos.x, heroPos.z - startPos.z)
            val battleEntity = MonsterEntity(
                id = if (isLeader) monster.id else -(idx + 1),
                archetype = archetype,
                pos = startPos,
                yaw = startYaw,
                waypoints = emptyList(),
                hp = scaledHp,
                maxHp = scaledHp,
                alive = true,
                alertLevel = 1f,
                defeatScale = 1f,
                level = monLv,
            )
            val initIp = if (archetype == MonsterArchetype.STRAW_DUMMY) {
                46f
            } else {
                when (initiative) {
                    InitiativeType.BACKSTAB_PLAYER -> (16f - idx * 4f).coerceAtLeast(4f)
                    InitiativeType.AMBUSH_ENEMY -> (74f - idx * 8f).coerceAtLeast(48f)
                    InitiativeType.NEUTRAL -> (42f - idx * 7f).coerceAtLeast(18f)
                }
            }
            val slot = BattleEnemySlot(
                slotId = idx,
                entity = battleEntity,
                displayName = labels[idx],
                isLeader = isLeader,
                homePos = startPos,
                ip = initIp,
                ipSpeed = BattleFormationGenerator.baseIpSpeedFor(archetype),
                turnToggle = idx % 2, // Mix starting physical attacks & elemental skills across the pack
                firstAmbushBonus = (initiative == InitiativeType.AMBUSH_ENEMY),
            )
            rollNextEnemyAction(slot)
            battleEnemies.add(slot)
        }
        selectedEnemySlotId = battleEnemies.first().slotId

        when (initiative) {
            InitiativeType.BACKSTAB_PLAYER -> {
                heroIp = 70f
                heroFirstBackstabBonus = true
                battleBannerText = "Emboscada! ${formation.size} inimigos à frente!"
            }
            InitiativeType.AMBUSH_ENEMY -> {
                heroIp = 20f
                heroFirstBackstabBonus = false
                battleBannerText = "Vantagem Inimiga! Grupo de ${formation.size}!"
            }
            InitiativeType.NEUTRAL -> {
                heroIp = 40f
                heroFirstBackstabBonus = false
                battleBannerText = if (formation.size > 1) {
                    "Encontro! ${formation.size} inimigos cercam a clareira!"
                } else {
                    "Encontro! Prepare sua lâmina!"
                }
            }
        }

        // Start camera cleanly inside the open battle clearing so there's zero pop from the maze
        camPos = Vec3(5.8f, 4.2f, 9.6f)
        camLook = Vec3(0f, 1.2f, -0.8f)

        battleVictoryResult = null
        victoryAnimElapsed = 0f
        victoryLandBurstDone = false
        arenaPhaseHint = "Sacando lâmina..."
        battleFlow = BattleFlowState.INTRO
        battleTimer = 0.95f
        phase = GamePhase.BATTLE_INTRO
        emitHudSnapshot()
    }

    private fun triggerEnemyHitStun(
        slot: BattleEnemySlot,
        attackerPos: Vec3,
        durationSec: Float = 0.42f,
        intensity: Float = 1.0f,
        knockSpeed: Float = 3.2f,
        burstColor: Triple<Float, Float, Float> = Triple(1.0f, 0.86f, 0.34f),
        heavy: Boolean = false,
    ) {
        if (slot.isDefeated) return
        slot.hurtMaxTimer = durationSec.coerceAtLeast(0.24f)
        slot.hurtTimer = max(slot.hurtTimer, slot.hurtMaxTimer)
        slot.hurtIntensity = max(if (heavy) 1.35f else 1.0f, intensity)
        slot.hurtSideSign = -slot.hurtSideSign
        slot.runSpeedNorm = 0f
        slot.entity.hitFlash = 1.0f
        if (slot.entity.hp > 0) {
            audioEngine?.playMonsterHurt(slot.entity.archetype)
        }
        if (!slot.isBossPart && knockSpeed > 0f) {
            val kbDir = (slot.entity.pos - attackerPos).let {
                if (it.lengthSq() > 0.01f) Vec3(it.x, 0f, it.z).normalized() else Vec3(0f, 0f, -1f)
            }
            slot.knockbackVel = kbDir * knockSpeed
        }
        // Fighting-game impact VFX: bright white-hot core flash + colored sparks + shockwave ring + dust
        val impactPos = slot.entity.pos + Vec3(0f, if (slot.isBossPart) 1.65f else 1.18f, 0f)
        spawnBurst(impactPos, if (heavy) 24 else 14, burstColor.first, burstColor.second, burstColor.third)
        spawnBurst(impactPos, if (heavy) 12 else 7, 1.0f, 0.98f, 0.90f)
        if (heavy) {
            triggerImpactWave(slot.entity.pos, burstColor.first, burstColor.second, burstColor.third)
            spawnDust(slot.entity.pos + Vec3(0f, 0.08f, 0f), 8, 0.78f, 0.68f, 0.56f)
        }
    }

    private fun rollNextEnemyAction(slot: BattleEnemySlot) {
        val type = slot.entity.archetype
        if (type == MonsterArchetype.STRAW_DUMMY) {
            slot.queuedIsSkill = true
            slot.queuedSkill = RpgCatalog.enemyFullHealSkill
            slot.queuedActionLabel = "Cura Total"
            slot.queuedActSpeed = slot.ipSpeed
            return
        }
        // Normal stage monsters mostly use fast dodgeable physical strikes (skills every 3rd turn);
        // Dryad boss parts alternate strictly between physical strikes AND magic/elemental skills!
        val useSkill = if (slot.isBossPart) (slot.turnToggle % 2 == 1) else (slot.turnToggle % 3 == 2)
        val skillIndex = if (slot.isBossPart) slot.turnToggle / 2 else slot.turnToggle / 3
        slot.turnToggle++
        slot.queuedIsSkill = useSkill
        if (useSkill) {
            val pool = RpgCatalog.enemySkillPool(type, stats.level)
            val chosen = if (pool.isNotEmpty()) pool[skillIndex % pool.size] else null
            slot.queuedSkill = chosen
            slot.queuedActionLabel = chosen?.name ?: "Pulso Elemental"
            slot.queuedActSpeed = CombatHitRules.enemyActSpeedFor(
                isBossPart = slot.isBossPart,
                isSkill = true,
                skill = chosen,
                baseIpSpeed = slot.ipSpeed,
            )
            audioEngine?.playMonsterCast(type)
        } else {
            slot.queuedSkill = null
            slot.queuedActionLabel = when (type) {
                MonsterArchetype.STALKER -> "Mordida Sombria"
                MonsterArchetype.SPECTRAL_WOLF -> "Garras Gélidas"
                MonsterArchetype.BRUTE -> "Porretada"
                MonsterArchetype.WRAITH -> "Corte Sombrio"
                MonsterArchetype.CAVE_CRAWLER -> "Pinça de Cristal"
                MonsterArchetype.STONE_GOLEM -> "Golpe Sísmico"
                MonsterArchetype.ABYSSAL_BAT -> "Mergulho Abissal"
                MonsterArchetype.FROG_AGILE -> "Salto Cortante"
                MonsterArchetype.FROG_MAGIC_RES -> "Pulso Arcano"
                MonsterArchetype.STRAW_DUMMY -> "Cura Total"
                MonsterArchetype.DRYAD_CORE -> "Raízes Vorazes"
                MonsterArchetype.DRYAD_LEFT_ARM -> "Garra Cortante"
                MonsterArchetype.DRYAD_RIGHT_ARM -> "Esmagamento"
            }
            slot.queuedActSpeed = CombatHitRules.enemyActSpeedFor(
                isBossPart = slot.isBossPart,
                isSkill = false,
                skill = null,
                baseIpSpeed = slot.ipSpeed,
            )
        }
    }

    private fun beginLinaRescueBattle() {
        savedExploreHeroPos = cavernMap.linaEventPos ?: heroPos
        savedExploreHeroYaw = PI.toFloat()
        savedExploreCamYaw = PI.toFloat()
        savedExploreCamPos = camPos
        savedExploreCamLook = camLook
        battleMapLeader = null
        isBossBattle = false
        isLinaRescueBattle = true
        linaInBattle = true
        syncLinaStatsWithHero(resetResources = true)
        linaHp = (linaMaxHp * 0.55f).toInt().coerceAtLeast(85) // Lina starts wounded from fighting alone!
        linaSp = linaMaxSp
        linaMp = linaMaxMp
        linaIp = 62f
        linaPendingAction = null
        linaPendingSkill = null
        linaActionTimer = 0f
        linaSlashAnimT = 0f
        linaSlashArcVis = 0f
        linaAttackActive = false
        linaDualWield = false
        linaWeaponThrown = false
        linaBoomerangActive = false
        linaKickLegExtend = 0f
        linaLeftSlashSwing = 0f
        linaCastingMpSpell = false
        linaScissorOrbitMode = 0
        lastVictoryAttacker = PartyActor.HERO
        linaWeaponSummon = 0.05f // Dramatic summon right at the start of the rescue fight!
        linaWeaponFxTimer = 0.75f
        linaWeaponFxMode = 1
        linaScissorSnapDeg = 18f
        activeCommandActor = PartyActor.HERO
        battleInitiative = InitiativeType.NEUTRAL
        battleTurnCount = 1
        battleLastDamageText = ""
        battleCancelFlashText = ""
        battleComboCount = 0
        battleComboDamage = 0
        heroQueuedAction = null
        heroQueuedSkill = null
        heroActiveMove = HeroAnimMove.COMBAT_STANCE
        heroIp = 62f
        heroIpSpeed = 9.8f
        heroHomePos = Vec3(-1.45f, 0f, 3.85f)
        linaHomePos = Vec3(1.55f, 0f, 3.55f)
        heroPos = heroHomePos
        linaPos = linaHomePos
        heroYaw = PI.toFloat()
        linaYaw = PI.toFloat()
        heroPrevYaw = heroYaw
        battleArenaCenter = Vec3.ZERO
        stats = stats.copy(isGuarding = false)
        input.clearTransient()

        battleEnemies.clear()
        val rescueLv = effectiveMonsterLevel(12)
        val hpMult = BattleFormationGenerator.monsterHpMultiplier(rescueLv)
        val formation = listOf(MonsterArchetype.STONE_GOLEM, MonsterArchetype.CAVE_CRAWLER, MonsterArchetype.ABYSSAL_BAT)
        val labels = BattleFormationGenerator.buildDisplayLabels(formation)
        val enemyStarts = BattleFormationGenerator.initialEnemyPositions(formation.size)
        formation.forEachIndexed { idx, arch ->
            val scaledHp = (BattleFormationGenerator.scaleEnemyHp(arch.baseHp, idx == 0, formation.size) * hpMult).toInt().coerceAtLeast(60)
            val entity = MonsterEntity(
                id = -(820 + idx),
                archetype = arch,
                pos = enemyStarts[idx],
                yaw = yawFromDir(heroPos.x - enemyStarts[idx].x, heroPos.z - enemyStarts[idx].z),
                waypoints = emptyList(),
                hp = scaledHp,
                maxHp = scaledHp,
                alive = true,
                alertLevel = 1f,
                level = rescueLv,
            )
            val slot = BattleEnemySlot(
                slotId = idx,
                entity = entity,
                displayName = labels[idx],
                isLeader = idx == 0,
                homePos = enemyStarts[idx],
                ip = (26f + idx * 9f),
                ipSpeed = BattleFormationGenerator.baseIpSpeedFor(arch),
                turnToggle = idx % 2,
            )
            rollNextEnemyAction(slot)
            battleEnemies.add(slot)
        }
        selectedEnemySlotId = 0
        battleBannerText = "Salve Lina! Lute ao lado dela!"
        arenaPhaseHint = "Lina se uniu temporariamente!"
        battleVictoryResult = null
        battleFlow = BattleFlowState.INTRO
        battleTimer = 1.0f
        phase = GamePhase.BATTLE_INTRO
        emitHudSnapshot()
    }

    /**
     * Ensures Lina's identity & stats match design:
     * - 2 levels above Hero
     * - Lower Max HP (~82%) and lower agility (~84%) than Hero
     * - LARGER Max SP (~138%) and Max MP (~155%) than Hero
     * - Starts with 2★ mastery on her SP kit and strong Water & Wind elemental focus!
     */
    private fun syncLinaStatsWithHero(resetResources: Boolean = false) {
        if (linaSpProgress.isEmpty()) {
            RpgCatalog.linaSkills.forEach { linaSpProgress[it.id] = 2.0f }
        }
        if (linaElementMastery.isEmpty()) {
            linaElementMastery[ElementType.WATER] = 2.6f
            linaElementMastery[ElementType.WIND] = 2.6f
            linaElementMastery[ElementType.FIRE] = 0.35f
            linaElementMastery[ElementType.EARTH] = 0.35f
            linaMpDirectProgress["mp1_water"] = 0.9f
            linaMpDirectProgress["mp1_wind"] = 0.9f
            linaMpDirectProgress["mp2_snow"] = 0.8f
            linaMpDirectProgress["mp2_cyclone"] = 0.8f
        }
        val oldMaxHp = linaMaxHp
        val oldMaxSp = linaMaxSp
        val oldMaxMp = linaMaxMp
        linaLevel = (stats.level + 2).coerceAtMost(RpgCatalog.MAX_HERO_LEVEL)
        linaMaxHp = (stats.maxHp * 0.82f).toInt().coerceAtLeast(110)
        linaMaxSp = (stats.maxFury * 1.38f).toInt().coerceAtLeast(140)
        linaMaxMp = (stats.maxMp * 1.55f).toInt().coerceAtLeast(95)
        val baseHeroSpd = if (heroIpSpeed > 1f) heroIpSpeed else 9.8f
        linaIpSpeed = (baseHeroSpd * 0.85f).coerceIn(7.2f, 9.8f)
        if (resetResources) {
            linaHp = linaMaxHp
            linaSp = linaMaxSp
            linaMp = linaMaxMp
        } else {
            if (linaMaxHp > oldMaxHp) linaHp += (linaMaxHp - oldMaxHp)
            if (linaMaxSp > oldMaxSp) linaSp += (linaMaxSp - oldMaxSp)
            if (linaMaxMp > oldMaxMp) linaMp += (linaMaxMp - oldMaxMp)
            linaHp = linaHp.coerceIn(0, linaMaxHp)
            linaSp = linaSp.coerceIn(0, linaMaxSp)
            linaMp = linaMp.coerceIn(0, linaMaxMp)
        }
    }

    private fun linaStatsSnapshot(): PlayerStats = PlayerStats(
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

    private fun recordLinaSkillUsage(skill: SkillDef) {
        if (skill.resource == SkillResource.SP) {
            val prev = linaSpProgress[skill.id] ?: 0f
            linaSpProgress[skill.id] = (prev + 0.18f).coerceAtMost(RpgCatalog.MAX_STARS.toFloat())
        } else {
            val gain = if (skill.grade == 1) 0.16f else 0.12f
            skill.elements.forEach { el ->
                val prev = linaElementMastery[el] ?: 0f
                linaElementMastery[el] = (prev + gain).coerceAtMost(RpgCatalog.MAX_STARS.toFloat())
            }
            val directPrev = linaMpDirectProgress[skill.id] ?: 0f
            linaMpDirectProgress[skill.id] = (directPrev + 0.22f).coerceAtMost(1.5f)
        }
    }

    private fun performLinaAttack(action: BattleAction?, skill: SkillDef?, target: BattleEnemySlot) {
        if (linaAttackActive || linaActMode != ActorActMode.NONE || linaHp <= 0) return
        if (skill != null && !debugInfiniteMpSp) {
            if (skill.resource == SkillResource.SP) linaSp = (linaSp - skill.cost).coerceAtLeast(0)
            else linaMp = (linaMp - skill.cost).coerceAtLeast(0)
        }
        if (skill == null) linaSp = (linaSp + 14).coerceAtMost(linaMaxSp)
        if (skill != null) recordLinaSkillUsage(skill)
        linaAttackActive = true
        linaAttackElapsed = 0f
        linaAttackHitsDone = 0
        linaAttackImpactDone = false
        linaAfterimageAccum = 0f
        linaStepDustAccum = 0f
        linaAttackOriginPos = linaPos
        linaAttackSkill = skill
        linaAttackAction = action
        linaAttackTargetSlot = target
        linaWeaponSummon = 1f
        linaWeaponThrown = false
        linaBoomerangActive = false
        linaDualWield = false
        linaKickLegExtend = 0f
        linaDoubleKickExtend = 0f
        linaBackflipInitialized = false
        linaLeftSlashSwing = 0f
        linaCastingMpSpell = false
        linaScissorOrbitMode = 0
        linaIp = 0f
        linaPendingAction = null
        linaPendingSkill = null
        deferredLinaHits.clear()

        // Pick a fresh Grandia II tactical flanking spot to retreat to after the attack!
        val enemyPositions = livingEnemySlots().map { it.entity.pos } + listOf(heroPos)
        val retreatAngle = normalizeAngle(skirmishAngle + (if (battleTurnCount % 2 == 0) 0.62f else -0.48f))
        linaRetreatDestPos = BattleFormationGenerator.pickBattleArenaSpot(
            opponentPositions = enemyPositions,
            preferredAngleRad = retreatAngle,
            desiredRadius = 3.95f,
            entityRadius = 0.56f,
        )

        val standOff = target.entity.archetype.hitRadius + 1.15f
        val toLina = (linaPos - target.entity.pos).let {
            val d = hypot(it.x.toDouble(), it.z.toDouble()).toFloat()
            if (d > 0.05f) Vec3(it.x / d, 0f, it.z / d) else Vec3(0.6f, 0f, 0.8f)
        }
        linaAttackTargetPos = BattleFormationGenerator.clampToBattleArena(target.entity.pos + toLina * standOff, 0.55f)

        // Determine move, deliberate readable duration, orbiting scissor mode & high-level-only MvC Cut-In!
        when {
            skill?.id == "lina_1" -> {
                // SP 1 — Bumerangue Áureo: throws spinning Giant Scissor Blade at 1 target!
                linaActiveMove = LinaAnimMove.SP_BUMERANGUE
                linaAttackDuration = 2.45f
                linaAttackTargetPos = linaPos
                linaActMode = ActorActMode.STRIKE
                linaBoomerangPos = linaPos + Vec3(0f, 1.15f, 0f)
            }
            skill?.id == "lina_2" -> {
                // SP 2 — Corte Capoeira: dual slashes -> bênção kick -> semi-open impale -> backflip! (No MvC cut-in: starting skill)
                linaActiveMove = LinaAnimMove.SP_CORTE_CAPOEIRA
                linaAttackDuration = 3.35f
                linaActMode = ActorActMode.RUN_TO_TARGET
                linaDualWield = true
            }
            skill?.id == "lina_3" -> {
                // SP 3 — Grito Rubro: team-wide ATK buff with orbiting flickering scissor!
                linaActiveMove = LinaAnimMove.SP_GRITO_RUBRO
                linaScissorOrbitMode = 2
                linaAttackDuration = 1.95f
                linaAttackTargetPos = linaPos
                linaActMode = ActorActMode.STRIKE
            }
            skill?.id == "lina_4" -> {
                // SP 4 — Sopro Vital: team-wide 20% Max HP heal with orbiting flickering scissor!
                linaActiveMove = LinaAnimMove.SP_SOPRO_VITAL
                linaScissorOrbitMode = 2
                linaAttackDuration = 2.05f
                linaAttackTargetPos = linaPos
                linaActMode = ActorActMode.STRIKE
            }
            skill?.id == "lina_5" -> {
                // SP 5 — Lâmina Maremoto (AoE): flickering SP orbit charge -> triple golden-aqua crescent waves!
                linaActiveMove = LinaAnimMove.SP_GRITO_RUBRO
                linaScissorOrbitMode = 2
                linaAttackDuration = 2.60f
                linaAttackTargetPos = linaPos
                linaActMode = ActorActMode.STRIKE
            }
            skill?.id == "lina_6" -> {
                // SP 6 — Vendaval Gêmeo: 3 phantom clones + furious 6-hit dual-blade wind cyclone!
                linaActiveMove = LinaAnimMove.SP_CORTE_CAPOEIRA
                linaAttackDuration = 2.95f
                linaActMode = ActorActMode.RUN_TO_TARGET
                linaDualWield = true
            }
            skill?.id == "lina_7" -> {
                // SP 7 — Juízo das Tesouras (ULTIMATE Lv.24 AoE with MvC Super Cut-In!)
                linaActiveMove = LinaAnimMove.SP_SOPRO_VITAL
                linaScissorOrbitMode = 2
                linaAttackDuration = 3.45f
                linaAttackTargetPos = linaPos
                linaActMode = ActorActMode.STRIKE
                triggerSuperCutIn(
                    name = skill.name,
                    subtitle = "TÉCNICA SUPREMA • LINA NV.24",
                    accentHex = 0xFFFF2E4CL,
                    secondaryHex = 0xFF72EFDDL,
                    duration = 1.24f,
                    isUltimate = true,
                    isLina = true,
                )
            }
            skill != null && skill.resource == SkillResource.MP -> {
                // Standard MP1 / MP2 / MP3 spell cast: Lina releases scissor to orbit smoothly reinforcing the magic circle!
                linaActiveMove = LinaAnimMove.MP_CAST_SPELL
                linaCastingMpSpell = true
                linaScissorOrbitMode = 1
                linaAttackTargetPos = linaPos
                linaActMode = ActorActMode.STRIKE
                activeSpellSkill = skill
                activeSpellAnimT = 0f
                activeSpellBurstTime = 0f
                activeSpellStartPos = linaPos
                activeSpellTargetPos = if (RpgCatalog.isSelfSkill(skill)) linaPos else target.entity.pos
                linaAttackDuration = if (skill.grade >= 3) 3.05f else 2.45f
                if (skill.grade >= 3) {
                    val primaryHex = skill.elements.firstOrNull()?.colorHex ?: 0xFF4CC9F0L
                    val secHex = skill.elements.getOrNull(1)?.colorHex ?: 0xFFFFD54FL
                    triggerSuperCutIn(
                        name = skill.name,
                        subtitle = "MAGIA SUPREMA • LINA MP3",
                        accentHex = primaryHex,
                        secondaryHex = secHex,
                        duration = 1.18f,
                        isUltimate = true,
                        isMagic = true,
                        isLina = true,
                    )
                }
            }
            action == BattleAction.CRITICAL -> {
                // Critical: run to target, open scissors WIDE, slam shut with heavy impact!
                linaActiveMove = LinaAnimMove.CRIT_SCISSOR_GUILLOTINE
                linaAttackDuration = 1.85f
                linaActMode = ActorActMode.RUN_TO_TARGET
            }
            else -> {
                // Normal Combo: split scissor into 2 hands -> deliberate 4-hit alternating combo!
                linaActiveMove = LinaAnimMove.COMBO_DUAL_4HIT
                linaAttackDuration = 2.08f
                linaDualWield = true
                linaActMode = ActorActMode.RUN_TO_TARGET
            }
        }
        linaActionTimer = linaAttackDuration
        battleBannerText = "Lina: ${skill?.name ?: action?.displayName ?: "Ataque"}!"
        arenaPhaseHint = skill?.name ?: "Lina avança!"
        activeCommandActor = PartyActor.HERO
        battleFlow = BattleFlowState.RUNNING_IP
        val linaIntense = skill != null || action == BattleAction.CRITICAL
        if (skill?.resource != SkillResource.MP) {
            audioEngine?.playActorAttackVoice(PartyActor.LINA, intense = linaIntense)
        }
        when {
            skill?.id == "lina_1" -> audioEngine?.playSkillSfx("lina_1", null, 1)
            skill?.id == "lina_3" -> audioEngine?.playSkillSfx("lina_3", null, 1)
            skill?.id == "lina_4" -> audioEngine?.playSkillSfx("lina_4", null, 1)
            skill != null && skill.resource == SkillResource.MP -> audioEngine?.playCastStart(isSp = false, isHeal = skill.buffType == BuffType.HEAL)
            else -> audioEngine?.playActorWeaponSwing(PartyActor.LINA, heavy = linaIntense)
        }
        if (skill?.buffType != null) {
            onPartyNonAttackActionAgainstDummy()
        }
        emitHudSnapshot()
    }

    private fun triggerLinaDodgeVisual(fromAttackerPos: Vec3) {
        val oldPos = linaPos
        val oldYawDeg = Math.toDegrees(linaYaw.toDouble()).toFloat()
        val (newPos, chosenSign) = pickDodgeDestination(
            oldPos = oldPos,
            fromAttackerPos = fromAttackerPos,
            lateralDist = 3.10f,
            entityRadius = 0.56f,
            preferredSign = linaDodgeSideSign,
        )
        linaDodgeSideSign = -chosenSign
        linaDodgeLeanSign = chosenSign

        val dashYaw = yawFromDir(newPos.x - oldPos.x, newPos.z - oldPos.z)
        val dashYawDeg = Math.toDegrees(dashYaw.toDouble()).toFloat()
        val attackerYaw = yawFromDir(fromAttackerPos.x - newPos.x, fromAttackerPos.z - newPos.z)

        // 5 Akuma / Ultra Instinct crimson-gold shadow afterimages trailing Lina's sideways evade!
        val trailSteps = floatArrayOf(0f, 0.22f, 0.44f, 0.66f, 0.86f)
        val trailLives = floatArrayOf(0.72f, 0.60f, 0.50f, 0.40f, 0.32f)
        val trailColors = arrayOf(
            Triple(1.0f, 0.22f, 0.36f),
            Triple(1.0f, 0.55f, 0.26f),
            Triple(1.0f, 0.86f, 0.38f),
            Triple(1.0f, 0.94f, 0.68f),
            Triple(1.0f, 0.32f, 0.48f),
        )
        for (i in trailSteps.indices) {
            val t = trailSteps[i]
            val p = Vec3(lerp(oldPos.x, newPos.x, t), lerp(oldPos.y, newPos.y, t), lerp(oldPos.z, newPos.z, t))
            val c = trailColors[i]
            linaAfterimages.add(LinaAfterimage(p, if (i == 0) oldYawDeg else dashYawDeg, c.first, c.second, c.third, trailLives[i], trailLives[i]))
        }

        linaDodgeFromPos = oldPos
        linaDodgeToPos = newPos
        linaDodgeDashYaw = dashYaw
        linaDodgeAttackerYaw = attackerYaw
        linaPos = newPos
        linaHomePos = newPos
        linaYaw = dashYaw
        linaDodgeOffset = oldPos - newPos
        linaDodgeTimer = ULTRA_DODGE_DURATION

        triggerImpactWave(oldPos, 1.0f, 0.32f, 0.46f)
        spawnRisingAuraSparks(oldPos, 1.0f, 0.72f, 0.28f, count = 12, radius = 0.66f)
        spawnRisingAuraSparks(newPos, 1.0f, 0.90f, 0.46f, count = 14, radius = 0.74f)
        spawnDust(oldPos + Vec3(0f, 0.08f, 0f), 10, 0.86f, 0.72f, 0.68f)
        spawnBurst(newPos + Vec3(0f, 1.05f, 0f), 12, 1.0f, 0.82f, 0.34f)
        audioEngine?.playSwordSwing(heavy = false)
    }

    private fun recordLinaVisualHit(foe: BattleEnemySlot, hitDmg: Int, deferDamage: Boolean, skill: SkillDef?, action: BattleAction?) {
        val isHeavy = skill != null || action == BattleAction.CRITICAL
        triggerEnemyHitStun(
            slot = foe,
            attackerPos = linaPos,
            durationSec = if (isHeavy) 0.50f else 0.42f,
            intensity = if (isHeavy) 1.30f else 1.0f,
            knockSpeed = if (skill != null) 3.8f else 2.4f,
            burstColor = if (isHeavy) Triple(1.0f, 0.34f, 0.42f) else Triple(1.0f, 0.84f, 0.32f),
            heavy = isHeavy,
        )
        audioEngine?.playSwordHit(isHeavy)
        battleComboCount++
        battleComboDamage += hitDmg
        if (deferDamage) {
            val pending = deferredLinaHits.getOrPut(foe.slotId) { DeferredLinaHit() }
            pending.totalDmg += hitDmg
            if (skill?.canCancel == true) pending.didCancel = true
            pending.waitDelay = max(pending.waitDelay, skill?.waitDelay ?: 0f)
        } else {
            applyLinaHitToEnemy(foe, hitDmg, canCancel = (action == BattleAction.CRITICAL), waitDelay = 6f)
        }
    }

    private fun applyLinaHitToEnemy(foe: BattleEnemySlot, dmg: Int, canCancel: Boolean, waitDelay: Float) {
        if (foe.isDefeated) return
        val isDummy = foe.entity.archetype == MonsterArchetype.STRAW_DUMMY
        val safeDmg = dmg.coerceAtLeast(10)
        foe.entity.hp = (foe.entity.hp - safeDmg).coerceAtLeast(0)
        foe.entity.hitFlash = 1.0f
        foe.hurtTimer = max(foe.hurtTimer, 0.38f)
        foe.hurtMaxTimer = max(foe.hurtMaxTimer, 0.38f)
        if (!isDummy && canCancel && foe.isChargingAct) {
            foe.ip = 10f
            foe.queuedSkill = null
            foe.queuedIsSkill = false
            battleCancelFlashText = "CANCEL!"
            cancelFlashTimer = 1.35f
            battleBannerText = "Lina: CANCEL! em ${foe.displayName}!"
            audioEngine?.playCancelHit()
        } else if (!isDummy && waitDelay > 0f) {
            foe.ip = (foe.ip - waitDelay).coerceAtLeast(0f)
        }
        if (isDummy) {
            onDummyDamagedByParty(foe)
        } else if (foe.entity.hp <= 0) {
            foe.deathTimer = 0.78f
            foe.entity.alive = false
            audioEngine?.playMonsterDie(foe.entity.archetype, isBoss = foe.isBossCore)
            spawnBurst(foe.entity.pos + Vec3(0f, 1.2f, 0f), 28, 1.0f, 0.76f, 0.24f)
            spawnDust(foe.entity.pos + Vec3(0f, 0.1f, 0f), 14, 0.85f, 0.62f, 0.42f)
            if (livingEnemySlots().isEmpty()) {
                lastVictoryAttacker = PartyActor.LINA
            }
        }
        battleLastDamageText = "-$safeDmg"
        battleLastDamageToEnemy = true
    }

    private fun flushDeferredLinaHits() {
        if (deferredLinaHits.isEmpty()) return
        var lastDmg = 0
        for ((slotId, pending) in deferredLinaHits) {
            val foe = battleEnemies.firstOrNull { it.slotId == slotId && !it.isDefeated } ?: continue
            applyLinaHitToEnemy(foe, pending.totalDmg, canCancel = pending.didCancel, waitDelay = pending.waitDelay)
            lastDmg = pending.totalDmg
            triggerImpactWave(foe.entity.pos, 1.0f, 0.84f, 0.30f)
        }
        deferredLinaHits.clear()
        if (lastDmg > 0) {
            battleLastDamageText = "-$lastDmg"
            battleLastDamageToEnemy = true
            screenShake = max(screenShake, 0.68f)
        }
        if (livingEnemySlots().isEmpty()) {
            pendingVictoryTransition = true
            victoryDelayTimer = 0.92f
        }
        emitHudSnapshot()
    }

    private fun resolveLinaAttackImpact(hitFraction: Float = 1f) {
        val target = linaAttackTargetSlot ?: return
        val skill = linaAttackSkill
        val action = linaAttackAction
        val dmgMult = when {
            skill != null -> skill.powerMult
            action == BattleAction.CRITICAL -> 1.52f
            else -> 1.18f
        }
        val baseAtk = 30 + linaLevel * 4 + (if (linaAtkBuffTurns > 0) 14 else 0)
        val rawTotal = (baseAtk * dmgMult * (if (target.actMode == ActorActMode.MISS_STUN) 1.3f else 1f)).toInt().coerceAtLeast(18)
        val isArea = skill != null && RpgCatalog.isAreaSkill(skill)
        val targets = if (isArea) livingEnemySlots() else listOf(target)
        val deferDamage = skill != null
        targets.forEach { foe ->
            val defRed = BattleFormationGenerator.monsterDefForLevel(foe.entity.archetype.baseDef, foe.entity.level)
            val isMpMagicRes = skill?.resource == SkillResource.MP && foe.entity.archetype == MonsterArchetype.FROG_MAGIC_RES
            val magicResMult = if (isMpMagicRes) 0.26f else 1.0f
            if (isMpMagicRes) {
                battleCancelFlashText = "RES. MÁGICA!"
                cancelFlashTimer = 1.15f
            }
            val dmg = (rawTotal * hitFraction * (1f - defRed * 0.55f) * magicResMult).toInt().coerceAtLeast(4)
            recordLinaVisualHit(foe, dmg, deferDamage = deferDamage, skill = skill, action = action)
        }
        linaSlashArcVis = 1.0f
        val heavyLina = action == BattleAction.CRITICAL || skill?.id == "lina_2" || skill?.id == "lina_4" || skill?.id == "lina_7"
        val isUltLina = skill?.id == "lina_4" || skill?.id == "lina_7"
        hitStopTimer = max(hitStopTimer, if (isUltLina) 0.145f else if (heavyLina) 0.115f else if (skill != null) 0.088f else 0.068f)
        val yDeg = Math.toDegrees(linaYaw.toDouble()).toFloat()
        val isGoldEcho = hitFraction >= 0.30f || isUltLina
        linaAfterimages.add(LinaAfterimage(linaPos, yDeg, 1.0f, if (isGoldEcho) 0.84f else 0.22f, if (isGoldEcho) 0.30f else 0.36f, 0.44f, 0.44f))
        triggerImpactWave(target.entity.pos, 1.0f, if (skill?.id == "lina_4" || skill?.id == "lina_5") 0.88f else 0.82f, 0.32f)
        screenShake = max(screenShake, if (isUltLina) 1.08f else if (heavyLina) 0.84f else if (skill != null) 0.68f else 0.46f)
        if (!deferDamage && livingEnemySlots().isEmpty()) {
            pendingVictoryTransition = true
            victoryDelayTimer = 0.85f
        }
        emitHudSnapshot()
    }

    private fun updateLinaCombatAnimation(dt: Float, focusTarget: BattleEnemySlot?) {
        linaHitFlash = (linaHitFlash - dt * 4f).coerceAtLeast(0f)
        linaWeaponFxTimer = (linaWeaponFxTimer - dt).coerceAtLeast(0f)
        linaSlashArcVis = (linaSlashArcVis - dt * 2.4f).coerceAtLeast(0f)
        if (linaKnockbackVel.lengthSq() > 0.001f) {
            linaPos = BattleFormationGenerator.clampToBattleArena(linaPos + linaKnockbackVel * dt, 0.55f)
            linaKnockbackVel = dampVec(linaKnockbackVel, Vec3.ZERO, 8.5f, dt)
        }

        // Ultra Instinct sideways shadow-dodge decay (matches Hero exactly!)
        if (linaDodgeTimer > 0f) {
            linaDodgeTimer = (linaDodgeTimer - dt).coerceAtLeast(0f)
            val p = 1f - (linaDodgeTimer / ULTRA_DODGE_DURATION).coerceIn(0f, 1f)
            val eased = 1f - (1f - p) * (1f - p) * (1f - p)
            linaDodgeOffset = (linaDodgeFromPos - linaDodgeToPos) * (1f - eased)
            linaYaw = if (p < 0.55f) {
                lerpAngle(linaYaw, linaDodgeDashYaw, 1f - exp(-22f * dt))
            } else {
                lerpAngle(linaYaw, linaDodgeAttackerYaw, 1f - exp(-14f * dt))
            }
            if (linaDodgeTimer <= 0f) {
                linaDodgeOffset = Vec3.ZERO
                linaYaw = linaDodgeAttackerYaw
            }
        } else {
            linaDodgeOffset = dampVec(linaDodgeOffset, Vec3.ZERO, 16f, dt)
        }

        if (!linaAttackActive) {
            linaSlashAnimT = 0f
            linaJumpY = damp(linaJumpY, 0f, 12f, dt)
            linaSpinYDeg = damp(linaSpinYDeg, 0f, 12f, dt)
            linaFlipXDeg = damp(linaFlipXDeg, 0f, 12f, dt)
            linaDoubleKickExtend = damp(linaDoubleKickExtend, 0f, 14f, dt)
            linaBackflipInitialized = false
            linaScissorSnapDeg = lerp(linaScissorSnapDeg, 27f, 6f * dt)
            linaScissorOrbitMode = 0
            linaActiveMove = when {
                linaHp <= 0 -> LinaAnimMove.KO
                linaHurtTimer > 0f -> LinaAnimMove.HURT
                linaDodgeTimer > 0f -> LinaAnimMove.DODGE_DASH
                battleFlow == BattleFlowState.OUTCOME_WIN -> LinaAnimMove.VICTORY_TWIRL
                linaDefBuffTurns > 0 -> LinaAnimMove.GUARD
                else -> LinaAnimMove.COMBAT_STANCE
            }
            if (battleFlow == BattleFlowState.OUTCOME_WIN) {
                val didLevelUp = battleVictoryResult?.leveledUp == true
                if (didLevelUp && victoryAnimElapsed < 1.28f) {
                    // Unified 360° backflip somersault matching Kael's exact curve!
                    val t = (victoryAnimElapsed / 1.28f).coerceIn(0f, 1f)
                    val f = ((t - 0.22f) / 0.52f).coerceIn(0f, 1f)
                    val ease = f * f * (3f - 2f * f)
                    linaFlipXDeg = -360f * ease
                    linaJumpY = sin(f * PI.toFloat()) * 1.48f
                    linaVictoryScissorTossY = 0f
                    linaVictoryKissProgress = 0f
                    if (!linaVictoryLandBurstDone && t >= 0.74f) {
                        linaVictoryLandBurstDone = true
                        triggerImpactWave(linaPos, 1.0f, 0.85f, 0.30f)
                        spawnBurst(linaPos + Vec3(0f, 0.9f, 0f), 26, 1.0f, 0.84f, 0.30f)
                    }
                } else {
                    linaFlipXDeg = 0f
                    linaJumpY = damp(linaJumpY, 0f, 12f, dt)
                    val postT = if (didLevelUp) (victoryAnimElapsed - 1.28f).coerceAtLeast(0f) else victoryAnimElapsed
                    if (postT < 0.76f) {
                        // Phase 1: Toss Giant Scissor Blade high spinning into the air & dissolve in golden sparks!
                        val tossNorm = (postT / 0.76f).coerceIn(0f, 1f)
                        linaVictoryScissorTossY = sin(tossNorm * PI.toFloat() * 0.72f) * 2.55f
                        linaVictoryScissorSpin = postT * 920f
                        linaVictoryKissProgress = 0f
                        if (!linaVictoryTossDissolveDone && tossNorm >= 0.68f) {
                            linaVictoryTossDissolveDone = true
                            val dissPos = linaPos + Vec3(0f, 2.85f, 0.25f)
                            spawnBurst(dissPos, 32, 1.0f, 0.86f, 0.32f)
                            spawnRisingAuraSparks(dissPos, 1.0f, 0.45f, 0.70f, 16, 0.65f)
                            linaWeaponSummon = 0f
                        }
                    } else {
                        // Phase 2: Cute steady victory pose blowing repeating kisses with rising 3D hearts!
                        linaWeaponSummon = 0f
                        linaVictoryScissorTossY = 0f
                        val kissElapsed = (postT - 0.76f).coerceAtLeast(0f)
                        val cycleDur = 2.15f
                        val cycleIdx = (kissElapsed / cycleDur).toInt()
                        val kissT = (kissElapsed % cycleDur) / cycleDur
                        linaVictoryKissProgress = kissT
                        if (cycleIdx >= linaKissCycleCount && kissT >= 0.38f) {
                            linaKissCycleCount = cycleIdx + 1
                            linaVictoryKissSparkDone = true
                            val fwd = dirFromYaw(linaYaw)
                            val right = Vec3(fwd.z, 0f, -fwd.x)
                            val mouthPos = linaPos + fwd * 0.36f + Vec3(0f, 1.48f, 0f)
                            for (k in 0 until 4) {
                                val lateral = (k - 1.5f) * 0.14f + (Random.nextFloat() - 0.5f) * 0.08f
                                val base = mouthPos + fwd * (0.14f + k * 0.08f) + right * lateral + Vec3(0f, k * 0.06f, 0f)
                                val isRose = k % 2 == 0
                                linaVictoryHearts.add(
                                    FloatingHeart(
                                        pos = base,
                                        baseX = base.x,
                                        baseZ = base.z,
                                        life = 1.65f + k * 0.18f,
                                        maxLife = 1.65f + k * 0.18f,
                                        scale = 0.46f + (k % 3) * 0.13f,
                                        phase = k * 1.35f + Random.nextFloat() * 1.2f,
                                        riseSpeed = 0.72f + (k % 2) * 0.20f,
                                        r = 1.0f,
                                        g = if (isRose) 0.28f else 0.56f,
                                        b = if (isRose) 0.52f else 0.78f,
                                    )
                                )
                            }
                        }
                    }
                }
            }
            val dHome = (linaHomePos - linaPos).length()
            if (dHome > 0.14f && linaDodgeTimer <= 0f) {
                linaPos = dampVec(linaPos, linaHomePos, 7.5f, dt)
                linaMoveSpeedNorm = damp(linaMoveSpeedNorm, (dHome * 0.85f).coerceIn(0f, 0.90f), 10f, dt)
                linaWalkPhase += dt * 11f
                if (linaActiveMove == LinaAnimMove.COMBAT_STANCE) linaActiveMove = LinaAnimMove.IDLE_OR_RUN
            } else {
                linaMoveSpeedNorm = damp(linaMoveSpeedNorm, 0f, 10f, dt)
            }
            if (linaDodgeTimer <= 0f) {
                focusTarget?.let {
                    linaYaw = lerpAngle(linaYaw, yawFromDir(it.entity.pos.x - linaPos.x, it.entity.pos.z - linaPos.z), 1f - exp(-9f * dt))
                }
            }
            return
        }

        // === FULL GRANDIA II MULTI-STAGE CHOREOGRAPHY FOR LINA ===
        val target = linaAttackTargetSlot?.takeIf { !it.isDefeated } ?: focusTarget
        if (target != null && target.slotId != linaAttackTargetSlot?.slotId) {
            linaAttackTargetSlot = target
            val standOff = target.entity.archetype.hitRadius + 1.15f
            val toLina = (linaPos - target.entity.pos).let {
                val d = hypot(it.x.toDouble(), it.z.toDouble()).toFloat()
                if (d > 0.05f) Vec3(it.x / d, 0f, it.z / d) else Vec3(0.6f, 0f, 0.8f)
            }
            linaAttackTargetPos = BattleFormationGenerator.clampToBattleArena(target.entity.pos + toLina * standOff, 0.55f)
        }
        val skillId = linaAttackSkill?.id
        val isLinaMeleeMove = !linaCastingMpSpell &&
            skillId != "lina_1" && skillId != "lina_3" && skillId != "lina_4" &&
            skillId != "lina_5" && skillId != "lina_7"

        when (linaActMode) {
            ActorActMode.RUN_TO_TARGET -> {
                val isCapoeira = skillId == "lina_2" || skillId == "lina_6"
                val isCrit = linaAttackAction == BattleAction.CRITICAL
                val runSpeed = when {
                    skillId == "lina_6" -> 5.7f
                    isCapoeira -> 5.4f
                    isCrit -> 5.0f
                    else -> 4.6f
                }
                if (target != null) {
                    val standOff = target.entity.archetype.hitRadius + 1.15f
                    val toLina = (linaPos - target.entity.pos).let {
                        val d = hypot(it.x.toDouble(), it.z.toDouble()).toFloat()
                        if (d > 0.05f) Vec3(it.x / d, 0f, it.z / d) else Vec3(0.6f, 0f, 0.8f)
                    }
                    linaAttackTargetPos = BattleFormationGenerator.clampToBattleArena(target.entity.pos + toLina * standOff, 0.55f)
                }
                val tPos = linaAttackTargetPos
                val dx = tPos.x - linaPos.x
                val dz = tPos.z - linaPos.z
                val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat()
                linaMoveSpeedNorm = 1.0f
                linaWalkPhase += dt * (if (isCapoeira) 11.4f else 10.2f)
                linaScissorSnapDeg = lerp(linaScissorSnapDeg, if (isCrit) 38f else 24f, 6f * dt)
                if (dist > 0.10f) {
                    val step = minOf(dist, runSpeed * dt)
                    linaPos = Vec3(linaPos.x + (dx / dist) * step, 0f, linaPos.z + (dz / dist) * step)
                    linaYaw = lerpAngle(linaYaw, yawFromDir(dx, dz), 1f - exp(-14f * dt))
                }
                // Authentic running footstep dust puffs!
                linaStepDustAccum += dt
                if (linaStepDustAccum >= 0.20f) {
                    linaStepDustAccum = 0f
                    spawnDust(linaPos + Vec3(0f, 0.06f, 0f), 3, 0.72f, 0.66f, 0.56f)
                }
                // Shadow afterimages ("vultos") ONLY for high-speed special dash skills — never normal combat runs!
                if (linaAttackSkill != null) {
                    linaAfterimageAccum += dt
                    val afterimageStep = if (isCapoeira) 0.056f else 0.068f
                    if (linaAfterimageAccum >= afterimageStep) {
                        linaAfterimageAccum = 0f
                        val useGold = (skillId == "lina_6") || !isCapoeira
                        linaAfterimages.add(
                            LinaAfterimage(
                                linaPos, Math.toDegrees(linaYaw.toDouble()).toFloat(),
                                1.0f,
                                if (useGold) 0.84f else 0.24f,
                                if (useGold) 0.32f else 0.36f,
                                0.38f, 0.38f,
                            )
                        )
                    }
                }
                if (dist <= 0.24f) {
                    linaPos = tPos
                    linaMoveSpeedNorm = 0f
                    linaActMode = ActorActMode.STRIKE
                    linaAttackElapsed = 0f
                    linaAttackHitsDone = 0
                    target?.let {
                        linaYaw = yawFromDir(it.entity.pos.x - linaPos.x, it.entity.pos.z - linaPos.z)
                    }
                    if (isCapoeira) {
                        target?.let {
                            linaCloneFlashPos = it.entity.pos
                            linaCloneFlashTimer = if (skillId == "lina_6") 0.95f else 0.65f
                            linaCloneFlashAngleOffset = 0f
                        }
                    }
                }
            }

            ActorActMode.STRIKE -> {
                val preStrikeDur = when {
                    skillId == "lina_1" -> 2.25f
                    skillId == "lina_2" -> 3.25f
                    skillId == "lina_3" -> 1.75f
                    skillId == "lina_4" -> 1.85f
                    skillId == "lina_5" -> 2.35f
                    skillId == "lina_6" -> 2.60f
                    skillId == "lina_7" -> 3.10f
                    linaCastingMpSpell -> if ((linaAttackSkill?.grade ?: 1) >= 3) 2.85f else 2.25f
                    linaAttackAction == BattleAction.CRITICAL -> 1.62f
                    else -> 1.88f // Deliberate readable 4-hit dual-wield normal combo!
                }
                val preU = (linaAttackElapsed / preStrikeDur).coerceIn(0f, 1f)
                val inBackflipExit = (skillId == "lina_2" && preU >= 0.68f) || (skillId == "lina_6" && preU >= 0.78f)
                if (isLinaMeleeMove && !inBackflipExit && target != null &&
                    CombatHitRules.needsCloseDistanceForMelee(linaPos, target.entity.pos, target.entity.archetype.hitRadius, extraMargin = 1.65f)
                ) {
                    // Close the distance to the new living target before executing remaining melee hits!
                    val standOff = target.entity.archetype.hitRadius + 1.15f
                    val toLina = (linaPos - target.entity.pos).let {
                        val d = hypot(it.x.toDouble(), it.z.toDouble()).toFloat()
                        if (d > 0.05f) Vec3(it.x / d, 0f, it.z / d) else Vec3(0.6f, 0f, 0.8f)
                    }
                    val closeSpot = BattleFormationGenerator.clampToBattleArena(target.entity.pos + toLina * standOff, 0.55f)
                    linaAttackTargetPos = closeSpot
                    val cdx = closeSpot.x - linaPos.x
                    val cdz = closeSpot.z - linaPos.z
                    val cDist = hypot(cdx.toDouble(), cdz.toDouble()).toFloat()
                    if (cDist > 0.14f) {
                        val step = minOf(cDist, 7.6f * dt)
                        linaPos = Vec3(linaPos.x + (cdx / cDist) * step, 0f, linaPos.z + (cdz / cDist) * step)
                        linaYaw = lerpAngle(linaYaw, yawFromDir(cdx, cdz), 1f - exp(-16f * dt))
                        linaMoveSpeedNorm = 1.0f
                        linaWalkPhase += dt * 13.5f
                        linaJumpY = damp(linaJumpY, 0f, 14f, dt)
                        linaKickLegExtend = damp(linaKickLegExtend, 0f, 16f, dt)
                        linaDoubleKickExtend = damp(linaDoubleKickExtend, 0f, 16f, dt)
                        return
                    }
                }
                linaAttackElapsed += dt
                val strikeDur = preStrikeDur
                val u = (linaAttackElapsed / strikeDur).coerceIn(0f, 1f)
                linaSlashAnimT = u
                linaMoveSpeedNorm = 0f
                if (linaScissorOrbitMode > 0) {
                    linaScissorOrbitAngleDeg = (linaScissorOrbitAngleDeg + dt * (if (linaScissorOrbitMode == 1) 76f else 102f)) % 360f
                }
                if (linaCastingMpSpell) {
                    activeSpellAnimT = u
                }
                target?.let {
                    if (skillId != "lina_3" && skillId != "lina_4") {
                        linaYaw = yawFromDir(it.entity.pos.x - linaPos.x, it.entity.pos.z - linaPos.z)
                    }
                }

                when {
                    skillId == "lina_1" -> {
                        // SP 1 — Bumerangue Áureo: spins & throws Giant Scissor Blade in curved boomerang path to 1 target!
                        val tWorld = (target?.entity?.pos ?: linaPos + dirFromYaw(linaYaw) * 4.5f) + Vec3(0f, 1.15f, 0f)
                        val handPos = linaPos + Vec3(0f, 1.25f, 0f)
                        when {
                            u < 0.18f -> {
                                linaWeaponThrown = false
                                linaBoomerangActive = false
                                linaScissorSnapDeg = lerp(18f, 38f, u / 0.18f)
                                linaSpinYDeg = lerp(0f, -68f, u / 0.18f)
                            }
                            u < 0.88f -> {
                                linaWeaponThrown = true
                                linaBoomerangActive = true
                                val f = ((u - 0.18f) / 0.70f).coerceIn(0f, 1f)
                                val outBack = sin(f * PI.toFloat()) // 0 -> 1 (at target) -> 0 (back to hand)
                                val sideDir = Vec3(-(tWorld.z - handPos.z), 0f, tWorld.x - handPos.x).let {
                                    if (it.lengthSq() > 0.001f) it.normalized() else Vec3(1f, 0f, 0f)
                                }
                                val arcSide = sin(f * 2f * PI.toFloat()) * 1.15f
                                linaBoomerangPos = Vec3(
                                    lerp(handPos.x, tWorld.x, outBack) + sideDir.x * arcSide,
                                    lerp(handPos.y, tWorld.y, outBack) + sin(f * PI.toFloat()) * 0.45f,
                                    lerp(handPos.z, tWorld.z, outBack) + sideDir.z * arcSide,
                                )
                                linaBoomerangSpinDeg += dt * 720f
                                linaSpinYDeg = lerp(68f, 0f, f)
                                if (linaAttackHitsDone == 0 && f >= 0.36f) {
                                    linaAttackHitsDone = 1; resolveLinaAttackImpact(0.32f)
                                    audioEngine?.playSwordSwing(heavy = false)
                                } else if (linaAttackHitsDone == 1 && f >= 0.50f) {
                                    linaAttackHitsDone = 2; resolveLinaAttackImpact(0.34f)
                                    target?.let { triggerImpactWave(it.entity.pos, 1.0f, 0.82f, 0.24f) }
                                } else if (linaAttackHitsDone == 2 && f >= 0.64f) {
                                    linaAttackHitsDone = 3; resolveLinaAttackImpact(0.34f)
                                    hitStopTimer = 0.055f
                                }
                            }
                            else -> {
                                linaWeaponThrown = false
                                linaBoomerangActive = false
                                linaScissorSnapDeg = 18f
                                linaSpinYDeg = damp(linaSpinYDeg, 0f, 16f, dt)
                            }
                        }
                    }

                    skillId == "lina_2" -> {
                        // SP 2 — Corte Capoeira:
                        // (0.00..0.30) Dual-wield 2 scissor slashes
                        // (0.30..0.48) Bênção da Capoeira straight high front kick!
                        // (0.48..0.68) Explosive TWO-FOOTED FLYING DROPKICK straight into the enemy's chest!
                        // (0.68..1.00) Recoil impulse launches a HIGH, FAR 360° BACKWARD SOMERSAULT away!
                        val foePos = target?.entity?.pos ?: linaAttackTargetPos
                        val awayDir = (linaAttackOriginPos - foePos).let {
                            val flat = Vec3(it.x, 0f, it.z)
                            if (flat.lengthSq() > 0.04f) flat.normalized()
                            else {
                                val fromLina = Vec3(linaPos.x - foePos.x, 0f, linaPos.z - foePos.z)
                                if (fromLina.lengthSq() > 0.01f) fromLina.normalized() else Vec3(0f, 0f, 1f)
                            }
                        }
                        when {
                            u < 0.30f -> {
                                linaDualWield = true
                                linaKickLegExtend = 0f
                                linaDoubleKickExtend = 0f
                                linaBackflipInitialized = false
                                val k = u / 0.30f
                                linaLeftSlashSwing = sin(k * PI.toFloat() * 2f)
                                linaSpinYDeg = sin(k * PI.toFloat() * 2f) * 38f
                                if (linaAttackHitsDone == 0 && u >= 0.11f) {
                                    linaAttackHitsDone = 1
                                    linaComboSlashDir = 1
                                    linaComboSlashPos = foePos + Vec3(0f, 1.25f, 0f)
                                    linaComboSlashTimer = 0.30f
                                    resolveLinaAttackImpact(0.20f)
                                } else if (linaAttackHitsDone == 1 && u >= 0.24f) {
                                    linaAttackHitsDone = 2
                                    linaComboSlashDir = -1
                                    linaComboSlashPos = foePos + Vec3(0f, 1.18f, 0f)
                                    linaComboSlashTimer = 0.30f
                                    resolveLinaAttackImpact(0.20f)
                                }
                            }
                            u < 0.48f -> {
                                // Bênção da Capoeira high front push kick!
                                linaDualWield = true
                                linaDoubleKickExtend = 0f
                                val k = (u - 0.30f) / 0.18f
                                linaKickLegExtend = sin(k * PI.toFloat())
                                linaJumpY = sin(k * PI.toFloat()) * 0.45f
                                linaFlipXDeg = -sin(k * PI.toFloat()) * 20f
                                linaSpinYDeg = damp(linaSpinYDeg, 0f, 14f, dt)
                                if (linaAttackHitsDone == 2 && u >= 0.39f) {
                                    linaAttackHitsDone = 3
                                    linaKickWaveFxPos = foePos + Vec3(0f, 1.1f, 0f)
                                    linaKickWaveFxTimer = 0.48f
                                    resolveLinaAttackImpact(0.22f)
                                    triggerImpactWave(foePos, 1.0f, 0.92f, 0.38f)
                                    audioEngine?.playCancelHit()
                                    screenShake = max(screenShake, 0.50f)
                                }
                            }
                            u < 0.68f -> {
                                // Leap in & deliver a devastating TWO-FOOTED FLYING DROPKICK straight into target chest!
                                linaDualWield = false
                                linaKickLegExtend = 0f
                                linaSpinYDeg = damp(linaSpinYDeg, 0f, 18f, dt)
                                linaScissorSnapDeg = 22f
                                val k = (u - 0.48f) / 0.20f
                                linaJumpY = lerp(0.55f, 1.38f, sin(k * PI.toFloat() * 0.85f).coerceIn(0f, 1f))
                                linaDoubleKickExtend = (k / 0.58f).coerceIn(0f, 1f)
                                // Tilt torso back horizontally so both boots slam directly forward into target!
                                linaFlipXDeg = -lerp(18f, 68f, linaDoubleKickExtend)
                                val kickContactSpot = BattleFormationGenerator.clampToBattleArena(
                                    foePos + awayDir * ((target?.entity?.archetype?.hitRadius ?: 0.9f) + 0.85f),
                                    0.55f,
                                )
                                linaPos = dampVec(linaPos, kickContactSpot, 14f, dt)
                                if (linaAttackHitsDone == 3 && u >= 0.63f) {
                                    linaAttackHitsDone = 4
                                    linaKickWaveFxPos = foePos + Vec3(0f, 1.25f, 0f)
                                    linaKickWaveFxTimer = 0.48f
                                    linaCrossFxPos = foePos
                                    linaCrossFxTimer = linaCrossFxDuration
                                    resolveLinaAttackImpact(0.38f)
                                    triggerImpactWave(foePos, 1.0f, 0.26f, 0.42f)
                                    triggerImpactWave(foePos, 1.0f, 0.90f, 0.30f)
                                    spawnBurst(foePos + Vec3(0f, 1.28f, 0f), 34, 1.0f, 0.88f, 0.32f)
                                    spawnBurst(foePos + Vec3(0f, 1.28f, 0f), 18, 1.0f, 0.22f, 0.38f)
                                    target?.let {
                                        CombatHitRules.applyStun(it, turns = 1, durationSec = 3.2f)
                                        triggerEnemyHitStun(
                                            slot = it,
                                            attackerPos = linaPos,
                                            durationSec = 0.62f,
                                            intensity = 1.55f,
                                            knockSpeed = 8.4f,
                                            burstColor = Triple(1.0f, 0.32f, 0.44f),
                                            heavy = true,
                                        )
                                        if (!it.isDefeated) {
                                            battleBannerText = "Lina: ATORDOADO! (1 turno)"
                                            battleCancelFlashText = "ATORDOADO!"
                                            cancelFlashTimer = 1.2f
                                        }
                                    }
                                    audioEngine?.playCancelHit()
                                    hitStopTimer = 0.11f
                                    screenShake = max(screenShake, 0.90f)
                                    // Prepare fixed recoil launch origin for the high, far backward somersault!
                                    linaBackflipStartPos = linaPos
                                    linaBackflipAwayDir = awayDir
                                    linaBackflipInitialized = true
                                }
                            }
                            else -> {
                                // Use the dropkick recoil impulse to launch into a HIGH, FAR 360° BACKWARD SOMERSAULT!
                                linaDualWield = false
                                linaKickLegExtend = 0f
                                val k = ((u - 0.68f) / 0.32f).coerceIn(0f, 1f)
                                if (!linaBackflipInitialized) {
                                    linaBackflipStartPos = linaPos
                                    linaBackflipAwayDir = awayDir
                                    linaBackflipInitialized = true
                                }
                                // Keep legs straight on the first moments of recoil, then tuck cleanly during the aerial flip
                                linaDoubleKickExtend = (1f - k * 4.5f).coerceIn(0f, 1f)
                                val (bfPos, bfJumpY, bfFlipDeg) = CombatHitRules.computeBackflipState(
                                    startPos = linaBackflipStartPos,
                                    foePos = foePos,
                                    awayDir = linaBackflipAwayDir,
                                    progress01 = k,
                                    retreatDistance = 4.95f,
                                    peakHeight = 2.55f,
                                    startFlipDeg = -68f,
                                )
                                linaPos = bfPos
                                linaJumpY = bfJumpY
                                linaFlipXDeg = bfFlipDeg
                                linaScissorSnapDeg = lerp(22f, 16f, k)
                            }
                        }
                    }

                    skillId == "lina_3" -> {
                        // SP 3 — Grito Rubro: raises scissors high, buffs ATK (+35%) on ALL allies!
                        linaJumpY = sin(u * PI.toFloat()) * 0.55f
                        linaScissorSnapDeg = lerp(18f, 44f, sin(u * PI.toFloat()))
                        if (linaAttackHitsDone == 0 && u >= 0.45f) {
                            linaAttackHitsDone = 1
                            heroAtkBuffTurns = 3
                            linaAtkBuffTurns = 3
                            linaPartyBuffFxTimer = linaPartyFxDuration
                            audioEngine?.playSkillSfx("lina_3", null, 1)
                            spawnRisingAuraSparks(heroPos, 1.0f, 0.34f, 0.16f, 18, 0.9f)
                            spawnRisingAuraSparks(linaPos, 1.0f, 0.34f, 0.16f, 18, 0.9f)
                            triggerImpactWave(heroPos, 1.0f, 0.35f, 0.18f)
                            triggerImpactWave(linaPos, 1.0f, 0.35f, 0.18f)
                            battleBannerText = "Grito Rubro! +ATQ para todo o grupo!"
                            emitHudSnapshot()
                        }
                    }

                    skillId == "lina_4" -> {
                        // SP 4 — Sopro Vital: restores 20% of Max HP to ALL allies (Hero & Lina)!
                        linaJumpY = sin(u * PI.toFloat()) * 0.45f
                        linaSpinYDeg = u * 180f
                        linaScissorSnapDeg = lerp(18f, 32f, sin(u * PI.toFloat()))
                        if (linaAttackHitsDone == 0 && u >= 0.48f) {
                            linaAttackHitsDone = 1
                            val heroHeal = (stats.maxHp * 0.20f).toInt().coerceAtLeast(1)
                            val linaHeal = (linaMaxHp * 0.20f).toInt().coerceAtLeast(1)
                            stats = stats.copy(hp = (stats.hp + heroHeal).coerceAtMost(stats.maxHp))
                            linaHp = (linaHp + linaHeal).coerceAtMost(linaMaxHp)
                            linaPartyHealFxTimer = linaPartyFxDuration
                            audioEngine?.playSkillSfx("lina_4", ElementType.WATER, 1)
                            spawnRisingAuraSparks(heroPos, 0.34f, 0.98f, 0.72f, 20, 0.95f)
                            spawnRisingAuraSparks(linaPos, 0.34f, 0.98f, 0.72f, 20, 0.95f)
                            battleLastDamageText = "+$heroHeal / +$linaHeal PV"
                            battleLastDamageToEnemy = false
                            battleBannerText = "Sopro Vital! Grupo curado (+20% PV)!"
                            emitHudSnapshot()
                        }
                    }

                    skillId == "lina_5" -> {
                        // SP 5 — Lâmina Maremoto (AoE): flickering orbiting scissor charges then blasts golden-aqua crescent waves!
                        val foeCenter = target?.entity?.pos ?: linaPos + dirFromYaw(linaYaw) * 5.0f
                        linaScissorOrbitMode = if (u < 0.48f) 2 else 0
                        linaJumpY = sin(u * PI.toFloat()) * 0.75f
                        linaScissorSnapDeg = if (u < 0.48f) lerp(20f, 44f, u / 0.48f) else lerp(44f, 18f, (u - 0.48f) / 0.52f)
                        if (linaAttackHitsDone == 0 && u >= 0.46f) {
                            linaAttackHitsDone = 1
                            linaGoldenWaveStartPos = linaPos + Vec3(0f, 1.0f, 0f)
                            linaGoldenWaveTargetPos = foeCenter + Vec3(0f, 1.0f, 0f)
                            linaGoldenWaveFxTimer = linaGoldenWaveFxDuration
                            audioEngine?.playSkillSfx("lina_5", ElementType.WATER, 2)
                            resolveLinaAttackImpact(0.34f)
                            screenShake = max(screenShake, 0.45f)
                        } else if (linaAttackHitsDone == 1 && u >= 0.68f) {
                            linaAttackHitsDone = 2
                            resolveLinaAttackImpact(0.33f)
                            audioEngine?.playSwordSwing(heavy = true)
                        } else if (linaAttackHitsDone == 2 && u >= 0.86f) {
                            linaAttackHitsDone = 3
                            resolveLinaAttackImpact(0.33f)
                            hitStopTimer = 0.055f
                        }
                    }

                    skillId == "lina_6" -> {
                        // SP 6 — Vendaval Gêmeo: 3 phantom clones + furious 6-hit dual-blade wind cyclone + backflip!
                        val foePos = target?.entity?.pos ?: linaAttackTargetPos
                        val toOriginDir = (linaAttackOriginPos - foePos).let {
                            if (it.lengthSq() > 0.001f) Vec3(it.x, 0f, it.z).normalized() else Vec3(0f, 0f, 1f)
                        }
                        if (u < 0.78f) {
                            linaDualWield = true
                            val k = u / 0.78f
                            linaLeftSlashSwing = sin(k * PI.toFloat() * 6f)
                            linaSpinYDeg = k * 720f
                            linaJumpY = sin(k * PI.toFloat()) * 0.65f
                            linaCloneFlashAngleOffset += dt * 4.2f
                            val marks = floatArrayOf(0.12f, 0.24f, 0.36f, 0.48f, 0.60f, 0.72f)
                            while (linaAttackHitsDone < marks.size && u >= marks[linaAttackHitsDone]) {
                                val idx = linaAttackHitsDone++
                                linaComboSlashDir = if (idx % 2 == 0) 1 else -1
                                linaComboSlashPos = foePos + Vec3(0f, 0.95f + (idx % 3) * 0.26f, 0f)
                                linaComboSlashTimer = 0.32f
                                resolveLinaAttackImpact(if (idx == 5) 0.25f else 0.15f)
                                if (idx == 5) {
                                    linaCrossFxPos = foePos
                                    linaCrossFxTimer = 0.72f
                                    hitStopTimer = 0.07f
                                    screenShake = max(screenShake, 0.72f)
                                }
                            }
                        } else {
                            linaDualWield = false
                            val k = (u - 0.78f) / 0.22f
                            linaJumpY = sin(k * PI.toFloat()) * 1.65f
                            linaFlipXDeg = -k * 360f
                            val hopBack = BattleFormationGenerator.clampToBattleArena(foePos + toOriginDir * 3.1f, 0.55f)
                            linaPos = Vec3(lerp(linaPos.x, hopBack.x, k * 0.42f), 0f, lerp(linaPos.z, hopBack.z, k * 0.42f))
                        }
                    }

                    skillId == "lina_7" -> {
                        // SP 7 — Juízo das Tesouras (ULTIMATE Lv.24 AoE!): flickering orbiting scissor -> fissures -> X-guillotine!
                        val arenaCenter = livingEnemySlots().let { list ->
                            if (list.isEmpty()) linaPos + dirFromYaw(linaYaw) * 4.5f
                            else Vec3(list.map { it.entity.pos.x }.average().toFloat(), 0f, list.map { it.entity.pos.z }.average().toFloat())
                        }
                        when {
                            u < 0.44f -> {
                                linaScissorOrbitMode = 2
                                val k = u / 0.44f
                                linaJumpY = sin(k * PI.toFloat() * 0.5f) * 1.55f
                                linaScissorSnapDeg = lerp(22f, 58f, k)
                            }
                            else -> {
                                linaScissorOrbitMode = 0
                                val k = (u - 0.44f) / 0.56f
                                linaJumpY = (1f - (k / 0.28f).coerceIn(0f, 1f)) * 1.55f
                                linaScissorSnapDeg = lerp(58f, 0f, (k / 0.24f).coerceIn(0f, 1f))
                                if (linaAttackHitsDone == 0 && u >= 0.48f) {
                                    linaAttackHitsDone = 1
                                    linaUltimateVfxPos = arenaCenter
                                    linaUltimateVfxTimer = linaUltimateVfxDuration
                                    audioEngine?.playSkillSfx("lina_7", ElementType.WATER, 3)
                                    audioEngine?.playCancelHit()
                                    screenShake = max(screenShake, 0.92f)
                                    resolveLinaAttackImpact(0.18f)
                                } else if (linaAttackHitsDone == 1 && u >= 0.60f) {
                                    linaAttackHitsDone = 2; resolveLinaAttackImpact(0.18f)
                                } else if (linaAttackHitsDone == 2 && u >= 0.72f) {
                                    linaAttackHitsDone = 3; resolveLinaAttackImpact(0.18f)
                                } else if (linaAttackHitsDone == 3 && u >= 0.84f) {
                                    linaAttackHitsDone = 4; resolveLinaAttackImpact(0.20f)
                                } else if (linaAttackHitsDone == 4 && u >= 0.93f) {
                                    linaAttackHitsDone = 5; resolveLinaAttackImpact(0.26f)
                                    hitStopTimer = 0.085f
                                    screenShake = max(screenShake, 0.95f)
                                }
                            }
                        }
                    }

                    linaCastingMpSpell -> {
                        // Standard MP1 / MP2 / MP3 spell cast using full 3D renderActiveSpellCast VFX!
                        val spell = linaAttackSkill!!
                        linaJumpY = sin(u * PI.toFloat()) * (if (spell.grade >= 3) 1.25f else 0.55f)
                        linaScissorSnapDeg = lerp(18f, 44f, sin(u * PI.toFloat()))
                        if (linaAttackHitsDone == 0 && u >= 0.58f) {
                            linaAttackHitsDone = 1
                            activeSpellBurstTime = if (spell.grade >= 3) 1.25f else 1.05f
                            val el = spell.elements.firstOrNull()
                            audioEngine?.playSkillSfx(spell.id, el, spell.grade)
                            if (spell.buffType != null) {
                                when (spell.buffType) {
                                    BuffType.ATK_UP -> { linaAtkBuffTurns = 3; battleBannerText = "Lina: +ATQ!" }
                                    BuffType.DEF_UP -> { linaDefBuffTurns = 3; battleBannerText = "Lina: +DEF!" }
                                    BuffType.SPD_UP -> { linaSpdBuffTurns = 3; battleBannerText = "Lina: +VEL!" }
                                    BuffType.HEAL -> {
                                        val healAmt = (spell.healHp.coerceAtLeast(45) * 1.15f).toInt()
                                        linaHp = (linaHp + healAmt).coerceAtMost(linaMaxHp)
                                        battleLastDamageText = "+$healAmt PV"
                                        battleLastDamageToEnemy = false
                                    }
                                }
                                spawnRisingAuraSparks(linaPos, 0.38f, 0.95f, 0.85f, 18, 0.85f)
                            } else {
                                if (spell.healHp > 0) {
                                    linaHp = (linaHp + spell.healHp).coerceAtMost(linaMaxHp)
                                }
                                resolveLinaAttackImpact(1.0f)
                            }
                            if (spell.grade >= 3) {
                                screenShake = max(screenShake, 0.85f)
                                hitStopTimer = 0.06f
                            }
                        }
                    }

                    linaAttackAction == BattleAction.CRITICAL -> {
                        // Critical: opens joined Giant Scissor super wide (~60°), SLAMS shut hard with massive impact!
                        linaJumpY = sin(u * PI.toFloat()) * 0.92f
                        linaScissorSnapDeg = when {
                            u < 0.44f -> lerp(18f, 60f, u / 0.44f)
                            u < 0.56f -> lerp(60f, 0f, (u - 0.44f) / 0.12f)
                            else -> lerp(0f, 18f, (u - 0.56f) / 0.44f)
                        }
                        if (linaAttackHitsDone == 0 && u >= 0.54f) {
                            linaAttackHitsDone = 1
                            resolveLinaAttackImpact(1.0f)
                            target?.let {
                                triggerImpactWave(it.entity.pos, 1.0f, 0.78f, 0.22f)
                                spawnBurst(it.entity.pos + Vec3(0f, 1.25f, 0f), 28, 1.0f, 0.88f, 0.28f)
                                linaCrossFxPos = it.entity.pos
                                linaCrossFxTimer = 0.48f
                            }
                            hitStopTimer = 0.085f
                            screenShake = max(screenShake, 0.72f)
                        }
                    }

                    else -> {
                        // Normal Combo: dual-wield split scissor — 4 rapid alternating left/right hits!
                        linaDualWield = true
                        linaLeftSlashSwing = sin(u * PI.toFloat() * 4f)
                        linaSpinYDeg = sin(u * PI.toFloat() * 4f) * 34f
                        val hitMarks = floatArrayOf(0.18f, 0.38f, 0.60f, 0.82f)
                        while (linaAttackHitsDone < hitMarks.size && u >= hitMarks[linaAttackHitsDone]) {
                            val idx = linaAttackHitsDone
                            linaAttackHitsDone++
                            linaComboSlashDir = if (idx % 2 == 0) 1 else -1
                            linaComboSlashPos = (target?.entity?.pos ?: linaPos) + Vec3(0f, 1.15f + (idx % 2) * 0.18f, 0f)
                            linaComboSlashTimer = 0.26f
                            resolveLinaAttackImpact(if (idx == 3) 0.31f else 0.23f)
                            if (idx == 3) hitStopTimer = 0.045f
                        }
                    }
                }

                if (u >= 1f) {
                    // Flush deferred SP/MP damage ONLY AFTER the entire multi-hit animation completes!
                    if (linaAttackSkill != null && !RpgCatalog.isSelfSkill(linaAttackSkill!!)) {
                        flushDeferredLinaHits()
                    }
                    linaJumpY = 0f; linaSpinYDeg = 0f; linaFlipXDeg = 0f
                    linaDualWield = false
                    linaWeaponThrown = false
                    linaBoomerangActive = false
                    linaKickLegExtend = 0f
                    linaDoubleKickExtend = 0f
                    linaBackflipInitialized = false
                    linaLeftSlashSwing = 0f
                    linaCastingMpSpell = false
                    linaScissorOrbitMode = 0
                    if (activeSpellSkill == linaAttackSkill && activeSpellBurstTime <= 0.05f) {
                        activeSpellSkill = null
                    }
                    linaActMode = ActorActMode.RETREAT_RUN
                    linaHomePos = linaRetreatDestPos
                    linaAttackElapsed = 0f
                    linaStepDustAccum = 0f
                }
            }

            ActorActMode.RETREAT_RUN -> {
                val dx = linaRetreatDestPos.x - linaPos.x
                val dz = linaRetreatDestPos.z - linaPos.z
                val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat()
                if (dist > 0.16f) {
                    linaMoveSpeedNorm = 0.96f
                    linaWalkPhase += dt * 10.2f
                    linaScissorSnapDeg = lerp(linaScissorSnapDeg, 27f, 6f * dt)
                    val step = minOf(dist, 4.7f * dt)
                    linaPos = Vec3(linaPos.x + (dx / dist) * step, 0f, linaPos.z + (dz / dist) * step)
                    // Smooth 180° turn to genuinely run away facing retreat direction!
                    linaYaw = lerpAngle(linaYaw, yawFromDir(dx, dz), 1f - exp(-13f * dt))
                    linaStepDustAccum += dt
                    if (linaStepDustAccum >= 0.16f) {
                        linaStepDustAccum = 0f
                        spawnDust(linaPos + Vec3(0f, 0.06f, 0f), 2, 0.72f, 0.66f, 0.56f)
                    }
                } else {
                    linaPos = linaRetreatDestPos
                    linaHomePos = linaRetreatDestPos
                    linaMoveSpeedNorm = 0f
                    linaAttackActive = false
                    linaActMode = ActorActMode.NONE
                    linaSlashAnimT = 0f
                    linaActionTimer = 0f
                    linaActiveMove = LinaAnimMove.COMBAT_STANCE
                    if (linaAtkBuffTurns > 0) linaAtkBuffTurns--
                    if (linaDefBuffTurns > 0) linaDefBuffTurns--
                    if (linaSpdBuffTurns > 0) linaSpdBuffTurns--
                    focusTarget?.let {
                        linaYaw = yawFromDir(it.entity.pos.x - linaPos.x, it.entity.pos.z - linaPos.z)
                    }
                }
            }

            else -> {
                linaAttackActive = false
                linaActMode = ActorActMode.NONE
            }
        }
    }

    // ------------------- Rafah (Werewolf Brawler — Emerald Axe Esmeralda & Crimson Claws) -------------------

    private fun syncRafahStatsWithHero(resetResources: Boolean = false) {
        rafahLevel = stats.level.coerceAtLeast(1)
        rafahMaxHp = (260 + rafahLevel * 22).coerceAtLeast(280)
        rafahMaxSp = (120 + rafahLevel * 4).coerceAtLeast(160)
        rafahMaxMp = (80 + rafahLevel * 4).coerceAtLeast(120)
        if (resetResources) {
            rafahHp = rafahMaxHp
            rafahSp = rafahMaxSp
            rafahMp = rafahMaxMp
        } else {
            rafahHp = rafahHp.coerceIn(0, rafahMaxHp)
            rafahSp = rafahSp.coerceIn(0, rafahMaxSp)
            rafahMp = rafahMp.coerceIn(0, rafahMaxMp)
        }
    }

    private fun rafahStatsSnapshot(): PlayerStats = PlayerStats(
        hp = rafahHp,
        maxHp = rafahMaxHp,
        baseMaxHp = rafahMaxHp,
        mp = rafahMp,
        maxMp = rafahMaxMp,
        baseMaxMp = rafahMaxMp,
        fury = rafahSp,
        maxFury = rafahMaxSp,
        atk = 38 + rafahLevel * 5 + (if (rafahAtkBuffTurns > 0) 18 else 0),
        baseAtk = 38 + rafahLevel * 5,
        def = 18 + rafahLevel * 2,
        baseDef = 18 + rafahLevel * 2,
        level = rafahLevel,
        spSkillProgress = rafahSpProgress.toMap(),
        elementMastery = rafahElementMastery.toMap(),
        mpDirectProgress = rafahMpDirectProgress.toMap(),
    )

    private fun recordRafahSkillUsage(skill: SkillDef) {
        if (skill.resource == SkillResource.SP) {
            val prev = rafahSpProgress[skill.id] ?: 0f
            rafahSpProgress[skill.id] = (prev + 0.18f).coerceAtMost(RpgCatalog.MAX_STARS.toFloat())
        } else {
            val gain = if (skill.grade == 1) 0.16f else 0.12f
            skill.elements.forEach { el ->
                val prev = rafahElementMastery[el] ?: 0f
                rafahElementMastery[el] = (prev + gain).coerceAtMost(RpgCatalog.MAX_STARS.toFloat())
            }
            val directPrev = rafahMpDirectProgress[skill.id] ?: 0f
            rafahMpDirectProgress[skill.id] = (directPrev + 0.22f).coerceAtMost(1.5f)
        }
    }

    private fun triggerRafahDodgeVisual(fromAttackerPos: Vec3) {
        val oldPos = rafahPos
        val oldYawDeg = Math.toDegrees(rafahYaw.toDouble()).toFloat()
        val (newPos, chosenSign) = pickDodgeDestination(
            oldPos = oldPos,
            fromAttackerPos = fromAttackerPos,
            lateralDist = 3.25f,
            entityRadius = 0.60f,
            preferredSign = rafahDodgeSideSign,
        )
        rafahDodgeSideSign = -chosenSign
        rafahDodgeLeanSign = chosenSign
        val dashYaw = yawFromDir(newPos.x - oldPos.x, newPos.z - oldPos.z)
        val dashYawDeg = Math.toDegrees(dashYaw.toDouble()).toFloat()
        val attackerYaw = yawFromDir(fromAttackerPos.x - newPos.x, fromAttackerPos.z - newPos.z)
        for (i in 0 until 5) {
            val t = i * 0.21f
            val p = Vec3(lerp(oldPos.x, newPos.x, t), lerp(oldPos.y, newPos.y, t), lerp(oldPos.z, newPos.z, t))
            rafahAfterimages.add(RafahAfterimage(p, if (i == 0) oldYawDeg else dashYawDeg, 1.0f, 0.24f, 0.16f, 0.56f - i * 0.08f, 0.56f - i * 0.08f))
        }
        rafahDodgeFromPos = oldPos
        rafahDodgeToPos = newPos
        rafahDodgeDashYaw = dashYaw
        rafahDodgeAttackerYaw = attackerYaw
        rafahPos = newPos
        rafahHomePos = newPos
        rafahYaw = dashYaw
        rafahDodgeOffset = oldPos - newPos
        rafahDodgeTimer = ULTRA_DODGE_DURATION
        triggerImpactWave(oldPos, 1.0f, 0.36f, 0.14f)
        spawnDust(oldPos + Vec3(0f, 0.08f, 0f), 10, 0.72f, 0.56f, 0.44f)
        audioEngine?.playSwordSwing(heavy = false)
    }

    private fun performRafahAttack(action: BattleAction?, skill: SkillDef?, target: BattleEnemySlot) {
        if (!rafahInBattle || rafahAttackActive) return
        if (!debugInfiniteMpSp && skill != null) {
            if (skill.resource == SkillResource.SP) rafahSp = (rafahSp - skill.cost).coerceAtLeast(0)
            else if (skill.resource == SkillResource.MP) rafahMp = (rafahMp - skill.cost).coerceAtLeast(0)
        }
        rafahRunStyle = (rafahRunStyle + 1) % 2 // Alternate between dragging axe and all-fours gallop!
        rafahAttackAction = action
        rafahAttackSkill = skill
        rafahAttackTargetSlot = target
        rafahAttackActive = true
        rafahAttackElapsed = 0f
        rafahAttackHitsDone = 0
        rafahAttackOriginPos = rafahPos
        rafahJumpY = 0f; rafahSpinYDeg = 0f; rafahFlipXDeg = 0f
        rafahRedEyes = false
        rafahAxePlanted = false
        rafahAxeOnBack = false
        rafahCastingMpSpell = false
        rafahCastingSp = false
        rafahPendingSkill = null
        rafahPendingAction = null
        deferredRafahHits.clear()
        val others = listOf(heroPos) + (if (linaInBattle) listOf(linaPos) else emptyList()) +
            battleEnemies.filter { !it.isDefeated }.map { it.entity.pos }
        rafahRetreatDestPos = BattleFormationGenerator.pickBattleArenaSpot(
            opponentPositions = others,
            preferredAngleRad = normalizeAngle(yawFromDir(rafahHomePos.x - target.entity.pos.x, rafahHomePos.z - target.entity.pos.z)),
            desiredRadius = 4.6f,
            entityRadius = 0.60f,
        )
        rafahHomePos = rafahRetreatDestPos
        val toRafah = (rafahPos - target.entity.pos).let { if (it.lengthSq() > 0.01f) Vec3(it.x, 0f, it.z).normalized() else Vec3(0f, 0f, 1f) }
        val standOff = target.entity.archetype.hitRadius + 1.48f
        rafahAttackTargetPos = BattleFormationGenerator.clampToBattleArena(target.entity.pos + toRafah * standOff, 0.60f)

        val sid = skill?.id
        when {
            sid == "rafah_1" -> {
                rafahActiveMove = RafahAnimMove.SP_FENDA_ESMERALDA
                rafahAttackDuration = 1.78f
                rafahActMode = ActorActMode.RUN_TO_TARGET
                battleBannerText = "Rafah: ${skill.name}!"
            }
            sid == "rafah_2" -> {
                // Garras Carmesim: Plant Esmeralda upright, sprinter crouch, RED EYES, Akuma dash + hitstop!
                rafahActiveMove = RafahAnimMove.SP_GARRAS_CARMESIM
                rafahAttackDuration = 1.92f
                rafahActMode = ActorActMode.STRIKE
                rafahRedEyes = true
                rafahAxePlanted = true
                rafahAxePlantedPos = rafahPos + Vec3(-0.78f, 0f, 0.28f)
                battleBannerText = "Rafah: ${skill.name}!"
            }
            sid == "rafah_3" -> {
                rafahActiveMove = RafahAnimMove.SP_SENTENCA_ESMERALDA
                rafahAttackDuration = 2.05f
                rafahActMode = ActorActMode.RUN_TO_TARGET
                battleBannerText = "Rafah: ${skill.name}!"
            }
            sid == "rafah_4" -> {
                rafahActiveMove = RafahAnimMove.SP_RUGIDO_ALFA
                rafahAttackDuration = 1.25f
                rafahActMode = ActorActMode.STRIKE
                rafahCastingSp = true
                rafahRoarFxTimer = 1.35f
                battleBannerText = "Rafah: ${skill.name}!"
            }
            sid == "rafah_5" -> {
                // Frenesi Lupino (AoE): Plant Esmeralda upright, RED EYES, multi-hit leg-driven claw rush + hitstop!
                rafahActiveMove = RafahAnimMove.SP_FRENESI_LUPINO
                rafahAttackDuration = 2.28f
                rafahActMode = ActorActMode.STRIKE
                rafahRedEyes = true
                rafahAxePlanted = true
                rafahAxePlantedPos = rafahPos + Vec3(-0.78f, 0f, 0.28f)
                battleBannerText = "Rafah: ${skill.name}!"
            }
            sid == "rafah_6" -> {
                // Juízo da Esmeralda (Ultimate Lv.24 AoE) — MvC Super Cut-In!
                rafahActiveMove = RafahAnimMove.SP_JUIZO_ESMERALDA
                rafahAttackDuration = 2.65f
                rafahActMode = ActorActMode.STRIKE
                triggerSuperCutIn(
                    name = skill.name.uppercase(),
                    subtitle = "RAFAH • PODER ESMERALDA",
                    accentHex = 0xFF0FA866L,
                    secondaryHex = 0xFF96FFD0L,
                    duration = 1.08f,
                    isUltimate = true,
                    isMagic = false,
                    isLina = false,
                    isRafah = true,
                )
                battleBannerText = "Rafah: ${skill.name}!"
            }
            skill != null && skill.resource == SkillResource.MP -> {
                // MP casting: Leave Esmeralda planted upright and use the exact same 3D spell VFX as Hero & Lina!
                rafahActiveMove = RafahAnimMove.MP_CAST_SPELL
                rafahAttackDuration = if (skill.grade >= 3) 2.85f else 2.25f
                rafahActMode = ActorActMode.STRIKE
                rafahCastingMpSpell = true
                rafahAxePlanted = true
                rafahAxePlantedPos = rafahPos + Vec3(0.76f, 0f, 0.36f)
                activeSpellSkill = skill
                activeSpellAnimT = 0f
                activeSpellBurstTime = 0f
                activeSpellStartPos = rafahPos
                activeSpellTargetPos = if (RpgCatalog.isSelfSkill(skill)) rafahPos else target.entity.pos
                if (skill.grade >= 3) {
                    val primaryHex = skill.elements.firstOrNull()?.colorHex ?: 0xFF0FA866L
                    val secHex = skill.elements.getOrNull(1)?.colorHex ?: 0xFF7CE8FFL
                    triggerSuperCutIn(
                        name = skill.name.uppercase(),
                        subtitle = "RAFAH • ARCANO SUPREMO",
                        accentHex = primaryHex,
                        secondaryHex = secHex,
                        duration = 1.08f,
                        isUltimate = true,
                        isMagic = true,
                        isLina = false,
                        isRafah = true,
                    )
                }
                battleBannerText = "Rafah conjura ${skill.name}!"
            }
            action == BattleAction.CRITICAL -> {
                rafahActiveMove = RafahAnimMove.CRIT_ESMERALDA_CLEAVE
                rafahAttackDuration = 1.55f
                rafahActMode = ActorActMode.RUN_TO_TARGET
                battleBannerText = "Rafah: Crítico Esmeralda!"
            }
            else -> {
                rafahActiveMove = RafahAnimMove.COMBO_AXE_3HIT
                rafahAttackDuration = 2.35f
                rafahActMode = ActorActMode.RUN_TO_TARGET
                battleBannerText = "Rafah avança com Esmeralda!"
            }
        }
        // Train Rafah mastery on the exact same 0..5 star scale as Hero & Lina!
        if (skill != null) recordRafahSkillUsage(skill)
        rafahIp = 0f
        activeCommandActor = PartyActor.HERO
        battleFlow = BattleFlowState.RUNNING_IP
        val rafahIntense = skill != null || action == BattleAction.CRITICAL
        if (sid == "rafah_4") {
            audioEngine?.playRafahHowl()
        } else {
            if (skill?.resource != SkillResource.MP) {
                audioEngine?.playActorAttackVoice(PartyActor.RAFAH, intense = rafahIntense)
            }
            when {
                sid == "rafah_2" || sid == "rafah_5" -> audioEngine?.playRafahClaw()
                skill != null && skill.resource == SkillResource.MP -> audioEngine?.playCastStart(isSp = false, isHeal = skill.buffType == BuffType.HEAL)
                else -> audioEngine?.playActorWeaponSwing(PartyActor.RAFAH, heavy = rafahIntense)
            }
        }
        if (skill?.buffType != null) {
            onPartyNonAttackActionAgainstDummy()
        }
        emitHudSnapshot()
    }

    private fun recordRafahVisualHit(foe: BattleEnemySlot, hitDmg: Int, deferDamage: Boolean, skill: SkillDef?, action: BattleAction?, isClaw: Boolean) {
        val isHeavy = skill != null || action == BattleAction.CRITICAL
        val bCol = if (isClaw) Triple(1.0f, 0.16f, 0.24f) else Triple(0.18f, 0.96f, 0.58f)
        triggerEnemyHitStun(
            slot = foe,
            attackerPos = rafahPos,
            durationSec = if (isHeavy) 0.52f else 0.44f,
            intensity = if (isHeavy) 1.38f else 1.08f,
            knockSpeed = if (isClaw) 4.2f else if (skill != null) 6.6f else 4.8f,
            burstColor = bCol,
            heavy = isHeavy,
        )
        if (!isClaw) {
            spawnDust(foe.entity.pos + Vec3(0f, 0.12f, 0f), 10, 0.58f, 0.66f, 0.56f)
        }
        audioEngine?.playSwordHit(isHeavy)
        battleComboCount++
        battleComboDamage += hitDmg
        if (deferDamage) {
            val pending = deferredRafahHits.getOrPut(foe.slotId) { DeferredLinaHit() }
            pending.totalDmg += hitDmg
            if (skill?.canCancel == true) pending.didCancel = true
            pending.waitDelay = max(pending.waitDelay, skill?.waitDelay ?: 0f)
        } else {
            applyRafahHitToEnemy(foe, hitDmg, canCancel = (action == BattleAction.CRITICAL), waitDelay = 7f)
        }
    }

    private fun applyRafahHitToEnemy(foe: BattleEnemySlot, dmg: Int, canCancel: Boolean, waitDelay: Float) {
        if (foe.isDefeated) return
        val isDummy = foe.entity.archetype == MonsterArchetype.STRAW_DUMMY
        val safeDmg = dmg.coerceAtLeast(10)
        foe.entity.hp = (foe.entity.hp - safeDmg).coerceAtLeast(0)
        foe.entity.hitFlash = 1.0f
        foe.hurtTimer = max(foe.hurtTimer, 0.40f)
        foe.hurtMaxTimer = max(foe.hurtMaxTimer, 0.40f)
        if (!isDummy && canCancel && foe.isChargingAct) {
            foe.ip = 10f
            foe.queuedSkill = null
            foe.queuedIsSkill = false
            battleCancelFlashText = "CANCEL!"
            cancelFlashTimer = 1.35f
            battleBannerText = "Rafah: CANCEL! em ${foe.displayName}!"
            audioEngine?.playCancelHit()
        } else if (!isDummy && waitDelay > 0f) {
            foe.ip = (foe.ip - waitDelay).coerceAtLeast(0f)
        }
        if (isDummy) {
            onDummyDamagedByParty(foe)
        } else if (foe.entity.hp <= 0) {
            foe.deathTimer = 0.78f
            foe.entity.alive = false
            audioEngine?.playMonsterDie(foe.entity.archetype, isBoss = foe.isBossCore)
            spawnBurst(foe.entity.pos + Vec3(0f, 1.2f, 0f), 28, 1.0f, 0.62f, 0.16f)
            spawnDust(foe.entity.pos + Vec3(0f, 0.1f, 0f), 14, 0.85f, 0.56f, 0.34f)
            if (livingEnemySlots().isEmpty()) {
                lastVictoryAttacker = PartyActor.RAFAH
            }
        }
        battleLastDamageText = "-$safeDmg"
        battleLastDamageToEnemy = true
    }

    private fun flushDeferredRafahHits() {
        if (deferredRafahHits.isEmpty()) return
        var lastDmg = 0
        for ((slotId, pending) in deferredRafahHits) {
            val foe = battleEnemies.firstOrNull { it.slotId == slotId && !it.isDefeated } ?: continue
            applyRafahHitToEnemy(foe, pending.totalDmg, canCancel = pending.didCancel, waitDelay = pending.waitDelay)
            lastDmg = pending.totalDmg
            triggerImpactWave(foe.entity.pos, 1.0f, 0.64f, 0.18f)
        }
        deferredRafahHits.clear()
        if (lastDmg > 0) {
            battleLastDamageText = "-$lastDmg"
            battleLastDamageToEnemy = true
            screenShake = max(screenShake, 0.74f)
        }
        if (livingEnemySlots().isEmpty()) {
            pendingVictoryTransition = true
            victoryDelayTimer = 0.92f
        }
        emitHudSnapshot()
    }

    private fun resolveRafahAttackImpact(hitFraction: Float = 1f, isClaw: Boolean = false) {
        val target = rafahAttackTargetSlot ?: return
        val skill = rafahAttackSkill
        val action = rafahAttackAction
        val dmgMult = when {
            skill != null -> skill.powerMult
            action == BattleAction.CRITICAL -> 1.62f
            else -> 1.24f
        }
        val baseAtk = 38 + rafahLevel * 5 + (if (rafahAtkBuffTurns > 0) 18 else 0)
        val rawTotal = (baseAtk * dmgMult * (if (target.actMode == ActorActMode.MISS_STUN) 1.3f else 1f)).toInt().coerceAtLeast(22)
        val isArea = skill != null && RpgCatalog.isAreaSkill(skill)
        val targets = if (isArea) livingEnemySlots() else listOf(target)
        val deferDamage = skill != null
        targets.forEach { foe ->
            val defRed = BattleFormationGenerator.monsterDefForLevel(foe.entity.archetype.baseDef, foe.entity.level)
            val isMpMagicRes = skill?.resource == SkillResource.MP && foe.entity.archetype == MonsterArchetype.FROG_MAGIC_RES
            val magicResMult = if (isMpMagicRes) 0.26f else 1.0f
            if (isMpMagicRes) {
                battleCancelFlashText = "RES. MÁGICA!"
                cancelFlashTimer = 1.15f
            }
            val dmg = (rawTotal * hitFraction * (1f - defRed * 0.55f) * magicResMult).toInt().coerceAtLeast(4)
            recordRafahVisualHit(foe, dmg, deferDamage = deferDamage, skill = skill, action = action, isClaw = isClaw)
        }
        if (isClaw) {
            rafahClawFxTimer = 0.74f
            rafahClawFxPos = target.entity.pos + Vec3(0f, 1.12f, 0f)
            rafahClawFxYaw = Math.toDegrees(rafahYaw.toDouble()).toFloat()
            rafahClawFxComboIdx = (rafahClawFxComboIdx + 1) % 3
            hitStopTimer = max(hitStopTimer, if (hitFraction >= 0.36f) 0.115f else 0.080f)
            triggerImpactWave(target.entity.pos, 1.0f, 0.14f, 0.22f)
            val yDeg = Math.toDegrees(rafahYaw.toDouble()).toFloat()
            rafahAfterimages.add(RafahAfterimage(rafahPos, yDeg, 1.0f, 0.10f, 0.20f, 0.44f, 0.44f))
            screenShake = max(screenShake, if (hitFraction >= 0.36f) 0.88f else 0.62f)
        } else {
            rafahAxeSmearTimer = 0.72f
            rafahAxeSmearPos = rafahPos + Vec3(sin(rafahYaw) * 0.92f, 1.18f, cos(rafahYaw) * 0.92f)
            rafahAxeSmearYaw = Math.toDegrees(rafahYaw.toDouble()).toFloat()
            val heavyHit = hitFraction >= 0.42f || action == BattleAction.CRITICAL || skill?.id == "rafah_6"
            hitStopTimer = max(hitStopTimer, if (skill?.id == "rafah_6") 0.185f else if (heavyHit) 0.155f else 0.105f)
            triggerImpactWave(target.entity.pos, 0.14f, 0.98f, 0.58f)
            val yDeg = Math.toDegrees(rafahYaw.toDouble()).toFloat()
            rafahAfterimages.add(RafahAfterimage(rafahPos, yDeg, 0.12f, 0.96f, 0.58f, 0.48f, 0.48f))
            screenShake = max(screenShake, if (skill?.id == "rafah_6") 1.25f else if (heavyHit) 1.05f else 0.74f)
        }
        if (!deferDamage && livingEnemySlots().isEmpty()) {
            pendingVictoryTransition = true
            victoryDelayTimer = 0.85f
        }
        emitHudSnapshot()
    }

    private fun updateRafahCombatAnimation(dt: Float, focusTarget: BattleEnemySlot?) {
        rafahHitFlash = (rafahHitFlash - dt * 4f).coerceAtLeast(0f)
        if (rafahKnockbackVel.lengthSq() > 0.001f) {
            rafahPos = BattleFormationGenerator.clampToBattleArena(rafahPos + rafahKnockbackVel * dt, 0.60f)
            rafahKnockbackVel = dampVec(rafahKnockbackVel, Vec3.ZERO, 8.5f, dt)
        }
        if (rafahDodgeTimer > 0f) {
            rafahDodgeTimer = (rafahDodgeTimer - dt).coerceAtLeast(0f)
            val p = 1f - (rafahDodgeTimer / ULTRA_DODGE_DURATION).coerceIn(0f, 1f)
            val eased = 1f - (1f - p) * (1f - p) * (1f - p)
            rafahDodgeOffset = (rafahDodgeFromPos - rafahDodgeToPos) * (1f - eased)
            rafahYaw = if (p < 0.55f) lerpAngle(rafahYaw, rafahDodgeDashYaw, 1f - exp(-22f * dt))
            else lerpAngle(rafahYaw, rafahDodgeAttackerYaw, 1f - exp(-14f * dt))
            if (rafahDodgeTimer <= 0f) {
                rafahDodgeOffset = Vec3.ZERO
                rafahYaw = rafahDodgeAttackerYaw
            }
        } else {
            rafahDodgeOffset = dampVec(rafahDodgeOffset, Vec3.ZERO, 16f, dt)
        }

        if (!rafahAttackActive) {
            rafahSlashAnimT = 0f
            rafahRedEyes = false
            rafahAxePlanted = false
            rafahAxeOnBack = false
            rafahCastingMpSpell = false
            rafahCastingSp = false
            rafahActiveMove = when {
                rafahHp <= 0 -> RafahAnimMove.KO
                rafahHurtTimer > 0f -> RafahAnimMove.HURT
                rafahDodgeTimer > 0f -> RafahAnimMove.DODGE_DASH
                battleFlow == BattleFlowState.OUTCOME_WIN -> {
                    if (battleVictoryResult?.leveledUp == true && victoryAnimElapsed < 1.28f) RafahAnimMove.VICTORY_LEVEL_UP
                    else RafahAnimMove.VICTORY_HOWL
                }
                rafahDefBuffTurns > 0 -> RafahAnimMove.GUARD
                else -> RafahAnimMove.COMBAT_STANCE
            }
            if (battleFlow == BattleFlowState.OUTCOME_WIN) {
                val didLevelUp = battleVictoryResult?.leveledUp == true
                if (didLevelUp && victoryAnimElapsed < 1.28f) {
                    val t = (victoryAnimElapsed / 1.28f).coerceIn(0f, 1f)
                    val f = ((t - 0.22f) / 0.52f).coerceIn(0f, 1f)
                    val ease = f * f * (3f - 2f * f)
                    rafahFlipXDeg = -360f * ease
                    rafahJumpY = sin(f * PI.toFloat()) * 1.48f
                    if (!rafahVictoryLandBurstDone && t >= 0.74f) {
                        rafahVictoryLandBurstDone = true
                        triggerImpactWave(rafahPos, 1.0f, 0.78f, 0.24f)
                        spawnBurst(rafahPos + Vec3(0f, 0.9f, 0f), 26, 1.0f, 0.78f, 0.26f)
                    }
                } else {
                    rafahFlipXDeg = 0f
                    rafahJumpY = damp(rafahJumpY, 0f, 12f, dt)
                    if (!rafahVictoryHowlBurstDone) {
                        rafahVictoryHowlBurstDone = true
                        spawnRisingAuraSparks(rafahPos, 0.45f, 0.78f, 1.0f, 22, 0.95f)
                        triggerImpactWave(rafahPos, 0.52f, 0.80f, 1.0f)
                        audioEngine?.playRafahHowl()
                    }
                }
                return
            }
            rafahJumpY = damp(rafahJumpY, 0f, 12f, dt)
            rafahSpinYDeg = damp(rafahSpinYDeg, 0f, 12f, dt)
            rafahFlipXDeg = damp(rafahFlipXDeg, 0f, 12f, dt)
            val dHome = (rafahHomePos - rafahPos).length()
            if (dHome > 0.14f && rafahDodgeTimer <= 0f) {
                rafahPos = dampVec(rafahPos, rafahHomePos, 7.6f, dt)
                rafahMoveSpeedNorm = damp(rafahMoveSpeedNorm, (dHome * 0.85f).coerceIn(0f, 0.95f), 10f, dt)
                rafahWalkPhase += dt * 11.4f
                if (rafahActiveMove == RafahAnimMove.COMBAT_STANCE) rafahActiveMove = RafahAnimMove.IDLE_OR_RUN
            } else {
                rafahMoveSpeedNorm = damp(rafahMoveSpeedNorm, 0f, 10f, dt)
            }
            if (rafahDodgeTimer <= 0f) {
                focusTarget?.let {
                    rafahYaw = lerpAngle(rafahYaw, yawFromDir(it.entity.pos.x - rafahPos.x, it.entity.pos.z - rafahPos.z), 1f - exp(-9f * dt))
                }
            }
            return
        }

        val target = rafahAttackTargetSlot?.takeIf { !it.isDefeated } ?: focusTarget
        if (target != null && target.slotId != rafahAttackTargetSlot?.slotId) {
            rafahAttackTargetSlot = target
            val standOff = target.entity.archetype.hitRadius + 1.35f
            val toRafah = (rafahPos - target.entity.pos).let {
                val d = hypot(it.x.toDouble(), it.z.toDouble()).toFloat()
                if (d > 0.05f) Vec3(it.x / d, 0f, it.z / d) else Vec3(-0.6f, 0f, 0.8f)
            }
            rafahAttackTargetPos = BattleFormationGenerator.clampToBattleArena(target.entity.pos + toRafah * standOff, 0.65f)
        }
        val sid = rafahAttackSkill?.id
        val isClawSkill = (sid == "rafah_2" || sid == "rafah_5")
        val isRafahMeleeMove = !rafahCastingMpSpell && sid != "rafah_4"

        when (rafahActMode) {
            ActorActMode.RUN_TO_TARGET -> {
                rafahAxeOnBack = (rafahRunStyle == 1)
                if (target != null) {
                    val standOff = target.entity.archetype.hitRadius + 1.35f
                    val toRafah = (rafahPos - target.entity.pos).let {
                        val d = hypot(it.x.toDouble(), it.z.toDouble()).toFloat()
                        if (d > 0.05f) Vec3(it.x / d, 0f, it.z / d) else Vec3(-0.6f, 0f, 0.8f)
                    }
                    rafahAttackTargetPos = BattleFormationGenerator.clampToBattleArena(target.entity.pos + toRafah * standOff, 0.65f)
                }
                val tPos = rafahAttackTargetPos
                val dx = tPos.x - rafahPos.x
                val dz = tPos.z - rafahPos.z
                val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat()
                rafahMoveSpeedNorm = 1.0f
                rafahWalkPhase += dt * (if (rafahRunStyle == 1) 13.8f else 10.6f)
                if (dist > 0.12f) {
                    val spd = if (rafahRunStyle == 1) 6.4f else 5.2f
                    val step = minOf(dist, spd * dt)
                    rafahPos = Vec3(rafahPos.x + dx / dist * step, 0f, rafahPos.z + dz / dist * step)
                    rafahYaw = lerpAngle(rafahYaw, yawFromDir(dx, dz), 1f - exp(-16f * dt))
                    rafahAfterimageAccum += dt
                    if (rafahAfterimageAccum >= 0.068f) {
                        rafahAfterimageAccum = 0f
                        val yDeg = Math.toDegrees(rafahYaw.toDouble()).toFloat()
                        if (rafahRunStyle == 1) {
                            rafahAfterimages.add(RafahAfterimage(rafahPos, yDeg, 0.24f, 0.96f, 0.68f, 0.36f, 0.36f))
                        } else {
                            rafahAfterimages.add(RafahAfterimage(rafahPos, yDeg, 0.14f, 0.92f, 0.54f, 0.38f, 0.38f))
                        }
                    }
                } else {
                    rafahAxeOnBack = false
                    rafahMoveSpeedNorm = 0f
                    rafahActMode = ActorActMode.STRIKE
                    rafahAttackElapsed = 0f
                    rafahAttackHitsDone = 0
                }
            }

            ActorActMode.STRIKE -> {
                if (isRafahMeleeMove && target != null &&
                    CombatHitRules.needsCloseDistanceForMelee(rafahPos, target.entity.pos, target.entity.archetype.hitRadius, extraMargin = 1.85f)
                ) {
                    // Close distance before swinging remaining melee strikes after a mid-combo target KO!
                    val standOff = target.entity.archetype.hitRadius + 1.35f
                    val toRafah = (rafahPos - target.entity.pos).let {
                        val d = hypot(it.x.toDouble(), it.z.toDouble()).toFloat()
                        if (d > 0.05f) Vec3(it.x / d, 0f, it.z / d) else Vec3(-0.6f, 0f, 0.8f)
                    }
                    val closeSpot = BattleFormationGenerator.clampToBattleArena(target.entity.pos + toRafah * standOff, 0.65f)
                    rafahAttackTargetPos = closeSpot
                    val cdx = closeSpot.x - rafahPos.x
                    val cdz = closeSpot.z - rafahPos.z
                    val cDist = hypot(cdx.toDouble(), cdz.toDouble()).toFloat()
                    if (cDist > 0.18f) {
                        val step = minOf(cDist, 8.2f * dt)
                        rafahPos = Vec3(rafahPos.x + (cdx / cDist) * step, 0f, rafahPos.z + (cdz / cDist) * step)
                        rafahYaw = lerpAngle(rafahYaw, yawFromDir(cdx, cdz), 1f - exp(-16f * dt))
                        rafahMoveSpeedNorm = 1.0f
                        rafahWalkPhase += dt * 13.8f
                        return
                    }
                }
                rafahAttackElapsed += dt
                val p = (rafahAttackElapsed / rafahAttackDuration.coerceAtLeast(0.4f)).coerceIn(0f, 1f)
                rafahSlashAnimT = p
                target?.let {
                    rafahYaw = lerpAngle(rafahYaw, yawFromDir(it.entity.pos.x - rafahPos.x, it.entity.pos.z - rafahPos.z), 1f - exp(-12f * dt))
                }
                if (isClawSkill && target != null) {
                    // Plant Esmeralda upright, sprinter crouch (0..0.22), explosive leg-driven crimson claw flurry with hitstop!
                    rafahRedEyes = true
                    rafahAxePlanted = true
                    if (p in 0.22f..0.88f) {
                        val dashP = ((p - 0.22f) / 0.66f).coerceIn(0f, 1f)
                        val goal = rafahAttackTargetPos
                        rafahPos = dampVec(rafahPos, goal, 11.5f, dt)
                        rafahMoveSpeedNorm = if (dashP < 0.25f) 1.0f else 0.25f
                        rafahWalkPhase += dt * 18f
                        if (sid == "rafah_5") {
                            rafahJumpY = if (dashP in 0.68f..0.94f) sin(((dashP - 0.68f) / 0.26f) * PI.toFloat()) * 1.15f else 0f
                        }
                        if (dashP < 0.72f) {
                            rafahAfterimageAccum += dt
                            if (rafahAfterimageAccum >= 0.042f) {
                                rafahAfterimageAccum = 0f
                                val yDeg = Math.toDegrees(rafahYaw.toDouble()).toFloat()
                                rafahAfterimages.add(RafahAfterimage(rafahPos, yDeg, 1.0f, 0.08f, 0.18f, 0.56f, 0.56f))
                            }
                        }
                        if (rafahAttackHitsDone == 0 && dashP >= 0.24f) {
                            rafahAttackHitsDone = 1
                            resolveRafahAttackImpact(0.24f, isClaw = true) // Right lunge rake + hitstop
                        } else if (rafahAttackHitsDone == 1 && dashP >= 0.46f) {
                            rafahAttackHitsDone = 2
                            resolveRafahAttackImpact(0.26f, isClaw = true) // Left cross rend + hitstop
                        } else if (rafahAttackHitsDone == 2 && dashP >= 0.72f) {
                            rafahAttackHitsDone = 3
                            resolveRafahAttackImpact(0.32f, isClaw = true) // Squat-spring double X-rip + heavy hitstop
                        } else if (sid == "rafah_5" && rafahAttackHitsDone == 3 && dashP >= 0.90f) {
                            rafahAttackHitsDone = 4
                            resolveRafahAttackImpact(0.38f, isClaw = true) // Pounce finisher + big hitstop
                        }
                    } else if (p >= 0.92f && rafahAttackHitsDone < 5) {
                        rafahAttackHitsDone = 5
                        rafahJumpY = 0f
                        flushDeferredRafahHits()
                    }
                } else if (sid == "rafah_4") {
                    // Rugido do Alfa: Party ATK buff!
                    rafahCastingSp = true
                    if (rafahAttackHitsDone == 0 && p >= 0.42f) {
                        rafahAttackHitsDone = 1
                        heroAtkBuffTurns = maxOf(heroAtkBuffTurns, 3)
                        linaAtkBuffTurns = maxOf(linaAtkBuffTurns, 3)
                        rafahAtkBuffTurns = maxOf(rafahAtkBuffTurns, 3)
                        spawnRisingAuraSparks(heroPos, 0.18f, 0.95f, 0.62f, 18, 0.9f)
                        if (linaInBattle) spawnRisingAuraSparks(linaPos, 0.18f, 0.95f, 0.62f, 18, 0.9f)
                        spawnRisingAuraSparks(rafahPos, 0.18f, 0.95f, 0.62f, 26, 1.2f)
                        triggerImpactWave(rafahPos, 0.18f, 0.95f, 0.62f)
                        screenShake = max(screenShake, 0.45f)
                        audioEngine?.playSkillSfx("rafah_4", null, 1)
                    }
                } else if (sid == "rafah_6") {
                    // Juízo da Esmeralda (Ultimate AoE) — colossal Escanor slow overhead hoist -> crushing emerald pillar!
                    if (p in 0.10f..0.66f) {
                        rafahAfterimageAccum += dt
                        if (rafahAfterimageAccum >= 0.090f) {
                            rafahAfterimageAccum = 0f
                            spawnRisingAuraSparks(rafahPos, 0.14f, 0.98f, 0.60f, 10, 0.78f)
                            val yDeg = Math.toDegrees(rafahYaw.toDouble()).toFloat()
                            rafahAfterimages.add(RafahAfterimage(rafahPos, yDeg, 0.12f, 0.98f, 0.62f, 0.44f, 0.44f))
                        }
                    }
                    if (rafahAttackHitsDone == 0 && p >= 0.70f) {
                        rafahAttackHitsDone = 1
                        rafahAxeSmearTiltX = 58f; rafahAxeSmearTiltZ = 0f; rafahAxeSmearScale = 3.15f
                        rafahEmeraldPillarTimer = 1.45f
                        rafahEmeraldPillarPos = target?.entity?.pos ?: Vec3.ZERO
                        resolveRafahAttackImpact(0.62f, isClaw = false)
                    } else if (rafahAttackHitsDone == 1 && p >= 0.85f) {
                        rafahAttackHitsDone = 2
                        rafahAxeSmearTiltX = 8f; rafahAxeSmearTiltZ = 0f; rafahAxeSmearScale = 3.4f
                        resolveRafahAttackImpact(0.50f, isClaw = false)
                    } else if (rafahAttackHitsDone == 2 && p >= 0.95f) {
                        rafahAttackHitsDone = 3
                        flushDeferredRafahHits()
                    }
                } else if (rafahCastingMpSpell) {
                    // MP Spell with Esmeralda planted upright beside Rafah — full 3D spell choreography matching Hero & Lina!
                    val spell = rafahAttackSkill
                    activeSpellAnimT = p
                    if (spell != null && rafahAttackHitsDone == 0 && p >= 0.58f) {
                        rafahAttackHitsDone = 1
                        activeSpellBurstTime = if (spell.grade >= 3) 1.25f else 1.05f
                        audioEngine?.playSkillSfx(spell.id, spell.elements.firstOrNull(), spell.grade)
                        if (spell.buffType != null) {
                            when (spell.buffType) {
                                BuffType.ATK_UP -> { rafahAtkBuffTurns = 3; battleBannerText = "Rafah: +ATQ!" }
                                BuffType.DEF_UP -> { rafahDefBuffTurns = 3; battleBannerText = "Rafah: +DEF!" }
                                BuffType.SPD_UP -> { rafahSpdBuffTurns = 3; battleBannerText = "Rafah: +VEL!" }
                                BuffType.HEAL -> {
                                    val healAmt = (spell.healHp.coerceAtLeast(45) * 1.15f).toInt()
                                    rafahHp = (rafahHp + healAmt).coerceAtMost(rafahMaxHp)
                                    battleLastDamageText = "+$healAmt PV"
                                    battleLastDamageToEnemy = false
                                }
                            }
                            val col = chargeColorForSkill(spell, rafahAttackAction)
                            spawnRisingAuraSparks(rafahPos, col.first, col.second, col.third, 20, 0.92f)
                        } else {
                            if (spell.healHp > 0) {
                                rafahHp = (rafahHp + spell.healHp).coerceAtMost(rafahMaxHp)
                            }
                            resolveRafahAttackImpact(1.0f, isClaw = false)
                        }
                        if (spell.grade >= 3) {
                            screenShake = max(screenShake, 0.85f)
                            hitStopTimer = 0.06f
                        }
                    } else if (rafahAttackHitsDone == 1 && p >= 0.92f) {
                        rafahAttackHitsDone = 2
                        flushDeferredRafahHits()
                    }
                } else if (rafahAttackSkill == null && rafahAttackAction != BattleAction.CRITICAL) {
                    // Normal 3-hit heavy Esmeralda axe combo: fire each hit strictly AFTER its swing reaches blade contact!
                    if (rafahAttackHitsDone == 0 && p >= 0.25f) {
                        rafahAttackHitsDone = 1
                        rafahAxeSmearTiltX = 16f; rafahAxeSmearTiltZ = 24f; rafahAxeSmearScale = 2.2f
                        resolveRafahAttackImpact(0.30f, isClaw = false)
                    } else if (rafahAttackHitsDone == 1 && p >= 0.57f) {
                        rafahAttackHitsDone = 2
                        rafahAxeSmearTiltX = 12f; rafahAxeSmearTiltZ = -78f; rafahAxeSmearScale = 2.45f
                        resolveRafahAttackImpact(0.32f, isClaw = false)
                    } else if (rafahAttackHitsDone == 2 && p >= 0.90f) {
                        rafahAttackHitsDone = 3
                        rafahAxeSmearTiltX = 76f; rafahAxeSmearTiltZ = 0f; rafahAxeSmearScale = 2.85f
                        resolveRafahAttackImpact(0.48f, isClaw = false)
                    }
                } else if (sid == "rafah_1") {
                    // Fenda Esmeralda: heavy ground drag -> brutal uppercut -> follow-up slam!
                    if (rafahAttackHitsDone == 0 && p >= 0.56f) {
                        rafahAttackHitsDone = 1
                        rafahAxeSmearTiltX = 12f; rafahAxeSmearTiltZ = 20f; rafahAxeSmearScale = 2.75f
                        resolveRafahAttackImpact(0.48f, isClaw = false)
                    } else if (rafahAttackHitsDone == 1 && p >= 0.85f) {
                        rafahAttackHitsDone = 2
                        rafahAxeSmearTiltX = 80f; rafahAxeSmearTiltZ = -10f; rafahAxeSmearScale = 2.95f
                        resolveRafahAttackImpact(0.58f, isClaw = false)
                    } else if (rafahAttackHitsDone == 2 && p >= 0.95f) {
                        rafahAttackHitsDone = 3
                        flushDeferredRafahHits()
                    }
                } else if (sid == "rafah_3") {
                    // Sentença Esmeralda: crouch coil -> huge leap arch -> crushing overhead slam!
                    rafahJumpY = if (p in 0.24f..0.72f) sin(((p - 0.24f) / 0.48f) * PI.toFloat()) * 2.25f else 0f
                    if (rafahAttackHitsDone == 0 && p >= 0.72f) {
                        rafahAttackHitsDone = 1
                        rafahAxeSmearTiltX = 82f; rafahAxeSmearTiltZ = 0f; rafahAxeSmearScale = 3.05f
                        resolveRafahAttackImpact(0.65f, isClaw = false)
                    } else if (rafahAttackHitsDone == 1 && p >= 0.86f) {
                        rafahAttackHitsDone = 2
                        rafahAxeSmearTiltX = 76f; rafahAxeSmearTiltZ = 0f; rafahAxeSmearScale = 2.85f
                        resolveRafahAttackImpact(0.45f, isClaw = false)
                    } else if (rafahAttackHitsDone == 2 && p >= 0.95f) {
                        rafahAttackHitsDone = 3
                        flushDeferredRafahHits()
                    }
                } else {
                    // Heavy Critical: Escanor slow overhead hoist -> devastating downward drop!
                    if (rafahAttackHitsDone == 0 && p >= 0.75f) {
                        rafahAttackHitsDone = 1
                        rafahAxeSmearTiltX = 58f; rafahAxeSmearTiltZ = 8f; rafahAxeSmearScale = 2.95f
                        resolveRafahAttackImpact(1.0f, isClaw = false)
                    }
                }

                if (p >= 1f) {
                    rafahJumpY = 0f
                    rafahSlashAnimT = 0f
                    rafahRedEyes = false
                    rafahAxePlanted = false
                    rafahCastingMpSpell = false
                    rafahCastingSp = false
                    if (activeSpellSkill == rafahAttackSkill && activeSpellBurstTime <= 0.05f) {
                        activeSpellSkill = null
                    }
                    rafahActMode = ActorActMode.RETREAT_RUN
                }
            }

            ActorActMode.RETREAT_RUN -> {
                rafahAxeOnBack = (rafahRunStyle == 1)
                val dx = rafahRetreatDestPos.x - rafahPos.x
                val dz = rafahRetreatDestPos.z - rafahPos.z
                val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat()
                if (dist > 0.18f) {
                    rafahMoveSpeedNorm = 0.96f
                    rafahWalkPhase += dt * (if (rafahRunStyle == 1) 13.4f else 10.6f)
                    val step = minOf(dist, 6.2f * dt)
                    rafahPos = Vec3(rafahPos.x + dx / dist * step, 0f, rafahPos.z + dz / dist * step)
                    rafahYaw = lerpAngle(rafahYaw, yawFromDir(dx, dz), 1f - exp(-15f * dt))
                } else {
                    rafahAxeOnBack = false
                    rafahMoveSpeedNorm = 0f
                    rafahAttackActive = false
                    rafahActMode = ActorActMode.NONE
                    rafahSlashAnimT = 0f
                    rafahActionTimer = 0f
                    rafahActiveMove = RafahAnimMove.COMBAT_STANCE
                    if (rafahAtkBuffTurns > 0) rafahAtkBuffTurns--
                    if (rafahDefBuffTurns > 0) rafahDefBuffTurns--
                    if (rafahSpdBuffTurns > 0) rafahSpdBuffTurns--
                    focusTarget?.let {
                        rafahYaw = yawFromDir(it.entity.pos.x - rafahPos.x, it.entity.pos.z - rafahPos.z)
                    }
                }
            }

            else -> {
                rafahAttackActive = false
                rafahActMode = ActorActMode.NONE
            }
        }
    }

    private fun queuePlayerCommand(action: BattleAction) {
        if (battleFlow != BattleFlowState.PLAYER_COMMAND || pendingFleeTransition || battleTransitionTimer > 0f) return
        if (action == BattleAction.FLEE) {
            executeBattleFlee()
            return
        }
        ensureValidTarget()
        val target = selectedEnemySlot() ?: return
        if (activeCommandActor == PartyActor.LINA && linaInBattle) {
            when (action) {
                BattleAction.GUARD -> {
                    linaDefBuffTurns = 2
                    linaGuardGlow = 1.0f
                    linaActiveMove = LinaAnimMove.GUARD
                    linaSp = (linaSp + 18).coerceAtMost(linaMaxSp)
                    linaIp = 0f
                    battleBannerText = "Lina ergue a Tesoura Gigante (+18 SP)!"
                    audioEngine?.playGuard()
                    activeCommandActor = PartyActor.HERO
                    battleFlow = BattleFlowState.RUNNING_IP
                    onPartyNonAttackActionAgainstDummy()
                    emitHudSnapshot()
                }
                BattleAction.SPECIAL -> {
                    val sp = RpgCatalog.linaSkills.firstOrNull { it.resource == SkillResource.SP && (debugInfiniteMpSp || linaSp >= it.cost) }
                    if (sp != null) queueLinaSkill(sp, target)
                    else performLinaAttack(BattleAction.COMBO, null, target)
                }
                BattleAction.MAGIC -> {
                    val ls = linaStatsSnapshot()
                    val mp = RpgCatalog.mpSkills.firstOrNull { RpgCatalog.isSkillUnlocked(it, ls) && (debugInfiniteMpSp || linaMp >= it.cost) }
                    if (mp != null) queueLinaSkill(mp, target)
                    else performLinaAttack(BattleAction.COMBO, null, target)
                }
                else -> performLinaAttack(action, null, target)
            }
            return
        }
        if (activeCommandActor == PartyActor.RAFAH && rafahInBattle) {
            when (action) {
                BattleAction.GUARD -> {
                    rafahDefBuffTurns = 2
                    rafahGuardGlow = 1.0f
                    rafahActiveMove = RafahAnimMove.GUARD
                    rafahSp = (rafahSp + 20).coerceAtMost(rafahMaxSp)
                    rafahIp = 0f
                    battleBannerText = "Rafah firma Esmeralda no chão (+20 SP)!"
                    audioEngine?.playGuard()
                    activeCommandActor = PartyActor.HERO
                    battleFlow = BattleFlowState.RUNNING_IP
                    onPartyNonAttackActionAgainstDummy()
                    emitHudSnapshot()
                }
                BattleAction.SPECIAL -> {
                    val sp = RpgCatalog.rafahSkills.firstOrNull { it.resource == SkillResource.SP && (debugInfiniteMpSp || rafahSp >= it.cost) }
                    if (sp != null) queueRafahSkill(sp, target)
                    else performRafahAttack(BattleAction.COMBO, null, target)
                }
                BattleAction.MAGIC -> {
                    val rs = rafahStatsSnapshot()
                    val mp = RpgCatalog.mpSkills.firstOrNull { RpgCatalog.isSkillUnlocked(it, rs) && (debugInfiniteMpSp || rafahMp >= it.cost) }
                    if (mp != null) queueRafahSkill(mp, target)
                    else performRafahAttack(BattleAction.COMBO, null, target)
                }
                else -> performRafahAttack(action, null, target)
            }
            return
        }
        if (action == BattleAction.SPECIAL) {
            val defaultSp = RpgCatalog.spSkills.firstOrNull { RpgCatalog.isSkillUnlocked(it, stats) && (debugInfiniteMpSp || stats.fury >= it.cost) }
            if (defaultSp == null) {
                battleBannerText = "SP insuficiente para técnicas da arma"
                emitHudSnapshot(); return
            }
            queuePlayerSkill(defaultSp.id)
            return
        }
        if (action == BattleAction.MAGIC) {
            val defaultMp = RpgCatalog.mpSkills.firstOrNull { RpgCatalog.isSkillUnlocked(it, stats) && (debugInfiniteMpSp || stats.mp >= it.cost) }
            if (defaultMp == null) {
                battleBannerText = "MP insuficiente para magias"
                emitHudSnapshot(); return
            }
            queuePlayerSkill(defaultMp.id)
            return
        }
        if (action == BattleAction.POTION && stats.potions <= 0) {
            battleBannerText = "Sem elixires!"
            emitHudSnapshot(); return
        }
        if (action == BattleAction.COMBO || action == BattleAction.CRITICAL) {
            // Normal & Critical physical attacks NEVER stop the battlefield — sprint & fight live!
            battleComboCount = 0
            battleComboDamage = 0
            heroQueuedSkill = null
            heroQueuedAction = action
            heroIp = IP_ACT_POINT
            battleBannerText = if (action == BattleAction.CRITICAL) {
                "Crítico em ${target.displayName}!"
            } else {
                "Combo em ${target.displayName}!"
            }
            startHeroNormalAttack(action, target)
            return
        }
        battleComboCount = 0
        battleComboDamage = 0
        heroQueuedSkill = null
        heroQueuedAction = action
        battleBannerText = "Carregando ${action.displayName}..."
        arenaPhaseHint = "Correndo em posição..."
        battleFlow = BattleFlowState.RUNNING_IP
        audioEngine?.playUiSelect()
        emitHudSnapshot()
    }

    private fun queuePlayerSkill(skillId: String) {
        if (battleFlow != BattleFlowState.PLAYER_COMMAND) return
        ensureValidTarget()
        val target = selectedEnemySlot() ?: return
        val skill = RpgCatalog.skillById(skillId) ?: return
        if (activeCommandActor == PartyActor.LINA && linaInBattle) {
            if (!RpgCatalog.isSkillUnlocked(skill, linaStatsSnapshot())) {
                battleBannerText = "Habilidade ainda bloqueada para Lina"
                emitHudSnapshot(); return
            }
            if (!debugInfiniteMpSp && skill.resource == SkillResource.SP && linaSp < skill.cost) {
                battleBannerText = "SP de Lina insuficiente (${skill.cost})"
                emitHudSnapshot(); return
            }
            if (!debugInfiniteMpSp && skill.resource == SkillResource.MP && linaMp < skill.cost) {
                battleBannerText = "MP de Lina insuficiente (${skill.cost})"
                emitHudSnapshot(); return
            }
            queueLinaSkill(skill, target)
            return
        }
        if (activeCommandActor == PartyActor.RAFAH && rafahInBattle) {
            if (!RpgCatalog.isSkillUnlocked(skill, rafahStatsSnapshot())) {
                battleBannerText = "Habilidade ainda bloqueada para Rafah"
                emitHudSnapshot(); return
            }
            if (!debugInfiniteMpSp && skill.resource == SkillResource.SP && rafahSp < skill.cost) {
                battleBannerText = "SP de Rafah insuficiente (${skill.cost})"
                emitHudSnapshot(); return
            }
            if (!debugInfiniteMpSp && skill.resource == SkillResource.MP && rafahMp < skill.cost) {
                battleBannerText = "MP de Rafah insuficiente (${skill.cost})"
                emitHudSnapshot(); return
            }
            queueRafahSkill(skill, target)
            return
        }
        if (!RpgCatalog.isSkillUnlocked(skill, stats)) return
        if (!debugInfiniteMpSp && skill.resource == SkillResource.SP && stats.fury < skill.cost) {
            battleBannerText = "SP insuficiente (${skill.cost})"
            emitHudSnapshot(); return
        }
        if (!debugInfiniteMpSp && skill.resource == SkillResource.MP && stats.mp < skill.cost) {
            battleBannerText = "MP insuficiente (${skill.cost})"
            emitHudSnapshot(); return
        }
        battleComboCount = 0
        battleComboDamage = 0
        heroQueuedSkill = skill
        heroQueuedAction = if (skill.resource == SkillResource.SP) BattleAction.SPECIAL else BattleAction.MAGIC
        val stars = stats.starsOf(skill)
        val starTag = if (stars > 0) " ${"★".repeat(stars)}" else ""
        if (skill.resource == SkillResource.SP && stars >= RpgCatalog.MAX_STARS) {
            // SP 5★ is INSTANT: zero ACT wait — immediately sprint/execute while everyone on IP bar stops!
            heroIp = IP_ACT_POINT
            battleBannerText = "${skill.name}$starTag — Instantâneo!"
            audioEngine?.playUiSelect()
            beginHeroActExecution(BattleAction.SPECIAL, target)
            return
        }
        battleBannerText = if (skill.resource == SkillResource.MP && stars >= RpgCatalog.MAX_STARS) {
            "Conjurando ${skill.name}$starTag (Quase Inst.)!"
        } else {
            "Carregando ${skill.name}$starTag..."
        }
        arenaPhaseHint = if (skill.resource == SkillResource.SP) "Técnica da arma!" else "Conjurando elementos..."
        battleFlow = BattleFlowState.RUNNING_IP
        audioEngine?.playActorCastVoice(PartyActor.HERO, isSp = skill.resource == SkillResource.SP)
        emitHudSnapshot()
    }

    /** Queues a Lina SP/MP skill through the exact same IP ACT cast timer & star scaling as the Hero. */
    private fun queueLinaSkill(skill: SkillDef, target: BattleEnemySlot) {
        if (linaAttackActive || linaActMode != ActorActMode.NONE || linaHp <= 0) return
        val ls = linaStatsSnapshot()
        val stars = ls.starsOf(skill)
        val starTag = if (stars > 0) " ${"★".repeat(stars)}" else ""
        if (skill.resource == SkillResource.SP && stars >= RpgCatalog.MAX_STARS) {
            // SP 5★ is instant just like the Hero!
            linaIp = IP_ACT_POINT
            battleBannerText = "Lina: ${skill.name}$starTag — Instantâneo!"
            audioEngine?.playUiSelect()
            performLinaAttack(null, skill, target)
            return
        }
        linaPendingSkill = skill
        linaPendingAction = if (skill.resource == SkillResource.SP) BattleAction.SPECIAL else BattleAction.MAGIC
        linaPendingTargetSlotId = target.slotId
        linaIp = maxOf(linaIp, IP_COM_POINT)
        battleBannerText = if (skill.resource == SkillResource.MP && stars >= RpgCatalog.MAX_STARS) {
            "Lina conjurando ${skill.name}$starTag (Quase Inst.)!"
        } else {
            "Lina carregando ${skill.name}$starTag..."
        }
        arenaPhaseHint = if (skill.resource == SkillResource.SP) "Técnica da Lina!" else "Lina conjurando..."
        activeCommandActor = PartyActor.HERO
        battleFlow = BattleFlowState.RUNNING_IP
        audioEngine?.playActorCastVoice(PartyActor.LINA, isSp = skill.resource == SkillResource.SP)
        emitHudSnapshot()
    }

    /** Queues a Rafah SP/MP skill through the exact same IP ACT cast timer & star scaling as the Hero and Lina. */
    private fun queueRafahSkill(skill: SkillDef, target: BattleEnemySlot) {
        if (rafahAttackActive || rafahActMode != ActorActMode.NONE || rafahHp <= 0) return
        val rs = rafahStatsSnapshot()
        val stars = rs.starsOf(skill)
        val starTag = if (stars > 0) " ${"★".repeat(stars)}" else ""
        if (skill.resource == SkillResource.SP && stars >= RpgCatalog.MAX_STARS) {
            // SP 5★ is instant just like the Hero & Lina!
            rafahIp = IP_ACT_POINT
            battleBannerText = "Rafah: ${skill.name}$starTag — Instantâneo!"
            audioEngine?.playUiSelect()
            performRafahAttack(null, skill, target)
            return
        }
        rafahPendingSkill = skill
        rafahPendingAction = if (skill.resource == SkillResource.SP) BattleAction.SPECIAL else BattleAction.MAGIC
        rafahPendingTargetSlotId = target.slotId
        rafahIp = maxOf(rafahIp, IP_COM_POINT)
        battleBannerText = if (skill.resource == SkillResource.MP && stars >= RpgCatalog.MAX_STARS) {
            "Rafah conjurando ${skill.name}$starTag (Quase Inst.)!"
        } else {
            "Rafah carregando ${skill.name}$starTag..."
        }
        arenaPhaseHint = if (skill.resource == SkillResource.SP) "Técnica de Rafah!" else "Rafah conjurando..."
        activeCommandActor = PartyActor.HERO
        battleFlow = BattleFlowState.RUNNING_IP
        audioEngine?.playActorCastVoice(PartyActor.RAFAH, isSp = skill.resource == SkillResource.SP)
        emitHudSnapshot()
    }

    /**
     * Moves the hero fluidly across the wide open circular battle arena with smooth steering & dust trail.
     */
    private fun steerHeroToward(target: Vec3, speed: Float, arriveDist: Float, dt: Float): Boolean {
        val diff = Vec3(target.x - heroPos.x, 0f, target.z - heroPos.z)
        val dist = diff.length()
        if (dist <= arriveDist) {
            heroVel = dampVec(heroVel, Vec3.ZERO, 16f, dt)
            heroGroundSpeed = heroVel.length()
            heroMoveSpeedNorm = damp(heroMoveSpeedNorm, 0f, 12f, dt)
            return true
        }
        val dir = diff * (1f / dist)
        val targetVel = dir * speed.coerceAtMost(dist * 7.5f + 1.2f)
        heroVel = dampVec(heroVel, targetVel, 14f, dt)
        heroPos = BattleFormationGenerator.clampToBattleArena(heroPos + heroVel * dt, 0.56f)
        heroGroundSpeed = heroVel.length()
        heroMoveSpeedNorm = (heroGroundSpeed / 6.2f).coerceIn(0f, 1.3f)
        heroYaw = lerpAngle(heroYaw, yawFromDir(dir.x, dir.z), 1f - exp(-14f * dt))
        advanceWalkCycleAndDust(heroGroundSpeed, dt)
        return false
    }

    private fun steerMonsterToward(slot: BattleEnemySlot, target: Vec3, speed: Float, arriveDist: Float, dt: Float): Boolean {
        val enemy = slot.entity
        val diff = Vec3(target.x - enemy.pos.x, 0f, target.z - enemy.pos.z)
        val dist = diff.length()
        if (dist <= arriveDist) {
            slot.runSpeedNorm = damp(slot.runSpeedNorm, 0f, 10f, dt)
            slot.stuckTimer = 0f
            return true
        }
        val dir = diff * (1f / dist)
        val step = dir * (speed.coerceAtMost(dist * 4.5f + 0.35f) * dt)
        val otherEnemies = battleEnemies
            .filter { it.slotId != slot.slotId && !it.isDefeated }
            .map { it.entity.pos to it.entity.archetype.hitRadius }
        enemy.pos = BattleFormationGenerator.resolveArenaSeparation(
            pos = enemy.pos + step,
            entityRadius = enemy.archetype.hitRadius,
            others = otherEnemies,
        )
        slot.stuckTimer = 0f
        enemy.yaw = lerpAngle(enemy.yaw, yawFromDir(dir.x, dir.z), 1f - exp(-10f * dt))
        enemy.animPhase += dt * (2.6f + speed * 0.72f)
        slot.runSpeedNorm = damp(slot.runSpeedNorm, 1f, 8f, dt)
        if (globalTime - slot.lastDustTime > 0.16f) {
            slot.lastDustTime = globalTime
            spawnDust(enemy.pos + Vec3(0f, 0.08f, 0f), 2, 0.45f, 0.42f, 0.36f)
        }
        return false
    }

    private fun applyKnockbackPhysics(dt: Float) {
        if (heroKnockbackVel.lengthSq() > 0.01f) {
            heroPos = BattleFormationGenerator.clampToBattleArena(heroPos + heroKnockbackVel * dt, 0.56f)
            heroKnockbackVel = dampVec(heroKnockbackVel, Vec3.ZERO, 6.5f, dt)
            if (heroKnockbackVel.length() > 1.8f && (globalTime * 30f).toInt() % 3 == 0) {
                spawnDust(heroPos + Vec3(0f, 0.1f, 0f), 2, 0.65f, 0.55f, 0.42f)
            }
        }
        for (slot in battleEnemies) {
            if (slot.knockbackVel.lengthSq() > 0.01f) {
                slot.entity.pos = BattleFormationGenerator.clampToBattleArena(
                    slot.entity.pos + slot.knockbackVel * dt,
                    slot.entity.archetype.hitRadius,
                )
                slot.knockbackVel = dampVec(slot.knockbackVel, Vec3.ZERO, 5.8f, dt)
                if (slot.knockbackVel.length() > 1.8f && (globalTime * 30f).toInt() % 3 == 0) {
                    spawnDust(slot.entity.pos + Vec3(0f, 0.12f, 0f), 2, 0.72f, 0.55f, 0.38f)
                }
            }
            // Gently settle air-lifted enemies back to ground once wind/launch ends
            val holdLift = (heroQueuedAction == BattleAction.MAGIC &&
                (activeSpellSkill?.id == "mp1_wind" || activeSpellSkill?.id == "mp2_cyclone") &&
                activeSpellAnimT in 0.28f..0.61f) ||
                (heroQueuedAction == BattleAction.SPECIAL && heroQueuedSkill?.id == "sp_5" && battleFlow == BattleFlowState.HERO_ACTING && actorSubState == ActorMoveSubState.STRIKE)
            if (!holdLift && slot.airLiftY > 0.005f) {
                slot.airLiftY = damp(slot.airLiftY, 0f, 8.2f, dt)
                if (slot.airLiftY < 0.02f) slot.airLiftY = 0f
            }
        }
    }

    private fun tickDefeatedEnemyDissolves(dt: Float) {
        for (slot in battleEnemies) {
            if (slot.deathTimer > 0f) {
                val dur = if (slot.isBossPart) 2.4f else enemyDeathDuration
                slot.deathTimer = (slot.deathTimer - dt).coerceAtLeast(0f)
                val p = (1f - slot.deathTimer / dur).coerceIn(0f, 1f)
                // Smoothly collapse and shrink while crumbling into archetype-colored low-poly shards!
                slot.entity.defeatScale = if (p < 0.42f) 1f else (1f - (p - 0.42f) / 0.58f).coerceIn(0f, 1f)
                if (p >= 0.30f && !slot.deathDustSpawned) {
                    slot.deathDustSpawned = true
                    spawnDust(slot.entity.pos + Vec3(0f, 0.10f, 0f), 20, 0.65f, 0.52f, 0.38f)
                    spawnMonsterDisintegrateChunks(slot.entity.pos, slot.entity.archetype)
                    val elemCol = chargeColorForEnemy(slot)
                    triggerImpactWave(slot.entity.pos, elemCol.first, elemCol.second, elemCol.third)
                    screenShake = max(screenShake, 0.36f)
                }
                if (p >= 0.36f && !slot.dissolveDropSpawned) {
                    slot.dissolveDropSpawned = true
                    // Visually eject the monster's EXACT meaningful 3D drop icon + coin onto the ground!
                    val exactDropId = commonDropIdForArchetype(slot.entity.archetype)
                    val dropKind = exactDropId?.let { dropKindForItemId(it) } ?: dropKindForArchetype(slot.entity.archetype)
                    if (dropKind != null) {
                        battleDissolveDrops.add(
                            GroundDropEntity(
                                id = nextDropId++,
                                zone = worldZone,
                                kind = dropKind,
                                itemId = exactDropId,
                                label = exactDropId?.let { RpgCatalog.dropsMeta[it]?.name } ?: "",
                                pos = slot.entity.pos + Vec3(0f, 0.78f, 0f),
                                vel = Vec3((hashFloat(slot.slotId * 13 + 3) - 0.5f) * 2.6f, 5.2f, (hashFloat(slot.slotId * 29 + 7) - 0.5f) * 2.6f),
                                targetGroundY = 0f,
                            ),
                        )
                        battleDissolveDrops.add(
                            GroundDropEntity(
                                id = nextDropId++,
                                zone = worldZone,
                                kind = DropKind.COIN,
                                itemId = null,
                                label = "",
                                pos = slot.entity.pos + Vec3(0f, 0.68f, 0f),
                                vel = Vec3((hashFloat(slot.slotId * 37 + 5) - 0.5f) * 3.0f, 4.6f, (hashFloat(slot.slotId * 41 + 3) - 0.5f) * 3.0f),
                                targetGroundY = 0f,
                            ),
                        )
                        // If Spectral Wolf rolls the Glândula de Gelo, let the player see the glowing crystal pop out right away!
                        if (slot.entity.archetype == MonsterArchetype.SPECTRAL_WOLF && !stats.hasIceGland && !stats.hasDoorKey && !battleHadIceGlandDropThisFight) {
                            val aliveWolvesBefore = monsters.count { it.alive && it.archetype == MonsterArchetype.SPECTRAL_WOLF }
                            val chance = computeIceGlandDropChance(aliveWolvesBefore, initialSpectralWolves)
                            if (Random.nextFloat() <= chance) {
                                battleHadIceGlandDropThisFight = true
                                battleDissolveDrops.add(
                                    GroundDropEntity(
                                        id = nextDropId++,
                                        zone = worldZone,
                                        kind = DropKind.ICE_GLAND,
                                        itemId = RpgCatalog.DROP_ICE_GLAND_ID,
                                        label = "Glândula de Gelo",
                                        isIceGland = true,
                                        pos = slot.entity.pos + Vec3(0f, 0.88f, 0f),
                                        vel = Vec3(0.4f, 6.0f, 1.3f),
                                        targetGroundY = 0f,
                                    ),
                                )
                            }
                        }
                    }
                }
                if (p >= 0.34f && (globalTime * 48f).toInt() % 2 == 0) {
                    val col = chargeColorForEnemy(slot)
                    spawnBurst(slot.entity.pos + Vec3(0f, 0.32f + p * 0.9f, 0f), 6, col.first, col.second, col.third)
                }
                if (slot.deathTimer <= 0f) {
                    slot.entity.defeatScale = 0f
                    slot.entity.alive = false
                }
            }
        }
    }

    private fun tickEnemyIpTimers(dt: Float, excludeSlotId: Int? = null) {
        for (slot in battleEnemies) {
            if (slot.isDefeated || slot.slotId == excludeSlotId) continue
            if (slot.isBusyWithNormalAction) continue
            if (slot.entity.archetype == MonsterArchetype.STRAW_DUMMY) {
                // Straw Dummy ignores incapacitation/stun so Cura Total can ALWAYS fire!
                if (slot.stunTurns > 0) {
                    slot.stunTurns = 0
                    slot.stunTimer = 0f
                }
                if (slot.ipStallTimer > 0f) slot.ipStallTimer = 0f
                if (slot.actMode == ActorActMode.MISS_STUN) {
                    slot.actMode = ActorActMode.NONE
                    slot.missStunIndicator = false
                }
                if (slot.ip < IP_ACT_POINT) {
                    slot.ip = (slot.ip + slot.ipSpeed * dt).coerceAtMost(IP_ACT_POINT)
                }
            } else if (slot.stunTurns > 0) {
                // Enemy is stunned (e.g., Lina's dropkick finisher) — freeze IP & lose 1 turn cleanly!
                slot.stunTimer = (slot.stunTimer - dt).coerceAtLeast(0f)
                if (slot.stunTimer <= 0f) {
                    slot.stunTurns = (slot.stunTurns - 1).coerceAtLeast(0)
                    if (slot.stunTurns <= 0) {
                        slot.queuedActionLabel = if (slot.isBossPart) "Golpe" else "Investida"
                    } else {
                        slot.stunTimer = 3.0f
                    }
                }
            } else if (!CombatHitRules.shouldAdvanceIp(slot.hurtTimer, slot.ipStallTimer, slot.stunTurns)) {
                if (slot.ipStallTimer > 0f && slot.hurtTimer <= 0f) {
                    slot.ipStallTimer = (slot.ipStallTimer - dt).coerceAtLeast(0f)
                }
            } else if (slot.ip < IP_ACT_POINT) {
                val spdBoost = if (slot.spdBuffTurns > 0) 1.45f else 1.0f
                val baseRate = if (slot.ip >= IP_COM_POINT && (slot.queuedIsSkill || slot.isBossPart)) slot.queuedActSpeed else slot.ipSpeed
                slot.ip = (slot.ip + baseRate * spdBoost * dt).coerceAtMost(IP_ACT_POINT)
            }
            val isWolf = slot.entity.archetype == MonsterArchetype.STALKER || slot.entity.archetype == MonsterArchetype.SPECTRAL_WOLF
            val phaseSpeed = when {
                slot.stunTurns > 0 -> 1.15f
                slot.hurtTimer > 0f -> 1.0f
                slot.isChargingAct -> 4.0f
                isWolf -> 3.6f
                else -> 2.4f
            }
            slot.entity.animPhase += dt * phaseSpeed
        }
    }

    private fun heroEffectiveIpSpeed(): Float =
        heroIpSpeed * if (heroSpdBuffTurns > 0) 1.45f else 1.0f

    private fun pickDodgeDestination(
        oldPos: Vec3,
        fromAttackerPos: Vec3,
        lateralDist: Float,
        entityRadius: Float,
        preferredSign: Float,
    ): Pair<Vec3, Float> {
        val toDef = Vec3(oldPos.x - fromAttackerPos.x, 0f, oldPos.z - fromAttackerPos.z)
        val fwd = if (toDef.lengthSq() > 0.001f) toDef.normalized() else Vec3(0f, 0f, 1f)
        val perp = Vec3(-fwd.z, 0f, fwd.x)
        val candA = BattleFormationGenerator.clampToBattleArena(
            oldPos + perp * (lateralDist * preferredSign) + fwd * 0.42f,
            entityRadius,
        )
        val candB = BattleFormationGenerator.clampToBattleArena(
            oldPos + perp * (-lateralDist * preferredSign) + fwd * 0.42f,
            entityRadius,
        )
        val distA = hypot((candA.x - oldPos.x).toDouble(), (candA.z - oldPos.z).toDouble()).toFloat()
        val distB = hypot((candB.x - oldPos.x).toDouble(), (candB.z - oldPos.z).toDouble()).toFloat()
        return if (distA >= distB - 0.25f) candA to preferredSign else candB to -preferredSign
    }

    private fun ultraInstinctDodgeVisual(timer: Float): Pair<Float, Float> {
        if (timer <= 0f) return 1f to 0f
        val p = 1f - (timer / ULTRA_DODGE_DURATION).coerceIn(0f, 1f)
        val alpha = if (p < 0.36f) {
            lerp(0.18f, 0.30f, p / 0.36f)
        } else {
            val t = (p - 0.36f) / 0.64f
            lerp(0.30f, 1.0f, t * t)
        }
        val ghost = (1f - p).coerceIn(0f, 1f)
        return alpha to ghost
    }

    private fun triggerHeroDodgeVisual(fromAttackerPos: Vec3) {
        val oldPos = heroPos
        val oldYawDeg = Math.toDegrees(heroYaw.toDouble()).toFloat()
        val (newPos, chosenSign) = pickDodgeDestination(
            oldPos = oldPos,
            fromAttackerPos = fromAttackerPos,
            lateralDist = 3.25f,
            entityRadius = 0.58f,
            preferredSign = heroDodgeSideSign,
        )
        heroDodgeSideSign = -chosenSign
        heroDodgeLeanSign = chosenSign

        val dashYaw = yawFromDir(newPos.x - oldPos.x, newPos.z - oldPos.z)
        val dashYawDeg = Math.toDegrees(dashYaw.toDouble()).toFloat()
        val attackerYaw = yawFromDir(fromAttackerPos.x - newPos.x, fromAttackerPos.z - newPos.z)

        // 5 Akuma / Ultra Instinct shadow-step afterimages trailing the full path from origin to arrival
        val trailSteps = floatArrayOf(0f, 0.22f, 0.44f, 0.66f, 0.86f)
        val trailLives = floatArrayOf(0.72f, 0.60f, 0.50f, 0.40f, 0.32f)
        val trailColors = arrayOf(
            Triple(0.34f, 0.60f, 1.0f),
            Triple(0.56f, 0.82f, 1.0f),
            Triple(0.78f, 0.92f, 1.0f),
            Triple(0.88f, 0.97f, 1.0f),
            Triple(0.50f, 0.78f, 1.0f),
        )
        for (i in trailSteps.indices) {
            val t = trailSteps[i]
            val p = Vec3(
                lerp(oldPos.x, newPos.x, t),
                lerp(oldPos.y, newPos.y, t),
                lerp(oldPos.z, newPos.z, t),
            )
            val c = trailColors[i]
            val ghostYaw = if (i == 0) oldYawDeg else dashYawDeg
            heroAfterimages.add(
                HeroAfterimage(p, ghostYaw, c.first, c.second, c.third, trailLives[i], trailLives[i])
            )
        }

        // Logical position shifts to newPos immediately so the attacker strikes empty air,
        // while heroDodgeOffset starts at FULL (oldPos - newPos) so the hero visibly darts sideways!
        heroDodgeFromPos = oldPos
        heroDodgeToPos = newPos
        heroDodgeDashYaw = dashYaw
        heroDodgeAttackerYaw = attackerYaw
        heroPos = newPos
        heroHomePos = newPos
        heroYaw = dashYaw
        heroDodgeOffset = oldPos - newPos
        heroDodgeTimer = ULTRA_DODGE_DURATION

        triggerImpactWave(oldPos, 0.58f, 0.84f, 1.0f)
        spawnRisingAuraSparks(oldPos, 0.72f, 0.90f, 1.0f, count = 12, radius = 0.66f)
        spawnRisingAuraSparks(newPos, 0.88f, 0.97f, 1.0f, count = 14, radius = 0.76f)
        spawnDust(oldPos + Vec3(0f, 0.08f, 0f), 10, 0.76f, 0.84f, 0.94f)
        spawnBurst(newPos + Vec3(0f, 1.05f, 0f), 12, 0.78f, 0.95f, 1.0f)
        audioEngine?.playSwordSwing(heavy = false)
    }

    private fun triggerEnemyDodgeVisual(slot: BattleEnemySlot, fromAttackerPos: Vec3) {
        if (slot.isBossPart) return
        val oldPos = slot.entity.pos
        val oldYawDeg = Math.toDegrees(slot.entity.yaw.toDouble()).toFloat()
        val preferred = if (slot.slotId % 2 == 0) 1f else -1f
        val (newPos, _) = pickDodgeDestination(
            oldPos = oldPos,
            fromAttackerPos = fromAttackerPos,
            lateralDist = 2.85f,
            entityRadius = slot.entity.archetype.hitRadius.coerceAtLeast(0.65f),
            preferredSign = preferred,
        )
        val dashYaw = yawFromDir(newPos.x - oldPos.x, newPos.z - oldPos.z)
        val dashYawDeg = Math.toDegrees(dashYaw.toDouble()).toFloat()

        val trailSteps = floatArrayOf(0f, 0.25f, 0.50f, 0.75f)
        val trailLives = floatArrayOf(0.64f, 0.52f, 0.42f, 0.32f)
        val trailColors = arrayOf(
            Triple(0.38f, 0.56f, 0.98f),
            Triple(0.66f, 0.84f, 1.0f),
            Triple(0.84f, 0.95f, 1.0f),
            Triple(0.52f, 0.78f, 1.0f),
        )
        for (i in trailSteps.indices) {
            val t = trailSteps[i]
            val p = Vec3(
                lerp(oldPos.x, newPos.x, t),
                lerp(oldPos.y, newPos.y, t),
                lerp(oldPos.z, newPos.z, t),
            )
            val c = trailColors[i]
            enemyAfterimages.add(
                EnemyAfterimage(slot.entity.archetype, p, if (i == 0) oldYawDeg else dashYawDeg, c.first, c.second, c.third, trailLives[i], trailLives[i])
            )
        }

        slot.entity.pos = newPos
        slot.homePos = newPos
        slot.entity.yaw = dashYaw
        slot.dodgeOffset = oldPos - newPos
        slot.dodgeTimer = ULTRA_DODGE_DURATION

        triggerImpactWave(oldPos, 0.64f, 0.86f, 1.0f)
        spawnRisingAuraSparks(oldPos, 0.70f, 0.88f, 1.0f, count = 8, radius = 0.65f)
        spawnRisingAuraSparks(newPos, 0.85f, 0.96f, 1.0f, count = 10, radius = 0.72f)
        spawnDust(oldPos + Vec3(0f, 0.08f, 0f), 8, 0.72f, 0.80f, 0.90f)
        spawnBurst(newPos + Vec3(0f, 1.05f, 0f), 10, 0.76f, 0.94f, 1.0f)
        audioEngine?.playSwordSwing(heavy = false)
    }

    private fun startHeroNormalAttack(action: BattleAction, target: BattleEnemySlot) {
        heroActMode = ActorActMode.RUN_TO_TARGET
        heroNormalAction = action
        heroNormalTargetSlotId = target.slotId
        heroLockedTargetPos = target.entity.pos
        heroNormalTimer = 2.0f
        heroNormalStrikeDur = strikeDurationFor(action, null)
        heroNormalHits = 0
        heroActionAnimT = 0f
        heroActiveMove = HeroAnimMove.IDLE_OR_RUN
        arenaPhaseHint = "Avançando em ${target.displayName}!"
        battleFlow = BattleFlowState.RUNNING_IP
        audioEngine?.playUiSelect()
        emitHudSnapshot()
    }

    private fun startEnemyNormalAttack(slot: BattleEnemySlot) {
        slot.ip = IP_ACT_POINT
        slot.actMode = ActorActMode.RUN_TO_TARGET
        slot.actTimer = 1.95f
        slot.actHitDone = false
        slot.strikeProg = 0f
        slot.stuckTimer = 0f
        slot.missStunIndicator = false
        val roll = Random.nextFloat()
        val hitRafah = rafahInBattle && rafahHp > 0 && roll < 0.30f
        val hitLina = !hitRafah && linaInBattle && linaHp > 0 && roll < 0.62f
        slot.targetIsRafah = hitRafah
        slot.targetIsLina = hitLina
        slot.lockedTargetPos = when {
            hitRafah -> rafahPos
            hitLina -> linaPos
            else -> heroPos
        }
        battleBannerText = when {
            hitRafah -> "${slot.displayName} avança em Rafah!"
            hitLina -> "${slot.displayName} avança em Lina!"
            else -> "${slot.displayName} avança!"
        }
        emitHudSnapshot()
    }

    private fun updateConcurrentHeroAction(dt: Float) {
        val mode = heroActMode
        if (mode == ActorActMode.NONE) return
        val target = battleEnemies.firstOrNull { it.slotId == heroNormalTargetSlotId && !it.isDefeated }
        val comboSeq = if (battleTurnCount % 2 == 0) {
            arrayOf(HeroAnimMove.COMBO_DIAG_DOWN, HeroAnimMove.COMBO_RISING_UP, HeroAnimMove.COMBO_WIDE_SWEEP)
        } else {
            arrayOf(HeroAnimMove.COMBO_WIDE_SWEEP, HeroAnimMove.COMBO_DIAG_DOWN, HeroAnimMove.COMBO_THRUST_LUNGE)
        }
        val critMove = if (battleTurnCount % 2 == 0) HeroAnimMove.CRIT_OVERHEAD_SLAM else HeroAnimMove.CRIT_HEAVY_CROSS

        heroNormalTimer -= dt
        when (mode) {
            ActorActMode.RUN_TO_TARGET -> {
                if (target == null) {
                    finishConcurrentHeroNormalAttack()
                    return
                }
                heroActiveMove = HeroAnimMove.IDLE_OR_RUN
                // If the enemy is actively charging elsewhere or retreating, sprint toward its last locked spot
                // so fast movement can genuinely cause a miss!
                val chasePos = if (target.actMode == ActorActMode.RUN_TO_TARGET || target.actMode == ActorActMode.RETREAT_RUN) {
                    heroLockedTargetPos
                } else {
                    heroLockedTargetPos = target.entity.pos
                    target.entity.pos
                }
                val standOff = target.entity.archetype.hitRadius + 1.15f
                val arrived = steerHeroToward(chasePos, speed = 7.4f, arriveDist = standOff, dt = dt)
                if (arrived || heroNormalTimer <= 0f) {
                    heroVel = Vec3.ZERO
                    heroGroundSpeed = 0f
                    heroMoveSpeedNorm = 0f
                    heroActionAnimT = 0f
                    heroNormalHits = 0
                    val maxReach = standOff + 1.35f
                    if (CombatEvasion.isOutOfReach(heroPos, target.entity.pos, maxReach)) {
                        // Target ran out of reach — Hero misses and pauses here without action!
                        heroActMode = ActorActMode.MISS_STUN
                        heroNormalTimer = 1.05f
                        heroActiveMove = HeroAnimMove.COMBAT_STANCE
                        battleCancelFlashText = "ERROU!"
                        cancelFlashTimer = 1.05f
                        battleLastDamageText = "ERROU!"
                        battleLastDamageToEnemy = false
                        battleBannerText = "${target.displayName} escapou! Você perdeu a ação."
                        arenaPhaseHint = "Errou!"
                        audioEngine?.playSwordSwing(heavy = false)
                        emitHudSnapshot()
                        return
                    }
                    // Speed-based dodge check (normal & critical physical attacks only!)
                    val dodgeChance = if (CombatEvasion.canBeDodged(isMagicOrSpecial = false) && !target.isBossPart && target.actMode != ActorActMode.MISS_STUN) {
                        val base = CombatEvasion.computeSpeedDodgeChance(target.effectiveSpeed, heroEffectiveIpSpeed())
                        if (target.entity.archetype == MonsterArchetype.FROG_AGILE) maxOf(base, 0.38f) else base
                    } else 0f
                    if (dodgeChance > 0f && Random.nextFloat() < dodgeChance) {
                        triggerEnemyDodgeVisual(target, heroPos)
                        heroActMode = ActorActMode.MISS_STUN
                        heroNormalTimer = 1.05f
                        heroActiveMove = HeroAnimMove.COMBAT_STANCE
                        battleCancelFlashText = "ESQUIVA!"
                        cancelFlashTimer = 1.05f
                        battleLastDamageText = "ESQUIVA!"
                        battleLastDamageToEnemy = false
                        battleBannerText = "${target.displayName} esquivou! Você ficou sem ação."
                        arenaPhaseHint = "Esquivou!"
                        emitHudSnapshot()
                        return
                    }
                    heroYaw = yawFromDir(target.entity.pos.x - heroPos.x, target.entity.pos.z - heroPos.z)
                    heroActMode = ActorActMode.STRIKE
                    heroNormalStrikeDur = strikeDurationFor(heroNormalAction, null)
                    heroNormalTimer = heroNormalStrikeDur
                    arenaPhaseHint = heroNormalAction.displayName
                }
            }

            ActorActMode.STRIKE -> {
                if (target == null && heroNormalHits == 0) {
                    finishConcurrentHeroNormalAttack()
                    return
                }
                val activeTarget = target ?: livingEnemySlots().firstOrNull()
                if (activeTarget == null) {
                    finishConcurrentHeroNormalAttack()
                    return
                }
                if (CombatHitRules.needsCloseDistanceForMelee(heroPos, activeTarget.entity.pos, activeTarget.entity.archetype.hitRadius, extraMargin = 1.65f)) {
                    // Target switched after a mid-combo KO: rush to melee range before executing remaining strikes!
                    heroNormalTimer += dt
                    heroActiveMove = HeroAnimMove.IDLE_OR_RUN
                    val standOff = activeTarget.entity.archetype.hitRadius + 1.15f
                    val arrivedClose = steerHeroToward(activeTarget.entity.pos, speed = 8.4f, arriveDist = standOff, dt = dt)
                    if (!arrivedClose) {
                        return
                    }
                    heroVel = Vec3.ZERO
                    heroGroundSpeed = 0f
                    heroMoveSpeedNorm = 0f
                }
                val totalDur = heroNormalStrikeDur.coerceAtLeast(0.4f)
                val globalT = (1f - heroNormalTimer / totalDur).coerceIn(0f, 1f)
                if (heroDodgeTimer <= 0f) {
                    heroYaw = yawFromDir(activeTarget.entity.pos.x - heroPos.x, activeTarget.entity.pos.z - heroPos.z)
                }

                if (heroNormalAction == BattleAction.COMBO) {
                    val segIdx = when {
                        globalT < 0.34f -> 0
                        globalT < 0.67f -> 1
                        else -> 2
                    }
                    val localT = when (segIdx) {
                        0 -> (globalT / 0.34f).coerceIn(0f, 1f)
                        1 -> ((globalT - 0.34f) / 0.33f).coerceIn(0f, 1f)
                        else -> ((globalT - 0.67f) / 0.33f).coerceIn(0f, 1f)
                    }
                    heroActiveMove = comboSeq[segIdx]
                    heroActionAnimT = localT
                    if (heroNormalHits == 0 && localT >= 0.40f) {
                        heroNormalHits = 1
                        triggerHeroSlash(comboSeq[0], 1.0f)
                        applyHeroHitToSlot(activeTarget, 0.56f, false, 0.30f, "COMBO 1!", knockSpeed = 2.4f)
                    } else if (heroNormalHits == 1 && segIdx >= 1 && localT >= 0.38f) {
                        heroNormalHits = 2
                        triggerHeroSlash(comboSeq[1], 1.10f)
                        applyHeroHitToSlot(activeTarget, 0.60f, false, 0.32f, "COMBO x2!", knockSpeed = 3.2f)
                    } else if (heroNormalHits == 2 && segIdx == 2 && localT >= 0.38f) {
                        heroNormalHits = 3
                        triggerHeroSlash(comboSeq[2], 1.25f)
                        stats = stats.copy(fury = (stats.fury + 20).coerceAtMost(stats.maxFury))
                        applyHeroHitToSlot(activeTarget, 0.74f, false, 0.48f, "COMBO x3!", knockSpeed = 5.8f)
                    }
                } else {
                    heroActiveMove = critMove
                    heroActionAnimT = globalT
                    if (heroNormalHits == 0 && globalT >= 0.48f) {
                        heroNormalHits = 1
                        triggerHeroSlash(critMove, 1.32f)
                        stats = stats.copy(fury = (stats.fury + 16).coerceAtMost(stats.maxFury))
                        val label = if (critMove == HeroAnimMove.CRIT_OVERHEAD_SLAM) "QUEBRA-ELMO!" else "TALHO BRUTAL!"
                        applyHeroHitToSlot(activeTarget, 1.26f, true, 0.45f, label, knockSpeed = 10.2f)
                        triggerImpactWave(activeTarget.entity.pos, 1.0f, 0.62f, 0.22f)
                        spawnDust(activeTarget.entity.pos + Vec3(0f, 0.08f, 0f), 10, 0.72f, 0.58f, 0.40f)
                    }
                }

                if (heroNormalTimer <= 0f) {
                    if (livingEnemySlots().isEmpty()) {
                        heroActMode = ActorActMode.NONE
                        heroQueuedAction = null
                        heroQueuedSkill = null
                        triggerPendingVictoryState()
                        return
                    }
                    ensureValidTarget()
                    skirmishDir = -skirmishDir
                    skirmishAngle = normalizeAngle(skirmishAngle + skirmishDir * (1.15f + hashFloat(battleTurnCount * 31) * 0.65f))
                    val oppPositions = livingEnemySlots().map { it.entity.pos }
                    actorDestPos = BattleFormationGenerator.pickBattleArenaSpot(
                        opponentPositions = oppPositions,
                        preferredAngleRad = skirmishAngle,
                        desiredRadius = 4.6f,
                        entityRadius = 0.56f,
                    )
                    heroHomePos = actorDestPos
                    heroActMode = ActorActMode.RETREAT_RUN
                    heroNormalTimer = 1.15f
                    heroActiveMove = HeroAnimMove.IDLE_OR_RUN
                    arenaPhaseHint = "Reposicionando..."
                }
            }

            ActorActMode.MISS_STUN -> {
                heroMoveSpeedNorm = damp(heroMoveSpeedNorm, 0f, 10f, dt)
                heroVel = dampVec(heroVel, Vec3.ZERO, 12f, dt)
                heroGroundSpeed = heroVel.length()
                heroActiveMove = HeroAnimMove.COMBAT_STANCE
                if (heroNormalTimer <= 0f) {
                    finishConcurrentHeroNormalAttack()
                }
            }

            ActorActMode.RETREAT_RUN -> {
                heroActiveMove = HeroAnimMove.IDLE_OR_RUN
                val arrived = steerHeroToward(actorDestPos, speed = 8.0f, arriveDist = 0.30f, dt = dt)
                if (arrived || heroNormalTimer <= 0f) {
                    finishConcurrentHeroNormalAttack()
                }
            }

            ActorActMode.NONE -> Unit
        }
    }

    private fun finishConcurrentHeroNormalAttack() {
        if (heroAtkBuffTurns > 0) heroAtkBuffTurns--
        if (heroDefBuffTurns > 0) heroDefBuffTurns--
        if (heroSpdBuffTurns > 0) heroSpdBuffTurns--
        heroActMode = ActorActMode.NONE
        heroQueuedAction = null
        heroQueuedSkill = null
        heroActiveMove = HeroAnimMove.COMBAT_STANCE
        heroActionAnimT = 0f
        heroIp = 8f
        arenaPhaseHint = ""
        battleTurnCount++
        emitHudSnapshot()
    }

    private fun updateConcurrentEnemyActions(dt: Float) {
        val dmgScale = BattleFormationGenerator.battleDamageScale(battleEnemies.size)
        for (slot in battleEnemies) {
            if (slot.isDefeated) {
                slot.actMode = ActorActMode.NONE
                slot.missStunIndicator = false
                continue
            }
            if (slot.actMode == ActorActMode.NONE) continue
            // Freeze enemy walking & strike execution while taking combo hits (hit-stun)!
            if (!CombatHitRules.shouldAdvanceMovement(slot.hurtTimer)) {
                slot.runSpeedNorm = 0f
                continue
            }
            val enemy = slot.entity
            val maxReach = enemy.archetype.hitRadius + 1.60f
            slot.actTimer -= dt

            when (slot.actMode) {
                ActorActMode.RUN_TO_TARGET -> {
                    val runSpeed = when (enemy.archetype) {
                        MonsterArchetype.STALKER -> 4.1f
                        MonsterArchetype.SPECTRAL_WOLF -> 4.4f
                        MonsterArchetype.WRAITH -> 3.8f
                        MonsterArchetype.BRUTE -> 3.3f
                        MonsterArchetype.CAVE_CRAWLER -> 3.6f
                        MonsterArchetype.STONE_GOLEM -> 3.0f
                        MonsterArchetype.ABYSSAL_BAT -> 4.7f
                        MonsterArchetype.FROG_AGILE -> 5.6f
                        MonsterArchetype.FROG_MAGIC_RES -> 3.6f
                        else -> 0f
                    }
                    // No teleporting! Run toward the spot where the hero stood when the monster committed.
                    val defenderPos = when {
                        slot.targetIsRafah && rafahInBattle && rafahHp > 0 -> rafahPos
                        slot.targetIsLina && linaInBattle && linaHp > 0 -> linaPos
                        else -> heroPos
                    }
                    val arrived = steerMonsterToward(slot, slot.lockedTargetPos, speed = runSpeed, arriveDist = enemy.archetype.hitRadius + 1.15f, dt = dt)
                    if (arrived || slot.actTimer <= 0f) {
                        slot.runSpeedNorm = 0f
                        if (CombatEvasion.isOutOfReach(enemy.pos, defenderPos, maxReach)) {
                            // Target moved away in time! Monster whiffs and stays stunned there!
                            slot.actMode = ActorActMode.MISS_STUN
                            slot.actTimer = 1.45f
                            slot.missStunIndicator = true
                            slot.strikeProg = 0f
                            battleCancelFlashText = "ERROU!"
                            cancelFlashTimer = 1.05f
                            battleLastDamageText = "ERROU!"
                            battleLastDamageToEnemy = true
                            battleBannerText = "${slot.displayName} errou o golpe e ficou parado!"
                            audioEngine?.playSwordSwing(heavy = false)
                            emitHudSnapshot()
                        } else {
                            enemy.yaw = yawFromDir(defenderPos.x - enemy.pos.x, defenderPos.z - enemy.pos.z)
                            slot.actMode = ActorActMode.STRIKE
                            slot.strikeDur = when (enemy.archetype) {
                                MonsterArchetype.STALKER -> 0.96f
                                MonsterArchetype.SPECTRAL_WOLF -> 0.92f
                                MonsterArchetype.BRUTE -> 1.12f
                                MonsterArchetype.WRAITH -> 1.02f
                                MonsterArchetype.CAVE_CRAWLER -> 0.98f
                                MonsterArchetype.STONE_GOLEM -> 1.18f
                                MonsterArchetype.ABYSSAL_BAT -> 0.88f
                                MonsterArchetype.FROG_AGILE -> 0.72f
                                MonsterArchetype.FROG_MAGIC_RES -> 1.02f
                                else -> 1.00f
                            }
                            slot.actTimer = slot.strikeDur
                            slot.strikeProg = 0f
                            slot.actHitDone = false
                        }
                    }
                }

                ActorActMode.STRIKE -> {
                    slot.strikeProg = (1f - slot.actTimer / slot.strikeDur.coerceAtLeast(0.35f)).coerceIn(0f, 1f)
                    enemy.animPhase += dt * 6.0f
                    val defendingRafah = slot.targetIsRafah && rafahInBattle && rafahHp > 0
                    val defendingLina = !defendingRafah && slot.targetIsLina && linaInBattle && linaHp > 0
                    val defenderPos = when {
                        defendingRafah -> rafahPos
                        defendingLina -> linaPos
                        else -> heroPos
                    }
                    if (!slot.actHitDone && slot.strikeProg >= 0.44f) {
                        slot.actHitDone = true
                        if (CombatEvasion.isOutOfReach(enemy.pos, defenderPos, maxReach)) {
                            slot.actMode = ActorActMode.MISS_STUN
                            slot.actTimer = 1.45f
                            slot.missStunIndicator = true
                            slot.strikeProg = 0f
                            battleCancelFlashText = "ERROU!"
                            cancelFlashTimer = 1.05f
                            battleLastDamageText = "ERROU!"
                            battleLastDamageToEnemy = true
                            battleBannerText = "${slot.displayName} errou o golpe!"
                            audioEngine?.playSwordSwing(heavy = false)
                            emitHudSnapshot()
                            continue
                        }
                        val moveBonus = when {
                            defendingRafah -> 0.14f
                            defendingLina -> 0.14f
                            heroGroundSpeed > 1.5f -> 0.12f
                            else -> 0f
                        }
                        val defSpeed = when {
                            defendingRafah -> rafahIpSpeed * (if (rafahSpdBuffTurns > 0) 1.4f else 1.2f)
                            defendingLina -> linaIpSpeed * (if (linaSpdBuffTurns > 0) 1.4f else 1.15f)
                            else -> heroEffectiveIpSpeed()
                        }
                        val dodgeChance = if (CombatEvasion.canBeDodged(isMagicOrSpecial = false)) {
                            (CombatEvasion.computeSpeedDodgeChance(defSpeed, slot.effectiveSpeed) + moveBonus)
                                .coerceAtMost(CombatEvasion.MAX_DODGE_CHANCE)
                        } else 0f
                        if (dodgeChance > 0f && Random.nextFloat() < dodgeChance) {
                            val whiffSpot = defenderPos
                            when {
                                defendingRafah -> triggerRafahDodgeVisual(enemy.pos)
                                defendingLina -> triggerLinaDodgeVisual(enemy.pos)
                                else -> triggerHeroDodgeVisual(enemy.pos)
                            }
                            enemy.yaw = yawFromDir(whiffSpot.x - enemy.pos.x, whiffSpot.z - enemy.pos.z)
                            slot.actMode = ActorActMode.MISS_STUN
                            slot.actTimer = 1.55f
                            slot.missStunIndicator = true
                            slot.strikeProg = 0f
                            battleCancelFlashText = "ESQUIVA!"
                            cancelFlashTimer = 1.05f
                            battleLastDamageText = "ESQUIVA!"
                            battleLastDamageToEnemy = true
                            battleBannerText = when {
                                defendingRafah -> "Rafah esquivou! ${slot.displayName} perdeu a ação!"
                                defendingLina -> "Lina esquivou! ${slot.displayName} perdeu a ação!"
                                else -> "Esquiva! ${slot.displayName} perdeu a ação!"
                            }
                            emitHudSnapshot()
                            continue
                        }
                        val ambushMult = if (slot.firstAmbushBonus) 1.15f else 1.0f
                        val atkBuffMult = if (slot.atkBuffTurns > 0) 1.35f else 1.0f
                        slot.firstAmbushBonus = false
                        val enemyLvAtkMult = BattleFormationGenerator.monsterAtkMultiplier(effectiveMonsterLevel())
                        val bossDmgMult = if (slot.isBossPart) BattleFormationGenerator.BOSS_DAMAGE_MULT else 1.0f
                        val rawAtk = enemy.archetype.baseAtk * enemyLvAtkMult * BattleFormationGenerator.MONSTER_THREAT_MULT * bossDmgMult * ambushMult * atkBuffMult * dmgScale
                        if (defendingRafah) {
                            val rGuardMult = if (rafahDefBuffTurns > 0) 0.45f else 1.0f
                            val minDmg = if (rGuardMult < 0.7f) 5 else 8
                            val dmg = if (isTestRoomBattle) Random.nextInt(5, 15) else ((rawAtk - (18 + rafahLevel * 2) * 0.28f) * rGuardMult).toInt().coerceAtLeast(minDmg)
                            rafahHp = (rafahHp - dmg).coerceAtLeast(0)
                            rafahHitFlash = 1.0f
                            rafahHurtMaxTimer = 0.42f
                            rafahHurtTimer = 0.42f
                            rafahHurtSideSign = -rafahHurtSideSign
                            screenShake = max(screenShake, 0.48f)
                            slot.slashVisible = 0.95f
                            enemySlashVisible = 0.95f
                            val pushDir = (rafahPos - enemy.pos).let { if (it.lengthSq() > 0.01f) Vec3(it.x, 0f, it.z).normalized() else Vec3(0f, 0f, 1f) }
                            rafahKnockbackVel = pushDir * (if (rGuardMult < 1f) 2.2f else 5.2f)
                            spawnBurst(rafahPos + Vec3(0f, 1.25f, 0f), 18, 1.0f, 0.42f, 0.24f)
                            spawnBurst(rafahPos + Vec3(0f, 1.25f, 0f), 9, 1.0f, 0.98f, 0.90f)
                            triggerImpactWave(rafahPos, 1.0f, 0.44f, 0.24f)
                            audioEngine?.playMonsterAttack(enemy.archetype)
                            if (rGuardMult < 0.7f) audioEngine?.playGuard() else audioEngine?.playActorHurt(PartyActor.RAFAH)
                            battleLastDamageText = "-$dmg"
                            battleLastDamageToEnemy = false
                            emitHudSnapshot()
                        } else if (defendingLina) {
                            val lGuardMult = if (linaDefBuffTurns > 0) 0.45f else 1.0f
                            val lDefMit = (10 + linaLevel * 1.8f) * 0.28f
                            val minDmg = if (lGuardMult < 0.7f) 5 else 8
                            val dmg = if (isTestRoomBattle) Random.nextInt(5, 15) else ((rawAtk - lDefMit) * lGuardMult).toInt().coerceAtLeast(minDmg)
                            linaHp = (linaHp - dmg).coerceAtLeast(0)
                            linaHitFlash = 1.0f
                            linaHurtMaxTimer = 0.44f
                            linaHurtTimer = 0.44f
                            linaHurtSideSign = -linaHurtSideSign
                            screenShake = max(screenShake, 0.50f)
                            slot.slashVisible = 0.95f
                            enemySlashVisible = 0.95f
                            val pushDir = (linaPos - enemy.pos).let { if (it.lengthSq() > 0.01f) Vec3(it.x, 0f, it.z).normalized() else Vec3(0f, 0f, 1f) }
                            linaKnockbackVel = pushDir * (if (lGuardMult < 1f) 2.2f else 5.6f)
                            spawnBurst(linaPos + Vec3(0f, 1.15f, 0f), 18, 1.0f, 0.28f, 0.36f)
                            spawnBurst(linaPos + Vec3(0f, 1.15f, 0f), 9, 1.0f, 0.98f, 0.90f)
                            triggerImpactWave(linaPos, 1.0f, 0.32f, 0.38f)
                            audioEngine?.playMonsterAttack(enemy.archetype)
                            if (lGuardMult < 0.7f) audioEngine?.playGuard() else audioEngine?.playActorHurt(PartyActor.LINA)
                            battleLastDamageText = "-$dmg"
                            battleLastDamageToEnemy = false
                            emitHudSnapshot()
                        } else {
                            val guardMult = (if (stats.isGuarding) 0.40f else 1.0f) * (if (heroDefBuffTurns > 0) 0.65f else 1.0f)
                            val defMitigation = stats.def * 0.28f
                            val minDmg = if (guardMult < 0.7f) 5 else 8
                            val dmg = if (isTestRoomBattle) Random.nextInt(5, 15) else ((rawAtk - defMitigation) * guardMult).toInt().coerceAtLeast(minDmg)
                            stats = stats.copy(hp = (stats.hp - dmg).coerceAtLeast(0), isGuarding = false)
                            heroHitFlash = 1.0f
                            heroHurtMaxTimer = 0.42f
                            heroHurtTimer = 0.42f
                            heroHurtSideSign = -heroHurtSideSign
                            damageFlashAlpha = 0.45f
                            screenShake = max(screenShake, 0.58f)
                            slot.slashVisible = 0.95f
                            enemySlashVisible = 0.95f
                            val pushDir = (heroPos - enemy.pos).let { if (it.lengthSq() > 0.01f) Vec3(it.x, 0f, it.z).normalized() else -dirFromYaw(heroYaw) }
                            heroKnockbackVel = pushDir * (if (guardMult < 1f) 2.8f else 6.0f)
                            spawnBurst(heroPos + Vec3(0f, 1.22f, 0f), 18, 0.98f, 0.28f, 0.22f)
                            spawnBurst(heroPos + Vec3(0f, 1.22f, 0f), 9, 1.0f, 0.98f, 0.90f)
                            triggerImpactWave(heroPos, 1.0f, 0.34f, 0.22f)
                            if (enemy.archetype == MonsterArchetype.BRUTE) {
                                spawnDust(heroPos + Vec3(0f, 0.08f, 0f), 10, 0.65f, 0.52f, 0.38f)
                            }
                            audioEngine?.playMonsterAttack(enemy.archetype)
                            if (guardMult < 0.7f) audioEngine?.playGuard() else audioEngine?.playActorHurt(PartyActor.HERO)
                            battleLastDamageText = "-$dmg"
                            battleLastDamageToEnemy = false
                            emitHudSnapshot()
                            if (stats.hp <= 0) {
                                battleFlow = BattleFlowState.OUTCOME_LOSE
                                battleTimer = 1.15f
                                battleBannerText = "Você tombou na escuridão..."
                                emitHudSnapshot()
                                return
                            }
                        }
                    }
                    if (slot.actTimer <= 0f) {
                        slot.strikeProg = 0f
                        if (slot.atkBuffTurns > 0) slot.atkBuffTurns--
                        if (slot.defBuffTurns > 0) slot.defBuffTurns--
                        if (slot.spdBuffTurns > 0) slot.spdBuffTurns--
                        val others = listOf(heroPos) + battleEnemies
                            .filter { it.slotId != slot.slotId && !it.isDefeated }
                            .map { it.entity.pos }
                        val newAngle = normalizeAngle(
                            skirmishAngle + PI.toFloat() + (slot.slotId - 1) * 0.55f + (hashFloat(battleTurnCount * 43 + slot.slotId * 17) - 0.5f) * 1.1f
                        )
                        slot.retreatDestPos = BattleFormationGenerator.pickBattleArenaSpot(
                            opponentPositions = others,
                            preferredAngleRad = newAngle,
                            desiredRadius = 4.3f,
                            entityRadius = enemy.archetype.hitRadius,
                        )
                        slot.homePos = slot.retreatDestPos
                        slot.actMode = ActorActMode.RETREAT_RUN
                        slot.actTimer = 2.0f
                    }
                }

                ActorActMode.MISS_STUN -> {
                    slot.runSpeedNorm = damp(slot.runSpeedNorm, 0f, 10f, dt)
                    if (slot.actTimer <= 0f) {
                        slot.missStunIndicator = false
                        // Stay grounded where it missed if close enough; otherwise trot back cleanly (no ice-skating!)
                        val distHome = (slot.homePos - enemy.pos).let { hypot(it.x.toDouble(), it.z.toDouble()).toFloat() }
                        if (distHome > 2.2f) {
                            slot.retreatDestPos = slot.homePos
                            slot.actMode = ActorActMode.RETREAT_RUN
                            slot.actTimer = 2.0f
                        } else {
                            slot.homePos = enemy.pos
                            slot.actMode = ActorActMode.NONE
                            slot.ip = 10f
                            rollNextEnemyAction(slot)
                        }
                        emitHudSnapshot()
                    }
                }

                ActorActMode.RETREAT_RUN -> {
                    val arrived = steerMonsterToward(slot, slot.retreatDestPos, speed = 3.2f, arriveDist = 0.42f, dt = dt)
                    if (arrived || slot.actTimer <= 0f) {
                        enemy.yaw = lerpAngle(enemy.yaw, yawFromDir(heroPos.x - enemy.pos.x, heroPos.z - enemy.pos.z), 0.7f)
                        slot.actMode = ActorActMode.NONE
                        slot.ip = 10f
                        rollNextEnemyAction(slot)
                    }
                }

                ActorActMode.NONE -> Unit
            }
        }
    }

    private fun triggerPendingVictoryState() {
        activeSpellSkill = null
        activeSpellBurstTime = 0f
        heroQueuedAction = null
        heroQueuedSkill = null
        heroActMode = ActorActMode.NONE
        pendingVictoryTransition = true
        val maxDeath = battleEnemies.maxOfOrNull { it.deathTimer } ?: 0f
        victoryDelayTimer = max(maxDeath, if (isBossBattle) 2.4f else 1.55f)
        battleBannerText = if (isBossBattle) "A Dríade cai..." else "Inimigo derrotado!"
        arenaPhaseHint = ""
        emitHudSnapshot()
    }

    /** Advances only breathing/idle animation phases while everyone's IP bar is frozen during an execution. */
    private fun tickEnemyIdleAnimOnly(dt: Float) {
        for (slot in battleEnemies) {
            if (slot.isDefeated) continue
            val isWolf = slot.entity.archetype == MonsterArchetype.STALKER || slot.entity.archetype == MonsterArchetype.SPECTRAL_WOLF
            val phaseSpeed = when {
                slot.isChargingAct -> 3.4f
                isWolf -> 2.8f
                else -> 2.0f
            }
            slot.entity.animPhase += dt * phaseSpeed
        }
    }

    private fun updateGrandiaBattle(dt: Float) {
        if (pendingFleeTransition) return
        if (battleEnemies.isEmpty()) return
        ensureValidTarget()
        if (heroDodgeTimer > 0f) {
            heroDodgeTimer = (heroDodgeTimer - dt).coerceAtLeast(0f)
            val p = 1f - (heroDodgeTimer / ULTRA_DODGE_DURATION).coerceIn(0f, 1f)
            // Fast 0.25s ease-out dash across the FULL distance from oldPos -> newPos!
            val dashT = (p / 0.38f).coerceIn(0f, 1f)
            val eased = 1f - (1f - dashT) * (1f - dashT) * (1f - dashT)
            heroDodgeOffset = (heroDodgeFromPos - heroDodgeToPos) * (1f - eased)
            // Visually turn sideways toward the dodge direction, then snap gaze back at the stunned attacker!
            heroYaw = if (p < 0.52f) {
                lerpAngle(heroYaw, heroDodgeDashYaw, 1f - exp(-22f * dt))
            } else {
                lerpAngle(heroYaw, heroDodgeAttackerYaw, 1f - exp(-14f * dt))
            }
            if (heroDodgeTimer <= 0f) {
                heroDodgeOffset = Vec3.ZERO
                heroYaw = heroDodgeAttackerYaw
            }
        } else {
            heroDodgeOffset = dampVec(heroDodgeOffset, Vec3.ZERO, 16f, dt)
        }
        for (slot in battleEnemies) {
            slot.entity.hitFlash = (slot.entity.hitFlash - dt * 4.2f).coerceAtLeast(0f)
            if (slot.dodgeTimer > 0f) {
                slot.dodgeTimer = (slot.dodgeTimer - dt).coerceAtLeast(0f)
                val ep = 1f - (slot.dodgeTimer / ULTRA_DODGE_DURATION).coerceIn(0f, 1f)
                val dashT = (ep / 0.40f).coerceIn(0f, 1f)
                val eased = 1f - (1f - dashT) * (1f - dashT)
                slot.dodgeOffset = if (slot.dodgeTimer <= 0f) Vec3.ZERO else slot.dodgeOffset * (1f - eased * 0.28f).coerceAtLeast(0f)
            } else {
                slot.dodgeOffset = dampVec(slot.dodgeOffset, Vec3.ZERO, 14f, dt)
            }
        }
        applyKnockbackPhysics(dt)
        tickDefeatedEnemyDissolves(dt)

        val focusTarget = selectedEnemySlot() ?: return
        updateBattleCamera(focusTarget, dt)

        // Wait for the last defeated monster/Dryad to finish falling backward & fading out before Victory!
        if (pendingVictoryTransition) {
            victoryDelayTimer = (victoryDelayTimer - dt).coerceAtLeast(0f)
            heroMoveSpeedNorm = damp(heroMoveSpeedNorm, 0f, 10f, dt)
            heroActiveMove = HeroAnimMove.COMBAT_STANCE
            if (linaInBattle) {
                updateLinaCombatAnimation(dt, focusTarget)
            }
            val anyDying = battleEnemies.any { it.deathTimer > 0f }
            if (victoryDelayTimer <= 0f && !anyDying) {
                pendingVictoryTransition = false
                val aliveWolvesBeforeKill = monsters.count { it.alive && it.archetype == MonsterArchetype.SPECTRAL_WOLF }
                activeSpellSkill = null
                activeSpellBurstTime = 0f
                heroQueuedAction = null
                heroQueuedSkill = null
                gainXpAfterVictory(aliveWolvesBeforeKill)
                victoryAnimElapsed = 0f
                victoryLandBurstDone = false
                heroActionAnimT = 0f
                heroActiveMove = if (battleVictoryResult?.leveledUp == true) HeroAnimMove.VICTORY_LEVEL_UP else HeroAnimMove.VICTORY_HOLD
                if (linaInBattle) {
                    linaWeaponFxTimer = 0.72f
                    linaWeaponFxMode = -1
                    linaAttackActive = false
                    linaActMode = ActorActMode.NONE
                    linaActiveMove = LinaAnimMove.VICTORY_TWIRL
                    linaJumpY = 0f; linaSpinYDeg = 0f; linaFlipXDeg = 0f
                    linaVictoryKissSparkDone = false
                    linaVictoryTossDissolveDone = false
                    linaVictoryLandBurstDone = false
                    linaVictoryScissorTossY = 0f
                    linaVictoryScissorSpin = 0f
                    linaVictoryKissProgress = 0f
                    linaVictoryHearts.clear()
                    linaKissCycleCount = 0
                    if (linaHp <= 0) linaHp = (linaMaxHp * 0.25f).toInt().coerceAtLeast(1)
                    spawnBurst(linaPos + Vec3(0f, 1.15f, 0f), 18, 1.0f, 0.82f, 0.34f)
                }
                if (rafahInBattle) {
                    rafahAttackActive = false
                    rafahActMode = ActorActMode.NONE
                    rafahRedEyes = false
                    rafahAxePlanted = false
                    rafahAxeOnBack = false
                    rafahCastingMpSpell = false
                    rafahCastingSp = false
                    rafahPendingSkill = null
                    rafahPendingAction = null
                    rafahActiveMove = if (battleVictoryResult?.leveledUp == true) RafahAnimMove.VICTORY_LEVEL_UP else RafahAnimMove.VICTORY_HOWL
                    rafahJumpY = 0f; rafahSpinYDeg = 0f; rafahFlipXDeg = 0f
                    rafahVictoryLandBurstDone = false
                    rafahVictoryHowlBurstDone = false
                    if (rafahHp <= 0) rafahHp = (rafahMaxHp * 0.25f).toInt().coerceAtLeast(1)
                }
                if (isLinaRescueBattle) {
                    linaJoined = true
                    isLinaRescueBattle = false
                    pendingLinaPostRescueDialogue = true
                    syncLinaStatsWithHero(resetResources = true)
                    dialogueSpeaker = "Lina"
                    dialogueText = "Nada mal com essa espada escura...!"
                    dialogueSubtle = false
                    saveBannerText = "Lina entrou para o grupo! (Nv. $linaLevel)"
                    saveBannerTimer = 4.6f
                }
                battleFlow = BattleFlowState.OUTCOME_WIN
                battleBannerText = "Vitória!"
                arenaPhaseHint = ""
                emitHudSnapshot()
            }
            return
        }

        when (battleFlow) {
            BattleFlowState.INTRO -> {
                battleTimer -= dt
                val drawProg = (1f - (battleTimer / 0.95f)).coerceIn(0f, 1f)
                swordDrawReach = sin(drawProg * PI.toFloat())
                swordDrawnBlend = (drawProg * 1.45f).coerceIn(0f, 1f)
                heroActiveMove = HeroAnimMove.IDLE_OR_RUN
                if (linaInBattle) {
                    // Magically invoke Lina's Giant Scissor Blade right as the battle starts!
                    linaWeaponSummon = ((drawProg - 0.12f) / 0.78f).coerceIn(0f, 1f)
                    linaWeaponFxTimer = (linaWeaponFxTimer - dt).coerceAtLeast(0f)
                    linaScissorSnapDeg = lerp(4f, 22f, drawProg)
                }
                steerHeroToward(heroHomePos, 4.8f, 0.25f, dt)
                for (slot in battleEnemies) {
                    if (slot.isDefeated) continue
                    steerMonsterToward(slot, slot.homePos, 3.8f, 0.30f, dt)
                    slot.entity.yaw = lerpAngle(
                        slot.entity.yaw,
                        yawFromDir(heroPos.x - slot.entity.pos.x, heroPos.z - slot.entity.pos.z),
                        1f - exp(-8f * dt),
                    )
                }
                if (battleTimer <= 0f) {
                    swordDrawnBlend = 1f; swordDrawReach = 0f
                    heroActiveMove = HeroAnimMove.COMBAT_STANCE
                    phase = GamePhase.BATTLE
                    battleFlow = BattleFlowState.RUNNING_IP
                    arenaPhaseHint = ""
                    battleBannerText = if (battleInitiative == InitiativeType.BACKSTAB_PLAYER) {
                        "Barra IP ativa — Emboscada!"
                    } else "Barra IP ativa — Escolha seu alvo!"
                    emitHudSnapshot()
                }
            }

            BattleFlowState.RUNNING_IP -> {
                swordDrawnBlend = 1f
                // Exact Hero-matching timeline freeze while Lina or Rafah executes an SP/MP skill!
                val linaExecutingSkill = linaInBattle && linaAttackActive && linaAttackSkill != null && linaActMode != ActorActMode.RETREAT_RUN
                val rafahExecutingSkill = rafahInBattle && rafahAttackActive && rafahAttackSkill != null && rafahActMode != ActorActMode.RETREAT_RUN
                if (linaExecutingSkill || rafahExecutingSkill) {
                    if (linaExecutingSkill) {
                        updateLinaCombatAnimation(dt, focusTarget)
                    } else {
                        updateRafahCombatAnimation(dt, focusTarget)
                    }
                    return
                }
                if (heroActMode == ActorActMode.NONE && heroDodgeTimer <= 0f) {
                    heroActiveMove = if (stats.isGuarding) HeroAnimMove.GUARD else HeroAnimMove.COMBAT_STANCE
                    heroMoveSpeedNorm = damp(heroMoveSpeedNorm, 0f, 10f, dt)
                    heroVel = dampVec(heroVel, Vec3.ZERO, 12f, dt)
                    heroGroundSpeed = heroVel.length()
                    val heroTargetSpot = if (heroQueuedAction != null && heroIp > IP_COM_POINT) {
                        val toE = (focusTarget.entity.pos - heroHomePos).let { if (it.lengthSq() > 0.01f) it.normalized() else Vec3(0f, 0f, -1f) }
                        BattleFormationGenerator.clampToBattleArena(heroHomePos + toE * 0.55f, 0.56f)
                    } else {
                        heroHomePos
                    }
                    heroPos = dampVec(heroPos, heroTargetSpot, 2.8f, dt)
                    heroYaw = lerpAngle(heroYaw, yawFromDir(focusTarget.entity.pos.x - heroPos.x, focusTarget.entity.pos.z - heroPos.z), 1f - exp(-6.5f * dt))
                }

                val living = livingEnemySlots()
                if (living.isEmpty()) {
                    triggerPendingVictoryState()
                    return
                }
                for (slot in living) {
                    if (slot.isBusyWithNormalAction) continue
                    // Do not walk back or drift forward while reeling in hit-stun!
                    if (!CombatHitRules.shouldAdvanceMovement(slot.hurtTimer)) {
                        slot.runSpeedNorm = 0f
                        continue
                    }
                    slot.runSpeedNorm = damp(slot.runSpeedNorm, 0f, 8f, dt)
                    if (!slot.isBossPart) {
                        val enemyTarget = if (slot.ip >= IP_COM_POINT) {
                            val toH = (heroPos - slot.homePos).let { if (it.lengthSq() > 0.01f) it.normalized() else Vec3(0f, 0f, 1f) }
                            BattleFormationGenerator.clampToBattleArena(slot.homePos + toH * 0.50f, slot.entity.archetype.hitRadius)
                        } else {
                            slot.homePos
                        }
                        slot.entity.pos = dampVec(slot.entity.pos, enemyTarget, 2.4f, dt)
                        slot.entity.yaw = lerpAngle(slot.entity.yaw, yawFromDir(heroPos.x - slot.entity.pos.x, heroPos.z - slot.entity.pos.z), 1f - exp(-5.5f * dt))
                    } else {
                        slot.entity.yaw = 0f
                    }
                }

                // Spawn rising aura sparks ONLY when casting/charging a skill (NOT normal attacks!)
                chargeSparkAccum += dt
                if (chargeSparkAccum >= 0.085f) {
                    chargeSparkAccum = 0f
                    val heroUsesAura = (heroQueuedAction == BattleAction.MAGIC || heroQueuedAction == BattleAction.SPECIAL)
                    if (heroIp >= IP_COM_POINT && heroUsesAura) {
                        val col = chargeColorForHero()
                        spawnRisingAuraSparks(heroPos, col.first, col.second, col.third, 2, 1.15f)
                    }
                    for (slot in living) {
                        if (slot.isChargingAct) {
                            val col = chargeColorForEnemy(slot)
                            spawnRisingAuraSparks(slot.entity.pos, col.first, col.second, col.third, 2, 1.25f)
                        }
                    }
                }

                if (heroActMode == ActorActMode.NONE && CombatHitRules.shouldAdvanceIp(heroHurtTimer)) {
                    val hSpdMult = if (heroSpdBuffTurns > 0) 1.45f else 1.0f
                    val hRate = when {
                        heroIp >= IP_COM_POINT && heroQueuedSkill != null -> stats.effectiveCastSpeed(heroQueuedSkill!!)
                        heroIp >= IP_COM_POINT && heroQueuedAction != null -> heroQueuedAction!!.castSpeed
                        else -> heroIpSpeed
                    } * hSpdMult
                    heroIp = (heroIp + hRate * dt).coerceAtMost(IP_ACT_POINT)
                }
                tickEnemyIpTimers(dt)

                // Run concurrent live normal attacks & dodge/miss animations without stopping the IP bar!
                updateConcurrentHeroAction(dt)
                if (battleFlow != BattleFlowState.RUNNING_IP || pendingVictoryTransition) return
                updateConcurrentEnemyActions(dt)
                if (battleFlow != BattleFlowState.RUNNING_IP || pendingVictoryTransition) return

                // Tick Lina's independent IP timeline & exact Hero-matching ACT spell cast timer!
                if (linaInBattle) {
                    if (linaHp > 0) linaWeaponSummon = (linaWeaponSummon + dt * 2.5f).coerceAtMost(1f)
                    updateLinaCombatAnimation(dt, focusTarget)
                    if (linaHp > 0) {
                        val queuedLina = linaPendingSkill
                        if (linaActionTimer > 0f) {
                            linaActionTimer = (linaActionTimer - dt).coerceAtLeast(0f)
                        } else if (!linaAttackActive && linaActMode == ActorActMode.NONE && CombatHitRules.shouldAdvanceIp(linaHurtTimer)) {
                            val lSpdMult = if (linaSpdBuffTurns > 0) 1.45f else 1.0f
                            if (queuedLina != null) {
                                // Match the Hero's exact star-scaled cast wait speed from IP_COM_POINT -> IP_ACT_POINT!
                                val lCastRate = linaStatsSnapshot().effectiveCastSpeed(queuedLina) * lSpdMult
                                linaIp = (linaIp + lCastRate * dt).coerceAtMost(IP_ACT_POINT)
                                linaChargeSparkAccum += dt
                                if (linaChargeSparkAccum >= 0.085f) {
                                    linaChargeSparkAccum = 0f
                                    val c = chargeColorForSkill(queuedLina, linaPendingAction)
                                    spawnRisingAuraSparks(linaPos, c.first, c.second, c.third, 2, 1.15f)
                                }
                            } else {
                                linaIp = (linaIp + linaIpSpeed * lSpdMult * dt).coerceAtMost(IP_COM_POINT)
                            }
                        }
                        if (queuedLina != null && !linaAttackActive && !rafahAttackActive && linaActMode == ActorActMode.NONE && linaActionTimer <= 0f && linaIp >= IP_ACT_POINT && heroActMode == ActorActMode.NONE) {
                            val tgt = living.firstOrNull { it.slotId == linaPendingTargetSlotId } ?: focusTarget
                            val act = linaPendingAction
                            linaPendingSkill = null
                            linaPendingAction = null
                            performLinaAttack(act, queuedLina, tgt)
                            return
                        } else if (queuedLina == null && heroActMode == ActorActMode.NONE && !linaAttackActive && !rafahAttackActive && linaActMode == ActorActMode.NONE && linaActionTimer <= 0f && linaIp >= IP_COM_POINT) {
                            linaIp = IP_COM_POINT
                            if (autoBattleMode == AutoBattleMode.ATTACK) {
                                val chargingFoe = living.firstOrNull { it.isChargingAct }
                                val target = chargingFoe ?: focusTarget
                                val action = if (chargingFoe != null || target.actMode == ActorActMode.MISS_STUN || battleTurnCount % 3 == 1) {
                                    BattleAction.CRITICAL
                                } else {
                                    BattleAction.COMBO
                                }
                                performLinaAttack(action, null, target)
                            } else if (autoBattleMode == AutoBattleMode.MAGIC) {
                                val ls = linaStatsSnapshot()
                                val chargingFoe = living.firstOrNull { it.isChargingAct }
                                val target = chargingFoe ?: focusTarget
                                val anyAllyLow = (stats.hp < stats.maxHp * 0.55f) ||
                                    (linaHp < linaMaxHp * 0.55f) ||
                                    (rafahInBattle && rafahHp > 0 && rafahHp < rafahMaxHp * 0.55f)
                                val autoSkill = when {
                                    anyAllyLow && linaSp >= 20 -> RpgCatalog.skillById("lina_4")
                                    chargingFoe != null && linaSp >= 22 -> RpgCatalog.skillById("lina_2")
                                    linaAtkBuffTurns <= 0 && linaSp >= 16 -> RpgCatalog.skillById("lina_3")
                                    linaLevel >= 24 && linaSp >= 46 -> RpgCatalog.skillById("lina_7")
                                    linaLevel >= 14 && linaSp >= 34 -> RpgCatalog.skillById("lina_6")
                                    linaLevel >= 8 && linaSp >= 28 -> RpgCatalog.skillById("lina_5")
                                    linaSp >= 22 -> RpgCatalog.skillById("lina_2")
                                    else -> RpgCatalog.linaSkills.firstOrNull { RpgCatalog.isSkillUnlocked(it, ls) && linaSp >= it.cost }
                                        ?: RpgCatalog.mpSkills.firstOrNull { RpgCatalog.isSkillUnlocked(it, ls) && !RpgCatalog.isSelfSkill(it) && linaMp >= it.cost }
                                }
                                if (autoSkill != null) queueLinaSkill(autoSkill, target)
                                else performLinaAttack(if (chargingFoe != null) BattleAction.CRITICAL else BattleAction.COMBO, null, target)
                            } else {
                                activeCommandActor = PartyActor.LINA
                                battleFlow = BattleFlowState.PLAYER_COMMAND
                                battleBannerText = "Turno de Lina — Alvo: ${focusTarget.displayName}"
                                emitHudSnapshot()
                            }
                            return
                        }
                    } else {
                        linaPendingSkill = null
                        linaPendingAction = null
                    }
                }

                // Tick Rafah's independent IP timeline & exact Hero-matching ACT spell cast timer!
                if (rafahInBattle) {
                    updateRafahCombatAnimation(dt, focusTarget)
                    if (rafahHp > 0) {
                        val queuedRafah = rafahPendingSkill
                        if (rafahActionTimer > 0f) {
                            rafahActionTimer = (rafahActionTimer - dt).coerceAtLeast(0f)
                        } else if (!rafahAttackActive && rafahActMode == ActorActMode.NONE && CombatHitRules.shouldAdvanceIp(rafahHurtTimer)) {
                            val rSpdMult = if (rafahSpdBuffTurns > 0) 1.45f else 1.0f
                            if (queuedRafah != null) {
                                // Match Hero & Lina's exact star-scaled cast wait speed from IP_COM_POINT -> IP_ACT_POINT!
                                val rCastRate = rafahStatsSnapshot().effectiveCastSpeed(queuedRafah) * rSpdMult
                                rafahIp = (rafahIp + rCastRate * dt).coerceAtMost(IP_ACT_POINT)
                                rafahChargeSparkAccum += dt
                                if (rafahChargeSparkAccum >= 0.085f) {
                                    rafahChargeSparkAccum = 0f
                                    val c = chargeColorForSkill(queuedRafah, rafahPendingAction)
                                    spawnRisingAuraSparks(rafahPos, c.first, c.second, c.third, 2, 1.15f)
                                }
                            } else {
                                rafahIp = (rafahIp + rafahIpSpeed * rSpdMult * dt).coerceAtMost(IP_COM_POINT)
                            }
                        }
                        if (queuedRafah != null && !rafahAttackActive && !linaAttackActive && rafahActMode == ActorActMode.NONE && rafahActionTimer <= 0f && rafahIp >= IP_ACT_POINT && heroActMode == ActorActMode.NONE) {
                            val tgt = living.firstOrNull { it.slotId == rafahPendingTargetSlotId } ?: focusTarget
                            val act = rafahPendingAction
                            rafahPendingSkill = null
                            rafahPendingAction = null
                            performRafahAttack(act, queuedRafah, tgt)
                            return
                        } else if (queuedRafah == null && heroActMode == ActorActMode.NONE && !linaAttackActive && !rafahAttackActive && rafahActMode == ActorActMode.NONE && rafahActionTimer <= 0f && rafahIp >= IP_COM_POINT) {
                            rafahIp = IP_COM_POINT
                            if (autoBattleMode == AutoBattleMode.ATTACK) {
                                val chargingFoe = living.firstOrNull { it.isChargingAct }
                                val target = chargingFoe ?: focusTarget
                                val action = if (chargingFoe != null || target.actMode == ActorActMode.MISS_STUN || battleTurnCount % 3 == 2) {
                                    BattleAction.CRITICAL
                                } else {
                                    BattleAction.COMBO
                                }
                                performRafahAttack(action, null, target)
                            } else if (autoBattleMode == AutoBattleMode.MAGIC) {
                                val rs = rafahStatsSnapshot()
                                val chargingFoe = living.firstOrNull { it.isChargingAct }
                                val target = chargingFoe ?: focusTarget
                                val cancelSp = if (chargingFoe != null) {
                                    RpgCatalog.rafahSkills.firstOrNull { RpgCatalog.isSkillUnlocked(it, rs) && it.canCancel && rafahSp >= it.cost }
                                } else null
                                val autoSkill = when {
                                    cancelSp != null -> cancelSp
                                    rafahAtkBuffTurns <= 0 && rafahSp >= 18 -> RpgCatalog.skillById("rafah_4")
                                    rafahLevel >= 24 && rafahSp >= 48 -> RpgCatalog.skillById("rafah_6")
                                    rafahSp >= 24 -> RpgCatalog.skillById("rafah_2")
                                    else -> RpgCatalog.rafahSkills.firstOrNull { RpgCatalog.isSkillUnlocked(it, rs) && rafahSp >= it.cost }
                                        ?: RpgCatalog.mpSkills.firstOrNull { RpgCatalog.isSkillUnlocked(it, rs) && !RpgCatalog.isSelfSkill(it) && rafahMp >= it.cost }
                                }
                                if (autoSkill != null) queueRafahSkill(autoSkill, target)
                                else performRafahAttack(if (chargingFoe != null) BattleAction.CRITICAL else BattleAction.COMBO, null, target)
                            } else {
                                activeCommandActor = PartyActor.RAFAH
                                battleFlow = BattleFlowState.PLAYER_COMMAND
                                battleBannerText = "Turno de Rafah — Alvo: ${focusTarget.displayName}"
                                emitHudSnapshot()
                            }
                            return
                        }
                    } else {
                        rafahPendingSkill = null
                        rafahPendingAction = null
                    }
                }

                if (heroActMode == ActorActMode.NONE && heroQueuedAction == null && heroIp >= IP_COM_POINT) {
                    heroIp = IP_COM_POINT
                    activeCommandActor = PartyActor.HERO
                    heroVel = Vec3.ZERO; heroGroundSpeed = 0f; heroMoveSpeedNorm = 0f
                    battleFlow = BattleFlowState.PLAYER_COMMAND
                    val chargingFoe = living.firstOrNull { it.isChargingAct }
                    battleBannerText = if (chargingFoe != null) {
                        "${chargingFoe.displayName} conjurando! Use Crítico para CANCEL!"
                    } else {
                        "Seu Comando — Alvo: ${focusTarget.displayName}"
                    }
                    emitHudSnapshot()
                    return
                }

                if (heroActMode == ActorActMode.NONE && heroQueuedAction != null && heroIp >= IP_ACT_POINT) {
                    if (heroQueuedAction == BattleAction.COMBO || heroQueuedAction == BattleAction.CRITICAL) {
                        startHeroNormalAttack(heroQueuedAction!!, focusTarget)
                    } else {
                        beginHeroActExecution(heroQueuedAction!!, focusTarget)
                    }
                    return
                }

                // Launch normal physical enemy strikes CONCURRENTLY when IP reaches ACT point!
                for (slot in living) {
                    if (slot.isBusyWithNormalAction) continue
                    if (!slot.queuedIsSkill && !slot.isBossPart && slot.ip >= IP_ACT_POINT) {
                        startEnemyNormalAttack(slot)
                    }
                }

                // Freeze battlefield ONLY for MP spells or boss-part cinematic executions!
                if (heroActMode == ActorActMode.NONE) {
                    val readyFreezeEnemy = living
                        .filter {
                            val isDummy = it.entity.archetype == MonsterArchetype.STRAW_DUMMY
                            (isDummy || !it.isBusyWithNormalAction) && (it.queuedIsSkill || it.isBossPart || isDummy) && it.ip >= IP_ACT_POINT
                        }
                        .maxByOrNull { it.ip }
                    if (readyFreezeEnemy != null) {
                        if (readyFreezeEnemy.entity.archetype == MonsterArchetype.STRAW_DUMMY) {
                            readyFreezeEnemy.actMode = ActorActMode.NONE
                            readyFreezeEnemy.missStunIndicator = false
                            readyFreezeEnemy.queuedIsSkill = true
                            readyFreezeEnemy.queuedSkill = RpgCatalog.enemyFullHealSkill
                            readyFreezeEnemy.queuedActionLabel = "Cura Total"
                        }
                        readyFreezeEnemy.ip = IP_ACT_POINT
                        actingEnemySlotId = readyFreezeEnemy.slotId
                        heroActPhaseHits = 0
                        readyFreezeEnemy.stuckTimer = 0f
                        readyFreezeEnemy.strikeProg = 0f
                        battleFlow = BattleFlowState.ENEMY_ACTING
                        val castSkill = readyFreezeEnemy.queuedSkill
                        actorSubState = ActorMoveSubState.STRIKE
                        readyFreezeEnemy.strikeDur = if (castSkill?.buffType != null) 1.25f else 1.56f
                        battleTimer = readyFreezeEnemy.strikeDur
                        activeSpellSkill = castSkill
                        activeSpellAnimT = 0f
                        activeSpellStartPos = readyFreezeEnemy.entity.pos
                        activeSpellTargetPos = if (castSkill?.buffType != null) readyFreezeEnemy.entity.pos else heroPos
                        activeSpellBurstTime = 0f
                        readyFreezeEnemy.runSpeedNorm = 0f
                        arenaPhaseHint = castSkill?.name ?: readyFreezeEnemy.queuedActionLabel
                        if (castSkill != null) {
                            audioEngine?.playMonsterCast(readyFreezeEnemy.entity.archetype)
                        } else {
                            audioEngine?.playMonsterAttack(readyFreezeEnemy.entity.archetype)
                        }
                        battleBannerText = if (castSkill != null) {
                            "${readyFreezeEnemy.displayName} conjura ${castSkill.name}!"
                        } else {
                            "${readyFreezeEnemy.displayName}: ${readyFreezeEnemy.queuedActionLabel}!"
                        }
                        emitHudSnapshot()
                    }
                }
            }

            BattleFlowState.PLAYER_COMMAND -> {
                swordDrawnBlend = 1f
                heroActiveMove = if (stats.isGuarding) HeroAnimMove.GUARD else HeroAnimMove.COMBAT_STANCE
                heroMoveSpeedNorm = damp(heroMoveSpeedNorm, 0f, 10f, dt)
                if (heroDodgeTimer <= 0f) {
                    heroYaw = lerpAngle(heroYaw, yawFromDir(focusTarget.entity.pos.x - heroPos.x, focusTarget.entity.pos.z - heroPos.z), 1f - exp(-10f * dt))
                }

                chargeSparkAccum += dt
                val spawnSparksNow = chargeSparkAccum >= 0.085f
                if (spawnSparksNow) chargeSparkAccum = 0f
                for (slot in livingEnemySlots()) {
                    slot.runSpeedNorm = damp(slot.runSpeedNorm, 0f, 10f, dt)
                    slot.entity.animPhase += dt * (if (slot.isChargingAct) 3.6f else 2.2f)
                    if (spawnSparksNow && slot.isChargingAct) {
                        val col = chargeColorForEnemy(slot)
                        spawnRisingAuraSparks(slot.entity.pos, col.first, col.second, col.third, 2, 1.25f)
                    }
                }
                if (autoBattleEnabled) {
                    autoAiDelayTimer -= dt
                    if (autoAiDelayTimer <= 0f) {
                        autoAiDelayTimer = 0.42f
                        performAutoBattleAction(focusTarget)
                    }
                }
            }

            BattleFlowState.HERO_ACTING -> updateHeroActChoreography(focusTarget, dt)

            BattleFlowState.ENEMY_ACTING -> {
                val attacker = actingEnemySlot()
                if (attacker == null || attacker.isDefeated) {
                    actingEnemySlotId = null
                    battleFlow = BattleFlowState.RUNNING_IP
                } else {
                    updateEnemyActChoreography(attacker, dt)
                }
            }

            BattleFlowState.OUTCOME_WIN -> {
                // Classic JRPG victory dedication — stay here until player taps "Concluir"!
                victoryAnimElapsed += dt
                swordDrawnBlend = 1f
                swordDrawReach = 0f
                heroMoveSpeedNorm = damp(heroMoveSpeedNorm, 0f, 10f, dt)
                heroVel = Vec3.ZERO; heroGroundSpeed = 0f
                val didLevelUp = battleVictoryResult?.leveledUp == true
                if (didLevelUp && victoryAnimElapsed < 1.28f) {
                    heroActiveMove = HeroAnimMove.VICTORY_LEVEL_UP
                    heroActionAnimT = (victoryAnimElapsed / 1.28f).coerceIn(0f, 1f)
                    if (!victoryLandBurstDone && heroActionAnimT >= 0.74f) {
                        victoryLandBurstDone = true
                        triggerImpactWave(heroPos, 1.0f, 0.85f, 0.28f)
                        spawnBurst(heroPos + Vec3(0f, 0.9f, 0f), 26, 1.0f, 0.84f, 0.30f)
                        screenShake = 0.28f
                    }
                } else {
                    heroActiveMove = HeroAnimMove.VICTORY_HOLD
                    heroActionAnimT = 0f
                }
                if (linaInBattle) updateLinaCombatAnimation(dt, focusTarget)
                if (rafahInBattle) updateRafahCombatAnimation(dt, focusTarget)
            }

            BattleFlowState.OUTCOME_LOSE -> {
                battleTimer -= dt
                if (battleTimer <= 0f) {
                    restoreExplorationState()
                    phase = GamePhase.DEFEAT
                    emitHudSnapshot()
                }
            }
        }
    }

    private fun strikeDurationFor(action: BattleAction, skill: SkillDef?): Float = when (action) {
        BattleAction.COMBO -> 1.26f
        BattleAction.CRITICAL -> 0.86f
        BattleAction.SPECIAL -> when (skill?.id) {
            "sp_3" -> 1.88f // 3 clones + giant sky greatsword
            "sp_4" -> 1.12f // self buff roar
            "sp_5" -> 2.08f // Akuma 5-hit glide blitz + jump dunk
            "sp_6" -> 2.18f // slow 360 flip + stab + arena-shattering circle
            "sp_7" -> 2.28f // 3 magma clones + dunk + colossal sky sword
            "sp_8" -> 2.85f // Fúria do Dragão (Grandia Dragon Cut / Heaven & Earth Cut)
            else -> 1.24f
        }
        BattleAction.MAGIC -> when (skill?.id) {
            "mp3_magma" -> 2.28f // Meteor cutscene!
            "mp2_volcano", "mp2_dragon", "mp2_cyclone", "mp3_storm", "mp3_primordial" -> 1.96f
            else -> 1.66f
        }
        else -> 0.68f
    }

    private fun triggerSuperCutIn(
        name: String,
        subtitle: String,
        accentHex: Long,
        secondaryHex: Long,
        duration: Float,
        isUltimate: Boolean,
        isMagic: Boolean = false,
        isLina: Boolean = false,
        isRafah: Boolean = false,
    ) {
        superCutInName = name
        superCutInSubtitle = subtitle
        superCutInColorHex = accentHex
        superCutInSecondaryHex = secondaryHex
        superCutInDuration = duration
        superCutInTimer = duration
        superCutInIsUltimate = isUltimate
        superCutInIsMagic = isMagic
        superCutInIsLina = isLina
        superCutInIsRafah = isRafah
        audioEngine?.playCancelHit()
        emitHudSnapshot()
    }

    private fun beginHeroActExecution(action: BattleAction, target: BattleEnemySlot) {
        heroActPhaseHits = 0
        heroActionAnimT = 0f
        afterimageSpawnAccum = 0f
        battleFlow = BattleFlowState.HERO_ACTING
        deferSpecialDamageActive = (action == BattleAction.SPECIAL || action == BattleAction.MAGIC)
        deferredHeroHits.clear()
        val isMelee = action == BattleAction.COMBO || action == BattleAction.CRITICAL || action == BattleAction.SPECIAL

        if (action == BattleAction.SPECIAL) {
            val skill = heroQueuedSkill
            if (skill != null) {
                val nextSp = if (debugInfiniteMpSp) stats.maxFury else (stats.fury - skill.cost).coerceAtLeast(0)
                stats = applySkillMastery(stats.copy(fury = nextSp), skill)
            }
            audioEngine?.playActorAttackVoice(PartyActor.HERO, intense = true)
            // Reserve Marvel vs Capcom Super Cut-In strictly for HIGH-LEVEL ULTIMATE techniques (sp_8 Lv.32 & MP3)!
            if (skill?.id == "sp_8") {
                triggerSuperCutIn(
                    name = skill.name,
                    subtitle = "TÉCNICA SUPREMA • CORTE DO DRAGÃO",
                    accentHex = 0xFFFF6D00L,
                    secondaryHex = 0xFF8EF4FFL,
                    duration = 1.28f,
                    isUltimate = true,
                )
            }
            if (skill?.id == "sp_4" || skill?.id == "sp_6" || skill?.id == "sp_8") {
                // Buff (sp_4), arena-shattering flip/stab (sp_6), and Dragon Fury (sp_8) execute in place!
                actorSubState = ActorMoveSubState.STRIKE
                battleTimer = strikeDurationFor(action, skill)
                arenaPhaseHint = skill.name
            } else {
                actorSubState = ActorMoveSubState.RUN_TO_TARGET
                battleTimer = 1.6f
                arenaPhaseHint = skill?.name ?: "Técnica SP!"
            }
        } else if (action == BattleAction.MAGIC) {
            val skill = heroQueuedSkill
            if (skill != null) {
                val nextMp = if (debugInfiniteMpSp) stats.maxMp else (stats.mp - skill.cost).coerceAtLeast(0)
                stats = applySkillMastery(
                    stats.copy(
                        mp = nextMp,
                        isGuarding = stats.isGuarding || skill.grantsGuard,
                    ),
                    skill,
                )
                if (skill.grade >= 3) {
                    when (skill.id) {
                        "mp3_storm" -> triggerSuperCutIn(
                            name = skill.name,
                            subtitle = "MAGIA SUPREMA • TEMPESTADE ASTRAL",
                            accentHex = 0xFF3FD8FFL,
                            secondaryHex = 0xFFFFE57FL,
                            duration = 1.12f,
                            isUltimate = true,
                            isMagic = true,
                        )
                        "mp3_magma" -> triggerSuperCutIn(
                            name = skill.name,
                            subtitle = "MAGIA SUPREMA • JUÍZO METEÓRICO",
                            accentHex = 0xFFFF5A1FL,
                            secondaryHex = 0xFFFFD166L,
                            duration = 1.24f,
                            isUltimate = true,
                            isMagic = true,
                        )
                        "mp3_primordial" -> triggerSuperCutIn(
                            name = skill.name,
                            subtitle = "ARCANA ABSOLUTA • 4 ELEMENTOS",
                            accentHex = 0xFF9E5CFFL,
                            secondaryHex = 0xFF4CF4FFL,
                            duration = 1.36f,
                            isUltimate = true,
                            isMagic = true,
                        )
                        else -> triggerSuperCutIn(
                            name = skill.name,
                            subtitle = "MAGIA SUPREMA • GRAU III",
                            accentHex = skill.elements.firstOrNull()?.colorHex ?: 0xFFFF9E3DL,
                            secondaryHex = skill.elements.getOrNull(1)?.colorHex ?: 0xFFFFFFFFL,
                            duration = 1.10f,
                            isUltimate = true,
                            isMagic = true,
                        )
                    }
                }
            }
            activeSpellSkill = skill
            activeSpellAnimT = 0f
            activeSpellStartPos = heroPos
            activeSpellTargetPos = target.entity.pos
            actorSubState = ActorMoveSubState.STRIKE
            battleTimer = strikeDurationFor(action, skill)
            arenaPhaseHint = skill?.name ?: "Magia Elemental!"
        } else if (isMelee) {
            actorSubState = ActorMoveSubState.RUN_TO_TARGET
            battleTimer = 2.4f // Safety timeout while sprinting across arena
            arenaPhaseHint = "Avançando em ${target.displayName}!"
        } else {
            actorSubState = ActorMoveSubState.STRIKE
            battleTimer = 0.68f
            if (action == BattleAction.GUARD) {
                stats = stats.copy(isGuarding = true, fury = (stats.fury + 20).coerceAtMost(stats.maxFury))
                battleBannerText = "Guarda erguida (+20 SP)"
            }
        }
        emitHudSnapshot()
    }

    /**
     * Authentic Grandia II attack loop on the expanded forest clearing:
     * 1. RUN_TO_TARGET: Hero sprints (or Akuma-glides!) across the clearing right up to the target.
     * 2. STRIKE: Executes animated Combo, Critical, dramatic SP signature, or distinct MP spell.
     * 3. RETREAT_RUN: Hero sprints to a fresh tactical flanking spot in the clearing.
     */
    private fun updateHeroActChoreography(initialTarget: BattleEnemySlot, dt: Float) {
        val action = heroQueuedAction ?: BattleAction.COMBO
        battleTimer -= dt
        val slot = if (!initialTarget.isDefeated) initialTarget else (livingEnemySlots().firstOrNull() ?: initialTarget)
        val enemy = slot.entity

        val comboSeq = if (battleTurnCount % 2 == 0) {
            arrayOf(HeroAnimMove.COMBO_DIAG_DOWN, HeroAnimMove.COMBO_RISING_UP, HeroAnimMove.COMBO_WIDE_SWEEP)
        } else {
            arrayOf(HeroAnimMove.COMBO_WIDE_SWEEP, HeroAnimMove.COMBO_DIAG_DOWN, HeroAnimMove.COMBO_THRUST_LUNGE)
        }
        val critMove = if (battleTurnCount % 2 == 0) HeroAnimMove.CRIT_OVERHEAD_SLAM else HeroAnimMove.CRIT_HEAVY_CROSS

        when (actorSubState) {
            ActorMoveSubState.RUN_TO_TARGET -> {
                val isAkumaDash = (action == BattleAction.SPECIAL && heroQueuedSkill?.id == "sp_5")
                heroActiveMove = if (isAkumaDash) HeroAnimMove.SP_AKUMA_GLIDE else HeroAnimMove.IDLE_OR_RUN
                val attackStandOff = enemy.archetype.hitRadius + (if (isAkumaDash) 1.35f else 1.15f)
                val dashSpeed = if (isAkumaDash) 10.8f else 6.2f
                val arrived = steerHeroToward(enemy.pos, speed = dashSpeed, arriveDist = attackStandOff, dt = dt)

                if (isAkumaDash || (action == BattleAction.SPECIAL && (heroQueuedSkill?.id == "sp_3" || heroQueuedSkill?.id == "sp_7"))) {
                    afterimageSpawnAccum += dt
                    if (afterimageSpawnAccum >= 0.045f) {
                        afterimageSpawnAccum = 0f
                        val isFlame = heroQueuedSkill?.id == "sp_7"
                        heroAfterimages.add(
                            HeroAfterimage(
                                pos = heroPos,
                                yawDeg = Math.toDegrees(heroYaw.toDouble()).toFloat(),
                                r = if (isFlame) 1.0f else 0.72f,
                                g = if (isFlame) 0.36f else 0.16f,
                                b = if (isFlame) 0.12f else 0.56f,
                                life = 0.42f,
                                maxLife = 0.42f,
                            ),
                        )
                    }
                }

                // Everyone else on the IP bar STOPS during hero execution (including RUN_TO_TARGET)!
                tickEnemyIdleAnimOnly(dt)
                chargeSparkAccum += dt
                if (chargeSparkAccum >= 0.085f) {
                    chargeSparkAccum = 0f
                    for (s in livingEnemySlots()) {
                        if (s.isChargingAct) {
                            val col = chargeColorForEnemy(s)
                            spawnRisingAuraSparks(s.entity.pos, col.first, col.second, col.third, 2, 1.25f)
                        }
                    }
                }

                if (arrived || battleTimer <= 0f) {
                    heroYaw = yawFromDir(enemy.pos.x - heroPos.x, enemy.pos.z - heroPos.z)
                    actorSubState = ActorMoveSubState.STRIKE
                    heroActionAnimT = 0f
                    heroActPhaseHits = 0
                    heroVel = Vec3.ZERO; heroGroundSpeed = 0f; heroMoveSpeedNorm = 0f
                    battleTimer = strikeDurationFor(action, heroQueuedSkill)
                    arenaPhaseHint = heroQueuedSkill?.name ?: action.displayName
                }
            }

            ActorMoveSubState.STRIKE -> {
                val totalDur = strikeDurationFor(action, heroQueuedSkill)
                val globalT = (1f - battleTimer / totalDur).coerceIn(0f, 1f)
                if (!(action == BattleAction.SPECIAL && heroQueuedSkill?.id == "sp_4")) {
                    heroYaw = yawFromDir(enemy.pos.x - heroPos.x, enemy.pos.z - heroPos.z)
                }

                // Everyone else on the IP bar stays STOPPED throughout execution/spell cast!
                tickEnemyIdleAnimOnly(dt)
                if (heroActPhaseHits == 0) {
                    chargeSparkAccum += dt
                    if (chargeSparkAccum >= 0.085f) {
                        chargeSparkAccum = 0f
                        for (s in livingEnemySlots()) {
                            if (s.isChargingAct) {
                                val col = chargeColorForEnemy(s)
                                spawnRisingAuraSparks(s.entity.pos, col.first, col.second, col.third, 2, 1.25f)
                            }
                        }
                    }
                }

                when (action) {
                    BattleAction.COMBO -> {
                        val segIdx = when {
                            globalT < 0.34f -> 0
                            globalT < 0.67f -> 1
                            else -> 2
                        }
                        val localT = when (segIdx) {
                            0 -> (globalT / 0.34f).coerceIn(0f, 1f)
                            1 -> ((globalT - 0.34f) / 0.33f).coerceIn(0f, 1f)
                            else -> ((globalT - 0.67f) / 0.33f).coerceIn(0f, 1f)
                        }
                        heroActiveMove = comboSeq[segIdx]
                        heroActionAnimT = localT

                        if (heroActPhaseHits == 0 && localT >= 0.40f) {
                            heroActPhaseHits = 1
                            triggerHeroSlash(comboSeq[0], 1.0f)
                            applyHeroHitToSlot(slot, 0.56f, false, 0.30f, "COMBO 1!", knockSpeed = 2.4f)
                        } else if (heroActPhaseHits == 1 && segIdx >= 1 && localT >= 0.38f) {
                            heroActPhaseHits = 2
                            triggerHeroSlash(comboSeq[1], 1.10f)
                            applyHeroHitToSlot(slot, 0.60f, false, 0.32f, "COMBO x2!", knockSpeed = 3.2f)
                        } else if (heroActPhaseHits == 2 && segIdx == 2 && localT >= 0.38f) {
                            heroActPhaseHits = 3
                            triggerHeroSlash(comboSeq[2], 1.25f)
                            stats = stats.copy(fury = (stats.fury + 20).coerceAtMost(stats.maxFury))
                            applyHeroHitToSlot(slot, 0.74f, false, 0.48f, "COMBO x3!", knockSpeed = 5.8f)
                        }
                    }
                    BattleAction.CRITICAL -> {
                        heroActiveMove = critMove
                        heroActionAnimT = globalT
                        if (heroActPhaseHits == 0 && globalT >= 0.48f) {
                            heroActPhaseHits = 1
                            triggerHeroSlash(critMove, 1.32f)
                            stats = stats.copy(fury = (stats.fury + 16).coerceAtMost(stats.maxFury))
                            val label = if (critMove == HeroAnimMove.CRIT_OVERHEAD_SLAM) "QUEBRA-ELMO!" else "TALHO BRUTAL!"
                            applyHeroHitToSlot(slot, 1.26f, true, 0.45f, label, knockSpeed = 10.2f)
                            triggerImpactWave(enemy.pos, 1.0f, 0.62f, 0.22f)
                            spawnDust(enemy.pos + Vec3(0f, 0.08f, 0f), 10, 0.72f, 0.58f, 0.40f)
                        }
                    }
                    BattleAction.SPECIAL -> {
                        val spSkill = heroQueuedSkill
                        val spId = spSkill?.id ?: "sp_1"
                        val totalMult = if (spSkill != null) stats.effectivePowerMult(spSkill) else 2.1f
                        val hits = spSkill?.hitCount ?: 2
                        val wDelay = (spSkill?.waitDelay ?: 18f) / hits.coerceAtLeast(1)
                        val aDelay = (spSkill?.actDelay ?: 28f) / hits.coerceAtLeast(1)
                        val canCancel = spSkill?.canCancel ?: true
                        val spLabel = (spSkill?.name ?: "LÂMINA NEGRA").uppercase() + "!"
                        val spElemColor = spSkill?.elements?.firstOrNull()?.let { colorTriple(it.colorHex) }
                            ?: Triple(1.0f, 0.68f, 0.26f)
                        val spElems = spSkill?.elements.orEmpty()
                        heroSlashColorOverride = spSkill?.elements?.firstOrNull()?.let { colorTriple(it.colorHex) }

                        fun dealSpHit(multPart: Float, knock: Float, allArena: Boolean = false, cleaveNearby: Boolean = true) {
                            applyHeroHitToSlot(slot, multPart, canCancel, 0.48f, spLabel, knockSpeed = knock, waitDelay = wDelay, actDelay = aDelay, burstColor = spElemColor, attackElements = spElems)
                            if (allArena || cleaveNearby) {
                                for (other in livingEnemySlots()) {
                                    if (other.slotId == slot.slotId) continue
                                    if (allArena || (other.entity.pos - enemy.pos).length() <= 4.6f) {
                                        val scale = if (allArena) 0.90f else 0.62f
                                        applyHeroHitToSlot(other, multPart * scale, canCancel, 0.34f, spLabel, knockSpeed = knock * 0.7f, waitDelay = wDelay * 0.6f, actDelay = aDelay * 0.6f, burstColor = spElemColor, attackElements = spElems, isSplash = true)
                                    }
                                }
                            }
                        }

                        when (spId) {
                            "sp_3" -> {
                                // Lâmina Negra: 3 shadow clones slash in sequence -> colossal sky greatsword crashes down!
                                spCloneTargetPos = enemy.pos
                                spCloneColor = Triple(0.68f, 0.36f, 1.0f)
                                heroActiveMove = if (globalT < 0.66f) HeroAnimMove.SPECIAL_WHIRLWIND else HeroAnimMove.SP_DUNK_SLAM
                                heroActionAnimT = if (globalT < 0.66f) (globalT / 0.66f) else ((globalT - 0.66f) / 0.34f)

                                if (heroActPhaseHits == 0 && globalT >= 0.16f) {
                                    heroActPhaseHits = 1; spCloneIndex = 1; spActiveCloneFlashTimer = 0.36f
                                    triggerHeroSlash(HeroAnimMove.COMBO_DIAG_DOWN, 1.32f)
                                    dealSpHit(totalMult * 0.18f, 2.2f, cleaveNearby = false)
                                } else if (heroActPhaseHits == 1 && globalT >= 0.34f) {
                                    heroActPhaseHits = 2; spCloneIndex = 2; spActiveCloneFlashTimer = 0.36f
                                    triggerHeroSlash(HeroAnimMove.COMBO_RISING_UP, 1.38f)
                                    dealSpHit(totalMult * 0.20f, 2.8f, cleaveNearby = false)
                                } else if (heroActPhaseHits == 2 && globalT >= 0.52f) {
                                    heroActPhaseHits = 3; spCloneIndex = 3; spActiveCloneFlashTimer = 0.36f
                                    triggerHeroSlash(HeroAnimMove.COMBO_WIDE_SWEEP, 1.48f)
                                    dealSpHit(totalMult * 0.22f, 3.6f, cleaveNearby = true)
                                } else if (heroActPhaseHits == 3 && globalT >= 0.78f) {
                                    heroActPhaseHits = 4
                                    spSkySwordDuration = 1.15f
                                    spSkySwordTimer = spSkySwordDuration
                                    spSkySwordPos = enemy.pos
                                    spSkySwordColor = Triple(0.76f, 0.84f, 1.0f)
                                    spSkySwordScale = 1.18f
                                    screenShake = 0.92f
                                    audioEngine?.playSkillSfx("sp_3", ElementType.WIND, 3)
                                    triggerImpactWave(enemy.pos, 0.68f, 0.42f, 1.0f)
                                    spawnBurst(enemy.pos + Vec3(0f, 1.4f, 0f), 42, 0.72f, 0.48f, 1.0f)
                                    dealSpHit(totalMult * 0.42f, 12.2f, cleaveNearby = true)
                                }
                            }
                            "sp_4" -> {
                                // Fúria Relâmpago: Super Speed + Attack self-buff (4 turns!)
                                heroActiveMove = HeroAnimMove.SP_POWER_BUFF
                                heroActionAnimT = globalT
                                if (heroActPhaseHits == 0 && globalT >= 0.44f) {
                                    heroActPhaseHits = 1
                                    heroAtkBuffTurns = 4
                                    heroSpdBuffTurns = 4
                                    battleCancelFlashText = "VEL+ & ATQ+!"
                                    battleBannerText = "Fúria Relâmpago: Super Velocidade e Ataque (4 turnos)!"
                                    cancelFlashTimer = 1.45f
                                    triggerImpactWave(heroPos, 1.0f, 0.84f, 0.26f)
                                    spawnBurst(heroPos + Vec3(0f, 1.35f, 0f), 38, 1.0f, 0.88f, 0.30f)
                                    spawnBurst(heroPos + Vec3(0f, 1.05f, 0f), 26, 0.38f, 0.98f, 0.86f)
                                    audioEngine?.playSkillSfx("sp_4", ElementType.WIND, 2)
                                    emitHudSnapshot()
                                }
                            }
                            "sp_5" -> {
                                // Fenda Ígnea (Akuma Raging Demon!): 5 rapid slashes launching enemy up -> high jump & magma sword dunk!
                                val isDunkPhase = globalT >= 0.60f
                                heroActiveMove = if (!isDunkPhase) HeroAnimMove.SP_AKUMA_GLIDE else HeroAnimMove.SP_DUNK_SLAM
                                heroActionAnimT = if (!isDunkPhase) (globalT / 0.60f) else ((globalT - 0.60f) / 0.40f)
                                spCloneTargetPos = enemy.pos
                                spCloneColor = Triple(1.0f, 0.22f, 0.20f)
                                val thresholds = floatArrayOf(0.11f, 0.21f, 0.31f, 0.41f, 0.51f)
                                if (heroActPhaseHits < 5 && globalT >= thresholds[heroActPhaseHits]) {
                                    heroActPhaseHits++
                                    spCloneIndex = heroActPhaseHits
                                    spActiveCloneFlashTimer = 0.24f
                                    val dashMove = comboSeq[heroActPhaseHits % comboSeq.size]
                                    triggerHeroSlash(dashMove, 1.30f)
                                    heroAfterimages.add(
                                        HeroAfterimage(heroPos + Vec3(sin(globalTime * 40f) * 0.45f, 0f, cos(globalTime * 40f) * 0.45f), Math.toDegrees(heroYaw.toDouble()).toFloat(), 0.95f, 0.16f, 0.28f, 0.38f, 0.38f),
                                    )
                                    if (!slot.isBossPart) {
                                        slot.airLiftY = (slot.airLiftY + 0.46f).coerceAtMost(2.25f)
                                    }
                                    dealSpHit(totalMult * 0.12f, 1.6f, cleaveNearby = false)
                                } else if (heroActPhaseHits == 5 && globalT >= 0.84f) {
                                    heroActPhaseHits = 6
                                    if (!slot.isBossPart) slot.airLiftY = 0f
                                    spMagmaPillarTimer = 1.05f
                                    spMagmaPillarPos = enemy.pos
                                    screenShake = 1.0f
                                    triggerHeroSlash(HeroAnimMove.SP_DUNK_SLAM, 1.68f)
                                    triggerImpactWave(enemy.pos, 1.0f, 0.38f, 0.10f)
                                    spawnBurst(enemy.pos + Vec3(0f, 0.6f, 0f), 48, 1.0f, 0.42f, 0.12f)
                                    spawnDust(enemy.pos + Vec3(0f, 0.08f, 0f), 16, 0.85f, 0.48f, 0.24f)
                                    audioEngine?.playSkillSfx("sp_5", ElementType.FIRE, 3)
                                    dealSpHit(totalMult * 0.44f, 13.5f, cleaveNearby = true)
                                }
                            }
                            "sp_6" -> {
                                // Círculo Glacial: slow 360 flip -> sword stabbed in earth -> giant shattering magic circle AoE!
                                heroActiveMove = HeroAnimMove.SP_FLIP_STAB_CIRCLE
                                heroActionAnimT = globalT
                                if (heroActPhaseHits == 0 && globalT >= 0.56f) {
                                    heroActPhaseHits = 1
                                    spCircleDuration = 1.65f
                                    spCircleTimer = spCircleDuration
                                    spCirclePos = heroPos
                                    spCircleColor = Triple(0.32f, 0.90f, 1.0f)
                                    screenShake = 0.98f
                                    audioEngine?.playSkillSfx("sp_6", ElementType.WATER, 3)
                                    triggerImpactWave(heroPos, 0.40f, 0.94f, 1.0f)
                                    spawnBurst(heroPos + Vec3(0f, 0.4f, 0f), 50, 0.44f, 0.92f, 1.0f)
                                    spawnDust(heroPos + Vec3(0f, 0.08f, 0f), 22, 0.72f, 0.84f, 0.92f)
                                    dealSpHit(totalMult, 10.5f, allArena = true)
                                }
                            }
                            "sp_7" -> {
                                // Execução Vulcânica: 3 flaming clones -> magma dunk + colossal flaming sky sword AoE!
                                spCloneTargetPos = enemy.pos
                                spCloneColor = Triple(1.0f, 0.42f, 0.12f)
                                heroActiveMove = if (globalT < 0.58f) HeroAnimMove.SPECIAL_WHIRLWIND else HeroAnimMove.SP_DUNK_SLAM
                                heroActionAnimT = if (globalT < 0.58f) (globalT / 0.58f) else ((globalT - 0.58f) / 0.42f)
                                if (heroActPhaseHits == 0 && globalT >= 0.16f) {
                                    heroActPhaseHits = 1; spCloneIndex = 1; spActiveCloneFlashTimer = 0.36f
                                    triggerHeroSlash(HeroAnimMove.COMBO_WIDE_SWEEP, 1.40f)
                                    dealSpHit(totalMult * 0.18f, 3.0f, allArena = true)
                                } else if (heroActPhaseHits == 1 && globalT >= 0.34f) {
                                    heroActPhaseHits = 2; spCloneIndex = 2; spActiveCloneFlashTimer = 0.36f
                                    triggerHeroSlash(HeroAnimMove.COMBO_RISING_UP, 1.45f)
                                    dealSpHit(totalMult * 0.20f, 3.8f, allArena = true)
                                } else if (heroActPhaseHits == 2 && globalT >= 0.50f) {
                                    heroActPhaseHits = 3; spCloneIndex = 3; spActiveCloneFlashTimer = 0.36f
                                    triggerHeroSlash(HeroAnimMove.COMBO_DIAG_DOWN, 1.52f)
                                    dealSpHit(totalMult * 0.22f, 4.6f, allArena = true)
                                } else if (heroActPhaseHits == 3 && globalT >= 0.80f) {
                                    heroActPhaseHits = 4
                                    spSkySwordDuration = 1.35f
                                    spSkySwordTimer = spSkySwordDuration
                                    spSkySwordPos = enemy.pos
                                    spSkySwordColor = Triple(1.0f, 0.48f, 0.14f)
                                    spSkySwordScale = 1.48f
                                    spMagmaPillarTimer = 1.2f
                                    spMagmaPillarPos = enemy.pos
                                    screenShake = 1.0f
                                    audioEngine?.playSkillSfx("sp_7", ElementType.FIRE, 3)
                                    triggerImpactWave(enemy.pos, 1.0f, 0.46f, 0.12f)
                                    spawnBurst(enemy.pos + Vec3(0f, 1.5f, 0f), 56, 1.0f, 0.52f, 0.16f)
                                    dealSpHit(totalMult * 0.45f, 14.0f, allArena = true)
                                }
                            }
                            "sp_8" -> {
                                // Fúria do Dragão (Grandia Dragon Cut / Heaven & Earth Cut):
                                // Gather energy -> towering leap -> slam blade into floor -> glowing fissures + erupting fire & cyan pillars across ENTIRE arena!
                                heroActiveMove = HeroAnimMove.SP_DRAGON_FURY
                                heroActionAnimT = globalT
                                chargeSparkAccum += dt
                                if (globalT < 0.34f && chargeSparkAccum >= 0.05f) {
                                    chargeSparkAccum = 0f
                                    spawnRisingAuraSparks(heroPos, 1.0f, 0.56f, 0.14f, 4, 1.45f)
                                    spawnRisingAuraSparks(heroPos, 0.54f, 0.94f, 1.0f, 2, 1.15f)
                                }
                                if (heroActPhaseHits == 0 && globalT >= 0.36f) {
                                    heroActPhaseHits = 1
                                    spDragonFuryDuration = 2.05f
                                    spDragonFuryTimer = spDragonFuryDuration
                                    spDragonFuryPos = heroPos
                                    screenShake = 1.0f
                                    triggerHeroSlash(HeroAnimMove.SP_DRAGON_FURY, 1.85f)
                                    triggerImpactWave(heroPos, 1.0f, 0.54f, 0.12f)
                                    spawnBurst(heroPos + Vec3(0f, 0.35f, 0f), 48, 1.0f, 0.62f, 0.18f)
                                    spawnDust(heroPos + Vec3(0f, 0.08f, 0f), 26, 0.92f, 0.56f, 0.24f)
                                    audioEngine?.playSkillSfx("sp_8", ElementType.EARTH, 3)
                                    dealSpHit(totalMult * 0.18f, 5.2f, allArena = true)
                                } else if (heroActPhaseHits == 1 && globalT >= 0.50f) {
                                    heroActPhaseHits = 2
                                    screenShake = 0.92f
                                    audioEngine?.playMagic(ElementType.FIRE, 3)
                                    for (s in livingEnemySlots()) {
                                        spawnBurst(s.entity.pos + Vec3(0f, 1.2f, 0f), 26, 1.0f, 0.44f, 0.10f)
                                    }
                                    dealSpHit(totalMult * 0.18f, 6.0f, allArena = true)
                                } else if (heroActPhaseHits == 2 && globalT >= 0.64f) {
                                    heroActPhaseHits = 3
                                    screenShake = 0.96f
                                    audioEngine?.playSkillSfx("mp2_volcano", ElementType.FIRE, 3)
                                    for (s in livingEnemySlots()) {
                                        triggerImpactWave(s.entity.pos, 0.56f, 0.95f, 1.0f)
                                        spawnBurst(s.entity.pos + Vec3(0f, 1.6f, 0f), 28, 0.64f, 0.95f, 1.0f)
                                    }
                                    dealSpHit(totalMult * 0.20f, 7.2f, allArena = true)
                                } else if (heroActPhaseHits == 3 && globalT >= 0.77f) {
                                    heroActPhaseHits = 4
                                    screenShake = 1.0f
                                    audioEngine?.playSkillSfx("mp2_cyclone", ElementType.WIND, 3)
                                    spawnBurst(heroPos + Vec3(0f, 2.4f, 0f), 40, 1.0f, 0.78f, 0.28f)
                                    dealSpHit(totalMult * 0.20f, 8.8f, allArena = true)
                                } else if (heroActPhaseHits == 4 && globalT >= 0.90f) {
                                    heroActPhaseHits = 5
                                    screenShake = 1.0f
                                    audioEngine?.playSkillSfx("mp3_magma", ElementType.FIRE, 3)
                                    triggerImpactWave(heroPos, 0.82f, 0.97f, 1.0f)
                                    spawnBurst(heroPos + Vec3(0f, 1.8f, 0f), 64, 1.0f, 0.68f, 0.20f)
                                    dealSpHit(totalMult * 0.34f, 15.0f, allArena = true)
                                }
                            }
                            else -> {
                                // sp_1 (Corte Duplo) & sp_2 (Quebra-Elmo)
                                heroActiveMove = if (hits == 1) HeroAnimMove.CRIT_OVERHEAD_SLAM else HeroAnimMove.SPECIAL_WHIRLWIND
                                heroActionAnimT = globalT
                                if (hits == 1) {
                                    if (heroActPhaseHits == 0 && globalT >= 0.45f) {
                                        heroActPhaseHits = 1
                                        triggerHeroSlash(HeroAnimMove.CRIT_OVERHEAD_SLAM, 1.45f)
                                        dealSpHit(totalMult, 11.2f)
                                        triggerImpactWave(enemy.pos, spElemColor.first, spElemColor.second, spElemColor.third)
                                    }
                                } else {
                                    if (heroActPhaseHits == 0 && globalT >= 0.34f) {
                                        heroActPhaseHits = 1
                                        triggerHeroSlash(HeroAnimMove.SPECIAL_WHIRLWIND, 1.30f)
                                        dealSpHit(totalMult * 0.45f, 4.8f)
                                    } else if (heroActPhaseHits == 1 && globalT >= 0.66f) {
                                        heroActPhaseHits = 2
                                        triggerHeroSlash(HeroAnimMove.SPECIAL_WHIRLWIND, 1.50f)
                                        dealSpHit(totalMult * 0.55f, 11.8f)
                                        triggerImpactWave(enemy.pos, spElemColor.first, spElemColor.second, spElemColor.third)
                                    }
                                }
                            }
                        }
                    }
                    BattleAction.MAGIC -> {
                        val mpSkill = heroQueuedSkill ?: activeSpellSkill
                        heroActiveMove = HeroAnimMove.CAST_SPELL
                        heroActionAnimT = globalT
                        activeSpellAnimT = globalT
                        activeSpellStartPos = heroPos
                        activeSpellTargetPos = if (mpSkill?.buffType != null) heroPos else enemy.pos
                        if (mpSkill != null) {
                            val col = colorTriple(mpSkill.elements.firstOrNull()?.colorHex ?: 0xFF72EFDD)
                            chargeSparkAccum += dt
                            if (globalT < 0.48f && chargeSparkAccum >= 0.055f) {
                                chargeSparkAccum = 0f
                                spawnRisingAuraSparks(heroPos, col.first, col.second, col.third, 3, 1.45f)
                            }
                            // Air-lift enemies inside Wind Lv1 whirlwind & Cyclone Lv2!
                            if (mpSkill.id == "mp1_wind" && globalT in 0.30f..0.60f && !slot.isBossPart) {
                                val u = ((globalT - 0.30f) / 0.30f).coerceIn(0f, 1f)
                                slot.airLiftY = sin(u * PI.toFloat() * 0.6f) * 2.35f
                            } else if (mpSkill.id == "mp2_cyclone" && globalT in 0.28f..0.60f) {
                                val u = ((globalT - 0.28f) / 0.32f).coerceIn(0f, 1f)
                                for (s in livingEnemySlots()) {
                                    if (!s.isBossPart) s.airLiftY = sin(u * PI.toFloat() * 0.6f) * 2.15f
                                }
                            }
                            val impactThreshold = if (mpSkill.id == "mp3_magma") 0.68f else 0.62f
                            if (heroActPhaseHits == 0 && globalT >= impactThreshold) {
                                heroActPhaseHits = 1
                                activeSpellBurstTime = if (mpSkill.grade >= 3) 1.25f else 1.05f
                                // Slam lifted wind victims back into the ground!
                                if (mpSkill.id == "mp1_wind" || mpSkill.id == "mp2_cyclone") {
                                    for (s in livingEnemySlots()) {
                                        if (s.airLiftY > 0.1f) {
                                            s.airLiftY = 0f
                                            spawnDust(s.entity.pos + Vec3(0f, 0.08f, 0f), 10, 0.68f, 0.62f, 0.50f)
                                        }
                                    }
                                }
                                val bt = mpSkill.buffType
                                if (bt != null) {
                                    when (bt) {
                                        BuffType.ATK_UP -> {
                                            heroAtkBuffTurns = 3
                                            battleCancelFlashText = "ATQ+ (FOGO)!"
                                            battleBannerText = "Fúria Ígnea ativa (+35% ATQ)!"
                                        }
                                        BuffType.DEF_UP -> {
                                            heroDefBuffTurns = 3
                                            battleCancelFlashText = "DEF+ (TERRA)!"
                                            battleBannerText = "Couraça de Terra ativa (+DEF)!"
                                        }
                                        BuffType.SPD_UP -> {
                                            heroSpdBuffTurns = 3
                                            battleCancelFlashText = "VEL+ (VENTO)!"
                                            battleBannerText = "Passo de Vento ativo (+45% VEL)!"
                                        }
                                        BuffType.HEAL -> {
                                            val heal = (mpSkill.healHp * RpgCatalog.starPowerMultiplier(stats.starsOf(mpSkill))).toInt().coerceAtLeast(48)
                                            stats = stats.copy(hp = (stats.hp + heal).coerceAtMost(stats.maxHp))
                                            battleLastDamageText = "+$heal PV"
                                            battleLastDamageToEnemy = false
                                            battleCancelFlashText = "CURA!"
                                            battleBannerText = "Fonte Cristalina restaura $heal PV!"
                                        }
                                    }
                                    cancelFlashTimer = 1.25f
                                    triggerImpactWave(heroPos, col.first, col.second, col.third)
                                    spawnBurst(heroPos + Vec3(0f, 1.35f, 0f), 32, col.first, col.second, col.third)
                                    audioEngine?.playBuff()
                                    emitHudSnapshot()
                                } else {
                                    screenShake = (screenShake + if (mpSkill.grade >= 3) 1.0f else 0.62f).coerceAtMost(1.0f)
                                    audioEngine?.playSkillSfx(mpSkill.id, mpSkill.elements.firstOrNull(), mpSkill.grade)
                                    val mult = stats.effectivePowerMult(mpSkill)
                                    val label = (mpSkill.comboLabel ?: mpSkill.name).uppercase() + "!"
                                    // Lightning Lv2 & Fire Dragon Lv2 are SINGLE TARGET; Volcano, Cyclone, Blizzard, Mud, Lv3 hit ALL!
                                    val isGroupSpell = mpSkill.grade >= 2 && mpSkill.id != "mp2_lightning" && mpSkill.id != "mp2_dragon"
                                    applyHeroHitToSlot(
                                        slot = slot,
                                        dmgMult = mult,
                                        isCancelCapable = false,
                                        stallSec = 0f,
                                        hitLabel = label,
                                        knockSpeed = 3.8f,
                                        waitDelay = 0f,
                                        actDelay = 0f,
                                        burstColor = col,
                                        attackElements = mpSkill.elements,
                                    )
                                    if (isGroupSpell) {
                                        for (other in livingEnemySlots()) {
                                            if (other.slotId == slot.slotId) continue
                                            applyHeroHitToSlot(
                                                slot = other,
                                                dmgMult = mult * 0.85f,
                                                isCancelCapable = false,
                                                stallSec = 0f,
                                                hitLabel = label,
                                                knockSpeed = 3.4f,
                                                waitDelay = 0f,
                                                actDelay = 0f,
                                                burstColor = col,
                                                attackElements = mpSkill.elements,
                                                isSplash = true,
                                            )
                                            triggerImpactWave(other.entity.pos, col.first, col.second, col.third)
                                            spawnBurst(other.entity.pos + Vec3(0f, 1.35f, 0f), 26, col.first, col.second, col.third)
                                        }
                                    }
                                    triggerImpactWave(enemy.pos, col.first, col.second, col.third)
                                    if (mpSkill.healHp > 0) {
                                        val heal = (mpSkill.healHp * RpgCatalog.starPowerMultiplier(stats.starsOf(mpSkill))).toInt()
                                        stats = stats.copy(hp = (stats.hp + heal).coerceAtMost(stats.maxHp))
                                        spawnBurst(heroPos + Vec3(0f, 1.35f, 0f), 20, 0.35f, 0.95f, 0.65f)
                                    }
                                    spawnBurst(enemy.pos + Vec3(0f, 1.35f, 0f), if (mpSkill.grade >= 3) 48 else 34, col.first, col.second, col.third)
                                }
                            }
                        }
                    }
                    BattleAction.GUARD -> {
                        heroActiveMove = HeroAnimMove.GUARD
                        heroActionAnimT = globalT
                        if (heroGuardGlow <= 0.1f) audioEngine?.playGuard()
                        heroGuardGlow = 1.0f
                    }
                    BattleAction.POTION -> {
                        heroActiveMove = HeroAnimMove.COMBAT_STANCE
                        heroActionAnimT = globalT
                        if (heroActPhaseHits == 0 && globalT >= 0.45f) {
                            heroActPhaseHits = 1
                            val heal = 75
                            stats = stats.copy(hp = (stats.hp + heal).coerceAtMost(stats.maxHp), potions = stats.potions - 1)
                            battleLastDamageText = "+$heal PV"; battleLastDamageToEnemy = false
                            audioEngine?.playPotion()
                            spawnBurst(heroPos + Vec3(0f, 1.35f, 0f), 18, 0.35f, 0.90f, 0.58f)
                        }
                    }
                    BattleAction.FLEE -> Unit
                }

                if (battleTimer <= 0f) {
                    // Flush ALL deferred SP / MP damage & defeats right AFTER the full animation ends!
                    if (deferSpecialDamageActive) {
                        flushDeferredHeroSpecialDamage()
                    }
                    if (action == BattleAction.FLEE) {
                        executeBattleFlee()
                        return
                    }
                    if (livingEnemySlots().isEmpty()) {
                        activeSpellSkill = null
                        activeSpellBurstTime = 0f
                        heroQueuedAction = null
                        heroQueuedSkill = null
                        pendingVictoryTransition = true
                        val maxDeath = battleEnemies.maxOfOrNull { it.deathTimer } ?: 0f
                        victoryDelayTimer = max(maxDeath, if (isBossBattle) 2.4f else 1.55f)
                        battleBannerText = if (isBossBattle) "A Dríade cai..." else "Inimigo derrotado!"
                        arenaPhaseHint = ""
                        emitHudSnapshot()
                        return
                    }

                    ensureValidTarget()
                    val isMelee = action == BattleAction.COMBO || action == BattleAction.CRITICAL || action == BattleAction.SPECIAL
                    if (isMelee) {
                        skirmishDir = -skirmishDir
                        skirmishAngle = normalizeAngle(skirmishAngle + skirmishDir * (1.15f + hashFloat(battleTurnCount * 31) * 0.65f))
                        val oppPositions = livingEnemySlots().map { it.entity.pos }
                        actorDestPos = BattleFormationGenerator.pickBattleArenaSpot(
                            opponentPositions = oppPositions,
                            preferredAngleRad = skirmishAngle,
                            desiredRadius = 4.6f,
                            entityRadius = 0.56f,
                        )
                        heroHomePos = actorDestPos
                        actorSubState = ActorMoveSubState.RETREAT_RUN
                        battleTimer = 1.25f
                        arenaPhaseHint = "Reposicionando..."
                        heroActiveMove = HeroAnimMove.IDLE_OR_RUN
                    } else {
                        finishHeroTurn(action)
                    }
                }
            }

            ActorMoveSubState.RETREAT_RUN -> {
                heroActiveMove = HeroAnimMove.IDLE_OR_RUN
                val arrived = steerHeroToward(actorDestPos, speed = 7.8f, arriveDist = 0.28f, dt = dt)
                if (arrived || battleTimer <= 0f) {
                    val aim = selectedEnemySlot()?.entity?.pos ?: Vec3(0f, 0f, -3f)
                    heroYaw = lerpAngle(heroYaw, yawFromDir(aim.x - heroPos.x, aim.z - heroPos.z), 0.7f)
                    finishHeroTurn(action)
                }
            }
        }
    }

    private fun triggerHeroSlash(move: HeroAnimMove, visibility: Float) {
        heroActiveSlashMove = move
        heroSlashVisible = visibility
        val isHeavy = move == HeroAnimMove.CRIT_OVERHEAD_SLAM || move == HeroAnimMove.SPECIAL_WHIRLWIND
        audioEngine?.playSwordSwing(heavy = isHeavy)
        audioEngine?.playHeroVoice(intense = isHeavy)
    }

    private fun finishHeroTurn(action: BattleAction) {
        val wasNonAttack = action == BattleAction.GUARD || action == BattleAction.POTION || heroQueuedSkill?.buffType != null
        if (heroAtkBuffTurns > 0 && heroQueuedSkill?.buffType != BuffType.ATK_UP) heroAtkBuffTurns--
        if (heroDefBuffTurns > 0 && heroQueuedSkill?.buffType != BuffType.DEF_UP) heroDefBuffTurns--
        if (heroSpdBuffTurns > 0 && heroQueuedSkill?.buffType != BuffType.SPD_UP) heroSpdBuffTurns--
        heroQueuedAction = null
        heroQueuedSkill = null
        heroActiveMove = HeroAnimMove.COMBAT_STANCE
        heroActionAnimT = 0f
        heroIp = if (action == BattleAction.GUARD) 24f else 6f
        arenaPhaseHint = ""
        battleTurnCount++
        battleFlow = BattleFlowState.RUNNING_IP
        battleBannerText = "Barra IP ativa"
        if (wasNonAttack) {
            onPartyNonAttackActionAgainstDummy()
        }
        emitHudSnapshot()
    }

    /**
     * Monsters sprint/bound across the expanded open clearing with zero wall occlusion,
     * execute distinct archetype strikes, and reposition cleanly around the hero!
     */
    private fun updateEnemyActChoreography(slot: BattleEnemySlot, dt: Float) {
        val enemy = slot.entity
        battleTimer -= dt
        val dmgScale = BattleFormationGenerator.battleDamageScale(battleEnemies.size)

        when (actorSubState) {
            ActorMoveSubState.RUN_TO_TARGET -> {
                val standOff = enemy.archetype.hitRadius + 1.15f
                val runSpeed = when (enemy.archetype) {
                    MonsterArchetype.STALKER -> 6.2f
                    MonsterArchetype.SPECTRAL_WOLF -> 6.6f
                    MonsterArchetype.WRAITH -> 5.8f
                    MonsterArchetype.BRUTE -> 4.9f
                    MonsterArchetype.CAVE_CRAWLER -> 5.4f
                    MonsterArchetype.STONE_GOLEM -> 4.4f
                    MonsterArchetype.ABYSSAL_BAT -> 7.0f
                    MonsterArchetype.FROG_AGILE -> 7.2f
                    MonsterArchetype.FROG_MAGIC_RES -> 5.0f
                    MonsterArchetype.STRAW_DUMMY,
                    MonsterArchetype.DRYAD_CORE,
                    MonsterArchetype.DRYAD_LEFT_ARM,
                    MonsterArchetype.DRYAD_RIGHT_ARM,
                    -> 0f
                }
                val arrived = if (enemy.archetype == MonsterArchetype.STRAW_DUMMY) true else steerMonsterToward(slot, heroPos, speed = runSpeed, arriveDist = standOff, dt = dt)
                if (arrived || battleTimer <= 0f) {
                    val toH = Vec3(heroPos.x - enemy.pos.x, 0f, heroPos.z - enemy.pos.z)
                    val d = toH.length()
                    if (enemy.archetype != MonsterArchetype.STRAW_DUMMY && d > standOff + 0.45f) {
                        val leapPos = heroPos - toH.normalized() * standOff
                        enemy.pos = BattleFormationGenerator.clampToBattleArena(leapPos, enemy.archetype.hitRadius)
                        spawnDust(enemy.pos + Vec3(0f, 0.1f, 0f), 6, 0.55f, 0.48f, 0.38f)
                    }
                    enemy.yaw = yawFromDir(heroPos.x - enemy.pos.x, heroPos.z - enemy.pos.z)
                    actorSubState = ActorMoveSubState.STRIKE
                    slot.strikeDur = when (enemy.archetype) {
                        MonsterArchetype.STALKER -> 0.72f
                        MonsterArchetype.SPECTRAL_WOLF -> 0.68f
                        MonsterArchetype.BRUTE -> 0.88f
                        MonsterArchetype.WRAITH -> 0.78f
                        MonsterArchetype.CAVE_CRAWLER -> 0.78f
                        MonsterArchetype.STONE_GOLEM -> 0.94f
                        MonsterArchetype.ABYSSAL_BAT -> 0.68f
                        MonsterArchetype.FROG_AGILE -> 0.62f
                        MonsterArchetype.FROG_MAGIC_RES -> 0.86f
                        MonsterArchetype.STRAW_DUMMY -> 1.1f
                        MonsterArchetype.DRYAD_CORE -> 0.95f
                        MonsterArchetype.DRYAD_LEFT_ARM -> 0.78f
                        MonsterArchetype.DRYAD_RIGHT_ARM -> 0.82f
                    }
                    battleTimer = slot.strikeDur
                    slot.strikeProg = 0f
                    heroActPhaseHits = 0
                    slot.runSpeedNorm = 0f
                }
            }

            ActorMoveSubState.STRIKE -> {
                slot.strikeProg = (1f - battleTimer / slot.strikeDur).coerceIn(0f, 1f)
                if (!slot.isBossPart) {
                    enemy.yaw = yawFromDir(heroPos.x - enemy.pos.x, heroPos.z - enemy.pos.z)
                }
                val castSkill = slot.queuedSkill
                if (castSkill != null) {
                    activeSpellAnimT = slot.strikeProg
                    activeSpellStartPos = enemy.pos
                    activeSpellTargetPos = if (castSkill.buffType != null) enemy.pos else heroPos
                    val col = colorTriple(castSkill.elements.firstOrNull()?.colorHex ?: 0xFF72EFDD)
                    chargeSparkAccum += dt
                    if (slot.strikeProg < 0.45f && chargeSparkAccum >= 0.055f) {
                        chargeSparkAccum = 0f
                        spawnRisingAuraSparks(enemy.pos, col.first, col.second, col.third, 3, 1.35f)
                    }
                    if (heroActPhaseHits == 0 && slot.strikeProg >= 0.66f) {
                        heroActPhaseHits = 1
                        activeSpellBurstTime = 1.0f
                        val bt = castSkill.buffType
                        if (bt != null) {
                            when (bt) {
                                BuffType.ATK_UP -> {
                                    slot.atkBuffTurns = 3
                                    battleCancelFlashText = "ATQ+!"
                                    battleBannerText = "${slot.displayName} ativou Fúria Ígnea!"
                                }
                                BuffType.DEF_UP -> {
                                    slot.defBuffTurns = 3
                                    battleCancelFlashText = "DEF+!"
                                    battleBannerText = "${slot.displayName} ergueu Couraça de Terra!"
                                }
                                BuffType.SPD_UP -> {
                                    slot.spdBuffTurns = 3
                                    battleCancelFlashText = "VEL+!"
                                    battleBannerText = "${slot.displayName} acelerou com Passo de Vento!"
                                }
                                BuffType.HEAL -> {
                                    if (castSkill.id == "enemy_full_heal" || enemy.archetype == MonsterArchetype.STRAW_DUMMY) {
                                        triggerStrawDummyFullHeal(slot)
                                    } else {
                                        val heal = (enemy.maxHp * 0.22f).toInt().coerceAtLeast(22)
                                        enemy.hp = (enemy.hp + heal).coerceAtMost(enemy.maxHp)
                                        battleLastDamageText = "+$heal"
                                        battleLastDamageToEnemy = true
                                        battleCancelFlashText = "CURA!"
                                        battleBannerText = "${slot.displayName} recuperou $heal PV!"
                                    }
                                }
                            }
                            if (castSkill.id != "enemy_full_heal" && enemy.archetype != MonsterArchetype.STRAW_DUMMY) {
                                cancelFlashTimer = 1.15f
                                triggerImpactWave(enemy.pos, col.first, col.second, col.third)
                                spawnBurst(enemy.pos + Vec3(0f, 1.35f, 0f), 24, col.first, col.second, col.third)
                                audioEngine?.playBuff()
                                emitHudSnapshot()
                            }
                        } else {
                            val ambushMult = if (slot.firstAmbushBonus) 1.2f else 1.0f
                            val atkBuffMult = if (slot.atkBuffTurns > 0) 1.35f else 1.0f
                            slot.firstAmbushBonus = false
                            val guardMult = (if (stats.isGuarding) 0.48f else 1.0f) * (if (heroDefBuffTurns > 0) 0.65f else 1.0f)
                            val spellPower = if (slot.isBossPart) {
                                (castSkill.powerMult.coerceAtMost(3.2f) * 0.68f).coerceIn(1.18f, 1.85f)
                            } else {
                                (castSkill.powerMult.coerceAtMost(2.8f) * 0.60f).coerceIn(1.00f, 1.50f)
                            }
                            val bossDmgMult = if (slot.isBossPart) BattleFormationGenerator.BOSS_DAMAGE_MULT else 1.0f
                            val enemyLvAtkMult = BattleFormationGenerator.monsterAtkMultiplier(effectiveMonsterLevel())
                            val rawAtk = enemy.archetype.baseAtk * enemyLvAtkMult * BattleFormationGenerator.MONSTER_THREAT_MULT * bossDmgMult * spellPower * ambushMult * atkBuffMult * dmgScale
                            val defMitigation = stats.def * 0.28f
                            val minDmg = if (guardMult < 0.7f) 6 else 10
                            val dmg = if (isTestRoomBattle) Random.nextInt(5, 15) else ((rawAtk - defMitigation) * guardMult).toInt().coerceAtLeast(minDmg)
                            // Defer monster MP/SP damage until the entire attack animation completes!
                            deferredMonsterDamageToHero += dmg
                            deferredMonsterHitColor = col
                            if (castSkill.healHp > 0) {
                                enemy.hp = (enemy.hp + 16).coerceAtMost(enemy.maxHp)
                                spawnBurst(enemy.pos + Vec3(0f, 1.25f, 0f), 14, 0.35f, 0.95f, 0.65f)
                            }
                            heroHitFlash = 1.0f
                            heroHurtMaxTimer = 0.46f
                            heroHurtTimer = 0.46f
                            heroHurtSideSign = -heroHurtSideSign
                            damageFlashAlpha = 0.62f
                            screenShake = if (castSkill.grade >= 2) 0.94f else 0.72f
                            val pushDir = (heroPos - enemy.pos).let { if (it.lengthSq() > 0.01f) Vec3(it.x, 0f, it.z).normalized() else -dirFromYaw(heroYaw) }
                            heroKnockbackVel = pushDir * (if (guardMult < 1f) 3.0f else 7.2f)
                            triggerImpactWave(heroPos, col.first, col.second, col.third)
                            spawnBurst(heroPos + Vec3(0f, 1.22f, 0f), 30, col.first, col.second, col.third)
                            audioEngine?.playSkillSfx(castSkill.id, castSkill.elements.firstOrNull(), castSkill.grade)
                            audioEngine?.playActorHurt(PartyActor.HERO)
                            battleLastDamageText = castSkill.name.uppercase() + "!"
                            battleLastDamageToEnemy = false
                            emitHudSnapshot()
                        }
                    }
                } else {
                    enemy.animPhase += dt * 11f
                    if (heroActPhaseHits == 0 && slot.strikeProg >= 0.44f) {
                        heroActPhaseHits = 1
                        val ambushMult = if (slot.firstAmbushBonus) 1.20f else 1.0f
                        val atkBuffMult = if (slot.atkBuffTurns > 0) 1.35f else 1.0f
                        slot.firstAmbushBonus = false
                        val guardMult = (if (stats.isGuarding) 0.40f else 1.0f) * (if (heroDefBuffTurns > 0) 0.65f else 1.0f)
                        val bossDmgMult = if (slot.isBossPart) BattleFormationGenerator.BOSS_DAMAGE_MULT else 1.0f
                        val enemyLvAtkMult = BattleFormationGenerator.monsterAtkMultiplier(effectiveMonsterLevel())
                        val rawAtk = enemy.archetype.baseAtk * enemyLvAtkMult * BattleFormationGenerator.MONSTER_THREAT_MULT * bossDmgMult * ambushMult * atkBuffMult * dmgScale
                        val defMitigation = stats.def * 0.28f
                        val minDmg = if (guardMult < 0.7f) 5 else 8
                        val dmg = if (isTestRoomBattle) Random.nextInt(5, 15) else ((rawAtk - defMitigation) * guardMult).toInt().coerceAtLeast(minDmg)
                        stats = stats.copy(hp = (stats.hp - dmg).coerceAtLeast(0), isGuarding = false)
                        heroHitFlash = 1.0f
                        heroHurtMaxTimer = 0.44f
                        heroHurtTimer = 0.44f
                        heroHurtSideSign = -heroHurtSideSign
                        damageFlashAlpha = 0.50f
                        screenShake = 0.65f
                        slot.slashVisible = 0.95f
                        enemySlashVisible = 0.95f
                        val pushDir = (heroPos - enemy.pos).let { if (it.lengthSq() > 0.01f) Vec3(it.x, 0f, it.z).normalized() else -dirFromYaw(heroYaw) }
                        heroKnockbackVel = pushDir * (if (guardMult < 1f) 3.4f else 6.8f)
                        spawnBurst(heroPos + Vec3(0f, 1.22f, 0f), 14, 0.98f, 0.28f, 0.22f)
                        if (enemy.archetype == MonsterArchetype.BRUTE || slot.isBossPart) {
                            spawnDust(heroPos + Vec3(0f, 0.08f, 0f), 12, 0.65f, 0.52f, 0.38f)
                        }
                        audioEngine?.playMonsterAttack(enemy.archetype)
                        if (guardMult < 0.7f) audioEngine?.playGuard() else audioEngine?.playActorHurt(PartyActor.HERO)
                        battleLastDamageText = "-$dmg"
                        battleLastDamageToEnemy = false
                        emitHudSnapshot()
                    }
                }
                if (battleTimer <= 0f) {
                    slot.strikeProg = 0f
                    // Apply deferred monster MP/SP HP loss ONLY after the full spell/special animation completes!
                    if (deferredMonsterDamageToHero > 0) {
                        val totalDmg = deferredMonsterDamageToHero
                        deferredMonsterDamageToHero = 0
                        stats = stats.copy(hp = (stats.hp - totalDmg).coerceAtLeast(0), isGuarding = false)
                        heroHitFlash = 1.0f
                        damageFlashAlpha = 0.58f
                        spawnBurst(heroPos + Vec3(0f, 1.22f, 0f), 26, deferredMonsterHitColor.first, deferredMonsterHitColor.second, deferredMonsterHitColor.third)
                        battleLastDamageText = "-$totalDmg!"
                        battleLastDamageToEnemy = false
                        emitHudSnapshot()
                    }
                    if (stats.hp <= 0) {
                        battleFlow = BattleFlowState.OUTCOME_LOSE
                        battleTimer = 1.15f
                        battleBannerText = "Você tombou na escuridão..."
                        emitHudSnapshot()
                        return
                    }
                    if (slot.atkBuffTurns > 0 && castSkill?.buffType != BuffType.ATK_UP) slot.atkBuffTurns--
                    if (slot.defBuffTurns > 0 && castSkill?.buffType != BuffType.DEF_UP) slot.defBuffTurns--
                    if (slot.spdBuffTurns > 0 && castSkill?.buffType != BuffType.SPD_UP) slot.spdBuffTurns--
                    if (slot.isBossPart || enemy.archetype == MonsterArchetype.STRAW_DUMMY) {
                        heroActPhaseHits = 0
                        slot.ip = 10f
                        rollNextEnemyAction(slot)
                        actingEnemySlotId = null
                        arenaPhaseHint = ""
                        battleFlow = BattleFlowState.RUNNING_IP
                        battleBannerText = "Barra IP ativa"
                        emitHudSnapshot()
                        return
                    }
                    // Bound back to a spacious arena spot away from hero and allies!
                    val others = listOf(heroPos) + battleEnemies
                        .filter { it.slotId != slot.slotId && !it.isDefeated }
                        .map { it.entity.pos }
                    val newAngle = normalizeAngle(
                        skirmishAngle + PI.toFloat() + (slot.slotId - 1) * 0.55f + (hashFloat(battleTurnCount * 43 + slot.slotId * 17) - 0.5f) * 1.1f
                    )
                    actorDestPos = BattleFormationGenerator.pickBattleArenaSpot(
                        opponentPositions = others,
                        preferredAngleRad = newAngle,
                        desiredRadius = 4.2f,
                        entityRadius = enemy.archetype.hitRadius,
                    )
                    slot.homePos = actorDestPos
                    actorSubState = ActorMoveSubState.RETREAT_RUN
                    battleTimer = 1.25f
                }
            }

            ActorMoveSubState.RETREAT_RUN -> {
                val arrived = steerMonsterToward(slot, actorDestPos, speed = 5.4f, arriveDist = 0.38f, dt = dt)
                if (arrived || battleTimer <= 0f) {
                    enemy.yaw = lerpAngle(enemy.yaw, yawFromDir(heroPos.x - enemy.pos.x, heroPos.z - enemy.pos.z), 0.7f)
                    heroActPhaseHits = 0
                    slot.ip = 10f
                    rollNextEnemyAction(slot)
                    actingEnemySlotId = null
                    arenaPhaseHint = ""
                    battleFlow = BattleFlowState.RUNNING_IP
                    battleBannerText = "Barra IP ativa"
                    emitHudSnapshot()
                }
            }
        }
    }

    /**
     * Wide Grandia 2 HD battle camera framing hero + all living enemies inside the open clearing.
     * Zero maze wall clipping — softly clamped strictly inside the distant scenic ring!
     */
    private fun updateBattleCamera(focusTarget: BattleEnemySlot, dt: Float) {
        val living = livingEnemySlots()
        val groupCenter = if (living.isEmpty()) {
            focusTarget.entity.pos
        } else {
            var sx = 0f; var sz = 0f
            living.forEach { sx += it.entity.pos.x; sz += it.entity.pos.z }
            val avg = Vec3(sx / living.size, 0f, sz / living.size)
            avg * 0.65f + focusTarget.entity.pos * 0.35f
        }
        var maxSpread = 0f
        for (slot in living) {
            val d = (slot.entity.pos - groupCenter).length()
            if (d > maxSpread) maxSpread = d
        }

        // Anchor camera to hero's pre-dodge origin during Ultra Instinct shadow-step
        // so the player clearly sees the hero dart sideways while the attacker stays planted!
        val camHeroPos = if (heroDodgeTimer > 0f) heroDodgeFromPos else heroPos
        val mid = (camHeroPos + groupCenter) * 0.5f + Vec3(0f, 1.25f, 0f)
        val heroToGroup = (groupCenter - camHeroPos).let {
            if (it.lengthSq() > 0.01f) Vec3(it.x, 0f, it.z).normalized() else dirFromYaw(heroYaw)
        }
        val sideRight = Vec3(-heroToGroup.z, 0f, heroToGroup.x)
        val spreadPush = (maxSpread * 0.45f).coerceAtMost(2.6f)

        val (desiredPos, desiredLook, camSmooth) = when {
            battleFlow == BattleFlowState.OUTCOME_WIN -> {
                val rafahWon = lastVictoryAttacker == PartyActor.RAFAH && rafahInBattle
                val linaWon = !rafahWon && lastVictoryAttacker == PartyActor.LINA && linaInBattle
                val winPos = when {
                    rafahWon -> rafahPos
                    linaWon -> linaPos
                    else -> heroPos
                }
                val winYaw = when {
                    rafahWon -> rafahYaw
                    linaWon -> linaYaw
                    else -> heroYaw
                }
                val wDir = dirFromYaw(winYaw)
                val wScreenRight = Vec3(wDir.z, 0f, -wDir.x)
                val distBack = if (battleVictoryResult?.leveledUp == true) 4.85f else 4.15f
                val p = winPos + wDir * distBack + wScreenRight * 0.95f + Vec3(0f, 1.82f, 0f)
                val l = winPos + wScreenRight * 1.12f + Vec3(0f, 1.22f, 0f)
                Triple(p, l, 4.4f)
            }
            rafahAttackActive && rafahInBattle -> {
                val rTarget = rafahAttackTargetSlot?.takeIf { !it.isDefeated } ?: focusTarget
                val rToTarget = (rTarget.entity.pos - rafahPos).let {
                    if (it.lengthSq() > 0.01f) Vec3(it.x, 0f, it.z).normalized() else dirFromYaw(rafahYaw)
                }
                val rRight = Vec3(-rToTarget.z, 0f, rToTarget.x)
                when {
                    rafahAttackSkill?.id == "rafah_6" -> {
                        val orbit = globalTime * 0.36f
                        val p = rafahPos + Vec3(sin(orbit) * 10.6f, 6.0f, cos(orbit) * 10.6f)
                        Triple(p, groupCenter * 0.45f + rafahPos * 0.55f + Vec3(0f, 1.2f, 0f), 4.6f)
                    }
                    rafahCastingMpSpell || rafahCastingSp -> {
                        // Close cinematic framing matching Hero & Lina casting shots!
                        val p = rafahPos - rToTarget * 4.8f + rRight * 4.0f + Vec3(0f, 2.85f, 0f)
                        Triple(p, rafahPos + Vec3(0f, 1.20f, 0f), 6.2f)
                    }
                    else -> {
                        val tMid = (rafahPos + rTarget.entity.pos) * 0.5f + Vec3(0f, 1.25f, 0f)
                        val p = tMid + rRight * (7.0f + spreadPush * 0.35f) - rToTarget * 1.4f + Vec3(0f, 2.55f, 0f)
                        Triple(p, tMid, 7.2f)
                    }
                }
            }
            battleFlow == BattleFlowState.PLAYER_COMMAND && activeCommandActor == PartyActor.RAFAH && rafahInBattle -> {
                val rCamPos = if (rafahDodgeTimer > 0f) rafahDodgeFromPos else rafahPos
                val rToGroup = (groupCenter - rCamPos).let {
                    if (it.lengthSq() > 0.01f) Vec3(it.x, 0f, it.z).normalized() else dirFromYaw(rafahYaw)
                }
                val rRight = Vec3(-rToGroup.z, 0f, rToGroup.x)
                val p = rCamPos - rToGroup * (6.1f + spreadPush * 0.55f) + rRight * (4.1f + spreadPush * 0.35f) + Vec3(0f, 3.25f + spreadPush * 0.25f, 0f)
                val l = (rCamPos * 0.34f + groupCenter * 0.66f) + Vec3(0f, 1.20f, 0f)
                Triple(p, l, 5.4f)
            }
            linaAttackActive && linaInBattle -> {
                val lTarget = linaAttackTargetSlot?.takeIf { !it.isDefeated } ?: focusTarget
                val lToTarget = (lTarget.entity.pos - linaPos).let {
                    if (it.lengthSq() > 0.01f) Vec3(it.x, 0f, it.z).normalized() else dirFromYaw(linaYaw)
                }
                val lRight = Vec3(-lToTarget.z, 0f, lToTarget.x)
                when {
                    linaAttackSkill?.id == "lina_7" -> {
                        val orbit = globalTime * 0.36f
                        val p = linaPos + Vec3(sin(orbit) * 10.2f, 5.8f, cos(orbit) * 10.2f)
                        Triple(p, groupCenter * 0.45f + linaPos * 0.55f + Vec3(0f, 1.1f, 0f), 4.8f)
                    }
                    linaScissorOrbitMode > 0 || linaCastingMpSpell -> {
                        // Close cinematic framing on Lina + her slowly orbiting Giant Scissor Blade!
                        val p = linaPos - lToTarget * 4.6f + lRight * 3.8f + Vec3(0f, 2.75f, 0f)
                        Triple(p, linaPos + Vec3(0f, 1.15f, 0f), 6.2f)
                    }
                    linaBoomerangActive -> {
                        val tMid = (linaPos + lTarget.entity.pos) * 0.5f + Vec3(0f, 1.15f, 0f)
                        val p = tMid + lRight * 7.6f - lToTarget * 1.8f + Vec3(0f, 3.0f, 0f)
                        Triple(p, tMid, 6.2f)
                    }
                    else -> {
                        val tMid = (linaPos + lTarget.entity.pos) * 0.5f + Vec3(0f, 1.25f, 0f)
                        val p = tMid + lRight * (6.8f + spreadPush * 0.35f) - lToTarget * 1.4f + Vec3(0f, 2.55f, 0f)
                        Triple(p, tMid, 7.2f)
                    }
                }
            }
            battleFlow == BattleFlowState.PLAYER_COMMAND && activeCommandActor == PartyActor.LINA && linaInBattle -> {
                val lCamPos = if (linaDodgeTimer > 0f) linaDodgeFromPos else linaPos
                val lToGroup = (groupCenter - lCamPos).let {
                    if (it.lengthSq() > 0.01f) Vec3(it.x, 0f, it.z).normalized() else dirFromYaw(linaYaw)
                }
                val lRight = Vec3(-lToGroup.z, 0f, lToGroup.x)
                val p = lCamPos - lToGroup * (5.9f + spreadPush * 0.55f) + lRight * (4.0f + spreadPush * 0.35f) + Vec3(0f, 3.15f + spreadPush * 0.25f, 0f)
                val l = (lCamPos * 0.34f + groupCenter * 0.66f) + Vec3(0f, 1.15f, 0f)
                Triple(p, l, 5.4f)
            }
            battleFlow == BattleFlowState.PLAYER_COMMAND -> {
                val p = camHeroPos - heroToGroup * (6.0f + spreadPush * 0.6f) + sideRight * (4.1f + spreadPush * 0.4f) + Vec3(0f, 3.25f + spreadPush * 0.25f, 0f)
                val l = (camHeroPos * 0.26f + groupCenter * 0.74f) + Vec3(0f, 1.15f, 0f)
                Triple(p, l, 5.4f)
            }
            battleFlow == BattleFlowState.HERO_ACTING && heroQueuedAction == BattleAction.MAGIC && heroQueuedSkill?.id == "mp3_magma" -> {
                // Dramatic high-wide cutscene shot to watch the colossal meteor drop from the heavens!
                val p = groupCenter + sideRight * (10.6f + spreadPush) - heroToGroup * 3.8f + Vec3(0f, 5.2f, 0f)
                Triple(p, groupCenter + Vec3(0f, 2.6f, 0f), 4.2f)
            }
            battleFlow == BattleFlowState.HERO_ACTING && heroQueuedAction == BattleAction.MAGIC && (heroQueuedSkill?.id == "mp2_volcano" || heroQueuedSkill?.id == "mp2_dragon") -> {
                // Low sweeping dramatic angle showcasing volcano eruption / soaring fire dragon!
                val p = groupCenter + sideRight * (8.8f + spreadPush) - heroToGroup * 2.2f + Vec3(0f, 2.2f, 0f)
                Triple(p, groupCenter + Vec3(0f, 2.0f, 0f), 5.6f)
            }
            battleFlow == BattleFlowState.HERO_ACTING && heroQueuedAction == BattleAction.MAGIC -> {
                val p = mid + sideRight * (8.4f + spreadPush) - heroToGroup * 1.6f + Vec3(0f, 3.65f + spreadPush * 0.3f, 0f)
                Triple(p, mid + Vec3(0f, 0.25f, 0f), 6.0f)
            }
            battleFlow == BattleFlowState.HERO_ACTING && heroQueuedAction == BattleAction.SPECIAL && heroQueuedSkill?.id == "sp_8" -> {
                // Dramatic high-wide shot framing the hero, glowing ground cracks, erupting pillars, and ALL enemies!
                val orbit = globalTime * 0.36f
                val p = heroPos + Vec3(sin(orbit) * 11.4f, 6.8f, cos(orbit) * 11.4f)
                Triple(p, groupCenter * 0.55f + heroPos * 0.45f + Vec3(0f, 1.1f, 0f), 4.6f)
            }
            battleFlow == BattleFlowState.HERO_ACTING && heroQueuedAction == BattleAction.SPECIAL && heroQueuedSkill?.id == "sp_6" -> {
                // Wide high-orbiting showcase revealing the entire arena encircled & shattered!
                val orbit = globalTime * 0.42f
                val p = heroPos + Vec3(sin(orbit) * 10.6f, 6.2f, cos(orbit) * 10.6f)
                Triple(p, heroPos + Vec3(0f, 0.6f, 0f), 5.0f)
            }
            battleFlow == BattleFlowState.HERO_ACTING && heroQueuedAction == BattleAction.SPECIAL && (heroQueuedSkill?.id == "sp_3" || heroQueuedSkill?.id == "sp_7") && spSkySwordTimer > 0.05f -> {
                val p = spSkySwordPos + sideRight * 8.6f - heroToGroup * 2.4f + Vec3(0f, 2.3f, 0f)
                Triple(p, spSkySwordPos + Vec3(0f, 2.4f, 0f), 6.2f)
            }
            battleFlow == BattleFlowState.HERO_ACTING && heroQueuedAction == BattleAction.SPECIAL && heroQueuedSkill?.id == "sp_5" -> {
                val tMid = (heroPos + focusTarget.entity.pos) * 0.5f + Vec3(0f, 1.4f, 0f)
                val p = tMid + sideRight * 5.8f - heroToGroup * 1.0f + Vec3(0f, 2.2f, 0f)
                Triple(p, tMid, 9.2f)
            }
            battleFlow == BattleFlowState.HERO_ACTING && actorSubState == ActorMoveSubState.STRIKE -> {
                val tMid = (heroPos + focusTarget.entity.pos) * 0.5f + Vec3(0f, 1.25f, 0f)
                val p = tMid + sideRight * (7.2f + spreadPush * 0.45f) - heroToGroup * 1.3f + Vec3(0f, 2.65f, 0f)
                Triple(p, tMid, 7.6f)
            }
            battleFlow == BattleFlowState.HERO_ACTING && actorSubState == ActorMoveSubState.RUN_TO_TARGET -> {
                val p = mid + sideRight * (7.8f + spreadPush * 0.6f) - heroToGroup * 2.4f + Vec3(0f, 3.25f, 0f)
                Triple(p, mid, 6.8f)
            }
            battleFlow == BattleFlowState.ENEMY_ACTING -> {
                val atk = actingEnemySlot() ?: focusTarget
                val defLina = atk.targetIsLina && linaInBattle && linaHp > 0
                val defPos = if (defLina) (if (linaDodgeTimer > 0f) linaDodgeFromPos else linaPos) else camHeroPos
                val tMid = (defPos + atk.entity.pos) * 0.5f + Vec3(0f, 1.25f, 0f)
                val atkDir = (atk.entity.pos - defPos).let {
                    if (it.lengthSq() > 0.01f) Vec3(it.x, 0f, it.z).normalized() else heroToGroup
                }
                val atkRight = Vec3(-atkDir.z, 0f, atkDir.x)
                val p = tMid - atkRight * (7.2f + spreadPush * 0.4f) + atkDir * 1.2f + Vec3(0f, 2.65f, 0f)
                Triple(p, tMid, 7.2f)
            }
            else -> {
                val p = mid + sideRight * (9.2f + spreadPush) - heroToGroup * 1.8f + Vec3(0f, 4.25f + spreadPush * 0.35f, 0f)
                Triple(p, mid, 4.6f)
            }
        }

        val punchIn = if (cancelFlashTimer > 0.2f && (battleCancelFlashText.contains("CANCEL") || battleCancelFlashText.contains("FRAQUEZA"))) 0.88f else 1.0f
        val zoomedPos = desiredLook + (desiredPos - desiredLook) * punchIn
        val horizDist = hypot(zoomedPos.x.toDouble(), zoomedPos.z.toDouble()).toFloat()
        val safeX: Float
        val safeZ: Float
        if (horizDist > BATTLE_CAMERA_MAX_RADIUS && horizDist > 0.001f) {
            val s = BATTLE_CAMERA_MAX_RADIUS / horizDist
            safeX = zoomedPos.x * s
            safeZ = zoomedPos.z * s
        } else {
            safeX = zoomedPos.x
            safeZ = zoomedPos.z
        }
        val safe = Vec3(safeX, zoomedPos.y.coerceAtLeast(2.0f), safeZ)
        camPos = dampVec(camPos, safe, camSmooth, dt)
        camLook = dampVec(camLook, desiredLook, camSmooth + 2.2f, dt)
    }

    private fun applyHeroHitToSlot(
        slot: BattleEnemySlot,
        dmgMult: Float,
        isCancelCapable: Boolean,
        stallSec: Float,
        hitLabel: String,
        knockSpeed: Float,
        waitDelay: Float = 0f,
        actDelay: Float = 0f,
        burstColor: Triple<Float, Float, Float> = Triple(1.0f, 0.74f, 0.28f),
        attackElements: List<ElementType> = emptyList(),
        isSplash: Boolean = false,
    ) {
        val enemy = slot.entity
        val isDummyTarget = enemy.archetype == MonsterArchetype.STRAW_DUMMY
        val backMult = if (heroFirstBackstabBonus) 1.40f else 1.0f
        val wasInActZone = slot.ip >= IP_COM_POINT
        val didCancel = !isDummyTarget && isCancelCapable && wasInActZone
        val cancelBonus = if (didCancel) 1.25f else 1.0f
        val (elemMult, elemRel) = RpgCatalog.elementalMultiplier(attackElements, RpgCatalog.monsterElementOf(enemy.archetype))
        val heroAtkMult = if (heroAtkBuffTurns > 0) 1.35f else 1.0f
        val enemyDefMult = if (slot.defBuffTurns > 0) 0.65f else 1.0f
        val scaledDef = BattleFormationGenerator.monsterDefForLevel(enemy.archetype.baseDef, effectiveMonsterLevel())
        val archDefMult = (1f - scaledDef).coerceIn(0.25f, 1.0f)
        val isMpMagicRes = heroQueuedAction == BattleAction.MAGIC && enemy.archetype == MonsterArchetype.FROG_MAGIC_RES
        val magicResMult = if (isMpMagicRes) 0.26f else 1.0f
        if (isMpMagicRes) {
            battleCancelFlashText = "RES. MÁGICA!"
            cancelFlashTimer = 1.15f
        }
        val dmg = (stats.atk * dmgMult * backMult * cancelBonus * elemMult * heroAtkMult * enemyDefMult * archDefMult * magicResMult).toInt().coerceAtLeast(1)

        battleComboCount++
        battleComboDamage += dmg
        val isHeavyHit = isCancelCapable || didCancel || knockSpeed >= 6.5f || dmgMult >= 1.15f
        triggerEnemyHitStun(
            slot = slot,
            attackerPos = heroPos,
            durationSec = if (isHeavyHit) 0.52f else 0.42f,
            intensity = if (isHeavyHit) 1.38f else 1.05f,
            knockSpeed = if (didCancel) knockSpeed * 1.35f else knockSpeed,
            burstColor = burstColor,
            heavy = isHeavyHit,
        )
        if (!slot.isBossPart) {
            enemy.yaw = yawFromDir(heroPos.x - enemy.pos.x, heroPos.z - enemy.pos.z)
        }
        if (stallSec > 0f) {
            slot.ipStallTimer = max(slot.ipStallTimer, stallSec)
        }

        // For SP/MP specials, play full hit VFX/sound/combo NOW, but defer actual HP drop & death until the entire animation ends!
        if (deferSpecialDamageActive) {
            val pending = deferredHeroHits.getOrPut(slot.slotId) {
                DeferredSlotHit(wasInActZone = wasInActZone, burstColor = burstColor)
            }
            pending.totalDmg += dmg
            pending.didCancel = pending.didCancel || didCancel
            pending.elemRel = if (elemRel != 0) elemRel else pending.elemRel
            pending.burstColor = burstColor
            pending.maxWaitDelay = max(pending.maxWaitDelay, waitDelay)
            pending.maxActDelay = max(pending.maxActDelay, actDelay)
            pending.lastHitLabel = hitLabel
            if (!isSplash) pending.isPrimaryTarget = true

            if (didCancel) {
                audioEngine?.playCancelHit()
                hitStopTimer = 0.075f
                screenShake = 1.0f
                battleCancelFlashText = "CANCEL!"
                cancelFlashTimer = 1.15f
            } else {
                if (attackElements.isEmpty()) audioEngine?.playSwordHit(isCrit = isCancelCapable || knockSpeed >= 9f)
                if (!isSplash) {
                    if (isCancelCapable || elemRel == 1 || dmgMult >= 1.25f) hitStopTimer = max(hitStopTimer, 0.044f)
                    screenShake = max(screenShake, if (elemRel == 1 || dmgMult > 1.1f) 0.72f else 0.42f)
                    battleCancelFlashText = when {
                        elemRel == 1 -> "FRAQUEZA!"
                        elemRel == -1 -> "RESISTE"
                        else -> hitLabel
                    }
                    cancelFlashTimer = 0.90f
                }
            }
            spawnBurst(enemy.pos + Vec3(0f, 1.25f, 0f), if (elemRel == 1) 22 else 14, burstColor.first, burstColor.second, burstColor.third)
            if (!isSplash) {
                battleLastDamageText = hitLabel
                battleLastDamageToEnemy = true
            }
            emitHudSnapshot()
            return
        }

        val wasAlive = enemy.hp > 0
        enemy.hp = (enemy.hp - dmg).coerceAtLeast(0)

        // Start procedural death collapse immediately when an enemy drops (or full-heal the Straw Dummy)!
        if (enemy.archetype == MonsterArchetype.STRAW_DUMMY) {
            onDummyDamagedByParty(slot)
        } else if (wasAlive && enemy.hp <= 0) {
            if (slot.isBossCore) {
                // Destroying the Dryad's middle trunk immediately destroys ALL other parts + explodes wood pieces!
                spawnWoodExplosion(dryadStandPos, 42)
                audioEngine?.playMonsterDie(enemy.archetype, isBoss = true)
                screenShake = 1.0f
                battleBannerText = "O TRONCO SE DESFAZ! A DRÍADE TOMBA!"
                for (part in battleEnemies) {
                    if (part.entity.hp > 0) part.entity.hp = 0
                    part.deathTimer = 2.4f
                    part.deathDustSpawned = false
                    part.entity.defeatScale = 1.0f
                }
            } else {
                audioEngine?.playMonsterDie(enemy.archetype, isBoss = false)
                slot.deathTimer = enemyDeathDuration
                slot.deathDustSpawned = false
                enemy.defeatScale = 1.0f
            }
            if (livingEnemySlots().isEmpty()) {
                lastVictoryAttacker = PartyActor.HERO
            }
        } else if (didCancel) {
            audioEngine?.playCancelHit()
        } else if (attackElements.isEmpty()) {
            audioEngine?.playSwordHit(isCrit = isCancelCapable || knockSpeed >= 9f)
        }

        val elemTag = when (elemRel) {
            1 -> "FRAQUEZA!"
            -1 -> "RESISTE"
            else -> ""
        }

        if (didCancel) {
            slot.ip = (slot.ip - actDelay.coerceAtLeast(35f)).coerceIn(4f, 22f)
            hitStopTimer = 0.095f
            screenShake = 1.0f
            battleCancelFlashText = if (elemTag.isNotEmpty()) "CANCEL! $elemTag" else "CANCEL!"
            cancelFlashTimer = 1.25f
            battleBannerText = "CANCEL em ${slot.displayName}!"
            spawnBurst(enemy.pos + Vec3(0f, 1.35f, 0f), 28, 1.0f, 0.38f, 0.25f)
        } else {
            if (wasInActZone && actDelay > 0f) {
                slot.ip = (slot.ip - actDelay).coerceAtLeast(6f)
            } else if (!wasInActZone && waitDelay > 0f) {
                slot.ip = (slot.ip - waitDelay).coerceAtLeast(2f)
            }
            if (!isSplash) {
                if (isCancelCapable || elemRel == 1 || dmgMult >= 1.25f) hitStopTimer = max(hitStopTimer, 0.056f)
                screenShake = if (elemRel == 1 || dmgMult > 1.1f) 0.78f else 0.42f
                battleCancelFlashText = when {
                    elemRel == 1 -> "FRAQUEZA!"
                    elemRel == -1 -> "RESISTE"
                    else -> hitLabel
                }
                cancelFlashTimer = if (elemRel != 0) 1.08f else 0.85f
                if (elemRel == 1) {
                    battleBannerText = "Acerto em fraqueza elemental!"
                } else if (elemRel == -1) {
                    battleBannerText = "${slot.displayName} resiste a este elemento!"
                }
            }
            spawnBurst(enemy.pos + Vec3(0f, 1.25f, 0f), if (elemRel == 1) 24 else 16, burstColor.first, burstColor.second, burstColor.third)
        }

        if (!isSplash) {
            battleLastDamageText = if (didCancel || elemRel == 1) "-$dmg!" else "-$dmg"
            battleLastDamageToEnemy = true
            if (heroFirstBackstabBonus && dmgMult > 0.8f) heroFirstBackstabBonus = false
        }
        emitHudSnapshot()
    }

    /** Flushes all accumulated HP damage, IP delays, and defeats strictly AFTER an SP/MP attack animation finishes! */
    private fun flushDeferredHeroSpecialDamage() {
        deferSpecialDamageActive = false
        if (deferredHeroHits.isEmpty()) return
        var primaryDmgShown = 0
        var primaryCancel = false
        var primaryWeak = false
        var coreDied = false

        for ((slotId, pending) in deferredHeroHits) {
            val slot = battleEnemies.firstOrNull { it.slotId == slotId } ?: continue
            val enemy = slot.entity
            val wasAlive = enemy.hp > 0
            enemy.hp = (enemy.hp - pending.totalDmg).coerceAtLeast(0)
            enemy.hitFlash = 1.0f

            if (pending.didCancel) {
                slot.ip = (slot.ip - pending.maxActDelay.coerceAtLeast(35f)).coerceIn(4f, 22f)
            } else if (pending.wasInActZone && pending.maxActDelay > 0f) {
                slot.ip = (slot.ip - pending.maxActDelay).coerceAtLeast(6f)
            } else if (!pending.wasInActZone && pending.maxWaitDelay > 0f) {
                slot.ip = (slot.ip - pending.maxWaitDelay).coerceAtLeast(2f)
            }

            spawnBurst(enemy.pos + Vec3(0f, 1.35f, 0f), 26, pending.burstColor.first, pending.burstColor.second, pending.burstColor.third)

            if (pending.isPrimaryTarget || primaryDmgShown == 0) {
                primaryDmgShown = pending.totalDmg
                primaryCancel = primaryCancel || pending.didCancel
                primaryWeak = primaryWeak || (pending.elemRel == 1)
            }

            if (enemy.archetype == MonsterArchetype.STRAW_DUMMY) {
                onDummyDamagedByParty(slot)
            } else if (wasAlive && enemy.hp <= 0) {
                if (slot.isBossCore) {
                    coreDied = true
                    spawnWoodExplosion(dryadStandPos, 42)
                    audioEngine?.playMonsterDie(enemy.archetype, isBoss = true)
                    screenShake = 1.0f
                    battleBannerText = "O TRONCO SE DESFAZ! A DRÍADE TOMBA!"
                    for (part in battleEnemies) {
                        if (part.entity.hp > 0) part.entity.hp = 0
                        part.deathTimer = 2.4f
                        part.deathDustSpawned = false
                        part.entity.defeatScale = 1.0f
                    }
                } else if (!coreDied) {
                    audioEngine?.playMonsterDie(enemy.archetype, isBoss = false)
                    slot.deathTimer = enemyDeathDuration
                    slot.deathDustSpawned = false
                    enemy.defeatScale = 1.0f
                }
                if (livingEnemySlots().isEmpty()) {
                    lastVictoryAttacker = PartyActor.HERO
                }
            }
        }
        if (primaryDmgShown > 0) {
            battleLastDamageText = if (primaryCancel || primaryWeak) "-$primaryDmgShown!" else "-$primaryDmgShown"
            battleLastDamageToEnemy = true
            heroFirstBackstabBonus = false
        }
        deferredHeroHits.clear()
        emitHudSnapshot()
    }

    private fun executeBattleFlee() {
        if (pendingFleeTransition || battleTransitionTimer > 0f) return
        pendingFleeTransition = true
        pendingVictoryTransition = false
        deferSpecialDamageActive = false
        deferredHeroHits.clear()
        deferredLinaHits.clear()
        deferredRafahHits.clear()
        heroQueuedAction = null
        heroQueuedSkill = null
        heroActMode = ActorActMode.NONE
        linaActMode = ActorActMode.NONE
        linaAttackActive = false
        linaPendingSkill = null
        linaPendingAction = null
        rafahActMode = ActorActMode.NONE
        rafahAttackActive = false
        rafahPendingSkill = null
        rafahPendingAction = null
        activeCommandActor = PartyActor.HERO
        activeSpellSkill = null
        activeSpellBurstTime = 0f
        superCutInTimer = 0f
        hitStopTimer = 0f
        battleTimer = 0f
        val encounteredTypes = battleEnemies.map { it.entity.archetype }.toSet()
        stats = stats.copy(knownEnemyArchetypes = stats.knownEnemyArchetypes + encounteredTypes)
        battleMapLeader?.let {
            it.fleeCooldown = max(it.fleeCooldown, 3.6f)
            it.alertLevel = 0f
        }
        val zoneMonsters = when (worldZone) {
            WorldZone.CAVERN -> cavernMonsters
            WorldZone.TEST_ROOM -> testRoomMonsters
            else -> monsters
        }
        for (m in zoneMonsters) {
            if (!m.alive) continue
            val d = Vec3(m.pos.x - savedExploreHeroPos.x, 0f, m.pos.z - savedExploreHeroPos.z).length()
            if (d <= 6.0f) {
                m.fleeCooldown = max(m.fleeCooldown, 3.2f)
                m.alertLevel = 0f
            }
        }
        battleBannerText = "Recuando..."
        arenaPhaseHint = ""
        audioEngine?.playUiSelect()
        triggerTransition("RECUANDO...", 0.72f) {
            heroActiveMove = HeroAnimMove.IDLE_OR_RUN
            restoreExplorationState()
            phase = GamePhase.EXPLORE
            emitHudSnapshot()
        }
    }

    private fun confirmBattleVictory() {
        if (battleTransitionTimer > 0f || pendingTransitionAction != null) return
        val defeatedBoss = isBossBattle
        val wasTestRoom = isTestRoomBattle
        val launchLinaIntro = pendingLinaPostRescueDialogue && !wasTestRoom && !defeatedBoss
        pendingLinaPostRescueDialogue = false
        triggerTransition(if (defeatedBoss) "DRÍADE DERROTADA!" else "FIM DE BATALHA", 0.78f) {
            if (!wasTestRoom) {
                battleMapLeader?.let {
                    it.alive = false
                    it.defeatScale = 0f
                }
            } else {
                // Respawn the challenged frog across the Test Room so testing can continue endlessly!
                battleMapLeader?.let {
                    it.alive = true
                    it.hp = it.maxHp
                    it.fleeCooldown = 2.8f
                }
            }
            if (defeatedBoss) {
                dryadDefeated = true
                grottoRootsProgress = 0f
                saveCurrentGame()
            }
            isBossBattle = false
            battleVictoryResult = null
            // Battle drops were already shown falling during the fight and deposited straight into the bag!
            battleDissolveDrops.clear()
            pendingBattleDrops.clear()
            restoreExplorationState()
            if (defeatedBoss) {
                // Reveal the ancient exit door behind the fallen Dryad instead of dead-ending!
                heroPos = Vec3(0f, 0f, -5.0f)
                heroYaw = PI.toFloat()
                heroPrevYaw = heroYaw
                camYaw = PI.toFloat()
                camPos = Vec3(0f, 3.6f, 0.8f)
                camLook = Vec3(0f, 1.8f, -12.6f)
                saveBannerText = "Uma porta ancestral se revelou atrás da Dríade!"
                saveBannerTimer = 6.0f
            }
            swordDrawnBlend = 0f
            swordDrawReach = 0f
            heroActionAnimT = 0f
            heroActiveMove = HeroAnimMove.IDLE_OR_RUN
            if (launchLinaIntro) {
                val arena = cavernMap.linaEventPos ?: heroPos
                heroPos = arena + Vec3(-1.25f, 0f, 0.85f)
                linaPos = arena + Vec3(1.25f, 0f, 0.85f)
                heroYaw = yawFromDir(linaPos.x - heroPos.x, linaPos.z - heroPos.z)
                linaYaw = yawFromDir(heroPos.x - linaPos.x, heroPos.z - linaPos.z)
                val introLines = listOf(
                    DialogueLine("Lina", "Nada mal com essa espada escura... Meu nome é Lina. E você, quem é?"),
                    DialogueLine("Kael", "Meu nome é Kael. Acordei naquela praia sem nenhuma lembrança... só sei meu nome e que caí de um penhasco."),
                    DialogueLine("Lina", "Sem memória e carregando uma arma dessas? Isso parece o começo de um mistério grande demais para você resolver sozinho..."),
                    DialogueLine("Lina", "Eu conheço gente e sei como procurar pistas. Vou com você até a próxima vila, e juntos vamos investigar quem você realmente é."),
                )
                dialogueQueue = introLines
                dialogueQueueIdx = 0
                dialogueSpeaker = introLines.first().speaker
                dialogueText = introLines.first().text
                dialogueSubtle = false
                activeTalkNpcId = null
                activeTalkFocusPos = linaPos
                cutsceneMode = CutsceneMode.NPC_TALK
                phase = GamePhase.CUTSCENE
            } else {
                phase = GamePhase.EXPLORE
            }
            emitHudSnapshot()
        }
    }

    private fun gainXpAfterVictory(aliveWolvesBeforeKill: Int) {
        var totalReward = 0
        var totalCoinsGained = 0
        val dropsGained = mutableListOf<String>()
        val updatedDrops = stats.drops.toMutableMap()
        val defeatedArchetypes = mutableSetOf<MonsterArchetype>()
        pendingBattleDrops.clear()

        for (slot in battleEnemies) {
            val type = slot.entity.archetype
            defeatedArchetypes.add(type)
            totalReward += when (type) {
                MonsterArchetype.STALKER -> 12
                MonsterArchetype.SPECTRAL_WOLF -> 16
                MonsterArchetype.WRAITH -> 20
                MonsterArchetype.BRUTE -> 26
                MonsterArchetype.CAVE_CRAWLER -> 32
                MonsterArchetype.STONE_GOLEM -> 44
                MonsterArchetype.ABYSSAL_BAT -> 30
                MonsterArchetype.FROG_AGILE -> 40
                MonsterArchetype.FROG_MAGIC_RES -> 46
                MonsterArchetype.STRAW_DUMMY -> 0
                MonsterArchetype.DRYAD_CORE -> 110
                MonsterArchetype.DRYAD_LEFT_ARM, MonsterArchetype.DRYAD_RIGHT_ARM -> 0
            }
            totalCoinsGained += when (type) {
                MonsterArchetype.STALKER -> 14
                MonsterArchetype.SPECTRAL_WOLF -> 22
                MonsterArchetype.WRAITH -> 30
                MonsterArchetype.BRUTE -> 44
                MonsterArchetype.CAVE_CRAWLER -> 52
                MonsterArchetype.STONE_GOLEM -> 68
                MonsterArchetype.ABYSSAL_BAT -> 48
                MonsterArchetype.FROG_AGILE -> 55
                MonsterArchetype.FROG_MAGIC_RES -> 65
                MonsterArchetype.STRAW_DUMMY -> 0
                MonsterArchetype.DRYAD_CORE -> 180
                MonsterArchetype.DRYAD_LEFT_ARM, MonsterArchetype.DRYAD_RIGHT_ARM -> 0
            }
            val commonDropId = commonDropIdForArchetype(type)
            if (commonDropId != null) {
                val dropName = RpgCatalog.dropsMeta[commonDropId]?.name ?: commonDropId
                dropsGained.add(dropName)
                updatedDrops[commonDropId] = (updatedDrops[commonDropId] ?: 0) + 1
            }
        }

        val rewardMult = BattleFormationGenerator.monsterRewardMultiplier(effectiveMonsterLevel())
        totalReward = (totalReward * rewardMult).toInt()
        totalCoinsGained = (totalCoinsGained * rewardMult).toInt()

        val oldLevel = stats.level
        var xp = stats.xp + totalReward
        var level = stats.level
        var xpToNext = stats.xpToNext
        var baseMaxHp = stats.baseMaxHp
        var baseMaxMp = stats.baseMaxMp
        var baseAtk = stats.baseAtk
        var baseDef = stats.baseDef
        var hp = stats.hp + 38
        var mp = stats.mp + 18
        val spRecovered = 18
        val spNow = (stats.fury + spRecovered).coerceAtMost(stats.maxFury)
        var maxHpGained = 0
        var mpBonusGained = 18
        var unlockedSpName: String? = null
        var leveledUp = false

        while (level < RpgCatalog.MAX_HERO_LEVEL && xpToNext > 0 && xp >= xpToNext) {
            leveledUp = true
            xp -= xpToNext
            level++
            xpToNext = RpgCatalog.xpToNextLevel(level)
            baseMaxHp += 22
            baseMaxMp += 8
            baseAtk += 5
            baseDef += 2
            maxHpGained += 22
            mpBonusGained += 8
            hp = baseMaxHp + 200
            mp = baseMaxMp + 200
            if (unlockedSpName == null) {
                unlockedSpName = RpgCatalog.spSkills.firstOrNull { it.unlockLevel == level }?.name
            }
        }
        if (level >= RpgCatalog.MAX_HERO_LEVEL) {
            level = RpgCatalog.MAX_HERO_LEVEL
            xp = 0
            xpToNext = 0
        }

        var gotIceGland = stats.hasIceGland
        val hadSpectralWolf = battleEnemies.any { it.entity.archetype == MonsterArchetype.SPECTRAL_WOLF }
        val shouldGrantIceGland = battleHadIceGlandDropThisFight || (
            hadSpectralWolf && !stats.hasIceGland && !stats.hasDoorKey &&
                Random.nextFloat() <= computeIceGlandDropChance(aliveWolvesBeforeKill, initialSpectralWolves)
            )
        if (shouldGrantIceGland && !stats.hasIceGland && !stats.hasDoorKey) {
            gotIceGland = true
            dropsGained.add("Glândula de Gelo")
            updatedDrops[RpgCatalog.DROP_ICE_GLAND_ID] = (updatedDrops[RpgCatalog.DROP_ICE_GLAND_ID] ?: 0) + 1
            dropBannerText = "Glândula de Gelo guardada na bolsa! Entregue ao velho na porta."
            dropBannerTimer = 5.4f
            spawnBurst(heroPos + Vec3(0f, 1.4f, 0f), 26, 0.39f, 0.94f, 1.0f)
        }

        stats = stats.copy(
            xp = xp,
            level = level,
            xpToNext = xpToNext,
            coins = stats.coins + totalCoinsGained,
            drops = updatedDrops,
            hasIceGland = gotIceGland,
            baseMaxHp = baseMaxHp,
            baseMaxMp = baseMaxMp,
            baseAtk = baseAtk,
            baseDef = baseDef,
            hp = hp,
            fury = spNow,
            mp = mp,
            knownEnemyArchetypes = stats.knownEnemyArchetypes + defeatedArchetypes,
        ).withRecomputedGear()

        if (linaJoined && leveledUp) {
            syncLinaStatsWithHero(resetResources = false)
        }
        if (rafahJoined && leveledUp) {
            syncRafahStatsWithHero(resetResources = false)
        }

        battleVictoryResult = BattleVictoryResult(
            enemyName = BattleFormationGenerator.buildGroupVictoryTitle(battleEnemies),
            enemyCount = battleEnemies.size,
            coinsGained = totalCoinsGained,
            totalCoins = stats.coins,
            xpGained = totalReward,
            xp = stats.xp,
            xpToNext = stats.xpToNext,
            leveledUp = leveledUp,
            oldLevel = oldLevel,
            newLevel = stats.level,
            spGained = if (leveledUp) stats.maxFury else spRecovered,
            mpGained = mpBonusGained,
            maxHpGained = maxHpGained,
            dropsGained = dropsGained,
            unlockedSpSkillName = unlockedSpName,
        )
    }

    private fun updateVictoryCamera(dt: Float) {
        val ang = globalTime * 0.42f
        val linaWon = lastVictoryAttacker == PartyActor.LINA && linaInBattle
        val focusBase = if (linaWon) linaPos else heroPos
        val focus = focusBase + Vec3(0f, 1.4f, 0f)
        camPos = dampVec(camPos, Vec3(focus.x + sin(ang) * 5.2f, 2.5f, focus.z + cos(ang) * 5.2f), 4f, dt)
        camLook = dampVec(camLook, focus, 6f, dt)
        heroMoveSpeedNorm = damp(heroMoveSpeedNorm, 0f, 6f, dt)
        swordDrawnBlend = damp(swordDrawnBlend, 0f, 2f, dt)
    }

    private fun spawnBurst(origin: Vec3, count: Int, r: Float, g: Float, b: Float) {
        for (i in 0 until count) {
            val ang = (i.toFloat() / count) * 6.28f + hashFloat(i * 19 + particles.size) * 0.6f
            val spd = 1.9f + hashFloat(i * 37 + 5) * 4.4f
            val vy = 1.6f + hashFloat(i * 23 + 9) * 3.8f
            particles.add(Particle(origin, Vec3(cos(ang) * spd, vy, sin(ang) * spd), 0.45f + hashFloat(i * 11) * 0.35f, 0.78f, 0.85f + hashFloat(i * 7) * 0.85f, r, g, b))
        }
    }

    private fun spawnDust(origin: Vec3, count: Int, r: Float, g: Float, b: Float) {
        for (i in 0 until count) {
            val ang = hashFloat(i * 29 + particles.size * 7) * 6.28f
            val spd = 0.5f + hashFloat(i * 17 + particles.size) * 1.1f
            particles.add(Particle(origin, Vec3(cos(ang) * spd, 0.65f + hashFloat(i * 13) * 0.7f, sin(ang) * spd), 0.35f, 0.42f, 0.65f + hashFloat(i * 5) * 0.45f, r, g, b, gravity = 1.6f))
        }
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) it.remove()
            else {
                p.vel = Vec3(p.vel.x * (1f - 1.8f * dt), p.vel.y - p.gravity * dt, p.vel.z * (1f - 1.8f * dt))
                p.pos += p.vel * dt
            }
        }
    }

    // ------------------- Rendering -------------------

    private fun renderScene() {
        if (phase == GamePhase.TITLE) {
            GLES30.glClearColor(0.020f, 0.035f, 0.047f, 1f)
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
            return
        }
        val inBattle = inBattlePhase()
        val inBeachEnv = (worldZone == WorldZone.BEACH) && !inBattle
        val inGrottoEnv = (worldZone == WorldZone.GROTTO) || isBossBattle
        val inWorldMap = (worldZone == WorldZone.WORLD_MAP) && !inBattle
        val inHighlandMap = (worldZone == WorldZone.HIGHLAND_WORLD_MAP) && !inBattle
        val inVillageEnv = (worldZone == WorldZone.VILLAGE) && !inBattle
        val inCityEnv = (worldZone == WorldZone.MOUNTAIN_CITY) && !inBattle
        val inInteriorEnv = (worldZone == WorldZone.INTERIOR) && !inBattle
        val inSettlementEnv = inVillageEnv || inCityEnv
        val inCavernEnv = (worldZone == WorldZone.CAVERN) && !isBossBattle
        val dimFogScale = 1f - battleDimFactor * 0.62f
        val isStormyFlashback = inBeachEnv && cutsceneMode == CutsceneMode.BEACH_FLASHBACK
        val lightningPulse = if (isStormyFlashback) {
            val cycle = (globalTime * 0.62f) % 1.0f
            if (cycle > 0.90f && cycle < 0.96f) 0.55f else 0f
        } else 0f
        val activeFogR = when {
            isStormyFlashback -> 0.14f + lightningPulse * 0.55f
            inBeachEnv -> 0.34f
            inHighlandMap -> 0.54f
            inWorldMap -> 0.115f
            inInteriorEnv -> 0.11f
            inVillageEnv -> 0.39f
            inCityEnv -> 0.25f
            inCavernEnv -> when (currentCavernFloor) {
                1 -> 0.015f
                2 -> 0.020f
                else -> 0.014f
            }
            inGrottoEnv -> 0.075f
            else -> fogR
        }
        val activeFogG = when {
            isStormyFlashback -> 0.18f + lightningPulse * 0.58f
            inBeachEnv -> 0.58f
            inHighlandMap -> 0.72f
            inWorldMap -> 0.215f
            inInteriorEnv -> 0.085f
            inVillageEnv -> 0.34f
            inCityEnv -> 0.32f
            inCavernEnv -> when (currentCavernFloor) {
                1 -> 0.021f
                2 -> 0.015f
                else -> 0.016f
            }
            inGrottoEnv -> 0.036f
            else -> fogG
        }
        val activeFogB = when {
            isStormyFlashback -> 0.26f + lightningPulse * 0.66f
            inBeachEnv -> 0.86f
            inHighlandMap -> 0.88f
            inWorldMap -> 0.285f
            inInteriorEnv -> 0.075f
            inVillageEnv -> 0.27f
            inCityEnv -> 0.44f
            inCavernEnv -> when (currentCavernFloor) {
                1 -> 0.032f
                2 -> 0.034f
                else -> 0.025f
            }
            inGrottoEnv -> 0.112f
            else -> fogB
        }
        GLES30.glClearColor(activeFogR * dimFogScale, activeFogG * dimFogScale, activeFogB * dimFogScale, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        val shakeAmp = screenShake * 0.24f
        val sx = if (shakeAmp > 0.002f) sin(globalTime * 72f) * shakeAmp else 0f
        val sy = if (shakeAmp > 0.002f) cos(globalTime * 59f) * shakeAmp else 0f

        Matrix.setLookAtM(viewMatrix, 0, camPos.x + sx, camPos.y + sy, camPos.z, camLook.x, camLook.y, camLook.z, 0f, 1f, 0f)
        if (inBeachEnv && cutsceneMode == CutsceneMode.BEACH_FLASHBACK && activeSettings.farDrawDistance < 115f) {
            val flashbackFov = adaptiveVerticalFov(56f, surfaceAspect)
            Matrix.perspectiveM(tempMat, 0, flashbackFov, surfaceAspect, 0.25f, 115f)
            Matrix.multiplyMM(vpMatrix, 0, tempMat, 0, viewMatrix, 0)
        } else {
            Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        }

        litShader.use()
        GLES30.glUniform3f(litShader.uCamPos, camPos.x, camPos.y, camPos.z)
        val isLinaCutscene = cutsceneMode == CutsceneMode.LINA_RESCUE
        val lightOrigin = if (isLinaCutscene && cutsceneTimer < 5.6f) {
            linaPos + Vec3(0f, 2.5f, 0f)
        } else {
            heroPos + Vec3(0f, 2.25f, 0f)
        }
        GLES30.glUniform3f(litShader.uLightPos, lightOrigin.x, lightOrigin.y, lightOrigin.z)
        val glowBoost = (1f + heroSlashVisible * 0.95f) * (if (activeSettings.dynamicLightBoost) 1.08f else 0.85f)
        val ambientScale = when {
            inCavernEnv && (inBattle || isLinaCutscene) -> 0.44f
            inCavernEnv -> when (currentCavernFloor) {
                1 -> 0.16f
                2 -> 0.12f
                else -> 0.11f
            }
            inHighlandMap -> 1.24f
            inInteriorEnv -> 1.18f
            inVillageEnv -> 1.12f
            inCityEnv -> 1.16f
            else -> 1.0f
        }
        val heroLightBoost = if (inCavernEnv) (if (inBattle || isLinaCutscene) 1.85f else 2.55f) else 1.0f
        GLES30.glUniform1f(litShader.uAmbientScale, ambientScale)
        GLES30.glUniform1f(litShader.uHeroLightBoost, heroLightBoost)
        when {
            inBeachEnv -> {
                if (isStormyFlashback) {
                    val lb = 0.68f + lightningPulse * 0.9f
                    GLES30.glUniform3f(litShader.uLightColor, 0.72f * lb, 0.80f * lb, 0.98f * lb)
                } else {
                    GLES30.glUniform3f(litShader.uLightColor, 1.0f * glowBoost, 0.94f * glowBoost, 0.80f * glowBoost)
                }
                GLES30.glUniform3f(litShader.uShrinePos, beachGatePos.x, 2.4f, beachGatePos.z)
            }
            inHighlandMap -> {
                GLES30.glUniform3f(litShader.uLightColor, 1.05f * glowBoost, 0.98f * glowBoost, 0.85f * glowBoost)
                GLES30.glUniform3f(litShader.uShrinePos, highlandCityNodePos.x, 4.0f, highlandCityNodePos.z)
            }
            inWorldMap -> {
                GLES30.glUniform3f(litShader.uLightColor, 1.0f * glowBoost, 0.95f * glowBoost, 0.80f * glowBoost)
                GLES30.glUniform3f(litShader.uShrinePos, worldCavernNodePos.x, 2.8f, worldCavernNodePos.z)
            }
            inInteriorEnv -> {
                val room = currentInterior()
                val flick = 0.95f + sin(globalTime * 7.8f) * 0.03f
                when (room?.theme) {
                    InteriorTheme.ARCANE_SHOP -> GLES30.glUniform3f(litShader.uLightColor, 0.88f * glowBoost, 0.78f * glowBoost, 1.08f * glowBoost)
                    InteriorTheme.FORGE -> GLES30.glUniform3f(litShader.uLightColor, 1.12f * glowBoost * flick, 0.80f * glowBoost * flick, 0.50f * glowBoost * flick)
                    InteriorTheme.CASTLE_HALL -> GLES30.glUniform3f(litShader.uLightColor, 1.02f * glowBoost, 0.96f * glowBoost, 0.82f * glowBoost)
                    else -> GLES30.glUniform3f(litShader.uLightColor, 1.05f * glowBoost * flick, 0.86f * glowBoost * flick, 0.58f * glowBoost * flick)
                }
                GLES30.glUniform3f(litShader.uShrinePos, 0f, 3.2f, -1.5f)
            }
            inVillageEnv -> {
                GLES30.glUniform3f(litShader.uLightColor, 1.0f * glowBoost, 0.88f * glowBoost, 0.66f * glowBoost)
                GLES30.glUniform3f(litShader.uShrinePos, 0f, 3.4f, -2f)
            }
            inCityEnv -> {
                GLES30.glUniform3f(litShader.uLightColor, 0.96f * glowBoost, 0.94f * glowBoost, 0.88f * glowBoost)
                GLES30.glUniform3f(litShader.uShrinePos, 0f, 4.2f, -4f)
            }
            inCavernEnv -> {
                // Warm flickering lantern/torch light following the hero through pitch-dark caverns!
                val flicker = 0.94f + sin(globalTime * 11.5f) * 0.04f + cos(globalTime * 7.2f) * 0.02f
                GLES30.glUniform3f(
                    litShader.uLightColor,
                    1.0f * glowBoost * flicker,
                    0.76f * glowBoost * flicker,
                    0.42f * glowBoost * flicker,
                )
                val sunlit = cavernMap.sunlitExitPos
                if (sunlit != null && (sunlit - heroPos).length() < 16f) {
                    GLES30.glUniform3f(litShader.uShrinePos, sunlit.x, 3.5f, sunlit.z)
                } else {
                    GLES30.glUniform3f(litShader.uShrinePos, cavernMap.savePointPos.x, 2.2f, cavernMap.savePointPos.z)
                }
            }
            inGrottoEnv -> {
                GLES30.glUniform3f(litShader.uLightColor, 0.92f * glowBoost, 0.68f * glowBoost, 1.0f * glowBoost)
                GLES30.glUniform3f(litShader.uShrinePos, savePointPos.x, 2.2f, savePointPos.z)
            }
            else -> {
                GLES30.glUniform3f(litShader.uLightColor, 1.0f * glowBoost, 0.72f * glowBoost, 0.34f * glowBoost)
                if (inBattle) {
                    GLES30.glUniform3f(litShader.uShrinePos, 0f, 3.2f, 0f)
                } else {
                    GLES30.glUniform3f(litShader.uShrinePos, labyrinth.waystonePos.x, 2.2f, labyrinth.waystonePos.z)
                }
            }
        }
        // Upload nearest 8 flickering cavern brazier point lights so torches genuinely light up tunnels!
        if (inCavernEnv && cavernMap.brazierPositions.isNotEmpty()) {
            val ranked = cavernMap.brazierPositions
                .mapIndexed { idx, p -> Triple(idx, p, (p.x - heroPos.x) * (p.x - heroPos.x) + (p.z - heroPos.z) * (p.z - heroPos.z)) }
                .filter { it.third <= 46f * 46f }
                .sortedBy { it.third }
                .take(8)
            val count = ranked.size
            for (i in 0 until count) {
                val (idx, p, _) = ranked[i]
                val flicker = 0.90f + sin(globalTime * 11.2f + idx * 1.9f) * 0.08f + cos(globalTime * 7.4f + idx * 2.3f) * 0.04f
                torchPosArr[i * 3] = p.x
                torchPosArr[i * 3 + 1] = 1.65f
                torchPosArr[i * 3 + 2] = p.z
                torchColArr[i * 3] = 1.25f * flicker
                torchColArr[i * 3 + 1] = 0.78f * flicker
                torchColArr[i * 3 + 2] = 0.34f * flicker
            }
            GLES30.glUniform1i(litShader.uTorchCount, count)
            if (count > 0) {
                GLES30.glUniform3fv(litShader.uTorchPos, count, torchPosArr, 0)
                GLES30.glUniform3fv(litShader.uTorchColor, count, torchColArr, 0)
            }
        } else {
            GLES30.glUniform1i(litShader.uTorchCount, 0)
        }
        val fogMul = activeSettings.fogDensity.multiplier
        GLES30.glUniform3f(litShader.uFogColor, activeFogR * dimFogScale, activeFogG * dimFogScale, activeFogB * dimFogScale)
        GLES30.glUniform1f(litShader.uFogDensity, when {
            inBeachEnv && cutsceneMode == CutsceneMode.BEACH_FLASHBACK -> 0.0072f * fogMul
            inBeachEnv -> 0.0155f * fogMul
            inHighlandMap -> 0.0085f * fogMul
            inWorldMap -> 0.0095f * fogMul
            inInteriorEnv -> 0.0045f * fogMul
            inVillageEnv -> 0.012f * fogMul
            inCityEnv -> 0.0092f * fogMul
            inCavernEnv && inBattle -> 0.022f * fogMul
            inCavernEnv -> (0.030f + (currentCavernFloor - 1) * 0.004f) * fogMul
            inGrottoEnv && inBattle -> 0.022f * fogMul
            inGrottoEnv -> 0.034f * fogMul
            inBattle -> 0.022f * fogMul
            else -> fogDensity * fogMul
        })
        GLES30.glUniform1f(litShader.uSceneDim, battleDimFactor)
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        GLES30.glUniform1f(litShader.uAlpha, 1f)

        when {
            inBeachEnv -> renderBeach()
            inHighlandMap -> renderHighlandWorldMap()
            inWorldMap -> renderWorldMap()
            inInteriorEnv -> currentInterior()?.let { renderInterior(it) }
            inSettlementEnv -> SettlementData.layoutFor(worldZone)?.let { renderSettlement(it) }
            inGrottoEnv -> renderGrotto(inBattle)
            inCavernEnv && inBattle -> renderCavernBattleArena()
            inCavernEnv -> renderCavern()
            worldZone == WorldZone.TEST_ROOM || inBattle -> renderBattleArena()
            else -> {
                renderLabyrinth()
                renderLandmarksAndOldMan()
            }
        }
        if (!inBattle && cutsceneMode == CutsceneMode.NONE) {
            when (fieldLeader) {
                PartyActor.HERO -> {
                    renderArticulatedHero()
                    if (linaJoined && !inBeachEnv) renderArticulatedLina()
                    if (rafahJoined && !inBeachEnv) renderArticulatedRafah()
                }
                PartyActor.LINA -> {
                    // Render Lina at the player's exploration position/yaw/stride (unarmed out of battle!)
                    val prevPos = linaPos; val prevYaw = linaYaw; val prevSpeed = linaMoveSpeedNorm
                    val prevWalk = linaWalkPhase; val prevSummon = linaWeaponSummon
                    val prevMove = linaActiveMove; val prevAttack = linaAttackActive
                    linaPos = heroPos; linaYaw = heroYaw; linaMoveSpeedNorm = heroMoveSpeedNorm
                    linaWalkPhase = heroWalkPhase; linaWeaponSummon = 0f
                    linaActiveMove = LinaAnimMove.IDLE_OR_RUN; linaAttackActive = false
                    renderArticulatedLina()
                    linaPos = prevPos; linaYaw = prevYaw; linaMoveSpeedNorm = prevSpeed
                    linaWalkPhase = prevWalk; linaWeaponSummon = prevSummon
                    linaActiveMove = prevMove; linaAttackActive = prevAttack
                    if (rafahJoined && !inBeachEnv) renderArticulatedRafah()
                }
                PartyActor.RAFAH -> {
                    // Render Rafah at the player's exploration position/yaw/stride with wide digitigrade legs & Esmeralda!
                    val prevPos = rafahPos; val prevYaw = rafahYaw; val prevSpeed = rafahMoveSpeedNorm
                    val prevWalk = rafahWalkPhase; val prevMove = rafahActiveMove; val prevAttack = rafahAttackActive
                    val prevOnBack = rafahAxeOnBack; val prevPlanted = rafahAxePlanted
                    rafahPos = heroPos; rafahYaw = heroYaw; rafahMoveSpeedNorm = heroMoveSpeedNorm
                    rafahWalkPhase = heroWalkPhase; rafahActiveMove = RafahAnimMove.IDLE_OR_RUN; rafahAttackActive = false
                    rafahAxeOnBack = heroMoveSpeedNorm > 0.86f
                    rafahAxePlanted = false
                    renderArticulatedRafah()
                    rafahPos = prevPos; rafahYaw = prevYaw; rafahMoveSpeedNorm = prevSpeed
                    rafahWalkPhase = prevWalk; rafahActiveMove = prevMove; rafahAttackActive = prevAttack
                    rafahAxeOnBack = prevOnBack; rafahAxePlanted = prevPlanted
                    if (linaJoined && !inBeachEnv) renderArticulatedLina()
                }
            }
            // Show Lina visibly standing/bracing inside Floor 2's torchlit arena BEFORE the rescue cutscene triggers!
            if (inCavernEnv && currentCavernFloor == 2 && !linaJoined) {
                cavernMap.linaEventPos?.let { linaSpot ->
                    val prevPos = linaPos; val prevYaw = linaYaw; val prevSpeed = linaMoveSpeedNorm
                    val prevWalk = linaWalkPhase; val prevSummon = linaWeaponSummon
                    val prevMove = linaActiveMove; val prevAttack = linaAttackActive
                    linaPos = linaSpot
                    linaYaw = PI.toFloat() * 0.0f // facing south down the corridor toward the approaching hero!
                    linaMoveSpeedNorm = 0f
                    linaWalkPhase = globalTime * 1.4f
                    linaWeaponSummon = 1f
                    linaActiveMove = LinaAnimMove.IDLE_OR_RUN
                    linaAttackActive = false
                    renderArticulatedLina()
                    linaPos = prevPos; linaYaw = prevYaw; linaMoveSpeedNorm = prevSpeed
                    linaWalkPhase = prevWalk; linaWeaponSummon = prevSummon
                    linaActiveMove = prevMove; linaAttackActive = prevAttack
                }
            }
        } else {
            renderArticulatedHero()
            if ((linaJoined && !inBeachEnv) || cutsceneMode == CutsceneMode.LINA_RESCUE || (inBattle && linaInBattle)) {
                renderArticulatedLina()
            }
            if ((rafahJoined && !inBeachEnv) || (inBattle && rafahInBattle)) {
                renderArticulatedRafah()
            }
        }
        if (!inBeachEnv && !inSettlementEnv) {
            renderMonsters()
        }
        if (!inBattle && !inBeachEnv && !inWorldMap && !inGrottoEnv && !inCavernEnv && !inSettlementEnv) {
            renderForestNightWildlife()
        }
        if (woodDebris.isNotEmpty()) {
            renderWoodDebris()
        }
        if (!inBattle && groundDrops.isNotEmpty()) {
            renderGroundDrops(groundDrops)
        } else if (inBattle && battleDissolveDrops.isNotEmpty()) {
            renderGroundDrops(battleDissolveDrops)
        }

        if (!inBattle && !inGrottoEnv && !inWorldMap && !inCavernEnv && !inBeachEnv && !inSettlementEnv) {
            // Opaque pure #000000 void behind the wooden exit door so opening it reveals absolute darkness!
            unlitShader.use()
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, labyrinth.exitDoorPos.x, labyrinth.exitDoorPos.y, labyrinth.exitDoorPos.z)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            GLES30.glUniform3f(unlitShader.uColor, 0f, 0f, 0f)
            GLES30.glUniform1f(unlitShader.uAlphaScale, 1f)
            envMeshes.voidPortal.draw()
        } else if (inBeachEnv) {
            // Deep shadowy mystery core recessed inside the curved forest-root tunnel behind the archway
            unlitShader.use()
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, beachGatePos.x + 6.9f, 0f, beachGatePos.z - 0.85f)
            Matrix.rotateM(modelMatrix, 0, -90f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 1.55f, 1.15f, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            GLES30.glUniform3f(unlitShader.uColor, 0.01f, 0.024f, 0.02f)
            GLES30.glUniform1f(unlitShader.uAlphaScale, 1f)
            envMeshes.voidPortal.draw()
        } else {
            unlitShader.use()
        }

        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(false)
        GLES30.glDisable(GLES30.GL_CULL_FACE)

        if (inBeachEnv) {
            // Layered volumetric emerald-twilight mist veils drifting inside the mysterious forest tunnel
            val pulse = 0.05f * sin(globalTime * 1.4f)
            // Near mist veil
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, beachGatePos.x + 2.15f, 0f, beachGatePos.z - 0.02f)
            Matrix.rotateM(modelMatrix, 0, -90f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 1.32f, 1.05f, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            GLES30.glUniform3f(unlitShader.uColor, 0.11f, 0.28f, 0.23f)
            GLES30.glUniform1f(unlitShader.uAlphaScale, 0.26f + pulse)
            envMeshes.voidPortal.draw()

            // Deep darkening mist veil further inside the curve
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, beachGatePos.x + 4.45f, 0f, beachGatePos.z - 0.30f)
            Matrix.rotateM(modelMatrix, 0, -90f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 1.34f, 1.06f, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            GLES30.glUniform3f(unlitShader.uColor, 0.03f, 0.10f, 0.085f)
            GLES30.glUniform1f(unlitShader.uAlphaScale, 0.58f - pulse * 0.5f)
            envMeshes.voidPortal.draw()
        }

        if (!inBattle && groundDrops.isNotEmpty()) {
            renderGroundDropHalos(groundDrops)
        } else if (inBattle && battleDissolveDrops.isNotEmpty()) {
            renderGroundDropHalos(battleDissolveDrops)
        }
        renderStealthIndicators()
        renderEnemyOverheadMarks()
        renderHeroSlashAndRing()
        renderBattleMagicAndAuras()
        renderFirefliesAndSparks()

        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun renderBeach() {
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)

        // Towering stratified coastal cliff rising behind the crash spot
        drawMesh(beachLifeMeshes.cliffWall, -7.8f, -0.2f, -7.2f, yawDeg = 32f, scale = 1.0f)
        // Secondary side rock wall sealing left edge
        drawMesh(beachLifeMeshes.cliffWall, -16.8f, -0.6f, 2.5f, yawDeg = 92f, scale = 0.85f)

        // Sandy sculpted beach shore
        drawMesh(beachLifeMeshes.beachTerrain, 0f, 0f, 0f)

        // Gently swaying ocean surface + scalloped shoreline foam
        val tideShift = sin(globalTime * 0.95f) * 0.45f
        val seaBob = sin(globalTime * 1.1f) * 0.06f
        drawMesh(beachLifeMeshes.oceanPlane, 0f, seaBob, tideShift * 0.55f)
        GLES30.glUniform1f(litShader.uEmissive, 0.22f)
        drawMesh(beachLifeMeshes.foamRibbon, 0f, 0.02f + seaBob * 0.4f, tideShift * 0.85f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)

        // Driftwood, wave-worn coastal boulders & shells along the single path
        drawMesh(beachLifeMeshes.driftwood, 1.8f, 0.02f, 2.6f, yawDeg = 28f, scale = 1.1f)
        drawMesh(beachLifeMeshes.driftwood, 9.6f, 0.02f, 3.1f, yawDeg = -18f, scale = 0.92f)
        val boulderCoords = listOf(
            Triple(-9.6f, 3.4f, 1.35f), Triple(-6.8f, -4.6f, 1.55f),
            Triple(-2.2f, -5.0f, 1.2f), Triple(4.2f, 4.9f, 0.95f),
            Triple(13.2f, 4.4f, 1.25f), Triple(16.6f, 2.8f, 1.1f),
        )
        boulderCoords.forEachIndexed { i, (bx, bz, bs) ->
            drawMesh(beachLifeMeshes.coastalBoulder, bx, 0f, bz, yawDeg = i * 67f, scale = bs)
        }
        val shellCoords = listOf(-4.2f to 1.6f, 0.8f to 0.9f, 6.4f to 2.2f, 11.2f to 0.4f, 14.5f to 1.6f)
        shellCoords.forEachIndexed { i, (sx, sz) ->
            drawMesh(beachLifeMeshes.seaShell, sx, 0.03f, sz, yawDeg = i * 54f, scale = 1.0f)
        }

        // Dense coastal forest border hugging the north side and wrapping completely around the archway tunnel
        val treeCoords = listOf(
            -0.5f to -6.4f, 2.8f to -5.8f, 6.2f to -6.2f, 9.5f to -5.6f,
            12.8f to -6.0f, 16.0f to -5.5f, 19.2f to -5.2f, 20.6f to -6.8f,
            22.6f to -4.8f, 24.4f to -1.6f, 24.0f to 1.8f, 21.8f to 2.8f,
            19.6f to 2.6f, 22.8f to -6.6f, 26.2f to -3.6f, 26.4f to 0.2f,
            1.6f to -8.6f, 5.2f to -8.4f, 8.8f to -8.6f,
            12.6f to -8.2f, 16.4f to -8.0f, 19.8f to -7.8f,
        )
        treeCoords.forEachIndexed { idx, (tx, tz) ->
            val sc = if (tx >= 19f) 1.25f + hashFloat(idx * 23 + 7) * 0.45f else 1.05f + hashFloat(idx * 23 + 7) * 0.42f
            drawMesh(beachLifeMeshes.coastalTree, tx, 0f, tz, yawDeg = idx * 43f, scale = sc)
        }

        // Deep ancient archway tunnel passage leading into the mysterious Forest Labyrinth
        GLES30.glUniform1f(litShader.uEmissive, 0.14f + sin(globalTime * 2.2f) * 0.05f)
        drawMesh(beachLifeMeshes.forestArchway, beachGatePos.x, 0f, beachGatePos.z, yawDeg = -90f, scale = 1.12f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)

        // Hero's fallen greatsword resting on the sand until picked up during the awakening cutscene
        if (!beachSwordPickedUp) {
            val glint = 0.25f + sin(globalTime * 4.5f) * 0.18f
            GLES30.glUniform1f(litShader.uEmissive, glint)
            drawMesh(beachLifeMeshes.fallenSword, beachSwordPos.x, 0.05f, beachSwordPos.z, yawDeg = 32f, scale = 1.15f)
            GLES30.glUniform1f(litShader.uEmissive, 0f)
        }

        // Mysterious hooded figure standing atop the colossal cliff watching Kael's fall during the stormy flashback
        if (cutsceneMode == CutsceneMode.BEACH_FLASHBACK && cutsceneTimer >= 2.0f) {
            val watcherPos = Vec3(-3.4f, 41.6f, -9.8f)
            val watcherYawDeg = Math.toDegrees(yawFromDir(beachStartPos.x - watcherPos.x, beachStartPos.z - watcherPos.z).toDouble()).toFloat()
            val sway = sin(globalTime * 2.4f) * 2.0f
            GLES30.glUniform3f(litShader.uTint, 0.06f, 0.06f, 0.10f)
            GLES30.glUniform1f(litShader.uFlash, 0f)
            GLES30.glUniform1f(litShader.uEmissive, 0.02f)

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, watcherPos.x, watcherPos.y, watcherPos.z)
            Matrix.rotateM(modelMatrix, 0, watcherYawDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, sway, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, 2.05f, 2.05f, 2.05f)
            uploadLitMatrix(modelMatrix)
            oldManMeshes.body.draw()

            drawChildXY(oldManMeshes.head, 0f, 1.38f, 0.13f, 22f, 0f)

            // Both draped sleeves still at sides (no staff silhouette)
            Matrix.translateM(upperMat, 0, modelMatrix, 0, -0.30f, 1.24f, 0.08f)
            Matrix.rotateM(upperMat, 0, 8f, 1f, 0f, 0f)
            uploadLitMatrix(upperMat)
            oldManMeshes.leftUpperArm.draw()
            Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -0.24f, 0f)
            Matrix.rotateM(lowerMat, 0, -10f, 1f, 0f, 0f)
            uploadLitMatrix(lowerMat)
            oldManMeshes.leftForearm.draw()

            Matrix.translateM(upperMat, 0, modelMatrix, 0, 0.30f, 1.24f, 0.08f)
            Matrix.rotateM(upperMat, 0, 8f, 1f, 0f, 0f)
            uploadLitMatrix(upperMat)
            oldManMeshes.rightUpperArm.draw()
            Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -0.24f, 0f)
            Matrix.rotateM(lowerMat, 0, -10f, 1f, 0f, 0f)
            uploadLitMatrix(lowerMat)
            oldManMeshes.leftForearm.draw()

            GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
            GLES30.glUniform1f(litShader.uEmissive, 0f)
        }
    }

    private fun renderForestNightWildlife() {
        val density = activeSettings.ambientLife.densityMultiplier
        if (density <= 0.01f) return
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0.06f)

        // 1. Subtle nocturnal owl gliding periodically overhead through canopy gaps
        val owlCycle = (globalTime * 0.085f) % 1f
        if (owlCycle < 0.72f) {
            val p = owlCycle / 0.72f
            val ox = heroPos.x + lerp(-16f, 16f, p)
            val oz = heroPos.z + sin(p * 3.14159f) * 4.5f - 6.0f
            val oy = 6.2f + sin(globalTime * 1.4f) * 0.45f
            val flap = sin(globalTime * 3.8f) * 26f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, ox, oy, oz)
            Matrix.rotateM(modelMatrix, 0, 82f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.85f, 0.85f, 0.85f)
            uploadLitMatrix(modelMatrix)
            beachLifeMeshes.owlBody.draw()

            Matrix.rotateM(tempMat, 0, modelMatrix, 0, flap, 0f, 0f, 1f)
            uploadLitMatrix(tempMat)
            beachLifeMeshes.owlWingLeft.draw()

            Matrix.rotateM(tempMat, 0, modelMatrix, 0, -flap, 0f, 0f, 1f)
            uploadLitMatrix(tempMat)
            beachLifeMeshes.owlWingRight.draw()
        }

        // 2. Small pair of bats darting briefly past at dusk height
        val batCount = if (density >= 1.3f) 3 else if (density >= 0.9f) 2 else 1
        for (i in 0 until batCount) {
            val cycle = ((globalTime * 0.14f + i * 0.37f) % 1f)
            if (cycle > 0.55f) continue
            val p = cycle / 0.55f
            val bx = heroPos.x + lerp(12f, -12f, p) + i * 1.4f
            val bz = heroPos.z - 4.2f + sin(p * 7.2f + i * 2.1f) * 2.2f
            val by = 3.8f + i * 0.6f + cos(p * 9.0f + i) * 0.55f
            val flap = sin(globalTime * 14f + i * 1.9f) * 42f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, bx, by, bz)
            Matrix.rotateM(modelMatrix, 0, -90f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.65f, 0.65f, 0.65f)
            uploadLitMatrix(modelMatrix)
            beachLifeMeshes.batBody.draw()

            Matrix.rotateM(tempMat, 0, modelMatrix, 0, flap, 0f, 0f, 1f)
            uploadLitMatrix(tempMat)
            beachLifeMeshes.batWingLeft.draw()

            Matrix.rotateM(tempMat, 0, modelMatrix, 0, -flap, 0f, 0f, 1f)
            uploadLitMatrix(tempMat)
            beachLifeMeshes.batWingRight.draw()
        }
        GLES30.glUniform1f(litShader.uEmissive, 0f)
    }

    private fun renderGrotto(inBattle: Boolean) {
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)

        if (inBattle) {
            // Wide-open gothic Dryad boss arena matching the open forest clearing so camera & movement never feel cramped
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.scaleM(modelMatrix, 0, 2.75f, 1f, 1.50f)
            uploadLitMatrix(modelMatrix)
            dryadMeshes.grottoFloor.draw()

            // Outer ring of obsidian cavern spires far outside the max camera ring (r = 20.5..24.5m)
            val spireCount = 16
            for (i in 0 until spireCount) {
                val ang = (i.toFloat() / spireCount) * (PI.toFloat() * 2f) + 0.14f
                val rad = 20.5f + hashFloat(i * 31 + 11) * 4.0f
                val px = sin(ang) * rad
                val pz = cos(ang) * rad
                val sc = 1.25f + hashFloat(i * 19 + 5) * 0.65f
                drawMesh(dryadMeshes.grottoPillar, px, 0f, pz, i * 47f, sc)
            }

            // Outer ring of bioluminescent violet mushrooms framing the arena rim (r = 16.5..19.2m)
            GLES30.glUniform1f(litShader.uEmissive, 0.30f)
            val mushCount = 14
            for (i in 0 until mushCount) {
                val ang = (i.toFloat() / mushCount) * (PI.toFloat() * 2f) + 0.32f
                val rad = 16.5f + hashFloat(i * 23 + 3) * 2.7f
                val mx = sin(ang) * rad
                val mz = cos(ang) * rad
                drawMesh(dryadMeshes.mushroomCluster, mx, 0f, mz, i * 63f, 1.05f + hashFloat(i * 13) * 0.55f)
            }
            GLES30.glUniform1f(litShader.uEmissive, 0f)

            // Towering corrupted roots encircling the far rim (r = 18.2..21.2m)
            val rootCount = 12
            for (i in 0 until rootCount) {
                val ang = (i.toFloat() / rootCount) * (PI.toFloat() * 2f) + 0.08f
                val rad = 18.2f + hashFloat(i * 17 + 7) * 3.0f
                val rx = sin(ang) * rad
                val rz = cos(ang) * rad
                val hScale = 1.15f + hashFloat(i * 29) * 0.55f
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, rx, 0f, rz)
                Matrix.rotateM(modelMatrix, 0, i * 52f + 15f, 0f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, 1.45f, hScale, 1.45f)
                uploadLitMatrix(modelMatrix)
                dryadMeshes.blockingRoot.draw()
            }
            return
        }

        drawMesh(dryadMeshes.grottoFloor, 0f, 0f, 0f)

        // Flanking jagged obsidian spires & dead-root cavern pillars
        val pillarCoords = listOf(
            -8.2f to -12.0f, 8.2f to -12.0f,
            -8.5f to -5.5f, 8.5f to -5.5f,
            -8.4f to 1.5f, 8.4f to 1.5f,
            -8.2f to 8.5f, 8.2f to 8.5f,
            -8.0f to 14.5f, 8.0f to 14.5f,
            -5.2f to -14.8f, 0f to -15.6f, 5.2f to -14.8f,
        )
        for ((idx, pt) in pillarCoords.withIndex()) {
            val sc = 0.92f + hashFloat(idx * 23 + 7) * 0.42f
            drawMesh(dryadMeshes.grottoPillar, pt.first, 0f, pt.second, idx * 43f, sc)
        }

        // Bioluminescent violet mushroom clusters along the grotesque chamber edges
        val mushCoords = listOf(
            -6.2f to 11.8f, -2.5f to 12.6f, 6.4f to 11.5f,
            -6.8f to 4.2f, 6.8f to 3.8f, -6.5f to -2.8f, 6.6f to -3.2f,
            -4.4f to -8.6f, 4.6f to -8.2f,
        )
        GLES30.glUniform1f(litShader.uEmissive, 0.28f)
        for ((idx, pt) in mushCoords.withIndex()) {
            drawMesh(dryadMeshes.mushroomCluster, pt.first, 0f, pt.second, idx * 67f, 0.85f + hashFloat(idx * 13) * 0.45f)
        }
        GLES30.glUniform1f(litShader.uEmissive, 0f)

        // Save Point pedestal + levitating rotating glowing crystal
        drawMesh(dryadMeshes.savePedestal, savePointPos.x, 0f, savePointPos.z)
        val crystalPulse = 0.65f + sin(globalTime * 3.4f) * 0.25f
        GLES30.glUniform1f(litShader.uEmissive, crystalPulse)
        GLES30.glUniform3f(litShader.uTint, 0.82f, 1.05f, 1.15f)
        val crystalY = 1.68f + sin(globalTime * 2.2f) * 0.14f
        drawMesh(dryadMeshes.saveCrystal, savePointPos.x, crystalY, savePointPos.z, globalTime * 68f, 1.05f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)

        // Wooden treasure chest (base + hinged lid swinging open from back edge)
        val chestYawDeg = -35f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, chestPos.x, 0f, chestPos.z)
        Matrix.rotateM(modelMatrix, 0, chestYawDeg, 0f, 1f, 0f)
        uploadLitMatrix(modelMatrix)
        dryadMeshes.chestBase.draw()

        Matrix.translateM(chestMat, 0, modelMatrix, 0, 0f, 0.58f, -0.34f)
        Matrix.rotateM(chestMat, 0, -chestLidAngleDeg, 1f, 0f, 0f)
        uploadLitMatrix(chestMat)
        dryadMeshes.chestLid.draw()

        // Erupting giant barrier roots behind the hero blocking retreat during & after Dryad intro
        if (grottoRootsProgress > 0.01f && !dryadDefeated) {
            val rootXs = listOf(-5.8f, -3.9f, -2.0f, 0f, 2.0f, 3.9f, 5.8f)
            for ((idx, rx) in rootXs.withIndex()) {
                val hScale = grottoRootsProgress * (0.85f + hashFloat(idx * 17 + 5) * 0.35f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, rx, 0f, 5.4f + (idx % 2) * 0.45f)
                Matrix.rotateM(modelMatrix, 0, idx * 52f + 15f, 0f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, 1.05f, hScale.coerceAtLeast(0.01f), 1.05f)
                uploadLitMatrix(modelMatrix)
                dryadMeshes.blockingRoot.draw()
            }
        }

        // Giant Dryad standing silently at the back of the Grotto before battle starts
        if (!dryadDefeated) {
            val breath = sin(globalTime * 1.45f) * 0.06f
            val sway = sin(globalTime * 0.95f) * 2.4f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, dryadStandPos.x, dryadStandPos.y + breath, dryadStandPos.z)
            Matrix.rotateM(modelMatrix, 0, sway, 0f, 0f, 1f)
            uploadLitMatrix(modelMatrix)
            dryadMeshes.trunkBody.draw()

            drawChildXY(dryadMeshes.headCrown, 0f, 4.05f, 0f, sin(globalTime * 1.1f) * 4f, sin(globalTime * 0.65f) * 8f)
            drawChildXY(dryadMeshes.leftRootArm, -1.42f, 3.48f, 0f, sin(globalTime * 1.3f) * 10f, 0f)
            drawChildXY(dryadMeshes.rightRootArm, 1.42f, 3.48f, 0f, -sin(globalTime * 1.2f) * 10f, 0f)
        } else {
            // Ancient Exit Door revealed behind the defeated Dryad leading to the World Map!
            drawMesh(worldCavernMeshes.exitArchFrame, grottoExitDoorPos.x, 0f, grottoExitDoorPos.z)
            val pulse = 0.55f + sin(globalTime * 3.0f) * 0.25f
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            GLES30.glUniform1f(litShader.uEmissive, pulse)
            drawMesh(worldCavernMeshes.exitPortalVeil, grottoExitDoorPos.x, 0f, grottoExitDoorPos.z)
            GLES30.glUniform1f(litShader.uEmissive, 0f)
            GLES30.glDisable(GLES30.GL_BLEND)
        }
    }

    private fun renderWorldMap() {
        // Coastal peninsula World Map linking ONLY Forest Grotto <-> Caverna Úmida
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        drawMesh(worldCavernMeshes.worldOceanPlane, 0f, 0f, 0f)
        drawMesh(worldCavernMeshes.worldContinent, 0f, 0f, 0f)
        drawMesh(worldCavernMeshes.worldRoadPath, 0f, 0f, 0f)
        drawMesh(worldCavernMeshes.worldRiverAndBridge, 0f, 0f, 0f)

        val mtCoords = listOf(
            Triple(-11.2f, -10.5f, 1.24f), Triple(-6.2f, -13.2f, 1.32f), Triple(5.8f, -12.8f, 1.28f),
            Triple(10.8f, -9.2f, 1.18f), Triple(-12.4f, 0.8f, 1.05f), Triple(12.2f, 1.6f, 1.02f),
        )
        for ((idx, mt) in mtCoords.withIndex()) {
            drawMesh(worldCavernMeshes.worldMountainCluster, mt.first, 0f, mt.second, idx * 47f, mt.third)
        }

        val forestCoords = listOf(
            Triple(-5.8f, 11.4f, 1.05f), Triple(5.6f, 11.0f, 1.02f),
            Triple(-8.2f, 6.2f, 0.96f), Triple(7.6f, 6.8f, 0.94f),
            Triple(-5.4f, -4.6f, 0.90f), Triple(5.8f, -4.2f, 0.88f),
        )
        for ((idx, fc) in forestCoords.withIndex()) {
            drawMesh(worldCavernMeshes.worldForestCluster, fc.first, 0f, fc.second, idx * 53f, fc.third)
        }

        drawMesh(worldCavernMeshes.exitArchFrame, worldForestNodePos.x, 0f, worldForestNodePos.z, 0f, 0.65f)
        drawMesh(worldCavernMeshes.worldCavernEntranceNode, worldCavernNodePos.x, 0f, worldCavernNodePos.z, 18f, 1.12f)

        val ringPulse = 0.92f + sin(globalTime * 3.8f) * 0.14f
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glUniform1f(litShader.uEmissive, 0.72f)
        GLES30.glUniform3f(litShader.uTint, 0.55f, 0.92f, 1.0f)
        drawMesh(worldCavernMeshes.worldBeaconRing, worldCavernNodePos.x, 0.06f, worldCavernNodePos.z, globalTime * 32f, ringPulse * 1.05f)
        GLES30.glUniform3f(litShader.uTint, 0.65f, 1.0f, 0.72f)
        GLES30.glUniform1f(litShader.uEmissive, 0.48f)
        drawMesh(worldCavernMeshes.worldBeaconRing, worldForestNodePos.x, 0.06f, worldForestNodePos.z, -globalTime * 22f, 0.88f)
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun renderHighlandWorldMap() {
        // Distinct sunlit alpine World Map reached ONLY after exiting Caverna Úmida Floor 3!
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        drawMesh(highlandMeshes.valleyMistSea, 0f, 0f, 0f)
        drawMesh(highlandMeshes.terrainPlateau, 0f, 0f, 0f)
        drawMesh(highlandMeshes.limestoneRoads, 0f, 0f, 0f)
        drawMesh(highlandMeshes.alpineRiverAndBridges, 0f, 0f, 0f)

        // Snow-capped alpine peak ring framing the sunlit plateau
        val peakCoords = listOf(
            Triple(-16.5f, -15.2f, 1.25f), Triple(-9.8f, -19.6f, 1.48f),
            Triple(10.8f, -19.2f, 1.52f), Triple(18.2f, -13.4f, 1.38f),
            Triple(20.6f, -5.8f, 1.18f), Triple(-20.4f, -4.6f, 1.22f),
            Triple(-20.2f, 6.4f, 1.10f), Triple(20.8f, 12.6f, 1.08f),
        )
        for ((idx, pk) in peakCoords.withIndex()) {
            drawMesh(highlandMeshes.snowPeakCluster, pk.first, 0f, pk.second, idx * 43f, pk.third)
        }

        // Lush alpine pine groves
        val pineCoords = listOf(
            Triple(-10.8f, 15.8f, 1.08f), Triple(-3.8f, 16.4f, 1.02f), Triple(4.2f, 15.2f, 0.96f),
            Triple(-12.5f, 4.6f, 0.98f), Triple(3.8f, 4.4f, 0.92f), Triple(15.6f, 13.8f, 1.04f),
            Triple(-10.2f, -9.2f, 0.95f), Triple(11.6f, -10.8f, 0.94f),
        )
        for ((idx, pn) in pineCoords.withIndex()) {
            drawMesh(highlandMeshes.alpinePineCluster, pn.first, 0f, pn.second, idx * 59f, pn.third)
        }

        // Animated highland windmill perched near the eastern village meadow
        val wmX = 14.8f; val wmZ = 3.2f
        drawMesh(highlandMeshes.windmillTower, wmX, 0f, wmZ, -32f, 1.0f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, wmX, 2.38f, wmZ)
        Matrix.rotateM(modelMatrix, 0, -32f, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, 0f, 0f, 0.78f)
        Matrix.rotateM(modelMatrix, 0, globalTime * 34f, 0f, 0f, 1f)
        uploadLitMatrix(modelMatrix)
        highlandMeshes.windmillBlades.draw()

        // Drifting cloud puffs orbiting the plateau below the horizon
        for (i in 0 until 10) {
            val ang = i * 0.628f + globalTime * 0.025f
            val r = 29.5f + (i % 3) * 3.8f
            val cy = -2.2f + (i % 4) * 1.45f
            drawMesh(highlandMeshes.cloudPuff, cos(ang) * r, cy, sin(ang) * r, i * 37f, 1.0f + (i % 3) * 0.22f)
        }

        // Landmarks: Sunlit Cavern Exit, Vila de Cinzabruna & Cidadela de Alta Pedra
        drawMesh(highlandMeshes.cavernExitNode, highlandCavernExitNodePos.x, 0f, highlandCavernExitNodePos.z, 118f, 1.12f)
        drawMesh(settlementMeshes.worldVillageNode, highlandVillageNodePos.x, 0f, highlandVillageNodePos.z, -24f, 1.18f)
        drawMesh(settlementMeshes.worldCityNode, highlandCityNodePos.x, 0.35f, highlandCityNodePos.z, 10f, 1.28f)

        val ringPulse = 0.92f + sin(globalTime * 3.8f) * 0.14f
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glUniform1f(litShader.uEmissive, 0.78f)
        GLES30.glUniform3f(litShader.uTint, 1.0f, 0.92f, 0.56f)
        drawMesh(worldCavernMeshes.worldBeaconRing, highlandCavernExitNodePos.x, 0.08f, highlandCavernExitNodePos.z, globalTime * 28f, ringPulse * 1.06f)
        GLES30.glUniform3f(litShader.uTint, 0.62f, 1.0f, 0.74f)
        drawMesh(worldCavernMeshes.worldBeaconRing, highlandVillageNodePos.x, 0.08f, highlandVillageNodePos.z, -globalTime * 26f, ringPulse * 1.12f)
        GLES30.glUniform3f(litShader.uTint, 0.96f, 0.88f, 1.0f)
        drawMesh(worldCavernMeshes.worldBeaconRing, highlandCityNodePos.x, 0.45f, highlandCityNodePos.z, globalTime * 24f, ringPulse * 1.28f)
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun renderCavern() {
        val cullDistSq = 58f * 58f
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)

        for (r in 0 until cavernMap.rows) {
            for (c in 0 until cavernMap.cols) {
                val center = cavernMap.tileCenter(c, r)
                val dx = center.x - heroPos.x
                val dz = center.z - heroPos.z
                if (dx * dx + dz * dz > cullDistSq) continue
                if (cavernMap.isWallTile(c, r)) {
                    val mesh = if ((r + c) % 2 == 0) worldCavernMeshes.cavernWallClusterA else worldCavernMeshes.cavernWallClusterB
                    drawMesh(mesh, center.x, 0f, center.z, ((r * 37 + c * 59) % 360).toFloat())
                } else {
                    drawMesh(worldCavernMeshes.cavernFloorTile, center.x, 0f, center.z)
                }
            }
        }
        // Timber mine arches, ore mine carts, wooden bridges & collapsed rubble
        for (a in cavernMap.archPositions) {
            if ((a.pos - heroPos).let { it.x * it.x + it.z * it.z } > cullDistSq) continue
            drawMesh(settlementMeshes.cavernTimberArch, a.pos.x, 0f, a.pos.z, a.yawDeg, a.scale)
        }
        for (mc in cavernMap.mineCartPositions) {
            if ((mc.pos - heroPos).let { it.x * it.x + it.z * it.z } > cullDistSq) continue
            drawMesh(settlementMeshes.cavernMineCart, mc.pos.x, 0f, mc.pos.z, mc.yawDeg, mc.scale)
        }
        for (br in cavernMap.bridgePositions) {
            if ((br.pos - heroPos).let { it.x * it.x + it.z * it.z } > cullDistSq) continue
            drawMesh(settlementMeshes.cavernWoodenBridge, br.pos.x, 0.04f, br.pos.z, br.yawDeg, br.scale)
        }
        for (rb in cavernMap.rubblePositions) {
            if ((rb.pos - heroPos).let { it.x * it.x + it.z * it.z } > cullDistSq) continue
            drawMesh(settlementMeshes.cavernRubblePile, rb.pos.x, 0f, rb.pos.z, rb.yawDeg, rb.scale)
        }
        // Iron braziers + warm flickering emissive flames
        for ((idx, pos) in cavernMap.brazierPositions.withIndex()) {
            if ((pos - heroPos).let { it.x * it.x + it.z * it.z } > cullDistSq) continue
            drawMesh(settlementMeshes.cavernBrazier, pos.x, 0f, pos.z, idx * 33f, 1.0f)
        }
        GLES30.glUniform1f(litShader.uEmissive, 0.92f)
        GLES30.glUniform3f(litShader.uTint, 1.15f, 0.92f, 0.55f)
        for ((idx, pos) in cavernMap.brazierPositions.withIndex()) {
            if ((pos - heroPos).let { it.x * it.x + it.z * it.z } > cullDistSq) continue
            val flicker = 0.88f + sin(globalTime * 11f + idx * 1.9f) * 0.14f
            drawMesh(settlementMeshes.cavernBrazierFlame, pos.x, 1.12f, pos.z, globalTime * 45f + idx * 27f, flicker)
        }
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)

        // Stalagmites & floor-tinted glowing crystal clusters within view distance
        for ((idx, pos) in cavernMap.stalagmitePositions.withIndex()) {
            val dx = pos.x - heroPos.x; val dz = pos.z - heroPos.z
            if (dx * dx + dz * dz > cullDistSq) continue
            drawMesh(worldCavernMeshes.cavernStalagmite, pos.x, 0f, pos.z, idx * 43f, 0.90f + hashFloat(idx * 17) * 0.35f)
        }
        when (currentCavernFloor) {
            2 -> GLES30.glUniform3f(litShader.uTint, 1.15f, 0.65f, 1.38f) // Amethyst abyss glow
            3 -> GLES30.glUniform3f(litShader.uTint, 1.35f, 0.98f, 0.55f) // Golden abyssal sanctuary glow
            else -> GLES30.glUniform3f(litShader.uTint, 0.85f, 1.12f, 1.25f) // Damp aqua glow
        }
        GLES30.glUniform1f(litShader.uEmissive, 0.62f)
        for ((idx, pos) in cavernMap.crystalPositions.withIndex()) {
            val dx = pos.x - heroPos.x; val dz = pos.z - heroPos.z
            if (dx * dx + dz * dz > cullDistSq) continue
            drawMesh(worldCavernMeshes.cavernCrystalCluster, pos.x, 0f, pos.z, idx * 61f, 0.88f + hashFloat(idx * 13) * 0.32f)
        }
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)

        // Shallow glowing underground pools
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glUniform1f(litShader.uEmissive, 0.25f)
        for ((idx, pos) in cavernMap.poolPositions.withIndex()) {
            val dx = pos.x - heroPos.x; val dz = pos.z - heroPos.z
            if (dx * dx + dz * dz > cullDistSq) continue
            drawMesh(worldCavernMeshes.cavernWaterPool, pos.x, 0f, pos.z, idx * 35f, 1.0f)
        }
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        GLES30.glDisable(GLES30.GL_BLEND)

        // Interactive Rune Puzzles: Pillars + Spinning Crystals + Sealed Stone Gates
        for (puz in cavernMap.puzzles) {
            val r = ((puz.colorHex shr 16) and 0xFF) / 255f
            val g = ((puz.colorHex shr 8) and 0xFF) / 255f
            val b = (puz.colorHex and 0xFF) / 255f
            val solved = puz.id in solvedCavernPuzzleIds
            puz.switchPositions.forEachIndexed { idx, swPos ->
                val active = solved || "${puz.id}_$idx" in activatedSwitchKeys
                drawMesh(settlementMeshes.runeSwitchPillar, swPos.x, 0f, swPos.z, idx * 45f, 1.0f)
                if (active) {
                    GLES30.glUniform3f(litShader.uTint, 0.35f + r * 0.9f, 0.35f + g * 0.9f, 0.35f + b * 0.9f)
                    GLES30.glUniform1f(litShader.uEmissive, 0.90f + sin(globalTime * 4.5f + idx) * 0.14f)
                } else {
                    GLES30.glUniform3f(litShader.uTint, 0.45f + r * 0.25f, 0.45f + g * 0.25f, 0.45f + b * 0.25f)
                    GLES30.glUniform1f(litShader.uEmissive, 0.22f)
                }
                val bob = if (active) 1.56f + sin(globalTime * 3.0f + idx) * 0.12f else 1.40f
                drawMesh(settlementMeshes.runeSwitchCrystal, swPos.x, bob, swPos.z, globalTime * (if (active) 95f else 22f), if (active) 1.15f else 0.92f)
                GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
                GLES30.glUniform1f(litShader.uEmissive, 0f)
            }
            if (!solved) {
                GLES30.glUniform3f(litShader.uTint, 0.72f + r * 0.28f, 0.72f + g * 0.28f, 0.72f + b * 0.28f)
                GLES30.glUniform1f(litShader.uEmissive, 0.26f + sin(globalTime * 2.8f) * 0.08f)
                drawMesh(settlementMeshes.sealedStoneGate, puz.gatePos.x, 0f, puz.gatePos.z, puz.gateYawDeg, 1.0f)
                GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
                GLES30.glUniform1f(litShader.uEmissive, 0f)
            }
        }

        // Natural carved cavern rock doorway back to World Map (Floor 1)
        if (currentCavernFloor == 1) {
            drawMesh(worldCavernMeshes.cavernExitArch, cavernMap.entrancePos.x, 0f, cavernMap.entrancePos.z + 1.4f)
        }
        // Natural carved rock doorways connecting Andar 1 <-> 2 <-> 3 (NO staircases!)
        cavernMap.stairsDownPos?.let { p ->
            GLES30.glUniform1f(litShader.uEmissive, 0.38f + sin(globalTime * 3f) * 0.14f)
            drawMesh(worldCavernMeshes.cavernStairsDown, p.x, 0f, p.z, 0f, 1.08f)
            GLES30.glUniform1f(litShader.uEmissive, 0f)
        }
        cavernMap.stairsUpPos?.let { p ->
            GLES30.glUniform1f(litShader.uEmissive, 0.38f + cos(globalTime * 3f) * 0.14f)
            drawMesh(worldCavernMeshes.cavernStairsUp, p.x, 0f, p.z, 0f, 1.08f)
            GLES30.glUniform1f(litShader.uEmissive, 0f)
        }
        // Floor 3 brightly sunlit cavern exit tunnel leading out to the World Map!
        cavernMap.sunlitExitPos?.let { ex ->
            GLES30.glUniform1f(litShader.uEmissive, 0.72f + sin(globalTime * 2.1f) * 0.08f)
            drawMesh(worldCavernMeshes.cavernSunlitExit, ex.x, 0f, ex.z, 0f, 1.15f)
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            GLES30.glDepthMask(false)
            GLES30.glDisable(GLES30.GL_CULL_FACE)
            GLES30.glUniform1f(litShader.uEmissive, 0.96f)
            GLES30.glUniform1f(litShader.uAlpha, 0.42f + sin(globalTime * 1.9f) * 0.08f)
            drawMesh(worldCavernMeshes.cavernSunbeamShaft, ex.x, 0f, ex.z + 1.2f, 0f, 1.18f)
            GLES30.glUniform1f(litShader.uAlpha, 1f)
            GLES30.glEnable(GLES30.GL_CULL_FACE)
            GLES30.glDepthMask(true)
            GLES30.glDisable(GLES30.GL_BLEND)
            GLES30.glUniform1f(litShader.uEmissive, 0f)
        }
        // Save Crystal pedestal + levitating crystal
        drawMesh(dryadMeshes.savePedestal, cavernMap.savePointPos.x, 0f, cavernMap.savePointPos.z)
        GLES30.glUniform1f(litShader.uEmissive, 0.68f + sin(globalTime * 3.4f) * 0.22f)
        drawMesh(dryadMeshes.saveCrystal, cavernMap.savePointPos.x, 1.65f + sin(globalTime * 2.2f) * 0.14f, cavernMap.savePointPos.z, globalTime * 68f, 1.02f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)

        // All treasure chests on the current floor with animated hinged lids!
        for (ch in cavernMap.chests) {
            if ((ch.pos - heroPos).let { it.x * it.x + it.z * it.z } > cullDistSq) continue
            val lidDeg = cavernChestLidAngles[ch.id] ?: if (ch.id in openedCavernChestIds) 112f else 0f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, ch.pos.x, 0f, ch.pos.z)
            Matrix.rotateM(modelMatrix, 0, ch.yawDeg, 0f, 1f, 0f)
            uploadLitMatrix(modelMatrix)
            dryadMeshes.chestBase.draw()
            Matrix.translateM(chestMat, 0, modelMatrix, 0, 0f, 0.58f, -0.34f)
            Matrix.rotateM(chestMat, 0, -lidDeg, 1f, 0f, 0f)
            uploadLitMatrix(chestMat)
            dryadMeshes.chestLid.draw()
        }
    }

    private fun renderSettlement(layout: SettlementLayout) {
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        val groundMesh = if (layout.zone == WorldZone.VILLAGE) settlementMeshes.villageGround else settlementMeshes.cityGround
        drawMesh(groundMesh, 0f, 0f, 0f)

        for (p in layout.props) {
            val mesh = when (p.kind) {
                BuildingKind.COTTAGE_A -> settlementMeshes.cottageA
                BuildingKind.COTTAGE_B -> settlementMeshes.cottageB
                BuildingKind.INN -> settlementMeshes.innBuilding
                BuildingKind.FORGE -> settlementMeshes.blacksmithForge
                BuildingKind.MARKET_STALL -> settlementMeshes.marketStall
                BuildingKind.WELL -> settlementMeshes.stoneWell
                BuildingKind.CITY_KEEP -> settlementMeshes.cityKeep
                BuildingKind.WALL_SEGMENT -> settlementMeshes.cityWallSegment
                BuildingKind.WATCHTOWER -> settlementMeshes.cityWatchtower
                BuildingKind.GATEHOUSE -> settlementMeshes.cityGatehouse
                BuildingKind.FOUNTAIN -> settlementMeshes.cityFountain
                BuildingKind.LANTERN -> settlementMeshes.streetLantern
                BuildingKind.FENCE -> settlementMeshes.woodenFence
                BuildingKind.FLOWER_BED -> settlementMeshes.flowerBed
                BuildingKind.CRATE_BARREL -> settlementMeshes.crateBarrelCluster
                BuildingKind.PINE_TREE -> settlementMeshes.pineTreeTown
            }
            if (p.kind == BuildingKind.LANTERN) {
                GLES30.glUniform1f(litShader.uEmissive, 0.25f)
            }
            drawMesh(mesh, p.pos.x, p.pos.y, p.pos.z, p.yawDeg, p.scale)
            if (p.kind == BuildingKind.LANTERN) {
                GLES30.glUniform1f(litShader.uEmissive, 0f)
            }
        }

        // Southern arched exit gate back to the World Map
        drawMesh(worldCavernMeshes.exitArchFrame, layout.exitPos.x, 0f, layout.exitPos.z, 0f, 0.92f)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glUniform1f(litShader.uEmissive, 0.55f)
        GLES30.glUniform3f(litShader.uTint, 1.0f, 0.88f, 0.58f)
        drawMesh(worldCavernMeshes.worldBeaconRing, layout.exitPos.x, 0.05f, layout.exitPos.z, globalTime * 28f, 0.95f)
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        GLES30.glDisable(GLES30.GL_BLEND)

        // Glowing doorway portals marking every enterable house, inn, forge, arcane shop & castle hall
        val doors = InteriorData.doorsFor(layout.zone)
        if (doors.isNotEmpty()) {
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            for (door in doors) {
                val dr = ((door.accentHex shr 16) and 0xFF) / 255f
                val dg = ((door.accentHex shr 8) and 0xFF) / 255f
                val db = (door.accentHex and 0xFF) / 255f
                val pulse = 0.92f + 0.12f * sin(globalTime * 3.4f + door.doorPos.x)
                GLES30.glUniform1f(litShader.uEmissive, 0.72f)
                GLES30.glUniform3f(litShader.uTint, dr, dg, db)
                drawMesh(interiorMeshes.doorPortalRing, door.doorPos.x, 0.04f, door.doorPos.z, globalTime * 32f, 0.92f * pulse)
            }
            GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
            GLES30.glUniform1f(litShader.uEmissive, 0f)
            GLES30.glDisable(GLES30.GL_BLEND)
        }

        // Walking & standing articulated NPCs
        for (npc in layout.npcs) {
            val st = settlementNpcStates[npc.id] ?: continue
            renderNpc(npc, st)
        }
    }

    private fun renderInterior(interior: InteriorLayout) {
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        drawMesh(interiorMeshes.shellFor(interior.theme), 0f, 0f, 0f)

        for (p in interior.props) {
            val mesh = interiorMeshes.props[p.kind] ?: continue
            val isGlowing = p.kind == InteriorPropKind.BRAZIER ||
                p.kind == InteriorPropKind.FIREPLACE ||
                p.kind == InteriorPropKind.FORGE_FURNACE ||
                p.kind == InteriorPropKind.CHANDELIER ||
                p.kind == InteriorPropKind.POTION_TABLE
            if (isGlowing) {
                GLES30.glUniform1f(litShader.uEmissive, 0.24f)
            }
            drawMesh(mesh, p.pos.x, p.pos.y, p.pos.z, p.yawDeg, p.scale)
            if (isGlowing) {
                GLES30.glUniform1f(litShader.uEmissive, 0f)
            }
        }

        // Glowing southern exit doorway ring back outside
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glUniform1f(litShader.uEmissive, 0.72f)
        GLES30.glUniform3f(litShader.uTint, 0.98f, 0.86f, 0.56f)
        drawMesh(interiorMeshes.doorPortalRing, interior.exitPos.x, 0.04f, interior.exitPos.z, -globalTime * 28f, 0.88f)
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        GLES30.glDisable(GLES30.GL_BLEND)

        // Articulated indoor shopkeepers, innkeepers, elders, guests & castle leaders
        for (npc in interior.npcs) {
            val st = settlementNpcStates[npc.id] ?: continue
            renderNpc(npc, st)
        }
    }

    private fun renderNpc(npc: SettlementNpcDef, st: NpcRuntimeState) {
        val tr = ((npc.tunicColorHex shr 16) and 0xFF) / 255f
        val tg = ((npc.tunicColorHex shr 8) and 0xFF) / 255f
        val tb = (npc.tunicColorHex and 0xFF) / 255f
        val hr = ((npc.hairColorHex shr 16) and 0xFF) / 255f
        val hg = ((npc.hairColorHex shr 8) and 0xFF) / 255f
        val hb = (npc.hairColorHex and 0xFF) / 255f
        val sr = ((npc.skinTone.hex shr 16) and 0xFF) / 255f
        val sg = ((npc.skinTone.hex shr 8) and 0xFF) / 255f
        val sb = (npc.skinTone.hex and 0xFF) / 255f

        val isTalking = (cutsceneMode == CutsceneMode.NPC_TALK && activeTalkNpcId == npc.id) || (activeServiceNpcId == npc.id)
        val isSeated = npc.defaultPosture == NpcPosture.SIT
        val posture = when {
            isSeated -> NpcPosture.SIT
            isTalking -> NpcPosture.TALK
            st.moveNorm > 0.08f -> NpcPosture.WALK
            else -> npc.defaultPosture
        }
        val phaseSeed = (npc.id.hashCode() and 0xFF) * 0.13f
        val basePose = NpcPoseAnimator.evalPose(
            posture = posture,
            timeSec = globalTime,
            walkPhase = st.walkPhase,
            moveNorm = st.moveNorm,
            propKind = npc.propKind,
            phaseSeed = phaseSeed,
        )
        // Seated NPCs talking stay firmly planted on their stool with natural upper-body hand/head gestures
        val pose = if (isSeated && isTalking) {
            val g1 = sin(globalTime * 2.9f + phaseSeed)
            val g2 = sin(globalTime * 2.2f + phaseSeed * 1.4f + 0.9f)
            val nod = sin(globalTime * 2.6f + phaseSeed * 0.7f)
            basePose.copy(
                headPitchDeg = nod * 4.5f,
                headYawDeg = 0f,
                spineYawDeg = 0f,
                leftShoulderPitchDeg = -30f - g1 * 14f,
                leftElbowPitchDeg = -58f - g2 * 16f,
                rightShoulderPitchDeg = if (npc.propKind != NpcPropKind.NONE) basePose.rightShoulderPitchDeg else -26f + g1 * 12f,
                rightElbowPitchDeg = if (npc.propKind != NpcPropKind.NONE) basePose.rightElbowPitchDeg else -52f + g1 * 14f,
            )
        } else {
            basePose
        }

        val s = npc.scale
        val hipX = NpcBuilder.hipXFor(npc.gender)
        val shoulderX = NpcBuilder.shoulderXFor(npc.bodyStyle)
        val bodyYawDeg = Math.toDegrees(st.yaw.toDouble()).toFloat()

        // Root transform anchored cleanly on ground (pelvisDropY keeps soles planted at y = 0.0f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, st.pos.x, pose.pelvisDropY * s, st.pos.z)
        Matrix.rotateM(modelMatrix, 0, bodyYawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, s, s, s)

        // Pelvis joint (HIP_Y = 0.78f)
        Matrix.translateM(pelvisMat, 0, modelMatrix, 0, 0f, NpcBuilder.HIP_Y, 0f)
        if (pose.pelvisYawDeg != 0f) Matrix.rotateM(pelvisMat, 0, pose.pelvisYawDeg, 0f, 1f, 0f)
        if (pose.pelvisPitchDeg != 0f) Matrix.rotateM(pelvisMat, 0, pose.pelvisPitchDeg, 1f, 0f, 0f)
        if (pose.pelvisRollDeg != 0f) Matrix.rotateM(pelvisMat, 0, pose.pelvisRollDeg, 0f, 0f, 1f)

        // 1. Hierarchical Legs: hip -> thigh -> knee -> shin -> ankle -> foot
        val (thighMesh, shinMesh, footMesh) = when {
            npc.bodyStyle == NpcBodyStyle.GUARD_ARMOR -> Triple(npcMeshes.thighGuard, npcMeshes.shinGuard, npcMeshes.footGuard)
            npc.gender == NpcGender.FEMALE -> Triple(npcMeshes.thighFemale, npcMeshes.shinFemale, npcMeshes.footFemale)
            else -> Triple(npcMeshes.thighMale, npcMeshes.shinMale, npcMeshes.footMale)
        }
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)

        fun drawLeg(sideX: Float, hipPitch: Float, hipRoll: Float, kneePitch: Float, anklePitch: Float) {
            Matrix.translateM(upperMat, 0, pelvisMat, 0, sideX, 0f, 0f)
            if (hipRoll != 0f) Matrix.rotateM(upperMat, 0, hipRoll, 0f, 0f, 1f)
            Matrix.rotateM(upperMat, 0, hipPitch, 1f, 0f, 0f)
            uploadLitMatrix(upperMat)
            thighMesh.draw()

            Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -NpcBuilder.THIGH_LEN, 0f)
            Matrix.rotateM(lowerMat, 0, kneePitch, 1f, 0f, 0f)
            uploadLitMatrix(lowerMat)
            shinMesh.draw()

            Matrix.translateM(tempMat, 0, lowerMat, 0, 0f, -NpcBuilder.SHIN_LEN, 0f)
            Matrix.rotateM(tempMat, 0, anklePitch, 1f, 0f, 0f)
            uploadLitMatrix(tempMat)
            footMesh.draw()
        }
        drawLeg(-hipX, pose.leftHipPitchDeg, pose.leftHipRollDeg, pose.leftKneePitchDeg, pose.leftAnklePitchDeg)
        drawLeg(hipX, pose.rightHipPitchDeg, pose.rightHipRollDeg, pose.rightKneePitchDeg, pose.rightAnklePitchDeg)

        // 2. Spine / Waist joint (SPINE_OFFSET_Y above pelvis)
        val hasLongSkirt = npc.bodyStyle == NpcBodyStyle.WOMAN_DRESS || npc.bodyStyle == NpcBodyStyle.ELDER_ROBE
        val torsoPitchScale = if (hasLongSkirt && posture == NpcPosture.SIT) 0.40f else 1.0f
        Matrix.translateM(chestMat, 0, pelvisMat, 0, 0f, NpcBuilder.SPINE_OFFSET_Y, 0f)
        val idleSpineYaw = if (isTalking) 0f else pose.spineYawDeg
        val totalSpineYaw = (idleSpineYaw + st.spineYawDeg).coerceIn(-22f, 22f)
        if (totalSpineYaw != 0f) Matrix.rotateM(chestMat, 0, totalSpineYaw, 0f, 1f, 0f)
        if (pose.spinePitchDeg != 0f) Matrix.rotateM(chestMat, 0, pose.spinePitchDeg * torsoPitchScale, 1f, 0f, 0f)
        if (pose.spineRollDeg != 0f) Matrix.rotateM(chestMat, 0, pose.spineRollDeg, 0f, 0f, 1f)

        val torsoMesh = npcMeshes.torsos[npc.bodyStyle] ?: npcMeshes.torsos.getValue(NpcBodyStyle.SCOUT_CLOAK)
        if (npc.bodyStyle == NpcBodyStyle.GUARD_ARMOR) {
            GLES30.glUniform3f(litShader.uTint, 0.72f + tr * 0.42f, 0.72f + tg * 0.42f, 0.72f + tb * 0.42f)
        } else {
            GLES30.glUniform3f(litShader.uTint, tr, tg, tb)
        }
        Matrix.translateM(tempMat, 0, chestMat, 0, 0f, -NpcBuilder.SPINE_OFFSET_Y, 0f)
        uploadLitMatrix(tempMat)
        torsoMesh.draw()

        // 3. Hierarchical Arms: shoulder -> upperArm -> elbow -> forearm -> wrist/hand -> prop
        val (upperArmMesh, forearmMesh) = when {
            npc.bodyStyle == NpcBodyStyle.GUARD_ARMOR -> Pair(npcMeshes.upperArmArmored, npcMeshes.forearmArmored)
            npc.gender == NpcGender.FEMALE -> Pair(npcMeshes.upperArmFemale, npcMeshes.forearmFemale)
            else -> Pair(npcMeshes.upperArmMale, npcMeshes.forearmMale)
        }
        val handMesh = if (npc.gender == NpcGender.FEMALE) npcMeshes.femaleHand else npcMeshes.maleHand
        val sleeveR = if (npc.bodyStyle == NpcBodyStyle.GUARD_ARMOR) 1f else tr
        val sleeveG = if (npc.bodyStyle == NpcBodyStyle.GUARD_ARMOR) 1f else tg
        val sleeveB = if (npc.bodyStyle == NpcBodyStyle.GUARD_ARMOR) 1f else tb

        fun drawArm(sideX: Float, shPitch: Float, shRoll: Float, elPitch: Float, drawProp: Boolean) {
            Matrix.translateM(upperMat, 0, chestMat, 0, sideX, NpcBuilder.SHOULDER_Y_FROM_SPINE, 0f)
            if (shRoll != 0f) Matrix.rotateM(upperMat, 0, shRoll, 0f, 0f, 1f)
            Matrix.rotateM(upperMat, 0, shPitch, 1f, 0f, 0f)
            GLES30.glUniform3f(litShader.uTint, sleeveR, sleeveG, sleeveB)
            uploadLitMatrix(upperMat)
            upperArmMesh.draw()

            Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -NpcBuilder.UPPER_ARM_LEN, 0f)
            Matrix.rotateM(lowerMat, 0, elPitch, 1f, 0f, 0f)
            uploadLitMatrix(lowerMat)
            forearmMesh.draw()

            Matrix.translateM(tempMat, 0, lowerMat, 0, 0f, -NpcBuilder.FOREARM_LEN, 0f)
            GLES30.glUniform3f(litShader.uTint, sr, sg, sb)
            uploadLitMatrix(tempMat)
            handMesh.draw()

            if (drawProp && npc.propKind != NpcPropKind.NONE) {
                val propMesh = npcMeshes.props[npc.propKind]
                if (propMesh != null) {
                    GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
                    if (npc.propKind == NpcPropKind.LANTERN) {
                        GLES30.glUniform1f(litShader.uEmissive, 0.58f + sin(globalTime * 6.2f) * 0.10f)
                    }
                    uploadLitMatrix(tempMat)
                    propMesh.draw()
                    if (npc.propKind == NpcPropKind.LANTERN) {
                        GLES30.glUniform1f(litShader.uEmissive, 0f)
                    }
                }
            }
        }
        drawArm(-shoulderX, pose.leftShoulderPitchDeg, pose.leftShoulderRollDeg, pose.leftElbowPitchDeg, drawProp = false)
        drawArm(shoulderX, pose.rightShoulderPitchDeg, pose.rightShoulderRollDeg, pose.rightElbowPitchDeg, drawProp = true)

        // 4. Articulated Neck & Head (locks naturally onto player without owl-neck twisting!)
        Matrix.translateM(headMat, 0, chestMat, 0, 0f, NpcBuilder.NECK_Y_FROM_SPINE, 0f)
        val idleHeadYaw = if (isTalking) 0f else pose.headYawDeg
        val totalHeadYaw = (idleHeadYaw + st.headYawDeg).coerceIn(-50f, 50f)
        val totalHeadPitch = (pose.headPitchDeg + st.headPitchDeg).coerceIn(-24f, 24f)
        if (totalHeadYaw != 0f) Matrix.rotateM(headMat, 0, totalHeadYaw, 0f, 1f, 0f)
        if (totalHeadPitch != 0f) Matrix.rotateM(headMat, 0, totalHeadPitch, 1f, 0f, 0f)
        if (pose.headRollDeg != 0f) Matrix.rotateM(headMat, 0, pose.headRollDeg, 0f, 0f, 1f)

        GLES30.glUniform3f(litShader.uTint, sr, sg, sb)
        uploadLitMatrix(headMat)
        npcMeshes.headSkin.draw()

        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        uploadLitMatrix(headMat)
        npcMeshes.headFace.draw()

        val hairMesh = npcMeshes.hairs[npc.hairStyle]
        if (hairMesh != null) {
            when (npc.hairStyle) {
                NpcHairStyle.SCHOLAR_HAT, NpcHairStyle.SCOUT_HOOD -> GLES30.glUniform3f(litShader.uTint, tr, tg, tb)
                else -> GLES30.glUniform3f(litShader.uTint, hr, hg, hb)
            }
            uploadLitMatrix(headMat)
            hairMesh.draw()
        }
        if (npc.hairStyle == NpcHairStyle.GUARD_HELM) {
            GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
            uploadLitMatrix(headMat)
            npcMeshes.helmSteel.draw()
        }
        if (npc.beardKind != NpcBeardKind.NONE) {
            GLES30.glUniform3f(litShader.uTint, hr, hg, hb)
            uploadLitMatrix(headMat)
            if (npc.beardKind == NpcBeardKind.LONG) npcMeshes.beardLong.draw() else npcMeshes.beardShort.draw()
        }

        // Subtle role indicator crystal floating above shop, inn & story NPCs
        if (npc.role != NpcRole.TALKER || npc.lines.isNotEmpty()) {
            when (npc.role) {
                NpcRole.SHOP_VILLAGE, NpcRole.SHOP_CITY_GEAR, NpcRole.SHOP_CITY_ARCANE ->
                    GLES30.glUniform3f(litShader.uTint, 1.0f, 0.78f, 0.28f)
                NpcRole.INN_VILLAGE, NpcRole.INN_CITY ->
                    GLES30.glUniform3f(litShader.uTint, 0.35f, 0.96f, 0.76f)
                else ->
                    GLES30.glUniform3f(litShader.uTint, 0.90f, 0.95f, 1.0f)
            }
            GLES30.glUniform1f(litShader.uEmissive, 0.80f + sin(globalTime * 3.5f) * 0.15f)
            drawMesh(
                settlementMeshes.runeSwitchCrystal,
                st.pos.x,
                (2.26f + pose.pelvisDropY + sin(globalTime * 3.0f + npc.id.hashCode() * 0.3f) * 0.10f) * s,
                st.pos.z,
                globalTime * 72f,
                0.34f,
            )
            GLES30.glUniform1f(litShader.uEmissive, 0f)
        }
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
    }

    private fun updateSettlementNpcs(layout: SettlementLayout, dt: Float) {
        updateNpcs(layout.npcs, dt)
    }

    private fun updateNpcs(npcs: List<SettlementNpcDef>, dt: Float) {
        val talkingToId = if (cutsceneMode == CutsceneMode.NPC_TALK) activeTalkNpcId else null
        val engagedNpcId = talkingToId ?: activeServiceNpcId
        for (npc in npcs) {
            val st = settlementNpcStates.getOrPut(npc.id) {
                NpcRuntimeState(pos = npc.startPos, yaw = Math.toRadians(npc.yawDeg.toDouble()).toFloat())
            }
            val dxHero = heroPos.x - st.pos.x
            val dzHero = heroPos.z - st.pos.z
            val distHero = hypot(dxHero.toDouble(), dzHero.toDouble()).toFloat()
            val isSeated = npc.defaultPosture == NpcPosture.SIT
            val isEngaged = npc.id == engagedNpcId

            // Keep seated NPCs locked strictly to their stool facing angle (never spin on stool!)
            if (isSeated) {
                val baseYaw = Math.toRadians(npc.yawDeg.toDouble()).toFloat()
                st.yaw = baseYaw
            } else if (isEngaged) {
                // Standing NPCs talking / serving in shop or inn rotate their full body squarely toward the hero
                st.moveNorm = damp(st.moveNorm, 0f, 10f, dt)
                if (distHero > 0.15f) {
                    st.yaw = lerpAngle(st.yaw, yawFromDir(dxHero, dzHero), 1f - exp(-10f * dt))
                }
            }

            // Anatomically constrained neck + upper-spine tracking toward the hero (zero owl-neck twisting!)
            if (distHero < 6.5f && distHero > 0.15f) {
                val desiredWorldYaw = yawFromDir(dxHero, dzHero)
                val rawRelDeg = Math.toDegrees(normalizeAngle(desiredWorldYaw - st.yaw).toDouble()).toFloat()
                val look = if (!isSeated && isEngaged) {
                    // Body already faces hero; use tiny residual correction only so eyes stay dead-on
                    NpcPoseAnimator.NaturalLookAngles(
                        spineYawDeg = 0f,
                        headYawDeg = rawRelDeg.coerceIn(-28f, 28f),
                    )
                } else {
                    NpcPoseAnimator.computeNaturalLookAngles(rawRelDeg, isSeated = isSeated)
                }
                val pitchLook = if (isSeated && !isEngaged && kotlin.math.abs(rawRelDeg) <= 105f) -10f else 0f
                val trackRate = if (isEngaged) 10.0f else 6.5f
                st.spineYawDeg = damp(st.spineYawDeg, look.spineYawDeg, trackRate, dt)
                st.headYawDeg = damp(st.headYawDeg, look.headYawDeg, trackRate, dt)
                st.headPitchDeg = damp(st.headPitchDeg, pitchLook, 5.5f, dt)
            } else {
                st.spineYawDeg = damp(st.spineYawDeg, 0f, 4.5f, dt)
                st.headYawDeg = damp(st.headYawDeg, 0f, 4.5f, dt)
                st.headPitchDeg = damp(st.headPitchDeg, 0f, 4.5f, dt)
            }

            if (isEngaged) {
                st.moveNorm = damp(st.moveNorm, 0f, 10f, dt)
                continue
            }

            if (npc.patrolWaypoints.size < 2) {
                st.moveNorm = damp(st.moveNorm, 0f, 8f, dt)
                continue
            }
            if (st.waitTimer > 0f) {
                st.waitTimer -= dt
                st.moveNorm = damp(st.moveNorm, 0f, 8f, dt)
                continue
            }
            val target = npc.patrolWaypoints[st.wpIndex % npc.patrolWaypoints.size]
            val dx = target.x - st.pos.x
            val dz = target.z - st.pos.z
            val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat()
            if (dist < 0.35f) {
                st.wpIndex = (st.wpIndex + 1) % npc.patrolWaypoints.size
                st.waitTimer = 1.4f + ((npc.id.hashCode() and 7) * 0.25f)
                st.moveNorm = 0f
            } else {
                val nx = dx / dist
                val nz = dz / dist
                val spd = npc.patrolSpeed
                st.pos = Vec3(st.pos.x + nx * spd * dt, 0f, st.pos.z + nz * spd * dt)
                st.yaw = lerpAngle(st.yaw, yawFromDir(nx, nz), 1f - exp(-7.5f * dt))
                st.moveNorm = damp(st.moveNorm, 1f, 8f, dt)
                st.walkPhase += dt * (4.6f + spd * 1.4f)
            }
        }
    }

    private fun spawnCavernChestReward(ch: CavernMap.CavernChestDef) {
        val rad = Math.toRadians(ch.yawDeg.toDouble()).toFloat()
        val fwdX = sin(rad)
        val fwdZ = cos(rad)
        when (ch.rewardKind) {
            CavernMap.ChestRewardKind.EQUIP -> {
                spawnChestDrop(WorldZone.CAVERN, ch.pos, ch.yawDeg, ch.rewardId, ch.label)
            }
            CavernMap.ChestRewardKind.GOLD -> {
                val start = Vec3(ch.pos.x + fwdX * 0.44f, 0.92f, ch.pos.z + fwdZ * 0.44f)
                groundDrops.add(
                    GroundDropEntity(
                        id = nextDropId++,
                        zone = WorldZone.CAVERN,
                        kind = DropKind.COIN,
                        itemId = null,
                        coinsAmount = ch.amount,
                        label = ch.label,
                        pos = start,
                        vel = Vec3(fwdX * 3.1f, 5.8f, fwdZ * 3.1f),
                        targetGroundY = 0f,
                    ),
                )
            }
            CavernMap.ChestRewardKind.ELIXIR, CavernMap.ChestRewardKind.ETHER -> {
                val isElixir = ch.rewardKind == CavernMap.ChestRewardKind.ELIXIR
                val count = ch.amount.coerceAtLeast(1)
                for (i in 0 until count) {
                    val spread = if (count == 1) 0f else (i - (count - 1) * 0.5f) * 0.9f
                    val perpX = fwdZ
                    val perpZ = -fwdX
                    val start = Vec3(ch.pos.x + fwdX * 0.42f, 0.92f, ch.pos.z + fwdZ * 0.42f)
                    groundDrops.add(
                        GroundDropEntity(
                            id = nextDropId++,
                            zone = WorldZone.CAVERN,
                            kind = if (isElixir) DropKind.POTION else DropKind.ETHER,
                            itemId = if (isElixir) RpgCatalog.CONSUMABLE_ELIXIR_ID else RpgCatalog.CONSUMABLE_ETHER_ID,
                            label = if (isElixir) "Elixir da Floresta" else "Éter de Mana",
                            pos = start,
                            vel = Vec3(fwdX * 3.0f + perpX * spread, 5.7f + (i % 2) * 0.5f, fwdZ * 3.0f + perpZ * spread),
                            targetGroundY = 0f,
                        ),
                    )
                }
            }
        }
    }

    private fun handleAdvanceDialogue() {
        if (cutsceneMode != CutsceneMode.NPC_TALK) return
        if (dialogueQueueIdx + 1 < dialogueQueue.size) {
            dialogueQueueIdx++
            val next = dialogueQueue[dialogueQueueIdx]
            dialogueSpeaker = next.speaker
            dialogueText = next.text
            dialogueSubtle = false
            audioEngine?.playUiSelect()
            emitHudSnapshot()
        } else {
            dialogueQueue = emptyList()
            dialogueQueueIdx = 0
            dialogueSpeaker = ""
            dialogueText = ""
            activeTalkNpcId = null
            cutsceneMode = CutsceneMode.NONE
            phase = GamePhase.EXPLORE
            input.clearTransient()
            emitHudSnapshot()
        }
    }

    private fun handleShopBuy(offerId: String) {
        val current = activeShopState ?: return
        val offer = current.offers.firstOrNull { it.id == offerId } ?: return
        if (stats.coins < offer.price) {
            activeShopState = current.copy(statusMessage = "Ouro insuficiente (${offer.price} necessários).")
            emitHudSnapshot()
            return
        }
        when (offer.kind) {
            ShopOfferKind.EQUIPMENT -> {
                if (offer.id in stats.ownedEquipmentIds) {
                    activeShopState = current.copy(statusMessage = "Você já possui ${offer.name}.")
                } else {
                    stats = stats.copy(
                        coins = stats.coins - offer.price,
                        ownedEquipmentIds = stats.ownedEquipmentIds + offer.id,
                    )
                    saveCurrentGame()
                    activeShopState = current.copy(statusMessage = "Comprado: ${offer.name}!")
                    audioEngine?.playSaveCrystal()
                }
            }
            ShopOfferKind.ELIXIR -> {
                stats = stats.copy(coins = stats.coins - offer.price, potions = stats.potions + 1)
                activeShopState = current.copy(statusMessage = "Comprado: +1 Elixir da Floresta!")
                audioEngine?.playSaveCrystal()
            }
            ShopOfferKind.ETHER -> {
                stats = stats.copy(coins = stats.coins - offer.price, ethers = stats.ethers + 1)
                activeShopState = current.copy(statusMessage = "Comprado: +1 Éter de Mana!")
                audioEngine?.playSaveCrystal()
            }
        }
        emitHudSnapshot()
    }

    private fun handleShopSellEquip(equipId: String) {
        val current = activeShopState ?: return
        val eq = RpgCatalog.equipById(equipId) ?: return
        if (equipId !in stats.ownedEquipmentIds) return
        if (stats.equippedIdFor(eq.slot) == equipId) {
            activeShopState = current.copy(statusMessage = "Desequipe ${eq.name} antes de vender.")
            emitHudSnapshot()
            return
        }
        stats = stats.copy(
            coins = stats.coins + eq.sellPrice,
            ownedEquipmentIds = stats.ownedEquipmentIds - equipId,
        )
        activeShopState = current.copy(statusMessage = "Vendido: ${eq.name} (+${eq.sellPrice} ouro).")
        audioEngine?.playUiSelect()
        emitHudSnapshot()
    }

    private fun handleShopSellDrop(dropId: String) {
        val current = activeShopState ?: return
        val count = stats.drops[dropId] ?: 0
        if (count <= 0) return
        val meta = RpgCatalog.dropsMeta[dropId]
        if (meta?.isKeyItem == true) {
            activeShopState = current.copy(statusMessage = "Itens-chave não podem ser vendidos.")
            emitHudSnapshot()
            return
        }
        val gain = RpgCatalog.dropSellPrice(dropId)
        val updated = stats.drops.toMutableMap().apply {
            if (count <= 1) remove(dropId) else this[dropId] = count - 1
        }
        stats = stats.copy(coins = stats.coins + gain, drops = updated)
        val name = meta?.name ?: dropId
        activeShopState = current.copy(statusMessage = "Vendido: $name (+$gain ouro).")
        audioEngine?.playUiSelect()
        emitHudSnapshot()
    }

    private fun handleConfirmInnRest() {
        val inn = activeInnState ?: return
        if (stats.coins < inn.costCoins) {
            activeInnState = inn.copy(statusMessage = "Ouro insuficiente (${inn.costCoins} necessários).")
            emitHudSnapshot()
            return
        }
        stats = stats.copy(
            coins = stats.coins - inn.costCoins,
            hp = stats.maxHp,
            fury = stats.maxFury,
            mp = stats.maxMp,
        )
        if (linaJoined) {
            linaHp = linaMaxHp
            linaSp = linaMaxSp
            linaMp = linaMaxMp
        }
        if (rafahJoined) {
            rafahHp = rafahMaxHp
            rafahSp = rafahMaxSp
            rafahMp = rafahMaxMp
        }
        saveCurrentGame()
        activeInnState = null
        saveBannerText = "Descanso completo na ${inn.innName}! PV, SP e MP restaurados."
        saveBannerTimer = 4.2f
        spawnBurst(heroPos + Vec3(0f, 1.3f, 0f), 26, 0.36f, 0.96f, 0.78f)
        audioEngine?.playSaveCrystal()
        emitHudSnapshot()
    }

    private fun renderCavernBattleArena() {
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        drawMesh(worldCavernMeshes.cavernBattleFloor, 0f, 0f, 0f)
        val twoPi = (2.0 * PI).toFloat()
        for (i in 0 until 16) {
            val ang = (i.toFloat() / 16f) * twoPi
            val r = 20.4f + hashFloat(i * 19 + 5) * 2.8f
            val mesh = if (i % 2 == 0) worldCavernMeshes.cavernWallClusterA else worldCavernMeshes.cavernWallClusterB
            drawMesh(mesh, sin(ang) * r, 0f, cos(ang) * r, i * 47f, 1.25f)
        }
        when (currentCavernFloor) {
            2 -> GLES30.glUniform3f(litShader.uTint, 1.18f, 0.65f, 1.42f) // Amethyst abyss glow
            3 -> GLES30.glUniform3f(litShader.uTint, 1.38f, 0.98f, 0.55f) // Golden abyssal glow
            else -> GLES30.glUniform3f(litShader.uTint, 0.85f, 1.12f, 1.25f) // Damp aqua glow
        }
        GLES30.glUniform1f(litShader.uEmissive, 0.68f)
        for (i in 0 until 10) {
            val ang = (i.toFloat() / 10f) * twoPi + 0.18f
            val r = 15.8f + hashFloat(i * 13 + 3) * 2.2f
            drawMesh(worldCavernMeshes.cavernCrystalCluster, sin(ang) * r, 0f, cos(ang) * r, i * 53f, 1.25f)
        }
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
    }

    private fun renderWoodDebris() {
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0.08f)
        for (d in woodDebris) {
            val a = (d.life / d.maxLife).coerceIn(0f, 1f)
            val s = d.scale * (0.35f + a * 0.75f)
            GLES30.glUniform3f(litShader.uTint, d.tintR, d.tintG, d.tintB)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, d.pos.x, d.pos.y, d.pos.z)
            Matrix.rotateM(modelMatrix, 0, d.rotY, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, d.rotX, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, s, s, s)
            uploadLitMatrix(modelMatrix)
            dryadMeshes.woodShard.draw()
        }
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
    }

    /**
     * Dedicated wide-open Grandia 2 HD-style circular forest clearing battle arena:
     * distant cliffs, pines, waystones & shrubs sit outside the max camera ring (~14.5m)
     * so NO structure can ever block the camera or hide combatants during battle!
     */
    private fun renderBattleArena() {
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        drawMesh(envMeshes.battleArenaFloor, 0f, 0f, 0f)

        val twoPi = (2.0 * PI).toFloat()
        // Outer scenic cliff ring (r = 21.2m..23.5m — far outside camera!)
        for (i in 0 until 18) {
            val ang = (i.toFloat() / 18f) * twoPi
            val r = 21.2f + hashFloat(i * 19 + 3) * 2.4f
            val x = sin(ang) * r
            val z = cos(ang) * r
            val mesh = if (i % 2 == 0) envMeshes.wallRockA else envMeshes.wallRockB
            drawMesh(mesh, x, 0.7f, z, Math.toDegrees(ang.toDouble()).toFloat() + i * 23f, 1.35f)
        }
        // Outer scenic pine forest ring (r = 18.2m..24.0m)
        for (i in 0 until 24) {
            val ang = (i.toFloat() / 24f) * twoPi + 0.13f
            val r = 18.4f + hashFloat(i * 37 + 11) * 4.8f
            val x = sin(ang) * r
            val z = cos(ang) * r
            val mesh = when (i % 5) {
                0 -> envMeshes.deadTree
                1, 3 -> envMeshes.pineTreeA
                else -> envMeshes.pineTreeB
            }
            val sc = 1.05f + hashFloat(i * 29 + 5) * 0.45f
            drawMesh(mesh, x, 2.75f, z, Math.toDegrees(ang.toDouble()).toFloat(), sc)
        }
        // 4 diagonal glowing waystone monoliths framing the clearing dramatically
        for (i in 0 until 4) {
            val ang = i * (PI.toFloat() * 0.5f) + (PI.toFloat() * 0.25f)
            drawMesh(envMeshes.waystone, sin(ang) * 15.8f, 0.25f, cos(ang) * 15.8f, Math.toDegrees(ang.toDouble()).toFloat(), 1.15f)
        }
        // Low peripheral shrubs & mushrooms outside the playable radius (never block camera sightlines!)
        for (i in 0 until 16) {
            val ang = (i.toFloat() / 16f) * twoPi + 0.09f
            val r = 12.2f + hashFloat(i * 41 + 9) * 3.8f
            val x = sin(ang) * r
            val z = cos(ang) * r
            val mesh = if (i % 3 == 0) envMeshes.mushrooms else envMeshes.shrub
            drawMesh(mesh, x, 0.12f, z, i * 47f, 0.95f + hashFloat(i * 17) * 0.35f)
        }
    }

    private fun renderLandmarksAndOldMan() {
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)

        // Bottom forest entrance stone arch
        drawMesh(envMeshes.entranceArch, labyrinth.entranceArchPos.x, labyrinth.entranceArchPos.y, labyrinth.entranceArchPos.z)

        // Exit wooden door frame flush against northern cliff clearing
        val door = labyrinth.exitDoorPos
        drawMesh(envMeshes.exitDoorFrame, door.x, door.y, door.z)

        // Hinged wooden door leaf pivoted at left hinge (x = -0.95) swinging OUTWARD (-angle) when pulled!
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, door.x - 0.95f, door.y, door.z + 0.08f)
        Matrix.rotateM(modelMatrix, 0, -doorOpenAngleDeg, 0f, 1f, 0f)
        uploadLitMatrix(modelMatrix)
        envMeshes.exitDoorLeaf.draw()

        // Mysterious Hooded Old Man standing before the door (or silently hobbling away into the mist)
        if (oldManState != OldManState.GONE && oldManFade > 0.04f) {
            val isWalking = oldManState == OldManState.WALKING_AWAY || oldManState == OldManState.WHISPERING_LINE1
            val hBob = if (isWalking) abs(sin(oldManWalkPhase)) * 0.055f else sin(globalTime * 1.4f) * 0.015f
            val hSway = if (isWalking) sin(oldManWalkPhase) * 4.5f else sin(globalTime * 0.9f) * 1.2f
            val lSwing = if (isWalking) sin(oldManWalkPhase) * 16f else sin(globalTime * 1.1f) * 3f
            val rSwing = if (isWalking) -sin(oldManWalkPhase) * 12f else sin(globalTime * 1.2f) * 2.5f
            val oYawDeg = Math.toDegrees(oldManYaw.toDouble()).toFloat()

            // Blend gently toward fog as he disappears into the trees
            val tint = oldManFade.coerceIn(0.1f, 1f)
            GLES30.glUniform3f(litShader.uTint, lerp(fogR * 3.5f, 1f, tint), lerp(fogG * 3.5f, 1f, tint), lerp(fogB * 3.5f, 1f, tint))
            GLES30.glUniform1f(litShader.uFlash, 0f)
            GLES30.glUniform1f(litShader.uEmissive, 0f)

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, oldManPos.x, oldManPos.y + hBob, oldManPos.z)
            Matrix.rotateM(modelMatrix, 0, oYawDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, hSway, 0f, 0f, 1f)
            uploadLitMatrix(modelMatrix)
            oldManMeshes.body.draw()

            val isTalkingOldMan = (cutsceneMode == CutsceneMode.NPC_TALK && activeTalkNpcId == null)
            val dxHero = heroPos.x - oldManPos.x
            val dzHero = heroPos.z - oldManPos.z
            val heroDist = hypot(dxHero.toDouble(), dzHero.toDouble()).toFloat()
            val headYawTrack = if (heroDist < 7.0f && !isWalking) {
                val rawDeg = Math.toDegrees(normalizeAngle(yawFromDir(dxHero, dzHero) - oldManYaw).toDouble()).toFloat()
                if (isTalkingOldMan) 0f else NpcPoseAnimator.computeNaturalLookAngles(rawDeg, isSeated = false).headYawDeg
            } else {
                sin(globalTime * 0.7f) * 5f
            }
            val headPitchNod = when {
                oldManState == OldManState.GIVING_KEY -> 10f
                isTalkingOldMan -> 6f + sin(globalTime * 2.8f) * 5.5f
                else -> 8f + sin(globalTime * 0.8f) * 2.2f
            }

            drawChildXY(oldManMeshes.head, 0f, 1.38f, 0.13f, headPitchNod, headYawTrack)

            // Left articulated arm (shoulder -> elbow -> forearm/hand)
            val lShPitch = lSwing - (if (oldManState == OldManState.GIVING_KEY) 36f else if (isTalkingOldMan) 18f else 6f)
            val lElPitch = if (oldManState == OldManState.GIVING_KEY) -18f else if (isTalkingOldMan) -54f - sin(globalTime * 2.6f) * 16f else -24f
            Matrix.translateM(upperMat, 0, modelMatrix, 0, -0.30f, 1.24f, 0.08f)
            Matrix.rotateM(upperMat, 0, lShPitch, 1f, 0f, 0f)
            uploadLitMatrix(upperMat)
            oldManMeshes.leftUpperArm.draw()
            Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -0.24f, 0f)
            Matrix.rotateM(lowerMat, 0, lElPitch, 1f, 0f, 0f)
            uploadLitMatrix(lowerMat)
            oldManMeshes.leftForearm.draw()

            // Right articulated arm gripping lantern staff upright via bent elbow
            val rShPitch = 18f + rSwing
            val rElPitch = -30f - (if (isTalkingOldMan) sin(globalTime * 1.9f) * 6f else 0f)
            Matrix.translateM(upperMat, 0, modelMatrix, 0, 0.30f, 1.24f, 0.08f)
            Matrix.rotateM(upperMat, 0, rShPitch, 1f, 0f, 0f)
            uploadLitMatrix(upperMat)
            oldManMeshes.rightUpperArm.draw()
            Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -0.24f, 0f)
            Matrix.rotateM(lowerMat, 0, rElPitch, 1f, 0f, 0f)
            uploadLitMatrix(lowerMat)
            oldManMeshes.rightForearmWithStaff.draw()

            GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        }
    }

    private fun renderLabyrinth() {
        for (cz in 0 until labyrinth.rows) {
            for (cx in 0 until labyrinth.cols) {
                val center = labyrinth.cellCenter(cx, cz)
                val dx = center.x - camPos.x; val dz = center.z - camPos.z
                if (dx * dx + dz * dz > 38f * 38f) continue
                if (labyrinth.isWall(cx, cz)) {
                    drawMesh(if ((cx + cz) % 2 == 0) envMeshes.wallRockA else envMeshes.wallRockB, center.x, 0f, center.z, ((cx * 37 + cz * 71) % 4) * 90f)
                } else {
                    drawMesh(envMeshes.groundTile, center.x, 0f, center.z, ((cx * 17 + cz * 29) % 4) * 90f)
                }
            }
        }
        for (prop in labyrinth.props) {
            val dx = prop.x - camPos.x; val dz = prop.z - camPos.z
            if (dx * dx + dz * dz > 38f * 38f) continue
            val mesh = when (prop.kind) {
                PropKind.PINE_A -> envMeshes.pineTreeA; PropKind.PINE_B -> envMeshes.pineTreeB
                PropKind.DEAD_TREE -> envMeshes.deadTree; PropKind.SHRUB -> envMeshes.shrub
                PropKind.MUSHROOM -> envMeshes.mushrooms; PropKind.WAYSTONE -> envMeshes.waystone
            }
            val yOff = if (prop.kind == PropKind.PINE_A || prop.kind == PropKind.PINE_B || prop.kind == PropKind.DEAD_TREE) 2.15f else 0f
            drawMesh(mesh, prop.x, yOff, prop.z, Math.toDegrees(prop.yaw.toDouble()).toFloat(), prop.scale)
        }
    }

    /**
     * Smoothly damped articulated Berserker rig driven by HeroPoseAnimator:
     * - Grounded wide combat stance, waist/chest torque, real breathing expansion,
     *   flowing 5-segment cape, back-sheathed greatsword, and animated wrist follow-through!
     */
    /**
     * Hero-grade biomechanical hierarchical rig for Lina:
     * - Exact OpenGL handedness matching HeroBuilder (+Z forward, +Y up, RIGHT = -X, LEFT = +X!)
     * - Pelvis grounded at y = 0.86 -> sneaker soles kiss y = 0.00 flush!
     * - Unlocked bent knees, calf contour, athletic hip stance, real torso breathing & spine twist!
     * - Independent pleated skirt mesh with motion lag & flare!
     * - Split Giant Scissor Blade snapping OPEN & SHUT around the panda medallion, magically
     *   materializing ONLY during combat (vanished completely while walking/exploring!).
     */
    private fun renderArticulatedLina() {
        if (!::linaMeshes.isInitialized) return
        val inBattle = inBattlePhase() || cutsceneMode == CutsceneMode.LINA_RESCUE
        val isVictoryOut = inBattlePhase() && battleFlow == BattleFlowState.OUTCOME_WIN
        if (isVictoryOut && linaWeaponSummon > 0f) {
            linaWeaponSummon = (linaWeaponSummon - 0.025f).coerceAtLeast(0f)
        }
        val (dodgeAlpha, dodgeGhost) = ultraInstinctDodgeVisual(linaDodgeTimer)
        val isGhosting = dodgeAlpha < 0.99f
        if (isGhosting) {
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            GLES30.glDepthMask(false)
        }
        val yawDeg = Math.toDegrees(linaYaw.toDouble()).toFloat() + linaSpinYDeg
        val runAmp = linaMoveSpeedNorm.coerceIn(0f, 1f)
        val breath = sin(globalTime * 2.8f + 1.1f) * 0.5f + 0.5f
        val armed = linaWeaponSummon > 0.05f
        val summonLift = if (linaWeaponSummon in 0.02f..0.98f) sin(linaWeaponSummon * PI.toFloat()) else 0f

        val sPhase = sin(linaWalkPhase)
        val cPhase = cos(linaWalkPhase)
        val isCombatIdle = inBattle && runAmp < 0.15f && !linaAttackActive && linaHp > 0
        val isGuarding = linaActiveMove == LinaAnimMove.GUARD
        val isVictoryTwirl = isVictoryOut && linaActiveMove == LinaAnimMove.VICTORY_TWIRL
        val isKo = linaHp <= 0 && inBattle
        val slashT = linaSlashAnimT.coerceIn(0f, 1f)

        val slashArc = when {
            slashT <= 0.01f -> 0f
            slashT < 0.25f -> -lerp(0f, 1.2f, slashT / 0.25f)
            slashT < 0.55f -> lerp(-1.2f, 1.45f, (slashT - 0.25f) / 0.30f)
            slashT < 0.80f -> lerp(1.45f, -0.85f, (slashT - 0.55f) / 0.25f)
            else -> lerp(-0.85f, 0f, (slashT - 0.80f) / 0.20f)
        }
        val linaHurtNorm = if (linaHurtTimer > 0f) (linaHurtTimer / linaHurtMaxTimer.coerceAtLeast(0.20f)).coerceIn(0f, 1f) else 0f
        val linaHurtJitter = if (linaHurtNorm > 0f) sin(globalTime * 74f) * ((linaHurtNorm - 0.30f) / 0.70f).coerceIn(0f, 1f) else 0f
        val linaHurtSide = if (linaHurtSideSign >= 0f) 1f else -1f
        val recoil = maxOf(linaHitFlash * 22f, linaHurtNorm * 34f)
        val dodgeLeanDeg = dodgeGhost * 16f * linaDodgeLeanSign

        // Pelvis vertical drop, bounce, jump arc, spin, KO collapse & twist
        val baseDrop = when {
            isKo -> 0.52f
            linaHurtNorm > 0.05f -> 0.14f + linaHurtNorm * 0.06f
            isGuarding -> 0.12f
            linaAttackActive && slashT in 0.28f..0.72f -> 0.11f
            isCombatIdle -> 0.055f
            else -> 0.015f
        }
        val runBounce = abs(sPhase) * 0.072f * runAmp
        val breatheBob = breath * 0.014f * (1f - runAmp)
        val pelvisY = linaPos.y + linaDodgeOffset.y + linaJumpY + 0.86f - baseDrop + runBounce + breatheBob
        val pelvisRoll = sPhase * 5.8f * runAmp + dodgeLeanDeg + linaHurtNorm * 11f * linaHurtSide + linaHurtJitter * 4f
        val pelvisTwist = (-sPhase * 13f * runAmp) + slashArc * 24f + linaHurtNorm * (-18f * linaHurtSide) +
            (if (isVictoryTwirl) -12f else 0f) +
            (if (isCombatIdle && !isGuarding && !isVictoryTwirl) -14f else 0f)
        val worldScale = if (!inBattle && (worldZone == WorldZone.WORLD_MAP || worldZone == WorldZone.HIGHLAND_WORLD_MAP)) 0.72f else 1.0f

        GLES30.glUniform3f(
            litShader.uTint,
            lerp(1f + linaGuardGlow * 0.35f, 1.25f, dodgeGhost),
            lerp(1f + linaGuardGlow * 0.22f, 0.78f, dodgeGhost),
            lerp(1f + linaGuardGlow * 0.05f, 0.48f, dodgeGhost),
        )
        GLES30.glUniform1f(litShader.uFlash, linaHitFlash)
        GLES30.glUniform1f(litShader.uEmissive, 0.04f + summonLift * 0.18f + dodgeGhost * 0.65f + (if (linaAttackSkill != null) 0.16f else 0f))
        GLES30.glUniform1f(litShader.uAlpha, dodgeAlpha)

        // 1. PELVIS ROOT
        Matrix.setIdentityM(pelvisMat, 0)
        Matrix.translateM(pelvisMat, 0, linaPos.x + linaDodgeOffset.x, pelvisY, linaPos.z + linaDodgeOffset.z)
        if (worldScale != 1f) Matrix.scaleM(pelvisMat, 0, worldScale, worldScale, worldScale)
        Matrix.rotateM(pelvisMat, 0, yawDeg + pelvisTwist, 0f, 1f, 0f)
        if (linaFlipXDeg != 0f) Matrix.rotateM(pelvisMat, 0, linaFlipXDeg, 1f, 0f, 0f)
        if (isKo) Matrix.rotateM(pelvisMat, 0, -82f, 1f, 0f, 0f)
        Matrix.rotateM(pelvisMat, 0, pelvisRoll, 0f, 0f, 1f)
        Matrix.rotateM(pelvisMat, 0, -recoil * 0.45f, 1f, 0f, 0f)
        uploadLitMatrix(pelvisMat)
        linaMeshes.pelvis.draw()

        // 2a. Compute BIOMECHANICAL LEG ANGLES first so every skirt panel dynamically clears & reacts to thighs!
        val doubleKicking = linaDoubleKickExtend > 0.04f
        val rightKicking = !doubleKicking && linaKickLegExtend > 0.04f
        val leftSupportKick = !doubleKicking && linaKickLegExtend > 0.04f
        val isBackflippingTuck = linaFlipXDeg < -90f && linaJumpY > 0.35f && !doubleKicking

        val leftThighPitch = when {
            // Pelvis is already tilted -68° back during dropkick, so -24° thigh pitch makes total angle -92° (horizontal straight at chest!)
            doubleKicking -> -lerp(0f, 24f, linaDoubleKickExtend)
            isBackflippingTuck -> -76f
            leftSupportKick -> lerp(0f, 14f, linaKickLegExtend)
            linaJumpY > 0.25f -> -22f
            isGuarding -> -24f
            isCombatIdle -> -20f
            runAmp > 0.05f -> sPhase * 48f * runAmp - 8f * runAmp
            else -> -4f
        }
        val leftKneeBend = when {
            doubleKicking -> lerp(34f, 4f, linaDoubleKickExtend)
            isBackflippingTuck -> 108f
            leftSupportKick -> 18f
            linaJumpY > 0.25f -> 42f
            isGuarding -> 36f
            isCombatIdle -> 28f
            runAmp > 0.05f -> (14f + ((-cPhase).coerceAtLeast(0f) * 66f) + (-sPhase).coerceAtLeast(0f) * 14f) * runAmp + 6f * (1f - runAmp)
            else -> 9f
        }
        val leftThighRoll = when {
            doubleKicking -> 4.5f
            isCombatIdle || isGuarding -> 8.5f
            else -> 3.2f
        }

        val rightThighPitch = when {
            doubleKicking -> -lerp(0f, 24f, linaDoubleKickExtend)
            isBackflippingTuck -> -76f
            rightKicking -> -lerp(0f, 102f, linaKickLegExtend)
            linaJumpY > 0.25f -> 34f
            isGuarding -> 26f
            isCombatIdle -> 18f
            runAmp > 0.05f -> -sPhase * 48f * runAmp - 8f * runAmp
            else -> 4f
        }
        val rightKneeBend = when {
            doubleKicking -> lerp(34f, 4f, linaDoubleKickExtend)
            isBackflippingTuck -> 108f
            rightKicking -> lerp(28f, 4f, linaKickLegExtend)
            linaJumpY > 0.25f -> 54f
            isGuarding -> 36f
            isCombatIdle -> 24f
            runAmp > 0.05f -> (14f + (cPhase.coerceAtLeast(0f) * 66f) + sPhase.coerceAtLeast(0f) * 14f) * runAmp + 6f * (1f - runAmp)
            else -> 9f
        }
        val rightThighRoll = -(when {
            doubleKicking -> 4.5f
            isCombatIdle || isGuarding -> 8.5f
            else -> 3.2f
        })

        // 1b. INDEPENDENT 8-PANEL ARTICULATED PLEATED SKIRT (spring-damper cloth + leg push-out + hem whip!)
        val skirtDt = if (linaSkirtLastTime < 0f) 0.016f else (globalTime - linaSkirtLastTime).coerceIn(0.001f, 0.05f)
        linaSkirtLastTime = globalTime
        val totalSpinNow = yawDeg + linaSpinYDeg
        var dSpin = totalSpinNow - linaSkirtPrevSpinDeg
        if (dSpin > 180f) dSpin -= 360f
        if (dSpin < -180f) dSpin += 360f
        linaSkirtPrevSpinDeg = totalSpinNow
        val spinSpeed = (dSpin / skirtDt).coerceIn(-720f, 720f)
        linaSkirtSwirlDeg = damp(linaSkirtSwirlDeg, (-spinSpeed * 0.048f).coerceIn(-24f, 24f), 9.5f, skirtDt)

        val lSwingZ = -sin(Math.toRadians(leftThighPitch.toDouble())).toFloat()
        val rSwingZ = -sin(Math.toRadians(rightThighPitch.toDouble())).toFloat()
        val jumpBalloon = (linaJumpY * 26f).coerceIn(0f, 42f)
        val spinBalloon = (abs(spinSpeed) * 0.048f).coerceIn(0f, 26f)
        val panelUpperMat = FloatArray(16)
        val panelLowerMat = FloatArray(16)

        for (i in 0 until LinaBuilder.SKIRT_PANEL_COUNT) {
            val thetaDeg = i * (360f / LinaBuilder.SKIRT_PANEL_COUNT)
            val thetaRad = Math.toRadians(thetaDeg.toDouble())
            val dirX = sin(thetaRad).toFloat() // +X = LEFT, -X = RIGHT
            val dirZ = cos(thetaRad).toFloat() // +Z = FRONT, -Z = BACK

            // Directional push-out from each thigh so legs NEVER poke harshly through stiff fabric
            val leftProximity = (dirX.coerceAtLeast(0f) * 0.85f + 0.30f).coerceIn(0f, 1f)
            val rightProximity = ((-dirX).coerceAtLeast(0f) * 0.85f + 0.30f).coerceIn(0f, 1f)
            val lPush = if (lSwingZ >= 0f) {
                (dirZ.coerceAtLeast(0f) * lSwingZ * 62f + dirX.coerceAtLeast(0f) * leftThighRoll * 1.4f) * leftProximity
            } else {
                ((-dirZ).coerceAtLeast(0f) * (-lSwingZ) * 58f + dirX.coerceAtLeast(0f) * leftThighRoll * 1.4f) * leftProximity
            }
            val rPush = if (rSwingZ >= 0f) {
                (dirZ.coerceAtLeast(0f) * rSwingZ * 66f + (-dirX).coerceAtLeast(0f) * abs(rightThighRoll) * 1.4f) * rightProximity
            } else {
                ((-dirZ).coerceAtLeast(0f) * (-rSwingZ) * 58f + (-dirX).coerceAtLeast(0f) * abs(rightThighRoll) * 1.4f) * rightProximity
            }
            val kickLift = when {
                doubleKicking -> (dirZ.coerceAtLeast(0f) * 0.95f + (1f - abs(dirZ)) * 0.45f) * linaDoubleKickExtend * 52f
                rightKicking -> (dirZ.coerceAtLeast(0f) * 0.85f + (-dirX).coerceAtLeast(0f) * 0.55f) * linaKickLegExtend * 42f
                else -> 0f
            }

            // Running wind pushes front fabric slightly closer, sweeps sides & back upward and behind!
            val runWind = ((1f - dirZ * 0.72f) * runAmp * 16f) + (abs(sPhase) * 6.5f * runAmp * (0.5f + 0.5f * (1f - dirZ)))
            val waveRipple = sin(globalTime * (3.2f + runAmp * 8.5f) - i * 0.88f) * (2.6f + runAmp * 6.8f)
            val combatSlashFlare = abs(slashArc) * (10f + (1f - abs(dirZ)) * 8f)
            val legClearance = maxOf(10.5f, lPush + rPush + kickLift)
            val targetUpper = (legClearance + runWind + jumpBalloon + spinBalloon + combatSlashFlare + waveRipple)
                .coerceIn(if (isKo) 4f else 10.5f, 78f)

            // Damped spring integration for natural cloth weight & follow-through
            val uForce = (targetUpper - linaSkirtUpperAngle[i]) * 145f - linaSkirtUpperVel[i] * 14.5f
            linaSkirtUpperVel[i] += uForce * skirtDt
            linaSkirtUpperAngle[i] = (linaSkirtUpperAngle[i] + linaSkirtUpperVel[i] * skirtDt).coerceIn(legClearance * 0.86f, 84f)

            // Lower hem trails with phase-delayed wave & extra outward whip!
            val hemWave = sin(globalTime * (3.2f + runAmp * 8.5f) - i * 0.88f - 1.15f) * (3.8f + runAmp * 11.5f)
            val targetLower = (linaSkirtUpperAngle[i] * 0.34f + hemWave + (1f - dirZ) * runAmp * 9.5f + jumpBalloon * 0.25f)
                .coerceIn(-12f, 44f)
            val lForce = (targetLower - linaSkirtLowerAngle[i]) * 115f - linaSkirtLowerVel[i] * 11.5f
            linaSkirtLowerVel[i] += lForce * skirtDt
            linaSkirtLowerAngle[i] = (linaSkirtLowerAngle[i] + linaSkirtLowerVel[i] * skirtDt).coerceIn(-14f, 48f)

            val hx = dirX * LinaBuilder.SKIRT_BELT_RX
            val hz = dirZ * LinaBuilder.SKIRT_BELT_RZ
            Matrix.translateM(panelUpperMat, 0, pelvisMat, 0, hx, LinaBuilder.SKIRT_BELT_Y, hz)
            Matrix.rotateM(panelUpperMat, 0, thetaDeg + linaSkirtSwirlDeg * 0.45f, 0f, 1f, 0f)
            Matrix.rotateM(panelUpperMat, 0, -linaSkirtUpperAngle[i], 1f, 0f, 0f)
            Matrix.rotateM(panelUpperMat, 0, linaSkirtSwirlDeg * 0.65f + (-pelvisRoll * dirZ * 0.85f), 0f, 0f, 1f)
            uploadLitMatrix(panelUpperMat)
            linaMeshes.skirtUpperPanels[i].draw()

            Matrix.translateM(panelLowerMat, 0, panelUpperMat, 0, 0f, -LinaBuilder.SKIRT_UPPER_LEN, 0f)
            Matrix.rotateM(panelLowerMat, 0, -linaSkirtLowerAngle[i], 1f, 0f, 0f)
            Matrix.rotateM(panelLowerMat, 0, linaSkirtSwirlDeg * 0.45f + hemWave * 0.25f, 0f, 0f, 1f)
            uploadLitMatrix(panelLowerMat)
            linaMeshes.skirtLowerPanels[i].draw()
        }

        // 2b. BIOMECHANICAL LEGS (RIGHT = -X, LEFT = +X) — with high straight Capoeira "Bênção" kick!
        for (isRight in listOf(false, true)) {
            val side = if (isRight) -1f else 1f
            val thighPitch = if (isRight) rightThighPitch else leftThighPitch
            val kneeBend = if (isRight) rightKneeBend else leftKneeBend
            val thighRoll = if (isRight) rightThighRoll else leftThighRoll

            Matrix.translateM(upperMat, 0, pelvisMat, 0, side * 0.095f, -0.02f, 0f)
            Matrix.rotateM(upperMat, 0, thighPitch, 1f, 0f, 0f)
            Matrix.rotateM(upperMat, 0, -thighRoll, 0f, 0f, 1f)
            uploadLitMatrix(upperMat)
            if (isRight) linaMeshes.rightThigh.draw() else linaMeshes.leftThigh.draw()

            Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -0.39f, 0f)
            Matrix.rotateM(lowerMat, 0, kneeBend, 1f, 0f, 0f)
            uploadLitMatrix(lowerMat)
            if (isRight) linaMeshes.rightShin.draw() else linaMeshes.leftShin.draw()
        }

        // 3. CHEST — athletic forward sprint lean when running, violent whip on hit-stun!
        val chestLean = 24f * runAmp + (if (isGuarding) 14f else if (isCombatIdle) 6f else 2f) - recoil * 0.85f + linaHurtJitter * 6f + (if (slashT > 0.25f) 14f * sin(slashT * PI.toFloat()) else 0f) - linaKickLegExtend * 14f - linaDoubleKickExtend * 18f
        val chestTwist = (sPhase * 18f * runAmp) + slashArc * 36f + linaHurtNorm * (-26f * linaHurtSide) + (if (isCombatIdle && !isGuarding) 14f else 0f)
        Matrix.translateM(chestMat, 0, pelvisMat, 0, 0f, 0.06f + breath * 0.012f, 0f)
        Matrix.rotateM(chestMat, 0, chestTwist, 0f, 1f, 0f)
        Matrix.rotateM(chestMat, 0, chestLean, 1f, 0f, 0f)
        val bScaleXZ = 1f + breath * (if (inBattle) 0.042f else 0.024f)
        Matrix.scaleM(chestMat, 0, bScaleXZ, 1f + breath * 0.016f, bScaleXZ)
        uploadLitMatrix(chestMat)
        linaMeshes.chest.draw()

        // 4. HEAD
        Matrix.translateM(headMat, 0, chestMat, 0, 0f, 0.52f, 0f)
        Matrix.rotateM(headMat, 0, -chestTwist * 0.52f + linaHurtNorm * 28f * linaHurtSide, 0f, 1f, 0f)
        Matrix.rotateM(headMat, 0, -chestLean * 0.50f + breath * 2.2f + recoil * 0.65f, 1f, 0f, 0f)
        uploadLitMatrix(headMat)
        linaMeshes.head.draw()

        // 5. LEFT ARM (+X = Lina's true LEFT arm — also holds lower scissor half during dual-wield!)
        val isChannelingOrbit = linaScissorOrbitMode > 0
        val lShPitch = when {
            isVictoryTwirl -> -14f
            isGuarding -> -64f
            isChannelingOrbit -> -108f + sin(globalTime * 4.8f) * 10f
            linaDualWield && slashT > 0.01f -> -48f + linaLeftSlashSwing * 74f
            slashT > 0.01f -> -38f - slashArc * 34f
            runAmp > 0.05f -> -sPhase * 48f * runAmp - 8f
            isCombatIdle -> -26f - breath * 4f
            else -> -6f + sin(globalTime * 2.1f) * 3f
        }
        val lElbowBend = when {
            isVictoryTwirl -> 84f
            isGuarding -> 68f
            isChannelingOrbit -> 26f
            linaDualWield && slashT > 0.01f -> (34f - linaLeftSlashSwing * 22f).coerceIn(10f, 70f)
            runAmp > 0.05f -> 46f + (-sPhase).coerceAtLeast(0f) * 34f
            isCombatIdle -> 52f
            else -> 18f
        }
        Matrix.translateM(upperMat, 0, chestMat, 0, 0.21f, 0.435f, 0f)
        Matrix.rotateM(upperMat, 0, lShPitch, 1f, 0f, 0f)
        Matrix.rotateM(upperMat, 0, if (isVictoryTwirl) 30f else if (isGuarding) -18f else if (isCombatIdle || linaDualWield) 24f else 10f, 0f, 0f, 1f)
        uploadLitMatrix(upperMat)
        linaMeshes.leftUpperArm.draw()

        val lLowerMat = FloatArray(16)
        val holdingScissor = linaWeaponSummon > 0.03f &&
            !linaWeaponThrown &&
            linaScissorOrbitMode == 0 &&
            !(isVictoryTwirl && linaVictoryScissorTossY > 0.08f)
        Matrix.translateM(lLowerMat, 0, upperMat, 0, 0f, -0.27f, 0f)
        Matrix.rotateM(lLowerMat, 0, -lElbowBend, 1f, 0f, 0f)
        uploadLitMatrix(lLowerMat)
        if (holdingScissor && linaDualWield) linaMeshes.leftForearmWrist.draw() else linaMeshes.leftForearm.draw()

        // 6. RIGHT ARM (-X = Lina's true RIGHT arm — summons & wields Giant Scissor Blade!)
        val rShPitch = when {
            summonLift > 0.08f -> -72f - summonLift * 26f
            isChannelingOrbit -> -112f - sin(globalTime * 4.8f) * 8f
            isGuarding -> -76f
            isVictoryTwirl && linaVictoryKissProgress > 0.02f -> {
                // Smooth cute repeating kiss pose: bring hand gently to lips -> blow kiss outward -> relax softly!
                val kt = linaVictoryKissProgress.coerceIn(0f, 1f)
                when {
                    kt < 0.30f -> lerp(-74f, -120f, kt / 0.30f)
                    kt < 0.44f -> -120f
                    kt < 0.72f -> lerp(-120f, -82f, (kt - 0.44f) / 0.28f)
                    else -> lerp(-82f, -74f, (kt - 0.72f) / 0.28f)
                }
            }
            isVictoryTwirl -> -148f // Tossing scissor high into the air!
            linaDualWield && slashT > 0.01f -> -48f - linaLeftSlashSwing * 74f
            slashT > 0.01f -> -54f + slashArc * 76f
            runAmp > 0.05f -> sPhase * 46f * runAmp - 8f
            armed && isCombatIdle -> -20f - breath * 3f
            armed -> -32f - breath * 4f
            else -> -6f - sin(globalTime * 2.1f) * 3f
        }
        val rElbowBend = when {
            summonLift > 0.08f -> 26f
            isChannelingOrbit -> 24f
            isGuarding -> 56f
            isVictoryTwirl && linaVictoryKissProgress > 0.02f -> {
                val kt = linaVictoryKissProgress.coerceIn(0f, 1f)
                when {
                    kt < 0.30f -> lerp(34f, 114f, kt / 0.30f)
                    kt < 0.44f -> 114f
                    kt < 0.72f -> lerp(114f, 18f, (kt - 0.44f) / 0.28f)
                    else -> lerp(18f, 34f, (kt - 0.72f) / 0.28f)
                }
            }
            linaDualWield && slashT > 0.01f -> (34f + linaLeftSlashSwing * 22f).coerceIn(10f, 70f)
            slashT > 0.01f -> (30f - slashArc * 22f).coerceIn(8f, 68f)
            runAmp > 0.05f -> 46f + sPhase.coerceAtLeast(0f) * 34f
            armed && isCombatIdle -> 28f
            armed -> 38f
            else -> 18f
        }
        Matrix.translateM(upperMat, 0, chestMat, 0, -0.21f, 0.435f, 0f)
        Matrix.rotateM(upperMat, 0, rShPitch, 1f, 0f, 0f)
        Matrix.rotateM(upperMat, 0, if (isGuarding) 22f else if (armed) -22f - summonLift * 18f else -10f, 0f, 0f, 1f)
        uploadLitMatrix(upperMat)
        linaMeshes.rightUpperArm.draw()

        Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -0.27f, 0f)
        Matrix.rotateM(lowerMat, 0, -rElbowBend, 1f, 0f, 0f)
        uploadLitMatrix(lowerMat)
        if (holdingScissor) linaMeshes.rightForearmWrist.draw() else linaMeshes.rightForearm.draw()

        linaWeaponHandWorld = Vec3(lowerMat[12], lowerMat[13] - 0.18f, lowerMat[14])

        // 7. SPLIT ARTICULATED GIANT SHEAR BLADE — closed gloved fists firmly locked onto handle necks (zero floating weapon!)
        if (holdingScissor) {
            val matEase = linaWeaponSummon * linaWeaponSummon * (3f - 2f * linaWeaponSummon)
            val skillSizeBoost = if (linaAttackSkill != null) 1.15f else 1.0f
            val weaponScale = (0.08f + matEase * 0.90f) * skillSizeBoost
            val spinMaterialize = (1f - matEase) * 240f
            val weaponEmissive = when {
                linaWeaponSummon < 0.96f -> (1f - matEase) * 1.15f + 0.18f
                linaAttackSkill != null || linaDualWield -> 0.56f
                else -> 0.12f
            }
            val handEmissive = 0.04f + summonLift * 0.18f + dodgeGhost * 0.65f

            if (linaDualWield) {
                // Split shears: RIGHT fist locks onto upper handle neck, LEFT fist locks onto lower handle neck!
                Matrix.translateM(tempMat, 0, lowerMat, 0, 0.0f, -0.26f, 0.02f)
                Matrix.rotateM(tempMat, 0, -14f, 0f, 1f, 0f)
                Matrix.rotateM(tempMat, 0, 72f - linaLeftSlashSwing * 46f, 1f, 0f, 0f)
                Matrix.rotateM(tempMat, 0, -18f, 0f, 0f, 1f)
                GLES30.glUniform1f(litShader.uEmissive, handEmissive)
                GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
                uploadLitMatrix(tempMat)
                linaMeshes.rightGripHand.draw()
                Matrix.scaleM(tempMat, 0, weaponScale, weaponScale, weaponScale)
                Matrix.translateM(tempMat, 0, -0.10f, 0.38f, 0f)
                GLES30.glUniform1f(litShader.uEmissive, weaponEmissive)
                GLES30.glUniform3f(litShader.uTint, 1.38f, 1.08f, 0.56f)
                uploadLitMatrix(tempMat)
                linaMeshes.scissorUpper.draw()

                val leftBladeMat = FloatArray(16)
                Matrix.translateM(leftBladeMat, 0, lLowerMat, 0, 0.0f, -0.26f, 0.02f)
                Matrix.rotateM(leftBladeMat, 0, 14f, 0f, 1f, 0f)
                Matrix.rotateM(leftBladeMat, 0, 72f + linaLeftSlashSwing * 46f, 1f, 0f, 0f)
                Matrix.rotateM(leftBladeMat, 0, 18f, 0f, 0f, 1f)
                GLES30.glUniform1f(litShader.uEmissive, handEmissive)
                GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
                uploadLitMatrix(leftBladeMat)
                linaMeshes.leftGripHand.draw()
                Matrix.scaleM(leftBladeMat, 0, weaponScale, weaponScale, weaponScale)
                Matrix.translateM(leftBladeMat, 0, 0.10f, 0.38f, 0f)
                GLES30.glUniform1f(litShader.uEmissive, weaponEmissive)
                GLES30.glUniform3f(litShader.uTint, 1.38f, 1.08f, 0.56f)
                uploadLitMatrix(leftBladeMat)
                linaMeshes.scissorLower.draw()
            } else {
                // Unified giant shear gripped cleanly by its bronze handle bar inside Lina's closed right fist!
                val idleMode = isCombatIdle && !isGuarding && !isVictoryTwirl && linaWeaponSummon >= 0.96f
                Matrix.translateM(tempMat, 0, lowerMat, 0, 0.0f, -0.26f, 0.02f)
                Matrix.rotateM(tempMat, 0, (if (idleMode) -12f else -18f) + spinMaterialize + (if (isGuarding) 52f else 0f), 0f, 1f, 0f)
                Matrix.rotateM(tempMat, 0, if (idleMode) 68f + breath * 1.4f else 62f + slashArc * 44f, 1f, 0f, 0f)
                Matrix.rotateM(tempMat, 0, if (idleMode) -10f else -14f, 0f, 0f, 1f)
                GLES30.glUniform1f(litShader.uEmissive, handEmissive)
                GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
                uploadLitMatrix(tempMat)
                linaMeshes.rightGripHand.draw()

                Matrix.scaleM(tempMat, 0, weaponScale, weaponScale, weaponScale)
                Matrix.translateM(tempMat, 0, 0f, 0.42f, 0f)
                GLES30.glUniform1f(litShader.uEmissive, weaponEmissive)
                if (linaWeaponSummon < 0.96f || linaAttackSkill != null) {
                    GLES30.glUniform3f(litShader.uTint, 1.38f, 1.08f, 0.56f)
                }
                uploadLitMatrix(tempMat)
                linaMeshes.scissorPivot.draw()

                val snapDeg = if (idleMode) 24f else linaScissorSnapDeg
                val bladeMat = FloatArray(16)
                Matrix.rotateM(bladeMat, 0, tempMat, 0, snapDeg, 0f, 0f, 1f)
                uploadLitMatrix(bladeMat)
                linaMeshes.scissorUpper.draw()

                Matrix.rotateM(bladeMat, 0, tempMat, 0, -snapDeg, 0f, 0f, 1f)
                uploadLitMatrix(bladeMat)
                linaMeshes.scissorLower.draw()
            }
        }

        // 7b. RELEASED ORBITING GIANT SCISSOR (MP = smooth steady orbit, SP = pulsing/flickering energy channeling!)
        if (linaScissorOrbitMode > 0 && linaWeaponSummon > 0.05f) {
            val isSpPulse = linaScissorOrbitMode == 2
            val orbitRad = Math.toRadians(linaScissorOrbitAngleDeg.toDouble())
            val orbitR = 1.42f
            val ox = linaPos.x + sin(orbitRad).toFloat() * orbitR
            val oz = linaPos.z + cos(orbitRad).toFloat() * orbitR
            val oy = linaPos.y + linaJumpY + 1.18f + sin(globalTime * 3.1f) * 0.14f
            // SP mode flickers dramatically bright-and-dim ("acender e apagar") while channeling energy!
            val spFlicker = if (isSpPulse) (0.5f + 0.5f * sin(globalTime * 15f)) else 1.0f
            val em = if (isSpPulse) (0.08f + spFlicker * 1.42f) else 0.78f
            val tr = if (isSpPulse) (0.85f + spFlicker * 0.90f) else 0.78f
            val tg = if (isSpPulse) (0.62f + spFlicker * 0.80f) else 1.32f
            val tb = if (isSpPulse) (0.48f + spFlicker * 0.62f) else 1.55f
            GLES30.glUniform1f(litShader.uEmissive, em)
            GLES30.glUniform3f(litShader.uTint, tr, tg, tb)
            Matrix.setIdentityM(tempMat, 0)
            Matrix.translateM(tempMat, 0, ox, oy, oz)
            Matrix.rotateM(tempMat, 0, linaScissorOrbitAngleDeg + 90f, 0f, 1f, 0f)
            Matrix.rotateM(tempMat, 0, 72f, 1f, 0f, 0f)
            Matrix.rotateM(tempMat, 0, 14f * sin(globalTime * 2.4f), 0f, 0f, 1f)
            Matrix.scaleM(tempMat, 0, 1.08f, 1.08f, 1.08f)
            uploadLitMatrix(tempMat)
            linaMeshes.scissorPivot.draw()
            val oMat = FloatArray(16)
            Matrix.rotateM(oMat, 0, tempMat, 0, 22f, 0f, 0f, 1f)
            uploadLitMatrix(oMat)
            linaMeshes.scissorUpper.draw()
            Matrix.rotateM(oMat, 0, tempMat, 0, -22f, 0f, 0f, 1f)
            uploadLitMatrix(oMat)
            linaMeshes.scissorLower.draw()
        }

        // 8. THROWN SPINNING GIANT SCISSOR BOOMERANG (SP 1 — Bumerangue Áureo!)
        if (linaBoomerangActive) {
            GLES30.glUniform1f(litShader.uEmissive, 0.85f)
            GLES30.glUniform3f(litShader.uTint, 1.48f, 1.18f, 0.52f)
            Matrix.setIdentityM(tempMat, 0)
            Matrix.translateM(tempMat, 0, linaBoomerangPos.x, linaBoomerangPos.y, linaBoomerangPos.z)
            Matrix.rotateM(tempMat, 0, linaBoomerangSpinDeg, 0f, 1f, 0f)
            Matrix.rotateM(tempMat, 0, 90f, 1f, 0f, 0f)
            Matrix.scaleM(tempMat, 0, 1.22f, 1.22f, 1.22f)
            uploadLitMatrix(tempMat)
            linaMeshes.scissorPivot.draw()
            val bMat = FloatArray(16)
            Matrix.rotateM(bMat, 0, tempMat, 0, 28f, 0f, 0f, 1f)
            uploadLitMatrix(bMat)
            linaMeshes.scissorUpper.draw()
            Matrix.rotateM(bMat, 0, tempMat, 0, -28f, 0f, 0f, 1f)
            uploadLitMatrix(bMat)
            linaMeshes.scissorLower.draw()
        }

        // 8b. VICTORY TOSSED SPINNING SCISSOR BLADE rising into the sky before dissolving!
        if (isVictoryTwirl && linaVictoryScissorTossY > 0.08f && !linaVictoryTossDissolveDone) {
            GLES30.glUniform1f(litShader.uEmissive, 0.92f)
            GLES30.glUniform3f(litShader.uTint, 1.50f, 1.24f, 0.56f)
            Matrix.setIdentityM(tempMat, 0)
            Matrix.translateM(tempMat, 0, linaPos.x, linaPos.y + 1.48f + linaVictoryScissorTossY, linaPos.z + 0.16f)
            Matrix.rotateM(tempMat, 0, linaVictoryScissorSpin, 0.3f, 1f, 0.4f)
            Matrix.scaleM(tempMat, 0, 0.98f, 0.98f, 0.98f)
            uploadLitMatrix(tempMat)
            linaMeshes.scissorPivot.draw()
            linaMeshes.scissorUpper.draw()
            linaMeshes.scissorLower.draw()
        }

        if (isGhosting) {
            GLES30.glDepthMask(true)
            GLES30.glDisable(GLES30.GL_BLEND)
        }
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        GLES30.glUniform1f(litShader.uAlpha, 1f)
    }

    private fun evalRafahAttackPose(move: RafahAnimMove, p: Float): RafahPose {
        val stance = RafahPose()
        return when (move) {
            RafahAnimMove.COMBO_AXE_3HIT -> when {
                // HIT 1: Heavy drag uppercut finishing with emerald blade facing squarely forward (0..0.25)
                p < 0.18f -> {
                    val t = smooth01(p / 0.18f)
                    lerpRafahPose(
                        stance,
                        RafahPose(
                            pelvisDrop = 0.22f, lungeZ = -0.18f, pelvisTwist = -26f, pelvisRoll = 5f,
                            chestPitch = 24f, chestTwist = -42f, headPitch = -18f,
                            lThighPitch = -42f, lKneeBend = 80f, lHipRoll = 14f,
                            rThighPitch = -6f, rKneeBend = 48f, rHipRoll = -16f,
                            lShPitch = -42f, lShRoll = 26f, lElbow = 52f,
                            rShPitch = 64f, rShRoll = -24f, rElbow = 16f,
                            axePitch = -76f, axeRoll = -18f,
                        ),
                        t,
                    )
                }
                p < 0.25f -> {
                    val t = easeInPow((p - 0.18f) / 0.07f, 2f)
                    lerpRafahPose(
                        RafahPose(
                            pelvisDrop = 0.22f, lungeZ = -0.18f, pelvisTwist = -26f, pelvisRoll = 5f,
                            chestPitch = 24f, chestTwist = -42f, headPitch = -18f,
                            lThighPitch = -42f, lKneeBend = 80f, lHipRoll = 14f,
                            rThighPitch = -6f, rKneeBend = 48f, rHipRoll = -16f,
                            lShPitch = -42f, lShRoll = 26f, lElbow = 52f,
                            rShPitch = 64f, rShRoll = -24f, rElbow = 16f,
                            axePitch = -76f, axeRoll = -18f,
                        ),
                        RafahPose(
                            pelvisDrop = 0.04f, lungeZ = 0.56f, pelvisTwist = 24f, pelvisRoll = -6f,
                            chestPitch = -8f, chestTwist = 44f, headPitch = 4f,
                            lThighPitch = -48f, lKneeBend = 76f, lHipRoll = 13f,
                            rThighPitch = 16f, rKneeBend = 34f, rHipRoll = -14f,
                            lShPitch = 26f, lShRoll = 36f, lElbow = 38f,
                            rShPitch = -126f, rShRoll = -12f, rElbow = 18f,
                            axePitch = 168f, axeRoll = 16f,
                        ),
                        t,
                    )
                }
                // HIT 2: Wide horse-stance horizontal cleave with blade sweeping forward (0.25..0.57)
                p < 0.50f -> {
                    val t = smooth01((p - 0.25f) / 0.25f)
                    lerpRafahPose(
                        RafahPose(
                            pelvisDrop = 0.04f, lungeZ = 0.56f, pelvisTwist = 24f, pelvisRoll = -6f,
                            chestPitch = -8f, chestTwist = 44f, headPitch = 4f,
                            lThighPitch = -48f, lKneeBend = 76f, lHipRoll = 13f,
                            rThighPitch = 16f, rKneeBend = 34f, rHipRoll = -14f,
                            lShPitch = 26f, lShRoll = 36f, lElbow = 38f,
                            rShPitch = -126f, rShRoll = -12f, rElbow = 18f,
                            axePitch = 168f, axeRoll = 16f,
                        ),
                        RafahPose(
                            pelvisDrop = 0.20f, lungeZ = 0.24f, pelvisTwist = 28f, pelvisRoll = 4f,
                            chestPitch = 18f, chestTwist = 48f, headPitch = -16f,
                            lThighPitch = -36f, lKneeBend = 74f, lHipRoll = 17f,
                            rThighPitch = -24f, rKneeBend = 68f, rHipRoll = -17f,
                            lShPitch = -68f, lShRoll = -26f, lElbow = 26f,
                            rShPitch = -76f, rShRoll = 24f, rElbow = 18f,
                            axePitch = 18f, axeRoll = -86f,
                        ),
                        t,
                    )
                }
                p < 0.57f -> {
                    val t = easeInPow((p - 0.50f) / 0.07f, 2f)
                    lerpRafahPose(
                        RafahPose(
                            pelvisDrop = 0.20f, lungeZ = 0.24f, pelvisTwist = 28f, pelvisRoll = 4f,
                            chestPitch = 18f, chestTwist = 48f, headPitch = -16f,
                            lThighPitch = -36f, lKneeBend = 74f, lHipRoll = 17f,
                            rThighPitch = -24f, rKneeBend = 68f, rHipRoll = -17f,
                            lShPitch = -68f, lShRoll = -26f, lElbow = 26f,
                            rShPitch = -76f, rShRoll = 24f, rElbow = 18f,
                            axePitch = 18f, axeRoll = -86f,
                        ),
                        RafahPose(
                            pelvisDrop = 0.16f, lungeZ = 0.62f, pelvisTwist = -34f, pelvisRoll = -6f,
                            chestPitch = 22f, chestTwist = -54f, headPitch = -12f,
                            lThighPitch = -16f, lKneeBend = 48f, lHipRoll = 16f,
                            rThighPitch = -48f, rKneeBend = 78f, rHipRoll = -16f,
                            lShPitch = 18f, lShRoll = 42f, lElbow = 40f,
                            rShPitch = -56f, rShRoll = -54f, rElbow = 12f,
                            axePitch = 58f, axeRoll = -78f,
                        ),
                        t,
                    )
                }
                // HIT 3: Escanor slow overhead hoist (0.57..0.80) -> apex hold (0.80..0.85) -> crushing guillotine (0.85..0.90) -> clear extended follow-through hold (0.90..1.0)
                p < 0.80f -> {
                    val t = smooth01((p - 0.57f) / 0.23f)
                    lerpRafahPose(
                        RafahPose(
                            pelvisDrop = 0.16f, lungeZ = 0.62f, pelvisTwist = -34f, pelvisRoll = -6f,
                            chestPitch = 22f, chestTwist = -54f, headPitch = -12f,
                            lThighPitch = -16f, lKneeBend = 48f, lHipRoll = 16f,
                            rThighPitch = -48f, rKneeBend = 78f, rHipRoll = -16f,
                            lShPitch = 18f, lShRoll = 42f, lElbow = 40f,
                            rShPitch = -56f, rShRoll = -54f, rElbow = 12f,
                            axePitch = 58f, axeRoll = -78f,
                        ),
                        RafahPose(
                            pelvisDrop = 0.16f, lungeZ = -0.10f, pelvisTwist = 0f, pelvisRoll = 0f,
                            chestPitch = -26f, chestTwist = -8f, headPitch = 12f,
                            lThighPitch = -44f, lKneeBend = 78f, lHipRoll = 15f,
                            rThighPitch = -6f, rKneeBend = 46f, rHipRoll = -16f,
                            lShPitch = -148f, lShRoll = -24f, lElbow = 20f,
                            rShPitch = -152f, rShRoll = 18f, rElbow = 18f,
                            axePitch = -22f, axeRoll = 0f,
                        ),
                        t,
                    )
                }
                p < 0.85f -> RafahPose(
                    pelvisDrop = 0.18f, lungeZ = -0.12f, pelvisTwist = 0f, pelvisRoll = 0f,
                    chestPitch = -28f, chestTwist = -8f, headPitch = 14f,
                    lThighPitch = -44f, lKneeBend = 80f, lHipRoll = 15f,
                    rThighPitch = -4f, rKneeBend = 46f, rHipRoll = -16f,
                    lShPitch = -152f, lShRoll = -24f, lElbow = 22f,
                    rShPitch = -156f, rShRoll = 18f, rElbow = 20f,
                    axePitch = -26f, axeRoll = 0f,
                )
                p < 0.90f -> {
                    val t = easeInPow((p - 0.85f) / 0.05f, 3f)
                    lerpRafahPose(
                        RafahPose(
                            pelvisDrop = 0.18f, lungeZ = -0.12f, pelvisTwist = 0f, pelvisRoll = 0f,
                            chestPitch = -28f, chestTwist = -8f, headPitch = 14f,
                            lThighPitch = -44f, lKneeBend = 80f, lHipRoll = 15f,
                            rThighPitch = -4f, rKneeBend = 46f, rHipRoll = -16f,
                            lShPitch = -152f, lShRoll = -24f, lElbow = 22f,
                            rShPitch = -156f, rShRoll = 18f, rElbow = 20f,
                            axePitch = -26f, axeRoll = 0f,
                        ),
                        RafahPose(
                            pelvisDrop = 0.26f, lungeZ = 0.90f, pelvisTwist = 8f, pelvisRoll = 0f,
                            chestPitch = 42f, chestTwist = 12f, headPitch = -20f,
                            lThighPitch = -56f, lKneeBend = 88f, lHipRoll = 15f,
                            rThighPitch = 20f, rKneeBend = 34f, rHipRoll = -15f,
                            lShPitch = -66f, lShRoll = -22f, lElbow = 16f,
                            rShPitch = -68f, rShRoll = 16f, rElbow = 16f,
                            axePitch = 118f, axeRoll = 0f,
                        ),
                        t,
                    )
                }
                else -> RafahPose(
                    pelvisDrop = 0.26f, lungeZ = 0.90f, pelvisTwist = 8f, pelvisRoll = 0f,
                    chestPitch = 42f, chestTwist = 12f, headPitch = -20f,
                    lThighPitch = -56f, lKneeBend = 88f, lHipRoll = 15f,
                    rThighPitch = 20f, rKneeBend = 34f, rHipRoll = -15f,
                    lShPitch = -66f, lShRoll = -22f, lElbow = 16f,
                    rShPitch = -68f, rShRoll = 16f, rElbow = 16f,
                    axePitch = 118f, axeRoll = 0f,
                )
            }

            // Escanor heavy overhead pull (blade upright & forward, no excessive back-tilt) -> hang-time -> grounded crushing cleave!
            RafahAnimMove.CRIT_ESMERALDA_CLEAVE,
            RafahAnimMove.SP_JUIZO_ESMERALDA -> {
                val isUlt = move == RafahAnimMove.SP_JUIZO_ESMERALDA
                val peakEnd = if (isUlt) 0.56f else 0.58f
                val holdEnd = if (isUlt) 0.64f else 0.68f
                val slamEnd = if (isUlt) 0.70f else 0.75f
                val peakPose = RafahPose(
                    pelvisDrop = 0.14f, lungeZ = -0.14f, pelvisTwist = -8f, pelvisRoll = 0f,
                    chestPitch = -12f, chestTwist = -14f, headPitch = 10f,
                    lThighPitch = -40f, lKneeBend = 74f, lHipRoll = 16f,
                    rThighPitch = -2f, rKneeBend = 40f, rHipRoll = -18f,
                    lShPitch = if (isUlt) -144f else -28f, lShRoll = if (isUlt) -22f else 36f, lElbow = 22f,
                    rShPitch = -148f, rShRoll = if (isUlt) 16f else -12f, rElbow = 22f,
                    axePitch = 162f, axeRoll = 0f,
                )
                val holdPose = RafahPose(
                    pelvisDrop = 0.16f, lungeZ = -0.16f, pelvisTwist = -8f, pelvisRoll = 0f,
                    chestPitch = -14f, chestTwist = -14f, headPitch = 12f,
                    lThighPitch = -40f, lKneeBend = 76f, lHipRoll = 16f,
                    rThighPitch = 0f, rKneeBend = 38f, rHipRoll = -18f,
                    lShPitch = if (isUlt) -148f else -24f, lShRoll = if (isUlt) -22f else 38f, lElbow = 24f,
                    rShPitch = -152f, rShRoll = if (isUlt) 16f else -12f, rElbow = 24f,
                    axePitch = 160f, axeRoll = 0f,
                )
                val slamPose = RafahPose(
                    pelvisDrop = 0.24f, lungeZ = 0.86f, pelvisTwist = 12f, pelvisRoll = 0f,
                    chestPitch = 26f, chestTwist = 14f, headPitch = -16f,
                    lThighPitch = -52f, lKneeBend = 84f, lHipRoll = 16f,
                    rThighPitch = 18f, rKneeBend = 32f, rHipRoll = -16f,
                    lShPitch = if (isUlt) -54f else 24f, lShRoll = if (isUlt) -22f else 40f, lElbow = 18f,
                    rShPitch = -56f, rShRoll = if (isUlt) 16f else -12f, rElbow = 18f,
                    axePitch = 106f, axeRoll = 0f,
                )
                when {
                    p < peakEnd -> lerpRafahPose(stance, peakPose, smooth01(p / peakEnd))
                    p < holdEnd -> holdPose
                    p < slamEnd -> lerpRafahPose(holdPose, slamPose, easeInPow((p - holdEnd) / (slamEnd - holdEnd), 3f))
                    else -> slamPose
                }
            }

            // Fenda Esmeralda: low rear drag -> explosive rising uppercut (blade forward!) -> brutal downward chop!
            RafahAnimMove.SP_FENDA_ESMERALDA -> when {
                p < 0.44f -> {
                    val t = smooth01(p / 0.44f)
                    lerpRafahPose(
                        stance,
                        RafahPose(
                            pelvisDrop = 0.28f, lungeZ = -0.22f, pelvisTwist = -32f, pelvisRoll = 6f,
                            chestPitch = 30f, chestTwist = -48f, headPitch = -22f,
                            lThighPitch = -48f, lKneeBend = 84f, lHipRoll = 16f,
                            rThighPitch = -4f, rKneeBend = 46f, rHipRoll = -16f,
                            lShPitch = -38f, lShRoll = 26f, lElbow = 48f,
                            rShPitch = 74f, rShRoll = -22f, rElbow = 14f,
                            axePitch = -82f, axeRoll = -18f,
                        ),
                        t,
                    )
                }
                p < 0.56f -> {
                    val t = easeInPow((p - 0.44f) / 0.12f, 2f)
                    lerpRafahPose(
                        RafahPose(
                            pelvisDrop = 0.28f, lungeZ = -0.22f, pelvisTwist = -32f, pelvisRoll = 6f,
                            chestPitch = 30f, chestTwist = -48f, headPitch = -22f,
                            lThighPitch = -48f, lKneeBend = 84f, lHipRoll = 16f,
                            rThighPitch = -4f, rKneeBend = 46f, rHipRoll = -16f,
                            lShPitch = -38f, lShRoll = 26f, lElbow = 48f,
                            rShPitch = 74f, rShRoll = -22f, rElbow = 14f,
                            axePitch = -82f, axeRoll = -18f,
                        ),
                        RafahPose(
                            pelvisDrop = 0.02f, lungeZ = 0.92f, pelvisTwist = 26f, pelvisRoll = -8f,
                            chestPitch = -20f, chestTwist = 46f, headPitch = 10f,
                            lThighPitch = -50f, lKneeBend = 76f, lHipRoll = 15f,
                            rThighPitch = 20f, rKneeBend = 32f, rHipRoll = -15f,
                            lShPitch = -142f, lShRoll = -20f, lElbow = 18f,
                            rShPitch = -148f, rShRoll = 14f, rElbow = 16f,
                            axePitch = 196f, axeRoll = 0f,
                        ),
                        t,
                    )
                }
                p < 0.85f -> {
                    val t = easeInPow((p - 0.72f).coerceAtLeast(0f) / 0.13f, 3f)
                    lerpRafahPose(
                        RafahPose(
                            pelvisDrop = 0.02f, lungeZ = 0.92f, pelvisTwist = 26f, pelvisRoll = -8f,
                            chestPitch = -20f, chestTwist = 46f, headPitch = 10f,
                            lThighPitch = -50f, lKneeBend = 76f, lHipRoll = 15f,
                            rThighPitch = 20f, rKneeBend = 32f, rHipRoll = -15f,
                            lShPitch = -142f, lShRoll = -20f, lElbow = 18f,
                            rShPitch = -148f, rShRoll = 14f, rElbow = 16f,
                            axePitch = 196f, axeRoll = 0f,
                        ),
                        RafahPose(
                            pelvisDrop = 0.26f, lungeZ = 1.05f, pelvisTwist = -16f, pelvisRoll = 4f,
                            chestPitch = 42f, chestTwist = -22f, headPitch = -20f,
                            lThighPitch = -26f, lKneeBend = 64f, lHipRoll = 16f,
                            rThighPitch = -54f, rKneeBend = 84f, rHipRoll = -16f,
                            lShPitch = -64f, lShRoll = -22f, lElbow = 16f,
                            rShPitch = -66f, rShRoll = 16f, rElbow = 16f,
                            axePitch = 120f, axeRoll = -10f,
                        ),
                        t,
                    )
                }
                else -> RafahPose(
                    pelvisDrop = 0.26f, lungeZ = 1.05f, pelvisTwist = -16f, pelvisRoll = 4f,
                    chestPitch = 42f, chestTwist = -22f, headPitch = -20f,
                    lThighPitch = -26f, lKneeBend = 64f, lHipRoll = 16f,
                    rThighPitch = -54f, rKneeBend = 84f, rHipRoll = -16f,
                    lShPitch = -64f, lShRoll = -22f, lElbow = 16f,
                    rShPitch = -66f, rShRoll = 16f, rElbow = 16f,
                    axePitch = 120f, axeRoll = -10f,
                )
            }

            // Sentença Esmeralda: deep coil squat -> airborne backward arch hoist -> meteoric slam!
            RafahAnimMove.SP_SENTENCA_ESMERALDA -> when {
                p < 0.24f -> lerpRafahPose(
                    stance,
                    RafahPose(
                        pelvisDrop = 0.34f, lungeZ = -0.10f, pelvisTwist = 0f, pelvisRoll = 0f,
                        chestPitch = 36f, chestTwist = 0f, headPitch = -28f,
                        lThighPitch = -56f, lKneeBend = 96f, lHipRoll = 18f,
                        rThighPitch = -50f, rKneeBend = 94f, rHipRoll = -18f,
                        lShPitch = 24f, lShRoll = 26f, lElbow = 40f,
                        rShPitch = 42f, rShRoll = -22f, rElbow = 26f,
                        axePitch = -66f, axeRoll = 0f,
                    ),
                    smooth01(p / 0.24f),
                )
                p < 0.64f -> lerpRafahPose(
                    RafahPose(
                        pelvisDrop = 0.34f, lungeZ = -0.10f, pelvisTwist = 0f, pelvisRoll = 0f,
                        chestPitch = 36f, chestTwist = 0f, headPitch = -28f,
                        lThighPitch = -56f, lKneeBend = 96f, lHipRoll = 18f,
                        rThighPitch = -50f, rKneeBend = 94f, rHipRoll = -18f,
                        lShPitch = 24f, lShRoll = 26f, lElbow = 40f,
                        rShPitch = 42f, rShRoll = -22f, rElbow = 26f,
                        axePitch = -66f, axeRoll = 0f,
                    ),
                    RafahPose(
                        pelvisDrop = 0.04f, lungeZ = 0.45f, pelvisTwist = 0f, pelvisRoll = 0f,
                        chestPitch = -32f, chestTwist = 0f, headPitch = 14f,
                        lThighPitch = -48f, lKneeBend = 96f, lHipRoll = 14f, lPawLift = 38f,
                        rThighPitch = 28f, rKneeBend = 68f, rHipRoll = -14f, rPawLift = 32f,
                        lShPitch = -162f, lShRoll = -24f, lElbow = 16f,
                        rShPitch = -164f, rShRoll = 18f, rElbow = 16f,
                        axePitch = -28f, axeRoll = 0f,
                    ),
                    easeOutPow((p - 0.24f) / 0.40f, 2f),
                )
                p < 0.72f -> lerpRafahPose(
                    RafahPose(
                        pelvisDrop = 0.04f, lungeZ = 0.45f, pelvisTwist = 0f, pelvisRoll = 0f,
                        chestPitch = -32f, chestTwist = 0f, headPitch = 14f,
                        lThighPitch = -48f, lKneeBend = 96f, lHipRoll = 14f, lPawLift = 38f,
                        rThighPitch = 28f, rKneeBend = 68f, rHipRoll = -14f, rPawLift = 32f,
                        lShPitch = -162f, lShRoll = -24f, lElbow = 16f,
                        rShPitch = -164f, rShRoll = 18f, rElbow = 16f,
                        axePitch = -28f, axeRoll = 0f,
                    ),
                    RafahPose(
                        pelvisDrop = 0.30f, lungeZ = 0.92f, pelvisTwist = 0f, pelvisRoll = 0f,
                        chestPitch = 44f, chestTwist = 0f, headPitch = -24f,
                        lThighPitch = -58f, lKneeBend = 94f, lHipRoll = 17f,
                        rThighPitch = 22f, rKneeBend = 34f, rHipRoll = -17f,
                        lShPitch = -62f, lShRoll = -22f, lElbow = 16f,
                        rShPitch = -64f, rShRoll = 16f, rElbow = 16f,
                        axePitch = 118f, axeRoll = 0f,
                    ),
                    easeInPow((p - 0.64f) / 0.08f, 3f),
                )
                else -> RafahPose(
                    pelvisDrop = 0.30f, lungeZ = 0.92f, pelvisTwist = 0f, pelvisRoll = 0f,
                    chestPitch = 44f, chestTwist = 0f, headPitch = -24f,
                    lThighPitch = -58f, lKneeBend = 94f, lHipRoll = 17f,
                    rThighPitch = 22f, rKneeBend = 34f, rHipRoll = -17f,
                    lShPitch = -62f, lShRoll = -22f, lElbow = 16f,
                    rShPitch = -64f, rShRoll = 16f, rElbow = 16f,
                    axePitch = 118f, axeRoll = 0f,
                )
            }

            // Claw Flurries — EVERY slash matched to its own grounded leg base!
            RafahAnimMove.SP_GARRAS_CARMESIM,
            RafahAnimMove.SP_FRENESI_LUPINO -> {
                val isFrenzy = move == RafahAnimMove.SP_FRENESI_LUPINO
                val crouch = RafahPose(
                    pelvisDrop = 0.30f, lungeZ = -0.15f, pelvisTwist = 0f, pelvisRoll = 0f,
                    chestPitch = 54f, chestTwist = 0f, headPitch = -42f,
                    lThighPitch = -56f, lKneeBend = 86f, lHipRoll = 14f,
                    rThighPitch = 18f, rKneeBend = 64f, rHipRoll = -15f,
                    lShPitch = -66f, lShRoll = 18f, lElbow = 38f,
                    rShPitch = -62f, rShRoll = -18f, rElbow = 40f,
                )
                val slash1Right = RafahPose(
                    // Left leg forward braced, torso twists hard LEFT, right claw rakes across!
                    pelvisDrop = 0.22f, lungeZ = 0.42f, pelvisTwist = 26f, pelvisRoll = -6f,
                    chestPitch = 28f, chestTwist = 46f, headPitch = -18f,
                    lThighPitch = -52f, lKneeBend = 80f, lHipRoll = 15f,
                    rThighPitch = 24f, rKneeBend = 36f, rHipRoll = -15f,
                    lShPitch = 14f, lShRoll = 36f, lElbow = 52f,
                    rShPitch = -92f, rShRoll = -38f, rElbow = 16f,
                )
                val slash2Left = RafahPose(
                    // Weight snaps to RIGHT front leg, torso whips hard RIGHT, left claw tears!
                    pelvisDrop = 0.20f, lungeZ = 0.48f, pelvisTwist = -28f, pelvisRoll = 6f,
                    chestPitch = 30f, chestTwist = -48f, headPitch = -20f,
                    lThighPitch = 24f, lKneeBend = 38f, lHipRoll = 15f,
                    rThighPitch = -54f, rKneeBend = 82f, rHipRoll = -16f,
                    lShPitch = -96f, lShRoll = 38f, lElbow = 14f,
                    rShPitch = 18f, rShRoll = -34f, rElbow = 54f,
                )
                val squatWind = RafahPose(
                    // Wide feral wolf squat loading legs for rising X-Rip!
                    pelvisDrop = 0.34f, lungeZ = 0.16f, pelvisTwist = 0f, pelvisRoll = 0f,
                    chestPitch = 40f, chestTwist = 0f, headPitch = -28f,
                    lThighPitch = -54f, lKneeBend = 92f, lHipRoll = 22f,
                    rThighPitch = -52f, rKneeBend = 90f, rHipRoll = -22f,
                    lShPitch = -42f, lShRoll = -34f, lElbow = 32f,
                    rShPitch = -42f, rShRoll = 34f, rElbow = 32f,
                )
                val xRipRise = RafahPose(
                    // Explodes upward wide-legged ripping BOTH claws wide outward in an X!
                    pelvisDrop = 0.00f, lungeZ = 0.62f, pelvisTwist = 0f, pelvisRoll = 0f,
                    chestPitch = -18f, chestTwist = 0f, headPitch = -10f,
                    lThighPitch = -26f, lKneeBend = 48f, lHipRoll = 18f,
                    rThighPitch = -26f, rKneeBend = 48f, rHipRoll = -18f,
                    lShPitch = -112f, lShRoll = 48f, lElbow = 14f,
                    rShPitch = -112f, rShRoll = -48f, rElbow = 14f,
                )
                val pounceSprawl = RafahPose(
                    pelvisDrop = 0.12f, lungeZ = 0.85f, pelvisTwist = 0f, pelvisRoll = 0f,
                    chestPitch = 42f, chestTwist = 0f, headPitch = -32f,
                    lThighPitch = -62f, lKneeBend = 76f, lHipRoll = 16f, lPawLift = 30f,
                    rThighPitch = 32f, rKneeBend = 46f, rHipRoll = -16f, rPawLift = 38f,
                    lShPitch = -108f, lShRoll = 28f, lElbow = 18f,
                    rShPitch = -108f, rShRoll = -28f, rElbow = 18f,
                )
                when {
                    p < 0.22f -> lerpRafahPose(stance, crouch, smooth01(p / 0.22f))
                    p < 0.40f -> lerpRafahPose(crouch, slash1Right, easeOutPow((p - 0.22f) / 0.18f, 2f))
                    p < 0.56f -> lerpRafahPose(slash1Right, slash2Left, easeOutPow((p - 0.40f) / 0.16f, 2f))
                    p < 0.66f -> lerpRafahPose(slash2Left, squatWind, smooth01((p - 0.56f) / 0.10f))
                    p < 0.78f -> lerpRafahPose(squatWind, xRipRise, easeOutPow((p - 0.66f) / 0.12f, 2f))
                    isFrenzy && p < 0.90f -> lerpRafahPose(xRipRise, pounceSprawl, easeOutPow((p - 0.78f) / 0.12f, 2f))
                    else -> if (isFrenzy) pounceSprawl else xRipRise
                }
            }

            RafahAnimMove.SP_RUGIDO_ALFA -> RafahPose(
                pelvisDrop = 0.14f, lungeZ = 0f, pelvisTwist = 0f, pelvisRoll = 0f,
                chestPitch = -22f, chestTwist = 0f, headPitch = -48f,
                lThighPitch = -40f, lKneeBend = 74f, lHipRoll = 16f,
                rThighPitch = -16f, rKneeBend = 56f, rHipRoll = -16f,
                lShPitch = 14f, lShRoll = 42f, lElbow = 32f,
                rShPitch = 14f, rShRoll = -42f, rElbow = 32f,
                axePitch = -56f, axeRoll = -18f,
            )

            else -> stance
        }
    }

    private fun renderArticulatedRafah() {
        if (!::rafahMeshes.isInitialized) return
        val inBattle = inBattlePhase()
        val isVictoryOut = inBattle && battleFlow == BattleFlowState.OUTCOME_WIN
        val isVictoryHowl = isVictoryOut && rafahActiveMove == RafahAnimMove.VICTORY_HOWL
        val (dodgeAlpha, dodgeGhost) = ultraInstinctDodgeVisual(rafahDodgeTimer)
        val isGhosting = dodgeAlpha < 0.99f
        if (isGhosting) {
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            GLES30.glDepthMask(false)
        }
        val yawDeg = Math.toDegrees(rafahYaw.toDouble()).toFloat() + rafahSpinYDeg
        val runAmp = rafahMoveSpeedNorm.coerceIn(0f, 1f)
        val isAllFours = rafahAxeOnBack && runAmp > 0.25f
        val breath = sin(globalTime * 2.6f + 0.5f) * 0.5f + 0.5f
        val sPhase = sin(rafahWalkPhase)
        val cPhase = cos(rafahWalkPhase)
        val isKo = rafahHp <= 0 && inBattle
        val isGuarding = rafahActiveMove == RafahAnimMove.GUARD
        val isActing = rafahAttackActive && rafahActMode == ActorActMode.STRIKE && rafahSlashAnimT > 0.005f
        val isTwoHandGuardOrCast = isGuarding || rafahCastingSp
        val pose = if (isActing) evalRafahAttackPose(rafahActiveMove, rafahSlashAnimT.coerceIn(0f, 1f)) else null
        val rafahHurtNorm = if (rafahHurtTimer > 0f) (rafahHurtTimer / rafahHurtMaxTimer.coerceAtLeast(0.20f)).coerceIn(0f, 1f) else 0f
        val rafahHurtJitter = if (rafahHurtNorm > 0f) sin(globalTime * 72f) * ((rafahHurtNorm - 0.30f) / 0.70f).coerceIn(0f, 1f) else 0f
        val rafahHurtSide = if (rafahHurtSideSign >= 0f) 1f else -1f
        val recoil = maxOf(rafahHitFlash * 20f, rafahHurtNorm * 32f)

        val baseDrop = when {
            isKo -> 0.54f
            rafahHurtNorm > 0.05f -> 0.14f + rafahHurtNorm * 0.08f
            pose != null -> pose.pelvisDrop
            isAllFours -> 0.28f
            isVictoryHowl -> 0.08f
            isGuarding -> 0.18f
            inBattle && runAmp < 0.15f -> 0.08f
            else -> 0.04f
        }
        val runBounce = abs(sPhase) * (if (isAllFours) 0.12f else 0.07f) * runAmp
        val lungeZ = if (pose != null) pose.lungeZ else 0f
        val lungeX = sin(rafahYaw) * lungeZ
        val lungeZWorld = cos(rafahYaw) * lungeZ
        // True digitigrade neutral pelvis height = 0.96m (grounded cleanly at y = 0!)
        val pelvisY = rafahPos.y + rafahDodgeOffset.y + rafahJumpY + 0.96f - baseDrop + runBounce + breath * 0.014f * (1f - runAmp)
        val pelvisRoll = (pose?.pelvisRoll ?: 0f) + sPhase * 5.0f * runAmp + dodgeGhost * 16f * rafahDodgeLeanSign + rafahHurtNorm * 10f * rafahHurtSide + rafahHurtJitter * 4f
        val pelvisTwist = (pose?.pelvisTwist ?: 0f) + (-sPhase * 12f * runAmp) + rafahHurtNorm * (-18f * rafahHurtSide)
        val worldScale = if (!inBattle && (worldZone == WorldZone.WORLD_MAP || worldZone == WorldZone.HIGHLAND_WORLD_MAP)) 0.72f else 1.04f

        GLES30.glUniform3f(
            litShader.uTint,
            lerp(1f + rafahGuardGlow * 0.24f, 1.25f, dodgeGhost),
            lerp(1f + rafahGuardGlow * 0.36f, 0.45f, dodgeGhost),
            lerp(1f + rafahGuardGlow * 0.22f, 0.35f, dodgeGhost),
        )
        GLES30.glUniform1f(litShader.uFlash, rafahHitFlash)
        GLES30.glUniform1f(litShader.uEmissive, 0.04f + dodgeGhost * 0.65f + (if (rafahRedEyes) 0.18f else 0f))
        GLES30.glUniform1f(litShader.uAlpha, dodgeAlpha)

        // 1. PELVIS & TAIL
        Matrix.setIdentityM(pelvisMat, 0)
        Matrix.translateM(pelvisMat, 0, rafahPos.x + rafahDodgeOffset.x + lungeX, pelvisY, rafahPos.z + rafahDodgeOffset.z + lungeZWorld)
        if (worldScale != 1f) Matrix.scaleM(pelvisMat, 0, worldScale, worldScale, worldScale)
        Matrix.rotateM(pelvisMat, 0, yawDeg + pelvisTwist, 0f, 1f, 0f)
        if (rafahFlipXDeg != 0f) Matrix.rotateM(pelvisMat, 0, rafahFlipXDeg, 1f, 0f, 0f)
        if (isKo) Matrix.rotateM(pelvisMat, 0, -82f, 1f, 0f, 0f)
        Matrix.rotateM(pelvisMat, 0, pelvisRoll, 0f, 0f, 1f)
        Matrix.rotateM(pelvisMat, 0, -recoil * 0.45f, 1f, 0f, 0f)
        uploadLitMatrix(pelvisMat)
        rafahMeshes.pelvis.draw()

        Matrix.translateM(tempMat, 0, pelvisMat, 0, 0f, 0.04f, -0.18f)
        Matrix.rotateM(tempMat, 0, sin(globalTime * 4.2f) * 18f + sPhase * 22f * runAmp, 0f, 1f, 0f)
        Matrix.rotateM(tempMat, 0, if (isAllFours) -16f else if (isVictoryHowl) 12f else 0f, 1f, 0f, 0f)
        uploadLitMatrix(tempMat)
        rafahMeshes.tail.draw()

        // 2. TRUE 3-SEGMENT DIGITIGRADE WEREWOLF LEGS (Thigh -> Calf -> Hock/Metatarsal-Paw, WIDE stance!)
        for (isRight in listOf(false, true)) {
            val side = if (isRight) -1f else 1f // +1 LEFT (+X), -1 RIGHT (-X)
            val ph = if (isRight) sPhase else -sPhase
            val lp = if (isRight) cPhase else -cPhase

            val thighPitch = when {
                pose != null -> if (isRight) pose.rThighPitch else pose.lThighPitch
                isAllFours -> -ph * 52f - 28f
                isVictoryHowl -> if (isRight) -12f else -38f
                isGuarding -> if (isRight) -10f else -42f
                rafahJumpY > 0.25f -> if (isRight) 28f else -46f
                runAmp > 0.05f -> -ph * 46f * runAmp - 26f
                inBattle -> if (isRight) -14f else -34f
                else -> if (isRight) -22f else -30f
            }
            val kneeBend = when {
                pose != null -> if (isRight) pose.rKneeBend else pose.lKneeBend
                isAllFours -> 56f + lp.coerceAtLeast(0f) * 44f
                isVictoryHowl -> if (isRight) 48f else 68f
                isGuarding -> if (isRight) 54f else 78f
                runAmp > 0.05f -> 46f + lp.coerceAtLeast(0f) * 56f * runAmp
                inBattle -> if (isRight) 54f else 72f
                else -> 64f
            }
            // POSITIVE hipRoll = +X (LEFT), NEGATIVE hipRoll = -X (RIGHT) => +side * spread ALWAYS widens knees OUT!
            val hipRoll = when {
                pose != null -> if (isRight) pose.rHipRoll else pose.lHipRoll
                isVictoryHowl -> side * 15f
                isGuarding -> side * 15f
                inBattle -> side * 12f
                else -> side * 8f
            }
            val pawLift = when {
                pose != null -> if (isRight) pose.rPawLift else pose.lPawLift
                runAmp > 0.15f -> lp.coerceAtLeast(0f) * 28f * runAmp
                else -> 0f
            }
            // Wide athletic hip socket (+-0.195f) so legs NEVER pinch together!
            Matrix.translateM(upperMat, 0, pelvisMat, 0, side * RafahBuilder.HIP_X, -0.02f, 0f)
            Matrix.rotateM(upperMat, 0, hipRoll, 0f, 0f, 1f)
            Matrix.rotateM(upperMat, 0, side * 8f, 0f, 1f, 0f) // Outward wolf hip rotation
            Matrix.rotateM(upperMat, 0, thighPitch, 1f, 0f, 0f)
            uploadLitMatrix(upperMat)
            if (isRight) rafahMeshes.rightThigh.draw() else rafahMeshes.leftThigh.draw()

            // Backward-angled digitigrade calf/shin from knee (y = -0.42f)
            Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -RafahBuilder.THIGH_LEN, 0f)
            Matrix.rotateM(lowerMat, 0, kneeBend, 1f, 0f, 0f)
            uploadLitMatrix(lowerMat)
            if (isRight) rafahMeshes.rightShin.draw() else rafahMeshes.leftShin.draw()

            // Forward-angled metatarsal + splayed flat paw from elevated hock (y = -0.40f)
            Matrix.translateM(tempMat, 0, lowerMat, 0, 0f, -RafahBuilder.SHIN_LEN, 0f)
            Matrix.rotateM(tempMat, 0, -(thighPitch + kneeBend) + pawLift, 1f, 0f, 0f)
            Matrix.rotateM(tempMat, 0, -hipRoll * 0.85f, 0f, 0f, 1f) // Counter-roll so paw soles plant flat!
            uploadLitMatrix(tempMat)
            if (isRight) rafahMeshes.rightPaw.draw() else rafahMeshes.leftPaw.draw()
        }

        // 3. CHEST — broad silver werewolf torso leaning/twisting dynamically with every strike!
        val chestLean = when {
            pose != null -> pose.chestPitch
            isVictoryHowl -> -22f
            isAllFours -> 62f
            isGuarding -> 18f
            rafahCastingSp -> 14f
            runAmp > 0.05f -> 28f * runAmp
            inBattle -> 12f
            else -> 6f
        } - recoil * 0.78f + rafahHurtJitter * 5f
        val chestTwist = (pose?.chestTwist ?: 0f) + (sPhase * 15f * runAmp) + rafahHurtNorm * (-24f * rafahHurtSide)
        Matrix.translateM(chestMat, 0, pelvisMat, 0, 0f, 0.11f, 0f)
        Matrix.rotateM(chestMat, 0, chestTwist, 0f, 1f, 0f)
        Matrix.rotateM(chestMat, 0, chestLean, 1f, 0f, 0f)
        val bScale = 1f + breath * (if (isVictoryHowl) 0.068f else 0.026f)
        Matrix.scaleM(chestMat, 0, bScale, 1f + breath * 0.02f, bScale)
        uploadLitMatrix(chestMat)
        rafahMeshes.chest.draw()

        // 4. WOLF HEAD + SWAPPABLE BLUE / RED EMISSIVE EYES!
        Matrix.translateM(headMat, 0, chestMat, 0, 0f, 0.78f, 0.06f)
        Matrix.rotateM(headMat, 0, -chestTwist * 0.50f + rafahHurtNorm * 24f * rafahHurtSide, 0f, 1f, 0f)
        Matrix.rotateM(headMat, 0, when {
            pose != null -> pose.headPitch
            isVictoryHowl -> -54f + sin(globalTime * 4.5f) * 3f
            isAllFours -> -48f
            else -> -chestLean * 0.45f + breath * 2f + recoil * 0.4f
        }, 1f, 0f, 0f)
        uploadLitMatrix(headMat)
        rafahMeshes.head.draw()
        GLES30.glUniform1f(litShader.uEmissive, if (rafahRedEyes) 1.65f else 0.95f)
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        if (rafahRedEyes) rafahMeshes.eyesRed.draw() else rafahMeshes.eyesBlue.draw()
        GLES30.glUniform1f(litShader.uEmissive, 0.04f + dodgeGhost * 0.65f)

        // 5. ARMS — full kinetic chain driven by RafahPose (hoists, drags, slashes, claws, howl, all-fours)!
        val lShPitch = when {
            pose != null -> pose.lShPitch
            isVictoryHowl -> 18f
            isTwoHandGuardOrCast -> -80f
            rafahCastingMpSpell -> -118f + sin(globalTime * 6f) * 10f
            isAllFours -> sPhase * 52f - 48f
            runAmp > 0.05f -> -sPhase * 42f * runAmp - 16f
            else -> -24f - breath * 4f
        }
        val lShRoll = when {
            pose != null -> pose.lShRoll
            isVictoryHowl -> 38f
            isTwoHandGuardOrCast -> -24f
            else -> 20f
        }
        val lElbow = when {
            pose != null -> pose.lElbow
            isTwoHandGuardOrCast -> 16f
            isAllFours -> 24f
            rafahCastingMpSpell -> 26f
            else -> 42f
        }
        Matrix.translateM(upperMat, 0, chestMat, 0, 0.30f, 0.56f, 0.02f)
        Matrix.rotateM(upperMat, 0, lShPitch, 1f, 0f, 0f)
        Matrix.rotateM(upperMat, 0, lShRoll, 0f, 0f, 1f)
        uploadLitMatrix(upperMat)
        rafahMeshes.leftUpperArm.draw()
        Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -0.34f, 0f)
        Matrix.rotateM(lowerMat, 0, -lElbow, 1f, 0f, 0f)
        uploadLitMatrix(lowerMat)
        rafahMeshes.leftForearm.draw()

        val holdingAxe = !rafahAxePlanted && !rafahAxeOnBack
        val rShPitch = when {
            pose != null -> pose.rShPitch
            isVictoryHowl -> -48f
            isTwoHandGuardOrCast -> -80f
            rafahCastingMpSpell -> -118f - sin(globalTime * 6f) * 10f
            isAllFours -> -sPhase * 52f - 48f
            runAmp > 0.05f -> 12f // Carries axe forward-downward while moving
            inBattle -> 14f // Menacing forward-down battle ready stance
            else -> 14f - breath * 3f
        }
        val rShRoll = when {
            pose != null -> pose.rShRoll
            isVictoryHowl -> -20f
            isTwoHandGuardOrCast -> 22f
            else -> -16f
        }
        val rElbow = when {
            pose != null -> pose.rElbow
            isVictoryHowl -> 38f
            isTwoHandGuardOrCast -> 16f
            isAllFours -> 24f
            rafahCastingMpSpell -> 26f
            runAmp > 0.05f -> 34f
            else -> 38f
        }
        Matrix.translateM(upperMat, 0, chestMat, 0, -0.30f, 0.56f, 0.02f)
        Matrix.rotateM(upperMat, 0, rShPitch, 1f, 0f, 0f)
        Matrix.rotateM(upperMat, 0, rShRoll, 0f, 0f, 1f)
        uploadLitMatrix(upperMat)
        rafahMeshes.rightUpperArm.draw()
        Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -0.34f, 0f)
        Matrix.rotateM(lowerMat, 0, -rElbow, 1f, 0f, 0f)
        uploadLitMatrix(lowerMat)
        if (holdingAxe) rafahMeshes.rightForearmWrist.draw() else rafahMeshes.rightForearm.draw()

        // 6. COLOSSAL EMERALD AXE "ESMERALDA" — closed-grip paw wrapping shaft circumference, blade forward-down in idle/battle, proud upward victory angle, or strapped blade-down sideways on back!
        GLES30.glUniform1f(litShader.uEmissive, if (isActing || rafahAttackSkill != null || isGuarding) 0.42f else 0.18f)
        if (rafahAxePlanted) {
            // Planted upright in ground with emerald blade buried & handle pointing UP!
            Matrix.setIdentityM(tempMat, 0)
            Matrix.translateM(tempMat, 0, rafahAxePlantedPos.x, 1.50f, rafahAxePlantedPos.z)
            Matrix.rotateM(tempMat, 0, 180f, 1f, 0f, 0f)
            Matrix.rotateM(tempMat, 0, 22f, 0f, 1f, 0f)
            Matrix.scaleM(tempMat, 0, 1.06f, 1.06f, 1.06f)
            uploadLitMatrix(tempMat)
            rafahMeshes.axeEsmeralda.draw()
        } else if (rafahAxeOnBack) {
            // Strapped diagonally across back with cutting crescent hanging DOWN and turned laterally to the SIDE!
            Matrix.translateM(tempMat, 0, chestMat, 0, 0.14f, 0.50f, -0.28f)
            Matrix.rotateM(tempMat, 0, 146f, 0f, 0f, 1f)
            Matrix.rotateM(tempMat, 0, -86f, 0f, 1f, 0f)
            Matrix.rotateM(tempMat, 0, -10f, 1f, 0f, 0f)
            Matrix.scaleM(tempMat, 0, 0.90f, 0.90f, 0.90f)
            uploadLitMatrix(tempMat)
            rafahMeshes.axeEsmeralda.draw()
        } else if (isVictoryHowl) {
            // Held proudly angled UPWARD & forward with closed wolf claws wrapping cleanly around the shaft!
            Matrix.translateM(tempMat, 0, lowerMat, 0, 0.016f, -0.358f, 0.024f)
            Matrix.rotateM(tempMat, 0, 126f, 1f, 0f, 0f)
            Matrix.rotateM(tempMat, 0, 14f, 0f, 0f, 1f)
            Matrix.scaleM(tempMat, 0, 1.08f, 1.08f, 1.08f)
            uploadLitMatrix(tempMat)
            rafahMeshes.axeEsmeralda.draw()
            GLES30.glUniform1f(litShader.uEmissive, 0.04f + dodgeGhost * 0.65f)
            rafahMeshes.rightGripHand.draw()
        } else {
            // Seated inside closed right clawed paw: blade points DOWN & FORWARD in front, shaft rising slightly forward!
            Matrix.translateM(tempMat, 0, lowerMat, 0, 0.018f, -0.358f, 0.016f)
            val axePitch = when {
                pose != null -> pose.axePitch
                isTwoHandGuardOrCast -> 74f
                runAmp > 0.15f -> 58f
                else -> 62f
            }
            val axeRoll = pose?.axeRoll ?: if (isTwoHandGuardOrCast) 0f else 12f
            val axeYaw = pose?.axeYaw ?: 0f
            Matrix.rotateM(tempMat, 0, axePitch, 1f, 0f, 0f)
            Matrix.rotateM(tempMat, 0, axeRoll, 0f, 0f, 1f)
            if (axeYaw != 0f) Matrix.rotateM(tempMat, 0, axeYaw, 0f, 1f, 0f)
            Matrix.scaleM(tempMat, 0, 1.08f, 1.08f, 1.08f)
            uploadLitMatrix(tempMat)
            rafahMeshes.axeEsmeralda.draw()
            GLES30.glUniform1f(litShader.uEmissive, 0.04f + dodgeGhost * 0.65f)
            rafahMeshes.rightGripHand.draw()
        }

        if (isGhosting) {
            GLES30.glDepthMask(true)
            GLES30.glDisable(GLES30.GL_BLEND)
        }
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        GLES30.glUniform1f(litShader.uAlpha, 1f)
    }

    private fun drawRafahShadowClone(x: Float, y: Float, z: Float, yawDeg: Float, r: Float, g: Float, b: Float, alpha: Float) {
        if (alpha <= 0.02f || !::rafahMeshes.isInitialized) return
        GLES30.glUniform3f(unlitShader.uColor, r, g, b)
        GLES30.glUniform1f(unlitShader.uAlphaScale, alpha.coerceIn(0f, 1f))
        Matrix.setIdentityM(pelvisMat, 0)
        Matrix.translateM(pelvisMat, 0, x, y + 0.88f, z)
        Matrix.rotateM(pelvisMat, 0, yawDeg, 0f, 1f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, pelvisMat, 0)
        GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        rafahMeshes.pelvis.draw()
        // Tail silhouette
        Matrix.translateM(tempMat, 0, pelvisMat, 0, 0f, 0.04f, -0.18f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tempMat, 0)
        GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        rafahMeshes.tail.draw()
        // Digitigrade legs echo
        for (isRight in listOf(false, true)) {
            val side = if (isRight) -1f else 1f
            Matrix.translateM(upperMat, 0, pelvisMat, 0, side * RafahBuilder.HIP_X, -0.02f, 0f)
            Matrix.rotateM(upperMat, 0, if (isRight) -10f else -36f, 1f, 0f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, upperMat, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            if (isRight) rafahMeshes.rightThigh.draw() else rafahMeshes.leftThigh.draw()
            Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -RafahBuilder.THIGH_LEN, 0f)
            Matrix.rotateM(lowerMat, 0, if (isRight) 50f else 68f, 1f, 0f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, lowerMat, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            if (isRight) rafahMeshes.rightShin.draw() else rafahMeshes.leftShin.draw()
        }
        // Leaning chest + wolf head + glowing eyes
        Matrix.translateM(chestMat, 0, pelvisMat, 0, 0f, 0.11f, 0f)
        Matrix.rotateM(chestMat, 0, 24f, 1f, 0f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, chestMat, 0)
        GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        rafahMeshes.chest.draw()
        Matrix.translateM(headMat, 0, chestMat, 0, 0f, 0.78f, 0.06f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, headMat, 0)
        GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        rafahMeshes.head.draw()
        rafahMeshes.eyesRed.draw()
        // Arms silhouette trailing dynamically
        for (isRight in listOf(false, true)) {
            val side = if (isRight) -1f else 1f
            Matrix.translateM(upperMat, 0, chestMat, 0, side * 0.30f, 0.56f, 0.02f)
            Matrix.rotateM(upperMat, 0, if (isRight) -32f else 22f, 1f, 0f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, upperMat, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            if (isRight) rafahMeshes.rightUpperArm.draw() else rafahMeshes.leftUpperArm.draw()
            Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -0.34f, 0f)
            Matrix.rotateM(lowerMat, 0, -34f, 1f, 0f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, lowerMat, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            if (isRight) rafahMeshes.rightForearm.draw() else rafahMeshes.leftForearm.draw()
        }
    }

    private fun renderArticulatedHero() {
        if (skipHeroForFpv) return
        val p = heroAnimator.pose
        val inBattle = (phase == GamePhase.BATTLE || phase == GamePhase.BATTLE_INTRO)
        val inhale = sin(heroBreathPhase) * 0.5f + 0.5f
        val bankDeg = Math.toDegrees(heroBankRoll.toDouble()).toFloat()
        val yawDeg = Math.toDegrees(heroYaw.toDouble()).toFloat() + p.bodySpinDeg
        val fwdX = sin(heroYaw) * p.lungeForward
        val fwdZ = cos(heroYaw) * p.lungeForward

        val (dodgeAlpha, dodgeGhost) = ultraInstinctDodgeVisual(heroDodgeTimer)
        val isGhosting = dodgeAlpha < 0.99f
        if (isGhosting) {
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            GLES30.glDepthMask(false)
        }
        GLES30.glUniform3f(
            litShader.uTint,
            lerp(1f + heroGuardGlow * 0.35f, 0.78f, dodgeGhost),
            lerp(1f + heroGuardGlow * 0.25f, 0.95f, dodgeGhost),
            lerp(1f - heroGuardGlow * 0.1f, 1.32f, dodgeGhost),
        )
        GLES30.glUniform1f(litShader.uFlash, heroHitFlash)
        GLES30.glUniform1f(litShader.uEmissive, dodgeGhost * 0.65f)
        GLES30.glUniform1f(litShader.uAlpha, dodgeAlpha)

        // 1. PELVIS root with natural bounce, jump arc, lunge step, banking, and twist
        val worldScale = if (!inBattle && (worldZone == WorldZone.WORLD_MAP || worldZone == WorldZone.HIGHLAND_WORLD_MAP)) 0.72f else 1.0f
        val dodgeLeanDeg = dodgeGhost * 14f * heroDodgeLeanSign
        Matrix.setIdentityM(pelvisMat, 0)
        Matrix.translateM(
            pelvisMat,
            0,
            heroPos.x + fwdX + heroDodgeOffset.x,
            heroPos.y + heroDodgeOffset.y + (0.89f - p.pelvisDrop - heroLyingDropY + p.jumpHeight) * worldScale,
            heroPos.z + fwdZ + heroDodgeOffset.z,
        )
        if (worldScale != 1f) Matrix.scaleM(pelvisMat, 0, worldScale, worldScale, worldScale)
        Matrix.rotateM(pelvisMat, 0, yawDeg, 0f, 1f, 0f)
        if (heroLyingPitchDeg != 0f) Matrix.rotateM(pelvisMat, 0, heroLyingPitchDeg, 1f, 0f, 0f)
        if (p.bodyPitchSpinDeg != 0f) Matrix.rotateM(pelvisMat, 0, p.bodyPitchSpinDeg, 1f, 0f, 0f)
        Matrix.rotateM(pelvisMat, 0, bankDeg - p.pelvisTiltZ + heroDizzyRollDeg + dodgeLeanDeg, 0f, 0f, 1f)
        Matrix.rotateM(pelvisMat, 0, -p.pelvisTwist, 0f, 1f, 0f)
        uploadLitMatrix(pelvisMat)
        heroMeshes.pelvis.draw()

        // 2. BIOMECHANICAL LEGS (in OpenGL +Z fwd / +Y up: RIGHT = -X, LEFT = +X)
        for (isRight in listOf(false, true)) {
            val side = if (isRight) -1f else 1f
            val thighPitch = if (isRight) p.rThighPitch else p.lThighPitch
            val thighRoll = if (isRight) p.rThighRoll else p.lThighRoll
            val kneeBend = if (isRight) p.rKneeBend else p.lKneeBend
            Matrix.translateM(upperMat, 0, pelvisMat, 0, side * 0.125f, -0.02f, 0f)
            Matrix.rotateM(upperMat, 0, thighPitch, 1f, 0f, 0f)
            if (thighRoll != 0f) Matrix.rotateM(upperMat, 0, -thighRoll, 0f, 0f, 1f)
            uploadLitMatrix(upperMat)
            if (isRight) heroMeshes.rightThigh.draw() else heroMeshes.leftThigh.draw()

            Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -0.43f, 0f)
            Matrix.rotateM(lowerMat, 0, kneeBend, 1f, 0f, 0f)
            uploadLitMatrix(lowerMat)
            if (isRight) heroMeshes.rightShin.draw() else heroMeshes.leftShin.draw()
        }

        // 3. CHEST (real breathing expansion + damped combat twist/pitch/roll!)
        Matrix.translateM(chestMat, 0, pelvisMat, 0, 0f, 0.10f + inhale * 0.016f, 0f)
        Matrix.rotateM(chestMat, 0, -p.chestTwist, 0f, 1f, 0f)
        Matrix.rotateM(chestMat, 0, p.chestPitch, 1f, 0f, 0f)
        Matrix.rotateM(chestMat, 0, -p.chestRoll, 0f, 0f, 1f)
        val breathScaleXZ = 1f + inhale * (if (inBattle) 0.048f else 0.030f)
        Matrix.scaleM(chestMat, 0, breathScaleXZ, 1f + inhale * 0.018f, breathScaleXZ)
        uploadLitMatrix(chestMat)
        heroMeshes.chest.draw()

        // 4. HEAD (locked gaze on enemy during slashes + breathing nod)
        Matrix.translateM(headMat, 0, chestMat, 0, 0f, 0.56f, 0f)
        Matrix.rotateM(headMat, 0, -p.headYaw, 0f, 1f, 0f)
        Matrix.rotateM(headMat, 0, -p.chestPitch * 0.52f + p.headPitch, 1f, 0f, 0f)
        uploadLitMatrix(headMat)
        heroMeshes.head.draw()

        // 5. DIAGONAL BACK SCABBARD SHEATH (hero's RIGHT shoulder -X -> LEFT hip +X, clearing crimson cape!)
        val scabbardMat = FloatArray(16)
        Matrix.translateM(scabbardMat, 0, chestMat, 0, -0.22f, 0.58f, -0.29f)
        Matrix.rotateM(scabbardMat, 0, 38f, 0f, 0f, 1f)
        Matrix.rotateM(scabbardMat, 0, 10f, 1f, 0f, 0f)
        Matrix.scaleM(scabbardMat, 0, 0.92f, 0.90f, 0.92f)
        uploadLitMatrix(scabbardMat)
        heroMeshes.scabbard.draw()

        // 6. 5-SEGMENT PHYSICS CLOTH CAPE
        val capeParent = FloatArray(16)
        Matrix.translateM(capeParent, 0, chestMat, 0, 0f, 0.52f, -0.22f)
        for (i in 0 until HeroBuilder.CAPE_SEGMENTS) {
            val segMat = FloatArray(16)
            if (i == 0) {
                Matrix.rotateM(segMat, 0, capeParent, 0, Math.toDegrees(capeAngleX[i].toDouble()).toFloat(), 1f, 0f, 0f)
            } else {
                Matrix.translateM(segMat, 0, capeParent, 0, 0f, -0.245f, -0.01f)
                Matrix.rotateM(segMat, 0, Math.toDegrees((capeAngleX[i] - capeAngleX[i - 1] * 0.55f).toDouble()).toFloat(), 1f, 0f, 0f)
            }
            Matrix.rotateM(segMat, 0, Math.toDegrees(capeAngleZ[i].toDouble()).toFloat(), 0f, 0f, 1f)
            uploadLitMatrix(segMat)
            heroMeshes.capeSegments[i].draw()
            System.arraycopy(segMat, 0, capeParent, 0, 16)
        }

        // 7. LEFT ARM (+X side = hero's true LEFT off-hand arm!)
        Matrix.translateM(upperMat, 0, chestMat, 0, 0.37f, 0.44f + inhale * 0.012f, 0f)
        Matrix.rotateM(upperMat, 0, p.lShPitch, 1f, 0f, 0f)
        Matrix.rotateM(upperMat, 0, -p.lShRoll, 0f, 0f, 1f)
        uploadLitMatrix(upperMat)
        heroMeshes.leftUpperArm.draw()

        Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -0.31f, 0f)
        Matrix.rotateM(lowerMat, 0, -p.lElbowBend, 1f, 0f, 0f)
        uploadLitMatrix(lowerMat)
        heroMeshes.leftForearm.draw()

        // 8. RIGHT ARM (-X side = hero's true RIGHT sword arm!)
        Matrix.translateM(upperMat, 0, chestMat, 0, -0.37f, 0.44f + inhale * 0.012f, 0f)
        Matrix.rotateM(upperMat, 0, p.rShPitch, 1f, 0f, 0f)
        Matrix.rotateM(upperMat, 0, -p.rShRoll, 0f, 0f, 1f)
        uploadLitMatrix(upperMat)
        heroMeshes.rightUpperArm.draw()

        Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -0.31f, 0f)
        Matrix.rotateM(lowerMat, 0, -p.rElbowBend, 1f, 0f, 0f)
        uploadLitMatrix(lowerMat)
        heroMeshes.rightForearm.draw()

        // 9. BERSERKER GREATSWORD: sheathed over RIGHT shoulder, drawn into RIGHT hand!
        if (heroHasSword) {
            if (swordDrawnBlend < 0.45f) {
                Matrix.translateM(tempMat, 0, scabbardMat, 0, 0f, 0.28f, 0f)
                Matrix.rotateM(tempMat, 0, 180f, 0f, 0f, 1f)
                uploadLitMatrix(tempMat)
                heroMeshes.sword.draw()
            } else {
                Matrix.translateM(tempMat, 0, lowerMat, 0, -0.015f, -0.33f, 0.04f)
                Matrix.rotateM(tempMat, 0, p.swordPitch, 1f, 0f, 0f)
                Matrix.rotateM(tempMat, 0, -p.swordYaw, 0f, 1f, 0f)
                Matrix.rotateM(tempMat, 0, -p.swordRoll, 0f, 0f, 1f)
                uploadLitMatrix(tempMat)
                heroMeshes.sword.draw()
            }
        }

        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
        GLES30.glUniform1f(litShader.uAlpha, 1f)
        if (isGhosting) {
            GLES30.glDepthMask(true)
            GLES30.glDisable(GLES30.GL_BLEND)
        }
    }

    private fun renderMonsters() {
        val inBattle = inBattlePhase()
        if (inBattle) {
            if (isBossBattle) {
                drawGiantDryadBoss()
                GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
                GLES30.glUniform1f(litShader.uFlash, 0f)
                return
            }
            for (slot in battleEnemies) {
                val m = slot.entity
                val isDeadDefeatDraw = slot.deathTimer > 0f || m.defeatScale > 0.01f
                if (slot.isDefeated && !isDeadDefeatDraw) continue
                val meshes = monsterMeshes[m.archetype] ?: continue
                val mp = slot.pose
                val fade = (0.14f + 0.86f * mp.opacity.coerceIn(0f, 1f))
                val (eDodgeAlpha, eDodgeGhost) = if (!slot.isDefeated) ultraInstinctDodgeVisual(slot.dodgeTimer) else (1f to 0f)
                val eGhosting = eDodgeAlpha < 0.99f
                if (eGhosting) {
                    GLES30.glEnable(GLES30.GL_BLEND)
                    GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
                    GLES30.glDepthMask(false)
                }
                GLES30.glUniform3f(
                    litShader.uTint,
                    lerp(mp.tintR * fade, 0.78f, eDodgeGhost),
                    lerp(mp.tintG * fade, 0.95f, eDodgeGhost),
                    lerp(mp.tintB * fade, 1.32f, eDodgeGhost),
                )
                GLES30.glUniform1f(litShader.uAlpha, eDodgeAlpha)
                drawSingleMonster(
                    m = m,
                    meshes = meshes,
                    bob = mp.bodyBob + slot.airLiftY,
                    bodyPitch = mp.bodyPitch + if (slot.airLiftY > 0.2f) sin(globalTime * 16f) * 18f else 0f,
                    bodyRoll = mp.bodyRoll + if (slot.airLiftY > 0.2f) cos(globalTime * 14f) * 20f else 0f,
                    lunge = mp.lungeForward,
                    headPitch = mp.headPitch,
                    headYaw = mp.headYaw,
                    lPitch = mp.leftLimbPitch,
                    lYaw = mp.leftLimbYaw,
                    rPitch = mp.rightLimbPitch,
                    rYaw = mp.rightLimbYaw,
                    lbPitch = mp.leftBackLimbPitch,
                    rbPitch = mp.rightBackLimbPitch,
                    tailPitch = mp.tailPitch,
                    tailYaw = mp.tailYaw,
                    haloAngle = slot.haloAngle,
                    applyScale = m.defeatScale < 0.999f,
                    isDead = slot.deathTimer > 0f || slot.isDefeated,
                    dodgeOffset = slot.dodgeOffset,
                    emissive = eDodgeGhost * 0.65f,
                )
                if (eGhosting) {
                    GLES30.glUniform1f(litShader.uAlpha, 1f)
                    GLES30.glUniform1f(litShader.uEmissive, 0f)
                    GLES30.glDepthMask(true)
                    GLES30.glDisable(GLES30.GL_BLEND)
                }
            }
        } else if (worldZone == WorldZone.LABYRINTH || worldZone == WorldZone.CAVERN || worldZone == WorldZone.TEST_ROOM) {
            val activeList = when {
                cutsceneMode == CutsceneMode.LINA_RESCUE -> linaCutsceneMonsters
                worldZone == WorldZone.TEST_ROOM -> testRoomMonsters
                worldZone == WorldZone.CAVERN -> cavernMonsters
                else -> monsters
            }
            for (m in activeList) {
                if (!m.alive) continue
                val meshes = monsterMeshes[m.archetype] ?: continue
                val isWolfLike = (m.archetype == MonsterArchetype.STALKER || m.archetype == MonsterArchetype.SPECTRAL_WOLF)
                val stride = sin(m.animPhase * 1.15f) * (if (m.isAlert) 34f else 24f)
                val bob = when (m.archetype) {
                    MonsterArchetype.WRAITH -> 0.30f + sin(m.animPhase) * 0.14f
                    MonsterArchetype.ABYSSAL_BAT -> 0.65f + sin(m.animPhase * 2.1f) * 0.16f
                    MonsterArchetype.FROG_AGILE -> abs(sin(m.animPhase * 1.85f)) * 0.38f + 0.02f
                    MonsterArchetype.FROG_MAGIC_RES -> abs(sin(m.animPhase * 1.25f)) * 0.22f + 0.02f
                    MonsterArchetype.CAVE_CRAWLER -> abs(sin(m.animPhase * 2.2f)) * 0.04f + 0.02f
                    MonsterArchetype.STONE_GOLEM -> abs(sin(m.animPhase * 1.0f)) * 0.08f + 0.02f
                    MonsterArchetype.BRUTE -> abs(sin(m.animPhase * 1.15f)) * 0.07f + 0.02f
                    MonsterArchetype.STALKER, MonsterArchetype.SPECTRAL_WOLF -> abs(sin(m.animPhase * 1.15f)) * 0.09f + 0.03f
                    MonsterArchetype.DRYAD_CORE,
                    MonsterArchetype.DRYAD_LEFT_ARM,
                    MonsterArchetype.DRYAD_RIGHT_ARM,
                    MonsterArchetype.STRAW_DUMMY -> 0f
                }
                val isBat = m.archetype == MonsterArchetype.ABYSSAL_BAT
                val isCrawler = m.archetype == MonsterArchetype.CAVE_CRAWLER
                val isGolem = m.archetype == MonsterArchetype.STONE_GOLEM
                val bodyPitch = when {
                    isWolfLike -> sin(m.animPhase * 2.3f) * (if (m.isAlert) 4.0f else 2.5f)
                    isBat -> 10f + sin(m.animPhase * 2.1f) * 6f
                    else -> 0f
                }
                val bodyRoll = when {
                    isWolfLike -> cos(m.animPhase * 1.15f) * 3.2f
                    isCrawler -> sin(m.animPhase * 2.2f) * 5.0f
                    m.archetype == MonsterArchetype.BRUTE || isGolem -> sin(m.animPhase * 1.05f) * 4.2f
                    isBat -> cos(m.animPhase * 1.1f) * 6.0f
                    else -> 0f
                }
                val headDip = if (isWolfLike) 5f + sin(m.animPhase * 2.3f) * 6f else 0f
                if (m.alertRedTint > 0.05f) {
                    val rt = m.alertRedTint.coerceIn(0f, 1f)
                    GLES30.glUniform3f(litShader.uTint, lerp(1f, 1.55f, rt), lerp(1f, 0.38f, rt), lerp(1f, 0.32f, rt))
                    GLES30.glUniform1f(litShader.uEmissive, rt * 0.24f)
                } else if (m.archetype == MonsterArchetype.SPECTRAL_WOLF) {
                    GLES30.glUniform3f(litShader.uTint, 0.92f, 1.06f, 1.14f)
                } else if (isCrawler) {
                    GLES30.glUniform3f(litShader.uTint, 0.94f, 1.06f, 1.14f)
                } else if (isGolem) {
                    GLES30.glUniform3f(litShader.uTint, 0.92f, 1.02f, 1.12f)
                } else if (isBat) {
                    GLES30.glUniform3f(litShader.uTint, 1.08f, 0.90f, 1.14f)
                } else {
                    GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
                }
                drawSingleMonster(
                    m = m,
                    meshes = meshes,
                    bob = bob + m.alertJumpY,
                    bodyPitch = bodyPitch,
                    bodyRoll = bodyRoll,
                    lunge = 0f,
                    headPitch = headDip,
                    headYaw = sin(m.animPhase * 0.7f) * (if (isWolfLike) 10f else 6f),
                    lPitch = if (isWolfLike) stride else if (isBat) sin(m.animPhase * 2.1f) * 32f else -stride * 0.72f,
                    lYaw = if (isCrawler) -12f + sin(m.animPhase * 2.2f) * 10f else 0f,
                    rPitch = if (isWolfLike) -stride else if (isBat) sin(m.animPhase * 2.1f) * 32f else stride * 0.72f,
                    rYaw = if (isCrawler) 12f - sin(m.animPhase * 2.2f) * 10f else 0f,
                    // Diagonal trot on wolves (RF paired with LB, LF paired with RB), opposite legs on Brute/Golem!
                    lbPitch = if (isWolfLike) -stride * 0.90f else if (m.archetype == MonsterArchetype.BRUTE || isGolem) stride * 0.78f else if (isCrawler) sin(m.animPhase * 2.2f) * 14f else 24f + stride * 0.4f,
                    rbPitch = if (isWolfLike) stride * 0.90f else if (m.archetype == MonsterArchetype.BRUTE || isGolem) -stride * 0.78f else if (isCrawler) -sin(m.animPhase * 2.2f) * 14f else 24f - stride * 0.4f,
                    tailPitch = if (isWolfLike) 14f + sin(m.animPhase * 2.3f) * 7f else if (isCrawler) 14f + abs(sin(m.animPhase * 2.2f)) * 10f else 0f,
                    tailYaw = if (isWolfLike) sin(m.animPhase * 1.15f) * 26f else 0f,
                    haloAngle = globalTime * (if (isGolem) 66f else 48f),
                    applyScale = false,
                    isDead = false,
                )
                if (m.alertRedTint > 0.05f) {
                    GLES30.glUniform1f(litShader.uEmissive, 0f)
                }
            }
        }
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uFlash, 0f)
    }

    private fun drawGiantDryadBoss() {
        val core = battleEnemies.firstOrNull { it.entity.archetype == MonsterArchetype.DRYAD_CORE } ?: return
        val left = battleEnemies.firstOrNull { it.entity.archetype == MonsterArchetype.DRYAD_LEFT_ARM }
        val right = battleEnemies.firstOrNull { it.entity.archetype == MonsterArchetype.DRYAD_RIGHT_ARM }

        val coreAliveOrDying = !core.isDefeated || core.deathTimer > 0f || core.entity.defeatScale > 0.01f
        if (!coreAliveOrDying) return

        val cp = core.pose
        val m = core.entity
        val yawDeg = Math.toDegrees(m.yaw.toDouble()).toFloat()
        val flash = max(m.hitFlash, max(left?.entity?.hitFlash ?: 0f, right?.entity?.hitFlash ?: 0f))
        val cFade = 0.14f + 0.86f * cp.opacity.coerceIn(0f, 1f)
        GLES30.glUniform3f(litShader.uTint, cp.tintR * cFade, cp.tintG * cFade, cp.tintB * cFade)
        GLES30.glUniform1f(litShader.uFlash, flash)
        GLES30.glUniform1f(litShader.uEmissive, 0f)

        val lx = sin(m.yaw) * cp.lungeForward
        val lz = cos(m.yaw) * cp.lungeForward
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, m.pos.x + lx, m.pos.y + cp.bodyBob, m.pos.z + lz)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (cp.bodyPitch != 0f) Matrix.rotateM(modelMatrix, 0, cp.bodyPitch, 1f, 0f, 0f)
        if (cp.bodyRoll != 0f) Matrix.rotateM(modelMatrix, 0, cp.bodyRoll, 0f, 0f, 1f)
        val sc = m.defeatScale.coerceIn(0.001f, 1.0f)
        if (sc < 0.999f) Matrix.scaleM(modelMatrix, 0, sc, sc, sc)
        uploadLitMatrix(modelMatrix)
        dryadMeshes.trunkBody.draw()

        // Crown skull head attached to top of trunk
        drawChildXY(dryadMeshes.headCrown, 0f, 4.05f, 0f, cp.headPitch, cp.headYaw)

        // Independent Left Claw Root Arm
        if (left != null && (!left.isDefeated || left.deathTimer > 0f || left.entity.defeatScale > 0.01f)) {
            val lp = left.pose
            val lFade = 0.14f + 0.86f * lp.opacity.coerceIn(0f, 1f)
            GLES30.glUniform3f(litShader.uTint, lp.tintR * lFade, lp.tintG * lFade, lp.tintB * lFade)
            GLES30.glUniform1f(litShader.uFlash, left.entity.hitFlash)
            Matrix.translateM(tempMat, 0, modelMatrix, 0, -1.42f, 3.48f, 0f)
            if (lp.leftLimbYaw != 0f) Matrix.rotateM(tempMat, 0, lp.leftLimbYaw, 0f, 1f, 0f)
            if (lp.leftLimbPitch != 0f) Matrix.rotateM(tempMat, 0, lp.leftLimbPitch, 1f, 0f, 0f)
            val lsc = left.entity.defeatScale.coerceIn(0.001f, 1.0f)
            if (lsc < 0.999f) Matrix.scaleM(tempMat, 0, lsc, lsc, lsc)
            uploadLitMatrix(tempMat)
            dryadMeshes.leftRootArm.draw()
        }

        // Independent Right Claw Root Arm
        if (right != null && (!right.isDefeated || right.deathTimer > 0f || right.entity.defeatScale > 0.01f)) {
            val rp = right.pose
            val rFade = 0.14f + 0.86f * rp.opacity.coerceIn(0f, 1f)
            GLES30.glUniform3f(litShader.uTint, rp.tintR * rFade, rp.tintG * rFade, rp.tintB * rFade)
            GLES30.glUniform1f(litShader.uFlash, right.entity.hitFlash)
            Matrix.translateM(tempMat, 0, modelMatrix, 0, 1.42f, 3.48f, 0f)
            if (rp.rightLimbYaw != 0f) Matrix.rotateM(tempMat, 0, rp.rightLimbYaw, 0f, 1f, 0f)
            if (rp.rightLimbPitch != 0f) Matrix.rotateM(tempMat, 0, rp.rightLimbPitch, 1f, 0f, 0f)
            val rsc = right.entity.defeatScale.coerceIn(0.001f, 1.0f)
            if (rsc < 0.999f) Matrix.scaleM(tempMat, 0, rsc, rsc, rsc)
            uploadLitMatrix(tempMat)
            dryadMeshes.rightRootArm.draw()
        }
    }

    private fun drawSingleMonster(
        m: MonsterEntity,
        meshes: MonsterMeshes,
        bob: Float,
        bodyPitch: Float,
        bodyRoll: Float,
        lunge: Float,
        headPitch: Float,
        headYaw: Float,
        lPitch: Float,
        lYaw: Float,
        rPitch: Float,
        rYaw: Float,
        lbPitch: Float,
        rbPitch: Float,
        tailPitch: Float,
        tailYaw: Float,
        haloAngle: Float,
        applyScale: Boolean,
        isDead: Boolean,
        dodgeOffset: Vec3 = Vec3.ZERO,
        emissive: Float = 0f,
    ) {
        val yawDeg = Math.toDegrees(m.yaw.toDouble()).toFloat()
        GLES30.glUniform1f(litShader.uFlash, m.hitFlash)
        GLES30.glUniform1f(litShader.uEmissive, emissive)

        // Exact mathematical ground-plane lift so NO paw or foot can EVER sink beneath y = 0.0f!
        val groundLift = if (!isDead && abs(bodyPitch) < 42f) {
            val pRad = Math.toRadians(bodyPitch.toDouble()).toFloat()
            val cosP = cos(pRad)
            val sinP = sin(pRad)
            when (m.archetype) {
                MonsterArchetype.STALKER, MonsterArchetype.SPECTRAL_WOLF -> {
                    val lfRad = Math.toRadians((bodyPitch + lPitch).toDouble()).toFloat()
                    val rfRad = Math.toRadians((bodyPitch + rPitch).toDouble()).toFloat()
                    val lbRad = Math.toRadians((bodyPitch + lbPitch).toDouble()).toFloat()
                    val rbRad = Math.toRadians((bodyPitch + rbPitch).toDouble()).toFloat()
                    val fy = MonsterBuilder.WOLF_FRONT_HIP_Y * cosP - MonsterBuilder.WOLF_FRONT_HIP_Z * sinP
                    val by = MonsterBuilder.WOLF_BACK_HIP_Y * cosP - MonsterBuilder.WOLF_BACK_HIP_Z * sinP
                    val minPawY = minOf(
                        fy - MonsterBuilder.WOLF_FRONT_HIP_Y * cos(lfRad),
                        fy - MonsterBuilder.WOLF_FRONT_HIP_Y * cos(rfRad),
                        by - MonsterBuilder.WOLF_BACK_HIP_Y * cos(lbRad),
                        by - MonsterBuilder.WOLF_BACK_HIP_Y * cos(rbRad),
                    )
                    (-minPawY).coerceIn(0f, 0.45f)
                }
                MonsterArchetype.BRUTE -> {
                    val lbRad = Math.toRadians((bodyPitch + lbPitch).toDouble()).toFloat()
                    val rbRad = Math.toRadians((bodyPitch + rbPitch).toDouble()).toFloat()
                    val hy = MonsterBuilder.BRUTE_LEG_HIP_Y * cosP
                    val minFootY = minOf(
                        hy - MonsterBuilder.BRUTE_LEG_HIP_Y * cos(lbRad),
                        hy - MonsterBuilder.BRUTE_LEG_HIP_Y * cos(rbRad),
                    )
                    (-minFootY).coerceIn(0f, 0.40f)
                }
                MonsterArchetype.STONE_GOLEM -> {
                    val lbRad = Math.toRadians((bodyPitch + lbPitch).toDouble()).toFloat()
                    val rbRad = Math.toRadians((bodyPitch + rbPitch).toDouble()).toFloat()
                    val hy = MonsterBuilder.GOLEM_LEG_HIP_Y * cosP
                    val minFootY = minOf(
                        hy - MonsterBuilder.GOLEM_LEG_HIP_Y * cos(lbRad),
                        hy - MonsterBuilder.GOLEM_LEG_HIP_Y * cos(rbRad),
                    )
                    (-minFootY).coerceIn(0f, 0.42f)
                }
                else -> 0f
            }
        } else 0f

        val lx = sin(m.yaw) * lunge
        val lz = cos(m.yaw) * lunge
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, m.pos.x + lx + dodgeOffset.x, m.pos.y + bob + groundLift + dodgeOffset.y, m.pos.z + lz + dodgeOffset.z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (bodyPitch != 0f) Matrix.rotateM(modelMatrix, 0, bodyPitch, 1f, 0f, 0f)
        if (bodyRoll != 0f) Matrix.rotateM(modelMatrix, 0, bodyRoll, 0f, 0f, 1f)
        if (applyScale) {
            Matrix.scaleM(modelMatrix, 0, m.defeatScale, m.defeatScale, m.defeatScale)
        }
        uploadLitMatrix(modelMatrix)
        meshes.body.draw()

        when (m.archetype) {
            MonsterArchetype.STALKER, MonsterArchetype.SPECTRAL_WOLF -> {
                drawChildXY(meshes.head, 0f, 1.15f, 0.50f, headPitch, headYaw)
                drawChildXY(meshes.leftLimb, -MonsterBuilder.WOLF_FRONT_HIP_X, MonsterBuilder.WOLF_FRONT_HIP_Y, MonsterBuilder.WOLF_FRONT_HIP_Z, lPitch, lYaw)
                drawChildXY(meshes.rightLimb, MonsterBuilder.WOLF_FRONT_HIP_X, MonsterBuilder.WOLF_FRONT_HIP_Y, MonsterBuilder.WOLF_FRONT_HIP_Z, rPitch, rYaw)
                meshes.leftBackLimb?.let {
                    drawChildXY(it, -MonsterBuilder.WOLF_BACK_HIP_X, MonsterBuilder.WOLF_BACK_HIP_Y, MonsterBuilder.WOLF_BACK_HIP_Z, lbPitch, 0f)
                }
                meshes.rightBackLimb?.let {
                    drawChildXY(it, MonsterBuilder.WOLF_BACK_HIP_X, MonsterBuilder.WOLF_BACK_HIP_Y, MonsterBuilder.WOLF_BACK_HIP_Z, rbPitch, 0f)
                }
                meshes.tail?.let {
                    drawChildXY(it, 0f, 0.90f, -0.58f, tailPitch, tailYaw)
                }
            }
            MonsterArchetype.BRUTE -> {
                drawChildXY(meshes.head, 0f, 1.92f, 0.08f, headPitch, headYaw)
                drawChildXY(meshes.leftLimb, -0.74f, 1.60f, 0.05f, lPitch - 10f, lYaw)
                drawChildXY(meshes.rightLimb, 0.74f, 1.60f, 0.05f, rPitch - 10f, rYaw)
                meshes.leftBackLimb?.let {
                    drawChildXY(it, -MonsterBuilder.BRUTE_LEG_HIP_X, MonsterBuilder.BRUTE_LEG_HIP_Y, 0f, lbPitch, 0f)
                }
                meshes.rightBackLimb?.let {
                    drawChildXY(it, MonsterBuilder.BRUTE_LEG_HIP_X, MonsterBuilder.BRUTE_LEG_HIP_Y, 0f, rbPitch, 0f)
                }
            }
            MonsterArchetype.WRAITH -> {
                drawChildXY(meshes.head, 0f, 1.80f, 0f, headPitch, headYaw)
                drawChildXY(meshes.leftLimb, -0.46f, 1.46f, 0.06f, lPitch, lYaw)
                drawChildXY(meshes.rightLimb, 0.46f, 1.46f, 0.06f, rPitch, rYaw)
                meshes.leftBackLimb?.let {
                    drawChildXY(it, -0.24f, 0.40f, -0.06f, lbPitch, 0f)
                }
                meshes.rightBackLimb?.let {
                    drawChildXY(it, 0.24f, 0.40f, -0.06f, rbPitch, 0f)
                }
                meshes.accent?.let {
                    Matrix.translateM(tempMat, 0, modelMatrix, 0, 0f, 1.96f, -0.26f)
                    Matrix.rotateM(tempMat, 0, haloAngle, 0f, 0f, 1f)
                    uploadLitMatrix(tempMat)
                    it.draw()
                }
            }
            MonsterArchetype.CAVE_CRAWLER -> {
                drawChildXY(meshes.head, 0f, 0.62f, 0.48f, headPitch, headYaw)
                drawChildXY(meshes.leftLimb, -0.58f, 0.60f, 0.30f, lPitch, lYaw)
                drawChildXY(meshes.rightLimb, 0.58f, 0.60f, 0.30f, rPitch, rYaw)
                meshes.leftBackLimb?.let {
                    drawChildXY(it, -0.52f, MonsterBuilder.CRAWLER_LEG_HIP_Y, 0.0f, lbPitch, 0f)
                }
                meshes.rightBackLimb?.let {
                    drawChildXY(it, 0.52f, MonsterBuilder.CRAWLER_LEG_HIP_Y, 0.0f, rbPitch, 0f)
                }
                meshes.tail?.let {
                    drawChildXY(it, 0f, 0.68f, -0.46f, tailPitch, tailYaw)
                }
            }
            MonsterArchetype.STONE_GOLEM -> {
                drawChildXY(meshes.head, 0f, 2.22f, 0.04f, headPitch, headYaw)
                drawChildXY(meshes.leftLimb, -0.86f, 1.78f, 0.04f, lPitch - 8f, lYaw)
                drawChildXY(meshes.rightLimb, 0.86f, 1.78f, 0.04f, rPitch - 8f, rYaw)
                meshes.leftBackLimb?.let {
                    drawChildXY(it, -MonsterBuilder.GOLEM_LEG_HIP_X, MonsterBuilder.GOLEM_LEG_HIP_Y, 0f, lbPitch, 0f)
                }
                meshes.rightBackLimb?.let {
                    drawChildXY(it, MonsterBuilder.GOLEM_LEG_HIP_X, MonsterBuilder.GOLEM_LEG_HIP_Y, 0f, rbPitch, 0f)
                }
                meshes.accent?.let {
                    Matrix.translateM(tempMat, 0, modelMatrix, 0, 0f, 1.98f, -0.42f)
                    Matrix.rotateM(tempMat, 0, haloAngle, 0f, 0f, 1f)
                    uploadLitMatrix(tempMat)
                    it.draw()
                }
            }
            MonsterArchetype.ABYSSAL_BAT -> {
                drawChildXY(meshes.head, 0f, 1.02f, 0.08f, headPitch, headYaw)
                // Bat wings flap dramatically around Z axis (mapped from lPitch/rPitch!)
                Matrix.translateM(tempMat, 0, modelMatrix, 0, -0.22f, 0.82f, 0.04f)
                if (lYaw != 0f) Matrix.rotateM(tempMat, 0, lYaw, 0f, 1f, 0f)
                Matrix.rotateM(tempMat, 0, lPitch, 0f, 0f, 1f)
                uploadLitMatrix(tempMat)
                meshes.leftLimb.draw()

                Matrix.translateM(tempMat, 0, modelMatrix, 0, 0.22f, 0.82f, 0.04f)
                if (rYaw != 0f) Matrix.rotateM(tempMat, 0, rYaw, 0f, 1f, 0f)
                Matrix.rotateM(tempMat, 0, -rPitch, 0f, 0f, 1f)
                uploadLitMatrix(tempMat)
                meshes.rightLimb.draw()

                meshes.leftBackLimb?.let { drawChildXY(it, -0.14f, 0.14f, -0.04f, lbPitch, 0f) }
                meshes.rightBackLimb?.let { drawChildXY(it, 0.14f, 0.14f, -0.04f, rbPitch, 0f) }
                meshes.tail?.let { drawChildXY(it, 0f, 0.20f, -0.16f, tailPitch, tailYaw) }
            }
            MonsterArchetype.FROG_AGILE,
            MonsterArchetype.FROG_MAGIC_RES -> {
                drawChildXY(meshes.head, 0f, 0.56f, 0.24f, headPitch, headYaw)
                drawChildXY(meshes.leftLimb, -0.34f, 0.38f, 0.24f, lPitch, lYaw)
                drawChildXY(meshes.rightLimb, 0.34f, 0.38f, 0.24f, rPitch, rYaw)
                meshes.leftBackLimb?.let { drawChildXY(it, -0.36f, MonsterBuilder.FROG_HIP_Y, -0.22f, lbPitch, 0f) }
                meshes.rightBackLimb?.let { drawChildXY(it, 0.36f, MonsterBuilder.FROG_HIP_Y, -0.22f, rbPitch, 0f) }
                meshes.accent?.let {
                    Matrix.translateM(tempMat, 0, modelMatrix, 0, 0f, 0.92f, 0f)
                    Matrix.rotateM(tempMat, 0, haloAngle, 0f, 1f, 0f)
                    uploadLitMatrix(tempMat)
                    it.draw()
                }
            }
            MonsterArchetype.STRAW_DUMMY -> {
                drawChildXY(meshes.head, 0f, 1.92f, 0f, headPitch, headYaw)
                drawChildXY(meshes.leftLimb, -0.66f, 1.62f, 0f, lPitch, lYaw)
                drawChildXY(meshes.rightLimb, 0.66f, 1.62f, 0f, rPitch, rYaw)
                meshes.accent?.let {
                    Matrix.translateM(tempMat, 0, modelMatrix, 0, 0f, 2.86f, 0f)
                    Matrix.rotateM(tempMat, 0, haloAngle, 0f, 1f, 0f)
                    uploadLitMatrix(tempMat)
                    it.draw()
                }
            }
            MonsterArchetype.DRYAD_CORE,
            MonsterArchetype.DRYAD_LEFT_ARM,
            MonsterArchetype.DRYAD_RIGHT_ARM -> Unit
        }
    }

    private fun drawChildXY(mesh: GpuMesh, x: Float, y: Float, z: Float, pitchDeg: Float, yawDeg: Float) {
        Matrix.translateM(tempMat, 0, modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(tempMat, 0, yawDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(tempMat, 0, pitchDeg, 1f, 0f, 0f)
        uploadLitMatrix(tempMat)
        mesh.draw()
    }

    private fun renderStealthIndicators() {
        if (worldZone != WorldZone.LABYRINTH) return
        if (phase != GamePhase.EXPLORE && phase != GamePhase.TITLE) return
        for (m in monsters) {
            if (!m.alive) continue
            val yawDeg = Math.toDegrees(m.yaw.toDouble()).toFloat()

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, m.pos.x, 0.02f, m.pos.z)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, m.archetype.visionRange, 1f, m.archetype.visionRange)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            if (m.isAlert) {
                GLES30.glUniform3f(unlitShader.uColor, 1.0f, 0.25f, 0.22f)
                GLES30.glUniform1f(unlitShader.uAlphaScale, 0.85f + sin(globalTime * 10f) * 0.2f)
            } else {
                GLES30.glUniform3f(unlitShader.uColor, 1.0f, 0.78f, 0.42f)
                GLES30.glUniform1f(unlitShader.uAlphaScale, 0.46f)
            }
            envMeshes.visionCone.draw()

            if (!m.isAlert) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, m.pos.x, 0.03f, m.pos.z)
                Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
                val pulse = 1f + sin(globalTime * 4f + m.id) * 0.08f
                Matrix.scaleM(modelMatrix, 0, pulse, 1f, pulse)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
                GLES30.glUniform3f(unlitShader.uColor, 0.35f, 0.92f, 0.58f)
                GLES30.glUniform1f(unlitShader.uAlphaScale, 0.70f)
                envMeshes.backstabArc.draw()
            }
        }
    }

    private fun renderEnemyOverheadMarks() {
        val camFaceYaw = Math.toDegrees(yawFromDir(camPos.x - heroPos.x, camPos.z - heroPos.z).toDouble()).toFloat()
        if (inBattlePhase()) {
            // Orbiting golden stun stars above enemies stunned by Lina's dropkick!
            for (slot in battleEnemies) {
                if (slot.isDefeated || slot.stunTurns <= 0) continue
                val baseY = (if (slot.isBossCore) 4.4f else 2.45f) + slot.airLiftY
                val px = slot.entity.pos.x
                val pz = slot.entity.pos.z
                for (i in 0 until 3) {
                    val ang = globalTime * 6.2f + i * (2f * PI.toFloat() / 3f)
                    drawUnlitEffect(
                        mesh = envMeshes.emberShard,
                        x = px + cos(ang) * 0.62f,
                        y = baseY + sin(ang * 2f) * 0.08f,
                        z = pz + sin(ang) * 0.62f,
                        rotYDeg = globalTime * 210f + i * 60f,
                        sx = 1.9f, sy = 1.9f, sz = 1.9f,
                        r = 1.0f, g = 0.88f, b = 0.24f,
                        alpha = 0.96f,
                    )
                }
            }
            return
        }
        if (worldZone != WorldZone.LABYRINTH && worldZone != WorldZone.CAVERN && worldZone != WorldZone.TEST_ROOM) return
        val activeList = when (worldZone) {
            WorldZone.CAVERN -> cavernMonsters
            WorldZone.TEST_ROOM -> testRoomMonsters
            else -> monsters
        }
        for (m in activeList) {
            if (!m.alive) continue
            val yawToCam = Math.toDegrees(yawFromDir(camPos.x - m.pos.x, camPos.z - m.pos.z).toDouble()).toFloat()
            val headBaseY = (if (m.archetype == MonsterArchetype.ABYSSAL_BAT) 2.5f else 2.15f) + m.alertJumpY
            if (m.alertPopTimer > 0f) {
                val pop = sin(((1f - m.alertPopTimer / FieldChaseRules.ALERT_POP_DURATION_SEC).coerceIn(0f, 1f)) * PI.toFloat()).coerceAtLeast(0.45f)
                val alpha = (m.alertPopTimer * 2.2f).coerceIn(0f, 1f)
                // Crisp exclamation mark '!' (tall red/amber bar + lower dot) billboarded toward camera
                drawUnlitEffect(
                    mesh = envMeshes.emberShard,
                    x = m.pos.x, y = headBaseY + 0.52f, z = m.pos.z,
                    rotYDeg = yawToCam,
                    sx = 1.6f * pop, sy = 5.4f * pop, sz = 1.2f,
                    r = 1.0f, g = 0.22f, b = 0.16f, alpha = alpha,
                )
                drawUnlitEffect(
                    mesh = envMeshes.emberShard,
                    x = m.pos.x, y = headBaseY + 0.12f, z = m.pos.z,
                    rotYDeg = yawToCam,
                    sx = 1.6f * pop, sy = 1.6f * pop, sz = 1.2f,
                    r = 1.0f, g = 0.86f, b = 0.25f, alpha = alpha,
                )
            } else if (m.deaggroTimer > 0f) {
                val alpha = (m.deaggroTimer * 2.0f).coerceIn(0f, 1f)
                // Crisp cyan de-aggro '?' mark (angled top curve + vertical stem + dot) when leash breaks
                val rx = cos(Math.toRadians(camFaceYaw.toDouble())).toFloat()
                val rz = -sin(Math.toRadians(camFaceYaw.toDouble())).toFloat()
                drawUnlitEffect(
                    mesh = envMeshes.emberShard,
                    x = m.pos.x, y = headBaseY + 0.68f, z = m.pos.z,
                    rotYDeg = yawToCam,
                    sx = 2.8f, sy = 1.2f, sz = 1.1f,
                    r = 0.45f, g = 0.92f, b = 1.0f, alpha = alpha,
                )
                drawUnlitEffect(
                    mesh = envMeshes.emberShard,
                    x = m.pos.x + rx * 0.10f, y = headBaseY + 0.48f, z = m.pos.z + rz * 0.10f,
                    rotYDeg = yawToCam,
                    sx = 1.3f, sy = 2.2f, sz = 1.1f,
                    r = 0.45f, g = 0.92f, b = 1.0f, alpha = alpha,
                )
                drawUnlitEffect(
                    mesh = envMeshes.emberShard,
                    x = m.pos.x, y = headBaseY + 0.16f, z = m.pos.z,
                    rotYDeg = yawToCam,
                    sx = 1.3f, sy = 1.3f, sz = 1.1f,
                    r = 0.78f, g = 0.98f, b = 1.0f, alpha = alpha,
                )
            }
        }
    }

    private fun renderHeroSlashAndRing() {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, heroPos.x, 0.02f, heroPos.z)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        GLES30.glUniform3f(unlitShader.uColor, 1f, 0.78f, 0.38f)
        GLES30.glUniform1f(unlitShader.uAlphaScale, if (stats.isGuarding) 0.95f else 0.42f)
        envMeshes.heroRing.draw()

        // Rafah ground ring + emerald Esmeralda blade smear arcs + crimson claw slashes + emerald pillar!
        if (inBattlePhase() && rafahInBattle) {
            drawUnlitEffect(
                mesh = envMeshes.heroRing,
                x = rafahPos.x + rafahDodgeOffset.x, y = 0.02f, z = rafahPos.z + rafahDodgeOffset.z,
                sx = if (rafahDefBuffTurns > 0) 1.18f else 1.06f, sy = 1f, sz = if (rafahDefBuffTurns > 0) 1.18f else 1.06f,
                r = if (rafahRedEyes) 1.0f else 0.12f, g = if (rafahRedEyes) 0.16f else 0.94f, b = if (rafahRedEyes) 0.20f else 0.56f,
                alpha = if (rafahDefBuffTurns > 0 || rafahRedEyes) 0.90f else 0.48f,
            )
        }
        if (rafahAxeSmearTimer > 0.02f) {
            val a = (rafahAxeSmearTimer / 0.72f).coerceIn(0f, 1f)
            // Outer emerald aura arc
            drawUnlitEffect(
                mesh = envMeshes.slashArc,
                x = rafahAxeSmearPos.x, y = rafahAxeSmearPos.y - 0.05f, z = rafahAxeSmearPos.z,
                rotYDeg = rafahAxeSmearYaw - 10f, rotXDeg = rafahAxeSmearTiltX - 4f,
                sx = rafahAxeSmearScale * 1.18f, sy = rafahAxeSmearScale * 0.86f, sz = rafahAxeSmearScale * 1.18f,
                r = 0.04f, g = 0.72f, b = 0.40f, alpha = a * 0.56f,
            )
            // Main sweeping emerald blade smear
            drawUnlitEffect(
                mesh = envMeshes.slashArc,
                x = rafahAxeSmearPos.x, y = rafahAxeSmearPos.y, z = rafahAxeSmearPos.z,
                rotYDeg = rafahAxeSmearYaw, rotXDeg = rafahAxeSmearTiltX,
                sx = rafahAxeSmearScale * 1.06f, sy = rafahAxeSmearScale * 0.76f, sz = rafahAxeSmearScale * 1.06f,
                r = 0.10f, g = 0.99f, b = 0.58f, alpha = a * 0.96f,
            )
            // Razor-hot white-mint cutting edge core
            drawUnlitEffect(
                mesh = envMeshes.slashArc,
                x = rafahAxeSmearPos.x, y = rafahAxeSmearPos.y + 0.08f, z = rafahAxeSmearPos.z,
                rotYDeg = rafahAxeSmearYaw + 10f, rotXDeg = rafahAxeSmearTiltX + 6f,
                sx = rafahAxeSmearScale * 0.90f, sy = rafahAxeSmearScale * 0.60f, sz = rafahAxeSmearScale * 0.90f,
                r = 0.86f, g = 1.0f, b = 0.92f, alpha = a * 0.90f,
            )
        }
        if (rafahClawFxTimer > 0.02f) {
            val a = (rafahClawFxTimer / 0.74f).coerceIn(0f, 1f)
            val rotBias = when (rafahClawFxComboIdx) {
                0 -> 36f
                1 -> -38f
                else -> 0f
            }
            // Wide triple-claw crimson slash trails across target
            for (k in -1..1) {
                val laneY = k * 0.24f
                val laneYaw = k * 11f
                drawUnlitEffect(
                    mesh = envMeshes.slashArc,
                    x = rafahClawFxPos.x, y = rafahClawFxPos.y + laneY, z = rafahClawFxPos.z,
                    rotYDeg = rafahClawFxYaw + laneYaw, rotXDeg = 38f + rotBias * 0.45f,
                    sx = 2.20f, sy = 1.85f, sz = 2.20f,
                    r = 1.0f, g = 0.06f, b = 0.14f, alpha = a * 0.94f,
                )
            }
            // White-pink razor core streak
            drawUnlitEffect(
                mesh = envMeshes.slashArc,
                x = rafahClawFxPos.x, y = rafahClawFxPos.y + 0.14f, z = rafahClawFxPos.z,
                rotYDeg = rafahClawFxYaw + 18f, rotXDeg = -42f + rotBias * 0.42f,
                sx = 2.08f, sy = 1.72f, sz = 2.08f,
                r = 1.0f, g = 0.90f, b = 0.86f, alpha = a * 0.88f,
            )
        }
        if (rafahEmeraldPillarTimer > 0.02f) {
            val p = (rafahEmeraldPillarTimer / 1.45f).coerceIn(0f, 1f)
            drawUnlitEffect(
                mesh = worldCavernMeshes.worldBeaconRing,
                x = rafahEmeraldPillarPos.x, y = 0.15f + (1f - p) * 2.8f, z = rafahEmeraldPillarPos.z,
                rotYDeg = globalTime * 310f, rotXDeg = 0f,
                sx = 3.2f + (1f - p) * 1.6f, sy = 7.4f, sz = 3.2f + (1f - p) * 1.6f,
                r = 0.12f, g = 0.98f, b = 0.58f, alpha = p * 0.90f,
            )
        }
        if (rafahRoarFxTimer > 0.02f) {
            val p = (rafahRoarFxTimer / 1.35f).coerceIn(0f, 1f)
            drawUnlitEffect(
                mesh = envMeshes.waveRing,
                x = rafahPos.x, y = 1.15f, z = rafahPos.z,
                rotYDeg = globalTime * 220f, rotXDeg = 12f,
                sx = 1.2f + (1f - p) * 3.0f, sy = 1.2f, sz = 1.2f + (1f - p) * 3.0f,
                r = 0.16f, g = 0.98f, b = 0.60f, alpha = p * 0.86f,
            )
        }

        // Lina's crimson-gold magical ground ring, weapon summon/dismiss aura & scissor slash ribbon!
        val showLinaFx = (linaJoined && worldZone != WorldZone.BEACH) || cutsceneMode == CutsceneMode.LINA_RESCUE || (inBattlePhase() && linaInBattle)
        if (showLinaFx) {
            if (inBattlePhase() && linaInBattle) {
                drawUnlitEffect(
                    mesh = envMeshes.heroRing,
                    x = linaPos.x + linaDodgeOffset.x, y = 0.02f, z = linaPos.z + linaDodgeOffset.z,
                    sx = if (linaDefBuffTurns > 0) 1.05f else 0.90f, sy = 1f, sz = if (linaDefBuffTurns > 0) 1.05f else 0.90f,
                    r = 1.0f, g = if (linaDefBuffTurns > 0) 0.78f else 0.36f, b = if (linaDefBuffTurns > 0) 0.28f else 0.48f,
                    alpha = if (linaDefBuffTurns > 0) 0.88f else 0.40f,
                )
            }
            if (linaWeaponFxTimer > 0.02f || (linaWeaponSummon in 0.04f..0.96f)) {
                val fxT = (linaWeaponFxTimer / 0.72f).coerceIn(0f, 1f)
                val ringScale = if (linaWeaponFxMode >= 0) lerp(0.35f, 1.55f, 1f - fxT) else lerp(1.45f, 0.25f, 1f - fxT)
                val fxAlpha = (fxT * 0.92f + if (linaWeaponSummon in 0.04f..0.96f) 0.45f else 0f).coerceAtMost(0.95f)
                drawUnlitEffect(
                    mesh = worldCavernMeshes.worldBeaconRing,
                    x = linaWeaponHandWorld.x, y = linaWeaponHandWorld.y, z = linaWeaponHandWorld.z,
                    rotYDeg = globalTime * 360f, rotXDeg = 72f,
                    sx = ringScale * 0.55f, sy = ringScale * 0.55f, sz = ringScale * 0.55f,
                    r = 1.0f, g = 0.82f, b = 0.32f, alpha = fxAlpha,
                )
                drawUnlitEffect(
                    mesh = worldCavernMeshes.worldBeaconRing,
                    x = linaWeaponHandWorld.x, y = linaWeaponHandWorld.y, z = linaWeaponHandWorld.z,
                    rotYDeg = -globalTime * 290f, rotXDeg = 18f,
                    sx = ringScale * 0.38f, sy = ringScale * 0.38f, sz = ringScale * 0.38f,
                    r = 1.0f, g = 0.26f, b = 0.38f, alpha = fxAlpha * 0.85f,
                )
            }
            if (linaSlashArcVis > 0.02f) {
                val lYaw = Math.toDegrees(linaYaw.toDouble()).toFloat()
                val sv = linaSlashArcVis.coerceAtMost(1f)
                drawUnlitEffect(
                    mesh = envMeshes.slashArc,
                    x = linaPos.x, y = linaPos.y + 1.12f, z = linaPos.z,
                    rotYDeg = lYaw - 28f - (1f - sv) * 95f, rotXDeg = 18f, rotZDeg = 22f,
                    sx = 1.12f + (1f - sv) * 0.42f, sy = 1f, sz = 1.12f + (1f - sv) * 0.42f,
                    r = 1.0f, g = 0.84f, b = 0.36f, alpha = sv * 0.92f,
                )
                drawUnlitEffect(
                    mesh = envMeshes.slashArc,
                    x = linaPos.x, y = linaPos.y + 1.08f, z = linaPos.z,
                    rotYDeg = lYaw + 28f + (1f - sv) * 95f, rotXDeg = -18f, rotZDeg = -22f,
                    sx = 1.04f + (1f - sv) * 0.38f, sy = 1f, sz = 1.04f + (1f - sv) * 0.38f,
                    r = 1.0f, g = 0.24f, b = 0.34f, alpha = sv * 0.80f,
                )
            }
        }

        if (heroSlashVisible > 0.02f) {
            val sv = heroAnimator.slashVisualFor(heroActiveSlashMove)
            val vis = heroSlashVisible.coerceAtMost(1f)
            val baseYaw = Math.toDegrees(heroYaw.toDouble()).toFloat() - sv.yawOffsetDeg - (1f - vis) * sv.sweepSpeedDeg
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, heroPos.x, heroPos.y + sv.height, heroPos.z)
            Matrix.rotateM(modelMatrix, 0, baseYaw, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, sv.tiltXDeg, 1f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, -sv.rollZDeg, 0f, 0f, 1f)
            val s = sv.scale * (0.88f + (1f - vis) * 0.42f)
            Matrix.scaleM(modelMatrix, 0, s, 1f, s)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            val col = heroSlashColorOverride ?: Triple(sv.r, sv.g, sv.b)
            GLES30.glUniform3f(unlitShader.uColor, col.first, col.second, col.third)
            GLES30.glUniform1f(unlitShader.uAlphaScale, vis)
            envMeshes.slashArc.draw()

            // Echo trail ribbon for sweeping power on Whirlwind / Critical hits
            if (heroActiveSlashMove == HeroAnimMove.SPECIAL_WHIRLWIND ||
                heroActiveSlashMove == HeroAnimMove.CRIT_HEAVY_CROSS ||
                heroActiveSlashMove == HeroAnimMove.CRIT_OVERHEAD_SLAM
            ) {
                Matrix.rotateM(modelMatrix, 0, -48f, 0f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, 1.16f, 1f, 1.16f)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
                val echo = heroSlashColorOverride ?: Triple(1.0f, 0.85f, 0.55f)
                GLES30.glUniform3f(unlitShader.uColor, echo.first, echo.second, echo.third)
                GLES30.glUniform1f(unlitShader.uAlphaScale, vis * 0.52f)
                envMeshes.slashArc.draw()
            }
        }

        // Pulsing multi-enemy targeting reticle + Grandia 2 HD floating 3D golden arrow above the selected enemy!
        if (inBattlePhase() && battleFlow != BattleFlowState.OUTCOME_WIN) {
            selectedEnemySlot()?.takeIf { !it.isDefeated }?.let { target ->
                val pulse = 1.0f + sin(globalTime * 5.2f) * 0.07f
                val isCharging = target.isChargingAct
                val r = 1.0f
                val g = if (isCharging) 0.28f else 0.78f
                val b = if (isCharging) 0.22f else 0.30f
                drawUnlitEffect(
                    mesh = envMeshes.targetReticle,
                    x = target.entity.pos.x,
                    y = target.entity.pos.y + 0.03f,
                    z = target.entity.pos.z,
                    rotYDeg = globalTime * 42f,
                    sx = pulse * (target.entity.archetype.hitRadius / 0.85f).coerceIn(0.95f, 1.38f),
                    sy = 1f,
                    sz = pulse * (target.entity.archetype.hitRadius / 0.85f).coerceIn(0.95f, 1.38f),
                    r = r, g = g, b = b,
                    alpha = 0.88f,
                )
                val arrowBaseH = when (target.entity.archetype) {
                    MonsterArchetype.DRYAD_CORE -> 4.85f
                    MonsterArchetype.DRYAD_LEFT_ARM, MonsterArchetype.DRYAD_RIGHT_ARM -> 3.4f
                    MonsterArchetype.BRUTE -> 3.15f
                    MonsterArchetype.WRAITH -> 2.75f
                    else -> 2.25f
                }
                val arrowBob = sin(globalTime * 6.0f) * 0.22f
                drawUnlitEffect(
                    mesh = beachLifeMeshes.targetArrow,
                    x = target.entity.pos.x,
                    y = target.entity.pos.y + arrowBaseH + arrowBob,
                    z = target.entity.pos.z,
                    rotYDeg = globalTime * 115f,
                    sx = 1.0f + sin(globalTime * 5f) * 0.06f,
                    sy = 1.0f,
                    sz = 1.0f + sin(globalTime * 5f) * 0.06f,
                    r = if (isCharging) 1.0f else 1.0f,
                    g = if (isCharging) 0.38f else 0.86f,
                    b = if (isCharging) 0.22f else 0.30f,
                    alpha = 0.96f,
                )
            }
        }

        // Per-enemy crimson strike ribbons so incoming attacks pop dramatically in 3D space!
        for (slot in battleEnemies) {
            if (slot.slashVisible > 0.02f) {
                val vis = slot.slashVisible.coerceAtMost(1f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, slot.entity.pos.x, slot.entity.pos.y + 1.18f, slot.entity.pos.z)
                Matrix.rotateM(modelMatrix, 0, Math.toDegrees(slot.entity.yaw.toDouble()).toFloat() + (1f - vis) * -110f, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, 22f, 0f, 0f, 1f)
                val s = 1.08f + (1f - vis) * 0.35f
                Matrix.scaleM(modelMatrix, 0, s, 1f, s)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
                GLES30.glUniform3f(unlitShader.uColor, 1.0f, 0.28f, 0.22f)
                GLES30.glUniform1f(unlitShader.uAlphaScale, vis * 0.88f)
                envMeshes.slashArc.draw()
            }
        }
    }

    private fun colorTriple(hex: Long): Triple<Float, Float, Float> = Triple(
        ((hex shr 16) and 0xFF) / 255f,
        ((hex shr 8) and 0xFF) / 255f,
        (hex and 0xFF) / 255f,
    )

    private fun chargeColorForSkill(skill: SkillDef?, action: BattleAction?): Triple<Float, Float, Float> {
        if (skill != null && skill.elements.isNotEmpty()) return colorTriple(skill.elements.first().colorHex)
        return when {
            action == BattleAction.CRITICAL -> Triple(1.0f, 0.36f, 0.22f)
            skill?.resource == SkillResource.SP || action == BattleAction.SPECIAL -> Triple(1.0f, 0.72f, 0.26f)
            skill?.resource == SkillResource.MP || action == BattleAction.MAGIC -> Triple(0.45f, 0.88f, 1.0f)
            else -> Triple(0.95f, 0.80f, 0.42f)
        }
    }

    private fun chargeColorForHero(): Triple<Float, Float, Float> =
        chargeColorForSkill(heroQueuedSkill, heroQueuedAction)

    private fun chargeColorForEnemy(slot: BattleEnemySlot): Triple<Float, Float, Float> {
        val hex = slot.queuedSkill?.elements?.firstOrNull()?.colorHex
            ?: RpgCatalog.monsterElementOf(slot.entity.archetype).colorHex
        return colorTriple(hex)
    }

    private fun triggerImpactWave(pos: Vec3, r: Float, g: Float, b: Float) {
        impactWavePos = pos
        impactWaveColor = Triple(r, g, b)
        impactWaveAlpha = 0.95f
        impactWaveScale = 0.75f
    }

    private fun spawnRisingAuraSparks(origin: Vec3, r: Float, g: Float, b: Float, count: Int, radius: Float) {
        for (i in 0 until count) {
            val ang = globalTime * 3.8f + i * 2.1f + hashFloat(particles.size + i * 17) * 6.28f
            val px = origin.x + cos(ang) * radius * (0.65f + hashFloat(particles.size + i) * 0.45f)
            val pz = origin.z + sin(ang) * radius * (0.65f + hashFloat(particles.size + i * 3) * 0.45f)
            particles.add(
                Particle(
                    pos = Vec3(px, origin.y + 0.18f, pz),
                    vel = Vec3(-sin(ang) * 0.45f, 1.85f + hashFloat(i * 11 + particles.size) * 1.15f, cos(ang) * 0.45f),
                    life = 0.65f,
                    maxLife = 0.65f,
                    scale = 0.85f,
                    r = r,
                    g = g,
                    b = b,
                    gravity = -0.3f,
                )
            )
        }
    }

    private fun drawUnlitEffect(
        mesh: GpuMesh,
        x: Float, y: Float, z: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        sx: Float = 1f, sy: Float = 1f, sz: Float = 1f,
        r: Float, g: Float, b: Float, alpha: Float,
        rotZDeg: Float = 0f,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (rotYDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotYDeg, 0f, 1f, 0f)
        if (rotXDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotXDeg, 1f, 0f, 0f)
        if (rotZDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotZDeg, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        GLES30.glUniform3f(unlitShader.uColor, r, g, b)
        GLES30.glUniform1f(unlitShader.uAlphaScale, alpha.coerceIn(0f, 1f))
        mesh.draw()
    }

    /**
     * Additive-style translucent 3D battle circles, ACT-zone gathering auras (Hero & Monsters!),
     * and full element-specific MP spell animations (Water, Fire, Earth, Wind, combos, MP 3).
     */
    private fun renderBattleMagicAndAuras() {
        if (phase != GamePhase.BATTLE && phase != GamePhase.BATTLE_INTRO) return

        // Use glowing additive blend for magic circles, flames, lightning & orbs!
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)

        // 1. HERO ACT-ZONE CHARGING CIRCLE (ONLY for MP spells and SP techniques — NEVER Crítico or Combo!)
        val heroCharging = (battleFlow == BattleFlowState.RUNNING_IP && heroIp >= IP_COM_POINT &&
            (heroQueuedAction == BattleAction.MAGIC || heroQueuedAction == BattleAction.SPECIAL))
        val heroCasting = (battleFlow == BattleFlowState.HERO_ACTING && heroQueuedAction == BattleAction.MAGIC)
        if (heroCharging || heroCasting) {
            val col = chargeColorForHero()
            val chargeProg = if (heroCasting) 1f else ((heroIp - IP_COM_POINT) / (IP_ACT_POINT - IP_COM_POINT)).coerceIn(0f, 1f)
            val spin = globalTime * (75f + chargeProg * 140f)
            val sc = 0.85f + chargeProg * 0.42f + sin(globalTime * 8f) * 0.04f
            val alpha = 0.50f + chargeProg * 0.42f
            drawUnlitEffect(envMeshes.magicCircle, heroPos.x, heroPos.y + 0.02f, heroPos.z, spin, 0f, sc, 1f, sc, col.first, col.second, col.third, alpha)
            // Counter-rotating inner upper aura ring rising during cast
            val innerY = heroPos.y + 0.14f + sin(globalTime * 5f) * 0.08f
            drawUnlitEffect(envMeshes.magicCircle, heroPos.x, innerY, heroPos.z, -spin * 1.35f, 0f, sc * 0.68f, 1f, sc * 0.68f, 1f, 0.96f, 0.88f, alpha * 0.65f)
            // Gathering chest orb while charging in ACT zone
            if (heroCharging) {
                val orbS = 0.25f + chargeProg * 0.58f
                drawUnlitEffect(envMeshes.magicOrb, heroPos.x, heroPos.y + 1.35f, heroPos.z, spin * 1.8f, 0f, orbS, orbS, orbS, col.first, col.second, col.third, 0.35f + chargeProg * 0.42f)
            }
        }

        // 1b. LINA ACT-ZONE CHARGING CIRCLE & SKILL CASTING CIRCLES (exact Berserker parity!)
        val linaCharging = (battleFlow == BattleFlowState.RUNNING_IP && linaInBattle && linaPendingSkill != null && linaIp >= IP_COM_POINT && !linaAttackActive)
        val linaSkillCasting = linaInBattle && linaAttackActive && linaAttackSkill != null && linaActMode != ActorActMode.RETREAT_RUN
        if (linaCharging || linaSkillCasting) {
            val lCol = chargeColorForSkill(
                if (linaCharging) linaPendingSkill else linaAttackSkill,
                if (linaCharging) linaPendingAction else linaAttackAction,
            )
            val chargeProg = if (linaSkillCasting) 1f else ((linaIp - IP_COM_POINT) / (IP_ACT_POINT - IP_COM_POINT)).coerceIn(0f, 1f)
            val spin = globalTime * (75f + chargeProg * 140f)
            val sc = 0.85f + chargeProg * 0.42f + sin(globalTime * 8f) * 0.04f
            val alpha = 0.50f + chargeProg * 0.42f
            drawUnlitEffect(envMeshes.magicCircle, linaPos.x, linaPos.y + 0.02f, linaPos.z, spin, 0f, sc, 1f, sc, lCol.first, lCol.second, lCol.third, alpha)
            val innerY = linaPos.y + 0.14f + sin(globalTime * 5f) * 0.08f
            drawUnlitEffect(envMeshes.magicCircle, linaPos.x, innerY, linaPos.z, -spin * 1.35f, 0f, sc * 0.68f, 1f, sc * 0.68f, 1f, 0.96f, 0.88f, alpha * 0.65f)
            if (linaCharging) {
                val orbS = 0.25f + chargeProg * 0.58f
                drawUnlitEffect(envMeshes.magicOrb, linaPos.x, linaPos.y + 1.30f, linaPos.z, spin * 1.8f, 0f, orbS, orbS, orbS, lCol.first, lCol.second, lCol.third, 0.35f + chargeProg * 0.42f)
            } else if (linaScissorOrbitMode > 0) {
                val pulse = if (linaScissorOrbitMode == 2) (0.65f + 0.35f * sin(globalTime * 12f)) else (0.85f + 0.15f * sin(globalTime * 5f))
                drawUnlitEffect(envMeshes.waveRing, linaPos.x, linaPos.y + 0.22f, linaPos.z, -spin * 0.9f, 0f, sc * 0.96f, 1.1f, sc * 0.96f, lCol.first, lCol.second, lCol.third, 0.58f * pulse)
            }
        }

        // 1c. RAFAH ACT-ZONE CHARGING CIRCLE & SKILL CASTING CIRCLES (exact Berserker parity!)
        val rafahCharging = (battleFlow == BattleFlowState.RUNNING_IP && rafahInBattle && rafahPendingSkill != null && rafahIp >= IP_COM_POINT && !rafahAttackActive)
        val rafahSkillCasting = rafahInBattle && rafahAttackActive && rafahAttackSkill != null && rafahActMode != ActorActMode.RETREAT_RUN
        if (rafahCharging || rafahSkillCasting) {
            val rCol = chargeColorForSkill(
                if (rafahCharging) rafahPendingSkill else rafahAttackSkill,
                if (rafahCharging) rafahPendingAction else rafahAttackAction,
            )
            val chargeProg = if (rafahSkillCasting) 1f else ((rafahIp - IP_COM_POINT) / (IP_ACT_POINT - IP_COM_POINT)).coerceIn(0f, 1f)
            val spin = globalTime * (75f + chargeProg * 140f)
            val sc = 0.88f + chargeProg * 0.46f + sin(globalTime * 8f) * 0.04f
            val alpha = 0.50f + chargeProg * 0.42f
            drawUnlitEffect(envMeshes.magicCircle, rafahPos.x, rafahPos.y + 0.02f, rafahPos.z, spin, 0f, sc, 1f, sc, rCol.first, rCol.second, rCol.third, alpha)
            val innerY = rafahPos.y + 0.14f + sin(globalTime * 5f) * 0.08f
            drawUnlitEffect(envMeshes.magicCircle, rafahPos.x, innerY, rafahPos.z, -spin * 1.35f, 0f, sc * 0.68f, 1f, sc * 0.68f, 1f, 0.96f, 0.88f, alpha * 0.65f)
            if (rafahCharging) {
                val orbS = 0.25f + chargeProg * 0.58f
                drawUnlitEffect(envMeshes.magicOrb, rafahPos.x, rafahPos.y + 1.35f, rafahPos.z, spin * 1.8f, 0f, orbS, orbS, orbS, rCol.first, rCol.second, rCol.third, 0.35f + chargeProg * 0.42f)
            } else if (rafahCastingMpSpell || rafahCastingSp) {
                val pulse = 0.72f + 0.28f * sin(globalTime * 10f)
                drawUnlitEffect(envMeshes.waveRing, rafahPos.x, rafahPos.y + 0.22f, rafahPos.z, -spin * 0.9f, 0f, sc * 0.98f, 1.1f, sc * 0.98f, rCol.first, rCol.second, rCol.third, 0.58f * pulse)
            }
        }

        // 2. MONSTER ACT-ZONE CHARGING / CASTING CIRCLES (all living enemies charging elemental skills!)
        val activeCastId = if (battleFlow == BattleFlowState.ENEMY_ACTING && actingEnemySlot()?.queuedSkill != null) actingEnemySlotId else null
        for (slot in livingEnemySlots()) {
            val enemyCasting = slot.slotId == activeCastId
            val enemyCharging = slot.isChargingAct && (battleFlow == BattleFlowState.RUNNING_IP || battleFlow == BattleFlowState.PLAYER_COMMAND || battleFlow == BattleFlowState.HERO_ACTING)
            if (enemyCharging || enemyCasting) {
                val col = chargeColorForEnemy(slot)
                val prog = if (enemyCasting) 1f else ((slot.ip - IP_COM_POINT) / (IP_ACT_POINT - IP_COM_POINT)).coerceIn(0f, 1f)
                val spin = -globalTime * (65f + prog * 155f)
                val sc = 0.92f + prog * 0.52f + sin(globalTime * 11f + slot.slotId) * 0.05f
                drawUnlitEffect(envMeshes.magicCircle, slot.entity.pos.x, slot.entity.pos.y + 0.02f, slot.entity.pos.z, spin, 0f, sc, 1f, sc, col.first, col.second, col.third, 0.48f + prog * 0.45f)
                if (enemyCharging) {
                    val orbS = 0.28f + prog * 0.62f
                    drawUnlitEffect(envMeshes.magicOrb, slot.entity.pos.x, slot.entity.pos.y + 1.25f, slot.entity.pos.z, spin * 1.6f, 0f, orbS, orbS, orbS, col.first, col.second, col.third, 0.34f + prog * 0.38f)
                }
            }
        }

        // 3. IMPACT SHOCKWAVE RING (Critical, SP finishers, and Magic impacts)
        if (impactWaveAlpha > 0.02f) {
            drawUnlitEffect(
                envMeshes.waveRing,
                impactWavePos.x, impactWavePos.y + 0.08f, impactWavePos.z,
                globalTime * 140f, 0f,
                impactWaveScale, 1.15f, impactWaveScale,
                impactWaveColor.first, impactWaveColor.second, impactWaveColor.third, impactWaveAlpha,
            )
        }

        // 4. PERSISTENT ACTIVE BUFF VFX (Fire +ATK, Earth +DEF, Wind +SPD) around Hero, Lina & Enemies
        renderUnitBuffAuras(heroPos, heroAtkBuffTurns, heroDefBuffTurns, heroSpdBuffTurns, radius = 0.85f, heightOffset = 0.95f)
        if (linaInBattle && linaHp > 0) {
            renderUnitBuffAuras(linaPos, linaAtkBuffTurns, linaDefBuffTurns, linaSpdBuffTurns, radius = 0.82f, heightOffset = 0.92f)
        }
        for (slot in livingEnemySlots()) {
            val r = if (isBossBattle) 1.55f else 0.95f
            val h = if (isBossBattle) 1.85f else 0.95f
            renderUnitBuffAuras(slot.entity.pos, slot.atkBuffTurns, slot.defBuffTurns, slot.spdBuffTurns, radius = r, heightOffset = h)
        }

        // 4b. ACTIVE PARTY ATTACKER 3D BEACON (clearly highlights Hero, Lina OR Rafah while commanding/attacking!)
        val activePartyBeacon = when {
            rafahAttackActive -> PartyActor.RAFAH
            linaAttackActive -> PartyActor.LINA
            battleFlow == BattleFlowState.HERO_ACTING || heroActMode != ActorActMode.NONE -> PartyActor.HERO
            battleFlow == BattleFlowState.PLAYER_COMMAND -> activeCommandActor
            else -> null
        }
        if (activePartyBeacon != null && battleFlow != BattleFlowState.OUTCOME_WIN && battleFlow != BattleFlowState.OUTCOME_LOSE) {
            val isRafahBeacon = activePartyBeacon == PartyActor.RAFAH && rafahInBattle
            val isLinaBeacon = !isRafahBeacon && activePartyBeacon == PartyActor.LINA && linaInBattle
            val bPos = when {
                isRafahBeacon -> rafahPos + Vec3(0f, rafahJumpY, 0f)
                isLinaBeacon -> linaPos + Vec3(0f, linaJumpY, 0f)
                else -> heroPos
            }
            val br = when { isRafahBeacon -> 0.16f; isLinaBeacon -> 1.0f; else -> 0.34f }
            val bg = when { isRafahBeacon -> 0.95f; isLinaBeacon -> 0.42f; else -> 0.90f }
            val bb = when { isRafahBeacon -> 0.60f; isLinaBeacon -> 0.56f; else -> 1.0f }
            val bob = sin(globalTime * 5.6f) * 0.14f
            val pulse = 0.95f + sin(globalTime * 7.2f) * 0.10f
            drawUnlitEffect(envMeshes.waveRing, bPos.x, 0.08f, bPos.z, globalTime * 110f, 0f, 1.02f * pulse, 1.25f, 1.02f * pulse, br, bg, bb, 0.78f)
            drawUnlitEffect(envMeshes.magicOrb, bPos.x, bPos.y + 2.35f + bob, bPos.z, globalTime * 210f, 0f, 0.24f, 0.44f, 0.24f, br, bg, bb, 0.95f)
            drawUnlitEffect(envMeshes.magicOrb, bPos.x, bPos.y + 2.35f + bob, bPos.z, -globalTime * 210f, 0f, 0.15f, 0.28f, 0.15f, 1.0f, 1.0f, 0.92f, 0.95f)
        }

        // 5. FULL ELEMENTAL 3D SPELL CHOREOGRAPHY (Hero, Lina, Rafah OR Monster!)
        val spell = activeSpellSkill
        val enemyCasting = (battleFlow == BattleFlowState.ENEMY_ACTING && actingEnemySlot()?.queuedSkill != null)
        if (spell != null && (heroCasting || linaCastingMpSpell || rafahCastingMpSpell || enemyCasting || activeSpellBurstTime > 0.02f)) {
            renderActiveSpellCast(spell, activeSpellAnimT, activeSpellBurstTime)
        }

        // 6. SIGNATURE SP EFFECTS (Akuma afterimages, 3 shadow clones, giant sky sword, arena-shattering circle!)
        renderActiveSpSpecialEffects()

        // Restore standard alpha blend
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
    }

    private fun renderUnitBuffAuras(pos: Vec3, atkTurns: Int, defTurns: Int, spdTurns: Int, radius: Float, heightOffset: Float) {
        if (atkTurns <= 0 && defTurns <= 0 && spdTurns <= 0) return
        if (atkTurns > 0) {
            // Fire +ATK: fiery crimson-orange pulsing base halo + ascending flame flicker ring
            val pulse = 0.95f + sin(globalTime * 7.2f) * 0.10f
            drawUnlitEffect(envMeshes.waveRing, pos.x, pos.y + 0.12f, pos.z, globalTime * 115f, 0f, radius * pulse, 1.35f, radius * pulse, 1.0f, 0.34f, 0.10f, 0.56f)
            val riseY = pos.y + 0.25f + ((globalTime * 0.85f) % 1.0f) * heightOffset
            drawUnlitEffect(envMeshes.magicCircle, pos.x, riseY, pos.z, -globalTime * 140f, 0f, radius * 0.72f, 1f, radius * 0.72f, 1.0f, 0.68f, 0.22f, 0.38f)
        }
        if (defTurns > 0) {
            // Earth +DEF: sturdy golden-amber shield barrier halo hovering around center mass
            val bob = sin(globalTime * 3.1f) * 0.08f
            drawUnlitEffect(envMeshes.waveRing, pos.x, pos.y + heightOffset * 0.65f + bob, pos.z, -globalTime * 48f, 12f, radius * 1.12f, 1.6f, radius * 1.12f, 0.92f, 0.74f, 0.30f, 0.52f)
            drawUnlitEffect(envMeshes.magicCircle, pos.x, pos.y + 0.06f, pos.z, globalTime * 40f, 0f, radius * 1.05f, 1f, radius * 1.05f, 0.78f, 0.58f, 0.22f, 0.44f)
        }
        if (spdTurns > 0) {
            // Wind +SPD: rapid dual emerald-cyan gust ribbons whipping around unit
            val spin = globalTime * 280f
            drawUnlitEffect(envMeshes.waveRing, pos.x, pos.y + 0.42f, pos.z, spin, 8f, radius * 1.08f, 1.0f, radius * 1.08f, 0.34f, 0.98f, 0.82f, 0.54f)
            drawUnlitEffect(envMeshes.waveRing, pos.x, pos.y + 0.88f, pos.z, -spin * 1.25f, -10f, radius * 0.92f, 1.0f, radius * 0.92f, 0.72f, 1.0f, 0.95f, 0.46f)
        }
    }

    private fun drawHeroShadowClone(x: Float, y: Float, z: Float, yawDeg: Float, r: Float, g: Float, b: Float, alpha: Float) {
        if (alpha <= 0.02f) return
        val a = alpha.coerceIn(0f, 1f)
        GLES30.glUniform3f(unlitShader.uColor, r, g, b)
        GLES30.glUniform1f(unlitShader.uAlphaScale, a)

        Matrix.setIdentityM(pelvisMat, 0)
        Matrix.translateM(pelvisMat, 0, x, y + 0.78f, z)
        Matrix.rotateM(pelvisMat, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(pelvisMat, 0, 22f, 1f, 0f, 0f)

        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, pelvisMat, 0)
        GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        heroMeshes.pelvis.draw()

        Matrix.translateM(chestMat, 0, pelvisMat, 0, 0f, 0.12f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, chestMat, 0)
        GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        heroMeshes.chest.draw()

        Matrix.translateM(headMat, 0, chestMat, 0, 0f, 0.54f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, headMat, 0)
        GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        heroMeshes.head.draw()

        Matrix.translateM(tempMat, 0, chestMat, 0, -0.36f, 0.32f, 0.25f)
        Matrix.rotateM(tempMat, 0, 128f, 1f, 0f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tempMat, 0)
        GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        heroMeshes.sword.draw()
    }

    private fun drawLinaShadowClone(x: Float, y: Float, z: Float, yawDeg: Float, r: Float, g: Float, b: Float, alpha: Float) {
        if (alpha <= 0.02f || !::linaMeshes.isInitialized) return
        val a = alpha.coerceIn(0f, 1f)
        GLES30.glUniform3f(unlitShader.uColor, r, g, b)
        GLES30.glUniform1f(unlitShader.uAlphaScale, a)

        Matrix.setIdentityM(pelvisMat, 0)
        Matrix.translateM(pelvisMat, 0, x, y + 0.84f, z)
        Matrix.rotateM(pelvisMat, 0, yawDeg, 0f, 1f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, pelvisMat, 0)
        GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        linaMeshes.pelvis.draw()
        val cUpper = FloatArray(16)
        val cLower = FloatArray(16)
        for (i in 0 until LinaBuilder.SKIRT_PANEL_COUNT) {
            val thetaDeg = i * (360f / LinaBuilder.SKIRT_PANEL_COUNT)
            val thetaRad = Math.toRadians(thetaDeg.toDouble())
            val dirX = sin(thetaRad).toFloat()
            val dirZ = cos(thetaRad).toFloat()
            val flare = linaSkirtUpperAngle[i].coerceAtLeast(18f)
            Matrix.translateM(cUpper, 0, pelvisMat, 0, dirX * LinaBuilder.SKIRT_BELT_RX, LinaBuilder.SKIRT_BELT_Y, dirZ * LinaBuilder.SKIRT_BELT_RZ)
            Matrix.rotateM(cUpper, 0, thetaDeg, 0f, 1f, 0f)
            Matrix.rotateM(cUpper, 0, -flare, 1f, 0f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, cUpper, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            linaMeshes.skirtUpperPanels[i].draw()

            Matrix.translateM(cLower, 0, cUpper, 0, 0f, -LinaBuilder.SKIRT_UPPER_LEN, 0f)
            Matrix.rotateM(cLower, 0, -linaSkirtLowerAngle[i].coerceAtLeast(8f), 1f, 0f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, cLower, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            linaMeshes.skirtLowerPanels[i].draw()
        }

        // Full leg silhouettes (dynamic stride)
        for (isRight in listOf(false, true)) {
            val side = if (isRight) -1f else 1f
            Matrix.translateM(upperMat, 0, pelvisMat, 0, side * 0.095f, -0.02f, 0f)
            Matrix.rotateM(upperMat, 0, if (isRight) 20f else -28f, 1f, 0f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, upperMat, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            if (isRight) linaMeshes.rightThigh.draw() else linaMeshes.leftThigh.draw()
            Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -0.39f, 0f)
            Matrix.rotateM(lowerMat, 0, if (isRight) 36f else 22f, 1f, 0f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, lowerMat, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            if (isRight) linaMeshes.rightShin.draw() else linaMeshes.leftShin.draw()
        }

        // Leaning chest + head + full arms
        Matrix.translateM(chestMat, 0, pelvisMat, 0, 0f, 0.06f, 0f)
        Matrix.rotateM(chestMat, 0, 20f, 1f, 0f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, chestMat, 0)
        GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        linaMeshes.chest.draw()

        Matrix.translateM(headMat, 0, chestMat, 0, 0f, 0.52f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, headMat, 0)
        GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        linaMeshes.head.draw()

        for (isRight in listOf(false, true)) {
            val side = if (isRight) -1f else 1f
            Matrix.translateM(upperMat, 0, chestMat, 0, side * 0.21f, 0.435f, 0f)
            Matrix.rotateM(upperMat, 0, if (isRight) -42f else 18f, 1f, 0f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, upperMat, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            if (isRight) linaMeshes.rightUpperArm.draw() else linaMeshes.leftUpperArm.draw()
            Matrix.translateM(lowerMat, 0, upperMat, 0, 0f, -0.27f, 0f)
            Matrix.rotateM(lowerMat, 0, -28f, 1f, 0f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, lowerMat, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            if (isRight) linaMeshes.rightForearm.draw() else linaMeshes.leftForearm.draw()
        }

        if (linaWeaponSummon > 0.05f) {
            Matrix.translateM(tempMat, 0, chestMat, 0, -0.34f, 0.24f, 0.34f)
            Matrix.rotateM(tempMat, 0, 76f, 1f, 0f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tempMat, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            linaMeshes.scissorPivot.draw()
            linaMeshes.scissorUpper.draw()
            linaMeshes.scissorLower.draw()
        }
    }

    private fun drawEnemyShadowClone(img: EnemyAfterimage, alpha: Float) {
        if (alpha <= 0.02f) return
        val meshes = monsterMeshes[img.archetype] ?: return
        GLES30.glUniform3f(unlitShader.uColor, img.r, img.g, img.b)
        GLES30.glUniform1f(unlitShader.uAlphaScale, alpha.coerceIn(0f, 1f))

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, img.pos.x, img.pos.y, img.pos.z)
        Matrix.rotateM(modelMatrix, 0, img.yawDeg, 0f, 1f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        meshes.body.draw()

        val headOffset = when (img.archetype) {
            MonsterArchetype.BRUTE -> Triple(0f, 1.92f, 0.08f)
            MonsterArchetype.STONE_GOLEM -> Triple(0f, 2.22f, 0.04f)
            MonsterArchetype.CAVE_CRAWLER -> Triple(0f, 0.62f, 0.48f)
            MonsterArchetype.ABYSSAL_BAT -> Triple(0f, 1.02f, 0.08f)
            MonsterArchetype.FROG_AGILE, MonsterArchetype.FROG_MAGIC_RES -> Triple(0f, 0.56f, 0.24f)
            MonsterArchetype.STRAW_DUMMY -> Triple(0f, 1.92f, 0f)
            MonsterArchetype.WRAITH -> Triple(0f, 1.80f, 0f)
            else -> Triple(0f, 1.15f, 0.50f)
        }
        Matrix.translateM(tempMat, 0, modelMatrix, 0, headOffset.first, headOffset.second, headOffset.third)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tempMat, 0)
        GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        meshes.head.draw()
    }

    private fun renderActiveSpSpecialEffects() {
        // 1. Akuma / Shadow Dash & Ultra Instinct translucent afterimages (hero + enemies)
        for (img in heroAfterimages) {
            val a = (img.life / img.maxLife).coerceIn(0f, 1f) * 0.64f
            drawHeroShadowClone(img.pos.x, img.pos.y, img.pos.z, img.yawDeg, img.r, img.g, img.b, a)
        }
        for (img in linaAfterimages) {
            val a = (img.life / img.maxLife).coerceIn(0f, 1f) * 0.68f
            drawLinaShadowClone(img.pos.x, img.pos.y, img.pos.z, img.yawDeg, img.r, img.g, img.b, a)
        }
        // Floating 3D heart shapes rising gently from Lina's victory blown kisses!
        if (linaVictoryHearts.isNotEmpty() && ::spellVfxMeshes.isInitialized) {
            for (h in linaVictoryHearts) {
                val lifeFrac = (h.life / h.maxLife).coerceIn(0f, 1f)
                val age = h.maxLife - h.life
                val pop = (age / 0.18f).coerceIn(0f, 1f)
                val pulse = 1f + sin(age * 6.5f + h.phase) * 0.08f
                val sc = h.scale * pop * pulse
                val alpha = (if (lifeFrac < 0.35f) lifeFrac / 0.35f else 1f) * 0.92f
                val camYaw = Math.toDegrees(yawFromDir(camPos.x - h.pos.x, camPos.z - h.pos.z).toDouble()).toFloat()
                drawUnlitEffect(spellVfxMeshes.heart, h.pos.x, h.pos.y, h.pos.z, camYaw, sin(age * 2.8f + h.phase) * 10f, sc, sc, sc, h.r, h.g, h.b, alpha)
            }
        }
        for (img in rafahAfterimages) {
            val a = (img.life / img.maxLife).coerceIn(0f, 1f) * 0.72f
            drawRafahShadowClone(img.pos.x, img.pos.y, img.pos.z, img.yawDeg, img.r, img.g, img.b, a)
        }
        for (img in enemyAfterimages) {
            val a = (img.life / img.maxLife).coerceIn(0f, 1f) * 0.60f
            drawEnemyShadowClone(img, a)
        }

        // 1b. Ultra Instinct aura rings pulsing around dodging combatants (Hero, Lina, enemies)
        if (heroDodgeTimer > 0.01f) {
            val g = (heroDodgeTimer / ULTRA_DODGE_DURATION).coerceIn(0f, 1f)
            val spin = globalTime * 420f
            val r = 0.72f + (1f - g) * 0.65f
            drawUnlitEffect(envMeshes.waveRing, heroPos.x + heroDodgeOffset.x, heroPos.y + heroDodgeOffset.y + 0.16f, heroPos.z + heroDodgeOffset.z, spin, 6f, r, 1.4f, r, 0.72f, 0.92f, 1.0f, g * 0.78f)
            drawUnlitEffect(envMeshes.waveRing, heroPos.x + heroDodgeOffset.x, heroPos.y + heroDodgeOffset.y + 1.05f, heroPos.z + heroDodgeOffset.z, -spin * 1.15f, -12f, r * 0.85f, 1.0f, r * 0.85f, 0.88f, 0.97f, 1.0f, g * 0.56f)
        }
        if (linaDodgeTimer > 0.01f) {
            val g = (linaDodgeTimer / ULTRA_DODGE_DURATION).coerceIn(0f, 1f)
            val spin = globalTime * 440f
            val r = 0.74f + (1f - g) * 0.68f
            drawUnlitEffect(envMeshes.waveRing, linaPos.x + linaDodgeOffset.x, linaPos.y + linaDodgeOffset.y + 0.16f, linaPos.z + linaDodgeOffset.z, spin, 8f, r, 1.4f, r, 1.0f, 0.78f, 0.30f, g * 0.82f)
            drawUnlitEffect(envMeshes.waveRing, linaPos.x + linaDodgeOffset.x, linaPos.y + linaDodgeOffset.y + 1.05f, linaPos.z + linaDodgeOffset.z, -spin * 1.15f, -14f, r * 0.86f, 1.0f, r * 0.86f, 1.0f, 0.24f, 0.38f, g * 0.64f)
        }
        for (slot in livingEnemySlots()) {
            if (slot.dodgeTimer > 0.01f) {
                val g = (slot.dodgeTimer / ULTRA_DODGE_DURATION).coerceIn(0f, 1f)
                val spin = globalTime * 390f
                val r = 0.82f + (1f - g) * 0.60f
                val ep = slot.entity.pos + slot.dodgeOffset
                drawUnlitEffect(envMeshes.waveRing, ep.x, ep.y + 0.18f, ep.z, spin, 6f, r, 1.3f, r, 0.70f, 0.90f, 1.0f, g * 0.72f)
            }
        }

        // 1c. LINA'S 3 FLANKING CRIMSON-GOLD PHANTOM CLONES (Corte Cruzado & Decapitação Tesoura!)
        if (linaCloneFlashTimer > 0.02f) {
            val alpha = (linaCloneFlashTimer / 0.65f).coerceIn(0f, 1f) * 0.82f
            for (k in 0 until 3) {
                val ang = k * (2f * PI.toFloat() / 3f) + linaCloneFlashAngleOffset
                val dist = 1.65f + (1f - alpha) * 0.75f
                val cx = linaCloneFlashPos.x + sin(ang) * dist
                val cz = linaCloneFlashPos.z + cos(ang) * dist
                val faceYaw = Math.toDegrees(yawFromDir(linaCloneFlashPos.x - cx, linaCloneFlashPos.z - cz).toDouble()).toFloat()
                val isGold = k % 2 == 0
                drawLinaShadowClone(cx, linaCloneFlashPos.y, cz, faceYaw, 1.0f, if (isGold) 0.82f else 0.22f, if (isGold) 0.30f else 0.36f, alpha)
            }
        }

        // 1d. LINA CORTE / IMPALE (lina_2 & Crítico): Colossal triple-layer X-Guillotine slash ribbons & dual crimson-gold shockwaves!
        if (linaCrossFxTimer > 0.02f) {
            val p = (1f - linaCrossFxTimer / linaCrossFxDuration).coerceIn(0f, 1f)
            val a = if (p < 0.72f) 0.96f else ((1f - p) / 0.28f).coerceIn(0f, 1f)
            val sc = 1.75f + p * 2.35f
            drawUnlitEffect(envMeshes.slashArc, linaCrossFxPos.x, 1.25f, linaCrossFxPos.z, globalTime * 90f, 45f, sc * 1.12f, 1.32f, sc * 1.12f, 1.0f, 0.16f, 0.30f, a * 0.78f, rotZDeg = 42f)
            drawUnlitEffect(envMeshes.slashArc, linaCrossFxPos.x, 1.25f, linaCrossFxPos.z, -globalTime * 90f, -45f, sc, 1.22f, sc, 1.0f, 0.86f, 0.28f, a * 0.96f, rotZDeg = -42f)
            drawUnlitEffect(envMeshes.slashArc, linaCrossFxPos.x, 1.28f, linaCrossFxPos.z, globalTime * 90f, 45f, sc * 0.86f, 1.02f, sc * 0.86f, 1.0f, 0.96f, 0.90f, a * 0.92f, rotZDeg = 42f)
            drawUnlitEffect(envMeshes.waveRing, linaCrossFxPos.x, 0.25f, linaCrossFxPos.z, globalTime * 210f, 0f, 1.4f + p * 4.6f, 1.4f, 1.4f + p * 4.6f, 1.0f, 0.32f, 0.42f, a * 0.88f)
            drawUnlitEffect(envMeshes.magicPillar, linaCrossFxPos.x, 0f, linaCrossFxPos.z, globalTime * 190f, 0f, 0.95f + p * 0.35f, 1.45f, 0.95f + p * 0.35f, 1.0f, 0.82f, 0.28f, a * 0.80f)
        }

        // 1d2. LINA BOOMERANG TRAIL RINGS (SP 1 — Bumerangue Áureo!)
        if (linaBoomerangActive) {
            drawUnlitEffect(envMeshes.waveRing, linaBoomerangPos.x, linaBoomerangPos.y, linaBoomerangPos.z, linaBoomerangSpinDeg, 0f, 1.35f, 1.2f, 1.35f, 1.0f, 0.86f, 0.26f, 0.88f)
            drawUnlitEffect(envMeshes.waveRing, linaBoomerangPos.x, linaBoomerangPos.y, linaBoomerangPos.z, -linaBoomerangSpinDeg * 1.3f, 22f, 0.95f, 1.0f, 0.95f, 1.0f, 0.34f, 0.42f, 0.76f)
        }

        // 1d3. LINA DUAL-WIELD 4-HIT COMBO TRIPLE-LAYER SLASH RIBBONS
        if (linaComboSlashTimer > 0.02f) {
            val p = (1f - linaComboSlashTimer / 0.30f).coerceIn(0f, 1f)
            val a = (1f - p).coerceIn(0f, 1f)
            val yaw = Math.toDegrees(linaYaw.toDouble()).toFloat()
            val tilt = linaComboSlashDir * 34f
            val sc = 1.40f + p * 1.15f
            // Outer rose-crimson aura ribbon
            drawUnlitEffect(envMeshes.slashArc, linaComboSlashPos.x, linaComboSlashPos.y, linaComboSlashPos.z, yaw - 8f, 28f, sc * 1.16f, 1.28f, sc * 1.16f, 1.0f, 0.14f, 0.28f, a * 0.68f, rotZDeg = tilt)
            // Main molten-gold arc
            drawUnlitEffect(envMeshes.slashArc, linaComboSlashPos.x, linaComboSlashPos.y, linaComboSlashPos.z, yaw, 28f, sc, 1.18f, sc, 1.0f, 0.84f, 0.28f, a * 0.96f, rotZDeg = tilt)
            // Bright hot white cutting edge core
            drawUnlitEffect(envMeshes.slashArc, linaComboSlashPos.x, linaComboSlashPos.y + 0.05f, linaComboSlashPos.z, yaw + 10f, -20f, sc * 0.84f, 1.0f, sc * 0.84f, 1.0f, 0.96f, 0.90f, a * 0.90f, rotZDeg = -tilt)
        }

        // 1d4. LINA BÊNÇÃO DA CAPOEIRA KICK SHOCKWAVE RING
        if (linaKickWaveFxTimer > 0.02f) {
            val p = (1f - linaKickWaveFxTimer / 0.48f).coerceIn(0f, 1f)
            val a = (1f - p).coerceIn(0f, 1f)
            val yaw = Math.toDegrees(linaYaw.toDouble()).toFloat()
            val r = 0.75f + p * 2.9f
            drawUnlitEffect(envMeshes.waveRing, linaKickWaveFxPos.x, linaKickWaveFxPos.y, linaKickWaveFxPos.z, yaw, 90f, r, 1.35f, r, 1.0f, 0.92f, 0.42f, a * 0.92f)
            drawUnlitEffect(envMeshes.magicOrb, linaKickWaveFxPos.x, linaKickWaveFxPos.y, linaKickWaveFxPos.z, globalTime * 320f, 0f, 0.65f + p * 0.9f, 0.65f + p * 0.9f, 0.65f + p * 0.9f, 1.0f, 0.42f, 0.24f, a * 0.78f)
        }

        // 1d5. LINA GRITO RUBRO (SP 3 — Team ATK+ Crimson-Gold Pillars over BOTH Hero & Lina!)
        if (linaPartyBuffFxTimer > 0.02f) {
            val p = (1f - linaPartyBuffFxTimer / linaPartyFxDuration).coerceIn(0f, 1f)
            val a = if (p < 0.72f) 0.95f else ((1f - p) / 0.28f).coerceIn(0f, 1f)
            for (allyPos in listOf(heroPos, linaPos)) {
                drawUnlitEffect(envMeshes.magicCircle, allyPos.x, 0.06f, allyPos.z, globalTime * 190f, 0f, 1.35f + p * 1.1f, 1f, 1.35f + p * 1.1f, 1.0f, 0.28f, 0.16f, a * 0.92f)
                drawUnlitEffect(envMeshes.magicPillar, allyPos.x, 0f, allyPos.z, -globalTime * 210f, 0f, 0.85f + p * 0.3f, 1.2f + sin(p * PI.toFloat()) * 0.65f, 0.85f + p * 0.3f, 1.0f, 0.64f, 0.18f, a * 0.80f)
                drawUnlitEffect(envMeshes.waveRing, allyPos.x, 0.25f + p * 1.65f, allyPos.z, globalTime * 220f, 0f, 1.1f + p * 0.9f, 1.3f, 1.1f + p * 0.9f, 1.0f, 0.36f, 0.22f, a * 0.88f)
            }
        }

        // 1d6. LINA SOPRO VITAL (SP 4 — Team 20% HP Heal Emerald-Aqua Rings & Pillars over BOTH Hero & Lina!)
        if (linaPartyHealFxTimer > 0.02f) {
            val p = (1f - linaPartyHealFxTimer / linaPartyFxDuration).coerceIn(0f, 1f)
            val a = if (p < 0.72f) 0.95f else ((1f - p) / 0.28f).coerceIn(0f, 1f)
            for (allyPos in listOf(heroPos, linaPos)) {
                drawUnlitEffect(envMeshes.magicCircle, allyPos.x, 0.06f, allyPos.z, -globalTime * 160f, 0f, 1.30f + p * 1.0f, 1f, 1.30f + p * 1.0f, 0.28f, 0.98f, 0.78f, a * 0.92f)
                drawUnlitEffect(envMeshes.magicPillar, allyPos.x, 0f, allyPos.z, globalTime * 180f, 0f, 0.90f, 1.3f + sin(p * PI.toFloat()) * 0.6f, 0.90f, 0.38f, 1.0f, 0.74f, a * 0.76f)
                drawUnlitEffect(envMeshes.waveRing, allyPos.x, 0.20f + p * 1.75f, allyPos.z, -globalTime * 200f, 0f, 1.05f + p * 0.8f, 1.25f, 1.05f + p * 0.8f, 0.56f, 1.0f, 0.92f, a * 0.88f)
            }
        }

        // 1e. LINA LÂMINA DOURADA (lina_3): Giant surging golden crescent waves blasting across the arena!
        if (linaGoldenWaveFxTimer > 0.02f) {
            val p = (1f - linaGoldenWaveFxTimer / linaGoldenWaveFxDuration).coerceIn(0f, 1f)
            val a = if (p < 0.75f) 0.98f else ((1f - p) / 0.25f).coerceIn(0f, 1f)
            val wavePos = Vec3(
                lerp(linaGoldenWaveStartPos.x, linaGoldenWaveTargetPos.x, (p * 1.3f).coerceIn(0f, 1f)),
                lerp(linaGoldenWaveStartPos.y, linaGoldenWaveTargetPos.y, (p * 1.3f).coerceIn(0f, 1f)),
                lerp(linaGoldenWaveStartPos.z, linaGoldenWaveTargetPos.z, (p * 1.3f).coerceIn(0f, 1f)),
            )
            val dirYaw = Math.toDegrees(yawFromDir(linaGoldenWaveTargetPos.x - linaGoldenWaveStartPos.x, linaGoldenWaveTargetPos.z - linaGoldenWaveStartPos.z).toDouble()).toFloat()
            // Double spinning rune circles under Lina as she launches the wave
            drawUnlitEffect(envMeshes.magicCircle, linaGoldenWaveStartPos.x, 0.06f, linaGoldenWaveStartPos.z, globalTime * 180f, 0f, 2.4f + p * 1.2f, 1f, 2.4f + p * 1.2f, 1.0f, 0.84f, 0.28f, a * 0.88f)
            // Triple soaring golden crescent blades sweeping toward the enemy!
            for (i in 0 until 3) {
                val off = (i - 1) * 0.55f
                drawUnlitEffect(envMeshes.slashArc, wavePos.x, wavePos.y + off * 0.45f, wavePos.z, dirYaw + off * 28f, 90f, 1.95f + p * 1.55f, 1.3f, 1.95f + p * 1.55f, 1.0f, if (i == 1) 0.92f else 0.76f, if (i == 1) 0.44f else 0.18f, a * 0.95f)
            }
            if (p > 0.35f) {
                drawUnlitEffect(envMeshes.magicPillar, linaGoldenWaveTargetPos.x, 0f, linaGoldenWaveTargetPos.z, globalTime * 220f, 0f, 1.45f, 1.65f, 1.45f, 1.0f, 0.84f, 0.26f, a * 0.88f)
                drawUnlitEffect(envMeshes.waveRing, linaGoldenWaveTargetPos.x, 0.28f, linaGoldenWaveTargetPos.z, -globalTime * 180f, 0f, 1.6f + p * 4.2f, 1.5f, 1.6f + p * 4.2f, 1.0f, 0.68f, 0.18f, a * 0.82f)
            }
        }

        // 1f. LINA DECAPITAÇÃO TESOURA (lina_4 ULTIMATE AoE!): Colossal dual circles, 8 fissures, flying stone slabs, pillars on EVERY enemy!
        if (linaUltimateVfxTimer > 0.02f) {
            val p = (1f - linaUltimateVfxTimer / linaUltimateVfxDuration).coerceIn(0f, 1f)
            val a = if (p < 0.78f) 0.98f else ((1f - p) / 0.22f).coerceIn(0f, 1f)
            val grow = (p / 0.28f).coerceIn(0f, 1f)
            val rad = 1.6f + grow * 6.4f
            drawUnlitEffect(envMeshes.magicCircle, linaUltimateVfxPos.x, 0.04f, linaUltimateVfxPos.z, globalTime * 145f, 0f, rad, 1f, rad, 1.0f, 0.84f, 0.24f, a * 0.94f)
            drawUnlitEffect(envMeshes.magicCircle, linaUltimateVfxPos.x, 0.14f, linaUltimateVfxPos.z, -globalTime * 185f, 0f, rad * 0.72f, 1f, rad * 0.72f, 1.0f, 0.22f, 0.36f, a * 0.84f)
            // 8 golden-crimson radial ground fissures!
            for (i in 0 until 8) {
                drawUnlitEffect(
                    spellVfxMeshes.dragonFissure,
                    linaUltimateVfxPos.x, 0.03f, linaUltimateVfxPos.z,
                    i * 45f + 22f, 0f,
                    1.12f, 1.0f, 0.45f + grow * 1.25f,
                    1.0f, if (i % 2 == 0) 0.84f else 0.24f, if (i % 2 == 0) 0.24f else 0.36f,
                    a * 0.95f,
                )
            }
            // 12 tumbling stone slabs hurled skyward by the giant scissor slam!
            for (i in 0 until 12) {
                val ang = i * (2f * PI.toFloat() / 12f) + p * 0.45f
                val dist = 2.0f + grow * 4.5f
                val sy = sin((p * 1.15f).coerceIn(0f, 1f) * PI.toFloat()) * (1.4f + (i % 3) * 0.65f)
                drawUnlitEffect(
                    spellVfxMeshes.floorSlab,
                    linaUltimateVfxPos.x + sin(ang) * dist, sy + 0.12f, linaUltimateVfxPos.z + cos(ang) * dist,
                    Math.toDegrees(ang.toDouble()).toFloat(), 28f + p * 140f * (if (i % 2 == 0) 1f else -1f),
                    1.05f, 1.05f, 1.05f,
                    1.0f, 0.76f, 0.34f, a * 0.92f,
                    rotZDeg = (i % 3 - 1) * 20f,
                )
            }
            // Crossed giant guillotine slash rings tearing through the sky & pillars on EVERY living enemy!
            if (p >= 0.48f) {
                val gp = ((p - 0.48f) / 0.52f).coerceIn(0f, 1f)
                val gs = 2.2f + gp * 3.8f
                drawUnlitEffect(envMeshes.slashArc, linaUltimateVfxPos.x, 1.6f, linaUltimateVfxPos.z, globalTime * 120f, 42f, gs, 1.4f, gs, 1.0f, 0.88f, 0.28f, a * 0.96f, rotZDeg = 38f)
                drawUnlitEffect(envMeshes.slashArc, linaUltimateVfxPos.x, 1.6f, linaUltimateVfxPos.z, -globalTime * 120f, -42f, gs, 1.4f, gs, 1.0f, 0.22f, 0.38f, a * 0.96f, rotZDeg = -38f)
                for (s in livingEnemySlots()) {
                    val h = 1.45f + sin(gp * PI.toFloat()) * 1.1f
                    drawUnlitEffect(envMeshes.magicPillar, s.entity.pos.x, 0f, s.entity.pos.z, globalTime * 240f, 0f, 1.28f, h, 1.28f, 1.0f, 0.82f, 0.24f, a * 0.92f)
                    drawUnlitEffect(envMeshes.magicPillar, s.entity.pos.x, 0f, s.entity.pos.z, -globalTime * 280f, 0f, 0.85f, h * 1.25f, 0.85f, 1.0f, 0.22f, 0.38f, a * 0.86f)
                }
                val wr = 1.8f + gp * 8.6f
                drawUnlitEffect(envMeshes.waveRing, linaUltimateVfxPos.x, 0.45f + gp * 1.1f, linaUltimateVfxPos.z, globalTime * 210f, 0f, wr, 1.6f, wr, 1.0f, 0.82f, 0.24f, a * 0.90f)
                drawUnlitEffect(envMeshes.waveRing, linaUltimateVfxPos.x, 1.25f, linaUltimateVfxPos.z, -globalTime * 230f, 0f, wr * 0.82f, 1.5f, wr * 0.82f, 1.0f, 0.22f, 0.36f, a * 0.86f)
            }
        }

        // 2. Active 3-clone flash attacking target from flanking angles (sp_3, sp_5, sp_7)
        if (spActiveCloneFlashTimer > 0.02f) {
            val alpha = (spActiveCloneFlashTimer / 0.36f).coerceIn(0f, 1f) * 0.78f
            for (k in 0 until 3) {
                val ang = k * (2f * PI.toFloat() / 3f) + spCloneIndex * 0.9f
                val dist = 1.35f + (1f - alpha) * 0.55f
                val cx = spCloneTargetPos.x + sin(ang) * dist
                val cz = spCloneTargetPos.z + cos(ang) * dist
                val faceYaw = Math.toDegrees(yawFromDir(spCloneTargetPos.x - cx, spCloneTargetPos.z - cz).toDouble()).toFloat()
                drawHeroShadowClone(cx, spCloneTargetPos.y, cz, faceYaw, spCloneColor.first, spCloneColor.second, spCloneColor.third, alpha)
            }
        }

        // 3. Colossal Sky Greatsword plunging from the dark sky (sp_3 & sp_7)
        if (spSkySwordTimer > 0.01f) {
            val p = (1f - spSkySwordTimer / spSkySwordDuration).coerceIn(0f, 1f)
            val drop = (p / 0.24f).coerceIn(0f, 1f)
            val swordY = spSkySwordPos.y + (1f - drop * drop) * 11.5f - 0.15f
            val alpha = if (p < 0.72f) 0.96f else ((1f - p) / 0.28f).coerceIn(0f, 1f)
            val c = spSkySwordColor
            drawUnlitEffect(envMeshes.magicCircle, spSkySwordPos.x, spSkySwordPos.y + 0.04f, spSkySwordPos.z, globalTime * 220f, 0f, 2.2f * spSkySwordScale, 1f, 2.2f * spSkySwordScale, c.first, c.second, c.third, alpha * 0.85f)
            drawUnlitEffect(spellVfxMeshes.giantSword, spSkySwordPos.x, swordY, spSkySwordPos.z, 25f, 0f, spSkySwordScale, spSkySwordScale, spSkySwordScale, c.first, c.second, c.third, alpha)
            if (drop >= 0.95f) {
                val r = 1.4f + (p - 0.24f).coerceAtLeast(0f) * 5.2f
                drawUnlitEffect(envMeshes.waveRing, spSkySwordPos.x, spSkySwordPos.y + 0.22f, spSkySwordPos.z, globalTime * 180f, 0f, r, 1.35f, r, c.first, c.second, c.third, alpha * 0.85f)
            }
        }

        // 4. Giant Arena-Shattering Magic Circle + 12 flying floor slabs (sp_6)
        if (spCircleTimer > 0.01f) {
            val p = (1f - spCircleTimer / spCircleDuration).coerceIn(0f, 1f)
            val expand = (p / 0.28f).coerceIn(0f, 1f)
            val alpha = if (p < 0.72f) 0.92f else ((1f - p) / 0.28f).coerceIn(0f, 1f)
            val radius = 1.2f + expand * 5.4f
            val c = spCircleColor
            drawUnlitEffect(envMeshes.magicCircle, spCirclePos.x, 0.05f, spCirclePos.z, globalTime * 90f, 0f, radius, 1f, radius, c.first, c.second, c.third, alpha)
            drawUnlitEffect(envMeshes.magicCircle, spCirclePos.x, 0.14f, spCirclePos.z, -globalTime * 135f, 0f, radius * 0.72f, 1f, radius * 0.72f, 0.88f, 0.98f, 1.0f, alpha * 0.75f)
            // 12 shattered stone floor slabs erupting upward & tumbling along the magic circle perimeter!
            for (i in 0 until 12) {
                val ang = i * (2f * PI.toFloat() / 12f) + p * 0.35f
                val dist = 1.8f + expand * 4.2f
                val sy = sin((p * 1.15f).coerceIn(0f, 1f) * PI.toFloat()) * (1.25f + (i % 3) * 0.55f)
                val sx = spCirclePos.x + sin(ang) * dist
                val sz = spCirclePos.z + cos(ang) * dist
                drawUnlitEffect(
                    spellVfxMeshes.floorSlab, sx, sy + 0.1f, sz,
                    Math.toDegrees(ang.toDouble()).toFloat(),
                    24f + p * 120f * (if (i % 2 == 0) 1f else -1f),
                    1.05f, 1.05f, 1.05f,
                    0.56f, 0.86f, 1.0f, alpha * 0.92f,
                    rotZDeg = (i % 3 - 1) * 18f,
                )
            }
            // Towering frost pillars erupting over every enemy inside the giant circle
            for (s in livingEnemySlots()) {
                drawUnlitEffect(envMeshes.magicPillar, s.entity.pos.x, 0f, s.entity.pos.z, globalTime * 180f, 0f, 1.15f, 1.25f + expand * 0.6f, 1.15f, 0.34f, 0.90f, 1.0f, alpha * 0.82f)
            }
        }

        // 5. Erupting Magma Pillar for Fenda Ígnea dunk & Execução Vulcânica!
        if (spMagmaPillarTimer > 0.01f) {
            val a = (spMagmaPillarTimer / 1.15f).coerceIn(0f, 1f)
            val inv = 1f - a
            drawUnlitEffect(envMeshes.magicPillar, spMagmaPillarPos.x, 0f, spMagmaPillarPos.z, globalTime * 210f, 0f, 1.45f + inv * 0.5f, 1.6f + inv * 0.7f, 1.45f + inv * 0.5f, 1.0f, 0.36f, 0.08f, a * 0.92f)
            drawUnlitEffect(envMeshes.magicPillar, spMagmaPillarPos.x, 0f, spMagmaPillarPos.z, -globalTime * 240f, 0f, 0.82f, 1.9f, 0.82f, 1.0f, 0.88f, 0.32f, a * 0.85f)
            drawUnlitEffect(envMeshes.waveRing, spMagmaPillarPos.x, 0.2f + inv * 1.1f, spMagmaPillarPos.z, globalTime * 150f, 0f, 1.8f + inv * 3.8f, 1.4f, 1.8f + inv * 3.8f, 1.0f, 0.44f, 0.14f, a * 0.82f)
        }

        // 6. Fúria do Dragão (sp_8, Lv 32): 8 glowing radial ground cracks + erupting fire & Heaven & Earth cyan pillars + soaring dragon!
        if (spDragonFuryTimer > 0.01f) {
            val p = (1f - spDragonFuryTimer / spDragonFuryDuration).coerceIn(0f, 1f)
            val alpha = if (p < 0.78f) 0.96f else ((1f - p) / 0.22f).coerceIn(0f, 1f)
            val crackGrow = (p / 0.28f).coerceIn(0f, 1f)
            // Expanding golden-orange + white-cyan dual runic circles beneath hero's blade!
            val rad = 1.4f + crackGrow * 6.0f
            drawUnlitEffect(envMeshes.magicCircle, spDragonFuryPos.x, 0.04f, spDragonFuryPos.z, globalTime * 120f, 0f, rad, 1f, rad, 1.0f, 0.56f, 0.14f, alpha * 0.92f)
            drawUnlitEffect(envMeshes.magicCircle, spDragonFuryPos.x, 0.12f, spDragonFuryPos.z, -globalTime * 160f, 0f, rad * 0.70f, 1f, rad * 0.70f, 0.72f, 0.96f, 1.0f, alpha * 0.78f)
            // 8 jagged glowing fissures radiating outward from the sword impact point!
            for (i in 0 until 8) {
                val angDeg = i * 45f + 12f
                drawUnlitEffect(
                    spellVfxMeshes.dragonFissure,
                    spDragonFuryPos.x, 0.03f, spDragonFuryPos.z,
                    angDeg, 0f,
                    1.05f, 1.0f, 0.45f + crackGrow * 1.15f,
                    if (i % 2 == 0) 1.0f else 0.72f,
                    if (i % 2 == 0) 0.56f else 0.95f,
                    if (i % 2 == 0) 0.14f else 1.0f,
                    alpha * 0.95f,
                )
            }
            // Staggered towering orange fire & white-cyan energy pillars erupting across the ENTIRE arena!
            if (p >= 0.12f) {
                val ep = ((p - 0.12f) / 0.88f).coerceIn(0f, 1f)
                for (i in 0 until 8) {
                    val delay = (i % 4) * 0.10f
                    val local = ((ep - delay) / 0.55f).coerceIn(0f, 1f)
                    if (local <= 0.02f) continue
                    val ang = i * (2f * PI.toFloat() / 8f) + ep * 0.15f
                    val dist = 2.6f + (i % 2) * 2.2f
                    val px = spDragonFuryPos.x + sin(ang) * dist
                    val pz = spDragonFuryPos.z + cos(ang) * dist
                    val hScale = sin(local * PI.toFloat() * 0.75f).coerceAtLeast(0.15f) * 1.45f
                    val isCyan = (p >= 0.46f && i % 2 == 1)
                    drawUnlitEffect(
                        spellVfxMeshes.dragonPillar,
                        px, -0.1f, pz,
                        globalTime * (if (i % 2 == 0) 200f else -200f), 0f,
                        0.95f + local * 0.35f, hScale, 0.95f + local * 0.35f,
                        if (isCyan) 0.72f else 1.0f,
                        if (isCyan) 0.96f else 0.58f,
                        if (isCyan) 1.0f else 0.16f,
                        alpha * 0.90f,
                    )
                }
                // Direct pillars erupting straight through EVERY living enemy!
                for (s in livingEnemySlots()) {
                    val h = 1.35f + sin(ep * PI.toFloat()) * 0.85f
                    drawUnlitEffect(spellVfxMeshes.dragonPillar, s.entity.pos.x, -0.05f, s.entity.pos.z, globalTime * 240f, 0f, 1.25f, h, 1.25f, 1.0f, 0.54f, 0.12f, alpha * 0.92f)
                    if (p >= 0.46f) {
                        drawUnlitEffect(envMeshes.magicPillar, s.entity.pos.x, 0f, s.entity.pos.z, -globalTime * 260f, 0f, 0.92f, h * 1.25f, 0.92f, 0.78f, 0.97f, 1.0f, alpha * 0.84f)
                    }
                }
            }
            // Horned 3D Fire Dragon spiraling majestically upward from the central impact crater!
            if (p in 0.25f..0.88f) {
                val dp = ((p - 0.25f) / 0.63f).coerceIn(0f, 1f)
                for (seg in 6 downTo 0) {
                    val sp = (dp - seg * 0.055f).coerceIn(0f, 1f)
                    val ang = sp * 2f * PI.toFloat() * 1.35f
                    val dx = spDragonFuryPos.x + sin(ang) * (1.8f + sp * 2.2f)
                    val dy = 0.65f + sp * 6.4f
                    val dz = spDragonFuryPos.z + cos(ang) * (1.8f + sp * 2.2f)
                    val sc = if (seg == 0) 1.35f else (1.02f - seg * 0.08f)
                    val mesh = if (seg == 0) spellVfxMeshes.dragonHead else spellVfxMeshes.dragonSegment
                    drawUnlitEffect(mesh, dx, dy, dz, Math.toDegrees(ang.toDouble()).toFloat() + 90f, -24f, sc, sc, sc, 1.0f, if (seg == 0) 0.64f else 0.42f, 0.12f, alpha * 0.96f)
                }
            }
            // Final Heaven & Earth expanding shockwave rings
            val waveR = 1.6f + p * 8.2f
            drawUnlitEffect(envMeshes.waveRing, spDragonFuryPos.x, 0.35f + p * 0.9f, spDragonFuryPos.z, globalTime * 190f, 0f, waveR, 1.5f, waveR, 1.0f, 0.72f, 0.20f, alpha * 0.82f)
            if (p >= 0.46f) {
                val cw = 1.2f + ((p - 0.46f) / 0.54f) * 8.6f
                drawUnlitEffect(envMeshes.waveRing, spDragonFuryPos.x, 1.15f, spDragonFuryPos.z, -globalTime * 210f, 0f, cw, 1.6f, cw, 0.76f, 0.97f, 1.0f, alpha * 0.86f)
            }
        }
    }

    private fun renderActiveSpellCast(spell: SkillDef, t: Float, burstT: Float) {
        val elems = spell.elements
        val primary = colorTriple(elems.firstOrNull()?.colorHex ?: 0xFF72EFDD)
        val secondary = colorTriple((elems.getOrNull(1) ?: elems.firstOrNull())?.colorHex ?: 0xFFFFE599)
        val start = activeSpellStartPos + Vec3(0f, 1.38f, 0f)
        val end = activeSpellTargetPos + Vec3(0f, 1.25f, 0f)
        val dir = (end - start).let { if (it.lengthSq() > 0.001f) it.normalized() else Vec3(0f, 0f, 1f) }
        val fwdYaw = Math.toDegrees(yawFromDir(dir.x, dir.z).toDouble()).toFloat()
        val id = spell.id
        val living = livingEnemySlots()
        val groupCenter = if (living.isEmpty()) activeSpellTargetPos else {
            var sx = 0f; var sz = 0f
            living.forEach { sx += it.entity.pos.x; sz += it.entity.pos.z }
            Vec3(sx / living.size, 0f, sz / living.size)
        }

        // Phase A (0..0.38): Summoning orb + rune halo forming in front of caster
        if (t < 0.42f && burstT <= 0.01f && id != "mp3_magma") {
            val form = (t / 0.38f).coerceIn(0f, 1f)
            val orbPos = start + dir * 0.95f + Vec3(0f, sin(globalTime * 10f) * 0.08f, 0f)
            val s = 0.25f + form * (if (spell.grade >= 3) 1.45f else 1.0f)
            drawUnlitEffect(envMeshes.magicOrb, orbPos.x, orbPos.y, orbPos.z, globalTime * 220f, 0f, s, s, s, primary.first, primary.second, primary.third, 0.72f * form)
            drawUnlitEffect(envMeshes.magicOrb, orbPos.x, orbPos.y, orbPos.z, -globalTime * 260f, 0f, s * 0.58f, s * 0.58f, s * 0.58f, 1f, 0.98f, 0.92f, 0.85f * form)
            drawUnlitEffect(envMeshes.waveRing, orbPos.x, orbPos.y, orbPos.z, fwdYaw, 90f, s * 0.9f, 1f, s * 0.9f, secondary.first, secondary.second, secondary.third, 0.58f * form)
        }

        // Dedicated signature visuals per spell!
        when (id) {
            "mp1_water" -> {
                // Ground hydro geyser bursting up + diagonal falling razor ice shard!
                if (t >= 0.32f) {
                    val p = ((t - 0.32f) / 0.36f).coerceIn(0f, 1f)
                    val sx = lerp(activeSpellTargetPos.x + 3.4f, activeSpellTargetPos.x, p)
                    val sy = lerp(6.8f, activeSpellTargetPos.y + 0.6f, p)
                    val sz = lerp(activeSpellTargetPos.z - 2.2f, activeSpellTargetPos.z, p)
                    drawUnlitEffect(spellVfxMeshes.iceShard, sx, sy, sz, -42f, 142f, 1.35f, 1.65f, 1.35f, 0.44f, 0.92f, 1.0f, (1f - p * 0.25f) * 0.96f)
                }
                if (burstT > 0.02f) {
                    val inv = 1f - burstT
                    drawUnlitEffect(envMeshes.magicPillar, activeSpellTargetPos.x, 0f, activeSpellTargetPos.z, -globalTime * 190f, 0f, 1.15f + inv * 0.4f, 1.35f + inv * 0.65f, 1.15f + inv * 0.4f, 0.26f, 0.84f, 1.0f, burstT * 0.9f)
                    drawUnlitEffect(envMeshes.waveRing, activeSpellTargetPos.x, 0.18f + inv * 0.8f, activeSpellTargetPos.z, globalTime * 180f, 0f, 1.3f + inv * 2.1f, 1.2f, 1.3f + inv * 2.1f, 0.52f, 0.96f, 1.0f, burstT * 0.85f)
                }
            }
            "mp1_fire" -> {
                if (t in 0.34f..0.68f && burstT <= 0.01f) {
                    val fly = ((t - 0.34f) / 0.30f).coerceIn(0f, 1f)
                    val cur = Vec3(lerp(start.x, end.x, fly), lerp(start.y, end.y, fly) + sin(fly * PI.toFloat()) * 0.45f, lerp(start.z, end.z, fly))
                    drawUnlitEffect(envMeshes.magicOrb, cur.x, cur.y, cur.z, globalTime * 380f, 0f, 1.45f, 1.25f, 1.85f, 1.0f, 0.36f, 0.10f, 0.96f)
                    drawUnlitEffect(envMeshes.magicOrb, cur.x, cur.y, cur.z, -globalTime * 320f, 0f, 0.82f, 0.82f, 1.05f, 1.0f, 0.92f, 0.42f, 0.98f)
                }
                if (burstT > 0.02f) {
                    val inv = 1f - burstT
                    drawUnlitEffect(envMeshes.magicPillar, activeSpellTargetPos.x, 0f, activeSpellTargetPos.z, globalTime * 210f, 0f, 1.25f + inv * 0.45f, 1.25f + inv * 0.7f, 1.25f + inv * 0.45f, 1.0f, 0.38f, 0.10f, burstT * 0.9f)
                    drawUnlitEffect(envMeshes.magicOrb, activeSpellTargetPos.x, 1.1f, activeSpellTargetPos.z, globalTime * 280f, 0f, 1.4f + inv * 1.4f, 1.4f + inv * 1.4f, 1.4f + inv * 1.4f, 1.0f, 0.62f, 0.18f, burstT * 0.78f)
                }
            }
            "mp1_earth" -> {
                if (t >= 0.32f || burstT > 0.02f) {
                    val rise = if (burstT > 0.02f) sin((burstT).coerceIn(0f, 1f) * PI.toFloat()).coerceAtLeast(0.2f) else ((t - 0.32f) / 0.3f).coerceIn(0f, 1f)
                    val aScale = if (burstT > 0.02f) burstT else rise
                    drawUnlitEffect(envMeshes.waveRing, activeSpellTargetPos.x, 0.12f, activeSpellTargetPos.z, globalTime * 90f, 0f, 1.4f + (1f - aScale) * 1.8f, 1.2f, 1.4f + (1f - aScale) * 1.8f, 0.86f, 0.66f, 0.36f, aScale * 0.86f)
                    for (k in 0 until 6) {
                        val a = k * (2f * PI.toFloat() / 6f) + 0.25f
                        val rx = activeSpellTargetPos.x + sin(a) * 1.1f
                        val rz = activeSpellTargetPos.z + cos(a) * 1.1f
                        drawUnlitEffect(envMeshes.rockSpike, rx, -0.15f, rz, Math.toDegrees(a.toDouble()).toFloat(), 16f, 1.15f, 1.35f * rise, 1.15f, 0.82f, 0.64f, 0.42f, aScale * 0.96f)
                    }
                    // Crashing boulder chunk from above!
                    val by = lerp(5.2f, 0.8f, ((t - 0.30f) / 0.35f).coerceIn(0f, 1f))
                    drawUnlitEffect(spellVfxMeshes.meteorRock, activeSpellTargetPos.x, by, activeSpellTargetPos.z, globalTime * 220f, globalTime * 140f, 0.46f, 0.46f, 0.46f, 0.78f, 0.62f, 0.42f, aScale * 0.95f)
                }
            }
            "mp1_wind" -> {
                // Swirling funnel whirlwind carrying emerald leaves lifting the target!
                val show = (t >= 0.26f) || burstT > 0.02f
                if (show) {
                    val alpha = if (burstT > 0.02f) burstT else ((t - 0.26f) / 0.20f).coerceIn(0f, 1f)
                    drawUnlitEffect(spellVfxMeshes.cycloneFunnel, activeSpellTargetPos.x, 0.05f, activeSpellTargetPos.z, globalTime * 480f, 0f, 0.65f, 0.95f, 0.65f, 0.46f, 0.98f, 0.82f, alpha * 0.82f)
                    for (k in 0 until 8) {
                        val ang = globalTime * 6.5f + k * (2f * PI.toFloat() / 8f)
                        val r = 0.85f + (k % 3) * 0.42f
                        val ly = 0.4f + ((globalTime * 2.2f + k * 0.45f) % 3.6f)
                        drawUnlitEffect(spellVfxMeshes.leafShard, activeSpellTargetPos.x + sin(ang) * r, ly, activeSpellTargetPos.z + cos(ang) * r, Math.toDegrees(ang.toDouble()).toFloat(), 28f, 1.15f, 1.15f, 1.15f, 0.46f, 1.0f, 0.62f, alpha * 0.92f)
                    }
                }
            }
            "mp2_dragon" -> {
                // Articulated horned 3D fire dragon diving from the dark sky into the single target!
                val p = ((t - 0.20f) / 0.50f).coerceIn(0f, 1f)
                if (t >= 0.20f && burstT <= 0.1f) {
                    for (seg in 6 downTo 0) {
                        val sp = (p - seg * 0.055f).coerceIn(0f, 1f)
                        val arcAng = sp * PI.toFloat() * 1.4f
                        val dx = lerp(activeSpellStartPos.x, activeSpellTargetPos.x, sp) + sin(arcAng) * 2.6f * (1f - sp)
                        val dy = lerp(6.8f, 0.95f, sp) + cos(arcAng) * 1.4f * (1f - sp)
                        val dz = lerp(activeSpellStartPos.z + 1.8f, activeSpellTargetPos.z, sp)
                        val sc = if (seg == 0) 1.25f else (0.95f - seg * 0.08f)
                        val mesh = if (seg == 0) spellVfxMeshes.dragonHead else spellVfxMeshes.dragonSegment
                        drawUnlitEffect(mesh, dx, dy, dz, fwdYaw + sin(arcAng) * 32f, 28f, sc, sc, sc, 1.0f, if (seg == 0) 0.52f else 0.34f, 0.10f, 0.95f)
                    }
                }
                if (burstT > 0.02f) {
                    val inv = 1f - burstT
                    drawUnlitEffect(envMeshes.magicPillar, activeSpellTargetPos.x, 0f, activeSpellTargetPos.z, globalTime * 220f, 0f, 1.65f + inv * 0.6f, 1.7f + inv * 0.7f, 1.65f + inv * 0.6f, 1.0f, 0.38f, 0.08f, burstT * 0.95f)
                    drawUnlitEffect(envMeshes.waveRing, activeSpellTargetPos.x, 0.2f, activeSpellTargetPos.z, globalTime * 160f, 0f, 1.8f + inv * 3.2f, 1.4f, 1.8f + inv * 3.2f, 1.0f, 0.76f, 0.22f, burstT * 0.88f)
                }
            }
            "mp2_cyclone" -> {
                // Massive arena-sweeping funnel cyclone + 14 orbiting emerald leaves hitting ALL enemies!
                if (t >= 0.22f || burstT > 0.02f) {
                    val alpha = if (burstT > 0.02f) burstT else ((t - 0.22f) / 0.24f).coerceIn(0f, 1f)
                    drawUnlitEffect(spellVfxMeshes.cycloneFunnel, groupCenter.x, 0.05f, groupCenter.z, globalTime * 540f, 0f, 1.55f, 1.35f, 1.55f, 0.42f, 1.0f, 0.86f, alpha * 0.85f)
                    for (k in 0 until 14) {
                        val ang = globalTime * 7.2f + k * (2f * PI.toFloat() / 14f)
                        val r = 1.4f + (k % 4) * 0.95f
                        val ly = 0.5f + ((globalTime * 2.8f + k * 0.42f) % 5.0f)
                        drawUnlitEffect(spellVfxMeshes.leafShard, groupCenter.x + sin(ang) * r, ly, groupCenter.z + cos(ang) * r, Math.toDegrees(ang.toDouble()).toFloat(), 32f, 1.45f, 1.45f, 1.45f, 0.44f, 1.0f, 0.62f, alpha * 0.92f)
                    }
                }
            }
            "mp2_volcano" -> {
                // Huge erupting 3D volcano rising from beneath enemies spewing molten pillars AoE!
                val rise = if (burstT > 0.02f) (burstT * 1.4f).coerceIn(0f, 1f) else ((t - 0.22f) / 0.36f).coerceIn(0f, 1f)
                if (rise > 0.02f) {
                    drawUnlitEffect(spellVfxMeshes.volcanoCone, groupCenter.x, -0.3f, groupCenter.z, globalTime * 12f, 0f, 1.28f, 1.25f * rise, 1.28f, 1.0f, 0.46f, 0.16f, rise * 0.96f)
                    if (burstT > 0.02f) {
                        val inv = 1f - burstT
                        drawUnlitEffect(envMeshes.magicPillar, groupCenter.x, 2.2f, groupCenter.z, globalTime * 200f, 0f, 1.75f + inv * 0.5f, 1.8f + inv * 0.8f, 1.75f + inv * 0.5f, 1.0f, 0.34f, 0.08f, burstT * 0.92f)
                        drawUnlitEffect(envMeshes.magicPillar, groupCenter.x, 2.2f, groupCenter.z, -globalTime * 220f, 0f, 0.92f, 2.2f, 0.92f, 1.0f, 0.92f, 0.34f, burstT * 0.88f)
                        drawUnlitEffect(envMeshes.waveRing, groupCenter.x, 0.25f, groupCenter.z, globalTime * 130f, 0f, 2.2f + inv * 4.5f, 1.6f, 2.2f + inv * 4.5f, 1.0f, 0.48f, 0.12f, burstT * 0.86f)
                    }
                }
            }
            "mp2_snow" -> {
                // Fierce diagonal blizzard of 16 ice shards sweeping across ALL enemies!
                if (t >= 0.25f || burstT > 0.02f) {
                    val alpha = if (burstT > 0.02f) burstT else ((t - 0.25f) / 0.20f).coerceIn(0f, 1f)
                    for (k in 0 until 16) {
                        val phase = (globalTime * 2.6f + k * 0.27f) % 1f
                        val ox = ((k % 4) - 1.5f) * 2.3f
                        val oz = ((k / 4) - 1.5f) * 1.9f
                        val sx = groupCenter.x + ox + lerp(4.2f, -1.8f, phase)
                        val sy = lerp(6.8f, 0.1f, phase)
                        val sz = groupCenter.z + oz + lerp(-3.0f, 1.8f, phase)
                        drawUnlitEffect(spellVfxMeshes.iceShard, sx, sy, sz, -42f, 140f, 0.95f, 1.25f, 0.95f, 0.52f, 0.94f, 1.0f, alpha * 0.88f)
                    }
                    if (burstT > 0.02f) {
                        val inv = 1f - burstT
                        drawUnlitEffect(envMeshes.waveRing, groupCenter.x, 0.25f + inv * 0.8f, groupCenter.z, globalTime * 180f, 0f, 2.5f + inv * 4.2f, 1.3f, 2.5f + inv * 4.2f, 0.62f, 0.96f, 1.0f, burstT * 0.85f)
                    }
                }
            }
            "mp2_lightning" -> {
                // Dark sky single-target thunderstrike!
                if (burstT > 0.02f) {
                    drawUnlitEffect(envMeshes.boltPrism, activeSpellTargetPos.x, 0f, activeSpellTargetPos.z, globalTime * 180f, 0f, 1.65f, 1.45f, 1.65f, 1.0f, 0.98f, 0.55f, burstT)
                    drawUnlitEffect(envMeshes.boltPrism, activeSpellTargetPos.x, 0f, activeSpellTargetPos.z, globalTime * 180f + 120f, 0f, 1.15f, 1.45f, 1.15f, 0.72f, 0.90f, 1.0f, burstT * 0.9f)
                    drawUnlitEffect(envMeshes.magicCircle, activeSpellTargetPos.x, 0.05f, activeSpellTargetPos.z, globalTime * 280f, 0f, 2.2f, 1f, 2.2f, 1.0f, 0.96f, 0.45f, burstT * 0.9f)
                }
            }
            "mp3_storm" -> {
                // Near-black sky: multiple forked lightning bolts + blizzard across ALL enemies!
                if (burstT > 0.02f) {
                    for (s in living) {
                        val p = s.entity.pos
                        drawUnlitEffect(envMeshes.boltPrism, p.x, 0f, p.z, globalTime * 200f + s.slotId * 60f, 0f, 1.55f, 1.55f, 1.55f, 1.0f, 0.98f, 0.52f, burstT)
                        drawUnlitEffect(envMeshes.boltPrism, p.x + 0.3f, 0f, p.z - 0.2f, -globalTime * 160f, 0f, 1.05f, 1.55f, 1.05f, 0.56f, 0.92f, 1.0f, burstT * 0.88f)
                        drawUnlitEffect(envMeshes.magicPillar, p.x, 0f, p.z, globalTime * 220f, 0f, 1.0f, 1.4f, 1.0f, 0.38f, 0.88f, 1.0f, burstT * 0.72f)
                    }
                    for (k in 0 until 12) {
                        val phase = (globalTime * 3.0f + k * 0.31f) % 1f
                        drawUnlitEffect(spellVfxMeshes.iceShard, groupCenter.x + ((k % 4) - 1.5f) * 2.5f + lerp(3f, -2f, phase), lerp(7f, 0f, phase), groupCenter.z + ((k / 4) - 1.5f) * 2.0f, -40f, 140f, 1.0f, 1.35f, 1.0f, 0.56f, 0.95f, 1.0f, burstT * 0.85f)
                    }
                }
            }
            "mp3_magma" -> {
                // Apocalyptic Cutscene Meteor descending diagonally from the heavens onto ALL enemies!
                val fall = ((t - 0.14f) / 0.54f).coerceIn(0f, 1f)
                if (t >= 0.14f && burstT <= 0.08f) {
                    val mx = lerp(groupCenter.x + 5.8f, groupCenter.x, fall * fall)
                    val my = lerp(14.5f, 0.75f, fall * fall)
                    val mz = lerp(groupCenter.z - 4.4f, groupCenter.z, fall * fall)
                    drawUnlitEffect(spellVfxMeshes.meteorRock, mx, my, mz, globalTime * 110f, globalTime * 85f, 1.65f, 1.65f, 1.65f, 1.0f, 0.54f, 0.18f, 0.98f)
                    drawUnlitEffect(envMeshes.magicOrb, mx, my, mz, -globalTime * 220f, 0f, 2.25f, 2.25f, 2.25f, 1.0f, 0.38f, 0.08f, 0.62f)
                    drawUnlitEffect(envMeshes.waveRing, mx, my + 0.8f, mz, -38f, 52f, 2.6f, 1.4f, 2.6f, 1.0f, 0.78f, 0.24f, 0.72f)
                    drawUnlitEffect(envMeshes.magicCircle, groupCenter.x, 0.06f, groupCenter.z, globalTime * 240f, 0f, 2.6f + fall * 2.8f, 1f, 2.6f + fall * 2.8f, 1.0f, 0.42f, 0.10f, 0.78f)
                }
                if (burstT > 0.02f) {
                    val inv = 1f - burstT
                    drawUnlitEffect(envMeshes.magicPillar, groupCenter.x, 0f, groupCenter.z, globalTime * 190f, 0f, 2.2f + inv * 0.9f, 2.1f + inv * 0.9f, 2.2f + inv * 0.9f, 1.0f, 0.38f, 0.08f, burstT * 0.96f)
                    drawUnlitEffect(envMeshes.waveRing, groupCenter.x, 0.25f + inv * 1.1f, groupCenter.z, globalTime * 140f, 0f, 2.8f + inv * 5.6f, 1.8f, 2.8f + inv * 5.6f, 1.0f, 0.66f, 0.16f, burstT * 0.92f)
                    drawUnlitEffect(envMeshes.magicOrb, groupCenter.x, 1.2f, groupCenter.z, globalTime * 180f, 0f, 2.2f + inv * 3.8f, 2.2f + inv * 3.8f, 2.2f + inv * 3.8f, 1.0f, 0.82f, 0.26f, burstT * 0.75f)
                }
            }
            "mp3_primordial" -> {
                // 4-Element Absolute Convergence: volcano + cyclone + lightning + frost ring AoE!
                val alpha = if (burstT > 0.02f) burstT else ((t - 0.24f) / 0.28f).coerceIn(0f, 1f)
                if (alpha > 0.02f) {
                    drawUnlitEffect(envMeshes.magicCircle, groupCenter.x, 0.05f, groupCenter.z, globalTime * 140f, 0f, 5.2f, 1f, 5.2f, 1.0f, 0.88f, 0.38f, alpha * 0.92f)
                    drawUnlitEffect(spellVfxMeshes.volcanoCone, groupCenter.x, -0.35f, groupCenter.z, globalTime * 20f, 0f, 0.95f, 0.95f * alpha, 0.95f, 1.0f, 0.48f, 0.16f, alpha * 0.85f)
                    drawUnlitEffect(spellVfxMeshes.cycloneFunnel, groupCenter.x, 0.1f, groupCenter.z, -globalTime * 420f, 0f, 1.45f, 1.25f, 1.45f, 0.45f, 0.96f, 1.0f, alpha * 0.72f)
                    if (burstT > 0.02f) {
                        for (s in living) {
                            drawUnlitEffect(envMeshes.boltPrism, s.entity.pos.x, 0f, s.entity.pos.z, globalTime * 240f, 0f, 1.4f, 1.5f, 1.4f, 1.0f, 0.98f, 0.62f, burstT)
                            drawUnlitEffect(envMeshes.magicPillar, s.entity.pos.x, 0f, s.entity.pos.z, -globalTime * 200f, 0f, 1.1f, 1.6f, 1.1f, 0.34f, 0.92f, 1.0f, burstT * 0.8f)
                        }
                    }
                }
            }
            "mp2_mud" -> {
                if (burstT > 0.02f) {
                    val inv = 1f - burstT
                    val rise = sin(burstT.coerceIn(0f, 1f) * PI.toFloat()).coerceAtLeast(0.2f)
                    for (s in living) {
                        drawUnlitEffect(envMeshes.magicPillar, s.entity.pos.x, 0f, s.entity.pos.z, globalTime * 120f, 0f, 1.15f + inv * 0.4f, 1.1f + rise * 0.5f, 1.15f + inv * 0.4f, 0.66f, 0.44f, 0.22f, burstT * 0.88f)
                        for (k in 0 until 4) {
                            val a = k * (PI.toFloat() / 2f) + 0.4f
                            drawUnlitEffect(envMeshes.rockSpike, s.entity.pos.x + sin(a) * 1.05f, -0.15f, s.entity.pos.z + cos(a) * 1.05f, Math.toDegrees(a.toDouble()).toFloat(), 14f, 1.0f, rise * 1.1f, 1.0f, 0.68f, 0.48f, 0.28f, burstT * 0.92f)
                        }
                    }
                }
            }
            else -> {
                // Buffs & fallback elemental burst
                if (burstT > 0.02f) {
                    val ePos = activeSpellTargetPos
                    val inv = 1f - burstT
                    drawUnlitEffect(envMeshes.magicCircle, ePos.x, ePos.y + 0.04f, ePos.z, globalTime * 220f, 0f, 1.35f + inv * 0.85f, 1f, 1.35f + inv * 0.85f, primary.first, primary.second, primary.third, burstT * 0.92f)
                    drawUnlitEffect(envMeshes.magicPillar, ePos.x, ePos.y, ePos.z, globalTime * 180f, 0f, 1.05f, 1.0f + inv * 0.6f, 1.05f, primary.first, primary.second, primary.third, burstT * 0.82f)
                }
            }
        }
        if (spell.healHp > 0 && burstT > 0.02f) {
            drawUnlitEffect(envMeshes.magicPillar, activeSpellStartPos.x, activeSpellStartPos.y, activeSpellStartPos.z, globalTime * 110f, 0f, 0.88f, 0.75f, 0.88f, 0.32f, 0.96f, 0.65f, burstT * 0.68f)
        }
    }

    private fun renderFirefliesAndSparks() {
        val density = activeSettings.ambientLife.densityMultiplier
        if (density > 0.01f) {
            val fireflyCount = (fireflies.size * density.coerceAtMost(1.3f)).toInt().coerceAtMost(fireflies.size)
            for (i in 0 until fireflyCount) {
                val f = fireflies[i]
                val fx = f.basePos.x + cos(globalTime * f.speed + f.phase) * f.radius
                val fz = f.basePos.z + sin(globalTime * f.speed * 0.8f + f.phase) * f.radius
                val fy = f.basePos.y + sin(globalTime * 1.4f + f.phase) * 0.35f
                val dx = fx - camPos.x; val dz = fz - camPos.z
                if (dx * dx + dz * dz > 26f * 26f) continue
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, fx, fy, fz)
                val pulse = 0.55f + 0.45f * sin(globalTime * 3.5f + f.phase)
                Matrix.scaleM(modelMatrix, 0, 0.65f * pulse, 0.65f * pulse, 0.65f * pulse)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
                GLES30.glUniform3f(unlitShader.uColor, 1.0f, 0.82f, 0.38f)
                GLES30.glUniform1f(unlitShader.uAlphaScale, 0.68f * pulse)
                envMeshes.emberShard.draw()
            }
            // Subtle sparse flying insects (pernilongos) in the Labyrinth forest only
            if (worldZone == WorldZone.LABYRINTH && !inBattlePhase()) {
                val insectCount = (6f * density).toInt().coerceIn(2, 10)
                for (i in 0 until insectCount) {
                    val ang = globalTime * (1.8f + (i % 3) * 0.55f) + i * 1.7f
                    val rad = 1.6f + (i % 4) * 1.1f
                    val ix = heroPos.x + cos(ang) * rad + sin(globalTime * 0.9f + i) * 0.7f
                    val iz = heroPos.z + sin(ang * 1.15f) * rad
                    val iy = 1.35f + sin(globalTime * 4.3f + i * 2.1f) * 0.45f
                    drawUnlitEffect(
                        mesh = beachLifeMeshes.insectMote,
                        x = ix, y = iy, z = iz,
                        rotYDeg = Math.toDegrees(ang.toDouble()).toFloat(),
                        sx = 0.9f, sy = 0.9f, sz = 0.9f,
                        r = 0.72f, g = 0.78f, b = 0.68f,
                        alpha = 0.52f,
                    )
                }
            }
        }
        for (p in particles) {
            val a = (p.life / p.maxLife).coerceIn(0f, 1f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.pos.x, p.pos.y, p.pos.z)
            val sc = p.scale * (0.4f + a * 0.8f)
            Matrix.scaleM(modelMatrix, 0, sc, sc, sc)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            GLES30.glUniform3f(unlitShader.uColor, p.r, p.g, p.b)
            GLES30.glUniform1f(unlitShader.uAlphaScale, a)
            envMeshes.emberShard.draw()
        }
    }

    private fun drawMesh(mesh: GpuMesh, x: Float, y: Float, z: Float, yawDeg: Float = 0f, scale: Float = 1f) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (scale != 1f) Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
        uploadLitMatrix(modelMatrix)
        mesh.draw()
    }

    private fun uploadLitMatrix(model: FloatArray) {
        Matrix.multiplyMM(tempMat2, 0, vpMatrix, 0, model, 0)
        GLES30.glUniformMatrix4fv(litShader.uMvp, 1, false, tempMat2, 0)
        GLES30.glUniformMatrix4fv(litShader.uModel, 1, false, model, 0)
    }

    private fun emitHudSnapshot() {
        var stealthHint = ""
        var stealthPositive = false
        var canAmbush = false
        var alertWarn = false
        val activeList = when (worldZone) {
            WorldZone.CAVERN -> cavernMonsters
            WorldZone.TEST_ROOM -> testRoomMonsters
            else -> monsters
        }
        val mmMonsters = ArrayList<MinimapMonster>(activeList.size)
        for (m in activeList) {
            if (!m.alive) continue
            val dotF = dirFromYaw(m.yaw).dot((heroPos - m.pos).normalized())
            val dist = (heroPos - m.pos).length()
            val isBehind = !m.isAlert && dotF < -0.30f && dist < 5.5f
            if (isBehind && dist < 3.5f) {
                canAmbush = true; stealthHint = "De costas — Emboscada pronta!"; stealthPositive = true
            } else if (m.isAlert) alertWarn = true
            mmMonsters.add(
                MinimapMonster(
                    x = m.pos.x,
                    z = m.pos.z,
                    yaw = m.yaw,
                    alert = m.isAlert,
                    behindReady = isBehind,
                    isBoss = m.archetype == MonsterArchetype.BRUTE,
                    isSpectralWolf = m.archetype == MonsterArchetype.SPECTRAL_WOLF,
                )
            )
        }
        if (alertWarn && !canAmbush) { stealthHint = "Alerta! Não dê as costas!"; stealthPositive = false }

        val spectralAlive = monsters.count { it.alive && it.archetype == MonsterArchetype.SPECTRAL_WOLF }
        val dropPct = (computeIceGlandDropChance(spectralAlive, initialSpectralWolves) * 100f).toInt()
        val nearbyDropPrompt = if (phase == GamePhase.EXPLORE) findNearestCollectibleDrop(2.9f) else null
        val nearbySettlementNpc = if (phase == GamePhase.EXPLORE) {
            val npcs = when (worldZone) {
                WorldZone.VILLAGE, WorldZone.MOUNTAIN_CITY -> SettlementData.layoutFor(worldZone)?.npcs
                WorldZone.INTERIOR -> currentInterior()?.npcs
                else -> null
            }
            npcs?.minByOrNull { npc ->
                val p = settlementNpcStates[npc.id]?.pos ?: npc.startPos
                (p - heroPos).length()
            }?.takeIf { npc ->
                val p = settlementNpcStates[npc.id]?.pos ?: npc.startPos
                (p - heroPos).length() <= 3.65f
            }
        } else null
        val nearbyBuildingDoor = if (phase == GamePhase.EXPLORE && (worldZone == WorldZone.VILLAGE || worldZone == WorldZone.MOUNTAIN_CITY)) {
            InteriorData.doorsFor(worldZone).minByOrNull { (it.doorPos - heroPos).length() }
                ?.takeIf { (it.doorPos - heroPos).length() <= 3.1f }
        } else null
        val nearbyInteriorExit = if (phase == GamePhase.EXPLORE && worldZone == WorldZone.INTERIOR) {
            currentInterior()?.takeIf { (it.exitPos - heroPos).length() <= 2.3f }
        } else null
        val nearbyCavernSwitch = if (phase == GamePhase.EXPLORE && worldZone == WorldZone.CAVERN) {
            cavernMap.puzzles.firstOrNull { puz ->
                puz.id !in solvedCavernPuzzleIds && puz.switchPositions.indices.any { idx ->
                    "${puz.id}_$idx" !in activatedSwitchKeys && (puz.switchPositions[idx] - heroPos).length() <= 3.0f
                }
            }
        } else null
        val nearbyCavernChest = if (phase == GamePhase.EXPLORE && worldZone == WorldZone.CAVERN) {
            cavernMap.chests.firstOrNull { ch ->
                ch.id !in openedCavernChestIds && (ch.pos - heroPos).length() <= 2.95f
            }
        } else null
        val interactPrompt = when {
            phase != GamePhase.EXPLORE -> ""
            nearbyDropPrompt != null -> "Coletar ${nearbyDropPrompt.label}"
            worldZone == WorldZone.GROTTO && (savePointPos - heroPos).length() <= 3.1f -> "Salvar e Restaurar"
            worldZone == WorldZone.GROTTO && !chestOpened && (chestPos - heroPos).length() <= 3.1f -> "Abrir Baú"
            worldZone == WorldZone.CAVERN && (cavernMap.savePointPos - heroPos).length() <= 3.1f -> "Salvar e Restaurar"
            nearbyCavernSwitch != null -> "Ativar Runa"
            nearbyCavernChest != null -> "Abrir Baú"
            worldZone == WorldZone.CAVERN && cavernMap.sunlitExitPos != null && (cavernMap.sunlitExitPos!! - heroPos).length() <= 3.4f -> "Sair para o Mundo"
            worldZone == WorldZone.CAVERN && cavernMap.stairsDownPos != null && (cavernMap.stairsDownPos!! - heroPos).length() <= 3.1f -> "Passagem • Andar ${currentCavernFloor + 1}"
            worldZone == WorldZone.CAVERN && cavernMap.stairsUpPos != null && (cavernMap.stairsUpPos!! - heroPos).length() <= 3.1f -> "Passagem • Andar ${currentCavernFloor - 1}"
            nearbyBuildingDoor != null -> nearbyBuildingDoor.label
            nearbySettlementNpc != null -> when (nearbySettlementNpc.role) {
                NpcRole.SHOP_VILLAGE, NpcRole.SHOP_CITY_GEAR, NpcRole.SHOP_CITY_ARCANE -> "Loja • ${nearbySettlementNpc.name}"
                NpcRole.INN_VILLAGE, NpcRole.INN_CITY -> "Estalagem • ${nearbySettlementNpc.name}"
                else -> "Falar • ${nearbySettlementNpc.name}"
            }
            nearbyInteriorExit != null -> "Sair • ${nearbyInteriorExit.title}"
            worldZone == WorldZone.VILLAGE && hypot(heroPos.x.toDouble(), heroPos.z.toDouble()).toFloat() <= 3.2f -> "Refletir no Poço"
            worldZone == WorldZone.MOUNTAIN_CITY && hypot(heroPos.x.toDouble(), heroPos.z.toDouble()).toFloat() <= 4.6f -> "Refletir na Fonte"
            worldZone == WorldZone.LABYRINTH && oldManState == OldManState.WAITING_AT_DOOR && (oldManPos - heroPos).length() <= 3.35f -> {
                if (stats.hasIceGland) "Entregar Glândula" else "Falar"
            }
            worldZone == WorldZone.LABYRINTH && stats.hasDoorKey && !doorOpened && (labyrinth.exitDoorPos - heroPos).length() <= 3.35f -> "Abrir Porta"
            else -> ""
        }

        val battleInfo = if (inBattlePhase() && battleEnemies.isNotEmpty()) {
            val sel = selectedEnemySlot() ?: battleEnemies.first()
            val elem = RpgCatalog.monsterElementOf(sel.entity.archetype)
            val weak = RpgCatalog.weaknessOf(elem)
            val enemyHudList = battleEnemies.map { slot ->
                val el = RpgCatalog.monsterElementOf(slot.entity.archetype)
                BattleEnemyHudInfo(
                    slotId = slot.slotId,
                    archetype = slot.entity.archetype,
                    name = slot.displayName,
                    hp = slot.entity.hp,
                    maxHp = slot.entity.maxHp,
                    alive = !slot.isDefeated,
                    ip = IpCombatantState(
                        ipProgress = slot.ip,
                        inActZone = slot.isChargingAct,
                        queuedLabel = slot.queuedActionLabel,
                        stalled = slot.ipStallTimer > 0f,
                    ),
                    element = el,
                    weakness = RpgCatalog.weaknessOf(el),
                    hpKnown = slot.entity.archetype in stats.knownEnemyArchetypes,
                    buffs = slot.buffs,
                    isBossCore = slot.isBossCore,
                    isMissStunned = (slot.actMode == ActorActMode.MISS_STUN),
                    stunTurns = slot.stunTurns,
                    level = slot.entity.level,
                )
            }
            BattleHudInfo(
                enemyName = sel.displayName,
                enemyHp = sel.entity.hp,
                enemyMaxHp = sel.entity.maxHp,
                enemyArchetype = sel.entity.archetype,
                initiative = battleInitiative,
                flowState = battleFlow,
                heroIp = IpCombatantState(
                    heroIp,
                    heroIp >= IP_COM_POINT && (heroQueuedAction == BattleAction.MAGIC || heroQueuedAction == BattleAction.SPECIAL),
                    heroQueuedSkill?.name ?: heroQueuedAction?.displayName ?: "",
                    false,
                ),
                enemyIp = IpCombatantState(
                    sel.ip,
                    sel.isChargingAct,
                    sel.queuedActionLabel,
                    sel.ipStallTimer > 0f,
                ),
                bannerText = battleBannerText,
                cancelFlashText = battleCancelFlashText,
                lastDamageText = battleLastDamageText,
                lastDamageToEnemy = battleLastDamageToEnemy,
                turnCount = battleTurnCount,
                selectedWheelIndex = 0,
                arenaPhaseHint = arenaPhaseHint,
                victoryResult = battleVictoryResult,
                enemyElement = elem,
                enemyWeakness = weak,
                enemyHpKnown = sel.entity.archetype in stats.knownEnemyArchetypes,
                enemies = enemyHudList,
                selectedEnemySlotId = sel.slotId,
                heroBuffs = BuffState(heroAtkBuffTurns, heroDefBuffTurns, heroSpdBuffTurns),
                isBossBattle = isBossBattle,
                comboCount = battleComboCount,
                comboDamage = battleComboDamage,
                isTimelineFrozen = (
                    battleFlow == BattleFlowState.HERO_ACTING ||
                        battleFlow == BattleFlowState.ENEMY_ACTING ||
                        (linaInBattle && linaAttackActive && linaAttackSkill != null && linaActMode != ActorActMode.RETREAT_RUN) ||
                        (rafahInBattle && rafahAttackActive && rafahAttackSkill != null && rafahActMode != ActorActMode.RETREAT_RUN)
                    ),
                activeCommandActor = activeCommandActor,
                activeHeroActing = when {
                    rafahAttackActive -> PartyActor.RAFAH
                    linaAttackActive -> PartyActor.LINA
                    battleFlow == BattleFlowState.HERO_ACTING || heroActMode != ActorActMode.NONE -> PartyActor.HERO
                    battleFlow == BattleFlowState.PLAYER_COMMAND -> activeCommandActor
                    else -> null
                },
                linaInBattle = linaInBattle,
                linaIp = if (linaInBattle) {
                    val linaInAct = (linaPendingSkill != null && linaIp >= IP_COM_POINT && !linaAttackActive) || linaCastingMpSpell
                    IpCombatantState(
                        ipProgress = linaIp,
                        inActZone = linaInAct,
                        queuedLabel = linaPendingSkill?.name ?: linaAttackSkill?.name ?: "Tesoura",
                        stalled = false,
                    )
                } else null,
                linaBuffs = BuffState(linaAtkBuffTurns, linaDefBuffTurns, linaSpdBuffTurns),
                rafahInBattle = rafahInBattle,
                rafahIp = if (rafahInBattle) {
                    val rafahInAct = (rafahPendingSkill != null && rafahIp >= IP_COM_POINT && !rafahAttackActive) || rafahCastingMpSpell || rafahCastingSp
                    IpCombatantState(
                        ipProgress = rafahIp,
                        inActZone = rafahInAct,
                        queuedLabel = rafahPendingSkill?.name ?: rafahAttackSkill?.name ?: "Esmeralda",
                        stalled = false,
                    )
                } else null,
                rafahBuffs = BuffState(rafahAtkBuffTurns, rafahDefBuffTurns, rafahSpdBuffTurns),
                isTestRoomBattle = isTestRoomBattle,
            )
        } else null

        // Silent compass points strictly toward the current objective relative to the camera look direction!
        val compassTarget = when {
            worldZone == WorldZone.BEACH -> beachGatePos
            worldZone == WorldZone.WORLD_MAP -> worldCavernNodePos
            worldZone == WorldZone.HIGHLAND_WORLD_MAP -> if ((heroPos - highlandVillageNodePos).length() < (heroPos - highlandCityNodePos).length() && "talked_vil_elder" !in storyFlags) highlandVillageNodePos else highlandCityNodePos
            worldZone == WorldZone.VILLAGE -> SettlementData.villageLayout.exitPos
            worldZone == WorldZone.MOUNTAIN_CITY -> SettlementData.cityLayout.exitPos
            worldZone == WorldZone.INTERIOR -> currentInterior()?.exitPos ?: Vec3.ZERO
            worldZone == WorldZone.CAVERN && currentCavernFloor == 2 && !linaJoined && cavernMap.linaEventPos != null -> cavernMap.linaEventPos!!
            worldZone == WorldZone.CAVERN && cavernMap.puzzles.any { it.id !in solvedCavernPuzzleIds } -> {
                val puz = cavernMap.puzzles.first { it.id !in solvedCavernPuzzleIds }
                val nextIdx = puz.switchPositions.indices.firstOrNull { "${puz.id}_$it" !in activatedSwitchKeys } ?: 0
                puz.switchPositions[nextIdx]
            }
            worldZone == WorldZone.CAVERN && currentCavernFloor < 3 && cavernMap.stairsDownPos != null -> cavernMap.stairsDownPos!!
            worldZone == WorldZone.CAVERN && currentCavernFloor == 3 && cavernMap.sunlitExitPos != null -> cavernMap.sunlitExitPos!!
            worldZone == WorldZone.CAVERN -> cavernMap.savePointPos
            worldZone == WorldZone.GROTTO && dryadDefeated -> grottoExitDoorPos
            worldZone == WorldZone.GROTTO && !dryadDefeated -> dryadStandPos
            worldZone == WorldZone.GROTTO -> savePointPos
            oldManState == OldManState.WAITING_AT_DOOR && stats.hasIceGland && !stats.hasDoorKey -> oldManPos
            else -> labyrinth.exitDoorPos
        }
        val camFwdX = camLook.x - camPos.x
        val camFwdZ = camLook.z - camPos.z
        val targetDirX = compassTarget.x - heroPos.x
        val targetDirZ = compassTarget.z - heroPos.z
        val camAngle = kotlin.math.atan2(camFwdX.toDouble(), camFwdZ.toDouble()).toFloat()
        val targetAngle = kotlin.math.atan2(targetDirX.toDouble(), targetDirZ.toDouble()).toFloat()
        val compassAngleRad = normalizeAngle(camAngle - targetAngle)
        val inDungeonZone = worldZone == WorldZone.LABYRINTH || worldZone == WorldZone.CAVERN

        val dropTags = if (phase == GamePhase.EXPLORE && groundDrops.isNotEmpty()) {
            val wPt = FloatArray(4)
            val cPt = FloatArray(4)
            groundDrops.mapNotNull { d ->
                if (d.collected || d.zone != worldZone) return@mapNotNull null
                wPt[0] = d.pos.x
                wPt[1] = d.pos.y + 0.78f
                wPt[2] = d.pos.z
                wPt[3] = 1f
                Matrix.multiplyMV(cPt, 0, vpMatrix, 0, wPt, 0)
                if (cPt[3] <= 0.1f) return@mapNotNull null
                val sx = ((cPt[0] / cPt[3]) + 1f) * 0.5f
                val sy = (1f - (cPt[1] / cPt[3])) * 0.5f
                if (sx < 0.04f || sx > 0.96f || sy < 0.08f || sy > 0.88f) return@mapNotNull null
                GroundDropHudTag(
                    id = d.id,
                    label = d.label,
                    kindName = d.kind.name,
                    normX = sx,
                    normY = sy,
                    isHighlight = d.isIceGland || d.isEquipment,
                )
            }
        } else emptyList()

        onHudUpdate(
            HudSnapshot(
                phase = phase,
                stats = stats,
                monstersAlive = activeList.count { it.alive },
                monstersTotal = activeList.size,
                inputMode = input.lastMode,
                stealthHint = if (inDungeonZone) stealthHint else "",
                stealthHintPositive = stealthPositive,
                canAmbushNow = if (inDungeonZone) canAmbush else false,
                alertWarning = if (inDungeonZone) alertWarn else false,
                heroX = heroPos.x,
                heroZ = heroPos.z,
                heroYaw = heroYaw,
                worldSize = if (worldZone == WorldZone.CAVERN) cavernMap.worldWidth else labyrinth.worldWidth,
                mapGrid = if (worldZone == WorldZone.CAVERN) cavernMap.mapGridList else cachedMapGrid,
                mapCols = if (worldZone == WorldZone.CAVERN) cavernMap.cols else labyrinth.cols,
                mapRows = if (worldZone == WorldZone.CAVERN) cavernMap.rows else labyrinth.rows,
                tileSize = if (worldZone == WorldZone.CAVERN) cavernMap.tileSize else labyrinth.tileSize,
                minimapMonsters = if (inDungeonZone) mmMonsters else emptyList(),
                battle = battleInfo,
                damageFlashAlpha = damageFlashAlpha,
                screenShake = screenShake,
                joystickConnected = input.joystickConnected,
                spectralWolvesAlive = spectralAlive,
                spectralWolvesTotal = initialSpectralWolves,
                iceGlandDropChancePct = dropPct,
                entranceX = if (worldZone == WorldZone.CAVERN) cavernMap.entrancePos.x else labyrinth.entranceArchPos.x,
                entranceZ = if (worldZone == WorldZone.CAVERN) cavernMap.entrancePos.z else labyrinth.entranceArchPos.z,
                exitDoorX = if (worldZone == WorldZone.CAVERN) cavernMap.chestPos.x else labyrinth.exitDoorPos.x,
                exitDoorZ = if (worldZone == WorldZone.CAVERN) cavernMap.chestPos.z else labyrinth.exitDoorPos.z,
                doorOpened = doorOpened,
                oldManX = oldManPos.x,
                oldManZ = oldManPos.z,
                oldManVisible = worldZone == WorldZone.LABYRINTH && oldManState != OldManState.GONE,
                interactPrompt = interactPrompt,
                dialogueSpeaker = dialogueSpeaker,
                dialogueText = dialogueText,
                dialogueSubtle = dialogueSubtle,
                showDoorThresholdOverlay = false,
                dropBannerText = dropBannerText,
                compassAngleRad = compassAngleRad,
                battleTransitionAlpha = battleTransitionAlpha,
                battleTransitionLabel = battleTransitionLabel,
                battleTransitionPhase = battleTransitionPhase,
                battleBlurFactor = battleBlurFactor,
                battleShatterProgress = battleShatterProgress,
                autoBattleEnabled = autoBattleEnabled,
                autoBattleMode = autoBattleMode,
                hasSavedGame = saveStore?.hasSave() == true,
                worldZone = worldZone,
                interiorTitle = currentInterior()?.title ?: "",
                chestOpened = chestOpened,
                cavernChestOpened = cavernChestOpened,
                dryadDefeated = dryadDefeated,
                saveBannerText = saveBannerText,
                bossIntroActive = grottoBossIntroActive,
                debugMonsterLevel = debugMonsterLevel,
                debugInfiniteMpSp = debugInfiniteMpSp,
                cavernFloor = currentCavernFloor,
                linaJoined = linaJoined,
                linaHp = linaHp,
                linaMaxHp = linaMaxHp,
                linaSp = linaSp,
                linaMaxSp = linaMaxSp,
                linaMp = linaMp,
                linaMaxMp = linaMaxMp,
                linaLevel = linaLevel,
                linaSpProgress = linaSpProgress.toMap(),
                linaElementMastery = linaElementMastery.toMap(),
                linaMpDirectProgress = linaMpDirectProgress.toMap(),
                rafahJoined = rafahJoined,
                rafahHp = rafahHp,
                rafahMaxHp = rafahMaxHp,
                rafahSp = rafahSp,
                rafahMaxSp = rafahMaxSp,
                rafahMp = rafahMp,
                rafahMaxMp = rafahMaxMp,
                rafahLevel = rafahLevel,
                rafahSpProgress = rafahSpProgress.toMap(),
                rafahElementMastery = rafahElementMastery.toMap(),
                rafahMpDirectProgress = rafahMpDirectProgress.toMap(),
                fieldLeader = fieldLeader,
                dialogueHasMore = (cutsceneMode == CutsceneMode.NPC_TALK && dialogueQueueIdx + 1 < dialogueQueue.size),
                dialogueCanDismiss = (cutsceneMode == CutsceneMode.NPC_TALK && !dialogueSubtle),
                shopState = activeShopState,
                innState = activeInnState,
                cavernPuzzlesSolved = solvedCavernPuzzleIds.size,
                cavernPuzzlesTotal = cavernFloors.sumOf { it.puzzles.size },
                cavernChestsOpenedCount = openedCavernChestIds.size,
                cavernChestsTotalCount = cavernFloors.sumOf { it.chests.size },
                worldExitUnlocked = worldExitUnlocked,
                storyFadeAlpha = storyFadeAlpha,
                storyFlashbackSepia = storyFlashbackSepia,
                storyCaptionText = storyCaptionText,
                storySubtitleText = storySubtitleText,
                isOpeningCutscene = (cutsceneMode == CutsceneMode.BEACH_AWAKENING || cutsceneMode == CutsceneMode.BEACH_FLASHBACK),
                fpsEstimate = fpsSmooth.toInt().coerceIn(1, 120),
                groundDropTags = dropTags,
                superCutIn = if (superCutInTimer > 0f && superCutInDuration > 0f) {
                    SuperCutInState(
                        skillName = superCutInName,
                        subtitle = superCutInSubtitle,
                        accentColorHex = superCutInColorHex,
                        secondaryColorHex = superCutInSecondaryHex,
                        progress = (1f - superCutInTimer / superCutInDuration).coerceIn(0f, 1f),
                        isUltimate = superCutInIsUltimate,
                        isMagic = superCutInIsMagic,
                        isLina = superCutInIsLina,
                        isRafah = superCutInIsRafah,
                    )
                } else null,
            )
        )
        if (phase != GamePhase.TITLE && phase != GamePhase.VICTORY && phase != GamePhase.DEFEAT) {
            val nowMs = System.currentTimeMillis()
            if (worldZone != lastRecoveryZone || phase != lastRecoveryPhase || nowMs - lastRecoverySnapshotMs >= 350L) {
                latestRecoverySnapshot = buildCurrentSavedGameData()
                lastRecoverySnapshotMs = nowMs
                lastRecoveryZone = worldZone
                lastRecoveryPhase = phase
            }
        } else {
            latestRecoverySnapshot = null
        }
    }

    private fun performAutoBattleAction(currentTarget: BattleEnemySlot) {
        val living = livingEnemySlots()
        if (living.isEmpty()) return

        // Prefer charging enemies for CANCEL, otherwise prefer Dryad core or current valid target
        val chargingEnemy = living.firstOrNull { it.isChargingAct }
        val core = living.firstOrNull { it.isBossCore }
        val target = chargingEnemy ?: core ?: currentTarget
        selectedEnemySlotId = target.slotId

        val hpRatio = stats.hp.toFloat() / stats.maxHp.coerceAtLeast(1).toFloat()

        // ===== MODO ATAQUE: somente ataques normais, crítico e sustentação com poções =====
        if (autoBattleMode == AutoBattleMode.ATTACK) {
            if (hpRatio < 0.48f && stats.potions > 0) {
                queuePlayerCommand(BattleAction.POTION)
                return
            }
            if (chargingEnemy != null || target.actMode == ActorActMode.MISS_STUN || battleTurnCount % 3 == 1) {
                queuePlayerCommand(BattleAction.CRITICAL)
            } else {
                queuePlayerCommand(BattleAction.COMBO)
            }
            return
        }

        // ===== MODO MAGIA: sustentação total (cura + poções), buffs, cancel com SP/crítico e magias =====
        val unlockedMp = RpgCatalog.mpSkills.filter { RpgCatalog.isSkillUnlocked(it, stats) }
        val unlockedSp = RpgCatalog.spSkills.filter { RpgCatalog.isSkillUnlocked(it, stats) }

        // 1. Emergency Elixir when critically low HP
        if (hpRatio < 0.36f && stats.potions > 0) {
            queuePlayerCommand(BattleAction.POTION)
            return
        }
        // 2. Water heal spell when below 58% HP (falls back to Potion if MP is insufficient)
        val healSpell = unlockedMp.firstOrNull { it.buffType == BuffType.HEAL && stats.mp >= it.cost }
        if (hpRatio < 0.58f) {
            if (healSpell != null) {
                queuePlayerSkill(healSpell.id)
                return
            } else if (stats.potions > 0 && hpRatio < 0.48f) {
                queuePlayerCommand(BattleAction.POTION)
                return
            }
        }
        // 3. Cancel an enemy currently conjuring (prefer cancel-capable SP skill, fallback to CRITICAL)!
        if (chargingEnemy != null) {
            val cancelSp = unlockedSp.firstOrNull { it.canCancel && stats.fury >= it.cost }
            if (cancelSp != null) {
                queuePlayerSkill(cancelSp.id)
            } else {
                queuePlayerCommand(BattleAction.CRITICAL)
            }
            return
        }
        // 4. Keep self-buffs active (SP buff sp_4 or elemental MP buffs)
        if (heroAtkBuffTurns <= 0) {
            val furySpBuff = unlockedSp.firstOrNull { it.id == "sp_4" && stats.fury >= it.cost }
            val atkMpBuff = unlockedMp.firstOrNull { it.buffType == BuffType.ATK_UP && stats.mp >= it.cost + 8 }
            if (furySpBuff != null) { queuePlayerSkill(furySpBuff.id); return }
            if (atkMpBuff != null) { queuePlayerSkill(atkMpBuff.id); return }
        }
        if (heroDefBuffTurns <= 0 && (isBossBattle || hpRatio < 0.72f)) {
            val defBuff = unlockedMp.firstOrNull { it.buffType == BuffType.DEF_UP && stats.mp >= it.cost + 8 }
            if (defBuff != null) { queuePlayerSkill(defBuff.id); return }
        }
        if (heroSpdBuffTurns <= 0 && isBossBattle) {
            val spdBuff = unlockedMp.firstOrNull { it.buffType == BuffType.SPD_UP && stats.mp >= it.cost + 8 }
            if (spdBuff != null) { queuePlayerSkill(spdBuff.id); return }
        }
        // 5. Exploit elemental weakness with best offensive MP spell
        val targetElem = RpgCatalog.monsterElementOf(target.entity.archetype)
        val bestSpell = unlockedMp
            .filter { it.buffType == null && it.healHp == 0 && stats.mp >= it.cost }
            .maxByOrNull { sk ->
                val (mult, _) = RpgCatalog.elementalMultiplier(sk.elements, targetElem)
                sk.powerMult * mult
            }
        if (bestSpell != null && stats.mp >= bestSpell.cost + 4) {
            queuePlayerSkill(bestSpell.id)
            return
        }
        // 6. Use strongest affordable SP finisher
        val bestSp = unlockedSp.filter { stats.fury >= it.cost }.maxByOrNull { it.powerMult }
        if (bestSp != null) {
            queuePlayerSkill(bestSp.id)
            return
        }
        // 7. Reliable Combo (or Critical against stunned enemy)
        queuePlayerCommand(if (target.actMode == ActorActMode.MISS_STUN) BattleAction.CRITICAL else BattleAction.COMBO)
    }

    fun release() {
        if (::litShader.isInitialized) litShader.release()
        if (::unlitShader.isInitialized) unlitShader.release()
        if (::heroMeshes.isInitialized) heroMeshes.release()
        if (::monsterMeshes.isInitialized) monsterMeshes.values.forEach { it.release() }
        if (::envMeshes.isInitialized) envMeshes.release()
        if (::oldManMeshes.isInitialized) oldManMeshes.release()
        if (::dryadMeshes.isInitialized) dryadMeshes.release()
        if (::spellVfxMeshes.isInitialized) spellVfxMeshes.release()
        if (::worldCavernMeshes.isInitialized) worldCavernMeshes.release()
        if (::linaMeshes.isInitialized) linaMeshes.release()
        if (::rafahMeshes.isInitialized) rafahMeshes.release()
        if (::beachLifeMeshes.isInitialized) beachLifeMeshes.release()
        if (::dropMeshes.isInitialized) dropMeshes.release()
        if (::settlementMeshes.isInitialized) settlementMeshes.release()
        if (::interiorMeshes.isInitialized) interiorMeshes.release()
        if (::npcMeshes.isInitialized) npcMeshes.release()
        if (::highlandMeshes.isInitialized) highlandMeshes.release()
    }

    // ------------------- Ground Drops & Chest Ejection -------------------

    private fun commonDropIdForArchetype(type: MonsterArchetype): String? = when (type) {
        MonsterArchetype.STALKER -> RpgCatalog.DROP_SHADOW_FANG_ID
        MonsterArchetype.SPECTRAL_WOLF -> RpgCatalog.DROP_GLACIAL_CLAW_ID
        MonsterArchetype.WRAITH -> RpgCatalog.DROP_SPECTRAL_SHARD_ID
        MonsterArchetype.BRUTE -> RpgCatalog.DROP_ASH_PLATE_ID
        MonsterArchetype.CAVE_CRAWLER -> RpgCatalog.DROP_GLACIAL_CLAW_ID
        MonsterArchetype.STONE_GOLEM -> RpgCatalog.DROP_ASH_PLATE_ID
        MonsterArchetype.ABYSSAL_BAT -> RpgCatalog.DROP_SPECTRAL_SHARD_ID
        MonsterArchetype.FROG_AGILE, MonsterArchetype.FROG_MAGIC_RES, MonsterArchetype.STRAW_DUMMY -> null
        MonsterArchetype.DRYAD_CORE -> RpgCatalog.DROP_DRYAD_HEART_ID
        MonsterArchetype.DRYAD_LEFT_ARM, MonsterArchetype.DRYAD_RIGHT_ARM -> null
    }

    private fun dropKindForArchetype(type: MonsterArchetype): DropKind? = when (type) {
        MonsterArchetype.STALKER -> DropKind.SHADOW_FANG
        MonsterArchetype.SPECTRAL_WOLF -> DropKind.GLACIAL_CLAW
        MonsterArchetype.WRAITH -> DropKind.SPECTRAL_SHARD
        MonsterArchetype.BRUTE -> DropKind.ASH_PLATE
        MonsterArchetype.CAVE_CRAWLER -> DropKind.GLACIAL_CLAW
        MonsterArchetype.STONE_GOLEM -> DropKind.ASH_PLATE
        MonsterArchetype.ABYSSAL_BAT -> DropKind.SPECTRAL_SHARD
        MonsterArchetype.FROG_AGILE, MonsterArchetype.FROG_MAGIC_RES, MonsterArchetype.STRAW_DUMMY -> null
        MonsterArchetype.DRYAD_CORE -> DropKind.HEART
        MonsterArchetype.DRYAD_LEFT_ARM, MonsterArchetype.DRYAD_RIGHT_ARM -> null
    }

    private fun dropKindForItemId(itemId: String): DropKind = when (itemId) {
        RpgCatalog.DROP_ICE_GLAND_ID -> DropKind.ICE_GLAND
        RpgCatalog.DROP_DOOR_KEY_ID -> DropKind.KEY
        RpgCatalog.DROP_SHADOW_FANG_ID -> DropKind.SHADOW_FANG
        RpgCatalog.DROP_GLACIAL_CLAW_ID -> DropKind.GLACIAL_CLAW
        RpgCatalog.DROP_SPECTRAL_SHARD_ID -> DropKind.SPECTRAL_SHARD
        RpgCatalog.DROP_ASH_PLATE_ID -> DropKind.ASH_PLATE
        RpgCatalog.DROP_DRYAD_HEART_ID -> DropKind.HEART
        RpgCatalog.CONSUMABLE_ELIXIR_ID -> DropKind.POTION
        RpgCatalog.CONSUMABLE_ETHER_ID -> DropKind.ETHER
        else -> DropKind.COIN
    }

    private fun spawnChestDrop(zone: WorldZone, origin: Vec3, chestYawDeg: Float, itemId: String, label: String) {
        val rad = Math.toRadians(chestYawDeg.toDouble()).toFloat()
        val fwdX = sin(rad)
        val fwdZ = cos(rad)
        val start = Vec3(origin.x + fwdX * 0.42f, 0.92f, origin.z + fwdZ * 0.42f)
        val drop = GroundDropEntity(
            id = nextDropId++,
            zone = zone,
            kind = DropKind.WEAPON,
            itemId = itemId,
            label = label,
            isEquipment = true,
            pos = start,
            vel = Vec3(fwdX * 3.4f, 6.1f, fwdZ * 3.4f),
            targetGroundY = 0f,
        )
        groundDrops.add(drop)
    }

    private fun spawnPendingBattleDrops(origin: Vec3) {
        if (pendingBattleDrops.isEmpty()) return
        val count = pendingBattleDrops.size
        pendingBattleDrops.forEachIndexed { idx, template ->
            val ang = (idx.toFloat() / count.coerceAtLeast(1)) * (2f * PI.toFloat()) + 0.35f
            val spread = if (count == 1) 0.8f else 2.0f + (idx % 2) * 0.45f
            val vx = cos(ang) * spread
            val vz = sin(ang) * spread
            groundDrops.add(
                template.copy(
                    zone = worldZone,
                    pos = Vec3(origin.x, 0.78f, origin.z),
                    vel = Vec3(vx, 4.9f + (idx % 3) * 0.42f, vz),
                    targetGroundY = 0f,
                    landed = false,
                    age = 0f,
                    collected = false,
                ),
            )
        }
        pendingBattleDrops.clear()
        spawnBurst(origin + Vec3(0f, 0.9f, 0f), 18, 1.0f, 0.86f, 0.32f)
    }

    private fun updateGroundDrops(dt: Float) {
        for (d in groundDrops) {
            if (d.collected || d.zone != worldZone) continue
            d.age += dt
            if (!d.landed) {
                d.vel = Vec3(d.vel.x, d.vel.y - 13.5f * dt, d.vel.z)
                val next = d.pos + d.vel * dt
                val clamped = when (worldZone) {
                    WorldZone.LABYRINTH -> labyrinth.resolveCollision(Vec3(next.x, 0f, next.z), 0.35f)
                    WorldZone.CAVERN -> cavernMap.resolveCollision(Vec3(next.x, 0f, next.z), 0.35f, solvedCavernPuzzleIds)
                    WorldZone.VILLAGE -> SettlementData.villageLayout.resolveCollision(Vec3(next.x, 0f, next.z), 0.35f)
                    WorldZone.MOUNTAIN_CITY -> SettlementData.cityLayout.resolveCollision(Vec3(next.x, 0f, next.z), 0.35f)
                    WorldZone.INTERIOR -> currentInterior()?.resolveCollision(Vec3(next.x, 0f, next.z), 0.35f) ?: Vec3(next.x, 0f, next.z)
                    WorldZone.TEST_ROOM -> Vec3(next.x.coerceIn(-15f, 15f), 0f, next.z.coerceIn(-15f, 15f))
                    else -> Vec3(next.x, 0f, next.z)
                }
                d.pos = Vec3(clamped.x, next.y, clamped.z)
                if (d.pos.y <= d.targetGroundY) {
                    d.pos = Vec3(d.pos.x, d.targetGroundY, d.pos.z)
                    if (abs(d.vel.y) > 2.2f) {
                        d.vel = Vec3(d.vel.x * 0.42f, -d.vel.y * 0.38f, d.vel.z * 0.42f)
                        spawnDust(d.pos + Vec3(0f, 0.06f, 0f), 4, 0.65f, 0.58f, 0.45f)
                    } else {
                        d.vel = Vec3.ZERO
                        d.landed = true
                    }
                }
            }
        }
    }

    private fun updateBattleDissolveDrops(dt: Float) {
        for (d in battleDissolveDrops) {
            d.age += dt
            if (!d.landed) {
                d.vel = Vec3(d.vel.x, d.vel.y - 13.5f * dt, d.vel.z)
                d.pos += d.vel * dt
                if (d.pos.y <= d.targetGroundY) {
                    d.pos = Vec3(d.pos.x, d.targetGroundY, d.pos.z)
                    if (abs(d.vel.y) > 2.1f) {
                        d.vel = Vec3(d.vel.x * 0.45f, -d.vel.y * 0.42f, d.vel.z * 0.45f)
                    } else {
                        d.vel = Vec3.ZERO
                        d.landed = true
                    }
                }
            }
        }
    }

    private fun findNearestCollectibleDrop(maxDist: Float): GroundDropEntity? =
        groundDrops
            .filter { !it.collected && it.zone == worldZone && (it.pos - heroPos).let { d -> hypot(d.x.toDouble(), d.z.toDouble()).toFloat() } <= maxDist }
            .minByOrNull { (it.pos - heroPos).length() }

    private fun collectGroundDrop(drop: GroundDropEntity) {
        if (drop.collected) return
        drop.collected = true
        when {
            drop.isEquipment && drop.itemId != null -> {
                val eq = RpgCatalog.equipById(drop.itemId)
                val newOwned = stats.ownedEquipmentIds + drop.itemId
                stats = when (eq?.slot) {
                    EquipSlot.ARMOR -> stats.copy(ownedEquipmentIds = newOwned, equippedArmorId = drop.itemId)
                    EquipSlot.NECKLACE -> stats.copy(ownedEquipmentIds = newOwned, equippedNecklaceId = drop.itemId)
                    EquipSlot.BRACELET -> stats.copy(ownedEquipmentIds = newOwned, equippedBraceletId = drop.itemId)
                    else -> stats.copy(ownedEquipmentIds = newOwned, equippedWeaponId = drop.itemId)
                }.withRecomputedGear()
                saveCurrentGame()
                dropBannerText = "Coletado e equipado: ${drop.label}!"
                dropBannerTimer = 4.6f
            }
            drop.isIceGland -> {
                val updated = stats.drops.toMutableMap().apply {
                    this[RpgCatalog.DROP_ICE_GLAND_ID] = (this[RpgCatalog.DROP_ICE_GLAND_ID] ?: 0) + 1
                }
                stats = stats.copy(hasIceGland = true, drops = updated)
                dropBannerText = "Coletado: Glândula de Gelo! Entregue ao velho na porta."
                dropBannerTimer = 4.8f
            }
            drop.kind == DropKind.POTION || drop.itemId == RpgCatalog.CONSUMABLE_ELIXIR_ID -> {
                stats = stats.copy(potions = stats.potions + 1)
                dropBannerText = "Coletado: +1 Elixir da Floresta!"
                dropBannerTimer = 3.0f
            }
            drop.kind == DropKind.ETHER || drop.itemId == RpgCatalog.CONSUMABLE_ETHER_ID -> {
                stats = stats.copy(ethers = stats.ethers + 1)
                dropBannerText = "Coletado: +1 Éter de Mana!"
                dropBannerTimer = 3.0f
            }
            drop.coinsAmount > 0 -> {
                stats = stats.copy(coins = stats.coins + drop.coinsAmount)
                dropBannerText = "Coletado: +${drop.coinsAmount} moedas!"
                dropBannerTimer = 2.8f
            }
            drop.itemId != null -> {
                val updated = stats.drops.toMutableMap().apply {
                    this[drop.itemId] = (this[drop.itemId] ?: 0) + 1
                }
                stats = stats.copy(drops = updated)
                dropBannerText = "Coletado: ${drop.label}!"
                dropBannerTimer = 3.0f
            }
        }
        val col = dropMeshes.auraColorFor(drop.kind)
        spawnBurst(drop.pos + Vec3(0f, 0.48f, 0f), 18, col.first, col.second, col.third)
        audioEngine?.playSaveCrystal()
        groundDrops.removeAll { it.collected }
        emitHudSnapshot()
    }

    private fun handleTapWorld(normX: Float, normY: Float) {
        if (phase != GamePhase.EXPLORE || groundDrops.isEmpty()) return
        val worldPt = FloatArray(4)
        val clipPt = FloatArray(4)
        var best: GroundDropEntity? = null
        var bestDist = 0.155f
        for (d in groundDrops) {
            if (d.collected || d.zone != worldZone) continue
            worldPt[0] = d.pos.x
            worldPt[1] = d.pos.y + 0.42f
            worldPt[2] = d.pos.z
            worldPt[3] = 1f
            Matrix.multiplyMV(clipPt, 0, vpMatrix, 0, worldPt, 0)
            if (clipPt[3] <= 0.1f) continue
            val ndcX = clipPt[0] / clipPt[3]
            val ndcY = clipPt[1] / clipPt[3]
            val sx = (ndcX + 1f) * 0.5f
            val sy = (1f - ndcY) * 0.5f
            val dist = hypot((sx - normX).toDouble(), (sy - normY).toDouble()).toFloat()
            if (dist < bestDist) {
                bestDist = dist
                best = d
            }
        }
        if (best != null) {
            collectGroundDrop(best)
        }
    }

    private fun renderGroundDrops(list: List<GroundDropEntity>) {
        if (!::dropMeshes.isInitialized) return
        GLES30.glUniform1f(litShader.uFlash, 0f)
        for (d in list) {
            if (d.collected || d.zone != worldZone) continue
            val bob = if (d.landed) 0.16f + sin(globalTime * 3.8f + d.id) * 0.085f else 0.08f
            val rotY = globalTime * (if (d.kind == DropKind.WEAPON) 105f else 135f) + d.id * 41f
            val scale = when (d.kind) {
                DropKind.WEAPON -> 1.18f
                DropKind.ICE_GLAND, DropKind.HEART -> 1.12f
                else -> 1.0f
            }
            val aura = dropMeshes.auraColorFor(d.kind)
            GLES30.glUniform3f(litShader.uTint, 0.85f + aura.first * 0.25f, 0.85f + aura.second * 0.25f, 0.85f + aura.third * 0.25f)
            GLES30.glUniform1f(litShader.uEmissive, if (d.isIceGland || d.isEquipment) 0.52f + sin(globalTime * 5.0f) * 0.16f else 0.30f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, d.pos.x, d.pos.y + bob, d.pos.z)
            Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
            if (d.kind == DropKind.WEAPON) Matrix.rotateM(modelMatrix, 0, 22f, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
            uploadLitMatrix(modelMatrix)
            dropMeshes.meshFor(d.kind).draw()
        }
        GLES30.glUniform3f(litShader.uTint, 1f, 1f, 1f)
        GLES30.glUniform1f(litShader.uEmissive, 0f)
    }

    private fun renderGroundDropHalos(list: List<GroundDropEntity>) {
        if (!::dropMeshes.isInitialized) return
        for (d in list) {
            if (d.collected || d.zone != worldZone) continue
            val aura = dropMeshes.auraColorFor(d.kind)
            val pulse = 0.88f + sin(globalTime * 4.2f + d.id) * 0.18f
            val baseScale = if (d.isIceGland || d.isEquipment) 1.38f else 0.96f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, d.pos.x, 0.05f, d.pos.z)
            Matrix.scaleM(modelMatrix, 0, baseScale * pulse, 1f, baseScale * pulse)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            GLES30.glUniform3f(unlitShader.uColor, aura.first, aura.second, aura.third)
            GLES30.glUniform1f(unlitShader.uAlphaScale, if (d.isIceGland || d.isEquipment) 0.72f else 0.50f)
            dropMeshes.haloRing.draw()
        }
    }
}
