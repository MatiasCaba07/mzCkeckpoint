package com.mzcheckpoint.crystal;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Text format of the crystal data of a whole world (pure). One "D <dimension>" section per dimension, then "C x y z" and "P ..." lines. Malformed lines are skipped. */
public final class CrystalCodec {
    private CrystalCodec() {}
    public static final String HEADER = "ZCC1";

    public static String write(Map<String, PerimeterRegistry> dims) {
        StringBuilder sb = new StringBuilder(HEADER).append('\n');
        for (Map.Entry<String, PerimeterRegistry> e : new TreeMap<>(dims).entrySet()) {
            if (e.getValue().crystalCount() == 0) continue;
            sb.append("D ").append(e.getKey()).append('\n');
            e.getValue().writeTo(sb);
        }
        return sb.toString();
    }

    /** Returns null when the header is wrong (file unusable). Registries are re-validated after loading. */
    public static Map<String, PerimeterRegistry> read(String text) {
        String[] lines = text.split("\\r?\\n");
        if (lines.length == 0 || !HEADER.equals(lines[0].trim())) return null;
        Map<String, PerimeterRegistry> out = new java.util.HashMap<>();
        PerimeterRegistry cur = null;
        List<String[]> pendingP = new ArrayList<>();
        PerimeterRegistry pendReg = null;
        for (int i = 1; i < lines.length; i++) {
            String ln = lines[i].trim();
            if (ln.isEmpty()) continue;
            try {
                if (ln.startsWith("D ")) { flush(pendReg, pendingP); pendingP.clear(); cur = new PerimeterRegistry(); pendReg = cur; out.put(ln.substring(2).trim(), cur); }
                else if (cur == null) continue;
                else if (ln.startsWith("C ")) { String[] t = ln.split(" "); cur.restoreCrystal(new CPos(Integer.parseInt(t[1]), Integer.parseInt(t[2]), Integer.parseInt(t[3]))); }
                else if (ln.startsWith("P ")) pendingP.add(ln.split(" "));
            } catch (RuntimeException e) { /* skip malformed line */ }
        }
        flush(pendReg, pendingP);
        for (PerimeterRegistry r : out.values()) r.revalidate();
        return out;
    }

    private static void flush(PerimeterRegistry r, List<String[]> ps) {
        if (r == null) return;
        for (String[] t : ps) {
            try {
                List<CPos> ms = new ArrayList<>();
                if (t.length > 8) for (String m : t[8].split(";")) { String[] q = m.split(","); ms.add(new CPos(Integer.parseInt(q[0]), Integer.parseInt(q[1]), Integer.parseInt(q[2]))); }
                r.restorePerimeter(UUID.fromString(t[1]), Integer.parseInt(t[2]), Integer.parseInt(t[3]), Integer.parseInt(t[4]), Integer.parseInt(t[5]),
                    Integer.parseInt(t[6]), "1".equals(t[7]), ms);
            } catch (RuntimeException e) { /* skip */ }
        }
    }
}
