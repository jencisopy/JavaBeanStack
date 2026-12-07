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
package org.javabeanstack.sifen.internal.calc;

/**
 * Un dato del documento no permite armarlo (plan JBSSIF, §7.8, tanda de defectos; ADR {@code Jbs_sifen_arquitectura.md},
 * pasos §7.3.5 y §7.3.6): un obligatorio que falta (E3-02, E3-03) o un importe con el que el cálculo no puede seguir
 * (E7-01, E7-02). Lleva el código de la regla de la validación previa que corresponde a esa misma entrada y la ruta
 * del campo, con el formato del catálogo de reglas y sin índices ({@code gDtipDE.gCamCond.gPagCred}).
 *
 * <p>Uso interno: la lanzan el cálculo y la escritura del XML ({@code internal.xml}, que puede usar este paquete),
 * con la validación previa apagada o con una regla que no se evalúa; la fachada ({@code Operations.translate}) la
 * traduce a una {@code SifenException} con el código de la regla y la ruta al principio del mensaje, y nunca sale.
 * Vive en {@code internal.calc} porque es el único paquete que el cálculo y la escritura pueden usar los dos (R3 de
 * {@code LayerRulesTest}).</p>
 */
public final class FieldRuleException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final String rule;
    private final String path;

    /**
     * Crea la excepción.
     *
     * @param rule  código de la regla ({@code E640}, {@code JBS-F-05}…).
     * @param path  ruta del campo, sin índices.
     * @param cause la excepción que la originó, o {@code null}.
     */
    public FieldRuleException(String rule, String path, Throwable cause) {
        super(rule + " " + path, cause);
        this.rule = rule;
        this.path = path;
    }

    /**
     * Crea la excepción de un dato obligatorio que falta.
     *
     * @param rule código de la regla.
     * @param path ruta del campo, sin índices.
     */
    public FieldRuleException(String rule, String path) {
        this(rule, path, null);
    }

    /**
     * Devuelve el código de la regla de la validación previa que corresponde al dato.
     *
     * @return el código.
     */
    public String getRule() {
        return rule;
    }

    /**
     * Devuelve la ruta del campo, sin índices.
     *
     * @return la ruta.
     */
    public String getPath() {
        return path;
    }
}
