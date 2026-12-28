package module_1.example.language

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.LocaleList
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.text.Editable
import android.text.Selection
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.ConfigurationCompat
import androidx.core.os.LocaleListCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.NestedScrollView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.divider.MaterialDivider
import com.google.android.material.textfield.TextInputEditText
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var btnToggleTheme: MaterialButton
    private lateinit var tvTimeGreeting: TextView
    private lateinit var editName: TextInputEditText
    private lateinit var tvFormattedGreeting: TextView
    private lateinit var btnListenGreeting: MaterialButton
    private lateinit var btnShareGreeting: MaterialButton
    private lateinit var tvLocaleTag: TextView
    private lateinit var tvFormattedDate: TextView
    private lateinit var tvFormattedTime: TextView
    private lateinit var tvFormattedNumber: TextView
    private lateinit var tvFormattedCurrency: TextView
    private lateinit var phrasesContainer: LinearLayout
    private lateinit var btnRefreshPhrases: MaterialButton
    private lateinit var tvDailyQuote: TextView
    private lateinit var btnNextQuote: MaterialButton
    private lateinit var chipGroupLanguages: ChipGroup
    private lateinit var btnOpenSettings: MaterialButton

    private var tts: TextToSpeech? = null
    private var isTtsReady: Boolean = false
    private var phraseSetIndex: Int = 0
    private var quoteIndex: Int = 0
    private var isUpdatingChipSelection: Boolean = false
    private var rawNameInput: String = ""
    private var lastRenderedName: String = ""
    private var pendingTransliteratedName: String? = null
    private var isApplyingTransliteration: Boolean = false

    private val activeLocale: Locale
        get() = ConfigurationCompat.getLocales(resources.configuration)[0] ?: Locale.getDefault()

    private val formattingLocale: Locale
        get() {
            val locale = activeLocale
            return if (locale.country.isNotEmpty()) {
                locale
            } else {
                Locale.Builder().setLanguage(locale.language).setRegion("IN").build()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        phraseSetIndex = savedInstanceState?.getInt(KEY_PHRASE_SET_INDEX, 0) ?: 0
        quoteIndex = savedInstanceState?.getInt(KEY_QUOTE_INDEX, 0) ?: 0
        rawNameInput = savedInstanceState?.getString(KEY_RAW_NAME).orEmpty()

        val scrollView: NestedScrollView = findViewById(R.id.scrollView)
        val initialPaddingLeft = scrollView.paddingLeft
        val initialPaddingTop = scrollView.paddingTop
        val initialPaddingRight = scrollView.paddingRight
        val initialPaddingBottom = scrollView.paddingBottom

        val rootView = findViewById<android.view.View>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            scrollView.setPadding(
                initialPaddingLeft,
                initialPaddingTop,
                initialPaddingRight,
                initialPaddingBottom + maxOf(systemBars.bottom, ime.bottom)
            )
            insets
        }

        bindViews()
        configureNameInputLocale()
        initTextToSpeech()
        setupListeners()
        updateThemeButton()
        updateTimeGreeting()
        updateLocaleDetails()
        populatePhrases()
        updateDailyQuote()
        syncSelectedLanguageChip()
    }

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        // Render after EditText state restoration so switching languages converts existing input cleanly.
        renderTransliteratedName(rawNameInput)
        setupNameInputWatcher()
    }

    override fun onResume() {
        super.onResume()
        // Keep time, metadata, and chip state fresh if the user changed language in system Settings.
        configureNameInputLocale()
        updateTimeGreeting()
        updateLocaleDetails()
        syncSelectedLanguageChip()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_PHRASE_SET_INDEX, phraseSetIndex)
        outState.putInt(KEY_QUOTE_INDEX, quoteIndex)
        outState.putString(KEY_RAW_NAME, rawNameInput)
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }

    private fun bindViews() {
        btnToggleTheme = findViewById(R.id.btnToggleTheme)
        tvTimeGreeting = findViewById(R.id.tvTimeGreeting)
        editName = findViewById(R.id.editName)
        tvFormattedGreeting = findViewById(R.id.tvFormattedGreeting)
        btnListenGreeting = findViewById(R.id.btnListenGreeting)
        btnShareGreeting = findViewById(R.id.btnShareGreeting)
        tvLocaleTag = findViewById(R.id.tvLocaleTag)
        tvFormattedDate = findViewById(R.id.tvFormattedDate)
        tvFormattedTime = findViewById(R.id.tvFormattedTime)
        tvFormattedNumber = findViewById(R.id.tvFormattedNumber)
        tvFormattedCurrency = findViewById(R.id.tvFormattedCurrency)
        phrasesContainer = findViewById(R.id.phrasesContainer)
        btnRefreshPhrases = findViewById(R.id.btnRefreshPhrases)
        tvDailyQuote = findViewById(R.id.tvDailyQuote)
        btnNextQuote = findViewById(R.id.btnNextQuote)
        chipGroupLanguages = findViewById(R.id.chipGroupLanguages)
        btnOpenSettings = findViewById(R.id.btnOpenSettings)
    }

    private fun initTextToSpeech() {
        tts = TextToSpeech(this) { status ->
            isTtsReady = status == TextToSpeech.SUCCESS
        }
    }

    private fun configureNameInputLocale() {
        val locale = activeLocale
        val formatLocale = formattingLocale
        val hintLocales = if (locale.language == TAG_ENGLISH && locale.country.isNotEmpty()) {
            LocaleList(locale)
        } else {
            LocaleList(formatLocale, locale)
        }
        editName.imeHintLocales = hintLocales
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.restartInput(editName)
    }

    private fun setupListeners() {
        btnToggleTheme.setOnClickListener {
            toggleNightMode()
        }

        btnListenGreeting.setOnClickListener {
            speakText(tvFormattedGreeting.text.toString())
        }

        btnShareGreeting.setOnClickListener {
            shareGreeting(tvFormattedGreeting.text.toString())
        }

        btnRefreshPhrases.setOnClickListener {
            val totalPhrases = resources.getStringArray(R.array.everyday_phrases).size
            if (totalPhrases > 0) {
                val totalSets = (totalPhrases + PHRASES_PER_SET - 1) / PHRASES_PER_SET
                phraseSetIndex = (phraseSetIndex + 1) % totalSets
                populatePhrases()
            }
        }

        btnNextQuote.setOnClickListener {
            val quotes = resources.getStringArray(R.array.daily_quotes)
            if (quotes.isNotEmpty()) {
                quoteIndex = (quoteIndex + 1) % quotes.size
                updateDailyQuote()
            }
        }

        chipGroupLanguages.setOnCheckedStateChangeListener { _, checkedIds ->
            if (isUpdatingChipSelection || checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            val tag = when (checkedIds.first()) {
                R.id.chipLangEn -> TAG_ENGLISH
                R.id.chipLangTe -> TAG_TELUGU
                R.id.chipLangHi -> TAG_HINDI
                R.id.chipLangTa -> TAG_TAMIL
                R.id.chipLangKn -> TAG_KANNADA
                else -> ""
            }
            applyAppLocale(tag)
        }

        btnOpenSettings.setOnClickListener {
            openLanguageSettings()
        }
    }

    private fun isNightModeActive(): Boolean {
        val currentMask = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return currentMask == Configuration.UI_MODE_NIGHT_YES
    }

    private fun updateThemeButton() {
        if (isNightModeActive()) {
            btnToggleTheme.setIconResource(R.drawable.ic_light_mode)
            btnToggleTheme.contentDescription = getString(R.string.cd_switch_to_light)
        } else {
            btnToggleTheme.setIconResource(R.drawable.ic_dark_mode)
            btnToggleTheme.contentDescription = getString(R.string.cd_switch_to_dark)
        }
    }

    private fun toggleNightMode() {
        val nextMode = if (isNightModeActive()) {
            AppCompatDelegate.MODE_NIGHT_NO
        } else {
            AppCompatDelegate.MODE_NIGHT_YES
        }
        AppCompatDelegate.setDefaultNightMode(nextMode)
    }

    private fun updateTimeGreeting() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greetingRes = when (hour) {
            in 5..11 -> R.string.greeting_morning
            in 12..16 -> R.string.greeting_afternoon
            in 17..20 -> R.string.greeting_evening
            else -> R.string.greeting_night
        }
        tvTimeGreeting.setText(greetingRes)
    }

    private fun setupNameInputWatcher() {
        editName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (isApplyingTransliteration) return
                val currentText = s?.toString().orEmpty()
                val language = activeLocale.language

                if (!IndicTransliterator.isSupportedIndicLanguage(language)) {
                    rawNameInput = currentText
                    lastRenderedName = currentText
                    pendingTransliteratedName = null
                    return
                }

                if (currentText.isEmpty()) {
                    rawNameInput = ""
                    lastRenderedName = ""
                    pendingTransliteratedName = null
                    return
                }

                val added = if (count > 0 && start + count <= currentText.length) {
                    currentText.substring(start, start + count)
                } else {
                    ""
                }

                // Leave native Indic / Unicode keyboard input untouched.
                if (added.any { it.code > 127 }) {
                    rawNameInput = currentText
                    lastRenderedName = currentText
                    pendingTransliteratedName = null
                    return
                }

                val previousRendered = lastRenderedName
                rawNameInput = when {
                    before == previousRendered.length -> added
                    start == previousRendered.length && before == 0 -> rawNameInput + added
                    count == 0 && start + before == previousRendered.length -> {
                        rawNameInput.dropLast(before.coerceAtMost(rawNameInput.length))
                    }
                    else -> currentText
                }

                pendingTransliteratedName = IndicTransliterator.transliterate(rawNameInput, language)
            }

            override fun afterTextChanged(editable: Editable?) {
                if (isApplyingTransliteration) return
                val target = pendingTransliteratedName
                pendingTransliteratedName = null

                if (target != null && editable != null && editable.toString() != target) {
                    isApplyingTransliteration = true
                    BaseInputConnection.removeComposingSpans(editable)
                    editable.replace(0, editable.length, target)
                    Selection.setSelection(editable, editable.length)
                    lastRenderedName = target
                    isApplyingTransliteration = false
                } else if (target != null) {
                    lastRenderedName = target
                }
                updateGreeting()
            }
        })
    }

    private fun renderTransliteratedName(source: String) {
        val rendered = IndicTransliterator.transliterate(source, activeLocale.language)
        isApplyingTransliteration = true
        editName.setText(rendered)
        editName.setSelection(rendered.length)
        lastRenderedName = rendered
        isApplyingTransliteration = false
        updateGreeting()
    }

    private fun updateGreeting() {
        val enteredName = editName.text?.toString()?.trim().orEmpty()
        val displayName = enteredName.ifEmpty { getString(R.string.default_user_name) }
        tvFormattedGreeting.text = getString(R.string.formatted_greeting, displayName)
    }

    private fun updateLocaleDetails() {
        val locale = activeLocale
        val formatLocale = formattingLocale
        val now = Date()

        tvLocaleTag.text = locale.toLanguageTag()
        tvFormattedDate.text = DateFormat.getDateInstance(DateFormat.LONG, formatLocale).format(now)
        tvFormattedTime.text = DateFormat.getTimeInstance(DateFormat.SHORT, formatLocale).format(now)
        tvFormattedNumber.text = NumberFormat.getNumberInstance(formatLocale).format(SAMPLE_NUMBER)
        tvFormattedCurrency.text = NumberFormat.getCurrencyInstance(formatLocale).format(SAMPLE_AMOUNT)
    }

    private fun populatePhrases() {
        phrasesContainer.removeAllViews()
        val allPhrases = resources.getStringArray(R.array.everyday_phrases)
        if (allPhrases.isEmpty()) return

        val totalSets = (allPhrases.size + PHRASES_PER_SET - 1) / PHRASES_PER_SET
        val start = (phraseSetIndex % totalSets) * PHRASES_PER_SET
        val end = (start + PHRASES_PER_SET).coerceAtMost(allPhrases.size)
        val phrases = allPhrases.slice(start until end)
        val inflater = LayoutInflater.from(this)

        phrases.forEachIndexed { index, phrase ->
            val rowView = inflater.inflate(R.layout.item_phrase, phrasesContainer, false)
            val tvPhrase: TextView = rowView.findViewById(R.id.tvPhraseText)
            val btnSpeak: MaterialButton = rowView.findViewById(R.id.btnSpeakPhrase)
            val btnCopy: MaterialButton = rowView.findViewById(R.id.btnCopyPhrase)

            tvPhrase.text = phrase
            btnSpeak.contentDescription = getString(R.string.cd_speak_phrase, phrase)
            btnCopy.contentDescription = getString(R.string.cd_copy_phrase, phrase)

            btnSpeak.setOnClickListener { speakText(phrase) }
            btnCopy.setOnClickListener { copyToClipboard(phrase) }

            phrasesContainer.addView(rowView)
            if (index < phrases.lastIndex) {
                phrasesContainer.addView(MaterialDivider(this))
            }
        }
    }

    private fun updateDailyQuote() {
        val quotes = resources.getStringArray(R.array.daily_quotes)
        if (quotes.isEmpty()) return
        val safeIndex = quoteIndex % quotes.size
        tvDailyQuote.text = quotes[safeIndex]
    }

    private fun speakText(text: String) {
        val engine = tts
        if (!isTtsReady || engine == null) {
            Toast.makeText(this, R.string.msg_tts_error, Toast.LENGTH_SHORT).show()
            return
        }

        val localeResult = engine.setLanguage(activeLocale)
        val finalResult = if (
            localeResult == TextToSpeech.LANG_MISSING_DATA ||
            localeResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            engine.setLanguage(formattingLocale)
        } else {
            localeResult
        }

        val selectedLocale = if (
            localeResult == TextToSpeech.LANG_MISSING_DATA ||
            localeResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            formattingLocale
        } else {
            activeLocale
        }

        if (
            finalResult == TextToSpeech.LANG_MISSING_DATA ||
            finalResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            Toast.makeText(this, R.string.msg_tts_unavailable, Toast.LENGTH_SHORT).show()
            return
        }

        applyMaleVoicePreference(engine, selectedLocale)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "utterance_${System.currentTimeMillis()}")
    }

    private fun applyMaleVoicePreference(engine: TextToSpeech, targetLocale: Locale) {
        val localeVoices = engine.voices
            ?.filter {
                it.locale.language.equals(targetLocale.language, ignoreCase = true) &&
                    it.features?.contains(FEATURE_NOT_INSTALLED) != true
            }
            .orEmpty()

        val maleVoice = localeVoices
            .filter { isLikelyMaleVoice(it) }
            .sortedWith(
                compareByDescending<Voice> { it.locale.country.equals(targetLocale.country, ignoreCase = true) }
                    .thenBy { it.isNetworkConnectionRequired }
                    .thenByDescending { it.quality }
            )
            .firstOrNull()

        if (maleVoice != null) {
            engine.voice = maleVoice
            engine.setPitch(1.0f)
            engine.setSpeechRate(1.0f)
        } else {
            // Fall back to a deeper natural register when no installed male voice is exposed.
            engine.setPitch(MALE_FALLBACK_PITCH)
            engine.setSpeechRate(MALE_FALLBACK_RATE)
        }
    }

    private fun isLikelyMaleVoice(voice: Voice): Boolean {
        val lowerName = voice.name.lowercase(Locale.ROOT)
        if (KNOWN_MALE_VOICE_PREFIXES.any { lowerName.startsWith(it) }) {
            return true
        }

        val features = voice.features.orEmpty().map { it.lowercase(Locale.ROOT) }
        val hasMaleFeature = features.any { MALE_TOKEN_REGEX.containsMatchIn(it) && !FEMALE_TOKEN_REGEX.containsMatchIn(it) }
        if (hasMaleFeature) return true

        return MALE_TOKEN_REGEX.containsMatchIn(lowerName) && !FEMALE_TOKEN_REGEX.containsMatchIn(lowerName)
    }

    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.section_phrases), text))
        Toast.makeText(this, getString(R.string.msg_phrase_copied, text), Toast.LENGTH_SHORT).show()
    }

    private fun shareGreeting(text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(sendIntent, getString(R.string.share_chooser_title)))
    }

    private fun syncSelectedLanguageChip() {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        val chipId = if (appLocales.isEmpty) {
            R.id.chipLangSystem
        } else {
            when (appLocales[0]?.language) {
                TAG_ENGLISH -> R.id.chipLangEn
                TAG_TELUGU -> R.id.chipLangTe
                TAG_HINDI -> R.id.chipLangHi
                TAG_TAMIL -> R.id.chipLangTa
                TAG_KANNADA -> R.id.chipLangKn
                else -> R.id.chipLangSystem
            }
        }
        isUpdatingChipSelection = true
        chipGroupLanguages.check(chipId)
        isUpdatingChipSelection = false
    }

    private fun applyAppLocale(languageTag: String) {
        val targetLocales = if (languageTag.isEmpty()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(languageTag)
        }
        if (targetLocales.toLanguageTags() != AppCompatDelegate.getApplicationLocales().toLanguageTags()) {
            AppCompatDelegate.setApplicationLocales(targetLocales)
        }
    }

    private fun openLanguageSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
        } else {
            Intent(Settings.ACTION_LOCALE_SETTINGS)
        }

        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            try {
                startActivity(Intent(Settings.ACTION_LOCALE_SETTINGS))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(this, R.string.msg_settings_unavailable, Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        private const val KEY_PHRASE_SET_INDEX = "phrase_set_index"
        private const val KEY_QUOTE_INDEX = "quote_index"
        private const val KEY_RAW_NAME = "raw_name"
        private const val PHRASES_PER_SET = 5
        private const val SAMPLE_NUMBER = 1_250_000L
        private const val SAMPLE_AMOUNT = 1_250.50
        private const val MALE_FALLBACK_PITCH = 0.80f
        private const val MALE_FALLBACK_RATE = 0.96f
        private const val FEATURE_NOT_INSTALLED = "notInstalled"
        private val KNOWN_MALE_VOICE_PREFIXES = listOf("en-in-x-end", "hi-in-x-hie")
        private val MALE_TOKEN_REGEX = Regex("(^|[-_\\s:=])(male|man|boy)([-_\\s,]|$)")
        private val FEMALE_TOKEN_REGEX = Regex("(^|[-_\\s:=])(female|woman|girl)([-_\\s,]|$)")
        private const val TAG_ENGLISH = "en"
        private const val TAG_TELUGU = "te"
        private const val TAG_HINDI = "hi"
        private const val TAG_TAMIL = "ta"
        private const val TAG_KANNADA = "kn"
    }
}
