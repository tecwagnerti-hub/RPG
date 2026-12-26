package com.example.game.geometry

import com.example.game.math.Rgb
import com.example.game.math.Vec3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class MonsterArchetype(
    val displayName: String,
    val baseHp: Int,
    val baseAtk: Int,
    val baseDef: Float,
    val moveSpeed: Float,
    val visionRange: Float,
    val hitRadius: Float,
) {
    STALKER(
        displayName = "Lobo Sombrio",
        baseHp = 38,
        baseAtk = 14,
        baseDef = 0.0f,
        moveSpeed = 3.0f,
        visionRange = 7.4f,
        hitRadius = 0.85f,
    ),
    BRUTE(
        displayName = "Sentinela de Casca",
        baseHp = 68,
        baseAtk = 19,
        baseDef = 0.06f,
        moveSpeed = 1.95f,
        visionRange = 6.8f,
        hitRadius = 1.05f,
    ),
    WRAITH(
        displayName = "Espectro de Espinhos",
        baseHp = 54,
        baseAtk = 19,
        baseDef = 0.03f,
        moveSpeed = 2.55f,
        visionRange = 8.0f,
        hitRadius = 0.82f,
    ),
    SPECTRAL_WOLF(
        displayName = "Lobo-Espectral",
        baseHp = 48,
        baseAtk = 16,
        baseDef = 0.02f,
        moveSpeed = 3.15f,
        visionRange = 7.6f,
        hitRadius = 0.86f,
    ),
    CAVE_CRAWLER(
        displayName = "Caranguejo de Cristal",
        baseHp = 76,
        baseAtk = 21,
        baseDef = 0.10f,
        moveSpeed = 2.35f,
        visionRange = 7.2f,
        hitRadius = 0.96f,
    ),
    STONE_GOLEM(
        displayName = "Golem de Obsidiana",
        baseHp = 112,
        baseAtk = 26,
        baseDef = 0.16f,
        moveSpeed = 1.85f,
        visionRange = 7.0f,
        hitRadius = 1.12f,
    ),
    ABYSSAL_BAT(
        displayName = "Morcego Abissal",
        baseHp = 64,
        baseAtk = 22,
        baseDef = 0.05f,
        moveSpeed = 3.25f,
        visionRange = 8.2f,
        hitRadius = 0.88f,
    ),
    DRYAD_CORE(
        displayName = "Dríade — Tronco",
        baseHp = 1080,
        baseAtk = 38,
        baseDef = 0.35f,
        moveSpeed = 0f,
        visionRange = 0f,
        hitRadius = 1.65f,
    ),
    DRYAD_LEFT_ARM(
        displayName = "Dríade — Garra Esq.",
        baseHp = 410,
        baseAtk = 30,
        baseDef = 0.25f,
        moveSpeed = 0f,
        visionRange = 0f,
        hitRadius = 1.15f,
    ),
    DRYAD_RIGHT_ARM(
        displayName = "Dríade — Garra Dir.",
        baseHp = 410,
        baseAtk = 30,
        baseDef = 0.25f,
        moveSpeed = 0f,
        visionRange = 0f,
        hitRadius = 1.15f,
    ),
    FROG_AGILE(
        displayName = "Sapo Ágil",
        baseHp = 260,
        baseAtk = 6,
        baseDef = 0.08f,
        moveSpeed = 3.6f,
        visionRange = 8.4f,
        hitRadius = 0.88f,
    ),
    FROG_MAGIC_RES(
        displayName = "Sapo Arcano",
        baseHp = 320,
        baseAtk = 6,
        baseDef = 0.14f,
        moveSpeed = 2.4f,
        visionRange = 7.8f,
        hitRadius = 0.94f,
    ),
    STRAW_DUMMY(
        displayName = "Boneco de Palha",
        baseHp = 50000,
        baseAtk = 0,
        baseDef = 0.0f,
        moveSpeed = 0.0f,
        visionRange = 0.0f,
        hitRadius = 1.05f,
    ),
}

/**
 * Fully articulated low-poly rig:
 * - Quadrupeds (STALKER, SPECTRAL_WOLF): body, head, 2 front legs, 2 hind legs, articulated tail
 * - Biped (BRUTE): body, head, 2 club arms, 2 heavy articulated root legs
 * - Reaper (WRAITH): body, head, 2 scythe arms, 2 billowing lower wisp tendrils, spinning thorn halo (accent)
 */
class MonsterMeshes(
    val body: GpuMesh,
    val head: GpuMesh,
    val leftLimb: GpuMesh,
    val rightLimb: GpuMesh,
    val leftBackLimb: GpuMesh? = null,
    val rightBackLimb: GpuMesh? = null,
    val tail: GpuMesh? = null,
    val accent: GpuMesh? = null,
) {
    fun release() {
        body.release()
        head.release()
        leftLimb.release()
        rightLimb.release()
        leftBackLimb?.release()
        rightBackLimb?.release()
        tail?.release()
        accent?.release()
    }
}

object MonsterBuilder {

    // Grounded hip pivot constants shared with renderer for exact y=0.0 contact & tilt lift!
    const val WOLF_FRONT_HIP_Y = 0.94f
    const val WOLF_FRONT_HIP_X = 0.24f
    const val WOLF_FRONT_HIP_Z = 0.36f

    const val WOLF_BACK_HIP_Y = 0.90f
    const val WOLF_BACK_HIP_X = 0.25f
    const val WOLF_BACK_HIP_Z = -0.44f

    const val BRUTE_LEG_HIP_Y = 0.78f
    const val BRUTE_LEG_HIP_X = 0.31f

    const val GOLEM_LEG_HIP_Y = 0.82f
    const val GOLEM_LEG_HIP_X = 0.34f
    const val CRAWLER_LEG_HIP_Y = 0.62f
    const val FROG_HIP_Y = 0.48f

    fun buildAll(): Map<MonsterArchetype, MonsterMeshes> = mapOf(
        MonsterArchetype.STALKER to buildStalker(),
        MonsterArchetype.BRUTE to buildBrute(),
        MonsterArchetype.WRAITH to buildWraith(),
        MonsterArchetype.SPECTRAL_WOLF to buildSpectralWolf(),
        MonsterArchetype.CAVE_CRAWLER to buildCaveCrawler(),
        MonsterArchetype.STONE_GOLEM to buildStoneGolem(),
        MonsterArchetype.ABYSSAL_BAT to buildAbyssalBat(),
        MonsterArchetype.FROG_AGILE to buildFrog(isArcane = false),
        MonsterArchetype.FROG_MAGIC_RES to buildFrog(isArcane = true),
        MonsterArchetype.STRAW_DUMMY to buildStrawDummy(),
    )

