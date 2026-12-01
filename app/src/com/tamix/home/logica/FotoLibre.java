package com.tamix.home.logica;

import java.util.regex.Pattern;

/** Qué fotos de Wikimedia Commons valen de fondo y cómo se cita a su autor en pantalla. */
public final class FotoLibre {
    /** Colecciones de «imágenes destacadas» de Commons: fotografías reales de paisaje, elegidas por su comunidad. */
    public static final String[] COLECCIONES = {
            "Featured pictures of landscapes", "Featured pictures of cityscapes",
            "Featured pictures of mountains", "Featured pictures of coasts",
    };
    private static final Pattern LICENCIA = Pattern.compile(
            "CC0|Public domain|CC BY(-SA)? [1-4]\\.[05]( [a-z]{2,3})?", Pattern.CASE_INSENSITIVE);
    private static final String LETRAS = "ABCDEFGHIJKLMNOPRSTVW";

    private FotoLibre() {}

    /** JPEG apaisado, con anchura de tele y licencia que deja usarlo citando al autor. */
    public static boolean vale(String mime, int w, int h, String licencia) {
        return "image/jpeg".equals(mime) && w >= 1920 && h > 0 && w * 10 >= h * 14 && w * 10 <= h * 32
                && licencia != null && LICENCIA.matcher(licencia.trim()).matches();
    }

    /** Colección del día: van rotando. */
    public static String coleccion(long dia) {
        return COLECCIONES[(int) Math.floorMod(dia, (long) COLECCIONES.length)];
    }

    /** Por dónde empezar a mirar dentro de la colección: una letra distinta cada día, siempre la misma ese día. */
    public static String prefijo(long dia) {
        long h = dia * 2654435761L;
        return String.valueOf(LETRAS.charAt((int) Math.floorMod(h >>> 8, (long) LETRAS.length())));
    }

    /** Cuántas hay que saltarse desde esa letra, para no repetir siempre la primera. */
    public static int salto(long dia, int cuantas) {
        return cuantas <= 0 ? 0 : (int) Math.floorMod((dia * 40503L) >>> 3, (long) cuantas);
    }

    /** «Autor · CC BY-SA 4.0 · Wikimedia Commons», sin etiquetas ni saltos y con el autor acortado. */
    public static String credito(String autorHtml, String licencia) {
        String a = autorHtml == null ? "" : autorHtml.replaceAll("<[^>]*>", " ").replaceAll("&[a-z#0-9]+;", " ")
                .replaceAll("[\\p{Cntrl}\\s]+", " ").trim();
        if (a.length() > 42) a = a.substring(0, 41).trim() + "…";
        String l = licencia == null ? "" : licencia.trim();
        return (a.isEmpty() ? "" : "Foto: " + a + " · ") + l + " · Wikimedia Commons";
    }
}
