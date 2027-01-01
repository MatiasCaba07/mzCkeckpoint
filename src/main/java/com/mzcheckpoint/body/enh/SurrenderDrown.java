/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SurrenderDrown implements SurrenderClip {
   public static final int BREATH = 34;
   public static final int DIVE = 64;
   public static final int HOLD = 140;
   public static final int LIMP = 206;
   public static final int DEATH = 236;
   public static final int DURATION = 252;

   @Override
   public String id() {
      return "bare.drown";
   }

   @Override
   public int duration(SurrenderSetup setup) {
      return 252;
   }

   @Override
   public int noReturn(SurrenderSetup setup) {
      return 140;
   }

   @Override
   public int deathTick(SurrenderSetup setup) {
      return 236;
   }

   List<Integer> spasms(SurrenderSetup s) {
      List<Integer> out = new ArrayList<>();

      for (int t = 146 + (int)Math.round(s.random(2) * 6.0); t < 198; t += 11 + (int)Math.round(s.random(3 + out.size()) * 7.0) + out.size() * 2) {
         out.add(t);
      }

      return out;
   }

   @Override
   public List<SurrenderEvent> events(SurrenderSetup setup) {
      ArrayList<SurrenderEvent> out = new ArrayList<>();
      out.add(SurrenderEvent.of(28, SurrenderEvent.Type.SOUND, -1, 0.4, "inhale"));
      out.add(SurrenderEvent.of(94, SurrenderEvent.Type.SOUND, 0, 0.3, "bubbles"));
      out.add(SurrenderEvent.of(140, SurrenderEvent.Type.NO_RETURN));
      List<Integer> spasms = this.spasms(setup);

      for (int i = 0; i < spasms.size(); i++) {
         double strength = 1.0 - 0.6 * i / Math.max(1, spasms.size() - 1);
         out.add(SurrenderEvent.of(spasms.get(i), SurrenderEvent.Type.IMPACT, 4, strength, "drown"));
         out.add(SurrenderEvent.of(spasms.get(i), SurrenderEvent.Type.SOUND, 0, strength, "bubbles"));
      }

      out.add(SurrenderEvent.of(236, SurrenderEvent.Type.DEATH, 0, 1.0, "drown"));
      Collections.sort(out);
      return out;
   }

   double spasm(SurrenderSetup s, double t) {
      double total = 0.0;
      List<Integer> list = this.spasms(s);

      for (int i = 0; i < list.size(); i++) {
         double since = t - list.get(i).intValue();
         if (!(since < -2.0) && !(since > 10.0)) {
            double strength = 1.0 - 0.6 * i / Math.max(1, list.size() - 1);
            double rise = since < 0.0 ? SurrenderCurves.smooth((since + 2.0) / 2.0) : 1.0;
            total += strength * rise * Math.exp(-Math.max(0.0, since) / 2.6) * Math.cos(Math.max(0.0, since) * 1.1);
         }
      }

      return total;
   }

   @Override
   public SurrenderPose sample(double tick, SurrenderSetup s) {
      double t = Double.isFinite(tick) ? Math.max(0.0, Math.min(252.0, tick)) : 0.0;
      long seed = s.seed();
      SurrenderRig.Body b = new SurrenderRig.Body(s.slim()).floor(Double.NEGATIVE_INFINITY);
      double tread = 1.0 - SurrenderCurves.window(t, 10.0, 64.0);
      double breath = SurrenderCurves.pulse(t, 12.0, 34.0, 48.0);
      double sink = SurrenderCurves.window(t, 34.0, 64.0);
      double strain = SurrenderCurves.window(t, 74.0, 140.0) * (1.0 - SurrenderCurves.window(t, 196.0, 212.0));
      double limp = SurrenderCurves.window(t, 190.0, 236.0);
      double jerk = this.spasm(s, t);
      double stroke = Math.sin(t * 0.32) * tread;
      double drift = SurrenderCurves.noise(seed ^ 61L, t, 30.0);
      b.root(
         new SurrenderPose.Root(
            drift * 0.03,
            0.0,
            0.0,
            0.06 * sink + 0.55 * limp + 0.05 * jerk,
            SurrenderCurves.noise(seed ^ 67L, t, 80.0) * 0.1,
            SurrenderCurves.noise(seed ^ 71L, t, 40.0) * 0.05 + jerk * 0.03,
            false
         )
      );
      b.spine(-0.12 * breath + 0.1 * sink + 0.18 * strain * Math.sin(t * 0.21) * 0.3 + 0.06 * limp - 0.2 * jerk, 0.0, 0.0);
      b.head(
         -0.4 * breath + 0.25 * sink + 0.15 * limp - 0.45 * jerk + SurrenderCurves.noise(seed ^ 73L, t, 18.0) * 0.08 * strain,
         SurrenderCurves.noise(seed ^ 79L, t, 25.0) * 0.2,
         SurrenderCurves.noise(seed ^ 83L, t, 22.0) * 0.1
      );
      double kick = Math.sin(t * 0.27) * (0.25 * tread + 0.12 * strain) + jerk * 0.35;
      b.leg(true, 0.1 + kick + 0.2 * limp, 0.0, -0.06).leg(false, 0.1 - kick + 0.25 * limp, 0.0, 0.06);

      for (boolean left : new boolean[]{true, false}) {
         double side = left ? 1.0 : -1.0;
         double sweep = (left ? stroke : -stroke) * 0.35;
         double floatUp = -1.2 * sink - 0.35 * limp;
         double grab = jerk * 0.9 * (left ? 1.0 : 0.85);
         if (s.armBroken(left)) {
            b.arm(left, -0.25 * sink - 0.6 * limp, 0.0, side * (0.15 + 0.3 * limp));
         } else {
            b.arm(
               left,
               -0.55 * tread + floatUp + grab + SurrenderCurves.noise(seed ^ (left ? 89 : 97), t, 14.0) * 0.1 * strain,
               sweep,
               side * (0.55 * tread + 0.35 + 0.2 * limp - 0.3 * jerk)
            );
         }
      }

      b.breath(Math.sin(t * 0.2) * (1.0 - sink) * 0.8);
      SurrenderPose.Camera camera = new SurrenderPose.Camera(2.7 - 0.3 * sink, s.sideSign() * 2.0207963267948967, 0.12 - 0.1 * sink, 0.0, 1.15, 0.1);
      SurrenderPose pose = b.pose(SurrenderPose.Grip.NATIVE, SurrenderPose.Grip.NATIVE, camera);
      return t < 12.0 ? SurrenderPose.blend(this.rest(s), pose, SurrenderCurves.smooth(t / 12.0)).withCamera(camera) : pose;
   }

   @Override
   public SurrenderPose rest(SurrenderSetup setup) {
      return SurrenderPose.standing(setup.slim());
   }

   @Override
   public SurrenderPose death(double from, double elapsed, SurrenderSetup setup) {
      return SurrenderPose.blend(this.sample(from, setup), this.sample(236.0, setup), SurrenderCurves.smooth(elapsed / this.deathTicks(from, setup)));
   }
}
