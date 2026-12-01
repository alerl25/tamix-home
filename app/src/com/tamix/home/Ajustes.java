package com.tamix.home;

import android.os.Bundle;

import com.tamix.home.logica.Ciudades;
import com.tamix.home.logica.OrdenApps;

import java.util.ArrayList;
import java.util.List;

/** Hojas de ajustes. */
final class Ajustes {
    private static final int[] PASES = {0, 1, 5, 15, 30};

    private Ajustes() {}

    static void abrir(Inicio i) {
        Prefs p = i.prefs;
        List<Panel.Opcion> l = new ArrayList<>();
        l.add(new Panel.Opcion("Fondo", () -> nombreFondo(p), () -> fondos(i)));
        l.add(new Panel.Opcion("Pase automático", () -> p.pase() == 0 ? "No" : "Cada " + p.pase() + " min", () -> {
            int k = 0;
            while (k < PASES.length - 1 && PASES[k] != p.pase()) k++;
            p.pase(PASES[(k + 1) % PASES.length]);
            i.aplicar();
        }));
        l.add(new Panel.Opcion("Día y noche", () -> p.diaNoche() ? "Cambia solo" : "Siempre igual", () -> {
            p.diaNoche(!p.diaNoche());
            i.aplicar();
            i.aviso(p.diaNoche() ? "De día, fondos luminosos; de noche, nocturnos y la pantalla más suave" : "Siempre los mismos fondos");
        }));
        l.add(new Panel.Opcion("Movimiento del fondo", () -> si(p.movimiento()), () -> {
            p.movimiento(!p.movimiento());
            i.aplicar();
        }));
        l.add(new Panel.Opcion("Nombre del saludo", () -> p.nombre().isEmpty() ? "Sin nombre" : p.nombre(), () ->
                i.abrirCapa(new Panel.Escribir(i, "¿A quién saludo?", p.nombre(), t -> {
                    p.nombre(t);
                    i.aplicar();
                }))));
        l.add(new Panel.Opcion("Formato de hora", () -> p.de24() ? "24 horas" : "12 horas", () -> {
            p.de24(!p.de24());
            i.aplicar();
        }));
        l.add(new Panel.Opcion("Tiempo", () -> p.tiempo() ? p.ciudad() : "No se enseña", () -> tiempo(i)));
        l.add(new Panel.Opcion("Aplicaciones de la fila", null, () -> aplicaciones(i)));
        l.add(new Panel.Opcion("Memoria libre", i::memoria, () ->
                i.aviso("Si queda poca, reiniciar el Fire TV es lo que más recupera")));
        l.add(new Panel.Opcion("Cerrar apps en segundo plano", () -> si(p.liberar()), () -> {
            p.liberar(!p.liberar());
            i.aviso(p.liberar() ? "Al volver aquí se cierra lo que Fire OS deja cargado: más memoria para Tamix IPTV"
                    : "Se deja como lo gestione Fire OS");
        }));
        l.add(new Panel.Opcion("Copia de los ajustes", () -> "Desde el PC", () ->
                i.aviso("Se guarda y se recupera con el PC: scripts/5-copia.sh")));
        l.add(new Panel.Opcion("Ajustes del Fire TV", null, () -> {
            if (!i.apps.ajustesFire()) i.aviso("No se han podido abrir los ajustes");
        }));
        l.add(new Panel.Opcion("Botón Inicio", () -> estadoBoton(i), () -> boton(i)));
        l.add(new Panel.Opcion("Dejar de usar Tamix Home", null, () -> dejar(i)));
        i.abrirCapa(new Panel(i, "Ajustes", null, l));
    }

    private static String si(boolean b) {
        return b ? "Sí" : "No";
    }

    private static String nombreFondo(Prefs p) {
        if (p.pase() > 0) return "Pase automático";
        if (FotoDia.VALOR.equals(p.fondo())) return "Foto del día";
        for (String[] f : Fondos.TODOS) if (f[0].equals(p.fondo())) return f[1];
        return "Según lo enfocado";
    }

