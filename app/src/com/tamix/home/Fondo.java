package com.tamix.home;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/** Foto a pantalla completa con fundido. Como mucho dos fotos en memoria, y solo durante el fundido. */
final class Fondo extends FrameLayout {
    static final int FUNDIDO_MS = 600;
    private static final int NEGRO = 0xFF05060A;
    private static final int ESPERA_MS = 170;

    private final Handler mano = new Handler(Looper.getMainLooper());
    private final ExecutorService taller = Executors.newSingleThreadExecutor();
    private final Tarjeta.Imagen[] capas = new Tarjeta.Imagen[2];
    private final List<Cristal> cristales = new ArrayList<>();
    private final Runnable cargar = this::cargar;
    private ObjectAnimator paseo;
    private int arriba;
    private boolean fundiendo, movimiento = true, activo;
    private volatile String pedido;
    private String puesto;
    private Supplier<Pintor.Foto> fuente;
    private Pintor.Foto enCola;
    private String idEnCola;
    private Bitmap cristal;

    Fondo(Context c) {
        super(c);
        for (int i = 0; i < 2; i++) {
            capas[i] = new Tarjeta.Imagen(c, null);
            addView(capas[i], new LayoutParams(U.ancho(), U.alto()));
        }
        setScaleX(1.04f);
        setScaleY(1.04f);
        negro(true);
    }

    /** Negro debajo solo mientras no hay una foto opaca entera a la vista. */
    private void negro(boolean si) {
        if (si) setBackgroundColor(NEGRO);
        else setBackground(null);
    }

    void unir(Cristal x) {
        cristales.add(x);
        if (cristal != null) x.fondo(cristal, 0);
    }

    void soltar(Cristal x) {
        cristales.remove(x);
    }

    boolean vacio() {
        return pedido == null;
    }

    /** Pide una foto. Con el mando mantenido solo se carga la última. */
    void pedir(String id, Supplier<Pintor.Foto> f) {
        if (id.equals(pedido)) return;
        pedido = id;
        fuente = f;
        mano.removeCallbacks(cargar);
        if (puesto == null) cargar();
        else mano.postDelayed(cargar, ESPERA_MS);
    }

    private void cargar() {
        final String id = pedido;
        final Supplier<Pintor.Foto> f = fuente;
        if (id == null || f == null || !activo || (id.equals(puesto) && enCola == null)) return;
        taller.execute(() -> {
            if (!id.equals(pedido)) return;
            Pintor.Foto x;
            long t0 = android.os.SystemClock.elapsedRealtime();
            try {
                x = f.get();
            } catch (OutOfMemoryError | RuntimeException sinFoto) {
                x = null;
            }
            // Para medir en el aparato: adb logcat -s TamixHome
            android.util.Log.d("TamixHome", "fondo " + id + " " + (android.os.SystemClock.elapsedRealtime() - t0) + " ms");
            final Pintor.Foto foto = x;
            if (foto != null) mano.post(() -> llega(id, foto));
        });
    }

    private void llega(String id, Pintor.Foto f) {
        if (!activo || !id.equals(pedido)) {
            f.grande.recycle();
            return;
        }
        if (fundiendo) {
            if (enCola != null) enCola.grande.recycle();
            enCola = f;
            idEnCola = id;
            return;
        }
        poner(id, f);
    }

    private void poner(String id, Pintor.Foto f) {
        final Tarjeta.Imagen baja = capas[arriba], sube = capas[1 - arriba];
        arriba = 1 - arriba;
        boolean primera = puesto == null;
        puesto = id;
        cristal = f.cristal;
        sube.poner(f.grande);
        sube.bringToFront();
        sube.setAlpha(0);
        fundiendo = true;
        sube.animate().alpha(1).setDuration(FUNDIDO_MS).withEndAction(() -> {
            fundiendo = false;
            vaciar(baja);
            negro(false);
            if (enCola != null) {
                Pintor.Foto s = enCola;
                String i = idEnCola;
                enCola = null;
                if (i.equals(pedido) && !i.equals(puesto)) poner(i, s);
                else s.grande.recycle();
            }
        }).start();
        for (Cristal x : cristales) x.fondo(cristal, primera ? 0 : FUNDIDO_MS);
    }

    /** Quita la foto de la vista y suelta su memoria de vídeo cuando el dibujo ya no la usa. */
    private void vaciar(Tarjeta.Imagen v) {
        cambiar(v, null);
    }

    private void cambiar(Tarjeta.Imagen v, Bitmap nuevo) {
        Bitmap vieja = v.mapa();
        v.poner(nuevo);
        if (vieja != null && vieja != cristal && vieja != nuevo && vieja.getWidth() > 160) {
            mano.postDelayed(vieja::recycle, 400);
        }
    }

    void movimiento(boolean si) {
        movimiento = si;
        animar();
    }

    private void animar() {
        if (paseo != null) paseo.cancel();
        paseo = null;
        if (!movimiento || !activo) return;
        paseo = ObjectAnimator.ofPropertyValuesHolder(this,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1.04f, 1.10f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1.04f, 1.10f),
                PropertyValuesHolder.ofFloat(View.TRANSLATION_X, 0, -U.f(13)),
                PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, 0, -U.f(9)));
        paseo.setDuration(22_000);
        paseo.setInterpolator(new AccelerateDecelerateInterpolator());
        paseo.setRepeatMode(ValueAnimator.REVERSE);
        paseo.setRepeatCount(ValueAnimator.INFINITE);
        paseo.start();
    }

    void activar() {
        if (activo) return;
        activo = true;
        animar();
        if (puesto == null || !puesto.equals(pedido)) cargar();
    }

    /** No se ve: fuera las fotos grandes. La copia del cristal (58 KB) se queda para volver sin negro. */
    void descansar() {
        activo = false;
        mano.removeCallbacks(cargar);
        animar();
        for (Tarjeta.Imagen v : capas) v.animate().cancel();
        fundiendo = false;
        if (enCola != null) enCola.grande.recycle();
        enCola = null;
        puesto = null;
        negro(true);
        vaciar(capas[1 - arriba]);
        cambiar(capas[arriba], cristal);
        capas[arriba].setAlpha(1);
    }
}
