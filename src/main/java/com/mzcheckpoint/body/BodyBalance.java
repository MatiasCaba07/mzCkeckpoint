package com.mzcheckpoint.body;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

/**
 * Valores de balance del cuerpo. TODOS son provisionales (DANO_LOCALIZADO_ETAPA1.md §0.2, decisión 35): se calibran
 * en pruebas de juego. Se leen de un archivo .properties y cada valor se valida contra límites; un valor ausente,
 * ilegible o fuera de rango no se acepta: se usa el valor por defecto y se informa el error (nunca se aplica un valor
 * fuera de rango).
 */
public final class BodyBalance {

    /** Resultado de leer el archivo: el balance válido y los problemas encontrados. */
    public record Loaded(BodyBalance balance, List<String> problems) {}

    private static final class Spec {
        final String key; final double def, min, max;
        Spec(String key, double def, double min, double max) { this.key = key; this.def = def; this.min = min; this.max = max; }
    }

    private static final List<Spec> SPECS = new ArrayList<>();
    private static Spec spec(String key, double def, double min, double max) {
        Spec s = new Spec(key, def, min, max);
        SPECS.add(s);
        return s;
    }

    // salud por parte (§0.2): cabeza 8, torso 12, brazos 6, piernas 8, pies 4
    private static final Spec[] HEALTH = {
        spec("health.head", 8, 1, 100), spec("health.torso", 12, 1, 100),
        spec("health.arm_l", 6, 1, 100), spec("health.arm_r", 6, 1, 100),
        spec("health.leg_l", 8, 1, 100), spec("health.leg_r", 8, 1, 100),
        spec("health.foot_l", 4, 1, 100), spec("health.foot_r", 4, 1, 100)
    };
    // sangrado en % por segundo (§0.2)
    private static final Spec BLEED_LEVE = spec("bleed.leve", 0.2, 0, 10);
    private static final Spec BLEED_GRAVE = spec("bleed.grave", 0.5, 0, 10);
    private static final Spec BLEED_CRITICO = spec("bleed.critico", 1.3, 0, 10);
    private static final Spec WINDOW_TICKS = spec("window.ticks", 40, 10, 200);
    private static final Spec REFRACTORY_TICKS = spec("refractory.ticks", 200, 0, 2400);
    private static final Spec SAVE_MIN_BLOOD = spec("save.min_blood", 60, 0, 100);
    private static final Spec OVERFLOW_FACTOR = spec("overflow.factor", 0.5, 0, 1);
    private static final Spec OVERFLOW_CAP = spec("overflow.cap", 4, 0, 100);
    private static final Spec DAMAGE_SCALE = spec("damage.scale", 1.0, 0.1, 10);
    private static final Spec TOURNIQUET_FACTOR = spec("tourniquet.factor", 0.5, 0.05, 1);
    private static final Spec TOURNIQUET_TICKS = spec("tourniquet.ticks", 6000, 20, 72000);
    private static final Spec BANDAGE_TICKS = spec("bandage.ticks", 600, 20, 72000);
    private static final Spec BANDAGE_HEAL = spec("bandage.heal_per_s", 0.25, 0, 5);
    private static final Spec BLOOD_REGEN = spec("blood.regen_per_s", 0.1, 0, 5);
    private static final Spec MOVE_FOOT_WALK = spec("move.foot_walk", 0.85, 0.05, 1);
    private static final Spec MOVE_FOOT_SPRINT = spec("move.foot_sprint", 0.6, 0.05, 1);
    private static final Spec MOVE_LEG_WALK = spec("move.leg_walk", 0.55, 0.05, 1);
    private static final Spec MOVE_CRAWL = spec("move.crawl", 0.25, 0.05, 1);
    private static final Spec JUMP_FOOT = spec("jump.foot", 0.85, 0, 1);
    private static final Spec JUMP_LEG = spec("jump.leg", 0.4, 0, 1);
    private static final Spec BLOOD_SLOW_40 = spec("blood.slow_below_40", 0.9, 0.05, 1);
    private static final Spec BLOOD_SLOW_20 = spec("blood.slow_below_20", 0.6, 0.05, 1);
    // zonas de impacto (fracción de la altura del jugador medida desde los pies)
    private static final Spec ZONE_HEAD = spec("zone.head_min", 0.85, 0.5, 1);
    private static final Spec ZONE_TORSO = spec("zone.torso_min", 0.45, 0.2, 0.9);
    private static final Spec ZONE_LEG = spec("zone.leg_min", 0.15, 0.01, 0.5);
    private static final Spec ZONE_ARM_SIDE = spec("zone.arm_side", 0.6, 0.1, 1);

    private final Map<String, Double> v;

    private BodyBalance(Map<String, Double> values) { this.v = values; }

    /** Los valores provisionales documentados. */
    public static BodyBalance defaults() {
        Map<String, Double> m = new TreeMap<>();
        for (Spec s : SPECS) m.put(s.key, s.def);
        return new BodyBalance(m);
    }

