/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

final class SurrenderBody {
   static final int SUB = 4;
   static final int TICKS = 40;
   static final int STEPS = 5;
   static final int PARTS = 6;
   static final int HEAD = 0;
   static final int BODY = 4;
   static final int LEFT_ARM = 1;
   static final int RIGHT_ARM = 5;
   static final int LEFT_LEG = 2;
   static final int RIGHT_LEG = 3;
   static final int[] LIMBS = new int[]{0, 1, 5, 2, 3};
   static final int[][] SELF_PAIRS = new int[][]{{2, 3}, {1, 2}, {1, 3}, {5, 2}, {5, 3}, {1, 5}};
   private static final int[] EXTREMITIES = new int[]{1, 5, 2, 3};
   private static final int[] ARMS = new int[]{1, 5};
   private static final int[] LEGS = new int[]{2, 3};
   private static final double[] ATTACHED_SAMPLES = new double[]{0.25, 0.55, 0.85, 1.0};
   private static final double[] DETACHED_SAMPLES = new double[]{0.0, 0.25, 0.55, 0.85, 1.0};
   static final double PX = 0.05859375;
   static final double LIFT_RATE = 0.035;
   static final double HEAD_RATE = 0.6;
   static final double MU_STATIC = 0.9;
   static final double MU = 0.75;
   static final double SLEEP = 0.008;
   static final double SEPARATE = 0.06;
   static final double MAX_TURN = 0.08;
   static final double MAX_MOVE = 0.05;
   static final double STICK = 0.0012;
   static final double[] D = new double[]{1.0, 0.0, 0.0, 0.0, -1.0, 0.0, 0.0, 0.0, -1.0};
   static final double[] DOWN = new double[]{0.0, 1.0, 0.0};
   static final double[] MASS = new double[]{0.8, 0.5, 1.6, 1.6, 4.3, 0.5};
   static final double[] TWIST = new double[]{1.0, 1.1, 0.45, 0.45, 0.0, 1.1};
   static final double[] BUOY = new double[]{0.99, 0.985, 0.985, 0.985, 1.14, 0.985};
   final SurrenderSetup setup;
   final SurrenderGround ground;
   RagdollTerrain terrain;
   final RagdollTerrain.Hit hit = new RagdollTerrain.Hit();
   final boolean[] detached = new boolean[6];
   final double[][][] pin = new double[6][][];
   final int[] lastTouch = new int[]{-1000, -1000, -1000, -1000, -1000, -1000};
   final double[] stick = new double[6];
   final double[] soak = new double[6];
   final double[] holdRate = new double[6];
   final double[][] holdTarget = new double[6][];
   int clock;
   int quiet;
   int calm;
   int propped;
   int woke;
   int salt;
   double[][] drive;
   double[] driveCenter;
   double driveRate;
   boolean asleep;
   double[] bias;
   final double[] drift;
   final double buoyant;
   final SurrenderRagdoll.Mode mode;
   final SurrenderRagdoll.Push push;
   final SurrenderPose start;
   final SurrenderPose.Root root;
   final double[] rootRot;
   final boolean slim;
   final double ceiling;
   final double buckle;
   final double slack;
   double base;
   final double[][] x = new double[6][];
   final double[][] v = new double[6][];
   final double[][] w = new double[6][];
   final double[][] q = new double[6][];
   final double[][] R = new double[6][];
   final double[][] px = new double[6][];
   final double[][] pR = new double[6][];
   final double[][] pq = new double[6][];
   final double[] invMass = new double[6];
   final double[][] invI = new double[6][];
   final double[][] center = new double[6][];
   final double[][] anchor = new double[6][];
   final double[][] rest = new double[6][];
   final double[][][] samples = new double[6][][];
   final double[][] embedded = new double[6][];
   final double[] cone = new double[6];
   final double[] twistLow = new double[6];
   final double[] twistHigh = new double[6];
   final double[] twistNow = new double[6];
   final double[] legBack = new double[2];
   final double[] legFront = new double[2];
   final double[] legLow = new double[2];
   final double[] legHigh = new double[2];
   final double[][] feet = new double[2][];
   final int[] bound = new int[2];
   final double[][] track = new double[2][];
   final boolean[] touching = new boolean[6];
   final boolean[] buckling = new boolean[2];
   final List<SurrenderBody.Contact> contacts = new ArrayList<>();
   int impact = -1;
   int settled = -1;
   double lowest = Double.POSITIVE_INFINITY;
   double shown;
   double fatigue;
   double[] shownHead;
   static final int VERSION = 3;

   SurrenderBody(SurrenderPose before, SurrenderPose start, SurrenderSetup setup, SurrenderRagdoll.Push push, SurrenderRagdoll.Mode mode) {
      this.setup = setup;
      this.ground = setup.ground();
      this.terrain = setup.terrain();
      this.mode = mode;
      this.push = push;
      this.start = start;
      this.slim = setup.slim();
      this.root = SurrenderRagdoll.base(start, this.slim);
      this.rootRot = SurrenderRagdoll.rootRotation(this.root);
      this.ceiling = this.ground.flat() ? (setup.headroom() < 2.6 ? setup.headroom() : 8.0) : 8.0;
      SurrenderPose.Root beforeRoot = SurrenderRagdoll.base(before, this.slim);
      double[] beforeRot = SurrenderRagdoll.rootRotation(beforeRoot);

      for (int i = 0; i < 6; i++) {
         double[] b = SurrenderRig.box(i, this.slim);
         this.center[i] = new double[]{(b[0] + b[3]) / 2.0, (b[1] + b[4]) / 2.0, (b[2] + b[5]) / 2.0};
         double grow = i == 0 ? 0.45 : 0.0;
         double[] g = new double[]{b[0] - grow, b[1] - grow, b[2] - grow, b[3] + grow, b[4] + grow, b[5] + grow};
         this.samples[i] = this.terrain == null ? points(i, g) : dense(i, g);
         double sx = (b[3] - b[0]) * 0.05859375;
         double sy = (b[4] - b[1]) * 0.05859375;
         double sz = (b[5] - b[2]) * 0.05859375;
         double m = MASS[i];
         this.invMass[i] = 1.0 / m;
         double k = 1.3 * m / 12.0;
         double ix = k * (sy * sy + sz * sz);
         double iy = k * (sx * sx + sz * sz);
         double iz = k * (sx * sx + sy * sy);
         if (i != 4 && i != 0) {
            iy = Math.max(iy, 0.35 * Math.min(ix, iz));
         }

         this.invI[i] = new double[]{1.0 / ix, 1.0 / iy, 1.0 / iz};
         double[] basis = basis(this.rootRot, start.joint(i));
         double[] then = basis(beforeRot, before.joint(i));
         double[] pivot = pivot(this.root, start.joint(i));
         double[] pivotThen = pivot(beforeRoot, before.joint(i));
         this.R[i] = basis;
         this.q[i] = SurrenderRig.quaternion(basis);
         this.x[i] = add(pivot, apply(basis, scale(this.center[i], 0.05859375)));
         double[] old = add(pivotThen, apply(then, scale(this.center[i], 0.05859375)));
         double[] vel = sub(this.x[i], old);
         double speed = length(vel);
         if (speed > 0.16) {
            vel = scale(vel, 0.16 / speed);
         }

         this.v[i] = vel;
         double[] spin = rotationVector(SurrenderRig.mul(basis, transpose(then)));
         double turn = length(spin);
         if (turn > 0.5) {
            spin = scale(spin, 0.5 / turn);
         }

         this.w[i] = spin;
      }

      for (int i = 0; i < 6; i++) {
         if (push.part() == 0 ? i == 0 : push.part() == 4 && (i == 4 || i == 1 || i == 5)) {
            double jitter = 1.0 + (setup.random(311 + i) - 0.5) * 0.16;
            double[] dv = new double[]{push.x() * jitter, push.y() * jitter, push.z() * jitter};
            if (i == 4) {
               this.impulse(i, this.offset(i, new double[]{0.0, 2.0, 0.0}), scale(dv, 1.0 / this.invMass[i]));
            } else {
               this.v[i] = add(this.v[i], dv);
            }
         }
      }

      double[] torsoInv = transpose(this.R[4]);
      double[] neck = this.pivot(4);

      for (int j : LIMBS) {
         this.anchor[j] = scale(apply(torsoInv, sub(this.pivot(j), neck)), 17.066666666666666);
         this.rest[j] = SurrenderRig.mul(torsoInv, this.R[j]);
         double[] d = apply(this.rest[j], j == 0 ? new double[]{0.0, -1.0, 0.0} : DOWN);
         double base = j == 0 ? 1.05 : 2.6;
         double angle = StrictMath.acos(clamp(j == 0 ? -d[1] : d[1]));
         this.cone[j] = Math.max(base, angle + 0.05);
         double initial = twistOf(j, this.rest[j]);
         this.twistNow[j] = initial;
         this.twistLow[j] = Math.min(-TWIST[j], initial - 0.05);
         this.twistHigh[j] = Math.max(TWIST[j], initial + 0.05);
      }

      for (int kx = 0; kx < 2; kx++) {
         int leg = kx == 0 ? 2 : 3;
         double[] d = apply(this.rest[leg], DOWN);
         double theta = StrictMath.atan2(-d[2], d[1]);
         double phi = StrictMath.asin(clamp(d[0]));
         this.legBack[kx] = Math.min(-0.5, theta - 0.05);
         this.legFront[kx] = Math.max(1.75, theta + 0.05);
         this.legLow[kx] = Math.min(kx == 0 ? -0.15 : -0.5, phi - 0.05);
         this.legHigh[kx] = Math.max(kx == 0 ? 0.5 : 0.15, phi + 0.05);
         double[] foot = this.point(leg, new double[]{0.0, 11.0, 0.0});
         this.feet[kx] = new double[]{foot[0], foot[2]};
      }

      double over = 0.0;
      if (this.terrain == null) {
         for (int ixx = 0; ixx < 6; ixx++) {
            for (double[] local : this.samples[ixx]) {
               double[] p = this.point(ixx, local);
               double top = this.ceilingAt(p[0], p[1], p[2]);
               if (top > this.floorAt(p[0], p[1], p[2]) + 0.3) {
                  over = Math.max(over, p[1] - top + 0.02);
               }
            }
         }
      }

      this.slack = over;
      double lowestStart = Double.POSITIVE_INFINITY;

      for (int ixx = 0; ixx < 6; ixx++) {
         for (double[] localx : this.samples[ixx]) {
            lowestStart = Math.min(lowestStart, this.point(ixx, localx)[1]);
         }
      }

      this.base = lowestStart;

      for (int ixx = 0; ixx < 6; ixx++) {
         this.embedded[ixx] = new double[this.samples[ixx].length];

         for (int s = 0; s < this.samples[ixx].length; s++) {
            double[] p = this.point(ixx, this.samples[ixx][s]);
            if (this.terrain != null) {
               if (this.terrain.contact(p, p, 0.0, this.hit) && this.hit.depth > 0.03) {
                  this.embedded[ixx][s] = this.hit.depth;
               }
            } else {
               double below = this.floorAt(p[0], p[1], p[2]) - p[1];
               if (below > 0.03) {
                  this.embedded[ixx][s] = Math.max(below, this.ground.escape(p[0], p[2])[0] + 0.004);
               }
            }
         }
      }

      double upright = this.upright();
      this.buckle = !setup.lying() && setup.posture() != SurrenderSetup.Posture.SWIM ? smooth((upright - 0.35) / 0.4) : 0.0;
      this.bias = normalized(new double[]{push.leanX(), 0.0, push.leanZ()});
      double current = setup.random(733) * Math.PI * 2.0;
      this.drift = new double[]{StrictMath.cos(current) * 0.004, 0.0, StrictMath.sin(current) * 0.004};
      double[] chest = sub(this.point(4, new double[]{0.0, 6.0, -2.0}), this.point(4, new double[]{0.0, 6.0, 2.0}));
      this.buoyant = chest[1] / Math.max(1.0E-9, length(chest)) > 0.3 ? -2.0 : 2.0;
      double vx = setup.param("rag_vx", 0.0);
      double vy = setup.param("rag_vy", 0.0);
      double vz = setup.param("rag_vz", 0.0);
      if (vx != 0.0 || vy != 0.0 || vz != 0.0) {
         this.shove(new double[]{vx, vy, vz});
      }

      int cut = (int)setup.param("rag_cut", 0.0);

      for (int ixx = 0; ixx < 6; ixx++) {
         if (ixx != 4 && (cut & 1 << ixx) != 0) {
            this.detached[ixx] = true;
         }
      }

      double power = setup.param("rag_blast", 0.0);
      if (power > 0.0) {
         this.blast(new double[]{setup.param("rag_bx", 0.0), setup.param("rag_by", 0.0), setup.param("rag_bz", 0.0)}, power, 0);
      }

      double dx = setup.param("rag_dx", 0.0);
      double dy = setup.param("rag_dy", 0.0);
      double dz = setup.param("rag_dz", 0.0);
      if (dx != 0.0 || dy != 0.0 || dz != 0.0) {
         this.hit(new double[]{setup.param("rag_hx", 0.0), setup.param("rag_hy", 1.2), setup.param("rag_hz", 0.0)}, new double[]{dx, dy, dz});
      }
   }

