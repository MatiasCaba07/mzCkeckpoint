package com.mzcheckpoint.petelgeuse;

import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryService;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * La personalidad fuera de los ataques: Petelgeuse observa lo que hace el jugador y contesta con una frase, un gesto y a veces
 * sus manos. Un silencio minimo entre frases y otro por motivo evitan que se repita o hable encima de sus ataques.
 */
final class Banter {
    /** Gesto coordinado de las Manos Invisibles en reposo. */
    enum Gesture { NONE, WAVE, SHIELD, REACH_OUT, SPREAD }

    private enum Cue {
        SCENT(Integer.MAX_VALUE), HIDING(500), FAR(500), DRINKING(400), BLOCKING(500), LOW_HEALTH(700), STILL(600),
        HEAVY_HIT(240), HAND_BROKEN(300), PLAYER_STRUCK(360), EXPOSED(200), FALLEN(100), MUSING(420);
        final int cooldown;
        Cue(int cooldown) { this.cooldown = cooldown; }
    }

    /** Frases por motivo: una fila por fase (I controlado, II posesion, III locura). */
    private static final Map<Cue, String[][]> LINES = new EnumMap<>(Cue.class);
    static {
        put(Cue.SCENT, "Ese aroma... ¡estás impregnado del favor de la Bruja! ¿Quién eres tú?", "¡Hueles a la Bruja! ¡Más que cualquiera de mis Dedos!", "¡Ese olor! ¡Ese amor! ¡No te corresponde!");
        put(Cue.HIDING, "Esconderte... qué respuesta tan perezosa.", "¡No hay pared que detenga mis manos!", "¡Te huelo detrás de la roca! ¡Sal!");
        put(Cue.FAR, "Acércate. Apenas puedo ver tu diligencia desde aquí.", "¿Huyes? ¡Huir también es pereza!", "¡Ocho patas! ¿Cuántas tienes tú?");
        put(Cue.DRINKING, "¿Recuperas fuerzas? Adelante. Sé diligente.", "¡No te detengas a descansar!", "¡Come! ¡Bebe! ¡Nada de eso te hará rápido!");
        put(Cue.BLOCKING, "Un escudo. Qué fe tan frágil.", "¡Mis manos no preguntan por dónde pasar!", "¡Eso no detiene mis patas!");
        put(Cue.LOW_HEALTH, "Tiemblas. ¿Ya terminó tu devoción?", "¡Estás por caer! ¡Demuestra algo antes!", "¡Casi! ¡Casi! ¡Ríndete a la diligencia!");
        put(Cue.STILL, "Inmóvil... ¿También tú has caído en la pereza?", "¡Muévete! ¡La quietud es pecado!", "¡Quieto no! ¡Quieto eres presa!");
        put(Cue.HEAVY_HIT, "Ah... dolor. Qué prueba tan sincera.", "¡Sí! ¡Este dolor me confirma! ¡Más!", "¡Duele! ¡Duele! ¡Qué diligente es el dolor!");
        put(Cue.HAND_BROKEN, "¿Puedes... ver mis manos?", "¡Imposible! ¡Nadie toca mi Autoridad!", "¡Cortaste una mano! ¡Me quedan otras!");
        put(Cue.PLAYER_STRUCK, "¿Lo sentiste? No hace falta verlo.", "¡El cerebro... me tiembla de gozo!", "¡Atrapado! ¡Qué delicia!");
        put(Cue.EXPOSED, "Un momento... el cerebro... me tiembla...", "Este cuerpo... no me sigue el paso...", "No... todavía no... levántate...");
        put(Cue.FALLEN, "Qué final tan perezoso.", "¡Uno menos! ¡Sin diligencia no hay salvación!", "¡Caído! ¡Caído! ¡Caído!");
        put(Cue.MUSING, "El amor exige diligencia... y yo jamás he sido perezoso.", "Todo esto... todo, lo hago por amor.", "Mis dedos... ¿dónde están mis dedos...?");
    }

    private static void put(Cue c, String p1, String p2, String p3) { LINES.put(c, new String[][] {{p1}, {p2}, {p3}}); }

    private final Petelgeuse boss;
    private final Map<Cue, Integer> ready = new EnumMap<>(Cue.class);
    private final Set<UUID> smelled = new HashSet<>();
    private Set<UUID> present = new HashSet<>();
    private int quiet = 80, hidden, far, still, gestureTicks;
    private Gesture gesture = Gesture.NONE;
    private Vec3 lastPos = Vec3.ZERO;

    Banter(Petelgeuse boss) { this.boss = boss; }

    Gesture gesture() { return gestureTicks > 0 ? gesture : Gesture.NONE; }

