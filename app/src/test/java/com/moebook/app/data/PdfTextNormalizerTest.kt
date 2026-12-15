package com.moebook.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PdfTextNormalizerTest {
    @Test
    fun joinsWrappedChineseLinesButKeepsSentenceBreaks() {
        assertEquals(
            "晋太元中，武陵人捕鱼为业。\n缘溪行，忘路之远近。",
            PdfTextNormalizer.normalize("晋太元中，武陵人捕鱼为业。\n缘溪\n行，忘路之远近。"),
        )
    }

    @Test
    fun joinsWrappedEnglishLinesWithSpaces() {
        assertEquals(
            "This is a wrapped line.\nNext sentence.",
            PdfTextNormalizer.normalize("This is a\nwrapped line.\nNext sentence."),
        )
    }

    @Test
    fun removesHyphenationAtLineBreak() {
        assertEquals(
            "international text",
            PdfTextNormalizer.normalize("inter-\nnational text"),
        )
    }

    @Test
    fun preservesParagraphBreaks() {
        assertEquals(
            "第一段。\n\n第二段。",
            PdfTextNormalizer.normalize("第一段。\n\n第二段。"),
        )
    }

    @Test
    fun removesSpacesBetweenChineseCharacters() {
        assertEquals(
            "晋太元中，武陵人捕鱼为业。",
            PdfTextNormalizer.normalize("晋 太 元 中 ， 武 陵 人 捕 鱼 为 业 。"),
        )
    }

    @Test
    fun keepsShortHeadingOnItsOwnLine() {
        assertEquals(
            "桃花源记节选\n晋太元中，武陵人捕鱼为业。缘溪行，忘路之远近。忽逢桃花林，夹岸数百步，中无杂树，芳草鲜美，落英缤纷。",
            PdfTextNormalizer.normalize(
                "桃花源记 节选\n晋太元中，武陵人捕鱼为业。缘溪行，忘路之远近。忽逢桃花林，夹岸数百步，中无杂树，芳草鲜美，落英缤纷。"
            ),
        )
    }

    @Test
    fun keepsListsOnSeparateLines() {
        assertEquals(
            "步骤：\n1. 打开\n2. 保存",
            PdfTextNormalizer.normalize("步骤：\n1. 打开\n2. 保存"),
        )
    }
}
