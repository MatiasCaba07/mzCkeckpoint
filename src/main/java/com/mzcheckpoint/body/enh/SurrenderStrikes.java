/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

public abstract class SurrenderStrikes implements SurrenderClip {
   public static final double ENTRY = 8.0;
   private final String id;
   private final Map<String, SurrenderStrikes.Schedule> schedules = Collections.synchronizedMap(
      new LinkedHashMap<String, SurrenderStrikes.Schedule>(16, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(Entry<String, SurrenderStrikes.Schedule> eldest) {
            return this.size() > 32;
         }
      }
   );

   protected SurrenderStrikes(String id) {
      this.id = id;
   }

   @Override
   public final String id() {
      return this.id;
   }

   protected abstract int readyTicks(SurrenderSetup var1);

   protected abstract void stance(SurrenderRig.Body var1, SurrenderStrikes.Context var2);

   protected abstract void hands(SurrenderRig.Body var1, SurrenderStrikes.Context var2);

   protected abstract boolean touches(SurrenderRig.Body var1, SurrenderSetup var2);

   protected abstract String surface();

   protected double windupLean(double force) {
      return -0.08 - 0.12 * force;
   }

   protected double windupHead(double force) {
      return -0.18 - 0.22 * force;
   }

   protected double contactHead(double force) {
      return 0.16 + 0.06 * force;
   }

   protected double leanRange() {
      return 1.4;
   }

   protected int dyingTicks() {
      return 20;
   }

   protected SurrenderRagdoll.Push fallPush(SurrenderSetup s) {
      return SurrenderCollapse.push(s, 1.0);
   }

   protected SurrenderGround fallGround(SurrenderSetup s) {
      return null;
   }

   @Override
   public double fallStart(SurrenderSetup s) {
      return this.schedule(s).last().contact();
   }

   public SurrenderRagdoll.Track fall(SurrenderSetup s) {
      SurrenderStrikes.Schedule schedule = this.schedule(s);
      int contact = schedule.last().contact();
      SurrenderGround ground = s.ground().flat() ? this.fallGround(s) : null;
      SurrenderSetup setup = ground == null ? s : s.toBuilder().ground(ground).build();
      return SurrenderRagdoll.track(
         this.id() + "@" + contact, this.sample(contact - 1, s), this.sample(contact, s), setup, this.fallPush(s), SurrenderRagdoll.Mode.DEAD, true
      );
   }

   public SurrenderStrikes.Schedule schedule(SurrenderSetup setup) {
      String key = setup.encode();
      SurrenderStrikes.Schedule cached = this.schedules.get(key);
      if (cached != null) {
         return cached;
      } else {
         SurrenderStrikes.Schedule created = this.create(setup);
         this.schedules.put(key, created);
         return created;
      }
   }

   private SurrenderStrikes.Schedule create(SurrenderSetup s) {
      int n = s.repeats();
      int ready = this.readyTicks(s);
      int cursor = ready + 10 + (int)Math.round(s.random(11) * 14.0);
      SurrenderStrikes.Blow[] blows = new SurrenderStrikes.Blow[n];

      for (int i = 0; i < n; i++) {
         boolean last = i == n - 1;
         double ramp = n == 1 ? 1.0 : Math.pow((double)i / (n - 1), 0.8);
         double force = last ? 1.0 : SurrenderCurves.clamp(0.42 + 0.5 * ramp * (0.7 + 0.3 * s.strength()) + s.random(20 + i) * 0.08);
         int windup = (int)Math.round(9.0 + 5.0 * force + s.random(40 + i) * 3.0) + (last ? 5 : 0);
         int strike = force > 0.75 ? 3 : 4;
         int top = cursor + windup;
         int contact = top + strike;
         int settle = contact + 5;
         int end = last ? settle : settle + (int)Math.round(8.0 + 12.0 * force + s.random(60 + i) * 10.0 + i * 2);
         blows[i] = new SurrenderStrikes.Blow(cursor, top, contact, settle, end, force, last);
         cursor = end + (last ? 0 : (int)Math.round(s.random(80 + i) * 12.0));
      }

      int death = blows[n - 1].contact() + this.dyingTicks();
      SurrenderStrikes.Schedule schedule = new SurrenderStrikes.Schedule(ready, blows, death, death + 18);

      for (int i = 0; i < n; i++) {
         schedule.contactLean[i] = this.solveContact(s, schedule, i);
      }

      return schedule;
   }

