package com.tamix.home.logica;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

/** Pruebas de la lógica pura. Sin librerías: java com.tamix.home.logica.Pruebas. */
public final class Pruebas {
    static int bien, mal;

    static void es(String que, Object esperado, Object real) {
        if (esperado == null ? real == null : esperado.equals(real)) bien++;
        else {
            mal++;
            System.out.println("MAL  " + que + ": esperado <" + esperado + "> y es <" + real + ">");
        }
    }

    public static void main(String[] a) {
        foco();
        rejilla();
        fallos();
        reintento();
        centinela();
        orden();
        contrato();
        textos();
        pixeles();
        version();
        cerrables();
        extras();
        System.out.println(bien + " comprobaciones bien, " + mal + " mal");
        if (mal > 0) System.exit(1);
    }

    static void extras() {
        es("despejado de día", Clima.Dibujo.SOL, Clima.dibujo(0, true));
        es("despejado de noche", Clima.Dibujo.LUNA, Clima.dibujo(1, false));
        es("chubascos son lluvia", Clima.Dibujo.LLUVIA, Clima.dibujo(81, true));
        es("código raro, nube", Clima.Dibujo.NUBE, Clima.dibujo(1234, true));
        es("línea del tiempo", "13° Despejado · Málaga · 8° / 17°", Clima.linea(13, 0, "Málaga", 8, 17));
        es("línea sin estado conocido", "13° · Málaga · 8° / 17°", Clima.linea(13, 1234, "Málaga", 8, 17));
        es("dato guardado se lee", 17L, Clima.leer("13;8;17;0;1;1764490000000")[2]);
        es("dato a medias no vale", null, Clima.leer("13;8;17"));
        es("temperatura imposible no vale", null, Clima.leer("900;8;17;0;1;1"));
        es("tantas coordenadas como ciudades", Ciudades.NOMBRES.length, Ciudades.DONDE.length);
        es("Málaga está", true, Ciudades.indice("Málaga") >= 0);
        boolean dentro = true;
        for (double[] d : Ciudades.DONDE) dentro &= d[0] > 27 && d[0] < 44 && d[1] > -19 && d[1] < 5;
        es("todas las ciudades caen en España", true, dentro);

        es("paisaje CC BY-SA vale", true, FotoLibre.vale("image/jpeg", 6000, 3000, "CC BY-SA 4.0"));
        es("dominio público vale", true, FotoLibre.vale("image/jpeg", 2502, 1500, "Public domain"));
        es("con país vale", true, FotoLibre.vale("image/jpeg", 5426, 3615, "CC BY-SA 3.0 de"));
        es("retrato no", false, FotoLibre.vale("image/jpeg", 2502, 4146, "Public domain"));
        es("pequeña no", false, FotoLibre.vale("image/jpeg", 1600, 900, "CC0"));
        es("tira panorámica no", false, FotoLibre.vale("image/jpeg", 13297, 3000, "CC BY-SA 4.0"));
        es("PNG no", false, FotoLibre.vale("image/png", 4000, 2000, "CC0"));
        es("licencia cerrada no", false, FotoLibre.vale("image/jpeg", 4000, 2000, "Fair use"));
        es("no comercial no", false, FotoLibre.vale("image/jpeg", 4000, 2000, "CC BY-NC 4.0"));
        es("crédito limpio", "Foto: Diego Delso · CC BY-SA 4.0 · Wikimedia Commons",
                FotoLibre.credito("<a href=\"x\">Diego Delso</a>", "CC BY-SA 4.0"));
        es("crédito sin autor", "CC0 · Wikimedia Commons", FotoLibre.credito("", "CC0"));
        es("mismo día, misma letra", FotoLibre.prefijo(20787), FotoLibre.prefijo(20787));
        es("el salto cabe", true, FotoLibre.salto(20787, 7) >= 0 && FotoLibre.salto(20787, 7) < 7);
        es("sin fotos, salto cero", 0, FotoLibre.salto(20787, 0));
    }

