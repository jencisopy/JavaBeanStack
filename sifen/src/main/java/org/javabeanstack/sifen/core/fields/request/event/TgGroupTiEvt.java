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
package org.javabeanstack.sifen.core.fields.request.event;

import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.javabeanstack.sifen.internal.xml.event.TgGroupTiEvtXml;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo GEE001 {@code gGroupTiEvt}: grupo del tipo de evento.
 *
 * <p>Delta del fork 2.0.0-SNAPSHOT (plan JBSSIF, §1.4.4; ficha 3 del informe de línea base):
 * evento de nominación {@code rGEveNom} (NT 014): campo {@code rGeVeNom} con getter y setter,
 * rama final de {@code setupSOAPElements} y {@code case "rGEveNom"} segundo en la lectura. El
 * orden de declaración de campo y accesores sigue el de {@code javap -p} del fork (después de
 * {@code rGeVeCan}).</p>
 */
public class TgGroupTiEvt extends SifenObjectBase {
    private TrGeVeCan rGeVeCan;
    private TrGeVeNom rGeVeNom;
    private TrGeVeInu rGeVeInu;
    private TrGeVeNotRec rGeVeNotRec;
    private TrGeVeConf rGeVeConf;
    private TrGeVeDisconf rGeVeDisconf;
    private TrGeVeDescon rGeVeDescon;
    private TrGeVeTr rGeVeTr;

    // Automáticos: no tienen setter; los carga la lectura y se guardan en la base (plan JBSSIF, §7.2.4, I7-74,
    // paso (r0)). Los getters leen de ahí.

    public void setupSOAPElements(SOAPElement rEve) throws SOAPException {
        TgGroupTiEvtXml.write(this, rEve, new XmlOut());
    }

    public TrGeVeCan getrGeVeCan() {
        return rGeVeCan;
    }

    public void setrGeVeCan(TrGeVeCan rGeVeCan) {
        this.rGeVeCan = rGeVeCan;
    }

    public TrGeVeNom getrGeVeNom() {
        return rGeVeNom;
    }

    public void setrGeVeNom(TrGeVeNom rGeVeNom) {
        this.rGeVeNom = rGeVeNom;
    }

    public TrGeVeInu getrGeVeInu() {
        return rGeVeInu;
    }

    public void setrGeVeInu(TrGeVeInu rGeVeInu) {
        this.rGeVeInu = rGeVeInu;
    }

    public TrGeVeNotRec getrGeVeNotRec() {
        return rGeVeNotRec;
    }

    public void setrGeVeNotRec(TrGeVeNotRec rGeVeNotRec) {
        this.rGeVeNotRec = rGeVeNotRec;
    }

    public TrGeVeConf getrGeVeConf() {
        return rGeVeConf;
    }

    public void setrGeVeConf(TrGeVeConf rGeVeConf) {
        this.rGeVeConf = rGeVeConf;
    }

    public TrGeVeDisconf getrGeVeDisconf() {
        return rGeVeDisconf;
    }

    public void setrGeVeDisconf(TrGeVeDisconf rGeVeDisconf) {
        this.rGeVeDisconf = rGeVeDisconf;
    }

    public TrGeVeDescon getrGeVeDescon() {
        return rGeVeDescon;
    }

    public void setrGeVeDescon(TrGeVeDescon rGeVeDescon) {
        this.rGeVeDescon = rGeVeDescon;
    }

    public TrGeVeTr getrGeVeTr() {
        return rGeVeTr;
    }

    public void setrGeVeTr(TrGeVeTr rGeVeTr) {
        this.rGeVeTr = rGeVeTr;
    }

    public TrGeVeRetAce getrGeVeRetAce() {
        return internalRead("rGeVeRetAce", TrGeVeRetAce.class);
    }

    public TrGeVeRetAnu getrGeVeRetAnu() {
        return internalRead("rGeVeRetAnu", TrGeVeRetAnu.class);
    }

    public TrGeVeCCFF getrGeVeCCFF() {
        return internalRead("rGeVeCCFF", TrGeVeCCFF.class);
    }

    public TrGeDevCCFFCue getrGeDevCCFFCue() {
        return internalRead("rGeDevCCFFCue", TrGeDevCCFFCue.class);
    }

    public TrGeDevCCFFDev getrGeDevCCFFDev() {
        return internalRead("rGeDevCCFFDev", TrGeDevCCFFDev.class);
    }

    public TrGeVeAnt getrGeVeAnt() {
        return internalRead("rGeVeAnt", TrGeVeAnt.class);
    }

    public TrGeVeRem getrGeVeRem() {
        return internalRead("rGeVeRem", TrGeVeRem.class);
    }
}