   int length() {
      return (int)Math.max(40L, Math.min(600L, Math.round(this.setup.param("rag_ticks", 40.0))));
   }

   void shove(double[] dv) {
      for (int i = 0; i < 6; i++) {
         this.v[i] = add(this.v[i], dv);
      }

      this.wake();
   }

   void hit(double[] at, double[] dv) {
      int best = 4;
      double near = Double.POSITIVE_INFINITY;

      for (int i = 0; i < 6; i++) {
         double d = length(sub(this.x[i], at));
         if (d < near) {
            near = d;
            best = i;
         }
      }

      this.hit(best, at, dv);
   }

   void hit(int part, double[] at, double[] dv) {
      if (part >= 0 && part < 6) {
         double[] r = sub(at, this.x[part]);
         if (length(r) > 0.6) {
            r = scale(normalized(r), 0.6);
         }

         this.impulse(part, r, scale(dv, MASS[part]));
         this.wake();
      }
   }

   void release() {
      Arrays.fill(this.pin, null);
   }

   void pinned() {
      for (int i = 0; i < 6; i++) {
         if (this.pin[i] != null) {
            this.x[i] = (double[])this.pin[i][0].clone();
            this.q[i] = (double[])this.pin[i][1].clone();
            this.R[i] = (double[])this.pin[i][2].clone();
            this.v[i] = new double[3];
            this.w[i] = new double[3];
         }
      }
   }

   void blast(double[] center, double power, int salt) {
      this.release();
      if (power > 0.0) {
         for (int i = 0; i < 6; i++) {
            double[] d = sub(this.x[i], center);
            double dist = length(d);
            double[] dir = dist < 1.0E-6 ? new double[]{0.0, 1.0, 0.0} : scale(d, 1.0 / dist);
            dir = normalized(add(dir, new double[]{0.0, 0.35, 0.0}));
            double speed = Math.min(0.9, power * 0.22 / (1.0 + dist * dist * 0.5)) * (this.detached[i] ? 1.25 : 1.0);
            this.v[i] = add(this.v[i], scale(dir, speed));
            double[] spin = new double[]{
               this.setup.random(900 + salt * 31 + i * 3) - 0.5,
               this.setup.random(901 + salt * 31 + i * 3) - 0.5,
               this.setup.random(902 + salt * 31 + i * 3) - 0.5
            };
            this.w[i] = add(this.w[i], scale(spin, speed * (this.detached[i] ? 6.0 : 2.5)));
         }

         this.wake();
      }
   }

   void detach(int part) {
      if (part != 4 && part >= 0 && part < 6 && !this.detached[part]) {
         this.detached[part] = true;
         this.wake();
      }
   }

   void hold(int part, double[] target, double rate) {
      if (part >= 0 && part < 6 && (target == null || Double.isFinite(rate))) {
         this.holdTarget[part] = target == null ? null : (double[])target.clone();
         this.holdRate[part] = target == null ? 0.0 : Math.max(0.0, Math.min(1.0, rate));
         if (target != null) {
            this.wake();
         }
      }
   }

   void wake() {
      this.woke = this.clock;
      this.asleep = false;
      this.calm = 0;
      this.quiet = 0;
      this.fatigue = 0.0;
   }

   static double[][] points(int part, double[] g) {
      List<double[]> out = new ArrayList<>();

      for (int i = 0; i < 8; i++) {
         out.add(new double[]{(i & 1) == 0 ? g[0] : g[3], (i & 2) == 0 ? g[1] : g[4], (i & 4) == 0 ? g[2] : g[5]});
      }

      if (part != 0) {
         for (int i = 0; i < 4; i++) {
            out.add(new double[]{(i & 1) == 0 ? g[0] : g[3], (g[1] + g[4]) / 2.0, (i & 2) == 0 ? g[2] : g[5]});
         }
      }

      if (part == 2 || part == 3) {
         out.add(new double[]{(g[0] + g[3]) / 2.0, g[4], (g[2] + g[5]) / 2.0});
      }

      return out.toArray(new double[0][]);
   }

   static double[][] dense(int part, double[] g) {
      List<double[]> out = new ArrayList<>(Arrays.asList(points(part, g)));
      double mx = (g[0] + g[3]) / 2.0;
      double my = (g[1] + g[4]) / 2.0;
      double mz = (g[2] + g[5]) / 2.0;
      out.add(new double[]{g[0], my, mz});
      out.add(new double[]{g[3], my, mz});
      out.add(new double[]{mx, g[1], mz});
      out.add(new double[]{mx, g[4], mz});
      out.add(new double[]{mx, my, g[2]});
      out.add(new double[]{mx, my, g[5]});
      if (g[4] - g[1] > 9.0) {
         for (double f : new double[]{0.25, 0.75}) {
            double y = g[1] + (g[4] - g[1]) * f;
            out.add(new double[]{mx, y, g[2]});
            out.add(new double[]{mx, y, g[5]});
            out.add(new double[]{g[0], y, mz});
            out.add(new double[]{g[3], y, mz});
         }
      }

      return out.toArray(new double[0][]);
   }

   static double[] basis(double[] rootRot, BodyRig.Joint joint) {
      return SurrenderRig.mul(rootRot, SurrenderRig.mul(D, SurrenderRig.rotation(joint)));
   }

   static double[] pivot(SurrenderPose.Root root, BodyRig.Joint joint) {
      BodyMesh.Point p = SurrenderRig.point(root, joint, new BodyMesh.Point(0.0, 0.0, 0.0));
      return new double[]{p.x(), p.y(), p.z()};
   }

   double[] offset(int i, double[] local) {
      double lx = (local[0] - this.center[i][0]) * 0.05859375;
      double ly = (local[1] - this.center[i][1]) * 0.05859375;
      double lz = (local[2] - this.center[i][2]) * 0.05859375;
      double[] r = this.R[i];
      return new double[]{r[0] * lx + r[1] * ly + r[2] * lz, r[3] * lx + r[4] * ly + r[5] * lz, r[6] * lx + r[7] * ly + r[8] * lz};
   }

   double[] point(int i, double[] local) {
      return add(this.x[i], this.offset(i, local));
   }

   double[] pivot(int i) {
      return this.point(i, new double[]{0.0, 0.0, 0.0});
   }

   double upright() {
      return -this.R[4][4];
   }

   double floorAt(double bx, double by, double bz) {
      return this.terrain != null ? this.terrain.floor(bx, by, bz) : this.ground.floor(bx, bz);
   }

   double ceilingAt(double bx, double by, double bz) {
      return this.terrain != null ? this.terrain.ceiling(bx, by, bz) : Math.min(this.ceiling, this.ground.ceiling(bx, bz));
   }

   double[] inverseInertia(int i, double[] u) {
      double[] r = this.R[i];
      double[] inertia = this.invI[i];
      double lx = (r[0] * u[0] + r[3] * u[1] + r[6] * u[2]) * inertia[0];
      double ly = (r[1] * u[0] + r[4] * u[1] + r[7] * u[2]) * inertia[1];
      double lz = (r[2] * u[0] + r[5] * u[1] + r[8] * u[2]) * inertia[2];
      return new double[]{r[0] * lx + r[1] * ly + r[2] * lz, r[3] * lx + r[4] * ly + r[5] * lz, r[6] * lx + r[7] * ly + r[8] * lz};
   }

   double weight(int i, double[] r, double[] n) {
      double[] rn = cross(r, n);
      return this.invMass[i] + dot(rn, this.inverseInertia(i, rn));
   }

   void spin(int i, double[] dtheta) {
      double[] a = this.q[i];
      double hx = dtheta[0] * 0.5;
      double hy = dtheta[1] * 0.5;
      double hz = dtheta[2] * 0.5;
      double nw = a[0] - hx * a[1] - hy * a[2] - hz * a[3];
      double nx = a[1] + hx * a[0] + hy * a[3] - hz * a[2];
      double ny = a[2] - hx * a[3] + hy * a[0] + hz * a[1];
      double nz = a[3] + hx * a[2] - hy * a[1] + hz * a[0];
      double len = Math.sqrt(nw * nw + nx * nx + ny * ny + nz * nz);
      this.q[i] = new double[]{nw / len, nx / len, ny / len, nz / len};
      this.R[i] = SurrenderRig.matrix(this.q[i]);
   }

   void shift(int i, double[] r, double[] p) {
      this.x[i] = add(this.x[i], scale(p, this.invMass[i]));
      this.spin(i, this.inverseInertia(i, cross(r, p)));
   }

