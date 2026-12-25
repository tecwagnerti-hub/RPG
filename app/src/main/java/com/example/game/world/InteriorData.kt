package com.example.game.world

import com.example.game.geometry.InteriorPropKind
import com.example.game.geometry.InteriorTheme
import com.example.game.geometry.NpcBodyStyle
import com.example.game.geometry.NpcGender
import com.example.game.geometry.NpcHairStyle
import com.example.game.geometry.NpcPosture
import com.example.game.geometry.NpcPropKind
import com.example.game.geometry.NpcSkinTone
import com.example.game.math.Vec3
import kotlin.math.abs

data class BuildingDoorDef(
    val id: String,
    val targetInteriorId: String,
    val label: String,
    val doorPos: Vec3,
    val returnSpawnPos: Vec3,
    val returnYawDeg: Float,
    val accentHex: Int = 0xFFD166,
)

data class InteriorPropPlacement(
    val kind: InteriorPropKind,
    val pos: Vec3,
    val yawDeg: Float = 0f,
    val scale: Float = 1.0f,
)

data class InteriorLayout(
    val id: String,
    val title: String,
    val theme: InteriorTheme,
    val parentZone: WorldZone,
    val returnDoorId: String,
    val halfW: Float,
    val halfD: Float,
    val spawnPos: Vec3,
    val exitPos: Vec3,
    val props: List<InteriorPropPlacement>,
    val colliders: List<RectCollider>,
    val npcs: List<SettlementNpcDef>,
) {
    fun resolveCollision(pos: Vec3, radius: Float): Vec3 {
        var x = pos.x.coerceIn(-halfW + radius, halfW - radius)
        var z = pos.z.coerceIn(-halfD + radius, halfD - radius)
        for (c in colliders) {
            val minX = c.cx - c.halfW
            val maxX = c.cx + c.halfW
            val minZ = c.cz - c.halfD
            val maxZ = c.cz + c.halfD
            val closestX = x.coerceIn(minX, maxX)
            val closestZ = z.coerceIn(minZ, maxZ)
            val dx = x - closestX
            val dz = z - closestZ
            val d2 = dx * dx + dz * dz
            if (d2 < radius * radius) {
                if (d2 > 1e-6f) {
                    val d = kotlin.math.sqrt(d2)
                    val push = radius - d
                    x += (dx / d) * push
                    z += (dz / d) * push
                } else {
                    val pL = abs(x - minX)
                    val pR = abs(maxX - x)
                    val pT = abs(z - minZ)
                    val pB = abs(maxZ - z)
                    when (minOf(pL, pR, pT, pB)) {
                        pL -> x = minX - radius
                        pR -> x = maxX + radius
                        pT -> z = minZ - radius
                        else -> z = maxZ + radius
                    }
                }
            }
        }
        return Vec3(x, 0f, z)
    }
}

/**
 * Fully furnished walkable interiors for every major building in Vila de Cinzabruna
 * and Cidadela de Alta Pedra — all shopkeepers, innkeepers, elders & castle leaders
 * now live and conduct business INSIDE their buildings!
 */
object InteriorData {
    // ─── Outdoor building doors ──────────────────────────────────────────────

    val villageDoors: List<BuildingDoorDef> = listOf(
        BuildingDoorDef(
            id = "door_vil_inn",
            targetInteriorId = "vil_inn",
            label = "Entrar • Estalagem da Brasa",
            doorPos = Vec3(-8.4f, 0f, -2.5f),
            returnSpawnPos = Vec3(-7.4f, 0f, -1.6f),
            returnYawDeg = 28f,
            accentHex = 0x5CE6B8,
        ),
        BuildingDoorDef(
            id = "door_vil_forge",
            targetInteriorId = "vil_forge",
            label = "Entrar • Forja & Empório",
            doorPos = Vec3(8.5f, 0f, -2.1f),
            returnSpawnPos = Vec3(7.4f, 0f, -1.2f),
            returnYawDeg = -32f,
            accentHex = 0xFFD166,
        ),
        BuildingDoorDef(
            id = "door_vil_elder",
            targetInteriorId = "vil_elder_house",
            label = "Entrar • Casa do Ancião",
            doorPos = Vec3(-1.3f, 0f, -11.4f),
            returnSpawnPos = Vec3(-1.2f, 0f, -10.1f),
            returnYawDeg = 4f,
            accentHex = 0xA8C8FF,
        ),
        BuildingDoorDef(
            id = "door_vil_healer",
            targetInteriorId = "vil_cottage_west",
            label = "Entrar • Casa da Curandeira",
            doorPos = Vec3(-8.8f, 0f, 10.6f),
            returnSpawnPos = Vec3(-7.6f, 0f, 11.4f),
            returnYawDeg = 55f,
            accentHex = 0x7CE5D8,
        ),
        BuildingDoorDef(
            id = "door_vil_east",
            targetInteriorId = "vil_cottage_east",
            label = "Entrar • Casa do Vale",
            doorPos = Vec3(8.5f, 0f, 10.9f),
            returnSpawnPos = Vec3(7.3f, 0f, 11.6f),
            returnYawDeg = -58f,
            accentHex = 0xE6C68C,
        ),
    )

