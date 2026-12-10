package com.tamix.home;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.tamix.home.logica.ContratoSeguir;
import com.tamix.home.logica.Foco;
import com.tamix.home.logica.OrdenApps;
import com.tamix.home.logica.Textos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Pantalla de inicio. Reproduce el boceto aprobado tamix-home-2.html. */
public final class Inicio extends Activity {
    static final int BOTONES = 0, TAMIX = 1, APPS = 2, SEGUIR = 3;
    private static final float[] PAGINA = {0, 0, -24, -450};
    private static final int MAX_FILA = 9;
    /** Cuánto bajan el título y el detalle en «Para seguir viendo» para quedarse dentro de la pantalla. */
    private static final int TEXTO_EN_SEGUIR = 264;
    private static final int PASO_APP = 290, PASO_SEGUIR = 238, DESLIZAR_MS = 380;
    private static final long LARGO_MS = 550;

    /** nombre, detalle, enlace de Tamix, icono, fondo de día, fondo de noche (campos de color de Fondos). */
    private static final Object[][] SECCIONES = {
            {"Películas", "Estrenos, sagas y tu lista", "movies", R.drawable.ic_cine, "ascua", "brasa"},
            {"Series", "Sigue por donde lo dejaste", "series", R.drawable.ic_series, "niebla", "humo"},
            {"Televisión", "Tus canales en directo", "tv", R.drawable.ic_tele, "alba", "eclipse"},
            {"Deportes", "Partidos de hoy y resultados", "sports", R.drawable.ic_deporte, "grafito", "tinta"},
    };
    /** Rejilla vertical de la página (px del lienzo, múltiplos de 8): todo alineado al margen de 96. */
    private static final float Y_TITULO = 296, Y_DETALLE = 388, Y_MUELLE = 480, MUELLE_H = 280,
            Y_ROTULO_APPS = 800, Y_APPS = 856, Y_ROTULO_SEGUIR = 1060, Y_SEGUIR = 1116;
    /** El muelle de cristal sobresale 24 del margen para que las tarjetas queden en 96. */
    private static final float X_MUELLE = U.MARGEN_X - 24, MUELLE_W = 1920 - 2 * X_MUELLE;
    private static final String[] NOMBRES_BOTON = {"Buscar", "Wifi", "Cambiar fondo", "Ajustes"};

    final Handler mano = new Handler(Looper.getMainLooper());
    final ExecutorService taller = Executors.newSingleThreadExecutor();
    Prefs prefs;
    Apps apps;
    Fondo fondo;

    private final Foco foco = new Foco(TAMIX, 4, 4, 1, 0);
    private final Deque<Capa> capas = new ArrayDeque<>();
    private final List<Boton> botones = new ArrayList<>();
    private final List<Tarjeta> secciones = new ArrayList<>();
    private List<String> fila = new ArrayList<>();
    private final List<Tarjeta> tarjetasApp = new ArrayList<>();
    private List<ContratoSeguir> seguir = new ArrayList<>();
    private final List<Tarjeta> tarjetasSeguir = new ArrayList<>();

    private FrameLayout raiz, pagina, filaApps, filaSeguir;
    private TextView saludo, hora, dia, titulo, detalle, rotuloSeguir, aviso, tiempo, credito;
    private android.widget.ImageView iconoTiempo;
    private boolean mirandoTiempo, mirandoFoto, memoriaAvisada, noche;
    private View veloNoche;
    private long tiempoIntento, fotoIntento;
    /** {día, crédito} de la foto del día guardada. */
    private String[] fotoDia;
    private Cristal muelle;
    private View cajaMuelle;
    private Pildora pildora;
    private boolean moviendo, okAbajo, okLargo, visible;
    /** Versión que se ofrece instalar, o null; de Tamix Home si «deHome», si no de Tamix IPTV (que va primero). */
    private String novedad, novedadAvisada;
    private boolean deHome, instalandoHome;
    private boolean hayTamix = true, bajando, mirando;
    private Intent confirmar;
    private long ultimaTecla;
    private int paginaY, fotoPase;
    private String seguirPuesto;

    private final Runnable descansar = () -> {
        fondo.descansar();
        apps.recortar(fila);
    };
    private final Runnable quitarAviso = () -> aviso.animate().alpha(0).setDuration(250).start();
    private final Runnable pase = this::pasarFoto;