   void impulse(int i, double[] r, double[] p) {
      this.v[i] = add(this.v[i], scale(p, this.invMass[i]));
      this.w[i] = add(this.w[i], this.inverseInertia(i, cross(r, p)));
   }

   double correct(int a, double[] ra, int b, double[] rb, double[] n, double c) {
      double wa = this.weight(a, ra, n);
      double wb = b < 0 ? 0.0 : this.weight(b, rb, n);
      double sum = wa + wb;
      if (sum < 1.0E-12) {
         return 0.0;
      } else {
         double lambda = c / sum;
         double[] p = scale(n, lambda);
         this.shift(a, ra, p);
         if (b >= 0) {
            this.shift(b, rb, scale(p, -1.0));
         }

         return lambda;
      }
   }

   void turn(int a, int b, double[] phi) {
      double angle = length(phi);
      if (!(angle < 1.0E-10)) {
         double[] n = scale(phi, 1.0 / angle);
         double wa = a < 0 ? 0.0 : dot(n, this.inverseInertia(a, n));
         double wb = dot(n, this.inverseInertia(b, n));
         double lambda = angle / (wa + wb);
         double[] p = scale(n, lambda);
         this.spin(b, this.inverseInertia(b, p));
         if (a >= 0) {
            this.spin(a, this.inverseInertia(a, scale(p, -1.0)));
         }
      }
   }

   void joints() {
      for (int j : LIMBS) {
         if (!this.detached[j]) {
            double[] rt = this.offset(4, this.anchor[j]);
            double[] rj = this.offset(j, new double[]{0.0, 0.0, 0.0});
            double[] d = sub(add(this.x[4], rt), add(this.x[j], rj));
            double len = length(d);
            if (!(len < 1.0E-9)) {
               this.correct(j, rj, 4, rt, scale(d, 1.0 / len), len);
            }
         }
      }
   }

   static double[] reference(int j) {
      return j == 1 ? new double[]{0.8, 0.24, -0.55} : (j == 5 ? new double[]{-0.8, 0.24, -0.55} : DOWN);
   }

   static double twistOf(int j, double[] m) {
      double[] r = normalized(reference(j));
      double[] d = apply(m, DOWN);
      if (dot(r, d) < -0.97) {
         return 0.0;
      } else {
         double[] t = SurrenderRig.mul(transpose(SurrenderRig.mul(minimal(r, d), minimal(DOWN, r))), m);
         double[] e = new double[]{1.0, 0.0, 0.0};
         double[] te = apply(t, e);
         return StrictMath.atan2(dot(cross(e, te), DOWN), dot(e, te));
      }
   }

   void limits(double t) {
      double relax = 0.9 * this.buckle * (1.0 - smooth((t - 9.0) / 8.0));

      for (int j : LIMBS) {
         if (!this.detached[j]) {
            double[] m = SurrenderRig.mul(transpose(this.R[4]), this.R[j]);
            double[] d = apply(m, DOWN);
            double[] target = null;
            if (j != 2 && j != 3) {
               double[] axis = j == 0 ? new double[]{0.0, -1.0, 0.0} : DOWN;
               double[] u = j == 0 ? scale(d, -1.0) : d;
               double angle = StrictMath.acos(clamp(dot(u, axis)));
               if (angle > this.cone[j]) {
                  double[] side = sub(u, scale(axis, dot(u, axis)));
                  double sl = length(side);
                  if (sl > 1.0E-9) {
                     side = scale(side, 1.0 / sl);
                     double[] c = add(scale(axis, StrictMath.cos(this.cone[j])), scale(side, StrictMath.sin(this.cone[j])));
                     target = j == 0 ? scale(c, -1.0) : c;
                  }
               }
            } else {
               int k = j == 2 ? 0 : 1;
               double theta = StrictMath.atan2(-d[2], d[1]);
               double phi = StrictMath.asin(clamp(d[0]));
               double ct = theta;
               double back = this.legBack[k] - relax;
               if (theta >= back && theta <= this.legFront[k]) {
                  this.bound[k] = 0;
               } else {
                  if (this.bound[k] == 0) {
                     double over = Math.IEEEremainder(theta - this.legFront[k], Math.PI * 2);
                     double under = Math.IEEEremainder(back - theta, Math.PI * 2);
                     this.bound[k] = Math.abs(over) <= Math.abs(under) ? 1 : -1;
                  }

                  ct = this.bound[k] > 0 ? this.legFront[k] : back;
               }

               double cp = Math.max(this.legLow[k], Math.min(this.legHigh[k], phi));
               if (ct != theta || cp != phi) {
                  target = new double[]{StrictMath.sin(cp), StrictMath.cos(cp) * StrictMath.cos(ct), -StrictMath.cos(cp) * StrictMath.sin(ct)};
               }
            }

            if (target != null) {
               double[] from = apply(this.R[4], d);
               double[] to = apply(this.R[4], target);
               double[] kx = cross(from, to);
               double kl = length(kx);
               if (kl > 1.0E-9) {
                  this.turn(4, j, scale(kx, StrictMath.atan2(kl, dot(from, to)) / kl));
               }

               m = SurrenderRig.mul(transpose(this.R[4]), this.R[j]);
            }

            if (!(dot(normalized(reference(j)), apply(m, DOWN)) <= -0.97)) {
               double psi = twistOf(j, m);
               psi = this.twistNow[j] + Math.IEEEremainder(psi - this.twistNow[j], Math.PI * 2);
               double excess = psi > this.twistHigh[j] ? psi - this.twistHigh[j] : (psi < this.twistLow[j] ? psi - this.twistLow[j] : 0.0);
               if (excess != 0.0) {
                  this.turn(4, j, scale(apply(this.R[j], DOWN), -excess));
               }

               this.twistNow[j] = psi - excess;
            }
         }
      }
   }

   void tone(double t) {
      boolean collapse = this.mode == SurrenderRagdoll.Mode.COLLAPSE;
      double legTone = (collapse ? 0.2 : 0.16) * (1.0 - smooth(t / (collapse ? 9 : 6)));
      double armTone = 0.1 * (1.0 - smooth(t / 3.0));
      double headTone = 0.18 * (1.0 - smooth(t / 2.5));
      double[] back = column(this.R[4], 2);
      double[] backFlat = normalized(new double[]{back[0], 0.0, back[2]});
      boolean flat = Math.abs(back[1]) > 0.8;
      double[] slide = backFlat;
      if (this.push.leaning()) {
         double[] bias = normalized(new double[]{this.push.leanX(), 0.0, this.push.leanZ()});
         double[] forward = new double[]{-backFlat[0], 0.0, -backFlat[2]};
         double along = dot(bias, forward);
         slide = along < -0.35 ? forward : normalized(sub(backFlat, scale(sub(bias, scale(forward, along)), 0.3)));
      }

      for (int j : LIMBS) {
         boolean leg = j == 2 || j == 3;
         int k = j == 2 ? 0 : 1;
         if (leg) {
            if (!this.buckling[k]) {
               this.track[k] = null;
            }

            this.buckling[k] = false;
         }

         if (!this.detached[j]) {
            if (leg && this.buckle > 0.0 && t < 9.0 && !flat) {
               double[] foot = this.point(j, new double[]{0.0, 11.0, 0.0});
               if (foot[1] - this.floorAt(foot[0], foot[1], foot[2]) < 0.1) {
                  double length = 0.64453125;
                  double angle = 1.3 * this.buckle * smooth(t / 6.0);
                  double reach = length * StrictMath.sin(angle);
                  double[] lateral = scale(column(this.R[4], 0), k == 0 ? 0.06 : -0.06);
                  double[] dir = this.free(slide, this.pivot(j), length * StrictMath.sin(1.3 * this.buckle), foot[1]);
                  double tx = this.feet[k][0] + dir[0] * reach + lateral[0];
                  double tz = this.feet[k][1] + dir[2] * reach + lateral[2];
                  if (this.track[k] == null) {
                     this.track[k] = new double[]{foot[0], foot[2]};
                  }

                  double dx = (tx - this.track[k][0]) * 0.3 / 5.0;
                  double dz = (tz - this.track[k][1]) * 0.3 / 5.0;
                  double dl = Math.sqrt(dx * dx + dz * dz);
                  double cap = 0.005;
                  if (dl > cap) {
                     dx *= cap / dl;
                     dz *= cap / dl;
                  }

                  this.track[k][0] = this.track[k][0] + dx;
                  this.track[k][1] = this.track[k][1] + dz;
                  double[] miss = new double[]{this.track[k][0] - foot[0], 0.0, this.track[k][1] - foot[2]};
                  double ml = length(miss);
                  if (ml > 1.0E-9) {
                     this.correct(j, this.offset(j, new double[]{0.0, 11.0, 0.0}), -1, null, scale(miss, 1.0 / ml), Math.min(ml, 0.02));
                  }

                  this.buckling[k] = true;
                  continue;
               }
            }

            double tone = j == 0 ? headTone : (leg ? legTone : armTone);
            if (!(tone < 1.0E-4)) {
               double rate = 1.0 - StrictMath.pow(1.0 - tone, 0.2);
               double[] goal = SurrenderRig.mul(this.R[4], this.rest[j]);
               double[] phi = rotationVector(SurrenderRig.mul(goal, transpose(this.R[j])));
               this.turn(4, j, scale(phi, rate));
            }
         }
      }
   }

   double[] free(double[] preferred, double[] from, double reach, double bottom) {
      double[] lateral = new double[]{preferred[2], 0.0, -preferred[0]};
      double[][] options = new double[][]{preferred, {-preferred[0], 0.0, -preferred[2]}, lateral, {-lateral[0], 0.0, -lateral[2]}};

      for (double[] option : options) {
         boolean clear = true;

         for (double f = 0.35; f <= 1.001; f += 0.325) {
            double bx = from[0] + option[0] * reach * f;
            double bz = from[2] + option[2] * reach * f;
            if (this.floorAt(bx, bottom + 1.2, bz) - bottom > 0.3) {
               clear = false;
            }
         }

         if (clear) {
            return option;
         }
      }

      return new double[]{0.0, 0.0, 0.0};
   }

   double[][] segment(int j) {
      double cx = j == 1 ? (this.slim ? 0.5 : 1.0) : (j == 5 ? (this.slim ? -0.5 : -1.0) : 0.0);
      double reach = j != 2 && j != 3 ? 9.0 : 11.0;
      return new double[][]{this.point(j, new double[]{cx, 2.0, 0.0}), this.point(j, new double[]{cx, reach, 0.0})};
   }

   double radius(int j) {
      return (j == 1 || j == 5) && this.slim ? 1.35 : 1.8;
   }

