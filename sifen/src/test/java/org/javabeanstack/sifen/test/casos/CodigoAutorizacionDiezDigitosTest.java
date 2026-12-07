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

import java.util.Set;
import java.util.TreeSet;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TgPagTarCD;
import org.javabeanstack.sifen.core.validation.SifenValidationException;
import org.javabeanstack.sifen.core.validation.ValidationError;
import org.javabeanstack.sifen.internal.xml.de.TgPagTarCDXml;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.w3c.dom.NodeList;

/**
 * Código de autorización de la tarjeta de 10 dígitos (plan JBSSIF, §7.8, ESC-90; D71, I7-73 e I12-02): el MT pide N 6-10
 * para {@code dCodAuOpe} y el campo es {@code long}, pero el único setter recibía {@code int}, así que un código por encima
 * de {@code 2147483647} no se podía cargar. Desde ESC-90 está {@code setdCodAuOpe(long)}; el de {@code int} delega en él.
 *
 * <p>Los casos salen del MT y de la regla {@code JBS-E-41} (de 6 a 10 dígitos; 0 es «sin cargar»), sobre DE-44 (tarjeta de
 * crédito con procesadora, {@link CasosFase12#tarjetaCredito()}). Antes de ESC-90 las pruebas que cargan con el
 * {@code long} no corren: el método no existe ({@code NoSuchMethodError}).</p>
 */
public class CodigoAutorizacionDiezDigitosTest {

    private static final SifenConfig CON_VALIDACION = FixturesSifen.configuracionConValidacion();
    /** Diez dígitos, mayor que {@code Integer.MAX_VALUE}. */
    private static final long DIEZ_DIGITOS = 9876543210L;

    private static TgPagTarCD tarjeta(DocumentoElectronico de) {
        return de.getgDtipDE().getgCamCond().getgPaConEIniList().get(0).getgPagTarCD();
    }

    private static String generar(DocumentoElectronico de) throws SifenException {
        return de.generarXml(FixturesSifen.contexto(CON_VALIDACION), CON_VALIDACION);
    }

    /** Los códigos de error (no los avisos) de la validación previa; vacío si el DE se arma. */
    private static Set<String> errores(DocumentoElectronico de) {
        Set<String> codigos = new TreeSet<>();
        try {
            generar(de);
        } catch (SifenValidationException e) {
            for (ValidationError err : e.getErrors()) {
                if (err.isError()) {
                    codigos.add(err.getCode());
                }
            }
        } catch (SifenException e) {
            Assertions.fail("la validación previa terminó con " + e.getCode() + ": " + e.getUserMessage());
        }
        return codigos;
    }

    private static DocumentoElectronico conCodigo(long codigo) {
        DocumentoElectronico de = CasosFase12.tarjetaCredito();
        // D105: en el ambiente de pruebas el nombre del emisor es el texto fijo del MT
        de.getgDatGralOpe().getgEmis().setdNomEmi(CasosFase12.LEYENDA_EMISOR);
        tarjeta(de).setdCodAuOpe(codigo);
        return de;
    }

    /** Un código de 10 dígitos que no entra en un {@code int} se carga, pasa {@code JBS-E-41}, se escribe y valida contra el XSD. */
    @Test
    public void unCodigoDeDiezDigitosSeCargaValidaYSeEscribe() throws Exception {
        DocumentoElectronico de = conCodigo(DIEZ_DIGITOS);
        Assertions.assertEquals(DIEZ_DIGITOS, tarjeta(de).getdCodAuOpe());
        Assertions.assertEquals(Set.of(), errores(de), "la validación previa no frena (JBS-E-41 pasa)");
        String xml = generar(de);
        Assertions.assertEquals("9876543210", XmlCanonico.texto(xml, "dCodAuOpe"));
        XsdLocal.validarRde(xml);
    }

    /** Los bordes de N 6-10: 6 y 10 dígitos pasan y se escriben tal cual. */
    @Test
    public void seisYDiezDigitosPasan() throws Exception {
        for (long codigo : new long[]{100000L, 9999999999L}) {
            DocumentoElectronico de = conCodigo(codigo);
            Assertions.assertEquals(Set.of(), errores(de), "con " + codigo);
            String xml = generar(de);
            Assertions.assertEquals(Long.toString(codigo), XmlCanonico.texto(xml, "dCodAuOpe"));
            XsdLocal.validarRde(xml);
        }
    }

    /** Fuera de N 6-10 (5 u 11 dígitos, o negativo) la validación previa da {@code JBS-E-41}. */
    @Test
    public void fueraDeSeisADiezDigitosDaJbsE41() {
        for (long codigo : new long[]{99999L, 12345678901L, -DIEZ_DIGITOS}) {
            Set<String> codigos = errores(conCodigo(codigo));
            Assertions.assertTrue(codigos.contains("JBS-E-41"), "con " + codigo + " la validación previa da " + codigos);
        }
    }

    /** 0 es «sin cargar», también por el {@code long}: no se escribe y {@code JBS-E-41} no lo cuenta. */
    @Test
    public void ceroQuedaSinCargar() throws Exception {
        DocumentoElectronico de = conCodigo(0L);
        Assertions.assertEquals(0L, tarjeta(de).getdCodAuOpe());
        Assertions.assertEquals(Set.of(), errores(de));
        String xml = generar(de);
        Assertions.assertNull(XmlCanonico.texto(xml, "dCodAuOpe"), "sin código no se escribe dCodAuOpe");
        XsdLocal.validarRde(xml);
    }

    /** El setter de {@code int} (contrato estable) sigue igual: delega en el de {@code long}. */
    @Test
    public void elSetterIntDejaLoMismoQueElLong() {
        TgPagTarCD conInt = new TgPagTarCD();
        TgPagTarCD conLong = new TgPagTarCD();
        for (int codigo : new int[]{123456, Integer.MAX_VALUE, 0, -5}) {
            conInt.setdCodAuOpe(codigo);
            conLong.setdCodAuOpe((long) codigo);
            Assertions.assertEquals(conLong.getdCodAuOpe(), conInt.getdCodAuOpe(), "con " + codigo);
            Assertions.assertEquals((long) codigo, conInt.getdCodAuOpe(), "con " + codigo);
        }
    }

    /**
     * La lectura del XML generado (la carga cruda de {@code TgPagTarCDXml}) conserva el código de 10 dígitos, y el grupo
     * leído, vuelto a escribir, da el mismo texto.
     */
    @Test
    public void laLecturaYLaReescrituraConservanElTexto() throws Exception {
        DocumentoElectronico de = conCodigo(DIEZ_DIGITOS);
        String xml = generar(de);
        NodeList l = XmlCanonico.parsear(xml).getElementsByTagNameNS("*", "gPagTarCD");
        Assertions.assertEquals(1, l.getLength(), "un gPagTarCD");
        TgPagTarCD leido = TgPagTarCDXml.read(l.item(0));
        Assertions.assertEquals(DIEZ_DIGITOS, leido.getdCodAuOpe(), "lectura");
        de.getgDtipDE().getgCamCond().getgPaConEIniList().get(0).setgPagTarCD(leido);
        String otra = generar(de);
        Assertions.assertEquals("9876543210", XmlCanonico.texto(otra, "dCodAuOpe"), "reescritura");
        XsdLocal.validarRde(otra);
    }
}