    val cityDoors: List<BuildingDoorDef> = listOf(
        BuildingDoorDef(
            id = "door_cty_keep",
            targetInteriorId = "cty_keep",
            label = "Entrar • Grande Salão",
            doorPos = Vec3(0f, 0f, -13.6f),
            returnSpawnPos = Vec3(0f, 0f, -12.0f),
            returnYawDeg = 0f,
            accentHex = 0xFF9F68,
        ),
        BuildingDoorDef(
            id = "door_cty_inn",
            targetInteriorId = "cty_inn",
            label = "Entrar • Pousada da Coroa Alta",
            doorPos = Vec3(-11.1f, 0f, -2.5f),
            returnSpawnPos = Vec3(-9.7f, 0f, -2.5f),
            returnYawDeg = 90f,
            accentHex = 0x5CE6B8,
        ),
        BuildingDoorDef(
            id = "door_cty_armory",
            targetInteriorId = "cty_armory",
            label = "Entrar • Arsenal Real",
            doorPos = Vec3(11.9f, 0f, -3.5f),
            returnSpawnPos = Vec3(10.5f, 0f, -3.5f),
            returnYawDeg = -90f,
            accentHex = 0xFFD166,
        ),
        BuildingDoorDef(
            id = "door_cty_arcane",
            targetInteriorId = "cty_arcane",
            label = "Entrar • Botica Arcana",
            doorPos = Vec3(12.7f, 0f, 15.1f),
            returnSpawnPos = Vec3(11.4f, 0f, 15.4f),
            returnYawDeg = -78f,
            accentHex = 0xC084FC,
        ),
    )

    fun doorsFor(zone: WorldZone): List<BuildingDoorDef> = when (zone) {
        WorldZone.VILLAGE -> villageDoors
        WorldZone.MOUNTAIN_CITY -> cityDoors
        else -> emptyList()
    }

    fun doorById(zone: WorldZone, doorId: String): BuildingDoorDef? =
        doorsFor(zone).firstOrNull { it.id == doorId }

    // ─── All Walkable Interiors ──────────────────────────────────────────────

