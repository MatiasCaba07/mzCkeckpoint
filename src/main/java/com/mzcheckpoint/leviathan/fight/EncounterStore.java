package com.mzcheckpoint.leviathan.fight;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/**
 * Crash-safe storage of {@link EncounterState} (pure java.nio): tmp + fsync + atomic move, the previous VALID file becomes the .bak first.
 * load: main valid -> OK; else valid backup -> RECOVERED; nothing on disk -> FRESH; files present but invalid -> CORRUPT (kept as *.corrupt, a fresh state is used:
 * this state is only attack memory + bookkeeping, so a corrupt file must never block the fight; the entity owns the real phase).
 */
public final class EncounterStore {
    private EncounterStore() {}
    public enum Status { FRESH, OK, RECOVERED, CORRUPT }
    public record Loaded(Status status, EncounterState state) {}
    public static final String MAIN = "encounter.txt", BAK = "encounter.bak", TMP = "encounter.tmp";

    public static void save(Path dir, EncounterState s) throws IOException {
        Files.createDirectories(dir);
        Path main = dir.resolve(MAIN), bak = dir.resolve(BAK), tmp = dir.resolve(TMP);
        Files.write(tmp, s.encode().getBytes(StandardCharsets.UTF_8));
        try (FileChannel ch = FileChannel.open(tmp, StandardOpenOption.WRITE)) { ch.force(true); }
        if (Files.isRegularFile(main) && read(main) != null) { Path bt = dir.resolve("encounter.bak.tmp"); Files.copy(main, bt, StandardCopyOption.REPLACE_EXISTING); move(bt, bak); }
        move(tmp, main);
    }

    private static void move(Path from, Path to) throws IOException {
        try { Files.move(from, to, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        catch (AtomicMoveNotSupportedException e) { Files.move(from, to, StandardCopyOption.REPLACE_EXISTING); }
    }

    public static Loaded load(Path dir) {
        Path main = dir.resolve(MAIN), bak = dir.resolve(BAK);
        boolean mx = Files.exists(main), bx = Files.exists(bak);
        if (!mx && !bx) return new Loaded(Status.FRESH, new EncounterState());
        EncounterState m = mx ? read(main) : null;
        if (m != null) return new Loaded(Status.OK, m);
        EncounterState b = bx ? read(bak) : null;
        if (mx) keep(main);
        if (b != null) return new Loaded(Status.RECOVERED, b);
        if (bx) keep(bak);
        return new Loaded(Status.CORRUPT, new EncounterState());
    }

    private static EncounterState read(Path p) { try { return EncounterState.parseStrict(Files.readString(p, StandardCharsets.UTF_8)); } catch (IOException | RuntimeException e) { return null; } }
    private static void keep(Path p) { try { for (int i = 1; i < 100; i++) { Path q = p.resolveSibling(p.getFileName() + ".corrupt-" + i); if (!Files.exists(q)) { Files.copy(p, q); return; } } } catch (IOException ignored) { } }
}
