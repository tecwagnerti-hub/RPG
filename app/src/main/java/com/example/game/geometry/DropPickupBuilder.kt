package com.example.game.geometry

import com.example.game.math.Rgb
import com.example.game.math.Vec3
import com.example.game.world.WorldZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class DropKind {
    ICE_GLAND,
    WEAPON,
    POTION,
    ETHER,
    SHADOW_FANG,
    GLACIAL_CLAW,
    SPECTRAL_SHARD,
    ASH_PLATE,
    COIN,
    KEY,
    HEART,
}

/**
 * Physical 3D pickup resting or bouncing on the ground after a monster dissolves
 * or a treasure chest bursts open. Collectible via action button OR direct tap!
 */
data class GroundDropEntity(
    val id: Int,
    val zone: WorldZone,
    val kind: DropKind,
    val itemId: String?,
    val coinsAmount: Int = 0,
    val label: String,
    val isEquipment: Boolean = false,
    val isIceGland: Boolean = false,
    var pos: Vec3,
    var vel: Vec3,
    val targetGroundY: Float = 0.0f,
    var landed: Boolean = false,
    var age: Float = 0f,
    var collected: Boolean = false,
)

class DropMeshes(
    val iceGland: GpuMesh,
    val weapon: GpuMesh,
    val potion: GpuMesh,
    val ether: GpuMesh,
    val shadowFang: GpuMesh,
    val glacialClaw: GpuMesh,
    val spectralShard: GpuMesh,
    val ashPlate: GpuMesh,
    val coin: GpuMesh,
    val key: GpuMesh,
    val heart: GpuMesh,
    val haloRing: GpuMesh,
) {
    fun release() {
        iceGland.release()
        weapon.release()
        potion.release()
        ether.release()
        shadowFang.release()
        glacialClaw.release()
        spectralShard.release()
        ashPlate.release()
        coin.release()
        key.release()
        heart.release()
        haloRing.release()
    }

    fun meshFor(kind: DropKind): GpuMesh = when (kind) {
        DropKind.ICE_GLAND -> iceGland
        DropKind.WEAPON -> weapon
        DropKind.POTION -> potion
        DropKind.ETHER -> ether
        DropKind.SHADOW_FANG -> shadowFang
        DropKind.GLACIAL_CLAW -> glacialClaw
        DropKind.SPECTRAL_SHARD -> spectralShard
        DropKind.ASH_PLATE -> ashPlate
        DropKind.COIN -> coin
        DropKind.KEY -> key
        DropKind.HEART -> heart
    }

    fun auraColorFor(kind: DropKind): Triple<Float, Float, Float> = when (kind) {
        DropKind.ICE_GLAND -> Triple(0.32f, 0.94f, 1.0f)
        DropKind.WEAPON -> Triple(1.0f, 0.84f, 0.28f)
        DropKind.POTION -> Triple(0.26f, 0.94f, 0.52f)
        DropKind.ETHER -> Triple(0.36f, 0.72f, 1.0f)
        DropKind.SHADOW_FANG -> Triple(0.92f, 0.78f, 0.64f)
        DropKind.GLACIAL_CLAW -> Triple(0.62f, 0.92f, 1.0f)
        DropKind.SPECTRAL_SHARD -> Triple(0.76f, 0.46f, 1.0f)
        DropKind.ASH_PLATE -> Triple(0.98f, 0.56f, 0.24f)
        DropKind.COIN -> Triple(1.0f, 0.82f, 0.18f)
        DropKind.KEY -> Triple(1.0f, 0.88f, 0.42f)
        DropKind.HEART -> Triple(0.96f, 0.30f, 0.44f)
    }
}

/**
 * Distinct procedural low-poly 3D icons for EVERY ground drop item.
 * Zero plain whole cubes used anywhere.
 */
object DropPickupBuilder {

    fun buildAll(): DropMeshes = DropMeshes(
        iceGland = buildIceGland(),
        weapon = buildWeaponIcon(),
        potion = buildPotionFlask(),
        ether = buildEtherAmpoule(),
        shadowFang = buildShadowFang(),
        glacialClaw = buildGlacialClaw(),
        spectralShard = buildSpectralShard(),
        ashPlate = buildAshPlate(),
        coin = buildCoinStack(),
        key = buildKeyIcon(),
        heart = buildDryadHeart(),
        haloRing = buildHaloRing(),
    )

