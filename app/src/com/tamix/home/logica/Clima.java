package com.tamix.home.logica;

/** Códigos de tiempo de la OMM (los que da Open-Meteo) pasados a texto y a un dibujo. */
public final class Clima {
    public enum Dibujo { SOL, LUNA, SOL_NUBE, NUBE, NIEBLA, LLUVIA, NIEVE, TORMENTA }

    private Clima() {}

    public static String texto(int codigo) {
        if (codigo == 0) return "Despejado";
        if (codigo == 1) return "Poco nuboso";
        if (codigo == 2) return "Intervalos de nubes";
        if (codigo == 3) return "Cubierto";
        if (codigo == 45 || codigo == 48) return "Niebla";
        if (codigo >= 51 && codigo <= 57) return "Llovizna";
        if (codigo >= 61 && codigo <= 67) return "Lluvia";
        if (codigo >= 71 && codigo <= 77) return "Nieve";
        if (codigo >= 80 && codigo <= 82) return "Chubascos";
        if (codigo == 85 || codigo == 86) return "Chubascos de nieve";
        if (codigo >= 95 && codigo <= 99) return "Tormenta";
        return "";
    }

    public static Dibujo dibujo(int codigo, boolean dia) {
        if (codigo == 0 || codigo == 1) return dia ? Dibujo.SOL : Dibujo.LUNA;
        if (codigo == 2) return dia ? Dibujo.SOL_NUBE : Dibujo.NUBE;
        if (codigo == 45 || codigo == 48) return Dibujo.NIEBLA;
        if ((codigo >= 51 && codigo <= 67) || (codigo >= 80 && codigo <= 82)) return Dibujo.LLUVIA;
        if ((codigo >= 71 && codigo <= 77) || codigo == 85 || codigo == 86) return Dibujo.NIEVE;
        if (codigo >= 95 && codigo <= 99) return Dibujo.TORMENTA;
        return Dibujo.NUBE;
    }

    /** «13° Despejado · Málaga · 8° / 17°». Sin texto de estado si el código no se conoce. */
    public static String linea(int temp, int codigo, String ciudad, int min, int max) {
        String t = texto(codigo);
        return temp + "°" + (t.isEmpty() ? "" : " " + t) + " · " + ciudad + " · " + min + "° / " + max + "°";
    }

    /** Dato guardado: «temp;min;max;codigo;dia;cuando». Devuelve null si no cuadra. */
    public static long[] leer(String s) {
        if (s == null) return null;
        String[] p = s.split(";");
        if (p.length != 6) return null;
        long[] r = new long[6];
        try {
            for (int i = 0; i < 6; i++) r[i] = Long.parseLong(p[i]);
        } catch (NumberFormatException e) {
            return null;
        }
        return r[0] < -90 || r[0] > 70 ? null : r;
    }
}
