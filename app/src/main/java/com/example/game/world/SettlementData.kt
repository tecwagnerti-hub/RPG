package com.example.game.world

import com.example.game.geometry.NpcBodyStyle
import com.example.game.geometry.NpcGender
import com.example.game.geometry.NpcHairStyle
import com.example.game.geometry.NpcPosture
import com.example.game.geometry.NpcPropKind
import com.example.game.geometry.NpcSkinTone
import com.example.game.math.Vec3
import kotlin.math.abs

enum class BuildingKind {
    COTTAGE_A,
    COTTAGE_B,
    INN,
    FORGE,
    MARKET_STALL,
    WELL,
    CITY_KEEP,
    WALL_SEGMENT,
    WATCHTOWER,
    GATEHOUSE,
    FOUNTAIN,
    LANTERN,
    FENCE,
    FLOWER_BED,
    CRATE_BARREL,
    PINE_TREE,
}

data class SettlementProp(
    val kind: BuildingKind,
    val pos: Vec3,
    val yawDeg: Float = 0f,
    val scale: Float = 1f,
)

data class RectCollider(
    val cx: Float,
    val cz: Float,
    val halfW: Float,
    val halfD: Float,
)

enum class NpcRole {
    TALKER,
    SHOP_VILLAGE,
    SHOP_CITY_GEAR,
    SHOP_CITY_ARCANE,
    INN_VILLAGE,
    INN_CITY,
    SAVE_ALTAR,
}

data class DialogueLine(
    val speaker: String,
    val text: String,
)

enum class NpcBeardKind {
    NONE,
    SHORT,
    LONG,
}

data class SettlementNpcDef(
    val id: String,
    val name: String,
    val role: NpcRole,
    val startPos: Vec3,
    val yawDeg: Float,
    val tunicColorHex: Int,
    val hairColorHex: Int = 0x3A281E,
    val skinTone: NpcSkinTone = NpcSkinTone.OLIVE,
    val gender: NpcGender = NpcGender.MALE,
    val bodyStyle: NpcBodyStyle = NpcBodyStyle.SCOUT_CLOAK,
    val hairStyle: NpcHairStyle = NpcHairStyle.SHORT_CROP,
    val beardKind: NpcBeardKind = NpcBeardKind.NONE,
    val propKind: NpcPropKind = NpcPropKind.NONE,
    val scale: Float = 1.0f,
    val defaultPosture: NpcPosture = NpcPosture.STAND,
    val patrolWaypoints: List<Vec3> = emptyList(),
    val patrolSpeed: Float = 2.0f,
    val lines: List<DialogueLine> = emptyList(),
)

