package com.tamix.home;

import android.content.Context;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.tamix.home.logica.Foco;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Hoja de cristal a la derecha con una lista de opciones. */
final class Panel extends Capa {
    static final class Opcion {
        final String texto;
        final Supplier<String> valor;
        final Runnable accion;

        Opcion(String texto, Supplier<String> valor, Runnable accion) {
            this.texto = texto;
            this.valor = valor;
            this.accion = accion;
        }
    }

    private static final float W = 720, X = 1920 - U.MARGEN_X - W, Y = U.MARGEN_Y, H = 1080 - 2 * U.MARGEN_Y, ALTO = 88, PASO = 96;
    private final List<Opcion> opciones;
    private final List<Fila> filas = new ArrayList<>();
    private final FrameLayout lista;
    private final float alturaLista;
    private int i;

    Panel(Inicio c, String titulo, String nota, List<Opcion> opciones) {
        super(c);
        this.opciones = opciones;
        addView(velo(c, 0x73000000), new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        addView(sombra(c, W, H), sombraEn(X, Y, W, H));
        addView(cristal(c, X, Y, U.RADIO, Cristal.DENSO), U.en(X, Y, W, H));
        FrameLayout hoja = U.caja(c);
        addView(hoja, U.en(X, Y, W, H));
        TextView t = U.texto(c, U.T_PANEL, 700, 10);
        t.setText(titulo);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        hoja.addView(t, U.en(48, 48, W - 96, 64));
        float y = 136;
        if (nota != null) {
            TextView n = U.texto(c, U.T_CUERPO, 400, 0);
            n.setSingleLine(false);
            n.setLineSpacing(U.f(6), 1);
            n.setTextColor(0xDDFFFFFF);
            n.setText(nota);
            hoja.addView(n, U.en(48, 128, W - 96, LayoutParams.WRAP_CONTENT));
            n.measure(View.MeasureSpec.makeMeasureSpec(U.p(W - 96), View.MeasureSpec.EXACTLY), 0);
            y = 128 + n.getMeasuredHeight() / U.f(1) + 32;
        }
        alturaLista = H - y - 24;
        FrameLayout ventana = new FrameLayout(c);
        ventana.setClipBounds(new Rect(0, 0, U.p(W), U.p(alturaLista)));
        hoja.addView(ventana, U.en(0, y, W, alturaLista));
        lista = U.caja(c);
        ventana.addView(lista, U.en(0, 0, W, Math.max(alturaLista, opciones.size() * PASO + 8)));
        for (int k = 0; k < opciones.size(); k++) {
            Fila f = new Fila(c, opciones.get(k));
            filas.add(f);
            lista.addView(f, U.en(24, 4 + k * PASO, W - 48, ALTO));
        }
        pinta();
    }

    /** Empieza con esta opción enfocada. */
    void poner(int k) {
        i = Math.max(0, Math.min(k, filas.size() - 1));
        pinta();
    }

    @Override
    void mover(Foco.Dir d) {
        int n = d == Foco.Dir.ARR ? i - 1 : d == Foco.Dir.ABA ? i + 1 : i;
        if (n < 0 || n >= filas.size() || n == i) return;
        i = n;
        pinta();
    }

    private void pinta() {
        for (int k = 0; k < filas.size(); k++) filas.get(k).enfocar(k == i);
        float total = opciones.size() * PASO + 8;
        float max = Math.max(0, total - alturaLista), quiere = (i + .5f) * PASO - alturaLista / 2;
        lista.animate().translationY(-U.f(Math.max(0, Math.min(max, quiere)))).setDuration(200).setInterpolator(U.DESLIZA).start();
    }

    @Override
    void pulsar(boolean largo) {
        if (largo || i >= opciones.size()) return;
        opciones.get(i).accion.run();
        refrescar();
    }

    @Override
    void refrescar() {
        for (Fila f : filas) f.refrescar();
    }

    private static final class Fila extends FrameLayout {
        private final Opcion o;
        private final View luz;
        private final TextView valor;

        Fila(Context c, Opcion o) {
            super(c);
            this.o = o;
            luz = new View(c);
            GradientDrawable g = new GradientDrawable();
            g.setColor(0x33FFFFFF);
            g.setCornerRadius(U.f(U.RADIO));
            luz.setBackground(g);
            luz.setAlpha(0);
            addView(luz, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
            TextView t = U.texto(c, U.T_ROTULO, 600, 0);
            t.setText(o.texto);
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            boolean con = o.valor != null;
            addView(t, U.en(26, 0, con ? 370 : 620, ALTO));
            valor = U.texto(c, U.T_CUERPO, 400, 0);
            valor.setTextColor(0xCCFFFFFF);
            valor.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
            valor.setEllipsize(android.text.TextUtils.TruncateAt.END);
            if (con) addView(valor, U.en(400, 0, 248, ALTO));
            refrescar();
        }

        void refrescar() {
            if (o.valor != null) valor.setText(o.valor.get());
        }

        void enfocar(boolean si) {
            luz.animate().alpha(si ? 1 : 0).setDuration(140).start();
            animate().scaleX(si ? 1.03f : 1).scaleY(si ? 1.03f : 1).setDuration(160).setInterpolator(U.CRECE).start();
        }
    }

    /** Hoja con un campo de texto y el teclado del aparato. */
    static final class Escribir extends Capa {
        private final EditText campo;
        private final Consumer<String> listo;

        Escribir(Inicio c, String titulo, String valor, Consumer<String> listo) {
            super(c);
            this.listo = listo;
            addView(velo(c, 0x8C000000), new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
            addView(cristal(c, 510, 150, U.RADIO, Cristal.DENSO), U.en(510, 150, 900, 280));
            TextView t = U.texto(c, U.T_PANEL, 700, 8);
            t.setText(titulo);
            addView(t, U.en(558, 190, 804, 60));
            campo = new EditText(c);
            campo.setText(valor);
            campo.setSelection(valor.length());
            campo.setTextColor(0xFFFFFFFF);
            campo.setTextSize(TypedValue.COMPLEX_UNIT_PX, U.f(38));
            campo.setSingleLine(true);
            campo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            campo.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});
            campo.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
            campo.setPadding(U.p(24), 0, U.p(24), 0);
            GradientDrawable g = new GradientDrawable();
            g.setColor(0x24FFFFFF);
            g.setStroke(Math.max(1, U.p(1.5f)), 0x40FFFFFF);
            g.setCornerRadius(U.f(U.RADIO));
            campo.setBackground(g);
            campo.setOnEditorActionListener((v, accion, e) -> {
                if (accion == EditorInfo.IME_ACTION_DONE || (e != null && e.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                    aceptar();
                    return true;
                }
                return false;
            });
            addView(campo, U.en(558, 286, 804, 96));
        }

        @Override
        void entrar() {
            super.entrar();
            campo.requestFocus();
            teclado();
        }

        private void teclado() {
            campo.post(() -> ((InputMethodManager) inicio.getSystemService(Context.INPUT_METHOD_SERVICE)).showSoftInput(campo, 0));
        }

        private void aceptar() {
            listo.accept(campo.getText().toString().trim());
            inicio.cerrarCapa();
        }

        @Override
        void salir() {
            ((InputMethodManager) inicio.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(campo.getWindowToken(), 0);
            super.salir();
        }

        @Override void mover(Foco.Dir d) {
            if (d == Foco.Dir.ABA) aceptar();
        }

        @Override void pulsar(boolean largo) {
            teclado();
        }
    }
}
