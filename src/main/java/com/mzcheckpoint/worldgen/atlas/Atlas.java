package com.mzcheckpoint.worldgen.atlas;

import com.mzcheckpoint.worldgen.RegionData;
import com.mzcheckpoint.worldgen.priestella.PriestellaPlan;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Geografia fija de un mundo propio (sin clases de Minecraft). Todo sale del archivo data/mzcheckpoint/atlas/NOMBRE.txt:
 * el mismo nombre da siempre el mismo terreno, columna por columna, sin depender de la semilla ni del orden de generacion.
 * Un archivo publicado no se edita: cada mundo guarda en level.dat el nombre de su atlas.
 */
public final class Atlas {
    /** La superficie de rios y lagos (ultimo bloque de agua), igual que el mapa original de las estructuras. */
    public static final int WATER_TOP = 62, MIN_Y = -64, HEIGHT = 384, MAX_TOP = 250;
    public static final int NONE = Integer.MIN_VALUE;
    /** Ancho de la transicion alrededor de un terreno nivelado, de las orillas y de los bordes de region (fraccion del radio). */
    private static final double PAD_BLEND = 300, BANK = 64, REGION_BLEND = 0.35;

    public enum Surface { LAND, SAND, SNOW, ROCK, RIVERBED, ROAD_MAIN, ROAD, TRAIL, BRIDGE }

    /**
     * top: ultimo bloque solido del terreno. water: ultimo bloque de agua o NONE. deck: tablero de puente o NONE.
     * rail: columna de baranda. post: columna con farol. biome: rol del bioma. road: la columna es camino o puente.
     */
    public record Column(int top, int water, int deck, Surface surface, boolean rail, boolean post, String biome, boolean road, int caveFloor, int caveRoof) {}

    public record Region(String id, String role, double cx, double cz, double rx, double rz, double height, double amp) {}
    public record Line(String id, double width, double param, double[] x, double[] z, double[] h, double minX, double minZ, double maxX, double maxZ) {
        boolean near(double px, double pz, double margin) { return px >= minX - margin && px <= maxX + margin && pz >= minZ - margin && pz <= maxZ + margin; }
    }
    public record Lake(String id, double cx, double cz, double rx, double rz, double depth) {}
    /** approach[k]: el tramo k llega a una entrada y puede pintarse dentro de la huella de su construccion. */
    public record Path(String kind, Line line, boolean[] approach) {}
    /** Entrada de un sitio; side (o, e, n, s) es el borde por el que se llega. */
    private record Gate(double x, double z, int height, char side, double outX, double outZ) {}
    /** Tunel o sala subterranea: tubo de radio width a lo largo de la linea, h = altura del suelo. */
    private record Cave(Line line) {}
    public record Site(String group, int x, int z, int w, int d, int ground) {}
    /** Terreno nivelado: rectangulo [x0,x1]x[z0,z1] (un circulo es un rectangulo nulo con radio). */
    private record Pad(double x0, double z0, double x1, double z1, double radius, double height, boolean built) {
        double distance(double x, double z) {
            double dx = Math.max(0, Math.max(x0 - x, x - x1)), dz = Math.max(0, Math.max(z0 - z, z - z1));
            return Math.max(0, Math.hypot(dx, dz) - radius);
        }
    }

    /** Construccion pequena propia que escribe el generador. kind: posta o umbral. */
    public record Landmark(String kind, String id, String name, int x, int y, int z) {
        public boolean covers(int px, int pz) { int r = kind.equals("umbral") ? 7 : 3; return Math.abs(px - x) <= r && Math.abs(pz - z) <= r; }
    }
    /** Zona agregada despues de publicar el atlas: dentro de sus limites rige el atlas compuesto, fuera no cambia nada. */
    private record Expansion(int x0, int z0, int x1, int z1, Atlas composite) {
        boolean contains(int x, int z) { return x >= x0 && x <= x1 && z >= z0 && z <= z1; }
    }

    private static final ConcurrentHashMap<String, Atlas> CACHE = new ConcurrentHashMap<>();

    public static Atlas get(String name) {
        return CACHE.computeIfAbsent(name, n -> {
            try (var in = Atlas.class.getResourceAsStream("/data/mzcheckpoint/atlas/" + n + ".txt")) {
                if (in == null) throw new IllegalStateException("[mzcheckpoint] falta el atlas " + n + ": no se genera terreno distinto en su lugar");
                return new Atlas(new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList());
            } catch (IOException e) { throw new UncheckedIOException(e); }
        });
    }

