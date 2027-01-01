/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Arrays;

public final class UnconsciousBody {
   public static final double SINK = 0.3;
   static final int HISTORY = 8;
   static final int HORIZON = 6000;
   private final UnconsciousRecord record;
   private RagdollLive live;
   private int index;
   private final SurrenderPose[] frames = new SurrenderPose[8];

   public UnconsciousBody(UnconsciousRecord record) {
      this.record = record;
      this.reset();
   }

   public static RagdollLive live(UnconsciousRecord record) {
      RagdollLive live = record.state().isEmpty()
         ? null
         : RagdollLive.restore(record.state(), record.before(), record.begin(), record.setup(), SurrenderRagdoll.Push.NONE, SurrenderRagdoll.Mode.COLLAPSE);
      return live != null
         ? live
         : RagdollLive.start(record.before(), record.begin(), record.setup(), SurrenderRagdoll.Push.NONE, SurrenderRagdoll.Mode.COLLAPSE);
   }

   private void reset() {
      this.live = live(this.record);
      this.index = 0;
      Arrays.fill(this.frames, null);
      this.frames[0] = UnconsciousPoses.explicit(this.live.pose(), this.record.slim());
   }

   private SurrenderPose frame(int n) {
      int target = Math.max(0, Math.min(6000, n));
      if (target <= this.index - 8) {
         this.reset();
      }

      while (this.index < target) {
         this.live.tick();
         this.index++;
         this.frames[this.index % 8] = UnconsciousPoses.explicit(this.live.pose(), this.record.slim());
      }

      return this.frames[target % 8];
   }

   public UnconsciousRecord record() {
      return this.record;
   }

   public synchronized SurrenderPose lying(double tick) {
      double t = Math.max(0.0, tick - this.record.tick());
      int n = (int)Math.floor(t);
      double f = t - n;
      if (!(f < 1.0E-9) && n < 6000) {
         SurrenderPose b = this.frame(n + 1);
         SurrenderPose a = this.frame(n);
         return SurrenderPose.blend(a, b, f);
      } else {
         return this.frame(n);
      }
   }

   public double originY(double tick) {
      return this.record.waking() && tick >= this.record.wake() ? this.record.wakeY() : this.record.originY();
   }

   public double[] center(double tick) {
      return UnconsciousPoses.center(this.lying(tick), this.record.slim());
   }

   public synchronized boolean resting(double tick) {
      this.frame((int)Math.floor(Math.max(0.0, tick - this.record.tick())));
      return this.live.asleep();
   }

   public SurrenderPose at(SurrenderPose pose, double x, double y, double z) {
      double[] d = RagdollLive.toBody(this.record.degrees(), this.record.originX() - x, this.record.originY() - y, this.record.originZ() - z);
      return UnconsciousPoses.moved(pose, d[0], d[1], d[2]);
   }

   public SurrenderPose at(double tick, double x, double y, double z) {
      return this.at(this.lying(tick), x, y, z);
   }

   public SurrenderPose local(double tick, double entityY) {
      return this.at(tick, this.record.originX(), entityY, this.record.originZ());
   }

   public double[] world(double[] body) {
      double[] w = RagdollLive.toWorld(this.record.degrees(), body[0], 0.0, body[1]);
      return new double[]{this.record.originX() + w[0], this.record.originZ() + w[2]};
   }
}
