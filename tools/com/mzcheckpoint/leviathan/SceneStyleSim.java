package com.mzcheckpoint.leviathan;

import com.mzcheckpoint.leviathan.SceneScript.Shot;

public class SceneStyleSim {
    static int bad = 0, n = 0;
    static void ok(boolean c, String m) { n++; if (!c) { bad++; System.out.println("FALLA: " + m); } }
    public static void main(String[] a) {
        SceneScript s = SceneBuilder.intro(0, 70, 0, 0, 1, 0); int total = s.total(), shots = s.shots.size();
        SceneStyle.trailer(s);
        ok(s.total() == total && s.shots.size() == shots, "duraciones y numero de planos intactos");
        boolean fovOk = true, rollOk = true, last = true; float maxFov = 0;
        for (Shot h : s.shots) { fovOk &= h.fov0 >= SceneStyle.FOV_MIN - 1e-4 && h.fov0 <= SceneStyle.FOV_MAX + 1e-4 && h.fov1 >= SceneStyle.FOV_MIN - 1e-4 && h.fov1 <= SceneStyle.FOV_MAX + 1e-4; maxFov = Math.max(maxFov, h.fov0);
            rollOk &= Math.abs(h.roll0) <= 20 && Math.abs(h.roll1) <= 20; }
        Shot l = s.shots.get(s.shots.size() - 1); last = l.toPlayer && l.roll1 == 0F && l.fov1 == 1F;
        ok(fovOk, "lente dentro de [0.85,1.7]"); ok(rollOk, "inclinacion maxima 20 grados"); ok(last, "el ultimo plano nivela y devuelve la lente al jugador"); ok(maxFov > 1.1F, "hay planos de gran angular");
        ok(SceneStyle.wide(0.42F) >= 0.85F && SceneStyle.wide(1.3F) > 1.3F - 0.01F - 0.5F, "wide() acotado");
        // idempotencia razonable: dos veces no sale de rango
        SceneStyle.trailer(s); boolean r2 = true; for (Shot h : s.shots) r2 &= h.fov0 <= SceneStyle.FOV_MAX + 1e-4 && Math.abs(h.roll0) <= 20; ok(r2, "aplicar dos veces sigue en rango");
        System.out.println((bad == 0 ? "OK " : "FALLO ") + n + " comprobaciones, " + bad + " fallos");
    }
}
