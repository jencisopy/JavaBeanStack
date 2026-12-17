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
package org.javabeanstack.report;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import org.javabeanstack.data.IDataQueryModel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas unitarias de los helpers reutilizables de preferencias, normalización
 * de {@code ORDER BY} y construcción de filas {@link IDataQueryModel} en
 * {@link DataReport}.
 */
class DataReportPreferenceAndRowTest {

    /**
     * Subclase mínima de prueba para configurar libremente {@code preference1}
     * y {@code preference2}.
     */
    static class SampleReport extends DataReport {

        void setPreferences(Map<String, Object> pref1, Map<String, Object> pref2) {
            this.preference1 = pref1;
            this.preference2 = pref2;
        }
    }

    @Test
    void preference1PrevaleceSobrePreference2YSoportaFallbackCuandoEsNull() {
        SampleReport report = new SampleReport();
        Map<String, Object> pref1 = new HashMap<>();
        Map<String, Object> pref2 = new HashMap<>();

        pref1.put("Moneda", 2L);
        pref1.put("ClaveNulaEnPref1", null);
        pref2.put("moneda", 1L);
        pref2.put("clavenulaenpref1", "RESPALDO_PREF2");
        pref2.put("SoloEnPref2", "VALOR_2");

        report.setPreferences(pref1, pref2);

        assertEquals(2L, report.getPreference("moneda"));
        assertEquals(2L, report.getPreference("MONEDA"));
        assertEquals("RESPALDO_PREF2", report.getPreference("ClaveNulaEnPref1"));
        assertEquals("VALOR_2", report.getPreference("soloenpref2"));
        assertNull(report.getPreference("inexistente"));
    }

    @Test
    void busquedaCaseInsensitiveFuncionaEnHashMapComunYTreeMapYMapasNulos() {
        SampleReport report = new SampleReport();
        Map<String, Object> hashPref1 = new HashMap<>();
        hashPref1.put(null, "IGNORADO");
        hashPref1.put("FechaInicial", LocalDate.of(2026, 1, 1));
        hashPref1.put("incluirCuentaResultado", Boolean.TRUE);

        Map<String, Object> treePref2 = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        treePref2.put("NivelMaximo", 5);

        report.setPreferences(hashPref1, treePref2);

        assertEquals(LocalDate.of(2026, 1, 1), report.getPreference("fechainicial"));
        assertEquals(LocalDate.of(2026, 1, 1), report.getPreference("  FECHAINICIAL  "));
        assertEquals(Boolean.TRUE, report.getPreference("INCLUIRCUENTARESULTADO"));
        assertEquals(5, report.getPreference("nivelmaximo"));

        assertNull(report.getPreference(null));
        assertNull(report.getPreference(""));
        assertNull(report.getPreference("   "));

        report.setPreferences(null, treePref2);
        assertEquals(5, report.getPreference("NIVELMAXIMO"));

        report.setPreferences(null, null);
        assertNull(report.getPreference("NIVELMAXIMO"));
    }

    @Test
    void getStringPreferenceConvierteTiposYRespetaDefaultEnNull() {
        SampleReport report = new SampleReport();
        Map<String, Object> pref1 = new HashMap<>();
        pref1.put("texto", "Analítico");
        pref1.put("vacio", "");
        pref1.put("numero", 4050L);
        pref1.put("nulo", null);
        report.setPreferences(pref1, null);

        assertEquals("Analítico", report.getStringPreference("TEXTO", "DEF"));
        assertEquals("", report.getStringPreference("VACIO", "DEF"));
        assertEquals("4050", report.getStringPreference("NUMERO", "DEF"));
        assertEquals("DEF", report.getStringPreference("NULO", "DEF"));
        assertEquals("DEF", report.getStringPreference("AUSENTE", "DEF"));
        assertNull(report.getStringPreference("AUSENTE", null));
    }

