package com.example.game.geometry

import com.example.game.math.Rgb
import com.example.game.math.Vec3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class NpcSkinTone(val hex: Int) {
    FAIR(0xF2CCB2),
    OLIVE(0xD8A77E),
    TAN(0xB87E52),
    BROWN(0x7E4E31),
    DEEP(0x4E2F1E),
}

enum class NpcGender {
    MALE,
    FEMALE,
}

enum class NpcBodyStyle {
    BLACKSMITH,
    WOMAN_DRESS,
    WOMAN_TUNIC,
    GUARD_ARMOR,
    ELDER_ROBE,
    SCHOLAR_COAT,
    SCOUT_CLOAK,
    MERCHANT_VEST,
}

enum class NpcHairStyle {
    SHORT_CROP,
    BALD_CROWN_BEARD,
    AFRO_PUFF,
    LONG_WAVY,
    PONYTAIL,
    BUN_ELEGANT,
    BRAID,
    GUARD_HELM,
    SCHOLAR_HAT,
    ELDER_LONG_BEARD,
    SCOUT_HOOD,
}

enum class NpcPropKind {
    NONE,
    HAMMER,
    SPEAR,
    STAFF,
    BOOK,
    TRAY,
    LANTERN,
    POUCH,
}

/**
 * Full procedural posture set for articulated low-poly NPCs.
 * Supports standing, walking with bent knees/elbows, conversational gestures,
 * sitting (hips dropped & knees bent 86°), lying down, getting up with hand/knee support,
 * and relaxed contrapposto leaning.
 */
enum class NpcPosture {
    STAND,
    WALK,
    TALK,
    SIT,
    LIE_DOWN,
    GET_UP,
    LEAN_REST,
}

/**
 * Complete hierarchical joint angles (degrees) & root pelvis offset (meters).
 * OpenGL right-handed convention (+Y up, +Z forward):
 * - hipPitchDeg < 0 lifts thigh FORWARD (+Z); kneePitchDeg > 0 bends shin BACKWARD (-Z)
 * - shoulderPitchDeg < 0 raises arm FORWARD (+Z); elbowPitchDeg < 0 bends forearm FORWARD (+Z)
 * - spinePitchDeg > 0 leans torso FORWARD (+Z); headPitchDeg > 0 lowers chin, < 0 lifts head
 */
data class NpcPose(
    val pelvisDropY: Float = 0f,
    val pelvisPitchDeg: Float = 0f,
    val pelvisYawDeg: Float = 0f,
    val pelvisRollDeg: Float = 0f,
    val spinePitchDeg: Float = 0f,
    val spineYawDeg: Float = 0f,
    val spineRollDeg: Float = 0f,
    val headPitchDeg: Float = 0f,
    val headYawDeg: Float = 0f,
    val headRollDeg: Float = 0f,
    val leftShoulderPitchDeg: Float = 0f,
    val leftShoulderRollDeg: Float = 0f,
    val leftElbowPitchDeg: Float = -14f,
    val rightShoulderPitchDeg: Float = 0f,
    val rightShoulderRollDeg: Float = 0f,
    val rightElbowPitchDeg: Float = -14f,
    val leftHipPitchDeg: Float = 0f,
    val leftHipRollDeg: Float = 0f,
    val leftKneePitchDeg: Float = 4f,
    val leftAnklePitchDeg: Float = -4f,
    val rightHipPitchDeg: Float = 0f,
    val rightHipRollDeg: Float = 0f,
    val rightKneePitchDeg: Float = 4f,
    val rightAnklePitchDeg: Float = -4f,
)

object NpcPoseAnimator {
    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun lerpPose(a: NpcPose, b: NpcPose, rawT: Float): NpcPose {
        val t = rawT.coerceIn(0f, 1f)
        return NpcPose(
            pelvisDropY = lerp(a.pelvisDropY, b.pelvisDropY, t),
            pelvisPitchDeg = lerp(a.pelvisPitchDeg, b.pelvisPitchDeg, t),
            pelvisYawDeg = lerp(a.pelvisYawDeg, b.pelvisYawDeg, t),
            pelvisRollDeg = lerp(a.pelvisRollDeg, b.pelvisRollDeg, t),
            spinePitchDeg = lerp(a.spinePitchDeg, b.spinePitchDeg, t),
            spineYawDeg = lerp(a.spineYawDeg, b.spineYawDeg, t),
            spineRollDeg = lerp(a.spineRollDeg, b.spineRollDeg, t),
            headPitchDeg = lerp(a.headPitchDeg, b.headPitchDeg, t),
            headYawDeg = lerp(a.headYawDeg, b.headYawDeg, t),
            headRollDeg = lerp(a.headRollDeg, b.headRollDeg, t),
            leftShoulderPitchDeg = lerp(a.leftShoulderPitchDeg, b.leftShoulderPitchDeg, t),
            leftShoulderRollDeg = lerp(a.leftShoulderRollDeg, b.leftShoulderRollDeg, t),
            leftElbowPitchDeg = lerp(a.leftElbowPitchDeg, b.leftElbowPitchDeg, t),
            rightShoulderPitchDeg = lerp(a.rightShoulderPitchDeg, b.rightShoulderPitchDeg, t),
            rightShoulderRollDeg = lerp(a.rightShoulderRollDeg, b.rightShoulderRollDeg, t),
            rightElbowPitchDeg = lerp(a.rightElbowPitchDeg, b.rightElbowPitchDeg, t),
            leftHipPitchDeg = lerp(a.leftHipPitchDeg, b.leftHipPitchDeg, t),
            leftHipRollDeg = lerp(a.leftHipRollDeg, b.leftHipRollDeg, t),
            leftKneePitchDeg = lerp(a.leftKneePitchDeg, b.leftKneePitchDeg, t),
            leftAnklePitchDeg = lerp(a.leftAnklePitchDeg, b.leftAnklePitchDeg, t),
            rightHipPitchDeg = lerp(a.rightHipPitchDeg, b.rightHipPitchDeg, t),
            rightHipRollDeg = lerp(a.rightHipRollDeg, b.rightHipRollDeg, t),
            rightKneePitchDeg = lerp(a.rightKneePitchDeg, b.rightKneePitchDeg, t),
            rightAnklePitchDeg = lerp(a.rightAnklePitchDeg, b.rightAnklePitchDeg, t),
        )
    }

