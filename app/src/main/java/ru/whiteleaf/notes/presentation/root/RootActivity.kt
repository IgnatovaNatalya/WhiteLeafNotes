package ru.whiteleaf.notes.presentation.root


import android.graphics.Typeface
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.style.AbsoluteSizeSpan
import android.text.style.StyleSpan
import android.util.Log
import android.view.KeyEvent
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import androidx.appcompat.widget.SearchView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.NavigationUI
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import ru.whiteleaf.notes.R
import ru.whiteleaf.notes.databinding.ActivityRootBinding
import ru.whiteleaf.notes.domain.model.Note
import ru.whiteleaf.notes.domain.model.Notebook
import ru.whiteleaf.notes.presentation.note_list.NoteListFragmentDirections
import org.koin.androidx.viewmodel.ext.android.viewModel
import ru.whiteleaf.notes.common.utils.ContextMenuHelper.dpToPx
import ru.whiteleaf.notes.common.utils.DialogHelper.createCreateNotebookDialog
import ru.whiteleaf.notes.presentation.search.SearchableFragment

class RootActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRootBinding
    private lateinit var navController: NavController
    private lateinit var drawerLayout: DrawerLayout

    private lateinit var startHeader: TextView
    private lateinit var lockIndicatorButton: ImageButton
    private lateinit var optionsButton: ImageButton
    private lateinit var searchView: SearchView

    private lateinit var appBarConfiguration: AppBarConfiguration

    private val viewModel: RootViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initializeApp()
    }

    private fun initializeApp() {
        enableEdgeToEdge()
        binding = ActivityRootBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.drawer_layout)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, 0, systemBars.right, 0)
            insets
        }

        startHeader = binding.tvToolbarTitle
        lockIndicatorButton = binding.btnLockIndicator
        optionsButton = binding.btnOptionsMenu
        searchView = binding.searchView

        setupToolbar()
        setupSearchView()
        setupNavigation()
        setupBackCallback()
        setupNavigationListener()
        setupObservers()
    }

    private fun setupSearchView() {

        val searchEditText = searchView.findViewById<EditText>(androidx.appcompat.R.id.search_src_text)

        searchEditText?.setOnKeyListener { v, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_DEL && event.action == KeyEvent.ACTION_DOWN) {
                Log.e("IME_DEBUG", "searchView sendKeyEvent: keyCode=${event.keyCode}, action=${event.action}")
                val editText = v as EditText
                val text = editText.text
                val start = editText.selectionStart
                val end = editText.selectionEnd

                if (text != null) {
                    if (start != end) {
                        text.delete(start, end)
                    } else if (start > 0) {
                        text.delete(start - 1, start)
                    }
                    Log.e("IME_DEBUG", "searchView delete symbol(s)")
                    return@setOnKeyListener true // Событие обработано
                }
            }
            return@setOnKeyListener false
        }
        searchView.setOnSearchClickListener {
            viewModel.setSearchExpanded(true)
            getCurrentSearchableFragment()?.onSearchStarted()
            toggleSearchView(true)
        }

        searchView.setOnCloseListener {
            viewModel.clearSearch()
            toggleSearchView(false)
            getCurrentSearchableFragment()?.onSearchCleared()
            false
        }

        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextChange(newText: String?): Boolean {
                viewModel.setSearchQuery(newText)
                getCurrentSearchableFragment()?.onSearchQueryChanged(newText.orEmpty())
                return true
            }

            override fun onQueryTextSubmit(query: String?): Boolean {
                viewModel.setSearchQuery(query)
                searchView.clearFocus()
                getCurrentSearchableFragment()?.onSearchQuerySubmitted(query.orEmpty())
                return true
            }
        })
    }

    fun toggleSearchView(expand: Boolean, query: String? = null) {
        if (expand) {
            //println("DEBUG: RootActivity: toggleSearchView expanded")
            searchView.setBackgroundResource(R.drawable.bg_rounded_corners)
            val params = searchView.layoutParams as Toolbar.LayoutParams
            params.width = ViewGroup.LayoutParams.MATCH_PARENT
            params.rightMargin = 16.dpToPx(this)
            searchView.layoutParams = params

            if (query != null) searchView.setQuery(query, false)

            binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back)

            optionsButton.visibility = View.GONE
            startHeader.visibility = View.GONE

        } else {
            //println("DEBUG: RootActivity: toggleSearchView collapsed")

            searchView.background = null
            val params = searchView.layoutParams as Toolbar.LayoutParams
            params.width = ViewGroup.LayoutParams.WRAP_CONTENT
            params.rightMargin = 0
            searchView.layoutParams = params

            if (navController.currentDestination?.id == R.id.startFragment) {
                startHeader.visibility = View.VISIBLE
                binding.toolbar.setNavigationIcon(R.drawable.ic_menu)
            } else {
                if (navController.currentDestination?.id != R.id.notebooksFragment)
                    optionsButton.visibility = View.VISIBLE
                binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
            }
        }
    }

    private fun getCurrentSearchableFragment(): SearchableFragment? {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment

        val currentFragment = navHostFragment.childFragmentManager.primaryNavigationFragment

        return currentFragment as? SearchableFragment
    }

    private fun setupNavigationListener() {
        navController.addOnDestinationChangedListener { _, destination, _ ->

            when (destination.id) {
                R.id.startFragment -> {
                    startHeader.visibility = View.VISIBLE
                    lockIndicatorButton.visibility = View.GONE
                    optionsButton.visibility = View.GONE
                    searchView.visibility = View.VISIBLE
                    supportActionBar?.title = ""
                    supportActionBar?.subtitle = null
                }

                R.id.noteListFragment -> {
                    startHeader.visibility = View.GONE
                    //lockIndicatorButton.visibility = View.VISIBLE
                    optionsButton.visibility = View.VISIBLE
                    searchView.visibility = View.VISIBLE
                }

                R.id.notebooksFragment -> {
                    startHeader.visibility = View.GONE
                    lockIndicatorButton.visibility = View.GONE
                    optionsButton.visibility = View.GONE
                    searchView.visibility = View.GONE
                    supportActionBar?.subtitle = null
                }

                R.id.settingsFragment -> {
                    startHeader.visibility = View.GONE
                    lockIndicatorButton.visibility = View.GONE
                    optionsButton.visibility = View.GONE
                    searchView.visibility = View.GONE
                    supportActionBar?.subtitle = null
                }

                R.id.noteEditFragment -> {
                    startHeader.visibility = View.GONE
                    //lockIndicatorButton.visibility = View.VISIBLE
                    optionsButton.visibility = View.VISIBLE
                    searchView.visibility = View.VISIBLE
                    supportActionBar?.subtitle = null
                }
            }
            toggleSearchView(viewModel.isSearching())
        }
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
    }

    private fun setupNavigation() {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment

        navController = navHostFragment.navController

        val navView = binding.navView

        val menu = navView.menu

        customizeMenuItem(menu.findItem(R.id.menu_create_note))
        customizeMenuItem(menu.findItem(R.id.menu_create_notebook))

        NavigationUI.setupWithNavController(navView, navController)

        drawerLayout = binding.drawerLayout

        appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.startFragment
            ),
            drawerLayout
        )
        setupActionBarWithNavController(navController, appBarConfiguration)

        navView.setNavigationItemSelectedListener { menuItem ->

            when (menuItem.itemId) {
                R.id.menu_create_note -> {
                    viewModel.createNewNote()
                    drawerLayout.closeDrawers()
                    true
                }

                R.id.menu_create_notebook -> {
                    createCreateNotebookDialog(this) { name ->
                        viewModel.createNewNotebook(name)
                    }.show()
                    drawerLayout.closeDrawers()
                    true
                }

                R.id.notebooksFragment -> {
                    navController.navigate(R.id.notebooksFragment)
                    drawerLayout.closeDrawers()
                    true
                }

                R.id.settingsFragment -> {
                    navController.navigate(R.id.settingsFragment)
                    drawerLayout.closeDrawers()
                    true
                }

                else -> {
                    drawerLayout.closeDrawers()
                    true
                }
            }
        }
    }


    private fun setupObservers() {
        viewModel.error.observe(this) { error ->
            error?.let {
                Toast.makeText(this, error, Toast.LENGTH_LONG).show()
                viewModel.clearError()
            }
        }

        viewModel.navigateToCreatedNote.observe(this) { note ->
            note?.let {
                navigateToCreatedNote(note)
                viewModel.onNoteNavigated()
            }
        }
        viewModel.navigateToCreatedNotebook.observe(this) { notebook ->
            notebook?.let {
                navigateToNotebook(notebook)
                viewModel.onNotebookNavigated()
            }
        }

        viewModel.searchQuery.observe(this) { query ->
            val currentQuery = searchView.query.toString()
            if (currentQuery != query) {
                searchView.setQuery(query, false)
            }
        }

            // viewModel.isSearchExpanded.observe(this) {   }
    }

    private fun navigateToNotebook(notebook: Notebook) {
        val action = NoteListFragmentDirections.actionGlobalNoteListFragment(notebook.path)
        navController.navigate(action)
    }

    fun navigateToCreatedNote(note: Note) {
        val action = NoteListFragmentDirections.actionGlobalNoteEditFragment(
            noteId = note.id,
            notebookPath = null
        )
        val navOptions = NavOptions.Builder()
            .setPopUpTo(R.id.startFragment, false)
            .setEnterAnim(R.anim.slide_in_right)
            .setExitAnim(R.anim.slide_out_left)
            .setPopEnterAnim(R.anim.slide_in_left)
            .setPopExitAnim(R.anim.slide_out_right)
            .build()
        navController.navigate(action, navOptions)
    }

    fun customizeMenuItem(menuItem: MenuItem, textSizeSp: Int = 16) {
        val title = menuItem.title.toString()
        val spannable = SpannableString(title)

        spannable.setSpan(
            AbsoluteSizeSpan(textSizeSp, true), // true = размер в sp
            0,
            title.length,
            Spannable.SPAN_INCLUSIVE_INCLUSIVE
        )

        spannable.setSpan(
            StyleSpan(Typeface.BOLD),
            0,
            title.length,
            Spannable.SPAN_INCLUSIVE_INCLUSIVE
        )
        menuItem.title = spannable
    }


    private fun setupBackCallback() {
        onBackPressedDispatcher.addCallback(this) {
            val navHostFragment = supportFragmentManager
                .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
            val current = navHostFragment.childFragmentManager.primaryNavigationFragment

            println("DEBUG: RootActivity: BackCallback ")

            if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                println("DEBUG: RootActivity: BackCallback: close drawer")
                binding.drawerLayout.closeDrawer(GravityCompat.START)

            } else if (viewModel.isSearchExpanded.value == true) {

                if (current is SearchableFragment) current.onBackPressed()
                //в текущем фрагменте проверили нужно ли сбросить поиск и вернули true-больше ничего не делаем

                if (!viewModel.isSearching() || navController.currentDestination?.id == R.id.startFragment) {
                    cancelSearch()
                }

            } else {
                println("DEBUG: RootActivity: BackCallback: call onBackPressed")
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
                isEnabled = true
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        println("DEBUG: RootActivity: Back: onSupportNavigateUp: isSearchExpanded=${viewModel.isSearchExpanded.value}")
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val current = navHostFragment.childFragmentManager.primaryNavigationFragment

        if (viewModel.isSearchExpanded.value == true) {

            if (current is SearchableFragment && current.onBackPressed()) {
                return true //в текущем фрагменте проверили нужно ли сбросить поиск и вернули true-больше ничего не делаем
            }

            if (!viewModel.isSearching()) {
                cancelSearch()
                return true
            }

            if (navController.currentDestination?.id == R.id.startFragment) {
                cancelSearch()
                return true
            }
        }
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }

    fun hideSearch() {
        println("DEBUG: RootActivity: search hidden")
        searchView.visibility = View.GONE
    }

    fun showSearch() {
        println("DEBUG: RootActivity: search shown")
        searchView.visibility = View.VISIBLE
    }

    fun cancelSearch() {
        println("DEBUG: RootActivity: search cancelSearch()")
        viewModel.clearSearch()
        toggleSearchView(false)
        searchView.isIconified = true
        getCurrentSearchableFragment()?.onSearchCleared()
    }
}