    @Test
    void getBooleanPreferenceCubreBooleanosNumerosCadenasYBordes() {
        SampleReport report = new SampleReport();
        Map<String, Object> pref1 = new HashMap<>();
        pref1.put("bTrue", Boolean.TRUE);
        pref1.put("bFalse", Boolean.FALSE);
        pref1.put("nUno", 1);
        pref1.put("nNegativo", -3);
        pref1.put("nLongAlto", 1L << 32);
        pref1.put("nDecimalPos", new BigDecimal("0.05"));
        pref1.put("nBigIntUno", BigInteger.ONE);
        pref1.put("nCero", 0);
        pref1.put("nDecimalCero", new BigDecimal("0.00"));
        pref1.put("nBigIntCero", BigInteger.ZERO);
        pref1.put("nDoubleCero", 0.0d);
        pref1.put("nNaN", Double.NaN);

        pref1.put("sTrue", " TRUE ");
        pref1.put("sUno", "1");
        pref1.put("sS", "s");
        pref1.put("sSi", "Si");
        pref1.put("sSiTilde", "SÍ");
        pref1.put("sT", "T");
        pref1.put("sY", "y");
        pref1.put("sYes", "YES");

        pref1.put("sFalse", " false ");
        pref1.put("sCero", "0");
        pref1.put("sN", "N");
        pref1.put("sNo", "no");
        pref1.put("sF", "f");
        pref1.put("charS", 'S');
        pref1.put("charN", 'N');

        pref1.put("sVacio", "   ");
        pref1.put("sInvalido", "quizas");
        pref1.put("sDos", "2");
        report.setPreferences(pref1, null);

        assertTrue(report.getBooleanPreference("bTrue", false));
        assertFalse(report.getBooleanPreference("bFalse", true));
        assertTrue(report.getBooleanPreference("nUno", false));
        assertTrue(report.getBooleanPreference("nNegativo", false));
        assertTrue(report.getBooleanPreference("nLongAlto", false));
        assertTrue(report.getBooleanPreference("nDecimalPos", false));
        assertTrue(report.getBooleanPreference("nBigIntUno", false));
        assertFalse(report.getBooleanPreference("nCero", true));
        assertFalse(report.getBooleanPreference("nDecimalCero", true));
        assertFalse(report.getBooleanPreference("nBigIntCero", true));
        assertFalse(report.getBooleanPreference("nDoubleCero", true));
        assertTrue(report.getBooleanPreference("nNaN", true));
        assertFalse(report.getBooleanPreference("nNaN", false));

        assertTrue(report.getBooleanPreference("sTrue", false));
        assertTrue(report.getBooleanPreference("sUno", false));
        assertTrue(report.getBooleanPreference("sS", false));
        assertTrue(report.getBooleanPreference("sSi", false));
        assertTrue(report.getBooleanPreference("sSiTilde", false));
        assertTrue(report.getBooleanPreference("sT", false));
        assertTrue(report.getBooleanPreference("sY", false));
        assertTrue(report.getBooleanPreference("sYes", false));
        assertTrue(report.getBooleanPreference("charS", false));

        assertFalse(report.getBooleanPreference("sFalse", true));
        assertFalse(report.getBooleanPreference("sCero", true));
        assertFalse(report.getBooleanPreference("sN", true));
        assertFalse(report.getBooleanPreference("sNo", true));
        assertFalse(report.getBooleanPreference("sF", true));
        assertFalse(report.getBooleanPreference("charN", true));

        assertTrue(report.getBooleanPreference("sVacio", true));
        assertFalse(report.getBooleanPreference("sVacio", false));
        assertTrue(report.getBooleanPreference("sInvalido", true));
        assertFalse(report.getBooleanPreference("sDos", false));
        assertTrue(report.getBooleanPreference("ausente", true));
    }

