package com.mzcheckpoint.memory;

/** Helpers to turn game identifiers into stable keys / readable labels (pure, testable). */
public final class MemoryKeys {
    private MemoryKeys() {}

    /**
     * Accepts "minecraft:plains" or the text form of a ResourceKey ("ResourceKey[minecraft:worldgen/biome / minecraft:plains]")
     * and returns "minecraft:plains". Anything else is returned trimmed; null becomes "".
     */
    public static String cleanId(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        int slash = s.lastIndexOf(" / ");
        if (slash >= 0) s = s.substring(slash + 3);
        if (s.endsWith("]")) s = s.substring(0, s.length() - 1);
        return s.trim();
    }

    /** "minecraft:dark_forest" -> "Dark Forest". */
    public static String label(String id) {
        String s = cleanId(id);
        int colon = s.indexOf(':');
        if (colon >= 0) s = s.substring(colon + 1);
        int slash = s.lastIndexOf('/');
        if (slash >= 0) s = s.substring(slash + 1);
        StringBuilder sb = new StringBuilder();
        boolean up = true;
        for (char ch : s.toCharArray()) {
            if (ch == '_' || ch == '-') { sb.append(' '); up = true; }
            else { sb.append(up ? Character.toUpperCase(ch) : ch); up = false; }
        }
        return sb.toString();
    }
}
