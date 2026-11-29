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
package org.javabeanstack.sifen;

import java.util.List;
import java.util.stream.Collectors;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.validation.DEValidator;
import org.javabeanstack.sifen.core.validation.ValidationResult;
import org.javabeanstack.sifen.core.validation.rules.config.ConfigRuleSets;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Un {@code DEValidator} armado por un tercero con el conjunto público {@code ConfigRuleSets.DE_CONSISTENCY}
 * (plan JBSSIF, §7.2.5, E7-06): {@code JBS-CERT-11} se evalúa igual que en {@code 42d7771f}, con el almacén
 * compartido, y no termina en {@code JBS-VAL-00}.
 *
 * <p>Está fuera de {@code core.validation} a propósito: usa solo la API pública, como un tercero. El certificado es
 * el autofirmado del módulo, por {@link FixturesSifen#configuracion()}; los RUC son los ficticios de los fixtures
 * ({@code 80123456-5}, el del certificado, y {@code 80654321-3}, otro). No toca el almacén: la carga del autofirmado
 * es determinista. El resultado esperado es el que dio {@code 42d7771f}, compilado aparte antes de la parte (2d).</p>
 */
public class DEValidatorConsistencyThirdPartyTest {
    private static final DEValidator V = DEValidator.builder().registerAll(ConfigRuleSets.DE_CONSISTENCY).build();

    private static ValidationResult validar(String ruc, String dv) {
        SifenConfig cfg = FixturesSifen.configuracion();
        DocumentoElectronico de = CasosDePrueba.documentos().get(4).construir();
        de.getgDatGralOpe().getgEmis().setdRucEm(ruc);
        de.getgDatGralOpe().getgEmis().setdDVEmi(dv);
        return V.validate(de, FixturesSifen.contexto(cfg));
    }

    /** Código, ruta y severidad de cada incumplimiento, en orden. */
    private static List<String> resumen(ValidationResult r) {
        return r.getAll().stream().map(e -> e.getCode() + "|" + e.getPath() + "|" + e.getSeverity())
                .collect(Collectors.toList());
    }

    @Test
    public void anotherIssuerRucReportsCert11NotVal00() {
        // Given a third-party DEValidator with DE_CONSISTENCY and a DE whose issuer is not the certificate's
        ValidationResult r = validar("80654321", "3");
        // Then the rule is evaluated: JBS-CERT-11, exactly as in 42d7771f, and never JBS-VAL-00
        Assertions.assertFalse(r.contains("JBS-VAL-00"), r::toString);
        Assertions.assertEquals(List.of("JBS-CERT-11|gDatGralOpe.gEmis.dRucEm|ERROR"), resumen(r), r::toString);
        Assertions.assertTrue(r.find("JBS-CERT-11").get(0).getMessage().contains("RUC del certificado: 80123456-5"),
                r::toString);
        Assertions.assertFalse(r.isValid(), r::toString);
    }

    @Test
    public void certificateIssuerRucReportsNothing() {
        // Given the same validator and a DE whose issuer is the certificate's RUC
        ValidationResult r = validar(CasosDePrueba.RUC_EMISOR, CasosDePrueba.DV_EMISOR);
        // Then nothing is reported, exactly as in 42d7771f
        Assertions.assertFalse(r.contains("JBS-VAL-00"), r::toString);
        Assertions.assertTrue(r.isEmpty(), r::toString);
    }
}
