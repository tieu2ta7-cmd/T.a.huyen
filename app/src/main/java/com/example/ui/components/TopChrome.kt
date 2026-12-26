package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppTab
import com.example.model.HskLevel
import com.example.model.HskUiState
import com.example.ui.theme.HskColors

@Composable
fun TopChrome(
    state: HskUiState,
    isWide: Boolean,
    onSelectLevel: (HskLevel) -> Unit,
    onReset: () -> Unit,
    onSelectTab: (AppTab) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(HskColors.Primary)
                .statusBarsPadding()
                .padding(
                    horizontal = if (isWide) 20.dp else 12.dp,
                    vertical = if (isWide) 14.dp else 10.dp
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = state.currentLevel.title,
                color = Color.White,
                fontSize = if (isWide) 20.sp else 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = stringResource(R.string.stats_format, state.correctCount, state.wrongCount),
                    color = Color.White,
                    fontSize = if (isWide) 13.5.sp else 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.padding(
                        horizontal = if (isWide) 12.dp else 8.dp,
                        vertical = if (isWide) 6.dp else 4.dp
                    )
                )
            }
        }

        // Level bar (HSK1 / HSK2)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(HskColors.PrimaryDark)
                .padding(
                    horizontal = if (isWide) 20.dp else 10.dp,
                    vertical = if (isWide) 8.dp else 6.dp
                ),
            horizontalArrangement = Arrangement.spacedBy(if (isWide) 10.dp else 6.dp)
        ) {
            LevelButton(
                label = stringResource(R.string.level_hsk1),
                badgeCount = state.hsk1ReviewTotal,
                selected = state.currentLevel == HskLevel.HSK1,
                isWide = isWide,
                tag = "level_hsk1_button",
                modifier = Modifier.weight(1f),
                onClick = { onSelectLevel(HskLevel.HSK1) }
            )
            LevelButton(
                label = stringResource(R.string.level_hsk2),
                badgeCount = state.hsk2ReviewTotal,
                selected = state.currentLevel == HskLevel.HSK2,
                isWide = isWide,
                tag = "level_hsk2_button",
                modifier = Modifier.weight(1f),
                onClick = { onSelectLevel(HskLevel.HSK2) }
            )
        }

        // Tab bar (Bắt đầu lại | Kiểm tra | Ôn tập)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(HskColors.Border)
                .padding(
                    horizontal = if (isWide) 20.dp else 6.dp,
                    vertical = if (isWide) 6.dp else 4.dp
                ),
            horizontalArrangement = Arrangement.spacedBy(if (isWide) 8.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = HskColors.CardBg,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, HskColors.BorderStrong),
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onReset)
                    .testTag("reset_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = if (isWide) 14.dp else 9.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.tab_reset),
                        color = HskColors.TextSubtle,
                        fontSize = if (isWide) 12.5.sp else 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            TabPill(
                label = stringResource(R.string.tab_quiz),
                badgeCount = null,
                selected = state.activeTab == AppTab.QUIZ && !state.requiresQuizTabClick,
                isWide = isWide,
                tag = "tab_quiz_button",
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(AppTab.QUIZ) }
            )

            TabPill(
                label = stringResource(R.string.tab_review),
                badgeCount = state.currentLevelReviewTotal,
                selected = state.activeTab == AppTab.REVIEW && !state.requiresQuizTabClick,
                isWide = isWide,
                tag = "tab_review_button",
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(AppTab.REVIEW) }
            )
        }
    }
}

@Composable
private fun LevelButton(
    label: String,
    badgeCount: Int,
    selected: Boolean,
    isWide: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) Color.White else Color.White.copy(alpha = 0.1f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.28f)
        ),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (isWide) 14.dp else 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                color = if (selected) HskColors.Primary else HskColors.Border,
                fontSize = if (isWide) 14.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(6.dp))
            val badgeBg = when {
                badgeCount > 0 -> HskColors.BadgeRed
                selected -> HskColors.BadgeZero
                else -> HskColors.BadgeZero.copy(alpha = 0.45f)
            }
            Box(
                modifier = Modifier
                    .widthIn(min = 19.dp)
                    .background(badgeBg, RoundedCornerShape(999.dp))
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeCount.toString(),
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun TabPill(
    label: String,
    badgeCount: Int?,
    selected: Boolean,
    isWide: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) Color.White else Color.Transparent,
        shape = RoundedCornerShape(8.dp),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                color = if (selected) HskColors.Primary else HskColors.TextSecondary,
                fontSize = if (isWide) 13.5.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            if (badgeCount != null) {
                Spacer(modifier = Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .widthIn(min = 20.dp)
                        .background(
                            if (badgeCount > 0) HskColors.BadgeRed else HskColors.BadgeZero,
                            RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeCount.toString(),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
