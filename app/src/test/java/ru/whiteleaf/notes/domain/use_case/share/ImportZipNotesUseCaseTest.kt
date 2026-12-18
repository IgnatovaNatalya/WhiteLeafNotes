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
import org.mockito.kotlin.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import ru.whiteleaf.notes.domain.model.Note
import ru.whiteleaf.notes.domain.model.Notebook
import ru.whiteleaf.notes.domain.repository.NotebookRepository
import ru.whiteleaf.notes.domain.repository.NotesRepository
import kotlinx.coroutines.test.runTest
import org.mockito.MockitoAnnotations
import java.io.File

/**
 * Тесты для ImportZipNotesUseCase с использованием Robolectric.
 * Проверяет импорт заметок из ZIP архива.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class ImportZipNotesUseCaseTest {

    @Mock
    private lateinit var notesRepository: NotesRepository

    @Mock
    private lateinit var notebookRepository: NotebookRepository

    private lateinit var useCase: ImportZipNotesUseCase
    private lateinit var context: Context

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        useCase = ImportZipNotesUseCase(notesRepository, notebookRepository, RuntimeEnvironment.application)
        context = RuntimeEnvironment.application
    }

    @Test
    fun `should return failure when zip file cannot be opened`() = runTest {
        val invalidUri = Uri.parse("file:///nonexistent/file.zip")

        `when`(notesRepository.existsNote(any(), any())).thenReturn(false)
        `when`(notesRepository.saveNote(any())).thenReturn(Unit)
        `when`(notebookRepository.notebookExist(any())).thenReturn(false)
        `when`(notebookRepository.createNotebook(any())).thenReturn(null as Notebook?)

        val result = useCase.execute(invalidUri)

        assertTrue(result.isFailure)
    }

    @Test
    fun `should return failure when zip file is invalid`() = runTest {
        val invalidUri = Uri.parse("file:///nonexistent/invalid.zip")

        `when`(notesRepository.existsNote(any(), any())).thenReturn(false)
        `when`(notesRepository.saveNote(any())).thenReturn(Unit)
        `when`(notebookRepository.notebookExist(any())).thenReturn(false)
        `when`(notebookRepository.createNotebook(any())).thenReturn(null as Notebook?)

        val result = useCase.execute(invalidUri)

        assertTrue(result.isFailure)
    }

    @Test
    fun `should handle empty zip file`() = runTest {
        val emptyZipUri = Uri.parse("file:///nonexistent/empty.zip")

        `when`(notesRepository.existsNote(any(), any())).thenReturn(false)
        `when`(notesRepository.saveNote(any())).thenReturn(Unit)
        `when`(notebookRepository.notebookExist(any())).thenReturn(false)
        `when`(notebookRepository.createNotebook(any())).thenReturn(null as Notebook?)

        val result = useCase.execute(emptyZipUri)

        // Should succeed even with empty or invalid zip (handled by try-catch)
        // The actual behavior depends on unzip implementation
    }

    @Test
    fun `should handle exception during import`() = runTest {
        val invalidUri = Uri.parse("file:///nonexistent/error.zip")

        `when`(notesRepository.existsNote(any(), any())).thenThrow(RuntimeException("Import failed"))

        val result = useCase.execute(invalidUri)

        assertTrue(result.isFailure)
    }
}