    fun evalPose(
        posture: NpcPosture,
        timeSec: Float,
        walkPhase: Float,
        moveNorm: Float,
        propKind: NpcPropKind,
        phaseSeed: Float = 0f,
        getUpProgress: Float = 1f,
    ): NpcPose {
        val breath = sin(timeSec * 1.9f + phaseSeed)
        val slow = sin(timeSec * 0.85f + phaseSeed * 1.7f)
        val sway = cos(timeSec * 0.65f + phaseSeed * 2.1f)

        // Subtle prop arm carry so elbows bend naturally around tools, trays, lanterns & books
        val propShoulderOffset = when (propKind) {
            NpcPropKind.TRAY -> -26f
            NpcPropKind.BOOK -> -28f
            NpcPropKind.LANTERN -> -24f
            NpcPropKind.HAMMER -> -16f
            NpcPropKind.SPEAR, NpcPropKind.STAFF -> -14f
            NpcPropKind.POUCH -> -10f
            NpcPropKind.NONE -> 0f
        }
        val propElbowOffset = when (propKind) {
            NpcPropKind.TRAY -> -62f
            NpcPropKind.BOOK -> -58f
            NpcPropKind.LANTERN -> -48f
            NpcPropKind.HAMMER -> -34f
            NpcPropKind.SPEAR, NpcPropKind.STAFF -> -40f
            NpcPropKind.POUCH -> -22f
            NpcPropKind.NONE -> 0f
        }

        val base = when (posture) {
            NpcPosture.STAND -> NpcPose(
                pelvisDropY = breath * 0.008f - 0.01f,
                pelvisRollDeg = sway * 1.4f,
                spinePitchDeg = 2.0f + breath * 1.6f,
                spineYawDeg = slow * 2.2f,
                spineRollDeg = -sway * 1.1f,
                headPitchDeg = -breath * 1.4f + sin(timeSec * 0.55f + phaseSeed) * 3.0f,
                headYawDeg = sin(timeSec * 0.42f + phaseSeed * 1.3f) * 6.5f,
                headRollDeg = sway * 2.0f,
                leftShoulderPitchDeg = -4f + breath * 2.2f,
                leftShoulderRollDeg = -5f,
                leftElbowPitchDeg = -18f - breath * 3.0f,
                rightShoulderPitchDeg = propShoulderOffset - 4f - breath * 2.0f,
                rightShoulderRollDeg = 5f,
                rightElbowPitchDeg = (propElbowOffset.takeIf { propKind != NpcPropKind.NONE } ?: -18f) - breath * 2.5f,
                leftHipPitchDeg = -4f,
                leftKneePitchDeg = 7f,
                leftAnklePitchDeg = -3f,
                rightHipPitchDeg = 2f,
                rightKneePitchDeg = 5f,
                rightAnklePitchDeg = -7f,
            )

            NpcPosture.WALK -> {
                val m = moveNorm.coerceIn(0f, 1f)
                val s = sin(walkPhase)
                val c = cos(walkPhase)
                val lHip = -s * 28f * m
                val rHip = s * 28f * m
                // Knees flex sharply as legs swing forward/lift and soften cleanly on stance
                val lKnee = (10f + (if (c > 0f) c * 36f else (-c) * 14f)) * m + 4f * (1f - m)
                val rKnee = (10f + (if (c < 0f) (-c) * 36f else c * 14f)) * m + 4f * (1f - m)
                val lAnkle = (-lHip - lKnee) * 0.42f + (if (s < 0f) 10f * (-s) * m else -5f * s * m)
                val rAnkle = (-rHip - rKnee) * 0.42f + (if (s > 0f) 10f * s * m else -5f * (-s) * m)
                val bob = abs(s) * 0.045f * m
                val holdArm = propKind != NpcPropKind.NONE
                NpcPose(
                    pelvisDropY = bob - 0.015f * m,
                    pelvisYawDeg = s * 5.5f * m,
                    pelvisRollDeg = -s * 2.5f * m,
                    spinePitchDeg = 4.5f * m + breath * 1.2f,
                    spineYawDeg = -s * 7.0f * m,
                    spineRollDeg = s * 1.8f * m,
                    headPitchDeg = -3.0f * m + sin(walkPhase * 2f) * 1.5f * m,
                    headYawDeg = s * 2.0f * m,
                    leftShoulderPitchDeg = s * 24f * m - 2f,
                    leftShoulderRollDeg = -5f,
                    leftElbowPitchDeg = -(20f + (if (s < 0f) (-s) * 28f else s * 8f) * m),
                    rightShoulderPitchDeg = if (holdArm) propShoulderOffset + s * 6f * m else (-s * 24f * m - 2f),
                    rightShoulderRollDeg = 5f,
                    rightElbowPitchDeg = if (holdArm) propElbowOffset - abs(s) * 5f * m else -(20f + (if (s > 0f) s * 28f else (-s) * 8f) * m),
                    leftHipPitchDeg = lHip,
                    leftKneePitchDeg = lKnee,
                    leftAnklePitchDeg = lAnkle,
                    rightHipPitchDeg = rHip,
                    rightKneePitchDeg = rKnee,
                    rightAnklePitchDeg = rAnkle,
                )
            }

            NpcPosture.TALK -> {
                val g1 = sin(timeSec * 3.1f + phaseSeed)
                val g2 = sin(timeSec * 2.3f + phaseSeed * 1.4f + 0.9f)
                val nod = sin(timeSec * 2.7f + phaseSeed * 0.7f)
                val holdArm = propKind != NpcPropKind.NONE
                NpcPose(
                    pelvisDropY = -0.015f + breath * 0.008f,
                    pelvisRollDeg = sway * 2.0f,
                    spinePitchDeg = 5.5f + nod * 2.5f,
                    spineYawDeg = g2 * 5.0f,
                    spineRollDeg = -sway * 1.8f,
                    headPitchDeg = 2.0f + nod * 5.5f,
                    headYawDeg = g2 * 4.0f,
                    headRollDeg = g1 * 3.5f,
                    leftShoulderPitchDeg = -28f - g1 * 18f,
                    leftShoulderRollDeg = -8f - abs(g2) * 5f,
                    leftElbowPitchDeg = -58f - g2 * 22f,
                    rightShoulderPitchDeg = if (holdArm) propShoulderOffset - g2 * 10f else -24f + g1 * 14f,
                    rightShoulderRollDeg = 8f,
                    rightElbowPitchDeg = if (holdArm) propElbowOffset - abs(g1) * 10f else -52f + g1 * 18f,
                    leftHipPitchDeg = -6f,
                    leftKneePitchDeg = 10f,
                    leftAnklePitchDeg = -4f,
                    rightHipPitchDeg = 3f,
                    rightKneePitchDeg = 6f,
                    rightAnklePitchDeg = -9f,
                )
            }

            NpcPosture.SIT -> NpcPose(
                // Drops pelvis cleanly to 0.42f (matching TAVERN_STOOL_TOP_Y) with shins vertical and soles resting on y = 0.0f!
                pelvisDropY = -0.36f,
                pelvisPitchDeg = -4f,
                spinePitchDeg = 6f + breath * 1.8f,
                spineYawDeg = slow * 2.0f,
                headPitchDeg = -breath * 1.5f + sin(timeSec * 0.6f + phaseSeed) * 2.5f,
                headYawDeg = sin(timeSec * 0.45f + phaseSeed) * 5f,
                headRollDeg = sway * 1.8f,
                leftShoulderPitchDeg = -24f + breath * 2f,
                leftShoulderRollDeg = -6f,
                leftElbowPitchDeg = -56f,
                rightShoulderPitchDeg = if (propKind != NpcPropKind.NONE) propShoulderOffset else -24f - breath * 2f,
                rightShoulderRollDeg = 6f,
                rightElbowPitchDeg = if (propKind != NpcPropKind.NONE) propElbowOffset else -56f,
                leftHipPitchDeg = -86f,
                leftHipRollDeg = -4f,
                leftKneePitchDeg = 86f,
                leftAnklePitchDeg = 0f,
                rightHipPitchDeg = -86f,
                rightHipRollDeg = 4f,
                rightKneePitchDeg = 86f,
                rightAnklePitchDeg = 0f,
            )

            NpcPosture.LIE_DOWN -> NpcPose(
                pelvisDropY = -0.62f,
                pelvisPitchDeg = -90f,
                spinePitchDeg = 6f + breath * 1.5f,
                headPitchDeg = 14f + breath * 2.0f,
                headYawDeg = slow * 7.0f,
                leftShoulderPitchDeg = -18f,
                leftShoulderRollDeg = -14f,
                leftElbowPitchDeg = -32f,
                rightShoulderPitchDeg = -10f,
                rightShoulderRollDeg = 16f,
                rightElbowPitchDeg = -24f,
                leftHipPitchDeg = -14f,
                leftKneePitchDeg = 28f,
                leftAnklePitchDeg = -10f,
                rightHipPitchDeg = -6f,
                rightKneePitchDeg = 14f,
                rightAnklePitchDeg = -6f,
            )

            NpcPosture.GET_UP -> {
                val p = getUpProgress.coerceIn(0f, 1f)
                val lie = evalPose(NpcPosture.LIE_DOWN, timeSec, 0f, 0f, NpcPropKind.NONE, phaseSeed)
                val crouchSupport = NpcPose(
                    pelvisDropY = -0.30f,
                    pelvisPitchDeg = 14f,
                    spinePitchDeg = 28f,
                    headPitchDeg = -18f,
                    leftShoulderPitchDeg = -52f,
                    leftShoulderRollDeg = -10f,
                    leftElbowPitchDeg = -38f,
                    rightShoulderPitchDeg = -34f,
                    rightShoulderRollDeg = 12f,
                    rightElbowPitchDeg = -62f,
                    leftHipPitchDeg = -74f,
                    leftKneePitchDeg = 96f,
                    leftAnklePitchDeg = -22f,
                    rightHipPitchDeg = -46f,
                    rightKneePitchDeg = 78f,
                    rightAnklePitchDeg = -28f,
                )
                val stand = evalPose(NpcPosture.STAND, timeSec, 0f, 0f, propKind, phaseSeed)
                if (p < 0.5f) lerpPose(lie, crouchSupport, p * 2f) else lerpPose(crouchSupport, stand, (p - 0.5f) * 2f)
            }

            NpcPosture.LEAN_REST -> NpcPose(
                pelvisDropY = -0.025f + breath * 0.008f,
                pelvisRollDeg = 4.0f,
                spinePitchDeg = 4.5f + breath * 1.4f,
                spineRollDeg = -3.8f,
                spineYawDeg = slow * 3.0f,
                headPitchDeg = 3.0f + sin(timeSec * 0.55f + phaseSeed) * 3.5f,
                headYawDeg = sin(timeSec * 0.42f + phaseSeed) * 8.0f,
                headRollDeg = 3.5f + sway * 1.8f,
                leftShoulderPitchDeg = -32f,
                leftShoulderRollDeg = -4f,
                leftElbowPitchDeg = -68f - breath * 2.5f,
                rightShoulderPitchDeg = if (propKind != NpcPropKind.NONE) propShoulderOffset - 6f else -28f,
                rightShoulderRollDeg = 6f,
                rightElbowPitchDeg = if (propKind != NpcPropKind.NONE) propElbowOffset else -64f,
                leftHipPitchDeg = -11f,
                leftHipRollDeg = -3f,
                leftKneePitchDeg = 20f,
                leftAnklePitchDeg = -9f,
                rightHipPitchDeg = 2f,
                rightHipRollDeg = 2f,
                rightKneePitchDeg = 4f,
                rightAnklePitchDeg = -6f,
            )
        }

        return base
    }

