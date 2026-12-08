package ru.whiteleaf.notes.presentation.note_edit


import android.os.Bundle
import android.text.Spannable
import android.text.style.BackgroundColorSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.addCallback
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.core.widget.NestedScrollView
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import ru.whiteleaf.notes.R
import ru.whiteleaf.notes.common.classes.BindingFragment
import ru.whiteleaf.notes.common.utils.ContextMenuHelper
import ru.whiteleaf.notes.common.utils.ContentBlockParser
import ru.whiteleaf.notes.common.utils.DialogHelper
import ru.whiteleaf.notes.common.utils.RecyclerViewScrollManager
import ru.whiteleaf.notes.common.utils.syncTextsFromRecyclerView
import ru.whiteleaf.notes.common.utils.ShareHelper
import ru.whiteleaf.notes.databinding.FragmentNoteEditBinding
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import ru.whiteleaf.notes.common.utils.DialogHelper.createChangeDateDialog
import ru.whiteleaf.notes.common.utils.formatDate
import ru.whiteleaf.notes.common.utils.hideKeyboard
import ru.whiteleaf.notes.common.utils.showKeyboard
import ru.whiteleaf.notes.common.utils.toggleSecurePreview
import ru.whiteleaf.notes.domain.model.ContentBlock
import ru.whiteleaf.notes.presentation.note_edit.adapter.ContentBlockAdapter
import ru.whiteleaf.notes.presentation.note_edit.adapter.TextBlockViewHolder
import ru.whiteleaf.notes.presentation.root.RootActivity
import ru.whiteleaf.notes.presentation.root.RootViewModel
import ru.whiteleaf.notes.presentation.search.SearchableFragment
import kotlin.getValue
import kotlin.math.abs

class NoteEditFragment : BindingFragment<FragmentNoteEditBinding>(), SearchableFragment {

    private val viewModel: NoteEditViewModel by viewModel {
        parametersOf(args.noteId, args.notebookPath, args.searchQuery, args.contentPosition)
    }

    private val rootViewModel: RootViewModel by activityViewModel()

    private val args: NoteEditFragmentArgs by navArgs()

    private var isExternalSearch = false

    private var isTitleRendering = false
    private var notSaveOnPause = false
    private var wasInterrupted = false

    private lateinit var titleEditText: EditText
    private lateinit var buttonScroll: ImageButton
    private lateinit var noteScrollView: NestedScrollView
    private lateinit var noteBlocked: LinearLayout
    private lateinit var noteBlockedUnsaved: LinearLayout
    private lateinit var btnLockIndicator: ImageButton
    private lateinit var searchView: SearchView
    private lateinit var optionsButton: ImageButton
    private lateinit var progressBar: ProgressBar
    private lateinit var nextButton: ImageButton
    private lateinit var prevButton: ImageButton
    private lateinit var llMatchButtons: LinearLayout

    private lateinit var blockAdapter: ContentBlockAdapter

    private var windowFocusListener: ViewTreeObserver.OnWindowFocusChangeListener? = null
    private var focusObserver: ViewTreeObserver? = null

    private var highlightColor = 0

    // Сохраняем поисковый запрос при потере фокуса для восстановления при возврате
    private var savedSearchQuery: String? = null

