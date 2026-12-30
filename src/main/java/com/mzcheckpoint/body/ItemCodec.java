package com.mzcheckpoint.body;

/** Convierte un objeto a texto y de vuelta. La implementación de Minecraft usa el códec de ItemStack. */
public interface ItemCodec<T> {
    String encode(T item);
    /** Devuelve null si no se puede leer (el texto original se conserva en la bolsa). */
    T decode(String text);
}
