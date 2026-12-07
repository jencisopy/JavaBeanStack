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
package org.javabeanstack.sifen.test.extended;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.javabeanstack.sifen.test.golden.CasosDeEntradaNeutra;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * No hay setters sin destino (CA5-05, RNF4, O5): cada setter público de los 29 grupos y de la raíz
 * lo alimenta el conversor o está en la lista de «Estructura», «Calculado» o «Excluido» de la tabla campo por campo del
 * diseño ({@link TablaCampoPorCampo}).
 *
 * <p>«Alimentado» se mide en tiempo de ejecución: los 35 casos de verificación y las {@link EntradasMaximas}, que
 * cargan todos los métodos de la entrada con valores distintos de los de una instancia nueva, pasan por
 * {@code toDocument}, y se recorre el grafo. Un setter agregado a {@code Tg*} queda sin destino y el test da rojo (la
 * regla se prueba con una clase de test en {@link #unSetterAgregadoSinDestinoDaRojo()}).</p>
 */
public class CoberturaSettersTest {
    private static ISifenClient cliente;
    private static Set<String> alimentados;

    @BeforeAll
    public static void configurar() throws Exception {
        cliente = SifenClient.create(FixturesSifen.configuracion());
        List<DocumentoElectronico> documentos = new ArrayList<>();
        for (CasosDeEntradaNeutra.Caso c : CasosDeEntradaNeutra.todos()) {
            documentos.add(cliente.toDocument(c.comprobante().get().build()));
        }
        for (Comprobante e : EntradasMaximas.todas()) {
            documentos.add(cliente.toDocument(e));
        }
        alimentados = TablaCampoPorCampo.alimentados(TablaCampoPorCampo.CLASES, documentos);
    }

    @AfterAll
    public static void cerrar() {
        if (cliente != null) {
            cliente.close();
        }
    }

    /** CA5-05: cada setter tiene destino. */
    @Test
    public void noHaySettersSinDestino() {
        Map<String, Method> setters = TablaCampoPorCampo.setters(TablaCampoPorCampo.CLASES);
        List<String> sinDestino = TablaCampoPorCampo.sinDestino(setters.keySet(), TablaCampoPorCampo.noEntrada(), alimentados);
        Assertions.assertEquals(List.of(), sinDestino, "Setters de Tg* que el conversor no alimenta y que no están en la tabla "
                + "campo por campo como «Estructura», «Calculado» o «Excluido»");
    }

    /**
     * La tabla cuadra con el código (diseño, «Tabla campo por campo»): 249 setters = 216 de entrada + 14 + 5 + 14, y
     * ninguna fila sobra.
     */
    @Test
    public void laCuentaEsLaDelDiseno() {
        Set<String> setters = TablaCampoPorCampo.setters(TablaCampoPorCampo.CLASES).keySet();
        Assertions.assertEquals(30, TablaCampoPorCampo.CLASES.size(), "29 grupos y la raíz");
        Assertions.assertEquals(249, setters.size());
        Assertions.assertEquals(14, TablaCampoPorCampo.ESTRUCTURA.size());
        Assertions.assertEquals(5, TablaCampoPorCampo.CALCULADO.size());
        Assertions.assertEquals(14, TablaCampoPorCampo.EXCLUIDO.size());
        Assertions.assertEquals(33, TablaCampoPorCampo.noEntrada().size(), "las tres listas no se solapan");
        Set<String> inexistentes = new TreeSet<>(TablaCampoPorCampo.noEntrada());
        inexistentes.removeAll(setters);
        Assertions.assertEquals(Set.of(), inexistentes, "filas de la tabla que no son setters del código");
        Set<String> entrada = new LinkedHashSet<>(setters);
        entrada.removeAll(TablaCampoPorCampo.noEntrada());
        Assertions.assertEquals(216, entrada.size());
    }

    /** Cada setter de «Entrada» y de «Estructura» lo alimenta el conversor en alguno de los documentos. */
    @Test
    public void entradaYEstructuraEstanAlimentados() {
        Set<String> faltan = new TreeSet<>(TablaCampoPorCampo.setters(TablaCampoPorCampo.CLASES).keySet());
        faltan.removeAll(TablaCampoPorCampo.CALCULADO);
        faltan.removeAll(TablaCampoPorCampo.EXCLUIDO);
        faltan.removeAll(alimentados);
        Assertions.assertEquals(Set.of(), faltan, "setters de entrada o de estructura que ninguna conversión alimenta");
    }

    /** D9: el conversor no calcula ni completa lo excluido; «Calculado» y «Excluido» no salen nunca de toDocument. */
    @Test
    public void calculadoYExcluidoNoLosAlimentaElConversor() {
        Set<String> calculadoYExcluido = new LinkedHashSet<>(TablaCampoPorCampo.CALCULADO);
        calculadoYExcluido.addAll(TablaCampoPorCampo.EXCLUIDO);
        Set<String> indebidos = new TreeSet<>(alimentados);
        indebidos.retainAll(calculadoYExcluido);
        Assertions.assertEquals(Set.of(), indebidos);
    }

    /** Clase de prueba con un setter agregado a propósito (el negativo de CA5-05). */
    public static final class GrupoConSetterAgregado {
        private String dDato;
        private String dAgregado;

        public String getdDato() {
            return dDato;
        }

        public void setdDato(String dDato) {
            this.dDato = dDato;
        }

        public String getdAgregado() {
            return dAgregado;
        }

        public void setdAgregado(String dAgregado) {
            this.dAgregado = dAgregado;
        }
    }

    /**
     * Negativo de CA5-05: a un grupo con un setter agregado que nadie alimenta ni declara, la regla lo informa; y una fila
     * quitada de la lista de excluidos también.
     */
    @Test
    public void unSetterAgregadoSinDestinoDaRojo() {
        GrupoConSetterAgregado g = new GrupoConSetterAgregado();
        g.setdDato("alimentado");
        List<Class<?>> clases = List.of(GrupoConSetterAgregado.class);
        Set<String> conGrupo = TablaCampoPorCampo.alimentados(clases, List.of(g));
        Assertions.assertEquals(Set.of("GrupoConSetterAgregado.setdDato(String)"), conGrupo);
        Assertions.assertEquals(List.of("GrupoConSetterAgregado.setdAgregado(String)"),
                TablaCampoPorCampo.sinDestino(TablaCampoPorCampo.setters(clases).keySet(), Set.of(), conGrupo));
        // una fila menos en «Excluido»: el setter queda sin destino
        Set<String> declarados = new LinkedHashSet<>(TablaCampoPorCampo.noEntrada());
        declarados.remove("TgCamItem.setdDncpG(String)");
        Assertions.assertEquals(List.of("TgCamItem.setdDncpG(String)"),
                TablaCampoPorCampo.sinDestino(TablaCampoPorCampo.setters(TablaCampoPorCampo.CLASES).keySet(), declarados, alimentados));
    }
}
