package com.example

import com.example.game.geometry.MonsterArchetype
import com.example.game.math.Vec3
import com.example.game.world.BATTLE_ARENA_RADIUS
import com.example.game.world.BattleFormationGenerator
import com.example.game.world.BuffType
import com.example.game.world.RpgCatalog
import com.example.game.world.computeIceGlandDropChance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class ExampleUnitTest {
    @Test
    fun battleFormationsAlwaysContainLeaderAndHaveTwoOrThreeEnemies() {
        val roaming = listOf(
            MonsterArchetype.STALKER,
            MonsterArchetype.BRUTE,
            MonsterArchetype.WRAITH,
            MonsterArchetype.SPECTRAL_WOLF,
        )
        for (archetype in roaming) {
            for (encounter in 0..5) {
                val formation = BattleFormationGenerator.buildFormation(archetype, encounter)
                assertTrue("Formation size should be 2 or 3 for $archetype #$encounter", formation.size in 2..3)
                assertEquals("Slot 0 must match roaming leader", archetype, formation.first())
            }
        }
    }

    @Test
    fun dryadBossFormationHasCoreAndBothArms() {
        val dryad = BattleFormationGenerator.buildDryadBossFormation()
        assertEquals(
            listOf(
                MonsterArchetype.DRYAD_CORE,
                MonsterArchetype.DRYAD_LEFT_ARM,
                MonsterArchetype.DRYAD_RIGHT_ARM,
            ),
            dryad,
        )
    }

    @Test
    fun battleFormationsIncludeMixedAndTripleSamePatterns() {
        val wolfMixed = BattleFormationGenerator.buildFormation(MonsterArchetype.SPECTRAL_WOLF, 0)
        val wolfTriple = BattleFormationGenerator.buildFormation(MonsterArchetype.SPECTRAL_WOLF, 1)
        assertEquals(3, wolfMixed.size)
        assertEquals(2, wolfMixed.toSet().size)
        assertEquals(listOf(MonsterArchetype.SPECTRAL_WOLF, MonsterArchetype.SPECTRAL_WOLF, MonsterArchetype.SPECTRAL_WOLF), wolfTriple)

        val labels = BattleFormationGenerator.buildDisplayLabels(wolfMixed)
        assertEquals(listOf("Lobo-Espectral A", "Lobo-Espectral B", "Lobo Sombrio"), labels)
    }

    @Test
    fun battleArenaClampAndRepositionStayInsideOpenClearing() {
        val farPoint = Vec3(40f, 0f, -30f)
        val clamped = BattleFormationGenerator.clampToBattleArena(farPoint, entityRadius = 0.8f)
        val dist = hypot(clamped.x.toDouble(), clamped.z.toDouble()).toFloat()
        assertTrue("Clamped dist $dist must fit inside arena", dist <= BATTLE_ARENA_RADIUS - 0.79f)

        val opponents = listOf(Vec3(0f, 0f, -3.5f), Vec3(-3.3f, 0f, -2.1f), Vec3(3.3f, 0f, -2.1f))
        val spot = BattleFormationGenerator.pickBattleArenaSpot(
            opponentPositions = opponents,
            preferredAngleRad = 0.25f,
            desiredRadius = 4.6f,
            entityRadius = 0.56f,
        )
        val spotDist = hypot(spot.x.toDouble(), spot.z.toDouble()).toFloat()
        assertTrue("Spot dist $spotDist must fit inside arena", spotDist <= BATTLE_ARENA_RADIUS - 0.55f)
        for (op in opponents) {
            val sep = hypot((spot.x - op.x).toDouble(), (spot.z - op.z).toDouble()).toFloat()
            assertTrue("Spot must stay clear of opponents (sep=$sep)", sep >= 1.8f)
        }
    }

    @Test
    fun loweredIceGlandDropCurveGuaranteesLastWolf() {
        val firstChance = computeIceGlandDropChance(aliveWolvesBeforeKill = 7, totalWolves = 7)
        val midChance = computeIceGlandDropChance(aliveWolvesBeforeKill = 4, totalWolves = 7)
        val lastChance = computeIceGlandDropChance(aliveWolvesBeforeKill = 1, totalWolves = 7)
        assertTrue("Initial drop chance should be low (~4%), got $firstChance", firstChance <= 0.05f)
        assertTrue("Mid drop chance should rise moderately, got $midChance", midChance in 0.05f..0.25f)
        assertEquals(1.0f, lastChance, 0.001f)
    }

    @Test
    fun ipSpeedsAreSlowedAndElementalBuffsExist() {
        assertTrue(BattleFormationGenerator.baseIpSpeedFor(MonsterArchetype.SPECTRAL_WOLF) <= 15f)
        assertTrue(BattleFormationGenerator.baseIpSpeedFor(MonsterArchetype.DRYAD_CORE) <= 12f)
        val buffTypes = RpgCatalog.mpSkills.map { it.buffType }.toSet()
        assertTrue(BuffType.ATK_UP in buffTypes)
        assertTrue(BuffType.DEF_UP in buffTypes)
        assertTrue(BuffType.SPD_UP in buffTypes)
        assertTrue(BuffType.HEAL in buffTypes)

        val offensiveG1 = RpgCatalog.mpSkills.filter { it.grade == 1 && it.buffType == null && it.healHp == 0 }
        assertTrue(offensiveG1.all { it.powerMult >= 1.9f })
    }

    @Test
    fun dryadStatsAreBuffedAndAllFiveMonsterStatesExist() {
        assertTrue("Dryad core HP should be >= 1000", MonsterArchetype.DRYAD_CORE.baseHp >= 1000)
        assertTrue("Dryad core DEF should be >= 0.35", MonsterArchetype.DRYAD_CORE.baseDef >= 0.35f)
        assertTrue("Dryad arms HP should be >= 400", MonsterArchetype.DRYAD_LEFT_ARM.baseHp >= 400)
        assertTrue("Dryad arms DEF should be >= 0.25", MonsterArchetype.DRYAD_RIGHT_ARM.baseDef >= 0.25f)

        assertEquals(
            setOf(
                com.example.game.engine.EnemyAttackAnim.IDLE_BREATHING,
                com.example.game.engine.EnemyAttackAnim.WALKING,
                com.example.game.engine.EnemyAttackAnim.CONJURING,
                com.example.game.engine.EnemyAttackAnim.ATTACKING,
                com.example.game.engine.EnemyAttackAnim.DEAD,
            ),
            com.example.game.engine.EnemyAttackAnim.entries.toSet(),
        )
        assertEquals(
            setOf(
                com.example.game.world.BattleTransitionPhase.NONE,
                com.example.game.world.BattleTransitionPhase.FREEZE,
                com.example.game.world.BattleTransitionPhase.BLUR_SHATTER,
                com.example.game.world.BattleTransitionPhase.REVEAL,
            ),
            com.example.game.world.BattleTransitionPhase.entries.toSet(),
        )
    }

    @Test
    fun monsterHipPivotsAndSceneMusicTracksAreConfigured() {
        assertTrue(com.example.game.geometry.MonsterBuilder.WOLF_FRONT_HIP_Y > 0.85f)
        assertTrue(com.example.game.geometry.MonsterBuilder.WOLF_BACK_HIP_Y > 0.80f)
        assertTrue(com.example.game.geometry.MonsterBuilder.BRUTE_LEG_HIP_Y > 0.70f)
        assertEquals(
            setOf(
                com.example.game.audio.MusicTrack.NONE,
                com.example.game.audio.MusicTrack.TITLE,
                com.example.game.audio.MusicTrack.BEACH,
                com.example.game.audio.MusicTrack.FOREST,
                com.example.game.audio.MusicTrack.GROTTO,
                com.example.game.audio.MusicTrack.WORLD_MAP,
                com.example.game.audio.MusicTrack.CAVERN,
                com.example.game.audio.MusicTrack.BATTLE,
                com.example.game.audio.MusicTrack.BOSS_DRYAD,
                com.example.game.audio.MusicTrack.VICTORY,
            ),
            com.example.game.audio.MusicTrack.entries.toSet(),
        )
    }

    @Test
    fun secretVolumeSequenceMatchesExactPatternAndResetsOnTimeout() {
        var nowMs = 1_000L
        val detector = com.example.game.input.SecretSequenceDetector(
            timeoutMs = 3_500L,
            clockMs = { nowMs },
        )
        val down = com.example.game.input.SecretSequenceDetector.Press.DOWN
        val up = com.example.game.input.SecretSequenceDetector.Press.UP

        // Prefix noise followed by exact - + - - + - should trigger on the 6th valid press
        val noiseThenCode = listOf(up, down, down, up, down, down, up, down)
        val results = noiseThenCode.map { p ->
            nowMs += 300L
            detector.onVolumePress(p)
        }
        assertEquals(listOf(false, false, false, false, false, false, false, true), results)

        // Timeout between presses should break the sequence
        assertEquals(false, detector.onVolumePress(down))
        nowMs += 4_000L
        val incomplete = listOf(up, down, down, up, down)
        assertTrue(incomplete.none {
            nowMs += 200L
            detector.onVolumePress(it)
        })
    }

    @Test
    fun newSpellAndSpCatalogAndThreeSaveSlotsAreConfigured() {
        assertEquals(3, com.example.game.world.GameSaveStore.SLOT_COUNT)
        val mpIds = RpgCatalog.mpSkills.map { it.id }.toSet()
        assertTrue("mp2_dragon must exist", "mp2_dragon" in mpIds)
        assertTrue("mp2_cyclone must exist", "mp2_cyclone" in mpIds)
        assertTrue("mp2_volcano must exist", "mp2_volcano" in mpIds)
        assertTrue("mp3_magma must exist", "mp3_magma" in mpIds)

        val spMap = RpgCatalog.spSkills.associateBy { it.id }
        assertEquals(4, spMap["sp_3"]?.hitCount)
        assertEquals(BuffType.ATK_UP, spMap["sp_4"]?.buffType)
        assertEquals(6, spMap["sp_5"]?.hitCount)
        assertEquals(4, spMap["sp_7"]?.hitCount)
        assertTrue(spMap["sp_6"] != null)
    }

    @Test
    fun levelCap99StarCastSpeedAndEnemyDamageScalingWork() {
        assertEquals(99, RpgCatalog.MAX_HERO_LEVEL)
        assertEquals(0, RpgCatalog.xpToNextLevel(99))
        var prevXp = 0
        for (lv in 1..98) {
            val req = RpgCatalog.xpToNextLevel(lv)
            assertTrue("XP for Lv.$lv must be positive and increasing (got $req vs $prevXp)", req > prevXp)
            prevXp = req
        }

        val mpFire = RpgCatalog.skillById("mp1_fire")!!
        val mpMagma = RpgCatalog.skillById("mp3_magma")!!
        val spBlade = RpgCatalog.skillById("sp_3")!!

        // Fewer stars = slower, more stars = faster
        for (s in 0 until RpgCatalog.MAX_STARS) {
            assertTrue(RpgCatalog.effectiveCastSpeed(mpFire, s + 1) > RpgCatalog.effectiveCastSpeed(mpFire, s))
            assertTrue(RpgCatalog.effectiveCastSpeed(spBlade, s + 1) > RpgCatalog.effectiveCastSpeed(spBlade, s))
        }
        // MP 5★ is nearly instant; SP 5★ is instant
        assertTrue(RpgCatalog.effectiveCastSpeed(mpFire, 5) >= 100f)
        assertTrue(RpgCatalog.effectiveCastSpeed(mpMagma, 5) >= 90f)
        assertTrue(RpgCatalog.effectiveCastSpeed(spBlade, 5) >= 999f)

        // Early monsters softened for fair stage-1 progression; Dryad boss remains significantly stronger
        assertTrue(MonsterArchetype.STALKER.baseAtk in 8..16)
        assertTrue(MonsterArchetype.SPECTRAL_WOLF.baseAtk in 10..18)
        assertTrue(MonsterArchetype.BRUTE.baseAtk in 12..20)
        assertTrue(MonsterArchetype.WRAITH.baseAtk in 14..22)
        assertTrue(MonsterArchetype.DRYAD_CORE.baseAtk >= 30)
        assertTrue(MonsterArchetype.DRYAD_LEFT_ARM.baseAtk >= 24)
        assertTrue(MonsterArchetype.DRYAD_RIGHT_ARM.baseAtk >= 24)
        assertTrue(MonsterArchetype.DRYAD_CORE.baseAtk > MonsterArchetype.STALKER.baseAtk * 2)
        assertTrue(BattleFormationGenerator.battleDamageScale(1) > BattleFormationGenerator.battleDamageScale(2))
        assertTrue(BattleFormationGenerator.battleDamageScale(2) > BattleFormationGenerator.battleDamageScale(3))
        assertTrue(BattleFormationGenerator.battleDamageScale(3) >= 0.50f)
    }

    @Test
    fun monsterLevelScalingGrowsSafelyUpTo99() {
        assertEquals(1.0f, BattleFormationGenerator.monsterHpMultiplier(1), 0.001f)
        assertEquals(1.0f, BattleFormationGenerator.monsterAtkMultiplier(1), 0.001f)
        assertEquals(1.0f, BattleFormationGenerator.monsterRewardMultiplier(1), 0.001f)
        assertTrue(BattleFormationGenerator.monsterHpMultiplier(11) > BattleFormationGenerator.monsterHpMultiplier(1))
        assertTrue(BattleFormationGenerator.monsterAtkMultiplier(11) > BattleFormationGenerator.monsterAtkMultiplier(1))
        assertTrue(BattleFormationGenerator.monsterRewardMultiplier(11) > BattleFormationGenerator.monsterRewardMultiplier(1))
        assertTrue(BattleFormationGenerator.monsterDefForLevel(0.38f, 99) <= 0.72f)
        assertEquals(
            BattleFormationGenerator.monsterHpMultiplier(99),
            BattleFormationGenerator.monsterHpMultiplier(150),
            0.001f,
        )
    }

    @Test
    fun cavernMapAndWorldProgressionAssetsAreValid() {
        val cavernExclusive = setOf(
            MonsterArchetype.CAVE_CRAWLER,
            MonsterArchetype.STONE_GOLEM,
            MonsterArchetype.ABYSSAL_BAT,
        )

        val floors = (1..3).map { com.example.game.world.CavernMap(floor = it) }
        val avgLevels = mutableListOf<Double>()

        for (cavern in floors) {
            val tileArea = cavern.rows * cavern.cols
            assertTrue("Cavern floor ${cavern.floor} must be >5x larger than old 15x15 (225): got $tileArea", tileArea >= 1125)
            assertTrue("Cavern floor ${cavern.floor} must have >= 8 spawns", cavern.monsterSpawns.size >= 8)
            assertTrue(cavern.poolPositions.isNotEmpty())
            assertTrue(cavern.crystalPositions.isNotEmpty())

            val startCol = cavern.worldToCol(cavern.entrancePos.x)
            val startRow = cavern.worldToRow(cavern.entrancePos.z)
            assertTrue("Floor ${cavern.floor} entrance must be walkable", !cavern.isWallTile(startCol, startRow))
            assertTrue(!cavern.isWallTile(cavern.worldToCol(cavern.savePointPos.x), cavern.worldToRow(cavern.savePointPos.z)))
            assertTrue(!cavern.isWallTile(cavern.worldToCol(cavern.chestPos.x), cavern.worldToRow(cavern.chestPos.z)))

            val stairsDown = cavern.stairsDownPos
            if (cavern.floor < 3) {
                assertTrue("Floor ${cavern.floor} must have stairsDownPos", stairsDown != null)
                assertTrue(!cavern.isWallTile(cavern.worldToCol(stairsDown!!.x), cavern.worldToRow(stairsDown.z)))
            }
            val stairsUp = cavern.stairsUpPos
            if (cavern.floor > 1) {
                assertTrue("Floor ${cavern.floor} must have stairsUpPos", stairsUp != null)
                assertTrue(!cavern.isWallTile(cavern.worldToCol(stairsUp!!.x), cavern.worldToRow(stairsUp.z)))
            }
            if (cavern.floor == 2) {
                val linaPos = cavern.linaEventPos
                assertTrue("Floor 2 must have linaEventPos", linaPos != null)
                assertTrue(!cavern.isWallTile(cavern.worldToCol(linaPos!!.x), cavern.worldToRow(linaPos.z)))
            }

            // BFS reachability from entrance
            val visited = mutableSetOf<Pair<Int, Int>>()
            val queue = ArrayDeque<Pair<Int, Int>>()
            queue.add(startCol to startRow)
            visited.add(startCol to startRow)
            val dirs = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
            while (queue.isNotEmpty()) {
                val (c, r) = queue.removeFirst()
                for ((dc, dr) in dirs) {
                    val nc = c + dc
                    val nr = r + dr
                    if (nc in 0 until cavern.cols && nr in 0 until cavern.rows &&
                        !cavern.isWallTile(nc, nr) && (nc to nr) !in visited
                    ) {
                        visited.add(nc to nr)
                        queue.add(nc to nr)
                    }
                }
            }

            assertTrue(
                "Floor ${cavern.floor} save point must be reachable",
                (cavern.worldToCol(cavern.savePointPos.x) to cavern.worldToRow(cavern.savePointPos.z)) in visited,
            )
            assertTrue(
                "Floor ${cavern.floor} chest must be reachable",
                (cavern.worldToCol(cavern.chestPos.x) to cavern.worldToRow(cavern.chestPos.z)) in visited,
            )
            stairsDown?.let {
                assertTrue(
                    "Floor ${cavern.floor} stairsDown must be reachable",
                    (cavern.worldToCol(it.x) to cavern.worldToRow(it.z)) in visited,
                )
            }
            stairsUp?.let {
                assertTrue(
                    "Floor ${cavern.floor} stairsUp must be reachable",
                    (cavern.worldToCol(it.x) to cavern.worldToRow(it.z)) in visited,
                )
            }
            if (cavern.floor == 2) {
                val lp = cavern.linaEventPos!!
                assertTrue(
                    "Floor 2 Lina cutscene spot must be reachable",
                    (cavern.worldToCol(lp.x) to cavern.worldToRow(lp.z)) in visited,
                )
            }
            for (sp in cavern.monsterSpawns) {
                assertTrue("Floor ${cavern.floor} spawn ${sp.id} level must be >= 7", sp.baseLevel >= 7)
                for (wp in sp.waypoints) {
                    val wc = cavern.worldToCol(wp.x)
                    val wr = cavern.worldToRow(wp.z)
                    assertTrue("Floor ${cavern.floor} spawn ${sp.id} waypoint must be walkable", !cavern.isWallTile(wc, wr))
                    assertTrue("Floor ${cavern.floor} spawn ${sp.id} waypoint must be reachable", (wc to wr) in visited)
                }
            }
            assertEquals(cavernExclusive, cavern.monsterSpawns.map { it.archetype }.toSet())
            avgLevels += cavern.monsterSpawns.map { it.baseLevel }.average()
        }

        assertTrue("Floor 2 monster levels (${avgLevels[1]}) must exceed Floor 1 (${avgLevels[0]})", avgLevels[1] > avgLevels[0])
        assertTrue("Floor 3 monster levels (${avgLevels[2]}) must exceed Floor 2 (${avgLevels[1]})", avgLevels[2] > avgLevels[1])

        // Lina scissor skill kit (7 SP skills: boomerang, capoeira, team ATK buff, team 20% heal, wave AoE, 6-hit cyclone, ultimate AoE)
        assertEquals(7, RpgCatalog.linaSkills.size)
        assertTrue(RpgCatalog.linaSkills.all { it.resource == com.example.game.world.SkillResource.SP })
        assertTrue(RpgCatalog.linaSkills.any { it.id == "lina_1" && !RpgCatalog.isSelfSkill(it) })
        assertTrue(RpgCatalog.linaSkills.any { it.id == "lina_2" && it.canCancel })
        assertTrue(RpgCatalog.linaSkills.any { it.id == "lina_3" && it.buffType == BuffType.ATK_UP && RpgCatalog.isSelfSkill(it) })
        assertTrue(RpgCatalog.linaSkills.any { it.id == "lina_4" && it.buffType == BuffType.HEAL && RpgCatalog.isSelfSkill(it) })
        assertTrue(RpgCatalog.linaSkills.any { it.id == "lina_5" && RpgCatalog.isAreaSkill(it) })
        assertTrue(RpgCatalog.linaSkills.any { it.id == "lina_6" && it.hitCount == 6 && !RpgCatalog.isAreaSkill(it) })
        assertTrue(RpgCatalog.linaSkills.any { it.id == "lina_7" && RpgCatalog.isAreaSkill(it) && it.unlockLevel == 24 })
        assertTrue(com.example.game.world.PartyActor.LINA in com.example.game.world.PartyActor.entries)

        assertTrue(RpgCatalog.CAVERN_CHEST_WEAPON_ID !in RpgCatalog.starterOwnedEquipmentIds)
        assertTrue(RpgCatalog.equipById(RpgCatalog.CAVERN_CHEST_WEAPON_ID) != null)
        assertTrue(com.example.game.world.WorldZone.WORLD_MAP in com.example.game.world.WorldZone.entries)
        assertTrue(com.example.game.world.WorldZone.CAVERN in com.example.game.world.WorldZone.entries)

        for (arch in cavernExclusive) {
            for (enc in 0..2) {
                val form = BattleFormationGenerator.buildFormation(arch, enc)
                assertTrue("Cavern formation must have 2-3 foes", form.size in 2..3)
                assertEquals(arch, form.first())
                assertTrue("Cavern formation must use subterranean monsters only", form.all { it in cavernExclusive })
            }
        }
        val mpG3 = RpgCatalog.mpSkills.filter { it.grade == 3 }.map { it.id }.toSet()
        assertEquals(setOf("mp3_storm", "mp3_magma", "mp3_primordial"), mpG3)
        assertTrue(com.example.game.world.SuperCutInState(isMagic = true).isMagic)
    }

    @Test
    fun graphicsPresetsAndBeachZoneAreConfigured() {
        val base = com.example.game.world.GameSettings()
        val low = base.withPreset(com.example.game.world.GraphicsPreset.LOW)
        val ultra = base.withPreset(com.example.game.world.GraphicsPreset.ULTRA)
        assertTrue(low.renderScale < ultra.renderScale)
        assertTrue(low.farDrawDistance < ultra.farDrawDistance)
        assertEquals(com.example.game.world.AmbientLifeLevel.OFF, low.ambientLife)
        assertEquals(com.example.game.world.AmbientLifeLevel.RICH, ultra.ambientLife)
        assertEquals(false, low.dynamicLightBoost)
        assertEquals(true, ultra.dynamicLightBoost)
        assertTrue(com.example.game.world.WorldZone.BEACH in com.example.game.world.WorldZone.entries)
        assertTrue(com.example.game.world.DebugStage.BEACH in com.example.game.world.DebugStage.entries)
        assertTrue(com.example.game.world.DebugTeleport.BEACH_START in com.example.game.world.DebugTeleport.entries)
        assertTrue(com.example.game.world.DebugTeleport.BEACH_GATE in com.example.game.world.DebugTeleport.entries)
    }

    @Test
    fun openingCutsceneBiomechanicsBendJointsProperly() {
        val supine = com.example.game.engine.OpeningCutsceneAnimator.evalGetUp(0.5f)
        val seated = com.example.game.engine.OpeningCutsceneAnimator.evalGetUp(5.0f)
        val handPlant = com.example.game.engine.OpeningCutsceneAnimator.evalGetUp(7.1f)
        val halfKneel = com.example.game.engine.OpeningCutsceneAnimator.evalGetUp(7.9f)
        val standing = com.example.game.engine.OpeningCutsceneAnimator.evalGetUp(9.5f)

        assertTrue("Supine must lie flat with low pelvis", supine.pelvisPitch <= -85f && supine.pelvisDrop >= 0.65f)
        assertTrue("Seated pose must hinge torso up and bend both knees", seated.pelvisPitch > -35f && seated.lKneeBend >= 70f && seated.rKneeBend >= 65f)
        assertTrue("Hand plant must drop torso forward to brace right arm on sand", handPlant.chestPitch >= 45f && handPlant.rShPitch <= -40f)
        assertTrue("Half kneel must have front thigh forward and back knee dropped", halfKneel.lThighPitch <= -70f && halfKneel.rKneeBend >= 70f)
        assertTrue("Standing settle must raise pelvis back up", standing.pelvisDrop <= 0.12f)

        val pickupReach = com.example.game.engine.OpeningCutsceneAnimator.evalPickUpSword(0.55f)
        assertTrue("Sword pickup must kneel low with torso hinged forward", pickupReach.pelvisDrop >= 0.38f && pickupReach.lKneeBend >= 70f && pickupReach.chestPitch >= 40f)

        val fallImpact = com.example.game.engine.OpeningCutsceneAnimator.evalRagdollFall(0.45f, 3.5f)
        assertTrue("Ragdoll ledge impact must tuck knees sharply", fallImpact.lKneeBend >= 80f && fallImpact.rKneeBend >= 80f)
    }

    @Test
    fun combatEvasionRulesEnforceSpeedScalingAndUndodgeableSkills() {
        assertTrue(com.example.game.world.CombatEvasion.canBeDodged(isMagicOrSpecial = false))
        assertTrue(!com.example.game.world.CombatEvasion.canBeDodged(isMagicOrSpecial = true))

        assertEquals(0f, com.example.game.world.CombatEvasion.computeSpeedDodgeChance(10f, 12f), 0.0001f)
        assertEquals(0f, com.example.game.world.CombatEvasion.computeSpeedDodgeChance(10f, 10f), 0.0001f)
        val mediumAdvantage = com.example.game.world.CombatEvasion.computeSpeedDodgeChance(14f, 10f)
        val hugeAdvantage = com.example.game.world.CombatEvasion.computeSpeedDodgeChance(24f, 10f)
        assertTrue("Faster defender should have positive dodge chance", mediumAdvantage > 0.10f)
        assertTrue("Greater speed ratio should raise dodge chance", hugeAdvantage > mediumAdvantage)
        assertEquals(
            com.example.game.world.CombatEvasion.MAX_DODGE_CHANCE,
            com.example.game.world.CombatEvasion.computeSpeedDodgeChance(40f, 8f),
            0.0001f,
        )

        assertTrue(com.example.game.world.CombatEvasion.isOutOfReach(Vec3(0f, 0f, 0f), Vec3(3.5f, 0f, 0f), 2.5f))
        assertTrue(!com.example.game.world.CombatEvasion.isOutOfReach(Vec3(0f, 0f, 0f), Vec3(2.0f, 0f, 0f), 2.5f))
        assertTrue(com.example.game.world.ActorActMode.MISS_STUN in com.example.game.world.ActorActMode.entries)
    }

    @Test
    fun dropsHaveDistinctIconKindsForEachItemCategory() {
        val kinds = com.example.game.geometry.DropKind.entries
        assertEquals(11, kinds.size)
        val required = setOf(
            com.example.game.geometry.DropKind.ICE_GLAND,
            com.example.game.geometry.DropKind.WEAPON,
            com.example.game.geometry.DropKind.POTION,
            com.example.game.geometry.DropKind.ETHER,
            com.example.game.geometry.DropKind.SHADOW_FANG,
            com.example.game.geometry.DropKind.GLACIAL_CLAW,
            com.example.game.geometry.DropKind.SPECTRAL_SHARD,
            com.example.game.geometry.DropKind.ASH_PLATE,
            com.example.game.geometry.DropKind.COIN,
            com.example.game.geometry.DropKind.KEY,
            com.example.game.geometry.DropKind.HEART,
        )
        assertEquals(required, kinds.toSet())
    }

    @Test
    fun gamepadInputControllerDeadzoneAndAxisNavWork() {
        val navEvents = mutableListOf<com.example.game.input.GamepadNavEvent>()
        var fakeNow = 1000L
        var uiActive = true
        val ctrl = com.example.game.input.GameInputController(
            onPrimaryAction = {},
            onBattleAction = {},
            onTogglePause = {},
            onInputModeChanged = { _, _ -> },
            onNavEvent = { navEvents += it },
            isUiNavActive = { uiActive },
            clockMs = { fakeNow },
        )

        // Deadzone filters drift and scales remaining range smoothly to [-1, 1]
        assertEquals(0f, ctrl.applyDeadzone(0.10f), 0.0001f)
        assertEquals(0f, ctrl.applyDeadzone(-0.15f), 0.0001f)
        assertEquals(1f, ctrl.applyDeadzone(1f), 0.0001f)
        assertEquals(-1f, ctrl.applyDeadzone(-1f), 0.0001f)
        assertTrue(ctrl.applyDeadzone(0.58f) in 0.45f..0.55f)

        // Directional axis resolution chooses dominant axis above threshold
        assertEquals(null, ctrl.resolveAxisNavDirection(0.2f, -0.3f))
        assertEquals(com.example.game.input.GamepadNavEvent.RIGHT, ctrl.resolveAxisNavDirection(0.8f, 0.2f))
        assertEquals(com.example.game.input.GamepadNavEvent.LEFT, ctrl.resolveAxisNavDirection(-0.75f, 0.1f))
        assertEquals(com.example.game.input.GamepadNavEvent.DOWN, ctrl.resolveAxisNavDirection(0.1f, 0.9f))
        assertEquals(com.example.game.input.GamepadNavEvent.UP, ctrl.resolveAxisNavDirection(-0.2f, -0.8f))

        // Key-down event constants cover every menu & battle action
        assertTrue(com.example.game.input.GamepadNavEvent.entries.size >= 14)
        ctrl.clearTransient()
        assertEquals(0f, ctrl.getMoveX(), 0.0001f)
        assertEquals(0f, ctrl.getMoveForward(), 0.0001f)
        assertEquals(0f, ctrl.getCameraTurnRate(), 0.0001f)
        assertEquals(0f, ctrl.getCameraPitchRate(), 0.0001f)
    }

    @Test
    fun cavernEntranceFoyerIsWalkableAndOutsideExitTrigger() {
        val cavern = com.example.game.world.CavernMap()
        val spawn = cavern.entrancePos + Vec3(0f, 0f, -5.2f)
        val distToExit = (cavern.entrancePos - spawn).length()
        assertTrue("Spawn must sit well clear of the 1.65f exit trigger (dist=$distToExit)", distToExit > 4.5f)
        assertTrue(
            "Spawn tile must be walkable",
            !cavern.isWallTile(cavern.worldToCol(spawn.x), cavern.worldToRow(spawn.z)),
        )
        // Check stepping straight north from entrance stays walkable (no blocking pillar)
        for (step in 1..2) {
            val check = cavern.entrancePos + Vec3(0f, 0f, -step * 3.0f)
            assertTrue(
                "Foyer north step $step must be walkable",
                !cavern.isWallTile(cavern.worldToCol(check.x), cavern.worldToRow(check.z)),
            )
        }
    }

    @Test
    fun skillScopeAndLockRequirementsAreAccurate() {
        val statsLv1 = com.example.game.world.PlayerStats(level = 1)
        val dragonFury = RpgCatalog.skillById("sp_8")!!
        val slash = RpgCatalog.skillById("sp_1")!!
        val fireBuff = RpgCatalog.skillById("mp_buff_fire")!!
        val meteor = RpgCatalog.skillById("mp3_magma")!!

        assertTrue(RpgCatalog.isAreaSkill(dragonFury))
        assertTrue(RpgCatalog.isAreaSkill(meteor))
        assertTrue(!RpgCatalog.isAreaSkill(slash))
        assertTrue(RpgCatalog.isSelfSkill(fireBuff))
        assertTrue(!RpgCatalog.isSelfSkill(slash))

        val spReq = RpgCatalog.unlockRequirementText(dragonFury, statsLv1)
        assertTrue("SP req should mention Nv. 32: $spReq", spReq.contains("32"))
        val mpReq = RpgCatalog.unlockRequirementText(meteor, statsLv1)
        assertTrue("MP3 req should mention Fogo: $mpReq", mpReq.contains("Fogo"))

        assertTrue(com.example.game.input.GamepadNavEvent.OPEN_BAG in com.example.game.input.GamepadNavEvent.entries)
        assertTrue(com.example.game.input.GamepadNavEvent.OPEN_EQUIP in com.example.game.input.GamepadNavEvent.entries)
    }

    @Test
    fun testRoomFrogsAndRafahSkillsAreConfigured() {
        assertEquals(6, RpgCatalog.rafahSkills.size)
        val rafahSkillMap = RpgCatalog.rafahSkills.associateBy { it.id }
        assertTrue("rafah_5 must be AoE", RpgCatalog.isAreaSkill(rafahSkillMap["rafah_5"]!!))
        assertTrue("rafah_6 must be AoE", RpgCatalog.isAreaSkill(rafahSkillMap["rafah_6"]!!))
        assertTrue("rafah_1 must be single-target", !RpgCatalog.isAreaSkill(rafahSkillMap["rafah_1"]!!))
        assertTrue("rafah_1 must be named Esmeralda", rafahSkillMap["rafah_1"]!!.name.contains("Esmeralda"))
        assertTrue("rafah_3 must be named Esmeralda", rafahSkillMap["rafah_3"]!!.name.contains("Esmeralda"))
        assertTrue("rafah_6 must be named Esmeralda", rafahSkillMap["rafah_6"]!!.name.contains("Esmeralda"))
        assertTrue("No Rafah skill may reference Rhitta or Solar", RpgCatalog.rafahSkills.none {
            it.name.contains("Rhitta", ignoreCase = true) || it.name.contains("Solar", ignoreCase = true)
        })
        assertTrue("Rafah hip spacing must be wide enough for athletic stance", com.example.game.geometry.RafahBuilder.HIP_X >= 0.18f)
        assertTrue("Rafah digitigrade thigh must be defined", com.example.game.geometry.RafahBuilder.THIGH_LEN > 0f)
        assertTrue("Rafah digitigrade shin must be defined", com.example.game.geometry.RafahBuilder.SHIN_LEN > 0f)

        val agileSpeed = BattleFormationGenerator.baseIpSpeedFor(MonsterArchetype.FROG_AGILE)
        val arcaneSpeed = BattleFormationGenerator.baseIpSpeedFor(MonsterArchetype.FROG_MAGIC_RES)
        assertTrue("Agile frog IP speed ($agileSpeed) must exceed Arcane frog ($arcaneSpeed)", agileSpeed > arcaneSpeed)

        val formation = BattleFormationGenerator.buildTestRoomFrogFormation()
        assertTrue("Test room formation must include FROG_AGILE", MonsterArchetype.FROG_AGILE in formation)
        assertTrue("Test room formation must include FROG_MAGIC_RES", MonsterArchetype.FROG_MAGIC_RES in formation)

        assertTrue(com.example.game.world.PartyActor.RAFAH in com.example.game.world.PartyActor.entries)
        assertEquals(
            setOf(
                com.example.game.world.PartyActor.HERO,
                com.example.game.world.PartyActor.LINA,
                com.example.game.world.PartyActor.RAFAH,
            ),
            com.example.game.world.PartyActor.entries.toSet(),
        )
        assertEquals(com.example.game.world.PartyActor.HERO, com.example.game.world.HudSnapshot().fieldLeader)
        assertTrue(com.example.game.world.DebugStage.TEST_ROOM in com.example.game.world.DebugStage.entries)
        assertTrue(com.example.game.world.WorldZone.TEST_ROOM in com.example.game.world.WorldZone.entries)
        assertTrue(com.example.game.world.SuperCutInState(isRafah = true).isRafah)
    }

    @Test
    fun cavernOverhaulAndSettlementsAreComplete() {
        val floors = (1..3).map { com.example.game.world.CavernMap(floor = it) }
        for (fm in floors) {
            assertEquals("Cavern grid must be 35x35", 35, fm.cols)
            assertEquals("Each floor must have 4 treasure chests", 4, fm.chests.size)
            assertTrue("Each floor must have at least 1 rune puzzle", fm.puzzles.isNotEmpty())
            assertTrue("Each floor must have rich monster spawns (>= 10)", fm.monsterSpawns.size >= 10)
            assertTrue("Each floor must include waiting ambush monsters", fm.monsterSpawns.any { it.isAmbush })
            assertTrue("Each floor must have braziers", fm.brazierPositions.isNotEmpty())
            assertTrue("Each floor must not have pointless open-area timber arches", fm.archPositions.isEmpty())
            assertTrue("Each floor must not have pointless dry bridges", fm.bridgePositions.isEmpty())

            // Sealed gate blocks until solved
            val puz = fm.puzzles.first()
            val blocked = fm.resolveCollision(puz.gatePos, 0.56f, emptySet())
            val opened = fm.resolveCollision(puz.gatePos, 0.56f, setOf(puz.id))
            val blockedDist = hypot((blocked.x - puz.gatePos.x).toDouble(), (blocked.z - puz.gatePos.z).toDouble())
            val openedDist = hypot((opened.x - puz.gatePos.x).toDouble(), (opened.z - puz.gatePos.z).toDouble())
            assertTrue("Unsolved gate must push hero away (dist=$blockedDist)", blockedDist > 0.2f)
            assertTrue("Solved gate must allow passing freely (dist=$openedDist)", openedDist < 0.1f)
        }
        assertTrue("Floor 1 must have stairsDown doorway", floors[0].stairsDownPos != null)
        assertTrue("Floor 2 must have both floor doorways", floors[1].stairsUpPos != null && floors[1].stairsDownPos != null)
        assertTrue("Floor 3 must have sunlitExitPos to the World Map", floors[2].sunlitExitPos != null)

        // All chest reward equipment IDs exist in RpgCatalog
        for (ch in floors.flatMap { it.chests }) {
            if (ch.rewardKind == com.example.game.world.CavernMap.ChestRewardKind.EQUIP) {
                assertTrue("Chest equip '${ch.rewardId}' missing in RpgCatalog", RpgCatalog.equipById(ch.rewardId) != null)
            }
        }

        // Settlements, walking/standing NPCs, shops, inns & mature dialogues
        val village = com.example.game.world.SettlementData.villageLayout
        val city = com.example.game.world.SettlementData.cityLayout
        val villageInteriors = com.example.game.world.InteriorData.all().filter { it.parentZone == com.example.game.world.WorldZone.VILLAGE }
        val cityInteriors = com.example.game.world.InteriorData.all().filter { it.parentZone == com.example.game.world.WorldZone.MOUNTAIN_CITY }
        val allVillageNpcs = village.npcs + villageInteriors.flatMap { it.npcs }
        val allCityNpcs = city.npcs + cityInteriors.flatMap { it.npcs }

        assertTrue("Village must have walking outdoor NPCs", village.npcs.any { it.patrolWaypoints.size >= 2 })
        assertTrue("Village must have standing NPCs", allVillageNpcs.any { it.patrolWaypoints.isEmpty() })
        assertTrue("City must have walking outdoor NPCs", city.npcs.any { it.patrolWaypoints.size >= 2 })
        assertTrue("City must have standing NPCs", allCityNpcs.any { it.patrolWaypoints.isEmpty() })
        assertTrue("Village interiors must include shop and inn", villageInteriors.flatMap { it.npcs }.any { it.role == com.example.game.world.NpcRole.SHOP_VILLAGE } && villageInteriors.flatMap { it.npcs }.any { it.role == com.example.game.world.NpcRole.INN_VILLAGE })
        assertTrue("City interiors must include gear shop, arcane shop, and inn", cityInteriors.flatMap { it.npcs }.any { it.role == com.example.game.world.NpcRole.SHOP_CITY_GEAR } && cityInteriors.flatMap { it.npcs }.any { it.role == com.example.game.world.NpcRole.SHOP_CITY_ARCANE } && cityInteriors.flatMap { it.npcs }.any { it.role == com.example.game.world.NpcRole.INN_CITY })

        val vShop = com.example.game.world.SettlementData.buildShopState(com.example.game.world.NpcRole.SHOP_VILLAGE, "Tarek")
        assertTrue("Village shop offers must have positive prices", vShop.offers.isNotEmpty() && vShop.offers.all { it.price > 0 })
        val cShop = com.example.game.world.SettlementData.buildShopState(com.example.game.world.NpcRole.SHOP_CITY_GEAR, "Garan")
        assertTrue("City gear shop offers must have positive prices", cShop.offers.isNotEmpty() && cShop.offers.all { it.price > 0 })
        assertTrue("Village inn cost > 0", com.example.game.world.SettlementData.buildInnState(com.example.game.world.NpcRole.INN_VILLAGE, "Mirela").costCoins > 0)
        assertTrue("City inn cost > 0", com.example.game.world.SettlementData.buildInnState(com.example.game.world.NpcRole.INN_CITY, "Helga").costCoins > 0)
    }

    @Test
    fun walkableInteriorsAndDoorsAreValid() {
        val interiors = com.example.game.world.InteriorData.all()
        assertEquals("Expected 9 walkable interiors across village and mountain city", 9, interiors.size)
        assertTrue("WorldZone.INTERIOR must exist", com.example.game.world.WorldZone.INTERIOR in com.example.game.world.WorldZone.entries)

        val merchantRoles = setOf(
            com.example.game.world.NpcRole.SHOP_VILLAGE,
            com.example.game.world.NpcRole.INN_VILLAGE,
            com.example.game.world.NpcRole.SHOP_CITY_GEAR,
            com.example.game.world.NpcRole.SHOP_CITY_ARCANE,
            com.example.game.world.NpcRole.INN_CITY,
        )
        // Zero merchants or innkeepers may stand outside in the street
        val outdoorNpcs = com.example.game.world.SettlementData.villageLayout.npcs +
            com.example.game.world.SettlementData.cityLayout.npcs
        assertTrue("No shopkeepers/innkeepers should remain outdoors", outdoorNpcs.none { it.role in merchantRoles })

        // Every outdoor door points to a valid interior whose returnDoorId links back, and sits clear of building colliders
        for (zone in listOf(com.example.game.world.WorldZone.VILLAGE, com.example.game.world.WorldZone.MOUNTAIN_CITY)) {
            val layout = com.example.game.world.SettlementData.layoutFor(zone)!!
            val doors = com.example.game.world.InteriorData.doorsFor(zone)
            assertTrue("Settlement $zone must have enterable doors", doors.isNotEmpty())
            for (door in doors) {
                val room = com.example.game.world.InteriorData.byId(door.targetInteriorId)
                assertTrue("Door ${door.id} target '${door.targetInteriorId}' missing", room != null)
                assertEquals("Door ${door.id} parent mismatch", zone, room!!.parentZone)
                assertEquals("Door ${door.id} return link mismatch", door.id, room.returnDoorId)
                val resolvedDoor = layout.resolveCollision(door.doorPos, 0.25f)
                assertTrue(
                    "Door ${door.id} position ${door.doorPos} intersects a collider (resolved=$resolvedDoor)",
                    (resolvedDoor - door.doorPos).length() < 0.05f,
                )
                val resolvedReturn = layout.resolveCollision(door.returnSpawnPos, 0.50f)
                assertTrue(
                    "Door ${door.id} returnSpawnPos ${door.returnSpawnPos} intersects a collider (resolved=$resolvedReturn)",
                    (resolvedReturn - door.returnSpawnPos).length() < 0.05f,
                )
            }
        }

        // Every interior has furniture, NPCs, unobstructed spawn/exit, and valid bounds
        for (room in interiors) {
            assertTrue("Interior ${room.id} must have props", room.props.isNotEmpty())
            assertTrue("Interior ${room.id} must have colliders", room.colliders.isNotEmpty())
            assertTrue("Interior ${room.id} must have at least one NPC", room.npcs.isNotEmpty())
            val resolvedSpawn = room.resolveCollision(room.spawnPos, 0.45f)
            assertTrue(
                "Interior ${room.id} spawnPos ${room.spawnPos} is blocked (resolved=$resolvedSpawn)",
                (resolvedSpawn - room.spawnPos).length() < 0.05f,
            )
            val resolvedExit = room.resolveCollision(room.exitPos, 0.45f)
            assertTrue(
                "Interior ${room.id} exitPos ${room.exitPos} is blocked (resolved=$resolvedExit)",
                (resolvedExit - room.exitPos).length() < 0.05f,
            )
        }

        // Every seated inn guest must sit squarely on an actual tavern stool top facing the table
        val sitPose = com.example.game.geometry.NpcPoseAnimator.evalPose(
            posture = com.example.game.geometry.NpcPosture.SIT,
            timeSec = 0f,
            walkPhase = 0f,
            moveNorm = 0f,
            propKind = com.example.game.geometry.NpcPropKind.NONE,
        )
        assertEquals(
            "Seated pelvis Y must match tavern stool top Y exactly",
            com.example.game.geometry.InteriorBuilder.TAVERN_STOOL_TOP_Y,
            com.example.game.geometry.NpcBuilder.HIP_Y + sitPose.pelvisDropY,
            0.005f,
        )
        for (innId in listOf("vil_inn", "cty_inn")) {
            val room = com.example.game.world.InteriorData.byId(innId)!!
            val table = room.props.first { it.kind == com.example.game.geometry.InteriorPropKind.TAVERN_TABLE }
            val stools = (0..2).map { idx ->
                com.example.game.geometry.InteriorBuilder.tavernStoolWorldPos(table.pos, table.yawDeg, idx)
            }
            val seatedGuests = room.npcs.filter { it.defaultPosture == com.example.game.geometry.NpcPosture.SIT }
            assertTrue("Inn $innId must have a seated guest", seatedGuests.isNotEmpty())
            for (guest in seatedGuests) {
                val nearestStoolDist = stools.minOf { (it - guest.startPos).length() }
                assertTrue(
                    "Seated guest ${guest.id} in $innId must sit dead-center on a stool (dist=$nearestStoolDist)",
                    nearestStoolDist < 0.02f,
                )
                val expectedYaw = com.example.game.geometry.InteriorBuilder.yawDegFacing(guest.startPos, table.pos)
                assertEquals("Seated guest ${guest.id} should face the table", expectedYaw, guest.yawDeg, 1.0f)
            }
        }

        // Natural human neck + spine tracking: exact eye contact in front, zero owl-neck behind the back
        val frontSideLook = com.example.game.geometry.NpcPoseAnimator.computeNaturalLookAngles(40f, isSeated = true)
        assertEquals("Front-side seated look must hit exact angle via spine+neck", 40f, frontSideLook.spineYawDeg + frontSideLook.headYawDeg, 0.05f)
        assertTrue("Neck yaw must stay within human comfort", kotlin.math.abs(frontSideLook.headYawDeg) <= 46f)
        val behindLook = com.example.game.geometry.NpcPoseAnimator.computeNaturalLookAngles(175f, isSeated = true)
        assertEquals("NPC must not twist neck backwards when player is directly behind", 0f, behindLook.headYawDeg, 0.01f)
        assertEquals("NPC must not twist spine backwards when player is directly behind", 0f, behindLook.spineYawDeg, 0.01f)
    }

    @Test
    fun diverseNpcCastAndSeparateHighlandWorldMapAreValid() {
        val zones = com.example.game.world.WorldZone.entries
        assertTrue("WorldZone.HIGHLAND_WORLD_MAP must exist", com.example.game.world.WorldZone.HIGHLAND_WORLD_MAP in zones)
        assertTrue("DebugTeleport.HIGHLAND_MAP must exist", com.example.game.world.DebugTeleport.HIGHLAND_MAP in com.example.game.world.DebugTeleport.entries)

        val coastalCavern = com.example.game.world.SettlementData.WORLD_CAVERN_NODE
        val highlandExit = com.example.game.world.SettlementData.HIGHLAND_CAVERN_EXIT_NODE
        assertTrue(
            "Highland cavern exit node must live in a separate coordinate space from coastal cavern node",
            (highlandExit - coastalCavern).length() > 10f,
        )

        // Exact anatomical hierarchical rig pivots keeping standing soles grounded at y = 0.0f
        assertEquals(0.78f, com.example.game.geometry.NpcBuilder.HIP_Y, 0.0001f)
        assertEquals(
            com.example.game.geometry.NpcBuilder.HIP_Y,
            com.example.game.geometry.NpcBuilder.THIGH_LEN +
                com.example.game.geometry.NpcBuilder.SHIN_LEN +
                com.example.game.geometry.NpcBuilder.FOOT_HEIGHT,
            0.0001f,
        )
        assertEquals(
            1.38f,
            com.example.game.geometry.NpcBuilder.HIP_Y +
                com.example.game.geometry.NpcBuilder.SPINE_OFFSET_Y +
                com.example.game.geometry.NpcBuilder.NECK_Y_FROM_SPINE,
            0.0001f,
        )
        assertEquals(
            1.28f,
            com.example.game.geometry.NpcBuilder.HIP_Y +
                com.example.game.geometry.NpcBuilder.SPINE_OFFSET_Y +
                com.example.game.geometry.NpcBuilder.SHOULDER_Y_FROM_SPINE,
            0.0001f,
        )
        assertEquals(
            0.48f,
            com.example.game.geometry.NpcBuilder.UPPER_ARM_LEN +
                com.example.game.geometry.NpcBuilder.FOREARM_LEN,
            0.0001f,
        )

        // Articulated NPC postures bend knees, elbows, spine, and head appropriately
        val walkPose = com.example.game.geometry.NpcPoseAnimator.evalPose(
            posture = com.example.game.geometry.NpcPosture.WALK,
            timeSec = 1.0f,
            walkPhase = 0.9f,
            moveNorm = 1.0f,
            propKind = com.example.game.geometry.NpcPropKind.NONE,
        )
        assertTrue("WALK must bend knee joints", walkPose.leftKneePitchDeg > 15f || walkPose.rightKneePitchDeg > 15f)
        assertTrue("WALK must bend elbow joints", walkPose.leftElbowPitchDeg < -18f && walkPose.rightElbowPitchDeg < -18f)

        val sitPose = com.example.game.geometry.NpcPoseAnimator.evalPose(
            posture = com.example.game.geometry.NpcPosture.SIT,
            timeSec = 1.0f,
            walkPhase = 0f,
            moveNorm = 0f,
            propKind = com.example.game.geometry.NpcPropKind.NONE,
        )
        assertTrue("SIT must drop pelvis and bend knees ~86°", sitPose.pelvisDropY <= -0.35f && sitPose.leftKneePitchDeg >= 80f && sitPose.rightKneePitchDeg >= 80f)
        assertTrue("SIT must lift thighs forward", sitPose.leftHipPitchDeg <= -80f && sitPose.rightHipPitchDeg <= -80f)

        val liePose = com.example.game.geometry.NpcPoseAnimator.evalPose(
            posture = com.example.game.geometry.NpcPosture.LIE_DOWN,
            timeSec = 1.0f,
            walkPhase = 0f,
            moveNorm = 0f,
            propKind = com.example.game.geometry.NpcPropKind.NONE,
        )
        assertTrue("LIE_DOWN must rotate pelvis horizontal and lower hips", liePose.pelvisPitchDeg <= -85f && liePose.pelvisDropY <= -0.55f)

        val getUpMid = com.example.game.geometry.NpcPoseAnimator.evalPose(
            posture = com.example.game.geometry.NpcPosture.GET_UP,
            timeSec = 1.0f,
            walkPhase = 0f,
            moveNorm = 0f,
            propKind = com.example.game.geometry.NpcPropKind.NONE,
            getUpProgress = 0.5f,
        )
        assertTrue("GET_UP midpoint must brace with deep bent knees and pitched spine", getUpMid.leftKneePitchDeg >= 80f && getUpMid.spinePitchDeg >= 20f)

        val talkPose = com.example.game.geometry.NpcPoseAnimator.evalPose(
            posture = com.example.game.geometry.NpcPosture.TALK,
            timeSec = 0.8f,
            walkPhase = 0f,
            moveNorm = 0f,
            propKind = com.example.game.geometry.NpcPropKind.NONE,
        )
        assertTrue("TALK must bend elbows for gestures", talkPose.leftElbowPitchDeg <= -35f)

        val leanPose = com.example.game.geometry.NpcPoseAnimator.evalPose(
            posture = com.example.game.geometry.NpcPosture.LEAN_REST,
            timeSec = 1.2f,
            walkPhase = 0f,
            moveNorm = 0f,
            propKind = com.example.game.geometry.NpcPropKind.LANTERN,
        )
        assertTrue("LEAN_REST must shift weight with asymmetric bent knee", leanPose.leftKneePitchDeg > leanPose.rightKneePitchDeg + 8f)

        // Dialogue soft-lock fix flag defaults cleanly
        assertEquals(false, com.example.game.world.HudSnapshot().dialogueCanDismiss)

        val allNpcs = com.example.game.world.SettlementData.villageLayout.npcs +
            com.example.game.world.SettlementData.cityLayout.npcs +
            com.example.game.world.InteriorData.all().flatMap { it.npcs }
        assertTrue("Combined settlements must have rich NPC cast (>= 14)", allNpcs.size >= 14)

        val skinTones = allNpcs.map { it.skinTone }.toSet()
        val genders = allNpcs.map { it.gender }.toSet()
        val bodyStyles = allNpcs.map { it.bodyStyle }.toSet()
        val hairStyles = allNpcs.map { it.hairStyle }.toSet()
        val propKinds = allNpcs.map { it.propKind }.toSet()

        assertTrue("NPCs must include >= 4 distinct skin tones (got $skinTones)", skinTones.size >= 4)
        assertEquals("NPCs must include both MALE and FEMALE", setOf(com.example.game.geometry.NpcGender.MALE, com.example.game.geometry.NpcGender.FEMALE), genders)
        assertTrue("NPCs must include >= 6 body silhouettes (got ${bodyStyles.size})", bodyStyles.size >= 6)
        assertTrue("NPCs must include >= 7 hairstyles/headgear (got ${hairStyles.size})", hairStyles.size >= 7)
        assertTrue("NPCs must carry >= 5 distinct hand props (got ${propKinds.size})", propKinds.size >= 5)

        // Strictly zero Kael or Lina NPC clones in settlements!
        assertTrue(
            "No cloned Kael/Lina NPCs allowed in settlements",
            allNpcs.none {
                it.name.equals("Kael", ignoreCase = true) ||
                    it.name.contains("Kaelen", ignoreCase = true) ||
                    it.name.contains("Lina", ignoreCase = true)
            },
        )
    }

    @Test
    fun combatHitStunDryadActSpeedAndLinaBackflipWorkProperly() {
        val hitRules = com.example.game.world.CombatHitRules
        // 1. Dryad ACT speeds are slowed & clearly readable (never instant!)
        val dryadSkill = RpgCatalog.skillById("mp1_earth")!!
        val dryadMagicSpeed = hitRules.enemyActSpeedFor(isBossPart = true, isSkill = true, skill = dryadSkill, baseIpSpeed = 7.4f)
        val dryadPhysSpeed = hitRules.enemyActSpeedFor(isBossPart = true, isSkill = false, skill = null, baseIpSpeed = 7.4f)
        assertTrue("Dryad skill ACT speed must be readable (5.6..8.2): got $dryadMagicSpeed", dryadMagicSpeed in 5.6f..8.2f)
        assertTrue("Dryad physical ACT speed must be readable (6.2..8.6): got $dryadPhysSpeed", dryadPhysSpeed in 6.2f..8.6f)
        assertTrue("Dryad IP speed must be slowed for tactical timing", BattleFormationGenerator.baseIpSpeedFor(MonsterArchetype.DRYAD_CORE) <= 8.0f)
        assertTrue("Boss and monster damage multipliers must remain threatening", BattleFormationGenerator.battleDamageScale(3) >= 0.72f && BattleFormationGenerator.MONSTER_THREAT_MULT >= 1.3f && BattleFormationGenerator.BOSS_DAMAGE_MULT >= 1.2f)

        // All 3 Dryad parts have elemental skill pools for magic/physical variety
        for (part in listOf(MonsterArchetype.DRYAD_CORE, MonsterArchetype.DRYAD_LEFT_ARM, MonsterArchetype.DRYAD_RIGHT_ARM)) {
            assertTrue("${part.name} must have >= 3 skills", RpgCatalog.enemySkillPool(part, 10).size >= 3)
        }

        // 2. Hit-stun freezes both IP bar and movement until hurtTimer reaches 0
        assertEquals(false, hitRules.shouldAdvanceIp(hurtTimer = 0.25f, ipStallTimer = 0f))
        assertEquals(false, hitRules.shouldAdvanceIp(hurtTimer = 0f, ipStallTimer = 0.15f))
        assertEquals(true, hitRules.shouldAdvanceIp(hurtTimer = 0f, ipStallTimer = 0f))
        assertEquals(false, hitRules.shouldAdvanceMovement(hurtTimer = 0.18f))
        assertEquals(true, hitRules.shouldAdvanceMovement(hurtTimer = 0f))

        // 3. Melee close-distance enforcement after target switches across the arena
        assertTrue(hitRules.needsCloseDistanceForMelee(Vec3(0f, 0f, 0f), Vec3(4.5f, 0f, 0f), targetHitRadius = 0.9f))
        assertTrue(!hitRules.needsCloseDistanceForMelee(Vec3(0f, 0f, 0f), Vec3(1.8f, 0f, 0f), targetHitRadius = 0.9f))

        // 4. Lina dropkick -> seamless far high backward somersault away from enemy
        val foe = Vec3(0f, 0f, -2.0f)
        val launch = Vec3(0f, 0f, -0.4f)
        val away = Vec3(0f, 0f, 1.0f)
        val (startPos, startY, startDeg) = hitRules.computeBackflipState(launch, foe, away, 0f, retreatDistance = 4.95f, peakHeight = 2.55f, startFlipDeg = -68f)
        val (midPos, midY, midDeg) = hitRules.computeBackflipState(launch, foe, away, 0.5f, retreatDistance = 4.95f, peakHeight = 2.55f, startFlipDeg = -68f)
        val (endPos, endY, endDeg) = hitRules.computeBackflipState(launch, foe, away, 1f, retreatDistance = 4.95f, peakHeight = 2.55f, startFlipDeg = -68f)
        assertEquals(-68f, startDeg, 0.01f)
        assertEquals(-360f, endDeg, 0.01f)
        assertTrue("Backflip must rotate monotonically backward", midDeg < startDeg && endDeg < midDeg)
        assertTrue("Backflip must arc high off the ground", midY > 2.4f && startY < 0.01f && endY < 0.01f)
        assertTrue("Backflip must carry Lina far backward away from foe", (endPos.z - foe.z) > 4.5f && endPos.z > midPos.z && midPos.z > startPos.z)
    }

    @Test
    fun dropkickStunGrandiaChaseCavernTunnelsAndDamageBuffWork() {
        val hitRules = com.example.game.world.CombatHitRules
        val chase = com.example.game.world.FieldChaseRules

        // 1. Lina dropkick stun applies 1-turn stun and freezes IP progression
        val dummy = com.example.game.world.MonsterEntity(
            id = 99,
            archetype = MonsterArchetype.CAVE_CRAWLER,
            pos = Vec3.ZERO,
            yaw = 0f,
            waypoints = emptyList(),
        )
        val slot = com.example.game.world.BattleEnemySlot(
            slotId = 0,
            entity = dummy,
            displayName = "Caranguejo",
            isLeader = true,
            homePos = Vec3.ZERO,
            ip = 68f,
            ipSpeed = 12f,
            queuedIsSkill = true,
            queuedActionLabel = "Pinça",
        )
        hitRules.applyStun(slot, turns = 1, durationSec = 3.2f)
        assertEquals(1, slot.stunTurns)
        assertTrue(slot.isStunned)
        assertTrue(!slot.isChargingAct)
        assertTrue("Stunned enemy IP must be pushed back", slot.ip <= 20f)
        assertEquals(false, hitRules.shouldAdvanceIp(hurtTimer = 0f, ipStallTimer = 0f, stunTurns = slot.stunTurns))

        // 2. Grandia chase speed (exact 2x hero sprint speed) & territory leash limits
        assertEquals(chase.HERO_SPRINT_SPEED * 2.0f, chase.chaseSpeedFor(false), 0.001f)
        assertTrue(chase.chaseSpeedFor(true) > chase.chaseSpeedFor(false))
        assertTrue(chase.chaseSpeedMultiplier(false) >= 2.0f)
        assertTrue(chase.chaseSpeedMultiplier(true) > chase.chaseSpeedMultiplier(false))
        assertEquals(false, chase.shouldBreakChase(distFromOrigin = 8f, leashDist = 15f, hasLos = true, distToHero = 5f, visionRange = 7.4f, stuckTimer = 0f))
        assertEquals(true, chase.shouldBreakChase(distFromOrigin = 15.5f, leashDist = 15f, hasLos = true, distToHero = 4f, visionRange = 7.4f, stuckTimer = 0f))
        assertEquals(true, chase.shouldBreakChase(distFromOrigin = 6f, leashDist = 15f, hasLos = false, distToHero = 10f, visionRange = 7.4f, stuckTimer = 0f))
        assertEquals(true, chase.shouldBreakChase(distFromOrigin = 5f, leashDist = 15f, hasLos = true, distToHero = 4f, visionRange = 7.4f, stuckTimer = 2.0f))

        // No village or citadel NPC mentions falling off a cliff or landing on the beach unprompted
        val allNpcLines = (
            com.example.game.world.SettlementData.villageLayout.npcs +
                com.example.game.world.SettlementData.cityLayout.npcs +
                com.example.game.world.InteriorData.all().flatMap { it.npcs }
            ).flatMap { it.lines }
            .filter { it.speaker != "Kael" }
        assertTrue(
            "No NPC should have omniscient knowledge of Kael's cliff/beach fall",
            allNpcLines.none { line ->
                val t = line.text.lowercase()
                t.contains("caído naquela praia") || t.contains("caiu do penhasco") || t.contains("naquela praia")
            },
        )

        // 3. Cavern has zero pointless standalone arches or dry bridges, plus braziers and Floor 2 sightline
        for (f in 1..3) {
            val map = com.example.game.world.CavernMap(floor = f)
            assertTrue("Floor $f must have no standalone wooden door frames", map.archPositions.isEmpty())
            assertTrue("Floor $f must have no pointless dry bridges", map.bridgePositions.isEmpty())
            assertTrue("Floor $f must have plenty of illuminating braziers", map.brazierPositions.size >= 14)
        }
        val f2 = com.example.game.world.CavernMap(floor = 2)
        val linaPos = f2.linaEventPos!!
        val southApproach = f2.tileCenter(17, 27)
        assertTrue("Floor 2 must give a clear line of sight straight to Lina from the south tunnel", f2.hasLineOfSight(southApproach, linaPos))

        // 4. Buffed monster and Dryad damage values
        assertEquals(14, MonsterArchetype.STALKER.baseAtk)
        assertEquals(19, MonsterArchetype.BRUTE.baseAtk)
        assertEquals(19, MonsterArchetype.WRAITH.baseAtk)
        assertEquals(16, MonsterArchetype.SPECTRAL_WOLF.baseAtk)
        assertEquals(21, MonsterArchetype.CAVE_CRAWLER.baseAtk)
        assertEquals(26, MonsterArchetype.STONE_GOLEM.baseAtk)
        assertEquals(22, MonsterArchetype.ABYSSAL_BAT.baseAtk)
        assertEquals(38, MonsterArchetype.DRYAD_CORE.baseAtk)
        assertEquals(30, MonsterArchetype.DRYAD_LEFT_ARM.baseAtk)
        assertEquals(30, MonsterArchetype.DRYAD_RIGHT_ARM.baseAtk)
    }
}
