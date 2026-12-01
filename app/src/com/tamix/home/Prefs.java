package com.tamix.home;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Preferencias. Solo las usa el proceso de la pantalla. */
final class Prefs {
    /** Valor de fondo(): la foto acompaña a lo enfocado. */
    static final String SEGUN_FOCO = "";
    private final SharedPreferences p;

    Prefs(Context c) {
        p = c.getSharedPreferences("home", Context.MODE_PRIVATE);
    }

    String nombre() { return p.getString("nombre", ""); }
    void nombre(String s) { p.edit().putString("nombre", s).apply(); }

    boolean de24() { return p.getBoolean("de24", true); }
    void de24(boolean b) { p.edit().putBoolean("de24", b).apply(); }

    boolean movimiento() { return p.getBoolean("movimiento", true); }
    void movimiento(boolean b) { p.edit().putBoolean("movimiento", b).apply(); }

    String fondo() { return p.getString("fondo", SEGUN_FOCO); }
    void fondo(String s) { p.edit().putString("fondo", s).putInt("pase", 0).apply(); }

    /** Minutos entre fotos; 0 = sin pase automático. */
    int pase() { return p.getInt("pase", 0); }
    void pase(int min) { p.edit().putInt("pase", min).apply(); }

    /** Última versión de Tamix IPTV vista en GitHub, cuándo se miró y la que el usuario no quiere que se le avise. */
    String novedadVista() { return p.getString("novedad", ""); }
    long novedadMirada() { return p.getLong("novedadMirada", 0); }
    void novedadVista(String v, long cuando) { p.edit().putString("novedad", v).putLong("novedadMirada", cuando).apply(); }
    String novedadSaltada() { return p.getString("novedadSaltada", ""); }
    void novedadSaltada(String v) { p.edit().putString("novedadSaltada", v).apply(); }

    /** Lo mismo, para las versiones de la propia Tamix Home. */
    String homeVista() { return p.getString("home", ""); }
    void homeVista(String v) { p.edit().putString("home", v).apply(); }
    String homeSaltada() { return p.getString("homeSaltada", ""); }
    void homeSaltada(String v) { p.edit().putString("homeSaltada", v).apply(); }

    /** Cerrar al volver al inicio lo que Fire OS deja cargado en segundo plano. */
    boolean liberar() { return p.getBoolean("liberar", true); }
    void liberar(boolean b) { p.edit().putBoolean("liberar", b).apply(); }

    /** La primera vez se pregunta el nombre y la ciudad; después, nunca más sin pedirlo. */
    boolean presentado() { return p.getBoolean("presentado", false); }
    void presentado(boolean b) { p.edit().putBoolean("presentado", b).apply(); }

    /** Fondos luminosos de día y nocturnos de noche, y la pantalla algo más apagada por la noche. */
    boolean diaNoche() { return p.getBoolean("diaNoche", true); }
    void diaNoche(boolean b) { p.edit().putBoolean("diaNoche", b).apply(); }

    // Tiempo: ciudad elegida y último dato («temp;min;max;codigo;dia;cuando»).
    boolean tiempo() { return p.getBoolean("tiempo", true); }
    void tiempo(boolean b) { p.edit().putBoolean("tiempo", b).apply(); }
    String ciudad() { return p.getString("ciudad", "Málaga"); }
    double lat() { return numero("lat", 36.72); }
    double lon() { return numero("lon", -4.42); }
    void ciudad(String nombre, double lat, double lon) {
        p.edit().putString("ciudad", nombre).putString("lat", Double.toString(lat)).putString("lon", Double.toString(lon))
                .remove("clima").apply();
    }
    String clima() { return p.getString("clima", null); }
    void clima(String s) { p.edit().putString("clima", s).apply(); }

    private double numero(String k, double siNo) {
        try {
            return Double.parseDouble(p.getString(k, ""));
        } catch (NumberFormatException e) {
            return siNo;
        }
    }

    // Copia de los ajustes: lo que el usuario ha elegido, no lo que se guarda para ir más rápido.
    private static final String[] TEXTOS = {"nombre", "fondo", "orden", "ocultas", "ciudad", "lat", "lon", "novedadSaltada"};
    private static final String[] SIES = {"de24", "movimiento", "tiempo", "presentado", "diaNoche"};

    String exportar() {
        JSONObject o = new JSONObject();
        try {
            o.put("tamixHome", 1);
            for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
                String k = e.getKey();
                Object v = e.getValue();
                boolean entra = (Arrays.asList(TEXTOS).contains(k) && v instanceof String)
                        || (Arrays.asList(SIES).contains(k) && v instanceof Boolean)
                        || ((k.equals("pase") || k.startsWith("uso.")) && v instanceof Integer);
                if (entra) o.put(k, v);
            }
            return o.toString(1);
        } catch (JSONException imposible) {
            return "{}";
        }
    }

    /** Sustituye los ajustes por los de la copia. Solo claves conocidas y con su tipo; lo demás se ignora. */
    boolean importar(String texto) {
        try {
            JSONObject o = new JSONObject(texto);
            if (o.optInt("tamixHome", 0) != 1) return false;
            SharedPreferences.Editor e = p.edit();
            for (String k : p.getAll().keySet()) {
                if (Arrays.asList(TEXTOS).contains(k) || Arrays.asList(SIES).contains(k) || k.equals("pase") || k.startsWith("uso.")) e.remove(k);
            }
            e.remove("clima");
            for (java.util.Iterator<String> i = o.keys(); i.hasNext(); ) {
                String k = i.next();
                Object v = o.get(k);
                if (Arrays.asList(TEXTOS).contains(k) && v instanceof String && ((String) v).length() <= 4000) e.putString(k, (String) v);
                else if (Arrays.asList(SIES).contains(k) && v instanceof Boolean) e.putBoolean(k, (Boolean) v);
                else if (k.equals("pase") && v instanceof Integer && (Integer) v >= 0 && (Integer) v <= 60) e.putInt(k, (Integer) v);
                else if (k.matches("uso\\.[A-Za-z0-9_.]{1,120}") && v instanceof Integer && (Integer) v >= 0) e.putInt(k, (Integer) v);
            }
            return e.commit();
        } catch (JSONException ilegible) {
            return false;
        }
    }

    List<String> orden() { return lista("orden"); }
    void orden(List<String> l) { p.edit().putString("orden", String.join(",", l)).apply(); }

    Set<String> ocultas() { return new HashSet<>(lista("ocultas")); }

    void ocultar(String paquete, boolean si) {
        Set<String> s = ocultas();
        if (si) s.add(paquete);
        else s.remove(paquete);
        p.edit().putString("ocultas", String.join(",", s)).apply();
    }

    Map<String, Integer> usos() {
        Map<String, Integer> m = new HashMap<>();
        for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
            if (e.getKey().startsWith("uso.") && e.getValue() instanceof Integer) {
                m.put(e.getKey().substring(4), (Integer) e.getValue());
            }
        }
        return m;
    }

    void usada(String paquete) {
        p.edit().putInt("uso." + paquete, p.getInt("uso." + paquete, 0) + 1).apply();
    }

    private List<String> lista(String k) {
        String s = p.getString(k, "");
        return s.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(s.split(",")));
    }
}
