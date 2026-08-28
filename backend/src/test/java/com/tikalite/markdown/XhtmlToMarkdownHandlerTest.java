package com.tikalite.markdown;

import org.junit.jupiter.api.Test;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;
import javax.xml.parsers.SAXParserFactory;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

class XhtmlToMarkdownHandlerTest {

    static String toMarkdown(String bodyInner) throws Exception {
        String xhtml = "<?xml version='1.0' encoding='UTF-8'?>"
                + "<html xmlns='http://www.w3.org/1999/xhtml'><head/><body><div>"
                + bodyInner + "</div></body></html>";
        XhtmlToMarkdownHandler handler = new XhtmlToMarkdownHandler();
        SAXParserFactory factory = SAXParserFactory.newInstance();
        factory.setNamespaceAware(true);
        XMLReader reader = factory.newSAXParser().getXMLReader();
        reader.setContentHandler(handler);
        reader.parse(new InputSource(
                new ByteArrayInputStream(xhtml.getBytes(StandardCharsets.UTF_8))));
        return handler.getMarkdown();
    }

    @Test
    void headings() throws Exception {
        assertEquals("# 标题\n\n## 副标题\n", toMarkdown("<h1>标题</h1><h2>副标题</h2>"));
    }

    @Test
    void inlineFormatting() throws Exception {
        assertEquals("Hello **world** and *italic*\n",
                toMarkdown("<p>Hello <strong>world</strong> and <em>italic</em></p>"));
    }

    @Test
    void link() throws Exception {
        assertEquals("[Click](https://example.com)\n",
                toMarkdown("<p><a href='https://example.com'>Click</a></p>"));
    }

    @Test
    void unorderedList() throws Exception {
        assertEquals("- 一\n- 二\n", toMarkdown("<ul><li>一</li><li>二</li></ul>"));
    }

    @Test
    void orderedList() throws Exception {
        assertEquals("1. A\n2. B\n", toMarkdown("<ol><li>A</li><li>B</li></ol>"));
    }

    @Test
    void table() throws Exception {
        String html = "<table><tr><td>名称</td><td>年龄</td></tr>"
                + "<tr><td>Alice</td><td>20</td></tr></table>";
        assertEquals("|名称|年龄|\n|---|---|\n|Alice|20|\n", toMarkdown(html));
    }

    @Test
    void escapesSpecialChars() throws Exception {
        assertEquals("100 \\*important\\* value \\| pipe\n",
                toMarkdown("<p>100 *important* value | pipe</p>"));
    }

    @Test
    void lineBreak() throws Exception {
        assertEquals("第一行\n第二行\n", toMarkdown("<p>第一行<br/>第二行</p>"));
    }

    @Test
    void tableWithParagraphInCell() throws Exception {
        String html = "<table><tr><td><p>Alice</p></td><td>20</td></tr></table>";
        assertEquals("|Alice|20|\n|---|---|\n", toMarkdown(html));
    }
}
