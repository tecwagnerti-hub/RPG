package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.geometry.MonsterArchetype

/**
 * Stylized low-poly / illustrated head portrait badges for the Grandia II IP Gauge.
 * Replaces plain colored dots with instant visual silhouettes of the hero, wolves, troll/brute,
 * wraith, and the 3-part Giant Dryad boss.
 */
@Composable
fun IpPortraitBadge(
    isHero: Boolean,
    isLina: Boolean = false,
    isRafah: Boolean = false,
    archetype: MonsterArchetype? = null,
    borderColor: Color,
    isActive: Boolean = false,
    size: Dp = 28.dp,
    contentDesc: String,
    modifier: Modifier = Modifier,
) {
    val bgBrush = when {
        isRafah -> Brush.radialGradient(listOf(Color(0xFF4B2380), Color(0xFF141129)))
        isLina -> Brush.radialGradient(listOf(Color(0xFF3E1C2D), Color(0xFF140D1B)))
        isHero -> Brush.radialGradient(listOf(Color(0xFF3E3022), Color(0xFF141118)))
        archetype == MonsterArchetype.SPECTRAL_WOLF -> Brush.radialGradient(listOf(Color(0xFF163D52), Color(0xFF0A1620)))
        archetype == MonsterArchetype.STALKER -> Brush.radialGradient(listOf(Color(0xFF352128), Color(0xFF120C14)))
        archetype == MonsterArchetype.BRUTE -> Brush.radialGradient(listOf(Color(0xFF3A301F), Color(0xFF15120D)))
        archetype == MonsterArchetype.WRAITH -> Brush.radialGradient(listOf(Color(0xFF1F3834), Color(0xFF0B1418)))
        archetype == MonsterArchetype.CAVE_CRAWLER -> Brush.radialGradient(listOf(Color(0xFF1C4557), Color(0xFF0A1622)))
        archetype == MonsterArchetype.STONE_GOLEM -> Brush.radialGradient(listOf(Color(0xFF233245), Color(0xFF0C0F18)))
        archetype == MonsterArchetype.ABYSSAL_BAT -> Brush.radialGradient(listOf(Color(0xFF471C42), Color(0xFF140919)))
        archetype == MonsterArchetype.DRYAD_CORE -> Brush.radialGradient(listOf(Color(0xFF3E182B), Color(0xFF140812)))
        archetype == MonsterArchetype.DRYAD_LEFT_ARM ||
        archetype == MonsterArchetype.DRYAD_RIGHT_ARM -> Brush.radialGradient(listOf(Color(0xFF28341E), Color(0xFF10150E)))
        archetype == MonsterArchetype.FROG_AGILE -> Brush.radialGradient(listOf(Color(0xFF1F572D), Color(0xFF0A1C11)))
        archetype == MonsterArchetype.FROG_MAGIC_RES -> Brush.radialGradient(listOf(Color(0xFF2A366B), Color(0xFF0E122B)))
        archetype == MonsterArchetype.STRAW_DUMMY -> Brush.radialGradient(listOf(Color(0xFF6B4C22), Color(0xFF1F160B)))
        else -> Brush.radialGradient(listOf(Color(0xFF2B2432), Color(0xFF100E14)))
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgBrush)
            .border(if (isActive) 2.2.dp else 1.5.dp, borderColor, CircleShape)
            .semantics { contentDescription = contentDesc },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when {
                isRafah -> drawRafahHead()
                isLina -> drawLinaHead()
                isHero -> drawHeroHead()
                archetype == MonsterArchetype.STALKER -> drawWolfHead(
                    furMain = Color(0xFF5D6270),
                    furDark = Color(0xFF2B2E38),
                    furHighlight = Color(0xFF8C92A4),
                    eyeColor = Color(0xFFFF4A3D),
                )
                archetype == MonsterArchetype.SPECTRAL_WOLF -> drawWolfHead(
                    furMain = Color(0xFF63D6FF),
                    furDark = Color(0xFF1F5D7D),
                    furHighlight = Color(0xFFCFF6FF),
                    eyeColor = Color(0xFFFFFFFF),
                )
                archetype == MonsterArchetype.BRUTE -> drawBruteTrollHead()
                archetype == MonsterArchetype.WRAITH -> drawWraithHead()
                archetype == MonsterArchetype.CAVE_CRAWLER -> drawCaveCrawlerHead()
                archetype == MonsterArchetype.STONE_GOLEM -> drawStoneGolemHead()
                archetype == MonsterArchetype.ABYSSAL_BAT -> drawAbyssalBatHead()
                archetype == MonsterArchetype.DRYAD_CORE -> drawDryadCoreHead()
                archetype == MonsterArchetype.DRYAD_LEFT_ARM -> drawDryadClaw(mirror = false)
                archetype == MonsterArchetype.DRYAD_RIGHT_ARM -> drawDryadClaw(mirror = true)
                archetype == MonsterArchetype.FROG_AGILE -> drawFrogHead(isArcane = false)
                archetype == MonsterArchetype.FROG_MAGIC_RES -> drawFrogHead(isArcane = true)
                archetype == MonsterArchetype.STRAW_DUMMY -> drawStrawDummyHead()
            }
        }
    }
}

