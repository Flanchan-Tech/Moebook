package com.moebook.app.data

import com.moebook.app.i18n.tr

import android.content.Context
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException

enum class PdfTextSource { EMBEDDED, OCR }

data class PdfPageText(
    val text: String,
    val source: PdfTextSource,
    val warning: String? = null,
)

sealed interface PdfTextOutcome {
    data class Success(val page: PdfPageText) : PdfTextOutcome
    data class Failure(val message: String) : PdfTextOutcome
}

/**
 * Copies text out of a PDF page so it can be pasted into notes.
 *
 * The embedded text layer is preferred because it is exact. If the text is
 * empty / obviously garbled (common with subset fonts that have broken or
 * missing ToUnicode maps), an on-device OCR pass is used instead. A user can
 * also force OCR from the result sheet.
 *
 * This class only handles PDFs that the PDF parser is allowed to extract
 * content from. It does not crack passwords or remove copy-protection flags.
 */
object PdfTextExtractor {
    private const val OCR_WIDTH_PX = 2400
    private const val OCR_TIMEOUT_MS = 60_000L

    @Volatile
    private var pdfBoxReady = false

    suspend fun extractPage(
        context: Context,
        file: File,
        pageIndex: Int,
        forceOcr: Boolean = false,
    ): PdfTextOutcome = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext PdfTextOutcome.Failure(tr("PDF 文件不存在"))
        if (pageIndex < 0) return@withContext PdfTextOutcome.Failure(tr("页码无效"))

        if (!pdfBoxReady) {
            synchronized(this@PdfTextExtractor) {
                if (!pdfBoxReady) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    pdfBoxReady = true
                }
            }
        }

        var document: PDDocument? = null
        var embedded: String? = null
        var loadFailed = false
        var autoOcrReason: String? = null

        try {
            val loaded = runCatching { PDDocument.load(file) }
            val passwordFailure = loaded.exceptionOrNull() is InvalidPasswordException
            document = loaded.getOrNull()
            if (document == null) {
                if (passwordFailure) {
                    return@withContext PdfTextOutcome.Failure(
                        tr("该 PDF 受密码保护；本应用不会自动破解，请先导入未加密或已知密码解除限制的副本。")
                    )
                }
                loadFailed = true
            } else {
                if (pageIndex !in 0 until document.numberOfPages) {
                    return@withContext PdfTextOutcome.Failure(tr("页码超出 PDF 范围"))
                }
                val canExtract = runCatching {
                    document.currentAccessPermission?.canExtractContent() != false
                }.getOrDefault(true)
                if (!canExtract) {
                    return@withContext PdfTextOutcome.Failure(
                        tr("该 PDF 的文件权限禁止复制文本；为尊重文件权限，萌书不会绕过这个限制。")
                    )
                }
                if (!forceOcr && !loadFailed) {
                    embedded = runCatching { extractEmbedded(document, pageIndex) }.getOrNull()
                    if (embedded.isNullOrBlank()) {
                        autoOcrReason = tr("文本层为空，已自动改用 OCR。")
                    } else if (looksUnreadable(embedded)) {
                        autoOcrReason = tr("文本层疑似编码异常，已自动改用 OCR。")
                    } else {
                        return@withContext PdfTextOutcome.Success(
                            PdfPageText(
                                text = PdfTextNormalizer.normalize(embedded),
                                source = PdfTextSource.EMBEDDED,
                            )
                        )
                    }
                }
            }
        } catch (c: CancellationException) {
            throw c
        } catch (_: IOException) {
            loadFailed = true
        } finally {
            runCatching { document?.close() }
        }

        val ocr = try {
            ocrPage(file, pageIndex)
        } catch (c: CancellationException) {
            throw c
        } catch (_: Exception) {
            ""
        }
        if (ocr.isNotBlank()) {
            return@withContext PdfTextOutcome.Success(
                PdfPageText(
                    text = PdfTextNormalizer.normalize(ocr),
                    source = PdfTextSource.OCR,
                    warning = when {
                        forceOcr -> null
                        loadFailed -> tr("PDF 文本层不可读取，已自动改用 OCR。")
                        else -> autoOcrReason
                    },
                )
            )
        }

        if (!embedded.isNullOrBlank()) {
            return@withContext PdfTextOutcome.Success(
                PdfPageText(
                    text = PdfTextNormalizer.normalize(embedded),
                    source = PdfTextSource.EMBEDDED,
                    warning = tr("OCR 不可用，已回退到嵌入文本；如果复制结果乱码，请稍后重试 OCR。"),
                )
            )
        }

        PdfTextOutcome.Failure(
            if (forceOcr) tr("未能识别这一页的文字。可能是图片太模糊，或 PDF 无法打开。")
            else tr("这一页没有可取出的文字；OCR 也未能识别。")
        )
    }

    private fun extractEmbedded(document: PDDocument, pageIndex: Int): String {
        val stripper = PDFTextStripper().apply {
            sortByPosition = true
            startPage = pageIndex + 1
            endPage = pageIndex + 1
        }
        return stripper.getText(document)
    }

    private suspend fun ocrPage(file: File, pageIndex: Int): String {
        val bitmap = PdfSupport.renderPage(file, pageIndex, OCR_WIDTH_PX) ?: return ""
        val recognizer = TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
        return try {
            val input = InputImage.fromBitmap(bitmap, 0)
            val result = withTimeoutOrNull(OCR_TIMEOUT_MS) { recognizer.process(input).await() } ?: return ""
            val blocks = result.textBlocks
            if (blocks.isEmpty()) {
                result.text
            } else {
                blocks.joinToString("\n\n") { block -> block.lines.joinToString("\n") { it.text } }
            }
        } catch (c: CancellationException) {
            throw c
        } catch (_: Exception) {
            ""
        } finally {
            runCatching { recognizer.close() }
        }
    }

    private fun looksUnreadable(text: String): Boolean {
        val sample = text.trim().take(4000)
        if (sample.length < 8) return true
        val bad = sample.count {
            it == '\uFFFD' || it in '\uE000'..'\uF8FF' || (it.isISOControl() && !it.isWhitespace())
        }
        if (bad > 0) return true
        val meaningful = sample.count {
            it.isLetterOrDigit() || isCjk(it) ||
                it in "，。！？；：、“”‘’（）《》【】…—·,.;:!?()[]{}<>-–—'\"%"
        }
        if (meaningful.toDouble() / sample.length < 0.55) return true
        val dense = sample.filterNot { it.isWhitespace() }
        if (dense.length >= 80 && dense.toSet().size < 8) return true
        return false
    }

    private fun isCjk(c: Char): Boolean = when (c) {
        in '\u3400'..'\u4DBF', in '\u4E00'..'\u9FFF', in '\uF900'..'\uFAFF' -> true
        else -> false
    }
}
