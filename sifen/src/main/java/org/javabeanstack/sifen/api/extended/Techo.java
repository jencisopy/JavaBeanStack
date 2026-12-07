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

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TiTiOpe;

/**
 * El techo del gestor de eventos de la entrada (diseño, «El techo», D45): la lista fija de los 15 campos que un gestor
 * puede escribir, con lo que se puede hacer en cada uno. Es la única fuente de {@link PoliticaComprobante#getTecho()}, de
 * la vista y de la política.
 *
 * <p><b>Invariante</b>: ningún campo del techo tiene valor por omisión de la entrada ni alimenta uno (D40); por eso el
 * orden entre el gestor y los valores por omisión no cambia el resultado (R31). Un campo que lo rompa no puede
 * entrar.</p>
 *
 * <p>Las rutas van como en la política, con {@code []} en las listas. La vista las recibe con índice; {@link #forma}
 * las pasa a esta forma. Nunca lanza.</p>
 */
final class Techo {
    /**
     * Una fila del techo.
     *
     * @param ruta       la ruta, con {@code []} en las listas.
     * @param soloVaciar si la ruta solo se puede vaciar (SIFEN la coteja contra sus tablas o el RUC, E8-01).
     * @param excepcion  si no se puede vaciar en la remisión ni en una operación con el exterior (B2F).
     */
    record Fila(String ruta, boolean soloVaciar, boolean excepcion) {
    }

    /** Las 15 filas, en el orden del diseño. */
    private static final Map<String, Fila> FILAS = filas();
    /** Las 15 rutas, en el orden del diseño; inmodificable. */
    static final List<String> RUTAS = List.copyOf(FILAS.keySet());

    private Techo() {
    }

    private static Map<String, Fila> filas() {
        List<Fila> l = new ArrayList<>();
        l.add(new Fila("infoEmisor", false, false));
        l.add(new Fila("emisor.nombreFantasia", true, false));
        l.add(new Fila("emisor.complementoDireccion1", false, false));
        l.add(new Fila("emisor.complementoDireccion2", false, false));
        l.add(new Fila("emisor.sucursal", false, false));
        l.add(new Fila("receptor.nombreFantasia", false, false));
        l.add(new Fila("receptor.direccion", false, true));
        l.add(new Fila("receptor.numeroCasa", true, true));
        l.add(new Fila("receptor.ubicacion", true, true));
        l.add(new Fila("receptor.telefono", false, false));
        l.add(new Fila("receptor.celular", false, false));
        l.add(new Fila("receptor.email", false, false));
        l.add(new Fila("receptor.codigoCliente", false, false));
        l.add(new Fila("transporte.salida.telefono", false, false));
        l.add(new Fila("transporte.entregas[].telefono", false, false));
        Map<String, Fila> m = new LinkedHashMap<>();
        for (Fila f : l) {
            m.put(f.ruta(), f);
        }
        return Collections.unmodifiableMap(m);
    }

    /**
     * La fila de una ruta.
     *
     * @param forma la ruta con {@code []} (la de {@link #forma}).
     * @return la fila, o {@code null} si no es del techo.
     */
    static Fila fila(String forma) {
        return forma == null ? null : FILAS.get(forma);
    }

