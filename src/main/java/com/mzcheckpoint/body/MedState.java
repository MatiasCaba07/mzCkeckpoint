package com.mzcheckpoint.body;

import java.util.Random;

/**
 * Medicina de un jugador (lógica pura, sin Minecraft), portada del modelo de First Aid: dolor (agudo + crónico), retardo de analgésicos y morfina,
 * adicción con episodios de abstinencia, y adrenalina (intensidad de supresión, nivel 0-5, fatiga). Los efectos de poción (analgésico, morfina, regeneración,
 * absorción, etc.) los aplica {@code BodyService}; aquí solo se decide cuándo y con qué duración. Los números son los de First Aid.
 * Se serializa solo lo que debe sobrevivir a reconectar (adicción); el resto se rehace con los efectos activos del jugador.
 */
public final class MedState {
    // ---- constantes de First Aid
    public static final int PAINKILLER_DURATION = 4800, ADRENALINE_DURATION = 700, MORPHINE_RUSH = 200;
    public static final float PAIN_HARD_CAP = 1.85f;
    private static final float ACUTE_GAIN_PER_MISSING = 0.22f, ACUTE_GAIN_MAX = 0.95f, ACUTE_DECAY = 0.015f, ACUTE_FAST = 1.65f;
    private static final float ADDICTION_MAX = 100f;

    // ---- dolor
    public float acute, chronic;
    public int painLevel;
    private float lastMissing = -1;
    // ---- retardos pendientes (no sobreviven a reconectar: se pierden como los de First Aid sin sincronizar)
    public int pendingPainkiller, pendingMorphineDelay, pendingMorphineEffect;
    public boolean pendingMorphineMedical;
    // ---- adrenalina
    public float suppression;
    private int suppressionHold, decayTicker, encounterRecovery, exposure, fatigueLeft;
    private boolean fatiguePending, fatigueTriggered;
    public boolean threatNearby;
    // ---- adicción
    public float addiction;
    private int sinceOpioid;
    public int episodeFlags, episodeLeft, episodeCooldown, episodeCheck;
    public int pulseType, pulseTicks;   // 1 sube, 2 sube mucho, 3 baja

    public static final int EP_PAIN = 1, EP_DARK = 2, EP_NAUSEA = 4, EP_WEAK = 8, EP_SLOW = 16;

    // ======================================================================= dolor

    /** Intensidad crónica según las partes lesionadas (First Aid calculateChronicIntensity). */
    public static float chronicIntensity(BodyState b) {
        boolean injury = false; float max = 0, weighted = 0, weights = 0;
        for (BodyPart p : BodyPart.all()) {
            double maxH = b.maxHealth(p), cur = b.isLost(p) ? 0 : b.health(p);
            double missing = maxH - cur;
            if (missing <= 0) continue;
            injury = true;
            double ratio = missing / maxH;
            boolean vital = p == BodyPart.HEAD || p == BodyPart.TORSO;
            if (cur <= 0) ratio = vital ? 1.0 : 0.85;
            if (vital && ratio >= 0.55) ratio = Math.min(1.0, ratio + 0.15);
            double w = vital ? 1.35 : 1.0;
            max = Math.max(max, (float) ratio); weighted += ratio * w; weights += w;
        }
        if (!injury) return 0;
        float avg = weights <= 0 ? 0 : weighted / weights;
        float combined = Math.min(1f, max * 0.55f + avg * 0.45f);
        return Math.max(0f, Math.min(1f, (float) Math.pow(combined, 1.55) * 0.92f));
    }

    public static int levelOf(float effective, int fullyLost, float chronic, float acute) {
        if (effective <= 0 && fullyLost <= 0 && chronic <= 0 && acute <= 0) return 0;
        if (fullyLost >= 3 || effective > 0.82f) return 5;
        if (effective > 0.58f) return 4;
        if (effective > 0.36f) return 3;
        if (effective > 0.18f) return 2;
        return (effective > 0 || chronic > 0 || acute > 0) ? 1 : 0;
    }

    /** Registra dolor agudo por la vida que se perdió de golpe. */
    public void onInjury(float missingDelta) {
        if (missingDelta > 0) acute = Math.min(PAIN_HARD_CAP, acute + Math.min(ACUTE_GAIN_MAX, missingDelta * ACUTE_GAIN_PER_MISSING));
    }

    // ======================================================================= pedidos de uso

