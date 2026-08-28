package com.tikalite.service;

import com.tikalite.api.ApiException;
import com.tikalite.markdown.XhtmlToMarkdownHandler;
import org.apache.tika.Tika;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.metadata.PagedText;
import org.apache.tika.metadata.TikaCoreProperties;
import org.apache.tika.parser.ParseContext;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;

@Service
public class PdfConverterService {

    private final Tika tika = new Tika();

    public ConvertResult convert(byte[] bytes, String filename) {
        Metadata meta = new Metadata();
        meta.set(TikaCoreProperties.RESOURCE_NAME_KEY, filename);
        XhtmlToMarkdownHandler handler = new XhtmlToMarkdownHandler();
        try {
            tika.getParser().parse(new ByteArrayInputStream(bytes), handler, meta, new ParseContext());
        } catch (Exception e) {
            throw new ApiException(422, "PDF 解析失败：" + e.getMessage());
        }
        return new ConvertResult(filename, handler.getMarkdown(), extractMeta(meta));
    }

    private Map<String, String> extractMeta(Metadata meta) {
        Map<String, String> result = new HashMap<>();
        putIfPresent(result, "标题", meta.get(TikaCoreProperties.TITLE));
        putIfPresent(result, "作者", meta.get(TikaCoreProperties.CREATOR));
        putIfPresent(result, "创建时间", meta.get(TikaCoreProperties.CREATED));
        putIfPresent(result, "页数", meta.get(PagedText.N_PAGES));
        return result;
    }

    private void putIfPresent(Map<String, String> map, String label, String value) {
        if (value != null && !value.isBlank()) {
            map.put(label, value);
        }
    }
}
