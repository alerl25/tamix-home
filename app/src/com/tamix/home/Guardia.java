package com.tamix.home;

import android.accessibilityservice.AccessibilityService;
import android.app.ActivityOptions;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

import com.tamix.home.logica.Centinela;
import com.tamix.home.logica.ReintentoInicio;

/**
 * Motor del botón Inicio, adaptado de Guard de dumbtv (MIT, Copyright (c) 2026 dumbtv contributors).
 * Ver THIRD_PARTY.md.
 *
 * Fire OS no deja cambiar el inicio ni entrega la tecla Inicio: se espera a que aparezca la pantalla
 * de inicio de Amazon, se tapa con una vista lisa y se abre la nuestra. Tras Inicio, Android retiene
 * cinco segundos los cambios de app; una alarma con PendingIntent la envía el sistema, que está
 * exento. La alarma solo sale al momento con min_futurity=0 (lo pone scripts/tomar-inicio.sh).
 * Android 11 exige ventana visible para abrir actividades: por eso se lanza cuando la tapa ya se ha
 * dibujado. Corre en el proceso :guardia, sin imágenes, y no puede leer el contenido de la pantalla.
 */
public final class Guardia extends AccessibilityService {
    private static final long TAPA_MAX_MS = 1500;
    private static final long LANZAR_SI_NO_DIBUJA_MS = 150;
    private static final long ARRANQUE_MS = 120_000;
    private static final int COLOR_TAPA = 0xFF05060A;

    private static Guardia viva;

    private final Handler mano = new Handler(Looper.getMainLooper());
    private final Runnable destapar = this::destapar;
    private final Runnable lanzar = () -> lanzar(this);
    private final Runnable reintentar = this::intentar;
    private final Runnable arranque = this::trasArranque;
    private final ReintentoInicio reintento = new ReintentoInicio();
    private final Centinela centinela =
            new Centinela("com.tamix.home", View.class.getName(), Inicio.class.getName());
    private View tapa;

