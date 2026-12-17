package ru.whiteleaf.notes.common.utils

import ru.whiteleaf.notes.domain.model.ContentBlock

/**
 * Парсер, который преобразует обычный текст заметки в список ContentBlock.
 * 
 * Правила парсинга:
 * - 3+ символов '\n' подряд (2+ пустые строки) → разделитель блоков
 * - Строки, начинающиеся с http:// или https:// → ImageBlock
 * - Остальное → TextBlock (включая строки с разделителями | , ;)
 * - Пустые строки внутри блока сохраняются — пользователь может их редактировать
 * 
 * Таблицы создаются явно через меню вставки блока,
 * а не автоматически из текста.
 * 
 * Сериализация: склеивает тексты блоков без добавления сепаратора.
 * Пользователь видит то, что редактирует — нет рассинхрона между парсингом и сериализацией.
 */
object ContentBlockParser {

    /**
     * Количество пустых строк, которое считается разделителем блоков.
     * 2 пустые строки = 3 символа '\n' подряд.
     */
    const val EMPTY_LINES_REQUIRED = 2

    /**
     * Парсит текст заметки в список блоков.
     * Блок заканчивается при встрече 2+ пустых строк подряд.
     * Пустые строки внутри блока сохраняются — пользователь может их редактировать.
     */
    fun parse(content: String): List<ContentBlock> {
        if (content.isBlank()) return emptyList()

        val lines = content.lines()
        val blocks = mutableListOf<ContentBlock>()
        val textBuffer = mutableListOf<String>()
        var emptyCount = 0
        var order = 0

        fun flushTextBuffer() {
            if (textBuffer.isNotEmpty()) {
                blocks.add(ContentBlock.text(textBuffer.joinToString("\n"), order++))
                textBuffer.clear()
            }
        }

        for (line in lines) {
            when {
                line.isEmpty() -> {
                    emptyCount++
                    textBuffer.add("")
                }

                isImageUrl(line) -> {
                    flushTextBuffer()
                    emptyCount = 0
                    blocks.add(ContentBlock.image(line, order = order++))
                }

                else -> {
                    if (emptyCount >= EMPTY_LINES_REQUIRED) {
                        // 2+ пустых строки подряд было до этого → новый блок
                        flushTextBuffer()
                    }
                    textBuffer.add(line)
                    emptyCount = 0
                }
            }
        }

        flushTextBuffer()
        return blocks
    }

    /**
     * Конвертирует список блоков обратно в обычный текст.
     * Склеивает тексты блоков без добавления сепаратора —
     * пользователь видит то, что редактирует.
     */
    fun serialize(blocks: List<ContentBlock>): String {
        return blocks.joinToString("\n") { block ->
            when (block) {
                is ContentBlock.Text -> block.text
                is ContentBlock.Image -> block.imagePath
                is ContentBlock.Table -> serializeTable(block)
            }
        }
    }

    /**
     * Проверяет, является ли строка URL изображения.
     */
    private fun isImageUrl(line: String): Boolean {
        return line.startsWith("http://") || line.startsWith("https://") ||
               line.startsWith("file://") || line.startsWith("content://")
    }

    /**
     * Конвертирует таблицу обратно в строковое представление.
     */
    private fun serializeTable(table: ContentBlock.Table): String {
        return table.rows.joinToString("\n") { row ->
            row.joinToString("|")
        }
    }
}
