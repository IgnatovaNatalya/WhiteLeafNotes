package ru.whiteleaf.notes.domain.use_case.scroll

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import ru.whiteleaf.notes.domain.interactor.SettingsInteractor
import ru.whiteleaf.notes.domain.model.Note
import ru.whiteleaf.notes.domain.repository.PreferencesRepository

/**
 * Unit-тесты на сохранение и восстановление scroll position заметок.
 * Проверяет:
 * 1. Позиция сохраняется и восстанавливается корректно
 * 2. Разные заметки имеют разные позиции
 * 3. Позиция 0 не сохраняется (оптимизация)
 * 4. Позиция восстанавливается из preferences при повторном чтении
 */
class ScrollPositionSaveRestoreTest {

    private lateinit var settingsInteractor: SettingsInteractor
    private lateinit var mockPreferences: MockPreferencesRepository

    @Before
    fun setup() {
        mockPreferences = MockPreferencesRepository()
        settingsInteractor = SettingsInteractor(mockPreferences)
    }

    @Test
    fun `save and restore scroll position should return same value`() {
        // Given: заметка с noteId="note_123" в блокноте "test"
        val noteId = "note_123"
        val notebookPath = "test"
        val scrollY = 450

        // When: сохраняем позицию
        settingsInteractor.saveNoteScrollPosition(noteId, notebookPath, scrollY)

        // Then: восстанавливаем и проверяем
        val restored = settingsInteractor.getNoteScrollPosition(noteId, notebookPath)
        assertEquals("Scroll position should be restored to the saved value", scrollY, restored)
    }

    @Test
    fun `get scroll position should return null when not saved`() {
        val noteId = "note_new"
        val notebookPath = "test"

        val result = settingsInteractor.getNoteScrollPosition(noteId, notebookPath)
        assertNull("Scroll position should be null when never saved", result)
    }

    @Test
    fun `different notes should have independent scroll positions`() {
        // Given: две разные заметки
        val noteId1 = "note_A"
        val noteId2 = "note_B"
        val notebookPath = "test"
        val scrollY1 = 100
        val scrollY2 = 800

        // When: сохраняем разные позиции
        settingsInteractor.saveNoteScrollPosition(noteId1, notebookPath, scrollY1)
        settingsInteractor.saveNoteScrollPosition(noteId2, notebookPath, scrollY2)

        // Then: каждая восстанавливается независимо
        val restored1 = settingsInteractor.getNoteScrollPosition(noteId1, notebookPath)
        val restored2 = settingsInteractor.getNoteScrollPosition(noteId2, notebookPath)

        assertEquals("Note A scroll position should match saved value", scrollY1, restored1)
        assertEquals("Note B scroll position should match saved value", scrollY2, restored2)
        assertNotEquals("Different notes should have different scroll positions", scrollY1, scrollY2)
    }

    @Test
    fun `same note in different notebooks should have independent scroll positions`() {
        // Given: одна заметка в разных блокнотах
        val noteId = "note_123"
        val path1 = "notebook_alpha"
        val path2 = "notebook_beta"
        val scrollY1 = 200
        val scrollY2 = 600

        // When: сохраняем позиции для разных блокнотов
        settingsInteractor.saveNoteScrollPosition(noteId, path1, scrollY1)
        settingsInteractor.saveNoteScrollPosition(noteId, path2, scrollY2)

        // Then: каждая позиция восстанавливается отдельно
        val restored1 = settingsInteractor.getNoteScrollPosition(noteId, path1)
        val restored2 = settingsInteractor.getNoteScrollPosition(noteId, path2)

        assertEquals("Scroll position for notebook alpha should match", scrollY1, restored1)
        assertEquals("Scroll position for notebook beta should match", scrollY2, restored2)
    }

    @Test
    fun `updating scroll position should overwrite previous value`() {
        val noteId = "note_update"
        val notebookPath = "test"
        val initialScrollY = 100
        val updatedScrollY = 500

        // When: сохраняем начальную позицию
        settingsInteractor.saveNoteScrollPosition(noteId, notebookPath, initialScrollY)

        // Then: начальная позиция восстановлена
        assertEquals(initialScrollY, settingsInteractor.getNoteScrollPosition(noteId, notebookPath))

        // When: обновляем позицию
        settingsInteractor.saveNoteScrollPosition(noteId, notebookPath, updatedScrollY)

        // Then: восстановлена новая позиция
        assertEquals(updatedScrollY, settingsInteractor.getNoteScrollPosition(noteId, notebookPath))
    }

    @Test
    fun `scroll position 0 should not be saved when key does not exist (optimization)`() {
        val noteId = "note_zero"
        val notebookPath = "test"

        // When: сохраняем позицию 0 (ключ ещё не создан)
        settingsInteractor.saveNoteScrollPosition(noteId, notebookPath, 0)

        // Then: позиция не сохраняется (оптимизация — 0 это дефолт)
        val result = settingsInteractor.getNoteScrollPosition(noteId, notebookPath)
        assertNull("Scroll position 0 should not be saved when key doesn't exist (optimization)", result)
    }

    @Test
    fun `scroll position 0 should be restored when explicitly set`() {
        val noteId = "note_zero_explicit"
        val notebookPath = "test"

        // Given: сначала сохраняем ненулевую позицию (создаём ключ)
        settingsInteractor.saveNoteScrollPosition(noteId, notebookPath, 100)

        // When: обновляем на 0
        settingsInteractor.saveNoteScrollPosition(noteId, notebookPath, 0)

        // Then: 0 сохраняется так как ключ уже существует
        val result = settingsInteractor.getNoteScrollPosition(noteId, notebookPath)
        assertEquals(0, result)
    }

