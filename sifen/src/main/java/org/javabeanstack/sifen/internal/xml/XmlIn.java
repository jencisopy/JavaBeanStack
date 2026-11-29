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
package org.javabeanstack.sifen.internal.xml;

import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.response.UnconvertibleFieldException;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.function.Supplier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Lectura de un grupo del XML (plan JBSSIF, Fase 7, §7.2.4; ADR {@code Jbs_sifen_arquitectura.md}, «XML»): el
 * recorrido de los hijos de un elemento y las conversiones de texto, fecha y fecha y hora.
 *
 * <p><b>Regla de §7.2: «mueve, no corrige».</b> {@link #read} y {@link #children} son
 * {@code SifenObjectFactory.getFromNode}, con una referencia a constructor en lugar de {@code Class.newInstance()}
 * (E0-11): mismos nodos salteados (los que no son elementos, E2-04), misma traducción de una conversión que falla a
 * {@link UnconvertibleFieldException} y la misma ruta en ella. {@link #text}, {@link #date} y {@link #dateTime} son
 * {@code ResponseUtil.getTextValue}, {@code getDateValue} y {@code getDateTimeValue}, con el mismo trato del nodo sin
 * hijos (devuelve {@code null}) y los mismos patrones. Lo único que cambia es la categoría del registro de los dos
 * avisos de {@link #text}: {@code XmlIn} en lugar de {@code ResponseUtil}.</p>
 *
 * <p>Durante §7.2.4 la lectura vieja ({@code SifenObjectFactory} y los {@code setValueFromChildNode} del modelo) y
 * esta clase convivieron. Cada clase pasó a leerse con esta, a través de la base, que despacha por
 * {@link XmlReaders}, cuando dio cero diferencias en la prueba diferencial de lectura (I7-22, D62): en el renglón 1,
 * los 39 del lote L1; en el 2, los 11 de la carga cruda (I7-73); en el 3, los 9 grupos de eventos que faltaban
 * (I7-74), y en el 4, las respuestas y las dos raíces. Desde el renglón 4 todo el modelo se lee así, y los dos
 * avisos de {@link #text} salen con la categoría {@code XmlIn} (I7-77). Desde el renglón 5,
 * {@code ResponseUtil.getTextValue}, {@code getDateValue} y {@code getDateTimeValue} delegan en {@link #text},
 * {@link #date} y {@link #dateTime} hasta §7.2.8.</p>
 */
public final class XmlIn {
    private static final Logger LOGGER = LogManager.getLogger(XmlIn.class);

    private XmlIn() {
    }

    /**
     * Carga en un grupo uno de los hijos de su elemento. Es lo que hacía {@code setValueFromChildNode} de cada grupo;
     * lo implementa el {@code readChild} de su clase {@code Xml}.
     *
     * @param <T> el grupo.
     */
    @FunctionalInterface
    public interface ChildReader<T> {
        /**
         * Carga el hijo en el grupo.
         *
         * @param group el grupo que se está leyendo.
         * @param child el elemento hijo.
         * @throws SifenException lo que lanza la lectura de un grupo hijo.
         */
        void read(T group, Node child) throws SifenException;
    }

    /**
     * Crea un grupo y le carga los hijos de su elemento. Era {@code SifenObjectFactory.getFromNode(Node, Class)}: el
     * grupo se crea con su constructor vacío, que acá llega como referencia ({@code TgTimb::new}) en lugar de
     * {@code Class.newInstance()} (E0-11), y los hijos se cargan con {@link #children}.
     *
     * @param <T>         el grupo.
     * @param node        el elemento del grupo.
     * @param constructor el constructor vacío del grupo.
     * @param reader      la carga de cada hijo.
     * @return el grupo leído.
     * @throws SifenException lo que lanza {@code reader}.
     */
    public static <T> T read(Node node, Supplier<T> constructor, ChildReader<T> reader) throws SifenException {
        T object = constructor.get();
        children(node, object, reader);
        return object;
    }

    /**
     * Carga en un grupo los hijos de su elemento, de a uno y en orden. Era
     * {@code SifenObjectFactory.getFromNode(Node, SifenObjectBase)}:
     * <ul>
     * <li>un nodo que no es un elemento (la indentación, un comentario) no es un campo y se saltea (§3.8, E2-04);</li>
     * <li>una {@link UnconvertibleFieldException} de un grupo hijo sale con el nombre de este elemento antepuesto a
     * su ruta;</li>
     * <li>un número, una fecha o un código fuera de su tabla ({@code IllegalArgumentException} o
     * {@code DateTimeException}) sale como {@link UnconvertibleFieldException} con la ruta
     * {@code <este elemento>.<hijo>} y la conversión como causa ({@code JBS-XML-05} / {@code JBS-RESP-06}).</li>
     * </ul>
     *
     * @param <T>    el grupo.
     * @param node   el elemento del grupo.
     * @param object el grupo que se carga.
     * @param reader la carga de cada hijo.
     * @throws SifenException lo que lanza {@code reader}.
     */
    public static <T> void children(Node node, T object, ChildReader<T> reader) throws SifenException {
        NodeList childNodes = node.getChildNodes();
        for (int i = 0; i < childNodes.getLength(); i++) {
            Node child = childNodes.item(i);
            if (child.getNodeType() != Node.ELEMENT_NODE) {
                continue;
            }
            try {
                reader.read(object, child);
            } catch (UnconvertibleFieldException e) {
                // la ruta de SifenObjectFactory: UnconvertibleFieldException.conPadre, que es de su paquete
                throw new UnconvertibleFieldException(name(node) + "." + e.getPath(), (RuntimeException) e.getCause());
            } catch (IllegalArgumentException | DateTimeException e) {
                throw new UnconvertibleFieldException(name(node) + "." + name(child), e);
            }
        }
    }

    /**
     * Texto de un elemento: el de su primer hijo, si es un nodo de texto. Es {@code ResponseUtil.getTextValue}.
     *
     * @param node el elemento; puede ser {@code null}.
     * @return el texto, o {@code null} si el elemento es {@code null}, no tiene hijos o su primer hijo no es texto
     * (los dos últimos casos dejan un aviso en el registro, como hoy).
     */
    public static String text(Node node) {
        if (node == null)
            return null;

        Node firstChild = node.getFirstChild();
        if (firstChild == null) {
            LOGGER.warn("El nodo " + node.getNodeName() + " no contiene nodos hijos. Retornando");
            return null;
        }

        if (firstChild.getNodeType() != Node.TEXT_NODE) {
            LOGGER.warn("El primer nodo hijo del nodo " + node.getNodeName() + "no es un nodo de texto. Retornando null.");
            return null;
        }

        return firstChild.getTextContent();
    }

    /**
     * Fecha de un elemento, con el patrón {@code yyyy-MM-dd}. Es {@code ResponseUtil.getDateValue}.
     *
     * @param node el elemento.
     * @return la fecha, o {@code null} si {@link #text} da {@code null}.
     * @throws DateTimeParseException si el texto no tiene el patrón.
     */
    public static LocalDate date(Node node) {
        String date = text(node);
        if (date != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            return LocalDate.parse(date, formatter);
        }
        return null;
    }

    /**
     * Fecha y hora de un elemento, con el patrón {@code yyyy-MM-dd'T'HH:mm:ss} y, si no lo tiene,
     * {@code yyyy-MM-dd'T'HH:mm:ssXXX} (el desplazamiento se lee y se descarta). Es
     * {@code ResponseUtil.getDateTimeValue}.
     *
     * @param node el elemento.
     * @return la fecha y hora, o {@code null} si {@link #text} da {@code null}.
     * @throws DateTimeParseException si el texto no tiene ninguno de los dos patrones.
     */
    public static LocalDateTime dateTime(Node node) {
        String date = text(node);
        LocalDateTime parsedDate = null;

        if (date != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
            try {
                parsedDate = LocalDateTime.parse(date, formatter);
            } catch (DateTimeParseException e) {
                formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");
                parsedDate = LocalDateTime.parse(date, formatter);
            }
        }
        return parsedDate;
    }

    private static String name(Node n) {
        return n.getLocalName() != null ? n.getLocalName() : n.getNodeName();
    }
}
