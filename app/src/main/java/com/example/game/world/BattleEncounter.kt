package com.example.game.world

import com.example.game.engine.MonsterPose
import com.example.game.geometry.MonsterArchetype
import com.example.game.math.Vec3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Playable radius of the dedicated Grandia 2 HD-style circular battle clearing. */
const val BATTLE_ARENA_RADIUS = 9.2f

/** Soft outer camera clamp radius, strictly inside the distant scenic forest ring (~18.5m..25m). */
const val BATTLE_CAMERA_MAX_RADIUS = 14.5f

/**
 * Runtime state for a single enemy slot inside a multi-enemy battle encounter.
 * Map roaming keeps 1 visible leader monster; on engagement, BattleFormationGenerator
 * expands the encounter into 2–3 combatants on the wide circular arena.
 */
enum class ActorActMode {
    NONE,
    RUN_TO_TARGET,
    STRIKE,
    MISS_STUN,
    RETREAT_RUN,
}

class BattleEnemySlot(
    val slotId: Int,
    val entity: MonsterEntity,
    val displayName: String,
    val isLeader: Boolean,
    var homePos: Vec3,
    var ip: Float,
    val ipSpeed: Float,
    var ipStallTimer: Float = 0f,
    var queuedActionLabel: String = "Investida",
    var queuedSkill: SkillDef? = null,
    var queuedIsSkill: Boolean = false,
    var queuedActSpeed: Float = 13.5f,
    var turnToggle: Int = 0,
    var knockbackVel: Vec3 = Vec3.ZERO,
    var runSpeedNorm: Float = 0f,
    var strikeProg: Float = 0f,
    var strikeDur: Float = 0.68f,
    var deathTimer: Float = 0f,
    var deathDustSpawned: Boolean = false,
    var slashVisible: Float = 0f,
    var lastDustTime: Float = 0f,
    var stuckTimer: Float = 0f,
    val pose: MonsterPose = MonsterPose(),
    var haloAngle: Float = 0f,
    var firstAmbushBonus: Boolean = false,
    var atkBuffTurns: Int = 0,
    var defBuffTurns: Int = 0,
    var spdBuffTurns: Int = 0,
    val isBossPart: Boolean = false,
    val isBossCore: Boolean = false,
    var airLiftY: Float = 0f,
    // Concurrent live physical attack / dodge / miss tracking
    var actMode: ActorActMode = ActorActMode.NONE,
    var actTimer: Float = 0f,
    var actHitDone: Boolean = false,
    var lockedTargetPos: Vec3 = Vec3.ZERO,
    var retreatDestPos: Vec3 = Vec3.ZERO,
    var dodgeOffset: Vec3 = Vec3.ZERO,
    var dodgeTimer: Float = 0f,
    var missStunIndicator: Boolean = false,
    var dissolveDropSpawned: Boolean = false,
    var targetIsLina: Boolean = false,
    var targetIsRafah: Boolean = false,
    // Hit-stun / fighting-game recoil state (freezes IP bar & walking while taking hits!)
    var hurtTimer: Float = 0f,
    var hurtMaxTimer: Float = 0.36f,
    var hurtIntensity: Float = 1f,
    var hurtSideSign: Float = 1f,
    // Turn-skipping stun state (e.g., Lina's flying dropkick finisher)
    var stunTurns: Int = 0,
    var stunTimer: Float = 0f,
) {
    val buffs: BuffState
        get() = BuffState(atkTurns = atkBuffTurns, defTurns = defBuffTurns, spdTurns = spdBuffTurns)
    val isDefeated: Boolean
        get() = entity.hp <= 0

    val isChargingAct: Boolean
        get() = entity.hp > 0 && queuedIsSkill && ip >= IP_COM_POINT && stunTurns <= 0

    val effectiveSpeed: Float
        get() = ipSpeed * if (spdBuffTurns > 0) 1.45f else 1.0f

    val isBusyWithNormalAction: Boolean
        get() = actMode != ActorActMode.NONE

    val isInHitStun: Boolean
        get() = hurtTimer > 0f && !isDefeated

    val isStunned: Boolean
        get() = stunTurns > 0 && !isDefeated
}

