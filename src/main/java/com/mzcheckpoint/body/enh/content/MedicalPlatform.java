/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh.content;

import java.util.UUID;

public interface MedicalPlatform {
   boolean loaded(String var1);

   void syncPatient(UUID var1);

   void syncConsciousness(UUID var1, boolean var2);

   void registerContent();
}
