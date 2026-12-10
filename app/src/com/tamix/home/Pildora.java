package com.tamix.home;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

/** Aviso de cristal junto a los botones de arriba: hay versión nueva de Tamix IPTV. */
final class Pildora extends FrameLayout {
    static final float W = 420, H = 76;
    final Cristal cristal;
    private final View luz;
    private final TextView texto;

    Pildora(Context c, float x, float y) {
        super(c);
        U.libre(this);
        cristal = new Cristal(c, x, y, U.RADIO, Cristal.MEDIO);
        addView(cristal, U.en(0, 0, W, H));
        luz = new View(c);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(U.f(U.RADIO));
        g.setColor(0x40FFFFFF);
        luz.setBackground(g);
        luz.setAlpha(0);
        addView(luz, U.en(0, 0, W, H));
        ImageView i = new ImageView(c);
        i.setImageResource(R.drawable.ic_bajar);
        addView(i, U.en(26, 21, 34, 34));
        texto = U.texto(c, U.T_CUERPO, 600, 8);
        texto.setGravity(Gravity.CENTER_VERTICAL);
        texto.setEllipsize(android.text.TextUtils.TruncateAt.END);
        addView(texto, U.en(74, 0, W - 96, H));
    }

    @Override
    protected void onMeasure(int a, int b) {
        super.onMeasure(a, b);
        setMeasuredDimension(U.p(W), U.p(H));
    }

    void texto(String s) {
        texto.setText(s);
    }

    void enfocar(boolean si) {
        float e = si ? 1.06f : 1;
        setTranslationZ(si ? 1 : 0);
        luz.animate().alpha(si ? 1 : 0).setDuration(160).start();
        animate().scaleX(e).scaleY(e).setDuration(160).setInterpolator(U.CRECE).start();
    }
}
