package com.tamix.home;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

import com.tamix.home.logica.Foco;

/** Pantalla que se abre encima del inicio (ajustes, cajón…). Recibe las teclas mientras está. */
abstract class Capa extends FrameLayout {
    final Inicio inicio;
    private Cristal cristal;

    Capa(Inicio c) {
        super(c);
        inicio = c;
        U.libre(this);
    }

    Cristal cristal(Context c, float x, float y, float radio, int color) {
        cristal = new Cristal(c, x, y, radio, color, radio > 0);
        // Si aún no hay foto, que no se transparente lo de debajo.
        cristal.setBackgroundColor(0xFF0A0C16);
        inicio.fondo.unir(cristal);
        return cristal;
    }

    abstract void mover(Foco.Dir d);

    abstract void pulsar(boolean largo);

    /** Devuelve true si Atrás se ha gastado dentro de la capa. */
    boolean atras() {
        return false;
    }

    /** Vuelve a verse tras cerrar otra encima. */
    void refrescar() {}

    void entrar() {
        setAlpha(0);
        animate().alpha(1).setDuration(180).start();
    }

    void salir() {
        animate().alpha(0).setDuration(140).withEndAction(() -> {
            if (cristal != null) inicio.fondo.soltar(cristal);
            inicio.quitarVista(this);
        }).start();
    }

    static View velo(Context c, int color) {
        View v = new View(c);
        v.setBackgroundColor(color);
        return v;
    }
}