    @Test
    void getIntPreferenceYGetLongPreferenceConviertenNumerosCadenasYProtegenOverflow() {
        SampleReport report = new SampleReport();
        Map<String, Object> pref1 = new HashMap<>();
        pref1.put("entero", 8);
        pref1.put("corto", (short) 4);
        pref1.put("byteVal", (byte) 2);
        pref1.put("largoChico", 16L);
        pref1.put("largoMax", Long.MAX_VALUE);
        pref1.put("bigDecimalEntero", new BigDecimal("25.00"));
        pref1.put("bigDecimalFraccion", new BigDecimal("25.50"));
        pref1.put("bigIntExacto", BigInteger.valueOf(123456L));
        pref1.put("bigIntGigante", new BigInteger("99999999999999999999999999999"));
        pref1.put("doubleEntero", 12.0d);
        pref1.put("doubleFraccion", 12.25d);
        pref1.put("doubleNaN", Double.NaN);
        pref1.put("strEspacios", "  -42  ");
        pref1.put("strDecimalCero", " 100.00 ");
        pref1.put("strDecimalFraccion", "100.75");
        pref1.put("strVacio", "   ");
        pref1.put("strInvalido", "N/A");
        report.setPreferences(pref1, null);

        assertEquals(8, report.getIntPreference("entero", -1));
        assertEquals(4, report.getIntPreference("corto", -1));
        assertEquals(2, report.getIntPreference("byteVal", -1));
        assertEquals(16, report.getIntPreference("largoChico", -1));
        assertEquals(-1, report.getIntPreference("largoMax", -1));
        assertEquals(25, report.getIntPreference("bigDecimalEntero", -1));
        assertEquals(-1, report.getIntPreference("bigDecimalFraccion", -1));
        assertEquals(123456, report.getIntPreference("bigIntExacto", -1));
        assertEquals(-1, report.getIntPreference("bigIntGigante", -1));
        assertEquals(12, report.getIntPreference("doubleEntero", -1));
        assertEquals(-1, report.getIntPreference("doubleFraccion", -1));
        assertEquals(-1, report.getIntPreference("doubleNaN", -1));
        assertEquals(-42, report.getIntPreference("strEspacios", -1));
        assertEquals(100, report.getIntPreference("strDecimalCero", -1));
        assertEquals(-1, report.getIntPreference("strDecimalFraccion", -1));
        assertEquals(-1, report.getIntPreference("strVacio", -1));
        assertEquals(-1, report.getIntPreference("strInvalido", -1));
        assertEquals(99, report.getIntPreference("ausente", 99));

        assertEquals(8L, report.getLongPreference("entero", -1L));
        assertEquals(4L, report.getLongPreference("corto", -1L));
        assertEquals(Long.MAX_VALUE, report.getLongPreference("largoMax", -1L));
        assertEquals(25L, report.getLongPreference("bigDecimalEntero", -1L));
        assertEquals(-1L, report.getLongPreference("bigDecimalFraccion", -1L));
        assertEquals(123456L, report.getLongPreference("bigIntExacto", -1L));
        assertEquals(-1L, report.getLongPreference("bigIntGigante", -1L));
        assertEquals(12L, report.getLongPreference("doubleEntero", -1L));
        assertEquals(-1L, report.getLongPreference("doubleFraccion", -1L));
        assertEquals(-42L, report.getLongPreference("strEspacios", -1L));
        assertEquals(100L, report.getLongPreference("strDecimalCero", -1L));
        assertEquals(-1L, report.getLongPreference("strDecimalFraccion", -1L));
        assertEquals(-1L, report.getLongPreference("strVacio", -1L));
        assertEquals(-1L, report.getLongPreference("strInvalido", -1L));
        assertEquals(77L, report.getLongPreference("ausente", 77L));
    }

    @Test
    void getDecimalPreferenceEvitaArtefactosBinariosYSoportaCifrasGrandes() {
        SampleReport report = new SampleReport();
        BigDecimal montoGrande = new BigDecimal("85432100999.75");
        Map<String, Object> pref1 = new HashMap<>();
        pref1.put("bd", montoGrande);
        pref1.put("bigInt", new BigInteger("50000000000"));
        pref1.put("longVal", 7800L);
        pref1.put("intVal", 10);
        pref1.put("doubleVal", 7850.15d);
        pref1.put("doubleNaN", Double.NaN);
        pref1.put("doubleInf", Double.POSITIVE_INFINITY);
        pref1.put("strVal", "  7780.25  ");
        pref1.put("strVacio", " ");
        pref1.put("strInvalido", "abc");
        report.setPreferences(pref1, null);

        assertSame(montoGrande, report.getDecimalPreference("bd", BigDecimal.ZERO));
        assertEquals(new BigDecimal("50000000000"), report.getDecimalPreference("bigInt", BigDecimal.ZERO));
        assertEquals(BigDecimal.valueOf(7800L), report.getDecimalPreference("longVal", BigDecimal.ZERO));
        assertEquals(BigDecimal.valueOf(10L), report.getDecimalPreference("intVal", BigDecimal.ZERO));
        assertEquals(new BigDecimal("7850.15"), report.getDecimalPreference("doubleVal", BigDecimal.ZERO));
        assertEquals(BigDecimal.ONE, report.getDecimalPreference("doubleNaN", BigDecimal.ONE));
        assertEquals(BigDecimal.ONE, report.getDecimalPreference("doubleInf", BigDecimal.ONE));
        assertEquals(new BigDecimal("7780.25"), report.getDecimalPreference("strVal", BigDecimal.ZERO));
        assertEquals(BigDecimal.TEN, report.getDecimalPreference("strVacio", BigDecimal.TEN));
        assertEquals(BigDecimal.TEN, report.getDecimalPreference("strInvalido", BigDecimal.TEN));
        assertNull(report.getDecimalPreference("ausente", null));
    }