/**
 * Shared combat rules ensuring hit-stun freezes BOTH timeline IP progression and movement,
 * and melee attacks always close distance after mid-combo retargeting.
 */
object CombatHitRules {
    fun shouldAdvanceIp(hurtTimer: Float, ipStallTimer: Float = 0f, stunTurns: Int = 0): Boolean =
        hurtTimer <= 0f && ipStallTimer <= 0f && stunTurns <= 0

    fun applyStun(slot: BattleEnemySlot, turns: Int = 1, durationSec: Float = 3.2f) {
        if (slot.isDefeated) return
        slot.stunTurns = maxOf(slot.stunTurns, turns)
        slot.stunTimer = maxOf(slot.stunTimer, durationSec)
        slot.ip = minOf(slot.ip, 20f)
        slot.queuedIsSkill = false
        slot.queuedSkill = null
        slot.queuedActionLabel = "Atordoado"
        slot.missStunIndicator = false
    }

    fun shouldAdvanceMovement(hurtTimer: Float): Boolean =
        hurtTimer <= 0f

    fun needsCloseDistanceForMelee(
        attackerPos: Vec3,
        targetPos: Vec3,
        targetHitRadius: Float,
        extraMargin: Float = 1.45f,
    ): Boolean {
        val dx = targetPos.x - attackerPos.x
        val dz = targetPos.z - attackerPos.z
        val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat()
        return dist > (targetHitRadius + extraMargin)
    }

    fun easeOutCubic(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        val inv = 1f - c
        return 1f - inv * inv * inv
    }

    /**
     * Computes enemy ACT-zone charge speed (units/sec across the 25-unit COM→ACT segment).
     * Tuned so both regular foes and Dryad boss parts give players a clear, readable window to react/cancel.
     */
    fun enemyActSpeedFor(
        isBossPart: Boolean,
        isSkill: Boolean,
        skill: SkillDef?,
        baseIpSpeed: Float,
    ): Float {
        if (isBossPart) {
            return if (isSkill && skill != null) {
                (RpgCatalog.effectiveCastSpeed(skill, 3) * 0.56f).coerceIn(5.6f, 8.2f)
            } else if (isSkill) {
                6.8f
            } else {
                (baseIpSpeed * 0.90f).coerceIn(6.2f, 8.6f)
            }
        }
        return if (isSkill && skill != null) {
            (skill.baseCastSpeed * 0.58f).coerceIn(3.8f, 6.8f)
        } else if (isSkill) {
            4.8f
        } else {
            (baseIpSpeed * 0.95f).coerceIn(5.6f, 9.2f)
        }
    }

    /**
     * Computes Lina's backward somersault launch position and pitch rotation after her
     * two-footed flying dropkick recoils off the target's chest.
     * Negative X-rotation tips the head backward (matches KO & victory backflip convention).
     */
    fun computeBackflipState(
        startPos: Vec3,
        foePos: Vec3,
        awayDir: Vec3,
        progress01: Float,
        retreatDistance: Float = 4.9f,
        peakHeight: Float = 2.55f,
        startFlipDeg: Float = 0f,
    ): Triple<Vec3, Float, Float> {
        val k = progress01.coerceIn(0f, 1f)
        val horizT = easeOutCubic(k)
        val dir = Vec3(awayDir.x, 0f, awayDir.z).let {
            if (it.lengthSq() > 0.0001f) it.normalized() else Vec3(0f, 0f, 1f)
        }
        val dest = BattleFormationGenerator.clampToBattleArena(foePos + dir * retreatDistance, 0.55f)
        val pos = Vec3(
            startPos.x + (dest.x - startPos.x) * horizT,
            0f,
            startPos.z + (dest.z - startPos.z) * horizT,
        )
        val jumpY = sin(k * PI.toFloat()) * peakHeight
        val flipDeg = startFlipDeg + (-360f - startFlipDeg) * k
        return Triple(pos, jumpY, flipDeg)
    }
}

/**
 * Grandia I & II-style field enemy detection, alert jump, sprint chase, and territory leash rules.
 */
