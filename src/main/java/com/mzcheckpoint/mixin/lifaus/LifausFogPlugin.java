package com.mzcheckpoint.mixin.lifaus;

import java.util.List;
import java.util.Set;

import com.mzcheckpoint.client.lifaus.LifausFogPatch;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Real render fog for the Plains of Lifaus, installed ONLY when it is safe.
 * It finds in the fog renderer the single method with the descriptor {@code (ByteBuffer, int, Vector4f, float x6)V}: the writer of the fog
 * uniform buffer (environment start/end, render-distance start/end, sky end, cloud end). The descriptor uses only JDK/JOML/primitive types,
 * so it is the same in every mapping. If exactly one such method exists, six lines are inserted at its start that pass each float through
 * {@code LifausFogHook.fog(value, index)} (identity while the density is 0). Otherwise nothing is touched and one line is logged.
 * Names are never used, so obfuscation cannot break it; the config is "required": false, so any failure only disables the fog.
 */
public final class LifausFogPlugin implements IMixinConfigPlugin {
    @Override public void onLoad(String mixinPackage) { }
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) { return true; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) { }
    @Override public List<String> getMixins() { return null; }
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) { }

    @Override
    public void preApply(String targetClassName, ClassNode cn, String mixinClassName, IMixinInfo mixinInfo) {
        try {
            if (mixinClassName.endsWith("LifausSodiumFogMarkerMixin")) {
                int n = LifausFogPatch.installSodium(cn);
                System.out.println("[mzcheckpoint] lifaus: " + (n == 1 ? "niebla para Sodium instalada" : "niebla para Sodium NO instalada (metodos encontrados: " + n + ")"));
                return;
            }
            int found = LifausFogPatch.install(cn);
            System.out.println("[mzcheckpoint] lifaus: " + (found == 1 ? "gancho de niebla instalado en " + targetClassName
                : "gancho de niebla NO instalado (metodos con la firma esperada: " + found + "); la niebla real queda desactivada"));
        } catch (Throwable t) {
            System.out.println("[mzcheckpoint] lifaus: gancho de niebla NO instalado: " + t);
        }
    }

    /** Delegates to {@link LifausFogPatch} (kept separate so it can be tested offline with plain ASM). */
    static int install(ClassNode cn) { return LifausFogPatch.install(cn); }
}
