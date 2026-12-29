package com.mzcheckpoint.cinematic;

import com.mzcheckpoint.cinematic.DeathScene.Category;

/** Pruebas de las categorías de muerte, el nivel mínimo, los planes de cámara y las poses (lógica pura). Escrita sin ejecutar. */
public class DeathSceneSim {
    static int checks = 0;
    static void ok(boolean c, String m) { checks++; if (!c) throw new AssertionError("FALLA: " + m); }

    public static void main(String[] a) {
        ok(DeathScene.classify(1, 0, false, false, false) == Category.ACCIDENT, "caída sin atacante = accidente");
        ok(DeathScene.classify(4, DeathScene.ATK_ARMED, false, false, false) == Category.COMBAT, "atacante armado = combate");
        ok(DeathScene.classify(4, DeathScene.ATK_CREATURE, false, false, false) == Category.CREATURE, "criatura");
        ok(DeathScene.classify(4, DeathScene.ATK_ARMED, true, true, true) == Category.BOSS, "el jefe gana a todo");
        ok(DeathScene.classify(0, 0, false, true, true) == Category.CINEMATIC, "cinemática gana a narrativa");
        ok(DeathScene.max(Category.COMBAT, Category.NARRATIVE) == Category.NARRATIVE, "max por prioridad");
        ok(DeathScene.tier(0, Category.COMBAT) == 0 && DeathScene.tier(0, Category.BOSS) == 1 && DeathScene.tier(2, Category.BOSS) == 2, "nivel mínimo");
        ok(!DeathScene.hasScene(0) && DeathScene.hasScene(1) && DeathScene.hasScene(2), "el parpadeo corto no tiene escena");
        for (Category c : Category.values()) {
            DeathScene.Plan p = DeathScene.plan(c);
            ok(p.category() == c && !p.shots().isEmpty(), "plan de " + c);
            ok(DeathScene.maxSceneS(p) > 2f && DeathScene.maxSceneS(p) < 12f, "duración razonable de " + c);
            for (DeathScene.ShotSpec s : p.shots()) ok(s.dur() > 0 && s.fov0() > 10 && s.fov1() < 120, "plano válido de " + c);
            ok(DeathScene.poseFor(c) != DeathScene.POSE_NONE, "pose de " + c);
            ok(p.sound() != null && p.sound().startsWith("death_"), "sonido propio de " + c);
            float[] tr = {0f}; for (DeathScene.ShotSpec s : p.shots()) tr[0] += s.dur(); ok(tr[0] > 0, "duración de planos de " + c);
        }
        ok(DeathScene.fromOrdinal(-1) == Category.BOSS && DeathScene.fromOrdinal(99) != null, "ordinal fuera de rango no revienta");
        DeathScene.Plan bp = DeathScene.plan(Category.BOSS); float tot = DeathScene.totalS(bp);
        ok(tot > 4f && DeathScene.fadeOut(0f, tot) == 0f && DeathScene.fadeOut(tot, tot) == 1f && DeathScene.fadeOut(tot - 0.25f, tot) > 0.4f, "fundido final");
        float[] o = new float[2];
        DeathScene.arm(DeathScene.POSE_COMBAT, false, o); float r = o[1];
        DeathScene.arm(DeathScene.POSE_COMBAT, true, o);
        ok(r > 0 && o[1] < 0, "los brazos se espejan");
        System.out.println("DeathSceneSim: " + checks + " comprobaciones OK");
    }
}
