package com.mzcheckpoint.map;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import com.mzcheckpoint.leviathan.FinaleState;
import com.mzcheckpoint.leviathan.FinaleState.Step;
import com.mzcheckpoint.leviathan.FinaleStore;
import com.mzcheckpoint.leviathan.FinaleStore.Status;

/** Crash-safe persistence of the finale on real files (temp dir). */
final class StoreSim {
    static int ok, fail;
    static void check(boolean c, String w) { if (c) ok++; else { fail++; System.out.println("FALLO: " + w); } }
    static final UUID U1 = UUID.fromString("11111111-2222-3333-4444-555555555555"), U2 = UUID.fromString("66666666-7777-8888-9999-000000000000");

    static FinaleState at(Step t) {
        FinaleState s = new FinaleState();
        while (s.step() != t) { Step c = s.step(); if (c == Step.EYE) s.setEye(2); if (c == Step.EXIT) s.grantWedge(); if (c == Step.TREE) { s.placeWedge(); continue; } s.advance(Step.values()[c.ordinal() + 1]); }
        s.addMember(U1); s.addMember(U2);
        return s;
    }
    static void same(FinaleState a, FinaleState b, String w) { check(a.encode().equals(b.encode()), w + " (paso, ojo, valvulas, nucleo, cuña, participantes identicos)"); }

