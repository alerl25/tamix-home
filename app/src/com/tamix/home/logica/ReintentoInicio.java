package com.tamix.home.logica;

/**
 * Conserva una petición de Inicio hasta que acaba la ventana de repetición (reloj monótono).
 * Copiado de HomeRetry de dumbtv (MIT, Copyright (c) 2026 dumbtv contributors). Ver THIRD_PARTY.md.
 */
public final class ReintentoInicio {
    private static final long REPETIR_MS = 1000;
    private long ultimo = -REPETIR_MS;
    private boolean pendiente;

    public void pedir() { pendiente = true; }

    /** Milisegundos hasta el intento pendiente, o -1 si no hay. */
    public long espera(long ahora) {
        return pendiente ? Math.max(0, ultimo + REPETIR_MS - ahora) : -1;
    }

    public boolean tomar(long ahora) {
        if (espera(ahora) != 0) return false;
        pendiente = false;
        ultimo = ahora;
        return true;
    }

    public void cancelar() { pendiente = false; }
}
