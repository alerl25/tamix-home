package com.tamix.home;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

/** Botón cuadrado de cristal de la esquina superior, con el radio común. */
final class Boton extends FrameLayout {
    static final float LADO = 76;
    final Cristal cristal;
    private final View halo, luz;

    Boton(Context c, float x, float y, int icono) {
        super(c);
        U.libre(this);
        int m = Pintor.margenHalo();
        halo = new Tarjeta.Imagen(c, Pintor.anillo(LADO));
        halo.setAlpha(0);
        LayoutParams lh = new LayoutParams(U.p(LADO + 2 * m), U.p(LADO + 2 * m));
        lh.leftMargin = lh.topMargin = lh.rightMargin = lh.bottomMargin = -U.p(m);
        addView(halo, lh);
        cristal = new Cristal(c, x, y, U.RADIO, Cristal.MEDIO);
        addView(cristal, U.en(0, 0, LADO, LADO));
        luz = new View(c);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(U.f(U.RADIO));
        g.setColor(0x40FFFFFF);
        luz.setBackground(g);
        luz.setAlpha(0);
        addView(luz, U.en(0, 0, LADO, LADO));
        ImageView i = new ImageView(c);
        i.setImageResource(icono);
        addView(i, U.en(21, 21, 34, 34));
    }

    @Override
    protected void onMeasure(int a, int b) {
        super.onMeasure(a, b);
        setMeasuredDimension(U.p(LADO), U.p(LADO));
    }

    void enfocar(boolean si) {
        float e = si ? 1.1f : 1;
        setTranslationZ(si ? 1 : 0);
        luz.animate().alpha(si ? 1 : 0).setDuration(160).start();
        halo.animate().alpha(si ? 1 : 0).setDuration(160).start();
        animate().scaleX(e).scaleY(e).setDuration(160).setInterpolator(U.CRECE).start();
    }
}
