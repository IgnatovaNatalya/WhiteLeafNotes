package ru.whiteleaf.notes.common.utils

import org.junit.Assert.*
import org.junit.Test
import ru.whiteleaf.notes.domain.model.ContentBlock

/**
 * Unit-тесты на обработку длинного текста в ContentBlockParser.
 * Проверяет:
 * 1. Парсинг текста 10K+ символов в один TextBlock
 * 2. Сериализация длинного текста обратно
 * 3. Round-trip: parse → serialize → parse даёт тот же результат
 * 4. Обработка текста с 20K+ символами (edge case)
 * 5. Текст 10K+ с эмодзи и unicode
 */
class LongTextParsingTest {

    companion object {
        // Генерируем тестовый текст заданной длины (без trailing пробелов)
        private fun generateText(length: Int): String {
            val base = "Это тестовый текст для проверки обработки длинных заметок"
            val repeatCount = (length / base.length) + 1
            return base.repeat(repeatCount).take(length)
        }

        // Безопасное извлечение текста из ContentBlock
        private fun getText(block: ContentBlock): String =
            when (block) { is ContentBlock.Text -> block.text; else -> "" }
    }

    @Test
    fun `parse should handle 10K character text as single TextBlock`() {
        // Given: текст ~10K символов
        val text = generateText(10_000)

        // When: парсим
        val blocks = ContentBlockParser.parse(text)

        // Then: один TextBlock
        assertEquals("Should be parsed as a single block", 1, blocks.size)
        assertTrue("Should be a Text block", blocks[0] is ContentBlock.Text)
        assertEquals("Text should match", text, getText(blocks[0]))
    }

    @Test
    fun `parse should handle 18K character text (max note size) as single TextBlock`() {
        // Given: текст ~18K символов (максимальный размер заметки)
        val text = generateText(18_000)

        // When: парсим
        val blocks = ContentBlockParser.parse(text)

        // Then: один TextBlock
        assertEquals("Should be parsed as a single block", 1, blocks.size)
        assertTrue("Should be a Text block", blocks[0] is ContentBlock.Text)
        assertEquals("Text should match", text, getText(blocks[0]))
    }

    @Test
    fun `serialize should handle 10K character text`() {
        // Given: блок с длинным текстом
        val text = generateText(10_000)
        val blocks = listOf(ContentBlock.Text(text))

        // When: сериализуем
        val result = ContentBlockParser.serialize(blocks)

        // Then: результат совпадает с исходным текстом
        assertEquals("Serialized text should match original", text, result)
    }

    @Test
    fun `round-trip parse serialize parse should preserve 10K text`() {
        // Given: текст ~10K символов
        val originalText = generateText(10_000)

        // When: parse → serialize
        val blocks1 = ContentBlockParser.parse(originalText)
        val serialized = ContentBlockParser.serialize(blocks1)
        val blocks2 = ContentBlockParser.parse(serialized)

        // Then: оба раза один блок с тем же текстом
        assertEquals("First parse should give one block", 1, blocks1.size)
        assertEquals("Second parse should give one block", 1, blocks2.size)
        assertEquals("Text should be preserved after round-trip", originalText, getText(blocks2[0]))
        assertEquals("Serialized text should match original", originalText, serialized)
    }

    @Test
    fun `parse should handle 10K text with emoji and unicode`() {
        // Given: текст 10K+ символов с эмодзи и unicode
        val emojiText = "Привет! Это текст с эмодзи: "
        val baseText = "Строка для заполнения"
        val builder = StringBuilder()
        while (builder.length < 10_500) {
            builder.append(emojiText)
            builder.append(baseText)
        }
        val text = builder.take(10_500).toString()

        // When: парсим
        val blocks = ContentBlockParser.parse(text)

        // Then: один блок с полным текстом
        assertEquals("Should be one block", 1, blocks.size)
        assertEquals("Text should be preserved with emoji and unicode", text, getText(blocks[0]))
    }

    @Test
    fun `parse should split long text into multiple blocks when separators present`() {
        // Given: длинный текст с разделителями (3 блока)
        val block1 = generateText(7_000)
        val block2 = generateText(7_000)
        val block3 = generateText(7_000)
        // Парсер: 2+ пустых строки подряд → разделитель
        val text = "$block1\n\n\n$block2\n\n\n$block3"

        // When: парсим
        val blocks = ContentBlockParser.parse(text)

        // Then: три блока
        assertEquals("Should be 3 blocks", 3, blocks.size)
        assertTrue("Block 1 is Text", blocks[0] is ContentBlock.Text)
        assertTrue("Block 2 is Text", blocks[1] is ContentBlock.Text)
        assertTrue("Block 3 is Text", blocks[2] is ContentBlock.Text)
        // Проверяем что тексты не пустые и содержат ожидаемый префикс
        assertTrue("Block 1 should not be empty", getText(blocks[0]).isNotEmpty())
        assertTrue("Block 2 should not be empty", getText(blocks[1]).isNotEmpty())
        assertTrue("Block 3 should not be empty", getText(blocks[2]).isNotEmpty())
        // Проверяем что каждый блок содержит примерно 7K символов (±10%)
        val block1Len = getText(blocks[0]).length
        assertTrue("Block 1 length $block1Len should be ~7000", block1Len in 6300..7700)
    }

    @Test
    fun `serialize should join multiple blocks with double newline separator`() {
        // Given: 4 блока по ~5K символов
        val blocks = List(4) { i ->
            ContentBlock.Text("Block $i: " + generateText(5_000))
        }

        // When: сериализуем
        val serialized = ContentBlockParser.serialize(blocks)

        // Then: serialize должен вернуть строку с 4 блоками, разделёнными "\n\n"
        // Проверяем что результат не пустой и содержит все префиксы
        assertTrue("Serialized should not be empty", serialized.isNotEmpty())
        for (i in 0..3) {
            assertTrue("Serialized should contain 'Block $i:'", serialized.contains("Block $i:"))
        }
        // Проверяем что есть разделители
        assertTrue("Serialized should contain block separators", serialized.contains("\n\n"))
    }

    @Test
    fun `parse should handle 50K text stress test`() {
        // Given: очень длинный текст 50K символов
        val text = generateText(50_000)

        // When: парсим и сериализуем
        val blocks = ContentBlockParser.parse(text)
        val serialized = ContentBlockParser.serialize(blocks)

        // Then: один блок, текст совпадает
        assertEquals("Should be one block", 1, blocks.size)
        assertEquals("Text should be preserved", text, getText(blocks[0]))
        assertEquals("Serialized should match", text, serialized)
    }
}