    /** Faceted cryo-gland core encased in a three-spire ice crystal cluster. */
    private fun buildIceGland(): GpuMesh {
        val b = LowPolyBuilder()
        val cyan = Rgb(0.26f, 0.90f, 1.0f)
        val pale = Rgb(0.80f, 0.98f, 1.0f)
        val deep = Rgb(0.08f, 0.48f, 0.76f)
        b.addDisplacedIcosphere(
            center = Vec3(0f, 0.34f, 0f),
            rx = 0.17f, ry = 0.19f, rz = 0.17f,
            subdivisions = 1,
            baseColor = deep,
            topColor = cyan,
            noiseAmount = 0.14f,
            seed = 7,
        )
        b.addDiamond(Vec3(0f, 0.44f, 0f), 0.16f, 0.72f, pale, sides = 5)
        b.addDiamond(Vec3(-0.18f, 0.27f, 0.08f), 0.11f, 0.44f, cyan, sides = 4)
        b.addDiamond(Vec3(0.18f, 0.25f, -0.07f), 0.10f, 0.40f, deep, sides = 4)
        b.addDiamond(Vec3(0.04f, 0.22f, 0.17f), 0.08f, 0.32f, pale, sides = 4)
        return b.buildGpuMesh()
    }

    /** Gleaming miniature greatsword with beveled fuller blade, rune crossguard, wrapped grip & pommel. */
    private fun buildWeaponIcon(): GpuMesh {
        val b = LowPolyBuilder()
        val steel = Rgb(0.86f, 0.90f, 0.96f)
        val darkSteel = Rgb(0.32f, 0.38f, 0.48f)
        val gold = Rgb(0.96f, 0.74f, 0.24f)
        val grip = Rgb(0.28f, 0.18f, 0.14f)
        val rune = Rgb(0.34f, 0.94f, 1.0f)
        b.addBeveledPlate(Vec3(0f, 0.50f, 0f), 0.14f, 0.085f, 0.045f, 0.03f, 0.66f, 0.014f, steel)
        b.addBeveledPlate(Vec3(0f, 0.50f, 0f), 0.052f, 0.032f, 0.054f, 0.040f, 0.60f, 0.008f, darkSteel)
        b.addDiamond(Vec3(0f, 0.90f, 0f), 0.068f, 0.22f, steel.scale(1.06f), sides = 4)
        b.addBeveledPlate(Vec3(0f, 0.17f, 0f), 0.42f, 0.34f, 0.09f, 0.075f, 0.065f, 0.016f, gold)
        b.addDiamond(Vec3(-0.22f, 0.20f, 0f), 0.048f, 0.10f, gold.scale(1.08f), sides = 4)
        b.addDiamond(Vec3(0.22f, 0.20f, 0f), 0.048f, 0.10f, gold.scale(1.08f), sides = 4)
        b.addDiamond(Vec3(0f, 0.17f, 0.055f), 0.040f, 0.078f, rune, sides = 4)
        b.addTubeAlongPoints(
            points = listOf(Vec3(0f, 0.13f, 0f), Vec3(0f, -0.09f, 0f)),
            radii = listOf(0.034f, 0.028f),
            colors = listOf(grip, grip.scale(1.15f)),
            sides = 6,
            seed = 11,
        )
        b.addDiamond(Vec3(0f, -0.14f, 0f), 0.060f, 0.10f, gold, sides = 6)
        return b.buildGpuMesh()
    }

