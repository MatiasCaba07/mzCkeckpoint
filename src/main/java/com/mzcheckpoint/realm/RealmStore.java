package com.mzcheckpoint.realm;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/** One file per player ({@code <dir>/<uuid>.zcp}), atomic saves, unreadable files kept as {@code .corrupt}. */
public final class RealmStore {
    private final Path dir;
    public RealmStore(Path dir) { this.dir = dir; }
    private Path file(UUID id) { return dir.resolve(id + ".zcp"); }

    public RealmProgress load(UUID id) {
        Path f = file(id);
        try {
            if (!Files.isRegularFile(f)) return new RealmProgress();
            RealmProgress r = RealmProgress.read(new String(Files.readAllBytes(f), StandardCharsets.UTF_8));
            if (r != null) return r;
            quarantine(f);
        } catch (IOException | RuntimeException e) {
            System.out.println("[mzcheckpoint] santuario: no se pudo leer " + f.getFileName() + ": " + e);
            quarantine(f);
        }
        return new RealmProgress();
    }

    public boolean save(UUID id, RealmProgress p) {
        try {
            Files.createDirectories(dir);
            Path tmp = dir.resolve(id + ".zcp.tmp");
            Files.write(tmp, p.write().getBytes(StandardCharsets.UTF_8));
            try { Files.move(tmp, file(id), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp, file(id), StandardCopyOption.REPLACE_EXISTING); }
            p.markClean();
            return true;
        } catch (IOException | RuntimeException e) {
            System.out.println("[mzcheckpoint] santuario: no se pudo guardar: " + e);
            return false;
        }
    }

    private void quarantine(Path f) {
        try { Files.move(f, dir.resolve(f.getFileName() + ".corrupt"), StandardCopyOption.REPLACE_EXISTING); } catch (IOException | RuntimeException ignored) { }
    }
}
