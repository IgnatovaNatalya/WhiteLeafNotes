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
 * Тесты для ExportAllNotesUseCase с использованием Robolectric.
 * Проверяет экспорт всех заметок из всех блокнотов.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class ExportAllNotesUseCaseTest {

    @Mock
    private lateinit var noteRepository: NotesRepository

    @Mock
    private lateinit var notebookRepository: NotebookRepository

    @Mock
    private lateinit var exportRepository: ExportRepository

    @Mock
    private lateinit var encryptionRepository: EncryptionRepository

    private lateinit var useCase: ExportAllNotesUseCase
    private lateinit var context: Context

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        useCase = ExportAllNotesUseCase(noteRepository, notebookRepository, exportRepository, encryptionRepository)
        context = RuntimeEnvironment.application
    }

    @Test
    fun `should export all notes from all notebooks when no encryption`() = runTest {
        val notebooks = listOf(
            Notebook("notebook1", 1000L),
            Notebook("notebook2", 2000L)
        )
        val notes1 = listOf(Note("1", "Title1", "Content1", 100L, "notebook1"))
        val notes2 = listOf(Note("2", "Title2", "Content2", 200L, "notebook2"))
        val rootNotes = listOf(Note("3", "Root", "Content", 300L, null))
        val mockUri = Uri.parse("content://test/uri")

        `when`(notebookRepository.getNotebooks()).thenReturn(notebooks)
        `when`(encryptionRepository.hasKey("notebook1")).thenReturn(false)
        `when`(encryptionRepository.hasKey("notebook2")).thenReturn(false)
        `when`(noteRepository.getNotes("notebook1")).thenReturn(notes1)
        `when`(noteRepository.getNotes("notebook2")).thenReturn(notes2)
        `when`(noteRepository.getNotes(null)).thenReturn(rootNotes)
        `when`(exportRepository.createExportZip(any(), any(), any())).thenReturn(mockUri)

        val result = useCase(context, exportEncrypted = false)

        assertTrue(result.isSuccess)
    }

    @Test
    fun `should skip encrypted notebooks when exportEncrypted is false`() = runTest {
        val notebooks = listOf(
            Notebook("protected", 1000L),
            Notebook("open", 2000L)
        )
        val notesOpen = listOf(Note("1", "Title", "Content", 100L, "open"))
        val rootNotes = emptyList<Note>()
        val mockUri = Uri.parse("content://test/uri")

        `when`(notebookRepository.getNotebooks()).thenReturn(notebooks)
        `when`(encryptionRepository.hasKey("protected")).thenReturn(true)
        `when`(encryptionRepository.hasKey("open")).thenReturn(false)
        `when`(noteRepository.getNotes("protected")).thenReturn(emptyList())
        `when`(noteRepository.getNotes("open")).thenReturn(notesOpen)
        `when`(noteRepository.getNotes(null)).thenReturn(rootNotes)
        `when`(exportRepository.createExportZip(any(), any(), any())).thenReturn(mockUri)

        val result = useCase(context, exportEncrypted = false)

        assertTrue(result.isSuccess)
        verify(encryptionRepository).hasKey("protected")

    }

    @Test
    fun `should export encrypted notebooks when exportEncrypted is true and unlocked`() = runTest {
        val notebooks = listOf(Notebook("protected", 1000L))
        val notes = listOf(Note("1", "Title", "Content", 100L, "protected"))
        val mockUri = Uri.parse("content://test/uri")

        `when`(notebookRepository.getNotebooks()).thenReturn(notebooks)
        `when`(encryptionRepository.hasKey("protected")).thenReturn(true)
        `when`(encryptionRepository.unlockNotebook(any(), any(), any(), any())).thenReturn(UnlockResult.Success)
        `when`(noteRepository.getNotes("protected")).thenReturn(notes)
        `when`(noteRepository.getNotes(null)).thenReturn(emptyList())
        `when`(exportRepository.createExportZip(any(), any(), any())).thenReturn(mockUri)

        val result = useCase(context, exportEncrypted = true)

        assertTrue(result.isSuccess)
        verify(encryptionRepository).unlockNotebook(
            eq("protected"),
            eq(context),
            eq("Экспорт защищенной книжки «protected»"),
            eq("Для экспорта")
        )
    }

    @Test
    fun `should skip encrypted notebooks when unlock fails`() = runTest {
        val notebooks = listOf(Notebook("protected", 1000L))
        val mockUri = Uri.parse("content://test/uri")

        `when`(notebookRepository.getNotebooks()).thenReturn(notebooks)
        `when`(encryptionRepository.hasKey("protected")).thenReturn(true)
        `when`(encryptionRepository.unlockNotebook(any(), any(), any(), any())).thenReturn(UnlockResult.Error(0, "Error"))
        `when`(noteRepository.getNotes(null)).thenReturn(emptyList())
        `when`(exportRepository.createExportZip(any(), any(), any())).thenReturn(mockUri)

        val result = useCase(context, exportEncrypted = true)

        assertTrue(result.isSuccess)
    }

    @Test
    fun `should skip encrypted notebooks when user cancels unlock`() = runTest {
        val notebooks = listOf(Notebook("protected", 1000L))
        val mockUri = Uri.parse("content://test/uri")

        `when`(notebookRepository.getNotebooks()).thenReturn(notebooks)
        `when`(encryptionRepository.hasKey("protected")).thenReturn(true)
        `when`(encryptionRepository.unlockNotebook(any(), any(), any(), any())).thenReturn(UnlockResult.UserCancelled)
        `when`(noteRepository.getNotes(null)).thenReturn(emptyList())
        `when`(exportRepository.createExportZip(any(), any(), any())).thenReturn(mockUri)

        val result = useCase(context, exportEncrypted = true)

        assertTrue(result.isSuccess)
    }

    @Test
    fun `should export root notes along with notebook notes`() = runTest {
        val notebooks = listOf(Notebook("notebook1", 1000L))
        val notes = listOf(Note("1", "Title", "Content", 100L, "notebook1"))
        val rootNotes = listOf(Note("2", "Root", "Content", 200L, null))
        val mockUri = Uri.parse("content://test/uri")

        `when`(notebookRepository.getNotebooks()).thenReturn(notebooks)
        `when`(encryptionRepository.hasKey("notebook1")).thenReturn(false)
        `when`(noteRepository.getNotes("notebook1")).thenReturn(notes)
        `when`(noteRepository.getNotes(null)).thenReturn(rootNotes)
        `when`(exportRepository.createExportZip(any(), any(), any())).thenReturn(mockUri)

        val result = useCase(context, exportEncrypted = false)

        assertTrue(result.isSuccess)
        verify(noteRepository).getNotes(null)
    }

    @Test
    fun `should handle empty notebooks list`() = runTest {
        val mockUri = Uri.parse("content://test/uri")

        `when`(notebookRepository.getNotebooks()).thenReturn(emptyList())
        `when`(noteRepository.getNotes(null)).thenReturn(emptyList())
        `when`(exportRepository.createExportZip(any(), any(), any())).thenReturn(mockUri)

        val result = useCase(context, exportEncrypted = false)

        assertTrue(result.isSuccess)
    }

    @Test
    fun `should call progress callback for each notebook`() = runTest {
        val notebooks = listOf(
            Notebook("notebook1", 1000L),
            Notebook("notebook2", 2000L)
        )
        val mockUri = Uri.parse("content://test/uri")
        var callbacksCount = 0

        `when`(notebookRepository.getNotebooks()).thenReturn(notebooks)
        `when`(encryptionRepository.hasKey("notebook1")).thenReturn(false)
        `when`(encryptionRepository.hasKey("notebook2")).thenReturn(false)
        `when`(noteRepository.getNotes("notebook1")).thenReturn(emptyList())
        `when`(noteRepository.getNotes("notebook2")).thenReturn(emptyList())
        `when`(noteRepository.getNotes(null)).thenReturn(emptyList())
        `when`(exportRepository.createExportZip(any(), any(), any())).thenReturn(mockUri)

        val callback = object : ExportProgressCallback {
            override fun onNotebookExportStarted(notebookName: String) {
                callbacksCount++
            }
        }

        val result = useCase(context, exportEncrypted = false, progressCallback = callback)

        assertTrue(result.isSuccess)
        // Should be called for each notebook + root notes
        assertTrue(callbacksCount >= 2)
    }

    @Test
    fun `should handle unicode notebook names`() = runTest {
        val notebooks = listOf(Notebook("записная_книжка", 1000L))
        val notes = listOf(Note("1", "Заголовок", "Содержание", 100L, "записная_книжка"))
        val mockUri = Uri.parse("content://test/uri")

        `when`(notebookRepository.getNotebooks()).thenReturn(notebooks)
        `when`(encryptionRepository.hasKey("записная_книжка")).thenReturn(false)
        `when`(noteRepository.getNotes("записная_книжка")).thenReturn(notes)
        `when`(noteRepository.getNotes(null)).thenReturn(emptyList())
        `when`(exportRepository.createExportZip(any(), any(), any())).thenReturn(mockUri)

        val result = useCase(context, exportEncrypted = false)

        assertTrue(result.isSuccess)
    }

    @Test
    fun `should return failure when export throws exception`() = runTest {
        val notebooks = emptyList<Notebook>()

        `when`(notebookRepository.getNotebooks()).thenReturn(notebooks)
        `when`(noteRepository.getNotes(null)).thenThrow(RuntimeException("Export failed"))

        val result = useCase(context, exportEncrypted = false)

        assertTrue(result.isFailure)
    }
}
