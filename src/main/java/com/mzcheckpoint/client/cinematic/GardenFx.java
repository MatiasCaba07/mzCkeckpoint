package com.mzcheckpoint.client.cinematic;

import com.mzcheckpoint.garden.GardenPlan;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;

/** Client-only particles of the Garden cinematics: spawned in the local level only, so every player sees just their own. */
final class GardenFx {
    private GardenFx() {}

    private static void add(Minecraft mc, ParticleOptions p, double x, double y, double z, double vx, double vy, double vz) {
        try { if (mc.level != null) mc.level.addParticle(p, x, y, z, vx, vy, vz); }
        catch (Throwable t) { System.err.println("[ZeroCheckpoint] particula: " + t); }
    }

    /** Light gathering into a point from every side (the pendant pulling at the chest). */
    static void inward(Minecraft mc, double cx, double cy, double cz, int n, double radius) {
        RandomSource r = mc.level.getRandom();
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, b = (r.nextDouble() - 0.5) * Math.PI;
            double dx = Math.cos(a) * Math.cos(b), dy = Math.sin(b), dz = Math.sin(a) * Math.cos(b);
            add(mc, ParticleTypes.END_ROD, cx + dx * radius, cy + dy * radius, cz + dz * radius, -dx * 0.07, -dy * 0.07, -dz * 0.07);
        }
    }

    /** A cold blue flame and a few sparks sitting on the pendant. */
    static void pendant(Minecraft mc, double x, double y, double z, float glow, boolean spark) {
        RandomSource r = mc.level.getRandom();
        int n = (int) Math.ceil(glow * 3f);
        for (int i = 0; i < n; i++)
            add(mc, ParticleTypes.SOUL_FIRE_FLAME, x + (r.nextDouble() - 0.5) * 0.18, y + (r.nextDouble() - 0.5) * 0.18, z + (r.nextDouble() - 0.5) * 0.18, 0, 0.012, 0);
        if (spark) for (int i = 0; i < 6; i++)
            add(mc, ParticleTypes.ELECTRIC_SPARK, x, y, z, (r.nextDouble() - 0.5) * 0.35, (r.nextDouble() - 0.5) * 0.35, (r.nextDouble() - 0.5) * 0.35);
    }

    /** A column of light falling around (x, y, z), starting {@code top} blocks above. */
    static void column(Minecraft mc, double x, double y, double z, double top, int n) {
        RandomSource r = mc.level.getRandom();
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, rad = Math.sqrt(r.nextDouble()) * 0.8;
            add(mc, ParticleTypes.END_ROD, x + Math.cos(a) * rad, y + top * (0.4 + 0.6 * r.nextDouble()), z + Math.sin(a) * rad, 0, -0.07, 0);
        }
    }

    /** A little light drifting off a hand. */
    static void hand(Minecraft mc, double x, double y, double z) {
        RandomSource r = mc.level.getRandom();
        add(mc, ParticleTypes.END_ROD, x + (r.nextDouble() - 0.5) * 0.12, y + (r.nextDouble() - 0.5) * 0.12, z + (r.nextDouble() - 0.5) * 0.12,
            (r.nextDouble() - 0.5) * 0.01, 0.006 + r.nextDouble() * 0.01, (r.nextDouble() - 0.5) * 0.01);
    }

    /** Light born at a point and flowing outward in every direction. */
    static void burst(Minecraft mc, double x, double y, double z, int n, double speed) {
        RandomSource r = mc.level.getRandom();
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, b = (r.nextDouble() - 0.3) * Math.PI * 0.7, s = speed * (0.4 + 0.6 * r.nextDouble());
            add(mc, i % 3 == 0 ? ParticleTypes.GLOW : ParticleTypes.END_ROD, x, y, z, Math.cos(a) * Math.cos(b) * s, Math.sin(b) * s, Math.sin(a) * Math.cos(b) * s);
        }
    }

    // World position of the tea party (table block at x 0, z TABLE_DZ; cups sit 3 px above the tea set's base, see gen_garden_resources.py).
    private static final double TABLE_X = 0.5, TABLE_Z = 0.5 + GardenPlan.TABLE_DZ;
    private static final double CUP_Y = GardenPlan.SURFACE_Y + 2 + 3.2 / 16.0, CUP_Z = GardenPlan.TABLE_DZ + 4.5 / 16.0;
    private static final double[] CUP_X = {3.5 / 16.0, 12.5 / 16.0};

    /** One call per client tick: steam rising from both cups and, now and then, a petal let go from the parasol's skirt drifting down. */
    static void tableAmbience(Minecraft mc, float steam) {
        RandomSource r = mc.level.getRandom();
        if (steam > 0f && r.nextInt(3) == 0)
            for (double cx : CUP_X)
                if (r.nextFloat() < steam) add(mc, ParticleTypes.CLOUD, cx + (r.nextDouble() - 0.5) * 0.05, CUP_Y, CUP_Z + (r.nextDouble() - 0.5) * 0.05,
                    (r.nextDouble() - 0.5) * 0.002, 0.012 + r.nextDouble() * 0.006, (r.nextDouble() - 0.5) * 0.002);
        if (r.nextInt(9) == 0) {                                                       // petals fall from the lace's rim (radius ~3.4, 6 blocks above the grass)
            double a = r.nextDouble() * Math.PI * 2, rad = 2.2 + r.nextDouble() * 1.2;
            add(mc, ParticleTypes.CHERRY_LEAVES, TABLE_X + Math.cos(a) * rad, GardenPlan.SURFACE_Y + 6.4, TABLE_Z + Math.sin(a) * rad, 0.01, -0.01, 0.005);
        }
    }

    /** A small puff of dust at the foot of a chair that has just been set down. */
    static void chairSettle(Minecraft mc, int bx, int by, int bz) {
        RandomSource r = mc.level.getRandom();
        for (int i = 0; i < 6; i++)
            add(mc, ParticleTypes.CLOUD, bx + 0.5 + (r.nextDouble() - 0.5) * 0.7, by + 0.05, bz + 0.5 + (r.nextDouble() - 0.5) * 0.7, (r.nextDouble() - 0.5) * 0.02, 0.005, (r.nextDouble() - 0.5) * 0.02);
    }
}
