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
package org.javabeanstack.data;

import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Transient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas unitarias puras de {@link DataInfo#isLobField(Class, String)},
 * {@link DataInfo#isTransientField(Class, String)} y
 * {@link DataUtil#lobToLowerTextSql(String, String)} (plan {@code ACTFIJ},
 * §9.1.1).
 */
class DataInfoLobAndTransientTest {

    public static class BaseActivoStub extends DataRow {
        private String heredadoPersistente;
        @Lob
        private String heredadoLob;
        @Transient
        private String heredadoTransient;
    }

    public static class BienStub extends BaseActivoStub {
        @Id
        private Long idbien;
        private String codigo;
        @Lob
        private String nombredetallado;
        private String lobEnGetter;
        @Transient
        private String estadoResumen;
        private transient String cacheTemporal;
        private String persistenteConGetterTransient;

        @Lob
        public String getLobEnGetter() {
            return lobEnGetter;
        }

        @Transient
        public String getPersistenteConGetterTransient() {
            return persistenteConGetterTransient;
        }

        @Transient
        public String getSoloGetterCalculado() {
            return "Activo";
        }
    }

    public static class AjusteStub extends DataRow {
        @Id
        private Long idajuste;
        private BienStub itemactivofijonro;
        @Lob
        private String descripcion;
        @Transient
        private BienStub bienTemporal;
    }

    public static class ContenedorNivel3Stub extends DataRow {
        @Id
        private Long idcontenedor;
        private AjusteStub ajuste;
    }

    @Test
    @DisplayName("isLobField detecta @Lob en campos simples, getters, superclases y rutas anidadas de 2 y 3 niveles")
    void testIsLobField() {
        assertTrue(DataInfo.isLobField(BienStub.class, "nombredetallado"));
        assertTrue(DataInfo.isLobField(BienStub.class, "NOMBREDETALLADO"));
        assertTrue(DataInfo.isLobField(BienStub.class, "lobEnGetter"));
        assertTrue(DataInfo.isLobField(BienStub.class, "heredadoLob"));
        assertTrue(DataInfo.isLobField(AjusteStub.class, "descripcion"));
        assertTrue(DataInfo.isLobField(AjusteStub.class, "itemactivofijonro.nombredetallado"));
        assertTrue(DataInfo.isLobField(AjusteStub.class, "ITEMACTIVOFIJONRO.NOMBREDETALLADO"));
        assertTrue(DataInfo.isLobField(AjusteStub.class, "itemactivofijonro.lobEnGetter"));
        assertTrue(DataInfo.isLobField(ContenedorNivel3Stub.class, "ajuste.itemactivofijonro.nombredetallado"));

        assertFalse(DataInfo.isLobField(BienStub.class, "codigo"));
        assertFalse(DataInfo.isLobField(BienStub.class, "estadoResumen"));
        assertFalse(DataInfo.isLobField(BienStub.class, "noexiste"));
        assertFalse(DataInfo.isLobField(AjusteStub.class, "itemactivofijonro.codigo"));
        assertFalse(DataInfo.isLobField(AjusteStub.class, "bienTemporal.nombredetallado"));
        assertFalse(DataInfo.isLobField(AjusteStub.class, "itemactivofijonro..nombredetallado"));
        assertFalse(DataInfo.isLobField(BienStub.class, "nombredetallado."));
        assertFalse(DataInfo.isLobField(null, "nombredetallado"));
        assertFalse(DataInfo.isLobField(BienStub.class, null));
        assertFalse(DataInfo.isLobField(BienStub.class, "   "));
    }

    @Test
    @DisplayName("isTransientField detecta campos inexistentes, transient Java, @Transient en campo/getter y tramos anidados")
    void testIsTransientField() {
        // Persistentes (simples, heredados y anidados de 2 y 3 niveles, case-insensitive)
        assertFalse(DataInfo.isTransientField(BienStub.class, "idbien"));
        assertFalse(DataInfo.isTransientField(BienStub.class, "codigo"));
        assertFalse(DataInfo.isTransientField(BienStub.class, "CODIGO"));
        assertFalse(DataInfo.isTransientField(BienStub.class, "nombredetallado"));
        assertFalse(DataInfo.isTransientField(BienStub.class, "heredadoPersistente"));
        assertFalse(DataInfo.isTransientField(AjusteStub.class, "itemactivofijonro.codigo"));
        assertFalse(DataInfo.isTransientField(AjusteStub.class, "ITEMACTIVOFIJONRO.NOMBREDETALLADO"));
        assertFalse(DataInfo.isTransientField(ContenedorNivel3Stub.class, "ajuste.itemactivofijonro.codigo"));

        // Transitorios o inexistentes
        assertTrue(DataInfo.isTransientField(BienStub.class, "estadoResumen"));
        assertTrue(DataInfo.isTransientField(BienStub.class, "ESTADORESUMEN"));
        assertTrue(DataInfo.isTransientField(BienStub.class, "cacheTemporal"));
        assertTrue(DataInfo.isTransientField(BienStub.class, "persistenteConGetterTransient"));
        assertTrue(DataInfo.isTransientField(BienStub.class, "soloGetterCalculado"));
        assertTrue(DataInfo.isTransientField(BienStub.class, "heredadoTransient"));
        assertTrue(DataInfo.isTransientField(BienStub.class, "noexiste"));
        assertTrue(DataInfo.isTransientField(BienStub.class, "action")); // interno de DataRow
        assertTrue(DataInfo.isTransientField(AjusteStub.class, "itemactivofijonro.estadoResumen"));
        assertTrue(DataInfo.isTransientField(AjusteStub.class, "itemactivofijonro.noexiste"));
        assertTrue(DataInfo.isTransientField(AjusteStub.class, "bienTemporal.codigo"));
        assertTrue(DataInfo.isTransientField(AjusteStub.class, "itemactivofijonro..codigo"));
        assertTrue(DataInfo.isTransientField(BienStub.class, "codigo."));
        assertTrue(DataInfo.isTransientField(ContenedorNivel3Stub.class, "ajuste.bienTemporal.codigo"));
        assertTrue(DataInfo.isTransientField(null, "codigo"));
        assertTrue(DataInfo.isTransientField(BienStub.class, null));
        assertTrue(DataInfo.isTransientField(BienStub.class, ""));
    }

    @Test
    @DisplayName("DataUtil.lobToTextSql y lobToLowerTextSql generan expresión SQL portable sin truncamiento a 500 caracteres")
    void testLobToLowerTextSql() {
        assertEquals("cast(a.nombredetallado as varchar(max))",
                DataUtil.lobToTextSql("SQLSERVER", "a.nombredetallado"));
        assertEquals("cast(a.nombredetallado as text)",
                DataUtil.lobToTextSql("PostgreSQL", "a.nombredetallado"));
        assertEquals("dbms_lob.substr(a.nombredetallado, 4000, 1)",
                DataUtil.lobToTextSql("ORACLE", "a.nombredetallado"));

        assertEquals("lower(coalesce(cast(a.nombredetallado as varchar(max)), ''))",
                DataUtil.lobToLowerTextSql("SQLSERVER", "a.nombredetallado"));
        assertEquals("lower(coalesce(cast(a.nombredetallado as varchar(max)), ''))",
                DataUtil.lobToLowerTextSql("Microsoft SQL Server", "a.nombredetallado"));
        assertEquals("lower(coalesce(cast(a.nombredetallado as varchar(max)), ''))",
                DataUtil.lobToLowerTextSql(null, "a.nombredetallado"));
        assertEquals("lower(coalesce(cast(a.nombredetallado as text), ''))",
                DataUtil.lobToLowerTextSql("POSTGRES", "a.nombredetallado"));
        assertEquals("lower(coalesce(cast(a.nombredetallado as text), ''))",
                DataUtil.lobToLowerTextSql("PostgreSQL", "a.nombredetallado"));
        assertEquals("lower(coalesce(dbms_lob.substr(a.nombredetallado, 4000, 1), ''))",
                DataUtil.lobToLowerTextSql("ORACLE", "a.nombredetallado"));
        assertEquals("lower(coalesce(dbms_lob.substr(a.nombredetallado, 4000, 1), ''))",
                DataUtil.lobToLowerTextSql("ORACLE8", "a.nombredetallado"));
    }
}
