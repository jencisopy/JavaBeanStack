/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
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
package org.javabeanstack.sifen.internal.facade;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.entrada.EntradaDE;
import org.javabeanstack.sifen.api.entrada.EntradaValidada;
import org.javabeanstack.sifen.api.entrada.Item;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.ErrorCategory;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.validation.SifenValidationException;
import org.javabeanstack.sifen.core.validation.ValidationResult;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.CasosEntrada;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * La tabla «Excepciones» del diseño, fila por fila (plan JBSENT, §5.8, CA5-09, RF7, RNF2; D43): lo único que la entrada
 * puede lanzar, con el tipo y un mensaje que nombra el método, el parámetro y la corrección. Reúne los tests que antes
 * estaban en {@code NotaDesdeFacturaTest}, {@code ValidateEntradaTest} y {@code EntradaDEFacadeTest}. Que ningún dato
 * del documento lanza lo prueba {@code BarridoDatosEntradaTest}.
 */
public class ExcepcionesEntradaTest {
    private static ISifenClient cliente;

    @BeforeAll
    public static void configurar() throws Exception {
        cliente = SifenClient.create(FixturesSifen.configuracion());
    }

    @AfterAll
    public static void cerrar() {
        if (cliente != null) {
            cliente.close();
        }
    }

    /** Lo que exige D43 de un mensaje de error de uso: el método, el parámetro, la causa y la corrección. */
    private static void mensajeClaro(String mensaje, String metodo, String parametro, String correccion) {
        Assertions.assertTrue(mensaje.startsWith(metodo + ":"), "nombra el método: " + mensaje);
        Assertions.assertTrue(mensaje.contains("\"" + parametro + "\""), "nombra el parámetro: " + mensaje);
        Assertions.assertTrue(mensaje.contains("es nulo"), "dice la causa: " + mensaje);
        Assertions.assertTrue(mensaje.contains(correccion), "dice la corrección: " + mensaje);
    }

    /** Fila 1: {@code notaCredito(factura, cdc)} y {@code notaDebito(factura, cdc)} con {@code factura} nula. */
    @Test
    public void fila1_notaDesdeUnaFacturaNula() {
        EntradaDE nula = null;
        IllegalArgumentException nc = Assertions.assertThrows(IllegalArgumentException.class,
                () -> EntradaDE.notaCredito(nula, CasosDePrueba.CDC_FACTURA_SIMPLE));
        Assertions.assertEquals("EntradaDE.notaCredito: el parámetro \"factura\" es nulo. Pase la EntradaDE de la "
                + "factura que se corrige; si no la tiene, use EntradaDE.notaCredito() sin parámetros y cargue el "
                + "emisor, el receptor y el documento asociado.", nc.getMessage());
        mensajeClaro(nc.getMessage(), "EntradaDE.notaCredito", "factura", "use EntradaDE.notaCredito() sin parámetros");
        IllegalArgumentException nd = Assertions.assertThrows(IllegalArgumentException.class,
                () -> EntradaDE.notaDebito(nula, CasosDePrueba.CDC_FACTURA_SIMPLE));
        Assertions.assertEquals("EntradaDE.notaDebito: el parámetro \"factura\" es nulo. Pase la EntradaDE de la "
                + "factura que se corrige; si no la tiene, use EntradaDE.notaDebito() sin parámetros y cargue el "
                + "emisor, el receptor y el documento asociado.", nd.getMessage());
        mensajeClaro(nd.getMessage(), "EntradaDE.notaDebito", "factura", "use EntradaDE.notaDebito() sin parámetros");
        // sin datos de personas
        Assertions.assertFalse(nc.getMessage().matches(".*\\d{6,}.*"), "sin números de documento ni RUC");
    }

