package com.campusfix.control;

import com.campusfix.dto.AnalyticsReport;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Writes the analytics report as CSV: one line per figure with the columns
 * {@code section,key,value}. Each export is also saved under {@code <data-dir>/exports},
 * so past reports survive a restart.
 */
@Component
public class AnalyticsCsvExporter {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsCsvExporter.class);
    private static final String HEADER = "section,key,value";
    private static final DateTimeFormatter FILE_STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final Path exportFolder;

    /**
     * @param dataDir the backend's data folder; exports go into its {@code exports} sub-folder
     */
    public AnalyticsCsvExporter(@Value("${campusfix.data-dir:data}") String dataDir) {
        this.exportFolder = Path.of(dataDir, "exports");
    }

    /**
     * Turns the report into CSV text.
     *
     * @param report the analytics report
     * @return the CSV, starting with the header line, lines ending in a newline
     */
    public String toCsv(AnalyticsReport report) {
        StringBuilder csv = new StringBuilder(HEADER).append('\n');
        appendLine(csv, "total", "tickets", report.totalTickets());
        appendSection(csv, "status", report.countsByStatus());
        appendSection(csv, "category", report.countsByCategory());
        appendSection(csv, "avg_resolution_hours", report.averageResolutionHoursByDepartment());
        return csv.toString();
    }

    /**
     * Saves the CSV in the export folder as {@code analytics-<date>-<time>.csv}.
     *
     * @param csv the CSV text
     * @param now the time used in the file name
     * @return the saved file
     * @throws IOException if the folder cannot be created or the file cannot be written
     */
    public Path save(String csv, LocalDateTime now) throws IOException {
        Files.createDirectories(exportFolder);
        Path file = exportFolder.resolve("analytics-" + FILE_STAMP.format(now) + ".csv");
        Files.writeString(file, csv, StandardCharsets.UTF_8);
        log.info("Analytics exported to {}", file.toAbsolutePath());
        return file;
    }

    private static void appendSection(StringBuilder csv, String section, Map<?, ?> values) {
        values.forEach((key, value) -> appendLine(csv, section, String.valueOf(key), value));
    }

    private static void appendLine(StringBuilder csv, String section, String key, Object value) {
        csv.append(section).append(',').append(escape(key)).append(',').append(value).append('\n');
    }

    /** Quotes a value that contains a comma, quote or line break, as CSV requires. */
    static String escape(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }
}
