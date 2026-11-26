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
package org.javabeanstack.sifen.internal.calc;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Random;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.test.caracterizacion.Caracterizacion;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;

/**
 * {@link QrLinkCalculator} (plan JBSSIF, §7.2.2, encargo 4).
 *
 * <ul>
 * <li>{@code hex}, {@code sha256Hex} y {@code urlParams} ≡ los de {@code SifenUtil} de antes (copiados en
 * {@link PreviousCode}) y ≡ la delegación pública de hoy.</li>
 * <li>{@code link} reproduce el {@code dCarQR} de cada {@code rDE} firmado de los golden y los candidatos, a partir
 * del DE leído, del {@code DigestValue} de la firma (decodificado de Base64) y de la configuración de prueba.</li>
 * </ul>
 *
 * <p><b>Ningún mensaje muestra el CSC, el digest ni el enlace</b>: se comparan con {@code equals} y, si difieren, el
 * mensaje lleva solo la huella de cada lado.</p>
 */
public class QrLinkCalculatorTest {

    @Test
    public void hexMatchesPreviousCode() {
        Random r = new Random(20261126L);
        Assertions.assertEquals("", QrLinkCalculator.hex(new byte[0]));
        Assertions.assertEquals("00ff7f80", QrLinkCalculator.hex(new byte[] {0, -1, 127, -128}));
        for (int i = 0; i < 500; i++) {
            byte[] b = new byte[r.nextInt(80)];
            r.nextBytes(b);
            Assertions.assertEquals(PreviousCode.bytesToHex(b), QrLinkCalculator.hex(b));
            Assertions.assertEquals(PreviousCode.bytesToHex(b), SifenUtil.bytesToHex(b));
        }
        Assertions.assertThrows(NullPointerException.class, () -> QrLinkCalculator.hex(null));
    }

    @Test
    public void sha256HexMatchesPreviousCode() {
        Assertions.assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", QrLinkCalculator.sha256Hex(""));
        Random r = new Random(20261126L);
        for (String s : List.of("", "a", "ñandutí", "nVersion=150&Id=1", "\u0000￿")) {
            Assertions.assertEquals(PreviousCode.sha256Hex(s), QrLinkCalculator.sha256Hex(s));
            Assertions.assertEquals(PreviousCode.sha256Hex(s), SifenUtil.sha256Hex(s));
        }
        for (int i = 0; i < 300; i++) {
            byte[] b = new byte[r.nextInt(200)];
            r.nextBytes(b);
            String s = new String(b, StandardCharsets.ISO_8859_1);
            String h = QrLinkCalculator.sha256Hex(s);
            Assertions.assertEquals(64, h.length());
            Assertions.assertEquals(PreviousCode.sha256Hex(s), h);
            Assertions.assertEquals(PreviousCode.sha256Hex(s), SifenUtil.sha256Hex(s));
        }
        Assertions.assertThrows(NullPointerException.class, () -> QrLinkCalculator.sha256Hex(null));
    }

    @Test
    public void urlParamsMatchesPreviousCode() {
        LinkedHashMap<String, String> m = new LinkedHashMap<>();
        Assertions.assertEquals("", QrLinkCalculator.urlParams(m));
        Assertions.assertEquals(PreviousCode.buildUrlParams(m), QrLinkCalculator.urlParams(m));
        m.put("nVersion", "150");
        Assertions.assertEquals("nVersion=150", QrLinkCalculator.urlParams(m));
        m.put("Id", "01");
        m.put("vacío", "");
        m.put("nulo", null);
        m.put("a&b", "c=d");
        Assertions.assertEquals("nVersion=150&Id=01&vacío=&nulo=null&a&b=c=d", QrLinkCalculator.urlParams(m));
        Assertions.assertEquals(PreviousCode.buildUrlParams(m), QrLinkCalculator.urlParams(m));
        Assertions.assertEquals(PreviousCode.buildUrlParams(m), SifenUtil.buildUrlParams(m));
        // un HashMap (el tipo que pedía la firma de antes) se recorre en su propio orden en los dos
        HashMap<String, String> h = new HashMap<>(m);
        Assertions.assertEquals(PreviousCode.buildUrlParams(h), QrLinkCalculator.urlParams(h));
    }