    static void run() {
        try {
            Path d = Files.createTempDirectory("finale");
            // fresh
            var r = FinaleStore.load(d); check(r.status() == Status.FRESH && r.state().step() == Step.NONE, "sin archivos = FRESH");

            // main valid; backup is refreshed on the second save
            FinaleState s = at(Step.INSIDE); for (int v = 0; v < 3; v++) for (int i = 0; i < 5; i++) s.hitValve(v); for (int i = 0; i < 10; i++) s.hitCore();
            FinaleStore.save(d, s);
            r = FinaleStore.load(d); check(r.status() == Status.OK, "archivo principal valido = OK"); same(s, r.state(), "ida y vuelta INSIDE con 3 valvulas y 10 golpes");
            check(!Files.exists(d.resolve(FinaleStore.BAK)), "primer guardado: aun no hay respaldo");
            s.hitCore(); FinaleStore.save(d, s);
            check(Files.exists(d.resolve(FinaleStore.BAK)) && FinaleStore.parseStrict(Files.readString(d.resolve(FinaleStore.BAK))) != null, "al reemplazar, el estado valido anterior queda como respaldo");
            check(FinaleStore.parseStrict(Files.readString(d.resolve(FinaleStore.BAK))).coreHits() == 10 && FinaleStore.load(d).state().coreHits() == 11, "respaldo = guardado anterior (10), principal = ultimo (11)");
            check(!Files.exists(d.resolve(FinaleStore.TMP)), "no quedan temporales");

            // main corrupt (several ways) + valid backup -> RECOVERED, step not advanced
            String good = Files.readString(d.resolve(FinaleStore.MAIN));
            String[] bad = {"", "basura", good.substring(0, good.length() / 2), good.replace("step=INSIDE", "step=FALL"), good.replace("core=11", "core=99"), good.replace("crc=", "crc=0"), good.substring(0, good.indexOf("members=")), good.replace("valves=5,5,5", "valves=5,5"), "\u0000\u0000\u0000"};
            for (int i = 0; i < bad.length; i++) {
                Files.writeString(d.resolve(FinaleStore.MAIN), bad[i]);
                r = FinaleStore.load(d);
                check(r.status() == Status.RECOVERED && r.state().step() == Step.INSIDE && r.state().coreHits() == 10 && r.state().members().size() == 2 && r.state().valvesDead() == 3, "principal corrupto (variante " + i + ") + respaldo valido = RECOVERED sin avanzar de paso, con valvulas y participantes");
                check(r.state().dirty(), "lo recuperado se reescribe en el siguiente guardado");
                Files.writeString(d.resolve(FinaleStore.MAIN), good);
            }
            check(Files.list(d).anyMatch(p -> p.getFileName().toString().startsWith("whale_finale.txt.corrupt-")), "el archivo corrupto se conserva como evidencia (*.corrupt-N)");

            // main absent + valid backup
            Files.delete(d.resolve(FinaleStore.MAIN));
            r = FinaleStore.load(d); check(r.status() == Status.RECOVERED && r.state().step() == Step.INSIDE, "principal ausente + respaldo valido = RECOVERED");
            FinaleStore.save(d, r.state()); r = FinaleStore.load(d); check(r.status() == Status.OK, "tras recuperar, el guardado vuelve a dejar un principal valido");

            // both corrupt -> LOCKED, never NONE/fresh, nothing deleted
            Files.writeString(d.resolve(FinaleStore.MAIN), "x=1"); Files.writeString(d.resolve(FinaleStore.BAK), "tambien malo");
            r = FinaleStore.load(d);
            check(r.status() == Status.LOCKED && r.note().contains("ERROR") && r.note().contains("MODO SEGURO"), "ambos corruptos = LOCKED con error claro (no NONE silencioso)");
            check(Files.exists(d.resolve(FinaleStore.MAIN)) && Files.exists(d.resolve(FinaleStore.BAK)), "en modo seguro los archivos originales no se borran");
            Files.delete(d.resolve(FinaleStore.MAIN)); r = FinaleStore.load(d);
            check(r.status() == Status.LOCKED, "principal ausente + respaldo corrupto = LOCKED (habia progreso)");
            Files.delete(d.resolve(FinaleStore.BAK)); Files.writeString(d.resolve(FinaleStore.MAIN), "{{{"); r = FinaleStore.load(d);
            check(r.status() == Status.LOCKED, "principal corrupto sin respaldo = LOCKED");
            // a corrupt main never overwrites a good backup on save
            Path d2 = Files.createTempDirectory("finale2");
            FinaleStore.save(d2, at(Step.TREE)); FinaleStore.save(d2, at(Step.OVERLOAD));          // main=OVERLOAD, bak=TREE
            Files.writeString(d2.resolve(FinaleStore.MAIN), "roto");
            FinaleStore.save(d2, at(Step.FALL));                                               // main corrupt: backup (TREE) must stay valid
            check(FinaleStore.parseStrict(Files.readString(d2.resolve(FinaleStore.BAK))).step() == Step.TREE, "un principal corrupto no pisa un respaldo valido");

            // restart at every late step, with the cuña state
            for (Step t : new Step[] {Step.INSIDE, Step.EXIT, Step.TREE, Step.OVERLOAD, Step.FALL, Step.DONE}) {
                Path dd = Files.createTempDirectory("fin_" + t);
                FinaleState x = at(t);
                FinaleStore.save(dd, x);
                var rr = FinaleStore.load(dd);
                check(rr.status() == Status.OK && rr.state().step() == t, "reinicio en " + t + ": mismo paso");
                same(x, rr.state(), "reinicio en " + t);
                if (t == Step.TREE) check(rr.state().wedge() == FinaleState.WEDGE_GIVEN && rr.state().wedgeUsable() && !rr.state().placeWedge() == false, "TREE: cuña disponible, se puede colocar una sola vez");
                if (t == Step.OVERLOAD || t == Step.FALL) check(rr.state().wedge() == FinaleState.WEDGE_PLACED && !rr.state().placeWedge() && !rr.state().grantWedge(), t + ": cuña ya colocada, no se duplica ni se vuelve a colocar");
                // crash right after writing the tmp file (before the move): the old main is still the truth
                Files.writeString(dd.resolve(FinaleStore.TMP), "a medias");
                check(FinaleStore.load(dd).status() == Status.OK, "tmp huerfano se ignora (" + t + ")");
            }
            // simulated crash while replacing: main intact + stale tmp
            // legacy v=1 file written by the previous delivery is still accepted
            Path d3 = Files.createTempDirectory("legacy"); FinaleState l = at(Step.OVERLOAD);
            Files.writeString(d3.resolve(FinaleStore.MAIN), l.encode());
            check(FinaleStore.load(d3).status() == Status.OK && FinaleStore.load(d3).state().encode().equals(l.encode()), "archivo valido de la entrega anterior (v=1, sin CRC) sigue funcionando");

            // out of range / incomplete / impossible combos are rejected, not clamped
            String[] invalid = {"v=1\nstep=INSIDE\neye=3\nwedge=0\ncore=99999\nbuilt=true\nvalves=5,5,5\nmembers=\n", "v=1\nstep=INSIDE\neye=3\nwedge=0\ncore=0\nbuilt=true\nvalves=-3,77,2\nmembers=\n",
                "v=1\nstep=INSIDE\neye=3\nwedge=0\ncore=0\nbuilt=true\nvalves=0,0,0\n", "v=1\nstep=WOUNDED\neye=3\nwedge=2\ncore=0\nbuilt=true\nvalves=0,0,0\nmembers=\n", "v=1\nstep=WOUNDED\neye=3\nwedge=0\ncore=24\nbuilt=true\nvalves=5,5,5\nmembers=\n",
                "v=1\nstep=NONE\neye=0\nwedge=0\ncore=0\nbuilt=maybe\nvalves=0,0,0\nmembers=\n", "v=1\nstep=INSIDE\neye=3\nwedge=0\ncore=3\nbuilt=true\nvalves=5,5,2\nmembers=\n", "v=1\nstep=QTE\neye=3\nwedge=1\ncore=24\nbuilt=true\nvalves=5,5,5\nmembers=\n",
                "v=1\nstep=EYE_HIT\neye=0\nwedge=0\ncore=0\nbuilt=false\nvalves=0,0,0\nmembers=\n", "v=1\nstep=EYE\neye=3\nwedge=0\ncore=0\nbuilt=false\nvalves=0,0,0\nmembers=no-es-uuid\n", "v=9\nstep=EYE\n", "v=1\nstep=EYE\nstep=FALL\n"};
            for (int i = 0; i < invalid.length; i++) check(FinaleStore.parseStrict(invalid[i]) == null, "invalido #" + i + " rechazado (fuera de rango / incompleto / combinacion imposible)");
            FinaleState big = new FinaleState(); big.advance(Step.EYE); for (int i = 0; i < 40; i++) big.addMember(UUID.randomUUID());
            check(FinaleStore.parseStrict(FinaleStore.seal(big)).members().size() == FinaleState.MAX_MEMBERS, "participantes acotados a " + FinaleState.MAX_MEMBERS + " y se conservan");
            // recovery never advances: the recovered state equals the backup's step even if the (lost) main was later
            Path d4 = Files.createTempDirectory("noadv"); FinaleStore.save(d4, at(Step.INSIDE)); FinaleStore.save(d4, at(Step.FALL)); Files.writeString(d4.resolve(FinaleStore.MAIN), "roto");
            check(FinaleStore.load(d4).state().step() == Step.INSIDE, "la recuperacion no avanza fases (vuelve al ultimo respaldo valido, nunca a uno mas nuevo inventado)");
        } catch (Exception e) { check(false, "excepcion en StoreSim: " + e); e.printStackTrace(); }
    }
}
