package com.tikalite.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static com.tikalite.service.PdfConverterServiceTest.sample;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ConvertControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void convertOk() throws Exception {
        byte[] pdf = sample("basic.pdf");
        mockMvc.perform(multipart("/api/convert")
                        .file(new MockMultipartFile("file", "basic.pdf", "application/pdf", pdf)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.filename").value("basic.pdf"))
                .andExpect(jsonPath("$.data.markdown").value(containsStringIgnoringCase("body paragraph")));
    }

    @Test
    void convertRejectsNonPdf() throws Exception {
        byte[] bytes = "hello".getBytes(StandardCharsets.UTF_8);
        mockMvc.perform(multipart("/api/convert")
                        .file(new MockMultipartFile("file", "note.txt", "text/plain", bytes)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("不支持的文件类型，请上传 PDF"));
    }

    @Test
    void scannedPdfReturnsHintWith200() throws Exception {
        byte[] pdf = sample("empty.pdf");
        mockMvc.perform(multipart("/api/convert")
                        .file(new MockMultipartFile("file", "empty.pdf", "application/pdf", pdf)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("无文本")));
    }

    @Test
    void batchReportsPerFileStatus() throws Exception {
        byte[] pdf = sample("basic.pdf");
        byte[] broken = "not a pdf".getBytes(StandardCharsets.UTF_8);
        mockMvc.perform(multipart("/api/batch")
                        .file(new MockMultipartFile("files", "good.pdf", "application/pdf", pdf))
                        .file(new MockMultipartFile("files", "bad.pdf", "application/pdf", broken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].ok").value(true))
                .andExpect(jsonPath("$.data[1].ok").value(false))
                .andExpect(jsonPath("$.data[1].error").isNotEmpty());
    }

    @Test
    void batchRejectsTooManyFiles() throws Exception {
        var builder = multipart("/api/batch");
        byte[] head = "%PDF-1.4 ".getBytes(StandardCharsets.UTF_8);
        for (int i = 0; i < 11; i++) {
            builder.file(new MockMultipartFile("files", "f" + i + ".pdf", "application/pdf", head));
        }
        mockMvc.perform(builder)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("单次最多上传 10 个文件"));
    }
}
