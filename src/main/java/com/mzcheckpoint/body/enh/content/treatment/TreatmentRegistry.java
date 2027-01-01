/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh.content.treatment;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

public final class TreatmentRegistry<C, S> {
   private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9/._-]+");
   private final Map<String, TreatmentDefinition<C, S>> definitions = new LinkedHashMap<>();
   private boolean frozen;

   public synchronized void register(TreatmentDefinition<C, S> definition) {
      Objects.requireNonNull(definition);
      if (this.frozen) {
         throw new IllegalStateException("Register treatment definitions before the first lookup");
      } else if (definition.id() != null && ID.matcher(definition.id()).matches()) {
         Objects.requireNonNull(definition.selector());
         Objects.requireNonNull(definition.method());
         if (definition.parts() == null || definition.parts().isEmpty() || definition.parts().stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Treatment must declare its supported parts");
         } else if (definition.method() == ApplicationMethod.INJECTION && definition.parts().stream().anyMatch(part -> !part.injectionSite())) {
            throw new IllegalArgumentException("Injection treatments must declare only injection sites");
         } else if (TreatmentPolicy.inventoryFree(definition.selector()) && definition.method() != ApplicationMethod.REMOVAL) {
            throw new IllegalArgumentException("Inventory-free removal must use the removal method");
         } else if (this.definitions.putIfAbsent(definition.id(), definition) != null) {
            throw new IllegalArgumentException("Duplicate treatment ID: " + definition.id());
         }
      } else {
         throw new IllegalArgumentException("Treatment ID must be namespaced: " + definition.id());
      }
   }

   public synchronized TreatmentDefinition<C, S> get(String id) {
      this.frozen = true;
      return this.definitions.get(id);
   }

   public synchronized TreatmentDefinition<C, S> resolve(S source) {
      this.frozen = true;
      if (source == null) {
         return null;
      } else {
         TreatmentDefinition<C, S> selected = null;

         for (TreatmentDefinition<C, S> definition : this.definitions.values()) {
            if (definition.matches(source)) {
               if (selected != null) {
                  return null;
               }

               selected = definition;
            }
         }

         return selected;
      }
   }

   public synchronized List<TreatmentDefinition<C, S>> definitions() {
      return List.copyOf(this.definitions.values());
   }
}
