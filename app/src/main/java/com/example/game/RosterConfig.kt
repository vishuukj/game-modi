package com.example.game

import com.example.R

enum class HairStyle {
    POMPADOUR,
    SWEPT_SILVER,
    EXECUTIVE_PART,
    SHARP_BOB,
    TACTICAL_BUZZ,
    SPIKY_CREST,
}

enum class FacialHair {
    NONE,
    FULL_TRIMMED,
    STUBBLE,
    MOUSTACHE,
}

enum class OutfitStyle {
    TAILORED_SUIT,
    NEHRU_VEST,
    BLAZER_STRATEGIST,
    TACTICAL_COAT,
}

data class FighterSkin(
    val id: String,
    val name: String,
    val suitColor: Long,
    val shirtColor: Long,
    val tieColor: Long,
    val gloveColor: Long,
    val unlockVotes: Int = 0,
)

data class CharacterDef(
    val id: String,
    val name: String,
    val title: String,
    val motto: String,
    val portraitRes: Int?,
    val accentColor: Long,
    val power: Int,      // 1..10
    val speed: Int,      // 1..10
    val defense: Int,    // 1..10
    val special: Int,    // 1..10
    val specialName: String,
    val specialDesc: String,
    val specialEffectColor: Long,
    val skinTone: Long,
    val hairColor: Long,
    val hairStyle: HairStyle,
    val facialHair: FacialHair,
    val outfitStyle: OutfitStyle,
    val hasAviators: Boolean = false,
    val heightScale: Float = 1.0f,
    val buildScale: Float = 1.0f,
    val unlockLevel: Int = 1,
    val skins: List<FighterSkin>,
) {
    val maxHealth: Float get() = 100f + defense * 4f
    val moveSpeed: Float get() = 4.2f + speed * 0.24f
    val damageMult: Float get() = 0.85f + power * 0.045f
}

