package com.mzcheckpoint.body;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Estado del cuerpo de un jugador (DANO_LOCALIZADO_ETAPA1.md §3-§6, §10). Lógica pura y determinista: no usa
 * Minecraft ni azar. El tiempo avanza solo con {@link #tick()} (1 llamada = 1 tick del servidor).
 */
public final class BodyState {

    public enum PartState { SANA, LESIONADA, CRITICA, PERDIDA }
    public enum Bleeding { NINGUNO, LEVE, GRAVE, CRITICO }

    public static final int SNAPSHOT_VERSION = 1;
    private static final double EPS = 1e-9;

    private final BodyBalance bal;
    private final double[] health = new double[BodyPart.COUNT];
    private final boolean[] lost = new boolean[BodyPart.COUNT];
    private final int[] window = new int[BodyPart.COUNT];
    private final int[] refractory = new int[BodyPart.COUNT];
    private final boolean[] sutured = new boolean[BodyPart.COUNT];
    private double blood = 100;
    private int tourniquets;
    private int tourniquetTicks;
    private int bandageTicks;
    private boolean dead;

    public BodyState(BodyBalance balance) {
        this.bal = balance;
        for (BodyPart p : BodyPart.all()) { health[p.ordinal()] = balance.maxHealth(p); window[p.ordinal()] = -1; }
    }

    // ------------------------------------------------------------------ consulta

    public double health(BodyPart p) { return health[p.ordinal()]; }
    public boolean isLost(BodyPart p) { return lost[p.ordinal()]; }
    public boolean inWindow(BodyPart p) { return window[p.ordinal()] >= 0; }
    public int windowTicksLeft(BodyPart p) { return window[p.ordinal()]; }
    public int refractoryTicksLeft(BodyPart p) { return refractory[p.ordinal()]; }
    public boolean isSutured(BodyPart p) { return sutured[p.ordinal()]; }
    public double blood() { return blood; }
    public int tourniquets() { return tourniquets; }
    public int tourniquetTicksLeft() { return tourniquetTicks; }
    public int bandageTicksLeft() { return bandageTicks; }
    public boolean isDead() { return dead; }
    public BodyBalance balance() { return bal; }

    public boolean anyLost() { for (boolean b : lost) if (b) return true; return false; }
    public boolean anyWindow() { for (int w : window) if (w >= 0) return true; return false; }
    public int lostCount(boolean arms, boolean legs, boolean feet) {
        int n = 0;
        for (BodyPart p : BodyPart.all()) {
            if (!lost[p.ordinal()]) continue;
            if ((arms && p.isArm()) || (legs && p.isLeg()) || (feet && p.isFoot())) n++;
        }
        return n;
    }

    /** Sana ≥ 75 %, Lesionada 25–75 %, Crítica < 25 % o en ventana, Perdida (§3.3). */
    public PartState partState(BodyPart p) {
        int i = p.ordinal();
        if (lost[i]) return PartState.PERDIDA;
        if (window[i] >= 0) return PartState.CRITICA;
        double r = health[i] / bal.maxHealth(p);
        if (r >= 0.75 - EPS) return PartState.SANA;
        if (r >= 0.25 - EPS) return PartState.LESIONADA;
        return PartState.CRITICA;
    }

    /** Fracción de salud corporal (0..1): suma de la salud de las partes sobre la salud máxima total; una parte perdida aporta 0. */
    public double healthFraction() {
        double sum = 0;
        for (BodyPart p : BodyPart.all()) if (!lost[p.ordinal()]) sum += Math.min(health[p.ordinal()], bal.maxHealth(p));
        return sum / bal.totalMaxHealth();
    }

    /** Nivel de sangrado actual según las fuentes del §5.1. */
    public Bleeding bleedingLevel() {
        boolean fl = lost[BodyPart.FOOT_L.ordinal()] && !sutured[BodyPart.FOOT_L.ordinal()];
        boolean fr = lost[BodyPart.FOOT_R.ordinal()] && !sutured[BodyPart.FOOT_R.ordinal()];
        if (fl && fr) return Bleeding.CRITICO;
        for (BodyPart p : BodyPart.all()) {
            if ((p.isArm() || p.isLeg()) && lost[p.ordinal()] && !sutured[p.ordinal()]) return Bleeding.GRAVE;
        }
        boolean leve = fl || fr;
        if (!leve) {
            for (BodyPart p : BodyPart.all()) if (!lost[p.ordinal()] && partState(p) == PartState.CRITICA) { leve = true; break; }
        }
        if (leve && bandageTicks > 0) return Bleeding.NINGUNO;   // el vendaje cierra el sangrado leve
        return leve ? Bleeding.LEVE : Bleeding.NINGUNO;
    }

    /** Pérdida de sangre en % por segundo para el nivel actual, con el efecto del torniquete. */
    public double bleedRatePerSecond() {
        Bleeding b = bleedingLevel();
        switch (b) {
            case LEVE: return bal.bleedLeve();
            case GRAVE: return bal.bleedGrave() * Math.pow(bal.tourniquetFactor(), Math.min(tourniquets, 1));
            case CRITICO: return bal.bleedCritico() * Math.pow(bal.tourniquetFactor(), Math.min(tourniquets, 2));
            default: return 0;
        }
    }

    // ------------------------------------------------------------------ daño

    /** Daño ya localizado en una parte. Devuelve los hechos producidos. */
    public List<BodyEvent> damage(BodyPart part, double amount) {
        List<BodyEvent> ev = new ArrayList<>();
        if (dead || !(amount > 0) || Double.isNaN(amount) || Double.isInfinite(amount)) return ev;
        int i = part.ordinal();
        if (lost[i]) { overflow(amount, ev); return ev; }          // no hay nada que golpear: se redirige al torso
        if (part.isVital()) {
            health[i] -= amount;
            if (health[i] <= 0) { health[i] = 0; fatal(part, BodyEvent.Cause.VITAL_PART, ev); }
            return ev;
        }
        if (window[i] >= 0) { overflow(amount, ev); return ev; }   // ya en ventana crítica
        double floor = refractory[i] > 0 ? 1 : 0;
        double consumed = Math.max(0, Math.min(amount, health[i] - floor));
        health[i] -= consumed;
        double excess = amount - consumed;
        if (health[i] <= EPS && floor == 0) { health[i] = 0; window[i] = bal.windowTicks(); ev.add(BodyEvent.window(part)); }
        if (excess > EPS) overflow(excess, ev);
        return ev;
    }

    private void overflow(double excess, List<BodyEvent> ev) {
        if (dead) return;
        double o = Math.min(excess * bal.overflowFactor(), bal.overflowCap());
        if (o <= 0) return;
        int t = BodyPart.TORSO.ordinal();
        health[t] -= o;
        if (health[t] <= 0) { health[t] = 0; fatal(BodyPart.TORSO, BodyEvent.Cause.VITAL_PART, ev); }
    }

    private void fatal(BodyPart p, BodyEvent.Cause c, List<BodyEvent> ev) {
        if (dead) return;
        dead = true;
        ev.add(BodyEvent.fatal(p, c));
    }

    // ------------------------------------------------------------------ tiempo

    public List<BodyEvent> tick() {
        List<BodyEvent> ev = new ArrayList<>();
        if (dead) return ev;
        for (BodyPart p : BodyPart.all()) {
            int i = p.ordinal();
            if (refractory[i] > 0) refractory[i]--;
            // La ventana se abre con windowTicks y confirma la pérdida exactamente windowTicks ticks después.
            if (window[i] > 0 && --window[i] == 0) { window[i] = -1; confirmLoss(p, ev); if (dead) return ev; }
        }
        if (tourniquetTicks > 0 && --tourniquetTicks == 0) tourniquets = 0;
        if (bandageTicks > 0) { healWithBandage(); bandageTicks--; }
        double rate = bleedRatePerSecond();
        if (rate > 0) {
            blood -= rate / 20.0;
            if (blood <= EPS) { blood = 0; fatal(BodyPart.TORSO, BodyEvent.Cause.BLEEDING, ev); }
        } else if (blood < 100 && !anyLost()) {
            blood = Math.min(100, blood + bal.bloodRegenPerSecond() / 20.0);
        }
        return ev;
    }

    private void healWithBandage() {
        BodyPart best = null; double bestRatio = 1;
        for (BodyPart p : BodyPart.all()) {
            int i = p.ordinal();
            if (lost[i] || window[i] >= 0) continue;
            double r = health[i] / bal.maxHealth(p);
            if (r < bestRatio - EPS) { bestRatio = r; best = p; }
        }
        if (best != null) {
            int i = best.ordinal();
            health[i] = Math.min(bal.maxHealth(best), health[i] + bal.bandageHealPerSecond() / 20.0);
        }
    }

    private void confirmLoss(BodyPart p, List<BodyEvent> ev) {
        int i = p.ordinal();
        lost[i] = true; health[i] = 0; refractory[i] = 0;
        ev.add(BodyEvent.loss(p));
        if (p.isLeg()) {
            BodyPart f = p.footOfLeg();
            int fi = f.ordinal();
            window[fi] = -1;
            if (!lost[fi]) { lost[fi] = true; health[fi] = 0; refractory[fi] = 0; ev.add(BodyEvent.loss(f)); }
        }
        if (p.isArm() && lost[BodyPart.ARM_L.ordinal()] && lost[BodyPart.ARM_R.ordinal()]) fatal(p, BodyEvent.Cause.BOTH_ARMS, ev);
        else if (p.isLeg() && lost[BodyPart.LEG_L.ordinal()] && lost[BodyPart.LEG_R.ordinal()]) fatal(p, BodyEvent.Cause.BOTH_LEGS, ev);
    }

    // ------------------------------------------------------------------ tratamientos (§10.2)

    /** Tratamiento de emergencia: solo sobre una parte en ventana. Queda a 1 de salud y con período refractario. */
    public List<BodyEvent> emergencyTreatment(BodyPart p) {
        List<BodyEvent> ev = new ArrayList<>();
        int i = p.ordinal();
        if (dead || lost[i] || window[i] < 0) return ev;
        window[i] = -1; health[i] = 1; refractory[i] = bal.refractoryTicks();
        ev.add(BodyEvent.treated(p));
        return ev;
    }

    /** Vendaje: solo tiene efecto si hay algo que cerrar o curar. */
    public boolean applyBandage() {
        if (dead) return false;
        boolean injured = false;
        for (BodyPart p : BodyPart.all()) if (!lost[p.ordinal()] && health[p.ordinal()] < bal.maxHealth(p) - EPS) injured = true;
        if (!injured && bleedingLevel() != Bleeding.LEVE) return false;
        bandageTicks = bal.bandageTicks();
        return true;
    }

    /** Torniquete: solo con sangrado grave o crítico; máximo 2. */
    public boolean applyTourniquet() {
        Bleeding b = bleedingLevel();
        if (dead || (b != Bleeding.GRAVE && b != Bleeding.CRITICO) || tourniquets >= 2) return false;
        tourniquets++; tourniquetTicks = bal.tourniquetTicks();
        return true;
    }

    /** Sutura de una parte perdida: detiene su sangrado. La sutura de una pierna cubre también su pie. */
    public boolean applySuture(BodyPart p) {
        int i = p.ordinal();
        if (dead || !lost[i] || sutured[i]) return false;
        sutured[i] = true;
        if (p.isLeg()) sutured[p.footOfLeg().ordinal()] = true;
        return true;
    }

    /** Reposición de sangre (porcentaje). */
    public boolean replenishBlood(double percent) {
        if (dead || !(percent > 0) || blood >= 100) return false;
        blood = Math.min(100, blood + percent);
        return true;
    }

    // ------------------------------------------------------------------ instantánea versionada

    /** Texto versionado e inmutable de todo el estado (para persistencia y para la instantánea de Return by Death). */
    public String encode() {
        StringBuilder b = new StringBuilder();
        b.append(SNAPSHOT_VERSION);
        b.append("|h:"); for (int i = 0; i < BodyPart.COUNT; i++) b.append(i == 0 ? "" : ",").append(health[i]);
        b.append("|l:"); for (boolean x : lost) b.append(x ? '1' : '0');
        b.append("|s:"); for (boolean x : sutured) b.append(x ? '1' : '0');
        b.append("|w:"); for (int i = 0; i < BodyPart.COUNT; i++) b.append(i == 0 ? "" : ",").append(window[i]);
        b.append("|r:"); for (int i = 0; i < BodyPart.COUNT; i++) b.append(i == 0 ? "" : ",").append(refractory[i]);
        b.append("|b:").append(blood);
        b.append("|t:").append(tourniquets).append(',').append(tourniquetTicks);
        b.append("|v:").append(bandageTicks);
        return b.toString();
    }

    /**
     * Reconstruye un estado. Devuelve null si el texto es de una versión desconocida o es inválido o incoherente;
     * quien llama debe CONSERVAR el texto original (no se descarta ni se "repara" en silencio).
     */
    public static BodyState decode(String text, BodyBalance balance) {
        if (text == null) return null;
        try {
            String[] f = text.split("\\|", -1);
            if (f.length != 9 || Integer.parseInt(f[0]) != SNAPSHOT_VERSION) return null;
            BodyState s = new BodyState(balance);
            String[] h = field(f[1], "h:").split(",", -1);
            String[] w = field(f[4], "w:").split(",", -1);
            String[] r = field(f[5], "r:").split(",", -1);
            String l = field(f[2], "l:"), su = field(f[3], "s:");
            if (h.length != 8 || w.length != 8 || r.length != 8 || l.length() != 8 || su.length() != 8) return null;
            for (int i = 0; i < 8; i++) {
                double hv = Double.parseDouble(h[i]);
                if (Double.isNaN(hv) || Double.isInfinite(hv) || hv < 0) return null;
                BodyPart p = BodyPart.all()[i];
                s.health[i] = Math.min(hv, balance.maxHealth(p));
                s.lost[i] = bit(l.charAt(i));
                s.sutured[i] = bit(su.charAt(i));
                s.window[i] = Integer.parseInt(w[i]);
                s.refractory[i] = Integer.parseInt(r[i]);
                if (s.window[i] < -1 || s.window[i] > 100000 || s.refractory[i] < 0 || s.refractory[i] > 1000000) return null;
                if (s.lost[i] && (s.window[i] >= 0 || s.health[i] > 0)) return null;
                if (s.window[i] >= 0 && s.health[i] > 0) return null;
                if (p.isVital() && s.lost[i]) return null;
            }
            for (BodyPart p : BodyPart.all()) if (p.isLeg() && s.lost[p.ordinal()] && !s.lost[p.footOfLeg().ordinal()]) return null;
            s.blood = Double.parseDouble(field(f[6], "b:"));
            if (Double.isNaN(s.blood) || s.blood < 0 || s.blood > 100) return null;
            String[] t = field(f[7], "t:").split(",", -1);
            if (t.length != 2) return null;
            s.tourniquets = Integer.parseInt(t[0]); s.tourniquetTicks = Integer.parseInt(t[1]);
            s.bandageTicks = Integer.parseInt(field(f[8], "v:"));
            if (s.tourniquets < 0 || s.tourniquets > 2 || s.tourniquetTicks < 0 || s.bandageTicks < 0) return null;
            if (s.lost[BodyPart.ARM_L.ordinal()] && s.lost[BodyPart.ARM_R.ordinal()]) return null;   // estado fatal: nunca se guarda
            if (s.lost[BodyPart.LEG_L.ordinal()] && s.lost[BodyPart.LEG_R.ordinal()]) return null;
            return s;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String field(String f, String prefix) {
        if (!f.startsWith(prefix)) throw new IllegalArgumentException(f);
        return f.substring(prefix.length());
    }

    private static boolean bit(char c) {
        if (c == '1') return true;
        if (c == '0') return false;
        throw new IllegalArgumentException("bit");
    }

    @Override public boolean equals(Object o) { return o instanceof BodyState b && encode().equals(b.encode()); }
    @Override public int hashCode() { return encode().hashCode(); }
    @Override public String toString() { return Arrays.toString(health) + " lost=" + Arrays.toString(lost) + " blood=" + blood; }
}
