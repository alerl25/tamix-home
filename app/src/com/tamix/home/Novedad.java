package com.tamix.home;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;

import com.tamix.home.logica.Version;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.Set;

/**
 * Versión nueva de Tamix IPTV o de la propia Tamix Home: mirar si la hay y, si el usuario lo pide, descargarla e instalarla
 * encima. Es lo único de Tamix Home que usa Internet, y solo habla con los dos repositorios públicos de
 * versiones en GitHub. Mirar es una petición sin cuerpo; no se envía ningún dato del aparato.
 */
final class Novedad {
    static final String ACCION = "com.tamix.home.INSTALADOR";
    private static final String ULTIMA = "https://github.com/alerl25/tamix-iptv-releases/releases/latest";
    private static final String ULTIMA_HOME = "https://github.com/alerl25/tamix-home/releases/latest";
    private static final long MAX_BYTES = 200L << 20;

    interface Avance {
        void va(int porCiento);
    }

    private Novedad() {}

    /** Versión instalada de Tamix IPTV, o null si no está. */
    static String instalada(Context c) {
        return instalada(c, false);
    }

    private static String paquete(Context c, boolean home) {
        return home ? c.getPackageName() : Apps.TAMIX;
    }

    /** Versión instalada de Tamix IPTV, o de Tamix Home. */
    static String instalada(Context c, boolean home) {
        try {
            return c.getPackageManager().getPackageInfo(paquete(c, home), 0).versionName;
        } catch (PackageManager.NameNotFoundException | RuntimeException noEsta) {
            return null;
        }
    }

    /** Versión publicada, o null si no hay red o la respuesta no es la esperada. */
    static String publicada(boolean home) {
        HttpURLConnection h = null;
        try {
            h = abrir(home ? ULTIMA_HOME : ULTIMA, "HEAD");
            int codigo = h.getResponseCode();
            if (codigo < 300 || codigo >= 400) return null;
            String a = h.getHeaderField("Location");
            return home ? Version.deEnlaceHome(a) : Version.deEnlace(a);
        } catch (IOException | RuntimeException sinRed) {
            return null;
        } finally {
            if (h != null) h.disconnect();
        }
    }

    private static HttpURLConnection abrir(String dir, String metodo) throws IOException {
        return Red.abrir(dir, metodo);
    }

    /**
     * Descarga la última APK, comprueba que es la app esperada con la firma de siempre y se la entrega al
     * instalador del sistema, que pide confirmación. Devuelve null si va bien, o el motivo en claro.
     * Fuera del hilo de pantalla.
     */
    static String instalar(Context c, boolean home, Avance avance) {
        File dir = new File(c.getCacheDir(), "novedad"), f = new File(dir, "tamix.apk");
        dir.mkdirs();
        try {
            String v = publicada(home);
            if (!descargar(home ? Version.enlaceApkHome(v) : Version.enlaceApk(v), f, avance)) return "No se ha podido descargar. Comprueba la conexión";
            String pega = comprobar(c, f, home);
            if (pega != null) return pega;
            entregar(c, f, home);
            return null;
        } catch (IOException | RuntimeException e) {
            return "No se ha podido instalar la actualización";
        } finally {
            f.delete();
        }
    }

    private static boolean descargar(String dir, File f, Avance avance) throws IOException {
        if (dir == null) return false;
        for (int salto = 0; salto < 5; salto++) {
            HttpURLConnection h = abrir(dir, "GET");
            try {
                int codigo = h.getResponseCode();
                if (codigo >= 300 && codigo < 400) {
                    String a = h.getHeaderField("Location");
                    if (a == null) return false;
                    dir = new URL(new URL(dir), a).toString();
                    continue;
                }
                if (codigo != HttpURLConnection.HTTP_OK) return false;
                long total = h.getContentLengthLong(), van = 0;
                if (total > MAX_BYTES) return false;
                int ultimo = -1;
                try (InputStream i = h.getInputStream(); OutputStream o = new FileOutputStream(f)) {
                    byte[] b = new byte[64 * 1024];
                    for (int n; (n = i.read(b)) != -1; ) {
                        o.write(b, 0, n);
                        van += n;
                        if (van > MAX_BYTES) return false;
                        int pc = total > 0 ? (int) (van * 100 / total) : -1;
                        if (pc != ultimo) avance.va(ultimo = pc);
                    }
                }
                return total <= 0 || van == total;
            } finally {
                h.disconnect();
            }
        }
        return false;
    }

    /** Es la app esperada y con la firma buena (logica/Version.firmaValida). */
    private static String comprobar(Context c, File f, boolean home) {
        PackageManager pm = c.getPackageManager();
        PackageInfo nueva = pm.getPackageArchiveInfo(f.getPath(), PackageManager.GET_SIGNING_CERTIFICATES);
        if (nueva == null || !paquete(c, home).equals(nueva.packageName)) {
            return "La descarga no es " + (home ? "Tamix Home" : "Tamix IPTV");
        }
        Set<String> instalada = null, propia = new HashSet<>();
        try {
            instalada = huellas(pm.getPackageInfo(paquete(c, home), PackageManager.GET_SIGNING_CERTIFICATES));
        } catch (PackageManager.NameNotFoundException sinTamix) {
            // instalación desde cero
        }
        try {
            propia = huellas(pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES));
        } catch (PackageManager.NameNotFoundException imposible) {
            // sin firma propia que comparar
        }
        Set<String> suyas = huellas(nueva);
        if (Version.firmaValida(suyas, instalada, propia)) return null;
        return suyas.isEmpty() ? "No se ha podido comprobar la firma de la descarga" : "La descarga no lleva la firma de Tamix";
    }

    private static Set<String> huellas(PackageInfo p) {
        Set<String> r = new HashSet<>();
        if (p == null || p.signingInfo == null) return r;
        Signature[] l = p.signingInfo.getApkContentsSigners();
        if (l == null) return r;
        try {
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            for (Signature s : l) {
                StringBuilder t = new StringBuilder();
                for (byte b : d.digest(s.toByteArray())) t.append(String.format("%02x", b));
                r.add(t.toString());
            }
        } catch (NoSuchAlgorithmException imposible) {
            r.clear();
        }
        return r;
    }

    private static void entregar(Context c, File f, boolean home) throws IOException {
        PackageInstaller pi = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        sp.setAppPackageName(paquete(c, home));
        sp.setSize(f.length());
        int id = pi.createSession(sp);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            try (InputStream i = new FileInputStream(f); OutputStream o = s.openWrite("tamix", 0, f.length())) {
                byte[] b = new byte[64 * 1024];
                for (int n; (n = i.read(b)) != -1; ) o.write(b, 0, n);
                s.fsync(o);
            }
            // El sistema rellena el resultado: tiene que poder modificarse.
            int mutable = Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0;
            PendingIntent aviso = PendingIntent.getBroadcast(c, id,
                    new Intent(ACCION).setPackage(c.getPackageName()), PendingIntent.FLAG_UPDATE_CURRENT | mutable);
            s.commit(aviso.getIntentSender());
        } catch (IOException | RuntimeException e) {
            try {
                pi.abandonSession(id);
            } catch (RuntimeException yaCerrada) {
                // nada que abandonar
            }
            throw e;
        }
    }
}
