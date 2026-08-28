# TikaLite

TikaLite 是一个将 **PDF 转换为 Markdown** 的轻量级工具。后端基于 Spring Boot + Apache Tika 提取文本，前端提供单文件与批量上传的网页界面，最终打包为单一可执行 jar，开箱即用。

## 功能特性

- 上传 PDF，提取正文与基础排版（标题、段落、列表、链接等）并转换为 Markdown。
- 支持单文件（`/api/convert`）与批量（`/api/batch`，最多 10 个）转换。
- 扫描件（无文本层）会返回空 Markdown 并给出提示。
- 前端构建产物打包进 jar，启动后直接访问网页，无需单独部署前端。

## 技术栈

- 后端：Spring Boot 3.3、Apache Tika 2.9（PDF 文本提取）、Java 17
- 前端：React + TypeScript + Vite
- 打包：单一 `tikalite-backend-0.1.0.jar`

## 开发

### 后端（:8080）

```bash
mvn -f backend/pom.xml spring-boot:run
```

启动后接口地址为 `http://localhost:8080/api/...`，静态首页在 `http://localhost:8080/`。

### 前端（:5173，开发模式）

```bash
npm install
npm run dev --prefix frontend
```

前端开发服务器运行在 `http://localhost:5173`，并已配置将 `/api` 代理到后端 `:8080`，方便本地联调。

### 生成测试样本 PDF

```bash
node scripts/gen-sample-pdf.mjs
```

生成的样本位于 `backend/src/test/resources/samples/`（如 `basic.pdf`），可用于本地验证或冒烟测试。

## 构建与打包

将前端构建产物拷入 Spring 静态资源目录，并打包为单一 jar：

```bash
npm run build --prefix frontend
node scripts/copy-dist.mjs
mvn -f backend/pom.xml package
```

打包完成后生成 `backend/target/tikalite-backend-0.1.0.jar`（构建过程会重跑全部后端测试）。

> 说明：`frontend/dist` 不应提交；但 `scripts/copy-dist.mjs` 会把构建产物复制到
> `backend/src/main/resources/static`，这些静态文件会随 jar 一起提交与分发。

## 运行

```bash
java -jar backend/target/tikalite-backend-0.1.0.jar
```

启动后浏览器打开 `http://localhost:8080` 即可使用网页界面，或直接调用下方 API。

## API

### POST /api/convert

单文件转换。

- 请求：`multipart/form-data`，字段 `file` 为 PDF 文件。
- 成功返回（HTTP 200）：

  ```json
  {
    "code": 0,
    "message": "ok",
    "data": {
      "filename": "example.pdf",
      "markdown": "# 标题\n\n正文内容……",
      "metadata": { "页数": "3" }
    }
  }
  ```

- 扫描件（无文本层）返回 `code: 0`、空 `markdown`，`message` 提示该 PDF 可能为扫描件。
- 非 PDF 文件返回 HTTP 400，message 含「不支持的文件类型，请上传 PDF」。

### POST /api/batch

批量转换，最多 10 个文件。

- 请求：`multipart/form-data`，字段 `files` 为 PDF 文件数组。
- 返回（HTTP 200）：

  ```json
  {
    "code": 0,
    "message": "ok",
    "data": [
      { "filename": "a.pdf", "ok": true, "markdown": "# ...", "error": null },
      { "filename": "b.pdf", "ok": false, "markdown": null, "error": "提示信息" }
    ]
  }
  ```

- 超过 10 个文件返回 HTTP 400，message 为「单次最多上传 10 个文件」。

## 限制

- 单文件大小上限 **50MB**（超出返回 HTTP 413）。
- 仅支持 **PDF**；不支持的类型返回 HTTP 400。
- 扫描件（图片型 PDF，无文本层）无法提取文本，将返回空 Markdown 与相应提示。

## 目录结构

```
.
├── backend/                # Spring Boot 后端 + 打包配置
│   └── src/main/resources/static/   # 由前端构建产物拷贝而来（随 jar 分发）
├── frontend/               # React + Vite 前端
├── desktop/                # Electron 桌面版（独立窗口，不依赖浏览器）
├── scripts/
│   ├── gen-sample-pdf.mjs  # 生成测试样本 PDF
│   └── copy-dist.mjs       # 将 frontend/dist 拷贝到静态资源目录
└── README.md
```

## 桌面版（Electron，独立窗口）

`desktop/` 提供一个 Electron 包装：启动内嵌的 Spring Boot 后端（捆绑 JRE），并用
Chromium 窗口加载本应用，**无需浏览器、无需安装 Java**。打包产物是单文件夹 / 单 zip。

### 构建桌面版

```bash
cd desktop
npm install                 # 安装 electron（首次需联网下载 Chromium）
powershell -ExecutionPolicy Bypass -File download-jre.ps1   # 下载并解压 Temurin JRE 到 desktop/jre
npm run build-portable      # 组装独立应用到 desktop/dist/TikaLite，并打包 desktop/dist/TikaLite-Portable.zip
```

构建完成后：

- `desktop/dist/TikaLite/TikaLite.exe` —— 双击即可启动桌面窗口。
- `desktop/dist/TikaLite-Portable.zip` —— 可拷贝到任意 Windows 机器解压运行。

> 说明：打包过程把 `node_modules/electron/dist` 的运行时、`desktop/jre`（JRE）、
> `tikalite-backend-0.1.0.jar` 与应用文件（`main.js` 等）一并放入
> `dist/TikaLite/resources/`。运行时 `main.js` 通过 `process.resourcesPath` 定位
> JRE 与 jar 并后台拉起服务，窗口加载 `http://localhost:8080`。
> 若已存在 `backend/target/tikalite-backend-0.1.0.jar`，会直接复用；否则 `build-portable`
> 会先执行 `mvn package` 生成。
>
> 也可尝试官方 `electron-builder`（`npm run dist`）生成安装包；但其在部分 Windows
> 环境因 `winCodeSign` 解压符号链接权限问题可能失败，故默认推荐 `build-portable`。

### 运行桌面版

直接双击 `TikaLite.exe`；窗口打开即为应用界面，关闭窗口会同时停止内嵌的后端服务。

