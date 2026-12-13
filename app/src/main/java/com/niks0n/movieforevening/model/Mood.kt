package com.niks0n.movieforevening.model

internal enum class Mood { LAUGH, PUZZLE, ROMANCE, THRILLS, RELAX, CRY, SURPRISE }

internal data class MoodChoice(val mood: Mood, val selection: Selection)
