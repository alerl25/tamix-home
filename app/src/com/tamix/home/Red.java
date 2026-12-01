package com.tamix.home;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Toda la red de Tamix Home pasa por aquí: solo HTTPS y solo a estos sitios. Nada de lo que se pide
 * lleva datos del aparato ni del usuario (como mucho, las coordenadas de la ciudad elegida para el tiempo;
 * «Detectar por la conexión» pregunta a ipwho.is, que ve la dirección IP como cualquier web).
 */
final class Red {
    private static final int ESPERA_MS = 20_000;
    private static final String AGENTE = "TamixHome/0.3 (https://github.com/alerl25/tamix-iptv-releases)";

    private Red() {}

    private static boolean permitido(String host) {
        return host.equals("github.com") || host.endsWith(".githubusercontent.com")   // versiones de Tamix IPTV
                || host.equals("api.open-meteo.com") || host.equals("geocoding-api.open-meteo.com") // tiempo
                || host.equals("ipwho.is")                                            // ciudad aproximada, si se pide
                || host.endsWith(".wikimedia.org");                                   // foto del día
    }

    static HttpURLConnection abrir(String dir, String metodo) throws IOException {
        URL u = new URL(dir);
        if (!"https".equals(u.getProtocol()) || !permitido(u.getHost())) throw new IOException("Destino inesperado");
        HttpURLConnection h = (HttpURLConnection) u.openConnection();
        h.setInstanceFollowRedirects(false);
        h.setRequestMethod(metodo);
        h.setConnectTimeout(ESPERA_MS);
        h.setReadTimeout(ESPERA_MS);
        h.setRequestProperty("User-Agent", AGENTE);
        return h;
    }

    /** GET siguiendo redirecciones entre sitios permitidos. La conexión viene ya con respuesta 200. */
    static HttpURLConnection seguir(String dir) throws IOException {
        for (int salto = 0; salto < 5; salto++) {
            HttpURLConnection h = abrir(dir, "GET");
            int codigo = h.getResponseCode();
            if (codigo >= 300 && codigo < 400) {
                String a = h.getHeaderField("Location");
                h.disconnect();
                if (a == null) break;
                dir = new URL(new URL(dir), a).toString();
                continue;
            }
            if (codigo == HttpURLConnection.HTTP_OK) return h;
            h.disconnect();
            break;
        }
        throw new IOException("Sin respuesta válida");
    }

    /** El cuerpo entero, o null si falla o pasa del tope. */
    static byte[] leer(String dir, int tope) {
        HttpURLConnection h = null;
        try {
            h = seguir(dir);
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            try (InputStream i = h.getInputStream()) {
                byte[] b = new byte[32 * 1024];
                for (int n; (n = i.read(b)) != -1; ) {
                    if (o.size() + n > tope) return null;
                    o.write(b, 0, n);
                }
            }
            return o.toByteArray();
        } catch (IOException | RuntimeException sinRed) {
            return null;
        } finally {
            if (h != null) h.disconnect();
        }
    }

    static String texto(String dir, int tope) {
        byte[] b = leer(dir, tope);
        return b == null ? null : new String(b, java.nio.charset.StandardCharsets.UTF_8);
    }
}
