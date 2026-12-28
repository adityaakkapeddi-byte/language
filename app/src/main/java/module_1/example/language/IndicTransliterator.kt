package module_1.example.language

/**
 * Offline phonetic transliterator converting Latin (English) typing into
 * Telugu (te), Hindi (hi), Tamil (ta), and Kannada (kn) scripts.
 *
 * Non-Latin characters (for example text typed directly with a native
 * keyboard) pass through unchanged.
 */
object IndicTransliterator {

    private data class ScriptSpec(
        val independentVowels: Map<String, String>,
        val matras: Map<String, String>,
        val consonants: Map<String, String>,
        val virama: String,
        val dropTrailingVirama: Boolean,
        val isTamil: Boolean = false
    )

    private val teluguSpec = ScriptSpec(
        independentVowels = mapOf(
            "aa" to "ఆ",
            "ii" to "ఈ",
            "ee" to "ఈ",
            "uu" to "ఊ",
            "oo" to "ఊ",
            "ai" to "ఐ",
            "au" to "ఔ",
            "ou" to "ఔ",
            "a" to "అ",
            "i" to "ఇ",
            "u" to "ఉ",
            "e" to "ఏ",
            "o" to "ఓ"
        ),
        matras = mapOf(
            "aa" to "ా",
            "ii" to "ీ",
            "ee" to "ీ",
            "uu" to "ూ",
            "oo" to "ూ",
            "ai" to "ై",
            "au" to "ౌ",
            "ou" to "ౌ",
            "a" to "",
            "i" to "ి",
            "u" to "ు",
            "e" to "ే",
            "o" to "ో"
        ),
        consonants = mapOf(
            "chh" to "ఛ",
            "ksh" to "క్ష",
            "shh" to "ష",
            "kh" to "ఖ",
            "gh" to "ఘ",
            "ch" to "చ",
            "jh" to "ఝ",
            "th" to "థ",
            "dh" to "ధ",
            "ph" to "ఫ",
            "bh" to "భ",
            "sh" to "శ",
            "zh" to "ళ",
            "ng" to "ంగ",
            "ny" to "ఞ",
            "k" to "క",
            "g" to "గ",
            "c" to "క",
            "j" to "జ",
            "t" to "త",
            "d" to "ద",
            "n" to "న",
            "p" to "ప",
            "b" to "బ",
            "m" to "మ",
            "y" to "య",
            "r" to "ర",
            "l" to "ల",
            "v" to "వ",
            "w" to "వ",
            "s" to "స",
            "h" to "హ",
            "f" to "ఫ",
            "z" to "జ",
            "q" to "క"
        ),
        virama = "్",
        dropTrailingVirama = false
    )

    private val hindiSpec = ScriptSpec(
        independentVowels = mapOf(
            "aa" to "आ",
            "ii" to "ई",
            "ee" to "ई",
            "uu" to "ऊ",
            "oo" to "ऊ",
            "ai" to "ऐ",
            "au" to "औ",
            "ou" to "औ",
            "a" to "अ",
            "i" to "इ",
            "u" to "उ",
            "e" to "ए",
            "o" to "ओ"
        ),
        matras = mapOf(
            "aa" to "ा",
            "ii" to "ी",
            "ee" to "ी",
            "uu" to "ू",
            "oo" to "ू",
            "ai" to "ै",
            "au" to "ौ",
            "ou" to "ौ",
            "a" to "",
            "i" to "ि",
            "u" to "ु",
            "e" to "े",
            "o" to "ो"
        ),
        consonants = mapOf(
            "chh" to "छ",
            "ksh" to "क्ष",
            "shh" to "ष",
            "kh" to "ख",
            "gh" to "घ",
            "ch" to "च",
            "jh" to "झ",
            "th" to "थ",
            "dh" to "ध",
            "ph" to "फ",
            "bh" to "भ",
            "sh" to "श",
            "zh" to "ळ",
            "ng" to "ंग",
            "ny" to "ञ",
            "k" to "क",
            "g" to "ग",
            "c" to "क",
            "j" to "ज",
            "t" to "त",
            "d" to "द",
            "n" to "न",
            "p" to "प",
            "b" to "ब",
            "m" to "म",
            "y" to "य",
            "r" to "र",
            "l" to "ल",
            "v" to "व",
            "w" to "व",
            "s" to "स",
            "h" to "ह",
            "f" to "फ",
            "z" to "ज",
            "q" to "क"
        ),
        virama = "्",
        dropTrailingVirama = true
    )

