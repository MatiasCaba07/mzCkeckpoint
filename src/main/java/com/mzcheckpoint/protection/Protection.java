package com.mzcheckpoint.protection;

/**
 * The divine protections of hahueuh 2.6.3 (by NoiiLive) except the Phoenix, with their rarity tiers.
 * {@code unique}: only one player of the world can carry it.
 */
public enum Protection {
    RIDING_ANIMALS(Rarity.COMMON), LIGHTNING_CLOUD(Rarity.COMMON), ROASTED_FOOD(Rarity.COMMON), TELEPATHY(Rarity.COMMON),
    SALT_REASONING(Rarity.COMMON), SANDPLAY(Rarity.COMMON), GARDENING(Rarity.COMMON), FOG(Rarity.COMMON), RIDING_VEHICLES(Rarity.COMMON),

    JUDGEMENT(Rarity.RARE), FLAVOR_KING(Rarity.RARE), LAKES(Rarity.RARE), SWIFT_RUNNING(Rarity.RARE), TRAINING(Rarity.RARE),
    ARROW_STRIKING(Rarity.RARE), ARROW_EVASION(Rarity.RARE), VEGETATION(Rarity.RARE), DETOXIFICATION(Rarity.RARE),
    INSTRUCTION(Rarity.RARE), TEARY_SKIES(Rarity.RARE), BLUE_SKIES(Rarity.RARE), NIGHT_SKIES(Rarity.RARE), NEW_SKIES(Rarity.RARE),
    DRAFTS(Rarity.RARE), AFFINITY_FIRE(Rarity.RARE), AFFINITY_WATER(Rarity.RARE), AFFINITY_EARTH(Rarity.RARE),
    AFFINITY_WIND(Rarity.RARE), AFFINITY_YIN(Rarity.RARE), AFFINITY_YANG(Rarity.RARE),

    CLOUDS(Rarity.LEGENDARY), FIREPLAY(Rarity.LEGENDARY), AIR_DASHING(Rarity.LEGENDARY), GATHERING_SPIRITS(Rarity.LEGENDARY),
    SHEDDING_BLOOD(Rarity.LEGENDARY), UNARMED_COMBAT(Rarity.LEGENDARY), WEAPON_GOD(Rarity.LEGENDARY), SUN(Rarity.LEGENDARY),
    MOON(Rarity.LEGENDARY), INITIATIVE(Rarity.LEGENDARY), SECOND_COMING(Rarity.LEGENDARY), FIRST_SIGHT(Rarity.LEGENDARY),
    ANTI_MALIGNANCE(Rarity.LEGENDARY), HANDLING(Rarity.LEGENDARY), SUNBURN(Rarity.LEGENDARY), WIND_EVASION(Rarity.LEGENDARY),
    WIND_RUNNING(Rarity.LEGENDARY),

    SWORD_SAINT(Rarity.DIVINE, true), SORCERY(Rarity.DIVINE, true), USURPATION(Rarity.DIVINE, true), DEATH_GOD(Rarity.DIVINE, true),
    OD_LAGNA(Rarity.DIVINE, true), TRISECTION(Rarity.DIVINE), WIND_READING(Rarity.DIVINE, true);

    public enum Rarity {
        COMMON(15), RARE(5), LEGENDARY(3), DIVINE(1);
        public final int weight;
        Rarity(int weight) { this.weight = weight; }
    }

    public final Rarity rarity;
    public final boolean unique;

    Protection(Rarity rarity) { this(rarity, false); }
    Protection(Rarity rarity, boolean unique) { this.rarity = rarity; this.unique = unique; }

    public String id() { return "protection." + name().toLowerCase(java.util.Locale.ROOT); }

    public static Protection byName(String name) {
        for (Protection p : values()) if (p.name().equalsIgnoreCase(name)) return p;
        return null;
    }

    /** Rarity for a roll in 0..23 (weights 15, 5, 3, 1). */
    public static Rarity tier(int roll) {
        for (Rarity r : Rarity.values()) {
            if (roll < r.weight) return r;
            roll -= r.weight;
        }
        return Rarity.COMMON;
    }
}
