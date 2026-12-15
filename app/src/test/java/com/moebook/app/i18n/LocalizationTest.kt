package com.moebook.app.i18n

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalizationTest {
    @After
    fun resetLanguage() {
        Loc.selectLanguage(AppLanguage.CHINESE)
    }

    @Test
    fun englishTranslationAndTemplateSubstitution() {
        Loc.selectLanguage(AppLanguage.ENGLISH)

        assertEquals("No notes yet.\n", tr("还没有摘记。\n"))
        assertEquals("All books (6)", trf("全部藏书 %1\$s 本", 6))
    }

    @Test
    fun japaneseTranslationAndTemplateSubstitution() {
        Loc.selectLanguage(AppLanguage.JAPANESE)

        assertEquals("設定", tr("设置"))
        assertEquals("6冊", trf("%1\$s 本", 6))
    }

    @Test
    fun unknownKeyFallsBackToSource() {
        Loc.selectLanguage(AppLanguage.ENGLISH)

        assertEquals("未翻译的占位文本", tr("未翻译的占位文本"))
    }
}