    /**
     * Sculpted wolf foreleg: pivot at shoulder (0, 0, 0), paw sole EXACTLY at y = -WOLF_FRONT_HIP_Y (-0.94f).
     */
    private fun buildWolfForeLeg(
        side: Float,
        furDark: Rgb,
        furMid: Rgb,
        furHighlight: Rgb,
        clawColor: Rgb,
        clawTip: Rgb,
        bracerColor: Rgb? = null,
    ): GpuMesh = LowPolyBuilder().apply {
        // Muscular shoulder cap
        addDisplacedIcosphere(
            center = Vec3(side * 0.03f, -0.06f, 0.0f),
            rx = 0.145f, ry = 0.16f, rz = 0.155f,
            subdivisions = 1,
            baseColor = furDark,
            topColor = furMid,
            noiseAmount = 0.10f,
            seed = if (side < 0) 11 else 17,
        )
        // Upper arm -> elbow -> forearm -> ankle -> paw sole (exact y = -0.94f)
        addTubeAlongPoints(
            points = listOf(
                Vec3(0f, -0.04f, 0.0f),
                Vec3(side * 0.04f, -0.38f, -0.09f),
                Vec3(side * 0.03f, -0.74f, -0.02f),
                Vec3(side * 0.03f, -0.89f, 0.08f),
                Vec3(side * 0.03f, -0.92f, 0.14f),
            ),
            radii = listOf(0.125f, 0.092f, 0.072f, 0.082f, 0.102f),
            colors = listOf(furMid, furDark, furMid, furHighlight, furDark),
            sides = 6,
        )
        // Optional bone/frost ankle guard cuff
        if (bracerColor != null) {
            addBeveledPlate(
                center = Vec3(side * 0.04f, -0.68f, 0.03f),
                widthBottom = 0.12f, widthTop = 0.15f,
                depthBottom = 0.12f, depthTop = 0.15f,
                height = 0.16f, bevel = 0.02f,
                color = bracerColor,
                tiltX = 0.10f,
            )
        }
        // Sculpted paw pad resting flush on ground plane y = -0.94f
        addBeveledPlate(
            center = Vec3(side * 0.03f, -0.91f, 0.16f),
            widthBottom = 0.17f, widthTop = 0.13f,
            depthBottom = 0.22f, depthTop = 0.16f,
            height = 0.06f, bevel = 0.015f,
            color = furDark,
        )
        // Three sharp claws angled forward right along y = -0.93f..-0.94f
        for (c in -1..1) {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(side * 0.03f + c * 0.048f, -0.91f, 0.23f),
                    Vec3(side * 0.03f + c * 0.056f, -0.935f, 0.36f),
                ),
                radii = listOf(0.022f, 0.004f),
                colors = listOf(clawColor, clawTip),
                sides = 3,
            )
        }
    }.buildGpuMesh()

    /**
     * Sculpted digitigrade canine hind leg: pivot at hip (0, 0, 0), paw sole EXACTLY at y = -WOLF_BACK_HIP_Y (-0.90f).
     */
    private fun buildWolfHindLeg(
        side: Float,
        furDark: Rgb,
        furMid: Rgb,
        furHighlight: Rgb,
        clawColor: Rgb,
        clawTip: Rgb,
        thighAccent: Rgb? = null,
    ): GpuMesh = LowPolyBuilder().apply {
        // Powerful canine thigh muscle
        addDisplacedIcosphere(
            center = Vec3(side * 0.04f, -0.10f, -0.02f),
            rx = 0.16f, ry = 0.21f, rz = 0.19f,
            subdivisions = 1,
            baseColor = furDark,
            topColor = furMid,
            noiseAmount = 0.10f,
            seed = if (side < 0) 23 else 29,
        )
        // Thigh -> backward-angled hock -> lower shin -> paw sole (exact y = -0.90f)
        addTubeAlongPoints(
            points = listOf(
                Vec3(side * 0.02f, -0.06f, 0.0f),
                Vec3(side * 0.06f, -0.40f, -0.22f),
                Vec3(side * 0.03f, -0.70f, -0.06f),
                Vec3(side * 0.03f, -0.85f, 0.04f),
                Vec3(side * 0.03f, -0.88f, 0.10f),
            ),
            radii = listOf(0.14f, 0.10f, 0.070f, 0.078f, 0.098f),
            colors = listOf(furMid, furDark, furHighlight, furMid, furDark),
            sides = 6,
        )
        if (thighAccent != null) {
            addTubeAlongPoints(
                points = listOf(Vec3(side * 0.10f, -0.34f, -0.22f), Vec3(side * 0.12f, -0.22f, -0.40f)),
                radii = listOf(0.045f, 0.008f),
                colors = listOf(furMid, thighAccent),
                sides = 4,
            )
        }
        // Sculpted hind paw pad flush on ground y = -0.90f
        addBeveledPlate(
            center = Vec3(side * 0.03f, -0.87f, 0.12f),
            widthBottom = 0.16f, widthTop = 0.12f,
            depthBottom = 0.21f, depthTop = 0.15f,
            height = 0.06f, bevel = 0.015f,
            color = furDark,
        )
        for (c in -1..1) {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(side * 0.03f + c * 0.045f, -0.87f, 0.19f),
                    Vec3(side * 0.03f + c * 0.052f, -0.895f, 0.31f),
                ),
                radii = listOf(0.020f, 0.004f),
                colors = listOf(clawColor, clawTip),
                sides = 3,
            )
        }
    }.buildGpuMesh()

    /**
     * Lobo Sombrio — sleek muscular dire wolf with layered shoulder mane, fierce bone crest,
     * glowing amber eyes, snarling fangs, 4 articulated legs, and swishing barbed tail.
     */
    private fun buildStalker(): MonsterMeshes {
        val furDark = Rgb.fromHex(0x1C2028)
        val furMid = Rgb.fromHex(0x323A46)
        val furLight = Rgb.fromHex(0x4E5A68)
        val belly = Rgb.fromHex(0x282E36)
        val bone = Rgb.fromHex(0xD8CDB6)
        val eyeAmber = Rgb.fromHex(0xFFA726)
        val innerMouth = Rgb.fromHex(0x7A242D)

        val body = LowPolyBuilder().apply {
            // Sculpted predator torso: tucked lean waist -> deep barrel ribcage -> strong chest
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0.88f, -0.58f),
                    Vec3(0f, 0.90f, -0.32f),
                    Vec3(0f, 0.96f, -0.02f),
                    Vec3(0f, 1.05f, 0.28f),
                    Vec3(0f, 1.12f, 0.50f),
                ),
                radii = listOf(0.24f, 0.27f, 0.33f, 0.42f, 0.32f),
                colors = listOf(furDark, belly, furMid, furLight.scale(0.88f), furMid),
                sides = 8,
                radialJitter = 0.07f,
                seed = 31,
            )
            // Layered thick wolf ruff mane around neck/chest
            addDisplacedIcosphere(
                center = Vec3(0f, 1.10f, 0.38f),
                rx = 0.44f, ry = 0.35f, rz = 0.34f,
                subdivisions = 2,
                baseColor = furDark,
                topColor = furLight,
                noiseAmount = 0.17f,
                seed = 44,
            )
            // Swept jagged mane tuft blades radiating backward from neck ruff
            val ruffAngles = listOf(-1.2f, -0.65f, 0f, 0.65f, 1.2f)
            for (ang in ruffAngles) {
                val x = sin(ang) * 0.34f
                val y = 1.12f + cos(ang) * 0.26f
                addTubeAlongPoints(
                    points = listOf(Vec3(x, y, 0.36f), Vec3(x * 1.25f, y + 0.14f, 0.06f)),
                    radii = listOf(0.085f, 0.012f),
                    colors = listOf(furMid, bone.scale(0.85f)),
                    sides = 4,
                )
            }
            // Sculpted dorsal bone ridge along spine
            for (i in 0..4) {
                val z = -0.44f + i * 0.20f
                val y = 1.11f + sin(i * 0.6f) * 0.22f
                val h = 0.12f + (if (i == 2 || i == 3) 0.14f else 0.04f)
                addTubeAlongPoints(
                    points = listOf(Vec3(0f, y, z), Vec3(0f, y + h, z - 0.14f)),
                    radii = listOf(0.048f, 0.008f),
                    colors = listOf(furMid, bone),
                    sides = 4,
                )
            }
            // Glowing chest core shard + carved flank bone plates
            addDiamond(Vec3(0f, 1.00f, 0.62f), 0.075f, 0.12f, eyeAmber, 5)
            for (side in listOf(-1f, 1f)) {
                addBeveledPlate(
                    center = Vec3(side * 0.34f, 1.18f, 0.26f),
                    widthBottom = 0.16f, widthTop = 0.08f,
                    depthBottom = 0.24f, depthTop = 0.16f,
                    height = 0.16f, bevel = 0.02f,
                    color = bone.scale(0.82f),
                    tiltX = 0.18f,
                )
                // Sleek glowing amber side markings
                addDiamond(Vec3(side * 0.34f, 0.98f, 0.02f), 0.038f, 0.11f, eyeAmber.scale(0.92f), 4)
            }
        }.buildGpuMesh()

        val head = LowPolyBuilder().apply {
            // Angular sculpted wolf cranium
            addDisplacedIcosphere(
                center = Vec3(0f, 0.05f, 0.12f),
                rx = 0.24f, ry = 0.19f, rz = 0.27f,
                subdivisions = 1,
                baseColor = furDark,
                topColor = furLight,
                noiseAmount = 0.10f,
                seed = 52,
            )
            // Strong brow bone bridge & nose ridge
            addBeveledPlate(
                center = Vec3(0f, 0.15f, 0.28f),
                widthBottom = 0.28f, widthTop = 0.20f,
                depthBottom = 0.22f, depthTop = 0.16f,
                height = 0.08f, bevel = 0.015f,
                color = furMid,
                tiltX = 0.18f,
            )
            // Snarling upper muzzle + dark nose tip
            addTubeAlongPoints(
                points = listOf(Vec3(0f, 0.03f, 0.24f), Vec3(0f, -0.01f, 0.60f)),
                radii = listOf(0.135f, 0.068f),
                colors = listOf(furLight.scale(0.9f), furDark),
                sides = 6,
            )
            addDiamond(Vec3(0f, 0.00f, 0.63f), 0.045f, 0.038f, Rgb.fromHex(0x0E1014), 4)
            // Articulated-look snarling lower jaw
            addTubeAlongPoints(
                points = listOf(Vec3(0f, -0.08f, 0.22f), Vec3(0f, -0.15f, 0.52f)),
                radii = listOf(0.088f, 0.050f),
                colors = listOf(furDark, innerMouth),
                sides = 5,
            )
            for (side in listOf(-1f, 1f)) {
                // Upper & lower curved fangs
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.054f, -0.02f, 0.50f), Vec3(side * 0.048f, -0.12f, 0.51f)),
                    radii = listOf(0.016f, 0.004f),
                    colors = listOf(bone, bone),
                    sides = 3,
                )
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.042f, -0.12f, 0.44f), Vec3(side * 0.044f, -0.05f, 0.45f)),
                    radii = listOf(0.012f, 0.003f),
                    colors = listOf(bone, bone),
                    sides = 3,
                )
                // Alert pointed wolf ears with darker inner fold
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.14f, 0.18f, 0.06f), Vec3(side * 0.21f, 0.46f, -0.04f)),
                    radii = listOf(0.082f, 0.014f),
                    colors = listOf(furMid, innerMouth.scale(0.85f)),
                    sides = 4,
                )
                // Fierce glowing amber slit eye
                addDiamond(Vec3(side * 0.115f, 0.095f, 0.28f), 0.044f, 0.042f, eyeAmber, 4)
                // Swept cheek fur ruffs
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.20f, 0.00f, 0.12f), Vec3(side * 0.36f, -0.04f, -0.10f)),
                    radii = listOf(0.072f, 0.010f),
                    colors = listOf(furLight.scale(0.9f), bone.scale(0.75f)),
                    sides = 4,
                )
            }
        }.buildGpuMesh()

        val tail = LowPolyBuilder().apply {
            // Pivot at tail base (0, 0, 0), sweeping smoothly backward
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(0f, 0.10f, -0.34f),
                    Vec3(0f, 0.28f, -0.68f),
                    Vec3(0f, 0.40f, -0.94f),
                ),
                radii = listOf(0.115f, 0.145f, 0.105f, 0.025f),
                colors = listOf(furDark, furMid, furLight.scale(0.85f), bone),
                sides = 6,
            )
            addDiamond(Vec3(0f, 0.42f, -0.98f), 0.055f, 0.13f, eyeAmber, 4)
        }.buildGpuMesh()

        return MonsterMeshes(
            body = body,
            head = head,
            leftLimb = buildWolfForeLeg(-1f, furDark, furMid, furLight, bone.scale(0.8f), bone, bone.scale(0.72f)),
            rightLimb = buildWolfForeLeg(1f, furDark, furMid, furLight, bone.scale(0.8f), bone, bone.scale(0.72f)),
            leftBackLimb = buildWolfHindLeg(-1f, furDark, furMid, furLight, bone.scale(0.8f), bone, bone.scale(0.76f)),
            rightBackLimb = buildWolfHindLeg(1f, furDark, furMid, furLight, bone.scale(0.8f), bone, bone.scale(0.76f)),
            tail = tail,
        )
    }

    /**
     * Lobo-Espectral — regal glacial dire wolf with translucent-looking frost crown mane,
     * shimmering cyan throat gland, sharp crystal spikes, 4 articulated legs, and forked frost tail.
     */
    private fun buildSpectralWolf(): MonsterMeshes {
        val frostDark = Rgb.fromHex(0x1E364A)
        val frostMid = Rgb.fromHex(0x4B7FA3)
        val frostLight = Rgb.fromHex(0xA6DDF5)
        val iceCore = Rgb.fromHex(0x63F0FF)
        val fangWhite = Rgb.fromHex(0xEEF9FF)

        val body = LowPolyBuilder().apply {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0.88f, -0.60f),
                    Vec3(0f, 0.90f, -0.32f),
                    Vec3(0f, 0.98f, -0.02f),
                    Vec3(0f, 1.08f, 0.28f),
                    Vec3(0f, 1.15f, 0.52f),
                ),
                radii = listOf(0.25f, 0.29f, 0.35f, 0.44f, 0.34f),
                colors = listOf(frostDark, frostMid, frostLight.scale(0.82f), frostMid, frostDark),
                sides = 8,
                radialJitter = 0.08f,
                seed = 211,
            )
            // Crystalline layered winter mane ruff
            addDisplacedIcosphere(
                center = Vec3(0f, 1.14f, 0.38f),
                rx = 0.48f, ry = 0.37f, rz = 0.36f,
                subdivisions = 2,
                baseColor = frostMid,
                topColor = frostLight,
                noiseAmount = 0.19f,
                seed = 223,
            )
            val ruffAngles = listOf(-1.25f, -0.7f, -0.25f, 0.25f, 0.7f, 1.25f)
            for (ang in ruffAngles) {
                val x = sin(ang) * 0.36f
                val y = 1.16f + cos(ang) * 0.28f
                addTubeAlongPoints(
                    points = listOf(Vec3(x, y, 0.38f), Vec3(x * 1.32f, y + 0.19f, 0.02f)),
                    radii = listOf(0.082f, 0.010f),
                    colors = listOf(frostLight, iceCore),
                    sides = 4,
                )
            }
            // Back ice crystal crown ridge
            for (i in 0..4) {
                val z = -0.46f + i * 0.21f
                val y = 1.12f + sin(i * 0.65f) * 0.24f
                val h = 0.20f + (if (i == 2 || i == 3) 0.20f else 0.06f)
                addTubeAlongPoints(
                    points = listOf(Vec3(0f, y, z), Vec3(0f, y + h, z - 0.14f)),
                    radii = listOf(0.060f, 0.008f),
                    colors = listOf(frostMid, iceCore),
                    sides = 4,
                )
            }
            // Quest Ice Gland glowing softly on chest throat
            addDiamond(Vec3(0f, 1.02f, 0.64f), 0.085f, 0.14f, iceCore, 5)
            for (side in listOf(-1f, 1f)) {
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.36f, 1.20f, 0.32f), Vec3(side * 0.56f, 1.54f, 0.06f)),
                    radii = listOf(0.088f, 0.010f),
                    colors = listOf(frostLight, iceCore),
                    sides = 4,
                )
                addDiamond(Vec3(side * 0.37f, 1.01f, 0.02f), 0.048f, 0.13f, iceCore, 4)
            }
        }.buildGpuMesh()

        val head = LowPolyBuilder().apply {
            addDisplacedIcosphere(
                center = Vec3(0f, 0.05f, 0.12f),
                rx = 0.26f, ry = 0.21f, rz = 0.29f,
                subdivisions = 1,
                baseColor = frostMid,
                topColor = frostLight,
                noiseAmount = 0.11f,
                seed = 233,
            )
            addBeveledPlate(
                center = Vec3(0f, 0.16f, 0.28f),
                widthBottom = 0.28f, widthTop = 0.18f,
                depthBottom = 0.22f, depthTop = 0.16f,
                height = 0.08f, bevel = 0.015f,
                color = frostLight.scale(0.92f),
                tiltX = 0.18f,
            )
            addTubeAlongPoints(
                points = listOf(Vec3(0f, 0.03f, 0.25f), Vec3(0f, -0.01f, 0.62f)),
                radii = listOf(0.14f, 0.072f),
                colors = listOf(frostLight, frostDark),
                sides = 6,
            )
            addDiamond(Vec3(0f, 0.00f, 0.65f), 0.045f, 0.038f, Rgb.fromHex(0x0D2233), 4)
            addTubeAlongPoints(
                points = listOf(Vec3(0f, -0.09f, 0.23f), Vec3(0f, -0.15f, 0.54f)),
                radii = listOf(0.092f, 0.052f),
                colors = listOf(frostDark, frostMid),
                sides = 5,
            )
            for (side in listOf(-1f, 1f)) {
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.056f, -0.02f, 0.52f), Vec3(side * 0.050f, -0.12f, 0.53f)),
                    radii = listOf(0.017f, 0.004f),
                    colors = listOf(fangWhite, iceCore),
                    sides = 3,
                )
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.15f, 0.19f, 0.06f), Vec3(side * 0.24f, 0.50f, -0.08f)),
                    radii = listOf(0.086f, 0.012f),
                    colors = listOf(frostMid, iceCore),
                    sides = 4,
                )
                addDiamond(Vec3(side * 0.12f, 0.10f, 0.30f), 0.046f, 0.044f, iceCore, 4)
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.22f, 0.00f, 0.12f), Vec3(side * 0.40f, -0.04f, -0.12f)),
                    radii = listOf(0.075f, 0.009f),
                    colors = listOf(frostLight, iceCore),
                    sides = 4,
                )
            }
        }.buildGpuMesh()

        val tail = LowPolyBuilder().apply {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(0f, 0.12f, -0.36f),
                    Vec3(0f, 0.34f, -0.72f),
                    Vec3(0f, 0.48f, -1.02f),
                ),
                radii = listOf(0.13f, 0.16f, 0.12f, 0.020f),
                colors = listOf(frostDark, frostMid, frostLight, iceCore),
                sides = 6,
            )
            addDiamond(Vec3(0f, 0.36f, -0.82f), 0.09f, 0.18f, iceCore, 4)
            addDiamond(Vec3(0f, 0.50f, -1.05f), 0.065f, 0.15f, fangWhite, 4)
        }.buildGpuMesh()

        return MonsterMeshes(
            body = body,
            head = head,
            leftLimb = buildWolfForeLeg(-1f, frostDark, frostMid, frostLight, frostLight, iceCore, frostLight),
            rightLimb = buildWolfForeLeg(1f, frostDark, frostMid, frostLight, frostLight, iceCore, frostLight),
            leftBackLimb = buildWolfHindLeg(-1f, frostDark, frostMid, frostLight, frostLight, iceCore, iceCore),
            rightBackLimb = buildWolfHindLeg(1f, frostDark, frostMid, frostLight, frostLight, iceCore, iceCore),
            tail = tail,
        )
    }

    /**
     * Sentinela de Casca — imposing armored forest colossus with carved glowing ember core,
     * layered mossy stone pauldrons, branching stag antlers, club arms, and 2 heavy articulated legs!
     */
    private fun buildBrute(): MonsterMeshes {
        val barkDark = Rgb.fromHex(0x2B2018)
        val barkMid = Rgb.fromHex(0x4E3929)
        val barkLight = Rgb.fromHex(0x6D533C)
        val mossGreen = Rgb.fromHex(0x3E6E3B)
        val emberCore = Rgb.fromHex(0xFF8C32)
        val stoneGray = Rgb.fromHex(0x525A58)
        val antlerBone = Rgb.fromHex(0xC9BFA6)

        val body = LowPolyBuilder().apply {
            // Broad heroic-monster V-taper trunk torso (legs are articulated separately!)
            addLathe(
                rings = listOf(
                    LatheRing(0.76f, 0.44f, 0.34f, barkDark),
                    LatheRing(1.00f, 0.42f, 0.34f, barkMid),
                    LatheRing(1.36f, 0.62f, 0.46f, barkDark),
                    LatheRing(1.70f, 0.74f, 0.52f, barkMid),
                    LatheRing(1.94f, 0.56f, 0.40f, barkLight, capBulge = 0.08f),
                ),
                sides = 8,
                radialJitter = 0.12f,
                seed = 73,
            )
            // Carved stone chest harness & glowing amber heart core
            addBeveledPlate(
                center = Vec3(0f, 1.62f, 0.44f),
                widthBottom = 0.58f, widthTop = 0.86f,
                depthBottom = 0.14f, depthTop = 0.18f,
                height = 0.34f, bevel = 0.03f,
                color = stoneGray,
                tiltX = 0.12f,
            )
            addDiamond(Vec3(0f, 1.38f, 0.46f), 0.18f, 0.30f, emberCore, 6)
            // Waist loin-bark plate covering pelvis joint seamlessly
            addBeveledPlate(
                center = Vec3(0f, 0.76f, 0.32f),
                widthBottom = 0.34f, widthTop = 0.56f,
                depthBottom = 0.10f, depthTop = 0.12f,
                height = 0.30f, bevel = 0.02f,
                color = barkMid,
                tiltX = -0.10f,
            )
            for (side in listOf(-1f, 1f)) {
                // Bark rib cage arcs framing chest
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(side * 0.46f, 1.64f, 0.26f),
                        Vec3(side * 0.34f, 1.38f, 0.52f),
                        Vec3(side * 0.28f, 1.12f, 0.40f),
                    ),
                    radii = listOf(0.095f, 0.075f, 0.062f),
                    colors = listOf(barkLight, barkDark, barkMid),
                    sides = 5,
                )
                // Sculpted mossy boulder pauldrons + horn spikes
                addDisplacedIcosphere(
                    center = Vec3(side * 0.70f, 1.70f, -0.02f),
                    rx = 0.36f, ry = 0.29f, rz = 0.34f,
                    subdivisions = 1,
                    baseColor = stoneGray,
                    topColor = mossGreen,
                    noiseAmount = 0.18f,
                    seed = if (side < 0) 81 else 89,
                )
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.66f, 1.92f, -0.02f), Vec3(side * 0.92f, 2.28f, -0.10f)),
                    radii = listOf(0.11f, 0.018f),
                    colors = listOf(barkMid, antlerBone),
                    sides = 4,
                )
                addDiamond(Vec3(side * 0.34f, 0.94f, 0.36f), 0.065f, 0.11f, emberCore, 4)
            }
            // Spine moss ridge & emerald weak-point crest on back
            addDisplacedIcosphere(
                center = Vec3(0f, 1.60f, -0.44f),
                rx = 0.38f, ry = 0.30f, rz = 0.24f,
                subdivisions = 1,
                baseColor = barkDark,
                topColor = mossGreen,
                noiseAmount = 0.18f,
                seed = 104,
            )
            addDiamond(Vec3(0f, 1.50f, -0.64f), 0.12f, 0.22f, Rgb.fromHex(0x63D89A), 4)
        }.buildGpuMesh()

        val head = LowPolyBuilder().apply {
            // Carved ancient wooden war-mask skull
            addDisplacedIcosphere(
                center = Vec3(0f, 0.14f, 0.06f),
                rx = 0.29f, ry = 0.31f, rz = 0.27f,
                subdivisions = 1,
                baseColor = barkMid,
                topColor = antlerBone.scale(0.88f),
                noiseAmount = 0.12f,
                seed = 112,
            )
            addBeveledPlate(
                center = Vec3(0f, 0.12f, 0.26f),
                widthBottom = 0.24f, widthTop = 0.34f,
                depthBottom = 0.08f, depthTop = 0.12f,
                height = 0.36f, bevel = 0.025f,
                color = antlerBone.scale(0.85f),
                tiltX = 0.08f,
            )
            for (side in listOf(-1f, 1f)) {
                addDiamond(Vec3(side * 0.10f, 0.16f, 0.32f), 0.048f, 0.040f, emberCore, 4)
                // Majestic branching stag antlers
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(side * 0.18f, 0.34f, -0.02f),
                        Vec3(side * 0.44f, 0.66f, -0.10f),
                        Vec3(side * 0.58f, 1.02f, 0.04f),
                    ),
                    radii = listOf(0.068f, 0.048f, 0.015f),
                    colors = listOf(barkDark, antlerBone.scale(0.85f), antlerBone),
                    sides = 4,
                )
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.36f, 0.58f, -0.06f), Vec3(side * 0.28f, 0.90f, 0.12f)),
                    radii = listOf(0.038f, 0.010f),
                    colors = listOf(antlerBone.scale(0.85f), antlerBone),
                    sides = 4,
                )
            }
        }.buildGpuMesh()

        fun buildClubArm(side: Float) = LowPolyBuilder().apply {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(side * 0.14f, -0.46f, 0.08f),
                    Vec3(side * 0.12f, -0.96f, 0.22f),
                ),
                radii = listOf(0.165f, 0.225f, 0.295f),
                colors = listOf(barkDark, barkMid, stoneGray),
                sides = 6,
                radialJitter = 0.14f,
                seed = if (side < 0) 121 else 131,
            )
            addDisplacedIcosphere(
                center = Vec3(side * 0.12f, -1.04f, 0.24f),
                rx = 0.25f, ry = 0.20f, rz = 0.25f,
                subdivisions = 1,
                baseColor = stoneGray,
                topColor = mossGreen,
                noiseAmount = 0.18f,
                seed = if (side < 0) 141 else 151,
            )
            // Stone knuckle spikes
            for (k in -1..1) {
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(side * 0.12f + k * 0.10f, -1.08f, 0.38f),
                        Vec3(side * 0.12f + k * 0.11f, -1.10f, 0.54f),
                    ),
                    radii = listOf(0.042f, 0.008f),
                    colors = listOf(stoneGray, antlerBone),
                    sides = 4,
                )
            }
        }.buildGpuMesh()

        // Heavy articulated root legs: pivot at hip (0, 0, 0), flat sole EXACTLY at y = -BRUTE_LEG_HIP_Y (-0.78f)!
        fun buildBruteLeg(side: Float) = LowPolyBuilder().apply {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0.0f, 0.0f),
                    Vec3(side * 0.04f, -0.38f, 0.04f),
                    Vec3(side * 0.04f, -0.72f, 0.04f),
                ),
                radii = listOf(0.22f, 0.18f, 0.23f),
                colors = listOf(barkMid, barkDark, stoneGray),
                sides = 6,
                radialJitter = 0.10f,
                seed = if (side < 0) 93 else 97,
            )
            addBeveledPlate(
                center = Vec3(side * 0.04f, -0.73f, 0.09f),
                widthBottom = 0.38f, widthTop = 0.28f,
                depthBottom = 0.44f, depthTop = 0.32f,
                height = 0.10f, bevel = 0.02f,
                color = mossGreen,
            )
        }.buildGpuMesh()

        return MonsterMeshes(
            body = body,
            head = head,
            leftLimb = buildClubArm(-1f),
            rightLimb = buildClubArm(1f),
            leftBackLimb = buildBruteLeg(-1f),
            rightBackLimb = buildBruteLeg(1f),
        )
    }

    /**
     * Espectro de Espinhos — regal hovering dark-fantasy reaper with layered tattered shroud,
     * golden soul lantern heart, bone death-mask, twin curved horns, scythe arms,
     * articulated billowing lower wisps, and spinning spiked halo.
     */
    private fun buildWraith(): MonsterMeshes {
        val shroudDark = Rgb.fromHex(0x161923)
        val shroudMid = Rgb.fromHex(0x2F2B46)
        val shroudTrim = Rgb.fromHex(0x52456E)
        val bonePale = Rgb.fromHex(0xE2DACA)
        val soulGold = Rgb.fromHex(0xFFBE4F)
        val bladeSteel = Rgb.fromHex(0x98AFC4)

        val body = LowPolyBuilder().apply {
            addLathe(
                rings = listOf(
                    LatheRing(0.32f, 0.50f, 0.42f, shroudDark, capBulge = -0.10f),
                    LatheRing(0.76f, 0.40f, 0.34f, shroudMid),
                    LatheRing(1.22f, 0.30f, 0.24f, shroudDark),
                    LatheRing(1.60f, 0.44f, 0.34f, shroudTrim),
                    LatheRing(1.80f, 0.25f, 0.20f, shroudDark, capBulge = 0.04f),
                ),
                sides = 8,
                radialJitter = 0.12f,
                seed = 161,
            )
            // Glowing gilded lantern heart & spine bone crest
            addDiamond(Vec3(0f, 1.00f, 0.33f), 0.13f, 0.24f, soulGold, 6)
            addDiamond(Vec3(0f, 1.46f, -0.28f), 0.14f, 0.32f, bonePale, 4)
            for (side in listOf(-1f, 1f)) {
                addBeveledPlate(
                    center = Vec3(side * 0.48f, 1.58f, 0.04f),
                    widthBottom = 0.24f, widthTop = 0.10f,
                    depthBottom = 0.30f, depthTop = 0.16f,
                    height = 0.30f, bevel = 0.025f,
                    color = shroudTrim,
                    tiltX = 0.18f,
                )
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.48f, 1.68f, 0.02f), Vec3(side * 0.70f, 2.08f, -0.14f)),
                    radii = listOf(0.058f, 0.008f),
                    colors = listOf(bonePale, soulGold),
                    sides = 4,
                )
            }
        }.buildGpuMesh()

        val head = LowPolyBuilder().apply {
            addDisplacedIcosphere(
                center = Vec3(0f, 0.14f, -0.04f),
                rx = 0.29f, ry = 0.31f, rz = 0.32f,
                subdivisions = 1,
                baseColor = shroudDark,
                topColor = shroudTrim,
                noiseAmount = 0.14f,
                seed = 171,
            )
            addBeveledPlate(
                center = Vec3(0f, 0.10f, 0.24f),
                widthBottom = 0.16f, widthTop = 0.28f,
                depthBottom = 0.08f, depthTop = 0.11f,
                height = 0.34f, bevel = 0.025f,
                color = bonePale,
                tiltX = 0.12f,
            )
            for (side in listOf(-1f, 1f)) {
                addDiamond(Vec3(side * 0.075f, 0.15f, 0.30f), 0.036f, 0.044f, soulGold, 4)
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(side * 0.17f, 0.28f, 0.04f),
                        Vec3(side * 0.36f, 0.52f, -0.14f),
                        Vec3(side * 0.26f, 0.78f, -0.28f),
                    ),
                    radii = listOf(0.056f, 0.036f, 0.010f),
                    colors = listOf(shroudTrim, bonePale, soulGold),
                    sides = 4,
                )
            }
        }.buildGpuMesh()

        fun buildScytheArm(side: Float) = LowPolyBuilder().apply {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(side * 0.22f, -0.34f, 0.18f),
                    Vec3(side * 0.12f, -0.58f, 0.46f),
                ),
                radii = listOf(0.115f, 0.082f, 0.056f),
                colors = listOf(shroudTrim, shroudDark, bonePale),
                sides = 4,
            )
            addTubeAlongPoints(
                points = listOf(
                    Vec3(side * 0.12f, -0.56f, 0.42f),
                    Vec3(side * 0.02f, -0.60f, 0.90f),
                    Vec3(-side * 0.18f, -0.76f, 1.24f),
                ),
                radii = listOf(0.064f, 0.050f, 0.008f),
                colors = listOf(bonePale, bladeSteel, bladeSteel.scale(1.15f)),
                sides = 3,
            )
        }.buildGpuMesh()

        // Billowing floating spectral robe tendrils animated separately so lower silhouette feels alive
        fun buildWispTendril(side: Float) = LowPolyBuilder().apply {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(side * 0.08f, -0.24f, -0.10f),
                    Vec3(side * 0.04f, -0.44f, -0.22f),
                ),
                radii = listOf(0.18f, 0.11f, 0.015f),
                colors = listOf(shroudMid, shroudDark, soulGold.scale(0.65f)),
                sides = 4,
            )
        }.buildGpuMesh()

        val halo = LowPolyBuilder().apply {
            val count = 8
            val r = 0.64f
            val twoPi = (2.0 * PI).toFloat()
            for (i in 0 until count) {
                val ang = (i.toFloat() / count) * twoPi
                val p = Vec3(cos(ang) * r, sin(ang) * r, 0f)
                val out = Vec3(cos(ang) * (r + 0.20f), sin(ang) * (r + 0.20f), 0f)
                addTubeAlongPoints(
                    points = listOf(p, out),
                    radii = listOf(0.034f, 0.006f),
                    colors = listOf(soulGold, bonePale),
                    sides = 4,
                )
            }
        }.buildGpuMesh()

        return MonsterMeshes(
            body = body,
            head = head,
            leftLimb = buildScytheArm(-1f),
            rightLimb = buildScytheArm(1f),
            leftBackLimb = buildWispTendril(-1f),
            rightBackLimb = buildWispTendril(1f),
            accent = halo,
        )
    }

    /**
     * Caranguejo de Cristal — armored subterranean crystal crustacean with scalloped shell dome,
     * jagged amethyst & cyan crystal spires, giant serrated pincers, 6 jointed legs, and stinger tail.
     */
    private fun buildCaveCrawler(): MonsterMeshes {
        val shellDark = Rgb.fromHex(0x1B263B)
        val shellMid = Rgb.fromHex(0x2F4858)
        val shellRim = Rgb.fromHex(0x4C7B8A)
        val crystalCyan = Rgb.fromHex(0x4CE8FF)
        val crystalViolet = Rgb.fromHex(0xA46CFF)
        val clawIvory = Rgb.fromHex(0xD2F4FF)

        val body = LowPolyBuilder().apply {
            // Wide dome carapace sculpted via elliptical lathe
            addLathe(
                rings = listOf(
                    LatheRing(0.46f, 0.72f, 0.54f, shellDark, capBulge = -0.05f),
                    LatheRing(0.64f, 0.88f, 0.68f, shellMid),
                    LatheRing(0.86f, 0.74f, 0.56f, shellRim),
                    LatheRing(1.00f, 0.42f, 0.34f, shellDark, capBulge = 0.08f),
                ),
                sides = 8,
                radialJitter = 0.11f,
                seed = 311,
            )
            // Lower armored sternum plates
            addBeveledPlate(
                center = Vec3(0f, 0.54f, 0.52f),
                widthBottom = 0.72f, widthTop = 0.90f,
                depthBottom = 0.18f, depthTop = 0.24f,
                height = 0.22f, bevel = 0.03f,
                color = shellDark,
                tiltX = 0.20f,
            )
            // Glowing subterranean crystal cluster erupting from the carapace
            val spireSpecs = listOf(
                Triple(Vec3(0f, 0.96f, -0.08f), Vec3(0f, 1.56f, -0.26f), crystalCyan),
                Triple(Vec3(-0.34f, 0.86f, -0.14f), Vec3(-0.56f, 1.40f, -0.32f), crystalViolet),
                Triple(Vec3(0.34f, 0.86f, -0.14f), Vec3(0.56f, 1.40f, -0.32f), crystalViolet),
                Triple(Vec3(-0.22f, 0.88f, 0.20f), Vec3(-0.34f, 1.24f, 0.12f), crystalCyan),
                Triple(Vec3(0.22f, 0.88f, 0.20f), Vec3(0.34f, 1.24f, 0.12f), crystalCyan),
                Triple(Vec3(0f, 0.78f, -0.44f), Vec3(0f, 1.18f, -0.68f), crystalViolet),
            )
            for ((p0, p1, tipCol) in spireSpecs) {
                addTubeAlongPoints(
                    points = listOf(p0, p1),
                    radii = listOf(0.11f, 0.014f),
                    colors = listOf(shellRim, tipCol),
                    sides = 5,
                )
            }
            // Central pulsing core crystal gem on chest
            addDiamond(Vec3(0f, 0.66f, 0.64f), 0.11f, 0.14f, crystalCyan, 5)
            // Side rim armor ridges
            for (side in listOf(-1f, 1f)) {
                addBeveledPlate(
                    center = Vec3(side * 0.68f, 0.66f, 0.02f),
                    widthBottom = 0.22f, widthTop = 0.12f,
                    depthBottom = 0.68f, depthTop = 0.50f,
                    height = 0.20f, bevel = 0.025f,
                    color = shellRim,
                    tiltX = 0.0f,
                )
            }
        }.buildGpuMesh()

        val head = LowPolyBuilder().apply {
            // Wide crustacean brow shield & mandibles
            addBeveledPlate(
                center = Vec3(0f, 0.04f, 0.14f),
                widthBottom = 0.56f, widthTop = 0.68f,
                depthBottom = 0.22f, depthTop = 0.26f,
                height = 0.24f, bevel = 0.03f,
                color = shellMid,
                tiltX = 0.14f,
            )
            for (side in listOf(-1f, 1f)) {
                // Stalked glowing turquoise eyes
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.18f, 0.14f, 0.20f), Vec3(side * 0.24f, 0.28f, 0.30f)),
                    radii = listOf(0.036f, 0.028f),
                    colors = listOf(shellDark, shellRim),
                    sides = 5,
                )
                addDiamond(Vec3(side * 0.24f, 0.30f, 0.33f), 0.056f, 0.056f, crystalCyan, 4)
                // Twin curved serrated mandibles
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(side * 0.14f, -0.05f, 0.26f),
                        Vec3(side * 0.18f, -0.10f, 0.44f),
                        Vec3(side * 0.05f, -0.12f, 0.50f),
                    ),
                    radii = listOf(0.044f, 0.034f, 0.008f),
                    colors = listOf(shellRim, clawIvory, crystalCyan),
                    sides = 4,
                )
                // Swept glowing antennae whiskers
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(side * 0.28f, 0.08f, 0.24f),
                        Vec3(side * 0.56f, 0.24f, 0.40f),
                        Vec3(side * 0.72f, 0.42f, 0.32f),
                    ),
                    radii = listOf(0.022f, 0.014f, 0.005f),
                    colors = listOf(crystalViolet, crystalCyan, clawIvory),
                    sides = 4,
                )
            }
        }.buildGpuMesh()

        fun buildPincerArm(side: Float) = LowPolyBuilder().apply {
            // Segmented muscular arm leading to massive crystal claw
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(side * 0.30f, -0.06f, 0.28f),
                    Vec3(side * 0.24f, -0.08f, 0.64f),
                ),
                radii = listOf(0.14f, 0.13f, 0.18f),
                colors = listOf(shellDark, shellMid, shellRim),
                sides = 6,
            )
            // Broad outer pincer shell
            addDisplacedIcosphere(
                center = Vec3(side * 0.20f, -0.06f, 0.78f),
                rx = 0.24f, ry = 0.19f, rz = 0.30f,
                subdivisions = 1,
                baseColor = shellMid,
                topColor = crystalCyan,
                noiseAmount = 0.14f,
                seed = if (side < 0) 321 else 329,
            )
            // Upper & lower crystal scissor blades
            addTubeAlongPoints(
                points = listOf(
                    Vec3(side * 0.18f, 0.04f, 0.90f),
                    Vec3(side * 0.04f, 0.10f, 1.24f),
                    Vec3(-side * 0.08f, 0.05f, 1.38f),
                ),
                radii = listOf(0.095f, 0.062f, 0.010f),
                colors = listOf(shellRim, crystalCyan, clawIvory),
                sides = 4,
            )
            addTubeAlongPoints(
                points = listOf(
                    Vec3(side * 0.20f, -0.14f, 0.90f),
                    Vec3(side * 0.06f, -0.16f, 1.18f),
                    Vec3(-side * 0.06f, -0.12f, 1.30f),
                ),
                radii = listOf(0.072f, 0.046f, 0.008f),
                colors = listOf(crystalViolet, crystalCyan, clawIvory),
                sides = 4,
            )
        }.buildGpuMesh()

        // Three jointed spider-crab legs per side resting flush on y = -CRAWLER_LEG_HIP_Y (-0.62f)!
        fun buildCrawlerLegSet(side: Float) = LowPolyBuilder().apply {
            val zOffsets = listOf(0.28f, -0.04f, -0.34f)
            val flares = listOf(0.56f, 0.68f, 0.56f)
            for (idx in zOffsets.indices) {
                val z0 = zOffsets[idx]
                val flare = flares[idx]
                val zEnd = z0 + (if (idx == 0) 0.18f else if (idx == 2) -0.18f else 0f)
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(0f, 0f, z0),
                        Vec3(side * flare * 0.58f, 0.26f, z0 + (zEnd - z0) * 0.45f),
                        Vec3(side * flare * 0.92f, -0.26f, zEnd),
                        Vec3(side * flare * 0.80f, -CRAWLER_LEG_HIP_Y, zEnd),
                    ),
                    radii = listOf(0.088f, 0.070f, 0.048f, 0.022f),
                    colors = listOf(shellDark, shellRim, shellMid, crystalCyan),
                    sides = 5,
                )
            }
        }.buildGpuMesh()

        val tail = LowPolyBuilder().apply {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(0f, 0.26f, -0.36f),
                    Vec3(0f, 0.66f, -0.52f),
                    Vec3(0f, 0.98f, -0.28f),
                    Vec3(0f, 1.06f, 0.04f),
                ),
                radii = listOf(0.16f, 0.13f, 0.10f, 0.075f, 0.016f),
                colors = listOf(shellDark, shellMid, shellRim, crystalViolet, crystalCyan),
                sides = 6,
            )
            addDiamond(Vec3(0f, 1.07f, 0.06f), 0.065f, 0.14f, crystalCyan, 4)
        }.buildGpuMesh()

        return MonsterMeshes(
            body = body,
            head = head,
            leftLimb = buildPincerArm(-1f),
            rightLimb = buildPincerArm(1f),
            leftBackLimb = buildCrawlerLegSet(-1f),
            rightBackLimb = buildCrawlerLegSet(1f),
            tail = tail,
        )
    }

    /**
     * Golem de Obsidiana — towering subterranean volcanic-obsidian titan with glowing teal crystal
     * veins, floating angular stalagmite crown head, boulder gauntlets, pillar legs, and orbiting rune ring.
     */
    private fun buildStoneGolem(): MonsterMeshes {
        val obsDark = Rgb.fromHex(0x161922)
        val obsMid = Rgb.fromHex(0x282E3D)
        val obsEdge = Rgb.fromHex(0x414B63)
        val veinTeal = Rgb.fromHex(0x38F2D6)
        val veinPurple = Rgb.fromHex(0x9D6CFF)

        val body = LowPolyBuilder().apply {
            addLathe(
                rings = listOf(
                    LatheRing(0.80f, 0.48f, 0.36f, obsDark),
                    LatheRing(1.06f, 0.42f, 0.34f, obsMid),
                    LatheRing(1.44f, 0.68f, 0.50f, obsDark),
                    LatheRing(1.86f, 0.84f, 0.58f, obsMid),
                    LatheRing(2.14f, 0.54f, 0.38f, obsEdge, capBulge = 0.08f),
                ),
                sides = 7,
                radialJitter = 0.14f,
                seed = 401,
            )
            // Giant glowing cavern rune core embedded in carved obsidian chest
            addBeveledPlate(
                center = Vec3(0f, 1.56f, 0.48f),
                widthBottom = 0.68f, widthTop = 0.98f,
                depthBottom = 0.16f, depthTop = 0.22f,
                height = 0.52f, bevel = 0.04f,
                color = obsEdge,
                tiltX = 0.12f,
            )
            addDiamond(Vec3(0f, 1.54f, 0.58f), 0.20f, 0.30f, veinTeal, 6)
            // Faceted stalagmite shoulder monoliths
            for (side in listOf(-1f, 1f)) {
                addDisplacedIcosphere(
                    center = Vec3(side * 0.78f, 1.88f, -0.04f),
                    rx = 0.42f, ry = 0.36f, rz = 0.40f,
                    subdivisions = 1,
                    baseColor = obsDark,
                    topColor = obsEdge,
                    noiseAmount = 0.22f,
                    seed = if (side < 0) 419 else 431,
                )
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.76f, 2.08f, -0.06f), Vec3(side * 1.02f, 2.66f, -0.18f)),
                    radii = listOf(0.14f, 0.016f),
                    colors = listOf(obsMid, veinTeal),
                    sides = 5,
                )
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.56f, 2.08f, -0.22f), Vec3(side * 0.68f, 2.48f, -0.40f)),
                    radii = listOf(0.095f, 0.012f),
                    colors = listOf(obsDark, veinPurple),
                    sides = 4,
                )
                // Glowing chest veins along ribs
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.22f, 1.50f, 0.52f), Vec3(side * 0.54f, 1.24f, 0.42f)),
                    radii = listOf(0.032f, 0.016f),
                    colors = listOf(veinTeal, veinPurple),
                    sides = 4,
                )
            }
            // Pelvis kilt plate
            addBeveledPlate(
                center = Vec3(0f, 0.80f, 0.34f),
                widthBottom = 0.36f, widthTop = 0.62f,
                depthBottom = 0.12f, depthTop = 0.14f,
                height = 0.34f, bevel = 0.03f,
                color = obsEdge,
                tiltX = -0.08f,
            )
        }.buildGpuMesh()

        val head = LowPolyBuilder().apply {
            // Angular floating basalt monolith helm with glowing cyclops rune eye
            addLathe(
                rings = listOf(
                    LatheRing(0.02f, 0.22f, 0.20f, obsDark),
                    LatheRing(0.24f, 0.32f, 0.28f, obsMid),
                    LatheRing(0.46f, 0.26f, 0.24f, obsEdge, capBulge = 0.06f),
                ),
                sides = 6,
                radialJitter = 0.12f,
                seed = 443,
            )
            // Glowing cyclops rune visor diamond
            addDiamond(Vec3(0f, 0.22f, 0.30f), 0.11f, 0.09f, veinTeal, 4)
            // Crown crystal horns
            for (side in listOf(-1f, 0f, 1f)) {
                val h = if (side == 0f) 0.78f else 0.64f
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.16f, 0.40f, -0.02f), Vec3(side * 0.26f, h, -0.08f)),
                    radii = listOf(0.068f, 0.012f),
                    colors = listOf(obsEdge, if (side == 0f) veinTeal else veinPurple),
                    sides = 4,
                )
            }
        }.buildGpuMesh()

        fun buildGolemArm(side: Float) = LowPolyBuilder().apply {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(side * 0.18f, -0.48f, 0.06f),
                    Vec3(side * 0.16f, -1.04f, 0.22f),
                ),
                radii = listOf(0.19f, 0.26f, 0.34f),
                colors = listOf(obsDark, obsMid, obsEdge),
                sides = 6,
                radialJitter = 0.14f,
                seed = if (side < 0) 457 else 463,
            )
            // Heavy faceted obsidian hammer-fist with glowing crystal knuckles
            addDisplacedIcosphere(
                center = Vec3(side * 0.16f, -1.14f, 0.26f),
                rx = 0.30f, ry = 0.24f, rz = 0.32f,
                subdivisions = 1,
                baseColor = obsDark,
                topColor = veinTeal.mix(obsEdge, 0.55f),
                noiseAmount = 0.22f,
                seed = if (side < 0) 479 else 487,
            )
            for (k in -1..1) {
                addDiamond(Vec3(side * 0.16f + k * 0.12f, -1.14f, 0.52f), 0.055f, 0.09f, if (k == 0) veinTeal else veinPurple, 4)
            }
        }.buildGpuMesh()

        // Heavy basalt pillar legs: pivot at hip (0, 0, 0), sole flush on y = -GOLEM_LEG_HIP_Y (-0.82f)
        fun buildGolemLeg(side: Float) = LowPolyBuilder().apply {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(side * 0.04f, -0.40f, 0.04f),
                    Vec3(side * 0.04f, -0.75f, 0.06f),
                ),
                radii = listOf(0.24f, 0.21f, 0.26f),
                colors = listOf(obsMid, obsDark, obsEdge),
                sides = 6,
                radialJitter = 0.10f,
                seed = if (side < 0) 491 else 499,
            )
            addBeveledPlate(
                center = Vec3(side * 0.04f, -0.77f, 0.10f),
                widthBottom = 0.42f, widthTop = 0.30f,
                depthBottom = 0.48f, depthTop = 0.34f,
                height = 0.10f, bevel = 0.025f,
                color = obsEdge,
            )
            addDiamond(Vec3(side * 0.04f, -0.36f, 0.22f), 0.055f, 0.10f, veinTeal, 4)
        }.buildGpuMesh()

        // Floating runic crystal halo orbiting behind the golem's shoulders
        val halo = LowPolyBuilder().apply {
            val count = 6
            val r = 0.88f
            val twoPi = (2.0 * PI).toFloat()
            for (i in 0 until count) {
                val ang = (i.toFloat() / count) * twoPi
                val c = if (i % 2 == 0) veinTeal else veinPurple
                addDiamond(Vec3(cos(ang) * r, sin(ang) * r, 0f), 0.08f, 0.18f, c, 4)
            }
        }.buildGpuMesh()

        return MonsterMeshes(
            body = body,
            head = head,
            leftLimb = buildGolemArm(-1f),
            rightLimb = buildGolemArm(1f),
            leftBackLimb = buildGolemLeg(-1f),
            rightBackLimb = buildGolemLeg(1f),
            accent = halo,
        )
    }

    /**
     * Morcego Abissal — hovering giant subterranean gargoyle-bat with huge scalloped wings,
     * horned skull, glowing magenta eyes, hanging clawed talons, and barbed whip-tail.
     */
    private fun buildAbyssalBat(): MonsterMeshes {
        val furDark = Rgb.fromHex(0x1C142B)
        val furMid = Rgb.fromHex(0x36224F)
        val membrane = Rgb.fromHex(0x522659)
        val membraneEdge = Rgb.fromHex(0x8E3B78)
        val bone = Rgb.fromHex(0xDDD0C8)
        val eyeGlow = Rgb.fromHex(0xFF427E)

        val body = LowPolyBuilder().apply {
            addLathe(
                rings = listOf(
                    LatheRing(0.08f, 0.20f, 0.18f, furDark),
                    LatheRing(0.38f, 0.30f, 0.26f, furMid),
                    LatheRing(0.76f, 0.36f, 0.30f, furDark),
                    LatheRing(1.06f, 0.24f, 0.22f, furMid, capBulge = 0.06f),
                ),
                sides = 7,
                radialJitter = 0.08f,
                seed = 509,
            )
            // Glowing ruby-magenta chest core & rib fur ridge
            addDiamond(Vec3(0f, 0.68f, 0.29f), 0.11f, 0.16f, eyeGlow, 5)
            for (side in listOf(-1f, 1f)) {
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.24f, 0.88f, 0.16f), Vec3(side * 0.42f, 1.06f, -0.06f)),
                    radii = listOf(0.075f, 0.015f),
                    colors = listOf(furMid, membraneEdge),
                    sides = 4,
                )
            }
        }.buildGpuMesh()

        val head = LowPolyBuilder().apply {
            addDisplacedIcosphere(
                center = Vec3(0f, 0.12f, 0.08f),
                rx = 0.24f, ry = 0.21f, rz = 0.25f,
                subdivisions = 1,
                baseColor = furDark,
                topColor = furMid,
                noiseAmount = 0.10f,
                seed = 521,
            )
            // Fierce upturned bat snout & nostrils
            addTubeAlongPoints(
                points = listOf(Vec3(0f, 0.08f, 0.22f), Vec3(0f, 0.06f, 0.44f)),
                radii = listOf(0.11f, 0.062f),
                colors = listOf(furMid, furDark),
                sides = 5,
            )
            for (side in listOf(-1f, 1f)) {
                // Tall flared sonar ears
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(side * 0.14f, 0.24f, 0.02f),
                        Vec3(side * 0.30f, 0.58f, -0.06f),
                        Vec3(side * 0.26f, 0.72f, -0.10f),
                    ),
                    radii = listOf(0.085f, 0.056f, 0.010f),
                    colors = listOf(furDark, membraneEdge, bone),
                    sides = 4,
                )
                // Glowing predatory magenta eyes & sharp fangs
                addDiamond(Vec3(side * 0.105f, 0.14f, 0.26f), 0.046f, 0.042f, eyeGlow, 4)
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.055f, 0.04f, 0.38f), Vec3(side * 0.050f, -0.08f, 0.40f)),
                    radii = listOf(0.016f, 0.004f),
                    colors = listOf(bone, bone),
                    sides = 3,
                )
            }
        }.buildGpuMesh()

        // Huge sculpted scalloped leathery bat wings!
        fun buildBatWing(side: Float) = LowPolyBuilder().apply {
            val shoulder = Vec3(0f, 0f, 0f)
            val elbow = Vec3(side * 0.62f, 0.34f, -0.08f)
            val wrist = Vec3(side * 1.18f, 0.74f, 0.08f)
            val tip1 = Vec3(side * 1.88f, 0.46f, -0.16f)
            val tip2 = Vec3(side * 1.56f, -0.14f, -0.22f)
            val tip3 = Vec3(side * 1.04f, -0.34f, -0.18f)
            val baseRoot = Vec3(side * 0.12f, -0.44f, -0.06f)

            // Leading bone arm spar
            addTubeAlongPoints(
                points = listOf(shoulder, elbow, wrist, tip1),
                radii = listOf(0.068f, 0.055f, 0.046f, 0.014f),
                colors = listOf(furMid, bone.scale(0.85f), bone, membraneEdge),
                sides = 5,
            )
            // Wrist hook claw
            addTubeAlongPoints(
                points = listOf(wrist, wrist + Vec3(side * 0.06f, 0.22f, 0.16f)),
                radii = listOf(0.032f, 0.006f),
                colors = listOf(bone, eyeGlow),
                sides = 3,
            )
            // Wing finger spars
            addTubeAlongPoints(points = listOf(wrist, tip2), radii = listOf(0.028f, 0.008f), colors = listOf(bone.scale(0.8f), membraneEdge), sides = 4)
            addTubeAlongPoints(points = listOf(wrist, tip3), radii = listOf(0.026f, 0.008f), colors = listOf(bone.scale(0.8f), membraneEdge), sides = 4)

            // Double-sided scalloped wing membrane triangles so wings render richly from every camera angle!
            val tris = listOf(
                Triple(shoulder, elbow, baseRoot),
                Triple(elbow, wrist, tip3),
                Triple(elbow, tip3, baseRoot),
                Triple(wrist, tip1, tip2),
                Triple(wrist, tip2, tip3),
            )
            for ((a, b, c) in tris) {
                addTri(a, b, c, membrane, colorJitter = 0.04f)
                addTri(a, c, b, membraneEdge.scale(0.88f), colorJitter = 0.04f)
            }
        }.buildGpuMesh()

        fun buildBatTalon(side: Float) = LowPolyBuilder().apply {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(side * 0.06f, -0.24f, -0.06f),
                    Vec3(side * 0.04f, -0.44f, 0.08f),
                ),
                radii = listOf(0.065f, 0.044f, 0.026f),
                colors = listOf(furDark, furMid, bone),
                sides = 4,
            )
            for (c in -1..1) {
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.04f + c * 0.032f, -0.44f, 0.08f), Vec3(side * 0.04f + c * 0.044f, -0.56f, 0.16f)),
                    radii = listOf(0.015f, 0.003f),
                    colors = listOf(bone, eyeGlow),
                    sides = 3,
                )
            }
        }.buildGpuMesh()

        val tail = LowPolyBuilder().apply {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(0f, -0.14f, -0.34f),
                    Vec3(0f, -0.06f, -0.68f),
                    Vec3(0f, 0.16f, -0.96f),
                ),
                radii = listOf(0.062f, 0.044f, 0.028f, 0.010f),
                colors = listOf(furDark, furMid, membraneEdge, eyeGlow),
                sides = 5,
            )
            addDiamond(Vec3(0f, 0.18f, -1.00f), 0.075f, 0.15f, eyeGlow, 4)
        }.buildGpuMesh()

        return MonsterMeshes(
            body = body,
            head = head,
            leftLimb = buildBatWing(-1f),
            rightLimb = buildBatWing(1f),
            leftBackLimb = buildBatTalon(-1f),
            rightBackLimb = buildBatTalon(1f),
            tail = tail,
        )
    }

    /**
     * Articulated low-poly giant combat frog:
     * - FROG_AGILE (isArcane = false): emerald-lime sprinter frog with wind dorsal fins & sleek legs
     * - FROG_MAGIC_RES (isArcane = true): deep indigo-teal armored mystic frog with glowing arcane runes & floating halo
     */
    private fun buildFrog(isArcane: Boolean): MonsterMeshes {
        val skinMain = if (isArcane) Rgb.fromHex(0x2F4775) else Rgb.fromHex(0x2EA654)
        val skinDark = if (isArcane) Rgb.fromHex(0x182542) else Rgb.fromHex(0x175E30)
        val belly = if (isArcane) Rgb.fromHex(0x88B4DB) else Rgb.fromHex(0xD2EE8C)
        val stripe = if (isArcane) Rgb.fromHex(0xB466FF) else Rgb.fromHex(0xFFE156)
        val eyeGlow = if (isArcane) Rgb.fromHex(0x66F0FF) else Rgb.fromHex(0xFF9F1C)
        val webColor = if (isArcane) Rgb.fromHex(0x4C79B8) else Rgb.fromHex(0x4CD97B)

        val body = LowPolyBuilder().apply {
            // Squat wide amphibian torso
            addLathe(
                rings = listOf(
                    LatheRing(-0.22f, 0.26f * 1.18f, 0.26f * 1.24f, belly),
                    LatheRing(-0.08f, 0.46f * 1.18f, 0.46f * 1.24f, belly),
                    LatheRing(0.12f, 0.50f * 1.18f, 0.50f * 1.24f, skinMain),
                    LatheRing(0.30f, 0.39f * 1.18f, 0.39f * 1.24f, skinDark),
                    LatheRing(0.40f, 0.24f * 1.18f, 0.24f * 1.24f, skinDark),
                ),
                sides = 9,
                center = Vec3(0f, FROG_HIP_Y + 0.08f, -0.05f),
            )
            // Dorsal racing / rune crest plates
            for (i in -1..1) {
                val hw = if (i == 0) 0.11f else 0.065f
                addBeveledPlate(
                    center = Vec3(i * 0.22f, FROG_HIP_Y + 0.38f, -0.10f - kotlin.math.abs(i) * 0.08f),
                    widthBottom = hw * 2f,
                    widthTop = hw * 1.85f,
                    depthBottom = 0.36f,
                    depthTop = 0.34f,
                    height = 0.11f,
                    bevel = 0.018f,
                    color = if (i == 0) stripe else skinDark,
                )
            }
            if (isArcane) {
                // Arcane crystal studs along the frog's back!
                addDiamond(Vec3(0f, FROG_HIP_Y + 0.52f, -0.16f), 0.11f, 0.20f, eyeGlow, 5)
                addDiamond(Vec3(-0.30f, FROG_HIP_Y + 0.36f, -0.22f), 0.075f, 0.15f, stripe, 4)
                addDiamond(Vec3(0.30f, FROG_HIP_Y + 0.36f, -0.22f), 0.075f, 0.15f, stripe, 4)
            } else {
                // Sleek wind-blade fins on Agile Frog
                for (s in listOf(-1f, 1f)) {
                    addTri(
                        Vec3(s * 0.28f, FROG_HIP_Y + 0.26f, 0.05f),
                        Vec3(s * 0.54f, FROG_HIP_Y + 0.52f, -0.44f),
                        Vec3(s * 0.26f, FROG_HIP_Y + 0.20f, -0.42f),
                        stripe,
                    )
                }
            }
        }.buildGpuMesh()

        val head = LowPolyBuilder().apply {
            // Wide expressive low-poly frog head + vocal sac
            addLathe(
                rings = listOf(
                    LatheRing(-0.16f, 0.24f * 1.38f, 0.24f * 1.05f, belly),
                    LatheRing(-0.02f, 0.38f * 1.38f, 0.38f * 1.05f, skinMain),
                    LatheRing(0.14f, 0.36f * 1.38f, 0.36f * 1.05f, skinMain),
                    LatheRing(0.24f, 0.22f * 1.38f, 0.22f * 1.05f, skinDark),
                ),
                sides = 8,
                center = Vec3(0f, 0.04f, 0.22f),
            )
            // Puffing vocal throat sac underneath chin
            addDisplacedIcosphere(
                center = Vec3(0f, -0.12f, 0.32f),
                rx = 0.20f,
                ry = 0.20f,
                rz = 0.20f,
                subdivisions = 1,
                baseColor = belly,
                noiseAmount = 0.075f,
            )
            // Wide frog brow smirk line
            addBeveledPlate(
                center = Vec3(0f, 0.01f, 0.54f),
                widthBottom = 0.64f,
                widthTop = 0.60f,
                depthBottom = 0.12f,
                depthTop = 0.10f,
                height = 0.044f,
                bevel = 0.008f,
                color = skinDark,
            )
            // Iconic bulging frog eye domes!
            for (s in listOf(-1f, 1f)) {
                addDisplacedIcosphere(
                    center = Vec3(s * 0.30f, 0.26f, 0.24f),
                    rx = 0.145f,
                    ry = 0.145f,
                    rz = 0.145f,
                    subdivisions = 1,
                    baseColor = skinDark,
                    noiseAmount = 0.055f,
                )
                addDiamond(Vec3(s * 0.31f, 0.27f, 0.36f), 0.082f, 0.082f, eyeGlow, 5)
                addDiamond(Vec3(s * 0.31f, 0.27f, 0.42f), 0.032f, 0.038f, Rgb.fromHex(0x101318), 4)
            }
            if (isArcane) {
                // Floating rune tiara gem between eyes
                addDiamond(Vec3(0f, 0.34f, 0.30f), 0.068f, 0.14f, stripe, 4)
            }
        }.buildGpuMesh()

        fun buildFrontLeg(side: Float) = LowPolyBuilder().apply {
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(side * 0.14f, -0.18f, 0.14f),
                    Vec3(side * 0.10f, -0.44f, 0.22f),
                ),
                radii = listOf(0.095f, 0.072f, 0.056f),
                colors = listOf(skinDark, skinMain, webColor),
                sides = 5,
            )
            // Webbed front toes grounded at y = -0.48
            for (t in -1..1) {
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(side * 0.10f, -0.45f, 0.22f),
                        Vec3(side * 0.10f + t * 0.085f, -0.48f, 0.40f),
                    ),
                    radii = listOf(0.026f, 0.010f),
                    colors = listOf(webColor, stripe),
                    sides = 4,
                )
            }
        }.buildGpuMesh()

        fun buildHindSpringLeg(side: Float) = LowPolyBuilder().apply {
            // Coiled powerful frog thigh folded outward -> springy lower leg -> wide webbed foot
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(side * 0.34f, 0.10f, -0.18f),
                    Vec3(side * 0.28f, -0.18f, -0.34f),
                    Vec3(side * 0.22f, -0.44f, -0.08f),
                ),
                radii = listOf(0.145f, 0.165f, 0.092f, 0.068f),
                colors = listOf(skinDark, skinMain, belly, webColor),
                sides = 6,
            )
            for (t in -1..1) {
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(side * 0.22f, -0.45f, -0.06f),
                        Vec3(side * 0.22f + t * 0.11f, -0.48f, 0.22f),
                    ),
                    radii = listOf(0.030f, 0.012f),
                    colors = listOf(webColor, stripe),
                    sides = 4,
                )
            }
        }.buildGpuMesh()

        val tail = LowPolyBuilder().apply {
            // Stubby rear ridge or curled glowing tongue crest
            addDiamond(Vec3(0f, 0.04f, -0.14f), 0.09f, 0.14f, if (isArcane) stripe else skinDark, 4)
        }.buildGpuMesh()

        val accentHalo = if (isArcane) {
            LowPolyBuilder().apply {
                // Protective rotating magic-resistance rune halo ring!
                val segs = 10
                val r = 0.78f
                for (i in 0 until segs) {
                    val a = (i / segs.toFloat()) * (2f * PI.toFloat())
                    addDiamond(
                        Vec3(cos(a) * r, 0.0f, sin(a) * r),
                        0.068f,
                        0.12f,
                        if (i % 2 == 0) eyeGlow else stripe,
                        4,
                    )
                }
            }.buildGpuMesh()
        } else null

        return MonsterMeshes(
            body = body,
            head = head,
            leftLimb = buildFrontLeg(-1f),
            rightLimb = buildFrontLeg(1f),
            leftBackLimb = buildHindSpringLeg(-1f),
            rightBackLimb = buildHindSpringLeg(1f),
            tail = tail,
            accent = accentHalo,
        )
    }

    /**
     * Training Boss: "Boneco de Palha" (Straw Dummy) — towering wooden cross-post with
     * lashed burlap torso, stitched sack head with glowing target rune & conical straw hat,
     * splayed straw cuffs/hem, bullseye chest plate, and a hovering emerald regeneration halo.
     */
    private fun buildStrawDummy(): MonsterMeshes {
        val woodDark = Rgb(0.32f, 0.21f, 0.12f)
        val woodMid = Rgb(0.47f, 0.32f, 0.18f)
        val woodLight = Rgb(0.60f, 0.43f, 0.24f)
        val burlapDark = Rgb(0.58f, 0.46f, 0.29f)
        val burlapMid = Rgb(0.72f, 0.59f, 0.38f)
        val burlapLight = Rgb(0.84f, 0.72f, 0.48f)
        val strawGold = Rgb(0.92f, 0.77f, 0.30f)
        val strawDark = Rgb(0.76f, 0.58f, 0.20f)
        val ropeBrown = Rgb(0.44f, 0.31f, 0.16f)
        val targetRed = Rgb(0.86f, 0.20f, 0.16f)
        val targetCream = Rgb(0.96f, 0.92f, 0.80f)
        val runeEmerald = Rgb(0.28f, 0.96f, 0.56f)
        val runeGold = Rgb(0.98f, 0.84f, 0.26f)
        val stitchDark = Rgb(0.20f, 0.14f, 0.10f)

        val body = LowPolyBuilder().apply {
            // Heavy stone/timber plinth base
            addLathe(
                rings = listOf(
                    LatheRing(0.00f, 0.62f, 0.62f, woodDark),
                    LatheRing(0.10f, 0.58f, 0.58f, woodMid),
                    LatheRing(0.16f, 0.38f, 0.38f, woodDark),
                    LatheRing(0.20f, 0.16f, 0.16f, woodMid),
                ),
                sides = 8,
                center = Vec3(0f, 0f, 0f),
            )
            // Vertical timber stake up through the torso
            addLathe(
                rings = listOf(
                    LatheRing(0.16f, 0.13f, 0.13f, woodDark),
                    LatheRing(0.68f, 0.12f, 0.12f, woodMid),
                    LatheRing(1.20f, 0.11f, 0.11f, woodLight),
                    LatheRing(1.88f, 0.09f, 0.09f, woodDark),
                ),
                sides = 6,
                center = Vec3(0f, 0f, 0f),
            )
            // Angled support struts at base
            for (i in 0 until 4) {
                val a = (i / 4f) * (2f * PI.toFloat()) + (PI.toFloat() / 4f)
                val sx = cos(a)
                val sz = sin(a)
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(sx * 0.48f, 0.10f, sz * 0.48f),
                        Vec3(sx * 0.10f, 0.56f, sz * 0.10f),
                    ),
                    radii = listOf(0.065f, 0.055f),
                    colors = listOf(woodDark, woodMid),
                    sides = 5,
                )
            }
            // Horizontal shoulder crossbar beam
            addTubeAlongPoints(
                points = listOf(Vec3(-0.98f, 1.56f, 0f), Vec3(0f, 1.58f, 0f), Vec3(0.98f, 1.56f, 0f)),
                radii = listOf(0.068f, 0.088f, 0.068f),
                colors = listOf(woodDark, woodMid, woodDark),
                sides = 6,
            )
            // Burlap torso sack cinched at the waist
            addLathe(
                rings = listOf(
                    LatheRing(0.66f, 0.30f, 0.30f, burlapDark),
                    LatheRing(0.76f, 0.40f, 0.40f, burlapMid),
                    LatheRing(0.94f, 0.31f, 0.31f, ropeBrown),
                    LatheRing(1.10f, 0.44f, 0.44f, burlapMid),
                    LatheRing(1.36f, 0.52f, 0.52f, burlapLight),
                    LatheRing(1.56f, 0.48f, 0.48f, burlapMid),
                    LatheRing(1.66f, 0.24f, 0.24f, ropeBrown),
                ),
                sides = 8,
                center = Vec3(0f, 0f, 0f),
            )
            // Waist rope belt & straw skirt flare
            addLathe(
                rings = listOf(
                    LatheRing(0.90f, 0.35f, 0.35f, ropeBrown),
                    LatheRing(0.97f, 0.36f, 0.36f, woodDark),
                ),
                sides = 8,
                center = Vec3(0f, 0f, 0f),
            )
            for (i in 0 until 12) {
                val a = (i / 12f) * (2f * PI.toFloat())
                val ox = cos(a)
                val oz = sin(a)
                val c = if (i % 2 == 0) strawGold else strawDark
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(ox * 0.26f, 0.72f, oz * 0.26f),
                        Vec3(ox * 0.46f, 0.46f, oz * 0.46f),
                    ),
                    radii = listOf(0.055f, 0.022f),
                    colors = listOf(strawDark, c),
                    sides = 4,
                )
            }
            // Front bullseye target shield mounted on chest
            addBeveledPlate(
                center = Vec3(0f, 1.32f, 0.50f),
                widthBottom = 0.50f,
                widthTop = 0.50f,
                depthBottom = 0.08f,
                depthTop = 0.08f,
                height = 0.50f,
                bevel = 0.05f,
                color = targetRed,
            )
            addBeveledPlate(
                center = Vec3(0f, 1.32f, 0.535f),
                widthBottom = 0.32f,
                widthTop = 0.32f,
                depthBottom = 0.04f,
                depthTop = 0.04f,
                height = 0.32f,
                bevel = 0.03f,
                color = targetCream,
            )
            addDiamond(Vec3(0f, 1.32f, 0.57f), 0.10f, 0.10f, targetRed, 6)
            // Back target emblem as well
            addBeveledPlate(
                center = Vec3(0f, 1.32f, -0.49f),
                widthBottom = 0.40f,
                widthTop = 0.40f,
                depthBottom = 0.06f,
                depthTop = 0.06f,
                height = 0.40f,
                bevel = 0.04f,
                color = targetRed,
            )
            addDiamond(Vec3(0f, 1.32f, -0.53f), 0.11f, 0.11f, targetCream, 4)
        }.buildGpuMesh()

        val head = LowPolyBuilder().apply {
            // Stuffed burlap sack head
            addLathe(
                rings = listOf(
                    LatheRing(-0.26f, 0.18f, 0.18f, ropeBrown),
                    LatheRing(-0.18f, 0.30f, 0.30f, burlapDark),
                    LatheRing(0.02f, 0.36f, 0.36f, burlapLight),
                    LatheRing(0.24f, 0.32f, 0.32f, burlapMid),
                    LatheRing(0.38f, 0.18f, 0.18f, burlapDark),
                ),
                sides = 8,
                center = Vec3(0f, 0f, 0f),
            )
            // Conical straw farmer hat with broad brim
            addLathe(
                rings = listOf(
                    LatheRing(0.24f, 0.72f, 0.72f, strawDark),
                    LatheRing(0.29f, 0.66f, 0.66f, strawGold),
                    LatheRing(0.34f, 0.38f, 0.38f, ropeBrown),
                    LatheRing(0.42f, 0.34f, 0.34f, strawGold),
                    LatheRing(0.68f, 0.14f, 0.14f, strawDark),
                    LatheRing(0.84f, 0.02f, 0.02f, strawGold),
                ),
                sides = 10,
                center = Vec3(0f, 0f, 0f),
            )
            // Glowing stitched eyes + stitched smile
            addDiamond(Vec3(-0.13f, 0.08f, 0.33f), 0.055f, 0.055f, runeEmerald, 4)
            addDiamond(Vec3(0.13f, 0.08f, 0.33f), 0.055f, 0.055f, runeEmerald, 4)
            addBeveledPlate(
                center = Vec3(0f, -0.07f, 0.32f),
                widthBottom = 0.24f,
                widthTop = 0.24f,
                depthBottom = 0.04f,
                depthTop = 0.04f,
                height = 0.045f,
                bevel = 0.01f,
                color = stitchDark,
            )
            // Cheek straw tufts peeking below brim
            for (side in listOf(-1f, 1f)) {
                addTubeAlongPoints(
                    points = listOf(Vec3(side * 0.24f, 0.18f, 0.08f), Vec3(side * 0.44f, 0.06f, 0.16f)),
                    radii = listOf(0.045f, 0.016f),
                    colors = listOf(strawDark, strawGold),
                    sides = 4,
                )
            }
        }.buildGpuMesh()

        fun buildStrawArm(side: Float): GpuMesh = LowPolyBuilder().apply {
            // Draped sleeve along arm
            addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0.02f, 0f),
                    Vec3(side * 0.26f, -0.06f, 0f),
                    Vec3(side * 0.46f, -0.14f, 0.02f),
                ),
                radii = listOf(0.14f, 0.12f, 0.09f),
                colors = listOf(burlapLight, burlapMid, ropeBrown),
                sides = 6,
            )
            // Bursting straw hand tuft
            for (i in 0 until 6) {
                val a = (i / 6f) * (2f * PI.toFloat())
                val ox = cos(a) * 0.09f
                val oy = sin(a) * 0.09f
                addTubeAlongPoints(
                    points = listOf(
                        Vec3(side * 0.45f, -0.14f, 0.02f),
                        Vec3(side * 0.66f, -0.18f + oy, 0.02f + ox),
                    ),
                    radii = listOf(0.036f, 0.012f),
                    colors = listOf(strawDark, if (i % 2 == 0) strawGold else strawDark),
                    sides = 4,
                )
            }
        }.buildGpuMesh()

        val emptyMesh = LowPolyBuilder().buildGpuMesh()

        val regenHalo = LowPolyBuilder().apply {
            val segs = 12
            val r = 0.62f
            for (i in 0 until segs) {
                val a = (i / segs.toFloat()) * (2f * PI.toFloat())
                addDiamond(
                    Vec3(cos(a) * r, 0f, sin(a) * r),
                    0.062f,
                    0.12f,
                    if (i % 2 == 0) runeEmerald else runeGold,
                    4,
                )
            }
        }.buildGpuMesh()

        return MonsterMeshes(
            body = body,
            head = head,
            leftLimb = buildStrawArm(-1f),
            rightLimb = buildStrawArm(1f),
            leftBackLimb = emptyMesh,
            rightBackLimb = emptyMesh,
            tail = emptyMesh,
            accent = regenHalo,
        )
    }
}

