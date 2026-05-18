package com.example.voiceenglish.data

/**
 * Flashcard entries: English headword with Kazakh gloss for bilingual learners.
 */
data class VocabCard(
    val id: String,
    val english: String,
    val kazakh: String,
    val exampleEn: String,
    /** 1 = easier, 2 = medium, 3 = harder */
    val difficulty: Int = 2,
)

object VocabularyDeck {
    val cards: List<VocabCard> = listOf(
        VocabCard("1", "Hello", "Сәлем", "Hello, nice to see you.", difficulty = 1),
        VocabCard("2", "Thank you", "Рақмет", "Thank you for your help.", difficulty = 1),
        VocabCard("3", "Please", "Өтінемін", "Could you help me, please?", difficulty = 2),
        VocabCard("4", "Water", "Су", "I need a glass of water.", difficulty = 1),
        VocabCard("5", "Friend", "Дос", "She is my best friend.", difficulty = 2),
        VocabCard("6", "Family", "Отбасы", "I love my family.", difficulty = 2),
        VocabCard("7", "Morning", "Таң", "Good morning!", difficulty = 1),
        VocabCard("8", "Evening", "Кеш", "Good evening, everyone.", difficulty = 2),
        VocabCard("9", "School", "Мектеп", "The school is near the park.", difficulty = 2),
        VocabCard("10", "Book", "Кітап", "I am reading a good book.", difficulty = 2),
        VocabCard("11", "Food", "Тамақ", "The food tastes great.", difficulty = 2),
        VocabCard("12", "City", "Қала", "This city is very big.", difficulty = 3),
        VocabCard("13", "Travel", "Саяхат", "I love to travel by train.", difficulty = 3),
        VocabCard("14", "Music", "Музыка", "She plays music every day.", difficulty = 2),
        VocabCard("15", "Health", "Денсаулық", "Health is very important.", difficulty = 3),
        VocabCard("16", "Dream", "Арман", "Follow your dream.", difficulty = 2),
        VocabCard("17", "Study", "Оқу", "I study English in the evening.", difficulty = 3),
        VocabCard("18", "Work", "Жұмыс", "I start work at nine.", difficulty = 2),
        VocabCard("19", "Happy", "Бақытты", "I am happy to meet you.", difficulty = 1),
        VocabCard("20", "Beautiful", "Әдемі", "The garden looks beautiful.", difficulty = 2),
        VocabCard("21", "Important", "Маңызды", "This lesson is important.", difficulty = 3),
        VocabCard("22", "Question", "Сұрақ", "May I ask a question?", difficulty = 2),
        VocabCard("23", "Answer", "Жауап", "What is the correct answer?", difficulty = 2),
        VocabCard("24", "Time", "Уақыт", "What time is it now?", difficulty = 2),
    )
}
