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
package org.javabeanstack.sifen.api;

import java.time.LocalDate;
import java.util.Optional;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgEmis;
import org.javabeanstack.sifen.core.fields.request.de.TgTimb;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TTipEmi;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.core.validation.support.ValueChecks;
import org.javabeanstack.sifen.internal.calc.CdcCalculator;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * {@link CdcParts}: separa las partes de un CDC de cada tipo de documento y rechaza el mal formado (plan SIFEVT,
 * §3.9, CA3-18). Los CDC son ficticios y sus dígitos verificadores se calcularon fuera de la librería.
 */
public class CdcPartsTest {

    /** Establecimiento, punto, número y código distintos entre sí: un corte corrido se nota. */
    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "FACTURA_ELECTRONICA, 01801234565002003000012322026122419876543215",
        "FACTURA_ELECTRONICA_EXPORTACION, 02801234565002003000012322026122419876543212",
        "FACTURA_ELECTRONICA_IMPORTACION, 03801234565002003000012322026122419876543210",
        "AUTOFACTURA_ELECTRONICA, 04801234565002003000012322026122419876543217",
        "NOTA_DE_CREDITO_ELECTRONICA, 05801234565002003000012322026122419876543214",
        "NOTA_DE_DEBITO_ELECTRONICA, 06801234565002003000012322026122419876543211",
        "NOTA_DE_REMISION_ELECTRONICA, 07801234565002003000012322026122419876543219",
        "COMPROBANTE_RETENCION_ELECTRONICO, 08801234565002003000012322026122419876543216"
    })
    public void separaLasPartesDeCadaTipoDeDocumento(TTiDE tipo, String cdc) {
        CdcParts p = CdcParts.parse(cdc).orElseThrow();
        Assertions.assertEquals(cdc, p.getCdc());
        Assertions.assertEquals(tipo, p.getDocumentType());
        Assertions.assertEquals("80123456", p.getIssuerRuc());
        Assertions.assertEquals("5", p.getIssuerDv());
        Assertions.assertEquals("002", p.getEstablishment());
        Assertions.assertEquals("003", p.getIssuePoint());
        Assertions.assertEquals("0000123", p.getNumber());
        Assertions.assertEquals(TiTipCont.PERSONA_JURIDICA, p.getTaxpayerType());
        Assertions.assertEquals(LocalDate.of(2026, 12, 24), p.getIssueDate());
        Assertions.assertEquals(TTipEmi.NORMAL, p.getEmissionType());
        Assertions.assertEquals("987654321", p.getSecurityCode());
    }

    /** El RUC sale sin los ceros con que el CDC lo completa a ocho dígitos; el número y el código los conservan. */
    @Test
    public void personaFisicaEnContingencia() {
        CdcParts p = CdcParts.parse("01012345679002003765432112024022920000000425").orElseThrow();
        Assertions.assertEquals("1234567", p.getIssuerRuc());
        Assertions.assertEquals("9", p.getIssuerDv());
        Assertions.assertEquals(TiTipCont.PERSONA_FISICA, p.getTaxpayerType());
        Assertions.assertEquals(TTipEmi.CONTINGENCIA, p.getEmissionType());
        Assertions.assertEquals(LocalDate.of(2024, 2, 29), p.getIssueDate(), "29 de febrero de un año bisiesto");
        Assertions.assertEquals("7654321", p.getNumber());
        Assertions.assertEquals("000000042", p.getSecurityCode());
    }

    /** Ida y vuelta: el CDC que arma la librería para cada documento del catálogo de casos da los datos del documento. */
    @Test
    public void leeElCdcQueArmaLaLibreria() throws Exception {
        int leidos = 0;
        for (CasosDePrueba.Caso caso : CasosDePrueba.documentos()) {
            if (!caso.tieneConstructor()) {
                continue;
            }
            DocumentoElectronico de = caso.construir();
            CdcParts p = CdcParts.parse(CdcCalculator.compute(de).id()).orElseThrow(() -> new AssertionError(caso.getId()));
            TgTimb t = de.getgTimb();
            TgEmis e = de.getgDatGralOpe().getgEmis();
            Assertions.assertEquals(t.getiTiDE(), p.getDocumentType(), caso.getId());
            Assertions.assertEquals(e.getdRucEm(), p.getIssuerRuc(), caso.getId());
            Assertions.assertEquals(e.getdDVEmi(), p.getIssuerDv(), caso.getId());
            Assertions.assertEquals(t.getdEst(), p.getEstablishment(), caso.getId());
            Assertions.assertEquals(t.getdPunExp(), p.getIssuePoint(), caso.getId());
            Assertions.assertEquals(t.getdNumDoc(), p.getNumber(), caso.getId());
            Assertions.assertEquals(e.getiTipCont(), p.getTaxpayerType(), caso.getId());
            Assertions.assertEquals(de.getgDatGralOpe().getdFeEmiDE().toLocalDate(), p.getIssueDate(), caso.getId());
            Assertions.assertEquals(de.getgOpeDE().getiTipEmi(), p.getEmissionType(), caso.getId());
            Assertions.assertEquals(de.getgOpeDE().getdCodSeg(), p.getSecurityCode(), caso.getId());
            leidos++;
        }
        Assertions.assertTrue(leidos > 0, "ningún caso con constructor");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', ignoreLeadingAndTrailingWhitespace = false, value = {
        "largo: 43 dígitos|0180123456500200300001232202612241987654321",
        "largo: 45 dígitos|018012345650020030000123220261224198765432150",
        "una letra en el RUC|0180A234565002003000012322026122419876543215",
        "dígito verificador|01801234565002003000012322026122419876543216",
        "con espacios|0180 1234 5650 0200 3000 0123 2202 6122 4198 7654 3215",
        "con un guion|0180123456-5002003000012322026122419876543215",
        "espacio al final|01801234565002003000012322026122419876543215 "
    })
    public void rechazaElMalFormado(String motivo, String cdc) {
        Assertions.assertEquals(Optional.empty(), CdcParts.parse(cdc));
    }

    /** En los de fecha, RUC y tipos, el dígito verificador es correcto: no los rechaza {@code validCdc}, los rechaza {@code parse}. */
    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', ignoreLeadingAndTrailingWhitespace = false, value = {
        "tipo de documento 00|00801234565002003000012322026122419876543218",
        "tipo de documento 09|09801234565002003000012322026122419876543213",
        "RUC en cero|01000000000002003000012322026122419876543215",
        "tipo de contribuyente 0|01801234565002003000012302026122419876543213",
        "tipo de contribuyente 3|01801234565002003000012332026122419876543216",
        "fecha: 30 de febrero|01801234565002003000012322026023019876543214",
        "fecha: 29 de febrero de un año no bisiesto|01801234565002003000012322026022919876543210",
        "fecha: mes 13|01801234565002003000012322026130119876543212",
        "fecha: día 00|01801234565002003000012322026120019876543218",
        "tipo de emisión 0|01801234565002003000012322026122409876543215",
        "tipo de emisión 3|01801234565002003000012322026122439876543215"
    })
    public void rechazaLaParteImposibleConElDigitoVerificadorCorrecto(String motivo, String cdc) {
        Assertions.assertTrue(ValueChecks.validCdc(cdc));
        Assertions.assertEquals(Optional.empty(), CdcParts.parse(cdc));
    }

    @ParameterizedTest
    @NullAndEmptySource
    public void sinCdcDaVacio(String cdc) {
        Assertions.assertEquals(Optional.empty(), CdcParts.parse(cdc));
    }

    @Test
    public void toStringNoLlevaElCdcNiElEmisor() {
        Assertions.assertEquals("CdcParts[documentType=FACTURA_ELECTRONICA]",
                CdcParts.parse(CasosDePrueba.CDC_FACTURA_SIMPLE).orElseThrow().toString());
    }

    /** Las formas en que llega un CDC copiado de un KuDE, de un PDF o de un correo. */
    @ParameterizedTest(name = "[{index}]")
    @ValueSource(strings = {
        "01801234565002003000012322026122419876543215",
        "0180 1234 5650 0200 3000 0123 2202 6122 4198 7654 3215",
        "0180-1234-5650-0200-3000-0123-2202-6122-4198-7654-3215",
        "  01801234565002003000012322026122419876543215\r\n",
        "0180123456500200300001\n\t2322026122419876543215",
        "0180\u00a01234\u00a05650\u202f0200\u200930000123220261224\u30001987\u00a06543215",
        "0180\u20101234\u20115650\u20130200\u201430000123\u221222026122419876543215",
        "\ufeff0180\u200b1234\u00ad565002003000012322026122419876543215"
    })
    public void limpiaLosSeparadores(String texto) {
        String limpio = CdcParts.clean(texto);
        Assertions.assertEquals("01801234565002003000012322026122419876543215", limpio);
        Assertions.assertTrue(CdcParts.parse(limpio).isPresent());
    }

    /** Lo que no es un separador queda: limpiar no convierte en CDC lo que no lo es. */
    @Test
    public void limpiarNoTapaUnTextoQueNoEsUnCdc() {
        Assertions.assertEquals("", CdcParts.clean(null));
        Assertions.assertEquals("", CdcParts.clean(" - "));
        Assertions.assertEquals("CDC:0180.1234/5650_O", CdcParts.clean("CDC: 0180.1234/5650_O"));
        Assertions.assertTrue(CdcParts.parse(CdcParts.clean("CDC: 0180 1234 5650 0200 3000 0123 2202 6122 4198 7654 3215")).isEmpty());
        Assertions.assertTrue(CdcParts.parse(CdcParts.clean(null)).isEmpty());
    }

    /** {@code parse} sigue estricto: no limpia por su cuenta. */
    @Test
    public void separarNoLimpia() {
        Assertions.assertTrue(CdcParts.parse("0180-1234565002003000012322026122419876543215").isEmpty());
        Assertions.assertTrue(CdcParts.parse(" 01801234565002003000012322026122419876543215").isEmpty());
    }
}
