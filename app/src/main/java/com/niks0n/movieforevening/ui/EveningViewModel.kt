package com.niks0n.movieforevening.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.MovieRepository
import com.niks0n.movieforevening.data.catalog.CatalogError
import com.niks0n.movieforevening.data.catalog.CatalogIssue
import com.niks0n.movieforevening.data.catalog.MoodPresets
import com.niks0n.movieforevening.data.catalog.MoviePool
import com.niks0n.movieforevening.data.room.Invitation
import com.niks0n.movieforevening.data.room.RoomError
import com.niks0n.movieforevening.data.room.RoomRepository
import com.niks0n.movieforevening.data.room.RoomUpdate
import com.niks0n.movieforevening.data.room.Session
import com.niks0n.movieforevening.model.Mood
import com.niks0n.movieforevening.model.MoodChoice
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.MovieBatch
import com.niks0n.movieforevening.model.ContentType
import com.niks0n.movieforevening.model.MovieFilters
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.model.ThemeMode
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.navigation.resultPage
import com.niks0n.movieforevening.ui.recap.NextBatch
import com.niks0n.movieforevening.ui.text.UserMessage
import com.niks0n.movieforevening.ui.text.message
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class EveningViewModel(
    private val catalog: MovieRepository,
    private val rooms: RoomRepository,
    private val moodPresets: MoodPresets,
) : ViewModel() {
    private var running: Job? = null
    private var room: Session? = null
    private var soloPool: MoviePool? = null
    private var completed by mutableStateOf(false)
    private var closing = false
    private var returnHome = false
    var page by mutableStateOf(Page.HOME)
        private set
    var themeMode by mutableStateOf(catalog.themeMode)
        private set
    var online by mutableStateOf(catalog.online)
        private set
    var history by mutableStateOf(emptyList<Movie>())
        private set
    val posterFiles = catalog.posterFiles
    val savedDetails = catalog.savedDetails
    private val historyLoad = viewModelScope.launch {
        history = withContext(Dispatchers.IO) { catalog.history() }
    }
    var selection by mutableStateOf(Selection(filters = MovieFilters.defaults(online)))
        private set
    var moodChoice by mutableStateOf<MoodChoice?>(null)
        private set
    var filterDraft by mutableStateOf(MovieFilters())
        private set
    var code by mutableStateOf("")
        private set
    var address by mutableStateOf("")
        private set
    var invite by mutableStateOf<Invitation?>(null)
        private set
    var solo by mutableStateOf(false)
        private set
    var demo by mutableStateOf(false)
        private set
    var movies by mutableStateOf(emptyList<Movie>())
        private set
    var position by mutableIntStateOf(0)
        private set
    var picks by mutableStateOf(emptyList<Movie>())
        private set
    private var displayed by mutableIntStateOf(-1)
    val result get() = picks.getOrNull(displayed)
    val lastCard get() = completed && displayed == picks.lastIndex
    var nextBatch by mutableStateOf(NextBatch.AVAILABLE)
        private set
    var loadError by mutableStateOf<UserMessage?>(null)
        private set
    var reviewed by mutableIntStateOf(0)
        private set
    var error by mutableStateOf(UserMessage(R.string.error_connect))
        private set
    private var returnPage = Page.HOME
    private var beforeSettings = Page.HOME

    fun settings() {
        beforeSettings = page
        page = Page.CATALOG
    }

    fun selectTheme(mode: ThemeMode) {
        catalog.themeMode = mode
        themeMode = mode
    }

    fun selectCatalog(useOnline: Boolean) {
        if (online != useOnline) {
            catalog.online = useOnline
            online = useOnline
            selection = if (online) selection.forOnlineCatalog()
                else selection.copy(filters = selection.filters.copy(
                    minKp = MovieFilters.defaults(false).minKp, completedOnly = false, miniSeriesOnly = false,
                ))
        }
        page = beforeSettings
    }

    fun collection() {
        if (history.isNotEmpty()) catalog.retryPosters(history)
        page = Page.HISTORY
    }

    fun forget(movieIds: Set<String>) {
        history = catalog.forget(movieIds, history)
    }

    fun setup(alone: Boolean) {
        solo = alone
        moodChoice = null
        page = Page.FILTERS
    }

    fun showMoods() {
        page = Page.MOODS
    }

    fun chooseMood(mood: Mood) {
        if (moodChoice?.mood != mood) moodChoice = moodPresets.choose(mood)
    }

    fun updateSelection(value: Selection) {
        selection = value
    }

    fun updateFilters(value: MovieFilters) {
        filterDraft = value
    }

    fun updateCode(value: String) {
        code = value.filter { it in '0'..'9' }.take(6)
    }

    fun updateAddress(value: String) {
        address = value.filter { it.isDigit() || it == '.' }.take(15)
    }

    fun editFilters() {
        filterDraft = selection.filters
        page = Page.EXTRA_FILTERS
    }

    fun applyFilters() {
        if (page != Page.EXTRA_FILTERS || filterDraft.yearError(java.time.Year.now().value) != null) return
        val resetTime = filterDraft.contentType == ContentType.MOVIE &&
            selection.filters.contentType != filterDraft.contentType && selection.maxMinutes < 65
        selection = selection.copy(filters = filterDraft, maxMinutes = if (resetTime) 240 else selection.maxMinutes)
        page = Page.FILTERS
    }

    fun joinForm() {
        solo = false
        page = Page.JOIN
    }

    fun backTarget() = when (page) {
        Page.CATALOG -> beforeSettings
        Page.EXTRA_FILTERS, Page.MOODS -> Page.FILTERS
        Page.ERROR, Page.LOADING, Page.WAITING -> returnPage
        else -> Page.HOME
    }

    fun back() {
        if (inRoom) {
            endSelection(toHome = true)
            return
        }
        val next = backTarget()
        stop()
        page = next
    }

    fun fail(message: UserMessage) {
        returnPage = page
        error = message
        page = Page.ERROR
    }

    val inRoom get() = !solo && nextBatch != NextBatch.ENDED &&
        page in listOf(Page.DECK, Page.FINISHING, Page.MATCH, Page.RECAP)

    fun start() {
        val mood = if (page == Page.MOODS) moodChoice?.mood else null
        val filters = when (page) {
            Page.FILTERS -> selection
            Page.MOODS -> moodChoice?.selection ?: return
            Page.JOIN -> null
            else -> return
        }
        stop()
        returnPage = page
        page = Page.LOADING
        reviewed = 0
        displayed = -1
        picks = emptyList()
        closing = false
        returnHome = false
        invite = null
        val session = Session()
        room = session
        val pin = code
        val ip = address.trim()
        running = viewModelScope.launch {
            try {
                // A first vote must never overwrite saved picks that are still being decoded.
                historyLoad.join()
                if (filters == null) {
                    rooms.join(session, pin, ip, ::update)
                } else {
                    // The first online pool also initializes Retrofit and the TLS client.
                    val pool = withContext(Dispatchers.IO) { catalog.newPool(filters, mood) }
                    val batch = pool.nextBatch() ?: throw CatalogError(CatalogIssue.EMPTY)
                    if (solo) {
                        soloPool = pool
                        demo = pool.demo
                        showDeck(batch)
                        return@launch
                    }
                    rooms.host(session, pool, batch, ::update)
                }
                ended()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (room === session) {
                    if (closing) ended()
                    else {
                        error = when (e) {
                            is CatalogError -> e.issue.message(e.status)
                            is RoomError -> e.issue.message()
                            is SecurityException -> UserMessage(R.string.error_allow_network)
                            else -> UserMessage(R.string.error_connect)
                        }
                        page = Page.ERROR
                    }
                }
            } finally {
                session.close()
                if (room === session) room = null
            }
        }
    }

    private fun showDeck(batch: MovieBatch) {
        movies = batch.movies.chunked(5).flatMap { it.shuffled() }
        position = 0
        completed = false
        loadError = null
        nextBatch = if (batch.hasMore) NextBatch.AVAILABLE else NextBatch.EXHAUSTED
        page = Page.DECK
    }

    fun swipe(id: String, yes: Boolean) {
        val movie = movies.getOrNull(position) ?: return
        if (page != Page.DECK || closing || movie.id != id) return
        position++
        reviewed++
        if (yes) {
            if (solo) savePick(movie) else room?.like(movie.id)
        }
        // Even a positive vote on the last card must be followed by "done".
        if (position == movies.size) {
            if (solo) update(RoomUpdate.Complete) else {
                page = Page.FINISHING
                room?.done()
            }
        }
    }

    private fun savePick(movie: Movie) {
        if (picks.any { it.id == movie.id }) return
        picks = picks + movie
        history = catalog.savePick(movie, history)
        // Keep the visible film on screen if more matches arrive while viewing it.
        if (page != Page.MATCH) {
            displayed = picks.lastIndex
            page = resultPage(solo, movie)
        }
    }

    fun continueSelection() {
        if (closing || (page != Page.RESULT && page != Page.MATCH)) return
        when {
            displayed < picks.lastIndex -> displayed++
            position < movies.size -> page = Page.DECK
            completed -> page = Page.RECAP
            else -> page = Page.FINISHING
        }
    }

    fun loadMore() {
        if (closing || page != Page.RECAP ||
            nextBatch !in listOf(NextBatch.AVAILABLE, NextBatch.PEER_READY)) return
        loadError = null
        if (!solo) {
            nextBatch = NextBatch.WAITING
            room?.more()
            return
        }
        val pool = soloPool ?: return
        nextBatch = NextBatch.LOADING
        running = viewModelScope.launch {
            try {
                update(RoomUpdate.Loaded(pool.nextBatch()))
            } catch (e: CatalogError) {
                update(RoomUpdate.Failed(e.issue, e.status))
            }
        }
    }

    private fun update(event: RoomUpdate) {
        when (event) {
            is RoomUpdate.Waiting -> {
                invite = event.invitation
                page = Page.WAITING
            }
            is RoomUpdate.Started -> {
                demo = event.demo
                showDeck(event.batch)
            }
            is RoomUpdate.Match -> savePick(event.movie)
            RoomUpdate.Complete -> {
                completed = true
                if (page != Page.MATCH && page != Page.RESULT) page = resultPage(solo, null)
            }
            RoomUpdate.PeerReady -> if (nextBatch == NextBatch.AVAILABLE) nextBatch = NextBatch.PEER_READY
            RoomUpdate.Loading -> nextBatch = NextBatch.LOADING
            is RoomUpdate.Loaded -> if (event.batch == null) nextBatch = NextBatch.EXHAUSTED
                else if (!closing) showDeck(event.batch)
            is RoomUpdate.Failed -> {
                loadError = event.issue.message(event.status)
                nextBatch = NextBatch.AVAILABLE
            }
        }
    }

    fun endSelection(toHome: Boolean = page == Page.RECAP) {
        if (closing) return
        returnHome = toHome
        if (inRoom) {
            closing = true
            room?.finish()
        } else {
            stop()
            ended()
        }
    }

    private fun ended() {
        closing = false
        nextBatch = NextBatch.ENDED
        loadError = null
        page = if (returnHome) Page.HOME else Page.RECAP
    }

    private fun stop() {
        running?.cancel()
        room?.close()
        room = null
        soloPool = null
    }

    override fun onCleared() = stop()
}
