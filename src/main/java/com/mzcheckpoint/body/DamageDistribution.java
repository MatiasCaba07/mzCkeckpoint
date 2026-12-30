package com.mzcheckpoint.body;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;

/**
 * Reparto del daño entre las partes del cuerpo. Adaptación de los algoritmos de First Aid (Standard, Random, Equal y la
 * redistribución del sobrante), con la misma agrupación por ranuras y los mismos vecinos y factores de desborde. Lógica pura:
 * el azar viene de un {@link Random} inyectado (la misma semilla da el mismo reparto, lo que permite simular un golpe antes de aplicarlo).
 *
 * Lo que el servidor le pasa ya es el daño que Minecraft aplicó realmente (después de armadura y efectos), por lo que
 * aquí no se vuelve a reducir por armadura (First Aid sí lo hace porque intercepta antes de Minecraft).
 */
public final class DamageDistribution {
    private DamageDistribution() {}

    public enum Kind { MELEE, PROJECTILE, FALL, EXPLOSION, DROWN, MAGIC, LIGHTNING, OTHER }

    /** Punto de impacto: altura 0 = pies, 1 = coronilla; lateral en [-1, 1] (negativo = izquierda). NaN = desconocido. */
    public record Aim(double heightFrac, double lateral) {
        public static final Aim UNKNOWN = new Aim(Double.NaN, Double.NaN);
        public boolean known() { return !Double.isNaN(heightFrac); }
    }

    private static final double EPS = 1e-9;
    private static final BodyPart.Slot[] ARMOR_SLOTS = {BodyPart.Slot.HEAD, BodyPart.Slot.CHEST, BodyPart.Slot.LEGS, BodyPart.Slot.FEET};
    // zonas de impacto (propias, provisionales): cabeza desde 85 % de la altura, torso y brazos desde 45 %, piernas desde 15 %
    private static final double ZONE_HEAD = 0.85, ZONE_TORSO = 0.45, ZONE_LEG = 0.15, ZONE_ARM_SIDE = 0.6;

    /** Qué daños pueden destruir un miembro: golpes, proyectiles y explosiones; no las caídas, el ahogo, la magia ni el rayo. */
    public static boolean severs(Kind k) { return k == Kind.MELEE || k == Kind.PROJECTILE || k == Kind.EXPLOSION; }

    private static final class Ctx {
        final BodyState s; final Random rnd; final boolean severs, allowLoss; final List<BodyEvent> ev;
        Ctx(BodyState s, Random rnd, boolean severs, boolean allowLoss, List<BodyEvent> ev) {
            this.s = s; this.rnd = rnd; this.severs = severs; this.allowLoss = allowLoss; this.ev = ev;
        }
    }

    /**
     * Aplica un golpe de {@code amount} puntos al estado y devuelve los hechos producidos.
     *
     * @param allowLoss false = la destrucción de miembros se retiene (ver {@link BodyState#hit})
     */
    public static List<BodyEvent> apply(BodyState s, Kind kind, double amount, Aim aim, Random rnd, boolean allowLoss) {
        List<BodyEvent> ev = new ArrayList<>();
        if (s.isDead() || !(amount > 0) || Double.isNaN(amount) || Double.isInfinite(amount)) return ev;
        double a = amount * s.balance().damageScale();
        Ctx c = new Ctx(s, rnd, severs(kind), allowLoss, ev);
        double left;
        boolean noKill = false;
        switch (kind) {
            case FALL:
                left = standard(c, a, List.of(List.of(BodyPart.FOOT_L, BodyPart.FOOT_R)), true, EnumSet.noneOf(BodyPart.class), 1.0);
                break;
            case EXPLOSION:
                left = equal(c, a);
                break;
            case LIGHTNING:
                left = standard(c, a, List.of(List.of(BodyPart.HEAD), List.of(BodyPart.ARM_L, BodyPart.ARM_R)), true, EnumSet.noneOf(BodyPart.class), 1.0);
                break;
            case DROWN:
                left = random(c, a, false, true);
                noKill = true;
                break;
            case MAGIC:
                left = random(c, a, false, false);
                break;
            case MELEE:
            case PROJECTILE:
                if (aim != null && aim.known()) {
                    BodyPart target = pointHit(aim);
                    if (target.isLimb() && s.isDisabled(target)) s.hit(target, a, 0, c.severs, allowLoss, ev);   // ya a 0: el golpe puede acabar de destruirla
                    left = standard(c, a, List.of(List.of(target)), true, EnumSet.noneOf(BodyPart.class), 1.0);
                } else left = random(c, a, true, false);
                break;
            default:
                left = random(c, a, true, false);
        }
        // sobrante (First Aid, DamageDistribution#handleDamageTaken con redistribución): una pasada al azar cercana que puede matar y otra más si la primera no intentó "sin matar"
        if (left > EPS && !s.isDead()) {
            left = random(c, left, true, false);
            if (left > EPS && !noKill && !s.isDead()) random(c, left, true, false);
        }
        return ev;
    }

