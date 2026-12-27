package com.mzcheckpoint.campaign;

import java.util.Properties;
import java.util.Set;

/**
 * De dónde viene un mundo de campaña (sin clases de Minecraft): creado con una versión compatible, o incorporado a mano.
 * Es un registro de procedencia, no una protección contra cambios manuales: una copia del mundo conserva también la semilla.
 */
record ArcOrigin(Kind kind, String modVersion, long date, long seed) {
    static final String FORMAT = "1";
    private static final String SOURCE = "regiones";
    /** Versiones del mod compatibles con esta campaña. Al subir la versión hay que agregarla aquí a conciencia. */
    private static final Set<String> COMPATIBLE = Set.of("2.0.0");

    static boolean compatible(String modVersion) { return modVersion != null && COMPATIBLE.contains(modVersion); }

    enum Kind {
        NEW("nuevo"), MIGRATED("migrado");
        final String id;
        Kind(String id) { this.id = id; }
    }

    Properties write() {
        Properties p = new Properties();
        p.setProperty("formato", FORMAT);
        p.setProperty("origen", kind.id);
        p.setProperty("mod", modVersion);
        p.setProperty("fecha", Long.toString(date));
        p.setProperty("biomas", SOURCE);
        p.setProperty("semilla", Long.toString(seed));
        return p;
    }

    static ArcOrigin read(Properties p, long worldSeed) {
        if (!FORMAT.equals(p.getProperty("formato"))) throw new IllegalArgumentException("formato de origen desconocido");
        if (!SOURCE.equals(p.getProperty("biomas"))) throw new IllegalArgumentException("fuente de biomas desconocida");
        if (!p.stringPropertyNames().equals(Set.of("formato", "origen", "mod", "fecha", "biomas", "semilla")))
            throw new IllegalArgumentException("claves de origen inesperadas");
        Kind kind = null;
        for (Kind k : Kind.values()) if (k.id.equals(p.getProperty("origen"))) kind = k;
        String mod = p.getProperty("mod"), date = p.getProperty("fecha"), seed = p.getProperty("semilla");
        if (kind == null || date == null || seed == null) throw new IllegalArgumentException("origen incompleto");
        if (!compatible(mod)) throw new IllegalArgumentException("versión del mod no compatible: " + mod);
        ArcOrigin o = new ArcOrigin(kind, mod, Long.parseLong(date), Long.parseLong(seed));
        if (o.date <= 0) throw new IllegalArgumentException("fecha inválida");
        if (o.seed != worldSeed) throw new IllegalArgumentException("la semilla no coincide con este mundo");
        return o;
    }
}