    private long seed;
    private double baseHeight, baseAmp;
    private final List<Region> regions = new ArrayList<>();
    private final List<Line> ridges = new ArrayList<>(), rivers = new ArrayList<>();
    private final List<Lake> lakes = new ArrayList<>();
    private final List<Path> paths = new ArrayList<>();
    private final List<Pad> pads = new ArrayList<>();
    private final Map<String, Site> sites = new LinkedHashMap<>();
    private final Map<String, int[]> nether = new LinkedHashMap<>();
    private int[] valdoria, cave, priestella;
    private final Map<String, Gate> gates = new LinkedHashMap<>();
    private final List<Cave> caves = new ArrayList<>();
    private final List<Landmark> landmarks = new ArrayList<>();
    private volatile List<Expansion> expansions = List.of();
    /** Distancia entre una construccion y el punto donde el camino la enfrenta. */
    private static final int GATE_APPROACH = 60;

    public Map<String, Site> sites() {
        if (expansions.isEmpty()) return sites;
        Map<String, Site> all = new LinkedHashMap<>(sites);
        for (Expansion e : expansions) e.composite().sites.forEach(all::putIfAbsent);
        return all;
    }

    public List<Landmark> landmarks() {
        if (expansions.isEmpty()) return landmarks;
        List<Landmark> all = new ArrayList<>(landmarks);
        for (Expansion e : expansions) for (Landmark m : e.composite().landmarks) if (e.contains(m.x(), m.z()) && !all.contains(m)) all.add(m);
        return all;
    }

    /** El hito que ocupa esta columna, o null. */
    public Landmark landmark(int x, int z) {
        for (Expansion e : expansions) if (e.contains(x, z)) return e.composite().landmark(x, z);
        for (Landmark m : landmarks) if (m.covers(x, z)) return m;
        return null;
    }

    /**
     * Reemplaza las expansiones activas de este mundo. Cada una es el contenido de un archivo con una linea
     * "BOUNDS x0 z0 x1 z1" y lineas normales de atlas. Solo debe recibir zonas que el mundo aun no genero.
     */
    public void adopt(String name, List<List<String>> files) {
        List<Expansion> out = new ArrayList<>();
        List<String> lines = new ArrayList<>(resource("/data/mzcheckpoint/atlas/" + name + ".txt"));
        for (List<String> file : files) {
            int[] b = bounds(file);
            for (String line : file) if (!line.strip().startsWith("BOUNDS")) lines.add(line);
            out.add(new Expansion(b[0], b[1], b[2], b[3], new Atlas(lines)));
        }
        expansions = List.copyOf(out);
    }