   private double solveContact(SurrenderSetup s, SurrenderStrikes.Schedule schedule, int index) {
      SurrenderStrikes.Blow blow = schedule.blows[index];
      double head = this.contactHead(blow.force());
      return SurrenderRig.solve(
         lean -> this.touches(this.build(blow.contact(), s, schedule, lean, head), s), this.windupLean(blow.force()), this.leanRange(), 32
      );
   }

   @Override
   public int duration(SurrenderSetup setup) {
      return this.schedule(setup).duration;
   }

   @Override
   public int noReturn(SurrenderSetup setup) {
      return this.schedule(setup).noReturn;
   }

   @Override
   public int deathTick(SurrenderSetup setup) {
      return this.schedule(setup).death;
   }

   @Override
   public List<SurrenderEvent> events(SurrenderSetup setup) {
      SurrenderStrikes.Schedule schedule = this.schedule(setup);
      ArrayList<SurrenderEvent> out = new ArrayList<>();

      for (int i = 0; i < schedule.blows.length; i++) {
         SurrenderStrikes.Blow blow = schedule.blows[i];
         if (blow.last()) {
            out.add(SurrenderEvent.of(blow.start(), SurrenderEvent.Type.NO_RETURN));
         }

         out.add(SurrenderEvent.of(blow.contact(), SurrenderEvent.Type.CONTACT, 0, blow.force(), this.surface()));
         if (i > 0 || blow.last()) {
            out.add(
               SurrenderEvent.of(
                  blow.contact(), SurrenderEvent.Type.BLOOD, 0, Math.min(1.0, blow.force() * (0.45 + 0.55 * (i + 1) / schedule.blows.length)), this.surface()
               )
            );
         }
      }

      out.add(
         SurrenderEvent.of(Math.min(schedule.death, schedule.last().contact() + this.fall(setup).impact()), SurrenderEvent.Type.FALL, 4, 0.6, this.surface())
      );
      out.add(SurrenderEvent.of(schedule.death, SurrenderEvent.Type.DEATH, 0, 1.0, this.surface()));
      Collections.sort(out);
      return out;
   }

   double daze(SurrenderStrikes.Schedule schedule, double t) {
      double total = 0.0;

      for (SurrenderStrikes.Blow blow : schedule.blows) {
         total += blow.force() * 0.24 * SurrenderCurves.window(t, blow.contact(), blow.contact() + 14);
      }

      return Math.min(1.0, total);
   }

   SurrenderStrikes.Context context(double t, SurrenderSetup s, SurrenderStrikes.Schedule schedule) {
      SurrenderStrikes.Context c = new SurrenderStrikes.Context(t, s, schedule);
      c.ready = SurrenderCurves.window(t, 0.0, schedule.ready);
      c.linear = SurrenderCurves.linear(t, 0.0, schedule.ready);
      c.daze = this.daze(schedule, t);
      double period = 52.0 - 14.0 * c.daze;
      c.breath = Math.sin(t * Math.PI * 2.0 / period) * (0.8 + 0.7 * c.daze) * c.ready;
      return c;
   }

   SurrenderStrikes.Built built(double t, SurrenderSetup s, SurrenderStrikes.Schedule schedule, double lean, double head) {
      SurrenderStrikes.Context c = this.context(t, s, schedule);
      SurrenderRig.Body b = new SurrenderRig.Body(s.slim());
      this.stance(b, c);
      b.breath(c.breath);
      b.spine(c.spinePitch + lean, c.spineRoll, c.spineTwist);
      double[] gaze = SurrenderMicro.gaze(s, t);
      double live = c.ready * (1.0 - c.daze * 0.6);
      b.head(c.headPitch + head + (gaze[1] + SurrenderMicro.swallow(s, t)) * live, c.headYaw + gaze[0] * live, c.headRoll + SurrenderMicro.tremor(s, t, c.daze));
      this.hands(b, c);
      return new SurrenderStrikes.Built(b, c);
   }

