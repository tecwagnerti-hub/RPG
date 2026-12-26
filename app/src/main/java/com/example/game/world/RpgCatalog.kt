package com.example.game.world

import kotlin.math.floor
import kotlin.math.min

enum class SkillResource {
    SP,
    MP,
}

enum class WeaponKind(val displayName: String) {
    GREATSWORD("Espada Longa"),
}

enum class ElementType(val displayName: String, val colorHex: Long) {
    WATER("Água", 0xFF4CC9F0),
    FIRE("Fogo", 0xFFFF6B35),
    EARTH("Terra", 0xFFB08968),
    WIND("Vento", 0xFF72EFDD),
}

data class SkillDef(
    val id: String,
    val resource: SkillResource,
    val grade: Int, // SP -> 1 (single grid of 7); MP -> 1, 2, or 3
    val name: String,
    val cost: Int,
    val powerMult: Float,
    val baseCastSpeed: Float,
    val elements: List<ElementType> = emptyList(),
    val requiredWeapon: WeaponKind? = null,
    val comboLabel: String? = null, // e.g., "Lama", "Raio", "Neve", "Vulcão"
    val unlockLevel: Int = 1,       // Used for SP weapon skills (secret until unlocked!)
    val unlockElementThreshold: Float = 0f, // Per-element stars needed to awaken MP 2 / MP 3
    val waitDelay: Float = 0f,      // SP only: reduces enemy WAIT bar
    val actDelay: Float = 0f,       // SP only: reduces enemy ACT bar
    val canCancel: Boolean = false, // SP only: can CANCEL! enemy charging ACT
    val healHp: Int = 0,
    val grantsGuard: Boolean = false,
    val hitCount: Int = 1,
    val summary: String,
    val usableInMenu: Boolean = false,
    val buffType: BuffType? = null,
)

enum class BuffType(val shortLabel: String, val displayName: String, val element: ElementType) {
    ATK_UP("ATQ+", "Fúria Ígnea", ElementType.FIRE),
    DEF_UP("DEF+", "Couraça de Terra", ElementType.EARTH),
    SPD_UP("VEL+", "Passo de Vento", ElementType.WIND),
    HEAL("CURA", "Fonte Cristalina", ElementType.WATER),
}

enum class EquipSlot(val displayName: String) {
    ARMOR("Armadura"),
    WEAPON("Arma"),
    NECKLACE("Colar"),
    BRACELET("Pulseira"),
}

data class EquipItem(
    val id: String,
    val slot: EquipSlot,
    val name: String,
    val bonusAtk: Int = 0,
    val bonusDef: Int = 0,
    val bonusMaxHp: Int = 0,
    val bonusMaxSp: Int = 0,
    val bonusMaxMp: Int = 0,
    val description: String = "",
    val price: Int = 0,
) {
    val sellPrice: Int
        get() = (price * 0.5f).toInt().coerceAtLeast(15)
}

data class DropItemMeta(
    val id: String,
    val name: String,
    val description: String,
    val isKeyItem: Boolean = false,
)

object RpgCatalog {
    const val MAX_HERO_LEVEL = 99
    const val MAX_STARS = 5
    const val CONSUMABLE_ELIXIR_ID = "elixir_floresta"
    const val CONSUMABLE_ETHER_ID = "eter_mana"

    /**
     * Overflow-safe XP curve from Lv. 1 up to Lv. 99.
     * Returns 0 once the hero reaches MAX_HERO_LEVEL (99).
     */
    fun xpToNextLevel(level: Int): Int {
        if (level >= MAX_HERO_LEVEL) return 0
        val lv = level.coerceAtLeast(1)
        return (60 + (lv - 1) * 28 + (lv - 1) * (lv - 1) * 1.15f).toInt().coerceAtLeast(60)
    }

    const val DROP_ICE_GLAND_ID = "glandula_gelo"
    const val DROP_DOOR_KEY_ID = "chave_antiga"
    const val DROP_SHADOW_FANG_ID = "presa_sombria"
    const val DROP_GLACIAL_CLAW_ID = "garra_glacial"
    const val DROP_SPECTRAL_SHARD_ID = "fragmento_espectral"
    const val DROP_ASH_PLATE_ID = "casco_cinza"
    const val DROP_DRYAD_HEART_ID = "coracao_driade"

