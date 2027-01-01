/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

public final class SurrenderDeathClip implements SurrenderClip {
   public static final String ID = "death.fall";
   public static final int LENGTH = 100;
   public static final int MAX = 600;
   static final int HISTORY = 8;
   static final int WORK = 1200;
   public static final SurrenderDeathClip INSTANCE = new SurrenderDeathClip();
   private static final Map<String, SurrenderRagdoll.Track> TRACKS = Collections.synchronizedMap(
      new LinkedHashMap<String, SurrenderRagdoll.Track>(16, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(Entry<String, SurrenderRagdoll.Track> eldest) {
            return this.size() > 48;
         }
      }
   );
   private static final Map<String, SurrenderDeathClip.Stepper> STEPPERS = Collections.synchronizedMap(
      new LinkedHashMap<String, SurrenderDeathClip.Stepper>(16, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(Entry<String, SurrenderDeathClip.Stepper> eldest) {
            return this.size() > 48;
         }
      }
   );

   private SurrenderDeathClip() {
   }

   static boolean finite(SurrenderPose pose) {
      SurrenderPose.Root r = pose.root();
      if (Double.isFinite(r.x())
         && Double.isFinite(r.y())
         && Double.isFinite(r.z())
         && Double.isFinite(r.pitch())
         && Double.isFinite(r.yaw())
         && Double.isFinite(r.roll())
         && !(Math.abs(r.x()) > 64.0)
         && !(Math.abs(r.y()) > 64.0)
         && !(Math.abs(r.z()) > 64.0)) {
         for (BodyRig.Joint j : pose.joints()) {
            if (!Double.isFinite(j.x())
               || !Double.isFinite(j.y())
               || !Double.isFinite(j.z())
               || !Double.isFinite(j.rx())
               || !Double.isFinite(j.ry())
               || !Double.isFinite(j.rz())) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   static void register() {
      SurrenderClips.register(INSTANCE);
   }

   public static boolean is(String clip) {
      return "death.fall".equals(clip);
   }

   public static SurrenderPose start(SurrenderSetup setup) {
      SurrenderPose pose = setup.pose();
      SurrenderPose base = pose == null ? SurrenderPose.standing(setup.slim()).withRoot(RagdollStance.GROUND) : pose;
      return fit(base.withCamera(RagdollStance.CAMERA), setup);
   }

   public static SurrenderRagdoll.Track track(SurrenderSetup setup) {
      String key = setup.encode();
      SurrenderRagdoll.Track cached = TRACKS.get(key);
      if (cached != null) {
         return cached;
      } else {
         SurrenderPose start = start(setup);
         SurrenderRagdoll.Track built = SurrenderRagdoll.track("death.fall", start, start, setup, SurrenderRagdoll.Push.NONE, SurrenderRagdoll.Mode.DEAD, false);
         TRACKS.put(key, built);
         return built;
      }
   }

   static SurrenderPose follow(SurrenderPose pose) {
      BodyMesh.Point torso = SurrenderRig.point(pose, 4, new BodyMesh.Point(0.0, 6.0, 0.0));
      SurrenderPose.Camera c = RagdollStance.CAMERA;
      return pose.withCamera(new SurrenderPose.Camera(c.distance() + 0.4, c.yaw(), 0.95, torso.x(), torso.y() + 0.3, torso.z()));
   }

   static SurrenderPose fit(SurrenderPose pose, SurrenderSetup setup) {
      RagdollTerrain terrain = setup.terrain();
      if (terrain == null) {
         return pose;
      } else {
         boolean slim = setup.slim();
         double lift = pose.root().ground() ? SurrenderRig.groundShift(pose, slim) : 0.0;
         double[][] points = new double[162][];
         int n = 0;

         for (int part = 0; part < 6; part++) {
            double[] b = SurrenderRig.box(part, slim);

            for (int i = 0; i < 27; i++) {
               double fx = i % 3 * 0.5;
               double fy = i / 3 % 3 * 0.5;
               double fz = i / 9 * 0.5;
               BodyMesh.Point p = SurrenderRig.point(
                  pose, part, new BodyMesh.Point(b[0] + (b[3] - b[0]) * fx, b[1] + (b[4] - b[1]) * fy, b[2] + (b[5] - b[2]) * fz)
               );
               points[n++] = new double[]{p.x(), p.y() + lift, p.z()};
            }
         }

         int here = blocked(terrain, points, 0.0, 0.0, 0.0);
         if (here == 0) {
            return pose;
         } else {
            double[] best = null;
            double cost = Double.POSITIVE_INFINITY;
            int fewest = here;

            for (int iz = 0; iz <= 8; iz++) {
               for (int iy = 0; iy <= 6; iy++) {
                  for (int ix = -2; ix <= 2; ix++) {
                     double dx = ix * 0.2;
                     double dy = iy * 0.1;
                     double dz = -iz * 0.1;
                     double c = Math.abs(dz) + Math.abs(dy) * 1.5 + Math.abs(dx) * 1.2;
                     if (!(c >= cost) || fewest != 0) {
                        int count = blocked(terrain, points, dx, dy, dz);
                        if (count < fewest || count == fewest && c < cost) {
                           fewest = count;
                           cost = c;
                           best = new double[]{dx, dy, dz};
                        }
                     }
                  }
               }
            }

            if (best == null) {
               return pose;
            } else {
               SurrenderPose.Root r = pose.root();
               return pose.withRoot(new SurrenderPose.Root(r.x() + best[0], r.y() + lift + best[1], r.z() + best[2], r.pitch(), r.yaw(), r.roll(), false));
            }
         }
      }
   }

   static int blocked(RagdollTerrain terrain, double[][] points, double dx, double dy, double dz) {
      int count = 0;

      for (double[] p : points) {
         if (terrain.solid(p[0] + dx, p[1] + dy, p[2] + dz)) {
            count++;
         }
      }

      return count;
   }

   public static int length(SurrenderSetup setup) {
      return (int)Math.max(40L, Math.min(600L, Math.round(setup.param("rag_ticks", 100.0))));
   }

   @Override
   public String id() {
      return "death.fall";
   }

   static int duration(SurrenderSetup setup, List<RagdollEvents.Event> events) {
      return events.isEmpty() ? length(setup) : Math.max(length(setup), RagdollEvents.last(events) + 600);
   }

   @Override
   public int duration(SurrenderSetup setup) {
      return setup.events().isEmpty() ? length(setup) : STEPPERS.computeIfAbsent(setup.encode(), k -> new SurrenderDeathClip.Stepper(setup)).end;
   }

   @Override
   public int noReturn(SurrenderSetup setup) {
      return 0;
   }

   @Override
   public SurrenderPose sample(double tick, SurrenderSetup setup) {
      String key = setup.encode();
      SurrenderRagdoll.Track full = setup.events().isEmpty() ? TRACKS.get(key) : null;
      return full != null ? follow(full.sample(tick)) : STEPPERS.computeIfAbsent(key, k -> new SurrenderDeathClip.Stepper(setup)).sample(tick);
   }

   @Override
   public List<SurrenderEvent> events(SurrenderSetup setup) {
      return List.of(SurrenderEvent.of(0, SurrenderEvent.Type.NO_RETURN), SurrenderEvent.of(0, SurrenderEvent.Type.DEATH));
   }

   @Override
   public SurrenderPose rest(SurrenderSetup setup) {
      return start(setup);
   }

   @Override
   public int recoverTicks(double from, SurrenderSetup setup) {
      return 1;
   }

   @Override
   public SurrenderPose recover(double from, double elapsed, SurrenderSetup setup) {
      return this.sample(from + elapsed, setup);
   }

   @Override
   public int collapseTicks(double from, SurrenderSetup setup) {
      return length(setup);
   }

   @Override
   public SurrenderPose collapse(double from, double elapsed, SurrenderSetup setup, boolean faceDown) {
      return this.sample(from + elapsed, setup);
   }

   @Override
   public int deathTicks(double from, SurrenderSetup setup) {
      return length(setup);
   }

   @Override
   public SurrenderPose death(double from, double elapsed, SurrenderSetup setup) {
      return this.sample(from + elapsed, setup);
   }

   static final class Stepper {
      final SurrenderSetup setup;
      RagdollLive live;
      final SurrenderPose[] frames = new SurrenderPose[8];
      final int[] times = new int[8];
      final List<RagdollEvents.Event> events;
      final int end;
      int at;
      int cursor;
      int activeFrom;
      int lastWork;
      long simulatedTicks;
      boolean broken;

      Stepper(SurrenderSetup setup) {
         this.setup = setup;
         this.events = new ArrayList<>(RagdollEvents.parse(setup.events()));
         this.events.sort(Comparator.comparingInt(RagdollEvents.Event::tick));
         this.end = SurrenderDeathClip.duration(setup, this.events);
         this.reset();
      }

      void reset() {
         SurrenderPose start = SurrenderDeathClip.start(this.setup);
         this.live = RagdollLive.start(start, start, this.setup, SurrenderRagdoll.Push.NONE, SurrenderRagdoll.Mode.DEAD);
         this.at = this.cursor = this.activeFrom = 0;
         this.broken = false;
         Arrays.fill(this.frames, null);
         Arrays.fill(this.times, -1);
         this.remember(0, this.live.pose());
      }

      void remember(int tick, SurrenderPose pose) {
         int slot = tick % 8;
         this.times[slot] = tick;
         this.frames[slot] = pose;
      }

      boolean has(int tick) {
         return this.times[tick % 8] == tick;
      }

      void skip(int until) {
         SurrenderPose pose = this.frames[this.at % 8];

         for (int tick = Math.max(this.at + 1, until - 8 + 1); tick <= until; tick++) {
            this.remember(tick, pose);
         }

         this.live.body.clock = until;
         this.at = until;
      }

      void advance(int need) {
         while (this.at < need) {
            if (this.broken) {
               this.skip(need);
               break;
            }

            while (this.cursor < this.events.size() && this.events.get(this.cursor).tick() == this.at) {
               RagdollEvents.Event event = this.events.get(this.cursor++);
               RagdollEvents.apply(this.live, event);
               if (event.kind() != 'w') {
                  this.activeFrom = this.at;
               }
            }

            int nextEvent = this.cursor < this.events.size() ? this.events.get(this.cursor).tick() : this.end;
            if (this.at - this.activeFrom >= 600 || this.lastWork >= 1200) {
               this.live.body.asleep = true;
            }

            if (this.live.asleep()) {
               this.skip(Math.min(need, nextEvent));
            } else {
               SurrenderPose previous = this.frames[this.at % 8];
               this.live.tick();
               this.lastWork++;
               this.simulatedTicks++;
               SurrenderPose next = this.live.pose();
               if (next == null || !SurrenderDeathClip.finite(next)) {
                  this.broken = true;
               }

               this.remember(++this.at, this.broken ? previous : next);
            }
         }
      }

      synchronized SurrenderPose sample(double tick) {
         this.lastWork = 0;
         double t = Double.isFinite(tick) ? Math.max(0.0, Math.min((double)this.end, tick)) : 0.0;
         int need = Math.min(this.end, (int)Math.ceil(t));
         int i = (int)Math.floor(t);
         if (i < this.at && (!this.has(i) || !this.has(need))) {
            this.reset();
         }

         this.advance(need);
         double w = t - i;
         if (!(w < 1.0E-9) && i < this.end) {
            SurrenderPose a = this.frames[i % 8];
            SurrenderPose b = this.frames[(i + 1) % 8];
            return SurrenderDeathClip.follow(SurrenderPose.blend(a, b, w).withGrips(a.left(), a.right()));
         } else {
            return SurrenderDeathClip.follow(this.frames[i % 8]);
         }
      }
   }
}
