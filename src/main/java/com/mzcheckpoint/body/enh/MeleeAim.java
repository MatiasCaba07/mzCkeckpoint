/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class MeleeAim {
   public static final double REACH = 6.0;
   public static final double TOLERANCE = 1.0;
   public static final double VERTICAL_SLACK = 0.35;
   public static final double STEP = 0.05;

   private MeleeAim() {
   }

   public static MeleeAim.Contact resolve(BodyMesh mesh, BodyMesh.Point start, BodyMesh.Point look) {
      if (mesh != null && finite(start) && finite(look) && !(look.lengthSquared() < 1.0E-12)) {
         BodyMesh.Point direction = look.scale(1.0 / Math.sqrt(look.lengthSquared()));
         BodyMesh.Point end = start.add(direction.scale(6.0));
         Anatomy.Hit hit = mesh.intersect(start, end);
         if (hit != null) {
            return new MeleeAim.Contact(hit.part(), start.add(end.subtract(start).scale(hit.fraction())), false);
         } else {
            BodyMesh.Point[] bounds = mesh.bounds();
            double height = bounds[1].y() - bounds[0].y();
            double width = Math.max(bounds[1].x() - bounds[0].x(), bounds[1].z() - bounds[0].z());
            return height >= width ? upright(mesh, bounds, start, direction) : nearest(mesh, start, direction);
         }
      } else {
         return null;
      }
   }

   private static MeleeAim.Contact upright(BodyMesh mesh, BodyMesh.Point[] bounds, BodyMesh.Point start, BodyMesh.Point direction) {
      double flat = direction.x() * direction.x() + direction.z() * direction.z();
      if (flat < 1.0E-6) {
         return nearest(mesh, start, direction);
      } else {
         double cx = (bounds[0].x() + bounds[1].x()) * 0.5;
         double cz = (bounds[0].z() + bounds[1].z()) * 0.5;
         double t = ((cx - start.x()) * direction.x() + (cz - start.z()) * direction.z()) / flat;
         t = Math.max(0.0, Math.min(6.0, t));
         BodyMesh.Point closest = start.add(direction.scale(t));
         if (Math.hypot(closest.x() - cx, closest.z() - cz) > 1.0) {
            return null;
         } else {
            double low = bounds[0].y();
            double high = bounds[1].y();
            if (!(closest.y() < low - 0.35) && !(closest.y() > high + 0.35)) {
               double y = Math.max(low + 0.02, Math.min(high - 0.02, closest.y()));
               double scale = 1.0 / Math.sqrt(flat);
               double ux = direction.x() * scale;
               double uz = direction.z() * scale;
               double span = Math.max(1.0, Math.max(bounds[1].x() - bounds[0].x(), bounds[1].z() - bounds[0].z()));
               BodyMesh.Point from = new BodyMesh.Point(cx - ux * span, y, cz - uz * span);
               BodyMesh.Point to = new BodyMesh.Point(cx + ux * span, y, cz + uz * span);
               Anatomy.Hit probe = mesh.intersect(from, to);
               return probe != null
                  ? new MeleeAim.Contact(probe.part(), from.add(to.subtract(from).scale(probe.fraction())), true)
                  : new MeleeAim.Contact(mesh.nearest(new BodyMesh.Point(cx, y, cz)), null, true);
            } else {
               return null;
            }
         }
      }
   }

   private static MeleeAim.Contact nearest(BodyMesh mesh, BodyMesh.Point start, BodyMesh.Point direction) {
      double best = 1.0;
      int part = -1;

      for (double t = 0.0; t <= 6.0; t += 0.05) {
         BodyMesh.Point sample = start.add(direction.scale(t));

         for (BodyMesh.Box box : mesh.boxes()) {
            double distance = box.distanceSquared(sample);
            if (distance < best) {
               best = distance;
               part = box.part();
            }
         }
      }

      return part < 0 ? null : new MeleeAim.Contact(part, null, true);
   }

   private static boolean finite(BodyMesh.Point point) {
      return point != null && Double.isFinite(point.x()) && Double.isFinite(point.y()) && Double.isFinite(point.z());
   }

   public record Contact(int part, BodyMesh.Point point, boolean compensated) {
   }
}
