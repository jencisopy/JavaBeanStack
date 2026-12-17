/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
*
* This library is free software; you can redistribute it and/or
* modify it under the terms of the GNU Lesser General Public
* License as published by the Free Software Foundation; either
* version 3 of the License, or (at your option) any later version.
*
* This library is distributed in the hope that it will be useful,
* but WITHOUT ANY WARRANTY; without even the implied warranty of
* MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
* Lesser General Public License for more details.
*
* You should have received a copy of the GNU Lesser General Public
* License along with this library; if not, write to the Free Software
* Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,
* MA 02110-1301  USA
 */
package org.javabeanstack.util;

import java.sql.Timestamp;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.apache.commons.validator.routines.EmailValidator;

/**
 * Funciones utiles
 *
 * @author Jorge Enciso
 */
public class Fn {

    private Fn() {
    }

    /**
     * Verifica si un valor "obj" se encuentra en una lista de variables
     *
     * @param obj valor buscado
     * @param list lista de valores.
     * @return verdadero si encuentra y falso si no.
     */
    public static boolean inList(Object obj, Object... list) {
        for (Object e : list) {
            if (Objects.equals(obj, e)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Verifica si un valor "obj" se encuentra en una lista de variables
     *
     * @param obj valor buscado
     * @param list lista de valores.
     * @return verdadero si encuentra y falso si no.
     */
    public static boolean inList(String obj, String... list) {
        for (Object e : list) {
            if (Objects.equals(obj, e)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Verifica si un valor "obj" se encuentra en una lista de variables
     *
     * @param obj valor buscado
     * @param list lista de valores.
     * @return verdadero si encuentra y falso si no.
     */
    public static boolean inArrayInteger(Integer obj, int... list) {
        for (Object e : list) {
            if (obj.equals(e)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Devuelve {@code value1} si la condición es verdadera y {@code value2} si no
     * (equivalente a un operador ternario).
     *
     * @param <T> tipo de los valores.
     * @param condition condición a evaluar.
     * @param value1 valor si la condición es verdadera.
     * @param value2 valor si la condición es falsa.
     * @return uno de los dos valores según la condición.
     */
    public static <T> T iif(Boolean condition, T value1, T value2) {
        if (condition == null || condition) {
            return value1;
        }
        return value2;
    }

    /**
     * Busca un objeto en una matriz y si encuentra devuelve el nro. de elemento
     *
     * @param matrix
     * @param search
     * @return nro. de elemento si encuentra el objeto
     */
    public static Integer findInMatrix(Object[] matrix, Object search) {
        int posicion = -1;
        for (int i = 0; i < matrix.length; i++) {
            if (matrix[i] == search) {
                posicion = i;
                break;
            }
        }
        return posicion;
    }

    /**
     * Busca un objeto en una matriz y si encuentra devuelve el nro. de elemento
     *
     * @param matrix
     * @param search
     * @param caseSensitive
     * @return nro. de elemento si encuentra el objeto
     */
    public static Integer findInMatrix(String[] matrix, String search, Boolean caseSensitive) {
        int posicion = -1;
        for (int i = 0; i < matrix.length; i++) {
            if (caseSensitive) {
                if (matrix[i].trim().equals(search)) {
                    posicion = i;
                    break;
                }
            } else {
                if (matrix[i].trim().equalsIgnoreCase(search)) {
                    posicion = i;
                    break;
                }
            }
        }
        return posicion;
    }

    /**
     * Convierte a verdadero o falso (0 falso, 1 verdadero)
     *
     * @param value puede ser una variable numerica o una cadena.
     * @return verdadero o falso.
     */
    public static Boolean toLogical(Object value) {
        if (value == null) {
            return false;
        } else if (value instanceof Boolean) {
            return (Boolean) value;
        } else if ("1".equals(value.toString())) {
            return true;
        } else if ("true".equalsIgnoreCase(value.toString())) {
            return true;
        } else if ("0".equals(value.toString())) {
            return false;
        } else if ("false".equalsIgnoreCase(value.toString())) {
            return false;
        } else if ("".equals(value.toString())) {
            return false;
        }
        return false;
    }

    /**
     * Devuelve un valor alternativo (alternateValue) si el valor dado (value)
     * es nulo.
     *
     * @param <T>
     * @param value valor que devuelve si no es nulo
     * @param alternateValue valor que devuelve si "value" es nulo
     * @return valor (value si no es nulo) valor alternativo (alternateValue si
     * value es nulo)
     */
    public static <T> T nvl(T value, T alternateValue) {
        if (value == null) {
            return alternateValue;
        }
        return value;
    }

    /**
     * Convierte de un array tipo byte a un string hexadecimal
     *
     * @param bytes valor a traducir.
     * @return array tipo byte a un string hexadecimal
     */
    public static String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte byt : bytes) {
            result.append(Integer.toString((byt & 0xff) + 0x100, 16).substring(1));
        }
        return result.toString();
    }

    /**
     * Convierte un texto hexadecimal a un array tipo bytes
     *
     * @param hexText texto hexadecimal
     * @return texto hexadecimal a un array tipo bytes
     */
    public static byte[] hexToByte(String hexText) {
        int len = hexText.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hexText.charAt(i), 16) << 4)
                    + Character.digit(hexText.charAt(i + 1), 16));
        }
        return data;
    }

    /**
     * Convierte un datos codificado en base 64 a otro equivalente de tipo byte
     *
     * @param encrypted64
     * @return
     */
    public static byte[] base64ToBytes(String encrypted64) {
        return Base64.getDecoder().decode(encrypted64);
    }

    /**
     * Códifica un dato tipo byte[] a base 64
     *
     * @param text datos tipo byte[]
     * @return tipo byte[] a base 64
     */
    public static String bytesToBase64(byte[] text) {
        return Base64.getEncoder().encodeToString(text);
    }

    /**
     * Códifica un dato tipo byte[] a base 64 tipo url
     *
     * @param text datos tipo byte[]
     * @return tipo byte[] a base 64
     */
    public static String bytesToBase64Url(byte[] text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text);
    }

    /**
     * Construye un mapa de parámetros a partir de pares clave-valor consecutivos.
     *
     * @param params pares (clave, valor) consecutivos.
     * @return mapa de parámetros.
     */
    public static Map<String, Object> queryParams(Object... params) {
        Map<String, Object> result = new HashMap();
        int c = 0;
        Object key = null;
        for (Object param : params) {
            c++;
            if (c % 2 != 0) {
                key = param;
            } else if (key != null && !key.toString().isEmpty()) {
                result.put(key.toString(), param);
            }
        }
        return result;
    }

    /**
     * Convierte de numero a string utilizando una mascara para el efecto
     *
     * @param value valor numerico
     * @param mask mascara (ver en la documentación de DecimalFormat)
     * @return valor convertido a string.
     */
    public static String numberToString(Object value, String mask) {
        if (value == null) {
            return "";
        }
        String result;
        if (!Fn.nvl(mask, "").isEmpty()) {
            DecimalFormat df = new DecimalFormat(mask);
            result = df.format(value);
        } else {
            DecimalFormat df = new DecimalFormat("###");
            result = df.format(value);
        }
        return result;
    }

    /**
     * Convierte un número a texto utilizando la máscara, los símbolos numéricos
     * y la agrupación de miles indicados, sin depender del locale por omisión de
     * la JVM ni compartir estado entre hilos.
     *
     * @param valor valor numérico; si es nulo devuelve cadena vacía.
     * @param mask máscara de {@link DecimalFormat}; si es nula o vacía usa
     * {@code "###"}.
     * @param simbolos símbolos numéricos a aplicar; si es nulo usa los por
     * omisión de la JVM.
     * @param agrupa {@code true} para respetar la agrupación de la máscara;
     * {@code false} para desactivar la agrupación de miles.
     * @return valor convertido a texto.
     */
    public static String numberToString(Object valor, String mask, DecimalFormatSymbols simbolos, boolean agrupa) {
        if (valor == null) {
            return "";
        }
        String patron = (mask != null && !mask.isBlank()) ? mask : "###";
        DecimalFormat df = (simbolos != null) ? new DecimalFormat(patron, simbolos) : new DecimalFormat(patron);
        if (!agrupa) {
            df.setGroupingUsed(false);
        }
        return df.format(valor);
    }

    /**
     * Formatea un tamaño en bytes en una unidad legible ({@code B}, {@code KB}
     * o {@code MB}) con 1 decimal en {@code KB} y {@code mbDecimals} decimales
     * en {@code MB}. Si {@code simbolos} es nulo, usa coma decimal y punto de
     * miles como respaldo determinista.
     *
     * @param bytes tamaño en bytes; nulo o negativo devuelve cadena vacía.
     * @param symbols símbolos numéricos regionales, o nulo.
     * @param mbDecimals cantidad de decimales para {@code MB} (por ejemplo 1 o 2).
     * @return tamaño formateado (p. ej. {@code "512 B"}, {@code "1,5 KB"}, {@code "2,50 MB"}) o vacío.
     */
    public static String formatByteSize(Long bytes, DecimalFormatSymbols symbols, int mbDecimals) {
        return formatByteSize(bytes, symbols, true, 1, mbDecimals);
    }

    /**
     * Formatea un tamaño en bytes en una unidad legible ({@code B}, {@code KB}
     * o {@code MB}) respetando los símbolos numéricos, la agrupación de miles y
     * la cantidad de decimales indicada para {@code KB} y {@code MB}. Cuando
     * {@code kbDecimals <= 0}, redondea los {@code KB} al entero más cercano
     * (mínimo {@code 1 KB}).
     *
     * @param bytes tamaño en bytes; nulo o negativo devuelve cadena vacía.
     * @param symbols símbolos numéricos regionales, o nulo (respaldo {@code ,} / {@code .}).
     * @param groupingUsed {@code true} para agrupar miles.
     * @param kbDecimals decimales para {@code KB} ({@code 0} = entero redondeado, mínimo 1).
     * @param mbDecimals decimales para {@code MB}.
     * @return tamaño formateado o cadena vacía.
     */
    public static String formatByteSize(Long bytes, DecimalFormatSymbols symbols,
            boolean groupingUsed, int kbDecimals, int mbDecimals) {
        if (bytes == null || bytes < 0L) {
            return "";
        }
        if (bytes < 1024L) {
            return bytes + " B";
        }
        DecimalFormatSymbols syms = (symbols != null) ? symbols : defaultByteSizeSymbols();
        if (bytes < 1024L * 1024L) {
            if (kbDecimals <= 0) {
                long kb = Math.max(1L, Math.round(bytes / 1024.0));
                return numberToString(kb, "#,##0", syms, groupingUsed) + " KB";
            }
            return numberToString(bytes / 1024.0, decimalPattern(kbDecimals), syms, groupingUsed) + " KB";
        }
        return numberToString(bytes / (1024.0 * 1024.0), decimalPattern(mbDecimals), syms, groupingUsed) + " MB";
    }

    private static String decimalPattern(int decimals) {
        if (decimals <= 0) {
            return "#,##0";
        }
        return "#,##0." + "0".repeat(decimals);
    }

    private static DecimalFormatSymbols defaultByteSizeSymbols() {
        DecimalFormatSymbols syms = new DecimalFormatSymbols();
        syms.setDecimalSeparator(',');
        syms.setGroupingSeparator('.');
        return syms;
    }

    /**
     * Aplica una máscara de separadores ({@code "-,. (){}:"}) sobre una cadena
     * alfanumérica carácter por carácter.
     *
     * @param value texto crudo.
     * @param mask máscara de formato.
     * @return texto con los separadores insertados, o cadena vacía si {@code value} es nulo o vacío.
     */
    public static String formatStringMask(String value, String mask) {
        if (Strings.isNullorEmpty(value)) {
            return "";
        }
        if (Strings.isNullorEmpty(mask)) {
            return value;
        }
        StringBuilder sb = new StringBuilder(mask.length());
        int c = 0;
        for (int i = 0; i < mask.length(); i++) {
            if (c >= value.length()) {
                break;
            }
            char m = mask.charAt(i);
            if ("-,. (){}:".indexOf(m) >= 0) {
                sb.append(m);
            } else {
                sb.append(value.charAt(c));
                c++;
            }
        }
        return sb.toString();
    }

    /**
     * Convertir un objeto a un string con un formato
     *
     * @param value valor del objeto.
     * @return objeto a un string con un formato
     */
    public static String getValueFormatted(Object value) {
        if (value == null) {
            return "";
        }
        return getValueFormatted(value, null);
    }

    /**
     * Convertir un objeto a un string con un formato
     *
     * @param value valor del objeto.
     * @param format formato
     * @return objeto a un string con un formato
     */
    public static String getValueFormatted(Object value, String format) {
        if (value == null) {
            return "";
        }
        String result = "";
        try {
            if (value instanceof Number) {
                if (format == null) {
                    format = "##,###,###,##0.00";
                }
                result = Fn.numberToString(value, format);
            } else if (value instanceof Timestamp) {
                if (Fn.nvl(format, "").isEmpty()) {
                    format = "dd/MM/yyyy";
                }
                result = Dates.toString((Timestamp) value, format);
            } else if (value instanceof LocalDateTime) {
                if (Fn.nvl(format, "").isEmpty()) {
                    format = "dd/MM/yyyy";
                }
                result = LocalDates.toString((LocalDateTime) value, format);
            } else if (value instanceof String
                    && !Strings.isNullorEmpty(format)
                    && !Strings.isNullorEmpty((String) value)) {
                result = formatStringMask((String) value, format);
            } else {
                result = value.toString();
            }
        } catch (Exception exp) {
            return "";
        }
        return nvl(result, "").trim();
    }

    /**
     * Indica si el valor es <b>una sola</b> dirección de correo con formato
     * válido.
     *
     * <p>A diferencia de {@link #isEmailValid(String)}, que acepta una lista
     * separada por {@code ;}, acá cualquier separador invalida el valor. Es lo
     * que corresponde cuando la dirección identifica a alguien —el correo de un
     * usuario— y no es una lista de destinatarios: con dos direcciones en el
     * campo no habría a cuál escribirle ni cuál dar por verificada.</p>
     *
     * @param emailAddress dirección de correo, puede ser nula.
     * @return verdadero si es exactamente una dirección con formato válido.
     */
    public static boolean isSingleEmailValid(String emailAddress) {
        if (emailAddress == null) {
            return false;
        }
        String value = emailAddress.trim();
        if (value.isEmpty()) {
            return false;
        }
        // Un separador o un espacio interno delatan más de una dirección, aunque
        // cada una por separado fuera válida.
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == ';' || c == ',' || Character.isWhitespace(c)) {
                return false;
            }
        }
        return EmailValidator.getInstance().isValid(value);
    }

