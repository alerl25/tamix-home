package com.tamix.home;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Medidas del boceto (lienzo de 1920x1080) pasadas a la pantalla real, y piezas comunes. */
final class U {
    static final Interpolator CRECE = new PathInterpolator(.2f, .9f, .3f, 1.2f);
    static final Interpolator DESLIZA = new PathInterpolator(.2f, .8f, .2f, 1f);
    static final int SOMBRA = 0x99000000;

    // --- Sistema de diseño (10-dic-2026): tres colores, un solo radio, márgenes anchos ---
    /** El único radio de esquina: paneles, tarjetas, botones, avisos y miniaturas. */
    static final float RADIO = 24;
    /** Márgenes de seguridad del lienzo de 1920x1080 y el paso de la rejilla. */
    static final float MARGEN_X = 96, MARGEN_Y = 64, PASO = 8;
    /** Color 1, la familia del fondo (tinta y grafito); en texto, solo blanco con más o menos alfa. */
    static final int TINTA = 0xFF07080B, GRAFITO = 0xFF15171C, GRAFITO_CLARO = 0xFF262A32;
    /** Color 3, el único acento: el rojo de Tamix. Nunca para el foco, que va en blanco. */
    static final int ACENTO = 0xFFDC0A06;
    /** Escala de letra, en px del lienzo. */
    static final float T_RELOJ = 104, T_TITULO = 64, T_PANEL = 46, T_TARJETA = 36, T_ROTULO = 29, T_CUERPO = 26, T_NOTA = 20;

    private static float k = 1f;

    private U() {}

    static void medir(int anchoPantalla) {
        k = anchoPantalla / 1920f;
    }

    static float f(float v) { return v * k; }
    static int p(float v) { return Math.round(v * k); }
    static int ancho() { return p(1920); }
    static int alto() { return p(1080); }

    static FrameLayout.LayoutParams en(float x, float y, float w, float h) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w < 0 ? (int) w : p(w), h < 0 ? (int) h : p(h));
        lp.leftMargin = p(x);
        lp.topMargin = p(y);
        return lp;
    }

    static FrameLayout caja(Context c) {
        FrameLayout f = new FrameLayout(c);
        libre(f);
        return f;
    }

    static void libre(ViewGroup g) {
        g.setClipChildren(false);
        g.setClipToPadding(false);
    }

    static TextView texto(Context c, float tam, int peso, float sombra) {
        TextView t = new TextView(c);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, f(tam));
        t.setTextColor(0xFFFFFFFF);
        t.setTypeface(peso <= 300 ? Typeface.create("sans-serif-light", Typeface.NORMAL)
                : Typeface.create(Typeface.SANS_SERIF, peso, false));
        t.setIncludeFontPadding(false);
        t.setSingleLine(true);
        if (sombra > 0) t.setShadowLayer(f(sombra), 0, f(2), SOMBRA);
        t.setFocusable(false);
        return t;
    }
}
