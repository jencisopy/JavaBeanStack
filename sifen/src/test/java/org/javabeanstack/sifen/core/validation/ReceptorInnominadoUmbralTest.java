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
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.casos.BateriaIdentificacion;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * I7-06 (plan JBSSIF, §7.3.7): el umbral del receptor innominado (D208c, 1321).
 *
 * <p>La NT 021 y la NT 024 piden identificar al receptor cuando el total <b>supera</b> los 7.000.000 Gs (en rojo,
 * borrados, el «o igual» y la excepción de muestras médicas). SIFEN-test aprobó una factura innominada de 7.000.000
 * exactos (I3-38). Base: la combinación ID-I03 de {@link BateriaIdentificacion} (B2C innominado, un ítem, PYG).</p>
 */
public class ReceptorInnominadoUmbralTest {

    private static final String RUTA = "gDatGralOpe.gDatRec.iTipIDRec";

    private static final DEValidator VALIDADOR = SoporteValidacion.validador();
    private static final GenerationCtx CTX = SoporteValidacion.contexto(SoporteValidacion.configuracion(false));

    /** Innominado PYG con un solo ítem de {@code precio} guaraníes. */
    private static DocumentoElectronico innominadoPor(String precio) {
        DocumentoElectronico de = BateriaIdentificacion.combinaciones().stream()
                .filter(c -> c.id().equals("ID-I03")).findFirst().orElseThrow().construir();
        de.getgDtipDE().getgCamItemList().get(0).getgValorItem().setdPUniProSer(new BigDecimal(precio));
        de.getgDtipDE().getgCamItemList().get(0).setdCantProSer(BigDecimal.ONE);
        return de;
    }

    private static void assertD208c(ValidationResult r) {
        Assertions.assertEquals(1, r.find("D208c").size(), r::toString);
        ValidationError e = r.find("D208c").get(0);
        Assertions.assertEquals(Severity.ERROR, e.getSeverity());
        Assertions.assertEquals(RUTA, e.getPath());
        Assertions.assertEquals("1321", e.getSifenResponseCode());
    }

    @Test
    public void exactlySevenMillionIsAccepted() {
        // Given an unnamed receiver with a total of exactly 7.000.000 Gs
        DocumentoElectronico de = innominadoPor("7000000");
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then D208c is not reported: the threshold is «greater than»
        Assertions.assertFalse(r.contains("D208c"), r::toString);
    }

    @Test
    public void overSevenMillionIsRejected() {
        // Given an unnamed receiver with a total of 7.000.001 Gs
        DocumentoElectronico de = innominadoPor("7000001");
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then D208c rejects it
        assertD208c(r);
    }

    @Test
    public void medicalSamplesOverThresholdAreRejected() {
        // Given medical samples (iTipTra 13) to an unnamed receiver for 8.000.000 Gs
        DocumentoElectronico de = innominadoPor("8000000");
        de.getgDatGralOpe().getgOpeCom().setiTipTra(TTipTra.MUESTRAS_MEDICAS);
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then D208c rejects it as well: the NT removed the medical samples exception
        assertD208c(r);
    }
}
