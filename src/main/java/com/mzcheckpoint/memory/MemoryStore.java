package com.mzcheckpoint.memory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * One file per player ({@code <dir>/<uuid>.zcm}). Saves are atomic (temp file + move), so a crash while writing
 * can never leave half a file. A file that cannot be read is kept as {@code .corrupt} (one copy, overwritten) and
 * the player starts with an empty book instead of crashing.
 */
public final class MemoryStore {
    private final Path dir;

    public MemoryStore(Path dir) { this.dir = dir; }

    private Path file(UUID id) { return dir.resolve(id + ".zcm"); }

    public MemoryBook load(UUID id) {
        Path f = file(id);
        try {
            if (!Files.isRegularFile(f)) return new MemoryBook();
            MemoryBook b = MemoryCodec.read(new String(Files.readAllBytes(f), StandardCharsets.UTF_8));
            if (b != null) return b;
            quarantine(f);
        } catch (IOException | RuntimeException e) {
            System.out.println("[mzcheckpoint] memorias: no se pudo leer " + f.getFileName() + ": " + e);
            quarantine(f);
        }
        return new MemoryBook();
    }

    /** @return true if the file was written. Never throws. */
    public boolean save(UUID id, MemoryBook book) {
        try {
            Files.createDirectories(dir);
            Path f = file(id);
            Path tmp = dir.resolve(id + ".zcm.tmp");
            Files.write(tmp, MemoryCodec.write(book).getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
            }
            book.markClean();
            return true;
        } catch (IOException | RuntimeException e) {
            System.out.println("[mzcheckpoint] memorias: no se pudo guardar: " + e);
            return false;
        }
    }

    private void quarantine(Path f) {
        try {
            Files.move(f, dir.resolve(f.getFileName() + ".corrupt"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException ignored) {
        }
    }
}