    data class NaturalLookAngles(
        val spineYawDeg: Float,
        val headYawDeg: Float,
    )

    /**
     * Anatomically constrained human neck + upper-spine look tracking.
     * - Front/side (|relDeg| <= 95°): splits turn comfortably between upper spine (±20° seated / ±12° standing)
     *   and neck (±48° max), so NPCs look directly at the player without owl-like neck twisting.
     * - Behind the back (|relDeg| > 95°): eases smoothly back toward 0° (relaxed forward posture) so an NPC
     *   never twists their neck backwards or snaps 100° across when the player walks behind them.
     */
    fun computeNaturalLookAngles(rawRelYawDeg: Float, isSeated: Boolean): NaturalLookAngles {
        val absRel = abs(rawRelYawDeg)
        val maxSpine = if (isSeated) 20f else 12f
        val maxHead = 46f
        val falloff = when {
            absRel <= 95f -> 1f
            absRel >= 145f -> 0f
            else -> (145f - absRel) / 50f
        }
        val rawSpine = (rawRelYawDeg * if (isSeated) 0.30f else 0.22f).coerceIn(-maxSpine, maxSpine)
        val rawHead = (rawRelYawDeg - rawSpine).coerceIn(-maxHead, maxHead)
        return NaturalLookAngles(
            spineYawDeg = rawSpine * falloff,
            headYawDeg = rawHead * falloff,
        )
    }
}

/**
 * Fully articulated multi-channel low-poly NPC skeleton (zero whole cubes!).
 * Hierarchy & exact grounded bone lengths (standing soles strictly at y = 0.0f):
 * - Pelvis root: HIP_Y (0.78f)
 *   - Spine/waist: +SPINE_OFFSET_Y (0.08f -> world 0.86f)
 *     - Neck/head: +NECK_Y_FROM_SPINE (0.52f -> world 1.38f)
 *     - Shoulder: ±shoulderX, +SHOULDER_Y_FROM_SPINE (0.42f -> world 1.28f)
 *       - Upper arm: UPPER_ARM_LEN (0.25f) -> Elbow pivot at (0, -0.25f, 0)
 *         - Forearm: FOREARM_LEN (0.23f) -> Wrist/hand pivot at (0, -0.23f, 0) -> props at (0, 0, 0)!
 *   - Hip: ±hipX, 0
 *     - Thigh: THIGH_LEN (0.39f) -> Knee pivot at (0, -0.39f, 0)
 *       - Shin: SHIN_LEN (0.32f) -> Ankle pivot at (0, -0.32f, 0)
 *         - Foot: FOOT_HEIGHT (0.07f) -> sole strictly at -0.07f (0.78 - 0.39 - 0.32 - 0.07 = 0.0f!)
 */
class NpcMeshes(
    val headSkin: GpuMesh,
    val headFace: GpuMesh,
    val maleHand: GpuMesh,
    val femaleHand: GpuMesh,
    val upperArmMale: GpuMesh,
    val forearmMale: GpuMesh,
    val upperArmFemale: GpuMesh,
    val forearmFemale: GpuMesh,
    val upperArmArmored: GpuMesh,
    val forearmArmored: GpuMesh,
    val thighMale: GpuMesh,
    val shinMale: GpuMesh,
    val footMale: GpuMesh,
    val thighFemale: GpuMesh,
    val shinFemale: GpuMesh,
    val footFemale: GpuMesh,
    val thighGuard: GpuMesh,
    val shinGuard: GpuMesh,
    val footGuard: GpuMesh,
    val torsos: Map<NpcBodyStyle, GpuMesh>,
    val hairs: Map<NpcHairStyle, GpuMesh>,
    val beardShort: GpuMesh,
    val beardLong: GpuMesh,
    val helmSteel: GpuMesh,
    val props: Map<NpcPropKind, GpuMesh>,
) {
    fun release() {
        headSkin.release()
        headFace.release()
        maleHand.release()
        femaleHand.release()
        upperArmMale.release()
        forearmMale.release()
        upperArmFemale.release()
        forearmFemale.release()
        upperArmArmored.release()
        forearmArmored.release()
        thighMale.release()
        shinMale.release()
        footMale.release()
        thighFemale.release()
        shinFemale.release()
        footFemale.release()
        thighGuard.release()
        shinGuard.release()
        footGuard.release()
        torsos.values.forEach { it.release() }
        hairs.values.forEach { it.release() }
        beardShort.release()
        beardLong.release()
        helmSteel.release()
        props.values.forEach { it.release() }
    }
}

/**
 * Articulated Mysterious Hooded Old Man rig with separate elbow joints on both arms
 * so he can bend elbows while holding his lantern staff, nod, turn his neck & gesture.
 */
class OldManMeshes(
    val body: GpuMesh,
    val head: GpuMesh,
    val leftUpperArm: GpuMesh,
    val leftForearm: GpuMesh,
    val rightUpperArm: GpuMesh,
    val rightForearmWithStaff: GpuMesh,
) {
    fun release() {
        body.release()
        head.release()
        leftUpperArm.release()
        leftForearm.release()
        rightUpperArm.release()
        rightForearmWithStaff.release()
    }
}

object NpcBuilder {
    const val HIP_Y = 0.78f
    const val SPINE_OFFSET_Y = 0.08f
    const val SHOULDER_Y_FROM_SPINE = 0.42f
    const val NECK_Y_FROM_SPINE = 0.52f
    const val UPPER_ARM_LEN = 0.25f
    const val FOREARM_LEN = 0.23f
    const val THIGH_LEN = 0.39f
    const val SHIN_LEN = 0.32f
    const val FOOT_HEIGHT = 0.07f

    fun shoulderXFor(style: NpcBodyStyle): Float = when (style) {
        NpcBodyStyle.BLACKSMITH -> 0.28f
        NpcBodyStyle.GUARD_ARMOR -> 0.27f
        NpcBodyStyle.WOMAN_DRESS, NpcBodyStyle.WOMAN_TUNIC -> 0.19f
        NpcBodyStyle.ELDER_ROBE, NpcBodyStyle.SCHOLAR_COAT -> 0.23f
        else -> 0.24f
    }

