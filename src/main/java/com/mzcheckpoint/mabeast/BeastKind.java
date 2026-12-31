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
    COURTESAN_BEAR("courtesan_bear",  40.0, 0.28,  7.0, 3.0, 0.5, 20.0, 1.2F, 1.2F, 2, Temper.CAMOUFLAGE),
    ABONSCONDA(    "abonsconda",      22.0, 0.27,  4.0, 0.0, 0.2, 20.0, 1.0F, 0.6F, 3, Temper.AMBUSH),
    MISFORTUNE_BIRD("misfortune_bird", 8.0, 0.25,  0.0, 0.0, 0.0, 24.0, 0.6F, 0.9F, 3, Temper.FLYER);

    /** What the creature does; {@link Beast} builds its goals from this. */
    public enum Temper { AMBUSH, PURSUIT, TERRITORIAL, HUNTER, SKITTISH, PUFF, BOMB, CAMOUFLAGE, FLYER }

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
    public boolean harmless() { return temper == Temper.SKITTISH || temper == Temper.PUFF || temper == Temper.BOMB || temper == Temper.FLYER; }
}
