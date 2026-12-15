package com.moebook.app.data

import com.moebook.app.i18n.tr
import com.moebook.app.i18n.trf

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.text.Html
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

data class ImportedBook(
    val title: String,
    val author: String,
    val format: String,
    val originalPath: String,
    val text: String?,
    val coverSeed: Int,
)

object BookImporter {
    private val supported = setOf("epub", "txt", "pdf", "mobi", "docx")

    private data class ParsedText(
        val text: String,
        val title: String? = null,
        val author: String? = null,
    )

    fun import(context: Context, uri: Uri, bookId: String): ImportedBook {
        val resolver = context.contentResolver
        val displayName = queryDisplayName(context, uri).ifBlank { tr("未命名书籍") }
        val mime = resolver.getType(uri).orEmpty()
        val ext = resolveExtension(displayName, mime)
        val format = when (ext) {
            "epub" -> "EPUB"
            "txt" -> "TXT"
            "pdf" -> "PDF"
            "mobi" -> "MOBI"
            "docx" -> "DOCX"
            else -> throw IllegalArgumentException(
                trf("暂不支持 .%1\$s 文件，目前支持 EPUB、TXT、PDF、MOBI、DOCX", ext),
            )
        }
        val baseTitle = displayName.substringBeforeLast('.').trim().ifEmpty { tr("未命名书籍") }
        val booksDir = File(context.filesDir, "books").apply { mkdirs() }
        val target = File(booksDir, "$bookId.$ext")
        resolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException(tr("无法读取所选文件"))
        if (target.length() == 0L) throw IllegalStateException(tr("文件为空，未导入"))

        if (format == "PDF") {
            return ImportedBook(
                title = baseTitle,
                author = tr("未知作者"),
                format = format,
                originalPath = target.absolutePath,
                text = null,
                coverSeed = baseTitle.hashCode() and 0x7fffffff,
            )
        }

        val parsed = when (format) {
            "TXT" -> ParsedText(decodeBytes(target.readBytes()))
            "EPUB" -> parseEpub(target)
            "DOCX" -> parseDocx(target)
            "MOBI" -> parseMobi(target)
            else -> throw IllegalArgumentException(trf("暂不支持 %1\$s", format))
        }
        val cleaned = cleanText(parsed.text)
        if (cleaned.isBlank()) {
            throw IllegalStateException(tr("无法从该文件提取出正文；加密或图片型文档暂不支持导入"))
        }
        val title = parsed.title?.takeIf { it.isNotBlank() } ?: baseTitle
        val author = parsed.author?.takeIf { it.isNotBlank() } ?: tr("未知作者")
        return ImportedBook(
            title = title.trim(),
            author = author.trim(),
            format = format,
            originalPath = target.absolutePath,
            text = cleaned,
            coverSeed = title.hashCode() and 0x7fffffff,
        )
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0).orEmpty() else ""
            }.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun resolveExtension(name: String, mime: String): String {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext in supported) return ext
        return when (mime.lowercase(Locale.ROOT)) {
            "application/epub+zip" -> "epub"
            "text/plain" -> "txt"
            "application/pdf" -> "pdf"
            "application/x-mobipocket-ebook", "application/vnd.amazon.mobi8-ebook" -> "mobi"
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "docx"
            else -> ext
        }
    }

    private fun decodeBytes(bytes: ByteArray): String {
        if (bytes.size >= 2) {
            if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
                return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            }
            if (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
                return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
            }
        }
        return try {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: Exception) {
            String(bytes, Charset.forName("GB18030"))
        }
    }

    private fun parseEpub(file: File): ParsedText {
        ZipFile(file).use { zip ->
            val entries = zip.entries().toList()
            var title: String? = null
            var author: String? = null
            var spineOrder: List<String> = emptyList()
            val opf = entries.firstOrNull { it.name.lowercase().endsWith(".opf") }
            if (opf != null) {
                val xml = zip.getInputStream(opf).readBytes().toString(Charsets.UTF_8)
                title = Regex("<dc:title[^>]*>(.*?)</dc:title>", RegexOption.DOT_MATCHES_ALL)
                    .find(xml)?.groupValues?.get(1)?.let { Html.fromHtml(it, Html.FROM_HTML_MODE_LEGACY).toString() }?.trim()
                author = Regex("<dc:creator[^>]*>(.*?)</dc:creator>", RegexOption.DOT_MATCHES_ALL)
                    .find(xml)?.groupValues?.get(1)?.let { Html.fromHtml(it, Html.FROM_HTML_MODE_LEGACY).toString() }?.trim()
                val manifest = HashMap<String, String>()
                Regex("<item\\b[^>]*>", RegexOption.DOT_MATCHES_ALL).findAll(xml).forEach { m ->
                    val tag = m.value
                    val id = attrValue(tag, "id")
                    val href = attrValue(tag, "href")
                    if (id != null && href != null) manifest[id] = href
                }
                val base = opf.name.substringBeforeLast('/', "")
                val rawSpine = Regex("<itemref\\b[^>]*>", RegexOption.DOT_MATCHES_ALL).findAll(xml)
                    .mapNotNull { attrValue(it.value, "idref") }
                    .toList()
                spineOrder = rawSpine.mapNotNull { id ->
                    val href = manifest[id] ?: return@mapNotNull null
                    val decoded = runCatching { java.net.URLDecoder.decode(href, "UTF-8") }
                        .getOrDefault(href)
                        .substringBefore('#')
                    if (base.isBlank()) decoded else "$base/$decoded"
                }
            }
            val htmlEntries = entries.filter { e ->
                val n = e.name.lowercase()
                n.endsWith(".xhtml") || n.endsWith(".html") || n.endsWith(".htm")
            }.sortedBy { it.name }
            val ordered = ArrayList<ZipEntry>()
            for (path in spineOrder) {
                zip.getEntry(path)?.let { ordered.add(it) }
            }
            if (ordered.isEmpty()) ordered.addAll(htmlEntries)
            val sb = StringBuilder()
            for (entry in ordered) {
                if (entry.isDirectory) continue
                val html = entry.name.lowercase()
                if (html.contains("/nav") || html.endsWith("toc.xhtml")) continue
                val raw = zip.getInputStream(entry).readBytes().toString(Charsets.UTF_8)
                val text = Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY).toString().trim()
                if (text.isNotBlank()) {
                    sb.append(text)
                    sb.append("\n\n")
                }
            }
            return ParsedText(sb.toString(), title, author)
        }
    }

    private fun parseDocx(file: File): ParsedText {
        ZipFile(file).use { zip ->
            val entry = zip.getEntry("word/document.xml")
                ?: throw IllegalStateException(tr("DOCX 中找不到 word/document.xml"))
            val xml = zip.getInputStream(entry).readBytes().toString(Charsets.UTF_8)
            val paragraphs = Regex("<w:p(?:\\s[^>]*)?>(.*?)</w:p>", RegexOption.DOT_MATCHES_ALL)
                .findAll(xml)
                .map { match ->
                    Regex("<w:t(?:\\s[^>]*)?>(.*?)</w:t>", RegexOption.DOT_MATCHES_ALL)
                        .findAll(match.groupValues[1])
                        .joinToString("") { unescapeXml(it.groupValues[1]) }
                }
                .filter { it.isNotBlank() }
                .toList()
            return ParsedText(paragraphs.joinToString("\n\n"))
        }
    }

    private fun parseMobi(file: File): ParsedText {
        val bytes = file.readBytes()
        if (bytes.size < 86) throw IllegalStateException(tr("MOBI 文件不完整"))
        val numRecords = readUShort(bytes, 76)
        if (numRecords < 2) throw IllegalStateException(tr("MOBI 记录数量不足"))
        if (78 + numRecords * 8 > bytes.size) throw IllegalStateException(tr("MOBI 记录表损坏"))
        val offsets = IntArray(numRecords)
        for (i in 0 until numRecords) {
            offsets[i] = readInt(bytes, 78 + i * 8)
            if (offsets[i] < 0 || offsets[i] >= bytes.size) throw IllegalStateException(tr("MOBI 记录偏移异常"))
        }
        val rec0 = offsets[0]
        if (rec0 + 16 > bytes.size) throw IllegalStateException(tr("MOBI 头损坏"))
        val compression = readUShort(bytes, rec0)
        val textLength = readInt(bytes, rec0 + 4)
        val textRecordCount = readUShort(bytes, rec0 + 8)
        val encryption = readUShort(bytes, rec0 + 12)
        if (encryption != 0) throw IllegalStateException(tr("加密的 MOBI / AZW 暂不支持"))
        if (compression != 1 && compression != 2) {
            throw IllegalStateException(tr("该 MOBI 使用 HUFF/CDIC 压缩，请在导入前转换为 EPUB"))
        }
        if (textLength <= 0) throw IllegalStateException(tr("MOBI 中没有可读取的文本"))
        val out = ByteArrayOutputStream(textLength.coerceAtLeast(1024))
        val count = minOf(textRecordCount, numRecords - 1)
        for (i in 1..count) {
            val start = offsets[i]
            val end = if (i + 1 < numRecords) offsets[i + 1] else bytes.size
            if (end <= start) continue
            val chunk = bytes.copyOfRange(start, end)
            if (compression == 1) {
                out.write(chunk)
            } else {
                out.write(decompressPalmDoc(chunk))
            }
        }
        var textBytes = out.toByteArray()
        if (textLength in 1..textBytes.size) textBytes = textBytes.copyOf(textLength)
        val raw = decodeBytes(textBytes)
        val text = Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY).toString()
        return ParsedText(text)
    }

    private fun decompressPalmDoc(data: ByteArray): ByteArray {
        var buf = ByteArray(maxOf(1024, data.size * 4))
        var size = 0
        var i = 0
        fun ensure(extra: Int) {
            if (size + extra > buf.size) {
                buf = buf.copyOf(maxOf(buf.size * 2, size + extra))
            }
        }
        while (i < data.size) {
            val c = data[i++].toInt() and 0xFF
            when {
                c == 0 -> {
                    ensure(1)
                    buf[size++] = 0
                }
                c in 1..8 -> {
                    ensure(c)
                    repeat(c) {
                        if (i < data.size) buf[size++] = data[i++]
                    }
                }
                c in 9..0x7F -> {
                    ensure(1)
                    buf[size++] = c.toByte()
                }
                c in 0x80..0xBF -> {
                    if (i >= data.size) break
                    val pair = (c shl 8) or (data[i++].toInt() and 0xFF)
                    val distance = (pair shr 3) and 0x7FF
                    val length = (pair and 0x07) + 3
                    if (distance <= 0 || distance > size) continue
                    ensure(length)
                    var src = size - distance
                    repeat(length) {
                        buf[size++] = buf[src++]
                    }
                }
                else -> {
                    ensure(2)
                    buf[size++] = ' '.code.toByte()
                    buf[size++] = (c xor 0x80).toByte()
                }
            }
        }
        return buf.copyOf(size)
    }

    private fun readUShort(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)

    private fun readInt(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)

    private fun unescapeXml(s: String): String = s
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")

    private fun attrValue(tag: String, name: String): String? =
        Regex("""\b${Regex.escape(name)}\s*=\s*["']([^"']*)["']""").find(tag)?.groupValues?.get(1)

    private fun cleanText(input: String): String = input
        .replace('\r', '\n')
        .replace(Regex("[ \\t\\u00A0]+"), " ")
        .replace(Regex(" *\\n *"), "\n")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()

    private fun <T> java.util.Enumeration<T>.toList(): List<T> {
        val out = ArrayList<T>()
        while (hasMoreElements()) out.add(nextElement())
        return out
    }
}
