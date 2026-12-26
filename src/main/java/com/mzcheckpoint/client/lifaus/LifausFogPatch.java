package com.mzcheckpoint.client.lifaus;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** The ASM edit of the fog renderer (no Mixin/Minecraft imports, so it is tested offline). See {@link LifausFogPlugin}. */
public final class LifausFogPatch {
    private LifausFogPatch() {}

    public static final String DESC = "(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V";
    public static final String HOOK = "com/mzcheckpoint/client/lifaus/LifausFogHook";

    /** @return how many methods matched; the class is edited only when it is exactly 1 (and only once). */
    public static int install(ClassNode cn) {
        MethodNode m = null; int n = 0;
        for (MethodNode mn : cn.methods) if (DESC.equals(mn.desc) && (mn.access & Opcodes.ACC_ABSTRACT) == 0 && mn.instructions.size() > 0) { m = mn; n++; }
        if (n != 1) return n;
        if (hasHookCall(m)) return 1;
        int base = (m.access & Opcodes.ACC_STATIC) != 0 ? 3 : 4;      // slot of the first float
        InsnList il = new InsnList();
        il.add(new VarInsnNode(Opcodes.ALOAD, base - 1));                 // the fog colour (Vector4f), tinted towards a grey-white mist
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "color", "(Lorg/joml/Vector4f;)V", false));
        for (int i = 0; i < 6; i++) {
            il.add(new VarInsnNode(Opcodes.FLOAD, base + i));
            il.add(new LdcInsnNode(i));
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "fog", "(FI)F", false));
            il.add(new VarInsnNode(Opcodes.FSTORE, base + i));
        }
        m.instructions.insert(il);
        return 1;
    }

    public static final String SODIUM_PARAMS = "net/caffeinemc/mods/sodium/client/util/FogParameters";

    /**
     * Sodium draws terrain with its own copy of the fog, taken before the vanilla buffer is written. Every {@code setupTerrain} of its world renderer
     * receives that copy: replace it at the start of the method. Matched by name and by the parameter type, so Sodium is not a build dependency.
     * @return how many methods matched; edited only when it is exactly 1 (and only once).
     */
    public static int installSodium(ClassNode cn) {
        String param = "L" + SODIUM_PARAMS + ";";
        MethodNode m = null; int n = 0;
        for (MethodNode mn : cn.methods) if (mn.name.equals("setupTerrain") && mn.desc.contains(param) && mn.instructions.size() > 0) { m = mn; n++; }
        if (n != 1) return n;
        if (hasHookCall(m)) return 1;
        int slot = (m.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
        for (org.objectweb.asm.Type t : org.objectweb.asm.Type.getArgumentTypes(m.desc)) {
            if (t.getDescriptor().equals(param)) break;
            slot += t.getSize();
        }
        InsnList il = new InsnList();
        il.add(new VarInsnNode(Opcodes.ALOAD, slot));
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "sodium", "(Ljava/lang/Object;)Ljava/lang/Object;", false));
        il.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, SODIUM_PARAMS));
        il.add(new VarInsnNode(Opcodes.ASTORE, slot));
        m.instructions.insert(il);
        return 1;
    }

    private static boolean hasHookCall(MethodNode m) {
        for (AbstractInsnNode a = m.instructions.getFirst(); a != null; a = a.getNext())
            if (a instanceof MethodInsnNode mi && mi.owner.equals(HOOK)) return true;
        return false;
    }
}