    /**
     * El {@code dCarQR} de cada {@code rDE} firmado de los golden y los candidatos, a partir del DE leído, del
     * {@code DigestValue} de la firma y de la configuración de prueba.
     *
     * <p>En los 76 el enlace es el mismo que da el {@code generateQRLink} de antes ({@link PreviousCode}). En 73 es el
     * {@code dCarQR} firmado. Las 3 autofacturas ({@code iTiDE} 4: DE-20 y los candidatos DE-42 y DE-43) no lo
     * reproducen desde el DE leído, y tampoco lo reproducía el código de antes: el XML de la autofactura no informa
     * {@code dTotIVA} (F017), el DE leído se queda con el {@code 0} inicial del campo y el QR firmado lleva el
     * {@code 0.00} que calculó el armado. Difieren exactamente {@code dTotIVA} y {@code cHashQR}. Después de
     * {@code generarXml} sobre el DE leído (que recalcula los totales) sí lo reproducen (I7-32).</p>
     */
    @Test
    public void linkReproducesTheQrOfEverySignedGolden() throws Exception {
        SifenConfig cfg = FixturesSifen.configuracion();
        GenerationCtx ctx = FixturesSifen.contexto(cfg);
        int compared = 0;
        int withoutQr = 0;
        List<String> autofacturas = new java.util.ArrayList<>();
        java.util.List<String> fallas = new java.util.ArrayList<>();
        for (CalcFixtures.SignedRde rde : CalcFixtures.signedRdes()) {
            Document d = CalcFixtures.parse(rde.xml());
            String expected = CalcFixtures.text(d, "dCarQR");
            String digest = CalcFixtures.text(d, "DigestValue");
            if (expected == null) {
                withoutQr++;
                continue;
            }
            Assertions.assertNotNull(digest, rde.key() + ": QR sin DigestValue");
            byte[] digestBytes = Base64.getDecoder().decode(digest.trim());
            DocumentoElectronico de = new DocumentoElectronico(rde.xml());
            List<String> before = Caracterizacion.volcar(de);
            String link = QrLinkCalculator.link(de, digestBytes, cfg.getCscId(), cfg.getCsc(), cfg.getQRQueryUrl());
            if (!before.equals(Caracterizacion.volcar(de))) {
                fallas.add(rde.key() + ": link modificó el DE");
            }
            String previous = PreviousCode.generateQRLink(de, digestBytes, cfg.getCscId(), cfg.getCsc(), cfg.getQRQueryUrl());
            String contraAntes = difference(previous, link, rde.key() + " (contra el código de antes)");
            if (contraAntes != null) {
                fallas.add(contraAntes);
            }
            if (de.getgTimb().getiTiDE().getVal() == 4) {
                autofacturas.add(rde.key());
                String p = parametrosDistintos(expected, link);
                if (!p.equals("dTotIVA: 0.00 ≠ 0; cHashQR difiere")) {
                    fallas.add(rde.key() + ": la autofactura difiere en otra cosa: " + p);
                }
                de.generarXml(ctx, cfg);
                String regenerado = QrLinkCalculator.link(de, digestBytes, cfg.getCscId(), cfg.getCsc(), cfg.getQRQueryUrl());
                String diferencia = difference(expected, regenerado, rde.key() + " (después de generarXml)");
                if (diferencia != null) {
                    fallas.add(diferencia);
                }
            } else {
                String diferencia = difference(expected, link, rde.key());
                if (diferencia != null) {
                    fallas.add(diferencia);
                }
            }
            compared++;
        }
        System.out.println("QrLinkCalculatorTest: " + compared + " QR de golden y candidatos comparados (" + autofacturas.size()
                + " autofacturas por generarXml: " + autofacturas + "); " + withoutQr + " rDE sin QR");
        Assertions.assertTrue(fallas.isEmpty(), fallas.size() + " QR distintos:\n" + String.join("\n", fallas));
        Assertions.assertEquals(76, compared, "se comparan los QR de los golden y los candidatos");
        Assertions.assertEquals(List.of("golden/DE-20.xml#1", "golden/candidatos/DE-42.xml#1", "golden/candidatos/DE-43.xml#1"), autofacturas);
    }