    void gesture(Gesture g, int ticks) {
        gesture = g;
        gestureTicks = ticks;
    }

    void reset() {
        ready.clear();
        smelled.clear();
        present.clear();
        quiet = 80;
        hidden = far = still = gestureTicks = 0;
    }

    /** Cada tick del combate. busy = atacando o en una escena propia: entonces solo cuenta. */
    void tick(List<ServerPlayer> fighters, ServerPlayer target, boolean busy) {
        if (quiet > 0) quiet--;
        if (gestureTicks > 0) gestureTicks--;
        ready.replaceAll((c, t) -> t > 0 ? t - 1 : 0);
        Set<UUID> now = new HashSet<>();
        for (ServerPlayer p : fighters) now.add(p.getUUID());
        boolean someoneFell = false;
        for (UUID id : present) if (!now.contains(id)) {
            ServerPlayer p = boss.level().getServer().getPlayerList().getPlayer(id);
            someoneFell |= p != null && p.isDeadOrDying();
        }
        present = now;
        if (someoneFell && !fighters.isEmpty()) { gesture(Gesture.SPREAD, 50); speak(Cue.FALLEN, true); return; }
        if (target == null || boss.tickCount % 10 != 0) return;

        hidden = boss.hasLineOfSight(target) ? 0 : hidden + 10;
        far = boss.distanceToSqr(target) > 18 * 18 ? far + 10 : 0;
        still = target.position().distanceToSqr(lastPos) < 0.2 ? still + 10 : 0;
        lastPos = target.position();
        if (busy || quiet > 0) return;

        MemoryBook book = MemoryService.bookOf(target.getUUID());
        if (book != null && book.scent() > 200 && !smelled.contains(target.getUUID()) && speak(Cue.SCENT, false)) smelled.add(target.getUUID());
        else if (target.getHealth() < target.getMaxHealth() * 0.3f && speak(Cue.LOW_HEALTH, false)) gesture(Gesture.REACH_OUT, 60);
        else if (target.isBlocking() && speak(Cue.BLOCKING, false)) return;
        else if (target.isUsingItem() && target.getUseItem().has(DataComponents.CONSUMABLE) && speak(Cue.DRINKING, false)) gesture(Gesture.REACH_OUT, 40);
        else if (hidden >= 60 && speak(Cue.HIDING, false)) gesture(Gesture.WAVE, 60);
        else if (far >= 80 && speak(Cue.FAR, false)) gesture(Gesture.REACH_OUT, 50);
        else if (still >= 100 && speak(Cue.STILL, false)) return;
        else if (boss.getRandom().nextInt(12) == 0) speak(Cue.MUSING, false);
    }

    // ---- avisos de lo que acaba de pasar
    void heavyHit() { if (speak(Cue.HEAVY_HIT, false)) gesture(Gesture.SHIELD, 40); }
    void handBroken() { gesture(Gesture.SHIELD, 50); speak(Cue.HAND_BROKEN, false); }
    void playerStruck() { if (boss.getRandom().nextInt(3) == 0) speak(Cue.PLAYER_STRUCK, false); }
    void exposed() {
        gesture(Gesture.NONE, 0);
        speak(Cue.EXPOSED, true);
    }

    /** Cualquier frase suya (tambien las del guion del combate) deja un silencio: no se pisan los subtitulos. */
    void hush(int ticks) { quiet = Math.max(quiet, ticks); }
    boolean silent() { return quiet == 0; }

    /** Dice la frase si no esta en silencio (urgent lo ignora) y si ese motivo ya puede repetirse. */
    private boolean speak(Cue cue, boolean urgent) {
        if (!urgent && quiet > 0 || ready.getOrDefault(cue, 0) > 0) return false;
        ready.put(cue, cue.cooldown);
        quiet = 130;
        boss.perform(LINES.get(cue)[boss.phase() - 1][0], gestureAnim(cue), cue == Cue.HEAVY_HIT || cue == Cue.PLAYER_STRUCK || cue == Cue.FALLEN);
        return true;
    }

    /** El gesto del cuerpo que acompana cada motivo (la arana usa los suyos). */
    private String gestureAnim(Cue cue) {
        boolean spider = boss.isSpider();
        return switch (cue) {
            case SCENT, STILL -> spider ? "stare" : "neck_tilt";
            case HIDING, FAR, DRINKING -> "point";
            case HEAVY_HIT -> spider ? "" : "contort";
            case HAND_BROKEN, LOW_HEALTH, MUSING -> spider ? "command" : "bite_fingers";
            case PLAYER_STRUCK, FALLEN -> spider ? "command" : "laugh_soft";
            case BLOCKING -> spider ? "stare" : "talk";
            case EXPOSED -> "";
        };
    }
}
