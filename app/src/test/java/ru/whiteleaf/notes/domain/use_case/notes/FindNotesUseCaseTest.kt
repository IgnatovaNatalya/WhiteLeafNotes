package ru.whiteleaf.notes.domain.use_case.notes

import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.*
import ru.whiteleaf.notes.domain.model.Notebook
import ru.whiteleaf.notes.domain.repository.NotesRepository
import kotlinx.coroutines.test.runTest
import org.mockito.Mockito.lenient

/**
 * Тесты для FindNotesUseCase.
 * Проверяет что use case правильно делегирует вызовы в repository.
 */
@RunWith(MockitoJUnitRunner::class)
class FindNotesUseCaseTest {

    @Mock
    private lateinit var repository: NotesRepository

    private lateinit var useCase: FindNotesUseCase

    @Before
    fun setup() {
        useCase = FindNotesUseCase(repository)
    }

    @Test
    fun `should call repository findNotes with query`() = runTest {
        val query = "test"
        lenient().`when`(repository.findNotes(any(), any(), any(), any())).thenReturn(emptyList())

        useCase(query = query)

        verify(repository).findNotes(null, query, emptyList(), false)
    }

    @Test
    fun `should call repository findNotes with notebookPath`() = runTest {
        val notebookPath = "test_notebook"
        val query = "test"
        lenient().`when`(repository.findNotes(any(), any(), any(), any())).thenReturn(emptyList())

        useCase(notebookPath = notebookPath, query = query)

        verify(repository).findNotes(notebookPath, query, emptyList(), false)
    }

    @Test
    fun `should pass notebooks list to repository`() = runTest {
        val query = "test"
        val notebooks = listOf(
            Notebook(
                path = "notebook1",
                createdAt = 0L,
                isPinned = true
            )
        )
        lenient().`when`(repository.findNotes(any(), any(), any(), any())).thenReturn(emptyList())

        useCase(query = query, notebooks = notebooks)

        verify(repository).findNotes(null, query, notebooks, false)
    }

    @Test
    fun `should pass searchInProtected flag to repository`() = runTest {
        val query = "test"
        lenient().`when`(repository.findNotes(any(), any(), any(), any())).thenReturn(emptyList())

        useCase(query = query, searchInProtected = true)

        verify(repository).findNotes(null, query, emptyList(), true)
    }

    @Test
    fun `should handle null notebookPath`() = runTest {
        val query = "test"
        lenient().`when`(repository.findNotes(any(), any(), any(), any())).thenReturn(emptyList())

        useCase(notebookPath = null, query = query)

        verify(repository).findNotes(null, query, emptyList(), false)
    }

    @Test
    fun `should handle unicode query`() = runTest {
        val query = "поиск"
        lenient().`when`(repository.findNotes(any(), any(), any(), any())).thenReturn(emptyList())

        useCase(query = query)

        verify(repository).findNotes(null, query, emptyList(), false)
    }

    @Test
    fun `should pass all parameters together`() = runTest {
        val notebookPath = "test_notebook"
        val query = "test"
        val notebooks = listOf(
            Notebook(
                path = "notebook1",
                createdAt = 0L,
                isPinned = true
            )
        )
        val searchInProtected = true
        lenient().`when`(repository.findNotes(any(), any(), any(), any())).thenReturn(emptyList())

        useCase(
            notebookPath = notebookPath,
            query = query,
            notebooks = notebooks,
            searchInProtected = searchInProtected
        )

        verify(repository).findNotes(notebookPath, query, notebooks, searchInProtected)
    }

    @Test
    fun `should handle empty notebooks list`() = runTest {
        val query = "test"
        val notebooks = emptyList<Notebook>()
        lenient().`when`(repository.findNotes(any(), any(), any(), any())).thenReturn(emptyList())

        useCase(query = query, notebooks = notebooks)

        verify(repository).findNotes(null, query, notebooks, false)
    }

    @Test
    fun `should handle special characters in query`() = runTest {
        val query = "test-query_123"
        lenient().`when`(repository.findNotes(any(), any(), any(), any())).thenReturn(emptyList())

        useCase(query = query)

        verify(repository).findNotes(null, query, emptyList(), false)
    }
}
