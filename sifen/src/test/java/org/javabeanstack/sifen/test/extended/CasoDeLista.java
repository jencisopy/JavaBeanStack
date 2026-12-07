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
package org.javabeanstack.sifen.test.extended;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marca el test que fija un elemento de una de las tres listas cerradas de la entrada neutra (diseño, «Valores por
 * omisión», «Conversor» y «Normalizaciones en {@code build()}»; CA5-07): una fila de «Valores por omisión»
 * ({@code V01} a {@code V15}, en el orden de la tabla), una regla de estructura ({@code S1} a {@code S15}) o una
 * normalización ({@code N1} a {@code N6}). Hay un test marcado por elemento; {@code ListasCerradasEntradaTest} lo
 * comprueba.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface CasoDeLista {

    /**
     * El elemento.
     *
     * @return {@code V01}…{@code V15}, {@code S1}…{@code S15} o {@code N1}…{@code N6}.
     */
    String value();
}
