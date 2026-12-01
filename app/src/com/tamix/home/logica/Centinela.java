package com.tamix.home.logica;

/**
 * Qué hacer ante cada cambio de ventana. Sin Android, para poder probarlo.
 * Reglas tomadas de Guard y OwnWindow de dumbtv y de la pausa de FireFrame (MIT). Ver THIRD_PARTY.md.
 */
public final class Centinela {
    public enum Que { NADA, CANCELAR, SOLTAR, TOMAR }

    public static final String AMAZON = "com.amazon.tv.launcher";
    public static final String AMAZON_INICIO = "com.amazon.tv.launcher.ui.HomeActivity_vNext";
    /** Abrir el inicio de Amazon a propósito también puede emitir la señal de Inicio. */
    static final long IGNORAR_SENAL_MS = 3000;

    private final String propio;
    private final String claseTapa;
    private final String claseInicio;
    private boolean pausado, enAmazon, delante, vistaAlguna;
    private long ignorarSenalHasta = Long.MIN_VALUE;

    public Centinela(String paquetePropio, String claseTapa, String claseInicio) {
        this.propio = paquetePropio;
        this.claseTapa = claseTapa;
        this.claseInicio = claseInicio;
    }

    public boolean enAmazon() { return enAmazon; }
    public boolean pausado() { return pausado; }
    public boolean delante() { return delante; }
    public boolean vistaAlguna() { return vistaAlguna; }
    public void delante(boolean si) { delante = si; }

    public void pausar(long ahora) {
        pausado = true;
        ignorarSenalHasta = ahora + IGNORAR_SENAL_MS;
    }

    public Que ventana(String paquete, String clase, boolean bloqueado) {
        if (paquete == null) return Que.NADA;
        if (!AMAZON.equals(paquete)) {
            if ("com.android.systemui".equals(paquete) || "android".equals(paquete)) return Que.NADA;
            boolean nuestra = propio.equals(paquete);
            // La tapa, o un aviso atrasado de nuestro inicio, no dicen qué hay delante.
            if (nuestra && clase != null
                    && (claseTapa.equals(clase) || (claseInicio.equals(clase) && !delante))) return Que.NADA;
            vistaAlguna = true;
            enAmazon = false;
            pausado = false;
            return nuestra ? Que.CANCELAR : Que.SOLTAR;
        }
        vistaAlguna = true;
        enAmazon = AMAZON_INICIO.equals(clase);
        if (bloqueado || pausado || !enAmazon) return Que.CANCELAR;
        return Que.TOMAR;
    }

    /** La pantalla se enciende: Android reanuda lo que había sin avisar de ventana nueva. */
    public boolean alEncender(boolean bloqueado) {
        return !bloqueado && !pausado && enAmazon && !delante;
    }

    /** Señal de la tecla Inicio. Es falsificable, así que solo actúa sobre el inicio de Amazon. */
    public boolean senalInicio(long ahora, boolean bloqueado) {
        if (ahora < ignorarSenalHasta) return false;
        pausado = false;
        return enAmazon && !bloqueado && !delante;
    }
}