    private val tamilSpec = ScriptSpec(
        independentVowels = mapOf(
            "aa" to "ஆ",
            "ii" to "ஈ",
            "ee" to "ஈ",
            "uu" to "ஊ",
            "oo" to "ஊ",
            "ai" to "ஐ",
            "au" to "ஔ",
            "ou" to "ஔ",
            "a" to "அ",
            "i" to "இ",
            "u" to "உ",
            "e" to "ஏ",
            "o" to "ஓ"
        ),
        matras = mapOf(
            "aa" to "ா",
            "ii" to "ீ",
            "ee" to "ீ",
            "uu" to "ூ",
            "oo" to "ூ",
            "ai" to "ை",
            "au" to "ௌ",
            "ou" to "ௌ",
            "a" to "",
            "i" to "ி",
            "u" to "ு",
            "e" to "ே",
            "o" to "ோ"
        ),
        consonants = mapOf(
            "chh" to "ச",
            "ksh" to "க்ஷ",
            "shh" to "ஷ",
            "kh" to "க",
            "gh" to "க",
            "ch" to "ச",
            "jh" to "ஜ",
            "th" to "த",
            "dh" to "த",
            "ph" to "ப",
            "bh" to "ப",
            "sh" to "ஷ",
            "zh" to "ழ",
            "ng" to "ங்க",
            "ny" to "ஞ",
            "k" to "க",
            "g" to "க",
            "c" to "க",
            "j" to "ஜ",
            "t" to "த",
            "d" to "த",
            "n" to "ன",
            "p" to "ப",
            "b" to "ப",
            "m" to "ம",
            "y" to "ய",
            "r" to "ர",
            "l" to "ல",
            "v" to "வ",
            "w" to "வ",
            "s" to "ஸ",
            "h" to "ஹ",
            "f" to "ப",
            "z" to "ஜ",
            "q" to "க"
        ),
        virama = "்",
        dropTrailingVirama = false,
        isTamil = true
    )

    private val kannadaSpec = ScriptSpec(
        independentVowels = mapOf(
            "aa" to "ಆ",
            "ii" to "ಈ",
            "ee" to "ಈ",
            "uu" to "ಊ",
            "oo" to "ಊ",
            "ai" to "ಐ",
            "au" to "ಔ",
            "ou" to "ಔ",
            "a" to "ಅ",
            "i" to "ಇ",
            "u" to "ಉ",
            "e" to "ಏ",
            "o" to "ಓ"
        ),
        matras = mapOf(
            "aa" to "ಾ",
            "ii" to "ೀ",
            "ee" to "ೀ",
            "uu" to "ೂ",
            "oo" to "ೂ",
            "ai" to "ೈ",
            "au" to "ೌ",
            "ou" to "ೌ",
            "a" to "",
            "i" to "ಿ",
            "u" to "ು",
            "e" to "ೇ",
            "o" to "ೋ"
        ),
        consonants = mapOf(
            "chh" to "ಛ",
            "ksh" to "ಕ್ಷ",
            "shh" to "ಷ",
            "kh" to "ಖ",
            "gh" to "ಘ",
            "ch" to "ಚ",
            "jh" to "ಝ",
            "th" to "ಥ",
            "dh" to "ಧ",
            "ph" to "ಫ",
            "bh" to "ಭ",
            "sh" to "ಶ",
            "zh" to "ಳ",
            "ng" to "ಂಗ",
            "ny" to "ಞ",
            "k" to "ಕ",
            "g" to "ಗ",
            "c" to "ಕ",
            "j" to "ಜ",
            "t" to "ತ",
            "d" to "ದ",
            "n" to "ನ",
            "p" to "ಪ",
            "b" to "ಬ",
            "m" to "ಮ",
            "y" to "ಯ",
            "r" to "ರ",
            "l" to "ಲ",
            "v" to "ವ",
            "w" to "ವ",
            "s" to "ಸ",
            "h" to "ಹ",
            "f" to "ಫ",
            "z" to "ಜ",
            "q" to "ಕ"
        ),
        virama = "್",
        dropTrailingVirama = false
    )

