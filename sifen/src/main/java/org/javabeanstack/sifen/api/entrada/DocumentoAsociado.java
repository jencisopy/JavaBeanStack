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
package org.javabeanstack.sifen.api.entrada;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import org.javabeanstack.sifen.Provisional;
import org.javabeanstack.sifen.core.types.TiTIpoDoc;
import org.javabeanstack.sifen.core.types.TiTipDocAso;

/**
 * Un documento asociado ({@code gCamDEAsoc}) en la entrada neutra (plan JBSENT): el documento al que se refiere una
 * nota de crédito o de débito, electrónico (por su CDC) o impreso (por su timbrado y numeración).
 *
 * <p>Inmutable y apta para compartir entre hilos; se crea con {@code electronico(...)} o {@code impreso(...)}, que
 * fijan {@code iTipDocAso} = 1 o 2. La numeración del impreso se completa con ceros a la izquierda (N1): 3 dígitos
 * el establecimiento y el punto, 7 el número. Un código desconocido es un valor no admitido
 * ({@link #getValoresNoAdmitidos()}, D26). Su {@code toString} muestra la forma y, si es electrónico, el CDC.</p>
 */
@Provisional
public final class DocumentoAsociado {
    /** Largo del establecimiento y del punto de expedición en el MT. */
    private static final int LARGO_ESTABLECIMIENTO = 3;
    /** Largo del número del documento en el MT. */
    private static final int LARGO_NUMERO = 7;

    private final TiTipDocAso forma;
    private final String cdc;
    private final String timbrado;
    private final String establecimiento;
    private final String punto;
    private final String numero;
    private final TiTIpoDoc tipoDocumentoImpreso;
    private final LocalDate fecha;
    private final Map<String, String> noAdmitidos;

    private DocumentoAsociado(TiTipDocAso forma, String cdc, String timbrado, String establecimiento, String punto,
            String numero, TiTIpoDoc tipoDocumentoImpreso, LocalDate fecha, Carga carga) {
        this.forma = forma;
        this.cdc = Valores.texto(cdc);
        this.timbrado = Valores.texto(timbrado);
        this.establecimiento = establecimiento;
        this.punto = punto;
        this.numero = numero;
        this.tipoDocumentoImpreso = tipoDocumentoImpreso;
        this.fecha = fecha;
        this.noAdmitidos = carga.mapa();
    }

    /**
     * Crea un documento asociado electrónico ({@code iTipDocAso} = 1).
     *
     * @param cdc el CDC del documento ({@code dCdCDERef}; H004); nulo deja el documento sin CDC.
     * @return el documento asociado.
     */
    public static DocumentoAsociado electronico(String cdc) {
        return new DocumentoAsociado(TiTipDocAso.ELECTRONICO, cdc, null, null, null, null, null, null, new Carga());
    }

    /**
     * Crea un documento asociado impreso ({@code iTipDocAso} = 2), con la numeración como texto.
     *
     * @param timbrado el timbrado ({@code dNTimDI}; H005).
     * @param establecimiento el establecimiento ({@code dEstDocAso}); con solo dígitos, a 3 con ceros.
     * @param punto el punto de expedición ({@code dPExpDocAso}); con solo dígitos, a 3 con ceros.
     * @param numero el número ({@code dNumDocAso}); con solo dígitos, a 7 con ceros.
     * @param tipo el tipo de documento impreso ({@code iTipoDocAso}).
     * @param fecha la fecha de emisión ({@code dFecEmiDI}).
     * @return el documento asociado.
     */
    public static DocumentoAsociado impreso(String timbrado, String establecimiento, String punto, String numero,
            TiTIpoDoc tipo, LocalDate fecha) {
        Carga carga = new Carga();
        return new DocumentoAsociado(TiTipDocAso.IMPRESO, null, timbrado, Valores.ceros(establecimiento, LARGO_ESTABLECIMIENTO),
                Valores.ceros(punto, LARGO_ESTABLECIMIENTO), Valores.ceros(numero, LARGO_NUMERO),
                carga.enumerado("tipoDocumentoImpreso", tipo), fecha, carga);
    }

    /**
     * Crea un documento asociado impreso ({@code iTipDocAso} = 2), con la numeración como texto y el código del tipo
     * de documento (N2). Un código que no existe es un valor no admitido.
     *
     * @param timbrado el timbrado ({@code dNTimDI}).
     * @param establecimiento el establecimiento ({@code dEstDocAso}); con solo dígitos, a 3 con ceros.
     * @param punto el punto de expedición ({@code dPExpDocAso}); con solo dígitos, a 3 con ceros.
     * @param numero el número ({@code dNumDocAso}); con solo dígitos, a 7 con ceros.
     * @param tipo el código del tipo de documento impreso ({@code iTipoDocAso}).
     * @param fecha la fecha de emisión ({@code dFecEmiDI}).
     * @return el documento asociado.
     */
    public static DocumentoAsociado impreso(String timbrado, String establecimiento, String punto, String numero,
            Integer tipo, LocalDate fecha) {
        Carga carga = new Carga();
        TiTIpoDoc t = carga.codigo("tipoDocumentoImpreso", TiTIpoDoc.values(), tipo, TiTIpoDoc::getVal);
        return new DocumentoAsociado(TiTipDocAso.IMPRESO, null, timbrado, Valores.ceros(establecimiento, LARGO_ESTABLECIMIENTO),
                Valores.ceros(punto, LARGO_ESTABLECIMIENTO), Valores.ceros(numero, LARGO_NUMERO), t, fecha, carga);
    }

