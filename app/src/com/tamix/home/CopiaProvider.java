package com.tamix.home;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.Process;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Copia de los ajustes (orden y apps ocultas, ciudad, fondo, nombre…) para sacarla del aparato y volver a
 * meterla tras reinstalar o en otro Fire TV. Solo responde a ADB (usuario «shell» o root): ninguna app
 * puede leer ni cambiar los ajustes por aquí. Lo usa scripts/5-copia.sh:
 *   adb shell content read  --uri content://com.tamix.home.copia/ajustes > ajustes.json
 *   adb shell content write --uri content://com.tamix.home.copia/ajustes < ajustes.json
 */
public final class CopiaProvider extends ContentProvider {
    @Override
    public ParcelFileDescriptor openFile(Uri uri, String modo) throws FileNotFoundException {
        int quien = Binder.getCallingUid();
        if (quien != Process.SHELL_UID && quien != Process.ROOT_UID) throw new SecurityException("Solo por ADB");
        final Prefs prefs = new Prefs(getContext());
        final File f = new File(getContext().getCacheDir(), "copia.json");
        try {
            if (!modo.contains("w")) {
                try (FileOutputStream o = new FileOutputStream(f)) {
                    o.write(prefs.exportar().getBytes(StandardCharsets.UTF_8));
                }
                return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
            }
            return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_WRITE_ONLY | ParcelFileDescriptor.MODE_CREATE
                    | ParcelFileDescriptor.MODE_TRUNCATE, new Handler(Looper.getMainLooper()), fallo -> {
                try {
                    if (fallo == null && f.length() < 256 * 1024
                            && prefs.importar(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8))) {
                        Inicio.recargarAjustes();
                    }
                } catch (IOException | RuntimeException ilegible) {
                    // se queda como estaba
                } finally {
                    f.delete();
                }
            });
        } catch (IOException e) {
            throw new FileNotFoundException("No se ha podido preparar la copia");
        }
    }

    @Override public boolean onCreate() { return true; }
    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri u) { return "application/json"; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
