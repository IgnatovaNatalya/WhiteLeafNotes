package ru.whiteleaf.notes.domain.use_case.encryption

import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.verify
import ru.whiteleaf.notes.domain.repository.NotesRepository
import kotlinx.coroutines.test.runTest

/**
 * Тесты для DecryptNotebookUseCase.
 * Проверяет дешифровку всех заметок блокнота.
 */
@RunWith(MockitoJUnitRunner::class)
class DecryptNotebookUseCaseTest {

    @Mock
    private lateinit var repository: NotesRepository

    private lateinit var useCase: DecryptNotebookUseCase

    @Before
    fun setup() {
        useCase = DecryptNotebookUseCase(repository)
    }

    @Test
    fun `should call repository decryptAllNotes with correct path`() = runTest {
        val path = "notebooks/test_notebook"

        useCase(path)

        verify(repository).decryptAllNotes(path)
    }

    @Test
    fun `should call repository decryptAllNotes with empty path`() = runTest {
        val path = ""

        useCase(path)

        verify(repository).decryptAllNotes(path)
    }

    @Test
    fun `should call repository decryptAllNotes with unicode path`() = runTest {
        val path = "notebooks/записная_книжка"

        useCase(path)

        verify(repository).decryptAllNotes(path)
    }

    @Test
    fun `should call repository decryptAllNotes with special characters`() = runTest {
        val path = "notebooks/test-notebook_123"

        useCase(path)

        verify(repository).decryptAllNotes(path)
    }
}
