package ru.whiteleaf.notes.domain.use_case.notes

import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.*
import ru.whiteleaf.notes.domain.model.Note
import ru.whiteleaf.notes.domain.repository.NotesRepository
import kotlinx.coroutines.test.runTest
import org.mockito.Mockito.lenient

/**
 * Тесты для SaveNoteContentUseCase.
 * Проверяет сохранение содержимого заметки.
 */
@RunWith(MockitoJUnitRunner::class)
class SaveNoteContentUseCaseTest {

    @Mock
    private lateinit var repository: NotesRepository

    private lateinit var useCase: SaveNoteContentUseCase

    @Before
    fun setup() {
        useCase = SaveNoteContentUseCase(repository)
    }

    @Test
    fun `should call repository saveNote`() = runTest {
        val note = Note("1", "Title", "Content", 123L, null)
        lenient().`when`(repository.saveNote(any())).thenAnswer { }

        useCase(note)

        verify(repository).saveNote(note)
    }

    @Test
    fun `should save note with empty title`() = runTest {
        val note = Note("1", "", "Content", 123L, null)
        lenient().`when`(repository.saveNote(any())).thenAnswer { }

        useCase(note)

        verify(repository).saveNote(note)
    }

    @Test
    fun `should save note with empty content`() = runTest {
        val note = Note("1", "Title", "", 123L, null)
        lenient().`when`(repository.saveNote(any())).thenAnswer { }

        useCase(note)

        verify(repository).saveNote(note)
    }

    @Test
    fun `should save note with specified notebookPath`() = runTest {
        val notebookPath = "test_notebook"
        val note = Note("1", "Title", "Content", 123L, notebookPath)
        lenient().`when`(repository.saveNote(any())).thenAnswer { }

        useCase(note)

        verify(repository).saveNote(note)
    }

    @Test
    fun `should save note with unicode notebookPath`() = runTest {
        val notebookPath = "записная_книжка"
        val note = Note("1", "Заголовок", "Содержание", 123L, notebookPath)
        lenient().`when`(repository.saveNote(any())).thenAnswer { }

        useCase(note)

        verify(repository).saveNote(note)
    }

    @Test
    fun `should save note with special characters in content`() = runTest {
        val note = Note("1", "Title", "Content with special chars: !@#$%^&*()", 123L, null)
        lenient().`when`(repository.saveNote(any())).thenAnswer { }

        useCase(note)

        verify(repository).saveNote(note)
    }

    @Test
    fun `should save note with unicode content`() = runTest {
        val note = Note("1", "Заголовок", "Текст на русском", 123L, null)
        lenient().`when`(repository.saveNote(any())).thenAnswer { }

        useCase(note)

        verify(repository).saveNote(note)
    }

    @Test
    fun `should save note with emoji content`() = runTest {
        val note = Note("1", "Title", "Content with emoji 🎉🚀", 123L, null)
        lenient().`when`(repository.saveNote(any())).thenAnswer { }

        useCase(note)

        verify(repository).saveNote(note)
    }
}