    public static int painkillerDelayTicks(BodyBalance b) { return (int) Math.round(b.painkillerDelaySeconds() * 20); }
    public static int morphineDelayTicks(BodyBalance b) { return (int) Math.round(b.morphineDelaySeconds() * 20); }
    public static int randMorphineDuration(Random r) { return r.nextInt(5) * 300 + 9000; }

    public float addictionNormalized() { return Math.max(0f, Math.min(1f, addiction / ADDICTION_MAX)); }

    /** Duración del efecto de morfina dada la duración de analgesia (la adicción la acorta). */
    public int morphineEffectDuration(int painDuration) {
        int pain = Math.max(1200, painDuration);
        float factor = 1f - addictionNormalized() * 0.6f;
        return Math.max(1800, Math.min(pain, Math.round(pain * factor)));
    }

    public void queuePainkiller(BodyBalance b) { pendingPainkiller = Math.max(pendingPainkiller, painkillerDelayTicks(b)); }

    public void queueMorphine(BodyBalance b, Random r) {
        pendingMorphineMedical = isMedicalUse();
        pendingMorphineDelay = Math.max(pendingMorphineDelay, morphineDelayTicks(b));
        pendingMorphineEffect = Math.max(pendingMorphineEffect, randMorphineDuration(r));
    }

    /** Uso médico = hay dolor de verdad (la adicción crece menos); recreativo = sin dolor (crece más). */
    public boolean isMedicalUse() { return painLevel >= 2; }

    /** Suma adicción por un uso de opioide. Devuelve el tipo de pulso (1, 2) para el aviso visual. */
    public void registerOpioidUse(boolean injection, boolean medical, BodyBalance b) {
        float gain = (float) (injection ? b.morphineInjectorAddiction() : b.morphineAddiction());
        gain *= medical ? 0.55f : 1.35f;
        float before = addiction;
        addiction = Math.min(ADDICTION_MAX, addiction + gain);
        sinceOpioid = 0;
        episodeCooldown = Math.max(episodeCooldown, 0);
        if (addiction > before) { pulseType = (addiction - before >= 12f) ? 2 : 1; pulseTicks = pulseType == 2 ? 300 : 300; }
    }

    // ======================================================================= adrenalina

    public static float combatCap(int maxLevel) {
        switch (Math.max(0, Math.min(5, maxLevel))) {
            case 0: return 0.19f; case 1: return 0.34f; case 2: return 0.49f; case 3: return 0.64f; case 4: return 0.79f; default: return 1.0f;
        }
    }

    public static int adrenalineLevelOf(float intensity) {
        if (intensity >= 0.8f) return 5;
        if (intensity >= 0.65f) return 4;
        if (intensity >= 0.5f) return 3;
        if (intensity >= 0.35f) return 2;
        return intensity >= 0.2f ? 1 : 0;
    }
    public int adrenalineLevel() { return adrenalineLevelOf(suppression); }

    /** Inyector: intensidad al máximo y se mantiene 300 ticks. */
    public void forceMaxSuppression() { suppression = 1f; suppressionHold = 300; decayTicker = 0; }

    private void gain(float strength, int hold, float sourceMult, float cap, float suppressionGainMult) {
        float s = Math.max(0.35f, Math.min(1.45f, strength));
        float base = Math.max(0.36f * suppressionGainMult, Math.min(0.62f * suppressionGainMult, (0.28f + s * 0.24f) * suppressionGainMult));
        if (suppression > cap) return;
        float grown = Math.max(0f, Math.min(1f, suppression + base * sourceMult * (1f - suppression)));
        suppression = Math.min(grown, cap);
        suppressionHold = Math.max(suppressionHold, hold);
        decayTicker = 0;
    }
    /** Un golpe propio: adrenalina por atacar. */
    public void onAttack(float strength, BodyBalance b) { gain(strength, 40, (float) b.adrenalineAttackGain(), combatCap(b.adrenalineMaxLevel()), 1f); }
    /** Un golpe que casi te da. */
    public void onNearMiss(float strength, BodyBalance b) { gain(strength, 80, 0.5f, combatCap(b.adrenalineMaxLevel()), 1f); }
    /** Daño recibido: baja un poco la intensidad. */
    public void onDamageTaken(float lost) {
        if (lost > 0) { suppression = Math.max(0f, suppression - Math.min(lost * 0.01f, 0.1f)); encounterRecovery = 40; }
    }
    /** Hostiles cerca: sube hasta un techo suave. */
    public void onThreat(int count, BodyBalance b) {
        if (count <= 0 || encounterRecovery > 0) return;
        int extra = Math.max(1, Math.min(6, count)) - 1;
        float base = (float) Math.max(0, Math.min(1, b.encounterBase()));
        float cap = combatCap(b.adrenalineMaxLevel());
        float ceiling = Math.min(Math.min(Math.max(base, 0.5f), base + extra * 0.06f), cap);
        if (suppression > ceiling) return;
        float g = (0.01f + extra * 0.004f) * (1f - suppression);
        float target = Math.min(ceiling, suppression + g);
        suppression = Math.max(suppression, Math.min(target, cap));
        if (suppression > 0) { suppressionHold = Math.max(suppressionHold, 40); decayTicker = 0; }
    }