    /** Parte alcanzada por un golpe puntual. */
    public static BodyPart pointHit(Aim aim) {
        double h = Math.max(0, Math.min(1, aim.heightFrac()));
        double lat = Double.isNaN(aim.lateral()) ? 0 : Math.max(-1, Math.min(1, aim.lateral()));
        boolean right = lat >= 0;
        if (h >= ZONE_HEAD) return BodyPart.HEAD;
        if (h >= ZONE_TORSO) {
            if (Math.abs(lat) >= ZONE_ARM_SIDE) return right ? BodyPart.ARM_R : BodyPart.ARM_L;
            return BodyPart.TORSO;
        }
        if (h >= ZONE_LEG) return right ? BodyPart.LEG_R : BodyPart.LEG_L;
        return right ? BodyPart.FOOT_R : BodyPart.FOOT_L;
    }

    // ------------------------------------------------------------------ primitivas

    private static double minFor(BodyPart p, boolean noKill) { return noKill && p.isVital() ? 1.0 : 0.0; }

    private static boolean anyAbove(Ctx c, List<BodyPart> parts, boolean noKill) {
        for (BodyPart p : parts) if (!c.s.isLost(p) && c.s.health(p) > minFor(p, noKill) + EPS) return true;
        return false;
    }

    /** DamageDistribution#distributeDamageOnParts: reparte dentro de una ranura, en orden aleatorio, pasando el sobrante a la siguiente parte. */
    private static double onParts(Ctx c, double damage, List<BodyPart> parts, boolean noKill) {
        List<BodyPart> order = new ArrayList<>(parts);
        Collections.shuffle(order, c.rnd);
        for (BodyPart p : order) {
            double left = c.s.hit(p, damage, minFor(p, noKill), c.severs, c.allowLoss, c.ev);
            damage = Math.max(0, left);
            if (damage <= EPS) return 0;
        }
        return damage;
    }

    /** DamageDistribution#distributeDamage: ranura por ranura, saltando las que no tienen vida por encima del mínimo. */
    private static double lists(Ctx c, double damage, List<List<BodyPart>> lists, boolean noKill) {
        for (List<BodyPart> parts : lists) {
            if (!anyAbove(c, parts, noKill)) continue;
            damage = onParts(c, damage, parts, noKill);
            if (damage <= EPS) return 0;
        }
        return damage;
    }

