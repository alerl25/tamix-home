package com.tamix.home;

import android.content.Context;
import android.graphics.BitmapFactory;

import com.tamix.home.logica.FotoLibre;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.TimeZone;

/**
 * Foto del día: una fotografía real de paisaje de las «imágenes destacadas» de Wikimedia Commons, distinta
 * cada día. Se guarda una sola (la de hoy) con su crédito, que se enseña en pantalla porque muchas son
 * CC BY-SA. Como mucho una búsqueda y una descarga al día, y solo si el usuario eligió este fondo.
 */
final class FotoDia {
    /** Valor de Prefs.fondo() para este fondo. */
    static final String VALOR = "#dia";
    private static final int MAX_FOTO = 6 << 20;

    private FotoDia() {}

    static long hoy() {
        long ahora = System.currentTimeMillis();
        return (ahora + TimeZone.getDefault().getOffset(ahora)) / 86_400_000L;
    }

    private static File carpeta(Context c) {
        return new File(c.getFilesDir(), "fotodia");
    }

    static File foto(Context c) {
        return new File(carpeta(c), "foto.jpg");
    }

    /** {día, crédito} de la foto guardada, o null si no hay. */
    static String[] guardada(Context c) {
        try {
            File f = new File(carpeta(c), "credito.txt");
            if (!f.exists() || !foto(c).exists()) return null;
            String[] p = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).split("\n", 2);
            return p.length == 2 ? p : null;
        } catch (IOException e) {
            return null;
        }
    }

    static boolean alDia(Context c) {
        String[] g = guardada(c);
        return g != null && g[0].equals(Long.toString(hoy()));
    }

    /** Trae la de hoy si falta. Devuelve true si ahora hay una de hoy. Fuera del hilo de pantalla. */
    static boolean traer(Context c) {
        if (alDia(c)) return true;
        long dia = hoy();
        String[] elegida = buscar(FotoLibre.coleccion(dia), FotoLibre.prefijo(dia), dia);
        if (elegida == null) elegida = buscar(FotoLibre.coleccion(dia), "A", dia);
        if (elegida == null) return false;
        byte[] b = Red.leer(elegida[0], MAX_FOTO);
        if (b == null || b.length < 20_000) return false;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(b, 0, b.length, o);
        if (o.outWidth < 1200 || o.outWidth > 4000 || o.outHeight < 500 || o.outHeight > 4000) return false;
        File d = carpeta(c), tmp = new File(d, "foto.tmp");
        d.mkdirs();
        try (FileOutputStream s = new FileOutputStream(tmp)) {
            s.write(b);
        } catch (IOException e) {
            tmp.delete();
            return false;
        }
        try (FileOutputStream s = new FileOutputStream(new File(d, "credito.txt"))) {
            s.write((dia + "\n" + elegida[1]).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            tmp.delete();
            return false;
        }
        return tmp.renameTo(foto(c));
    }

    /** {dirección de la foto a 1920 de ancho, crédito}, o null. */
    private static String[] buscar(String coleccion, String prefijo, long dia) {
        try {
            String t = Red.texto("https://commons.wikimedia.org/w/api.php?action=query&format=json&generator=categorymembers"
                    + "&gcmtype=file&gcmlimit=24&gcmsort=sortkey&gcmtitle=" + URLEncoder.encode("Category:" + coleccion, "UTF-8")
                    + "&gcmstartsortkeyprefix=" + URLEncoder.encode(prefijo, "UTF-8")
                    + "&prop=imageinfo&iiprop=url%7Csize%7Cmime%7Cextmetadata&iiurlwidth=1920"
                    + "&iiextmetadatafilter=LicenseShortName%7CArtist", 512 * 1024);
            if (t == null) return null;
            JSONObject paginas = new JSONObject(t).getJSONObject("query").getJSONObject("pages");
            List<String[]> buenas = new ArrayList<>();
            for (Iterator<String> k = paginas.keys(); k.hasNext(); ) {
                JSONObject p = paginas.getJSONObject(k.next());
                JSONObject i = p.getJSONArray("imageinfo").getJSONObject(0), m = i.optJSONObject("extmetadata");
                if (m == null) continue;
                String lic = valor(m, "LicenseShortName"), dir = i.optString("thumburl");
                if (!dir.startsWith("https://") || !FotoLibre.vale(i.optString("mime"), i.optInt("width"), i.optInt("height"), lic)) continue;
                buenas.add(new String[]{dir, FotoLibre.credito(valor(m, "Artist"), lic), p.optString("title")});
            }
            if (buenas.isEmpty()) return null;
            buenas.sort((a, b) -> a[2].compareTo(b[2]));
            return buenas.get(FotoLibre.salto(dia, buenas.size()));
        } catch (JSONException | java.io.UnsupportedEncodingException raro) {
            return null;
        }
    }

    private static String valor(JSONObject m, String clave) {
        JSONObject o = m.optJSONObject(clave);
        return o == null ? "" : o.optString("value");
    }
}