    /**
     * Single grid of 7 SP Weapon Skills.
     * Unlocked progressively as the Berserker levels up — locked slots reveal NO hint of what they are!
     * Later SP skills fuse the Greatsword with Elements for dramatic hybrid strikes.
     * ALL SP skills push back enemy WAIT / ACT bars (and heavy ones trigger CANCEL!).
     */
    val spSkills: List<SkillDef> = listOf(
        SkillDef(
            id = "sp_1",
            resource = SkillResource.SP,
            grade = 1,
            name = "Corte Duplo",
            cost = 8,
            powerMult = 1.18f,
            baseCastSpeed = 28f,
            requiredWeapon = WeaponKind.GREATSWORD,
            unlockLevel = 1,
            waitDelay = 10f,
            actDelay = 14f,
            canCancel = false,
            hitCount = 2,
            summary = "Dois cortes rápidos que empurram o inimigo na barra WAIT e ACT.",
        ),
        SkillDef(
            id = "sp_2",
            resource = SkillResource.SP,
            grade = 1,
            name = "Quebra-Elmo",
            cost = 12,
            powerMult = 1.42f,
            baseCastSpeed = 22f,
            requiredWeapon = WeaponKind.GREATSWORD,
            unlockLevel = 1,
            waitDelay = 18f,
            actDelay = 28f,
            canCancel = true,
            hitCount = 1,
            summary = "Impacto descendente pesado que reduz WAIT/ACT e causa CANCEL!.",
        ),
        SkillDef(
            id = "sp_3",
            resource = SkillResource.SP,
            grade = 1,
            name = "Lâmina Negra",
            cost = 18,
            powerMult = 2.05f,
            baseCastSpeed = 19f,
            requiredWeapon = WeaponKind.GREATSWORD,
            unlockLevel = 2,
            waitDelay = 24f,
            actDelay = 36f,
            canCancel = true,
            hitCount = 4,
            summary = "Divide-se em 3 clones que atacam em sequência, seguidos por uma espada gigante dos céus.",
        ),
        SkillDef(
            id = "sp_4",
            resource = SkillResource.SP,
            grade = 1,
            name = "Fúria Relâmpago",
            cost = 15,
            powerMult = 0f,
            baseCastSpeed = 30f,
            requiredWeapon = WeaponKind.GREATSWORD,
            unlockLevel = 3,
            waitDelay = 0f,
            actDelay = 0f,
            canCancel = false,
            hitCount = 1,
            buffType = BuffType.ATK_UP,
            summary = "Ativa super velocidade (VEL+) e ataque feroz (ATQ+) por 4 turnos.",
        ),
        SkillDef(
            id = "sp_5",
            resource = SkillResource.SP,
            grade = 1,
            name = "Fenda Ígnea",
            cost = 22,
            powerMult = 2.48f,
            baseCastSpeed = 18f,
            elements = listOf(ElementType.FIRE),
            requiredWeapon = WeaponKind.GREATSWORD,
            comboLabel = "Espada + Fogo",
            unlockLevel = 4,
            waitDelay = 30f,
            actDelay = 40f,
            canCancel = true,
            hitCount = 6,
            summary = "Deslize sombrio com 5 golpes rápidos, lançamento e enterrada flamejante com a espada.",
        ),
        SkillDef(
            id = "sp_6",
            resource = SkillResource.SP,
            grade = 1,
            name = "Círculo Glacial",
            cost = 26,
            powerMult = 2.75f,
            baseCastSpeed = 17f,
            elements = listOf(ElementType.WATER, ElementType.WIND),
            requiredWeapon = WeaponKind.GREATSWORD,
            comboLabel = "Área Glacial",
            unlockLevel = 5,
            waitDelay = 32f,
            actDelay = 42f,
            canCancel = true,
            hitCount = 1,
            summary = "Salto mortal lento cravando a espada: círculo gigante estilhaça toda a arena em área.",
        ),
        SkillDef(
            id = "sp_7",
            resource = SkillResource.SP,
            grade = 1,
            name = "Execução Vulcânica",
            cost = 32,
            powerMult = 3.45f,
            baseCastSpeed = 16f,
            elements = listOf(ElementType.FIRE, ElementType.EARTH),
            requiredWeapon = WeaponKind.GREATSWORD,
            comboLabel = "Suprema AoE",
            unlockLevel = 6,
            waitDelay = 44f,
            actDelay = 52f,
            canCancel = true,
            hitCount = 4,
            summary = "Suprema: 3 clones flamejantes, enterrada de magma e espada colossal dos céus em área.",
        ),
        SkillDef(
            id = "sp_8",
            resource = SkillResource.SP,
            grade = 1,
            name = "Fúria do Dragão",
            cost = 46,
            powerMult = 5.15f,
            baseCastSpeed = 14f,
            elements = listOf(ElementType.FIRE, ElementType.EARTH),
            requiredWeapon = WeaponKind.GREATSWORD,
            comboLabel = "Suprema Nv.32",
            unlockLevel = 32,
            waitDelay = 58f,
            actDelay = 68f,
            canCancel = true,
            hitCount = 5,
            summary = "Técnica Secreta Suprema: reúne energia, salta e crava a espada no chão, abrindo rachaduras luminosas e pilares de fogo e energia celeste por toda a arena.",
        ),
    )

