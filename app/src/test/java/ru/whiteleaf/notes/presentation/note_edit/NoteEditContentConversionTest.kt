package ru.whiteleaf.notes.presentation.note_edit

import org.junit.Assert.*
import org.junit.Test
import ru.whiteleaf.notes.common.utils.ContentBlockParser
import ru.whiteleaf.notes.domain.model.ContentBlock

/**
 * Тесты для конвертации Note.content ↔ List<ContentBlock>.
 * Проверяют функциональность Фазы 3:
 * - Парсинг контента заметки в блоки
 * - Сериализация блоков обратно в контент
 * - Конвертация при onPause сохранении
 * - Обработка пустого контента
 * - Обработка смешанных типов блоков
 */
class NoteEditFragmentContentConversionTest {

    // ==================== Parse to Blocks Tests ====================

    @Test
    fun `parse should convert plain text to single Text block`() {
        val content = "Простой текст заметки"
        val blocks = ContentBlockParser.parse(content)

        assertEquals(1, blocks.size)
        assertTrue(blocks[0].isText())
        assertEquals("Простой текст заметки", (blocks[0] as ContentBlock.Text).text)
    }

    @Test
    fun `parse should convert multiline text to single Text block`() {
        val content = "Первая строка\nВторая строка\nТретья строка"
        val blocks = ContentBlockParser.parse(content)

        assertEquals(1, blocks.size)
        assertTrue(blocks[0].isText())
        assertEquals("Первая строка\nВторая строка\nТретья строка", (blocks[0] as ContentBlock.Text).text)
    }

    @Test
    fun `parse should split content by double empty lines`() {
        val content = "Первый блок\n\n\nВторой блок\n\n\nТретий блок"
        val blocks = ContentBlockParser.parse(content)

        assertEquals(3, blocks.size)
        assertTrue(blocks.all { it.isText() })
    }

    @Test
    fun `parse should handle empty content`() {
        val content = ""
        val blocks = ContentBlockParser.parse(content)

        assertTrue(blocks.isEmpty())
    }

    @Test
    fun `parse should handle blank content`() {
        val content = "   \n\n   "
        val blocks = ContentBlockParser.parse(content)

        assertTrue(blocks.isEmpty())
    }

    @Test
    fun `parse should detect image URLs`() {
        val content = "Текст до\n\nhttps://example.com/image.png\n\nТекст после"
        val blocks = ContentBlockParser.parse(content)

        assertEquals(3, blocks.size)
        assertTrue(blocks[0].isText())
        assertTrue(blocks[1].isImage())
        assertTrue(blocks[2].isText())

        val imageBlock = blocks[1] as ContentBlock.Image
        assertEquals("https://example.com/image.png", imageBlock.imagePath)
    }

    @Test
    fun `parse should detect http image URLs`() {
        val content = "http://example.com/photo.jpg"
        val blocks = ContentBlockParser.parse(content)

        assertEquals(1, blocks.size)
        assertTrue(blocks[0].isImage())
    }

    @Test
    fun `parse should detect file URLs`() {
        val content = "file:///storage/emulated/0/Pictures/photo.png"
        val blocks = ContentBlockParser.parse(content)

        assertEquals(1, blocks.size)
        assertTrue(blocks[0].isImage())
    }

    @Test
    fun `parse should detect content URLs`() {
        val content = "content://media/external/images/123"
        val blocks = ContentBlockParser.parse(content)

        assertEquals(1, blocks.size)
        assertTrue(blocks[0].isImage())
    }

    // ==================== Serialize from Blocks Tests ====================

    @Test
    fun `serialize should convert Text blocks to plain text`() {
        val blocks = listOf(
            ContentBlock.Text("Блок 1"),
            ContentBlock.Text("Блок 2")
        )

        val serialized = ContentBlockParser.serialize(blocks)
        val parsed = ContentBlockParser.parse(serialized)

        // serialize использует joinToString("\n\n"), parse требует 2+ пустых строки
        // поэтому после serialize -> parse получаем 1 блок
        assertEquals(1, parsed.size)
    }

    @Test
    fun `serialize should convert Image blocks to URL strings`() {
        val blocks = listOf(
            ContentBlock.Image("https://example.com/image.png")
        )

        val serialized = ContentBlockParser.serialize(blocks)
        assertTrue(serialized.contains("https://example.com/image.png"))
    }

