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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.javabeanstack.xml.DomW3cParser;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;

/**
 * Definición de un formulario, leída de un XML: un {@code <form>} con sus
 * {@code <field>} y, en las listas, sus {@code <option>}. Los atributos se
 * llaman como en HTML.
 *
 * <pre>{@code
 * <form id="demo.contact" version="1" label="Contacto" columns="2">
 *   <field id="name" label="Nombre" inputType="text" maxlength="60" required="true"/>
 *   <field id="channel" label="Medio" inputType="select" value="mail">
 *     <option value="mail" label="Correo"/>
 *     <option value="phone" label="Teléfono"/>
 *   </field>
 * </form>
 * }</pre>
 *
 * <p>No cambia después de leída, así que se puede compartir entre usuarios.
 * Los valores cargados están en {@link XmlFormData}, que los guarda por el
 * {@code id} del campo. Por eso un {@code id} no se borra ni se vuelve a usar
 * para otro dato: el campo que deja de usarse queda en la definición con
 * {@code retired="true"}, y {@code version} se aumenta.</p>
 *
 * @author Jorge Enciso
 */
public final class XmlFormDefinition implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Set<String> ATTRIBUTES = Set.of("id", "version", "label", "columns");

    private final String id;
    private final String label;
    private final int version;
    private final int columns;
    private final LinkedHashMap<String, XmlFormField> fields = new LinkedHashMap<>();

    private XmlFormDefinition(Element form) {
        if (!"form".equals(form.getTagName())) {
            throw new IllegalArgumentException("Se esperaba <form> y vino <" + form.getTagName() + ">");
        }
        checkAttributes(form, ATTRIBUTES);
        id = DomW3cParser.getRequiredAttribute(form, "id");
        label = DomW3cParser.getRequiredAttribute(form, "label");
        DomW3cParser.getRequiredAttribute(form, "version");
        version = getPositiveInteger(form, "version");
        Integer columnCount = getPositiveInteger(form, "columns");
        columns = columnCount == null ? 1 : columnCount;
        for (Element node : DomW3cParser.getChildren(form)) {
            addField(node);
        }
        if (fields.isEmpty()) {
            throw new IllegalArgumentException("El formulario " + id + " no tiene campos");
        }
    }

    private void addField(Element node) {
        if (!"field".equals(node.getTagName())) {
            throw new IllegalArgumentException("Elemento no admitido en el formulario " + id
                    + ": <" + node.getTagName() + ">");
        }
        try {
            XmlFormField field = new XmlFormField(node);
            if (field.getColspan() > columns) {
                throw new IllegalArgumentException("colspan es mayor que columns: " + field.getColspan());
            }
            if (fields.put(field.getId(), field) != null) {
                throw new IllegalArgumentException("El id está repetido");
            }
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Formulario " + id + ", campo «" + node.getAttribute("id")
                    + "»: " + ex.getMessage(), ex);
        }
    }

    /**
     * Lee la definición de un texto XML. Un {@code DOCTYPE} se rechaza sin
     * resolver sus entidades (ver {@link DomW3cParser}).
     *
     * @param xml texto con el {@code <form>} como raíz.
     * @return la definición.
     * @throws IllegalArgumentException si el XML no se puede leer o la
     * definición está mal; el mensaje dice en qué campo.
     */
    public static XmlFormDefinition parse(String xml) {
        Document document;
        try {
            document = DomW3cParser.loadXml(xml);
        } catch (Exception ex) {
            throw new IllegalArgumentException("No se puede leer la definición del formulario: "
                    + ex.getMessage(), ex);
        }
        if (document == null) {
            throw new IllegalArgumentException("La definición del formulario está vacía");
        }
        return parse(document.getDocumentElement());
    }

    /**
     * Lee la definición de un bloque {@code <form>} que está dentro de otro
     * XML ya leído.
     *
     * @param form elemento {@code <form>}. No se lo guarda.
     * @return la definición.
     * @throws IllegalArgumentException si el bloque falta (null), la definición
     * está mal o su documento declara un {@code DOCTYPE}.
     */
    public static XmlFormDefinition parse(Element form) {
        if (form == null) {
            throw new IllegalArgumentException("Falta el bloque <form> con la definición del formulario");
        }
        //El documento puede venir de un lector que admite DOCTYPE
        if (form.getOwnerDocument().getDoctype() != null) {
            throw new IllegalArgumentException("La definición del formulario no admite DOCTYPE");
        }
        return new XmlFormDefinition(form);
    }

    /**
     * Crea los datos de un formulario nuevo, con los valores iniciales.
     *
     * @param initialValues valores iniciales por {@code id}, que pisan el
     * {@code value} de la definición (también con null, que deja el campo
     * vacío). Puede ser null. Los de un campo retirado se ignoran.
     * @return los datos.
     * @throws IllegalArgumentException si un {@code id} no está en la
     * definición.
     */
    public XmlFormData newData(Map<String, String> initialValues) {
        XmlFormData data = new XmlFormData(this, getActiveFields());
        data.setInitialValues(initialValues);
        return data;
    }

    /**
     * @return nombre interno del formulario; se guarda con los valores.
     */
    public String getId() {
        return id;
    }

    /**
     * @return rótulo.
     */
    public String getLabel() {
        return label;
    }

    /**
     * @return versión de la definición; se guarda con los valores.
     */
    public int getVersion() {
        return version;
    }

    /**
     * @return cantidad de columnas en que se reparten los campos; 1 si no se
     * indicó.
     */
    public int getColumns() {
        return columns;
    }

    /**
     * @return todos los campos, también los retirados, en el orden de la
     * definición. Los que se cargan son los de {@link XmlFormData#getFields()}.
     */
    public List<XmlFormField> getFields() {
        return List.copyOf(fields.values());
    }

    /**
     * Busca un campo.
     *
     * @param fieldId {@code id} del campo.
     * @return el campo, aunque esté retirado; null si no está.
     */
    public XmlFormField getField(String fieldId) {
        return fields.get(fieldId);
    }

    /**
     * @return los campos que no están retirados.
     */
    List<XmlFormField> getActiveFields() {
        return fields.values().stream().filter(field -> !field.isRetired()).toList();
    }

    /**
     * Rechaza un atributo que no se conoce, para que un nombre mal escrito no
     * pase desapercibido.
     *
     * @param node elemento.
     * @param allowed nombres admitidos.
     * @throws IllegalArgumentException si tiene otro atributo.
     */
    static void checkAttributes(Element node, Set<String> allowed) {
        NamedNodeMap attributes = node.getAttributes();
        for (int i = 0; i < attributes.getLength(); i++) {
            String name = attributes.item(i).getNodeName();
            if (!allowed.contains(name)) {
                throw new IllegalArgumentException("Atributo desconocido en <" + node.getTagName() + ">: " + name);
            }
        }
    }

    /**
     * Devuelve un atributo entero mayor que cero.
     *
     * @param node elemento.
     * @param name nombre del atributo.
     * @return su valor; null si no está.
     * @throws IllegalArgumentException si no es un entero mayor que cero.
     */
    static Integer getPositiveInteger(Element node, String name) {
        String text = node.getAttribute(name).trim();
        if (text.isEmpty()) {
            return null;
        }
        if (!text.matches("0*[1-9][0-9]{0,8}")) {
            throw new IllegalArgumentException("El atributo " + name + " de <" + node.getTagName()
                    + "> tiene que ser un entero mayor que cero: " + text);
        }
        return Integer.valueOf(text);
    }
}
