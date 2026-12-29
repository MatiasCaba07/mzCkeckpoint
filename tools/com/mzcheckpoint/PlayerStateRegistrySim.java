package com.mzcheckpoint;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.ArrayList;

/** Pruebas de la API aditiva de PlayerStateRegistry (D2): informe de captura y restauración, y restauración parcial. */
public class PlayerStateRegistrySim {
    static int checks = 0;
    static void ok(boolean c, String m) { checks++; if (!c) throw new AssertionError("FALLA: " + m); }

    public static void main(String[] a) {
        PlayerStateRegistry<Map<String, String>> reg = new PlayerStateRegistry<>();
        List<String> order = new ArrayList<>();
        reg.register("body", p -> p.get("body"), (p, s) -> { p.put("body", s); order.add("body"); });
        reg.register("bolsa", p -> p.get("bolsa"), (p, s) -> { p.put("bolsa", s); order.add("bolsa"); });
        reg.register("rota", p -> { throw new IllegalStateException("x"); }, (p, s) -> { throw new IllegalStateException("y"); });
        reg.register("powers", p -> p.get("powers"), (p, s) -> { p.put("powers", s); order.add("powers"); });

        Map<String, String> pl = new HashMap<>(Map.of("body", "B1", "bolsa", "S1", "powers", "P1"));
        Set<String> failed = new HashSet<>();
        Map<String, Object> snap = reg.captureReporting(pl, (id, t) -> {}, failed);
        ok(snap.keySet().equals(Set.of("body", "bolsa", "powers")) && failed.equals(Set.of("rota")), "captura informa el participante que falló");
        // el comportamiento original no cambia
        ok(reg.capture(pl, (id, t) -> {}).keySet().equals(Set.of("body", "bolsa", "powers")), "capture original igual");

        pl.put("body", "B2"); pl.put("bolsa", "S2"); pl.put("powers", "P2");
        PlayerStateRegistry.Report r = reg.restoreReporting(pl, snap, (id, t) -> {});
        ok(r.restored().equals(Set.of("body", "bolsa", "powers")) && r.failed().equals(Set.of()) && r.missing().equals(Set.of("rota")) && !r.clean(), "informe: restaurados, y la faltante se informa");
        ok(pl.get("body").equals("B1") && pl.get("powers").equals("P1"), "se restauró de verdad");

        // solo algunos, sin tocar el resto
        pl.put("body", "B9"); pl.put("powers", "P9"); order.clear();
        r = reg.restoreOnly(pl, snap, Set.of("body"), (id, t) -> {});
        ok(r.restored().equals(Set.of("body")) && pl.get("body").equals("B1") && pl.get("powers").equals("P9") && order.equals(List.of("body")), "restoreOnly toca solo lo pedido");
        r = reg.restoreOnly(pl, snap, Set.of("body", "inexistente"), (id, t) -> {});
        ok(r.missing().equals(Set.of("inexistente")) && r.restored().equals(Set.of("body")), "id desconocido = faltante");

        // un participante que falla no detiene a los demás y se informa
        Map<String, Object> full = new HashMap<>(snap); full.put("rota", "z");
        List<String> errs = new ArrayList<>();
        r = reg.restoreReporting(pl, full, (id, t) -> errs.add(id));
        ok(r.failed().equals(Set.of("rota")) && r.restored().equals(Set.of("body", "bolsa", "powers")) && errs.equals(List.of("rota")), "fallo aislado e informado");
        // el restore original sigue ignorando en silencio lo que falta
        pl.put("body", "B7");
        reg.restore(pl, Map.of("bolsa", "S1"), (id, t) -> {});
        ok(pl.get("body").equals("B7"), "restore original: lo ausente no se toca");
        r = reg.restoreReporting(pl, null, (id, t) -> {});
        ok(r.restored().isEmpty() && r.missing().size() == 4, "snapshot nulo: todo faltante");

        System.out.println("PlayerStateRegistrySim: " + checks + " comprobaciones OK");
    }
}
