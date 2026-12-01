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
import org.javabeanstack.sifen.core.fields.request.de.TgPagTarCD;
import org.javabeanstack.sifen.core.types.TiDenTarj;
import org.javabeanstack.sifen.core.types.TiForProPa;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gPagTarCD}, pago con tarjeta de crédito o de débito (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la
 * escritura de {@code TgPagTarCD.setupSOAPElements}, sin cambios.
 */
public final class TgPagTarCDXml {

    private static final String G_PAG_TAR_CD = "gPagTarCD";
    private static final String I_DEN_TARJ = "iDenTarj";
    private static final String D_DES_DEN_TARJ = "dDesDenTarj";
    private static final String D_RS_PRO_TAR = "dRSProTar";
    private static final String D_RUC_PRO_TAR = "dRUCProTar";
    private static final String D_DV_PRO_TAR = "dDVProTar";
    private static final String I_FOR_PRO_PA = "iForProPa";
    private static final String D_COD_AU_OPE = "dCodAuOpe";
    private static final String D_NOM_TIT = "dNomTit";
    private static final String D_NUM_TARJ = "dNumTarj";

    private TgPagTarCDXml() {
    }

    /**
     * Escribe {@code gPagTarCD} dentro de {@code gPaConEIni}. Con la denominación 99 («Otro») la descripción es el
     * texto libre del consumidor (E3-23). Los textos opcionales van si no son nulos y los números opcionales, si no
     * son 0.
     *
     * @param gPagTarCD  el grupo.
     * @param gPaConEIni elemento padre.
     * @param out        escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iDenTarj} o sin {@code iForProPa}, como hoy.
     */
    public static void write(TgPagTarCD gPagTarCD, SOAPElement gPaConEIni, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gPagTarCD); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gPaConEIni, G_PAG_TAR_CD);
        out.value(out.add(g, I_DEN_TARJ), gPagTarCD.getiDenTarj().getVal());
        // E3-23: con 99 («Otro», E622) el texto libre del consumidor; la línea base lo ignoraba
        out.text(out.add(g, D_DES_DEN_TARJ), SifenUtil.describeWithOther(gPagTarCD.getiDenTarj().getVal() == 99,
                gPagTarCD.getiDenTarj().getDescripcion(), gPagTarCD.getdDesDenTarj()));

        if (gPagTarCD.getdRSProTar() != null)
            out.text(out.add(g, D_RS_PRO_TAR), gPagTarCD.getdRSProTar());

        if (gPagTarCD.getdRUCProTar() != null)
            out.text(out.add(g, D_RUC_PRO_TAR), gPagTarCD.getdRUCProTar());

        if (gPagTarCD.getdDVProTar() != 0)
            out.value(out.add(g, D_DV_PRO_TAR), gPagTarCD.getdDVProTar());

        out.value(out.add(g, I_FOR_PRO_PA), gPagTarCD.getiForProPa().getVal());

        if (gPagTarCD.getdCodAuOpe() != 0)
            out.value(out.add(g, D_COD_AU_OPE), gPagTarCD.getdCodAuOpe());

        if (gPagTarCD.getdNomTit() != null)
            out.text(out.add(g, D_NOM_TIT), gPagTarCD.getdNomTit());

        if (gPagTarCD.getdNumTarj() != 0)
            out.value(out.add(g, D_NUM_TARJ), gPagTarCD.getdNumTarj());
    }

    /**
     * Lee {@code gPagTarCD} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgPagTarCD.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gPagTarCD}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgPagTarCD read(Node node) throws SifenException {
        return XmlIn.read(node, TgPagTarCD::new, TgPagTarCDXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gPagTarCD}: era el cuerpo de {@code TgPagTarCD.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo; los que el setter
     * rellena con ceros o no admite, con el valor tal como vino del XML, por la carga cruda de la base
     * ({@code internalRaw}, I7-73). Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gPagTarCD el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgPagTarCD gPagTarCD, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case I_DEN_TARJ:
                gPagTarCD.setiDenTarj(TiDenTarj.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_DES_DEN_TARJ:
                gPagTarCD.setdDesDenTarj(XmlIn.text(value));
                break;
            case D_RS_PRO_TAR:
                gPagTarCD.setdRSProTar(XmlIn.text(value));
                break;
            case D_RUC_PRO_TAR:
                gPagTarCD.setdRUCProTar(XmlIn.text(value));
                break;
            case D_DV_PRO_TAR:
                gPagTarCD.setdDVProTar(Short.parseShort(XmlIn.text(value)));
                break;
            case I_FOR_PRO_PA:
                gPagTarCD.setiForProPa(TiForProPa.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_COD_AU_OPE:
                {
                    long raw = Long.parseLong(XmlIn.text(value)); // lanza acá, como hoy, antes de abrir la carga
                    gPagTarCD.internalRaw(raw, () -> gPagTarCD.setdCodAuOpe(0)); // en carga cruda el setter no usa su argumento
                }
                break;
            case D_NOM_TIT:
                gPagTarCD.setdNomTit(XmlIn.text(value));
                break;
            case D_NUM_TARJ:
                gPagTarCD.setdNumTarj(Short.parseShort(XmlIn.text(value)));
                break;
        }
    }
}
