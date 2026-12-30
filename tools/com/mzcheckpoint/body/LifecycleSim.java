package com.mzcheckpoint.body;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import com.mzcheckpoint.body.RestoreOutcome.*;

/**
 * Recorrido completo con las clases puras: guardado, herida, ventana, pérdida, bolsa, registro en disco, muerte, reinicio del
 * servidor, restauración (completa y personal), restauración interrumpida y verificación. Modela la lógica que BodyService y
 * ZeroCheckpoint conectan a Minecraft; NO prueba ese código de conexión.
 */
public class LifecycleSim {
    static int checks = 0;
    static void ok(boolean c, String m) { checks++; if (!c) throw new AssertionError("FALLA: " + m); }
    static final ItemCodec<String> C = new ItemCodec<>() {
        public String encode(String i) { return "item/" + i; }
        public String decode(String t) { return t.startsWith("item/") ? t.substring(5) : null; }
    };
    static final BodyBalance B = BodyBalance.defaults();

    static class Player {
        final UUID id = UUID.randomUUID();
        BodyState body = new BodyState(B);
        Bag<String> bag = new Bag<>(C);
        List<String> inv = new ArrayList<>(List.of("espada", "grebas", "botas", "escudo"));
        List<String> log = new ArrayList<>();
    }
    record Cp(List<String> inv, String body, String bag) {}

    static class Server {
        final Path dir; SuspensionStore store; final Map<UUID, Cp> history = new HashMap<>();
        Server(Path d) { dir = d; store = new SuspensionStore(d); }
        boolean save(Player p) {
            boolean susp = store.read(p.id).status() != SuspensionStore.ReadStatus.AUSENTE;
            if (!BodyGate.canSave(p.body, susp)) return false;
            history.put(p.id, new Cp(new ArrayList<>(p.inv), p.body.encode(), p.bag.encode()));
            return true;
        }
        void tick(Player p, int n) {
            for (int i = 0; i < n; i++) {
                p.body.tick();
                if (i % 10 == 0) maintain(p);
            }
        }
        /** Como BodyService: se simula el golpe en una copia; si destruiría un miembro, el registro se escribe ANTES; si no se pudo, la pérdida se retiene. */
        void hit(Player p, BodyPart part, double amount) {
            List<BodyEvent> sim = new ArrayList<>();
            p.body.copy().hit(part, amount, 0, true, true, sim);
            boolean loss = sim.stream().anyMatch(e -> e.type() == BodyEvent.Type.LOSS_CONFIRMED);
            boolean allow = true;
            if (loss) { openRecord(p); allow = store.read(p.id).status() == SuspensionStore.ReadStatus.LEGIBLE; }
            p.body.hit(part, amount, 0, true, allow, new ArrayList<>());
        }
        void openRecord(Player p) {
            Cp c = history.get(p.id);
            if (c == null) return;
            store.create(p.id, new SuspensionRecord(SuspensionRecord.Phase.SUSPENDIDO, Scope.PERSONAL, c.body(), c.bag(), "punto"));
        }
        void maintain(Player p) {
            ArmorPolicy.Locked l = ArmorPolicy.locked(p.body, BodyPart.ARM_L);
            String[][] map = {{"escudo", "OFFHAND_ARM_LOSS"}, {"grebas", "ARMOR_LEGGINGS"}, {"botas", "ARMOR_BOOTS"}};
            for (String[] m : map) {
                BagSource src = BagSource.valueOf(m[1]);
                if (l.has(src) && p.inv.contains(m[0]) && p.bag.deposit(src, m[0])) p.inv.remove(m[0]);
            }
            p.bag.deliver(s -> ArmorPolicy.releasable(s, l), it -> { p.inv.add(it); return true; }, p.log::add);
        }
        /** Muerte: individual completo (COMPLETO) o personal (tras reinicio). */
        Classified die(Player p, boolean full, boolean crashBeforeVerify) {
            SuspensionStore.ReadResult r = store.read(p.id);
            if (r.status() == SuspensionStore.ReadStatus.LEGIBLE && r.record().phase == SuspensionRecord.Phase.SUSPENDIDO) store.markRestoring(p.id);
            if (crashBeforeVerify) return null;
            return restore(p, full);
        }
        Classified restore(Player p, boolean full) {
            Cp c = history.get(p.id);
            SuspensionRecord rec = store.read(p.id).record();
            String bodyText = full ? c.body() : rec.body;
            BodyState restored = BodyState.decode(bodyText, B);
            boolean bodyOk = restored != null;
            if (bodyOk) p.body = restored;
            if (full) { p.inv = new ArrayList<>(c.inv()); p.bag = Bag.decode(c.bag(), C, p.log::add); }   // inventario y bolsa del mismo instante
            // personal: inventario y bolsa actuales no se tocan
            boolean started = rec != null && rec.phase == SuspensionRecord.Phase.RESTAURANDO;
            Plan plan = RestoreOutcome.plan(full ? Scope.COMPLETO : Scope.PERSONAL, !full, full, true, true, false);
            Map<Layer, Status> rep = new EnumMap<>(Layer.class);
            for (Layer l : Layer.values()) rep.put(l, Status.RESTAURADA);
            Verification v = new Verification(bodyOk, !p.body.anyLost(), true);
            Classified out = RestoreOutcome.classify(plan, started, rep, v, false);
            store.deleteVerified(p.id, out);
            maintain(p);
            return out;
        }
        Server restart() { return new Server(dir); }   // la memoria (historial) se pierde; el disco se conserva
    }

