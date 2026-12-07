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
package org.javabeanstack.sifen.ejemplos;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Corre los ejemplos de la entrada neutra que trae la guía de uso, cada uno contra su propio simulador y sin red, y
 * comprueba su salida esperada línea por línea.
 *
 * <p>Cada clase {@code *Ejemplo} de este paquete es, sin la cabecera de licencia, el texto de un bloque de la guía; la
 * salida esperada de cada método de este test es la que la guía muestra debajo del bloque. Si se cambia un ejemplo, se
 * cambia también la guía.</p>
 */
public class EjemplosEntradaNeutraTest {

    /** Corre el {@code main} del ejemplo con {@code System.out} capturado y devuelve sus líneas. */
    static List<String> correr(Class<?> ejemplo) throws Exception {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            Method main = ejemplo.getMethod("main", String[].class);
            main.invoke(null, (Object) new String[0]);
        } catch (InvocationTargetException e) {
            throw new AssertionError(ejemplo.getSimpleName() + " lanzó " + e.getCause(), e.getCause());
        } finally {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8).lines().toList();
    }

    /** La salida del ejemplo es exactamente la esperada, en el mismo orden. */
    static void afirmarSalida(Class<?> ejemplo, String... esperada) throws Exception {
        Assertions.assertEquals(List.of(esperada), correr(ejemplo), ejemplo.getSimpleName());
    }

    @Test
    public void factura() throws Exception {
        afirmarSalida(FacturaEntradaEjemplo.class,
                "DV calculado del emisor: 5",
                "Moneda del pago (por omisión): PYG",
                "Válida: true, avisos: 0",
                "CDC de 44 dígitos",
                "Total: 100000, IVA 10 %: 9090.91",
                "Envío: APPROVED (0260)");
    }

    @Test
    public void remisionConTransporte() throws Exception {
        afirmarSalida(RemisionEntradaEjemplo.class,
                "Relevancia: TOLERANCIA_DE_QUIEBRA, quiebra o merma: 0 / 0",
                "Válida: true",
                "Envío: APPROVED (0260)");
    }

    @Test
    public void autofactura() throws Exception {
        afirmarSalida(AutofacturaEntradaEjemplo.class,
                "Válida: true",
                "Envío: APPROVED (0260)");
    }

    @Test
    public void notaDesdeLaFactura() throws Exception {
        afirmarSalida(NotaDesdeFacturaEjemplo.class,
                "Asociada al CDC de la factura: true",
                "Mismo emisor y receptor: true",
                "Válida: true",
                "Envío: APPROVED (0260)");
    }

    @Test
    public void contadoEfectivo() throws Exception {
        afirmarSalida(ContadoEfectivoEjemplo.class,
                "Contado en efectivo: true, pagos cargados: 0",
                "Monto del pago: 100000",
                "Válida: true",
                "Igual al total firmado: true");
    }

    @Test
    public void cuotasGeneradas() throws Exception {
        afirmarSalida(CuotasGeneradasEjemplo.class,
                "Cuotas: 3",
                "33333 vence el 2027-01-31",
                "33333 vence el 2027-02-28",
                "33334 vence el 2027-03-31",
                "Válida: true");
    }

    @Test
    public void codigosPrimitivos() throws Exception {
        afirmarSalida(CodigosPrimitivosEjemplo.class,
                "Tipo de transacción: VENTA_MERCADERIA, moneda: PYG",
                "Válida: true",
                "Tipo de transacción: null, no admitidos: {tipoTransaccion=99}",
                "tipoTransaccion (D011): Falta el tipo de transacción.",
                "tipoTransaccion (no admitido: 99): El valor «99» no se puede cargar en este dato: no es un código de la "
                        + "tabla del manual técnico, no es un número válido o está fuera del rango admitido.");
    }

    @Test
    public void validacion() throws Exception {
        afirmarSalida(ValidacionEntradaEjemplo.class,
                "Válida: false",
                "Error en indicadorPresencia (JBS-E-02): Falta el indicador de presencia.",
                "Error en indicadorPresencia (no admitido: 99): El valor «99» no se puede cargar en este dato: no es un "
                        + "código de la tabla del manual técnico, no es un número válido o está fuera del rango admitido.",
                "Aviso en pagos (JBS-E-30): La suma de las formas de pago no coincide con el total a pagar.",
                "Válida: true, avisos: 0",
                "Firmada: CDC de 44 dígitos");
    }
}
