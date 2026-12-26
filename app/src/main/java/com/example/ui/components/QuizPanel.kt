package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BotTone
import com.example.model.ChatMessage
import com.example.model.FeedbackSpan
import com.example.model.HskUiState
import com.example.model.McqDirection
import com.example.model.QuizMode
import com.example.model.VocabSubMode
import com.example.ui.theme.HskColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizPanel(
    state: HskUiState,
    isWide: Boolean,
    onSelectLesson: (String) -> Unit,
    onSelectMode: (QuizMode) -> Unit,
    onSelectVocabSubMode: (VocabSubMode) -> Unit,
    onSelectMcqDir: (McqDirection) -> Unit,
    onOpenAdd: () -> Unit,
    onOpenEdit: () -> Unit,
    onTypingInputChanged: (Long, String) -> Unit,
    onSubmitTyping: (Long) -> Unit,
    onSelectMcqOption: (Long, Int) -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(state.chatMessages.size) {
        if (state.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.chatMessages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HskColors.PanelBg)
    ) {
        // Controls header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HskColors.PanelBg)
                .padding(vertical = if (isWide) 10.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(if (isWide) 8.dp else 5.dp)
        ) {
            // Lesson pills
            if (isWide) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.lessonNames.forEach { name ->
                        QuizLessonPill(name, state, isWide, onSelectLesson)
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    state.lessonNames.forEach { name ->
                        QuizLessonPill(name, state, isWide, onSelectLesson)
                    }
                }
            }

            // Mode bar: Chế độ | Từ vựng | Dịch câu | Bổ sung | Chỉnh sửa
            val wordsCount = state.currentLesson?.let { state.lessonWordsReviewCounts[it] ?: 0 } ?: 0
            val sentCount = state.currentLesson?.let { state.lessonSentencesReviewCounts[it] ?: 0 } ?: 0
            val wordsLocked = state.currentLesson != null && wordsCount > 0
            val sentLocked = state.currentLesson != null && (sentCount > 0 || wordsLocked)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isWide) 20.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isWide) 8.dp else 6.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_mode),
                    color = HskColors.TextMuted,
                    fontSize = if (isWide) 12.sp else 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )

                val wordsLabel = if (wordsLocked) "Từ vựng (Ôn $wordsCount)" else stringResource(R.string.mode_words)
                val wordsRoundLocked = state.requiresQuizTabClick || (state.isRoundLocked && state.currentMode != QuizMode.WORDS)
                ModePillButton(
                    text = wordsLabel,
                    active = state.currentMode == QuizMode.WORDS,
                    disabled = wordsLocked,
                    roundLocked = wordsRoundLocked,
                    isWide = isWide,
                    tag = "mode_words_button",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectMode(QuizMode.WORDS) }
                )

                val sentLabel = when {
                    sentCount > 0 -> "Dịch câu (Ôn $sentCount)"
                    wordsLocked -> "Dịch câu (Khóa)"
                    else -> stringResource(R.string.mode_sentences)
                }
                val sentRoundLocked = state.requiresQuizTabClick || (state.isRoundLocked && state.currentMode != QuizMode.SENTENCES)
                ModePillButton(
                    text = sentLabel,
                    active = state.currentMode == QuizMode.SENTENCES,
                    disabled = sentLocked,
                    roundLocked = sentRoundLocked,
                    isWide = isWide,
                    tag = "mode_sentences_button",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectMode(QuizMode.SENTENCES) }
                )

                ActionPillButton(
                    text = stringResource(R.string.btn_add),
                    enabled = state.currentLesson != null,
                    bg = HskColors.WarnBg,
                    border = HskColors.Warn,
                    textColor = HskColors.Warn,
                    isWide = isWide,
                    tag = "open_add_button",
                    onClick = onOpenAdd
                )

                ActionPillButton(
                    text = stringResource(R.string.btn_edit),
                    enabled = state.currentLesson != null,
                    bg = HskColors.EditBg,
                    border = HskColors.EditBorder,
                    textColor = HskColors.EditBlue,
                    isWide = isWide,
                    tag = "open_edit_button",
                    onClick = onOpenEdit
                )
            }

            // Sub-mode bar (when Từ vựng selected)
            if (state.currentMode == QuizMode.WORDS) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isWide) 20.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isWide) 8.dp else 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_vocab),
                        color = HskColors.TextMuted,
                        fontSize = if (isWide) 12.sp else 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = if (isWide) Modifier.widthIn(min = 64.dp) else Modifier
                    )
                    val typingActive = state.currentVocabSubMode == VocabSubMode.TYPING
                    val mcqActive = state.currentVocabSubMode == VocabSubMode.MCQ
                    SubModePill(
                        text = stringResource(R.string.submode_typing),
                        active = typingActive,
                        roundLocked = state.requiresQuizTabClick || (state.isRoundLocked && !typingActive),
                        isWide = isWide,
                        tag = "submode_typing_button",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectVocabSubMode(VocabSubMode.TYPING) }
                    )
                    SubModePill(
                        text = stringResource(R.string.submode_mcq),
                        active = mcqActive,
                        roundLocked = state.requiresQuizTabClick || (state.isRoundLocked && !mcqActive),
                        isWide = isWide,
                        tag = "submode_mcq_button",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectVocabSubMode(VocabSubMode.MCQ) }
                    )
                }

                if (state.currentVocabSubMode == VocabSubMode.MCQ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isWide) 20.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isWide) 8.dp else 6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.label_direction),
                            color = HskColors.TextMuted,
                            fontSize = if (isWide) 12.sp else 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = if (isWide) Modifier.widthIn(min = 64.dp) else Modifier
                        )
                        val zhViActive = state.currentMcqDir == McqDirection.ZH_VI
                        val viZhActive = state.currentMcqDir == McqDirection.VI_ZH
                        SubModePill(
                            text = stringResource(R.string.dir_zh_vi),
                            active = zhViActive,
                            roundLocked = state.requiresQuizTabClick || (state.isRoundLocked && !zhViActive),
                            isWide = isWide,
                            tag = "mcq_dir_zh_vi_button",
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectMcqDir(McqDirection.ZH_VI) }
                        )
                        SubModePill(
                            text = stringResource(R.string.dir_vi_zh),
                            active = viZhActive,
                            roundLocked = state.requiresQuizTabClick || (state.isRoundLocked && !viZhActive),
                            isWide = isWide,
                            tag = "mcq_dir_vi_zh_button",
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectMcqDir(McqDirection.VI_ZH) }
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = HskColors.Border, thickness = 1.dp)

        // Chat stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(HskColors.PanelBg)
                .navigationBarsPadding()
                .imePadding(),
            contentPadding = PaddingValues(
                horizontal = if (isWide) 24.dp else 12.dp,
                vertical = if (isWide) 18.dp else 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (isWide) 12.dp else 10.dp)
        ) {
            items(items = state.chatMessages, key = { it.id }) { msg ->
                when (msg) {
                    is ChatMessage.BotText -> BotMessageBubble(msg, isWide)
                    is ChatMessage.UserText -> UserMessageBubble(msg, isWide)
                    is ChatMessage.TypingQuestion -> TypingQuestionCard(
                        msg = msg,
                        isWide = isWide,
                        onValueChange = { onTypingInputChanged(msg.id, it) },
                        onSubmit = { onSubmitTyping(msg.id) }
                    )
                    is ChatMessage.McqQuestion -> McqQuestionCard(
                        msg = msg,
                        isWide = isWide,
                        onPickOption = { idx -> onSelectMcqOption(msg.id, idx) }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizLessonPill(
    name: String,
    state: HskUiState,
    isWide: Boolean,
    onSelectLesson: (String) -> Unit
) {
    val isCurrent = state.currentLesson == name
    val count = state.lessonReviewCounts[name] ?: 0
    val wordsWrongCount = state.lessonWordsReviewCounts[name] ?: 0
    val isLocked = wordsWrongCount > 0
    val roundLocked = state.requiresQuizTabClick || (state.isRoundLocked && !isCurrent)

    val bg = when {
        isCurrent -> HskColors.Primary
        isLocked -> HskColors.LockedBg
        else -> HskColors.CardBg
    }
    val border = when {
        isCurrent -> HskColors.Primary
        isLocked -> HskColors.LockedBorder
        else -> HskColors.BorderStrong
    }
    val textColor = when {
        isCurrent -> Color.White
        isLocked -> HskColors.LockedText
        else -> HskColors.TextPrimary
    }
    val alphaVal = when {
        roundLocked -> 0.55f
        isLocked && !isCurrent -> 0.85f
        else -> 1f
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .alpha(alphaVal)
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = !roundLocked) { onSelectLesson(name) }
            .testTag("quiz_lesson_${name.replace(" ", "_")}")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (isWide) 12.dp else 10.dp,
                vertical = if (isWide) 6.dp else 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = name,
                color = textColor,
                fontSize = if (isWide) 12.5.sp else 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            if (count > 0) {
                Box(
                    modifier = Modifier
                        .background(
                            if (isCurrent) Color.White.copy(alpha = 0.28f) else HskColors.MiniCountBg,
                            RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "Ôn $count",
                        color = if (isCurrent) Color.White else HskColors.MiniCountText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ModePillButton(
    text: String,
    active: Boolean,
    disabled: Boolean,
    roundLocked: Boolean,
    isWide: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = when {
        disabled -> HskColors.Border
        active -> HskColors.AccentTeal
        else -> HskColors.CardBg
    }
    val border = when {
        disabled -> HskColors.BorderStrong
        active -> HskColors.AccentTeal
        else -> HskColors.BorderStrong
    }
    val fg = when {
        disabled -> HskColors.TextMuted
        active -> Color.White
        else -> HskColors.TextPrimary
    }
    val alpha = when {
        disabled -> 0.5f
        roundLocked -> 0.55f
        else -> 1f
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.5.dp, border),
        modifier = modifier
            .alpha(alpha)
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = !disabled && !roundLocked, onClick = onClick)
            .testTag(tag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            Text(
                text = text,
                color = fg,
                fontSize = if (isWide) 12.5.sp else 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ActionPillButton(
    text: String,
    enabled: Boolean,
    bg: Color,
    border: Color,
    textColor: Color,
    isWide: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (enabled) bg else HskColors.Border,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.5.dp, if (enabled) border else HskColors.BorderStrong),
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.5f)
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = if (isWide) 12.dp else 8.dp, vertical = 5.dp)
        ) {
            Text(
                text = text,
                color = if (enabled) textColor else HskColors.TextMuted,
                fontSize = if (isWide) 12.5.sp else 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SubModePill(
    text: String,
    active: Boolean,
    roundLocked: Boolean,
    isWide: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) HskColors.Primary else HskColors.CardBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.5.dp, if (active) HskColors.Primary else HskColors.BorderStrong),
        modifier = modifier
            .alpha(if (roundLocked) 0.55f else 1f)
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = !roundLocked, onClick = onClick)
            .testTag(tag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Text(
                text = text,
                color = if (active) Color.White else HskColors.TextPrimary,
                fontSize = if (isWide) 12.5.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BotMessageBubble(msg: ChatMessage.BotText, isWide: Boolean) {
    val bg = when (msg.tone) {
        BotTone.NEUTRAL -> HskColors.CardBg
        BotTone.CORRECT -> HskColors.CorrectBg
        BotTone.WRONG -> HskColors.WrongBg
    }
    val border = when (msg.tone) {
        BotTone.NEUTRAL -> HskColors.Border
        BotTone.CORRECT -> HskColors.CorrectBorder
        BotTone.WRONG -> HskColors.WrongBorder
    }
    val textColor = when (msg.tone) {
        BotTone.NEUTRAL -> HskColors.TextPrimary
        BotTone.CORRECT -> HskColors.CorrectText
        BotTone.WRONG -> HskColors.WrongText
    }
    val maxWidthFraction = if (isWide) 0.78f else 0.94f

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        Surface(
            color = bg,
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomEnd = 14.dp, bottomStart = 4.dp),
            border = BorderStroke(1.dp, border),
            modifier = Modifier.fillMaxWidth(if (msg.tone == BotTone.NEUTRAL && msg.meta != null && msg.spans.size > 5) 0.96f else maxWidthFraction)
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = if (isWide) 18.dp else 14.dp,
                    vertical = if (isWide) 14.dp else 11.dp
                )
            ) {
                if (!msg.meta.isNullOrBlank()) {
                    Text(
                        text = msg.meta,
                        color = if (msg.tone == BotTone.NEUTRAL) HskColors.TextMuted else textColor.copy(alpha = 0.85f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = if (msg.spans.isNotEmpty()) 3.dp else 0.dp)
                    )
                }
                if (msg.spans.isNotEmpty()) {
                    Text(
                        text = spansToAnnotated(msg.spans),
                        color = textColor,
                        fontSize = if (isWide) 15.5.sp else 14.5.sp,
                        lineHeight = if (isWide) 23.sp else 21.sp,
                        fontWeight = if (msg.tone == BotTone.NEUTRAL) FontWeight.Normal else FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun UserMessageBubble(msg: ChatMessage.UserText, isWide: Boolean) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Surface(
            color = HskColors.Primary,
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 14.dp, bottomEnd = 4.dp),
            modifier = Modifier.widthIn(max = if (isWide) 520.dp else 300.dp)
        ) {
            Text(
                text = msg.text,
                color = Color.White,
                fontSize = 19.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun TypingQuestionCard(
    msg: ChatMessage.TypingQuestion,
    isWide: Boolean,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(msg.id, msg.submitted) {
        if (!msg.submitted) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Surface(
        color = HskColors.CardBg,
        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomEnd = 14.dp, bottomStart = 4.dp),
        border = BorderStroke(1.dp, HskColors.Border),
        modifier = if (isWide) Modifier.widthIn(max = 760.dp).fillMaxWidth() else Modifier.fillMaxWidth(0.95f)
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (isWide) 18.dp else 14.dp,
                vertical = if (isWide) 14.dp else 12.dp
            )
        ) {
            Text(
                text = msg.meta,
                color = HskColors.TextMuted,
                fontSize = 11.5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = msg.promptVi,
                color = HskColors.Primary,
                fontSize = if (isWide) 24.sp else 20.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = if (isWide) 31.sp else 27.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = if (msg.submitted) HskColors.AppBg else HskColors.PanelBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, if (msg.submitted) HskColors.BorderStrong else HskColors.Primary.copy(alpha = 0.55f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier.padding(
                            horizontal = if (isWide) 16.dp else 12.dp,
                            vertical = if (isWide) 12.dp else 10.dp
                        ),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (msg.inputText.isEmpty()) {
                            Text(
                                text = stringResource(R.string.placeholder_hanzi),
                                color = HskColors.TextMuted,
                                fontSize = if (isWide) 20.sp else 18.sp
                            )
                        }
                        BasicTextField(
                            value = msg.inputText,
                            onValueChange = onValueChange,
                            enabled = !msg.submitted,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = HskColors.ChineseBlue,
                                fontSize = if (isWide) 24.sp else 21.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            cursorBrush = SolidColor(HskColors.Primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { onSubmit() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .testTag("typing_answer_input")
                        )
                    }
                }

                Surface(
                    color = if (msg.submitted) HskColors.Primary.copy(alpha = 0.45f) else HskColors.Primary,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !msg.submitted, onClick = onSubmit)
                        .testTag("typing_send_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = if (isWide) 18.dp else 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.btn_send),
                            color = Color.White,
                            fontSize = if (isWide) 13.5.sp else 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun McqQuestionCard(
    msg: ChatMessage.McqQuestion,
    isWide: Boolean,
    onPickOption: (Int) -> Unit
) {
    Surface(
        color = HskColors.CardBg,
        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomEnd = 14.dp, bottomStart = 4.dp),
        border = BorderStroke(1.dp, HskColors.Border),
        modifier = if (isWide) Modifier.widthIn(max = 760.dp).fillMaxWidth() else Modifier.fillMaxWidth(0.95f)
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (isWide) 18.dp else 14.dp,
                vertical = if (isWide) 14.dp else 12.dp
            )
        ) {
            Text(
                text = msg.meta,
                color = HskColors.TextMuted,
                fontSize = 11.5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = msg.promptText,
                color = HskColors.Primary,
                fontSize = if (isWide) 24.sp else 21.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = if (isWide) 31.sp else 28.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (isWide) {
                val rows = msg.options.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEachIndexed { rowIdx, rowOpts ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowOpts.forEachIndexed { colIdx, opt ->
                                val realIdx = rowIdx * 2 + colIdx
                                McqOptionButton(
                                    opt = opt,
                                    isPicked = msg.pickedIndex == realIdx,
                                    revealCorrect = msg.pickedIndex != null && opt.isCorrect,
                                    disabled = msg.disabled,
                                    isWide = true,
                                    tag = "mcq_option_${opt.letter}",
                                    modifier = Modifier.weight(1f),
                                    onClick = { onPickOption(realIdx) }
                                )
                            }
                            if (rowOpts.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    msg.options.forEachIndexed { idx, opt ->
                        McqOptionButton(
                            opt = opt,
                            isPicked = msg.pickedIndex == idx,
                            revealCorrect = msg.pickedIndex != null && opt.isCorrect,
                            disabled = msg.disabled,
                            isWide = false,
                            tag = "mcq_option_${opt.letter}",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onPickOption(idx) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun McqOptionButton(
    opt: ChatMessage.McqOption,
    isPicked: Boolean,
    revealCorrect: Boolean,
    disabled: Boolean,
    isWide: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val (bg, border, fg) = when {
        revealCorrect -> Triple(HskColors.CorrectBg, HskColors.MasteredGreen, HskColors.CorrectText)
        isPicked && !opt.isCorrect -> Triple(HskColors.WrongBg, HskColors.WrongText, HskColors.WrongText)
        else -> Triple(HskColors.PanelBg, HskColors.BorderStrong, HskColors.TextPrimary)
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, border),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = !disabled, onClick = onClick)
            .testTag(tag)
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = opt.label,
                color = fg,
                fontSize = if (isWide) 15.5.sp else 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 20.sp
            )
        }
    }
}

private fun spansToAnnotated(spans: List<FeedbackSpan>) = buildAnnotatedString {
    spans.forEach { s ->
        if (s.bold) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(s.text) }
        } else {
            append(s.text)
        }
    }
}