    override fun createBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentNoteEditBinding {
        return FragmentNoteEditBinding.inflate(inflater, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        titleEditText = binding.noteEditTitle
        buttonScroll = binding.noteScrollDown
        noteScrollView = binding.noteEditScrollView
        noteBlocked = binding.llBlocked
        noteBlockedUnsaved = binding.llBlockedUnsaved
        progressBar = binding.noteEditProgressBar
        nextButton = binding.nextMatch
        prevButton = binding.prevMatch
        llMatchButtons = binding.llPrevNextButtons

        btnLockIndicator = requireActivity().findViewById(R.id.btn_lock_indicator)
        optionsButton = requireActivity().findViewById(R.id.btn_options_menu)
        searchView = requireActivity().findViewById(R.id.search_view)
        highlightColor = ContextCompat.getColor(requireContext(), R.color.blue_transparent)

        if (args.searchQuery != null) isExternalSearch = true

        setupBlockAdapter()
        setupTitleEditText()
        setupSecurityPreview()
        setupWindowFocusChangeListener(view)
        setupOptionsMenu()
        setupObservers()
        setupScrollDown()
        setupEditTexts()
        setupClickListeners()
        setupBackCallback()
        setupSearchView()
    }

    private fun setupBlockAdapter() {
        blockAdapter = ContentBlockAdapter()
        binding.noteEditRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.noteEditRecycler.adapter = blockAdapter

        // Устанавливаем callback для сохранения заметки
        // Debounce (500мс) происходит автоматически внутри adapter при каждом изменении текста
        blockAdapter.setOnNoteSaved {
            val content = blockAdapter.currentList.joinToString("\n\n") { block ->
                when (block) {
                    is ContentBlock.Text -> block.text
                    is ContentBlock.Image -> block.imagePath
                    is ContentBlock.Table -> block.rows.joinToString("\n") { it.joinToString("|") }
                }
            }
            viewModel.updateNoteContent(content)
        }

        // Устанавливаем callback для отмены поиска при изменении текста
        blockAdapter.setOnSearchTextChanged {
            println("DEBUG: NoteEditFragment: blockAdapter.setOnSearchTextChanged^ cancel search")
            (requireActivity() as RootActivity).cancelSearch()
        }

        // Устанавливаем callback для обновления currentMatchIndex при тапе на блок текста
        blockAdapter.setOnSearchTap { position ->
            // Находим ближайшее вхождение к позиции тапа
            val state = viewModel.noteEditState.value
            if (state is NoteEditState.Success &&
                state.searchState != null
            ) {
                val searchState = state.searchState
                val globalOffset = blockAdapter.getBlockStartOffset(position)
                val blockText = blockAdapter.getItem(position).let {
                    if (it is ContentBlock.Text) it.text else ""
                }

                // Ищем ближайшее вхождение к позиции тапа
                var closestIndex = searchState.currentMatchIndex
                var minDistance = Int.MAX_VALUE

                for ((i, match) in searchState.matches.withIndex()) {
                    if (match.target != SearchMatchTarget.CONTENT) continue

                    // Вычисляем смещение этого match от начала блока
                    val matchOffset = match.start - globalOffset
                    val matchCenter = matchOffset + (match.end - matchOffset) / 2
                    val tapCenter = blockText.length / 2

                    val distance = abs(matchCenter - tapCenter)
                    if (distance < minDistance) {
                        minDistance = distance
                        closestIndex = i
                    }
                }

                println("DEBUG: NoteEditFragment: blockAdapter.setOnSearchTap: current index=$closestIndex")
                // Обновляем currentMatchIndex
                viewModel.updateCurrentMatchIndex(closestIndex)
            }
        }
    }

    private fun setupSearchView() {
        searchView.queryHint = "Поиск по заметке"
    }

    override fun onBackPressed(): Boolean {
        println("DEBUG: NoteEditFragment: onBackPressed: isSearching=${rootViewModel.isSearching()}, external search query=${args.searchQuery}")
        if (rootViewModel.isSearching()) {
            if (isExternalSearch) {
                return false //Будет обработано в activity
            } else {
                (requireActivity() as RootActivity).cancelSearch()
                isExternalSearch = false
                return true  // событие обработано, навигацию не трогаем
            }
        } else {
            return false
        }
    }

    private fun setupBackCallback() {
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) {
            println("DEBUG: NoteEditFragment: BackCallback: isSearching=${rootViewModel.isSearching()}, external search query=${args.searchQuery}")
            if (rootViewModel.isSearching()) {
                if (isExternalSearch) {
                    findNavController().navigateUp()
                } else {
                    (requireActivity() as RootActivity).cancelSearch()
                    isExternalSearch = false
                }
            } else {
                findNavController().navigateUp()
            }
        }
    }

    private fun setupSecurityPreview() {
        toggleSecurePreview(requireActivity(), viewModel.getEncryptionStatus())
    }

