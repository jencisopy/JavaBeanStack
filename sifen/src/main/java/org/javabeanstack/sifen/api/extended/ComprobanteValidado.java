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
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.javabeanstack.sifen.Provisional;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.validation.ValidationError;
import org.javabeanstack.sifen.core.validation.ValidationResult;

/**
 * El resultado de {@code ISifenClient.validate(Comprobante)} (D19, D35): el documento convertido, los
 * errores y los avisos con la ruta de la entrada, el resultado de {@code DEValidator} tal cual y si el comprobante
 * es válido.
 *
 * <p>No decide ni corrige nada. Los errores son los de {@code DEValidator} (severidad {@code ERROR}), en su orden, con la
 * ruta traducida por {@link Comprobante#pathOf(String)}, y después uno por cada valor no admitido del comprobante
 * ({@link Comprobante#getValoresNoAdmitidos()}, D26), en el orden del comprobante: un valor no admitido impide siempre la
 * firma, también en un dato opcional. Si el dato era obligatorio, {@code DEValidator} informa además su regla de
 * «falta»: son dos errores sobre el mismo dato.</p>
 *
 * <p>Inmutable; el documento de {@link #getDocumento()} no lo es (es el grafo {@code Tg*} de siempre). {@code equals} y
 * {@code hashCode} por sus datos (el documento y el resultado de la validación, por identidad); su {@code toString}
 * muestra la cantidad de errores.</p>
 */
@Provisional
public final class ComprobanteValidado {
    private final Comprobante comprobante;
    private final DocumentoElectronico documento;
    private final ValidationResult validacion;
    private final List<ErrorComprobante> errores;
    private final List<ErrorComprobante> avisos;

    private ComprobanteValidado(Comprobante comprobante, DocumentoElectronico documento, ValidationResult validacion) {
        this.comprobante = comprobante;
        this.documento = documento;
        this.validacion = validacion;
        List<ErrorComprobante> e = new ArrayList<>();
        for (ValidationError error : validacion.getErrors()) {
            e.add(ErrorComprobante.deRegla(error));
        }
        for (Map.Entry<String, String> noAdmitido : comprobante.getValoresNoAdmitidos().entrySet()) {
            e.add(ErrorComprobante.deValorNoAdmitido(noAdmitido.getKey(), noAdmitido.getValue()));
        }
        this.errores = List.copyOf(e);
        List<ErrorComprobante> a = new ArrayList<>();
        for (ValidationError aviso : validacion.getWarnings()) {
            a.add(ErrorComprobante.deRegla(aviso));
        }
        this.avisos = List.copyOf(a);
    }

    /**
     * Arma el resultado de la validación de un comprobante. Lo llama {@code ISifenClient.validate}; es público porque
     * el cliente está en otro paquete. Para validar un comprobante se usa {@code validate(comprobante)}.
     *
     * @param comprobante el comprobante validado.
     * @param documento   el documento que dio {@code toDocument(comprobante)}.
     * @param validacion  el resultado de {@code validateDE(documento)}.
     * @return el resultado.
     * @throws IllegalArgumentException si algún parámetro es {@code null} (D43).
     */
    public static ComprobanteValidado create(Comprobante comprobante, DocumentoElectronico documento,
            ValidationResult validacion) {
        requerido(comprobante, "comprobante");
        requerido(documento, "documento");
        requerido(validacion, "validacion");
        return new ComprobanteValidado(comprobante, documento, validacion);
    }

    /** Mensaje de D43 para un parámetro nulo de {@link #create}. */
    private static void requerido(Object valor, String nombre) {
        if (valor == null) {
            throw new IllegalArgumentException("ComprobanteValidado.create: el parámetro \"" + nombre + "\" es nulo. "
                    + "Este método lo llama ISifenClient.validate; para validar un comprobante use validate(comprobante).");
        }
    }

    /**
     * Devuelve el documento convertido, listo para {@code sign} si {@link #isValida()}.
     *
     * @return el documento.
     */
    public DocumentoElectronico getDocumento() {
        return documento;
    }

