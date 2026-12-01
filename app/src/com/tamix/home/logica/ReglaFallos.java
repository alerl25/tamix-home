package com.tamix.home.logica;

import java.util.ArrayList;
import java.util.List;

/**
 * Regla de la guarda: 3 fallos en 5 minutos apartan Tamix Home una hora.
 * Adaptada de CrashMath y Safe de FireFrame (MIT, Copyright (c) 2026 CJ Dyas). Ver THIRD_PARTY.md.
 */
public final class ReglaFallos {
    public static final long VENTANA_MS = 5 * 60 * 1000;
    public static final long APARTADO_MS = 60 * 60 * 1000;
    public static final int LIMITE = 3;
    private static final int GUARDAR = 5;

    private ReglaFallos() {}

    public static boolean demasiados(long[] fallos, long ahora) {
        int recientes = 0;
        for (long t : fallos) if (t <= ahora && ahora - t <= VENTANA_MS) recientes++;
        return recientes >= LIMITE;
    }

    /** Texto «t1,t2,…» con el fallo nuevo y solo los últimos. Lo ilegible se descarta. */
    public static String anadir(String texto, long ahora) {
        List<Long> l = new ArrayList<>();
        for (long t : leer(texto)) l.add(t);
        l.add(ahora);
        while (l.size() > GUARDAR) l.remove(0);
        StringBuilder b = new StringBuilder();
        for (long t : l) b.append(b.length() > 0 ? "," : "").append(t);
        return b.toString();
    }

    public static long[] leer(String texto) {
        if (texto == null) return new long[0];
        List<Long> l = new ArrayList<>();
        for (String s : texto.split(",")) {
            try {
                l.add(Long.parseLong(s.trim()));
            } catch (NumberFormatException ilegible) {
                // se descarta
            }
        }
        long[] r = new long[l.size()];
        for (int i = 0; i < r.length; i++) r[i] = l.get(i);
        return r;
    }

    /** Si el reloj salta hacia atrás (arranque sin hora), el apartado no se alarga más de una hora. */
    public static boolean apartado(long hasta, long ahora) {
        return hasta > ahora && hasta - ahora <= APARTADO_MS;
    }
}
