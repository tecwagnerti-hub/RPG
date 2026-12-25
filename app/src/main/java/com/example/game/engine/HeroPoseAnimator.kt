package com.example.game.engine

import com.example.game.math.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

/**
 * Distinct Berserker greatsword moves & combat states.
 */
enum class HeroAnimMove {
    IDLE_OR_RUN,
    COMBAT_STANCE,
    COMBO_DIAG_DOWN,     // High-right to low-left diagonal cleave
    COMBO_RISING_UP,     // Low-left to high-right fierce rising slash
    COMBO_WIDE_SWEEP,    // Coiled horizontal reverse cleaver arc
    COMBO_THRUST_LUNGE,  // Piercing two-handed-feel greatsword thrust
    CRIT_OVERHEAD_SLAM,  // Quebra-Elmo: deep coil -> leaping overhead slam
    CRIT_HEAVY_CROSS,    // Talho Brutal: charged cross-body heavy cleave
    SPECIAL_WHIRLWIND,   // Lâmina Negra: accelerating double-spin whirlwind
    SP_AKUMA_GLIDE,      // Fenda Ígnea: Raging Demon low gliding dash
    SP_DUNK_SLAM,        // Fenda Ígnea / Execução: high jump -> vertical magma sword dunk
    SP_FLIP_STAB_CIRCLE, // Círculo Glacial: slow 360 somersault -> blade stabbed into earth
    SP_DRAGON_FURY,      // Fúria do Dragão: gather energy -> high sky leap -> ground slam & hold
    SP_POWER_BUFF,       // Fúria Relâmpago: roaring super-speed & attack aura charge
    GUARD,
    CAST_SPELL,          // Raised summoning palm, drawn greatsword anchored back, heroic flare
    HURT_STAGGER,
    VICTORY_HOLD,
    VICTORY_LEVEL_UP,
    DOOR_PULL,
}

/**
 * Computed world-aligned visual slash ribbon parameters so the glowing arc
 * always matches the exact plane and sweep direction of the greatsword blade!
 */
data class SlashArcVisual(
    val height: Float,
    val tiltXDeg: Float,
    val rollZDeg: Float,
    val yawOffsetDeg: Float,
    val sweepSpeedDeg: Float,
    val scale: Float,
    val r: Float,
    val g: Float,
    val b: Float,
)

/**
 * Smoothly blended joint pose for the articulated Berserker rig.
 * All angles are authored in logical character-space degrees and mapped by ForestRpgRenderer
 * into true OpenGL right-handed coordinates (+Z forward, +Y up, -X right, +X left):
 * - rotateX(-a) swings downward limbs (-Y) FORWARD (+Z).
 * - rotateX(+a) swings downward limbs (-Y) BACKWARD (-Z) -> knee bend is +a, elbow bend is -a.
 * - positive chestTwist/pelvisTwist twists torso toward character's RIGHT (-X in OpenGL).
 * - positive rShRoll lifts RIGHT arm outward (-X in OpenGL); negative lShRoll lifts LEFT arm outward (+X).
 */
class HeroRigPose {
    var pelvisDrop = 0f
    var pelvisTwist = 0f
    var pelvisTiltZ = 0f
    var chestPitch = 0f
    var chestTwist = 0f
    var chestRoll = 0f
    var headYaw = 0f
    var headPitch = 0f
    var lThighPitch = 0f
    var lThighRoll = 0f
    var lKneeBend = 4f
    var rThighPitch = 0f
    var rThighRoll = 0f
    var rKneeBend = 4f
    var lShPitch = -5f
    var lShRoll = -10f
    var lElbowBend = 16f
    var rShPitch = -5f
    var rShRoll = 10f
    var rElbowBend = 16f
    var swordPitch = 96f
    var swordYaw = 0f
    var swordRoll = 0f
    var bodySpinDeg = 0f
    var bodyPitchSpinDeg = 0f
    var lungeForward = 0f
    var jumpHeight = 0f
}

/**
 * Multi-phase damped procedural animator for the Berserker hero:
 * - Zero hard pose snapping: every joint smoothly damps toward keyframed targets.
 * - Fierce low-center-of-gravity combat stance with breathing weight shift and bladed torso.
 * - Expressive sword wrist follow-through & tip lag during wind-ups, impacts, and recoveries.
 */
class HeroPoseAnimator {
    val pose = HeroRigPose()

    private fun damp(cur: Float, target: Float, lambda: Float, dt: Float): Float =
        lerp(cur, target, 1f - exp(-lambda * dt))

