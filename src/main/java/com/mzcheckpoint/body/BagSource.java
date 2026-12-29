package com.mzcheckpoint.body;

/**
 * Vías de entrada a la bolsa (§12.8.6, decisión D7). La capacidad máxima es una entrada por vía, es decir 3 en total:
 * un brazo perdido (mano secundaria), las grebas y las botas. Una vía nueva necesita aprobación de diseño.
 */
public enum BagSource {
    OFFHAND_ARM_LOSS("offhand"),
    ARMOR_LEGGINGS("leggings"),
    ARMOR_BOOTS("boots");

    private final String key;
    BagSource(String key) { this.key = key; }
    public String key() { return key; }

    public static BagSource fromKey(String k) {
        for (BagSource s : values()) if (s.key.equals(k)) return s;
        return null;
    }
}