    private val allInteriors: List<InteriorLayout> = listOf(
        // 1. Vila de Cinzabruna — Estalagem da Brasa
        InteriorLayout(
            id = "vil_inn",
            title = "Estalagem da Brasa",
            theme = InteriorTheme.INN,
            parentZone = WorldZone.VILLAGE,
            returnDoorId = "door_vil_inn",
            halfW = 6.2f, halfD = 4.9f,
            spawnPos = Vec3(0f, 0f, 3.1f),
            exitPos = Vec3(0f, 0f, 4.35f),
            props = listOf(
                InteriorPropPlacement(InteriorPropKind.DOOR_MAT, Vec3(0f, 0f, 4.65f)),
                InteriorPropPlacement(InteriorPropKind.RUG_WARM, Vec3(0f, 0f, 0.3f)),
                InteriorPropPlacement(InteriorPropKind.FIREPLACE, Vec3(0f, 0f, -4.6f)),
                InteriorPropPlacement(InteriorPropKind.SHOP_COUNTER, Vec3(-3.2f, 0f, -2.1f), 0f),
                InteriorPropPlacement(InteriorPropKind.TAVERN_TABLE, Vec3(2.8f, 0f, 0.8f), 15f),
                InteriorPropPlacement(InteriorPropKind.COZY_BED, Vec3(4.9f, 0f, -3.2f), 0f),
                InteriorPropPlacement(InteriorPropKind.STAIRS_UP, Vec3(-5.2f, 0f, -3.2f), 90f, 0.9f),
                InteriorPropPlacement(InteriorPropKind.CRATE_BARREL, Vec3(-5.4f, 0f, 2.8f), 20f),
                InteriorPropPlacement(InteriorPropKind.CHANDELIER, Vec3(0f, 3.2f, 0.1f)),
            ),
            colliders = listOf(
                RectCollider(0f, -4.4f, 1.6f, 0.8f),
                RectCollider(-3.2f, -2.1f, 1.85f, 0.65f),
                RectCollider(2.8f, 0.8f, 1.02f, 1.02f),
                RectCollider(4.9f, -3.2f, 0.9f, 1.25f),
                RectCollider(-5.2f, -3.2f, 1.2f, 1.1f),
            ),
            npcs = listOf(
                SettlementNpcDef(
                    id = "vil_innkeeper",
                    name = "Mirela, Estalajadeira",
                    role = NpcRole.INN_VILLAGE,
                    startPos = Vec3(-3.2f, 0f, -3.3f),
                    yawDeg = 0f,
                    tunicColorHex = 0xA84A5A,
                    hairColorHex = 0x4A291C,
                    skinTone = NpcSkinTone.TAN,
                    gender = NpcGender.FEMALE,
                    bodyStyle = NpcBodyStyle.WOMAN_DRESS,
                    hairStyle = NpcHairStyle.BUN_ELEGANT,
                    propKind = NpcPropKind.TRAY,
                    scale = 0.96f,
                ),
                SettlementNpcDef(
                    id = "vil_inn_guest",
                    name = "Viajante Corin",
                    role = NpcRole.TALKER,
                    startPos = com.example.game.geometry.InteriorBuilder.tavernStoolWorldPos(Vec3(2.8f, 0f, 0.8f), 15f, 1),
                    yawDeg = com.example.game.geometry.InteriorBuilder.yawDegFacing(
                        com.example.game.geometry.InteriorBuilder.tavernStoolWorldPos(Vec3(2.8f, 0f, 0.8f), 15f, 1),
                        Vec3(2.8f, 0f, 0.8f),
                    ),
                    tunicColorHex = 0x627350,
                    hairColorHex = 0x3A281E,
                    skinTone = NpcSkinTone.FAIR,
                    gender = NpcGender.MALE,
                    bodyStyle = NpcBodyStyle.MERCHANT_VEST,
                    hairStyle = NpcHairStyle.SHORT_CROP,
                    beardKind = NpcBeardKind.SHORT,
                    scale = 0.98f,
                    defaultPosture = NpcPosture.SIT,
                    lines = listOf(
                        DialogueLine("Viajante Corin", "Ah... esta lareira é a única razão pela qual ainda consigo sentir os dedos depois de descer a trilha da serra."),
                        DialogueLine("Viajante Corin", "Se pretende ir à Cidadela de Alta Pedra, descanse aqui primeiro. Os ventos lá em cima parecem sugar a coragem de quem sobe cansado."),
                    ),
                ),
            ),
        ),

        // 2. Vila de Cinzabruna — Forja & Empório
        InteriorLayout(
            id = "vil_forge",
            title = "Forja & Empório",
            theme = InteriorTheme.FORGE,
            parentZone = WorldZone.VILLAGE,
            returnDoorId = "door_vil_forge",
            halfW = 5.3f, halfD = 4.3f,
            spawnPos = Vec3(0f, 0f, 2.5f),
            exitPos = Vec3(0f, 0f, 3.75f),
            props = listOf(
                InteriorPropPlacement(InteriorPropKind.DOOR_MAT, Vec3(0f, 0f, 4.05f)),
                InteriorPropPlacement(InteriorPropKind.FORGE_FURNACE, Vec3(-3.3f, 0f, -2.6f), 25f),
                InteriorPropPlacement(InteriorPropKind.ANVIL_STATION, Vec3(-0.2f, 0f, -2.3f), 0f),
                InteriorPropPlacement(InteriorPropKind.SHOP_COUNTER, Vec3(2.8f, 0f, -1.6f), -18f),
                InteriorPropPlacement(InteriorPropKind.WEAPON_RACK, Vec3(3.6f, 0f, -3.9f), 0f),
                InteriorPropPlacement(InteriorPropKind.ARMOR_STAND, Vec3(-4.5f, 0f, 0.8f), 85f),
                InteriorPropPlacement(InteriorPropKind.CRATE_BARREL, Vec3(4.3f, 0f, 2.2f), 10f),
            ),
            colliders = listOf(
                RectCollider(-3.3f, -2.6f, 1.5f, 1.4f),
                RectCollider(-0.2f, -2.3f, 1.2f, 0.7f),
                RectCollider(2.8f, -1.6f, 1.85f, 0.65f),
                RectCollider(-4.5f, 0.8f, 0.65f, 0.65f),
            ),
            npcs = listOf(
                SettlementNpcDef(
                    id = "vil_blacksmith",
                    name = "Tarek, o Ferreiro",
                    role = NpcRole.SHOP_VILLAGE,
                    startPos = Vec3(2.4f, 0f, -2.8f),
                    yawDeg = -18f,
                    tunicColorHex = 0x6B3B2B,
                    hairColorHex = 0x222020,
                    skinTone = NpcSkinTone.DEEP,
                    gender = NpcGender.MALE,
                    bodyStyle = NpcBodyStyle.BLACKSMITH,
                    hairStyle = NpcHairStyle.BALD_CROWN_BEARD,
                    beardKind = NpcBeardKind.SHORT,
                    propKind = NpcPropKind.HAMMER,
                    scale = 1.07f,
                ),
            ),
        ),

        // 3. Vila de Cinzabruna — Casa do Ancião Orson
        InteriorLayout(
            id = "vil_elder_house",
            title = "Casa do Ancião",
            theme = InteriorTheme.COTTAGE,
            parentZone = WorldZone.VILLAGE,
            returnDoorId = "door_vil_elder",
            halfW = 4.9f, halfD = 4.1f,
            spawnPos = Vec3(0f, 0f, 2.3f),
            exitPos = Vec3(0f, 0f, 3.55f),
            props = listOf(
                InteriorPropPlacement(InteriorPropKind.DOOR_MAT, Vec3(0f, 0f, 3.85f)),
                InteriorPropPlacement(InteriorPropKind.RUG_WARM, Vec3(0f, 0f, 0.2f)),
                InteriorPropPlacement(InteriorPropKind.FIREPLACE, Vec3(-3.0f, 0f, -3.7f)),
                InteriorPropPlacement(InteriorPropKind.BOOKSHELF, Vec3(1.8f, 0f, -3.8f)),
                InteriorPropPlacement(InteriorPropKind.BOOKSHELF, Vec3(3.8f, 0f, -1.8f), -90f),
                InteriorPropPlacement(InteriorPropKind.WAR_TABLE, Vec3(-0.3f, 0f, -1.1f), 0f, 0.85f),
                InteriorPropPlacement(InteriorPropKind.COZY_BED, Vec3(-3.9f, 0f, 1.3f), 90f, 0.92f),
            ),
            colliders = listOf(
                RectCollider(-3.0f, -3.5f, 1.55f, 0.7f),
                RectCollider(1.8f, -3.6f, 1.25f, 0.55f),
                RectCollider(-0.3f, -1.1f, 1.45f, 0.9f),
                RectCollider(-3.9f, 1.3f, 1.15f, 0.85f),
            ),
            npcs = listOf(
                SettlementNpcDef(
                    id = "vil_elder",
                    name = "Ancião Orson",
                    role = NpcRole.TALKER,
                    startPos = Vec3(-0.3f, 0f, -2.5f),
                    yawDeg = 0f,
                    tunicColorHex = 0x3D526B,
                    hairColorHex = 0xDCE1E6,
                    skinTone = NpcSkinTone.FAIR,
                    gender = NpcGender.MALE,
                    bodyStyle = NpcBodyStyle.ELDER_ROBE,
                    hairStyle = NpcHairStyle.ELDER_LONG_BEARD,
                    beardKind = NpcBeardKind.LONG,
                    propKind = NpcPropKind.STAFF,
                    scale = 0.98f,
                    lines = listOf(
                        DialogueLine("Ancião Orson", "Roupas encharcadas de lodo frio e poeira azulada nos ombros... Faz quarenta invernos que ninguém desce da trilha da Caverna Úmida assim."),
                        DialogueLine("Kael", "Saímos de um túnel antigo mais abaixo. Eu acordei sozinho na costa sul, sem memória de quem sou ou de como fui parar lá embaixo."),
                        DialogueLine("Ancião Orson", "Nenhuma estrada liga aquela costa às nossas montanhas há séculos — e ninguém sobrevivia às galerias seladas. Que você e a moça da tesoura estejam aqui é um sinal preocupante."),
                        DialogueLine("Ancião Orson", "Se busca respostas sobre essa espada sombria, suba até a Cidadela de Alta Pedra e procure o Cronista Vaelor no Grande Salão. Quando a montanha cala demais, é porque está tomando fôlego."),
                    ),
                ),
            ),
        ),

        // 4. Vila de Cinzabruna — Casa da Curandeira Mei
        InteriorLayout(
            id = "vil_cottage_west",
            title = "Casa da Curandeira",
            theme = InteriorTheme.COTTAGE,
            parentZone = WorldZone.VILLAGE,
            returnDoorId = "door_vil_healer",
            halfW = 4.9f, halfD = 4.1f,
            spawnPos = Vec3(0f, 0f, 2.3f),
            exitPos = Vec3(0f, 0f, 3.55f),
            props = listOf(
                InteriorPropPlacement(InteriorPropKind.DOOR_MAT, Vec3(0f, 0f, 3.85f)),
                InteriorPropPlacement(InteriorPropKind.RUG_HERB, Vec3(0f, 0f, 0.2f)),
                InteriorPropPlacement(InteriorPropKind.POTION_TABLE, Vec3(0.4f, 0f, -1.8f), 0f),
                InteriorPropPlacement(InteriorPropKind.BOOKSHELF, Vec3(-2.6f, 0f, -3.8f)),
                InteriorPropPlacement(InteriorPropKind.FIREPLACE, Vec3(2.8f, 0f, -3.7f)),
                InteriorPropPlacement(InteriorPropKind.COZY_BED, Vec3(-3.9f, 0f, 1.0f), 90f, 0.92f),
            ),
            colliders = listOf(
                RectCollider(0.4f, -1.8f, 1.35f, 0.7f),
                RectCollider(-2.6f, -3.6f, 1.25f, 0.55f),
                RectCollider(2.8f, -3.5f, 1.55f, 0.7f),
                RectCollider(-3.9f, 1.0f, 1.15f, 0.85f),
            ),
            npcs = listOf(
                SettlementNpcDef(
                    id = "vil_healer",
                    name = "Curandeira Mei",
                    role = NpcRole.TALKER,
                    startPos = Vec3(0.4f, 0f, -3.0f),
                    yawDeg = 0f,
                    tunicColorHex = 0x2F6E78,
                    hairColorHex = 0x1D1A1C,
                    skinTone = NpcSkinTone.OLIVE,
                    gender = NpcGender.FEMALE,
                    bodyStyle = NpcBodyStyle.WOMAN_DRESS,
                    hairStyle = NpcHairStyle.BRAID,
                    propKind = NpcPropKind.LANTERN,
                    scale = 0.94f,
                    lines = listOf(
                        DialogueLine("Curandeira Mei", "Colho ervas nas encostas acima do rio há doze estações. Este ano, até as raízes nascem frias e escuras perto das rochas."),
                        DialogueLine("Curandeira Mei", "Aproxime-se do poço central da vila se quiser descansar os pensamentos. A água clara costuma lembrar aquilo que o medo apaga."),
                    ),
                ),
            ),
        ),

        // 5. Vila de Cinzabruna — Casa do Vale (East Cottage)
        InteriorLayout(
            id = "vil_cottage_east",
            title = "Casa do Vale",
            theme = InteriorTheme.COTTAGE,
            parentZone = WorldZone.VILLAGE,
            returnDoorId = "door_vil_east",
            halfW = 4.9f, halfD = 4.1f,
            spawnPos = Vec3(0f, 0f, 2.3f),
            exitPos = Vec3(0f, 0f, 3.55f),
            props = listOf(
                InteriorPropPlacement(InteriorPropKind.DOOR_MAT, Vec3(0f, 0f, 3.85f)),
                InteriorPropPlacement(InteriorPropKind.RUG_WARM, Vec3(0f, 0f, 0.3f)),
                InteriorPropPlacement(InteriorPropKind.TAVERN_TABLE, Vec3(1.8f, 0f, -0.6f), 0f, 0.9f),
                InteriorPropPlacement(InteriorPropKind.COZY_BED, Vec3(-3.6f, 0f, -2.6f), 0f, 0.95f),
                InteriorPropPlacement(InteriorPropKind.FIREPLACE, Vec3(0.4f, 0f, -3.7f)),
                InteriorPropPlacement(InteriorPropKind.CRATE_BARREL, Vec3(4.1f, 0f, 2.0f)),
            ),
            colliders = listOf(
                RectCollider(1.8f, -0.6f, 1.05f, 1.05f),
                RectCollider(-3.6f, -2.6f, 0.85f, 1.15f),
                RectCollider(0.4f, -3.5f, 1.55f, 0.7f),
            ),
            npcs = listOf(
                SettlementNpcDef(
                    id = "vil_artisan",
                    name = "Artesã Nádia",
                    role = NpcRole.TALKER,
                    startPos = Vec3(-1.8f, 0f, -1.5f),
                    yawDeg = 35f,
                    tunicColorHex = 0xB87B3B,
                    hairColorHex = 0x241B16,
                    skinTone = NpcSkinTone.BROWN,
                    gender = NpcGender.FEMALE,
                    bodyStyle = NpcBodyStyle.WOMAN_TUNIC,
                    hairStyle = NpcHairStyle.AFRO_PUFF,
                    propKind = NpcPropKind.POUCH,
                    scale = 0.96f,
                    defaultPosture = NpcPosture.LEAN_REST,
                    lines = listOf(
                        DialogueLine("Artesã Nádia", "Não reconheço vocês dois... mas esse brilho cristalino nas suas botas só gruda em quem esteve bem fundo na rocha, perto da antiga mina."),
                        DialogueLine("Artesã Nádia", "Estranhos raramente chegam até Cinzabruna. Fiquem perto da lareira enquanto puderem — as noites da serra não perdoam forasteiros."),
                    ),
                ),
            ),
        ),

        // 6. Cidadela de Alta Pedra — Grande Salão do Castelo
        InteriorLayout(
            id = "cty_keep",
            title = "Grande Salão de Alta Pedra",
            theme = InteriorTheme.CASTLE_HALL,
            parentZone = WorldZone.MOUNTAIN_CITY,
            returnDoorId = "door_cty_keep",
            halfW = 7.8f, halfD = 8.2f,
            spawnPos = Vec3(0f, 0f, 6.2f),
            exitPos = Vec3(0f, 0f, 7.65f),
            props = listOf(
                InteriorPropPlacement(InteriorPropKind.DOOR_MAT, Vec3(0f, 0f, 7.85f)),
                InteriorPropPlacement(InteriorPropKind.RUG_ROYAL, Vec3(0f, 0f, 0.2f)),
                InteriorPropPlacement(InteriorPropKind.ROYAL_THRONE, Vec3(0f, 0f, -6.5f)),
                InteriorPropPlacement(InteriorPropKind.WAR_TABLE, Vec3(-3.8f, 0f, -1.8f), 12f),
                InteriorPropPlacement(InteriorPropKind.BOOKSHELF, Vec3(4.6f, 0f, -6.2f), 0f),
                InteriorPropPlacement(InteriorPropKind.BOOKSHELF, Vec3(-4.6f, 0f, -6.2f), 0f),
                InteriorPropPlacement(InteriorPropKind.ROYAL_PILLAR, Vec3(-4.4f, 0f, 3.2f)),
                InteriorPropPlacement(InteriorPropKind.ROYAL_PILLAR, Vec3(4.4f, 0f, 3.2f)),
                InteriorPropPlacement(InteriorPropKind.ROYAL_PILLAR, Vec3(-4.4f, 0f, -2.8f)),
                InteriorPropPlacement(InteriorPropKind.ROYAL_PILLAR, Vec3(4.4f, 0f, -2.8f)),
                InteriorPropPlacement(InteriorPropKind.HANGING_BANNER, Vec3(-3.2f, 1.5f, -7.8f)),
                InteriorPropPlacement(InteriorPropKind.HANGING_BANNER, Vec3(3.2f, 1.5f, -7.8f)),
                InteriorPropPlacement(InteriorPropKind.BRAZIER, Vec3(-2.6f, 0f, 5.2f)),
                InteriorPropPlacement(InteriorPropKind.BRAZIER, Vec3(2.6f, 0f, 5.2f)),
                InteriorPropPlacement(InteriorPropKind.BRAZIER, Vec3(-2.6f, 0f, -4.8f)),
                InteriorPropPlacement(InteriorPropKind.BRAZIER, Vec3(2.6f, 0f, -4.8f)),
                InteriorPropPlacement(InteriorPropKind.CHANDELIER, Vec3(0f, 4.4f, 0.0f), 0f, 1.25f),
            ),
            colliders = listOf(
                RectCollider(0f, -6.4f, 2.3f, 1.5f),
                RectCollider(-3.8f, -1.8f, 1.75f, 1.15f),
                RectCollider(4.6f, -6.2f, 1.25f, 0.55f),
                RectCollider(-4.6f, -6.2f, 1.25f, 0.55f),
                RectCollider(-4.4f, 3.2f, 0.72f, 0.72f),
                RectCollider(4.4f, 3.2f, 0.72f, 0.72f),
                RectCollider(-4.4f, -2.8f, 0.72f, 0.72f),
                RectCollider(4.4f, -2.8f, 0.72f, 0.72f),
            ),
            npcs = listOf(
                SettlementNpcDef(
                    id = "cty_chronicler",
                    name = "Cronista Vaelor",
                    role = NpcRole.TALKER,
                    startPos = Vec3(-1.8f, 0f, -2.4f),
                    yawDeg = 20f,
                    tunicColorHex = 0x25446E,
                    hairColorHex = 0xE6E9ED,
                    skinTone = NpcSkinTone.BROWN,
                    gender = NpcGender.MALE,
                    bodyStyle = NpcBodyStyle.ELDER_ROBE,
                    hairStyle = NpcHairStyle.ELDER_LONG_BEARD,
                    beardKind = NpcBeardKind.LONG,
                    propKind = NpcPropKind.STAFF,
                    scale = 1.0f,
                    lines = listOf(
                        DialogueLine("Cronista Vaelor", "Olhe para os picos atrás desta fortaleza. O povo chama aquilo de 'Montanhas Mudas'... mas há registros de uma era em que a pedra gritava em ferro e fogo."),
                        DialogueLine("Cronista Vaelor", "Os antigos selaram um fragmento de vontade sob o cume. Eles não conseguiram destruí-lo — então ergueram a floresta, a caverna e esta cidadela como camadas de silêncio."),
                        DialogueLine("Cronista Vaelor", "Espere... essa marca partida na guarda da sua espada. Já a vi nos pergaminhos perdidos da primeira guarda. De onde um forasteiro sem brasão tirou uma lâmina assim?"),
                        DialogueLine("Kael", "Não sei. Só me lembro de acordar sozinho perto de um penhasco na costa, sem ninguém por perto... com essa espada ao meu lado."),
                        DialogueLine("Cronista Vaelor", "Sozinho na costa? Nenhum dos nossos batedores vai ao litoral há décadas. Se a lâmina despertou justo quando as fendas do norte se abriram... a história é muito maior do que esta serra."),
                        DialogueLine("Cronista Vaelor", "Descanse, melhore seu aço e ouça quem caminha ao seu lado. Os selos não rompem só carne — rompem convicções."),
                    ),
                ),
                SettlementNpcDef(
                    id = "cty_captain",
                    name = "Capitã Brenna",
                    role = NpcRole.TALKER,
                    startPos = Vec3(2.4f, 0f, -3.5f),
                    yawDeg = -22f,
                    tunicColorHex = 0x9E2E2E,
                    hairColorHex = 0x8F4024,
                    skinTone = NpcSkinTone.FAIR,
                    gender = NpcGender.FEMALE,
                    bodyStyle = NpcBodyStyle.GUARD_ARMOR,
                    hairStyle = NpcHairStyle.PONYTAIL,
                    propKind = NpcPropKind.SPEAR,
                    scale = 1.02f,
                    defaultPosture = NpcPosture.LEAN_REST,
                    lines = listOf(
                        DialogueLine("Capitã Brenna", "Um mensageiro de Cinzabruna contou que dois desconhecidos surgiram do lado norte da mina velha. Achei que era exagero de taverna... até ver a poeira de cristal nas suas armaduras."),
                        DialogueLine("Capitã Brenna", "Mantenho trinta lâminas nas muralhas e nenhuma delas conseguiu me dizer o que abriu as fissuras ao norte. Algo grande acordou acima das nuvens."),
                        DialogueLine("Capitã Brenna", "Não peço que lute por nossa coroa — só não suba despreparado."),
                    ),
                ),
                SettlementNpcDef(
                    id = "cty_lord",
                    name = "Lorde Aldric",
                    role = NpcRole.TALKER,
                    startPos = Vec3(0f, 0f, -5.0f),
                    yawDeg = 0f,
                    tunicColorHex = 0x3E2F54,
                    hairColorHex = 0xB8BDC4,
                    skinTone = NpcSkinTone.OLIVE,
                    gender = NpcGender.MALE,
                    bodyStyle = NpcBodyStyle.ELDER_ROBE,
                    hairStyle = NpcHairStyle.SHORT_CROP,
                    beardKind = NpcBeardKind.SHORT,
                    scale = 1.05f,
                    lines = listOf(
                        DialogueLine("Lorde Aldric", "A Capitã Brenna me informou da sua chegada pelo vale. Há uma geração inteira ninguém cruza aquelas galerias subterrâneas vindo do sul."),
                        DialogueLine("Lorde Aldric", "O mundo lá fora pode ter esquecido a nossa vigília, mas algo desperta além destas montanhas. Use o Arsenal e a Botica Arcana enquanto nossas forjas ainda queimam."),
                    ),
                ),
            ),
        ),

        // 7. Cidadela de Alta Pedra — Pousada da Coroa Alta
        InteriorLayout(
            id = "cty_inn",
            title = "Pousada da Coroa Alta",
            theme = InteriorTheme.INN,
            parentZone = WorldZone.MOUNTAIN_CITY,
            returnDoorId = "door_cty_inn",
            halfW = 6.2f, halfD = 4.9f,
            spawnPos = Vec3(0f, 0f, 3.1f),
            exitPos = Vec3(0f, 0f, 4.35f),
            props = listOf(
                InteriorPropPlacement(InteriorPropKind.DOOR_MAT, Vec3(0f, 0f, 4.65f)),
                InteriorPropPlacement(InteriorPropKind.RUG_ROYAL, Vec3(0f, 0f, 0.2f), 0f, 0.42f),
                InteriorPropPlacement(InteriorPropKind.FIREPLACE, Vec3(0f, 0f, -4.6f)),
                InteriorPropPlacement(InteriorPropKind.SHOP_COUNTER, Vec3(-3.2f, 0f, -2.0f)),
                InteriorPropPlacement(InteriorPropKind.TAVERN_TABLE, Vec3(2.8f, 0f, 0.8f), -20f),
                InteriorPropPlacement(InteriorPropKind.COZY_BED, Vec3(4.9f, 0f, -3.2f)),
                InteriorPropPlacement(InteriorPropKind.BOOKSHELF, Vec3(-5.0f, 0f, -3.6f)),
                InteriorPropPlacement(InteriorPropKind.CHANDELIER, Vec3(0f, 3.2f, 0.2f)),
            ),
            colliders = listOf(
                RectCollider(0f, -4.4f, 1.6f, 0.8f),
                RectCollider(-3.2f, -2.0f, 1.85f, 0.65f),
                RectCollider(2.8f, 0.8f, 1.02f, 1.02f),
                RectCollider(4.9f, -3.2f, 0.9f, 1.25f),
            ),
            npcs = listOf(
                SettlementNpcDef(
                    id = "cty_innkeeper",
                    name = "Dama Helga (Pousada)",
                    role = NpcRole.INN_CITY,
                    startPos = Vec3(-3.2f, 0f, -3.2f),
                    yawDeg = 0f,
                    tunicColorHex = 0x8E3B4A,
                    hairColorHex = 0xD4D0C8,
                    skinTone = NpcSkinTone.OLIVE,
                    gender = NpcGender.FEMALE,
                    bodyStyle = NpcBodyStyle.WOMAN_DRESS,
                    hairStyle = NpcHairStyle.BUN_ELEGANT,
                    propKind = NpcPropKind.TRAY,
                    scale = 0.97f,
                ),
                SettlementNpcDef(
                    id = "cty_inn_guest",
                    name = "Mercenário Dorian",
                    role = NpcRole.TALKER,
                    startPos = com.example.game.geometry.InteriorBuilder.tavernStoolWorldPos(Vec3(2.8f, 0f, 0.8f), -20f, 1),
                    yawDeg = com.example.game.geometry.InteriorBuilder.yawDegFacing(
                        com.example.game.geometry.InteriorBuilder.tavernStoolWorldPos(Vec3(2.8f, 0f, 0.8f), -20f, 1),
                        Vec3(2.8f, 0f, 0.8f),
                    ),
                    tunicColorHex = 0x455C73,
                    hairColorHex = 0x261F1C,
                    skinTone = NpcSkinTone.TAN,
                    gender = NpcGender.MALE,
                    bodyStyle = NpcBodyStyle.SCOUT_CLOAK,
                    hairStyle = NpcHairStyle.SHORT_CROP,
                    beardKind = NpcBeardKind.SHORT,
                    scale = 1.0f,
                    defaultPosture = NpcPosture.SIT,
                    lines = listOf(
                        DialogueLine("Dorian", "Aceitei escoltar uma caravana até aqui e perdi dois cavalos no frio. Agora fico bebendo até a nevasca passar."),
                        DialogueLine("Dorian", "Dizem que quem sobe além do Grande Salão ouve sinos enterrados dentro da rocha."),
                    ),
                ),
            ),
        ),

        // 8. Cidadela de Alta Pedra — Arsenal Real
        InteriorLayout(
            id = "cty_armory",
            title = "Arsenal Real de Alta Pedra",
            theme = InteriorTheme.FORGE,
            parentZone = WorldZone.MOUNTAIN_CITY,
            returnDoorId = "door_cty_armory",
            halfW = 5.3f, halfD = 4.3f,
            spawnPos = Vec3(0f, 0f, 2.5f),
            exitPos = Vec3(0f, 0f, 3.75f),
            props = listOf(
                InteriorPropPlacement(InteriorPropKind.DOOR_MAT, Vec3(0f, 0f, 4.05f)),
                InteriorPropPlacement(InteriorPropKind.FORGE_FURNACE, Vec3(-3.3f, 0f, -2.5f), 25f),
                InteriorPropPlacement(InteriorPropKind.ANVIL_STATION, Vec3(-0.3f, 0f, -2.2f)),
                InteriorPropPlacement(InteriorPropKind.SHOP_COUNTER, Vec3(2.8f, 0f, -1.6f), -18f),
                InteriorPropPlacement(InteriorPropKind.WEAPON_RACK, Vec3(3.6f, 0f, -3.9f)),
                InteriorPropPlacement(InteriorPropKind.ARMOR_STAND, Vec3(-4.5f, 0f, 0.9f), 90f),
                InteriorPropPlacement(InteriorPropKind.ARMOR_STAND, Vec3(4.5f, 0f, 0.9f), -90f),
            ),
            colliders = listOf(
                RectCollider(-3.3f, -2.5f, 1.5f, 1.4f),
                RectCollider(-0.3f, -2.2f, 1.2f, 0.7f),
                RectCollider(2.8f, -1.6f, 1.85f, 0.65f),
                RectCollider(-4.5f, 0.9f, 0.65f, 0.65f),
                RectCollider(4.5f, 0.9f, 0.65f, 0.65f),
            ),
            npcs = listOf(
                SettlementNpcDef(
                    id = "cty_armorer",
                    name = "Mestre Garan (Arsenal)",
                    role = NpcRole.SHOP_CITY_GEAR,
                    startPos = Vec3(2.4f, 0f, -2.8f),
                    yawDeg = -18f,
                    tunicColorHex = 0x445163,
                    hairColorHex = 0x9BA0A6,
                    skinTone = NpcSkinTone.FAIR,
                    gender = NpcGender.MALE,
                    bodyStyle = NpcBodyStyle.BLACKSMITH,
                    hairStyle = NpcHairStyle.BALD_CROWN_BEARD,
                    beardKind = NpcBeardKind.LONG,
                    propKind = NpcPropKind.HAMMER,
                    scale = 1.09f,
                ),
            ),
        ),

        // 9. Cidadela de Alta Pedra — Botica Arcana do Cume
        InteriorLayout(
            id = "cty_arcane",
            title = "Botica Arcana do Cume",
            theme = InteriorTheme.ARCANE_SHOP,
            parentZone = WorldZone.MOUNTAIN_CITY,
            returnDoorId = "door_cty_arcane",
            halfW = 5.1f, halfD = 4.3f,
            spawnPos = Vec3(0f, 0f, 2.5f),
            exitPos = Vec3(0f, 0f, 3.75f),
            props = listOf(
                InteriorPropPlacement(InteriorPropKind.DOOR_MAT, Vec3(0f, 0f, 4.05f)),
                InteriorPropPlacement(InteriorPropKind.RUG_ARCANE, Vec3(0f, 0f, 0.3f)),
                InteriorPropPlacement(InteriorPropKind.POTION_TABLE, Vec3(-2.2f, 0f, -1.6f), 15f),
                InteriorPropPlacement(InteriorPropKind.SHOP_COUNTER, Vec3(2.2f, 0f, -1.5f), -12f),
                InteriorPropPlacement(InteriorPropKind.BOOKSHELF, Vec3(-2.4f, 0f, -3.9f)),
                InteriorPropPlacement(InteriorPropKind.BOOKSHELF, Vec3(2.4f, 0f, -3.9f)),
                InteriorPropPlacement(InteriorPropKind.BRAZIER, Vec3(4.1f, 0f, 2.0f)),
                InteriorPropPlacement(InteriorPropKind.CHANDELIER, Vec3(0f, 3.2f, 0.2f)),
            ),
            colliders = listOf(
                RectCollider(-2.2f, -1.6f, 1.35f, 0.7f),
                RectCollider(2.2f, -1.5f, 1.85f, 0.65f),
                RectCollider(-2.4f, -3.7f, 1.25f, 0.55f),
                RectCollider(2.4f, -3.7f, 1.25f, 0.55f),
            ),
            npcs = listOf(
                SettlementNpcDef(
                    id = "cty_alchemist",
                    name = "Selene (Botica Arcana)",
                    role = NpcRole.SHOP_CITY_ARCANE,
                    startPos = Vec3(2.2f, 0f, -2.7f),
                    yawDeg = -12f,
                    tunicColorHex = 0x5E3E8C,
                    hairColorHex = 0x201824,
                    skinTone = NpcSkinTone.DEEP,
                    gender = NpcGender.FEMALE,
                    bodyStyle = NpcBodyStyle.SCHOLAR_COAT,
                    hairStyle = NpcHairStyle.AFRO_PUFF,
                    propKind = NpcPropKind.BOOK,
                    scale = 0.96f,
                ),
            ),
        ),
    )

    private val byId = allInteriors.associateBy { it.id }

    fun all(): List<InteriorLayout> = allInteriors
    fun byId(id: String): InteriorLayout? = byId[id]
}