    /** Lee y valida. Nunca lanza: los problemas se devuelven en la lista. */
    public static Loaded load(Properties p) {
        List<String> problems = new ArrayList<>();
        Map<String, Double> m = new TreeMap<>();
        for (Spec s : SPECS) {
            String raw = p == null ? null : p.getProperty(s.key);
            if (raw == null) { m.put(s.key, s.def); continue; }
            double d;
            try { d = Double.parseDouble(raw.trim()); }
            catch (NumberFormatException e) {
                problems.add(s.key + ": \"" + raw + "\" no es un número; se usa " + s.def);
                m.put(s.key, s.def); continue;
            }
            if (Double.isNaN(d) || Double.isInfinite(d) || d < s.min || d > s.max) {
                problems.add(s.key + ": " + raw + " fuera de rango [" + s.min + ", " + s.max + "]; se usa " + s.def);
                m.put(s.key, s.def); continue;
            }
            m.put(s.key, d);
        }
        if (p != null) {
            for (String k : p.stringPropertyNames()) {
                boolean known = false;
                for (Spec s : SPECS) if (s.key.equals(k)) { known = true; break; }
                if (!known) problems.add(k + ": clave desconocida (se ignora)");
            }
        }
        // coherencia entre claves: zonas ordenadas y tasas crecientes
        if (!(m.get(ZONE_HEAD.key) > m.get(ZONE_TORSO.key) && m.get(ZONE_TORSO.key) > m.get(ZONE_LEG.key))) {
            problems.add("zone.*: deben cumplir head_min > torso_min > leg_min; se usan los valores por defecto");
            m.put(ZONE_HEAD.key, ZONE_HEAD.def); m.put(ZONE_TORSO.key, ZONE_TORSO.def); m.put(ZONE_LEG.key, ZONE_LEG.def);
        }
        if (!(m.get(BLEED_LEVE.key) <= m.get(BLEED_GRAVE.key) && m.get(BLEED_GRAVE.key) <= m.get(BLEED_CRITICO.key))) {
            problems.add("bleed.*: deben cumplir leve <= grave <= critico; se usan los valores por defecto");
            m.put(BLEED_LEVE.key, BLEED_LEVE.def); m.put(BLEED_GRAVE.key, BLEED_GRAVE.def); m.put(BLEED_CRITICO.key, BLEED_CRITICO.def);
        }
        return new Loaded(new BodyBalance(m), problems);
    }

    /** Texto del archivo por defecto (se escribe en la configuración la primera vez). */
    public static String defaultFileText() {
        StringBuilder b = new StringBuilder();
        b.append("# Balance del cuerpo de ZeroCheckpoint. TODOS los valores son PROVISIONALES: se calibran en pruebas de juego.\n");
        b.append("# Cada valor se valida contra límites; uno ausente, ilegible o fuera de rango se ignora y se usa el valor por defecto.\n");
        for (Spec s : SPECS) {
            // en .properties un comentario al final de la línea formaría parte del valor: va en su propia línea
            b.append("# rango [").append(fmt(s.min)).append(", ").append(fmt(s.max)).append("]\n");
            b.append(s.key).append('=').append(fmt(s.def)).append('\n');
        }
        return b.toString();
    }

    private static String fmt(double d) { return d == Math.rint(d) && Math.abs(d) < 1e9 ? Long.toString((long) d) : Double.toString(d); }

    private double g(Spec s) { return v.get(s.key); }

    public double maxHealth(BodyPart part) { return g(HEALTH[part.ordinal()]); }
    public double totalMaxHealth() { double t = 0; for (BodyPart p : BodyPart.all()) t += maxHealth(p); return t; }
    public double bleedLeve() { return g(BLEED_LEVE); }
    public double bleedGrave() { return g(BLEED_GRAVE); }
    public double bleedCritico() { return g(BLEED_CRITICO); }
    public int windowTicks() { return (int) Math.round(g(WINDOW_TICKS)); }
    public int refractoryTicks() { return (int) Math.round(g(REFRACTORY_TICKS)); }
    public double saveMinBlood() { return g(SAVE_MIN_BLOOD); }
    public double overflowFactor() { return g(OVERFLOW_FACTOR); }
    public double overflowCap() { return g(OVERFLOW_CAP); }
    public double damageScale() { return g(DAMAGE_SCALE); }
    public double tourniquetFactor() { return g(TOURNIQUET_FACTOR); }
    public int tourniquetTicks() { return (int) Math.round(g(TOURNIQUET_TICKS)); }
    public int bandageTicks() { return (int) Math.round(g(BANDAGE_TICKS)); }
    public double bandageHealPerSecond() { return g(BANDAGE_HEAL); }
    public double bloodRegenPerSecond() { return g(BLOOD_REGEN); }
    public double moveFootWalk() { return g(MOVE_FOOT_WALK); }
    public double moveFootSprint() { return g(MOVE_FOOT_SPRINT); }
    public double moveLegWalk() { return g(MOVE_LEG_WALK); }
    public double moveCrawl() { return g(MOVE_CRAWL); }
    public double jumpFoot() { return g(JUMP_FOOT); }
    public double jumpLeg() { return g(JUMP_LEG); }
    public double bloodSlowBelow40() { return g(BLOOD_SLOW_40); }
    public double bloodSlowBelow20() { return g(BLOOD_SLOW_20); }
    public double zoneHeadMin() { return g(ZONE_HEAD); }
    public double zoneTorsoMin() { return g(ZONE_TORSO); }
    public double zoneLegMin() { return g(ZONE_LEG); }
    public double zoneArmSide() { return g(ZONE_ARM_SIDE); }
}