    /**
     * MP Grade 1: 4 pure elemental spells (Water, Fire, Earth, Wind).
     * MP Grade 2: Dual-element combinations (Lama, Raio, Neve, Vulcão) unlocked by mastering Grade 1 elements!
     * MP Grade 3: Overpowered 3- and 4-element spells!
     * IMPORTANT: MP skills NEVER reduce enemy WAIT or ACT bars!
     */
    val mpSkills: List<SkillDef> = listOf(
        // -------- MP 1 (Elementos Puros) --------
        SkillDef(
            id = "mp1_water",
            resource = SkillResource.MP,
            grade = 1,
            name = "Jato Abissal",
            cost = 5,
            powerMult = 2.10f,
            baseCastSpeed = 8.4f,
            elements = listOf(ElementType.WATER),
            comboLabel = "Água",
            unlockElementThreshold = 0f,
            summary = "Lança um gêiser d'água do chão e uma farpa de gelo diagonal dos céus.",
        ),
        SkillDef(
            id = "mp1_fire",
            resource = SkillResource.MP,
            grade = 1,
            name = "Bola de Fogo",
            cost = 5,
            powerMult = 2.25f,
            baseCastSpeed = 8.0f,
            elements = listOf(ElementType.FIRE),
            comboLabel = "Fogo",
            unlockElementThreshold = 0f,
            summary = "Conjura uma esfera flamejante que explode sobre o alvo em brasas.",
        ),
        SkillDef(
            id = "mp1_earth",
            resource = SkillResource.MP,
            grade = 1,
            name = "Tremor de Rocha",
            cost = 6,
            powerMult = 2.18f,
            baseCastSpeed = 7.6f,
            elements = listOf(ElementType.EARTH),
            comboLabel = "Terra",
            unlockElementThreshold = 0f,
            summary = "Abalo sísmico seguido de estacas e pedregulhos lançados sobre o alvo.",
        ),
        SkillDef(
            id = "mp1_wind",
            resource = SkillResource.MP,
            grade = 1,
            name = "Redemoinho Cortante",
            cost = 5,
            powerMult = 1.95f,
            baseCastSpeed = 9.4f,
            elements = listOf(ElementType.WIND),
            comboLabel = "Vento",
            unlockElementThreshold = 0f,
            healHp = 32,
            usableInMenu = true,
            summary = "Vento com folhas ergue o inimigo no ar e causa dano na queda (+32 PV).",
        ),

        // -------- MP 1 (Buffs Elementais) --------
        SkillDef(
            id = "mp_buff_earth",
            resource = SkillResource.MP,
            grade = 1,
            name = "Couraça de Terra",
            cost = 6,
            powerMult = 0f,
            baseCastSpeed = 12.5f,
            elements = listOf(ElementType.EARTH),
            comboLabel = "Buff DEF+",
            unlockElementThreshold = 0f,
            buffType = BuffType.DEF_UP,
            summary = "Terra: ergue placas minerais reduzindo em 35% o dano recebido por 3 turnos.",
        ),
        SkillDef(
            id = "mp_buff_wind",
            resource = SkillResource.MP,
            grade = 1,
            name = "Passo de Vento",
            cost = 6,
            powerMult = 0f,
            baseCastSpeed = 13.0f,
            elements = listOf(ElementType.WIND),
            comboLabel = "Buff VEL+",
            unlockElementThreshold = 0f,
            buffType = BuffType.SPD_UP,
            summary = "Vento: envolve o corpo em rajadas aumentando a velocidade na barra IP por 3 turnos.",
        ),
        SkillDef(
            id = "mp_buff_water",
            resource = SkillResource.MP,
            grade = 1,
            name = "Fonte Cristalina",
            cost = 7,
            powerMult = 0f,
            baseCastSpeed = 12.0f,
            elements = listOf(ElementType.WATER),
            comboLabel = "Cura PV",
            unlockElementThreshold = 0f,
            healHp = 58,
            usableInMenu = true,
            buffType = BuffType.HEAL,
            summary = "Água: invoca ondas purificadoras que restauram +58 PV imediatamente.",
        ),
        SkillDef(
            id = "mp_buff_fire",
            resource = SkillResource.MP,
            grade = 1,
            name = "Fúria Ígnea",
            cost = 7,
            powerMult = 0f,
            baseCastSpeed = 12.0f,
            elements = listOf(ElementType.FIRE),
            comboLabel = "Buff ATQ+",
            unlockElementThreshold = 0f,
            buffType = BuffType.ATK_UP,
            summary = "Fogo: inflama o espírito elevando em 35% o ataque físico e mágico por 3 turnos.",
        ),

        // -------- MP 2 (Fogo & Vento Avançados + Combinações de 2 Elementos) --------
        SkillDef(
            id = "mp2_dragon",
            resource = SkillResource.MP,
            grade = 2,
            name = "Dragão de Fogo",
            cost = 12,
            powerMult = 3.55f,
            baseCastSpeed = 6.4f,
            elements = listOf(ElementType.FIRE),
            comboLabel = "Dragão",
            unlockElementThreshold = 0.55f,
            summary = "Conjura um dragão flamejante dos céus que mergulha no alvo selecionado.",
        ),
        SkillDef(
            id = "mp2_cyclone",
            resource = SkillResource.MP,
            grade = 2,
            name = "Ciclone Devastador",
            cost = 12,
            powerMult = 3.15f,
            baseCastSpeed = 6.4f,
            elements = listOf(ElementType.WIND),
            comboLabel = "Ciclone",
            unlockElementThreshold = 0.55f,
            summary = "Invoca um ciclone colossal repleto de folhas que varre todos os inimigos.",
        ),
        SkillDef(
            id = "mp2_mud",
            resource = SkillResource.MP,
            grade = 2,
            name = "Pântano de Lama",
            cost = 11,
            powerMult = 3.20f,
            baseCastSpeed = 6.2f,
            elements = listOf(ElementType.WATER, ElementType.EARTH),
            comboLabel = "Lama",
            unlockElementThreshold = 0.55f,
            summary = "Água + Terra: tremor com gêiseres de lama fervente em todos os inimigos.",
        ),
        SkillDef(
            id = "mp2_lightning",
            resource = SkillResource.MP,
            grade = 2,
            name = "Fulgor de Raio",
            cost = 12,
            powerMult = 3.45f,
            baseCastSpeed = 7.2f,
            elements = listOf(ElementType.FIRE, ElementType.WIND),
            comboLabel = "Raio",
            unlockElementThreshold = 0.55f,
            summary = "Escurece o céu e despenca um raio brutal diretamente sobre o alvo.",
        ),
        SkillDef(
            id = "mp2_snow",
            resource = SkillResource.MP,
            grade = 2,
            name = "Nevasca Sombria",
            cost = 11,
            powerMult = 3.05f,
            baseCastSpeed = 6.6f,
            elements = listOf(ElementType.WATER, ElementType.WIND),
            comboLabel = "Nevasca",
            unlockElementThreshold = 0.55f,
            healHp = 40,
            usableInMenu = true,
            summary = "Forte nevasca diagonal de cristais de gelo atingindo todos (+40 PV).",
        ),
        SkillDef(
            id = "mp2_volcano",
            resource = SkillResource.MP,
            grade = 2,
            name = "Fúria de Vulcão",
            cost = 13,
            powerMult = 3.65f,
            baseCastSpeed = 5.8f,
            elements = listOf(ElementType.FIRE, ElementType.EARTH),
            comboLabel = "Vulcão",
            unlockElementThreshold = 0.55f,
            summary = "Conjura um enorme vulcão em erupção atingindo toda a arena com magma.",
        ),

        // -------- MP 3 (Combinações Supremas de 3 e 4 Elementos) --------
        SkillDef(
            id = "mp3_storm",
            resource = SkillResource.MP,
            grade = 3,
            name = "Tempestade Astral",
            cost = 20,
            powerMult = 4.85f,
            baseCastSpeed = 5.4f,
            elements = listOf(ElementType.WATER, ElementType.FIRE, ElementType.WIND),
            comboLabel = "Raios em Área",
            unlockElementThreshold = 1.6f,
            healHp = 55,
            usableInMenu = true,
            summary = "Céu negro com múltiplos raios e nevasca atingindo TODOS os inimigos (+55 PV).",
        ),
        SkillDef(
            id = "mp3_magma",
            resource = SkillResource.MP,
            grade = 3,
            name = "Meteoro do Juízo",
            cost = 22,
            powerMult = 5.35f,
            baseCastSpeed = 4.8f,
            elements = listOf(ElementType.FIRE, ElementType.EARTH, ElementType.WIND),
            comboLabel = "Meteoro",
            unlockElementThreshold = 1.6f,
            summary = "Cena cinematográfica: enorme meteoro desce dos céus e devasta TODOS os inimigos.",
        ),
        SkillDef(
            id = "mp3_primordial",
            resource = SkillResource.MP,
            grade = 3,
            name = "Cataclismo Primordial",
            cost = 28,
            powerMult = 6.20f,
            baseCastSpeed = 4.4f,
            elements = listOf(ElementType.WATER, ElementType.FIRE, ElementType.EARTH, ElementType.WIND),
            comboLabel = "4 Elementos",
            unlockElementThreshold = 2.4f,
            healHp = 80,
            grantsGuard = true,
            usableInMenu = true,
            summary = "Água + Fogo + Terra + Vento: convergência absoluta dos quatro elementos.",
        ),
    )

