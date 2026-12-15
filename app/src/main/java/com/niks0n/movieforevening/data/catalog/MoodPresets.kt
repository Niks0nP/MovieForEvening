package com.niks0n.movieforevening.data.catalog

import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Mood
import com.niks0n.movieforevening.model.MoodChoice
import com.niks0n.movieforevening.model.MovieFilters
import com.niks0n.movieforevening.model.Selection

/** Local demo previews and decks. The online catalog applies its own mood rules. */
internal class MoodPresets(text: (Int) -> String) {
    private val presets: Map<Mood, Selection>

    init {
        val comedy = text(R.string.api_genre_comedy)
        val drama = text(R.string.api_genre_drama)
        val mystery = text(R.string.api_genre_mystery)
        val thriller = text(R.string.api_genre_thriller)
        val horror = text(R.string.api_genre_horror)
        val crime = text(R.string.api_genre_crime)
        val war = text(R.string.api_genre_war)
        val action = text(R.string.api_genre_action)
        val family = text(R.string.api_genre_family)
        val intense = setOf(horror, thriller, war, crime)

        presets = mapOf(
            Mood.LAUGH to Selection(
                genres = setOf(comedy),
                maxMinutes = 135,
                excludedGenres = intense + drama,
            ),
            Mood.PUZZLE to Selection(
                genres = setOf(mystery, text(R.string.api_genre_scifi)),
                maxMinutes = 180,
                excludedGenres = setOf(comedy, family),
            ),
            Mood.ROMANCE to Selection(
                genres = setOf(text(R.string.api_genre_romance)),
                maxMinutes = 150,
                excludedGenres = intense + action,
            ),
            Mood.THRILLS to Selection(
                genres = setOf(horror, thriller),
                maxMinutes = 150,
                excludedGenres = setOf(comedy, family),
            ),
            Mood.RELAX to Selection(
                genres = setOf(comedy, family, text(R.string.api_genre_adventure), text(R.string.api_genre_fantasy)),
                maxMinutes = 120,
                excludedGenres = intense + setOf(action, drama, mystery),
            ),
            Mood.CRY to Selection(
                genres = setOf(drama),
                maxMinutes = 180,
                excludedGenres = setOf(comedy, action, thriller, horror, crime, mystery, text(R.string.api_genre_sports)),
            ),
        )
    }

    // Resolve the surprise once, before the preview and the first catalog request.
    fun choose(mood: Mood): MoodChoice {
        val selection = if (mood == Mood.SURPRISE) presets.values.random() else presets.getValue(mood)
        return MoodChoice(mood, selection.copy(filters = MovieFilters.defaults(online = false)))
    }
}
