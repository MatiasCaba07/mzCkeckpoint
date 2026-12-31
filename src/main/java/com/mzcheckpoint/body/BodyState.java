package com.mzcheckpoint.body;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Estado del cuerpo de un jugador. Modelo adaptado de First Aid (vida por parte, desborde entre partes, curación progresiva
 * por parte) más la destrucción de miembros, que First Aid no tiene. Lógica pura y determinista: no usa Minecraft ni azar
 * (el reparto de daño, que sí lo usa, vive en {@link DamageDistribution} con un generador inyectado). El tiempo avanza solo
 * con {@link #tick()} (1 llamada = 1 tick del servidor).
 *
 * Estados de una parte: SANA / LESIONADA / CRITICA (por fracción de vida), INUTILIZADA (vida 0, sigue en el cuerpo, se puede
 * curar) y PERDIDA (destruida: ya no existe hasta que Return by Death restaure el cuerpo).
 */
public final class BodyState {

    public enum PartState { SANA, LESIONADA, CRITICA, INUTILIZADA, PERDIDA }
    /** Cura progresiva activa sobre una parte (First Aid: vendaje y curita). */
    public enum Aid { NONE, BANDAGE, PLASTER }

    public static final int SNAPSHOT_VERSION = 2;
    private static final double EPS = 1e-9;
    /** Vida máxima por parte del sistema anterior (versión 1 de la instantánea), solo para migrar partidas guardadas. */
    private static final double[] V1_MAX = {8, 12, 6, 6, 8, 8, 4, 4};

    private final BodyBalance bal;
    private final double[] health = new double[BodyPart.COUNT];
    private final boolean[] lost = new boolean[BodyPart.COUNT];
    private final double[] overkill = new double[BodyPart.COUNT];
    private final Aid[] aid = new Aid[BodyPart.COUNT];
    private final int[] aidTicks = new int[BodyPart.COUNT];
    private final int[] aidDone = new int[BodyPart.COUNT];
    private boolean dead;
    /** Ticks que lleva derribado (inconsciente); -1 = no está derribado. */
    private int downedTicks = -1;
    /** Decide si un golpe mortal en cabeza o torso derriba (true) o mata (false). No se persiste: lo pone el servidor antes de cada golpe. */
    public interface KnockdownPolicy { boolean allow(BodyPart part, double overflowRatio); }
    private KnockdownPolicy knock;

    public BodyState(BodyBalance balance) {
        this.bal = balance;
        for (BodyPart p : BodyPart.all()) { health[p.ordinal()] = balance.maxHealth(p); aid[p.ordinal()] = Aid.NONE; }
    }

    /** Copia independiente (para simular un golpe sin tocar el estado real). */
    public BodyState copy() {
        BodyState c = new BodyState(bal);
        System.arraycopy(health, 0, c.health, 0, health.length);
        System.arraycopy(lost, 0, c.lost, 0, lost.length);
        System.arraycopy(overkill, 0, c.overkill, 0, overkill.length);
        System.arraycopy(aid, 0, c.aid, 0, aid.length);
        System.arraycopy(aidTicks, 0, c.aidTicks, 0, aidTicks.length);
        System.arraycopy(aidDone, 0, c.aidDone, 0, aidDone.length);
        c.dead = dead;
        c.downedTicks = downedTicks;
        c.knock = knock;
        return c;
    }

    // ------------------------------------------------------------------ consulta

    public double health(BodyPart p) { return health[p.ordinal()]; }
    public double maxHealth(BodyPart p) { return bal.maxHealth(p); }
    public boolean isLost(BodyPart p) { return lost[p.ordinal()]; }
    public boolean isDisabled(BodyPart p) { return !lost[p.ordinal()] && health[p.ordinal()] <= EPS; }
    public Aid aid(BodyPart p) { return aid[p.ordinal()]; }
    public boolean isDead() { return dead; }
    public boolean isDowned() { return !dead && downedTicks >= 0; }
    public int downedTicks() { return downedTicks; }
    public void setKnockdownPolicy(KnockdownPolicy k) { this.knock = k; }
    public BodyBalance balance() { return bal; }

    public boolean anyLost() { for (boolean b : lost) if (b) return true; return false; }
    public int lostCount(boolean arms, boolean legs, boolean feet) {
        int n = 0;
        for (BodyPart p : BodyPart.all()) {
            if (!lost[p.ordinal()]) continue;
            if ((arms && p.isArm()) || (legs && p.isLeg()) || (feet && p.isFoot())) n++;
        }
        return n;
    }

    /** Sana ≥ 75 %, Lesionada 25–75 %, Crítica < 25 %, Inutilizada (0) y Perdida (destruida). */
    public PartState partState(BodyPart p) {
        int i = p.ordinal();
        if (lost[i]) return PartState.PERDIDA;
        if (health[i] <= EPS) return PartState.INUTILIZADA;
        return stateOf(health[i] / bal.maxHealth(p));
    }

    /** Estado de una parte viva por su fracción de vida (también lo usa el indicador del cliente). */
    public static PartState stateOf(double r) {
        if (r <= EPS) return PartState.INUTILIZADA;
        if (r >= 0.75 - EPS) return PartState.SANA;
        if (r >= 0.25 - EPS) return PartState.LESIONADA;
        return PartState.CRITICA;
    }

    /** Fracción de vida corporal (0..1): suma de la vida de las partes sobre el total máximo; una parte perdida aporta 0. */
    public double healthFraction() {
        double sum = 0;
        for (BodyPart p : BodyPart.all()) if (!lost[p.ordinal()]) sum += Math.min(health[p.ordinal()], bal.maxHealth(p));
        return sum / bal.totalMaxHealth();
    }

    /** Fracción de vida de una parte (0..1); una parte perdida vale 0. */
    public double fraction(BodyPart p) {
        int i = p.ordinal();
        return lost[i] ? 0 : Math.max(0, Math.min(1, health[i] / bal.maxHealth(p)));
    }

    // ------------------------------------------------------------------ daño

    /**
     * Daño a UNA parte (la pieza básica de los algoritmos de reparto, equivalente a DamageablePart#damage de First Aid).
     *
     * @param minHealth  la parte no baja de este valor (1 en las pasadas "sin matar" de la cabeza y el torso; 0 normalmente)
     * @param severs     el tipo de daño puede destruir miembros (cortes, golpes, proyectiles, explosiones; no caídas ni ahogo)
     * @param allowLoss  false = la destrucción se retiene (queda inutilizada): el servidor lo usa si no pudo asegurar el registro de suspensión
     * @return daño que NO cupo en la parte (para que el reparto lo pase a las vecinas)
     */
    public double hit(BodyPart part, double amount, double minHealth, boolean severs, boolean allowLoss, List<BodyEvent> ev) {
        if (dead || !(amount > 0) || Double.isNaN(amount) || Double.isInfinite(amount)) return 0;
        int i = part.ordinal();
        if (lost[i]) return amount;                                   // no hay nada que golpear: todo pasa a las vecinas
        if (downedTicks >= 0 && part.isVital()) amount *= bal.knockdownVitalScale();   // derribado: el daño a cabeza y torso es mucho menor
        if (!(amount > 0)) return 0;
        double before = health[i];
        double consumed = Math.max(0, Math.min(amount, before - minHealth));
        health[i] = before - consumed;
        double left = amount - consumed;
        if (health[i] <= EPS) {
            health[i] = 0;
            if (part.isVital()) {
                if (downedTicks < 0 && knock != null && knock.allow(part, left / bal.maxHealth(part))) {
                    health[i] = Math.min(bal.knockdownHealth(), bal.maxHealth(part));   // derribado: sigue con un hilo de vida
                    downedTicks = 0;
                    ev.add(BodyEvent.downed(part));
                    return 0;
                }
                fatal(part, BodyEvent.Cause.VITAL_PART, ev); return left;
            }
            if (before > EPS) ev.add(BodyEvent.disabled(part));
            if (severs && left > EPS) {                                // el exceso sobre una parte a 0 puede destruirla
                overkill[i] += left;
                if (allowLoss && overkill[i] >= bal.destroyFraction() * bal.maxHealth(part) - EPS) destroy(part, ev);
            }
        }
        return left;
    }

    private void destroy(BodyPart p, List<BodyEvent> ev) {
        int i = p.ordinal();
        if (lost[i] || dead) return;
        lost[i] = true; health[i] = 0; overkill[i] = 0; clearAid(i);
        ev.add(BodyEvent.loss(p));
        if (p.isLeg()) {
            BodyPart f = p.footOfLeg();
            int fi = f.ordinal();
            if (!lost[fi]) { lost[fi] = true; health[fi] = 0; overkill[fi] = 0; clearAid(fi); ev.add(BodyEvent.loss(f)); }
        }
        if (p.isArm() && lost[BodyPart.ARM_L.ordinal()] && lost[BodyPart.ARM_R.ordinal()]) fatal(p, BodyEvent.Cause.BOTH_ARMS, ev);
        else if (p.isLeg() && lost[BodyPart.LEG_L.ordinal()] && lost[BodyPart.LEG_R.ordinal()]) fatal(p, BodyEvent.Cause.BOTH_LEGS, ev);
    }

    private void fatal(BodyPart p, BodyEvent.Cause c, List<BodyEvent> ev) {
        if (dead) return;
        dead = true;
        ev.add(BodyEvent.fatal(p, c));
    }

    // ------------------------------------------------------------------ curación

    /** Cura una parte. Devuelve lo que no cupo. Una parte perdida no se cura. */
    public double heal(BodyPart part, double amount) {
        if (dead || !(amount > 0) || Double.isNaN(amount) || Double.isInfinite(amount)) return Math.max(0, amount);
        int i = part.ordinal();
        if (lost[i]) return amount;
        double max = bal.maxHealth(part);
        double room = Math.max(0, max - health[i]);
        double used = Math.min(room, amount);
        health[i] += used;
        if (health[i] > EPS) overkill[i] = 0;                          // ya no está a 0: el exceso acumulado se descarta
        return amount - used;
    }

    /** Regeneración natural: cura primero la parte más dañada (por fracción). Devuelve lo que no cupo. */
    public double regen(double amount) {
        double left = amount;
        for (int n = 0; n < 16 && left > EPS && !dead; n++) {
            BodyPart best = worstPart(false);
            if (best == null) break;
            double before = left;
            left = heal(best, left);
            if (left >= before - EPS) break;
        }
        return Math.max(0, left);
    }

    /** La parte viva más dañada (menor fracción de vida) o null si todas están sanas. Con {@code freeOfAid}, ignora las que ya tienen una cura en curso. */
    public BodyPart worstPart(boolean freeOfAid) {
        BodyPart best = null; double bestR = 1.0 - EPS;
        for (BodyPart p : BodyPart.all()) {
            int i = p.ordinal();
            if (lost[i] || (freeOfAid && aid[i] != Aid.NONE)) continue;
            double r = health[i] / bal.maxHealth(p);
            if (r < bestR) { bestR = r; best = p; }
        }
        return best;
    }

    /** Empieza una cura progresiva sobre una parte dañada que no tenga otra en curso. */
    public boolean startAid(BodyPart part, Aid kind) {
        int i = part.ordinal();
        if (dead || kind == Aid.NONE || lost[i] || aid[i] != Aid.NONE || health[i] >= bal.maxHealth(part) - EPS) return false;
        aid[i] = kind; aidTicks[i] = 0; aidDone[i] = 0;
        return true;
    }

    private void clearAid(int i) { aid[i] = Aid.NONE; aidTicks[i] = 0; aidDone[i] = 0; }

    private int ticksPerHeal(Aid a) { return Math.max(1, a == Aid.BANDAGE ? bal.bandageTicksPerHeal() : bal.plasterTicksPerHeal()); }
    private int totalHeals(Aid a) { return Math.max(1, a == Aid.BANDAGE ? bal.bandageHeals() : bal.plasterHeals()); }

    // ------------------------------------------------------------------ derribo, rescate, ejecución

    /** Rescate: deja de estar derribado y la cabeza y el torso recuperan al menos esa fracción de su vida. false si no estaba derribado. */
    public boolean rescue(double healFraction) {
        if (!isDowned()) return false;
        downedTicks = -1;
        for (BodyPart p : BodyPart.all()) {
            if (!p.isVital()) continue;
            int i = p.ordinal();
            health[i] = Math.max(health[i], Math.min(bal.maxHealth(p), bal.maxHealth(p) * healFraction));
            overkill[i] = 0;
        }
        return true;
    }

    /** Ejecución o rendición de un derribado: muerte real del cuerpo. */
    public List<BodyEvent> finish(BodyEvent.Cause cause) {
        List<BodyEvent> ev = new ArrayList<>();
        if (isDowned()) {
            int i = BodyPart.TORSO.ordinal();
            BodyPart vital = health[BodyPart.HEAD.ordinal()] <= health[i] ? BodyPart.HEAD : BodyPart.TORSO;
            health[vital.ordinal()] = 0;
            fatal(vital, cause, ev);
        }
        return ev;
    }

    /** Probabilidad de ser derribado en vez de morir según el exceso de daño (First Aid: exp(-coef * exceso / vida máxima de la parte)). */
    public static double knockdownChance(double coefficient, double overflowRatio) {
        return Math.exp(-coefficient * Math.max(0, overflowRatio));
    }

    // ------------------------------------------------------------------ tiempo

    /** Avanza las curas en curso. No produce hechos (la curación no destruye ni mata); la lista existe por simetría con el servidor. */
    public List<BodyEvent> tick() {
        List<BodyEvent> ev = new ArrayList<>();
        if (dead) return ev;
        if (downedTicks >= 0 && ++downedTicks >= bal.knockdownMaxTicks()) {
            ev.addAll(finish(BodyEvent.Cause.DOWN_EXPIRED));
            if (dead) return ev;
        }
        for (BodyPart p : BodyPart.all()) {
            int i = p.ordinal();
            if (aid[i] == Aid.NONE) continue;
            if (lost[i]) { clearAid(i); continue; }
            if (++aidTicks[i] >= ticksPerHeal(aid[i])) {
                aidTicks[i] = 0; aidDone[i]++;
                heal(p, bal.healPerPulse());
                if (aidDone[i] >= totalHeals(aid[i]) || health[i] >= bal.maxHealth(p) - EPS) clearAid(i);
            }
        }
        return ev;
    }

    // ------------------------------------------------------------------ instantánea versionada

    /** Texto versionado e inmutable de todo el estado (para persistencia y para la instantánea de Return by Death). */
    public String encode() {
        StringBuilder b = new StringBuilder();
        b.append(SNAPSHOT_VERSION);
        b.append("|h:"); for (int i = 0; i < BodyPart.COUNT; i++) b.append(i == 0 ? "" : ",").append(health[i]);
        b.append("|l:"); for (boolean x : lost) b.append(x ? '1' : '0');
        b.append("|o:"); for (int i = 0; i < BodyPart.COUNT; i++) b.append(i == 0 ? "" : ",").append(overkill[i]);
        b.append("|a:"); for (Aid a : aid) b.append(a.ordinal());
        b.append("|t:"); for (int i = 0; i < BodyPart.COUNT; i++) b.append(i == 0 ? "" : ",").append(aidTicks[i]);
        b.append("|d:"); for (int i = 0; i < BodyPart.COUNT; i++) b.append(i == 0 ? "" : ",").append(aidDone[i]);
        if (downedTicks >= 0) b.append("|k:").append(downedTicks);     // campo opcional: las instantáneas sin derribo no cambian
        return b.toString();
    }

    /**
     * Reconstruye un estado. Devuelve null si el texto es de una versión desconocida o es inválido o incoherente;
     * quien llama debe CONSERVAR el texto original (no se descarta ni se "repara" en silencio). Las instantáneas de la
     * versión 1 (sistema anterior) se migran: la vida se conserva en proporción y las partes perdidas siguen perdidas.
     */
    public static BodyState decode(String text, BodyBalance balance) {
        if (text == null) return null;
        try {
            String[] f = text.split("\\|", -1);
            int version = Integer.parseInt(f[0]);
            if (version == 1) return migrateV1(f, balance);
            if (version != SNAPSHOT_VERSION || (f.length != 7 && f.length != 8)) return null;
            BodyState s = new BodyState(balance);
            String[] h = field(f[1], "h:").split(",", -1);
            String l = field(f[2], "l:");
            String[] o = field(f[3], "o:").split(",", -1);
            String a = field(f[4], "a:");
            String[] t = field(f[5], "t:").split(",", -1);
            String[] d = field(f[6], "d:").split(",", -1);
            if (h.length != 8 || o.length != 8 || t.length != 8 || d.length != 8 || l.length() != 8 || a.length() != 8) return null;
            for (int i = 0; i < 8; i++) {
                BodyPart p = BodyPart.all()[i];
                double hv = Double.parseDouble(h[i]), ov = Double.parseDouble(o[i]);
                if (Double.isNaN(hv) || Double.isInfinite(hv) || hv < 0 || Double.isNaN(ov) || Double.isInfinite(ov) || ov < 0) return null;
                s.health[i] = Math.min(hv, balance.maxHealth(p));
                s.overkill[i] = ov;
                s.lost[i] = bit(l.charAt(i));
                int ak = a.charAt(i) - '0';
                if (ak < 0 || ak >= Aid.values().length) return null;
                s.aid[i] = Aid.values()[ak];
                s.aidTicks[i] = Integer.parseInt(t[i]); s.aidDone[i] = Integer.parseInt(d[i]);
                if (s.aidTicks[i] < 0 || s.aidDone[i] < 0 || s.aidTicks[i] > 10_000_000 || s.aidDone[i] > 1000) return null;
                if (s.lost[i] && (s.health[i] > 0 || s.aid[i] != Aid.NONE)) return null;
                if (p.isVital() && s.lost[i]) return null;
                if (p.isVital() && s.health[i] <= 0) return null;       // cabeza o torso a 0 = muerto: nunca se guarda
            }
            if (f.length == 8) {
                s.downedTicks = Integer.parseInt(field(f[7], "k:"));
                if (s.downedTicks < 0 || s.downedTicks > 100_000_000) return null;
            }
            for (BodyPart p : BodyPart.all()) if (p.isLeg() && s.lost[p.ordinal()] && !s.lost[p.footOfLeg().ordinal()]) return null;
            if (s.lost[BodyPart.ARM_L.ordinal()] && s.lost[BodyPart.ARM_R.ordinal()]) return null;   // estado fatal: nunca se guarda
            if (s.lost[BodyPart.LEG_L.ordinal()] && s.lost[BodyPart.LEG_R.ordinal()]) return null;
            return s;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static BodyState migrateV1(String[] f, BodyBalance balance) {
        if (f.length != 9) return null;
        String[] h = field(f[1], "h:").split(",", -1);
        String l = field(f[2], "l:");
        if (h.length != 8 || l.length() != 8) return null;
        BodyState s = new BodyState(balance);
        for (int i = 0; i < 8; i++) {
            BodyPart p = BodyPart.all()[i];
            double hv = Double.parseDouble(h[i]);
            if (Double.isNaN(hv) || Double.isInfinite(hv) || hv < 0) return null;
            s.lost[i] = bit(l.charAt(i));
            s.health[i] = s.lost[i] ? 0 : Math.min(balance.maxHealth(p), balance.maxHealth(p) * Math.min(1.0, hv / V1_MAX[i]));
            if (p.isVital() && (s.lost[i] || s.health[i] <= 0)) return null;
        }
        for (BodyPart p : BodyPart.all()) if (p.isLeg() && s.lost[p.ordinal()] && !s.lost[p.footOfLeg().ordinal()]) return null;
        if (s.lost[BodyPart.ARM_L.ordinal()] && s.lost[BodyPart.ARM_R.ordinal()]) return null;
        if (s.lost[BodyPart.LEG_L.ordinal()] && s.lost[BodyPart.LEG_R.ordinal()]) return null;
        return s;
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
    @Override public String toString() { return Arrays.toString(health) + " lost=" + Arrays.toString(lost); }
}
