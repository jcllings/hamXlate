package com.hamxlate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.List;

import org.junit.jupiter.api.Test;

class ColumnCsvFormatTest {
    private final ColumnCsvFormat nameFirst = new ColumnCsvFormat("name-first", List.of("Name", "Frequency"));
    private final ColumnCsvFormat frequencyFirst = new ColumnCsvFormat("frequency-first",
            List.of("Frequency", "Name"));

    @Test
    void exposesId() {
        assertEquals("name-first", nameFirst.id());
    }

    @Test
    void readsNameFirst() throws IOException {
        List<Channel> channels = nameFirst.read(new StringReader("Name,Frequency\r\nLocal,146.52\r\n"));
        assertEquals(List.of(new Channel("Local", "146.52")), channels);
    }

    @Test
    void readsFrequencyFirst() throws IOException {
        List<Channel> channels = frequencyFirst.read(new StringReader("Frequency,Name\n146.52,Local\n"));
        assertEquals(List.of(new Channel("Local", "146.52")), channels);
    }

    @Test
    void readsHeaderOnly() throws IOException {
        assertTrue(nameFirst.read(new StringReader("Name,Frequency\n")).isEmpty());
    }

    @Test
    void readsQuotedValues() throws IOException {
        List<Channel> channels = nameFirst.read(new StringReader("Name,Frequency\n\"a, \"\"b\"\"\",1\n"));
        assertEquals("a, \"b\"", channels.get(0).name());
    }

    @Test
    void rejectsWrongHeaderOrder() {
        assertThrows(IllegalArgumentException.class,
                () -> nameFirst.read(new StringReader("Frequency,Name\n1,a\n")));
    }

    @Test
    void rejectsCaseMismatchedHeaders() {
        assertThrows(IllegalArgumentException.class,
                () -> nameFirst.read(new StringReader("name,frequency\na,1\n")));
    }

    @Test
    void rejectsInconsistentRow() {
        assertThrows(IllegalArgumentException.class,
                () -> nameFirst.read(new StringReader("Name,Frequency\nonly\n")));
    }

    @Test
    void writesInColumnOrder() throws IOException {
        List<Channel> channels = List.of(new Channel("Hill, north", "146.52"));

        StringWriter out = new StringWriter();
        frequencyFirst.write(channels, out);
        assertEquals("Frequency,Name\r\n146.52,\"Hill, north\"\r\n", out.toString());

        out = new StringWriter();
        nameFirst.write(channels, out);
        assertEquals("Name,Frequency\r\n\"Hill, north\",146.52\r\n", out.toString());
    }

    @Test
    void writesHeaderOnlyForNoChannels() throws IOException {
        StringWriter out = new StringWriter();
        nameFirst.write(List.of(), out);
        assertEquals("Name,Frequency\r\n", out.toString());
    }

    @Test
    void rejectsUnsupportedColumnOnWrite() {
        ColumnCsvFormat bad = new ColumnCsvFormat("bad", List.of("Name", "Other"));
        assertThrows(IllegalStateException.class,
                () -> bad.write(List.of(new Channel("a", "1")), new StringWriter()));
    }
}
