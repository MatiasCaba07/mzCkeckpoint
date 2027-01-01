package com.mzcheckpoint.body;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.mzcheckpoint.body.RestoreOutcome.*;

/** Pruebas del registro de suspensión (disco, reinicio, restauración interrumpida), de la clasificación de resultados y de los jugadores simulados. */
public class RestoreSim {
    static int checks = 0;
    static void ok(boolean c, String m) { checks++; if (!c) throw new AssertionError("FALLA: " + m); }

    static Map<Layer, Status> all(Status s) { Map<Layer, Status> m = new EnumMap<>(Layer.class); for (Layer l : Layer.values()) m.put(l, s); return m; }
    static final Verification GOOD = new Verification(true, true, true);

    public static void main(String[] a) throws IOException {
        Path tmp = Files.createTempDirectory("mzc_susp");
        BodyBalance bal = BodyBalance.defaults();
        BodyState healthy = new BodyState(bal);
        UUID id = UUID.randomUUID();

        // ---- registro en disco
        SuspensionStore st = new SuspensionStore(tmp);
        ok(st.read(id).status() == SuspensionStore.ReadStatus.AUSENTE, "sin registro");
        SuspensionRecord rec = new SuspensionRecord(SuspensionRecord.Phase.SUSPENDIDO, Scope.COMPLETO, healthy.encode(), "1|0", "datos|del\ncheckpoint ñ");
        ok(st.create(id, rec) == SuspensionStore.Write.CREADO, "creado");
        ok(st.create(id, new SuspensionRecord(SuspensionRecord.Phase.SUSPENDIDO, Scope.PERSONAL, "otro", "", "otro")) == SuspensionStore.Write.YA_EXISTE, "nunca se sobrescribe");
        SuspensionStore.ReadResult rr = new SuspensionStore(tmp).read(id);   // «reinicio»: almacén nuevo, mismo disco
        ok(rr.status() == SuspensionStore.ReadStatus.LEGIBLE && rr.record().checkpoint.equals("datos|del\ncheckpoint ñ") && rr.record().scope == Scope.COMPLETO && rr.record().body.equals(healthy.encode()), "sobrevive al reinicio con el contenido intacto");
        ok(!Files.exists(tmp.resolve(id.toString()).resolve("registro.txt.tmp")), "no queda archivo temporal");

        // SUSPENDIDO -> RESTAURANDO (conserva contenido)
        ok(st.markRestoring(id), "pasa a RESTAURANDO");
        rr = new SuspensionStore(tmp).read(id);
        ok(rr.record().phase == SuspensionRecord.Phase.RESTAURANDO && rr.record().checkpoint.equals("datos|del\ncheckpoint ñ"), "RESTAURANDO persiste tras un reinicio (restauración interrumpida se puede reanudar)");
        ok(st.markRestoring(id), "idempotente");

        // FALLIDA nunca borra; COMPLETA/DEGRADADA borran; no iniciada no borra
        Plan plan = RestoreOutcome.plan(Scope.COMPLETO, false, true, true, true, false);
        Classified fail = RestoreOutcome.classify(plan, true, all(Status.FALLIDA), GOOD, false);
        ok(fail.result() == Result.FALLIDA && fail.recordEffect() == RecordEffect.CONSERVAR_RESTAURANDO_REANUDAR, "FALLIDA iniciada se conserva y se reanuda");
        ok(!st.deleteVerified(id, fail) && st.read(id).status() == SuspensionStore.ReadStatus.LEGIBLE, "FALLIDA no borra");
        Classified notStarted = RestoreOutcome.classify(plan, false, all(Status.RESTAURADA), GOOD, false);
        ok(notStarted.result() == Result.FALLIDA && notStarted.recordEffect() == RecordEffect.CONSERVAR_FASE_ACTUAL && !st.deleteVerified(id, notStarted), "FALLIDA no iniciada: conserva la fase actual");
        ok(!st.deleteVerified(id, null), "sin resultado no se borra");
        Map<Layer, Status> good = all(Status.RESTAURADA);
        Classified done = RestoreOutcome.classify(plan, true, good, GOOD, false);
        ok(done.result() == Result.COMPLETA && done.omittedMask() == 0, "COMPLETA");
        ok((done.excludedMask() & (1 << Layer.ENTIDADES.ordinal())) != 0, "capa 5 siempre excluida");
        ok(st.deleteVerified(id, done) && st.read(id).status() == SuspensionStore.ReadStatus.AUSENTE, "COMPLETA borra el registro verificado");
        ok(new SuspensionStore(tmp).deleteVerified(id, done) && st.read(id).status() == SuspensionStore.ReadStatus.AUSENTE, "borrar es idempotente");

        // registro corrupto / cortado / de otro esquema: se conserva el archivo
        UUID bad = UUID.randomUUID();
        st.create(bad, rec);
        Path f = tmp.resolve(bad.toString()).resolve("registro.txt");
        String txt = Files.readString(f);
        for (String corrupto : new String[] {txt.substring(0, txt.length() / 2), txt.replace("schema=1", "schema=2"), txt.replace("SUSPENDIDO", "RESTAURANDO"), "basura", ""}) {
            Files.write(f, corrupto.getBytes(StandardCharsets.UTF_8));
            ok(st.read(bad).status() == SuspensionStore.ReadStatus.ILEGIBLE, "ilegible: " + (corrupto.length() > 15 ? corrupto.substring(0, 15) : corrupto));
            ok(Files.exists(f) && new String(Files.readAllBytes(f), StandardCharsets.UTF_8).equals(corrupto), "el archivo ilegible no se toca");
            ok(st.create(bad, rec) == SuspensionStore.Write.YA_EXISTE, "ilegible no se sobrescribe");
            ok(!st.markRestoring(bad), "ilegible no cambia de fase");
        }
        ok(!st.deleteIfHealed(bad, healthy) && Files.exists(f), "ilegible no se borra por cuerpo sano");

        // caso (a): ventana terminada con tratamiento y cuerpo sano
        UUID w = UUID.randomUUID(); st.create(w, rec);
        BodyState hurt = new BodyState(bal); hurt.damage(BodyPart.ARM_L, 6);
        ok(!st.deleteIfHealed(w, hurt), "en ventana: no se borra");
        hurt.emergencyTreatment(BodyPart.ARM_L);
        ok(st.deleteIfHealed(w, hurt), "tratado y sin pérdida: se borra el registro SUSPENDIDO");
        UUID r2 = UUID.randomUUID(); st.create(r2, rec); st.markRestoring(r2);
        ok(!st.deleteIfHealed(r2, healthy) && st.read(r2).status() == SuspensionStore.ReadStatus.LEGIBLE, "en RESTAURANDO no se borra por cuerpo sano");

        // ---- clasificación (tabla de §6.10 / §6.12.0)
        // omitida complementaria: hora y clima
        Map<Layer, Status> m = all(Status.RESTAURADA); m.put(Layer.ENTIDADES, Status.OMITIDA); m.put(Layer.HORA_CLIMA, Status.OMITIDA);
        Classified c = RestoreOutcome.classify(plan, true, m, GOOD, false);
        ok(c.result() == Result.DEGRADADA && c.recordEffect() == RecordEffect.BORRAR && (c.omittedMask() & (1 << Layer.HORA_CLIMA.ordinal())) != 0, "hora y clima omitida = DEGRADADA (decisión 36)");
        m = all(Status.RESTAURADA); m.put(Layer.BLOQUES, Status.FALLIDA);
        ok(RestoreOutcome.classify(plan, true, m, GOOD, false).result() == Result.FALLIDA, "bloques obligatorios no restaurados = FALLIDA");
        m = all(Status.RESTAURADA); m.put(Layer.CUERPO, Status.OMITIDA);
        ok(RestoreOutcome.classify(plan, true, m, GOOD, false).result() == Result.FALLIDA, "cuerpo obligatorio no restaurado = FALLIDA");
        ok(RestoreOutcome.classify(plan, true, all(Status.RESTAURADA), new Verification(false, true, true), false).result() == Result.FALLIDA, "cuerpo distinto del snapshot = FALLIDA");
        ok(RestoreOutcome.classify(plan, true, all(Status.RESTAURADA), new Verification(true, false, true), false).result() == Result.FALLIDA, "extremidad perdida = FALLIDA");
        ok(RestoreOutcome.classify(plan, true, all(Status.RESTAURADA), new Verification(true, true, false), false).result() == Result.FALLIDA, "jugador muerto = FALLIDA");
        ok(RestoreOutcome.classify(plan, true, all(Status.RESTAURADA), null, false).result() == Result.FALLIDA, "sin verificación = FALLIDA");
        ok(RestoreOutcome.classify(plan, true, null, GOOD, false).result() == Result.FALLIDA, "nada informado = FALLIDA");
        ok(Result.fromCode(0) == Result.COMPLETA && Result.fromCode(1) == Result.DEGRADADA && Result.fromCode(2) == Result.FALLIDA && Result.fromCode(9) == Result.FALLIDA && Result.fromCode(-1) == Result.FALLIDA, "código desconocido = FALLIDA");
        // sin diario por política: capa 4 excluida, no degrada
        Plan p2 = RestoreOutcome.plan(Scope.COMPLETO, false, true, false, false, false);
        ok(p2.roles().get(Layer.BLOQUES) == Role.EXCLUIDA, "sin diario por política: excluida");
        m = all(Status.RESTAURADA); m.put(Layer.BLOQUES, Status.OMITIDA);
        ok(RestoreOutcome.classify(p2, true, m, GOOD, false).result() == Result.COMPLETA, "excluida no degrada");
        // el diario debía existir y falta: omitida = DEGRADADA
        Plan p3 = RestoreOutcome.plan(Scope.COMPLETO, false, true, false, true, false);
        m = all(Status.RESTAURADA); m.put(Layer.BLOQUES, Status.OMITIDA);
        ok(RestoreOutcome.classify(p3, true, m, GOOD, false).result() == Result.DEGRADADA, "diario esperado ausente = DEGRADADA");
        // personal y compartido: solo posición y cuerpo
        Plan p4 = RestoreOutcome.plan(Scope.PERSONAL, true, false, false, false, false);
        m = new EnumMap<>(Layer.class); m.put(Layer.JUGADOR, Status.RESTAURADA); m.put(Layer.CUERPO, Status.RESTAURADA);
        ok(RestoreOutcome.classify(p4, true, m, GOOD, false).result() == Result.COMPLETA, "compartido: posición y cuerpo = COMPLETA");
        m.put(Layer.CUERPO, Status.FALLIDA);
        ok(RestoreOutcome.classify(p4, true, m, GOOD, false).result() == Result.FALLIDA, "compartido: cuerpo fallido = FALLIDA");
        // cambio de modo durante la restauración
        m = all(Status.RESTAURADA); m.put(Layer.BLOQUES, Status.OMITIDA); m.put(Layer.HORA_CLIMA, Status.OMITIDA);
        Classified cm = RestoreOutcome.classify(plan, true, m, GOOD, true);
        ok(cm.result() == Result.DEGRADADA && cm.recordEffect() == RecordEffect.BORRAR, "cambio de modo = DEGRADADA");
        m.put(Layer.CUERPO, Status.OMITIDA);
        ok(RestoreOutcome.classify(plan, true, m, GOOD, true).result() == Result.FALLIDA, "cambio de modo no excusa al cuerpo");

        // ---- jugadores simulados
        List<String> log = new ArrayList<>();
        UUID real1 = UUID.randomUUID(), real2 = UUID.randomUUID(), botId = UUID.randomUUID();
        SimulatedPlayers.Config cfg = SimulatedPlayers.parse(List.of("# bots", "name:Bot_1", "uuid:" + botId, "name:Jo*", "name:", "uuid:xyz", "bot", "", "tipo:x", "name:con espacio"));
        ok(cfg.names().equals(java.util.Set.of("Bot_1")) && cfg.uuids().equals(java.util.Set.of(botId)), "solo entradas exactas y válidas");
        ok(cfg.problems().size() == 6, "se informan las inválidas: " + cfg.problems());
        List<SimulatedPlayers.Candidate> on = List.of(
            new SimulatedPlayers.Candidate(real1, "Matias", false),
            new SimulatedPlayers.Candidate(botId, "Otro", false),
            new SimulatedPlayers.Candidate(real1, "Granja", true),      // FakePlayer con el UUID del dueño
            new SimulatedPlayers.Candidate(real2, "bot_1", false));     // distinto caso: NO coincide (exacto)
        List<SimulatedPlayers.Decision> ds = SimulatedPlayers.decide(cfg, on, log);
        ok(!ds.get(0).excluded() && ds.get(0).why() == SimulatedPlayers.Why.CUENTA, "jugador real cuenta");
        ok(ds.get(1).excluded() && ds.get(1).why() == SimulatedPlayers.Why.LISTA_EXACTA && ds.get(1).warnRealPlayer(), "lista exacta por UUID: excluido y con aviso");
        ok(ds.get(2).excluded() && ds.get(2).why() == SimulatedPlayers.Why.FAKE_PLAYER && !ds.get(2).warnRealPlayer(), "FakePlayer excluido sin aviso");
        ok(!ds.get(3).excluded(), "coincidencia exacta de nombre: «bot_1» no es «Bot_1»");
        ok(SimulatedPlayers.countedPlayers(ds) == 2, "cuentan 2");
        ok(log.size() == 2, "se registra a cada excluido: " + log);
        // salvaguardia: la lista no puede excluir a todos los reales
        log.clear();
        SimulatedPlayers.Config todos = SimulatedPlayers.parse(List.of("name:Matias"));
        ds = SimulatedPlayers.decide(todos, List.of(new SimulatedPlayers.Candidate(real1, "Matias", false), new SimulatedPlayers.Candidate(real2, "Granja", true)), log);
        ok(!ds.get(0).excluded() && ds.get(1).excluded() && SimulatedPlayers.countedPlayers(ds) == 1, "la lista que excluiría a todos los reales se ignora");
        ok(log.stream().anyMatch(s -> s.contains("TODOS")), "se registra el motivo");
        ds = SimulatedPlayers.decide(SimulatedPlayers.parse(null), List.of(), log);
        ok(ds.isEmpty(), "sin jugadores");
        List<String> muchos = new ArrayList<>(); for (int i = 0; i < 40; i++) muchos.add("name:Bot" + i);
        SimulatedPlayers.Config big = SimulatedPlayers.parse(muchos);
        ok(big.names().size() == SimulatedPlayers.MAX_ENTRIES && big.problems().size() == 8, "tope de entradas");

        System.out.println("RestoreSim: " + checks + " comprobaciones OK");
    }
}
