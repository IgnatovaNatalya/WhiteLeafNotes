package ru.whiteleaf.notes.domain.use_case.share

import android.content.Context
import android.net.Uri
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import ru.whiteleaf.notes.domain.model.Note
import ru.whiteleaf.notes.domain.model.Notebook
import ru.whiteleaf.notes.domain.repository.EncryptionRepository
import ru.whiteleaf.notes.domain.repository.ExportRepository
import ru.whiteleaf.notes.domain.repository.NotesRepository
import ru.whiteleaf.notes.domain.repository.NotebookRepository
import ru.whiteleaf.notes.domain.repository.UnlockResult
import kotlinx.coroutines.test.runTest
import org.mockito.MockitoAnnotations

/**
 * Тесты для ExportNotebookUseCase с использованием Robolectric.
 * Проверяет экспорт одной записной книжки.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class ExportNotebookUseCaseTest {

    @Mock
    private lateinit var noteRepository: NotesRepository

    @Mock
    private lateinit var notebookRepository: NotebookRepository

    @Mock
    private lateinit var exportRepository: ExportRepository

    @Mock
    private lateinit var encryptionRepository: EncryptionRepository

    private lateinit var useCase: ExportNotebookUseCase
    private lateinit var context: Context

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        useCase = ExportNotebookUseCase(noteRepository, notebookRepository, exportRepository, encryptionRepository)
        context = RuntimeEnvironment.application
    }

    @Test
    fun `should return failure when notebook not found`() = runTest {
        val notebookPath = "nonexistent_notebook"
        `when`(notebookRepository.getNotebookByPath(notebookPath)).thenReturn(null)

        val result = useCase(context, notebookPath)

        assertTrue(result.isFailure)
    }

    @Test
    fun `should export encrypted notebook when unlocked successfully`() = runTest {
        val notebookPath = "encrypted_notebook"
        val notebook = Notebook(notebookPath, System.currentTimeMillis())
        val notes = listOf(Note("1", "Title", "Content", 123L, notebookPath))
        val mockUri = Uri.parse("content://test/uri")

        `when`(notebookRepository.getNotebookByPath(notebookPath)).thenReturn(notebook)
        `when`(encryptionRepository.hasKey(notebookPath)).thenReturn(true)
        `when`(encryptionRepository.unlockNotebook(any(), any(), any(), any())).thenReturn(UnlockResult.Success)
        `when`(noteRepository.getNotes(notebookPath)).thenReturn(notes)
        `when`(exportRepository.createExportZip(any(), any(), any())).thenReturn(mockUri)

        val result = useCase(context, notebookPath)

        assertTrue(result.isSuccess)
        verify(encryptionRepository).unlockNotebook(
            eq(notebookPath),
            eq(context),
            eq("Записная книжка защищена"),
            eq("Для экспорта")
        )
        verify(noteRepository).getNotes(notebookPath)
    }

    @Test
    fun `should return failure when unlock fails`() = runTest {
        val notebookPath = "encrypted_notebook"
        val notebook = Notebook(notebookPath, System.currentTimeMillis())

        `when`(notebookRepository.getNotebookByPath(notebookPath)).thenReturn(notebook)
        `when`(encryptionRepository.hasKey(notebookPath)).thenReturn(true)
        `when`(encryptionRepository.unlockNotebook(any(), any(), any(), any())).thenReturn(UnlockResult.Error(0, "Error"))

        val result = useCase(context, notebookPath)

        assertTrue(result.isFailure)
    }

    @Test
    fun `should return failure when user cancels unlock`() = runTest {
        val notebookPath = "encrypted_notebook"
        val notebook = Notebook(notebookPath, System.currentTimeMillis())

        `when`(notebookRepository.getNotebookByPath(notebookPath)).thenReturn(notebook)
        `when`(encryptionRepository.hasKey(notebookPath)).thenReturn(true)
        `when`(encryptionRepository.unlockNotebook(any(), any(), any(), any())).thenReturn(UnlockResult.UserCancelled)

        val result = useCase(context, notebookPath)

        assertTrue(result.isFailure)
    }

    @Test
    fun `should handle unicode notebook path when encrypted`() = runTest {
        val notebookPath = "записная_книжка"
        val notebook = Notebook(notebookPath, System.currentTimeMillis())
        val notes = listOf(Note("1", "Заголовок", "Содержание", 123L, notebookPath))
        val mockUri = Uri.parse("content://test/uri")

        `when`(notebookRepository.getNotebookByPath(notebookPath)).thenReturn(notebook)
        `when`(encryptionRepository.hasKey(notebookPath)).thenReturn(true)
        `when`(encryptionRepository.unlockNotebook(any(), any(), any(), any())).thenReturn(UnlockResult.Success)
        `when`(noteRepository.getNotes(notebookPath)).thenReturn(notes)
        `when`(exportRepository.createExportZip(any(), any(), any())).thenReturn(mockUri)

        val result = useCase(context, notebookPath)

        assertTrue(result.isSuccess)
    }

    @Test
    fun `should pass password to export repository`() = runTest {
        val notebookPath = "encrypted_notebook"
        val notebook = Notebook(notebookPath, System.currentTimeMillis())
        val notes = listOf(Note("1", "Title", "Content", 123L, notebookPath))
        val password = "secure_password"
        val mockUri = Uri.parse("content://test/uri")

        `when`(notebookRepository.getNotebookByPath(notebookPath)).thenReturn(notebook)
        `when`(encryptionRepository.hasKey(notebookPath)).thenReturn(true)
        `when`(encryptionRepository.unlockNotebook(any(), any(), any(), any())).thenReturn(UnlockResult.Success)
        `when`(noteRepository.getNotes(notebookPath)).thenReturn(notes)
        `when`(exportRepository.createExportZip(any(), any(), any())).thenReturn(mockUri)

        val result = useCase(context, notebookPath, password)

        assertTrue(result.isSuccess)
        verify(exportRepository).createExportZip(eq(notes), eq(listOf(notebook)), eq(password))
    }

    @Test
    fun `should export single note in notebook`() = runTest {
        val notebookPath = "encrypted_notebook"
        val notebook = Notebook(notebookPath, System.currentTimeMillis())
        val notes = listOf(Note("1", "Single Note", "Content", 123L, notebookPath))
        val mockUri = Uri.parse("content://test/uri")

        `when`(notebookRepository.getNotebookByPath(notebookPath)).thenReturn(notebook)
        `when`(encryptionRepository.hasKey(notebookPath)).thenReturn(true)
        `when`(encryptionRepository.unlockNotebook(any(), any(), any(), any())).thenReturn(UnlockResult.Success)
        `when`(noteRepository.getNotes(notebookPath)).thenReturn(notes)
        `when`(exportRepository.createExportZip(any(), any(), any())).thenReturn(mockUri)

        val result = useCase(context, notebookPath)

        assertTrue(result.isSuccess)
    }

    @Test
    fun `should export notebook with empty notes list`() = runTest {
        val notebookPath = "empty_notebook"
        val notebook = Notebook(notebookPath, System.currentTimeMillis())
        val mockUri = Uri.parse("content://test/uri")

        `when`(notebookRepository.getNotebookByPath(notebookPath)).thenReturn(notebook)
        `when`(encryptionRepository.hasKey(notebookPath)).thenReturn(true)
        `when`(encryptionRepository.unlockNotebook(any(), any(), any(), any())).thenReturn(UnlockResult.Success)
        `when`(noteRepository.getNotes(notebookPath)).thenReturn(emptyList())
        `when`(exportRepository.createExportZip(any(), any(), any())).thenReturn(mockUri)

        val result = useCase(context, notebookPath)

        assertTrue(result.isSuccess)
    }

    @Test
    fun `should call progress callback on export start`() = runTest {
        val notebookPath = "encrypted_notebook"
        val notebook = Notebook(notebookPath, System.currentTimeMillis())
        val notes = emptyList<Note>()
        val mockUri = Uri.parse("content://test/uri")
        var callbackCalled = false

        `when`(notebookRepository.getNotebookByPath(notebookPath)).thenReturn(notebook)
        `when`(encryptionRepository.hasKey(notebookPath)).thenReturn(true)
        `when`(encryptionRepository.unlockNotebook(any(), any(), any(), any())).thenReturn(UnlockResult.Success)
        `when`(noteRepository.getNotes(notebookPath)).thenReturn(notes)
        `when`(exportRepository.createExportZip(any(), any(), any())).thenReturn(mockUri)

        val callback = object : ExportProgressCallback {
            override fun onNotebookExportStarted(notebookName: String) {
                callbackCalled = true
                assertEquals(notebookPath, notebookName)
            }
        }

        val result = useCase(context, notebookPath, progressCallback = callback)

        assertTrue(result.isSuccess)
        assertTrue(callbackCalled)
    }

    @Test
    fun `should handle device not secure unlock result`() = runTest {
        val notebookPath = "encrypted_notebook"
        val notebook = Notebook(notebookPath, System.currentTimeMillis())

        `when`(notebookRepository.getNotebookByPath(notebookPath)).thenReturn(notebook)
        `when`(encryptionRepository.hasKey(notebookPath)).thenReturn(true)
        `when`(encryptionRepository.unlockNotebook(any(), any(), any(), any())).thenReturn(UnlockResult.DeviceNotSecure)

        val result = useCase(context, notebookPath)

        assertTrue(result.isFailure)
    }
}