    // ======================================================================= tick

    /** Qué debe hacer el servicio con los efectos de poción este tick. */
    public static final class Out {
        public boolean painkiller;                 // dar PAINKILLER por PAINKILLER_DURATION
        public int morphineTicks, morphinePain;    // dar MORPHINE/PAINKILLER/REGEN 500 (0 = nada)
        public int fatigueTicks;                   // dar oscuridad/náusea/fatiga/debilidad
        public boolean episodeStarted;
    }

    public Out tick(BodyState body, boolean painSuppressed, boolean sprinting, int fullyLostParts, BodyBalance bal, Random rnd) {
        Out out = new Out();
        // dolor
        float missing = 0;
        for (BodyPart p : BodyPart.all()) missing += (float) (body.maxHealth(p) - (body.isLost(p) ? 0 : body.health(p)));
        if (lastMissing >= 0 && missing > lastMissing) onInjury(missing - lastMissing);
        lastMissing = missing;
        if (acute > 0) acute = Math.max(0f, acute - ACUTE_DECAY * (acute > 1f ? ACUTE_FAST : 1f));
        chronic = chronicIntensity(body);
        if (sprinting && chronic >= 0.36f && !painSuppressed && acute < 0.5f) acute = Math.min(PAIN_HARD_CAP, acute + 0.08f / 20f);
        float effective = Math.min(PAIN_HARD_CAP, chronic + acute);
        painLevel = levelOf(effective, fullyLostParts, chronic, acute);
        // retardos
        if (pendingPainkiller > 0 && --pendingPainkiller == 0) out.painkiller = true;
        if (pendingMorphineDelay > 0 && --pendingMorphineDelay == 0 && pendingMorphineEffect > 0) {
            int pain = Math.max(1200, pendingMorphineEffect);
            out.morphinePain = pain; out.morphineTicks = Math.min(morphineEffectDuration(pain), pain);
            registerOpioidUse(false, pendingMorphineMedical, bal);
            pendingMorphineEffect = 0; pendingMorphineMedical = false;
        }
        // adrenalina
        if (encounterRecovery > 0) encounterRecovery--;
        if (bal.adrenalineFatigue()) {
            if (suppression > 0 && !fatigueTriggered) {
                exposure++;
                if (exposure >= bal.adrenalineFatigueThresholdSeconds() * 20) fatiguePending = true;
            }
        } else { exposure = 0; fatiguePending = false; fatigueTriggered = false; }
        if (suppressionHold > 300) suppressionHold = 300;
        if (suppressionHold > 0) { suppressionHold--; decayTicker = 0; }
        else if (suppression > 0) {
            if (++decayTicker >= 4) { decayTicker = 0; suppression = Math.max(0f, suppression - (threatNearby ? 0.006f : 0.015f)); }
        } else decayTicker = 0;
        if (suppression <= 0 && fatigueTriggered | !fatiguePending) { exposure = 0; fatiguePending = false; fatigueTriggered = false; }
        if (bal.adrenalineFatigue() && !fatigueTriggered && fatiguePending && suppression <= 0) {
            fatiguePending = false; fatigueTriggered = true;
            int d = (int) Math.min(600L, Math.round(exposure * bal.adrenalineFatigueRatio()));
            exposure = 0;
            if (d > 0) { fatigueLeft = Math.max(fatigueLeft, d); out.fatigueTicks = d; }
        }
        if (fatigueLeft > 0) { fatigueLeft--; out.fatigueTicks = Math.max(out.fatigueTicks, fatigueLeft); }
        // adicción
        tickAddiction(out, rnd);
        return out;
    }

