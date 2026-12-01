package com.tamix.home.logica;

/** Una fila es una zona. Cada fila recuerda su posición y arriba/abajo va siempre a la contigua. */
public final class Foco {
    public enum Dir { IZQ, DER, ARR, ABA }

    private final int[] n;
    private final int[] mem;
    private final int inicial;
    private int y;

    public Foco(int inicial, int... tamanos) {
        this.inicial = inicial;
        n = tamanos.clone();
        mem = new int[n.length];
        y = inicial;
        asegurar();
    }

    public int fila() { return y; }
    public int pos() { return mem[y]; }
    public int pos(int fila) { return mem[fila]; }
    public int tam(int fila) { return n[fila]; }

    /** Cambia el tamaño de una fila sin perder la memoria de las demás. */
    public void tam(int fila, int cuantos) {
        n[fila] = Math.max(0, cuantos);
        mem[fila] = Math.max(0, Math.min(mem[fila], n[fila] - 1));
        asegurar();
    }

    public void poner(int fila, int pos) {
        if (fila < 0 || fila >= n.length || n[fila] == 0) return;
        y = fila;
        mem[fila] = Math.max(0, Math.min(pos, n[fila] - 1));
    }

    /** Devuelve true si el foco ha cambiado. Sin vuelta: en el borde no pasa nada. */
    public boolean mover(Dir d) {
        switch (d) {
            case IZQ:
                if (mem[y] == 0) return false;
                mem[y]--;
                return true;
            case DER:
                if (mem[y] >= n[y] - 1) return false;
                mem[y]++;
                return true;
            default:
                int paso = d == Dir.ARR ? -1 : 1;
                for (int k = y + paso; k >= 0 && k < n.length; k += paso) {
                    if (n[k] > 0) {
                        y = k;
                        return true;
                    }
                }
                return false;
        }
    }

    /** Atrás: vuelve a la fila principal, primera tarjeta. Devuelve true si algo ha cambiado. */
    public boolean volver() {
        if (n[inicial] == 0 || (y == inicial && mem[y] == 0)) return false;
        y = inicial;
        mem[y] = 0;
        return true;
    }

    private void asegurar() {
        if (n[y] > 0) return;
        for (int k = y - 1; k >= 0; k--) if (n[k] > 0) { y = k; return; }
        for (int k = y + 1; k < n.length; k++) if (n[k] > 0) { y = k; return; }
    }
}
