package com.example.voiceenglish.data

/**
 * Ordered voice exercises: each unit is a short listen-and-repeat set.
 * Unlock order follows list order ([VoiceExerciseCatalog.exercises]).
 * Titles and descriptions are in Kazakh; [PhraseLine.text] is English for practice,
 * [PhraseLine.kazakhTranslation] is the Kazakh gloss. [PhraseLine.difficulty] is set in [exercises] mapping.
 */
data class VoiceExerciseDef(
    val id: String,
    val title: String,
    val shortDescription: String,
    val lines: List<PhraseLine>,
)

object VoiceExerciseCatalog {

    private const val EXERCISE_COUNT = 20

    /**
     * Tier 1..3, non-decreasing with index; ramps toward 3 on the last steps.
     */
    fun tierForExerciseIndex(index: Int): Int {
        val i = index.coerceIn(0, EXERCISE_COUNT - 1)
        return minOf(3, 1 + i / 5)
    }

    private fun L(en: String, kk: String) = PhraseLine(
        text = en,
        difficulty = 1,
        kazakhTranslation = kk,
    )

    val exercises: List<VoiceExerciseDef> = listOf(
        VoiceExerciseDef(
            id = "exercise_01",
            title = "Қадам 1 — Сәлемдесу",
            shortDescription = "Өте қысқа сәлемдесу сөздері; дауысты анық айтыңыз, ырғақты баяу ұстаңыз.",
            lines = listOf(
                L("Hello.", "Сәлем."),
                L("Hi there.", "Сәлем, қалайсың?"),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_02",
            title = "Қадам 2 — Сәлеметтесу",
            shortDescription = "Таң және кеш сәлемі; сөздер аз, бірақ мағынасы түсінікті.",
            lines = listOf(
                L("Good morning.", "Қайырлы таң."),
                L("Good evening.", "Қайырлы кеш."),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_03",
            title = "Қадам 3 — Қал-жағдай",
            shortDescription = "Күнделікті кездесетін «қалайсың?» сұрақтары.",
            lines = listOf(
                L("How are you?", "Қалайсың?"),
                L("How is it going?", "Қалай жүріп жатыр?"),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_04",
            title = "Қадам 4 — Рақмет және өтініш",
            shortDescription = "Кез келген ортада қолдануға болатын қысқа әдепті сөздер.",
            lines = listOf(
                L("Thank you.", "Рақмет."),
                L("Please.", "Өтінемін."),
                L("You are welcome.", "Өршеме."),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_05",
            title = "Қадам 5 — Танысу",
            shortDescription = "Достық ортадағы қысқа өзін таныстыру.",
            lines = listOf(
                L("Nice to meet you.", "Сізбен танысқаныма қуаныштымын."),
                L("My name is Alex.", "Менің атым Алекс."),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_06",
            title = "Қадам 6 — Қарапайым сұраулар",
            shortDescription = "Көмек сұрау; дауысты тыныш, түсінікті ұстаңыз.",
            lines = listOf(
                L("Can you help me?", "Маған көмектесе аласың ба?"),
                L("I need a little help.", "Маған аздап көмек керек."),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_07",
            title = "Қадам 7 — Күнделікті сөйлемдер",
            shortDescription = "Сәл ұзақырақ, бірақ жиі қолданылатын сөздер.",
            lines = listOf(
                L("I am learning English.", "Мен ағылшын тілін үйреніп жатырмын."),
                L("Could you speak more slowly?", "Сәл баяуырақ сөйлесесіз бе?"),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_08",
            title = "Қадам 8 — Кафеде",
            shortDescription = "Деңгей өседі: тапсырыс беру және қысқа әңгіме.",
            lines = listOf(
                L("I would like a cup of coffee.", "Маған бір кесе кофе керек."),
                L("Could I have the menu, please?", "Мәзірді бересіз бе, өтінемін?"),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_09",
            title = "Қадам 9 — Бағыт сұрау",
            shortDescription = "Қайда екенін сұрау; сөздерді бір-біріне жақын айтуға назар аударыңыз.",
            lines = listOf(
                L("Where is the nearest station?", "Ең жақын станция қай жерде?"),
                L("How do I get to the airport?", "Әуежайға қалай жетемін?"),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_10",
            title = "Қадам 10 — Уақыт және жоспар",
            shortDescription = "Уақыт туралы сөз тіркестері және қарапайым жоспар.",
            lines = listOf(
                L("What time is the meeting?", "Жиналыс сағат нешеде?"),
                L("I will be there in ten minutes.", "Мен он минутта сол жерде боламын."),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_11",
            title = "Қадам 11 — Жұмыс ортасы",
            shortDescription = "Кеңсе стиліндегі сөйлемдер; табиғи екпінді сақтаңыз.",
            lines = listOf(
                L("Could you please repeat that?", "Оны қайталап айта аласыңыз ба, өтінемін?"),
                L("Let me check my calendar.", "Күнтәрбеме қарап көрейін."),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_12",
            title = "Қадам 12 — Пікір",
            shortDescription = "Ойыңызды асықпай, түсінікті айтыңыз.",
            lines = listOf(
                L("I think this is a good idea.", "Менің ойымша, бұл жақсы идея."),
                L("I am not sure about that yet.", "Мен әлі сенімді емеспін."),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_13",
            title = "Қадам 13 — Мәселе және шешім",
            shortDescription = "Мәселені хабарлау және шешім сұрау.",
            lines = listOf(
                L("There is a problem with my order.", "Тапсырысымда мәселе бар."),
                L("Can we find another option?", "Басқа нұсқа таба аламыз ба?"),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_14",
            title = "Қадам 14 — Ұзын күнделікті сөйлемдер",
            shortDescription = "Сөз саны артады; дем алу ырғағын сақтаңыз.",
            lines = listOf(
                L("The weather is beautiful this morning.", "Бүгін таңертең ауа райы тамаша."),
                L("I would like to book a table for two.", "Екі адамға стол брондағым келеді."),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_15",
            title = "Қадам 15 — Қиын деңгей басталады",
            shortDescription = "Үшінші деңгей: лексика тығыздау, сөйлем құрылымы күрделенеді.",
            lines = listOf(
                L("I appreciate your patience while we sort this out.", "Мұны шешуге дейін сіздің шыдамдылығыңызды бағалаймын."),
                L("Could you send me a summary by the end of the day?", "Күн соңына дейін қысқаша қорытынды жібересіз бе?"),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_16",
            title = "Қадам 16 — Таңдауды түсіндіру",
            shortDescription = "Ойларды байланыстырыңыз; сөз арасында анық пауза қалдырыңыз.",
            lines = listOf(
                L("We chose this route because it saves time and money.", "Біз осы жолды таңдадық, өйткені уақыт пен ақша үнемдейді."),
                L("If anything changes, I will let you know right away.", "Бірдеңе өзгерсе, дереу хабарлаймын."),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_17",
            title = "Қадам 17 — Презентация",
            shortDescription = "Ресми тон; негізгі заттастықтарға екпін салыңыз.",
            lines = listOf(
                L("Today I will walk you through the main results.", "Бүгін негізгі нәтижелермен таныстырамын."),
                L("The goal is to improve accuracy without slowing the team down.", "Мақсат — дәлдікті арттыру, бірақ команда жылдамдығын төмендетпеу."),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_18",
            title = "Қадам 18 — Келіссөз тоны",
            shortDescription = "Кәсіби ортада әдепті, бірақ қатаң сөйлемдер.",
            lines = listOf(
                L("I understand your concern, and I would like to propose a compromise.", "Мен сіздің алаңдаушылығыңызды түсінемін және компромис ұсынғым келеді."),
                L("Let us revisit the timeline once we have the final numbers.", "Соңғы сандар дайын болғанда мерзімді қайта қарайық."),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_19",
            title = "Қадам 19 — Тығыз ақпарат",
            shortDescription = "Ұзын сөйлемдер; соңғы дыбыстарды анық айтыңыз.",
            lines = listOf(
                L("Although the schedule is tight, we can still deliver quality if we prioritize the critical tasks first.", "Кесте тығыз болса да, маңызды тапсырмаларды бірінші орынға қойсақ, сапаны сақтай аламыз."),
                L("The report highlights trends that matter for next quarter, so please read the executive summary carefully.", "Есеп келесі тоқсанға маңызды үрдістерді көрсетеді, сондықтан атқарушы қорытындыны мұқият оқыңыз."),
            ),
        ),
        VoiceExerciseDef(
            id = "exercise_20",
            title = "Қадам 20 — Ең қиын сынақ",
            shortDescription = "Ең ұзын жолдар: анықтық, ырғақ және жүктемеде сенімділік.",
            lines = listOf(
                L("Before we wrap up, I want to thank everyone for the thoughtful feedback and confirm the next steps we agreed on in the meeting.", "Жиналысты аяқтармас бұрын, барлығына ойлы пікір үшін рақмет айтқым келеді және келісілген келесі қадамдарды растаймын."),
                L("If you have any follow-up questions, feel free to reach out after the session, and I will make sure we address them in the shared document.", "Қосымша сұрақтарыңыз болса, сессиядан кейін хабарласыңыз, ортақ құжатта қарайтынымызға кепілдік беремін."),
            ),
        ),
    ).mapIndexed { index, def ->
        val tier = tierForExerciseIndex(index)
        def.copy(
            lines = def.lines.map { line -> line.copy(difficulty = tier) },
        )
    }

    fun find(id: String): VoiceExerciseDef? = exercises.find { it.id == id }

    /** Index in [exercises], or -1 if unknown. */
    fun exerciseIndex(id: String): Int = exercises.indexOfFirst { it.id == id }

    /** Next exercise id in ladder order, or null if [currentId] is last or unknown. */
    fun nextExerciseId(currentId: String): String? {
        val idx = exerciseIndex(currentId)
        if (idx < 0 || idx >= exercises.lastIndex) return null
        return exercises[idx + 1].id
    }

    fun allLinesFlattened(): List<PhraseLine> = exercises.flatMap { it.lines }
}