    /** StandardDamageDistributionAlgorithm: las partes indicadas y, si sobra, desborde hacia las vecinas con el factor de cada parte. */
    private static double standard(Ctx c, double damage, List<List<BodyPart>> lists, boolean doNeighbours, EnumSet<BodyPart> blocked, double cumulative) {
        double rest = lists(c, damage, lists, false);
        EnumSet<BodyPart> exhausted = blocked;
        if (rest > EPS && doNeighbours) {
            EnumSet<BodyPart> bl = blocked.isEmpty() ? EnumSet.noneOf(BodyPart.class) : EnumSet.copyOf(blocked);
            for (List<BodyPart> l : lists) bl.addAll(l);
            exhausted = bl;
            for (int i = lists.size() - 1; i >= 0; i--) {
                List<BodyPart> parts = lists.get(i);
                List<BodyPart> neighbours = overflowTargets(parts, bl);
                if (neighbours.isEmpty()) continue;
                double transfer = overflowFactor(parts);
                if (transfer <= 0) continue;
                List<List<BodyPart>> nlists = groupBySlot(neighbours);
                double next = Math.max(0.5, cumulative * transfer);
                double t = next / cumulative;
                rest = standard(c, rest * t, nlists, true, bl, next) / t;
                if (rest <= EPS) { rest = 0; break; }
            }
        }
        return rest > EPS && exhausted.contains(BodyPart.TORSO) && exhausted.contains(BodyPart.HEAD) ? 0 : rest;
    }

    private static double overflowFactor(List<BodyPart> parts) {
        double total = 0; int n = 0;
        for (BodyPart p : parts) { double f = p.overflowTransfer(); if (f > 0) { total += f; n++; } }
        return n == 0 ? 0 : total / n;
    }

    private static List<BodyPart> overflowTargets(List<BodyPart> parts, EnumSet<BodyPart> blocked) {
        List<BodyPart> out = new ArrayList<>();
        EnumSet<BodyPart> seen = EnumSet.noneOf(BodyPart.class);
        for (BodyPart p : parts) for (BodyPart t : p.overflowTargets()) if (!blocked.contains(t) && seen.add(t)) out.add(t);
        return out;
    }

    private static List<List<BodyPart>> groupBySlot(List<BodyPart> parts) {
        List<List<BodyPart>> out = new ArrayList<>();
        for (BodyPart.Slot slot : BodyPart.Slot.values()) {
            List<BodyPart> g = new ArrayList<>(3);
            for (BodyPart p : parts) if (p.slot() == slot) g.add(p);
            if (!g.isEmpty()) out.add(g);
        }
        return out;
    }

    /** RandomDamageDistributionAlgorithm: ranuras (desde una al azar, o todas mezcladas) con las partes mezcladas; {@code noKill} deja la cabeza y el torso en 1. */
    private static double random(Ctx c, double damage, boolean nearestFirst, boolean noKill) {
        List<List<BodyPart>> out = new ArrayList<>(4);
        if (nearestFirst) {
            int start = c.rnd.nextInt(4);
            boolean up = c.rnd.nextBoolean();
            for (int i = 0; i < ARMOR_SLOTS.length; i++) {
                int pos = Math.abs(i - (up ? 0 : 3)) + start;
                if (pos > 3) pos -= 4;
                List<BodyPart> g = BodyPart.inSlot(ARMOR_SLOTS[pos]);
                Collections.shuffle(g, c.rnd);
                out.add(g);
            }
        } else {
            List<BodyPart.Slot> slots = new ArrayList<>(List.of(ARMOR_SLOTS));
            Collections.shuffle(slots, c.rnd);
            for (BodyPart.Slot sl : slots) {
                List<BodyPart> g = BodyPart.inSlot(sl);
                Collections.shuffle(g, c.rnd);
                out.add(g);
            }
        }
        return lists(c, damage, out, noKill);
    }

    /** EqualDamageDistributionAlgorithm: partes de todo el cuerpo por igual, reiterando con lo que no cupo (hasta 50 vueltas). */
    private static double equal(Ctx c, double damage) {
        double left = damage;
        int div = BodyPart.COUNT;
        for (int it = 0; it < 50 && div > 0 && left > EPS; it++) {
            double each = left / div, prev = left;
            div = 0; left = 0;
            for (BodyPart p : BodyPart.all()) {
                if (c.s.isLost(p) || c.s.health(p) <= EPS) continue;
                double rest = c.s.hit(p, each, 0, c.severs, c.allowLoss, c.ev);
                left += Math.min(each, rest);
                div++;
            }
            if (Math.abs(prev - left) < EPS) break;
        }
        return left > EPS ? left : 0;
    }
}
