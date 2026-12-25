package com.example.game.engine

import com.example.game.math.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-body biomechanical keyframe state for the beach awakening & cliff flashback sequences.
 * All angles follow HeroPoseAnimator OpenGL right-handed conventions:
 * - Pelvis pivot rests at y = 0.89m standing; thigh = 0.43m, shin+boot = 0.44m.
 * - rotateX(-a) swings downward limbs (-Y) forward (+Z); rotateX(+a) bends torso forward (+Z).
 * - rotateZ(+a) lifts right limb outward (+X); rotateZ(-a) lifts left limb outward (-X).
 */
data class KeyframePose(
    val pelvisDrop: Float = 0f,
    val pelvisPitch: Float = 0f,
    val pelvisRoll: Float = 0f,
    val pelvisTwist: Float = 0f,
    val chestPitch: Float = 0f,
    val chestTwist: Float = 0f,
    val chestRoll: Float = 0f,
    val headYaw: Float = 0f,
    val headPitch: Float = 0f,
    val lThighPitch: Float = 0f,
    val lThighRoll: Float = 0f,
    val lKneeBend: Float = 4f,
    val rThighPitch: Float = 0f,
    val rThighRoll: Float = 0f,
    val rKneeBend: Float = 4f,
    val lShPitch: Float = -5f,
    val lShRoll: Float = -10f,
    val lElbowBend: Float = 16f,
    val rShPitch: Float = -5f,
    val rShRoll: Float = 10f,
    val rElbowBend: Float = 16f,
    val swordPitch: Float = 96f,
    val swordYaw: Float = 0f,
    val swordRoll: Float = 0f,
)

object OpeningCutsceneAnimator {

