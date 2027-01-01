/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SurrenderClips {
   private static final Map<String, SurrenderClip> CLIPS = Collections.synchronizedMap(new LinkedHashMap<>());
   private static final Map<String, SurrenderClip> WRAPPED = Collections.synchronizedMap(new LinkedHashMap<>());

   private SurrenderClips() {
   }

   public static SurrenderClip register(SurrenderClip clip) {
      if (clip != null && clip.id() != null && clip.id().matches("[a-z0-9_.]{1,48}")) {
         SurrenderClip previous = CLIPS.putIfAbsent(clip.id(), clip);
         if (previous != null && previous != clip) {
            throw new IllegalStateException("Duplicate surrender clip " + clip.id());
         } else {
            return clip;
         }
      } else {
         throw new IllegalArgumentException("Invalid surrender clip id");
      }
   }

   public static SurrenderClip get(String id) {
      if (id == null) {
         return null;
      } else if (id.startsWith("armor:")) {
         SurrenderClip cached = WRAPPED.get(id);
         if (cached != null) {
            return cached;
         } else {
            SurrenderClip base = CLIPS.get(id.substring("armor:".length()));
            if (base == null) {
               return null;
            } else {
               SurrenderArmorClip wrapped = new SurrenderArmorClip(base);
               WRAPPED.put(id, wrapped);
               return wrapped;
            }
         }
      } else {
         return CLIPS.get(id);
      }
   }

   public static Collection<SurrenderClip> all() {
      synchronized (CLIPS) {
         return List.copyOf(CLIPS.values());
      }
   }

   static {
      SurrenderBareClips.register();
      SurrenderDeathClip.register();
   }
}
