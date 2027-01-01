/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh.content.treatment;

import com.mzcheckpoint.body.enh.content.MedicalAction;
import com.mzcheckpoint.body.enh.BodyPart;
import java.util.Set;

public interface TreatmentDefinition<C, S> {
   String id();

   MedicalAction selector();

   boolean matches(S var1);

   Set<BodyPart> parts();

   ApplicationMethod method();

   String refusal(C var1, S var2, BodyPart var3);

   int durationTicks(S var1);

   int itemCost(S var1);

   boolean systemic();

   TreatmentResult apply(C var1, S var2, BodyPart var3);
}