    fun hipXFor(gender: NpcGender): Float = if (gender == NpcGender.FEMALE) 0.095f else 0.115f

    private val white = Rgb.fromHex(0xFFFFFF)
    private val shadeSoft = Rgb.fromHex(0xDCDCDC)
    private val shadeDeep = Rgb.fromHex(0xB8B8B8)
    private val leatherDark = Rgb.fromHex(0x462D1D)
    private val leatherMid = Rgb.fromHex(0x6C482E)
    private val bootDark = Rgb.fromHex(0x2F1F16)
    private val pantsCol = Rgb.fromHex(0x3E434C)
    private val pantsDark = Rgb.fromHex(0x2D3138)
    private val steelMid = Rgb.fromHex(0x7B8794)
    private val steelLight = Rgb.fromHex(0xB6C2CF)
    private val steelDark = Rgb.fromHex(0x3B444E)
    private val goldTrim = Rgb.fromHex(0xDFB15B)
    private val crimson = Rgb.fromHex(0xA62E2E)
    private val woodMid = Rgb.fromHex(0x6E492B)
    private val parchment = Rgb.fromHex(0xE8DEC2)
    private val eyeWhite = Rgb.fromHex(0xF6F6F6)
    private val pupilDark = Rgb.fromHex(0x161214)
    private val mouthTone = Rgb.fromHex(0x7E4642)
    private val lanternGlow = Rgb.fromHex(0xFFD166)

    fun buildAll(): NpcMeshes = NpcMeshes(
        headSkin = buildHeadSkin(),
        headFace = buildHeadFace(),
        maleHand = buildHand(0.062f),
        femaleHand = buildHand(0.050f),
        upperArmMale = buildUpperArm(0.092f, 0.080f, armored = false),
        forearmMale = buildForearm(0.080f, 0.070f, armored = false),
        upperArmFemale = buildUpperArm(0.072f, 0.062f, armored = false),
        forearmFemale = buildForearm(0.062f, 0.054f, armored = false),
        upperArmArmored = buildUpperArm(0.098f, 0.086f, armored = true),
        forearmArmored = buildForearm(0.086f, 0.074f, armored = true),
        thighMale = buildThigh(0.110f, 0.094f, armored = false),
        shinMale = buildShin(0.094f, 0.082f, leatherDark, bootRatio = 0.45f, armored = false),
        footMale = buildFoot(0.084f, leatherDark),
        thighFemale = buildThigh(0.090f, 0.076f, armored = false),
        shinFemale = buildShin(0.076f, 0.064f, leatherMid, bootRatio = 0.65f, armored = false),
        footFemale = buildFoot(0.068f, leatherMid),
        thighGuard = buildThigh(0.114f, 0.100f, armored = true),
        shinGuard = buildShin(0.100f, 0.088f, steelMid, bootRatio = 0.85f, armored = true),
        footGuard = buildFoot(0.088f, steelDark),
        torsos = mapOf(
            NpcBodyStyle.BLACKSMITH to buildBlacksmithTorso(),
            NpcBodyStyle.WOMAN_DRESS to buildWomanDressTorso(),
            NpcBodyStyle.WOMAN_TUNIC to buildWomanTunicTorso(),
            NpcBodyStyle.GUARD_ARMOR to buildGuardArmorTorso(),
            NpcBodyStyle.ELDER_ROBE to buildElderRobeTorso(),
            NpcBodyStyle.SCHOLAR_COAT to buildScholarCoatTorso(),
            NpcBodyStyle.SCOUT_CLOAK to buildScoutCloakTorso(),
            NpcBodyStyle.MERCHANT_VEST to buildMerchantVestTorso(),
        ),
        hairs = mapOf(
            NpcHairStyle.SHORT_CROP to buildShortCropHair(),
            NpcHairStyle.BALD_CROWN_BEARD to buildBaldCrownHair(),
            NpcHairStyle.AFRO_PUFF to buildAfroHair(),
            NpcHairStyle.LONG_WAVY to buildLongWavyHair(),
            NpcHairStyle.PONYTAIL to buildPonytailHair(),
            NpcHairStyle.BUN_ELEGANT to buildBunHair(),
            NpcHairStyle.BRAID to buildBraidHair(),
            NpcHairStyle.GUARD_HELM to buildHairUnderCap(),
            NpcHairStyle.SCHOLAR_HAT to buildScholarHat(),
            NpcHairStyle.ELDER_LONG_BEARD to buildElderHair(),
            NpcHairStyle.SCOUT_HOOD to buildScoutHood(),
        ),
        beardShort = buildBeardShort(),
        beardLong = buildBeardLong(),
        helmSteel = buildGuardHelmSteel(),
        props = mapOf(
            NpcPropKind.NONE to buildEmptyProp(),
            NpcPropKind.HAMMER to buildHammerProp(),
            NpcPropKind.SPEAR to buildSpearProp(),
            NpcPropKind.STAFF to buildStaffProp(),
            NpcPropKind.BOOK to buildBookProp(),
            NpcPropKind.TRAY to buildTrayProp(),
            NpcPropKind.LANTERN to buildLanternProp(),
            NpcPropKind.POUCH to buildPouchProp(),
        ),
    )

    // ─── Head (skin-only + separate un-tinted facial features!) ──────────────

    private fun buildHeadSkin(): GpuMesh {
        val b = LowPolyBuilder()
        // Neck plunges slightly into torso collar (-0.06f) so turning/tilting head never leaves a gap
        b.addLathe(
            rings = listOf(
                LatheRing(-0.06f, 0.090f, 0.086f, shadeSoft),
                LatheRing(0.06f, 0.076f, 0.074f, white),
            ),
            sides = 7,
        )
        b.addLathe(
            rings = listOf(
                LatheRing(0.06f, 0.115f, 0.110f, shadeSoft),
                LatheRing(0.14f, 0.165f, 0.168f, white),
                LatheRing(0.24f, 0.180f, 0.182f, white),
                LatheRing(0.35f, 0.168f, 0.172f, white),
                LatheRing(0.42f, 0.095f, 0.098f, shadeSoft),
            ),
            sides = 10, seed = 7,
        )
        b.addBeveledPlate(Vec3(0f, 0.21f, 0.176f), 0.036f, 0.022f, 0.042f, 0.024f, 0.064f, 0.010f, shadeSoft)
        for (sx in listOf(-0.178f, 0.178f)) {
            b.addDisplacedIcosphere(Vec3(sx, 0.23f, -0.01f), 0.030f, 0.046f, 0.028f, 0, shadeSoft, white, 0.04f, seed = if (sx < 0) 3 else 5)
        }
        return b.buildGpuMesh()
    }

    private fun buildHeadFace(): GpuMesh {
        val b = LowPolyBuilder()
        for (sx in listOf(-0.064f, 0.064f)) {
            b.addBeveledPlate(Vec3(sx, 0.245f, 0.168f), 0.050f, 0.044f, 0.016f, 0.012f, 0.030f, 0.004f, eyeWhite)
            b.addBeveledPlate(Vec3(sx, 0.245f, 0.178f), 0.026f, 0.024f, 0.012f, 0.010f, 0.026f, 0.003f, pupilDark)
            b.addBeveledPlate(Vec3(sx, 0.286f, 0.172f), 0.056f, 0.050f, 0.014f, 0.010f, 0.014f, 0.003f, Rgb.fromHex(0x2B201B))
        }
        b.addBeveledPlate(Vec3(0f, 0.158f, 0.164f), 0.062f, 0.052f, 0.012f, 0.008f, 0.014f, 0.003f, mouthTone)
        return b.buildGpuMesh()
    }

    // ─── Articulated Arms: upperArm -> elbow -> forearm -> wrist/hand -> prop ─