   void corners(int part, int into, double minY, double half, double margin) {
      double[] inv = transpose(this.R[into]);
      double[] origin = this.pivot(into);
      double[] b = SurrenderRig.box(into, this.slim);
      double hx = into == 4 ? 4.0 : half;
      double hz = into == 4 ? 2.0 : half;
      double cx = (b[0] + b[3]) / 2.0;
      double cz = (b[2] + b[5]) / 2.0;

      for (double[] local : this.samples[part]) {
         if (!(local[1] < minY)) {
            double[] at = this.point(part, local);
            double[] l = scale(apply(inv, sub(at, origin)), 17.066666666666666);
            double ox = l[0] - cx;
            double oz = l[2] - cz;
            if (!(Math.abs(ox) >= hx - margin) && !(Math.abs(oz) >= hz - margin) && !(l[1] <= b[1] + margin) && !(l[1] >= b[4] - margin)) {
               double dx = hx - margin - Math.abs(ox);
               double dz = hz - margin - Math.abs(oz);
               double dy = Math.min(l[1] - b[1] - margin, b[4] - margin - l[1]);
               double[] dir;
               double depth;
               if (dx <= dz && dx <= dy) {
                  dir = new double[]{ox == 0.0 ? 1.0 : Math.signum(ox), 0.0, 0.0};
                  depth = dx;
               } else if (dz <= dy) {
                  dir = new double[]{0.0, 0.0, oz == 0.0 ? -1.0 : Math.signum(oz)};
                  depth = dz;
               } else {
                  dir = new double[]{0.0, l[1] - b[1] < b[4] - l[1] ? -1.0 : 1.0, 0.0};
                  depth = dy;
               }

               this.correct(part, sub(at, this.x[part]), into, sub(at, this.x[into]), apply(this.R[into], dir), Math.min(depth * 0.05859375, 0.04) * 0.6);
            }
         }
      }
   }

   void self() {
      this.corners(1, 4, this.detached[1] ? -9.0 : 1.0, 0.0, 0.0);
      this.corners(5, 4, this.detached[5] ? -9.0 : 1.0, 0.0, 0.0);
      this.corners(2, 4, this.detached[2] ? -9.0 : 4.0, 0.0, 0.0);
      this.corners(3, 4, this.detached[3] ? -9.0 : 4.0, 0.0, 0.0);
      if (this.detached[0]) {
         this.corners(0, 4, -99.0, 0.0, 0.0);

         for (int j : EXTREMITIES) {
            this.corners(0, j, -99.0, 2.0, 0.1);
         }
      }

      for (int j : EXTREMITIES) {
         if (this.detached[j]) {
            this.corners(4, j, -99.0, 2.0, 0.1);
         }
      }

      this.corners(2, 3, 2.0, 2.0, 0.3);
      this.corners(3, 2, 2.0, 2.0, 0.3);

      for (int arm : ARMS) {
         for (int leg : LEGS) {
            this.corners(arm, leg, 1.0, 2.0, 0.15);
         }
      }

      double[] inv = transpose(this.R[4]);
      double[] neck = this.pivot(4);

      for (int jx : LIMBS) {
         if (jx != 0) {
            boolean leg = jx == 2 || jx == 3;
            double r = this.radius(jx);
            double[][] s = this.segment(jx);

            for (double f : this.detached[jx] ? DETACHED_SAMPLES : ATTACHED_SAMPLES) {
               double[] at = add(s[0], scale(sub(s[1], s[0]), f));
               double[] l = scale(apply(inv, sub(at, neck)), 17.066666666666666);
               if (!(Math.abs(l[0]) >= 4.0 + r)
                  && !(Math.abs(l[2]) >= 2.0 + r)
                  && !(l[1] <= -r)
                  && !(l[1] >= 12.0 + r)
                  && (!leg || this.detached[jx] || !(l[1] > 12.0 - r))) {
                  double dx = 4.0 + r - Math.abs(l[0]);
                  double dz = 2.0 + r - Math.abs(l[2]);
                  double dy = l[1] + r;
                  double[] dir;
                  double depth;
                  if (dx <= dz && dx <= dy) {
                     dir = new double[]{l[0] == 0.0 ? (jx != 1 && jx != 2 ? -1 : 1) : Math.signum(l[0]), 0.0, 0.0};
                     depth = dx;
                  } else if (dz <= dy) {
                     dir = new double[]{0.0, 0.0, l[2] == 0.0 ? -1.0 : Math.signum(l[2])};
                     depth = dz;
                  } else {
                     dir = new double[]{0.0, -1.0, 0.0};
                     depth = dy;
                  }

                  double[] n = apply(this.R[4], dir);
                  this.correct(jx, sub(at, this.x[jx]), 4, sub(at, this.x[4]), n, Math.min(depth * 0.05859375, 0.05) * 0.8);
               }
            }
         }
      }

      for (int[] pair : SELF_PAIRS) {
         double[][] a = this.segment(pair[0]);
         double[][] b = this.segment(pair[1]);
         double[][] c = closest(a[0], a[1], b[0], b[1]);
         double[] gap = sub(c[0], c[1]);
         double d = length(gap);
         double min = (this.radius(pair[0]) + this.radius(pair[1])) * 0.05859375 * (pair[0] == 2 ? 0.97 : 0.9);
         if (!(d >= min) && !(d < 1.0E-7)) {
            this.correct(pair[0], sub(c[0], this.x[pair[0]]), pair[1], sub(c[1], this.x[pair[1]]), scale(gap, 1.0 / d), (min - d) * 0.8);
         }
      }
   }

   static double[][] closest(double[] p0, double[] p1, double[] q0, double[] q1) {
      double[] u = sub(p1, p0);
      double[] v = sub(q1, q0);
      double[] r = sub(p0, q0);
      double a = dot(u, u);
      double e = dot(v, v);
      double f = dot(v, r);
      double c = dot(u, r);
      double b = dot(u, v);
      double denom = a * e - b * b;
      double s = denom > 1.0E-12 ? Math.max(0.0, Math.min(1.0, (b * f - c * e) / denom)) : 0.0;
      double t = e > 1.0E-12 ? (b * s + f) / e : 0.0;
      if (t < 0.0) {
         t = 0.0;
         s = a > 1.0E-12 ? Math.max(0.0, Math.min(1.0, -c / a)) : 0.0;
      } else if (t > 1.0) {
         t = 1.0;
         s = a > 1.0E-12 ? Math.max(0.0, Math.min(1.0, (b - c) / a)) : 0.0;
      }

      return new double[][]{add(p0, scale(u, s)), add(q0, scale(v, t))};
   }

   void collideTerrain() {
      for (int i = 0; i < 6; i++) {
         double skin = i == 4 ? 0.02 : 0.0;
         boolean sole = i == 2 && this.buckling[0] || i == 3 && this.buckling[1];
         this.stick[i] = 0.0;

         for (int s = 0; s < this.samples[i].length; s++) {
            double[] local = this.samples[i][s];
            double edge = sole && local[1] > 11.9 && Math.abs(local[0]) + Math.abs(local[2]) > 0.1 ? -0.025 : skin;
            double[] r = this.offset(i, local);
            double[] p = add(this.x[i], r);
            double[] then = add(this.px[i], apply(this.pR[i], scale(sub(local, this.center[i]), 0.05859375)));
            if (!this.terrain.contact(p, then, edge, this.hit)) {
               this.embedded[i][s] = 0.0;
            } else {
               double[] n = new double[]{this.hit.nx, this.hit.ny, this.hit.nz};
               double c = Math.min(this.hit.depth, this.hit.depth > 0.12 ? 0.008 : 0.03);
               if (this.embedded[i][s] > 0.0) {
                  this.embedded[i][s] = Math.max(0.0, Math.min(this.embedded[i][s], this.hit.depth) - 0.004);
                  c = Math.max(0.0, Math.min(c, this.hit.depth - this.embedded[i][s]));
               }

               double lambda = this.correct(i, r, -1, null, n, c);
               boolean slip = i == 2 && this.buckling[0] || i == 3 && this.buckling[1];
               double mu = slip ? 0.0 : this.hit.friction;
               this.contacts.add(new SurrenderBody.Contact(i, r, n, lambda, mu, this.hit.bounce));
               this.touching[i] = true;
               this.stick[i] = Math.max(this.stick[i], this.hit.drag);
               if (!slip) {
                  double[] moved = sub(this.point(i, local), then);
                  double[] tangent = sub(moved, scale(n, dot(moved, n)));
                  double tl = length(tangent);
                  double hold = 0.9 * Math.min(1.3, this.hit.friction / 0.75) * c + 0.0012 * (0.3 + this.fatigue) * Math.min(1.0, this.hit.friction / 0.75);
                  if (tl > 1.0E-9 && tl < hold) {
                     this.correct(i, this.offset(i, local), -1, null, scale(tangent, -1.0 / tl), tl);
                  }
               }
            }
         }
      }

      List<double[]> features = new ArrayList<>();
      List<Integer> materials = new ArrayList<>();

      for (int i = 0; i < 6; i++) {
         double[] min = new double[]{Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY};
         double[] max = new double[]{Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};

         for (int sx = 0; sx < 8; sx++) {
            double[] p = this.point(i, this.samples[i][sx]);

            for (int k = 0; k < 3; k++) {
               min[k] = Math.min(min[k], p[k]);
               max[k] = Math.max(max[k], p[k]);
            }
         }

         features.clear();
         materials.clear();
         this.terrain.corners(min, max, features, materials);
         if (!features.isEmpty()) {
            double[] inv = transpose(this.R[i]);
            double[] origin = this.pivot(i);
            double[] b = SurrenderRig.box(i, this.slim);
            double grow = i == 0 ? 0.45 : 0.0;

            for (int feature = 0; feature < features.size(); feature++) {
               double[] f = features.get(feature);
               double[] l = scale(apply(inv, sub(f, origin)), 17.066666666666666);
               double dx0 = l[0] - (b[0] - grow);
               double dx1 = b[3] + grow - l[0];
               double dy0 = l[1] - (b[1] - grow);
               double dy1 = b[4] + grow - l[1];
               double dz0 = l[2] - (b[2] - grow);
               double dz1 = b[5] + grow - l[2];
               double depth = Math.min(Math.min(Math.min(dx0, dx1), Math.min(dy0, dy1)), Math.min(dz0, dz1));
               if (!(depth <= 0.0)) {
                  double[] dir = depth == dx0
                     ? new double[]{1.0, 0.0, 0.0}
                     : (
                        depth == dx1
                           ? new double[]{-1.0, 0.0, 0.0}
                           : (
                              depth == dy0
                                 ? new double[]{0.0, 1.0, 0.0}
                                 : (depth == dy1 ? new double[]{0.0, -1.0, 0.0} : (depth == dz0 ? new double[]{0.0, 0.0, 1.0} : new double[]{0.0, 0.0, -1.0}))
                           )
                     );
                  double[] nx = apply(this.R[i], dir);
                  double[] r = sub(f, this.x[i]);
                  double lambda = this.correct(i, r, -1, null, nx, Math.min(depth * 0.05859375, 0.03));
                  int material = materials.get(feature);
                  boolean slip = i == 2 && this.buckling[0] || i == 3 && this.buckling[1];
                  this.contacts
                     .add(new SurrenderBody.Contact(i, r, nx, lambda, slip ? 0.0 : RagdollTerrain.FRICTION[material], RagdollTerrain.BOUNCE[material]));
                  this.touching[i] = true;
                  this.stick[i] = Math.max(this.stick[i], RagdollTerrain.DRAG[material]);
               }
            }
         }
      }
   }