    /** Elixir da Floresta: rounded potion bottle with cork, emerald glow liquid & tiny leaf charm. */
    private fun buildPotionFlask(): GpuMesh {
        val b = LowPolyBuilder()
        val glass = Rgb(0.80f, 0.96f, 0.90f)
        val liquid = Rgb(0.16f, 0.92f, 0.46f)
        val cork = Rgb(0.62f, 0.42f, 0.24f)
        val leaf = Rgb(0.32f, 0.86f, 0.36f)
        b.addLathe(
            rings = listOf(
                LatheRing(0.04f, 0.11f, 0.11f, liquid),
                LatheRing(0.19f, 0.24f, 0.24f, liquid.scale(1.08f)),
                LatheRing(0.33f, 0.21f, 0.21f, glass),
                LatheRing(0.43f, 0.088f, 0.088f, glass),
                LatheRing(0.54f, 0.095f, 0.095f, glass.scale(1.06f)),
                LatheRing(0.61f, 0.072f, 0.072f, cork),
            ),
            sides = 7,
            seed = 17,
        )
        // Small tilted leaf emblem tied at bottle neck
        b.addDiamond(Vec3(0.13f, 0.43f, 0.06f), 0.055f, 0.15f, leaf, sides = 4)
        return b.buildGpuMesh()
    }

    /** Éter de Mana: tall faceted sapphire ampoule with silver collar & glowing diamond star stopper. */
    private fun buildEtherAmpoule(): GpuMesh {
        val b = LowPolyBuilder()
        val sapphire = Rgb(0.18f, 0.56f, 0.98f)
        val manaGlow = Rgb(0.48f, 0.86f, 1.0f)
        val silver = Rgb(0.82f, 0.86f, 0.94f)
        b.addLathe(
            rings = listOf(
                LatheRing(0.04f, 0.05f, 0.05f, silver),
                LatheRing(0.16f, 0.14f, 0.14f, sapphire),
                LatheRing(0.34f, 0.16f, 0.16f, manaGlow),
                LatheRing(0.46f, 0.075f, 0.075f, silver),
                LatheRing(0.54f, 0.085f, 0.085f, silver.scale(1.06f)),
            ),
            sides = 6,
            seed = 21,
        )
        b.addDiamond(Vec3(0f, 0.62f, 0f), 0.075f, 0.16f, manaGlow, sides = 4)
        b.addDiamond(Vec3(0.17f, 0.30f, 0f), 0.036f, 0.12f, silver, sides = 4)
        b.addDiamond(Vec3(-0.17f, 0.30f, 0f), 0.036f, 0.12f, silver, sides = 4)
        return b.buildGpuMesh()
    }

    /** Presa Sombria: twin curved dark-ivory beast fangs bound together by a crimson leather wrap. */
    private fun buildShadowFang(): GpuMesh {
        val b = LowPolyBuilder()
        val ivory = Rgb(0.94f, 0.88f, 0.76f)
        val rootDark = Rgb(0.34f, 0.28f, 0.26f)
        val leather = Rgb(0.58f, 0.24f, 0.22f)
        // Primary long curved fang
        b.addTubeAlongPoints(
            points = listOf(
                Vec3(-0.16f, 0.06f, 0.0f),
                Vec3(-0.07f, 0.24f, 0.04f),
                Vec3(0.06f, 0.44f, 0.02f),
                Vec3(0.18f, 0.58f, -0.02f),
            ),
            radii = listOf(0.11f, 0.088f, 0.052f, 0.012f),
            colors = listOf(rootDark, ivory.scale(0.88f), ivory, ivory.scale(1.06f)),
            sides = 6,
            seed = 29,
        )
        // Secondary shorter crossed fang
        b.addTubeAlongPoints(
            points = listOf(
                Vec3(0.14f, 0.07f, -0.04f),
                Vec3(0.06f, 0.22f, -0.02f),
                Vec3(-0.05f, 0.38f, 0.01f),
                Vec3(-0.13f, 0.48f, 0.02f),
            ),
            radii = listOf(0.085f, 0.068f, 0.040f, 0.010f),
            colors = listOf(rootDark, ivory.scale(0.84f), ivory, ivory),
            sides = 5,
            seed = 31,
        )
        // Leather cord collar holding the pair
        b.addLathe(
            rings = listOf(
                LatheRing(0.12f, 0.14f, 0.09f, leather),
                LatheRing(0.20f, 0.13f, 0.085f, leather.scale(1.12f)),
            ),
            sides = 6,
            seed = 33,
        )
        return b.buildGpuMesh()
    }