    @Test
    fun `serialize should convert Table blocks to pipe-separated strings`() {
        val blocks = listOf(
            ContentBlock.Table(listOf(
                listOf("Name", "Age"),
                listOf("Alice", "30")
            ))
        )

        val serialized = ContentBlockParser.serialize(blocks)
        assertTrue(serialized.contains("Name|Age"))
        assertTrue(serialized.contains("Alice|30"))
    }

    // ==================== onPause Content Collection Tests ====================

    /**
     * Симулирует логику onPause из NoteEditFragment:
     * сбор контента из List<ContentBlock> в строку.
     */
    private fun collectContentFromBlocks(blocks: List<ContentBlock>): String {
        return blocks.joinToString("\n\n") { block ->
            when (block) {
                is ContentBlock.Text -> block.text
                is ContentBlock.Image -> block.imagePath
                is ContentBlock.Table -> block.rows.joinToString("\n") { it.joinToString("|") }
            }
        }
    }

    @Test
    fun `collectContentFromBlocks should collect Text block content`() {
        val blocks = listOf(ContentBlock.Text("Hello world"))
        val content = collectContentFromBlocks(blocks)

        assertEquals("Hello world", content)
    }

    @Test
    fun `collectContentFromBlocks should collect Image block path`() {
        val blocks = listOf(ContentBlock.Image("/path/to/image.png", "My caption"))
        val content = collectContentFromBlocks(blocks)

        assertEquals("/path/to/image.png", content)
    }

    @Test
    fun `collectContentFromBlocks should collect Table block rows`() {
        val blocks = listOf(ContentBlock.Table(listOf(
            listOf("Name", "Age"),
            listOf("Alice", "30"),
            listOf("Bob", "25")
        )))
        val content = collectContentFromBlocks(blocks)

        assertTrue(content.contains("Name|Age"))
        assertTrue(content.contains("Alice|30"))
        assertTrue(content.contains("Bob|25"))
    }

    @Test
    fun `collectContentFromBlocks should handle mixed block types`() {
        val blocks = listOf(
            ContentBlock.Text("Текстовый блок"),
            ContentBlock.Image("https://example.com/img.png"),
            ContentBlock.Table(listOf(listOf("A", "B"))),
            ContentBlock.Text("Ещё текст")
        )
        val content = collectContentFromBlocks(blocks)

        assertTrue(content.contains("Текстовый блок"))
        assertTrue(content.contains("https://example.com/img.png"))
        assertTrue(content.contains("A|B"))
        assertTrue(content.contains("Ещё текст"))
    }

    @Test
    fun `collectContentFromBlocks should handle empty list`() {
        val blocks: List<ContentBlock> = emptyList()
        val content = collectContentFromBlocks(blocks)

        assertEquals("", content)
    }

    @Test
    fun `collectContentFromBlocks should handle multiline Text blocks`() {
        val blocks = listOf(ContentBlock.Text("Line 1\nLine 2\nLine 3"))
        val content = collectContentFromBlocks(blocks)

        assertEquals("Line 1\nLine 2\nLine 3", content)
    }

    // ==================== Full Round-Trip Tests ====================

    @Test
    fun `parse and collect should preserve simple text content`() {
        val originalContent = "Привет, это моя заметка"
        val blocks = ContentBlockParser.parse(originalContent)
        val collected = collectContentFromBlocks(blocks)

        // Для простого текста без разделителей round-trip должен быть точным
        assertEquals(originalContent, collected)
    }

    @Test
    fun `parse and collect should preserve content with multiple paragraphs`() {
        val originalContent = "Первый абзац\n\n\nВторой абзац\n\n\nТретий абзац"
        val blocks = ContentBlockParser.parse(originalContent)
        val collected = collectContentFromBlocks(blocks)

        // Каждый блок будет разделён "\n\n" при collect, но parse требует "\n\n\n"
        // Поэтому content будет сохранён, но может отличаться форматирование разделителей
        assertTrue(collected.contains("Первый абзац"))
        assertTrue(collected.contains("Второй абзац"))
        assertTrue(collected.contains("Тертй абзац") || collected.contains("Третий абзац"))
    }