data class SettlementLayout(
    val zone: WorldZone,
    val title: String,
    val spawnPos: Vec3,
    val exitPos: Vec3,
    val exitLabel: String,
    val boundRadius: Float,
    val props: List<SettlementProp>,
    val colliders: List<RectCollider>,
    val npcs: List<SettlementNpcDef>,
) {
    fun resolveCollision(pos: Vec3, radius: Float): Vec3 {
        var x = pos.x
        var z = pos.z
        // Outer circular boundary keeping hero smoothly inside valley/citadel
        val distSq = x * x + z * z
        val maxR = boundRadius - radius
        if (distSq > maxR * maxR && distSq > 1e-6f) {
            val d = kotlin.math.sqrt(distSq)
            x = (x / d) * maxR
            z = (z / d) * maxR
        }
        // Solid building/wall colliders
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

object SettlementData {
    // Coastal World Map (post-Dryad Grotto -> Damp Cavern entrance)
    val WORLD_FOREST_NODE = Vec3(0f, 0f, 11.4f)
    val WORLD_CAVERN_NODE = Vec3(0f, 0f, -9.6f)

    // Separate Highland World Map (post-Cavern Floor 3 sunlit exit -> Mountain Valley & Citadel!)
    val HIGHLAND_CAVERN_EXIT_NODE = Vec3(-14.2f, 0f, 12.6f)
    val HIGHLAND_VILLAGE_NODE = Vec3(10.8f, 0f, 8.6f)
    val HIGHLAND_CITY_NODE = Vec3(1.6f, 0f, -13.8f)

    // Legacy aliases pointing to Highland nodes where settlement landmarks live
    val WORLD_VILLAGE_NODE = HIGHLAND_VILLAGE_NODE
    val WORLD_CITY_NODE = HIGHLAND_CITY_NODE

    // Landmark reflection dialogue triggers (lets Kael & Lina talk without cloning NPCs!)
    val VILLAGE_WELL_REFLECTION = listOf(
        DialogueLine("Kael", "Esta água limpa devolve o meu rosto... mas não me devolve um único nome antes de acordar sozinho perto daquelas pedras."),
        DialogueLine("Kael", "Ninguém aqui sabe de onde eu vim — nem eu mesmo. Só vejo o jeito como os guardas encaram o aço negro nas minhas costas."),
        DialogueLine("Lina", "Você reparou como todo mundo pergunta por que eu carrego uma tesoura maior que o meu braço? Era do ateliê do meu pai, em Alta Pedra."),
        DialogueLine("Lina", "Ele forjava mantos para os guardiões do selo... até o dia em que cortou as amarras da própria família para que eu fugisse antes do desabamento."),
        DialogueLine("Lina", "Quando te achei naquela caverna, você parecia tão perdido quanto eu estive aos quinze. Por isso fiquei."),
    )
    val CITY_FOUNTAIN_REFLECTION = listOf(
        DialogueLine("Lina", "É estranho voltar a Alta Pedra depois de tantos anos. As pedras parecem menores... e o medo que eu sentia parece muito maior."),
        DialogueLine("Lina", "Meu irmão subiu para o cume antes do selamento. Ele me disse: 'Faça cortes limpos, Lina. Não deixe o medo mastigar a costura.'"),
        DialogueLine("Kael", "Cada passo em direção ao cume torna o peso desta lâmina mais familiar. Como uma lembrança que eu preferia não destrancar."),
        DialogueLine("Kael", "Mas a verdade costuma doer menos que a mentira que a gente inventa para sobreviver. Vamos seguir em frente."),
    )
    const val WORLD_BOUND_RX = 21.8f
    const val WORLD_BOUND_RZ = 25.4f

    // ─── Working Shops & Inns ────────────────────────────────────────────────

    fun buildShopState(role: NpcRole, keeperName: String): ShopState = when (role) {
        NpcRole.SHOP_VILLAGE -> ShopState(
            shopId = "shop_village",
            shopName = "Forja & Empório de Cinzabruna",
            keeperName = keeperName,
            greeting = "Se o frio da serra não te quebrar, aço honesto pode te manter vivo.",
            offers = listOf(
                equipOffer("wpn_slate_blade"),
                equipOffer("wpn_silver_claymore"),
                equipOffer("arm_cavern_scale"),
                equipOffer("arm_iron_brigandine"),
                equipOffer("nck_amber_ward"),
                equipOffer("brc_hunter_guard"),
                ShopOffer(RpgCatalog.CONSUMABLE_ELIXIR_ID, ShopOfferKind.ELIXIR, "Elixir da Floresta", "Recupera 120 PV instantaneamente.", RpgCatalog.ELIXIR_PRICE, statSummary = "+120 PV"),
                ShopOffer(RpgCatalog.CONSUMABLE_ETHER_ID, ShopOfferKind.ETHER, "Éter de Mana", "Recupera 45 MP instantaneamente.", RpgCatalog.ETHER_PRICE, statSummary = "+45 MP"),
            ),
        )
        NpcRole.SHOP_CITY_GEAR -> ShopState(
            shopId = "shop_city_gear",
            shopName = "Arsenal Real de Alta Pedra",
            keeperName = keeperName,
            greeting = "Aço das alturas não perdoa hesitação. Escolha o que aguenta o peso do cume.",
            offers = listOf(
                equipOffer("wpn_silver_claymore"),
                equipOffer("wpn_mountain_warden"),
                equipOffer("arm_iron_brigandine"),
                equipOffer("arm_citadel_plate"),
                equipOffer("brc_citadel_signet"),
            ),
        )
        else -> ShopState(
            shopId = "shop_city_arcane",
            shopName = "Botica Arcana do Cume",
            keeperName = keeperName,
            greeting = "Os ventos que descem da fenda trazem febre e sombra. Leve reservas antes de subir.",
            offers = listOf(
                equipOffer("nck_amber_ward"),
                equipOffer("nck_storm_locket"),
                equipOffer("brc_hunter_guard"),
                equipOffer("brc_citadel_signet"),
                ShopOffer(RpgCatalog.CONSUMABLE_ELIXIR_ID, ShopOfferKind.ELIXIR, "Elixir da Floresta", "Recupera 120 PV em combate ou exploração.", RpgCatalog.ELIXIR_PRICE, statSummary = "+120 PV"),
                ShopOffer(RpgCatalog.CONSUMABLE_ETHER_ID, ShopOfferKind.ETHER, "Éter de Mana", "Recupera 45 MP em combate ou exploração.", RpgCatalog.ETHER_PRICE, statSummary = "+45 MP"),
            ),
        )
    }

    private fun equipOffer(id: String): ShopOffer {
        val e = RpgCatalog.equipById(id) ?: error("EquipItem missing: $id")
        val stats = buildList {
            if (e.bonusAtk > 0) add("+${e.bonusAtk} ATQ")
            if (e.bonusDef > 0) add("+${e.bonusDef} DEF")
            if (e.bonusMaxHp > 0) add("+${e.bonusMaxHp} PV")
            if (e.bonusMaxSp > 0) add("+${e.bonusMaxSp} SP")
            if (e.bonusMaxMp > 0) add("+${e.bonusMaxMp} MP")
        }.joinToString(" · ")
        return ShopOffer(
            id = e.id,
            kind = ShopOfferKind.EQUIPMENT,
            name = e.name,
            description = e.description,
            price = e.price,
            equipSlot = e.slot,
            statSummary = stats,
        )
    }

    fun buildInnState(role: NpcRole, keeperName: String): InnState = when (role) {
        NpcRole.INN_VILLAGE -> InnState(
            innId = "inn_village",
            innName = "Estalagem da Brasa",
            keeperName = keeperName,
            description = "Camas quentes, lareira acesa e silêncio longe dos ventos da caverna. Restaura todo PV, SP e MP do grupo.",
            costCoins = 25,
        )
        else -> InnState(
            innId = "inn_city",
            innName = "Pousada da Coroa Alta",
            keeperName = keeperName,
            description = "Salões aquecidos sobre os penhascos da cidadela. Restaura 100% de PV, SP e MP de todo o grupo.",
            costCoins = 50,
        )
    }

    // ─── Vila de Cinzabruna (Cozy Mountain Valley Village) ───────────────────

    val villageLayout: SettlementLayout = SettlementLayout(
        zone = WorldZone.VILLAGE,
        title = "Vila de Cinzabruna",
        spawnPos = Vec3(0f, 0f, 18.5f),
        exitPos = Vec3(0f, 0f, 22.8f),
        exitLabel = "Mapa Mundial",
        boundRadius = 25.5f,
        props = listOf(
            // Central landmark
            SettlementProp(BuildingKind.WELL, Vec3(0f, 0f, 0f), 0f, 1.0f),
            // Estalagem da Brasa (NW)
            SettlementProp(BuildingKind.INN, Vec3(-10.8f, 0f, -6.5f), 28f, 1.0f),
            // Ferreiro Tarek (NE)
            SettlementProp(BuildingKind.FORGE, Vec3(11.0f, 0f, -5.8f), -32f, 1.0f),
            // Houses framing the warm valley
            SettlementProp(BuildingKind.COTTAGE_A, Vec3(-12.5f, 0f, 8.2f), 55f, 1.0f),
            SettlementProp(BuildingKind.COTTAGE_B, Vec3(12.2f, 0f, 8.6f), -58f, 1.0f),
            SettlementProp(BuildingKind.COTTAGE_B, Vec3(-1.5f, 0f, -15.0f), 4f, 1.05f),
            // Market stall beside forge
            SettlementProp(BuildingKind.MARKET_STALL, Vec3(7.2f, 0f, 2.2f), -90f, 1.0f),
            // Warm street lanterns lighting the square
            SettlementProp(BuildingKind.LANTERN, Vec3(-4.2f, 0f, 4.2f), 40f),
            SettlementProp(BuildingKind.LANTERN, Vec3(4.2f, 0f, 4.2f), -140f),
            SettlementProp(BuildingKind.LANTERN, Vec3(-4.2f, 0f, -4.2f), -35f),
            SettlementProp(BuildingKind.LANTERN, Vec3(4.2f, 0f, -4.2f), 145f),
            SettlementProp(BuildingKind.LANTERN, Vec3(-2.6f, 0f, 16.5f), 0f),
            SettlementProp(BuildingKind.LANTERN, Vec3(2.6f, 0f, 16.5f), 180f),
            // Fences, flowers, crates
            SettlementProp(BuildingKind.FENCE, Vec3(-8.5f, 0f, 13.8f), 25f),
            SettlementProp(BuildingKind.FENCE, Vec3(8.5f, 0f, 13.8f), -25f),
            SettlementProp(BuildingKind.FLOWER_BED, Vec3(-4.6f, 0f, 0.2f), 90f),
            SettlementProp(BuildingKind.FLOWER_BED, Vec3(4.6f, 0f, -0.4f), -90f),
            SettlementProp(BuildingKind.CRATE_BARREL, Vec3(9.4f, 0f, -2.5f), 15f),
            SettlementProp(BuildingKind.CRATE_BARREL, Vec3(-8.2f, 0f, -2.4f), -22f),
            // Pines ringing the valley
            SettlementProp(BuildingKind.PINE_TREE, Vec3(-19.5f, 0f, -12.5f), 10f, 1.2f),
            SettlementProp(BuildingKind.PINE_TREE, Vec3(-19.2f, 0f, 1.5f), 42f, 1.1f),
            SettlementProp(BuildingKind.PINE_TREE, Vec3(-16.8f, 0f, 16.2f), 70f, 1.15f),
            SettlementProp(BuildingKind.PINE_TREE, Vec3(19.2f, 0f, -11.5f), 120f, 1.25f),
            SettlementProp(BuildingKind.PINE_TREE, Vec3(19.5f, 0f, 2.5f), 15f, 1.05f),
            SettlementProp(BuildingKind.PINE_TREE, Vec3(16.5f, 0f, 16.8f), 85f, 1.18f),
            SettlementProp(BuildingKind.PINE_TREE, Vec3(-11.0f, 0f, -19.0f), 30f, 1.22f),
            SettlementProp(BuildingKind.PINE_TREE, Vec3(9.5f, 0f, -19.2f), 60f, 1.15f),
        ),
        colliders = listOf(
            RectCollider(0f, 0f, 1.55f, 1.55f),          // Well
            RectCollider(-10.8f, -6.5f, 4.1f, 3.2f),     // Inn
            RectCollider(11.0f, -5.8f, 3.1f, 2.4f),      // Forge
            RectCollider(-12.5f, 8.2f, 2.9f, 2.4f),      // Cottage SW
            RectCollider(12.2f, 8.6f, 2.9f, 2.4f),       // Cottage SE
            RectCollider(-1.5f, -15.0f, 3.0f, 2.5f),     // Cottage N
            RectCollider(7.2f, 2.2f, 1.0f, 1.9f),        // Market stall
        ),
        npcs = listOf(
            // Outdoor scout welcoming travelers (shop, inn, elder & healer are now inside their buildings!)
            SettlementNpcDef(
                id = "vil_scout",
                name = "Batedor Tomas",
                role = NpcRole.TALKER,
                startPos = Vec3(3.4f, 0f, 11.4f),
                yawDeg = -160f,
                tunicColorHex = 0x3A6644,
                hairColorHex = 0x3F2D20,
                skinTone = NpcSkinTone.OLIVE,
                gender = NpcGender.MALE,
                bodyStyle = NpcBodyStyle.SCOUT_CLOAK,
                hairStyle = NpcHairStyle.SCOUT_HOOD,
                beardKind = NpcBeardKind.SHORT,
                propKind = NpcPropKind.LANTERN,
                scale = 1.0f,
                defaultPosture = NpcPosture.LEAN_REST,
                lines = listOf(
                    DialogueLine("Batedor Tomas", "Três patrulhas subiram para Alta Pedra na semana passada. Só uma voltou — e eles não falavam de feras. Falavam de uma voz metálica ecoando nas fendas."),
                    DialogueLine("Batedor Tomas", "Se for encarar a cidadela, entre antes na Forja do Tarek logo ali à direita. Espada de floresta não risca pedra antiga."),
                ),
            ),
            // Walking patrol NPCs with varied genders, ethnicities & silhouettes
            SettlementNpcDef(
                id = "vil_patrol_guard",
                name = "Guarda Amara",
                role = NpcRole.TALKER,
                startPos = Vec3(-5.5f, 0f, 5.5f),
                yawDeg = 90f,
                tunicColorHex = 0x3F587A,
                hairColorHex = 0x1E1816,
                skinTone = NpcSkinTone.DEEP,
                gender = NpcGender.FEMALE,
                bodyStyle = NpcBodyStyle.GUARD_ARMOR,
                hairStyle = NpcHairStyle.PONYTAIL,
                propKind = NpcPropKind.SPEAR,
                scale = 1.0f,
                patrolWaypoints = listOf(
                    Vec3(-5.5f, 0f, 5.5f),
                    Vec3(5.5f, 0f, 5.5f),
                    Vec3(5.5f, 0f, -5.5f),
                    Vec3(-5.5f, 0f, -5.5f),
                ),
                patrolSpeed = 1.9f,
                lines = listOf(
                    DialogueLine("Guarda Amara", "As lanternas ficam acesas até o amanhecer. Enquanto o fogo não falhar, a vila respira."),
                    DialogueLine("Guarda Amara", "Se ouvir o chão vibrar à noite, não saia pela estrada leste. São os ecos que descem da cidadela."),
                ),
            ),
            SettlementNpcDef(
                id = "vil_walker_woman",
                name = "Aldeã Claire",
                role = NpcRole.TALKER,
                startPos = Vec3(-3.2f, 0f, -2.5f),
                yawDeg = 0f,
                tunicColorHex = 0x7A9454,
                hairColorHex = 0xB87F3D,
                skinTone = NpcSkinTone.FAIR,
                gender = NpcGender.FEMALE,
                bodyStyle = NpcBodyStyle.WOMAN_TUNIC,
                hairStyle = NpcHairStyle.LONG_WAVY,
                propKind = NpcPropKind.POUCH,
                scale = 0.94f,
                patrolWaypoints = listOf(
                    Vec3(-3.2f, 0f, -2.5f),
                    Vec3(3.2f, 0f, -2.5f),
                    Vec3(3.2f, 0f, 1.5f),
                    Vec3(-3.2f, 0f, 1.5f),
                ),
                patrolSpeed = 1.45f,
                lines = listOf(
                    DialogueLine("Claire", "O pão da Mirela ainda tem cheiro de calma, mas os mais velhos já não dormem direito. Todos sentem que a serra mudou."),
                ),
            ),
            SettlementNpcDef(
                id = "vil_walker_courier",
                name = "Mensageiro Davi",
                role = NpcRole.TALKER,
                startPos = Vec3(0f, 0f, 13.5f),
                yawDeg = 180f,
                tunicColorHex = 0xB08035,
                hairColorHex = 0x221914,
                skinTone = NpcSkinTone.BROWN,
                gender = NpcGender.MALE,
                bodyStyle = NpcBodyStyle.MERCHANT_VEST,
                hairStyle = NpcHairStyle.AFRO_PUFF,
                propKind = NpcPropKind.POUCH,
                scale = 0.95f,
                patrolWaypoints = listOf(
                    Vec3(-2.4f, 0f, 13.5f),
                    Vec3(2.4f, 0f, 13.5f),
                    Vec3(2.4f, 0f, 6.2f),
                    Vec3(-2.4f, 0f, 6.2f),
                ),
                patrolSpeed = 2.4f,
                lines = listOf(
                    DialogueLine("Davi", "Trago cartas da Cidadela toda terça-feira. Nesta semana... o correio veio selado em cera preta. Nunca vi a Capitã Brenna mandar um aviso assim."),
                ),
            ),
        ),
    )

    // ─── Cidadela de Alta Pedra (Grand Mountain Fortress City) ───────────────

    val cityLayout: SettlementLayout = SettlementLayout(
        zone = WorldZone.MOUNTAIN_CITY,
        title = "Cidadela de Alta Pedra",
        spawnPos = Vec3(0f, 0f, 22.0f),
        exitPos = Vec3(0f, 0f, 26.8f),
        exitLabel = "Mapa Mundial",
        boundRadius = 31.5f,
        props = listOf(
            // Grand northern citadel keep
            SettlementProp(BuildingKind.CITY_KEEP, Vec3(0f, 0f, -19.5f), 0f, 1.0f),
            // Central fountain & sword monument
            SettlementProp(BuildingKind.FOUNTAIN, Vec3(0f, 0f, 0f), 0f, 1.0f),
            // Southern gatehouse flanking exit road
            SettlementProp(BuildingKind.GATEHOUSE, Vec3(0f, 0f, 26.8f), 180f, 1.0f),
            // Walled perimeter segments & corner watchtowers
            SettlementProp(BuildingKind.WALL_SEGMENT, Vec3(-12.5f, 0f, 26.8f), 0f),
            SettlementProp(BuildingKind.WALL_SEGMENT, Vec3(12.5f, 0f, 26.8f), 0f),
            SettlementProp(BuildingKind.WALL_SEGMENT, Vec3(-26.8f, 0f, 12.0f), 90f),
            SettlementProp(BuildingKind.WALL_SEGMENT, Vec3(-26.8f, 0f, 0f), 90f),
            SettlementProp(BuildingKind.WALL_SEGMENT, Vec3(-26.8f, 0f, -12.0f), 90f),
            SettlementProp(BuildingKind.WALL_SEGMENT, Vec3(26.8f, 0f, 12.0f), 90f),
            SettlementProp(BuildingKind.WALL_SEGMENT, Vec3(26.8f, 0f, 0f), 90f),
            SettlementProp(BuildingKind.WALL_SEGMENT, Vec3(26.8f, 0f, -12.0f), 90f),
            SettlementProp(BuildingKind.WATCHTOWER, Vec3(-25.5f, 0f, 24.5f), 0f, 1.0f),
            SettlementProp(BuildingKind.WATCHTOWER, Vec3(25.5f, 0f, 24.5f), 0f, 1.0f),
            SettlementProp(BuildingKind.WATCHTOWER, Vec3(-25.5f, 0f, -20.5f), 0f, 1.1f),
            SettlementProp(BuildingKind.WATCHTOWER, Vec3(25.5f, 0f, -20.5f), 0f, 1.1f),
            // Pousada da Coroa Alta (West Avenue)
            SettlementProp(BuildingKind.INN, Vec3(-15.5f, 0f, -2.5f), 90f, 1.05f),
            // Arsenal Forge (East Avenue)
            SettlementProp(BuildingKind.FORGE, Vec3(15.5f, 0f, -3.5f), -90f, 1.05f),
            // Arcane Market Stalls & Townhouses
            SettlementProp(BuildingKind.MARKET_STALL, Vec3(11.5f, 0f, 9.2f), -110f, 1.05f),
            SettlementProp(BuildingKind.MARKET_STALL, Vec3(-11.5f, 0f, 9.2f), 110f, 1.05f),
            SettlementProp(BuildingKind.COTTAGE_B, Vec3(-16.5f, 0f, 14.5f), 78f, 1.0f),
            SettlementProp(BuildingKind.COTTAGE_B, Vec3(16.5f, 0f, 14.5f), -78f, 1.0f),
            // Street lanterns lining the royal avenue
            SettlementProp(BuildingKind.LANTERN, Vec3(-5.5f, 0f, 14.5f), 0f),
            SettlementProp(BuildingKind.LANTERN, Vec3(5.5f, 0f, 14.5f), 180f),
            SettlementProp(BuildingKind.LANTERN, Vec3(-6.2f, 0f, 4.8f), 0f),
            SettlementProp(BuildingKind.LANTERN, Vec3(6.2f, 0f, 4.8f), 180f),
            SettlementProp(BuildingKind.LANTERN, Vec3(-6.2f, 0f, -6.8f), 0f),
            SettlementProp(BuildingKind.LANTERN, Vec3(6.2f, 0f, -6.8f), 180f),
            SettlementProp(BuildingKind.LANTERN, Vec3(-5.5f, 0f, -12.8f), 0f),
            SettlementProp(BuildingKind.LANTERN, Vec3(5.5f, 0f, -12.8f), 180f),
            // Planters, barrels, alpine pines
            SettlementProp(BuildingKind.FLOWER_BED, Vec3(-7.6f, 0f, 0f), 90f),
            SettlementProp(BuildingKind.FLOWER_BED, Vec3(7.6f, 0f, 0f), -90f),
            SettlementProp(BuildingKind.CRATE_BARREL, Vec3(13.2f, 0f, 5.4f), 20f),
            SettlementProp(BuildingKind.CRATE_BARREL, Vec3(-13.2f, 0f, 5.4f), -18f),
            SettlementProp(BuildingKind.PINE_TREE, Vec3(-21.2f, 0f, -12.5f), 15f, 1.15f),
            SettlementProp(BuildingKind.PINE_TREE, Vec3(21.2f, 0f, -12.5f), 45f, 1.15f),
        ),
        colliders = listOf(
            RectCollider(0f, -19.5f, 7.2f, 4.8f),      // Keep
            RectCollider(0f, 0f, 3.4f, 3.4f),          // Fountain
            RectCollider(-15.5f, -2.5f, 3.3f, 4.2f),   // Inn
            RectCollider(15.5f, -3.5f, 2.5f, 3.2f),    // Forge
            RectCollider(-16.5f, 14.5f, 2.5f, 3.0f),   // Townhouse W
            RectCollider(16.5f, 14.5f, 2.5f, 3.0f),    // Townhouse E
            RectCollider(11.5f, 9.2f, 1.4f, 1.8f),     // Stall E
            RectCollider(-11.5f, 9.2f, 1.4f, 1.8f),    // Stall W
            RectCollider(-26.8f, 0f, 1.4f, 26f),       // West wall
            RectCollider(26.8f, 0f, 1.4f, 26f),        // East wall
        ),
        npcs = listOf(
            // Outdoor royal guards & townsfolk (armorer, alchemist, innkeeper, chronicler & captain are now inside!)
            // Walking NPCs with rich distinct silhouettes & ethnicities
            SettlementNpcDef(
                id = "cty_guard_patrol_a",
                name = "Sentinela Kofi",
                role = NpcRole.TALKER,
                startPos = Vec3(-7.5f, 0f, 16.5f),
                yawDeg = 0f,
                tunicColorHex = 0x355070,
                hairColorHex = 0x1A1614,
                skinTone = NpcSkinTone.DEEP,
                gender = NpcGender.MALE,
                bodyStyle = NpcBodyStyle.GUARD_ARMOR,
                hairStyle = NpcHairStyle.GUARD_HELM,
                propKind = NpcPropKind.SPEAR,
                scale = 1.05f,
                patrolWaypoints = listOf(
                    Vec3(-7.5f, 0f, 16.5f),
                    Vec3(-7.5f, 0f, -7.5f),
                    Vec3(7.5f, 0f, -7.5f),
                    Vec3(7.5f, 0f, 16.5f),
                ),
                patrolSpeed = 2.2f,
                lines = listOf(
                    DialogueLine("Sentinela Kofi", "Muralhas em alerta desde a lua passada. Mantenha suas armas embainhadas dentro da praça."),
                ),
            ),
            SettlementNpcDef(
                id = "cty_scholar_walk",
                name = "Estudiosa Lyra",
                role = NpcRole.TALKER,
                startPos = Vec3(-5.8f, 0f, -5.8f),
                yawDeg = 90f,
                tunicColorHex = 0x3A6F8C,
                hairColorHex = 0x38251C,
                skinTone = NpcSkinTone.TAN,
                gender = NpcGender.FEMALE,
                bodyStyle = NpcBodyStyle.SCHOLAR_COAT,
                hairStyle = NpcHairStyle.SCHOLAR_HAT,
                propKind = NpcPropKind.BOOK,
                scale = 0.94f,
                patrolWaypoints = listOf(
                    Vec3(-5.8f, 0f, -5.8f),
                    Vec3(5.8f, 0f, -5.8f),
                    Vec3(5.8f, 0f, 5.8f),
                    Vec3(-5.8f, 0f, 5.8f),
                ),
                patrolSpeed = 1.55f,
                lines = listOf(
                    DialogueLine("Lyra", "Os cristais da caverna e os pilares da cidadela ressoam na mesma frequência. Quem construiu os dois entendia o medo muito melhor do que nós."),
                ),
            ),
            SettlementNpcDef(
                id = "cty_merchant_walk",
                name = "Mercadora Inês",
                role = NpcRole.TALKER,
                startPos = Vec3(-8.5f, 0f, 10.5f),
                yawDeg = 90f,
                tunicColorHex = 0xB37632,
                hairColorHex = 0x332016,
                skinTone = NpcSkinTone.OLIVE,
                gender = NpcGender.FEMALE,
                bodyStyle = NpcBodyStyle.WOMAN_TUNIC,
                hairStyle = NpcHairStyle.LONG_WAVY,
                propKind = NpcPropKind.POUCH,
                scale = 0.95f,
                patrolWaypoints = listOf(
                    Vec3(-8.5f, 0f, 10.5f),
                    Vec3(8.5f, 0f, 10.5f),
                    Vec3(8.5f, 0f, 18.0f),
                    Vec3(-8.5f, 0f, 18.0f),
                ),
                patrolSpeed = 1.75f,
                lines = listOf(
                    DialogueLine("Inês", "Preços sobem toda vez que a serra treme. Aproveite para comprar elixires enquanto ainda existem ervas no vale."),
                ),
            ),
            SettlementNpcDef(
                id = "cty_guard_south",
                name = "Patrulheiro Mateo",
                role = NpcRole.TALKER,
                startPos = Vec3(-4.5f, 0f, 21.0f),
                yawDeg = 90f,
                tunicColorHex = 0x455C73,
                hairColorHex = 0x261F1C,
                skinTone = NpcSkinTone.BROWN,
                gender = NpcGender.MALE,
                bodyStyle = NpcBodyStyle.SCOUT_CLOAK,
                hairStyle = NpcHairStyle.SHORT_CROP,
                beardKind = NpcBeardKind.SHORT,
                propKind = NpcPropKind.LANTERN,
                scale = 1.0f,
                patrolWaypoints = listOf(
                    Vec3(-4.5f, 0f, 21.0f),
                    Vec3(4.5f, 0f, 21.0f),
                ),
                patrolSpeed = 1.85f,
                lines = listOf(
                    DialogueLine("Mateo", "Estrada sul aberta até Cinzabruna. Só tome cuidado perto da ponte de pedra depois do anoitecer."),
                ),
            ),
        ),
    )

    fun layoutFor(zone: WorldZone): SettlementLayout? = when (zone) {
        WorldZone.VILLAGE -> villageLayout
        WorldZone.MOUNTAIN_CITY -> cityLayout
        else -> null
    }
}
