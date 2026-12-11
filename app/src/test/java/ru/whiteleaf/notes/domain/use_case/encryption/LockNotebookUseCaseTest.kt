package ru.whiteleaf.notes.domain.use_case.encryption

import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.verify
import ru.whiteleaf.notes.domain.repository.EncryptionRepository

/**
 * Тесты для LockNotebookUseCase.
 * Проверяет блокировку блокнота (сброс флага разблокировки).
 */
@RunWith(MockitoJUnitRunner::class)
class LockNotebookUseCaseTest {

    @Mock
    private lateinit var encryptionRepository: EncryptionRepository

    private lateinit var useCase: LockNotebookUseCase

    @Before
    fun setup() {
        useCase = LockNotebookUseCase(encryptionRepository)
    }

    @Test
    fun `should call encryptionRepository clearUnlockedFlag with correct path`() {
        val path = "test_notebook"

        useCase(path)

        verify(encryptionRepository).clearUnlockedFlag(path)
    }

    @Test
    fun `should call encryptionRepository clearUnlockedFlag with unicode path`() {
        val path = "записная_книжка"

        useCase(path)

        verify(encryptionRepository).clearUnlockedFlag(path)
    }

    @Test
    fun `should call encryptionRepository clearUnlockedFlag with special characters`() {
        val path = "test-notebook_123"

        useCase(path)

        verify(encryptionRepository).clearUnlockedFlag(path)
    }
}
