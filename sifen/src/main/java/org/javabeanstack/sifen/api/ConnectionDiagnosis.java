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
package org.javabeanstack.sifen.api;

import java.io.Serializable;
import java.util.List;
import org.javabeanstack.sifen.Provisional;

/**
 * Diagnóstico de la conexión con SIFEN por etapas (proxy, DNS, TCP, TLS, una por cada servicio y una consulta real), sin
 * enviar ningún documento (contrato v1, plan JBSSIF, §10.2; {@code ISifenClient.checkConnection}, que
 * implementa §5.3). Inmutable y serializable.
 *
 * <p>Una etapa que falla puede ser solo un <b>aviso</b> ({@link Step#isWarning()}): no impide emitir y no hace
 * falsa a {@link #isOk()} (plan MKSIF, D157).</p>
 *
 * <p><b>PROVISIONAL</b> en su detalle: los nombres y la cantidad de etapas siguen provisionales
 * y pueden cambiar dentro de {@code 2.x}; las firmas de {@link #isOk()}, {@link #getSteps()} y {@link
 * #getOperationId()} son estables.</p>
 *
 * <p><b>Cambio de la 2.3.0</b>: hasta la 2.2.0 {@link #isOk()} era verdadero solo con todas las etapas superadas;
 * ahora lo es también si lo único que falló es un aviso. Quien necesite que no haya ninguno mira además {@link
 * #hasWarnings()}. Desde la misma versión termina con {@link #PROCESSING}.</p>
 */
@Provisional
public final class ConnectionDiagnosis implements Serializable {
    /** Etapa del servicio de consulta de documentos. */
    public static final String QUERY_DE = "QUERY_DE";
    /** Etapa del servicio de envío de un documento. */
    public static final String SEND = "SEND";
    /** Etapa del servicio de envío por lote. */
    public static final String SEND_BATCH = "SEND_BATCH";
    /** Etapa del servicio de eventos. */
    public static final String EVENT = "EVENT";
    /** Etapa del servicio de consulta de lote. */
    public static final String QUERY_BATCH = "QUERY_BATCH";
    /** Etapa del servicio de consulta de RUC. */
    public static final String QUERY_RUC = "QUERY_RUC";
    /**
     * Etapa final: una consulta real, la de un documento que no existe, para saber si SIFEN está procesando los pedidos y
     * no solo publicando sus servicios (plan MKSIF, D162). Está solo si {@link #QUERY_DE} salió bien. Si SIFEN no
     * está procesando, su código es {@code JBS-CONEX-12}; si contesta otra cosa y no se sabe la causa, {@code
     * JBS-CONEX-13}. No comprueba el envío, porque el diagnóstico no envía documentos: SIFEN
     * puede procesar las consultas y rechazar los envíos.
     */
    public static final String PROCESSING = "PROCESSING";

    private static final long serialVersionUID = 1L;

    private final List<Step> steps;
    private final String operationId;

    private ConnectionDiagnosis(List<Step> steps, String operationId) {
        this.steps = ApiValues.list(steps);
        this.operationId = ApiValues.text(operationId);
    }

    /**
     * Crea un diagnóstico.
     *
     * @param steps       etapas en el orden en que se probaron.
     * @param operationId id de la operación.
     * @return el diagnóstico.
     */
    public static ConnectionDiagnosis of(List<Step> steps, String operationId) {
        return new ConnectionDiagnosis(steps, operationId);
    }

    /**
     * Indica si la conexión sirve para emitir: todas las etapas salieron bien, salvo las que son solo un aviso.
     *
     * @return {@code true} si hay al menos una etapa y ninguna falló, sin contar los avisos ({@link #hasWarnings()}).
     */
    public boolean isOk() {
        return !steps.isEmpty() && steps.stream().allMatch(s -> s.isOk() || s.isWarning());
    }

