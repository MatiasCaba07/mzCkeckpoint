/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class RagdollTerrain {
   public static final int NORMAL = 0;
   public static final int ICE = 1;
   public static final int BLUE_ICE = 2;
   public static final int SLIME = 3;
   public static final int HONEY = 4;
   public static final int SOFT = 5;
   public static final int NONE = 0;
   public static final int WATER = 1;
   public static final int LAVA = 2;
   public static final int RADIUS = 5;
   public static final int BELOW = 12;
   public static final int ABOVE = 5;
   static final double QUANT = 16.0;
   static final String DIGITS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
   static final double[] FRICTION = new double[]{0.75, 0.08, 0.04, 0.9, 1.2, 0.9};
   static final double[] BOUNCE = new double[]{0.0, 0.0, 0.0, 0.55, 0.0, 0.0};
   static final double[] DRAG = new double[]{0.0, 0.0, 0.0, 0.0, 2.5, 0.8};
   final double fx;
   final double fy;
   final double fz;
   final double yaw;
   final double cos;
   final double sin;
   final int radius;
   final int below;
   final int above;
   final int nx;
   final int ny;
   final int nz;
   final int sx;
   final int sy;
   final int sz;
   final double[][][] boxes;
   final byte[] surface;
   final byte[] fluid;
   final byte[] level;
   private String encoded;

   private RagdollTerrain(
      double fx,
      double fy,
      double fz,
      double yaw,
      int radius,
      int below,
      int above,
      int sx,
      int sy,
      int sz,
      double[][][] boxes,
      byte[] surface,
      byte[] fluid,
      byte[] level
   ) {
      this.sx = sx;
      this.sy = sy;
      this.sz = sz;
      this.fx = fx;
      this.fy = fy;
      this.fz = fz;
      this.yaw = yaw;
      double r = Math.toRadians(yaw);
      this.cos = StrictMath.cos(r);
      this.sin = StrictMath.sin(r);
      this.radius = radius;
      this.below = below;
      this.above = above;
      this.nx = radius * 2 + 1;
      this.nz = radius * 2 + 1;
      this.ny = below + above + 1;
      this.boxes = boxes;
      this.surface = surface;
      this.fluid = fluid;
      this.level = level;
   }

   public static RagdollTerrain.Builder builder(double fx, double fy, double fz, double yawDegrees) {
      return new RagdollTerrain.Builder(fx, fy, fz, yawDegrees, 5, 12, 5);
   }

   public static RagdollTerrain.Builder builder(double fx, double fy, double fz, double yawDegrees, int radius) {
      return new RagdollTerrain.Builder(fx, fy, fz, yawDegrees, Math.max(5, Math.min(8, radius)), 12, 5);
   }

   static double clamp(double value, double min, double max) {
      return Double.isFinite(value) ? Math.max(min, Math.min(max, value)) : min;
   }

   public double yaw() {
      return this.yaw;
   }

   public int radius() {
      return this.radius;
   }

   public int shiftX() {
      return this.sx;
   }

   public int shiftY() {
      return this.sy;
   }

   public int shiftZ() {
      return this.sz;
   }

   int index(int cx, int cy, int cz) {
      int dx = cx - this.sx;
      int dy = cy - this.sy;
      int dz = cz - this.sz;
      return dx >= -this.radius && dx <= this.radius && dz >= -this.radius && dz <= this.radius && dy >= -this.below && dy <= this.above
         ? ((dy + this.below) * this.nx + dz + this.radius) * this.nx + dx + this.radius
         : -1;
   }

   double gx(double bx, double bz) {
      return this.fx + bx * this.cos - bz * this.sin;
   }

   double gz(double bx, double bz) {
      return this.fz + bx * this.sin + bz * this.cos;
   }

   double gy(double by) {
      return this.fy + by;
   }

   double[] toBody(double wx, double wz) {
      return new double[]{wx * this.cos + wz * this.sin, -wx * this.sin + wz * this.cos};
   }

   boolean inside(double x, double y, double z, double skin) {
      int cx = (int)Math.floor(x);
      int cy = (int)Math.floor(y);
      int cz = (int)Math.floor(z);

      for (int dy = -1; dy <= 1; dy++) {
         for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
               int i = this.index(cx + dx, cy + dy, cz + dz);
               if (i >= 0 && this.boxes[i] != null) {
                  for (double[] b : this.boxes[i]) {
                     double lx = x - cx - dx;
                     double ly = y - cy - dy;
                     double lz = z - cz - dz;
                     if (lx > b[0] - skin && lx < b[3] + skin && ly > b[1] - skin && ly < b[4] + skin && lz > b[2] - skin && lz < b[5] + skin) {
                        return true;
                     }
                  }
               }
            }
         }
      }

      return false;
   }

   public boolean solid(double bx, double by, double bz) {
      return this.inside(this.gx(bx, bz), this.gy(by), this.gz(bx, bz), 0.0);
   }

   public boolean contact(double[] p, double[] then, double skin, RagdollTerrain.Hit hit) {
      double x = this.gx(p[0], p[2]);
      double y = this.gy(p[1]);
      double z = this.gz(p[0], p[2]);
      double tx = this.gx(then[0], then[2]);
      double ty = this.gy(then[1]);
      double tz = this.gz(then[0], then[2]);
      int cx = (int)Math.floor(x);
      int cy = (int)Math.floor(y);
      int cz = (int)Math.floor(z);
      double bestDepth = -1.0;
      double bnx = 0.0;
      double bny = 0.0;
      double bnz = 0.0;
      int bestKind = 0;

      for (int dy = -1; dy <= 1; dy++) {
         for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
               int i = this.index(cx + dx, cy + dy, cz + dz);
               if (i >= 0 && this.boxes[i] != null) {
                  for (double[] b : this.boxes[i]) {
                     double ox = cx + dx;
                     double oy = cy + dy;
                     double oz = cz + dz;
                     double minX = ox + b[0] - skin;
                     double maxX = ox + b[3] + skin;
                     double minY = oy + b[1] - skin;
                     double maxY = oy + b[4] + skin;
                     double minZ = oz + b[2] - skin;
                     double maxZ = oz + b[5] + skin;
                     if (x > minX && x < maxX && y > minY && y < maxY && z > minZ && z < maxZ) {
                        double[] face = this.face(x, y, z, tx, ty, tz, minX, maxX, minY, maxY, minZ, maxZ);
                        if (face != null && (bestDepth < 0.0 || face[0] < bestDepth)) {
                           bestDepth = face[0];
                           bnx = face[1];
                           bny = face[2];
                           bnz = face[3];
                           bestKind = this.surface[i];
                        }
                     }
                  }
               }
            }
         }
      }

      if (bestDepth < 0.0) {
         return false;
      } else {
         double[] n = this.toBody(bnx, bnz);
         hit.depth = bestDepth;
         hit.nx = n[0];
         hit.ny = bny;
         hit.nz = n[1];
         hit.friction = FRICTION[bestKind];
         hit.bounce = BOUNCE[bestKind];
         hit.drag = DRAG[bestKind];
         return true;
      }
   }

   double[] face(double x, double y, double z, double tx, double ty, double tz, double minX, double maxX, double minY, double maxY, double minZ, double maxZ) {
      double[][] faces = new double[][]{
         {maxY - y, 0.0, 1.0, 0.0, ty >= maxY - 1.0E-6 ? 1.0 : 0.0},
         {y - minY, 0.0, -1.0, 0.0, ty <= minY + 1.0E-6 ? 1.0 : 0.0},
         {maxX - x, 1.0, 0.0, 0.0, tx >= maxX - 1.0E-6 ? 1.0 : 0.0},
         {x - minX, -1.0, 0.0, 0.0, tx <= minX + 1.0E-6 ? 1.0 : 0.0},
         {maxZ - z, 0.0, 0.0, 1.0, tz >= maxZ - 1.0E-6 ? 1.0 : 0.0},
         {z - minZ, 0.0, 0.0, -1.0, tz <= minZ + 1.0E-6 ? 1.0 : 0.0}
      };
      double[] chosen = null;
      double latest = -1.0;

      for (double[] f : faces) {
         if (!(f[4] < 0.5)) {
            double along = f[1] != 0.0 ? Math.abs(x - tx) : (f[2] != 0.0 ? Math.abs(y - ty) : Math.abs(z - tz));
            double entry = along < 1.0E-9 ? 0.0 : 1.0 - f[0] / along;
            if (!this.blocked(x, y, z, f) && (chosen == null || entry > latest)) {
               chosen = f;
               latest = entry;
            }
         }
      }

      if (chosen == null) {
         for (double[] fx : faces) {
            if (!this.blocked(x, y, z, fx)) {
               double cost = fx[0] * (fx[2] > 0.0 ? 0.8 : 1.0);
               if (chosen == null || cost < chosen[0] * (chosen[2] > 0.0 ? 0.8 : 1.0)) {
                  chosen = fx;
               }
            }
         }
      }

      if (chosen == null) {
         chosen = faces[0];
      }

      return new double[]{Math.max(0.0, chosen[0]), chosen[1], chosen[2], chosen[3]};
   }

   boolean blocked(double x, double y, double z, double[] f) {
      double d = f[0] + 0.03;
      return this.inside(x + f[1] * d, y + f[2] * d, z + f[3] * d, -0.001);
   }

   public double floor(double bx, double by, double bz) {
      double x = this.gx(bx, bz);
      double y = this.gy(by) + 0.55;
      double z = this.gz(bx, bz);
      int cx = (int)Math.floor(x);
      int cz = (int)Math.floor(z);
      double best = Double.NEGATIVE_INFINITY;

      for (int cy = Math.min((int)Math.floor(y) + 1, this.sy + this.above); cy >= this.sy - this.below; cy--) {
         for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
               int ox = cx + dx;
               int oz = cz + dz;
               int i = this.index(ox, cy, oz);
               if (i >= 0 && this.boxes[i] != null) {
                  double lx = x - ox;
                  double lz = z - oz;

                  for (double[] b : this.boxes[i]) {
                     if (!(lx < b[0]) && !(lx > b[3]) && !(lz < b[2]) && !(lz > b[5])) {
                        double top = cy + b[4];
                        if (top <= y && top > best) {
                           best = top;
                        }
                     }
                  }
               }
            }
         }

         if (best >= cy + 0.5) {
            break;
         }
      }

      return Double.isFinite(best) ? best - this.fy : this.sy - this.below - this.fy;
   }

   public double ceiling(double bx, double by, double bz) {
      double x = this.gx(bx, bz);
      double y = this.gy(by) + 0.05;
      double z = this.gz(bx, bz);
      int cx = (int)Math.floor(x);
      int cz = (int)Math.floor(z);
      double best = Double.POSITIVE_INFINITY;

      for (int cy = Math.max((int)Math.floor(y) - 1, this.sy - this.below); cy <= this.sy + this.above; cy++) {
         for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
               int ox = cx + dx;
               int oz = cz + dz;
               int i = this.index(ox, cy, oz);
               if (i >= 0 && this.boxes[i] != null) {
                  double lx = x - ox;
                  double lz = z - oz;

                  for (double[] b : this.boxes[i]) {
                     if (!(lx < b[0]) && !(lx > b[3]) && !(lz < b[2]) && !(lz > b[5])) {
                        double bottom = cy + b[1];
                        if (bottom >= y && bottom < best) {
                           best = bottom;
                        }
                     }
                  }
               }
            }
         }

         if (best <= cy + 0.5) {
            break;
         }
      }

      return Double.isFinite(best) ? best - this.fy : this.sy + this.above + 1 - this.fy;
   }

   public double[] fluid(double bx, double by, double bz) {
      double x = this.gx(bx, bz);
      double y = this.gy(by);
      double z = this.gz(bx, bz);
      int cx = (int)Math.floor(x);
      int cy = (int)Math.floor(y);
      int cz = (int)Math.floor(z);
      int i = this.index(cx, cy, cz);
      if (i >= 0 && this.fluid[i] != 0) {
         double surfaceY = cy + this.level[i] / 8.0;
         if (y > surfaceY) {
            return null;
         } else {
            int up = this.index(cx, cy + 1, cz);
            double depth = surfaceY - y + (up >= 0 && this.fluid[up] != 0 ? 1 : 0);
            return new double[]{this.fluid[i], Math.min(1.0, depth / 0.3)};
         }
      } else {
         return null;
      }
   }

   public void corners(double[] min, double[] max, List<double[]> out) {
      this.corners(min, max, out, null);
   }

   void corners(double[] min, double[] max, List<double[]> out, List<Integer> materials) {
      double[][] ends = new double[][]{{min[0], min[2]}, {max[0], min[2]}, {min[0], max[2]}, {max[0], max[2]}};
      double lx = Double.POSITIVE_INFINITY;
      double hx = Double.NEGATIVE_INFINITY;
      double lz = Double.POSITIVE_INFINITY;
      double hz = Double.NEGATIVE_INFINITY;

      for (double[] e : ends) {
         double gx = this.gx(e[0], e[1]);
         double gz = this.gz(e[0], e[1]);
         lx = Math.min(lx, gx);
         hx = Math.max(hx, gx);
         lz = Math.min(lz, gz);
         hz = Math.max(hz, gz);
      }

      double ly = this.gy(min[1]);
      double hy = this.gy(max[1]);

      for (int cy = Math.max((int)Math.floor(ly) - 1, this.sy - this.below); cy <= Math.min((int)Math.floor(hy) + 1, this.sy + this.above); cy++) {
         for (int cz = Math.max((int)Math.floor(lz) - 1, this.sz - this.radius); cz <= Math.min((int)Math.floor(hz) + 1, this.sz + this.radius); cz++) {
            for (int cx = Math.max((int)Math.floor(lx) - 1, this.sx - this.radius); cx <= Math.min((int)Math.floor(hx) + 1, this.sx + this.radius); cx++) {
               int i = this.index(cx, cy, cz);
               if (i >= 0 && this.boxes[i] != null) {
                  for (double[] b : this.boxes[i]) {
                     double x0 = cx + b[0];
                     double x1 = cx + b[3];
                     double y0 = cy + b[1];
                     double y1 = cy + b[4];
                     double z0 = cz + b[2];
                     double z1 = cz + b[5];
                     if (!(x1 < lx) && !(x0 > hx) && !(y1 < ly) && !(y0 > hy) && !(z1 < lz) && !(z0 > hz)) {
                        boolean cube = full(b);
                        double[][] span = new double[][]{{x0, y0, z0}, {x1, y1, z1}};

                        for (int axis = 0; axis < 3; axis++) {
                           for (int k = 0; k < 4; k++) {
                              double[] from = new double[3];
                              double[] to = new double[3];
                              int a1 = (axis + 1) % 3;
                              int a2 = (axis + 2) % 3;
                              if (cube) {
                                 int[] c1 = new int[]{cx, cy, cz};
                                 int[] c2 = new int[]{cx, cy, cz};
                                 c1[a1] += (k & 1) == 0 ? -1 : 1;
                                 c2[a2] += (k >> 1 & 1) == 0 ? -1 : 1;
                                 if (this.full(c1[0], c1[1], c1[2]) || this.full(c2[0], c2[1], c2[2])) {
                                    continue;
                                 }
                              }

                              from[axis] = span[0][axis];
                              to[axis] = span[1][axis];
                              from[a1] = to[a1] = span[k & 1][a1];
                              from[a2] = to[a2] = span[k >> 1 & 1][a2];
                              int count = Math.max(1, (int)Math.ceil((to[axis] - from[axis]) / 0.2));

                              for (int n = 0; n <= count; n++) {
                                 if (axis <= 0 || n != 0 && n != count) {
                                    double f = (double)n / count;
                                    double gx = from[0] + (to[0] - from[0]) * f;
                                    double gy = from[1] + (to[1] - from[1]) * f;
                                    double gz = from[2] + (to[2] - from[2]) * f;
                                    double[] body = this.toBody(gx - this.fx, gz - this.fz);
                                    out.add(new double[]{body[0], gy - this.fy, body[1]});
                                    if (materials != null) {
                                       materials.add(Integer.valueOf(this.surface[i]));
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   boolean full(int cx, int cy, int cz) {
      int i = this.index(cx, cy, cz);
      if (i >= 0 && this.boxes[i] != null) {
         for (double[] b : this.boxes[i]) {
            if (full(b)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public SurrenderGround ground() {
      int size = 5;
      int r = 2;
      double[] floor = new double[size * size];
      double[] ceiling = new double[size * size];

      for (int dz = -r; dz <= r; dz++) {
         for (int dx = -r; dx <= r; dx++) {
            int index = (dz + r) * size + dx + r;
            double top = Double.NEGATIVE_INFINITY;

            for (int cy = 2; cy >= -3; cy--) {
               int i = this.index(dx, cy, dz);
               if (i >= 0 && this.boxes[i] != null) {
                  double high = Double.NEGATIVE_INFINITY;
                  double low = Double.POSITIVE_INFINITY;

                  for (double[] b : this.boxes[i]) {
                     high = Math.max(high, cy + b[4]);
                     low = Math.min(low, cy + b[1]);
                  }

                  if ((!(low - this.fy > 0.3) || !this.hollow(dx, cy - 1, dz, low)) && high - this.fy <= 2.05) {
                     top = high;
                     break;
                  }
               }
            }

            double f = Double.isFinite(top) ? top - this.fy : -4.0;
            double c = 4.0;

            for (int cyx = 0; cyx <= 4; cyx++) {
               int i = this.index(dx, cyx, dz);
               if (i >= 0 && this.boxes[i] != null) {
                  double low = Double.POSITIVE_INFINITY;

                  for (double[] b : this.boxes[i]) {
                     low = Math.min(low, cyx + b[1]);
                  }

                  if (low - this.fy > f + 0.05) {
                     c = Math.min(c, low - this.fy);
                     break;
                  }
               }
            }

            floor[index] = f;
            ceiling[index] = c;
         }
      }

      return SurrenderGround.of(this.fx, this.fz, this.yaw, floor, ceiling);
   }

   boolean hollow(int dx, int cy, int dz, double bottom) {
      int i = this.index(dx, cy, dz);
      if (i >= 0 && this.boxes[i] != null) {
         double high = Double.NEGATIVE_INFINITY;

         for (double[] b : this.boxes[i]) {
            high = Math.max(high, cy + b[4]);
         }

         return high < bottom - 0.01;
      } else {
         return true;
      }
   }

   public String encode() {
      String cached = this.encoded;
      if (cached != null) {
         return cached;
      } else {
         StringBuilder out = new StringBuilder(512);
         out.append(
            String.format(
               Locale.ROOT,
               "%d/%d/%d/%d/%d/%d/%d/%d/%d/%d/",
               Math.round(this.fx * 1000.0),
               Math.round(this.fy * 1000.0),
               Math.round(this.fz * 1000.0),
               Math.round(this.yaw * 10.0),
               this.radius,
               this.below,
               this.above,
               this.sx,
               this.sy,
               this.sz
            )
         );
         String last = null;
         int run = 0;
         int cells = this.nx * this.nz * this.ny;

         for (int i = 0; i <= cells; i++) {
            String token = i < cells ? this.token(i) : null;
            if (token != null && token.equals(last)) {
               run++;
            } else {
               if (last != null) {
                  if (run > 1) {
                     out.append(run);
                  }

                  out.append(last);
               }

               last = token;
               run = 1;
            }
         }

         this.encoded = out.toString();
         return this.encoded;
      }
   }

   String token(int i) {
      String f = this.fluid[i] == 0 ? "" : (this.fluid[i] == 1 ? "w" : "l") + (char)(48 + this.level[i]);
      if (this.boxes[i] == null) {
         return f.isEmpty() ? "." : "(" + f + ")";
      } else if (this.boxes[i].length == 1 && full(this.boxes[i][0]) && f.isEmpty()) {
         return String.valueOf("#ijsho".charAt(this.surface[i]));
      } else {
         StringBuilder out = new StringBuilder("[").append(this.surface[i]).append(f);

         for (double[] b : this.boxes[i]) {
            for (int k = 0; k < 6; k++) {
               out.append("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_".charAt((int)Math.rint((b[k] + 0.5) * 16.0)));
            }
         }

         return out.append(']').toString();
      }
   }

   static boolean full(double[] b) {
      return b[0] == 0.0 && b[1] == 0.0 && b[2] == 0.0 && b[3] == 1.0 && b[4] == 1.0 && b[5] == 1.0;
   }

   public static RagdollTerrain decode(String text) {
      if (text != null && !text.isEmpty() && text.length() <= 20000) {
         try {
            String[] head = text.split("/", 11);
            if (head.length != 11) {
               return null;
            } else {
               int fx = headerInt(head[0]);
               int fy = headerInt(head[1]);
               int fz = headerInt(head[2]);
               int yaw = headerInt(head[3]);
               int radius = headerInt(head[4]);
               int below = headerInt(head[5]);
               int above = headerInt(head[6]);
               if (radius >= 1 && radius <= 8 && below >= 0 && below <= 16 && above >= 0 && above <= 8) {
                  int sx = headerInt(head[7]);
                  int sy = headerInt(head[8]);
                  int sz = headerInt(head[9]);
                  if (fx >= 0
                     && fx <= 1000
                     && fy >= 0
                     && fy <= 1000
                     && fz >= 0
                     && fz <= 1000
                     && sx >= -64
                     && sx <= 64
                     && sy >= -64
                     && sy <= 64
                     && sz >= -64
                     && sz <= 64) {
                     String body = head[10];
                     int nx = radius * 2 + 1;
                     int cells = nx * nx * (below + above + 1);
                     int cell = 0;
                     int pos = 0;
                     List<RagdollTerrain.DecodedRun> runs = new ArrayList<>();

                     while (pos < body.length()) {
                        long count = 0L;
                        int start = pos;

                        while (pos < body.length() && body.charAt(pos) >= '0' && body.charAt(pos) <= '9') {
                           count = count * 10L + (body.charAt(pos++) - '0');
                           if (count > cells - cell) {
                              return null;
                           }
                        }

                        if (pos == start) {
                           count = 1L;
                        }

                        if (pos >= body.length() || count <= 0L || count > cells - cell) {
                           return null;
                        }

                        char c = body.charAt(pos);
                        int end = pos + 1;
                        if (c == '[' || c == '(') {
                           end = body.indexOf(c == '[' ? 93 : 41, pos);
                           if (end < 0) {
                              return null;
                           }

                           end++;
                        }

                        runs.add(decodeRun(body, pos, end, (int)count));
                        cell += (int)count;
                        pos = end;
                     }

                     if (cell != cells) {
                        return null;
                     } else {
                        RagdollTerrain.Builder b = new RagdollTerrain.Builder(fx / 1000.0, fy / 1000.0, fz / 1000.0, yaw / 10.0, radius, below, above);
                        b.shift(sx, sy, sz);
                        cell = 0;

                        for (RagdollTerrain.DecodedRun run : runs) {
                           int end = cell + run.count();
                           Arrays.fill(b.boxes, cell, end, run.boxes());
                           Arrays.fill(b.surface, cell, end, run.surface());
                           Arrays.fill(b.fluid, cell, end, run.fluid());
                           Arrays.fill(b.level, cell, end, run.level());
                           cell = end;
                        }

                        return b.build();
                     }
                  } else {
                     return null;
                  }
               } else {
                  return null;
               }
            }
         } catch (RuntimeException var23) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static int headerInt(String text) {
      int start = !text.isEmpty() && text.charAt(0) == '-' ? 1 : 0;
      if (start == text.length()) {
         throw new IllegalArgumentException("Empty terrain header integer");
      } else {
         for (int i = start; i < text.length(); i++) {
            if (text.charAt(i) < '0' || text.charAt(i) > '9') {
               throw new IllegalArgumentException("Invalid terrain header integer");
            }
         }

         return Integer.parseInt(text);
      }
   }

   private static RagdollTerrain.DecodedRun decodeRun(String text, int start, int end, int count) {
      char c = text.charAt(start);
      if (c == '.' && end == start + 1) {
         return new RagdollTerrain.DecodedRun(count, null, (byte)0, (byte)0, (byte)0);
      } else {
         int kind = "#ijsho".indexOf(c);
         if (kind >= 0 && end == start + 1) {
            return new RagdollTerrain.DecodedRun(count, new double[][]{{0.0, 0.0, 0.0, 1.0, 1.0, 1.0}}, (byte)kind, (byte)0, (byte)0);
         } else if ((c == '[' || c == '(') && text.charAt(end - 1) == (c == '[' ? 93 : 41)) {
            int p = start + 1;
            int stop = end - 1;
            int fluid = 0;
            int level = 0;
            kind = 0;
            if (c == '[') {
               if (p >= stop || text.charAt(p) < '0' || text.charAt(p) > '5') {
                  throw new IllegalArgumentException("Invalid terrain surface");
               }

               kind = text.charAt(p++) - '0';
            }

            if (p < stop && (text.charAt(p) == 'w' || text.charAt(p) == 'l')) {
               if (p + 1 >= stop || text.charAt(p + 1) < '1' || text.charAt(p + 1) > '8') {
                  throw new IllegalArgumentException("Invalid terrain fluid level");
               }

               fluid = text.charAt(p) == 'w' ? 1 : 2;
               level = text.charAt(p + 1) - '0';
               p += 2;
            }

            if (c != '(') {
               int coordinates = stop - p;
               if (coordinates >= 6 && coordinates % 6 == 0 && coordinates / 6 <= 16) {
                  double[][] boxes = new double[coordinates / 6][];

                  for (int i = 0; i < boxes.length; i++) {
                     double[] box = new double[6];

                     for (int k = 0; k < 6; k++) {
                        int d = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_".indexOf(text.charAt(p++));
                        if (d < 0 || d > 32.0) {
                           throw new IllegalArgumentException("Invalid terrain coordinate");
                        }

                        box[k] = d / 16.0 - 0.5;
                     }

                     if (box[3] <= box[0] || box[4] <= box[1] || box[5] <= box[2]) {
                        throw new IllegalArgumentException("Invalid terrain box bounds");
                     }

                     boxes[i] = box;
                  }

                  return new RagdollTerrain.DecodedRun(count, boxes, (byte)kind, (byte)fluid, (byte)level);
               } else {
                  throw new IllegalArgumentException("Invalid terrain shape count");
               }
            } else if (fluid != 0 && p == stop) {
               return new RagdollTerrain.DecodedRun(count, null, (byte)kind, (byte)fluid, (byte)level);
            } else {
               throw new IllegalArgumentException("Invalid terrain fluid token");
            }
         } else {
            throw new IllegalArgumentException("Invalid terrain token");
         }
      }
   }

   public static final class Builder {
      final double fx;
      final double fy;
      final double fz;
      final double yaw;
      final int radius;
      final int below;
      final int above;
      final int nx;
      final int ny;
      int sx;
      int sy;
      int sz;
      final double[][][] boxes;
      final byte[] surface;
      final byte[] fluid;
      final byte[] level;

      Builder(double fx, double fy, double fz, double yaw, int radius, int below, int above) {
         this.fx = Math.rint(RagdollTerrain.clamp(fx, 0.0, 1.0) * 1000.0) / 1000.0;
         this.fy = Math.rint(RagdollTerrain.clamp(fy, 0.0, 1.0) * 1000.0) / 1000.0;
         this.fz = Math.rint(RagdollTerrain.clamp(fz, 0.0, 1.0) * 1000.0) / 1000.0;
         this.yaw = Math.rint(Double.isFinite(yaw) ? yaw * 10.0 : 0.0) / 10.0;
         this.radius = radius;
         this.below = below;
         this.above = above;
         this.nx = radius * 2 + 1;
         this.ny = below + above + 1;
         int cells = this.nx * this.nx * this.ny;
         this.boxes = new double[cells][][];
         this.surface = new byte[cells];
         this.fluid = new byte[cells];
         this.level = new byte[cells];
      }

      public int radius() {
         return this.radius;
      }

      public int below() {
         return this.below;
      }

      public int above() {
         return this.above;
      }

      public int shiftX() {
         return this.sx;
      }

      public int shiftY() {
         return this.sy;
      }

      public int shiftZ() {
         return this.sz;
      }

      public RagdollTerrain.Builder shift(int x, int y, int z) {
         this.sx = Math.max(-64, Math.min(64, x));
         this.sy = Math.max(-64, Math.min(64, y));
         this.sz = Math.max(-64, Math.min(64, z));
         return this;
      }

      int index(int dx, int dy, int dz) {
         return Math.abs(dx) <= this.radius && Math.abs(dz) <= this.radius && dy >= -this.below && dy <= this.above
            ? ((dy + this.below) * this.nx + dz + this.radius) * this.nx + dx + this.radius
            : -1;
      }

      public RagdollTerrain.Builder solid(int dx, int dy, int dz, double[][] shape, int kind) {
         int i = this.index(dx, dy, dz);
         if (i >= 0 && shape != null && shape.length != 0) {
            List<double[]> out = new ArrayList<>();

            for (double[] b : shape) {
               if (b != null && b.length >= 6 && out.size() < 16) {
                  double[] q = new double[6];

                  for (int k = 0; k < 6; k++) {
                     q[k] = Math.rint(RagdollTerrain.clamp(b[k], -0.5, 1.5) * 16.0) / 16.0;
                  }

                  if (!(q[3] - q[0] < 1.0E-6) && !(q[4] - q[1] < 1.0E-6) && !(q[5] - q[2] < 1.0E-6)) {
                     out.add(q);
                  }
               }
            }

            if (out.isEmpty()) {
               return this;
            } else {
               this.boxes[i] = out.toArray(new double[0][]);
               this.surface[i] = (byte)Math.max(0, Math.min(5, kind));
               return this;
            }
         } else {
            return this;
         }
      }

      public RagdollTerrain.Builder fluid(int dx, int dy, int dz, int kind, double height) {
         int i = this.index(dx, dy, dz);
         if (i >= 0 && kind != 0) {
            this.fluid[i] = (byte)kind;
            this.level[i] = (byte)Math.max(1, Math.min(8, (int)Math.round(RagdollTerrain.clamp(height, 0.0, 1.0) * 8.0)));
            return this;
         } else {
            return this;
         }
      }

      public RagdollTerrain build() {
         return new RagdollTerrain(
            this.fx,
            this.fy,
            this.fz,
            this.yaw,
            this.radius,
            this.below,
            this.above,
            this.sx,
            this.sy,
            this.sz,
            (double[][][])this.boxes.clone(),
            (byte[])this.surface.clone(),
            (byte[])this.fluid.clone(),
            (byte[])this.level.clone()
         );
      }
   }

   private record DecodedRun(int count, double[][] boxes, byte surface, byte fluid, byte level) {
   }

   public static final class Hit {
      public double depth;
      public double nx;
      public double ny;
      public double nz;
      public double friction;
      public double bounce;
      public double drag;
   }
}
