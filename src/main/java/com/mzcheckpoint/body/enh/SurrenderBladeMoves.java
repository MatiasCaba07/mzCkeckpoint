/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class SurrenderBladeMoves {
   public static final double HOLD_RX = -Math.PI / 10;

   private SurrenderBladeMoves() {
   }

   public static boolean drawn(SurrenderSetup s) {
      return s.param("draw", 0.0) > 0.5;
   }

   public static boolean shield(SurrenderSetup s) {
      return s.param("shield", 0.0) > 0.5;
   }

   public static boolean twoHands(SurrenderSetup s) {
      return s.usableArms() >= 2 && !shield(s) && s.param("onehand", 0.0) < 0.5;
   }

   public static boolean seated(SurrenderSetup s) {
      return s.param("seat", 0.0) > 0.5;
   }

   public static double tempo(SurrenderBladeClip.Program p, int salt) {
      return p.random(salt, 0.92, 1.08);
   }

   public static void stand(SurrenderBladeClip.Program p) {
      p.flats(
         SurrenderBladeClip.C.X,
         0,
         SurrenderBladeClip.C.Y,
         0,
         SurrenderBladeClip.C.Z,
         0,
         SurrenderBladeClip.C.PITCH,
         0,
         SurrenderBladeClip.C.YAW,
         0,
         SurrenderBladeClip.C.ROLL,
         0,
         SurrenderBladeClip.C.HIP,
         0,
         SurrenderBladeClip.C.HIP_Z,
         0,
         SurrenderBladeClip.C.BEND,
         0,
         SurrenderBladeClip.C.SIDE,
         0,
         SurrenderBladeClip.C.TWIST,
         0,
         SurrenderBladeClip.C.HEAD_PITCH,
         0,
         SurrenderBladeClip.C.HEAD_YAW,
         0,
         SurrenderBladeClip.C.HEAD_ROLL,
         0,
         SurrenderBladeClip.C.KNEEL_L,
         0,
         SurrenderBladeClip.C.KNEEL_R,
         0,
         SurrenderBladeClip.C.R_RX,
         drawn(p.setup()) ? 0.0 : -Math.PI / 10,
         SurrenderBladeClip.C.R_RY,
         0,
         SurrenderBladeClip.C.R_RZ,
         0.05,
         SurrenderBladeClip.C.L_RX,
         0,
         SurrenderBladeClip.C.L_RY,
         0,
         SurrenderBladeClip.C.L_RZ,
         -0.05,
         SurrenderBladeClip.C.BREATH,
         0.25,
         SurrenderBladeClip.C.BREATH_PHASE,
         0
      );
      if (seated(p.setup())) {
         p.flat(SurrenderBladeClip.C.SEAT, 1.0);
      } else {
         p.flat(SurrenderBladeClip.C.SEAT, 0.0);
      }

      if (p.setup().usableArms() < 2) {
         p.flats(SurrenderBladeClip.C.L_RX, 0.12, SurrenderBladeClip.C.L_RY, -0.1, SurrenderBladeClip.C.L_RZ, -0.02);
      }

      boolean visible = !drawn(p.setup());
      p.step(SurrenderBladeClip.C.I_VIS, visible ? 1.0 : 0.0);
      p.flats(
         SurrenderBladeClip.C.I_CUSTOM,
         0,
         SurrenderBladeClip.C.I_DRIVE,
         0,
         SurrenderBladeClip.C.R_ITEM,
         0,
         SurrenderBladeClip.C.L_ITEM,
         0,
         SurrenderBladeClip.C.R_IK,
         0,
         SurrenderBladeClip.C.L_IK,
         0
      );
   }

   public static void breathe(SurrenderBladeClip.Program p, double cycles, double amount) {
      p.key(SurrenderBladeClip.C.BREATH, amount).key(SurrenderBladeClip.C.BREATH_PHASE, p.current(SurrenderBladeClip.C.BREATH_PHASE) + cycles);
   }

   public static void limpArm(SurrenderBladeClip.Program p, boolean broken, boolean left) {
      if (broken) {
         if (left) {
            p.flats(SurrenderBladeClip.C.L_RX, 0.12, SurrenderBladeClip.C.L_RY, -0.1, SurrenderBladeClip.C.L_RZ, -0.02);
         } else {
            p.flats(SurrenderBladeClip.C.R_RX, 0.12, SurrenderBladeClip.C.R_RY, 0.1, SurrenderBladeClip.C.R_RZ, 0.02);
         }
      }
   }

   public static void draw(SurrenderBladeClip.Program p, double duration, String from) {
      if (drawn(p.setup())) {
         double t0 = p.t;
         double d = Math.max(duration, 22.0);
         p.phase();
         boolean back = "back".equals(from);
         p.at(t0).flats(SurrenderBladeClip.C.R_IK, 0, SurrenderBladeClip.C.R_RX, -Math.PI / 10, SurrenderBladeClip.C.R_RZ, 0.05);
         p.at(t0 + d * 0.42)
            .set(
               SurrenderBladeClip.C.R_IK,
               1,
               SurrenderBladeClip.C.R_X,
               back ? -4.6 : 3.2,
               SurrenderBladeClip.C.R_Y,
               back ? 10.5 : 11.5,
               SurrenderBladeClip.C.R_Z,
               back ? 3.6 : 1.2,
               SurrenderBladeClip.C.HEAD_YAW,
               back ? -0.35 : 0.35,
               SurrenderBladeClip.C.HEAD_PITCH,
               back ? 0.2 : 0.35,
               SurrenderBladeClip.C.TWIST,
               back ? -0.14 : 0.16
            );
         p.at(t0 + d * 0.52).flat(SurrenderBladeClip.C.R_IK, 1.0);
         p.at(t0 + d * 0.52).step(SurrenderBladeClip.C.I_VIS, 1.0).item(2, "draw");
         p.at(t0 + d * 0.54).event(SurrenderEvent.Type.SOUND, -1, 0.5, back ? "draw_back" : "draw_hip");
         p.at(t0 + d).set(SurrenderBladeClip.C.R_IK, 0, SurrenderBladeClip.C.HEAD_YAW, 0, SurrenderBladeClip.C.HEAD_PITCH, 0.1, SurrenderBladeClip.C.TWIST, 0);
         p.at(t0 + d);
      }
   }

   public static double fallDown(SurrenderBladeClip.Program p, SurrenderSetup s, double k, boolean kneeling, boolean faceForward) {
      double side = s.clearLeft() >= s.clearRight() ? 1.0 : -1.0;
      p.phase();
      double t = p.t;
      if (seated(s)) {
         p.at(t + 10.0 * k)
            .set(
               SurrenderBladeClip.C.BEND,
               0.5,
               SurrenderBladeClip.C.HEAD_PITCH,
               0.45,
               SurrenderBladeClip.C.HEAD_ROLL,
               side * 0.25,
               SurrenderBladeClip.C.R_IK,
               0,
               SurrenderBladeClip.C.L_IK,
               0,
               SurrenderBladeClip.C.R_ITEM,
               0,
               SurrenderBladeClip.C.L_ITEM,
               0,
               SurrenderBladeClip.C.R_RX,
               -0.35,
               SurrenderBladeClip.C.L_RX,
               -0.35,
               SurrenderBladeClip.C.R_RZ,
               0.15,
               SurrenderBladeClip.C.L_RZ,
               -0.15
            );
         p.at(t + 14.0 * k).event(SurrenderEvent.Type.DEATH, -1, 1.0, "");
         p.at(t + 30.0 * k).set(SurrenderBladeClip.C.BEND, 0.62, SurrenderBladeClip.C.HEAD_PITCH, 0.55).end();
         return t + 14.0 * k;
      } else {
         p.at(t).fall(SurrenderRagdoll.Push.toward(side, faceForward ? 0.5 : -0.1, kneeling ? 0.028 : 0.035, 4));
         if (!kneeling) {
            p.at(t).flats(SurrenderBladeClip.C.KNEEL_L, 0, SurrenderBladeClip.C.KNEEL_R, 0);
            p.at(t + 5.0 * k)
               .set(SurrenderBladeClip.C.KNEEL_L, 0.45, SurrenderBladeClip.C.KNEEL_R, 0.3, SurrenderBladeClip.C.BEND, 0.2, SurrenderBladeClip.C.HEAD_PITCH, 0.3);
            p.at(t + 9.0 * k)
               .hit(SurrenderBladeClip.C.KNEEL_L, 1.0)
               .hit(SurrenderBladeClip.C.KNEEL_R, 1.0)
               .set(SurrenderBladeClip.C.BEND, 0.3, SurrenderBladeClip.C.HIP_Z, 0.8);
            p.event(SurrenderEvent.Type.FALL, 2, 0.6, "knees");
            p.at(t + 13.0 * k).set(SurrenderBladeClip.C.BEND, 0.42, SurrenderBladeClip.C.HEAD_PITCH, 0.45);
            t += 14.0 * k;
            p.at(t).phase();
         }

         p.at(t).flats(SurrenderBladeClip.C.ROLL, 0, SurrenderBladeClip.C.PIVOT_Y, 0.05, SurrenderBladeClip.C.GROUND, 1);
         p.at(t + 6.0 * k).set(SurrenderBladeClip.C.BEND, faceForward ? 0.55 : 0.45, SurrenderBladeClip.C.ROLL, side * 0.25);
         p.at(t + 12.0 * k)
            .set(
               SurrenderBladeClip.C.R_IK,
               0,
               SurrenderBladeClip.C.L_IK,
               0,
               SurrenderBladeClip.C.R_ITEM,
               0,
               SurrenderBladeClip.C.L_ITEM,
               0,
               SurrenderBladeClip.C.R_GROUND,
               0,
               SurrenderBladeClip.C.L_GROUND,
               0,
               SurrenderBladeClip.C.R_RX,
               -0.6,
               SurrenderBladeClip.C.L_RX,
               -0.6
            );
         p.at(t + 15.0 * k)
            .hit(SurrenderBladeClip.C.ROLL, side * 1.36)
            .set(
               SurrenderBladeClip.C.GROUND,
               1,
               SurrenderBladeClip.C.BEND,
               0.4,
               SurrenderBladeClip.C.HEAD_ROLL,
               side * 0.3,
               SurrenderBladeClip.C.HEAD_PITCH,
               0.2,
               SurrenderBladeClip.C.R_RX,
               -1.0,
               SurrenderBladeClip.C.L_RX,
               -0.8,
               SurrenderBladeClip.C.R_RZ,
               side > 0.0 ? 0.4 : -0.2,
               SurrenderBladeClip.C.L_RZ,
               side > 0.0 ? 0.2 : -0.4,
               SurrenderBladeClip.C.CAM_D,
               3.1,
               SurrenderBladeClip.C.CAM_PITCH,
               0.5,
               SurrenderBladeClip.C.CAM_Y,
               0.55
            );
         p.event(SurrenderEvent.Type.FALL, 4, 0.7, "body");
         p.at(t + 17.0 * k).event(SurrenderEvent.Type.DEATH, -1, 1.0, "");
         p.at(t + 23.0 * k).set(SurrenderBladeClip.C.ROLL, side * 1.42, SurrenderBladeClip.C.HEAD_ROLL, side * 0.22).end();
         return t + 17.0 * k;
      }
   }

   public static SurrenderBladeShape shape(SurrenderSetup s, SurrenderBladeShape fallback) {
      int index = (int)Math.round(s.param("shape", -1.0));
      SurrenderBladeShape[] values = SurrenderBladeShape.values();
      return index >= 0 && index < values.length ? values[index] : fallback;
   }

   public static void lookAtItem(SurrenderBladeClip.Program p, double pitch, double yaw) {
      p.key(SurrenderBladeClip.C.HEAD_PITCH, pitch).key(SurrenderBladeClip.C.HEAD_YAW, yaw);
   }
}
