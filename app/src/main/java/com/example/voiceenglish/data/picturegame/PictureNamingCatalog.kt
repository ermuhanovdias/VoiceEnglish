package com.example.voiceenglish.data.picturegame

/**
 * Visual naming mini-game: learner names the object in English (voice).
 * [item] maps to a large icon in UI; [acceptedEnglish] are normalized lowercase glosses.
 */
enum class PictureItem {
    Home,
    Phone,
    Coffee,
    Car,
    Book,
    Tree,
    Cat,
    Sun,
    Music,
    Apple,
    Umbrella,
    Clock,
    Bicycle,
    Camera,
}

data class PictureRound(
    val item: PictureItem,
    val acceptedEnglish: List<String>,
    val kazakhClue: String,
)

object PictureNamingCatalog {

    val rounds: List<PictureRound> = listOf(
        PictureRound(PictureItem.Home, listOf("home", "house"), "Үй немесе үйдің суреті"),
        PictureRound(PictureItem.Phone, listOf("phone", "telephone", "mobile"), "Телефон"),
        PictureRound(PictureItem.Coffee, listOf("coffee", "cup of coffee"), "Кофе"),
        PictureRound(PictureItem.Car, listOf("car", "auto", "automobile"), "Көлік, машина"),
        PictureRound(PictureItem.Book, listOf("book"), "Кітап"),
        PictureRound(PictureItem.Tree, listOf("tree"), "Ағаш"),
        PictureRound(PictureItem.Cat, listOf("cat"), "Мысық"),
        PictureRound(PictureItem.Sun, listOf("sun", "sunny"), "Күн"),
        PictureRound(PictureItem.Music, listOf("music", "note"), "Музыка"),
        PictureRound(PictureItem.Apple, listOf("apple"), "Алма"),
        PictureRound(PictureItem.Umbrella, listOf("umbrella"), "Қолшатыр"),
        PictureRound(PictureItem.Clock, listOf("clock", "watch", "time"), "Сағат"),
        PictureRound(PictureItem.Bicycle, listOf("bicycle", "bike", "cycle"), "Велосипед"),
        PictureRound(PictureItem.Camera, listOf("camera", "photo"), "Камера"),
    )
}
