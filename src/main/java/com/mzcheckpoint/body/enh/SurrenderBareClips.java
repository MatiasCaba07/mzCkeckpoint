/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class SurrenderBareClips {
   public static final String WALL = "bare.wall";
   public static final String LEDGE = "bare.ledge";
   public static final String GROUND = "bare.ground";
   public static final String FLOOR = "bare.floor";
   public static final String LADDER = "bare.ladder";
   public static final String DROWN = "bare.drown";
   public static final double KNEEL_LEGS = 1.48;
   public static final SurrenderClip WALL_CLIP = new SurrenderBareClips.Wall();
   public static final SurrenderClip LEDGE_CLIP = new SurrenderBareClips.Ledge();
   public static final SurrenderClip GROUND_CLIP = new SurrenderBareClips.Ground();
   public static final SurrenderClip FLOOR_CLIP = new SurrenderBareClips.Floor();
   public static final SurrenderClip LADDER_CLIP = new SurrenderBareClips.Ladder();
   public static final SurrenderClip DROWN_CLIP = new SurrenderDrown();

   private SurrenderBareClips() {
   }

   static void register() {
      SurrenderClips.register(WALL_CLIP);
      SurrenderClips.register(LEDGE_CLIP);
      SurrenderClips.register(GROUND_CLIP);
      SurrenderClips.register(FLOOR_CLIP);
      SurrenderClips.register(LADDER_CLIP);
      SurrenderClips.register(DROWN_CLIP);
   }

   static double side(SurrenderSetup s) {
      return s.sideSign();
   }

   static void sway(SurrenderRig.Body b, SurrenderStrikes.Context c, SurrenderPose.Root base) {
      long seed = c.setup.seed();
      double daze = c.daze;
      double t = c.t;
      double shift = Math.sin(t * Math.PI * 2.0 / 96.0) * 0.016 * c.ready + SurrenderCurves.noise(seed ^ 3L, t, 40.0) * 0.01;
      b.root(
         new SurrenderPose.Root(
            base.x() + shift,
            base.y(),
            base.z(),
            base.pitch() + SurrenderCurves.noise(seed ^ 5L, t, 11.0) * 0.022 * daze,
            base.yaw() + SurrenderCurves.noise(seed ^ 7L, t, 60.0) * 0.012,
            base.roll() + SurrenderCurves.noise(seed ^ 9L, t, 13.0) * 0.03 * daze,
            base.ground()
         )
      );
      c.headYaw = c.headYaw + (SurrenderCurves.noise(seed ^ 11L, t, 17.0) * 0.06 * daze + SurrenderCurves.noise(seed ^ 13L, t, 45.0) * 0.03);
      c.headRoll = c.headRoll + SurrenderCurves.noise(seed ^ 15L, t, 15.0) * 0.07 * daze;
      c.spineRoll = c.spineRoll + (SurrenderCurves.noise(seed ^ 17L, t, 19.0) * 0.02 * daze - shift * 0.4);
      c.headPitch = c.headPitch + (0.1 * daze + SurrenderCurves.noise(seed ^ 19L, t, 23.0) * 0.015);
   }

   static void limp(SurrenderRig.Body b, boolean left, SurrenderStrikes.Context c) {
      double s = left ? 1.0 : -1.0;
      double swing = SurrenderCurves.noise(c.setup.seed() ^ (left ? 31 : 37), c.t, 20.0) * 0.04;
      BodyMesh.Point shoulder = b.shoulder(left);
      double reach = 0.5859375;
      double angle = 0.12 * c.ready + 1.2 * SurrenderCurves.smooth((1.05 - shoulder.y()) / 0.65) + swing;
      b.reach(left, shoulder.add(new BodyMesh.Point(-s * 0.05 * c.ready, -reach * Math.cos(angle), reach * Math.sin(angle))), 0.0);
   }

   static BodyMesh.Point lift(BodyMesh.Point rest, BodyMesh.Point target, double amount, BodyMesh.Point bulge) {
      double x = SurrenderCurves.smooth(amount);
      BodyMesh.Point straight = rest.add(target.subtract(rest).scale(x));
      return straight.add(bulge.scale(Math.sin(Math.PI * x)));
   }

   static BodyMesh.Point hanging(SurrenderRig.Body b, boolean left) {
      BodyMesh.Point shoulder = b.shoulder(left);
      return shoulder.add(new BodyMesh.Point((left ? 1 : -1) * 0.02, -0.5683594F, 0.03));
   }

   static BodyMesh.Point planted(SurrenderRig.Body b, boolean left, BodyMesh.Point preferred) {
      double reach = 0.5859375;
      double side = left ? 1.0 : -1.0;
      BodyMesh.Point shoulder = b.shoulder(left);
      BodyMesh.Point floor = b.press(left, new BodyMesh.Point(0.0, 0.0, 0.0), new BodyMesh.Point(0.0, 1.0, 0.0), preferred);
      double w = SurrenderCurves.smooth((reach * 0.9 - shoulder.y()) / (reach * 0.14));
      BodyMesh.Point hover = shoulder.add(new BodyMesh.Point(side * 0.06, -reach * Math.cos(0.62), reach * Math.sin(0.62)));
      return hover.add(floor.subtract(hover).scale(w));
   }

   static void kneel(SurrenderRig.Body b, double amount, double sag) {
      kneel(b, amount, sag, 1.48);
   }

   static void kneel(SurrenderRig.Body b, double amount, double sag, double legs) {
      double k = SurrenderCurves.smooth(amount);
      b.leg(true, legs * k + 0.04 * sag, 0.0, -0.05 - 0.04 * k).leg(false, legs * k + 0.06 * sag, 0.0, 0.05 + 0.04 * k);
      b.groundLegs();
   }

   static final class Floor extends SurrenderStrikes {
      Floor() {
         super("bare.floor");
      }

      static double floor(boolean slim) {
         return -SurrenderRig.lowest(
            new SurrenderPose.Root(0.0, 0.0, -1.05, Math.PI / 2, 0.0, 0.0, false),
            BodyRig.pose(BodyRig.Posture.PRONE, slim, 0.0, 0.0, 0.0, 0.0, 0, false),
            slim
         );
      }

      @Override
      protected int readyTicks(SurrenderSetup s) {
         return 16;
      }

      @Override
      protected String surface() {
         return "floor";
      }

      @Override
      protected double windupLean(double force) {
         return -0.2 - 0.18 * force;
      }

      @Override
      protected double windupHead(double force) {
         return -0.3 - 0.2 * force;
      }

      @Override
      protected double contactHead(double force) {
         return 0.35;
      }

      @Override
      protected void stance(SurrenderRig.Body b, SurrenderStrikes.Context c) {
         SurrenderSetup s = c.setup;
         double r = c.ready;
         double y = floor(s.slim());
         b.root(
            new SurrenderPose.Root(
               SurrenderCurves.noise(s.seed() ^ 41L, c.t, 50.0) * 0.01,
               y,
               -1.05,
               Math.PI / 2,
               0.0,
               SurrenderCurves.noise(s.seed() ^ 43L, c.t, 14.0) * 0.025 * c.daze,
               false
            )
         );
         b.leg(true, 0.025 + 0.05 * r, 0.0, -0.04 - 0.04 * r).leg(false, 0.025 + 0.05 * r, 0.0, 0.04 + 0.04 * r);
         c.spinePitch = c.spinePitch + (-0.32 * r + c.breath * 0.015);
         c.headPitch += (-Math.PI / 2) + 0.55 * r;
         c.headYaw = c.headYaw + SurrenderCurves.noise(s.seed() ^ 47L, c.t, 17.0) * 0.06 * c.daze;
         double side = SurrenderBareClips.side(s);
         c.camera = new SurrenderPose.Camera(2.3, side * 1.7707963267948965, 0.45, 0.0, 0.3, 0.1);
      }

      @Override
      protected void hands(SurrenderRig.Body b, SurrenderStrikes.Context c) {
         SurrenderSetup s = c.setup;
         double reach = 0.5859375;

         for (boolean left : new boolean[]{true, false}) {
            double side = left ? 1.0 : -1.0;
            if (s.armBroken(left)) {
               b.arm(left, Math.PI * (1.0 - c.ready * 0.35), 0.0, side * 0.45);
            } else {
               BodyMesh.Point shoulder = b.shoulder(left);
               BodyMesh.Point under = b.press(
                  left, new BodyMesh.Point(0.0, 0.0, 0.0), new BodyMesh.Point(0.0, 1.0, 0.0), new BodyMesh.Point(side * 0.45, 0.0, 0.25)
               );
               BodyMesh.Point ahead = shoulder.add(new BodyMesh.Point(side * 0.12, -shoulder.y() + 0.12, reach * 0.95));
               b.reach(left, SurrenderBareClips.lift(ahead, under, c.linear, new BodyMesh.Point(0.0, 0.05, 0.0)), 0.0);
            }
         }
      }

      @Override
      protected boolean touches(SurrenderRig.Body b, SurrenderSetup s) {
         return b.headLow() <= 0.0;
      }

      @Override
      public SurrenderPose rest(SurrenderSetup s) {
         SurrenderPose rest = SurrenderCollapse.rest(s);
         return rest.withRoot(new SurrenderPose.Root(0.0, floor(s.slim()), -1.05, Math.PI / 2, 0.0, 0.0, false));
      }

      @Override
      protected int dyingTicks() {
         return 16;
      }

      @Override
      protected SurrenderRagdoll.Push fallPush(SurrenderSetup s) {
         return SurrenderRagdoll.Push.NONE.impulse(0.0, 0.02, 0.0, 0);
      }
   }

   static final class Ground extends SurrenderStrikes {
      Ground() {
         super("bare.ground");
      }

      @Override
      protected int readyTicks(SurrenderSetup s) {
         return 36;
      }

      @Override
      protected String surface() {
         return "ground";
      }

      @Override
      protected double windupLean(double force) {
         return -0.06 - 0.07 * force;
      }

      @Override
      protected double windupHead(double force) {
         return -0.45 - 0.3 * force;
      }

      @Override
      protected double contactHead(double force) {
         return 0.3;
      }

      @Override
      public SurrenderPose rest(SurrenderSetup s) {
         return SurrenderCollapse.crouched(s);
      }

      @Override
      public int recoverTicks(double from, SurrenderSetup s) {
         return SurrenderCollapse.crouch(s) <= 0.0
            ? super.recoverTicks(from, s)
            : (int)Math.round(Math.max(16.0, Math.min(92.0, 16.0 + 2.1 * Math.min(from, (double)this.readyTicks(s)))));
      }

      @Override
      public SurrenderPose recover(double from, double elapsed, SurrenderSetup s) {
         if (SurrenderCollapse.crouch(s) <= 0.0) {
            return super.recover(from, elapsed, s);
         } else {
            int ticks = this.recoverTicks(from, s);
            double e = Math.max(0.0, elapsed);
            double x = e / ticks;
            if (x >= 1.0) {
               return this.rest(s);
            } else {
               double back = Math.min(from, (double)this.readyTicks(s));
               SurrenderPose moving = this.sample(Math.min(this.carryLimit(from, s), from + SurrenderCollapse.carry(e)), s);
               SurrenderPose pose = x < 0.15
                  ? SurrenderPose.blend(moving, this.sample(back, s), SurrenderCurves.smooth(x / 0.15))
                  : this.sample(back * (1.0 - SurrenderCurves.smoothstep((x - 0.15) / 0.85)), s);
               return supported(pose, s).withCamera(moving.camera());
            }
         }
      }

      @Override
      protected void stance(SurrenderRig.Body b, SurrenderStrikes.Context c) {
         SurrenderSetup s = c.setup;
         double r = c.ready;
         SurrenderBareClips.sway(b, c, new SurrenderPose.Root(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, false));
         SurrenderBareClips.kneel(b, SurrenderCurves.clamp(r / 0.6), c.daze, 1.3);
         c.spinePitch = c.spinePitch + (0.98 * SurrenderCurves.smooth((r - 0.3) / 0.7) + c.breath * 0.01);
         c.headPitch = c.headPitch + (-0.5 * SurrenderCurves.smooth((r - 0.3) / 0.7) + 0.2 * r);
         double crouch = SurrenderCollapse.crouch(s);
         if (crouch > 0.0) {
            SurrenderRig.Body probe = b.copy().spine(c.spinePitch, c.spineRoll, c.spineTwist).head(c.headPitch, c.headYaw, c.headRoll);
            double excess = (probe.headTop() - s.headroom() + 0.05) / 0.05859375;
            double room = (b.toBody(b.hipPivot()).y() - 0.14) / 0.05859375;
            double low = Math.max(0.0, Math.min(5.5 * crouch, Math.min(room, excess))) / 5.5;
            b.hip(0.0, 5.5 * low, 0.0);
            c.crouch = low;
            c.spinePitch += 0.65 * low;
            c.headPitch -= 0.55 * low;
         }

         double side = SurrenderBareClips.side(s);
         c.camera = new SurrenderPose.Camera(2.4 - 0.15 * r, side * 1.0207963267948965, 0.32, 0.0, 0.55, 0.25);
      }

      @Override
      protected void hands(SurrenderRig.Body b, SurrenderStrikes.Context c) {
         SurrenderSetup s = c.setup;

         for (boolean left : new boolean[]{true, false}) {
            if (s.armBroken(left)) {
               SurrenderBareClips.limp(b, left, c);
            } else {
               double side = left ? 1.0 : -1.0;
               BodyMesh.Point floor = SurrenderBareClips.planted(b, left, new BodyMesh.Point(side * 0.55, 0.0, 1.0));
               double delay = left == s.workingLeft() ? 0.12 : 0.2;
               double reach = 0.5859375;
               double angle = 0.95 * SurrenderCurves.smooth(c.linear / 0.6);
               BodyMesh.Point shoulder = b.shoulder(left);
               BodyMesh.Point swing = shoulder.add(new BodyMesh.Point(side * 0.04, -reach * Math.cos(angle), reach * Math.sin(angle)));
               b.reach(
                  left,
                  SurrenderBareClips.lift(swing, floor, SurrenderCurves.clamp((c.linear - delay) / (1.0 - delay)), new BodyMesh.Point(side * 0.03, 0.05, 0.05)),
                  0.0
               );
            }
         }
      }

      @Override
      protected boolean touches(SurrenderRig.Body b, SurrenderSetup s) {
         return b.headLow() <= 0.0;
      }

      @Override
      protected SurrenderRagdoll.Push fallPush(SurrenderSetup s) {
         return SurrenderRagdoll.Push.lean(s.random(92) * 0.5 - 0.25, 1.0, 1.0).impulse(0.0, 0.015, 0.0, 0);
      }
   }

   static final class Ladder extends SurrenderStrikes {
      Ladder() {
         super("bare.ladder");
      }

      @Override
      protected int readyTicks(SurrenderSetup s) {
         return 30;
      }

      @Override
      protected String surface() {
         return "wall";
      }

      @Override
      protected double windupLean(double force) {
         return -0.06 - 0.1 * force;
      }

      boolean high(SurrenderSetup s) {
         return s.random(5) < 0.5;
      }

      @Override
      protected void stance(SurrenderRig.Body b, SurrenderStrikes.Context c) {
         SurrenderSetup s = c.setup;
         double r = c.ready;
         SurrenderBareClips.sway(b, c, new SurrenderPose.Root(0.0, 0.0, 0.0, 0.02 * r, 0.0, 0.0, false));
         boolean high = this.high(s);
         b.leg(high, -0.42 * r, 0.0, high ? -0.05 : 0.05).leg(!high, 0.06 + 0.1 * c.daze, 0.0, high ? 0.05 : -0.05);
         c.spinePitch = c.spinePitch + (0.06 * r + c.breath * 0.012);
         c.headPitch += 0.14 * r;
         c.camera = new SurrenderPose.Camera(2.6, SurrenderBareClips.side(s) * 1.2707963267948965, 0.08, 0.0, 1.3, s.distance() * 0.5);
      }

      @Override
      protected void hands(SurrenderRig.Body b, SurrenderStrikes.Context c) {
         SurrenderSetup s = c.setup;
         double d = s.distance();
         boolean high = this.high(s);

         for (boolean left : new boolean[]{true, false}) {
            if (s.armBroken(left)) {
               SurrenderBareClips.limp(b, left, c);
            } else {
               double side = left ? 1.0 : -1.0;
               BodyMesh.Point rung = b.press(
                  left,
                  new BodyMesh.Point(0.0, 0.0, d),
                  new BodyMesh.Point(0.0, 0.0, -1.0),
                  new BodyMesh.Point(side * 0.3, (left == high ? 0.85 : 0.25) - 0.5 * c.daze, 0.0)
               );
               b.reach(
                  left,
                  SurrenderBareClips.lift(
                     SurrenderBareClips.hanging(b, left), rung, SurrenderCurves.clamp((c.linear - 0.15) / 0.8), new BodyMesh.Point(side * 0.03, 0.05, 0.0)
                  ),
                  0.0
               );
            }
         }
      }

      @Override
      protected boolean touches(SurrenderRig.Body b, SurrenderSetup s) {
         return b.headFront() >= s.distance();
      }

      @Override
      public SurrenderPose rest(SurrenderSetup s) {
         return SurrenderPose.standing(s.slim());
      }

      @Override
      protected SurrenderGround fallGround(SurrenderSetup s) {
         return SurrenderGround.virtual(s.distance(), 3.0, s.clearLeft(), s.clearRight(), s.clearBack(), s.headroom());
      }

      @Override
      protected SurrenderRagdoll.Push fallPush(SurrenderSetup s) {
         return SurrenderRagdoll.Push.toward(SurrenderBareClips.side(s) * 0.15, -1.0, 0.045, 4);
      }
   }

   static final class Ledge extends SurrenderStrikes {
      Ledge() {
         super("bare.ledge");
      }

      static boolean kneeling(SurrenderSetup s) {
         return s.height() < 1.15;
      }

      static boolean topFace(SurrenderSetup s) {
         return kneeling(s) ? s.height() >= 0.55 : s.height() <= 1.6;
      }

      @Override
      protected int readyTicks(SurrenderSetup s) {
         return kneeling(s) ? 24 : 18;
      }

      @Override
      protected String surface() {
         return "ledge";
      }

      @Override
      protected double windupLean(double force) {
         return -0.12 - 0.14 * force;
      }

      @Override
      protected void stance(SurrenderRig.Body b, SurrenderStrikes.Context c) {
         SurrenderSetup s = c.setup;
         double r = c.ready;
         double h = s.height();
         boolean kneel = kneeling(s);
         SurrenderBareClips.sway(b, c, new SurrenderPose.Root(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, false));
         SurrenderPose.Root root = b.root();
         if (kneel) {
            SurrenderBareClips.kneel(b, r, c.daze);
            c.spinePitch = c.spinePitch + (0.18 + 0.25 * SurrenderCurves.clamp((1.05 - h) / 0.6)) * r;
         } else {
            b.leg(true, 0.06 + 0.08 * c.daze, 0.0, -0.04).leg(false, 0.05 + 0.08 * c.daze, 0.0, 0.04);
            b.root(root.moved(0.0, -0.01 * c.daze, 0.0));
            c.spinePitch = c.spinePitch + (0.22 + 0.45 * SurrenderCurves.clamp((1.75 - h) / 0.6)) * r;
         }

         c.spinePitch = c.spinePitch + c.breath * 0.012;
         c.headPitch += 0.25 * r;
         double side = SurrenderBareClips.side(s);
         c.camera = new SurrenderPose.Camera(2.5 - 0.2 * r, side * 1.2707963267948965, 0.2, 0.0, Math.max(0.55, h + 0.25), s.distance() * 0.6);
      }

      @Override
      protected void hands(SurrenderRig.Body b, SurrenderStrikes.Context c) {
         SurrenderSetup s = c.setup;
         double d = s.distance();
         double h = s.height();
         boolean top = topFace(s);

         for (boolean left : new boolean[]{true, false}) {
            if (s.armBroken(left)) {
               SurrenderBareClips.limp(b, left, c);
            } else {
               double side = left ? 1.0 : -1.0;
               BodyMesh.Point target = top
                  ? b.press(left, new BodyMesh.Point(0.0, h, d), new BodyMesh.Point(0.0, 1.0, 0.0), new BodyMesh.Point(side * 0.55, 0.0, 1.0))
                  : b.press(left, new BodyMesh.Point(0.0, 0.0, d), new BodyMesh.Point(0.0, 0.0, -1.0), new BodyMesh.Point(side * 0.7, -0.2, 0.0));
               double delay = left == s.workingLeft() ? 0.25 : 0.38;
               b.reach(
                  left,
                  SurrenderBareClips.lift(
                     SurrenderBareClips.hanging(b, left),
                     target,
                     SurrenderCurves.clamp((c.linear - delay) / (1.0 - delay)),
                     new BodyMesh.Point(side * 0.04, 0.08, 0.02)
                  ),
                  0.0
               );
            }
         }
      }

      @Override
      protected boolean touches(SurrenderRig.Body b, SurrenderSetup s) {
         return b.headOnEdge(s.height(), s.distance());
      }

      @Override
      protected SurrenderGround fallGround(SurrenderSetup s) {
         return SurrenderGround.virtual(s.distance(), s.height(), s.clearLeft(), s.clearRight(), s.clearBack(), s.headroom());
      }

      @Override
      protected SurrenderRagdoll.Push fallPush(SurrenderSetup s) {
         SurrenderRagdoll.Push lean = Math.max(s.clearLeft(), s.clearRight()) >= 1.4
            ? SurrenderRagdoll.Push.lean(s.sideSign(), 0.1, 5.0)
            : (s.clearBack() >= 1.6 ? SurrenderRagdoll.Push.lean(0.0, -1.0, 5.0) : SurrenderRagdoll.Push.NONE);
         return lean.impulse(0.0, 0.01, -0.025, 0);
      }
   }

   static final class Wall extends SurrenderStrikes {
      Wall() {
         super("bare.wall");
      }

      @Override
      protected int readyTicks(SurrenderSetup s) {
         return s.usableArms() > 0 ? 24 : 16;
      }

      @Override
      protected String surface() {
         return "wall";
      }

      @Override
      protected void stance(SurrenderRig.Body b, SurrenderStrikes.Context c) {
         double r = c.ready;
         double daze = c.daze;
         double lean = this.s(c).usableArms() == 0 ? 0.05 : 0.03;
         SurrenderBareClips.sway(b, c, new SurrenderPose.Root(0.0, -0.012 * daze, 0.0, lean * r, 0.0, 0.0, false));
         double bend = 0.05 + 0.1 * daze;
         b.leg(true, bend, 0.0, -0.035).leg(false, bend * 0.8, 0.0, 0.035);
         b.groundLegs();
         c.spinePitch = c.spinePitch + (0.09 * r + c.breath * 0.012);
         c.headPitch += 0.2 * r;
         double side = SurrenderBareClips.side(c.setup);
         boolean enclosed = Math.max(c.setup.clearLeft(), c.setup.clearRight()) < 1.2;
         c.camera = enclosed
            ? new SurrenderPose.Camera(2.9 - 0.2 * r, side * 0.5, 0.38, 0.0, 1.4, c.setup.distance() * 0.3)
            : new SurrenderPose.Camera(2.75 - 0.25 * r, side * 1.2907963267948965, 0.3, 0.0, 1.38, c.setup.distance() * 0.5);
      }

      SurrenderSetup s(SurrenderStrikes.Context c) {
         return c.setup;
      }

      @Override
      protected void hands(SurrenderRig.Body b, SurrenderStrikes.Context c) {
         double d = c.setup.distance();

         for (boolean left : new boolean[]{true, false}) {
            if (c.setup.armBroken(left)) {
               SurrenderBareClips.limp(b, left, c);
            } else {
               double s = left ? 1.0 : -1.0;
               double up = 0.45 - 0.35 * c.daze + c.setup.random(left ? 3 : 4) * 0.12;
               double jamb = c.setup.param(left ? "side_l" : "side_r", -1.0);
               BodyMesh.Point wall = jamb > 0.0 && jamb < 0.8
                  ? b.press(left, new BodyMesh.Point(s * jamb, 0.0, 0.0), new BodyMesh.Point(-s, 0.0, 0.0), new BodyMesh.Point(0.0, 0.2 + up * 0.5, 1.0))
                  : b.press(left, new BodyMesh.Point(0.0, 0.0, d), new BodyMesh.Point(0.0, 0.0, -1.0), new BodyMesh.Point(s * 0.4, up, 0.0));
               double delay = left == c.setup.workingLeft() ? 0.0 : 0.12;
               double reach = SurrenderCurves.clamp((c.linear - delay) / (1.0 - delay));
               b.reach(left, SurrenderBareClips.lift(SurrenderBareClips.hanging(b, left), wall, reach, new BodyMesh.Point(s * 0.05, 0.06, -0.02)), 0.0);
            }
         }
      }

      @Override
      protected boolean touches(SurrenderRig.Body b, SurrenderSetup s) {
         return b.headFront() >= s.distance();
      }

      @Override
      protected SurrenderGround fallGround(SurrenderSetup s) {
         return SurrenderGround.virtual(s.distance(), Math.max(2.0, s.height()), s.clearLeft(), s.clearRight(), s.clearBack(), s.headroom());
      }

      @Override
      protected SurrenderRagdoll.Push fallPush(SurrenderSetup s) {
         SurrenderRagdoll.Push lean;
         if (s.clearBack() >= 1.6) {
            lean = SurrenderRagdoll.Push.lean(s.random(91) * 0.4 - 0.2, -1.0, 7.0);
         } else if (Math.max(s.clearLeft(), s.clearRight()) >= 1.4) {
            lean = SurrenderRagdoll.Push.lean(s.sideSign(), -0.25, 7.0);
         } else {
            lean = SurrenderRagdoll.Push.NONE;
         }

         return lean.impulse(0.0, 0.01, -0.035, 0);
      }
   }
}
