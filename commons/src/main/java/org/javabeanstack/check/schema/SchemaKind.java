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
package org.javabeanstack.check.schema;

/**
 * Tipo de un elemento de la estructura de una base.
 *
 * @author Jorge Enciso
 */
public enum SchemaKind {
    /** Tabla. */
    TABLE,
    /** Vista. */
    VIEW,
    /** Campo de una tabla o de una vista. */
    COLUMN,
    /** Clave primaria. */
    PRIMARY_KEY,
    /** Clave o índice único. */
    UNIQUE_KEY,
    /** Clave foránea. */
    FOREIGN_KEY;

    /**
     * Indica si contiene a los demás elementos.
     *
     * @return verdadero para una tabla o una vista.
     */
    public boolean isContainer() {
        return this == TABLE || this == VIEW;
    }
}
