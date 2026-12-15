package ru.whiteleaf.notes.common.utils

import org.junit.Assert.*
import org.junit.Test
import ru.whiteleaf.notes.domain.model.ContentBlock

/**
 * Unit-тесты на обработку special characters в ContentBlockParser.
 * Проверяет:
 * 1. Tab characters (\t)
 * 2. Windows line endings (\r\n)
 * 3. Mixed line endings
 * 4. Zero-width characters
 * 5. Control characters
 * 6. Mixed content: text + special chars + emoji
 *
 * ПРИМЕЧАНИЕ: RTL текст (арабский, иврит и др.) не поддерживается.
 * Приложение ориентировано на русскоязычных пользователей.
 */
class SpecialCharactersParsingTest {

    @Test
    fun `parse should handle tab characters in text`() {
        // Given: текст с табуляциями
        val text = "Первый столбец\tВторой столбец\tТретий столбец\n\n\nСтрока 2\tс\tтабами"

        // When: парсим
        val blocks = ContentBlockParser.parse(text)

        // Then: два блока, табы сохранены
        assertEquals("Should be 2 blocks", 2, blocks.size)
        assertEquals("Tab should be preserved in block 1", "Первый столбец\tВторой столбец\tТретий столбец", getText(blocks[0]))
        assertEquals("Tab should be preserved in block 2", "Строка 2\tс\tтабами", getText(blocks[1]))
    }

    @Test
    fun `parse should handle Windows line endings`() {
        // Given: текст с \r\n (Windows)
        val text = "Строка 1\r\n\r\n\r\nСтрока 2\r\n\r\n\r\nСтрока 3"

        // When: парсим
        val blocks = ContentBlockParser.parse(text)

        // Then: 3 блока (парсер использует content.lines() которая обрабатывает \r\n)
        assertEquals("Should be 3 blocks", 3, blocks.size)
        for (i in blocks.indices) {
            val blockText = getText(blocks[i])
            assertFalse("Block $i should not contain \\r", blockText.contains('\r'))
        }
    }

    @Test
    fun `parse should handle mixed line endings`() {
        // Given: смешанные \n и \r\n
        val text = "Line 1\nLine 2\r\n\r\n\r\nLine 3\nLine 4"

        // When: парсим
        val blocks = ContentBlockParser.parse(text)

        // Then: 2 блока
        assertEquals("Should be 2 blocks", 2, blocks.size)
        assertTrue("Block 1 should not contain \\r", getText(blocks[0]).contains('\r').not())
    }

    @Test
    fun `parse should handle zero width characters`() {
        // Given: текст с zero-width characters (U+200B)
        val text = "Text\u200Bwith\u200Bzero\u200Bwidth"

        // When: парсим
        val blocks = ContentBlockParser.parse(text)

        // Then: один блок, zero-width сохранены
        assertEquals("Should be 1 block", 1, blocks.size)
        assertEquals("Zero-width chars should be preserved", text, getText(blocks[0]))
    }

    @Test
    fun `parse should handle control characters`() {
        // Given: текст с control characters (Unicode escapes)
        val nullChar = 0.toChar().toString()
        val sohChar = 1.toChar().toString()
        val text = "Normal text${nullChar}Null char${sohChar}Start"

        // When: парсим
        val blocks = ContentBlockParser.parse(text)

        // Then: один блок, control chars сохранены
        assertEquals("Should be 1 block", 1, blocks.size)
        assertEquals("Control chars should be preserved", text, getText(blocks[0]))
    }

    @Test
    fun `parse should handle mixed content with special chars and emoji`() {
        // Given: смешанный текст
        val text = "Привет! \uD83C\uDF89\tЭто текст с табами и эмодзи.\n\n\nSecond paragraph with symbols: @#\$%^&*()"

        // When: парсим
        val blocks = ContentBlockParser.parse(text)

        // Then: 2 блока
        assertEquals("Should be 2 blocks", 2, blocks.size)
        assertTrue("Block 1 should contain tab", getText(blocks[0]).contains('\t'))
        assertTrue("Block 1 should contain emoji", getText(blocks[0]).contains("\uD83C\uDF89"))
        assertTrue("Block 2 should contain symbols", getText(blocks[1]).contains("@#\$%^&*()"))
    }

    @Test
    fun `serialize should preserve special characters`() {
        // Given: блоки со special characters
        val blocks = listOf(
            ContentBlock.Text("Tab\there\tand\there"),
            ContentBlock.Text("Emoji: \uD83D\uDE00\uD83D\uDE02\uD83D\uDD25")
        )

        // When: сериализуем
        val serialized = ContentBlockParser.serialize(blocks)

        // Then: все special chars сохранены
        assertTrue("Tab should be preserved", serialized.contains("\t"))
        assertTrue("Emoji should be preserved", serialized.contains("\uD83D\uDE00"))
    }

    @Test
    fun `round trip should preserve special characters`() {
        // Given: текст со special characters
        val original = "Tab:\t\tEmoji:\uD83D\uDE00"

        // When: round-trip
        val blocks = ContentBlockParser.parse(original)
        val serialized = ContentBlockParser.serialize(blocks)
        val parsed = ContentBlockParser.parse(serialized)

        // Then: всё совпадает
        assertEquals("Should be 1 block", 1, blocks.size)
        assertEquals("Original text should match", original, getText(blocks[0]))
        assertEquals("Serialized should match original", original, serialized)
    }

    private fun getText(block: ContentBlock): String =
        when (block) { is ContentBlock.Text -> block.text; else -> "" }
}
