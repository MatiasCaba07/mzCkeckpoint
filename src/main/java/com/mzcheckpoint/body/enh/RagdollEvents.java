/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class RagdollEvents {
   public static final int LIMIT = 64;

   private RagdollEvents() {
   }

   public static String push(int tick, int part, double[] at, double[] impulse) {
      return "p" + tick + ":" + part + ":" + n(at[0]) + ":" + n(at[1]) + ":" + n(at[2]) + ":" + n(impulse[0]) + ":" + n(impulse[1]) + ":" + n(impulse[2]);
   }

   public static String blast(int tick, double[] center, double power) {
      return "b" + tick + ":" + n(center[0]) + ":" + n(center[1]) + ":" + n(center[2]) + ":" + n(power);
   }

   public static String wound(int part, double[] px, double weight) {
      return "w0:" + part + ":" + n(px[0]) + ":" + n(px[1]) + ":" + n(px[2]) + ":" + n(weight);
   }

   public static String terrain(int tick, RagdollTerrain terrain) {
      return "t" + tick + ":" + terrain.encode();
   }

   public static String append(String events, String entry) {
      if (events != null && !events.isEmpty()) {
         String[] all = events.split(";", -1);
         if (entry.startsWith("t")) {
            StringBuilder kept = new StringBuilder();

            for (String e : all) {
               if (!e.startsWith("t")) {
                  kept.append(kept.length() == 0 ? "" : ";").append(e);
               }
            }

            return kept.length() == 0 ? entry : kept + ";" + entry;
         } else {
            return all.length >= 64 ? events : events + ";" + entry;
         }
      } else {
         return entry;
      }
   }

   static String n(double value) {
      return String.format(Locale.ROOT, "%.4f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
   }

   public static List<RagdollEvents.Event> parse(String events) {
      List<RagdollEvents.Event> out = new ArrayList<>();
      if (events != null && !events.isEmpty()) {
         for (String e : events.split(";", -1)) {
            if (e.length() < 2) {
               throw new IllegalArgumentException(events);
            }

            char kind = e.charAt(0);
            int colon = e.indexOf(58);
            if (colon < 0) {
               throw new IllegalArgumentException(e);
            }

            int tick = Integer.parseInt(e.substring(1, colon));
            if (tick < 0 || tick > 1000000) {
               throw new IllegalArgumentException(e);
            }

            String rest = e.substring(colon + 1);
            switch (kind) {
               case 'b': {
                  String[] f = rest.split(":", -1);
                  if (f.length != 4) {
                     throw new IllegalArgumentException(e);
                  }

                  out.add(new RagdollEvents.Event(tick, kind, -1, new double[]{d(f[0]), d(f[1]), d(f[2])}, null, d(f[3]), null));
                  break; }
               case 'p': {
                  String[] f = rest.split(":", -1);
                  if (f.length != 7) {
                     throw new IllegalArgumentException(e);
                  }

                  int part = Integer.parseInt(f[0]);
                  if (part < -1 || part > 5) {
                     throw new IllegalArgumentException(e);
                  }

                  out.add(
                     new RagdollEvents.Event(tick, kind, part, new double[]{d(f[1]), d(f[2]), d(f[3])}, new double[]{d(f[4]), d(f[5]), d(f[6])}, 0.0, null)
                  );
                  break; }
               case 't': {
                  RagdollTerrain terrain = RagdollTerrain.decode(rest);
                  if (terrain == null) {
                     throw new IllegalArgumentException(e);
                  }

                  out.add(new RagdollEvents.Event(tick, kind, -1, null, null, 0.0, terrain));
                  break; }
               case 'w': {
                  String[] fx = rest.split(":", -1);
                  if (fx.length != 5) {
                     throw new IllegalArgumentException(e);
                  }

                  int part = Integer.parseInt(fx[0]);
                  if (part < 0 || part > 5) {
                     throw new IllegalArgumentException(e);
                  }

                  out.add(new RagdollEvents.Event(tick, kind, part, new double[]{d(fx[1]), d(fx[2]), d(fx[3])}, null, d(fx[4]), null));
                  break; }
               default:
                  throw new IllegalArgumentException(e);
            }
         }

         if (out.size() > 65) {
            throw new IllegalArgumentException(events);
         } else {
            return out;
         }
      } else {
         return out;
      }
   }

   static double d(String text) {
      double value = Double.parseDouble(text);
      if (Double.isFinite(value) && !(Math.abs(value) > 1000.0)) {
         return value;
      } else {
         throw new IllegalArgumentException(text);
      }
   }

   public static int last(List<RagdollEvents.Event> events) {
      int last = 0;

      for (RagdollEvents.Event e : events) {
         last = Math.max(last, e.tick());
      }

      return last;
   }

   public static List<RagdollEvents.Event> wounds(List<RagdollEvents.Event> events) {
      List<RagdollEvents.Event> out = new ArrayList<>();

      for (RagdollEvents.Event e : events) {
         if (e.kind() == 'w') {
            out.add(e);
         }
      }

      return out;
   }

   public static double weight(List<RagdollEvents.Event> wounds) {
      double total = 0.0;

      for (RagdollEvents.Event e : wounds) {
         total += e.power();
      }

      return total;
   }

   public static double remaining(double blood, double weight, long age) {
      if (blood > 0.0 && weight > 0.0) {
         double left = blood * Math.exp(-0.0015 * weight * Math.max(0L, age));
         return left < 1.0 ? 0.0 : left;
      } else {
         return 0.0;
      }
   }

   public static double chance(long seed, int source, long tick) {
      long z = seed * -7046029254386353131L + (tick * 131L + source * 7919 + 17L) * -4658895280553007687L;
      z = (z ^ z >>> 30) * -4658895280553007687L;
      z = (z ^ z >>> 27) * -7723592293110705685L;
      z ^= z >>> 31;
      return (z >>> 11) * 1.110223E-16F;
   }

   static void apply(RagdollLive live, RagdollEvents.Event e) {
      switch (e.kind()) {
         case 'b':
            live.blast(e.a(), e.power());
            break;
         case 'p':
            live.push(e.part(), e.a(), e.b());
            break;
         case 't':
            if (!live.terrain(e.terrain())) {
               live.wake();
            }
      }
   }

   public static double[] cast(SurrenderPose pose, boolean slim, double[] from, double[] to) {
      double lift = SurrenderRig.groundShift(pose, slim);
      double best = Double.POSITIVE_INFINITY;
      int hit = -1;

      for (int part = 0; part < 6; part++) {
         BodyMesh.Frame frame = SurrenderRig.partFrame(pose.root(), pose.joint(part));
         BodyMesh.Point a = frame.inverse(new BodyMesh.Point(from[0], from[1] - lift, from[2]));
         BodyMesh.Point b = frame.inverse(new BodyMesh.Point(to[0], to[1] - lift, to[2]));
         double[] box = SurrenderRig.box(part, slim);
         double grow = part == 0 ? 0.45 : 0.3;
         double[] p0 = new double[]{a.x(), a.y(), a.z()};
         double[] d = new double[]{b.x() - a.x(), b.y() - a.y(), b.z() - a.z()};
         double t0 = 0.0;
         double t1 = 1.0;
         boolean miss = false;

         for (int k = 0; k < 3 && !miss; k++) {
            double lo = (box[k] - grow) / 16.0;
            double hi = (box[k + 3] + grow) / 16.0;
            if (Math.abs(d[k]) < 1.0E-12) {
               if (p0[k] < lo || p0[k] > hi) {
                  miss = true;
               }
            } else {
               double ta = (lo - p0[k]) / d[k];
               double tb = (hi - p0[k]) / d[k];
               t0 = Math.max(t0, Math.min(ta, tb));
               t1 = Math.min(t1, Math.max(ta, tb));
               if (t0 > t1) {
                  miss = true;
               }
            }
         }

         if (!miss && t0 < best) {
            best = t0;
            hit = part;
         }
      }

      return hit < 0
         ? null
         : new double[]{hit, best, from[0] + (to[0] - from[0]) * best, from[1] + (to[1] - from[1]) * best, from[2] + (to[2] - from[2]) * best};
   }

   public record Event(int tick, char kind, int part, double[] a, double[] b, double power, RagdollTerrain terrain) {
   }
}
