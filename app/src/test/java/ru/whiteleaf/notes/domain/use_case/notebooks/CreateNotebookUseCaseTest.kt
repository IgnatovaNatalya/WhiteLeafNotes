package ru.whiteleaf.notes.domain.use_case.notebooks

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import ru.whiteleaf.notes.domain.model.Notebook
import ru.whiteleaf.notes.domain.repository.NotebookRepository
import kotlinx.coroutines.test.runTest

/**
 * Тесты для CreateNotebookUseCase.
 * Проверяет создание новой записной книжки.
 */
@RunWith(MockitoJUnitRunner::class)
class CreateNotebookUseCaseTest {

    @Mock
    private lateinit var repository: NotebookRepository

    private lateinit var useCase: CreateNotebookUseCase

    @Before
    fun setup() {
        useCase = CreateNotebookUseCase(repository)
    }

    @Test
    fun `should call repository createNotebook with correct name`() = runTest {
        val name = "test_notebook"

        useCase(name)

        verify(repository).createNotebook(name)
    }

    @Test
    fun `should return created notebook from repository`() = runTest {
        val name = "test_notebook"
        val expected = Notebook(name, 1000)
        whenever(repository.createNotebook(name)).thenReturn(expected)

        val result = useCase(name)

        assertEquals(expected, result)
    }

    @Test
    fun `should create notebook with unicode name`() = runTest {
        val name = "записная_книжка"
        val expected = Notebook(name, 2000)
        whenever(repository.createNotebook(name)).thenReturn(expected)

        val result = useCase(name)

        assertEquals(name, result.path)
    }

    @Test
    fun `should create notebook with special characters in name`() = runTest {
        val name = "test-notebook_123"
        val expected = Notebook(name, 3000)
        whenever(repository.createNotebook(name)).thenReturn(expected)

        val result = useCase(name)

        assertEquals(name, result.path)
    }

    @Test
    fun `should create notebook with spaces in name`() = runTest {
        val name = "my notebook"
        val expected = Notebook(name, 4000)
        whenever(repository.createNotebook(name)).thenReturn(expected)

        val result = useCase(name)

        assertEquals(name, result.path)
    }
}
