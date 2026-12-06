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

import java.math.BigDecimal;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgTotSub;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * M12-07 (plan JBSSIF, §7.3.7): la comisión en una autofactura.
 *
 * <p>En la autofactura (iTiDE 4) no se informa la comisión (MT, F001: F025 y F026 no van con C002 = 4) y la librería
 * no la escribe. JBS-F-09 avisa que el dato cargado no llega a SIFEN, como F001a. Base: DE-20 (autofactura) y DE-01
 * (factura, leída del XML) con sus desvíos corregidos.</p>
 */
public class ComisionAutofacturaTest {

    private static final DEValidator VALIDADOR = SoporteValidacion.validador();
    private static final GenerationCtx CTX = SoporteValidacion.contexto(SoporteValidacion.configuracion(false));

    private static DocumentoElectronico conComision(String id, String comision) {
        DocumentoElectronico de = SoporteValidacion.fuentes().stream()
                .filter(f -> f.id().equals(id)).findFirst().orElseThrow().crearCorregido();
        if (de.getgTotSub() == null) {
            de.setgTotSub(new TgTotSub());
        }
        de.getgTotSub().setdComi(comision == null ? null : new BigDecimal(comision));
        return de;
    }

    @Test
    public void selfInvoiceWithCommissionWarns() {
        // Given a self-invoice (DE-20) with a commission of 110.000
        DocumentoElectronico de = conComision("DE-20/obj", "110000");
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then JBS-F-09 warns on gTotSub.dComi
        Assertions.assertEquals(1, r.find("JBS-F-09").size(), r::toString);
        ValidationError e = r.find("JBS-F-09").get(0);
        Assertions.assertEquals(Severity.WARNING, e.getSeverity());
        Assertions.assertEquals("gTotSub.dComi", e.getPath());
    }

    @Test
    public void selfInvoiceWithoutCommissionDoesNotWarn() {
        // Given a self-invoice without commission
        DocumentoElectronico de = conComision("DE-20/obj", null);
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then there is no JBS-F-09
        Assertions.assertFalse(r.contains("JBS-F-09"), r::toString);
    }

    @Test
    public void invoiceWithCommissionDoesNotWarn() {
        // Given an invoice (DE-01) with a commission of 110.000
        DocumentoElectronico de = conComision("DE-01/xml", "110000");
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then there is no JBS-F-09: outside the self-invoice the commission is written
        Assertions.assertFalse(r.contains("JBS-F-09"), r::toString);
    }
}
