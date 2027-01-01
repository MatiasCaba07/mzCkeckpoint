package com.mzcheckpoint.rpg;

import java.util.Properties;

/** Progresión de un jugador. Sin clases de Minecraft. Return by Death la guarda y la devuelve con {@link #copy()}. */
public final class RpgProfile {
    public static final int MAX_RANK = 20;

    private int xp;
    private final int[] attributes = new int[RpgAttribute.values().length];
    private int skills;

    public int xp() { return xp; }
    public int skillBits() { return skills; }
    public int level(RpgAttribute a) { return attributes[a.ordinal()]; }
    public boolean has(RpgSkill s) { return (skills & (1 << s.ordinal())) != 0; }

    /** Experiencia total necesaria para llegar a un rango. */
    public static int xpForRank(int rank) { return 60 * rank * (rank + 1) / 2; }

    public static int rankOf(int xp) {
        int r = 0;
        while (r < MAX_RANK && xp >= xpForRank(r + 1)) r++;
        return r;
    }

    public int rank() { return rankOf(xp); }

    /** Un punto por rango, menos lo ya gastado. */
    public int points() {
        int spent = 0;
        for (int v : attributes) spent += v;
        for (RpgSkill s : RpgSkill.values()) if (has(s)) spent += s.cost;
        return rank() - spent;
    }

    public void addXp(int amount) {
        if (amount > 0) xp = (int) Math.min(xpForRank(MAX_RANK), (long) xp + amount);
    }

    public boolean raise(RpgAttribute a) {
        if (points() < 1 || attributes[a.ordinal()] >= a.max) return false;
        attributes[a.ordinal()]++;
        return true;
    }

    public boolean learn(RpgSkill s) {
        if (has(s) || points() < s.cost) return false;
        skills |= 1 << s.ordinal();
        return true;
    }

    public RpgProfile copy() {
        RpgProfile c = new RpgProfile();
        c.set(xp, attributes, skills);
        return c;
    }

    /** Valores recibidos de un archivo o de la red: se acotan. */
    public void set(int newXp, int[] levels, int bits) {
        xp = Math.max(0, Math.min(xpForRank(MAX_RANK), newXp));
        for (RpgAttribute a : RpgAttribute.values())
            attributes[a.ordinal()] = a.ordinal() < levels.length ? Math.max(0, Math.min(a.max, levels[a.ordinal()])) : 0;
        skills = bits & ((1 << RpgSkill.values().length) - 1);
    }

    void write(Properties p, String prefix) {
        p.setProperty(prefix + "xp", Integer.toString(xp));
        for (RpgAttribute a : RpgAttribute.values()) p.setProperty(prefix + a.id, Integer.toString(level(a)));
        for (RpgSkill s : RpgSkill.values()) if (has(s)) p.setProperty(prefix + s.id, "1");
    }

    static RpgProfile read(Properties p, String prefix) {
        int[] levels = new int[RpgAttribute.values().length];
        for (RpgAttribute a : RpgAttribute.values()) levels[a.ordinal()] = Integer.parseInt(p.getProperty(prefix + a.id, "0"));
        int bits = 0;
        for (RpgSkill s : RpgSkill.values()) if ("1".equals(p.getProperty(prefix + s.id))) bits |= 1 << s.ordinal();
        RpgProfile out = new RpgProfile();
        out.set(Integer.parseInt(p.getProperty(prefix + "xp", "0")), levels, bits);
        return out;
    }
}
