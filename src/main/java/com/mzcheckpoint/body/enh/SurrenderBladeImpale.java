/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.Map.Entry;

public final class SurrenderBladeImpale extends SurrenderBladeClip {
   public static final String ID = "blade.impale";
   public static final String REST = "pole_rest";
   public static final String FREE = "pole_free";
   private final Map<String, SurrenderWeaponFloor.Fixes> fixes = cache();

   public SurrenderBladeImpale() {
      super("blade.impale");
   }

   @Override
   protected void compose(SurrenderBladeClip.Program p, SurrenderSetup s) {
      p.shape = SurrenderBladeMoves.shape(s, SurrenderBladeShape.TRIDENT);
      p.hinge = SurrenderBladeRig.V.X;
      p.settleSpace = SurrenderBladeRig.Space.MODEL;
      boolean two = SurrenderBladeMoves.twoHands(s);
      double k = SurrenderBladeMoves.tempo(p, 31);
      double length = p.shape.length();
      SurrenderBladeRig.V heart = new SurrenderBladeRig.V(1.5, 4.2, -1.9);
      boolean free = free(s);
      double floor = free ? 21.0 : floor(s);
      double rise = floor - 1.6 - heart.y();
      double lean = free ? 0.45 : Math.asin(Math.min(0.95, rise / (length - 1.5)));
      double planted = -(Math.PI - lean);
      double side = s.clearLeft() >= s.clearRight() ? 1.0 : -1.0;
      p.at(0.0);
      SurrenderBladeMoves.stand(p);
      p.flats(
         SurrenderBladeClip.C.CAM_D,
         3.4,
         SurrenderBladeClip.C.CAM_YAW,
         1.75,
         SurrenderBladeClip.C.CAM_PITCH,
         0.16,
         SurrenderBladeClip.C.CAM_X,
         0,
         SurrenderBladeClip.C.CAM_Y,
         1.15,
         SurrenderBladeClip.C.CAM_Z,
         0.6
      );
      SurrenderBladeMoves.draw(p, 15.0 * k, "back");
      p.after(3.0).phase().set(SurrenderBladeClip.C.HEAD_PITCH, 0.2);
      SurrenderBladeMoves.breathe(p, 0.7, 0.35);
      p.after(6.0 * k);
      double a = p.t;
      p.phase();
      SurrenderBladeRig.Q upright = p.shape.orientation(SurrenderBladeRig.V.direction(0.0, -1.48), 0.0, SurrenderBladeRig.Q.I, p.hinge);
      double span = upright.apply(p.shape.point(0.0).sub(p.shape.point(1.0))).y();
      double low = SurrenderBladeRig.clamp((floor - 0.2 - 5.5) / span, 0.3, 0.66);
      SurrenderBladeRig.V reach = upright.apply(p.shape.point(0.0).sub(p.shape.point(low)));
      SurrenderBladeRig.V stand = new SurrenderBladeRig.V(-2.6, SurrenderBladeRig.clamp(floor - 0.2 - reach.y(), -1.0, 8.5), -8.5);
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
      p.at(a + 4.0 * k)
         .set(SurrenderBladeClip.C.R_IK, 0.6, SurrenderBladeClip.C.I_PITCH, -0.75)
         .hand(false, new SurrenderBladeRig.V(-3.2, stand.y() - 4.0, -6.5));
      p.at(a + 7.0 * k)
         .set(SurrenderBladeClip.C.R_IK, 0.85, SurrenderBladeClip.C.I_HOLD, low, SurrenderBladeClip.C.I_PITCH, -1.4)
         .hand(false, stand.add(new SurrenderBladeRig.V(0.4, -3.2, 0.6)));
      p.at(a + 10.0 * k)
         .set(
            SurrenderBladeClip.C.I_HOLD,
            low,
            SurrenderBladeClip.C.I_YAW,
            0,
            SurrenderBladeClip.C.I_PITCH,
            -1.48,
            SurrenderBladeClip.C.I_ROLL,
            0,
            SurrenderBladeClip.C.R_IK,
            1,
            SurrenderBladeClip.C.HEAD_PITCH,
            -0.25
         )
         .hand(false, stand);
      if (!free) {
         p.event(SurrenderEvent.Type.CONTACT, -1, 0.3, "pole_ground");
      }

      p.at(a + 16.0 * k)
         .hold(SurrenderBladeClip.C.I_YAW, SurrenderBladeClip.C.I_PITCH, SurrenderBladeClip.C.R_X, SurrenderBladeClip.C.R_Y, SurrenderBladeClip.C.R_Z)
         .set(SurrenderBladeClip.C.HEAD_PITCH, -0.1);
      SurrenderBladeMoves.breathe(p, 1.0, 0.4);
      double b = a + 20.0 * k;
      p.at(b).phase().flats(SurrenderBladeClip.C.I_DRIVE, 0, SurrenderBladeClip.C.R_ITEM, 0).bladeFlat(stand, 0.0, -1.48, 0.0, low);
      p.at(b + 3.0 * k).flats(SurrenderBladeClip.C.I_DRIVE, 1, SurrenderBladeClip.C.R_ITEM, 1);
      if (two) {
         p.at(b + 4.0 * k).flat(SurrenderBladeClip.C.L_ITEM, 0.0).at(b + 10.0 * k).set(SurrenderBladeClip.C.L_ITEM, 1, SurrenderBladeClip.C.L_FRAC, low + 0.12);
      }

      SurrenderBladeRig.V tip = heart.add(SurrenderBladeRig.V.direction(0.0, planted).scale(-0.4));
      SurrenderBladeRig.V hand = p.handFor(tip.add(SurrenderBladeRig.V.direction(0.0, planted).scale(-1.8)), 0.0, planted, 0.0, 0.8);
      p.at(b + 12.0 * k)
         .blade(on(p, floor, -1.75, low + 0.08, -1.5, -11.0), 0.0, -1.75, 0.0, low + 0.08)
         .set(SurrenderBladeClip.C.I_HOLD, low + 0.08, SurrenderBladeClip.C.BEND, 0.12, SurrenderBladeClip.C.HEAD_PITCH, 0.25);
      p.at(b + 24.0 * k)
         .blade(hand, 0.0, planted, 0.0, 0.8)
         .set(
            SurrenderBladeClip.C.I_HOLD,
            0.8,
            SurrenderBladeClip.C.L_FRAC,
            two && length > 24.0 ? 0.91 : 0.71,
            SurrenderBladeClip.C.BEND,
            0,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.45,
            SurrenderBladeClip.C.CAM_D,
            3.0
         );
      double c = b + 30.0 * k;
      p.at(c)
         .phase()
         .hold(
            SurrenderBladeClip.C.I_TX,
            SurrenderBladeClip.C.I_TY,
            SurrenderBladeClip.C.I_TZ,
            SurrenderBladeClip.C.I_TYAW,
            SurrenderBladeClip.C.I_TPITCH,
            SurrenderBladeClip.C.I_TROLL
         );
      SurrenderBladeRig.V near = p.tipFor(hand, 0.0, planted, 0.0, 0.8);
      p.at(c + 4.0 * k)
         .tip(near.add(SurrenderBladeRig.V.direction(0.0, planted).scale(0.8)), 0.0, planted, 0.0)
         .set(SurrenderBladeClip.C.R_TREMOR, 0.15, SurrenderBladeClip.C.L_TREMOR, 0.15);
      p.event(SurrenderEvent.Type.CONTACT, 4, 0.3, "blade.touch");
      ground(p, free ? Double.NaN : floor, b + 3.0 * k, c + 4.0 * k);
      boolean mirrored = p.mirror;
      p.mirror = false;
      SurrenderBladeRig.V touch = p.peek(c + 4.0 * k).tip();
      p.mirror = mirrored;
      p.at(c + 4.0 * k)
         .flats(
            SurrenderBladeClip.C.I_SETTLE,
            0,
            SurrenderBladeClip.C.I_SX,
            touch.x(),
            SurrenderBladeClip.C.I_SY,
            touch.y(),
            SurrenderBladeClip.C.I_SZ,
            touch.z(),
            SurrenderBladeClip.C.I_SYAW,
            0,
            SurrenderBladeClip.C.I_SPITCH,
            free ? planted : plant(p, floor, touch, planted),
            SurrenderBladeClip.C.I_SROLL,
            0
         );
      p.at(c + 6.0 * k).flat(SurrenderBladeClip.C.I_SETTLE, 1.0);
      SurrenderBladeMoves.breathe(p, 1.2, 0.6);
      p.at(c + 20.0 * k)
         .set(SurrenderBladeClip.C.HEAD_PITCH, 0.2, SurrenderBladeClip.C.R_TREMOR, 0.28, SurrenderBladeClip.C.L_TREMOR, 0.28, SurrenderBladeClip.C.BEND, -0.04);
      SurrenderBladeMoves.breathe(p, 0.6, 0.9);
      p.at(c + 30.0 * k)
         .set(SurrenderBladeClip.C.HEAD_PITCH, 0.5, SurrenderBladeClip.C.R_TREMOR, 0.05, SurrenderBladeClip.C.L_TREMOR, 0.05, SurrenderBladeClip.C.BEND, 0.04);
      double f = c + 34.0 * k;
      p.at(f)
         .phase()
         .flats(SurrenderBladeClip.C.PITCH, 0, SurrenderBladeClip.C.PIVOT_Z, 0.14, SurrenderBladeClip.C.PIVOT_Y, 0)
         .hold(SurrenderBladeClip.C.BEND, SurrenderBladeClip.C.HEAD_PITCH)
         .noReturn();
      p.at(f + 6.0)
         .hit(SurrenderBladeClip.C.PITCH, 0.27)
         .hit(SurrenderBladeClip.C.BEND, 0.16)
         .set(SurrenderBladeClip.C.HEAD_PITCH, 0.7, SurrenderBladeClip.C.R_TREMOR, 0, SurrenderBladeClip.C.L_TREMOR, 0, SurrenderBladeClip.C.CAM_D, 2.8);
      p.event(SurrenderEvent.Type.WOUND, 4, 0.95, "impale:chest");
      p.event(SurrenderEvent.Type.BLOOD, 4, 0.8, "spurt");
      p.event(SurrenderEvent.Type.SOUND, 4, 1.0, "impale");
      double g = f + 6.0;
      p.at(g).phase().flat(SurrenderBladeClip.C.GROUND, 0.0);
      p.at(g + 6.0 * k)
         .set(
            SurrenderBladeClip.C.R_ITEM,
            0,
            SurrenderBladeClip.C.L_ITEM,
            0,
            SurrenderBladeClip.C.R_IK,
            0,
            SurrenderBladeClip.C.R_RX,
            -0.3,
            SurrenderBladeClip.C.L_RX,
            -0.35,
            SurrenderBladeClip.C.R_RZ,
            0.2,
            SurrenderBladeClip.C.L_RZ,
            -0.2,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.55,
            SurrenderBladeClip.C.BREATH,
            0.4
         );
      SurrenderBladeMoves.breathe(p, 1.5, 0.4);
      p.at(g + 11.0 * k)
         .set(
            SurrenderBladeClip.C.PITCH,
            0.3,
            SurrenderBladeClip.C.KNEEL_L,
            0.3,
            SurrenderBladeClip.C.KNEEL_R,
            0.24,
            SurrenderBladeClip.C.HIP_Z,
            0.4,
            SurrenderBladeClip.C.BEND,
            0.22,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.62,
            SurrenderBladeClip.C.GROUND,
            1
         );
      p.event(SurrenderEvent.Type.SOUND, -1, 0.6, "gurgle");
      p.at(g + 16.0 * k)
         .set(
            SurrenderBladeClip.C.PITCH,
            0.36,
            SurrenderBladeClip.C.KNEEL_L,
            0.46,
            SurrenderBladeClip.C.KNEEL_R,
            0.38,
            SurrenderBladeClip.C.HIP_Z,
            0.6,
            SurrenderBladeClip.C.BEND,
            0.27,
            SurrenderBladeClip.C.HEAD_PITCH,
            0.68,
            SurrenderBladeClip.C.HEAD_ROLL,
            side * 0.12,
            SurrenderBladeClip.C.CAM_D,
            3.2,
            SurrenderBladeClip.C.CAM_PITCH,
            0.3,
            SurrenderBladeClip.C.GROUND,
            1
         );
      lodge(p, free ? Double.NaN : floor, g, g + 11.0 * k, g + 16.0 * k);
      p.at(g + 16.0 * k).fall(SurrenderRagdoll.Push.toward(side, -0.45, 0.026, 4), 4);
      p.at(g + 22.0 * k).event(SurrenderEvent.Type.DEATH, -1, 1.0, "");
      p.at(g + 22.0 * k).end();
   }

