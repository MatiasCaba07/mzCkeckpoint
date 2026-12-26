package com.mzcheckpoint.weapon.whip;

import com.mzcheckpoint.weapon.whip.WhipRope.V;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Bridge between the pure rope and the Minecraft world; used on both sides. */
public final class WhipWorld {
    private WhipWorld() {}

    public static V v(Vec3 p) { return new V(p.x, p.y, p.z); }
    public static Vec3 vec(V p) { return new Vec3(p.x(), p.y(), p.z()); }

    public static V forward(LivingEntity e) {
        double yaw = Math.toRadians(e.yBodyRot);
        return new V(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    /** Approximate position of the hand that holds the handle. */
    public static Vec3 hand(LivingEntity e, float partial) {
        Vec3 hold = e.getRopeHoldPosition(partial);
        double yaw = Math.toRadians(Mth.lerp(partial, e.yBodyRotO, e.yBodyRot));
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        double side = e.getMainArm() == HumanoidArm.LEFT ? -0.14 : 0.14;
        return hold.add(right.scale(side)).add(fwd.scale(0.35)).add(0, 0.08, 0);
    }

    public static Vec3 centre(Entity e) { return e.position().add(0, e.getBbHeight() * 0.5, 0); }

    public static WhipRope.Solid solid(Entity owner) {
        return (from, to) -> {
            BlockHitResult hit = owner.level().clip(new ClipContext(vec(from), vec(to), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
            if (hit.getType() != HitResult.Type.BLOCK) return null;
            Direction face = hit.getDirection();
            return new WhipRope.Hit(v(hit.getLocation()), new V(face.getStepX(), face.getStepY(), face.getStepZ()));
        };
    }
}
