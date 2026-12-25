package com.mzcheckpoint.leviathan;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.zip.CRC32;

import com.mzcheckpoint.leviathan.FinaleState.Step;

/**
 * Crash-safe storage of the whale finale (pure java.nio, tested by FinaleSim).
 *  save: the previous VALID main file becomes whale_finale.bak (itself written atomically) BEFORE the main file is replaced (tmp + fsync + atomic move).
 *  load: strict validation (no clamping, no guessing): main valid -> OK; main absent AND backup absent -> FRESH (the finale never started: a file only exists once it did);
 *        main missing/corrupt + valid backup -> RECOVERED (same step as the backup; nothing advances); otherwise LOCKED (progress existed but cannot be trusted:
 *        the files are kept as *.corrupt-N, no fight is started, nothing is deleted; an admin restores a step with /zeroleviathan finale recuperar).
 * Files written here are v=2 with a CRC-32 line (a truncated file cannot pass); legacy v=1 files (no CRC) are still accepted if every field is valid.
 */
public final class FinaleStore {
    private FinaleStore() {}
    public enum Status { FRESH, OK, RECOVERED, LOCKED }
    public record Loaded(Status status, FinaleState state, String note) {}
    public static final String MAIN = "whale_finale.txt", BAK = "whale_finale.bak", TMP = "whale_finale.tmp";

    // ------------------------------------------------------------------ save
    public static String seal(FinaleState s) {
        String body = s.encode().replaceFirst("^v=1", "v=2");
        CRC32 c = new CRC32(); c.update(body.getBytes(StandardCharsets.UTF_8));
        return body + "crc=" + Long.toHexString(c.getValue()) + "\n";
    }

