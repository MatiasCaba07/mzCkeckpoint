package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Facing;

/**
 * Las cuatro vias radiales son la misma, girada (sin clases de Minecraft). En el marco local la via va hacia +v y u es la distancia lateral;
 * para la via sur coincide con el mundo (u = x, v = z).
 */
public enum PriestellaFrame {
    SUR, NORTE, ESTE, OESTE;

    /** Eje que corresponde a un punto: el cuarto de ciudad cuyo eje le queda mas cerca. */
    public static PriestellaFrame at(double x, double z) {
        if (Math.abs(z) >= Math.abs(x)) return z >= 0 ? SUR : NORTE;
        return x >= 0 ? ESTE : OESTE;
    }

    public static PriestellaFrame of(int x, int z) { return at(x + 0.5, z + 0.5); }

    public int u(int x, int z) { return switch (this) { case SUR -> x; case NORTE -> -1 - x; case ESTE -> -1 - z; case OESTE -> z; }; }
    public int v(int x, int z) { return switch (this) { case SUR -> z; case NORTE -> -1 - z; case ESTE -> x; case OESTE -> -1 - x; }; }
    public int x(int u, int v) { return switch (this) { case SUR -> u; case NORTE -> -1 - u; case ESTE -> v; case OESTE -> -1 - v; }; }
    public int z(int u, int v) { return switch (this) { case SUR -> v; case NORTE -> -1 - v; case ESTE -> -1 - u; case OESTE -> u; }; }

    // posiciones continuas (entidades)
    public double localU(double x, double z) { return switch (this) { case SUR -> x; case NORTE -> -x; case ESTE -> -z; case OESTE -> z; }; }
    public double localV(double x, double z) { return switch (this) { case SUR -> z; case NORTE -> -z; case ESTE -> x; case OESTE -> -x; }; }
    public double worldX(double u, double v) { return switch (this) { case SUR -> u; case NORTE -> -u; case ESTE -> v; case OESTE -> -v; }; }
    public double worldZ(double u, double v) { return switch (this) { case SUR -> v; case NORTE -> -v; case ESTE -> -u; case OESTE -> u; }; }

    /** Orientacion local llevada al mundo. */
    public Facing turn(Facing f) {
        if (f == Facing.NINGUNO || this == SUR) return f;
        return switch (this) {
            case NORTE -> switch (f) { case NORTE -> Facing.SUR; case SUR -> Facing.NORTE; case ESTE -> Facing.OESTE; default -> Facing.ESTE; };
            case ESTE -> switch (f) { case SUR -> Facing.ESTE; case ESTE -> Facing.NORTE; case NORTE -> Facing.OESTE; default -> Facing.SUR; };
            default -> switch (f) { case SUR -> Facing.OESTE; case ESTE -> Facing.SUR; case NORTE -> Facing.ESTE; default -> Facing.NORTE; };
        };
    }
}
