/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class SurrenderTension {
   public static final float APPROACH = 0.22F;
   public static final float ARMOR = 0.4F;
   public static final float READY = 0.55F;
   public static final float PEAK = 0.92F;

   private SurrenderTension() {
   }

   public static SurrenderTension.Marks marks(SurrenderClip clip, SurrenderSetup setup, double lead) {
      double point = Double.NaN;
      double contact = Double.NaN;
      double end = clip.duration(setup);

      for (SurrenderEvent e : clip.events(setup)) {
         if (e.type() == SurrenderEvent.Type.NO_RETURN && Double.isNaN(point)) {
            point = e.tick();
         }

         if (e.type() == SurrenderEvent.Type.DEATH) {
            end = Math.min(end, (double)e.tick());
         }
      }

      if (Double.isNaN(point)) {
         point = lead + (end - lead) * 0.8;
      }

      for (SurrenderEvent e : clip.events(setup)) {
         if (e.type() == SurrenderEvent.Type.CONTACT && e.tick() >= lead && e.tick() < point && Double.isNaN(contact)) {
            contact = e.tick();
         }
      }

      if (Double.isNaN(contact) || contact - lead < 4.0) {
         contact = lead + (point - lead) * 0.5;
      }

      return new SurrenderTension.Marks(lead, contact, point, end);
   }

   static double smooth(double x) {
      double t = Math.max(0.0, Math.min(1.0, x));
      return t * t * (3.0 - 2.0 * t);
   }

   public static float approach(double elapsed) {
      return (float)(0.1 + 0.1199999988079071 * smooth(elapsed / 60.0));
   }

   public static float level(SurrenderTension.Marks m, double tick, long seed) {
      if (!(tick >= 0.0)) {
         return approach(0.0);
      } else if (tick < m.lead()) {
         return (float)(0.22F + 0.18F * smooth(tick / Math.max(1.0, m.lead())));
      } else {
         double base = m.lead() > 0.0 ? 0.4F : 0.22F;
         if (tick < m.contact()) {
            return (float)(base + (0.55F - base) * smooth((tick - m.lead()) / Math.max(1.0, m.contact() - m.lead())));
         } else if (tick < m.point()) {
            double u = (tick - m.contact()) / Math.max(1.0, m.point() - m.contact());
            double phase = (seed & 1023L) / 1023.0 * Math.PI * 2.0;
            double waves = (0.055 * Math.sin(tick * Math.PI * 2.0 / 36.0 + phase) + 0.025 * Math.sin(tick * Math.PI * 2.0 / 6.5 + phase * 1.7))
               * Math.sin(Math.PI * Math.min(1.0, u * 1.15));
            return (float)Math.max(0.0, Math.min(1.0, 0.55F + 0.37F * smooth(u) + waves));
         } else {
            return 0.92F;
         }
      }
   }

   public record Marks(double lead, double contact, double point, double end) {
   }
}
