package com.mzcheckpoint.leviathan.fight;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.zip.CRC32;

/**
 * Persistent state of the encounter director (pure, strictly parsed, CRC-32 sealed). Stage 1 keeps the phase, the attack memory and the original's id;
 * later stages add fog, clones and interior progress here. The phase of the REAL fight is owned by the entity (stage + health): this record is what the
 * director needs to resume without repeating itself, and it is never trusted over the entity.
 */
public final class EncounterState {
    private int phase = 1;
    private String last = "", last2 = "";
    private UUID original;

    public int phase() { return phase; }
    public String last() { return last; }
    public String last2() { return last2; }
    public UUID original() { return original; }
    public void setPhase(int p) { if (p < 1 || p > AttackDef.PHASES) throw new IllegalArgumentException("fase"); phase = p; }
    public void setMemory(String l, String l2) { last = clean(l); last2 = clean(l2); }
    public void setOriginal(UUID u) { original = u; }

    private static String clean(String s) { if (s == null) return ""; if (!s.matches("[a-z_]{0,24}")) throw new IllegalArgumentException("id"); return s; }

    public String encode() {
        String body = "v=1\nphase=" + phase + "\nlast=" + last + "\nlast2=" + last2 + "\noriginal=" + (original == null ? "-" : original) + "\n";
        CRC32 c = new CRC32(); c.update(body.getBytes(StandardCharsets.UTF_8));
        return body + "crc=" + Long.toHexString(c.getValue()) + "\n";
    }

    /** @return the state, or null if ANYTHING is wrong (unknown/missing/duplicate key, bad value, bad CRC). */
    public static EncounterState parseStrict(String text) {
        if (text == null || text.isEmpty() || text.indexOf('\0') >= 0) return null;
        try {
            int ci = text.lastIndexOf("crc=");
            if (ci <= 0 || text.charAt(ci - 1) != '\n' || !text.endsWith("\n")) return null;
            String body = text.substring(0, ci), crc = text.substring(ci + 4, text.length() - 1);
            CRC32 c = new CRC32(); c.update(body.getBytes(StandardCharsets.UTF_8));
            if (!Long.toHexString(c.getValue()).equals(crc)) return null;
            Map<String, String> kv = new HashMap<>();
            for (String line : body.split("\n", -1)) {
                if (line.isEmpty()) continue;
                int i = line.indexOf('=');
                if (i <= 0 || kv.putIfAbsent(line.substring(0, i), line.substring(i + 1)) != null) return null;
            }
            if (kv.size() != 5 || !"1".equals(kv.get("v"))) return null;
            EncounterState s = new EncounterState();
            String ph = kv.get("phase");
            if (ph == null || !ph.matches("[1-5]")) return null;
            s.setPhase(Integer.parseInt(ph));
            if (!kv.containsKey("last") || !kv.containsKey("last2") || !kv.containsKey("original")) return null;
            s.setMemory(kv.get("last"), kv.get("last2"));
            String o = kv.get("original");
            if (!o.equals("-")) { UUID u = UUID.fromString(o); if (!u.toString().equals(o)) return null; s.setOriginal(u); }
            return s;
        } catch (RuntimeException e) { return null; }
    }
}
