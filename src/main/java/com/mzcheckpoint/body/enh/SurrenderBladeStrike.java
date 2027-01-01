/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class SurrenderBladeStrike extends SurrenderBladeClip {
   public static final SurrenderBladeStrike.Profile AXE = new SurrenderBladeStrike.Profile(
      "blade.axe_head",
      SurrenderBladeShape.AXE,
      new SurrenderBladeRig.V(0.0, -6.0, -3.3),
      0.45,
      -1.65,
      3.01,
      0.5,
      0.13,
      -0.15,
      -1.3,
      -2.62,
      0.54,
      1.1,
      "chop:forehead",
      "axe_hit"
   );
   public static final SurrenderBladeStrike.Profile PICKAXE = new SurrenderBladeStrike.Profile(
      "blade.pick_head",
      SurrenderBladeShape.PICKAXE,
      new SurrenderBladeRig.V(0.0, -6.2, -3.4),
      -0.15,
      -1.45,
      2.75,
      0.64,
      0.28,
      -0.15,
      -1.0,
      -2.62,
      0.54,
      1.1,
      "pierce:forehead",
      "pick_hit"
   );
   public static final SurrenderBladeStrike.Profile MACE = new SurrenderBladeStrike.Profile(
      "blade.mace_head",
      SurrenderBladeShape.MACE,
      new SurrenderBladeRig.V(0.0, -7.6, -1.6),
      0.15,
      -2.3,
      3.01,
      0.68,
      0.4,
      -0.15,
      -2.3,
      -3.01,
      0.48,
      1.25,
      "crush:crown",
      "mace_hit"
   );
   public static final SurrenderBladeStrike.Profile CLUB = new SurrenderBladeStrike.Profile(
      "blade.club_head",
      SurrenderBladeShape.CLUB,
      new SurrenderBladeRig.V(0.0, -6.1, -3.4),
      -0.3,
      -2.45,
      0.0,
      0.38,
      0.68,
      -0.15,
      -2.4,
      0.0,
      0.48,
      1.2,
      "crush:forehead",
      "club_hit"
   );
   public static final SurrenderBladeStrike.Profile HOE = new SurrenderBladeStrike.Profile(
      "blade.hoe_head",
      SurrenderBladeShape.HOE,
      new SurrenderBladeRig.V(0.0, -7.5, -1.5),
      0.0,
      -1.7,
      -2.75,
      0.28,
      0.61,
      -0.15,
      -1.55,
      -3.14,
      0.58,
      1.1,
      "chop:crown",
      "hoe_hit"
   );
   private final SurrenderBladeStrike.Profile profile;

   public SurrenderBladeStrike(SurrenderBladeStrike.Profile profile) {
      super(profile.id);
      this.profile = profile;
   }

   public SurrenderBladeStrike.Profile profile() {
      return this.profile;
   }

   public static boolean kneels(SurrenderSetup s) {
      return !SurrenderBladeMoves.seated(s) && s.headroom() < 2.4;
   }

   @Override
   protected void compose(SurrenderBladeClip.Program p, SurrenderSetup s) {
      SurrenderBladeStrike.Profile f = this.profile;
      p.shape = f.shape;
      boolean two = SurrenderBladeMoves.twoHands(s);
      boolean seat = SurrenderBladeMoves.seated(s);
      boolean kneel = kneels(s);
      double yaw = two ? f.yaw() : f.soloYaw();
      double pitch = two ? f.pitch() : f.soloPitch();
      double windup = pitch + f.windup();
      double roll = p.swing(yaw, windup, pitch, two ? f.roll() : f.soloRoll());
      double k = SurrenderBladeMoves.tempo(p, 11);
      double side = s.clearLeft() >= s.clearRight() ? 1.0 : -1.0;
      p.at(0.0);
      SurrenderBladeMoves.stand(p);
      p.flats(
         SurrenderBladeClip.C.CAM_D,
         2.9,
         SurrenderBladeClip.C.CAM_YAW,
         1.95,
         SurrenderBladeClip.C.CAM_PITCH,
         0.14,
         SurrenderBladeClip.C.CAM_X,
         0,
         SurrenderBladeClip.C.CAM_Y,
         1.4,
         SurrenderBladeClip.C.CAM_Z,
         0.1
      );
      SurrenderBladeMoves.draw(p, 16.0 * k, "back");
      p.after(3.0).phase().set(SurrenderBladeClip.C.HEAD_PITCH, 0.32, SurrenderBladeClip.C.BEND, 0.02);
      SurrenderBladeMoves.breathe(p, 0.7, 0.35);
      p.after(8.0 * k);
      if (kneel) {
         SurrenderBladeSeppuku.kneel(p, k);
         p.after(2.0).phase().set(SurrenderBladeClip.C.CAM_Y, 0.95);
      }

      double a = p.t;
      p.phase();
      double mainFrac = two ? f.main : f.solo;
      double offFrac = f.off;
      SurrenderBladeRig.V carry = new SurrenderBladeRig.V(-2.2, 4.5, -8.8);
      p.at(a)
         .flats(
            SurrenderBladeClip.C.I_CUSTOM,
            0,
            SurrenderBladeClip.C.R_IK,
            0,
            SurrenderBladeClip.C.R_ITEM,
            0,
            SurrenderBladeClip.C.L_ITEM,
            0,
            SurrenderBladeClip.C.I_DRIVE,
            0
         )
         .matchVanilla();
      p.at(a + 6.0 * k)
         .set(
            SurrenderBladeClip.C.I_HOLD,
            mainFrac,
            SurrenderBladeClip.C.I_YAW,
            yaw * 0.4,
            SurrenderBladeClip.C.I_PITCH,
            -0.5,
            SurrenderBladeClip.C.I_ROLL,
            0,
            SurrenderBladeClip.C.R_IK,
            1,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.2
         )
         .hand(false, carry);
      p.at(a + 12.0 * k)
         .set(
            SurrenderBladeClip.C.I_PITCH,
            -1.0,
            SurrenderBladeClip.C.I_ROLL,
            roll * 0.25,
            SurrenderBladeClip.C.HEAD_PITCH,
            -0.05,
            SurrenderBladeClip.C.HEAD_YAW,
            0.05
         )
         .hand(false, new SurrenderBladeRig.V(-1.8, 2.5, -9.2));
      double g = a + 14.0 * k;
      p.at(g).phase();
      SurrenderBladeRig.V start = new SurrenderBladeRig.V(-1.4, 1.2, -9.4);
      p.at(g)
         .flats(SurrenderBladeClip.C.I_DRIVE, 0, SurrenderBladeClip.C.R_ITEM, 0)
         .bladeFlat(new SurrenderBladeRig.V(-1.8, 2.5, -9.2), yaw * 0.4, -1.0, roll * 0.25, mainFrac);
      p.at(g + 3.0 * k).flats(SurrenderBladeClip.C.I_DRIVE, 1, SurrenderBladeClip.C.R_ITEM, 1);
      if (two) {
         p.at(g + 4.0 * k).flat(SurrenderBladeClip.C.L_ITEM, 0.0).at(g + 11.0 * k).set(SurrenderBladeClip.C.L_ITEM, 1, SurrenderBladeClip.C.L_FRAC, offFrac);
      }

      p.at(g + 10.0 * k)
         .blade(start, yaw * 0.7, windup + 0.25, roll * 0.85, mainFrac)
         .set(SurrenderBladeClip.C.HEAD_PITCH, -0.12, SurrenderBladeClip.C.BEND, -0.02);
      p.at(g + 20.0 * k)
         .blade(new SurrenderBladeRig.V(-1.2, 0.4, -9.6), yaw * 0.8, windup + 0.1, roll, mainFrac)
         .set(SurrenderBladeClip.C.R_TREMOR, 0.14, SurrenderBladeClip.C.L_TREMOR, 0.14, SurrenderBladeClip.C.HEAD_PITCH, -0.18, SurrenderBladeClip.C.CAM_D, 2.7);
      SurrenderBladeMoves.breathe(p, 1.1, 0.5);
      double h = g + 30.0 * k;
      p.at(h)
         .phase()
         .hold(
            SurrenderBladeClip.C.I_TX,
            SurrenderBladeClip.C.I_TY,
            SurrenderBladeClip.C.I_TZ,
            SurrenderBladeClip.C.I_TYAW,
            SurrenderBladeClip.C.I_TPITCH,
            SurrenderBladeClip.C.I_TROLL
         );
      if (p.random(12, 0.0, 1.0) < 0.55) {
         p.at(h + 5.0 * k)
            .blade(new SurrenderBladeRig.V(-1.3, 0.9, -9.2), yaw * 0.8, windup + 0.55, roll, mainFrac)
            .set(SurrenderBladeClip.C.HEAD_PITCH, -0.05, SurrenderBladeClip.C.R_TREMOR, 0.3, SurrenderBladeClip.C.L_TREMOR, 0.3);
         p.at(h + 15.0 * k).blade(new SurrenderBladeRig.V(-1.2, 0.4, -9.6), yaw * 0.8, windup + 0.1, roll, mainFrac).set(SurrenderBladeClip.C.HEAD_PITCH, -0.2);
         h += 19.0 * k;
         p.at(h)
            .phase()
            .hold(
               SurrenderBladeClip.C.I_TX,
               SurrenderBladeClip.C.I_TY,
               SurrenderBladeClip.C.I_TZ,
               SurrenderBladeClip.C.I_TYAW,
               SurrenderBladeClip.C.I_TPITCH,
               SurrenderBladeClip.C.I_TROLL
            );
      }

      SurrenderBladeMoves.breathe(p, 0.5, 0.85);
      p.at(h + 7.0 * k)
         .blade(new SurrenderBladeRig.V(-1.0, -0.6, -10.2), yaw * 0.85, windup, roll, mainFrac)
         .set(
            SurrenderBladeClip.C.BEND,
            -0.07,
            SurrenderBladeClip.C.HEAD_PITCH,
            -0.24,
            SurrenderBladeClip.C.R_TREMOR,
            0.04,
            SurrenderBladeClip.C.L_TREMOR,
            0.04,
            SurrenderBladeClip.C.CAM_D,
            2.55
         );
      double strike = h + 10.0 * k;
      p.at(strike)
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
      double impact = strike + 4.0;
      p.at(impact)
         .hit(SurrenderBladeClip.C.HEAD_PITCH, -0.14)
         .hit(SurrenderBladeClip.C.BEND, 0.06)
         .set(SurrenderBladeClip.C.R_TREMOR, 0, SurrenderBladeClip.C.L_TREMOR, 0);
      SurrenderBladeRig.V target = p.fromHead(f.target, impact);
      p.at(impact)
         .hit(SurrenderBladeClip.C.I_TX, target.x())
         .hit(SurrenderBladeClip.C.I_TY, target.y())
         .hit(SurrenderBladeClip.C.I_TZ, target.z())
         .hit(SurrenderBladeClip.C.I_TYAW, yaw)
         .hit(SurrenderBladeClip.C.I_TPITCH, pitch)
         .hit(SurrenderBladeClip.C.I_TROLL, roll);
      p.settleSpace = SurrenderBladeRig.Space.HEAD;
      p.settleFromTorso(yaw, pitch, roll, impact).step(SurrenderBladeClip.C.I_SETTLE, 1.0);
      p.event(SurrenderEvent.Type.IMPACT, 0, 1.0, f.sound);
      p.event(SurrenderEvent.Type.WOUND, 0, 0.95, f.wound);
      p.event(SurrenderEvent.Type.BLOOD, 0, 0.8, "spray");
      p.event(SurrenderEvent.Type.SOUND, 0, 1.0, f.sound);
      p.at(impact).phase();
      p.at(impact + 3.0)
         .hit(SurrenderBladeClip.C.HEAD_PITCH, -0.62)
         .hit(SurrenderBladeClip.C.BEND, -0.2)
         .set(SurrenderBladeClip.C.HEAD_ROLL, side * 0.12, SurrenderBladeClip.C.R_ITEM, 0.6, SurrenderBladeClip.C.L_ITEM, 0.5, SurrenderBladeClip.C.CAM_D, 2.7);
      p.at(impact + 8.0)
         .set(
            SurrenderBladeClip.C.R_ITEM,
            0,
            SurrenderBladeClip.C.L_ITEM,
            0,
            SurrenderBladeClip.C.R_RX,
            -1.2,
            SurrenderBladeClip.C.R_RZ,
            0.55,
            SurrenderBladeClip.C.L_RX,
            -1.0,
            SurrenderBladeClip.C.L_RZ,
            -0.6,
            SurrenderBladeClip.C.R_IK,
            0,
            SurrenderBladeClip.C.HEAD_PITCH,
            -0.45
         );
      if (!kneel && !seat) {
         boolean back = s.clearBack() >= 1.4;
         p.at(impact + 5.0).set(SurrenderBladeClip.C.Z, -0.08, SurrenderBladeClip.C.LEG_R_RX, 0.35, SurrenderBladeClip.C.LEG_L_RX, -0.05);
         p.at(impact + 10.0 * k)
            .set(SurrenderBladeClip.C.Z, -0.16, SurrenderBladeClip.C.LEG_R_RX, 0.05, SurrenderBladeClip.C.LEG_L_RX, 0.3, SurrenderBladeClip.C.BEND, -0.05);
         double t = impact + 14.0 * k;
         p.at(t).fall(back ? SurrenderRagdoll.Push.toward(side * 0.15, -1.0, 0.045, 0) : SurrenderRagdoll.Push.toward(side, 0.15, 0.04, 4));
         p.at(t)
            .phase()
            .flats(
               SurrenderBladeClip.C.PITCH,
               0,
               SurrenderBladeClip.C.ROLL,
               0,
               SurrenderBladeClip.C.PIVOT_Y,
               0,
               SurrenderBladeClip.C.PIVOT_Z,
               -0.12,
               SurrenderBladeClip.C.GROUND,
               1
            )
            .hold(SurrenderBladeClip.C.Z);
         if (back) {
            p.at(t + 6.0 * k)
               .set(
                  SurrenderBladeClip.C.LEG_L_RX,
                  -0.45,
                  SurrenderBladeClip.C.LEG_R_RX,
                  -0.35,
                  SurrenderBladeClip.C.PITCH,
                  -0.25,
                  SurrenderBladeClip.C.HEAD_PITCH,
                  -0.1,
                  SurrenderBladeClip.C.BEND,
                  0.1
               );
            p.at(t + 15.0 * k)
               .hit(SurrenderBladeClip.C.PITCH, -1.53)
               .set(
                  SurrenderBladeClip.C.GROUND,
                  1,
                  SurrenderBladeClip.C.LEG_L_RX,
                  -0.15,
                  SurrenderBladeClip.C.LEG_R_RX,
                  -0.05,
                  SurrenderBladeClip.C.HEAD_PITCH,
                  -0.05,
                  SurrenderBladeClip.C.BEND,
                  0,
                  SurrenderBladeClip.C.R_RX,
                  -2.2,
                  SurrenderBladeClip.C.R_RZ,
                  0.9,
                  SurrenderBladeClip.C.L_RX,
                  -1.9,
                  SurrenderBladeClip.C.L_RZ,
                  -1.0,
                  SurrenderBladeClip.C.HEAD_ROLL,
                  side * 0.3,
                  SurrenderBladeClip.C.CAM_D,
                  3.2,
                  SurrenderBladeClip.C.CAM_PITCH,
                  0.6,
                  SurrenderBladeClip.C.CAM_Y,
                  0.5
               );
         } else {
            p.at(t + 6.0 * k)
               .set(
                  SurrenderBladeClip.C.KNEEL_L,
                  0.6,
                  SurrenderBladeClip.C.KNEEL_R,
                  0.5,
                  SurrenderBladeClip.C.ROLL,
                  side * 0.2,
                  SurrenderBladeClip.C.HEAD_PITCH,
                  0.25,
                  SurrenderBladeClip.C.BEND,
                  0.15
               );
            p.at(t + 15.0 * k)
               .hit(SurrenderBladeClip.C.ROLL, side * 1.4)
               .set(
                  SurrenderBladeClip.C.GROUND,
                  1,
                  SurrenderBladeClip.C.KNEEL_L,
                  0.2,
                  SurrenderBladeClip.C.KNEEL_R,
                  0.3,
                  SurrenderBladeClip.C.HEAD_PITCH,
                  0.1,
                  SurrenderBladeClip.C.R_RX,
                  -1.3,
                  SurrenderBladeClip.C.L_RX,
                  -0.9,
                  SurrenderBladeClip.C.CAM_D,
                  3.1,
                  SurrenderBladeClip.C.CAM_PITCH,
                  0.5,
                  SurrenderBladeClip.C.CAM_Y,
                  0.6
               );
         }

         p.event(SurrenderEvent.Type.FALL, 4, 0.8, "body");
         p.at(t + 17.0 * k).event(SurrenderEvent.Type.DEATH, -1, 1.0, "");
         p.at(t + 22.0 * k).set(SurrenderBladeClip.C.R_RX, back ? -2.4 : -1.5, SurrenderBladeClip.C.L_RX, back ? -2.1 : -1.1).end();
      } else {
         p.at(impact + 16.0 * k)
            .set(
               SurrenderBladeClip.C.HEAD_PITCH,
               0.1,
               SurrenderBladeClip.C.BEND,
               0.25,
               SurrenderBladeClip.C.R_RX,
               -0.3,
               SurrenderBladeClip.C.R_RZ,
               0.2,
               SurrenderBladeClip.C.L_RX,
               -0.3,
               SurrenderBladeClip.C.L_RZ,
               -0.2
            );
         if (seat) {
            p.at(impact + 20.0 * k).event(SurrenderEvent.Type.DEATH, -1, 1.0, "");
            p.at(impact + 34.0 * k)
               .set(SurrenderBladeClip.C.BEND, 0.55, SurrenderBladeClip.C.HEAD_PITCH, 0.35, SurrenderBladeClip.C.HEAD_ROLL, side * 0.3)
               .end();
         } else {
            double t = impact + 18.0 * k;
            p.at(t).fall(SurrenderRagdoll.Push.toward(side, -0.2, 0.032, 4));
            p.at(t).phase().flats(SurrenderBladeClip.C.ROLL, 0, SurrenderBladeClip.C.PIVOT_Y, 0.05, SurrenderBladeClip.C.GROUND, 1);
            p.at(t + 13.0 * k)
               .hit(SurrenderBladeClip.C.ROLL, side * 1.35)
               .set(
                  SurrenderBladeClip.C.GROUND,
                  1,
                  SurrenderBladeClip.C.BEND,
                  0.35,
                  SurrenderBladeClip.C.HEAD_ROLL,
                  side * 0.25,
                  SurrenderBladeClip.C.HEAD_PITCH,
                  0.15,
                  SurrenderBladeClip.C.R_RX,
                  -1.1,
                  SurrenderBladeClip.C.L_RX,
                  -0.9
               );
            p.event(SurrenderEvent.Type.FALL, 4, 0.7, "body");
            p.at(t + 15.0 * k).event(SurrenderEvent.Type.DEATH, -1, 1.0, "");
            p.at(t + 22.0 * k).set(SurrenderBladeClip.C.ROLL, side * 1.42, SurrenderBladeClip.C.CAM_D, 3.1, SurrenderBladeClip.C.CAM_PITCH, 0.45).end();
         }
      }
   }

   public record Profile(
      String id,
      SurrenderBladeShape shape,
      SurrenderBladeRig.V target,
      double yaw,
      double pitch,
      double roll,
      double main,
      double off,
      double soloYaw,
      double soloPitch,
      double soloRoll,
      double solo,
      double windup,
      String wound,
      String sound
   ) {
   }
}
