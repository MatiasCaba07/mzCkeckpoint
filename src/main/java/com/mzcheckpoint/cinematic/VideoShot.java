package com.mzcheckpoint.cinematic;

/**
 * Prototipo de video del Jardin: la toma, en matematica pura (sin clases de Minecraft; se prueba con tools/.../VideoShotSim).
 * 48 fotogramas a 24 FPS = 2 s. Una sola toma continua: la camara arranca detras del jugador, mirando hacia Echidna,
 * y lo rodea hasta quedar de frente a 3/4 (se ve la cara y las capas de la skin). Todo depende SOLO del numero de fotograma.
 */
public final class VideoShot {
    private VideoShot() {}

    public static final int FPS = 24, FRAMES = 48;
    /** Azimut respecto de la direccion jugador -> Echidna: 180 = detras del jugador, 0 = delante. */
    public static final double AZ_FROM = 165, AZ_TO = 35, DIST_FROM = 3.4, DIST_TO = 2.1;
    /** Altura de la camara sobre los ojos del jugador. */
    public static final double UP_FROM = 0.65, UP_TO = 0.05;

    public static final class Frame {
        public double camX, camY, camZ, lookX, lookY, lookZ;
        public float headYaw, headPitch;
    }

    /** Ojos del jugador (px,py,pz) y ojos de Echidna (ex,ey,ez). */
    public static void frame(int n, double px, double py, double pz, double ex, double ey, double ez, Frame o) {
        double u = smooth(Math.max(0, Math.min(FRAMES - 1, n)) / (double) (FRAMES - 1));
        float toEch = ViewMath.yawTo(px, pz, ex, ez);
        double az = Math.toRadians(toEch + lerp(AZ_FROM, AZ_TO, u)), dist = lerp(DIST_FROM, DIST_TO, u);
        o.camX = px - Math.sin(az) * dist;
        o.camZ = pz + Math.cos(az) * dist;
        o.camY = py + lerp(UP_FROM, UP_TO, u);
        double k = 0.55 * (1 - u);                       // al principio mira hacia Echidna, al final al rostro
        o.lookX = lerp(px, ex, k);
        o.lookY = lerp(py, ey, k) - 0.10;
        o.lookZ = lerp(pz, ez, k);
        o.headYaw = toEch + (float) (22 * smooth((u - 0.45) / 0.55));          // gira la cabeza hacia la camara
        float pitch = ViewMath.pitchTo(px, py, pz, ex, ey, ez);
        o.headPitch = (float) lerp(Math.max(-20, Math.min(20, pitch)), 0, u);
    }

    static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
}
