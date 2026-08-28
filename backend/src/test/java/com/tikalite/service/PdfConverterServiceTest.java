package com.tikalite.service;

import com.tikalite.api.ApiException;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfConverterServiceTest {

    private final PdfConverterService service = new PdfConverterService();

    public static byte[] sample(String name) throws Exception {
        try (InputStream in = PdfConverterServiceTest.class.getClassLoader()
                .getResourceAsStream("samples/" + name)) {
            return in.readAllBytes();
        }
    }

    @Test
    void convertsBasicPdf() throws Exception {
        ConvertResult result = service.convert(sample("basic.pdf"), "basic.pdf");
        assertTrue(result.markdown().toLowerCase().contains("sample heading"));
        assertTrue(result.markdown().toLowerCase().contains("body paragraph"));
        assertEquals("basic.pdf", result.filename());
    }

    @Test
    void scannedPdfReturnsBlankMarkdown() throws Exception {
        ConvertResult result = service.convert(sample("empty.pdf"), "empty.pdf");
        assertTrue(result.markdown().isBlank());
    }

    @Test
    void brokenPdfThrows422() {
        byte[] bytes = "%PDF-1.4 这不是合法的 PDF 内容".getBytes(StandardCharsets.UTF_8);
        ApiException e = assertThrows(ApiException.class,
                () -> service.convert(bytes, "broken.pdf"));
        assertEquals(422, e.getStatus());
    }
}
