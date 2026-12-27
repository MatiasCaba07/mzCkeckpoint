package com.mzcheckpoint.campaign;

import java.util.Properties;

/**
 * El sitio de Valdoria tal como lo guardó ValdoriaSite en valdoria.properties (sin clases de Minecraft). La campaña solo lo
 * lee y lo valida por completo: no elige sitio ni escribe ese archivo.
 */
record ArcVillage(boolean placed, int x, int y, int z, boolean forestSpawn) {
    static ArcVillage read(Properties p) {
        String status = p.getProperty("status"), spawn = p.getProperty("aparicion");
        if (!"true".equals(spawn) && !"false".equals(spawn)) throw new IllegalArgumentException("falta aparicion");
        if ("unplaced".equals(status)) return new ArcVillage(false, 0, 0, 0, Boolean.parseBoolean(spawn));
        if (!"placed".equals(status)) throw new IllegalArgumentException("status desconocido");
        int x = number(p, "x", -30_000_000, 30_000_000), z = number(p, "z", -30_000_000, 30_000_000);
        if (Math.floorMod(x, 16) != 0 || Math.floorMod(z, 16) != 0) throw new IllegalArgumentException("sitio incoherente");
        return new ArcVillage(true, x, number(p, "y", -64, 320), z, Boolean.parseBoolean(spawn));
    }

    private static int number(Properties p, String key, int min, int max) {
        String v = p.getProperty(key);
        if (v == null) throw new IllegalArgumentException("falta " + key);
        int n = Integer.parseInt(v);
        if (n < min || n > max) throw new IllegalArgumentException(key + " fuera de rango");
        return n;
    }
}
