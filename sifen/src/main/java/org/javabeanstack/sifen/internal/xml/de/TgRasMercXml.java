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
import org.javabeanstack.sifen.core.fields.request.de.TgRasMerc;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo E750 {@code gRasMerc}, rastreo de la mercadería (plan JBSSIF, Fase 7, §7.2.3, lote (c)). Era la escritura de
 * {@code TgRasMerc.setupSOAPElements}, sin cambios: cada dato se escribe si tiene valor. {@code dNomImp},
 * {@code dDirImp} y {@code dNumFir} no se escriben (E12-08).
 */
public final class TgRasMercXml {

    private static final String G_RAS_MERC = "gRasMerc";
    private static final String D_NUM_LOTE = "dNumLote";
    private static final String D_VENC_MERC = "dVencMerc";
    private static final String D_N_SERIE = "dNSerie";
    private static final String D_NUM_PEDI = "dNumPedi";
    private static final String D_NUM_SEGUI = "dNumSegui";
    private static final String D_NUM_REG = "dNumReg";
    private static final String D_NUM_REG_ENT_COM = "dNumRegEntCom";
    private static final String D_NOM_IMP = "dNomImp";
    private static final String D_DIR_IMP = "dDirImp";
    private static final String D_NUM_FIR = "dNumFir";

    private TgRasMercXml() {
    }

    /**
     * Escribe {@code gRasMerc} dentro de {@code gCamItem}.
     *
     * @param gRasMerc el grupo.
     * @param gCamItem elemento padre (E700).
     * @param out      escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el grupo, como la llamada sobre {@code null}.
     */
    public static void write(TgRasMerc gRasMerc, SOAPElement gCamItem, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gRasMerc); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gCamItem, G_RAS_MERC);
        if (gRasMerc.getdNumLote() != null)
            out.text(out.add(g, D_NUM_LOTE), gRasMerc.getdNumLote());

        if (gRasMerc.getdVencMerc() != null)
            out.date(out.add(g, D_VENC_MERC), gRasMerc.getdVencMerc());

        if (gRasMerc.getdNSerie() != null)
            out.text(out.add(g, D_N_SERIE), gRasMerc.getdNSerie());

        if (gRasMerc.getdNumPedi() != null)
            out.text(out.add(g, D_NUM_PEDI), gRasMerc.getdNumPedi());

        if (gRasMerc.getdNumSegui() != null)
            out.text(out.add(g, D_NUM_SEGUI), gRasMerc.getdNumSegui());

        // E12-08: dNomImp, dDirImp y dNumFir no se escriben; la NT 010 los eliminó del grupo (SIFEN rechaza con 0160)

        if (gRasMerc.getdNumReg() != null)
            out.text(out.add(g, D_NUM_REG), gRasMerc.getdNumReg());

        if (gRasMerc.getdNumRegEntCom() != null)
            out.text(out.add(g, D_NUM_REG_ENT_COM), gRasMerc.getdNumRegEntCom());
    }

    /**
     * Lee {@code gRasMerc} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgRasMerc.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gRasMerc}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgRasMerc read(Node node) throws SifenException {
        return XmlIn.read(node, TgRasMerc::new, TgRasMercXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gRasMerc}: era el cuerpo de {@code TgRasMerc.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gRasMerc el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    // §7.3.3 (I7-252, decisión del usuario): dNomImp, dDirImp y dNumFir se leen con sus setters deprecados porque
    // un XML anterior a la NT 010 todavía los trae; los setters se conservan en 2.x y salen en la 3.0 (E12-08)
    @SuppressWarnings("deprecation")
    public static void readChild(TgRasMerc gRasMerc, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_NUM_LOTE:
                gRasMerc.setdNumLote(XmlIn.text(value));
                break;
            case D_VENC_MERC:
                gRasMerc.setdVencMerc(XmlIn.date(value));
                break;
            case D_N_SERIE:
                gRasMerc.setdNSerie(XmlIn.text(value));
                break;
            case D_NUM_PEDI:
                gRasMerc.setdNumPedi(XmlIn.text(value));
                break;
            case D_NUM_SEGUI:
                gRasMerc.setdNumSegui(XmlIn.text(value));
                break;
            case D_NOM_IMP:
                gRasMerc.setdNomImp(XmlIn.text(value));
                break;
            case D_DIR_IMP:
                gRasMerc.setdDirImp(XmlIn.text(value));
                break;
            case D_NUM_FIR:
                gRasMerc.setdNumFir(XmlIn.text(value));
                break;
            case D_NUM_REG:
                gRasMerc.setdNumReg(XmlIn.text(value));
                break;
            case D_NUM_REG_ENT_COM:
                gRasMerc.setdNumRegEntCom(XmlIn.text(value));
                break;
        }
    }
}
