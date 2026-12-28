package module_1.example.language

import org.junit.Assert.assertEquals
import org.junit.Test

class IndicTransliteratorTest {

    @Test
    fun englishInputRemainsUnchanged() {
        assertEquals("Ravi Kumar", IndicTransliterator.transliterate("Ravi Kumar", "en"))
    }

    @Test
    fun transliteratesCommonNamesToTelugu() {
        assertEquals("రవి", IndicTransliterator.transliterate("Ravi", "te"))
        assertEquals("అర్జున్", IndicTransliterator.transliterate("Arjun", "te"))
        assertEquals("సురేశ్", IndicTransliterator.transliterate("Suresh", "te"))
        assertEquals("లక్ష్మి", IndicTransliterator.transliterate("Lakshmi", "te"))
        assertEquals("రంగ", IndicTransliterator.transliterate("Ranga", "te"))
    }

    @Test
    fun transliteratesCommonNamesToHindi() {
        assertEquals("रवि", IndicTransliterator.transliterate("Ravi", "hi"))
        assertEquals("अर्जुन", IndicTransliterator.transliterate("Arjun", "hi"))
        assertEquals("सुरेश", IndicTransliterator.transliterate("Suresh", "hi"))
        assertEquals("दीपक", IndicTransliterator.transliterate("Deepak", "hi"))
        assertEquals("रंग", IndicTransliterator.transliterate("Ranga", "hi"))
    }

    @Test
    fun transliteratesCommonNamesToTamil() {
        assertEquals("ரவி", IndicTransliterator.transliterate("Ravi", "ta"))
        assertEquals("நமஸ்தே", IndicTransliterator.transliterate("Namaste", "ta"))
        assertEquals("அர்ஜுன்", IndicTransliterator.transliterate("Arjun", "ta"))
        assertEquals("ஸுரேஷ்", IndicTransliterator.transliterate("Suresh", "ta"))
    }

    @Test
    fun transliteratesCommonNamesToKannada() {
        assertEquals("ರವಿ", IndicTransliterator.transliterate("Ravi", "kn"))
        assertEquals("ಅರ್ಜುನ್", IndicTransliterator.transliterate("Arjun", "kn"))
        assertEquals("ಸುರೇಶ್", IndicTransliterator.transliterate("Suresh", "kn"))
        assertEquals("ದೀಪಕ್", IndicTransliterator.transliterate("Deepak", "kn"))
        assertEquals("ರಂಗ", IndicTransliterator.transliterate("Ranga", "kn"))
    }

    @Test
    fun preservesNativeScriptAndSpacing() {
        assertEquals("సాయి కుమార్", IndicTransliterator.transliterate("సాయి కుమార్", "te"))
        assertEquals("రవి కుమర్", IndicTransliterator.transliterate("Ravi Kumar", "te"))
        assertEquals("राम शर्मा", IndicTransliterator.transliterate("Raam Sharmaa", "hi"))
    }
}