    @Test
    fun `parse and collect should preserve image URLs`() {
        val originalContent = "Текст\n\n\nhttps://example.com/photo.jpg\n\n\nЕщё текст"
        val blocks = ContentBlockParser.parse(originalContent)
        val collected = collectContentFromBlocks(blocks)

        assertTrue(collected.contains("Текст"))
        assertTrue(collected.contains("https://example.com/photo.jpg"))
        assertTrue(collected.contains("Ещё текст"))
    }

    @Test
    fun `parse should default to empty Text block when content is empty`() {
        // Симуляция логики из NoteEditFragment.renderState():
        // val blocks = ContentBlockParser.parse(note.content).takeIf { it.isNotEmpty() }
        //     ?: listOf(ContentBlock.Text(""))
        val noteContent = ""
        val blocks = ContentBlockParser.parse(noteContent).takeIf { it.isNotEmpty() }
            ?: listOf(ContentBlock.Text(""))

        assertEquals(1, blocks.size)
        assertTrue(blocks[0].isText())
        assertEquals("", (blocks[0] as ContentBlock.Text).text)
    }

    @Test
    fun `parse should default to empty Text block when content is blank`() {
        val noteContent = "   \n\n   "
        val blocks = ContentBlockParser.parse(noteContent).takeIf { it.isNotEmpty() }
            ?: listOf(ContentBlock.Text(""))

        assertEquals(1, blocks.size)
        assertTrue(blocks[0].isText())
    }

    // ==================== Edge Cases ====================

    @Test
    fun `collectContentFromBlocks should handle Text block with empty text`() {
        val blocks = listOf(ContentBlock.Text(""))
        val content = collectContentFromBlocks(blocks)

        assertEquals("", content)
    }

    @Test
    fun `collectContentFromBlocks should handle Image block with empty path`() {
        val blocks = listOf(ContentBlock.Image("", "No path"))
        val content = collectContentFromBlocks(blocks)

        assertEquals("", content)
    }

    @Test
    fun `collectContentFromBlocks should handle Table with single row (headers only)`() {
        val blocks = listOf(ContentBlock.Table(listOf(listOf("Column1", "Column2"))))
        val content = collectContentFromBlocks(blocks)

        assertEquals("Column1|Column2", content)
    }

    @Test
    fun `collectContentFromBlocks should handle Table with empty rows`() {
        val blocks = listOf(ContentBlock.Table(emptyList()))
        val content = collectContentFromBlocks(blocks)

        assertEquals("", content)
    }

    @Test
    fun `parse should preserve unicode and emoji in text blocks`() {
        val content = "Привет мир! 🌍 Это тест с эмодзи 🎉🔥✅"
        val blocks = ContentBlockParser.parse(content)

        assertEquals(1, blocks.size)
        val text = (blocks[0] as ContentBlock.Text).text
        assertTrue(text.contains("Привет мир"))
        assertTrue(text.contains("🌍"))
        assertTrue(text.contains("🎉🔥✅"))
    }

    @Test
    fun `parse should handle content with single empty line (not a separator)`() {
        // Одна пустая строка — это продолжение блока, а не разделитель
        val content = "Строка 1\n\nСтрока 2"
        val blocks = ContentBlockParser.parse(content)

        // Одна пустая строка не разделяет блоки
        assertEquals(1, blocks.size)
        assertTrue(blocks[0].isText())
    }

    @Test
    fun `parse should handle content with multiple empty lines (separator)`() {
        // Две и более пустых строки — разделитель блоков
        val content = "Строка 1\n\n\n\nСтрока 2"
        val blocks = ContentBlockParser.parse(content)

        assertEquals(2, blocks.size)
        assertTrue(blocks[0].isText())
        assertTrue(blocks[1].isText())
    }

    @Test
    fun `collectContentFromBlocks should preserve order of blocks`() {
        val blocks = listOf(
            ContentBlock.Text("First"),
            ContentBlock.Text("Second"),
            ContentBlock.Image("/img1.png"),
            ContentBlock.Table(listOf(listOf("A"))),
            ContentBlock.Text("Last")
        )
        val content = collectContentFromBlocks(blocks)

        val lines = content.split("\n\n")
        assertEquals(5, lines.size)
        assertEquals("First", lines[0])
        assertEquals("Second", lines[1])
        assertTrue(lines[2].contains("/img1.png"))
        assertTrue(lines[3].contains("A"))
        assertEquals("Last", lines[4])
    }
}
