# 萌书 · Moebook

[![Release](https://img.shields.io/github/v/release/Flanchan-Tech/Moebook?label=release)](https://github.com/Flanchan-Tech/Moebook/releases)
[![License: CC BY-NC 4.0](https://img.shields.io/badge/license-CC%20BY--NC%204.0-blue)](LICENSE)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/about/versions/oreo)

一个离线优先的原生 Android 阅读器，使用 **Kotlin + Jetpack Compose + Material 3** 实现。  
界面来自本仓库 `design/moebook/` 中的 15 屏可点击设计稿，阅读数据保存在应用私有目录，不依赖账号或云服务。

**Moebook** is an offline-first Android reader built with Kotlin + Jetpack Compose. It imports EPUB / TXT / PDF / MOBI / DOCX, and includes notes, bookmarks, reading statistics, OCR-based PDF text extraction, custom library sorting, and a Chinese / English / 日本語 interface.

> 当前版本：**1.4.0** · Android 8.0+ · 简体中文 / English / 日本語  
> 项目主页：[github.com/Flanchan-Tech/Moebook](https://github.com/Flanchan-Tech/Moebook)  
> 设计稿与详细方案：[`design/moebook/`](design/moebook/) 与 [`方案.md`](方案.md)

## 下载

- 最新 APK 与 SHA-256 校验文件见 [GitHub Releases](https://github.com/Flanchan-Tech/Moebook/releases/latest)，首个公开版本为 **v1.4.0**。
- 当前发布包为 **debug 签名**，适合安装体验和测试；正式上架前需要配置 release 签名。
- 也可以按照下方「构建」章节从源码编译。

### 1.4.0 更新

- **书库排序真正可用**：
  - 「最近阅读」按 `lastOpenedAt` 倒序排列，打开一本书后它会跳到最前；
  - 点击排序标签切换为「自定义」，每本书封面右上角出现拖拽手柄；拖动后可任意调整顺序；再点一次切回「最近阅读」；
  - 自定义顺序会持久化，新增的书自动追加到末尾；书库搜索沿用当前排序。
- **三种界面语言**：设置页新增「语言 / Language / 言語」分段，可即时切换 **简体中文 / English / 日本語**，不需要重启应用；语言设置会保存，且「还原设置」会恢复为中文。
- 依赖新增 Reorderable 3.0.0（Apache 2.0），用于书库网格拖拽排序。

### 1.3.0 更新

- 阅读工具栏出现 / 隐藏时不再改变正文顶部留白，文章位置保持不动（PDF 页也一样）。
- 锁定模式新增「隐藏锁定控制」状态：按锁后点一下正文，返回和锁定键会一起隐藏；再点一下恢复。
- 「已读完」改为独立的完成标记：用户滚动到正文 / PDF 最后一页底部后自动标记；完成后重读中间不会取消已读完。旧数据中原本 100% 的书籍会在升级后迁移为已读完。
- 摘记点击改为进入**阅览摘记**：先只读展示标题、内容、书摘、来源、收藏夹和时间，底部「编辑」按钮才进入编辑页。
- 编辑页有未保存改动时，顶部返回或系统返回会弹「内容未保存」确认；选择「继续编辑」或「确定退出」。
- 更新阅读 / 摘记相关单元测试。

- 顶部栏原本重复的「阅读总览」入口已移除，改成按页面提供操作：
  - **书库**：搜索书名、作者或格式，结果以原来的书架网格展示；可用顶部关闭按钮或系统返回退出搜索。
  - **摘记**：搜索标题、正文、书摘、书名、章节和收藏夹名称，搜索会覆盖全部摘记（包括收藏夹中的摘记）；可进入编辑并在返回后保留搜索状态。
  - **统计**：顶部不再放任何操作按钮（统计入口仍在侧滑栏）。
  - **设置**：顶部按钮改为「还原设置」，确认后恢复默认设置。
- 「还原设置」是**只还原偏好设置**：主题色、深色模式、阅读背景、字体 / 字号、每日目标、昵称、头像和导出位置恢复默认；书籍、摘记、收藏夹、书签和阅读统计不会被删除。

### 1.1.0 更新

- **修正返回逻辑**：从设置、摘记、统计页面按系统返回键会回到书库，不会直接退出应用。
- **PDF 智能取字**：PDF 阅读页工具栏的「取字」会优先读取 PDF 嵌入文本；文本层为空或编码异常时自动改用本机 OCR，结果可复制或直接新建摘记。
- 新增 `PdfTextExtractor` / `PdfTextNormalizer` 与单元测试，取字结果会统一段落、换行与中英文空格。

## 功能

- **书库**：2 列网格、连续滚动、右下角圆形导入按钮；长按可删除书籍；没有封面的书自动生成「一字封面」。顶部排序可在「最近阅读」与「自定义」间切换；自定义模式通过封面右上角手柄拖动排序，顺序会保存，新书追加到末尾。
- **搜索**：书库顶部搜索按钮按书名、作者、格式筛选书籍；摘记顶部搜索按钮在所有摘记中搜索标题、正文、书摘、书名、章节和收藏夹；搜索支持多个空格分隔的关键词，返回系统键会先退出搜索。
- **导入**：通过系统文件选择器导入 **EPUB / TXT / PDF / MOBI / DOCX**，也支持从文件夹批量导入。
- **阅读**：
  - 轻点页面切换沉浸 / 工具栏；
  - 字号、字体、阅读背景、深色切换；
  - 书签的添加 / 取消；
  - 长按段落可复制或直接新建摘记；
  - 锁定模式只保留返回和解锁键；锁定后再单击正文可隐藏这两个键，再点一下恢复；
  - PDF 使用系统 `PdfRenderer` 按原版式逐页展示；重排格式按段落连续滚动阅读并记录进度；
  - PDF 工具栏增加「取字」：优先读取嵌入文本，缺失或疑似乱码时自动 OCR，可复制或直接新建摘记；也可手动「OCR 重识别」。字体编码异常不影响 PDF 本身显示。
- **摘记**：标题、正文、来源摘录、所属收藏夹；左滑可置顶 / 收藏 / 删除；按置顶与时间排序。点击摘记先进入只读「阅览摘记」，底部「编辑」按钮才进入编辑页；编辑未保存时退出会二次确认。
- **彩色收藏夹**：新建、改色、删除；置顶显示在摘记页最上方，题目可展开；收藏夹内的摘记在搜索时会一并出现。
- **导出摘记**：Markdown、TXT、PDF、DOCX 四种格式，通过系统「另存为」选择位置。
- **统计**：今日目标进度、月阅读热力图、总阅读时长、日均阅读、藏书总数、已读完数量；阅读时间按阅读页会话累计。「已读完」在滚动到正文 / PDF 最后一页底部后自动记录，且完成后保持不变。
- **设置**：头像与昵称、五套主题色、深色模式、**界面语言（简体中文 / English / 日本語）**、五种阅读背景、每日目标（15–180 分钟）、导出目录、版本、CC BY-NC 4.0 协议、GitHub 链接；顶部「还原设置」经确认后恢复默认偏好，但保留书籍、摘记、收藏夹、书签和阅读统计。语言切换立即生效。
- **侧滑栏**：头像、昵称、连续阅读天数、一言和四个入口；一言请求失败时使用本地兜底文案。

## 截图

| 书库 | 搜索 |
| --- | --- |
| ![书库](docs/screenshots/library.png) | ![搜索](docs/screenshots/search.png) |

| 统计 | 设置 |
| --- | --- |
| ![统计](docs/screenshots/stats.png) | ![设置](docs/screenshots/settings.png) |

| PDF 取字 | 阅读 |
| --- | --- |
| ![PDF 取字](docs/screenshots/pdf-text.png) | ![阅读](docs/screenshots/reader.png) |

| 阅览摘记 | 编辑未保存 |
| --- | --- |
| ![阅览摘记](docs/screenshots/note-detail.png) | ![编辑未保存](docs/screenshots/note-unsaved.png) |

| 自定义排序 | 界面语言 |
| --- | --- |
| ![自定义排序](docs/screenshots/library-sort.png) | ![English Settings](docs/screenshots/settings-en.png) ![日本語 Settings](docs/screenshots/settings-ja.png) |

更多截图（深色书库、导入、沉浸阅读、深色收藏夹）在 [`docs/screenshots/`](docs/screenshots/)。

## 构建

环境：

- JDK 17 或更高（Android Studio 自带 JBR 即可）
- Android SDK：compileSdk / targetSdk **36**，minSdk **26**
- Android Gradle Plugin **9.4.1**，Compose 编译器插件 **2.2.10**
- Gradle Wrapper **9.8.2**（已随仓库提供 `gradlew` / `gradlew.bat`）
- PDF 取字：PDFBox-Android **2.0.27.0** + ML Kit 中文文字识别 **16.0.1**（bundled，离线）
- 书库拖拽排序：Reorderable **3.0.0**（Apache 2.0）

```bat
:: Windows
gradlew.bat :app:assembleDebug
```

```bash
# macOS / Linux
./gradlew :app:assembleDebug
```

生成的 APK：

```text
app/build/outputs/apk/debug/app-debug.apk
```

安装：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

首次启动会在书库放入 4 篇公版古文示例（桃花源记、陋室铭、爱莲说、记承天寺夜游），可在书库中长按删除。需要重新体验首次启动时：

```bash
adb shell pm clear com.moebook.app
```

> 路径包含中文时不要移除 `gradle.properties` 中的 `android.overridePathCheck=true`；这是 Android 构建插件对非 ASCII 工程路径的绕过检查。

推送 `v*` 标签会触发 `.github/workflows/release.yml`：在 GitHub Actions 中运行单元测试、构建 debug APK，并把 APK 与 SHA-256 校验文件发布到 GitHub Releases。

## 导入与导出

导入入口使用 SAF（`ACTION_OPEN_DOCUMENT` / `ACTION_OPEN_DOCUMENT_TREE`），书籍原文件和重排正文复制到应用私有目录，退出应用后仍可离线阅读。

| 格式 | 处理方式 | 已验证 |
| --- | --- | --- |
| TXT | UTF-8 / GB18030 自动识别后统一换行 | 是（手动导入） |
| EPUB | ZIP + XML，按 OPF spine 顺序提取 XHTML 文本，支持基础 DC 标题 / 作者 | 是（手动导入） |
| DOCX | 轻量 OOXML 解析，提取标题与段落，不做复杂样式还原 | 是（手动导入 + 导出后在 python-docx 中读回） |
| PDF | 复制原文件，`PdfRenderer` 固定版式渲染；「取字」使用 PDFBox 读取文本层，异常时用 ML Kit 中文 OCR 兜底 | 是（嵌入文本 PDF、纯图片 PDF、自动 OCR、新建摘记均验证） |
| MOBI | PalmDB / PalmDOC 解析，支持未加密的基础 MOBI | 是（Project Gutenberg 的 Alice 示例，PalmDOC 压缩） |

导出路径在设置中通过系统目录选择器配置；摘记导出支持 Markdown、TXT、PDF、DOCX。PDF / DOCX 导出文件已分别验证能生成，DOCX 可由 python-docx 打开。

### PDF 字体加密与「取字」

需要区分两种情况：

- **字体编码异常 / 子集字体 / 缺少 ToUnicode**：文件本身没有加密；字形以嵌入字体渲染，通常能正常显示。问题在于复制出来的字符可能是乱码。萌书在 PDF 阅读页提供「取字」：先读取嵌入文本；文本层为空或明显异常时自动调用本机 OCR，也可以手动点「OCR 重识别」。因此这类 PDF **能正常显示，也能取字复制或新建摘记**。
- **文件加密（打开需要密码、DRM、禁止复制）**：这不是字体编码问题。萌书不会破解密码或绕过复制权限；这类 PDF 需要用户先合法解除保护或导入可正常打开的文件。受复制限制的 PDF，取字会直接提示并拒绝绕过。

OCR 在设备本地运行，不会上传页面；OCR 结果不保证 100% 正确，取字后可在摘记里修改。

## 项目结构

```text
app/src/main/java/com/moebook/app/
├── MainActivity.kt              # 单 Activity 入口
├── MoebookViewModel.kt          # 状态、导入、阅读统计、导出
├── data/
│   ├── Models.kt                # Book / Note / Collection / Bookmark / AppSettings
│   ├── Store.kt                 # JSON 持久化（临时文件 + rename 原子替换）
│   ├── Importers.kt             # TXT / EPUB / PDF / MOBI / DOCX 解析
│   ├── Exporters.kt             # Markdown / TXT / PDF / DOCX 导出
│   ├── PdfSupport.kt            # PdfRenderer 页数 / 位图渲染
│   ├── PdfTextExtractor.kt      # PDF 文本层读取 + 本机 OCR 兜底
│   ├── PdfTextNormalizer.kt     # 取字结果换行 / 段落 / 空格归一化
│   └── SampleBooks.kt           # 首次启动示范文本
└── ui/
    ├── Theme.kt                 # 五套主题色、阅读背景、收藏夹色
    ├── Components.kt            # 顶栏、磨玻璃容器、封面等公共组件
    ├── AppRoot.kt               # 屏幕栈、抽屉、系统栏
    ├── LibraryScreen.kt
    ├── ReaderScreen.kt
    ├── NotesScreen.kt
    ├── NoteEditorScreen.kt
    ├── CollectionsScreen.kt
    ├── StatsScreen.kt
    ├── SettingsScreen.kt
    ├── ImportScreen.kt
    └── DrawerPanel.kt
```

## 数据与隐私

- 书单、摘记、收藏夹、书签、设置、每日阅读秒数保存在应用私有目录的 `files/moebook.json`。
- 导入的原始文件和解析出的文本保存在 `files/books/`、`files/books_text/`；删除应用数据即可全部清除。
- 不申请存储运行时权限；所有文件访问都通过系统文件选择器授权完成。
- PDF 取字中的 PDFBox 解析与 ML Kit OCR 都在设备本地运行，不上传 PDF 页面。
- 除侧滑栏的一言请求（`https://v1.hitokoto.cn/`）外没有网络请求；一言请求失败会自动使用本地文案。
- 阅读时间只在阅读页处于前台时累计，不统计后台时间。

## 测试记录

在 Android 16（API 36）模拟器和 Android 13 真机上手动验证了：

- 清空数据后的首次启动、四本示范书、书库两列布局与滚动；
- TXT / DOCX / EPUB / PDF / MOBI 五种文件导入（MOBI 使用 Project Gutenberg 的 Alice 示例）；
- 重排阅读、PDF 两页渲染、轻点切换工具栏、锁定 / 解锁、字体与阅读背景设置弹层、添加书签、长按段落摘录并进入新建摘记；
- **从摘记 / 设置 / 统计页面按系统返回键回到书库**（模拟器与真机）；
- 顶部操作：书库搜索按钮按格式筛选出 2 本 PDF；摘记搜索按书摘内容命中 1 条；搜索状态在进入编辑页并返回后保持；统计页无顶部操作按钮；设置页顶部显示「还原设置」；
- 设置「还原设置」确认弹窗：将主题、深色、阅读背景 / 字体、目标、昵称等改为非默认值后还原，全部恢复默认；6 本书、3 条摘记、1 个收藏夹仍在；
- PDF「取字」：带文本层的 PDF 直接读出嵌入文本；纯图片中文 PDF 自动转为 OCR 文本；将取字结果直接新建摘记；
- 新建摘记并保存、左滑露出操作、把摘记归入新建的收藏夹并展开查看；
- 摘记导出为 Markdown / PDF / DOCX，并读回 Markdown、DOCX 校验内容；
- 切换深色模式后的书库、摘记、收藏夹、阅读工具栏配色；
- 统计页的今日目标进度、月热力图和四张统计卡片；
- 书库长按删除确认与关联数据清理（真机）；
- **1.3.0 回归（Android 16 模拟器）**：
  - 正文在切换工具栏前后首行位置不变，锁定后单击正文可隐藏返回 / 解锁键，再次单击可恢复；
  - 读完一本短书后「已读完」从 0 增加到 2，之后打开另一本短书增加到 3；
  - 点击摘记进入「阅览摘记」而非直接编辑；底部「编辑」进入编辑页；修改后保存返回并显示更新；
  - 编辑后未保存按返回弹出「内容未保存」提示；选择退出后正文恢复原内容；
  - `BookFinishedTest` 与 `PdfTextNormalizerTest` 等共 13 项单元测试通过。
- **1.4.0 回归（Android 16 模拟器）**：
  - 书库「最近阅读」按最近打开时间排序；打开一本书后位置前移；
  - 切换到「自定义」后显示拖拽手柄，拖动第一本书到第三格后顺序实际变化，并在重启后保留；切回「最近阅读」也正常；
  - 设置页三语切换：中文 → English → 日本語 即时生效；书库、设置、阅读工具栏、摘记、统计、导入页、摘记详情 / 编辑页、未保存确认与还原设置弹窗均检查过；
  - 复核 `LibraryOrderTest`、`LocalizationTest` 与既有测试，13 项全部通过。

本仓库目前以**手动端到端验证**为主，尚未加入 instrumentation / UI 自动化测试；收藏夹删除、头像选择、导出目录选择等分支尚未逐项手动回归。OCR 识别率会随扫描质量、字体和分辨率变化；测试样例中部分形近字需要手动修正。

## 本地化与排序实现

- 界面源语言为中文，文案通过 `com.moebook.app.i18n` 的 `tr("中文")` / `trf("模板 %1$s", arg)` 查询；英文与日文词条集中在 `AppStrings.kt`，缺失时回退中文。
- 切换语言只更新 `Loc.language`（Compose state），界面即时刷新；选择的语言保存在 `AppSettings.language`，不需要系统级重启。
- 书库排序模式与自定义顺序保存在 `moebook.json` 的 `librarySortMode` / `libraryOrder`；排序函数与回退策略在 `data/LibraryOrder.kt`，并有 JVM 单测。

## 已知限制

- 书库封面当前只使用生成式「一字封面」，不会从 EPUB / PDF 中提取真实封面。
- 自定义排序模式没有单独的「恢复默认顺序」按钮：切回「最近阅读」即可按时间查看；再次切回「自定义」会恢复保存的拖拽顺序。新增书籍追加到自定义顺序末尾。
- 「磨玻璃」使用半透明表面与叠加渐变实现，没有引入 RenderEffect / Haze 类真实背景模糊；后续可在 `TopBar`、阅读工具栏、抽屉和弹层替换为系统模糊。
- 重排阅读目前是**连续滚动**（`LazyColumn`），不是按页分栏；进度按首个可见段落估算。PDF 保持固定版式。
- 「已读完」在最后一段 / 最后一页底部可见并停留约 0.7 秒后自动记录，没有手动标记入口。已完成状态会保持，重读中间不会取消；升级前旧数据只有进度达到 100% 的书籍会自动迁移为已读完，其余需要再次读到末尾。
- 阅读时长按阅读页前台会话累计；不会在后台或仅打开书库时继续计时。
- 正文长按目前按**段落**摘录，不是逐字选区；复制的是整段文字。
- 书签提供添加 / 取消和图标状态，但没有单独的「书签列表」页面。
- PDF「取字」对带 ToUnicode 的文本层最准确；缺失或异常的文本层会走 OCR。OCR 与 PDF 文本层都可能把标题、段落边界合并或把形近字认错，结果可在摘记里修改；无法打开（需要密码或文件已损坏）的 PDF 也无法取字。
- **PDF 文件加密（密码 / DRM）不会被破解**；需要打开密码、受限复制或 DRM 的 PDF 目前不能通过本应用自动解除保护。受复制权限限制的 PDF 会拒绝取字。
- OCR 模型随 APK 打包（离线、无需 Google 服务），首次使用需要加载模型，首次可能多等十几秒到几十秒；调试 APK 体积因此从约 18 MB 增至约 73 MB。正式分发前建议使用 App Bundle / ABI 分包并启用 R8。
- MOBI 仅覆盖未加密的 PalmDOC 压缩；HUFF/CDIC、DRM、Kindle KF8/AZW3 会提示失败或降级为导入失败。MOBI 元数据标题暂取自文件名。
- DOCX 导出是轻量 OOXML（标题、来源、正文、空段落），不包含 Word 样式、页眉页脚或图片。
- 头像选择和导出目录选择接入了系统文件选择器，但本机没有做完整的端到端手动验证。
- 界面语言由应用内的 `AppStrings` 词典切换；示例古文、用户导入的书籍正文、书名、摘记标题 / 正文和收藏夹名等内容属于用户数据，不会跟着界面翻译。日期样式等少量文案使用英文 / 日文内置格式。
- 没有云同步、账号、听书或书源抓取；这些不在首版设计范围内。
- 书籍搜索只匹配书名、作者和格式，不搜索 EPUB / TXT 正文；摘记搜索匹配标题、正文、书摘、书名、章节和收藏夹名称，不做拼音或模糊纠错。
- 「还原设置」只恢复偏好设置，不会清空书籍、摘记、收藏夹、书签或阅读统计；这不是恢复出厂的数据清理入口。
- APK 是 **debug 签名**，可直接安装测试；上架或分发前需要配置正式签名和 release 构建。
- 存储使用 JSON 文件而不是设计建议中的 Room / DataStore；首版规模下足够，书籍和摘记数量变大后建议迁移到 Room 并补充数据库迁移测试。

## 反馈与贡献

欢迎在 [Issues](https://github.com/Flanchan-Tech/Moebook/issues) 报告问题、提出建议或分享使用体验。

## 许可

应用以 **CC BY-NC 4.0** 协议发布（署名—非商业性使用）。详见 [`LICENSE`](LICENSE)。

- 示范古文为公版文本。
- 设计稿使用 Noto Serif SC（SIL OFL 1.1）；Android 应用本身使用系统衬线 / 无衬线字体，不打包字体文件。
- 设计稿中的头像、昵称与书单是示例内容；本仓库默认昵称为「晚风」。
- 书库拖拽排序使用 [Calvin-LL/Reorderable](https://github.com/Calvin-LL/Reorderable) 3.0.0，Apache License 2.0。
