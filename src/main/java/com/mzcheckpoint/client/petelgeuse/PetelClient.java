package com.mzcheckpoint.client.petelgeuse;

import com.mzcheckpoint.client.direct.DirectorClient;
import com.mzcheckpoint.direct.Ease;
import com.mzcheckpoint.direct.Handheld;
import com.mzcheckpoint.direct.Sequence;
import com.mzcheckpoint.direct.Shot;
import com.mzcheckpoint.direct.Track;
import com.mzcheckpoint.petelgeuse.PetelCinePayload;
import com.mzcheckpoint.petelgeuse.PetelEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/** Renderizadores GeckoLib y las cuatro cinematicas, sobre el motor de camara existente (DirectorClient). */
public final class PetelClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(PetelEntities.BOSS, context -> new PetelRenderer<>(context));
        EntityRendererRegistry.register(PetelEntities.HAND, context -> new HandRenderer<>(context));
        ClientPlayNetworking.registerGlobalReceiver(PetelCinePayload.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            Frame f = new Frame(p);
            Sequence s = switch (p.kind()) {
                case 0 -> intro(f);
                case 1 -> transform(f);
                case 3 -> possession(f);
                default -> ending(f);
            };
            DirectorClient.play(ctx.client(), s);
            hidePlayers = DirectorClient.active();
        }));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (!DirectorClient.active()) hidePlayers = false; });
        PetelBarClient.register();
    }

    private static boolean hidePlayers;

    /** Los jugadores no se dibujan mientras dura una cinematica de Petelgeuse (ver PetelHidePlayersMixin). */
    public static boolean hidingPlayers() { return hidePlayers && DirectorClient.active(); }

    /** Coordenadas relativas al jefe: adelante, a su derecha, arriba. */
    private record Frame(PetelCinePayload p, double k) {
        Frame(PetelCinePayload p) { this(p, 1); }

        /** Encuadres para la forma aracnida: la misma toma, mas lejos y mas alta. */
        Frame spider() { return new Frame(p, 1.9); }

        double[] at(double fwd, double right, double up) {
            fwd *= k;
            right *= k;
            up *= k;
            double yaw = Math.toRadians(p.yaw());
            return new double[] {p.x() - Math.sin(yaw) * fwd - Math.cos(yaw) * right, p.y() + up, p.z() + Math.cos(yaw) * fwd - Math.sin(yaw) * right};
        }
    }

    private static Shot shot(Frame f, float seconds, double[] from, double[] to, double lookUp, float fov0, float fov1, double shake, long seed) {
        double[] a = f.at(from[0], from[1], from[2]), b = f.at(to[0], to[1], to[2]), look = f.at(0, 0, lookUp);
        return Shot.on(seconds, (u, out) -> { for (int i = 0; i < 3; i++) out[i] = a[i] + (b[i] - a[i]) * u; })
            .ease(Ease.SMOOTHER)
            .aimAt(out -> { out[0] = look[0]; out[1] = look[1]; out[2] = look[2]; }, 0, 0, 0, 8.0, 1.0)
            .fov(Track.scalar().key(0, fov0).key(seconds, fov1))
            .handheld(new Handheld(shake, 0.9, seed, 0, 1));
    }

    private static double[] v(double fwd, double right, double up) { return new double[] {fwd, right, up}; }

    /** 11 s, sincronizada con la animacion "intro" (220 ticks). */
    private static Sequence intro(Frame f) {
        return Sequence.begin()
            .shot(shot(f, 3.0f, v(9, 3, 0.4), v(5.5, 1.5, 0.6), 0.7, 70, 58, 0.15, 1))     // encorvado en la oscuridad
            .cut()
            .shot(shot(f, 2.2f, v(2.4, -0.8, 1.1), v(1.9, -0.3, 1.6), 1.55, 52, 45, 0.30, 2)
                .roll(Track.scalar().key(0, 0).key(0.9f, -11).key(2.2f, -15)))                  // la cabeza se quiebra, y la camara con ella
            .morph(0.8f, Ease.SMOOTHER)
            .shot(shot(f, 2.8f, v(3.2, -3.2, 1.0), v(3.6, 2.6, 1.4), 1.4, 60, 60, 0.20, 3))   // reverencia, orbita
            .morph(0.8f, Ease.SMOOTHER)
            .shot(shot(f, 3.0f, v(5, 0.8, 0.5), v(8.5, 0, 2.2), 2.0, 62, 80, 0.45, 4))        // las manos se despliegan
            .bars(Track.constant(0.11f))
            .build();
    }

    /** 11 s (220 ticks): el jefe caido; las manos reaccionan y la camara se aleja sin mostrar una muerte. */
    private static Sequence ending(Frame f) {
        return Sequence.begin()
            .shot(shot(f.spider(), 3.2f, v(8, -3, 2.8), v(6.5, -1.5, 2.0), 1.2, 68, 60, 0.45, 10))
            .cut()
            .shot(shot(f.spider(), 4.0f, v(2.6, 0.9, 0.7), v(2.0, 0.5, 0.8), 0.8, 52, 42, 0.20, 11))
            .cut()
            .shot(shot(f.spider(), 3.8f, v(3, -0.4, 1.0), v(9.5, -0.4, 3.5), 0.8, 55, 72, 0.08, 12))
            .bars(Track.constant(0.11f))
            .build();
    }

    /** 9 s (180 ticks), sincronizada con la animacion "possession": paso a la segunda fase. */
    private static Sequence possession(Frame f) {
        return Sequence.begin()
            .shot(shot(f, 2.4f, v(3.0, 0.6, 1.4), v(1.7, 0.2, 1.6), 1.55, 55, 42, 0.60, 13)
                .roll(Track.scalar().key(0, 0).key(1.2f, 14).key(2.4f, -9)))                  // pierde el control
            .cut()
            .shot(shot(f, 2.6f, v(-2.5, 3.5, 2.2), v(2.5, 3.5, 1.2), 1.3, 68, 62, 0.45, 14))   // las voces lo rodean
            .cut()
            .shot(shot(f, 2.0f, v(2.0, -0.5, 6.0), v(1.2, 0.3, 4.5), 1.0, 80, 66, 0.70, 15))   // desde arriba
            .flash(0.5f, 0x6A22B8, 0.8f)
            .shot(shot(f, 2.0f, v(4, 0, 0.5), v(9, 0, 3.0), 2.2, 62, 86, 1.00, 16))            // las manos toman la sala
            .bars(Track.constant(0.11f))
            .build();
    }

    /** 14.25 s: "transform" hasta el tick 180 (9 s, destello) y "reveal" de la forma aracnida. */
    private static Sequence transform(Frame f) {
        return Sequence.begin()
            .shot(shot(f, 2.6f, v(3.2, 1.2, 1.2), v(2.4, 0.6, 1.5), 1.3, 60, 50, 0.35, 5))
            .morph(0.8f, Ease.SMOOTHER)
            .shot(shot(f, 3.4f, v(4.5, 4.5, 2.6), v(4.5, -4.5, 1.2), 1.1, 65, 65, 0.50, 6))
            .cut()
            .shot(shot(f, 3.0f, v(6, -1.5, 0.3), v(2.8, -0.4, 0.5), 1.0, 75, 48, 1.00, 7))
            .flash(0.9f, 0x6A22B8, 1.0f)                                                      // oculta el cambio de modelo
            .shot(shot(f.spider(), 2.6f, v(7.5, 3, 3.5), v(7, 1.5, 2.2), 1.4, 70, 65, 0.50, 8))
            .morph(0.8f, Ease.SMOOTHER)
            .shot(shot(f.spider(), 2.65f, v(5, -0.8, 0.4), v(9, -0.5, 1.0), 2.0, 60, 82, 0.90, 9))
            .bars(Track.constant(0.11f))
            .build();
    }
}
