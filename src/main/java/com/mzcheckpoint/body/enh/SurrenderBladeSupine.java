/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class SurrenderBladeSupine extends SurrenderBladeClip {
   public static final String ID = "blade.supine";

   public SurrenderBladeSupine() {
      super("blade.supine");
   }

   public static SurrenderBladeSupine.Family family(SurrenderBladeShape shape) {
      return switch (shape) {
         case SWORD -> SurrenderBladeSupine.Family.HEART;
         case KNIFE, SHARD -> SurrenderBladeSupine.Family.CUT;
         case ARROW, SHEARS -> SurrenderBladeSupine.Family.STAB;
         case TRIDENT, SPEAR -> SurrenderBladeSupine.Family.PIERCE;
         default -> SurrenderBladeSupine.Family.CHOP;
      };
   }

   static SurrenderBladeSupine.Strike strike(SurrenderBladeShape shape) {
      return switch (shape) {
         case TRIDENT -> new SurrenderBladeSupine.Strike(-1.8, -1.3, 0.0, 0.68, 0.55);
         case SPEAR -> new SurrenderBladeSupine.Strike(-1.8, -1.3, 0.0, 0.74, 0.62);
         case AXE -> new SurrenderBladeSupine.Strike(-0.75, -1.55, 2.88, 0.24, 0.61);
         case PICKAXE -> new SurrenderBladeSupine.Strike(-1.5, -1.3, 2.88, 0.32, 0.68);
         case SHOVEL -> new SurrenderBladeSupine.Strike(-0.6, -2.4, 0.0, 0.24, 0.56);
         case MACE -> new SurrenderBladeSupine.Strike(-0.6, -2.25, 0.26, 0.38, 0.66);
         case CLUB -> new SurrenderBladeSupine.Strike(-2.4, -1.0, 0.0, 0.52, 0.22);
         case HOE -> new SurrenderBladeSupine.Strike(-1.5, -1.45, -3.01, 0.5, 0.17);
         default -> new SurrenderBladeSupine.Strike(-2.85, 0.45, 0.0, 0.66, 0.42);
      };
   }

   @Override
   protected void compose(SurrenderBladeClip.Program p, SurrenderSetup s) {
      p.shape = SurrenderBladeMoves.shape(s, SurrenderBladeShape.SWORD);
      SurrenderBladeSupine.Family family = family(p.shape);
      p.hinge = family != SurrenderBladeSupine.Family.CUT && family != SurrenderBladeSupine.Family.STAB ? null : SurrenderBladeRig.V.Y;
      boolean prone = s.posture() == SurrenderSetup.Posture.PRONE;
      boolean two = SurrenderBladeMoves.twoHands(s);
      double k = SurrenderBladeMoves.tempo(p, 51);
      double side = s.clearLeft() >= s.clearRight() ? 1.0 : -1.0;
      p.at(0.0);
      SurrenderBladeMoves.stand(p);
      p.flats(
         SurrenderBladeClip.C.GROUND,
         1,
         SurrenderBladeClip.C.CAM_D,
         3.0,
         SurrenderBladeClip.C.CAM_YAW,
         1.45,
         SurrenderBladeClip.C.CAM_PITCH,
         0.85,
         SurrenderBladeClip.C.CAM_X,
         0,
         SurrenderBladeClip.C.CAM_Y,
         0.35,
         SurrenderBladeClip.C.CAM_Z,
         0,
         SurrenderBladeClip.C.BREATH,
         0.3
      );
      if (prone) {
         p.flats(
            SurrenderBladeClip.C.PITCH,
            Math.PI / 2,
            SurrenderBladeClip.C.Z,
            -1.05,
            SurrenderBladeClip.C.ROLL,
            0,
            SurrenderBladeClip.C.HEAD_PITCH,
            -Math.PI / 2,
            SurrenderBladeClip.C.HEAD_Z,
            -2.8,
            SurrenderBladeClip.C.R_RX,
            -Math.PI,
            SurrenderBladeClip.C.R_RZ,
            -0.38,
            SurrenderBladeClip.C.L_RX,
            -Math.PI,
            SurrenderBladeClip.C.L_RZ,
            0.38,
            SurrenderBladeClip.C.LEG_L_RX,
            0.025,
            SurrenderBladeClip.C.LEG_R_RX,
            0.025,
            SurrenderBladeClip.C.LEG_L_RZ,
            -0.04,
            SurrenderBladeClip.C.LEG_R_RZ,
            0.04
         );
         roll(p, k);
      } else {
         p.flats(
            SurrenderBladeClip.C.PITCH,
            -Math.PI / 2,
            SurrenderBladeClip.C.Z,
            0.9375,
            SurrenderBladeClip.C.R_RZ,
            0.1,
            SurrenderBladeClip.C.L_RZ,
            -0.1,
            SurrenderBladeClip.C.LEG_L_RZ,
            -0.025,
            SurrenderBladeClip.C.LEG_R_RZ,
            0.025
         );
         p.after(6.0);
      }

      if (SurrenderBladeMoves.drawn(s)) {
         double d = p.t;
         p.phase();
         p.at(d + 6.0 * k)
            .set(SurrenderBladeClip.C.R_IK, 1, SurrenderBladeClip.C.HEAD_YAW, -0.35, SurrenderBladeClip.C.HEAD_PITCH, 0.3)
            .hand(false, new SurrenderBladeRig.V(-5.5, 10.5, -0.5));
         p.at(d + 9.0 * k).step(SurrenderBladeClip.C.I_VIS, 1.0).item(2, "draw");
         p.event(SurrenderEvent.Type.SOUND, -1, 0.5, "draw_hip");
         p.at(d + 14.0 * k)
            .set(
               SurrenderBladeClip.C.R_IK,
               0,
               SurrenderBladeClip.C.HEAD_YAW,
               0,
               SurrenderBladeClip.C.HEAD_PITCH,
               0.2,
               SurrenderBladeClip.C.R_RX,
               -0.6,
               SurrenderBladeClip.C.R_RZ,
               0.2
            );
         p.at(d + 16.0 * k);
      }

      p.phase();
      switch (family) {
         case HEART:
            heart(p, s, k, two, side, new SurrenderBladeRig.V(1.5, 4.0, -1.6), "stab:heart", "heart");
            break;
         case CHOP:
            chop(p, s, k, two, side);
            break;
         case CUT:
         case STAB:
            throat(p, s, k, two, side, family == SurrenderBladeSupine.Family.STAB);
            break;
         case PIERCE:
            heart(p, s, k, two, side, new SurrenderBladeRig.V(0.0, -0.6, -3.4), "pierce:neck", "impale");
      }
   }

   static void roll(SurrenderBladeClip.Program p, double k) {
      double t = p.t;
      SurrenderSetup s = p.setup();
      boolean leftBroken = (s.broken() & 4) != 0;
      boolean rightBroken = (s.broken() & 8) != 0;
      double rock = p.random(71, 0.05, 0.1);
      double whip = p.random(72, 0.12, 0.24);
      double bounce = p.random(73, 0.05, 0.09);
      double lead = p.random(74, 0.22, 0.34);
      p.phase();
      p.at(t + 4.0 * k)
         .set(SurrenderBladeClip.C.HEAD_PITCH, -1.3, SurrenderBladeClip.C.HEAD_YAW, -0.2, SurrenderBladeClip.C.HEAD_Z, -2.2, SurrenderBladeClip.C.L_RZ, 0.3);
      p.at(t + 8.0 * k)
         .set(
            SurrenderBladeClip.C.HEAD_PITCH,
            -1.12,
            SurrenderBladeClip.C.HEAD_YAW,
            -0.55,
            SurrenderBladeClip.C.HEAD_Z,
            -1.6,
            SurrenderBladeClip.C.L_RX,
            -2.65,
            SurrenderBladeClip.C.L_RZ,
            0.1,
            SurrenderBladeClip.C.R_RZ,
            -0.46,
            SurrenderBladeClip.C.BREATH,
            0.5
         );
      SurrenderBladeMoves.breathe(p, 0.6, 0.5);
      p.event(SurrenderEvent.Type.SOUND, -1, 0.4, "strain");
      SurrenderBladeRig.Result pose = p.peek(t + 10.0 * k);
      SurrenderBladeRig.V shoulder = pose.bones()[1].t();
      SurrenderBladeRig.V ground = new SurrenderBladeRig.V(shoulder.x() + 2.4, 22.8, shoulder.z() - 7.5);
      p.at(t + 10.0 * k).flats(SurrenderBladeClip.C.L_GROUND, 0, SurrenderBladeClip.C.ROLL, 0, SurrenderBladeClip.C.TWIST, 0).ground(true, ground);
      p.at(t + 12.5 * k)
         .flat(SurrenderBladeClip.C.L_GROUND, 1.0)
         .set(SurrenderBladeClip.C.ROLL, rock, SurrenderBladeClip.C.BEND, -0.02, SurrenderBladeClip.C.R_RZ, -0.44, SurrenderBladeClip.C.HEAD_YAW, -0.6);
      p.event(SurrenderEvent.Type.CONTACT, 1, 0.3, "palm");
      p.at(t + 15.0 * k)
         .set(
            SurrenderBladeClip.C.ROLL,
            rock * 0.4,
            SurrenderBladeClip.C.TWIST,
            0.05,
            SurrenderBladeClip.C.BEND,
            -0.06,
            SurrenderBladeClip.C.HEAD_PITCH,
            -1.0,
            SurrenderBladeClip.C.R_RZ,
            -0.3
         );
      SurrenderBladeMoves.breathe(p, 0.4, 0.7);
      double push = t + 15.0 * k;
      p.at(push).phase();
      p.at(push + 3.0 * k)
         .set(
            SurrenderBladeClip.C.ROLL,
            -0.32,
            SurrenderBladeClip.C.TWIST,
            -lead * 0.6,
            SurrenderBladeClip.C.BEND,
            -0.08,
            SurrenderBladeClip.C.HEAD_YAW,
            -0.45,
            SurrenderBladeClip.C.R_RZ,
            -0.15,
            SurrenderBladeClip.C.LEG_L_RX,
            leftBroken ? 0.02 : -0.42,
            SurrenderBladeClip.C.LEG_L_RZ,
            leftBroken ? 0.02 : -0.12
         );
      p.event(SurrenderEvent.Type.SOUND, -1, 0.6, "strain");
      p.at(push + 5.5 * k)
         .set(
            SurrenderBladeClip.C.ROLL,
            -0.95,
            SurrenderBladeClip.C.TWIST,
            -lead,
            SurrenderBladeClip.C.BEND,
            -0.1,
            SurrenderBladeClip.C.HEAD_PITCH,
            -0.75,
            SurrenderBladeClip.C.HEAD_YAW,
            -0.3,
            SurrenderBladeClip.C.R_RZ,
            0.05,
            SurrenderBladeClip.C.LEG_R_RZ,
            rightBroken ? 0.14 : 0.04
         )
         .ground(true, new SurrenderBladeRig.V(shoulder.x() + 6.0, 22.8, shoulder.z() - 4.5));
      p.at(push + 8.0 * k)
         .set(
            SurrenderBladeClip.C.ROLL,
            -1.62,
            SurrenderBladeClip.C.TWIST,
            -lead * 0.7,
            SurrenderBladeClip.C.HEAD_PITCH,
            -0.5,
            SurrenderBladeClip.C.HEAD_YAW,
            -0.32,
            SurrenderBladeClip.C.HEAD_Z,
            -0.8,
            SurrenderBladeClip.C.R_RZ,
            0.12,
            SurrenderBladeClip.C.LEG_L_RX,
            leftBroken ? 0.05 : -0.3,
            SurrenderBladeClip.C.LEG_L_RZ,
            leftBroken ? 0.12 : -0.08,
            SurrenderBladeClip.C.LEG_R_RZ,
            rightBroken ? 0.2 : 0.05
         )
         .ground(true, new SurrenderBladeRig.V(shoulder.x() + 9.5, 22.8, shoulder.z() - 2.5));
      p.at(push + 9.5 * k).set(SurrenderBladeClip.C.L_GROUND, 0, SurrenderBladeClip.C.L_RX, -1.5, SurrenderBladeClip.C.L_RZ, -0.4);
      double land = push + 12.0 * k;
      p.at(land)
         .hit(SurrenderBladeClip.C.ROLL, -Math.PI - bounce * 0.35)
         .hit(SurrenderBladeClip.C.TWIST, lead * 0.25)
         .set(
            SurrenderBladeClip.C.HEAD_Z,
            -0.2,
            SurrenderBladeClip.C.HEAD_PITCH,
            -0.22,
            SurrenderBladeClip.C.HEAD_YAW,
            -0.25,
            SurrenderBladeClip.C.L_RX,
            -0.55,
            SurrenderBladeClip.C.L_RZ,
            -0.55,
            SurrenderBladeClip.C.R_RZ,
            -0.1 - whip * 0.5,
            SurrenderBladeClip.C.BEND,
            0.02,
            SurrenderBladeClip.C.LEG_L_RX,
            leftBroken ? 0.08 : -0.08,
            SurrenderBladeClip.C.LEG_L_RZ,
            leftBroken ? 0.1 : -0.02,
            SurrenderBladeClip.C.LEG_R_RX,
            rightBroken ? 0.06 : 0.0,
            SurrenderBladeClip.C.LEG_R_RZ,
            rightBroken ? 0.16 : 0.03,
            SurrenderBladeClip.C.CAM_PITCH,
            0.9
         );
      p.event(SurrenderEvent.Type.FALL, 4, 0.45, "roll");
      p.at(land + 2.5 * k)
         .set(
            SurrenderBladeClip.C.ROLL,
            -Math.PI + bounce,
            SurrenderBladeClip.C.TWIST,
            -lead * 0.1,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.22,
            SurrenderBladeClip.C.HEAD_YAW,
            0.14,
            SurrenderBladeClip.C.HEAD_Z,
            0,
            SurrenderBladeClip.C.R_RZ,
            -1.35 - whip,
            SurrenderBladeClip.C.L_RX,
            -0.3,
            SurrenderBladeClip.C.L_RZ,
            -0.5,
            SurrenderBladeClip.C.LEG_L_RZ,
            leftBroken ? 0.03 : -0.04,
            SurrenderBladeClip.C.LEG_R_RZ,
            rightBroken ? 0.07 : 0.04
         );
      p.at(land + 5.5 * k)
         .set(
            SurrenderBladeClip.C.ROLL,
            -Math.PI - bounce * 0.12,
            SurrenderBladeClip.C.TWIST,
            0,
            SurrenderBladeClip.C.HEAD_PITCH,
            -0.04,
            SurrenderBladeClip.C.HEAD_YAW,
            0.02,
            SurrenderBladeClip.C.R_RZ,
            -2.45,
            SurrenderBladeClip.C.L_RX,
            -0.18,
            SurrenderBladeClip.C.L_RZ,
            -0.3,
            SurrenderBladeClip.C.LEG_L_RX,
            leftBroken ? 0.03 : -0.03,
            SurrenderBladeClip.C.LEG_R_RX,
            0
         );
      p.at(land + 8.0 * k)
         .set(
            SurrenderBladeClip.C.ROLL,
            -Math.PI,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.04,
            SurrenderBladeClip.C.HEAD_YAW,
            0,
            SurrenderBladeClip.C.L_RZ,
            -0.25,
            SurrenderBladeClip.C.L_RX,
            -0.15,
            SurrenderBladeClip.C.R_RZ,
            -2.9,
            SurrenderBladeClip.C.BREATH,
            0.85
         );
      SurrenderBladeMoves.breathe(p, 1.6, 0.75);
      p.event(SurrenderEvent.Type.SOUND, -1, 0.5, "exhale");
      p.at(land + 13.0 * k).set(SurrenderBladeClip.C.BREATH, 0.55);
      SurrenderBladeMoves.breathe(p, 0.8, 0.5);
      p.at(land + 14.0 * k);
   }

   static void heart(SurrenderBladeClip.Program p, SurrenderSetup s, double k, boolean two, double side, SurrenderBladeRig.V target, String wound, String sound) {
      SurrenderBladeSupine.Strike f = strike(p.shape);
      double a = p.t;
      SurrenderBladeRig.V carry = new SurrenderBladeRig.V(-2.5, 4.0, -9.0);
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
      p.at(a + 18.0 * k).carry(0.9, -0.7, 0.0, f.main).set(SurrenderBladeClip.C.R_IK, 1, SurrenderBladeClip.C.HEAD_PITCH, 0.25).hand(false, carry);
      double r0 = p.value(SurrenderBladeClip.C.I_ROLL, a + 18.0 * k);
      double y0 = p.value(SurrenderBladeClip.C.I_YAW, a + 18.0 * k);
      double b = a + 22.0 * k;
      p.at(b).phase().flats(SurrenderBladeClip.C.I_DRIVE, 0, SurrenderBladeClip.C.R_ITEM, 0).bladeFlat(carry, y0, -0.7, r0, f.main);
      p.at(b + 3.0 * k).flats(SurrenderBladeClip.C.I_DRIVE, 1, SurrenderBladeClip.C.R_ITEM, 1);
      if (two) {
         p.at(b + 6.0 * k).flat(SurrenderBladeClip.C.L_ITEM, 0.0).at(b + 16.0 * k).set(SurrenderBladeClip.C.L_ITEM, 1, SurrenderBladeClip.C.L_FRAC, f.off);
      }

      SurrenderBladeRig.V hand = p.handFor(target, f.yaw, f.pitch, f.roll, f.main);
      SurrenderBladeRig.V lift = SurrenderBladeRig.V.direction(f.yaw, f.pitch).scale(-3.4);
      p.at(b + 16.0 * k).blade(hand.add(lift), f.yaw, f.pitch, f.roll, f.main).set(SurrenderBladeClip.C.HEAD_PITCH, 0.45, SurrenderBladeClip.C.CAM_D, 2.7);
      double h = b + 20.0 * k;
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
      SurrenderBladeMoves.breathe(p, 1.4, 0.7);
      p.at(h + 10.0 * k)
         .blade(hand.add(lift.scale(0.25)), f.yaw, f.pitch, f.roll, f.main)
         .set(SurrenderBladeClip.C.R_TREMOR, 0.3, SurrenderBladeClip.C.L_TREMOR, 0.3);
      p.event(SurrenderEvent.Type.CONTACT, 4, 0.3, "blade.touch");
      p.at(h + 18.0 * k)
         .blade(hand.add(lift.scale(1.1)), f.yaw, f.pitch, f.roll, f.main)
         .set(SurrenderBladeClip.C.R_TREMOR, 0.06, SurrenderBladeClip.C.L_TREMOR, 0.06, SurrenderBladeClip.C.HEAD_PITCH, 0.2, SurrenderBladeClip.C.BEND, -0.04);
      SurrenderBladeMoves.breathe(p, 0.5, 1.0);
      double go = h + 22.0 * k;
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
      SurrenderBladeRig.V deep = target.add(SurrenderBladeRig.V.direction(f.yaw, f.pitch).scale(3.6));
      p.at(go + 3.0)
         .hit(SurrenderBladeClip.C.I_TX, deep.x())
         .hit(SurrenderBladeClip.C.I_TY, deep.y())
         .hit(SurrenderBladeClip.C.I_TZ, deep.z())
         .hit(SurrenderBladeClip.C.BEND, 0.08)
         .set(SurrenderBladeClip.C.R_TREMOR, 0, SurrenderBladeClip.C.L_TREMOR, 0, SurrenderBladeClip.C.HEAD_PITCH, 0.5);
      p.event(SurrenderEvent.Type.WOUND, target.y() > 1.0 ? 4 : 0, 0.97, wound);
      p.event(SurrenderEvent.Type.BLOOD, target.y() > 1.0 ? 4 : 0, 0.9, "spurt");
      p.event(SurrenderEvent.Type.SOUND, -1, 1.0, sound);
      death(p, s, k, side, go + 3.0, true);
   }

   static void chop(SurrenderBladeClip.Program p, SurrenderSetup s, double k, boolean two, double side) {
      SurrenderBladeSupine.Strike x = strike(p.shape);
      SurrenderBladeSupine.Strike f = new SurrenderBladeSupine.Strike(
         x.yaw, x.pitch, p.swing(x.yaw, x.pitch + 1.2, x.pitch, x.roll), x.main, x.main + (x.off > x.main ? 0.22 : -0.22)
      );
      double a = p.t;
      SurrenderBladeRig.V target = new SurrenderBladeRig.V(0.0, -0.6, -3.4);
      SurrenderBladeRig.V carry = new SurrenderBladeRig.V(-2.5, 5.0, -8.6);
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
      p.at(a + 18.0 * k).carry(f.yaw, f.pitch + 1.2, f.roll, f.main).set(SurrenderBladeClip.C.R_IK, 1, SurrenderBladeClip.C.HEAD_PITCH, 0.2).hand(false, carry);
      double r0 = p.value(SurrenderBladeClip.C.I_ROLL, a + 18.0 * k);
      double y0 = p.value(SurrenderBladeClip.C.I_YAW, a + 18.0 * k);
      double b = a + 22.0 * k;
      p.at(b).phase().flats(SurrenderBladeClip.C.I_DRIVE, 0, SurrenderBladeClip.C.R_ITEM, 0).bladeFlat(carry, y0, f.pitch + 1.2, r0, f.main);
      p.at(b + 3.0 * k).flats(SurrenderBladeClip.C.I_DRIVE, 1, SurrenderBladeClip.C.R_ITEM, 1);
      if (two) {
         p.at(b + 6.0 * k).flat(SurrenderBladeClip.C.L_ITEM, 0.0).at(b + 16.0 * k).set(SurrenderBladeClip.C.L_ITEM, 1, SurrenderBladeClip.C.L_FRAC, f.off);
      }

      SurrenderBladeRig.V hand = p.handFor(target, f.yaw, f.pitch, f.roll, f.main);
      SurrenderBladeRig.V wind = hand.add(new SurrenderBladeRig.V(0.0, 0.7, -1.1));
      p.at(b + 16.0 * k)
         .blade(wind, f.yaw, f.pitch + 0.95, f.roll, f.main)
         .set(SurrenderBladeClip.C.HEAD_PITCH, 0.15, SurrenderBladeClip.C.HEAD_ROLL, -0.08, SurrenderBladeClip.C.CAM_D, 2.7);
      double h = b + 20.0 * k;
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
         .set(SurrenderBladeClip.C.R_TREMOR, 0.14, SurrenderBladeClip.C.L_TREMOR, 0.14);
      SurrenderBladeMoves.breathe(p, 1.3, 0.7);
      p.at(h + 12.0 * k)
         .blade(wind.add(new SurrenderBladeRig.V(0.0, 0.3, -0.5)), f.yaw, f.pitch + 1.05, f.roll, f.main)
         .set(SurrenderBladeClip.C.R_TREMOR, 0.04, SurrenderBladeClip.C.L_TREMOR, 0.04, SurrenderBladeClip.C.HEAD_PITCH, 0.05);
      SurrenderBladeMoves.breathe(p, 0.5, 1.0);
      double go = h + 15.0 * k;
      p.at(go)
         .phase()
         .hold(
            SurrenderBladeClip.C.I_TX,
            SurrenderBladeClip.C.I_TY,
            SurrenderBladeClip.C.I_TZ,
            SurrenderBladeClip.C.I_TYAW,
            SurrenderBladeClip.C.I_TPITCH,
            SurrenderBladeClip.C.I_TROLL,
            SurrenderBladeClip.C.HEAD_PITCH
         )
         .noReturn();
      double impact = go + 4.0;
      p.at(impact)
         .hit(SurrenderBladeClip.C.I_TX, target.x())
         .hit(SurrenderBladeClip.C.I_TY, target.y())
         .hit(SurrenderBladeClip.C.I_TZ, target.z())
         .hit(SurrenderBladeClip.C.I_TYAW, f.yaw)
         .hit(SurrenderBladeClip.C.I_TPITCH, f.pitch)
         .hit(SurrenderBladeClip.C.I_TROLL, f.roll)
         .set(SurrenderBladeClip.C.HEAD_PITCH, 0.1);
      p.settleSpace = SurrenderBladeRig.Space.HEAD;
      p.settleFromTorso(f.yaw, f.pitch, f.roll, impact).step(SurrenderBladeClip.C.I_SETTLE, 1.0);

      String sound = switch (p.shape) {
         case AXE -> "axe_hit";
         case PICKAXE -> "pick_hit";
         case SHOVEL -> "spade_hit";
         default -> "mace_hit";
         case HOE -> "hoe_hit";
      };
      boolean blunt = p.shape == SurrenderBladeShape.MACE || p.shape == SurrenderBladeShape.CLUB;
      p.event(SurrenderEvent.Type.IMPACT, 0, 1.0, sound);
      p.event(SurrenderEvent.Type.WOUND, 0, 0.95, blunt ? "crush:neck" : (p.shape == SurrenderBladeShape.PICKAXE ? "pierce:neck" : "chop:neck"));
      p.event(SurrenderEvent.Type.BLOOD, 0, 0.9, "arterial");
      p.event(SurrenderEvent.Type.SOUND, 0, 1.0, sound);
      death(p, s, k, side, impact, true);
   }

   static void throat(SurrenderBladeClip.Program p, SurrenderSetup s, double k, boolean two, double side, boolean stab) {
      double frac = stab ? (p.shape == SurrenderBladeShape.SHEARS ? 0.48 : 0.58) : (p.shape == SurrenderBladeShape.SHARD ? 0.3 : 0.44);
      double a = p.t;
      SurrenderBladeRig.V carry = new SurrenderBladeRig.V(-2.5, 5.2, -8.8);
      p.at(a)
         .flats(SurrenderBladeClip.C.I_CUSTOM, 0, SurrenderBladeClip.C.R_IK, 0, SurrenderBladeClip.C.R_ITEM, 0, SurrenderBladeClip.C.I_DRIVE, 0)
         .matchVanilla();
      p.at(a + 18.0 * k).carry(1.45, stab ? -0.3 : 0.0, 0.0, frac).set(SurrenderBladeClip.C.R_IK, 1, SurrenderBladeClip.C.HEAD_PITCH, 0.25).hand(false, carry);
      double r0 = p.value(SurrenderBladeClip.C.I_ROLL, a + 18.0 * k);
      double y0 = p.value(SurrenderBladeClip.C.I_YAW, a + 18.0 * k);
      double b = a + 22.0 * k;
      p.at(b).phase().flats(SurrenderBladeClip.C.I_DRIVE, 0, SurrenderBladeClip.C.R_ITEM, 0).bladeFlat(carry, y0, stab ? -0.3 : 0.0, r0, frac);
      p.at(b + 3.0 * k).flats(SurrenderBladeClip.C.I_DRIVE, 1, SurrenderBladeClip.C.R_ITEM, 1);
      double yaw = stab ? -3.0 : -1.95;
      double pitch = stab ? -0.85 : -0.05;
      SurrenderBladeRig.V place = SurrenderBladeThroat.fit(
         p.shape, frac, stab ? new SurrenderBladeRig.V(4.4, 1.6, -4.0) : new SurrenderBladeRig.V(3.3, -0.2, -5.7), yaw, pitch, stab
      );
      SurrenderBladeRig.V aim = stab
         ? place.sub(SurrenderBladeRig.V.direction(yaw, pitch).scale(3.2))
         : SurrenderBladeThroat.fit(p.shape, frac, new SurrenderBladeRig.V(3.8, 0.1, -6.9), yaw, pitch, false);
      p.at(b + 9.0 * k).blade(new SurrenderBladeRig.V(1.5, 2.5, -9.0), (yaw + y0) * 0.5, pitch * 0.5, r0, frac).set(SurrenderBladeClip.C.HEAD_PITCH, 0);
      p.at(b + 17.0 * k)
         .blade(aim, yaw, pitch, r0, frac)
         .set(SurrenderBladeClip.C.HEAD_PITCH, -0.35, SurrenderBladeClip.C.HEAD_YAW, stab ? -0.3 : 0.05, SurrenderBladeClip.C.CAM_D, 2.5);
      double h = b + 21.0 * k;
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
         .set(SurrenderBladeClip.C.R_TREMOR, 0.15);
      SurrenderBladeMoves.breathe(p, 1.3, 0.7);
      p.at(h + 10.0 * k).blade(stab ? aim : place, yaw, pitch, r0, frac).set(SurrenderBladeClip.C.R_TREMOR, 0.28);
      p.event(SurrenderEvent.Type.CONTACT, 0, 0.3, "blade.touch");
      p.at(h + 16.0 * k).blade(aim, yaw, pitch, r0, frac).set(SurrenderBladeClip.C.R_TREMOR, 0.05);
      SurrenderBladeMoves.breathe(p, 0.5, 1.0);
      double go = h + 19.0 * k;
      p.at(go)
         .phase()
         .hold(
            SurrenderBladeClip.C.I_TX,
            SurrenderBladeClip.C.I_TY,
            SurrenderBladeClip.C.I_TZ,
            SurrenderBladeClip.C.I_TYAW,
            SurrenderBladeClip.C.I_TPITCH,
            SurrenderBladeClip.C.I_TROLL
         )
         .noReturn();
      SurrenderBladeRig.V end = stab ? place : SurrenderBladeThroat.fit(p.shape, frac, new SurrenderBladeRig.V(-3.6, 0.6, -8.6), -2.05, pitch, false);
      double endYaw = stab ? yaw : -2.05;
      double hit = go + (stab ? 3 : 7);
      SurrenderBladeRig.V tip = p.tipFor(end, endYaw, pitch, r0, frac);
      p.at(hit)
         .hit(SurrenderBladeClip.C.I_TX, tip.x())
         .hit(SurrenderBladeClip.C.I_TY, tip.y())
         .hit(SurrenderBladeClip.C.I_TZ, tip.z())
         .hit(SurrenderBladeClip.C.I_TYAW, endYaw)
         .set(SurrenderBladeClip.C.R_TREMOR, 0);
      p.at(go + (stab ? 3 : 4))
         .event(SurrenderEvent.Type.WOUND, 0, 0.95, stab ? "stab:neck" : "cut:throat")
         .event(SurrenderEvent.Type.BLOOD, 0, 1.0, "arterial")
         .event(SurrenderEvent.Type.SOUND, 0, 1.0, stab ? "neck_stab" : "throat_cut");
      if (stab) {
         p.settleSpace = SurrenderBladeRig.Space.HEAD;
         p.at(hit).settleFromTorso(endYaw, pitch, r0, hit).step(SurrenderBladeClip.C.I_SETTLE, 1.0);
      }

      death(p, s, k, side, hit, stab);
   }

   static void death(SurrenderBladeClip.Program p, SurrenderSetup s, double k, double side, double from, boolean stuck) {
      p.at(from).phase();
      p.at(from + 4.0)
         .hit(SurrenderBladeClip.C.HEAD_PITCH, 0.02)
         .set(SurrenderBladeClip.C.BREATH, 1.1, SurrenderBladeClip.C.BEND, 0.03, SurrenderBladeClip.C.HEAD_YAW, 0.15);
      p.event(SurrenderEvent.Type.SOUND, -1, 0.8, "gasp");
      p.at(from + 14.0 * k)
         .set(
            SurrenderBladeClip.C.R_ITEM,
            stuck ? 0.0 : p.current(SurrenderBladeClip.C.R_ITEM),
            SurrenderBladeClip.C.L_ITEM,
            0,
            SurrenderBladeClip.C.R_TREMOR,
            0.25,
            SurrenderBladeClip.C.L_TREMOR,
            0.25,
            SurrenderBladeClip.C.BEND,
            0,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.05
         );
      if (!stuck) {
         p.at(from)
            .flats(
               SurrenderBladeClip.C.I_YAW,
               p.value(SurrenderBladeClip.C.I_TYAW, from),
               SurrenderBladeClip.C.I_PITCH,
               p.value(SurrenderBladeClip.C.I_TPITCH, from),
               SurrenderBladeClip.C.I_ROLL,
               p.value(SurrenderBladeClip.C.I_TROLL, from)
            );
         p.at(from + 18.0 * k)
            .set(SurrenderBladeClip.C.I_DRIVE, 0, SurrenderBladeClip.C.R_ITEM, 0)
            .carry(p.value(SurrenderBladeClip.C.I_TYAW, from) + 1.2, 0.4, p.value(SurrenderBladeClip.C.I_TROLL, from), p.current(SurrenderBladeClip.C.I_HOLD));
      }

      p.at(from + 21.0 * k)
         .set(
            SurrenderBladeClip.C.R_IK,
            0,
            SurrenderBladeClip.C.R_RX,
            -0.25,
            SurrenderBladeClip.C.R_RZ,
            0.45,
            SurrenderBladeClip.C.L_IK,
            0,
            SurrenderBladeClip.C.L_RX,
            -0.3,
            SurrenderBladeClip.C.L_RZ,
            -0.5,
            SurrenderBladeClip.C.R_TREMOR,
            0,
            SurrenderBladeClip.C.L_TREMOR,
            0
         );
      SurrenderBladeMoves.breathe(p, 2.5, 0.8);
      p.at(from + 18.0 * k).event(SurrenderEvent.Type.BLOOD, -1, 0.6, "pulse");
      p.at(from + 30.0 * k)
         .set(
            SurrenderBladeClip.C.BEND,
            0,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.1,
            SurrenderBladeClip.C.HEAD_YAW,
            side * 0.65,
            SurrenderBladeClip.C.HEAD_ROLL,
            side * 0.15,
            SurrenderBladeClip.C.R_RX,
            0.05,
            SurrenderBladeClip.C.L_RX,
            0.05,
            SurrenderBladeClip.C.R_RZ,
            0.3,
            SurrenderBladeClip.C.L_RZ,
            -0.35,
            SurrenderBladeClip.C.BREATH,
            0.3
         );
      p.event(SurrenderEvent.Type.DEATH, -1, 1.0, "");
      SurrenderBladeMoves.breathe(p, 0.5, 0.1);
      p.at(from + 44.0 * k).set(SurrenderBladeClip.C.BREATH, 0, SurrenderBladeClip.C.CAM_D, 3.2).end();
   }

   public static enum Family {
      HEART,
      CHOP,
      CUT,
      STAB,
      PIERCE;
   }

   record Strike(double yaw, double pitch, double roll, double main, double off) {
   }
}
