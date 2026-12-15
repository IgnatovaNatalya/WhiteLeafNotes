package ru.whiteleaf.notes.domain.use_case.share


import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.*
import org.mockito.Mockito.lenient
import ru.whiteleaf.notes.domain.model.Note
import ru.whiteleaf.notes.domain.repository.NotesRepository
import kotlinx.coroutines.test.runTest

/**
 * Тесты для ShareNoteFileUseCase.
 * Проверяет шаринг файла заметки.
 */
@RunWith(MockitoJUnitRunner::class)
class ShareNoteFileUseCaseTest {

    @Mock
    private lateinit var repository: NotesRepository

    private lateinit var useCase: ShareNoteFileUseCase

    @Before
    fun setup() {
        useCase = ShareNoteFileUseCase(repository)
    }

    @Test
    fun `should call repository shareNoteFile`() = runTest {
        val note = Note("1", "Title", "Content", 123L, null)
        lenient().`when`(repository.shareNoteFile(any())).thenReturn(null)

        useCase(note)

        verify(repository).shareNoteFile(note)
    }

    @Test
    fun `should call repository shareNoteFile with note from notebook`() = runTest {
        val notebookPath = "test_notebook"
        val note = Note("1", "Title", "Content", 123L, notebookPath)
        lenient().`when`(repository.shareNoteFile(any())).thenReturn(null)

        useCase(note)

        verify(repository).shareNoteFile(note)
    }

    @Test
    fun `should call repository shareNoteFile with unicode notebookPath`() = runTest {
        val notebookPath = "записная_книжка"
        val note = Note("1", "Заголовок", "Содержание", 123L, notebookPath)
        lenient().`when`(repository.shareNoteFile(any())).thenReturn(null)

        useCase(note)

        verify(repository).shareNoteFile(note)
    }
}
