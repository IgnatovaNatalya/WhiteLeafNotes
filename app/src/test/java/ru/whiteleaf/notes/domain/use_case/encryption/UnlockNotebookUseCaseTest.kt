package ru.whiteleaf.notes.domain.use_case.encryption

import android.content.Context
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.mockito.Mock
import org.mockito.kotlin.verify
import ru.whiteleaf.notes.domain.repository.EncryptionRepository
import kotlinx.coroutines.test.runTest
import org.mockito.MockitoAnnotations

/**
 * Тесты для UnlockNotebookUseCase.
 * Проверяет разблокировку одного и нескольких блокнотов.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class UnlockNotebookUseCaseTest {

    @Mock
    private lateinit var encryptionRepository: EncryptionRepository

    private lateinit var useCase: UnlockNotebookUseCase
    private lateinit var context: Context

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        useCase = UnlockNotebookUseCase(encryptionRepository)
        context = RuntimeEnvironment.application
    }

    @Test
    fun `should call encryptionRepository unlockNotebook with correct path`() = runTest {
        val path = "test_notebook"

        useCase(path, context)

        verify(encryptionRepository).unlockNotebook(path, context, "Записная книжка защищена", "Для просмотра")
    }

    @Test
    fun `should call encryptionRepository unlockNotebook with custom title and reason`() = runTest {
        val path = "test_notebook"

        useCase(path, context, "Заголовок", "Причина")

        verify(encryptionRepository).unlockNotebook(path, context, "Заголовок", "Причина")
    }

    @Test
    fun `should call encryptionRepository unlockNotebook with unicode path`() = runTest {
        val path = "записная_книжка"

        useCase(path, context)

        verify(encryptionRepository).unlockNotebook(path, context, "Записная книжка защищена", "Для просмотра")
    }

    @Test
    fun `should call encryptionRepository unlockNotebook with special characters`() = runTest {
        val path = "test-notebook_123"

        useCase(path, context)

        verify(encryptionRepository).unlockNotebook(path, context, "Записная книжка защищена", "Для просмотра")
    }

    @Test
    fun `should call encryptionRepository unlockNotebooks with list of paths`() = runTest {
        val paths = listOf("notebook1", "notebook2")

        useCase(paths, context)

        verify(encryptionRepository).unlockNotebooks(paths, context, "Записные книжки защищены", "Для просмотра")
    }

    @Test
    fun `should call encryptionRepository unlockNotebooks with unicode paths`() = runTest {
        val paths = listOf("записная_книжка", "другая_книжка")

        useCase(paths, context)

        verify(encryptionRepository).unlockNotebooks(paths, context, "Записные книжки защищены", "Для просмотра")
    }

    @Test
    fun `should call encryptionRepository unlockNotebooks with custom title and reason`() = runTest {
        val paths = listOf("notebook1", "notebook2")

        useCase(paths, context, "Кастомный заголовок", "Кастомная причина")

        verify(encryptionRepository).unlockNotebooks(paths, context, "Кастомный заголовок", "Кастомная причина")
    }
}
