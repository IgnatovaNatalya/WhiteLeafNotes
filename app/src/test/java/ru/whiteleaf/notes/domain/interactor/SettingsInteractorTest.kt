package ru.whiteleaf.notes.domain.interactor

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.Mockito.verify
import org.mockito.MockitoAnnotations

@RunWith(RobolectricTestRunner::class)
class SettingsInteractorTest {

    @Mock
    private lateinit var preferencesRepository: ru.whiteleaf.notes.domain.repository.PreferencesRepository

    private lateinit var settingsInteractor: SettingsInteractor

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        settingsInteractor = SettingsInteractor(preferencesRepository)
    }

    // LAST OPENED NOTEBOOK

    @Test
    fun `saveLastOpenedNotebook should delegate to repository`() {
        settingsInteractor.saveLastOpenedNotebook("test_notebook")
        verify(preferencesRepository).saveLastOpenedNotebook("test_notebook")
    }

    // VIEW MODE

    @Test
    fun `saveViewMode should delegate to repository with true`() {
        settingsInteractor.saveViewMode("test_notebook", true)
        verify(preferencesRepository).saveViewMode("test_notebook", true)
    }

    @Test
    fun `saveViewMode should delegate to repository with false`() {
        settingsInteractor.saveViewMode("test_notebook", false)
        verify(preferencesRepository).saveViewMode("test_notebook", false)
    }

    @Test
    fun `getViewMode should return value from repository`() {
        `when`(preferencesRepository.getViewMode("test_notebook", false)).thenReturn(true)
        val result = settingsInteractor.getViewMode("test_notebook")
        assertTrue(result)
    }

    @Test
    fun `getViewMode should return false when repository returns false`() {
        `when`(preferencesRepository.getViewMode("test_notebook", false)).thenReturn(false)
        val result = settingsInteractor.getViewMode("test_notebook")
        assertFalse(result)
    }

    // SCROLL POSITION

    @Test
    fun `saveNoteScrollPosition should delegate to repository`() {
        settingsInteractor.saveNoteScrollPosition("note_123", "test_notebook", 150)
        verify(preferencesRepository).saveNoteScrollPosition("note_123", "test_notebook", 150)
    }

    @Test
    fun `saveNoteScrollPosition should delegate with scroll position 0`() {
        settingsInteractor.saveNoteScrollPosition("note_123", "test_notebook", 0)
        verify(preferencesRepository).saveNoteScrollPosition("note_123", "test_notebook", 0)
    }

    @Test
    fun `getNoteScrollPosition should return value from repository`() {
        `when`(preferencesRepository.getNoteScrollPosition("note_123", "test_notebook")).thenReturn(150)
        val result = settingsInteractor.getNoteScrollPosition("note_123", "test_notebook")
        assertEquals(150, result)
    }

    @Test
    fun `getNoteScrollPosition should return null when repository returns null`() {
        `when`(preferencesRepository.getNoteScrollPosition("note_123", "test_notebook")).thenReturn(null)
        val result = settingsInteractor.getNoteScrollPosition("note_123", "test_notebook")
        assertNull(result)
    }
}
