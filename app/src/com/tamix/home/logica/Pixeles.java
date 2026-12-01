package com.tamix.home.logica;

/** Cuentas sobre píxeles ARGB: desenfoque, saturación y color dominante. */
public final class Pixeles {
    private Pixeles() {}

    /** Tres pasadas de caja: se parece a una gaussiana de sigma ≈ radio. Bordes repetidos. */
    public static void desenfocar(int[] px, int w, int h, int radio) {
        int[] tmp = new int[px.length];
        for (int k = 0; k < 3; k++) {
            caja(px, tmp, w, h, radio);
            caja(tmp, px, h, w, radio);
        }
    }

    /** Pasa por filas y escribe transpuesto. */
    private static void caja(int[] in, int[] out, int w, int h, int r) {
        int d = 2 * r + 1;
        for (int y = 0; y < h; y++) {
            int o = y * w, a = 0, b = 0, c = 0;
            for (int i = -r; i <= r; i++) {
                int p = in[o + Math.max(0, Math.min(w - 1, i))];
                a += p >> 16 & 255;
                b += p >> 8 & 255;
                c += p & 255;
            }
            for (int x = 0; x < w; x++) {
                out[x * h + y] = 0xFF000000 | (a / d) << 16 | (b / d) << 8 | c / d;
                int s = in[o + Math.max(0, x - r)], e = in[o + Math.min(w - 1, x + r + 1)];
                a += (e >> 16 & 255) - (s >> 16 & 255);
                b += (e >> 8 & 255) - (s >> 8 & 255);
                c += (e & 255) - (s & 255);
            }
        }
    }

    public static void saturar(int[] px, float s, float brillo) {
        for (int i = 0; i < px.length; i++) {
            int p = px[i];
            float r = p >> 16 & 255, g = p >> 8 & 255, b = p & 255, l = .213f * r + .715f * g + .072f * b;
            px[i] = p & 0xFF000000 | tope((l + (r - l) * s) * brillo) << 16
                    | tope((l + (g - l) * s) * brillo) << 8 | tope((l + (b - l) * s) * brillo);
        }
    }

    private static int tope(float v) {
        return v < 0 ? 0 : v > 255 ? 255 : Math.round(v);
    }

    /** Color vivo más presente (por tono, pesado por saturación); si todo es gris, un azul noche. */
    public static int dominante(int[] px) {
        double[] peso = new double[12], r = new double[12], g = new double[12], b = new double[12];
        for (int p : px) {
            if ((p >>> 24) < 128) continue;
            int cr = p >> 16 & 255, cg = p >> 8 & 255, cb = p & 255;
            int mx = Math.max(cr, Math.max(cg, cb)), mn = Math.min(cr, Math.min(cg, cb)), d = mx - mn;
            if (mx < 40 || d < 30) continue;
            double t = mx == cr ? ((cg - cb) / (double) d + 6) % 6
                    : mx == cg ? (cb - cr) / (double) d + 2 : (cr - cg) / (double) d + 4;
            int k = (int) (t * 2) % 12;
            double w = d / 255.0;
            peso[k] += w;
            r[k] += cr * w;
            g[k] += cg * w;
            b[k] += cb * w;
        }
        int m = 0;
        for (int k = 1; k < 12; k++) if (peso[k] > peso[m]) m = k;
        if (peso[m] < 1) return 0xFF2A3A68;
        return 0xFF000000 | (int) Math.round(r[m] / peso[m]) << 16
                | (int) Math.round(g[m] / peso[m]) << 8 | (int) Math.round(b[m] / peso[m]);
    }

    /** Mezcla hacia negro (f menor que 0) o blanco (f mayor que 0). */
    public static int matiz(int c, float f) {
        int to = f < 0 ? 0 : 255;
        float k = Math.abs(f);
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        return 0xFF000000 | Math.round(r + (to - r) * k) << 16 | Math.round(g + (to - g) * k) << 8
                | Math.round(b + (to - b) * k);
    }
}
