package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.HskUiState
import com.example.model.QuizMode
import com.example.model.ReviewItem
import com.example.ui.theme.HskColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewPanel(
    state: HskUiState,
    isWide: Boolean,
    reviewItemKey: (ReviewItem) -> String,
    onSelectLesson: (String) -> Unit,
    onSelectMode: (QuizMode) -> Unit,
    onToggleReveal: (ReviewItem) -> Unit,
    onMarkMastered: (ReviewItem) -> Unit
) {
    val activeLesson = state.currentReviewLesson
    val wCount = activeLesson?.let { state.lessonWordsReviewCounts[it] ?: 0 } ?: 0
    val sCount = activeLesson?.let { state.lessonSentencesReviewCounts[it] ?: 0 } ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HskColors.PanelBg)
    ) {
        // Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HskColors.PanelBg)
                .padding(vertical = if (isWide) 10.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(if (isWide) 8.dp else 5.dp)
        ) {
            if (isWide) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.lessonNames.forEach { name ->
                        ReviewLessonPill(name, state, isWide, onSelectLesson)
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
                        ReviewLessonPill(name, state, isWide, onSelectLesson)
                    }
                }
            }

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
                    fontWeight = FontWeight.Bold
                )
                ReviewModeButton(
                    text = if (wCount > 0) "Từ vựng ($wCount)" else "Từ vựng",
                    active = state.currentReviewMode == QuizMode.WORDS,
                    isWide = isWide,
                    tag = "review_mode_words_button",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectMode(QuizMode.WORDS) }
                )
                ReviewModeButton(
                    text = if (sCount > 0) "Dịch câu ($sCount)" else "Dịch câu",
                    active = state.currentReviewMode == QuizMode.SENTENCES,
                    isWide = isWide,
                    tag = "review_mode_sentences_button",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectMode(QuizMode.SENTENCES) }
                )
            }
        }

        HorizontalDivider(color = HskColors.Border, thickness = 1.dp)

        // Review cards
        val items = state.reviewItemsForCurrent
        val modeText = if (state.currentReviewMode == QuizMode.SENTENCES) "Dịch câu" else "Từ vựng"
        val unitText = if (state.currentReviewMode == QuizMode.SENTENCES) "câu" else "từ"

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(HskColors.PanelBg)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                horizontal = if (isWide) 24.dp else 12.dp,
                vertical = if (isWide) 18.dp else 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (isWide) 12.dp else 10.dp)
        ) {
            if (activeLesson == null) {
                item {
                    EmptyReviewCard(stringResource(R.string.review_empty_no_lesson))
                }
            } else if (items.isEmpty()) {
                item {
                    EmptyReviewCard("Bạn chưa có $unitText nào cần ôn tập ở phần $modeText của $activeLesson!")
                }
            } else if (isWide) {
                val rows = items.chunked(2)
                items(rows) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { item ->
                            ReviewCard(
                                lesson = activeLesson,
                                modeText = modeText,
                                item = item,
                                revealed = reviewItemKey(item) in state.revealedReviewKeys,
                                isWide = true,
                                modifier = Modifier.weight(1f),
                                onToggleReveal = { onToggleReveal(item) },
                                onMarkMastered = { onMarkMastered(item) }
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(items, key = { reviewItemKey(it) }) { item ->
                    ReviewCard(
                        lesson = activeLesson,
                        modeText = modeText,
                        item = item,
                        revealed = reviewItemKey(item) in state.revealedReviewKeys,
                        isWide = false,
                        modifier = Modifier.fillMaxWidth(),
                        onToggleReveal = { onToggleReveal(item) },
                        onMarkMastered = { onMarkMastered(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewLessonPill(
    name: String,
    state: HskUiState,
    isWide: Boolean,
    onSelectLesson: (String) -> Unit
) {
    val active = state.currentReviewLesson == name
    val count = state.lessonReviewCounts[name] ?: 0
    Surface(
        color = if (active) HskColors.Primary else HskColors.CardBg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, if (active) HskColors.Primary else HskColors.BorderStrong),
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable { onSelectLesson(name) }
            .testTag("review_lesson_${name.replace(" ", "_")}")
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
                color = if (active) Color.White else HskColors.TextPrimary,
                fontSize = if (isWide) 12.5.sp else 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (count > 0) {
                Box(
                    modifier = Modifier
                        .background(
                            if (active) Color.White.copy(alpha = 0.28f) else HskColors.MiniCountBg,
                            RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = count.toString(),
                        color = if (active) Color.White else HskColors.MiniCountText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewModeButton(
    text: String,
    active: Boolean,
    isWide: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) HskColors.AccentTeal else HskColors.CardBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.5.dp, if (active) HskColors.AccentTeal else HskColors.BorderStrong),
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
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
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EmptyReviewCard(text: String) {
    Surface(
        color = HskColors.CardBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, HskColors.BorderStrong),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            color = HskColors.TextMuted,
            fontSize = 14.5.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 34.dp)
        )
    }
}

@Composable
private fun ReviewCard(
    lesson: String,
    modeText: String,
    item: ReviewItem,
    revealed: Boolean,
    isWide: Boolean,
    modifier: Modifier = Modifier,
    onToggleReveal: () -> Unit,
    onMarkMastered: () -> Unit
) {
    Surface(
        color = HskColors.CardBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HskColors.Border),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "$lesson • $modeText",
                color = HskColors.TextMuted,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = item.vi,
                color = HskColors.Primary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 24.sp
            )

            AnimatedVisibility(visible = revealed) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(top = 10.dp)
                        .background(HskColors.EditBg, RoundedCornerShape(8.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(HskColors.Primary, RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                    )
                    Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)) {
                        Text(
                            text = item.zh,
                            color = HskColors.TextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = item.py,
                            color = HskColors.TextSubtle,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = HskColors.Border,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleReveal)
                        .testTag("review_reveal_button")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = if (revealed) stringResource(R.string.btn_hide) else stringResource(R.string.btn_reveal),
                            color = HskColors.TextPrimary,
                            fontSize = if (isWide) 12.5.sp else 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    color = HskColors.MasteredGreen,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onMarkMastered)
                        .testTag("review_mastered_button")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = stringResource(R.string.btn_mastered),
                            color = Color.White,
                            fontSize = if (isWide) 12.5.sp else 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
