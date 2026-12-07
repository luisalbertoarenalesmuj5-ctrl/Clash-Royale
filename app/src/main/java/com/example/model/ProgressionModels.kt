package com.example.model

data class ArenaDefinition(
    val index: Int,
    val nameEs: String,
    val minTrophies: Int,
    val themeNameEs: String,
    val fieldPrimaryHex: Long,
    val fieldAlternateHex: Long,
    val riverColorHex: Long,
    val borderStoneHex: Long
)

object ArenaCatalog {
    val arenas: List<ArenaDefinition> = listOf(
        ArenaDefinition(0, "Estadio Duende", 0, "Pradera Real", 0xFF2D6A3E, 0xFF255933, 0xFF0EA5E9, 0xFF475569),
        ArenaDefinition(1, "Foso de Huesos", 300, "Desierto Antiguo", 0xFF926239, 0xFF7C512D, 0xFF0284C7, 0xFF57534E),
        ArenaDefinition(2, "Coliseo Bárbaro", 600, "Tierra Batida", 0xFF3F6212, 0xFF365314, 0xFF0369A1, 0xFF64748B),
        ArenaDefinition(3, "Fuerte de P.E.K.K.A.", 1000, "Bastión Volcánico", 0xFF334155, 0xFF1E293B, 0xFFEA580C, 0xFF0F172A),
        ArenaDefinition(4, "Valle de Hechizos", 1300, "Bosque Místico", 0xFF312E81, 0xFF1E1B4B, 0xFF8B5CF6, 0xFF4338CA),
        ArenaDefinition(5, "Taller del Constructor", 1600, "Madera y Hierro", 0xFF4B5563, 0xFF374151, 0xFF0EA5E9, 0xFF78350F),
        ArenaDefinition(6, "Arena Real", 2000, "Jardines Imperiales", 0xFF15803D, 0xFF166534, 0xFF38BDF8, 0xFFB45309),
        ArenaDefinition(7, "Pico Helado", 2400, "Glaciar Nórdico", 0xFF1E3A8A, 0xFF172554, 0xFF67E8F9, 0xFF94A3B8),
        ArenaDefinition(8, "Arena Legendaria", 3000, "Cámara Dorada", 0xFF14532D, 0xFF0F3D21, 0xFF06B6D4, 0xFFD97706)
    )

    fun arenaForTrophies(trophies: Int): ArenaDefinition {
        return arenas.lastOrNull { trophies >= it.minTrophies } ?: arenas.first()
    }
}

enum class ChestRarity(
    val titleEs: String,
    val unlockSeconds: Int,
    val gemCost: Int,
    val goldMin: Int,
    val goldMax: Int,
    val cardTotal: Int,
    val colorHex: Long
) {
    SILVER("Cofre de Plata", 30, 15, 90, 140, 8, 0xFF94A3B8),
    GOLDEN("Cofre de Oro", 90, 40, 250, 380, 18, 0xFFF59E0B),
    MAGICAL("Cofre Mágico", 180, 110, 650, 950, 36, 0xFFA855F7),
    ROYAL("Cofre Real", 300, 220, 1400, 2000, 64, 0xFF38BDF8)
}

data class ShopOffer(
    val id: String,
    val titleEs: String,
    val subtitleEs: String,
    val cardId: String? = null,
    val cardQuantity: Int = 0,
    val chestRarity: ChestRarity? = null,
    val goldReward: Int = 0,
    val gemCost: Int = 0,
    val goldCost: Int = 0,
    val badgeEs: String = ""
)

object ShopCatalog {
    fun dailyOffers(): List<ShopOffer> = listOf(
        ShopOffer(
            id = "offer_knight_pack",
            titleEs = "Lote Caballero x15",
            subtitleEs = "Refuerza tu vanguardia",
            cardId = "knight",
            cardQuantity = 15,
            goldCost = 150,
            badgeEs = "OFERTA"
        ),
        ShopOffer(
            id = "offer_hog_pack",
            titleEs = "Lote Montapuercos x6",
            subtitleEs = "Presión rápida de torre",
            cardId = "hog_rider",
            cardQuantity = 6,
            goldCost = 300,
            badgeEs = "POPULAR"
        ),
        ShopOffer(
            id = "offer_pekka_pack",
            titleEs = "Lote P.E.K.K.A. x3",
            subtitleEs = "Épica de alto impacto",
            cardId = "pekka",
            cardQuantity = 3,
            gemCost = 45,
            badgeEs = "ÉPICA"
        ),
        ShopOffer(
            id = "offer_prince_pack",
            titleEs = "Lote Príncipe x3",
            subtitleEs = "Carga implacable",
            cardId = "prince",
            cardQuantity = 3,
            gemCost = 40,
            badgeEs = "ÉPICA"
        ),
        ShopOffer(
            id = "offer_gold_pouch",
            titleEs = "Bolsa de 1,500 Monedas",
            subtitleEs = "Oro para mejorar cartas",
            goldReward = 1500,
            gemCost = 60,
            badgeEs = "+20%"
        ),
        ShopOffer(
            id = "offer_wizard_pack",
            titleEs = "Lote Mago x8",
            subtitleEs = "Control aéreo y enjambres",
            cardId = "wizard",
            cardQuantity = 8,
            goldCost = 400,
            badgeEs = "RARA"
        )
    )
}
