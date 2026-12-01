/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso Email: jorge.enciso.r@gmail.com jenciso@javabeanstack.org
*
* This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General
* Public License as published by the Free Software Foundation; either version 3 of the License, or (at your option) any
* later version.
*
* This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied
* warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public License for more
* details.
*
* You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the
* Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA 02110-1301 USA
 */
package org.javabeanstack.sifen.internal.http;

/**
 * Receptor de los eventos de transporte (plan JBSSIF, Fase 7, §7.2.8; D66; ADR {@code Jbs_sifen_arquitectura.md},
 * «Eventos de transporte»): la conexión lo llama una vez por intercambio, en el punto donde antes escribía la traza.
 *
 * <p>Lo entrega quien crea la conexión ({@code internal.facade.ClientCore}, con {@link
 * SifenConnection#create(ExchangeListener)}). En 2.3 el único suscriptor es la traza ({@link
 * ExchangeTrace#subscriber()}); las métricas son de §8.9. El número de intento no va en el evento: lo conoce {@code
 * BaseRequest}, y pasarlo pediría cambiar {@link SifenConnection#exchange} (M7-89, diferido a §8.9).</p>
 *
 * <p>Un receptor no debería lanzar: si lanza una excepción no comprobada, la conexión la registra a DEBUG y sigue, sin
 * cortar la operación.</p>
 */
@FunctionalInterface
public interface ExchangeListener {

    /**
     * Recibe un intercambio terminado, bien o con falla.
     *
     * @param event el intercambio.
     */
    void onExchange(ExchangeEvent event);
}
