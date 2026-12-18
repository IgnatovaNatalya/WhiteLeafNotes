package ru.whiteleaf.notes.domain.use_case.scroll

import android.content.Context
import android.content.SharedPreferences
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import ru.whiteleaf.notes.domain.repository.NotesRepository
import kotlinx.coroutines.test.runTest
import ru.whiteleaf.notes.domain.model.Note
import ru.whiteleaf.notes.domain.model.NoteFound
import ru.whiteleaf.notes.domain.model.Notebook
import android.net.Uri

/**
 * Тесты для ClearScrollPositionsUseCase.
 * Проверяет удаление устаревших позиций скролла.
 * 
 * Примечание: ключи скролла имеют формат note_scroll_pos_<notebookPath>_<noteId>,
 * где notebookPath не должен содержать '_' т.к. используется indexOf('_') для разбора.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class ClearScrollPositionsUseCaseTest {

    private lateinit var context: Context
    private lateinit var prefs: SharedPreferences
    private lateinit var useCase: ClearScrollPositionsUseCase

    private val existingNotes = mutableSetOf<String>()

    @Before
    fun setup() {
        context = RuntimeEnvironment.application
        prefs = context.getSharedPreferences("test_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        existingNotes.clear()
        val fakeRepository = object : NotesRepository {
            override suspend fun existsNote(notebookPath: String?, noteId: String): Boolean {
                return notebookPath != null && existingNotes.contains("$notebookPath:$noteId")
            }

            override suspend fun getNote(noteId: String, notebookPath: String?): Note = throw UnsupportedOperationException()
            override suspend fun getNotes(notebookPath: String?): List<Note> = emptyList()
            override suspend fun getNotesList(notebookPath: String?): List<Note> = emptyList()
            override suspend fun saveNote(note: Note) {}
            override suspend fun deleteNote(note: Note) {}
            override suspend fun moveNote(note: Note, targetNotebookPath: String?) {}
            override suspend fun renameNote(note: Note, newName: String): Note = note
            override suspend fun shareNoteFile(note: Note): Uri? = null
            override suspend fun getAllNotes(notebooks: List<Notebook>): List<Note> = emptyList()
            override suspend fun updateNoteDate(note: Note, newTimestamp: Long) {}
            override suspend fun moveNoteToMonth(note: Note, year: Int, month: Int) {}
            override suspend fun encryptAllNotes(notebookPath: String) {}
            override suspend fun decryptAllNotes(notebookPath: String) {}
            override suspend fun getRecentNoteTitle(notebookPath: String?, noteId: String): String = ""
            override suspend fun findNotes(notebookPath: String?, query: String, notebooks: List<Notebook>, searchInProtected: Boolean): List<NoteFound> = emptyList()
        }
        useCase = ClearScrollPositionsUseCase(prefs, fakeRepository)
    }

    private fun SharedPreferences.putInt(key: String, value: Int) {
        edit().putInt(key, value).commit()
    }

    private fun SharedPreferences.putString(key: String, value: String?) {
        edit().putString(key, value).commit()
    }

    private fun addExistingNote(notebookPath: String, noteId: String) {
        existingNotes.add("$notebookPath:$noteId")
    }

    @Test
    fun `should not remove scroll positions for existing notes`() = runTest {
        addExistingNote("test", "1")
        addExistingNote("test", "2")
        prefs.putInt("note_scroll_pos_test_1", 100)
        prefs.putInt("note_scroll_pos_test_2", 200)

        useCase()

        assertTrue("Key 1 should still exist", prefs.contains("note_scroll_pos_test_1"))
        assertTrue("Key 2 should still exist", prefs.contains("note_scroll_pos_test_2"))
        assertEquals(100, prefs.getInt("note_scroll_pos_test_1", -1))
        assertEquals(200, prefs.getInt("note_scroll_pos_test_2", -1))
    }

    @Test
    fun `should remove scroll positions for non-existing notes`() = runTest {
        prefs.putInt("note_scroll_pos_test_1", 100)
        prefs.putInt("note_scroll_pos_test_2", 200)

        useCase()

        // Ключи удалены, getInt возвращает default (-1)
        assertFalse("Key 1 should be removed", prefs.contains("note_scroll_pos_test_1"))
        assertFalse("Key 2 should be removed", prefs.contains("note_scroll_pos_test_2"))
    }

    @Test
    fun `should remove scroll positions with value 0`() = runTest {
        addExistingNote("test", "2")
        prefs.putInt("note_scroll_pos_test_1", 0)
        prefs.putInt("note_scroll_pos_test_2", 100)

        useCase()

        // Ключ с значением 0 должен быть удалён
        assertFalse("Key 1 should be removed", prefs.contains("note_scroll_pos_test_1"))
        // Ключ с существующей заметкой должен остаться
        assertTrue("Key 2 should still exist", prefs.contains("note_scroll_pos_test_2"))
        assertEquals(100, prefs.getInt("note_scroll_pos_test_2", -1))
    }

    @Test
    fun `should remove malformed scroll position keys`() = runTest {
        addExistingNote("test", "1")
        prefs.putInt("note_scroll_pos_malformed", 100)
        prefs.putInt("note_scroll_pos_test_1", 100)

        useCase()

        // Невалидный ключ должен быть удалён
        assertFalse("Malformed key should be removed", prefs.contains("note_scroll_pos_malformed"))
        // Валидный ключ с существующей заметкой должен остаться
        assertTrue("Key 1 should still exist", prefs.contains("note_scroll_pos_test_1"))
        assertEquals(100, prefs.getInt("note_scroll_pos_test_1", -1))
    }

    @Test
    fun `should skip non-scroll-position keys`() = runTest {
        addExistingNote("test", "1")
        prefs.putString("some_other_key", "value")
        prefs.putInt("note_scroll_pos_test_1", 100)

        useCase()

        assertEquals("value", prefs.getString("some_other_key", null))
        assertTrue("Key 1 should still exist", prefs.contains("note_scroll_pos_test_1"))
        assertEquals(100, prefs.getInt("note_scroll_pos_test_1", -1))
    }

    @Test
    fun `should handle empty preferences`() = runTest {
        useCase()
        assertTrue(prefs.all.isEmpty())
    }

    @Test
    fun `should handle unicode notebook path in key`() = runTest {
        prefs.putInt("note_scroll_pos_записная_книжка_1", 100)

        useCase()

        // Ключ должен быть удалён (заметка не существует)
        assertFalse("Key should be removed", prefs.contains("note_scroll_pos_записная_книжка_1"))
    }

    @Test
    fun `should handle special characters in notebook path`() = runTest {
        prefs.putInt("note_scroll_pos_test-notebook_1", 100)

        useCase()

        // Ключ должен быть удалён (заметка не существует)
        assertFalse("Key should be removed", prefs.contains("note_scroll_pos_test-notebook_1"))
    }

    @Test
    fun `should remove mixed valid and invalid entries`() = runTest {
        addExistingNote("test", "2")
        addExistingNote("test", "3")
        prefs.putInt("note_scroll_pos_test_1", 0)
        prefs.putInt("note_scroll_pos_test_2", 100)
        prefs.putInt("note_scroll_pos_malformed", 200)
        prefs.putInt("note_scroll_pos_test_3", 150)

        useCase()

        // Ключ с value 0 должен быть удалён
        assertFalse("Key 1 should be removed", prefs.contains("note_scroll_pos_test_1"))
        // Ключ с существующей заметкой должен остаться
        assertTrue("Key 2 should still exist", prefs.contains("note_scroll_pos_test_2"))
        assertEquals(100, prefs.getInt("note_scroll_pos_test_2", -1))
        // Невалидный ключ должен быть удалён
        assertFalse("Malformed key should be removed", prefs.contains("note_scroll_pos_malformed"))
        // Ключ с существующей заметкой должен остаться
        assertTrue("Key 3 should still exist", prefs.contains("note_scroll_pos_test_3"))
        assertEquals(150, prefs.getInt("note_scroll_pos_test_3", -1))
    }

    @Test
    fun `should not call remove when no entries to remove`() = runTest {
        val initialSize = prefs.all.size
        useCase()
        assertEquals(initialSize, prefs.all.size)
    }
}
