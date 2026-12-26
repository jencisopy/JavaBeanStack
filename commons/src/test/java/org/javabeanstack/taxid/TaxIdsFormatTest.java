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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Contrato de {@link TaxIds#format(String, String, String)},
 * {@link TaxIds#compact(String)} y {@link TaxIds#compactExpression(String)}
 * ({@code TAXFMT}, Fase 1: {@code CA1-01}..{@code CA1-07}). Todos los valores de
 * prueba son 100 % sintéticos.
 *
 * @author Jorge Enciso
 */
public class TaxIdsFormatTest {

    private static final int EXPECTED_COUNTRIES = 104;
    private static final int EXPECTED_TYPES = 159;
    private static final int MAX_MASK_LENGTH = 18;
    private static final int MAX_COLUMN_LENGTH = 20;

    private static final Map<String, String> VALID_SAMPLES = buildValidSamples();

    private static Map<String, String> buildValidSamples() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("AD:NRT", "F-123456-Z");
        map.put("AI:TIN", "1000000000");
        map.put("AL:NIPT", "J12345678N");
        map.put("AL:NID", "J12345678N");
        map.put("AM:TIN", "12345678");
        map.put("AR:CUIT", "20123456786");
        map.put("AR:CUIL", "20123456786");
        map.put("AT:UID", "ATU10223006");
        map.put("AT:STNR", "100000000");
        map.put("AU:ABN", "10000000000");
        map.put("AU:TFN", "100000000");
        map.put("AW:TIN", "12345678");
        map.put("AZ:TIN", "20-0000-0001");
        map.put("AZ:FIN", "F-12345-Z");
        map.put("BA:JIB", "4182475355601");
        map.put("BB:TIN", "1000000000000");
        map.put("BE:TVA", "BE0776091951");
        map.put("BE:NN", "10000000000");
        map.put("BG:EIK", "1000000000");
        map.put("BG:EGN", "1000000000");
        map.put("BO:NIT", "1000000000");
        map.put("BR:CNPJ", "11222333000181");
        map.put("BR:CPF", "12345678909");
        map.put("BZ:TIN", "1234567");
        map.put("CA:BN", "100000000");
        map.put("CH:UID", "CHE-116.281.710");
        map.put("CH:AHV", "7561234567897");
        map.put("CK:RMD", "12345");
        map.put("CL:RUT", "12345678-5");
        map.put("CN:USCC", "91110000000000001H");
        map.put("CN:TIN", "110000000000001");
        map.put("CO:NIT", "1000000000");
        map.put("CR:CJ", "3101123456");
        map.put("CY:TIC", "CY12345678A");
        map.put("CZ:DIC", "CZ1000000000");
        map.put("CZ:RC", "1000000000");
        map.put("DE:USTID", "DE111111125");
        map.put("DE:IDNR", "10000000000");
        map.put("DK:CVR", "DK88146328");
        map.put("DK:CPR", "1000000000");
        map.put("DM:TIN", "1234567");
        map.put("DO:RNC", "1000000000");
        map.put("EC:RUC", "4200000000001");
        map.put("EE:KMKR", "EE100207415");
        map.put("EE:RK", "12345678");
        map.put("EE:IK", "10000000000");
        map.put("ES:NIF", "ESB12345674");
        map.put("FI:ALV", "FI88146329");
        map.put("FI:HETU", "010101-1234");
        map.put("FR:VAT", "FR10000000000");
        map.put("FR:SIREN", "100000000");
        map.put("FR:SPI", "1000000000000");
        map.put("GB:VAT", "GB000000000");
        map.put("GD:TIN", "123456");
        map.put("GE:TIN", "100000000");
        map.put("GE:PN", "10000000000");
        map.put("GG:TIN", "123456");
        map.put("GG:SI", "CY123456A");
        map.put("GH:TIN", "J123456789N");
        map.put("GH:GHA", "GHA-123456789-0");
        map.put("GL:CVR", "12345678");
        map.put("GL:CPR", "1000000000");
        map.put("GR:AFM", "EL100000000");
        map.put("HK:BRN", "12345678");
        map.put("HK:HKID", "F-123456-1");
        map.put("HR:OIB", "HR10000000000");
        map.put("HU:VAT", "HU17760919");
        map.put("HU:TIN", "10000000000");
        map.put("ID:NPWP", "110000000000001");
        map.put("IE:VAT", "IE8Z49289F");
        map.put("IE:CHY", "CHY 1234");
        map.put("IL:HP", "100000000");
        map.put("IL:TZ", "100000000");
        map.put("IM:TIN", "U10223006");
        map.put("IM:NINO", "CY123456A");
        map.put("IN:PAN", "AFZPK7190K");
        map.put("IS:KT", "0000000000");
        map.put("IT:PIVA", "IT41824753556");
        map.put("IT:CF", "AAAAAA00A00A000A");
        map.put("JE:TIN", "1000000000");
        map.put("JE:SI", "CY123456A");
        map.put("JM:TRN", "100000000");
        map.put("JP:CN", "9000000000000");
        map.put("KE:PIN", "J123456789N");
        map.put("KR:BRN", "123-45-67890");
        map.put("KR:CRN", "110111-1234567");
        map.put("KW:TIN", "123456");
        map.put("KW:CID", "518247535560");
        map.put("KZ:BIN", "518247535560");
        map.put("KZ:IIN", "518247535560");
        map.put("LC:TIN", "123456");
        map.put("LI:PEID", "1000000000");
        map.put("LT:PVM", "LT213179412");
        map.put("LT:JAK", "000000000");
        map.put("LT:AK", "10010010001");
        map.put("LU:TVA", "LU08146328");
        map.put("LU:MATR", "1000000000000");
        map.put("LV:PVN", "LV10000000000");
        map.put("LV:PK", "10000000000");
        map.put("MD:IDNO", "1000000000000");
        map.put("MD:IDNP", "2000000000000");
        map.put("MH:TIN", "08612-04");
        map.put("MT:VAT", "MT12345678");
        map.put("MT:ID", "0000123M");
        map.put("MT:TIN", "123456789");
        map.put("MU:TAN", "12345678");
        map.put("MV:TIN", "1234567");
        map.put("MX:RFC", "GODE561231GR8");
        map.put("MY:TIN", "J123456780");
        map.put("MY:NRIC", "518247535560");
        map.put("NG:TIN", "1000000000");
        map.put("NL:BTW", "NL010000446B01");
        map.put("NL:BSN", "000000000");
        map.put("NO:ORGNR", "987654325");
        map.put("NO:FNR", "10000000000");
        map.put("NR:TIN", "100000000");
        map.put("NZ:IRD", "100000000");
        map.put("OM:TIN", "1234567");
        map.put("PA:RUC", "155596713-2-2015");
        map.put("PE:RUC", "20000000001");
        map.put("PK:NTN", "1234567");
        map.put("PK:CNIC", "1000000000000");
        map.put("PL:NIP", "PL2000000001");
        map.put("PL:PESEL", "00000000000");
        map.put("PR:EIN", "123456789");
        map.put("PT:NIF", "PT123456789");
        map.put("PY:RUC", "50000001-8");
        map.put("PY:CED", "1234567");
        map.put("QA:TIN", "5182475355");
        map.put("RO:CUI", "RO1000000000");
        map.put("RO:CNP", "1000000000000");
        map.put("RS:PIB", "111111125");
        map.put("RS:JMBG", "1000000000000");
        map.put("RU:INN", "1000000000");
        map.put("SA:TIN", "1000000000");
        map.put("SC:TIN", "100000000");
        map.put("SE:VAT", "SE333092400640");
        map.put("SE:ORGNR", "1000000000");
        map.put("SE:PNR", "1000000000");
        map.put("SG:UEN", "201912345A");
        map.put("SG:NRIC", "S1234567A");
        map.put("SI:DDV", "SI15012557");
        map.put("SK:DIC", "SK1776091900");
        map.put("SK:RC", "1000000000");
        map.put("SM:COE", "SM12345");
        map.put("SM:ISS", "1234567");
        map.put("TH:TIN", "1000000000000");
        map.put("TR:VKN", "1000000000");
        map.put("TR:TCKN", "10000000000");
        map.put("TT:BIR", "1000000000");
        map.put("TW:UBN", "04595257");
        map.put("UA:TIN", "100000000");
        map.put("UA:RNOK", "1000000000");
        map.put("UG:TIN", "1000000000");
        map.put("US:EIN", "123456789");
        map.put("UY:RUT", "000000000000");
        map.put("VN:MST", "1000000000");
        map.put("VN:CCCD", "518247535560");
        map.put("ZA:TIN", "1000000000");
        return Map.copyOf(map);
    }

    static Stream<Arguments> allTypes() {
        List<Arguments> args = new ArrayList<>();
        for (String iso : Locale.getISOCountries()) {
            for (TaxIdType type : TaxIds.getTypes(iso)) {
                args.add(Arguments.of(iso, type));
            }
        }
        return args.stream();
    }

    private static void assertFormattedIdempotent(String expected, String country, String type, String input) {
        String once = TaxIds.format(country, type, input);
        assertEquals(expected, once, country + ":" + type + " <- [" + input + "]");
        String twice = TaxIds.format(country, type, once);
        assertEquals(once, twice, "Idempotencia fallida en " + country + ":" + type + " <- [" + input + "]");
    }

    @Nested
    @DisplayName("CA1-01 — Siete tipos con máscara fija: idempotencia, separadores admitidos y rechazos intactos")
    public class TiposConMascara {

        @Test
        @DisplayName("En las 104 jurisdicciones existen exactamente los 7 tipos con mask() no vacía (CA1-01)")
        public void catalogoExactoDeSieteTiposConMascara() {
            Set<String> masked = new LinkedHashSet<>();
            for (String iso : Locale.getISOCountries()) {
                for (TaxIdType type : TaxIds.getTypes(iso)) {
                    if (!type.mask().isEmpty()) {
                        masked.add(iso + ":" + type.code());
                    }
                }
            }
            assertEquals(Set.of("BR:CNPJ", "BR:CPF", "AR:CUIT", "AR:CUIL", "CR:CJ", "US:EIN", "PR:EIN"), masked);
        }

        @ParameterizedTest
        @CsvSource({
            // BR CNPJ numérico
            "BR, CNPJ, 11222333000181, 11.222.333/0001-81",
            "BR, CNPJ, ' 11222333000181 ', 11.222.333/0001-81",
            "BR, CNPJ, 11.222.333/0001-81, 11.222.333/0001-81",
            "BR, CNPJ, 11222333-000181, 11.222.333/0001-81",
            "BR, CNPJ, 11/222-333.0001.81, 11.222.333/0001-81",
            "bra, ' cnpj ', 11222333000181, 11.222.333/0001-81",
            // BR CNPJ alfanumérico (RFB IN 2.229/2024)
            "BR, CNPJ, 12abc34501de35, 12.ABC.345/01DE-35",
            "BR, CNPJ, 12.ABC.345/01DE-35, 12.ABC.345/01DE-35",
            "BR, CNPJ, 12-abc/345.01de.35, 12.ABC.345/01DE-35",
            // BR CPF
            "BR, CPF, 12345678909, 123.456.789-09",
            "BR, CPF, 123.456.789-09, 123.456.789-09",
            "BR, CPF, 123-456-789.09, 123.456.789-09",
            // AR CUIT y CUIL
            "AR, CUIT, 20123456786, 20-12345678-6",
            "AR, CUIT, 20-12345678-6, 20-12345678-6",
            "AR, CUIT, 20-1234-56786, 20-12345678-6",
            "AR, CUIL, 20123456786, 20-12345678-6",
            "AR, CUIL, 20-12345678-6, 20-12345678-6",
            "AR, CUIL, 201234-56786, 20-12345678-6",
            // CR CJ numérico y alfanumérico (admite guion y espacio)
            "CR, CJ, 3101123456, 3-101-123456",
            "CR, CJ, 3-101-123456, 3-101-123456",
            "CR, CJ, 3101-123456, 3-101-123456",
            "CR, CJ, '3 101 123456', 3-101-123456",
            "CR, CJ, 3101abc456, 3-101-ABC456",
            "CR, CJ, '3101 abc456', 3-101-ABC456",
            // US EIN y PR EIN (admiten espacio y guion en posición 2)
            "US, EIN, 123456789, 12-3456789",
            "US, EIN, 12-3456789, 12-3456789",
            "US, EIN, '123 456 789', 12-3456789",
            "US, EIN, '12 - 3456789', 12-3456789",
            "PR, EIN, 123456789, 12-3456789",
            "PR, EIN, 12-3456789, 12-3456789",
            "PR, EIN, '123 456 789', 12-3456789",
            "pri, ein, 123456789, 12-3456789"
        })
        @DisplayName("Idempotencia e igualdad entre entrada corrida, con máscara y con separadores admitidos desplazados")
        public void idempotenciaYEquivalenciaDeEntradas(String country, String type, String input, String expected) {
            assertFormattedIdempotent(expected, country, type, input);
            TaxIdResult validation = TaxIds.validate(country, type, expected);
            assertEquals(TaxIdStatus.VALID, validation.status(), country + ":" + type + " -> " + expected);
            assertEquals(TaxIdCause.NONE, validation.cause(), country + ":" + type + " -> " + expected);
        }

        @Test
        @DisplayName("Estructura válida con dígito verificador erróneo aplica máscara y sigue rechazada por CHECK_DIGIT")
        public void estructuraValidaConVerificadorErroneo() {
            assertFormattedIdempotent("11.222.333/0001-99", "BR", "CNPJ", "11222333000199");
            assertEquals(TaxIdCause.CHECK_DIGIT, TaxIds.validate("BR", "CNPJ", "11.222.333/0001-99").cause());

            assertFormattedIdempotent("20-12345678-0", "AR", "CUIT", "20123456780");
            assertEquals(TaxIdCause.CHECK_DIGIT, TaxIds.validate("AR", "CUIT", "20-12345678-0").cause());
        }

        @ParameterizedTest
        @CsvSource({
            // US y PR EIN: SSN, guion fuera de lugar y puntos quedan intactos (D13, R1)
            "US, EIN, 123-45-6789, STRUCTURE",
            "US, EIN, 1234-56789, STRUCTURE",
            "US, EIN, 123-456789, STRUCTURE",
            "US, EIN, 123.45.6789, CHARSET",
            "US, EIN, 12.3456789, CHARSET",
            "PR, EIN, 123-45-6789, STRUCTURE",
            "PR, EIN, 1234-56789, STRUCTURE",
            "PR, EIN, 123.45.6789, CHARSET",
            // Espacios en BR CPF / CNPJ y AR CUIT / CUIL no son separadores admitidos (D13)
            "BR, CPF, '123 456 789 09', CHARSET",
            "BR, CNPJ, '11 222 333 0001 81', CHARSET",
            "BR, CNPJ, '12 abc.345/01de-35', CHARSET",
            "AR, CUIT, '20 12345678 6', CHARSET",
            "AR, CUIL, '20 12345678 6', CHARSET",
            // Puntos en AR CUIL / CUIT y CR CJ, barra en BR CPF
            "AR, CUIL, 30.00000001.5, CHARSET",
            "AR, CUIT, 20.12345678.6, CHARSET",
            "CR, CJ, 3.101.123456, CHARSET",
            "BR, CPF, 123/456/789-09, CHARSET",
            // Letras en posición numérica quedan intactas (sin mayúsculas ni máscara)
            "BR, CNPJ, 12abc34501de3a, STRUCTURE",
            "CR, CJ, 399a000001, STRUCTURE"
        })
        @DisplayName("Entradas rechazadas por estructura o juego de caracteres se preservan intactas (solo trim)")
        public void rechazadosPorEstructuraQuedanIntactos(String country, String type, String input,
                TaxIdCause expectedCause) {
            String trimmed = input.trim();
            assertFormattedIdempotent(trimmed, country, type, "  " + input + "  ");
            TaxIdResult validation = TaxIds.validate(country, type, trimmed);
            assertEquals(TaxIdStatus.INVALID, validation.status(), country + ":" + type + " -> " + trimmed);
            assertEquals(expectedCause, validation.cause(), country + ":" + type + " -> " + trimmed);
        }
    }

    @Nested
    @DisplayName("CA1-02 — Nulos, vacíos, blancos e identificadores incompletos o excedidos")
    public class NulosVaciosEIncompletos {

        @Test
        @DisplayName("null devuelve null; vacío o solo espacios devuelve cadena vacía")
        public void nuloYVacio() {
            assertNull(TaxIds.format("BR", "CNPJ", null));
            assertNull(TaxIds.format("PY", "RUC", null));
            assertNull(TaxIds.format("PY", null, null));
            assertNull(TaxIds.format("CL", "RUT", null));
            assertNull(TaxIds.format("ES", "NIF", null));
            assertNull(TaxIds.format("ZZ", "PAS", null));
            assertNull(TaxIds.format(null, null, null));

            for (String blank : List.of("", "   ", "\t \n")) {
                assertEquals("", TaxIds.format("BR", "CNPJ", blank));
                assertEquals("", TaxIds.format("PY", "CED", blank));
                assertEquals("", TaxIds.format("PY", null, blank));
                assertEquals("", TaxIds.format("CL", "RUT", blank));
                assertEquals("", TaxIds.format("ES", "NIF", blank));
                assertEquals("", TaxIds.format(null, null, blank));
            }
        }

        @ParameterizedTest
        @CsvSource({
            "BR, CNPJ, 11222333",
            "BR, CNPJ, 112223330001819",
            "BR, CPF, 123456",
            "BR, CPF, 123456789099",
            "AR, CUIT, 2012345",
            "AR, CUIT, 201234567869",
            "AR, CUIL, 2012345",
            "AR, CUIL, 201234567869",
            "CR, CJ, 310112",
            "CR, CJ, 31011234567",
            "US, EIN, 12345",
            "US, EIN, 1234567890",
            "PR, EIN, 12345",
            "PR, EIN, 1234567890"
        })
        @DisplayName("Valores incompletos o excedidos de largo salen solo con trim() y sin puntuación parcial")
        public void incompletosYExcedidosSoloRecortan(String country, String type, String raw) {
            assertFormattedIdempotent(raw, country, type, "  " + raw + "  ");
            TaxIdResult validation = TaxIds.validate(country, type, raw);
            assertEquals(TaxIdStatus.INVALID, validation.status());
            assertEquals(TaxIdCause.LENGTH, validation.cause());
        }
    }

    @Nested
    @DisplayName("CA1-03 — Paraguay (D3): CED, RUC con y sin guion, case original y typeCode vacío")
    public class Paraguay {

        @Test
        @DisplayName("CED elimina puntos y espacios únicamente cuando el resultado son solo dígitos")
        public void cedulaQuitaPuntosYEspaciosSoloEnDigitos() {
            assertFormattedIdempotent("1234567", "PY", "CED", "1.234.567");
            assertFormattedIdempotent("1234567", "PY", "CED", " 1.234.567 ");
            assertFormattedIdempotent("1234567", "PY", "CED", "1 234 567");
            assertFormattedIdempotent("01234567", "PY", "CED", "01.234.567");
            assertEquals(TaxIdStatus.VALID, TaxIds.validate("PY", "CED", TaxIds.format("PY", "CED", "1.234.567")).status());

            // Con letras, guion o solo puntos: solo trim(), sin pasar letras a mayúsculas
            assertFormattedIdempotent("1234567A", "PY", "CED", " 1234567A ");
            assertFormattedIdempotent("1234567a", "PY", "CED", " 1234567a ");
            assertFormattedIdempotent("1.234.567a", "PY", "CED", " 1.234.567a ");
            assertFormattedIdempotent("1234567-8", "PY", "CED", " 1234567-8 ");
            assertFormattedIdempotent("...", "PY", "CED", " ... ");
        }

        @Test
        @DisplayName("RUC con guion limpia puntos/espacios conservando case; sin guion jamás inserta guion")
        public void rucConGuionSinGuionYCaseOriginal() {
            assertFormattedIdempotent("80012345-9", "PY", "RUC", "80.012.345 - 9");
            assertFormattedIdempotent("80012345-0", "PY", "RUC", "80.012.345 - 0");
            assertEquals(TaxIdStatus.VALID,
                    TaxIds.validate("PY", "RUC", TaxIds.format("PY", "RUC", "80.012.345 - 0")).status());

            // El algoritmo DV de Paraguay distingue código ASCII de minúsculas vs mayúsculas
            String formattedLower = TaxIds.format("PY", "RUC", " 50.000.001a - 0 ");
            assertEquals("50000001a-0", formattedLower);
            assertEquals(TaxIdStatus.VALID, TaxIds.validate("PY", "RUC", formattedLower).status());
            assertEquals(TaxIdCause.CHECK_DIGIT, TaxIds.validate("PY", "RUC", "50000001A-0").cause());

            // Sin guion: jamás adivina ni inserta guion
            assertFormattedIdempotent("800123456", "PY", "RUC", " 800123456 ");
            assertFormattedIdempotent("80.012.345", "PY", "RUC", " 80.012.345 ");
            assertEquals(TaxIdStatus.INVALID, TaxIds.validate("PY", "RUC", "800123456").status());

            // Estructura inválida con guion: intacto (solo trim)
            assertFormattedIdempotent("80-012-9", "PY", "RUC", " 80-012-9 ");
            assertFormattedIdempotent("-9", "PY", "RUC", " -9 ");
            assertFormattedIdempotent("80012345-", "PY", "RUC", " 80012345- ");
            assertFormattedIdempotent("80012345-A", "PY", "RUC", " 80012345-A ");
            assertFormattedIdempotent("80012345-99", "PY", "RUC", " 80012345-99 ");
            assertFormattedIdempotent("80/012/345-0", "PY", "RUC", " 80/012/345-0 ");
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        @DisplayName("Con typeCode nulo o vacío en PY: con guion limpia como RUC, sin guion como CED")
        public void tipoVacioONuloEnParaguayYResto(String blankType) {
            assertFormattedIdempotent("80012345-9", "PY", blankType, " 80.012.345 - 9 ");
            assertFormattedIdempotent("50000001a-0", "PRY", blankType, " 50.000.001a - 0 ");
            assertFormattedIdempotent("80-012-9", "PY", blankType, " 80-012-9 ");
            assertFormattedIdempotent("1234567", "PY", blankType, " 1.234.567 ");
            assertFormattedIdempotent("1234567a", "PY", blankType, " 1234567a ");

            // Fuera de PY, sin tipo devuelve solo trim()
            assertFormattedIdempotent("11222333000181", "BR", blankType, " 11222333000181 ");
            assertFormattedIdempotent("12345678-5", "CL", blankType, " 12345678-5 ");
            assertFormattedIdempotent("esb12345674", "ES", blankType, " esb12345674 ");
        }
    }

    @Nested
    @DisplayName("CA1-04 — Chile RUT (D9), documentos no fiscales (RF4) y reglas sin máscara (D6, D13)")
    public class ChileNoFiscalesYSinMascara {

        @Test
        @DisplayName("CL RUT formatea a XX.XXX.XXX-D solo cuando el usuario escribió guion; sin guion no inserta nada")
        public void chileRutConGuionYSinGuion() {
            // Con guion válido en estructura
            assertFormattedIdempotent("12.345.678-5", "CL", "RUT", "12345678-5");
            assertFormattedIdempotent("12.345.678-K", "CL", "RUT", "12.345.678 - k");
            assertFormattedIdempotent("12.345.670-K", "CL", "RUT", " 12345670 - k ");
            assertFormattedIdempotent("1.234.567-4", "CL", "RUT", "1234567-4");
            assertFormattedIdempotent("123.456-0", "CL", "RUT", "123456-0");
            assertFormattedIdempotent("1-9", "CL", "RUT", "1 - 9");
            assertFormattedIdempotent("01-9", "CL", "RUT", "01-9");

            assertEquals(TaxIdStatus.VALID, TaxIds.validate("CL", "RUT", "12.345.678-5").status());
            assertEquals(TaxIdStatus.VALID, TaxIds.validate("CL", "RUT", "12.345.670-K").status());
            assertEquals(TaxIdStatus.VALID, TaxIds.validate("CL", "RUT", "1.234.567-4").status());

            // Estructura inválida con guion: queda intacto (solo trim)
            for (String invalid : List.of("123456789-5", "12-345-6", "1234A678-5", "-5",
                    "K2345678-5", "1234567-89", "1--9", "6-a")) {
                assertFormattedIdempotent(invalid, "CL", "RUT", "  " + invalid + "  ");
                assertEquals(TaxIdStatus.INVALID, TaxIds.validate("CL", "RUT", invalid).status(), invalid);
            }

            // Sin guion: cero inserción de puntos ni de guion (D9)
            for (String withoutHyphen : List.of("123456785", "12345678", "6k", "12.345.6785")) {
                assertFormattedIdempotent(withoutHyphen, "CL", "RUT", "  " + withoutHyphen + "  ");
            }
            assertEquals(TaxIdStatus.VALID, TaxIds.validate("CL", "RUT", "123456785").status());
            assertEquals(TaxIdStatus.INVALID, TaxIds.validate("CL", "RUT", "12345678").status());
        }

        @Test
        @DisplayName("Tipos no fiscales (PAS, CAR, DIP, CEE, OT) y países sin reglas solo aplican trim()")
        public void documentosNoFiscalesYPaisesSinReglas() {
            String raw = " P-12.345 ab ";
            String expected = "P-12.345 ab";

            for (String type : List.of("PAS", "CAR", "DIP", "CEE", "OT", " pas ")) {
                for (String country : new String[]{"PY", "BR", "CL", "US", "ES", "MX", "ZZ", "AQ", "AE", null, ""}) {
                    assertFormattedIdempotent(expected, country, type, raw);
                }
            }

            // Países no registrados o nulos incluso con sigla fiscal
            for (String country : new String[]{"ZZ", "AQ", "GT", "VE", "AE", "PH", null, "", "   "}) {
                assertFormattedIdempotent(expected, country, "RUC", raw);
                assertFormattedIdempotent(expected, country, "TIN", raw);
            }
        }

        @Test
        @DisplayName("Tipos con mask vacía pasan ASCII a mayúsculas (+ ñ->Ñ en MX) sin quitar prefijos, sufijos ni separadores")
        public void tiposSinMascaraConservanAfijosSeparadoresYEscriturasMultiples() {
            // ES NIF conserva prefijo ES y separadores escritos
            assertFormattedIdempotent("ESB12345674", "ES", "NIF", " esb12345674 ");
            assertFormattedIdempotent("ES-B12.345.674", "ES", "NIF", " es-b12.345.674 ");

            // MX RFC: mayúsculas ASCII + ñ -> Ñ
            assertFormattedIdempotent("GODE561231GR8", "MX", "RFC", " gode561231gr8 ");
            assertFormattedIdempotent("CA\u00d1J800101ABC", "MX", "RFC", " ca\u00f1j800101abc ");
            assertFormattedIdempotent("\u00d1&C 010203-AB1", "MX", "RFC", " \u00f1&c 010203-ab1 ");

            // Separadores locales y sufijos
            assertFormattedIdempotent("123-45-67890", "KR", "BRN", " 123-45-67890 ");
            assertFormattedIdempotent("01.234.567.8-901.000", "ID", "NPWP", " 01.234.567.8-901.000 ");
            assertFormattedIdempotent("12345-1234567-1", "PK", "CNIC", " 12345-1234567-1 ");
            assertFormattedIdempotent("F-123456-1", "HK", "HKID", " f-123456-1 ");
            assertFormattedIdempotent("CHE-116.281.710 MWST", "CH", "UID", " che-116.281.710 mwst ");
            assertEquals(MAX_COLUMN_LENGTH, TaxIds.format("CH", "UID", "che-116.281.710 mwst").length());

            // Escrituras múltiples válidas sin elegir una sobre otra
            assertFormattedIdempotent("SM123", "SM", "COE", " sm123 ");
            assertFormattedIdempotent("SM00123", "SM", "COE", " sm00123 ");
            assertFormattedIdempotent("123", "SM", "COE", " 123 ");
            assertFormattedIdempotent("00123", "SM", "COE", " 00123 ");

            assertFormattedIdempotent("8-100-678 DV 90", "PA", "RUC", " 8-100-678 dv 90 ");
            assertFormattedIdempotent("8-100-678", "PA", "RUC", " 8-100-678 ");
            assertFormattedIdempotent("E-8-100", "PA", "RUC", " e-8-100 ");

            assertFormattedIdempotent("T08LL1234A", "SG", "UEN", " t08ll1234a ");
            assertFormattedIdempotent("F   12345A", "SG", "UEN", " f   12345a ");
            assertFormattedIdempotent("2019-12345-A", "SG", "UEN", " 2019-12345-a ");

            assertFormattedIdempotent("MT12345678", "MT", "VAT", " mt12345678 ");
            assertFormattedIdempotent("12345678", "MT", "VAT", " 12345678 ");
            assertFormattedIdempotent("123M", "MT", "ID", " 123m ");
            assertFormattedIdempotent("0000123M", "MT", "ID", " 0000123m ");
            assertFormattedIdempotent("012-345-678", "MT", "TIN", " 012-345-678 ");

            assertFormattedIdempotent("CHY 1234", "IE", "CHY", " chy 1234 ");
            assertFormattedIdempotent("CHY1234", "IE", "CHY", " chy1234 ");

            // Consecuencia (2) de D13: en un tipo numérico sin máscara las letras inválidas pasan a mayúsculas
            // y siguen rechazadas con el mismo estado y causa
            assertFormattedIdempotent("123ABC", "UY", "RUT", " 123abc ");
            assertEquals(TaxIds.validate("UY", "RUT", "123abc").cause(),
                    TaxIds.validate("UY", "RUT", "123ABC").cause());
        }
    }

    @Nested
    @DisplayName("CA1-06 — Cobertura exhaustiva de las 104 jurisdicciones / 159 tipos e invariante D13 (A3, A4, M0-02)")
    public class CoberturaGlobalEInvariante {

        @Test
        @DisplayName("Las 104 jurisdicciones y 159 tipos cuentan con muestra válida y tope de máscara <= 18 (A3, A4)")
        public void coberturaExacta104JurisdiccionesY159Tipos() {
            int countries = 0;
            int types = 0;
            int maxMask = 0;
            int maxFormatted = 0;
            List<String> missingSamples = new ArrayList<>();
            Set<String> activeKeys = new LinkedHashSet<>();

            for (String iso : Locale.getISOCountries()) {
                List<TaxIdType> countryTypes = TaxIds.getTypes(iso);
                if (countryTypes.isEmpty()) {
                    continue;
                }
                countries++;
                for (TaxIdType type : countryTypes) {
                    types++;
                    String key = iso + ":" + type.code();
                    activeKeys.add(key);
                    maxMask = Math.max(maxMask, type.mask().length());
                    String sample = VALID_SAMPLES.get(key);
                    if (sample == null) {
                        missingSamples.add(key);
                    } else {
                        String formatted = TaxIds.format(iso, type.code(), sample);
                        maxFormatted = Math.max(maxFormatted, formatted.length());
                    }
                }
            }

            assertTrue(missingSamples.isEmpty(), "Faltan muestras válidas para (A4): " + missingSamples);
            assertEquals(activeKeys, VALID_SAMPLES.keySet(), "El mapa de muestras debe coincidir con los tipos activos");
            assertEquals(EXPECTED_COUNTRIES, countries);
            assertEquals(EXPECTED_TYPES, types);
            assertEquals(MAX_MASK_LENGTH, maxMask);
            assertEquals(MAX_MASK_LENGTH, maxFormatted);
        }

        @ParameterizedTest(name = "{0}:{1}")
        @MethodSource("org.javabeanstack.taxid.TaxIdsFormatTest#allTypes")
        @DisplayName("Toda muestra válida formateada cabe en <= 18 (<= 20), es idempotente y sigue siendo VALID")
        public void muestraValidaFormateadaEsIdempotenteYSigueValida(String country, TaxIdType type) {
            String key = country + ":" + type.code();
            String sample = VALID_SAMPLES.get(key);
            assertNotNull(sample, "Falta muestra válida para " + key);

            TaxIdResult initial = TaxIds.validate(country, type.code(), sample);
            assertEquals(TaxIdStatus.VALID, initial.status(), key + " muestra inicial no es VALID: " + sample);
            assertEquals(TaxIdCause.NONE, initial.cause(), key + " muestra inicial con advertencia: " + sample);

            String formatted = TaxIds.format(country, type.code(), sample);
            assertNotNull(formatted, key);
            assertTrue(formatted.length() <= MAX_COLUMN_LENGTH, key + " supera varchar(20): " + formatted);
            assertTrue(formatted.length() <= MAX_MASK_LENGTH, key + " supera 18 caracteres: " + formatted);
            if ("PY".equals(country)) {
                assertTrue(formatted.length() <= 11, key + " debe caber en char(11): " + formatted);
            }
            assertEquals(formatted, TaxIds.format(country, type.code(), formatted),
                    "No es idempotente en " + key + ": " + formatted);

            TaxIdResult after = TaxIds.validate(country, type.code(), formatted);
            assertEquals(TaxIdStatus.VALID, after.status(), key + " dejó de ser VALID tras format: " + formatted);
            assertEquals(TaxIdCause.NONE, after.cause(), key + " cambió causa tras format: " + formatted);
        }

        @ParameterizedTest(name = "{0}:{1}")
        @MethodSource("org.javabeanstack.taxid.TaxIdsFormatTest#allTypes")
        @DisplayName("Invariante D13 / M0-02 sobre la muestra válida y las 6 familias de variantes mal formadas")
        public void invarianteD13SobreMuestraYSeisVariantesMalFormadas(String country, TaxIdType type) {
            String key = country + ":" + type.code();
            String sample = VALID_SAMPLES.get(key);
            assertNotNull(sample, "Falta muestra válida para " + key);

            List<String> variants = buildSixMalformedVariantFamilies(sample);
            for (String variant : variants) {
                String formatted = TaxIds.format(country, type.code(), variant);
                assertNotNull(formatted, key + " devolvió null para [" + variant + "]");
                assertEquals(formatted, TaxIds.format(country, type.code(), formatted),
                        "No idempotente en " + key + " para [" + variant + "] -> [" + formatted + "]");

                TaxIdResult before = TaxIds.validate(country, type.code(), variant);
                TaxIdResult after = TaxIds.validate(country, type.code(), formatted);

                // Ninguna regla puede degradar jamás un valor VALID a otro estado o causa
                if (before.status() == TaxIdStatus.VALID) {
                    assertEquals(before.status(), after.status(),
                            key + " degradó VALID en [" + variant + "] -> [" + formatted + "]");
                    assertEquals(before.cause(), after.cause(),
                            key + " alteró causa de VALID en [" + variant + "] -> [" + formatted + "]");
                }

                if (!isAllowedD13CleaningException(country, type.code(), variant)) {
                    assertEquals(before.status(), after.status(),
                            "Invariante D13 (status) violado en " + key + " para [" + variant + "] -> [" + formatted + "]");
                    assertEquals(before.cause(), after.cause(),
                            "Invariante D13 (cause) violado en " + key + " para [" + variant + "] -> [" + formatted + "]");
                } else if (before.status() != after.status() || before.cause() != after.cause()) {
                    assertEquals(TaxIdStatus.INVALID, before.status(),
                            "Las 3 limpiezas de D13 solo pueden rescatar entradas INVALID en " + key + ": " + variant);
                }
            }
        }

        @Test
        @DisplayName("Fuzzing: ninguna entrada arbitraria lanza excepción y format/compact son siempre idempotentes")
        public void sinExcepcionesConEntradasAleatorias() {
            Random random = new Random(20261226L);
            String symbols = "0123456789ABCDEFKabcdefk-./ \t\n_\u00f1\u00d1\u0131\u0130\u00df\uff11";
            List<String[]> pairs = new ArrayList<>();
            for (String key : VALID_SAMPLES.keySet()) {
                pairs.add(key.split(":"));
            }
            pairs.add(new String[]{"PY", null});
            pairs.add(new String[]{"BR", "PAS"});
            pairs.add(new String[]{"ZZ", "OT"});
            pairs.add(new String[]{null, null});

            for (int i = 0; i < 15000; i++) {
                String[] pair = pairs.get(i % pairs.size());
                int len = random.nextInt(26);
                StringBuilder sb = new StringBuilder(len);
                for (int j = 0; j < len; j++) {
                    sb.append(symbols.charAt(random.nextInt(symbols.length())));
                }
                String value = sb.toString();
                String formatted = TaxIds.format(pair[0], pair[1], value);
                assertNotNull(formatted);
                assertEquals(formatted, TaxIds.format(pair[0], pair[1], formatted));

                String compacted = TaxIds.compact(value);
                assertNotNull(compacted);
                assertEquals(compacted, TaxIds.compact(compacted));
            }
        }

        private List<String> buildSixMalformedVariantFamilies(String sample) {
            List<String> variants = new ArrayList<>();
            // Muestra original
            variants.add(sample);
            // 1. Con puntos
            variants.add(insertAt(sample, 1, "."));
            variants.add(insertAt(sample, sample.length() / 2, "."));
            // 2. Con espacios (internos y externos)
            variants.add(insertAt(sample, 1, " "));
            variants.add("  " + sample + "  ");
            // 3. Guion corrido o insertado
            int hyphen = sample.indexOf('-');
            if (hyphen >= 0) {
                String without = sample.substring(0, hyphen) + sample.substring(hyphen + 1);
                variants.add(without);
                variants.add(insertAt(without, Math.min(2, without.length()), "-"));
            } else {
                variants.add(insertAt(sample, 1, "-"));
                variants.add(insertAt(sample, Math.max(1, sample.length() - 1), "-"));
            }
            // 4. Minúsculas (y variante con ñ)
            variants.add(sample.toLowerCase(Locale.ROOT));
            variants.add(sample.substring(0, sample.length() - 1) + "a");
            variants.add("\u00f1" + sample.substring(1));
            // 5. Un carácter de más
            variants.add(sample + "9");
            variants.add(sample + "A");
            // 6. Un carácter de menos
            variants.add(sample.substring(0, sample.length() - 1));
            return variants;
        }

        private String insertAt(String value, int pos, String token) {
            int idx = Math.max(0, Math.min(pos, value.length()));
            return value.substring(0, idx) + token + value.substring(idx);
        }

        private boolean isAllowedD13CleaningException(String country, String type, String variant) {
            String trimmed = variant.trim();
            if ("PY".equals(country)) {
                return trimmed.indexOf('.') >= 0 || trimmed.indexOf(' ') >= 0;
            }
            if ("CL".equals(country) && trimmed.indexOf('-') >= 0) {
                return trimmed.indexOf(' ') >= 0;
            }
            return "MX".equals(country) && "RFC".equals(type) && trimmed.indexOf('\u00f1') >= 0;
        }
    }

    @Nested
    @DisplayName("CA1-05, CA1-06, CA1-07 — TaxIds.compact, TaxIds.compactExpression y seguridad en locale tr-TR")
    public class FormaCompactaYLocaleTurco {

        @Test
        @DisplayName("compact quita exclusivamente '-', '.', '/' y ' ' y pasa a-z a A-Z")
        public void compactQuitaExactamenteLosCuatroSeparadores() {
            assertNull(TaxIds.compact(null));
            assertEquals("", TaxIds.compact(""));
            assertEquals("", TaxIds.compact(" -./  -./ "));
            assertEquals("11222333000181", TaxIds.compact("11.222.333/0001-81"));
            assertEquals("12ABC34501DE35", TaxIds.compact(" 12.abc-345/01de 35 "));
            assertEquals("CHE116281710MWST", TaxIds.compact("che-116.281.710 mwst"));

            // No quita tabuladores, saltos de línea, guion bajo ni otros signos
            assertEquals("A_B\tC\nD:E(1)", TaxIds.compact("a_b\tc\nd:e(1)"));
        }

        @Test
        @DisplayName("compactExpression genera la sentencia JPQL/SQL exacta y coincide carácter por carácter con compact")
        public void compactExpressionGeneraJpqlSqlConParidadExacta() {
            assertEquals("upper(replace(replace(replace(replace(taxid, '-', ''), '.', ''), '/', ''), ' ', ''))",
                    TaxIds.compactExpression("taxid"));
            assertEquals("upper(replace(replace(replace(replace(o.taxid, '-', ''), '.', ''), '/', ''), ' ', ''))",
                    TaxIds.compactExpression("o.taxid"));
            assertEquals("upper(replace(replace(replace(replace(o.taxid, '-', ''), '.', ''), '/', ''), ' ', ''))",
                    TaxIds.compactExpression("  o.taxid  "));
            assertEquals("upper(replace(replace(replace(replace(c.persona_1.doc_id, '-', ''), '.', ''), '/', ''), ' ', ''))",
                    TaxIds.compactExpression("c.persona_1.doc_id"));

            // Paridad carácter por carácter sobre todos los caracteres ASCII imprimibles y de control comunes
            StringBuilder allAscii = new StringBuilder();
            for (char c = 1; c <= 127; c++) {
                allAscii.append(c);
            }
            String sample = allAscii.toString();
            assertEquals(simulateSqlExpression(sample), TaxIds.compact(sample));
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {
            "",
            "   ",
            "o.taxid'",
            "taxid; DROP TABLE ctacte",
            "fn(taxid)",
            "taxid desc",
            "o.taxid = o.taxid",
            "1taxid",
            ".taxid",
            "taxid.",
            "o..taxid",
            "o.tax-id",
            "o.taxid/*"
        })
        @DisplayName("compactExpression lanza IllegalArgumentException ante columnas nulas, vacías o no-identificador")
        public void compactExpressionRechazaEntradasInvalidasOMaliciosas(String invalidColumn) {
            assertThrows(IllegalArgumentException.class, () -> TaxIds.compactExpression(invalidColumn));
        }

        @Test
        @DisplayName("E5-01: con letras no ASCII compact y la columna difieren, y compactParameter los iguala con el upper de la base")
        public void compactParameterIgualaLetrasNoAscii() {
            assertEquals("upper(:taxid)", TaxIds.compactParameter("taxid"));
            assertEquals("upper(:taxid_1)", TaxIds.compactParameter("  taxid_1  "));

            List<String> escrituras = List.of("cañj800101abc", "CAÑJ800101ABC", "cañj-800101 abc", "CAÑJ.800101/ABC");
            assertEquals("CAñJ800101ABC", TaxIds.compact("cañj-800101 abc"));
            assertNotEquals(simulateSqlExpression("cañj800101abc"), TaxIds.compact("cañj800101abc"));
            for (String guardado : escrituras) {
                for (String buscado : escrituras) {
                    assertEquals(simulateSqlExpression(guardado), simulateSqlParameter(TaxIds.compact(buscado)),
                            guardado + " / " + buscado);
                }
            }
            assertNotEquals(simulateSqlExpression("CANJ800101ABC"), simulateSqlParameter(TaxIds.compact("cañj800101abc")));
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   ", ":taxid", "o.taxid", "1taxid", "tax-id", "taxid)", "taxid or 1=1"})
        @DisplayName("compactParameter lanza IllegalArgumentException ante nombres nulos, vacíos o inválidos")
        public void compactParameterRechazaNombresInvalidos(String invalidName) {
            assertThrows(IllegalArgumentException.class, () -> TaxIds.compactParameter(invalidName));
        }

        @Test
        @DisplayName("Locale tr-TR: 'i' pasa a 'I' ASCII (no 'İ') y 'ı' no se confunde con 'I' en format ni en compact")
        public void seguridadDeLocaleTurcoEnFormatYCompact() {
            Locale previous = Locale.getDefault();
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            try {
                assertEquals("I12345I", TaxIds.compact("i-12.34/5 i"));
                assertEquals("\u013112", TaxIds.compact("\u0131-12"));
                assertNotEquals("I12", TaxIds.compact("\u0131-12"));

                assertEquals("ES-I1234567I", TaxIds.format("ES", "NIF", " es-i1234567i "));
                assertEquals("IN", TaxIds.toCountryCode("in"));
                assertEquals("AFZPK7190K", TaxIds.format("in", "pan", "afzpk7190k"));
                assertEquals("12.IBC.345/01DE-35", TaxIds.format("br", "cnpj", "12ibc34501de35"));
                assertEquals("\u013112345678", TaxIds.format("ES", "NIF", "\u013112345678"));
                assertEquals(TaxIdStatus.INVALID, TaxIds.validate("ES", "NIF", "\u013112345678").status());
            } finally {
                Locale.setDefault(previous);
            }
        }

        /** Aplica al valor el {@code upper} de la base solo si la expresión lo trae. */
        private String simulateSqlParameter(String value) {
            return TaxIds.compactParameter("p").equals("upper(:p)") ? value.toUpperCase(Locale.ROOT) : value;
        }

        private String simulateSqlExpression(String value) {
            String expr = TaxIds.compactExpression("col");
            assertTrue(expr.startsWith("upper(") && expr.endsWith(")"));
            // Evalúa exactamente los replace(..., '<sep>', '') anidados en la expresión generada
            String current = value;
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("'([^']*)'\\s*,\\s*''").matcher(expr);
            List<String> tokens = new ArrayList<>();
            while (matcher.find()) {
                tokens.add(matcher.group(1));
            }
            assertEquals(List.of("-", ".", "/", " "), tokens);
            for (String token : tokens) {
                current = current.replace(token, "");
            }
            return current.toUpperCase(Locale.ROOT);
        }
    }
}
