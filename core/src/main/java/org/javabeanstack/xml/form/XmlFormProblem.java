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
package org.javabeanstack.xml.form;

import java.io.Serializable;

/**
 * Problema que {@link XmlFormData#validate()} encontró en un campo.
 *
 * @param fieldId {@code id} del campo; el del formulario si el problema es de
 * todo lo guardado.
 * @param label rótulo del campo o del formulario; si el campo no está en la
 * definición, su {@code id}.
 * @param type qué está mal.
 *
 * @author Jorge Enciso
 */
public record XmlFormProblem(String fieldId, String label, Type type) implements Serializable {

    /**
     * Qué está mal en el valor.
     */
    public enum Type {
        /** Es obligatorio y está vacío o tiene solo espacios. */
        REQUIRED,
        /** Es más largo que {@code maxlength}. */
        TOO_LONG,
        /** No es un número con punto decimal y sin separador de miles, o pasa de 100 caracteres. */
        NOT_A_NUMBER,
        /** No es una fecha {@code yyyy-MM-dd}. */
        NOT_A_DATE,
        /** No es una de las opciones de la lista. */
        NOT_AN_OPTION,
        /** Es menor que {@code min}, mayor que {@code max} o no cae en un paso de {@code step}. */
        OUT_OF_RANGE,
        /** El campo no está en la definición. */
        UNKNOWN_FIELD,
        /** El JSON no se puede leer, es de otro formulario o trae un valor que no es texto. */
        MALFORMED
    }
}
