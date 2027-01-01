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
package org.javabeanstack.sifen.internal.xml;

import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.SOAPElement;
import java.util.ArrayList;
import java.util.List;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeTr;
import org.javabeanstack.sifen.core.types.TdMotEv;
import org.javabeanstack.sifen.core.types.TiNatRec;
import org.javabeanstack.sifen.core.types.TiTipDocRec;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeTrXml;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Node;

/**
 * Escritura del cambio de transportista en {@code rGeVeTr} (plan SIFEVT, E6-01, D48): el RUC y su dígito van solo
 * con un contribuyente. Vacíos, el esquema de la DNIT los rechaza ({@code tRuc}, {@code tDVer}) y la norma no los
 * admite (GET016c, 4317).
 */
public class TrGeVeTrXmlTest {

    @Test
    public void elTransportistaSinRucNoLlevaRucNiDigito() throws Exception {
        TrGeVeTr t = transportista(TiNatRec.NO_CONTRIBUYENTE);
        t.setiTipIDTrans(TiTipDocRec.CEDULA_PARAGUAYA);
        t.setdNumIDTrans("1234567");
        Assertions.assertEquals(List.of("Id", "dMotEv", "iNatTrans", "dNomTrans", "iTipIDTrans", "dDTipIDTrans",
                "dNumIDTrans"), hijos(t));
    }

    @Test
    public void elTransportistaConRucLlevaRucYDigito() throws Exception {
        TrGeVeTr t = transportista(TiNatRec.CONTRIBUYENTE);
        t.setdRucTrans("80123456");
        t.setdDVTrans("5");
        Assertions.assertEquals(List.of("Id", "dMotEv", "iNatTrans", "dRucTrans", "dDVTrans", "dNomTrans"), hijos(t));
    }

    private static TrGeVeTr transportista(TiNatRec naturaleza) {
        TrGeVeTr t = new TrGeVeTr();
        t.setId(CasosDePrueba.CDC_FACTURA_SIMPLE);
        t.setdMotEv(TdMotEv.CAMBIO_TRANSPORTISTA);
        t.setiNatTrans(naturaleza);
        t.setdNomTrans("TRANSPORTISTA FICTICIO");
        return t;
    }

    /** Nombres de los hijos de {@code rGeVeTr}, en orden; ninguno puede estar vacío. */
    private static List<String> hijos(TrGeVeTr t) throws Exception {
        SOAPElement grupo = MessageFactory.newInstance().createMessage().getSOAPBody().addChildElement("gGroupTiEvt");
        TrGeVeTrXml.write(t, grupo, new XmlOut());
        List<String> out = new ArrayList<>();
        for (Node n = grupo.getFirstChild().getFirstChild(); n != null; n = n.getNextSibling()) {
            Assertions.assertFalse(n.getTextContent().isBlank(), n.getNodeName() + " vacío");
            out.add(n.getNodeName());
        }
        return out;
    }
}
