package com.mzcheckpoint.rpg;

/** Atributos propios (no usan los niveles de Minecraft). Cada nivel cuesta 1 punto. Agregar solo al final. */
public enum RpgAttribute {
    VIGOR("vigor", 10),
    AGUANTE("aguante", 5),
    FUERZA("fuerza", 5);

    public final String id;
    public final int max;

    RpgAttribute(String id, int max) { this.id = id; this.max = max; }
}