    @Test
    void getDateTimePreferenceConvierteTodosLosTiposTemporalesYManejaInvalidos() {
        SampleReport report = new SampleReport();
        LocalDateTime fallback = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime exactLdt = LocalDateTime.of(2026, 12, 31, 18, 45, 30);
        LocalDate localDate = LocalDate.of(2026, 6, 15);
        java.sql.Date sqlDate = java.sql.Date.valueOf(LocalDate.of(2026, 7, 20));
        Timestamp timestamp = Timestamp.valueOf(LocalDateTime.of(2026, 8, 10, 9, 15, 20));
        Instant instant = Instant.parse("2026-09-05T12:00:00Z");
        LocalDateTime expectedFromInstant = instant.atZone(ZoneId.systemDefault()).toLocalDateTime();
        Date utilDate = new Date(instant.toEpochMilli());
        OffsetDateTime offsetDateTime = OffsetDateTime.of(2026, 10, 1, 14, 20, 0, 0, ZoneOffset.ofHours(-3));
        ZonedDateTime zonedDateTime = ZonedDateTime.of(2026, 11, 2, 16, 10, 5, 0, ZoneId.of("UTC"));

        Map<String, Object> pref1 = new HashMap<>();
        pref1.put("ldt", exactLdt);
        pref1.put("ld", localDate);
        pref1.put("sqlDate", sqlDate);
        pref1.put("ts", timestamp);
        pref1.put("instant", instant);
        pref1.put("utilDate", utilDate);
        pref1.put("odt", offsetDateTime);
        pref1.put("zdt", zonedDateTime);
        pref1.put("isoDate", " 2026-03-15 ");
        pref1.put("isoDateTime", "2026-03-15T11:22:33");
        pref1.put("isoSpaceDateTime", "2026-03-15 11:22:33");
        pref1.put("isoOffset", "2026-03-15T11:22:33-03:00");
        pref1.put("vacio", "   ");
        pref1.put("invalido", "no-es-fecha");
        pref1.put("otroObjeto", new Object());
        report.setPreferences(pref1, null);

        assertEquals(exactLdt, report.getDateTimePreference("LDT", fallback));
        assertEquals(LocalDateTime.of(2026, 6, 15, 0, 0), report.getDateTimePreference("ld", fallback));
        assertEquals(LocalDateTime.of(2026, 7, 20, 0, 0), report.getDateTimePreference("sqlDate", fallback));
        assertEquals(LocalDateTime.of(2026, 8, 10, 9, 15, 20), report.getDateTimePreference("ts", fallback));
        assertEquals(expectedFromInstant, report.getDateTimePreference("instant", fallback));
        assertEquals(expectedFromInstant, report.getDateTimePreference("utilDate", fallback));
        assertEquals(LocalDateTime.of(2026, 10, 1, 14, 20, 0), report.getDateTimePreference("odt", fallback));
        assertEquals(LocalDateTime.of(2026, 11, 2, 16, 10, 5), report.getDateTimePreference("zdt", fallback));
        assertEquals(LocalDateTime.of(2026, 3, 15, 0, 0), report.getDateTimePreference("isoDate", fallback));
        assertEquals(LocalDateTime.of(2026, 3, 15, 11, 22, 33), report.getDateTimePreference("isoDateTime", fallback));
        assertEquals(LocalDateTime.of(2026, 3, 15, 11, 22, 33), report.getDateTimePreference("isoSpaceDateTime", fallback));
        assertEquals(LocalDateTime.of(2026, 3, 15, 11, 22, 33), report.getDateTimePreference("isoOffset", fallback));
        assertEquals(fallback, report.getDateTimePreference("vacio", fallback));
        assertEquals(fallback, report.getDateTimePreference("invalido", fallback));
        assertEquals(fallback, report.getDateTimePreference("otroObjeto", fallback));
        assertEquals(fallback, report.getDateTimePreference("ausente", fallback));
        assertNull(report.getDateTimePreference("ausente", null));
    }

