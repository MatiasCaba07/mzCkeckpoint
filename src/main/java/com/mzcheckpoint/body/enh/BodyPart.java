/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public enum BodyPart {
   HEAD,
   LEFT_ARM,
   LEFT_LEG,
   LEFT_FOOT,
   BODY,
   RIGHT_ARM,
   RIGHT_LEG,
   RIGHT_FOOT;

   private static final BodyPart[] VALUES = values();

   public static BodyPart of(int ordinal) {
      return VALUES[ordinal];
   }

   public boolean limb() {
      return this != HEAD && this != BODY;
   }

   public boolean injectionSite() {
      return this == LEFT_ARM || this == RIGHT_ARM || this == LEFT_LEG || this == RIGHT_LEG;
   }

   public BodyPart tourniquetSite() {
      return this == LEFT_FOOT ? LEFT_LEG : (this == RIGHT_FOOT ? RIGHT_LEG : this);
   }
}
