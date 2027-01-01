/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Map.Entry;

public abstract class SurrenderBladeClip implements SurrenderClip {
   private final String id;
   private final Map<String, SurrenderBladeClip.Program> cache = Collections.synchronizedMap(
      new LinkedHashMap<String, SurrenderBladeClip.Program>(16, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(Entry<String, SurrenderBladeClip.Program> eldest) {
            return this.size() > 12;
         }
      }
   );
   public static final double ENTRY = 5.0;
   public static final double BRAKE = 3.0;
   public static final double PACE = 0.2;

   protected SurrenderBladeClip(String id) {
      this.id = id;
   }

   @Override
   public String id() {
      return this.id;
   }

   protected abstract void compose(SurrenderBladeClip.Program var1, SurrenderSetup var2);

   public SurrenderBladeClip.Program program(SurrenderSetup setup) {
      SurrenderSetup s = setup == null ? SurrenderSetup.DEFAULT : setup;
      String key = s.encode();
      SurrenderBladeClip.Program p = this.cache.get(key);
      if (p == null) {
         p = new SurrenderBladeClip.Program(s);
         p.mirror = s.workingLeft();
         this.compose(p, s);
         p.convert();

         for (SurrenderBladeTrack track : p.tracks.values()) {
            track.prepare();
         }

         Collections.sort(p.events);
         this.cache.put(key, p);
      }

      return p;
   }

   @Override
   public int duration(SurrenderSetup setup) {
      return this.total(this.program(setup), setup);
   }

   int total(SurrenderBladeClip.Program p, SurrenderSetup setup) {
      int total = p.total;
      if (total < 0) {
         total = p.duration;
         if (p.fall >= 0.0) {
            SurrenderRagdoll.Track track = this.fallTrack(p, setup);
            int rest = Math.max(track.impact() + 12, Math.min(track.settled(), track.impact() + 20));
            total = Math.max(total, (int)Math.ceil(p.fall) + Math.min(track.length(), rest));
         }

         p.total = total;
      }

      return total;
   }

   @Override
   public int noReturn(SurrenderSetup setup) {
      return this.program(setup).noReturn;
   }

   @Override
   public double fallStart(SurrenderSetup setup) {
      SurrenderBladeClip.Program p = this.program(setup);
      return p.fall >= 0.0 ? p.fall : Double.POSITIVE_INFINITY;
   }

   SurrenderRagdoll.Track fallTrack(SurrenderBladeClip.Program p, SurrenderSetup setup) {
      double f = p.fall;
      SurrenderSetup ground = setup.ground().flat()
         ? setup.toBuilder().ground(SurrenderGround.virtual(9.0, 0.0, setup.clearLeft(), setup.clearRight(), setup.clearBack(), setup.headroom())).build()
         : setup;
      return SurrenderRagdoll.track(
         this.id + "@" + Math.round(f * 100.0),
         this.pose(Math.max(0.0, f - 1.0), setup),
         this.pose(f, setup),
         ground,
         p.fallPush,
         SurrenderRagdoll.Mode.DEAD,
         true
      );
   }

   int anchor(SurrenderBladeClip.Program p) {
      if (p.fallAnchor != Integer.MIN_VALUE) {
         return p.fallAnchor;
      } else if (p.value(SurrenderBladeClip.C.I_SETTLE, p.fall) <= 0.5) {
         return -2;
      } else {
         return switch (p.settleSpace) {
            case HEAD -> 0;
            case TORSO -> 4;
            case MODEL -> -1;
         };
      }
   }

   SurrenderPose fallen(SurrenderBladeClip.Program p, double tick, SurrenderSetup setup) {
      SurrenderRagdoll.Track track = this.fallTrack(p, setup);
      SurrenderPose start = this.pose(p.fall, setup);
      SurrenderPose body = track.sample(tick - p.fall);
      SurrenderPose.Grip left = body.left();
      SurrenderPose.Grip right = body.right();
      int anchor = this.anchor(p);
      if (anchor > -2) {
         if (p.mirror) {
            left = SurrenderRagdoll.stuck(start, body, true, anchor);
         } else {
            right = SurrenderRagdoll.stuck(start, body, false, anchor);
         }
      }

      SurrenderPose.Camera camera = this.pose(Math.min(tick, (double)p.duration), setup).camera();
      return new SurrenderPose(body.joints(), body.root(), left, right, camera);
   }

   @Override
   public List<SurrenderEvent> events(SurrenderSetup setup) {
      SurrenderBladeClip.Program p = this.program(setup);
      List<SurrenderEvent> out = new ArrayList<>(p.events.size());
      List<SurrenderEvent> source = new ArrayList<>();
      int impact = -1;

      for (SurrenderEvent e : p.events) {
         boolean scripted = (e.type() == SurrenderEvent.Type.FALL || e.type() == SurrenderEvent.Type.CONTACT && "ground".equals(e.key()))
            && p.fall >= 0.0
            && e.tick() > p.fall;
         if (!scripted) {
            source.add(e);
         }
      }

      if (p.fall >= 0.0) {
         int total = this.total(p, setup);
         impact = Math.min(total, (int)Math.round(p.fall) + this.fallTrack(p, setup).impact());
         source.add(new SurrenderEvent(impact, SurrenderEvent.Type.FALL, 4, 0.7, 0, "body"));
         source.add(new SurrenderEvent(impact, SurrenderEvent.Type.CONTACT, 4, 0.56, 0, "ground"));

         for (int i = 0; i < source.size(); i++) {
            SurrenderEvent ex = source.get(i);
            if (ex.type() == SurrenderEvent.Type.DEATH && ex.tick() < total - 16) {
               source.set(i, new SurrenderEvent(total - 16, ex.type(), ex.part(), ex.strength(), ex.hand(), ex.key()));
            }
         }

         Collections.sort(source);
      }

      for (SurrenderEvent ex : source) {
         if (p.mirror && (ex.hand() != 0 || ex.part() >= 0)) {
            int hand = ex.hand() == 1 ? 2 : (ex.hand() == 2 ? 1 : ex.hand());

            int part = switch (ex.part()) {
               case 1 -> 5;
               case 2 -> 6;
               case 3 -> 7;
               default -> ex.part();
               case 5 -> 1;
               case 6 -> 2;
               case 7 -> 3;
            };
            out.add(new SurrenderEvent(ex.tick(), ex.type(), part, ex.strength(), hand, ex.key()));
         } else {
            out.add(ex);
         }
      }

      return out;
   }

