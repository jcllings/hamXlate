package com.hamxlate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

@AutoConfigureTestRestTemplate
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TranslationApiIntegrationTest {
    @Autowired
    private TestRestTemplate rest;

    private ResponseEntity<String> post(byte[] content, String columns) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return "input.csv";
            }
        });
        if (columns != null) {
            body.add("columns", columns);
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        return rest.postForEntity("/api/translations", new HttpEntity<>(body, headers), String.class);
    }

    private ResponseEntity<String> post(String content, String columns) {
        return post(content.getBytes(StandardCharsets.UTF_8), columns);
    }

    private static final String SWAP = "[{\"output\":\"Frequency\",\"input\":\"Freq\"},{\"output\":\"Name\"}]";

    @Test
    void translatesAndReturnsCsvAttachment() {
        ResponseEntity<String> response = post("Name,Freq\r\n\"Hill, north\",146.520\r\n", SWAP);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Frequency,Name\r\n146.520,\"Hill, north\"\r\n", response.getBody());
        assertNotNull(response.getHeaders().getContentType());
        assertEquals("text", response.getHeaders().getContentType().getType());
        assertEquals("csv", response.getHeaders().getContentType().getSubtype());
        assertTrue(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION).contains("input-translated.csv"));
    }

    @Test
    void passThroughPreservesData() {
        String original = "Z,A\r\n\"B \"\"q\"\"\",=1+1\r\nÜmlaut,433.5\r\n";
        assertEquals(original, post(original, null).getBody());
    }

    @Test
    void handlesLargeFileUnderLimit() {
        StringBuilder sb = new StringBuilder("Name,Freq\r\n");
        for (int i = 0; i < 50_000; i++) {
            sb.append("ch").append(i).append(',').append(146 + i % 100).append("\r\n");
        }
        ResponseEntity<String> response = post(sb.toString(), SWAP);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().startsWith("Frequency,Name\r\n146,ch0\r\n"));
    }

    @Test
    void headersEndpointOverHttp() {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new ByteArrayResource("B,A\n1,2\n".getBytes(StandardCharsets.UTF_8)) {
            @Override
            public String getFilename() {
                return "input.csv";
            }
        });
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        ResponseEntity<String[]> response = rest.postForEntity("/api/headers", new HttpEntity<>(body, headers),
                String[].class);
        assertEquals(List.of("B", "A"), List.of(response.getBody()));
    }

    @Test
    void badRequestsReturn400WithMessage() {
        ResponseEntity<String> unknown = post("Name,Freq\n", "[{\"output\":\"Nope\"}]");
        assertEquals(HttpStatus.BAD_REQUEST, unknown.getStatusCode());
        assertTrue(unknown.getBody().contains("no column: Nope"));

        assertEquals(HttpStatus.BAD_REQUEST, post(new byte[] {(byte) 0xff}, null).getStatusCode());
    }

    @Test
    void missingPartsReturn400() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        ResponseEntity<String> response = rest.postForEntity("/api/translations",
                new HttpEntity<>(new LinkedMultiValueMap<String, Object>(), headers), String.class);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void nonMultipartRequestIsRejected() {
        ResponseEntity<String> response = rest.postForEntity("/api/translations", "x", String.class);
        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, response.getStatusCode());
    }
}
