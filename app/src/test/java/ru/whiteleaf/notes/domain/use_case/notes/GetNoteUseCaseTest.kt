package ru.whiteleaf.notes.domain.use_case.notes

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.*
import ru.whiteleaf.notes.domain.model.Note
import ru.whiteleaf.notes.domain.repository.NotesRepository
import kotlinx.coroutines.test.runTest
import org.mockito.Mockito.lenient

/**
 * Тесты для GetNoteUseCase.
 * Проверяет получение одной заметки из repository.
 */
@RunWith(MockitoJUnitRunner::class)
class GetNoteUseCaseTest {

    @Mock
    private lateinit var repository: NotesRepository

    private lateinit var useCase: GetNoteUseCase

    @Before
    fun setup() {
        useCase = GetNoteUseCase(repository)
    }

    @Test
    fun `should call repository getNote with noteId and null notebookPath`() = runTest {
        val note = Note("1", "Title", "Content", 123L, null)
        lenient().`when`(repository.getNote(any(), any())).thenReturn(note)

        useCase("1", null)

        verify(repository).getNote("1", null)
    }

    @Test
    fun `should call repository getNote with noteId and notebookPath`() = runTest {
        val note = Note("1", "Title", "Content", 123L, "test_notebook")
        lenient().`when`(repository.getNote(any(), any())).thenReturn(note)

        useCase("1", "test_notebook")

        verify(repository).getNote("1", "test_notebook")
    }

    @Test
    fun `should return note from repository`() = runTest {
        val note = Note("test_id", "Test Title", "Test Content", 1234567890L, "notebook1")
        lenient().`when`(repository.getNote("test_id", "notebook1")).thenReturn(note)

        val result = useCase("test_id", "notebook1")

        assertEquals("test_id", result.id)
        assertEquals("Test Title", result.title)
        assertEquals("Test Content", result.content)
        assertEquals(1234567890L, result.modifiedAt)
        assertEquals("notebook1", result.notebookPath)
    }

    @Test
    fun `should handle unicode notebookPath`() = runTest {
        val note = Note("1", "Заголовок", "Содержание", 123L, "записная_книжка")
        lenient().`when`(repository.getNote("1", "записная_книжка")).thenReturn(note)

        val result = useCase("1", "записная_книжка")

        assertEquals("Заголовок", result.title)
        assertEquals("записная_книжка", result.notebookPath)
    }

    @Test
    fun `should handle special characters in noteId`() = runTest {
        val noteId = "note_with-special_chars_123"
        val note = Note(noteId, "Title", "Content", 123L, null)
        lenient().`when`(repository.getNote(eq(noteId), isNull())).thenReturn(note)

        val result = useCase(noteId, null)

        assertEquals(noteId, result.id)
    }
}
