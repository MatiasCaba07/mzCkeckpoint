/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public record SurrenderEvent(int tick, SurrenderEvent.Type type, int part, double strength, int hand, String key) implements Comparable<SurrenderEvent> {
   public static final int NO_HAND = 0;
   public static final int LEFT = 1;
   public static final int RIGHT = 2;
   public static final int HEAD = 0;
   public static final int LEFT_ARM = 1;
   public static final int LEFT_LEG = 2;
   public static final int LEFT_FOOT = 3;
   public static final int BODY = 4;
   public static final int RIGHT_ARM = 5;
   public static final int RIGHT_LEG = 6;
   public static final int RIGHT_FOOT = 7;

   public SurrenderEvent(int tick, SurrenderEvent.Type type, int part, double strength, int hand, String key) {
      if (tick < 0) {
         tick = 0;
      }

      if (type == null) {
         throw new IllegalArgumentException("Event type required");
      } else {
         if (part < -1 || part > 7) {
            part = -1;
         }

         strength = Double.isFinite(strength) ? Math.max(0.0, Math.min(1.0, strength)) : 0.0;
         if (hand < 0 || hand > 2) {
            hand = 0;
         }

         if (key == null) {
            key = "";
         }

         this.tick = tick;
         this.type = type;
         this.part = part;
         this.strength = strength;
         this.hand = hand;
         this.key = key;
      }
   }

   public static SurrenderEvent of(int tick, SurrenderEvent.Type type) {
      return new SurrenderEvent(tick, type, -1, 0.0, 0, "");
   }

   public static SurrenderEvent of(int tick, SurrenderEvent.Type type, int part, double strength) {
      return new SurrenderEvent(tick, type, part, strength, 0, "");
   }

   public static SurrenderEvent of(int tick, SurrenderEvent.Type type, int part, double strength, String key) {
      return new SurrenderEvent(tick, type, part, strength, 0, key);
   }

   public static SurrenderEvent item(int tick, int hand, String key) {
      return new SurrenderEvent(tick, SurrenderEvent.Type.ITEM, -1, 1.0, hand, key);
   }

   public int compareTo(SurrenderEvent other) {
      int order = Integer.compare(this.tick, other.tick);
      return order != 0 ? order : Integer.compare(this.type.ordinal(), other.type.ordinal());
   }

   public static enum Type {
      CONTACT,
      IMPACT,
      WOUND,
      SHOT,
      BLOOD,
      SOUND,
      FALL,
      ITEM,
      NO_RETURN,
      DEATH;
   }
}
