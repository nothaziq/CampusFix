package com.campusfix.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.campusfix.dto.AnalyticsReport;
import com.campusfix.entity.Category;
import com.campusfix.entity.TicketStatus;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class AnalyticsCsvExporterTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private static AnalyticsReport report() {
        Map<TicketStatus, Long> statuses = new EnumMap<>(TicketStatus.class);
        statuses.put(TicketStatus.REPORTED, 2L);
        Map<Category, Long> categories = new EnumMap<>(Category.class);
        categories.put(Category.PLUMBING, 2L);
        Map<String, Double> hours = new TreeMap<>(Map.of("Furniture, Cleaning", 3.5));
        return new AnalyticsReport(2, statuses, categories, hours);
    }

    @Test
    public void toCsv_report_writesHeaderAndOneLinePerFigure() {
        AnalyticsCsvExporter exporter = new AnalyticsCsvExporter(folder.getRoot().getPath());

        List<String> lines = exporter.toCsv(report()).lines().toList();

        assertEquals("section,key,value", lines.get(0));
        assertEquals("total,tickets,2", lines.get(1));
        assertEquals("status,REPORTED,2", lines.get(2));
        assertEquals("category,PLUMBING,2", lines.get(3));
        assertEquals("avg_resolution_hours,\"Furniture, Cleaning\",3.5", lines.get(4));
    }

    @Test
    public void save_csv_writesFileInExportsFolder() throws Exception {
        AnalyticsCsvExporter exporter = new AnalyticsCsvExporter(folder.getRoot().getPath());
        String csv = exporter.toCsv(report());

        Path file = exporter.save(csv, LocalDateTime.of(2026, 12, 12, 9, 30, 0));

        assertEquals("analytics-20261212-093000.csv", file.getFileName().toString());
        assertTrue(file.startsWith(folder.getRoot().toPath().resolve("exports")));
        assertEquals(csv, Files.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    public void escape_valueWithQuote_doublesTheQuote() {
        assertEquals("\"Block \"\"A\"\"\"", AnalyticsCsvExporter.escape("Block \"A\""));
    }

    @Test
    public void escape_plainValue_isLeftUnchanged() {
        assertEquals("Plumbing", AnalyticsCsvExporter.escape("Plumbing"));
    }

    @Test
    public void escape_valueWithLineBreak_isQuoted() {
        assertEquals("\"Block\nA\"", AnalyticsCsvExporter.escape("Block\nA"));
    }

    @Test
    public void toCsv_emptyReport_writesHeaderAndTotalOnly() {
        AnalyticsCsvExporter exporter = new AnalyticsCsvExporter(folder.getRoot().getPath());
        AnalyticsReport empty = new AnalyticsReport(0, Map.of(), Map.of(), Map.of());

        assertEquals("section,key,value\ntotal,tickets,0\n", exporter.toCsv(empty));
    }
}
