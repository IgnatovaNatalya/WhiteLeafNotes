package ru.whiteleaf.notes.domain.use_case.share

import android.content.ContentResolver
import android.content.Intent
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import ru.whiteleaf.notes.domain.model.SharedContent
import ru.whiteleaf.notes.domain.model.SharedContentResult
import kotlinx.coroutines.test.runTest
import org.mockito.MockitoAnnotations

/**
 * Тесты для GetSharedContentUseCase с использованием Robolectric.
 * Проверяет получение текстового контента из Intent.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class GetSharedContentUseCaseTest {

    private lateinit var contentResolver: ContentResolver
    private lateinit var useCase: GetSharedContentUseCase

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        contentResolver = RuntimeEnvironment.application.contentResolver
        useCase = GetSharedContentUseCase(contentResolver)
    }

    @Test
    fun `should return error for invalid action`() = runTest {
        val intent = Intent().apply {
            action = "invalid_action"
        }

        val result = useCase.execute(intent)

        assertTrue(result is SharedContentResult.Error)
        assertEquals("Invalid action: invalid_action", (result as SharedContentResult.Error).message)
    }

    @Test
    fun `should return text content from EXTRA_TEXT`() = runTest {
        val intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "Hello world")
        }

        val result = useCase.execute(intent)

        assertTrue(result is SharedContentResult.Success)
        val success = result as SharedContentResult.Success<SharedContent>
        assertTrue(success.data is SharedContent.TextContent)
        assertEquals("Hello world", (success.data as SharedContent.TextContent).text)
    }

    @Test
    fun `should extract text before URL from EXTRA_TEXT`() = runTest {
        val intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "Check this out http://example.com")
        }

        val result = useCase.execute(intent)

        assertTrue(result is SharedContentResult.Success)
        val success = result as SharedContentResult.Success<SharedContent>
        assertTrue(success.data is SharedContent.TextContent)
        assertEquals("Check this out", (success.data as SharedContent.TextContent).text)
    }

    @Test
    fun `should trim whitespace from text content`() = runTest {
        val intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "  text with spaces  ")
        }

        val result = useCase.execute(intent)

        assertTrue(result is SharedContentResult.Success)
        val success = result as SharedContentResult.Success<SharedContent>
        assertEquals("text with spaces", (success.data as SharedContent.TextContent).text)
    }

    @Test
    fun `should return error when no content in intent`() = runTest {
        val intent = Intent().apply {
            action = Intent.ACTION_SEND
        }

        val result = useCase.execute(intent)

        assertTrue(result is SharedContentResult.Error)
        assertEquals("No content found in intent", (result as SharedContentResult.Error).message)
    }

    @Test
    fun `should handle unicode text content`() = runTest {
        val intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "Привет мир! Привет мир!")
        }

        val result = useCase.execute(intent)

        assertTrue(result is SharedContentResult.Success)
        val success = result as SharedContentResult.Success<SharedContent>
        assertEquals("Привет мир! Привет мир!", (success.data as SharedContent.TextContent).text)
    }

    @Test
    fun `should handle empty text content`() = runTest {
        val intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "")
        }

        val result = useCase.execute(intent)

        assertTrue(result is SharedContentResult.Success)
        val success = result as SharedContentResult.Success<SharedContent>
        assertEquals("", (success.data as SharedContent.TextContent).text)
    }

    @Test
    fun `should handle multiline text content`() = runTest {
        val intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "Line 1\nLine 2\nLine 3")
        }

        val result = useCase.execute(intent)

        assertTrue(result is SharedContentResult.Success)
        val success = result as SharedContentResult.Success<SharedContent>
        assertEquals("Line 1\nLine 2\nLine 3", (success.data as SharedContent.TextContent).text)
    }

    @Test
    fun `should handle quoted text content`() = runTest {
        val intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "\"quoted text\"")
        }

        val result = useCase.execute(intent)

        assertTrue(result is SharedContentResult.Success)
        val success = result as SharedContentResult.Success<SharedContent>
        assertEquals("quoted text", (success.data as SharedContent.TextContent).text)
    }
}
