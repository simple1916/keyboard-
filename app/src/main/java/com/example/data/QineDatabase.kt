package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "dictionary_words",
    indices = [
        Index(value = ["languageCode", "searchKey"]),
        Index(value = ["languageCode", "word"], unique = true)
    ]
)
data class DictionaryWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val languageCode: String, // "en", "om", "am"
    val word: String,
    val searchKey: String,
    val frequency: Int = 100,
    val isUserAdded: Boolean = false
)

@Entity(tableName = "clipboard_entries")
data class ClipboardEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false
)

@Entity(tableName = "quick_phrases")
data class QuickPhraseEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val languageCode: String,
    val title: String,
    val content: String
)

@Dao
interface DictionaryDao {
    @Query("SELECT COUNT(*) FROM dictionary_words")
    suspend fun getWordCount(): Int

    @Query(
        """
        SELECT * FROM dictionary_words
        WHERE languageCode = :languageCode
          AND (searchKey LIKE :prefix || '%' OR word LIKE :prefix || '%')
        ORDER BY isUserAdded DESC, frequency DESC, LENGTH(word) ASC
        LIMIT :limit
        """
    )
    suspend fun findSuggestions(
        languageCode: String,
        prefix: String,
        limit: Int = 14
    ): List<DictionaryWordEntity>

    @Query(
        """
        SELECT * FROM dictionary_words
        WHERE languageCode = :languageCode
          AND (searchKey LIKE '%' || :fragment || '%' OR word LIKE '%' || :fragment || '%')
        ORDER BY isUserAdded DESC, frequency DESC, LENGTH(word) ASC
        LIMIT :limit
        """
    )
    suspend fun findBroadSuggestions(
        languageCode: String,
        fragment: String,
        limit: Int = 12
    ): List<DictionaryWordEntity>

    @Query(
        """
        SELECT * FROM dictionary_words
        WHERE languageCode = :languageCode
        ORDER BY isUserAdded DESC, frequency DESC, word ASC
        """
    )
    fun observeWordsByLanguage(languageCode: String): Flow<List<DictionaryWordEntity>>

    @Query(
        """
        SELECT * FROM dictionary_words
        WHERE languageCode = :languageCode
          AND (word LIKE '%' || :query || '%' OR searchKey LIKE '%' || :query || '%')
        ORDER BY isUserAdded DESC, frequency DESC, word ASC
        LIMIT 120
        """
    )
    fun searchWords(languageCode: String, query: String): Flow<List<DictionaryWordEntity>>

    @Query("SELECT languageCode, COUNT(*) as count FROM dictionary_words GROUP BY languageCode")
    fun observeLanguageCounts(): Flow<List<LanguageWordCount>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(words: List<DictionaryWordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(word: DictionaryWordEntity)

    @Query("UPDATE dictionary_words SET frequency = frequency + 5 WHERE languageCode = :languageCode AND word = :word")
    suspend fun boostWordFrequency(languageCode: String, word: String)

    @Query("SELECT * FROM dictionary_words WHERE isUserAdded = 1")
    suspend fun getUserAddedWords(): List<DictionaryWordEntity>

    @Query("DELETE FROM dictionary_words WHERE id = :id")
    suspend fun deleteWordById(id: Int)
}

data class LanguageWordCount(
    val languageCode: String,
    val count: Int
)

@Dao
interface ClipboardDao {
    @Query("SELECT * FROM clipboard_entries ORDER BY isPinned DESC, createdAt DESC LIMIT 40")
    fun observeAll(): Flow<List<ClipboardEntryEntity>>

    @Query("SELECT * FROM clipboard_entries ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatest(): ClipboardEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ClipboardEntryEntity)

    @Query("DELETE FROM clipboard_entries WHERE content = :content AND isPinned = 0")
    suspend fun deleteDuplicates(content: String)

    @Query("UPDATE clipboard_entries SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Int, pinned: Boolean)

    @Query("DELETE FROM clipboard_entries WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM clipboard_entries WHERE isPinned = 0")
    suspend fun clearUnpinned()
}

@Dao
interface QuickPhraseDao {
    @Query("SELECT COUNT(*) FROM quick_phrases")
    suspend fun count(): Int

    @Query("SELECT * FROM quick_phrases ORDER BY id ASC")
    fun observeAll(): Flow<List<QuickPhraseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<QuickPhraseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: QuickPhraseEntity)

    @Query("DELETE FROM quick_phrases WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Database(
    entities = [
        DictionaryWordEntity::class,
        ClipboardEntryEntity::class,
        QuickPhraseEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class QineDatabase : RoomDatabase() {
    abstract fun dictionaryDao(): DictionaryDao
    abstract fun clipboardDao(): ClipboardDao
    abstract fun quickPhraseDao(): QuickPhraseDao

    companion object {
        @Volatile
        private var INSTANCE: QineDatabase? = null

        fun getInstance(context: Context): QineDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QineDatabase::class.java,
                    "qine_keyboard_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
