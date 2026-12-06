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

import java.time.LocalDate;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCompPub;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * I7-12 e I12-04 (plan JBSSIF, §7.3.7): los mensajes de GED003 y E025, corregidos según las notas técnicas.
 *
 * <p>GED003 (4253, NT 019): pasados los 45 días SIFEN <b>rechaza</b> el desconocimiento; la regla sigue como aviso,
 * como todas las de plazo con reloj. E025 (1402, n.º 80 del MT): la fecha del código de contratación «no puede ser
 * superior» a la de emisión, así que la misma fecha se acepta. Base de E025: DE-15 (B2G con {@code gCompPub}).</p>
 */
public class MensajesNotasTecnicasTest {

    private static final DEValidator VALIDADOR = SoporteValidacion.validador();
    private static final GenerationCtx CTX = SoporteValidacion.contexto(SoporteValidacion.configuracion(false));

    private static String mensaje(String codigo) {
        return RuleCatalog.byCode(codigo).orElseThrow().message();
    }

    @Test
    public void ged003SaysRejected() {
        // Given the GED003 rule
        ValidationRule regla = RuleCatalog.byCode("GED003").orElseThrow();
        // Then its message says SIFEN rejects the disavowal, and it stays a warning
        Assertions.assertEquals("Pasaron más de 45 días desde la emisión: SIFEN rechaza el desconocimiento (4253).", mensaje("GED003"));
        Assertions.assertEquals(Severity.WARNING, regla.getSeverity());
    }

    @Test
    public void e025SaysNotLater() {
        // Then the E025 message says «no puede ser posterior», as the MT does
        Assertions.assertEquals("La fecha del código de contratación no puede ser posterior a la fecha de emisión.", mensaje("E025"));
    }

    @Test
    public void e025SameDateIsAccepted() {
        // Given DE-15 with the contract code date equal to the issue date
        DocumentoElectronico de = SoporteValidacion.fuentes().stream()
                .filter(f -> f.id().equals("DE-15/obj")).findFirst().orElseThrow().crearCorregido();
        TgCompPub compra = de.getgDtipDE().getgCamFE().getgCompPub();
        LocalDate emision = de.getgDatGralOpe().getdFeEmiDE().toLocalDate();
        compra.setdFeCodCont(emision);
        // When it is validated
        ValidationResult mismaFecha = VALIDADOR.validate(de, CTX);
        // Then E025 is not reported; one day later it is
        Assertions.assertFalse(mismaFecha.contains("E025"), mismaFecha::toString);
        compra.setdFeCodCont(emision.plusDays(1));
        ValidationResult posterior = VALIDADOR.validate(de, CTX);
        Assertions.assertTrue(posterior.contains("E025"), posterior::toString);
    }
}
