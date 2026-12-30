package com.mzcheckpoint.campaign;

import com.mzcheckpoint.valdoria.ValdoriaModel;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Progreso del arco 1 de un mundo (sin clases de Minecraft): una sola campaña, y para cada jugador cuándo despertó y cuándo
 * llegó a Valdoria. Es inmutable: cada cambio devuelve un estado nuevo, que solo se adopta si se pudo guardar.
 */
final class ArcState {
    /** Límites de las construcciones del pueblo respecto del pozo de la plaza, medidos en valdoria/Village. */
    private static final int MIN_X = -70, MAX_X = 54, MIN_Z = -57, MAX_Z = 70;
    /** Altura de los pies sobre el bloque base del pueblo (la torre termina en 23). */
    private static final double MIN_UP = 0.5, MAX_UP = 24;

    private static final Pattern PLAYER = Pattern.compile(
        "jugador\\.([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})\\.(despertar|valdoria)");

    /** Despertar y región inicial (Valdoria), con sus límites. Se fijan al empezar y no se recalculan. */
    record Places(int wakeX, int wakeY, int wakeZ, int villageX, int villageY, int villageZ,
                  int minX, int maxX, int minZ, int maxZ) {
        static Places of(int villageX, int villageY, int villageZ) {
            return new Places(villageX + ValdoriaModel.SPAWN.x(), villageY + 1, villageZ + ValdoriaModel.SPAWN.z(),
                villageX, villageY, villageZ, MIN_X, MAX_X, MIN_Z, MAX_Z);
        }

        /** Si los pies en (x, y, z) están dentro del pueblo. */
        boolean inVillage(double x, double y, double z) {
            return x >= villageX + minX && x < villageX + maxX + 1 && z >= villageZ + minZ && z < villageZ + maxZ + 1
                && y >= villageY + MIN_UP && y <= villageY + MAX_UP;
        }
    }

    final long started;
    final Places places;
    private final Map<UUID, Long> awakened;
    private final Map<UUID, Long> discovered;

    ArcState(long started, Places places) { this(started, places, new HashMap<>(), new HashMap<>()); }

    private ArcState(long started, Places places, Map<UUID, Long> awakened, Map<UUID, Long> discovered) {
        this.started = started;
        this.places = places;
        this.awakened = awakened;
        this.discovered = discovered;
    }

    boolean awakened(UUID id) { return awakened.containsKey(id); }
    boolean discovered(UUID id) { return discovered.containsKey(id); }
    int awakenedCount() { return awakened.size(); }
    int discoveredCount() { return discovered.size(); }

    /** El mismo objeto si ya había despertado. */
    ArcState awaken(UUID id, long now) {
        if (awakened.containsKey(id)) return this;
        Map<UUID, Long> a = new HashMap<>(awakened);
        a.put(id, Math.max(now, started));   // el reloj del equipo puede atrasarse
        return new ArcState(started, places, a, discovered);
    }

    /** El mismo objeto si no había despertado o ya había llegado. */
    ArcState discover(UUID id, long now) {
        if (!awakened.containsKey(id) || discovered.containsKey(id)) return this;
        Map<UUID, Long> d = new HashMap<>(discovered);
        d.put(id, Math.max(now, awakened.get(id)));
        return new ArcState(started, places, awakened, d);
    }

    Properties write() {
        Properties p = new Properties();
        p.setProperty("version", "2");
        p.setProperty("inicio", Long.toString(started));
        p.setProperty("despertar", join(places.wakeX(), places.wakeY(), places.wakeZ()));
        p.setProperty("region.inicial", "valdoria");
        p.setProperty("region.centro", join(places.villageX(), places.villageY(), places.villageZ()));
        p.setProperty("region.limites", join(places.minX(), places.maxX(), places.minZ(), places.maxZ()));
        awakened.forEach((id, t) -> p.setProperty("jugador." + id + ".despertar", Long.toString(t)));
        discovered.forEach((id, t) -> p.setProperty("jugador." + id + ".valdoria", Long.toString(t)));
        return p;
    }

    /** Lanza IllegalArgumentException ante cualquier contenido incompleto, desconocido o incoherente. */
    static ArcState read(Properties p) {
        if (!"2".equals(p.getProperty("version"))) throw new IllegalArgumentException("versión desconocida");
        if (!"valdoria".equals(p.getProperty("region.inicial"))) throw new IllegalArgumentException("región inicial desconocida");
        int[] w = numbers(p, "despertar", 3), v = numbers(p, "region.centro", 3), l = numbers(p, "region.limites", 4);
        checkPosition(w);
        checkPosition(v);
        Places places = Places.of(v[0], v[1], v[2]);
        if (!places.equals(new Places(w[0], w[1], w[2], v[0], v[1], v[2], l[0], l[1], l[2], l[3])))
            throw new IllegalArgumentException("el despertar o los límites no corresponden a Valdoria");
        long started = time(p, "inicio");
        Map<UUID, Long> awakened = new HashMap<>(), discovered = new HashMap<>();
        for (String key : p.stringPropertyNames()) {
            switch (key) {
                case "version", "inicio", "despertar", "region.inicial", "region.centro", "region.limites" -> {}
                default -> {
                    Matcher m = PLAYER.matcher(key);
                    if (!m.matches()) throw new IllegalArgumentException("clave desconocida: " + key);
                    (m.group(2).equals("despertar") ? awakened : discovered).put(UUID.fromString(m.group(1)), time(p, key));
                }
            }
        }
        if (awakened.isEmpty()) throw new IllegalArgumentException("campaña sin ningún despertar");
        for (Map.Entry<UUID, Long> e : awakened.entrySet())
            if (e.getValue() < started) throw new IllegalArgumentException("despertar anterior al inicio: " + e.getKey());
        for (Map.Entry<UUID, Long> e : discovered.entrySet()) {
            Long woke = awakened.get(e.getKey());
            if (woke == null || e.getValue() < woke) throw new IllegalArgumentException("llegada sin despertar previo: " + e.getKey());
        }
        return new ArcState(started, places, awakened, discovered);
    }

    private static String join(int... n) {
        StringBuilder out = new StringBuilder();
        for (int i : n) out.append(out.length() == 0 ? "" : " ").append(i);
        return out.toString();
    }

    private static long time(Properties p, String key) {
        String v = p.getProperty(key);
        if (v == null) throw new IllegalArgumentException("falta " + key);
        long t = Long.parseLong(v);
        if (t <= 0) throw new IllegalArgumentException("momento inválido: " + key);
        return t;
    }

    private static int[] numbers(Properties p, String key, int count) {
        String v = p.getProperty(key);
        if (v == null) throw new IllegalArgumentException("falta " + key);
        String[] parts = v.trim().split("\\s+");
        if (parts.length != count) throw new IllegalArgumentException("mal escrito: " + key);
        int[] out = new int[count];
        for (int i = 0; i < count; i++) out[i] = Integer.parseInt(parts[i]);
        return out;
    }

    private static void checkPosition(int[] p) {
        if (Math.abs((long) p[0]) > 30_000_000 || p[1] < -64 || p[1] > 320 || Math.abs((long) p[2]) > 30_000_000)
            throw new IllegalArgumentException("coordenadas fuera de rango");
    }
}
