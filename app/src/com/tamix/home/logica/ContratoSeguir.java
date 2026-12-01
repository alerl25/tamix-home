package com.tamix.home.logica;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Contrato v1 de «Para seguir viendo»: lista blanca cerrada. Documentado en CONTRATO-TAMIX.md. */
public final class ContratoSeguir {
    public static final int VERSION = 1;
    public static final int MAX_ELEMENTOS = 12;
    public static final int MAX_CARATULA = 48 * 1024;
    static final int MAX_TEXTO = 80;

    static final Set<String> CAMPOS = new HashSet<>(Arrays.asList(
            "id", "tipo", "titulo", "subtitulo", "progreso", "actualizado", "caratula"));
    static final Set<String> TIPOS = new HashSet<>(Arrays.asList("movies", "series", "tv", "sports"));
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    /** Nada que huela a dirección o credencial: «://», correo, «clave=valor», IP o fichero de lista. */
    private static final Pattern SUCIO = Pattern.compile(
            "://|www\\.|\\S+@\\S+\\.\\S+"
            + "|(?iu)\\b(username|user|usuario|password|passwd|pwd|contraseña|clave|token|api_?key|secret|mac)\\s*[=:]"
            + "|\\b\\d{1,3}(\\.\\d{1,3}){3}\\b|\\.(m3u8?|ts|php)\\b");

    public final String id, tipo, titulo, subtitulo;
    public final int progreso;
    public final long actualizado;
    public final byte[] caratula;

    private ContratoSeguir(String id, String tipo, String titulo, String subtitulo, int progreso,
            long actualizado, byte[] caratula) {
        this.id = id;
        this.tipo = tipo;
        this.titulo = titulo;
        this.subtitulo = subtitulo;
        this.progreso = progreso;
        this.actualizado = actualizado;
        this.caratula = caratula;
    }

    /** El elemento validado, o null. Un solo campo desconocido o sucio descarta el elemento entero. */
    public static ContratoSeguir validar(Map<String, Object> m) {
        if (m == null || !CAMPOS.containsAll(m.keySet())) return null;
        Object id = m.get("id"), tipo = m.get("tipo"), car = m.get("caratula");
        if (!(id instanceof String) || !ID.matcher((String) id).matches()) return null;
        if (!(tipo instanceof String) || !TIPOS.contains(tipo)) return null;
        String titulo = texto(m.get("titulo"));
        if (titulo == null || titulo.isEmpty()) return null;
        String sub = m.get("subtitulo") == null ? "" : texto(m.get("subtitulo"));
        if (sub == null) return null;
        Object pr = m.get("progreso"), ac = m.get("actualizado");
        if (!(pr instanceof Integer) || (Integer) pr < 0 || (Integer) pr > 100) return null;
        if (!(ac instanceof Long) || (Long) ac < 0) return null;
        if (!(car instanceof byte[]) || !imagen((byte[]) car)) return null;
        return new ContratoSeguir((String) id, (String) tipo, titulo, sub, (Integer) pr, (Long) ac, (byte[]) car);
    }

    private static String texto(Object o) {
        if (!(o instanceof String)) return null;
        String s = ((String) o).replaceAll("[\\p{Cntrl}\\s]+", " ").trim();
        return s.length() > MAX_TEXTO || SUCIO.matcher(s).find() ? null : s;
    }

    /** Solo JPEG, PNG o WebP, por su firma, y con tope de tamaño. */
    public static boolean imagen(byte[] b) {
        if (b == null || b.length < 16 || b.length > MAX_CARATULA) return false;
        boolean jpg = (b[0] & 255) == 0xFF && (b[1] & 255) == 0xD8 && (b[2] & 255) == 0xFF;
        boolean png = (b[0] & 255) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
        boolean webp = b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
        return jpg || png || webp;
    }

    /** Línea para el fichero propio. Los textos ya no llevan controles: el tabulador es seguro. */
    public String linea() {
        return id + "\t" + tipo + "\t" + titulo + "\t" + subtitulo + "\t" + progreso + "\t" + actualizado;
    }

    /** Lee una línea propia (sin carátula); null si no cuadra. */
    public static ContratoSeguir deLinea(String l) {
        String[] p = l.split("\t", -1);
        if (p.length != 6 || !ID.matcher(p[0]).matches() || !TIPOS.contains(p[1])) return null;
        try {
            return new ContratoSeguir(p[0], p[1], p[2], p[3], Integer.parseInt(p[4]), Long.parseLong(p[5]), null);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