    /**
     * Indica si alguna etapa falló sin impedir la emisión.
     *
     * @return {@code true} si hay al menos una etapa con {@link Step#isWarning()}.
     */
    public boolean hasWarnings() {
        return steps.stream().anyMatch(Step::isWarning);
    }

    /**
     * Devuelve las etapas, en el orden en que se probaron.
     *
     * @return lista inmodificable.
     */
    public List<Step> getSteps() {
        return steps;
    }

    /**
     * Devuelve el id de la operación: el mismo que encabeza las líneas del log.
     *
     * @return ocho caracteres hexadecimales.
     */
    public String getOperationId() {
        return operationId;
    }

    @Override
    public String toString() {
        return "ConnectionDiagnosis[ok=" + isOk() + ", " + steps + ", op=" + operationId + "]";
    }

    /** Una etapa del diagnóstico. Inmutable y serializable. */
    public static final class Step implements Serializable {
        private static final long serialVersionUID = 1L;

        private final String name;
        private final boolean ok;
        private final long durationMs;
        private final String code;
        private final String message;
        private final boolean warning;

        private Step(String name, boolean ok, boolean warning, long durationMs, String code, String message) {
            this.name = ApiValues.text(name);
            this.ok = ok;
            this.warning = warning;
            this.durationMs = durationMs;
            this.code = ApiValues.text(code);
            this.message = ApiValues.text(message);
        }

        /**
         * Crea una etapa que salió bien.
         *
         * @param name       nombre de la etapa ({@code PROXY}, {@code DNS}, {@code TCP}, {@code TLS}, {@code HTTP} o la
         *                   de un servicio, p. ej. {@link ConnectionDiagnosis#SEND}).
         * @param durationMs tiempo de la etapa.
         * @return la etapa.
         */
        public static Step ok(String name, long durationMs) {
            return new Step(name, true, false, durationMs, "", "");
        }

        /**
         * Crea una etapa que falló.
         *
         * @param name       nombre de la etapa.
         * @param durationMs tiempo hasta la falla.
         * @param code       código del error ({@code JBS-CONEX-*}).
         * @param message    mensaje para pantalla.
         * @return la etapa.
         */
        public static Step failed(String name, long durationMs, String code, String message) {
            return new Step(name, false, false, durationMs, code, message);
        }

        /**
         * Crea una etapa que falló y es solo un aviso: no impide emitir.
         *
         * @param name       nombre de la etapa.
         * @param durationMs tiempo hasta la falla.
         * @param code       código del error ({@code JBS-CONEX-*}).
         * @param message    mensaje para pantalla.
         * @return la etapa.
         */
        public static Step warning(String name, long durationMs, String code, String message) {
            return new Step(name, false, true, durationMs, code, message);
        }

        /**
         * Devuelve el nombre de la etapa.
         *
         * @return el nombre.
         */
        public String getName() {
            return name;
        }

        /**
         * Indica si la etapa salió bien.
         *
         * @return {@code true} si salió bien.
         */
        public boolean isOk() {
            return ok;
        }

        /**
         * Indica si la etapa falló sin impedir la emisión.
         *
         * @return {@code true} si es un aviso; en ese caso {@link #isOk()} es {@code false} y hay código y mensaje.
         */
        public boolean isWarning() {
            return warning;
        }

        /**
         * Devuelve el tiempo de la etapa.
         *
         * @return milisegundos.
         */
        public long getDurationMs() {
            return durationMs;
        }

        /**
         * Devuelve el código del error de la etapa.
         *
         * @return el código ({@code JBS-CONEX-*}); vacío si salió bien.
         */
        public String getCode() {
            return code;
        }

        /**
         * Devuelve el mensaje para pantalla del error de la etapa.
         *
         * @return el mensaje; vacío si salió bien.
         */
        public String getMessage() {
            return message;
        }

        @Override
        public String toString() {
            return name + (ok ? " ok" : " " + code) + (warning ? " (aviso)" : "") + " " + durationMs + " ms";
        }
    }
}
