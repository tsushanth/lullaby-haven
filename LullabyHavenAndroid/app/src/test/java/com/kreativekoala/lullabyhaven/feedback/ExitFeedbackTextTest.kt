package com.kreativekoala.lullabyhaven.feedback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

class ExitFeedbackTextTest {
    private val config = ExitFeedback.config()

    /** res/values-xx folders with a strings.xml, as ExitFeedbackText keys (iw -> he, zh-rCN -> zh-CN ...). */
    private fun shippedLocales(): List<String> {
        val res = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }
        return res.listFiles()!!.filter { it.name.matches(Regex("values-[a-z]{2,3}(-r[A-Z]{2})?")) && File(it, "strings.xml").isFile }
            .map { it.name.removePrefix("values-") }
            .map { q ->
                val lang = q.substringBefore("-r"); val region = q.substringAfter("-r", "")
                ExitFeedbackText.uiLocale(Locale(lang, region))
            }
    }

    @Test fun everyShippedLanguageHasEveryString() {
        val shipped = shippedLocales()
        assertTrue(shipped.isNotEmpty())
        assertEquals(shipped.toSet(), ExitFeedbackText.BY_LOCALE.keys)
        for (loc in shipped) {
            for (form in config.forms) for (q in form.questions) {
                assertNotEquals("$loc ${q.id}", q.prompt.resolve("en"), q.prompt.byLocale[loc])
                for (o in q.options) assertTrue("$loc ${o.id}", !o.label.byLocale[loc].isNullOrBlank())
            }
            for (k in listOf(ExitFeedbackText.CARD_SEND, ExitFeedbackText.CARD_DISMISS, ExitFeedbackText.CARD_NEVER, ExitFeedbackText.CARD_NOTE)) {
                assertTrue("$loc $k", !config.string(k, loc).isNullOrBlank())
            }
        }
        assertEquals("Send", config.string(ExitFeedbackText.CARD_SEND, "en"))
        assertEquals(emptyList<String>(), config.errors)
    }

    @Test fun phoneLocalesMapOntoTheKeys() {
        assertEquals("en-US", ExitFeedbackText.uiLocale(Locale.US))
        assertEquals("de-DE", ExitFeedbackText.uiLocale(Locale.GERMANY))
        assertEquals("id", ExitFeedbackText.uiLocale(Locale("in", "ID")))
        assertEquals("zh-TW", ExitFeedbackText.uiLocale(Locale.forLanguageTag("zh-Hant")))
        assertEquals("zh-CN", ExitFeedbackText.uiLocale(Locale.forLanguageTag("zh-Hans-CN")))
        // A regional variant without its own entry falls back to the language, then English.
        val q = config.forms.first { it.id == "return_after_gap" }.questions.first()
        assertEquals(q.prompt.byLocale["en"], q.prompt.resolve(ExitFeedbackText.uiLocale(Locale("xx", "YY"))))
    }
}