    /**
     * Crea un documento asociado impreso ({@code iTipDocAso} = 2), con la numeración como número: se completa con
     * ceros a la izquierda (N1).
     *
     * @param timbrado el timbrado ({@code dNTimDI}).
     * @param establecimiento el establecimiento ({@code dEstDocAso}).
     * @param punto el punto de expedición ({@code dPExpDocAso}).
     * @param numero el número ({@code dNumDocAso}).
     * @param tipo el tipo de documento impreso ({@code iTipoDocAso}).
     * @param fecha la fecha de emisión ({@code dFecEmiDI}).
     * @return el documento asociado.
     */
    public static DocumentoAsociado impreso(String timbrado, Integer establecimiento, Integer punto, Integer numero,
            TiTIpoDoc tipo, LocalDate fecha) {
        Carga carga = new Carga();
        return new DocumentoAsociado(TiTipDocAso.IMPRESO, null, timbrado, Valores.ceros(establecimiento, LARGO_ESTABLECIMIENTO),
                Valores.ceros(punto, LARGO_ESTABLECIMIENTO), Valores.ceros(numero, LARGO_NUMERO),
                carga.enumerado("tipoDocumentoImpreso", tipo), fecha, carga);
    }

    /**
     * Crea un documento asociado impreso ({@code iTipDocAso} = 2), con la numeración como número y el código del
     * tipo de documento (N1, N2). Un código que no existe es un valor no admitido.
     *
     * @param timbrado el timbrado ({@code dNTimDI}).
     * @param establecimiento el establecimiento ({@code dEstDocAso}).
     * @param punto el punto de expedición ({@code dPExpDocAso}).
     * @param numero el número ({@code dNumDocAso}).
     * @param tipo el código del tipo de documento impreso ({@code iTipoDocAso}).
     * @param fecha la fecha de emisión ({@code dFecEmiDI}).
     * @return el documento asociado.
     */
    public static DocumentoAsociado impreso(String timbrado, Integer establecimiento, Integer punto, Integer numero,
            Integer tipo, LocalDate fecha) {
        Carga carga = new Carga();
        TiTIpoDoc t = carga.codigo("tipoDocumentoImpreso", TiTIpoDoc.values(), tipo, TiTIpoDoc::getVal);
        return new DocumentoAsociado(TiTipDocAso.IMPRESO, null, timbrado, Valores.ceros(establecimiento, LARGO_ESTABLECIMIENTO),
                Valores.ceros(punto, LARGO_ESTABLECIMIENTO), Valores.ceros(numero, LARGO_NUMERO), t, fecha, carga);
    }

    /**
     * Devuelve si es un documento electrónico ({@code iTipDocAso} = 1).
     *
     * @return {@code true} si es electrónico.
     */
    public boolean isElectronico() {
        return forma == TiTipDocAso.ELECTRONICO;
    }

    /**
     * Devuelve si es un documento impreso ({@code iTipDocAso} = 2).
     *
     * @return {@code true} si es impreso.
     */
    public boolean isImpreso() {
        return forma == TiTipDocAso.IMPRESO;
    }

    /**
     * Devuelve el CDC del documento electrónico ({@code dCdCDERef}).
     *
     * @return el CDC, o {@code null} si no es electrónico o no se cargó.
     */
    public String getCdc() {
        return cdc;
    }

    /**
     * Devuelve el timbrado del documento impreso ({@code dNTimDI}).
     *
     * @return el timbrado, o {@code null} si no se cargó.
     */
    public String getTimbrado() {
        return timbrado;
    }

    /**
     * Devuelve el establecimiento del documento impreso ({@code dEstDocAso}), ya normalizado.
     *
     * @return el establecimiento, o {@code null} si no se cargó.
     */
    public String getEstablecimiento() {
        return establecimiento;
    }

    /**
     * Devuelve el punto de expedición del documento impreso ({@code dPExpDocAso}), ya normalizado.
     *
     * @return el punto, o {@code null} si no se cargó.
     */
    public String getPunto() {
        return punto;
    }

    /**
     * Devuelve el número del documento impreso ({@code dNumDocAso}), ya normalizado.
     *
     * @return el número, o {@code null} si no se cargó.
     */
    public String getNumero() {
        return numero;
    }

    /**
     * Devuelve el tipo del documento impreso ({@code iTipoDocAso}).
     *
     * @return el tipo, o {@code null} si no se cargó o no es admitido.
     */
    public TiTIpoDoc getTipoDocumentoImpreso() {
        return tipoDocumentoImpreso;
    }

    /**
     * Devuelve la fecha de emisión del documento impreso ({@code dFecEmiDI}).
     *
     * @return la fecha, o {@code null} si no se cargó.
     */
    public LocalDate getFecha() {
        return fecha;
    }

    /**
     * Devuelve los valores no admitidos (D26): el nombre del dato ({@code tipoDocumentoImpreso}) y el valor original.
     *
     * @return un mapa inmodificable, en orden de carga; vacío si no hay ninguno.
     */
    public Map<String, String> getValoresNoAdmitidos() {
        return noAdmitidos;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DocumentoAsociado)) {
            return false;
        }
        DocumentoAsociado d = (DocumentoAsociado) o;
        return forma == d.forma && Objects.equals(cdc, d.cdc) && Objects.equals(timbrado, d.timbrado)
                && Objects.equals(establecimiento, d.establecimiento) && Objects.equals(punto, d.punto)
                && Objects.equals(numero, d.numero) && tipoDocumentoImpreso == d.tipoDocumentoImpreso
                && Objects.equals(fecha, d.fecha) && noAdmitidos.equals(d.noAdmitidos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(forma, cdc, timbrado, establecimiento, punto, numero, tipoDocumentoImpreso, fecha, noAdmitidos);
    }

    @Override
    public String toString() {
        return "DocumentoAsociado[" + (isElectronico() ? "electronico, cdc=" + cdc : "impreso")
                + Valores.claves(noAdmitidos) + "]";
    }
}