    static void cerrables() {
        es("Prime Video, de sistema, sí", true, OrdenApps.cerrableEnSegundoPlano("com.amazon.firebat", true));
        es("una app de usuario sí", true, OrdenApps.cerrableEnSegundoPlano("com.esaba.downloader", false));
        es("Tamix IPTV nunca", false, OrdenApps.cerrableEnSegundoPlano("com.tamix.iptv", false));
        es("el inicio de Amazon nunca", false, OrdenApps.cerrableEnSegundoPlano("com.amazon.tv.launcher", true));
        es("la tienda nunca", false, OrdenApps.cerrableEnSegundoPlano("com.amazon.venezia", true));
        es("otra app de sistema, no", false, OrdenApps.cerrableEnSegundoPlano("com.amazon.dp.logger", true));
    }

    static void version() {
        String base = "https://github.com/alerl25/tamix-iptv-releases/releases/tag/";
        es("lee la versión de la redirección", "0.38.0", Version.deEnlace(base + "v0.38.0"));
        es("la APK lleva su versión en el nombre", "https://github.com/alerl25/tamix-iptv-releases/releases/download/v0.39.3/Tamix-IPTV-0.39.3-Android.apk", Version.enlaceApk("0.39.3"));
        es("sin versión no hay APK", null, Version.enlaceApk(null));
        es("otro repositorio no vale", null, Version.deEnlace("https://github.com/otro/tamix-iptv-releases/releases/tag/v9.9.9"));
        es("con cola no vale", null, Version.deEnlace(base + "v0.38.0/../x"));
        es("sin destino", null, Version.deEnlace(null));
        String propia = "https://github.com/alerl25/tamix-home/releases/tag/";
        es("lee la versión de Tamix Home", "0.5.0", Version.deEnlaceHome(propia + "v0.5.0"));
        es("la de IPTV no vale para Home", null, Version.deEnlaceHome(base + "v0.39.3"));
        es("la de Home no vale para IPTV", null, Version.deEnlace(propia + "v0.5.0"));
        es("otro dueño no vale para Home", null, Version.deEnlaceHome("https://github.com/otro/tamix-home/releases/tag/v9.9.9"));
        es("Home sin destino", null, Version.deEnlaceHome(null));
        es("la APK de Home lleva su versión", "https://github.com/alerl25/tamix-home/releases/download/v0.5.0/Tamix-Home-0.5.0.apk", Version.enlaceApkHome("0.5.0"));
        es("Home sin versión no hay APK", null, Version.enlaceApkHome(null));
        es("0.39.0 es posterior a 0.38.0", true, Version.mayor("0.39.0", "0.38.0"));
        es("la misma no es posterior", false, Version.mayor("0.38.0", "0.38.0"));
        es("una anterior no es posterior", false, Version.mayor("0.37.9", "0.38.0"));
        es("compara números, no letras", true, Version.mayor("0.100.0", "0.99.9"));
        es("con menos cifras", true, Version.mayor("1.0", "0.99.9"));
        es("lo que no es versión nunca gana", false, Version.mayor("ultima", "0.38.0"));
        es("ni contra algo ilegible", false, Version.mayor("0.39.0", "0.38.0-beta"));

        // Qué ofrecer: sin Tamix IPTV instalada, siempre la última publicada.
        es("sin Tamix se ofrece instalar la última", "0.39.2", Version.ofrecer("0.39.2", "", null));
        es("sin Tamix ni la saltada la calla", "0.39.2", Version.ofrecer("0.39.2", "0.39.2", null));
        es("sin saber la publicada no se ofrece nada", null, Version.ofrecer("", "", null));
        es("publicada ilegible no se ofrece", null, Version.ofrecer("ultima", "", null));
        es("con Tamix vieja se ofrece actualizar", "0.39.2", Version.ofrecer("0.39.2", "", "0.38.0"));
        es("con Tamix al día no se ofrece", null, Version.ofrecer("0.39.2", "", "0.39.2"));
        es("con Tamix más nueva no se ofrece", null, Version.ofrecer("0.39.2", "", "0.40.0"));
        es("la saltada no se ofrece si ya hay Tamix", null, Version.ofrecer("0.39.2", "0.39.2", "0.38.0"));
        es("la siguiente a la saltada sí", "0.39.3", Version.ofrecer("0.39.3", "0.39.2", "0.38.0"));

        // Firma de la descarga.
        java.util.Set<String> tamix = new java.util.HashSet<>(Collections.singletonList(Version.FIRMA_TAMIX));
        java.util.Set<String> otra = new java.util.HashSet<>(Collections.singletonList("ab12"));
        java.util.Set<String> nada = new java.util.HashSet<>();
        es("huella de Tamix bien escrita", true, Version.FIRMA_TAMIX.matches("[0-9a-f]{64}"));
        es("desde cero con la firma de Tamix", true, Version.firmaValida(tamix, null, otra));
        es("desde cero con la firma de quien firmó Tamix Home", true, Version.firmaValida(otra, null, otra));
        es("desde cero con otra firma, no", false, Version.firmaValida(otra, null, tamix));
        es("desde cero sin poder leer la firma, no", false, Version.firmaValida(nada, null, tamix));
        es("actualizar con la firma de la instalada", true, Version.firmaValida(tamix, tamix, otra));
        es("actualizar con otra firma, no (aunque sea la de Tamix Home)", false, Version.firmaValida(otra, tamix, otra));
        es("actualizar sin leer la firma: la comprueba Android", true, Version.firmaValida(nada, tamix, otra));
    }

