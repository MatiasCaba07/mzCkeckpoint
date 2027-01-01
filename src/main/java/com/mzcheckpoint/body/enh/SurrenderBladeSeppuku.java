/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class SurrenderBladeSeppuku extends SurrenderBladeClip {
   public static final String ID = "blade.seppuku";

   public SurrenderBladeSeppuku() {
      super("blade.seppuku");
   }

   @Override
   protected void compose(SurrenderBladeClip.Program p, SurrenderSetup s) {
      p.shape = SurrenderBladeShape.SWORD;
      boolean seat = SurrenderBladeMoves.seated(s);
      double k = SurrenderBladeMoves.tempo(p, 1);
      p.at(0.0);
      SurrenderBladeMoves.stand(p);
      p.flats(
         SurrenderBladeClip.C.CAM_D,
         3.1,
         SurrenderBladeClip.C.CAM_YAW,
         2.35,
         SurrenderBladeClip.C.CAM_PITCH,
         0.22,
         SurrenderBladeClip.C.CAM_X,
         0,
         SurrenderBladeClip.C.CAM_Y,
         1.15,
         SurrenderBladeClip.C.CAM_Z,
         0.25
      );
      SurrenderBladeMoves.draw(p, 16.0 * k, "hip");
      p.after(4.0).set(SurrenderBladeClip.C.HEAD_PITCH, 0.3, SurrenderBladeClip.C.BEND, 0.03);
      SurrenderBladeMoves.breathe(p, 0.8, 0.35);
      p.after(6.0 * k);
      if (!seat) {
         kneel(p, k);
      }

      double a = p.t;
      p.phase();
      p.at(a).flats(SurrenderBladeClip.C.I_CUSTOM, 0, SurrenderBladeClip.C.R_IK, 0, SurrenderBladeClip.C.L_ITEM, 0).matchVanilla();
      p.at(a + 5.0 * k)
         .set(
            SurrenderBladeClip.C.I_HOLD,
            0.12,
            SurrenderBladeClip.C.I_YAW,
            1.0,
            SurrenderBladeClip.C.I_PITCH,
            -0.1,
            SurrenderBladeClip.C.I_ROLL,
            0,
            SurrenderBladeClip.C.R_IK,
            1,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.32,
            SurrenderBladeClip.C.HEAD_YAW,
            0.1
         )
         .hand(false, new SurrenderBladeRig.V(-3.0, 7.0, -7.5));
      p.at(a + 14.0 * k)
         .set(
            SurrenderBladeClip.C.I_YAW,
            1.5,
            SurrenderBladeClip.C.I_PITCH,
            -0.04,
            SurrenderBladeClip.C.HEAD_YAW,
            0.22,
            SurrenderBladeClip.C.L_ITEM,
            1,
            SurrenderBladeClip.C.L_FRAC,
            0.55
         )
         .hand(false, new SurrenderBladeRig.V(-2.5, 6.4, -8.2));
      p.at(a + 22.0 * k)
         .hold(
            SurrenderBladeClip.C.I_YAW,
            SurrenderBladeClip.C.I_PITCH,
            SurrenderBladeClip.C.R_X,
            SurrenderBladeClip.C.R_Y,
            SurrenderBladeClip.C.R_Z,
            SurrenderBladeClip.C.L_ITEM,
            SurrenderBladeClip.C.L_FRAC
         )
         .set(SurrenderBladeClip.C.HEAD_PITCH, 0.38, SurrenderBladeClip.C.HEAD_YAW, 0.3);
      SurrenderBladeMoves.breathe(p, 1.2, 0.3);
      double t = a + 26.0 * k;
      p.at(t).phase();
      p.at(t)
         .flats(SurrenderBladeClip.C.I_DRIVE, 0, SurrenderBladeClip.C.R_ITEM, 0, SurrenderBladeClip.C.L_FRAC, 0.55)
         .bladeFlat(new SurrenderBladeRig.V(-2.5, 6.4, -8.2), 1.5, -0.04, 0.0, 0.12);
      p.at(t + 3.0 * k).flats(SurrenderBladeClip.C.I_DRIVE, 1, SurrenderBladeClip.C.R_ITEM, 1);
      p.at(t + 7.0 * k).set(SurrenderBladeClip.C.R_ITEM, 0, SurrenderBladeClip.C.L_FRAC, 0.53).hand(false, new SurrenderBladeRig.V(-3.0, 4.0, -7.0));
      p.at(t + 8.0 * k).step(SurrenderBladeClip.C.I_HOLD, 0.76);
      p.at(t + 12.0 * k).hand(false, new SurrenderBladeRig.V(1.0, 4.5, -8.5)).set(SurrenderBladeClip.C.HEAD_YAW, 0.15);
      p.at(t + 14.0 * k).blade(new SurrenderBladeRig.V(4.6, 6.4, -8.8), 2.6, 0.15, 0.9, 0.53);
      p.at(t + 19.0 * k)
         .set(
            SurrenderBladeClip.C.R_ITEM,
            1,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.48,
            SurrenderBladeClip.C.HEAD_YAW,
            0.05,
            SurrenderBladeClip.C.CAM_D,
            2.6,
            SurrenderBladeClip.C.CAM_YAW,
            2.15,
            SurrenderBladeClip.C.CAM_PITCH,
            0.3
         );
      p.at(t + 23.0 * k).blade(new SurrenderBladeRig.V(4.5, 5.9, -9.7), 3.38, 0.32, 1.55, 0.53).set(SurrenderBladeClip.C.L_FRAC, 0.52);
      double r = t + 27.0 * k;
      p.at(r).phase();
      p.at(r)
         .hold(
            SurrenderBladeClip.C.I_TX,
            SurrenderBladeClip.C.I_TY,
            SurrenderBladeClip.C.I_TZ,
            SurrenderBladeClip.C.I_TYAW,
            SurrenderBladeClip.C.I_TPITCH,
            SurrenderBladeClip.C.I_TROLL,
            SurrenderBladeClip.C.L_FRAC
         )
         .set(SurrenderBladeClip.C.R_TREMOR, 0.12, SurrenderBladeClip.C.L_TREMOR, 0.12, SurrenderBladeClip.C.BEND, 0.06);
      SurrenderBladeMoves.breathe(p, 0.6, 0.45);
      double breaths = 2.0 + Math.floor(p.random(2, 0.0, 2.0));
      p.at(r + 18.0 * k).set(SurrenderBladeClip.C.HEAD_PITCH, 0.58, SurrenderBladeClip.C.R_TREMOR, 0.2, SurrenderBladeClip.C.L_TREMOR, 0.2);
      SurrenderBladeMoves.breathe(p, breaths * 0.5, 0.55);
      double h = r + 28.0 * k;
      p.at(h).phase();
      if (p.random(3, 0.0, 1.0) < 0.6) {
         p.at(h)
            .hold(SurrenderBladeClip.C.I_TZ, SurrenderBladeClip.C.I_TX, SurrenderBladeClip.C.I_TY)
            .at(h + 4.0 * k)
            .set(
               SurrenderBladeClip.C.I_TZ,
               -4.0,
               SurrenderBladeClip.C.I_TY,
               7.9,
               SurrenderBladeClip.C.HEAD_PITCH,
               0.35,
               SurrenderBladeClip.C.R_TREMOR,
               0.32,
               SurrenderBladeClip.C.L_TREMOR,
               0.32
            );
         p.at(h + 14.0 * k).set(SurrenderBladeClip.C.I_TZ, -2.5, SurrenderBladeClip.C.I_TY, 8.3, SurrenderBladeClip.C.HEAD_PITCH, 0.6);
         h += 18.0 * k;
      }

      p.at(h)
         .hold(SurrenderBladeClip.C.I_TX, SurrenderBladeClip.C.I_TY, SurrenderBladeClip.C.I_TZ, SurrenderBladeClip.C.BEND, SurrenderBladeClip.C.HEAD_PITCH)
         .set(SurrenderBladeClip.C.BREATH, 0.8);
      p.at(h + 6.0 * k)
         .set(
            SurrenderBladeClip.C.I_TZ,
            -2.9,
            SurrenderBladeClip.C.BEND,
            0.02,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.5,
            SurrenderBladeClip.C.R_TREMOR,
            0.05,
            SurrenderBladeClip.C.L_TREMOR,
            0.05
         );
      SurrenderBladeMoves.breathe(p, 0.5, 0.9);
      double stab = h + 9.0 * k;
      p.at(stab).phase();
      p.at(stab)
         .hold(
            SurrenderBladeClip.C.I_TX,
            SurrenderBladeClip.C.I_TY,
            SurrenderBladeClip.C.I_TZ,
            SurrenderBladeClip.C.BEND,
            SurrenderBladeClip.C.HEAD_PITCH,
            SurrenderBladeClip.C.SIDE,
            SurrenderBladeClip.C.L_ITEM
         )
         .noReturn()
         .flats(SurrenderBladeClip.C.CAM_D, 2.4);
      p.at(stab + 3.0)
         .hit(SurrenderBladeClip.C.I_TZ, 1.4)
         .hit(SurrenderBladeClip.C.I_TY, 8.9)
         .hit(SurrenderBladeClip.C.BEND, 0.2)
         .hit(SurrenderBladeClip.C.HEAD_PITCH, 0.85)
         .set(SurrenderBladeClip.C.R_TREMOR, 0, SurrenderBladeClip.C.L_TREMOR, 0, SurrenderBladeClip.C.SIDE, -0.03, SurrenderBladeClip.C.CAM_D, 2.3);
      p.event(SurrenderEvent.Type.CONTACT, 4, 0.5, "blade.touch");
      p.event(SurrenderEvent.Type.WOUND, 4, 0.6, "stab:belly_left");
      p.event(SurrenderEvent.Type.BLOOD, 4, 0.5, "spurt");
      p.event(SurrenderEvent.Type.SOUND, 4, 0.8, "stab");
      p.at(stab + 7.0).set(SurrenderBladeClip.C.BEND, 0.16, SurrenderBladeClip.C.HEAD_PITCH, 0.7, SurrenderBladeClip.C.BREATH, 0.2);
      double c = stab + 10.0 * k;
      p.at(c).phase();
      p.at(c)
         .hold(
            SurrenderBladeClip.C.I_TX,
            SurrenderBladeClip.C.I_TZ,
            SurrenderBladeClip.C.I_TYAW,
            SurrenderBladeClip.C.TWIST,
            SurrenderBladeClip.C.I_HOLD,
            SurrenderBladeClip.C.L_GROUND
         );
      if (!seat) {
         p.at(c).ground(true, new SurrenderBladeRig.V(7.2, 22.8, -3.5));
      }

      p.at(c + 5.0 * k)
         .set(
            SurrenderBladeClip.C.L_ITEM,
            0,
            SurrenderBladeClip.C.L_GROUND,
            seat ? 0 : 1,
            SurrenderBladeClip.C.L_IK,
            seat ? 1 : 0,
            SurrenderBladeClip.C.L_X,
            4,
            SurrenderBladeClip.C.L_Y,
            9.5,
            SurrenderBladeClip.C.L_Z,
            -4.5,
            SurrenderBladeClip.C.L_RX,
            -0.4
         );
      p.at(c + 6.0 * k)
         .set(
            SurrenderBladeClip.C.I_TX,
            1.1,
            SurrenderBladeClip.C.I_TYAW,
            3.27,
            SurrenderBladeClip.C.TWIST,
            -0.05,
            SurrenderBladeClip.C.SIDE,
            0.04,
            SurrenderBladeClip.C.R_TREMOR,
            0.35,
            SurrenderBladeClip.C.I_HOLD,
            0.7
         );
      p.event(SurrenderEvent.Type.WOUND, 4, 0.45, "cut:belly");
      p.event(SurrenderEvent.Type.BLOOD, 4, 0.6, "gush");
      p.at(c + 10.0 * k).set(SurrenderBladeClip.C.I_TX, 0.8);
      p.at(c + 18.0 * k)
         .set(
            SurrenderBladeClip.C.I_TX,
            -1.2,
            SurrenderBladeClip.C.I_TYAW,
            3.12,
            SurrenderBladeClip.C.TWIST,
            -0.12,
            SurrenderBladeClip.C.SIDE,
            0.06,
            SurrenderBladeClip.C.I_HOLD,
            0.6
         );
      p.event(SurrenderEvent.Type.WOUND, 4, 0.45, "cut:belly");
      p.event(SurrenderEvent.Type.BLOOD, 4, 0.7, "gush");
      p.at(c + 26.0 * k)
         .set(
            SurrenderBladeClip.C.I_TX,
            -2.3,
            SurrenderBladeClip.C.I_TYAW,
            3.0,
            SurrenderBladeClip.C.TWIST,
            -0.16,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.95,
            SurrenderBladeClip.C.BEND,
            0.24,
            SurrenderBladeClip.C.R_TREMOR,
            0.2,
            SurrenderBladeClip.C.I_HOLD,
            0.52,
            SurrenderBladeClip.C.SIDE,
            0.07
         );
      p.event(SurrenderEvent.Type.WOUND, 4, 0.5, "cut:belly_right");
      p.event(SurrenderEvent.Type.SOUND, 4, 0.7, "groan");
      double d = c + 30.0 * k;
      p.at(d).phase();
      p.at(d)
         .hold(
            SurrenderBladeClip.C.R_ITEM,
            SurrenderBladeClip.C.BEND,
            SurrenderBladeClip.C.HEAD_PITCH,
            SurrenderBladeClip.C.TWIST,
            SurrenderBladeClip.C.SIDE,
            SurrenderBladeClip.C.R_IK,
            SurrenderBladeClip.C.L_GROUND
         )
         .flats(SurrenderBladeClip.C.R_RX, -0.9, SurrenderBladeClip.C.R_RZ, 0.1);
      p.at(d + 8.0 * k)
         .set(SurrenderBladeClip.C.R_ITEM, 0, SurrenderBladeClip.C.R_TREMOR, 0, SurrenderBladeClip.C.SIDE, 0)
         .hand(false, new SurrenderBladeRig.V(-3.5, 10.0, -4.5));
      if (!seat) {
         p.at(d + 8.0 * k).ground(false, new SurrenderBladeRig.V(-6.5, 22.8, -5.0));
      }

      p.at(d + 14.0 * k)
         .set(
            SurrenderBladeClip.C.R_GROUND,
            seat ? 0 : 1,
            SurrenderBladeClip.C.R_IK,
            seat ? 0 : 1,
            SurrenderBladeClip.C.R_RX,
            -0.42,
            SurrenderBladeClip.C.R_RZ,
            0.12
         );
      p.at(d + 22.0 * k)
         .set(
            SurrenderBladeClip.C.BEND,
            seat ? 0.55 : 0.58,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.6,
            SurrenderBladeClip.C.HEAD_ROLL,
            0.12,
            SurrenderBladeClip.C.TWIST,
            -0.05,
            SurrenderBladeClip.C.BREATH,
            0.1,
            SurrenderBladeClip.C.CAM_D,
            2.9,
            SurrenderBladeClip.C.CAM_PITCH,
            0.35
         );
      p.event(SurrenderEvent.Type.SOUND, -1, 0.5, "exhale");
      double f = d + 34.0 * k;
      p.at(f).phase();
      if (seat) {
         p.at(f).hold(SurrenderBladeClip.C.BEND, SurrenderBladeClip.C.HEAD_PITCH, SurrenderBladeClip.C.HEAD_ROLL);
         p.at(f + 4.0 * k)
            .hit(SurrenderBladeClip.C.BEND, 0.66)
            .hit(SurrenderBladeClip.C.HEAD_PITCH, 0.78)
            .set(
               SurrenderBladeClip.C.HEAD_ROLL,
               0.2,
               SurrenderBladeClip.C.R_IK,
               0,
               SurrenderBladeClip.C.L_IK,
               0,
               SurrenderBladeClip.C.R_GROUND,
               0,
               SurrenderBladeClip.C.L_GROUND,
               0,
               SurrenderBladeClip.C.R_RX,
               -0.2,
               SurrenderBladeClip.C.L_RX,
               -0.25
            )
            .event(SurrenderEvent.Type.DEATH, -1, 1.0, "");
         p.at(f + 9.0 * k).set(SurrenderBladeClip.C.BEND, 0.62, SurrenderBladeClip.C.HEAD_PITCH, 0.7, SurrenderBladeClip.C.HEAD_ROLL, 0.24);
         p.at(f + 18.0 * k).set(SurrenderBladeClip.C.BEND, 0.64, SurrenderBladeClip.C.HEAD_PITCH, 0.72).end();
      } else {
         double side = s.clearLeft() >= s.clearRight() ? 1.0 : -1.0;
         p.at(f).fall(SurrenderRagdoll.Push.toward(side, 0.6, 0.03, 4), 4);
         p.at(f)
            .flats(SurrenderBladeClip.C.ROLL, 0, SurrenderBladeClip.C.PIVOT_Y, 0.05, SurrenderBladeClip.C.GROUND, 1)
            .hold(
               SurrenderBladeClip.C.BEND,
               SurrenderBladeClip.C.HEAD_PITCH,
               SurrenderBladeClip.C.HEAD_ROLL,
               SurrenderBladeClip.C.R_GROUND,
               SurrenderBladeClip.C.L_GROUND,
               SurrenderBladeClip.C.R_IK,
               SurrenderBladeClip.C.L_IK
            );
         p.at(f + 6.0 * k)
            .set(
               SurrenderBladeClip.C.R_GROUND,
               0,
               SurrenderBladeClip.C.L_GROUND,
               0,
               SurrenderBladeClip.C.R_IK,
               0,
               SurrenderBladeClip.C.L_IK,
               0,
               SurrenderBladeClip.C.L_RX,
               -0.5,
               SurrenderBladeClip.C.R_RX,
               -0.5
            );
         p.at(f + 14.0 * k)
            .hit(SurrenderBladeClip.C.ROLL, side * 1.32)
            .set(
               SurrenderBladeClip.C.GROUND,
               1,
               SurrenderBladeClip.C.BEND,
               0.5,
               SurrenderBladeClip.C.HEAD_ROLL,
               side * 0.3,
               SurrenderBladeClip.C.HEAD_PITCH,
               0.3,
               SurrenderBladeClip.C.R_RX,
               -0.9,
               SurrenderBladeClip.C.L_RX,
               -0.7,
               SurrenderBladeClip.C.R_RZ,
               side > 0.0 ? 0.4 : -0.2,
               SurrenderBladeClip.C.L_RZ,
               side > 0.0 ? 0.2 : -0.4
            );
         p.event(SurrenderEvent.Type.FALL, 4, 0.6, "body");
         p.at(f + 16.0 * k).event(SurrenderEvent.Type.DEATH, -1, 1.0, "");
         p.at(f + 20.0 * k)
            .set(
               SurrenderBladeClip.C.ROLL,
               side * 1.38,
               SurrenderBladeClip.C.HEAD_ROLL,
               side * 0.2,
               SurrenderBladeClip.C.CAM_D,
               3.2,
               SurrenderBladeClip.C.CAM_PITCH,
               0.5
            )
            .end();
      }
   }

   static void kneel(SurrenderBladeClip.Program p, double k) {
      double t0 = p.t;
      p.phase();
      p.at(t0)
         .flats(
            SurrenderBladeClip.C.KNEEL_L,
            0,
            SurrenderBladeClip.C.KNEEL_R,
            0,
            SurrenderBladeClip.C.HIP_Z,
            0,
            SurrenderBladeClip.C.BEND,
            0.03,
            SurrenderBladeClip.C.R_RX,
            -Math.PI / 10,
            SurrenderBladeClip.C.L_RX,
            0
         );
      p.at(t0 + 3.0 * k)
         .set(
            SurrenderBladeClip.C.KNEEL_R,
            0.15,
            SurrenderBladeClip.C.KNEEL_L,
            0.08,
            SurrenderBladeClip.C.BEND,
            0.2,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.4,
            SurrenderBladeClip.C.L_RX,
            -0.35,
            SurrenderBladeClip.C.R_RX,
            -0.5,
            SurrenderBladeClip.C.CAM_Y,
            1.05
         );
      p.at(t0 + 7.0 * k)
         .set(
            SurrenderBladeClip.C.KNEEL_R,
            0.72,
            SurrenderBladeClip.C.KNEEL_L,
            0.62,
            SurrenderBladeClip.C.HIP_Z,
            1.6,
            SurrenderBladeClip.C.BEND,
            0.38,
            SurrenderBladeClip.C.L_RX,
            -0.6,
            SurrenderBladeClip.C.R_RX,
            -0.7,
            SurrenderBladeClip.C.CAM_Y,
            0.9,
            SurrenderBladeClip.C.CAM_D,
            2.9
         );
      p.at(t0 + 10.0 * k).hit(SurrenderBladeClip.C.KNEEL_R, 1.0).set(SurrenderBladeClip.C.KNEEL_L, 0.94, SurrenderBladeClip.C.BEND, 0.26);
      p.event(SurrenderEvent.Type.CONTACT, 6, 0.3, "knee");
      p.at(t0 + 12.0 * k)
         .hit(SurrenderBladeClip.C.KNEEL_L, 1.0)
         .set(SurrenderBladeClip.C.HIP_Z, 0.7, SurrenderBladeClip.C.BEND, 0.14, SurrenderBladeClip.C.L_RX, -0.2);
      p.event(SurrenderEvent.Type.CONTACT, 2, 0.3, "knee");
      p.at(t0 + 17.0 * k)
         .set(SurrenderBladeClip.C.BEND, 0.04, SurrenderBladeClip.C.HEAD_PITCH, 0.25, SurrenderBladeClip.C.L_RX, -0.05, SurrenderBladeClip.C.HIP_Z, 0.6);
   }
}
