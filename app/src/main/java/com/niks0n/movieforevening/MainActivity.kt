package com.niks0n.movieforevening

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.niks0n.movieforevening.ui.theme.MovieForEveningTheme

class MainActivity : ComponentActivity() {
    private val model: EveningModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        setContent { MovieForEveningTheme { EveningApp(model) } }
    }
}