    @Test
    void normalizeOrderByLimpiaComasEspaciosYPreservaExpresionesConParentesis() {
        assertEquals("codigo asc", DataReport.normalizeOrderBy(null, "codigo asc"));
        assertEquals("codigo asc", DataReport.normalizeOrderBy("", "codigo asc"));
        assertEquals("codigo asc", DataReport.normalizeOrderBy("   ", "codigo asc"));
        assertEquals("codigo asc", DataReport.normalizeOrderBy(" , , , ", "codigo asc"));
        assertNull(DataReport.normalizeOrderBy(" , , ", null));

        assertEquals("codigo", DataReport.normalizeOrderBy("  codigo  ", "id"));
        assertEquals("fecha asc, nro desc",
                DataReport.normalizeOrderBy(" ,, fecha asc ,  nro desc  , , ", "id"));
        assertEquals("coalesce(a.codigo, b.codigo, 'A,B') asc, a.fecha desc",
                DataReport.normalizeOrderBy(" , coalesce(a.codigo, b.codigo, 'A,B') asc , , a.fecha desc , ", "id"));
    }

    @Test
    void newQueryModelRowPermiteAccesoCaseInsensitiveMutacionYCopiaDefensiva() {
        String[] cols = {" codigo ", "nombre", "saldo"};
        Object[] vals = {"01.01.01", "Caja Central", new BigDecimal("65000000000.00")};

        IDataQueryModel row = DataReport.newQueryModelRow(cols, vals);
        assertNotNull(row);

        // Mutar arreglos originales no debe alterar la fila creada
        cols[0] = "corrupto";
        vals[0] = "99.99";

        assertEquals("codigo", row.getColumnName(0));
        assertEquals("01.01.01", row.getColumn(0));
        assertEquals("01.01.01", row.getColumn("codigo"));
        assertEquals("01.01.01", row.getColumn("CODIGO"));
        assertEquals("Caja Central", row.getColumnStr("Nombre"));
        assertEquals(new BigDecimal("65000000000.00"), row.getColumnNumber("SALDO"));
        assertTrue(row.isColumnExist("SALDO"));
        assertFalse(row.isColumnExist("inexistente"));

        // Mutación por nombre y por índice sin afectar arreglo externo
        row.setColumn("NOMBRE", "Caja Principal");
        row.setColumn(2, new BigDecimal("70000000000.00"));
        assertEquals("Caja Principal", row.getColumn(1));
        assertEquals(new BigDecimal("70000000000.00"), row.getColumn("saldo"));
        assertEquals("Caja Central", vals[1]);

        // Arreglo tipado String[] pasado como Object[] no debe causar ArrayStoreException al mutar con otro tipo
        String[] typedValues = {"01", "100"};
        IDataQueryModel fromTypedArray = DataReport.newQueryModelRow(
                new String[]{"codigo", "importe"}, (Object[]) typedValues);
        fromTypedArray.setColumn("importe", new BigDecimal("250.50"));
        assertEquals(new BigDecimal("250.50"), fromTypedArray.getColumn(1));

        // Fila de una columna con valor nulo explícito (Object) null
        IDataQueryModel singleNull = DataReport.newQueryModelRow(new String[]{"detalle"}, (Object) null);
        assertNull(singleNull.getColumn("detalle"));
        assertNull(singleNull.getColumn(0));
    }

    @Test
    void newQueryModelRowRechazaEntradasNulasNombresVaciosYLongitudesDistintas() {
        assertThrows(IllegalArgumentException.class,
                () -> DataReport.newQueryModelRow(null, "A"));
        assertThrows(IllegalArgumentException.class,
                () -> DataReport.newQueryModelRow(new String[]{"col1"}, (Object[]) null));
        assertThrows(IllegalArgumentException.class,
                () -> DataReport.newQueryModelRow(new String[]{null}, "A"));
        assertThrows(IllegalArgumentException.class,
                () -> DataReport.newQueryModelRow(new String[]{"   "}, "A"));
        assertThrows(IllegalArgumentException.class,
                () -> DataReport.newQueryModelRow(new String[]{"c1", "c2"}, "soloUno"));
        assertThrows(IllegalArgumentException.class,
                () -> DataReport.newQueryModelRow(new String[]{"c1"}, "v1", "v2"));
    }
}
