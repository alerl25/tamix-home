package com.tamix.home.logica;

import java.util.Calendar;
import java.util.Locale;

/** Saludo, hora y fecha en español de España. */
public final class Textos {
    private static final String[] DIAS = {"Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado"};
    private static final String[] MESES = {"enero", "febrero", "marzo", "abril", "mayo", "junio", "julio",
            "agosto", "septiembre", "octubre", "noviembre", "diciembre"};

    private Textos() {}

    public static String saludo(int hora, String nombre) {
        String s = hora < 6 || hora >= 21 ? "Buenas noches" : hora < 14 ? "Buenos días" : "Buenas tardes";
        String n = nombre == null ? "" : nombre.trim();
        return n.isEmpty() ? s : s + ", " + n;
    }

    public static String hora(Calendar c, boolean de24) {
        int h = c.get(Calendar.HOUR_OF_DAY), m = c.get(Calendar.MINUTE);
        if (de24) return String.format(Locale.ROOT, "%02d:%02d", h, m);
        return String.format(Locale.ROOT, "%d:%02d", h % 12 == 0 ? 12 : h % 12, m);
    }

    public static String dia(Calendar c) { return DIAS[c.get(Calendar.DAY_OF_WEEK) - 1]; }

    public static String fecha(Calendar c) {
        return c.get(Calendar.DAY_OF_MONTH) + " de " + MESES[c.get(Calendar.MONTH)];
    }
}