   void collide(double t) {
      if (this.terrain != null) {
         this.collideTerrain();
      } else {
         double give = this.slack * (1.0 - smooth(t / 6.0));

         for (int i = 0; i < 6; i++) {
            double skin = i == 4 ? 0.02 : 0.0;
            boolean sole = i == 2 && this.buckling[0] || i == 3 && this.buckling[1];

            for (int s = 0; s < this.samples[i].length; s++) {
               double[] local = this.samples[i][s];
               double edge = sole && local[1] > 11.9 && Math.abs(local[0]) + Math.abs(local[2]) > 0.1 ? -0.025 : skin;
               double[] r = this.offset(i, local);
               double[] p = add(this.x[i], r);
               double f = this.floorAt(p[0], p[1], p[2]);
               if (this.embedded[i][s] > 0.0 && p[1] >= f + edge - 0.01) {
                  this.embedded[i][s] = 0.0;
               }

               if (p[1] < f + edge) {
                  double down = f + edge - p[1];
                  double[] then = add(this.px[i], apply(this.pR[i], scale(sub(local, this.center[i]), 0.05859375)));
                  double[] escape = this.ground.escape(p[0], p[2]);
                  boolean above = then[1] >= f - 0.03 || down < 0.06;
                  boolean deep = down > 0.5 && (!Double.isFinite(escape[0]) || !(escape[0] < 0.5));
                  if (deep) {
                     down = this.base + edge - p[1];
                     if (down <= 0.0) {
                        continue;
                     }
                  }

                  double[] n;
                  double c;
                  if (!deep && !above && Double.isFinite(escape[0]) && !(escape[0] > down + 0.1)) {
                     n = new double[]{escape[1], 0.0, escape[2]};
                     c = Math.min(escape[0] + 0.004, escape[0] > 0.12 ? 0.008 : 0.03);
                  } else {
                     n = new double[]{0.0, 1.0, 0.0};
                     c = Math.min(down, down > 0.12 ? 0.008 : 0.03);
                  }

                  if (this.embedded[i][s] > 0.0) {
                     double pen = n[1] > 0.5 ? down : escape[0] + 0.004;
                     this.embedded[i][s] = Math.max(0.0, Math.min(this.embedded[i][s], pen) - 0.004);
                     c = Math.max(0.0, Math.min(c, pen - this.embedded[i][s]));
                  }

                  double lambda = this.correct(i, r, -1, null, n, c);
                  boolean slip = i == 2 && this.buckling[0] || i == 3 && this.buckling[1];
                  this.contacts.add(new SurrenderBody.Contact(i, r, n, lambda, slip ? 0.0 : 0.75));
                  this.touching[i] = true;
                  if (!slip) {
                     double[] moved = sub(this.point(i, local), then);
                     double[] tangent = sub(moved, scale(n, dot(moved, n)));
                     double tl = length(tangent);
                     if (tl > 1.0E-9 && tl < 0.9 * c + 0.0012 * (0.3 + this.fatigue)) {
                        this.correct(i, this.offset(i, local), -1, null, scale(tangent, -1.0 / tl), tl);
                     }
                  }
               }

               p = this.point(i, local);
               double top = this.ceilingAt(p[0], p[1], p[2]) + give;
               if (p[1] > top - skin && top > this.floorAt(p[0], p[1], p[2]) + 0.3) {
                  double[] nx = new double[]{0.0, -1.0, 0.0};
                  double[] rr = this.offset(i, local);
                  double lambda = this.correct(i, rr, -1, null, nx, Math.min(p[1] - top + skin, 0.03));
                  this.contacts.add(new SurrenderBody.Contact(i, rr, nx, lambda, 0.75));
               }
            }
         }
      }
   }

   void velocities(double h) {
      for (SurrenderBody.Contact c : this.contacts) {
         int i = c.body;
         double[] vp = add(this.v[i], cross(this.w[i], c.r));
         double vn = dot(vp, c.n);
         double[] vt = sub(vp, scale(c.n, vn));
         double tl = length(vt);
         if (tl > 1.0E-9) {
            double[] t = scale(vt, 1.0 / tl);
            double need = tl / this.weight(i, c.r, t);
            double allowed = c.mu * Math.abs(c.lambda) / h;
            this.impulse(i, c.r, scale(t, -Math.min(need, allowed)));
         }

         if (vn < 0.0) {
            this.impulse(i, c.r, scale(c.n, -vn * (1.0 + (vn < -0.08 ? c.bounce : 0.0)) / this.weight(i, c.r, c.n)));
         } else if (vn > 0.06) {
            this.impulse(i, c.r, scale(c.n, -(vn - 0.06) / this.weight(i, c.r, c.n)));
         }
      }

      for (int j : LIMBS) {
         if (!this.detached[j]) {
            double[] rel = sub(this.w[j], this.w[4]);
            double len = length(rel);
            if (!(len < 1.0E-9)) {
               double[] n = scale(rel, 1.0 / len);
               double rate = Math.min(1.0, (this.touching[j] ? 1.2 : 0.8) * h);
               double sum = dot(n, this.inverseInertia(j, n)) + dot(n, this.inverseInertia(4, n));
               double[] p = scale(n, len * rate / sum);
               this.w[j] = sub(this.w[j], this.inverseInertia(j, p));
               this.w[4] = add(this.w[4], this.inverseInertia(4, p));
            }
         }
      }
   }

   double motion() {
      double m = 0.0;

      for (int i = 0; i < 6; i++) {
         m = Math.max(m, length(this.v[i]) + length(this.w[i]) * 0.25);
      }

      return m;
   }

   void step(double t, double h, double[] bias, boolean lean, boolean settle) {
      double g = 0.08;
      if (lean) {
         this.impulse(4, this.offset(4, new double[]{0.0, 1.0, 0.0}), scale(bias, 0.012 * h / this.invMass[4]));
         this.v[0] = add(this.v[0], scale(bias, 0.012 * h));
      }

      for (int i = 0; i < 6; i++) {
         this.px[i] = this.x[i];
         this.pq[i] = this.q[i];
         this.pR[i] = this.R[i];
         this.v[i] = add(this.v[i], new double[]{0.0, -g * h, 0.0});
         double lin = (this.touching[i] ? 0.1 : 0.015) + this.fatigue * 2.0;
         double ang = (this.touching[i] ? 0.35 : 0.06) + this.fatigue * 2.5;
         if (this.terrain != null) {
            double[] wet = this.terrain.fluid(this.x[i][0], this.x[i][1], this.x[i][2]);
            this.soak[i] = wet == null ? 0.0 : wet[1];
            if (wet != null) {
               boolean lava = wet[0] == 2.0;
               double lift = g * h * wet[1] * (lava ? 1.1 : BUOY[i]);
               if (i == 4 && !lava) {
                  this.impulse(4, this.offset(4, new double[]{0.0, 5.5, this.buoyant}), new double[]{0.0, lift / this.invMass[4], 0.0});
                  this.v[i] = add(this.v[i], scale(this.drift, h * wet[1]));
               } else {
                  this.v[i] = add(this.v[i], new double[]{0.0, lift, 0.0});
               }

               lin += wet[1] * (wet[0] == 2.0 ? 4.0 : 2.5);
               ang += wet[1] * (wet[0] == 2.0 ? 3 : 2);
            }

            lin += this.stick[i] * 2.0;
            ang += this.stick[i] * 2.0;
         }

         if (settle) {
            lin = Math.max(lin, 2.5);
            ang = Math.max(ang, 3.0);
         }

         this.v[i] = scale(this.v[i], Math.max(0.0, 1.0 - lin * h));
         this.w[i] = scale(this.w[i], Math.max(0.0, 1.0 - ang * h));
         double speed = length(this.v[i]);
         double turn = length(this.w[i]);
         if (speed > 0.45) {
            this.v[i] = scale(this.v[i], 0.45 / speed);
         }

         if (turn > 1.2) {
            this.w[i] = scale(this.w[i], 1.2 / turn);
         }

         this.x[i] = add(this.x[i], scale(this.v[i], h));
         this.spin(i, scale(this.w[i], h));
         this.touching[i] = false;
      }

      this.contacts.clear();
      this.tone(t);
      this.steer();

      for (int i = 0; i < 6; i++) {
         if (this.holdTarget[i] != null) {
            double[] rp = this.offset(i, new double[]{0.0, 0.0, 0.0});
            double[] miss = sub(this.holdTarget[i], add(this.x[i], rp));
            double ml = length(miss);
            if (ml > 1.0E-9) {
               this.correct(i, rp, -1, null, scale(miss, 1.0 / ml), Math.min(ml * this.holdRate[i], 0.05));
            }
         }
      }

      for (int pass = 0; pass < 2; pass++) {
         this.joints();
         this.limits(t);
      }

      this.self();
      this.collide(t);

      for (int ix = 0; ix < 6; ix++) {
         double[] turnx = rotationVector(SurrenderRig.mul(this.R[ix], transpose(this.pR[ix])));
         double angle = length(turnx);
         if (angle > 0.08) {
            double[] limited = SurrenderRig.mul(axisAngle(scale(turnx, 0.08 / angle)), this.pR[ix]);
            this.q[ix] = SurrenderRig.quaternion(limited);
            this.R[ix] = SurrenderRig.matrix(this.q[ix]);
         }

         double[] moved = sub(this.x[ix], this.px[ix]);
         double distance = length(moved);
         if (distance > 0.05) {
            this.x[ix] = add(this.px[ix], scale(moved, 0.05 / distance));
         }
      }

      this.joints();

      for (int ix = 0; ix < 6; ix++) {
         this.v[ix] = scale(sub(this.x[ix], this.px[ix]), 1.0 / h);
         this.w[ix] = scale(rotationVector(SurrenderRig.mul(this.R[ix], transpose(this.pR[ix]))), 1.0 / h);
      }

      this.velocities(h);
   }

   void roll(double t) {
      if (this.impact >= 0 && this.mode != SurrenderRagdoll.Mode.COLLAPSE && !(t > this.impact + 14) && !(this.motion() > 0.02)) {
         double[] ex = column(this.R[4], 0);
         double[] ey = column(this.R[4], 1);
         if (!(Math.abs(ex[1]) < 0.78)) {
            double sign = (this.setup.clearBack() >= 0.9 ? 1 : -1) * -Math.signum(ex[1]);
            this.w[4] = add(this.w[4], scale(ey, sign * 0.006 / 5.0));
         }
      }
   }

