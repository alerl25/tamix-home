package com.tamix.home;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.provider.Settings;

import com.tamix.home.logica.OrdenApps;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Aplicaciones instaladas y cómo abrir cada cosa. Nunca desinstala ni desactiva nada. */
final class Apps {
    static final String TAMIX = "com.tamix.iptv";
    static final String MAS = "#mas";

    private final Context c;
    private final PackageManager pm;
    private volatile Map<String, ActivityInfo> instaladas = new HashMap<>();
    private volatile Map<String, String> nombres = new HashMap<>();
    private final Map<String, Bitmap> imagenes = new LinkedHashMap<>();

    Apps(Context c) {
        this.c = c;
        pm = c.getPackageManager();
    }

    /** Fuera del hilo de pantalla. */
    void recargar() {
        Map<String, ActivityInfo> m = new HashMap<>();
        Map<String, String> n = new HashMap<>();
        buscar(Intent.CATEGORY_LEANBACK_LAUNCHER, m, n);
        buscar(Intent.CATEGORY_LAUNCHER, m, n);
        instaladas = m;
        nombres = n;
    }

    private void buscar(String categoria, Map<String, ActivityInfo> m, Map<String, String> n) {
        List<ResolveInfo> l = pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(categoria), 0);
        for (ResolveInfo r : l) {
            ActivityInfo a = r.activityInfo;
            if (a == null || !a.exported || a.packageName.equals(c.getPackageName()) || m.containsKey(a.packageName)) continue;
            m.put(a.packageName, a);
            String nombre = String.valueOf(a.applicationInfo.loadLabel(pm)).trim();
            n.put(a.packageName, nombre.isEmpty() ? a.packageName : nombre);
        }
    }

    Map<String, String> nombres() {
        return nombres;
    }

    /**
     * Apps con pantalla propia cuyo proceso puede quedar cargado en segundo plano sin que nadie lo use:
     * Prime Video (Fire OS lo precarga) y las que instaló el usuario. Nunca Tamix IPTV (cerrarla obliga a
     * cargar entera la web otra vez), ni el inicio, los ajustes o la tienda de Amazon.
     */
    java.util.List<String> sobranEnSegundoPlano() {
        java.util.List<String> r = new java.util.ArrayList<>();
        for (Map.Entry<String, ActivityInfo> e : instaladas.entrySet()) {
            String p = e.getKey();
            if (!OrdenApps.cerrableEnSegundoPlano(p, (e.getValue().applicationInfo.flags
                    & android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0)) continue;
            r.add(p);
        }
        return r;
    }

    boolean hay(String paquete) {
        return instaladas.containsKey(paquete);
    }

    String nombre(String paquete) {
        String n = nombres.get(paquete);
        return n != null ? n : OrdenApps.YOUTUBE.equals(paquete) ? "YouTube" : paquete;
    }

    /** Banner real de la app; si no tiene, su icono sobre su propio color. Fuera del hilo de pantalla. */
    Bitmap imagen(String paquete) {
        synchronized (imagenes) {
            Bitmap b = imagenes.get(paquete);
            if (b != null) return b;
        }
        Bitmap b = pintar(paquete);
        synchronized (imagenes) {
            imagenes.put(paquete, b);
        }
        return b;
    }

    private Bitmap pintar(String paquete) {
        if (MAS.equals(paquete)) return Pintor.masApps(c);
        ActivityInfo a = instaladas.get(paquete);
        if (a == null) return OrdenApps.YOUTUBE.equals(paquete) ? Pintor.youtube() : null;
        try {
            Drawable d = pm.getActivityBanner(new ComponentName(a.packageName, a.name));
            if (d == null) d = pm.getApplicationBanner(paquete);
            if (d != null && Pintor.apaisado(d)) return Pintor.banner(d);
            return Pintor.iconoApp(d != null ? d : pm.getApplicationIcon(paquete), nombre(paquete));
        } catch (PackageManager.NameNotFoundException | RuntimeException desaparecida) {
            return Pintor.iconoApp(pm.getDefaultActivityIcon(), nombre(paquete));
        }
    }

    /** Al dejar de verse: solo se quedan las imágenes de la fila; las del cajón se vuelven a pintar si hacen falta. */
    void recortar(java.util.Collection<String> quedan) {
        synchronized (imagenes) {
            imagenes.keySet().retainAll(quedan);
        }
    }

    void olvidar(String paquete) {
        synchronized (imagenes) {
            if (paquete == null) imagenes.clear();
            else imagenes.remove(paquete);
        }
    }

    // --- Abrir ---

    static final String TIENDA = "com.amazon.venezia";

    boolean abrir(String paquete) {
        ActivityInfo a = instaladas.get(paquete);
        if (a != null) {
            return lanzar(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(new ComponentName(a.packageName, a.name)));
        }
        return OrdenApps.YOUTUBE.equals(paquete) && lanzar(
                new Intent(Intent.ACTION_VIEW, Uri.parse("amzn://apps/android?p=" + paquete)));
    }

    /** Enlace de sección a Tamix; si esa versión aún no lo entiende, la app normal. */
    boolean tamix(String seccion, String id) {
        if (id != null && enlaza("tamix://title/" + seccion + "/" + id)) return true;
        return enlaza("tamix://" + seccion) || abrir(TAMIX);
    }

    private boolean enlaza(String dir) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(dir)).setPackage(TAMIX);
        return i.resolveActivity(pm) != null && lanzar(i);
    }

    boolean informacion(String paquete) {
        return lanzar(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + paquete)));
    }

    /** Con LEANBACK_SETTINGS: en Fire OS 8, ACTION_SETTINGS rebota al inicio de Amazon. */
    boolean ajustesFire() {
        return lanzar(new Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.LEANBACK_SETTINGS"))
                || lanzar(new Intent(Settings.ACTION_SETTINGS));
    }

    boolean wifi() {
        return lanzar(new Intent("com.amazon.device.settings.action.ADD_NETWORK")
                        .setClassName("com.amazon.tv.settings.v2", "com.amazon.tv.settings.v2.tv.network.NetworkActivity"))
                || lanzar(new Intent(Settings.ACTION_WIFI_SETTINGS));
    }

    boolean accesibilidad() {
        return lanzar(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) || ajustesFire();
    }

    boolean inicioAmazon() {
        return lanzar(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage("com.amazon.tv.launcher"));
    }

    private boolean lanzar(Intent i) {
        try {
            c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
            return true;
        } catch (ActivityNotFoundException | SecurityException noSePuede) {
            return false;
        }
    }
}
