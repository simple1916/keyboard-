package com.example.data

import com.example.engine.AmharicTransliterator
import com.example.engine.ContentSafetyFilter
import com.example.model.KeyboardLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class QineRepository(private val database: QineDatabase) {

    private val dictionaryDao = database.dictionaryDao()
    private val clipboardDao = database.clipboardDao()
    private val quickPhraseDao = database.quickPhraseDao()
    private val seedMutex = Mutex()
    @Volatile
    private var seeded = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun ensureSeeded() {
        if (seeded) return
        seedMutex.withLock {
            if (seeded) return
            if (dictionaryDao.getWordCount() == 0) {
                dictionaryDao.insertAll(DictionarySeedData.buildSeedWords())
            }
            if (quickPhraseDao.count() == 0) {
                quickPhraseDao.insertAll(DictionarySeedData.buildSeedQuickPhrases())
            }
            // Purge any previously saved blocked/inappropriate user words
            dictionaryDao.getUserAddedWords()
                .filter { ContentSafetyFilter.isBlocked(it.word) || ContentSafetyFilter.isBlocked(it.searchKey) }
                .forEach { dictionaryDao.deleteWordById(it.id) }
            seeded = true
        }
    }

    suspend fun getSuggestions(
        language: KeyboardLanguage,
        rawInput: String,
        limit: Int = 6
    ): List<String> {
        ensureSeeded()
        val query = rawInput.trim()
        if (query.isEmpty() || ContentSafetyFilter.isBlocked(query)) return emptyList()

        val dbLang = when (language) {
            KeyboardLanguage.AMHARIC_PHONETIC, KeyboardLanguage.AMHARIC_FIDEL -> "am"
            KeyboardLanguage.AFAN_OROMO -> "om"
            KeyboardLanguage.ENGLISH -> "en"
        }

        val results = linkedSetOf<String>()

        if (language == KeyboardLanguage.AMHARIC_PHONETIC) {
            val primaryGeez = AmharicTransliterator.transliterate(query)
            if (primaryGeez.isNotBlank() && !ContentSafetyFilter.isBlocked(primaryGeez)) {
                results.add(primaryGeez)
            }
            val byLatin = dictionaryDao.findSuggestions("am", query.lowercase(), limit * 2)
            byLatin
                .filterNot { ContentSafetyFilter.isBlocked(it.word) || ContentSafetyFilter.isBlocked(it.searchKey) }
                .forEach { results.add(it.word) }

            if (primaryGeez.isNotBlank()) {
                val byGeez = dictionaryDao.findSuggestions("am", primaryGeez, limit * 2)
                byGeez
                    .filterNot { ContentSafetyFilter.isBlocked(it.word) || ContentSafetyFilter.isBlocked(it.searchKey) }
                    .forEach { results.add(it.word) }
            }
        } else {
            val matches = dictionaryDao.findSuggestions(dbLang, query.lowercase(), limit * 2)
            val preserveUpper = query.firstOrNull()?.isUpperCase() == true &&
                language != KeyboardLanguage.AMHARIC_FIDEL
            matches
                .filterNot { ContentSafetyFilter.isBlocked(it.word) || ContentSafetyFilter.isBlocked(it.searchKey) }
                .forEach { entity ->
                    val word = if (preserveUpper && entity.word.firstOrNull()?.isLowerCase() == true) {
                        entity.word.replaceFirstChar { it.uppercaseChar() }
                    } else {
                        entity.word
                    }
                    results.add(word)
                }
        }

        return results.filterNot { ContentSafetyFilter.isBlocked(it) }.take(limit)
    }

    fun learnWordAsync(language: KeyboardLanguage, word: String, latinHint: String = "") {
        val clean = word.trim()
        if (clean.length < 2) return
        if (ContentSafetyFilter.isBlocked(clean) || ContentSafetyFilter.isBlocked(latinHint)) {
            return
        }
        val dbLang = when (language) {
            KeyboardLanguage.AMHARIC_PHONETIC, KeyboardLanguage.AMHARIC_FIDEL -> "am"
            KeyboardLanguage.AFAN_OROMO -> "om"
            KeyboardLanguage.ENGLISH -> "en"
        }
        scope.launch {
            ensureSeeded()
            dictionaryDao.boostWordFrequency(dbLang, clean)
            val searchKey = latinHint.ifBlank { clean }.lowercase()
            if (ContentSafetyFilter.isBlocked(searchKey)) return@launch
            dictionaryDao.insertAll(
                listOf(
                    DictionaryWordEntity(
                        languageCode = dbLang,
                        word = clean,
                        searchKey = searchKey,
                        frequency = 350,
                        isUserAdded = true
                    )
                )
            )
        }
    }

    fun observeWords(languageCode: String, query: String): Flow<List<DictionaryWordEntity>> {
        return if (query.isBlank()) {
            dictionaryDao.observeWordsByLanguage(languageCode)
        } else {
            dictionaryDao.searchWords(languageCode, query.trim())
        }
    }

    fun observeLanguageCounts(): Flow<List<LanguageWordCount>> =
        dictionaryDao.observeLanguageCounts()

    suspend fun addCustomWord(languageCode: String, word: String, latinHint: String): Boolean {
        ensureSeeded()
        val trimmed = word.trim()
        if (trimmed.isEmpty()) return false
        if (ContentSafetyFilter.isBlocked(trimmed) || ContentSafetyFilter.isBlocked(latinHint)) {
            return false
        }
        val key = latinHint.trim().ifBlank { trimmed }.lowercase()
        dictionaryDao.insertOrReplace(
            DictionaryWordEntity(
                languageCode = languageCode,
                word = trimmed,
                searchKey = key,
                frequency = 950,
                isUserAdded = true
            )
        )
        return true
    }

    suspend fun deleteWord(id: Int) {
        dictionaryDao.deleteWordById(id)
    }

    // Clipboard
    fun observeClipboard(): Flow<List<ClipboardEntryEntity>> = clipboardDao.observeAll()

    suspend fun saveClipboardEntry(content: String) {
        val clean = content.trim()
        if (clean.isEmpty() || ContentSafetyFilter.isBlocked(clean)) return
        clipboardDao.deleteDuplicates(clean)
        clipboardDao.insert(ClipboardEntryEntity(content = clean))
    }

    suspend fun toggleClipboardPin(id: Int, pinned: Boolean) = clipboardDao.setPinned(id, pinned)

    suspend fun deleteClipboardEntry(id: Int) = clipboardDao.deleteById(id)

    suspend fun clearUnpinnedClipboard() = clipboardDao.clearUnpinned()

    // Quick Phrases
    fun observeQuickPhrases(): Flow<List<QuickPhraseEntity>> = quickPhraseDao.observeAll()

    suspend fun addQuickPhrase(languageCode: String, title: String, content: String) {
        if (title.isBlank() || content.isBlank()) return
        if (ContentSafetyFilter.isBlocked(title) || ContentSafetyFilter.isBlocked(content)) return
        quickPhraseDao.insert(
            QuickPhraseEntity(
                languageCode = languageCode,
                title = title.trim(),
                content = content.trim()
            )
        )
    }

    suspend fun deleteQuickPhrase(id: Int) = quickPhraseDao.deleteById(id)
}
