package com.hamxlate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;

class TranslationControllerUnitTest {
    private final TranslationController controller = new TranslationController(List.of(
            new ColumnCsvFormat("name-first", List.of("Name", "Frequency")),
            new ColumnCsvFormat("frequency-first", List.of("Frequency", "Name"))));

    private static MockMultipartFile file(byte[] bytes) {
        return new MockMultipartFile("file", "in.csv", "text/csv", bytes);
    }

    @Test
    void listsFormatsSorted() {
        assertEquals(List.of("frequency-first", "name-first"), controller.formats());
    }

    @Test
    void translates() throws IOException {
        ResponseEntity<byte[]> response = controller.translate(
                file("Name,Frequency\nLocal,146.52\n".getBytes(StandardCharsets.UTF_8)), "name-first",
                "frequency-first");
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Frequency,Name\r\n146.52,Local\r\n", new String(response.getBody(), StandardCharsets.UTF_8));
    }

    @Test
    void stripsBom() throws IOException {
        ResponseEntity<byte[]> response = controller.translate(
                file("\uFEFFName,Frequency\n".getBytes(StandardCharsets.UTF_8)), "name-first", "frequency-first");
        assertEquals("Frequency,Name\r\n", new String(response.getBody(), StandardCharsets.UTF_8));
    }

    @Test
    void rejectsUnknownFormats() {
        byte[] data = "Name,Frequency\n".getBytes(StandardCharsets.UTF_8);
        assertThrows(IllegalArgumentException.class, () -> controller.translate(file(data), "nope", "name-first"));
        assertThrows(IllegalArgumentException.class, () -> controller.translate(file(data), "name-first", "nope"));
    }

    @Test
    void rejectsEmptyFile() {
        assertThrows(IllegalArgumentException.class,
                () -> controller.translate(file(new byte[0]), "name-first", "frequency-first"));
    }

    @Test
    void rejectsInvalidUtf8() {
        assertThrows(IllegalArgumentException.class,
                () -> controller.translate(file(new byte[] {(byte) 0xff}), "name-first", "frequency-first"));
    }

    @Test
    void mapsIllegalArgumentToBadRequest() {
        ResponseEntity<String> response = controller.invalidInput(new IllegalArgumentException("boom"));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("boom", response.getBody());
    }
}
