package ru.whiteleaf.notes.common.utils

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import ru.whiteleaf.notes.domain.model.ContentBlock
import ru.whiteleaf.notes.presentation.note_edit.adapter.ContentBlockAdapter

/**
 * Тесты для утилиты syncTextsFromRecyclerView.
 * Проверяет, что текст из ViewHolder'ов правильно синхронизируется с данными адаптера.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class RecyclerViewUtilsTest {

    @Test
    fun `updateDataOnly should update Text block content in adapter`() {
        val adapter = ContentBlockAdapter()
        adapter.submitList(listOf(ContentBlock.Text("Original text")))

        // Симулируем обновление текста через updateDataOnly
        adapter.updateDataOnly(0, "Synced text")

        // Проверяем, что данные в адаптере обновлены
        assertEquals("Synced text", adapter.currentList[0].let {
            (it as ContentBlock.Text).text
        })
    }

    @Test
    fun `updateDataOnly should update Image block caption in adapter`() {
        val adapter = ContentBlockAdapter()
        adapter.submitList(listOf(ContentBlock.Image("/path.png", "Original caption")))

        adapter.updateDataOnly(0, "New caption")

        assertEquals("New caption", adapter.currentList[0].let {
            (it as ContentBlock.Image).caption
        })
    }

    @Test
    fun `updateDataOnly should not modify Table block content`() {
        val table = ContentBlock.Table(listOf(
            listOf("Name", "Age"),
            listOf("Alice", "30")
        ))
        val adapter = ContentBlockAdapter()
        adapter.submitList(listOf(table))

        // Вызываем updateDataOnly — для таблицы это noop
        adapter.updateDataOnly(0, "ignored")

        // Таблица должна остаться без изменений
        assertTrue(adapter.currentList[0].isTable())
        val updatedTable = adapter.currentList[0] as ContentBlock.Table
        assertEquals(2, updatedTable.rows.size)
        assertEquals("Name", updatedTable.rows[0][0])
    }

    @Test
    fun `multiple updateDataOnly calls should update all blocks`() {
        val adapter = ContentBlockAdapter()
        adapter.submitList(listOf(
            ContentBlock.Text("Text 1"),
            ContentBlock.Image("/img.png", "Caption 1"),
            ContentBlock.Text("Text 2")
        ))

        // Симулируем синхронизацию всех блоков
        adapter.updateDataOnly(0, "Updated text 1")
        adapter.updateDataOnly(1, "Updated caption 1")
        adapter.updateDataOnly(2, "Updated text 2")

        assertEquals("Updated text 1", adapter.currentList[0].let {
            (it as ContentBlock.Text).text
        })
        assertEquals("Updated caption 1", adapter.currentList[1].let {
            (it as ContentBlock.Image).caption
        })
        assertEquals("Updated text 2", adapter.currentList[2].let {
            (it as ContentBlock.Text).text
        })
    }

    @Test
    fun `updateDataOnly with empty string should clear block content`() {
        val adapter = ContentBlockAdapter()
        adapter.submitList(listOf(ContentBlock.Text("Text to clear")))

        adapter.updateDataOnly(0, "")

        assertEquals("", adapter.currentList[0].let {
            (it as ContentBlock.Text).text
        })
    }

    @Test
    fun `updateDataOnly should preserve block type after update`() {
        val adapter = ContentBlockAdapter()
        adapter.submitList(listOf(
            ContentBlock.Text("Text"),
            ContentBlock.Image("/path.png"),
            ContentBlock.Table(listOf(listOf("A")))
        ))

        adapter.updateDataOnly(0, "New text")
        adapter.updateDataOnly(1, "New caption")
        adapter.updateDataOnly(2, "ignored")

        assertTrue("Text block should remain Text", adapter.currentList[0].isText())
        assertTrue("Image block should remain Image", adapter.currentList[1].isImage())
        assertTrue("Table block should remain Table", adapter.currentList[2].isTable())
    }

    @Test
    fun `updateDataOnly should handle unicode content`() {
        val adapter = ContentBlockAdapter()
        adapter.submitList(listOf(ContentBlock.Text("Исходный текст")))

        adapter.updateDataOnly(0, "Обновлённый текст с эмодзи 🎉")

        assertEquals("Обновлённый текст с эмодзи 🎉", adapter.currentList[0].let {
            (it as ContentBlock.Text).text
        })
    }

    @Test
    fun `updateDataOnly should handle multiline content`() {
        val adapter = ContentBlockAdapter()
        adapter.submitList(listOf(ContentBlock.Text("Single line")))

        val multiline = "Line 1\nLine 2\nLine 3"
        adapter.updateDataOnly(0, multiline)

        assertEquals(multiline, adapter.currentList[0].let {
            (it as ContentBlock.Text).text
        })
    }

    @Test
    fun `submitList followed by updateDataOnly should maintain list integrity`() {
        val adapter = ContentBlockAdapter()

        // Начальный список
        adapter.submitList(listOf(
            ContentBlock.Text("First"),
            ContentBlock.Text("Second"),
            ContentBlock.Text("Third")
        ))
        assertEquals(3, adapter.itemCount)

        // Обновляем данные без перерисовки
        adapter.updateDataOnly(1, "Updated second")

        // Список должен остаться прежнего размера
        assertEquals(3, adapter.itemCount)
        assertEquals("Updated second", adapter.currentList[1].let {
            (it as ContentBlock.Text).text
        })
    }

    @Test
    fun `updateDataOnly on empty adapter should not crash`() {
        val adapter = ContentBlockAdapter()
        adapter.submitList(emptyList())

        // Не должно выбросить исключение
        adapter.updateDataOnly(0, "Should be ignored")

        assertEquals(0, adapter.itemCount)
    }
}
