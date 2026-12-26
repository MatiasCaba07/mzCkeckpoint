package com.mzcheckpoint.client.encyclopedia;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the REAL shaped recipe from the mod's own data (data/mzcheckpoint/recipe/&lt;id&gt;.json), so the screen can never show a recipe that does not exist. Null if missing/unsupported. */
final class EncyclopediaRecipes {
    private EncyclopediaRecipes() { }
    record Recipe(String[] pattern, Map<Character, String> key, String result, int count) { }
    private static final Map<String, Recipe> CACHE = new HashMap<>();

    static Recipe load(String id) {
        if (CACHE.containsKey(id)) return CACHE.get(id);
        Recipe r = null;
        try (InputStream in = EncyclopediaRecipes.class.getResourceAsStream("/data/mzcheckpoint/recipe/" + id + ".json")) {
            if (in != null) {
                JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                if ("minecraft:crafting_shaped".equals(o.get("type").getAsString())) {
                    var pat = o.getAsJsonArray("pattern"); String[] p = new String[pat.size()]; for (int i = 0; i < p.length; i++) p[i] = pat.get(i).getAsString();
                    Map<Character, String> key = new HashMap<>(); for (var e : o.getAsJsonObject("key").entrySet()) key.put(e.getKey().charAt(0), e.getValue().getAsString());
                    var res = o.getAsJsonObject("result");
                    r = new Recipe(p, key, res.get("id").getAsString(), res.has("count") ? res.get("count").getAsInt() : 1);
                }
            }
        } catch (Exception e) { System.out.println("[ZeroCheckpoint] Enciclopedia: no se pudo leer la receta " + id + ": " + e); }
        CACHE.put(id, r); return r;
    }
}