    val linaSkills: List<SkillDef> = listOf(
        SkillDef(
            id = "lina_1",
            resource = SkillResource.SP,
            grade = 1,
            name = "Bumerangue Áureo",
            cost = 12,
            powerMult = 2.05f,
            baseCastSpeed = 26f,
            elements = listOf(ElementType.WIND),
            unlockLevel = 1,
            waitDelay = 18f,
            actDelay = 20f,
            canCancel = false,
            hitCount = 3,
            summary = "Lança a Tesoura Gigante girando como bumerangue contra 1 inimigo alvo.",
        ),
        SkillDef(
            id = "lina_2",
            resource = SkillResource.SP,
            grade = 1,
            name = "Corte Capoeira",
            cost = 22,
            powerMult = 3.35f,
            baseCastSpeed = 20f,
            elements = listOf(ElementType.WIND),
            comboLabel = "Especial Lina",
            unlockLevel = 1,
            waitDelay = 34f,
            actDelay = 44f,
            canCancel = true,
            hitCount = 4,
            summary = "Divide a tesoura em 2 para dois golpes, desfere uma bênção de capoeira, empala com a tesoura semiaberta e salta para trás!",
        ),
        SkillDef(
            id = "lina_3",
            resource = SkillResource.SP,
            grade = 1,
            name = "Grito Rubro",
            cost = 16,
            powerMult = 0f,
            baseCastSpeed = 28f,
            unlockLevel = 1,
            buffType = BuffType.ATK_UP,
            summary = "Aumenta o ataque (+35% ATQ) de todos os aliados por 3 turnos.",
        ),
        SkillDef(
            id = "lina_4",
            resource = SkillResource.SP,
            grade = 1,
            name = "Sopro Vital",
            cost = 20,
            powerMult = 0f,
            baseCastSpeed = 26f,
            elements = listOf(ElementType.WATER, ElementType.WIND),
            unlockLevel = 1,
            usableInMenu = true,
            buffType = BuffType.HEAL,
            summary = "Restaura 20% da vida máxima de todos os aliados.",
        ),
        SkillDef(
            id = "lina_5",
            resource = SkillResource.SP,
            grade = 1,
            name = "Lâmina Maremoto",
            cost = 28,
            powerMult = 3.10f,
            baseCastSpeed = 21f,
            elements = listOf(ElementType.WATER, ElementType.WIND),
            comboLabel = "Área Água",
            unlockLevel = 8,
            waitDelay = 28f,
            actDelay = 36f,
            canCancel = true,
            hitCount = 3,
            summary = "Canaliza energia na tesoura orbitando e dispara ondas crescentes dourado-azuladas contra todos os inimigos.",
        ),
        SkillDef(
            id = "lina_6",
            resource = SkillResource.SP,
            grade = 1,
            name = "Vendaval Gêmeo",
            cost = 34,
            powerMult = 3.95f,
            baseCastSpeed = 22f,
            elements = listOf(ElementType.WIND),
            comboLabel = "6 Golpes",
            unlockLevel = 14,
            waitDelay = 38f,
            actDelay = 46f,
            canCancel = true,
            hitCount = 6,
            summary = "Divide a tesoura com 3 clones fantasma em um ciclone de 6 golpes velozes sobre o alvo.",
        ),
        SkillDef(
            id = "lina_7",
            resource = SkillResource.SP,
            grade = 1,
            name = "Juízo das Tesouras",
            cost = 46,
            powerMult = 5.05f,
            baseCastSpeed = 15f,
            elements = listOf(ElementType.WATER, ElementType.WIND),
            comboLabel = "Suprema Nv.24",
            unlockLevel = 24,
            waitDelay = 52f,
            actDelay = 62f,
            canCancel = true,
            hitCount = 5,
            summary = "Técnica Suprema: canaliza energia na tesoura flutuante, parte o solo em fendas luminosas e executa todos os inimigos com um corte colossal em X.",
        ),
    )

