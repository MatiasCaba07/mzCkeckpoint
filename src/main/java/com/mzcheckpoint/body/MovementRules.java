package com.mzcheckpoint.body;

/** Restricciones de movimiento y uso de brazos derivadas del estado del cuerpo (§7). Lógica pura. */
public final class MovementRules {
    private MovementRules() {}

    public record Result(double walkMultiplier, boolean sprintAllowed, double sprintMultiplier, double jumpMultiplier,
                         boolean crawl, boolean armLUsable, boolean armRUsable) {}

    public static Result of(BodyState s) {
        BodyBalance b = s.balance();
        boolean legL = s.isLost(BodyPart.LEG_L), legR = s.isLost(BodyPart.LEG_R);
        boolean footL = s.isLost(BodyPart.FOOT_L), footR = s.isLost(BodyPart.FOOT_R);
        boolean crawl = footL && footR;
        double walk = 1, sprint = 1, jump = 1;
        boolean sprintOk = true;
        if (crawl) {
            walk = b.moveCrawl(); sprintOk = false; jump = 0;
        } else if (legL || legR) {
            walk = b.moveLegWalk(); sprintOk = false; jump = b.jumpLeg();
        } else if (footL || footR) {
            walk = b.moveFootWalk(); sprint = b.moveFootSprint(); jump = b.jumpFoot();
        }
        double blood = s.blood();
        if (blood < 20) walk *= b.bloodSlowBelow20();
        else if (blood < 40) walk *= b.bloodSlowBelow40();
        return new Result(walk, sprintOk, sprint, jump, crawl,
            !s.isLost(BodyPart.ARM_L), !s.isLost(BodyPart.ARM_R));
    }
}
