package com.mzcheckpoint.body;

/** Las ocho partes del cuerpo (DANO_LOCALIZADO_ETAPA1.md §3.1). Lógica pura: sin clases de Minecraft. */
public enum BodyPart {
    HEAD("head", true, 0),
    TORSO("torso", true, 0),
    ARM_L("arm_l", false, -1),
    ARM_R("arm_r", false, 1),
    LEG_L("leg_l", false, -1),
    LEG_R("leg_r", false, 1),
    FOOT_L("foot_l", false, -1),
    FOOT_R("foot_r", false, 1);

    public static final int COUNT = 8;
    private static final BodyPart[] ALL = values();

    private final String key;
    private final boolean vital;
    private final int side;

    BodyPart(String key, boolean vital, int side) {
        this.key = key;
        this.vital = vital;
        this.side = side;
    }

    /** Clave estable para archivos de configuración y mensajes (no cambia aunque cambie el nombre del enum). */
    public String key() { return key; }
    /** Cabeza y torso: a 0 el jugador muere, sin ventana crítica. */
    public boolean isVital() { return vital; }
    public boolean isLimb() { return !vital; }
    /** -1 izquierda, 1 derecha, 0 sin lado. */
    public int side() { return side; }
    public boolean isArm() { return this == ARM_L || this == ARM_R; }
    public boolean isLeg() { return this == LEG_L || this == LEG_R; }
    public boolean isFoot() { return this == FOOT_L || this == FOOT_R; }

    /** El pie del mismo lado de una pierna. */
    public BodyPart footOfLeg() {
        if (this == LEG_L) return FOOT_L;
        if (this == LEG_R) return FOOT_R;
        throw new IllegalStateException(this + " no es una pierna");
    }

    /** La pierna del mismo lado de un pie. */
    public BodyPart legOfFoot() {
        if (this == FOOT_L) return LEG_L;
        if (this == FOOT_R) return LEG_R;
        throw new IllegalStateException(this + " no es un pie");
    }

    /** La misma parte del otro lado (brazos, piernas, pies). */
    public BodyPart opposite() {
        switch (this) {
            case ARM_L: return ARM_R;
            case ARM_R: return ARM_L;
            case LEG_L: return LEG_R;
            case LEG_R: return LEG_L;
            case FOOT_L: return FOOT_R;
            case FOOT_R: return FOOT_L;
            default: throw new IllegalStateException(this + " no tiene lado opuesto");
        }
    }

    public static BodyPart[] all() { return ALL.clone(); }

    public static BodyPart fromKey(String key) {
        for (BodyPart p : ALL) if (p.key.equals(key)) return p;
        return null;
    }
}