    /**
     * Rafah's signature SP kit:
     * Brute force + Fire/Wind elemental affinity, mixing colossal emerald axe Esmeralda slams
     * with unarmed sprinter-crouch crimson claw flurries!
     */
    val rafahSkills: List<SkillDef> = listOf(
        SkillDef(
            id = "rafah_1",
            resource = SkillResource.SP,
            grade = 1,
            name = "Fenda Esmeralda",
            cost = 14,
            powerMult = 2.65f,
            baseCastSpeed = 23f,
            elements = listOf(ElementType.FIRE),
            comboLabel = "Machado",
            unlockLevel = 1,
            waitDelay = 20f,
            actDelay = 26f,
            canCancel = true,
            hitCount = 2,
            summary = "Arrasta o pesado machado Esmeralda por trás e ergue-o em um corte crescente devastador.",
        ),
        SkillDef(
            id = "rafah_2",
            resource = SkillResource.SP,
            grade = 1,
            name = "Garras Carmesim",
            cost = 20,
            powerMult = 3.40f,
            baseCastSpeed = 26f,
            elements = listOf(ElementType.WIND),
            comboLabel = "Garras",
            unlockLevel = 1,
            waitDelay = 26f,
            actDelay = 34f,
            canCancel = true,
            hitCount = 5,
            summary = "Crava o machado Esmeralda no chão, assume postura baixa de velocista com olhos vermelhos e desfere garras brutais com travadas de impacto!",
        ),
        SkillDef(
            id = "rafah_3",
            resource = SkillResource.SP,
            grade = 1,
            name = "Sentença Esmeralda",
            cost = 26,
            powerMult = 3.85f,
            baseCastSpeed = 19f,
            elements = listOf(ElementType.FIRE, ElementType.WIND),
            comboLabel = "Cancel!",
            unlockLevel = 1,
            waitDelay = 36f,
            actDelay = 48f,
            canCancel = true,
            hitCount = 3,
            summary = "Salta alto erguendo o machado Esmeralda atrás das costas e desaba com todo o peso do corpo em um impacto esmagador.",
        ),
        SkillDef(
            id = "rafah_4",
            resource = SkillResource.SP,
            grade = 1,
            name = "Rugido do Alfa",
            cost = 18,
            powerMult = 0f,
            baseCastSpeed = 28f,
            elements = listOf(ElementType.FIRE, ElementType.WIND),
            unlockLevel = 1,
            buffType = BuffType.ATK_UP,
            summary = "Uivo ancestral que eleva ATQ (+35%) e velocidade de todos os aliados.",
        ),
        SkillDef(
            id = "rafah_5",
            resource = SkillResource.SP,
            grade = 1,
            name = "Frenesi Lupino",
            cost = 34,
            powerMult = 4.30f,
            baseCastSpeed = 25f,
            elements = listOf(ElementType.FIRE, ElementType.WIND),
            comboLabel = "6 Garras",
            unlockLevel = 10,
            waitDelay = 34f,
            actDelay = 42f,
            canCancel = true,
            hitCount = 6,
            summary = "Deixa o machado fincado, olhos em brasa vermelha e rasga os inimigos com passos felinos e 6 garras carmesim em área.",
        ),
        SkillDef(
            id = "rafah_6",
            resource = SkillResource.SP,
            grade = 1,
            name = "Juízo da Esmeralda",
            cost = 46,
            powerMult = 5.45f,
            baseCastSpeed = 15f,
            elements = listOf(ElementType.FIRE, ElementType.WIND),
            comboLabel = "Suprema Nv.24",
            unlockLevel = 24,
            waitDelay = 56f,
            actDelay = 66f,
            canCancel = true,
            hitCount = 5,
            summary = "Técnica Suprema: firma a base, ergue lentamente o colossal machado Esmeralda acima da cabeça e esmaga o solo erguendo um pilar verde devastador.",
        ),
    )

    val allSkills: List<SkillDef> = spSkills + mpSkills + linaSkills + rafahSkills

    fun skillById(id: String): SkillDef? = allSkills.firstOrNull { it.id == id }

