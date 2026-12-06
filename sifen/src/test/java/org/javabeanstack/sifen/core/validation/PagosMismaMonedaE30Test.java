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
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.casos.CasosFase12;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * M12-02 (plan JBSSIF, §7.3.7): JBS-E-30 (aviso) en la moneda de la operación.
 *
 * <p>Con todos los pagos en la moneda de la operación, distinta de PYG, la suma se compara con el total (contado) o
 * con la entrega (crédito) en esa moneda, sin convertir, con una tolerancia de 0,50 de la moneda. En los demás casos
 * la comparación sigue siendo en guaraníes. Base: DE-53 (BRL, cambio por ítem, un pago en BRL por el total) y DE-46
 * (PYG, cuatro medios) de {@link CasosFase12}.</p>
 */
public class PagosMismaMonedaE30Test {

    private static final DEValidator VALIDADOR = SoporteValidacion.validador();
    private static final GenerationCtx CTX = SoporteValidacion.contexto(SoporteValidacion.configuracion(false));

    private static DocumentoElectronico caso(String id) {
        return CasosFase12.todos().get(id).get();
    }

    private static TgPaConEIni primerPago(DocumentoElectronico de) {
        return de.getgDtipDE().getgCamCond().getgPaConEIniList().get(0);
    }

    @Test
    public void de53xExactPaymentInOperationCurrencyDoesNotWarn() {
        // Given DE-53 paid in BRL for the exact total, with a payment exchange rate that does not match the items'
        DocumentoElectronico de = caso("DE-53");
        primerPago(de).setdTiCamTiPag(new BigDecimal("1300.00"));
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then JBS-E-30 does not warn: the payment adds up in the operation currency
        Assertions.assertFalse(r.contains("JBS-E-30"), r::toString);
    }

    @Test
    public void paymentsThatDoNotAddUpWarn() {
        // Given DE-53 paid in BRL for less than the total
        DocumentoElectronico de = caso("DE-53");
        primerPago(de).setdMonTiPag(new BigDecimal("300.00"));
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then JBS-E-30 warns
        Assertions.assertTrue(r.contains("JBS-E-30"), r::toString);
        Assertions.assertEquals(Severity.WARNING, r.find("JBS-E-30").get(0).getSeverity());
    }

    @Test
    public void guaraniOperationIsUnchanged() {
        // Given a PYG operation whose payments add up (DE-46) and the same with one payment changed (DE-46x)
        ValidationResult suman = VALIDADOR.validate(caso("DE-46"), CTX);
        ValidationResult noSuman = VALIDADOR.validate(caso("DE-46x"), CTX);
        // Then the comparison in guaraníes gives the same as before
        Assertions.assertFalse(suman.contains("JBS-E-30"), suman::toString);
        Assertions.assertTrue(noSuman.contains("JBS-E-30"), noSuman::toString);
    }
}