    @Test
    fun `large scroll position should be saved and restored correctly`() {
        val noteId = "note_large"
        val notebookPath = "test"
        val largeScrollY = 50000 // Очень длинная заметка

        settingsInteractor.saveNoteScrollPosition(noteId, notebookPath, largeScrollY)

        val restored = settingsInteractor.getNoteScrollPosition(noteId, notebookPath)
        assertEquals("Large scroll position should be preserved", largeScrollY, restored)
    }

    /**
     * Mock PreferencesRepository для тестов.
     * Хранит данные в памяти (HashMap), имитируя SharedPreferences.
     */
    private class MockPreferencesRepository : PreferencesRepository {

        private val data = mutableMapOf<String, Any?>()
        private var lastOpenedNotebook: String? = null
        private var recentNotes: List<ru.whiteleaf.notes.data.model.RecentNote> = emptyList()

        override fun saveLastOpenedNotebook(notebookPath: String) {
            lastOpenedNotebook = notebookPath
        }

        override fun getLastOpenedNotebook(): String? = lastOpenedNotebook

        override fun pinNotebook(notebookPath: String) {
            data["notebook_pinned_$notebookPath"] = true
        }

        override fun unpinNotebook(notebookPath: String) {
            data["notebook_pinned_$notebookPath"] = false
        }

        override fun isNotebookPinned(notebookPath: String): Boolean {
            return data["notebook_pinned_$notebookPath"] as? Boolean ?: false
        }

        override fun saveViewMode(notebookPath: String, isPlannerMode: Boolean) {
            data["view_mode_planner_$notebookPath"] = isPlannerMode
        }

        override fun getViewMode(notebookPath: String, default: Boolean): Boolean {
            return data["view_mode_planner_$notebookPath"] as? Boolean ?: default
        }

        override fun saveRecentNote(note: Note) {
            val recent = ru.whiteleaf.notes.data.model.RecentNote(
                id = note.id,
                recentTitle = note.title,
                notebookPath = note.notebookPath
            )
            recentNotes = recentNotes + recent
        }

        override fun getRecentNotes(): List<ru.whiteleaf.notes.data.model.RecentNote> = recentNotes

        override fun removeRecentNote(noteId: String, notebookPath: String?) {
            recentNotes = recentNotes.filterNot { it.id == noteId }
        }

        override fun updateRecentEntry(oldNote: Note, newNote: Note): Boolean {
            val index = recentNotes.indexOfFirst { it.id == oldNote.id }
            if (index >= 0) {
                recentNotes = recentNotes.toMutableList().also { it[index] = it[index].copy(recentTitle = newNote.title) }
                return true
            }
            return false
        }

        override fun saveNoteScrollPosition(noteId: String, notebookPath: String, scrollPosition: Int) {
            if (scrollPosition == 0 && !data.contains("scroll_${notebookPath}_$noteId")) return
            data["scroll_${notebookPath}_$noteId"] = scrollPosition
        }

        override fun getNoteScrollPosition(noteId: String, notebookPath: String): Int? {
            val key = "scroll_${notebookPath}_$noteId"
            return data[key] as? Int
        }

        override fun clearNoteScrollPosition(noteId: String, notebookPath: String) {
            data.remove("scroll_${notebookPath}_$noteId")
        }

        override fun updateNotebookPreferences(oldPath: String, newPath: String) {
            val keysToMove = data.keys.filter { (it.startsWith("notebook_pinned_") && it.contains(oldPath)) || (it.startsWith("view_mode_planner_") && it.contains(oldPath)) }
            for (key in keysToMove) {
                val value = data[key]
                if (value != null) {
                    val newKey = key.replace(oldPath, newPath)
                    data[newKey] = value
                    data.remove(key)
                }
            }
        }

        override fun removeNotebookPreferences(notebookPath: String) {
            data.keys.filter { it.contains(notebookPath) }.forEach { data.remove(it) }
        }

        override fun updateNoteScrollPosition(oldNote: Note, newNote: Note) {
            val oldKey = "scroll_${oldNote.notebookPath}_${oldNote.id}"
            val newKey = "scroll_${newNote.notebookPath}_${newNote.id}"
            if (data.containsKey(oldKey)) {
                data[newKey] = data[oldKey]
                data.remove(oldKey)
            }
        }

        override fun updateRecentNoteNotebookPath(noteId: String, oldNotebookPath: String?, newNotebookPath: String?): Boolean {
            val index = recentNotes.indexOfFirst { it.id == noteId }
            if (index >= 0) {
                recentNotes = recentNotes.toMutableList().also { it[index] = it[index].copy(notebookPath = newNotebookPath) }
                return true
            }
            return false
        }

        override fun removeRecentNotesByNotebookPath(notebookPath: String) {
            recentNotes = recentNotes.filter { it.notebookPath != notebookPath }
        }

        override fun updateNotebookPathInRecent(oldNotebookPath: String?, newNotebookPath: String?) {
            recentNotes = recentNotes.map { note ->
                if (note.notebookPath == oldNotebookPath) note.copy(notebookPath = newNotebookPath) else note
            }
        }
    }
}
