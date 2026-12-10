package ru.whiteleaf.notes.domain.use_case.encryption

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import ru.whiteleaf.notes.domain.model.Notebook
import ru.whiteleaf.notes.domain.repository.EncryptionRepository
import ru.whiteleaf.notes.domain.repository.NotebookRepository
import kotlinx.coroutines.test.runTest

/**
 * Тесты для CountEncryptedNotebooksUseCase.
 * Проверяет подсчёт зашифрованных блокнотов.
 */
@RunWith(MockitoJUnitRunner::class)
class CountEncryptedNotebooksUseCaseTest {

    @Mock
    private lateinit var notebookRepository: NotebookRepository

    @Mock
    private lateinit var encryptionRepository: EncryptionRepository

    private lateinit var useCase: CountEncryptedNotebooksUseCase

    @Before
    fun setup() {
        useCase = CountEncryptedNotebooksUseCase(notebookRepository, encryptionRepository)
    }

    @Test
    fun `should return 0 when no notebooks exist`() = runTest {
        whenever(notebookRepository.getNotebooks()).thenReturn(emptyList())

        val count = useCase()

        assertEquals(0, count)
    }

    @Test
    fun `should return 0 when all notebooks are not encrypted`() = runTest {
        val notebooks = listOf(
            Notebook("notebook1", System.currentTimeMillis()),
            Notebook("notebook2", System.currentTimeMillis())
        )
        whenever(notebookRepository.getNotebooks()).thenReturn(notebooks)
        whenever(encryptionRepository.hasKey("notebook1")).thenReturn(false)
        whenever(encryptionRepository.hasKey("notebook2")).thenReturn(false)

        val count = useCase()

        assertEquals(0, count)
    }

    @Test
    fun `should return 1 when one notebook is encrypted`() = runTest {
        val notebooks = listOf(
            Notebook("notebook1", System.currentTimeMillis()),
            Notebook("notebook2", System.currentTimeMillis())
        )
        whenever(notebookRepository.getNotebooks()).thenReturn(notebooks)
        whenever(encryptionRepository.hasKey("notebook1")).thenReturn(true)
        whenever(encryptionRepository.hasKey("notebook2")).thenReturn(false)

        val count = useCase()

        assertEquals(1, count)
    }

    @Test
    fun `should return correct count when all notebooks are encrypted`() = runTest {
        val notebooks = listOf(
            Notebook("notebook1", System.currentTimeMillis()),
            Notebook("notebook2", System.currentTimeMillis()),
            Notebook("notebook3", System.currentTimeMillis())
        )
        whenever(notebookRepository.getNotebooks()).thenReturn(notebooks)
        whenever(encryptionRepository.hasKey("notebook1")).thenReturn(true)
        whenever(encryptionRepository.hasKey("notebook2")).thenReturn(true)
        whenever(encryptionRepository.hasKey("notebook3")).thenReturn(true)

        val count = useCase()

        assertEquals(3, count)
    }

    @Test
    fun `should count encrypted notebooks with mixed encryption status`() = runTest {
        val notebooks = listOf(
            Notebook("alpha", System.currentTimeMillis()),
            Notebook("beta", System.currentTimeMillis()),
            Notebook("gamma", System.currentTimeMillis()),
            Notebook("delta", System.currentTimeMillis())
        )
        whenever(notebookRepository.getNotebooks()).thenReturn(notebooks)
        whenever(encryptionRepository.hasKey("alpha")).thenReturn(true)
        whenever(encryptionRepository.hasKey("beta")).thenReturn(false)
        whenever(encryptionRepository.hasKey("gamma")).thenReturn(true)
        whenever(encryptionRepository.hasKey("delta")).thenReturn(false)

        val count = useCase()

        assertEquals(2, count)
    }

    @Test
    fun `should call repository getNotebooks once`() = runTest {
        whenever(notebookRepository.getNotebooks()).thenReturn(emptyList())

        useCase()

        verify(notebookRepository).getNotebooks()
    }

    @Test
    fun `should check hasKey for each notebook`() = runTest {
        val notebooks = listOf(
            Notebook("path1", System.currentTimeMillis()),
            Notebook("path2", System.currentTimeMillis()),
            Notebook("path3", System.currentTimeMillis())
        )
        whenever(notebookRepository.getNotebooks()).thenReturn(notebooks)
        whenever(encryptionRepository.hasKey("path1")).thenReturn(false)
        whenever(encryptionRepository.hasKey("path2")).thenReturn(true)
        whenever(encryptionRepository.hasKey("path3")).thenReturn(false)

        useCase()

        verify(encryptionRepository).hasKey("path1")
        verify(encryptionRepository).hasKey("path2")
        verify(encryptionRepository).hasKey("path3")
    }

    @Test
    fun `should handle single notebook correctly`() = runTest {
        val notebook = Notebook("single", System.currentTimeMillis())
        whenever(notebookRepository.getNotebooks()).thenReturn(listOf(notebook))
        whenever(encryptionRepository.hasKey("single")).thenReturn(true)

        val count = useCase()

        assertEquals(1, count)
    }

    @Test
    fun `should handle single unencrypted notebook correctly`() = runTest {
        val notebook = Notebook("single", System.currentTimeMillis())
        whenever(notebookRepository.getNotebooks()).thenReturn(listOf(notebook))
        whenever(encryptionRepository.hasKey("single")).thenReturn(false)

        val count = useCase()

        assertEquals(0, count)
    }
}
