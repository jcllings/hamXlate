package com.hamxlate;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PushbackReader;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

@RestController
public class TranslationController {
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();

    /** Returns the header names of the uploaded CSV, in file order, so the UI can build a mapping. */
    @PostMapping(value = "/api/headers", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<String> headers(@RequestParam("file") MultipartFile file) throws IOException {
        return parse(file).headers();
    }

    /**
     * Rebuilds the uploaded CSV using the output columns in {@code columns}, a JSON array such as
     * {@code [{"output":"Name","input":"Channel Name"},{"output":"Frequency"}]}. When {@code columns}
     * is omitted the file is returned with its own columns unchanged.
     */
    @PostMapping(value = "/api/translations", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> translate(@RequestParam("file") MultipartFile file,
            @RequestParam(value = "columns", required = false) String columns) throws IOException {
        CsvTable input = parse(file);
        CsvTable result = columns == null ? input : input.select(parseMappings(columns));

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        OutputStreamWriter writer = new OutputStreamWriter(bytes, StandardCharsets.UTF_8);
        result.write(writer);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(outputFilename(file.getOriginalFilename()), StandardCharsets.UTF_8)
                                .build().toString())
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(bytes.toByteArray());
    }

    private static CsvTable parse(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("CSV file is empty");
        }
        try (PushbackReader reader = new PushbackReader(new InputStreamReader(file.getInputStream(),
                StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT)))) {
            int first = reader.read();
            if (first != -1 && first != '\uFEFF') {
                reader.unread(first);
            }
            return CsvTable.read(reader);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Invalid UTF-8 or malformed CSV file", ex);
        }
    }

    private static List<ColumnMapping> parseMappings(String json) {
        List<ColumnMapping> mappings;
        try {
            mappings = JSON.readValue(json, new TypeReference<List<ColumnMapping>>() {});
        } catch (JacksonException ex) {
            throw new IllegalArgumentException("\"columns\" must be a JSON array of {\"output\",\"input\"} objects", ex);
        }
        if (mappings == null || mappings.isEmpty()) {
            throw new IllegalArgumentException("\"columns\" must list at least one output column");
        }
        return mappings;
    }

    /** Derives the output name from the UI-supplied upload name, e.g. "a/b/channels.csv" -> "channels-translated.csv". */
    static String outputFilename(String uploadName) {
        String name = uploadName == null ? "" : uploadName.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}\"]", "").trim();
        if (name.toLowerCase().endsWith(".csv")) {
            name = name.substring(0, name.length() - 4);
        }
        return (name.isEmpty() ? "output" : name) + "-translated.csv";
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> invalidInput(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().contentType(MediaType.TEXT_PLAIN).body(ex.getMessage());
    }
}