    /**
     * Pasa una ruta de la vista (índice decimal desde 0, sin ceros a la izquierda) a la forma con {@code []}.
     *
     * @param ruta la ruta de la vista ({@code transporte.entregas[0].telefono}).
     * @return la ruta con {@code []}, o {@code null} si es nula o tiene un índice que no es válido en la vista
     *         ({@code []}, {@code [01]}, {@code [a]}, corchetes sin cerrar).
     */
    static String forma(String ruta) {
        if (ruta == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder(ruta.length());
        int i = 0;
        while (i < ruta.length()) {
            char c = ruta.charAt(i);
            if (c == ']') {
                return null;
            }
            if (c != '[') {
                sb.append(c);
                i++;
                continue;
            }
            int cierra = ruta.indexOf(']', i + 1);
            if (cierra < 0) {
                return null;
            }
            String indice = ruta.substring(i + 1, cierra);
            if (!indiceValido(indice)) {
                return null;
            }
            sb.append("[]");
            i = cierra + 1;
        }
        return sb.toString();
    }

    /** Un índice de la vista: {@code 0} o dígitos ASCII sin cero a la izquierda. */
    private static boolean indiceValido(String indice) {
        if (indice.isEmpty() || !Valores.soloDigitos(indice)) {
            return false;
        }
        for (int k = 0; k < indice.length(); k++) {
            char c = indice.charAt(k);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return indice.length() == 1 || indice.charAt(0) != '0';
    }

    /**
     * El primer índice de una ruta de la vista ya válida.
     *
     * @param ruta la ruta de la vista.
     * @return el índice, {@link Integer#MAX_VALUE} si no cabe en un {@code int}, o -1 si no tiene.
     */
    static int indice(String ruta) {
        int abre = ruta.indexOf('[');
        if (abre < 0) {
            return -1;
        }
        String texto = ruta.substring(abre + 1, ruta.indexOf(']', abre));
        if (texto.length() > 9) {
            return Integer.MAX_VALUE;
        }
        return Integer.parseInt(texto);
    }

    /**
     * Si el objeto del campo está cargado en el comprobante (M3).
     *
     * @param e el comprobante.
     * @param forma la ruta del techo con {@code []}.
     * @param indice el índice de la entrega, o -1.
     * @return {@code true} si se puede leer y escribir el campo.
     */
    static boolean cargado(Comprobante e, String forma, int indice) {
        if (forma.startsWith("emisor.")) {
            return e.getEmisor() != null;
        }
        if (forma.startsWith("receptor.")) {
            return e.getReceptor() != null;
        }
        if (forma.equals("transporte.salida.telefono")) {
            return e.getTransporte() != null && e.getTransporte().getSalida() != null;
        }
        if (forma.equals("transporte.entregas[].telefono")) {
            return e.getTransporte() != null && indice >= 0 && indice < e.getTransporte().getEntregas().size();
        }
        return true;   // infoEmisor: el comprobante siempre está
    }

    /**
     * El valor de un campo del techo en el comprobante.
     *
     * @param e el comprobante.
     * @param forma la ruta del techo con {@code []}.
     * @param indice el índice de la entrega, o -1.
     * @return el valor, o {@code null} si no está cargado o su objeto no está ({@link #cargado}).
     */
    static Object leer(Comprobante e, String forma, int indice) {
        if (!cargado(e, forma, indice)) {
            return null;
        }
        Emisor em = e.getEmisor();
        Receptor r = e.getReceptor();
        switch (forma) {
            case "infoEmisor":
                return e.getInfoEmisor();
            case "emisor.nombreFantasia":
                return em.getNombreFantasia();
            case "emisor.complementoDireccion1":
                return em.getComplementoDireccion1();
            case "emisor.complementoDireccion2":
                return em.getComplementoDireccion2();
            case "emisor.sucursal":
                return em.getSucursal();
            case "receptor.nombreFantasia":
                return r.getNombreFantasia();
            case "receptor.direccion":
                return r.getDireccion();
            case "receptor.numeroCasa":
                return r.getNumeroCasa();
            case "receptor.ubicacion":
                return r.getUbicacion();
            case "receptor.telefono":
                return r.getTelefono();
            case "receptor.celular":
                return r.getCelular();
            case "receptor.email":
                return r.getEmail();
            case "receptor.codigoCliente":
                return r.getCodigoCliente();
            case "transporte.salida.telefono":
                return e.getTransporte().getSalida().getTelefono();
            case "transporte.entregas[].telefono":
                return e.getTransporte().getEntregas().get(indice).getTelefono();
            default:
                return null;
        }
    }

    /**
     * Si el campo, o una de sus partes, tiene un valor no admitido (D26, M4).
     *
     * @param e el comprobante.
     * @param ruta la ruta de la vista, con índice.
     * @return {@code true} si {@link Comprobante#getValoresNoAdmitidos()} tiene la ruta o una que empieza con ella.
     */
    static boolean noAdmitido(Comprobante e, String ruta) {
        String parte = ruta + ".";
        for (String clave : e.getValoresNoAdmitidos().keySet()) {
            if (clave.equals(ruta) || clave.startsWith(parte)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Si el documento es uno donde la dirección del receptor es obligatoria (D213): la remisión o una operación con el
     * exterior ({@code iTiOpe} = 4, B2F).
     *
     * @param e el comprobante.
     * @return {@code true} en la remisión o en B2F.
     */
    static boolean direccionObligatoria(Comprobante e) {
        return e.getTipoDocumento() == TTiDE.NOTA_DE_REMISION_ELECTRONICA
                || e.getReceptor() != null && e.getReceptor().getTipoOperacion() == TiTiOpe.B2F;
    }
}
