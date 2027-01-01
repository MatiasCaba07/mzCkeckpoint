/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class SurrenderBladeThroat extends SurrenderBladeClip {
   public static final String CUT = "blade.throat_cut";
   public static final String STAB = "blade.neck_stab";
   private final boolean stab;

   public SurrenderBladeThroat(boolean stab) {
      super(stab ? "blade.neck_stab" : "blade.throat_cut");
      this.stab = stab;
   }

   static SurrenderBladeRig.V fit(SurrenderBladeShape shape, double frac, SurrenderBladeRig.V hand, double yaw, double pitch, boolean stab) {
      SurrenderBladeShape ref = stab ? SurrenderBladeShape.ARROW : SurrenderBladeShape.KNIFE;
      double wanted = ref.business().sub(ref.point(stab ? 0.58 : 0.44)).length();
      double have = shape.business().sub(shape.point(frac)).length();
      return hand.add(SurrenderBladeRig.V.direction(yaw, pitch).scale(wanted - have));
   }

   @Override
   protected void compose(SurrenderBladeClip.Program p, SurrenderSetup s) {
      p.shape = SurrenderBladeMoves.shape(s, this.stab ? SurrenderBladeShape.ARROW : SurrenderBladeShape.KNIFE);
      p.hinge = SurrenderBladeRig.V.Y;
      p.leftSpace = SurrenderBladeRig.Space.HEAD;
      boolean two = SurrenderBladeMoves.twoHands(s);
      double k = SurrenderBladeMoves.tempo(p, 21);
      double frac = this.stab ? (p.shape == SurrenderBladeShape.SHEARS ? 0.48 : 0.58) : (p.shape == SurrenderBladeShape.SHARD ? 0.3 : 0.44);
      p.at(0.0);
      SurrenderBladeMoves.stand(p);
      p.flats(
         SurrenderBladeClip.C.CAM_D,
         2.35,
         SurrenderBladeClip.C.CAM_YAW,
         2.55,
         SurrenderBladeClip.C.CAM_PITCH,
         0.1,
         SurrenderBladeClip.C.CAM_X,
         0,
         SurrenderBladeClip.C.CAM_Y,
         1.45,
         SurrenderBladeClip.C.CAM_Z,
         0.15
      );
      SurrenderBladeMoves.draw(p, 15.0 * k, this.stab && p.shape == SurrenderBladeShape.ARROW ? "back" : "hip");
      p.after(3.0).phase().set(SurrenderBladeClip.C.HEAD_PITCH, 0.35, SurrenderBladeClip.C.BEND, 0.02);
      SurrenderBladeMoves.breathe(p, 0.8, 0.4);
      p.after(7.0 * k);
      double a = p.t;
      p.phase();
      SurrenderBladeRig.V carry = new SurrenderBladeRig.V(-2.5, 5.2, -8.8);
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
            SurrenderBladeClip.C.L_IK,
            0
         )
         .matchVanilla();
      double r0 = p.flatRoll(0.0);
      p.at(a + 12.0 * k)
         .set(
            SurrenderBladeClip.C.I_HOLD,
            frac,
            SurrenderBladeClip.C.I_YAW,
            1.45,
            SurrenderBladeClip.C.I_PITCH,
            this.stab ? -0.3 : 0.0,
            SurrenderBladeClip.C.I_ROLL,
            r0,
            SurrenderBladeClip.C.R_IK,
            1,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.3
         )
         .hand(false, carry);
      p.at(a + 17.0 * k)
         .hold(SurrenderBladeClip.C.I_YAW, SurrenderBladeClip.C.I_PITCH, SurrenderBladeClip.C.R_X, SurrenderBladeClip.C.R_Y, SurrenderBladeClip.C.R_Z)
         .set(SurrenderBladeClip.C.HEAD_PITCH, 0.25);
      SurrenderBladeMoves.breathe(p, 0.9, 0.4);
      double b = a + 21.0 * k;
      p.at(b).phase().flats(SurrenderBladeClip.C.I_DRIVE, 0, SurrenderBladeClip.C.R_ITEM, 0).bladeFlat(carry, 1.45, this.stab ? -0.3 : 0.0, r0, frac);
      p.at(b + 3.0 * k).flats(SurrenderBladeClip.C.I_DRIVE, 1, SurrenderBladeClip.C.R_ITEM, 1);
      SurrenderBladeRig.V place;
      SurrenderBladeRig.V aim;
      SurrenderBladeRig.V end;
      double yaw;
      double pitch;
      double endYaw;
      if (this.stab) {
         yaw = -3.0;
         pitch = -0.85;
         place = new SurrenderBladeRig.V(4.4, 1.6, -4.0);
         SurrenderBladeRig.V d = SurrenderBladeRig.V.direction(yaw, pitch);
         aim = place.sub(d.scale(3.2));
         end = place;
         endYaw = yaw;
      } else {
         yaw = -1.95;
         pitch = -0.05;
         place = new SurrenderBladeRig.V(3.3, -0.2, -5.7);
         aim = place.add(new SurrenderBladeRig.V(0.5, 0.3, -1.2));
         end = new SurrenderBladeRig.V(-3.6, 0.6, -8.6);
         endYaw = -2.05;
      }

      place = fit(p.shape, frac, place, yaw, pitch, this.stab);
      aim = fit(p.shape, frac, aim, yaw, pitch, this.stab);
      end = fit(p.shape, frac, end, endYaw, pitch, this.stab);
      p.at(b + 9.0 * k)
         .blade(new SurrenderBladeRig.V(1.5, 2.5, -9.0), (yaw + 1.45) * 0.5, pitch * 0.5, r0, frac)
         .set(SurrenderBladeClip.C.HEAD_PITCH, 0, SurrenderBladeClip.C.HEAD_YAW, 0.1);
      p.at(b + 16.0 * k)
         .blade(aim, yaw, pitch, r0, frac)
         .set(
            SurrenderBladeClip.C.HEAD_PITCH,
            this.stab ? -0.12 : -0.32,
            SurrenderBladeClip.C.HEAD_ROLL,
            this.stab ? -0.24 : -0.06,
            SurrenderBladeClip.C.HEAD_YAW,
            this.stab ? -0.12 : 0.05,
            SurrenderBladeClip.C.CAM_D,
            2.2
         );
      if (two) {
         p.at(b + 10.0 * k)
            .set(SurrenderBladeClip.C.L_IK, 1, SurrenderBladeClip.C.L_RX, -0.6)
            .hand(true, this.stab ? new SurrenderBladeRig.V(-2.5, -6.5, 1.5) : new SurrenderBladeRig.V(1.2, -7.6, 1.8))
            .at(b + 4.0 * k)
            .hand(true, new SurrenderBladeRig.V(2.0, -2.0, -8.0));
      }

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
         .set(SurrenderBladeClip.C.R_TREMOR, 0.12);
      SurrenderBladeMoves.breathe(p, 1.0, 0.55);
      p.at(h + 8.0 * k)
         .blade(this.stab ? place.sub(SurrenderBladeRig.V.direction(yaw, pitch).scale(0.6)) : place, yaw, pitch, r0, frac)
         .set(SurrenderBladeClip.C.R_TREMOR, 0.22);
      p.event(SurrenderEvent.Type.CONTACT, 0, 0.3, "blade.touch");
      if (p.random(22, 0.0, 1.0) < 0.65) {
         p.at(h + 13.0 * k)
            .blade(
               this.stab ? place.sub(SurrenderBladeRig.V.direction(yaw, pitch).scale(0.2)) : place.add(new SurrenderBladeRig.V(-1.2, 0.3, -0.4)),
               yaw - 0.05,
               pitch,
               r0,
               frac
            )
            .set(SurrenderBladeClip.C.HEAD_PITCH, this.stab ? -0.05 : -0.2, SurrenderBladeClip.C.R_TREMOR, 0.35);
         p.event(SurrenderEvent.Type.WOUND, 0, 0.12, "nick:neck");
         p.event(SurrenderEvent.Type.BLOOD, 0, 0.12, "trickle");
         p.event(SurrenderEvent.Type.SOUND, -1, 0.4, "gasp");
         p.at(h + 21.0 * k)
            .blade(this.stab ? aim : place.add(new SurrenderBladeRig.V(0.3, 0.0, -0.5)), yaw, pitch, r0, frac)
            .set(SurrenderBladeClip.C.HEAD_PITCH, this.stab ? -0.12 : -0.34, SurrenderBladeClip.C.R_TREMOR, 0.2);
         h += 22.0 * k;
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

      SurrenderBladeMoves.breathe(p, 0.5, 0.9);
      p.at(h + 6.0 * k)
         .blade(this.stab ? aim : place, yaw, pitch, r0, frac)
         .set(SurrenderBladeClip.C.R_TREMOR, 0.05, SurrenderBladeClip.C.BEND, -0.03, SurrenderBladeClip.C.CAM_D, 2.1);
      double go = h + 9.0 * k;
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
      double hit = go + (this.stab ? 3 : 7);
      SurrenderBladeRig.V tip = p.tipFor(end, endYaw, pitch, r0, frac);
      p.at(hit)
         .hit(SurrenderBladeClip.C.I_TX, tip.x())
         .hit(SurrenderBladeClip.C.I_TY, tip.y())
         .hit(SurrenderBladeClip.C.I_TZ, tip.z())
         .hit(SurrenderBladeClip.C.I_TYAW, endYaw)
         .hit(SurrenderBladeClip.C.I_TPITCH, pitch)
         .set(SurrenderBladeClip.C.R_TREMOR, 0, SurrenderBladeClip.C.BEND, 0.08, SurrenderBladeClip.C.HEAD_PITCH, this.stab ? -0.05 : -0.15);
      p.at(go + (this.stab ? 3 : 4))
         .event(SurrenderEvent.Type.WOUND, 0, 0.95, this.stab ? "stab:neck" : "cut:throat")
         .event(SurrenderEvent.Type.BLOOD, 0, 1.0, "arterial")
         .event(SurrenderEvent.Type.SOUND, 0, 1.0, this.stab ? "neck_stab" : "throat_cut");
      p.at(hit).phase();
      if (this.stab) {
         p.settleSpace = SurrenderBladeRig.Space.HEAD;
         p.settleFromTorso(endYaw, pitch, r0, hit).step(SurrenderBladeClip.C.I_SETTLE, 1.0);
         if (two && p.shape == SurrenderBladeShape.ARROW) {
            p.at(hit + 10.0).set(SurrenderBladeClip.C.L_ITEM, 1, SurrenderBladeClip.C.L_FRAC, 0.05, SurrenderBladeClip.C.R_ITEM, 0.4);
            p.at(hit + 14.0)
               .set(SurrenderBladeClip.C.R_ITEM, 0, SurrenderBladeClip.C.R_IK, 0, SurrenderBladeClip.C.R_RX, -0.2, SurrenderBladeClip.C.R_RZ, 0.25);
            SurrenderBladeRig.V deeper = p.toHead(SurrenderBladeRig.V.direction(endYaw, pitch), hit).scale(1.1);
            p.at(hit + 16.0)
               .hit(SurrenderBladeClip.C.I_SX, p.value(SurrenderBladeClip.C.I_SX, hit) + deeper.x())
               .hit(SurrenderBladeClip.C.I_SY, p.value(SurrenderBladeClip.C.I_SY, hit) + deeper.y())
               .hit(SurrenderBladeClip.C.I_SZ, p.value(SurrenderBladeClip.C.I_SZ, hit) + deeper.z())
               .event(SurrenderEvent.Type.WOUND, 0, 0.5, "push:neck");
            p.at(hit + 24.0).set(SurrenderBladeClip.C.L_ITEM, 0, SurrenderBladeClip.C.L_IK, 1).hand(true, new SurrenderBladeRig.V(-0.5, -0.8, -5.2));
         } else {
            p.at(hit + 6.0)
               .set(SurrenderBladeClip.C.R_ITEM, 0, SurrenderBladeClip.C.R_IK, 0, SurrenderBladeClip.C.R_RX, -0.25, SurrenderBladeClip.C.R_RZ, 0.25);
            if (two) {
               p.at(hit + 10.0).set(SurrenderBladeClip.C.L_IK, 1).hand(true, new SurrenderBladeRig.V(2.5, -1.2, -4.2));
            }
         }
      } else {
         p.at(hit)
            .flats(SurrenderBladeClip.C.I_YAW, endYaw, SurrenderBladeClip.C.I_PITCH, pitch, SurrenderBladeClip.C.I_ROLL, r0, SurrenderBladeClip.C.I_HOLD, frac);
         p.at(hit + 12.0)
            .set(
               SurrenderBladeClip.C.I_DRIVE,
               0,
               SurrenderBladeClip.C.R_ITEM,
               0,
               SurrenderBladeClip.C.R_IK,
               1,
               SurrenderBladeClip.C.I_YAW,
               -2.3,
               SurrenderBladeClip.C.I_PITCH,
               0.55
            )
            .hand(false, new SurrenderBladeRig.V(-5.0, 6.5, -7.0));
         p.at(hit + 20.0)
            .set(SurrenderBladeClip.C.R_IK, 0, SurrenderBladeClip.C.R_RX, -0.15, SurrenderBladeClip.C.R_RZ, 0.25, SurrenderBladeClip.C.I_PITCH, 0.9);
         if (two) {
            p.at(hit + 6.0).set(SurrenderBladeClip.C.L_IK, 1).hand(true, new SurrenderBladeRig.V(-0.3, -0.6, -5.3));
         }
      }

      p.at(hit + 6.0)
         .set(
            SurrenderBladeClip.C.HEAD_PITCH,
            0.35,
            SurrenderBladeClip.C.HEAD_ROLL,
            0,
            SurrenderBladeClip.C.HEAD_YAW,
            0,
            SurrenderBladeClip.C.BREATH,
            0.7,
            SurrenderBladeClip.C.CAM_D,
            2.5
         );
      p.event(SurrenderEvent.Type.SOUND, -1, 0.7, "gurgle");
      SurrenderBladeMoves.breathe(p, 2.5, 0.7);
      p.at(hit + 14.0 * k).event(SurrenderEvent.Type.BLOOD, 0, 0.7, "pulse");
      p.at(hit + 20.0 * k).set(SurrenderBladeClip.C.HEAD_PITCH, 0.55, SurrenderBladeClip.C.BEND, 0.14);
      p.at(hit + 24.0 * k).event(SurrenderEvent.Type.BLOOD, 0, 0.5, "pulse");
      p.at(hit + 26.0 * k);
      SurrenderBladeMoves.fallDown(p, s, k, false, false);
   }
}
