package com.mzcheckpoint.leviathan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> client: play a {@link SceneScript} (an empty script = stop at once and hand the view back). */
public record SceneCamPayload(SceneScript script) implements CustomPacketPayload {
    public static final Type<SceneCamPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "scene_cam"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SceneCamPayload> CODEC = StreamCodec.of(SceneCamPayload::write, SceneCamPayload::read);

    private static void doubles(RegistryFriendlyByteBuf b, double[] a) { for (double d : a) b.writeFloat((float) d); }
    private static void read(RegistryFriendlyByteBuf b, double[] a) { for (int i = 0; i < a.length; i++) a[i] = b.readFloat(); }

    static void write(RegistryFriendlyByteBuf b, SceneCamPayload p) {
        SceneScript s = p.script();
        int n = Math.min(SceneScript.MAX_SHOTS, s.shots.size());
        b.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            SceneScript.Shot h = s.shots.get(i);
            b.writeVarInt(Math.max(1, Math.min(SceneScript.MAX_TICKS, h.dur)));
            b.writeByte((h.rel ? 1 : 0) | (h.cont ? 2 : 0) | (h.toPlayer ? 4 : 0) | (h.linear ? 8 : 0) | (h.morph ? 16 : 0));
            doubles(b, h.cam); doubles(b, h.look); b.writeFloat(h.fade0); b.writeFloat(h.fade1); b.writeFloat(h.shake); b.writeFloat(h.shake1); b.writeFloat(h.flash0); b.writeFloat(h.flash1); b.writeFloat(h.fov0); b.writeFloat(h.fov1); b.writeFloat(h.roll0); b.writeFloat(h.roll1);
        }
        b.writeUtf(s.title, 48); b.writeUtf(s.sub, 96); b.writeVarInt(s.titleAt); b.writeVarInt(s.titleLen); b.writeBoolean(s.cine);
    }

    static SceneCamPayload read(RegistryFriendlyByteBuf b) {
        SceneScript s = new SceneScript();
        int n = Math.max(0, Math.min(SceneScript.MAX_SHOTS, b.readVarInt()));
        for (int i = 0; i < n; i++) {
            SceneScript.Shot h = new SceneScript.Shot(Math.max(1, Math.min(SceneScript.MAX_TICKS, b.readVarInt())));
            int f = b.readByte(); h.rel = (f & 1) != 0; h.cont = (f & 2) != 0; h.toPlayer = (f & 4) != 0; h.linear = (f & 8) != 0; h.morph = (f & 16) != 0;
            read(b, h.cam); read(b, h.look); h.fade0 = b.readFloat(); h.fade1 = b.readFloat(); h.shake = b.readFloat(); h.shake1 = b.readFloat(); h.flash0 = b.readFloat(); h.flash1 = b.readFloat(); h.fov0 = b.readFloat(); h.fov1 = b.readFloat(); h.roll0 = b.readFloat(); h.roll1 = b.readFloat();
            s.shots.add(h);
        }
        s.title = b.readUtf(48); s.sub = b.readUtf(96); s.titleAt = b.readVarInt(); s.titleLen = b.readVarInt(); s.cine = b.readBoolean();
        return new SceneCamPayload(s);
    }
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