    val equipment: List<EquipItem> = listOf(
        // Armaduras
        EquipItem(
            id = "arm_leather",
            slot = EquipSlot.ARMOR,
            name = "Gibão de Couro Gasto",
            bonusDef = 6,
            bonusMaxHp = 10,
            description = "Leve e flexível para correr pelos corredores da floresta.",
            price = 60,
        ),
        EquipItem(
            id = "arm_chain",
            slot = EquipSlot.ARMOR,
            name = "Cota de Malha Negra",
            bonusDef = 10,
            bonusMaxHp = 22,
            description = "Anéis escuros que reduzem fortemente o impacto inimigo.",
            price = 140,
        ),
        EquipItem(
            id = "arm_cavern_scale",
            slot = EquipSlot.ARMOR,
            name = "Couraça Escama-de-Rocha",
            bonusDef = 16,
            bonusMaxHp = 38,
            bonusMaxSp = 10,
            description = "Forjada com placas minerais colhidas nas fendas da Caverna Úmida.",
            price = 260,
        ),
        EquipItem(
            id = "arm_iron_brigandine",
            slot = EquipSlot.ARMOR,
            name = "Brigantina de Cinzabruna",
            bonusDef = 22,
            bonusMaxHp = 58,
            bonusAtk = 4,
            description = "Armadura rebitada pelos ferreiros do vale. Equilibra peso e firmeza.",
            price = 380,
        ),
        EquipItem(
            id = "arm_citadel_plate",
            slot = EquipSlot.ARMOR,
            name = "Placa da Alta Pedra",
            bonusDef = 32,
            bonusMaxHp = 95,
            bonusMaxSp = 15,
            description = "Aço temperado nos ventos gelados da cidadela. Defende contra monstros das montanhas.",
            price = 620,
        ),
        // Armas
        EquipItem(
            id = "wpn_berserker",
            slot = EquipSlot.WEAPON,
            name = "Espada Longa do Berserker",
            bonusAtk = 12,
            description = "Lâmina pesada forjada para cortes largos e brutais.",
            price = 90,
        ),
        EquipItem(
            id = "wpn_rustic",
            slot = EquipSlot.WEAPON,
            name = "Montante Rústico",
            bonusAtk = 8,
            bonusDef = 3,
            description = "Guarda mais larga que equilibra ataque e proteção.",
            price = 75,
        ),
        EquipItem(
            id = "wpn_dryad_bane",
            slot = EquipSlot.WEAPON,
            name = "Lâmina das Raízes Mortas",
            bonusAtk = 24,
            bonusDef = 6,
            bonusMaxMp = 12,
            description = "Relíquia sombria encontrada no baú da gruta. Cede poder letal contra criaturas ancestrais.",
            price = 300,
        ),
        EquipItem(
            id = "wpn_slate_blade",
            slot = EquipSlot.WEAPON,
            name = "Lâmina de Ardósia Afiada",
            bonusAtk = 29,
            bonusDef = 7,
            bonusMaxSp = 10,
            description = "Forja escura de gume frio. Encontrada nas câmaras seladas de ametista.",
            price = 360,
        ),
        EquipItem(
            id = "wpn_cavern_abyss",
            slot = EquipSlot.WEAPON,
            name = "Lâmina do Abismo Úmido",
            bonusAtk = 36,
            bonusDef = 10,
            bonusMaxMp = 20,
            bonusMaxSp = 15,
            description = "Espada cristalizada forjada nas profundezas da Caverna Úmida.",
            price = 520,
        ),
        EquipItem(
            id = "wpn_silver_claymore",
            slot = EquipSlot.WEAPON,
            name = "Claymore de Prata Fria",
            bonusAtk = 42,
            bonusDef = 8,
            bonusMaxMp = 15,
            description = "Aço prateado vendido em Cinzabruna para caçadores que ousam subir a serra.",
            price = 490,
        ),
        EquipItem(
            id = "wpn_mountain_warden",
            slot = EquipSlot.WEAPON,
            name = "Guardiã de Alta Pedra",
            bonusAtk = 54,
            bonusDef = 14,
            bonusMaxHp = 30,
            bonusMaxMp = 24,
            description = "Montante cerimonial da cidadela, feita para romper escamas de criaturas ancestrais.",
            price = 780,
        ),
        // Colares
        EquipItem(
            id = "nck_bone",
            slot = EquipSlot.NECKLACE,
            name = "Amuleto de Osso",
            bonusAtk = 2,
            bonusMaxMp = 15,
            description = "Talismã antigo que expande a reserva de MP.",
            price = 70,
        ),
        EquipItem(
            id = "nck_mist",
            slot = EquipSlot.NECKLACE,
            name = "Pingente da Névoa",
            bonusDef = 3,
            bonusMaxSp = 20,
            description = "Mantém o fôlego estável e amplia o SP máximo.",
            price = 110,
        ),
        EquipItem(
            id = "nck_amber_ward",
            slot = EquipSlot.NECKLACE,
            name = "Medalhão de Âmbar Antigo",
            bonusAtk = 6,
            bonusDef = 5,
            bonusMaxMp = 26,
            description = "Resina fossilizada que pulsa calor suave contra o frio das cavernas.",
            price = 250,
        ),
        EquipItem(
            id = "nck_storm_locket",
            slot = EquipSlot.NECKLACE,
            name = "Relicário da Tempestade",
            bonusAtk = 10,
            bonusDef = 8,
            bonusMaxMp = 40,
            bonusMaxSp = 20,
            description = "Amuleto arcano das montanhas. Afinado com o vento cortante das alturas.",
            price = 460,
        ),
        // Pulseiras
        EquipItem(
            id = "brc_iron",
            slot = EquipSlot.BRACELET,
            name = "Bracelete de Ferro",
            bonusDef = 3,
            bonusMaxHp = 10,
            description = "Protege o punho da espada contra choques fortes.",
            price = 65,
        ),
        EquipItem(
            id = "brc_ember",
            slot = EquipSlot.BRACELET,
            name = "Pulseira de Brasa",
            bonusAtk = 4,
            bonusMaxMp = 10,
            description = "Emite calor sutil que fortalece os golpes e o MP.",
            price = 95,
        ),
        EquipItem(
            id = "brc_hunter_guard",
            slot = EquipSlot.BRACELET,
            name = "Braçadeira do Batedor",
            bonusAtk = 7,
            bonusDef = 6,
            bonusMaxHp = 28,
            description = "Usada pelos sentinelas do desfiladeiro para aparar garras rápidas.",
            price = 240,
        ),
        EquipItem(
            id = "brc_citadel_signet",
            slot = EquipSlot.BRACELET,
            name = "Sinete de Alta Pedra",
            bonusAtk = 11,
            bonusDef = 10,
            bonusMaxHp = 45,
            bonusMaxSp = 15,
            description = "Símbolo da guarda real das montanhas. Aumenta a força e o vigor em combate.",
            price = 440,
        ),
    )

    const val CHEST_WEAPON_ID = "wpn_dryad_bane"
    const val CAVERN_CHEST_WEAPON_ID = "wpn_cavern_abyss"
    const val ELIXIR_PRICE = 35
    const val ETHER_PRICE = 45

    private val nonStarterEquipmentIds = setOf(
        CHEST_WEAPON_ID,
        CAVERN_CHEST_WEAPON_ID,
        "arm_cavern_scale",
        "arm_iron_brigandine",
        "arm_citadel_plate",
        "wpn_slate_blade",
        "wpn_silver_claymore",
        "wpn_mountain_warden",
        "nck_amber_ward",
        "nck_storm_locket",
        "brc_hunter_guard",
        "brc_citadel_signet",
    )

    val starterOwnedEquipmentIds: Set<String> = equipment
        .map { it.id }
        .filterNot { it in nonStarterEquipmentIds }
        .toSet()

    fun dropSellPrice(dropId: String): Int = when (dropId) {
        DROP_ICE_GLAND_ID -> 80
        else -> 28
    }

    val dropsMeta: Map<String, DropItemMeta> = mapOf(
        DROP_ICE_GLAND_ID to DropItemMeta(
            id = DROP_ICE_GLAND_ID,
            name = "Glândula de Gelo",
            description = "Glândula congelada de um lobo da névoa (Lobo-Espectral). Entregue ao velho na porta de pedra.",
            isKeyItem = true,
        ),
        DROP_DOOR_KEY_ID to DropItemMeta(
            id = DROP_DOOR_KEY_ID,
            name = "Chave Antiga",
            description = "Entregue pelo velho misterioso. Abre a porta de pedra ao norte.",
            isKeyItem = true,
        ),
        DROP_SHADOW_FANG_ID to DropItemMeta(
            id = DROP_SHADOW_FANG_ID,
            name = "Presa Sombria",
            description = "Dente afiado coletado de criaturas da floresta.",
        ),
        DROP_GLACIAL_CLAW_ID to DropItemMeta(
            id = DROP_GLACIAL_CLAW_ID,
            name = "Garra Glacial",
            description = "Garra gelada deixada por um Lobo-Espectral.",
        ),
        DROP_SPECTRAL_SHARD_ID to DropItemMeta(
            id = DROP_SPECTRAL_SHARD_ID,
            name = "Fragmento Espectral",
            description = "Lasca fria que emana energia da névoa.",
        ),
        DROP_ASH_PLATE_ID to DropItemMeta(
            id = DROP_ASH_PLATE_ID,
            name = "Casco de Cinza",
            description = "Placa espessa caída de um Brutamontes.",
        ),
        DROP_DRYAD_HEART_ID to DropItemMeta(
            id = DROP_DRYAD_HEART_ID,
            name = "Coração da Dríade",
            description = "Núcleo pulsante tomado da guardiã ancestral da gruta.",
            isKeyItem = true,
        ),
    )

