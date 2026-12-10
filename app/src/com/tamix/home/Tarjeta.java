package com.tamix.home;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.widget.FrameLayout;

/** Tarjeta que crece y se ilumina al enfocarla: escala, halo y un aro blanco (nunca rojo). */
class Tarjeta extends FrameLayout {
    private static final ColorMatrixColorFilter BRILLO;

    static {
        ColorMatrix m = new ColorMatrix(), s = new ColorMatrix();
        m.setScale(1.12f, 1.12f, 1.12f, 1);
        s.setSaturation(1.1f);
        m.postConcat(s);
        BRILLO = new ColorMatrixColorFilter(m);
    }

    final float w, h;
    private final Cara cara;
    private final View halo;
    private boolean enfocada;

    Tarjeta(Context c, float w, float h, float r, boolean sombra) {
        this(c, w, h, r, sombra, false);
    }

    /** translucida: tarjeta de cristal; su halo va hueco para que la sombra no la oscurezca al enfocarla. */
    Tarjeta(Context c, float w, float h, float r, boolean sombra, boolean translucida) {
        super(c);
        this.w = w;
        this.h = h;
        U.libre(this);
        if (sombra) addView(new Imagen(c, Pintor.halo(w, h, r, false)), marco());
        halo = new Imagen(c, translucida ? Pintor.anillo(w, h) : Pintor.halo(w, h, r, true));
        halo.setAlpha(0);
        addView(halo, marco());
        cara = new Cara(c, U.f(r), translucida);
        addView(cara, new LayoutParams(U.p(w), U.p(h)));
    }

    private LayoutParams marco() {
        int m = Pintor.margenHalo();
        LayoutParams lp = new LayoutParams(U.p(w + 2 * m), U.p(h + 2 * m));
        lp.leftMargin = lp.topMargin = lp.rightMargin = lp.bottomMargin = -U.p(m);
        return lp;
    }

    @Override
    protected void onMeasure(int a, int b) {
        super.onMeasure(a, b);
        setMeasuredDimension(U.p(w), U.p(h));
    }

    void imagen(Bitmap b) {
        cara.b = b;
        cara.invalidate();
    }

    boolean tieneImagen() {
        return cara.b != null;
    }

    void enfocar(boolean si) {
        if (si == enfocada) return;
        enfocada = si;
        setTranslationZ(si ? 1 : 0);
        float e = si ? Pintor.FOCO : 1f;
        animate().scaleX(e).scaleY(e).setDuration(160).setInterpolator(U.CRECE).start();
        halo.animate().alpha(si ? 1 : 0).setDuration(160).start();
        cara.p.setColorFilter(si ? BRILLO : null);
        cara.foco = si;
        cara.invalidate();
    }

    /** Dibuja el mapa ya pintado; mientras llega, un hueco de cristal. */
    private static final class Cara extends View {
        final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        private final Paint hueco = new Paint(Paint.ANTI_ALIAS_FLAG), aro = new Paint(Paint.ANTI_ALIAS_FLAG),
                luz = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean translucida;
        private final RectF r = new RectF();
        private final float radio, medio;
        Bitmap b;
        boolean foco;

        Cara(Context c, float radio, boolean translucida) {
            super(c);
            this.radio = radio;
            this.translucida = translucida;
            luz.setColor(0x24FFFFFF);
            hueco.setColor(0x1AFFFFFF);
            aro.setStyle(Paint.Style.STROKE);
            aro.setColor(0xF2FFFFFF);
            aro.setStrokeWidth(Math.max(2, U.f(3)));
            medio = aro.getStrokeWidth() / 2;
        }

        @Override
        protected void onDraw(Canvas c) {
            r.set(0, 0, getWidth(), getHeight());
            // En cristal el filtro de brillo no se ve: la luz del foco es un velo blanco, como en los botones.
            if (foco && translucida) c.drawRoundRect(r, radio, radio, luz);
            if (b != null) c.drawBitmap(b, null, r, p);
            else c.drawRoundRect(r, radio, radio, hueco);
            if (foco) {
                r.inset(medio, medio);
                c.drawRoundRect(r, radio - medio, radio - medio, aro);
            }
        }

        @Override
        public boolean hasOverlappingRendering() {
            return false;
        }
    }

    /** Mapa estirado a toda la vista. */
    static final class Imagen extends View {
        private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final RectF r = new RectF();
        private Bitmap b;

        Imagen(Context c, Bitmap b) {
            super(c);
            this.b = b;
        }

        void poner(Bitmap x) {
            b = x;
            invalidate();
        }

        Bitmap mapa() {
            return b;
        }

        @Override
        protected void onDraw(Canvas c) {
            if (b == null) return;
            r.set(0, 0, getWidth(), getHeight());
            c.drawBitmap(b, null, r, p);
        }

        @Override
        public boolean hasOverlappingRendering() {
            return false;
        }
    }
}
