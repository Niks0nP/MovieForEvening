package com.niks0n.movieforevening.model

import androidx.annotation.Keep

@Keep
internal data class TitleDetails(
    val movie: Movie,
    val countries: List<String>,
    val info: TitleInfo,
)

@Keep
internal data class TitleInfo(
    val originalTitle: String? = null,
    val originalLanguage: String? = null,
    val releaseDate: String? = null,
    val backdrop: String? = null,
    val imdbVotes: Long? = null,
    val budgetUsd: Long? = null,
    val directors: List<Credit> = emptyList(),
    val creators: List<Credit> = emptyList(),
    val cast: List<Credit> = emptyList(),
    val collectionName: String? = null,
    val related: List<RelatedTitle> = emptyList(),
)

@Keep
internal data class Credit(
    val name: String,
    val originalName: String? = null,
    val character: String? = null,
    val photo: String? = null,
)

@Keep
internal data class RelatedTitle(
    val id: String,
    val title: String,
    val year: Int,
    val poster: String?,
)
