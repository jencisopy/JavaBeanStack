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

import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TgGrupPolSeg;
import org.javabeanstack.sifen.core.fields.request.de.TgGrupSeg;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gGrupSeg}, sector de seguros (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la escritura de
 * {@code TgGrupSeg.setupSOAPElements}, sin cambios. Cada póliza se escribe con {@link TgGrupPolSegXml}.
 */
public final class TgGrupSegXml {

    private static final String G_GRUP_SEG = "gGrupSeg";
    private static final String D_COD_EMP_SEG = "dCodEmpSeg";
    private static final String G_GRUP_POL_SEG = "gGrupPolSeg";

    private TgGrupSegXml() {
    }

    /**
     * Escribe {@code gGrupSeg} dentro de {@code gCamEsp}: el código de la empresa, si no es nulo, y una
     * {@code gGrupPolSeg} por cada póliza de la lista.
     *
     * @param gGrupSeg el grupo.
     * @param gCamEsp  elemento padre.
     * @param out      escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin la lista de pólizas o con una póliza nula, como hoy.
     */
    public static void write(TgGrupSeg gGrupSeg, SOAPElement gCamEsp, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gGrupSeg); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gCamEsp, G_GRUP_SEG);
        if (gGrupSeg.getdCodEmpSeg() != null)
            out.text(out.add(g, D_COD_EMP_SEG), gGrupSeg.getdCodEmpSeg());

        for (TgGrupPolSeg gGrupPolSeg : gGrupSeg.getgGrupPolSegList()) {
            TgGrupPolSegXml.write(gGrupPolSeg, g, out);
        }
    }

    /**
     * Lee {@code gGrupSeg} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgGrupSeg.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gGrupSeg}.
     * @return el grupo leído.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static TgGrupSeg read(Node node) throws SifenException {
        return XmlIn.read(node, TgGrupSeg::new, TgGrupSegXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gGrupSeg}: era el cuerpo de {@code TgGrupSeg.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo y lee los grupos hijos con su
     * clase {@code Xml}. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gGrupSeg el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static void readChild(TgGrupSeg gGrupSeg, Node value) throws SifenException {
        if (value.getLocalName().equals(D_COD_EMP_SEG)) {
            gGrupSeg.setdCodEmpSeg(XmlIn.text(value));
        } else if (value.getLocalName().equals(G_GRUP_POL_SEG)) {
            {
                List<TgGrupPolSeg> gGrupPolSegList = gGrupSeg.getgGrupPolSegList();
                if (gGrupPolSegList == null) {
                    gGrupPolSegList = new ArrayList<>();
                    gGrupSeg.setgGrupPolSegList(gGrupPolSegList);
                }
                gGrupPolSegList.add(TgGrupPolSegXml.read(value));
            }
        }
    }
}