object FieldChaseRules {
    const val HERO_WALK_SPEED = 6.1f
    const val HERO_SPRINT_SPEED = 7.9f
    const val CHASE_SPEED_MULTIPLIER_VS_HERO = 1.16f
    const val CHASE_SPEED_BOOST = 1.16f
    const val AMBUSH_CHASE_SPEED_BOOST = 1.26f
    const val DEFAULT_LEASH_DISTANCE = 14.0f
    const val AMBUSH_LEASH_DISTANCE = 16.0f
    const val ALERT_HOP_VELOCITY = 4.9f
    const val ALERT_ANTICIPATION_SEC = 0.38f
    const val ALERT_POP_DURATION_SEC = 1.15f
    const val DEAGGRO_POP_DURATION_SEC = 1.05f
    const val MAX_CHASE_STUCK_SEC = 1.85f

    fun leashDistanceFor(isAmbush: Boolean): Float =
        if (isAmbush) AMBUSH_LEASH_DISTANCE else DEFAULT_LEASH_DISTANCE

    fun chaseSpeedMultiplier(isAmbush: Boolean): Float =
        if (isAmbush) AMBUSH_CHASE_SPEED_BOOST else CHASE_SPEED_BOOST

    /**
     * Exact world-space pursuit speed: slightly faster than hero sprint (~9.2 u/s normal, ~10.0 u/s ambush).
     */
    fun chaseSpeedFor(isAmbush: Boolean): Float =
        HERO_SPRINT_SPEED * chaseSpeedMultiplier(isAmbush)

    fun shouldBreakChase(
        distFromOrigin: Float,
        leashDist: Float,
        hasLos: Boolean,
        distToHero: Float,
        visionRange: Float,
        stuckTimer: Float,
    ): Boolean {
        if (distFromOrigin > leashDist) return true
        if (!hasLos && distToHero > visionRange * 1.15f) return true
        if (stuckTimer > MAX_CHASE_STUCK_SEC) return true
        return false
    }
}

/**
 * Pure combat evasion and positional whiff math:
 * - Physical normal and critical attacks CAN be missed (target moved out of reach) or dodged (high speed).
 * - MP spells and SP techniques CANNOT be dodged or missed.
 */
object CombatEvasion {
    const val MAX_DODGE_CHANCE = 0.58f

    fun canBeDodged(isMagicOrSpecial: Boolean): Boolean = !isMagicOrSpecial

    /**
     * Computes dodge probability based on defender speed advantage over attacker speed.
     * Higher speed ratio yields higher dodge chance (0% when equal or slower, up to 58% max).
     */
    fun computeSpeedDodgeChance(defenderSpeed: Float, attackerSpeed: Float): Float {
        val ratio = defenderSpeed / attackerSpeed.coerceAtLeast(1f)
        if (ratio <= 1.05f) return 0f
        return ((ratio - 1.05f) * 0.56f).coerceIn(0f, MAX_DODGE_CHANCE)
    }

    fun isOutOfReach(attackerPos: Vec3, defenderPos: Vec3, maxReach: Float): Boolean {
        val dx = attackerPos.x - defenderPos.x
        val dz = attackerPos.z - defenderPos.z
        val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat()
        return dist > maxReach
    }
}

/**
 * Generates Grandia 2 HD-style multi-enemy battle formations (2–3 foes: 2+1 mixed packs,
 * 3 of the same archetype, or tough pairs) and provides wall-free circular arena positioning math.
 */
object BattleFormationGenerator {

