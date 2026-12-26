package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HskRepository
import com.example.data.OnlineTranslator
import com.example.model.AddModalState
import com.example.model.AppTab
import com.example.model.BadgeTone
import com.example.model.BotTone
import com.example.model.ChatMessage
import com.example.model.EditLang
import com.example.model.EditModalState
import com.example.model.FeedbackSpan
import com.example.model.HskLevel
import com.example.model.HskUiState
import com.example.model.McqDirection
import com.example.model.QuizMode
import com.example.model.ReviewItem
import com.example.model.TranslateBadge
import com.example.model.VocabItem
import com.example.model.VocabSubMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HskRepository(application)
    private val translator = OnlineTranslator()

    private val _uiState = MutableStateFlow(HskUiState())
    val uiState: StateFlow<HskUiState> = _uiState.asStateFlow()

    private var messageIdSeq = 1L
    private var currentItem: VocabItem? = null
    private var currentMcqQuestionId: Long? = null
    private val deckQueues = mutableMapOf<String, MutableList<VocabItem>>()
    private val roundWrong = mutableMapOf<String, MutableList<ReviewItem>>()

    private var addViTrJob: Job? = null
    private var addZhTrJob: Job? = null
    private var addViTrSeq = 0
    private var addZhTrSeq = 0

    init {
        val initialLevel = repository.getActiveLevel()
        switchLevel(initialLevel, isInit = true)
    }

    private fun nextId(): Long = messageIdSeq++

    private fun deckKey(lesson: String, mode: QuizMode): String = "${lesson}__${mode.key}"

    private fun normalizeZh(str: String): String = str.replace(Regex("\\s+"), "")

    private fun resetDeck(lesson: String? = null, mode: QuizMode? = null) {
        if (lesson != null && mode != null) {
            val k = deckKey(lesson, mode)
            deckQueues.remove(k)
            roundWrong.remove(k)
        } else {
            deckQueues.clear()
            roundWrong.clear()
        }
    }

    private fun isCurrentRoundInProgress(state: HskUiState = _uiState.value): Boolean {
        val lesson = state.currentLesson ?: return false
        val mode = state.currentMode ?: return false
        val q = deckQueues[deckKey(lesson, mode)]
        return q != null && (q.isNotEmpty() || currentItem != null)
    }

    private fun isModeLocked(level: HskLevel, lesson: String?, mode: QuizMode): Boolean {
        if (lesson == null) return false
        return if (mode == QuizMode.SENTENCES) {
            repository.getUnmasteredCount(level, lesson, QuizMode.SENTENCES) > 0 ||
                repository.getUnmasteredCount(level, lesson, QuizMode.WORDS) > 0
        } else {
            repository.getUnmasteredCount(level, lesson, mode) > 0
        }
    }

    private fun computeReviewMaps(level: HskLevel): Triple<Map<String, Int>, Map<String, Int>, Map<String, Int>> {
        val names = repository.getLessonNames(level)
        val totalMap = mutableMapOf<String, Int>()
        val wordsMap = mutableMapOf<String, Int>()
        val sentsMap = mutableMapOf<String, Int>()
        names.forEach { name ->
            val w = repository.getUnmasteredCount(level, name, QuizMode.WORDS)
            val s = repository.getUnmasteredCount(level, name, QuizMode.SENTENCES)
            wordsMap[name] = w
            sentsMap[name] = s
            totalMap[name] = w + s
        }
        return Triple(totalMap, wordsMap, sentsMap)
    }

    private fun refreshReviewCounts(state: HskUiState): HskUiState {
        val level = state.currentLevel
        val (totalMap, wordsMap, sentsMap) = computeReviewMaps(level)
        val h1 = repository.getTotalReviewCount(HskLevel.HSK1)
        val h2 = repository.getTotalReviewCount(HskLevel.HSK2)
        val reviewLesson = state.currentReviewLesson
        val reviewList = if (reviewLesson != null) {
            repository.getReviewItems(level, reviewLesson).filter { it.mode == state.currentReviewMode }
        } else {
            emptyList()
        }
        return state.copy(
            hsk1ReviewTotal = h1,
            hsk2ReviewTotal = h2,
            currentLevelReviewTotal = if (level == HskLevel.HSK1) h1 else h2,
            lessonReviewCounts = totalMap,
            lessonWordsReviewCounts = wordsMap,
            lessonSentencesReviewCounts = sentsMap,
            reviewItemsForCurrent = reviewList,
            isRoundLocked = isCurrentRoundInProgress(state)
        )
    }

    private fun buildWelcomeMessages(level: HskLevel): List<ChatMessage> = listOf(
        ChatMessage.BotText(
            id = nextId(),
            meta = "Hướng dẫn — ${level.code}",
            spans = listOf(
                FeedbackSpan("1. Chọn một bài từ "),
                FeedbackSpan(level.rangePlain, bold = true),
                FeedbackSpan(" (hoặc gõ số "),
                FeedbackSpan(level.numRange, bold = true),
                FeedbackSpan(" rồi gửi).\n"),
                FeedbackSpan("2. Chọn chế độ "),
                FeedbackSpan("Từ vựng", bold = true),
                FeedbackSpan(" (chọn tiếp "),
                FeedbackSpan("Đánh máy", bold = true),
                FeedbackSpan(" hoặc "),
                FeedbackSpan("Trắc nghiệm", bold = true),
                FeedbackSpan(" theo hướng "),
                FeedbackSpan("Trung - Việt / Việt - Trung", bold = true),
                FeedbackSpan(") hoặc "),
                FeedbackSpan("Dịch câu", bold = true),
                FeedbackSpan(".\n"),
                FeedbackSpan("3. Với "),
                FeedbackSpan("Đánh máy / Dịch câu", bold = true),
                FeedbackSpan(": gõ "),
                FeedbackSpan("tiếng Hán", bold = true),
                FeedbackSpan(" tương ứng. Với "),
                FeedbackSpan("Trắc nghiệm", bold = true),
                FeedbackSpan(": bấm chọn 1 trong 4 đáp án A, B, C, D. Nếu làm sai, mục đó sẽ tự động chuyển vào mục "),
                FeedbackSpan("Ôn tập", bold = true),
                FeedbackSpan("!\n"),
                FeedbackSpan("4. Nếu phần đó đang có từ/câu chưa thuộc trong mục "),
                FeedbackSpan("Ôn tập", bold = true),
                FeedbackSpan(", bạn cần vào "),
                FeedbackSpan("Ôn tập", bold = true),
                FeedbackSpan(" đánh dấu "),
                FeedbackSpan("Đã thuộc", bold = true),
                FeedbackSpan(" hết thì mới kiểm tra lại được phần đó.\n"),
                FeedbackSpan("5. Bấm "),
                FeedbackSpan("Bổ sung", bold = true),
                FeedbackSpan(" để thêm từ/câu mới, hoặc bấm "),
                FeedbackSpan("Chỉnh sửa", bold = true),
                FeedbackSpan(" để sửa lại nghĩa tiếng Việt, chữ Hán và Pinyin của các mục có sẵn.")
            )
        )
    )

    fun switchLevel(level: HskLevel, isInit: Boolean = false) {
        if (!isInit && level == _uiState.value.currentLevel) return
        repository.saveActiveLevel(level)
        currentItem = null
        currentMcqQuestionId = null
        resetDeck()
        val names = repository.getLessonNames(level)
        _uiState.update { prev ->
            refreshReviewCounts(
                prev.copy(
                    currentLevel = level,
                    lessonNames = names,
                    currentLesson = null,
                    currentReviewLesson = names.firstOrNull(),
                    currentMode = null,
                    currentVocabSubMode = null,
                    currentMcqDir = null,
                    requiresQuizTabClick = false,
                    chatMessages = buildWelcomeMessages(level),
                    revealedReviewKeys = emptySet(),
                    addModal = AddModalState(),
                    editModal = EditModalState()
                )
            )
        }
    }

    fun switchTab(tab: AppTab) {
        _uiState.update { prev ->
            val waitingCleared = if (tab == AppTab.QUIZ && prev.requiresQuizTabClick) false else prev.requiresQuizTabClick
            if (tab == AppTab.REVIEW) {
                val reviewLesson = prev.currentReviewLesson ?: prev.currentLesson ?: prev.lessonNames.firstOrNull()
                val reviewMode = prev.currentMode ?: QuizMode.WORDS
                refreshReviewCounts(
                    prev.copy(
                        activeTab = AppTab.REVIEW,
                        requiresQuizTabClick = waitingCleared,
                        currentReviewLesson = reviewLesson,
                        currentReviewMode = reviewMode
                    )
                )
            } else {
                val msgs = if (prev.currentLesson == null) buildWelcomeMessages(prev.currentLevel) else prev.chatMessages
                refreshReviewCounts(
                    prev.copy(
                        activeTab = AppTab.QUIZ,
                        requiresQuizTabClick = waitingCleared,
                        chatMessages = msgs
                    )
                )
            }
        }
    }

    fun resetAll() {
        currentItem = null
        currentMcqQuestionId = null
        resetDeck()
        _uiState.update { prev ->
            refreshReviewCounts(
                prev.copy(
                    activeTab = AppTab.QUIZ,
                    requiresQuizTabClick = true,
                    currentLesson = null,
                    currentMode = null,
                    currentVocabSubMode = null,
                    currentMcqDir = null,
                    correctCount = 0,
                    wrongCount = 0,
                    isRoundLocked = false,
                    chatMessages = listOf(
                        ChatMessage.BotText(
                            id = nextId(),
                            meta = "Đã bắt đầu lại",
                            spans = listOf(
                                FeedbackSpan("Hãy bấm chọn "),
                                FeedbackSpan("Kiểm tra", bold = true),
                                FeedbackSpan(" ở thanh menu phía trên trước khi chọn bài học.")
                            )
                        )
                    )
                )
            )
        }
    }

    private fun buildLessonHasReviewMsg(level: HskLevel, lesson: String): ChatMessage.BotText {
        val list = repository.getReviewItems(level, lesson).filter { it.mode == QuizMode.WORDS }
        val wordsStr = list.joinToString(", ") { it.zh }
        return ChatMessage.BotText(
            id = nextId(),
            spans = listOf(
                FeedbackSpan("Không thể chọn "),
                FeedbackSpan(lesson, bold = true),
                FeedbackSpan(" vì bài này đang có "),
                FeedbackSpan(list.size.toString(), bold = true),
                FeedbackSpan(" từ vựng cần ôn tập ($wordsStr). Hãy sang tab "),
                FeedbackSpan("Ôn tập", bold = true),
                FeedbackSpan(" và bấm "),
                FeedbackSpan("Đã thuộc", bold = true),
                FeedbackSpan(" hết từ vựng trước khi kiểm tra!")
            ),
            tone = BotTone.WRONG
        )
    }

    fun selectLesson(name: String) {
        val state = _uiState.value
        if (state.requiresQuizTabClick || isCurrentRoundInProgress(state)) return
        if (repository.getUnmasteredCount(state.currentLevel, name, QuizMode.WORDS) > 0) {
            appendMessages(buildLessonHasReviewMsg(state.currentLevel, name))
            return
        }
        val data = repository.getLessonData(state.currentLevel, name) ?: return
        val wCount = data.words.size
        val sCount = data.sentences.size
        val wordsLocked = isModeLocked(state.currentLevel, name, QuizMode.WORDS)
        val sentLocked = isModeLocked(state.currentLevel, name, QuizMode.SENTENCES)

        currentItem = null
        currentMcqQuestionId = null

        val feedback = when {
            wordsLocked && sentLocked -> ChatMessage.BotText(
                id = nextId(),
                spans = listOf(
                    FeedbackSpan("Bạn chưa thuộc hết cả phần "),
                    FeedbackSpan("Từ vựng", bold = true),
                    FeedbackSpan(" và "),
                    FeedbackSpan("Dịch câu", bold = true),
                    FeedbackSpan(" của "),
                    FeedbackSpan(name, bold = true),
                    FeedbackSpan(". Hãy vào mục "),
                    FeedbackSpan("Ôn tập", bold = true),
                    FeedbackSpan(" để học lại trước khi kiểm tra!")
                ),
                tone = BotTone.WRONG
            )

            sentLocked -> ChatMessage.BotText(
                id = nextId(),
                spans = listOf(
                    FeedbackSpan("Đã chọn "),
                    FeedbackSpan(name, bold = true),
                    FeedbackSpan(" ($wCount từ vựng • $sCount câu). Bài này còn "),
                    FeedbackSpan(
                        repository.getUnmasteredCount(state.currentLevel, name, QuizMode.SENTENCES).toString(),
                        bold = true
                    ),
                    FeedbackSpan(" câu dịch cần ôn tập, nhưng bạn vẫn có thể chọn "),
                    FeedbackSpan("Từ vựng", bold = true),
                    FeedbackSpan(" để làm tiếp!")
                )
            )

            else -> ChatMessage.BotText(
                id = nextId(),
                spans = listOf(
                    FeedbackSpan("Đã chọn "),
                    FeedbackSpan(name, bold = true),
                    FeedbackSpan(" ($wCount từ vựng • $sCount câu). Hãy bấm chọn "),
                    FeedbackSpan("Từ vựng", bold = true),
                    FeedbackSpan(", "),
                    FeedbackSpan("Dịch câu", bold = true),
                    FeedbackSpan(" hoặc "),
                    FeedbackSpan("Bổ sung", bold = true),
                    FeedbackSpan(".")
                )
            )
        }

        _uiState.update { prev ->
            refreshReviewCounts(
                prev.copy(
                    currentLesson = name,
                    currentMode = null,
                    currentVocabSubMode = null,
                    currentMcqDir = null,
                    chatMessages = prev.chatMessages + feedback
                )
            )
        }
    }

    fun setMode(mode: QuizMode) {
        val state = _uiState.value
        if (state.requiresQuizTabClick || isCurrentRoundInProgress(state)) return
        val lesson = state.currentLesson
        if (lesson != null && isModeLocked(state.currentLevel, lesson, mode)) {
            val msg = if (mode == QuizMode.SENTENCES && repository.getUnmasteredCount(state.currentLevel, lesson, QuizMode.WORDS) > 0) {
                ChatMessage.BotText(
                    id = nextId(),
                    spans = listOf(
                        FeedbackSpan("Bạn chưa thuộc hết phần "),
                        FeedbackSpan("Từ vựng", bold = true),
                        FeedbackSpan(" của "),
                        FeedbackSpan(lesson, bold = true),
                        FeedbackSpan(", hãy vào mục "),
                        FeedbackSpan("Ôn tập", bold = true),
                        FeedbackSpan(" đánh dấu "),
                        FeedbackSpan("Đã thuộc", bold = true),
                        FeedbackSpan(" hết từ vựng trước khi chọn "),
                        FeedbackSpan("Dịch câu", bold = true),
                        FeedbackSpan("!")
                    ),
                    tone = BotTone.WRONG
                )
            } else {
                ChatMessage.BotText(
                    id = nextId(),
                    spans = listOf(
                        FeedbackSpan("Bạn chưa thuộc hết phần "),
                        FeedbackSpan(mode.label, bold = true),
                        FeedbackSpan(" của "),
                        FeedbackSpan(lesson, bold = true),
                        FeedbackSpan(", hãy vào mục "),
                        FeedbackSpan("Ôn tập", bold = true),
                        FeedbackSpan(" để học lại trước khi kiểm tra!")
                    ),
                    tone = BotTone.WRONG
                )
            }
            appendMessages(msg)
            return
        }

        _uiState.update { prev ->
            prev.copy(currentMode = mode)
        }

        if (lesson == null) return
        val count = repository.getItems(state.currentLevel, lesson, mode).size
        val subMode = _uiState.value.currentVocabSubMode
        if (mode == QuizMode.WORDS && subMode == null) {
            appendMessages(
                ChatMessage.BotText(
                    id = nextId(),
                    spans = listOf(
                        FeedbackSpan("Đã chọn chế độ "),
                        FeedbackSpan("Từ vựng", bold = true),
                        FeedbackSpan(" ($count mục) — $lesson. Hãy chọn "),
                        FeedbackSpan("Đánh máy", bold = true),
                        FeedbackSpan(" hoặc "),
                        FeedbackSpan("Trắc nghiệm", bold = true),
                        FeedbackSpan(" bên trên để bắt đầu.")
                    )
                )
            )
            return
        }

        val label = if (mode == QuizMode.WORDS) {
            if (subMode == VocabSubMode.MCQ) {
                val dirLabel = _uiState.value.currentMcqDir?.label ?: "Việt - Trung"
                "Từ vựng • Trắc nghiệm ($dirLabel)"
            } else {
                "Từ vựng • Đánh máy"
            }
        } else {
            "Dịch câu"
        }

        appendMessages(
            ChatMessage.BotText(
                id = nextId(),
                spans = listOf(
                    FeedbackSpan("Đã chuyển sang chế độ "),
                    FeedbackSpan(label, bold = true),
                    FeedbackSpan(" ($count mục) — $lesson")
                )
            )
        )
        askRandomItem()
    }

    fun setVocabSubMode(subMode: VocabSubMode) {
        val state = _uiState.value
        if (state.requiresQuizTabClick || isCurrentRoundInProgress(state)) return
        currentMcqQuestionId = null
        val newDir = if (subMode == VocabSubMode.MCQ) null else state.currentMcqDir
        _uiState.update { it.copy(currentVocabSubMode = subMode, currentMcqDir = newDir) }

        val lesson = state.currentLesson ?: return
        if (state.currentMode != QuizMode.WORDS) return

        if (subMode == VocabSubMode.MCQ && newDir == null) {
            appendMessages(
                ChatMessage.BotText(
                    id = nextId(),
                    spans = listOf(
                        FeedbackSpan("Đã chọn "),
                        FeedbackSpan("Từ vựng • Trắc nghiệm", bold = true),
                        FeedbackSpan(" — $lesson. Hãy chọn "),
                        FeedbackSpan("Trung - Việt", bold = true),
                        FeedbackSpan(" hoặc "),
                        FeedbackSpan("Việt - Trung", bold = true),
                        FeedbackSpan(" bên trên để bắt đầu.")
                    )
                )
            )
            return
        }

        val desc = if (subMode == VocabSubMode.MCQ) {
            "Trắc nghiệm (${newDir?.label ?: ""})"
        } else {
            "Đánh máy"
        }
        appendMessages(
            ChatMessage.BotText(
                id = nextId(),
                spans = listOf(
                    FeedbackSpan("Đã chuyển sang "),
                    FeedbackSpan("Từ vựng • $desc", bold = true),
                    FeedbackSpan(" — $lesson")
                )
            )
        )
        askRandomItem()
    }

    fun setMcqDir(dir: McqDirection) {
        val state = _uiState.value
        if (state.requiresQuizTabClick || isCurrentRoundInProgress(state)) return
        currentMcqQuestionId = null
        _uiState.update { it.copy(currentMcqDir = dir) }
        val lesson = state.currentLesson ?: return
        if (state.currentMode == QuizMode.WORDS && state.currentVocabSubMode == VocabSubMode.MCQ) {
            appendMessages(
                ChatMessage.BotText(
                    id = nextId(),
                    spans = listOf(
                        FeedbackSpan("Đã chuyển chiều trắc nghiệm: "),
                        FeedbackSpan(dir.label, bold = true),
                        FeedbackSpan(" — $lesson")
                    )
                )
            )
            askRandomItem()
        }
    }

    private data class PickedResult(
        val item: VocabItem?,
        val cycled: Boolean,
        val remaining: Int,
        val total: Int
    )

    private fun pickNextItemFromDeck(level: HskLevel, lesson: String, mode: QuizMode): PickedResult {
        val list = repository.getItems(level, lesson, mode)
        if (list.isEmpty()) return PickedResult(null, false, 0, 0)
        val key = deckKey(lesson, mode)
        var cycled = false
        var queue = deckQueues[key]
        if (queue == null || queue.isEmpty()) {
            val hadStarted = queue != null
            queue = list.shuffled().toMutableList()
            deckQueues[key] = queue
            if (hadStarted) cycled = true
        }
        val item = queue.removeAt(queue.lastIndex)
        return PickedResult(item, cycled, queue.size, list.size)
    }

    private fun askRandomItem() {
        val state = _uiState.value
        val lesson = state.currentLesson
        val mode = state.currentMode
        if (lesson == null) {
            appendMessages(
                ChatMessage.BotText(
                    id = nextId(),
                    spans = listOf(
                        FeedbackSpan("Hãy chọn một bài từ "),
                        FeedbackSpan(state.currentLevel.rangePlain, bold = true),
                        FeedbackSpan(" trước nhé!")
                    )
                )
            )
            return
        }
        if (mode == null) return
        if (!isCurrentRoundInProgress(state) && isModeLocked(state.currentLevel, lesson, mode)) {
            appendMessages(
                ChatMessage.BotText(
                    id = nextId(),
                    spans = listOf(
                        FeedbackSpan("Bạn chưa thuộc hết phần "),
                        FeedbackSpan(mode.label, bold = true),
                        FeedbackSpan(" của "),
                        FeedbackSpan(lesson, bold = true),
                        FeedbackSpan(", hãy vào mục "),
                        FeedbackSpan("Ôn tập", bold = true),
                        FeedbackSpan(" để học lại trước khi kiểm tra!")
                    ),
                    tone = BotTone.WRONG
                )
            )
            return
        }

        val list = repository.getItems(state.currentLevel, lesson, mode)
        if (list.isEmpty()) {
            val typeStr = if (mode == QuizMode.WORDS) "từ vựng" else "dịch câu"
            appendMessages(
                ChatMessage.BotText(
                    id = nextId(),
                    spans = listOf(FeedbackSpan("Bài này hiện chưa có mục $typeStr."))
                )
            )
            return
        }

        val picked = pickNextItemFromDeck(state.currentLevel, lesson, mode)
        val item = picked.item ?: return
        currentItem = item

        val newMessages = mutableListOf<ChatMessage>()
        if (picked.cycled) {
            val typeStr = if (mode == QuizMode.WORDS) "từ vựng" else "dịch câu"
            newMessages.add(
                ChatMessage.BotText(
                    id = nextId(),
                    meta = "Đã kiểm tra hết toàn bộ ${picked.total} $typeStr của $lesson! Bắt đầu lượt mới (đã xáo trộn).",
                    spans = emptyList()
                )
            )
        }

        val checkedSoFar = picked.total - picked.remaining
        val qId = nextId()

        if (mode == QuizMode.WORDS && state.currentVocabSubMode == VocabSubMode.MCQ) {
            val dir = state.currentMcqDir ?: McqDirection.VI_ZH
            val promptText = if (dir == McqDirection.ZH_VI) item.zh else item.vi
            val distractors = list.filter { !(it.zh == item.zh && it.vi == item.vi) }.shuffled().take(3)
            val opts = (listOf(item) + distractors).shuffled()
            val letters = listOf("A", "B", "C", "D")
            val mcqOptions = opts.mapIndexed { idx, optItem ->
                val text = if (dir == McqDirection.ZH_VI) "${letters[idx]}. ${optItem.vi}" else "${letters[idx]}. ${optItem.zh}"
                ChatMessage.McqOption(
                    letter = letters[idx],
                    label = text,
                    item = optItem,
                    isCorrect = optItem.zh == item.zh && optItem.vi == item.vi
                )
            }
            currentMcqQuestionId = qId
            newMessages.add(
                ChatMessage.McqQuestion(
                    id = qId,
                    meta = "$lesson • Trắc nghiệm ${dir.label} ($checkedSoFar/${picked.total}):",
                    promptText = promptText,
                    options = mcqOptions
                )
            )
        } else {
            currentMcqQuestionId = null
            val label = if (mode == QuizMode.WORDS) {
                "Nghĩa tiếng Việt (Từ vựng $checkedSoFar/${picked.total}):"
            } else {
                "Câu tiếng Việt (Dịch câu $checkedSoFar/${picked.total}):"
            }
            newMessages.add(
                ChatMessage.TypingQuestion(
                    id = qId,
                    meta = "$lesson • $label",
                    promptVi = item.vi
                )
            )
        }

        _uiState.update { prev ->
            val disabledPrevious = prev.chatMessages.map { msg ->
                when (msg) {
                    is ChatMessage.TypingQuestion -> msg.copy(submitted = true)
                    is ChatMessage.McqQuestion -> msg.copy(disabled = true)
                    else -> msg
                }
            }
            refreshReviewCounts(prev.copy(chatMessages = disabledPrevious + newMessages))
        }
    }

    fun updateTypingInput(messageId: Long, text: String) {
        _uiState.update { prev ->
            prev.copy(
                chatMessages = prev.chatMessages.map { msg ->
                    if (msg is ChatMessage.TypingQuestion && msg.id == messageId && !msg.submitted) {
                        msg.copy(inputText = text)
                    } else {
                        msg
                    }
                }
            )
        }
    }

    fun submitTypingAnswer(messageId: Long) {
        val state = _uiState.value
        val question = state.chatMessages.filterIsInstance<ChatMessage.TypingQuestion>()
            .firstOrNull { it.id == messageId && !it.submitted } ?: return
        val raw = question.inputText.trim()
        if (raw.isEmpty()) return

        // Support typing lesson number to jump directly to a lesson
        if (state.currentLevel.lessonRegex.matches(raw)) {
            val target = "Bài $raw"
            if (repository.getLessonData(state.currentLevel, target) != null) {
                if (repository.getUnmasteredCount(state.currentLevel, target, QuizMode.WORDS) > 0) {
                    _uiState.update { prev ->
                        prev.copy(
                            chatMessages = prev.chatMessages.map { m ->
                                if (m is ChatMessage.TypingQuestion && m.id == messageId) m.copy(inputText = "") else m
                            } + ChatMessage.UserText(nextId(), raw) + buildLessonHasReviewMsg(state.currentLevel, target)
                        )
                    }
                    return
                }
                if (state.currentLesson != null && target != state.currentLesson && isCurrentRoundInProgress(state)) {
                    val modeLabel = state.currentMode?.label ?: "Từ vựng"
                    _uiState.update { prev ->
                        prev.copy(
                            chatMessages = prev.chatMessages.map { m ->
                                if (m is ChatMessage.TypingQuestion && m.id == messageId) m.copy(inputText = "") else m
                            } + ChatMessage.UserText(nextId(), raw) + ChatMessage.BotText(
                                id = nextId(),
                                spans = listOf(
                                    FeedbackSpan("Bạn đang kiểm tra dở phần "),
                                    FeedbackSpan(modeLabel, bold = true),
                                    FeedbackSpan(" của "),
                                    FeedbackSpan(state.currentLesson, bold = true),
                                    FeedbackSpan(". Hãy kiểm tra xong bài này trước khi đổi sang bài khác nhé!")
                                ),
                                tone = BotTone.WRONG
                            )
                        )
                    }
                    return
                }
                appendMessages(ChatMessage.UserText(nextId(), raw))
                selectLesson(target)
                return
            }
        }

        val activeItem = currentItem
        val lesson = state.currentLesson
        val mode = state.currentMode
        if (activeItem == null || lesson == null || mode == null) {
            appendMessages(
                ChatMessage.UserText(nextId(), raw),
                ChatMessage.BotText(
                    id = nextId(),
                    spans = listOf(FeedbackSpan("Hãy chọn một bài (bấm nút hoặc gõ số ${state.currentLevel.numRange}) để bắt đầu!"))
                )
            )
            return
        }

        val isCorrect = normalizeZh(raw) == normalizeZh(activeItem.zh)
        var newCorrect = state.correctCount
        var newWrong = state.wrongCount
        val fbText: String
        val rKey = deckKey(lesson, mode)

        if (isCorrect) {
            newCorrect++
            fbText = "Đúng (${activeItem.zh} - ${activeItem.py})"
        } else {
            newWrong++
            val wrongs = roundWrong.getOrPut(rKey) { mutableListOf() }
            val wrongItem = ReviewItem(activeItem.vi, activeItem.zh, activeItem.py, mode)
            if (wrongs.none { it.zh == wrongItem.zh && it.vi == wrongItem.vi }) {
                wrongs.add(wrongItem)
            }
            repository.addToReview(state.currentLevel, lesson, wrongItem)
            fbText = "Chưa đúng (${activeItem.py}) — đã lưu vào Ôn tập"
        }

        currentItem = null
        val extras = mutableListOf<ChatMessage>(
            ChatMessage.UserText(nextId(), raw),
            ChatMessage.BotText(
                id = nextId(),
                spans = listOf(FeedbackSpan(fbText)),
                tone = if (isCorrect) BotTone.CORRECT else BotTone.WRONG
            )
        )

        val remainingQueue = deckQueues[rKey]
        val roundFinished = remainingQueue != null && remainingQueue.isEmpty()
        if (roundFinished) {
            val wrongs = roundWrong[rKey].orEmpty()
            if (wrongs.isEmpty()) {
                extras.add(
                    ChatMessage.BotText(
                        id = nextId(),
                        spans = listOf(FeedbackSpan("bạn đánh máy rất tốt bài này. Để kiểm tra lại hãy chọn Bắt đầu lại, nếu không hãy chọn bài khác.")),
                        tone = BotTone.CORRECT
                    )
                )
            } else {
                wrongs.forEach { repository.addToReview(state.currentLevel, lesson, it) }
                val wrongListStr = wrongs.joinToString(", ") { it.zh }
                val unitLabel = if (mode == QuizMode.SENTENCES) "câu" else "từ"
                extras.add(
                    ChatMessage.BotText(
                        id = nextId(),
                        spans = listOf(
                            FeedbackSpan("Bạn đang sai phần "),
                            FeedbackSpan(mode.label, bold = true),
                            FeedbackSpan("! Bạn còn các $unitLabel : $wrongListStr chưa đánh máy đúng, hãy vào ôn tập để ôn lại. Bạn chưa thuộc hết nên tạm thời không thể kiểm tra lại phần ${mode.label} của bài này.")
                        ),
                        tone = BotTone.WRONG
                    )
                )
            }
            roundWrong[rKey] = mutableListOf()
        }

        _uiState.update { prev ->
            refreshReviewCounts(
                prev.copy(
                    correctCount = newCorrect,
                    wrongCount = newWrong,
                    chatMessages = prev.chatMessages.map { msg ->
                        if (msg is ChatMessage.TypingQuestion && msg.id == messageId) {
                            msg.copy(submitted = true)
                        } else {
                            msg
                        }
                    } + extras
                )
            )
        }

        if (!roundFinished) {
            askRandomItem()
        }
    }

    fun selectMcqOption(messageId: Long, optionIndex: Int) {
        val state = _uiState.value
        if (currentItem == null || currentMcqQuestionId != messageId) return
        val question = state.chatMessages.filterIsInstance<ChatMessage.McqQuestion>()
            .firstOrNull { it.id == messageId && !it.disabled } ?: return
        val pickedOption = question.options.getOrNull(optionIndex) ?: return
        val activeItem = currentItem ?: return
        val lesson = state.currentLesson ?: return
        val mode = state.currentMode ?: return

        val isCorrect = pickedOption.isCorrect
        var newCorrect = state.correctCount
        var newWrong = state.wrongCount
        val rKey = deckKey(lesson, mode)
        val fbText: String

        if (isCorrect) {
            newCorrect++
            fbText = "Đúng (${activeItem.zh} - ${activeItem.py} — ${activeItem.vi})"
        } else {
            newWrong++
            val wrongs = roundWrong.getOrPut(rKey) { mutableListOf() }
            val wrongItem = ReviewItem(activeItem.vi, activeItem.zh, activeItem.py, mode)
            if (wrongs.none { it.zh == wrongItem.zh && it.vi == wrongItem.vi }) {
                wrongs.add(wrongItem)
            }
            repository.addToReview(state.currentLevel, lesson, wrongItem)
            fbText = "Chưa đúng! Đáp án: ${activeItem.zh} (${activeItem.py}) — ${activeItem.vi} (đã lưu vào Ôn tập)"
        }

        currentItem = null
        currentMcqQuestionId = null

        val extras = mutableListOf<ChatMessage>(
            ChatMessage.BotText(
                id = nextId(),
                spans = listOf(FeedbackSpan(fbText)),
                tone = if (isCorrect) BotTone.CORRECT else BotTone.WRONG
            )
        )

        val remainingQueue = deckQueues[rKey]
        val roundFinished = remainingQueue != null && remainingQueue.isEmpty()
        if (roundFinished) {
            val wrongs = roundWrong[rKey].orEmpty()
            if (wrongs.isEmpty()) {
                extras.add(
                    ChatMessage.BotText(
                        id = nextId(),
                        spans = listOf(FeedbackSpan("bạn làm rất tốt bài này. Để kiểm tra lại hãy chọn Bắt đầu lại, nếu không hãy chọn bài khác.")),
                        tone = BotTone.CORRECT
                    )
                )
            } else {
                wrongs.forEach { repository.addToReview(state.currentLevel, lesson, it) }
                val wrongListStr = wrongs.joinToString(", ") { it.zh }
                extras.add(
                    ChatMessage.BotText(
                        id = nextId(),
                        spans = listOf(
                            FeedbackSpan("Bạn đang sai phần "),
                            FeedbackSpan("Từ vựng", bold = true),
                            FeedbackSpan("! Bạn còn các từ : $wrongListStr chưa làm đúng, hãy vào ôn tập để ôn lại. Bạn chưa thuộc hết nên tạm thời không thể kiểm tra lại phần Từ vựng của bài này.")
                        ),
                        tone = BotTone.WRONG
                    )
                )
            }
            roundWrong[rKey] = mutableListOf()
        }

        _uiState.update { prev ->
            refreshReviewCounts(
                prev.copy(
                    correctCount = newCorrect,
                    wrongCount = newWrong,
                    chatMessages = prev.chatMessages.map { msg ->
                        if (msg is ChatMessage.McqQuestion && msg.id == messageId) {
                            msg.copy(pickedIndex = optionIndex, disabled = true)
                        } else {
                            msg
                        }
                    } + extras
                )
            )
        }

        if (!roundFinished) {
            askRandomItem()
        }
    }

    // ---- Review Tab ----
    fun selectReviewLesson(lesson: String) {
        _uiState.update { prev ->
            refreshReviewCounts(
                prev.copy(
                    currentReviewLesson = lesson,
                    revealedReviewKeys = emptySet()
                )
            )
        }
    }

    fun selectReviewMode(mode: QuizMode) {
        _uiState.update { prev ->
            refreshReviewCounts(
                prev.copy(
                    currentReviewMode = mode,
                    revealedReviewKeys = emptySet()
                )
            )
        }
    }

    fun toggleReviewReveal(item: ReviewItem) {
        val key = reviewItemKey(item)
        _uiState.update { prev ->
            val updated = if (key in prev.revealedReviewKeys) {
                prev.revealedReviewKeys - key
            } else {
                prev.revealedReviewKeys + key
            }
            prev.copy(revealedReviewKeys = updated)
        }
    }

    fun markReviewMastered(item: ReviewItem) {
        val state = _uiState.value
        val lesson = state.currentReviewLesson ?: return
        repository.removeFromReview(state.currentLevel, lesson, item)
        val key = reviewItemKey(item)
        _uiState.update { prev ->
            refreshReviewCounts(
                prev.copy(revealedReviewKeys = prev.revealedReviewKeys - key)
            )
        }
    }

    fun reviewItemKey(item: ReviewItem): String = "${item.mode.key}__${item.zh}__${item.vi}"

    // ---- Add Modal ----
    fun openAddModal() {
        val state = _uiState.value
        val lesson = state.currentLesson
        if (lesson == null) {
            appendMessages(
                ChatMessage.BotText(
                    id = nextId(),
                    spans = listOf(
                        FeedbackSpan("Hãy chọn một bài trước khi bấm "),
                        FeedbackSpan("Bổ sung", bold = true),
                        FeedbackSpan(" nhé!")
                    )
                )
            )
            return
        }
        val defaultType = if (state.currentMode == QuizMode.SENTENCES) QuizMode.SENTENCES else QuizMode.WORDS
        _uiState.update {
            it.copy(
                addModal = AddModalState(
                    isOpen = true,
                    type = defaultType,
                    pyStatus = TranslateBadge(BadgeTone.OFFLINE, "Offline (từ điển)")
                )
            )
        }
    }

    fun closeAddModal() {
        addViTrJob?.cancel()
        addZhTrJob?.cancel()
        _uiState.update { it.copy(addModal = it.addModal.copy(isOpen = false)) }
    }

    fun setAddType(type: QuizMode) {
        _uiState.update {
            it.copy(
                addModal = it.addModal.copy(
                    type = type,
                    feedbackText = "",
                    feedbackError = false
                )
            )
        }
    }

    fun onAddViChanged(text: String) {
        _uiState.update { it.copy(addModal = it.addModal.copy(viInput = text)) }
        addViTrJob?.cancel()
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            _uiState.update {
                it.copy(addModal = it.addModal.copy(zhStatus = TranslateBadge(BadgeTone.ONLINE, "Tự dịch online")))
            }
            return
        }
        val seq = ++addViTrSeq
        _uiState.update {
            it.copy(addModal = it.addModal.copy(zhStatus = TranslateBadge(BadgeTone.LOADING, "Đang dịch...")))
        }
        addViTrJob = viewModelScope.launch {
            delay(500)
            val translated = translator.translate(trimmed, "vi", "zh-CN")
            if (seq != addViTrSeq) return@launch
            if (translated.isNotEmpty()) {
                val py = repository.pinyinGenerator.generate(translated)
                _uiState.update {
                    it.copy(
                        addModal = it.addModal.copy(
                            zhInput = translated,
                            pyInput = py,
                            zhStatus = TranslateBadge(BadgeTone.ONLINE, "Đã dịch online")
                        )
                    )
                }
            } else {
                _uiState.update {
                    it.copy(addModal = it.addModal.copy(zhStatus = TranslateBadge(BadgeTone.OFFLINE, "Chưa dịch được")))
                }
            }
        }
    }

    fun onAddZhChanged(text: String) {
        val autoPy = repository.pinyinGenerator.generate(text)
        _uiState.update { it.copy(addModal = it.addModal.copy(zhInput = text, pyInput = autoPy)) }
        addZhTrJob?.cancel()
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            _uiState.update {
                it.copy(addModal = it.addModal.copy(viStatus = TranslateBadge(BadgeTone.ONLINE, "Tự dịch online")))
            }
            return
        }
        val seq = ++addZhTrSeq
        _uiState.update {
            it.copy(addModal = it.addModal.copy(viStatus = TranslateBadge(BadgeTone.LOADING, "Đang dịch...")))
        }
        addZhTrJob = viewModelScope.launch {
            delay(500)
            val translated = translator.translate(trimmed, "zh-CN", "vi")
            if (seq != addZhTrSeq) return@launch
            if (translated.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        addModal = it.addModal.copy(
                            viInput = translated,
                            viStatus = TranslateBadge(BadgeTone.ONLINE, "Đã dịch online")
                        )
                    )
                }
            } else {
                _uiState.update {
                    it.copy(addModal = it.addModal.copy(viStatus = TranslateBadge(BadgeTone.OFFLINE, "Chưa dịch được")))
                }
            }
        }
    }

    fun onAddPyChanged(text: String) {
        _uiState.update { it.copy(addModal = it.addModal.copy(pyInput = text)) }
    }

    fun saveCustomItem() {
        val state = _uiState.value
        val lesson = state.currentLesson ?: return
        val modal = state.addModal
        val vi = modal.viInput.trim()
        val zh = modal.zhInput.trim()
        var py = modal.pyInput.trim()

        if (vi.isEmpty() || zh.isEmpty()) {
            _uiState.update {
                it.copy(
                    addModal = it.addModal.copy(
                        feedbackText = "Vui lòng nhập đầy đủ Tiếng Việt và Tiếng Trung.",
                        feedbackError = true
                    )
                )
            }
            return
        }
        if (py.isEmpty()) {
            py = repository.pinyinGenerator.generate(zh).ifEmpty { zh }
        }

        val list = repository.getItems(state.currentLevel, lesson, modal.type)
        val exists = list.any {
            normalizeZh(it.zh) == normalizeZh(zh) && it.vi.equals(vi, ignoreCase = true)
        }
        if (exists) {
            _uiState.update {
                it.copy(
                    addModal = it.addModal.copy(
                        feedbackText = "Mục này đã có trong kho của bài rồi.",
                        feedbackError = true
                    )
                )
            }
            return
        }

        val newCount = repository.addCustomItem(state.currentLevel, lesson, modal.type, VocabItem(vi, zh, py))
        resetDeck(lesson, modal.type)
        val typeLabel = if (modal.type == QuizMode.WORDS) "từ vựng" else "câu dịch"

        _uiState.update { prev ->
            refreshReviewCounts(
                prev.copy(
                    addModal = prev.addModal.copy(
                        viInput = "",
                        zhInput = "",
                        pyInput = "",
                        feedbackText = "Đã thêm thành công vào $lesson ($newCount $typeLabel).",
                        feedbackError = false
                    ),
                    chatMessages = prev.chatMessages + ChatMessage.BotText(
                        id = nextId(),
                        meta = "Đã bổ sung $typeLabel vào $lesson (Tổng: $newCount)",
                        spans = listOf(
                            FeedbackSpan(vi, bold = true),
                            FeedbackSpan(" — $zh ($py)")
                        ),
                        tone = BotTone.CORRECT
                    )
                )
            )
        }
    }

    // ---- Edit Modal ----
    fun openEditModal() {
        val state = _uiState.value
        val lesson = state.currentLesson
        if (lesson == null) {
            appendMessages(
                ChatMessage.BotText(
                    id = nextId(),
                    spans = listOf(
                        FeedbackSpan("Hãy chọn một bài trước khi bấm "),
                        FeedbackSpan("Chỉnh sửa", bold = true),
                        FeedbackSpan(" nhé!")
                    )
                )
            )
            return
        }
        val defaultType = if (state.currentMode == QuizMode.SENTENCES) QuizMode.SENTENCES else QuizMode.WORDS
        val items = repository.getItems(state.currentLevel, lesson, defaultType)
        _uiState.update {
            it.copy(
                editModal = EditModalState(
                    isOpen = true,
                    type = defaultType,
                    lang = EditLang.VI,
                    items = items,
                    pyStatus = TranslateBadge(BadgeTone.OFFLINE, "Offline (từ điển)")
                )
            )
        }
    }

    fun closeEditModal() {
        _uiState.update { it.copy(editModal = it.editModal.copy(isOpen = false)) }
    }

    fun setEditType(type: QuizMode) {
        val state = _uiState.value
        val lesson = state.currentLesson ?: return
        val items = repository.getItems(state.currentLevel, lesson, type)
        _uiState.update {
            it.copy(
                editModal = it.editModal.copy(
                    type = type,
                    items = items,
                    selectedIndex = -1,
                    feedbackText = "",
                    feedbackError = false
                )
            )
        }
    }

    fun setEditLang(lang: EditLang) {
        _uiState.update {
            it.copy(
                editModal = it.editModal.copy(
                    lang = lang,
                    selectedIndex = -1,
                    feedbackText = "",
                    feedbackError = false
                )
            )
        }
    }

    fun selectEditItem(index: Int) {
        val modal = _uiState.value.editModal
        val item = modal.items.getOrNull(index) ?: return
        _uiState.update {
            it.copy(
                editModal = it.editModal.copy(
                    selectedIndex = index,
                    viInput = item.vi,
                    zhInput = item.zh,
                    pyInput = item.py,
                    feedbackText = "",
                    feedbackError = false
                )
            )
        }
    }

    fun onEditViChanged(text: String) {
        _uiState.update { it.copy(editModal = it.editModal.copy(viInput = text)) }
    }

    fun onEditZhChanged(text: String) {
        val autoPy = repository.pinyinGenerator.generate(text)
        _uiState.update {
            it.copy(
                editModal = it.editModal.copy(
                    zhInput = text,
                    pyInput = autoPy.ifEmpty { it.editModal.pyInput }
                )
            )
        }
    }

    fun onEditPyChanged(text: String) {
        _uiState.update { it.copy(editModal = it.editModal.copy(pyInput = text)) }
    }

    fun translateEditVi() {
        val modal = _uiState.value.editModal
        val item = modal.items.getOrNull(modal.selectedIndex) ?: return
        if (item.zh.isBlank()) return
        _uiState.update {
            it.copy(
                editModal = it.editModal.copy(
                    isTranslatingVi = true,
                    viStatus = TranslateBadge(BadgeTone.LOADING, "Đang dịch...")
                )
            )
        }
        viewModelScope.launch {
            val translated = translator.translate(item.zh, "zh-CN", "vi")
            _uiState.update { prev ->
                if (translated.isNotEmpty()) {
                    prev.copy(
                        editModal = prev.editModal.copy(
                            isTranslatingVi = false,
                            viInput = translated,
                            viStatus = TranslateBadge(BadgeTone.ONLINE, "Đã dịch online")
                        )
                    )
                } else {
                    prev.copy(
                        editModal = prev.editModal.copy(
                            isTranslatingVi = false,
                            viStatus = TranslateBadge(BadgeTone.OFFLINE, "Chưa dịch được")
                        )
                    )
                }
            }
        }
    }

    fun translateEditZh() {
        val modal = _uiState.value.editModal
        val item = modal.items.getOrNull(modal.selectedIndex) ?: return
        if (item.vi.isBlank()) return
        _uiState.update {
            it.copy(
                editModal = it.editModal.copy(
                    isTranslatingZh = true,
                    zhStatus = TranslateBadge(BadgeTone.LOADING, "Đang dịch...")
                )
            )
        }
        viewModelScope.launch {
            val translated = translator.translate(item.vi, "vi", "zh-CN")
            _uiState.update { prev ->
                if (translated.isNotEmpty()) {
                    val autoPy = repository.pinyinGenerator.generate(translated)
                    prev.copy(
                        editModal = prev.editModal.copy(
                            isTranslatingZh = false,
                            zhInput = translated,
                            pyInput = autoPy.ifEmpty { prev.editModal.pyInput },
                            zhStatus = TranslateBadge(BadgeTone.ONLINE, "Đã dịch online")
                        )
                    )
                } else {
                    prev.copy(
                        editModal = prev.editModal.copy(
                            isTranslatingZh = false,
                            zhStatus = TranslateBadge(BadgeTone.OFFLINE, "Chưa dịch được")
                        )
                    )
                }
            }
        }
    }

    fun saveEditItem() {
        val state = _uiState.value
        val lesson = state.currentLesson ?: return
        val modal = state.editModal
        val oldItem = modal.items.getOrNull(modal.selectedIndex) ?: return

        val newItem: VocabItem
        val feedback: String
        val chatMsg: ChatMessage.BotText

        if (modal.lang == EditLang.VI) {
            val newVi = modal.viInput.trim()
            if (newVi.isEmpty()) {
                _uiState.update {
                    it.copy(
                        editModal = it.editModal.copy(
                            feedbackText = "Vui lòng nhập nghĩa tiếng Việt mới.",
                            feedbackError = true
                        )
                    )
                }
                return
            }
            newItem = oldItem.copy(vi = newVi)
            feedback = "Đã cập nhật nghĩa tiếng Việt cho \"${oldItem.zh}\"."
            chatMsg = ChatMessage.BotText(
                id = nextId(),
                meta = "Đã sửa tiếng Việt ($lesson)",
                spans = listOf(
                    FeedbackSpan(oldItem.zh, bold = true),
                    FeedbackSpan(": \"${oldItem.vi}\" → "),
                    FeedbackSpan("\"$newVi\"", bold = true)
                ),
                tone = BotTone.CORRECT
            )
        } else {
            val newZh = modal.zhInput.trim()
            val newPy = modal.pyInput.trim()
            if (newZh.isEmpty() || newPy.isEmpty()) {
                _uiState.update {
                    it.copy(
                        editModal = it.editModal.copy(
                            feedbackText = "Vui lòng nhập đầy đủ cả tiếng Trung và Pinyin mới.",
                            feedbackError = true
                        )
                    )
                }
                return
            }
            newItem = oldItem.copy(zh = newZh, py = newPy)
            feedback = "Đã cập nhật tiếng Trung & Pinyin cho \"${oldItem.vi}\"."
            chatMsg = ChatMessage.BotText(
                id = nextId(),
                meta = "Đã sửa tiếng Trung ($lesson)",
                spans = listOf(
                    FeedbackSpan(oldItem.vi, bold = true),
                    FeedbackSpan(": ${oldItem.zh} (${oldItem.py}) → "),
                    FeedbackSpan("$newZh ($newPy)", bold = true)
                ),
                tone = BotTone.CORRECT
            )
        }

        repository.editItem(state.currentLevel, lesson, modal.type, modal.selectedIndex, newItem)
        resetDeck(lesson, modal.type)
        val refreshedItems = repository.getItems(state.currentLevel, lesson, modal.type)

        _uiState.update { prev ->
            refreshReviewCounts(
                prev.copy(
                    editModal = prev.editModal.copy(
                        items = refreshedItems,
                        selectedIndex = -1,
                        feedbackText = feedback,
                        feedbackError = false
                    ),
                    chatMessages = prev.chatMessages + chatMsg
                )
            )
        }
    }

    private fun appendMessages(vararg msgs: ChatMessage) {
        _uiState.update { prev ->
            refreshReviewCounts(prev.copy(chatMessages = prev.chatMessages + msgs))
        }
    }
}