    static void foco() {
        Foco f = new Foco(1, 4, 4, 6, 0);
        es("empieza en la fila principal", 1, f.fila());
        f.mover(Foco.Dir.DER);
        f.mover(Foco.Dir.DER);
        es("derecha", 2, f.pos());
        es("abajo", true, f.mover(Foco.Dir.ABA));
        es("abajo: fila contigua", 2, f.fila());
        es("abajo: posición propia de la fila", 0, f.pos());
        es("abajo con fila vacía no se mueve", false, f.mover(Foco.Dir.ABA));
        for (int i = 0; i < 50; i++) f.mover(Foco.Dir.DER);
        es("repetido hasta el borde", 5, f.pos());
        es("en el borde no da la vuelta", false, f.mover(Foco.Dir.DER));
        f.mover(Foco.Dir.ARR);
        es("recuerda la columna de la fila", 2, f.pos());
        f.mover(Foco.Dir.ARR);
        es("arriba: botones", 0, f.fila());
        es("arriba del todo", false, f.mover(Foco.Dir.ARR));
        es("atrás cambia", true, f.volver());
        es("atrás: fila principal", 1, f.fila());
        es("atrás: primera tarjeta", 0, f.pos());
        es("atrás otra vez no hace nada (y nunca sale)", false, f.volver());
        f.tam(3, 7);
        f.poner(3, 6);
        f.tam(3, 2);
        es("encoge la fila y ajusta", 1, f.pos());
        f.tam(3, 0);
        es("si la fila desaparece sube a la contigua", 2, f.fila());
        es("y la de apps conserva su sitio", 5, f.pos());
        Foco v = new Foco(1, 4, 0, 3);
        es("fila principal vacía: otra con algo", 0, v.fila());
        es("atrás sin fila principal", false, v.volver());
    }

    static void rejilla() {
        Rejilla r = new Rejilla(6, 15);
        es("filas", 3, r.filas());
        r.poner(5);
        r.mover(Foco.Dir.ABA);
        es("baja en la misma columna", 11, r.indice());
        r.mover(Foco.Dir.ABA);
        es("última fila corta: la última", 14, r.indice());
        r.mover(Foco.Dir.ARR);
        es("vuelve a su columna", 11, r.indice());
        es("no salta de fila por la derecha", false, r.mover(Foco.Dir.DER));
        r.poner(0);
        es("arriba del todo", false, r.mover(Foco.Dir.ARR));
        Rejilla u = new Rejilla(6, 0);
        for (Foco.Dir d : Foco.Dir.values()) es("vacía " + d, false, u.mover(d));
    }