@Composable
fun HeroPortraitSquare(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF4A3B28), Color(0xFF211C17), Color(0xFF141114)),
                ),
            )
            .semantics { contentDescription = "Kael" },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawHeroHead()
        }
    }
}

@Composable
fun LinaPortraitSquare(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF4F2234), Color(0xFF23182E), Color(0xFF120E19)),
                ),
            )
            .semantics { contentDescription = "Lina" },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLinaHead()
        }
    }
}

@Composable
fun RafahPortraitSquare(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF4C2282), Color(0xFF242E47), Color(0xFF10131F)),
                ),
            )
            .semantics { contentDescription = "Rafah" },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRafahHead()
        }
    }
}

private fun DrawScope.drawRafahHead() {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    // Swept shaggy dark-slate werewolf mane
    val mane = Path().apply {
        moveTo(w * 0.12f, h * 0.90f)
        lineTo(w * 0.10f, h * 0.44f)
        lineTo(w * 0.24f, h * 0.14f)
        lineTo(cx, h * 0.08f)
        lineTo(w * 0.78f, h * 0.16f)
        lineTo(w * 0.90f, h * 0.44f)
        lineTo(w * 0.88f, h * 0.90f)
        close()
    }
    drawPath(mane, Color(0xFF232F42))

    // Golden collar shoulder hint & purple sash accent
    drawRect(Color(0xFF521C94), Offset(w * 0.18f, h * 0.80f), Size(w * 0.64f, h * 0.20f))
    drawLine(Color(0xFFF2A81D), Offset(w * 0.24f, h * 0.84f), Offset(w * 0.76f, h * 0.84f), strokeWidth = h * 0.06f)

    // Pointed wolf ears
    val lEar = Path().apply { moveTo(w * 0.20f, h * 0.42f); lineTo(w * 0.16f, h * 0.06f); lineTo(w * 0.42f, h * 0.28f); close() }
    val rEar = Path().apply { moveTo(w * 0.80f, h * 0.42f); lineTo(w * 0.84f, h * 0.06f); lineTo(w * 0.58f, h * 0.28f); close() }
    drawPath(lEar, Color(0xFF3B4C66))
    drawPath(rEar, Color(0xFF3B4C66))

    // Broad wolf face & pale silver cheek fur
    val face = Path().apply {
        moveTo(cx, h * 0.24f)
        lineTo(w * 0.82f, h * 0.40f)
        lineTo(w * 0.86f, h * 0.60f)
        lineTo(w * 0.68f, h * 0.76f)
        lineTo(cx, h * 0.86f)
        lineTo(w * 0.32f, h * 0.76f)
        lineTo(w * 0.14f, h * 0.60f)
        lineTo(w * 0.18f, h * 0.40f)
        close()
    }
    drawPath(face, Color(0xFF4B5F7A))

    // Pale silver-lavender snout ridge
    val snout = Path().apply {
        moveTo(cx, h * 0.34f)
        lineTo(w * 0.68f, h * 0.60f)
        lineTo(cx, h * 0.82f)
        lineTo(w * 0.32f, h * 0.60f)
        close()
    }
    drawPath(snout, Color(0xFFCBD0DF))

    // Piercing cyan-blue wolf eyes
    val lEye = Path().apply { moveTo(w * 0.24f, h * 0.46f); lineTo(w * 0.44f, h * 0.52f); lineTo(w * 0.32f, h * 0.57f); close() }
    val rEye = Path().apply { moveTo(w * 0.76f, h * 0.46f); lineTo(w * 0.56f, h * 0.52f); lineTo(w * 0.68f, h * 0.57f); close() }
    drawPath(lEye, Color(0xFF44CEFF))
    drawPath(rEye, Color(0xFF44CEFF))
    drawCircle(Color.White, radius = w * 0.025f, center = Offset(w * 0.35f, h * 0.52f))
    drawCircle(Color.White, radius = w * 0.025f, center = Offset(w * 0.65f, h * 0.52f))

    // Dark wolf nose & ivory fangs
    val nose = Path().apply { moveTo(w * 0.42f, h * 0.69f); lineTo(w * 0.58f, h * 0.69f); lineTo(cx, h * 0.78f); close() }
    drawPath(nose, Color(0xFF10131B))
}

