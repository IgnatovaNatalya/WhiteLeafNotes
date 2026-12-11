package ru.whiteleaf.notes.domain.use_case.encryption

import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.verify
import ru.whiteleaf.notes.domain.repository.EncryptionRepository

/**
 * Тесты для DeleteKeyForNotebookUseCase.
 * Проверяет удаление ключа шифрования для блокнота.
 */
@RunWith(MockitoJUnitRunner::class)
class DeleteKeyForNotebookUseCaseTest {

    @Mock
    private lateinit var encryptionRepository: EncryptionRepository

    private lateinit var useCase: DeleteKeyForNotebookUseCase

    @Before
    fun setup() {
        useCase = DeleteKeyForNotebookUseCase(encryptionRepository)
    }

    @Test
    fun `should call encryptionRepository deleteKeyForNotebook with correct path`() {
        val path = "notebooks/test_notebook"

        useCase(path)

        verify(encryptionRepository).deleteKeyForNotebook(path)
    }

    @Test
    fun `should call encryptionRepository deleteKeyForNotebook with empty path`() {
        val path = ""

        useCase(path)

        verify(encryptionRepository).deleteKeyForNotebook(path)
    }

    @Test
    fun `should call encryptionRepository deleteKeyForNotebook with unicode path`() {
        val path = "notebooks/записная_книжка"

        useCase(path)

        verify(encryptionRepository).deleteKeyForNotebook(path)
    }

    @Test
    fun `should call encryptionRepository deleteKeyForNotebook with special characters`() {
        val path = "notebooks/test-notebook_123"

        useCase(path)

        verify(encryptionRepository).deleteKeyForNotebook(path)
    }
}