    fun equipById(id: String?): EquipItem? = if (id == null) null else equipment.firstOrNull { it.id == id }
    fun equipForSlot(slot: EquipSlot): List<EquipItem> = equipment.filter { it.slot == slot }

    /**
     * Exact elemental star progress (0f..5f) for a skill:
     * - SP skills track their own dedicated weapon mastery in `spProgress[id]`.
     * - MP skills compute progress from the AVERAGE of their required elements in `mpElementMastery[id][el]`
     *   (so a Fire+Earth skill cannot reach 5★ without leveling BOTH Fire and Earth!).
     */
    fun computeSkillStarProgress(
        skill: SkillDef,
        spProgress: Map<String, Float>,
        elementMastery: Map<ElementType, Float>,
        mpDirectProgress: Map<String, Float>,
    ): Float {
        return if (skill.resource == SkillResource.SP) {
            (spProgress[skill.id] ?: 0f).coerceIn(0f, MAX_STARS.toFloat())
        } else {
            if (skill.elements.isEmpty()) return 0f
            val avgElem = skill.elements.map { el ->
                (elementMastery[el] ?: 0f).coerceIn(0f, MAX_STARS.toFloat())
            }.average().toFloat()
            val directBonus = (mpDirectProgress[skill.id] ?: 0f).coerceIn(0f, 1.5f)
            // Keep ceiling tied to elements so you truly need ALL required elements trained to hit 5★!
            val minElem = skill.elements.minOf { el -> (elementMastery[el] ?: 0f).coerceIn(0f, MAX_STARS.toFloat()) }
            val elemCap = (minElem + 1.25f).coerceAtMost(MAX_STARS.toFloat())
            min(avgElem + directBonus * 0.25f, elemCap).coerceIn(0f, MAX_STARS.toFloat())
        }
    }

    fun computeFullStars(progress: Float): Int = floor(progress + 1e-4f).toInt().coerceIn(0, MAX_STARS)

    /**
     * Power multiplier scales meaningfully with earned stars (up to +45% at 5★!).
     */
    fun starPowerMultiplier(stars: Int): Float = 1f + stars * 0.09f

    /**
     * ACT bar cast speed multiplier scaled by earned stars (0..5):
     * - Fewer stars = noticeably slower charge.
     * - 3★ = brisk & responsive charge (~0.9s–1.35s).
     * - 5★ = very fast (~0.55s–0.85s), NEVER instantaneous.
     */
    fun starCastSpeedMultiplier(
        stars: Int,
        resource: SkillResource = SkillResource.MP,
    ): Float = when (stars.coerceIn(0, MAX_STARS)) {
        0 -> if (resource == SkillResource.SP) 0.78f else 0.70f
        1 -> if (resource == SkillResource.SP) 1.02f else 0.94f
        2 -> if (resource == SkillResource.SP) 1.32f else 1.24f
        3 -> if (resource == SkillResource.SP) 1.68f else 1.60f
        4 -> if (resource == SkillResource.SP) 2.15f else 2.05f
        else -> if (resource == SkillResource.SP) 2.70f else 2.55f
    }

    /**
     * Effective ACT-zone speed (units/sec across the 25-unit COM→ACT segment):
     * - Both SP and MP scale smoothly with stars and stay clearly readable on the IP bar.
     * - Hard-capped so even 5★ skills never fire instantaneously (~0.56s–0.83s).
     */
    fun effectiveCastSpeed(skill: SkillDef, stars: Int): Float {
        val clamped = stars.coerceIn(0, MAX_STARS)
        val raw = skill.baseCastSpeed * starCastSpeedMultiplier(clamped, skill.resource)
        val maxCap = if (skill.resource == SkillResource.SP) {
            when (skill.grade) {
                1 -> 44f
                2 -> 40f
                else -> 36f
            }
        } else {
            when (skill.grade) {
                1 -> 38f
                2 -> 34f
                else -> 30f
            }
        }
        return raw.coerceIn(6.5f, maxCap)
    }

    fun isSkillUnlocked(skill: SkillDef, stats: PlayerStats): Boolean {
        return if (skill.resource == SkillResource.SP) {
            stats.level >= skill.unlockLevel
        } else {
            if (skill.grade == 1) true
            else skill.elements.all { (stats.elementMastery[it] ?: 0f) >= skill.unlockElementThreshold }
        }
    }

    fun isAreaSkill(skill: SkillDef): Boolean = skill.id in areaSkillIds

    fun isSelfSkill(skill: SkillDef): Boolean = skill.powerMult <= 0f

    fun unlockRequirementText(skill: SkillDef, stats: PlayerStats): String {
        return if (skill.resource == SkillResource.SP) {
            "Requer Nv. ${skill.unlockLevel} (atual: Nv. ${stats.level})"
        } else {
            val parts = skill.elements.map { el ->
                val cur = stats.elementMastery[el] ?: 0f
                val need = skill.unlockElementThreshold
                val done = cur >= need
                val curStr = String.format(java.util.Locale.US, "%.1f", cur)
                val needStr = String.format(java.util.Locale.US, "%.1f", need)
                "${el.displayName} $curStr/$needStr${if (done) " ✓" else ""}"
            }
            if (parts.isEmpty()) "Bloqueada" else "Requer: ${parts.joinToString(" • ")}"
        }
    }

    private val areaSkillIds = setOf(
        "sp_6",
        "sp_7",
        "sp_8",
        "lina_5",
        "lina_7",
        "rafah_5",
        "rafah_6",
        "mp2_cyclone",
        "mp2_mud",
        "mp2_snow",
        "mp2_volcano",
        "mp3_storm",
        "mp3_magma",
        "mp3_primordial",
    )

