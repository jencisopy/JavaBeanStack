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
package org.javabeanstack.sifen.core.types;

import java.util.Arrays;

public enum TcCondNeg {
    CFR("Costo y flete"),
    CIF("Costo, seguro y flete"),
    CIP("Transporte y seguros pagados hasta"),
    CPT("Transporte pagado hasta"),
    DAP("Entregada en el lugar convenido"),
    DAT("Entregada en terminal"),
    DDP("Entregada derechos pagados"),
    EXW("En fabrica"),
    FAS("Franco al costado del buque"),
    FCA("Franco transportista"),
    FOB("Franco a bordo");

    private String descripcion;

    TcCondNeg(String descripcion) {
        this.descripcion = descripcion;
    }

    /**
     * Busca la constante por su <b>código</b> ({@code FOB}), sin distinguir mayúsculas, y no por la descripción que dice
     * el nombre: así lo heredó la librería del fork original y se conserva por compatibilidad (CA7-02, I7-21). Para
     * buscar por la descripción se compara con {@link #getDescripcion()}.
     *
     * @param description el código de la constante ({@code FOB}); la descripción da {@code null}.
     * @return la constante con ese código, o {@code null} si no hay ninguna.
     */
    public static TcCondNeg getByDescription(String description) {
        return Arrays.stream(TcCondNeg.values()).filter(e -> e.name().equalsIgnoreCase(description)).findFirst().orElse(null);
    }

    public String getDescripcion() {
        return descripcion;
    }

    @Override
    public String toString() {
        return "{\"descripcion\":\"" + descripcion + "\"}";
    }
}