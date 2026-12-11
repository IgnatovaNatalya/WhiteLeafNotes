package ru.whiteleaf.notes.domain.use_case.encryption

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.whenever
import ru.whiteleaf.notes.domain.repository.EncryptionRepository

/**
 * Тесты для IsNotebookProtectedUseCase.
 * Проверяет определение защищённости блокнота.
 */
@RunWith(MockitoJUnitRunner::class)
class IsNotebookProtectedUseCaseTest {

    @Mock
    private lateinit var encryptionRepository: EncryptionRepository

    private lateinit var useCase: IsNotebookProtectedUseCase

    @Before
    fun setup() {
        useCase = IsNotebookProtectedUseCase(encryptionRepository)
    }

    @Test
    fun `should return true when notebook has key`() {
        val path = "test_notebook"
        whenever(encryptionRepository.hasKey(path)).thenReturn(true)

        val result = useCase(path)

        assertTrue(result)
    }

    @Test
    fun `should return false when notebook has no key`() {
        val path = "test_notebook"
        whenever(encryptionRepository.hasKey(path)).thenReturn(false)

        val result = useCase(path)

        assertFalse(result)
    }

    @Test
    fun `should return true for unicode path with key`() {
        val path = "записная_книжка"
        whenever(encryptionRepository.hasKey(path)).thenReturn(true)

        val result = useCase(path)

        assertTrue(result)
    }

    @Test
    fun `should return false for special characters path without key`() {
        val path = "test-notebook_123"
        whenever(encryptionRepository.hasKey(path)).thenReturn(false)

        val result = useCase(path)

        assertFalse(result)
    }

    @Test
    fun `should return true for special characters path with key`() {
        val path = "test-notebook_123"
        whenever(encryptionRepository.hasKey(path)).thenReturn(true)

        val result = useCase(path)

        assertTrue(result)
    }
}
