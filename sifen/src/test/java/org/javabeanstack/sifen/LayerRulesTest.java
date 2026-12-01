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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Reglas de dependencias entre capas de {@code jbs-sifen} (plan JBSSIF, Fase 7, §7.2.1; D59, D62, CA7-08, CA7-09;
 * ADR {@code Jbs_sifen_arquitectura.md}, «Regla de dependencias» y comprobación G8).
 *
 * <p>Lee los fuentes de {@code src/main/java}: los {@code import} (también {@code static} y con comodín) y las
 * referencias calificadas en el código (sin comentarios ni literales). Sin dependencias nuevas. Reglas:</p>
 * <ul>
 * <li><b>R1</b> (consecuencia 1 del ADR, CA7-09): ningún archivo de {@code core.fields.request.*} usa
 * {@code jakarta.xml.soap}, {@code org.w3c.dom} ni {@code javax.xml.*}. <b>R1-dom</b>: tampoco llama a
 * {@code addChildElement} ni a {@code setTextContent} (el {@code grep} de CA7-09, por archivo).</li>
 * <li><b>R2</b> (consecuencia 2 del ADR): {@code internal.calc} no usa nada de XML, de firma ni de transporte.</li>
 * <li><b>R3</b> (el diagrama, para los paquetes que §7.2 crea y para {@code internal.cert}): {@code internal.calc}
 * usa solo {@code model}; {@code internal.xml.*}, {@code model}, {@code calc} e
 * {@code internal.response.UnconvertibleFieldException}; {@code internal.signature}, {@code xml},
 * {@code internal.cert} y {@code core.validation.support.LoadedCertificate}; {@code internal.cert},
 * {@code core.SifenConfig} y {@code LoadedCertificate}. A todos se les permite lo transversal ({@link #TRANSVERSAL}
 * y {@link #TRANSVERSAL_EXACTA}). Los demás paquetes no se miden con R3: su lista sería enorme y ambigua; el reparto
 * completo queda como informe ({@code -Djbs.sifen.capas.informe=<archivo>}).</li>
 * <li><b>R3-util</b> (C2 de I7-20, ampliada por C7, Q57): en {@code internal.calc}, {@code internal.xml.*},
 * {@code internal.signature} e {@code internal.cert}, de
 * {@code SifenUtil} solo se llaman {@link #SIFENUTIL_TRANSVERSAL}. Cuentan la llamada {@code SifenUtil.<método>(},
 * también calificada, y el {@code import static} del método; un {@code import static} con comodín es falta. El test
 * lee tipos, y {@code SifenUtil} es transversal como tipo: R3-util mide los métodos.</li>
 * <li><b>R4</b>: ningún archivo de {@code core.beans} (con {@code core.beans.response}), {@code core.fields.request.*},
 * {@code core.fields.response.*} ni {@code core.types}, ni {@code internal.response.BaseResponse}, usa
 * {@code internal.xml}. La excepción es {@code internal.response.SifenObjectBase}, la base del modelo, que lee por
 * {@code internal.xml}. {@code core.fields.util} no se mide. R4 no tiene faltas admitidas:
 * {@link #r4ElModeloNoUsaLaCapaXml()} la exige en cero sin mirar la lista de faltas.</li>
 * </ul>
 * <p>R3 y R3-util siguen el ADR, «Precisiones a la regla de dependencias (2026-11-26, I7-20)», cambios C1–C6.</p>
 *
 * <p><b>Lista de faltas</b> ({@code src/test/resources/capas/faltas.txt}, una línea {@code <regla> <archivo>
 * <dependencia>}): la de §7.2.1 es la inicial. La prueba falla solo si aparece una falta que no está en la lista
 * (G8: «no crece»); las que desaparecen se informan, sin fallar, para que un paso de §7.2 no tenga que editar el
 * test (regla 4 del plan de §7.2). En §7.2.9 la lista queda vacía (CA7-08). Se regenera con
 * {@code -Djbs.sifen.capas.faltas=<archivo>}, que escribe la actual en vez de comparar.</p>
 */
public class LayerRulesTest {
    static final String FALTAS = "capas/faltas.txt";
    private static final String GENERAR = System.getProperty("jbs.sifen.capas.faltas");
    private static final String INFORME = System.getProperty("jbs.sifen.capas.informe");
    private static final Path RAIZ = Paths.get("src/main/java");
    private static final String S = "org.javabeanstack.sifen.";

    /** XML: lo que el modelo ({@code core.fields.request.*}) y el cálculo no pueden usar. */
    static final List<String> XML = List.of("jakarta.xml.soap", "org.w3c.dom", "javax.xml");
    /** Firma: lo que el cálculo no puede usar. */
    static final List<String> FIRMA = List.of("javax.xml.crypto", "java.security.KeyStore", "java.security.Signature",
            "java.security.PrivateKey", "java.security.cert", S + "internal.signature", S + "internal.cert",
            S + "internal.helpers.SignatureHelper", S + "internal.helpers.SSLContextHelper");
    /** Transporte: lo que el cálculo no puede usar. */
    static final List<String> TRANSPORTE = List.of("javax.net", "java.net.http", "java.net.HttpURLConnection",
            "java.net.URLConnection", "java.net.Socket", "java.net.Proxy", S + "internal.http", S + "internal.request",
            S + "internal.helpers.SoapHelper", S + "internal.helpers.HttpHelper", S + "internal.SOAPResponse");

    /**
     * Lo transversal por prefijo (el paquete o la clase y sus tipos anidados): lo puede usar cualquier capa sin
     * flecha en el diagrama. Es la tabla del punto 1 del ADR, «Precisiones a la regla de dependencias» (I7-20, C1):
     * el contrato de errores ({@code core.exceptions}), las constantes y el registro. {@code core.SifenConfig} no es
     * transversal: es de {@code api} y el motor pasa los valores hacia abajo.
     */
    static final List<String> TRANSVERSAL = List.of(S + "core.exceptions", S + "internal.Constants", "org.apache.logging.log4j");
    /**
     * Lo transversal por coincidencia exacta, sin tipos anidados (C1): {@code SifenUtil} sin {@code SignedRDE} y
     * {@code Traces}. El resto de {@code internal.util} ({@code SifenExceptionUtil}) no lo es.
     * Qué métodos de {@code SifenUtil} se pueden llamar lo mide R3-util.
     */
    static final Set<String> TRANSVERSAL_EXACTA = Set.of(S + "internal.util.SifenUtil", S + "internal.util.Traces");
    /**
     * Los métodos de {@code SifenUtil} que son transversales (punto 1 del ADR, C2); lo demás se reparte en §7.2.
     * {@code generateDv} se sumó por C7 (Q57, usuario, 2026-11-26: «(3) Transversal»; I7-26): lo usa también
     * {@code internal.cert}.
     */
    static final Set<String> SIFENUTIL_TRANSVERSAL = Set.of("coalesce", "leftPad", "isBlank", "isNotBlank", "describeWithOther",
            "generateDv");
    static final String SIFENUTIL = S + "internal.util.SifenUtil";
    /**
     * Capa {@code model}. {@code core.beans} alcanza a {@code core.beans.response} ({@code Respuesta*}); con
     * {@code internal.response.BaseResponse} son datos de una respuesta y cuentan como {@code model} para la regla de
     * dependencias, aunque sus firmas sean superficie heredada (G5). {@code internal.response.SifenObjectBase} es la
     * base interna del modelo, la flecha punteada de 2.x. Punto 2 del ADR, «Precisiones a la regla de dependencias»
     * (I7-20, C6).
     */
    static final List<String> MODELO = List.of(S + "core.beans", S + "core.fields.request", S + "core.fields.response",
            S + "core.types", S + "internal.response.SifenObjectBase", S + "internal.response.BaseResponse");
    static final List<String> CALC = List.of(S + "internal.calc");
    static final List<String> CAPA_XML = List.of(S + "internal.xml");
    static final List<String> FIRMA_NUEVA = List.of(S + "internal.signature");
    static final List<String> CERT = List.of(S + "internal.cert");
    /** Lo que {@code internal.xml.*} usa además de {@code model} y {@code calc} (C3): la lanza {@code XmlIn}. */
    static final List<String> XML_ADEMAS = List.of(S + "internal.response.UnconvertibleFieldException");
    /** El resultado de cargar el certificado, de la capa {@code signature} aunque viva en la validación (C4, C5). */
    static final List<String> CERTIFICADO_CARGADO = List.of(S + "core.validation.support.LoadedCertificate");
    /** Lo que {@code internal.cert} usa además de lo transversal (C5). */
    static final List<String> CERT_ADEMAS = List.of(S + "core.SifenConfig", S + "core.validation.support.LoadedCertificate");
    /** Paquetes que mide R3-util (C2; C7 suma {@code internal.cert}, Q57). */
    static final List<String> R3_UTIL = List.of(S + "internal.calc", S + "internal.xml", S + "internal.signature",
            S + "internal.cert");
    /** Paquetes del modelo que mide R4: no pueden usar {@code internal.xml}. */
    static final List<String> R4_MODELO = List.of(S + "core.beans", S + "core.fields.request",
            S + "core.fields.response", S + "core.types");
    /** Archivo de {@code internal.response} que mide R4; {@code SifenObjectBase}, en el mismo paquete, no se mide. */
    static final String R4_BASE_RESPONSE = "org/javabeanstack/sifen/internal/response/BaseResponse.java";

    // ------------------------------------------------------------------ tests

    /** G8: ninguna falta nueva; las que desaparecen se informan. */
    @Test
    public void laListaDeFaltasNoCrece() throws Exception {
        Set<String> actual = faltas();
        if (GENERAR != null) {
            escribir(Paths.get(GENERAR), actual);
            return;
        }
        Set<String> fijada = leerFijada();
        Assertions.assertNotNull(fijada, "falta la lista de faltas " + FALTAS + " (G8)");
        Set<String> nuevas = new TreeSet<>(actual);
        nuevas.removeAll(fijada);
        Set<String> resueltas = new TreeSet<>(fijada);
        resueltas.removeAll(actual);
        if (!resueltas.isEmpty()) {
            System.out.println("LayerRulesTest: " + resueltas.size() + " faltas ya no aparecen (quitarlas de " + FALTAS
                    + " al cerrar el paso):\n  " + String.join("\n  ", resueltas));
        }
        System.out.println("LayerRulesTest: " + actual.size() + " faltas (" + resumen(actual) + ")");
        Assertions.assertTrue(nuevas.isEmpty(), nuevas.size() + " faltas nuevas a la regla de capas (G8):\n" + String.join("\n", nuevas));
    }

    /** Las reglas miran algo: hay fuentes, el barrido lee el SOAP de una raíz y R1 y R1-dom miden un fuente (si no, está roto). */
    @Test
    public void elBarridoVeLosFuentesYLasFaltasConocidas() throws Exception {
        Map<String, Set<String>> deps = dependencias();
        Assertions.assertTrue(deps.size() > 250, "fuentes de src/main/java: " + deps.size());
        Set<String> eventosDE = deps.get("org/javabeanstack/sifen/core/beans/EventosDE.java");
        Assertions.assertNotNull(eventosDE);
        Assertions.assertTrue(eventosDE.contains("jakarta.xml.soap.SOAPElement"), eventosDE.toString());
        // una referencia calificada en el código, sin import, también cuenta
        Assertions.assertEquals(Set.of("jakarta.xml.soap.SOAPElement", "java.util.List"),
                referencias("package a;\n// jakarta.xml.soap.Comentario\nclass X { java.util.List l; String s = \"org.w3c.dom.Node\";"
                        + " void f(jakarta.xml.soap.SOAPElement e) {} }"));
        // R1 y R1-dom sobre un fuente sintético: con la lista de faltas vacía, es lo que prueba que siguen midiendo
        String a = archivo("core.fields.request.de");
        String imports = "import jakarta.xml.soap.SOAPElement;\n";
        String cuerpo = "void f(SOAPElement e) throws Exception { e.addChildElement(\"x\"); }";
        Assertions.assertEquals(Set.of("R1 " + a + " jakarta.xml.soap.SOAPElement", "R1-dom " + a + " addChildElement"),
                faltasDe(Map.of(a, fuente("core.fields.request.de", imports, cuerpo))));
        Assertions.assertEquals(Set.of(), faltasDe(Map.of(archivo("core.beans"), fuente("core.beans", imports, cuerpo))));
    }

    // ------------------------------------------------------------------ reglas sobre fuentes sintéticas (I7-20)

    /** C1: lo transversal es la tabla del ADR; {@code SifenConfig} y el resto de {@code internal.util} no lo son. */
    @Test
    public void transversalSegunElAdr() {
        String ok = "import org.javabeanstack.sifen.internal.util.SifenUtil;\n"
                + "import org.javabeanstack.sifen.internal.util.Traces;\n"
                + "import org.javabeanstack.sifen.core.exceptions.SifenException;\n"
                + "import org.javabeanstack.sifen.core.exceptions.ErrorCode;\n"
                + "import org.javabeanstack.sifen.internal.Constants;\n"
                + "import org.apache.logging.log4j.Logger;\n";
        for (String paquete : List.of("internal.calc", "internal.xml.de", "internal.signature", "internal.cert")) {
            Assertions.assertEquals(Set.of(), faltasDe(Map.of(archivo(paquete), fuente(paquete, ok))), paquete);
        }
        String archivo = archivo("internal.calc");
        Assertions.assertEquals(Set.of("R3 " + archivo + " " + S + "core.SifenConfig",
                "R3 " + archivo + " " + S + "internal.util.ResponseUtil",
                "R3 " + archivo + " " + S + "internal.util.SifenExceptionUtil",
                "R3 " + archivo + " " + S + "internal.util.SifenUtil.SignedRDE",
                "R3 " + archivo + " " + S + "internal.util.*"),
                faltasDe(Map.of(archivo, fuente("internal.calc", "import org.javabeanstack.sifen.core.SifenConfig;\n"
                        + "import org.javabeanstack.sifen.internal.util.ResponseUtil;\n"
                        + "import org.javabeanstack.sifen.internal.util.SifenExceptionUtil;\n"
                        + "import org.javabeanstack.sifen.internal.util.SifenUtil.SignedRDE;\n"
                        + "import org.javabeanstack.sifen.internal.util.*;\n"))));
        // SifenConfig deja de ser transversal también para xml y signature, y la referencia calificada cuenta
        for (String paquete : List.of("internal.xml", "internal.signature")) {
            String a = archivo(paquete);
            Assertions.assertEquals(Set.of("R3 " + a + " " + S + "core.SifenConfig"), faltasDe(Map.of(a,
                    fuente(paquete, "", "void f(org.javabeanstack.sifen.core.SifenConfig c) {}"))), paquete);
        }
    }

    /** C2: R3-util. De {@code SifenUtil} solo los seis métodos transversales, por llamada o por import static. */
    @Test
    public void r3UtilSoloLosMetodosTransversales() {
        String permitido = "import static org.javabeanstack.sifen.internal.util.SifenUtil.isBlank;\n"
                + "import static org.javabeanstack.sifen.internal.util.SifenUtil.coalesce;\n"
                + "import org.javabeanstack.sifen.internal.util.SifenUtil;\n";
        String usoPermitido = "String f(String a) { return SifenUtil.leftPad(a, '0', 3) + SifenUtil.isNotBlank(a)"
                + " + SifenUtil . describeWithOther(true, a, a) + isBlank(a) + coalesce(a, \"x\")"
                + " + SifenUtil.<String>coalesce(a, a); }\n"
                // en comentarios y literales no cuenta
                + "// SifenUtil.buildUrlParams(a)\n String g() { return \"SifenUtil.sha256Hex(x)\"; }";
        for (String paquete : List.of("internal.calc", "internal.xml", "internal.xml.response", "internal.signature",
                "internal.cert")) {
            Assertions.assertEquals(Set.of(), faltasDe(Map.of(archivo(paquete), fuente(paquete, permitido, usoPermitido))),
                    paquete);
        }
        for (String paquete : List.of("internal.calc", "internal.xml.de", "internal.signature", "internal.cert")) {
            String a = archivo(paquete);
            Assertions.assertEquals(Set.of("R3-util " + a + " SifenUtil.buildUrlParams", "R3-util " + a + " SifenUtil.parseRDE",
                    "R3-util " + a + " SifenUtil.sha256Hex", "R3-util " + a + " SifenUtil.bytesToHex"),
                    faltasDe(Map.of(a, fuente(paquete, "import org.javabeanstack.sifen.internal.util.SifenUtil;\n"
                            + "import static org.javabeanstack.sifen.internal.util.SifenUtil.sha256Hex;\n",
                            "String f(String r) throws Exception { return SifenUtil.buildUrlParams(r)"
                            + " + org.javabeanstack.sifen.internal.util.SifenUtil.parseRDE(r)"
                            // argumentos de tipo explícitos: sigue siendo la llamada
                            + " + SifenUtil.<java.util.List<String>>bytesToHex(r); }"))), paquete);
            // el comodín es falta aunque solo se usen los permitidos
            Assertions.assertEquals(Set.of("R3-util " + a + " SifenUtil.*"), faltasDe(Map.of(a, fuente(paquete,
                    "import static org.javabeanstack.sifen.internal.util.SifenUtil.*;\n", "boolean f(String s) { return isBlank(s); }"))),
                    paquete);
        }
        // un método propio que se llama igual no cuenta; otra clase terminada en SifenUtil tampoco
        String a = archivo("internal.calc");
        Assertions.assertEquals(Set.of(), faltasDe(Map.of(a, fuente("internal.calc", "",
                "static String sha256Hex(String r) { return r; } String f(String r) { return sha256Hex(r)"
                + " + MiSifenUtil.sha256Hex(r); }"))));
    }

    /**
     * C7 (Q57, usuario, 2026-11-26: «(3) Transversal»; I7-26): {@code generateDv} es el sexto método transversal de
     * {@code SifenUtil}. No da falta en calc, xml, signature ni cert, llamado, calificado, con argumentos de tipo o por
     * {@code import static}; al lado de uno que no es transversal, la falta es solo la del otro.
     */
    @Test
    public void r3UtilGenerateDvEsTransversal() {
        String imp = "import org.javabeanstack.sifen.internal.util.SifenUtil;\n"
                + "import static org.javabeanstack.sifen.internal.util.SifenUtil.generateDv;\n";
        String uso = "String f(String r) { return SifenUtil.generateDv(r) + generateDv(r)"
                + " + org.javabeanstack.sifen.internal.util.SifenUtil.generateDv(r) + SifenUtil . <String>generateDv(r); }";
        for (String paquete : List.of("internal.calc", "internal.xml", "internal.xml.de", "internal.xml.response",
                "internal.signature", "internal.cert")) {
            Assertions.assertEquals(Set.of(), faltasDe(Map.of(archivo(paquete), fuente(paquete, imp, uso))), paquete);
            String a = archivo(paquete);
            Assertions.assertEquals(Set.of("R3-util " + a + " SifenUtil.sha256Hex"), faltasDe(Map.of(a, fuente(paquete,
                    imp, "String f(String r) { return SifenUtil.generateDv(r) + SifenUtil.sha256Hex(r); }"))), paquete);
        }
        Assertions.assertTrue(SIFENUTIL_TRANSVERSAL.contains("generateDv"));
        Assertions.assertEquals(6, SIFENUTIL_TRANSVERSAL.size(), "los seis utilitarios transversales de I7-20 y Q57");
    }

    /**
     * C2 y C7: R3-util no mide fuera de calc, xml, signature y cert: ni el motor, ni el modelo, ni un paquete de
     * prefijo parecido. Desde C7 {@code internal.cert} sí se mide: un método no transversal ahí es falta.
     */
    @Test
    public void r3UtilNoMideOtrosPaquetes() {
        String uso = "String f(String r) { return SifenUtil.sha256Hex(r); }";
        String imp = "import org.javabeanstack.sifen.internal.util.SifenUtil;\n"
                + "import static org.javabeanstack.sifen.internal.util.SifenUtil.*;\n";
        for (String paquete : List.of("internal.facade", "core.fields.request.de", "internal.calculos", "internal.certx")) {
            Assertions.assertEquals(Set.of(), faltasDe(Map.of(archivo(paquete), fuente(paquete, imp, uso))), paquete);
        }
        String cert = archivo("internal.cert");
        Assertions.assertEquals(Set.of("R3-util " + cert + " SifenUtil.sha256Hex"),
                faltasDe(Map.of(cert, fuente("internal.cert", "import org.javabeanstack.sifen.internal.util.SifenUtil;\n", uso))));
    }

    /** C3: {@code internal.xml.*} puede usar {@code UnconvertibleFieldException}; nada más de {@code internal.response}. */
    @Test
    public void xmlPuedeUsarUnconvertibleFieldException() {
        String imp = "import org.javabeanstack.sifen.internal.response.UnconvertibleFieldException;\n";
        for (String paquete : List.of("internal.xml", "internal.xml.response")) {
            Assertions.assertEquals(Set.of(), faltasDe(Map.of(archivo(paquete), fuente(paquete, imp))), paquete);
        }
        String xml = archivo("internal.xml.response");
        Assertions.assertEquals(Set.of("R3 " + xml + " " + S + "internal.response.SifenObjectFactory"), faltasDe(Map.of(xml,
                fuente("internal.xml.response", "import org.javabeanstack.sifen.internal.response.SifenObjectFactory;\n"))));
        // los que no son xml no la pueden usar
        for (String paquete : List.of("internal.calc", "internal.signature", "internal.cert")) {
            String a = archivo(paquete);
            Assertions.assertEquals(Set.of("R3 " + a + " " + S + "internal.response.UnconvertibleFieldException"),
                    faltasDe(Map.of(a, fuente(paquete, imp))), paquete);
        }
    }

    /** C4: {@code internal.signature} puede usar {@code LoadedCertificate}, con {@code Cause}; nada más de la validación. */
    @Test
    public void firmaPuedeUsarLoadedCertificate() {
        String imp = "import org.javabeanstack.sifen.core.validation.support.LoadedCertificate;\n"
                + "import org.javabeanstack.sifen.core.validation.support.LoadedCertificate.Cause;\n"
                + "import org.javabeanstack.sifen.internal.cert.CertificateStore;\n"
                + "import org.javabeanstack.sifen.internal.xml.XmlOut;\n";
        String firma = archivo("internal.signature");
        Assertions.assertEquals(Set.of(), faltasDe(Map.of(firma, fuente("internal.signature", imp))));
        Assertions.assertEquals(Set.of("R3 " + firma + " " + S + "core.validation.support.Legends",
                "R3 " + firma + " " + S + "core.validation.ValidationError",
                "R3 " + firma + " " + S + "internal.calc.CdcCalculator"),
                faltasDe(Map.of(firma, fuente("internal.signature", "import org.javabeanstack.sifen.core.validation.support.Legends;\n"
                        + "import org.javabeanstack.sifen.core.validation.ValidationError;\n"
                        + "import org.javabeanstack.sifen.internal.calc.CdcCalculator;\n"))));
        // calc y xml no lo pueden usar
        for (String paquete : List.of("internal.calc", "internal.xml")) {
            String a = archivo(paquete);
            Assertions.assertEquals(Set.of("R3 " + a + " " + S + "core.validation.support.LoadedCertificate"),
                    faltasDe(Map.of(a, fuente(paquete, "import org.javabeanstack.sifen.core.validation.support.LoadedCertificate;\n"))),
                    paquete);
        }
    }

    /** C5: R3 mide {@code internal.cert}: {@code SifenConfig}, {@code LoadedCertificate} y lo transversal. */
    @Test
    public void certSoloConfigCertificadoYTransversal() {
        String cert = archivo("internal.cert");
        Assertions.assertEquals(Set.of(), faltasDe(Map.of(cert, fuente("internal.cert",
                "import org.javabeanstack.sifen.core.SifenConfig;\n"
                + "import org.javabeanstack.sifen.core.validation.support.LoadedCertificate;\n"
                + "import org.javabeanstack.sifen.core.validation.support.LoadedCertificate.Cause;\n"
                + "import org.javabeanstack.sifen.internal.util.SifenUtil;\n"
                + "import org.javabeanstack.sifen.core.exceptions.SifenException;\n"
                + "import org.javabeanstack.sifen.internal.cert.CertificateSubjects;\n"
                + "import java.security.KeyStore;\n"))));
        Assertions.assertEquals(Set.of("R3 " + cert + " " + S + "core.validation.support.Legends",
                "R3 " + cert + " " + S + "core.validation.ValidationError",
                "R3 " + cert + " " + S + "internal.helpers.SignatureHelper",
                "R3 " + cert + " " + S + "internal.util.SifenExceptionUtil",
                "R3 " + cert + " " + S + "core.SifenClient",
                "R3 " + cert + " " + S + "internal.signature.XmlSigner"),
                faltasDe(Map.of(cert, fuente("internal.cert", "import org.javabeanstack.sifen.core.validation.support.Legends;\n"
                        + "import org.javabeanstack.sifen.core.validation.ValidationError;\n"
                        + "import org.javabeanstack.sifen.internal.helpers.SignatureHelper;\n"
                        + "import org.javabeanstack.sifen.internal.util.SifenExceptionUtil;\n"
                        + "import org.javabeanstack.sifen.internal.signature.XmlSigner;\n",
                        "void f(org.javabeanstack.sifen.core.SifenClient c) {}"))));
        // un paquete que solo empieza igual no es internal.cert
        Assertions.assertEquals(Set.of(), faltasDe(Map.of(archivo("internal.certx"), fuente("internal.certx",
                "import org.javabeanstack.sifen.core.validation.support.Legends;\n"))));
    }

    /** C6: {@code model} incluye {@code Respuesta*} y {@code BaseResponse}; xml los puede armar. */
    @Test
    public void respuestasCuentanComoModelo() {
        String imp = "import org.javabeanstack.sifen.core.beans.response.RespuestaRecepcionDE;\n"
                + "import org.javabeanstack.sifen.internal.response.BaseResponse;\n"
                + "import org.javabeanstack.sifen.internal.response.SifenObjectBase;\n";
        for (String paquete : List.of("internal.calc", "internal.xml.response")) {
            Assertions.assertEquals(Set.of(), faltasDe(Map.of(archivo(paquete), fuente(paquete, imp))), paquete);
        }
    }

    /** R4 sobre los fuentes de {@code src/main/java}: ninguna falta, sin mirar la lista de faltas. */
    @Test
    public void r4ElModeloNoUsaLaCapaXml() throws Exception {
        Set<String> r4 = new TreeSet<>();
        for (String f : faltas()) {
            if (f.startsWith("R4 ")) {
                r4.add(f);
            }
        }
        Assertions.assertEquals(Set.of(), r4, "R4 no admite faltas");
    }

    /**
     * R4 sobre fuentes sintéticas: el modelo y {@code BaseResponse} no pueden usar {@code internal.xml}, por
     * {@code import} o por referencia calificada; {@code SifenObjectBase}, otro archivo de {@code internal.response},
     * {@code core.fields.util} y un paquete de prefijo parecido no se miden, y el modelo sigue pudiendo usar otras
     * capas internas sin falta de R4.
     */
    @Test
    public void r4SobreFuentesSinteticas() {
        String imp = "import org.javabeanstack.sifen.internal.xml.XmlOut;\n";
        String calificada = "void f(org.javabeanstack.sifen.internal.xml.de.TgCamIVAXml x) {}";
        for (String paquete : List.of("core.beans", "core.beans.response", "core.fields.request.de",
                "core.fields.request.event", "core.fields.response", "core.fields.response.ruc", "core.types")) {
            String a = archivo(paquete);
            Assertions.assertEquals(Set.of("R4 " + a + " " + S + "internal.xml.XmlOut"),
                    faltasDe(Map.of(a, fuente(paquete, imp))), paquete);
            Assertions.assertEquals(Set.of("R4 " + a + " " + S + "internal.xml.de.TgCamIVAXml"),
                    faltasDe(Map.of(a, fuente(paquete, "", calificada))), paquete);
        }
        Assertions.assertEquals(Set.of("R4 " + R4_BASE_RESPONSE + " " + S + "internal.xml.XmlOut"),
                faltasDe(Map.of(R4_BASE_RESPONSE, fuente("internal.response", imp))));
        String imp2 = "import org.javabeanstack.sifen.internal.xml.XmlReaders;\n";
        String base = "org/javabeanstack/sifen/internal/response/SifenObjectBase.java";
        Assertions.assertEquals(Set.of(), faltasDe(Map.of(base, fuente("internal.response", imp2))), "SifenObjectBase");
        for (String paquete : List.of("internal.response", "core.fields.util", "core.typesx", "core.beansx")) {
            Assertions.assertEquals(Set.of(), faltasDe(Map.of(archivo(paquete), fuente(paquete, imp))), paquete);
        }
        Assertions.assertEquals(Set.of(), faltasDe(Map.of(archivo("core.beans"), fuente("core.beans",
                "import org.javabeanstack.sifen.internal.facade.ClientCore;\n"
                + "import org.javabeanstack.sifen.internal.calc.CdcCalculator;\n"))), "otras capas internas");
    }

    private static String archivo(String paquete) {
        return (S + paquete).replace('.', '/') + "/X.java";
    }

    private static String fuente(String paquete, String imports) {
        return fuente(paquete, imports, "");
    }

    private static String fuente(String paquete, String imports, String cuerpo) {
        return "package " + S + paquete + ";\n" + imports + "class X {\n" + cuerpo + "\n}\n";
    }

    /** Informe opcional del reparto completo (capa de origen → paquete usado), para el mapa interno de §7.2.9. */
    @Test
    public void informeDelRepartoPorCapa() throws Exception {
        if (INFORME == null) {
            return;
        }
        Map<String, Set<String>> deps = dependencias();
        Map<String, Set<String>> porPaquete = new TreeMap<>();
        for (Map.Entry<String, Set<String>> e : deps.entrySet()) {
            String paquete = paquete(e.getKey());
            Set<String> usados = porPaquete.computeIfAbsent(paquete, k -> new TreeSet<>());
            for (String d : e.getValue()) {
                if (d.startsWith(S)) {
                    String p = paqueteDeTipo(d);
                    if (!p.equals(paquete)) {
                        usados.add(p);
                    }
                }
            }
        }
        List<String> l = new ArrayList<>();
        l.add("# Paquete de origen -> paquetes de jbs-sifen que usa (LayerRulesTest.informeDelRepartoPorCapa)");
        for (Map.Entry<String, Set<String>> e : porPaquete.entrySet()) {
            l.add(e.getKey() + " -> " + String.join(" ", e.getValue()));
        }
        Path destino = Paths.get(INFORME);
        if (destino.getParent() != null) {
            Files.createDirectories(destino.getParent());
        }
        Files.write(destino, l, StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------------ reglas

    static Set<String> faltas() throws IOException {
        Map<String, String> codigos = new TreeMap<>();
        Map<String, Set<String>> deps = dependencias(codigos);
        return faltas(deps, codigos);
    }

    /**
     * Faltas de fuentes sueltas (archivo relativo a {@code src/main/java} → fuente), con la misma lectura que los de
     * {@code src/main/java}. Sirve para fijar las reglas con fuentes sintéticas.
     */
    static Set<String> faltasDe(Map<String, String> fuentes) {
        Map<String, String> codigos = new TreeMap<>();
        Map<String, Set<String>> deps = new TreeMap<>();
        for (Map.Entry<String, String> e : fuentes.entrySet()) {
            String codigo = sinComentariosNiLiterales(e.getValue());
            codigos.put(e.getKey(), codigo);
            deps.put(e.getKey(), referenciasDeCodigo(codigo));
        }
        return faltas(deps, codigos);
    }

    private static Set<String> faltas(Map<String, Set<String>> deps, Map<String, String> codigos) {
        Set<String> out = new TreeSet<>();
        for (Map.Entry<String, Set<String>> e : deps.entrySet()) {
            String archivo = e.getKey();
            String paquete = paquete(archivo);
            for (String d : e.getValue()) {
                if (en(paquete, List.of(S + "core.fields.request")) && usa(d, XML)) {
                    out.add("R1 " + archivo + " " + d);
                }
                if (en(paquete, CALC) && (usa(d, XML) || usa(d, FIRMA) || usa(d, TRANSPORTE) || usa(d, CAPA_XML))) {
                    out.add("R2 " + archivo + " " + d);
                }
                if ((en(paquete, R4_MODELO) || archivo.equals(R4_BASE_RESPONSE)) && usa(d, CAPA_XML)) {
                    out.add("R4 " + archivo + " " + d);
                }
                if (d.startsWith(S) && !d.startsWith(paquete + ".") && !usa(d, TRANSVERSAL) && !TRANSVERSAL_EXACTA.contains(d)) {
                    if (en(paquete, CALC) && !usa(d, MODELO) && !usa(d, CALC)) {
                        out.add("R3 " + archivo + " " + d);
                    } else if (en(paquete, CAPA_XML) && !usa(d, MODELO) && !usa(d, CALC) && !usa(d, CAPA_XML)
                            && !usa(d, XML_ADEMAS)) {
                        out.add("R3 " + archivo + " " + d);
                    } else if (en(paquete, FIRMA_NUEVA) && !usa(d, CAPA_XML) && !usa(d, FIRMA_NUEVA)
                            && !usa(d, CERT) && !usa(d, CERTIFICADO_CARGADO)) {
                        out.add("R3 " + archivo + " " + d);
                    } else if (en(paquete, CERT) && !usa(d, CERT) && !usa(d, CERT_ADEMAS)) {
                        out.add("R3 " + archivo + " " + d);
                    }
                }
            }
            if (en(paquete, R3_UTIL)) {
                for (String m : usosDeSifenUtil(codigos.get(archivo))) {
                    if (!SIFENUTIL_TRANSVERSAL.contains(m)) {
                        out.add("R3-util " + archivo + " SifenUtil." + m);
                    }
                }
            }
            if (en(paquete, List.of(S + "core.fields.request"))) {
                String codigo = codigos.get(archivo);
                for (String llamada : List.of("addChildElement", "setTextContent")) {
                    if (Pattern.compile("\\b" + llamada + "\\s*\\(").matcher(codigo).find()) {
                        out.add("R1-dom " + archivo + " " + llamada);
                    }
                }
            }
        }
        return out;
    }

    private static boolean en(String paquete, List<String> capa) {
        for (String c : capa) {
            if (paquete.equals(c) || paquete.startsWith(c + ".")) {
                return true;
            }
        }
        return false;
    }

    private static boolean usa(String dependencia, List<String> prefijos) {
        for (String p : prefijos) {
            if (dependencia.equals(p) || dependencia.startsWith(p + ".")) {
                return true;
            }
        }
        return false;
    }

    /**
     * {@code SifenUtil.<método>(}, también calificada y con argumentos de tipo explícitos ({@code SifenUtil.<T>m(}),
     * sin un identificador más largo delante.
     */
    private static final Pattern LLAMADA_SIFENUTIL = Pattern.compile(
            "(?<![\\w$])SifenUtil\\s*\\.\\s*(?:<[\\w$\\s.,?<>\\[\\]]*>\\s*)?([A-Za-z_$][\\w$]*)\\s*\\(");

    /**
     * Métodos de {@code SifenUtil} que usa un código sin comentarios ni literales (R3-util): los llamados con
     * {@code SifenUtil.<método>(} y los de un {@code import static}; el comodín vuelve como {@code *}.
     */
    static Set<String> usosDeSifenUtil(String codigo) {
        Set<String> out = new TreeSet<>();
        Matcher m = IMPORT.matcher(codigo);
        while (m.find()) {
            if (m.group(1) == null) {
                continue;
            }
            String nombre = m.group(2);
            if (m.group(3) != null) {
                if (nombre.equals(SIFENUTIL)) {
                    out.add("*");
                }
            } else if (nombre.startsWith(SIFENUTIL + ".") && nombre.indexOf('.', SIFENUTIL.length() + 1) < 0) {
                out.add(nombre.substring(SIFENUTIL.length() + 1));
            }
        }
        Matcher q = LLAMADA_SIFENUTIL.matcher(IMPORT.matcher(codigo).replaceAll(""));
        while (q.find()) {
            out.add(q.group(1));
        }
        return out;
    }

    // ------------------------------------------------------------------ lectura de los fuentes

    static Map<String, Set<String>> dependencias() throws IOException {
        return dependencias(new TreeMap<>());
    }

    /**
     * Dependencias de cada fuente de {@code src/main/java}: archivo relativo → tipos (o {@code paquete.*}) que usa.
     *
     * @param codigos se llena con el código de cada archivo sin comentarios ni literales.
     */
    private static Map<String, Set<String>> dependencias(Map<String, String> codigos) throws IOException {
        Map<String, Set<String>> out = new TreeMap<>();
        Assertions.assertTrue(Files.isDirectory(RAIZ), "no se encuentra " + RAIZ.toAbsolutePath());
        List<Path> fuentes;
        try (Stream<Path> s = Files.walk(RAIZ)) {
            fuentes = s.filter(p -> p.toString().endsWith(".java")).sorted().toList();
        }
        for (Path p : fuentes) {
            String rel = RAIZ.relativize(p).toString().replace('\\', '/');
            String codigo = sinComentariosNiLiterales(Files.readString(p, StandardCharsets.UTF_8));
            codigos.put(rel, codigo);
            out.put(rel, referenciasDeCodigo(codigo));
        }
        return out;
    }

    private static final Pattern IMPORT = Pattern.compile("(?m)^\\s*import\\s+(static\\s+)?([\\w.]+?)(\\.\\*)?\\s*;");
    private static final Pattern CALIFICADA = Pattern.compile("(?<![\\w.])((?:java|javax|jakarta|org|com)(?:\\.[a-z_][\\w]*)+\\.[A-Z][\\w]*)");

    static Set<String> referencias(String fuente) {
        return referenciasDeCodigo(sinComentariosNiLiterales(fuente));
    }

    private static Set<String> referenciasDeCodigo(String codigo) {
        Set<String> out = new TreeSet<>();
        Matcher m = IMPORT.matcher(codigo);
        while (m.find()) {
            String nombre = m.group(2);
            boolean estatico = m.group(1) != null;
            boolean comodin = m.group(3) != null;
            if (estatico) {
                // import static a.b.C.m; / import static a.b.C.*;  -> a.b.C
                out.add(comodin ? nombre : nombre.substring(0, nombre.lastIndexOf('.')));
            } else {
                out.add(comodin ? nombre + ".*" : nombre);
            }
        }
        String cuerpo = IMPORT.matcher(codigo).replaceAll("").replaceFirst("(?m)^\\s*package\\s+[\\w.]+\\s*;", "");
        Matcher q = CALIFICADA.matcher(cuerpo);
        while (q.find()) {
            out.add(q.group(1));
        }
        return out;
    }

    /** Quita comentarios, textos y caracteres, para que un nombre dentro de ellos no cuente como dependencia. */
    static String sinComentariosNiLiterales(String s) {
        StringBuilder b = new StringBuilder(s.length());
        int i = 0;
        int n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            if (c == '/' && i + 1 < n && s.charAt(i + 1) == '/') {
                while (i < n && s.charAt(i) != '\n') {
                    i++;
                }
            } else if (c == '/' && i + 1 < n && s.charAt(i + 1) == '*') {
                int fin = s.indexOf("*/", i + 2);
                i = fin < 0 ? n : fin + 2;
                b.append(' ');
            } else if (c == '"' && s.startsWith("\"\"\"", i)) {
                int fin = s.indexOf("\"\"\"", i + 3);
                i = fin < 0 ? n : fin + 3;
                b.append("\"\"");
            } else if (c == '"' || c == '\'') {
                i++;
                while (i < n && s.charAt(i) != c) {
                    i += s.charAt(i) == '\\' ? 2 : 1;
                }
                i++;
                b.append(c).append(c);
            } else {
                b.append(c);
                i++;
            }
        }
        return b.toString();
    }

    private static String paquete(String archivo) {
        int k = archivo.lastIndexOf('/');
        return k < 0 ? "" : archivo.substring(0, k).replace('/', '.');
    }

    private static String paqueteDeTipo(String tipo) {
        if (tipo.endsWith(".*")) {
            return tipo.substring(0, tipo.length() - 2);
        }
        String[] partes = tipo.split("\\.");
        StringBuilder b = new StringBuilder();
        for (String p : partes) {
            if (!p.isEmpty() && Character.isUpperCase(p.charAt(0))) {
                break;
            }
            b.append(b.length() == 0 ? "" : ".").append(p);
        }
        return b.toString();
    }

    private static String resumen(Set<String> faltas) {
        Map<String, Integer> n = new TreeMap<>();
        for (String f : faltas) {
            n.merge(f.substring(0, f.indexOf(' ')), 1, Integer::sum);
        }
        return n.toString();
    }

    private static void escribir(Path destino, Set<String> faltas) throws IOException {
        if (destino.getParent() != null) {
            Files.createDirectories(destino.getParent());
        }
        List<String> l = new ArrayList<>();
        l.add("# Faltas a la regla de capas de jbs-sifen (plan JBSSIF, Fase 7; LayerRulesTest, G8, CA7-08). Generado por LayerRulesTest.");
        l.add("# Una línea por falta: <regla> <archivo de src/main/java> <dependencia o llamada>. La lista no puede crecer;");
        l.add("# las que desaparecen se quitan al cerrar el paso de §7.2 que las resuelve. En §7.2.9 queda vacía.");
        l.addAll(faltas);
        Files.write(destino, l, StandardCharsets.UTF_8);
    }

    private static Set<String> leerFijada() throws IOException {
        try (InputStream in = LayerRulesTest.class.getClassLoader().getResourceAsStream(FALTAS)) {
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
