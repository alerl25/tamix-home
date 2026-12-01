package com.tamix.home;

import android.app.Application;

/** Apunta cada fallo antes de que muera el proceso (vale para la pantalla y para la guardia). */
public final class TamixHomeApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler previo = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((hilo, e) -> {
            try {
                Estado.apuntarFallo(this);
            } catch (Throwable nada) {
                // El fallo original tiene que seguir su camino.
            }
            if (previo != null) previo.uncaughtException(hilo, e);
        });
    }
}
