package com.tamix.home;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;

import com.tamix.home.logica.Pixeles;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Todo lo que se dibuja una vez y fuera del hilo de pantalla: fondos, tarjetas, sombras y halos. */
final class Pintor {
    /** Se pinta al tamaño que tendrá enfocada, para que no pierda nitidez al crecer. */
    static final float FOCO = 1.07f;
    private static final int HALO = 90, REDUCE = 4;
    private static final Map<String, Bitmap> HALOS = new HashMap<>();

    /** Fondo ya sombreado y su copia pequeña desenfocada para el cristal. */
    static final class Foto {
        final Bitmap grande, cristal;

        Foto(Bitmap grande, Bitmap cristal) {
            this.grande = grande;
            this.cristal = cristal;
        }
    }

    private Pintor() {}

    // --- Fondos ---

    /**
     * Los fondos incluidos llevan el velo ya pintado (tools/fondos.py): la grande se decodifica
     * directamente a memoria de vídeo, sin copia intermedia ni pasadas por software, y el cristal sale de
     * una segunda lectura a un octavo de tamaño.
     */
    static Foto fondo(Context c, String id) {
        Bitmap g;
        try {
            g = asset(c, id, U.ancho(), U.alto(), Bitmap.Config.HARDWARE);
        } catch (RuntimeException sinVideo) {
            g = null;
        }
        if (g == null) {
            g = asset(c, id, U.ancho(), U.alto(), Bitmap.Config.ARGB_8888);
            if (g == null) return null;
            g.setHasAlpha(false);
            g = gpu(g);
        }
        Bitmap m = asset(c, id, 160, 90, Bitmap.Config.ARGB_8888);
        if (m == null) return null;
        Bitmap k = recorte(m, 160, 90);
        if (k != m) m.recycle();
        int[] px = pixeles(k);
        Pixeles.desenfocar(px, 160, 90, 2);
        Pixeles.saturar(px, 1.45f, 1f);
        k.setPixels(px, 0, 160, 0, 0, 160, 90);
        return new Foto(g, k);
    }

    /** Foto descargada (la del día): aquí sí se recorta y se le pinta el velo en el aparato. */
    static Foto fondoFichero(String ruta) {
        Bitmap b = fichero(ruta, U.ancho(), U.alto());
        return b == null ? null : foto(b, U.ancho(), U.alto());
    }

    /** Fondo de «Para seguir viendo»: la carátula desenfocada. Basta pequeña, se estira. */
    static Foto fondoDe(Bitmap caratula) {
        Bitmap m = recorte(caratula, 160, 90);
        int[] px = pixeles(m);
        Pixeles.desenfocar(px, 160, 90, 4);
        Pixeles.saturar(px, 1.5f, .85f);
        m.setPixels(px, 0, 160, 0, 0, 160, 90);
        return foto(m, 480, 270);
    }

