package com.tamix.home;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;

import com.tamix.home.logica.ReglaFallos;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Estado compartido entre el proceso de la pantalla y el de la guardia. Ficheros y no
 * SharedPreferences, que no es segura entre procesos. La guarda contra fallos sigue la idea de
 * Safe de FireFrame (MIT). Ver THIRD_PARTY.md.
 */
final class Estado {
    private static final String FALLOS = "fallos", APARTADO = "apartado", PARADO = "parado", SALIDAS = "salidas";

    private Estado() {}

    static boolean bloqueado(Context c) {
        return parado(c) || apartado(c);
    }

    static boolean parado(Context c) {
        return new File(c.getFilesDir(), PARADO).exists();
    }

    static void parar(Context c, boolean si) {
        if (si) escribir(c, PARADO, "1");
        else new File(c.getFilesDir(), PARADO).delete();
    }

    static boolean apartado(Context c) {
        return ReglaFallos.apartado(numero(c, APARTADO), System.currentTimeMillis());
    }

    static void apuntarFallo(Context c) {
        long ahora = System.currentTimeMillis();
        String t = ReglaFallos.anadir(leer(c, FALLOS), ahora);
        escribir(c, FALLOS, t);
        if (ReglaFallos.demasiados(ReglaFallos.leer(t), ahora)) {
            escribir(c, APARTADO, Long.toString(ahora + ReglaFallos.APARTADO_MS));
        }
    }

    /** Abrir Tamix Home a mano desde la lista de apps lo da por bueno otra vez. */
    static void perdonar(Context c) {
        new File(c.getFilesDir(), FALLOS).delete();
        new File(c.getFilesDir(), APARTADO).delete();
    }

    /** Cierres que no pasan por el manejador de Java: bloqueos (ANR) y fallos nativos. */
    static void apuntarSalidas(Context c) {
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        long visto = numero(c, SALIDAS), ultimo = visto;
        for (ApplicationExitInfo i : am.getHistoricalProcessExitReasons(c.getPackageName(), 0, 8)) {
            long t = i.getTimestamp();
            if (t <= visto) continue;
            ultimo = Math.max(ultimo, t);
            int r = i.getReason();
            boolean reciente = System.currentTimeMillis() - t < ReglaFallos.VENTANA_MS;
            if (reciente && (r == ApplicationExitInfo.REASON_ANR || r == ApplicationExitInfo.REASON_CRASH_NATIVE)) {
                apuntarFallo(c);
            }
        }
        if (ultimo != visto) escribir(c, SALIDAS, Long.toString(ultimo));
    }

    private static long numero(Context c, String f) {
        try {
            return Long.parseLong(leer(c, f).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String leer(Context c, String f) {
        try {
            File x = new File(c.getFilesDir(), f);
            return x.exists() ? new String(Files.readAllBytes(x.toPath()), StandardCharsets.UTF_8) : "";
        } catch (IOException e) {
            return "";
        }
    }

    private static void escribir(Context c, String f, String t) {
        File nuevo = new File(c.getFilesDir(), f + ".tmp");
        try (FileOutputStream o = new FileOutputStream(nuevo)) {
            o.write(t.getBytes(StandardCharsets.UTF_8));
            o.getFD().sync();
        } catch (IOException e) {
            return;
        }
        nuevo.renameTo(new File(c.getFilesDir(), f));
    }
}