    /**
     * Devuelve los errores: los de {@code DEValidator}, en su orden, y después los valores no admitidos, en el orden del
     * comprobante.
     *
     * <p>Ese orden es fijo (I4-03), el de {@link Comprobante#getValoresNoAdmitidos()}: primero los propios del
     * comprobante y después los del emisor, el receptor, los ítems, los pagos, el crédito, los documentos asociados, el transporte y el
     * vendedor, cada uno en su orden de carga.</p>
     *
     * <p>Un dato cargado en un tipo de documento que no le corresponde aparece acá solo si es de la remisión (E500a); el
     * de la factura, la autofactura o las notas aparece en {@link #getAvisos()} (E010a, E300a, E400a) y deja el
     * comprobante válido: conviene revisar los avisos (DA14).</p>
     *
     * <p>El E500a de un dato de la remisión puede venir acompañado de los errores de los campos de la remisión que
     * faltan: JBS-E-27 (responsable de la emisión), JBS-E-28 (kilómetros) y, con transporte y el motivo de traslado 5
     * (importación), JBS-E-150 (número de despacho de importación).</p>
     *
     * <p>Hay <b>un error por clave</b> de {@link Comprobante#getValoresNoAdmitidos()}, no uno por valor (DA13): la ruta es
     * una sola y el error lleva el texto completo de la clave, que en {@code credito.cantidadCuotas} puede traer dos
     * valores separados por {@code "; "} (DA4).</p>
     *
     * @return una lista inmodificable; vacía si el comprobante es válido.
     */
    public List<ErrorComprobante> getErrores() {
        return errores;
    }

    /**
     * Devuelve los avisos de {@code DEValidator} (severidad {@code WARNING}), que no impiden firmar.
     *
     * <p>Revíselos: un dato cargado en un tipo de documento que no le corresponde aparece acá y no en
     * {@link #getErrores()}. El vendedor fuera de la autofactura (E300a, ruta {@code vendedor}), el motivo de la nota
     * fuera de las notas (E400a, ruta {@code gDtipDE.gCamNCDE}) y los datos de la factura fuera de ella (E010a, ruta
     * {@code gDtipDE.gCamFE}) dejan {@link #isValida()} verdadero y no salen en el XML: el dato se pierde con solo un
     * aviso (S13, DA14).</p>
     *
     * @return una lista inmodificable; vacía si no hay ninguno.
     */
    public List<ErrorComprobante> getAvisos() {
        return avisos;
    }

    /**
     * Devuelve lo que hizo el gestor de eventos con el comprobante validado: los mismos ajustes que
     * {@link Comprobante#getAjustes()}, junto al resultado de la validación. Un ajuste no es un error: la validación
     * corre sobre lo que quedó, y un {@code GESTOR_FALLIDO} no impide firmar.
     *
     * <p>No entran en {@code equals} ni en {@code hashCode}, como en el comprobante.</p>
     *
     * @return una lista inmodificable; vacía sin gestor o si el gestor no tocó nada.
     */
    public List<Ajuste> getAjustes() {
        return comprobante.getAjustes();
    }

    /**
     * Devuelve el resultado de {@code DEValidator} tal cual, sin los valores no admitidos.
     *
     * @return el resultado.
     */
    public ValidationResult getValidacion() {
        return validacion;
    }

    /**
     * Devuelve si el comprobante es válido: sin errores de {@code DEValidator} ni valores no admitidos.
     *
     * @return {@code true} si {@link #getErrores()} está vacía.
     */
    public boolean isValida() {
        return errores.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ComprobanteValidado)) {
            return false;
        }
        ComprobanteValidado v = (ComprobanteValidado) o;
        return comprobante.equals(v.comprobante) && documento == v.documento && validacion == v.validacion
                && errores.equals(v.errores) && avisos.equals(v.avisos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(comprobante, System.identityHashCode(documento), System.identityHashCode(validacion), errores,
                avisos);
    }

    @Override
    public String toString() {
        return "ComprobanteValidado[errores=" + errores.size() + ", avisos=" + avisos.size() + "]";
    }
}
