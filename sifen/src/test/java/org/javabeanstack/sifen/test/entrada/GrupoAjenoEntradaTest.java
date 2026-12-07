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
package org.javabeanstack.sifen.test.entrada;

import java.util.ArrayList;
import java.util.List;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.entrada.EntradaDE;
import org.javabeanstack.sifen.api.entrada.EntradaValidada;
import org.javabeanstack.sifen.api.entrada.ErrorEntrada;
import org.javabeanstack.sifen.api.entrada.Transporte;
import org.javabeanstack.sifen.api.entrada.Vendedor;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiMotEmi;
import org.javabeanstack.sifen.core.types.TiMotivTras;
import org.javabeanstack.sifen.core.types.TiTipDoc;
import org.javabeanstack.sifen.core.validation.ValidationError;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.casos.CasosEntrada;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Un dato de otro tipo de documento por la entrada neutra (plan JBSENT, §4.5, E4-01, DA14; D15 y S13): el conversor crea
 * su grupo y {@code validate} lo informa con la ruta de la entrada, igual que {@code validateDE(toDocument)}. Los datos
 * de la remisión fuera de ella dan el error E500a; los de la autofactura, las notas y la factura, los avisos E300a,
 * E400a y E010a, que dejan la entrada válida.
 *
 * <p>La ruta de esos errores es la del grupo: {@code gDtipDE.gCamNRE}, {@code gDtipDE.gCamNCDE} y {@code gDtipDE.gCamFE}
 * están en la lista cerrada «sin traducción» y se devuelven igual; {@code gDtipDE.gCamAE} se traduce a
 * {@code vendedor}.</p>
 */
public class GrupoAjenoEntradaTest {
    private static SifenConfig cfg;
    private static ISifenClient cliente;

    @BeforeAll
    public static void configurar() throws Exception {
        cfg = FixturesSifen.configuracion();
        cliente = SifenClient.create(cfg);
    }

    @AfterAll
    public static void cerrar() {
        cliente.close();
    }

    /** DE-01 por la entrada con la leyenda del emisor: válida sin errores. */
    private static EntradaDE.Builder factura() {
        return CasosEntrada.de01().emisor(CasosEntrada.emisorConLeyenda());
    }

    /** DE-22 (nota de débito) por la entrada con la leyenda del emisor. */
    private static EntradaDE.Builder nota() {
        return CasosEntrada.de22().emisor(CasosEntrada.emisorConLeyenda());
    }

    private static List<String> rutas(List<ErrorEntrada> l) {
        List<String> r = new ArrayList<>();
        for (ErrorEntrada e : l) {
            r.add(e.getRuta() + " " + (e.getError() == null ? "NO_ADMITIDO" : e.getError().getCode()));
        }
        return r;
    }

    /** Los avisos de {@code validateDE(toDocument)} con la ruta de {@code pathOf}: lo que tiene que dar {@code validate}. */
    private static List<String> avisosDirectos(EntradaDE entrada) throws SifenException {
        List<String> l = new ArrayList<>();
        for (ValidationError e : cliente.validateDE(cliente.toDocument(entrada)).getWarnings()) {
            l.add(EntradaDE.pathOf(e.getPath()) + " " + e.getCode());
        }
        return l;
    }

    private static List<String> erroresDirectos(EntradaDE entrada) throws SifenException {
        List<String> l = new ArrayList<>();
        for (ValidationError e : cliente.validateDE(cliente.toDocument(entrada)).getErrors()) {
            l.add(EntradaDE.pathOf(e.getPath()) + " " + e.getCode());
        }
        return l;
    }

    /** Las bases validan: así cada caso mide solo lo que agrega. */
    @Test
    public void lasBasesSonValidasYSinAvisosDeGrupoAjeno() throws Exception {
        for (EntradaDE e : List.of(factura().build(), nota().build())) {
            EntradaValidada v = cliente.validate(e);
            Assertions.assertTrue(v.isValida(), rutas(v.getErrores()).toString());
            for (String a : rutas(v.getAvisos())) {
                Assertions.assertFalse(a.matches(".* E(010|300|400|500)a"), a);
            }
        }
    }

    /** Factura con vendedor: aviso E300a en {@code vendedor}; la entrada sigue válida. */
    @Test
    public void facturaConVendedorDaElAvisoE300a() throws Exception {
        EntradaDE entrada = factura().vendedor(Vendedor.noContribuyente(TiTipDoc.CEDULA_PARAGUAYA, "2345678", "VENDEDOR FICTICIO")
                .build()).build();
        EntradaValidada v = cliente.validate(entrada);
        Assertions.assertTrue(v.isValida(), rutas(v.getErrores()).toString());
        Assertions.assertTrue(rutas(v.getAvisos()).contains("vendedor E300a"), rutas(v.getAvisos()).toString());
        Assertions.assertEquals(avisosDirectos(entrada), rutas(v.getAvisos()));
    }

    /** Factura con {@code motivoTraslado(...)}: error E500a en {@code gDtipDE.gCamNRE} e {@code isValida()} falso. */
    @Test
    public void facturaConDatosDeLaRemisionDaElErrorE500a() throws Exception {
        EntradaDE entrada = factura().motivoTraslado(TiMotivTras.TRASLADO_POR_VENTAS).build();
        EntradaValidada v = cliente.validate(entrada);
        Assertions.assertFalse(v.isValida());
        Assertions.assertTrue(rutas(v.getErrores()).contains("gDtipDE.gCamNRE E500a"), rutas(v.getErrores()).toString());
        Assertions.assertEquals(erroresDirectos(entrada), rutas(v.getErrores()));
    }

