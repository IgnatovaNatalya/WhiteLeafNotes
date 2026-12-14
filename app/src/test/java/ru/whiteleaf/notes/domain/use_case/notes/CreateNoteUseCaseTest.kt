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
import kotlinx.coroutines.test.runTest

/**
 * Тесты для CreateNoteUseCase.
 * Проверяет создание новой заметки.
 */
@RunWith(MockitoJUnitRunner::class)
class CreateNoteUseCaseTest {

    @Mock
    private lateinit var repository: NotesRepository

    private lateinit var useCase: CreateNoteUseCase

    @Before
    fun setup() {
        useCase = CreateNoteUseCase(repository)
    }

    @Test
    fun `should call repository saveNote with created note`() = runTest {
        whenever(repository.saveNote(any())).thenAnswer { }

        useCase()

        verify(repository).saveNote(any())
    }

    @Test
    fun `should create note with empty title`() = runTest {
        whenever(repository.saveNote(any())).thenAnswer { }

        val result = useCase()

        assertEquals("", result.title)
    }

    @Test
    fun `should create note with empty content`() = runTest {
        whenever(repository.saveNote(any())).thenAnswer { }

        val result = useCase()

        assertEquals("", result.content)
    }

    @Test
    fun `should create note with null notebookPath when not specified`() = runTest {
        whenever(repository.saveNote(any())).thenAnswer { }

        val result = useCase()

        assertNull(result.notebookPath)
    }

    @Test
    fun `should create note with specified notebookPath`() = runTest {
        val notebookPath = "test_notebook"
        whenever(repository.saveNote(any())).thenAnswer { }

        val result = useCase(notebookPath)

        assertEquals(notebookPath, result.notebookPath)
    }

    @Test
    fun `should create note with unicode notebookPath`() = runTest {
        val notebookPath = "записная_книжка"
        whenever(repository.saveNote(any())).thenAnswer { }

        val result = useCase(notebookPath)

        assertEquals(notebookPath, result.notebookPath)
    }

    @Test
    fun `should create note with special characters in notebookPath`() = runTest {
        val notebookPath = "test-notebook_123"
        whenever(repository.saveNote(any())).thenAnswer { }

        val result = useCase(notebookPath)

        assertEquals(notebookPath, result.notebookPath)
    }

    @Test
    fun `should generate note id`() = runTest {
        whenever(repository.saveNote(any())).thenAnswer { }

        val result = useCase()

        assertNotNull(result.id)
        assertTrue(result.id.isNotEmpty())
    }
}
