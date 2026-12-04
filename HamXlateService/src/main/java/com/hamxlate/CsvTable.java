package com.hamxlate;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

/** A CSV file with whatever header names and column order it happens to have. */
record CsvTable(List<String> headers, List<List<String>> rows) {
    static CsvTable read(Reader reader) throws IOException {
        try (CSVParser parser = CSVFormat.RFC4180.parse(reader)) {
            List<String> headers = null;
            List<List<String>> rows = new ArrayList<>();
            for (CSVRecord record : parser) {
                if (headers == null) {
                    headers = record.toList();
                } else if (record.size() != headers.size()) {
                    throw new IllegalArgumentException("CSV row " + record.getRecordNumber() + " has "
                            + record.size() + " columns, expected " + headers.size());
                } else {
                    rows.add(record.toList());
                }
            }
            if (headers == null) {
                throw new IllegalArgumentException("CSV file has no header row");
            }
            return new CsvTable(List.copyOf(headers), rows);
        } catch (UncheckedIOException ex) {
            throw ex.getCause();
        }
    }

    /** Builds a table with the given output columns; each is filled from the named input column. */
    CsvTable select(List<ColumnMapping> mappings) {
        List<Integer> sources = new ArrayList<>();
        for (ColumnMapping mapping : mappings) {
            String input = mapping.inputName();
            int index = headers.indexOf(input);
            if (index < 0) {
                throw new IllegalArgumentException("Input CSV has no column: " + input);
            }
            if (headers.lastIndexOf(input) != index) {
                throw new IllegalArgumentException("Input CSV has more than one column named: " + input);
            }
            sources.add(index);
        }
        List<List<String>> out = new ArrayList<>();
        for (List<String> row : rows) {
            out.add(sources.stream().map(row::get).toList());
        }
        return new CsvTable(mappings.stream().map(ColumnMapping::output).toList(), out);
    }

    void write(Writer writer) throws IOException {
        try (CSVPrinter printer = new CSVPrinter(writer, CSVFormat.RFC4180)) {
            printer.printRecord(headers);
            for (List<String> row : rows) {
                printer.printRecord(row);
            }
        }
    }
}
