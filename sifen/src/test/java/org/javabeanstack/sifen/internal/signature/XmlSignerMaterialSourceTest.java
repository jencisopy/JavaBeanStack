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
package org.javabeanstack.sifen.internal.signature;

import jakarta.xml.soap.SOAPElement;
import java.util.concurrent.atomic.AtomicInteger;
import javax.xml.crypto.dsig.Reference;
import javax.xml.crypto.dsig.SignedInfo;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.cert.CertificateStore;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * {@link XmlSigner#sign} pide el material a su {@link XmlSigner.MaterialSource} <b>una sola vez por firma</b> (plan
 * JBSSIF, §7.2.6, M7-64), también cuando la fuente falla: la {@link SifenException} de la fuente sale tal cual, sin
 * reintentos y sin firmar nada.
 *
 * <p>Fija el contrato de la fuente, que no depende de quién se la entregue a {@link XmlSigner#sign}. El material
 * es el del autofirmado del módulo, en un almacén propio ({@link FirmaEnMemoria#material()}).</p>
 */
public class XmlSignerMaterialSourceTest {

    /** Fuente que cuenta sus llamadas y entrega siempre el mismo material. */
    private static final class FuenteContadora implements XmlSigner.MaterialSource {
        private final CertificateStore.Material material;
        private final AtomicInteger llamadas = new AtomicInteger();

        FuenteContadora(CertificateStore.Material material) {
            this.material = material;
        }

        @Override
        public CertificateStore.Material get() {
            llamadas.incrementAndGet();
            return material;
        }
    }

    @Test
    public void signCallsMaterialSourceExactlyOnce() throws Exception {
        // Given
        FuenteContadora fuente = new FuenteContadora(FirmaEnMemoria.material());
        SOAPElement rDE = FirmaEnMemoria.rDE("80123456", "5");

        // When
        SignedInfo signedInfo = XmlSigner.sign(rDE, FirmaEnMemoria.ID, fuente);

        // Then
        Assertions.assertEquals(1, fuente.llamadas.get());
        Assertions.assertEquals(1, FirmaEnMemoria.firmas(rDE));
        Assertions.assertEquals(1, signedInfo.getReferences().size());
        Assertions.assertEquals("#" + FirmaEnMemoria.ID, ((Reference) signedInfo.getReferences().get(0)).getURI());
    }

    @Test
    public void everySignatureCallsTheMaterialSourceOnce() throws Exception {
        // Given: una fuente propia por firma y una compartida por las mismas tres firmas
        CertificateStore.Material material = FirmaEnMemoria.material();
        FuenteContadora compartida = new FuenteContadora(material);

        for (int i = 0; i < 3; i++) {
            FuenteContadora propia = new FuenteContadora(material);
            SOAPElement a = FirmaEnMemoria.rDE("80123456", "5");
            SOAPElement b = FirmaEnMemoria.rDE("80123456", "5");

            // When
            XmlSigner.sign(a, FirmaEnMemoria.ID, propia);
            XmlSigner.sign(b, FirmaEnMemoria.ID, compartida);

            // Then
            Assertions.assertEquals(1, propia.llamadas.get(), "fuente propia de la firma " + i);
            Assertions.assertEquals(i + 1, compartida.llamadas.get(), "fuente compartida tras la firma " + i);
            Assertions.assertEquals(1, FirmaEnMemoria.firmas(a));
            Assertions.assertEquals(1, FirmaEnMemoria.firmas(b));
        }
    }

    @Test
    public void materialSourceFailureIsThrownAsIsAfterASingleCallAndNothingIsSigned() throws Exception {
        // Given
        SifenException falla = SifenException.of(ErrorCode.JBS_FIRMA_03, "fuente de prueba", null);
        AtomicInteger llamadas = new AtomicInteger();
        XmlSigner.MaterialSource fuente = () -> {
            llamadas.incrementAndGet();
            throw falla;
        };
        SOAPElement rDE = FirmaEnMemoria.rDE("80123456", "5");

        // When
        SifenException e = Assertions.assertThrows(SifenException.class,
                () -> XmlSigner.sign(rDE, FirmaEnMemoria.ID, fuente));

        // Then
        Assertions.assertSame(falla, e);
        Assertions.assertEquals(1, llamadas.get());
        Assertions.assertEquals(0, FirmaEnMemoria.firmas(rDE));
    }
}
