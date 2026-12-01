package com.tamix.home.logica;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Orden de la fila «Tus aplicaciones». */
public final class OrdenApps {
    public static final String DOWNLOADER = "com.esaba.downloader";
    public static final String YOUTUBE = "com.amazon.firetv.youtube";
    public static final String PRIME = "com.amazon.firebat";
    static final List<String> YOUTUBES = Arrays.asList(YOUTUBE, "com.google.android.youtube.tv", "com.google.android.youtube");
    static final List<String> FIJAS = Arrays.asList(DOWNLOADER, YOUTUBE, PRIME);

    /** Apps de Amazon y de Tamix que no se cierran nunca en segundo plano. */
    private static final List<String> NO_CERRAR = Arrays.asList(
            "com.tamix.iptv", "com.tamix.home", "com.amazon.tv.launcher", "com.amazon.venezia",
            "com.amazon.tv.settings.v2", "com.amazon.tv.settings.core", "com.amazon.ssm", "com.amazon.ftv.screensaver",
            "com.amazon.ftv.profilepicker");

    private OrdenApps() {}

    /**
     * ¿Se puede cerrar el proceso de esta app cuando está en segundo plano? Prime Video (de sistema, pero
     * precargada por Fire OS) y toda app que no sea de sistema; lo demás de Amazon, no.
     */
    public static boolean cerrableEnSegundoPlano(String paquete, boolean deSistema) {
        if (NO_CERRAR.contains(paquete)) return false;
        return PRIME.equals(paquete) || !deSistema;
    }

    /**
     * @param nombres instaladas: paquete → nombre (YouTube se añade aunque falte)
     * @param manual orden elegido a mano; manda sobre todo lo demás
     */
    public static List<String> fila(Map<String, String> nombres, Map<String, Integer> usos,
            List<String> manual, Collection<String> ocultas, int max) {
        Set<String> hay = new HashSet<>(nombres.keySet());
        // El acceso a YouTube de la tienda solo hace falta si no hay ningún YouTube instalado.
        if (Collections.disjoint(hay, YOUTUBES)) hay.add(YOUTUBE);
        hay.removeAll(ocultas);
        Set<String> r = new LinkedHashSet<>();
        for (String p : manual) if (hay.contains(p)) r.add(p);
        for (String p : FIJAS) if (hay.contains(p)) r.add(p);
        List<String> resto = new ArrayList<>(hay);
        resto.removeAll(r);
        Collator c = Collator.getInstance(new Locale("es", "ES"));
        Collections.sort(resto, (a, b) -> {
            int u = Integer.compare(uso(usos, b), uso(usos, a));
            return u != 0 ? u : c.compare(nombre(nombres, a), nombre(nombres, b));
        });
        r.addAll(resto);
        List<String> l = new ArrayList<>(r);
        return l.size() > max ? new ArrayList<>(l.subList(0, max)) : l;
    }

    /** Todas, por nombre, para el cajón. */
    public static List<String> cajon(Map<String, String> nombres) {
        List<String> l = new ArrayList<>(nombres.keySet());
        Collator c = Collator.getInstance(new Locale("es", "ES"));
        Collections.sort(l, (a, b) -> c.compare(nombre(nombres, a), nombre(nombres, b)));
        return l;
    }

    public static List<String> mover(List<String> l, int desde, int hasta) {
        List<String> r = new ArrayList<>(l);
        if (desde < 0 || hasta < 0 || desde >= r.size() || hasta >= r.size()) return r;
        r.add(hasta, r.remove(desde));
        return r;
    }

    private static int uso(Map<String, Integer> u, String p) {
        Integer v = u.get(p);
        return v == null ? 0 : v;
    }

    private static String nombre(Map<String, String> n, String p) {
        String v = n.get(p);
        return v == null ? p : v;
    }
}
