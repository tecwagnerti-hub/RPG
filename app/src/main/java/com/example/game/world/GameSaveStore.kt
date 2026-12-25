package com.example.game.world

import android.content.Context
import com.example.game.geometry.MonsterArchetype
import org.json.JSONArray
import org.json.JSONObject

data class SavedGameData(
    val stats: PlayerStats,
    val zone: WorldZone,
    val heroX: Float,
    val heroZ: Float,
    val heroYaw: Float,
    val doorOpened: Boolean,
    val chestOpened: Boolean,
    val oldManState: OldManState,
    val dryadDefeated: Boolean,
    val labyrinthSeed: Long,
    val aliveMonsterIds: Set<Int>,
    val savedAtMillis: Long = System.currentTimeMillis(),
    val cavernChestOpened: Boolean = false,
    val aliveCavernMonsterIds: Set<Int> = emptySet(),
    val cavernFloor: Int = 1,
    val linaJoined: Boolean = false,
    val linaHp: Int = 190,
    val linaMaxHp: Int = 190,
    val linaSp: Int = 80,
    val linaMp: Int = 60,
    val linaLevel: Int = 10,
    val openedCavernChestIds: Set<String> = emptySet(),
    val solvedCavernPuzzleIds: Set<String> = emptySet(),
    val storyFlags: Set<String> = emptySet(),
    val worldExitUnlocked: Boolean = false,
    val rafahJoined: Boolean = false,
    val rafahHp: Int = 260,
    val rafahMaxHp: Int = 260,
    val rafahSp: Int = 100,
    val rafahMp: Int = 40,
    val rafahLevel: Int = 12,
    val fieldLeader: PartyActor = PartyActor.HERO,
    val interiorId: String = "",
)

data class SaveSlotSummary(
    val slot: Int, // 1..3
    val occupied: Boolean,
    val level: Int = 1,
    val zone: WorldZone = WorldZone.LABYRINTH,
    val hp: Int = 0,
    val maxHp: Int = 0,
    val coins: Int = 0,
    val dryadDefeated: Boolean = false,
    val savedAtMillis: Long = 0L,
)

/**
 * 3-slot persistent local save store (SharedPreferences + JSON) with automatic
 * backward-compatible migration of any legacy single-slot save into Slot 1.
 */
class GameSaveStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        migrateLegacySaveIfNeeded()
    }

    private fun slotKey(slot: Int): String = "save_slot_${slot.coerceIn(1, SLOT_COUNT)}_json"

    private fun migrateLegacySaveIfNeeded() {
        val legacy = prefs.getString(KEY_LEGACY_SAVE_JSON, null) ?: return
        if (!prefs.contains(slotKey(1))) {
            prefs.edit()
                .putString(slotKey(1), legacy)
                .remove(KEY_LEGACY_SAVE_JSON)
                .apply()
        } else {
            prefs.edit().remove(KEY_LEGACY_SAVE_JSON).apply()
        }
    }

    fun hasSave(): Boolean = (1..SLOT_COUNT).any { prefs.contains(slotKey(it)) }

    fun hasSlot(slot: Int): Boolean = prefs.contains(slotKey(slot))

    fun listSlotSummaries(): List<SaveSlotSummary> = (1..SLOT_COUNT).map { slot ->
        val data = load(slot)
        if (data == null) {
            SaveSlotSummary(slot = slot, occupied = false)
        } else {
            SaveSlotSummary(
                slot = slot,
                occupied = true,
                level = data.stats.level,
                zone = data.zone,
                hp = data.stats.hp,
                maxHp = data.stats.maxHp,
                coins = data.stats.coins,
                dryadDefeated = data.dryadDefeated,
                savedAtMillis = data.savedAtMillis,
            )
        }
    }

    fun save(data: SavedGameData, slot: Int = 1) {
        val safeSlot = slot.coerceIn(1, SLOT_COUNT)
        prefs.edit().putString(slotKey(safeSlot), encodeSavedGameData(data)).apply()
    }

    /**
     * Persists a separate crash/background-kill recovery checkpoint synchronously via commit()
     * so minimizing during a phone call or heavy app switch never loses progress.
     */
    fun saveAutoResume(data: SavedGameData) {
        prefs.edit()
            .putString(KEY_AUTO_RESUME_JSON, encodeSavedGameData(data))
            .putBoolean(KEY_AUTO_RESUME_CLEAN_EXIT, false)
            .commit()
    }

    fun hasPendingAutoResume(): Boolean =
        prefs.contains(KEY_AUTO_RESUME_JSON) && !prefs.getBoolean(KEY_AUTO_RESUME_CLEAN_EXIT, true)

    fun loadAutoResume(): SavedGameData? {
        val raw = prefs.getString(KEY_AUTO_RESUME_JSON, null) ?: return null
        return decodeSavedGameData(raw)
    }

    fun markCleanExit() {
        prefs.edit().putBoolean(KEY_AUTO_RESUME_CLEAN_EXIT, true).commit()
    }

    fun clearAutoResume() {
        prefs.edit()
            .remove(KEY_AUTO_RESUME_JSON)
            .putBoolean(KEY_AUTO_RESUME_CLEAN_EXIT, true)
            .apply()
    }

    private fun encodeSavedGameData(data: SavedGameData): String {
        val s = data.stats
        val obj = JSONObject().apply {
            put("savedAtMillis", if (data.savedAtMillis > 0L) data.savedAtMillis else System.currentTimeMillis())
            put("zone", data.zone.name)
            put("heroX", data.heroX.toDouble())
            put("heroZ", data.heroZ.toDouble())
            put("heroYaw", data.heroYaw.toDouble())
            put("doorOpened", data.doorOpened)
            put("chestOpened", data.chestOpened)
            put("cavernChestOpened", data.cavernChestOpened)
            put("oldManState", data.oldManState.name)
            put("dryadDefeated", data.dryadDefeated)
            put("labyrinthSeed", data.labyrinthSeed)
            put("cavernFloor", data.cavernFloor)
            put("linaJoined", data.linaJoined)
            put("linaHp", data.linaHp)
            put("linaMaxHp", data.linaMaxHp)
            put("linaSp", data.linaSp)
            put("linaMp", data.linaMp)
            put("linaLevel", data.linaLevel)
            put("rafahJoined", data.rafahJoined)
            put("rafahHp", data.rafahHp)
            put("rafahMaxHp", data.rafahMaxHp)
            put("rafahSp", data.rafahSp)
            put("rafahMp", data.rafahMp)
            put("rafahLevel", data.rafahLevel)
            put("fieldLeader", data.fieldLeader.name)
            put("interiorId", data.interiorId)

            val aliveArr = JSONArray()
            data.aliveMonsterIds.forEach { aliveArr.put(it) }
            put("aliveMonsterIds", aliveArr)

            val aliveCavernArr = JSONArray()
            data.aliveCavernMonsterIds.forEach { aliveCavernArr.put(it) }
            put("aliveCavernMonsterIds", aliveCavernArr)

            val openedChestsArr = JSONArray()
            data.openedCavernChestIds.forEach { openedChestsArr.put(it) }
            put("openedCavernChestIds", openedChestsArr)

            val solvedPuzzlesArr = JSONArray()
            data.solvedCavernPuzzleIds.forEach { solvedPuzzlesArr.put(it) }
            put("solvedCavernPuzzleIds", solvedPuzzlesArr)

            val flagsArr = JSONArray()
            data.storyFlags.forEach { flagsArr.put(it) }
            put("storyFlags", flagsArr)
            put("worldExitUnlocked", data.worldExitUnlocked)

            val statsObj = JSONObject().apply {
                put("hp", s.hp)
                put("fury", s.fury)
                put("mp", s.mp)
                put("level", s.level)
                put("xp", s.xp)
                put("xpToNext", s.xpToNext)
                put("coins", s.coins)
                put("potions", s.potions)
                put("ethers", s.ethers)
                put("baseAtk", s.baseAtk)
                put("baseDef", s.baseDef)
                put("baseMaxHp", s.baseMaxHp)
                put("baseMaxFury", s.baseMaxFury)
                put("baseMaxMp", s.baseMaxMp)
                put("hasIceGland", s.hasIceGland)
                put("hasDoorKey", s.hasDoorKey)
                put("equippedWeaponId", s.equippedWeaponId ?: JSONObject.NULL)
                put("equippedArmorId", s.equippedArmorId ?: JSONObject.NULL)
                put("equippedNecklaceId", s.equippedNecklaceId ?: JSONObject.NULL)
                put("equippedBraceletId", s.equippedBraceletId ?: JSONObject.NULL)

                val ownedArr = JSONArray()
                s.ownedEquipmentIds.forEach { ownedArr.put(it) }
                put("ownedEquipmentIds", ownedArr)

                val dropsObj = JSONObject()
                s.drops.forEach { (k, v) -> dropsObj.put(k, v) }
                put("drops", dropsObj)

                val spObj = JSONObject()
                s.spSkillProgress.forEach { (k, v) -> spObj.put(k, v.toDouble()) }
                put("spSkillProgress", spObj)

                val elObj = JSONObject()
                s.elementMastery.forEach { (k, v) -> elObj.put(k.name, v.toDouble()) }
                put("elementMastery", elObj)

                val mpObj = JSONObject()
                s.mpDirectProgress.forEach { (k, v) -> mpObj.put(k, v.toDouble()) }
                put("mpDirectProgress", mpObj)

                val knownArr = JSONArray()
                s.knownEnemyArchetypes.forEach { knownArr.put(it.name) }
                put("knownEnemyArchetypes", knownArr)
            }
            put("stats", statsObj)
        }
        return obj.toString()
    }

    fun load(slot: Int = 1): SavedGameData? {
        val raw = prefs.getString(slotKey(slot.coerceIn(1, SLOT_COUNT)), null) ?: return null
        return decodeSavedGameData(raw)
    }

    private fun decodeSavedGameData(raw: String): SavedGameData? {
        return runCatching {
            val obj = JSONObject(raw)
            val sObj = obj.getJSONObject("stats")

            val owned = mutableSetOf<String>()
            val ownedArr = sObj.optJSONArray("ownedEquipmentIds")
            if (ownedArr != null) {
                for (i in 0 until ownedArr.length()) owned.add(ownedArr.getString(i))
            } else {
                owned.addAll(RpgCatalog.starterOwnedEquipmentIds)
            }

            val drops = mutableMapOf<String, Int>()
            sObj.optJSONObject("drops")?.let { dObj ->
                dObj.keys().forEach { k -> drops[k] = dObj.optInt(k, 0) }
            }

            val spProg = mutableMapOf<String, Float>()
            sObj.optJSONObject("spSkillProgress")?.let { mObj ->
                mObj.keys().forEach { k -> spProg[k] = mObj.optDouble(k, 0.0).toFloat() }
            }

            val elMastery = mutableMapOf<ElementType, Float>()
            sObj.optJSONObject("elementMastery")?.let { mObj ->
                mObj.keys().forEach { k ->
                    runCatching { ElementType.valueOf(k) }.getOrNull()?.let { el ->
                        elMastery[el] = mObj.optDouble(k, 0.0).toFloat()
                    }
                }
            }

            val mpProg = mutableMapOf<String, Float>()
            sObj.optJSONObject("mpDirectProgress")?.let { mObj ->
                mObj.keys().forEach { k -> mpProg[k] = mObj.optDouble(k, 0.0).toFloat() }
            }

            val known = mutableSetOf<MonsterArchetype>()
            sObj.optJSONArray("knownEnemyArchetypes")?.let { kArr ->
                for (i in 0 until kArr.length()) {
                    runCatching { MonsterArchetype.valueOf(kArr.getString(i)) }.getOrNull()?.let { known.add(it) }
                }
            }

            val aliveIds = mutableSetOf<Int>()
            obj.optJSONArray("aliveMonsterIds")?.let { aArr ->
                for (i in 0 until aArr.length()) aliveIds.add(aArr.getInt(i))
            }

            val aliveCavernIds = mutableSetOf<Int>()
            obj.optJSONArray("aliveCavernMonsterIds")?.let { aArr ->
                for (i in 0 until aArr.length()) aliveCavernIds.add(aArr.getInt(i))
            }

            val stats = PlayerStats(
                hp = sObj.optInt("hp", 130),
                fury = sObj.optInt("fury", 45),
                mp = sObj.optInt("mp", 60),
                level = sObj.optInt("level", 1),
                xp = sObj.optInt("xp", 0),
                xpToNext = sObj.optInt("xpToNext", 60),
                coins = sObj.optInt("coins", 0),
                potions = sObj.optInt("potions", 3),
                ethers = sObj.optInt("ethers", 2),
                baseAtk = sObj.optInt("baseAtk", 10),
                baseDef = sObj.optInt("baseDef", 4),
                baseMaxHp = sObj.optInt("baseMaxHp", 110),
                baseMaxFury = sObj.optInt("baseMaxFury", 100),
                baseMaxMp = sObj.optInt("baseMaxMp", 45),
                hasIceGland = sObj.optBoolean("hasIceGland", false),
                hasDoorKey = sObj.optBoolean("hasDoorKey", false),
                drops = drops,
                ownedEquipmentIds = owned,
                equippedWeaponId = sObj.optString("equippedWeaponId").takeIf { it.isNotEmpty() && it != "null" },
                equippedArmorId = sObj.optString("equippedArmorId").takeIf { it.isNotEmpty() && it != "null" },
                equippedNecklaceId = sObj.optString("equippedNecklaceId").takeIf { it.isNotEmpty() && it != "null" },
                equippedBraceletId = sObj.optString("equippedBraceletId").takeIf { it.isNotEmpty() && it != "null" },
                spSkillProgress = spProg,
                elementMastery = elMastery,
                mpDirectProgress = mpProg,
                knownEnemyArchetypes = known,
            ).withRecomputedGear()

            val openedChests = mutableSetOf<String>()
            obj.optJSONArray("openedCavernChestIds")?.let { arr ->
                for (i in 0 until arr.length()) openedChests.add(arr.getString(i))
            }
            val solvedPuzzles = mutableSetOf<String>()
            obj.optJSONArray("solvedCavernPuzzleIds")?.let { arr ->
                for (i in 0 until arr.length()) solvedPuzzles.add(arr.getString(i))
            }
            val storyFlags = mutableSetOf<String>()
            obj.optJSONArray("storyFlags")?.let { arr ->
                for (i in 0 until arr.length()) storyFlags.add(arr.getString(i))
            }

            SavedGameData(
                stats = stats,
                zone = runCatching { WorldZone.valueOf(obj.optString("zone", WorldZone.GROTTO.name)) }.getOrDefault(WorldZone.GROTTO),
                heroX = obj.optDouble("heroX", -2.2).toFloat(),
                heroZ = obj.optDouble("heroZ", 11.4).toFloat(),
                heroYaw = obj.optDouble("heroYaw", 3.14).toFloat(),
                doorOpened = obj.optBoolean("doorOpened", true),
                chestOpened = obj.optBoolean("chestOpened", false),
                oldManState = runCatching { OldManState.valueOf(obj.optString("oldManState", OldManState.GONE.name)) }.getOrDefault(OldManState.GONE),
                dryadDefeated = obj.optBoolean("dryadDefeated", false),
                labyrinthSeed = obj.optLong("labyrinthSeed", 1L),
                aliveMonsterIds = aliveIds,
                savedAtMillis = obj.optLong("savedAtMillis", 0L),
                cavernChestOpened = obj.optBoolean("cavernChestOpened", false),
                aliveCavernMonsterIds = aliveCavernIds,
                cavernFloor = obj.optInt("cavernFloor", 1).coerceIn(1, CavernMap.FLOOR_COUNT),
                linaJoined = obj.optBoolean("linaJoined", false),
                linaHp = obj.optInt("linaHp", 190),
                linaMaxHp = obj.optInt("linaMaxHp", 190),
                linaSp = obj.optInt("linaSp", 80),
                linaMp = obj.optInt("linaMp", 60),
                linaLevel = obj.optInt("linaLevel", 10),
                openedCavernChestIds = openedChests,
                solvedCavernPuzzleIds = solvedPuzzles,
                storyFlags = storyFlags,
                worldExitUnlocked = obj.optBoolean("worldExitUnlocked", false),
                rafahJoined = obj.optBoolean("rafahJoined", false),
                rafahHp = obj.optInt("rafahHp", 260),
                rafahMaxHp = obj.optInt("rafahMaxHp", 260),
                rafahSp = obj.optInt("rafahSp", 100),
                rafahMp = obj.optInt("rafahMp", 40),
                rafahLevel = obj.optInt("rafahLevel", 12),
                fieldLeader = runCatching { PartyActor.valueOf(obj.optString("fieldLeader", PartyActor.HERO.name)) }.getOrDefault(PartyActor.HERO),
                interiorId = obj.optString("interiorId", ""),
            )
        }.getOrNull()
    }

    fun deleteSlot(slot: Int) {
        prefs.edit().remove(slotKey(slot.coerceIn(1, SLOT_COUNT))).apply()
    }

    fun clear() {
        val e = prefs.edit()
            .remove(KEY_LEGACY_SAVE_JSON)
            .remove(KEY_AUTO_RESUME_JSON)
            .remove(KEY_AUTO_RESUME_CLEAN_EXIT)
        for (i in 1..SLOT_COUNT) e.remove(slotKey(i))
        e.apply()
    }

    companion object {
        const val SLOT_COUNT = 3
        private const val PREFS_NAME = "lamina_negra_save"
        private const val KEY_LEGACY_SAVE_JSON = "save_state_json"
        private const val KEY_AUTO_RESUME_JSON = "auto_resume_json"
        private const val KEY_AUTO_RESUME_CLEAN_EXIT = "auto_resume_clean_exit"
    }
}
