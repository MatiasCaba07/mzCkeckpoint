/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class SurrenderBladeSpade extends SurrenderBladeClip {
   public static final String ID = "blade.spade_throat";

   public SurrenderBladeSpade() {
      super("blade.spade_throat");
   }

   @Override
   protected void compose(SurrenderBladeClip.Program p, SurrenderSetup s) {
      p.shape = SurrenderBladeShape.SHOVEL;
      p.hinge = SurrenderBladeRig.V.Y;
      boolean two = SurrenderBladeMoves.twoHands(s);
      double k = SurrenderBladeMoves.tempo(p, 41);
      double yaw = two ? 2.55 : -1.8;
      double pitch = two ? -0.2 : -0.6;
      double main = two ? 0.36 : 0.6;
      double off = 0.68;
      SurrenderBladeRig.V throat = new SurrenderBladeRig.V(0.0, -0.6, -3.4);
      p.at(0.0);
      SurrenderBladeMoves.stand(p);
      p.flats(
         SurrenderBladeClip.C.CAM_D,
         2.8,
         SurrenderBladeClip.C.CAM_YAW,
         2.2,
         SurrenderBladeClip.C.CAM_PITCH,
         0.16,
         SurrenderBladeClip.C.CAM_X,
         0,
         SurrenderBladeClip.C.CAM_Y,
         1.4,
         SurrenderBladeClip.C.CAM_Z,
         0.25
      );
      SurrenderBladeMoves.draw(p, 15.0 * k, "back");
      p.after(3.0).phase().set(SurrenderBladeClip.C.HEAD_PITCH, 0.3);
      SurrenderBladeMoves.breathe(p, 0.7, 0.35);
      p.after(6.0 * k);
      double a = p.t;
      p.phase();
      SurrenderBladeRig.V carry = new SurrenderBladeRig.V(-3.0, 6.0, -8.5);
      p.at(a)
         .flats(
            SurrenderBladeClip.C.I_CUSTOM,
            0,
            SurrenderBladeClip.C.R_IK,
            0,
            SurrenderBladeClip.C.R_ITEM,
            0,
            SurrenderBladeClip.C.I_DRIVE,
            0,
            SurrenderBladeClip.C.L_ITEM,
            0
         )
         .matchVanilla();
      p.at(a + 9.0 * k)
         .set(
            SurrenderBladeClip.C.I_HOLD,
            main,
            SurrenderBladeClip.C.I_YAW,
            1.2,
            SurrenderBladeClip.C.I_PITCH,
            0.1,
            SurrenderBladeClip.C.I_ROLL,
            0,
            SurrenderBladeClip.C.R_IK,
            1,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.3
         )
         .hand(false, carry);
      p.at(a + 15.0 * k)
         .hold(SurrenderBladeClip.C.I_YAW, SurrenderBladeClip.C.I_PITCH, SurrenderBladeClip.C.R_X, SurrenderBladeClip.C.R_Y, SurrenderBladeClip.C.R_Z);
      double b = a + 18.0 * k;
      p.at(b).phase().flats(SurrenderBladeClip.C.I_DRIVE, 0, SurrenderBladeClip.C.R_ITEM, 0).bladeFlat(carry, 1.2, 0.1, 0.0, main);
      p.at(b + 3.0 * k).flats(SurrenderBladeClip.C.I_DRIVE, 1, SurrenderBladeClip.C.R_ITEM, 1);
      if (two) {
         p.at(b + 4.0 * k).flat(SurrenderBladeClip.C.L_ITEM, 0.0).at(b + 10.0 * k).set(SurrenderBladeClip.C.L_ITEM, 1, SurrenderBladeClip.C.L_FRAC, off);
      }

      SurrenderBladeRig.V impact = p.handFor(throat, yaw, pitch, 0.0, main);
      SurrenderBladeRig.V back = impact.sub(SurrenderBladeRig.V.direction(yaw, pitch).scale(4.5));
      p.at(b + 14.0 * k)
         .blade(back.add(new SurrenderBladeRig.V(0.0, 1.0, 0.0)), yaw, pitch + 0.1, 0.0, main)
         .set(SurrenderBladeClip.C.HEAD_PITCH, -0.1, SurrenderBladeClip.C.HEAD_ROLL, -0.05);
      double h = b + 18.0 * k;
      p.at(h)
         .phase()
         .hold(
            SurrenderBladeClip.C.I_TX,
            SurrenderBladeClip.C.I_TY,
            SurrenderBladeClip.C.I_TZ,
            SurrenderBladeClip.C.I_TYAW,
            SurrenderBladeClip.C.I_TPITCH,
            SurrenderBladeClip.C.I_TROLL
         )
         .set(SurrenderBladeClip.C.R_TREMOR, 0.15, SurrenderBladeClip.C.L_TREMOR, 0.15);
      SurrenderBladeMoves.breathe(p, 1.0, 0.55);
      p.at(h + 10.0 * k)
         .blade(impact.sub(SurrenderBladeRig.V.direction(yaw, pitch).scale(1.2)), yaw, pitch, 0.0, main)
         .set(SurrenderBladeClip.C.HEAD_PITCH, -0.25, SurrenderBladeClip.C.R_TREMOR, 0.3, SurrenderBladeClip.C.L_TREMOR, 0.3);
      p.event(SurrenderEvent.Type.CONTACT, 0, 0.3, "blade.touch");
      p.at(h + 20.0 * k)
         .blade(back, yaw, pitch, 0.0, main)
         .set(SurrenderBladeClip.C.HEAD_PITCH, -0.3, SurrenderBladeClip.C.BEND, -0.06, SurrenderBladeClip.C.R_TREMOR, 0.05, SurrenderBladeClip.C.L_TREMOR, 0.05);
      SurrenderBladeMoves.breathe(p, 0.5, 0.9);
      double go = h + 24.0 * k;
      p.at(go)
         .phase()
         .hold(
            SurrenderBladeClip.C.I_TX,
            SurrenderBladeClip.C.I_TY,
            SurrenderBladeClip.C.I_TZ,
            SurrenderBladeClip.C.I_TYAW,
            SurrenderBladeClip.C.I_TPITCH,
            SurrenderBladeClip.C.I_TROLL,
            SurrenderBladeClip.C.BEND,
            SurrenderBladeClip.C.HEAD_PITCH
         )
         .noReturn();
      SurrenderBladeRig.V deep = p.tipFor(impact.add(SurrenderBladeRig.V.direction(yaw, pitch).scale(1.6)), yaw, pitch, 0.0, main);
      p.at(go + 3.0)
         .hit(SurrenderBladeClip.C.I_TX, deep.x())
         .hit(SurrenderBladeClip.C.I_TY, deep.y())
         .hit(SurrenderBladeClip.C.I_TZ, deep.z())
         .hit(SurrenderBladeClip.C.BEND, 0.12)
         .hit(SurrenderBladeClip.C.HEAD_PITCH, -0.45)
         .set(SurrenderBladeClip.C.R_TREMOR, 0, SurrenderBladeClip.C.L_TREMOR, 0);
      p.event(SurrenderEvent.Type.IMPACT, 0, 1.0, "spade_hit");
      p.event(SurrenderEvent.Type.WOUND, 0, 0.9, "chop:throat");
      p.event(SurrenderEvent.Type.BLOOD, 0, 0.9, "arterial");
      p.event(SurrenderEvent.Type.SOUND, 0, 1.0, "spade_hit");
      double r = go + 3.0;
      p.at(r).phase();
      p.at(r + 5.0)
         .blade(back.add(new SurrenderBladeRig.V(0.0, 3.0, 0.0)), yaw, pitch + 0.5, 0.0, main)
         .set(SurrenderBladeClip.C.HEAD_PITCH, 0.2, SurrenderBladeClip.C.BEND, 0.2);
      p.at(r + 9.0)
         .set(
            SurrenderBladeClip.C.I_DRIVE,
            0,
            SurrenderBladeClip.C.R_ITEM,
            0,
            SurrenderBladeClip.C.L_ITEM,
            0,
            SurrenderBladeClip.C.R_IK,
            1,
            SurrenderBladeClip.C.I_YAW,
            0.6,
            SurrenderBladeClip.C.I_PITCH,
            1.2,
            SurrenderBladeClip.C.L_IK,
            0
         )
         .hand(false, new SurrenderBladeRig.V(-5.0, 9.0, -5.0));
      p.at(r + 16.0)
         .set(
            SurrenderBladeClip.C.R_IK,
            0,
            SurrenderBladeClip.C.R_RX,
            -0.1,
            SurrenderBladeClip.C.R_RZ,
            0.2,
            SurrenderBladeClip.C.L_RX,
            -0.9,
            SurrenderBladeClip.C.L_RZ,
            -0.3,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.45,
            SurrenderBladeClip.C.BREATH,
            0.7
         );
      p.event(SurrenderEvent.Type.SOUND, -1, 0.7, "gurgle");
      SurrenderBladeMoves.breathe(p, 2.0, 0.7);
      p.at(r + 26.0 * k).event(SurrenderEvent.Type.BLOOD, 0, 0.6, "pulse");
      SurrenderBladeMoves.fallDown(p, s, k, false, false);
   }
}
