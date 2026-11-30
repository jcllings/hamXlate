package com.hamxlate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TranslationApiIntegrationTest {
    @Autowired
    private TestRestTemplate rest;

    private ResponseEntity<String> post(byte[] content, String in, String out) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return "input.csv";
            }
        });
        body.add("inputFormat", in);
        body.add("outputFormat", out);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        return rest.postForEntity("/api/translations", new HttpEntity<>(body, headers), String.class);
    }

    private ResponseEntity<String> post(String content, String in, String out) {
        return post(content.getBytes(StandardCharsets.UTF_8), in, out);
    }

    @Test
    void listsFormatsOverHttp() {
        ResponseEntity<String[]> response = rest.getForEntity("/api/formats", String[].class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(List.of("frequency-first", "name-first"), List.of(response.getBody()));
    }

    @Test
    void translatesAndReturnsCsvAttachment() {
        ResponseEntity<String> response = post("Name,Frequency\r\n\"Hill, north\",146.520\r\n", "name-first",
                "frequency-first");
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Frequency,Name\r\n146.520,\"Hill, north\"\r\n", response.getBody());
        assertNotNull(response.getHeaders().getContentType());
        assertEquals("text", response.getHeaders().getContentType().getType());
        assertEquals("csv", response.getHeaders().getContentType().getSubtype());
        assertTrue(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION).contains("translated.csv"));
    }

    @Test
    void roundTripPreservesData() {
        String original = "Name,Frequency\r\nA,146.520\r\n\"B \"\"q\"\"\",=1+1\r\nÜmlaut,433.5\r\n";
        String swapped = post(original, "name-first", "frequency-first").getBody();
        assertEquals(original, post(swapped, "frequency-first", "name-first").getBody());
    }

    @Test
    void sameInputAndOutputFormatIsIdentity() {
        String csv = "Name,Frequency\r\nA,1\r\n";
        assertEquals(csv, post(csv, "name-first", "name-first").getBody());
    }

    @Test
    void handlesLargeFileUnderLimit() {
        StringBuilder sb = new StringBuilder("Name,Frequency\r\n");
        for (int i = 0; i < 50_000; i++) {
            sb.append("ch").append(i).append(',').append(146 + i % 100).append("\r\n");
        }
        ResponseEntity<String> response = post(sb.toString(), "name-first", "frequency-first");
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().startsWith("Frequency,Name\r\n146,ch0\r\n"));
    }

    @Test
    void badRequestsReturn400WithMessage() {
        ResponseEntity<String> unknown = post("Name,Frequency\n", "nope", "name-first");
        assertEquals(HttpStatus.BAD_REQUEST, unknown.getStatusCode());
        assertTrue(unknown.getBody().contains("Unknown CSV format: nope"));

        ResponseEntity<String> headers = post("Frequency,Name\n1,a\n", "name-first", "frequency-first");
        assertEquals(HttpStatus.BAD_REQUEST, headers.getStatusCode());
        assertTrue(headers.getBody().contains("Name,Frequency"));

        assertEquals(HttpStatus.BAD_REQUEST,
                post(new byte[] {(byte) 0xff}, "name-first", "frequency-first").getStatusCode());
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
