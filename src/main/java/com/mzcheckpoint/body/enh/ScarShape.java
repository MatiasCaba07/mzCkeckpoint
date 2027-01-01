/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public record ScarShape(float u, float v, float du, float dv, float half, float width, int stitches, float stitchHalf, float stitchWidth) {
   public static final float PIXEL = 0.0625F;
   public static final float MARGIN = 0.0075F;
   public static final float MIN_HALF = 0.0125F;

   public static double angle(WoundAppearance.Mark mark) {
      int hash = mix(mark.part().ordinal() * -1640531527 ^ quantize(mark.severity()) * -2048144789);
      hash = mix(hash ^ quantize(mark.origin().x()) * -1028477387);
      hash = mix(hash ^ quantize(mark.origin().y()) * 668265263);
      hash = mix(hash ^ quantize(mark.origin().z()) * 374761393);
      return (hash >>> 8) * 1.8725351414619643E-7;
   }

   public static ScarShape fit(WoundAppearance.Mark mark, float u0, float u1, float v0, float v1, float pu, float pv) {
      double angle = angle(mark);
      float du = (float)Math.cos(angle);
      float dv = (float)Math.sin(angle);
      float size = MedicalState.bounded(mark.severity(), 1.0F);
      float width = (0.055F + 0.035F * size) * 0.0625F;
      float stitchHalf = (0.16F + 0.08F * size) * 0.0625F;
      float stitchWidth = width * 0.7F;
      float cross = Math.max(width, stitchHalf);
      float half = (0.45F + 1.3F * size) * 0.9F * 0.0625F;
      float roomU = (u1 - u0) * 0.5F - 0.0075F - Math.abs(dv) * cross;
      float roomV = (v1 - v0) * 0.5F - 0.0075F - Math.abs(du) * cross;
      if (Math.abs(du) > 1.0E-4F) {
         half = Math.min(half, roomU / Math.abs(du) - stitchWidth);
      }

      if (Math.abs(dv) > 1.0E-4F) {
         half = Math.min(half, roomV / Math.abs(dv) - stitchWidth);
      }

      if (half >= 0.0125F && !(roomU < 0.0F) && !(roomV < 0.0F)) {
         float extentU = Math.abs(du) * (half + stitchWidth) + Math.abs(dv) * cross;
         float extentV = Math.abs(dv) * (half + stitchWidth) + Math.abs(du) * cross;
         float u = clamp(pu, u0 + 0.0075F + extentU, u1 - 0.0075F - extentU);
         float v = clamp(pv, v0 + 0.0075F + extentV, v1 - 0.0075F - extentV);
         int stitches = Math.max(2, Math.min(5, Math.round(2.0F * half / 0.053125F)));
         return new ScarShape(u, v, du, dv, half, width, stitches, stitchHalf, stitchWidth);
      } else {
         return null;
      }
   }

   public float stitch(int index) {
      return this.half * (-0.7F + 1.4F * index / (this.stitches - 1));
   }

   private static int quantize(float value) {
      return Math.round(MedicalState.bounded(value, 1.0F) * 255.0F);
   }

   private static int mix(int value) {
      value = (value ^ value >>> 16) * 2146121005;
      value = (value ^ value >>> 15) * -2073254261;
      return value ^ value >>> 16;
   }

   private static float clamp(float value, float low, float high) {
      return low > high ? (low + high) * 0.5F : Math.max(low, Math.min(high, value));
   }
}