    fun buildFormation(leader: MonsterArchetype, encounterIndex: Int): List<MonsterArchetype> {
        val variant = ((encounterIndex % 3) + 3) % 3
        return when (leader) {
            MonsterArchetype.SPECTRAL_WOLF -> when (variant) {
                0 -> listOf(MonsterArchetype.SPECTRAL_WOLF, MonsterArchetype.SPECTRAL_WOLF, MonsterArchetype.STALKER)
                1 -> listOf(MonsterArchetype.SPECTRAL_WOLF, MonsterArchetype.SPECTRAL_WOLF, MonsterArchetype.SPECTRAL_WOLF)
                else -> listOf(MonsterArchetype.SPECTRAL_WOLF, MonsterArchetype.STALKER, MonsterArchetype.STALKER)
            }
            MonsterArchetype.STALKER -> when (variant) {
                0 -> listOf(MonsterArchetype.STALKER, MonsterArchetype.STALKER, MonsterArchetype.WRAITH)
                1 -> listOf(MonsterArchetype.STALKER, MonsterArchetype.STALKER, MonsterArchetype.STALKER)
                else -> listOf(MonsterArchetype.STALKER, MonsterArchetype.STALKER, MonsterArchetype.BRUTE)
            }
            MonsterArchetype.WRAITH -> when (variant) {
                0 -> listOf(MonsterArchetype.WRAITH, MonsterArchetype.STALKER, MonsterArchetype.STALKER)
                1 -> listOf(MonsterArchetype.WRAITH, MonsterArchetype.WRAITH, MonsterArchetype.STALKER)
                else -> listOf(MonsterArchetype.WRAITH, MonsterArchetype.WRAITH)
            }
            MonsterArchetype.BRUTE -> when (variant) {
                0 -> listOf(MonsterArchetype.BRUTE, MonsterArchetype.STALKER, MonsterArchetype.STALKER)
                1 -> listOf(MonsterArchetype.BRUTE, MonsterArchetype.WRAITH, MonsterArchetype.STALKER)
                else -> listOf(MonsterArchetype.BRUTE, MonsterArchetype.BRUTE)
            }
            MonsterArchetype.CAVE_CRAWLER -> when (variant) {
                0 -> listOf(MonsterArchetype.CAVE_CRAWLER, MonsterArchetype.CAVE_CRAWLER, MonsterArchetype.ABYSSAL_BAT)
                1 -> listOf(MonsterArchetype.CAVE_CRAWLER, MonsterArchetype.ABYSSAL_BAT, MonsterArchetype.ABYSSAL_BAT)
                else -> listOf(MonsterArchetype.CAVE_CRAWLER, MonsterArchetype.STONE_GOLEM)
            }
            MonsterArchetype.STONE_GOLEM -> when (variant) {
                0 -> listOf(MonsterArchetype.STONE_GOLEM, MonsterArchetype.CAVE_CRAWLER, MonsterArchetype.ABYSSAL_BAT)
                1 -> listOf(MonsterArchetype.STONE_GOLEM, MonsterArchetype.ABYSSAL_BAT, MonsterArchetype.ABYSSAL_BAT)
                else -> listOf(MonsterArchetype.STONE_GOLEM, MonsterArchetype.CAVE_CRAWLER)
            }
            MonsterArchetype.ABYSSAL_BAT -> when (variant) {
                0 -> listOf(MonsterArchetype.ABYSSAL_BAT, MonsterArchetype.ABYSSAL_BAT, MonsterArchetype.CAVE_CRAWLER)
                1 -> listOf(MonsterArchetype.ABYSSAL_BAT, MonsterArchetype.CAVE_CRAWLER, MonsterArchetype.CAVE_CRAWLER)
                else -> listOf(MonsterArchetype.ABYSSAL_BAT, MonsterArchetype.STONE_GOLEM)
            }
            MonsterArchetype.FROG_AGILE -> listOf(
                MonsterArchetype.FROG_AGILE,
                MonsterArchetype.FROG_MAGIC_RES,
                MonsterArchetype.FROG_AGILE,
            )
            MonsterArchetype.FROG_MAGIC_RES -> listOf(
                MonsterArchetype.FROG_MAGIC_RES,
                MonsterArchetype.FROG_AGILE,
                MonsterArchetype.FROG_MAGIC_RES,
            )
            MonsterArchetype.DRYAD_CORE,
            MonsterArchetype.DRYAD_LEFT_ARM,
            MonsterArchetype.DRYAD_RIGHT_ARM,
            -> buildDryadBossFormation()
            MonsterArchetype.STRAW_DUMMY -> listOf(MonsterArchetype.STRAW_DUMMY)
        }
    }

    fun buildDryadBossFormation(): List<MonsterArchetype> = listOf(
        MonsterArchetype.DRYAD_CORE,
        MonsterArchetype.DRYAD_LEFT_ARM,
        MonsterArchetype.DRYAD_RIGHT_ARM,
    )

    fun buildTestRoomFrogFormation(): List<MonsterArchetype> = listOf(
        MonsterArchetype.FROG_AGILE,
        MonsterArchetype.FROG_MAGIC_RES,
        MonsterArchetype.FROG_AGILE,
    )