    /** El enlace que deja {@code sign} es el de {@code link} con el digest y la configuración de la firma. */
    @Test
    public void linkReproducesTheQrOfSignInEverySource() throws Exception {
        SifenConfig cfg = FixturesSifen.configuracion();
        ISifenClient cliente = SifenClient.create(cfg);
        int compared = 0;
        for (CalcFixtures.Source s : CalcFixtures.sources()) {
            DocumentoElectronico de = s.create().get();
            SignedDocument signed = cliente.sign(de);
            Document d = CalcFixtures.parse(signed.getXml());
            String digest = CalcFixtures.text(d, "DigestValue");
            List<String> before = Caracterizacion.volcar(de);
            String link = QrLinkCalculator.link(de, Base64.getDecoder().decode(digest.trim()), cfg.getCscId(),
                    cfg.getCsc(), cfg.getQRQueryUrl());
            Assertions.assertEquals(before, Caracterizacion.volcar(de), s.key() + ": link modificó el DE");
            sameWithoutShowing(signed.getQRLink(), link, s.key() + " (SignedDocument)");
            sameWithoutShowing(PreviousCode.generateQRLink(de, Base64.getDecoder().decode(digest.trim()), cfg.getCscId(),
                    cfg.getCsc(), cfg.getQRQueryUrl()), link, s.key() + " (código de antes)");
            sameWithoutShowing(CalcFixtures.text(d, "dCarQR"), link, s.key() + " (dCarQR)");
            compared++;
        }
        Assertions.assertEquals(136, compared);
    }

    private static void sameWithoutShowing(String expected, String actual, String where) {
        String d = difference(expected, actual, where);
        if (d != null) {
            Assertions.fail(d);
        }
    }

    /** {@code null} si son iguales; si no, dónde y qué difiere, sin mostrar el enlace. */
    private static String difference(String expected, String actual, String where) {
        if (expected == null || !expected.equals(actual)) {
            return where + ": el enlace difiere (sha256 esperado " + Caracterizacion.sha256(expected).substring(0, 16)
                    + ", obtenido " + Caracterizacion.sha256(actual).substring(0, 16) + "); " + parametrosDistintos(expected, actual);
        }
        return null;
    }

    /** Parámetros que muestran su valor; {@code DigestValue}, {@code cHashQR} y la URL solo dicen si difieren. */
    private static final java.util.Set<String> VISIBLES = java.util.Set.of("nVersion", "Id", "dFeEmiDE", "dRucRec",
            "dNumIDRec", "dTotGralOpe", "dTotIVA", "cItems", "IdCSC");

    /** Qué parámetros del enlace difieren, sin mostrar el digest, el hash ni la URL. */
    static String parametrosDistintos(String expected, String actual) {
        if (expected == null || actual == null) {
            return "uno de los dos es nulo";
        }
        java.util.Map<String, String> e = parametros(expected);
        java.util.Map<String, String> a = parametros(actual);
        java.util.List<String> d = new java.util.ArrayList<>();
        java.util.Set<String> claves = new java.util.LinkedHashSet<>(e.keySet());
        claves.addAll(a.keySet());
        for (String k : claves) {
            if (!java.util.Objects.equals(e.get(k), a.get(k))) {
                d.add(VISIBLES.contains(k) ? k + ": " + e.get(k) + " ≠ " + a.get(k) : k + " difiere");
            }
        }
        return d.isEmpty() ? "mismos parámetros, distinto orden" : String.join("; ", d);
    }

    private static java.util.Map<String, String> parametros(String link) {
        java.util.Map<String, String> m = new java.util.LinkedHashMap<>();
        int q = link.indexOf('?');
        m.put("(url)", q < 0 ? link : link.substring(0, q));
        for (String p : (q < 0 ? "" : link.substring(q + 1)).split("&")) {
            int i = p.indexOf('=');
            m.put(i < 0 ? p : p.substring(0, i), i < 0 ? "" : p.substring(i + 1));
        }
        return m;
    }
}
