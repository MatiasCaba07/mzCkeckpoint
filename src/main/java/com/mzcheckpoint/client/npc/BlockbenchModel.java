package com.mzcheckpoint.client.npc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Carga una geometría exportada por Blockbench como "Bedrock geometry" (con UV de caja) y la arma como ModelPart, con el
 * esqueleto de huesos por nombre. Bedrock mide la Y hacia arriba desde los pies; el modelo del juego, hacia abajo desde 24.
 */
public record BlockbenchModel(ModelPart root, Map<String, ModelPart> bones) {
    private record Bone(String name, String parent, float[] pivot, float[] rotation, JsonArray cubes) {}

    public static BlockbenchModel load(ResourceManager resources, Identifier file) {
        JsonObject geometry;
        try (Reader in = resources.getResourceOrThrow(file).openAsReader()) {
            geometry = JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("[mzcheckpoint] modelo ilegible: " + file, e);
        }
        JsonObject description = geometry.getAsJsonObject("description");
        Map<String, Bone> bones = new java.util.LinkedHashMap<>();
        for (JsonElement element : geometry.getAsJsonArray("bones")) {
            JsonObject o = element.getAsJsonObject();
            Bone bone = new Bone(o.get("name").getAsString(), o.has("parent") ? o.get("parent").getAsString() : null,
                vector(o, "pivot"), vector(o, "rotation"), o.has("cubes") ? o.getAsJsonArray("cubes") : new JsonArray());
            bones.put(bone.name(), bone);
        }
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> parts = new HashMap<>();
        Map<String, List<String>> paths = new HashMap<>();
        for (Bone bone : bones.values()) build(bone, bones, mesh.getRoot(), parts, paths, file);
        ModelPart root = LayerDefinition.create(mesh, description.get("texture_width").getAsInt(),
            description.get("texture_height").getAsInt()).bakeRoot();
        Map<String, ModelPart> byName = new HashMap<>();
        paths.forEach((name, path) -> {
            ModelPart part = root;
            for (String step : path) part = part.getChild(step);
            byName.put(name, part);
        });
        return new BlockbenchModel(root, byName);
    }

    private static PartDefinition build(Bone bone, Map<String, Bone> all, PartDefinition root, Map<String, PartDefinition> parts,
                                        Map<String, List<String>> paths, Identifier file) {
        PartDefinition done = parts.get(bone.name());
        if (done != null) return done;
        PartDefinition parent = root;
        float[] from = {0, 24, 0};   // la raíz del juego está 24 sobre los pies
        List<String> path = new ArrayList<>();
        if (bone.parent() != null) {
            Bone p = all.get(bone.parent());
            if (p == null) throw new IllegalStateException("[mzcheckpoint] falta el hueso " + bone.parent() + " en " + file);
            parent = build(p, all, root, parts, paths, file);
            from = p.pivot();
            path.addAll(paths.get(p.name()));
        }
        float[] pivot = bone.pivot();
        CubeListBuilder plain = CubeListBuilder.create();
        List<JsonObject> rotated = new ArrayList<>();
        for (JsonElement element : bone.cubes()) {
            JsonObject cube = element.getAsJsonObject();
            if (cube.has("rotation")) rotated.add(cube);
            else addBox(plain, cube, pivot, file);
        }
        PartDefinition part = parent.addOrReplaceChild(bone.name(), plain,
            pose(pivot[0] - from[0], from[1] - pivot[1], pivot[2] - from[2], bone.rotation()));
        int n = 0;
        for (JsonObject cube : rotated) {
            float[] at = vector(cube, "pivot");
            CubeListBuilder one = CubeListBuilder.create();
            addBox(one, cube, at, file);
            part.addOrReplaceChild(bone.name() + "_cube" + n++, one,
                pose(at[0] - pivot[0], pivot[1] - at[1], at[2] - pivot[2], vector(cube, "rotation")));
        }
        parts.put(bone.name(), part);
        path.add(bone.name());
        paths.put(bone.name(), path);
        return part;
    }

    private static PartPose pose(float x, float y, float z, float[] degrees) {
        float rad = (float) (Math.PI / 180.0);
        return PartPose.offsetAndRotation(x, y, z, degrees[0] * rad, degrees[1] * rad, degrees[2] * rad);
    }

    private static void addBox(CubeListBuilder builder, JsonObject cube, float[] pivot, Identifier file) {
        float[] origin = vector(cube, "origin"), size = vector(cube, "size");
        if (!cube.has("uv") || !cube.get("uv").isJsonArray())
            throw new IllegalStateException("[mzcheckpoint] " + file + ": exporta el modelo con UV de caja (box UV)");
        JsonArray uv = cube.getAsJsonArray("uv");
        builder.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt())
            .mirror(cube.has("mirror") && cube.get("mirror").getAsBoolean())
            .addBox(origin[0] - pivot[0], pivot[1] - origin[1] - size[1], origin[2] - pivot[2], size[0], size[1], size[2],
                new CubeDeformation(cube.has("inflate") ? cube.get("inflate").getAsFloat() : 0.0F))
            .mirror(false);
    }

    private static float[] vector(JsonObject o, String key) {
        if (!o.has(key)) return new float[] {0, 0, 0};
        JsonArray a = o.getAsJsonArray(key);
        return new float[] {a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }
}
