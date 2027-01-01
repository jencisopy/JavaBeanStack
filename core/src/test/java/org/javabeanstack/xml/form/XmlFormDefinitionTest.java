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

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import javax.xml.parsers.DocumentBuilderFactory;
import org.javabeanstack.xml.DomW3cParser;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pruebas unitarias de XmlFormDefinition y XmlFormField.
 *
 * @author Jorge Enciso
 */
public class XmlFormDefinitionTest {

    /** Lee una definición de los recursos de prueba. */
    static String resource(String name) throws Exception {
        return new String(XmlFormDefinitionTest.class.getResourceAsStream(name).readAllBytes(),
                StandardCharsets.UTF_8);
    }

    private static String form(String fields) {
        return "<form id=\"f\" version=\"1\" label=\"F\" columns=\"2\">" + fields + "</form>";
    }

    private static void assertInvalid(String xml, String expectedText) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> XmlFormDefinition.parse(xml), xml);
        assertTrue(ex.getMessage().contains(expectedText), ex.getMessage());
    }

    private static void assertInvalidField(String attributes, String expectedText) {
        assertInvalid(form("<field id=\"a\" label=\"A\" " + attributes + "/>"), expectedText);
    }

    @Test
    public void testLeeTodosLosAtributos() throws Exception {
        XmlFormDefinition definition = XmlFormDefinition.parse(resource("all_controls.xml"));

        assertEquals("demo.controls", definition.getId());
        assertEquals("Los cinco controles", definition.getLabel());
        assertEquals(1, definition.getVersion());
        assertEquals(2, definition.getColumns());
        assertEquals(List.of("name", "notes", "amount", "due", "channel"),
                definition.getFields().stream().map(XmlFormField::getId).toList());

        XmlFormField name = definition.getField("name");
        assertEquals("Nombre", name.getLabel());
        assertEquals(XmlFormField.InputType.TEXT, name.getInputType());
        assertEquals(20, name.getMaxlength());
        assertTrue(name.isRequired());
        assertFalse(name.isRetired());
        assertFalse(name.isReadonly());
        assertEquals("width:100%", name.getStyle());
        assertEquals("wide", name.getStyleClass());
        assertEquals("Nombre y apellido", name.getPlaceholder());
        assertEquals("Como figura en el documento", name.getTitle());
        assertEquals(1, name.getColspan());
        assertNull(name.getRows());
        assertNull(name.getValue());

        assertEquals(3, definition.getField("notes").getRows());
        assertEquals(2, definition.getField("notes").getColspan());
        assertEquals("0", definition.getField("amount").getMin());
        assertEquals("1000", definition.getField("amount").getMax());
        assertEquals("0.05", definition.getField("amount").getStep());
        assertEquals("2026-12-31", definition.getField("due").getMax());

        XmlFormField channel = definition.getField("channel");
        assertEquals("mail", channel.getValue());
        assertTrue(channel.isReadonly());
        assertEquals("[mail=Correo, phone=Teléfono]", channel.getOptions().entrySet().toString());
        assertNull(definition.getField("otro"));
    }

    @Test
    public void testColumnasPorOmision() {
        XmlFormDefinition definition = XmlFormDefinition.parse(
                "<form id='f' version='1' label='F'><field id='a' label='A' inputType='text'/></form>");
        assertEquals(1, definition.getColumns());
    }

    /** La misma definición, desde un archivo y desde un bloque dentro de otro XML. */
    @Test
    public void testArchivoYBloqueDanLosMismosCampos() throws Exception {
        for (String name : new String[]{"all_controls.xml", "shipment.xml"}) {
            String xml = resource(name);
            String block = xml.substring(xml.indexOf("<form"));
            Document screen = DomW3cParser.loadXml("<screen><title>Otra cosa</title>" + block + "</screen>");
            Element node = DomW3cParser.getChild(screen.getDocumentElement(), "form");

            XmlFormDefinition fromFile = XmlFormDefinition.parse(xml);
            XmlFormDefinition fromBlock = XmlFormDefinition.parse(node);

            assertEquals(describe(fromFile), describe(fromBlock));
        }
    }

    /** Todo lo que la definición publica, para compararla entera. */
    private static String describe(XmlFormDefinition definition) throws Exception {
        StringBuilder text = new StringBuilder(definition.getId() + definition.getLabel()
                + definition.getVersion() + definition.getColumns());
        for (XmlFormField field : definition.getFields()) {
            for (java.lang.reflect.Method method : XmlFormField.class.getMethods()) {
                if (method.getDeclaringClass() == XmlFormField.class && method.getParameterCount() == 0) {
                    text.append('\n').append(method.getName()).append('=').append(method.invoke(field));
                }
            }
        }
        return text.toString().lines().sorted().toList().toString();
    }

    @Test
    public void testDefinicionDeUnEnvioCompleta() throws Exception {
        XmlFormDefinition definition = XmlFormDefinition.parse(resource("shipment.xml"));
        assertEquals(7, definition.getFields().size());

        XmlFormData data = definition.newData(Map.of("destinationCountry", "Brasil"));

        assertEquals("Envío", data.get("operationType"));
        assertEquals("Brasil", data.get("destinationCountry"));
        assertTrue(data.validate().isEmpty());
        assertEquals("{\"form\":\"demo.shipment\",\"version\":1,\"values\":"
                + "{\"operationType\":\"Envío\",\"destinationCountry\":\"Brasil\"}}", data.toJson());
    }

    @Test
    public void testDefinicionMalHecha() {
        String text = " inputType=\"text\"";
        assertInvalid("", "vacía");
        assertInvalid(null, "vacía");
        //Un XML que no trae el bloque <form>
        assertThrows(IllegalArgumentException.class, () -> XmlFormDefinition.parse((Element) null));
        assertInvalid("<form", "No se puede leer");
        assertInvalid("<?xml version='1.0' encoding='nada\"'?><form/>", "No se puede leer");
        assertInvalid("<screen/>", "<screen>");
        assertInvalid(form(""), "no tiene campos");
        assertInvalid("<form version=\"1\" label=\"F\"/>", "id");
        assertInvalid("<form id=\"f\" label=\"F\"/>", "version");
        assertInvalid("<form id=\"f\" version=\"1.5\" label=\"F\"/>", "version");
        assertInvalid("<form id=\"f\" version=\"1\" label=\"F\" columns=\"0\"/>", "columns");
        assertInvalid("<form id=\"f\" version=\"1\" label=\"F\" color=\"rojo\"/>", "color");
        assertInvalid(form("<input id=\"a\"/>"), "<input>");
        assertInvalid(form("<field id=\"a\" inputType=\"text\"/>"), "label");
        assertInvalid(form("<field id=\"a\" label=\"A\"" + text + "/><field id=\"a\" label=\"B\"" + text + "/>"),
                "repetido");
        assertInvalidField("", "inputType");
        assertInvalidField("inputType=\"color\"", "inputType desconocido: color");
        assertInvalidField("inputType=\"TEXT\"", "inputType desconocido: TEXT");
        assertInvalidField("inputType=\"text\" maxLength=\"5\"", "Atributo desconocido en <field>: maxLength");
        assertInvalidField("inputType=\"text\" maxlength=\"-1\"", "maxlength");
        assertInvalidField("inputType=\"text\" required=\"si\"", "required");
        assertInvalidField("inputType=\"text\" colspan=\"3\"", "colspan es mayor que columns");
        assertInvalidField("inputType=\"text\" min=\"1\"", "Límite");
        assertInvalidField("inputType=\"date\" min=\"1\"", "Límite");
        assertInvalidField("inputType=\"number\" max=\"2026-01-01\"", "Límite");
        assertInvalidField("inputType=\"number\" min=\"5\" max=\"4\"", "min es mayor que max");
        assertInvalidField("inputType=\"date\" step=\"1\"", "step");
        assertInvalidField("inputType=\"number\" step=\"0\"", "step");
        assertInvalidField("inputType=\"number\" value=\"mucho\"", "valor inicial");
        assertInvalidField("inputType=\"select\"", "no tiene opciones");
        assertInvalid(form("<field id=\"a\" label=\"A\" inputType=\"text\"><option value=\"1\" label=\"1\"/></field>"),
                "<option>");
        assertInvalid(form("<field id=\"a\" label=\"A\" inputType=\"select\"><option value=\"1\"/></field>"), "label");
        assertInvalid(form("<field id=\"a\" label=\"A\" inputType=\"select\"><option value=\"1\" label=\"1\"/>"
                + "<option value=\"1\" label=\"2\"/></field>"), "Opción repetida");
        //El mensaje dice de qué campo es
        assertInvalidField("inputType=\"color\"", "campo «a»");
    }

    /** La entidad externa no se lee, y un DOCTYPE solo también se rechaza. */
    @Test
    public void testDoctypeYEntidadExternaSeRechazan(@TempDir Path folder) throws Exception {
        Path witness = folder.resolve("testigo.txt");
        Files.writeString(witness, "TESTIGO");
        String body = "<form id=\"f\" version=\"1\" label=\"&x;\"><field id=\"a\" label=\"A\" inputType=\"text\"/></form>";
        String external = "<!DOCTYPE form [<!ENTITY x SYSTEM \"" + witness.toUri() + "\">]>";

        for (String xml : new String[]{external + body.replace("&x;", "F"), external + body,
            external + body.replace("&x;", "F").replace("</form>", "&x;</form>"),
            "<!DOCTYPE form [<!ENTITY x \"F\">]>" + body, "<!DOCTYPE form>" + body.replace("&x;", "F")}) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> XmlFormDefinition.parse(xml), xml);
            assertFalse(ex.getMessage().contains("TESTIGO"));
            assertTrue(ex.getMessage().contains("DOCTYPE"), ex.getMessage());
        }

        //Un bloque de un documento que leyó otro, con un lector que admite DOCTYPE
        Document other = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(
                new ByteArrayInputStream(("<!DOCTYPE form>" + body.replace("&x;", "F")).getBytes(StandardCharsets.UTF_8)));
        assertThrows(IllegalArgumentException.class, () -> XmlFormDefinition.parse(other.getDocumentElement()));
    }

    @Test
    public void testValoresIniciales() throws Exception {
        XmlFormDefinition definition = XmlFormDefinition.parse(form(
                "<field id=\"a\" label=\"A\" inputType=\"text\" value=\"de la definición\"/>"
                + "<field id=\"b\" label=\"B\" inputType=\"text\"/>"
                + "<field id=\"old\" label=\"Viejo\" inputType=\"text\" value=\"x\" required=\"true\" retired=\"true\"/>"));

        assertEquals("de la definición", definition.newData(null).get("a"));
        assertEquals("de quien llama", definition.newData(Map.of("a", "de quien llama")).get("a"));
        assertNull(definition.newData(java.util.Collections.singletonMap("a", null)).get("a"));
        assertThrows(IllegalArgumentException.class, () -> definition.newData(Map.of("zz", "1")));

        //Un retirado no aparece en un formulario nuevo ni se exige
        XmlFormData data = definition.newData(Map.of("old", "y"));
        assertNull(data.get("old"));
        assertEquals(List.of("a", "b"), data.getFields().stream().map(XmlFormField::getId).toList());
        assertTrue(data.validate().isEmpty());
    }
}
