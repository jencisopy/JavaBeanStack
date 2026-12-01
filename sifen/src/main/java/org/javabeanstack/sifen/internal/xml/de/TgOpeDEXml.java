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
import org.javabeanstack.sifen.core.fields.request.de.TgOpeDE;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TTipEmi;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo B001 {@code gOpeDE}, campos inherentes a la operación del DE (plan JBSSIF, Fase 7, §7.2.3, lote (a)). Era
 * la escritura de {@code TgOpeDE.setupSOAPElements}, sin cambios.
 */
public final class TgOpeDEXml {

    private static final String G_OPE_DE = "gOpeDE";
    private static final String I_TIP_EMI = "iTipEmi";
    private static final String D_DES_TIP_EMI = "dDesTipEmi";
    private static final String D_COD_SEG = "dCodSeg";
    private static final String D_INFO_EMI = "dInfoEmi";
    private static final String D_INFO_FISC = "dInfoFisc";

    private TgOpeDEXml() {
    }

    /**
     * Escribe {@code gOpeDE} dentro de {@code DE}. {@code dInfoFisc} se escribe si tiene valor o si el DE es una
     * nota de remisión ({@code iTiDE} 7), aunque sea nulo.
     *
     * @param gOpeDE el grupo.
     * @param de     elemento padre ({@code DE}, A001).
     * @param iTiDE  tipo de DE (C002).
     * @param out    escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iTipEmi} o sin {@code iTiDE} cuando {@code dInfoFisc} es nulo, como
     *                              hoy.
     */
    public static void write(TgOpeDE gOpeDE, SOAPElement de, TTiDE iTiDE, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gOpeDE); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(de, G_OPE_DE);
        out.value(out.add(g, I_TIP_EMI), gOpeDE.getiTipEmi().getVal());
        out.text(out.add(g, D_DES_TIP_EMI), gOpeDE.getiTipEmi().getDescripcion());
        out.text(out.add(g, D_COD_SEG), gOpeDE.getdCodSeg());
        if (gOpeDE.getdInfoEmi() != null)
            out.text(out.add(g, D_INFO_EMI), gOpeDE.getdInfoEmi());
        if (gOpeDE.getdInfoFisc() != null || iTiDE.getVal() == 7)
            out.text(out.add(g, D_INFO_FISC), gOpeDE.getdInfoFisc());
    }

    /**
     * Lee {@code gOpeDE} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgOpeDE.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gOpeDE}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgOpeDE read(Node node) throws SifenException {
        return XmlIn.read(node, TgOpeDE::new, TgOpeDEXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gOpeDE}: era el cuerpo de {@code TgOpeDE.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gOpeDE el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgOpeDE gOpeDE, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case I_TIP_EMI:
                gOpeDE.setiTipEmi(TTipEmi.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_COD_SEG:
                gOpeDE.setdCodSeg(XmlIn.text(value));
                break;
            case D_INFO_EMI:
                gOpeDE.setdInfoEmi(XmlIn.text(value));
                break;
            case D_INFO_FISC:
                gOpeDE.setdInfoFisc(XmlIn.text(value));
                break;
        }
    }
}
