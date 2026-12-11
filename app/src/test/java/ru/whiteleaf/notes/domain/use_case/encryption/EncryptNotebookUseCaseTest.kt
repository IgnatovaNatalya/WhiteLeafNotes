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
 * Тесты для EncryptNotebookUseCase.
 * Проверяет шифрование всех заметок блокнота.
 */
@RunWith(MockitoJUnitRunner::class)
class EncryptNotebookUseCaseTest {

    @Mock
    private lateinit var repository: NotesRepository

    private lateinit var useCase: EncryptNotebookUseCase

    @Before
    fun setup() {
        useCase = EncryptNotebookUseCase(repository)
    }

    @Test
    fun `should call repository encryptAllNotes with correct path`() = runTest {
        val path = "test_notebook"

        useCase(path)

        verify(repository).encryptAllNotes(path)
    }

    @Test
    fun `should call repository encryptAllNotes with unicode path`() = runTest {
        val path = "записная_книжка"

        useCase(path)

        verify(repository).encryptAllNotes(path)
    }

    @Test
    fun `should call repository encryptAllNotes with special characters`() = runTest {
        val path = "test-notebook_123"

        useCase(path)

        verify(repository).encryptAllNotes(path)
    }
}
