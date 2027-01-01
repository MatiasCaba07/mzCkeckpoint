/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class UnconsciousPoses {
   private UnconsciousPoses() {
   }

   public static SurrenderPose.Root root(BodyMesh.Frame frame) {
      double[] m = frame.elements();
      double sb = Math.max(-1.0, Math.min(1.0, m[4]));
      double b = Math.asin(sb);
      double cb = Math.cos(b);
      double a;
      double p;
      if (Math.abs(cb) > 1.0E-7) {
         a = Math.atan2(-m[8], m[0]);
         p = Math.atan2(-m[6], m[5]);
      } else {
         a = Math.atan2(m[2], m[10]);
         p = 0.0;
      }

      return new SurrenderPose.Root(m[3], m[7], m[11], p, a, -b, false);
   }

   public static SurrenderPose fromRender(BodyRig.Joint[] joints, BodyMesh.Frame render, double yaw) {
      BodyMesh.Frame root = BodyMesh.Frame.identity().rotateY(yaw).multiply(render).rotateY(-Math.PI);
      return new SurrenderPose(joints, root(root));
   }

   public static SurrenderPose explicit(SurrenderPose pose, boolean slim) {
      return pose.root().ground() ? pose.withRoot(SurrenderRagdoll.base(pose, slim)) : pose;
   }

   public static double[] bounds(SurrenderPose pose, boolean slim) {
      SurrenderPose p = explicit(pose, slim);
      double minX = Double.POSITIVE_INFINITY;
      double maxX = Double.NEGATIVE_INFINITY;
      double minZ = Double.POSITIVE_INFINITY;
      double maxZ = Double.NEGATIVE_INFINITY;
      double minY = Double.POSITIVE_INFINITY;
      double maxY = Double.NEGATIVE_INFINITY;

      for (int i = 0; i < 6; i++) {
         double[] b = SurrenderRig.box(i, slim);
         BodyMesh.Frame f = SurrenderRig.partFrame(p.root(), p.joint(i));

         for (int c = 0; c < 8; c++) {
            BodyMesh.Point corner = f.apply(
               new BodyMesh.Point(((c & 1) == 0 ? b[0] : b[3]) / 16.0, ((c & 2) == 0 ? b[1] : b[4]) / 16.0, ((c & 4) == 0 ? b[2] : b[5]) / 16.0)
            );
            minX = Math.min(minX, corner.x());
            maxX = Math.max(maxX, corner.x());
            minY = Math.min(minY, corner.y());
            maxY = Math.max(maxY, corner.y());
            minZ = Math.min(minZ, corner.z());
            maxZ = Math.max(maxZ, corner.z());
         }
      }

      return new double[]{minX, minY, minZ, maxX, maxY, maxZ};
   }

   public static double[] center(SurrenderPose pose, boolean slim) {
      double[] b = bounds(pose, slim);
      return new double[]{(b[0] + b[3]) / 2.0, (b[2] + b[5]) / 2.0};
   }

   public static double lowest(SurrenderPose pose, boolean slim) {
      return SurrenderRig.lowest(explicit(pose, slim), slim);
   }

   public static BodyMesh.Point head(SurrenderPose pose) {
      return SurrenderRig.point(pose, 0, new BodyMesh.Point(0.0, -4.0, 0.0));
   }

   public static BodyMesh.Point feet(SurrenderPose pose) {
      return SurrenderRig.point(pose, 2, new BodyMesh.Point(0.0, 12.0, 0.0)).add(SurrenderRig.point(pose, 3, new BodyMesh.Point(0.0, 12.0, 0.0))).scale(0.5);
   }

   public static double heading(SurrenderPose pose, boolean slim) {
      SurrenderPose p = explicit(pose, slim);
      BodyMesh.Point d = head(p).subtract(feet(p));
      return d.x() * d.x() + d.z() * d.z() < 1.0E-6 ? p.root().yaw() : Math.atan2(d.x(), d.z());
   }

   public static SurrenderPose moved(SurrenderPose pose, double dx, double dy, double dz) {
      return pose.withRoot(pose.root().moved(dx, dy, dz));
   }

   public static SurrenderPose turned(SurrenderPose pose, double yaw) {
      SurrenderPose.Root r = pose.root();
      double c = Math.cos(yaw);
      double s = Math.sin(yaw);
      return pose.withRoot(new SurrenderPose.Root(r.x() * c + r.z() * s, r.y(), -r.x() * s + r.z() * c, r.pitch(), r.yaw() + yaw, r.roll(), r.ground()));
   }

   public static SurrenderPose centered(SurrenderPose pose, boolean slim, double x, double z) {
      SurrenderPose p = explicit(pose, slim);
      double[] c = center(p, slim);
      return moved(p, x - c[0], 0.0, z - c[1]);
   }

   public static SurrenderPose grounded(SurrenderPose pose, boolean slim, double level) {
      SurrenderPose p = explicit(pose, slim);
      return moved(p, 0.0, level - lowest(p, slim), 0.0);
   }

   public static SurrenderPose common(SurrenderPose pose, SurrenderPose.Root root, boolean slim) {
      return SurrenderRagdoll.rebase(explicit(pose, slim), root, slim);
   }

   public static SurrenderPose seated(boolean slim) {
      SurrenderRig.Body b = new SurrenderRig.Body(slim);
      b.leg(true, -1.4137, -0.3142, -0.07).leg(false, -1.4137, 0.3142, 0.07);
      b.arm(true, -0.628, 0.0, 0.1).arm(false, -0.628, 0.0, -0.1);
      b.spine(0.08, 0.0, 0.0).head(0.1, 0.0, 0.0);
      b.groundLegs();
      SurrenderPose pose = b.pose();
      double low = SurrenderRig.lowest(pose, slim);
      return pose.withRoot(pose.root().moved(0.0, -low, 0.0));
   }

   public static double distance(SurrenderPose a, SurrenderPose b) {
      return SurrenderCollapse.distance(a, b);
   }
}
