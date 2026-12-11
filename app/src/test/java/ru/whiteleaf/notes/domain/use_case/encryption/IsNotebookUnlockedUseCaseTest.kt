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
 * Тесты для IsNotebookUnlockedUseCase.
 * Проверяет определение разблокированного состояния блокнота.
 */
@RunWith(MockitoJUnitRunner::class)
class IsNotebookUnlockedUseCaseTest {

    @Mock
    private lateinit var encryptionRepository: EncryptionRepository

    private lateinit var useCase: IsNotebookUnlockedUseCase

    @Before
    fun setup() {
        useCase = IsNotebookUnlockedUseCase(encryptionRepository)
    }

    @Test
    fun `should return true when notebook is unlocked`() {
        val path = "test_notebook"
        whenever(encryptionRepository.isUnlocked(path)).thenReturn(true)

        val result = useCase(path)

        assertTrue(result)
    }

    @Test
    fun `should return false when notebook is locked`() {
        val path = "test_notebook"
        whenever(encryptionRepository.isUnlocked(path)).thenReturn(false)

        val result = useCase(path)

        assertFalse(result)
    }

    @Test
    fun `should return true for unicode path when unlocked`() {
        val path = "записная_книжка"
        whenever(encryptionRepository.isUnlocked(path)).thenReturn(true)

        val result = useCase(path)

        assertTrue(result)
    }

    @Test
    fun `should return false for unicode path when locked`() {
        val path = "записная_книжка"
        whenever(encryptionRepository.isUnlocked(path)).thenReturn(false)

        val result = useCase(path)

        assertFalse(result)
    }

    @Test
    fun `should return true for special characters path when unlocked`() {
        val path = "test-notebook_123"
        whenever(encryptionRepository.isUnlocked(path)).thenReturn(true)

        val result = useCase(path)

        assertTrue(result)
    }

    @Test
    fun `should return false for special characters path when locked`() {
        val path = "test-notebook_123"
        whenever(encryptionRepository.isUnlocked(path)).thenReturn(false)

        val result = useCase(path)

        assertFalse(result)
    }
}
