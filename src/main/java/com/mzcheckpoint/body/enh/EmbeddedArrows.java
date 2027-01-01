/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class EmbeddedArrows {
   public static final int LIMIT = 64;
   public static final int PAYLOAD_LIMIT = 16384;
   public static final EmbeddedArrows.State EMPTY = new EmbeddedArrows.State(0, List.of());
   public static final EmbeddedArrows.Anchor UNLOCATED = new EmbeddedArrows.Anchor(-1, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F);
   private static final BodyMesh WIDE = localMesh(false);
   private static final BodyMesh SLIM = localMesh(true);

   private EmbeddedArrows() {
   }

   private static boolean unit(float value) {
      return Float.isFinite(value) && value >= 0.0F && value <= 1.0F;
   }

   private static BodyMesh localMesh(boolean slim) {
      BodyMesh.Frame[] frames = new BodyMesh.Frame[6];
      Arrays.fill(frames, BodyMesh.Frame.identity());
      return BodyRig.mesh(frames, slim);
   }

   public static BodyMesh.Point local(EmbeddedArrows.Anchor anchor, boolean slim) {
      BodyMesh.Box box = (slim ? SLIM : WIDE).boxes().get(anchor.part);
      return new BodyMesh.Point(
         box.min().x() + anchor.x * (box.max().x() - box.min().x()),
         box.min().y() + anchor.y * (box.max().y() - box.min().y()),
         box.min().z() + anchor.z * (box.max().z() - box.min().z())
      );
   }

   public static BodyMesh.Point renderOrigin(EmbeddedArrows.Anchor anchor, boolean slim) {
      return local(anchor, slim).subtract(anchor.direction().scale(0.175));
   }

   public static String encode(EmbeddedArrows.State state) {
      if (state.count == 0) {
         return "";
      } else {
         StringBuilder text = new StringBuilder().append(state.count);

         for (EmbeddedArrows.Anchor a : state.anchors) {
            text.append(';')
               .append(a.part)
               .append(',')
               .append(a.x)
               .append(',')
               .append(a.y)
               .append(',')
               .append(a.z)
               .append(',')
               .append(a.dx)
               .append(',')
               .append(a.dy)
               .append(',')
               .append(a.dz);
         }

         return text.toString();
      }
   }

   public static EmbeddedArrows.State decode(String text) {
      if (text != null && !text.isEmpty() && text.length() <= 16384) {
         try {
            String[] rows = text.split(";", -1);
            if (rows.length > 65) {
               return EMPTY;
            } else {
               int count = Integer.parseInt(rows[0]);
               ArrayList<EmbeddedArrows.Anchor> anchors = new ArrayList<>();

               for (int i = 1; i < rows.length; i++) {
                  String[] cells = rows[i].split(",", -1);
                  if (cells.length != 7) {
                     return EMPTY;
                  }

                  anchors.add(
                     new EmbeddedArrows.Anchor(
                        Integer.parseInt(cells[0]),
                        Float.parseFloat(cells[1]),
                        Float.parseFloat(cells[2]),
                        Float.parseFloat(cells[3]),
                        Float.parseFloat(cells[4]),
                        Float.parseFloat(cells[5]),
                        Float.parseFloat(cells[6])
                     )
                  );
               }

               return new EmbeddedArrows.State(count, anchors);
            }
         } catch (IllegalArgumentException var6) {
            return EMPTY;
         }
      } else {
         return EMPTY;
      }
   }

   public record Anchor(int part, float x, float y, float z, float dx, float dy, float dz) {
      public Anchor(int part, float x, float y, float z, float dx, float dy, float dz) {
         if (part >= -1
            && part < 8
            && EmbeddedArrows.unit(x)
            && EmbeddedArrows.unit(y)
            && EmbeddedArrows.unit(z)
            && Float.isFinite(dx)
            && Float.isFinite(dy)
            && Float.isFinite(dz)) {
            double length = Math.sqrt((double)dx * dx + (double)dy * dy + (double)dz * dz);
            if (!(length < 1.0E-8) && Double.isFinite(length)) {
               dx = (float)(dx / length);
               dy = (float)(dy / length);
               dz = (float)(dz / length);
               this.part = part;
               this.x = x;
               this.y = y;
               this.z = z;
               this.dx = dx;
               this.dy = dy;
               this.dz = dz;
            } else {
               throw new IllegalArgumentException("Invalid arrow direction");
            }
         } else {
            throw new IllegalArgumentException("Invalid arrow attachment");
         }
      }

      public BodyMesh.Point direction() {
         return new BodyMesh.Point(this.dx, this.dy, this.dz);
      }

      public boolean located() {
         return this.part >= 0;
      }
   }

   public record State(int count, List<EmbeddedArrows.Anchor> anchors) {
      public State(int count, List<EmbeddedArrows.Anchor> anchors) {
         anchors = List.copyOf(anchors);
         if (count >= 0 && anchors.size() <= count && anchors.size() <= 64) {
            this.count = count;
            this.anchors = anchors;
         } else {
            throw new IllegalArgumentException("Invalid arrow count");
         }
      }

      public List<EmbeddedArrows.Anchor> located() {
         return this.anchors.stream().filter(EmbeddedArrows.Anchor::located).toList();
      }

      public EmbeddedArrows.State reconcile(int actual) {
         actual = Math.max(0, actual);
         if (actual <= this.count) {
            int removed = Math.max(0, this.count - actual);
            int unknown = this.count - this.anchors.size();
            int drop = Math.min(this.anchors.size(), Math.max(0, removed - unknown));
            return actual == this.count ? this : new EmbeddedArrows.State(actual, this.anchors.subList(drop, this.anchors.size()));
         } else {
            ArrayList<EmbeddedArrows.Anchor> next = new ArrayList<>(this.anchors);

            for (int i = 0; i < Math.min(64, actual - this.count); i++) {
               next.add(EmbeddedArrows.UNLOCATED);
            }

            return new EmbeddedArrows.State(actual, next.subList(Math.max(0, next.size() - 64), next.size()));
         }
      }

      public EmbeddedArrows.State append(int actual, EmbeddedArrows.Anchor anchor) {
         EmbeddedArrows.State previous = this.reconcile(Math.max(0, actual - 1));
         if (actual <= 0) {
            return previous.reconcile(actual);
         } else {
            ArrayList<EmbeddedArrows.Anchor> next = new ArrayList<>(previous.anchors);
            next.add(anchor == null ? EmbeddedArrows.UNLOCATED : anchor);
            if (next.size() > 64) {
               next.remove(0);
            }

            return new EmbeddedArrows.State(actual, next);
         }
      }
   }
}