    /**
     * Indica si una dirección de correo tiene formato válido.
     *
     * <p>Acepta <b>varias direcciones separadas por {@code ;}</b>, y es válido
     * solo si todas lo son. Para un campo que deba contener una única dirección,
     * usar {@link #isSingleEmailValid(String)}.</p>
     *
     * @param emailAdress dirección de correo.
     * @return verdadero si el formato es válido, falso si no.
     */
    public static boolean isEmailValid(String emailAdress) {
        if (!emailAdress.contains(";")) {
            return EmailValidator.getInstance().isValid(emailAdress);
        }
        boolean result = true;
        String[] mails = emailAdress.split(";");
        for (String email : mails) {
            if (!EmailValidator.getInstance().isValid(email)) {
                result = false;
                break;
            }
        }
        return result;
    }

    /**
     * Devuelve verdadero si el valor que se pasa como parametro es nulo o vacio
     *
     * @param lista lista de valor
     * @return verdadero si "string" es nulo o vacio.
     */
    public static Boolean isNullorEmpty(List lista) {
        if (lista != null) {
            return lista.isEmpty();
        }
        return lista == null;
    }

    /**
     * Devuelve verdadero si el valor que se pasa como parametro es nulo o vacio
     *
     * @param map lista de valor
     * @return verdadero si "string" es nulo o vacio.
     */
    public static Boolean isNullorEmpty(Map map) {
        if (map != null) {
            return map.isEmpty();
        }
        return map == null;
    }

