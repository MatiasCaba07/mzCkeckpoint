package com.mzcheckpoint.map;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/**
 * Base world package tool (no Minecraft needed).
 *   pack    "<REZERO MAP folder>" <paquete.zip>        builds the separate world package (no player data)
 *   install <paquete.zip> "<saves or server folder>" "<world name>"   creates an independent copy; never overwrites
 */
public final class WorldInstaller {
    static final String MARKER = "mzcheckpoint/template.json";
    static final Set<String> SKIP = Set.of("playerdata", "advancements", "stats", "forcedchunks.dat", "session.lock", "uid.dat", "mzcheckpoint");

    public static void main(String[] a) throws Exception {
        if (a.length == 3 && a[0].equals("pack")) pack(Paths.get(a[1]), Paths.get(a[2]));
        else if (a.length == 4 && a[0].equals("install")) install(Paths.get(a[1]), Paths.get(a[2]), a[3]);
        else { System.out.println("Uso: pack <carpeta mapa> <zip> | install <zip> <carpeta saves> <nombre>"); System.exit(2); }
    }

    static boolean skipped(String rel) {
        String top = rel.contains("/") ? rel.substring(0, rel.indexOf('/')) : rel;
        return SKIP.contains(top) || top.endsWith(".lock");
    }

    /** level.dat without the stored player (so no player file is shared between worlds) and with the new name. */
    static byte[] cleanLevel(byte[] gz, String name) throws IOException {
        byte[] raw = new GZIPInputStream(new ByteArrayInputStream(gz)).readAllBytes();
        var root = Nbt.read(raw);
        var data = Nbt.compound(root.get("Data").v());
        data.remove("Player");
        if (name != null) data.put("LevelName", new Nbt.Tag(8, name));
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        try (GZIPOutputStream g = new GZIPOutputStream(o)) { g.write(Nbt.write(root)); }
        return o.toByteArray();
    }

    static void pack(Path src, Path out) throws IOException {
        if (!Files.isRegularFile(src.resolve("level.dat")) || !Files.isDirectory(src.resolve("region"))) throw new IOException("no parece un mundo: " + src);
        if (Files.exists(out)) throw new IOException("ya existe " + out);
        int n = 0;
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(out)); var walk = Files.walk(src)) {
            z.setLevel(6);
            for (Path p : (Iterable<Path>) walk.filter(Files::isRegularFile).sorted()::iterator) {
                String rel = src.relativize(p).toString().replace('\\', '/');
                if (skipped(rel)) continue;
                z.putNextEntry(new ZipEntry(rel));
                z.write(rel.equals("level.dat") ? cleanLevel(Files.readAllBytes(p), null) : Files.readAllBytes(p));
                z.closeEntry(); n++;
            }
            z.putNextEntry(new ZipEntry(MARKER));
            z.write(("{\"template\":\"rezero\",\"package_version\":1,\"source\":\"MatiasCaba07/mimundo\",\"minecraft_origin\":\"1.20.1\"}\n").getBytes());
            z.closeEntry();
        }
        System.out.println("Paquete creado: " + out + " (" + n + " archivos, " + Files.size(out) / 1048576 + " MB)");
    }

    static void install(Path zip, Path saves, String name) throws IOException {
        if (name.isBlank() || name.contains("/") || name.contains("\\") || name.contains("..")) throw new IOException("nombre de mundo invalido");
        Path target = saves.resolve(name).normalize(), tmp = saves.resolve(name + ".instalando").normalize();
        if (Files.exists(target)) throw new IOException("ya existe un mundo llamado '" + name + "': no se sobrescribe");
        if (Files.exists(tmp)) throw new IOException("quedo una instalacion incompleta: " + tmp + " (borrala a mano)");
        Files.createDirectories(tmp);
        try (ZipInputStream z = new ZipInputStream(Files.newInputStream(zip))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (e.isDirectory()) continue;
                Path f = tmp.resolve(e.getName()).normalize();
                if (!f.startsWith(tmp)) throw new IOException("entrada peligrosa en el paquete: " + e.getName());
                Files.createDirectories(f.getParent());
                if (e.getName().equals("level.dat")) Files.write(f, cleanLevel(z.readAllBytes(), name));
                else Files.copy(z, f);
            }
            if (!Files.isRegularFile(tmp.resolve(MARKER)) || !Files.isRegularFile(tmp.resolve("level.dat"))) throw new IOException("paquete incompleto");
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException | RuntimeException ex) {
            deleteTree(tmp);   // only our own temp folder
            throw ex;
        }
        System.out.println("Mundo creado: " + target);
    }

    static void deleteTree(Path p) throws IOException {
        if (!Files.exists(p)) return;
        try (var w = Files.walk(p)) { for (Path q : (Iterable<Path>) w.sorted(Comparator.reverseOrder())::iterator) Files.delete(q); }
    }
}
