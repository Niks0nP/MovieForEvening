package com.niks0n.movieforevening

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.niks0n.movieforevening.data.MovieRepository
import com.niks0n.movieforevening.data.catalog.CloudflareCatalog
import com.niks0n.movieforevening.data.catalog.MoodPresets
import com.niks0n.movieforevening.data.catalog.SampleCatalog
import com.niks0n.movieforevening.data.local.LocalStore
import com.niks0n.movieforevening.data.room.RoomRepository
import com.niks0n.movieforevening.data.room.WifiRoom
import com.niks0n.movieforevening.model.ThemeMode
import com.niks0n.movieforevening.ui.EveningApp
import com.niks0n.movieforevening.ui.EveningViewModel
import com.niks0n.movieforevening.ui.text.ProvideMovieText
import com.niks0n.movieforevening.ui.theme.MovieForEveningTheme

class MainActivity : ComponentActivity() {
    private val model: EveningViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application as GlyanemApplication
                EveningViewModel(
                    catalog = MovieRepository(
                        store = LocalStore(application),
                        posters = app.savedPosters,
                        savedDetails = app.savedDetails,
                        samples = SampleCatalog(application::getString),
                    ) { mood ->
                        CloudflareCatalog(
                            text = application::getString,
                            language = application.resources.configuration.locales[0].language,
                            mood = mood,
                        )
                    },
                    rooms = RoomRepository(WifiRoom(application)),
                    moodPresets = MoodPresets(application::getString),
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val dark = when (model.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            MovieForEveningTheme(darkTheme = dark) {
                val background = MaterialTheme.colorScheme.background

                LaunchedEffect(dark) {
                    window.setBackgroundDrawable(background.toArgb().toDrawable())
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
                }

                ProvideMovieText { EveningApp(model) }
            }
        }
    }
}
