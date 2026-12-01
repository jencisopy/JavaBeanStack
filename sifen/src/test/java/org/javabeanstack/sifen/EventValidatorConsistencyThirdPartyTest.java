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
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Un {@code EventValidator} armado por un tercero con un grupo propio que delega en las reglas públicas del
 * certificado (plan JBSSIF, §7.2.5, E7-08): las reglas se evalúan con el almacén de la configuración del contexto y
 * no terminan en {@code JBS-VAL-00}.
 *
 * <p>Cubre las dos entradas de {@code EventValidator} que corren grupos: la de un evento suelto
 * ({@code validate(TrGesEve, GenerationCtx)}) y la de un envío ({@code validate(EventosDE, GenerationCtx)}), cuyas
 * rutas llevan el prefijo {@code rGesEve[i]}. Dos delegaciones:</p>
 * <ul>
 * <li>en {@code ConfigRuleSets.DE_CONSISTENCY.get(0)} ({@code JBS-CERT-11}), con un DE de otro RUC y con el del
 * certificado;</li>
 * <li>en {@code ConfigRuleSets.STANDARD.get(1)} (las {@code JBS-CERT-*} de configuración), con una configuración cuyo
 * certificado no carga porque la ruta no existe, como la de {@code ConnectionProbeTest}.</li>
 * </ul>
 *
 * <p>Está fuera de {@code core.validation} a propósito: usa solo la API pública, como un tercero. El certificado es el
 * autofirmado del módulo, por {@link FixturesSifen#configuracion()}; los RUC son los ficticios de los fixtures
 * ({@code 80123456-5}, el del certificado, y {@code 80654321-3}, otro). No escribe en el almacén: lo lee el
 * validador.</p>
 */
public class EventValidatorConsistencyThirdPartyTest {
    /** Ruta de un certificado que no existe: ninguna carga lee un archivo. */
    private static final String PFX_INEXISTENTE = "/no/existe/empresa.pfx";

    /** Grupo de eventos de un tercero que delega en la coherencia del DE con el certificado. */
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

    /** Grupo de eventos de un tercero que delega en las reglas del certificado de la configuración. */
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

    private static DocumentoElectronico deConEmisor(String ruc, String dv) {
        DocumentoElectronico de = CasosDePrueba.documentos().get(4).construir();
        de.getgDatGralOpe().getgEmis().setdRucEm(ruc);
        de.getgDatGralOpe().getgEmis().setdDVEmi(dv);
        return de;
    }

    private static EventosDE envio() {
        return CasosDePrueba.eventos().get(0).construir();
    }

    private static TrGesEve eventoSuelto() {
        return envio().getrGesEveList().get(0);
    }

    private static SifenConfig configuracionQueNoCarga() {
        SifenConfig cfg = FixturesSifen.configuracion();
        cfg.setClientCertificate(PFX_INEXISTENTE);
        return cfg;
    }

    /** Código, ruta y severidad de cada incumplimiento, en orden. */
    private static List<String> resumen(ValidationResult r) {
        return r.getAll().stream().map(e -> e.getCode() + "|" + e.getPath() + "|" + e.getSeverity())
                .collect(Collectors.toList());
    }

    private static void assertCert11(ValidationResult r, String ruta) {
        Assertions.assertFalse(r.contains("JBS-VAL-00"), r::toString);
        Assertions.assertEquals(List.of("JBS-CERT-11|" + ruta + "|ERROR"), resumen(r), r::toString);
        Assertions.assertTrue(r.find("JBS-CERT-11").get(0).getMessage().contains("RUC del certificado: 80123456-5"),
                r::toString);
        Assertions.assertFalse(r.isValid(), r::toString);
    }

    private static void assertNothing(ValidationResult r) {
        Assertions.assertFalse(r.contains("JBS-VAL-00"), r::toString);
        Assertions.assertTrue(r.isEmpty(), r::toString);
    }

    private static void assertCert01(ValidationResult r, String ruta) {
        Assertions.assertFalse(r.contains("JBS-VAL-00"), r::toString);
        Assertions.assertEquals(List.of("JBS-CERT-01|" + ruta + "|ERROR"), resumen(r), r::toString);
        Assertions.assertTrue(r.find("JBS-CERT-01").get(0).getMessage().contains(PFX_INEXISTENTE), r::toString);
        Assertions.assertFalse(r.isValid(), r::toString);
    }

    @Test
    public void batchDelegatingToDeConsistencyWithAnotherIssuerRucReportsCert11NotVal00() {
        // Given a third-party event group that delegates to DE_CONSISTENCY, and a DE whose issuer is not the
        // certificate's
        EventValidator v = delegaEnCoherenciaDelDE(deConEmisor("80654321", "3"));
        // When the whole batch is validated
        ValidationResult r = v.validate(envio(), FixturesSifen.contexto(FixturesSifen.configuracion()));
        // Then the rule is evaluated: JBS-CERT-11 under the event prefix, never JBS-VAL-00
        assertCert11(r, "rGesEve[0].gDatGralOpe.gEmis.dRucEm");
    }

    @Test
    public void batchDelegatingToDeConsistencyWithCertificateIssuerRucReportsNothing() {
        // Given the same group and a DE whose issuer is the certificate's RUC
        EventValidator v = delegaEnCoherenciaDelDE(deConEmisor(CasosDePrueba.RUC_EMISOR, CasosDePrueba.DV_EMISOR));
        // When the whole batch is validated
        ValidationResult r = v.validate(envio(), FixturesSifen.contexto(FixturesSifen.configuracion()));
        // Then nothing is reported
        assertNothing(r);
    }

    @Test
    public void singleEventDelegatingToDeConsistencyWithAnotherIssuerRucReportsCert11NotVal00() {
        // Given a third-party event group that delegates to DE_CONSISTENCY, and a DE whose issuer is not the
        // certificate's
        EventValidator v = delegaEnCoherenciaDelDE(deConEmisor("80654321", "3"));
        // When a single event is validated
        ValidationResult r = v.validate(eventoSuelto(), FixturesSifen.contexto(FixturesSifen.configuracion()));
        // Then the rule is evaluated: JBS-CERT-11 without prefix, never JBS-VAL-00
        assertCert11(r, "gDatGralOpe.gEmis.dRucEm");
    }

    @Test
    public void singleEventDelegatingToDeConsistencyWithCertificateIssuerRucReportsNothing() {
        // Given the same group and a DE whose issuer is the certificate's RUC
        EventValidator v = delegaEnCoherenciaDelDE(deConEmisor(CasosDePrueba.RUC_EMISOR, CasosDePrueba.DV_EMISOR));
        // When a single event is validated
        ValidationResult r = v.validate(eventoSuelto(), FixturesSifen.contexto(FixturesSifen.configuracion()));
        // Then nothing is reported
        assertNothing(r);
    }

    @Test
    public void batchDelegatingToCertificateRulesWithCertificateThatDoesNotLoadReportsCert01() {
        // Given a third-party event group that delegates to the certificate rules, and a certificate path that does
        // not exist
        EventValidator v = delegaEnReglasDelCertificado();
        // When the whole batch is validated
        ValidationResult r = v.validate(envio(), FixturesSifen.contexto(configuracionQueNoCarga()));
        // Then the certificate rules report JBS-CERT-01 under the event prefix
        assertCert01(r, "rGesEve[0].sifenConfig.certificadoCliente");
    }

    @Test
    public void singleEventDelegatingToCertificateRulesWithCertificateThatDoesNotLoadReportsCert01() {
        // Given the same group and a certificate path that does not exist
        EventValidator v = delegaEnReglasDelCertificado();
        // When a single event is validated
        ValidationResult r = v.validate(eventoSuelto(), FixturesSifen.contexto(configuracionQueNoCarga()));
        // Then the certificate rules report JBS-CERT-01 without prefix
        assertCert01(r, "sifenConfig.certificadoCliente");
    }
}