    /**
     * Appends A / B / C suffixes only to archetypes that appear more than once in the formation.
     */
    fun buildDisplayLabels(archetypes: List<MonsterArchetype>): List<String> {
        val counts = archetypes.groupingBy { it }.eachCount()
        val seen = mutableMapOf<MonsterArchetype, Int>()
        val suffixes = charArrayOf('A', 'B', 'C', 'D')
        return archetypes.map { type ->
            if ((counts[type] ?: 0) > 1) {
                val idx = seen.getOrDefault(type, 0)
                seen[type] = idx + 1
                val suffix = if (idx < suffixes.size) suffixes[idx] else (idx + 1).toString()[0]
                "${type.displayName} $suffix"
            } else {
                type.displayName
            }
        }
    }

    /**
     * Summarizes a defeated formation cleanly for the Victory screen header.
     */
    fun buildGroupVictoryTitle(slots: List<BattleEnemySlot>): String {
        if (slots.size == 1) return slots.first().entity.archetype.displayName
        val counts = slots.groupingBy { it.entity.archetype }.eachCount()
        return counts.entries.joinToString(" + ") { (type, count) ->
            if (count > 1) "${count}× ${type.displayName}" else type.displayName
        }
    }

    const val MONSTER_THREAT_MULT = 1.35f
    const val BOSS_DAMAGE_MULT = 1.22f

    fun baseIpSpeedFor(type: MonsterArchetype): Float = when (type) {
        MonsterArchetype.STALKER -> 6.8f
        MonsterArchetype.SPECTRAL_WOLF -> 7.3f
        MonsterArchetype.WRAITH -> 6.2f
        MonsterArchetype.BRUTE -> 4.9f
        MonsterArchetype.CAVE_CRAWLER -> 6.5f
        MonsterArchetype.STONE_GOLEM -> 5.0f
        MonsterArchetype.ABYSSAL_BAT -> 8.2f
        MonsterArchetype.DRYAD_CORE -> 7.4f
        MonsterArchetype.DRYAD_LEFT_ARM -> 8.4f
        MonsterArchetype.DRYAD_RIGHT_ARM -> 7.8f
        MonsterArchetype.FROG_AGILE -> 13.2f
        MonsterArchetype.FROG_MAGIC_RES -> 6.4f
        MonsterArchetype.STRAW_DUMMY -> 6.2f
    }

    fun scaleEnemyHp(baseHp: Int, isLeader: Boolean, groupSize: Int): Int {
        val mult = when {
            groupSize <= 1 -> 1.0f
            groupSize == 2 -> if (isLeader) 0.88f else 0.72f
            else -> if (isLeader) 0.80f else 0.60f
        }
        return (baseHp * mult).toInt().coerceAtLeast(24)
    }

    fun battleDamageScale(groupSize: Int): Float = when {
        groupSize <= 1 -> 1.20f
        groupSize == 2 -> 0.94f
        else -> 0.78f
    }

    fun monsterHpMultiplier(monsterLevel: Int): Float {
        val lv = monsterLevel.coerceIn(1, RpgCatalog.MAX_HERO_LEVEL)
        return 1f + (lv - 1) * 0.14f
    }

    fun monsterAtkMultiplier(monsterLevel: Int): Float {
        val lv = monsterLevel.coerceIn(1, RpgCatalog.MAX_HERO_LEVEL)
        return 1f + (lv - 1) * 0.14f
    }

    fun monsterDefForLevel(baseDef: Float, monsterLevel: Int): Float {
        val lv = monsterLevel.coerceIn(1, RpgCatalog.MAX_HERO_LEVEL)
        return (baseDef + (lv - 1) * 0.004f).coerceIn(0f, 0.72f)
    }

    fun monsterRewardMultiplier(monsterLevel: Int): Float {
        val lv = monsterLevel.coerceIn(1, RpgCatalog.MAX_HERO_LEVEL)
        return 1f + (lv - 1) * 0.12f
    }

    fun initialEnemyPositions(count: Int): List<Vec3> = when {
        count <= 1 -> listOf(Vec3(0f, 0f, -3.2f))
        count == 2 -> listOf(
            Vec3(-2.3f, 0f, -3.0f),
            Vec3(2.3f, 0f, -3.0f),
        )
        else -> listOf(
            Vec3(0f, 0f, -3.6f),     // Leader slightly centered & back
            Vec3(-3.35f, 0f, -2.15f), // Left flanker
            Vec3(3.35f, 0f, -2.15f),  // Right flanker
        )
    }

