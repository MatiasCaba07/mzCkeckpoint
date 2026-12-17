package com.mzcheckpoint.leviathan;

import net.minecraft.world.phys.Vec3;

/** Steering request of the director for ONE tick (read by LeviathanEntity#steer). null target / -1 values = normal patrol. clearance = minimum height of the body centre above the ground. */
final class Steer {
    Vec3 target;
    double speed = -1, accel = -1, clearance = 8.0;
    float yawStep = -1, pitchMax = -1, pitchStep = -1;
    /** Scripted strike path: while set, the entity follows it instead of steering (survives {@link #reset()}; the director clears it when the strike ends). */
    com.mzcheckpoint.leviathan.fight.DivePath dive;

    void reset() { target = null; speed = -1; accel = -1; clearance = 8.0; yawStep = -1; pitchMax = -1; pitchStep = -1; }
}
