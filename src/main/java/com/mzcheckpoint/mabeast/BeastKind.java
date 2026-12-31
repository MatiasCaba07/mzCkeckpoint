package com.mzcheckpoint.mabeast;

/** The large Mabeasts drawn with GeckoLib. Canon creatures (appearance); the concrete numbers and tactics are this mod's. */
public enum BeastKind {
    //           id,            health, speed, damage, armor, knockback res, follow, width, height, spawn cap
    GUILTYLOWE("guiltylowe",    45.0, 0.30,  7.0, 2.0, 0.3, 24.0, 1.3F, 1.7F, 2),
    ORTHRUS(   "orthrus",       90.0, 0.31,  9.0, 4.0, 0.6, 40.0, 1.8F, 2.5F, 1),
    SNOW_BLIGHT("snow_blight",  80.0, 0.25, 10.0, 6.0, 0.8, 32.0, 1.9F, 2.6F, 1);

    public final String id;
    public final double health, speed, damage, armor, knockbackResistance, follow;
    public final float width, height;
    public final int cap;

    BeastKind(String id, double health, double speed, double damage, double armor, double kr, double follow, float width, float height, int cap) {
        this.id = id; this.health = health; this.speed = speed; this.damage = damage; this.armor = armor; this.knockbackResistance = kr;
        this.follow = follow; this.width = width; this.height = height; this.cap = cap;
    }
}
