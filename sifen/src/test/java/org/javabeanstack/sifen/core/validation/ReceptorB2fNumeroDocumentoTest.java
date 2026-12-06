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
package org.javabeanstack.sifen.core.validation;

import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.casos.BateriaIdentificacion;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * I7-07 (plan JBSSIF, §7.3.7; decisión del usuario ESC-82, alternativa (b)): el número de documento del receptor
 * extranjero (B2F).
 *
 * <p>La NT 023 quitó la excepción de B2F de D210 (1314). D210 no cambia: SIFEN-test aprobó un B2F con el «0» que
 * escribe la librería (I3-39, golden DE-24). El aviso propio JBS-D-63 deja visible que el número falta.</p>
 */
public class ReceptorB2fNumeroDocumentoTest {

    private static final DEValidator VALIDADOR = SoporteValidacion.validador();
    private static final GenerationCtx CTX = SoporteValidacion.contexto(SoporteValidacion.configuracion(false));

    private static DocumentoElectronico combinacion(String id) {
        return BateriaIdentificacion.combinaciones().stream()
                .filter(c -> c.id().equals(id)).findFirst().orElseThrow().construir();
    }

    @Test
    public void b2fWithTypeAndNoNumberWarns() {
        // Given the golden DE-24: B2F, passport, no document number
        DocumentoElectronico de = SoporteValidacion.fuentes().stream()
                .filter(f -> f.id().equals("DE-24/obj")).findFirst().orElseThrow().crear();
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then JBS-D-63 warns on dNumIDRec and nothing rejects it
        Assertions.assertEquals(1, r.find("JBS-D-63").size(), r::toString);
        ValidationError e = r.find("JBS-D-63").get(0);
        Assertions.assertEquals(Severity.WARNING, e.getSeverity());
        Assertions.assertEquals("gDatGralOpe.gDatRec.dNumIDRec", e.getPath());
        Assertions.assertFalse(r.contains("D210"), r::toString);
        Assertions.assertTrue(r.isValid(), r::toString);
    }

    @Test
    public void b2fWithNumberDoesNotWarn() {
        // Given a B2F receiver with a passport number (ID-F02)
        DocumentoElectronico de = combinacion("ID-F02");
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then there is no JBS-D-63 and no D210
        Assertions.assertFalse(r.contains("JBS-D-63"), r::toString);
        Assertions.assertFalse(r.contains("D210"), r::toString);
    }

    @Test
    public void b2cWithoutNumberKeepsD210() {
        // Given a B2C receiver with an identity card and no number (ID-N08)
        DocumentoElectronico de = combinacion("ID-N08");
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then D210 keeps rejecting it, and JBS-D-63 (B2F only) is not reported
        Assertions.assertTrue(r.contains("D210"), r::toString);
        Assertions.assertEquals(Severity.ERROR, r.find("D210").get(0).getSeverity());
        Assertions.assertFalse(r.contains("JBS-D-63"), r::toString);
    }
}
