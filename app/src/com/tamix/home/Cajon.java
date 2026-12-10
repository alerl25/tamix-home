package com.tamix.home;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.tamix.home.logica.Foco;
import com.tamix.home.logica.Rejilla;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Rejilla a pantalla completa: todas las apps, resultados de búsqueda o fondos para elegir. */
final class Cajon extends Capa {
    static final class Pieza {
        final String nombre, detalle;
        final Supplier<Bitmap> imagen;
        final Runnable abrir, opciones;

        Pieza(String nombre, String detalle, Supplier<Bitmap> imagen, Runnable abrir, Runnable opciones) {
            this.nombre = nombre;
            this.detalle = detalle;
            this.imagen = imagen;
            this.abrir = abrir;
            this.opciones = opciones;
        }
    }

    private static final int COL = 6;
    private static final float ARRIBA = 296, PASO_X = 290, PASO_Y = 190;
    private final List<Pieza> piezas;
    private final List<Tarjeta> tarjetas = new ArrayList<>();
    private final Rejilla rejilla;
    private final FrameLayout pagina;
    private final TextView nombre, detalle;
    private boolean cerrado;

    Cajon(Inicio c, String titulo, List<Pieza> piezas) {
        super(c);
        this.piezas = piezas;
        rejilla = new Rejilla(COL, piezas.size());
        addView(cristal(c, 0, 0, 0, Cristal.DENSO), new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        FrameLayout ventana = new FrameLayout(c);
        ventana.setClipBounds(new Rect(0, 0, U.ancho(), U.p(1080 - ARRIBA + 46)));
        addView(ventana, U.en(0, ARRIBA - 46, 1920, 1080 - ARRIBA + 46));
        pagina = U.caja(c);
        ventana.addView(pagina, U.en(0, 0, 1920, Math.max(1080, rejilla.filas() * PASO_Y + 300)));
        TextView t = U.texto(c, U.T_ROTULO, 600, 10);
        t.setText(titulo);
        addView(t, U.en(U.MARGEN_X, U.MARGEN_Y, 1700, 44));
        nombre = U.texto(c, U.T_TITULO, 700, 20);
        nombre.setEllipsize(android.text.TextUtils.TruncateAt.END);
        addView(nombre, U.en(96, 112, 1728, 86));
        detalle = U.texto(c, U.T_CUERPO, 400, 12);
        addView(detalle, U.en(96, 198, 1728, 40));
        for (int k = 0; k < piezas.size(); k++) {
            Tarjeta x = new Tarjeta(c, Pintor.APP_W, Pintor.APP_H, Pintor.APP_R, true);
            tarjetas.add(x);
            pagina.addView(x, U.en(96 + (k % COL) * PASO_X, 46 + (k / COL) * PASO_Y, Pintor.APP_W, Pintor.APP_H));
        }
        for (int k = 0; k < piezas.size(); k++) {
            final int n = k;
            inicio.taller.execute(() -> {
                if (cerrado) return;
                Bitmap b = piezas.get(n).imagen.get();
                inicio.mano.post(() -> tarjetas.get(n).imagen(b));
            });
        }
        pinta();
    }

    void poner(int k) {
        rejilla.poner(k);
        pinta();
    }

    @Override
    void mover(Foco.Dir d) {
        if (rejilla.mover(d)) pinta();
    }

    private void pinta() {
        if (piezas.isEmpty()) {
            nombre.setText("Nada por aquí");
            return;
        }
        int i = rejilla.indice();
        for (int k = 0; k < tarjetas.size(); k++) tarjetas.get(k).enfocar(k == i);
        nombre.setText(piezas.get(i).nombre);
        detalle.setText(piezas.get(i).detalle);
        float max = Math.max(0, rejilla.filas() * PASO_Y + 70 - (1080 - ARRIBA));
        float quiere = Math.max(0, Math.min(max, (rejilla.fila() - 1) * PASO_Y));
        pagina.animate().translationY(-U.f(quiere)).setDuration(260).setInterpolator(U.DESLIZA).start();
    }

    @Override
    void pulsar(boolean largo) {
        if (piezas.isEmpty()) return;
        Pieza p = piezas.get(rejilla.indice());
        if (!largo) p.abrir.run();
        else if (p.opciones != null) p.opciones.run();
    }

    @Override
    boolean atras() {
        if (rejilla.fila() == 0) return false;
        rejilla.poner(0);
        pinta();
        return true;
    }

    @Override
    void salir() {
        cerrado = true;
        super.salir();
    }
}