    static void fallos() {
        long t = 1_800_000_000_000L;
        es("dos no bastan", false, ReglaFallos.demasiados(new long[]{t - 1000, t}, t));
        es("tres en cinco minutos", true, ReglaFallos.demasiados(new long[]{t - 300_000, t - 1000, t}, t));
        es("tres en más de cinco", false, ReglaFallos.demasiados(new long[]{t - 300_001, t - 1000, t}, t));
        es("los del futuro no cuentan", false, ReglaFallos.demasiados(new long[]{t + 5, t + 6, t}, t));
        String s = "";
        for (int i = 0; i < 9; i++) s = ReglaFallos.anadir(s, t + i);
        es("guarda solo cinco", 5, ReglaFallos.leer(s).length);
        es("texto roto", 2, ReglaFallos.leer("hola,1,,x,2").length);
        es("sin texto", 0, ReglaFallos.leer(null).length);
        es("apartado media hora", true, ReglaFallos.apartado(t + 1_800_000, t));
        es("apartado caducado", false, ReglaFallos.apartado(t, t));
        es("reloj hacia atrás no lo eterniza", false, ReglaFallos.apartado(t + 9_000_000_000L, t));
    }

    static void reintento() {
        ReintentoInicio r = new ReintentoInicio();
        es("sin pedir", -1L, r.espera(0));
        r.pedir();
        es("primera al momento", true, r.tomar(10));
        r.pedir();
        es("repetida: espera", false, r.tomar(500));
        es("lo que falta", 510L, r.espera(500));
        es("se conserva y sale", true, r.tomar(1010));
        r.pedir();
        r.cancelar();
        es("cancelada", -1L, r.espera(9999));
    }

    static final String YO = "com.tamix.home", INI = "com.tamix.home.Inicio", TAPA = "android.view.View";

    static void centinela() {
        Centinela c = new Centinela(YO, TAPA, INI);
        Centinela.Que t = Centinela.Que.TOMAR, n = Centinela.Que.NADA, x = Centinela.Que.CANCELAR, s = Centinela.Que.SOLTAR;
        String am = Centinela.AMAZON, ini = Centinela.AMAZON_INICIO;
        es("inicio de Amazon: se toma", t, c.ventana(am, ini, false));
        es("la tapa no cuenta", n, c.ventana(YO, TAPA, false));
        es("aviso atrasado del inicio propio", n, c.ventana(YO, INI, false));
        es("sigue sabiendo que es Amazon", true, c.enAmazon());
        c.delante(true);
        es("inicio propio delante", x, c.ventana(YO, INI, false));
        es("ya no es Amazon", false, c.enAmazon());
        c.delante(false);
        es("ajustes de Amazon: no se tocan", x, c.ventana(am, "com.amazon.tv.launcher.ui.MainSettingsActivity", false));
        es("otra app suelta la alarma", s, c.ventana("com.amazon.firebat", "x.Y", false));
        es("la barra del sistema no cuenta", n, c.ventana("com.android.systemui", "x", false));
        es("paquete nulo", n, c.ventana(null, null, false));
        es("bloqueado (parado o apartado): Amazon se queda", x, c.ventana(am, ini, true));
        c.pausar(1000);
        es("pausado: Amazon se queda", x, c.ventana(am, ini, false));
        es("pausado: al encender tampoco", false, c.alEncender(false));
        es("la señal que provoca abrir Amazon se ignora", false, c.senalInicio(2000, false));
        es("sigue pausado", true, c.pausado());
        es("Inicio después sí vuelve", true, c.senalInicio(5000, false));
        c.pausar(10_000);
        c.ventana("com.esaba.downloader", "x", false);
        es("salir a otra app quita la pausa", t, c.ventana(am, ini, false));
        es("encender sobre Amazon", true, c.alEncender(false));
        es("encender bloqueado", false, c.alEncender(true));
        c.ventana("com.tamix.iptv", "x", false);
        es("señal falsa sobre otra app: nada", false, c.senalInicio(99_999, false));
        es("encender sobre otra app: nada", false, c.alEncender(false));
        es("antes de ver nada", false, new Centinela(YO, TAPA, INI).alEncender(false));
    }

