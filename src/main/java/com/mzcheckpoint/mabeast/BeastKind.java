package com.mzcheckpoint.mabeast;

/** The Mabeasts drawn with GeckoLib. Appearance follows canon where there is a source (see CAMBIOS.md); numbers and tactics are this mod's. */
public enum BeastKind {
    //          id,               health, speed, damage, armor, knockback res, follow, width, height, spawn cap, temper
    GUILTYLOWE(    "guiltylowe",      45.0, 0.30,  7.0, 2.0, 0.3, 24.0, 1.3F, 1.7F, 2, Temper.AMBUSH),
    ORTHRUS(       "orthrus",         90.0, 0.31,  9.0, 4.0, 0.6, 40.0, 1.8F, 2.5F, 1, Temper.PURSUIT),
    SNOW_BLIGHT(   "snow_blight",     80.0, 0.25, 10.0, 6.0, 0.8, 32.0, 1.9F, 2.6F, 1, Temper.TERRITORIAL),
    HORNED_MOUSE(  "horned_mouse",     4.0, 0.34,  0.0, 0.0, 0.0, 16.0, 0.4F, 0.4F, 8, Temper.SKITTISH),
    POSSUM(        "possum",          10.0, 0.26,  2.0, 0.0, 0.0, 16.0, 0.6F, 0.7F, 6, Temper.PUFF),
    BENESCY(       "benescy",          8.0, 0.22,  8.0, 0.0, 0.0, 16.0, 0.7F, 0.8F, 3, Temper.BOMB),
    COURTESAN_BEAR("courtesan_bear",  90.0, 0.26, 10.0, 5.0, 0.8, 20.0, 2.3F, 3.3F, 1, Temper.CAMOUFLAGE),
    ABONSCONDA(    "abonsconda",      22.0, 0.27,  4.0, 0.0, 0.2, 20.0, 1.0F, 0.6F, 3, Temper.AMBUSH),
    MISFORTUNE_BIRD("misfortune_bird", 8.0, 0.25,  0.0, 0.0, 0.0, 24.0, 0.6F, 0.9F, 3, Temper.FLYER),
    // own species of ZeroCheckpoint
    HORNED_WOLF(   "horned_wolf",     30.0, 0.32,  6.0, 2.0, 0.2, 28.0, 1.1F, 1.4F, 5, Temper.HUNTER),
    THORN_DEER(    "thorn_deer",      30.0, 0.28,  6.0, 4.0, 0.3, 20.0, 1.1F, 1.7F, 3, Temper.TERRITORIAL),
    FROST_FOX(     "frost_fox",       12.0, 0.34,  0.0, 0.0, 0.0, 20.0, 0.7F, 0.8F, 4, Temper.SKITTISH),
    SWAMP_TOAD(    "swamp_toad",      18.0, 0.22,  4.0, 0.0, 0.2, 16.0, 0.9F, 0.7F, 3, Temper.AMBUSH),
    BORER_MOLE(    "borer_mole",      24.0, 0.25,  5.0, 2.0, 0.3, 24.0, 1.0F, 0.9F, 2, Temper.BURROW),
    RIVER_BITER(   "river_biter",     32.0, 0.24,  7.0, 4.0, 0.3, 20.0, 1.3F, 0.7F, 2, Temper.AMBUSH),
    LAKE_TURTLE(   "lake_turtle",     45.0, 0.18,  6.0, 12.0, 0.8, 16.0, 1.4F, 1.1F, 2, Temper.TERRITORIAL),
    PLAINS_RUNNER( "plains_runner",   28.0, 0.34,  6.0, 2.0, 0.1, 32.0, 0.9F, 1.8F, 3, Temper.PURSUIT),
    CLIFF_STALKER( "cliff_stalker",   30.0, 0.30,  6.0, 2.0, 0.2, 28.0, 1.1F, 1.3F, 2, Temper.AMBUSH),
    RUIN_LIZARD(   "ruin_lizard",     24.0, 0.25,  5.0, 6.0, 0.4, 16.0, 1.2F, 0.7F, 3, Temper.CAMOUFLAGE),
    ROOT_BEETLE(   "root_beetle",     50.0, 0.20,  7.0, 10.0, 0.9, 16.0, 1.5F, 1.2F, 2, Temper.TERRITORIAL),
    CAVE_SPIDER(   "cave_spider",     20.0, 0.30,  4.0, 0.0, 0.0, 24.0, 1.3F, 0.9F, 3, Temper.HUNTER),
    EMBER_SALAMANDER("ember_salamander", 28.0, 0.27, 5.0, 4.0, 0.3, 24.0, 1.2F, 0.8F, 3, Temper.HUNTER),
    ASH_CROW(      "ash_crow",        14.0, 0.25,  0.0, 0.0, 0.0, 28.0, 0.8F, 1.3F, 3, Temper.FLYER),
    // Augria
    SANDWORM(      "sandworm",       300.0, 0.22, 16.0, 8.0, 1.0, 48.0, 5.5F, 12.0F, 1, Temper.BURROW),
    FEATHERED_MOLE("feathered_mole",  60.0, 0.27,  8.0, 6.0, 0.6, 32.0, 1.5F, 1.4F, 1, Temper.BURROW),
    HUNGRY_HORSE_KING("hungry_horse_king", 180.0, 0.30, 14.0, 8.0, 1.0, 40.0, 2.4F, 6.0F, 1, Temper.PURSUIT),
    // exceptional creatures: they never spawn by themselves
    GREAT_RABBIT(  "great_rabbit",     3.0, 0.36,  2.0, 0.0, 0.0, 32.0, 0.4F, 0.6F, 24, Temper.SWARM),
    CRIMSON_SCORPION("crimson_scorpion", 260.0, 0.28, 12.0, 10.0, 1.0, 48.0, 3.8F, 2.6F, 1, Temper.STINGER),
    COFFIN_CENTIPEDE("coffin_centipede", 80.0, 0.24, 6.0, 8.0, 0.8, 16.0, 1.8F, 1.6F, 1, Temper.CARRIER),
    BLACK_SERPENT( "black_serpent",   20.0, 0.16,  0.0, 0.0, 1.0, 24.0, 1.0F, 0.6F, 1, Temper.PRESENCE);

    /** What the creature does; {@link Beast} builds its goals from this. */
    public enum Temper { AMBUSH, PURSUIT, TERRITORIAL, HUNTER, SKITTISH, PUFF, BOMB, CAMOUFLAGE, FLYER, BURROW, SWARM, STINGER, CARRIER, PRESENCE }

    public final String id;
    public final double health, speed, damage, armor, knockbackResistance, follow;
    public final float width, height;
    public final int cap;
    public final Temper temper;

    BeastKind(String id, double health, double speed, double damage, double armor, double kr, double follow, float width, float height, int cap, Temper temper) {
        this.id = id; this.health = health; this.speed = speed; this.damage = damage; this.armor = armor; this.knockbackResistance = kr;
        this.follow = follow; this.width = width; this.height = height; this.cap = cap; this.temper = temper;
    }

    /** Never picks a fight: it flees or only defends itself in place. */
    public boolean harmless() { return temper == Temper.SKITTISH || temper == Temper.PUFF || temper == Temper.BOMB || temper == Temper.FLYER || temper == Temper.PRESENCE; }
}
