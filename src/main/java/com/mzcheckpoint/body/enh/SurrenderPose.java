/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public record SurrenderPose(BodyRig.Joint[] joints, SurrenderPose.Root root, SurrenderPose.Grip left, SurrenderPose.Grip right, SurrenderPose.Camera camera) {
   public SurrenderPose(BodyRig.Joint[] joints, SurrenderPose.Root root, SurrenderPose.Grip left, SurrenderPose.Grip right, SurrenderPose.Camera camera) {
      if (joints != null && joints.length == 6) {
         joints = (BodyRig.Joint[])joints.clone();
         if (root == null) {
            root = SurrenderPose.Root.IDENTITY;
         }

         if (left == null) {
            left = SurrenderPose.Grip.NATIVE;
         }

         if (right == null) {
            right = SurrenderPose.Grip.NATIVE;
         }

         if (camera == null) {
            camera = SurrenderPose.Camera.DEFAULT;
         }

         this.joints = joints;
         this.root = root;
         this.left = left;
         this.right = right;
         this.camera = camera;
      } else {
         throw new IllegalArgumentException("Six player joints required");
      }
   }

   public SurrenderPose(BodyRig.Joint[] joints, SurrenderPose.Root root) {
      this(joints, root, SurrenderPose.Grip.NATIVE, SurrenderPose.Grip.NATIVE, SurrenderPose.Camera.DEFAULT);
   }

   public BodyRig.Joint[] joints() {
      return (BodyRig.Joint[])this.joints.clone();
   }

   public BodyRig.Joint joint(int index) {
      return this.joints[index];
   }

   public SurrenderPose.Grip grip(boolean left) {
      return left ? this.left : this.right;
   }

   public SurrenderPose withJoints(BodyRig.Joint[] value) {
      return new SurrenderPose(value, this.root, this.left, this.right, this.camera);
   }

   public SurrenderPose withRoot(SurrenderPose.Root value) {
      return new SurrenderPose(this.joints, value, this.left, this.right, this.camera);
   }

   public SurrenderPose withGrips(SurrenderPose.Grip leftGrip, SurrenderPose.Grip rightGrip) {
      return new SurrenderPose(this.joints, this.root, leftGrip, rightGrip, this.camera);
   }

   public SurrenderPose withCamera(SurrenderPose.Camera value) {
      return new SurrenderPose(this.joints, this.root, this.left, this.right, value);
   }

   public static SurrenderPose standing(boolean slim) {
      return new SurrenderPose(BodyRig.neutral(slim), SurrenderPose.Root.IDENTITY);
   }

   public static SurrenderPose blend(SurrenderPose a, SurrenderPose b, double t) {
      double w = Double.isFinite(t) ? Math.max(0.0, Math.min(1.0, t)) : 0.0;
      if (w <= 0.0) {
         return a;
      } else if (w >= 1.0) {
         return b;
      } else {
         BodyRig.Joint[] joints = new BodyRig.Joint[6];

         for (int i = 0; i < 6; i++) {
            joints[i] = SurrenderRig.blend(a.joints[i], b.joints[i], w);
         }

         SurrenderPose.Root ra = a.root;
         SurrenderPose.Root rb = b.root;
         SurrenderPose.Root root = new SurrenderPose.Root(
            lerp(ra.x, rb.x, w),
            lerp(ra.y, rb.y, w),
            lerp(ra.z, rb.z, w),
            lerp(ra.pitch, rb.pitch, w),
            lerp(ra.yaw, rb.yaw, w),
            lerp(ra.roll, rb.roll, w),
            w < 0.5 ? ra.ground : rb.ground
         );
         return new SurrenderPose(joints, root, grip(a.left, b.left, w), grip(a.right, b.right, w), camera(a.camera, b.camera, w));
      }
   }

   static SurrenderPose.Grip grip(SurrenderPose.Grip a, SurrenderPose.Grip b, double w) {
      if (a.visible != b.visible) {
         return w < 0.5 ? a : b;
      } else {
         return new SurrenderPose.Grip(
            a.visible, lerp(a.x, b.x, w), lerp(a.y, b.y, w), lerp(a.z, b.z, w), angle(a.rx, b.rx, w), angle(a.ry, b.ry, w), angle(a.rz, b.rz, w)
         );
      }
   }

   static SurrenderPose.Camera camera(SurrenderPose.Camera a, SurrenderPose.Camera b, double w) {
      return new SurrenderPose.Camera(
         lerp(a.distance, b.distance, w), angle(a.yaw, b.yaw, w), lerp(a.pitch, b.pitch, w), lerp(a.x, b.x, w), lerp(a.y, b.y, w), lerp(a.z, b.z, w)
      );
   }

   static double lerp(double a, double b, double t) {
      return a + (b - a) * t;
   }

   static double angle(double a, double b, double t) {
      double delta = Math.IEEEremainder(b - a, Math.PI * 2);
      return a + delta * t;
   }

   public record Camera(double distance, double yaw, double pitch, double x, double y, double z) {
      public static final SurrenderPose.Camera DEFAULT = new SurrenderPose.Camera(3.0, 1.2207963267948965, 0.3, 0.0, 1.15, 0.15);

      public Camera(double distance, double yaw, double pitch, double x, double y, double z) {
         distance = Double.isFinite(distance) ? Math.max(0.8, Math.min(8.0, distance)) : 3.2;
         yaw = Double.isFinite(yaw) ? yaw : 0.0;
         pitch = Double.isFinite(pitch) ? Math.max(-1.2, Math.min(1.35, pitch)) : 0.25;
         x = Double.isFinite(x) ? Math.max(-8.0, Math.min(8.0, x)) : 0.0;
         y = Double.isFinite(y) ? Math.max(-8.0, Math.min(4.0, y)) : 1.2;
         z = Double.isFinite(z) ? Math.max(-8.0, Math.min(8.0, z)) : 0.0;
         this.distance = distance;
         this.yaw = yaw;
         this.pitch = pitch;
         this.x = x;
         this.y = y;
         this.z = z;
      }
   }

   public record Grip(boolean visible, double x, double y, double z, double rx, double ry, double rz) {
      public static final SurrenderPose.Grip NATIVE = new SurrenderPose.Grip(true, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
      public static final SurrenderPose.Grip HIDDEN = new SurrenderPose.Grip(false, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);

      public boolean identity() {
         return this.visible && this.x == 0.0 && this.y == 0.0 && this.z == 0.0 && this.rx == 0.0 && this.ry == 0.0 && this.rz == 0.0;
      }
   }

   public record Root(double x, double y, double z, double pitch, double yaw, double roll, boolean ground) {
      public static final SurrenderPose.Root IDENTITY = new SurrenderPose.Root(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, false);
      public static final SurrenderPose.Root PRONE = new SurrenderPose.Root(0.0, 0.0, -1.05, Math.PI / 2, 0.0, 0.0, true);
      public static final SurrenderPose.Root SUPINE = new SurrenderPose.Root(0.0, 0.0, 0.9375, -Math.PI / 2, 0.0, 0.0, true);

      public SurrenderPose.Root moved(double dx, double dy, double dz) {
         return new SurrenderPose.Root(this.x + dx, this.y + dy, this.z + dz, this.pitch, this.yaw, this.roll, this.ground);
      }

      public SurrenderPose.Root turned(double dPitch, double dYaw, double dRoll) {
         return new SurrenderPose.Root(this.x, this.y, this.z, this.pitch + dPitch, this.yaw + dYaw, this.roll + dRoll, this.ground);
      }

      public SurrenderPose.Root grounded(boolean value) {
         return new SurrenderPose.Root(this.x, this.y, this.z, this.pitch, this.yaw, this.roll, value);
      }

      public boolean horizontal() {
         return Math.abs(Math.sin(this.pitch)) > 0.7 || Math.abs(Math.sin(this.roll)) > 0.7;
      }
   }
}