    private final BroadcastReceiver senales = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            boolean bloqueado = Estado.bloqueado(c);
            if (Intent.ACTION_SCREEN_ON.equals(i.getAction())) {
                if (centinela.alEncender(bloqueado)) lanzarTapado();
            } else if (centinela.senalInicio(SystemClock.elapsedRealtime(), bloqueado)) {
                reintento.pedir();
                intentar();
            }
        }
    };

    // --- Órdenes que llegan de la pantalla por EstadoProvider (hilo principal de :guardia) ---

    static boolean conectada() {
        return viva != null;
    }

    static void delante(boolean si) {
        if (viva == null) return;
        viva.centinela.delante(si);
        if (si) {
            viva.cancelar();
            llegado(viva);
        }
    }

    static void mostrado() {
        if (viva != null) viva.destapar();
    }

    static void pausar() {
        if (viva == null) return;
        viva.centinela.pausar(SystemClock.elapsedRealtime());
        viva.cancelar();
        llegado(viva);
        viva.destapar();
    }

    static void quitar() {
        if (viva != null) viva.disableSelf();
    }

    // --- Servicio ---

    @Override
    protected void onServiceConnected() {
        viva = this;
        View v = new View(this);
        v.setBackgroundColor(COLOR_TAPA);
        v.setVisibility(View.GONE);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.OPAQUE);
        lp.windowAnimations = 0;
        ((WindowManager) getSystemService(WINDOW_SERVICE)).addView(v, lp);
        tapa = v;
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_ON);
        f.addAction("com.amazon.tv.launcher.HOME_PRESSED");
        f.addAction("amazon.intent.action.HOME_PRESSED");
        registerReceiver(senales, f);
        // Recién arrancado el aparato, o recién actualizada Tamix Home (que cierra su pantalla), Amazon puede
        // haber salido antes de enlazar este servicio.
        if (SystemClock.elapsedRealtime() < ARRANQUE_MS || recienActualizada()) mano.postDelayed(arranque, 1500);
    }

    private boolean recienActualizada() {
        try {
            android.content.pm.PackageInfo p = getPackageManager().getPackageInfo(getPackageName(), 0);
            return p.lastUpdateTime > p.firstInstallTime
                    && Math.abs(System.currentTimeMillis() - p.lastUpdateTime) < 60_000L;
        } catch (android.content.pm.PackageManager.NameNotFoundException imposible) {
            return false;
        }
    }

    private void trasArranque() {
        if (viva == this && !centinela.vistaAlguna() && !centinela.delante() && !Estado.bloqueado(this)) {
            lanzarTapado();
        }
    }

    @Override
    public void onDestroy() {
        mano.removeCallbacksAndMessages(null);
        try {
            unregisterReceiver(senales);
        } catch (IllegalArgumentException noEstaba) {
            // nunca llegó a conectarse
        }
        if (tapa != null) ((WindowManager) getSystemService(WINDOW_SERVICE)).removeView(tapa);
        if (viva == this) viva = null;
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        String paquete = texto(e.getPackageName()), clase = texto(e.getClassName());
        boolean bloqueado = Centinela.AMAZON.equals(paquete) && Estado.bloqueado(this);
        switch (centinela.ventana(paquete, clase, bloqueado)) {
            case TOMAR:
                reintento.pedir();
                intentar();
                break;
            case SOLTAR:
                cancelar();
                llegado(this);
                break;
            case CANCELAR:
                cancelar();
                break;
            default:
        }
    }

    private static String texto(CharSequence s) {
        return s == null ? null : s.toString();
    }

    /** Conserva el Inicio frenado: tras una ráfaga, Fire OS puede dejar a Amazon delante. */
    private void intentar() {
        mano.removeCallbacks(reintentar);
        if (viva != this || centinela.pausado() || !centinela.enAmazon() || centinela.delante()) {
            reintento.cancelar();
            return;
        }
        long ahora = SystemClock.uptimeMillis();
        if (reintento.tomar(ahora)) lanzarTapado();
        long espera = reintento.espera(ahora);
        if (espera >= 0) mano.postAtTime(reintentar, ahora + espera);
    }

    private void cancelar() {
        mano.removeCallbacks(lanzar);
        mano.removeCallbacks(reintentar);
        reintento.cancelar();
    }

    /** Pone la tapa y lanza cuando el gestor de ventanas ya la ve; si no se dibuja, lanza igual. */
    private void lanzarTapado() {
        mano.removeCallbacks(lanzar);
        if (tapa == null) {
            lanzar(this);
            return;
        }
        boolean puesta = tapa.getVisibility() == View.VISIBLE;
        tapa.setVisibility(View.VISIBLE);
        mano.removeCallbacks(destapar);
        mano.postDelayed(destapar, TAPA_MAX_MS);
        if (puesta) {
            lanzar(this);
            return;
        }
        tapa.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                tapa.getViewTreeObserver().removeOnPreDrawListener(this);
                mano.removeCallbacks(lanzar);
                lanzar(Guardia.this);
                return true;
            }
        });
        mano.postDelayed(lanzar, LANZAR_SI_NO_DIBUJA_MS);
    }

    private void destapar() {
        mano.removeCallbacks(destapar);
        if (tapa != null) tapa.setVisibility(View.GONE);
    }

    private static void lanzar(Context c) {
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).setExact(
                AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime(), abrirInicio(c));
    }

    /** Retira el lanzamiento en cola, para que no arranque al usuario de la app que ha abierto. */
    private static void llegado(Context c) {
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(abrirInicio(c));
    }

    private static PendingIntent abrirInicio(Context c) {
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .setClass(c, Inicio.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        return PendingIntent.getActivity(c, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE,
                ActivityOptions.makeCustomAnimation(c, 0, 0).toBundle());
    }

    @Override
    public void onInterrupt() {}
}
