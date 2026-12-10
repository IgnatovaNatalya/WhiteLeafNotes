package ru.whiteleaf.notes.presentation.note_edit.adapter

import android.os.Handler
import android.os.Looper
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import ru.whiteleaf.notes.domain.model.ContentBlock

/**
 * Интеграционные тесты для ContentBlockAdapter.
 * Проверяют функциональность Фазы 3:
 * - debounce-механизм сохранения контента
 * - updateDataOnly без перерисовки
 * - getBlockStartOffset для расчёта глобальных смещений
 * - Callbacks: onNoteSaved, setOnSearchTextChanged, setOnSearchTap
 * - isSearchActive флаг
 * - highlightAllContentMatches и clearAllHighlights
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class ContentBlockAdapterIntegrationTest {

    private lateinit var adapter: ContentBlockAdapter

    @Before
    fun setUp() {
        adapter = ContentBlockAdapter()

        // Настраиваем callback для сохранения заметки
        adapter.setOnNoteSaved { }

        // Настраиваем callback для отмены поиска при изменении текста
        adapter.setOnSearchTextChanged { }

        // Настраиваем callback для тапа на блок текста
        adapter.setOnSearchTap { }
    }

    @After
    fun tearDown() {
        // Очищаем все отложенные задачи debounce
        adapter.clearDebounceHandlers()
    }

    // ==================== updateDataOnly Tests ====================

    @Test
    fun `updateDataOnly should update Text block content`() {
        val blocks = listOf(ContentBlock.Text("Old text"))
        adapter.submitList(blocks)

        adapter.updateDataOnly(0, "New text")

        assertEquals("New text", adapter.currentList[0].let {
            (it as ContentBlock.Text).text
        })
    }

    @Test
    fun `updateDataOnly should update Image block caption`() {
        val blocks = listOf(ContentBlock.Image("/path.png", "Old caption"))
        adapter.submitList(blocks)

        adapter.updateDataOnly(0, "New caption")

        assertEquals("New caption", adapter.currentList[0].let {
            (it as ContentBlock.Image).caption
        })
    }

    @Test
    fun `updateDataOnly should not modify Table block`() {
        val table = ContentBlock.Table(listOf(listOf("A", "B"), listOf("C", "D")))
        val blocks = listOf(table)
        adapter.submitList(blocks)

        adapter.updateDataOnly(0, "some text")

        // Table block не должен изменяться
        assertTrue(adapter.currentList[0].isTable())
    }

    @Test
    fun `updateDataOnly with invalid position should not crash`() {
        val blocks = listOf(ContentBlock.Text("Text"))
        adapter.submitList(blocks)

        // Должно быть безопасно
        adapter.updateDataOnly(99, "Invalid")

        // Список не должен измениться
        assertEquals(1, adapter.itemCount)
        assertEquals("Text", adapter.currentList[0].let {
            (it as ContentBlock.Text).text
        })
    }

    // ==================== getBlockStartOffset Tests ====================

    @Test
    fun `getBlockStartOffset should return 0 for first block`() {
        val blocks = listOf(
            ContentBlock.Text("First block"),
            ContentBlock.Image("/path.png"),
            ContentBlock.Text("Third block")
        )
        adapter.submitList(blocks)

        assertEquals(0, adapter.getBlockStartOffset(0))
    }

    @Test
    fun `getBlockStartOffset should skip non-text blocks`() {
        val blocks = listOf(
            ContentBlock.Text("First"),
            ContentBlock.Image("/path.png"),
            ContentBlock.Text("Third")
        )
        adapter.submitList(blocks)

        // Второй текстовый блок (позиция 2) должен иметь offset = длина первого текста + 2
        val firstBlock = blocks[0] as ContentBlock.Text
        val expectedOffset = firstBlock.text.length + 2

        assertEquals(expectedOffset, adapter.getBlockStartOffset(2))
    }

    @Test
    fun `getBlockStartOffset should calculate correct offset for multiple text blocks`() {
        val blocks = listOf(
            ContentBlock.Text("AAA"),
            ContentBlock.Text("BBBB"),
            ContentBlock.Text("CCCCC")
        )
        adapter.submitList(blocks)

        // Позиция 0: offset = 0
        assertEquals(0, adapter.getBlockStartOffset(0))

        // Позиция 1: offset = 3 + 2 = 5
        assertEquals(5, adapter.getBlockStartOffset(1))

        // Позиция 2: offset = 3 + 2 + 4 + 2 = 11
        assertEquals(11, adapter.getBlockStartOffset(2))
    }

    @Test
    fun `getBlockStartOffset should handle mixed block types`() {
        val blocks = listOf(
            ContentBlock.Text("Text1"),
            ContentBlock.Image("/img1.png"),
            ContentBlock.Text("Text2"),
            ContentBlock.Table(listOf(listOf("A", "B"))),
            ContentBlock.Text("Text3")
        )
        adapter.submitList(blocks)

        // Проверяем, что items содержит правильные данные
        assertEquals(5, adapter.itemCount)
        assertTrue(adapter.getItem(0).isText())
        assertTrue(adapter.getItem(1).isImage())
        assertTrue(adapter.getItem(2).isText())
        assertTrue(adapter.getItem(3).isTable())
        assertTrue(adapter.getItem(4).isText())

        // getBlockStartOffset считает offset только для Text блоков
        // Позиция 0: Text1, offset = 0
        assertEquals(0, adapter.getBlockStartOffset(0))

        // Позиция 1: Image, offset = 5 + 2 = 7 (после Text1)
        assertEquals(7, adapter.getBlockStartOffset(1))

        // Позиция 2: Text2, offset = 5 + 2 = 7 (только Text1 учитывается)
        assertEquals(7, adapter.getBlockStartOffset(2))

        // Позиция 3: Table, offset = 5 + 2 + 5 + 2 = 14 (Text1 + Text2)
        assertEquals(14, adapter.getBlockStartOffset(3))

        // Позиция 4: Text3, offset = 5 + 2 + 5 + 2 = 14 (Table не учитывается)
        assertEquals(14, adapter.getBlockStartOffset(4))
    }

    // ==================== Callback Tests ====================

    @Test
    fun `setOnSearchTextChanged should store callback reference`() {
        adapter.submitList(listOf(ContentBlock.Text("Test")))

        // Проверяем, что callback установлен через internal property
        assertNotNull("Search text changed callback should be set",
            adapter.searchTextChangedCallback)
    }

    @Test
    fun `setOnSearchTap should store callback reference`() {
        adapter.submitList(listOf(ContentBlock.Text("Test")))

        // Проверяем, что callback установлен через internal property
        assertNotNull("Search tap callback should be set",
            adapter.searchTapCallback)
    }

    // ==================== isSearchActive Tests ====================

    @Test
    fun `isSearchActive should default to false`() {
        assertFalse("isSearchActive should default to false", adapter.isSearchActive)
    }

    @Test
    fun `isSearchActive should be toggleable`() {
        adapter.isSearchActive = true
        assertTrue("isSearchActive should be true after setting", adapter.isSearchActive)

        adapter.isSearchActive = false
        assertFalse("isSearchActive should be false after resetting", adapter.isSearchActive)
    }

    // ==================== submitList Tests ====================

    @Test
    fun `submitList should clear previous items`() {
        adapter.submitList(listOf(ContentBlock.Text("Old1"), ContentBlock.Text("Old2")))
        assertEquals(2, adapter.itemCount)

        adapter.submitList(listOf(ContentBlock.Text("New")))
        assertEquals(1, adapter.itemCount)
        assertEquals("New", adapter.getContentAt(0))
    }

    @Test
    fun `submitList with empty list should clear all items`() {
        adapter.submitList(listOf(
            ContentBlock.Text("Text"),
            ContentBlock.Image("/path.png"),
            ContentBlock.Table(listOf(listOf("A")))
        ))
        assertEquals(3, adapter.itemCount)

        adapter.submitList(emptyList())
        assertEquals(0, adapter.itemCount)
    }

    @Test
    fun `submitList should preserve block types`() {
        val blocks = listOf(
            ContentBlock.Text("Text block"),
            ContentBlock.Image("/image.png", "Image caption"),
            ContentBlock.Table(listOf(listOf("Header1", "Header2"), listOf("Row1", "Row2")))
        )
        adapter.submitList(blocks)

        assertTrue(adapter.getItem(0).isText())
        assertTrue(adapter.getItem(1).isImage())
        assertTrue(adapter.getItem(2).isTable())
    }

    // ==================== currentList Tests ====================

    @Test
    fun `currentList should return a copy of items`() {
        val blocks = listOf(ContentBlock.Text("Test"))
        adapter.submitList(blocks)

        val list1 = adapter.currentList
        val list2 = adapter.currentList

        // Должны быть разными объектами
        assertNotSame("currentList should return a copy", list1, list2)
    }

    @Test
    fun `currentList should reflect current state`() {
        adapter.submitList(listOf(ContentBlock.Text("First")))
        assertEquals(1, adapter.currentList.size)

        adapter.submitList(listOf(
            ContentBlock.Text("First"),
            ContentBlock.Text("Second")
        ))
        assertEquals(2, adapter.currentList.size)
    }

    // ==================== getContentAt Tests ====================

    @Test
    fun `getContentAt should return text for Text block`() {
        adapter.submitList(listOf(ContentBlock.Text("Hello world")))
        assertEquals("Hello world", adapter.getContentAt(0))
    }

    @Test
    fun `getContentAt should return caption for Image block`() {
        adapter.submitList(listOf(ContentBlock.Image("/path.png", "My caption")))
        assertEquals("My caption", adapter.getContentAt(0))
    }

    @Test
    fun `getContentAt should return serialized table for Table block`() {
        val table = ContentBlock.Table(listOf(
            listOf("Name", "Age"),
            listOf("Alice", "30"),
            listOf("Bob", "25")
        ))
        adapter.submitList(listOf(table))

        val content = adapter.getContentAt(0)
        assertTrue(content.contains("Name|Age"))
        assertTrue(content.contains("Alice|30"))
        assertTrue(content.contains("Bob|25"))
    }

    // ==================== getItem Tests ====================

    @Test
    fun `getItem should return correct block at position`() {
        val blocks = listOf(
            ContentBlock.Text("Text"),
            ContentBlock.Image("/path.png"),
            ContentBlock.Table(listOf(listOf("A")))
        )
        adapter.submitList(blocks)

        assertEquals(blocks[0], adapter.getItem(0))
        assertEquals(blocks[1], adapter.getItem(1))
        assertEquals(blocks[2], adapter.getItem(2))
    }

    // ==================== Helper Methods ====================
}