    private final BroadcastReceiver reloj = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            ponerHora();
            ponerDiaNoche(true);
            mirarTiempo(false);
            mirarFotoDia();
            mirarNovedad(false); // cada minuto mientras se ve el inicio; el límite de 5 minutos lo pone mirarNovedad
        }
    };
    private final BroadcastReceiver cambios = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            String p = i.getData() == null ? null : i.getData().getSchemeSpecificPart();
            apps.olvidar(p);
            recargarApps();
            if (Apps.TAMIX.equals(p)) mirarNovedad(false);
        }
    };
    private final BroadcastReceiver instalador = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            resultadoInstalacion(i);
        }
    };
    private final ContentObserver buzon = new ContentObserver(mano) {
        @Override
        public void onChange(boolean propio) {
            recargarSeguir();
        }
    };

    // --- Ciclo de vida ---

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        viva = new java.lang.ref.WeakReference<>(this);
        DisplayMetrics m = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(m);
        U.medir(Math.max(m.widthPixels, m.heightPixels));
        prefs = new Prefs(this);
        apps = new Apps(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        montar();
        IntentFilter p = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
        p.addAction(Intent.ACTION_PACKAGE_REMOVED);
        p.addAction(Intent.ACTION_PACKAGE_CHANGED);
        p.addAction(Intent.ACTION_PACKAGE_REPLACED);
        p.addDataScheme("package");
        registerReceiver(cambios, p);
        registerReceiver(instalador, new IntentFilter(Novedad.ACCION));
        getContentResolver().registerContentObserver(SeguirProvider.URI, true, buzon);
        recargarSeguir();
        recargarApps();
        final boolean aMano = !getIntent().hasCategory(Intent.CATEGORY_HOME);
        taller.execute(() -> {
            Estado.apuntarSalidas(this);
            if (aMano) Estado.perdonar(this);
        });
        pintar(false);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (i.hasCategory(Intent.CATEGORY_HOME)) {
            while (!capas.isEmpty()) cerrarCapa();
            soltarMovida(true);
            foco.volver();
            pintar(visible);
        } else {
            taller.execute(() -> Estado.perdonar(this));
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        visible = true;
        mano.removeCallbacks(descansar);
        fondo.activar();
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(reloj, f);
        ponerHora();
        recargarSeguir();
        programarPase();
        mirarNovedad(false);
        ponerDiaNoche(false);
        ponerTiempo();
        mirarTiempo(false);
        mirarFotoDia();
        avisarMemoria();
        presentarse();
        if (confirmar != null) pedirConfirmacion(confirmar);
    }

    @Override
    protected void onResume() {
        super.onResume();
        EstadoProvider.decir(this, "delante");
    }

    @Override
    public void onWindowFocusChanged(boolean si) {
        super.onWindowFocusChanged(si);
        if (si) EstadoProvider.decir(this, "mostrado");
    }

    @Override
    protected void onPause() {
        EstadoProvider.decir(this, "detras");
        okAbajo = false;
        super.onPause();
    }

    @Override
    protected void onStop() {
        visible = false;
        unregisterReceiver(reloj);
        mano.removeCallbacks(pase);
        mano.postDelayed(descansar, 3000);
        super.onStop();
    }

    @Override
    public void onTrimMemory(int nivel) {
        super.onTrimMemory(nivel);
        if (!visible && nivel >= TRIM_MEMORY_UI_HIDDEN) {
            mano.removeCallbacks(descansar);
            fondo.descansar();
        }
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(cambios);
        unregisterReceiver(instalador);
        getContentResolver().unregisterContentObserver(buzon);
        mano.removeCallbacksAndMessages(null);
        taller.shutdown();
        super.onDestroy();
    }

    // --- Montaje ---

    private void montar() {
        raiz = U.caja(this);
        setContentView(raiz, new FrameLayout.LayoutParams(U.ancho(), U.alto()));
        // La foto tapa toda la pantalla: ni la ventana ni la raíz pintan debajo un negro que no se ve
        // (dos pasadas de pantalla completa menos en cada fotograma). El negro, solo sin foto (Fondo).
        getWindow().setBackgroundDrawable(null);
        fondo = new Fondo(this);
        fondo.movimiento(prefs.movimiento());
        raiz.addView(fondo, new FrameLayout.LayoutParams(U.ancho(), U.alto()));
        veloNoche = new View(this);
        veloNoche.setBackgroundColor(U.TINTA);
        veloNoche.setAlpha(0);
        raiz.addView(veloNoche, new FrameLayout.LayoutParams(U.ancho(), U.alto()));
        pagina = U.caja(this);
        raiz.addView(pagina, U.en(0, 0, 1920, 1560));
        cabecera();

        titulo = U.texto(this, U.T_TITULO, 700, 22);
        titulo.setLetterSpacing(-.02f);
        titulo.setEllipsize(android.text.TextUtils.TruncateAt.END);
        // Holgura a la izquierda para que la sombra del texto no se corte.
        titulo.setPadding(U.p(26), U.p(12), U.p(26), U.p(12));
        pagina.addView(titulo, U.en(U.MARGEN_X - 26, Y_TITULO, 1920 - 2 * U.MARGEN_X + 52, 100));
        detalle = U.texto(this, U.T_CUERPO, 400, 16);
        detalle.setPadding(U.p(26), U.p(8), U.p(26), U.p(8));
        detalle.setAlpha(.82f);
        pagina.addView(detalle, U.en(U.MARGEN_X - 26, Y_DETALLE, 1920 - 2 * U.MARGEN_X + 52, 56));

        iconoTiempo = new android.widget.ImageView(this);
        iconoTiempo.setVisibility(View.GONE);
        pagina.addView(iconoTiempo, U.en(U.MARGEN_X, 228, 34, 34));
        tiempo = U.texto(this, U.T_CUERPO, 400, 16);
        tiempo.setAlpha(.92f);
        tiempo.setVisibility(View.GONE);
        pagina.addView(tiempo, U.en(U.MARGEN_X + 48, 226, 900, 40));

        muelle();
        rotulo("Tus aplicaciones", Y_ROTULO_APPS);
        filaApps = U.caja(this);
        pagina.addView(filaApps, U.en(U.MARGEN_X, Y_APPS, 6000, 148));
        rotuloSeguir = rotulo("Para seguir viendo", Y_ROTULO_SEGUIR);
        rotuloSeguir.setVisibility(View.GONE);
        filaSeguir = U.caja(this);
        pagina.addView(filaSeguir, U.en(U.MARGEN_X, Y_SEGUIR, 6000, 318));

        aviso = U.texto(this, U.T_CUERPO, 400, 0);
        aviso.setGravity(Gravity.CENTER);
        aviso.setPadding(U.p(40), U.p(24), U.p(40), U.p(24));
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0xF215171C);
        g.setStroke(Math.max(1, U.p(1.5f)), 0x33FFFFFF);
        g.setCornerRadius(U.f(U.RADIO));
        aviso.setBackground(g);
        aviso.setAlpha(0);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin = U.p(U.MARGEN_Y);
        raiz.addView(aviso, lp);

        // Autor y licencia de la foto del día (muchas son CC BY-SA: hay que citarlo en pantalla).
        credito = U.texto(this, U.T_NOTA, 400, 8);
        credito.setAlpha(.72f);
        credito.setVisibility(View.GONE);
        FrameLayout.LayoutParams lc = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
        lc.bottomMargin = U.p(24);
        lc.rightMargin = U.p(U.MARGEN_X);
        raiz.addView(credito, raiz.indexOfChild(aviso), lc);
    }

    private void cabecera() {
        saludo = U.texto(this, U.T_CUERPO, 400, 16);
        saludo.setAlpha(.82f);
        pagina.addView(saludo, U.en(U.MARGEN_X, U.MARGEN_Y, 900, 40));
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setClipChildren(false);
        pagina.addView(l, U.en(U.MARGEN_X - 4, 96, 900, 110));
        hora = U.texto(this, U.T_RELOJ, 300, 16);
        hora.setLetterSpacing(-.029f);
        l.addView(hora);
        View raya = new View(this);
        raya.setBackgroundColor(0x4DFFFFFF);
        LinearLayout.LayoutParams r = new LinearLayout.LayoutParams(Math.max(1, U.p(2)), U.p(64));
        r.leftMargin = r.rightMargin = U.p(32);
        l.addView(raya, r);
        dia = U.texto(this, U.T_CUERPO, 400, 16);
        dia.setSingleLine(false);
        dia.setLines(2);
        dia.setLineSpacing(U.f(5), 1);
        l.addView(dia);
        int[] iconos = {R.drawable.ic_lupa, R.drawable.ic_wifi, R.drawable.ic_foto, R.drawable.ic_ajustes};
        for (int i = 0; i < 4; i++) {
            float x = DERECHA - Boton.LADO * (4 - i) - HUECO * (3 - i);
            Boton b = new Boton(this, x, U.MARGEN_Y, iconos[i]);
            b.setContentDescription(NOMBRES_BOTON[i]);
            fondo.unir(b.cristal);
            botones.add(b);
            pagina.addView(b, U.en(x, U.MARGEN_Y, Boton.LADO, Boton.LADO));
        }
        float px = DERECHA - Boton.LADO * 4 - HUECO * 4 - Pildora.W;
        pildora = new Pildora(this, px, U.MARGEN_Y);
        pildora.setVisibility(View.GONE);
        fondo.unir(pildora.cristal);
        pagina.addView(pildora, U.en(px, U.MARGEN_Y, Pildora.W, Pildora.H));
    }

    /** Botones de arriba: borde derecho en el margen y 24 entre ellos. */
    private static final float DERECHA = 1920 - U.MARGEN_X, HUECO = 24;

    private void muelle() {
        FrameLayout d = U.caja(this);
        pagina.addView(d, U.en(X_MUELLE, Y_MUELLE, MUELLE_W, MUELLE_H));
        cajaMuelle = d;
        // El único panel con sombra de la pantalla de inicio: estática, ya desenfocada.
        d.addView(Capa.sombra(this, MUELLE_W, MUELLE_H), Capa.sombraEn(0, 0, MUELLE_W, MUELLE_H));
        muelle = new Cristal(this, X_MUELLE, Y_MUELLE, U.RADIO, Cristal.FINO);
        muelle.setBackgroundColor(U.TINTA); // hasta que llega el primer fondo, que no se vea la sombra a través
        fondo.unir(muelle);
        d.addView(muelle, U.en(0, 0, MUELLE_W, MUELLE_H));
        float hueco = (MUELLE_W - 48 - 4 * Pintor.SEC_W) / 3;
        for (int i = 0; i < 4; i++) {
            Tarjeta t = new Tarjeta(this, Pintor.SEC_W, Pintor.SEC_H, U.RADIO, false, true);
            t.setContentDescription((String) SECCIONES[i][0]);
            secciones.add(t);
            d.addView(t, U.en(24 + i * (Pintor.SEC_W + hueco), 24, Pintor.SEC_W, Pintor.SEC_H));
        }
    }

    private TextView rotulo(String s, float y) {
        TextView t = U.texto(this, U.T_ROTULO, 600, 10);
        t.setText(s);
        t.setPadding(U.p(16), U.p(6), U.p(16), U.p(6));
        pagina.addView(t, U.en(U.MARGEN_X - 16, y, 900, 48));
        return t;
    }

    private void ponerHora() {
        Calendar c = Calendar.getInstance();
        saludo.setText(Textos.saludo(c.get(Calendar.HOUR_OF_DAY), prefs.nombre()));
        hora.setText(Textos.hora(c, prefs.de24()));
        dia.setText(Textos.dia(c) + "\n" + Textos.fecha(c));
    }

    // --- Datos ---

    private void recargarApps() {
        taller.execute(() -> {
            apps.recargar();
            mano.post(this::rehacerFila);
        });
    }

    private void rehacerFila() {
        String antes = foco.pos(APPS) < fila.size() ? fila.get(foco.pos(APPS)) : null;
        fila = OrdenApps.fila(apps.nombres(), prefs.usos(), prefs.orden(), prefs.ocultas(), MAX_FILA);
        fila.add(Apps.MAS);
        while (tarjetasApp.size() > fila.size()) filaApps.removeView(tarjetasApp.remove(tarjetasApp.size() - 1));
        while (tarjetasApp.size() < fila.size()) {
            Tarjeta t = new Tarjeta(this, Pintor.APP_W, Pintor.APP_H, Pintor.APP_R, true);
            t.setTranslationX(U.f(tarjetasApp.size() * PASO_APP));
            tarjetasApp.add(t);
            filaApps.addView(t, U.en(0, 0, Pintor.APP_W, Pintor.APP_H));
        }
        for (int i = 0; i < fila.size(); i++) ponerImagen(tarjetasApp.get(i), fila.get(i));
        foco.tam(APPS, fila.size());
        int k = antes == null ? -1 : fila.indexOf(antes);
        if (k >= 0 && foco.fila() == APPS) foco.poner(APPS, k);
        pintar(false);
    }

    private void ponerImagen(Tarjeta t, String paquete) {
        t.setTag(paquete);
        t.setContentDescription(paquete.equals(Apps.MAS) ? "Todas las apps" : apps.nombre(paquete));
        taller.execute(() -> {
            Bitmap b = apps.imagen(paquete);
            mano.post(() -> {
                if (paquete.equals(t.getTag())) t.imagen(b);
            });
        });
    }

    private void recargarSeguir() {
        taller.execute(() -> {
            List<ContratoSeguir> l = new ArrayList<>();
            List<Bitmap> img = new ArrayList<>(), pelis = new ArrayList<>(), series = new ArrayList<>();
            StringBuilder clave = new StringBuilder();
            List<ContratoSeguir> leidos = SeguirProvider.leer(this);
            for (ContratoSeguir s : leidos) clave.append(s.linea()).append('|');
            for (String k : SeguirProvider.PORTADAS) clave.append(SeguirProvider.portada(this, k).lastModified()).append('|');
            if (clave.toString().equals(seguirPuesto)) return;
            seguirPuesto = clave.toString();
            for (ContratoSeguir s : leidos) {
                Bitmap c = Pintor.fichero(SeguirProvider.caratula(this, s.id).getPath(), 228, 341);
                if (c == null) continue;
                l.add(s);
                img.add(Pintor.seguir(c, s.progreso));
                if (s.tipo.equals("movies") && pelis.size() < 2) pelis.add(c);
                if (s.tipo.equals("series") && series.size() < 2) series.add(c);
            }
            portadas(pelis, "movies");
            portadas(series, "series");
            mano.post(() -> ponerSeguir(l, img));
            List<Bitmap> sec = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                Object[] s = SECCIONES[i];
                List<Bitmap> reales = i == 0 ? pelis : i == 1 ? series : new ArrayList<>();
                // Solo portadas reales de Tamix; sin ellas, la tarjeta va limpia.
                Bitmap c1 = reales.size() == 2 ? reales.get(0) : null, c2 = reales.size() == 2 ? reales.get(1) : null;
                sec.add(Pintor.seccion(this, (String) s[0], (Integer) s[3], c1, c2));
            }
            mano.post(() -> {
                for (int i = 0; i < 4; i++) secciones.get(i).imagen(sec.get(i));
            });
        });
    }

    /** Las dos portadas que Tamix elige mandan sobre las de «Para seguir viendo». */
    private void portadas(List<Bitmap> en, String seccion) {
        Bitmap a = Pintor.fichero(SeguirProvider.portada(this, seccion + 0).getPath(), 208, 312);
        Bitmap b = Pintor.fichero(SeguirProvider.portada(this, seccion + 1).getPath(), 208, 312);
        if (a == null || b == null) return;
        en.clear();
        en.add(a);
        en.add(b);
    }

    private void ponerSeguir(List<ContratoSeguir> l, List<Bitmap> img) {
        seguir = l;
        while (tarjetasSeguir.size() > l.size()) filaSeguir.removeView(tarjetasSeguir.remove(tarjetasSeguir.size() - 1));
        while (tarjetasSeguir.size() < l.size()) {
            Tarjeta t = new Tarjeta(this, Pintor.CART_W, Pintor.CART_H, Pintor.CART_R, true);
            filaSeguir.addView(t, U.en(tarjetasSeguir.size() * PASO_SEGUIR, 0, Pintor.CART_W, Pintor.CART_H));
            tarjetasSeguir.add(t);
        }
        for (int i = 0; i < l.size(); i++) {
            tarjetasSeguir.get(i).imagen(img.get(i));
            tarjetasSeguir.get(i).setContentDescription(l.get(i).titulo);
        }
        rotuloSeguir.setVisibility(l.isEmpty() ? View.GONE : View.VISIBLE);
        foco.tam(SEGUIR, l.size());
        pintar(visible);
    }

    // --- Pintar el foco ---

    private void pintar(boolean animado) {
        int y = foco.fila(), x = foco.pos();
        int extra = novedad != null ? 1 : 0;
        pildora.enfocar(y == BOTONES && extra == 1 && x == 0);
        for (int i = 0; i < botones.size(); i++) botones.get(i).enfocar(y == BOTONES && i == x - extra);
        for (int i = 0; i < secciones.size(); i++) secciones.get(i).enfocar(y == TAMIX && i == x);
        for (int i = 0; i < tarjetasApp.size(); i++) tarjetasApp.get(i).enfocar(y == APPS && i == x);
        for (int i = 0; i < tarjetasSeguir.size(); i++) tarjetasSeguir.get(i).enfocar(y == SEGUIR && i == x);

        String n = "", d = "", f = null;
        ContratoSeguir s = null;
        if (y == BOTONES && x < extra) {
            n = nombreNovedad() + " " + novedad;
            d = bajando ? "Descargando la actualización…" : confirmar != null ? "Confirma la instalación en pantalla" : deHome || hayTamix ? "Hay una versión nueva. Pulsa OK para instalarla"
                    : "Pulsa OK para descargarla e instalarla";
            f = Fondos.deApp(Apps.TAMIX, noche);
        } else if (y == BOTONES) {
            n = NOMBRES_BOTON[x - extra];
        } else if (y == TAMIX) {
            n = (String) SECCIONES[x][0];
            d = (String) SECCIONES[x][1];
            f = (String) SECCIONES[x][prefs.diaNoche() && !noche ? 4 : 5];
        } else if (y == APPS && x < fila.size()) {
            String p = fila.get(x);
            boolean mas = p.equals(Apps.MAS);
            n = mas ? "Todas las apps" : apps.nombre(p);
            d = moviendo ? "Muévela con las flechas y pulsa OK para dejarla aquí"
                    : mas ? "Ver todo lo instalado" : apps.hay(p) ? "Abrir aplicación" : "Descargarla de la tienda de Amazon";
            f = mas ? Fondos.deMasApps(noche) : Fondos.deApp(p, noche);
        } else if (y == SEGUIR && x < seguir.size()) {
            s = seguir.get(x);
            n = s.titulo;
            d = s.subtitulo.isEmpty() ? "Continuar donde lo dejaste" : s.subtitulo;
        }
        titulo.setText(n);
        detalle.setText(d);
        pedirFondo(f, s);
        desplazar(animado);
    }

    private void pedirFondo(String porFoco, ContratoSeguir s) {
        String puesto = prefs.pase() > 0 ? Fondos.TODOS[fotoPase % Fondos.TODOS.length][0] : prefs.fondo();
        final String[] delDia = FotoDia.VALOR.equals(puesto) ? fotoDia : null;
        // Mientras llega la primera foto del día, la de lo enfocado.
        final String fijo = FotoDia.VALOR.equals(puesto) ? "" : puesto;
        credito.setText(delDia == null ? "" : delDia[1]);
        credito.setVisibility(delDia == null ? View.GONE : View.VISIBLE);
        if (delDia != null) {
            final String ruta = FotoDia.foto(this).getPath();
            fondo.pedir("dia/" + delDia[0], () -> Pintor.fondoFichero(ruta));
        } else if (!fijo.isEmpty()) {
            fondo.pedir(fijo, () -> Pintor.fondo(this, fijo));
        } else if (s != null) {
            String ruta = SeguirProvider.caratula(this, s.id).getPath();
            fondo.pedir("seguir/" + s.id + "/" + s.actualizado, () -> {
                Bitmap b = Pintor.fichero(ruta, 160, 240);
                return b == null ? null : Pintor.fondoDe(b);
            });
        } else if (porFoco != null) {
            fondo.pedir(porFoco, () -> Pintor.fondo(this, porFoco));
        } else if (fondo.vacio()) {
            final String base = Fondos.base(noche || !prefs.diaNoche());
            fondo.pedir(base, () -> Pintor.fondo(this, base));
        }
    }

    private void desplazar(boolean animado) {
        int y = foco.fila();
        int ms = animado ? DESLIZAR_MS : 0;
        float dy = U.f(PAGINA[y]);
        if (paginaY != (int) PAGINA[y]) {
            paginaY = (int) PAGINA[y];
            if (animado) pagina.animate().translationY(dy).setDuration(ms).setInterpolator(U.DESLIZA).start();
            else pagina.setTranslationY(dy);
            muelle.desplazar(dy, ms);
            recolocarTexto(y == SEGUIR, ms);
            for (Boton b : botones) b.cristal.desplazar(dy, ms);
            pildora.cristal.desplazar(dy, ms);
        }
        correr(filaApps, foco.pos(APPS), fila.size(), 6, 4, PASO_APP, ms);
        correr(filaSeguir, foco.pos(SEGUIR), seguir.size(), 7, 5, PASO_SEGUIR, ms);
    }

    /** Al bajar del todo, el título y el tiempo que queda ocupan el hueco de las cuatro secciones. */
    private void recolocarTexto(boolean abajo, int ms) {
        float baja = abajo ? U.f(TEXTO_EN_SEGUIR) : 0;
        for (View v : new View[] {titulo, detalle}) {
            if (ms == 0) v.setTranslationY(baja);
            else v.animate().translationY(baja).setDuration(ms).setInterpolator(U.DESLIZA).start();
        }
        float alfa = abajo ? 0 : 1;
        if (ms == 0) cajaMuelle.setAlpha(alfa);
        else cajaMuelle.animate().alpha(alfa).setDuration(ms).setInterpolator(U.DESLIZA).start();
    }

    private static void correr(View v, int pos, int n, int caben, int desde, int paso, int ms) {
        float x = -U.f(Math.max(0, Math.min(n - caben, pos - desde)) * paso);
        // Casi ninguna pulsación mueve la fila: no se arranca una animación para nada.
        Object antes = v.getTag();
        if (antes instanceof Float && (Float) antes == x) return;
        v.setTag(x);
        if (ms == 0) v.setTranslationX(x);
        else v.animate().translationX(x).setDuration(260).setInterpolator(U.DESLIZA).start();
    }

    private void programarPase() {
        mano.removeCallbacks(pase);
        if (visible && prefs.pase() > 0) mano.postDelayed(pase, prefs.pase() * 60_000L);
    }

    private void pasarFoto() {
        fotoPase++;
        pintar(true);
        programarPase();
    }

    // --- Mando ---

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        boolean abajo = e.getAction() == KeyEvent.ACTION_DOWN;
        Foco.Dir d = k == KeyEvent.KEYCODE_DPAD_LEFT ? Foco.Dir.IZQ : k == KeyEvent.KEYCODE_DPAD_RIGHT ? Foco.Dir.DER
                : k == KeyEvent.KEYCODE_DPAD_UP ? Foco.Dir.ARR : k == KeyEvent.KEYCODE_DPAD_DOWN ? Foco.Dir.ABA : null;
        Capa capa = capas.peek();
        boolean escribiendo = capa instanceof Panel.Escribir;
        if (d != null && !(escribiendo && d != Foco.Dir.ABA)) {
            if (abajo) flecha(d, e);
            return true;
        }
        switch (k) {
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (escribiendo && k != KeyEvent.KEYCODE_DPAD_CENTER) break;
                ok(e, abajo);
                return true;
            case KeyEvent.KEYCODE_MENU:
                if (!abajo && !e.isCanceled()) pulsar(true);
                return true;
            case KeyEvent.KEYCODE_BACK:
            case KeyEvent.KEYCODE_ESCAPE:
                if (!abajo && !e.isCanceled()) atras();
                return true;
            default:
        }
        return super.dispatchKeyEvent(e);
    }

    /** Con la flecha mantenida el paso es fluido pero se ve por dónde va. */
    private void flecha(Foco.Dir d, KeyEvent e) {
        boolean vertical = d == Foco.Dir.ARR || d == Foco.Dir.ABA;
        if (e.getRepeatCount() > 0 && e.getEventTime() - ultimaTecla < (vertical ? 190 : 85)) return;
        ultimaTecla = e.getEventTime();
        Capa c = capas.peek();
        if (c != null) {
            c.mover(d);
        } else if (moviendo) {
            if (!vertical) moverApp(d == Foco.Dir.IZQ ? -1 : 1);
        } else if (foco.mover(d)) {
            pintar(true);
        }
    }

    private void ok(KeyEvent e, boolean abajo) {
        if (abajo) {
            if (e.getRepeatCount() == 0) {
                okAbajo = true;
                okLargo = false;
            } else if (okAbajo && !okLargo && e.getEventTime() - e.getDownTime() >= LARGO_MS) {
                okLargo = true;
                pulsar(true);
            }
        } else if (okAbajo) {
            okAbajo = false;
            if (!okLargo && !e.isCanceled()) pulsar(false);
        }
    }

    private void atras() {
        Capa c = capas.peek();
        if (c != null) {
            if (!c.atras()) cerrarCapa();
        } else if (moviendo) {
            soltarMovida(true);
        } else if (foco.volver()) {
            pintar(true);
        }
    }

    private void pulsar(boolean largo) {
        Capa c = capas.peek();
        if (c != null) {
            c.pulsar(largo);
            return;
        }
        if (moviendo) {
            soltarMovida(true);
            return;
        }
        int x = foco.pos();
        switch (foco.fila()) {
            case BOTONES:
                if (largo) return;
                x -= novedad != null ? 1 : 0;
                if (x < 0) ofrecerNovedad();
                else if (x == 0) buscar();
                else if (x == 1) abrio(apps.wifi(), "No se han podido abrir los ajustes de wifi");
                else if (x == 2) Ajustes.fondos(this);
                else Ajustes.abrir(this);
                return;
            case TAMIX:
                if (!largo && !apps.tamix((String) SECCIONES[x][2], null)) sinTamix();
                return;
            case APPS:
                if (x >= fila.size()) return;
                String p = fila.get(x);
                if (p.equals(Apps.MAS)) cajon("Todas las apps", OrdenApps.cajon(apps.nombres()));
                else if (largo) opcionesApp(p, true);
                else abrirApp(p);
                return;
            default:
                if (largo || x >= seguir.size()) return;
                ContratoSeguir s = seguir.get(x);
                if (!apps.tamix(s.tipo, SeguirProvider.abreElementos(this) ? s.id : null)) sinTamix();
        }
    }

    // --- Apps ---

    void abrirApp(String p) {
        // En Fire OS 8 la tienda se explora dentro del inicio de Amazon: sin pausar el botón Inicio, Tamix Home
        // lo taparía al instante y la tarjeta no haría nada. La pausa se quita al salir o al pulsar Inicio.
        if (Apps.TIENDA.equals(p)) EstadoProvider.pedir(this, "pausar");
        if (apps.abrir(p)) prefs.usada(p);
        else aviso("No se ha podido abrir " + apps.nombre(p));
    }

    private void abrio(boolean bien, String siNo) {
        if (!bien) aviso(siNo);
    }

    private void cajon(String titulo, List<String> paquetes) {
        List<Cajon.Pieza> l = new ArrayList<>();
        java.util.Set<String> ocultas = prefs.ocultas();
        for (String p : paquetes) {
            l.add(new Cajon.Pieza(apps.nombre(p), ocultas.contains(p) ? "Abrir aplicación · oculta en la fila" : "Abrir aplicación",
                    () -> apps.imagen(p), () -> abrirApp(p), () -> opcionesApp(p, false)));
        }
        abrirCapa(new Cajon(this, titulo, l));
    }

    private void opcionesApp(String p, boolean enFila) {
        List<Panel.Opcion> l = new ArrayList<>();
        l.add(new Panel.Opcion("Abrir", null, () -> {
            cerrarCapa();
            abrirApp(p);
        }));
        if (enFila) {
            l.add(new Panel.Opcion("Mover", null, () -> {
                cerrarCapa();
                moviendo = true;
                pintar(true);
            }));
        }
        boolean oculta = prefs.ocultas().contains(p);
        l.add(new Panel.Opcion(oculta ? "Volver a ver en la fila" : "Ocultar de la fila", null, () -> {
            cerrarCapa();
            prefs.ocultar(p, !oculta);
            rehacerFila();
            aviso(oculta ? apps.nombre(p) + " vuelve a la fila" : apps.nombre(p) + " sigue en «Más apps»");
        }));
        if (apps.hay(p)) {
            l.add(new Panel.Opcion("Información de la app", null, () -> {
                cerrarCapa();
                abrio(apps.informacion(p), "No se ha podido abrir la información");
            }));
        }
        abrirCapa(new Panel(this, apps.nombre(p), null, l));
    }

    private void moverApp(int paso) {
        int de = foco.pos(APPS), a = de + paso;
        if (a < 0 || a >= fila.size() - 1) return; // «Más apps» se queda la última
        fila = OrdenApps.mover(fila, de, a);
        tarjetasApp.add(a, tarjetasApp.remove(de));
        for (int i = 0; i < tarjetasApp.size(); i++) {
            tarjetasApp.get(i).animate().translationX(U.f(i * PASO_APP)).setDuration(180).setInterpolator(U.DESLIZA).start();
        }
        foco.poner(APPS, a);
        pintar(true);
    }

    private void soltarMovida(boolean guardar) {
        if (!moviendo) return;
        moviendo = false;
        if (guardar) prefs.orden(new ArrayList<>(fila.subList(0, fila.size() - 1)));
        pintar(true);
    }

    private void buscar() {
        abrirCapa(new Panel.Escribir(this, "Buscar una aplicación", "", t -> {
            if (t.isEmpty()) return;
            List<String> l = new ArrayList<>();
            String q = plano(t);
            for (String p : OrdenApps.cajon(apps.nombres())) if (plano(apps.nombre(p)).contains(q)) l.add(p);
            mano.post(() -> {
                if (l.isEmpty()) aviso("No hay ninguna app con «" + t + "»");
                else cajon("Resultados de «" + t + "»", l);
            });
        }));
    }

    private static String plano(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(java.util.Locale.ROOT);
    }

    // --- Versión nueva de Tamix IPTV o de Tamix Home ---

    private String nombreNovedad() {
        return deHome ? "Tamix Home" : "Tamix IPTV";
    }

    /** Cada cuánto se pregunta a GitHub: son dos peticiones sin cuerpo (unos 600 bytes), así que 5 minutos no pesan. */
    private static final long MIRAR_CADA_MS = 5 * 60_000L;

    /** Mira en GitHub como mucho cada cinco minutos; entre medias compara con lo último que vio. */
    private void mirarNovedad(boolean ahoraMismo) {
        if (mirando) return;
        mirando = true;
        final long ahora = System.currentTimeMillis();
        final boolean toca = ahoraMismo || Math.abs(ahora - prefs.novedadMirada()) > MIRAR_CADA_MS;
        new Thread(() -> {
            String vista = prefs.novedadVista(), vistaHome = prefs.homeVista();
            if (toca) {
                String h = Novedad.publicada(true);
                if (h != null) prefs.homeVista(vistaHome = h);
                String p = Novedad.publicada(false);
                if (p != null) prefs.novedadVista(vista = p, ahora);
            }
            final String puesta = Novedad.instalada(this), propia = Novedad.instalada(this, true);
            final String iptv = com.tamix.home.logica.Version.ofrecer(vista, prefs.novedadSaltada(), puesta);
            // Sin saber la propia versión no se ofrece nada: «ofrecer» lo tomaría por «no instalada».
            final String home = iptv != null || propia == null ? null
                    : com.tamix.home.logica.Version.ofrecer(vistaHome, prefs.homeSaltada(), propia);
            mano.post(() -> {
                mirando = false;
                if (bajando) return; // no cambiar de app a mitad de una descarga
                ponerNovedad(iptv != null ? iptv : home, puesta != null, home != null);
            });
        }, "novedad").start();
    }

    private void ponerNovedad(String v, boolean instalada, boolean home) {
        hayTamix = instalada;
        boolean igual = (v == null ? novedad == null : v.equals(novedad)) && home == deHome;
        deHome = home;
        int antes = novedad != null ? 1 : 0, ahora = v != null ? 1 : 0;
        novedad = v;
        if (v != null) pildora.texto((home || instalada ? "Actualizar " : "Instalar ") + nombreNovedad());
        pildora.setVisibility(v != null ? View.VISIBLE : View.GONE);
        if (antes != ahora) {
            boolean arriba = foco.fila() == BOTONES, enAviso = arriba && antes == 1 && foco.pos(BOTONES) == 0;
            int x = foco.pos(BOTONES) - antes + ahora;
            foco.tam(BOTONES, 4 + ahora);
            if (enAviso) foco.volver(); // el aviso se va: de vuelta a Películas
            else if (arriba) foco.poner(BOTONES, Math.max(0, x));
        }
        String clave = nombreNovedad() + " " + v;
        if (v != null && !clave.equals(novedadAvisada) && visible && capas.isEmpty()) {
            novedadAvisada = clave;
            aviso(home || instalada ? "Hay una versión nueva de " + nombreNovedad() + " (" + v + "). Sube y pulsa «Actualizar»"
                    : "Tamix IPTV no está instalada. Sube y pulsa «Instalar»");
        }
        if (!igual || antes != ahora) pintar(visible);
    }

    private void ofrecerNovedad() {
        final String v = novedad;
        if (v == null) return;
        if (bajando) {
            aviso("Ya se está descargando");
            return;
        }
        final boolean home = deHome;
        String puesta = Novedad.instalada(this, home);
        List<Panel.Opcion> l = new ArrayList<>();
        l.add(new Panel.Opcion("Descargar e instalar", null, () -> {
            cerrarCapa();
            bajarNovedad(v, home);
        }));
        l.add(new Panel.Opcion("Ahora no", null, this::cerrarCapa));
        // Sin Tamix IPTV no hay «no avisarme»: el botón de instalarla se queda hasta que esté.
        if (puesta != null) l.add(new Panel.Opcion("No avisarme de esta versión", null, () -> {
            if (home) prefs.homeSaltada(v);
            else prefs.novedadSaltada(v);
            cerrarCapa();
            ponerNovedad(null, hayTamix, false);
        }));
        abrirCapa(new Panel(this, nombreNovedad() + " " + v, (home
                ? "Tienes la " + puesta + ". Se descarga de GitHub (unos 10 MB) y se instala encima: no se pierden los ajustes. "
                + "Al terminar, Tamix Home se cierra un momento y vuelve; si no, pulsa Inicio."
                : puesta == null
                ? "Tamix IPTV no está instalada. Se descarga la última versión de GitHub (unos 20 MB) y se instala."
                : "Tienes la " + puesta + ". Se descarga de GitHub (unos 20 MB) y se instala encima: "
                + "no se pierden las listas ni los ajustes.")
                + "\n\nAl terminar la descarga, el Fire TV pide confirmar la instalación.", l));
    }

    /** Una tarjeta de Tamix sin Tamix IPTV instalada: se ofrece instalar la última publicada. */
    private void sinTamix() {
        if (Novedad.instalada(this) != null) {
            aviso("No se ha podido abrir Tamix IPTV");
        } else if (novedad != null) {
            ofrecerNovedad();
        } else {
            aviso("Tamix IPTV no está instalada. Buscando la última versión…");
            mirarNovedad(true);
        }
    }

    private void bajarNovedad(String v, boolean home) {
        bajando = true;
        instalandoHome = home;
        final String que = (home ? "Tamix Home " : "Tamix IPTV ") + v;
        avisoFijo("Descargando " + que + "…");
        final Context app = getApplicationContext();
        new Thread(() -> {
            String pega = Novedad.instalar(app, home, pc -> mano.post(() -> {
                if (bajando && pc >= 0) avisoFijo("Descargando " + que + "… " + pc + " %");
            }));
            mano.post(() -> {
                // Entregada al instalador ya no se «descarga»: si el usuario cierra la confirmación, puede repetir.
                bajando = false;
                if (pega != null) aviso(pega);
                else aviso("Confirma la instalación en pantalla");
                pintar(false);
            });
        }, "descarga").start();
    }

    private void resultadoInstalacion(Intent i) {
        int estado = i.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS,
                android.content.pm.PackageInstaller.STATUS_FAILURE);
        if (estado == android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent c = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (c != null) pedirConfirmacion(c);
            return;
        }
        confirmar = null;
        if (estado == android.content.pm.PackageInstaller.STATUS_SUCCESS) {
            aviso((instalandoHome ? "Tamix Home" : "Tamix IPTV") + " está al día");
        } else if (estado == android.content.pm.PackageInstaller.STATUS_FAILURE_ABORTED) {
            aviso("Instalación cancelada");
        } else {
            aviso(instalandoHome ? "No se ha podido instalar Tamix Home" : "No se ha podido instalar. Prueba desde Tamix IPTV › Ajustes");
        }
        mirarNovedad(false);
    }

    /** La pantalla de confirmar solo se puede abrir estando delante; si no, al volver. */
    private void pedirConfirmacion(Intent c) {
        if (!visible) {
            confirmar = c;
            return;
        }
        confirmar = null;
        mano.removeCallbacks(quitarAviso);
        mano.post(quitarAviso);
        try {
            startActivity(c.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException sinInstalador) {
            aviso("El Fire TV no ha abierto el instalador");
        }
    }

    // --- Tiempo, foto del día y memoria ---

    private static java.lang.ref.WeakReference<Inicio> viva = new java.lang.ref.WeakReference<>(null);

    /** La copia de ajustes se ha restaurado por ADB: que se vea sin reiniciar. */
    static void recargarAjustes() {
        final Inicio i = viva.get();
        if (i == null) return;
        i.mano.post(() -> {
            i.aplicar();
            i.rehacerFila();
        });
    }

    private void ponerTiempo() {
        long[] d = prefs.tiempo() ? com.tamix.home.logica.Clima.leer(prefs.clima()) : null;
        boolean hay = d != null && Math.abs(System.currentTimeMillis() - d[5]) < 3 * 3600_000L;
        iconoTiempo.setVisibility(hay ? View.VISIBLE : View.GONE);
        tiempo.setVisibility(hay ? View.VISIBLE : View.GONE);
        if (!hay) return;
        tiempo.setText(com.tamix.home.logica.Clima.linea((int) d[0], (int) d[3], prefs.ciudad(), (int) d[1], (int) d[2]));
        int r;
        switch (com.tamix.home.logica.Clima.dibujo((int) d[3], d[4] == 1)) {
            case SOL: r = R.drawable.ic_t_sol; break;
            case LUNA: r = R.drawable.ic_t_luna; break;
            case SOL_NUBE: r = R.drawable.ic_t_solnube; break;
            case NIEBLA: r = R.drawable.ic_t_niebla; break;
            case LLUVIA: r = R.drawable.ic_t_lluvia; break;
            case NIEVE: r = R.drawable.ic_t_nieve; break;
            case TORMENTA: r = R.drawable.ic_t_tormenta; break;
            default: r = R.drawable.ic_t_nube;
        }
        iconoTiempo.setImageResource(r);
        ponerDiaNoche(true);
    }

    /** De noche si el sol ya se ha puesto en la ciudad del tiempo; sin ese dato, por la hora (de 20 a 7). */
    private boolean esNoche() {
        if (!prefs.diaNoche()) return true; // sin el ajuste, todo como siempre: los fondos nocturnos de cada cosa
        long[] d = prefs.tiempo() ? com.tamix.home.logica.Clima.leer(prefs.clima()) : null;
        if (d != null && Math.abs(System.currentTimeMillis() - d[5]) < 3600_000L) return d[4] == 0;
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return h < 7 || h >= 20;
    }

    private void ponerDiaNoche(boolean animado) {
        boolean n = esNoche();
        float velo = n && prefs.diaNoche() ? .2f : 0;
        if (animado) veloNoche.animate().alpha(velo).setDuration(1200).start();
        else veloNoche.setAlpha(velo);
        if (n == noche) return;
        noche = n;
        if (titulo != null && titulo.getText().length() > 0) pintar(animado && visible);
    }

    /** Una petición cada media hora como mucho, y solo con la pantalla delante. */
    private void mirarTiempo(boolean ahoraMismo) {
        if (!prefs.tiempo() || mirandoTiempo || !visible) return;
        long[] d = com.tamix.home.logica.Clima.leer(prefs.clima());
        long ahora = System.currentTimeMillis();
        if (!ahoraMismo && d != null && Math.abs(ahora - d[5]) < Tiempo.CADA_MS) return;
        if (!ahoraMismo && Math.abs(ahora - tiempoIntento) < 5 * 60_000L) return;
        tiempoIntento = ahora;
        mirandoTiempo = true;
        final double lat = prefs.lat(), lon = prefs.lon();
        new Thread(() -> {
            String s = Tiempo.pedir(lat, lon);
            if (s != null && lat == prefs.lat() && lon == prefs.lon()) prefs.clima(s);
            mano.post(() -> {
                mirandoTiempo = false;
                ponerTiempo();
            });
        }, "tiempo").start();
    }

    void ciudad(String nombre, double lat, double lon) {
        prefs.ciudad(nombre, lat, lon);
        ponerTiempo();
        mirarTiempo(true);
    }

    /** Lee la foto del día guardada y, si no es de hoy, trae la nueva. Solo si ese es el fondo elegido. */
    private void mirarFotoDia() {
        if (!FotoDia.VALOR.equals(prefs.fondo()) || prefs.pase() > 0 || mirandoFoto) return;
        long hoy = FotoDia.hoy();
        boolean alDia = fotoDia != null && fotoDia[0].equals(Long.toString(hoy));
        if (alDia || (fotoDia != null && Math.abs(System.currentTimeMillis() - fotoIntento) < 10 * 60_000L)) return;
        fotoIntento = System.currentTimeMillis();
        mirandoFoto = true;
        final Context app = getApplicationContext();
        new Thread(() -> {
            final String[] antes = FotoDia.guardada(app);
            mano.post(() -> {
                if (fotoDia == null && antes != null) {
                    fotoDia = antes;
                    pintar(visible);
                }
            });
            FotoDia.traer(app);
            final String[] g = FotoDia.guardada(app);
            mano.post(() -> {
                mirandoFoto = false;
                boolean nueva = g != null && (fotoDia == null || !g[0].equals(fotoDia[0]));
                fotoDia = g;
                if (nueva) pintar(visible);
                else if (g == null) aviso("No se ha podido traer la foto del día");
            });
        }, "fotodia").start();
    }

    /** Primera vez: cómo te llamas (para el saludo) y de dónde quieres el tiempo. Atrás lo salta. */
    private void presentarse() {
        if (prefs.presentado() || !capas.isEmpty()) return;
        prefs.presentado(true);
        abrirCapa(new Panel.Escribir(this, "¿Cómo te llamas?", prefs.nombre(), t -> {
            prefs.nombre(t);
            mano.post(() -> {
                ponerHora();
                Ajustes.tiempo(this);
                aviso((t.isEmpty() ? "Elige" : t + ", elige") + " tu ciudad para el tiempo");
            });
        }));
    }

    String memoria() {
        android.app.ActivityManager.MemoryInfo m = new android.app.ActivityManager.MemoryInfo();
        ((android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(m);
        return (m.availMem >> 20) + " MB de " + String.format(new java.util.Locale("es", "ES"), "%.1f GB", m.totalMem / 1073741824.0);
    }

    /** Una vez por sesión: si el aparato va justo, se dice (reiniciarlo es lo que más recupera). */
    private void avisarMemoria() {
        if (memoriaAvisada) return;
        android.app.ActivityManager.MemoryInfo m = new android.app.ActivityManager.MemoryInfo();
        ((android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(m);
        if (!m.lowMemory && m.availMem >= (150L << 20)) return;
        memoriaAvisada = true;
        aviso("Queda poca memoria (" + (m.availMem >> 20) + " MB). Reiniciar el Fire TV la recupera");
    }

    // --- Capas y avisos ---

    void abrirCapa(Capa c) {
        raiz.addView(c, raiz.indexOfChild(aviso), new FrameLayout.LayoutParams(U.ancho(), U.alto()));
        capas.push(c);
        c.entrar();
    }

    void cerrarCapa() {
        if (capas.isEmpty()) return;
        capas.pop().salir();
        if (!capas.isEmpty()) capas.peek().refrescar();
    }

    void quitarVista(View v) {
        raiz.removeView(v);
    }

    /** Aviso que se queda hasta el siguiente (para ir contando una descarga). */
    private void avisoFijo(String s) {
        aviso.setText(s);
        mano.removeCallbacks(quitarAviso);
        aviso.animate().alpha(1).setDuration(200).start();
    }

    void aviso(String s) {
        aviso.setText(s);
        aviso.animate().alpha(1).setDuration(200).start();
        mano.removeCallbacks(quitarAviso);
        mano.postDelayed(quitarAviso, 2600);
    }

    /** Tras cambiar un ajuste. */
    void aplicar() {
        fondo.movimiento(prefs.movimiento());
        ponerHora();
        programarPase();
        ponerTiempo();
        ponerDiaNoche(false);
        mirarTiempo(false);
        if (!FotoDia.VALOR.equals(prefs.fondo())) fotoDia = null;
        mirarFotoDia();
        pintar(false);
    }

    void rehacer() {
        rehacerFila();
    }

    /** Deja pasar al inicio de Amazon hasta que se salga de él. */
    void verAmazon() {
        EstadoProvider.pedir(this, "pausar");
        abrio(apps.inicioAmazon(), "No se ha podido abrir el inicio de Amazon");
    }
}
