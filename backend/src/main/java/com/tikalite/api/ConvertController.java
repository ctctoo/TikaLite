package com.tikalite.api;

import com.tikalite.service.ConvertResult;
import com.tikalite.service.PdfConverterService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ConvertController {

    private static final int BATCH_LIMIT = 10;
    private static final String SCANNED_HINT = "无法提取文本内容（该 PDF 可能为扫描件，无文本）";

    private final PdfConverterService service;

    public ConvertController(PdfConverterService service) {
        this.service = service;
    }

    @PostMapping("/convert")
    public ApiResponse<ConvertResult> convert(@RequestParam("file") MultipartFile file) throws IOException {
        ConvertResult result = service.convert(readPdf(file), file.getOriginalFilename());
        if (result.markdown().isBlank()) {
            return new ApiResponse<>(0, SCANNED_HINT, result);
        }
        return ApiResponse.ok(result);
    }

    @PostMapping("/batch")
    public ApiResponse<List<BatchItem>> batch(@RequestParam("files") List<MultipartFile> files) throws IOException {
        if (files.size() > BATCH_LIMIT) {
            throw new ApiException(400, "单次最多上传 10 个文件");
        }
        List<BatchItem> results = new ArrayList<>();
        for (MultipartFile file : files) {
            String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
            try {
                ConvertResult r = service.convert(readPdf(file), file.getOriginalFilename());
                if (r.markdown().isBlank()) {
                    results.add(new BatchItem(name, false, null, SCANNED_HINT));
                } else {
                    results.add(new BatchItem(name, true, r.markdown(), null));
                }
            } catch (ApiException e) {
                results.add(new BatchItem(name, false, null, e.getMessage()));
            } catch (Exception e) {
                results.add(new BatchItem(name, false, null, "解析失败：" + e.getMessage()));
            }
        }
        return ApiResponse.ok(results);
    }

    public record BatchItem(String filename, boolean ok, String markdown, String error) {}

    private static byte[] readPdf(MultipartFile file) throws IOException {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (file.isEmpty() || !name.endsWith(".pdf")) {
            throw new ApiException(400, "不支持的文件类型，请上传 PDF");
        }
        byte[] bytes = file.getBytes();
        if (bytes.length < 5 || !new String(bytes, 0, 5).startsWith("%PDF-")) {
            throw new ApiException(400, "不支持的文件类型，请上传 PDF");
        }
        return bytes;
    }
}