    /** Fila 2: {@code Item.create(base)} con {@code base} nulo. */
    @Test
    public void fila2_itemDesdeUnItemNulo() {
        Item nulo = null;
        IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, () -> Item.create(nulo));
        Assertions.assertEquals("Item.create: el parámetro \"base\" es nulo. Pase el ítem del que se parte, o use "
                + "Item.create(codigo, descripcion) para uno nuevo.", e.getMessage());
        mensajeClaro(e.getMessage(), "Item.create", "base", "use Item.create(codigo, descripcion)");
    }

    /** Fila 3: {@code EntradaValidada.create(entrada, documento, validacion)} con cada uno de los tres nulo. */
    @Test
    public void fila3_entradaValidadaConUnParametroNulo() throws Exception {
        EntradaDE entrada = CasosEntrada.de01().build();
        DocumentoElectronico de = cliente.toDocument(entrada);
        ValidationResult r = cliente.validateDE(de);
        for (Object[] caso : new Object[][] {{null, de, r, "entrada"}, {entrada, null, r, "documento"}, {entrada, de, null, "validacion"}}) {
            IllegalArgumentException x = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> EntradaValidada.create((EntradaDE) caso[0], (DocumentoElectronico) caso[1], (ValidationResult) caso[2]));
            Assertions.assertEquals("EntradaValidada.create: el parámetro \"" + caso[3] + "\" es nulo. Este método lo llama "
                    + "ISifenClient.validate; para validar una entrada use validate(entrada).", x.getMessage());
            mensajeClaro(x.getMessage(), "EntradaValidada.create", (String) caso[3], "use validate(entrada)");
        }
    }

    /**
     * Fila 4: {@code toDocument(null)} y {@code validate(null)} lanzan {@code JBS-VAL-01}, lo mismo que {@code sign(null)}.
     * Por DA15, se comprueban por su tipo, su código y el texto exacto que fija el diseño: el mensaje es el del código, no
     * uno propio que nombre el método.
     */
    @Test
    public void fila4_toDocumentYValidateNulosLanzanJbsVal01() {
        SifenException comoSign = Assertions.assertThrows(SifenException.class, () -> cliente.sign(null));
        for (SifenException e : new SifenException[] {
            Assertions.assertThrows(SifenException.class, () -> cliente.toDocument(null)),
            Assertions.assertThrows(SifenException.class, () -> cliente.validate(null))}) {
            Assertions.assertEquals("JBS-VAL-01", e.getCode());
            Assertions.assertInstanceOf(SifenValidationException.class, e);
            Assertions.assertTrue(e.getMessage().contains("No se recibió el documento a validar"), e.getMessage());
            Assertions.assertEquals(comoSign.getCode(), e.getCode());
            Assertions.assertEquals(comoSign.getClass(), e.getClass());
        }
    }

    /**
     * Fila 5: una falla interna no prevista del conversor sale como {@code JBS-INT-00}, con la causa original y el id de
     * correlación (DA15: tipo, código y el texto exacto del diseño).
     */
    @Test
    public void fila5_unaFallaInternaSaleComoJbsInt00() {
        EntradaDE entrada = CasosEntrada.de01().build();
        IllegalStateException causa = new IllegalStateException("falla interna de prueba");
        SifenException e = Assertions.assertThrows(SifenException.class, () -> EntradaDEFacade.toDocument(entrada, x -> {
            throw causa;
        }));
        Assertions.assertEquals("JBS-INT-00", e.getCode());
        Assertions.assertEquals(ErrorCategory.INTERNAL, e.getCategory());
        Assertions.assertSame(causa, e.getCause());
        Assertions.assertTrue(e.getCorrelationId().matches("[0-9a-f]{8}"), e.getCorrelationId());
        Assertions.assertTrue(e.getTechnicalDetail().contains("IllegalStateException"), e.getTechnicalDetail());
        Assertions.assertFalse(e.getUserMessage().contains("falla interna de prueba"), "el mensaje del JDK no va al usuario");
        Assertions.assertEquals("Ocurrió un error interno en la librería de SIFEN.", e.getUserMessage());
        // una NullPointerException interna, igual
        SifenException npe = Assertions.assertThrows(SifenException.class, () -> EntradaDEFacade.toDocument(entrada, x -> {
            throw new NullPointerException();
        }));
        Assertions.assertEquals("JBS-INT-00", npe.getCode());
    }

    /** Fila 5, por {@code validate}: la misma falla interna del conversor sale de {@code validate} como {@code JBS-INT-00}. */
    @Test
    public void fila5_porValidateTambienSaleComoJbsInt00() {
        ArithmeticException causa = new ArithmeticException("falla interna de prueba");
        InvocationHandler h = (proxy, metodo, args) -> {
            if (metodo.getName().equals("toDocument") && metodo.getParameterCount() == 1
                    && metodo.getParameterTypes()[0] == EntradaDE.class) {
                return EntradaDEFacade.toDocument((EntradaDE) args[0], x -> {
                    throw causa;
                });
            }
            if (metodo.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, metodo, args);
            }
            try {
                return metodo.invoke(cliente, args);
            } catch (InvocationTargetException x) {
                throw x.getCause();
            }
        };
        ISifenClient conFalla = (ISifenClient) Proxy.newProxyInstance(ISifenClient.class.getClassLoader(),
                new Class<?>[] {ISifenClient.class}, h);
        SifenException e = Assertions.assertThrows(SifenException.class, () -> conFalla.validate(CasosEntrada.de01().build()));
        Assertions.assertEquals("JBS-INT-00", e.getCode());
        // DA15: con la causa original y el id de correlación, y el mensaje del código, no uno propio
        Assertions.assertSame(causa, e.getCause());
        Assertions.assertTrue(e.getCorrelationId().matches("[0-9a-f]{8}"), e.getCorrelationId());
        Assertions.assertEquals("Ocurrió un error interno en la librería de SIFEN.", e.getUserMessage());
    }

    /** Negativo: el mismo argumento no nulo no lanza (la excepción es solo por el error de uso). */
    @Test
    public void conElArgumentoNoNuloNoLanza() {
        EntradaDE factura = CasosEntrada.de01().build();
        Assertions.assertDoesNotThrow(() -> EntradaDE.notaCredito(factura, null).build());
        Assertions.assertDoesNotThrow(() -> EntradaDE.notaDebito(factura, null).build());
        Assertions.assertDoesNotThrow(() -> Item.create(factura.getItems().get(0)).build());
    }
}
