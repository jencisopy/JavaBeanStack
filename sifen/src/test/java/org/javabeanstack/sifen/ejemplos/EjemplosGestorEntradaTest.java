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

import org.junit.jupiter.api.Test;

/**
 * Corre los tres ejemplos del gestor de eventos de la entrada que trae la guía de uso («Gestor de eventos de la
 * entrada»), cada uno contra su propio simulador y sin red, y comprueba su salida esperada línea por línea, como
 * {@link EjemplosEntradaNeutraTest}.
 *
 * <p>Cada clase es, sin la cabecera de licencia, el texto de un bloque de la guía; la salida esperada de cada método es
 * la que la guía muestra debajo del bloque. Si se cambia un ejemplo, se cambia también la guía.</p>
 */
public class EjemplosGestorEntradaTest {

    @Test
    public void gestorFlexible() throws Exception {
        EjemplosEntradaNeutraTest.afirmarSalida(GestorFlexibleEjemplo.class,
                "receptor.telefono: VACIADO",
                "receptor.direccion: VACIADO",
                "receptor.numeroCasa: VACIADO",
                "receptor.ubicacion: VACIADO",
                "Celular: +595 (981) 123-456",
                "Dirección del receptor cargado: RUTA FICTICIA KM 1",
                "Válida: true, ajustes: 4");
    }

    @Test
    public void gestorPropio() throws Exception {
        EjemplosEntradaNeutraTest.afirmarSalida(GestorPropioEjemplo.class,
                "receptor.codigoCliente: ASIGNADO",
                "receptor.email: MODIFICADO",
                "receptor.razonSocial: IGNORADO_NO_PERMITIDO (La ruta está fuera del techo: la librería no deja "
                        + "modificar este dato.)",
                "Código de cliente: RUC-80654321",
                "Correo: recepcion@example.com",
                "Razón social: CLIENTE FICTICIO S.A.",
                "Válida: true");
    }

    @Test
    public void politica() throws Exception {
        EjemplosEntradaNeutraTest.afirmarSalida(PoliticaComprobanteEjemplo.class,
                "receptor.telefono: VACIADO",
                "receptor.telefono: IGNORADO_NO_PERMITIDO (La política solo permite vaciar este campo.)",
                "receptor.direccion: VACIADO",
                "receptor.email: IGNORADO_NO_PERMITIDO (La política no permite modificar este campo.)",
                "Correo: recepcion@example.com",
                "receptor.ruc en la política: IllegalArgumentException",
                "Válida: true");
    }
}
