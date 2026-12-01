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

import java.math.BigDecimal;

/**
 * Totales calculados del DE (grupo F001 {@code gTotSub}; plan JBSSIF, §7.2.2): los 24 valores que el armado deja en
 * {@code TgTotSub}. Inmutable. {@code redondeo} y {@code dComi} son datos de entrada y no están acá.
 *
 * <p>Desde el paso (c0) de §7.2.3 es además lo que {@code TgTotSub} guarda en la base interna
 * ({@code SifenObjectBase.internalDerived}): sus 24 getters de totales leen de acá. {@link #zeros()} es el estado de
 * un {@code TgTotSub} recién creado y el que deja su {@code resetValues()}; {@link #toBuilder()} da la copia con un
 * componente cambiado que necesita la lectura del XML, que carga de a un valor.</p>
 *
 * @param dSubExe        F002.
 * @param dSubExo        F003.
 * @param dSub5          F004.
 * @param dSub10         F005.
 * @param dTotOpe        F008.
 * @param dTotDesc       F009.
 * @param dTotDescGlotem F033.
 * @param dTotAntItem    F034.
 * @param dTotAnt        F035.
 * @param dPorcDescTotal F010.
 * @param dDescTotal     F011.
 * @param dAnticipo      F012.
 * @param dRedon         F013, en valor absoluto.
 * @param dTotGralOpe    F014.
 * @param dIVA5          F015.
 * @param dIVA10         F016.
 * @param dLiqTotIVA5    F036.
 * @param dLiqTotIVA10   F037.
 * @param dIVAComi       F026.
 * @param dTotIVA        F017.
 * @param dBaseGrav5     F018.
 * @param dBaseGrav10    F019.
 * @param dTBasGraIVA    F020.
 * @param dTotalGs       F023.
 */
