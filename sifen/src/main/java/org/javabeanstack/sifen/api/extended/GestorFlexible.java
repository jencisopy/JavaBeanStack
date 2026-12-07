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
package org.javabeanstack.sifen.api.extended;

import java.util.List;

/**
 * El gestor de ejemplo de {@link IGestorComprobante#flexible()}, con las reglas F1 y F2 (diseño, «El gestor de ejemplo»,
 * D47). Sin estado: una sola instancia para todos los documentos e hilos.
 *
 * <p>Ninguna de las dos copia una regla del catálogo: las del largo del teléfono (JBS-D-56, JBS-D-57) miran el largo,
 * no los caracteres, y la del departamento (JBS-D-49) es un aviso.</p>
 */
final class GestorFlexible implements IGestorComprobante {
    /** La única instancia. */
    static final GestorFlexible INSTANCIA = new GestorFlexible();

    private static final String TELEFONO = "receptor.telefono";
    private static final String CELULAR = "receptor.celular";
    private static final String DIRECCION = "receptor.direccion";
    private static final String NUMERO_CASA = "receptor.numeroCasa";
    private static final String UBICACION = "receptor.ubicacion";

    private GestorFlexible() {
    }

    @Override
    public void beforeBuild(VistaComprobante vista) {
        // F1: teléfono y celular con caracteres que no son de un teléfono
        for (String ruta : List.of(TELEFONO, CELULAR)) {
            Object valor = vista.get(ruta);
            if (valor instanceof String && !esTelefono((String) valor)) {
                vista.clear(ruta);
            }
        }
        // F2: dirección sin ciudad, todo o nada
        if (vista.get(DIRECCION) != null && sinCiudad(vista.get(UBICACION)) && vista.isVaciable(DIRECCION)
                && vista.isVaciable(NUMERO_CASA) && vista.isVaciable(UBICACION)) {
            vista.clear(DIRECCION);
            vista.clear(NUMERO_CASA);
            vista.clear(UBICACION);
        }
    }

    /**
     * Si todos los caracteres son de un teléfono: dígitos ASCII, espacio (U+0020), {@code +}, {@code -}, {@code (} o
     * {@code )}.
     */
    private static boolean esTelefono(String valor) {
        for (int i = 0; i < valor.length(); i++) {
            char c = valor.charAt(i);
            boolean permitido = c >= '0' && c <= '9' || c == ' ' || c == '+' || c == '-' || c == '(' || c == ')';
            if (!permitido) {
                return false;
            }
        }
        return true;
    }

    /** Sin ubicación, o con la ubicación sin ciudad. */
    private static boolean sinCiudad(Object ubicacion) {
        return !(ubicacion instanceof Ubicacion) || ((Ubicacion) ubicacion).getCiudad() == null;
    }

    @Override
    public String toString() {
        return "IGestorComprobante.flexible()";
    }
}
