/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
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
package org.javabeanstack.taxid;

import java.math.BigInteger;
import java.util.List;
import static org.javabeanstack.taxid.TaxIdTestSupport.assertDeduced;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias de {@link PrefixedTaxIdRule} y de la guarda de desempate
 * por verificador en {@link CountryRules#deduce} ({@code DA2}).
 *
 * @author Jorge Enciso
 */
public class PrefixedTaxIdRuleTest {

    private static TaxIdType sampleType(String country, String code, TaxIdSubject subject, TaxIdLevel level) {
        return new TaxIdType(country, code, code, subject, "", "formato de prueba", level, false, "2026-12-25");
    }

    @Test
    @DisplayName("Con prefijo y sin prefijo dan la misma forma canónica y el mismo resultado (CA1-01)")
    public void conYSinPrefijoDanMismoResultado() {
        TaxIdResult sinPrefijo = TaxIds.validate("PT", "NIF", "502757191");
        for (String variante : List.of("PT502757191", "PT 502757191", "pt-502.757.191", " PT / 502 757 191 ")) {
            TaxIdResult conPrefijo = TaxIds.validate("PT", "NIF", variante);
            assertEquals("502757191", conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("PT", "NIF", variante, "502757191"), variante);
            assertTrue(TaxIdAssessment.sameNumber("PT", null, variante, "502 757 191"), variante);
            assertTrue(TaxIdAssessment.sameNumber("PT", null, "502757191", variante), variante);
        }
    }

    @Test
    @DisplayName("El prefijo no se quita si lo que queda no tiene un largo admitido (CA1-02)")
    public void prefijoNoSeQuitaSiElRestoNoTieneLargoAdmitido() {
        assertEquals("PT12345", TaxIds.canonical("PT", "NIF", "PT 12345"));
        assertEquals("PT1234567890", TaxIds.canonical("PT", "NIF", "PT 1234567890"));
        assertEquals("PTPT502757191", TaxIds.canonical("PT", "NIF", "PTPT502757191"));
        assertEquals("ES12345", TaxIds.canonical("ES", "NIF", "ES-12345"));
        assertEquals(TaxIdCause.LENGTH, TaxIds.validate("ES", "NIF", "ES-12345").cause());

        //Un número válido sin prefijo que empieza con las letras del prefijo no se recorta
        assertEquals("FR123456789", TaxIds.canonical("FR", "VAT", "FR123456789"));
        assertEquals("FR123456789", TaxIds.canonical("FR", "VAT", "FR FR 123 456 789"));
        assertEquals(TaxIdStatus.VALID, TaxIds.validate("FR", "VAT", "FR123456789").status());
        assertEquals(TaxIdStatus.VALID, TaxIds.validate("FR", "VAT", "FR FR 123 456 789").status());
    }

    @Test
    @DisplayName("Múltiples prefijos y largos no contiguos")
    public void multiplesPrefijosYLargosNoContiguos() {
        PrefixedTaxIdRule grecia = new PrefixedTaxIdRule(
                sampleType("GR", "AFM", TaxIdSubject.ANY, TaxIdLevel.STRUCTURE),
                List.of("EL", "GR"), TaxIdRule.DIGITS, 9);
        assertEquals("123456789", grecia.normalize("EL 123456789"));
        assertEquals("123456789", grecia.normalize("gr-123.456.789"));
        assertEquals("123456789", grecia.normalize("123456789"));
        assertEquals("EL12345678", grecia.normalize("EL12345678"));
        assertEquals(TaxIdStatus.VALID, grecia.validate("EL123456789").status());
        assertEquals(TaxIdStatus.VALID, grecia.validate("GR123456789").status());

        PrefixedTaxIdRule reinoUnido = new PrefixedTaxIdRule(
                sampleType("GB", "VAT", TaxIdSubject.ANY, TaxIdLevel.STRUCTURE),
                List.of("GB", "XI"), TaxIdRule.DIGITS_AND_LETTERS, 5, 12) {
            @Override
            boolean isAllowedLength(int length) {
                return length == 5 || length == 9 || length == 12;
            }
        };
        assertEquals("GD001", reinoUnido.normalize("GB GD001"));
        assertEquals("434031494", reinoUnido.normalize("XI 434 0314 94"));
        assertEquals("434031494001", reinoUnido.normalize("GB 434 0314 94 001"));
        //Resto de 7 caracteres (entre 5 y 12, pero no admitido): no quita el prefijo ni pasa LENGTH
        assertEquals("GB1234567", reinoUnido.normalize("GB1234567"));
        assertEquals(TaxIdCause.LENGTH, reinoUnido.validate("1234567").cause());
        assertEquals(TaxIdCause.LENGTH, reinoUnido.validate("XI12345678").cause());
    }

    @Test
    @DisplayName("Prefijos y sufijos opcionales: Suiza y Noruega")
    public void prefijosYSufijosOpcionales() {
        PrefixedTaxIdRule suiza = new PrefixedTaxIdRule(
                sampleType("CH", "UID", TaxIdSubject.ANY, TaxIdLevel.STRUCTURE),
                "CHE", List.of("MWST", "TVA", "IVA"), TaxIdRule.DIGITS, 9);
        for (String variante : List.of(
                "CHE-999.999.999 MWST",
                "che 999 999 999 tva",
                "CHE999999999IVA",
                "CHE-999.999.999",
                "999.999.999 MWST",
                "999999999")) {
            assertEquals("999999999", suiza.normalize(variante), variante);
            assertEquals(TaxIdStatus.VALID, suiza.validate(variante).status(), variante);
        }
        assertEquals("12345MWST", suiza.normalize("12345 MWST"));
        assertEquals("CHE12345MWST", suiza.normalize("CHE-12345 MWST"));
        assertEquals("CHE123456MWST", suiza.normalize("CHE-123456 MWST"));
        assertEquals("CHE1234567MWST", suiza.normalize("CHE-1234567 MWST"));
        assertEquals("CHE999999999MWSTMWST", suiza.normalize("CHE-999.999.999 MWST MWST"));
        assertEquals(TaxIdCause.CHARSET, suiza.validate("12345 MWST").cause());
        assertEquals(TaxIdCause.CHARSET, suiza.validate("CHE-12345 MWST").cause());
        assertEquals(TaxIdCause.CHARSET, suiza.validate("CHE-123456 MWST").cause());

        PrefixedTaxIdRule noruega = new PrefixedTaxIdRule(
                sampleType("NO", "ORGNR", TaxIdSubject.ANY, TaxIdLevel.STRUCTURE),
                "NO", List.of("MVA"), TaxIdRule.DIGITS, 9);
        assertEquals("999999999", noruega.normalize("NO 999 999 999 MVA"));
        assertEquals("999999999", noruega.normalize("999 999 999 mva"));
        assertEquals("999999999", noruega.normalize("NO999999999"));
        assertEquals("NO1234567MVA", noruega.normalize("NO 1234567 MVA"));
        assertEquals(TaxIdCause.CHARSET, noruega.validate("NO 1234567 MVA").cause());
    }

    @Test
    @DisplayName("Entradas vacías, solo separadores, caracteres no ASCII y afijos vacíos")
    public void entradasBordeYNoAscii() {
        PrefixedTaxIdRule regla = new PrefixedTaxIdRule(
                sampleType("IT", "PIVA", TaxIdSubject.ANY, TaxIdLevel.STRUCTURE),
                "IT", TaxIdRule.DIGITS, 11);
        assertEquals("", regla.normalize("   "));
        assertEquals("", regla.normalize(" . - / "));
        assertEquals(TaxIdCause.LENGTH, regla.validate(".-/").cause());
        //La i sin punto turca no equivale a I ASCII: no quita el prefijo y rechaza por CHARSET
        assertEquals("\u0131T00000010215", regla.normalize("\u0131t 00000010215"));
        assertEquals(TaxIdCause.CHARSET, regla.validate("\u0131t 00000010215").cause());
        assertEquals(TaxIdCause.CHARSET, regla.validate("IT \uff100000010215").cause());

        assertThrows(IllegalArgumentException.class, () -> new PrefixedTaxIdRule(
                sampleType("IT", "PIVA", TaxIdSubject.ANY, TaxIdLevel.STRUCTURE),
                "  ", TaxIdRule.DIGITS, 11));
    }

    @Test
    @DisplayName("El verificador solo desempata cuando todos los candidatos lo declaran (DA2)")
    public void desempatePorVerificadorSoloSiTodosLoDeclaran() {
        //Simula Eslovaquia (10 dígitos): DIC comprueba módulo 11 y RC valida solo estructura
        TaxIdRule dic = new PrefixedTaxIdRule(
                sampleType("SK", "DIC", TaxIdSubject.ANY, TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT),
                "SK", TaxIdRule.DIGITS, 10) {
            @Override
            boolean matchesCheckDigit(String canonical) {
                return new BigInteger(canonical).mod(BigInteger.valueOf(11)).signum() == 0;
            }
        };
        TaxIdRule rc = new CompactTaxIdRule(
                sampleType("SK", "RC", TaxIdSubject.PERSON, TaxIdLevel.STRUCTURE),
                PrefixedTaxIdRule.DEFAULT_SEPARATORS, TaxIdRule.DIGITS, 9, 10);
        CountryRules mixto = new CountryRules("SK", dic, rc);

        String divisiblePor11 = "4030000007";
        assertDeduced("DIC", TaxIdDeductionSource.FORMAT, mixto.deduce("SK " + divisiblePor11, null));
        assertDeduced("DIC", TaxIdDeductionSource.SUBJECT,
                mixto.deduce(divisiblePor11, new TaxIdHints(null, TaxIdSubject.ENTITY, false, "DIC")));
        assertDeduced("DIC", TaxIdDeductionSource.TAXPAYER,
                mixto.deduce(divisiblePor11, new TaxIdHints(null, TaxIdSubject.PERSON, true, "DIC")));
        assertDeduced("RC", TaxIdDeductionSource.DOCUMENT_TYPE,
                mixto.deduce(divisiblePor11, new TaxIdHints("RC", TaxIdSubject.PERSON, false, "DIC")));
        TaxIdDeduction fisicaNoContribuyente = mixto.deduce(divisiblePor11,
                new TaxIdHints(null, TaxIdSubject.PERSON, false, "DIC"));
        assertDeduced(null, TaxIdDeductionSource.NONE, fisicaNoContribuyente);
        assertEquals(List.of("DIC", "RC"),
                fisicaNoContribuyente.candidates().stream().map(TaxIdType::code).toList());
        assertDeduced(null, TaxIdDeductionSource.NONE, mixto.deduce(divisiblePor11, null));
    }
}