   public static boolean free(SurrenderSetup s) {
      return s.param("pole_free", 0.0) > 0.5;
   }

   public static List<BodyMesh.Point> ends(SurrenderSetup s, String id) {
      List<BodyMesh.Point> out = new ArrayList<>();
      if (!free(s) && SurrenderClips.get(id) instanceof SurrenderBladeClip clip) {
         SurrenderBladeShape var10 = clip.program(s).shape;

         for (SurrenderEvent e : clip.events(s)) {
            if (e.type() == SurrenderEvent.Type.CONTACT && (e.key().endsWith("_ground") || e.key().equals("blade.touch"))) {
               SurrenderBladeRig.Result r = clip.evaluate(e.tick(), s);
               if (r.item() != null) {
                  SurrenderBladeRig.V m = r.item().apply(var10.point(0.0));
                  BodyMesh.Point body = SurrenderRig.toBody(new BodyMesh.Point(m.x(), m.y(), m.z()));
                  out.add(new BodyMesh.Point(body.x(), body.y(), body.z()));
               }
            }
         }

         return out;
      } else {
         return out;
      }
   }

   static Map<String, SurrenderWeaponFloor.Fixes> cache() {
      return Collections.synchronizedMap(new LinkedHashMap<String, SurrenderWeaponFloor.Fixes>(16, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(Entry<String, SurrenderWeaponFloor.Fixes> eldest) {
            return this.size() > 24;
         }
      });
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
               k -> SurrenderWeaponFloor.sequence(this.fallStart(setup), this.duration(setup), 0.25, t -> probe(super.sample(t, setup), setup, shape))
            );
         return rested(pose, tick, setup, shape, fix);
      }
   }

   static double support(SurrenderSetup s, BodyMesh.Point at) {
      return s.ground().floor(at.x(), at.z());
   }

   static BodyMesh.Point world(BodyMesh.Frame held, SurrenderBladeRig.X local, SurrenderBladeRig.V point) {
      return held.apply(scaled(local.apply(point)));
   }

   static SurrenderPose rested(SurrenderPose pose, double tick, SurrenderSetup s, SurrenderBladeShape shape, SurrenderWeaponFloor.Fixes fixes) {
      SurrenderWeaponFloor.Probe probe = probe(pose, s, shape);
      if (probe == null) {
         return pose;
      } else {
         double[] fix = fixes.at(tick);
         if (SurrenderWeaponFloor.idle(fix)) {
            return pose;
         } else {
            SurrenderPose.Grip fixed = SurrenderWeaponFloor.grip(probe, fix);
            return s.workingLeft() ? pose.withGrips(fixed, pose.right()) : pose.withGrips(pose.left(), fixed);
         }
      }
   }

   static SurrenderWeaponFloor.Probe probe(SurrenderPose pose, SurrenderSetup s, SurrenderBladeShape shape) {
      boolean left = s.workingLeft();
      SurrenderPose.Grip grip = left ? pose.left() : pose.right();
      if (grip != null && grip.visible() && shape != null) {
         BodyMesh.Frame hand = SurrenderRig.partFrame(pose.root(), SurrenderWeaponFloor.arm(pose.joint(left ? 1 : 5), s.slim(), left));
         BodyMesh.Frame held = hand.multiply(SurrenderRagdoll.gripFrame(grip));
         SurrenderBladeRig.X local = SurrenderBladeShape.hand(left).mul(shape.display.transform(left));
         BodyMesh.Point[] points = new BodyMesh.Point[17];

         for (int i = 0; i <= 16; i++) {
            points[i] = scaled(local.apply(shape.point(i / 16.0)));
         }

         return new SurrenderWeaponFloor.Probe(
            hand, held, held.apply(scaled(local.apply(shape.business()))), points, at -> support(s, at), SurrenderRig.groundShift(pose, s.slim()), 0.2, true
         );
      } else {
         return null;
      }
   }

   static BodyMesh.Point scaled(SurrenderBladeRig.V q) {
      return new BodyMesh.Point(q.x() / 16.0, q.y() / 16.0, q.z() / 16.0);
   }

   static double floor(SurrenderSetup s) {
      return 24.0 - 16.0 * Math.max(-0.5, Math.min(0.6, s.param("pole_rest", 0.0)));
   }

   static SurrenderBladeRig.V on(SurrenderBladeClip.Program p, double floor, double pitch, double fraction, double x, double z) {
      SurrenderBladeRig.V d = p.shape
         .orientation(SurrenderBladeRig.V.direction(0.0, pitch), 0.0, SurrenderBladeRig.Q.I, p.hinge)
         .apply(p.shape.point(0.0).sub(p.shape.point(fraction)));
      return new SurrenderBladeRig.V(x, SurrenderBladeRig.clamp(floor - 0.2 - d.y(), -1.0, 8.5), z);
   }

   static void ground(SurrenderBladeClip.Program p, double floor, double from, double to) {
      boolean mirrored = p.mirror;
      p.mirror = false;
      TreeSet<Double> times = new TreeSet<>();
      SurrenderBladeTrack keys = p.tracks.get(SurrenderBladeClip.C.I_TX);

      for (int i = 0; keys != null && i < keys.size(); i++) {
         if (keys.time(i) >= from - 1.0E-6 && keys.time(i) <= to + 1.0E-6) {
            times.add(keys.time(i));
         }
      }

      for (double t = from; t <= to + 1.0E-6; t += Math.max(0.75, (to - from) / 40.0)) {
         Double low = times.floor(t);
         Double high = times.ceiling(t);
         if ((low == null || t - low > 0.4) && (high == null || high - t > 0.4)) {
            times.add(t);
         }
      }

      for (int pass = 0; pass < 5; pass++) {
         for (double tx : times) {
            SurrenderBladeRig.Result r = p.peek(tx);
            if (r.item() != null && r.tip() != null) {
               SurrenderBladeRig.V a = r.item().apply(p.shape.point(0.0));
               SurrenderBladeRig.V d = r.item().apply(p.shape.point(1.0)).sub(a);
               SurrenderBladeRig.V shoulder = r.bones()[5].t();
               double dd = Math.max(1.0E-6, d.dot(d));
               double along = SurrenderBladeRig.clamp(-a.sub(shoulder).dot(d) / dd, 0.2, 0.86);
               SurrenderBladeRig.V off = shoulder.sub(a.add(d.scale(along)));
               double far = off.length() - 9.6;
               SurrenderBladeRig.V pull = far > 0.0
                  ? new SurrenderBladeRig.V(off.x(), 0.0, off.z()).scale(far / Math.max(1.0E-6, off.length()))
                  : SurrenderBladeRig.V.ZERO;
               double delta = Double.isNaN(floor) ? Math.min(0.0, 22.0 - a.y()) : floor - 0.2 - a.y();
               if (!(Math.abs(delta) < 0.05) || !(far <= 0.0)) {
                  SurrenderBladeRig.V local = r.bones()[4].inverse().apply(r.tip().add(new SurrenderBladeRig.V(pull.x(), delta, pull.z())));
                  p.at(tx).set(SurrenderBladeClip.C.I_TX, local.x(), SurrenderBladeClip.C.I_TY, local.y(), SurrenderBladeClip.C.I_TZ, local.z());
               }
            }
         }
      }

      TreeSet<Double> slides = new TreeSet<>();
      SurrenderBladeTrack holds = p.tracks.get(SurrenderBladeClip.C.I_HOLD);

      for (int ix = 0; holds != null && ix < holds.size(); ix++) {
         if (holds.time(ix) >= from - 1.0E-6 && holds.time(ix) <= to + 1.0E-6) {
            slides.add(holds.time(ix));
         }
      }

      for (double txx = from; txx <= to + 1.0E-6; txx += 0.5) {
         Double low = slides.floor(txx);
         Double high = slides.ceiling(txx);
         if ((low == null || txx - low > 0.3) && (high == null || high - txx > 0.3)) {
            slides.add(txx);
         }
      }

      for (double txxx : slides) {
         SurrenderBladeRig.Result r = p.peek(txxx);
         if (r.item() != null) {
            double hold = p.value(SurrenderBladeClip.C.I_HOLD, txxx);
            SurrenderBladeRig.V shoulder = r.bones()[5].t();
            SurrenderBladeRig.V a = r.item().apply(p.shape.point(0.0));
            SurrenderBladeRig.V d = r.item().apply(p.shape.point(1.0)).sub(a);
            SurrenderBladeRig.V w = a.sub(shoulder);
            double dd = d.dot(d);
            double reach = 9.9;
            if (!(dd < 1.0E-6) && !(w.add(d.scale(hold)).length() <= reach)) {
               double closest = -w.dot(d) / dd;
               double near = w.add(d.scale(closest)).length();
               double fit = near >= reach ? closest : closest + Math.signum(hold - closest) * Math.sqrt((reach * reach - near * near) / dd);
               p.at(txxx).set(SurrenderBladeClip.C.I_HOLD, SurrenderBladeRig.clamp(fit, 0.2, 0.86));
            }
         }
      }

      p.mirror = mirrored;
   }

   static void lodge(SurrenderBladeClip.Program p, double floor, double from, double... times) {
      boolean mirrored = p.mirror;
      p.mirror = false;
      SurrenderBladeRig.Result at = p.peek(from);
      SurrenderBladeRig.V lodged = at.bones()[4].inverse().apply(at.tip());

      for (double time : times) {
         SurrenderBladeRig.V tip = p.peek(time).bones()[4].apply(lodged);
         p.at(time)
            .set(
               SurrenderBladeClip.C.I_SX,
               tip.x(),
               SurrenderBladeClip.C.I_SY,
               tip.y(),
               SurrenderBladeClip.C.I_SZ,
               tip.z(),
               SurrenderBladeClip.C.I_SPITCH,
               Double.isNaN(floor) ? p.value(SurrenderBladeClip.C.I_SPITCH, time) : plant(p, floor, tip, p.value(SurrenderBladeClip.C.I_SPITCH, time))
            );
      }

      p.mirror = mirrored;
   }

   static double plant(SurrenderBladeClip.Program p, double floor, SurrenderBladeRig.V tip, double guess) {
      SurrenderBladeRig.V shaft = p.shape.point(0.0).sub(p.shape.business());
      double best = guess;
      double error = Double.MAX_VALUE;

      for (int i = -80; i <= 80; i++) {
         double pitch = guess + i * 0.01;
         double y = tip.y() + p.shape.orientation(SurrenderBladeRig.V.direction(0.0, pitch), 0.0, SurrenderBladeRig.Q.I, p.hinge).apply(shaft).y();
         double e = Math.abs(y - (floor - 0.2)) + Math.abs(i) * 1.0E-4;
         if (e < error) {
            error = e;
            best = pitch;
         }
      }

      return best;
   }
}
