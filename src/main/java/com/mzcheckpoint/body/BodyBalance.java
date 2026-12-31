package com.mzcheckpoint.body;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

/**
 * Valores de balance del cuerpo. Base: los valores por defecto de First Aid (vida por parte, vendas y curitas). Los de la
 * destrucción de miembros y el movimiento son propios (First Aid no destruye partes) y PROVISIONALES: se calibran en el juego.
 * Se leen de un .properties; cada valor se valida contra límites y uno ausente, ilegible o fuera de rango no se acepta:
 * se usa el valor por defecto y se informa (nunca se aplica un valor fuera de rango).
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

    // vida por parte: valores de First Aid (cabeza 4, torso 6, brazos/piernas/pies 4); orden = BodyPart.ordinal()
    private static final Spec[] HEALTH = {
        spec("health.head", 4, 1, 100), spec("health.torso", 6, 1, 100),
        spec("health.arm_l", 4, 1, 100), spec("health.arm_r", 4, 1, 100),
        spec("health.leg_l", 4, 1, 100), spec("health.leg_r", 4, 1, 100),
        spec("health.foot_l", 4, 1, 100), spec("health.foot_r", 4, 1, 100)
    };
    private static final Spec DAMAGE_SCALE = spec("damage.scale", 1.0, 0.1, 10);
    /** Propio: daño sobrante (como fracción de la vida máxima de la parte) que destruye un miembro ya a 0. */
    private static final Spec DESTROY_FRACTION = spec("destroy.fraction", 0.5, 0.1, 10);
    // vendas y curitas: First Aid (vendaje 4 curas cada 18 s; curita 2 curas cada 22 s; 1 punto por cura)
    private static final Spec BANDAGE_HEALS = spec("bandage.total_heals", 4, 1, 127);
    private static final Spec BANDAGE_SECONDS = spec("bandage.seconds_per_heal", 18, 1, 3600);
    private static final Spec PLASTER_HEALS = spec("plaster.total_heals", 2, 1, 127);
    private static final Spec PLASTER_SECONDS = spec("plaster.seconds_per_heal", 22, 1, 3600);
    private static final Spec HEAL_AMOUNT = spec("heal.per_pulse", 1.0, 0.1, 100);
    /** Regeneración natural: puntos de parte que se curan por cada punto de vida vanilla regenerado. */
    private static final Spec REGEN_SCALE = spec("regen.part_per_vanilla_point", 1.0, 0, 10);
    // movimiento con miembros destruidos (propio, §7 del diseño)
    private static final Spec MOVE_FOOT_WALK = spec("move.foot_walk", 0.85, 0.05, 1);
    private static final Spec MOVE_FOOT_SPRINT = spec("move.foot_sprint", 0.6, 0.05, 1);
    private static final Spec MOVE_LEG_WALK = spec("move.leg_walk", 0.55, 0.05, 1);
    private static final Spec MOVE_CRAWL = spec("move.crawl", 0.25, 0.05, 1);
    private static final Spec JUMP_FOOT = spec("jump.foot", 0.85, 0, 1);
    private static final Spec JUMP_LEG = spec("jump.leg", 0.4, 0, 1);

    // medicina (First Aid): tiempos de uso en ticks, retardos en segundos, adicción, adrenalina
    private static final Spec BANDAGE_USE = spec("bandage.use_ticks", 60, 1, 72000);
    private static final Spec PLASTER_USE = spec("plaster.use_ticks", 40, 1, 72000);
    private static final Spec PAINKILLER_USE = spec("painkillers.use_ticks", 32, 1, 72000);
    private static final Spec MORPHINE_USE = spec("morphine.use_ticks", 40, 1, 72000);
    private static final Spec MORPHINE_INJ_USE = spec("morphine_injector.use_ticks", 40, 1, 72000);
    private static final Spec ADRENALINE_USE = spec("adrenaline_injector.use_ticks", 40, 1, 72000);
    private static final Spec PAINKILLER_DELAY = spec("painkillers.delay_seconds", 30, 0, 3600);
    private static final Spec MORPHINE_DELAY = spec("morphine.delay_seconds", 10, 0, 3600);
    private static final Spec MORPHINE_ADDICTION = spec("morphine.addiction", 7.8, 0, 100);
    private static final Spec MORPHINE_INJ_ADDICTION = spec("morphine_injector.addiction", 20.0, 0, 100);
    private static final Spec ADRENALINE_MAX_LEVEL = spec("adrenaline.max_level", 5, 0, 5);
    private static final Spec ADRENALINE_ATTACK = spec("adrenaline.attack_gain", 1.0, 0, 2);
    private static final Spec ADRENALINE_FATIGUE = spec("adrenaline.fatigue", 1, 0, 1);
    private static final Spec ADRENALINE_FATIGUE_SECONDS = spec("adrenaline.fatigue_threshold_seconds", 60, 1, 3600);
    private static final Spec ADRENALINE_FATIGUE_RATIO = spec("adrenaline.fatigue_ratio", 0.1, 0, 1);
    private static final Spec ENCOUNTER_BASE = spec("adrenaline.encounter_base", 0.5, 0, 1);
    private static final Spec ENCOUNTER_RANGE = spec("adrenaline.encounter_range", 16, 1, 64);

    // derribo y rescate (First Aid): modo 0 = nunca, 1 = por probabilidad, 2 = siempre
    private static final Spec KD_MODE = spec("knockdown.mode", 1, 0, 2);
    private static final Spec KD_COEF = spec("knockdown.overflow_coefficient", 0.35, 0, 10);
    private static final Spec KD_MAX = spec("knockdown.max_ticks", 3000, 20, 72000);
    private static final Spec KD_SCALE = spec("knockdown.vital_damage_scale", 0.1, 0, 1);
    private static final Spec KD_HEALTH = spec("knockdown.health", 1.0, 0.1, 100);
    private static final Spec RESCUE_TICKS = spec("rescue.ticks", 160, 1, 72000);
    private static final Spec DEFIB_TICKS = spec("rescue.defibrillator_ticks", 60, 1, 72000);
    private static final Spec EXEC_TICKS = spec("rescue.execution_ticks", 100, 1, 72000);
    private static final Spec RESCUE_RANGE = spec("rescue.range", 3.0, 1, 8);
    private static final Spec RESCUE_WAKE = spec("rescue.wake_seconds", 15, 0, 600);
    private static final Spec RESCUE_HEAL = spec("rescue.heal_fraction", 0.25, 0.05, 1);
    private static final Spec DEFIB_HEAL = spec("rescue.defibrillator_heal_fraction", 0.5, 0.05, 1);

    private final Map<String, Double> v;

    /** 0 = nunca derriba (muerte directa), 1 = derriba con probabilidad según el exceso de daño, 2 = siempre derriba. */
    public int knockdownMode() { return (int) g(KD_MODE); }
    public double knockdownCoefficient() { return g(KD_COEF); }
    public int knockdownMaxTicks() { return (int) g(KD_MAX); }
    public double knockdownVitalScale() { return g(KD_SCALE); }
    public double knockdownHealth() { return g(KD_HEALTH); }
    public int rescueTicks() { return (int) g(RESCUE_TICKS); }
    public int defibrillatorTicks() { return (int) g(DEFIB_TICKS); }
    public int executionTicks() { return (int) g(EXEC_TICKS); }
    public double rescueRange() { return g(RESCUE_RANGE); }
    public double rescueWakeSeconds() { return g(RESCUE_WAKE); }
    public double rescueHealFraction() { return g(RESCUE_HEAL); }
    public double defibrillatorHealFraction() { return g(DEFIB_HEAL); }

    public int bandageUseTicks() { return (int) g(BANDAGE_USE); }
    public int plasterUseTicks() { return (int) g(PLASTER_USE); }
    public int painkillerUseTicks() { return (int) g(PAINKILLER_USE); }
    public int morphineUseTicks() { return (int) g(MORPHINE_USE); }
    public int morphineInjectorUseTicks() { return (int) g(MORPHINE_INJ_USE); }
    public int adrenalineUseTicks() { return (int) g(ADRENALINE_USE); }
    public double painkillerDelaySeconds() { return g(PAINKILLER_DELAY); }
    public double morphineDelaySeconds() { return g(MORPHINE_DELAY); }
    public double morphineAddiction() { return g(MORPHINE_ADDICTION); }
    public double morphineInjectorAddiction() { return g(MORPHINE_INJ_ADDICTION); }
    public int adrenalineMaxLevel() { return (int) g(ADRENALINE_MAX_LEVEL); }
    public double adrenalineAttackGain() { return g(ADRENALINE_ATTACK); }
    public boolean adrenalineFatigue() { return g(ADRENALINE_FATIGUE) >= 0.5; }
    public int adrenalineFatigueThresholdSeconds() { return (int) g(ADRENALINE_FATIGUE_SECONDS); }
    public double adrenalineFatigueRatio() { return g(ADRENALINE_FATIGUE_RATIO); }
    public double encounterBase() { return g(ENCOUNTER_BASE); }
    public double encounterRange() { return g(ENCOUNTER_RANGE); }

    private BodyBalance(Map<String, Double> values) { this.v = values; }

    /** Los valores documentados. */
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
                if (!known) problems.add(k + ": clave desconocida o del sistema anterior (se ignora)");
            }
        }
        return new Loaded(new BodyBalance(m), problems);
    }

    /** Texto del archivo por defecto (se escribe en la configuración la primera vez). */
    public static String defaultFileText() {
        StringBuilder b = new StringBuilder();
        b.append("# Balance del cuerpo de ZeroCheckpoint (sistema basado en First Aid). La vida por parte, las vendas y las curitas siguen los valores de First Aid;\n");
        b.append("# destroy.* y move.* son propios y PROVISIONALES: se calibran en pruebas de juego.\n");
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
    public double damageScale() { return g(DAMAGE_SCALE); }
    public double destroyFraction() { return g(DESTROY_FRACTION); }
    public int bandageHeals() { return (int) Math.round(g(BANDAGE_HEALS)); }
    public int bandageTicksPerHeal() { return (int) Math.round(g(BANDAGE_SECONDS) * 20); }
    public int plasterHeals() { return (int) Math.round(g(PLASTER_HEALS)); }
    public int plasterTicksPerHeal() { return (int) Math.round(g(PLASTER_SECONDS) * 20); }
    public double healPerPulse() { return g(HEAL_AMOUNT); }
    public double regenScale() { return g(REGEN_SCALE); }
    public double moveFootWalk() { return g(MOVE_FOOT_WALK); }
    public double moveFootSprint() { return g(MOVE_FOOT_SPRINT); }
    public double moveLegWalk() { return g(MOVE_LEG_WALK); }
    public double moveCrawl() { return g(MOVE_CRAWL); }
    public double jumpFoot() { return g(JUMP_FOOT); }
    public double jumpLeg() { return g(JUMP_LEG); }
}
