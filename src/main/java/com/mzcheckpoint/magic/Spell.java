package com.mzcheckpoint.magic;

/**
 * The sixteen spells with the costs of hahueuh 2.6.3 (by NoiiLive): mana in total, mana spent per tick while
 * casting, cooldown in seconds and the number of successful casts needed before it can be learnt by practice.
 */
public enum Spell {
    SHAMAK(100, 3, 15, 0), MINYA(150, 3, 8, 0), MURAK(200, 3, 10, 0), VITA(200, 3, 10, 0),
    EL_SHAMAK(300, 5, 20, 15), EL_MINYA(300, 5, 15, 15), EL_VITA(500, 5, 20, 15),
    UL_SHAMAK(500, 7, 60, 40), UL_MINYA(1000, 8, 60, 40), TELEPORTATION(200, 8, 60, 40), DOOR_CROSSING(700, 5, 30, 40),
    OL_SHAMAK(1250, 10, 90, 40),
    AL_KARUM(1000, 8, 90, 80), AL_SHAMAK(1000, 9, 120, 80), EMM(600, 7, 60, 80), EMT(700, 8, 90, 80);

    public final int mana, perTick, cooldown, level;

    Spell(int mana, int perTick, int cooldown, int level) {
        this.mana = mana;
        this.perTick = perTick;
        this.cooldown = cooldown;
        this.level = level;
    }

    public String id() { return "magic." + name().toLowerCase(java.util.Locale.ROOT); }

    public static Spell byName(String name) {
        for (Spell s : values()) if (s.name().equalsIgnoreCase(name)) return s;
        return null;
    }

    public int castTicks() { return (mana + perTick - 1) / perTick; }
}
