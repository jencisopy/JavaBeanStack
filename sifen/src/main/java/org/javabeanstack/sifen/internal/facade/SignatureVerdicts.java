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
package org.javabeanstack.sifen.internal.facade;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import org.javabeanstack.sifen.core.beans.ValidezFirmaDigital;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.cert.CertificateSubjects;
import org.javabeanstack.sifen.internal.signature.SignatureResult;
import org.javabeanstack.sifen.internal.signature.SignatureVerifier;

/**
 * Armado del veredicto público de la verificación de firma (plan JBSSIF, §7.2.5; I7-24, I7-100): el
 * {@link ValidezFirmaDigital} de siempre, desde el {@link SignatureResult} de {@link SignatureVerifier}. Es el mismo
 * código para las dos fachadas, {@code Sifen} y {@code SifenClient}, y para {@code SignatureHelper} mientras exista.
 *
 * <p>Tiene las entradas de hoy: el texto o la ruta, con su {@code type}, y el archivo. Lanzan los mismos
 * {@link SifenException} que el verificador; convertir una falla en veredicto con
 * {@link ValidezFirmaDigital#ofError(SifenException)} sigue siendo de quien llama.</p>
 *
 * <p>El veredicto se arma con las fábricas que la clase ya tiene, sin métodos nuevos:</p>
 * <ul>
 *   <li>con código ({@code JBS-FIRMA-05}), {@link ValidezFirmaDigital#ofCode};</li>
 *   <li>sin código, {@link ValidezFirmaDigital#create(boolean, String, List)}. Con el motivo nulo es lo mismo que
 *       {@code create(true, sujetos)}, y con la lista vacía lo mismo que {@code create(false, motivo)}: el mismo
 *       constructor, con una lista nueva.</li>
 * </ul>
 * <p>Cada sujeto se arma con {@link ValidezFirmaDigital.SujetoCertificado#create(String, String)} desde el valor como
 * vino del certificado, en el mismo orden. La lista es un {@code ArrayList} nuevo en cada veredicto, como hoy: quien lo
 * recibe puede agregar o quitar sujetos, y dos veredictos no comparten la lista.</p>
 *
 * <p>Sin estado: solo métodos estáticos.</p>
 */
public final class SignatureVerdicts {

    private SignatureVerdicts() {
    }

    /**
     * Verifica la firma de un XML (texto o ruta de archivo).
     *
     * @param xml  el XML ({@code type} = {@code "XML"}) o la ruta del archivo.
     * @param type {@code "XML"}; cualquier otro valor ({@code "PATH"}) toma {@code xml} como ruta.
     * @return el veredicto.
     * @throws SifenException los de {@link SignatureVerifier#verify(String, String)}.
     */
    public static ValidezFirmaDigital verify(String xml, String type) throws SifenException {
        return of(SignatureVerifier.verify(xml, type));
    }

    /**
     * Verifica la firma del XML de un archivo.
     *
     * @param xml archivo.
     * @return el veredicto.
     * @throws SifenException los de {@link SignatureVerifier#verify(File)}.
     */
    public static ValidezFirmaDigital verify(File xml) throws SifenException {
        return of(SignatureVerifier.verify(xml));
    }

    /**
     * Arma el veredicto público desde el resultado del verificador.
     *
     * @param result el resultado.
     * @return un veredicto nuevo, con su propia lista de sujetos.
     */
    public static ValidezFirmaDigital of(SignatureResult result) {
        List<ValidezFirmaDigital.SujetoCertificado> sujetos = new ArrayList<>();
        for (CertificateSubjects.CertificateSubject s : result.subjects()) {
            sujetos.add(ValidezFirmaDigital.SujetoCertificado.create(s.documentNumber(), s.name()));
        }
        if (result.code() != null) {
            return ValidezFirmaDigital.ofCode(result.code(), sujetos);
        }
        return ValidezFirmaDigital.create(result.valid(), result.reason(), sujetos);
    }
}
