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
package org.javabeanstack.sifen.test.casos;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCarg;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.types.TcUniMed;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Las 30 unidades de medida que agregó la NT 023 a la Tabla 5 del MT v150 (códigos 111 a 140): del enum al XML y de
 * vuelta, con la validación previa activa. Con {@code -Djbs.sifen.xsd.dir} cada documento se valida además contra el
 * XSD vigente, cuya {@code Unidades_Medida_v141.xsd} ya las trae.
 */
public class UnidadesDeMedidaNT023Test {

    private static final SifenConfig CON_VALIDACION = FixturesSifen.configuracionConValidacion();
    private static final int UNIDADES_ANTERIORES = 34;

    /** Copia literal de la tabla de la NT 023: código, representación y descripción. */
    private static final List<String> TABLA_NT_023 = List.of(
            "111|4A|Bovinas", "112|Ci|Curie", "113|DOC|Docena", "114|GLL|Galones (US) (3,7843 LT)", "115|GRO|Gruesas",
            "116|E4|Kilogramo Bruto", "117|KT|Kits", "118|M5|Microcurie", "119|MCU|Milicurie", "120|MIL|Millar",
            "121|PAR|Par", "122|FOT|Pies", "123|FTK|Pies Cuadradas", "124|PCE|Piezas", "125|KLT|Quilate",
            "126|RM|Resmas", "127|RO|Rollos", "128|kWh|1000 Kilowatt Hora", "129|U(JGO)|Mazos", "130|DR|Tambores",
            "131|BX|Caja", "132|SET|Juego", "133|PK|Paquete", "134|BG|Bolsa", "135|DPC|Docena Par",
            "136|JR|Pote", "137|BL|Fardos", "138|AB|Bulto", "139|BK|Cesta", "140|BW|Peso Base");

    private static List<TcUniMed> nuevas() {
        return Arrays.asList(TcUniMed.values()).subList(UNIDADES_ANTERIORES, TcUniMed.values().length);
    }

    /** Arma el XML con la validación previa y el nombre del emisor que pide el ambiente de pruebas (D105). */
    private static String generar(DocumentoElectronico de) throws Exception {
        de.getgDatGralOpe().getgEmis().setdNomEmi(CasosFase12.LEYENDA_EMISOR);
        String xml = de.generarXml(FixturesSifen.contexto(CON_VALIDACION), CON_VALIDACION);
        XsdLocal.validarRde(xml);
        return xml;
    }

    private static TgCamItem primerItem(DocumentoElectronico de) {
        return de.getgDtipDE().getgCamItemList().get(0);
    }

    @Test
    public void sonLasDeLaNotaTecnicaYVanDespuesDeLasAnteriores() {
        List<String> enElEnum = nuevas().stream()
                .map(u -> u.getVal() + "|" + u.getAbreviatura() + "|" + u.getDescripcion()).toList();
        Assertions.assertEquals(TABLA_NT_023, enElEnum);
        Assertions.assertEquals(UNIDADES_ANTERIORES - 1, TcUniMed.racion.ordinal(), "las anteriores no se movieron");
        for (TcUniMed u : nuevas()) {
            Assertions.assertEquals(u.getDescripcion() + " - " + u.getAbreviatura(), u.getDocumentacion());
        }
    }

    @Test
    public void ningunCodigoSeRepite() {
        Set<Short> codigos = new HashSet<>();
        for (TcUniMed u : TcUniMed.values()) {
            Assertions.assertTrue(codigos.add(u.getVal()), "código repetido: " + u.getVal());
            Assertions.assertSame(u, TcUniMed.getByVal(u.getVal()));
        }
    }

    /** Factura con la validación previa: el XML lleva el código y la representación, y al leerlo vuelve la misma unidad. */
    @Test
    public void cadaUnidadVaYVuelveEnUnaFactura() throws Exception {
        for (TcUniMed u : nuevas()) {
            DocumentoElectronico de = CasosDePrueba.facturaPygB2cCedula();
            primerItem(de).setcUniMed(u);
            String xml = generar(de);
            Assertions.assertEquals(String.valueOf(u.getVal()), XmlCanonico.texto(xml, "cUniMed"));
            Assertions.assertEquals(u.getAbreviatura(), XmlCanonico.texto(xml, "dDesUniMed"));
            Assertions.assertSame(u, primerItem(new DocumentoElectronico(xml)).getcUniMed());
        }
    }

    /** Nota de remisión con media docena: la unidad nueva junto con una cantidad menor que uno. */
    @Test
    public void mediaDocenaEnUnaRemision() throws Exception {
        DocumentoElectronico de = CasosFase12.nrConsignacion();
        primerItem(de).setcUniMed(TcUniMed.DOC);
        primerItem(de).setdCantProSer(new BigDecimal("0.5"));
        String xml = generar(de);
        Assertions.assertEquals("113", XmlCanonico.texto(xml, "cUniMed"));
        Assertions.assertEquals("DOC", XmlCanonico.texto(xml, "dDesUniMed"));
        TgCamItem leido = primerItem(new DocumentoElectronico(xml));
        Assertions.assertSame(TcUniMed.DOC, leido.getcUniMed());
        Assertions.assertEquals(0, new BigDecimal("0.5").compareTo(leido.getdCantProSer()));
    }

    /** El peso y el volumen de la carga aceptan las unidades nuevas. */
    @Test
    public void enLosDatosDeLaCarga() throws Exception {
        DocumentoElectronico de = CasosFase12.exportacionBienes();
        TgCamCarg carga = de.getgCamGen().getgCamCarg();
        carga.setcUniMedTotPes(TcUniMed.E4);
        carga.setcUniMedTotVol(TcUniMed.GLL);
        String xml = generar(de);
        Assertions.assertEquals("116", XmlCanonico.texto(xml, "cUniMedTotPes"));
        Assertions.assertEquals("E4", XmlCanonico.texto(xml, "dDesUniMedTotPes"));
        Assertions.assertEquals("114", XmlCanonico.texto(xml, "cUniMedTotVol"));
        Assertions.assertEquals("GLL", XmlCanonico.texto(xml, "dDesUniMedTotVol"));
        TgCamCarg leida = new DocumentoElectronico(xml).getgCamGen().getgCamCarg();
        Assertions.assertSame(TcUniMed.E4, leida.getcUniMedTotPes());
        Assertions.assertSame(TcUniMed.GLL, leida.getcUniMedTotVol());
    }

    /** La entrada neutra también las acepta por su código. */
    @Test
    public void enLaEntradaNeutraPorCodigo() {
        Assertions.assertSame(TcUniMed.DOC, Item.create("A", "B").unidadMedida(113).build().getUnidadMedida());
    }
}
