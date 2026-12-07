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
package org.javabeanstack.sifen.internal.facade;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.entrada.EntradaDE;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.test.casos.CasosEntrada;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@code ISifenClient.toDocument(EntradaDE)} y su fachada (plan JBSENT, §3.2, CA3-01, CA3-02; D43).
 */
public class EntradaDEFacadeTest {
    private static ISifenClient cliente;

    @BeforeAll
    public static void configurar() throws Exception {
        cliente = SifenClient.create(FixturesSifen.configuracion());
    }

    @AfterAll
    public static void cerrar() {
        cliente.close();
    }

    /** CA3-02: dos toDocument de la misma entrada dan dos objetos distintos con el dCodSeg de la entrada. */
    @Test
    public void dosConversionesDanDocumentosDistintosConElMismoCodigo() throws Exception {
        EntradaDE entrada = CasosEntrada.de01().codigoSeguridad(null).build();
        DocumentoElectronico uno = cliente.toDocument(entrada);
        DocumentoElectronico dos = cliente.toDocument(entrada);
        Assertions.assertNotSame(uno, dos);
        Assertions.assertNotSame(uno.getgDtipDE().getgCamItemList(), dos.getgDtipDE().getgCamItemList());
        Assertions.assertEquals(entrada.getCodigoSeguridad(), uno.getgOpeDE().getdCodSeg());
        Assertions.assertEquals(entrada.getCodigoSeguridad(), dos.getgOpeDE().getdCodSeg());
        Assertions.assertEquals(uno.obtenerCDC(), dos.obtenerCDC(), "el mismo CDC");
        // modificar uno por Tg* no toca al otro
        uno.getgDtipDE().getgCamItemList().clear();
        Assertions.assertEquals(2, dos.getgDtipDE().getgCamItemList().size());
    }

    /** CA3-02: dos build() sin codigoSeguridad dan códigos distintos; con él, iguales. */
    @Test
    public void elCodigoCambiaConCadaBuildSalvoQueSeFije() throws Exception {
        EntradaDE.Builder sinCodigo = CasosEntrada.de01().codigoSeguridad(null);
        EntradaDE a = sinCodigo.build();
        EntradaDE b = sinCodigo.build();
        Assertions.assertNotEquals(a.getCodigoSeguridad(), b.getCodigoSeguridad());
        Assertions.assertNotEquals(cliente.toDocument(a).getgOpeDE().getdCodSeg(), cliente.toDocument(b).getgOpeDE().getdCodSeg());
        EntradaDE.Builder conCodigo = CasosEntrada.de01();
        Assertions.assertEquals(cliente.toDocument(conCodigo.build()).getgOpeDE().getdCodSeg(),
                cliente.toDocument(conCodigo.build()).getgOpeDE().getdCodSeg());
        Assertions.assertEquals("000000001", cliente.toDocument(conCodigo.build()).getgOpeDE().getdCodSeg());
    }

    /** El documento de toDocument no está firmado ni tiene CDC cargado: es la conversión literal. */
    @Test
    public void elDocumentoNoEstaFirmado() throws Exception {
        DocumentoElectronico de = cliente.toDocument(CasosEntrada.de01().build());
        Assertions.assertNull(de.getId());
        Assertions.assertNull(de.getEnlaceQR());
    }
}
