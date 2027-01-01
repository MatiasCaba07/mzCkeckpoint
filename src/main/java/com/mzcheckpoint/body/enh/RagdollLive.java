/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class RagdollLive {
   public static final String VX = "rag_vx";
   public static final String VY = "rag_vy";
   public static final String VZ = "rag_vz";
   public static final String CUT = "rag_cut";
   public static final String BLAST = "rag_blast";
   public static final String BX = "rag_bx";
   public static final String BY = "rag_by";
   public static final String BZ = "rag_bz";
   public static final String HX = "rag_hx";
   public static final String HY = "rag_hy";
   public static final String HZ = "rag_hz";
   public static final String DX = "rag_dx";
   public static final String DY = "rag_dy";
   public static final String DZ = "rag_dz";
   public static final String LENGTH = "rag_ticks";
   public static final String CORPSE = "corpse";
   public static final String BLOOD = "rag_blood";
   public static final int HEAD = 0;
   public static final int BODY = 4;
   public static final int LEFT_ARM = 1;
   public static final int RIGHT_ARM = 5;
   public static final int LEFT_LEG = 2;
   public static final int RIGHT_LEG = 3;
   public static final int PARTS = 6;
   final SurrenderBody body;
   SurrenderPose previous;
   SurrenderPose current;

   private RagdollLive(SurrenderBody body) {
      this.body = body;
      this.current = body.frame(0.0);
      this.previous = this.current;
   }

   public static RagdollLive start(SurrenderPose before, SurrenderPose start, SurrenderSetup setup, SurrenderRagdoll.Push push, SurrenderRagdoll.Mode mode) {
      SurrenderSetup s = setup == null ? SurrenderSetup.DEFAULT : setup;
      return new RagdollLive(
         new SurrenderBody(
            before == null ? start : before, start, s, push == null ? SurrenderRagdoll.Push.NONE : push, mode == null ? SurrenderRagdoll.Mode.DEAD : mode
         )
      );
   }

   public void tick() {
      this.previous = this.current;
      SurrenderPose next = this.body.live();
      if (next != null) {
         this.current = next;
      }
   }

   public SurrenderPose pose(double partial) {
      double p = Double.isFinite(partial) ? Math.max(0.0, Math.min(1.0, partial)) : 1.0;
      if (p >= 1.0 || this.previous == this.current) {
         return this.current;
      } else {
         return p <= 0.0
            ? this.previous
            : SurrenderPose.blend(this.previous, this.current, p).withGrips(this.current.left(), this.current.right()).withCamera(this.current.camera());
      }
   }

   public SurrenderPose pose() {
      return this.current;
   }

   public SurrenderSetup setup() {
      return this.body.setup;
   }

   public int age() {
      return this.body.clock;
   }

   public int impact() {
      return this.body.impact;
   }

   public boolean asleep() {
      return this.body.asleep;
   }

   public boolean settled() {
      return this.body.asleep;
   }

   public static RagdollLive restore(
      String state, SurrenderPose before, SurrenderPose start, SurrenderSetup setup, SurrenderRagdoll.Push push, SurrenderRagdoll.Mode mode
   ) {
      RagdollLive live = start(before, start, setup, push, mode);
      return live.load(state) ? live : null;
   }

   public String keyframe() {
      return this.save();
   }

   public boolean blend(RagdollLive target, double weight) {
      return target != null && target != this && this.merge(target.save(), weight);
   }

   public void push(int part, double[] at, double[] impulse) {
      if (valid(at) && valid(impulse)) {
         this.body.push(part, at, impulse);
      }
   }

   public double[] anchor() {
      return SurrenderBody.scale(SurrenderBody.add(this.body.pivot(2), this.body.pivot(3)), 0.5);
   }

   public boolean shift(double[] delta, RagdollTerrain terrain) {
      if (!valid(delta)) {
         return false;
      } else {
         RagdollTerrain now = this.body.terrain;
         if (terrain != null && now != null && Math.abs(terrain.yaw - now.yaw) > 1.0E-6) {
            return false;
         } else {
            this.body.shift(delta);
            if (terrain != null) {
               this.body.terrain = terrain;
            }

            this.previous = this.current = this.body.frame(this.body.clock);
            return true;
         }
      }
   }

   public void drive(SurrenderPose target, double strength) {
      this.body.drive(target, strength);
   }

   public void wake() {
      this.body.release();
      this.body.wake();
   }

   public void hit(double[] point, double[] velocity) {
      if (valid(point) && valid(velocity)) {
         this.body.hit(point, velocity);
      }
   }

   public void hit(int part, double[] point, double[] velocity) {
      if (valid(point) && valid(velocity)) {
         this.body.hit(part, point, velocity);
      }
   }

   public void blast(double[] center, double power) {
      if (valid(center) && Double.isFinite(power)) {
         this.body.blast(center, Math.min(power, 12.0), ++this.body.salt);
      }
   }

   public void shove(double[] velocity) {
      if (valid(velocity)) {
         this.body.shove(velocity);
      }
   }

   public void detach(int part) {
      this.body.detach(part);
   }

   public boolean detached(int part) {
      return part >= 0 && part < 6 && this.body.detached[part];
   }

   public void hold(int part, double[] target, double rate) {
      if (target == null || valid(target)) {
         this.body.hold(part, target, rate);
      }
   }

   public void release(int part) {
      this.body.hold(part, null, 0.0);
   }

   public double[] center(int part) {
      return part >= 0 && part < 6 ? (double[])this.body.x[part].clone() : null;
   }

   public double[] pivot(int part) {
      return part >= 0 && part < 6 ? this.body.pivot(part) : null;
   }

   public double[] velocity(int part) {
      return part >= 0 && part < 6 ? (double[])this.body.v[part].clone() : null;
   }

   public double motion() {
      return this.body.motion();
   }

   public boolean terrain(RagdollTerrain terrain) {
      RagdollTerrain now = this.body.terrain;
      if (terrain != null
         && now != null
         && !(Math.abs(terrain.yaw - now.yaw) > 1.0E-6)
         && !(Math.abs(terrain.fx - now.fx) > 1.0E-6)
         && !(Math.abs(terrain.fy - now.fy) > 1.0E-6)
         && !(Math.abs(terrain.fz - now.fz) > 1.0E-6)) {
         boolean changed = !terrain.encode().equals(this.body.terrain.encode());
         this.body.terrain = terrain;
         if (changed) {
            this.body.release();
            this.body.wake();
         }

         return true;
      } else {
         return false;
      }
   }

   public RagdollTerrain terrain() {
      return this.body.terrain;
   }

   public String save() {
      return this.body.save();
   }

   public boolean load(String state) {
      boolean ok = this.body.load(state, 1.0);
      if (ok) {
         this.current = this.previous = this.body.frame(this.body.clock);
      }

      return ok;
   }

   public boolean merge(String state, double weight) {
      if (!this.body.load(state, weight)) {
         return false;
      } else {
         this.previous = this.current;
         this.current = this.body.frame(this.body.clock);
         return true;
      }
   }

   public static double[] toBody(double yawDegrees, double dx, double dy, double dz) {
      double r = Math.toRadians(yawDegrees);
      double c = StrictMath.cos(r);
      double s = StrictMath.sin(r);
      return new double[]{dx * c + dz * s, dy, -dx * s + dz * c};
   }

   public static double[] toWorld(double yawDegrees, double bx, double by, double bz) {
      double r = Math.toRadians(yawDegrees);
      double c = StrictMath.cos(r);
      double s = StrictMath.sin(r);
      return new double[]{bx * c - bz * s, by, bx * s + bz * c};
   }

   static boolean valid(double[] v) {
      return v != null && v.length >= 3 && Double.isFinite(v[0]) && Double.isFinite(v[1]) && Double.isFinite(v[2]);
   }
}
