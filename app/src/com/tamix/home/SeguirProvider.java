package com.tamix.home;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

import com.tamix.home.logica.ContratoSeguir;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Buzón donde Tamix entrega «Para seguir viendo» (contrato en CONTRATO-TAMIX.md). Solo se escribe:
 * nadie puede leer de aquí. Guarda bytes ya comprobados; las imágenes las decodifica la pantalla.
 */
public final class SeguirProvider extends ContentProvider {
    static final Uri URI = Uri.parse("content://com.tamix.home.seguir");
    private static final String PERMISO = "com.tamix.home.permission.PUBLICAR_SEGUIR";
    private static final String TAMIX = "com.tamix.iptv";
    static final String[] PORTADAS = {"movies0", "movies1", "series0", "series1"};
    private static final String LISTA = "lista.txt", ENLACE = "enlace";

    @Override
    public synchronized Bundle call(String metodo, String arg, Bundle extras) {
        Context c = getContext();
        // call() no comprueba permisos por sí solo.
        if (c.checkCallingPermission(PERMISO) != PackageManager.PERMISSION_GRANTED
                || !TAMIX.equals(getCallingPackage())) {
            throw new SecurityException("Solo Tamix puede publicar");
        }
        Bundle r = new Bundle();
        r.putInt("version", ContratoSeguir.VERSION);
        if ("borrar".equals(metodo)) {
            guardar(c, new ArrayList<>(), false, new HashMap<>());
        } else if ("publicar".equals(metodo) && extras != null
                && extras.getInt("version", 0) == ContratoSeguir.VERSION) {
            List<ContratoSeguir> buenos = new ArrayList<>();
            int rechazados = 0;
            ArrayList<Bundle> l = extras.getParcelableArrayList("elementos");
            for (int i = 0; l != null && i < l.size() && i < ContratoSeguir.MAX_ELEMENTOS; i++) {
                ContratoSeguir e = ContratoSeguir.validar(mapa(l.get(i)));
                if (e == null) rechazados++;
                else buenos.add(e);
            }
            guardar(c, buenos, extras.getBoolean("abreElementos", false), portadas(extras));
            r.putInt("aceptados", buenos.size());
            r.putInt("rechazados", rechazados);
        } else {
            return r;
        }
        c.getContentResolver().notifyChange(URI, null);
        return r;
    }

    private static Map<String, Object> mapa(Bundle b) {
        if (b == null) return null;
        Map<String, Object> m = new HashMap<>();
        try {
            for (String k : b.keySet()) m.put(k, b.get(k));
        } catch (RuntimeException objetoRaro) {
            return null;
        }
        return m;
    }

    /** Portadas de sección, opcionales: «movies0», «movies1», «series0» y «series1», y nada más. */
    private static Map<String, byte[]> portadas(Bundle extras) {
        Map<String, byte[]> r = new HashMap<>();
        try {
            Bundle b = extras.getBundle("portadas");
            for (String k : PORTADAS) {
                byte[] img = b == null ? null : b.getByteArray(k);
                if (ContratoSeguir.imagen(img)) r.put(k, img);
            }
        } catch (RuntimeException objetoRaro) {
            r.clear();
        }
        return r;
    }

    static File portada(Context c, String clave) {
        return new File(carpeta(c), "portada-" + clave + ".jpg");
    }

    static File carpeta(Context c) {
        return new File(c.getFilesDir(), "seguir");
    }

    /** Se prepara en una carpeta nueva y se cambia de golpe: la pantalla nunca ve media lista. */
    static void guardar(Context c, List<ContratoSeguir> l, boolean enlace, Map<String, byte[]> portadas) {
        File d = carpeta(c), nueva = new File(c.getFilesDir(), "seguir.tmp"), vieja = new File(c.getFilesDir(), "seguir.old");
        borrar(nueva);
        borrar(vieja);
        nueva.mkdirs();
        try {
            StringBuilder t = new StringBuilder();
            for (ContratoSeguir e : l) {
                escribir(new File(nueva, e.id + ".img"), e.caratula);
                t.append(e.linea()).append('\n');
            }
            escribir(new File(nueva, LISTA), t.toString().getBytes(StandardCharsets.UTF_8));
            for (Map.Entry<String, byte[]> p : portadas.entrySet()) {
                escribir(new File(nueva, "portada-" + p.getKey() + ".jpg"), p.getValue());
            }
            if (enlace) escribir(new File(nueva, ENLACE), new byte[]{1});
        } catch (IOException e) {
            borrar(nueva);
            return;
        }
        d.renameTo(vieja);
        nueva.renameTo(d);
        borrar(vieja);
    }

    private static void escribir(File f, byte[] b) throws IOException {
        try (FileOutputStream o = new FileOutputStream(f)) {
            o.write(b);
        }
    }

    private static void borrar(File d) {
        File[] l = d.listFiles();
        if (l != null) for (File f : l) f.delete();
        d.delete();
    }

    // --- Lectura, solo desde la propia app y por ficheros ---

    static List<ContratoSeguir> leer(Context c) {
        List<ContratoSeguir> r = new ArrayList<>();
        File f = new File(carpeta(c), LISTA);
        if (!f.exists()) return r;
        try {
            for (String l : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
                ContratoSeguir e = ContratoSeguir.deLinea(l);
                if (e != null && r.size() < ContratoSeguir.MAX_ELEMENTOS) r.add(e);
            }
        } catch (IOException e) {
            r.clear();
        }
        r.sort((a, b) -> Long.compare(b.actualizado, a.actualizado));
        return r;
    }

    static boolean abreElementos(Context c) {
        return new File(carpeta(c), ENLACE).exists();
    }

    static File caratula(Context c, String id) {
        return new File(carpeta(c), id + ".img");
    }

    @Override public boolean onCreate() { return true; }
    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