    static int count(Player p, String it) { int n = 0; for (String s : p.inv) if (s.equals(it)) n++; for (BagSource s : BagSource.values()) if (it.equals(p.bag.peek(s))) n++; return n; }
    static void allOnce(Player p, String m) { for (String it : List.of("espada", "grebas", "botas", "escudo")) ok(count(p, it) == 1, m + ": " + it + " existe una sola vez (" + count(p, it) + ")"); }

    public static void main(String[] a) throws IOException {
        // A) lesión posterior al checkpoint, pérdida de pierna, muerte sin reinicio: restauración COMPLETA
        Server s = new Server(Files.createTempDirectory("mzc_life"));
        Player p = new Player();
        ok(s.save(p), "guarda sano");
        s.hit(p, BodyPart.LEG_L, 100);
        ok(s.store.read(p.id).status() == SuspensionStore.ReadStatus.LEGIBLE, "el registro existe ANTES de confirmar la pérdida");
        ok(p.body.isLost(BodyPart.LEG_L), "la pierna se destruyó");
        ok(!s.save(p), "con el miembro perdido no guarda");
        s.tick(p, 40);
        ok(p.body.isLost(BodyPart.LEG_L) && p.body.isLost(BodyPart.FOOT_L), "pierna y pie perdidos");
        s.tick(p, 20);
        ok(p.bag.contains(BagSource.ARMOR_LEGGINGS) && p.bag.contains(BagSource.ARMOR_BOOTS) && !p.inv.contains("grebas"), "grebas y botas pasaron a la bolsa");
        allOnce(p, "con la pierna perdida");
        Cp last = s.history.get(p.id);
        ok(!s.save(p) && s.history.get(p.id) == last, "no se sobrescribe el último punto válido");
        s.tick(p, 400);
        ok(!s.save(p) && s.history.get(p.id) == last, "ni pasado el tiempo, mientras el miembro siga perdido");
        Classified out = s.die(p, true, false);
        ok(out.result() == Result.COMPLETA && s.store.read(p.id).status() == SuspensionStore.ReadStatus.AUSENTE, "COMPLETA y registro borrado");
        ok(!p.body.anyLost() && p.body.healthFraction() == 1.0, "cuerpo exacto del checkpoint");
        allOnce(p, "tras restaurar");
        ok(p.inv.contains("grebas") && p.bag.isEmpty(), "las lesiones posteriores se revirtieron");
        ok(s.save(p), "tras verificar, el guardado se reanuda");

        // B) reinicio del servidor entre la pérdida y la muerte: retorno PERSONAL, sin tocar el inventario
        s = new Server(Files.createTempDirectory("mzc_life")); p = new Player();
        s.save(p); s.hit(p, BodyPart.FOOT_R, 100); s.tick(p, 40); s.tick(p, 20);
        ok(p.body.isLost(BodyPart.FOOT_R) && p.bag.contains(BagSource.ARMOR_BOOTS), "pie perdido, botas en la bolsa");
        s = s.restart();
        ok(s.store.read(p.id).status() == SuspensionStore.ReadStatus.LEGIBLE && s.history.isEmpty(), "el registro sobrevive al reinicio; el historial no");
        ok(!s.save(p), "tras el reinicio el guardado sigue cerrado");
        out = s.die(p, false, false);
        ok(out.result() == Result.COMPLETA && s.store.read(p.id).status() == SuspensionStore.ReadStatus.AUSENTE, "personal verificado y registro borrado");
        ok(!p.body.anyLost(), "cuerpo sano");
        allOnce(p, "tras el retorno personal (sin tocar el inventario)");
        ok(p.inv.contains("botas") && p.bag.isEmpty(), "las botas volvieron a su dueño al recuperar el pie");

        // C) restauración interrumpida: muere, el servidor cae antes de verificar, reinicio, se reanuda
        s = new Server(Files.createTempDirectory("mzc_life")); p = new Player();
        s.save(p); s.hit(p, BodyPart.ARM_L, 100); s.tick(p, 40); s.tick(p, 20);
        ok(p.body.isLost(BodyPart.ARM_L) && p.bag.contains(BagSource.OFFHAND_ARM_LOSS), "brazo perdido, escudo en la bolsa");
        ok(s.die(p, false, true) == null, "caída antes de verificar");
        ok(s.store.read(p.id).record().phase == SuspensionRecord.Phase.RESTAURANDO, "quedó en RESTAURANDO en disco");
        s = s.restart();
        ok(s.store.read(p.id).record().phase == SuspensionRecord.Phase.RESTAURANDO, "tras el reinicio sigue en RESTAURANDO");
        out = s.restore(p, false);
        ok(out.result() == Result.COMPLETA && out.started() && s.store.read(p.id).status() == SuspensionStore.ReadStatus.AUSENTE, "se reanuda y se verifica");
        allOnce(p, "tras reanudar");

        // D) registro corrupto: el guardado sigue cerrado y el archivo no se toca
        s = new Server(Files.createTempDirectory("mzc_life")); p = new Player();
        s.save(p); s.hit(p, BodyPart.ARM_R, 100);
        Path f = s.dir.resolve(p.id.toString()).resolve("registro.txt");
        Files.writeString(f, "basura");
        s.tick(p, 5);
        ok(s.store.read(p.id).status() == SuspensionStore.ReadStatus.ILEGIBLE && !s.save(p), "ilegible: guardado cerrado");
        ok(Files.readString(f).equals("basura"), "el archivo ilegible no se modifica");

        // E) daño que no destruye (cabe en la parte): sin pérdida, sin registro, el guardado sigue abierto
        s = new Server(Files.createTempDirectory("mzc_life")); p = new Player();
        s.save(p); s.hit(p, BodyPart.ARM_R, 5);
        ok(!p.body.isLost(BodyPart.ARM_R) && p.body.isDisabled(BodyPart.ARM_R), "brazo inutilizado pero no perdido");
        ok(s.store.read(p.id).status() == SuspensionStore.ReadStatus.AUSENTE, "no se creó registro");
        ok(s.save(p), "el guardado sigue abierto");
        p.body.startAid(BodyPart.ARM_R, BodyState.Aid.BANDAGE);
        s.tick(p, 20 * 18 * 4 + 5);
        ok(p.body.healthFraction() == 1.0 || p.body.fraction(BodyPart.ARM_R) > 0, "la venda cura el brazo");

        // F) si el registro no se puede escribir, la pérdida se retiene (queda inutilizada, no destruida)
        s = new Server(Files.createTempDirectory("mzc_life")); p = new Player();
        s.save(p);
        Files.createDirectories(s.dir.resolve(p.id.toString()).resolve("registro.txt"));   // un directorio en lugar del archivo: la escritura falla
        s.hit(p, BodyPart.ARM_L, 100);
        ok(!p.body.isLost(BodyPart.ARM_L) && p.body.isDisabled(BodyPart.ARM_L), "sin registro la pérdida no se confirma");

        // G) varios jugadores con cuerpos independientes
        Player x = new Player(), y = new Player();
        s = new Server(Files.createTempDirectory("mzc_life"));
        s.save(x); s.save(y);
        s.hit(x, BodyPart.ARM_L, 100); s.tick(x, 40);
        ok(x.body.isLost(BodyPart.ARM_L) && !y.body.anyLost() && s.save(y) && !s.save(x), "el cuerpo de un jugador no afecta al otro ni a su guardado");

        System.out.println("LifecycleSim: " + checks + " comprobaciones OK");
    }
}
