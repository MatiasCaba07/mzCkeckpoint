/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.nio.ByteBuffer;
import java.util.Base64;
import java.util.List;

public record AppearancePayload(List<WoundAppearance.Mark> marks, int devices) {
   public static final AppearancePayload EMPTY = new AppearancePayload(List.of(), 0);
   public static final int MAX_BYTES = 1672;

   public static String encode(MedicalState state) {
      int[] words = WoundAppearance.encode(state);
      int devices = WoundAppearance.devices(state);
      if (words.length == 0 && devices == 0) {
         return "";
      } else {
         ByteBuffer bytes = ByteBuffer.allocate((words.length + 1) * 4);
         bytes.putInt(devices);

         for (int word : words) {
            bytes.putInt(word);
         }

         return Base64.getEncoder().encodeToString(bytes.array());
      }
   }

   public static AppearancePayload decode(String encoded) {
      if (!encoded.isEmpty() && encoded.length() <= 2232) {
         try {
            byte[] bytes = Base64.getDecoder().decode(encoded);
            if (bytes.length >= 4 && bytes.length <= 1672 && bytes.length % 4 == 0) {
               ByteBuffer buffer = ByteBuffer.wrap(bytes);
               int devices = buffer.getInt();
               if (devices != WoundAppearance.devices(devices)) {
                  return EMPTY;
               } else {
                  int[] words = new int[buffer.remaining() / 4];

                  for (int i = 0; i < words.length; i++) {
                     words[i] = buffer.getInt();
                  }

                  List<WoundAppearance.Mark> marks = WoundAppearance.decode(words);
                  return words.length > 0 && marks.isEmpty() ? EMPTY : new AppearancePayload(marks, devices);
               }
            } else {
               return EMPTY;
            }
         } catch (IllegalArgumentException var6) {
            return EMPTY;
         }
      } else {
         return EMPTY;
      }
   }
}
