package com.moebook.app.data

/**
 * Turns the line-oriented output of PDF text extractors / OCR engines into
 * note-friendly text. Soft-wrapped lines are joined, blank lines become
 * paragraphs, and CJK text is not polluted with spaces that came from PDF
 * positioning.
 */
object PdfTextNormalizer {
    private val horizontalSpace = Regex("[\\t\\u00A0\\u1680\\u2000-\\u200A\\u202F\\u205F\\u3000]+")
    private val invisible = Regex("[\\u200B-\\u200D\\u2060\\uFEFF]")
    private val listStart = Regex("""^([•·▪◦●○]|[一二三四五六七八九十]+、|（?[0-9]{1,3}[）.、]|[①-⑳])""")
    private val spacesBetweenCjk = Regex("(?<=[\\u3400-\\u9FFF])[ \\t\\u00A0]+(?=[\\u3400-\\u9FFF])")
    private val spaceBeforeCjkPunctuation = Regex("[ \\t\\u00A0]+([，。！？；：、）》】」』”’])")
    private val spaceAfterCjkPunctuation = Regex("([，。！？；：、）》】」』”’])[ \\t\\u00A0]+")
    private const val sentenceEnd = "。！？!?….:："
    private const val closingMarks = "”’」』）》】）\"'"

    fun normalize(raw: String): String {
        if (raw.isBlank()) return ""
        val cleaned = raw
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace("\u00AD", "")
            .replace(invisible, "")
            .replace(horizontalSpace, " ")
        val blocks = mutableListOf<String>()
        val lines = cleaned.split('\n').map { it.trim() }
        var block = mutableListOf<String>()
        fun flush() {
            if (block.isNotEmpty()) {
                val text = joinBlock(block)
                if (text.isNotBlank()) blocks.add(text)
                block = mutableListOf()
            }
        }
        for (line in lines) {
            if (line.isBlank()) {
                flush()
            } else {
                block.add(line)
            }
        }
        flush()
        return blocks.joinToString("\n\n")
            .replace(spacesBetweenCjk, "")
            .replace(spaceBeforeCjkPunctuation, "$1")
            .replace(spaceAfterCjkPunctuation, "$1")
            .trim()
    }

    private fun joinBlock(lines: List<String>): String {
        val out = StringBuilder()
        for (line in lines) {
            if (out.isEmpty()) {
                out.append(line)
                continue
            }
            val previousLine = out.toString().substringAfterLast('\n')
            if (endsSentence(previousLine) || listStart.containsMatchIn(line) || looksLikeHeading(previousLine, line)) {
                out.append('\n').append(line)
                continue
            }
            if (previousLine.endsWith("-") && line.firstOrNull()?.isLowerCase() == true) {
                out.setLength(out.length - 1)
                out.append(line)
                continue
            }
            val left = out.last()
            val right = line.first()
            if (isCjk(left) && isCjk(right)) {
                out.append(line)
            } else {
                out.append(' ').append(line)
            }
        }
        return out.toString()
    }

    private fun looksLikeHeading(line: String, next: String): Boolean {
        val compact = line.replace(Regex("\\s+"), "")
        if (compact.length !in 1..16) return false
        if (endsSentence(line) || line.endsWith("-")) return false
        if (listStart.containsMatchIn(line) || listStart.containsMatchIn(next)) return false
        return next.length >= 30 && next.length > compact.length * 2
    }

    private fun endsSentence(line: String): Boolean {
        var end = line.length - 1
        while (end >= 0 && line[end] in closingMarks) end--
        if (end < 0) return false
        return line[end] in sentenceEnd
    }

    private fun isCjk(c: Char): Boolean = when (c) {
        in '\u3400'..'\u4DBF', in '\u4E00'..'\u9FFF', in '\uF900'..'\uFAFF' -> true
        else -> false
    }
}
