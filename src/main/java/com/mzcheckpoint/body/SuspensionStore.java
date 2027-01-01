package com.mzcheckpoint.body;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

/**
 * Almacén en disco de los registros de suspensión: {@code <raíz>/<uuid>/registro.txt}. Escritura atómica (archivo temporal,
 * sincronización y renombrado). Reglas (§6.10): nunca se sobrescribe un registro existente con otro; un registro ilegible se
 * conserva sin tocarlo; solo se borra con una verificación del servidor (COMPLETA o DEGRADADA) o con cuerpo sano en SUSPENDIDO.
 */
public final class SuspensionStore {
    public static final String FILE = "registro.txt";

    public enum ReadStatus { AUSENTE, LEGIBLE, ILEGIBLE }
    public record ReadResult(ReadStatus status, SuspensionRecord record) {}
    public enum Write { CREADO, YA_EXISTE, ERROR }

    private final Path root;

    public SuspensionStore(Path root) { this.root = root; }

    private Path dir(UUID id) { return root.resolve(id.toString()); }
    private Path file(UUID id) { return dir(id).resolve(FILE); }

    public ReadResult read(UUID id) {
        Path f = file(id);
        if (!Files.exists(f)) return new ReadResult(ReadStatus.AUSENTE, null);
        try {
            SuspensionRecord r = SuspensionRecord.fromText(new String(Files.readAllBytes(f), StandardCharsets.UTF_8));
            return r == null ? new ReadResult(ReadStatus.ILEGIBLE, null) : new ReadResult(ReadStatus.LEGIBLE, r);
        } catch (IOException | RuntimeException e) {
            return new ReadResult(ReadStatus.ILEGIBLE, null);
        }
    }

    /** Crea el registro. Si ya existe (legible o no) NO lo toca. Debe llamarse ANTES de confirmar la pérdida. */
    public Write create(UUID id, SuspensionRecord r) {
        if (Files.exists(file(id))) return Write.YA_EXISTE;
        return writeAtomic(id, r) ? Write.CREADO : Write.ERROR;
    }

    /** SUSPENDIDO → RESTAURANDO conservando el contenido. Solo sobre un registro legible. */
    public boolean markRestoring(UUID id) {
        ReadResult rr = read(id);
        if (rr.status() != ReadStatus.LEGIBLE) return false;
        if (rr.record().phase == SuspensionRecord.Phase.RESTAURANDO) return true;
        return writeAtomic(id, rr.record().withPhase(SuspensionRecord.Phase.RESTAURANDO));
    }

    /** Borrado tras una verificación del servidor. FALLIDA nunca borra. */
    public boolean deleteVerified(UUID id, RestoreOutcome.Classified outcome) {
        if (outcome == null || !outcome.started() || outcome.recordEffect() != RestoreOutcome.RecordEffect.BORRAR) return false;
        if (outcome.result() != RestoreOutcome.Result.COMPLETA && outcome.result() != RestoreOutcome.Result.DEGRADADA) return false;
        return delete(id);
    }

    /** Caso (a): la ventana terminó con tratamiento de emergencia, sigue en SUSPENDIDO y el cuerpo está sano. */
    public boolean deleteIfHealed(UUID id, BodyState current) {
        ReadResult rr = read(id);
        if (rr.status() != ReadStatus.LEGIBLE || rr.record().phase != SuspensionRecord.Phase.SUSPENDIDO) return false;
        if (current.anyLost() || current.anyWindow() || current.isDead()) return false;
        return delete(id);
    }

    private boolean delete(UUID id) {
        try {
            Files.deleteIfExists(file(id));
            try { Files.deleteIfExists(dir(id)); } catch (IOException ignored) { /* contiene otros archivos (diario): se deja */ }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private boolean writeAtomic(UUID id, SuspensionRecord r) {
        try {
            Files.createDirectories(dir(id));
            Path tmp = dir(id).resolve(FILE + ".tmp");
            byte[] data = r.toText().getBytes(StandardCharsets.UTF_8);
            try (FileChannel ch = FileChannel.open(tmp, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
                ch.write(ByteBuffer.wrap(data));
                ch.force(true);
            }
            try { Files.move(tmp, file(id), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp, file(id), StandardCopyOption.REPLACE_EXISTING); }
            try (FileChannel d = FileChannel.open(dir(id), StandardOpenOption.READ)) { d.force(true); } catch (IOException | UnsupportedOperationException ignored) { /* no todos los sistemas permiten sincronizar carpetas */ }
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
