package cl.duoc.peluqueria.util;

import java.util.regex.Pattern;

public final class Validaciones {

    private static final Pattern CORREO = Pattern.compile("^[A-Za-z0-9_.+-]+@[A-Za-z0-9-]+([.][A-Za-z0-9-]+)+$");
    private static final Pattern TELEFONO = Pattern.compile("^[+]?[0-9]{8,12}$");

    private Validaciones() {}

    /** Texto obligatorio, sin espacios sobrantes y con largo máximo. */
    public static String texto(String valor, String campo, int maximo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " no puede estar vacío.");
        }
        String limpio = valor.trim();
        if (limpio.length() > maximo) {
            throw new IllegalArgumentException(campo + " no puede superar los " + maximo + " caracteres.");
        }
        return limpio;
    }

    public static String correo(String valor) {
        String c = texto(valor, "El correo", 100);
        if (!CORREO.matcher(c).matches()) {
            throw new IllegalArgumentException("El correo no tiene un formato válido (ejemplo: nombre@correo.cl).");
        }
        return c;
    }

    public static String telefono(String valor) {
        String t = texto(valor, "El teléfono", 15).replace(" ", "");
        if (t.matches("[0-9]{8}")) {
            t = "+569" + t;
        } else if (t.matches("9[0-9]{8}")) {
            t = "+56" + t;
        }
        if (!TELEFONO.matcher(t).matches()) {
            throw new IllegalArgumentException("El teléfono debe tener entre 8 y 12 dígitos (ejemplo: +56912345678).");
        }
        return t;
    }

    /** Acepta 12.345.678-5 o 12345678-5 y lo devuelve como 12345678-5. */
    public static String rut(String valor) {
        String limpio = texto(valor, "El RUT", 14).replace(".", "").replace("-", "").toUpperCase();
        if (!limpio.matches("[0-9]{7,8}[0-9K]")) {
            throw new IllegalArgumentException("El RUT no tiene un formato válido (ejemplo: 12.345.678-5).");
        }
        String cuerpo = limpio.substring(0, limpio.length() - 1);
        char dv = limpio.charAt(limpio.length() - 1);
        if (calcularDv(cuerpo) != dv) {
            throw new IllegalArgumentException("El RUT no es válido (el dígito verificador no coincide).");
        }
        return cuerpo + "-" + dv;
    }

    private static char calcularDv(String cuerpo) {
        int suma = 0;
        int multiplicador = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += (cuerpo.charAt(i) - '0') * multiplicador;
            multiplicador = (multiplicador == 7) ? 2 : multiplicador + 1;
        }
        int resto = 11 - (suma % 11);
        if (resto == 11) return '0';
        if (resto == 10) return 'K';
        return (char) ('0' + resto);
    }
}
