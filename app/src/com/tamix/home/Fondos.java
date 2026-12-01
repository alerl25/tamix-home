package com.tamix.home;

import com.tamix.home.logica.OrdenApps;

/** Catálogo de fondos incluidos (origen y licencia en FONDOS.md) y cuál acompaña a cada cosa. */
final class Fondos {
    static final String[][] TODOS = {
            {"cine", "Sala de cine"}, {"salon", "Noche de series"}, {"salon-dia", "Salón de día"},
            {"ciudad", "Ciudad de noche"}, {"ciudad-dia", "Ciudad al amanecer"},
            {"estadio", "Estadio"}, {"proyector", "Proyector de cine"}, {"concierto", "Concierto"},
            {"bahia", "Bahía iluminada"}, {"tierra", "La Tierra de noche"}, {"aurora", "Aurora desde el espacio"},
            {"boreal", "Aurora boreal"}, {"via-lactea", "Vía Láctea"}, {"playa", "Atardecer en la playa"},
            {"costa", "Costa desde el aire"}, {"carretera", "Carretera en otoño"}, {"dunas", "Dunas"},
            {"lago", "Lago Esmeralda"}, {"alpes", "Alpes"}, {"otono", "Otoño en la montaña"},
            {"noche-futbol", "Noche de fútbol"}, {"f1", "Parrilla de salida"},
            {"tenis", "Pista central"}, {"combate", "Noche de combate"},
    };
    private static final String[] DE_DIA = {"lago", "playa", "costa", "alpes", "carretera", "otono", "dunas"};
    private static final String[] DE_NOCHE = {"bahia", "boreal", "via-lactea", "tierra", "aurora", "concierto"};

    private Fondos() {}

    /** Cada app, siempre la misma foto; una de día y otra de noche. */
    static String deApp(String paquete, boolean noche) {
        switch (paquete) {
            case OrdenApps.PRIME: return noche ? "aurora" : "costa";
            case OrdenApps.YOUTUBE: return noche ? "concierto" : "playa";
            case OrdenApps.DOWNLOADER: return noche ? "via-lactea" : "lago";
            case "com.tamix.iptv": return noche ? "cine" : "proyector";
            default:
                String[] l = noche ? DE_NOCHE : DE_DIA;
                return l[(paquete.hashCode() & 0x7fffffff) % l.length];
        }
    }

    static String deMasApps(boolean noche) {
        return noche ? "tierra" : "alpes";
    }
}
