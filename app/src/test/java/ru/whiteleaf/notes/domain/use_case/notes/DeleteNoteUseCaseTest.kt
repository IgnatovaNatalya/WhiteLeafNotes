package ru.whiteleaf.notes.domain.use_case.notes

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.any
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import ru.whiteleaf.notes.domain.model.Note
import ru.whiteleaf.notes.domain.repository.NotesRepository
import ru.whiteleaf.notes.domain.repository.PreferencesRepository
import kotlinx.coroutines.test.runTest

/**
 * Тесты для DeleteNoteUseCase.
 * Проверяет удаление заметки и сопутствующие операции с preferences.
 */
@RunWith(MockitoJUnitRunner::class)
class DeleteNoteUseCaseTest {

    @Mock
    private lateinit var repository: NotesRepository

    @Mock
    private lateinit var preferencesRepository: PreferencesRepository

    private lateinit var useCase: DeleteNoteUseCase

    @Before
    fun setup() {
        useCase = DeleteNoteUseCase(repository, preferencesRepository)
    }

    @Test
    fun `should call repository deleteNote`() = runTest {
        val note = Note("1", "Title", "Content", 123L, null)
        whenever(repository.deleteNote(any())).thenAnswer { }

        useCase(note)

        verify(repository).deleteNote(note)
    }

    @Test
    fun `should call preferences removeRecentNote`() = runTest {
        val note = Note("1", "Title", "Content", 123L, null)
        whenever(repository.deleteNote(any())).thenAnswer { }

        useCase(note)

        verify(preferencesRepository).removeRecentNote(note.id, note.notebookPath)
    }

    @Test
    fun `should call preferences clearNoteScrollPosition`() = runTest {
        val note = Note("1", "Title", "Content", 123L, null)
        whenever(repository.deleteNote(any())).thenAnswer { }

        useCase(note)

        verify(preferencesRepository).clearNoteScrollPosition(note.id, note.notebookPath ?: "")
    }

    @Test
    fun `should handle null notebookPath`() = runTest {
        val note = Note("test_id", "Title", "Content", 123L, null)
        whenever(repository.deleteNote(any())).thenAnswer { }

        useCase(note)

        verify(preferencesRepository).clearNoteScrollPosition("test_id", "")
        verify(preferencesRepository).removeRecentNote("test_id", null)
    }

    @Test
    fun `should handle note with specified notebookPath`() = runTest {
        val notebookPath = "test_notebook"
        val note = Note("1", "Title", "Content", 123L, notebookPath)
        whenever(repository.deleteNote(any())).thenAnswer { }

        useCase(note)

        verify(preferencesRepository).removeRecentNote("1", notebookPath)
        verify(preferencesRepository).clearNoteScrollPosition("1", notebookPath)
    }

    @Test
    fun `should handle unicode notebookPath`() = runTest {
        val notebookPath = "записная_книжка"
        val note = Note("unicode_id", "Title", "Content", 123L, notebookPath)
        whenever(repository.deleteNote(any())).thenAnswer { }

        useCase(note)

        verify(preferencesRepository).removeRecentNote("unicode_id", notebookPath)
        verify(preferencesRepository).clearNoteScrollPosition("unicode_id", notebookPath)
    }

    @Test
    fun `should handle special characters in note id`() = runTest {
        val noteId = "note_with-special_chars_123"
        val note = Note(noteId, "Title", "Content", 123L, null)
        whenever(repository.deleteNote(any())).thenAnswer { }

        useCase(note)

        verify(preferencesRepository).removeRecentNote(noteId, null)
        verify(preferencesRepository).clearNoteScrollPosition(noteId, "")
    }

    @Test
    fun `should execute all operations in correct order`() = runTest {
        val note = Note("1", "Title", "Content", 123L, "test_notebook")
        var removeRecentCalled = false
        var clearScrollCalled = false
        var deleteCalled = false

        whenever(preferencesRepository.removeRecentNote(any(), any())).thenAnswer {
            removeRecentCalled = true
        }
        whenever(preferencesRepository.clearNoteScrollPosition(any(), any())).thenAnswer {
            assertTrue("removeRecentNote should be called before clearNoteScrollPosition", removeRecentCalled)
            clearScrollCalled = true
        }
        whenever(repository.deleteNote(any())).thenAnswer {
            assertTrue("clearNoteScrollPosition should be called before deleteNote", clearScrollCalled)
            deleteCalled = true
        }

        useCase(note)

        assertTrue("removeRecentNote should be called", removeRecentCalled)
        assertTrue("clearNoteScrollPosition should be called", clearScrollCalled)
        assertTrue("deleteNote should be called", deleteCalled)
    }
}
