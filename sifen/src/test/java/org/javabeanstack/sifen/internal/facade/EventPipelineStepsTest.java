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

import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.SOAPBodyElement;
import jakarta.xml.soap.SOAPConstants;
import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.xml.crypto.dsig.XMLSignature;
import javax.xml.namespace.QName;
import org.javabeanstack.sifen.core.beans.EventosDE;
import org.javabeanstack.sifen.core.fields.request.event.TrGesEve;
import org.javabeanstack.sifen.internal.Constants;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Prueba permanente del armado de los eventos en {@link EventPipeline} (plan JBSSIF, Fase 7, §7.2.7, renglón 1;
 * M7-80, caso (i)): con dos eventos, si el segundo falla, el primero ya quedó firmado en el árbol y el error sale sin
 * envolver. Fija el comportamiento de la orquestación que en §7.2.6 cubría solo la comparación C, que quedó fuera de
 * la suite. No corrige nada: §7.2 mueve, §7.3 corrige.
 *
 * <p>El primer evento es {@code EV-01} de {@link CasosDePrueba}; el segundo es {@code null}, que falla antes de
 * escribir nada. El contenedor {@code gGroupGesEve} se arma con {@link MessageFactory} (SOAP 1.2) como lo arma el
 * envío de eventos. Firma con el autofirmado del módulo, por {@link FixturesSifen#configuracion()}. Las aserciones no
 * muestran el XML firmado.</p>
 */
public class EventPipelineStepsTest {

    /** El {@code TrGesEve} del caso {@code EV-01}, nuevo en cada llamada. */
    private static TrGesEve ev01() {
        for (CasosDePrueba.CasoEvento c : CasosDePrueba.eventos()) {
            if ("EV-01".equals(c.getId())) {
                return c.construir().getrGesEveList().get(0);
            }
        }
        throw new IllegalStateException("sin el evento EV-01");
    }

    /** El {@code gGroupGesEve} dentro de {@code rEnviEventoDe/dEvReg}, como el del envío de eventos. */
    private static SOAPElement gGroupGesEve() throws SOAPException {
        SOAPBodyElement rEnviEventoDe = MessageFactory.newInstance(SOAPConstants.SOAP_1_2_PROTOCOL).createMessage()
                .getSOAPBody().addBodyElement(new QName(Constants.SIFEN_NS_URI, "rEnviEventoDe"));
        rEnviEventoDe.addChildElement("dId").setTextContent("1");
        SOAPElement g = rEnviEventoDe.addChildElement("dEvReg").addChildElement("gGroupGesEve");
        g.addNamespaceDeclaration("xsi", "http://www.w3.org/2001/XMLSchema-instance");
        g.setAttributeNS("http://www.w3.org/2001/XMLSchema-instance", "xsi:schemaLocation",
                Constants.SIFEN_NS_URI_RECEP_EVENTO);
        return g;
    }

    /** (i) */
    @Test
    public void secondEventFailureLeavesTheFirstSignedAndIsNotWrapped() throws Exception {
        // Given: dos eventos; el segundo falla
        TrGesEve primero = ev01();
        List<TrGesEve> lista = new ArrayList<>();
        lista.add(primero);
        lista.add(null);
        EventosDE eventos = new EventosDE();
        eventos.setrGesEveList(lista);
        SOAPElement g = gGroupGesEve();

        // When
        Throwable t = Assertions.assertThrows(Throwable.class,
                () -> EventPipeline.write(eventos, g, FixturesSifen.configuracion()));

        // Then: el error sale sin envolver
        Assertions.assertEquals(NullPointerException.class, t.getClass(), "el error sale sin envolver");

        // Then: el primero ya quedó escrito y firmado en el árbol, y del segundo no hay nada
        NodeList ges = g.getElementsByTagNameNS("*", "rGesEve");
        Assertions.assertEquals(1, ges.getLength(), "un rGesEve: el del primero");
        NodeList firmas = g.getElementsByTagNameNS(XMLSignature.XMLNS, "Signature");
        Assertions.assertEquals(1, firmas.getLength(), "una firma: la del primero");
        Node firma = firmas.item(0);
        Assertions.assertTrue(firma.getParentNode() == ges.item(0), "la firma está en el rGesEve del primero");
        NodeList refs = ((Element) firma).getElementsByTagNameNS(XMLSignature.XMLNS, "Reference");
        Assertions.assertEquals(1, refs.getLength(), "una Reference");
        Assertions.assertTrue(Objects.equals("#" + primero.getId(), ((Element) refs.item(0)).getAttribute("URI")),
                "la firma es la del primer evento");
    }
}
