package com.example.game.engine

import com.example.game.geometry.MonsterArchetype
import com.example.game.math.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * 5 explicit, distinct animation states required for every monster:
 * 1. IDLE_BREATHING — fierce heavy panting, flared chest/shoulders, prowling glare
 * 2. WALKING        — dynamic full-body locomotion gait (diagonal quadruped trot / biped stomp / glide)
 * 3. CONJURING      — dramatic spell/skill channeling stance in ACT zone
 * 4. ATTACKING      — explosive lunge, slam, scythe sweep, or spell cast release
 * 5. DEAD           — dramatic collapse backward onto back and smooth fade-out ON the ground
 */
enum class EnemyAttackAnim {
    IDLE_BREATHING,
    WALKING,
    CONJURING,
    ATTACKING,
    DEAD,
}

class MonsterPose {
    var bodyPitch = 0f
    var bodyRoll = 0f
    var bodyBob = 0f
    var lungeForward = 0f
    var headPitch = 0f
    var headYaw = 0f
    var leftLimbPitch = 0f
    var leftLimbYaw = 0f
    var rightLimbPitch = 0f
    var rightLimbYaw = 0f
    var leftBackLimbPitch = 0f
    var rightBackLimbPitch = 0f
    var tailPitch = 0f
    var tailYaw = 0f
    var haloSpinRate = 48f
    var tintR = 1f
    var tintG = 1f
    var tintB = 1f
    var opacity = 1f
}

object MonsterPoseAnimator {
    private fun damp(cur: Float, target: Float, lambda: Float, dt: Float): Float =
        lerp(cur, target, 1f - exp(-lambda * dt))

