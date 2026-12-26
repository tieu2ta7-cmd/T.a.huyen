package com.example.model

enum class HskLevel(
    val code: String,
    val title: String,
    val label: String,
    val rangePlain: String,
    val numRange: String,
    val lessonRegex: Regex,
    val reviewKey: String,
    val customKey: String,
    val editsKey: String
) {
    HSK1(
        code = "HSK1",
        title = "HSK1_DanhMay",
        label = "HSK1 (Bài 1–15)",
        rangePlain = "Bài 1 đến Bài 15",
        numRange = "1–15",
        lessonRegex = Regex("^(1[0-5]|[1-9])$"),
        reviewKey = "luyengo_hsk1_review_v1",
        customKey = "luyengo_hsk1_custom_v1",
        editsKey = "luyengo_hsk1_edits_v1"
    ),
    HSK2(
        code = "HSK2",
        title = "HSK2_DanhMay",
        label = "HSK2 (Bài 16–30)",
        rangePlain = "Bài 16 đến Bài 30",
        numRange = "16–30",
        lessonRegex = Regex("^(30|2[0-9]|1[6-9])$"),
        reviewKey = "luyengo_hsk2_review_v1",
        customKey = "luyengo_hsk2_custom_v1",
        editsKey = "luyengo_hsk2_edits_v1"
    );

    companion object {
        fun fromCode(code: String?): HskLevel =
            if (code == HSK2.code) HSK2 else HSK1
    }
}

enum class QuizMode(val key: String, val label: String) {
    WORDS("words", "Từ vựng"),
    SENTENCES("sentences", "Dịch câu")
}

enum class VocabSubMode {
    TYPING,
    MCQ
}

enum class McqDirection(val label: String) {
    ZH_VI("Trung - Việt"),
    VI_ZH("Việt - Trung")
}

enum class AppTab {
    QUIZ,
    REVIEW
}

enum class EditLang {
    VI,
    ZH
}

data class VocabItem(
    val vi: String,
    val zh: String,
    val py: String
)

data class ReviewItem(
    val vi: String,
    val zh: String,
    val py: String,
    val mode: QuizMode
)

data class LessonData(
    val words: List<VocabItem>,
    val sentences: List<VocabItem>
) {
    fun itemsFor(mode: QuizMode): List<VocabItem> =
        if (mode == QuizMode.WORDS) words else sentences
}

enum class BadgeTone {
    ONLINE,
    OFFLINE,
    LOADING
}

data class TranslateBadge(
    val tone: BadgeTone,
    val text: String
)

data class FeedbackSpan(
    val text: String,
    val bold: Boolean = false
)

sealed interface ChatMessage {
    val id: Long

    data class BotText(
        override val id: Long,
        val meta: String? = null,
        val spans: List<FeedbackSpan>,
        val tone: BotTone = BotTone.NEUTRAL
    ) : ChatMessage

    data class UserText(
        override val id: Long,
        val text: String
    ) : ChatMessage

    data class TypingQuestion(
        override val id: Long,
        val meta: String,
        val promptVi: String,
        val inputText: String = "",
        val submitted: Boolean = false
    ) : ChatMessage

    data class McqOption(
        val letter: String,
        val label: String,
        val item: VocabItem,
        val isCorrect: Boolean
    )

    data class McqQuestion(
        override val id: Long,
        val meta: String,
        val promptText: String,
        val options: List<McqOption>,
        val pickedIndex: Int? = null,
        val disabled: Boolean = false
    ) : ChatMessage
}

enum class BotTone {
    NEUTRAL,
    CORRECT,
    WRONG
}

data class AddModalState(
    val isOpen: Boolean = false,
    val type: QuizMode = QuizMode.WORDS,
    val viInput: String = "",
    val zhInput: String = "",
    val pyInput: String = "",
    val viStatus: TranslateBadge = TranslateBadge(BadgeTone.ONLINE, "Tự dịch online"),
    val zhStatus: TranslateBadge = TranslateBadge(BadgeTone.ONLINE, "Tự dịch online"),
    val pyStatus: TranslateBadge = TranslateBadge(BadgeTone.OFFLINE, "Offline"),
    val feedbackText: String = "",
    val feedbackError: Boolean = false
)

data class EditModalState(
    val isOpen: Boolean = false,
    val type: QuizMode = QuizMode.WORDS,
    val lang: EditLang = EditLang.VI,
    val items: List<VocabItem> = emptyList(),
    val selectedIndex: Int = -1,
    val viInput: String = "",
    val zhInput: String = "",
    val pyInput: String = "",
    val viStatus: TranslateBadge = TranslateBadge(BadgeTone.ONLINE, "Online"),
    val zhStatus: TranslateBadge = TranslateBadge(BadgeTone.ONLINE, "Online"),
    val pyStatus: TranslateBadge = TranslateBadge(BadgeTone.OFFLINE, "Offline"),
    val isTranslatingVi: Boolean = false,
    val isTranslatingZh: Boolean = false,
    val feedbackText: String = "",
    val feedbackError: Boolean = false
)

data class HskUiState(
    val currentLevel: HskLevel = HskLevel.HSK1,
    val activeTab: AppTab = AppTab.QUIZ,
    val requiresQuizTabClick: Boolean = false,
    val lessonNames: List<String> = emptyList(),
    val currentLesson: String? = null,
    val currentMode: QuizMode? = null,
    val currentVocabSubMode: VocabSubMode? = null,
    val currentMcqDir: McqDirection? = null,
    val isRoundLocked: Boolean = false,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val hsk1ReviewTotal: Int = 0,
    val hsk2ReviewTotal: Int = 0,
    val currentLevelReviewTotal: Int = 0,
    val lessonReviewCounts: Map<String, Int> = emptyMap(),
    val lessonWordsReviewCounts: Map<String, Int> = emptyMap(),
    val lessonSentencesReviewCounts: Map<String, Int> = emptyMap(),
    val chatMessages: List<ChatMessage> = emptyList(),
    val currentReviewLesson: String? = null,
    val currentReviewMode: QuizMode = QuizMode.WORDS,
    val reviewItemsForCurrent: List<ReviewItem> = emptyList(),
    val revealedReviewKeys: Set<String> = emptySet(),
    val addModal: AddModalState = AddModalState(),
    val editModal: EditModalState = EditModalState()
)