   SurrenderRig.Body build(double t, SurrenderSetup s, SurrenderStrikes.Schedule schedule, double lean, double head) {
      return this.built(t, s, schedule, lean, head).body();
   }

   double[] strike(double t, SurrenderStrikes.Schedule schedule, SurrenderSetup s) {
      SurrenderStrikes.Blow blow = null;
      int index = -1;

      for (int i = 0; i < schedule.blows.length; i++) {
         if (t >= schedule.blows[i].start()) {
            blow = schedule.blows[i];
            index = i;
         }
      }

      if (blow != null && (!(t >= blow.end()) || blow.last())) {
         double f = blow.force();
         double back = this.windupLean(f);
         double tilt = this.windupHead(f);
         double hit = schedule.contactLean[index];
         double nod = this.contactHead(f);
         if (t < blow.windup()) {
            double x = SurrenderCurves.smooth((t - blow.start()) / Math.max(1, blow.windup() - blow.start()));
            return new double[]{back * x, tilt * x};
         } else if (t < blow.contact()) {
            double x = (t - blow.windup()) / Math.max(1, blow.contact() - blow.windup());
            double a = SurrenderCurves.accelerate(x, 2.6);
            return new double[]{back + (hit - back) * a, tilt + (nod - tilt) * SurrenderCurves.accelerate(x, 1.8)};
         } else if (blow.last()) {
            return new double[]{hit, nod};
         } else {
            double since = t - blow.contact();
            double recoil = hit - (0.1 + 0.08 * f);
            if (t < blow.settle()) {
               double x = SurrenderCurves.decelerate(since / (blow.settle() - blow.contact()), 2.2);
               return new double[]{hit + (recoil - hit) * x, nod + (-0.12 * f - nod) * x};
            } else {
               double x = SurrenderCurves.smooth((t - blow.settle()) / Math.max(1, blow.end() - blow.settle()));
               double sway = Math.sin((t - blow.settle()) * 0.45) * 0.025 * f * (1.0 - x);
               return new double[]{recoil * (1.0 - x) + sway, -0.12 * f * (1.0 - x) + 0.18 * f * Math.sin(Math.PI * x) * 0.5};
            }
         }
      } else {
         return new double[]{0.0, 0.0};
      }
   }

   @Override
   public SurrenderPose sample(double tick, SurrenderSetup s) {
      double t = Double.isFinite(tick) ? Math.max(0.0, tick) : 0.0;
      SurrenderStrikes.Schedule schedule = this.schedule(s);
      SurrenderStrikes.Blow last = schedule.last();
      if (t > last.contact()) {
         SurrenderStrikes.Context c = this.context(t, s, schedule);
         SurrenderPose pose = this.fall(s).sample(t - last.contact());
         return pose.withCamera(this.camera(c, pose.camera(), this.contactCamera(schedule, t)));
      } else {
         double[] strike = this.strike(t, schedule, s);
         SurrenderStrikes.Built built = this.built(t, s, schedule, strike[0], strike[1]);
         SurrenderRig.Body b = built.body();
         boolean atContact = false;

         for (SurrenderStrikes.Blow blow : schedule.blows) {
            atContact |= Math.abs(t - blow.contact()) < 1.0E-6;
         }

         if (!atContact && this.touches(b, s)) {
            double head = strike[1];
            double safe = SurrenderRig.solve(lean -> this.touches(this.build(t, s, schedule, lean, head), s), strike[0] - 0.8, strike[0], 24);
            b = this.build(t, s, schedule, safe - 0.015, head);
         }

         SurrenderStrikes.Context c = built.context();
         SurrenderPose pose = b.pose(SurrenderPose.Grip.NATIVE, SurrenderPose.Grip.NATIVE, this.camera(c, c.camera, this.contactCamera(schedule, t)));
         if (t < 8.0) {
            pose = SurrenderPose.blend(this.rest(s), pose, SurrenderCurves.smooth(t / 8.0)).withCamera(pose.camera());
         }

         return pose;
      }
   }

   private double contactCamera(SurrenderStrikes.Schedule schedule, double t) {
      double push = 0.0;

      for (SurrenderStrikes.Blow blow : schedule.blows) {
         push += blow.force() * SurrenderCurves.pulse(t, blow.windup() - 2, blow.contact(), blow.contact() + 14) * 0.16;
      }

      return Math.min(0.3, push);
   }

