package com.tikalite.markdown;

import org.xml.sax.Attributes;
import org.xml.sax.helpers.DefaultHandler;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class XhtmlToMarkdownHandler extends DefaultHandler {

    private final StringBuilder out = new StringBuilder();
    private StringBuilder inline = new StringBuilder();
    private int headingLevel = 0;
    private int inHead = 0;
    private final Deque<ListContext> lists = new ArrayDeque<>();
    private final Deque<LinkContext> links = new ArrayDeque<>();
    private int tableDepth = 0;
    private final Deque<List<List<String>>> tables = new ArrayDeque<>();
    private List<String> currentRow = null;

    private static final class ListContext {
        boolean ordered;
        int index;
        int depth;
    }

    private static final class LinkContext {
        String href;
        StringBuilder saved;
    }

    @Override
    public void startElement(String uri, String localName, String qName, Attributes attrs) {
        if ("head".equals(localName)) {
            inHead++;
            return;
        }
        if (inHead > 0) {
            return;
        }
        switch (localName) {
            case "h1" -> headingLevel = 1;
            case "h2" -> headingLevel = 2;
            case "h3" -> headingLevel = 3;
            case "h4" -> headingLevel = 4;
            case "h5" -> headingLevel = 5;
            case "h6" -> headingLevel = 6;
            case "strong", "b" -> inline.append("**");
            case "em", "i" -> inline.append("*");
            case "a" -> {
                LinkContext link = new LinkContext();
                link.href = attrs.getValue("", "href");
                link.saved = inline;
                inline = new StringBuilder();
                links.push(link);
            }
            case "br" -> inline.append('\u0001');
            case "ul", "ol" -> {
                String text = flush();
                if (!text.isEmpty()) {
                    emitBlock(text);
                }
                ListContext ctx = new ListContext();
                ctx.ordered = "ol".equals(localName);
                ctx.index = 1;
                ctx.depth = lists.size();
                lists.push(ctx);
            }
            case "li" -> {
                ListContext ctx = lists.peek();
                int depth = ctx != null ? ctx.depth : 0;
                int indent = Math.max(depth - 1, 0) * 2;
                for (int i = 0; i < indent; i++) {
                    inline.append(' ');
                }
                if (ctx != null && ctx.ordered) {
                    inline.append(ctx.index).append(". ");
                    ctx.index++;
                } else {
                    inline.append("- ");
                }
            }
            case "table" -> {
                String text = flush();
                if (!text.isEmpty()) {
                    emitBlock(text);
                }
                tableDepth++;
                tables.push(new ArrayList<>());
            }
            case "tr" -> currentRow = new ArrayList<>();
            case "td", "th" -> inline.setLength(0);
            default -> { }
        }
    }

    @Override
    public void endElement(String uri, String localName, String qName) {
        if ("head".equals(localName)) {
            inHead--;
            return;
        }
        if (inHead > 0) {
            return;
        }
        switch (localName) {
            case "h1", "h2", "h3", "h4", "h5", "h6" -> {
                emitBlock("#".repeat(headingLevel) + " " + flush());
                headingLevel = 0;
            }
            case "p", "div" -> {
                String text = flush();
                if (!text.isEmpty()) {
                    emitBlock(text);
                }
            }
            case "strong", "b" -> inline.append("**");
            case "em", "i" -> inline.append("*");
            case "a" -> {
                LinkContext link = links.pop();
                String text = flush();
                inline = link.saved;
                String href = link.href != null ? link.href : "";
                inline.append("[").append(text).append("](").append(href).append(")");
            }
            case "li" -> {
                out.append(flush()).append("\n");
            }
            case "td", "th" -> {
                if (currentRow != null) {
                    currentRow.add(flush());
                }
            }
            case "tr" -> {
                if (currentRow != null && !tables.isEmpty()) {
                    tables.peek().add(currentRow);
                }
                currentRow = null;
            }
            case "table" -> {
                List<List<String>> rows = tables.pop();
                tableDepth--;
                renderTable(rows);
            }
            default -> { }
        }
    }

    @Override
    public void characters(char[] ch, int start, int length) {
        if (inHead > 0) {
            return;
        }
        String text = new String(ch, start, length);
        StringBuilder escaped = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' || c == '*' || c == '_' || c == '`' || c == '|'
                    || c == '[' || c == ']') {
                escaped.append('\\');
            }
            escaped.append(c);
        }
        inline.append(escaped);
    }

    private String flush() {
        String result = inline.toString()
                .replaceAll("\\s+", " ")
                .trim()
                .replace('\u0001', '\n');
        inline.setLength(0);
        return result;
    }

    private void emitBlock(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        if (tableDepth > 0) {
            inline.append(text);
            return;
        }
        if (out.length() > 0 && !out.toString().endsWith("\n\n")) {
            out.append("\n");
        }
        out.append(text).append("\n\n");
    }

    private void renderTable(List<List<String>> rows) {
        int cols = 0;
        for (List<String> row : rows) {
            if (row != null) {
                cols = Math.max(cols, row.size());
            }
        }
        StringBuilder sb = new StringBuilder();
        if (!rows.isEmpty()) {
            sb.append(renderRow(rows.get(0), cols)).append("\n");
            sb.append("|");
            sb.append("---|".repeat(cols));
            sb.append("\n");
            for (int i = 1; i < rows.size(); i++) {
                sb.append(renderRow(rows.get(i), cols)).append("\n");
            }
        }
        if (out.length() > 0 && !out.toString().endsWith("\n\n")) {
            out.append("\n");
        }
        out.append(sb);
    }

    private String renderRow(List<String> row, int cols) {
        StringBuilder sb = new StringBuilder("|");
        for (int i = 0; i < cols; i++) {
            String value = (row != null && i < row.size() && row.get(i) != null)
                    ? row.get(i) : "";
            sb.append(value).append("|");
        }
        return sb.toString();
    }

    public String getMarkdown() {
        String s = out.toString().stripTrailing();
        if (s.isEmpty()) {
            return "";
        }
        return s + "\n";
    }
}
