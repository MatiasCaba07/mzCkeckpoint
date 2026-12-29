package com.mzcheckpoint.body;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Clasificación de una restauración de Return by Death en COMPLETA / DEGRADADA / FALLIDA (DANO_LOCALIZADO_ETAPA1.md
 * §6.10 tabla de capas, §6.12.0). Lógica pura: el servidor informa qué pasó con cada capa y esta clase decide. No cambia la
 * semántica de Return by Death: solo clasifica.
 */
public final class RestoreOutcome {
    private RestoreOutcome() {}

    /** Capas (bit = ordinal). {@code ESTADOS_ADICIONALES} agrupa los demás participantes de PLAYER_STATE (powers, guiltywhip). */
    public enum Layer { JUGADOR, CUERPO, HORA_CLIMA, BLOQUES, ENTIDADES, ESTADOS_ADICIONALES }
    public enum Role { OBLIGATORIA, COMPLEMENTARIA, EXCLUIDA }
    public enum Scope { COMPLETO, PERSONAL }
    public enum Status { RESTAURADA, OMITIDA, FALLIDA }
    public enum Result { COMPLETA(0), DEGRADADA(1), FALLIDA(2);
        public final int code; Result(int c) { code = c; }
        /** Un valor desconocido se lee como FALLIDA: nunca como completa. */
        public static Result fromCode(int c) { for (Result r : values()) if (r.code == c) return r; return FALLIDA; }
    }
    /** Qué se hace con el registro de suspensión tras el resultado. */
    public enum RecordEffect { BORRAR, CONSERVAR_RESTAURANDO_REANUDAR, CONSERVAR_FASE_ACTUAL }

    /** Plan fijado AL INICIAR la restauración. */
    public record Plan(Scope scope, boolean sharedMode, Map<Layer, Role> roles, Map<Layer, String> exclusionReasons) {
        public boolean isShared() { return sharedMode; }
    }

    public record Verification(boolean bodyEqualsSnapshot, boolean noLostLimbs, boolean playerAlive) {
        public boolean ok() { return bodyEqualsSnapshot && noLostLimbs && playerAlive; }
    }

    public record Classified(Result result, boolean started, int restoredMask, int excludedMask, int omittedMask,
                             RecordEffect recordEffect, List<String> notes) {}

    /**
     * Arma el plan según la tabla de §6.10.
     * @param journalValid    hay diario válido e íntegro
     * @param journalExpected el diario debía existir (si falta o es ilegible, la capa 4 cuenta como omitida)
     * @param journalIncomplete el diario existe pero está incompleto (la capa 4 se restaura «a lo que haya»: complementaria)
     */
    public static Plan plan(Scope scope, boolean sharedMode, boolean exclusive, boolean journalValid, boolean journalExpected, boolean journalIncomplete) {
        Map<Layer, Role> r = new EnumMap<>(Layer.class);
        Map<Layer, String> why = new EnumMap<>(Layer.class);
        r.put(Layer.ENTIDADES, Role.EXCLUIDA); why.put(Layer.ENTIDADES, "FUERA_DE_ALCANCE_INICIAL");
        if (sharedMode || scope == Scope.PERSONAL || !exclusive) {
            // posición y cuerpo (la «posición» es parte de la capa 1)
            String m = sharedMode ? "MODO_COMPARTIDO" : "SIN_EXCLUSIVIDAD";
            r.put(Layer.JUGADOR, Role.OBLIGATORIA);
            r.put(Layer.CUERPO, Role.OBLIGATORIA);
            for (Layer l : new Layer[] {Layer.HORA_CLIMA, Layer.BLOQUES, Layer.ESTADOS_ADICIONALES}) { r.put(l, Role.EXCLUIDA); why.put(l, m); }
            return new Plan(scope, sharedMode, r, why);
        }
        r.put(Layer.JUGADOR, Role.OBLIGATORIA);
        r.put(Layer.CUERPO, Role.OBLIGATORIA);
        r.put(Layer.HORA_CLIMA, Role.COMPLEMENTARIA);
        r.put(Layer.ESTADOS_ADICIONALES, Role.COMPLEMENTARIA);
        if (journalValid) r.put(Layer.BLOQUES, Role.OBLIGATORIA);
        else if (journalIncomplete || journalExpected) r.put(Layer.BLOQUES, Role.COMPLEMENTARIA);   // falta lo esperado ⇒ se informa omitida ⇒ DEGRADADA
        else { r.put(Layer.BLOQUES, Role.EXCLUIDA); why.put(Layer.BLOQUES, "SIN_DIARIO_POR_POLITICA"); }
        return new Plan(scope, sharedMode, r, why);
    }

    /**
     * @param started          la restauración ya comenzó (se escribió RESTAURANDO o se creó el trabajo)
     * @param reported         estado informado de cada capa; una capa no informada se toma como OMITIDA
     * @param modeChangedToShared el mundo pasó a compartido durante la restauración (§6.11.3): lo que estaba en alcance y
     *                         no es de «posición y cuerpo» y no se restauró queda omitido ⇒ DEGRADADA
     */
    public static Classified classify(Plan plan, boolean started, Map<Layer, Status> reported, Verification v, boolean modeChangedToShared) {
        List<String> notes = new ArrayList<>();
        int restored = 0, excluded = 0, omitted = 0;
        boolean obligatoryFail = false, complementOmitted = false;
        for (Layer l : Layer.values()) {
            Role role = plan.roles().getOrDefault(l, Role.EXCLUIDA);
            Status st = reported == null ? null : reported.get(l);
            boolean done = st == Status.RESTAURADA;
            if (role == Role.EXCLUIDA) {
                excluded |= 1 << l.ordinal();
                notes.add(l + " excluida: " + plan.exclusionReasons().getOrDefault(l, "—"));
                continue;
            }
            if (done) { restored |= 1 << l.ordinal(); continue; }
            omitted |= 1 << l.ordinal();
            boolean obligatoryNow = role == Role.OBLIGATORIA;
            if (modeChangedToShared && l != Layer.JUGADOR && l != Layer.CUERPO) obligatoryNow = false;   // pasa a ser «omitida por la regla del modo»
            if (obligatoryNow) { obligatoryFail = true; notes.add(l + " obligatoria no restaurada (" + (st == null ? "sin informar" : st) + ")"); }
            else { complementOmitted = true; notes.add(l + " omitida (" + (st == null ? "sin informar" : st) + ")"); }
        }
        if (!started) {
            return new Classified(Result.FALLIDA, false, restored, excluded, omitted, RecordEffect.CONSERVAR_FASE_ACTUAL, add(notes, "restauración no iniciada"));
        }
        if (obligatoryFail || v == null || !v.ok()) {
            if (v != null && !v.ok()) notes.add("verificación no superada");
            else if (v == null) notes.add("sin verificación");
            return new Classified(Result.FALLIDA, true, restored, excluded, omitted, RecordEffect.CONSERVAR_RESTAURANDO_REANUDAR, notes);
        }
        if (complementOmitted || modeChangedToShared && omitted != 0) {
            return new Classified(Result.DEGRADADA, true, restored, excluded, omitted, RecordEffect.BORRAR, notes);
        }
        return new Classified(Result.COMPLETA, true, restored, excluded, 0, RecordEffect.BORRAR, notes);
    }

    private static List<String> add(List<String> l, String s) { l.add(s); return l; }
}
