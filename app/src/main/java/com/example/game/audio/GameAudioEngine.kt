package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import com.example.R
import com.example.game.geometry.MonsterArchetype
import com.example.game.world.ElementType
import com.example.game.world.PartyActor
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

enum class MusicTrack {
    NONE,
    TITLE,
    BEACH,
    FOREST,
    GROTTO,
    WORLD_MAP,
    CAVERN,
    BATTLE,
    BOSS_DRYAD,
    VICTORY,
}

/**
 * Dedicated Android audio engine backed by bundled Ogg Vorbis (.ogg) music & SFX assets:
 * - Looping scene-specific BGM via MediaPlayer (non-blocking prepareAsync) with smooth crossfades
 * - Low-latency polyphonic SFX via SoundPool loaded asynchronously off the main thread
 */
class GameAudioEngine(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val bgExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "lamina-audio-loader").apply { isDaemon = true }
    }
    private val released = AtomicBoolean(false)
    private val musicRequestGen = AtomicInteger(0)

    private var currentTrack: MusicTrack = MusicTrack.NONE
    private var mediaPlayer: MediaPlayer? = null
    private var preparingPlayer: MediaPlayer? = null
    private var targetMusicVolume = 0.56f
    private var musicVolumeScale = 0.80f
    private var isPaused = false
    private var sfxVolume = 0.85f
    private var muted = false

    private val soundPool: SoundPool? = runCatching {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        SoundPool.Builder()
            .setMaxStreams(16)
            .setAudioAttributes(attrs)
            .build()
    }.getOrNull()

    private val sfxMap = ConcurrentHashMap<String, Int>()
    private var lastFootstepIndex = 0
    private var lastMonsterHurtMs = 0L
    private var fadeRunnable: Runnable? = null

    init {
        bgExecutor.execute { loadAllSfx() }
    }

    private fun loadAllSfx() {
        if (released.get()) return
        val sp = soundPool ?: return
        val entries = listOf(
            "footstep_1" to R.raw.sfx_footstep_1,
            "footstep_2" to R.raw.sfx_footstep_2,
            "door_open" to R.raw.sfx_door_open,
            "chest_open" to R.raw.sfx_chest_open,
            "save_crystal" to R.raw.sfx_save_crystal,
            "battle_start" to R.raw.sfx_battle_start,
            "ui_select" to R.raw.sfx_ui_select,
            "cancel_hit" to R.raw.sfx_cancel_hit,
            "sword_swing" to R.raw.sfx_sword_swing,
            "sword_hit" to R.raw.sfx_sword_hit,
            "sword_crit" to R.raw.sfx_sword_crit,
            "guard" to R.raw.sfx_guard,
            "potion" to R.raw.sfx_potion,
            "hero_voice_1" to R.raw.sfx_hero_voice_1,
            "hero_voice_2" to R.raw.sfx_hero_voice_2,
            "hero_voice_hurt" to R.raw.sfx_hero_voice_hurt,
            "magic_buff" to R.raw.sfx_magic_buff,
            "magic_fire_1" to R.raw.sfx_magic_fire_1,
            "magic_fire_2" to R.raw.sfx_magic_fire_2,
            "magic_fire_3" to R.raw.sfx_magic_fire_3,
            "magic_water_1" to R.raw.sfx_magic_water_1,
            "magic_water_2" to R.raw.sfx_magic_water_2,
            "magic_water_3" to R.raw.sfx_magic_water_3,
            "magic_earth_1" to R.raw.sfx_magic_earth_1,
            "magic_earth_2" to R.raw.sfx_magic_earth_2,
            "magic_earth_3" to R.raw.sfx_magic_earth_3,
            "magic_wind_1" to R.raw.sfx_magic_wind_1,
            "magic_wind_2" to R.raw.sfx_magic_wind_2,
            "magic_wind_3" to R.raw.sfx_magic_wind_3,
            "monster_wolf" to R.raw.sfx_monster_wolf,
            "monster_brute" to R.raw.sfx_monster_brute,
            "monster_wraith" to R.raw.sfx_monster_wraith,
            "monster_die" to R.raw.sfx_monster_die,
            "boss_roar" to R.raw.sfx_boss_roar,
            "boss_die" to R.raw.sfx_boss_die,
            // Character voices (Kael, Lina, Rafah)
            "kael_attack_1" to R.raw.sfx_kael_attack_1,
            "kael_attack_2" to R.raw.sfx_kael_attack_2,
            "kael_cast" to R.raw.sfx_kael_cast,
            "kael_hurt" to R.raw.sfx_kael_hurt,
            "lina_attack_1" to R.raw.sfx_lina_attack_1,
            "lina_attack_2" to R.raw.sfx_lina_attack_2,
            "lina_cast" to R.raw.sfx_lina_cast,
            "lina_hurt" to R.raw.sfx_lina_hurt,
            "rafah_attack_1" to R.raw.sfx_rafah_attack_1,
            "rafah_attack_2" to R.raw.sfx_rafah_attack_2,
            "rafah_cast" to R.raw.sfx_rafah_cast,
            "rafah_hurt" to R.raw.sfx_rafah_hurt,
            "rafah_howl" to R.raw.sfx_rafah_howl,
            // Character weapons & cast charges
            "lina_scissors" to R.raw.sfx_lina_scissors,
            "lina_boomerang" to R.raw.sfx_lina_boomerang,
            "rafah_axe" to R.raw.sfx_rafah_axe,
            "rafah_claw" to R.raw.sfx_rafah_claw,
            "cast_sp" to R.raw.sfx_cast_sp,
            "cast_mp" to R.raw.sfx_cast_mp,
            "cast_heal" to R.raw.sfx_cast_heal,
            // Signature skill & elemental SFX
            "skill_lightning" to R.raw.sfx_skill_lightning,
            "skill_storm" to R.raw.sfx_skill_storm,
            "skill_blizzard" to R.raw.sfx_skill_blizzard,
            "skill_cyclone" to R.raw.sfx_skill_cyclone,
            "skill_volcano" to R.raw.sfx_skill_volcano,
            "skill_dragon" to R.raw.sfx_skill_dragon,
            "skill_mud" to R.raw.sfx_skill_mud,
            "skill_meteor" to R.raw.sfx_skill_meteor,
            "skill_primordial" to R.raw.sfx_skill_primordial,
            "skill_dark_blade" to R.raw.sfx_skill_dark_blade,
            "skill_lina_wave" to R.raw.sfx_skill_lina_wave,
            "skill_lina_shout" to R.raw.sfx_skill_lina_shout,
            // Monster family attack / cast / hurt / death SFX
            "wolf_hurt" to R.raw.sfx_wolf_hurt,
            "wolf_die" to R.raw.sfx_wolf_die,
            "brute_hurt" to R.raw.sfx_brute_hurt,
            "brute_die" to R.raw.sfx_brute_die,
            "wraith_hurt" to R.raw.sfx_wraith_hurt,
            "wraith_die" to R.raw.sfx_wraith_die,
            "crawler_attack" to R.raw.sfx_crawler_attack,
            "crawler_hurt" to R.raw.sfx_crawler_hurt,
            "frog_attack" to R.raw.sfx_frog_attack,
            "frog_hurt" to R.raw.sfx_frog_hurt,
            "frog_die" to R.raw.sfx_frog_die,
            "boss_hurt" to R.raw.sfx_boss_hurt,
            "boss_cast" to R.raw.sfx_boss_cast,
            "monster_cast" to R.raw.sfx_monster_cast,
        )
        for ((key, resId) in entries) {
            if (released.get()) return
            runCatching {
                sfxMap[key] = sp.load(appContext, resId, 1)
            }
        }
    }

    private fun resIdFor(track: MusicTrack): Int? = when (track) {
        MusicTrack.NONE -> null
        MusicTrack.TITLE -> R.raw.music_title
        MusicTrack.BEACH -> R.raw.music_forest
        MusicTrack.FOREST -> R.raw.music_forest
        MusicTrack.GROTTO -> R.raw.music_grotto
        MusicTrack.WORLD_MAP -> R.raw.music_title
        MusicTrack.CAVERN -> R.raw.music_grotto
        MusicTrack.BATTLE -> R.raw.music_battle
        MusicTrack.BOSS_DRYAD -> R.raw.music_boss_dryad
        MusicTrack.VICTORY -> R.raw.music_victory
    }

    /**
     * Bundled Ogg Vorbis BGM tracks sourced from OpenGameArt.org:
     * - TITLE / WORLD_MAP: "The Fall of Arcana" by Matthew Pablo (CC-BY 3.0)
     * - BEACH / FOREST: "Dark Forest Theme" by cynicmusic / The Cynic Project (CC0)
     * - GROTTO / CAVERN: "Dark Cavern Ambient" by Paul Wortmann (CC0)
     * - BATTLE: "Battle Theme A" by cynicmusic / The Cynic Project (CC0)
     * - BOSS_DRYAD: "Heroic Demise [Updated Version]" by Matthew Pablo (CC-BY 3.0)
     * - VICTORY: "Victory Fanfare Short" by cynicmusic / The Cynic Project (CC0)
     */
    private fun volumeFor(track: MusicTrack): Float = when (track) {
        MusicTrack.TITLE -> 0.52f
        MusicTrack.BEACH -> 0.34f
        MusicTrack.FOREST -> 0.50f
        MusicTrack.GROTTO -> 0.44f
        MusicTrack.WORLD_MAP -> 0.48f
        MusicTrack.CAVERN -> 0.50f
        MusicTrack.BATTLE -> 0.56f
        MusicTrack.BOSS_DRYAD -> 0.58f
        MusicTrack.VICTORY -> 0.66f
        MusicTrack.NONE -> 0f
    }

    fun playMusic(track: MusicTrack) {
        if (released.get() || track == currentTrack) return
        currentTrack = track
        targetMusicVolume = volumeFor(track)
        val gen = musicRequestGen.incrementAndGet()
        mainHandler.post {
            if (released.get() || gen != musicRequestGen.get()) return@post
            fadeRunnable?.let { mainHandler.removeCallbacks(it) }
            preparingPlayer?.let { p ->
                preparingPlayer = null
                runCatching { p.release() }
            }
            val oldPlayer = mediaPlayer
            if (track == MusicTrack.NONE) {
                mediaPlayer = null
                fadeOutAndRelease(oldPlayer)
                return@post
            }
            val resId = resIdFor(track) ?: return@post
            val shouldLoop = track != MusicTrack.VICTORY
            val trackTargetVol = targetMusicVolume
            fadeOutAndRelease(oldPlayer)
            mediaPlayer = null
            runCatching {
                val mp = MediaPlayer()
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                val afd = appContext.resources.openRawResourceFd(resId) ?: run {
                    mp.release()
                    return@post
                }
                afd.use {
                    mp.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                }
                mp.isLooping = shouldLoop
                mp.setOnErrorListener { failed, _, _ ->
                    if (preparingPlayer === failed) preparingPlayer = null
                    if (mediaPlayer === failed) mediaPlayer = null
                    runCatching { failed.release() }
                    true
                }
                mp.setOnPreparedListener { ready ->
                    if (preparingPlayer === ready) preparingPlayer = null
                    if (released.get() || gen != musicRequestGen.get()) {
                        runCatching { ready.release() }
                        return@setOnPreparedListener
                    }
                    val startVol = if (muted) 0f else 0.02f
                    runCatching {
                        ready.setVolume(startVol, startVol)
                        mediaPlayer = ready
                        if (!isPaused) ready.start()
                        fadeIn(ready, trackTargetVol)
                    }.onFailure {
                        if (mediaPlayer === ready) mediaPlayer = null
                        runCatching { ready.release() }
                    }
                }
                preparingPlayer = mp
                mp.prepareAsync()
            }
        }
    }

    private fun effectiveMusicVolume(): Float =
        if (muted) 0f else (targetMusicVolume * musicVolumeScale).coerceIn(0f, 1f)

    private fun fadeIn(mp: MediaPlayer, target: Float) {
        var step = 0
        val totalSteps = 10
        val runner = object : Runnable {
            override fun run() {
                if (mp !== mediaPlayer) return
                step++
                val v = if (muted) 0f else (target * musicVolumeScale * (step.toFloat() / totalSteps)).coerceIn(0f, 1f)
                runCatching { mp.setVolume(v, v) }
                if (step < totalSteps) {
                    mainHandler.postDelayed(this, 45L)
                }
            }
        }
        fadeRunnable = runner
        mainHandler.postDelayed(runner, 40L)
    }

    private fun fadeOutAndRelease(old: MediaPlayer?) {
        old ?: return
        var step = 0
        val totalSteps = 6
        val runner = object : Runnable {
            override fun run() {
                step++
                val frac = (1f - step.toFloat() / totalSteps).coerceAtLeast(0f)
                runCatching { old.setVolume(frac * 0.35f, frac * 0.35f) }
                if (step < totalSteps) {
                    mainHandler.postDelayed(this, 35L)
                } else {
                    runCatching {
                        if (old.isPlaying) old.stop()
                        old.release()
                    }
                }
            }
        }
        mainHandler.postDelayed(runner, 30L)
    }

    private fun playSfx(key: String, volume: Float = 1.0f, rate: Float = 1.0f, priority: Int = 1) {
        if (muted || isPaused) return
        val sp = soundPool ?: return
        val id = sfxMap[key] ?: return
        val v = (volume * sfxVolume).coerceIn(0f, 1f)
        runCatching {
            sp.play(id, v, v, priority, 0, rate.coerceIn(0.65f, 1.45f))
        }
    }

    fun playFootstep() {
        lastFootstepIndex = if (lastFootstepIndex == 1) 2 else 1
        val jitter = 0.90f + Random.nextFloat() * 0.22f
        playSfx("footstep_$lastFootstepIndex", volume = 0.38f, rate = jitter, priority = 0)
    }

    fun playDoorOpen() = playSfx("door_open", volume = 0.85f, priority = 2)
    fun playChestOpen() = playSfx("chest_open", volume = 0.85f, priority = 2)
    fun playSaveCrystal() = playSfx("save_crystal", volume = 0.85f, priority = 2)
    fun playBattleStart() = playSfx("battle_start", volume = 0.92f, priority = 3)
    fun playUiSelect() = playSfx("ui_select", volume = 0.72f, rate = 0.98f + Random.nextFloat() * 0.07f, priority = 2)
    fun playCancelHit() = playSfx("cancel_hit", volume = 0.95f, priority = 3)
    fun playGuard() = playSfx("guard", volume = 0.78f, priority = 2)
    fun playPotion() = playSfx("potion", volume = 0.82f, priority = 2)

    fun playSwordSwing(heavy: Boolean = false) {
        val rate = if (heavy) 0.82f else (0.94f + Random.nextFloat() * 0.14f)
        playSfx("sword_swing", volume = if (heavy) 0.82f else 0.65f, rate = rate, priority = 1)
    }

    fun playSwordHit(isCrit: Boolean = false) {
        if (isCrit) {
            playSfx("sword_crit", volume = 0.95f, rate = 0.96f + Random.nextFloat() * 0.08f, priority = 2)
        } else {
            playSfx("sword_hit", volume = 0.80f, rate = 0.92f + Random.nextFloat() * 0.16f, priority = 2)
        }
    }

    fun playHeroVoice(intense: Boolean = false) = playActorAttackVoice(PartyActor.HERO, intense)

    fun playHeroHurt() = playActorHurt(PartyActor.HERO)

    fun playActorAttackVoice(actor: PartyActor, intense: Boolean = false) {
        val prefix = when (actor) {
            PartyActor.HERO -> "kael"
            PartyActor.LINA -> "lina"
            PartyActor.RAFAH -> "rafah"
        }
        val key = if (intense) "${prefix}_attack_2" else "${prefix}_attack_1"
        val jitter = 0.94f + Random.nextFloat() * 0.12f
        playSfx(key, volume = if (intense) 0.88f else 0.72f, rate = jitter, priority = 2)
    }

    fun playActorCastVoice(@Suppress("UNUSED_PARAMETER") actor: PartyActor, isSp: Boolean) {
        // No character voice when starting conjuration; keep only the arcane charge SFX.
        playCastStart(isSp = isSp, isHeal = false)
    }

    fun playActorHurt(actor: PartyActor) {
        val prefix = when (actor) {
            PartyActor.HERO -> "kael"
            PartyActor.LINA -> "lina"
            PartyActor.RAFAH -> "rafah"
        }
        playSfx("${prefix}_hurt", volume = 0.86f, rate = 0.94f + Random.nextFloat() * 0.12f, priority = 2)
    }

    fun playActorWeaponSwing(actor: PartyActor, heavy: Boolean = false) {
        val jitter = 0.93f + Random.nextFloat() * 0.14f
        when (actor) {
            PartyActor.HERO -> playSwordSwing(heavy)
            PartyActor.LINA -> playSfx("lina_scissors", volume = if (heavy) 0.84f else 0.70f, rate = jitter, priority = 2)
            PartyActor.RAFAH -> playSfx("rafah_axe", volume = if (heavy) 0.90f else 0.76f, rate = if (heavy) 0.88f else jitter, priority = 2)
        }
    }

    fun playRafahClaw() = playSfx("rafah_claw", volume = 0.84f, rate = 0.94f + Random.nextFloat() * 0.14f, priority = 2)

    fun playRafahHowl() = playSfx("rafah_howl", volume = 0.92f, rate = 0.97f + Random.nextFloat() * 0.06f, priority = 3)

    fun playCastStart(isSp: Boolean, isHeal: Boolean = false) {
        when {
            isHeal -> playSfx("cast_heal", volume = 0.82f, priority = 2)
            isSp -> playSfx("cast_sp", volume = 0.72f, rate = 0.96f + Random.nextFloat() * 0.08f, priority = 2)
            else -> playSfx("cast_mp", volume = 0.76f, rate = 0.96f + Random.nextFloat() * 0.08f, priority = 2)
        }
    }

    fun playBuff() = playSfx("magic_buff", volume = 0.82f, priority = 2)

    fun playMagic(element: ElementType?, grade: Int) {
        val tier = grade.coerceIn(1, 3)
        val elKey = when (element) {
            ElementType.FIRE -> "fire"
            ElementType.WATER -> "water"
            ElementType.EARTH -> "earth"
            ElementType.WIND -> "wind"
            null -> "fire"
        }
        playSfx("magic_${elKey}_$tier", volume = 0.88f + tier * 0.04f, priority = 3)
    }

    fun playSkillSfx(skillId: String?, element: ElementType?, grade: Int) {
        when (skillId) {
            "mp2_lightning" -> playSfx("skill_lightning", volume = 0.98f, priority = 3)
            "mp3_storm" -> playSfx("skill_storm", volume = 1.0f, priority = 3)
            "mp2_snow", "sp_6" -> playSfx("skill_blizzard", volume = 0.96f, priority = 3)
            "mp2_cyclone" -> playSfx("skill_cyclone", volume = 0.94f, priority = 3)
            "mp2_volcano", "sp_7" -> playSfx("skill_volcano", volume = 0.98f, priority = 3)
            "mp2_dragon", "sp_8" -> playSfx("skill_dragon", volume = 1.0f, priority = 3)
            "mp2_mud" -> playSfx("skill_mud", volume = 0.94f, priority = 3)
            "mp3_magma" -> playSfx("skill_meteor", volume = 1.0f, priority = 3)
            "mp3_primordial" -> playSfx("skill_primordial", volume = 1.0f, priority = 3)
            "sp_3", "sp_5" -> playSfx("skill_dark_blade", volume = 0.92f, priority = 3)
            "sp_4" -> {
                playSfx("skill_lightning", volume = 0.78f, rate = 1.18f, priority = 3)
                playBuff()
            }
            "lina_1" -> playSfx("lina_boomerang", volume = 0.86f, priority = 2)
            "lina_2" -> playSfx("lina_scissors", volume = 0.88f, priority = 2)
            "lina_3" -> {
                playSfx("skill_lina_shout", volume = 0.92f, priority = 3)
                playBuff()
            }
            "lina_4" -> playSfx("cast_heal", volume = 0.90f, priority = 3)
            "lina_5", "lina_7" -> playSfx("skill_lina_wave", volume = 0.95f, priority = 3)
            "lina_6" -> {
                playSfx("lina_scissors", volume = 0.82f, rate = 1.12f, priority = 2)
                playSfx("skill_cyclone", volume = 0.84f, rate = 1.08f, priority = 3)
            }
            "rafah_1", "rafah_3", "rafah_6" -> playSfx("rafah_axe", volume = 0.96f, rate = if (skillId == "rafah_6") 0.84f else 0.96f, priority = 3)
            "rafah_2", "rafah_5" -> playRafahClaw()
            "rafah_4" -> {
                playRafahHowl()
                playBuff()
            }
            else -> playMagic(element, grade)
        }
    }

    fun playMonsterSound(archetype: MonsterArchetype) = playMonsterAttack(archetype)

    fun playMonsterAttack(archetype: MonsterArchetype) {
        val rate = 0.90f + Random.nextFloat() * 0.18f
        when (archetype) {
            MonsterArchetype.STALKER -> playSfx("monster_wolf", volume = 0.78f, rate = rate, priority = 2)
            MonsterArchetype.SPECTRAL_WOLF -> playSfx("monster_wolf", volume = 0.78f, rate = rate * 1.15f, priority = 2)
            MonsterArchetype.BRUTE -> playSfx("monster_brute", volume = 0.88f, rate = rate, priority = 2)
            MonsterArchetype.WRAITH -> playSfx("monster_wraith", volume = 0.76f, rate = rate, priority = 2)
            MonsterArchetype.CAVE_CRAWLER -> playSfx("crawler_attack", volume = 0.82f, rate = rate, priority = 2)
            MonsterArchetype.STONE_GOLEM -> playSfx("monster_brute", volume = 0.96f, rate = rate * 0.72f, priority = 2)
            MonsterArchetype.ABYSSAL_BAT -> playSfx("monster_wraith", volume = 0.82f, rate = rate * 1.38f, priority = 2)
            MonsterArchetype.FROG_AGILE -> playSfx("frog_attack", volume = 0.78f, rate = rate * 1.18f, priority = 2)
            MonsterArchetype.FROG_MAGIC_RES -> playSfx("frog_attack", volume = 0.84f, rate = rate * 0.78f, priority = 2)
            MonsterArchetype.STRAW_DUMMY -> playBuff()
            MonsterArchetype.DRYAD_CORE,
            MonsterArchetype.DRYAD_LEFT_ARM,
            MonsterArchetype.DRYAD_RIGHT_ARM -> playSfx("boss_roar", volume = 0.95f, rate = rate, priority = 3)
        }
    }

    fun playMonsterCast(archetype: MonsterArchetype) {
        val rate = 0.94f + Random.nextFloat() * 0.12f
        when (archetype) {
            MonsterArchetype.STRAW_DUMMY -> playBuff()
            MonsterArchetype.DRYAD_CORE,
            MonsterArchetype.DRYAD_LEFT_ARM,
            MonsterArchetype.DRYAD_RIGHT_ARM -> playSfx("boss_cast", volume = 0.96f, rate = rate, priority = 3)
            else -> playSfx("monster_cast", volume = 0.84f, rate = rate, priority = 2)
        }
    }

    fun playMonsterHurt(archetype: MonsterArchetype) {
        val now = System.currentTimeMillis()
        if (now - lastMonsterHurtMs < 130L) return
        lastMonsterHurtMs = now
        val rate = 0.92f + Random.nextFloat() * 0.16f
        when (archetype) {
            MonsterArchetype.STALKER -> playSfx("wolf_hurt", volume = 0.78f, rate = rate, priority = 2)
            MonsterArchetype.SPECTRAL_WOLF -> playSfx("wolf_hurt", volume = 0.76f, rate = rate * 1.16f, priority = 2)
            MonsterArchetype.BRUTE -> playSfx("brute_hurt", volume = 0.84f, rate = rate, priority = 2)
            MonsterArchetype.STONE_GOLEM -> playSfx("brute_hurt", volume = 0.90f, rate = rate * 0.72f, priority = 2)
            MonsterArchetype.WRAITH -> playSfx("wraith_hurt", volume = 0.78f, rate = rate, priority = 2)
            MonsterArchetype.ABYSSAL_BAT -> playSfx("wraith_hurt", volume = 0.76f, rate = rate * 1.32f, priority = 2)
            MonsterArchetype.CAVE_CRAWLER -> playSfx("crawler_hurt", volume = 0.80f, rate = rate, priority = 2)
            MonsterArchetype.FROG_AGILE -> playSfx("frog_hurt", volume = 0.78f, rate = rate * 1.14f, priority = 2)
            MonsterArchetype.FROG_MAGIC_RES -> playSfx("frog_hurt", volume = 0.82f, rate = rate * 0.76f, priority = 2)
            MonsterArchetype.STRAW_DUMMY -> playSfx("brute_hurt", volume = 0.72f, rate = rate * 1.18f, priority = 1)
            MonsterArchetype.DRYAD_CORE,
            MonsterArchetype.DRYAD_LEFT_ARM,
            MonsterArchetype.DRYAD_RIGHT_ARM -> playSfx("boss_hurt", volume = 0.92f, rate = rate, priority = 3)
        }
    }

    fun playMonsterDie(archetype: MonsterArchetype, isBoss: Boolean) {
        if (isBoss) {
            playSfx("boss_die", volume = 1.0f, priority = 3)
            return
        }
        val rate = 0.92f + Random.nextFloat() * 0.14f
        when (archetype) {
            MonsterArchetype.STALKER -> playSfx("wolf_die", volume = 0.88f, rate = rate, priority = 2)
            MonsterArchetype.SPECTRAL_WOLF -> playSfx("wolf_die", volume = 0.86f, rate = rate * 1.15f, priority = 2)
            MonsterArchetype.BRUTE -> playSfx("brute_die", volume = 0.92f, rate = rate, priority = 2)
            MonsterArchetype.STONE_GOLEM -> playSfx("brute_die", volume = 0.96f, rate = rate * 0.72f, priority = 2)
            MonsterArchetype.WRAITH -> playSfx("wraith_die", volume = 0.86f, rate = rate, priority = 2)
            MonsterArchetype.ABYSSAL_BAT -> playSfx("wraith_die", volume = 0.84f, rate = rate * 1.28f, priority = 2)
            MonsterArchetype.FROG_AGILE -> playSfx("frog_die", volume = 0.84f, rate = rate * 1.12f, priority = 2)
            MonsterArchetype.FROG_MAGIC_RES -> playSfx("frog_die", volume = 0.86f, rate = rate * 0.76f, priority = 2)
            else -> playSfx("monster_die", volume = 0.85f, rate = rate, priority = 2)
        }
    }

    fun playMonsterDie(isBoss: Boolean) {
        if (isBoss) {
            playSfx("boss_die", volume = 1.0f, priority = 3)
        } else {
            playSfx("monster_die", volume = 0.85f, rate = 0.92f + Random.nextFloat() * 0.14f, priority = 2)
        }
    }

    fun playBossRoar() = playSfx("boss_roar", volume = 0.96f, priority = 3)

    fun setMuted(muted: Boolean) {
        this.muted = muted
        mainHandler.post {
            val v = effectiveMusicVolume()
            runCatching { mediaPlayer?.setVolume(v, v) }
        }
    }

    fun setMasterMuted(muted: Boolean) = setMuted(muted)

    fun setMusicVolume(volume: Float) {
        musicVolumeScale = volume.coerceIn(0f, 1f)
        mainHandler.post {
            val v = effectiveMusicVolume()
            runCatching { mediaPlayer?.setVolume(v, v) }
        }
    }

    fun setSfxVolume(volume: Float) {
        sfxVolume = volume.coerceIn(0f, 1f)
    }

    fun onPause() {
        isPaused = true
        mainHandler.post {
            runCatching {
                mediaPlayer?.let { if (it.isPlaying) it.pause() }
            }
        }
    }

    fun onResume() {
        isPaused = false
        mainHandler.post {
            runCatching {
                mediaPlayer?.let { if (!it.isPlaying && currentTrack != MusicTrack.NONE) it.start() }
            }
        }
    }

    fun release() {
        released.set(true)
        musicRequestGen.incrementAndGet()
        bgExecutor.shutdownNow()
        mainHandler.post {
            fadeRunnable?.let { mainHandler.removeCallbacks(it) }
            preparingPlayer?.let { p ->
                preparingPlayer = null
                runCatching { p.release() }
            }
            runCatching {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            }
            mediaPlayer = null
            runCatching { soundPool?.release() }
        }
    }
}
