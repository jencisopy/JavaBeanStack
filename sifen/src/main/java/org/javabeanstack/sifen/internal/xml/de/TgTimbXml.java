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
import org.javabeanstack.sifen.core.fields.request.de.TgTimb;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo C001 {@code gTimb}, datos del timbrado (plan JBSSIF, Fase 7, §7.2.3, lote (a)). Era la escritura de
 * {@code TgTimb.setupSOAPElements}, sin cambios.
 */
public final class TgTimbXml {

    private static final String G_TIMB = "gTimb";
    private static final String I_TI_DE = "iTiDE";
    private static final String D_DES_TI_DE = "dDesTiDE";
    private static final String D_NUM_TIM = "dNumTim";
    private static final String D_EST = "dEst";
    private static final String D_PUN_EXP = "dPunExp";
    private static final String D_NUM_DOC = "dNumDoc";
    private static final String D_SERIE_NUM = "dSerieNum";
    private static final String D_FE_INI_T = "dFeIniT";

    private TgTimbXml() {
    }

    /**
     * Escribe {@code gTimb} dentro de {@code DE}.
     *
     * @param gTimb el grupo.
     * @param de    elemento padre ({@code DE}, A001).
     * @param out   escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iTiDE} o sin {@code dFeIniT}, como hoy.
     */
    public static void write(TgTimb gTimb, SOAPElement de, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gTimb); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(de, G_TIMB);
        out.value(out.add(g, I_TI_DE), gTimb.getiTiDE().getVal());
        out.text(out.add(g, D_DES_TI_DE), gTimb.getiTiDE().getDescripcion());
        out.requiredNonZero(g, D_NUM_TIM, gTimb.getdNumTim(), "JBS-C-04", "gTimb.dNumTim"); // E3-04 (§7.8)
        out.text(out.add(g, D_EST), gTimb.getdEst());
        out.text(out.add(g, D_PUN_EXP), gTimb.getdPunExp());
        out.text(out.add(g, D_NUM_DOC), gTimb.getdNumDoc());
        if (gTimb.getdSerieNum() != null)
            out.text(out.add(g, D_SERIE_NUM), gTimb.getdSerieNum());
        out.date(out.add(g, D_FE_INI_T), gTimb.getdFeIniT());
    }

    /**
     * Lee {@code gTimb} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgTimb.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gTimb}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgTimb read(Node node) throws SifenException {
        return XmlIn.read(node, TgTimb::new, TgTimbXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gTimb}: era el cuerpo de {@code TgTimb.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo; los que el setter
     * rellena con ceros o no admite, con el valor tal como vino del XML, por la carga cruda de la base
     * ({@code internalRaw}, I7-73). Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gTimb el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgTimb gTimb, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case I_TI_DE:
                gTimb.setiTiDE(TTiDE.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_NUM_TIM:
                gTimb.setdNumTim(Integer.parseInt(XmlIn.text(value)));
                break;
            case D_EST:
                {
                    String raw = XmlIn.text(value);
                    gTimb.internalRaw(raw, () -> gTimb.setdEst(raw));
                }
                break;
            case D_PUN_EXP:
                {
                    String raw = XmlIn.text(value);
                    gTimb.internalRaw(raw, () -> gTimb.setdPunExp(raw));
                }
                break;
            case D_NUM_DOC:
                {
                    String raw = XmlIn.text(value);
                    gTimb.internalRaw(raw, () -> gTimb.setdNumDoc(raw));
                }
                break;
            case D_SERIE_NUM:
                gTimb.setdSerieNum(XmlIn.text(value));
                break;
            case D_FE_INI_T:
                gTimb.setdFeIniT(XmlIn.date(value));
                break;
        }
    }
}
