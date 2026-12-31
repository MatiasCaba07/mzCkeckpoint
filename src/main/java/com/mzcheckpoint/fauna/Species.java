package com.mzcheckpoint.fauna;

/**
 * Pure data of each fauna species (no Minecraft imports). Everything a species IS is here: habitat, rhythm, diet, temperament, social life and
 * what domestication means for it. The behaviour code ({@link FaunaGoals}) only reads these values, so the species differ in what they DO, not just in looks.
 * Names are Latin-American Spanish. The species are adaptations for this mod (only the land dragon is a Re:Zero concept); none is a canon Mabeast.
 */
public enum Species {
    //  id, category, diet, temper, active, herdMin, herdMax, cellCap (target per 64x64 cell), health, speed, damage, alertRadius, tame, trustNeeded
    FOREST_DEER("forest_deer",       Category.NATURAL, Diet.HERBIVORE, Temper.SKITTISH,  Active.DAY,       3, 6, 3,  22.0, 0.30, 0.0, 14, Tame.HABITUATE, 60),
    MOSS_HARE("moss_hare",           Category.NATURAL, Diet.HERBIVORE, Temper.SKITTISH,  Active.DUSK,      1, 2, 3,   6.0, 0.32, 0.0, 10, Tame.HABITUATE, 50),
    STRIPED_PARTRIDGE("striped_partridge", Category.NATURAL, Diet.HERBIVORE, Temper.SKITTISH, Active.DAY,  4, 8, 5,   5.0, 0.28, 0.0, 9,  Tame.HABITUATE, 40),
    ASH_FOX("ash_fox",               Category.NATURAL, Diet.CARNIVORE, Temper.PREDATOR,  Active.NIGHT,     1, 2, 2,  14.0, 0.34, 3.0, 8,  Tame.BOND,      100),
    LAND_DRAGON("land_dragon",       Category.DRAGON,  Diet.HERBIVORE, Temper.TERRITORIAL, Active.DAY,     1, 2, 1,  70.0, 0.24, 9.0, 12,  Tame.BOND,      100),
    DIANA_BLACK("diana_black",       Category.DRAGON,  Diet.HERBIVORE, Temper.TERRITORIAL, Active.DAY,     1, 2, 1,  80.0, 0.26, 10.0, 12, Tame.BOND,      100),
    DIANA_SCARLET("diana_scarlet",   Category.DRAGON,  Diet.HERBIVORE, Temper.TERRITORIAL, Active.DAY,     1, 1, 1,  75.0, 0.27, 11.0, 12, Tame.BOND,      100),
    DIANA_DESERT("diana_desert",     Category.DRAGON,  Diet.HERBIVORE, Temper.TERRITORIAL, Active.DAY,     1, 2, 1,  70.0, 0.25, 9.0, 12,  Tame.BOND,      100),
    WATER_DRAGON("water_dragon",     Category.DRAGON,  Diet.CARNIVORE, Temper.TERRITORIAL, Active.DAY,     1, 2, 1,  60.0, 0.22, 8.0, 12,  Tame.BOND,      100),
    GLINT_FROG("glint_frog",         Category.RARE,    Diet.HERBIVORE, Temper.SKITTISH,  Active.NIGHT,     1, 1, 1,   3.0, 0.25, 0.0, 16, Tame.NONE,       0);

    public enum Category { NATURAL, DRAGON, RARE }
    public enum Diet { HERBIVORE, CARNIVORE }
    /** SKITTISH: flees. PREDATOR: hunts when hungry, flees from bigger threats. TERRITORIAL: warns, then defends its zone. */
    public enum Temper { SKITTISH, PREDATOR, TERRITORIAL }
    /** When the species is up and about; outside that it rests (rain also sends everything but the frog to shelter). DUSK = day with a long midday rest. */
    public enum Active { DAY, NIGHT, DUSK }
    /** NONE: never. HABITUATE: gets used to a player (stops fleeing from them, may give small gifts), never an owner. BOND: a lasting bond with ONE owner, under conditions. */
    public enum Tame { NONE, HABITUATE, BOND }

    public final String id;
    public final Category category;
    public final Diet diet;
    public final Temper temper;
    public final Active active;
    public final int herdMin, herdMax, cellCap;
    public final double health, speed, damage;
    /** Base distance (blocks) at which an unfamiliar player makes it flee; for TERRITORIAL species the distance that triggers the warning instead. */
    public final int alertRadius;
    public final Tame tame;
    /** Trust (0..100) needed to count as accustomed (HABITUATE) or bonded (BOND). */
    public final int trustNeeded;

    Species(String id, Category c, Diet d, Temper t, Active a, int herdMin, int herdMax, int cellCap, double health, double speed, double damage, int alertRadius, Tame tame, int trustNeeded) {
        this.id = id; this.category = c; this.diet = d; this.temper = t; this.active = a; this.herdMin = herdMin; this.herdMax = herdMax; this.cellCap = cellCap;
        this.health = health; this.speed = speed; this.damage = damage; this.alertRadius = alertRadius; this.tame = tame; this.trustNeeded = trustNeeded;
    }

    /** The two dragons share riding, saddle and bond rules. */
    public boolean isDragon() { return category == Category.DRAGON; }
    /** The quadruped land dragons (canon Diana breeds): Lugunica's riding and carriage animals. */
    public boolean isDiana() { return id.startsWith("diana_"); }
    /** Dragons that can pull the carriage and walk on land as mounts (every dragon except the water one). */
    public boolean ridesOnLand() { return isDragon() && this != WATER_DRAGON; }

    public static Species of(String id) { for (Species s : values()) if (s.id.equals(id)) return s; return null; }

    // ---- habitat: bit mask of biome classes (decided by the service from the real biome)
    public static final int FOREST = 1, TAIGA = 2, PLAINS = 4, SWAMP = 8, MOUNTAIN = 16, SAVANNA = 32, WATER_EDGE = 64, DESERT = 128;

    /** Biome classes where the species lives (it is only placed there, never anywhere else). */
    public int habitat() {
        return switch (this) {
            case FOREST_DEER -> FOREST | TAIGA | PLAINS;
            case MOSS_HARE -> FOREST | TAIGA | PLAINS | SWAMP;
            case STRIPED_PARTRIDGE -> FOREST | PLAINS | SAVANNA;
            case ASH_FOX -> FOREST | TAIGA | MOUNTAIN;
            case LAND_DRAGON -> PLAINS | SAVANNA | MOUNTAIN;
            case DIANA_BLACK -> PLAINS | FOREST | MOUNTAIN;
            case DIANA_SCARLET -> PLAINS | SAVANNA;
            case DIANA_DESERT -> DESERT;
            case WATER_DRAGON -> WATER_EDGE | SWAMP | FOREST | PLAINS;      // only where there is water next to it: FaunaService#fit also asks for water within 4 blocks
            case GLINT_FROG -> SWAMP | WATER_EDGE;
        };
    }
}
