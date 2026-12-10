package ru.whiteleaf.notes.domain.use_case.encryption

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import ru.whiteleaf.notes.domain.repository.EncryptionRepository

/**
 * Тесты для CreateKeyForNotebookUseCase.
 * Проверяет создание ключа шифрования для блокнота.
 */
@RunWith(MockitoJUnitRunner::class)
class CreateKeyForNotebookUseCaseTest {

    @Mock
    private lateinit var encryptionRepository: EncryptionRepository

    private lateinit var useCase: CreateKeyForNotebookUseCase

    @Before
    fun setup() {
        useCase = CreateKeyForNotebookUseCase(encryptionRepository)
    }

    @Test
    fun `should call encryptionRepository createKeyForNotebook with correct path`() {
        val path = "notebooks/test_notebook"

        useCase(path)

        verify(encryptionRepository).createKeyForNotebook(path)
    }

    @Test
    fun `should call encryptionRepository createKeyForNotebook with empty path`() {
        val path = ""

        useCase(path)

        verify(encryptionRepository).createKeyForNotebook(path)
    }

    @Test
    fun `should call encryptionRepository createKeyForNotebook with unicode path`() {
        val path = "notebooks/записная_книжка"

        useCase(path)

        verify(encryptionRepository).createKeyForNotebook(path)
    }

    @Test
    fun `should call encryptionRepository createKeyForNotebook with long path`() {
        val path = "notebooks/very/long/nested/path/to/notebook/with/deep/structure"

        useCase(path)

        verify(encryptionRepository).createKeyForNotebook(path)
    }

    @Test
    fun `should pass special characters in path`() {
        val path = "notebooks/test-notebook_123"

        useCase(path)

        verify(encryptionRepository).createKeyForNotebook(path)
    }
}