    private fun smooth01(x: Float): Float {
        val t = x.coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun easeOutCubic(x: Float): Float {
        val t = 1f - x.coerceIn(0f, 1f)
        return 1f - t * t * t
    }

    /** Maps `t` across [a, b] into smoothed 0..1 */
    private fun seg(t: Float, a: Float, b: Float): Float =
        smooth01((t - a) / (b - a).coerceAtLeast(0.001f))

    fun reset() {
        pose.pelvisDrop = 0f; pose.pelvisTwist = 0f; pose.pelvisTiltZ = 0f
        pose.chestPitch = 0f; pose.chestTwist = 0f; pose.chestRoll = 0f
        pose.headYaw = 0f; pose.headPitch = 0f
        pose.lThighPitch = 0f; pose.lThighRoll = 0f; pose.lKneeBend = 4f
        pose.rThighPitch = 0f; pose.rThighRoll = 0f; pose.rKneeBend = 4f
        pose.lShPitch = -5f; pose.lShRoll = -10f; pose.lElbowBend = 16f
        pose.rShPitch = -5f; pose.rShRoll = 10f; pose.rElbowBend = 16f
        pose.swordPitch = 96f; pose.swordYaw = 0f; pose.swordRoll = 0f
        pose.bodySpinDeg = 0f; pose.bodyPitchSpinDeg = 0f; pose.lungeForward = 0f; pose.jumpHeight = 0f
    }

    fun update(
        dt: Float,
        move: Float,
        walkPhase: Float,
        breathPhase: Float,
        globalTime: Float,
        inBattle: Boolean,
        swordDrawnBlend: Float,
        swordDrawReach: Float,
        activeMove: HeroAnimMove,
        moveT: Float,
        hurtTimer: Float,
        hurtMaxTimer: Float = 0.36f,
        hurtSideSign: Float = 1f,
    ) {
        val inhale = sin(breathPhase) * 0.5f + 0.5f
        val sway = sin(globalTime * 1.45f)
        val moveClamped = move.coerceIn(0f, 1.25f)

        // Default target pose (exploration idle / biomechanical run)
        var tPelvisDrop = -abs(sin(walkPhase)) * 0.085f * moveClamped
        var tPelvisTwist = sin(walkPhase) * 11f * moveClamped
        var tPelvisTiltZ = cos(walkPhase) * 3.8f * moveClamped
        var tChestPitch = moveClamped * 14f - inhale * 2.4f
        var tChestTwist = -tPelvisTwist * 1.55f
        var tChestRoll = 0f
        var tHeadYaw = sin(globalTime * 0.85f) * 3.5f * (1f - moveClamped.coerceAtMost(1f))
        var tHeadPitch = inhale * 2.0f

        var tLThigh = if (moveClamped > 0.05f) -sin(walkPhase + PI.toFloat()) * 44f * moveClamped.coerceAtMost(1.1f) else 0f
        var tRThigh = if (moveClamped > 0.05f) -sin(walkPhase) * 44f * moveClamped.coerceAtMost(1.1f) else 0f
        val lSwingLift = max(0f, cos(walkPhase + PI.toFloat()))
        val rSwingLift = max(0f, cos(walkPhase))
        var tLKnee = if (moveClamped > 0.05f) (12f + lSwingLift * 62f) * moveClamped.coerceAtMost(1.1f) else 4f
        var tRKnee = if (moveClamped > 0.05f) (12f + rSwingLift * 62f) * moveClamped.coerceAtMost(1.1f) else 4f

        var tLShPitch = if (moveClamped > 0.05f) sin(walkPhase) * 38f * moveClamped.coerceAtMost(1.1f) else -5f + inhale * 3f
        var tLShRoll = -10f
        var tLElbow = if (moveClamped > 0.05f) 36f + max(0f, -sin(walkPhase)) * 38f * moveClamped.coerceAtMost(1.1f) else 16f

        var tRShPitch = if (moveClamped > 0.05f) -sin(walkPhase) * 38f * moveClamped.coerceAtMost(1.1f) else -5f + inhale * 3f
        var tRShRoll = 10f
        var tRElbow = if (moveClamped > 0.05f) 36f + max(0f, sin(walkPhase)) * 38f * moveClamped.coerceAtMost(1.1f) else 16f

        var tSwordPitch = 96f
        var tSwordYaw = 0f
        var tSwordRoll = 0f
        var tSpinDeg = 0f
        var tPitchSpinDeg = 0f
        var tLunge = 0f
        var tJump = 0f
        var blendRate = 13f

        // Combat sprint carry with drawn greatsword swept aggressively behind right flank
        if (swordDrawnBlend > 0.45f && moveClamped > 0.20f && activeMove == HeroAnimMove.IDLE_OR_RUN) {
            tPelvisDrop = -abs(sin(walkPhase)) * 0.095f * moveClamped + 0.04f
            tChestPitch = 20f * moveClamped.coerceAtMost(1.1f)
            tChestTwist = 16f + tChestTwist * 0.65f
            tHeadYaw = -12f
            tLShPitch = -22f + sin(walkPhase) * 26f
            tLShRoll = -24f
            tLElbow = 48f
            // Swept-back greatsword run (classic JRPG Berserker sprint!)
            tRShPitch = 38f + sin(walkPhase) * 14f
            tRShRoll = 28f
            tRElbow = 28f
            tSwordPitch = 148f
            tSwordYaw = -18f
            tSwordRoll = -14f
            blendRate = 15f
        } else if (inBattle || activeMove == HeroAnimMove.COMBAT_STANCE) {
            // Fierce grounded Berserker Combat Stance!
            // Bladed right side back, low crouched knees, menacing diagonal blade forward-low,
            // left hand braced forward like a fencer/brawler balancing the colossal blade!
            tPelvisDrop = 0.13f - inhale * 0.014f
            tPelvisTwist = 18f
            tPelvisTiltZ = -2.5f + sway * 1.4f
            tChestPitch = 12f - inhale * 2.8f
            tChestTwist = 14f + sway * 2.5f
            tChestRoll = 3f
            tHeadYaw = -30f - sway * 2.0f
            tHeadPitch = -4f + inhale * 1.6f

            // Wide athletic stance: left leg planted forward, right leg braced back
            tLThigh = -30f
            tLKnee = 36f
            tRThigh = 28f
            tRKnee = 22f

            // Left arm held forward across body in alert guard posture
            tLShPitch = -46f + inhale * 3.5f
            tLShRoll = 22f
            tLElbow = 64f + inhale * 3f

            // Right arm braced holding colossal greatsword diagonally forward/out
            tRShPitch = -44f + inhale * 4.2f + sway * 2.2f
            tRShRoll = 24f
            tRElbow = 42f - inhale * 3f
            tSwordPitch = 126f - inhale * 3.5f
            tSwordYaw = -22f
            tSwordRoll = -16f + sway * 2.5f
            blendRate = 11f
        }

        // Sword draw/sheathe flourish during battle intro/outro
        if (swordDrawReach > 0.08f) {
            tRShPitch = lerp(tRShPitch, -158f, swordDrawReach)
            tRShRoll = lerp(tRShRoll, -26f, swordDrawReach)
            tRElbow = lerp(tRElbow, 58f, swordDrawReach)
            tChestTwist = lerp(tChestTwist, -22f, swordDrawReach)
            tSwordPitch = lerp(tSwordPitch, 112f, swordDrawReach)
            blendRate = 18f
        }

        // Active choreographed sword strikes & combat moves (multi-phase wind-up -> whip -> follow-through!)
        if (hurtTimer > 0f) {
            val hNorm = (hurtTimer / hurtMaxTimer.coerceAtLeast(0.20f)).coerceIn(0f, 1f)
            val h = smooth01(hNorm)
            val side = if (hurtSideSign >= 0f) 1f else -1f
            val jitter = sin(globalTime * 74f) * ((hNorm - 0.3f) / 0.7f).coerceIn(0f, 1f)
            tPelvisDrop = 0.16f + h * 0.08f
            tPelvisTiltZ = 10f * side * h + jitter * 4f
            tChestPitch = -32f * h + jitter * 5f
            tChestTwist = -24f * side * h
            tChestRoll = 12f * side * h
            tHeadPitch = -24f * h
            tHeadYaw = 26f * side * h
            tLShPitch = -42f - h * 34f
            tLShRoll = -48f * h
            tLElbow = 42f
            tRShPitch = -16f + h * 32f
            tRShRoll = 48f * h
            tRElbow = 28f
            tSwordPitch = 84f
            tLunge = -0.28f * h
            blendRate = 34f
        } else when (activeMove) {
            HeroAnimMove.COMBO_DIAG_DOWN -> {
                // High-right overhead coil -> explosive diagonal chop down-left -> low cross follow-through
                val wind = seg(moveT, 0f, 0.32f)
                val strike = easeOutCubic(((moveT - 0.30f) / 0.24f).coerceIn(0f, 1f))
                val rec = seg(moveT, 0.68f, 1f)
                blendRate = 28f

                val sChestTwist = lerp(38f, -44f, strike)
                val sChestPitch = lerp(-12f, 26f, strike)
                val sRShPitch = lerp(-148f, -18f, strike)
                val sRShRoll = lerp(38f, -46f, strike)
                val sRElbow = lerp(48f, 12f, strike)
                val sSwordPitch = lerp(74f, 152f, strike)
                val sSwordRoll = lerp(-24f, 26f, strike)

                tChestTwist = lerp(lerp(tChestTwist, sChestTwist, wind), tChestTwist, rec)
                tChestPitch = lerp(lerp(tChestPitch, sChestPitch, wind), tChestPitch, rec)
                tPelvisDrop = lerp(0.11f, 0.22f, strike) * (1f - rec) + tPelvisDrop * rec
                tLThigh = lerp(-28f, -42f, strike); tLKnee = lerp(30f, 52f, strike)
                tRThigh = lerp(30f, 40f, strike); tRKnee = lerp(24f, 34f, strike)
                tRShPitch = lerp(lerp(tRShPitch, sRShPitch, wind), tRShPitch, rec)
                tRShRoll = lerp(lerp(tRShRoll, sRShRoll, wind), tRShRoll, rec)
                tRElbow = lerp(lerp(tRElbow, sRElbow, wind), tRElbow, rec)
                tLShPitch = lerp(lerp(-58f, -20f, strike), tLShPitch, rec)
                tLShRoll = lerp(lerp(32f, -34f, strike), tLShRoll, rec)
                tSwordPitch = lerp(lerp(tSwordPitch, sSwordPitch, wind), tSwordPitch, rec)
                tSwordYaw = lerp(lerp(-18f, 18f, strike), tSwordYaw, rec)
                tSwordRoll = lerp(lerp(tSwordRoll, sSwordRoll, wind), tSwordRoll, rec)
                tLunge = sin(strike * PI.toFloat() * 0.8f) * 0.34f * (1f - rec)
                tHeadYaw = -tChestTwist * 0.82f
            }

            HeroAnimMove.COMBO_RISING_UP -> {
                // Deep low-left crouch coil -> fierce rising dragon uppercut high-right!
                val wind = seg(moveT, 0f, 0.30f)
                val strike = easeOutCubic(((moveT - 0.28f) / 0.24f).coerceIn(0f, 1f))
                val rec = seg(moveT, 0.70f, 1f)
                blendRate = 28f

                tChestTwist = lerp(lerp(tChestTwist, lerp(-42f, 36f, strike), wind), tChestTwist, rec)
                tChestPitch = lerp(lerp(tChestPitch, lerp(28f, -18f, strike), wind), tChestPitch, rec)
                tPelvisDrop = lerp(lerp(tPelvisDrop, lerp(0.28f, 0.04f, strike), wind), tPelvisDrop, rec)
                tLThigh = lerp(-44f, -20f, strike); tLKnee = lerp(58f, 22f, strike)
                tRThigh = lerp(38f, 18f, strike); tRKnee = lerp(42f, 16f, strike)
                tRShPitch = lerp(lerp(tRShPitch, lerp(-22f, -142f, strike), wind), tRShPitch, rec)
                tRShRoll = lerp(lerp(tRShRoll, lerp(-44f, 42f, strike), wind), tRShRoll, rec)
                tRElbow = lerp(lerp(tRElbow, lerp(34f, 10f, strike), wind), tRElbow, rec)
                tLShPitch = lerp(lerp(-35f, -72f, strike), tLShPitch, rec)
                tLShRoll = lerp(lerp(-24f, -38f, strike), tLShRoll, rec)
                tSwordPitch = lerp(lerp(tSwordPitch, lerp(146f, 108f, strike), wind), tSwordPitch, rec)
                tSwordYaw = lerp(lerp(18f, -24f, strike), tSwordYaw, rec)
                tSwordRoll = lerp(lerp(30f, -22f, strike), tSwordRoll, rec)
                tLunge = sin(strike * PI.toFloat() * 0.85f) * 0.36f * (1f - rec)
                tJump = sin(strike * PI.toFloat()) * 0.14f * (1f - rec)
                tHeadYaw = -tChestTwist * 0.78f
            }

            HeroAnimMove.COMBO_WIDE_SWEEP -> {
                // Coiled far-left reverse backhand sweep -> blazing wide horizontal cleave across body!
                val wind = seg(moveT, 0f, 0.32f)
                val strike = easeOutCubic(((moveT - 0.30f) / 0.22f).coerceIn(0f, 1f))
                val rec = seg(moveT, 0.68f, 1f)
                blendRate = 30f

                tChestTwist = lerp(lerp(tChestTwist, lerp(-52f, 54f, strike), wind), tChestTwist, rec)
                tChestPitch = lerp(lerp(tChestPitch, lerp(16f, 8f, strike), wind), tChestPitch, rec)
                tPelvisTwist = lerp(lerp(tPelvisTwist, lerp(-18f, 26f, strike), wind), tPelvisTwist, rec)
                tPelvisDrop = lerp(0.18f, 0.16f, strike) * (1f - rec) + tPelvisDrop * rec
                tRShPitch = lerp(lerp(tRShPitch, lerp(-86f, -78f, strike), wind), tRShPitch, rec)
                tRShRoll = lerp(lerp(tRShRoll, lerp(-68f, 84f, strike), wind), tRShRoll, rec)
                tRElbow = lerp(lerp(tRElbow, lerp(38f, 6f, strike), wind), tRElbow, rec)
                tLShPitch = lerp(lerp(-50f, -15f, strike), tLShPitch, rec)
                tLShRoll = lerp(lerp(28f, -42f, strike), tLShRoll, rec)
                tSwordPitch = lerp(lerp(tSwordPitch, lerp(118f, 162f, strike), wind), tSwordPitch, rec)
                tSwordYaw = lerp(lerp(30f, -26f, strike), tSwordYaw, rec)
                tSwordRoll = lerp(lerp(22f, -32f, strike), tSwordRoll, rec)
                tLunge = sin(strike * PI.toFloat() * 0.85f) * 0.40f * (1f - rec)
                tHeadYaw = -tChestTwist * 0.85f
            }

            HeroAnimMove.COMBO_THRUST_LUNGE -> {
                // Coiled back hip -> ferocious lunging greatsword spear thrust!
                val wind = seg(moveT, 0f, 0.34f)
                val strike = easeOutCubic(((moveT - 0.32f) / 0.18f).coerceIn(0f, 1f))
                val rec = seg(moveT, 0.66f, 1f)
                blendRate = 30f

                tChestTwist = lerp(lerp(tChestTwist, lerp(44f, -32f, strike), wind), tChestTwist, rec)
                tChestPitch = lerp(lerp(tChestPitch, lerp(4f, 24f, strike), wind), tChestPitch, rec)
                tPelvisDrop = lerp(0.14f, 0.24f, strike) * (1f - rec) + tPelvisDrop * rec
                tLThigh = lerp(-24f, -52f, strike); tLKnee = lerp(28f, 62f, strike)
                tRThigh = lerp(34f, 44f, strike); tRKnee = lerp(30f, 18f, strike)
                tRShPitch = lerp(lerp(tRShPitch, lerp(-18f, -88f, strike), wind), tRShPitch, rec)
                tRShRoll = lerp(lerp(tRShRoll, lerp(18f, -4f, strike), wind), tRShRoll, rec)
                tRElbow = lerp(lerp(tRElbow, lerp(78f, 6f, strike), wind), tRElbow, rec)
                tLShPitch = lerp(lerp(-35f, 26f, strike), tLShPitch, rec)
                tLShRoll = lerp(lerp(-18f, -34f, strike), tLShRoll, rec)
                tSwordPitch = lerp(lerp(tSwordPitch, lerp(115f, 176f, strike), wind), tSwordPitch, rec)
                tSwordYaw = 0f
                tSwordRoll = lerp(0f, 90f, strike) * (1f - rec)
                tLunge = lerp(-0.14f, 0.54f, strike) * (1f - rec)
                tHeadYaw = -tChestTwist * 0.85f
            }

            HeroAnimMove.CRIT_OVERHEAD_SLAM -> {
                // Quebra-Elmo: colossal leaping overhead raise -> earth-shattering vertical slam!
                val wind = seg(moveT, 0f, 0.40f)
                val strike = easeOutCubic(((moveT - 0.39f) / 0.16f).coerceIn(0f, 1f))
                val rec = seg(moveT, 0.72f, 1f)
                blendRate = 30f

                tJump = sin(seg(moveT, 0.08f, 0.54f) * PI.toFloat()) * 0.62f * (1f - strike * 0.9f)
                tPelvisDrop = lerp(lerp(0.16f, 0.06f, wind), 0.34f, strike) * (1f - rec) + tPelvisDrop * rec
                tChestPitch = lerp(lerp(tChestPitch, lerp(-28f, 40f, strike), wind), tChestPitch, rec)
                tChestTwist = lerp(lerp(tChestTwist, lerp(12f, -14f, strike), wind), tChestTwist, rec)
                tLThigh = lerp(-36f, -54f, strike); tLKnee = lerp(42f, 68f, strike)
                tRThigh = lerp(34f, 40f, strike); tRKnee = lerp(36f, 48f, strike)
                // Both arms rise dramatically overhead then slam together!
                tRShPitch = lerp(lerp(tRShPitch, lerp(-168f, -14f, strike), wind), tRShPitch, rec)
                tRShRoll = lerp(lerp(tRShRoll, lerp(6f, -14f, strike), wind), tRShRoll, rec)
                tRElbow = lerp(lerp(tRElbow, lerp(36f, 8f, strike), wind), tRElbow, rec)
                tLShPitch = lerp(lerp(-50f, lerp(-158f, -20f, strike), wind), tLShPitch, rec)
                tLShRoll = lerp(lerp(20f, lerp(28f, 22f, strike), wind), tLShRoll, rec)
                tLElbow = lerp(lerp(60f, lerp(44f, 18f, strike), wind), tLElbow, rec)
                tSwordPitch = lerp(lerp(tSwordPitch, lerp(62f, 162f, strike), wind), tSwordPitch, rec)
                tSwordYaw = 0f; tSwordRoll = 0f
                tLunge = sin(strike * PI.toFloat() * 0.7f) * 0.48f * (1f - rec)
                tHeadPitch = lerp(-18f, 12f, strike) * (1f - rec)
            }

            HeroAnimMove.CRIT_HEAVY_CROSS -> {
                // Talho Brutal: huge coiled wind-up behind right shoulder -> brutal cross-body cleaver!
                val wind = seg(moveT, 0f, 0.40f)
                val strike = easeOutCubic(((moveT - 0.39f) / 0.17f).coerceIn(0f, 1f))
                val rec = seg(moveT, 0.72f, 1f)
                blendRate = 30f

                tPelvisDrop = lerp(lerp(0.14f, 0.22f, wind), 0.28f, strike) * (1f - rec) + tPelvisDrop * rec
                tPelvisTwist = lerp(lerp(18f, 36f, wind), -34f, strike) * (1f - rec) + tPelvisTwist * rec
                tChestTwist = lerp(lerp(tChestTwist, lerp(62f, -58f, strike), wind), tChestTwist, rec)
                tChestPitch = lerp(lerp(tChestPitch, lerp(-10f, 28f, strike), wind), tChestPitch, rec)
                tRShPitch = lerp(lerp(tRShPitch, lerp(-108f, -58f, strike), wind), tRShPitch, rec)
                tRShRoll = lerp(lerp(tRShRoll, lerp(78f, -68f, strike), wind), tRShRoll, rec)
                tRElbow = lerp(lerp(tRElbow, lerp(44f, 6f, strike), wind), tRElbow, rec)
                tLShPitch = lerp(lerp(-50f, lerp(-96f, -12f, strike), wind), tLShPitch, rec)
                tLShRoll = lerp(lerp(22f, lerp(44f, -48f, strike), wind), tLShRoll, rec)
                tSwordPitch = lerp(lerp(tSwordPitch, lerp(84f, 168f, strike), wind), tSwordPitch, rec)
                tSwordYaw = lerp(lerp(-28f, 24f, strike), tSwordYaw, rec)
                tSwordRoll = lerp(lerp(-24f, 34f, strike), tSwordRoll, rec)
                tLunge = lerp(-0.18f, 0.50f, strike) * (1f - rec)
                tHeadYaw = -tChestTwist * 0.85f
            }

            HeroAnimMove.SPECIAL_WHIRLWIND -> {
                // Lâmina Negra: coiled crouch wind-up -> blazing accelerating 720-degree double-spin!
                val wind = seg(moveT, 0f, 0.22f)
                val spinPhase = ((moveT - 0.18f) / 0.62f).coerceIn(0f, 1f)
                val spinEase = if (spinPhase < 0.5f) 2f * spinPhase * spinPhase else 1f - (-2f * spinPhase + 2f).let { it * it } / 2f
                val rec = seg(moveT, 0.80f, 1f)
                blendRate = 32f

                tSpinDeg = spinEase * 720f
                tPelvisDrop = lerp(0.24f, 0.12f, sin(spinPhase * PI.toFloat())) * (1f - rec) + tPelvisDrop * rec
                tJump = sin(spinPhase * PI.toFloat()) * 0.30f * (1f - rec)
                tChestPitch = lerp(lerp(18f, 24f, sin(spinPhase * PI.toFloat())), tChestPitch, rec)
                tChestTwist = lerp(lerp(-40f, 26f, spinPhase), tChestTwist, rec)
                tRShPitch = lerp(lerp(tRShPitch, -88f, wind), tRShPitch, rec)
                tRShRoll = lerp(lerp(tRShRoll, 74f, wind), tRShRoll, rec)
                tRElbow = lerp(lerp(tRElbow, 8f, wind), tRElbow, rec)
                tLShPitch = lerp(-40f, -68f, wind) * (1f - rec) + tLShPitch * rec
                tLShRoll = lerp(-24f, -48f, wind) * (1f - rec) + tLShRoll * rec
                tSwordPitch = lerp(lerp(tSwordPitch, 166f, wind), tSwordPitch, rec)
                tSwordRoll = lerp(0f, -24f, wind) * (1f - rec)
                tLunge = sin(spinPhase * PI.toFloat()) * 0.42f
                tHeadYaw = 0f
            }

            HeroAnimMove.SP_AKUMA_GLIDE -> {
                // Akuma Raging Demon iconic low forward-leaning gliding stance with sword trailed back horizontally!
                val pulse = sin(globalTime * 22f) * 3f
                tPelvisDrop = 0.28f
                tPelvisTwist = 24f
                tChestPitch = 30f
                tChestTwist = 34f
                tChestRoll = -6f
                tHeadPitch = -22f
                tHeadYaw = -36f
                tLThigh = -48f; tLKnee = 64f
                tRThigh = 42f; tRKnee = 36f
                tLShPitch = -66f + pulse; tLShRoll = -12f; tLElbow = 42f
                tRShPitch = 44f - pulse; tRShRoll = 26f; tRElbow = 16f
                tSwordPitch = 168f; tSwordYaw = -22f; tSwordRoll = 12f
                tLunge = 0.22f
                blendRate = 30f
            }

            HeroAnimMove.SP_DUNK_SLAM -> {
                // High soaring tuck jump -> ferocious two-handed downward sword dunk into the earth!
                when {
                    moveT < 0.48f -> {
                        val j = seg(moveT, 0f, 0.48f)
                        tJump = sin(j * PI.toFloat() * 0.5f) * 2.15f
                        tPelvisDrop = 0.14f
                        tChestPitch = lerp(12f, -34f, j)
                        tChestTwist = 0f
                        tHeadPitch = -18f
                        tLThigh = -46f; tLKnee = 72f
                        tRThigh = -34f; tRKnee = 68f
                        tRShPitch = lerp(-40f, -172f, j); tRShRoll = 8f; tRElbow = 22f
                        tLShPitch = lerp(-46f, -162f, j); tLShRoll = 22f; tLElbow = 26f
                        tSwordPitch = lerp(110f, 52f, j); tSwordYaw = 0f; tSwordRoll = 0f
                        blendRate = 26f
                    }
                    else -> {
                        val s = easeOutCubic(((moveT - 0.48f) / 0.24f).coerceIn(0f, 1f))
                        val hold = seg(moveT, 0.72f, 1f)
                        tJump = (1f - s) * 2.15f
                        tPelvisDrop = lerp(0.14f, 0.36f, s)
                        tChestPitch = lerp(-24f, 38f, s)
                        tChestTwist = -8f
                        tHeadPitch = lerp(-12f, 14f, s)
                        tLThigh = -52f; tLKnee = 70f
                        tRThigh = 42f; tRKnee = 48f
                        tRShPitch = lerp(-170f, -24f, s); tRShRoll = -8f; tRElbow = 12f
                        tLShPitch = lerp(-160f, -30f, s); tLShRoll = 26f; tLElbow = 20f
                        tSwordPitch = lerp(52f, 152f, s); tSwordYaw = 0f; tSwordRoll = 0f
                        tLunge = 0.28f * (1f - hold * 0.4f)
                        blendRate = 32f
                    }
                }
            }

            HeroAnimMove.SP_FLIP_STAB_CIRCLE -> {
                // Slow cinematic 360 somersault -> lands kneeling & plunges sword straight into the ground
                // while channeling the arena-shattering magic circle!
                when {
                    moveT < 0.46f -> {
                        val f = (moveT / 0.46f).coerceIn(0f, 1f)
                        val flipEase = if (f < 0.5f) 2f * f * f else 1f - (-2f * f + 2f).let { it * it } / 2f
                        tJump = sin(f * PI.toFloat()) * 2.25f
                        tPitchSpinDeg = 360f * flipEase
                        tPelvisDrop = 0.12f
                        tChestPitch = 20f
                        tLThigh = -58f; tLKnee = 84f
                        tRThigh = -54f; tRKnee = 80f
                        tRShPitch = -112f; tRShRoll = 16f; tRElbow = 24f
                        tLShPitch = -108f; tLShRoll = -16f; tLElbow = 24f
                        tSwordPitch = 62f; tSwordRoll = 0f
                        blendRate = 28f
                    }
                    else -> {
                        val settle = seg(moveT, 0.46f, 0.58f)
                        val vibe = sin(globalTime * 28f) * 1.4f
                        tJump = 0f
                        tPitchSpinDeg = 0f
                        tPelvisDrop = lerp(0.18f, 0.40f, settle)
                        tChestPitch = lerp(24f, 34f, settle) + vibe
                        tChestTwist = 12f
                        tHeadPitch = 16f
                        tLThigh = -64f; tLKnee = 86f
                        tRThigh = 48f; tRKnee = 78f
                        // Right hand holds plunged blade straight down vertically into the soil!
                        tRShPitch = -56f; tRShRoll = -18f; tRElbow = 16f
                        tSwordPitch = 148f; tSwordYaw = 0f; tSwordRoll = 0f
                        // Left hand braced firmly on the floor pulsing the magic circle!
                        tLShPitch = -62f; tLShRoll = -24f; tLElbow = 8f
                        blendRate = 24f
                    }
                }
            }

            HeroAnimMove.SP_DRAGON_FURY -> {
                // Grandia Dragon Cut / Heaven & Earth Cut:
                // 0.00..0.18: fierce crouch gathering blazing dragon energy
                // 0.18..0.32: towering leap high into the sky raising sword overhead
                // 0.32..0.38: meteoric plunge straight downward
                // 0.38..1.00: sword plunged deep into cracked earth channeling eruptions!
                when {
                    moveT < 0.18f -> {
                        val f = seg(moveT, 0f, 0.18f)
                        tPelvisDrop = lerp(0.08f, 0.34f, f)
                        tChestPitch = lerp(8f, 28f, f)
                        tChestTwist = lerp(0f, -18f, f)
                        tHeadPitch = lerp(0f, -10f, f)
                        tLThigh = -42f; tLKnee = 64f
                        tRThigh = 34f; tRKnee = 48f
                        tRShPitch = lerp(-40f, -120f, f); tRShRoll = 22f; tRElbow = 28f
                        tLShPitch = lerp(-30f, -92f, f); tLShRoll = -18f; tLElbow = 22f
                        tSwordPitch = lerp(24f, -36f, f)
                        blendRate = 26f
                    }
                    moveT < 0.32f -> {
                        val f = seg(moveT, 0.18f, 0.32f)
                        tJump = sin(f * PI.toFloat() * 0.65f) * 3.8f
                        tPelvisDrop = 0.06f
                        tChestPitch = lerp(18f, -22f, f)
                        tHeadPitch = -14f
                        tLThigh = -36f; tLKnee = 72f
                        tRThigh = 24f; tRKnee = 42f
                        // Both arms draw massive greatsword high overhead against the dark sky!
                        tRShPitch = -168f; tRShRoll = 12f; tRElbow = 12f
                        tLShPitch = -152f; tLShRoll = -14f; tLElbow = 18f
                        tSwordPitch = -18f; tSwordRoll = 0f
                        blendRate = 30f
                    }
                    moveT < 0.38f -> {
                        val f = seg(moveT, 0.32f, 0.38f)
                        tJump = (1f - f * f) * 3.4f
                        tPelvisDrop = lerp(0.06f, 0.32f, f)
                        tChestPitch = lerp(-20f, 36f, f)
                        tHeadPitch = 14f
                        tLThigh = -52f; tLKnee = 78f
                        tRThigh = 40f; tRKnee = 66f
                        tRShPitch = lerp(-168f, -48f, f); tRShRoll = 10f; tRElbow = 8f
                        tLShPitch = lerp(-152f, -54f, f); tLShRoll = -18f; tLElbow = 12f
                        tSwordPitch = lerp(-18f, 148f, f)
                        blendRate = 40f
                    }
                    else -> {
                        val vibe = sin(globalTime * 34f) * 1.8f
                        tJump = 0f
                        tPelvisDrop = 0.40f
                        tChestPitch = 34f + vibe
                        tChestTwist = 10f
                        tHeadPitch = 12f
                        tLThigh = -64f; tLKnee = 88f
                        tRThigh = 48f; tRKnee = 78f
                        tRShPitch = -54f; tRShRoll = -16f; tRElbow = 14f
                        tSwordPitch = 150f; tSwordYaw = 0f; tSwordRoll = 0f
                        tLShPitch = -60f; tLShRoll = -22f; tLElbow = 10f
                        blendRate = 26f
                    }
                }
            }

            HeroAnimMove.SP_POWER_BUFF -> {
                // Fúria Relâmpago: explosive roar & golden-emerald aura ignition raising sword skyward!
                val charge = seg(moveT, 0f, 0.42f)
                val flare = seg(moveT, 0.42f, 0.72f)
                val tremor = sin(globalTime * 34f) * 2.5f
                tPelvisDrop = lerp(0.24f, 0.08f, flare)
                tChestPitch = lerp(20f, -18f, flare) + tremor * 0.4f
                tChestTwist = lerp(-12f, 18f, flare)
                tHeadPitch = lerp(10f, -20f, flare)
                tLThigh = -34f; tLKnee = 44f
                tRThigh = 32f; tRKnee = 32f
                tRShPitch = lerp(12f, -148f, flare) + tremor; tRShRoll = lerp(16f, 34f, flare); tRElbow = lerp(42f, 14f, flare)
                tLShPitch = lerp(18f, -118f, flare) - tremor; tLShRoll = lerp(-28f, -44f, flare); tLElbow = lerp(52f, 18f, flare)
                tSwordPitch = lerp(120f, 44f, flare); tSwordYaw = -8f; tSwordRoll = -12f
                tJump = sin(charge * PI.toFloat()) * 0.16f
                blendRate = 24f
            }

            HeroAnimMove.GUARD -> {
                // Solid braced diagonal two-handed parry shield stance!
                tPelvisDrop = 0.19f
                tChestPitch = 8f
                tChestTwist = -20f
                tHeadYaw = 18f
                tLThigh = -36f; tLKnee = 44f
                tRThigh = 34f; tRKnee = 30f
                tLShPitch = -74f; tLShRoll = 26f; tLElbow = 62f
                tRShPitch = -78f; tRShRoll = -38f; tRElbow = 58f
                tSwordPitch = 68f; tSwordYaw = 28f; tSwordRoll = -22f
                blendRate = 18f
            }

            HeroAnimMove.CAST_SPELL -> {
                // Dramatic elemental conjuration: left arm thrust forward/up channeling the circle,
                // greatsword swept back diagonally pulsing with arcane force!
                val surge = seg(moveT, 0f, 0.42f)
                val release = seg(moveT, 0.42f, 0.62f)
                val pulse = sin(globalTime * 11f) * 3.5f
                tPelvisDrop = lerp(0.16f, 0.10f, surge) + 0.06f * release
                tPelvisTwist = lerp(16f, -12f, release)
                tChestPitch = lerp(-8f, 16f, release) - inhale * 2.5f
                tChestTwist = lerp(18f, -26f, release)
                tHeadPitch = lerp(-8f, 4f, release)
                tHeadYaw = -tChestTwist * 0.7f
                tLThigh = -32f; tLKnee = 34f
                tRThigh = 30f; tRKnee = 24f
                // Left hand summons upward then projects forward!
                tLShPitch = lerp(-128f + pulse, -88f, release)
                tLShRoll = lerp(-24f, 6f, release)
                tLElbow = lerp(34f, 8f, release)
                // Right sword hand braced wide behind shoulder as arcane anchor
                tRShPitch = lerp(-22f, 18f, release)
                tRShRoll = lerp(36f, 46f, release)
                tRElbow = lerp(28f, 20f, release)
                tSwordPitch = lerp(118f, 146f, release)
                tSwordYaw = -26f
                tSwordRoll = -18f + pulse
                tLunge = lerp(-0.10f, 0.24f, release)
                blendRate = 20f
            }

            HeroAnimMove.VICTORY_HOLD -> {
                // Proud classic JRPG victory stance holding greatsword skyward!
                tPelvisDrop = 0.01f - inhale * 0.012f
                tPelvisTwist = 14f
                tChestPitch = -6f - inhale * 2f
                tChestTwist = 16f
                tHeadYaw = -12f
                tHeadPitch = -6f
                tLThigh = -16f; tLKnee = 18f
                tRThigh = 14f; tRKnee = 14f
                tRShPitch = -142f + sin(globalTime * 2.1f) * 3f; tRShRoll = 26f; tRElbow = 20f
                tSwordPitch = 36f; tSwordYaw = -10f; tSwordRoll = -8f
                tLShPitch = -12f; tLShRoll = -22f; tLElbow = 34f
                blendRate = 9f
            }

            HeroAnimMove.VICTORY_LEVEL_UP -> {
                // Classic JRPG Level Up celebration: crouch coil -> leap high with 360 backflip -> land & raise sword!
                when {
                    moveT < 0.22f -> {
                        val c = seg(moveT, 0f, 0.22f)
                        tPelvisDrop = lerp(0.02f, 0.34f, c)
                        tChestPitch = lerp(-4f, 30f, c)
                        tLThigh = lerp(-12f, -48f, c); tLKnee = lerp(14f, 62f, c)
                        tRThigh = lerp(12f, -40f, c); tRKnee = lerp(12f, 58f, c)
                        tRShPitch = lerp(-112f, 24f, c); tRShRoll = lerp(26f, 28f, c); tRElbow = lerp(24f, 44f, c)
                        tSwordPitch = lerp(42f, 132f, c)
                        tLShPitch = lerp(-10f, 26f, c); tLShRoll = -24f; tLElbow = 42f
                        blendRate = 24f
                    }
                    moveT < 0.74f -> {
                        val f = ((moveT - 0.22f) / 0.52f).coerceIn(0f, 1f)
                        val flipEase = if (f < 0.5f) 2f * f * f else 1f - (-2f * f + 2f).let { it * it } / 2f
                        tJump = sin(f * PI.toFloat()) * 1.48f
                        tPitchSpinDeg = -360f * flipEase
                        tPelvisDrop = 0.08f
                        tChestPitch = 14f
                        tLThigh = -56f; tLKnee = 78f
                        tRThigh = -52f; tRKnee = 74f
                        tRShPitch = -118f; tRShRoll = 24f; tRElbow = 36f
                        tSwordPitch = 64f; tSwordRoll = -12f
                        tLShPitch = -92f; tLShRoll = -28f; tLElbow = 54f
                        blendRate = 28f
                    }
                    else -> {
                        val l = seg(moveT, 0.74f, 1f)
                        val landDip = sin(l * PI.toFloat()) * 0.20f * (1f - l * 0.65f)
                        tJump = 0f
                        tPitchSpinDeg = 0f
                        tPelvisDrop = landDip
                        tChestPitch = lerp(22f, -8f, l)
                        tChestTwist = lerp(0f, 16f, l)
                        tHeadYaw = lerp(0f, -12f, l)
                        tHeadPitch = lerp(8f, -8f, l)
                        tLThigh = lerp(-34f, -16f, l); tLKnee = lerp(42f, 18f, l)
                        tRThigh = lerp(24f, 14f, l); tRKnee = lerp(34f, 14f, l)
                        tRShPitch = lerp(-40f, -150f, l); tRShRoll = 26f; tRElbow = lerp(40f, 16f, l)
                        tSwordPitch = lerp(110f, 32f, l); tSwordYaw = -10f; tSwordRoll = -8f
                        tLShPitch = lerp(-35f, -12f, l); tLShRoll = -22f; tLElbow = 32f
                        blendRate = 22f
                    }
                }
            }

            HeroAnimMove.DOOR_PULL -> {
                // Reach right hand forward to grab the brass door ring handle and pull it smoothly open!
                val reach = seg(moveT, 0f, 0.34f)
                val pull = seg(moveT, 0.36f, 0.90f)
                tPelvisDrop = 0.04f * pull
                tChestPitch = lerp(lerp(0f, 12f, reach), -8f, pull)
                tChestTwist = lerp(0f, 18f, pull)
                tRShPitch = lerp(lerp(-8f, -86f, reach), -46f, pull)
                tRShRoll = lerp(10f, 22f, pull)
                tRElbow = lerp(lerp(16f, 12f, reach), 58f, pull)
                tLShPitch = -10f; tLElbow = 20f
                tLunge = lerp(0f, 0.14f, reach) - 0.32f * pull
                blendRate = 18f
            }

            HeroAnimMove.IDLE_OR_RUN, HeroAnimMove.COMBAT_STANCE, HeroAnimMove.HURT_STAGGER -> Unit
        }

        // Smooth exponential damping eliminates ALL robotic snapping!
        pose.pelvisDrop = damp(pose.pelvisDrop, tPelvisDrop, blendRate, dt)
        pose.pelvisTwist = damp(pose.pelvisTwist, tPelvisTwist, blendRate, dt)
        pose.pelvisTiltZ = damp(pose.pelvisTiltZ, tPelvisTiltZ, blendRate, dt)
        pose.chestPitch = damp(pose.chestPitch, tChestPitch, blendRate, dt)
        pose.chestTwist = damp(pose.chestTwist, tChestTwist, blendRate, dt)
        pose.chestRoll = damp(pose.chestRoll, tChestRoll, blendRate, dt)
        pose.headYaw = damp(pose.headYaw, tHeadYaw, blendRate, dt)
        pose.headPitch = damp(pose.headPitch, tHeadPitch, blendRate, dt)
        pose.lThighPitch = damp(pose.lThighPitch, tLThigh, blendRate, dt)
        pose.lThighRoll = damp(pose.lThighRoll, 0f, blendRate, dt)
        pose.lKneeBend = damp(pose.lKneeBend, tLKnee, blendRate, dt)
        pose.rThighPitch = damp(pose.rThighPitch, tRThigh, blendRate, dt)
        pose.rThighRoll = damp(pose.rThighRoll, 0f, blendRate, dt)
        pose.rKneeBend = damp(pose.rKneeBend, tRKnee, blendRate, dt)
        pose.lShPitch = damp(pose.lShPitch, tLShPitch, blendRate, dt)
        pose.lShRoll = damp(pose.lShRoll, tLShRoll, blendRate, dt)
        pose.lElbowBend = damp(pose.lElbowBend, tLElbow, blendRate, dt)
        pose.rShPitch = damp(pose.rShPitch, tRShPitch, blendRate, dt)
        pose.rShRoll = damp(pose.rShRoll, tRShRoll, blendRate, dt)
        pose.rElbowBend = damp(pose.rElbowBend, tRElbow, blendRate, dt)
        pose.swordPitch = damp(pose.swordPitch, tSwordPitch, blendRate, dt)
        pose.swordYaw = damp(pose.swordYaw, tSwordYaw, blendRate, dt)
        pose.swordRoll = damp(pose.swordRoll, tSwordRoll, blendRate, dt)
        pose.bodySpinDeg = tSpinDeg
        pose.bodyPitchSpinDeg = tPitchSpinDeg
        pose.lungeForward = damp(pose.lungeForward, tLunge, 24f, dt)
        pose.jumpHeight = damp(pose.jumpHeight, tJump, 22f, dt)
    }

    /** Returns slash ribbon orientation matching the active blade arc! */
    fun slashVisualFor(move: HeroAnimMove): SlashArcVisual = when (move) {
        HeroAnimMove.COMBO_DIAG_DOWN -> SlashArcVisual(1.28f, 18f, -34f, -30f, 95f, 1.05f, 1.0f, 0.80f, 0.36f)
        HeroAnimMove.COMBO_RISING_UP -> SlashArcVisual(1.22f, -20f, 38f, 35f, -105f, 1.08f, 1.0f, 0.72f, 0.30f)
        HeroAnimMove.COMBO_WIDE_SWEEP -> SlashArcVisual(1.16f, 0f, 180f, 42f, -120f, 1.24f, 1.0f, 0.86f, 0.42f)
        HeroAnimMove.COMBO_THRUST_LUNGE -> SlashArcVisual(1.22f, 88f, 0f, 0f, 30f, 1.12f, 1.0f, 0.92f, 0.56f)
        HeroAnimMove.CRIT_OVERHEAD_SLAM -> SlashArcVisual(1.42f, 0f, 90f, -8f, 65f, 1.38f, 1.0f, 0.58f, 0.24f)
        HeroAnimMove.CRIT_HEAVY_CROSS -> SlashArcVisual(1.24f, 14f, -18f, -45f, 130f, 1.44f, 1.0f, 0.48f, 0.20f)
        HeroAnimMove.SPECIAL_WHIRLWIND -> SlashArcVisual(1.20f, 0f, 6f, 0f, 260f, 1.62f, 1.0f, 0.32f, 0.26f)
        HeroAnimMove.SP_AKUMA_GLIDE -> SlashArcVisual(1.24f, 10f, -16f, 0f, 220f, 1.50f, 0.95f, 0.22f, 0.42f)
        HeroAnimMove.SP_DUNK_SLAM -> SlashArcVisual(1.48f, 0f, 90f, 0f, 95f, 1.65f, 1.0f, 0.44f, 0.12f)
        HeroAnimMove.SP_FLIP_STAB_CIRCLE -> SlashArcVisual(0.95f, 0f, 0f, 0f, 180f, 1.75f, 0.38f, 0.88f, 1.0f)
        HeroAnimMove.SP_DRAGON_FURY -> SlashArcVisual(1.55f, 0f, 90f, 0f, 130f, 1.85f, 1.0f, 0.48f, 0.10f)
        HeroAnimMove.SP_POWER_BUFF -> SlashArcVisual(1.28f, 0f, 0f, 0f, 240f, 1.40f, 1.0f, 0.88f, 0.32f)
        else -> SlashArcVisual(1.20f, 0f, 0f, 0f, 70f, 1.0f, 1.0f, 0.78f, 0.32f)
    }
}