   SurrenderRagdoll.Track run() {
      int ticks = this.length();
      SurrenderPose[] frames = new SurrenderPose[ticks * 4 + 1];
      frames[0] = this.frame(0.0);

      for (int tick = 1; tick <= ticks; tick++) {
         if (!this.asleep) {
            this.advance(frames, (tick - 1) * 4);
            frames[tick * 4] = this.frame(tick);
         } else {
            this.clock = tick;

            for (int s = 0; s < 4; s++) {
               frames[(tick - 1) * 4 + s + 1] = frames[(tick - 1) * 4 + s];
            }

            if (this.settled < 0) {
               this.settled = tick;
            }
         }
      }

      if (this.impact < 0) {
         this.impact = ticks;
      }

      if (this.settled < 0) {
         this.settled = ticks;
      }

      return new SurrenderRagdoll.Track(frames, this.impact, this.settled, this.lowest);
   }

   SurrenderPose live() {
      if (this.asleep) {
         this.clock++;
         return null;
      } else {
         this.advance(null, 0);
         return this.frame(this.clock);
      }
   }

   void advance(SurrenderPose[] frames, int base) {
      int tick = ++this.clock;
      double h = 0.05;
      boolean touched = false;

      for (int s = 0; s < 4; s++) {
         for (int k = 0; k < 5; k++) {
            double t = tick - 1 + (s + (k + 1.0) / 5.0) / 4.0;
            boolean lean = this.impact < 0 && this.push.leaning() && t > this.push.delay() && t < this.push.delay() + 14.0 && this.upright() > 0.3;
            this.step(t, h, this.bias, lean, this.calm > 10);
            this.pinned();
            this.roll(t);

            for (int i = 0; i < 6; i++) {
               if (this.touching[i]) {
                  touched = true;
                  this.lastTouch[i] = tick;
               }
            }

            double now = this.motion();
            int ref = Math.max(this.impact, this.woke);
            this.calm = this.impact >= 0 && now < 0.008 ? this.calm + 1 : 0;
            if (this.impact >= 0 && t > ref + 4 && now < 0.04) {
               this.fatigue = Math.min(1.0, this.fatigue + h / 8.0);
            } else if (this.impact >= 0 && t > ref + 8 && now < 0.15) {
               this.fatigue = Math.min(1.0, this.fatigue + h / 16.0);
            } else if (now > 0.25) {
               this.fatigue = Math.max(0.0, this.fatigue - h / 4.0);
            }
         }

         if (s < 3) {
            SurrenderPose pose = this.frame(tick - 1 + (s + 1.0) / 4.0);
            if (frames != null) {
               frames[base + s + 1] = pose;
            }
         }
      }

      boolean held = this.drive != null
         || this.soak[4] > 0.3 && tick < 300
         || !this.supported(tick)
         || tick < Math.max(this.impact, this.woke) + 120 && this.penetrating();

      for (double[] target : this.holdTarget) {
         held |= target != null;
      }

      if (!held
         && (
            this.calm >= 20
               || this.fatigue > 0.95 && this.motion() < 0.02
               || this.impact >= 0 && tick > Math.max(this.impact, this.woke) + 20 && this.motion() < 0.03
         )) {
         this.asleep = true;
      }

      if (this.terrain != null && this.terrain.gy(this.x[4][1]) < this.terrain.sy - this.terrain.below - 2) {
         this.asleep = true;
      }

      double low = Double.POSITIVE_INFINITY;
      boolean torsoDown = false;

      for (double[] local : this.samples[4]) {
         double[] p = this.point(4, local);
         double gap = p[1] - this.floorAt(p[0], p[1], p[2]);
         low = Math.min(low, gap);
         if (local[1] < 6.0 && gap < 0.07) {
            torsoDown = true;
         }
      }

      for (double[] localx : this.samples[0]) {
         double[] p = this.point(0, localx);
         if (p[1] - this.floorAt(p[0], p[1], p[2]) < 0.05) {
            torsoDown = true;
         }
      }

      this.lowest = Math.min(this.lowest, low);
      if (this.impact < 0 && torsoDown && touched) {
         this.impact = tick;
      }

      this.propped = this.impact < 0 && touched && tick > 4 && this.motion() < 0.05 ? this.propped + 1 : 0;
      if (this.propped >= 4) {
         this.impact = tick - 3;
      }

      if (this.impact < 0 || !(this.motion() < 0.012) || held) {
         this.quiet = 0;
      } else if (++this.quiet >= 3 && this.settled < 0) {
         this.settled = tick;
         this.asleep = true;
      }
   }

