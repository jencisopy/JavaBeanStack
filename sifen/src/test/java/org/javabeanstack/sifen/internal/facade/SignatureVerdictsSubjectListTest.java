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

import java.util.ArrayList;
import java.util.List;
import org.javabeanstack.sifen.core.beans.ValidezFirmaDigital;
import org.javabeanstack.sifen.core.beans.ValidezFirmaDigital.SujetoCertificado;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.internal.cert.CertificateSubjects.CertificateSubject;
import org.javabeanstack.sifen.internal.signature.FirmaEnMemoria;
import org.javabeanstack.sifen.internal.signature.SignatureResult;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * La lista de sujetos del {@link ValidezFirmaDigital} que arma {@link SignatureVerdicts} es un {@code ArrayList} nuevo
 * en cada veredicto (plan JBSSIF, §7.2.6, M7-64): quien lo recibe puede agregar o quitar sujetos, y dos veredictos no
 * comparten la lista ni la del {@link SignatureResult}, que es inmutable.
 *
 * <p>Cubre las tres ramas de {@link SignatureVerdicts#of(SignatureResult)} (con código, válida e inválida con motivo) y
 * la verificación completa por {@link SignatureVerdicts#verify(String, String)}, con un XML firmado en memoria con el
 * autofirmado del módulo ({@link FirmaEnMemoria}). Los sujetos armados a mano son ficticios. No imprime ningún
 * sujeto: compara cantidades e identidades.</p>
 */
public class SignatureVerdictsSubjectListTest {

    /** Dos sujetos ficticios, como los entrega el verificador. */
    private static List<CertificateSubject> sujetosFicticios() {
        return List.of(new CertificateSubject("RUC80654321-3", "TITULAR FICTICIO"),
                new CertificateSubject("RUC80123456-5", "OTRO TITULAR FICTICIO"));
    }

    /**
     * Comprueba sobre dos veredictos del mismo origen que cada lista es propia, un {@code ArrayList} y modificable, y
     * que modificar una no cambia la otra.
     */
    private static void listasPropiasYModificables(ValidezFirmaDigital a, ValidezFirmaDigital b, int cantidad) {
        List<SujetoCertificado> la = a.getSujetosCertificado();
        List<SujetoCertificado> lb = b.getSujetosCertificado();
        Assertions.assertNotNull(la);
        Assertions.assertNotNull(lb);
        Assertions.assertNotSame(la, lb);
        Assertions.assertEquals(ArrayList.class, la.getClass());
        Assertions.assertEquals(ArrayList.class, lb.getClass());
        Assertions.assertEquals(cantidad, la.size());
        Assertions.assertEquals(cantidad, lb.size());

        la.add(SujetoCertificado.create(null, "AGREGADO"));
        Assertions.assertEquals(cantidad + 1, la.size());
        Assertions.assertEquals(cantidad, lb.size());

        la.remove(0);
        la.remove(0);
        Assertions.assertEquals(cantidad - 1, la.size());
        Assertions.assertEquals(cantidad, lb.size());

        lb.clear();
        Assertions.assertTrue(lb.isEmpty());
        Assertions.assertEquals(cantidad - 1, la.size());
    }

    @Test
    public void verdictWithCodeGetsItsOwnModifiableSubjectList() {
        // Given
        SignatureResult r = new SignatureResult(false, ErrorCode.JBS_FIRMA_05.message(), ErrorCode.JBS_FIRMA_05,
                sujetosFicticios());

        // When
        ValidezFirmaDigital a = SignatureVerdicts.of(r);
        ValidezFirmaDigital b = SignatureVerdicts.of(r);

        // Then
        Assertions.assertEquals("JBS-FIRMA-05", a.getCode());
        Assertions.assertFalse(a.isValido());
        listasPropiasYModificables(a, b, 2);
        Assertions.assertEquals(2, r.subjects().size());
    }

    @Test
    public void validVerdictGetsItsOwnModifiableSubjectList() {
        // Given
        SignatureResult r = new SignatureResult(true, null, null, sujetosFicticios());

        // When
        ValidezFirmaDigital a = SignatureVerdicts.of(r);
        ValidezFirmaDigital b = SignatureVerdicts.of(r);

        // Then
        Assertions.assertTrue(a.isValido());
        Assertions.assertNull(a.getCode());
        listasPropiasYModificables(a, b, 2);
        Assertions.assertEquals(2, r.subjects().size());
    }

    @Test
    public void invalidVerdictWithReasonGetsItsOwnModifiableSubjectList() {
        // Given
        SignatureResult r = new SignatureResult(false, "motivo de prueba", null, sujetosFicticios());

        // When
        ValidezFirmaDigital a = SignatureVerdicts.of(r);
        ValidezFirmaDigital b = SignatureVerdicts.of(r);

        // Then
        Assertions.assertFalse(a.isValido());
        Assertions.assertEquals("motivo de prueba", a.getMotivoInvalidez());
        Assertions.assertNull(a.getCode());
        listasPropiasYModificables(a, b, 2);
        Assertions.assertEquals(2, r.subjects().size());
    }

    @Test
    public void verifiedVerdictsOfTheSameXmlDoNotShareTheSubjectList() throws Exception {
        // Given
        String xml = FirmaEnMemoria.texto(FirmaEnMemoria.firmado());

        // When
        ValidezFirmaDigital a = SignatureVerdicts.verify(xml, "XML");
        ValidezFirmaDigital b = SignatureVerdicts.verify(xml, "XML");

        // Then
        Assertions.assertTrue(a.isValido());
        Assertions.assertTrue(b.isValido());
        int cantidad = a.getSujetosCertificado().size();
        Assertions.assertTrue(cantidad >= 1, "el autofirmado trae al menos el sujeto principal");
        listasPropiasYModificables(a, b, cantidad);
    }
}
