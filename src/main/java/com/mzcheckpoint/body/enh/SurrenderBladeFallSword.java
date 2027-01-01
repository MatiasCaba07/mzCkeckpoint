/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Map;

public final class SurrenderBladeFallSword extends SurrenderBladeClip {
   public static final String ID = "blade.fall_on_sword";
   private final Map<String, SurrenderWeaponFloor.Fixes> fixes = SurrenderBladeImpale.cache();

   public SurrenderBladeFallSword() {
      super("blade.fall_on_sword");
   }

   @Override
   public SurrenderPose sample(double tick, SurrenderSetup setup) {
      SurrenderPose pose = super.sample(tick, setup);
      if (!(tick > this.fallStart(setup))) {
         return pose;
      } else {
         SurrenderBladeShape shape = this.program(setup).shape;
         SurrenderWeaponFloor.Fixes fix = this.fixes
            .computeIfAbsent(
               setup.encode(),
               k -> SurrenderWeaponFloor.sequence(
                  this.fallStart(setup), this.duration(setup), 0.25, t -> SurrenderBladeImpale.probe(super.sample(t, setup), setup, shape)
               )
            );
         return SurrenderBladeImpale.rested(pose, tick, setup, shape, fix);
      }
   }

   @Override
   protected void compose(SurrenderBladeClip.Program p, SurrenderSetup s) {
      p.shape = SurrenderBladeMoves.shape(s, SurrenderBladeShape.SWORD);
      p.hinge = SurrenderBladeRig.V.X;
      p.settleSpace = SurrenderBladeRig.Space.MODEL;
      double k = SurrenderBladeMoves.tempo(p, 61);
      double side = s.clearLeft() >= s.clearRight() ? 1.0 : -1.0;
      p.at(0.0);
      SurrenderBladeMoves.stand(p);
      p.flats(
         SurrenderBladeClip.C.CAM_D,
         3.0,
         SurrenderBladeClip.C.CAM_YAW,
         1.85,
         SurrenderBladeClip.C.CAM_PITCH,
         0.2,
         SurrenderBladeClip.C.CAM_X,
         0,
         SurrenderBladeClip.C.CAM_Y,
         1.0,
         SurrenderBladeClip.C.CAM_Z,
         0.45
      );
      SurrenderBladeMoves.draw(p, 16.0 * k, "hip");
      p.after(3.0).phase().set(SurrenderBladeClip.C.HEAD_PITCH, 0.3);
      SurrenderBladeMoves.breathe(p, 0.7, 0.35);
      p.after(5.0 * k);
      SurrenderBladeSeppuku.kneel(p, k);
      double a = p.t + 2.0;
      p.at(a).phase();
      double length = p.shape.length();
      SurrenderBladeRig.V heart = new SurrenderBladeRig.V(1.5, 4.4, -2.0);
      double drop = p.peek(a).bones()[4].t().y();
      double floor = SurrenderBladeImpale.floor(s);
      double rise = floor - 0.3 - (heart.y() + drop);
      double pitch = -Math.asin(Math.min(0.95, rise / (length - 0.4)));
      double planted = -(Math.PI + pitch);
      SurrenderBladeRig.V carry = new SurrenderBladeRig.V(-2.2, 6.0, -8.5);
      p.at(a)
         .flats(SurrenderBladeClip.C.I_CUSTOM, 0, SurrenderBladeClip.C.R_IK, 0, SurrenderBladeClip.C.R_ITEM, 0, SurrenderBladeClip.C.I_DRIVE, 0)
         .matchVanilla();
      p.at(a + 8.0 * k)
         .set(
            SurrenderBladeClip.C.I_HOLD,
            0.14,
            SurrenderBladeClip.C.I_YAW,
            0.4,
            SurrenderBladeClip.C.I_PITCH,
            0.6,
            SurrenderBladeClip.C.I_ROLL,
            0,
            SurrenderBladeClip.C.R_IK,
            1,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.35
         )
         .hand(false, carry);
      double b = a + 12.0 * k;
      p.at(b).phase().flats(SurrenderBladeClip.C.I_DRIVE, 0, SurrenderBladeClip.C.R_ITEM, 0).bladeFlat(carry, 0.4, 0.6, 0.0, 0.14);
      p.at(b + 3.0 * k).flats(SurrenderBladeClip.C.I_DRIVE, 1, SurrenderBladeClip.C.R_ITEM, 1);
      SurrenderBladeRig.V butt = new SurrenderBladeRig.V(0.4, floor - drop - 0.5, -8.5);
      SurrenderBladeRig.V midTip = butt.add(SurrenderBladeRig.V.direction(0.0, -1.35).scale(length));
      p.at(b + 10.0 * k)
         .tip(midTip, 0.0, -1.35, 0.0)
         .set(SurrenderBladeClip.C.I_HOLD, 0.32, SurrenderBladeClip.C.BEND, 0.12, SurrenderBladeClip.C.HEAD_PITCH, 0.35);
      p.event(SurrenderEvent.Type.CONTACT, -1, 0.3, "pommel_ground");
      SurrenderBladeRig.V tip = heart.add(SurrenderBladeRig.V.direction(0.0, planted).scale(-0.3));
      p.at(b + 20.0 * k)
         .tip(tip, 0.0, planted, 0.0)
         .set(SurrenderBladeClip.C.I_HOLD, 0.6, SurrenderBladeClip.C.BEND, 0.04, SurrenderBladeClip.C.HEAD_PITCH, 0.5, SurrenderBladeClip.C.CAM_D, 2.7);
      double c = b + 24.0 * k;
      p.at(c)
         .phase()
         .hold(
            SurrenderBladeClip.C.I_TX,
            SurrenderBladeClip.C.I_TY,
            SurrenderBladeClip.C.I_TZ,
            SurrenderBladeClip.C.I_TYAW,
            SurrenderBladeClip.C.I_TPITCH,
            SurrenderBladeClip.C.I_TROLL,
            SurrenderBladeClip.C.I_HOLD
         );
      SurrenderBladeImpale.ground(p, floor, b + 10.0 * k, c);
      boolean mirrored = p.mirror;
      p.mirror = false;
      SurrenderBladeRig.V model = p.peek(c).tip();
      p.mirror = mirrored;
      p.at(c)
         .flats(
            SurrenderBladeClip.C.I_SETTLE,
            0,
            SurrenderBladeClip.C.I_SX,
            model.x(),
            SurrenderBladeClip.C.I_SY,
            model.y(),
            SurrenderBladeClip.C.I_SZ,
            model.z(),
            SurrenderBladeClip.C.I_SYAW,
            0,
            SurrenderBladeClip.C.I_SPITCH,
            SurrenderBladeImpale.plant(p, floor, model, planted),
            SurrenderBladeClip.C.I_SROLL,
            0
         );
      p.at(c + 2.0 * k).flat(SurrenderBladeClip.C.I_SETTLE, 1.0);
      p.set(SurrenderBladeClip.C.R_TREMOR, 0.14);
      SurrenderBladeMoves.breathe(p, 1.2, 0.55);
      p.event(SurrenderEvent.Type.CONTACT, 4, 0.3, "blade.touch");
      p.at(c + 16.0 * k).set(SurrenderBladeClip.C.HEAD_PITCH, 0.2, SurrenderBladeClip.C.R_TREMOR, 0.3, SurrenderBladeClip.C.BEND, -0.04);
      SurrenderBladeMoves.breathe(p, 0.6, 0.9);
      p.at(c + 26.0 * k).set(SurrenderBladeClip.C.HEAD_PITCH, 0.55, SurrenderBladeClip.C.R_TREMOR, 0.05, SurrenderBladeClip.C.BEND, 0.03);
      double f = c + 30.0 * k;
      p.at(f).phase().hold(SurrenderBladeClip.C.BEND, SurrenderBladeClip.C.HEAD_PITCH, SurrenderBladeClip.C.HIP_Z).noReturn();
      p.at(f + 5.0)
         .hit(SurrenderBladeClip.C.BEND, 0.42)
         .hit(SurrenderBladeClip.C.HIP_Z, -1.2)
         .set(SurrenderBladeClip.C.HEAD_PITCH, 0.75, SurrenderBladeClip.C.R_TREMOR, 0, SurrenderBladeClip.C.CAM_D, 2.6);
      p.event(SurrenderEvent.Type.WOUND, 4, 0.95, "stab:heart");
      p.event(SurrenderEvent.Type.BLOOD, 4, 0.8, "spurt");
      p.event(SurrenderEvent.Type.SOUND, 4, 1.0, "heart");
      double g = f + 5.0;
      p.at(g).phase();
      p.at(g + 7.0 * k)
         .set(
            SurrenderBladeClip.C.R_ITEM,
            0,
            SurrenderBladeClip.C.R_IK,
            0,
            SurrenderBladeClip.C.R_RX,
            -0.25,
            SurrenderBladeClip.C.R_RZ,
            0.3,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.6,
            SurrenderBladeClip.C.BREATH,
            0.5
         );
      SurrenderBladeMoves.breathe(p, 1.8, 0.5);
      p.event(SurrenderEvent.Type.SOUND, -1, 0.6, "gurgle");
      p.at(g + 13.0 * k)
         .set(
            SurrenderBladeClip.C.BEND,
            0.56,
            SurrenderBladeClip.C.HIP_Z,
            -1.7,
            SurrenderBladeClip.C.HEAD_ROLL,
            side * 0.18,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.7,
            SurrenderBladeClip.C.CAM_D,
            3.0,
            SurrenderBladeClip.C.CAM_PITCH,
            0.35
         );
      SurrenderBladeImpale.lodge(p, floor, g, g + 13.0 * k);
      p.at(g + 13.0 * k).fall(SurrenderRagdoll.Push.toward(side, -0.3, 0.024, 4), 4);
      p.at(g + 22.0 * k).event(SurrenderEvent.Type.DEATH, -1, 1.0, "");
      p.at(g + 22.0 * k).end();
   }
}
