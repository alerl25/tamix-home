package com.tamix.home;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;

/**
 * Cristal esmerilado: Android 11 no tiene RenderEffect, así que detrás lleva la copia pequeña ya
 * desenfocada del fondo, a tamaño de pantalla y colocada en su sitio, recortada por el contorno.
 */
final class Cristal extends FrameLayout {
    private final float x0, y0;
    private final Tarjeta.Imagen[] capas = new Tarjeta.Imagen[2];
    private final View tinte;
    private int arriba;

    /** x0, y0: su sitio en la pantalla, en medidas del boceto, sin desplazamiento. */
    Cristal(Context c, float x0, float y0, float radio, int color, boolean brilloArriba) {
        super(c);
        this.x0 = x0;
        this.y0 = y0;
        final float r = U.f(radio);
        if (r > 0) {
            setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View v, Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r);
                }
            });
            setClipToOutline(true);
        }
        for (int i = 0; i < 2; i++) {
            capas[i] = new Tarjeta.Imagen(c, null);
            capas[i].setTranslationX(-U.f(x0));
            capas[i].setTranslationY(-U.f(y0));
            addView(capas[i], new LayoutParams(U.ancho(), U.alto()));
        }
        capas[1].setAlpha(0);
        tinte = new Tinte(c, color, r, brilloArriba);
        addView(tinte, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    void tinte(float alfa) {
        tinte.animate().alpha(alfa).setDuration(160).start();
    }

    /** Cambia el fondo con el mismo fundido que la foto. */
    void fondo(Bitmap b, int ms) {
        Tarjeta.Imagen baja = capas[arriba], sube = capas[1 - arriba];
        if (baja.mapa() == b) return;
        arriba = 1 - arriba;
        sube.poner(b);
        sube.bringToFront();
        tinte.bringToFront();
        sube.animate().cancel();
        baja.animate().cancel();
        baja.setAlpha(1);
        if (ms == 0 || baja.mapa() == null) {
            sube.setAlpha(1);
        } else {
            sube.setAlpha(0);
            sube.animate().alpha(1).setDuration(ms).start();
        }
    }

    /** La página se ha movido: el cristal va con ella, pero lo que se ve detrás no. */
    void desplazar(float dy, int ms) {
        for (View v : capas) {
            float t = -U.f(y0) - dy;
            if (ms == 0) v.setTranslationY(t);
            else v.animate().translationY(t).setDuration(ms).setInterpolator(U.DESLIZA).start();
        }
    }

    private static final class Tinte extends View {
        private final int color;
        private final float r;
        private final boolean brillo;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Tinte(Context c, int color, float r, boolean brillo) {
            super(c);
            this.color = color;
            this.r = r;
            this.brillo = brillo;
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1, U.f(2)));
            p.setShader(new LinearGradient(0, 0, 0, U.f(26), 0x3AFFFFFF, 0, Shader.TileMode.CLAMP));
        }

        @Override
        protected void onDraw(Canvas c) {
            c.drawColor(color);
            if (brillo) c.drawRoundRect(0, 0, getWidth(), getHeight(), r, r, p);
        }
    }
}