    /** Garra Glacial: three fanned curved frost claws emerging from a sculpted icy knuckle ridge. */
    private fun buildGlacialClaw(): GpuMesh {
        val b = LowPolyBuilder()
        val knuckle = Rgb(0.26f, 0.48f, 0.68f)
        val frost = Rgb(0.76f, 0.94f, 1.0f)
        val iceTip = Rgb(0.34f, 0.94f, 1.0f)
        b.addBeveledPlate(Vec3(0f, 0.12f, 0f), 0.36f, 0.28f, 0.14f, 0.11f, 0.12f, 0.02f, knuckle)
        val offsets = listOf(-0.13f, 0f, 0.13f)
        val heights = listOf(0.46f, 0.58f, 0.44f)
        offsets.forEachIndexed { i, x ->
            b.addTubeAlongPoints(
                points = listOf(
                    Vec3(x, 0.14f, -0.02f),
                    Vec3(x * 1.18f, 0.32f, 0.06f),
                    Vec3(x * 1.32f, heights[i], 0.14f),
                ),
                radii = listOf(0.055f, 0.042f, 0.008f),
                colors = listOf(knuckle, frost, iceTip),
                sides = 5,
                seed = 41 + i * 7,
            )
        }
        return b.buildGpuMesh()
    }

    /** Fragmento Espectral: floating amethyst-violet prism cluster with tilted satellite shards. */
    private fun buildSpectralShard(): GpuMesh {
        val b = LowPolyBuilder()
        val violet = Rgb(0.68f, 0.38f, 0.98f)
        val paleViolet = Rgb(0.86f, 0.72f, 1.0f)
        val obsidian = Rgb(0.18f, 0.16f, 0.28f)
        b.addBeveledPlate(Vec3(0f, 0.09f, 0f), 0.26f, 0.18f, 0.22f, 0.14f, 0.09f, 0.02f, obsidian)
        b.addDiamond(Vec3(0f, 0.42f, 0f), 0.13f, 0.62f, violet, sides = 5)
        b.addDiamond(Vec3(-0.16f, 0.30f, 0.06f), 0.085f, 0.38f, paleViolet, sides = 4)
        b.addDiamond(Vec3(0.15f, 0.28f, -0.05f), 0.078f, 0.34f, violet.scale(1.1f), sides = 4)
        return b.buildGpuMesh()
    }

    /** Casco de Cinza: curved layered bark-and-iron shield carapace plate with glowing ember core. */
    private fun buildAshPlate(): GpuMesh {
        val b = LowPolyBuilder()
        val bark = Rgb(0.32f, 0.25f, 0.20f)
        val stone = Rgb(0.42f, 0.45f, 0.48f)
        val ember = Rgb(1.0f, 0.56f, 0.20f)
        b.addBeveledPlate(Vec3(0f, 0.28f, 0f), 0.36f, 0.26f, 0.12f, 0.09f, 0.42f, 0.04f, bark, tiltX = 0.10f)
        b.addBeveledPlate(Vec3(0f, 0.30f, 0.05f), 0.28f, 0.20f, 0.06f, 0.04f, 0.32f, 0.02f, stone, tiltX = 0.10f)
        b.addDiamond(Vec3(0f, 0.30f, 0.10f), 0.095f, 0.18f, ember, sides = 5)
        b.addDiamond(Vec3(-0.12f, 0.44f, 0.05f), 0.045f, 0.11f, ember.scale(0.85f), sides = 4)
        b.addDiamond(Vec3(0.12f, 0.44f, 0.05f), 0.045f, 0.11f, ember.scale(0.85f), sides = 4)
        return b.buildGpuMesh()
    }

    /** Stack of gleaming embossed gold medallion coins. */
    private fun buildCoinStack(): GpuMesh {
        val b = LowPolyBuilder()
        val gold = Rgb(1.0f, 0.82f, 0.18f)
        val goldDark = Rgb(0.76f, 0.54f, 0.10f)
        // Standing hero coin medallion
        b.addLathe(
            rings = listOf(
                LatheRing(0.14f, 0.20f, 0.06f, goldDark),
                LatheRing(0.26f, 0.22f, 0.068f, gold),
                LatheRing(0.38f, 0.20f, 0.06f, goldDark),
            ),
            sides = 8,
            seed = 37,
        )
        b.addDiamond(Vec3(0f, 0.26f, 0f), 0.09f, 0.14f, gold.scale(1.14f), sides = 4)
        // Two resting flat coins at base for unmistakable treasure silhouette
        b.addLathe(
            rings = listOf(
                LatheRing(0.03f, 0.14f, 0.14f, goldDark),
                LatheRing(0.08f, 0.14f, 0.14f, gold),
            ),
            sides = 7,
            seed = 39,
        )
        b.addDiamond(Vec3(0.18f, 0.09f, 0.10f), 0.11f, 0.055f, gold, sides = 6)
        return b.buildGpuMesh()
    }

