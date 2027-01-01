/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class TissueContact {
   private static final BodyMesh.Point[] WORLD_AXES = new BodyMesh.Point[]{
      new BodyMesh.Point(1.0, 0.0, 0.0), new BodyMesh.Point(0.0, 1.0, 0.0), new BodyMesh.Point(0.0, 0.0, 1.0)
   };

   private TissueContact() {
   }

   public static BodyMesh.Point[] bounds(BodyMesh.Box box) {
      BodyMesh.Point[] vertices = box.vertices();
      double x = Double.POSITIVE_INFINITY;
      double y = x;
      double z = x;
      double X = -x;
      double Y = -x;
      double Z = -x;

      for (BodyMesh.Point p : vertices) {
         x = Math.min(x, p.x());
         y = Math.min(y, p.y());
         z = Math.min(z, p.z());
         X = Math.max(X, p.x());
         Y = Math.max(Y, p.y());
         Z = Math.max(Z, p.z());
      }

      return new BodyMesh.Point[]{new BodyMesh.Point(x, y, z), new BodyMesh.Point(X, Y, Z)};
   }

   public static boolean intersects(BodyMesh.Box box, BodyMesh.Point min, BodyMesh.Point max) {
      if (max.x() > min.x() && max.y() > min.y() && max.z() > min.z()) {
         BodyMesh.Point[] vertices = box.vertices();

         for (BodyMesh.Point p : vertices) {
            if (!Double.isFinite(p.lengthSquared())) {
               return false;
            }
         }

         BodyMesh.Point[] edges = new BodyMesh.Point[]{vertices[1].subtract(vertices[0]), vertices[2].subtract(vertices[0]), vertices[4].subtract(vertices[0])};

         for (BodyMesh.Point axis : WORLD_AXES) {
            if (separated(vertices, min, max, axis)) {
               return false;
            }
         }

         for (int i = 0; i < 3; i++) {
            if (separated(vertices, min, max, cross(edges[i], edges[(i + 1) % 3]))) {
               return false;
            }

            for (BodyMesh.Point world : WORLD_AXES) {
               if (separated(vertices, min, max, cross(edges[i], world))) {
                  return false;
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static boolean separated(BodyMesh.Point[] vertices, BodyMesh.Point min, BodyMesh.Point max, BodyMesh.Point axis) {
      double length = Math.sqrt(axis.lengthSquared());
      if (length < 1.0E-12) {
         return false;
      } else {
         axis = axis.scale(1.0 / length);
         double low = Double.POSITIVE_INFINITY;
         double high = -low;

         for (BodyMesh.Point p : vertices) {
            double value = dot(p, axis);
            low = Math.min(low, value);
            high = Math.max(high, value);
         }

         double cellLow = axis.x() * (axis.x() >= 0.0 ? min.x() : max.x())
            + axis.y() * (axis.y() >= 0.0 ? min.y() : max.y())
            + axis.z() * (axis.z() >= 0.0 ? min.z() : max.z());
         double cellHigh = axis.x() * (axis.x() >= 0.0 ? max.x() : min.x())
            + axis.y() * (axis.y() >= 0.0 ? max.y() : min.y())
            + axis.z() * (axis.z() >= 0.0 ? max.z() : min.z());
         return Math.min(high, cellHigh) - Math.max(low, cellLow) <= 1.0E-7;
      }
   }

   private static double dot(BodyMesh.Point a, BodyMesh.Point b) {
      return a.x() * b.x() + a.y() * b.y() + a.z() * b.z();
   }

   private static BodyMesh.Point cross(BodyMesh.Point a, BodyMesh.Point b) {
      return new BodyMesh.Point(a.y() * b.z() - a.z() * b.y(), a.z() * b.x() - a.x() * b.z(), a.x() * b.y() - a.y() * b.x());
   }
}
