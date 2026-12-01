/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
*        jenciso@javabeanstack.org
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
package org.javabeanstack.sifen.test.caracterizacion;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.test.casos.XmlCanonico;
import org.junit.jupiter.api.Assertions;
import org.w3c.dom.Document;
import org.w3c.dom.Node;

/**
 * Apoyo de las fotos de caracterización del comportamiento actual (plan JBSSIF, Fase 7, §7.2.1; D62, G6, R47, R48).
 *
 * <p><b>Foto</b>: un archivo {@code src/test/resources/caracterizacion/<tipo>.tsv} con una línea
 * {@code <clave> TAB <valor>} por caso; el valor es corto (una huella SHA-256 y la cantidad de líneas del volcado, o
 * un resultado normalizado). Se compara <b>exacta</b>: cualquier diferencia, también una clave de más o de menos,
 * falla. Dos propiedades, leídas dentro del test que compara (sin un test salteado más):</p>
 * <ul>
 * <li>{@code -Djbs.sifen.caracterizacion.volcado=<carpeta>}: además de comparar, escribe el volcado completo de cada
 * caso en {@code <carpeta>/<tipo>/<clave>.txt}, para ver <b>qué</b> cambió con un {@code diff} contra el volcado de
 * la línea base (guardado fuera del repo, en la evidencia de §7.2.1).</li>
 * <li>{@code -Djbs.sifen.caracterizacion.fijar=<carpeta>}: escribe la foto ({@code <carpeta>/<tipo>.tsv}) en vez de
 * compararla. Reemplazar la fijada solo se hace con una decisión registrada en el plan (§7.3, D65).</li>
 * </ul>
 *
 * <p><b>Volcado del modelo</b> ({@link #volcar}): por los getters públicos ({@code get*}/{@code is*} sin
 * parámetros), nunca por los campos, porque §7.2.2 reemplaza los calculados de {@code TgTotSub} por un objeto
 * inmutable y los getters tienen que seguir contestando lo mismo. Una línea por dato, ordenadas por nombre de
 * getter; {@code BigDecimal} con su escala; {@code null} explícito; listas con índice; un getter que lanza queda como
 * {@code throws} con el error normalizado. Un texto de más de {@link #LARGO_MAXIMO} caracteres (un XML, una firma) se
 * vuelca como su huella: el volcado nunca trae una firma completa.</p>
 */
public final class Caracterizacion {
    /** Textos más largos se vuelcan como huella. */
    public static final int LARGO_MAXIMO = 200;
    public static final String VOLCADO = System.getProperty("jbs.sifen.caracterizacion.volcado");
    public static final String FIJAR = System.getProperty("jbs.sifen.caracterizacion.fijar");
    private static final String MODELO = "org.javabeanstack.sifen.";
    private static final int PROFUNDIDAD = 16;

    private Caracterizacion() {
    }

    // ------------------------------------------------------------------ volcado del modelo

    /**
     * Volcado de un objeto del modelo por sus getters públicos.
     *
     * @param raiz objeto ({@code DocumentoElectronico}, {@code TrGesEve}, …).
     * @return una línea {@code ruta = valor} por dato.
     */
    public static List<String> volcar(Object raiz) {
        List<String> out = new ArrayList<>();
        volcar("", raiz, out, new IdentityHashMap<>(), 0);
        return out;
    }

