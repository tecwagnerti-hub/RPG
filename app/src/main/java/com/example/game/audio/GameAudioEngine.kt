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
            .setMaxStreams(10)
            .setAudioAttributes(attrs)
            .build()
    }.getOrNull()

    private val sfxMap = ConcurrentHashMap<String, Int>()
    private var lastFootstepIndex = 0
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
    fun playUiSelect() = playSfx("ui_select", volume = 0.55f, rate = 0.96f + Random.nextFloat() * 0.08f, priority = 1)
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

    fun playHeroVoice(intense: Boolean = false) {
        val key = if (intense) "hero_voice_2" else "hero_voice_1"
        playSfx(key, volume = if (intense) 0.85f else 0.68f, rate = 0.95f + Random.nextFloat() * 0.10f, priority = 2)
    }

    fun playHeroHurt() = playSfx("hero_voice_hurt", volume = 0.82f, rate = 0.94f + Random.nextFloat() * 0.12f, priority = 2)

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

    fun playMonsterSound(archetype: MonsterArchetype) {
        val rate = 0.90f + Random.nextFloat() * 0.18f
        when (archetype) {
            MonsterArchetype.STALKER -> playSfx("monster_wolf", volume = 0.78f, rate = rate, priority = 2)
            MonsterArchetype.SPECTRAL_WOLF -> playSfx("monster_wolf", volume = 0.78f, rate = rate * 1.15f, priority = 2)
            MonsterArchetype.BRUTE -> playSfx("monster_brute", volume = 0.88f, rate = rate, priority = 2)
            MonsterArchetype.WRAITH -> playSfx("monster_wraith", volume = 0.76f, rate = rate, priority = 2)
            MonsterArchetype.CAVE_CRAWLER -> playSfx("monster_brute", volume = 0.74f, rate = rate * 1.32f, priority = 2)
            MonsterArchetype.STONE_GOLEM -> playSfx("monster_brute", volume = 0.96f, rate = rate * 0.72f, priority = 2)
            MonsterArchetype.ABYSSAL_BAT -> playSfx("monster_wraith", volume = 0.80f, rate = rate * 1.38f, priority = 2)
            MonsterArchetype.FROG_AGILE -> playSfx("monster_wolf", volume = 0.70f, rate = rate * 1.48f, priority = 2)
            MonsterArchetype.FROG_MAGIC_RES -> playSfx("monster_wraith", volume = 0.76f, rate = rate * 0.78f, priority = 2)
            MonsterArchetype.DRYAD_CORE,
            MonsterArchetype.DRYAD_LEFT_ARM,
            MonsterArchetype.DRYAD_RIGHT_ARM -> playSfx("boss_roar", volume = 0.95f, rate = rate, priority = 3)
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
