package com.mzcheckpoint.client.npc;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;

/**
 * Modelo de un vecino: todo sale de sus archivos. Animaciones base "breathe", "idle", "walk" y "turn"; las demás son gestos.
 * Huesos reconocidos: "head" sigue la mirada, los "face_..." son las expresiones y los "prop_..." son utensilios que solo se
 * ven mientras el gesto actual los anima.
 */
public final class VillagerModel extends EntityModel<VillagerRenderer.State> {
    /** Segundos que dura una vuelta de la marcha, medidos en walkAnimationPos (la de las piernas del juego). */
    private static final float STRIDE = 9.4F;

    private final BlockbenchModel model;
    private final BlockbenchAnimations animations;

    public VillagerModel(BlockbenchModel model, BlockbenchAnimations animations) {
        super(model.root());
        this.model = model;
        this.animations = animations;
    }

    @Override
    public void setupAnim(VillagerRenderer.State s) {
        super.setupAnim(s);
        resetPose();
        float time = s.ageInTicks / 20.0F;
        // mientras hace un gesto, la pose de reposo pesa menos para no sumar brazos sobre brazos
        float busy = (s.gesture.isEmpty() ? 0 : s.blend) + (s.previous.isEmpty() ? 0 : 1.0F - s.blend);
        animations.apply("breathe", time, 1.0F, model.bones());
        animations.apply("idle", time, (1.0F - s.walk) * (1.0F - Math.min(1.0F, busy)), model.bones());
        animations.apply("walk", s.walkPosition / STRIDE, s.walk, model.bones());
        animations.apply("turn", time, s.turn, model.bones());
        if (!s.previous.isEmpty() && s.blend < 1.0F) animations.apply(s.previous, s.previousSeconds, 1.0F - s.blend, model.bones());
        if (!s.gesture.isEmpty()) animations.apply(s.gesture, s.gestureSeconds, s.blend, model.bones());
        ModelPart head = model.bones().get("head");
        if (head != null) {
            head.yRot += s.yRot * (float) (Math.PI / 180.0);
            head.xRot += s.xRot * (float) (Math.PI / 180.0);
        }
        String face = "face_" + s.expression;
        boolean hasFace = model.bones().containsKey(face);
        model.bones().forEach((name, part) -> {
            if (name.startsWith("face_")) part.visible = name.equals(hasFace ? face : "face_neutral");
            else if (name.startsWith("prop_")) part.visible = !s.gesture.isEmpty() && animations.uses(s.gesture, name);
        });
    }
}