    private fun setupWindowFocusChangeListener(view: View) {
        val observer = view.viewTreeObserver
        val listener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            onFocusChanged(hasFocus)
        }
        focusObserver = observer
        windowFocusListener = listener
        observer.addOnWindowFocusChangeListener(listener)
    }

    fun onFocusChanged(hasFocus: Boolean) {
        if (!hasFocus) {
            //при переходе фокуса, клавиатура скрывается системой

            // Сохраняем поисковый запрос, если поиск активен
            if (rootViewModel.isSearching()) {
                savedSearchQuery = searchView.query.toString().takeIf { it.isNotEmpty() }
            }

            viewModel.updateNoteTitleIfChanged(titleEditText.text.toString()) //Обновляем только заголовок, т.к. контент и так сохраняется при любом изменении
            viewModel.rememberNoteScrollPosition(noteScrollView.scrollY)
            wasInterrupted = true
            println("DEBUG: NoteEditFragment: Focus cleared")
        } else if (wasInterrupted) {
            wasInterrupted = false
            //contentEditText.clearFocus() //снимаем фокус с контента, чтобы клавиатура могла включиться потом

            println("DEBUG: NoteEditFragment: Window focus received")
            viewModel.reloadNotePosition()

            // Восстанавливаем поиск, если он был активен
            savedSearchQuery?.let { query ->
                savedSearchQuery = null
                viewModel.onSearchQuerySubmitted(query)
            }
        }
    }

    private fun setupObservers() {
        viewModel.noteEditState.observe(viewLifecycleOwner) { state ->
            renderState(state)
        }

        viewModel.navigationEvent.observe(viewLifecycleOwner) { event ->
            renderEvent(event)
        }
    }

    private fun setupScrollDown() {
        // Scroll detection for RecyclerView
        RecyclerViewScrollManager.setupScrollDetection(
            recyclerView = binding.noteEditRecycler,
            scrollView = noteScrollView,
            button = buttonScroll
        )

        // Также обновляем scroll position при скролле
        noteScrollView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            viewModel.rememberNoteScrollPosition(scrollY)
        }
    }

    private fun setupEditTexts() {
        // Обновляем состояние режима редактирования
//        binding.noteEditRecycler.addOnChildAttachStateChangeListener(object : RecyclerView.OnChildAttachStateChangeListener {
//            override fun onChildViewAttachedToWindow(view: View) {
//                if (view is EditText) {
//                    RecyclerViewScrollManager.isEditingMode = true
//                }
//            }
//
//            override fun onChildViewDetachedFromWindow(view: View) {
//                if (view is EditText) {
//                    RecyclerViewScrollManager.isEditingMode = false
//                }
//            }
//        })
    }

    private fun setupClickListeners() {

        binding.noteEditDate.setOnClickListener { changeNoteDate() }

        binding.unlockButton.setOnClickListener {
            viewModel.unlockNote(requireContext())
        }

        binding.unlockAndSaveButton.setOnClickListener {
            viewModel.unlockAndSavePendingContent(requireContext())
        }

        binding.cancelButton.setOnClickListener { findNavController().popBackStack() }

        nextButton.setOnClickListener {
            val (focusTarget, globalCursorPos) = getActiveFocusInfo()
            viewModel.nextMatch(focusTarget, globalCursorPos)
        }
        prevButton.setOnClickListener {
            val (focusTarget, globalCursorPos) = getActiveFocusInfo()
            viewModel.previousMatch(focusTarget, globalCursorPos)
        }
    }

    override fun onSearchQueryChanged(query: String) {
        //не ищем пока не нажмет сабмит
        titleEditText.clearFocus()
        //contentEditText.clearFocus()
        clearHighlights()
        viewModel.onSearchCleared()

        if (query == "") {
            isExternalSearch = false
        }
    }

    /**
     * Очищает все подсветки (заголовок и контент).
     */
    private fun clearHighlights() {

        // Деактивируем режим поиска в адаптере
        blockAdapter.isSearchActive = false

        // Очищаем заголовок - убираем Spannable, но сохраняем текст
        isTitleRendering = true
        titleEditText.setText(titleEditText.text.toString())
        isTitleRendering = false

        // Очищаем контент в RecyclerView
        blockAdapter.clearAllHighlights(binding.noteEditRecycler)

        // Снимаем выделение с заголовка
        //titleEditText.setSelection(0)
    }

    /**
     * Устанавливает слушатель для сохранения заголовка (если он изменился) после ухода фокуса,
     * устанавливает TextWatcher на заголовок для отмены поиска при изменении текста.
     */
    private fun setupTitleEditText() {

        titleEditText.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.updateNoteTitleIfChanged(titleEditText.text.toString())
        }

        titleEditText.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                // Если поиск активен, но не в момент рендера заметки, и текст заголовка изменился —
                // отменяем поиск, при этом сохраняем введенное название после отмены поиска и ставим курсор где он был
                if (!isTitleRendering && blockAdapter.isSearchActive) {
                    val pos = titleEditText.selectionStart
                    val text = s.toString()
                    val index = if (pos <= text.lastIndex) pos else 0
                    titleEditText.clearFocus()
                    println("DEBUG: NoteEditFragment: afterTextChanged: text=$text pos=$pos index=$index")

                    (requireActivity() as RootActivity).cancelSearch()

                    titleEditText.setText(text)
                    titleEditText.setSelection(index)
                    titleEditText.requestFocus()

                    showKeyboard(titleEditText)
                }
            }
        })
    }

    override fun onSearchQuerySubmitted(query: String) {
        viewModel.onSearchQuerySubmitted(query)
        isExternalSearch = false
    }

    override fun onSearchCleared() {
        println("DEBUG: NoteEditFragment: onSearchCleared()")
        clearHighlights()
        viewModel.onSearchCleared()
        isExternalSearch = false
    }

    override fun onSearchStarted() {}

    fun changeNoteDate() {
        val note = viewModel.getNote() ?: return
        createChangeDateDialog(
            note.modifiedAt,
            onDateSelected = { date -> viewModel.updateNoteDate(date) }
        ).show(childFragmentManager, "date_picker")
    }

    private fun setupOptionsMenu() {

        optionsButton.setOnClickListener {
            titleEditText.clearFocus()
            //contentEditText.clearFocus()
            ContextMenuHelper.showPopupMenu(
                context = requireContext(),
                anchorView = optionsButton,
                items = ContextMenuHelper.getOptionsMenuItemsNoteEdit(optionsButton.context),
                onItemSelected = { itemId ->
                    when (itemId) {
                        R.id.options_rename_note -> onOptionsRenameNote()
                        R.id.options_change_note_date -> onOptionsChangeNoteDate()
                        R.id.options_move_note -> onOptionsMoveNote()
                        R.id.options_share_note -> onOptionsShareNote()
                        R.id.options_share_note_file -> onOptionsShareNoteFile()
                        R.id.options_delete_note -> onOptionsDeleteNote()
                    }
                }
            )
        }
    }

    private fun onOptionsRenameNote() {
        titleEditText.requestFocus()
    }

    private fun onOptionsChangeNoteDate() = changeNoteDate()

    private fun onOptionsMoveNote() {
        DialogHelper.createMoveNoteDialog(
            requireContext(),
            viewModel.getAllNotebooks(),
            args.notebookPath ?: "",
        ) { targetNotebookPath ->
            viewModel.moveNote(requireContext(), targetNotebookPath)
        }.show()
    }

    private fun onOptionsShareNote() {
        viewModel.shareNote(requireContext())
    }

    private fun onOptionsShareNoteFile() {
        if (noteIsNotEmpty()) viewModel.shareFile(requireContext())
        else renderMessage("Пустая заметка")
    }

    private fun onOptionsDeleteNote() {
        DialogHelper.createDeleteNoteConfirmationDialog(
            requireContext(),
            titleEditText.text.toString()
        )
        { viewModel.deleteNote() }.show()
    }

    private fun renderState(state: NoteEditState) {
        when (state) {

            is NoteEditState.Success -> {
                val st =
                    if (state.searchState == null) "search state is null" else state.searchState.debugString()
                println("DEBUG: NoteEditFragment: Rendering note, $st")
                noteScrollView.visibility = View.VISIBLE
                progressBar.visibility = View.GONE
                noteBlocked.visibility = View.GONE
                noteBlockedUnsaved.visibility = View.GONE
                searchView.visibility = View.VISIBLE

                if (state.isEncrypted) {
                    btnLockIndicator.setImageResource(R.drawable.ic_ind_unlocked)
                    btnLockIndicator.visibility = View.VISIBLE
                    btnLockIndicator.setOnClickListener(null)
                    btnLockIndicator.setOnClickListener { viewModel.lockNote() }
                } else
                    btnLockIndicator.visibility = View.GONE

                val note = state.note
                // Когда searchState == null (поиск отменён), используем текущий текст из titleEditText
                // Это сохраняет изменения заголовка, сделанные пользователем во время поиска
                val currentTitle = titleEditText.text.toString()
                if (currentTitle.isEmpty()) titleEditText.setText(note.title)

                binding.noteEditDate.text = formatDate(note.modifiedAt)

                val blocks = ContentBlockParser.parse(note.content).takeIf { it.isNotEmpty() }
                    ?: listOf(ContentBlock.Text(""))
                blockAdapter.submitList(blocks)

                val searchState = state.searchState

                if (searchState != null) {
                    //результаты поиска
                    optionsButton.visibility = View.GONE
                    println("DEBUG: NoteEditFragment: rendering matches, searchState=${searchState.debugString()}")
                    renderSearchResults(searchState)
                } else {
                    //Обычный вид

                    optionsButton.visibility = View.VISIBLE
                    println("DEBUG: NoteEditFragment: rendering note no search")

                    noteScrollView.post { noteScrollView.scrollTo(0, state.scrollPosition) }
                    llMatchButtons.visibility = View.GONE
                }
            }

            NoteEditState.Loading -> {
                println("DEBUG: NoteEditFragment: Rendering loading")
                noteScrollView.visibility = View.GONE
                progressBar.visibility = View.VISIBLE
                noteBlocked.visibility = View.GONE
                noteBlockedUnsaved.visibility = View.GONE
                btnLockIndicator.visibility = View.GONE
                searchView.visibility = View.GONE
                optionsButton.visibility = View.GONE
                llMatchButtons.visibility = View.GONE
            }

            is NoteEditState.Error -> {
                println("DEBUG: NoteEditFragment: Rendering error")
                noteScrollView.visibility = View.GONE
                progressBar.visibility = View.GONE
                noteBlocked.visibility = View.GONE
                noteBlockedUnsaved.visibility = View.GONE
                btnLockIndicator.visibility = View.GONE
                searchView.visibility = View.GONE
                optionsButton.visibility = View.GONE
                buttonScroll.visibility = View.GONE
                renderMessage(state.message)
                llMatchButtons.visibility = View.GONE
            }

            is NoteEditState.Blocked -> {
                println("DEBUG: NoteEditFragment: Rendering blocked hasChanges=${state.hasUnsavedChanges}")
                hideKeyboard(titleEditText)

                progressBar.visibility = View.GONE

                if (state.hasUnsavedChanges) {
                    noteBlocked.visibility = View.GONE
                    noteBlockedUnsaved.visibility = View.VISIBLE
                } else {
                    noteBlocked.visibility = View.VISIBLE
                    noteBlockedUnsaved.visibility = View.GONE
                }
                noteScrollView.visibility = View.GONE
                btnLockIndicator.setImageResource(R.drawable.ic_ind_locked)
                btnLockIndicator.visibility = View.VISIBLE
                searchView.visibility = View.GONE
                optionsButton.visibility = View.GONE
                llMatchButtons.visibility = View.GONE
            }
        }
    }

    private fun renderSearchResults(state: SearchState) {
        val note = viewModel.getNote() ?: return

        println("DEBUG: renderSearchResults: matches.size=${state.matches.size}, currentMatchIndex=${state.currentMatchIndex}")

        // Устанавливаем заголовок с подсветкой всех TITLE match
        isTitleRendering = true
        highlightAndSetTitle(note.title, state)
        isTitleRendering = false

        // Активируем режим поиска в адаптере
        blockAdapter.isSearchActive = true

        // Подсвечиваем все CONTENT match одним цветом
        val allMatches = state.matches
        if (allMatches.isNotEmpty()) {
            // Дожидаемся рендера RecyclerView перед подсветкой
            binding.noteEditRecycler.post {
                // Очищаем все подсветки контента
                blockAdapter.clearAllHighlights(binding.noteEditRecycler)

                // Подсвечиваем ВСЕ CONTENT match ОДИН РАЗ
                blockAdapter.highlightAllContentMatches(
                    allMatches,
                    highlightColor,
                    binding.noteEditRecycler
                )

                // Получаем текущий match и скроллим к нему
                val currentMatch = allMatches[state.currentMatchIndex]
                scrollToCurrentMatch(currentMatch)
            }
        }

        //buttonScroll.visibility = View.GONE

        // Кнопки навигации видны если несколько вхождений
        llMatchButtons.visibility = if (allMatches.size > 1) View.VISIBLE else View.GONE

        // Кнопки активны когда есть > 1 совпадение и мы не на последнем
        prevButton.isEnabled = allMatches.size > 1 && state.currentMatchIndex > 0
        nextButton.isEnabled = allMatches.size > 1 && state.currentMatchIndex < allMatches.lastIndex

        println("DEBUG: renderSearchResults: llMatchButtons.visibility=${llMatchButtons.visibility}, prevEnabled=${prevButton.isEnabled}, nextEnabled=${nextButton.isEnabled}")
    }

    /**
     * Устанавливает заголовок с подсветкой всех TITLE match.
     * Текущий TITLE match дополнительно выделяется через setSelection.
     */
    private fun highlightAndSetTitle(title: String, state: SearchState) {
        val spannable = android.text.SpannableString(title)

        // Подсвечиваем все TITLE match одним цветом
        for ((start, end, target) in state.matches) {
            if (target == SearchMatchTarget.TITLE) {
                if (start >= 0 && end <= spannable.length && start < end) {
                    spannable.setSpan(
                        BackgroundColorSpan(highlightColor),
                        start,
                        end,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
        }

        titleEditText.setText(spannable, TextView.BufferType.SPANNABLE)

        // Устанавливаем selection на текущий TITLE match (выделяем всю фразу)
        val currentMatch = state.matches[state.currentMatchIndex]
        if (currentMatch.target == SearchMatchTarget.TITLE) {
            titleEditText.post {
                val safeStart = currentMatch.start.coerceIn(0, titleEditText.text.length)
                val safeEnd = currentMatch.end.coerceIn(0, titleEditText.text.length)
                if (safeStart < safeEnd) {
                    // requestFocus() нужен, чтобы EditText принял setSelection и показал выделение
                    titleEditText.requestFocus()
                    // setSelection(start, end) выделяет ВСЮ фразу, а не только курсор
                    titleEditText.setSelection(safeStart, safeEnd)
                }
            }
        }
    }

    /**
     * Скроллит к текущему match.
     */
    private fun scrollToCurrentMatch(match: SearchMatch) {
        if (match.target == SearchMatchTarget.CONTENT) {
            scrollToContentMatch(match)
        }
    }

    /**
     * Скроллит к TextBlock, содержащему match в контенте.
     * Устанавливает selection (подсветка уже установлена при рендере поиска).
     */
    private fun scrollToContentMatch(match: SearchMatch) {
        // Находим позицию блока в RecyclerView
        var currentOffset = 0
        for (i in 0 until blockAdapter.itemCount) {
            val block = blockAdapter.getItem(i)
            if (block is ContentBlock.Text) {
                val blockLength = block.text.length + 2 // +2 для \n\n
                if (match.start in currentOffset until currentOffset + block.text.length) {
                    // Нашли блок — скроллим к нему.
                    // Вычисляем локальные смещения для этого блока
                    val localStart = match.start - currentOffset
                    val localEnd = match.end - currentOffset

                    binding.noteEditRecycler.post {
                        val holder = binding.noteEditRecycler.findViewHolderForAdapterPosition(i)
                        if (holder is TextBlockViewHolder) {
                            // Скроллим NestedScrollView к этому блоку
                            val targetY = holder.itemView.top + noteScrollView.scrollY
                            noteScrollView.smoothScrollTo(0, targetY)

                            // Устанавливаем selection (подсветка уже есть)
                            val et = holder.getEditText()
                            if (et?.hasFocus() != true) {
                                et?.requestFocus()
                            }
                            et?.setSelection(localStart, localEnd)
                        }
                    }
                    return
                }
                currentOffset += blockLength
            }
        }
    }

    private fun renderEvent(event: NoteEditNavigationEvent?) {
        if (event == null) return

        println("DEBUG: NoteEditFragment: renderEvent: event=$event")

        when (event) {
            NoteEditNavigationEvent.NavigateBack -> {
                println("DEBUG: NoteEditFragment: NavigateBack")
                notSaveOnPause = true
                findNavController().popBackStack()
                viewModel.clearEvent()
            }

            is NoteEditNavigationEvent.ShareFile -> {
                ShareHelper.shareFile(requireContext(), event.uri)
                viewModel.clearEvent()
            }

            is NoteEditNavigationEvent.ShareNote -> {
                ShareHelper.shareNote(requireContext(), event.note)
                viewModel.clearEvent()
            }

            is NoteEditNavigationEvent.ShowMessage -> {
                renderMessage(event.message)
                viewModel.clearEvent()
            }

            NoteEditNavigationEvent.ShowBiometric -> {
                viewModel.unlockAndLoad(requireContext())
                viewModel.clearEvent()
            }
        }
    }

    private fun renderMessage(msg: String) =
        Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()

    /**
     * Возвращает информацию о фокусе: (цель фокуса, глобальная позиция курсора)
     * Цель: "title", "content", или null
     * Позиция: -1 (нет фокуса), -2 (курсор без выделения), >= 0 (позиция начала выделения)
     */
    private fun getActiveFocusInfo(): Pair<String?, Int> {
        // Проверяем заголовок
        if (titleEditText.hasFocus()) {
            val start = titleEditText.selectionStart
            val end = titleEditText.selectionEnd
            val pos = if (start != end) start.coerceAtLeast(0) else -2
            return "title" to pos
        }

        // Проверяем блоки контента
        for (i in 0 until blockAdapter.itemCount) {
            val holder = binding.noteEditRecycler.findViewHolderForAdapterPosition(i)
            if (holder is TextBlockViewHolder) {
                val et = holder.getEditText()
                if (et?.hasFocus() == true) {
                    val start = et.selectionStart
                    val end = et.selectionEnd
                    val localPos = if (start != end) start.coerceAtLeast(0) else -2
                    // Вычисляем глобальную позицию
                    val globalOffset = blockAdapter.getBlockStartOffset(i)
                    val globalPos = if (localPos == -2) -2 else globalOffset + localPos
                    return "content" to globalPos
                }
            }
        }

        return null to -1
    }

    private fun noteIsNotEmpty() =
        titleEditText.text.toString().trim() != "" || blockAdapter.currentList.any {
            it is ContentBlock.Text && it.text.isNotBlank()
        }

    override fun onPause() {
        super.onPause()

        if (!notSaveOnPause) {
            // Синхронизируем текст из всех EditText в RecyclerView
            binding.noteEditRecycler.syncTextsFromRecyclerView(blockAdapter)
            // Сохраняем заголовок и контент атомарно через UpdateFullNoteUseCase
            val newTitle = titleEditText.text.toString()
            val content = blockAdapter.currentList.joinToString("\n\n") { block ->
                when (block) {
                    is ContentBlock.Text -> block.text
                    is ContentBlock.Image -> block.imagePath
                    is ContentBlock.Table -> block.rows.joinToString("\n") { it.joinToString("|") }
                }
            }
            println("DEBUG: NoteEditFragment: onPause saving title='$newTitle', content='$content'")
            viewModel.updateNoteInFull(newTitle, content)
            viewModel.saveNoteScrollPosition(noteScrollView.scrollY)
            viewModel.saveToRecent()
        } else println("Debug: NoteEditFragment: Paused and not saved")
    }


    override fun onDestroyView() {
        clearListeners()
        super.onDestroyView()
    }

    private fun clearListeners() {
        val observer = focusObserver
        val listener = windowFocusListener
        if (observer != null && listener != null && observer.isAlive) {
            observer.removeOnWindowFocusChangeListener(listener)
        }
        focusObserver = null
        windowFocusListener = null
    }
}