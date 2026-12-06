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
package org.javabeanstack.sifen.internal.xml.de;

import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.types.TcCondNeg;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.javabeanstack.sifen.test.casos.XmlCanonico;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * I7-21 (plan JBSSIF, §7.3.7): la lectura de {@code cCondNeg} no depende de {@link TcCondNeg#getByDescription}.
 *
 * <p>El lector de {@code gTransp} busca la condición de negociación por el código de la constante, como la escribe
 * el armado ({@code name()}), y {@code getByDescription} sigue buscando por el código, como lo heredó del fork
 * (CA7-02: la superficie heredada se comporta igual). Base: DE-23 (nota de remisión con transporte).</p>
 */
public class TcCondNegLecturaTest {

    @Test
    public void cCondNegIsReadByCode() throws Exception {
        // Given DE-23 with the incoterm FOB, written without the previous validation
        SifenConfig cfg = FixturesSifen.configuracion();
        DocumentoElectronico de = CasosDePrueba.documentos().stream()
                .filter(c -> c.getId().equals("DE-23")).findFirst().orElseThrow().construir();
        de.getgDtipDE().getgTransp().setcCondNeg(TcCondNeg.FOB);
        String xml = de.generarXml(FixturesSifen.contexto(cfg), cfg);
        Assertions.assertEquals("FOB", XmlCanonico.texto(xml, "cCondNeg"));
        // When the XML is read back
        DocumentoElectronico leido = new DocumentoElectronico(xml);
        // Then cCondNeg is FOB
        Assertions.assertEquals(TcCondNeg.FOB, leido.getgDtipDE().getgTransp().getcCondNeg());
    }

    @Test
    public void getByDescriptionIsUnchanged() {
        // Then getByDescription keeps searching by the code, not by the description (inherited behavior)
        Assertions.assertEquals(TcCondNeg.FOB, TcCondNeg.getByDescription("FOB"));
        Assertions.assertEquals(TcCondNeg.FOB, TcCondNeg.getByDescription("fob"));
        Assertions.assertNull(TcCondNeg.getByDescription(TcCondNeg.FOB.getDescripcion()));
        Assertions.assertNull(TcCondNeg.getByDescription(null));
    }
}