    static void orden() {
        Map<String, String> n = new HashMap<>();
        n.put("com.amazon.firebat", "Prime Video");
        n.put("com.esaba.downloader", "Downloader");
        n.put("com.tamix.iptv", "Tamix IPTV");
        n.put("b", "Ábaco");
        n.put("c", "Zeta");
        Map<String, Integer> u = new HashMap<>();
        u.put("c", 4);
        List<String> nada = Collections.emptyList();
        es("Downloader, YouTube, Prime y por uso", Arrays.asList("com.esaba.downloader", "com.amazon.firetv.youtube",
                "com.amazon.firebat", "c", "b", "com.tamix.iptv"), OrdenApps.fila(n, u, nada, nada, 12));
        es("ocultas fuera, YouTube también", Arrays.asList("com.esaba.downloader", "com.amazon.firebat", "b", "com.tamix.iptv"),
                OrdenApps.fila(n, u, nada, Arrays.asList("c", OrdenApps.YOUTUBE), 12));
        es("orden a mano manda; lo desinstalado se ignora", Arrays.asList("com.tamix.iptv", "com.esaba.downloader"),
                OrdenApps.fila(n, u, Arrays.asList("no.existe", "com.tamix.iptv"), nada, 2));
        es("cajón por nombre, con tildes", Arrays.asList("b", "com.esaba.downloader", "com.amazon.firebat", "com.tamix.iptv", "c"),
                OrdenApps.cajon(n));
        es("mover", Arrays.asList("b", "a", "c"), OrdenApps.mover(Arrays.asList("a", "b", "c"), 0, 1));
        es("mover fuera", Arrays.asList("a", "b"), OrdenApps.mover(Arrays.asList("a", "b"), 1, 2));
    }

    static Map<String, Object> elemento() {
        Map<String, Object> m = new HashMap<>();
        byte[] jpg = new byte[64];
        jpg[0] = (byte) 0xFF;
        jpg[1] = (byte) 0xD8;
        jpg[2] = (byte) 0xFF;
        m.put("id", "abc_1-2");
        m.put("tipo", "series");
        m.put("titulo", "Shogun");
        m.put("subtitulo", "T1 · E4");
        m.put("progreso", 62);
        m.put("actualizado", 123L);
        m.put("caratula", jpg);
        return m;
    }

    static boolean vale(String campo, Object v) {
        Map<String, Object> m = elemento();
        m.put(campo, v);
        return ContratoSeguir.validar(m) != null;
    }

