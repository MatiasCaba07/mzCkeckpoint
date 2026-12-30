package com.mzcheckpoint.campaign;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Properties;
import java.util.function.Function;

/** Lectura y escritura segura de los archivos de la campaña (sin clases de Minecraft). */
public final class ArcFiles {
    private ArcFiles() {}

    /** ABSENT: el archivo no existe. BLOCKED: existe (o no se sabe) y no se puede usar; nunca se sobrescribe. */
    public enum Status { ABSENT, OK, BLOCKED }

    public record Loaded<T>(Status status, T value, String error) {
        static <T> Loaded<T> absent() { return new Loaded<>(Status.ABSENT, null, null); }
        static <T> Loaded<T> ok(T value) { return new Loaded<>(Status.OK, value, null); }
        static <T> Loaded<T> blocked(String error) { return new Loaded<>(Status.BLOCKED, null, error); }
    }

    public static <T> Loaded<T> load(Path file, Function<Properties, T> parser) {
        try {
            // solo "no existe" cuenta como ausente: si no se puede saber, se bloquea
            if (Files.notExists(file)) return Loaded.absent();
            // Properties se queda en silencio con la última clave repetida: eso es un archivo inválido
            Properties p = new Properties() {
                @Override
                public synchronized Object put(Object key, Object value) {
                    if (containsKey(key)) throw new IllegalArgumentException("clave repetida: " + key);
                    return super.put(key, value);
                }
            };
            try (InputStream in = Files.newInputStream(file)) { p.load(in); }
            return Loaded.ok(parser.apply(p));
        } catch (IOException | RuntimeException e) {
            return Loaded.blocked(file.getFileName() + " ilegible o inválido (" + e + ")");
        }
    }

    /**
     * Escribe en un temporal, lo fuerza a disco y lo mueve sobre el destino de forma atómica. Si el sistema de archivos no
     * admite el movimiento atómico, lo mueve de forma normal y lo deja registrado. Si algo falla, el destino no se toca
     * (salvo lo que garantice el propio sistema en el movimiento no atómico).
     */
    public static void write(Path file, Properties p) throws IOException {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        p.store(bytes, "ZeroCheckpoint");
        Files.createDirectories(file.getParent());
        try {
            try (FileChannel out = FileChannel.open(tmp, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
                ByteBuffer data = ByteBuffer.wrap(bytes.toByteArray());
                while (data.hasRemaining()) out.write(data);
                out.force(true);
            }
            try {
                Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                System.out.println("[mzcheckpoint] el disco no admite movimiento atómico; guardado no atómico de " + file.getFileName());
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            try { Files.deleteIfExists(tmp); }
            catch (IOException e) { System.out.println("[mzcheckpoint] quedó un temporal: " + tmp); }
        }
    }
}
