package com.mzcheckpoint.cinematic;

/** La toma del prototipo: continua (sin saltos), a distancia segura de la cabeza, termina de frente. */
public final class VideoShotSim {
    private static int checks, fails;
    private static void check(boolean ok, String what) { checks++; if (!ok) { fails++; System.out.println("FALLA: " + what); } }

    public static void main(String[] args) {
        java.util.Random r = new java.util.Random(7);
        for (int run = 0; run < 500; run++) {
            double px = r.nextDouble() * 8 - 4, py = 130 + r.nextDouble(), pz = r.nextDouble() * 8 - 4;
            double a = r.nextDouble() * Math.PI * 2, d = 2 + r.nextDouble() * 8;
            double ex = px + Math.cos(a) * d, ey = py + r.nextDouble() - 0.5, ez = pz + Math.sin(a) * d;
            VideoShot.Frame f = new VideoShot.Frame(), prev = new VideoShot.Frame();
            for (int n = 0; n < VideoShot.FRAMES; n++) {
                VideoShot.frame(n, px, py, pz, ex, ey, ez, f);
                double head = Math.hypot(f.camX - px, f.camZ - pz);
                check(head >= VideoShot.DIST_TO - 1e-6 && head <= VideoShot.DIST_FROM + 1e-6, "distancia " + head);
                if (n > 0) {
                    double step = Math.sqrt(sq(f.camX - prev.camX) + sq(f.camY - prev.camY) + sq(f.camZ - prev.camZ));
                    check(step < 0.3, "salto de camara " + step);
                    check(Math.abs(wrap(f.headYaw - prev.headYaw)) < 2, "salto de cabeza");
                }
                VideoShot.Frame t = prev; prev = f; f = t;
            }
            double fx = ex - px, fz = ez - pz, cx = prev.camX - px, cz = prev.camZ - pz;
            check(fx * cx + fz * cz > 0, "el ultimo fotograma no esta delante del jugador");
        }
        System.out.println("VideoShotSim: " + checks + " comprobaciones, " + fails + " fallos");
        if (fails > 0) System.exit(1);
    }

    private static double sq(double v) { return v * v; }
    private static float wrap(float d) { d %= 360; return d > 180 ? d - 360 : d < -180 ? d + 360 : d; }
}
