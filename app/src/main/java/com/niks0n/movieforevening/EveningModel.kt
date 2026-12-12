package com.niks0n.movieforevening

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class Page { HOME, CATALOG, HISTORY, FILTERS, EXTRA_FILTERS, JOIN, LOADING, WAITING, DECK, FINISHING, RESULT, MATCH, RECAP, ERROR }

internal enum class NextBatch { AVAILABLE, PEER_READY, WAITING, LOADING, EXHAUSTED, ENDED }

internal fun resultPage(solo: Boolean, pick: Movie?) =
    when {
        pick == null -> Page.RECAP
        solo -> Page.RESULT
        else -> Page.MATCH
    }

internal class EveningModel(application: Application) : AndroidViewModel(application) {
    private val store = LocalStore(application)
    private val wifi = WifiRoom(application)
    private var running: Job? = null
    private var room: Session? = null
    private var soloPool: MoviePool? = null
    private var completed by mutableStateOf(false)
    private var closing = false
    private var returnHome = false
    var page by mutableStateOf(Page.HOME)
        private set
    var configured by mutableStateOf(store.configured)
        private set
    var history by mutableStateOf(store.history())
        private set
    var selection by mutableStateOf(Selection())
    var filterDraft by mutableStateOf(MovieFilters())
    var code by mutableStateOf("")
    var address by mutableStateOf("")
    var invite by mutableStateOf<Invitation?>(null)
        private set
    var solo by mutableStateOf(false)
        private set
    var demo by mutableStateOf(true)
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
    var loadError by mutableStateOf<Message?>(null)
        private set
    var reviewed by mutableIntStateOf(0)
        private set
    var error by mutableStateOf(Message(R.string.error_connect))
        private set
    private var returnPage = Page.HOME
    private var beforeSettings = Page.HOME

    fun settings() {
        beforeSettings = page
        page = Page.CATALOG
    }

    fun configure(token: String): Boolean = runCatching {
        store.configure(token.trim())
        configured = store.configured
        page = beforeSettings
        true
    }.getOrDefault(false)

    fun collection() { page = Page.HISTORY }

    fun forget(movie: Movie) {
        history = history.filterNot { it.id == movie.id }
        store.saveHistory(history)
    }

    fun setup(alone: Boolean) {
        solo = alone
        page = Page.FILTERS
    }

    fun editFilters() {
        filterDraft = selection.filters
        page = Page.EXTRA_FILTERS
    }

    fun applyFilters() {
        if (page != Page.EXTRA_FILTERS || filterDraft.yearError(java.time.Year.now().value) != null) return
        selection = selection.copy(filters = filterDraft)
        page = Page.FILTERS
    }

    fun joinForm() {
        solo = false
        page = Page.JOIN
    }

    fun backTarget() = when (page) {
        Page.CATALOG -> beforeSettings
        Page.EXTRA_FILTERS -> Page.FILTERS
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

    fun fail(message: Message) {
        returnPage = page
        error = message
        page = Page.ERROR
    }

    val inRoom get() = !solo && nextBatch != NextBatch.ENDED &&
        page in listOf(Page.DECK, Page.FINISHING, Page.MATCH, Page.RECAP)

    fun start() {
        if (page != Page.JOIN && page != Page.FILTERS) return
        stop()
        val join = page == Page.JOIN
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
        val filters = selection
        val pin = code
        val ip = address.trim()
        running = viewModelScope.launch {
            try {
                val pool: MoviePool?
                val wire: Wire?
                val batch: MovieBatch
                if (join) {
                    pool = null
                    val (connection, welcome) = withContext(Dispatchers.IO) { wifi.connect(session, pin, ip) }
                    wire = connection
                    demo = welcome.demo
                    batch = welcome.batch()
                } else {
                    pool = withContext(Dispatchers.IO) { MoviePool(store.catalog(), filters) }
                    batch = pool.nextBatch()
                        ?: throw CatalogError(CatalogIssue.EMPTY)
                    demo = pool.demo
                    if (solo) {
                        soloPool = pool
                        wire = null
                    } else {
                        wire = withContext(Dispatchers.IO) {
                            val connection = wifi.host(session) {
                                withContext(Dispatchers.Main) {
                                    invite = it
                                    page = Page.WAITING
                                }
                            }
                            connection.write(Packet.deck(batch, pool.demo))
                            connection
                        }
                    }
                }
                showDeck(batch)
                if (wire != null) {
                    withContext(Dispatchers.IO) {
                        session.play(wire, batch, pool) { event ->
                            withContext(Dispatchers.Main) { update(event) }
                        }
                    }
                    ended()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (room === session) {
                    if (closing) ended()
                    else {
                        error = when (e) {
                            is CatalogError -> e.issue.message(e.status)
                            is RoomError -> Message(e.text)
                            is SecurityException -> Message(R.string.error_allow_network)
                            else -> Message(R.string.error_connect)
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
        history = (listOf(movie) + history).distinctBy(Movie::id).take(50)
        store.saveHistory(history)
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
