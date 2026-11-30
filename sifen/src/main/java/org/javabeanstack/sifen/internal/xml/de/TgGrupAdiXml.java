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
import org.javabeanstack.sifen.core.fields.request.de.TgGrupAdi;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo E820 {@code gGrupAdi}, datos adicionales de uso comercial (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la
 * escritura de {@code TgGrupAdi.setupSOAPElements}, sin cambios.
 */
public final class TgGrupAdiXml {

    private static final String G_GRUP_ADI = "gGrupAdi";
    private static final String D_CICLO = "dCiclo";
    private static final String D_FEC_INI_C = "dFecIniC";
    private static final String D_FEC_FIN_C = "dFecFinC";
    private static final String D_VENC_PAG = "dVencPag";
    private static final String D_CONTRATO = "dContrato";
    private static final String D_COD_CON_DNCP = "dCodConDncp";
    private static final String D_SAL_ANT = "dSalAnt";

    private TgGrupAdiXml() {
    }

    /**
     * Escribe {@code gGrupAdi} dentro de {@code gCamEsp}. Con el ciclo van sus dos fechas; un {@code dVencPag} por
     * cada vencimiento no nulo de la lista (E12-02); y los demás datos, si no son nulos.
     *
     * @param gGrupAdi el grupo.
     * @param gCamEsp  elemento padre.
     * @param out      escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException con el ciclo y sin una de sus fechas, como hoy.
     */
    public static void write(TgGrupAdi gGrupAdi, SOAPElement gCamEsp, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gGrupAdi); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gCamEsp, G_GRUP_ADI);
        if (gGrupAdi.getdCiclo() != null) {
            out.text(out.add(g, D_CICLO), gGrupAdi.getdCiclo());
            out.date(out.add(g, D_FEC_INI_C), gGrupAdi.getdFecIniC());
            out.date(out.add(g, D_FEC_FIN_C), gGrupAdi.getdFecFinC());
        }

        if (gGrupAdi.getdVencPagList() != null) {
            for (LocalDate dVencPag : gGrupAdi.getdVencPagList()) {
                if (dVencPag != null) { // sin la validación previa, un nulo no da NPE (JBS-E-195 lo reporta; E12-02)
                    out.date(out.add(g, D_VENC_PAG), dVencPag);
                }
            }
        }

        if (gGrupAdi.getdContrato() != null)
            out.text(out.add(g, D_CONTRATO), gGrupAdi.getdContrato());

        if (gGrupAdi.getdCodConDncp() != null)
            out.text(out.add(g, D_COD_CON_DNCP), gGrupAdi.getdCodConDncp());

        if (gGrupAdi.getdSalAnt() != null)
            out.value(out.add(g, D_SAL_ANT), gGrupAdi.getdSalAnt());
    }

    /**
     * Lee {@code gGrupAdi} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgGrupAdi.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gGrupAdi}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgGrupAdi read(Node node) throws SifenException {
        return XmlIn.read(node, TgGrupAdi::new, TgGrupAdiXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gGrupAdi}: era el cuerpo de {@code TgGrupAdi.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gGrupAdi el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgGrupAdi gGrupAdi, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_CICLO:
                gGrupAdi.setdCiclo(XmlIn.text(value));
                break;
            case D_FEC_INI_C:
                gGrupAdi.setdFecIniC(XmlIn.date(value));
                break;
            case D_FEC_FIN_C:
                gGrupAdi.setdFecFinC(XmlIn.date(value));
                break;
            case D_VENC_PAG:
                {
                    List<LocalDate> dVencPagList = gGrupAdi.getdVencPagList();
                    if (dVencPagList == null) {
                        dVencPagList = new ArrayList<>();
                        gGrupAdi.setdVencPagList(dVencPagList);
                    }
                    dVencPagList.add(XmlIn.date(value));
                }
                break;
            case D_CONTRATO:
                gGrupAdi.setdContrato(XmlIn.text(value));
                break;
            case D_COD_CON_DNCP:
                gGrupAdi.setdCodConDncp(XmlIn.text(value));
                break;
            case D_SAL_ANT:
                gGrupAdi.setdSalAnt(new BigDecimal(XmlIn.text(value)));
                break;
        }
    }
}
