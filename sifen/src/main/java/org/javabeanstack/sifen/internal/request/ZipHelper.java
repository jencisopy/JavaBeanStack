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
package org.javabeanstack.sifen.internal.request;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Compresión del lote de la recepción de lote ({@link ReqRecLoteDe}).
 */
public final class ZipHelper {

    private ZipHelper() {
    }

    /**
     * Comprime el {@code rLoteDE} en un ZIP con una sola entrada {@code DE_ddMMyyyy.xml} (UTF-8), como pide
     * la recepción de lote del MT.
     *
     * <p>Se arma <b>en memoria</b>: el lote, con los datos de los clientes, no pasa por un archivo temporal.</p>
     *
     * @param str el XML del lote.
     * @return los bytes del ZIP.
     * @throws IOException si falla la compresión.
     */
    public static byte[] compressXmlToZip(String str) throws IOException {
        String fileName = "DE_" + new SimpleDateFormat("ddMMyyyy").format(new Date());
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream out = new ZipOutputStream(bytes)) {
            out.putNextEntry(new ZipEntry(fileName + ".xml"));
            out.write(str.getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
        }
        return bytes.toByteArray();
    }
}