    public int fatigueLeft() { return fatigueLeft; }

    private void tickAddiction(Out out, Random rnd) {
        if (pulseTicks > 0 && --pulseTicks == 0) pulseType = 0;
        sinceOpioid++;
        if (addiction > 0 && sinceOpioid > 2400 && sinceOpioid % 20 == 0) {
            float prev = addiction;
            addiction = Math.max(0f, addiction - (addiction < 30f ? 0.015f : 0.06f));
            if (addiction < prev) { pulseType = 3; pulseTicks = 160; }
        }
        float n = addictionNormalized();
        if (episodeLeft > 0) {
            if (--episodeLeft <= 0) { episodeFlags = 0; episodeCooldown = Math.round(lerp(n * n, 440f, 160f)); }
        } else if (episodeCooldown > 0) episodeCooldown--;
        else if (n < 0.25f) episodeCheck = 0;
        else if (episodeCheck > 0) episodeCheck--;
        else {
            float t = Math.max(0f, Math.min(1f, (n - 0.25f) / 0.75f));
            episodeCheck = Math.round(lerp(t * t, 280f, 60f));
            float chance = Math.max(0f, Math.min(0.88f, 0.05f + n * n * 0.8f));
            if (rnd.nextFloat() <= chance) startEpisode(n, rnd, out);
        }
    }

    private void startEpisode(float n, Random rnd, Out out) {
        int flags = EP_PAIN;
        int extra = extraSymptoms(n, rnd);
        int[] pool = {EP_DARK, EP_NAUSEA, EP_WEAK, EP_SLOW};
        for (int i = pool.length - 1; i > 0; i--) { int j = rnd.nextInt(i + 1); int t = pool[i]; pool[i] = pool[j]; pool[j] = t; }
        for (int i = 0; i < extra && i < pool.length; i++) flags |= pool[i];
        float secs = lerp(n, 28f, 110f) * (0.88f + rnd.nextFloat() * 0.24f);
        episodeFlags = flags; episodeLeft = Math.max(240, Math.round(secs * 20f));
        out.episodeStarted = true;
    }
    private static int extraSymptoms(float n, Random r) {
        if (n < 0.5f) return r.nextFloat() < 0.25f + Math.max(0f, Math.min(1f, (n - 0.25f) / 0.25f)) * 0.55f ? 1 : 0;
        if (n < 0.75f) return r.nextFloat() < 0.45f + Math.max(0f, Math.min(1f, (n - 0.5f) / 0.25f)) * 0.4f ? 2 : 1;
        float s = Math.max(0f, Math.min(1f, (n - 0.75f) / 0.25f));
        int c = 2;
        if (r.nextFloat() < 0.55f + s * 0.35f) c++;
        if (r.nextFloat() < s * 0.85f) c++;
        return Math.min(4, c);
    }
    private static float lerp(float t, float a, float b) { return a + (b - a) * t; }
    public boolean episodeActive() { return episodeLeft > 0; }
    public boolean hasFlag(int f) { return (episodeFlags & f) != 0; }
    /** Dolor que aporta la abstinencia (0-5). */
    public int addictionPainLevel() {
        if (!episodeActive()) return 0;
        float n = addictionNormalized();
        if (n < 0.25f) return 0;
        if (n < 0.5f) return n < 0.375f ? 1 : 2;
        if (n < 0.75f) return n < 0.625f ? 2 : 3;
        return n < 0.9f ? 4 : 5;
    }

    /** Muerte / vuelta por la muerte: se corta todo menos la adicción. */
    public void clearAcute() {
        acute = 0; pendingPainkiller = 0; pendingMorphineDelay = 0; pendingMorphineEffect = 0; suppression = 0; suppressionHold = 0;
        episodeFlags = 0; episodeLeft = 0; fatigueLeft = 0; pulseType = 0; pulseTicks = 0; lastMissing = -1;
    }

    public String encode() { return "m1|" + addiction; }
    public static MedState decode(String s) {
        MedState m = new MedState();
        if (s == null) return m;
        String[] p = s.split("\\|");
        if (p.length == 2 && p[0].equals("m1")) {
            try { float a = Float.parseFloat(p[1]); if (!Float.isNaN(a) && a >= 0 && a <= ADDICTION_MAX) m.addiction = a; } catch (NumberFormatException ignored) { }
        }
        return m;
    }
}
