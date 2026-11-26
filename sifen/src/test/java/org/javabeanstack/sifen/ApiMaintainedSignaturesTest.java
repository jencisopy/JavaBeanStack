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
package org.javabeanstack.sifen;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tercera foto de firmas: lo que el contrato promete <b>mantener en 2.x</b> sin que sea contrato v1 (plan JBSSIF,
 * Fase 7, §7.2.1; M8-20, M7-01, D62, CA7-07; ADR {@code Jbs_sifen_arquitectura.md}, comprobación G5).
 *
 * <p>La foto {@code src/test/resources/contract/api_v1_maintained.txt} cubre:</p>
 * <ul>
 * <li><b>Lo deprecado que se mantiene</b> (ESC-29): la fachada {@code Sifen}, los {@code Respuesta*} y
 * {@code ValidezFirmaDigital}; y <b>los 11 tipos que exponen</b> (ESC-33, ESC-36): {@code TxProtDe},
 * {@code TxContenDE}, {@code TgResProc}, {@code TgResProcLote}, {@code TgResProcEVe}, {@code TxContRuc},
 * {@code TxContenEv}, {@code TrContEv}, {@code BaseResponse}, {@code SifenObjectBase} y {@code GenerationCtx}.
 * De cada uno: cabecera, constructores y los miembros públicos y protegidos <b>efectivos</b> (los declarados y los
 * heredados), incluido {@code setValueFromChildNode(Node)} (salvedad de ESC-36).</li>
 * <li><b>Del modelo de entrada</b> (M7-01): la cabecera (superclase e interfaces) de {@code DocumentoElectronico},
 * {@code EventosDE} y cada tipo de {@code core.fields.request.de} y {@code .event}, y las sobrecargas públicas de
 * {@code generarXml} y {@code obtenerCDC} de {@code DocumentoElectronico}. Sus accesores ya están en
 * {@code api_v1.txt} ({@link ApiSignaturesTest}).</li>
 * </ul>
 *
 * <p><b>Formato pensado para que un traslado puro de §7.2 no la mueva</b> (regla 4 del plan de §7.2: los tests no
 * cambian sus aserciones en el paso en que se mueve el código):</p>
 * <ul>
 * <li>Los métodos se toman <b>resueltos</b> y cada línea lleva el tipo fotografiado, no el que declara el método:
 * quitar una redefinición que queda heredada de la base (§7.2.4, R50) no pierde la línea.</li>
 * <li>Las líneas de método y de tipo van sin {@code abstract}, {@code final}, {@code synchronized},
 * {@code native}, {@code strictfp} ni {@code default}: que {@code SifenObjectBase.setValueFromChildNode} pase de
 * abstracto a concreto (§7.2.4) es compatible y no cambia una línea. Lo que sí rompe —que un tipo o un método
 * <b>pase a</b> abstracto— lo vigilan las líneas {@code !abstract}, con la regla al revés: las actuales tienen que
 * estar en la foto ({@link #ningunTipoNiMetodoPasaAAbstracto}).</li>
 * <li>La cabecera va en líneas separadas: {@code type}, {@code extends} y una {@code implements} por interfaz;
 * agregar una interfaz suma una línea en vez de cambiar otra.</li>
 * <li>Agregar líneas no falla: se informa por la salida estándar (dentro de 2.x solo se agrega).</li>
 * </ul>
 *
 * <p>La foto se regenera con {@code -Djbs.sifen.contrato.mantenido=<archivo>}: el mismo test escribe la actual en
 * ese archivo en vez de comparar (sin un test salteado más en la suite). Reemplazar la fijada solo se hace con una
 * decisión registrada en el plan.</p>
 */
public class ApiMaintainedSignaturesTest {
    static final String FOTO = "contract/api_v1_maintained.txt";
    private static final String GENERAR = System.getProperty("jbs.sifen.contrato.mantenido");
    private static final String R = "org.javabeanstack.sifen.";
    private static final String ABSTRACTO = " !abstract ";
    private static final Pattern MODIFICADORES_FUERA = Pattern.compile("\\b(abstract|final|synchronized|native|strictfp|default) ");

    /** Lo deprecado que se mantiene en 2.x (ESC-29). Los {@code Respuesta*} se suman por paquete. */
    static final List<String> DEPRECADOS = List.of(R + "Sifen", R + "core.beans.ValidezFirmaDigital");
    /** Paquete de los {@code Respuesta*} deprecados (los 6). */
    static final String PAQUETE_RESPUESTAS = R + "core.beans.response";
    /** Los 11 tipos que expone lo deprecado (contrato, «Firmas mantenidas en 2.x»; ESC-33, ESC-36). */
    static final List<String> EXPUESTOS = List.of(
            R + "core.fields.response.TxProtDe", R + "core.fields.response.de.TxContenDE",
            R + "core.fields.response.TgResProc", R + "core.fields.response.batch.TgResProcLote",
            R + "core.fields.response.event.TgResProcEVe", R + "core.fields.response.ruc.TxContRuc",
            R + "core.fields.response.de.TxContenEv", R + "core.fields.response.de.TrContEv",
            R + "internal.response.BaseResponse", R + "internal.response.SifenObjectBase",
            R + "internal.ctx.GenerationCtx");
    /** Métodos no accesores del modelo que entran a la foto (M7-01), por tipo. */
    static final Map<String, Set<String>> METODOS_DEL_MODELO = Map.of(
            R + "core.beans.DocumentoElectronico", Set.of("generarXml", "obtenerCDC"));

    // ------------------------------------------------------------------ tests

    /** CA7-07 (G5): ninguna línea de la foto fijada se pierde ni cambia; las nuevas se informan. */
    @Test
    public void laFotoMantenidaNoPierdeNiCambiaLineas() throws Exception {
        Set<String> actual = foto();
        if (GENERAR != null) {
            escribir(Paths.get(GENERAR), actual);
            return;
        }
        Set<String> fijada = leerFotoFijada();
        Assertions.assertNotNull(fijada, "falta la tercera foto " + FOTO + " (M8-20, CA7-07)");
        Assertions.assertFalse(fijada.isEmpty(), "la tercera foto está vacía");
        List<String> perdidas = new ArrayList<>();
        for (String l : fijada) {
            if (!l.contains(ABSTRACTO) && !actual.contains(l)) {
                perdidas.add(l);
            }
        }
        Set<String> nuevas = new TreeSet<>(actual);
        nuevas.removeAll(fijada);
        nuevas.removeIf(l -> l.contains(ABSTRACTO));
        if (!nuevas.isEmpty()) {
            System.out.println("ApiMaintainedSignaturesTest: " + nuevas.size() + " firmas nuevas (agregar es libre en 2.x):\n  "
                    + String.join("\n  ", nuevas));
        }
        Assertions.assertTrue(perdidas.isEmpty(), "lo que se mantiene en 2.x perdió o cambió " + perdidas.size()
                + " firmas (CA7-07):\n" + String.join("\n", perdidas));
    }

    /** Que un tipo o un método pase a abstracto rompe a quien lo extiende o lo instancia: las {@code !abstract} actuales están en la foto. */
    @Test
    public void ningunTipoNiMetodoPasaAAbstracto() throws Exception {
        Set<String> fijada = GENERAR != null ? foto() : leerFotoFijada();
        Assertions.assertNotNull(fijada, "falta la tercera foto " + FOTO);
        List<String> nuevos = new ArrayList<>();
        for (String l : foto()) {
            if (l.contains(ABSTRACTO) && !fijada.contains(l)) {
                nuevos.add(l);
            }
        }
        Assertions.assertTrue(nuevos.isEmpty(), "pasaron a abstracto:\n" + String.join("\n", nuevos));
    }

    /**
     * La foto cubre lo que M7-01 dice que faltaba vigilar: la superclase interna del modelo y los métodos que no son
     * accesores; y la firma de {@code setValueFromChildNode} que ESC-36 mantiene. Si estas líneas no están, la foto no
     * vigila lo que promete.
     */
    @Test
    public void laFotoCubreElSupertipoDelModeloYLosMetodosHeredados() throws Exception {
        Set<String> fijada = GENERAR != null ? foto() : leerFotoFijada();
        Assertions.assertNotNull(fijada);
        String base = R + "internal.response.SifenObjectBase";
        List<String> esperadas = List.of(
                R + "core.fields.request.de.TgTotSub extends " + base,
                R + "core.beans.DocumentoElectronico extends " + base,
                R + "core.beans.EventosDE extends " + base,
                R + "core.fields.request.event.TrGeVeCan extends " + base,
                R + "core.beans.DocumentoElectronico public java.lang.String obtenerCDC() throws " + R + "core.exceptions.SifenException",
                R + "core.beans.DocumentoElectronico public java.lang.String generarXml(" + R + "internal.ctx.GenerationCtx,"
                        + R + "core.SifenConfig) throws " + R + "core.exceptions.SifenException",
                base + " public void setValueFromChildNode(org.w3c.dom.Node) throws " + R + "core.exceptions.SifenException",
                R + "core.fields.response.TxProtDe public void setValueFromChildNode(org.w3c.dom.Node) throws "
                        + R + "core.exceptions.SifenException",
                R + "core.beans.response.RespuestaRecepcionDE extends " + R + "internal.response.BaseResponse",
                R + "Sifen public static " + R + "core.beans.response.RespuestaRecepcionDE recepcionDE("
                        + R + "core.beans.DocumentoElectronico) throws " + R + "core.exceptions.SifenException");
        List<String> faltan = new ArrayList<>();
        for (String e : esperadas) {
            if (!fijada.contains(e)) {
                faltan.add(e);
            }
        }
        Assertions.assertTrue(faltan.isEmpty(), "la tercera foto no tiene:\n" + String.join("\n", faltan));
    }

    /** El formato resuelto tolera lo que §7.2.4 ya planea: el {@code abstract} no está en las líneas de método. */
    @Test
    public void lasLineasDeMetodoNoLlevanModificadoresQueNoSonFirma() throws Exception {
        List<String> malas = new ArrayList<>();
        for (String l : foto()) {
            if (!l.contains(ABSTRACTO) && l.contains("(") && MODIFICADORES_FUERA.matcher(l.substring(0, l.indexOf('('))).find()) {
                malas.add(l);
            }
        }
        Assertions.assertTrue(malas.isEmpty(), String.join("\n", malas));
    }

    // ------------------------------------------------------------------ foto

    /**
     * Firmas actuales de lo que se mantiene en 2.x, ordenadas.
     *
     * @return una línea por miembro o por parte de la cabecera.
     * @throws Exception si no se puede cargar un tipo o listar un paquete.
     */
    static Set<String> foto() throws Exception {
        Set<String> out = new TreeSet<>();
        List<String> completos = new ArrayList<>(DEPRECADOS);
        completos.addAll(ApiSignaturesTest.clasesDe(PAQUETE_RESPUESTAS));
        completos.addAll(EXPUESTOS);
        for (String n : completos) {
            completo(out, Class.forName(n));
        }
        List<String> modelo = new ArrayList<>(ApiSignaturesTest.MODELO);
        for (String p : ApiSignaturesTest.PAQUETES_MODELO) {
            modelo.addAll(ApiSignaturesTest.clasesDe(p));
        }
        for (String n : modelo) {
            Class<?> c = Class.forName(n);
            if (!Modifier.isPublic(c.getModifiers())) {
                continue;
            }
            cabecera(out, c);
            Set<String> nombres = METODOS_DEL_MODELO.get(n);
            if (nombres != null) {
                for (Method m : efectivos(c).values()) {
                    if (nombres.contains(m.getName())) {
                        out.add(linea(c, m));
                    }
                }
            }
        }
        return out;
    }

    /** Cabecera, constructores, métodos y campos efectivos de un tipo con la regla completa, y sus anidados públicos. */
    private static void completo(Set<String> out, Class<?> c) {
        if (!Modifier.isPublic(c.getModifiers()) || c.isSynthetic() || c.isAnonymousClass()) {
            return;
        }
        String t = c.getTypeName();
        cabecera(out, c);
        boolean heredable = !Modifier.isFinal(c.getModifiers());
        for (Constructor<?> k : c.getDeclaredConstructors()) {
            if (visible(k, heredable)) {
                out.add(t + " " + sinModificadores(k.toGenericString().replace(t + "(", "<init>(")));
            }
        }
        for (Method m : efectivos(c).values()) {
            if (!visible(m, heredable)) {
                continue;
            }
            out.add(linea(c, m));
            if (Modifier.isAbstract(m.getModifiers()) && !c.isInterface()) {
                out.add(t + ABSTRACTO + m.getName() + "(" + nombres(m.getParameterTypes()) + ")");
            }
        }
        for (Field f : camposEfectivos(c)) {
            if (visible(f, heredable)) {
                out.add(t + " " + f.toGenericString().replace(f.getDeclaringClass().getTypeName() + "." + f.getName(), f.getName()));
            }
        }
        for (Class<?> anidada : c.getDeclaredClasses()) {
            completo(out, anidada);
        }
    }

    private static String nombres(Class<?>[] tipos) {
        List<String> l = new ArrayList<>();
        for (Class<?> k : tipos) {
            l.add(k.getTypeName());
        }
        return String.join(",", l);
    }

    private static void cabecera(Set<String> out, Class<?> c) {
        String t = c.getTypeName();
        String kind = c.isAnnotation() ? "@interface" : c.isInterface() ? "interface" : c.isEnum() ? "enum" : c.isRecord() ? "record" : "class";
        int mod = c.getModifiers() & ~Modifier.ABSTRACT & ~Modifier.STRICT & ~Modifier.INTERFACE & ~Modifier.FINAL;
        out.add(t + " type " + (Modifier.toString(mod) + " " + kind).strip());
        if (Modifier.isAbstract(c.getModifiers()) && !c.isInterface()) {
            out.add(t + ABSTRACTO + "type");
        }
        if (c.getGenericSuperclass() != null && c.getSuperclass() != Object.class && !c.isEnum() && !c.isRecord()) {
            out.add(t + " extends " + c.getGenericSuperclass().getTypeName());
        }
        for (java.lang.reflect.Type i : c.getGenericInterfaces()) {
            out.add(t + " implements " + i.getTypeName());
        }
    }

    /**
     * Métodos públicos y protegidos que el tipo ofrece, declarados o heredados (sin los de {@code Object}, puentes ni
     * sintéticos); el más específico gana.
     */
    static Map<String, Method> efectivos(Class<?> c) {
        Map<String, Method> m = new LinkedHashMap<>();
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            for (Method x : k.getDeclaredMethods()) {
                agregarMetodo(m, x);
            }
        }
        for (Method x : c.getMethods()) {   // los default de las interfaces
            if (x.getDeclaringClass() != Object.class) {
                agregarMetodo(m, x);
            }
        }
        return m;
    }

    private static void agregarMetodo(Map<String, Method> m, Method x) {
        int mod = x.getModifiers();
        if (x.isBridge() || x.isSynthetic() || !(Modifier.isPublic(mod) || Modifier.isProtected(mod))) {
            return;
        }
        m.putIfAbsent(x.getName() + Arrays.toString(x.getParameterTypes()), x);
    }

    private static List<Field> camposEfectivos(Class<?> c) {
        Map<String, Field> m = new LinkedHashMap<>();
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                int mod = f.getModifiers();
                if (!f.isSynthetic() && (Modifier.isPublic(mod) || Modifier.isProtected(mod))) {
                    m.putIfAbsent(f.getName(), f);
                }
            }
        }
        for (Field f : c.getFields()) {
            m.putIfAbsent(f.getName(), f);
        }
        return new ArrayList<>(m.values());
    }

    /** Línea de un método resuelto, con el tipo fotografiado y sin los modificadores que no son firma. */
    private static String linea(Class<?> c, Method m) {
        String g = m.toGenericString().replace(m.getDeclaringClass().getTypeName() + "." + m.getName() + "(", m.getName() + "(");
        return c.getTypeName() + " " + sinModificadores(g);
    }

    private static String sinModificadores(String g) {
        int p = g.indexOf('(');
        return MODIFICADORES_FUERA.matcher(g.substring(0, p)).replaceAll("") + g.substring(p);
    }

    /** Público, o protegido de un tipo que se puede extender. */
    private static boolean visible(Member m, boolean heredable) {
        int mod = m.getModifiers();
        return !m.isSynthetic() && (Modifier.isPublic(mod) || (heredable && Modifier.isProtected(mod)));
    }

    private static void escribir(Path destino, Set<String> lineas) throws IOException {
        if (destino.getParent() != null) {
            Files.createDirectories(destino.getParent());
        }
        List<String> l = new ArrayList<>();
        l.add("# Firmas que jbs-sifen mantiene en 2.x sin ser contrato v1 (plan JBSSIF, Fase 7, §7.2.1; M8-20, M7-01, CA7-07).");
        l.add("# Generado por ApiMaintainedSignaturesTest. Quitar o cambiar una línea falla; agregar es libre. Las líneas «!abstract»");
        l.add("# tienen la regla al revés: un tipo o un método que pasa a abstracto falla.");
        l.addAll(lineas);
        Files.write(destino, l, StandardCharsets.UTF_8);
    }

    private static Set<String> leerFotoFijada() throws IOException {
        try (InputStream in = ApiMaintainedSignaturesTest.class.getClassLoader().getResourceAsStream(FOTO)) {
            if (in == null) {
                return null;
            }
            Set<String> s = new TreeSet<>();
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                l = l.strip();
                if (!l.isEmpty() && !l.startsWith("#")) {
                    s.add(l);
                }
            }
            return s;
        }
    }
}
