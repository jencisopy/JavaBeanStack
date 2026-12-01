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
package org.javabeanstack.sifen.simulator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.javabeanstack.sifen.api.ResultStatus;

/**
 * Respuestas de SIFEN-test grabadas para {@link SifenSimulator} (plan JBSSIF, §12.4.4): una por cada código y mensaje
 * que dio el ambiente de pruebas en la batería ampliada de la Fase 12 y que el simulador no tenía grabado (rechazos de
 * datos de la recepción, la observación 1005 real, el 0160 con sus tres mensajes, el 0100 de servidor y los rechazos de
 * eventos). Sirven para probar sin red cómo reacciona la aplicación a cada uno.
 *
 * <p>El catálogo es {@code responses/sifen-test-fase12.tsv}. De SIFEN-test se tomaron solo el {@code dCodRes}, el
 * {@code dMsgRes} y el estado que dio la librería en vivo; la respuesta se arma sobre las plantillas de {@link Scenario}
 * ({@link Scenario#rejected(String, String)}, {@link Scenario#approvedWithObservation(String, String)} y
 * {@link Scenario#eventRejected(String, String)}), así que {@code dEstRes}, la estructura, la fecha y el protocolo son
 * los de la plantilla. No lleva datos del emisor ni de terceros: en una recepción, el CDC y el digest son los del DE
 * que recibe el simulador.</p>
 *
 * <pre>{@code
 * sim.once(SimulatedService.RECEIVE_DE, RecordedResponses.scenario("recepcion-1331"));
 * SendResult r = sifen.send(firmado);   // REJECTED, 1331, el mensaje de SIFEN-test
 * RecordedResponses.Entry e = RecordedResponses.entry("evento-4009");
 * sim.once(e.getService(), e.scenario());
 * }</pre>
 */
public final class RecordedResponses {
    /** Nombre del catálogo dentro de {@code responses/}. */
    public static final String CATALOG = "sifen-test-fase12.tsv";

    private static final Map<String, Entry> ENTRIES = load();

    private RecordedResponses() {
    }

    /**
     * Una respuesta grabada: su clave, el servicio que la contesta, la plantilla, el código, el estado esperado de la
     * librería, los casos de la batería que la recibieron y el mensaje. Inmutable.
     */
    public static final class Entry {
        private final String id;
        private final SimulatedService service;
        private final String template;
        private final String code;
        private final ResultStatus status;
        private final String cases;
        private final String message;

        Entry(String id, SimulatedService service, String template, String code, ResultStatus status, String cases,
                String message) {
            this.id = id;
            this.service = service;
            this.template = template;
            this.code = code;
            this.status = status;
            this.cases = cases;
            this.message = message;
        }

        /** @return la clave, p. ej. {@code recepcion-1331}. */
        public String getId() {
            return id;
        }

        /** @return el servicio que contesta: {@link SimulatedService#RECEIVE_DE} o {@link SimulatedService#EVENT}. */
        public SimulatedService getService() {
            return service;
        }

        /** @return la plantilla: {@code rejected}, {@code approvedWithObservation} o {@code eventRejected}. */
        public String getTemplate() {
            return template;
        }

        /** @return el {@code dCodRes} de SIFEN-test. */
        public String getCode() {
            return code;
        }

        /** @return el estado que dio la librería en vivo con esta respuesta. */
        public ResultStatus getStatus() {
            return status;
        }

        /** @return los casos de la batería de la Fase 12 que la recibieron, separados por coma. */
        public String getCases() {
            return cases;
        }

        /** @return el {@code dMsgRes} de SIFEN-test, tal cual. */
        public String getMessage() {
            return message;
        }

        /**
         * Arma el escenario sobre la plantilla de {@link Scenario}.
         *
         * @return un escenario nuevo con el código y el mensaje de esta respuesta.
         */
        public Scenario scenario() {
            switch (template) {
                case "rejected":
                    return Scenario.rejected(code, message);
                case "approvedWithObservation":
                    return Scenario.approvedWithObservation(code, message);
                case "eventRejected":
                    return Scenario.eventRejected(code, message);
                default:
                    throw new IllegalStateException("Plantilla desconocida en " + CATALOG + ": " + template);
            }
        }

        @Override
        public String toString() {
            return "RecordedResponses.Entry[" + id + ", " + service + ", " + code + ", " + status + "]";
        }
    }

    /**
     * Todas las respuestas grabadas, en el orden del catálogo.
     *
     * @return lista inmodificable.
     */
    public static List<Entry> entries() {
        return Collections.unmodifiableList(new ArrayList<>(ENTRIES.values()));
    }

    /**
     * Una respuesta grabada por su clave.
     *
     * @param id clave, p. ej. {@code recepcion-1331} o {@code evento-4009}.
     * @return la respuesta.
     * @throws IllegalArgumentException si la clave no está en el catálogo.
     */
    public static Entry entry(String id) {
        Entry e = ENTRIES.get(Objects.requireNonNull(id, "id"));
        if (e == null) {
            throw new IllegalArgumentException("No hay respuesta grabada " + id + " en " + CATALOG);
        }
        return e;
    }

    /**
     * El escenario de una respuesta grabada: {@code entry(id).scenario()}.
     *
     * @param id clave.
     * @return el escenario.
     * @throws IllegalArgumentException si la clave no está en el catálogo.
     */
    public static Scenario scenario(String id) {
        return entry(id).scenario();
    }

    private static Map<String, Entry> load() {
        Map<String, Entry> m = new LinkedHashMap<>();
        boolean header = true;
        for (String line : Scenario.read(Scenario.RESOURCES + CATALOG).split("\n")) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            if (header) {
                header = false;
                continue;
            }
            String[] c = line.split("\t", -1);
            if (c.length != 7) {
                throw new IllegalStateException(CATALOG + ": se esperaban 7 columnas en " + c[0]);
            }
            Entry e = new Entry(c[0], SimulatedService.valueOf(c[1]), c[2], c[3], ResultStatus.valueOf(c[4]), c[5], c[6]);
            if (m.put(e.getId(), e) != null) {
                throw new IllegalStateException(CATALOG + ": clave repetida " + e.getId());
            }
        }
        return m;
    }
}