object RosterConfig {
    val characters: List<CharacterDef> = listOf(
        CharacterDef(
            id = "goldcrest",
            name = "Senator Goldcrest",
            title = "The Golden Brawler",
            motto = "Make the Arena Tremble Again!",
            portraitRes = R.drawable.img_fighter_goldcrest_1798545739696,
            accentColor = 0xFFF5B700,
            power = 9, speed = 6, defense = 8, special = 8,
            specialName = "Executive Slam",
            specialDesc = "Shockwave ground slam that shakes the entire octagon.",
            specialEffectColor = 0xFFFFC400,
            skinTone = 0xFFE3B18A,
            hairColor = 0xFFE6BA4C,
            hairStyle = HairStyle.POMPADOUR,
            facialHair = FacialHair.FULL_TRIMMED,
            outfitStyle = OutfitStyle.TAILORED_SUIT,
            heightScale = 1.04f,
            buildScale = 1.08f,
            unlockLevel = 1,
            skins = listOf(
                FighterSkin("classic", "Navy Summit", 0xFF1A2847, 0xFFF2F4F8, 0xFFD91E36, 0xFFB81D33),
                FighterSkin("gilded", "Gilded Tux", 0xFF202026, 0xFFFFF8E1, 0xFFF5B700, 0xFFD99E00, 250),
                FighterSkin("crimson", "Rally Crimson", 0xFF5D1220, 0xFFFFFFFF, 0xFF0A2463, 0xFF00D4FF, 500),
            ),
        ),
        CharacterDef(
            id = "ironhart",
            name = "Chancellor Ironhart",
            title = "The Iron Diplomat",
            motto = "Calm Mind, Decisive Strike.",
            portraitRes = R.drawable.img_fighter_ironhart_1798545739708,
            accentColor = 0xFF00D4FF,
            power = 7, speed = 8, defense = 9, special = 9,
            specialName = "Solar Filibuster",
            specialDesc = "Spinning chi burst releasing a golden-cyan energy wave.",
            specialEffectColor = 0xFF00E5FF,
            skinTone = 0xFFC89B76,
            hairColor = 0xFFDDE3EC,
            hairStyle = HairStyle.SWEPT_SILVER,
            facialHair = FacialHair.FULL_TRIMMED,
            outfitStyle = OutfitStyle.NEHRU_VEST,
            heightScale = 0.99f,
            buildScale = 0.98f,
            unlockLevel = 1,
            skins = listOf(
                FighterSkin("classic", "Charcoal Vest", 0xFF2D333D, 0xFFF4F4F0, 0xFFE6A700, 0xFF0099CC),
                FighterSkin("saffron", "Summit Amber", 0xFF7D4B16, 0xFFFFF9F0, 0xFFFFD54F, 0xFFFF8F00, 250),
                FighterSkin("jade", "Peacekeeper Jade", 0xFF164A42, 0xFFECFDF5, 0xFF10E58B, 0xFF059669, 500),
            ),
        ),
        CharacterDef(
            id = "sterling",
            name = "Premier Sterling",
            title = "The Aviator Veteran",
            motto = "No Malarkey in This Ring!",
            portraitRes = R.drawable.img_fighter_sterling_1798545739103,
            accentColor = 0xFF3B82F6,
            power = 8, speed = 7, defense = 7, special = 8,
            specialName = "Bipartisan Hook",
            specialDesc = "Blazing energy uppercut launching rivals backward.",
            specialEffectColor = 0xFF38BDF8,
            skinTone = 0xFFE7BEA0,
            hairColor = 0xFFC8D0DC,
            hairStyle = HairStyle.EXECUTIVE_PART,
            facialHair = FacialHair.NONE,
            outfitStyle = OutfitStyle.TAILORED_SUIT,
            hasAviators = true,
            heightScale = 1.02f,
            buildScale = 1.02f,
            unlockLevel = 1,
            skins = listOf(
                FighterSkin("classic", "Midnight Blue", 0xFF172554, 0xFFF8FAFC, 0xFF38BDF8, 0xFF1D4ED8),
                FighterSkin("steel", "Senate Steel", 0xFF334155, 0xFFF1F5F9, 0xFFF5B700, 0xFF475569, 250),
                FighterSkin("cobalt", "Prime Cobalt", 0xFF0C4A6E, 0xFFFFFFFF, 0xFFFF3B5C, 0xFF0284C7, 500),
            ),
        ),
        CharacterDef(
            id = "aurora",
            name = "Marshal Aurora",
            title = "The Debate Tempest",
            motto = "Your Argument Ends Here.",
            portraitRes = null,
            accentColor = 0xFF10E58B,
            power = 6, speed = 10, defense = 6, special = 9,
            specialName = "Veto Hurricane",
            specialDesc = "Rapid flying spin kick bursting with emerald plasma.",
            specialEffectColor = 0xFF10E58B,
            skinTone = 0xFFC98E6B,
            hairColor = 0xFF1E1A22,
            hairStyle = HairStyle.SHARP_BOB,
            facialHair = FacialHair.NONE,
            outfitStyle = OutfitStyle.BLAZER_STRATEGIST,
            heightScale = 0.96f,
            buildScale = 0.90f,
            unlockLevel = 1,
            skins = listOf(
                FighterSkin("classic", "Emerald Blazer", 0xFF0F3D36, 0xFFE6FFFA, 0xFFF5B700, 0xFF059669),
                FighterSkin("obsidian", "Night Caucus", 0xFF18181B, 0xFFF4F4F5, 0xFF00D4FF, 0xFF27272A, 250),
                FighterSkin("ruby", "Debate Ruby", 0xFF6B122A, 0xFFFFF1F2, 0xFFFFD54F, 0xFFE11D48, 500),
            ),
        ),
        CharacterDef(
            id = "voss",
            name = "Ambassador Voss",
            title = "The Shadow Tactician",
            motto = "Silent Moves Win Elections.",
            portraitRes = null,
            accentColor = 0xFF9C6BFF,
            power = 8, speed = 9, defense = 7, special = 10,
            specialName = "Summit Eclipse",
            specialDesc = "Long-range violet shock pulse piercing defenses.",
            specialEffectColor = 0xFFA855F7,
            skinTone = 0xFFD9AE91,
            hairColor = 0xFF3A3038,
            hairStyle = HairStyle.TACTICAL_BUZZ,
            facialHair = FacialHair.STUBBLE,
            outfitStyle = OutfitStyle.TACTICAL_COAT,
            hasAviators = true,
            heightScale = 1.03f,
            buildScale = 1.04f,
            unlockLevel = 2,
            skins = listOf(
                FighterSkin("classic", "Violet Coat", 0xFF221A3B, 0xFFE9E6F7, 0xFF9C6BFF, 0xFF6D28D9),
                FighterSkin("arctic", "Geneva White", 0xFFCFD8E3, 0xFFFFFFFF, 0xFF1E293B, 0xFF64748B, 300),
            ),
        ),
        CharacterDef(
            id = "blaze",
            name = "Director Blaze",
            title = "The Podium Crusher",
            motto = "Maximum Turnout. Maximum Power.",
            portraitRes = null,
            accentColor = 0xFFFF3B5C,
            power = 10, speed = 7, defense = 9, special = 8,
            specialName = "Landslide Breaker",
            specialDesc = "Titanic rushing charge and explosive ring shockwave.",
            specialEffectColor = 0xFFFF3B5C,
            skinTone = 0xFF8C5A3C,
            hairColor = 0xFF151212,
            hairStyle = HairStyle.SPIKY_CREST,
            facialHair = FacialHair.MOUSTACHE,
            outfitStyle = OutfitStyle.TAILORED_SUIT,
            heightScale = 1.08f,
            buildScale = 1.15f,
            unlockLevel = 3,
            skins = listOf(
                FighterSkin("classic", "Crimson Suit", 0xFF450A14, 0xFFFEF2F2, 0xFFF5B700, 0xFFDC2626),
                FighterSkin("titan", "Graphite Heavy", 0xFF1F2937, 0xFFE5E7EB, 0xFFFF3B5C, 0xFF374151, 350),
            ),
        ),
    )

    fun byId(id: String): CharacterDef = characters.find { it.id == id } ?: characters.first()
}