   boolean penetrating() {
      if (this.terrain == null) {
         return false;
      } else {
         for (int i = 0; i < 6; i++) {
            for (int s = 0; s < this.samples[i].length; s++) {
               if (!(this.embedded[i][s] > 0.0)) {
                  double[] p = this.point(i, this.samples[i][s]);
                  if (this.terrain.contact(p, p, 0.0, this.hit) && this.hit.depth > 0.04) {
                     return true;
                  }
               }
            }
         }

         List<double[]> features = new ArrayList<>();

         for (int i = 0; i < 6; i++) {
            double[] min = new double[]{Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY};
            double[] max = new double[]{Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};

            for (int sx = 0; sx < 8; sx++) {
               double[] p = this.point(i, this.samples[i][sx]);

               for (int k = 0; k < 3; k++) {
                  min[k] = Math.min(min[k], p[k]);
                  max[k] = Math.max(max[k], p[k]);
               }
            }

            features.clear();
            this.terrain.corners(min, max, features);
            double[] inv = transpose(this.R[i]);
            double[] origin = this.pivot(i);
            double[] b = SurrenderRig.box(i, this.slim);

            for (double[] f : features) {
               double[] l = scale(apply(inv, sub(f, origin)), 17.066666666666666);
               double depth = Math.min(Math.min(Math.min(l[0] - b[0], b[3] - l[0]), Math.min(l[1] - b[1], b[4] - l[1])), Math.min(l[2] - b[2], b[5] - l[2]));
               if (depth * 0.05859375 > 0.04) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   boolean supported(int tick) {
      boolean group = false;

      for (int i = 0; i < 6; i++) {
         if (!this.detached[i] && (tick - this.lastTouch[i] <= 3 || this.soak[i] > 0.3)) {
            group = true;
         }
      }

      if (!group) {
         return false;
      } else {
         for (int ix = 0; ix < 6; ix++) {
            if (this.detached[ix] && tick - this.lastTouch[ix] > 3 && this.soak[ix] <= 0.3) {
               return false;
            }
         }

         return true;
      }
   }

   String save() {
      ByteArrayOutputStream out = new ByteArrayOutputStream(1200);
      DataOutputStream data = new DataOutputStream(out);

      try {
         data.writeByte(3);
         data.writeInt(this.clock);
         data.writeInt(this.impact);
         data.writeInt(this.settled);
         data.writeInt(this.woke);
         data.writeInt(this.calm);
         data.writeInt(this.quiet);
         data.writeInt(this.propped);
         data.writeInt(this.salt);
         int flags = this.asleep ? 1 : 0;

         for (int i = 0; i < 6; i++) {
            if (this.detached[i]) {
               flags |= 1 << 1 + i;
            }

            if (this.touching[i]) {
               flags |= 1 << 7 + i;
            }
         }

         if (this.buckling[0]) {
            flags |= 8192;
         }

         if (this.buckling[1]) {
            flags |= 16384;
         }

         data.writeInt(flags);

         for (int i = 0; i < 6; i++) {
            data.writeInt(this.lastTouch[i]);
         }

         data.writeDouble(this.fatigue);
         data.writeDouble(this.lowest);
         data.writeDouble(this.shown);
         data.writeDouble(this.driveRate);

         for (int i = 0; i < 6; i++) {
            for (int k = 0; k < 3; k++) {
               data.writeDouble(this.x[i][k]);
            }

            for (int k = 0; k < 4; k++) {
               data.writeDouble(this.q[i][k]);
            }

            for (int k = 0; k < 3; k++) {
               data.writeDouble(this.v[i][k]);
            }

            for (int k = 0; k < 3; k++) {
               data.writeDouble(this.w[i][k]);
            }

            data.writeDouble(this.twistNow[i]);
            data.writeBoolean(this.holdTarget[i] != null);
            if (this.holdTarget[i] != null) {
               for (int k = 0; k < 3; k++) {
                  data.writeDouble(this.holdTarget[i][k]);
               }

               data.writeDouble(this.holdRate[i]);
            }
         }

         for (int k = 0; k < 2; k++) {
            data.writeInt(this.bound[k]);
            data.writeBoolean(this.track[k] != null);
            if (this.track[k] != null) {
               data.writeDouble(this.track[k][0]);
               data.writeDouble(this.track[k][1]);
            }

            data.writeDouble(this.feet[k][0]);
            data.writeDouble(this.feet[k][1]);
         }

         data.writeBoolean(this.shownHead != null);
         if (this.shownHead != null) {
            for (int k = 0; k < 9; k++) {
               data.writeDouble(this.shownHead[k]);
            }
         }

         int count = 0;

         for (int i = 0; i < 6; i++) {
            for (double e : this.embedded[i]) {
               if (e > 0.0) {
                  count++;
               }
            }
         }

         data.writeShort(count);

         for (int i = 0; i < 6; i++) {
            for (int s = 0; s < this.embedded[i].length; s++) {
               if (this.embedded[i][s] > 0.0) {
                  data.writeByte(i);
                  data.writeByte(s);
                  data.writeDouble(this.embedded[i][s]);
               }
            }
         }

         data.writeBoolean(this.drive != null);
         if (this.drive != null) {
            for (int i = 0; i < 6; i++) {
               for (int k = 0; k < 9; k++) {
                  data.writeDouble(this.drive[i][k]);
               }
            }
         }

         data.writeBoolean(this.driveCenter != null);
         if (this.driveCenter != null) {
            for (int k = 0; k < 3; k++) {
               data.writeDouble(this.driveCenter[k]);
            }
         }
      } catch (IOException var11) {
         throw new IllegalStateException(var11);
      }

      return Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
   }

   boolean load(String text, double weight) {
      if (text != null && !text.isEmpty() && text.length() <= 4000 && Double.isFinite(weight)) {
         double k = Math.max(0.0, Math.min(1.0, weight));

         try {
            DataInputStream data = new DataInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(text)));
            if (data.readByte() != 3) {
               return false;
            } else {
               int rClock = data.readInt();
               int rImpact = data.readInt();
               int rSettled = data.readInt();
               int rWoke = data.readInt();
               int rCalm = data.readInt();
               int rQuiet = data.readInt();
               int rPropped = data.readInt();
               int rSalt = data.readInt();
               int flags = data.readInt();
               int[] rTouch = new int[6];

               for (int i = 0; i < 6; i++) {
                  rTouch[i] = data.readInt();
               }

               double rFatigue = data.readDouble();
               double rLowest = data.readDouble();
               double rShown = data.readDouble();
               double rDriveRate = data.readDouble();
               if (Double.isFinite(rFatigue)
                  && !(rFatigue < 0.0)
                  && !(rFatigue > 1.0)
                  && !Double.isNaN(rLowest)
                  && rLowest != Double.NEGATIVE_INFINITY
                  && Double.isFinite(rShown)
                  && Double.isFinite(rDriveRate)
                  && !(rDriveRate < 0.0)
                  && !(rDriveRate > 1.0)) {
                  double[][] rx = new double[6][3];
                  double[][] rq = new double[6][4];
                  double[][] rv = new double[6][3];
                  double[][] rw = new double[6][3];
                  double[][] rh = new double[6][];
                  double[] rt = new double[6];
                  double[] rr = new double[6];

                  for (int i = 0; i < 6; i++) {
                     for (int j = 0; j < 3; j++) {
                        rx[i][j] = data.readDouble();
                     }

                     for (int j = 0; j < 4; j++) {
                        rq[i][j] = data.readDouble();
                     }

                     for (int j = 0; j < 3; j++) {
                        rv[i][j] = data.readDouble();
                     }

                     for (int j = 0; j < 3; j++) {
                        rw[i][j] = data.readDouble();
                     }

                     rt[i] = data.readDouble();
                     if (data.readBoolean()) {
                        rh[i] = new double[]{data.readDouble(), data.readDouble(), data.readDouble()};
                        rr[i] = data.readDouble();
                     }

                     for (int j = 0; j < 3; j++) {
                        if (!Double.isFinite(rx[i][j]) || !Double.isFinite(rv[i][j]) || !Double.isFinite(rw[i][j])) {
                           return false;
                        }
                     }

                     if (!finite(rq[i]) || !Double.isFinite(rt[i]) || !finite(rh[i]) || !Double.isFinite(rr[i]) || rr[i] < 0.0 || rr[i] > 1.0) {
                        return false;
                     }

                     double norm = rq[i][0] * rq[i][0] + rq[i][1] * rq[i][1] + rq[i][2] * rq[i][2] + rq[i][3] * rq[i][3];
                     if (Math.abs(norm - 1.0) > 1.0E-6) {
                        return false;
                     }
                  }

                  int[] rBound = new int[2];
                  double[][] rTrack = new double[2][];
                  double[][] rFeet = new double[2][];

                  for (int jx = 0; jx < 2; jx++) {
                     rBound[jx] = data.readInt();
                     if (data.readBoolean()) {
                        rTrack[jx] = new double[]{data.readDouble(), data.readDouble()};
                     }

                     rFeet[jx] = new double[]{data.readDouble(), data.readDouble()};
                     if (!finite(rTrack[jx]) || !finite(rFeet[jx])) {
                        return false;
                     }
                  }

                  double[] rHead = null;
                  if (data.readBoolean()) {
                     rHead = new double[9];

                     for (int jx = 0; jx < 9; jx++) {
                        rHead[jx] = data.readDouble();
                     }

                     if (!finite(rHead)) {
                        return false;
                     }
                  }

                  int count = data.readShort();
                  int maxEmbedded = 0;

                  for (double[] values : this.embedded) {
                     maxEmbedded += values.length;
                  }

                  if (count >= 0 && count <= maxEmbedded) {
                     int[][] rEmbed = new int[count][2];
                     double[] rEmbedValue = new double[count];

                     for (int n = 0; n < count; n++) {
                        rEmbed[n][0] = data.readByte();
                        rEmbed[n][1] = data.readByte();
                        rEmbedValue[n] = data.readDouble();
                        if (!Double.isFinite(rEmbedValue[n]) || rEmbedValue[n] < 0.0) {
                           return false;
                        }
                     }

                     double[][] rDrive = null;
                     if (data.readBoolean()) {
                        rDrive = new double[6][9];

                        for (int i = 0; i < 6; i++) {
                           for (int jx = 0; jx < 9; jx++) {
                              rDrive[i][jx] = data.readDouble();
                           }
                        }

                        for (double[] rotation : rDrive) {
                           if (!finite(rotation)) {
                              return false;
                           }
                        }
                     }

                     double[] rDriveCenter = null;
                     if (data.readBoolean()) {
                        rDriveCenter = new double[]{data.readDouble(), data.readDouble(), data.readDouble()};
                     }

                     if (finite(rDriveCenter) && data.available() == 0) {
                        boolean exact = k >= 1.0;

                        for (int i = 0; i < 6; i++) {
                           double kk = !exact && !(length(sub(rx[i], this.x[i])) > 1.5) ? k : 1.0;
                           if (kk >= 1.0) {
                              this.x[i] = rx[i];
                              this.q[i] = rq[i];
                              this.v[i] = rv[i];
                              this.w[i] = rw[i];
                           } else {
                              this.x[i] = add(this.x[i], scale(sub(rx[i], this.x[i]), kk));
                              double[] a = this.q[i];
                              double[] b = rq[i];
                              double sign = a[0] * b[0] + a[1] * b[1] + a[2] * b[2] + a[3] * b[3] < 0.0 ? -1.0 : 1.0;
                              double[] m = new double[4];

                              for (int jx = 0; jx < 4; jx++) {
                                 m[jx] = a[jx] + (b[jx] * sign - a[jx]) * kk;
                              }

                              double len = Math.sqrt(m[0] * m[0] + m[1] * m[1] + m[2] * m[2] + m[3] * m[3]);
                              if (len > 1.0E-9) {
                                 for (int jx = 0; jx < 4; jx++) {
                                    m[jx] /= len;
                                 }
                              }

                              this.q[i] = len > 1.0E-9 ? m : this.q[i];
                              this.v[i] = add(this.v[i], scale(sub(rv[i], this.v[i]), kk));
                              this.w[i] = add(this.w[i], scale(sub(rw[i], this.w[i]), kk));
                           }

                           this.R[i] = SurrenderRig.matrix(this.q[i]);
                           if ((flags & 1 << 1 + i) != 0) {
                              this.detached[i] = true;
                           }
                        }

                        if (k >= 0.5) {
                           this.clock = rClock;
                           this.impact = rImpact;
                           this.settled = rSettled;
                           this.woke = rWoke;
                           this.calm = rCalm;
                           this.quiet = rQuiet;
                           this.propped = rPropped;
                           this.salt = rSalt;
                           this.fatigue = rFatigue;
                           this.lowest = rLowest;
                           this.driveRate = rDriveRate;
                           this.drive = rDrive;
                           this.driveCenter = rDriveCenter;

                           for (int i = 0; i < 6; i++) {
                              this.twistNow[i] = rt[i];
                              this.holdTarget[i] = rh[i];
                              this.holdRate[i] = rr[i];
                              this.touching[i] = (flags & 1 << 7 + i) != 0;
                              this.lastTouch[i] = rTouch[i];
                              Arrays.fill(this.embedded[i], 0.0);
                           }

                           for (int nx = 0; nx < count; nx++) {
                              if (rEmbed[nx][0] >= 0 && rEmbed[nx][0] < 6 && rEmbed[nx][1] >= 0 && rEmbed[nx][1] < this.embedded[rEmbed[nx][0]].length) {
                                 this.embedded[rEmbed[nx][0]][rEmbed[nx][1]] = rEmbedValue[nx];
                              }
                           }

                           this.buckling[0] = (flags & 8192) != 0;
                           this.buckling[1] = (flags & 16384) != 0;

                           for (int jx = 0; jx < 2; jx++) {
                              this.bound[jx] = rBound[jx];
                              this.track[jx] = rTrack[jx];
                              this.feet[jx] = rFeet[jx];
                           }

                           this.asleep = (flags & 1) != 0;
                           if (exact) {
                              this.shown = rShown;
                              this.shownHead = rHead;
                           }
                        } else {
                           this.clock = Math.max(this.clock, rClock);
                           this.fatigue = this.fatigue + (rFatigue - this.fatigue) * k;
                        }

                        return true;
                     } else {
                        return false;
                     }
                  } else {
                     return false;
                  }
               } else {
                  return false;
               }
            }
         } catch (IOException | RuntimeException var54) {
            return false;
         }
      } else {
         return false;
      }
   }

   void push(int part, double[] at, double[] impulse) {
      if (part < 0 || part >= 6) {
         part = this.nearest(at);
      }

      boolean alone = this.detached[part];
      boolean resting = this.asleep;

      for (int i = 0; i < 6; i++) {
         boolean group = alone ? i == part : !this.detached[i];
         if (group) {
            this.pin[i] = null;
         } else if (resting && this.pin[i] == null) {
            this.pin[i] = new double[][]{(double[])this.x[i].clone(), (double[])this.q[i].clone(), (double[])this.R[i].clone()};
         }
      }

      double total = 0.0;

      for (int ix = 0; ix < 6; ix++) {
         if (alone ? ix == part : !this.detached[ix]) {
            total += MASS[ix];
         }
      }

      double share = alone ? 1.0 : Math.max(0.15, Math.min(0.6, MASS[part] / total * 2.5));
      if (!alone) {
         for (int ixx = 0; ixx < 6; ixx++) {
            if (!this.detached[ixx]) {
               this.v[ixx] = add(this.v[ixx], scale(impulse, 1.0 - share));
            }
         }
      }

      double[] r = sub(at, this.x[part]);
      if (length(r) > 0.6) {
         r = scale(normalized(r), 0.6);
      }

      this.impulse(part, r, scale(impulse, share * total));
      this.wake();
   }

   int nearest(double[] at) {
      int best = 4;
      double near = Double.POSITIVE_INFINITY;

      for (int i = 0; i < 6; i++) {
         double d = length(sub(this.x[i], at));
         if (d < near) {
            near = d;
            best = i;
         }
      }

      return best;
   }

   void shift(double[] delta) {
      for (int i = 0; i < 6; i++) {
         this.x[i] = sub(this.x[i], delta);
         if (this.px[i] != null) {
            this.px[i] = sub(this.px[i], delta);
         }

         if (this.holdTarget[i] != null) {
            this.holdTarget[i] = sub(this.holdTarget[i], delta);
         }

         if (this.pin[i] != null) {
            this.pin[i][0] = sub(this.pin[i][0], delta);
         }
      }

      for (int k = 0; k < 2; k++) {
         this.feet[k] = new double[]{this.feet[k][0] - delta[0], this.feet[k][1] - delta[2]};
         if (this.track[k] != null) {
            this.track[k] = new double[]{this.track[k][0] - delta[0], this.track[k][1] - delta[2]};
         }
      }

      if (this.driveCenter != null) {
         this.driveCenter = sub(this.driveCenter, delta);
      }

      this.base = this.base - delta[1];
   }

   void drive(SurrenderPose target, double strength) {
      if (target != null && strength > 0.0) {
         SurrenderPose.Root targetRoot = SurrenderRagdoll.base(target, this.slim);
         double[] rot = SurrenderRagdoll.rootRotation(targetRoot);
         this.drive = new double[6][];

         for (int i = 0; i < 6; i++) {
            this.drive[i] = basis(rot, target.joint(i));
         }

         double[] pivotBody = pivot(targetRoot, target.joint(4));
         this.driveCenter = add(pivotBody, apply(this.drive[4], scale(this.center[4], 0.05859375)));
         this.driveRate = Math.min(1.0, strength);
         this.wake();
      } else {
         this.drive = null;
         this.driveCenter = null;
         this.driveRate = 0.0;
      }
   }

   void steer() {
      if (this.drive != null && !(this.driveRate <= 0.0)) {
         double rate = 1.0 - StrictMath.pow(1.0 - Math.min(0.95, this.driveRate), 0.05);

         for (int j : LIMBS) {
            if (!this.detached[j]) {
               double[] goal = SurrenderRig.mul(this.R[4], SurrenderRig.mul(transpose(this.drive[4]), this.drive[j]));
               this.turn(4, j, scale(rotationVector(SurrenderRig.mul(goal, transpose(this.R[j]))), rate));
            }
         }

         this.turn(-1, 4, scale(rotationVector(SurrenderRig.mul(this.drive[4], transpose(this.R[4]))), rate * 0.6));
         double[] miss = sub(this.driveCenter, this.x[4]);
         double ml = length(miss);
         if (ml > 1.0E-9) {
            this.correct(4, new double[]{0.0, 0.0, 0.0}, -1, null, scale(miss, 1.0 / ml), Math.min(ml * rate * 0.6, 0.02));
         }
      }
   }

   BodyRig.Joint joint(double[] pivotBody, double[] basisBody) {
      BodyMesh.Point model = SurrenderRig.toModel(SurrenderRig.rootFrame(this.root).inverse(new BodyMesh.Point(pivotBody[0], pivotBody[1], pivotBody[2])));
      double[] m = SurrenderRig.mul(D, SurrenderRig.mul(transpose(this.rootRot), basisBody));
      return SurrenderRig.joint(model, m);
   }

   SurrenderPose frame(double tick) {
      BodyRig.Joint[] joints = new BodyRig.Joint[6];

      for (int i = 0; i < 6; i++) {
         double[] basis = this.R[i];
         if (i == 0) {
            if (this.shownHead != null && tick > 0.0) {
               double turn = SurrenderRig.angleBetween(this.shownHead, basis);
               if (turn > 0.6) {
                  basis = SurrenderRig.slerp(this.shownHead, basis, 0.6 / turn);
               }
            }

            this.shownHead = basis;
         }

         joints[i] = this.joint(this.pivot(i), basis);
      }

      if (tick == 0.0) {
         for (int i = 0; i < 6; i++) {
            BodyRig.Joint original = this.start.joint(i);
            BodyRig.Joint made = joints[i];
            if (Math.abs(original.x() - made.x()) < 1.0E-6
               && Math.abs(original.y() - made.y()) < 1.0E-6
               && Math.abs(original.z() - made.z()) < 1.0E-6
               && SurrenderRig.angleBetween(SurrenderRig.rotation(original), SurrenderRig.rotation(made)) < 1.0E-6) {
               joints[i] = original;
            }
         }
      }

      SurrenderPose.Camera c = this.start.camera();
      double s = smooth(tick / 14.0);
      double[] neck = this.pivot(4);
      double[] head = this.point(0, new double[]{0.0, -4.0, 0.0});
      double[] middle = scale(add(neck, head), 0.5);
      SurrenderPose.Camera camera = new SurrenderPose.Camera(
         c.distance() + 0.45 * s,
         c.yaw(),
         c.pitch() + 0.2 * s,
         c.x() + (middle[0] - c.x()) * s * 0.6,
         c.y() + (Math.max(0.35, middle[1] + 0.25) - c.y()) * s,
         c.z() + (middle[2] - c.z()) * s * 0.6
      );
      SurrenderPose pose = new SurrenderPose(joints, this.root, this.start.left(), this.start.right(), camera);
      if (tick == 0.0) {
         return pose;
      } else {
         double lift = 0.0;
         double[] hip = scale(add(this.pivot(2), this.pivot(3)), 0.5);
         double home = this.floorAt(hip[0], hip[1], hip[2]);

         for (int part = 0; part < 6; part++) {
            double[] box = SurrenderRagdoll.BOXES[part];
            double grow = part == 0 ? 0.45 : 0.0;
            BodyMesh.Frame frame = SurrenderRig.partFrame(this.root, joints[part]);

            for (int ix = 0; ix < 8; ix++) {
               BodyMesh.Point corner = frame.apply(
                  new BodyMesh.Point(
                     ((ix & 1) == 0 ? box[0] - grow : box[3] + grow) / 16.0,
                     ((ix & 2) == 0 ? box[1] - grow : box[4] + grow) / 16.0,
                     ((ix & 4) == 0 ? box[2] - grow : box[5] + grow) / 16.0
                  )
               );
               double level = this.floorAt(corner.x(), corner.y(), corner.z());
               if (this.terrain != null) {
                  if (corner.y() >= level || !this.terrain.solid(corner.x(), corner.y(), corner.z())) {
                     level = Math.min(level, corner.y());
                  }
               } else if (level - home > 0.55 || corner.y() < level && this.ground.inset(corner.x(), corner.z()) < level - corner.y()) {
                  level = Math.min(level, home);
               }

               double gap = corner.y() - level;
               boolean sole = (part == 2 || part == 3) && (ix & 2) != 0 && gap > -0.04;
               if (gap > -0.14 && !sole) {
                  lift = Math.max(lift, -gap);
               }
            }
         }

         this.shown = Math.max(this.shown - 0.035, Math.min(this.shown + 0.035, lift));
         return this.shown > 0.0 ? pose.withRoot(this.root.moved(0.0, this.shown, 0.0)) : pose;
      }
   }

   static double[] rotationVector(double[] m) {
      double[] qq = SurrenderRig.quaternion(m);
      if (qq[0] < 0.0) {
         for (int i = 0; i < 4; i++) {
            qq[i] = -qq[i];
         }
      }

      double s = Math.sqrt(qq[1] * qq[1] + qq[2] * qq[2] + qq[3] * qq[3]);
      if (s < 1.0E-12) {
         return new double[]{0.0, 0.0, 0.0};
      } else {
         double angle = 2.0 * StrictMath.atan2(s, qq[0]);
         return new double[]{qq[1] / s * angle, qq[2] / s * angle, qq[3] / s * angle};
      }
   }

   static double[] axisAngle(double[] phi) {
      double angle = length(phi);
      if (angle < 1.0E-12) {
         return new double[]{1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0};
      } else {
         double kx = phi[0] / angle;
         double ky = phi[1] / angle;
         double kz = phi[2] / angle;
         double c = StrictMath.cos(angle);
         double s = StrictMath.sin(angle);
         double t = 1.0 - c;
         return new double[]{
            c + kx * kx * t,
            kx * ky * t - kz * s,
            kx * kz * t + ky * s,
            ky * kx * t + kz * s,
            c + ky * ky * t,
            ky * kz * t - kx * s,
            kz * kx * t - ky * s,
            kz * ky * t + kx * s,
            c + kz * kz * t
         };
      }
   }

   static double clamp(double c) {
      return Math.max(-1.0, Math.min(1.0, c));
   }

   private static boolean finite(double[] values) {
      if (values != null) {
         for (double value : values) {
            if (!Double.isFinite(value)) {
               return false;
            }
         }
      }

      return true;
   }

   static double[] transpose(double[] m) {
      return new double[]{m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]};
   }

   static double[] column(double[] m, int c) {
      return new double[]{m[c], m[3 + c], m[6 + c]};
   }

   static double[] apply(double[] m, double[] v) {
      return new double[]{m[0] * v[0] + m[1] * v[1] + m[2] * v[2], m[3] * v[0] + m[4] * v[1] + m[5] * v[2], m[6] * v[0] + m[7] * v[1] + m[8] * v[2]};
   }

   static double[] applyT(double[] m, double[] v) {
      return new double[]{m[0] * v[0] + m[3] * v[1] + m[6] * v[2], m[1] * v[0] + m[4] * v[1] + m[7] * v[2], m[2] * v[0] + m[5] * v[1] + m[8] * v[2]};
   }

   static double dot(double[] a, double[] b) {
      return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
   }

   static double[] cross(double[] a, double[] b) {
      return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
   }

   static double[] sub(double[] a, double[] b) {
      return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
   }

   static double[] add(double[] a, double[] b) {
      return new double[]{a[0] + b[0], a[1] + b[1], a[2] + b[2]};
   }

   static double[] scale(double[] a, double k) {
      return new double[]{a[0] * k, a[1] * k, a[2] * k};
   }

   static double length(double[] a) {
      return Math.sqrt(dot(a, a));
   }

   static double[] normalized(double[] a) {
      double l = length(a);
      return l < 1.0E-12 ? new double[]{0.0, 0.0, 0.0} : scale(a, 1.0 / l);
   }

   static double[] minimal(double[] u, double[] v) {
      double[] k = cross(u, v);
      double c = dot(u, v);
      if (c < -0.999999) {
         double[] axis = Math.abs(u[0]) < 0.9 ? normalized(cross(u, new double[]{1.0, 0.0, 0.0})) : normalized(cross(u, new double[]{0.0, 1.0, 0.0}));
         double[] K = new double[]{0.0, -axis[2], axis[1], axis[2], 0.0, -axis[0], -axis[1], axis[0], 0.0};
         double[] K2 = SurrenderRig.mul(K, K);
         double[] out = new double[9];

         for (int i = 0; i < 9; i++) {
            out[i] = (i % 4 == 0 ? 1 : 0) + 2.0 * K2[i];
         }

         return out;
      } else {
         double[] K = new double[]{0.0, -k[2], k[1], k[2], 0.0, -k[0], -k[1], k[0], 0.0};
         double[] K2 = SurrenderRig.mul(K, K);
         double f = 1.0 / (1.0 + c);
         double[] out = new double[9];

         for (int i = 0; i < 9; i++) {
            out[i] = (i % 4 == 0 ? 1 : 0) + K[i] + K2[i] * f;
         }

         return out;
      }
   }

   static double smooth(double x) {
      double t = Math.max(0.0, Math.min(1.0, x));
      return t * t * (3.0 - 2.0 * t);
   }

   static final class Contact {
      final int body;
      final double[] r;
      final double[] n;
      final double lambda;
      final double mu;
      final double bounce;

      Contact(int body, double[] r, double[] n, double lambda, double mu) {
         this(body, r, n, lambda, mu, 0.0);
      }

      Contact(int body, double[] r, double[] n, double lambda, double mu, double bounce) {
         this.body = body;
         this.r = r;
         this.n = n;
         this.lambda = lambda;
         this.mu = mu;
         this.bounce = bounce;
      }
   }
}
