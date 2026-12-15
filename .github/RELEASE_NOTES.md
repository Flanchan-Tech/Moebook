# 萌书 Moebook v1.4.0 — 首个公开版本

一个离线优先的原生 Android 阅读器，使用 Kotlin + Jetpack Compose + Material 3 构建。书籍、书签、摘记与阅读统计默认只保存在本机，不依赖账号或云服务。

## 本版亮点

- **自定义书库排序**：「最近阅读」按最近打开时间倒序；点击切换为「自定义」后，可拖动封面右上角的手柄调整顺序，排序会被保存。
- **三种界面语言**：简体中文 / English / 日本語，设置页即时切换，无需重启。
- **阅读与导入**：支持 EPUB、TXT、PDF、MOBI、DOCX；重排阅读、PDF 固定版式阅读、阅读主题与字体 / 字号、书签、阅读进度。
- **摘记**：标题、正文、来源书摘、彩色收藏夹、置顶、搜索，以及 Markdown / TXT / PDF / DOCX 导出。
- **PDF 智能取字**：优先读取嵌入文本，文本层不可用时使用离线中文 OCR；结果可复制或新建摘记。
- **统计**：阅读时长、每日目标、月阅读热力图、藏书数与已读完数量。

## 安装

- 下载 `moebook-1.4.0-debug.apk`（Android 8.0 及以上）。
- 同目录的 `.sha256` 文件可用于校验下载完整性。
- 这是 debug 签名构建，适合体验与测试；正式分发前应配置 release 签名。

## 说明

- 本仓库以 CC BY-NC 4.0 协议发布，详见仓库的 `LICENSE`。
- 内置《桃花源记》《陋室铭》《爱莲说》《记承天寺夜游》四篇公版古文作为示例。
- 完整功能、截图、已知限制与构建方式见 [README](https://github.com/Flanchan-Tech/Moebook#readme)。

---

**Moebook v1.4.0** — an offline-first native Android reader with Chinese, English and Japanese UI, customizable library sorting, notes, reading statistics, and OCR-assisted PDF text extraction.