    /**
     * Clamps any battle combatant smoothly inside the open circular arena floor.
     */
    fun clampToBattleArena(
        pos: Vec3,
        entityRadius: Float,
        arenaRadius: Float = BATTLE_ARENA_RADIUS,
    ): Vec3 {
        val maxR = (arenaRadius - entityRadius).coerceAtLeast(1.0f)
        val dist = hypot(pos.x.toDouble(), pos.z.toDouble()).toFloat()
        if (dist <= maxR || dist <= 0.0001f) {
            return Vec3(pos.x, 0f, pos.z)
        }
        val scale = maxR / dist
        return Vec3(pos.x * scale, 0f, pos.z * scale)
    }

    /**
     * Picks an open tactical flanking position on the expanded arena, keeping clear of
     * other combatants while staying safely inside BATTLE_ARENA_RADIUS.
     */
    fun pickBattleArenaSpot(
        opponentPositions: List<Vec3>,
        preferredAngleRad: Float,
        desiredRadius: Float,
        entityRadius: Float,
        arenaRadius: Float = BATTLE_ARENA_RADIUS,
    ): Vec3 {
        val maxR = (arenaRadius - entityRadius - 0.35f).coerceAtLeast(2.0f)
        val clampedR = desiredRadius.coerceIn(1.8f, maxR)
        val anchor = if (opponentPositions.isEmpty()) {
            Vec3.ZERO
        } else {
            var sx = 0f; var sz = 0f
            opponentPositions.forEach { sx += it.x; sz += it.z }
            Vec3(sx / opponentPositions.size, 0f, sz / opponentPositions.size)
        }

        val angleOffsets = floatArrayOf(0f, 0.45f, -0.45f, 0.9f, -0.9f, 1.45f, -1.45f, PI.toFloat())
        var bestPos = clampToBattleArena(
            Vec3(anchor.x + sin(preferredAngleRad) * clampedR, 0f, anchor.z + cos(preferredAngleRad) * clampedR),
            entityRadius,
            arenaRadius,
        )
        var bestScore = -1e9f

        for (off in angleOffsets) {
            val ang = preferredAngleRad + off
            val cand = clampToBattleArena(
                Vec3(anchor.x + sin(ang) * clampedR, 0f, anchor.z + cos(ang) * clampedR),
                entityRadius,
                arenaRadius,
            )
            var minOppDist = 100f
            for (op in opponentPositions) {
                val dx = cand.x - op.x
                val dz = cand.z - op.z
                val d = hypot(dx.toDouble(), dz.toDouble()).toFloat()
                if (d < minOppDist) minOppDist = d
            }
            val prefPenalty = kotlin.math.abs(off) * 0.45f
            val crowdPenalty = if (minOppDist < 2.25f) (2.25f - minOppDist) * 4.0f else 0f
            val score = minOppDist.coerceAtMost(6.5f) - prefPenalty - crowdPenalty
            if (score > bestScore) {
                bestScore = score
                bestPos = cand
            }
        }
        return bestPos
    }

    /**
     * Gentle combatant-to-combatant separation so multiple enemies never clip into each other.
     */
    fun resolveArenaSeparation(
        pos: Vec3,
        entityRadius: Float,
        others: List<Pair<Vec3, Float>>,
        arenaRadius: Float = BATTLE_ARENA_RADIUS,
    ): Vec3 {
        var x = pos.x
        var z = pos.z
        for ((otherPos, otherRadius) in others) {
            val dx = x - otherPos.x
            val dz = z - otherPos.z
            val minDist = (entityRadius + otherRadius) * 0.96f
            val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat()
            if (dist < minDist) {
                val push = minDist - dist
                val nx = if (dist > 0.001f) dx / dist else 1f
                val nz = if (dist > 0.001f) dz / dist else 0f
                x += nx * push * 0.55f
                z += nz * push * 0.55f
            }
        }
        return clampToBattleArena(Vec3(x, 0f, z), entityRadius, arenaRadius)
    }
}
