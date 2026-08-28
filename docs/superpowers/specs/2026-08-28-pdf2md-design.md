# TikaLite — PDF 转 Markdown 应用设计规格

日期：2026-08-28
状态：已确认

## 1. 目标

一个 Web 应用：用户上传 PDF，得到结构化 Markdown（标题、粗斜体、列表、链接、表格）。支持单文件与批量两种模式。

非目标（本期不做）：图片提取、扫描件 OCR、格式保真的复杂排版还原。

## 2. 总体架构

单体 Web 应用，前后端同源部署，开发期分离。

```
浏览器 (React SPA)
   │ HTTP (multipart / JSON)
   ▼
Spring Boot :8080
   ├─ POST /api/convert   单文件转换
   ├─ POST /api/batch     批量转换
   └─ Tika（进程内依赖，无需独立 Tika Server）
        PDF → XHTML SAX 事件 → XhtmlToMarkdownHandler
```

- 生产：前端 `npm run build` 产物拷入后端 `src/main/resources/static`，单一 jar 运行。
- 开发：Vite dev server (5173) + proxy `/api` → `localhost:8080`。

## 3. 后端

技术栈：Java 17、Spring Boot 3.x、Maven、tika-core + tika-parsers 2.9.x、poi/pdfbox（Tika 传递依赖）。

### 3.1 转换管线

- 用 `Tika.parseToXhtml`（`BodyContentHandler` 自定义）拿到 XHTML SAX 事件流。
- 自研 `XhtmlToMarkdownHandler`（实现 `ContentHandler`）事件驱动生成 Markdown：
  - `<h1>~<h6>` → `#`×n
  - `<p>` → 段落间空行；`<br>` → 换行
  - `<li>` → `- `；`<ol>` → 有序编号
  - `<strong>/<b>` → `**`；`<em>/<i>` → `*`
  - `<a href>` → `[text](url)`
  - `<table>/<tr>/<td>` → 管道表格，首行作为表头分隔行
  - 文本做 Markdown 特殊字符转义（`\`、`*`、`_`、`|`、`#`、`[`、`]`）
- 元数据（标题、作者、页数）通过 `Metadata` 随响应返回。
- 检测无文本层 PDF（`X-TIKA-CONTENT-STREAM-LENGTH` 或提取文本为空）→ 返回提示「该 PDF 可能为扫描件，无法提取文本」。

### 3.2 API

统一响应：`{ "code": 0, "message": "ok", "data": ... }`；错误用 HTTP 4xx/5xx + 中文 message。

| 接口 | 方法 | 入参 | 出参 |
|---|---|---|---|
| `/api/convert` | POST multipart `file` | 单个 PDF ≤ 50MB | `{filename, markdown, metadata}` |
| `/api/batch` | POST multipart `files` | 多个 PDF ≤ 50MB，≤ 10 个 | `[{filename, ok, markdown?, error?}]` |

- 校验：Content-Type/扩展名/MIME 嗅探必须为 `application/pdf`；否则 400。
- 批量接口逐文件独立捕获异常，单个失败不影响其他文件。
- Spring 全局 `@RestControllerAdvice` 统一异常转 JSON。

### 3.3 工程结构

```
backend/
├─ pom.xml
└─ src/main/java/com/tikalite/
   ├─ TikaLiteApplication.java
   ├─ api/        ConvertController, ApiResponse, GlobalExceptionHandler
   ├─ service/    PdfConverterService
   └─ markdown/   XhtmlToMarkdownHandler
```

## 4. 前端

技术栈：Vite + React 18 + TypeScript + Tailwind CSS；react-markdown 渲染 Markdown；无 UI 组件库。

### 4.1 页面与交互

单路由 SPA，顶部 Tab 切换「单文件 / 批量」。

- 单文件：拖拽/点击上传 → 请求 `/api/convert` → 左右分屏：
  - 左：文件名、大小、元数据（作者/页数/创建时间）
  - 右：Markdown 预览（react-markdown 渲染），可切换「预览/源码」
  - 操作：复制（clipboard）、下载 .md
- 批量：多选/拖拽入列 → 一次请求 `/api/batch` → 列表逐行状态（✓/✗+错误原因）→ 操作：单个下载、下载全部（前端拼 zip，用 jszip）。
- 错误提示：toast 中文消息；超长文件/非 PDF 前端先拦 + 后端兜底。

### 4.2 工程结构

```
frontend/
├─ package.json、vite.config.ts（proxy /api → :8080）
└─ src/
   ├─ App.tsx、tabs 状态
   ├─ components/ DropZone、SingleView、BatchView、MarkdownPane
   └─ api/client.ts
```

## 5. 测试

- 后端：`XhtmlToMarkdownHandler` 单元测试（覆盖标题/列表/表格/链接/转义），使用预置样本 PDF；Controller 用 MockMvc 覆盖正常、非 PDF、超大、批量部分失败路径。
- 前端：手动验收（dev 环境）。
- CI：本期不搭 CI，本地 `mvn test` + `npm run build` 通过为准。

## 6. 错误处理约定

| 场景 | HTTP | message 示例 |
|---|---|---|
| 非 PDF | 400 | 「不支持的文件类型，请上传 PDF」 |
| 超 50MB | 413 | 「文件超过 50MB 限制」 |
| 批量 >10 | 400 | 「单次最多 10 个文件」 |
| PDF 损坏 | 422 | 「PDF 解析失败：{原因}」 |
| 扫描件无文本 | 200 + 提示 | markdown 为空 + message 提示 |
| 服务异常 | 500 | 「服务内部异常，请重试」 |
