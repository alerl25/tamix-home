package com.tamix.home;

import com.tamix.home.logica.OrdenApps;

/**
 * Catálogo de fondos incluidos y cuál acompaña a cada cosa. Son campos de color generados por
 * tools/fondos.py (sin fotos ni imágenes de terceros; ver FONDOS.md).
 */
final class Fondos {
    static final String[][] TODOS = {
            {"tinta", "Tinta"}, {"grafito", "Grafito"}, {"humo", "Humo"}, {"niebla", "Niebla"},
            {"eclipse", "Eclipse"}, {"alba", "Alba"}, {"brasa", "Brasa"}, {"ascua", "Ascua"},
    };
    private static final String[] DE_DIA = {"grafito", "niebla", "alba", "ascua"};
    private static final String[] DE_NOCHE = {"tinta", "humo", "eclipse", "brasa"};
    /** Fotos retiradas el 10-dic-2026 y el campo que las sustituye si alguien la tenía elegida. */
    private static final String[][] RETIRADAS = {
            {"cine", "brasa"}, {"proyector", "ascua"}, {"salon", "humo"}, {"salon-dia", "niebla"},
            {"ciudad", "eclipse"}, {"ciudad-dia", "alba"}, {"estadio", "grafito"}, {"noche-futbol", "tinta"},
            {"concierto", "brasa"}, {"bahia", "eclipse"}, {"tierra", "tinta"}, {"aurora", "eclipse"},
            {"boreal", "humo"}, {"via-lactea", "tinta"}, {"playa", "ascua"}, {"costa", "alba"},
            {"carretera", "grafito"}, {"dunas", "ascua"}, {"lago", "niebla"}, {"alpes", "alba"},
            {"otono", "grafito"}, {"f1", "brasa"}, {"tenis", "grafito"}, {"combate", "brasa"},
    };

    private Fondos() {}

    /** El fondo guardado, traducido si era una de las fotos retiradas; si no se conoce, según lo enfocado. */
    static String vigente(String guardado) {
        if (guardado == null || guardado.isEmpty() || FotoDia.VALOR.equals(guardado)) return guardado == null ? Prefs.SEGUN_FOCO : guardado;
        for (String[] f : TODOS) if (f[0].equals(guardado)) return guardado;
        for (String[] r : RETIRADAS) if (r[0].equals(guardado)) return r[1];
        return Prefs.SEGUN_FOCO;
    }

    /** Cada app, siempre el mismo fondo; uno de día y otro de noche. */
    static String deApp(String paquete, boolean noche) {
        switch (paquete) {
            case OrdenApps.PRIME: return noche ? "eclipse" : "alba";
            case OrdenApps.YOUTUBE: return noche ? "brasa" : "ascua";
            case OrdenApps.DOWNLOADER: return noche ? "humo" : "niebla";
            case "com.tamix.iptv": return noche ? "brasa" : "ascua";
            default:
                String[] l = noche ? DE_NOCHE : DE_DIA;
                return l[(paquete.hashCode() & 0x7fffffff) % l.length];
        }
    }

    static String deMasApps(boolean noche) {
        return noche ? "tinta" : "grafito";
    }

    /** Sin nada enfocado que mande. */
    static String base(boolean noche) {
        return noche ? "tinta" : "grafito";
    }
}
