package com.moebook.app.data

import com.moebook.app.i18n.tr
import com.moebook.app.i18n.trf

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object NoteExporter {
    private val timeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun build(
        format: AppFormat,
        notes: List<Note>,
        collections: List<Collection>,
    ): ByteArray {
        val sections = sections(notes, collections)
        return when (format) {
            AppFormat.MARKDOWN -> markdown(sections).toByteArray(Charsets.UTF_8)
            AppFormat.TXT -> txt(sections).toByteArray(Charsets.UTF_8)
            AppFormat.PDF -> pdf(sections)
            AppFormat.DOCX -> docx(sections)
        }
    }

    fun suggestedName(format: AppFormat): String {
        val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm").format(java.time.LocalDateTime.now())
        return "moebook-notes-$stamp.${format.extension}"
    }

    private fun sections(notes: List<Note>, collections: List<Collection>): List<Pair<String, List<Note>>> {
        fun ordered(list: List<Note>) = list.sortedWith(
            compareByDescending<Note> { it.pinned }.thenByDescending { it.createdAt },
        )
        val out = ArrayList<Pair<String, List<Note>>>()
        for (c in collections.sortedBy { it.createdAt }) {
            val list = ordered(notes.filter { it.collectionId == c.id })
            if (list.isNotEmpty()) out.add(c.name to list)
        }
        val uncollected = ordered(notes.filter { it.collectionId == null })
        if (uncollected.isNotEmpty()) out.add(tr("未收藏摘记") to uncollected)
        return out
    }

    private fun timeOf(note: Note): String =
        Instant.ofEpochMilli(note.createdAt).atZone(ZoneId.systemDefault()).format(timeFormatter)

    private fun sourceOf(note: Note): String {
        val book = note.bookTitle?.takeIf { it.isNotBlank() } ?: return tr("来源：未关联书籍")
        val chapter = note.chapter?.takeIf { it.isNotBlank() }
        return if (chapter != null) {
            trf("来源：《%1\$s》· %2\$s", book, chapter)
        } else {
            trf("来源：《%1\$s》", book)
        }
    }

    private fun markdown(sections: List<Pair<String, List<Note>>>): String {
        val sb = StringBuilder()
        sb.append(tr("# 萌书-Moebook 摘记\n\n"))
        if (sections.isEmpty()) {
            sb.append(tr("还没有摘记。\n"))
            return sb.toString()
        }
        for ((heading, notes) in sections) {
            sb.append("## ").append(heading).append("\n\n")
            for (note in notes) {
                sb.append("### ").append(note.title.ifBlank { tr("未命名摘记") })
                if (note.pinned) sb.append(tr(" · 置顶"))
                sb.append("\n\n")
                sb.append(tr("- 创建时间：")).append(timeOf(note)).append("\n")
                sb.append("- ").append(sourceOf(note)).append("\n\n")
                note.quote?.takeIf { it.isNotBlank() }?.let { q ->
                    q.lines().forEach { sb.append("> ").append(it).append("\n") }
                    sb.append("\n")
                }
                if (note.content.isNotBlank()) {
                    sb.append(note.content.trim()).append("\n\n")
                }
                sb.append("---\n\n")
            }
        }
        return sb.toString().trim() + "\n"
    }

    private fun txt(sections: List<Pair<String, List<Note>>>): String {
        val sb = StringBuilder()
        sb.append(tr("萌书-Moebook 摘记\n"))
        sb.append("=================\n\n")
        if (sections.isEmpty()) {
            sb.append(tr("还没有摘记。\n"))
            return sb.toString()
        }
        for ((heading, notes) in sections) {
            sb.append("【").append(heading).append("】\n\n")
            for (note in notes) {
                sb.append("· ").append(note.title.ifBlank { tr("未命名摘记") })
                if (note.pinned) sb.append(tr("（置顶）"))
                sb.append("\n")
                sb.append(tr("创建时间：")).append(timeOf(note)).append("\n")
                sb.append(sourceOf(note)).append("\n")
                note.quote?.takeIf { it.isNotBlank() }?.let {
                    sb.append("\n“").append(it.trim()).append("”\n")
                }
                if (note.content.isNotBlank()) {
                    sb.append("\n").append(note.content.trim()).append("\n")
                }
                sb.append("\n")
            }
            sb.append("--------------------------------\n\n")
        }
        return sb.toString().trim() + "\n"
    }

    // ── PDF：A4，正文自动换行、按页绘制 ────────────────────────────
    private data class Line(val text: String, val paint: Paint, val leading: Float)

    private fun pdf(sections: List<Pair<String, List<Note>>>): ByteArray {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 48f
        val maxWidth = pageWidth - margin * 2
        val titlePaint = textPaint(22f, bold = true)
        val h1Paint = textPaint(15f, bold = true)
        val h2Paint = textPaint(12f, bold = true)
        val metaPaint = textPaint(10f)
        val bodyPaint = textPaint(11f)
        val quotePaint = textPaint(11f).apply {
            color = 0xFF4A463F.toInt()
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val lines = ArrayList<Line>()
        lines.add(Line(tr("萌书-Moebook 摘记"), titlePaint, titlePaint.lineHeight() * 1.4f))
        lines.add(Line("", bodyPaint, 8f))
        if (sections.isEmpty()) {
            lines.add(Line(tr("还没有摘记。"), bodyPaint, bodyPaint.lineHeight() * 1.6f))
        } else {
            for ((heading, notes) in sections) {
                lines.add(Line(heading, h1Paint, h1Paint.lineHeight() * 1.5f))
                for (note in notes) {
                    lines.add(Line(note.title.ifBlank { tr("未命名摘记") } + if (note.pinned) tr(" · 置顶") else "", h2Paint, h2Paint.lineHeight() * 1.5f))
                    lines.add(Line("${timeOf(note)}  ·  ${sourceOf(note)}", metaPaint, metaPaint.lineHeight() * 1.5f))
                    note.quote?.takeIf { it.isNotBlank() }?.let { quote ->
                        quote.split('\n').forEach { wrap(it, quotePaint, maxWidth).forEach { l -> lines.add(Line("“$l”", quotePaint, quotePaint.lineHeight() * 1.6f)) } }
                    }
                    if (note.content.isNotBlank()) {
                        note.content.split('\n').forEach { p ->
                            if (p.isBlank()) lines.add(Line("", bodyPaint, bodyPaint.lineHeight() * 0.7f))
                            else wrap(p, bodyPaint, maxWidth).forEach { l -> lines.add(Line(l, bodyPaint, bodyPaint.lineHeight() * 1.6f)) }
                        }
                    }
                    lines.add(Line("", bodyPaint, 8f))
                }
            }
        }
        val pdf = PdfDocument()
        var pageNumber = 1
        var page: PdfDocument.Page? = null
        var canvas: android.graphics.Canvas? = null
        var y = margin
        val bottom = pageHeight - margin

        fun newPage() {
            page?.let { pdf.finishPage(it) }
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber++).create())
            canvas = page?.canvas
            y = margin
        }
        try {
            newPage()
            for (line in lines) {
                if (y + line.leading > bottom) newPage()
                if (line.text.isNotEmpty()) {
                    canvas?.drawText(line.text, margin, y + line.paint.textSize, line.paint)
                }
                y += line.leading
            }
            page?.let { pdf.finishPage(it) }
            val out = ByteArrayOutputStream()
            pdf.writeTo(out)
            return out.toByteArray()
        } finally {
            pdf.close()
        }
    }

    private fun textPaint(size: Float, bold: Boolean = false): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF25231E.toInt()
        textSize = size
        typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun Paint.lineHeight(): Float {
        val fm = fontMetrics
        return fm.descent - fm.ascent
    }

    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return listOf("")
        val out = ArrayList<String>()
        var remaining = text
        while (remaining.isNotEmpty()) {
            val count = paint.breakText(remaining, true, maxWidth, null).coerceAtLeast(1)
            out.add(remaining.substring(0, count))
            remaining = remaining.substring(count)
        }
        return out
    }

    // ── DOCX：轻量 OOXML，避免引入重量级 Office 依赖 ─────────────
    private fun docx(sections: List<Pair<String, List<Note>>>): ByteArray {
        val body = StringBuilder()
        fun para(text: String, bold: Boolean = false, style: String? = null) {
            body.append("<w:p>")
            if (style != null) body.append("<w:pPr><w:pStyle w:val=\"").append(style).append("\"/></w:pPr>")
            body.append("<w:r>")
            if (bold) body.append("<w:rPr><w:b/></w:rPr>")
            body.append("<w:t xml:space=\"preserve\">").append(escapeXml(text)).append("</w:t></w:r></w:p>")
        }
        para(tr("萌书-Moebook 摘记"), bold = true, style = "Title")
        if (sections.isEmpty()) {
            para(tr("还没有摘记。"))
        } else {
            for ((heading, notes) in sections) {
                para(heading, bold = true, style = "Heading1")
                for (note in notes) {
                    para(note.title.ifBlank { tr("未命名摘记") } + if (note.pinned) tr(" · 置顶") else "", bold = true, style = "Heading2")
                    para("${timeOf(note)}  ·  ${sourceOf(note)}")
                    note.quote?.takeIf { it.isNotBlank() }?.let { para("“${it.trim()}”") }
                    if (note.content.isNotBlank()) {
                        note.content.trim().split('\n').forEach { para(it) }
                    }
                    para("")
                }
            }
        }
        val document = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>$body<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1440" w:right="1440" w:bottom="1440" w:left="1440"/></w:sectPr></w:body>
            </w:document>
        """.trimIndent()
        val contentTypes = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
              <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
              <Default Extension="xml" ContentType="application/xml"/>
              <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
              <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
            </Types>
        """.trimIndent()
        val rels = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
            </Relationships>
        """.trimIndent()
        val styles = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/></w:style>
              <w:style w:type="paragraph" w:styleId="Title"><w:name w:val="Title"/><w:basedOn w:val="Normal"/><w:rPr><w:b/><w:sz w:val="44"/></w:rPr></w:style>
              <w:style w:type="paragraph" w:styleId="Heading1"><w:name w:val="heading 1"/><w:basedOn w:val="Normal"/><w:rPr><w:b/><w:sz w:val="30"/></w:rPr></w:style>
              <w:style w:type="paragraph" w:styleId="Heading2"><w:name w:val="heading 2"/><w:basedOn w:val="Normal"/><w:rPr><w:b/><w:sz w:val="24"/></w:rPr></w:style>
            </w:styles>
        """.trimIndent()
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun put(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            put("[Content_Types].xml", contentTypes)
            put("_rels/.rels", rels)
            put("word/document.xml", document)
            put("word/styles.xml", styles)
        }
        return out.toByteArray()
    }

    private fun escapeXml(s: String): String = buildString(s.length) {
        for (c in s) {
            when (c) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(c)
            }
        }
    }
}