    /** Factura con el motivo de la nota: aviso E400a en {@code gDtipDE.gCamNCDE}; la entrada sigue válida. */
    @Test
    public void facturaConElMotivoDeLaNotaDaElAvisoE400a() throws Exception {
        EntradaDE entrada = factura().motivo(TiMotEmi.DEVOLUCION).build();
        EntradaValidada v = cliente.validate(entrada);
        Assertions.assertTrue(v.isValida(), rutas(v.getErrores()).toString());
        Assertions.assertTrue(rutas(v.getAvisos()).contains("gDtipDE.gCamNCDE E400a"), rutas(v.getAvisos()).toString());
        Assertions.assertEquals(avisosDirectos(entrada), rutas(v.getAvisos()));
    }

    /** Nota con datos de {@code gCamFE}: aviso E010a en {@code gDtipDE.gCamFE}; la entrada sigue válida. */
    @Test
    public void notaConDatosDeLaFacturaDaElAvisoE010a() throws Exception {
        EntradaDE entrada = nota().indicadorPresencia(TiIndPres.OPERACION_PRESENCIAL).build();
        EntradaValidada v = cliente.validate(entrada);
        Assertions.assertTrue(v.isValida(), rutas(v.getErrores()).toString());
        Assertions.assertTrue(rutas(v.getAvisos()).contains("gDtipDE.gCamFE E010a"), rutas(v.getAvisos()).toString());
        Assertions.assertEquals(avisosDirectos(entrada), rutas(v.getAvisos()));
    }

    /** Con el aviso, el dato del tipo equivocado no sale en el XML: el armado escribe solo el grupo del {@code iTiDE}. */
    @Test
    public void elDatoDeOtroTipoNoSaleEnElXml() throws Exception {
        GenerationCtx ctx = FixturesSifen.contexto(cfg);
        String conAvisos = cliente.toDocument(factura().motivo(TiMotEmi.DEVOLUCION)
                .vendedor(Vendedor.noContribuyente(1, "2345678", "VENDEDOR FICTICIO").build()).build()).generarXml(ctx, cfg);
        String sinNada = cliente.toDocument(factura().build()).generarXml(ctx, cfg);
        Assertions.assertFalse(conAvisos.contains("gCamNCDE") || conAvisos.contains("gCamAE"), "no sale en el XML");
        Assertions.assertEquals(sinNada, conAvisos);
    }

    /**
     * Factura con transporte, {@code motivoTraslado(5)} y {@code numeroDespacho(...)}: no es válida por E500a, así que
     * {@code sign} no la firma. El armado lee el motivo de {@code gCamNRE} y escribiría {@code dNuDespImp} en el
     * {@code gTransp} de la factura: comportamiento de {@code JBSSIF} que se advierte en el javadoc, no se corrige acá.
     */
    @Test
    public void facturaConTransporteYMotivoDeImportacionNoEsValida() throws Exception {
        EntradaDE entrada = factura().transporte(Transporte.create(1, 1)
                        .numeroDespacho("DESPACHO-1").build())
                .motivoTraslado(5).build();
        EntradaValidada v = cliente.validate(entrada);
        Assertions.assertFalse(v.isValida());
        Assertions.assertTrue(rutas(v.getErrores()).contains("gDtipDE.gCamNRE E500a"), rutas(v.getErrores()).toString());
        // con la validación previa activa (la de los fixtures está apagada), sign no la firma
        try (ISifenClient conValidacion = SifenClient.create(FixturesSifen.configuracionConValidacion())) {
            DocumentoElectronico de = conValidacion.toDocument(entrada);
            SifenException x = Assertions.assertThrows(SifenException.class, () -> conValidacion.sign(de));
            Assertions.assertTrue(x.getErrors().stream().anyMatch(e -> e.getCode().equals("E500a")), x.getErrors().toString());
        }
        // lo que advierte el javadoc de motivoTraslado: el armado escribe dNuDespImp en el gTransp de la factura
        String xml = cliente.toDocument(entrada).generarXml(FixturesSifen.contexto(cfg), cfg);
        Assertions.assertTrue(xml.contains("<dNuDespImp>DESPACHO-1</dNuDespImp>"), "comportamiento del armado (M3-42)");
    }

    /**
     * DA14 (precisión del arquitecto): un valor no admitido solo no crea el grupo ajeno; {@code validate} lo informa como
     * valor no admitido y no hay E400a ni E500a.
     */
    @Test
    public void unValorNoAdmitidoSoloSeInformaComoNoAdmitido() throws Exception {
        EntradaDE entrada = factura().motivo(999).motivoTraslado(999).build();
        EntradaValidada v = cliente.validate(entrada);
        List<String> errores = rutas(v.getErrores());
        Assertions.assertTrue(errores.contains("motivo NO_ADMITIDO"), errores.toString());
        Assertions.assertTrue(errores.contains("motivoTraslado NO_ADMITIDO"), errores.toString());
        Assertions.assertFalse(errores.contains("gDtipDE.gCamNRE E500a"), errores.toString());
        Assertions.assertFalse(rutas(v.getAvisos()).contains("gDtipDE.gCamNCDE E400a"), rutas(v.getAvisos()).toString());
    }
}
