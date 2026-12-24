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

import java.util.List;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Contrato de {@link TaxIds#validate}. Los identificadores son sintéticos y sus
 * dígitos verificadores se calculan acá con los pesos escritos uno por uno, no
 * con el motor.
 *
 * @author Jorge Enciso
 */
public class TaxIdsTest {

    @Test
    void noTypeCodeExceedsTheMaximumLength() {
        for (String country : java.util.Locale.getISOCountries()) {
            for (TaxIdType type : TaxIds.getTypes(country)) {
                assertFalse(TaxIds.isTypeTooLong(type.code()), type.code());
            }
        }
        assertFalse(TaxIds.isTypeTooLong(null));
        assertFalse(TaxIds.isTypeTooLong(" CUITX  "), "se mide sin los espacios de los extremos");
        assertTrue(TaxIds.isTypeTooLong("CUITXX"));
    }

    private static final int[] CNPJ_1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] CNPJ_2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] CPF_1 = {10, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] CPF_2 = {11, 10, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] CUIT = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

    private static int sum(String value, int[] weights) {
        assertEquals(weights.length, value.length());
        int total = 0;
        for (int i = 0; i < weights.length; i++) {
            total += (value.charAt(i) - 48) * weights[i];
        }
        return total;
    }

    /** Agrega a la base sus dos dígitos: resto menor que 2 da 0; si no, 11 menos el resto. */
    private static String brazil(String base, int[] first, int[] second) {
        int r1 = sum(base, first) % 11;
        String withFirst = base + (r1 < 2 ? 0 : 11 - r1);
        int r2 = sum(withFirst, second) % 11;
        return withFirst + (r2 < 2 ? 0 : 11 - r2);
    }

    private static String random(Random random, String symbols, int length) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < length; i++) {
            result.append(symbols.charAt(random.nextInt(symbols.length())));
        }
        return result.toString();
    }

    /** Cambia el último dígito por otro. */
    private static String wrongDigit(String value) {
        int last = value.length() - 1;
        return value.substring(0, last) + (value.charAt(last) - '0' + 1) % 10;
    }

    private static void assertValid(String country, String type, String value) {
        TaxIdResult result = TaxIds.validate(country, type, value);
        assertEquals(TaxIdStatus.VALID, result.status(), value);
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, result.level(), value);
        assertEquals(TaxIdCause.NONE, result.cause(), value);
        assertEquals(type, result.type().code());
    }

    private static void assertInvalid(TaxIdCause cause, String country, String type, String value) {
        TaxIdResult result = TaxIds.validate(country, type, value);
        assertEquals(TaxIdStatus.INVALID, result.status(), value);
        assertEquals(cause, result.cause(), value);
        assertEquals(cause == TaxIdCause.CHECK_DIGIT ? TaxIdLevel.STRUCTURE : TaxIdLevel.NONE,
                result.level(), value);
    }

    @Nested
    @DisplayName("Estados")
    public class Estados {

        @ParameterizedTest
        @CsvSource(nullValues = "null", value = {
            "null, RUC, 1, UNSUPPORTED, COUNTRY_UNKNOWN",
            "'', RUC, 1, UNSUPPORTED, COUNTRY_UNKNOWN",
            "URU, RUT, 1, UNSUPPORTED, COUNTRY_UNKNOWN",
            "ß, RUT, 1, UNSUPPORTED, COUNTRY_UNKNOWN",
            "DE, null, 1, UNSUPPORTED, COUNTRY_UNSUPPORTED",
            "DE, null, null, UNSUPPORTED, COUNTRY_UNSUPPORTED",
            "BR, OT, 1, UNSUPPORTED, TYPE_UNKNOWN",
            "BR, RUC, '', UNSUPPORTED, TYPE_UNKNOWN",
            "AR, DNI, 1, UNSUPPORTED, TYPE_UNKNOWN",
            "BR, null, 1, UNDETERMINED, TYPE_REQUIRED",
            "BR, ' ', 1, UNDETERMINED, TYPE_REQUIRED",
            "BR, CNPJ, null, UNDETERMINED, EMPTY",
            "BR, CNPJ, '  ', UNDETERMINED, EMPTY",
            "BR, null, null, UNDETERMINED, EMPTY"})
        @DisplayName("No soportado e indeterminado nunca son inválidos (CA1-01)")
        public void noEvaluados(String country, String type, String value, TaxIdStatus status, TaxIdCause cause) {
            TaxIdResult result = TaxIds.validate(country, type, value);
            assertEquals(status, result.status());
            assertEquals(cause, result.cause());
            assertEquals(TaxIdLevel.NONE, result.level());
            assertNull(result.type());
            assertNull(result.ruleVersion());
            assertNotNull(result.canonical());
            assertNotNull(result.display());
        }

        @Test
        @DisplayName("El país se reconoce en alfa-2 y alfa-3, con relleno y sin distinguir mayúsculas")
        public void codigosDePais() {
            assertEquals("PY", TaxIds.toCountryCode("PY  "));
            assertEquals("PY", TaxIds.toCountryCode("pry"));
            assertEquals("BR", TaxIds.toCountryCode("BRA"));
            assertNull(TaxIds.toCountryCode("CHI"));
            assertNull(TaxIds.toCountryCode(null));
            assertEquals("BR", TaxIds.validate("bra", "cpf ", "111.444.777-35").country());
            assertEquals(TaxIdStatus.VALID, TaxIds.validate("bra", "cpf ", "111.444.777-35").status());
        }

        @Test
        @DisplayName("Los tipos salen en el orden del selector; un país sin reglas no tiene")
        public void tipos() {
            assertEquals(List.of("RUC", "CED"), codes("PY"));
            assertEquals(List.of("CNPJ", "CPF"), codes("BR"));
            assertEquals(List.of("CUIT", "CUIL"), codes("AR"));
            assertTrue(TaxIds.getTypes("DE").isEmpty());
            assertTrue(TaxIds.getTypes(null).isEmpty());
            assertThrows(UnsupportedOperationException.class, () -> TaxIds.getTypes("BR").clear());
        }

        private List<String> codes(String country) {
            return TaxIds.getTypes(country).stream().map(TaxIdType::code).toList();
        }

        @Test
        @DisplayName("Ninguna entrada malformada lanza excepción")
        public void sinExcepciones() {
            Random random = new Random(7L);
            String symbols = "09AZaz-./ \t\n\u0000\u0131\u017f\u0660\uff11\ud83d\u00d1";
            String[][] types = {{"PY", "RUC"}, {"PY", "CED"}, {"BR", "CNPJ"}, {"BR", "CPF"},
                {"AR", "CUIT"}, {"AR", "CUIL"}, {"DE", "X"}, {null, null}};
            for (int i = 0; i < 40000; i++) {
                String[] type = types[i % types.length];
                String value = random(random, symbols, random.nextInt(25));
                assertNotNull(TaxIds.validate(type[0], type[1], value));
                assertNotNull(TaxIds.deduce(type[0], value, null));
                assertNotNull(TaxIds.canonical(type[0], type[1], value));
            }
        }
    }

    @Nested
    @DisplayName("Forma canónica y de presentación")
    public class Formas {

        @Test
        @DisplayName("Conserva ceros a la izquierda y letras; quita solo la puntuación del tipo")
        public void canonica() {
            assertEquals("12ABC34501DE35", TaxIds.canonical("BR", "CNPJ", " 12.abc.345/01de-35 "));
            assertEquals("00000000100", TaxIds.canonical("BR", "CPF", "000.000.001-00"));
            assertEquals("30000000015", TaxIds.canonical("AR", "CUIT", "30-00000001-5"));
            assertEquals("50000001-8", TaxIds.canonical("PY", "RUC", " 50000001-8 "));
            assertEquals("0012", TaxIds.canonical("PY", "CED", "0012"));
        }

        @Test
        @DisplayName("Sin regla: recortado y en mayúsculas; nulo es vacío")
        public void canonicaSinRegla() {
            assertEquals("AB-1.2", TaxIds.canonical("DE", null, " ab-1.2 "));
            assertEquals("AB-1.2", TaxIds.canonical("BR", "OT", " ab-1.2 "));
            assertEquals("", TaxIds.canonical("BR", "CNPJ", null));
            assertEquals("", TaxIds.canonical(null, null, null));
        }

        @Test
        @DisplayName("Sin regla: solo pasan a mayúsculas las letras ASCII, no se igualan caracteres distintos")
        public void canonicaSinReglaNoAscii() {
            assertEquals("A\u0131\u017f\u00df", TaxIds.canonical("DE", null, "a\u0131\u017f\u00df"));
            assertNotEquals(TaxIds.canonical("DE", null, "i1"), TaxIds.canonical("DE", null, "\u01311"));
            assertNotEquals(TaxIds.canonical("DE", null, "ss1"), TaxIds.canonical("DE", null, "\u00df1"));
            assertEquals("\u01311", TaxIds.validate("DE", null, "\u01311").canonical());
        }

        @Test
        @DisplayName("La presentación lleva la máscara; un inválido se muestra como se escribió")
        public void presentacion() {
            assertEquals("12.ABC.345/01DE-35", TaxIds.validate("BR", "CNPJ", "12abc34501de35").display());
            assertEquals("111.444.777-35", TaxIds.validate("BR", "CPF", "11144477735").display());
            assertEquals("30-00000001-5", TaxIds.validate("AR", "CUIT", "30000000015").display());
            assertEquals("50000001-8", TaxIds.validate("PY", "RUC", "50000001-8").display());
            assertEquals("12abc", TaxIds.validate("BR", "CNPJ", " 12abc ").display());
        }
    }

    @Nested
    @DisplayName("Paraguay")
    public class Paraguay {

        @Test
        @DisplayName("RUC: base, guion y dígito verificador")
        public void ruc() {
            assertValid("PY", "RUC", "50000001-8");
            assertValid("PY", "RUC", " 50000001-8 ");
            assertInvalid(TaxIdCause.CHECK_DIGIT, "PY", "RUC", "50000001-7");
            assertInvalid(TaxIdCause.STRUCTURE, "PY", "RUC", "50000001");
            assertInvalid(TaxIdCause.STRUCTURE, "PY", "RUC", "-8");
            assertInvalid(TaxIdCause.STRUCTURE, "PY", "RUC", "50000001-A");
            assertInvalid(TaxIdCause.CHARSET, "PY", "RUC", "50.000.001-8");
            assertInvalid(TaxIdCause.CHARSET, "PY", "RUC", "\u0665-8");
        }

        @Test
        @DisplayName("Cédula: solo dígitos, sin dígito verificador")
        public void cedula() {
            TaxIdResult result = TaxIds.validate("PY", "CED", "0123456");
            assertEquals(TaxIdStatus.VALID, result.status());
            assertEquals(TaxIdLevel.STRUCTURE, result.level());
            assertEquals("0123456", result.canonical());
            assertInvalid(TaxIdCause.CHARSET, "PY", "CED", "50000001-8");
            assertInvalid(TaxIdCause.CHARSET, "PY", "CED", "\u0661\u0662");
        }
    }

    @Nested
    @DisplayName("Brasil")
    public class Brasil {

        @Test
        @DisplayName("CNPJ numérico y alfanumérico con la misma regla (CA1-02)")
        public void cnpj() {
            assertValid("BR", "CNPJ", "12.ABC.345/01DE-35");
            assertInvalid(TaxIdCause.CHECK_DIGIT, "BR", "CNPJ", "12.ABC.345/01DE-36");
            Random random = new Random(1L);
            for (int i = 0; i < 5000; i++) {
                String symbols = i % 2 == 0 ? "0123456789" : "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
                String value = brazil(random(random, symbols, 12), CNPJ_1, CNPJ_2);
                assertValid("BR", "CNPJ", value);
                assertInvalid(TaxIdCause.CHECK_DIGIT, "BR", "CNPJ", wrongDigit(value));
            }
        }

        @Test
        @DisplayName("CPF: tipo distinto del CNPJ (CA1-02)")
        public void cpf() {
            assertValid("BR", "CPF", "111.444.777-35");
            Random random = new Random(2L);
            for (int i = 0; i < 5000; i++) {
                String value = brazil(random(random, "0123456789", 9), CPF_1, CPF_2);
                assertValid("BR", "CPF", value);
                assertInvalid(TaxIdCause.CHECK_DIGIT, "BR", "CPF", wrongDigit(value));
                assertInvalid(TaxIdCause.LENGTH, "BR", "CNPJ", value);
            }
            assertInvalid(TaxIdCause.LENGTH, "BR", "CPF", brazil("000000000001", CNPJ_1, CNPJ_2));
        }

        @Test
        @DisplayName("Un error solo en el primer verificador también se detecta")
        public void primerDigito() {
            assertInvalid(TaxIdCause.CHECK_DIGIT, "BR", "CPF", "111.444.777-45");
            assertInvalid(TaxIdCause.CHECK_DIGIT, "BR", "CNPJ", "12.ABC.345/01DE-45");
        }

        @Test
        @DisplayName("Un mismo dígito repetido no se rechaza: no hay fuente")
        public void repetidos() {
            assertValid("BR", "CPF", "111.111.111-11");
        }

        @ParameterizedTest
        @ValueSource(strings = {"12_ABC.345/01DE-35", "12 ABC34501DE35", "\uff112ABC34501DE35",
            "\u0131\u0131ABC34501DE35", "\u017f2ABC34501DE35"})
        @DisplayName("Símbolos no admitidos y caracteres fuera de ASCII")
        public void caracteres(String value) {
            assertInvalid(TaxIdCause.CHARSET, "BR", "CNPJ", value);
        }

        @Test
        @DisplayName("Letras donde no van")
        public void letras() {
            assertInvalid(TaxIdCause.STRUCTURE, "BR", "CNPJ", "12ABC34501DE3A");
            assertInvalid(TaxIdCause.CHARSET, "BR", "CPF", "1114447773A");
            assertInvalid(TaxIdCause.LENGTH, "BR", "CNPJ", "-");
        }
    }

    @Nested
    @DisplayName("Argentina")
    public class Argentina {

        @Test
        @DisplayName("CUIT y CUIL con cualquier prefijo; resto 1 no tiene verificador (CA1-02)")
        public void cuitCuil() {
            assertValid("AR", "CUIT", "30-00000001-5");
            Random random = new Random(3L);
            int sinVerificador = 0;
            for (int i = 0; i < 10000; i++) {
                String base = String.format("%02d", i % 100) + random(random, "0123456789", 8);
                String type = i % 200 < 100 ? "CUIT" : "CUIL";
                int digit = 11 - sum(base, CUIT) % 11;
                if (digit == 10) {
                    sinVerificador++;
                    for (int d = 0; d < 10; d++) {
                        assertInvalid(TaxIdCause.CHECK_DIGIT, "AR", type, base + d);
                    }
                    continue;
                }
                String value = base + digit % 11;
                assertValid("AR", type, value);
                assertInvalid(TaxIdCause.CHECK_DIGIT, "AR", type, wrongDigit(value));
            }
            assertTrue(sinVerificador > 0);
        }

        @Test
        @DisplayName("Longitud, letras y puntuación ajena")
        public void estructura() {
            assertInvalid(TaxIdCause.LENGTH, "AR", "CUIT", "30-0000001-5");
            assertInvalid(TaxIdCause.CHARSET, "AR", "CUIT", "30-0000000A-5");
            assertInvalid(TaxIdCause.CHARSET, "AR", "CUIL", "30.00000001.5");
        }
    }
}