    /**
     * Classic 4-element cycle defining monster weaknesses:
     * Água <- Terra <- Vento <- Fogo <- Água
     */
    fun weaknessOf(element: ElementType): ElementType = when (element) {
        ElementType.FIRE -> ElementType.WATER
        ElementType.WATER -> ElementType.EARTH
        ElementType.EARTH -> ElementType.WIND
        ElementType.WIND -> ElementType.FIRE
    }

    fun monsterElementOf(archetype: com.example.game.geometry.MonsterArchetype): ElementType = when (archetype) {
        com.example.game.geometry.MonsterArchetype.SPECTRAL_WOLF -> ElementType.WATER
        com.example.game.geometry.MonsterArchetype.BRUTE -> ElementType.EARTH
        com.example.game.geometry.MonsterArchetype.STALKER -> ElementType.FIRE
        com.example.game.geometry.MonsterArchetype.WRAITH -> ElementType.WIND
        com.example.game.geometry.MonsterArchetype.CAVE_CRAWLER -> ElementType.WATER
        com.example.game.geometry.MonsterArchetype.STONE_GOLEM -> ElementType.EARTH
        com.example.game.geometry.MonsterArchetype.ABYSSAL_BAT -> ElementType.WIND
        com.example.game.geometry.MonsterArchetype.DRYAD_CORE -> ElementType.EARTH
        com.example.game.geometry.MonsterArchetype.DRYAD_LEFT_ARM -> ElementType.WIND
        com.example.game.geometry.MonsterArchetype.DRYAD_RIGHT_ARM -> ElementType.WATER
        com.example.game.geometry.MonsterArchetype.FROG_AGILE -> ElementType.WIND
        com.example.game.geometry.MonsterArchetype.FROG_MAGIC_RES -> ElementType.WATER
        com.example.game.geometry.MonsterArchetype.STRAW_DUMMY -> ElementType.EARTH
    }

    /** Exclusive training-dummy boss skill: restores 100% HP even when incapacitated. */
    val enemyFullHealSkill = SkillDef(
        id = "enemy_full_heal",
        name = "Cura Total",
        resource = SkillResource.MP,
        elements = listOf(ElementType.WATER),
        grade = 3,
        cost = 0,
        powerMult = 0f,
        baseCastSpeed = 12f,
        healHp = 99999,
        buffType = BuffType.HEAL,
        summary = "Restaura 100% do PV mesmo sob efeito de incapacidade.",
    )

    /**
     * Monster skill pool tied to its element, now including natural elemental buffs!
     * - Wolves boost speed with Wind (Passo de Vento); Spectral Wolves can also heal with Water.
     * - Brutes raise DEF with Earth; Wraiths boost ATK with Fire.
     * - Giant Dryad parts use distinct attacks & elemental buffs!
     */
    fun enemySkillPool(
        archetype: com.example.game.geometry.MonsterArchetype,
        heroLevel: Int,
    ): List<SkillDef> {
        val ids = when (archetype) {
            com.example.game.geometry.MonsterArchetype.SPECTRAL_WOLF ->
                if (heroLevel >= 3) listOf("mp1_water", "mp2_snow", "mp_buff_wind", "mp_buff_water")
                else listOf("mp1_water", "mp_buff_wind", "mp_buff_water")
            com.example.game.geometry.MonsterArchetype.BRUTE ->
                if (heroLevel >= 3) listOf("mp1_earth", "mp2_mud", "mp_buff_earth")
                else listOf("mp1_earth", "mp_buff_earth")
            com.example.game.geometry.MonsterArchetype.STALKER ->
                if (heroLevel >= 3) listOf("mp1_fire", "mp2_volcano", "mp_buff_wind")
                else listOf("mp1_fire", "mp_buff_wind")
            com.example.game.geometry.MonsterArchetype.WRAITH ->
                if (heroLevel >= 3) listOf("mp1_wind", "mp2_lightning", "mp_buff_fire")
                else listOf("mp1_wind", "mp_buff_fire")
            com.example.game.geometry.MonsterArchetype.CAVE_CRAWLER ->
                listOf("mp1_water", "mp2_snow", "mp_buff_earth")
            com.example.game.geometry.MonsterArchetype.STONE_GOLEM ->
                listOf("mp1_earth", "mp2_mud", "mp2_volcano", "mp_buff_earth")
            com.example.game.geometry.MonsterArchetype.ABYSSAL_BAT ->
                listOf("mp1_wind", "mp2_cyclone", "mp2_lightning", "mp_buff_wind")
            com.example.game.geometry.MonsterArchetype.DRYAD_CORE ->
                listOf("mp1_earth", "mp2_mud", "mp_buff_fire", "mp_buff_water")
            com.example.game.geometry.MonsterArchetype.DRYAD_LEFT_ARM ->
                listOf("mp1_wind", "mp_buff_wind", "mp2_snow")
            com.example.game.geometry.MonsterArchetype.DRYAD_RIGHT_ARM ->
                listOf("mp1_water", "mp_buff_earth", "mp2_mud")
            com.example.game.geometry.MonsterArchetype.FROG_AGILE ->
                listOf("mp1_wind", "mp_buff_wind")
            com.example.game.geometry.MonsterArchetype.FROG_MAGIC_RES ->
                listOf("mp1_water", "mp_buff_earth")
            com.example.game.geometry.MonsterArchetype.STRAW_DUMMY ->
                return listOf(enemyFullHealSkill)
        }
        return ids.mapNotNull { skillById(it) }
    }

    /**
     * Computes elemental damage modifier against a monster's innate element:
     * - Returns (multiplier, relation): relation = 1 (FRAQUEZA!), -1 (RESISTE), 0 (Neutro).
     */
    fun elementalMultiplier(
        attackElements: List<ElementType>,
        targetElement: ElementType,
    ): Pair<Float, Int> {
        if (attackElements.isEmpty()) return 1.0f to 0
        val weakness = weaknessOf(targetElement)
        if (weakness in attackElements) return 1.55f to 1
        if (targetElement in attackElements) return 0.65f to -1
        return 1.0f to 0
    }
}