    /** Lo mismo en el aparato, para lo que no viene preparado (la carátula de «Para seguir viendo»). */
    private static Foto foto(Bitmap origen, int maxW, int maxH) {
        int w = Math.min(maxW, Math.max(origen.getWidth(), 480)), h = Math.round(w * 9 / 16f);
        Bitmap b = recorte(origen, w, h);
        if (b != origen) origen.recycle();
        Canvas k = new Canvas(b);
        Paint p = new Paint(Paint.DITHER_FLAG);
        p.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{0x80000000, 0x00000000, 0x0D000000, 0x9904050C, 0xE004050C},
                new float[]{0, .26f, .42f, .74f, 1}, Shader.TileMode.CLAMP));
        k.drawRect(0, 0, w, h, p);
        p.setShader(new LinearGradient(0, 0, w * .48f, 0, 0x73000000, 0, Shader.TileMode.CLAMP));
        k.drawRect(0, 0, w, h, p);
        Bitmap c = recorte(recorteSuave(b), 160, 90);
        int[] px = pixeles(c);
        Pixeles.desenfocar(px, 160, 90, 2);
        Pixeles.saturar(px, 1.45f, 1f);
        c.setPixels(px, 0, 160, 0, 0, 160, 90);
        b.setHasAlpha(false);
        return new Foto(gpu(b), c);
    }

    /** Paso intermedio para que la reducción grande no tenga dientes. */
    private static Bitmap recorteSuave(Bitmap b) {
        return b.getWidth() > 700 ? Bitmap.createScaledBitmap(b, b.getWidth() / 4, b.getHeight() / 4, true) : b;
    }

    private static int[] pixeles(Bitmap b) {
        int[] px = new int[b.getWidth() * b.getHeight()];
        b.getPixels(px, 0, b.getWidth(), 0, 0, b.getWidth(), b.getHeight());
        return px;
    }

    /** A memoria de vídeo y fuera la copia de sistema: así no se cuenta dos veces. */
    static Bitmap gpu(Bitmap b) {
        try {
            Bitmap h = b.copy(Bitmap.Config.HARDWARE, false);
            if (h != null) {
                b.recycle();
                return h;
            }
        } catch (RuntimeException sinVideo) {
            // se queda la copia normal
        }
        return b;
    }

    static Bitmap asset(Context c, String id, int w, int h, Bitmap.Config cfg) {
        AssetManager a = c.getAssets();
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream i = a.open(id + ".jpg")) {
            BitmapFactory.decodeStream(i, null, o);
        } catch (IOException e) {
            return null;
        }
        o.inSampleSize = muestra(o.outWidth, o.outHeight, w, h);
        o.inJustDecodeBounds = false;
        o.inPreferredConfig = cfg;
        o.inMutable = cfg != Bitmap.Config.HARDWARE;
        try (InputStream i = a.open(id + ".jpg")) {
            return BitmapFactory.decodeStream(i, null, o);
        } catch (IOException e) {
            return null;
        }
    }

    static Bitmap fichero(String ruta, int w, int h) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(ruta, o);
        if (o.outWidth <= 0 || o.outWidth > 4000 || o.outHeight > 4000) return null;
        o.inSampleSize = muestra(o.outWidth, o.outHeight, w, h);
        o.inJustDecodeBounds = false;
        return BitmapFactory.decodeFile(ruta, o);
    }

    private static int muestra(int ow, int oh, int w, int h) {
        int s = 1;
        while (ow / (s * 2) >= w && oh / (s * 2) >= h) s *= 2;
        return s;
    }

    /** Recorte centrado a un tamaño exacto, siempre modificable. */
    static Bitmap recorte(Bitmap b, int w, int h) {
        if (b.getWidth() == w && b.getHeight() == h && b.isMutable() && b.getConfig() == Bitmap.Config.ARGB_8888) return b;
        Bitmap r = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        cubrir(new Canvas(r), b, new RectF(0, 0, w, h), new Paint(Paint.FILTER_BITMAP_FLAG));
        return r;
    }

    private static void cubrir(Canvas k, Bitmap b, RectF en, Paint p) {
        float s = Math.max(en.width() / b.getWidth(), en.height() / b.getHeight());
        float w = en.width() / s, h = en.height() / s, x = (b.getWidth() - w) / 2, y = (b.getHeight() - h) / 2;
        k.drawBitmap(b, new Rect(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h)), en, p);
    }

    // --- Tarjetas ---

    private static Bitmap lienzo(float w, float h) {
        return Bitmap.createBitmap(Math.round(U.f(w) * FOCO), Math.round(U.f(h) * FOCO), Bitmap.Config.ARGB_8888);
    }

    /** Lienzo en medidas del boceto. */
    private static Canvas en(Bitmap b, float w, float h) {
        Canvas k = new Canvas(b);
        k.scale(b.getWidth() / w, b.getHeight() / h);
        return k;
    }

    /** Recorta las esquinas con borde suave (clipPath en Canvas normal deja dientes). */
    private static void esquinas(Canvas k, float w, float h, float r) {
        Path p = new Path();
        p.addRect(-2, -2, w + 2, h + 2, Path.Direction.CW);
        p.addRoundRect(new RectF(0, 0, w, h), r, r, Path.Direction.CCW);
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
        q.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        k.drawPath(p, q);
    }

    static final float SEC_W = 414, SEC_H = 232;

    /**
     * Tarjeta de sección: cristal fino (translúcido, brillo arriba y borde iluminado) con el icono y el
     * nombre en blanco. Si Tamix ha mandado sus dos portadas, van rectas a la derecha; sin ellas, nada
     * de carteles de muestra.
     */
    static Bitmap seccion(Context c, String nombre, int icono, Bitmap c1, Bitmap c2) {
        float w = SEC_W, h = SEC_H, r = U.RADIO;
        Bitmap b = lienzo(w, h);
        Canvas k = en(b, w, h);
        vidrio(k, w, h, 0x1AFFFFFF);
        if (c1 != null && c2 != null) {
            cartel(k, c1, w - 24 - 104 - 64, 38);
            cartel(k, c2, w - 24 - 104, 38);
        }
        icono(c, k, icono, 32, 32, 48, 255);
        rotulo(k, nombre, 32, h - 36, U.T_TARJETA, 0xFFFFFFFF, 8);
        esquinas(k, w, h, r);
        return gpu(b);
    }

    /** Superficie de cristal pintada en un mapa: tinte, brillo arriba, sombra abajo y borde iluminado. */
    private static void vidrio(Canvas k, float w, float h, int tinte) {
        float r = U.RADIO;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        p.setColor(tinte);
        k.drawRoundRect(0, 0, w, h, r, r, p);
        p.setColor(0xFFFFFFFF);
        p.setShader(new LinearGradient(0, 0, 0, h * .46f, 0x1AFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        k.drawRoundRect(0, 0, w, h, r, r, p);
        p.setShader(new LinearGradient(0, h, 0, h * .62f, 0x24000000, 0x00000000, Shader.TileMode.CLAMP));
        k.drawRoundRect(0, 0, w, h, r, r, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f);
        p.setShader(new LinearGradient(0, 0, 0, h, new int[]{0x59FFFFFF, 0x1AFFFFFF, 0x0FFFFFFF},
                new float[]{0, .45f, 1}, Shader.TileMode.CLAMP));
        k.drawRoundRect(.75f, .75f, w - .75f, h - .75f, r - .75f, r - .75f, p);
    }

    /** Portada real de Tamix, recta y con el radio común. */
    private static void cartel(Canvas k, Bitmap b, float x, float y) {
        RectF r = new RectF(x, y, x + 104, y + 156);
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        s.setColor(0x66000000);
        s.setMaskFilter(new BlurMaskFilter(10, BlurMaskFilter.Blur.NORMAL));
        k.drawRoundRect(x, y + 6, x + 104, y + 162, U.RADIO, U.RADIO, s);
        k.drawBitmap(redondo(b, 208, 312, U.RADIO * 2), null, r, new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
    }

    private static Bitmap redondo(Bitmap b, int w, int h, float r) {
        Bitmap o = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas k = new Canvas(o);
        cubrir(k, b, new RectF(0, 0, w, h), new Paint(Paint.FILTER_BITMAP_FLAG));
        esquinas(k, w, h, r);
        return o;
    }

    static void icono(Context c, Canvas k, int res, float x, float y, float t, int alfa) {
        Drawable d = c.getDrawable(res).mutate();
        d.setAlpha(alfa);
        // Se pide ya grande para que el vector se rasterice a su tamaño final.
        float s = 4;
        d.setBounds(0, 0, Math.round(t * s), Math.round(t * s));
        k.save();
        k.translate(x, y);
        k.scale(1 / s, 1 / s);
        d.draw(k);
        k.restore();
    }

    private static void rotulo(Canvas k, String t, float x, float base, float tam, int color, float sombra) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, 700, false));
        p.setTextSize(tam);
        p.setColor(color);
        if (sombra > 0) p.setShadowLayer(sombra, 0, 2, 0x77000000);
        k.drawText(t, x, base, p);
    }

    static final float APP_W = 264, APP_H = 148, APP_R = U.RADIO;

    /** Algunas apps declaran como banner su icono cuadrado. */
    static boolean apaisado(Drawable d) {
        return d.getIntrinsicHeight() > 0 && d.getIntrinsicWidth() >= d.getIntrinsicHeight() * 1.3f;
    }

    static Bitmap banner(Drawable d) {
        Bitmap r = lienzo(APP_W, APP_H);
        Canvas k = en(r, APP_W, APP_H);
        int iw = Math.max(1, d.getIntrinsicWidth()), ih = Math.max(1, d.getIntrinsicHeight());
        float s = Math.max(APP_W / iw, APP_H / ih);
        k.drawColor(U.GRAFITO);
        k.save();
        k.translate((APP_W - iw * s) / 2, (APP_H - ih * s) / 2);
        k.scale(s, s);
        d.setBounds(0, 0, iw, ih);
        d.setFilterBitmap(true);
        d.draw(k);
        k.restore();
        esquinas(k, APP_W, APP_H, APP_R);
        return gpu(r);
    }

    /** Sin banner: su icono sobre grafito (la paleta es de tres colores: el del icono es de la app). */
    static Bitmap iconoApp(Drawable d, String nombre) {
        Bitmap r = lienzo(APP_W, APP_H);
        Canvas k = en(r, APP_W, APP_H);
        superficie(k);
        k.save();
        k.translate(24, 38);
        k.scale(72 / 288f, 72 / 288f);
        d.setBounds(0, 0, 288, 288);
        d.draw(k);
        k.restore();
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        t.setTypeface(Typeface.create(Typeface.SANS_SERIF, 700, false));
        t.setColor(0xFFFFFFFF);
        lineas(k, t, nombre, 112, 136, 26);
        esquinas(k, APP_W, APP_H, APP_R);
        return gpu(r);
    }

    /** Nombre en una o dos líneas, centrado en vertical, con puntos suspensivos si no cabe. */
    private static void lineas(Canvas k, Paint t, String s, float x, float ancho, float tam) {
        String una = s, dos = null;
        t.setTextSize(tam);
        // Antes de partir una palabra, se encoge la letra.
        while (t.measureText(masLarga(s)) > ancho && t.getTextSize() > 17) t.setTextSize(t.getTextSize() - 1);
        if (t.measureText(s) > ancho) {
            int corte = t.breakText(s, true, ancho, null), esp = corte < s.length() && s.charAt(corte) == ' ' ? corte : s.lastIndexOf(' ', corte);
            if (esp <= 0) esp = corte;
            una = s.substring(0, esp).trim();
            dos = s.substring(esp).trim();
            if (t.measureText(dos) > ancho) dos = dos.substring(0, Math.max(0, t.breakText(dos, true, ancho - 18, null))).trim() + "…";
        }
        if (dos == null) k.drawText(una, x, 83, t);
        else {
            k.drawText(una, x, 67, t);
            k.drawText(dos, x, 99, t);
        }
    }

    private static String masLarga(String s) {
        String r = "";
        for (String p : s.split(" ")) if (p.length() > r.length()) r = p;
        return r;
    }

    /** Tarjeta de YouTube cuando no está instalada (abre su ficha en la tienda). Su logotipo, tal cual. */
    static Bitmap youtube() {
        Bitmap r = lienzo(APP_W, APP_H);
        Canvas k = en(r, APP_W, APP_H);
        superficie(k);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFFF0000);
        k.drawRoundRect(31, 51, 97, 97, 12, 12, p);
        p.setColor(0xFFFFFFFF);
        Path t = new Path();
        t.moveTo(57, 63);
        t.lineTo(57, 85);
        t.lineTo(76, 74);
        t.close();
        k.drawPath(t, p);
        rotulo(k, "YouTube", 111, 85, 30, 0xFFFFFFFF, 0);
        esquinas(k, APP_W, APP_H, APP_R);
        return gpu(r);
    }

    /** Fondo opaco de las tarjetas propias: grafito con el mismo brillo y borde que el cristal. */
    private static void superficie(Canvas k) {
        Paint p = new Paint(Paint.DITHER_FLAG);
        p.setShader(new LinearGradient(0, 0, 0, APP_H, U.GRAFITO_CLARO, U.GRAFITO, Shader.TileMode.CLAMP));
        k.drawRect(0, 0, APP_W, APP_H, p);
        vidrio(k, APP_W, APP_H, 0x00000000);
    }

    static Bitmap masApps(Context c) {
        Bitmap r = lienzo(APP_W, APP_H);
        Canvas k = en(r, APP_W, APP_H);
        superficie(k);
        icono(c, k, R.drawable.ic_apps, 34, 50, 48, 255);
        rotulo(k, "Más apps", 96, 85, 30, 0xFFFFFFFF, 0);
        esquinas(k, APP_W, APP_H, APP_R);
        return gpu(r);
    }

    /** Miniatura de fondo para elegirlo. */
    static Bitmap miniatura(Context c, String id, String rotulo) {
        Bitmap r = lienzo(APP_W, APP_H);
        Canvas k = en(r, APP_W, APP_H);
        // ARGB_8888: en RGB_565 un degradado suave hace escalones.
        Bitmap f = id == null ? null : asset(c, id, r.getWidth(), r.getHeight(), Bitmap.Config.ARGB_8888);
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
        if (f != null) {
            cubrir(k, f, new RectF(0, 0, APP_W, APP_H), p);
            vidrio(k, APP_W, APP_H, 0x00000000);
        } else {
            superficie(k);
        }
        if (rotulo != null) {
            Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
            t.setTypeface(Typeface.create(Typeface.SANS_SERIF, 700, false));
            t.setColor(0xFFFFFFFF);
            lineas(k, t, rotulo, 28, 210, 28);
        }
        esquinas(k, APP_W, APP_H, APP_R);
        return gpu(r);
    }

    static final float CART_W = 212, CART_H = 318, CART_R = U.RADIO;

    static Bitmap seguir(Bitmap caratula, int progreso) {
        Bitmap r = lienzo(CART_W, CART_H);
        Canvas k = en(r, CART_W, CART_H);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        cubrir(k, caratula, new RectF(0, 0, CART_W, CART_H), p);
        // Barra recta (sin esquinas: el único radio es el de las superficies) y el acento rojo.
        p.setColor(0x55FFFFFF);
        k.drawRect(24, 292, 188, 298, p);
        p.setColor(U.ACENTO);
        if (progreso > 0) k.drawRect(24, 292, 24 + Math.max(6, 164 * progreso / 100f), 298, p);
        esquinas(k, CART_W, CART_H, CART_R);
        return gpu(r);
    }

    // --- Sombras y halos: pequeños, estirados y compartidos por tamaño ---

    /** Margen del halo alrededor de la tarjeta, en medidas del boceto. */
    static int margenHalo() {
        return HALO;
    }

    static synchronized Bitmap halo(float w, float h, float r, boolean luz) {
        String clave = w + "x" + h + "x" + r + luz;
        Bitmap b = HALOS.get(clave);
        if (b != null) return b;
        float k = U.f(1) / REDUCE;
        b = Bitmap.createBitmap(Math.round((w + 2 * HALO) * k), Math.round((h + 2 * HALO) * k), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.scale(b.getWidth() / (w + 2 * HALO), b.getHeight() / (h + 2 * HALO));
        c.translate(HALO, HALO);
        if (luz) {
            mancha(c, w, h, r, 22, 30, 0xBB000000);
            mancha(c, w, h, r, 0, 23, 0x57FFFFFF);
        } else {
            mancha(c, w, h, r, 10, 15, 0x77000000);
        }
        HALOS.put(clave, b);
        return b;
    }

    /** Halo con el centro vacío, para lo que es translúcido (botones y tarjetas de cristal). */
    static Bitmap anillo(float lado) {
        return anillo(lado, lado);
    }

    static synchronized Bitmap anillo(float w, float h) {
        String clave = "anillo" + w + "x" + h;
        Bitmap b = HALOS.get(clave);
        if (b != null) return b;
        b = halo(w, h, U.RADIO, true).copy(Bitmap.Config.ARGB_8888, true);
        Canvas c = new Canvas(b);
        c.scale(b.getWidth() / (w + 2 * HALO), b.getHeight() / (h + 2 * HALO));
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        c.drawRoundRect(HALO + 1, HALO + 1, HALO + w - 1, HALO + h - 1, U.RADIO - 1, U.RADIO - 1, p);
        HALOS.put(clave, b);
        return b;
    }

    private static void mancha(Canvas c, float w, float h, float r, float dy, float sigma, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        // sigma = radio * 0.57735 + 0.5
        p.setMaskFilter(new BlurMaskFilter(Math.max(1, (sigma - .5f) / .57735f), BlurMaskFilter.Blur.NORMAL));
        c.drawRoundRect(0, dy, w, h + dy, r, r, p);
    }
}