    public static int[] bounds(List<String> file) {
        for (String line : file) {
            String[] f = line.strip().split("\\s+");
            if (f[0].equals("BOUNDS")) return new int[] {Integer.parseInt(f[1]), Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4])};
        }
        throw new IllegalArgumentException("atlas: expansion sin BOUNDS");
    }
    public Map<String, int[]> netherSites() { return nether; }
    /** {x, y, z} de una entrada "sitio.nombre", o null si este atlas no la define. */
    public int[] point(String gate) {
        Gate g = gates.get(gate);
        return g == null ? null : new int[] {(int) Math.round(g.x()), g.height(), (int) Math.round(g.z())};
    }
    /** {x, y, z} */
    public int[] valdoria() { return valdoria.clone(); }
    /** {x, y, z} de la boca; la cueva baja hacia +z. */
    public int[] cave() { return cave.clone(); }
    /** {x, z} */
    public int[] priestella() { return priestella.clone(); }

    private Atlas(List<String> lines) {
        Map<String, RegionData.Group> groups = new LinkedHashMap<>();
        for (RegionData.Group g : RegionData.parse(resource("/data/mzcheckpoint/regions/regions.tsv"))) groups.put(g.name(), g);
        // dos pasadas: los caminos nombran entradas que deben existir antes
        List<String> ordered = new ArrayList<>(), later = new ArrayList<>();
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            (line.startsWith("PATH ") ? later : ordered).add(line);
        }
        ordered.addAll(later);
        for (String line : ordered) {
            String[] f = line.split("\\s+");
            switch (f[0]) {
                case "BASE" -> { seed = Long.parseLong(f[1]); baseHeight = n(f, 2); baseAmp = n(f, 3); }
                case "REGION" -> regions.add(new Region(f[1], f[2], n(f, 3), n(f, 4), n(f, 5), n(f, 6), n(f, 7), n(f, 8)));
                case "RIDGE" -> ridges.add(line(f[1], n(f, 2), n(f, 3), f, 4, 2));
                case "RIVER" -> rivers.add(line(f[1], n(f, 2), n(f, 3), f, 4, 2));
                case "LAKE" -> lakes.add(new Lake(f[1], n(f, 2), n(f, 3), n(f, 4), n(f, 5), n(f, 6)));
                case "PATH" -> paths.add(path(f));
                case "CAVE" -> caves.add(new Cave(line(f[1], n(f, 2), 0, f, 3, 3)));
                case "SITE" -> {
                    // el archivo fija el centro; el tamano sale de regions.tsv, asi una plantilla agrandada conserva su lugar
                    RegionData.Group g = groups.get(f[1]);
                    if (g == null) throw new IllegalArgumentException("atlas: grupo desconocido " + f[1]);
                    // margen sin bloques al este y al sur de la huella declarada, que no cuenta para centrar ni para solapes
                    int w = g.w() - (f.length > 5 ? i(f, 5) : 0), d = g.d() - (f.length > 6 ? i(f, 6) : 0);
                    Site s = new Site(f[1], snap(i(f, 2) - w / 2.0), snap(i(f, 3) - d / 2.0), w, d, i(f, 4));
                    sites.put(s.group(), s);
                    pads.add(new Pad(s.x(), s.z(), s.x() + s.w() - 1, s.z() + s.d() - 1, 0, s.ground(), true));
                }
                case "GATE" -> {
                    Site s = sites.get(f[1]);
                    if (s == null) throw new IllegalArgumentException("atlas: GATE antes de su SITE: " + line);
                    char side = f[5].charAt(0);
                    double gx = s.x() + n(f, 3) * (s.w() - 1), gz = s.z() + n(f, 4) * (s.d() - 1);
                    double ox = side == 'o' ? s.x() - GATE_APPROACH : side == 'e' ? s.x() + s.w() + GATE_APPROACH : gx;
                    double oz = side == 'n' ? s.z() - GATE_APPROACH : side == 's' ? s.z() + s.d() + GATE_APPROACH : gz;
                    gates.put(f[1] + "." + f[2], new Gate(gx, gz, s.ground(), side, ox, oz));
                }
                case "NETHER" -> nether.put(f[1], new int[] {i(f, 2), i(f, 3)});
                case "VALDORIA" -> { valdoria = new int[] {i(f, 1), i(f, 2), i(f, 3)}; pads.add(new Pad(valdoria[0], valdoria[2], valdoria[0], valdoria[2], 180, valdoria[1], false)); }
                case "POSTA" -> landmark(new Landmark("posta", f[1], f[5].replace('_', ' '), i(f, 2), i(f, 4), i(f, 3)), 8);
                case "UMBRAL" -> landmark(new Landmark("umbral", "umbral", "Umbral", i(f, 1), i(f, 2), i(f, 3)), 16);
                case "CUEVA" -> { cave = new int[] {i(f, 1), i(f, 2), i(f, 3)}; pads.add(new Pad(cave[0] - 12, cave[2] - 14, cave[0] + 12, cave[2] + 10, 0, cave[1], false)); }
                case "PRIESTELLA" -> {
                    priestella = new int[] {i(f, 1), i(f, 2)};
                    pads.add(new Pad(priestella[0], priestella[1], priestella[0], priestella[1], PriestellaPlan.LAKE_RADIUS + 200, i(f, 3), false));
                    // los cuatro puentes de la ciudad terminan en el borde del lago
                    double r = PriestellaPlan.LAKE_RADIUS;
                    gates.put("priestella.este", new Gate(priestella[0] + r, priestella[1], i(f, 3), 'e', priestella[0] + r + GATE_APPROACH, priestella[1]));
                }
                case "RESERVE" -> pads.add(new Pad(n(f, 2), n(f, 3), n(f, 2), n(f, 3), n(f, 4), n(f, 5), false));
                default -> throw new IllegalArgumentException("atlas: " + line);
            }
        }
        if (valdoria == null || cave == null || priestella == null) throw new IllegalArgumentException("atlas incompleto");
        checkOverlaps();
    }

    /** Si una construccion crece hasta pisar a otra, el mundo no se genera: hay que separar sus centros en el atlas. */
    private void checkOverlaps() {
        List<String> names = new ArrayList<>();
        List<double[]> boxes = new ArrayList<>();
        for (Site s : sites.values()) { names.add(s.group()); boxes.add(new double[] {s.x(), s.z(), s.x() + s.w(), s.z() + s.d()}); }
        int r = PriestellaPlan.LAKE_RADIUS;
        names.add("priestella"); boxes.add(new double[] {priestella[0] - r, priestella[1] - r, priestella[0] + r, priestella[1] + r});
        names.add("valdoria"); boxes.add(new double[] {valdoria[0] - 72, valdoria[2] - 72, valdoria[0] + 72, valdoria[2] + 72});
        for (int a = 0; a < boxes.size(); a++)
            for (int b = a + 1; b < boxes.size(); b++) {
                double[] p = boxes.get(a), q = boxes.get(b);
                if (p[0] < q[2] && q[0] < p[2] && p[1] < q[3] && q[1] < p[3])
                    throw new IllegalStateException("[mzcheckpoint] atlas: se superponen " + names.get(a) + " y " + names.get(b));
            }
    }

    private void landmark(Landmark m, int radius) {
        landmarks.add(m);
        pads.add(new Pad(m.x(), m.z(), m.x(), m.z(), radius, m.y(), false));
    }

    private static int snap(double v) { return (int) Math.round(v / 16) * 16; }

    private static List<String> resource(String path) {
        try (var in = Atlas.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("[mzcheckpoint] falta " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    /**
     * PATH id tipo ancho nodos. Un nodo es "x z altura", "@sitio.entrada" (la puerta) o "@sitio.entrada>" (frente a ella,
     * fuera de la construccion).
     */
    private Path path(String[] f) {
        List<String> out = new ArrayList<>(List.of(f[0], f[1], f[2], f[3]));
        List<Boolean> gate = new ArrayList<>();
        for (int k = 4; k < f.length; ) {
            if (f[k].startsWith("@")) {
                boolean outside = f[k].endsWith(">");
                Gate g = gates.get(f[k].substring(1, f[k].length() - (outside ? 1 : 0)));
                if (g == null) throw new IllegalArgumentException("atlas: entrada desconocida " + f[k]);
                out.add(Double.toString(outside ? g.outX() : g.x()));
                out.add(Double.toString(outside ? g.outZ() : g.z()));
                out.add(Integer.toString(g.height()));
                gate.add(!outside);
                k++;
            } else {
                out.add(f[k]); out.add(f[k + 1]); out.add(f[k + 2]);
                gate.add(false);
                k += 3;
            }
        }
        String[] t = out.toArray(String[]::new);
        boolean[] approach = new boolean[gate.size() - 1];
        for (int k = 0; k < approach.length; k++) approach[k] = gate.get(k) || gate.get(k + 1);
        return new Path(f[2], line(f[1], n(t, 3), 0, t, 4, 3), approach);
    }

    private static double n(String[] f, int k) { return Double.parseDouble(f[k]); }
    private static int i(String[] f, int k) { return Integer.parseInt(f[k]); }

    private static Line line(String id, double width, double param, String[] f, int from, int stride) {
        int count = (f.length - from) / stride;
        double[] x = new double[count], z = new double[count], h = new double[count];
        double x0 = Double.MAX_VALUE, z0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, z1 = -Double.MAX_VALUE;
        for (int k = 0; k < count; k++) {
            x[k] = n(f, from + k * stride); z[k] = n(f, from + k * stride + 1);
            if (stride == 3) h[k] = n(f, from + k * stride + 2);
            x0 = Math.min(x0, x[k]); z0 = Math.min(z0, z[k]); x1 = Math.max(x1, x[k]); z1 = Math.max(z1, z[k]);
        }
        return new Line(id, width, param, x, z, h, x0, z0, x1, z1);
    }

    /** {distancia, altura interpolada, recorrido acumulado, tramo} del punto mas cercano de la linea. */
    private static double[] closest(Line l, double px, double pz) {
        double best = Double.MAX_VALUE, height = 0, along = 0, walked = 0, segment = 0;
        for (int k = 0; k + 1 < l.x().length; k++) {
            double ax = l.x()[k], az = l.z()[k], dx = l.x()[k + 1] - ax, dz = l.z()[k + 1] - az, len2 = dx * dx + dz * dz;
            double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (pz - az) * dz) / len2));
            double d = Math.hypot(px - ax - dx * t, pz - az - dz * t), len = Math.sqrt(len2);
            if (d < best) { best = d; height = l.h()[k] + (l.h()[k + 1] - l.h()[k]) * t; along = walked + len * t; segment = k; }
            walked += len;
        }
        return new double[] {best, height, along, segment};
    }

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }

    private double lattice(int x, int z, int salt) {
        long v = seed + salt * 0x9E3779B97F4A7C15L + x * 0x632BE59BD9B4E019L + z * 0x85157AF5D7E3C4A5L;
        v = (v ^ (v >>> 30)) * 0xBF58476D1CE4E5B9L;
        v = (v ^ (v >>> 27)) * 0x94D049BB133111EBL;
        return ((v ^ (v >>> 31)) >>> 11) * 0x1.0p-53 * 2 - 1;
    }

    /** Ruido suave en [-1, 1]. */
    private double noise(double x, double z, double scale, int salt) {
        double sx = x / scale, sz = z / scale;
        int x0 = (int) Math.floor(sx), z0 = (int) Math.floor(sz);
        double tx = smooth(sx - x0), tz = smooth(sz - z0);
        return lerp(lerp(lattice(x0, z0, salt), lattice(x0 + 1, z0, salt), tx), lerp(lattice(x0, z0 + 1, salt), lattice(x0 + 1, z0 + 1, salt), tx), tz);
    }

    private double relief(double x, double z) {
        return noise(x, z, 420, 1) * 0.65 + noise(x, z, 120, 2) * 0.27 + noise(x, z, 38, 3) * 0.08;
    }

    public Column column(int x, int z) {
        for (Expansion e : expansions) if (e.contains(x, z)) return e.composite().column(x, z);
        double rough = relief(x, z);
        double h = baseHeight + rough * baseAmp;
        String biome = noise(x, z, 900, 4) + noise(x, z, 230, 5) * 0.4 > 0.12 ? "forest" : "plain";
        for (Region r : regions) {
            double d = Math.hypot((x - r.cx()) / r.rx(), (z - r.cz()) / r.rz()) + noise(x, z, 350, 6) * 0.08;
            if (d >= 1 + REGION_BLEND) continue;
            double w = 1 - smooth((d - (1 - REGION_BLEND)) / (2 * REGION_BLEND));
            h = lerp(h, r.height() + rough * r.amp(), w);
            if (w > 0.5) biome = r.role();
        }

        double mountain = 0;
        for (Line l : ridges) {
            if (!l.near(x, z, l.width())) continue;
            double d = closest(l, x, z)[0];
            if (d < l.width()) mountain = Math.max(mountain, l.param() * smooth(1 - d / l.width()) * (0.85 + 0.3 * noise(x, z, 260, 7)));
        }
        h += mountain;
        if (mountain > 24) biome = "mountain";

        // terrenos nivelados: dentro no hay montanas, agua ni rellenos
        boolean flat = false, built = false;
        for (Pad p : pads) {
            double d = p.distance(x, z);
            if (d >= PAD_BLEND) continue;
            if (d == 0) { h = p.height(); flat = true; built = p.built(); break; }
            h = lerp(p.height(), h, smooth(d / PAD_BLEND));
        }
        if (flat && mountain > 24) biome = "forest";

        // cueva de Petelgeuse: roca sobre las salas, subiendo desde la boca hacia +z
        double cdx = Math.max(0, Math.max(cave[0] - 40 - x, x - (cave[0] + 148))), cdz = Math.max(0, Math.max(cave[2] + 14 - z, z - (cave[2] + 236)));
        double cd = Math.hypot(cdx, cdz);
        if (cd < 120 && z > cave[2] + 10) {
            double hill = cave[1] + Math.min(18, Math.max(0, z - cave[2] - 10));
            if (hill > h) h = lerp(hill, h, smooth(cd / 120));
        }

        int water = NONE;
        if (!flat) {
            for (Line r : rivers) {
                if (!r.near(x, z, r.width() / 2 + BANK)) continue;
                double d = closest(r, x, z)[0], half = r.width() / 2;
                if (d < half) {
                    double q = d / half;
                    h = Math.min(h, WATER_TOP - 1 - (r.param() - 1) * (1 - q * q));
                    water = WATER_TOP;
                } else if (d < half + BANK) h = lerp(WATER_TOP + 1, h, smooth((d - half) / BANK));
            }
            for (Lake l : lakes) {
                double q = Math.hypot((x - l.cx()) / l.rx(), (z - l.cz()) / l.rz()), reach = BANK / Math.min(l.rx(), l.rz());
                if (q < 1) {
                    h = Math.min(h, WATER_TOP - 1 - (l.depth() - 1) * (1 - q * q));
                    water = WATER_TOP;
                } else if (q < 1 + reach) h = lerp(WATER_TOP + 1, h, smooth((q - 1) / reach));
            }
        }
        if (water != NONE) biome = "river";

        Surface surface = water != NONE ? Surface.RIVERBED : biome.equals("desert") ? Surface.SAND : Surface.LAND;
        int deck = NONE;
        boolean rail = false, post = false, road = false;
        {
            for (Path p : paths) {
                Line l = p.line();
                if (!l.near(x, z, 80)) continue;
                double[] c = closest(l, x, z);
                double d = c[0], half = l.width() / 2;
                int level = (int) Math.round(c[1]);
                boolean main = p.kind().equals("main"), hidden = p.kind().equals("hidden");
                // dentro de una huella solo se pinta el tramo que llega a su entrada, sin tocar alturas ni vegetacion
                if (built) {
                    if (d <= half && p.approach()[(int) c[3]]) surface = main ? Surface.ROAD_MAIN : hidden ? Surface.TRAIL : Surface.ROAD;
                    continue;
                }
                if (d <= half) {
                    road = true;
                    post = false;
                    if (water != NONE) {
                        deck = Math.max(level, WATER_TOP + 2);
                        surface = Surface.BRIDGE;
                        rail = d > half - 1;
                    } else {
                        h = level;
                        surface = main ? Surface.ROAD_MAIN : hidden ? Surface.TRAIL : Surface.ROAD;
                    }
                } else if (water == NONE && !road) {
                    double grade = Math.max(hidden ? 6 : 16, Math.min(64, Math.abs(h - level) * 1.5));
                    if (d < half + grade) h = lerp(level, h, smooth((d - half) / grade));
                    if (main && d > half + 0.5 && d <= half + 1.5 && (long) c[2] % 32 == 0) post = true;
                }
            }
        }

        // alrededor de un hito no crece vegetacion
        for (Landmark m : landmarks) if (Math.abs(x - m.x()) <= 9 && Math.abs(z - m.z()) <= 9) road = true;

        int top = (int) Math.max(MIN_Y + 8, Math.min(MAX_TOP, Math.round(h)));
        if (surface == Surface.LAND && mountain > 30) {
            if (top > 150) surface = Surface.SNOW;
            else if (noise(x, z, 24, 8) > 0.2 || top > 125) surface = Surface.ROCK;
        }
        // cuevas propias: tubos bajo el terreno, que asoman donde la boca corta la ladera
        int caveFloor = NONE, caveRoof = NONE;
        if (water == NONE && !built && !road) {
            for (Cave c : caves) {
                Line l = c.line();
                if (!l.near(x, z, l.width())) continue;
                double[] at = closest(l, x, z);
                double radius = l.width() * (1 + 0.25 * noise(x, z, 19, 9));
                if (at[0] >= radius) continue;
                double open = Math.sqrt(1 - (at[0] / radius) * (at[0] / radius));
                int floor = (int) Math.round(at[1] + noise(x, z, 11, 10));
                int roof = floor + 2 + (int) Math.round(radius * 0.8 * open);
                if (caveFloor == NONE) { caveFloor = floor; caveRoof = roof; }
                else { caveFloor = Math.min(caveFloor, floor); caveRoof = Math.max(caveRoof, roof); }
            }
        }
        return new Column(top, water, deck, surface, rail, post, biome, road, caveFloor, caveRoof);
    }

    /** Rol de bioma para una columna; Priestella se decide aparte, en la fuente de biomas. */
    public String biome(int x, int z) { return column(x, z).biome(); }
}
