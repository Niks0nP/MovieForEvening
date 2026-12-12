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

internal enum class Page { HOME, CATALOG, HISTORY, FILTERS, JOIN, LOADING, WAITING, DECK, FINISHING, RESULT, MATCH, ERROR }

internal fun resultPage(solo: Boolean, pick: Movie?) =
    if (!solo && pick != null) Page.MATCH else Page.RESULT

internal class EveningModel(application: Application) : AndroidViewModel(application) {
    private val store = LocalStore(application)
    private val wifi = WifiRoom(application)
    private var running: Job? = null
    private var room: Session? = null
    var page by mutableStateOf(Page.HOME)
        private set
    var configured by mutableStateOf(store.configured)
        private set
    var history by mutableStateOf(store.history())
        private set
    var selection by mutableStateOf(Selection())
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
    var result by mutableStateOf<Movie?>(null)
        private set
    var error by mutableStateOf("")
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

    fun joinForm() {
        solo = false
        page = Page.JOIN
    }

    fun backTarget() = when (page) {
        Page.CATALOG -> beforeSettings
        Page.ERROR, Page.LOADING, Page.WAITING -> returnPage
        else -> Page.HOME
    }

    fun back() {
        val next = backTarget()
        stop()
        page = next
    }

    fun fail(message: String) {
        returnPage = page
        error = message
        page = Page.ERROR
    }

    fun start() {
        if (page != Page.JOIN && page != Page.FILTERS) return
        stop()
        val join = page == Page.JOIN
        returnPage = page
        page = Page.LOADING
        position = 0
        result = null
        invite = null
        val session = Session()
        room = session
        val filters = selection
        val isSolo = solo
        val pin = code
        val ip = address.trim()
        running = viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (join) {
                        val (wire, welcome) = wifi.connect(session, pin, ip)
                        val deck = checkNotNull(welcome.movies)
                        showDeck(deck, welcome.demo)
                        val pick = session.play(wire, false, deck)
                        withContext(Dispatchers.Main) { finish(pick) }
                    } else {
                        val catalog = store.catalog()
                        val deck = try {
                            catalog.load(filters).shuffled().take(40)
                        } catch (e: CatalogError) {
                            throw e
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            throw CatalogError("ПоискКино недоступен. Проверьте интернет или включите демо в настройках.")
                        }
                        if (deck.isEmpty()) throw CatalogError("Нет фильмов с такими параметрами. Измените жанр или длительность.")
                        val sample = catalog === SampleCatalog
                        if (isSolo) {
                            showDeck(deck, sample)
                        } else {
                            val wire = wifi.host(session) {
                                withContext(Dispatchers.Main) {
                                    invite = it
                                    page = Page.WAITING
                                }
                            }
                            wire.write(Packet("deck", movies = deck, demo = sample))
                            showDeck(deck, sample)
                            val pick = session.play(wire, true, deck)
                            withContext(Dispatchers.Main) { finish(pick) }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (room === session) {
                    error = when (e) {
                        is CatalogError, is RoomError -> e.message.orEmpty()
                        is SecurityException -> "Разрешите доступ к локальной сети в настройках Android."
                        else -> "Не удалось связаться со вторым телефоном. Проверьте Wi-Fi и попробуйте ещё раз."
                    }
                    page = Page.ERROR
                }
            } finally {
                session.close()
            }
        }
    }

    private suspend fun showDeck(deck: List<Movie>, sample: Boolean) {
        withContext(Dispatchers.Main) {
            demo = sample
            movies = deck.chunked(5).flatMap { it.shuffled() }
            page = Page.DECK
        }
    }

    fun swipe(id: String, yes: Boolean) {
        val movie = movies.getOrNull(position) ?: return
        if (page != Page.DECK || movie.id != id) return
        position++
        if (yes) {
            if (solo) return finish(movie)
            room?.like(movie.id)
        }
        if (position == movies.size) {
            if (solo) finish(null)
            else {
                page = Page.FINISHING
                room?.done()
            }
        }
    }

    fun more() { if (solo && position < movies.size) page = Page.DECK }

    private fun finish(pick: Movie?) {
        result = pick
        if (pick != null) {
            history = (listOf(pick) + history).distinctBy(Movie::id).take(50)
            store.saveHistory(history)
        }
        page = resultPage(solo, pick)
    }

    private fun stop() {
        running?.cancel()
        room?.close()
        room = null
    }

    override fun onCleared() = stop()
}