   private SurrenderPose.Camera camera(SurrenderStrikes.Context c, SurrenderPose.Camera base, double push) {
      double drift = SurrenderCurves.noise(c.setup.seed() ^ 77L, c.t, 70.0) * 0.06;
      return new SurrenderPose.Camera(base.distance() * (1.0 - push), base.yaw() + drift, base.pitch() + drift * 0.3, base.x(), base.y(), base.z());
   }

   public static SurrenderPose supported(SurrenderPose pose, SurrenderSetup s) {
      if (pose.root().ground()) {
         return pose;
      } else {
         double low = SurrenderRig.lowest(pose, s.slim());
         return low < 0.0 ? pose.withRoot(pose.root().moved(0.0, -low, 0.0)) : pose;
      }
   }

   @Override
   public double carryLimit(double from, SurrenderSetup s) {
      SurrenderStrikes.Schedule schedule = this.schedule(s);
      double limit = schedule.noReturn - 1;

      for (SurrenderStrikes.Blow blow : schedule.blows) {
         if (from < blow.contact()) {
            return Math.min(limit, Math.max(from, blow.contact() - 1.5));
         }
      }

      return Math.max(from, limit);
   }

   @Override
   public int recoverTicks(double from, SurrenderSetup setup) {
      SurrenderPose rest = this.rest(setup);
      return Math.max(16, Math.min(44, (int)Math.round(14.0 + SurrenderCollapse.distance(this.sample(from, setup), rest) * 8.0)));
   }

   @Override
   public SurrenderPose recover(double from, double elapsed, SurrenderSetup s) {
      int ticks = this.recoverTicks(from, s);
      double e = Math.max(0.0, elapsed);
      double x = e / ticks;
      if (x >= 1.0) {
         return this.rest(s);
      } else {
         SurrenderStrikes.Schedule schedule = this.schedule(s);
         SurrenderPose moving = this.sample(Math.min(this.carryLimit(from, s), from + SurrenderCollapse.carry(e)), s);
         SurrenderStrikes.Built built = this.built(Math.min(from, (double)(schedule.noReturn - 1)), s, schedule, 0.0, 0.0);
         SurrenderRig.Body ready = built.body();
         double shake = Math.sin(e * 0.9) * 0.12 * (1.0 - x) * this.daze(schedule, from);
         ready.head(0.05 - 0.55 * built.context().crouch, shake, shake * 0.3);
         SurrenderPose held = SurrenderPose.blend(moving, ready.pose(), SurrenderCurves.smooth(x / 0.42));
         SurrenderPose pose = SurrenderPose.blend(held, this.rest(s), SurrenderCurves.smooth((x - 0.42) / 0.58));
         return supported(pose, s).withCamera(moving.camera());
      }
   }

   public record Blow(int start, int windup, int contact, int settle, int end, double force, boolean last) {
   }

   public record Built(SurrenderRig.Body body, SurrenderStrikes.Context context) {
   }

   public static final class Context {
      public final double t;
      public final SurrenderSetup setup;
      public final SurrenderStrikes.Schedule schedule;
      public double ready;
      public double linear;
      public double daze;
      public double breath;
      public double spinePitch;
      public double spineRoll;
      public double spineTwist;
      public double headPitch;
      public double headYaw;
      public double headRoll;
      public double crouch;
      public SurrenderPose.Camera camera = SurrenderPose.Camera.DEFAULT;

      Context(double t, SurrenderSetup setup, SurrenderStrikes.Schedule schedule) {
         this.t = t;
         this.setup = setup;
         this.schedule = schedule;
      }
   }

   public static final class Schedule {
      public final int ready;
      public final int noReturn;
      public final int death;
      public final int duration;
      public final SurrenderStrikes.Blow[] blows;
      final double[] contactLean;

      Schedule(int ready, SurrenderStrikes.Blow[] blows, int death, int duration) {
         this.ready = ready;
         this.blows = blows;
         this.noReturn = blows[blows.length - 1].start();
         this.death = death;
         this.duration = duration;
         this.contactLean = new double[blows.length];
      }

      public SurrenderStrikes.Blow last() {
         return this.blows[this.blows.length - 1];
      }
   }
}
