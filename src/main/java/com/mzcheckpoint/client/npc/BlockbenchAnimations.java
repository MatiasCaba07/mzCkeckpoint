package com.mzcheckpoint.client.npc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Animaciones exportadas por Blockbench (formato Bedrock): cuadros de rotación y posición, lineales o catmullrom. Solo
 * valores numéricos (sin expresiones Molang). Cada animación se busca por la última parte de su nombre ("idle").
 */
public final class BlockbenchAnimations {
    private record Key(float time, float[] pre, float[] post, boolean smooth) {}

    private record Channel(String bone, boolean rotation, List<Key> keys) {}

    private record Animation(float length, boolean loop, boolean hold, List<Channel> channels) {}

    private final Map<String, Animation> animations = new HashMap<>();

    public static BlockbenchAnimations load(ResourceManager resources, Identifier file) {
        BlockbenchAnimations out = new BlockbenchAnimations();
        try (Reader in = resources.getResourceOrThrow(file).openAsReader()) {
            JsonObject all = JsonParser.parseReader(in).getAsJsonObject().getAsJsonObject("animations");
            for (var entry : all.entrySet()) {
                JsonObject a = entry.getValue().getAsJsonObject();
                String name = entry.getKey().substring(entry.getKey().lastIndexOf('.') + 1);
                JsonElement loop = a.get("loop");
                boolean hold = loop != null && loop.getAsString().equals("hold_on_last_frame");
                List<Channel> channels = new ArrayList<>();
                if (a.has("bones")) for (var bone : a.getAsJsonObject("bones").entrySet()) {
                    JsonObject b = bone.getValue().getAsJsonObject();
                    if (b.has("rotation")) channels.add(new Channel(bone.getKey(), true, keys(b.get("rotation"))));
                    if (b.has("position")) channels.add(new Channel(bone.getKey(), false, keys(b.get("position"))));
                }
                out.animations.put(name, new Animation(a.has("animation_length") ? a.get("animation_length").getAsFloat() : 1.0F,
                    loop != null && !hold && loop.getAsBoolean(), hold, channels));
            }
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("[mzcheckpoint] animaciones ilegibles: " + file, e);
        }
        return out;
    }

    private static List<Key> keys(JsonElement e) {
        List<Key> out = new ArrayList<>();
        if (!e.isJsonObject()) {
            float[] v = vector(e);
            out.add(new Key(0, v, v, false));
            return out;
        }
        for (var k : e.getAsJsonObject().entrySet()) {
            float time = Float.parseFloat(k.getKey());
            if (k.getValue().isJsonObject()) {
                JsonObject o = k.getValue().getAsJsonObject();
                float[] post = vector(o.has("post") ? o.get("post") : o.get("pre"));
                float[] pre = o.has("pre") ? vector(o.get("pre")) : post;
                out.add(new Key(time, pre, post, o.has("lerp_mode") && o.get("lerp_mode").getAsString().equals("catmullrom")));
            } else {
                float[] v = vector(k.getValue());
                out.add(new Key(time, v, v, false));
            }
        }
        out.sort(Comparator.comparingDouble(Key::time));
        return out;
    }

    private static float[] vector(JsonElement e) {
        if (e.isJsonArray()) {
            JsonArray a = e.getAsJsonArray();
            return new float[] {a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
        }
        float v = e.getAsFloat();
        return new float[] {v, v, v};
    }

    /** Si la animación mueve ese hueso (así se sabe qué utensilio mostrar). */
    public boolean uses(String name, String bone) {
        Animation a = animations.get(name);
        if (a == null) return false;
        for (Channel c : a.channels()) if (c.bone().equals(bone)) return true;
        return false;
    }

    /** Suma la animación, en el segundo "time" y con ese peso (0..1), sobre la pose actual. No hace nada si no existe o ya terminó. */
    public void apply(String name, float time, float weight, Map<String, ModelPart> bones) {
        Animation a = animations.get(name);
        if (a == null || weight <= 0.001F) return;
        if (a.loop()) time %= Math.max(0.05F, a.length());
        else if (time > a.length()) {
            if (!a.hold()) return;
            time = a.length();
        }
        for (Channel c : a.channels()) {
            ModelPart part = bones.get(c.bone());
            if (part == null || c.keys().isEmpty()) continue;
            float[] v = sample(c.keys(), time);
            if (c.rotation()) {
                float rad = weight * (float) (Math.PI / 180.0);
                part.xRot += v[0] * rad;
                part.yRot += v[1] * rad;
                part.zRot += v[2] * rad;
            } else {
                part.x += v[0] * weight;
                part.y -= v[1] * weight;
                part.z += v[2] * weight;
            }
        }
    }

    private static float[] sample(List<Key> keys, float time) {
        if (time <= keys.get(0).time()) return keys.get(0).pre();
        for (int i = 0; i + 1 < keys.size(); i++) {
            Key a = keys.get(i), b = keys.get(i + 1);
            if (time > b.time()) continue;
            float t = (time - a.time()) / Math.max(1.0E-4F, b.time() - a.time());
            float[] out = new float[3];
            for (int k = 0; k < 3; k++) {
                if (!a.smooth() && !b.smooth()) {
                    out[k] = a.post()[k] + (b.pre()[k] - a.post()[k]) * t;
                    continue;
                }
                float p0 = keys.get(Math.max(0, i - 1)).post()[k], p1 = a.post()[k], p2 = b.pre()[k],
                    p3 = keys.get(Math.min(keys.size() - 1, i + 2)).pre()[k];
                out[k] = 0.5F * (2 * p1 + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (3 * p1 - p0 - 3 * p2 + p3) * t * t * t);
            }
            return out;
        }
        return keys.get(keys.size() - 1).post();
    }
}
