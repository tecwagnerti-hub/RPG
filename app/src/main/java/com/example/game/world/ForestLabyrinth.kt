package com.example.game.world

import com.example.game.geometry.MonsterArchetype
import com.example.game.math.Vec3
import com.example.game.math.hashFloat
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class ForestProp(
    val x: Float,
    val z: Float,
    val yaw: Float,
    val scale: Float,
    val kind: PropKind,
)

enum class PropKind {
    PINE_A,
    PINE_B,
    DEAD_TREE,
    SHRUB,
    MUSHROOM,
    WAYSTONE,
}

/**
 * Procedural forest labyrinth designed specifically for stealth flanking:
 * - Guaranteed corridors + extra loops so players can circle behind patrolling monsters!
 * - Organic perimeter cliff & pine walls (never cubes).
 * - Line-of-sight and sliding circle-vs-wall collision helpers.
 */
class ForestLabyrinth(
    val cols: Int = 17,
    val rows: Int = 17,
    val tileSize: Float = 4.2f,
    seed: Int = 42,
) {
    /** True = solid cliff/forest wall, False = walkable mossy corridor */
    val walls: BooleanArray = BooleanArray(cols * rows) { true }
    val props: List<ForestProp>
    val heroSpawn: Vec3
    val entranceArchPos: Vec3
    val exitDoorPos: Vec3
    val oldManHomePos: Vec3
    val oldManDeparturePath: List<Vec3>
    val waystonePos: Vec3
    val monsterSpawns: List<Triple<MonsterArchetype, Vec3, List<Vec3>>>

    val worldWidth: Float get() = cols * tileSize
    val worldDepth: Float get() = rows * tileSize

    init {
        val rng = Random(seed)
        carveMazeWithLoops(rng)

        // Bottom-center ENTRANCE clearing (bottom of map/minimap) facing North (-Z)
        val spawnCx = cols / 2 // 8
        val spawnCz = rows - 2 // 15
        for (dx in -1..1) {
            setWall(spawnCx + dx, spawnCz, false)
            setWall(spawnCx + dx, spawnCz - 1, false)
        }
        setWall(spawnCx, spawnCz - 2, false)
        heroSpawn = cellCenter(spawnCx, spawnCz)
        entranceArchPos = Vec3(heroSpawn.x, 0f, (spawnCz + 0.92f) * tileSize)

        // Central forest clearing with runic waystone shrine
        val midX = cols / 2
        val midZ = rows / 2
        for (dz in -1..1) {
            for (dx in -1..1) {
                setWall(midX + dx, midZ + dz, false)
            }
        }
        waystonePos = cellCenter(midX, midZ)

        // Carefully chosen EXIT clearing on the upper-right northern cliff recess (far from entrance!)
        val exitCx = cols - 5 // 12
        val exitCz = 1
        for (dx in -1..1) {
            setWall(exitCx + dx, exitCz, false)
            setWall(exitCx + dx, exitCz + 1, false)
        }
        setWall(exitCx, exitCz + 2, false)
        val exitCellCenter = cellCenter(exitCx, exitCz)
        // Door rests flush against the northern cliff wall facing South (+Z)
        exitDoorPos = Vec3(exitCellCenter.x, 0f, exitCz * tileSize + 0.24f)
        // Old Man stands directly in front of the wooden exit door
        oldManHomePos = Vec3(exitCellCenter.x, 0f, exitCellCenter.z - 0.55f)

        // Extra flanking openings around the maze so stealth backstabs are always possible
        for (z in 2 until rows - 2 step 2) {
            for (x in 2 until cols - 2 step 2) {
                if (isWall(x, z) && rng.nextFloat() < 0.44f) {
                    setWall(x, z, false)
                }
            }
        }
        // Keep outer boundary sealed (south & north walls hold the entrance arch & exit wooden door)
        for (x in 0 until cols) {
            setWall(x, 0, true)
            setWall(x, rows - 1, true)
        }
        for (z in 0 until rows) {
            setWall(0, z, true)
            setWall(cols - 1, z, true)
        }

        // Precompute a walkable corridor path so the Old Man departs slowly into the mist without ever clipping walls
        oldManDeparturePath = buildOldManDeparturePath(exitCx, exitCz)

        props = scatterEnvironmentProps(rng, midX, midZ, spawnCx, spawnCz, exitCx, exitCz)
        monsterSpawns = createMonsterPatrols(rng, spawnCx, spawnCz, midX, midZ, exitCx, exitCz)
    }

    private fun buildOldManDeparturePath(exitCx: Int, exitCz: Int): List<Vec3> {
        val start = Pair(exitCx, exitCz)
        val visited = mutableSetOf(start)
        val parent = mutableMapOf<Pair<Int, Int>, Pair<Int, Int>>()
        val queue = ArrayDeque<Pair<Int, Int>>()
        queue.addLast(start)
        // Prefer drifting westward/southward away from the door along real maze corridors
        val dirs = listOf(Pair(-1, 0), Pair(0, 1), Pair(1, 0), Pair(0, -1))
        var farthest = start
        var maxDist = 0
        val distMap = mutableMapOf(start to 0)

        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            val d = distMap[cur] ?: 0
            if (d in 1..4 && d >= maxDist) {
                maxDist = d
                farthest = cur
            }
            if (d >= 4) continue
            for ((dx, dz) in dirs) {
                val next = Pair(cur.first + dx, cur.second + dz)
                if (next !in visited && !isWall(next.first, next.second)) {
                    visited.add(next)
                    parent[next] = cur
                    distMap[next] = d + 1
                    queue.addLast(next)
                }
            }
        }
        val cells = mutableListOf<Pair<Int, Int>>()
        var p: Pair<Int, Int>? = farthest
        while (p != null) {
            cells.add(p)
            p = parent[p]
        }
        cells.reverse()
        // First step slightly sideways right away from the door frame
        val pts = mutableListOf<Vec3>(Vec3(oldManHomePos.x - 1.35f, 0f, oldManHomePos.z + 1.15f))
        cells.drop(1).forEach { (cx, cz) -> pts.add(cellCenter(cx, cz)) }
        return pts
    }

    private fun carveMazeWithLoops(rng: Random) {
        val visited = BooleanArray(cols * rows)
        val stack = ArrayDeque<Pair<Int, Int>>()
        val start = Pair(1, 1)
        visited[idx(1, 1)] = true
        setWall(1, 1, false)
        stack.addLast(start)

        val dirs = listOf(Pair(0, -2), Pair(0, 2), Pair(-2, 0), Pair(2, 0))
        while (stack.isNotEmpty()) {
            val (cx, cz) = stack.last()
            val neighbors = dirs.mapNotNull { (dx, dz) ->
                val nx = cx + dx
                val nz = cz + dz
                if (nx in 1 until cols - 1 && nz in 1 until rows - 1 && !visited[idx(nx, nz)]) {
                    Triple(nx, nz, Pair(cx + dx / 2, cz + dz / 2))
                } else null
            }
            if (neighbors.isNotEmpty()) {
                val (nx, nz, mid) = neighbors[rng.nextInt(neighbors.size)]
                visited[idx(nx, nz)] = true
                setWall(mid.first, mid.second, false)
                setWall(nx, nz, false)
                stack.addLast(Pair(nx, nz))
            } else {
                stack.removeLast()
            }
        }

        // Open extra walls for organic labyrinth loops (prevents pure single-file corridors)
        for (z in 1 until rows - 1) {
            for (x in 1 until cols - 1) {
                if (isWall(x, z)) {
                    val horizOpen = !isWall(x - 1, z) && !isWall(x + 1, z)
                    val vertOpen = !isWall(x, z - 1) && !isWall(x, z + 1)
                    if ((horizOpen || vertOpen) && rng.nextFloat() < 0.28f) {
                        setWall(x, z, false)
                    }
                }
            }
        }
    }

    private fun scatterEnvironmentProps(
        rng: Random,
        midX: Int,
        midZ: Int,
        spawnCx: Int,
        spawnCz: Int,
        exitCx: Int,
        exitCz: Int,
    ): List<ForestProp> {
        val list = ArrayList<ForestProp>()
        // Central runic waystone shrine
        list.add(ForestProp(waystonePos.x, waystonePos.z, 0.25f, 1.0f, PropKind.WAYSTONE))

        for (z in 0 until rows) {
            for (x in 0 until cols) {
                val center = cellCenter(x, z)
                val h = hashFloat(x * 73 + z * 197 + 19)
                if (isWall(x, z)) {
                    // Keep trees clear directly over the south entrance & north door cliff cutouts
                    if (x == spawnCx && z == rows - 1) continue
                    if (x == exitCx && z == 0) continue
                    val kind = when {
                        h < 0.45f -> PropKind.PINE_A
                        h < 0.80f -> PropKind.PINE_B
                        else -> PropKind.DEAD_TREE
                    }
                    val ox = (rng.nextFloat() - 0.5f) * tileSize * 0.28f
                    val oz = (rng.nextFloat() - 0.5f) * tileSize * 0.28f
                    list.add(ForestProp(center.x + ox, center.z + oz, h * 6.28f, 0.92f + h * 0.45f, kind))
                } else {
                    if (abs(x - spawnCx) <= 1 && abs(z - spawnCz) <= 1) continue
                    if (abs(x - exitCx) <= 1 && abs(z - exitCz) <= 1) continue
                    if (x == midX && z == midZ) continue
                    if (h > 0.74f) {
                        val ox = (if (h > 0.87f) 1f else -1f) * tileSize * 0.34f
                        val oz = (rng.nextFloat() - 0.5f) * tileSize * 0.42f
                        if (!isWallAtWorld(center.x + ox, center.z + oz)) {
                            list.add(ForestProp(center.x + ox, center.z + oz, rng.nextFloat() * 6.28f, 0.8f + rng.nextFloat() * 0.3f, PropKind.SHRUB))
                        }
                    } else if (h < 0.18f) {
                        val ox = (rng.nextFloat() - 0.5f) * tileSize * 0.55f
                        val oz = (rng.nextFloat() - 0.5f) * tileSize * 0.55f
                        list.add(ForestProp(center.x + ox, center.z + oz, rng.nextFloat() * 6.28f, 0.9f + rng.nextFloat() * 0.35f, PropKind.MUSHROOM))
                    }
                }
            }
        }
        return list
    }

    private fun createMonsterPatrols(
        rng: Random,
        spawnCx: Int,
        spawnCz: Int,
        midX: Int,
        midZ: Int,
        exitCx: Int,
        exitCz: Int,
    ): List<Triple<MonsterArchetype, Vec3, List<Vec3>>> {
        val walkable = ArrayList<Pair<Int, Int>>()
        for (z in 1 until rows - 1) {
            for (x in 1 until cols - 1) {
                if (!isWall(x, z)) {
                    val distFromSpawn = hypot((x - spawnCx).toDouble(), (z - spawnCz).toDouble())
                    val distFromExit = hypot((x - exitCx).toDouble(), (z - exitCz).toDouble())
                    if (distFromSpawn >= 3.2 && distFromExit >= 2.6) {
                        walkable.add(Pair(x, z))
                    }
                }
            }
        }

        val chosen = ArrayList<Pair<Int, Int>>()
        val result = ArrayList<Triple<MonsterArchetype, Vec3, List<Vec3>>>()

        // First Lobo-Espectral patrols just ahead of the entrance so players meet it quickly!
        val firstWolf = walkable.minByOrNull { (x, z) ->
            abs(hypot((x - spawnCx).toDouble(), (z - spawnCz).toDouble()) - 4.0)
        }
        if (firstWolf != null) chosen.add(firstWolf)

        // Guardian Brute near the central waystone clearing
        val bruteSpot = Pair(midX + 1, midZ - 1).takeIf { !isWall(it.first, it.second) } ?: Pair(midX, midZ + 1)
        if (!isWall(bruteSpot.first, bruteSpot.second) && chosen.none { it == bruteSpot }) {
            chosen.add(bruteSpot)
        }

        // Fill up to 13 monsters across the larger 17x17 labyrinth (7 Lobos-Espectrais!)
        val shuffled = walkable.shuffled(rng)
        for (cell in shuffled) {
            if (chosen.size >= 13) break
            val farEnough = chosen.all { (ox, oz) -> hypot((cell.first - ox).toDouble(), (cell.second - oz).toDouble()) >= 2.8 }
            if (farEnough) chosen.add(cell)
        }
        // Fallback fill if maze spacing was tight
        for (cell in shuffled) {
            if (chosen.size >= 13) break
            if (cell !in chosen) chosen.add(cell)
        }

        val types = listOf(
            MonsterArchetype.SPECTRAL_WOLF, // 1
            MonsterArchetype.BRUTE,
            MonsterArchetype.SPECTRAL_WOLF, // 2
            MonsterArchetype.WRAITH,
            MonsterArchetype.SPECTRAL_WOLF, // 3
            MonsterArchetype.STALKER,
            MonsterArchetype.SPECTRAL_WOLF, // 4
            MonsterArchetype.BRUTE,
            MonsterArchetype.SPECTRAL_WOLF, // 5
            MonsterArchetype.WRAITH,
            MonsterArchetype.SPECTRAL_WOLF, // 6
            MonsterArchetype.STALKER,
            MonsterArchetype.SPECTRAL_WOLF, // 7
        )

        chosen.forEachIndexed { index, startCell ->
            val archetype = types[index % types.size]
            val wpCells = buildPatrolLoop(startCell.first, startCell.second)
            val wpWorld = wpCells.map { cellCenter(it.first, it.second) }
            result.add(Triple(archetype, wpWorld.first(), wpWorld))
        }

        return result
    }

    private fun buildPatrolLoop(sx: Int, sz: Int): List<Pair<Int, Int>> {
        val pts = mutableListOf(Pair(sx, sz))
        val dirs = listOf(Pair(1, 0), Pair(0, 1), Pair(-1, 0), Pair(0, -1))
        var cur = Pair(sx, sz)
        for (step in 0 until 3) {
            val next = dirs.map { Pair(cur.first + it.first, cur.second + it.second) }
                .firstOrNull { !isWall(it.first, it.second) && it != pts.getOrNull(pts.size - 2) && !pts.contains(it) }
                ?: dirs.map { Pair(cur.first + it.first, cur.second + it.second) }
                    .firstOrNull { !isWall(it.first, it.second) && it != cur }
            if (next != null && next != pts.first()) {
                pts.add(next)
                cur = next
            }
        }
        return pts
    }

    fun idx(cx: Int, cz: Int): Int = cz * cols + cx

    fun isWall(cx: Int, cz: Int): Boolean {
        if (cx < 0 || cx >= cols || cz < 0 || cz >= rows) return true
        return walls[idx(cx, cz)]
    }

    private fun setWall(cx: Int, cz: Int, solid: Boolean) {
        if (cx in 0 until cols && cz in 0 until rows) {
            walls[idx(cx, cz)] = solid
        }
    }

    fun cellCenter(cx: Int, cz: Int): Vec3 = Vec3(
        (cx + 0.5f) * tileSize,
        0f,
        (cz + 0.5f) * tileSize,
    )

    fun isWallAtWorld(x: Float, z: Float): Boolean {
        val cx = floor(x / tileSize).toInt()
        val cz = floor(z / tileSize).toInt()
        return isWall(cx, cz)
    }

    /**
     * Smooth circle-vs-grid-wall collision resolution with wall sliding.
     */
    fun resolveCollision(pos: Vec3, radius: Float): Vec3 {
        var rx = pos.x
        var rz = pos.z
        val minCx = max(0, floor((rx - radius - tileSize * 0.5f) / tileSize).toInt())
        val maxCx = min(cols - 1, floor((rx + radius + tileSize * 0.5f) / tileSize).toInt())
        val minCz = max(0, floor((rz - radius - tileSize * 0.5f) / tileSize).toInt())
        val maxCz = min(rows - 1, floor((rz + radius + tileSize * 0.5f) / tileSize).toInt())

        for (cz in minCz..maxCz) {
            for (cx in minCx..maxCx) {
                if (!isWall(cx, cz)) continue
                val wx0 = cx * tileSize
                val wx1 = wx0 + tileSize
                val wz0 = cz * tileSize
                val wz1 = wz0 + tileSize
                val closestX = rx.coerceIn(wx0, wx1)
                val closestZ = rz.coerceIn(wz0, wz1)
                val dx = rx - closestX
                val dz = rz - closestZ
                val distSq = dx * dx + dz * dz
                if (distSq < radius * radius) {
                    val dist = kotlin.math.sqrt(distSq)
                    if (dist > 1e-4f) {
                        val push = radius - dist
                        rx += (dx / dist) * push
                        rz += (dz / dist) * push
                    } else {
                        rx += radius * 0.5f
                    }
                }
            }
        }
        return Vec3(rx, pos.y, rz)
    }

    /**
     * Checks unobstructed line of sight between two ground points across maze walls.
     */
    fun hasLineOfSight(from: Vec3, to: Vec3): Boolean {
        val dx = to.x - from.x
        val dz = to.z - from.z
        val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat()
        if (dist < 0.1f) return true
        val steps = (dist / (tileSize * 0.2f)).toInt().coerceAtLeast(2)
        for (i in 1 until steps) {
            val t = i.toFloat() / steps
            val sx = from.x + dx * t
            val sz = from.z + dz * t
            if (isWallAtWorld(sx, sz)) return false
        }
        return true
    }

    /**
     * Nudges the battle arena center slightly toward the clearest nearby spot so duels
     * have room to maneuver even when triggered near a corridor corner.
     */
    fun pickOpenArenaCenter(heroPos: Vec3, enemyPos: Vec3): Vec3 {
        val mid = resolveCollision((heroPos + enemyPos) * 0.5f, 0.72f)
        var best = mid
        var bestScore = openClearanceScore(mid)
        val probeOffsets = listOf(
            Vec3(1.1f, 0f, 0f), Vec3(-1.1f, 0f, 0f),
            Vec3(0f, 0f, 1.1f), Vec3(0f, 0f, -1.1f),
            Vec3(0.8f, 0f, 0.8f), Vec3(-0.8f, 0f, 0.8f),
            Vec3(0.8f, 0f, -0.8f), Vec3(-0.8f, 0f, -0.8f),
        )
        for (off in probeOffsets) {
            val cand = resolveCollision(mid + off, 0.72f)
            if (!hasLineOfSight(heroPos, cand) || !hasLineOfSight(enemyPos, cand)) continue
            val sc = openClearanceScore(cand)
            if (sc > bestScore) {
                bestScore = sc
                best = cand
            }
        }
        return best
    }

    private fun openClearanceScore(p: Vec3): Float {
        var score = 0f
        val r = 1.6f
        val samples = 8
        for (i in 0 until samples) {
            val a = (i.toFloat() / samples) * (2f * kotlin.math.PI.toFloat())
            if (!isWallAtWorld(p.x + kotlin.math.sin(a) * r, p.z + kotlin.math.cos(a) * r)) {
                score += 1f
            }
            if (!isWallAtWorld(p.x + kotlin.math.sin(a) * (r * 1.8f), p.z + kotlin.math.cos(a) * (r * 1.8f))) {
                score += 0.5f
            }
        }
        return score
    }

    /**
     * Picks a clear walkable flanking position around the arena center for Grandia II-style
     * running & repositioning, gracefully adapting to tighter forest corridors.
     */
    fun pickArenaRepositionSpot(
        center: Vec3,
        opponentPos: Vec3,
        preferredAngleRad: Float,
        desiredRadius: Float,
        entityRadius: Float,
    ): Vec3 {
        val checkR = entityRadius.coerceAtMost(0.76f)
        val angleOffsets = listOf(0f, 0.5f, -0.5f, 1.0f, -1.0f, 1.55f, -1.55f, 2.2f, -2.2f, 3.14f)
        val radii = listOf(desiredRadius, desiredRadius * 0.80f, desiredRadius * 0.62f, 1.85f)
        val minOppDists = listOf(2.5f, 1.9f)

        for (minOpp in minOppDists) {
            for (r in radii) {
                for (off in angleOffsets) {
                    val a = preferredAngleRad + off
                    val candidate = Vec3(
                        center.x + kotlin.math.sin(a) * r,
                        0f,
                        center.z + kotlin.math.cos(a) * r,
                    )
                    val clearOfWall = !isWallAtWorld(candidate.x, candidate.z) &&
                        !isWallAtWorld(candidate.x + checkR, candidate.z) &&
                        !isWallAtWorld(candidate.x - checkR, candidate.z) &&
                        !isWallAtWorld(candidate.x, candidate.z + checkR) &&
                        !isWallAtWorld(candidate.x, candidate.z - checkR)
                    val farFromOpp = (candidate - opponentPos).length() >= minOpp
                    if (clearOfWall && farFromOpp && hasLineOfSight(opponentPos, candidate)) {
                        return resolveCollision(candidate, checkR + 0.12f)
                    }
                }
            }
        }
        // Guaranteed open fallback away from opponent along line-of-sight
        val away = (center - opponentPos).let {
            if (it.lengthSq() > 0.01f) it.normalized() else Vec3(1f, 0f, 0f)
        }
        return resolveCollision(center + away * 1.4f, checkR + 0.1f)
    }

    /**
     * Computes a steering direction around rocky corridor corners when direct line to `target`
     * is blocked or clipped by a wall. Prevents monsters from ever stalling on corners!
     */
    fun computeSteeringDir(from: Vec3, target: Vec3, probeDist: Float, preferredSign: Float): Vec3 {
        val diff = Vec3(target.x - from.x, 0f, target.z - from.z)
        val dist = diff.length()
        if (dist < 0.05f) return Vec3(0f, 0f, 1f)
        val direct = diff * (1f / dist)
        val probe = probeDist.coerceAtMost(dist)
        if (!isWallAtWorld(from.x + direct.x * probe, from.z + direct.z * probe)) {
            return direct
        }
        val baseYaw = kotlin.math.atan2(direct.x, direct.z)
        val angles = listOf(0.55f, 1.05f, 1.55f, 2.0f)
        for (a in angles) {
            for (s in listOf(preferredSign, -preferredSign)) {
                val testYaw = baseYaw + a * s
                val tx = kotlin.math.sin(testYaw)
                val tz = kotlin.math.cos(testYaw)
                if (!isWallAtWorld(from.x + tx * probe, from.z + tz * probe)) {
                    return Vec3(tx, 0f, tz)
                }
            }
        }
        return direct
    }

    /**
     * Clamps camera target distance backward along ray so camera never clips inside rocky cliffs.
     */
    fun clipCameraPos(focus: Vec3, desired: Vec3): Vec3 {
        val dx = desired.x - focus.x
        val dz = desired.z - focus.z
        val steps = 12
        var lastSafe = focus
        for (i in 1..steps) {
            val t = i.toFloat() / steps
            val px = focus.x + dx * t
            val pz = focus.z + dz * t
            val py = focus.y + (desired.y - focus.y) * t
            if (isWallAtWorld(px, pz)) {
                return lastSafe
            }
            lastSafe = Vec3(px, py, pz)
        }
        return desired
    }
}