    /**
     * Devuelve verdadero si una dirección IP coincide con alguna de las
     * entradas de una lista separadas por comas.
     *
     * <p>Es la semántica que el sistema ya usaba en el filtro de peticiones
     * para los parámetros {@code IP_REQUEST_ALLOWED} e
     * {@code IP_REQUEST_NOT_ALLOWED}, extraída acá para que haya una sola
     * implementación:</p>
     *
     * <ul>
     * <li>Lista nula, vacía o compuesta solo de espacios y comas ⇒ <b>coincide
     * siempre</b>. Es el equivalente de {@code 0.0.0.0}: sin restricción
     * declarada, no hay nada que restringir.</li>
     * <li>Una entrada {@code 0.0.0.0} o {@code *} ⇒ coincide siempre.</li>
     * <li>Coincidencia exacta.</li>
     * <li>Comodín por octetos: ver {@link #ipMatchPattern(String, String)}.</li>
     * </ul>
     *
     * @param ipRequest dirección IP a evaluar.
     * @param ipList lista de direcciones o patrones separados por coma.
     * @return verdadero si la dirección está comprendida en la lista.
     */
    public static boolean ipMatch(String ipRequest, String ipList) {
        if (ipList == null || ipList.trim().isEmpty()) {
            return true;
        }
        return ipMatchAny(ipRequest, ipList.split(","));
    }

