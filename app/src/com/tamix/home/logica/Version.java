package com.tamix.home.logica;

import java.util.Collections;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Versiones «0.38.0» de Tamix IPTV: leer la publicada y saber si es más nueva que la instalada. */
public final class Version {
    /** Adonde redirige «releases/latest» del repositorio público de versiones, y nada más. */
    private static final Pattern ENLACE = Pattern.compile(
            "https://github\\.com/alerl25/tamix-iptv-releases/releases/tag/v(\\d{1,4}(\\.\\d{1,4}){1,3})");
    /** Lo mismo para las versiones de la propia Tamix Home. */
    private static final Pattern ENLACE_HOME = Pattern.compile(
            "https://github\\.com/alerl25/tamix-home/releases/tag/v(\\d{1,4}(\\.\\d{1,4}){1,3})");
    private static final Pattern FORMA = Pattern.compile("\\d{1,4}(\\.\\d{1,4}){1,3}");

    /**
     * Huella SHA-256 del certificado con que se firma Tamix IPTV. Es pública (va dentro de cada APK publicada) y
     * sirve para instalarla desde cero aunque Tamix Home esté firmada con otra clave (compilada por otra persona).
     */
    public static final String FIRMA_TAMIX = "f786c18b1b44cf8f8cfc75fac815e13aa4c114480f02b40eaca904311058d5e2";

    private Version() {}

    /**
     * Qué versión de Tamix IPTV ofrecer, o null. Si no está instalada, se ofrece instalar la última publicada
     * siempre («No avisarme» solo calla actualizaciones). Si lo está, solo una posterior que no se haya saltado.
     */
    public static String ofrecer(String publicada, String saltada, String instalada) {
        if (!valida(publicada)) return null;
        if (instalada == null) return publicada;
        if (publicada.equals(saltada)) return null;
        return mayor(publicada, instalada) ? publicada : null;
    }

    /**
     * ¿Se puede entregar la descarga al instalador? Con Tamix IPTV instalada, la firma tiene que ser la suya
     * (y si Android no deja leer la del fichero, la comprueba él al actualizar). Sin ella, tiene que ser la de
     * Tamix o la de quien firmó Tamix Home; una instalación desde cero sin poder leer la firma no se hace.
     */
    public static boolean firmaValida(Set<String> descarga, Set<String> instalada, Set<String> propia) {
        if (descarga.isEmpty()) return instalada != null;
        if (instalada != null) return !Collections.disjoint(descarga, instalada);
        return descarga.contains(FIRMA_TAMIX) || !Collections.disjoint(descarga, propia);
    }

    /** La APK de una versión publicada, con su nombre; null si la versión no tiene forma de versión. */
    public static String enlaceApk(String v) {
        return valida(v)
                ? "https://github.com/alerl25/tamix-iptv-releases/releases/download/v" + v + "/Tamix-IPTV-" + v + "-Android.apk"
                : null;
    }

    /** La APK de una versión publicada de Tamix Home; null si la versión no tiene forma de versión. */
    public static String enlaceApkHome(String v) {
        return valida(v)
                ? "https://github.com/alerl25/tamix-home/releases/download/v" + v + "/Tamix-Home-" + v + ".apk"
                : null;
    }

    /** La versión que nombra la redirección, o null si no es exactamente lo esperado. */
    public static String deEnlace(String destino) {
        return leer(ENLACE, destino);
    }

    public static String deEnlaceHome(String destino) {
        return leer(ENLACE_HOME, destino);
    }

    private static String leer(Pattern forma, String destino) {
        if (destino == null) return null;
        Matcher m = forma.matcher(destino.trim());
        return m.matches() ? m.group(1) : null;
    }

    public static boolean valida(String v) {
        return v != null && FORMA.matcher(v).matches();
    }

    /** true si a es posterior a b. Lo que no tenga forma de versión nunca es «mayor». */
    public static boolean mayor(String a, String b) {
        if (!valida(a) || !valida(b)) return false;
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? Integer.parseInt(x[i]) : 0, q = i < y.length ? Integer.parseInt(y[i]) : 0;
            if (p != q) return p > q;
        }
        return false;
    }
}