   public SurrenderBladeRig.Result evaluate(double tick, SurrenderSetup setup) {
      SurrenderBladeClip.Program p = this.program(setup);
      return evaluate(p, Math.max(0.0, Math.min((double)p.duration, Double.isFinite(tick) ? tick : 0.0)));
   }

   public static SurrenderBladeRig.Result evaluate(SurrenderBladeClip.Program p, double t) {
      SurrenderBladeRig.Pose pose = new SurrenderBladeRig.Pose();
      pose.slim = p.setup.slim();
      double pitch = p.value(SurrenderBladeClip.C.PITCH, t);
      double yaw = p.value(SurrenderBladeClip.C.YAW, t);
      double roll = p.value(SurrenderBladeClip.C.ROLL, t);
      SurrenderBladeRig.Q r = SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.Y, yaw)
         .mul(SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.Z, -roll))
         .mul(SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.X, pitch));
      SurrenderBladeRig.V pivot = new SurrenderBladeRig.V(0.0, p.value(SurrenderBladeClip.C.PIVOT_Y, t), p.value(SurrenderBladeClip.C.PIVOT_Z, t));
      SurrenderBladeRig.V origin = pivot.sub(r.apply(pivot))
         .add(new SurrenderBladeRig.V(p.value(SurrenderBladeClip.C.X, t), p.value(SurrenderBladeClip.C.Y, t), p.value(SurrenderBladeClip.C.Z, t)));
      pose.root = new SurrenderPose.Root(origin.x(), origin.y(), origin.z(), pitch, yaw, roll, false);
      pose.ground = p.value(SurrenderBladeClip.C.GROUND, t);
      double kl = p.value(SurrenderBladeClip.C.KNEEL_L, t);
      double kr = p.value(SurrenderBladeClip.C.KNEEL_R, t);
      double seat = SurrenderBladeRig.clamp(p.value(SurrenderBladeClip.C.SEAT, t), 0.0, 1.0);
      double al = kneelAngle(kl);
      double ar = kneelAngle(kr);
      double support = Math.min(contact(al), contact(ar));
      double drop = (support - 12.0) * (1.0 - seat);
      pose.hip = drop + p.value(SurrenderBladeClip.C.HIP, t);
      pose.hipShift = new SurrenderBladeRig.V(p.value(SurrenderBladeClip.C.HIP_X, t), 0.0, p.value(SurrenderBladeClip.C.HIP_Z, t));
      pose.pelvis = SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.X, p.value(SurrenderBladeClip.C.PELVIS, t))
         .mul(SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.Z, p.value(SurrenderBladeClip.C.PELVIS_ROLL, t)));
      pose.bend = SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.Y, -p.value(SurrenderBladeClip.C.TWIST, t))
         .mul(SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.Z, p.value(SurrenderBladeClip.C.SIDE, t)))
         .mul(SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.X, p.value(SurrenderBladeClip.C.BEND, t)));
      double breathPhase = p.value(SurrenderBladeClip.C.BREATH_PHASE, t) * 2.0 * Math.PI;
      double breath = p.value(SurrenderBladeClip.C.BREATH, t) * (0.5 - 0.5 * Math.cos(breathPhase));
      pose.breath = breath;
      pose.head = head(p, t);
      pose.headOffset = new SurrenderBladeRig.V(0.0, 0.0, p.value(SurrenderBladeClip.C.HEAD_Z, t));
      pose.leftLeg = SurrenderBladeRig.Q.zyx(
         al * (1.0 - seat) - 1.4137 * seat + p.value(SurrenderBladeClip.C.LEG_L_RX, t),
         -0.3142 * seat + p.value(SurrenderBladeClip.C.LEG_L_RY, t),
         p.value(SurrenderBladeClip.C.LEG_L_RZ, t)
      );
      pose.rightLeg = SurrenderBladeRig.Q.zyx(
         ar * (1.0 - seat) - 1.4137 * seat + p.value(SurrenderBladeClip.C.LEG_R_RX, t),
         0.3142 * seat + p.value(SurrenderBladeClip.C.LEG_R_RY, t),
         p.value(SurrenderBladeClip.C.LEG_R_RZ, t)
      );
      arm(pose.right, p, t, false);
      arm(pose.left, p, t, true);
      pose.tremorPhase = t;
      SurrenderBladeRig.Item item = pose.item;
      item.shape = p.shape;
      item.visible = p.value(SurrenderBladeClip.C.I_VIS, t) > 0.5;
      double custom = p.value(SurrenderBladeClip.C.I_CUSTOM, t);
      item.hold = custom > 1.0E-4 ? p.value(SurrenderBladeClip.C.I_HOLD, t) : Double.NaN;
      item.space = p.itemSpace;
      item.carry = p.rotation(0, t);
      item.driven = p.value(SurrenderBladeClip.C.I_DRIVE, t);
      item.tipSpace = p.tipSpace;
      item.tip = new SurrenderBladeRig.V(p.value(SurrenderBladeClip.C.I_TX, t), p.value(SurrenderBladeClip.C.I_TY, t), p.value(SurrenderBladeClip.C.I_TZ, t));
      item.tipRotation = p.rotation(1, t);
      item.settle = p.value(SurrenderBladeClip.C.I_SETTLE, t);
      item.settleSpace = p.settleSpace;
      item.settleTip = new SurrenderBladeRig.V(
         p.value(SurrenderBladeClip.C.I_SX, t), p.value(SurrenderBladeClip.C.I_SY, t), p.value(SurrenderBladeClip.C.I_SZ, t)
      );
      item.settleRotation = p.rotation(2, t);
      item.reverse = p.reverse;
      item.customWeight = custom;
      return SurrenderBladeRig.build(pose, p.mirror);
   }

   private static void arm(SurrenderBladeRig.Arm arm, SurrenderBladeClip.Program p, double t, boolean left) {
      SurrenderBladeClip.C rx = left ? SurrenderBladeClip.C.L_RX : SurrenderBladeClip.C.R_RX;
      SurrenderBladeClip.C ry = left ? SurrenderBladeClip.C.L_RY : SurrenderBladeClip.C.R_RY;
      SurrenderBladeClip.C rz = left ? SurrenderBladeClip.C.L_RZ : SurrenderBladeClip.C.R_RZ;
      SurrenderBladeClip.C ik = left ? SurrenderBladeClip.C.L_IK : SurrenderBladeClip.C.R_IK;
      SurrenderBladeClip.C x = left ? SurrenderBladeClip.C.L_X : SurrenderBladeClip.C.R_X;
      SurrenderBladeClip.C y = left ? SurrenderBladeClip.C.L_Y : SurrenderBladeClip.C.R_Y;
      SurrenderBladeClip.C z = left ? SurrenderBladeClip.C.L_Z : SurrenderBladeClip.C.R_Z;
      SurrenderBladeClip.C ground = left ? SurrenderBladeClip.C.L_GROUND : SurrenderBladeClip.C.R_GROUND;
      SurrenderBladeClip.C gx = left ? SurrenderBladeClip.C.L_GX : SurrenderBladeClip.C.R_GX;
      SurrenderBladeClip.C gy = left ? SurrenderBladeClip.C.L_GY : SurrenderBladeClip.C.R_GY;
      SurrenderBladeClip.C gz = left ? SurrenderBladeClip.C.L_GZ : SurrenderBladeClip.C.R_GZ;
      SurrenderBladeClip.C onItem = left ? SurrenderBladeClip.C.L_ITEM : SurrenderBladeClip.C.R_ITEM;
      SurrenderBladeClip.C tremor = left ? SurrenderBladeClip.C.L_TREMOR : SurrenderBladeClip.C.R_TREMOR;
      SurrenderBladeClip.C fx = left ? SurrenderBladeClip.C.L_FX : SurrenderBladeClip.C.R_FX;
      SurrenderBladeClip.C fy = left ? SurrenderBladeClip.C.L_FY : SurrenderBladeClip.C.R_FY;
      SurrenderBladeClip.C fz = left ? SurrenderBladeClip.C.L_FZ : SurrenderBladeClip.C.R_FZ;
      arm.free = SurrenderBladeRig.Q.zyx(p.value(rx, t), p.value(ry, t), p.value(rz, t));
      arm.ik = p.value(ik, t);
      arm.target = new SurrenderBladeRig.V(p.value(x, t), p.value(y, t), p.value(z, t));
      arm.space = left ? p.leftSpace : p.rightSpace;
      arm.groundWeight = p.value(ground, t);
      arm.ground = new SurrenderBladeRig.V(p.value(gx, t), p.value(gy, t), p.value(gz, t));
      arm.onItem = p.value(onItem, t);
      arm.itemFraction = left ? p.value(SurrenderBladeClip.C.L_FRAC, t) : 0.0;
      arm.tremor = p.value(tremor, t);
      arm.front = new SurrenderBladeRig.V(p.value(fx, t), p.value(fy, t), p.value(fz, t));
   }

   static SurrenderBladeRig.Q head(SurrenderBladeClip.Program p, double t) {
      double breathPhase = p.value(SurrenderBladeClip.C.BREATH_PHASE, t) * 2.0 * Math.PI;
      double breath = p.value(SurrenderBladeClip.C.BREATH, t) * (0.5 - 0.5 * Math.cos(breathPhase));
      double[] gaze = SurrenderMicro.gaze(p.setup(), t);
      double shake = SurrenderMicro.tremor(p.setup(), t, Math.max(p.value(SurrenderBladeClip.C.R_TREMOR, t), p.value(SurrenderBladeClip.C.L_TREMOR, t)) * 2.0);
      return SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.Y, -p.value(SurrenderBladeClip.C.HEAD_YAW, t) - gaze[0])
         .mul(SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.Z, p.value(SurrenderBladeClip.C.HEAD_ROLL, t) + shake))
         .mul(
            SurrenderBladeRig.Q.axis(
               SurrenderBladeRig.V.X, p.value(SurrenderBladeClip.C.HEAD_PITCH, t) - breath * 0.03 + gaze[1] + SurrenderMicro.swallow(p.setup(), t)
            )
         );
   }

   public static double kneelAngle(double kneel) {
      return SurrenderBladeRig.clamp(kneel, 0.0, 1.2) * 1.45;
   }

   public static double contact(double angle) {
      return 24.0 - (12.0 * Math.cos(angle) + 2.0 * Math.abs(Math.sin(angle)));
   }

   static boolean lying(SurrenderSetup setup) {
      return setup.posture() == SurrenderSetup.Posture.PRONE || setup.posture() == SurrenderSetup.Posture.SUPINE;
   }

   @Override
   public SurrenderPose rest(SurrenderSetup setup) {
      if (!lying(setup)) {
         return this.pose(0.0, setup);
      } else {
         SurrenderPose base = SurrenderClip.super.rest(setup);
         return !base.root().ground() ? base : base.withRoot(base.root().moved(0.0, SurrenderRig.groundShift(base, setup.slim()), 0.0).grounded(false));
      }
   }

   @Override
   public SurrenderPose sample(double tick, SurrenderSetup setup) {
      SurrenderBladeClip.Program program = this.program(setup);
      if (program.fall >= 0.0 && tick > program.fall) {
         return this.fallen(program, Math.min(tick, (double)this.total(program, setup)), setup);
      } else {
         SurrenderPose pose = this.pose(tick, setup);
         if (tick < 5.0 && lying(setup)) {
            double w = SurrenderBladeRig.smooth(Math.max(0.0, tick) / 5.0);
            return SurrenderPose.blend(this.rest(setup), pose, w).withGrips(pose.left(), pose.right()).withCamera(pose.camera());
         } else {
            return pose;
         }
      }
   }

   SurrenderPose pose(double tick, SurrenderSetup setup) {
      SurrenderBladeClip.Program p = this.program(setup);
      double t = Math.max(0.0, Math.min((double)p.duration, Double.isFinite(tick) ? tick : 0.0));
      SurrenderBladeRig.Result r = this.evaluate(t, setup);
      SurrenderPose.Grip main = grip(r.main());
      SurrenderPose.Grip other = SurrenderPose.Grip.NATIVE;
      boolean left = p.mirror;
      SurrenderPose.Camera camera = new SurrenderPose.Camera(
         p.value(SurrenderBladeClip.C.CAM_D, t),
         (left ? -1 : 1) * p.value(SurrenderBladeClip.C.CAM_YAW, t),
         p.value(SurrenderBladeClip.C.CAM_PITCH, t),
         (left ? -1 : 1) * p.value(SurrenderBladeClip.C.CAM_X, t),
         p.value(SurrenderBladeClip.C.CAM_Y, t),
         p.value(SurrenderBladeClip.C.CAM_Z, t)
      );
      return new SurrenderPose(r.joints(), r.root(), left ? main : other, left ? other : main, camera);
   }

   static double[] arc(SurrenderBladeClip.Program p) {
      if (p.arc != null) {
         return p.arc;
      } else {
         double[] arc = new double[p.duration + 2];
         BodyRig.Joint[] last = evaluate(p, 0.0).joints();

         for (int t = 1; t < arc.length; t++) {
            BodyRig.Joint[] now = evaluate(p, Math.min(t, p.duration)).joints();
            double turn = 0.0;

            for (int i = 0; i < 6; i++) {
               double a = SurrenderBladeRig.Q.zyx(last[i].rx(), last[i].ry(), last[i].rz())
                  .angle(SurrenderBladeRig.Q.zyx(now[i].rx(), now[i].ry(), now[i].rz()));
               double m = Math.sqrt(Math.pow(last[i].x() - now[i].x(), 2.0) + Math.pow(last[i].y() - now[i].y(), 2.0) + Math.pow(last[i].z() - now[i].z(), 2.0))
                  / 6.0;
               turn = Math.max(turn, a + m);
            }

            arc[t] = arc[t - 1] + 0.02 + turn;
            last = now;
         }

         p.arc = arc;
         return arc;
      }
   }

   static double arcAt(double[] arc, double t) {
      double c = SurrenderBladeRig.clamp(t, 0.0, arc.length - 1);
      int i = (int)Math.floor(c);
      return i >= arc.length - 1 ? arc[arc.length - 1] : arc[i] + (arc[i + 1] - arc[i]) * (c - i);
   }

   static double timeAt(double[] arc, double value) {
      if (value <= 0.0) {
         return 0.0;
      } else {
         int lo = 0;
         int hi = arc.length - 1;
         if (value >= arc[hi]) {
            return hi;
         } else {
            while (hi - lo > 1) {
               int mid = lo + hi >>> 1;
               if (arc[mid] <= value) {
                  lo = mid;
               } else {
                  hi = mid;
               }
            }

            double span = arc[hi] - arc[lo];
            return lo + (span <= 1.0E-12 ? 0.0 : (value - arc[lo]) / span);
         }
      }
   }

   static double rewindTicks(double[] arc, double from) {
      double start = Math.max(0.0, from) + 1.5;
      return Math.max(10.0, Math.min(64.0, 6.0 + arcAt(arc, start) / 0.2));
   }

   public static double rewind(double[] arc, double from, double elapsed) {
      double f = Math.max(0.0, from);
      double e = Math.max(0.0, elapsed);
      if (e <= 3.0) {
         return f + e - e * e / 6.0;
      } else {
         double start = f + 1.5;
         double span = rewindTicks(arc, f);
         double u = Math.min(1.0, (e - 3.0) / span);
         return timeAt(arc, arcAt(arc, start) * (1.0 - SurrenderBladeRig.smooth(u)));
      }
   }

   @Override
   public SurrenderPose collapse(double from, double elapsed, SurrenderSetup setup, boolean faceDown) {
      if (!lying(setup)) {
         SurrenderPose pose = SurrenderCollapse.fall(this, from, elapsed, setup, faceDown);
         double w = SurrenderCollapse.settling(this.collapseTicks(from, setup), elapsed);
         if (!(w <= 0.0) && !(w >= 1.0)) {
            SurrenderBladeClip.Program p = this.program(setup);
            boolean left = p.mirror;
            SurrenderPose.Grip held = this.sample(Math.max(0.0, from), setup).grip(left);
            SurrenderPose.Grip end = SurrenderCollapse.lying(setup, false).grip(left);
            SurrenderPose.Grip g = p.shape.slide(held, end, w, left);
            return left ? pose.withGrips(g, pose.right()) : pose.withGrips(pose.left(), g);
         } else {
            return pose;
         }
      } else {
         SurrenderPose end = this.lyingEnd(from, setup);
         return SurrenderCollapse.drop(this.carried(from, elapsed, setup, end), end, elapsed, this.collapseTicks(from, setup), setup.seed());
      }
   }

   @Override
   public SurrenderPose death(double from, double elapsed, SurrenderSetup setup) {
      if (!lying(setup)) {
         return SurrenderCollapse.dead(this, from, elapsed, setup);
      } else {
         SurrenderPose end = this.lyingEnd(from, setup);
         return SurrenderCollapse.drop(this.carried(from, elapsed, setup, end), end, elapsed, this.deathTicks(from, setup), setup.seed());
      }
   }

   SurrenderPose carried(double from, double elapsed, SurrenderSetup setup, SurrenderPose end) {
      SurrenderPose now = this.sample(from, setup);

      for (int i = 0; i < 6; i++) {
         BodyRig.Joint a = now.joint(i);
         BodyRig.Joint b = end.joint(i);
         if (SurrenderBladeRig.Q.zyx(a.rx(), a.ry(), a.rz()).angle(SurrenderBladeRig.Q.zyx(b.rx(), b.ry(), b.rz())) > 2.4) {
            return now;
         }
      }

      return this.sample(Math.max(from, Math.min(this.carryLimit(from, setup), from + SurrenderCollapse.carry(elapsed))), setup);
   }

   SurrenderPose lyingEnd(double from, SurrenderSetup setup) {
      SurrenderPose.Root r = this.pose(Math.max(0.0, from), setup).root();
      double half = Math.PI / 2;
      SurrenderPose.Root flat = new SurrenderPose.Root(
         r.x(), 0.0, r.z(), Math.rint(r.pitch() / half) * half, r.yaw(), Math.rint(r.roll() / Math.PI) * Math.PI, true
      );
      SurrenderBladeRig.Q q = SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.Y, flat.yaw())
         .mul(SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.Z, -flat.roll()))
         .mul(SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.X, flat.pitch()));
      boolean down = q.apply(new SurrenderBladeRig.V(0.0, 0.0, 1.0)).y() < 0.0;
      return SurrenderCollapse.lying(setup, down).withRoot(flat);
   }

   @Override
   public int recoverTicks(double from, SurrenderSetup setup) {
      SurrenderBladeClip.Program p = this.program(setup);
      return (int)Math.ceil(3.0 + rewindTicks(arc(p), Math.min(from, (double)p.noReturn)));
   }

   @Override
   public SurrenderPose recover(double from, double elapsed, SurrenderSetup setup) {
      SurrenderBladeClip.Program p = this.program(setup);
      double start = Math.min(Math.max(0.0, from), (double)p.noReturn);
      return this.sample(Math.max(0.0, Math.min((double)p.noReturn, rewind(arc(p), start, elapsed))), setup);
   }

   public static SurrenderPose.Grip grip(SurrenderBladeRig.Grip g) {
      if (!g.visible()) {
         return SurrenderPose.Grip.HIDDEN;
      } else {
         double[] e = g.euler();
         return new SurrenderPose.Grip(true, g.offset().x(), g.offset().y(), g.offset().z(), e[0], e[1], e[2]);
      }
   }

   public static enum C {
      X(0.0),
      Y(0.0),
      Z(0.0),
      PITCH(0.0),
      YAW(0.0),
      ROLL(0.0),
      PIVOT_Y(0.0),
      PIVOT_Z(0.0),
      GROUND(0.0),
      HIP(0.0),
      HIP_X(0.0),
      HIP_Z(0.0),
      PELVIS(0.0),
      PELVIS_ROLL(0.0),
      BEND(0.0),
      SIDE(0.0),
      TWIST(0.0),
      BREATH(0.0),
      BREATH_PHASE(0.0),
      HEAD_PITCH(0.0),
      HEAD_YAW(0.0),
      HEAD_ROLL(0.0),
      HEAD_Z(0.0),
      KNEEL_L(0.0),
      KNEEL_R(0.0),
      SEAT(0.0),
      LEG_L_RX(0.0),
      LEG_L_RY(0.0),
      LEG_L_RZ(0.0),
      LEG_R_RX(0.0),
      LEG_R_RY(0.0),
      LEG_R_RZ(0.0),
      R_RX(0.0),
      R_RY(0.0),
      R_RZ(0.035),
      R_IK(0.0),
      R_X(-4.0),
      R_Y(9.0),
      R_Z(-6.0),
      R_GROUND(0.0),
      R_GX(-6.0),
      R_GY(24.0),
      R_GZ(-6.0),
      R_ITEM(0.0),
      R_TREMOR(0.0),
      R_FX(0.0),
      R_FY(0.0),
      R_FZ(-1.0),
      L_RX(0.0),
      L_RY(0.0),
      L_RZ(-0.035),
      L_IK(0.0),
      L_X(4.0),
      L_Y(9.0),
      L_Z(-6.0),
      L_GROUND(0.0),
      L_GX(6.0),
      L_GY(24.0),
      L_GZ(-6.0),
      L_ITEM(0.0),
      L_FRAC(0.5),
      L_TREMOR(0.0),
      L_FX(0.0),
      L_FY(0.0),
      L_FZ(-1.0),
      I_VIS(0.0),
      I_CUSTOM(0.0),
      I_HOLD(0.15),
      I_YAW(0.0),
      I_PITCH(0.0),
      I_ROLL(0.0),
      I_DRIVE(0.0),
      I_TX(0.0),
      I_TY(8.0),
      I_TZ(-2.0),
      I_TYAW(Math.PI),
      I_TPITCH(0.0),
      I_TROLL(0.0),
      I_SETTLE(0.0),
      I_SX(0.0),
      I_SY(24.0),
      I_SZ(-8.0),
      I_SYAW(0.0),
      I_SPITCH(0.0),
      I_SROLL(0.0),
      I_QW(1.0),
      I_QX(0.0),
      I_QY(0.0),
      I_QZ(0.0),
      I_TQW(1.0),
      I_TQX(0.0),
      I_TQY(0.0),
      I_TQZ(0.0),
      I_SQW(1.0),
      I_SQX(0.0),
      I_SQY(0.0),
      I_SQZ(0.0),
      CAM_D(3.2),
      CAM_YAW(1.9477874452256718),
      CAM_PITCH(0.28),
      CAM_X(0.0),
      CAM_Y(1.25),
      CAM_Z(0.2);

      public final double initial;

      private C(double initial) {
         this.initial = initial;
      }
   }

   public static final class Program {
      final EnumMap<SurrenderBladeClip.C, SurrenderBladeTrack> tracks = new EnumMap<>(SurrenderBladeClip.C.class);
      final List<SurrenderEvent> events = new ArrayList<>();
      public SurrenderBladeShape shape = SurrenderBladeShape.SWORD;
      public SurrenderBladeRig.Space itemSpace = SurrenderBladeRig.Space.TORSO;
      public SurrenderBladeRig.Space tipSpace = SurrenderBladeRig.Space.TORSO;
      public SurrenderBladeRig.Space settleSpace = SurrenderBladeRig.Space.MODEL;
      public SurrenderBladeRig.Space rightSpace = SurrenderBladeRig.Space.TORSO;
      public SurrenderBladeRig.Space leftSpace = SurrenderBladeRig.Space.TORSO;
      public boolean reverse;
      public boolean mirror;
      public SurrenderBladeRig.V hinge;
      double[] arc;
      public int duration = 100;
      public int noReturn = 60;
      public double fall = -1.0;
      public SurrenderRagdoll.Push fallPush = SurrenderRagdoll.Push.NONE;
      public int fallAnchor = Integer.MIN_VALUE;
      volatile int total = -1;
      public double t;
      public double phase;
      final SurrenderSetup setup;
      static final SurrenderBladeClip.C[][] GROUPS = new SurrenderBladeClip.C[][]{
         {
               SurrenderBladeClip.C.I_YAW,
               SurrenderBladeClip.C.I_PITCH,
               SurrenderBladeClip.C.I_ROLL,
               SurrenderBladeClip.C.I_QW,
               SurrenderBladeClip.C.I_QX,
               SurrenderBladeClip.C.I_QY,
               SurrenderBladeClip.C.I_QZ
         },
         {
               SurrenderBladeClip.C.I_TYAW,
               SurrenderBladeClip.C.I_TPITCH,
               SurrenderBladeClip.C.I_TROLL,
               SurrenderBladeClip.C.I_TQW,
               SurrenderBladeClip.C.I_TQX,
               SurrenderBladeClip.C.I_TQY,
               SurrenderBladeClip.C.I_TQZ
         },
         {
               SurrenderBladeClip.C.I_SYAW,
               SurrenderBladeClip.C.I_SPITCH,
               SurrenderBladeClip.C.I_SROLL,
               SurrenderBladeClip.C.I_SQW,
               SurrenderBladeClip.C.I_SQX,
               SurrenderBladeClip.C.I_SQY,
               SurrenderBladeClip.C.I_SQZ
         }
      };

      Program(SurrenderSetup setup) {
         this.setup = setup;
      }

      public SurrenderSetup setup() {
         return this.setup;
      }

      public SurrenderBladeTrack track(SurrenderBladeClip.C c) {
         return this.tracks.computeIfAbsent(c, k -> new SurrenderBladeTrack().key(0.0, k.initial, 1));
      }

      public double value(SurrenderBladeClip.C c, double time) {
         SurrenderBladeTrack track = this.tracks.get(c);
         return track != null && track.size() != 0 ? track.at(time) : c.initial;
      }

      public double current(SurrenderBladeClip.C c) {
         SurrenderBladeTrack track = this.tracks.get(c);
         return track != null && track.size() != 0 ? track.valueBefore(this.t) : c.initial;
      }

      public SurrenderBladeClip.Program at(double time) {
         this.t = time;
         return this;
      }

      public SurrenderBladeClip.Program after(double ticks) {
         this.t += ticks;
         return this;
      }

      public SurrenderBladeClip.Program phase() {
         this.phase = this.t;
         return this;
      }

      private SurrenderBladeTrack prepared(SurrenderBladeClip.C c) {
         SurrenderBladeTrack track = this.track(c);
         if (track.lastTime() < this.phase - 1.0E-9 && this.t > this.phase + 1.0E-9) {
            track.key(this.phase, track.last(), 1);
         }

         return track;
      }

      public SurrenderBladeClip.Program key(SurrenderBladeClip.C c, double value) {
         this.prepared(c).key(this.t, value, 0);
         return this;
      }

      public SurrenderBladeClip.Program flat(SurrenderBladeClip.C c, double value) {
         this.prepared(c).key(this.t, value, 1);
         return this;
      }

      public SurrenderBladeClip.Program hit(SurrenderBladeClip.C c, double value) {
         this.prepared(c).key(this.t, value, 2);
         return this;
      }

      public SurrenderBladeClip.Program step(SurrenderBladeClip.C c, double value) {
         this.prepared(c).key(this.t, value, 3);
         return this;
      }

      public SurrenderBladeClip.Program hold(SurrenderBladeClip.C... channels) {
         for (SurrenderBladeClip.C c : channels) {
            this.track(c).key(this.t, this.current(c), 1);
         }

         return this;
      }

      public SurrenderBladeClip.Program keys(double... pairs) {
         throw new UnsupportedOperationException();
      }

      public SurrenderBladeClip.Program set(Object... pairs) {
         for (int i = 0; i + 1 < pairs.length; i += 2) {
            this.key((SurrenderBladeClip.C)pairs[i], ((Number)pairs[i + 1]).doubleValue());
         }

         return this;
      }

      public SurrenderBladeClip.Program flats(Object... pairs) {
         for (int i = 0; i + 1 < pairs.length; i += 2) {
            this.flat((SurrenderBladeClip.C)pairs[i], ((Number)pairs[i + 1]).doubleValue());
         }

         return this;
      }

      public SurrenderBladeClip.Program event(SurrenderEvent.Type type, int part, double strength, String key) {
         int tick = (int)Math.ceil(this.t - 1.0E-6);
         this.events.add(new SurrenderEvent(tick, type, part, strength, 0, key));
         boolean felt = type == SurrenderEvent.Type.FALL || type == SurrenderEvent.Type.WOUND && strength >= 0.5;

         for (SurrenderEvent e : this.events) {
            if (e.tick() == tick && (e.type() == SurrenderEvent.Type.CONTACT || e.type() == SurrenderEvent.Type.IMPACT)) {
               felt = false;
            }
         }

         if (felt) {
            this.events
               .add(
                  new SurrenderEvent(
                     tick,
                     SurrenderEvent.Type.CONTACT,
                     part,
                     type == SurrenderEvent.Type.FALL ? strength * 0.8 : 0.45,
                     0,
                     type == SurrenderEvent.Type.FALL ? "ground" : "flesh"
                  )
               );
         }

         return this;
      }

      public SurrenderBladeClip.Program item(int hand, String key) {
         this.events.add(SurrenderEvent.item((int)Math.round(this.t), hand, key));
         return this;
      }

      public SurrenderBladeClip.Program noReturn() {
         this.noReturn = (int)Math.round(this.t);
         this.events.add(SurrenderEvent.of(this.noReturn, SurrenderEvent.Type.NO_RETURN));
         return this;
      }

      public SurrenderBladeClip.Program end() {
         this.duration = (int)Math.ceil(this.t);
         if (this.fall >= 0.0) {
            this.duration = Math.max(this.duration, (int)Math.ceil(this.fall) + 22);
         }

         return this;
      }

      public SurrenderBladeClip.Program fall(SurrenderRagdoll.Push push) {
         this.fall = this.t;
         this.fallPush = push == null ? SurrenderRagdoll.Push.NONE : push;
         return this;
      }

      public SurrenderBladeClip.Program fall(SurrenderRagdoll.Push push, int anchor) {
         this.fall(push);
         this.fallAnchor = anchor;
         return this;
      }

      public double random(int salt, double min, double max) {
         return this.setup.random(salt, min, max);
      }

      public SurrenderBladeRig.V tipFor(SurrenderBladeRig.V hand, double yaw, double pitch, double roll, double fraction) {
         SurrenderBladeRig.Q r = this.shape.orientation(SurrenderBladeRig.V.direction(yaw, pitch), roll, SurrenderBladeRig.Q.I, this.hinge);
         return hand.add(r.apply(this.shape.business().sub(this.shape.point(fraction))));
      }

      public SurrenderBladeClip.Program blade(SurrenderBladeRig.V hand, double yaw, double pitch, double roll, double fraction) {
         SurrenderBladeRig.V tip = this.tipFor(hand, yaw, pitch, roll, fraction);
         return this.set(
            SurrenderBladeClip.C.I_TX,
            tip.x(),
            SurrenderBladeClip.C.I_TY,
            tip.y(),
            SurrenderBladeClip.C.I_TZ,
            tip.z(),
            SurrenderBladeClip.C.I_TYAW,
            yaw,
            SurrenderBladeClip.C.I_TPITCH,
            pitch,
            SurrenderBladeClip.C.I_TROLL,
            roll
         );
      }

      public SurrenderBladeClip.Program bladeFlat(SurrenderBladeRig.V hand, double yaw, double pitch, double roll, double fraction) {
         SurrenderBladeRig.V tip = this.tipFor(hand, yaw, pitch, roll, fraction);
         return this.flats(
            SurrenderBladeClip.C.I_TX,
            tip.x(),
            SurrenderBladeClip.C.I_TY,
            tip.y(),
            SurrenderBladeClip.C.I_TZ,
            tip.z(),
            SurrenderBladeClip.C.I_TYAW,
            yaw,
            SurrenderBladeClip.C.I_TPITCH,
            pitch,
            SurrenderBladeClip.C.I_TROLL,
            roll
         );
      }

      public SurrenderBladeRig.V handFor(SurrenderBladeRig.V business, double yaw, double pitch, double roll, double fraction) {
         SurrenderBladeRig.Q r = this.shape.orientation(SurrenderBladeRig.V.direction(yaw, pitch), roll, SurrenderBladeRig.Q.I, this.hinge);
         return business.sub(r.apply(this.shape.business().sub(this.shape.point(fraction))));
      }

      public SurrenderBladeRig.Q headRotation(double time) {
         return SurrenderBladeClip.head(this, time);
      }

      public SurrenderBladeRig.V toHead(SurrenderBladeRig.V torsoPoint, double time) {
         return this.headRotation(time).conj().apply(torsoPoint);
      }

      public SurrenderBladeRig.V fromHead(SurrenderBladeRig.V headPoint, double time) {
         return this.headRotation(time).apply(headPoint);
      }

      public SurrenderBladeClip.Program settleFromTorso(double yaw, double pitch, double roll, double time) {
         SurrenderBladeRig.Q h = this.headRotation(time);
         SurrenderBladeRig.V tip = new SurrenderBladeRig.V(
            this.value(SurrenderBladeClip.C.I_TX, time), this.value(SurrenderBladeClip.C.I_TY, time), this.value(SurrenderBladeClip.C.I_TZ, time)
         );
         SurrenderBladeRig.Q r = this.shape.orientation(SurrenderBladeRig.V.direction(yaw, pitch), roll, SurrenderBladeRig.Q.I, this.hinge);
         SurrenderBladeRig.Q local = h.conj().mul(r);
         SurrenderBladeRig.V axis = local.apply(this.shape.axis());
         SurrenderBladeRig.V edge = local.apply(this.shape.edge());
         double ly = Math.atan2(axis.x(), -axis.z());
         double lp = Math.asin(SurrenderBladeRig.clamp(axis.y(), -1.0, 1.0));
         SurrenderBladeRig.Q base = h.conj().mul(this.shape.orientation(h.apply(SurrenderBladeRig.V.direction(ly, lp)), 0.0, h, this.hinge));
         SurrenderBladeRig.V e0 = base.apply(this.shape.edge());
         double lr = Math.atan2(e0.cross(edge).dot(axis), e0.dot(edge));
         SurrenderBladeRig.V at = h.conj().apply(tip);
         return this.flats(
            SurrenderBladeClip.C.I_SX,
            at.x(),
            SurrenderBladeClip.C.I_SY,
            at.y(),
            SurrenderBladeClip.C.I_SZ,
            at.z(),
            SurrenderBladeClip.C.I_SYAW,
            ly,
            SurrenderBladeClip.C.I_SPITCH,
            lp,
            SurrenderBladeClip.C.I_SROLL,
            lr
         );
      }

      public SurrenderBladeRig.Result peek(double time) {
         this.convert();
         return SurrenderBladeClip.evaluate(this, time);
      }

      void convert() {
         for (SurrenderBladeClip.C[] group : GROUPS) {
            TreeMap<Double, Integer> keys = new TreeMap<>();

            for (int a = 0; a < 3; a++) {
               SurrenderBladeTrack track = this.tracks.get(group[a]);
               if (track != null) {
                  for (int i = 0; i < track.size(); i++) {
                     double time = track.time(i);
                     keys.put(time, merge(keys.getOrDefault(time, -1), track.mode(i)));
                  }
               }
            }

            if (keys.isEmpty()) {
               keys.put(0.0, 1);
            }

            SurrenderBladeTrack[] q = new SurrenderBladeTrack[4];

            for (int i = 0; i < 4; i++) {
               q[i] = new SurrenderBladeTrack();
               this.tracks.put(group[3 + i], q[i]);
            }

            SurrenderBladeRig.Q previous = null;

            for (Entry<Double, Integer> entry : keys.entrySet()) {
               double time = entry.getKey();
               SurrenderBladeRig.Q r = this.shape
                  .orientation(
                     SurrenderBladeRig.V.direction(this.value(group[0], time), this.value(group[1], time)),
                     this.value(group[2], time),
                     SurrenderBladeRig.Q.I,
                     this.hinge
                  );
               if (previous != null && previous.dot(r) < 0.0) {
                  r = new SurrenderBladeRig.Q(-r.w(), -r.x(), -r.y(), -r.z());
               }

               previous = r;
               double[] c = new double[]{r.w(), r.x(), r.y(), r.z()};

               for (int i = 0; i < 4; i++) {
                  q[i].key(time, c[i], entry.getValue());
               }
            }
         }
      }

      static int merge(int old, int mode) {
         if (old < 0) {
            return mode;
         } else if (old == 2 || mode == 2) {
            return 2;
         } else if (old != 3 && mode != 3) {
            return old == 1 && mode == 1 ? 1 : 0;
         } else {
            return 3;
         }
      }

      public SurrenderBladeRig.Q rotation(int group, double time) {
         SurrenderBladeClip.C[] g = GROUPS[group];
         return new SurrenderBladeRig.Q(this.value(g[3], time), this.value(g[4], time), this.value(g[5], time), this.value(g[6], time)).unit();
      }

      public double[] angles(SurrenderBladeRig.Q rotation, SurrenderBladeRig.Q space) {
         SurrenderBladeRig.Q local = space.conj().mul(rotation);
         SurrenderBladeRig.V axis = local.apply(this.shape.axis());
         SurrenderBladeRig.V edge = local.apply(this.shape.edge());
         double yaw = Math.atan2(axis.x(), -axis.z());
         double pitch = Math.asin(SurrenderBladeRig.clamp(axis.y(), -1.0, 1.0));
         SurrenderBladeRig.V e0 = this.shape
            .orientation(SurrenderBladeRig.V.direction(yaw, pitch), 0.0, SurrenderBladeRig.Q.I, this.hinge)
            .apply(this.shape.edge());
         return new double[]{yaw, pitch, Math.atan2(e0.cross(edge).dot(axis), e0.dot(edge))};
      }

      public double swing(double yaw, double from, double to, double rollX) {
         SurrenderBladeRig.Q rotation = this.shape.orientation(SurrenderBladeRig.V.direction(yaw, to), rollX, SurrenderBladeRig.Q.I, SurrenderBladeRig.V.X);
         SurrenderBladeRig.V axis = SurrenderBladeRig.V.direction(yaw, to).cross(SurrenderBladeRig.V.direction(yaw, from));
         this.hinge = axis.length() < 1.0E-6 ? SurrenderBladeRig.V.X : axis.unit();
         return this.angles(rotation, SurrenderBladeRig.Q.I)[2];
      }

      public double flatRoll(double wanted) {
         double from = this.current(SurrenderBladeClip.C.I_ROLL);
         double step = this.shape.display == SurrenderBladeShape.Display.GENERATED ? Math.PI : Math.PI * 2;
         return wanted + Math.rint((from - wanted) / step) * step;
      }

      public SurrenderBladeClip.Program carry(double yaw, double pitch, double roll, double hold) {
         double y = yaw + Math.rint((this.current(SurrenderBladeClip.C.I_YAW) - yaw) / (Math.PI * 2)) * 2.0 * Math.PI;
         return this.set(
            SurrenderBladeClip.C.I_HOLD,
            hold,
            SurrenderBladeClip.C.I_YAW,
            y,
            SurrenderBladeClip.C.I_PITCH,
            pitch,
            SurrenderBladeClip.C.I_ROLL,
            this.flatRoll(roll)
         );
      }

      public SurrenderBladeClip.Program matchVanilla() {
         boolean mirrored = this.mirror;
         this.mirror = false;
         SurrenderBladeRig.Result r = this.peek(this.t);
         this.mirror = mirrored;
         SurrenderBladeRig.X item = this.shape.vanilla(r.bones()[5], false, this.setup.slim());
         double[] a = this.angles(item.r(), r.bones()[4].r());
         SurrenderBladeRig.V anchor = r.bones()[5].apply(SurrenderBladeRig.anchor(false, this.setup.slim()));
         SurrenderBladeRig.V local = item.inverse().apply(anchor);
         double hold = SurrenderBladeRig.clamp(this.shape.along(local), 0.0, 1.0);
         double now = this.t;
         this.flats(
            SurrenderBladeClip.C.I_YAW,
            a[0],
            SurrenderBladeClip.C.I_PITCH,
            a[1],
            SurrenderBladeClip.C.I_ROLL,
            a[2],
            SurrenderBladeClip.C.I_HOLD,
            hold,
            SurrenderBladeClip.C.I_CUSTOM,
            0
         );
         this.track(SurrenderBladeClip.C.I_CUSTOM).key(now + 3.0, 1.0, 1);
         return this;
      }

      public SurrenderBladeClip.Program tip(SurrenderBladeRig.V tip, double yaw, double pitch, double roll) {
         return this.set(
            SurrenderBladeClip.C.I_TX,
            tip.x(),
            SurrenderBladeClip.C.I_TY,
            tip.y(),
            SurrenderBladeClip.C.I_TZ,
            tip.z(),
            SurrenderBladeClip.C.I_TYAW,
            yaw,
            SurrenderBladeClip.C.I_TPITCH,
            pitch,
            SurrenderBladeClip.C.I_TROLL,
            roll
         );
      }

      public SurrenderBladeClip.Program hand(boolean left, SurrenderBladeRig.V target) {
         return left
            ? this.set(SurrenderBladeClip.C.L_X, target.x(), SurrenderBladeClip.C.L_Y, target.y(), SurrenderBladeClip.C.L_Z, target.z())
            : this.set(SurrenderBladeClip.C.R_X, target.x(), SurrenderBladeClip.C.R_Y, target.y(), SurrenderBladeClip.C.R_Z, target.z());
      }

      public SurrenderBladeClip.Program ground(boolean left, SurrenderBladeRig.V target) {
         return left
            ? this.set(SurrenderBladeClip.C.L_GX, target.x(), SurrenderBladeClip.C.L_GY, target.y(), SurrenderBladeClip.C.L_GZ, target.z())
            : this.set(SurrenderBladeClip.C.R_GX, target.x(), SurrenderBladeClip.C.R_GY, target.y(), SurrenderBladeClip.C.R_GZ, target.z());
      }
   }
}
