package com.tamix.home;

import com.tamix.home.logica.Clima;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Tiempo de la ciudad elegida, de Open-Meteo (sin cuenta ni clave). Datos: Open-Meteo.com, CC BY 4.0. */
final class Tiempo {
    static final long CADA_MS = 30 * 60_000L;

    static final class Sitio {
        final String nombre, detalle;
        final double lat, lon;

        Sitio(String nombre, String detalle, double lat, double lon) {
            this.nombre = nombre;
            this.detalle = detalle;
            this.lat = lat;
            this.lon = lon;
        }
    }

    private Tiempo() {}

    /** «temp;min;max;codigo;dia;cuando» (lo que entiende Clima.leer), o null sin red. */
    static String pedir(double lat, double lon) {
        String t = Red.texto(String.format(Locale.ROOT, "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f"
                + "&current=temperature_2m,weather_code,is_day&daily=temperature_2m_max,temperature_2m_min"
                + "&timezone=auto&forecast_days=1", lat, lon), 16 * 1024);
        if (t == null) return null;
        try {
            JSONObject o = new JSONObject(t), a = o.getJSONObject("current"), d = o.getJSONObject("daily");
            String r = Math.round(a.getDouble("temperature_2m")) + ";" + Math.round(d.getJSONArray("temperature_2m_min").getDouble(0))
                    + ";" + Math.round(d.getJSONArray("temperature_2m_max").getDouble(0)) + ";" + a.getInt("weather_code")
                    + ";" + a.getInt("is_day") + ";" + System.currentTimeMillis();
            return Clima.leer(r) == null ? null : r;
        } catch (JSONException raro) {
            return null;
        }
    }

    /** Busca una población por nombre. Lista vacía si no hay o no hay red. */
    static List<Sitio> buscar(String nombre) {
        List<Sitio> r = new ArrayList<>();
        try {
            String t = Red.texto("https://geocoding-api.open-meteo.com/v1/search?count=6&language=es&format=json&name="
                    + URLEncoder.encode(nombre, "UTF-8"), 64 * 1024);
            if (t == null) return r;
            JSONArray l = new JSONObject(t).optJSONArray("results");
            for (int i = 0; l != null && i < l.length(); i++) {
                JSONObject o = l.getJSONObject(i);
                String n = limpio(o.optString("name")), zona = limpio(o.optString("admin1")), pais = limpio(o.optString("country"));
                double lat = o.getDouble("latitude"), lon = o.getDouble("longitude");
                if (n.isEmpty() || Math.abs(lat) > 90 || Math.abs(lon) > 180) continue;
                r.add(new Sitio(n, (zona.isEmpty() ? "" : zona + " · ") + pais, lat, lon));
            }
        } catch (JSONException | java.io.UnsupportedEncodingException raro) {
            r.clear();
        }
        return r;
    }

    /**
     * Población aproximada según la conexión a Internet, o null. Orientativa: con las operadoras españolas
     * suele salir la ciudad donde la operadora registra la línea, no la casa. Por eso solo se propone.
     */
    static Sitio detectar() {
        String t = Red.texto("https://ipwho.is/?fields=success,city,region,country,latitude,longitude", 8 * 1024);
        if (t == null) return null;
        try {
            JSONObject o = new JSONObject(t);
            String n = limpio(o.optString("city"));
            double lat = o.getDouble("latitude"), lon = o.getDouble("longitude");
            if (!o.optBoolean("success") || n.isEmpty() || Math.abs(lat) > 90 || Math.abs(lon) > 180) return null;
            return new Sitio(n, limpio(o.optString("region")), lat, lon);
        } catch (JSONException raro) {
            return null;
        }
    }

    private static String limpio(String s) {
        String t = s == null ? "" : s.replaceAll("[\\p{Cntrl}\\s]+", " ").trim();
        return t.length() > 40 ? t.substring(0, 40) : t;
    }
}
