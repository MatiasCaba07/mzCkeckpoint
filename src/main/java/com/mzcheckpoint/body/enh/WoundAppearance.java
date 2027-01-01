/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public final class WoundAppearance {
   public static final int STRIDE = 6;
   public static final int SCAR_STRIDE = 2;
   public static final int SCAR_HEADER = Integer.MIN_VALUE;
   public static final int MAX_WORDS = 417;

   private WoundAppearance() {
   }

   private static int q(float f) {
      return Math.round(MedicalState.bounded(f, 1.0F) * 255.0F);
   }

   private static float f(int value, int shift) {
      return (value >>> shift & 0xFF) / 255.0F;
   }

   public static int devices(MedicalState state) {
      int bits = 0;

      for (BodyPart part : BodyPart.values()) {
         int i = part.ordinal();
         if (part.injectionSite() && state.tourniquets[i] > 0) {
            bits |= 1 << i;
         }

         if (part.limb() && state.splinted[i] && state.fractures[i] > 0) {
            bits |= 1 << i + 8;
         }
      }

      return bits;
   }

   public static int devices(int packed) {
      return packed >= 0 && packed <= 65535 ? packed & 61030 : 0;
   }

   public static boolean tourniquet(int devices, BodyPart part) {
      return part.injectionSite() && (devices & 1 << part.ordinal()) != 0;
   }

   public static boolean splint(int devices, BodyPart part) {
      return part.limb() && (devices & 1 << part.ordinal() + 8) != 0;
   }

   public static int[] encode(MedicalState state) {
      List<Wound> visible = state.wounds
         .all()
         .stream()
         .filter(
            w -> !w.internal()
               && (w.healing < 1.0F || w.dressing != Wound.Dressing.NONE)
               && (w.kind != Wound.Kind.BURN || w.area > 0.0F || w.dressing != Wound.Dressing.NONE)
         )
         .toList();
      List<ScarLedger.Scar> scars = state.wounds.scars.all();
      int[] words = new int[visible.size() * 6 + (scars.isEmpty() ? 0 : 1 + scars.size() * 2)];
      int index = 0;

      for (Wound w : visible) {
         words[index++] = w.id;
         words[index++] = w.part.ordinal() | w.kind.ordinal() << 3 | w.dressing.ordinal() << 6;
         words[index++] = w.origin.located() ? q(w.origin.x()) | q(w.origin.y()) << 8 | q(w.origin.z()) << 16 : -1;
         words[index++] = q(w.severity) | q(w.depth) << 8 | q(w.healing) << 16 | q(w.area) << 24;
         words[index++] = q(w.cleanliness) | q(w.wetness) << 8 | q(w.saturation) << 16 | q(w.integrity) << 24;
         words[index++] = q(w.openness) | q(w.sutures) << 8 | q(w.infection) << 16;
      }

      if (!scars.isEmpty()) {
         words[index++] = -2147483648 | scars.size();

         for (ScarLedger.Scar scar : scars) {
            words[index++] = scar.part().ordinal() | q(scar.size()) << 8;
            words[index++] = q(scar.x()) | q(scar.y()) << 8 | q(scar.z()) << 16;
         }
      }

      return words;
   }

   public static List<WoundAppearance.Mark> decode(int[] words) {
      if (words.length > 417) {
         return List.of();
      } else {
         ArrayList<WoundAppearance.Mark> result = new ArrayList<>();
         HashSet<Integer> ids = new HashSet<>();

         for (int i = 0; i < words.length; i += 6) {
            if (words[i] < 0) {
               return decodeScars(words, i, result) ? List.copyOf(result) : List.of();
            }

            if (i + 6 > words.length) {
               return List.of();
            }

            int id = words[i];
            int header = words[i + 1];
            int position = words[i + 2];
            int kind = header >>> 3 & 7;
            int dressing = header >>> 6 & 3;
            if (id <= 0
               || !ids.add(id)
               || header < 0
               || header > 255
               || kind >= Wound.Kind.values().length
               || kind == Wound.Kind.INTERNAL.ordinal()
               || position < -1
               || position > 16777215
               || words[i + 5] < 0
               || words[i + 5] > 16777215) {
               return List.of();
            }

            InjuryOrigin origin = position < 0
               ? InjuryOrigin.UNKNOWN
               : new InjuryOrigin(InjuryOrigin.Cause.UNKNOWN, true, f(position, 0), f(position, 8), f(position, 16));
            result.add(
               new WoundAppearance.Mark(
                  id,
                  BodyPart.of(header & 7),
                  Wound.Kind.values()[kind],
                  Wound.Dressing.values()[dressing],
                  origin,
                  f(words[i + 3], 0),
                  f(words[i + 3], 8),
                  f(words[i + 3], 16),
                  f(words[i + 3], 24),
                  f(words[i + 4], 0),
                  f(words[i + 4], 8),
                  f(words[i + 4], 16),
                  f(words[i + 4], 24),
                  f(words[i + 5], 0),
                  f(words[i + 5], 8),
                  f(words[i + 5], 16)
               )
            );
         }

         return List.copyOf(result);
      }
   }

   private static boolean decodeScars(int[] words, int start, List<WoundAppearance.Mark> result) {
      int header = words[start];
      int count = header & 0xFF;
      if ((header & -256) == Integer.MIN_VALUE && count != 0 && count <= 16 && start + 1 + count * 2 == words.length) {
         for (int n = 0; n < count; n++) {
            int shape = words[start + 1 + n * 2];
            int position = words[start + 2 + n * 2];
            if (shape < 0 || shape > 65535 || (shape & 248) != 0 || position < 0 || position > 16777215) {
               return false;
            }

            float size = f(shape, 8);
            InjuryOrigin origin = new InjuryOrigin(InjuryOrigin.Cause.UNKNOWN, true, f(position, 0), f(position, 8), f(position, 16));
            result.add(
               new WoundAppearance.Mark(
                  -(n + 1),
                  BodyPart.of(shape & 7),
                  Wound.Kind.CUT,
                  Wound.Dressing.NONE,
                  origin,
                  size,
                  size,
                  1.0F,
                  0.0F,
                  1.0F,
                  0.0F,
                  0.0F,
                  1.0F,
                  0.0F,
                  1.0F,
                  0.0F
               )
            );
         }

         return true;
      } else {
         return false;
      }
   }

   public record Mark(
      int id,
      BodyPart part,
      Wound.Kind kind,
      Wound.Dressing dressing,
      InjuryOrigin origin,
      float severity,
      float depth,
      float healing,
      float area,
      float cleanliness,
      float wetness,
      float saturation,
      float integrity,
      float openness,
      float sutures,
      float infection
   ) {
      public boolean scar() {
         return this.id < 0;
      }
   }
}
