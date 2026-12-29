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
package org.javabeanstack.resources;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.javabeanstack.data.IGenericDAO;
import org.javabeanstack.model.IAppResource;
import org.javabeanstack.security.ISecManager;
import org.javabeanstack.xml.IXmlDom;
import org.javabeanstack.xml.IXmlManager;
import org.javabeanstack.xml.XmlResourceSearcher;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias de {@link AppResource#getResourceAsXmlDom}: el documento de
 * un recurso guardado en la base no se comparte entre sesiones ni entre hilos.
 *
 * <p>Los XML no llevan llaves a propósito: con llaves la caché guardaba el texto
 * y el documento no llegaba a compartirse.</p>
 *
 * @author Jorge Enciso
 */
public class AppResourceXmlDomTest {

    private static final String SCREEN = "file://pantalla.xml";
    private static final String SESSION = "sesion";

    /** Tabla appresource simulada: nombre → texto xml. */
    private final Map<String, String> rows = new HashMap<>();
    private AppResource appResource;

    @BeforeEach
    public void setUp() throws Exception {
        StringBuilder screen = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<XML>\n");
        for (int i = 0; i < 20; i++) {
            screen.append("<G").append(i).append(" clase=\"GRILLA\" src=\"file://clases.xml\"><propio/></G")
                    .append(i).append(">\n");
        }
        rows.put("pantalla.xml", screen.append("</XML>").toString());
        rows.put("clases.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<XML>\n"
                + "<GRILLA alto=\"10\" ancho=\"20\"><COLUMNAS><c1 h=\"Uno\"/><c2 h=\"Dos\"/></COLUMNAS></GRILLA>\n</XML>");

        IGenericDAO dao = stub(IGenericDAO.class, (proxy, method, args) -> {
            assertEquals("findByQuery", method.getName());
            return row(rows.get((String) ((Map<?, ?>) args[2]).get("value")));
        });
        // El buscador del administrador es único, como en el singleton XmlManager
        XmlResourceSearcher<Document> shared = new XmlResourceSearcher<>();
        shared.setDao(dao);

        appResource = new AppResource();
        inject("dao", dao);
        inject("secManager", stub(ISecManager.class,
                (proxy, method, args) -> "isSessionIdValid".equals(method.getName()) ? true : null));
        inject("xmlManager", stub(IXmlManager.class,
                (proxy, method, args) -> "getXmlSearcher".equals(method.getName()) ? shared : null));
    }

    private static <T> T stub(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    private static IAppResource row(String source) {
        if (source == null) {
            return null;
        }
        return stub(IAppResource.class, (proxy, method, args) -> switch (method.getName()) {
            case "isValid" -> false;
            case "getSource" -> source;
            default -> null;
        });
    }

    private void inject(String name, Object value) throws Exception {
        Field field = AppResource.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(appResource, value);
    }

    private IXmlDom<Document, Element> open() {
        return appResource.getResourceAsXmlDom(SESSION, SCREEN, "XML", null);
    }

    /**
     * Cada apertura entrega su propio documento: lo que una sesión modifica no
     * aparece en la siguiente.
     */
    @Test
    public void testDocumentoPropioPorLlamada() {
        System.out.println("appResource documentoPropioPorLlamada");
        open();
        IXmlDom<Document, Element> first = open();
        first.getDom().getDocumentElement().setAttribute("modificado", "1");
        IXmlDom<Document, Element> second = open();

        assertNotSame(first.getDom(), second.getDom());
        assertFalse(second.getDom().getDocumentElement().hasAttribute("modificado"));
        // La herencia de clases.xml se resuelve también desde la base
        assertEquals("10", second.getPropertyValue("alto", "G0"));
        assertEquals("Dos", second.getPropertyValue("h", "G19/COLUMNAS/c2"));
    }

    /**
     * Un cambio en la fila del recurso se ve en la siguiente apertura.
     */
    @Test
    public void testCambioDeLaFila() {
        System.out.println("appResource cambioDeLaFila");
        assertEquals("10", open().getPropertyValue("alto", "G0"));
        rows.computeIfPresent("clases.xml", (name, text) -> text.replace("alto=\"10\"", "alto=\"99\""));
        assertEquals("99", open().getPropertyValue("alto", "G0"));
    }

    /**
     * Un recurso que no está en la base devuelve nulo.
     */
    @Test
    public void testRecursoInexistente() {
        System.out.println("appResource recursoInexistente");
        assertNull(appResource.getResourceAsXmlDom(SESSION, "file://noexiste.xml", "XML", null));
    }

    /**
     * Varias sesiones abren y recorren a la vez el mismo recurso: todas reciben
     * el documento completo.
     */
    @Test
    public void testAperturasSimultaneas() throws Exception {
        System.out.println("appResource aperturasSimultaneas");
        int threads = 16;
        int rounds = 40;
        String expected = open().getXml();
        List<String> failures = new ArrayList<>();
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        try {
            for (int round = 0; round < rounds; round++) {
                CyclicBarrier barrier = new CyclicBarrier(threads);
                List<Future<String>> results = new ArrayList<>();
                for (int i = 0; i < threads; i++) {
                    results.add(executor.submit(() -> {
                        barrier.await(30, TimeUnit.SECONDS);
                        IXmlDom<Document, Element> xml = open();
                        if (xml == null) {
                            return "documento nulo";
                        }
                        return expected.equals(xml.getXml()) ? "" : "contenido distinto";
                    }));
                }
                for (Future<String> result : results) {
                    String failure = result.get(60, TimeUnit.SECONDS);
                    if (!failure.isEmpty()) {
                        failures.add(failure);
                    }
                }
            }
        } finally {
            executor.shutdownNow();
        }
        assertEquals(0, failures.size(), () -> "fallas en " + threads * rounds + " aperturas: " + failures.size());
    }
}