public record DETotals(BigDecimal dSubExe, BigDecimal dSubExo, BigDecimal dSub5, BigDecimal dSub10,
                       BigDecimal dTotOpe, BigDecimal dTotDesc, BigDecimal dTotDescGlotem, BigDecimal dTotAntItem,
                       BigDecimal dTotAnt, BigDecimal dPorcDescTotal, BigDecimal dDescTotal, BigDecimal dAnticipo,
                       BigDecimal dRedon, BigDecimal dTotGralOpe, BigDecimal dIVA5, BigDecimal dIVA10,
                       BigDecimal dLiqTotIVA5, BigDecimal dLiqTotIVA10, BigDecimal dIVAComi, BigDecimal dTotIVA,
                       BigDecimal dBaseGrav5, BigDecimal dBaseGrav10, BigDecimal dTBasGraIVA, BigDecimal dTotalGs) {

    /**
     * Los 24 totales en {@link BigDecimal#ZERO}. Es un método y no una constante: un campo estático de este tipo lo
     * contaría como mutable la comprobación de estáticos de {@code MultiCompanyClientTest} (G7), que no reconoce
     * los {@code record}.
     *
     * @return los totales en cero, una instancia nueva en cada llamada.
     */
    public static DETotals zeros() {
        return new Builder().build();
    }

    /**
     * Copia para cambiar componentes de a uno; {@code DETotals} sigue inmutable.
     *
     * @return un armador con los 24 valores de estos totales.
     */
    public Builder toBuilder() {
        return new Builder(this);
    }

    /**
     * Armador de {@link DETotals}: arranca con los 24 en {@link BigDecimal#ZERO} o con los de unos totales dados, y
     * cada método cambia un componente por su nombre. El orden de los 24 argumentos del registro está solo en
     * {@link #build()}. No es seguro entre hilos; se usa y se descarta.
     */
    public static final class Builder {
        private BigDecimal dSubExe = BigDecimal.ZERO;
        private BigDecimal dSubExo = BigDecimal.ZERO;
        private BigDecimal dSub5 = BigDecimal.ZERO;
        private BigDecimal dSub10 = BigDecimal.ZERO;
        private BigDecimal dTotOpe = BigDecimal.ZERO;
        private BigDecimal dTotDesc = BigDecimal.ZERO;
        private BigDecimal dTotDescGlotem = BigDecimal.ZERO;
        private BigDecimal dTotAntItem = BigDecimal.ZERO;
        private BigDecimal dTotAnt = BigDecimal.ZERO;
        private BigDecimal dPorcDescTotal = BigDecimal.ZERO;
        private BigDecimal dDescTotal = BigDecimal.ZERO;
        private BigDecimal dAnticipo = BigDecimal.ZERO;
        private BigDecimal dRedon = BigDecimal.ZERO;
        private BigDecimal dTotGralOpe = BigDecimal.ZERO;
        private BigDecimal dIVA5 = BigDecimal.ZERO;
        private BigDecimal dIVA10 = BigDecimal.ZERO;
        private BigDecimal dLiqTotIVA5 = BigDecimal.ZERO;
        private BigDecimal dLiqTotIVA10 = BigDecimal.ZERO;
        private BigDecimal dIVAComi = BigDecimal.ZERO;
        private BigDecimal dTotIVA = BigDecimal.ZERO;
        private BigDecimal dBaseGrav5 = BigDecimal.ZERO;
        private BigDecimal dBaseGrav10 = BigDecimal.ZERO;
        private BigDecimal dTBasGraIVA = BigDecimal.ZERO;
        private BigDecimal dTotalGs = BigDecimal.ZERO;

        /** Armador con los 24 en cero. */
        public Builder() {
        }

        private Builder(DETotals t) {
            this.dSubExe = t.dSubExe();
            this.dSubExo = t.dSubExo();
            this.dSub5 = t.dSub5();
            this.dSub10 = t.dSub10();
            this.dTotOpe = t.dTotOpe();
            this.dTotDesc = t.dTotDesc();
            this.dTotDescGlotem = t.dTotDescGlotem();
            this.dTotAntItem = t.dTotAntItem();
            this.dTotAnt = t.dTotAnt();
            this.dPorcDescTotal = t.dPorcDescTotal();
            this.dDescTotal = t.dDescTotal();
            this.dAnticipo = t.dAnticipo();
            this.dRedon = t.dRedon();
            this.dTotGralOpe = t.dTotGralOpe();
            this.dIVA5 = t.dIVA5();
            this.dIVA10 = t.dIVA10();
            this.dLiqTotIVA5 = t.dLiqTotIVA5();
            this.dLiqTotIVA10 = t.dLiqTotIVA10();
            this.dIVAComi = t.dIVAComi();
            this.dTotIVA = t.dTotIVA();
            this.dBaseGrav5 = t.dBaseGrav5();
            this.dBaseGrav10 = t.dBaseGrav10();
            this.dTBasGraIVA = t.dTBasGraIVA();
            this.dTotalGs = t.dTotalGs();
        }

        /**
         * Cambia {@code dSubExe}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dSubExe(BigDecimal v) {
            this.dSubExe = v;
            return this;
        }

        /**
         * Cambia {@code dSubExo}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dSubExo(BigDecimal v) {
            this.dSubExo = v;
            return this;
        }

        /**
         * Cambia {@code dSub5}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dSub5(BigDecimal v) {
            this.dSub5 = v;
            return this;
        }

        /**
         * Cambia {@code dSub10}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dSub10(BigDecimal v) {
            this.dSub10 = v;
            return this;
        }

        /**
         * Cambia {@code dTotOpe}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dTotOpe(BigDecimal v) {
            this.dTotOpe = v;
            return this;
        }

        /**
         * Cambia {@code dTotDesc}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dTotDesc(BigDecimal v) {
            this.dTotDesc = v;
            return this;
        }

        /**
         * Cambia {@code dTotDescGlotem}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dTotDescGlotem(BigDecimal v) {
            this.dTotDescGlotem = v;
            return this;
        }

        /**
         * Cambia {@code dTotAntItem}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dTotAntItem(BigDecimal v) {
            this.dTotAntItem = v;
            return this;
        }

        /**
         * Cambia {@code dTotAnt}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dTotAnt(BigDecimal v) {
            this.dTotAnt = v;
            return this;
        }

        /**
         * Cambia {@code dPorcDescTotal}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dPorcDescTotal(BigDecimal v) {
            this.dPorcDescTotal = v;
            return this;
        }

        /**
         * Cambia {@code dDescTotal}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dDescTotal(BigDecimal v) {
            this.dDescTotal = v;
            return this;
        }

        /**
         * Cambia {@code dAnticipo}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dAnticipo(BigDecimal v) {
            this.dAnticipo = v;
            return this;
        }

        /**
         * Cambia {@code dRedon}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dRedon(BigDecimal v) {
            this.dRedon = v;
            return this;
        }

        /**
         * Cambia {@code dTotGralOpe}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dTotGralOpe(BigDecimal v) {
            this.dTotGralOpe = v;
            return this;
        }

        /**
         * Cambia {@code dIVA5}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dIVA5(BigDecimal v) {
            this.dIVA5 = v;
            return this;
        }

        /**
         * Cambia {@code dIVA10}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dIVA10(BigDecimal v) {
            this.dIVA10 = v;
            return this;
        }

        /**
         * Cambia {@code dLiqTotIVA5}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dLiqTotIVA5(BigDecimal v) {
            this.dLiqTotIVA5 = v;
            return this;
        }

        /**
         * Cambia {@code dLiqTotIVA10}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dLiqTotIVA10(BigDecimal v) {
            this.dLiqTotIVA10 = v;
            return this;
        }

        /**
         * Cambia {@code dIVAComi}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dIVAComi(BigDecimal v) {
            this.dIVAComi = v;
            return this;
        }

        /**
         * Cambia {@code dTotIVA}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dTotIVA(BigDecimal v) {
            this.dTotIVA = v;
            return this;
        }

        /**
         * Cambia {@code dBaseGrav5}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dBaseGrav5(BigDecimal v) {
            this.dBaseGrav5 = v;
            return this;
        }

        /**
         * Cambia {@code dBaseGrav10}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dBaseGrav10(BigDecimal v) {
            this.dBaseGrav10 = v;
            return this;
        }

        /**
         * Cambia {@code dTBasGraIVA}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dTBasGraIVA(BigDecimal v) {
            this.dTBasGraIVA = v;
            return this;
        }

        /**
         * Cambia {@code dTotalGs}.
         *
         * @param v el nuevo valor.
         * @return este armador.
         */
        public Builder dTotalGs(BigDecimal v) {
            this.dTotalGs = v;
            return this;
        }

        /**
         * Arma los totales, en el orden de los componentes del registro.
         *
         * @return los totales con los valores de este armador.
         */
        public DETotals build() {
            return new DETotals(dSubExe, dSubExo, dSub5, dSub10, dTotOpe, dTotDesc, dTotDescGlotem, dTotAntItem,
                    dTotAnt, dPorcDescTotal, dDescTotal, dAnticipo, dRedon, dTotGralOpe, dIVA5, dIVA10, dLiqTotIVA5,
                    dLiqTotIVA10, dIVAComi, dTotIVA, dBaseGrav5, dBaseGrav10, dTBasGraIVA, dTotalGs);
        }
    }
}
