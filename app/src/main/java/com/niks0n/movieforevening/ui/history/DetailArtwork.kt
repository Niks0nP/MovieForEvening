package com.niks0n.movieforevening.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.local.SavedDetails
import com.niks0n.movieforevening.model.Credit
import com.niks0n.movieforevening.model.RelatedTitle
import com.niks0n.movieforevening.model.TitleDetails
import com.niks0n.movieforevening.ui.artwork.LocalSavedPosters
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.RoundIcon
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.lilacTint
import com.niks0n.movieforevening.ui.theme.subheading

@Composable
private fun DetailImage(
    store: SavedDetails,
    id: String,
    url: String,
    modifier: Modifier,
) {
    val source by produceState<Any?>(null, id, url) {
        value = store.image(id, url)
    }
    val context = LocalContext.current
    if (source != null) {
        val request = remember(context, source) {
            ImageRequest.Builder(context)
                .data(source)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .diskCachePolicy(CachePolicy.READ_ONLY)
                .build()
        }
        AsyncImage(
            model = request,
            modifier = modifier,
            contentDescription = null,
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
internal fun DetailHeader(
    id: String,
    url: String?,
    poster: String?,
    store: SavedDetails,
    back: (() -> Unit)?,
    close: () -> Unit,
) {
    Box(Modifier.fillMaxWidth()) {
        val savedPoster = poster?.let { LocalSavedPosters.current?.get(it) }
        if (url != null || savedPoster != null) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(appColors.lilacTint),
            ) {
                if (savedPoster != null) {
                    AsyncImage(
                        model = savedPoster,
                        modifier = Modifier.matchParentSize(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                    )
                }
                if (url != null) DetailImage(store, id, url, Modifier.matchParentSize())
                Spacer(
                    Modifier.matchParentSize().background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1f to appColors.surface,
                        ),
                    ),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (back != null) RoundIcon(AppIcons.Back, stringResource(R.string.back), click = back)
            Spacer(Modifier.weight(1f))
            RoundIcon(AppIcons.Cross, stringResource(R.string.close_details), click = close)
        }
    }
}

@Composable
internal fun CreditSections(data: TitleDetails, store: SavedDetails) {
    val info = data.info
    if (info.directors.isNotEmpty()) {
        Credits(
            title = pluralStringResource(R.plurals.details_directed, info.directors.size),
            people = info.directors,
            store = store,
            id = data.movie.id,
        )
    }
    if (info.creators.isNotEmpty()) {
        Credits(stringResource(R.string.details_created), info.creators, store, data.movie.id)
    }
    if (info.cast.isNotEmpty()) {
        Credits(stringResource(R.string.details_cast), info.cast, store, data.movie.id)
    }
}

@Composable
private fun Portrait(person: Credit, name: String, store: SavedDetails, id: String) {
    Box(
        modifier = Modifier.size(78.dp).clip(CircleShape).background(appColors.lilacTint),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name.split(" ").take(2).joinToString("") { it.take(1) }.uppercase(),
            color = appColors.secondary,
            style = subheading,
            modifier = Modifier.clearAndSetSemantics { },
        )
        person.photo?.let { DetailImage(store, id, it, Modifier.matchParentSize()) }
    }
}

@Composable
private fun Credits(title: String, people: List<Credit>, store: SavedDetails, id: String) {
    val english = LocalMovieText.current.locale.language == "en"
    fun Credit.displayName() = if (english) originalName ?: name else name
    val single = people.singleOrNull()
    if (single != null && single.character == null) {
        Row(
            modifier = Modifier.padding(horizontal = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Portrait(single, single.displayName(), store, id)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = caption, color = appColors.onSurfaceVariant)
                Text(single.displayName(), style = subheading)
            }
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, modifier = Modifier.padding(horizontal = 22.dp), style = subheading)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(people) { person ->
                val name = person.displayName()
                Column(
                    modifier = Modifier.width(102.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Portrait(person, name, store, id)
                    Text(
                        text = name,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    person.character?.takeUnless { it.equals(name, ignoreCase = true) }?.let {
                        Text(
                            text = it,
                            style = caption,
                            color = appColors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RelatedPoster(movie: RelatedTitle, store: SavedDetails, ownerId: String, modifier: Modifier) {
    Box(
        modifier.aspectRatio(2f / 3f).clip(RoundedCornerShape(14.dp))
            .background(appColors.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            movie.year.toString(),
            style = subheading,
            color = appColors.onSurfaceVariant,
            modifier = Modifier.clearAndSetSemantics { },
        )
        movie.poster?.let { DetailImage(store, ownerId, it, Modifier.matchParentSize()) }
    }
}

@Composable
internal fun RelatedTitles(data: TitleDetails, store: SavedDetails, open: (RelatedTitle) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.details_collection),
            modifier = Modifier.padding(horizontal = 22.dp),
            style = subheading,
        )
        val single = data.info.related.singleOrNull()
        if (single != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp)
                    .clip(RoundedCornerShape(16.dp)).background(appColors.surfaceContainerHigh)
                    .clickable { open(single) }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                RelatedPoster(single, store, data.movie.id, Modifier.width(72.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(single.title, style = MaterialTheme.typography.titleSmall)
                    Text(single.year.toString(), style = caption, color = appColors.onSurfaceVariant)
                }
                Icon(AppIcons.ChevronRight, contentDescription = null, tint = appColors.onSurfaceVariant)
            }
            return@Column
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(data.info.related, key = RelatedTitle::id) { movie ->
                Column(
                    modifier = Modifier.width(116.dp).clip(RoundedCornerShape(14.dp)).clickable { open(movie) },
                ) {
                    RelatedPoster(movie, store, data.movie.id, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Text(movie.title, style = MaterialTheme.typography.titleSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Text(movie.year.toString(), style = caption, color = appColors.onSurfaceVariant)
                }
            }
        }
    }
}
