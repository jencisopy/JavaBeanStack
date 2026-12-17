package org.javabeanstack.data;

import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.Locale;
import org.javabeanstack.util.Fn;
import org.javabeanstack.util.IRegionalFormat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifica la resolución por convención de getters sobrecargados
 * {@code get<Propiedad>(IRegionalFormat)} en {@link DataInfo} y {@link DataRow}.
 */
class DataInfoRegionalGetterTest {

    static class ChildBean extends DataRow {

        private String codigo = "PROD-01";
        private LocalDate vencimiento = LocalDate.of(2026, 12, 31);
        int zeroArgCalls;

        public String getCodigo() {
            return codigo;
        }

        public String getTooltip() {
            zeroArgCalls++;
            return codigo + " | " + vencimiento;
        }

        public String getTooltip(IRegionalFormat format) {
            return codigo + " | " + (format != null ? format.formatDate(vencimiento) : vencimiento);
        }
    }

    static class ParentBean extends DataRow {

        private final ChildBean detail = new ChildBean();
        private final long bytes = 1536L;
        int zeroArgSummaryCalls;

        public ChildBean getDetail() {
            return detail;
        }

        public String getScriptSummary() {
            zeroArgSummaryCalls++;
            return Fn.formatByteSize(bytes, null, false, 1, 1);
        }

        public String getScriptSummary(IRegionalFormat format) {
            return Fn.formatByteSize(bytes,
                    format != null ? format.getDecimalFormatSymbols() : null,
                    false, 1, 1);
        }
    }

    private static IRegionalFormat formatOf(Locale locale, String datePattern, char dec, char grp) {
        DecimalFormatSymbols sym = DecimalFormatSymbols.getInstance(locale);
        sym.setDecimalSeparator(dec);
        sym.setGroupingSeparator(grp);
        return new IRegionalFormat() {
            @Override
            public Locale getLocale() {
                return locale;
            }

            @Override
            public String getDatePattern() {
                return datePattern;
            }

            @Override
            public String getTimePattern() {
                return "HH:mm:ss";
            }

            @Override
            public String getDateTimePattern() {
                return datePattern + " HH:mm:ss";
            }

            @Override
            public DecimalFormatSymbols getDecimalFormatSymbols() {
                return (DecimalFormatSymbols) sym.clone();
            }

            @Override
            public boolean isGroupingUsed() {
                return true;
            }
        };
    }

    @Test
    void resuelveSobrecargaRegionalEnUnaSolaPasadaSinLlamarGetterSinArgs() {
        ParentBean row = new ParentBean();
        IRegionalFormat us = formatOf(Locale.US, "MM/dd/yyyy", '.', ',');
        IRegionalFormat py = formatOf(Locale.forLanguageTag("es-PY"), "dd/MM/yyyy", ',', '.');

        assertEquals("1.5 KB", row.getValue("scriptSummary", us));
        assertEquals("1,5 KB", row.getValue("scriptSummary", py));
        assertEquals(0, row.zeroArgSummaryCalls);

        // También sin distinguir mayúsculas en el nombre de columna XML
        assertEquals("1.5 KB", DataInfo.getFieldValue(row, "scriptsummary", us));
        assertEquals(0, row.zeroArgSummaryCalls);

        // Sin formato regional cae de forma determinista al getter de 0 argumentos
        assertEquals("1,5 KB", row.getValue("scriptsummary"));
        assertEquals(1, row.zeroArgSummaryCalls);
    }

    @Test
    void propagaFormatoRegionalEnRutasAnidadasYRespetaAtributosNormales() {
        ParentBean row = new ParentBean();
        IRegionalFormat us = formatOf(Locale.US, "MM/dd/yyyy", '.', ',');
        IRegionalFormat iso = formatOf(Locale.ROOT, "yyyy-MM-dd", '.', ',');

        assertEquals("PROD-01", row.getValue("detail.codigo", us));
        assertEquals("PROD-01 | 12/31/2026", row.getValue("detail.tooltip", us));
        assertEquals("PROD-01 | 2026-12-31", row.getValue("detail.tooltip", iso));
        assertEquals(0, row.getDetail().zeroArgCalls);
    }
}