    static void fondos(Inicio i) {
        List<Cajon.Pieza> l = new ArrayList<>();
        l.add(pieza(i, Prefs.SEGUN_FOCO, "Según lo enfocado", "La foto acompaña a lo que tienes delante", null));
        l.add(new Cajon.Pieza("Foto del día", "Un paisaje real distinto cada día, de Wikimedia Commons",
                () -> Pintor.miniatura(i, null, "Foto del día"), () -> {
                    i.prefs.fondo(FotoDia.VALOR);
                    i.cerrarCapa();
                    i.aplicar();
                }, null));
        for (String[] f : Fondos.TODOS) l.add(pieza(i, f[0], f[1], "Fondo fijo", f[0]));
        Cajon c = new Cajon(i, "Cambiar fondo", l);
        int puesto = 0;
        for (int k = 0; k < Fondos.TODOS.length; k++) if (Fondos.TODOS[k][0].equals(i.prefs.fondo())) puesto = k + 2;
        if (FotoDia.VALOR.equals(i.prefs.fondo())) puesto = 1;
        c.poner(puesto);
        i.abrirCapa(c);
    }

    private static Cajon.Pieza pieza(Inicio i, String valor, String nombre, String detalle, String id) {
        return new Cajon.Pieza(nombre, detalle, () -> Pintor.miniatura(i, id, id == null ? "Automático" : null), () -> {
            i.prefs.fondo(valor);
            i.cerrarCapa();
            i.aplicar();
        }, null);
    }

    static void tiempo(Inicio i) {
        Prefs p = i.prefs;
        List<Panel.Opcion> l = new ArrayList<>();
        l.add(new Panel.Opcion(p.tiempo() ? "No enseñar el tiempo" : "Enseñar el tiempo", null, () -> {
            p.tiempo(!p.tiempo());
            i.cerrarCapa();
            i.aplicar();
        }));
        l.add(new Panel.Opcion("Detectar por la conexión", null, () -> detectar(i)));
        l.add(new Panel.Opcion("Escribir otra población…", null, () ->
                i.abrirCapa(new Panel.Escribir(i, "¿De dónde quieres el tiempo?", "", t -> {
                    if (!t.isEmpty()) buscarCiudad(i, t);
                }))));
        for (int k = 0; k < Ciudades.NOMBRES.length; k++) {
            final int n = k;
            l.add(new Panel.Opcion(Ciudades.NOMBRES[k], null, () -> elegir(i, Ciudades.NOMBRES[n], Ciudades.DONDE[n][0], Ciudades.DONDE[n][1])));
        }
        Panel panel = new Panel(i, "Tiempo", "Datos de Open-Meteo.com. Solo se envían las coordenadas de la población elegida.", l);
        int puesta = Ciudades.indice(p.ciudad());
        if (puesta >= 0) panel.poner(puesta + 3);
        i.abrirCapa(panel);
    }

    private static void elegir(Inicio i, String nombre, double lat, double lon) {
        i.prefs.tiempo(true);
        i.cerrarCapa();
        i.ciudad(nombre, lat, lon);
        i.aviso("El tiempo de " + nombre);
    }

    /** Propone la población que sale de la conexión; el usuario dice si es esa. */
    private static void detectar(Inicio i) {
        i.aviso("Buscando dónde estás…");
        new Thread(() -> {
            Tiempo.Sitio s = Tiempo.detectar();
            i.mano.post(() -> {
                if (s == null) {
                    i.aviso("No se ha podido detectar. Elígela de la lista");
                    return;
                }
                List<Panel.Opcion> l = new ArrayList<>();
                l.add(new Panel.Opcion("Sí, usar " + s.nombre, null, () -> {
                    i.cerrarCapa();
                    elegir(i, s.nombre, s.lat, s.lon);
                }));
                l.add(new Panel.Opcion("No, elegirla de la lista", null, i::cerrarCapa));
                i.abrirCapa(new Panel(i, "¿Estás en " + s.nombre + "?", (s.detalle.isEmpty() ? "" : s.detalle + ". ")
                        + "Sale de tu conexión a Internet y a veces da la ciudad de la operadora, no la tuya.", l));
            });
        }, "detectar").start();
    }

