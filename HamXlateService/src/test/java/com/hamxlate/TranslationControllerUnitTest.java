package com.hamxlate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;

class TranslationControllerUnitTest {
    private final TranslationController controller = new TranslationController();

    private static MockMultipartFile file(String csv) {
        return new MockMultipartFile("file", "in.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void derivesOutputFilenameFromUpload() {
        assertEquals("channels-translated.csv", TranslationController.outputFilename("channels.csv"));
        assertEquals("a b-translated.csv", TranslationController.outputFilename("C:\\x\\a b.CSV"));
        assertEquals("output-translated.csv", TranslationController.outputFilename(null));
        assertEquals("output-translated.csv", TranslationController.outputFilename("../"));
    }

    @Test
    void returnsHeadersInFileOrder() throws IOException {
        assertEquals(List.of("Zeta", "Alpha", "Mid"), controller.headers(file("Zeta,Alpha,Mid\n1,2,3\n")));
    }

    @Test
    void reordersAndRenamesColumns() throws IOException {
        ResponseEntity<byte[]> response = controller.translate(file("A,B,C\n1,2,3\n"),
                "[{\"output\":\"X\",\"input\":\"C\"},{\"output\":\"B\"}]");
        assertEquals("X,B\r\n3,2\r\n", new String(response.getBody(), StandardCharsets.UTF_8));
    }

    @Test
    void withoutColumnsPassesFileThrough() throws IOException {
        ResponseEntity<byte[]> response = controller.translate(file("B,A\n1,2\n"), null);
        assertEquals("B,A\r\n1,2\r\n", new String(response.getBody(), StandardCharsets.UTF_8));
    }

    @Test
    void rejectsBadMappingsAndFiles() {
        for (String columns : new String[] {"[{\"output\":\"Nope\"}]", "[]", "not json", "[{\"input\":\"A\"}]",
                "[{\"output\":\"A\",\"bogus\":1}]"}) {
            assertThrows(IllegalArgumentException.class, () -> controller.translate(file("A,B\n1,2\n"), columns));
        }
        assertThrows(IllegalArgumentException.class, () -> controller.headers(file("")));
        assertThrows(IllegalArgumentException.class,
                () -> controller.translate(file("A,A\n1,2\n"), "[{\"output\":\"A\"}]"));
        assertThrows(IllegalArgumentException.class, () -> controller.translate(file("A,B\n1\n"), null));
    }

    @Test
    void csvTableRoundTripsQuotingAndRejectsEmpty() throws IOException {
        String csv = "A,B\r\n\"x, y\",\"q\"\"\"\r\n";
        StringWriter out = new StringWriter();
        CsvTable.read(new StringReader(csv)).write(out);
        assertEquals(csv, out.toString());
        assertThrows(IllegalArgumentException.class, () -> CsvTable.read(new StringReader("")));
    }

    @Test
    void invalidInputIs400() {
        ResponseEntity<String> response = controller.invalidInput(new IllegalArgumentException("boom"));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("boom", response.getBody());
    }
}
