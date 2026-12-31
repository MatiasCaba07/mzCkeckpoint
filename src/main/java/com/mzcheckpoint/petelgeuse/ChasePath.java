package com.mzcheckpoint.petelgeuse;

/** Recorrido de la huida: puntos en el mundo (x, y de los pies, z) medidos por distancia recorrida. Lo usan servidor y cliente. */
public final class ChasePath {
    private final double[] p, len;

    public ChasePath(double[] points) {
        p = points;
        len = new double[points.length / 3];
        for (int i = 1; i < len.length; i++) len[i] = len[i - 1] + Math.sqrt(sq(i, 0) + sq(i, 1) + sq(i, 2));
    }

    private double sq(int i, int k) { double d = p[i * 3 + k] - p[(i - 1) * 3 + k]; return d * d; }

    public double length() { return len[len.length - 1]; }
    public double[] points() { return p; }

    /** Punto a distancia s; fuera del recorrido sigue en linea recta. */
    public double[] at(double s) {
        int i = 1;
        while (i < len.length - 1 && s > len[i]) i++;
        double k = (s - len[i - 1]) / Math.max(0.001, len[i] - len[i - 1]);
        double[] out = new double[3];
        for (int c = 0; c < 3; c++) out[c] = p[(i - 1) * 3 + c] + (p[i * 3 + c] - p[(i - 1) * 3 + c]) * k;
        return out;
    }

    /** Direccion horizontal de avance en s. */
    public double[] dir(double s) {
        double[] a = at(s - 1), b = at(s + 1);
        double x = b[0] - a[0], z = b[2] - a[2], n = Math.max(0.001, Math.hypot(x, z));
        return new double[] {x / n, z / n};
    }
}