    /**
     * Variante de {@link #ipMatch(String, String)} que recibe la lista ya
     * separada, para quien la tiene partida de antemano.
     *
     * <p>Un arreglo nulo, vacío o cuyos elementos estén todos en blanco
     * equivale a la lista vacía y por lo tanto coincide siempre.</p>
     *
     * @param ipRequest dirección IP a evaluar.
     * @param ipList direcciones o patrones.
     * @return verdadero si la dirección está comprendida en la lista.
     */
    public static boolean ipMatchAny(String ipRequest, String... ipList) {
        //Una lista sin ninguna entrada útil no es una restricción.
        if (isIpListEmpty(ipList)) {
            return true;
        }
        return ipListed(ipRequest, ipList);
    }

    /**
     * Devuelve verdadero si una dirección IP está nombrada por alguna de las
     * entradas de la lista.
     *
     * <p>Se diferencia de {@link #ipMatchAny(String, String...)} en <b>qué
     * significa la lista vacía</b>, que es lo contrario según para qué se use
     * la lista. En una lista de <b>permitidos</b>, no declarar nada quiere
     * decir «todos pasan»; en una de <b>denegados</b>, no declarar nada quiere
     * decir «no se deniega a nadie». Por eso acá una lista nula, vacía o en
     * blanco devuelve <b>falso</b>: nadie está nombrado.</p>
     *
     * @param ipRequest dirección IP a evaluar.
     * @param ipList direcciones o patrones.
     * @return verdadero si la dirección está nombrada en la lista.
     */
    public static boolean ipListed(String ipRequest, String... ipList) {
        if (ipList == null) {
            return false;
        }
        for (String patron : ipList) {
            if (patron == null || patron.trim().isEmpty()) {
                continue;
            }
            if (ipMatchPattern(ipRequest, patron.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Devuelve verdadero si una lista de direcciones no tiene ninguna entrada
     * util: nula, sin elementos, o con todos los elementos en blanco.
     *
     * @param ipList direcciones o patrones.
     * @return verdadero si la lista no declara nada.
     */
    private static boolean isIpListEmpty(String... ipList) {
        if (ipList == null || ipList.length == 0) {
            return true;
        }
        for (String patron : ipList) {
            if (patron != null && !patron.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Indica si una entrada de una lista de IPs está bien escrita para
     * {@link #ipMatchPattern(String, String)}: es la sintaxis que el filtro de
     * peticiones sabe evaluar, de modo que lo que se acepta al cargar el valor
     * y lo que se evalúa después son la misma regla.
     *
     * <p>Válidas: {@code *}, {@code 0.0.0.0}, una IPv4 completa
     * ({@code 192.168.1.10}) o un patrón de uno a cuatro octetos separados por
     * punto, cada uno {@code *} o un número de {@code 0} a {@code 255}
     * ({@code 192.168.*}, {@code 10.*.*.5}, {@code 192.168.0.0}; los ceros a la
     * derecha funcionan como comodín).</p>
     *
     * <p>Inválidas: vacía, con espacios en el medio, con un octeto vacío
     * ({@code 192..1}, {@code 192.168.}), con más de cuatro octetos, con un
     * número fuera de rango o con ceros a la izquierda ({@code 010}: el
     * filtro compara los octetos como texto y nunca coincidiría con
     * {@code 10}), y cualquier dirección IPv6 (el filtro no compara IPv6: la
     * trataría siempre como «no coincide»). Para distinguir este último caso
     * en un mensaje, ver {@link #isIpv6Pattern(String)}.</p>
     *
     * @param ipPattern entrada a revisar (se recortan los extremos).
     * @return verdadero si la entrada es una dirección o patrón IPv4 válido.
     */
    public static boolean isValidIpPattern(String ipPattern) {
        if (ipPattern == null) {
            return false;
        }
        String patron = ipPattern.trim();
        if (patron.isEmpty()) {
            return false;
        }
        if (inList(patron, "0.0.0.0", "*")) {
            return true;
        }
        String[] octetos = patron.split("\\.", -1);
        if (octetos.length > 4) {
            return false;
        }
        for (String octeto : octetos) {
            if (octeto.equals("*")) {
                continue;
            }
            if (octeto.isEmpty() || octeto.length() > 3) {
                return false;
            }
            for (int i = 0; i < octeto.length(); i++) {
                if (octeto.charAt(i) < '0' || octeto.charAt(i) > '9') {
                    return false;
                }
            }
            if (octeto.length() > 1 && octeto.charAt(0) == '0') {
                return false;
            }
            if (Integer.parseInt(octeto) > 255) {
                return false;
            }
        }
        return true;
    }

    /**
     * Indica si una entrada de una lista de IPs parece una dirección IPv6
     * (contiene {@code ::} o al menos dos {@code :}; con uno solo es una IPv4
     * con puerto). Sirve para explicar el rechazo de
     * {@link #isValidIpPattern(String)}: el filtro de peticiones solo evalúa
     * IPv4.
     *
     * @param ipPattern entrada a revisar.
     * @return verdadero si la entrada tiene forma de IPv6.
     */
    public static boolean isIpv6Pattern(String ipPattern) {
        if (ipPattern == null) {
            return false;
        }
        //Un solo ":" es una IPv4 con puerto (192.168.1.1:8080), no una IPv6:
        //las IPv6 llevan "::" o al menos dos ":" (SYSPARUI M3-13)
        return ipPattern.contains("::") || ipPattern.indexOf(':') != ipPattern.lastIndexOf(':');
    }

    /**
     * Indica si una entrada válida de una lista de IPs coincide con
     * <b>cualquier</b> dirección en {@link #ipMatchPattern(String, String)}:
     * {@code *}, {@code 0.0.0.0} y todo patrón cuyos octetos sean solo
     * {@code 0} o {@code *} ({@code 0}, {@code 0.0}, {@code 0.*.*.*}), porque
     * los ceros sin un octeto significativo a la derecha son comodines.
     *
     * <p>En una lista de permitidos es la forma de decir «sin restricción»;
     * en una de denegados dejaría afuera a todos, incluido el administrador
     * (SYSPARUI M3-07).</p>
     *
     * @param ipPattern entrada a revisar (se recortan los extremos).
     * @return verdadero si la entrada es válida y coincide con toda dirección.
     */
    public static boolean isIpMatchAllPattern(String ipPattern) {
        if (!isValidIpPattern(ipPattern)) {
            return false;
        }
        for (String octeto : ipPattern.trim().split("\\.", -1)) {
            if (!octeto.equals("0") && !octeto.equals("*")) {
                return false;
            }
        }
        return true;
    }

    /**
     * Devuelve verdadero si una dirección IP coincide con un patrón.
     *
     * <p>El patrón se compara por octetos <b>de derecha a izquierda</b>: un
     * {@code *} siempre pasa, y un {@code 0} pasa mientras no se haya
     * encontrado todavía un octeto significativo. Por eso {@code 192.168.*} y
     * {@code 192.168.0.0} significan lo mismo —cualquier dirección de esa
     * red—, mientras que {@code 10.0.0.5} exige la dirección exacta: el
     * {@code 0} del medio ya no es comodín porque a su derecha hay un octeto
     * significativo.</p>
     *
     * <p>Los octetos se alinean por la <b>izquierda</b>, de manera que un
     * patrón más corto que la dirección compara solo sus primeros octetos.</p>
     *
     * <h4>Un patrón que queda todo en comodines coincide</h4>
     *
     * <p>{@code *.*.*.*}, {@code 0.*.*.*}, {@code *.168.1.5} y {@code 0.0}
     * coinciden con cualquier dirección, que es lo que dicen. <b>La versión
     * anterior de esta lógica —la que vivía duplicada dentro del filtro de
     * peticiones— no los aceptaba con ninguna dirección</b>: marcaba la
     * coincidencia solo al comparar literalmente el primer octeto, y si ese
     * octeto era comodín nunca llegaba a marcarla. O sea que esas entradas eran
     * <b>inertes</b>: no permitían ni denegaban a nadie.</p>
     *
     * <p>Se corrigió a propósito, porque una entrada que no hace nada de lo que
     * dice es peor que cualquiera de las dos alternativas. Vale saber en qué se
     * nota: en una lista de <b>permitidos</b> esas entradas pasan de inertes a
     * permisivas, y en una de <b>denegados</b>, de inertes a activas. Nadie
     * puede tenerlas hoy como única entrada de la lista de permitidos —su
     * instalación no dejaría entrar a nadie—, pero conviene mirar las listas
     * antes de actualizar.</p>
     *
     * <p><b>Nunca lanza excepción.</b> Ante una entrada mal formada, una
     * dirección desconocida o un patrón con más octetos que la dirección
     * —el caso real es un patrón IPv4 contra el bucle local IPv6
     * {@code 0:0:0:0:0:0:0:1}, que al partir por punto da un solo elemento—
     * la respuesta es <b>no coincide</b>. Es lo que corresponde en un control
     * de acceso: lo que no se puede evaluar, no se autoriza.</p>
     *
     * @param ipRequest dirección IP a evaluar.
     * @param ipPattern dirección o patrón contra el cual evaluarla.
     * @return verdadero si la dirección coincide con el patrón.
     */
    public static boolean ipMatchPattern(String ipRequest, String ipPattern) {
        if (ipPattern == null) {
            return false;
        }
        String patron = ipPattern.trim();
        //Todas las direcciones habilitadas, incluso una de origen desconocido:
        //es la forma explícita de decir "sin restricción".
        if (inList(patron, "0.0.0.0", "*")) {
            return true;
        }
        if (ipRequest == null || ipRequest.trim().isEmpty()) {
            return false;
        }
        String ip = ipRequest.trim();
        if (ip.equals(patron)) {
            return true;
        }
        String[] partesPatron = patron.split("\\.");
        String[] partesIp = ip.split("\\.");
        //Un patrón sin un solo octeto (por ejemplo "..." o ".") no es un
        //comodín: es basura, y no autoriza nada.
        if (partesPatron.length == 0) {
            return false;
        }
        boolean esComodin = true;
        for (int i = partesPatron.length - 1; i >= 0; i--) {
            if (partesPatron[i].equals("*")) {
                continue;
            }
            if (esComodin && partesPatron[i].equals("0")) {
                continue;
            }
            esComodin = false;
            //El patrón tiene más octetos que la dirección: no hay con qué
            //comparar, así que no coincide.
            if (i >= partesIp.length) {
                return false;
            }
            if (!partesPatron[i].equals(partesIp[i])) {
                return false;
            }
            if (i == 0) {
                return true;
            }
        }
        //El patrón era todo comodines (por ejemplo "*.*.*.*").
        return true;
    }
}