    public static void save(Path dir, FinaleState s) throws IOException {
        Files.createDirectories(dir);
        Path main = dir.resolve(MAIN), bak = dir.resolve(BAK), tmp = dir.resolve(TMP);
        byte[] data = seal(s).getBytes(StandardCharsets.UTF_8);
        Files.write(tmp, data);
        try (FileChannel ch = FileChannel.open(tmp, StandardOpenOption.WRITE)) { ch.force(true); }
        if (Files.isRegularFile(main)) {                                           // keep the last valid state before replacing it; a corrupt main never overwrites a good backup
            byte[] old = Files.readAllBytes(main);
            if (parseStrict(new String(old, StandardCharsets.UTF_8)) != null) {
                Path btmp = dir.resolve("whale_finale.bak.tmp");
                Files.write(btmp, old);
                move(btmp, bak);
            }
        }
        move(tmp, main);
    }
    private static void move(Path from, Path to) throws IOException {
        try { Files.move(from, to, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        catch (java.nio.file.AtomicMoveNotSupportedException e) { Files.move(from, to, StandardCopyOption.REPLACE_EXISTING); }
    }

    // ------------------------------------------------------------------ load
    public static Loaded load(Path dir) {
        Path main = dir.resolve(MAIN), bak = dir.resolve(BAK);
        boolean mainExists = Files.exists(main), bakExists = Files.exists(bak);
        FinaleState m = mainExists ? read(main) : null, b = bakExists ? read(bak) : null;
        if (m != null) return new Loaded(Status.OK, m, "estado leido de " + MAIN + " (paso " + m.step() + ")");
        if (!mainExists && !bakExists) return new Loaded(Status.FRESH, new FinaleState(), "sin progreso previo");
        quarantine(main, mainExists); quarantine(bak, bakExists && b == null);
        if (b != null) {
            b.markDirty();                                                         // rewrite the main file on the next save; the step is NOT advanced
            return new Loaded(Status.RECOVERED, b, "ERROR: " + MAIN + (mainExists ? " corrupto" : " ausente") + "; recuperado el respaldo valido (paso " + b.step() + ")");
        }
        return new Loaded(Status.LOCKED, new FinaleState(), "ERROR: " + MAIN + " y " + BAK + " no son validos; el final queda en MODO SEGURO (no se inicia ninguna pelea ni se borra nada). Archivos conservados como *.corrupt-N. Un admin puede usar /zeroleviathan finale recuperar <PASO>");
    }
    private static FinaleState read(Path p) {
        try { return parseStrict(Files.readString(p, StandardCharsets.UTF_8)); } catch (IOException | RuntimeException e) { return null; }
    }
    private static void quarantine(Path p, boolean doIt) {
        if (!doIt || !Files.exists(p)) return;
        try { for (int i = 1; i < 100; i++) { Path q = p.resolveSibling(p.getFileName() + ".corrupt-" + i); if (!Files.exists(q)) { Files.copy(p, q); return; } } } catch (IOException ignored) { }
    }

    // ------------------------------------------------------------------ strict parsing
    private static final List<String> KEYS = List.of("step", "eye", "wedge", "core", "built", "valves", "members");

    /** @return the state, or null if ANYTHING is wrong (unknown/missing key, bad number, out of range, impossible combination, bad CRC). */
    public static FinaleState parseStrict(String text) {
        if (text == null || text.isEmpty() || text.indexOf('\0') >= 0) return null;
        try {
            java.util.Map<String, String> kv = new java.util.HashMap<>();
            String[] lines = text.split("\n", -1);
            int bodyEnd = 0, pos = 0;
            for (String line : lines) {
                int next = pos + line.length() + 1;
                if (!line.isEmpty()) {
                    int i = line.indexOf('=');
                    if (i <= 0) return null;
                    String k = line.substring(0, i);
                    if (kv.putIfAbsent(k, line.substring(i + 1)) != null) return null;          // duplicate key
                    if (!k.equals("crc")) bodyEnd = Math.min(next, text.length());
                }
                pos = next;
            }
            String v = kv.get("v");
            if (v == null) return null;
            if (v.equals("2")) {
                String crc = kv.get("crc");
                if (crc == null || !text.endsWith("crc=" + crc + "\n") ) return null;
                CRC32 c = new CRC32(); c.update(text.substring(0, bodyEnd).getBytes(StandardCharsets.UTF_8));
                if (!Long.toHexString(c.getValue()).equals(crc)) return null;
            } else if (!v.equals("1")) return null;
            for (String k : KEYS) if (!kv.containsKey(k)) return null;                          // incomplete file
            Step step = FinaleState.stepOf(kv.get("step"));
            int eye = num(kv.get("eye"), 0, 3), wedge = num(kv.get("wedge"), 0, 2), core = num(kv.get("core"), 0, FinaleState.CORE_HITS);
            int roots = kv.containsKey("roots") ? num(kv.get("roots"), 0, FinaleState.ALL_ROOTS) : (step.ordinal() >= Step.OVERLOAD.ordinal() ? FinaleState.ALL_ROOTS : 0);       // optional: older files have none
            String bl = kv.get("built");
            if (!bl.equals("true") && !bl.equals("false")) return null;
            String[] vs = kv.get("valves").split(",", -1);
            if (vs.length != FinaleState.VALVES) return null;
            int[] valves = new int[FinaleState.VALVES];
            for (int i = 0; i < valves.length; i++) valves[i] = num(vs[i], 0, FinaleState.VALVE_HITS);
            List<UUID> members = new ArrayList<>();
            String ms = kv.get("members");
            if (!ms.isEmpty()) for (String m : ms.split(",", -1)) { UUID u = UUID.fromString(m); if (!m.equals(u.toString())) return null; members.add(u); }
            if (members.size() > FinaleState.MAX_MEMBERS) return null;
            // combinations that the state machine can never produce
            int o = step.ordinal();
            if (o < Step.INSIDE.ordinal() && (core > 0 || valves[0] + valves[1] + valves[2] > 0)) return null;
            if (core > 0 && (valves[0] < FinaleState.VALVE_HITS || valves[1] < FinaleState.VALVE_HITS || valves[2] < FinaleState.VALVE_HITS)) return null;   // core hit while sealed
            if (o < Step.EXIT.ordinal() && wedge != FinaleState.WEDGE_NONE) return null;
            if (o >= Step.OVERLOAD.ordinal() && wedge != FinaleState.WEDGE_PLACED) return null;
            if (o < Step.OVERLOAD.ordinal() && wedge == FinaleState.WEDGE_PLACED) return null;
            if (o != Step.TREE.ordinal() && o < Step.OVERLOAD.ordinal() && roots != 0) return null;
            if (o >= Step.OVERLOAD.ordinal() && roots != FinaleState.ALL_ROOTS) return null;
            if (o == Step.TREE.ordinal() && roots == FinaleState.ALL_ROOTS) return null;
            if (o < Step.EYE.ordinal() && eye != 0) return null;
            if (o >= Step.EYE_HIT.ordinal() && eye == 0) return null;
            if (o == Step.NONE.ordinal() && (!members.isEmpty() || !bl.equals("false"))) return null;
            return FinaleState.restore(step, eye, wedge, core, bl.equals("true"), valves, members, roots);
        } catch (RuntimeException e) { return null; }
    }
    private static int num(String s, int lo, int hi) {
        if (s == null || !s.matches("[0-9]{1,6}")) throw new IllegalArgumentException("numero");
        int v = Integer.parseInt(s);
        if (v < lo || v > hi) throw new IllegalArgumentException("rango");
        return v;
    }
}