private fun DrawScope.drawLinaHead() {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    // Cropped dark navy sailor collar & bright crimson ribbon bow
    val uniform = Path().apply {
        moveTo(w * 0.14f, h * 0.96f)
        lineTo(w * 0.86f, h * 0.96f)
        lineTo(w * 0.78f, h * 0.72f)
        lineTo(w * 0.22f, h * 0.72f)
        close()
    }
    drawPath(uniform, Color(0xFF1F2742))
    drawLine(Color(0xFFF2CA52), Offset(w * 0.25f, h * 0.76f), Offset(cx, h * 0.88f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
    drawLine(Color(0xFFF2CA52), Offset(w * 0.75f, h * 0.76f), Offset(cx, h * 0.88f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
    drawCircle(Color(0xFFF0444F), radius = w * 0.08f, center = Offset(cx, h * 0.86f))

    // Back flared dark-navy choppy bob hair
    val bob = Path().apply {
        moveTo(w * 0.12f, h * 0.68f)
        lineTo(w * 0.18f, h * 0.24f)
        lineTo(cx, h * 0.08f)
        lineTo(w * 0.82f, h * 0.24f)
        lineTo(w * 0.88f, h * 0.68f)
        lineTo(w * 0.72f, h * 0.58f)
        lineTo(w * 0.28f, h * 0.58f)
        close()
    }
    drawPath(bob, Color(0xFF181D2B))

    // Warm anime face
    val face = Path().apply {
        moveTo(w * 0.28f, h * 0.34f)
        lineTo(w * 0.72f, h * 0.34f)
        lineTo(w * 0.68f, h * 0.66f)
        lineTo(cx, h * 0.78f)
        lineTo(w * 0.32f, h * 0.66f)
        close()
    }
    drawPath(face, Color(0xFFF2CDB4))

    // Cheek bandages
    drawRect(Color(0xFFFAF8F0), Offset(w * 0.30f, h * 0.60f), Size(w * 0.11f, h * 0.06f))
    drawRect(Color(0xFFFAF8F0), Offset(w * 0.59f, h * 0.60f), Size(w * 0.11f, h * 0.06f))

    // Bright blue eyes
    drawCircle(Color(0xFF181D2B), radius = w * 0.08f, center = Offset(w * 0.39f, h * 0.52f))
    drawCircle(Color(0xFF181D2B), radius = w * 0.08f, center = Offset(w * 0.61f, h * 0.52f))
    drawCircle(Color(0xFF47A3FF), radius = w * 0.055f, center = Offset(w * 0.39f, h * 0.53f))
    drawCircle(Color(0xFF47A3FF), radius = w * 0.055f, center = Offset(w * 0.61f, h * 0.53f))
    drawCircle(Color.White, radius = w * 0.022f, center = Offset(w * 0.41f, h * 0.50f))
    drawCircle(Color.White, radius = w * 0.022f, center = Offset(w * 0.63f, h * 0.50f))

    // Confident grin
    drawLine(Color.White, Offset(w * 0.43f, h * 0.67f), Offset(w * 0.57f, h * 0.67f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)

    // Front bangs + iconic sharp crimson red streak!
    val bangs = Path().apply {
        moveTo(w * 0.22f, h * 0.28f)
        lineTo(w * 0.30f, h * 0.48f)
        lineTo(w * 0.40f, h * 0.30f)
        lineTo(w * 0.50f, h * 0.44f)
        lineTo(w * 0.62f, h * 0.29f)
        lineTo(w * 0.72f, h * 0.46f)
        lineTo(w * 0.79f, h * 0.26f)
        close()
    }
    drawPath(bangs, Color(0xFF1E2438))

    val redStreak = Path().apply {
        moveTo(w * 0.38f, h * 0.24f)
        lineTo(w * 0.24f, h * 0.54f)
        lineTo(w * 0.34f, h * 0.44f)
        lineTo(w * 0.45f, h * 0.26f)
        close()
    }
    drawPath(redStreak, Color(0xFFF0444F))
}

private fun DrawScope.drawHeroHead() {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    // Flowing crimson scarf / cape collar
    val scarf = Path().apply {
        moveTo(w * 0.14f, h * 0.90f)
        lineTo(w * 0.86f, h * 0.90f)
        lineTo(w * 0.78f, h * 0.68f)
        lineTo(w * 0.22f, h * 0.68f)
        close()
    }
    drawPath(scarf, Color(0xFFB52B2B))

    // Dark steel Berserker hair & windswept bangs
    val hair = Path().apply {
        moveTo(w * 0.18f, h * 0.52f)
        lineTo(w * 0.20f, h * 0.26f)
        lineTo(w * 0.36f, h * 0.12f)
        lineTo(w * 0.56f, h * 0.10f)
        lineTo(w * 0.78f, h * 0.22f)
        lineTo(w * 0.82f, h * 0.52f)
        lineTo(w * 0.70f, h * 0.44f)
        lineTo(w * 0.30f, h * 0.44f)
        close()
    }
    drawPath(hair, Color(0xFF1F2028))

    // Chiseled warm face
    val face = Path().apply {
        moveTo(w * 0.28f, h * 0.36f)
        lineTo(w * 0.72f, h * 0.36f)
        lineTo(w * 0.69f, h * 0.68f)
        lineTo(cx, h * 0.79f)
        lineTo(w * 0.31f, h * 0.68f)
        close()
    }
    drawPath(face, Color(0xFFE7C19A))

    // Iron brow band / circlet
    drawRect(
        color = Color(0xFFC8CDD8),
        topLeft = Offset(w * 0.24f, h * 0.31f),
        size = Size(w * 0.52f, h * 0.08f),
    )
    drawCircle(Color(0xFFFFCA58), radius = w * 0.045f, center = Offset(cx, h * 0.35f))

    // Hair spikes overlapping brow
    val spike = Path().apply {
        moveTo(w * 0.26f, h * 0.30f)
        lineTo(w * 0.34f, h * 0.47f)
        lineTo(w * 0.42f, h * 0.32f)
        lineTo(w * 0.52f, h * 0.44f)
        lineTo(w * 0.62f, h * 0.31f)
        lineTo(w * 0.73f, h * 0.47f)
        lineTo(w * 0.76f, h * 0.26f)
        close()
    }
    drawPath(spike, Color(0xFF282B36))

    // Determined glowing amber eyes
    drawRect(Color(0xFF141114), Offset(w * 0.35f, h * 0.50f), Size(w * 0.11f, h * 0.08f))
    drawRect(Color(0xFF141114), Offset(w * 0.54f, h * 0.50f), Size(w * 0.11f, h * 0.08f))
    drawCircle(Color(0xFFFFD670), radius = w * 0.032f, center = Offset(w * 0.41f, h * 0.54f))
    drawCircle(Color(0xFFFFD670), radius = w * 0.032f, center = Offset(w * 0.59f, h * 0.54f))
}

private fun DrawScope.drawWolfHead(
    furMain: Color,
    furDark: Color,
    furHighlight: Color,
    eyeColor: Color,
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    // Sharp pointed ears
    val leftEar = Path().apply {
        moveTo(w * 0.16f, h * 0.46f)
        lineTo(w * 0.22f, h * 0.10f)
        lineTo(w * 0.42f, h * 0.32f)
        close()
    }
    val rightEar = Path().apply {
        moveTo(w * 0.84f, h * 0.46f)
        lineTo(w * 0.78f, h * 0.10f)
        lineTo(w * 0.58f, h * 0.32f)
        close()
    }
    drawPath(leftEar, furDark)
    drawPath(rightEar, furDark)

    // Wide jagged cheek fur & skull
    val skull = Path().apply {
        moveTo(cx, h * 0.24f)
        lineTo(w * 0.82f, h * 0.38f)
        lineTo(w * 0.88f, h * 0.58f)
        lineTo(w * 0.68f, h * 0.74f)
        lineTo(cx, h * 0.88f)
        lineTo(w * 0.32f, h * 0.74f)
        lineTo(w * 0.12f, h * 0.58f)
        lineTo(w * 0.18f, h * 0.38f)
        close()
    }
    drawPath(skull, furMain)

    // Brow & muzzle highlight ridge
    val snout = Path().apply {
        moveTo(cx, h * 0.30f)
        lineTo(w * 0.66f, h * 0.58f)
        lineTo(cx, h * 0.84f)
        lineTo(w * 0.34f, h * 0.58f)
        close()
    }
    drawPath(snout, furHighlight.copy(alpha = 0.72f))

    // Fierce angled eyes
    val lEye = Path().apply {
        moveTo(w * 0.24f, h * 0.45f)
        lineTo(w * 0.42f, h * 0.52f)
        lineTo(w * 0.32f, h * 0.55f)
        close()
    }
    val rEye = Path().apply {
        moveTo(w * 0.76f, h * 0.45f)
        lineTo(w * 0.58f, h * 0.52f)
        lineTo(w * 0.68f, h * 0.55f)
        close()
    }
    drawPath(lEye, eyeColor)
    drawPath(rEye, eyeColor)

    // Dark wolf nose
    val nose = Path().apply {
        moveTo(w * 0.42f, h * 0.72f)
        lineTo(w * 0.58f, h * 0.72f)
        lineTo(cx, h * 0.82f)
        close()
    }
    drawPath(nose, Color(0xFF101319))
}

private fun DrawScope.drawBruteTrollHead() {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    // Curved bark horns
    val lHorn = Path().apply {
        moveTo(w * 0.24f, h * 0.38f)
        lineTo(w * 0.12f, h * 0.14f)
        lineTo(w * 0.34f, h * 0.26f)
        close()
    }
    val rHorn = Path().apply {
        moveTo(w * 0.76f, h * 0.38f)
        lineTo(w * 0.88f, h * 0.14f)
        lineTo(w * 0.66f, h * 0.26f)
        close()
    }
    drawPath(lHorn, Color(0xFF5A402A))
    drawPath(rHorn, Color(0xFF5A402A))

    // Broad mossy bark head / troll silhouette
    val head = Path().apply {
        moveTo(w * 0.22f, h * 0.30f)
        lineTo(w * 0.78f, h * 0.30f)
        lineTo(w * 0.84f, h * 0.70f)
        lineTo(w * 0.68f, h * 0.88f)
        lineTo(w * 0.32f, h * 0.88f)
        lineTo(w * 0.16f, h * 0.70f)
        close()
    }
    drawPath(head, Color(0xFF4A3D28))

    // Moss crown
    drawArc(
        color = Color(0xFF5E8A45),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(w * 0.20f, h * 0.18f),
        size = Size(w * 0.60f, h * 0.30f),
    )

    // Glowing rune eyes
    drawCircle(Color(0xFFFFB240), radius = w * 0.068f, center = Offset(w * 0.36f, h * 0.54f))
    drawCircle(Color(0xFFFFB240), radius = w * 0.068f, center = Offset(w * 0.64f, h * 0.54f))

    // Jagged tusks & jaw
    drawLine(Color(0xFF1E170F), Offset(w * 0.30f, h * 0.74f), Offset(w * 0.70f, h * 0.74f), strokeWidth = w * 0.07f)
    val lTusk = Path().apply {
        moveTo(w * 0.34f, h * 0.74f)
        lineTo(w * 0.38f, h * 0.62f)
        lineTo(w * 0.42f, h * 0.74f)
        close()
    }
    val rTusk = Path().apply {
        moveTo(w * 0.58f, h * 0.74f)
        lineTo(w * 0.62f, h * 0.62f)
        lineTo(w * 0.66f, h * 0.74f)
        close()
    }
    drawPath(lTusk, Color(0xFFE5DAC0))
    drawPath(rTusk, Color(0xFFE5DAC0))
}

private fun DrawScope.drawWraithHead() {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    // Ethereal glowing ring behind hood
    drawCircle(
        color = Color(0xFF72EFDD).copy(alpha = 0.35f),
        radius = w * 0.40f,
        center = Offset(cx, h * 0.48f),
        style = Stroke(width = w * 0.06f),
    )

    // Pointed shadow hood
    val hood = Path().apply {
        moveTo(cx, h * 0.12f)
        lineTo(w * 0.80f, h * 0.42f)
        lineTo(w * 0.82f, h * 0.84f)
        lineTo(w * 0.18f, h * 0.84f)
        lineTo(w * 0.20f, h * 0.42f)
        close()
    }
    drawPath(hood, Color(0xFF1F2F34))

    // Hollow dark void inside hood
    val faceVoid = Path().apply {
        moveTo(cx, h * 0.28f)
        lineTo(w * 0.68f, h * 0.50f)
        lineTo(cx, h * 0.78f)
        lineTo(w * 0.32f, h * 0.50f)
        close()
    }
    drawPath(faceVoid, Color(0xFF0A0F12))

    // Twin spectral jade eyes
    drawCircle(Color(0xFF72EFDD), radius = w * 0.068f, center = Offset(w * 0.39f, h * 0.50f))
    drawCircle(Color(0xFF72EFDD), radius = w * 0.068f, center = Offset(w * 0.61f, h * 0.50f))
    drawCircle(Color.White, radius = w * 0.028f, center = Offset(w * 0.39f, h * 0.50f))
    drawCircle(Color.White, radius = w * 0.028f, center = Offset(w * 0.61f, h * 0.50f))
}

private fun DrawScope.drawDryadCoreHead() {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    // Twisted antler branches
    drawLine(Color(0xFF5C4234), Offset(w * 0.36f, h * 0.30f), Offset(w * 0.14f, h * 0.10f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
    drawLine(Color(0xFF5C4234), Offset(w * 0.64f, h * 0.30f), Offset(w * 0.86f, h * 0.10f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
    drawLine(Color(0xFF8AA844), Offset(w * 0.24f, h * 0.20f), Offset(w * 0.26f, h * 0.08f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)
    drawLine(Color(0xFF8AA844), Offset(w * 0.76f, h * 0.20f), Offset(w * 0.74f, h * 0.08f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)

    // Carved pale bone-bark skull mask
    val mask = Path().apply {
        moveTo(w * 0.26f, h * 0.30f)
        lineTo(w * 0.74f, h * 0.30f)
        lineTo(w * 0.66f, h * 0.78f)
        lineTo(cx, h * 0.90f)
        lineTo(w * 0.34f, h * 0.78f)
        close()
    }
    drawPath(mask, Color(0xFFD8CCB4))

    // Crimson corrupted sockets + neon green sap pupil
    drawCircle(Color(0xFF210912), radius = w * 0.095f, center = Offset(w * 0.38f, h * 0.52f))
    drawCircle(Color(0xFF210912), radius = w * 0.095f, center = Offset(w * 0.62f, h * 0.52f))
    drawCircle(Color(0xFFFF4252), radius = w * 0.055f, center = Offset(w * 0.38f, h * 0.52f))
    drawCircle(Color(0xFFFF4252), radius = w * 0.055f, center = Offset(w * 0.62f, h * 0.52f))
    drawCircle(Color(0xFFA6F24B), radius = w * 0.025f, center = Offset(w * 0.38f, h * 0.52f))
    drawCircle(Color(0xFFA6F24B), radius = w * 0.025f, center = Offset(w * 0.62f, h * 0.52f))

    // Crown gem
    val gem = Path().apply {
        moveTo(cx, h * 0.20f)
        lineTo(w * 0.57f, h * 0.32f)
        lineTo(cx, h * 0.42f)
        lineTo(w * 0.43f, h * 0.32f)
        close()
    }
    drawPath(gem, Color(0xFFA6F24B))
}

private fun DrawScope.drawDryadClaw(mirror: Boolean) {
    val w = size.width
    val h = size.height
    fun mx(x: Float): Float = if (mirror) w - x else x

    // Knotted wooden palm
    drawCircle(Color(0xFF4A352A), radius = w * 0.25f, center = Offset(mx(w * 0.46f), h * 0.62f))
    // Glowing sap vein dot
    drawCircle(Color(0xFFA6F24B), radius = w * 0.07f, center = Offset(mx(w * 0.46f), h * 0.62f))

    // Three jagged bone talons sweeping up/outward
    val talonColor = Color(0xFFD5C8AF)
    val t1 = Path().apply {
        moveTo(mx(w * 0.28f), h * 0.54f)
        lineTo(mx(w * 0.14f), h * 0.20f)
        lineTo(mx(w * 0.40f), h * 0.44f)
        close()
    }
    val t2 = Path().apply {
        moveTo(mx(w * 0.42f), h * 0.46f)
        lineTo(mx(w * 0.48f), h * 0.12f)
        lineTo(mx(w * 0.60f), h * 0.46f)
        close()
    }
    val t3 = Path().apply {
        moveTo(mx(w * 0.62f), h * 0.54f)
        lineTo(mx(w * 0.84f), h * 0.28f)
        lineTo(mx(w * 0.66f), h * 0.66f)
        close()
    }
    drawPath(t1, talonColor)
    drawPath(t2, talonColor)
    drawPath(t3, talonColor)
}

private fun DrawScope.drawCaveCrawlerHead() {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    // Dorsal crystal crown spikes
    val cMid = Path().apply {
        moveTo(cx, h * 0.08f); lineTo(w * 0.58f, h * 0.34f); lineTo(w * 0.42f, h * 0.34f); close()
    }
    val cLeft = Path().apply {
        moveTo(w * 0.24f, h * 0.16f); lineTo(w * 0.40f, h * 0.38f); lineTo(w * 0.20f, h * 0.42f); close()
    }
    val cRight = Path().apply {
        moveTo(w * 0.76f, h * 0.16f); lineTo(w * 0.80f, h * 0.42f); lineTo(w * 0.60f, h * 0.38f); close()
    }
    drawPath(cLeft, Color(0xFFA46CFF))
    drawPath(cRight, Color(0xFFA46CFF))
    drawPath(cMid, Color(0xFF4CE8FF))

    // Wide crustacean carapace dome
    val shell = Path().apply {
        moveTo(w * 0.14f, h * 0.56f)
        lineTo(w * 0.28f, h * 0.32f)
        lineTo(w * 0.72f, h * 0.32f)
        lineTo(w * 0.86f, h * 0.56f)
        lineTo(w * 0.74f, h * 0.80f)
        lineTo(w * 0.26f, h * 0.80f)
        close()
    }
    drawPath(shell, Color(0xFF2F4858))

    // Glowing turquoise stalked eyes & mandibles
    drawCircle(Color(0xFF4CE8FF), radius = w * 0.075f, center = Offset(w * 0.34f, h * 0.56f))
    drawCircle(Color(0xFF4CE8FF), radius = w * 0.075f, center = Offset(w * 0.66f, h * 0.56f))
    drawCircle(Color.White, radius = w * 0.03f, center = Offset(w * 0.34f, h * 0.56f))
    drawCircle(Color.White, radius = w * 0.03f, center = Offset(w * 0.66f, h * 0.56f))
    drawLine(Color(0xFFD2F4FF), Offset(w * 0.38f, h * 0.74f), Offset(w * 0.46f, h * 0.88f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
    drawLine(Color(0xFFD2F4FF), Offset(w * 0.62f, h * 0.74f), Offset(w * 0.54f, h * 0.88f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
}

private fun DrawScope.drawStoneGolemHead() {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    // Glowing floating crystal crown behind helm
    drawCircle(Color(0xFF38F2D6).copy(alpha = 0.28f), radius = w * 0.42f, center = Offset(cx, h * 0.48f), style = Stroke(width = w * 0.05f))

    // Angular obsidian monolith skull
    val helm = Path().apply {
        moveTo(cx, h * 0.14f)
        lineTo(w * 0.78f, h * 0.32f)
        lineTo(w * 0.80f, h * 0.74f)
        lineTo(cx, h * 0.88f)
        lineTo(w * 0.20f, h * 0.74f)
        lineTo(w * 0.22f, h * 0.32f)
        close()
    }
    drawPath(helm, Color(0xFF282E3D))

    // Violet side crystal horns
    drawLine(Color(0xFF9D6CFF), Offset(w * 0.28f, h * 0.32f), Offset(w * 0.18f, h * 0.10f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
    drawLine(Color(0xFF9D6CFF), Offset(w * 0.72f, h * 0.32f), Offset(w * 0.82f, h * 0.10f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)

    // Glowing teal cyclops rune diamond eye
    val eye = Path().apply {
        moveTo(cx, h * 0.40f)
        lineTo(w * 0.68f, h * 0.54f)
        lineTo(cx, h * 0.68f)
        lineTo(w * 0.32f, h * 0.54f)
        close()
    }
    drawPath(eye, Color(0xFF38F2D6))
    drawCircle(Color.White, radius = w * 0.055f, center = Offset(cx, h * 0.54f))
}

private fun DrawScope.drawAbyssalBatHead() {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    // Tall flared sonar ears
    val lEar = Path().apply {
        moveTo(w * 0.16f, h * 0.50f); lineTo(w * 0.14f, h * 0.08f); lineTo(w * 0.42f, h * 0.32f); close()
    }
    val rEar = Path().apply {
        moveTo(w * 0.84f, h * 0.50f); lineTo(w * 0.86f, h * 0.08f); lineTo(w * 0.58f, h * 0.32f); close()
    }
    drawPath(lEar, Color(0xFF8E3B78))
    drawPath(rEar, Color(0xFF8E3B78))

    // Fierce bat head silhouette
    val skull = Path().apply {
        moveTo(cx, h * 0.28f)
        lineTo(w * 0.80f, h * 0.44f)
        lineTo(w * 0.72f, h * 0.78f)
        lineTo(cx, h * 0.88f)
        lineTo(w * 0.28f, h * 0.78f)
        lineTo(w * 0.20f, h * 0.44f)
        close()
    }
    drawPath(skull, Color(0xFF36224F))

    // Glowing magenta eyes
    drawCircle(Color(0xFFFF427E), radius = w * 0.08f, center = Offset(w * 0.36f, h * 0.54f))
    drawCircle(Color(0xFFFF427E), radius = w * 0.08f, center = Offset(w * 0.64f, h * 0.54f))
    drawCircle(Color.White, radius = w * 0.03f, center = Offset(w * 0.36f, h * 0.54f))
    drawCircle(Color.White, radius = w * 0.03f, center = Offset(w * 0.64f, h * 0.54f))

    // Sharp white vampire fangs
    val lf = Path().apply { moveTo(w * 0.38f, h * 0.72f); lineTo(w * 0.42f, h * 0.86f); lineTo(w * 0.46f, h * 0.72f); close() }
    val rf = Path().apply { moveTo(w * 0.54f, h * 0.72f); lineTo(w * 0.58f, h * 0.86f); lineTo(w * 0.62f, h * 0.72f); close() }
    drawPath(lf, Color(0xFFEEE4DC))
    drawPath(rf, Color(0xFFEEE4DC))
}

private fun DrawScope.drawFrogHead(isArcane: Boolean) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val main = if (isArcane) Color(0xFF2F4775) else Color(0xFF2EA654)
    val belly = if (isArcane) Color(0xFF88B4DB) else Color(0xFFD2EE8C)
    val eyeGlow = if (isArcane) Color(0xFF66F0FF) else Color(0xFFFFB020)
    val crest = if (isArcane) Color(0xFFB466FF) else Color(0xFFFFE156)

    // Arcane floating ring hint for Magic-Resistant Frog
    if (isArcane) {
        drawCircle(crest.copy(alpha = 0.5f), radius = w * 0.43f, center = Offset(cx, h * 0.52f), style = Stroke(width = w * 0.05f))
    }

    // Wide squat frog face
    drawOval(color = main, topLeft = Offset(w * 0.12f, h * 0.36f), size = Size(w * 0.76f, h * 0.50f))
    drawOval(color = belly, topLeft = Offset(w * 0.24f, h * 0.60f), size = Size(w * 0.52f, h * 0.24f))

    // Bulging dome eyes
    drawCircle(main, radius = w * 0.16f, center = Offset(w * 0.28f, h * 0.34f))
    drawCircle(main, radius = w * 0.16f, center = Offset(w * 0.72f, h * 0.34f))
    drawCircle(eyeGlow, radius = w * 0.105f, center = Offset(w * 0.28f, h * 0.34f))
    drawCircle(eyeGlow, radius = w * 0.105f, center = Offset(w * 0.72f, h * 0.34f))
    drawCircle(Color(0xFF101318), radius = w * 0.042f, center = Offset(w * 0.28f, h * 0.34f))
    drawCircle(Color(0xFF101318), radius = w * 0.042f, center = Offset(w * 0.72f, h * 0.34f))

    // Crest mark or wide frog grin
    val grin = Path().apply {
        moveTo(w * 0.22f, h * 0.66f)
        quadraticTo(cx, h * 0.76f, w * 0.78f, h * 0.66f)
    }
    drawPath(grin, Color(0xFF132619), style = Stroke(width = w * 0.05f, cap = StrokeCap.Round))
    if (isArcane) {
        val gem = Path().apply { moveTo(cx, h * 0.16f); lineTo(w * 0.57f, h * 0.30f); lineTo(cx, h * 0.42f); lineTo(w * 0.43f, h * 0.30f); close() }
        drawPath(gem, crest)
    }
}

private fun DrawScope.drawStrawDummyHead() {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    // Straw hat brim + crown
    drawOval(color = Color(0xFFB8852C), topLeft = Offset(w * 0.06f, h * 0.24f), size = Size(w * 0.88f, h * 0.18f))
    drawOval(color = Color(0xFFE8B94A), topLeft = Offset(w * 0.28f, h * 0.10f), size = Size(w * 0.44f, h * 0.22f))
    drawRect(color = Color(0xFFC93E3E), topLeft = Offset(w * 0.28f, h * 0.25f), size = Size(w * 0.44f, h * 0.055f))
    // Burlap sack face
    drawOval(color = Color(0xFFC9A675), topLeft = Offset(w * 0.18f, h * 0.30f), size = Size(w * 0.64f, h * 0.56f))
    // Dark stitched X eyes
    val stroke = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
    drawLine(Color(0xFF231811), Offset(w * 0.31f, h * 0.46f), Offset(w * 0.41f, h * 0.56f), strokeWidth = w * 0.055f)
    drawLine(Color(0xFF231811), Offset(w * 0.41f, h * 0.46f), Offset(w * 0.31f, h * 0.56f), strokeWidth = w * 0.055f)
    drawLine(Color(0xFF231811), Offset(w * 0.59f, h * 0.46f), Offset(w * 0.69f, h * 0.56f), strokeWidth = w * 0.055f)
    drawLine(Color(0xFF231811), Offset(w * 0.69f, h * 0.46f), Offset(w * 0.59f, h * 0.56f), strokeWidth = w * 0.055f)
    // Red stitched smile
    val grin = Path().apply {
        moveTo(w * 0.32f, h * 0.69f)
        quadraticTo(cx, h * 0.78f, w * 0.68f, h * 0.69f)
    }
    drawPath(grin, Color(0xFFC93E3E), style = stroke)
}
