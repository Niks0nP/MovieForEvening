package com.niks0n.movieforevening

data class Movie(
    val id: String,
    val title: String,
    val year: Int,
    val minutes: Int,
    val genres: List<String>,
    val description: String,
    val poster: String? = null,
    val rating: Double? = null,
    val art: String? = null,
) {
    fun isValid(): Boolean = runCatching {
        id.length in 1..96 && title.isNotBlank() && title.length <= 256 &&
            year in 1880..2100 && minutes in 1..1500 && genres.size <= 10 &&
            genres.all { it.length <= 64 } && description.length <= 4096 &&
            (poster == null || (poster.length < 2048 && poster.startsWith("https://"))) &&
            (rating == null || rating in 0.0..10.0)
    }.getOrDefault(false)
}

data class Selection(val genres: Set<String> = emptySet(), val maxMinutes: Int = 240) {
    fun toggleGenre(genre: String?) = copy(genres = when {
        genre == null -> emptySet()
        genre in genres -> genres - genre
        else -> genres + genre
    })

    fun allows(movie: Movie) = movie.minutes <= maxMinutes &&
        (genres.isEmpty() || movie.genres.any { filmGenre -> genres.any { it.equals(filmGenre, ignoreCase = true) } })
}

data class CatalogPage(val movies: List<Movie>, val next: String? = null)

fun interface MovieCatalog {
    suspend fun load(selection: Selection, cursor: String?): CatalogPage
}

class CatalogError(message: String) : Exception(message)

object SampleCatalog : MovieCatalog {
    val movies = listOf(
        Movie("sample:space", "Интерстеллар", 2014, 169, listOf("Фантастика", "Драма"),
            "Бывший пилот отправляется сквозь червоточину искать новый дом для человечества. На Земле его ждёт дочь, а за пределами Солнечной системы время идёт совсем иначе.", art = "space"),
        Movie("sample:hotel", "Отель «Гранд Будапешт»", 2014, 100, listOf("Комедия", "Приключения"),
            "Консьерж горного отеля и его юный помощник оказываются в центре спора о наследстве. Впереди — похищенная картина, погоня и целая коробка пирожных.", art = "hotel"),
        Movie("sample:jazz", "Ла-Ла Ленд", 2016, 128, listOf("Мелодрама", "Мюзикл"),
            "Начинающая актриса и джазовый пианист встречаются в Лос-Анджелесе. Пока каждый идёт к своей мечте, им предстоит решить, какое место в ней занимает другой.", art = "jazz"),
        Movie("sample:arrival", "Прибытие", 2016, 116, listOf("Фантастика", "Драма"),
            "На разных континентах зависают двенадцать загадочных кораблей. Лингвист Луиза Бэнкс пытается понять язык пришельцев и выяснить, зачем они прилетели.", art = "arrival"),
        Movie("sample:train", "Убийство в Восточном экспрессе", 2017, 114, listOf("Детектив", "Драма"),
            "Снег останавливает роскошный поезд в горах. Среди пассажиров оказывается убийца, а на его след выходит Эркюль Пуаро.", art = "train"),
        Movie("sample:sea", "Как украсть миллион", 1966, 123, listOf("Комедия", "Мелодрама"),
            "Дочь коллекционера нанимает обаятельного незнакомца, чтобы выкрасть из музея статуэтку и спасти репутацию отца.", art = "heist"),
        Movie("sample:mars", "Марсианин", 2015, 144, listOf("Фантастика", "Приключения"),
            "Экипаж покидает Марс, считая ботаника Марка Уотни погибшим. Оставшись один на красной планете, он ищет способ вырастить еду и связаться с Землёй.", art = "mars"),
        Movie("sample:sunrise", "Перед рассветом", 1995, 101, listOf("Мелодрама", "Драма"),
            "Двое незнакомцев выходят из поезда в Вене и проводят ночь, гуляя по городу. Утром одному из них предстоит улететь.", art = "sunrise"),
        Movie("sample:truman", "Шоу Трумана", 1998, 103, listOf("Комедия", "Драма", "Фантастика"),
            "Труман живёт в безупречном приморском городке. Однажды с ясного неба перед ним падает прожектор, и привычный мир начинает трещать по швам.", art = "truman"),
        Movie("sample:moon", "Королевство полной луны", 2012, 94, listOf("Комедия", "Приключения", "Мелодрама"),
            "Двое подростков сбегают в поход на острове у побережья Новой Англии. На поиски отправляются скауты, родители и местный полицейский.", art = "moon"),
        Movie("sample:dream", "Начало", 2010, 148, listOf("Фантастика", "Триллер"),
            "Команда специалистов по чужим снам получает необычный заказ. Им нужно заронить мысль в сознание наследника огромной корпорации.", art = "dream"),
        Movie("sample:island", "Остров проклятых", 2010, 138, listOf("Детектив", "Триллер"),
            "Два судебных пристава разыскивают пропавшую пациентку больницы на острове. Шторм отрезает их от материка, а улики ставят под сомнение всё расследование.", art = "island"),
        Movie("sample:rope", "Верёвка", 1948, 80, listOf("Триллер", "Детектив"),
            "Двое друзей приглашают на ужин близких человека, которого они только что убили. Один из гостей замечает в их поведении странные детали.", art = "rope"),
        Movie("sample:gravity", "Гравитация", 2013, 91, listOf("Фантастика", "Триллер"),
            "Обломки спутника разрушают шаттл во время выхода в открытый космос. Двум астронавтам нужно найти дорогу домой.", art = "gravity"),
        Movie("sample:paris", "Полночь в Париже", 2011, 94, listOf("Комедия", "Мелодрама", "Фэнтези"),
            "Во время ночной прогулки по Парижу писатель оказывается в двадцатых годах прошлого века и знакомится со своими кумирами.", art = "paris"),
    )
    override suspend fun load(selection: Selection, cursor: String?) = CatalogPage(movies.filter(selection::allows))
}