    private fun buildUpperArm(topR: Float, elbowR: Float, armored: Boolean): GpuMesh {
        val b = LowPolyBuilder()
        val colA = if (armored) steelMid else white
        val colB = if (armored) steelDark else shadeSoft
        // Rounded shoulder joint cap prevents seam gaps during wide swings
        b.addDisplacedIcosphere(Vec3(0f, -0.01f, 0f), topR * 1.15f, topR * 1.05f, topR * 1.10f, 0, colA, colB, 0.04f, seed = 19)
        b.addLathe(
            rings = listOf(
                LatheRing(0.0f, topR, topR * 0.96f, colA),
                LatheRing(-UPPER_ARM_LEN * 0.55f, (topR + elbowR) * 0.52f, (topR + elbowR) * 0.50f, colA),
                LatheRing(-UPPER_ARM_LEN, elbowR, elbowR * 0.98f, colB),
            ),
            sides = 7,
        )
        // Spherical elbow cap right at the bend pivot (-UPPER_ARM_LEN)
        b.addDisplacedIcosphere(Vec3(0f, -UPPER_ARM_LEN, 0f), elbowR * 1.02f, elbowR * 0.98f, elbowR * 1.02f, 0, colB, if (armored) steelLight else colA, 0.04f, seed = 23)
        return b.buildGpuMesh()
    }

    private fun buildForearm(elbowR: Float, cuffR: Float, armored: Boolean): GpuMesh {
        val b = LowPolyBuilder()
        val colA = if (armored) steelMid else white
        val colB = if (armored) steelDark else shadeSoft
        b.addLathe(
            rings = listOf(
                LatheRing(0.02f, elbowR * 0.96f, elbowR * 0.94f, colA),
                LatheRing(-FOREARM_LEN * 0.55f, (elbowR + cuffR) * 0.50f, (elbowR + cuffR) * 0.48f, colA),
                LatheRing(-FOREARM_LEN + 0.03f, cuffR, cuffR * 0.98f, colB),
                LatheRing(-FOREARM_LEN, cuffR * 1.14f, cuffR * 1.10f, if (armored) goldTrim else shadeDeep),
            ),
            sides = 7,
        )
        return b.buildGpuMesh()
    }

    private fun buildHand(radius: Float): GpuMesh {
        val b = LowPolyBuilder()
        // Anchored directly at the wrist joint (0, 0, 0) extending downward slightly + sculpted thumb
        b.addDisplacedIcosphere(Vec3(0f, -radius * 0.35f, 0.01f), radius, radius * 1.12f, radius * 0.90f, 0, white, white, 0.05f, seed = 17)
        b.addDisplacedIcosphere(Vec3(radius * 0.65f, -radius * 0.15f, 0.03f), radius * 0.42f, radius * 0.48f, radius * 0.38f, 0, white, shadeSoft, 0.04f, seed = 21)
        return b.buildGpuMesh()
    }

    // ─── Articulated Legs: thigh -> knee -> shin -> ankle -> foot (sole = -0.07f) ─

    private fun buildThigh(topR: Float, kneeR: Float, armored: Boolean): GpuMesh {
        val b = LowPolyBuilder()
        val colA = if (armored) steelDark else pantsCol
        val colB = if (armored) steelMid else pantsDark
        // Rounded hip joint ball so sitting/walking never leaves a gap under the waist
        b.addDisplacedIcosphere(Vec3(0f, 0f, 0f), topR * 1.04f, topR * 0.98f, topR * 1.02f, 0, colA, colB, 0.04f, seed = 29)
        b.addLathe(
            rings = listOf(
                LatheRing(0.02f, topR, topR * 0.98f, colA),
                LatheRing(-THIGH_LEN * 0.5f, (topR + kneeR) * 0.52f, (topR + kneeR) * 0.50f, colA),
                LatheRing(-THIGH_LEN, kneeR, kneeR * 0.98f, colB),
            ),
            sides = 7,
        )
        // Joint cap at knee pivot (-THIGH_LEN) so 90° sitting bends stay watertight
        b.addDisplacedIcosphere(Vec3(0f, -THIGH_LEN, 0.012f), kneeR * 1.06f, kneeR * 1.02f, kneeR * 1.06f, 0, if (armored) steelLight else colB, colA, 0.04f, seed = 31)
        return b.buildGpuMesh()
    }

    private fun buildShin(kneeR: Float, ankleR: Float, bootCol: Rgb, bootRatio: Float, armored: Boolean): GpuMesh {
        val b = LowPolyBuilder()
        val topCloth = if (armored) steelMid else pantsDark
        val bootStartY = -SHIN_LEN * (1f - bootRatio)
        b.addLathe(
            rings = listOf(
                LatheRing(0.02f, kneeR * 0.96f, kneeR * 0.95f, topCloth),
                LatheRing(bootStartY + 0.01f, (kneeR + ankleR) * 0.50f, (kneeR + ankleR) * 0.49f, topCloth),
                LatheRing(bootStartY - 0.01f, ankleR * 1.12f, ankleR * 1.08f, bootCol),
                LatheRing(-SHIN_LEN, ankleR * 1.02f, ankleR * 1.04f, bootDark),
            ),
            sides = 7,
        )
        // Ankle ball joint so ankle pitch stays smooth
        b.addDisplacedIcosphere(Vec3(0f, -SHIN_LEN, 0f), ankleR * 0.98f, ankleR * 0.94f, ankleR * 1.00f, 0, bootCol, bootDark, 0.03f, seed = 33)
        return b.buildGpuMesh()
    }

    private fun buildFoot(widthBase: Float, bootCol: Rgb): GpuMesh {
        val b = LowPolyBuilder()
        // Ankle pivot at y = 0.0f, bottom sole strictly at y = -FOOT_HEIGHT (-0.07f)
        b.addBeveledPlate(
            center = Vec3(0f, -FOOT_HEIGHT * 0.5f, 0.068f),
            widthBottom = widthBase * 1.92f,
            widthTop = widthBase * 1.72f,
            depthBottom = 0.21f,
            depthTop = 0.16f,
            height = FOOT_HEIGHT,
            bevel = 0.016f,
            color = bootCol,
        )
        // Slight heel block at rear grounded cleanly at -FOOT_HEIGHT
        b.addBeveledPlate(
            center = Vec3(0f, -FOOT_HEIGHT * 0.55f, -0.025f),
            widthBottom = widthBase * 1.55f,
            widthTop = widthBase * 1.45f,
            depthBottom = 0.10f,
            depthTop = 0.09f,
            height = FOOT_HEIGHT * 0.9f,
            bevel = 0.012f,
            color = bootDark,
        )
        return b.buildGpuMesh()
    }

    // ─── Diverse Body/Clothing Torsos (origin = HIP_Y 0.78f, top = +0.60f!) ─

