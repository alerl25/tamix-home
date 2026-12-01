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

    private OrdenApps() {}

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