    fun computePose(
        archetype: MonsterArchetype,
        animPhase: Float,
        runNorm: Float,
        isAlert: Boolean,
        attackAnim: EnemyAttackAnim,
        strikeProgress: Float,
        hitFlash: Float,
        globalTime: Float,
        out: MonsterPose,
        dt: Float,
        deathProgress: Float = 0f,
        hurtTimer: Float = 0f,
        hurtMaxTimer: Float = 0.36f,
        hurtIntensity: Float = 1f,
        hurtSideSign: Float = 1f,
    ) {
        val isWolf = archetype == MonsterArchetype.STALKER || archetype == MonsterArchetype.SPECTRAL_WOLF
        val isFrog = archetype == MonsterArchetype.FROG_AGILE || archetype == MonsterArchetype.FROG_MAGIC_RES
        val isDummy = archetype == MonsterArchetype.STRAW_DUMMY
        val isDryad = archetype == MonsterArchetype.DRYAD_CORE ||
            archetype == MonsterArchetype.DRYAD_LEFT_ARM ||
            archetype == MonsterArchetype.DRYAD_RIGHT_ARM
        val pulse = sin(globalTime * 11f) * 0.5f + 0.5f
        val fierceBreath = sin(globalTime * (if (isAlert) 5.0f else 3.4f) + animPhase * 0.22f)

        var tBodyPitch = 0f
        var tBodyRoll = 0f
        var tBob = 0f
        var tLunge = 0f
        var tHeadPitch = 0f
        var tHeadYaw = 0f
        var tLPitch = 0f
        var tLYaw = 0f
        var tRPitch = 0f
        var tRYaw = 0f
        var tLBPitch = 0f
        var tRBPitch = 0f
        var tTailPitch = 0f
        var tTailYaw = 0f
        var tHalo = 48f
        var tr = if (isAlert) 1.16f else 1f
        var tg = if (isAlert) 0.90f else 1f
        var tb = if (isAlert) 0.86f else 1f
        var tOpacity = 1f
        var blend = if (isWolf) 10f else 11.5f

        when (attackAnim) {
            EnemyAttackAnim.IDLE_BREATHING -> {
                // Parado respirando ferozmente: paws firmly grounded (tBob >= 0!)
                when {
                    isWolf -> {
                        tBob = (fierceBreath * 0.5f + 0.5f) * 0.045f
                        tBodyPitch = fierceBreath * 3.0f
                        tBodyRoll = sin(globalTime * 1.35f + animPhase * 0.1f) * 2.2f
                        tHeadPitch = 6f - fierceBreath * 6.5f
                        tHeadYaw = sin(globalTime * 1.75f) * 10f
                        // Subtle bracing bend on all 4 legs keeping soles planted
                        tLPitch = -4f + fierceBreath * 3f
                        tRPitch = 3f - fierceBreath * 3f
                        tLBPitch = 3f - fierceBreath * 3f
                        tRBPitch = -4f + fierceBreath * 3f
                        tTailYaw = sin(globalTime * 3.2f + animPhase * 0.2f) * 20f
                        tTailPitch = 8f + fierceBreath * 5f
                    }
                    archetype == MonsterArchetype.BRUTE -> {
                        tBob = (fierceBreath * 0.5f + 0.5f) * 0.04f
                        tBodyPitch = fierceBreath * 2.6f
                        tBodyRoll = sin(globalTime * 1.05f) * 2.4f
                        tHeadPitch = 4f - fierceBreath * 4.5f
                        tHeadYaw = sin(globalTime * 1.15f) * 8f
                        tLPitch = -16f + fierceBreath * 8f
                        tRPitch = -16f - fierceBreath * 8f
                        tLBPitch = 0f
                        tRBPitch = 0f
                    }
                    archetype == MonsterArchetype.WRAITH -> {
                        tBob = 0.28f + fierceBreath * 0.12f
                        tBodyPitch = fierceBreath * 4.8f
                        tBodyRoll = cos(globalTime * 1.55f) * 3.8f
                        tHeadPitch = -fierceBreath * 5.5f
                        tHeadYaw = sin(globalTime * 1.4f) * 10f
                        tLPitch = -14f + fierceBreath * 8f
                        tRPitch = -14f - fierceBreath * 8f
                        tLYaw = -10f; tRYaw = 10f
                        tLBPitch = 12f + sin(globalTime * 2.4f) * 14f
                        tRBPitch = 12f - sin(globalTime * 2.4f) * 14f
                        tHalo = 72f + pulse * 36f
                    }
                    archetype == MonsterArchetype.CAVE_CRAWLER -> {
                        tBob = (fierceBreath * 0.5f + 0.5f) * 0.03f
                        tBodyRoll = sin(globalTime * 2.1f + animPhase * 0.2f) * 3.0f
                        tHeadPitch = fierceBreath * 4f
                        tLPitch = -6f + fierceBreath * 6f
                        tRPitch = -6f - fierceBreath * 6f
                        tLYaw = -10f + sin(globalTime * 3.0f) * 8f
                        tRYaw = 10f - sin(globalTime * 3.0f) * 8f
                        tTailPitch = 10f + fierceBreath * 8f
                    }
                    archetype == MonsterArchetype.STONE_GOLEM -> {
                        tBob = (fierceBreath * 0.5f + 0.5f) * 0.04f
                        tBodyPitch = fierceBreath * 2.4f
                        tBodyRoll = sin(globalTime * 0.9f) * 2.0f
                        tHeadPitch = 2f - fierceBreath * 4f
                        tHeadYaw = sin(globalTime * 0.85f) * 10f
                        tLPitch = -12f + fierceBreath * 7f
                        tRPitch = -12f - fierceBreath * 7f
                        tHalo = 64f + pulse * 24f
                    }
                    archetype == MonsterArchetype.ABYSSAL_BAT -> {
                        val flap = sin(globalTime * 6.6f + animPhase * 0.35f)
                        tBob = 0.62f + flap * 0.16f
                        tBodyPitch = 8f + flap * 5f
                        tBodyRoll = cos(globalTime * 2.2f) * 5f
                        tHeadPitch = -4f - flap * 4f
                        tLPitch = flap * 28f
                        tRPitch = flap * 28f
                        tLYaw = -8f + flap * 18f
                        tRYaw = 8f - flap * 18f
                        tLBPitch = 18f + flap * 8f
                        tRBPitch = 18f - flap * 8f
                        tTailPitch = -12f + flap * 14f
                    }
                    isFrog -> {
                        val ribbit = sin(globalTime * (if (archetype == MonsterArchetype.FROG_AGILE) 5.8f else 3.2f) + animPhase * 0.4f)
                        tBob = (ribbit * 0.5f + 0.5f) * 0.055f
                        tBodyPitch = ribbit * 3.8f
                        tHeadPitch = -ribbit * 4.5f
                        tLPitch = -4f + ribbit * 4f
                        tRPitch = -4f + ribbit * 4f
                        tLBPitch = 6f - ribbit * 5f
                        tRBPitch = 6f - ribbit * 5f
                        tHalo = if (archetype == MonsterArchetype.FROG_MAGIC_RES) 76f + pulse * 24f else 0f
                    }
                    isDryad -> {
                        tBob = fierceBreath * 0.06f
                        tBodyPitch = fierceBreath * 3.2f
                        tBodyRoll = sin(globalTime * 0.95f) * 2.8f
                        tHeadPitch = 5f - fierceBreath * 5.0f
                        tHeadYaw = sin(globalTime * 0.85f) * 10f
                        tLPitch = -10f + fierceBreath * 10f
                        tLYaw = -8f + sin(globalTime * 1.1f) * 5f
                        tRPitch = -10f - fierceBreath * 10f
                        tRYaw = 8f - sin(globalTime * 1.1f) * 5f
                    }
                    isDummy -> {
                        tBob = 0f
                        tBodyRoll = sin(globalTime * 1.4f + animPhase * 0.2f) * 2.2f
                        tHeadYaw = sin(globalTime * 0.9f) * 5.0f
                        tHalo = 54f
                    }
                }
                blend = 9.0f
            }

            EnemyAttackAnim.WALKING -> {
                // Andando: TRUE 4-leg diagonal quadruped trot for wolves & alternating stomp for Brute!
                val r = runNorm.coerceIn(0.40f, 1.35f)
                when {
                    isWolf -> {
                        val gait = sin(animPhase * 1.65f)
                        val stride = gait * 34f * r
                        tBodyPitch = 4.5f * r + sin(animPhase * 3.3f) * 3.5f
                        tBodyRoll = cos(animPhase * 1.65f) * 4.5f
                        tBob = abs(sin(animPhase * 1.65f)) * 0.11f * r + 0.04f
                        tHeadPitch = 5f + sin(animPhase * 3.3f) * 6.5f
                        tHeadYaw = sin(animPhase * 0.85f) * 10f
                        // Diagonal quadruped trot: LF+RB paired vs RF+LB paired!
                        tLPitch = stride
                        tRBPitch = stride * 0.92f
                        tRPitch = -stride
                        tLBPitch = -stride * 0.92f
                        tTailYaw = sin(animPhase * 1.65f) * 28f
                        tTailPitch = 14f + sin(animPhase * 3.3f) * 8f
                    }
                    archetype == MonsterArchetype.BRUTE -> {
                        val step = sin(animPhase * 1.15f)
                        tBodyPitch = 4.0f * r + abs(step) * 2.5f
                        tBodyRoll = step * 5.2f
                        tBob = abs(step) * 0.09f * r + 0.03f
                        tHeadPitch = 2f
                        tHeadYaw = sin(animPhase * 0.7f) * 7f
                        // Arms counter-swing opposite to legs!
                        tLPitch = -step * 26f - 10f
                        tRPitch = step * 26f - 10f
                        tLBPitch = step * 26f
                        tRBPitch = -step * 26f
                    }
                    archetype == MonsterArchetype.WRAITH -> {
                        val glide = sin(animPhase * 1.4f)
                        tBob = 0.30f + glide * 0.14f
                        tBodyPitch = 12f * r
                        tBodyRoll = cos(animPhase * 0.9f) * 5.5f
                        tHeadPitch = -6f
                        tLPitch = -22f + glide * 16f
                        tRPitch = -22f - glide * 16f
                        tLBPitch = 28f + glide * 16f
                        tRBPitch = 28f - glide * 16f
                        tHalo = 110f
                    }
                    archetype == MonsterArchetype.CAVE_CRAWLER -> {
                        val skitter = sin(animPhase * 2.4f)
                        tBob = abs(skitter) * 0.05f + 0.02f
                        tBodyRoll = skitter * 5.5f
                        tBodyPitch = 3.5f * r
                        tLPitch = -10f + skitter * 14f
                        tRPitch = -10f - skitter * 14f
                        tLYaw = -14f + skitter * 10f
                        tRYaw = 14f - skitter * 10f
                        tLBPitch = skitter * 14f
                        tRBPitch = -skitter * 14f
                        tTailPitch = 16f + abs(skitter) * 8f
                    }
                    archetype == MonsterArchetype.STONE_GOLEM -> {
                        val step = sin(animPhase * 1.0f)
                        tBodyPitch = 3.5f * r + abs(step) * 2.0f
                        tBodyRoll = step * 4.8f
                        tBob = abs(step) * 0.08f * r + 0.02f
                        tLPitch = -step * 24f - 8f
                        tRPitch = step * 24f - 8f
                        tLBPitch = step * 24f
                        tRBPitch = -step * 24f
                        tHalo = 104f
                    }
                    archetype == MonsterArchetype.ABYSSAL_BAT -> {
                        val flap = sin(animPhase * 2.1f)
                        tBob = 0.68f + flap * 0.18f
                        tBodyPitch = 16f * r + flap * 6f
                        tBodyRoll = cos(animPhase * 1.2f) * 7f
                        tLPitch = flap * 34f
                        tRPitch = flap * 34f
                        tLYaw = -6f + flap * 24f
                        tRYaw = 6f - flap * 24f
                        tLBPitch = 28f + flap * 10f
                        tRBPitch = 28f + flap * 10f
                        tTailPitch = -16f + flap * 12f
                    }
                    isFrog -> {
                        val hop = abs(sin(animPhase * (if (archetype == MonsterArchetype.FROG_AGILE) 2.2f else 1.5f)))
                        tBob = hop * (if (archetype == MonsterArchetype.FROG_AGILE) 0.56f else 0.34f) * r
                        tBodyPitch = (hop - 0.35f) * 28f * r
                        tLPitch = -hop * 42f
                        tRPitch = -hop * 42f
                        tLBPitch = hop * 68f
                        tRBPitch = hop * 68f
                        tHalo = 120f
                    }
                    isDryad -> {
                        val sway = sin(globalTime * 1.8f)
                        tBodyPitch = sway * 3.5f
                        tBodyRoll = sin(globalTime * 1.1f) * 3.5f
                        tBob = abs(sway) * 0.06f
                        tLPitch = sway * 16f
                        tRPitch = -sway * 16f
                    }
                }
                blend = 13f
            }

            EnemyAttackAnim.CONJURING -> {
                // Conjurando: dramatic stance rising/howling with pulsing aura & grounded stability
                tr = 1.42f + pulse * 0.22f
                tg = 0.72f + pulse * 0.18f
                tb = 0.58f
                val breath = sin(globalTime * 9.0f)
                when (archetype) {
                    MonsterArchetype.STALKER, MonsterArchetype.SPECTRAL_WOLF -> {
                        tBob = 0.06f + pulse * 0.04f
                        tBodyPitch = -12f + breath * 2.5f
                        tHeadPitch = -24f + breath * 3.5f // fierce howl!
                        tLPitch = -20f + breath * 4f
                        tRPitch = -20f - breath * 4f
                        tLBPitch = 18f
                        tRBPitch = 18f
                        tTailPitch = 28f
                        tTailYaw = sin(globalTime * 7f) * 26f
                        if (archetype == MonsterArchetype.SPECTRAL_WOLF) {
                            tr = 1.12f; tg = 1.25f + pulse * 0.2f; tb = 1.65f + pulse * 0.2f
                        }
                    }
                    MonsterArchetype.BRUTE -> {
                        tBob = 0.06f + pulse * 0.04f
                        tBodyPitch = -12f + breath * 2.2f
                        tLPitch = -132f + breath * 5f
                        tRPitch = -132f - breath * 5f
                        tLBPitch = 10f
                        tRBPitch = -10f
                    }
                    MonsterArchetype.WRAITH -> {
                        tBob = 0.50f + sin(globalTime * 7f) * 0.09f
                        tBodyPitch = -12f + breath * 3.0f
                        tLPitch = -58f; tRPitch = -58f
                        tLYaw = -42f; tRYaw = 42f
                        tLBPitch = 36f + breath * 10f
                        tRBPitch = 36f - breath * 10f
                        tHalo = 250f
                    }
                    MonsterArchetype.CAVE_CRAWLER -> {
                        tBob = 0.05f + pulse * 0.04f
                        tBodyPitch = -10f + breath * 2.5f
                        tLPitch = -42f; tRPitch = -42f
                        tLYaw = -26f; tRYaw = 26f
                        tTailPitch = 34f + breath * 6f
                        tr = 0.90f; tg = 1.38f + pulse * 0.22f; tb = 1.65f + pulse * 0.22f
                    }
                    MonsterArchetype.STONE_GOLEM -> {
                        tBob = 0.08f + pulse * 0.05f
                        tBodyPitch = -10f + breath * 2.2f
                        tLPitch = -124f + breath * 5f
                        tRPitch = -124f - breath * 5f
                        tHalo = 280f
                        tr = 0.85f; tg = 1.45f + pulse * 0.22f; tb = 1.55f + pulse * 0.22f
                    }
                    MonsterArchetype.ABYSSAL_BAT -> {
                        val flap = sin(globalTime * 11f)
                        tBob = 0.92f + flap * 0.14f
                        tBodyPitch = -16f
                        tLPitch = flap * 26f
                        tRPitch = flap * 26f
                        tLYaw = -18f + flap * 20f
                        tRYaw = 18f - flap * 20f
                        tr = 1.48f + pulse * 0.25f; tg = 0.65f; tb = 1.25f + pulse * 0.22f
                    }
                    MonsterArchetype.DRYAD_CORE -> {
                        tBodyPitch = -14f + breath * 2.5f
                        tHeadPitch = -18f + breath * 3f
                        tLPitch = -58f; tRPitch = -58f
                        tr = 1.50f + pulse * 0.25f; tg = 0.62f; tb = 0.50f
                    }
                    MonsterArchetype.DRYAD_LEFT_ARM -> {
                        tLPitch = -112f + breath * 5f
                        tLYaw = -30f
                        tr = 1.44f + pulse * 0.22f; tg = 0.90f; tb = 0.42f
                    }
                    MonsterArchetype.DRYAD_RIGHT_ARM -> {
                        tRPitch = -112f - breath * 5f
                        tRYaw = 30f
                        tr = 1.44f + pulse * 0.22f; tg = 0.90f; tb = 0.42f
                    }
                    MonsterArchetype.FROG_AGILE -> {
                        tBob = 0.04f + pulse * 0.06f
                        tBodyPitch = 14f + breath * 4f
                        tLBPitch = 28f
                        tRBPitch = 28f
                        tr = 1.05f; tg = 1.48f + pulse * 0.2f; tb = 0.85f
                    }
                    MonsterArchetype.FROG_MAGIC_RES -> {
                        tBob = 0.14f + pulse * 0.08f
                        tBodyPitch = -10f + breath * 3f
                        tHeadPitch = -18f
                        tHalo = 300f
                        tr = 0.90f; tg = 1.18f; tb = 1.65f + pulse * 0.25f
                    }
                    MonsterArchetype.STRAW_DUMMY -> {
                        tBodyRoll = sin(globalTime * 7f) * 4f
                        tHalo = 240f
                        tr = 0.85f + pulse * 0.25f; tg = 1.38f + pulse * 0.22f; tb = 0.82f
                    }
                }
                blend = 11f
            }

            EnemyAttackAnim.ATTACKING -> {
                val p = strikeProgress.coerceIn(0f, 1f)
                val wind = (p / 0.34f).coerceIn(0f, 1f)
                val snap = ((p - 0.32f) / 0.24f).coerceIn(0f, 1f)
                val rec = ((p - 0.70f) / 0.30f).coerceIn(0f, 1f)
                tr = 1.38f; tg = 0.84f; tb = 0.72f
                blend = 26f

                when (archetype) {
                    MonsterArchetype.STALKER, MonsterArchetype.SPECTRAL_WOLF -> {
                        // Dynamic leap bite + slash with all 4 legs pushing off and reaching forward!
                        tBob = lerp(0.02f, sin(snap * PI.toFloat()) * 0.58f, snap) * (1f - rec)
                        tBodyPitch = lerp(-16f, 24f, snap) * (1f - rec)
                        tLunge = lerp(-0.22f, 0.82f, snap) * (1f - rec)
                        tHeadPitch = lerp(-18f, 24f, snap) * (1f - rec)
                        tLPitch = lerp(-18f, -108f, snap) * (1f - rec)
                        tRPitch = lerp(8f, -94f, snap) * (1f - rec)
                        tLBPitch = lerp(22f, 64f, snap) * (1f - rec)
                        tRBPitch = lerp(22f, 54f, snap) * (1f - rec)
                        tTailPitch = lerp(24f, -12f, snap) * (1f - rec)
                    }
                    MonsterArchetype.BRUTE -> {
                        tBodyPitch = lerp(-20f, 26f, snap) * (1f - rec)
                        tBob = lerp(0.10f * wind, 0.04f, snap) * (1f - rec)
                        tLunge = lerp(-0.16f, 0.58f, snap) * (1f - rec)
                        tLPitch = lerp(-160f, -18f, snap) * (1f - rec)
                        tRPitch = lerp(-160f, -18f, snap) * (1f - rec)
                        tLBPitch = lerp(-14f, 22f, snap) * (1f - rec)
                        tRBPitch = lerp(14f, -22f, snap) * (1f - rec)
                    }
                    MonsterArchetype.WRAITH -> {
                        tBob = lerp(0.48f, 0.18f, snap) * (1f - rec)
                        tBodyPitch = lerp(-18f, 22f, snap) * (1f - rec)
                        tLunge = lerp(-0.26f, 0.70f, snap) * (1f - rec)
                        tLYaw = lerp(-76f, 54f, snap) * (1f - rec)
                        tRYaw = lerp(76f, -54f, snap) * (1f - rec)
                        tLPitch = lerp(-40f, 24f, snap) * (1f - rec)
                        tRPitch = lerp(-40f, 24f, snap) * (1f - rec)
                        tLBPitch = 42f * snap * (1f - rec)
                        tRBPitch = 42f * snap * (1f - rec)
                        tHalo = 380f
                    }
                    MonsterArchetype.CAVE_CRAWLER -> {
                        tBodyPitch = lerp(-14f, 18f, snap) * (1f - rec)
                        tLunge = lerp(-0.18f, 0.72f, snap) * (1f - rec)
                        tLPitch = lerp(-36f, 12f, snap) * (1f - rec)
                        tRPitch = lerp(-36f, 12f, snap) * (1f - rec)
                        tLYaw = lerp(-46f, 28f, snap) * (1f - rec)
                        tRYaw = lerp(46f, -28f, snap) * (1f - rec)
                        tTailPitch = lerp(28f, 72f, snap) * (1f - rec)
                    }
                    MonsterArchetype.STONE_GOLEM -> {
                        tBodyPitch = lerp(-22f, 28f, snap) * (1f - rec)
                        tBob = lerp(0.10f * wind, 0.04f, snap) * (1f - rec)
                        tLunge = lerp(-0.18f, 0.62f, snap) * (1f - rec)
                        tLPitch = lerp(-165f, -14f, snap) * (1f - rec)
                        tRPitch = lerp(-165f, -14f, snap) * (1f - rec)
                        tLBPitch = lerp(-12f, 20f, snap) * (1f - rec)
                        tRBPitch = lerp(12f, -20f, snap) * (1f - rec)
                        tHalo = 420f
                    }
                    MonsterArchetype.ABYSSAL_BAT -> {
                        tBob = lerp(0.95f, 0.34f, snap) * (1f - rec)
                        tBodyPitch = lerp(-18f, 34f, snap) * (1f - rec)
                        tLunge = lerp(-0.28f, 0.88f, snap) * (1f - rec)
                        tLPitch = lerp(-36f, 32f, snap) * (1f - rec)
                        tRPitch = lerp(-36f, 32f, snap) * (1f - rec)
                        tLYaw = lerp(-38f, 24f, snap) * (1f - rec)
                        tRYaw = lerp(38f, -24f, snap) * (1f - rec)
                        tTailPitch = lerp(-24f, 44f, snap) * (1f - rec)
                    }
                    MonsterArchetype.DRYAD_CORE -> {
                        tBodyPitch = lerp(-20f, 24f, snap) * (1f - rec)
                        tHeadPitch = lerp(-16f, 20f, snap) * (1f - rec)
                        tLPitch = lerp(-68f, 26f, snap) * (1f - rec)
                        tRPitch = lerp(-68f, 26f, snap) * (1f - rec)
                    }
                    MonsterArchetype.DRYAD_LEFT_ARM -> {
                        tLPitch = lerp(-120f, 38f, snap) * (1f - rec)
                        tLYaw = lerp(-45f, 38f, snap) * (1f - rec)
                    }
                    MonsterArchetype.DRYAD_RIGHT_ARM -> {
                        tRPitch = lerp(-120f, 38f, snap) * (1f - rec)
                        tRYaw = lerp(45f, -38f, snap) * (1f - rec)
                    }
                    MonsterArchetype.FROG_AGILE, MonsterArchetype.FROG_MAGIC_RES -> {
                        tBob = sin(snap * PI.toFloat()) * 0.82f * (1f - rec)
                        tBodyPitch = lerp(-18f, 26f, snap) * (1f - rec)
                        tLunge = lerp(-0.18f, 0.90f, snap) * (1f - rec)
                        tLPitch = lerp(12f, -64f, snap) * (1f - rec)
                        tRPitch = lerp(12f, -64f, snap) * (1f - rec)
                        tLBPitch = lerp(16f, 82f, snap) * (1f - rec)
                        tRBPitch = lerp(16f, 82f, snap) * (1f - rec)
                        tHalo = 380f
                    }
                    MonsterArchetype.STRAW_DUMMY -> {
                        // Cura Total shimmer pulse (never swings!)
                        tBodyRoll = sin(p * 18f) * 6f * (1f - rec)
                        tHalo = 420f
                        tr = 0.72f + pulse * 0.45f; tg = 1.55f; tb = 0.90f
                    }
                }
            }

            EnemyAttackAnim.DEAD -> {
                // Morto: staggers, falls flat BACKWARD (-88 deg) ON TOP of the ground, fades out cleanly!
                val p = deathProgress.coerceIn(0f, 1f)
                val recoil = (p / 0.22f).coerceIn(0f, 1f)
                val fall = ((p - 0.16f) / 0.44f).coerceIn(0f, 1f)
                val smoothFall = fall * fall * (3f - 2f * fall)
                val fade = ((p - 0.58f) / 0.42f).coerceIn(0f, 1f)

                tOpacity = (1f - fade).coerceIn(0f, 1f)
                tr = lerp(1.55f, 0.16f, fade)
                tg = lerp(0.45f, 0.12f, fade)
                tb = lerp(0.32f, 0.14f, fade)
                blend = 20f

                when (archetype) {
                    MonsterArchetype.STALKER, MonsterArchetype.SPECTRAL_WOLF -> {
                        tBodyPitch = lerp(-24f * recoil, -88f, smoothFall)
                        tBodyRoll = lerp(0f, 12f * sin(p * PI.toFloat()), smoothFall)
                        // Elevated slightly when flat on back so torso rests visibly ON the dirt!
                        tBob = lerp(0.06f * recoil, 0.34f, smoothFall)
                        tHeadPitch = lerp(-36f * recoil, -18f, smoothFall)
                        tLPitch = lerp(-36f, -120f, smoothFall)
                        tRPitch = lerp(-36f, -108f, smoothFall)
                        tLBPitch = lerp(12f, -32f, smoothFall)
                        tRBPitch = lerp(12f, -24f, smoothFall)
                        tTailPitch = lerp(0f, -26f, smoothFall)
                        tLunge = lerp(-0.20f * recoil, -0.40f, smoothFall)
                        if (archetype == MonsterArchetype.SPECTRAL_WOLF) {
                            tb = lerp(1.65f, 0.22f, fade)
                            tg = lerp(0.95f, 0.18f, fade)
                        }
                    }
                    MonsterArchetype.BRUTE -> {
                        tBodyPitch = lerp(-26f * recoil, -88f, smoothFall)
                        tBob = lerp(0.05f * recoil, 0.46f, smoothFall)
                        tHeadPitch = lerp(-30f * recoil, -18f, smoothFall)
                        tLPitch = lerp(-56f, -135f, smoothFall)
                        tRPitch = lerp(-56f, -135f, smoothFall)
                        tLBPitch = lerp(0f, -18f, smoothFall)
                        tRBPitch = lerp(0f, -12f, smoothFall)
                        tLunge = lerp(-0.28f * recoil, -0.52f, smoothFall)
                    }
                    MonsterArchetype.WRAITH -> {
                        tBodyPitch = lerp(-34f * recoil, -90f, smoothFall)
                        tBodyRoll = lerp(0f, 16f * sin(p * PI.toFloat()), smoothFall)
                        tBob = lerp(0.35f, 0.28f, smoothFall)
                        tHeadPitch = lerp(-38f, -20f, smoothFall)
                        tLPitch = lerp(-60f, -130f, smoothFall); tLYaw = lerp(-40f, -22f, smoothFall)
                        tRPitch = lerp(-60f, -130f, smoothFall); tRYaw = lerp(40f, 22f, smoothFall)
                        tLBPitch = lerp(10f, 45f, smoothFall)
                        tRBPitch = lerp(10f, 45f, smoothFall)
                        tHalo = lerp(180f, 520f, p)
                        tb = lerp(1.60f, 0.20f, fade)
                    }
                    MonsterArchetype.CAVE_CRAWLER -> {
                        tBodyPitch = lerp(-18f * recoil, -172f, smoothFall)
                        tBob = lerp(0.06f * recoil, 0.72f, smoothFall)
                        tLPitch = lerp(-34f, 45f, smoothFall)
                        tRPitch = lerp(-34f, 45f, smoothFall)
                        tTailPitch = lerp(12f, -34f, smoothFall)
                        tr = lerp(0.95f, 0.16f, fade); tg = lerp(1.5f, 0.20f, fade); tb = lerp(1.7f, 0.24f, fade)
                    }
                    MonsterArchetype.STONE_GOLEM -> {
                        tBodyPitch = lerp(-24f * recoil, -88f, smoothFall)
                        tBob = lerp(0.06f * recoil, 0.50f, smoothFall)
                        tLPitch = lerp(-56f, -138f, smoothFall)
                        tRPitch = lerp(-56f, -138f, smoothFall)
                        tHalo = lerp(180f, 560f, p)
                        tr = lerp(0.90f, 0.14f, fade); tg = lerp(1.45f, 0.18f, fade); tb = lerp(1.55f, 0.20f, fade)
                    }
                    MonsterArchetype.ABYSSAL_BAT -> {
                        tBodyPitch = lerp(-28f * recoil, -86f, smoothFall)
                        tBodyRoll = lerp(0f, 22f * sin(p * PI.toFloat()), smoothFall)
                        tBob = lerp(0.72f, 0.22f, smoothFall)
                        tLPitch = lerp(-20f, 52f, smoothFall)
                        tRPitch = lerp(-20f, 52f, smoothFall)
                        tr = lerp(1.55f, 0.16f, fade); tg = lerp(0.55f, 0.10f, fade); tb = lerp(1.35f, 0.18f, fade)
                    }
                    MonsterArchetype.DRYAD_CORE -> {
                        tBodyPitch = lerp(-18f * recoil, -88f, smoothFall)
                        tBob = lerp(0.05f, 0.15f, smoothFall)
                        tHeadPitch = lerp(-24f, -38f, smoothFall)
                        tLPitch = lerp(-40f, 35f, smoothFall)
                        tRPitch = lerp(-40f, 35f, smoothFall)
                        tr = lerp(1.6f, 0.18f, fade)
                        tg = lerp(0.95f, 0.14f, fade)
                        tb = lerp(0.35f, 0.10f, fade)
                    }
                    MonsterArchetype.DRYAD_LEFT_ARM -> {
                        tLPitch = lerp(-15f, 72f, smoothFall)
                        tLYaw = lerp(0f, -30f, smoothFall)
                        tr = lerp(1.3f, 0.16f, fade)
                        tg = lerp(0.6f, 0.12f, fade)
                        tb = lerp(0.3f, 0.10f, fade)
                    }
                    MonsterArchetype.DRYAD_RIGHT_ARM -> {
                        tRPitch = lerp(-15f, 72f, smoothFall)
                        tRYaw = lerp(0f, 30f, smoothFall)
                        tr = lerp(1.3f, 0.16f, fade)
                        tg = lerp(0.6f, 0.12f, fade)
                        tb = lerp(0.3f, 0.10f, fade)
                    }
                    MonsterArchetype.FROG_AGILE, MonsterArchetype.FROG_MAGIC_RES -> {
                        tBodyPitch = lerp(-20f * recoil, -170f, smoothFall)
                        tBob = lerp(0.08f * recoil, 0.62f, smoothFall)
                        tLPitch = lerp(-22f, 44f, smoothFall)
                        tRPitch = lerp(-22f, 44f, smoothFall)
                        tLBPitch = lerp(10f, 65f, smoothFall)
                        tRBPitch = lerp(10f, 65f, smoothFall)
                        tr = lerp(1.1f, 0.16f, fade)
                        tg = lerp(1.4f, 0.18f, fade)
                        tb = lerp(if (archetype == MonsterArchetype.FROG_MAGIC_RES) 1.7f else 0.9f, 0.18f, fade)
                    }
                    MonsterArchetype.STRAW_DUMMY -> {
                        tBodyPitch = lerp(0f, -85f, smoothFall)
                        tBodyRoll = sin(p * 30f) * 18f * (1f - fade)
                        tHalo = 620f
                        tr = lerp(1.85f, 0.25f, fade)
                        tg = lerp(1.15f, 0.16f, fade)
                        tb = lerp(0.32f, 0.10f, fade)
                    }
                }
            }
        }

        if ((hurtTimer > 0f || hitFlash > 0.15f) && attackAnim != EnemyAttackAnim.DEAD) {
            val hNorm = if (hurtTimer > 0f) {
                (hurtTimer / hurtMaxTimer.coerceAtLeast(0.18f)).coerceIn(0f, 1f)
            } else {
                hitFlash.coerceIn(0f, 1f)
            }
            val intens = hurtIntensity.coerceIn(0.6f, 1.8f)
            val snap = kotlin.math.sqrt(hNorm)
            // Classic fighting-game impact shake during the initial frames of hit-stun
            val shakeWindow = ((hNorm - 0.35f) / 0.65f).coerceIn(0f, 1f)
            val jitter = sin(globalTime * 72f + animPhase * 3.1f) * shakeWindow * intens
            val side = if (hurtSideSign >= 0f) 1f else -1f

            when {
                archetype == MonsterArchetype.DRYAD_LEFT_ARM -> {
                    tLPitch = -48f * snap * intens + jitter * 14f
                    tLYaw = -32f * side * snap * intens
                    tBodyRoll = 18f * side * snap * intens
                    tLunge = -0.32f * snap * intens
                }
                archetype == MonsterArchetype.DRYAD_RIGHT_ARM -> {
                    tRPitch = -48f * snap * intens + jitter * 14f
                    tRYaw = 32f * side * snap * intens
                    tBodyRoll = -18f * side * snap * intens
                    tLunge = -0.32f * snap * intens
                }
                isDryad -> {
                    tBodyPitch = -24f * snap * intens + jitter * 5f
                    tBodyRoll = 14f * side * snap * intens + jitter * 4f
                    tHeadPitch = -32f * snap * intens
                    tHeadYaw = 24f * side * snap * intens
                    tLPitch = -46f * snap * intens
                    tRPitch = -46f * snap * intens
                    tLunge = -0.26f * snap * intens
                }
                isWolf -> {
                    tBodyPitch = -26f * snap * intens + jitter * 6f
                    tBodyRoll = 16f * side * snap * intens + jitter * 5f
                    tHeadPitch = -30f * snap * intens
                    tHeadYaw = 26f * side * snap * intens
                    tLPitch = -44f * snap * intens
                    tRPitch = -32f * snap * intens
                    tLBPitch = 18f * snap * intens
                    tRBPitch = 18f * snap * intens
                    tTailPitch = -26f * snap
                    tLunge = -0.30f * snap * intens
                    tBob = maxOf(tBob, 0.14f * snap * intens)
                }
                isFrog -> {
                    tBodyPitch = -34f * snap * intens + jitter * 8f
                    tBodyRoll = 20f * side * snap * intens
                    tLPitch = -52f * snap * intens
                    tRPitch = -52f * snap * intens
                    tLBPitch = 28f * snap
                    tRBPitch = 28f * snap
                    tLunge = -0.28f * snap * intens
                    tBob = maxOf(tBob, 0.22f * snap * intens)
                }
                else -> {
                    tBodyPitch = -28f * snap * intens + jitter * 6f
                    tBodyRoll = 16f * side * snap * intens + jitter * 5f
                    tHeadPitch = -28f * snap * intens
                    tHeadYaw = 22f * side * snap * intens
                    tLPitch = -48f * snap * intens
                    tLYaw = -26f * snap
                    tRPitch = -48f * snap * intens
                    tRYaw = 26f * snap
                    tLunge = -0.32f * snap * intens
                    tBob = maxOf(tBob, 0.10f * snap * intens)
                }
            }
            tr = maxOf(tr, 1.38f * snap + 0.55f)
            tg = lerp(tg, 0.72f, 0.45f * snap)
            tb = lerp(tb, 0.68f, 0.45f * snap)
            blend = 36f
        }

        out.bodyPitch = damp(out.bodyPitch, tBodyPitch, blend, dt)
        out.bodyRoll = damp(out.bodyRoll, tBodyRoll, blend, dt)
        out.bodyBob = damp(out.bodyBob, tBob, blend, dt)
        out.lungeForward = damp(out.lungeForward, tLunge, blend, dt)
        out.headPitch = damp(out.headPitch, tHeadPitch, blend, dt)
        out.headYaw = damp(out.headYaw, tHeadYaw, blend, dt)
        out.leftLimbPitch = damp(out.leftLimbPitch, tLPitch, blend, dt)
        out.leftLimbYaw = damp(out.leftLimbYaw, tLYaw, blend, dt)
        out.rightLimbPitch = damp(out.rightLimbPitch, tRPitch, blend, dt)
        out.rightLimbYaw = damp(out.rightLimbYaw, tRYaw, blend, dt)
        out.leftBackLimbPitch = damp(out.leftBackLimbPitch, tLBPitch, blend, dt)
        out.rightBackLimbPitch = damp(out.rightBackLimbPitch, tRBPitch, blend, dt)
        out.tailPitch = damp(out.tailPitch, tTailPitch, blend, dt)
        out.tailYaw = damp(out.tailYaw, tTailYaw, blend, dt)
        out.haloSpinRate = damp(out.haloSpinRate, tHalo, 8f, dt)
        out.tintR = damp(out.tintR, tr, 12f, dt)
        out.tintG = damp(out.tintG, tg, 12f, dt)
        out.tintB = damp(out.tintB, tb, 12f, dt)
        out.opacity = damp(out.opacity, tOpacity, 14f, dt)
    }
}