    private fun smooth01(x: Float): Float {
        val t = x.coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun blend(a: KeyframePose, b: KeyframePose, rawT: Float): KeyframePose {
        val t = smooth01(rawT)
        return KeyframePose(
            pelvisDrop = lerp(a.pelvisDrop, b.pelvisDrop, t),
            pelvisPitch = lerp(a.pelvisPitch, b.pelvisPitch, t),
            pelvisRoll = lerp(a.pelvisRoll, b.pelvisRoll, t),
            pelvisTwist = lerp(a.pelvisTwist, b.pelvisTwist, t),
            chestPitch = lerp(a.chestPitch, b.chestPitch, t),
            chestTwist = lerp(a.chestTwist, b.chestTwist, t),
            chestRoll = lerp(a.chestRoll, b.chestRoll, t),
            headYaw = lerp(a.headYaw, b.headYaw, t),
            headPitch = lerp(a.headPitch, b.headPitch, t),
            lThighPitch = lerp(a.lThighPitch, b.lThighPitch, t),
            lThighRoll = lerp(a.lThighRoll, b.lThighRoll, t),
            lKneeBend = lerp(a.lKneeBend, b.lKneeBend, t),
            rThighPitch = lerp(a.rThighPitch, b.rThighPitch, t),
            rThighRoll = lerp(a.rThighRoll, b.rThighRoll, t),
            rKneeBend = lerp(a.rKneeBend, b.rKneeBend, t),
            lShPitch = lerp(a.lShPitch, b.lShPitch, t),
            lShRoll = lerp(a.lShRoll, b.lShRoll, t),
            lElbowBend = lerp(a.lElbowBend, b.lElbowBend, t),
            rShPitch = lerp(a.rShPitch, b.rShPitch, t),
            rShRoll = lerp(a.rShRoll, b.rShRoll, t),
            rElbowBend = lerp(a.rElbowBend, b.rElbowBend, t),
            swordPitch = lerp(a.swordPitch, b.swordPitch, t),
            swordYaw = lerp(a.swordYaw, b.swordYaw, t),
            swordRoll = lerp(a.swordRoll, b.swordRoll, t),
        )
    }

    // 1. Unconscious supine on the sand (back flat at y ~ 0.16m, right knee gently bent up, arms limp)
    val POSE_SUPINE = KeyframePose(
        pelvisDrop = 0.73f,
        pelvisPitch = -90f,
        pelvisRoll = 2f,
        chestPitch = -2f,
        chestTwist = 4f,
        headYaw = 28f,
        headPitch = -8f,
        lThighPitch = -8f,
        lThighRoll = -10f,
        lKneeBend = 18f,
        rThighPitch = -32f,
        rThighRoll = 12f,
        rKneeBend = 66f,
        lShPitch = -16f,
        lShRoll = -56f,
        lElbowBend = 24f,
        rShPitch = 14f,
        rShRoll = 48f,
        rElbowBend = 34f,
    )

    // 2. Groggy stirring: chin tucks, torso begins twisting toward left hip, knees draw together
    private val POSE_STIR_ROLL = KeyframePose(
        pelvisDrop = 0.70f,
        pelvisPitch = -68f,
        pelvisRoll = -34f,
        pelvisTwist = -16f,
        chestPitch = 20f,
        chestTwist = -26f,
        chestRoll = -10f,
        headYaw = -18f,
        headPitch = 22f,
        lThighPitch = -48f,
        lThighRoll = -12f,
        lKneeBend = 76f,
        rThighPitch = -62f,
        rThighRoll = 6f,
        rKneeBend = 82f,
        lShPitch = -38f,
        lShRoll = -26f,
        lElbowBend = 82f, // Left forearm braced on sand under chest
        rShPitch = -68f,
        rShRoll = -32f,
        rElbowBend = 40f, // Right hand swinging across to plant on sand
    )

    // 3. Pushing up to seated: hips grounded, knees bent upward naturally, right hand bracing on sand
    private val POSE_SEATED = KeyframePose(
        pelvisDrop = 0.70f,
        pelvisPitch = -22f,
        pelvisRoll = -6f,
        pelvisTwist = 6f,
        chestPitch = 36f,
        chestTwist = 8f,
        headYaw = 14f,
        headPitch = -8f,
        lThighPitch = -96f,
        lThighRoll = -16f,
        lKneeBend = 88f,
        rThighPitch = -88f,
        rThighRoll = 18f,
        rKneeBend = 82f,
        lShPitch = -22f,
        lShRoll = -26f,
        lElbowBend = 28f,
        rShPitch = 14f,
        rShRoll = 30f,
        rElbowBend = 20f, // Straight-ish arm planting flat behind/beside right hip
    )

    // 4. Seated head-clutch beat (disoriented pause noticing aching head)
    private val POSE_SEATED_DIZZY = POSE_SEATED.copy(
        pelvisDrop = 0.69f,
        chestPitch = 30f,
        headYaw = -12f,
        headPitch = 12f,
        lShPitch = -98f,
        lShRoll = 22f,
        lElbowBend = 108f, // Left hand rises to temple
        rShPitch = 8f,
        rShRoll = 28f,
        rElbowBend = 22f, // Right hand stays anchored on sand supporting torso
    )

    // 5. Hand-plant tripod: weight shifts forward onto right hand planted on sand + left foot stepping up
    private val POSE_HAND_PLANT = KeyframePose(
        pelvisDrop = 0.51f,
        pelvisPitch = 4f,
        pelvisRoll = 6f,
        pelvisTwist = -10f,
        chestPitch = 54f,
        chestTwist = 12f,
        headYaw = -6f,
        headPitch = -24f,
        lThighPitch = -84f,
        lThighRoll = -8f,
        lKneeBend = 86f,
        rThighPitch = 12f,
        rThighRoll = 8f,
        rKneeBend = 88f,
        lShPitch = -42f,
        lShRoll = 10f,
        lElbowBend = 40f, // Left hand braces on left knee
        rShPitch = -56f,
        rShRoll = 18f,
        rElbowBend = 16f, // Right palm planted squarely on sand
    )

    // 6. Half-kneel pause: torso unwinds slightly, right hand leaves sand to push thigh, left foot planted
    private val POSE_HALF_KNEEL = KeyframePose(
        pelvisDrop = 0.44f,
        pelvisPitch = 0f,
        pelvisRoll = 0f,
        pelvisTwist = 4f,
        chestPitch = 28f,
        chestTwist = 4f,
        headYaw = 8f,
        headPitch = -14f,
        lThighPitch = -88f,
        lThighRoll = -6f,
        lKneeBend = 88f,
        rThighPitch = 4f,
        rThighRoll = 6f,
        rKneeBend = 86f,
        lShPitch = -36f,
        lShRoll = 12f,
        lElbowBend = 48f, // Pressing down on front thigh
        rShPitch = -28f,
        rShRoll = 22f,
        rElbowBend = 32f, // Lifting off sand to counterbalance
    )

    // 7. Rising quad-drive: hips lift first while chest stays pitched forward over front foot
    private val POSE_RISE_DRIVE = KeyframePose(
        pelvisDrop = 0.22f,
        chestPitch = 22f,
        headPitch = -12f,
        lThighPitch = -44f,
        lThighRoll = -4f,
        lKneeBend = 48f,
        rThighPitch = 14f,
        rThighRoll = 4f,
        rKneeBend = 36f,
        lShPitch = -28f,
        lShRoll = -14f,
        lElbowBend = 34f,
        rShPitch = -18f,
        rShRoll = 24f,
        rElbowBend = 26f,
    )

    // 8. Standing dizzy settle (slightly bent knees, catching balance looking toward sword)
    private val POSE_STAND_SETTLE = KeyframePose(
        pelvisDrop = 0.06f,
        chestPitch = 10f,
        chestRoll = -4f,
        headYaw = 6f,
        headPitch = 10f,
        lThighPitch = -10f,
        lThighRoll = -5f,
        lKneeBend = 18f,
        rThighPitch = 8f,
        rThighRoll = 5f,
        rKneeBend = 14f,
        lShPitch = -12f,
        lShRoll = -22f,
        lElbowBend = 32f,
        rShPitch = -14f,
        rShRoll = 20f,
        rElbowBend = 28f,
    )

    // 9. Crouch descent preparatory bend toward sword
    private val POSE_STAND_LOOK_SWORD = KeyframePose(
        pelvisDrop = 0.04f,
        chestPitch = 14f,
        headPitch = 18f,
        lThighPitch = -8f,
        lThighRoll = -4f,
        lKneeBend = 12f,
        rThighPitch = 6f,
        rThighRoll = 4f,
        rKneeBend = 12f,
        lShPitch = -10f,
        lShRoll = -14f,
        lElbowBend = 22f,
        rShPitch = -18f,
        rShRoll = 14f,
        rElbowBend = 24f,
    )

    // 10. Deep half-kneel reach for the fallen greatsword hilt
    private val POSE_KNEEL_REACH = KeyframePose(
        pelvisDrop = 0.45f,
        pelvisPitch = 4f,
        chestPitch = 52f,
        chestTwist = -10f,
        headPitch = -22f,
        lThighPitch = -86f,
        lThighRoll = -8f,
        lKneeBend = 86f,
        rThighPitch = 8f,
        rThighRoll = 6f,
        rKneeBend = 86f,
        lShPitch = -36f,
        lShRoll = 12f,
        lElbowBend = 42f, // Left hand steadying on left knee
        rShPitch = -56f,
        rShRoll = -8f,
        rElbowBend = 14f, // Right arm reaching straight down to sand hilt
    )

    // 11. Grip & recoil shock as flashback triggers
    private val POSE_GRIP_FLASHBACK = KeyframePose(
        pelvisDrop = 0.34f,
        pelvisPitch = 0f,
        chestPitch = 24f,
        chestTwist = 12f,
        headPitch = -18f,
        headYaw = -10f,
        lThighPitch = -66f,
        lThighRoll = -8f,
        lKneeBend = 70f,
        rThighPitch = 12f,
        rThighRoll = 6f,
        rKneeBend = 62f,
        lShPitch = -86f,
        lShRoll = 20f,
        lElbowBend = 104f, // Left hand clutches forehead at sudden memory spike
        rShPitch = -42f,
        rShRoll = 26f,
        rElbowBend = 34f,
        swordPitch = 128f,
        swordYaw = -14f,
        swordRoll = -10f,
    )

    /**
     * Evaluates the full biomechanically sequenced awakening get-up (t in 0..8.6s).
     */
    fun evalGetUp(t: Float): KeyframePose {
        val breathe = sin(t * 2.1f) * 0.5f + 0.5f
        return when {
            t < 2.2f -> POSE_SUPINE.copy(
                chestPitch = POSE_SUPINE.chestPitch - breathe * 3.0f,
                headYaw = 28f + sin(t * 1.1f) * 4f,
            )
            t < 3.6f -> blend(POSE_SUPINE, POSE_STIR_ROLL, (t - 2.2f) / 1.4f)
            t < 4.9f -> blend(POSE_STIR_ROLL, POSE_SEATED, (t - 3.6f) / 1.3f)
            t < 6.0f -> blend(POSE_SEATED, POSE_SEATED_DIZZY, (t - 4.9f) / 0.55f).let {
                if (t < 5.45f) it else blend(POSE_SEATED_DIZZY, POSE_SEATED, (t - 5.45f) / 0.55f)
            }
            t < 7.1f -> blend(POSE_SEATED, POSE_HAND_PLANT, (t - 6.0f) / 1.1f)
            t < 7.9f -> blend(POSE_HAND_PLANT, POSE_HALF_KNEEL, (t - 7.1f) / 0.8f)
            t < 8.7f -> blend(POSE_HALF_KNEEL, POSE_RISE_DRIVE, (t - 7.9f) / 0.8f)
            else -> {
                val settle = ((t - 8.7f) / 0.9f).coerceIn(0f, 1f)
                val base = blend(POSE_RISE_DRIVE, POSE_STAND_SETTLE, settle)
                val wobble = sin(t * 4.2f) * 5.5f * (1f - settle * 0.5f)
                base.copy(
                    pelvisRoll = base.pelvisRoll + wobble * 0.55f,
                    chestRoll = base.chestRoll - wobble * 0.45f,
                )
            }
        }
    }

    /**
     * Evaluates the heavy kneeling crouch to reach and pick up the fallen greatsword (k in 0..1).
     */
    fun evalPickUpSword(k: Float): KeyframePose = when {
        k < 0.22f -> blend(POSE_STAND_LOOK_SWORD, POSE_HALF_KNEEL, k / 0.22f)
        k < 0.50f -> blend(POSE_HALF_KNEEL, POSE_KNEEL_REACH, (k - 0.22f) / 0.28f)
        k < 0.64f -> POSE_KNEEL_REACH.copy(
            rShPitch = POSE_KNEEL_REACH.rShPitch - sin(((k - 0.50f) / 0.14f) * PI.toFloat()) * 6f,
        )
        else -> blend(POSE_KNEEL_REACH, POSE_GRIP_FLASHBACK, (k - 0.64f) / 0.36f)
    }

    /**
     * Articulated ragdoll pose for the high-cliff flashback fall:
     * freefall windmilling limbs -> tucked protective ball on cliff ledge impacts -> limp supine crash settle.
     */
    fun evalRagdollFall(fallT: Float, elapsed: Float): KeyframePose {
        val flail = KeyframePose(
            pelvisDrop = 0f,
            chestPitch = -14f + sin(elapsed * 8.5f) * 18f,
            chestTwist = sin(elapsed * 7.2f) * 26f,
            chestRoll = cos(elapsed * 6.4f) * 16f,
            headYaw = sin(elapsed * 9.0f) * 24f,
            headPitch = -22f + cos(elapsed * 8.0f) * 16f,
            lThighPitch = -24f + sin(elapsed * 12.5f) * 38f,
            lThighRoll = -22f - absSin(elapsed * 5.0f) * 16f,
            lKneeBend = 34f + absSin(elapsed * 11.2f) * 52f,
            rThighPitch = -12f + cos(elapsed * 11.0f) * 42f,
            rThighRoll = 22f + absSin(elapsed * 5.7f) * 16f,
            rKneeBend = 28f + absSin(elapsed * 10.4f + 1.2f) * 58f,
            lShPitch = -118f + sin(elapsed * 13.4f) * 46f,
            lShRoll = -48f + cos(elapsed * 9.6f) * 28f,
            lElbowBend = 28f + absSin(elapsed * 12.0f) * 44f,
            rShPitch = -104f + cos(elapsed * 12.8f) * 52f,
            rShRoll = 52f + sin(elapsed * 8.9f) * 26f,
            rElbowBend = 24f + absSin(elapsed * 11.0f + 0.9f) * 46f,
        )
        val impactTuck = KeyframePose(
            pelvisDrop = 0f,
            chestPitch = 46f,
            chestTwist = -18f,
            headPitch = 28f,
            lThighPitch = -98f,
            lThighRoll = -10f,
            lKneeBend = 108f,
            rThighPitch = -92f,
            rThighRoll = 10f,
            rKneeBend = 104f,
            lShPitch = -102f,
            lShRoll = 22f,
            lElbowBend = 108f,
            rShPitch = -96f,
            rShRoll = -24f,
            rElbowBend = 102f,
        )
        return when {
            // Brief edge stumble & lunge into void
            fallT < 0.08f -> blend(POSE_STAND_SETTLE, flail, fallT / 0.08f)
            // First cliff ledge impact curl
            fallT in 0.40f..0.54f -> {
                val u = (fallT - 0.40f) / 0.14f
                if (u < 0.35f) blend(flail, impactTuck, u / 0.35f)
                else blend(impactTuck, flail, (u - 0.35f) / 0.65f)
            }
            // Second outcrop impact curl
            fallT in 0.68f..0.80f -> {
                val u = (fallT - 0.68f) / 0.12f
                if (u < 0.35f) blend(flail, impactTuck.copy(chestTwist = 22f), u / 0.35f)
                else blend(impactTuck.copy(chestTwist = 22f), flail, (u - 0.35f) / 0.65f)
            }
            // Sand crash impact settling into exact supine awakening pose
            fallT > 0.88f -> blend(flail, POSE_SUPINE.copy(pelvisDrop = 0f, pelvisPitch = 0f, pelvisRoll = 0f), (fallT - 0.88f) / 0.12f)
            else -> flail
        }
    }

    private fun absSin(x: Float): Float {
        val s = sin(x)
        return if (s < 0f) -s else s
    }

    fun applyToRig(kp: KeyframePose, rig: HeroRigPose) {
        rig.pelvisDrop = kp.pelvisDrop
        rig.pelvisTwist = kp.pelvisTwist
        rig.pelvisTiltZ = 0f
        rig.chestPitch = kp.chestPitch
        rig.chestTwist = kp.chestTwist
        rig.chestRoll = kp.chestRoll
        rig.headYaw = kp.headYaw
        rig.headPitch = kp.headPitch
        rig.lThighPitch = kp.lThighPitch
        rig.lThighRoll = kp.lThighRoll
        rig.lKneeBend = kp.lKneeBend
        rig.rThighPitch = kp.rThighPitch
        rig.rThighRoll = kp.rThighRoll
        rig.rKneeBend = kp.rKneeBend
        rig.lShPitch = kp.lShPitch
        rig.lShRoll = kp.lShRoll
        rig.lElbowBend = kp.lElbowBend
        rig.rShPitch = kp.rShPitch
        rig.rShRoll = kp.rShRoll
        rig.rElbowBend = kp.rElbowBend
        rig.swordPitch = kp.swordPitch
        rig.swordYaw = kp.swordYaw
        rig.swordRoll = kp.swordRoll
        rig.bodySpinDeg = 0f
        rig.bodyPitchSpinDeg = 0f
        rig.lungeForward = 0f
        rig.jumpHeight = 0f
    }
}
