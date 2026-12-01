package com.tamix.home.logica;

/** Foco en una rejilla: conserva la columna aunque la última fila sea más corta. */
public final class Rejilla {
    private final int columnas;
    private int n;
    private int i;
    private int col;

    public Rejilla(int columnas, int n) {
        this.columnas = columnas;
        this.n = n;
    }

    public int indice() { return i; }
    public int fila() { return i / columnas; }
    public int filas() { return (n + columnas - 1) / columnas; }

    public void poner(int k) {
        i = Math.max(0, Math.min(k, n - 1));
        col = i % columnas;
    }

    public boolean mover(Foco.Dir d) {
        int antes = i;
        switch (d) {
            case IZQ:
                if (i % columnas > 0) col = --i % columnas;
                break;
            case DER:
                if (i % columnas < columnas - 1 && i < n - 1) col = ++i % columnas;
                break;
            case ARR:
                if (fila() > 0) i = (fila() - 1) * columnas + col;
                break;
            default:
                if (fila() < filas() - 1) i = Math.min(n - 1, (fila() + 1) * columnas + col);
        }
        return antes != i;
    }
}