    private fun buildBlacksmithTorso(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(-0.08f, 0.27f, 0.22f, shadeDeep),
                LatheRing(0.10f, 0.25f, 0.19f, white),
                LatheRing(0.46f, 0.31f, 0.21f, white),
                LatheRing(0.59f, 0.14f, 0.13f, shadeSoft),
            ),
            sides = 8, seed = 11,
        )
        b.addBeveledPlate(Vec3(0f, -0.02f, 0.20f), 0.34f, 0.28f, 0.05f, 0.04f, 0.62f, 0.015f, leatherMid)
        b.addBeveledPlate(Vec3(0f, 0.04f, 0.22f), 0.16f, 0.14f, 0.06f, 0.05f, 0.10f, 0.015f, goldTrim)
        b.addBeveledPlate(Vec3(0f, 0.04f, 0f), 0.56f, 0.54f, 0.44f, 0.42f, 0.09f, 0.02f, leatherDark)
        b.addDisplacedIcosphere(Vec3(-0.27f, 0.50f, 0f), 0.14f, 0.10f, 0.14f, 0, steelMid, steelLight, 0.06f, seed = 17)
        return b.buildGpuMesh()
    }

    private fun buildWomanDressTorso(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(-0.70f, 0.40f, 0.38f, goldTrim),
                LatheRing(-0.62f, 0.38f, 0.36f, shadeDeep),
                LatheRing(-0.34f, 0.30f, 0.28f, shadeSoft),
                LatheRing(0.02f, 0.18f, 0.14f, white),
                LatheRing(0.28f, 0.21f, 0.165f, white),
                LatheRing(0.49f, 0.20f, 0.14f, white),
                LatheRing(0.59f, 0.10f, 0.095f, shadeSoft),
            ),
            sides = 10, seed = 23,
        )
        b.addBeveledPlate(Vec3(0f, 0.02f, 0f), 0.40f, 0.38f, 0.32f, 0.30f, 0.08f, 0.015f, goldTrim)
        b.addBeveledPlate(Vec3(0f, -0.26f, 0.28f), 0.24f, 0.18f, 0.03f, 0.03f, 0.52f, 0.01f, parchment)
        return b.buildGpuMesh()
    }

    private fun buildWomanTunicTorso(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(-0.30f, 0.32f, 0.28f, shadeDeep),
                LatheRing(-0.08f, 0.24f, 0.20f, shadeSoft),
                LatheRing(0.06f, 0.17f, 0.135f, white),
                LatheRing(0.30f, 0.205f, 0.165f, white),
                LatheRing(0.50f, 0.20f, 0.14f, white),
                LatheRing(0.59f, 0.10f, 0.095f, shadeSoft),
            ),
            sides = 10, seed = 29,
        )
        b.addBeveledPlate(Vec3(0f, 0.05f, 0f), 0.38f, 0.36f, 0.30f, 0.28f, 0.075f, 0.014f, leatherMid)
        b.addBeveledPlate(Vec3(0f, 0.52f, 0.04f), 0.30f, 0.26f, 0.24f, 0.20f, 0.08f, 0.02f, parchment)
        return b.buildGpuMesh()
    }

    private fun buildGuardArmorTorso(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(-0.22f, 0.27f, 0.22f, shadeDeep),
                LatheRing(0.02f, 0.22f, 0.17f, steelDark),
                LatheRing(0.46f, 0.29f, 0.21f, steelMid),
                LatheRing(0.58f, 0.14f, 0.12f, steelLight),
            ),
            sides = 8, seed = 37,
        )
        b.addBeveledPlate(Vec3(0f, -0.06f, 0.21f), 0.22f, 0.26f, 0.04f, 0.04f, 0.56f, 0.012f, white)
        b.addBeveledPlate(Vec3(0f, 0.28f, 0.23f), 0.22f, 0.20f, 0.05f, 0.04f, 0.14f, 0.014f, goldTrim)
        for (sx in listOf(-0.27f, 0.27f)) {
            b.addDisplacedIcosphere(Vec3(sx, 0.50f, 0f), 0.14f, 0.10f, 0.14f, 0, steelMid, steelLight, 0.05f, seed = 41 + sx.toInt())
        }
        b.addBeveledPlate(Vec3(0f, 0.04f, -0.22f), 0.42f, 0.52f, 0.04f, 0.04f, 0.92f, 0.012f, shadeSoft)
        return b.buildGpuMesh()
    }

    private fun buildElderRobeTorso(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(-0.72f, 0.36f, 0.34f, shadeDeep),
                LatheRing(-0.36f, 0.31f, 0.28f, shadeSoft),
                LatheRing(0.06f, 0.24f, 0.19f, white),
                LatheRing(0.46f, 0.27f, 0.20f, white),
                LatheRing(0.60f, 0.16f, 0.15f, goldTrim),
            ),
            sides = 10, seed = 47,
        )
        b.addBeveledPlate(Vec3(0f, -0.06f, 0.22f), 0.12f, 0.15f, 0.04f, 0.04f, 1.18f, 0.012f, goldTrim)
        return b.buildGpuMesh()
    }

    private fun buildScholarCoatTorso(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(-0.56f, 0.35f, 0.32f, shadeDeep),
                LatheRing(-0.18f, 0.28f, 0.24f, shadeSoft),
                LatheRing(0.06f, 0.20f, 0.16f, white),
                LatheRing(0.48f, 0.25f, 0.18f, white),
                LatheRing(0.59f, 0.13f, 0.11f, parchment),
            ),
            sides = 9, seed = 53,
        )
        b.addBeveledPlate(Vec3(0f, 0.50f, 0.02f), 0.34f, 0.30f, 0.28f, 0.24f, 0.10f, 0.025f, goldTrim)
        b.addBeveledPlate(Vec3(0.22f, -0.10f, 0.06f), 0.10f, 0.12f, 0.20f, 0.18f, 0.24f, 0.02f, leatherMid)
        return b.buildGpuMesh()
    }

    private fun buildScoutCloakTorso(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(-0.18f, 0.26f, 0.22f, leatherDark),
                LatheRing(0.06f, 0.21f, 0.16f, white),
                LatheRing(0.47f, 0.26f, 0.19f, white),
                LatheRing(0.59f, 0.13f, 0.12f, leatherMid),
            ),
            sides = 8, seed = 59,
        )
        b.addBeveledPlate(Vec3(0f, 0.04f, -0.20f), 0.44f, 0.50f, 0.045f, 0.04f, 0.88f, 0.015f, shadeSoft)
        b.addBeveledPlate(Vec3(0f, 0.04f, 0f), 0.46f, 0.44f, 0.36f, 0.34f, 0.08f, 0.016f, leatherDark)
        return b.buildGpuMesh()
    }

    private fun buildMerchantVestTorso(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(-0.14f, 0.27f, 0.23f, shadeDeep),
                LatheRing(0.06f, 0.23f, 0.18f, parchment),
                LatheRing(0.48f, 0.26f, 0.19f, white),
                LatheRing(0.59f, 0.13f, 0.11f, parchment),
            ),
            sides = 8, seed = 67,
        )
        b.addBeveledPlate(Vec3(0f, 0.04f, 0f), 0.48f, 0.46f, 0.38f, 0.36f, 0.09f, 0.016f, crimson)
        b.addBeveledPlate(Vec3(-0.20f, -0.02f, 0.16f), 0.14f, 0.12f, 0.10f, 0.09f, 0.16f, 0.02f, leatherMid)
        return b.buildGpuMesh()
    }

    // ─── Diverse Hair Styles, Beards, Helm & Hats (origin = neck pivot) ─────

    private fun buildShortCropHair(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDisplacedIcosphere(Vec3(0f, 0.34f, -0.02f), 0.192f, 0.12f, 0.195f, 1, white, shadeSoft, 0.08f, seed = 11)
        b.addDisplacedIcosphere(Vec3(0f, 0.36f, 0.12f), 0.15f, 0.06f, 0.08f, 0, shadeSoft, white, 0.09f, seed = 13)
        return b.buildGpuMesh()
    }

    private fun buildBaldCrownHair(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDisplacedIcosphere(Vec3(0f, 0.25f, -0.10f), 0.19f, 0.08f, 0.12f, 0, white, shadeSoft, 0.07f, seed = 19)
        return b.buildGpuMesh()
    }

    private fun buildAfroHair(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDisplacedIcosphere(Vec3(0f, 0.36f, -0.02f), 0.24f, 0.20f, 0.23f, 1, shadeDeep, white, 0.18f, seed = 23)
        for (i in 0..5) {
            val ang = i * (PI.toFloat() * 2f / 6f)
            b.addDisplacedIcosphere(
                Vec3(cos(ang) * 0.15f, 0.34f + (i % 2) * 0.06f, sin(ang) * 0.14f - 0.02f),
                0.11f, 0.10f, 0.11f, 0, white, shadeSoft, 0.15f, seed = 31 + i * 7,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildLongWavyHair(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDisplacedIcosphere(Vec3(0f, 0.34f, -0.02f), 0.198f, 0.13f, 0.20f, 1, white, shadeSoft, 0.08f, seed = 37)
        b.addBeveledPlate(Vec3(0f, 0.06f, -0.16f), 0.34f, 0.36f, 0.11f, 0.09f, 0.56f, 0.03f, shadeDeep)
        for (sx in listOf(-0.16f, 0.16f)) {
            b.addTubeAlongPoints(
                points = listOf(Vec3(sx, 0.30f, 0.02f), Vec3(sx * 1.15f, 0.08f, 0.04f), Vec3(sx * 1.05f, -0.12f, 0.01f)),
                radii = listOf(0.065f, 0.060f, 0.035f),
                colors = listOf(white, shadeSoft, shadeDeep),
                sides = 5,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildPonytailHair(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDisplacedIcosphere(Vec3(0f, 0.34f, -0.02f), 0.195f, 0.125f, 0.198f, 1, white, shadeSoft, 0.07f, seed = 43)
        b.addLathe(listOf(LatheRing(0.32f, 0.075f, 0.075f, goldTrim), LatheRing(0.38f, 0.07f, 0.07f, goldTrim)), 6, Vec3(0f, 0f, -0.18f))
        b.addTubeAlongPoints(
            points = listOf(Vec3(0f, 0.36f, -0.19f), Vec3(0f, 0.24f, -0.32f), Vec3(0f, -0.06f, -0.28f)),
            radii = listOf(0.062f, 0.088f, 0.032f),
            colors = listOf(white, shadeSoft, shadeDeep),
            sides = 6,
        )
        return b.buildGpuMesh()
    }

    private fun buildBunHair(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDisplacedIcosphere(Vec3(0f, 0.34f, -0.02f), 0.195f, 0.125f, 0.195f, 1, white, shadeSoft, 0.06f, seed = 51)
        b.addDisplacedIcosphere(Vec3(0f, 0.42f, -0.18f), 0.105f, 0.095f, 0.105f, 1, shadeSoft, white, 0.06f, seed = 53)
        b.addTubeAlongPoints(
            points = listOf(Vec3(-0.14f, 0.44f, -0.18f), Vec3(0.14f, 0.41f, -0.18f)),
            radii = listOf(0.016f, 0.016f),
            colors = listOf(goldTrim, goldTrim),
            sides = 4,
        )
        return b.buildGpuMesh()
    }

    private fun buildBraidHair(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDisplacedIcosphere(Vec3(0f, 0.34f, -0.02f), 0.196f, 0.128f, 0.198f, 1, white, shadeSoft, 0.07f, seed = 61)
        b.addTubeAlongPoints(
            points = listOf(Vec3(0.14f, 0.28f, -0.08f), Vec3(0.20f, 0.06f, 0.08f), Vec3(0.16f, -0.22f, 0.14f)),
            radii = listOf(0.058f, 0.052f, 0.028f),
            colors = listOf(white, shadeSoft, shadeDeep),
            sides = 5,
        )
        return b.buildGpuMesh()
    }

    private fun buildHairUnderCap(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDisplacedIcosphere(Vec3(0f, 0.25f, -0.10f), 0.175f, 0.08f, 0.11f, 0, white, shadeSoft, 0.05f, seed = 67)
        return b.buildGpuMesh()
    }

    private fun buildGuardHelmSteel(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(0.28f, 0.205f, 0.208f, steelDark),
                LatheRing(0.36f, 0.198f, 0.200f, steelMid),
                LatheRing(0.45f, 0.12f, 0.125f, steelLight),
                LatheRing(0.50f, 0.03f, 0.03f, goldTrim),
            ),
            sides = 8,
        )
        b.addBeveledPlate(Vec3(0f, 0.30f, 0.19f), 0.32f, 0.26f, 0.05f, 0.04f, 0.045f, 0.01f, goldTrim)
        b.addBeveledPlate(Vec3(0f, 0.48f, -0.02f), 0.06f, 0.04f, 0.30f, 0.26f, 0.12f, 0.015f, crimson)
        return b.buildGpuMesh()
    }

    private fun buildScholarHat(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(0.32f, 0.32f, 0.32f, shadeDeep),
                LatheRing(0.36f, 0.24f, 0.24f, white),
                LatheRing(0.44f, 0.19f, 0.20f, goldTrim),
                LatheRing(0.52f, 0.14f, 0.15f, white),
            ),
            sides = 9,
        )
        return b.buildGpuMesh()
    }

    private fun buildElderHair(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDisplacedIcosphere(Vec3(0f, 0.34f, -0.04f), 0.196f, 0.11f, 0.196f, 1, white, shadeSoft, 0.06f, seed = 71)
        b.addBeveledPlate(Vec3(0f, 0.10f, -0.15f), 0.30f, 0.26f, 0.09f, 0.08f, 0.42f, 0.025f, shadeSoft)
        return b.buildGpuMesh()
    }

    private fun buildScoutHood(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(
                LatheRing(0.28f, 0.205f, 0.21f, leatherMid),
                LatheRing(0.40f, 0.185f, 0.19f, white),
                LatheRing(0.48f, 0.10f, 0.14f, shadeDeep),
                LatheRing(0.42f, 0.04f, 0.08f, shadeDeep, offsetZ = -0.22f),
            ),
            sides = 7,
        )
        return b.buildGpuMesh()
    }

    private fun buildBeardShort(): GpuMesh {
        val b = LowPolyBuilder()
        b.addBeveledPlate(Vec3(0f, 0.10f, 0.135f), 0.20f, 0.14f, 0.10f, 0.08f, 0.14f, 0.028f, white)
        return b.buildGpuMesh()
    }

    private fun buildBeardLong(): GpuMesh {
        val b = LowPolyBuilder()
        b.addTubeAlongPoints(
            points = listOf(Vec3(0f, 0.14f, 0.14f), Vec3(0f, -0.04f, 0.18f), Vec3(0f, -0.22f, 0.16f)),
            radii = listOf(0.115f, 0.095f, 0.042f),
            colors = listOf(white, shadeSoft, shadeDeep),
            sides = 6,
        )
        return b.buildGpuMesh()
    }

    // ─── Hand Props (origin = wrist/hand joint at (0, 0, 0)!) ────────────────

    private fun buildEmptyProp(): GpuMesh = LowPolyBuilder().buildGpuMesh()

    private fun buildHammerProp(): GpuMesh {
        val b = LowPolyBuilder()
        b.addTubeAlongPoints(
            points = listOf(Vec3(0f, -0.10f, 0.02f), Vec3(0f, 0.04f, 0.44f)),
            radii = listOf(0.028f, 0.028f),
            colors = listOf(woodMid, woodMid),
            sides = 5,
        )
        b.addBeveledPlate(Vec3(0f, 0.04f, 0.48f), 0.14f, 0.12f, 0.24f, 0.22f, 0.16f, 0.025f, steelDark)
        return b.buildGpuMesh()
    }

    private fun buildSpearProp(): GpuMesh {
        val b = LowPolyBuilder()
        b.addTubeAlongPoints(
            points = listOf(Vec3(0f, -0.72f, 0.04f), Vec3(0f, 1.15f, 0.04f)),
            radii = listOf(0.026f, 0.024f),
            colors = listOf(woodMid, woodMid),
            sides = 5,
        )
        b.addDiamond(Vec3(0f, 1.32f, 0.04f), r = 0.068f, h = 0.34f, color = steelLight, sides = 4)
        return b.buildGpuMesh()
    }

    private fun buildStaffProp(): GpuMesh {
        val b = LowPolyBuilder()
        b.addTubeAlongPoints(
            points = listOf(Vec3(0f, -0.72f, 0.05f), Vec3(0f, 0.85f, 0.05f)),
            radii = listOf(0.032f, 0.036f),
            colors = listOf(woodMid, leatherDark),
            sides = 5,
        )
        b.addDiamond(Vec3(0f, 0.96f, 0.05f), r = 0.082f, h = 0.20f, color = lanternGlow, sides = 6)
        return b.buildGpuMesh()
    }

    private fun buildBookProp(): GpuMesh {
        val b = LowPolyBuilder()
        b.addBeveledPlate(Vec3(0f, 0.02f, 0.12f), 0.24f, 0.22f, 0.18f, 0.16f, 0.06f, 0.01f, crimson)
        b.addBeveledPlate(Vec3(0f, 0.02f, 0.14f), 0.21f, 0.20f, 0.15f, 0.14f, 0.042f, 0.008f, parchment)
        return b.buildGpuMesh()
    }

    private fun buildTrayProp(): GpuMesh {
        val b = LowPolyBuilder()
        b.addLathe(
            rings = listOf(LatheRing(0.04f, 0.20f, 0.20f, woodMid), LatheRing(0.08f, 0.22f, 0.22f, goldTrim)),
            sides = 8, center = Vec3(0f, 0f, 0.16f),
        )
        b.addLathe(
            rings = listOf(LatheRing(0.08f, 0.065f, 0.065f, steelLight), LatheRing(0.20f, 0.072f, 0.072f, goldTrim)),
            sides = 6, center = Vec3(0f, 0f, 0.16f),
        )
        return b.buildGpuMesh()
    }

    private fun buildLanternProp(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDiamond(Vec3(0f, -0.14f, 0.08f), r = 0.09f, h = 0.24f, color = lanternGlow, sides = 5)
        b.addLathe(listOf(LatheRing(-0.04f, 0.06f, 0.06f, steelDark), LatheRing(0.0f, 0.02f, 0.02f, steelDark)), 5, Vec3(0f, 0f, 0.08f))
        return b.buildGpuMesh()
    }

    private fun buildPouchProp(): GpuMesh {
        val b = LowPolyBuilder()
        b.addDisplacedIcosphere(Vec3(0f, -0.06f, 0.06f), 0.10f, 0.11f, 0.08f, 0, leatherMid, leatherDark, 0.08f, seed = 89)
        return b.buildGpuMesh()
    }

    // ─── Mysterious Hooded Old Man (Forest Labyrinth gatekeeper, articulated elbows!) ──

    fun buildOldMan(): OldManMeshes {
        val cloakDark = Rgb.fromHex(0x283238)
        val cloakMid = Rgb.fromHex(0x3B4A4E)
        val cloakMoss = Rgb.fromHex(0x4B5B4C)
        val beardSilver = Rgb.fromHex(0xD2D6DC)
        val beardShade = Rgb.fromHex(0x9EA4AC)
        val skinOld = Rgb.fromHex(0xD7B398)
        val staffWood = Rgb.fromHex(0x5E3E26)

        val bodyB = LowPolyBuilder()
        bodyB.addLathe(
            rings = listOf(
                LatheRing(0.0f, 0.44f, 0.42f, cloakDark),
                LatheRing(0.32f, 0.36f, 0.34f, cloakDark),
                LatheRing(0.76f, 0.27f, 0.25f, cloakMid),
                LatheRing(1.06f, 0.30f, 0.26f, cloakMid, offsetZ = 0.05f),
                LatheRing(1.28f, 0.33f, 0.27f, cloakMoss, offsetZ = 0.10f),
                LatheRing(1.40f, 0.17f, 0.16f, cloakDark, offsetZ = 0.12f),
            ),
            sides = 9, radialJitter = 0.06f, seed = 911,
        )
        bodyB.addLathe(
            rings = listOf(
                LatheRing(0.78f, 0.29f, 0.27f, leatherDark),
                LatheRing(0.84f, 0.29f, 0.27f, leatherMid),
            ),
            sides = 9,
        )
        bodyB.addBeveledPlate(Vec3(0f, 1.24f, 0.08f), 0.62f, 0.48f, 0.42f, 0.34f, 0.16f, 0.03f, cloakMoss)

        val headB = LowPolyBuilder()
        headB.addDisplacedIcosphere(Vec3(0f, 0.16f, 0f), 0.15f, 0.18f, 0.15f, 1, skinOld, skinOld, 0.05f, seed = 919)
        headB.addBeveledPlate(Vec3(-0.052f, 0.19f, 0.136f), 0.044f, 0.038f, 0.015f, 0.01f, 0.022f, 0.004f, eyeWhite)
        headB.addBeveledPlate(Vec3(0.052f, 0.19f, 0.136f), 0.044f, 0.038f, 0.015f, 0.01f, 0.022f, 0.004f, eyeWhite)
        headB.addBeveledPlate(Vec3(-0.052f, 0.19f, 0.145f), 0.018f, 0.016f, 0.012f, 0.008f, 0.018f, 0.003f, pupilDark)
        headB.addBeveledPlate(Vec3(0.052f, 0.19f, 0.145f), 0.018f, 0.016f, 0.012f, 0.008f, 0.018f, 0.003f, pupilDark)
        headB.addTubeAlongPoints(
            points = listOf(Vec3(0f, 0.10f, 0.13f), Vec3(0f, -0.10f, 0.17f), Vec3(0f, -0.29f, 0.14f)),
            radii = listOf(0.115f, 0.095f, 0.042f),
            colors = listOf(beardSilver, beardSilver, beardShade),
            sides = 6,
        )
        headB.addLathe(
            rings = listOf(
                LatheRing(0.08f, 0.22f, 0.23f, cloakDark),
                LatheRing(0.24f, 0.21f, 0.22f, cloakMid),
                LatheRing(0.36f, 0.13f, 0.16f, cloakMoss, offsetZ = -0.06f),
                LatheRing(0.40f, 0.045f, 0.06f, cloakDark, offsetZ = -0.26f),
            ),
            sides = 8, seed = 929,
        )

        // Upper arm sleeve (shoulder -> elbow at -0.24f) + rounded elbow cap
        fun buildOldUpper(): GpuMesh {
            val b = LowPolyBuilder()
            b.addDisplacedIcosphere(Vec3(0f, -0.01f, 0f), 0.105f, 0.100f, 0.105f, 0, cloakMid, cloakDark, 0.04f, seed = 931)
            b.addLathe(
                rings = listOf(
                    LatheRing(0.0f, 0.095f, 0.095f, cloakMid),
                    LatheRing(-0.24f, 0.112f, 0.112f, cloakMid),
                ),
                sides = 7,
            )
            b.addDisplacedIcosphere(Vec3(0f, -0.24f, 0f), 0.110f, 0.105f, 0.110f, 0, cloakMid, cloakDark, 0.04f, seed = 933)
            return b.buildGpuMesh()
        }

        // Left forearm (elbow at 0 -> wide sleeve cuff + hand at -0.22f)
        val leftForeB = LowPolyBuilder()
        leftForeB.addLathe(
            rings = listOf(
                LatheRing(0.02f, 0.106f, 0.106f, cloakMid),
                LatheRing(-0.20f, 0.13f, 0.13f, cloakDark),
            ),
            sides = 7,
        )
        leftForeB.addDisplacedIcosphere(Vec3(0f, -0.23f, 0.01f), 0.062f, 0.072f, 0.056f, 0, skinOld, skinOld, 0.05f, seed = 937)

        // Right forearm + gnarled lantern staff pivoted directly at the hand (-0.23f)
        val rightForeB = LowPolyBuilder()
        rightForeB.addLathe(
            rings = listOf(
                LatheRing(0.02f, 0.106f, 0.106f, cloakMid),
                LatheRing(-0.20f, 0.13f, 0.13f, cloakDark),
            ),
            sides = 7,
        )
        rightForeB.addDisplacedIcosphere(Vec3(0f, -0.23f, 0.02f), 0.062f, 0.072f, 0.056f, 0, skinOld, skinOld, 0.05f, seed = 941)
        rightForeB.addTubeAlongPoints(
            points = listOf(Vec3(0.02f, -0.78f, 0.05f), Vec3(0.02f, -0.20f, 0.06f), Vec3(0.04f, 0.54f, 0.12f), Vec3(0.02f, 0.72f, 0.22f)),
            radii = listOf(0.032f, 0.035f, 0.040f, 0.030f),
            colors = listOf(staffWood, staffWood, leatherDark, staffWood),
            sides = 6,
        )
        rightForeB.addDiamond(Vec3(0.02f, 0.60f, 0.22f), r = 0.095f, h = 0.22f, color = lanternGlow, sides = 6)

        return OldManMeshes(
            body = bodyB.buildGpuMesh(),
            head = headB.buildGpuMesh(),
            leftUpperArm = buildOldUpper(),
            leftForearm = leftForeB.buildGpuMesh(),
            rightUpperArm = buildOldUpper(),
            rightForearmWithStaff = rightForeB.buildGpuMesh(),
        )
    }
}