    private static void buscarCiudad(Inicio i, String texto) {
        new Thread(() -> {
            List<Tiempo.Sitio> s = Tiempo.buscar(texto);
            i.mano.post(() -> {
                if (s.isEmpty()) {
                    i.aviso("No encuentro «" + texto + "»");
                    return;
                }
                List<Panel.Opcion> l = new ArrayList<>();
                for (Tiempo.Sitio x : s) {
                    l.add(new Panel.Opcion(x.nombre, () -> x.detalle, () -> {
                        i.cerrarCapa();
                        elegir(i, x.nombre, x.lat, x.lon);
                    }));
                }
                i.abrirCapa(new Panel(i, "¿Cuál es?", null, l));
            });
        }, "ciudad").start();
    }

    private static void aplicaciones(Inicio i) {
        List<Panel.Opcion> l = new ArrayList<>();
        List<String> todas = OrdenApps.cajon(i.apps.nombres());
        if (!todas.contains(OrdenApps.YOUTUBE)) todas.add(OrdenApps.YOUTUBE);
        for (String p : todas) {
            l.add(new Panel.Opcion(i.apps.nombre(p), () -> i.prefs.ocultas().contains(p) ? "Oculta" : "Se ve", () -> {
                i.prefs.ocultar(p, !i.prefs.ocultas().contains(p));
                i.rehacer();
            }));
        }
        l.add(new Panel.Opcion("Volver al orden original", null, () -> {
            i.prefs.orden(new ArrayList<>());
            i.rehacer();
            i.aviso("Orden original");
        }));
        i.abrirCapa(new Panel(i, "Aplicaciones de la fila", "Ocultar una app no la desinstala: sigue en «Más apps».", l));
    }

    private static String estadoBoton(Inicio i) {
        if (Estado.parado(i)) return "Pausado";
        if (!EstadoProvider.concedida(i)) return "Sin activar";
        Bundle b = EstadoProvider.pedir(i, "estado");
        if (b == null || !b.getBoolean("conectada")) return "Sin conectar";
        return Estado.apartado(i) ? "Apartado" : "Activo";
    }

    private static void boton(Inicio i) {
        switch (estadoBoton(i)) {
            case "Pausado":
                Estado.parar(i, false);
                i.aviso(EstadoProvider.concedida(i) ? "Inicio vuelve a abrir Tamix Home" : "Falta activar el servicio (README)");
                break;
            case "Apartado":
                Estado.perdonar(i);
                i.aviso("Inicio vuelve a abrir Tamix Home");
                break;
            case "Activo":
                i.aviso("Inicio abre Tamix Home");
                break;
            case "Sin conectar":
                i.aviso("El Fire TV no ha arrancado el servicio: reinicia el aparato");
                break;
            default:
                i.aviso("Se activa una vez desde el PC (README de Tamix Home)");
        }
    }

    private static void dejar(Inicio i) {
        List<Panel.Opcion> l = new ArrayList<>();
        l.add(new Panel.Opcion("Seguir con Tamix Home", null, i::cerrarCapa));
        l.add(new Panel.Opcion("Pausar: Inicio abre Amazon", null, () -> {
            Estado.parar(i, true);
            i.verAmazon();
        }));
        l.add(new Panel.Opcion("Dejarlo del todo", null, () -> {
            // Sin marca de pausa: al volver a activar el servicio, funciona sin más pasos.
            Estado.parar(i, false);
            i.verAmazon();
            EstadoProvider.pedir(i, "quitar");
        }));
        l.add(new Panel.Opcion("Abrir el ajuste de accesibilidad", null, () -> {
            if (!i.apps.accesibilidad()) i.aviso("No se ha podido abrir el ajuste");
        }));
        i.abrirCapa(new Panel(i, "Dejar de usar Tamix Home",
                "Pausar: el botón Inicio vuelve a Amazon; para deshacerlo, abre Tamix Home › Ajustes › Botón Inicio.\n\n"
                        + "Dejarlo del todo: además apaga el servicio «Tamix Home (botón Inicio)». Para volver hace falta el PC o Ajustes › Accesibilidad.\n\n"
                        + "Para desinstalarla: Ajustes › Aplicaciones › Administrar › Tamix Home.", l));
    }
}
