package ru.whiteleaf.notes.presentation.note_edit.adapter

import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.EditText
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import ru.whiteleaf.notes.R
import ru.whiteleaf.notes.domain.model.ContentBlock
import ru.whiteleaf.notes.presentation.note_edit.SearchMatch
import ru.whiteleaf.notes.presentation.note_edit.SearchMatchTarget

/**
 * Основной адаптер для RecyclerView с блоками контента.
 * Использует точечные обновления вместо полной перерисовки.
 */
class ContentBlockAdapter :
    RecyclerView.Adapter<BlockViewHolder>() {

    private val items: MutableList<ContentBlock> = mutableListOf()
    private var onNoteSaved: (() -> Unit)? = null
    private var onBindCallback: ((Int, ContentBlock, (Int, String) -> Unit) -> Unit)? = null

    // Debounce handler для отложенного обновления текста
    private val debounceHandler = Handler(Looper.getMainLooper())
    private val debounceDelay = 500L // 500мс
    private val pendingUpdates = mutableMapOf<Int, String>() // position -> text
    
    private var onSearchTextChanged: (() -> Unit)? = null
    private var onSearchTap: ((Int) -> Unit)? = null // position -> block position
    var isSearchActive = false

    /**
     * Возвращает callback для отмены поиска при изменении текста.
     * Используется в тестах.
     */
    internal val searchTextChangedCallback: (() -> Unit)?
        get() = onSearchTextChanged

    /**
     * Возвращает callback для тапа на блок текста.
     * Используется в тестах.
     */
    internal val searchTapCallback: ((Int) -> Unit)?
        get() = onSearchTap

    /**
     * Очищает все отложенные debounce-задачи.
     * Используется в тестах для синхронного завершения debounce.
     */
    internal fun clearDebounceHandlers() {
        debounceHandler.removeCallbacksAndMessages(null)
        pendingUpdates.clear()
    }

    /**
     * Устанавливает callback для отмены поиска при изменении текста.
     */
    fun setOnSearchTextChanged(listener: () -> Unit) {
        onSearchTextChanged = listener
    }

    /**
     * Устанавливает callback для обновления currentMatchIndex при тапе на блок текста.
     */
    fun setOnSearchTap(listener: (Int) -> Unit) {
        onSearchTap = listener
    }

    /**
     * Устанавливает callback для сохранения всей заметки.
     * Вызывается при debounce обновлении текста.
     */
    fun setOnNoteSaved(listener: () -> Unit) {
        onNoteSaved = listener
    }

    /**
     * Устанавливает callback для bind ViewHolder.
     */
    fun setOnBindCallback(listener: (Int, ContentBlock, (Int, String) -> Unit) -> Unit) {
        onBindCallback = listener
    }

    /**
     * Обновляет список блоков с помощью DiffUtil.
     */
    fun submitList(newList: List<ContentBlock>) {
        val oldList = items.toList()
        val diffCallback = BlockDiffCallback(oldList, newList)
        val diffResult = DiffUtil.calculateDiff(diffCallback)

        items.clear()
        items.addAll(newList)
        diffResult.dispatchUpdatesTo(this)
    }

    /**
     * Обновляет данные блока без перерисовки ViewHolder.
     * Используется в onPause для сбора актуального текста.
     */
    fun updateDataOnly(position: Int, text: String) {
        if (position >= items.size) return

        val newBlock = when (val oldBlock = items[position]) {
            is ContentBlock.Text -> oldBlock.copy(text = text)
            is ContentBlock.Image -> oldBlock.copy(caption = text)
            is ContentBlock.Table -> oldBlock
        }

        items[position] = newBlock
    }


    /**
     * Обновляет текст блока с debounce (задержкой).
     * Вызывается при каждом изменении текста в EditText.
     * Реальное обновление происходит через 500мс после окончания ввода.
     */
    fun updateTextWithDebounce(position: Int, text: String) {
        // Сохраняем текст для debounce
        pendingUpdates[position] = text

        // Удаляем предыдущую задачу debounce
        debounceHandler.removeCallbacksAndMessages(position)

        // Планируем обновление через 500мс
        val runnable = Runnable {
            val newText = pendingUpdates.remove(position) ?: return@Runnable

            // Обновляем данные
            updateDataOnly(position, newText)

            // Сохраняем заметку
            onNoteSaved?.invoke()
        }

        debounceHandler.postDelayed(runnable, debounceDelay)
    }

    val currentList: List<ContentBlock>
        get() = items.toList()

    fun getItem(position: Int): ContentBlock = items[position]

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is ContentBlock.Text -> VIEW_TYPE_TEXT
            is ContentBlock.Image -> VIEW_TYPE_IMAGE
            is ContentBlock.Table -> VIEW_TYPE_TABLE
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BlockViewHolder {
        return when (viewType) {
            VIEW_TYPE_TEXT -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_text_block, parent, false)
                val editText = view.findViewById<EditText>(R.id.item_text_block_edit_text)
                TextBlockViewHolder(editText)
            }

            VIEW_TYPE_IMAGE -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_image_block, parent, false)
                ImageBlockViewHolder(view)
            }

            VIEW_TYPE_TABLE -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_table_block, parent, false)
                TableBlockViewHolder(view)
            }

            else -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_text_block, parent, false)
                val editText = view.findViewById<EditText>(R.id.item_text_block_edit_text)
                TextBlockViewHolder(editText)
            }
        }
    }

    override fun onBindViewHolder(holder: BlockViewHolder, position: Int) {
        val block = items[position]

        // Устанавливаем позицию в ViewHolder
        when (holder) {
            is TextBlockViewHolder -> holder.setAdapterPosition(position)
            is ImageBlockViewHolder -> holder.setAdapterPosition(position)
            is TableBlockViewHolder -> holder.setAdapterPosition(position)
        }

        // Передаём callback — debounce происходит внутри updateTextWithDebounce
        holder.bind(block) { pos, text ->
            updateTextWithDebounce(pos, text)
            // Если поиск активен и текст изменился — отменяем поиск
            if (isSearchActive) {
                onSearchTextChanged?.invoke()
            }
        }
        
        // Устанавливаем tag для отслеживания тапов
        holder.itemView.setOnClickListener {
            // Если поиск активен и пользователь тапнул на блок — обновляем currentMatchIndex
            if (isSearchActive) {
                onSearchTap?.invoke(position)
            }
        }
    }

    override fun getItemCount(): Int = items.size

    /**
     * Получить контент блока по позиции.
     */
    fun getContentAt(position: Int): String {
        return items[position].let { block ->
            when (block) {
                is ContentBlock.Text -> block.text
                is ContentBlock.Image -> block.caption
                is ContentBlock.Table -> block.rows.joinToString("\n") { it.joinToString("|") }
            }
        }
    }

    /**
     * Подсвечивает ВСЕ content matches в ViewHolder'ах.
     * Вызывается ОДИН РАЗ при рендере поиска — все matches для каждого блока подсвечиваются сразу.
     */
    fun highlightAllContentMatches(matches: List<SearchMatch>, color: Int, recyclerView: RecyclerView) {
        // Группируем matches по блокам
        val blockMatches = mutableMapOf<Int, MutableList<Int>>() // position -> [start, end, start, end, ...]
        
        for ((start, end, target) in matches) {
            if (target != SearchMatchTarget.CONTENT) continue
            
            val position = findContentBlockPosition(start)
            if (position == RecyclerView.NO_POSITION) continue
            
            val localStart = start - getBlockStartOffset(position)
            val localEnd = end - getBlockStartOffset(position)
            
            blockMatches.getOrPut(position) { mutableListOf() }.apply {
                add(localStart)
                add(localEnd)
            }
        }
        
        // Подсвечиваем каждый блок ОДИН РАЗ
        for ((position, indices) in blockMatches) {
            val holder = recyclerView.findViewHolderForAdapterPosition(position)
            if (holder is TextBlockViewHolder) {
                // Разделяем starts и ends
                val starts = indices.filterIndexed { i, _ -> i % 2 == 0 }
                val ends = indices.filterIndexed { i, _ -> i % 2 == 1 }
                holder.highlightAllMatches(starts, ends, color)
            }
        }
    }

    /**
     * Ищет позицию TextBlock в контенте по смещению.
     */
    private fun findContentBlockPosition(contentOffset: Int): Int {
        var currentOffset = 0
        for ((i, element) in items.withIndex()) {
            val block = element
            if (block is ContentBlock.Text) {
                val blockLength = block.text.length + 2 // +2 для разделителя \n\n
                if (contentOffset in currentOffset until currentOffset + block.text.length) {
                    return i
                }
                currentOffset += blockLength
            }
        }
        return RecyclerView.NO_POSITION
    }

    /**
     * Возвращает глобальное смещение начала блока в полном контенте.
     */
    internal fun getBlockStartOffset(position: Int): Int {
        var offset = 0
        for (i in 0 until position) {
            val block = items.getOrNull(i)
            if (block is ContentBlock.Text) {
                offset += block.text.length + 2 // +2 для разделителя \n\n
            }
        }
        return offset
    }

    /**
     * Очищает подсветку во всех ViewHolder'ах.
     */
    fun clearAllHighlights(recyclerView: RecyclerView) {
        for (i in 0 until itemCount) {
            val holder = recyclerView.findViewHolderForAdapterPosition(i)
            if (holder is TextBlockViewHolder) {
                holder.clearHighlight()
            }
        }
    }

    companion object {
        private const val VIEW_TYPE_TEXT = 0
        private const val VIEW_TYPE_IMAGE = 1
        private const val VIEW_TYPE_TABLE = 2
    }
}

/**
 * DiffUtil callback для вычисления разницы между списками блоков.
 */
class BlockDiffCallback(
    private val oldList: List<ContentBlock>,
    private val newList: List<ContentBlock>
) : DiffUtil.Callback() {

    override fun getOldListSize(): Int = oldList.size

    override fun getNewListSize(): Int = newList.size

    override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return oldList[oldItemPosition]::class == newList[newItemPosition]::class &&
                oldList[oldItemPosition] == newList[newItemPosition]
    }

    override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return oldList[oldItemPosition] == newList[newItemPosition]
    }
}