    /** Chave Antiga: ornate bow key with crystal-gem head, fluted shaft & notched ward teeth. */
    private fun buildKeyIcon(): GpuMesh {
        val b = LowPolyBuilder()
        val gold = Rgb(1.0f, 0.84f, 0.28f)
        val gem = Rgb(0.34f, 0.94f, 1.0f)
        b.addDiamond(Vec3(0f, 0.54f, 0f), 0.17f, 0.26f, gold, sides = 6)
        b.addDiamond(Vec3(0f, 0.54f, 0.09f), 0.065f, 0.12f, gem, sides = 4)
        b.addTubeAlongPoints(
            points = listOf(Vec3(0f, 0.43f, 0f), Vec3(0f, 0.06f, 0f)),
            radii = listOf(0.042f, 0.036f),
            colors = listOf(gold, gold.scale(0.88f)),
            sides = 6,
            seed = 41,
        )
        b.addBeveledPlate(Vec3(0.10f, 0.17f, 0f), 0.16f, 0.12f, 0.04f, 0.04f, 0.08f, 0.01f, gold)
        b.addBeveledPlate(Vec3(0.08f, 0.08f, 0f), 0.12f, 0.09f, 0.04f, 0.04f, 0.06f, 0.01f, gold.scale(0.92f))
        return b.buildGpuMesh()
    }

    /** Coração da Dríade: sculpted organic crimson core embraced by twin coiled emerald root vines. */
    private fun buildDryadHeart(): GpuMesh {
        val b = LowPolyBuilder()
        val crimson = Rgb(0.94f, 0.22f, 0.36f)
        val ruby = Rgb(1.0f, 0.42f, 0.52f)
        val emerald = Rgb(0.22f, 0.80f, 0.46f)
        b.addDisplacedIcosphere(
            center = Vec3(0f, 0.34f, 0f),
            rx = 0.22f,
            ry = 0.27f,
            rz = 0.20f,
            subdivisions = 1,
            baseColor = crimson,
            topColor = ruby,
            noiseAmount = 0.16f,
            seed = 53,
        )
        for (side in listOf(-1f, 1f)) {
            b.addTubeAlongPoints(
                points = listOf(
                    Vec3(0f, 0.07f, 0f),
                    Vec3(side * 0.24f, 0.24f, side * 0.10f),
                    Vec3(side * 0.18f, 0.48f, -side * 0.10f),
                    Vec3(0f, 0.62f, 0f),
                ),
                radii = listOf(0.048f, 0.042f, 0.036f, 0.020f),
                colors = listOf(emerald.scale(0.75f), emerald, emerald.scale(1.08f), ruby),
                sides = 5,
                seed = if (side < 0) 57 else 61,
            )
        }
        return b.buildGpuMesh()
    }

    private fun buildHaloRing(): GpuMesh {
        val b = LowPolyBuilder()
        val white = Rgb(1f, 1f, 1f)
        val segs = 12
        val innerR = 0.42f
        val outerR = 0.56f
        for (i in 0 until segs) {
            val a0 = i * (2f * PI.toFloat() / segs)
            val a1 = (i + 1) * (2f * PI.toFloat() / segs)
            b.addQuad(
                Vec3(cos(a0) * innerR, 0.04f, sin(a0) * innerR),
                Vec3(cos(a1) * innerR, 0.04f, sin(a1) * innerR),
                Vec3(cos(a1) * outerR, 0.04f, sin(a1) * outerR),
                Vec3(cos(a0) * outerR, 0.04f, sin(a0) * outerR),
                white,
                alpha = 0.85f,
                colorJitter = 0.01f,
            )
        }
        return b.buildGpuMesh()
    }
}
