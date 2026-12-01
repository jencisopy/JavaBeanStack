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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.beans.EventosDE;
import org.javabeanstack.sifen.core.fields.request.event.TrGesEve;
import org.javabeanstack.sifen.core.validation.EventValidator;
import org.javabeanstack.sifen.core.validation.GroupValidator;
import org.javabeanstack.sifen.core.validation.ValidationContext;
import org.javabeanstack.sifen.core.validation.ValidationResult;
import org.javabeanstack.sifen.core.validation.ValidationRule;
import org.javabeanstack.sifen.core.validation.rules.config.ConfigRuleSets;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * La entrada de cuatro argumentos de {@code EventValidator}
 * ({@code validate(EventosDE, GenerationCtx, LocalDateTime, String)}), llamada directamente, con un grupo de un tercero
 * que delega en las reglas públicas del certificado: las reglas se evalúan con el almacén de la configuración del
 * contexto y no terminan en {@code JBS-VAL-00}, y el resultado es el mismo que con la entrada de dos argumentos.
 *
 * <p>Los mismos grupos que {@link EventValidatorConsistencyThirdPartyTest}: uno delega en
 * {@code ConfigRuleSets.DE_CONSISTENCY.get(0)} ({@code JBS-CERT-11}), con un DE de otro RUC; el otro en
 * {@code ConfigRuleSets.STANDARD.get(1)}, con un certificado que no carga porque la ruta no existe. Usa solo la API
 * pública, como un tercero. La fecha de firma y el {@code Id} supuestos no los lee ningún grupo de la prueba.</p>
 */
public class EventValidatorDefaultsEntryThirdPartyTest {
    /** Ruta de un certificado que no existe: ninguna carga lee un archivo. */
    private static final String PFX_INEXISTENTE = "/no/existe/empresa.pfx";
    private static final LocalDateTime FECHA_SUPUESTA = LocalDateTime.of(2026, 11, 23, 10, 0, 5);
    private static final String ID_SUPUESTO = "1";

    private static EventValidator delegaEnCoherenciaDelDE(DocumentoElectronico de) {
        GroupValidator<TrGesEve> grupo = new GroupValidator<>() {
            @Override
            public String getName() {
                return "tercero-coherencia-DE";
            }

            @Override
            public Set<ValidationRule> getRules() {
                return ConfigRuleSets.DE_CONSISTENCY.get(0).getRules();
            }

            @Override
            public void validate(TrGesEve evento, ValidationContext ctx) {
                ConfigRuleSets.DE_CONSISTENCY.get(0).validate(de, ctx);
            }
        };
        return EventValidator.builder().register(grupo).build();
    }

    private static EventValidator delegaEnReglasDelCertificado() {
        GroupValidator<TrGesEve> grupo = new GroupValidator<>() {
            @Override
            public String getName() {
                return "tercero-certificado";
            }

            @Override
            public Set<ValidationRule> getRules() {
                return ConfigRuleSets.STANDARD.get(1).getRules();
            }

            @Override
            public void validate(TrGesEve evento, ValidationContext ctx) {
                ConfigRuleSets.STANDARD.get(1).validate(ctx.getSifenConfig(), ctx);
            }
        };
        return EventValidator.builder().register(grupo).build();
    }

    private static EventosDE envio() {
        return CasosDePrueba.eventos().get(0).construir();
    }

    /** Código, ruta y severidad de cada incumplimiento, en orden. */
    private static List<String> resumen(ValidationResult r) {
        return r.getAll().stream().map(e -> e.getCode() + "|" + e.getPath() + "|" + e.getSeverity())
                .collect(Collectors.toList());
    }

    @Test
    public void batchWithDefaultsDelegatingToDeConsistencyWithAnotherIssuerRucReportsCert11NotVal00() {
        // Given a third-party event group that delegates to DE_CONSISTENCY and a DE from another issuer
        DocumentoElectronico de = CasosDePrueba.documentos().get(4).construir();
        de.getgDatGralOpe().getgEmis().setdRucEm("80654321");
        de.getgDatGralOpe().getgEmis().setdDVEmi("3");
        EventValidator v = delegaEnCoherenciaDelDE(de);
        GenerationCtx ctx = FixturesSifen.contexto(FixturesSifen.configuracion());
        // When the whole batch is validated through the four-argument entry
        ValidationResult r = v.validate(envio(), ctx, FECHA_SUPUESTA, ID_SUPUESTO);
        // Then JBS-CERT-11 under the event prefix, never JBS-VAL-00, as with the two-argument entry
        Assertions.assertFalse(r.contains("JBS-VAL-00"), r::toString);
        Assertions.assertEquals(List.of("JBS-CERT-11|rGesEve[0].gDatGralOpe.gEmis.dRucEm|ERROR"), resumen(r),
                r::toString);
        Assertions.assertTrue(r.find("JBS-CERT-11").get(0).getMessage().contains("RUC del certificado: 80123456-5"),
                r::toString);
        Assertions.assertFalse(r.isValid(), r::toString);
        Assertions.assertEquals(resumen(v.validate(envio(), ctx)), resumen(r));
    }

    @Test
    public void batchWithDefaultsDelegatingToCertificateRulesWithCertificateThatDoesNotLoadReportsCert01() {
        // Given a third-party event group that delegates to the certificate rules and a missing certificate path
        SifenConfig cfg = FixturesSifen.configuracion();
        cfg.setClientCertificate(PFX_INEXISTENTE);
        EventValidator v = delegaEnReglasDelCertificado();
        GenerationCtx ctx = FixturesSifen.contexto(cfg);
        // When the whole batch is validated through the four-argument entry
        ValidationResult r = v.validate(envio(), ctx, FECHA_SUPUESTA, ID_SUPUESTO);
        // Then the certificate rules report JBS-CERT-01 under the event prefix, as with the two-argument entry
        Assertions.assertFalse(r.contains("JBS-VAL-00"), r::toString);
        Assertions.assertEquals(List.of("JBS-CERT-01|rGesEve[0].sifenConfig.certificadoCliente|ERROR"), resumen(r),
                r::toString);
        Assertions.assertTrue(r.find("JBS-CERT-01").get(0).getMessage().contains(PFX_INEXISTENTE), r::toString);
        Assertions.assertFalse(r.isValid(), r::toString);
        Assertions.assertEquals(resumen(v.validate(envio(), ctx)), resumen(r));
    }
}
