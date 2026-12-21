package com.mzcheckpoint.leviathan;

import net.minecraft.server.level.ServerLevel;

/**
 * Health bars floating over the three valves and the core of the stomach (text displays, always facing the player), so they read as things with life:
 * "VALVULA 3/5 [######----]". The values come from FinaleState (the single source of truth); this only draws them. Updated every few ticks and only when something changed.
 */
final class HpBars {
    private static final String TAG = "mz_hp";
    private static boolean spawned = false;
    private static String[] last = new String[4];

    private static void run(ServerLevel sl, String cmd) {
        try { sl.getServer().getCommands().performPrefixedCommand(sl.getServer().createCommandSourceStack().withSuppressedOutput(), cmd); }
        catch (Throwable t) { System.out.println("[mzcheckpoint] barra de vida: " + t); }
    }

    static String bar(int hp, int max) {
        int n = 10, f = (int) Math.ceil(hp * n / (double) Math.max(1, max));
        return "█".repeat(Math.max(0, Math.min(n, f))) + "░".repeat(Math.max(0, n - f));
    }

    /** Text component JSON for a bar (pure, tested): colour goes green -> yellow -> red with the remaining life. */
    static String json(String name, int hp, int max, String note) {
        String col = hp * 3 > max * 2 ? "green" : hp * 3 > max ? "yellow" : "red";
        String s = name + " " + hp + "/" + max + "\\n" + bar(hp, max) + (note.isEmpty() ? "" : "\\n" + note);
        return "{\"text\":\"" + s + "\",\"color\":\"" + col + "\",\"bold\":true}";
    }

    static void update(ServerLevel sl, FinaleGeometry g, FinaleState st) {
        if (true) return;          // no floating text any more (user): the valves and the core show their damage with the hit reaction (WhaleFinale.hitFx)
        if (!spawned) {
            run(sl, "kill @e[tag=" + TAG + "]");
            for (int i = 3; i < 4; i++) {          // only the core shows a bar: the valves react to hits like any mob (HitFx) instead
                int[] p = i < 3 ? g.valve(i) : g.core();
                double y = p[1] + (i < 3 ? 3.2 : 4.6);
                run(sl, "summon minecraft:text_display " + (p[0] + 0.5) + " " + y + " " + (p[2] + 0.5)
                    + " {Tags:[\"" + TAG + "\",\"" + TAG + i + "\"],billboard:\"center\",see_through:1b,shadow:1b,background:0,line_width:200,view_range:1.5f,"
                    + "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1.6f,1.6f,1.6f]},text:'{\"text\":\"\"}'}");
            }
            spawned = true; last = new String[4];
        }
        for (int i = 3; i < 4; i++) {
            String j;
            if (i < 3) { int hp = FinaleState.VALVE_HITS - st.valveHitsOf(i); j = st.valveDead(i) ? "{\"text\":\"\"}" : json("VÁLVULA", hp, FinaleState.VALVE_HITS, ""); }
            else { int hp = FinaleState.CORE_HITS - st.coreHits(); j = st.coreDead() ? "{\"text\":\"\"}" : json("NÚCLEO", hp, FinaleState.CORE_HITS, st.coreExposed() ? "" : "(protegido)"); }
            if (!j.equals(last[i])) { last[i] = j; run(sl, "data merge entity @e[tag=" + TAG + i + ",limit=1] {text:'" + j + "'}"); }
        }
    }

    static void clear(ServerLevel sl) { if (spawned) run(sl, "kill @e[tag=" + TAG + "]"); spawned = false; last = new String[4]; }
}
