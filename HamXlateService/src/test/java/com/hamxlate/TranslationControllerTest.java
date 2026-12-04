package com.hamxlate;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class TranslationControllerTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void listsHeadersInFileOrderAndStripsBom() throws Exception {
        mvc.perform(multipart("/api/headers").file(csv("\uFEFFFreq,Channel Name\r\n146.52,Local\r\n")))
                .andExpect(status().isOk())
                .andExpect(content().json("[\"Freq\",\"Channel Name\"]", JsonCompareMode.STRICT));
    }

    @Test
    void mapsArbitraryColumnsWithQuotedFields() throws Exception {
        mvc.perform(multipart("/api/translations")
                .file(csv("Freq,Channel Name,Tone\r\n146.520,\"Hill, north\",100\r\n145.000,\"Line\nTwo\",88\r\n"))
                .param("columns", "[{\"output\":\"Name\",\"input\":\"Channel Name\"},{\"output\":\"Frequency\",\"input\":\"Freq\"}]"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("input-translated.csv")))
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(content().string("Name,Frequency\r\n\"Hill, north\",146.520\r\n\"Line\nTwo\",145.000\r\n"));
    }

    @Test
    void allowsHeaderOnlyFiles() throws Exception {
        mvc.perform(multipart("/api/translations").file(csv("A,B\r\n"))
                .param("columns", "[{\"output\":\"B\"}]"))
                .andExpect(status().isOk())
                .andExpect(content().string("B\r\n"));
    }

    @Test
    void rejectsBadInput() throws Exception {
        for (String input : new String[] {"A,B\nonly\n", "A,B\n1,2,3\n", "A,B\n\"unclosed,1"}) {
            mvc.perform(multipart("/api/translations").file(csv(input))).andExpect(status().isBadRequest());
        }
        mvc.perform(multipart("/api/translations").file(csv("A,B\n1,2\n")).param("columns", "[{\"output\":\"Z\"}]"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("no column: Z")));
        mvc.perform(multipart("/api/translations").file(csv("A,A\n1,2\n")).param("columns", "[{\"output\":\"A\"}]"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsEmptyAndInvalidUtf8() throws Exception {
        for (byte[] input : new byte[][] {new byte[0], {(byte) 0xff}}) {
            mvc.perform(multipart("/api/translations")
                    .file(new MockMultipartFile("file", "input.csv", "text/csv", input)))
                    .andExpect(status().isBadRequest());
        }
    }

    private MockMultipartFile csv(String contents) {
        return new MockMultipartFile("file", "input.csv", "text/csv", contents.getBytes(StandardCharsets.UTF_8));
    }
}