    private static void volcar(String ruta, Object v, List<String> out, IdentityHashMap<Object, Boolean> camino, int nivel) {
        String r = ruta.isEmpty() ? "$" : ruta;
        if (v == null) {
            out.add(r + " = null");
            return;
        }
        Class<?> c = v.getClass();
        if (simple(v)) {
            out.add(r + " = " + texto(v));
            return;
        }
        if (v instanceof Collection<?> col) {
            out.add(r + " = lista[" + col.size() + "]");
            int i = 0;
            for (Object e : col) {
                volcar(ruta + "[" + i++ + "]", e, out, camino, nivel + 1);
            }
            return;
        }
        if (v instanceof Map<?, ?> m) {
            out.add(r + " = mapa[" + m.size() + "]");
            Map<String, Object> orden = new TreeMap<>();
            for (Map.Entry<?, ?> e : m.entrySet()) {
                orden.put(String.valueOf(e.getKey()), e.getValue());
            }
            for (Map.Entry<String, Object> e : orden.entrySet()) {
                volcar(ruta + "{" + e.getKey() + "}", e.getValue(), out, camino, nivel + 1);
            }
            return;
        }
        if (!c.getName().startsWith(MODELO)) {
            out.add(r + " = <" + c.getName() + ">");
            return;
        }
        if (camino.containsKey(v) || nivel > PROFUNDIDAD) {
            out.add(r + " = (ciclo " + c.getSimpleName() + ")");
            return;
        }
        camino.put(v, Boolean.TRUE);
        out.add(r + " = " + c.getSimpleName());
        for (Method g : getters(c)) {
            String sub = (ruta.isEmpty() ? "" : ruta + ".") + nombre(g);
            Object x;
            try {
                x = g.invoke(v);
            } catch (InvocationTargetException e) {
                out.add(sub + " = throws " + error(e.getCause()));
                continue;
            } catch (ReflectiveOperationException e) {
                out.add(sub + " = inaccesible " + e.getClass().getSimpleName());
                continue;
            }
            volcar(sub, x, out, camino, nivel + 1);
        }
        camino.remove(v);
    }

    private static boolean simple(Object v) {
        return v instanceof CharSequence || v instanceof Number || v instanceof Boolean || v instanceof Character
                || v instanceof Enum<?> || v instanceof TemporalAccessor || v instanceof byte[] || v.getClass().isPrimitive();
    }

    private static String texto(Object v) {
        if (v instanceof Enum<?> e) {
            return e.getDeclaringClass().getSimpleName() + "." + e.name();
        }
        if (v instanceof byte[] b) {
            return "bytes[" + b.length + "] sha256:" + sha256(b);
        }
        if (v instanceof CharSequence s) {
            String t = s.toString();
            if (t.length() > LARGO_MAXIMO || t.contains("\n")) {
                return "texto[" + t.length() + "] sha256:" + sha256(t);
            }
            return "\"" + t + "\"";
        }
        return v.getClass().getSimpleName() + ":" + v;
    }

    /** Getters públicos sin parámetros declarados en clases de la librería, ordenados por nombre. */
    static List<Method> getters(Class<?> c) {
        Map<String, Method> m = new LinkedHashMap<>();
        for (Method x : c.getMethods()) {
            String n = x.getName();
            boolean getter = (n.startsWith("get") && n.length() > 3) || (n.startsWith("is") && n.length() > 2);
            if (!getter || x.getParameterCount() != 0 || x.getReturnType() == void.class || Modifier.isStatic(x.getModifiers())
                    || x.isBridge() || x.isSynthetic() || !x.getDeclaringClass().getName().startsWith(MODELO)) {
                continue;
            }
            m.putIfAbsent(n, x);
        }
        List<Method> l = new ArrayList<>(m.values());
        l.sort(Comparator.comparing(Method::getName));
        return l;
    }

    private static String nombre(Method g) {
        return g.getName();
    }

    // ------------------------------------------------------------------ errores y huellas

    /**
     * Error normalizado: tipo de la excepción, código si es {@link SifenException} y tipo de la causa raíz. Nunca el
     * mensaje: el de una {@code NullPointerException} nombra métodos y variables y cambia en cuanto el código se mueve
     * (§7.2.3).
     *
     * @param t error.
     * @return texto estable.
     */
    public static String error(Throwable t) {
        if (t == null) {
            return "null";
        }
        StringBuilder b = new StringBuilder(t.getClass().getSimpleName());
        if (t instanceof SifenException s) {
            b.append("[").append(s.getCode()).append("]");
        }
        Throwable raiz = t;
        Set<Throwable> vistos = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        while (raiz.getCause() != null && vistos.add(raiz)) {
            raiz = raiz.getCause();
        }
        if (raiz != t) {
            b.append(" raiz=").append(raiz.getClass().getSimpleName());
            if (raiz instanceof SifenException s) {
                b.append("[").append(s.getCode()).append("]");
            }
        }
        return b.toString();
    }

    public static String sha256(String s) {
        return s == null ? "null" : sha256(s.getBytes(StandardCharsets.UTF_8));
    }

    public static String sha256(byte[] b) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Huella y cantidad de líneas de un volcado: el valor que va a la foto. */
    public static String resumen(List<String> lineas) {
        return sha256(String.join("\n", lineas)) + " " + lineas.size();
    }

