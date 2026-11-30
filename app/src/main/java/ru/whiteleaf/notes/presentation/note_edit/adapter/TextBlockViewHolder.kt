package ru.whiteleaf.notes.presentation.note_edit.adapter

import android.text.Editable
import android.text.Spannable
import android.text.TextWatcher
import android.text.style.BackgroundColorSpan
import android.view.View
import android.widget.EditText
import androidx.recyclerview.widget.RecyclerView
import ru.whiteleaf.notes.domain.model.ContentBlock

/**
 * ViewHolder для текстового блока.
 * Обновляет контент через debounce (500мс) после окончания ввода.
 */
class TextBlockViewHolder(
    private val editText: EditText
) : BlockViewHolder(editText) {

    private var textWatcher: TextWatcher? = null
    private var onTextChanged: ((Int, String) -> Unit)? = null
    private var currentText: String = ""
    private var adapterPosition: Int = RecyclerView.NO_POSITION

    override fun bind(block: Any, onTextChanged: ((Int, String) -> Unit)?) {
        this.onTextChanged = onTextChanged
        
        // Удаляем предыдущий watcher
        textWatcher?.let { editText.removeTextChangedListener(it) }
        
        // Устанавливаем currentText ДО добавления watcher и setText
        val text = (block as? ContentBlock.Text)?.text ?: ""
        currentText = text
        editText.setText(text)
        editText.visibility = View.VISIBLE
        
        textWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val newText = s?.toString() ?: ""
                if (newText != currentText) {
                    currentText = newText
                    // Вызываем callback — debounce происходит в ContentBlockAdapter
                    onTextChanged?.invoke(adapterPosition, newText)
                }
            }
        }
        
        editText.addTextChangedListener(textWatcher)
    }

    /**
     * Устанавливает позицию блока в адаптере.
     */
    fun setAdapterPosition(position: Int) {
        this.adapterPosition = position
        editText.tag = position
    }

    /**
     * Возвращает актуальный текст из EditText.
     */
    override fun getContent(): String {
        val text = editText.text?.toString() ?: ""
        if (currentText != text) {
            currentText = text
        }
        return currentText
    }

    override fun getEditText(): EditText? = editText

    /**
     * Очищает всю подсветку в EditText.
     * Вызывается только при отмене поиска.
     */
    fun clearHighlight() {
        val editable = editText.text ?: return
        editable.getSpans(0, editable.length, BackgroundColorSpan::class.java)
            .forEach { editable.removeSpan(it) }
    }

    /**
     * Устанавливает подсветку для ВСЕХ matches в текстовом блоке.
     * Вызывается ОДИН РАЗ при рендере поиска.
     * Вызывается ПОВТОРНО при отмене поиска и новом поиске.
     */
    fun highlightAllMatches(starts: List<Int>, ends: List<Int>, color: Int) {
        val editable = editText.text ?: return
        
        // Удаляем старые подсветки
        editable.getSpans(0, editable.length, BackgroundColorSpan::class.java)
            .forEach { editable.removeSpan(it) }
        
        // Устанавливаем новые
        for (i in starts.indices) {
            val start = starts[i]
            val end = ends[i]
            if (start >= 0 && end <= editable.length && start < end) {
                editable.setSpan(
                    BackgroundColorSpan(color),
                    start,
                    end,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
    }

    override fun toString(): String {
        return "TextBlockViewHolder(position=$adapterPosition, text='${editText.text}')"
    }
}
