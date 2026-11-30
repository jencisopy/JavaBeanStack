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
package org.javabeanstack.sifen.internal.facade;

import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.SOAPConstants;
import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;
import jakarta.xml.soap.SOAPMessage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import javax.xml.crypto.dsig.XMLSignature;
import javax.xml.parsers.DocumentBuilderFactory;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.validation.SifenValidationException;
import org.javabeanstack.sifen.internal.Constants;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Pruebas permanentes del armado del DE en {@link DEPipeline} (plan JBSSIF, Fase 7, §7.2.7, renglón 1; M7-80): fijan
 * tres comportamientos de la orquestación que en §7.2.6 cubría solo la comparación C, que quedó fuera de la suite. Van
 * por las entradas con configuración, las que §7.2.7 conserva. No corrigen nada: §7.2 mueve, §7.3 corrige.
 *
 * <ul>
 * <li>(ii) {@code signedXml} se borra antes de escribir y no antes del CDC;</li>
 * <li>(iii) {@code envelope} y los dos {@code assemble} no validan, aun con la validación previa activa;</li>
 * <li>(iv) el enlace del QR que queda en el modelo es el que se escribe en {@code gCamFuFD}.</li>
 * </ul>
 *
 * <p>El documento es el caso {@code DE-05} de {@link CasosDePrueba}, armado por objeto. Firman con el autofirmado del
 * módulo, por {@link FixturesSifen#configuracion()}. Los contenedores SOAP se arman con {@link MessageFactory}
 * (SOAP 1.2, el protocolo del sobre de la librería). Las aserciones no muestran el CDC, el enlace del QR ni el XML
 * firmado: comparan con {@link Objects#equals} y mensajes sin valores.</p>
 */
public class DEPipelineStepsTest {

    private static final String NS = Constants.SIFEN_NS_URI;

    /** El caso {@code DE-05}, armado por objeto: un documento nuevo en cada llamada. */
    private static DocumentoElectronico de05() {
        for (CasosDePrueba.Caso c : CasosDePrueba.documentos()) {
            if ("DE-05".equals(c.getId())) {
                return c.construir();
            }
        }
        throw new IllegalStateException("sin el caso DE-05");
    }

    /** Un contenedor {@code xDE} sin espacio de nombres, en el cuerpo de un mensaje SOAP 1.2 nuevo. */
    private static SOAPElement contenedor() throws SOAPException {
        return MessageFactory.newInstance(SOAPConstants.SOAP_1_2_PROTOCOL).createMessage().getSOAPBody()
                .addChildElement("xDE");
    }

    private static int rDEs(SOAPElement nodo) {
        return nodo.getElementsByTagNameNS(NS, "rDE").getLength();
    }

    private static int firmas(SOAPElement nodo) {
        return nodo.getElementsByTagNameNS(XMLSignature.XMLNS, "Signature").getLength();
    }

    /** Un {@code rDE} armado y una firma: lo que deja un armado que terminó. */
    private static void unRDEFirmado(SOAPElement nodo, String que) {
        Assertions.assertEquals(1, rDEs(nodo), que + ": un rDE");
        Assertions.assertEquals(1, firmas(nodo), que + ": una firma");
    }

    /**
     * Arma tres veces sin validar, con documentos nuevos de {@code crear}: {@code envelope}, {@code assemble} de cuatro
     * argumentos y {@code assemble} de cinco, con el CDC del propio documento. Ninguno lanza y cada uno deja su
     * {@code rDE} firmado.
     */
    private static void armaSinValidar(Supplier<DocumentoElectronico> crear, GenerationCtx ctx, SifenConfig cfg,
                                       String caso) throws Exception {
        Assertions.assertTrue(cfg.isPreValidationEnabled(), caso + ": la validación previa está activa");

        SOAPMessage m = DEPipeline.envelope(crear.get(), ctx, 1, cfg);
        unRDEFirmado(m.getSOAPBody(), caso + ", envelope");

        SOAPElement p4 = contenedor();
        DEPipeline.assemble(crear.get(), ctx, p4, cfg);
        unRDEFirmado(p4, caso + ", assemble de cuatro");

        DocumentoElectronico d5 = crear.get();
        String cdc = DEPipeline.computeCdc(d5);
        SOAPElement p5 = contenedor();
        DEPipeline.assemble(d5, ctx, p5, cfg, cdc);
        unRDEFirmado(p5, caso + ", assemble de cinco");
    }

    /** El texto del único {@code dCarQR} bajo el nodo, que tiene que estar dentro de {@code gCamFuFD}. */
    private static String dCarQR(Node nodo) {
        NodeList l = nodo instanceof Element e ? e.getElementsByTagNameNS("*", "dCarQR")
                : ((Document) nodo).getElementsByTagNameNS("*", "dCarQR");
        Assertions.assertEquals(1, l.getLength(), "un dCarQR");
        Node q = l.item(0);
        Assertions.assertEquals("gCamFuFD", q.getParentNode().getLocalName(), "el dCarQR está en gCamFuFD");
        return q.getTextContent();
    }

    /** (ii) */
    @Test
    public void signedXmlIsClearedBeforeWritingAndNotBeforeTheCdc() throws Exception {
        SifenConfig cfg = FixturesSifen.configuracion();
        GenerationCtx ctx = FixturesSifen.contexto(cfg);

        // Given: el modelo conserva un rDE firmado (sign) y le falta un dato del CDC
        DocumentoElectronico sinCdc = de05();
        String firmado = DEPipeline.sign(sinCdc, cfg);
        Assertions.assertNotNull(firmado, "sign devuelve el rDE firmado");
        Assertions.assertTrue(Objects.equals(firmado, sinCdc.getSignedXml()),
                "sign conserva en el modelo lo que devuelve");
        sinCdc.setgOpeDE(null);

        // When: el cálculo del CDC falla
        SOAPElement p1 = contenedor();
        SifenException e = Assertions.assertThrows(SifenException.class,
                () -> DEPipeline.assemble(sinCdc, ctx, p1, cfg));

        // Then: el modelo conserva el rDE firmado que tenía, y no se escribió nada
        Assertions.assertEquals("JBS-ENT-07", e.getCode(), "falla el cálculo del CDC");
        Assertions.assertTrue(Objects.equals(firmado, sinCdc.getSignedXml()),
                "si el CDC falla, el modelo conserva el rDE firmado que tenía");
        Assertions.assertEquals(0, rDEs(p1), "con el CDC fallido no se abre el rDE");

        // Given: otro modelo con un rDE firmado; el CDC sale y la escritura falla
        DocumentoElectronico sinTipo = de05();
        DEPipeline.sign(sinTipo, cfg);
        Assertions.assertNotNull(sinTipo.getSignedXml(), "sign conserva el rDE firmado");
        sinTipo.setgDtipDE(null);

        // When
        SOAPElement p2 = contenedor();
        Assertions.assertThrows(Throwable.class, () -> DEPipeline.assemble(sinTipo, ctx, p2, cfg));

        // Then: el rDE firmado ya se había borrado; la falla fue al escribir, con el rDE abierto y sin firmar
        Assertions.assertNull(sinTipo.getSignedXml(), "el rDE firmado se borra antes de escribir");
        Assertions.assertEquals(1, rDEs(p2), "el rDE quedó abierto");
        Assertions.assertEquals(0, firmas(p2), "la falla fue antes de firmar");
    }

    /** (iii) */
    @Test
    public void envelopeAndAssembleDoNotValidateWithPreValidationOn() throws Exception {
        // Given: la validación previa del contenido falla (D105, la leyenda de pruebas del emisor en DEV)
        SifenConfig contenido = FixturesSifen.configuracionConValidacion();
        GenerationCtx ctxContenido = FixturesSifen.contexto(contenido);
        SifenValidationException v1 = Assertions.assertThrows(SifenValidationException.class,
                () -> DEPipeline.generate(de05(), ctxContenido, contenido), "generate valida");
        Assertions.assertTrue(v1.getResult().contains("D105"), "falla el contenido");
        Assertions.assertFalse(v1.getResult().contains("JBS-CERT-11"), "no llega a la coherencia");

        // When / Then
        armaSinValidar(DEPipelineStepsTest::de05, ctxContenido, contenido, "contenido");

        // Given: el contenido pasa y falla la coherencia con el certificado (JBS-CERT-11), como en
        // ConfiguracionValidatorTest#cert11RucDelEmisorDistintoDelCertificado
        SifenConfig coherencia = FixturesSifen.configuracionConValidacion();
        coherencia.setDisabledRules(Set.of("D105", "JBS-E-70"));
        GenerationCtx ctxCoherencia = FixturesSifen.contexto(coherencia);
        Supplier<DocumentoElectronico> otroEmisor = () -> {
            DocumentoElectronico de = de05();
            de.getgDatGralOpe().getgEmis().setdRucEm("80654321");
            de.getgDatGralOpe().getgEmis().setdDVEmi("3");
            return de;
        };
        SifenValidationException v2 = Assertions.assertThrows(SifenValidationException.class,
                () -> DEPipeline.generate(otroEmisor.get(), ctxCoherencia, coherencia), "generate valida");
        Assertions.assertTrue(v2.getResult().contains("JBS-CERT-11"), "falla la coherencia");

        // When / Then
        armaSinValidar(otroEmisor, ctxCoherencia, coherencia, "coherencia");
    }

    /** (iv) */
    @Test
    public void qrLinkDeliveredToTheModelIsTheOneWrittenInGCamFuFD() throws Exception {
        SifenConfig cfg = FixturesSifen.configuracion();

        // Given: un modelo sin enlace
        DocumentoElectronico de = de05();
        de.setEnlaceQR(null);

        // When
        SOAPElement padre = contenedor();
        DEPipeline.assemble(de, FixturesSifen.contexto(cfg), padre, cfg);

        // Then
        String escrito = dCarQR(padre);
        Assertions.assertNotNull(de.getEnlaceQR(), "assemble entrega el enlace al modelo");
        Assertions.assertFalse(de.getEnlaceQR().isEmpty(), "el enlace no está vacío");
        Assertions.assertTrue(Objects.equals(de.getEnlaceQR(), escrito), "el enlace del modelo es el de gCamFuFD");

        // Given / When: lo mismo por sign, sobre el rDE que devuelve
        DocumentoElectronico firmado = de05();
        firmado.setEnlaceQR(null);
        String xml = DEPipeline.sign(firmado, cfg);

        // Then
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Node doc = f.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        String enRDE = dCarQR(doc);
        Assertions.assertNotNull(firmado.getEnlaceQR(), "sign entrega el enlace al modelo");
        Assertions.assertTrue(Objects.equals(firmado.getEnlaceQR(), enRDE),
                "el enlace del modelo es el del rDE firmado");
    }
}