    /** Huella del C14N exclusivo de un XML. */
    public static String c14n(String xml) throws Exception {
        return sha256(XmlCanonico.canonico(xml));
    }

    /** Primer elemento con ese nombre local, como documento propio y en C14N exclusiva ({@code null} si no está). */
    public static String elemento(String xml, String nombre, int indice) throws Exception {
        Document doc = XmlCanonico.parsear(xml);
        Node n = doc.getElementsByTagNameNS("*", nombre).item(indice);
        if (n == null) {
            return null;
        }
        Document d = XmlCanonico.parsear("<x/>");
        d.replaceChild(d.importNode(n, true), d.getDocumentElement());
        javax.xml.transform.Transformer t = javax.xml.transform.TransformerFactory.newInstance().newTransformer();
        t.setOutputProperty(javax.xml.transform.OutputKeys.OMIT_XML_DECLARATION, "yes");
        java.io.StringWriter w = new java.io.StringWriter();
        t.transform(new javax.xml.transform.dom.DOMSource(d), new javax.xml.transform.stream.StreamResult(w));
        return XmlCanonico.canonicoTexto(w.toString());
    }

    // ------------------------------------------------------------------ foto

    /**
     * Compara una foto con la fijada, o la fija / vuelca según las propiedades.
     *
     * @param tipo nombre de la foto ({@code sign}, {@code modelo_leido}, …).
     * @param actual clave → valor, en el orden en que se generó.
     * @param volcados clave → volcado completo (puede ser vacío).
     * @throws IOException si no se puede leer o escribir.
     */
    public static void comparar(String tipo, Map<String, String> actual, Map<String, List<String>> volcados) throws IOException {
        if (VOLCADO != null) {
            Path dir = Paths.get(VOLCADO, tipo);
            Files.createDirectories(dir);
            for (Map.Entry<String, List<String>> e : volcados.entrySet()) {
                Files.write(dir.resolve(e.getKey().replaceAll("[^A-Za-z0-9._#+-]", "_") + ".txt"), e.getValue(), StandardCharsets.UTF_8);
            }
        }
        if (FIJAR != null) {
            Path destino = Paths.get(FIJAR, tipo + ".tsv");
            Files.createDirectories(destino.getParent());
            List<String> l = new ArrayList<>();
            l.add("# Foto de caracterización «" + tipo + "» (plan JBSSIF, Fase 7, §7.2.1; G6). Generado por las pruebas de caracterización.");
            l.add("# <clave> TAB <valor>. Se compara exacta. Ver Caracterizacion.java para regenerarla y volcar el detalle.");
            for (Map.Entry<String, String> e : actual.entrySet()) {
                l.add(e.getKey() + "\t" + e.getValue());
            }
            Files.write(destino, l, StandardCharsets.UTF_8);
            return;
        }
        Map<String, String> fijada = leer("caracterizacion/" + tipo + ".tsv");
        Assertions.assertNotNull(fijada, "falta la foto caracterizacion/" + tipo + ".tsv");
        List<String> difieren = new ArrayList<>();
        for (Map.Entry<String, String> e : fijada.entrySet()) {
            String a = actual.get(e.getKey());
            if (!e.getValue().equals(a)) {
                difieren.add(e.getKey() + "\n    foto  : " + e.getValue() + "\n    actual: " + a);
            }
        }
        for (String k : actual.keySet()) {
            if (!fijada.containsKey(k)) {
                difieren.add(k + "\n    foto  : (no está)\n    actual: " + actual.get(k));
            }
        }
        Assertions.assertTrue(difieren.isEmpty(), "la foto «" + tipo + "» cambió en " + difieren.size() + " casos (G6; volcar con "
                + "-Djbs.sifen.caracterizacion.volcado y comparar con el volcado de la línea base):\n  "
                + String.join("\n  ", difieren.subList(0, Math.min(30, difieren.size()))));
    }

    private static Map<String, String> leer(String recurso) throws IOException {
        try (InputStream in = Caracterizacion.class.getClassLoader().getResourceAsStream(recurso)) {
            if (in == null) {
                return null;
            }
            Map<String, String> m = new LinkedHashMap<>();
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                if (l.isBlank() || l.startsWith("#")) {
                    continue;
                }
                int t = l.indexOf('\t');
                m.put(l.substring(0, t), l.substring(t + 1).stripTrailing());
            }
            return m;
        }
    }
}
