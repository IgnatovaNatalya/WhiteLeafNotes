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
 * Тесты для GetNotesListUseCase.
 * Проверяет получение списка заметок из repository.
 */
@RunWith(MockitoJUnitRunner::class)
class GetNotesListUseCaseTest {

    @Mock
    private lateinit var repository: NotesRepository

    private lateinit var useCase: GetNotesListUseCase

    @Before
    fun setup() {
        useCase = GetNotesListUseCase(repository)
    }

    @Test
    fun `should call repository getNotesList with null path`() = runTest {
        lenient().`when`(repository.getNotesList(null)).thenReturn(emptyList())

        useCase(null)

        verify(repository).getNotesList(null)
    }

    @Test
    fun `should call repository getNotesList with notebookPath`() = runTest {
        val notebookPath = "test_notebook"
        lenient().`when`(repository.getNotesList(any())).thenReturn(emptyList())

        useCase(notebookPath)

        verify(repository).getNotesList(notebookPath)
    }

    @Test
    fun `should return list of notes from repository`() = runTest {
        val notebookPath = "test_notebook"
        val notes = listOf(
            Note("1", "Title1", "Content1", 1000L, notebookPath),
            Note("2", "Title2", "Content2", 2000L, notebookPath)
        )
        lenient().`when`(repository.getNotesList(notebookPath)).thenReturn(notes)

        val result = useCase(notebookPath)

        assertEquals(2, result.size)
        assertEquals("1", result[0].id)
        assertEquals("2", result[1].id)
    }

    @Test
    fun `should return empty list when no notes`() = runTest {
        val notebookPath = "empty_notebook"
        lenient().`when`(repository.getNotesList(notebookPath)).thenReturn(emptyList())

        val result = useCase(notebookPath)

        assertTrue(result.isEmpty())
    }

    @Test
    fun `should handle unicode notebookPath`() = runTest {
        val notebookPath = "записная_книжка"
        val note = Note("1", "Заголовок", "Содержание", 123L, notebookPath)
        lenient().`when`(repository.getNotesList(notebookPath)).thenReturn(listOf(note))

        val result = useCase(notebookPath)

        assertEquals(1, result.size)
        assertEquals("Заголовок", result[0].title)
    }
}
