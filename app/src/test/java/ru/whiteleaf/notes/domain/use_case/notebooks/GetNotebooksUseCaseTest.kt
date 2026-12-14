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
 * Тесты для GetNotebooksUseCase.
 * Проверяет получение списка блокнотов.
 */
@RunWith(MockitoJUnitRunner::class)
class GetNotebooksUseCaseTest {

    @Mock
    private lateinit var repository: NotebookRepository

    private lateinit var useCase: GetNotebooksUseCase

    @Before
    fun setup() {
        useCase = GetNotebooksUseCase(repository)
    }

    @Test
    fun `should return list of notebooks from repository`() = runTest {
        val notebooks = listOf(
            Notebook("notebook1", 1000),
            Notebook("notebook2", 2000),
            Notebook("notebook3", 3000)
        )
        whenever(repository.getNotebooks()).thenReturn(notebooks)

        val result = useCase()

        assertEquals(3, result.size)
        assertEquals("notebook1", result[0].path)
        assertEquals("notebook2", result[1].path)
        assertEquals("notebook3", result[2].path)
    }

    @Test
    fun `should return empty list when repository returns empty`() = runTest {
        whenever(repository.getNotebooks()).thenReturn(emptyList())

        val result = useCase()

        assertTrue(result.isEmpty())
    }

    @Test
    fun `should call repository getNotebooks`() = runTest {
        whenever(repository.getNotebooks()).thenReturn(emptyList())

        useCase()

        verify(repository).getNotebooks()
    }

    @Test
    fun `should return single notebook when repository returns one`() = runTest {
        val notebook = Notebook("single", 12345)
        whenever(repository.getNotebooks()).thenReturn(listOf(notebook))

        val result = useCase()

        assertEquals(1, result.size)
        assertEquals("single", result[0].path)
    }

    @Test
    fun `should return notebooks with unicode names`() = runTest {
        val notebooks = listOf(
            Notebook("записная_книжка", 1000),
            Notebook("другая_книжка", 2000)
        )
        whenever(repository.getNotebooks()).thenReturn(notebooks)

        val result = useCase()

        assertEquals(2, result.size)
        assertEquals("записная_книжка", result[0].path)
    }
}
