package chat.mural.core

import org.junit.Assert.*
import org.junit.Test

class UrduTest {
    private fun containsDevanagari(text: String): Boolean =
        text.codePoints().anyMatch { it in 0x0900..0x097F }

    private fun evidence(text: String, lemma: String, form: String, supported: Boolean = false): SessionRecord {
        val session = SessionRecord(languageID = "ur", startedAt = 1_780_000_000.0)
        session.append(Fragment(id = "ur-1", speaker = Speaker.user, text = text, startMS = 0, endMS = 1000, meaningVisible = supported))
        val passage = session.passages.single()
        session.assessments += Assessment(
            passage.id, passage.revisionKey, Outcome.success, 2, "ایک چھوٹا سوال پوچھیں۔", "Can greet in Urdu",
            listOf(WordProposal(lemma, "tea", form, EvidenceKind.independent, .95, listOf("ur-1"), text, "ur")),
            createdAt = session.startedAt
        )
        return session
    }

    @Test fun urduModuleUsesArabicScriptAndNaturalSpokenGuidance() {
        val language = LanguageRegistry.get("ur")!!
        assertEquals("ur-PK", language.locale)
        assertEquals("اردو", language.nativeName)
        assertEquals("السلام علیکم!", language.greeting)
        assertEquals("السلام علیکم!", MeaningLanguages.greeting(language.name))
        assertTrue(MeaningLanguages.all.contains("Urdu"))
        assertEquals(6, language.teachingFocus.size)
        assertEquals(24, language.themes.size)

        assertTrue(UrduRomanization.containsArabicScript(language.greeting))
        assertFalse(containsDevanagari(language.greeting))
        assertFalse(containsDevanagari(language.nativeName))
        assertFalse(containsDevanagari(language.lookupUnavailableReply))
        for (theme in language.themes) {
            assertFalse(containsDevanagari(theme.title))
            assertFalse(containsDevanagari(theme.situation))
        }

        val learner = LearningEngine.project(emptyList(), "ur")
        val voice = TeachingPolicy.voice(language, learner, language.themes.first(), "", "English")
        for (prompt in listOf(
            voice, TeachingPolicy.assessment(language), TeachingPolicy.greeting(language),
            TeachingPolicy.help(language), TeachingPolicy.redirect(language),
            TeachingPolicy.translation(language, "English"), TeachingPolicy.delegation(language),
            TeachingPolicy.typedReply(language), TeachingPolicy.lookup(language, "English"),
            TeachingPolicy.currentTopic(language)
        )) {
            assertTrue(prompt, prompt.contains("Urdu"))
            assertFalse(prompt, containsDevanagari(prompt))
        }
        assertTrue(voice.contains("Perso-Arabic Urdu script"))
        assertTrue(voice.contains("everyday spoken Urdu"))
    }

    @Test fun archiveRoundTripFlashcardsAndLanguageIsolationWorkForUrdu() {
        val session = evidence("مجھے چائے پسند ہے", "چائے", "چائے")
        val archive = Archive(sessions = mutableListOf(session), preferences = Preferences(learningLanguageID = "ur", meaningLanguage = "English"))
        val restored = ArchiveCodec.decode(ArchiveCodec.encode(archive))
        assertEquals("ur", restored.preferences.learningLanguageID)
        assertEquals("مجھے چائے پسند ہے", restored.sessions.single().passages.single().text)

        val words = LearningEngine.project(restored.sessions, "ur", now = session.startedAt).words
        assertEquals("چائے", words.single().lemma)
        assertEquals(1, words.single().independentCount)
        assertEquals(1, FlashcardDeck(words, "ur").words.size)
        for (other in LanguageRegistry.all.filter { it.id != "ur" }) {
            assertTrue(LearningEngine.project(restored.sessions, other.id).words.isEmpty())
            assertTrue(FlashcardDeck(words, other.id).words.isEmpty())
        }
    }

    @Test fun romanUrduHandlesEverydayPhrasesWordsPunctuationAndNonUrduText() {
        assertEquals("assalam-o-alaikum!", UrduRomanization.reading("السلام علیکم!"))
        assertEquals("aap kaise hain?", UrduRomanization.reading("آپ کیسے ہیں؟"))
        assertEquals("main theek hoon.", UrduRomanization.reading("میں ٹھیک ہوں۔"))
        assertEquals("chai", UrduRomanization.reading("چائے"))
        assertEquals("khush", UrduRomanization.reading("خوش"))
        assertEquals("ghar", UrduRomanization.reading("گھر"))
        assertNull(UrduRomanization.reading("Hello world"))
        assertNull(UrduRomanization.reading(""))
    }

    @Test fun captionWordsPreserveUrduWordsForTapLookup() {
        val segments = CaptionWords.segments("آپ کیسے ہیں؟", "ur")
        val lookups = segments.mapNotNull { it.lookup }
        assertEquals(listOf("آپ", "کیسے", "ہیں"), lookups)
    }
}