    private val vowelKeys = listOf("aa", "ii", "ee", "uu", "oo", "ai", "au", "ou", "a", "i", "u", "e", "o")
    private val consonantKeys = listOf(
        "chh", "ksh", "shh",
        "kh", "gh", "ch", "jh", "th", "dh", "ph", "bh", "sh", "zh", "ng", "ny",
        "k", "g", "c", "j", "t", "d", "n", "p", "b", "m", "y", "r", "l", "v", "w", "s", "h", "f", "z", "q"
    )

    fun isSupportedIndicLanguage(languageCode: String): Boolean {
        return languageCode == "te" || languageCode == "hi" || languageCode == "ta" || languageCode == "kn"
    }

    fun transliterate(input: String, languageCode: String): String {
        val spec = when (languageCode) {
            "te" -> teluguSpec
            "hi" -> hindiSpec
            "ta" -> tamilSpec
            "kn" -> kannadaSpec
            else -> return input
        }
        if (input.isEmpty()) return input

        // Expand 'x' into phonetic "ks" for Latin words before matching.
        val normalized = buildString(input.length + 4) {
            for (ch in input) {
                if (ch == 'x' || ch == 'X') {
                    append("ks")
                } else {
                    append(ch)
                }
            }
        }
        val lower = normalized.lowercase()
        val result = StringBuilder(normalized.length)
        var i = 0
        var hasPendingConsonant = false

        while (i < normalized.length) {
            val ch = normalized[i]
            if (!isAsciiLetter(ch)) {
                if (hasPendingConsonant) {
                    if (!spec.dropTrailingVirama) {
                        result.append(spec.virama)
                    }
                    hasPendingConsonant = false
                }
                result.append(ch)
                i++
                continue
            }

            if (hasPendingConsonant) {
                val vowelKey = matchKey(lower, i, vowelKeys)
                if (vowelKey != null) {
                    result.append(spec.matras[vowelKey].orEmpty())
                    hasPendingConsonant = false
                    i += vowelKey.length
                    continue
                }
                // Next token is a consonant: close the pending consonant with virama first.
                result.append(spec.virama)
                hasPendingConsonant = false
            }

            val vowelKey = matchKey(lower, i, vowelKeys)
            if (vowelKey != null) {
                result.append(spec.independentVowels[vowelKey].orEmpty())
                i += vowelKey.length
                continue
            }

            val consonantKey = matchKey(lower, i, consonantKeys)
            if (consonantKey != null) {
                val mapped = if (spec.isTamil && consonantKey == "n" && isWordStart(normalized, i)) {
                    "ந"
                } else {
                    spec.consonants[consonantKey].orEmpty()
                }
                result.append(mapped)
                hasPendingConsonant = true
                i += consonantKey.length
                continue
            }

            // Fallback for any unexpected ASCII letter (none expected).
            result.append(ch)
            i++
        }

        if (hasPendingConsonant && !spec.dropTrailingVirama) {
            result.append(spec.virama)
        }

        return result.toString()
    }

    private fun matchKey(text: String, startIndex: Int, keys: List<String>): String? {
        for (key in keys) {
            if (text.startsWith(key, startIndex)) {
                return key
            }
        }
        return null
    }

    private fun isAsciiLetter(ch: Char): Boolean {
        return ch in 'a'..'z' || ch in 'A'..'Z'
    }

    private fun isWordStart(text: String, index: Int): Boolean {
        return index == 0 || !isAsciiLetter(text[index - 1])
    }
}