    static void contrato() {
        ContratoSeguir c = ContratoSeguir.validar(elemento());
        es("elemento bueno", "Shogun", c == null ? null : c.titulo);
        es("ida y vuelta", c.linea(), ContratoSeguir.deLinea(c.linea()).linea());
        es("campo de más", false, vale("url", "x"));
        es("nulo", null, ContratoSeguir.validar(null));
        for (String k : new String[]{"id", "tipo", "titulo", "progreso", "actualizado", "caratula"}) {
            Map<String, Object> m = elemento();
            m.remove(k);
            es("sin " + k, null, ContratoSeguir.validar(m));
        }
        es("sin subtítulo vale", true, vale("subtitulo", null));
        es("id con ruta", false, vale("id", "../x"));
        es("id con consulta", false, vale("id", "a?b=c"));
        es("tipo ajeno", false, vale("tipo", "settings"));
        es("título normal con dos puntos", true, vale("titulo", "Misión: Imposible"));
        es("título con números", true, vale("titulo", "9-1-1: Lone Star (2.0)"));
        es("título con arroba suelta", true, vale("titulo", "@ Midnight"));
        for (String sucio : new String[]{"http://a.b/live/u/p/1", "rtmp://x", "Usuario: pepe", "password=1234", "token=abc",
                "192.168.1.5", "pepe@correo.es", "lista.m3u8", "get.php", "www.algo.es", "PASSWORD : x"}) {
            es("sucio «" + sucio + "»", false, vale("titulo", sucio));
            es("sucio en subtítulo", false, vale("subtitulo", sucio));
        }
        es("largo", false, vale("titulo", String.join("", Collections.nCopies(81, "a"))));
        es("vacío", false, vale("titulo", " \n "));
        es("salto de línea se limpia", true, vale("titulo", "a\tb\nc"));
        es("progreso 101", false, vale("progreso", 101));
        es("progreso en texto", false, vale("progreso", "62"));
        es("carátula que no es imagen", false, vale("caratula", new byte[64]));
        byte[] gorda = new byte[ContratoSeguir.MAX_CARATULA + 1];
        gorda[0] = (byte) 0xFF;
        gorda[1] = (byte) 0xD8;
        gorda[2] = (byte) 0xFF;
        es("carátula grande", false, vale("caratula", gorda));
        es("línea rota", null, ContratoSeguir.deLinea("a\tb"));
        es("línea con número roto", null, ContratoSeguir.deLinea("a\ttv\tx\ty\tz\t1"));
    }

    static void textos() {
        es("noche", "Buenas noches, Ana", Textos.saludo(22, " Ana "));
        es("madrugada", "Buenas noches", Textos.saludo(5, ""));
        es("mañana", "Buenos días", Textos.saludo(6, null));
        es("tarde", "Buenas tardes, A", Textos.saludo(14, "A"));
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("Europe/Madrid"));
        c.set(2026, Calendar.NOVEMBER, 29, 0, 5, 0);
        es("24 horas", "00:05", Textos.hora(c, true));
        es("12 horas", "12:05", Textos.hora(c, false));
        es("día", "Domingo", Textos.dia(c));
        es("fecha", "29 de noviembre", Textos.fecha(c));
    }

    static void pixeles() {
        int[] liso = new int[40 * 20];
        Arrays.fill(liso, 0xFF336699);
        Pixeles.desenfocar(liso, 40, 20, 4);
        es("desenfocar un liso no lo cambia", 0xFF336699, liso[333]);
        int[] p = new int[40 * 20];
        Arrays.fill(p, 0xFF000000);
        p[10 * 40 + 20] = 0xFFFFFFFF;
        Pixeles.desenfocar(p, 40, 20, 1);
        es("el punto se reparte simétrico", p[10 * 40 + 18], p[10 * 40 + 22]);
        es("y llega a los lados", true, (p[10 * 40 + 18] & 255) > 0);
        es("en vertical igual (no se transpone mal)", p[9 * 40 + 20], p[10 * 40 + 19]);
        int[] c = new int[100];
        Arrays.fill(c, 0xFFFFFFFF);
        for (int i = 0; i < 30; i++) c[i] = 0xFFF47521;
        es("dominante ignora el blanco", 0xFFF47521, Pixeles.dominante(c));
        es("todo gris", 0xFF2A3A68, Pixeles.dominante(new int[]{0xFF888888, 0xFF111111}));
        es("transparente no cuenta", 0xFF2A3A68, Pixeles.dominante(new int[100]));
        es("matiz a negro", 0xFF000000, Pixeles.matiz(0xFF123456, -1f));
        es("matiz a blanco", 0xFFFFFFFF, Pixeles.matiz(0xFF123456, 1f));
        int[] s = {0xFF808080};
        Pixeles.saturar(s, 1.5f, 1f);
        es("saturar un gris lo deja gris", 0xFF808080, s[0]);
        List<Integer> l = new ArrayList<>();
        for (int v : new int[]{0xFFFF0000}) l.add(v);
        es("lista", 1, l.size());
    }
}
