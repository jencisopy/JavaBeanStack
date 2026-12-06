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
import org.javabeanstack.sifen.core.fields.request.de.TgCamTrans;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * I7-09 (plan JBSSIF, §7.3.7): el domicilio fiscal del transportista y la dirección del chofer son obligatorios.
 *
 * <p>La NT 010 (apartado 1.5) los pasó a 1-1 («Obligatorio por RG N° 41/2014») y el XSD vigente los declara con
 * {@code minOccurs} 1: sin ellos SIFEN responde 0160. JBS-E-186 y JBS-E-187 los exigen con el mismo código que su
 * largo, como JBS-E-181. Base: DE-23 (nota de remisión con transporte) con sus desvíos corregidos.</p>
 */
public class TransportistaDomicilioTest {

    private static final DEValidator VALIDADOR = SoporteValidacion.validador();
    private static final GenerationCtx CTX = SoporteValidacion.contexto(SoporteValidacion.configuracion(false));

    private static DocumentoElectronico de23() {
        return SoporteValidacion.fuentes().stream()
                .filter(f -> f.id().equals("DE-23/obj")).findFirst().orElseThrow().crearCorregido();
    }

    private static TgCamTrans transportista(DocumentoElectronico de) {
        return de.getgDtipDE().getgTransp().getgCamTrans();
    }

    private static void assertError(ValidationResult r, String codigo, String campo) {
        Assertions.assertEquals(1, r.find(codigo).size(), r::toString);
        ValidationError e = r.find(codigo).get(0);
        Assertions.assertEquals(Severity.ERROR, e.getSeverity());
        Assertions.assertEquals("gDtipDE.gTransp.gCamTrans." + campo, e.getPath());
    }

    @Test
    public void missingFiscalAddressIsRejected() {
        // Given DE-23 without the carrier's fiscal address
        DocumentoElectronico de = de23();
        transportista(de).setdDomFisc(null);
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then JBS-E-186 rejects it
        assertError(r, "JBS-E-186", "dDomFisc");
    }

    @Test
    public void missingDriverAddressIsRejected() {
        // Given DE-23 without the driver's address
        DocumentoElectronico de = de23();
        transportista(de).setdDirChof(null);
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then JBS-E-187 rejects it
        assertError(r, "JBS-E-187", "dDirChof");
    }

    @Test
    public void de23WithBothIsAccepted() {
        // Given DE-23 with both addresses
        DocumentoElectronico de = de23();
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then there are no errors
        Assertions.assertTrue(r.getErrors().isEmpty(), r::toString);
    }
}
