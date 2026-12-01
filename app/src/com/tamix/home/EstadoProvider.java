package com.tamix.home;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.provider.Settings;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Paso de órdenes de la pantalla a la guardia (otro proceso). No exportado: solo lo usa esta app. */
public final class EstadoProvider extends ContentProvider {
    private static final Uri URI = Uri.parse("content://com.tamix.home.estado");
    /** Vive en el proceso de la pantalla: si muere, la guardia lo sabe y deja de creerla delante. */
    private static final Binder VIVO = new Binder();
    private static final ExecutorService FILA = Executors.newSingleThreadExecutor();

    private volatile IBinder vigilado;

    /** Servicio concedido en los ajustes del aparato. No necesita permisos. */
    static boolean concedida(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return s != null && (s.contains("com.tamix.home/.Guardia") || s.contains("com.tamix.home/com.tamix.home.Guardia"));
    }

    /** En orden y fuera del hilo de dibujo. Si el servicio no está concedido, no despierta el proceso. */
    static void decir(Context c, String que) {
        Context app = c.getApplicationContext();
        FILA.execute(() -> {
            if (concedida(app)) pedir(app, que);
        });
    }

    static Bundle pedir(Context c, String que) {
        try {
            Bundle b = new Bundle();
            b.putBinder("vivo", VIVO);
            return c.getContentResolver().call(URI, que, null, b);
        } catch (RuntimeException guardiaMuerta) {
            return null;
        }
    }

    @Override
    public Bundle call(String que, String arg, Bundle extras) {
        Bundle r = new Bundle();
        r.putBoolean("conectada", Guardia.conectada());
        Handler m = new Handler(Looper.getMainLooper());
        switch (que) {
            case "delante":
                m.post(() -> Guardia.delante(true));
                IBinder b = extras == null ? null : extras.getBinder("vivo");
                try {
                    if (b != null && b != vigilado) {
                        b.linkToDeath(() -> {
                            vigilado = null;
                            m.post(() -> Guardia.delante(false));
                        }, 0);
                        vigilado = b;
                    }
                } catch (RemoteException yaMuerta) {
                    m.post(() -> Guardia.delante(false));
                }
                break;
            case "detras": m.post(() -> Guardia.delante(false)); break;
            case "mostrado": m.post(Guardia::mostrado); break;
            case "pausar": m.post(Guardia::pausar); break;
            case "quitar": m.post(Guardia::quitar); break;
            default:
        }
        return r;
    }

    @Override public boolean onCreate() { return true; }
    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
