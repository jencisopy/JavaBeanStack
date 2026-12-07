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
package org.javabeanstack.sifen.api.extended;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.javabeanstack.sifen.core.validation.RuleCatalog;
import org.javabeanstack.sifen.core.validation.RuleGroup;
import org.javabeanstack.sifen.core.validation.ValidationRule;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * No hay rutas sin traducción ni declaración (CA5-06, RF8, RNF4): cada ruta de una regla del catálogo
 * de los grupos del documento (A a H, {@code ValidationRule.getPath()}) tiene traducción en {@code Comprobante.pathOf} o
 * está en la lista cerrada de la tabla de rutas ({@link RutasSinTraduccion}: 78 rutas y 7 prefijos).
 *
 * <p>Cotejo con la tabla de rutas (diseño, «Tabla de rutas de {@code pathOf}»): las 211 rutas con traducción y las 78
 * de la lista son las de la tabla. Bajo los 7 prefijos el catálogo tiene 74 rutas y no las 71 del cotejo: son 363 en
 * total y no 360. La diferencia son las tres rutas de {@code gDtipDE.gCamItem[].gRasMerc} ({@code dNomImp},
 * {@code dDirImp} y {@code dNumFir}) que solo usan las reglas JBS-E-99 a JBS-E-101, que siguen en el catálogo pero
 * están de baja desde la NT 010 ({@code until(NT 010)}; diseño, «Cuenta final»). Por eso esa cuenta no se fija: lo que
 * entra bajo un prefijo excluido no toca la entrada.</p>
 */
public class RutasDelCatalogoTest {

    /** Las rutas distintas de las reglas de los grupos A a H. */
    static Set<String> rutas() {
        Set<String> s = new TreeSet<>();
        for (ValidationRule r : RuleCatalog.all()) {
            if (r.getGroup().ordinal() <= RuleGroup.H.ordinal()) {
                s.add(r.getPath());
            }
        }
        return s;
    }

    private static boolean bajoPrefijo(String ruta) {
        return RutasSinTraduccion.PREFIJOS.stream().anyMatch(ruta::startsWith);
    }

    private static boolean traducida(String ruta) {
        return !ruta.equals(Comprobante.pathOf(ruta));
    }

    /** CA5-06: cada ruta tiene traducción o está en la lista cerrada. */
    @Test
    public void cadaRutaTieneTraduccionODeclaracion() {
        List<String> sinDestino = new ArrayList<>();
        for (String r : rutas()) {
            if (!traducida(r) && !RutasSinTraduccion.LISTA.contains(r) && !bajoPrefijo(r)) {
                sinDestino.add(r);
            }
        }
        Assertions.assertEquals(List.of(), sinDestino, "rutas del catálogo sin traducción en pathOf y fuera de la lista cerrada");
    }

    /**
     * La cuenta de la tabla de rutas: 211 con traducción y 78 en la lista; la lista y los prefijos no tienen filas
     * muertas.
     */
    @Test
    public void laCuentaEsLaDelDisenoYLaListaNoTieneFilasMuertas() {
        Set<String> rutas = rutas();
        long traducidas = rutas.stream().filter(RutasDelCatalogoTest::traducida).count();
        Assertions.assertEquals(211, traducidas);
        Set<String> muertas = new TreeSet<>(RutasSinTraduccion.LISTA);
        muertas.removeAll(rutas);
        Assertions.assertEquals(Set.of(), muertas, "rutas de la lista que ninguna regla usa");
        Assertions.assertEquals(78, new TreeSet<>(RutasSinTraduccion.LISTA).size());
        for (String p : RutasSinTraduccion.PREFIJOS) {
            Assertions.assertTrue(rutas.stream().anyMatch(r -> r.startsWith(p)), "prefijo sin reglas: " + p);
        }
        for (String r : RutasSinTraduccion.LISTA) {
            Assertions.assertFalse(traducida(r), r + " está en la lista y también tiene traducción");
            Assertions.assertFalse(bajoPrefijo(r), r + " está en la lista y también bajo un prefijo");
        }
    }

    /** CA5-06: una ruta de lista con {@code []} al final da el nombre de la lista, sin corchetes. */
    @Test
    public void lasRutasDeListaDanElNombreDeLaLista() {
        List<String> conCorchetes = new ArrayList<>();
        int listas = 0;
        for (String r : rutas()) {
            if (r.endsWith("[]") && traducida(r)) {
                listas++;
                if (Comprobante.pathOf(r).contains("[")) {
                    conCorchetes.add(r + " -> " + Comprobante.pathOf(r));
                }
            }
        }
        Assertions.assertTrue(listas >= 7, "las 7 listas de la tabla tienen su regla");
        Assertions.assertEquals(List.of(), conCorchetes);
        Assertions.assertEquals("items", Comprobante.pathOf("gDtipDE.gCamItem[]"));
    }

    /** Negativo: una ruta inventada no tiene traducción ni declaración (el test la vería). */
    @Test
    public void unaRutaNuevaSinTraduccionSeDetecta() {
        String inventada = "gDtipDE.gCamItem[].dDatoNuevo";
        Assertions.assertFalse(traducida(inventada));
        Assertions.assertFalse(RutasSinTraduccion.LISTA.contains(inventada));
        Assertions.assertFalse(bajoPrefijo(inventada));
    }
}
