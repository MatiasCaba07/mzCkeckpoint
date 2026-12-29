package com.mzcheckpoint.body;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Decide qué jugadores son simulados y no deben contarse (D1, P-A5.1 + P-A5.2). Sin heurísticas: solo (1) la instancia de
 * {@code FakePlayer} de Fabric API y (2) una lista de coincidencia EXACTA de UUID o de nombre. Salvaguardas: nada de comodines,
 * tope de entradas, y la lista nunca excluye a TODOS los jugadores reales conectados.
 */
public final class SimulatedPlayers {
    public static final int MAX_ENTRIES = 32;
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    public record Config(Set<UUID> uuids, Set<String> names, List<String> problems) {
        public boolean isEmpty() { return uuids.isEmpty() && names.isEmpty(); }
    }

    public record Candidate(UUID uuid, String name, boolean fakePlayerInstance) {}

    public enum Why { CUENTA, FAKE_PLAYER, LISTA_EXACTA }
    public record Decision(Candidate who, boolean excluded, Why why, boolean warnRealPlayer) {}

    /** Formato por línea: {@code uuid:<UUID>} o {@code name:<nombre>}; {@code #} comenta. Entradas inválidas se rechazan y se informan. */
    public static Config parse(List<String> lines) {
        Set<UUID> u = new HashSet<>(); Set<String> n = new HashSet<>(); List<String> bad = new ArrayList<>();
        if (lines != null) for (String raw : lines) {
            String t = raw == null ? "" : raw.trim();
            if (t.isEmpty() || t.startsWith("#")) continue;
            if (u.size() + n.size() >= MAX_ENTRIES) { bad.add("máximo " + MAX_ENTRIES + " entradas; se ignora \"" + t + "\""); continue; }
            int c = t.indexOf(':');
            if (c < 0) { bad.add("\"" + t + "\": falta el prefijo uuid: o name:"); continue; }
            String kind = t.substring(0, c).trim(), v = t.substring(c + 1).trim();
            if (kind.equals("uuid")) {
                try {
                    UUID id = UUID.fromString(v);
                    if (!id.toString().equalsIgnoreCase(v)) throw new IllegalArgumentException();
                    u.add(id);
                } catch (IllegalArgumentException e) { bad.add("\"" + t + "\": UUID inválido"); }
            } else if (kind.equals("name")) {
                if (!NAME.matcher(v).matches()) bad.add("\"" + t + "\": nombre inválido (solo letras, números y _; sin comodines)");
                else n.add(v);
            } else bad.add("\"" + t + "\": prefijo desconocido");
        }
        return new Config(u, n, bad);
    }

    /** Decide para todos los conectados a la vez (la salvaguardia depende del conjunto). */
    public static List<Decision> decide(Config cfg, List<Candidate> online, List<String> log) {
        List<Decision> out = new ArrayList<>();
        int realTotal = 0, realListed = 0;
        for (Candidate c : online) {
            if (c.fakePlayerInstance()) continue;
            realTotal++;
            if (listed(cfg, c)) realListed++;
        }
        boolean listVoid = realTotal > 0 && realListed == realTotal;
        if (listVoid) log.add("la lista de exclusión incluiría a TODOS los jugadores reales conectados: se ignora y se los cuenta");
        for (Candidate c : online) {
            if (c.fakePlayerInstance()) { out.add(new Decision(c, true, Why.FAKE_PLAYER, false)); log.add("excluido (FakePlayer): " + c.name() + " " + c.uuid()); continue; }
            if (!listVoid && listed(cfg, c)) {
                out.add(new Decision(c, true, Why.LISTA_EXACTA, true));
                log.add("excluido (lista exacta): " + c.name() + " " + c.uuid() + " — NO es un FakePlayer: se avisa al jugador");
                continue;
            }
            out.add(new Decision(c, false, Why.CUENTA, false));
        }
        return out;
    }

    public static int countedPlayers(List<Decision> ds) { int n = 0; for (Decision d : ds) if (!d.excluded()) n++; return n; }

    private static boolean listed(Config cfg, Candidate c) {
        return (c.uuid() != null && cfg.uuids().contains(c.uuid())) || (c.name() != null && cfg.names().contains(c.name()));
    }
}
