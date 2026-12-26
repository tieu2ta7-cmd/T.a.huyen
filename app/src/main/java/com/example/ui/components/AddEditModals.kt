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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.AddModalState
import com.example.model.BadgeTone
import com.example.model.EditLang
import com.example.model.EditModalState
import com.example.model.QuizMode
import com.example.model.TranslateBadge
import com.example.ui.theme.HskColors

@Composable
fun AddItemDialog(
    lesson: String,
    modal: AddModalState,
    onDismiss: () -> Unit,
    onSelectType: (QuizMode) -> Unit,
    onViChange: (String) -> Unit,
    onZhChange: (String) -> Unit,
    onPyChange: (String) -> Unit,
    onSave: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = HskColors.CardBg,
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModalHeader(title = "Bổ sung — $lesson", onClose = onDismiss)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModalTogglePill(
                        text = stringResource(R.string.add_type_words),
                        active = modal.type == QuizMode.WORDS,
                        tag = "add_type_words_button",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectType(QuizMode.WORDS) }
                    )
                    ModalTogglePill(
                        text = stringResource(R.string.add_type_sentences),
                        active = modal.type == QuizMode.SENTENCES,
                        tag = "add_type_sentences_button",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectType(QuizMode.SENTENCES) }
                    )
                }

                ModalInputField(
                    label = stringResource(R.string.label_vietnamese),
                    badge = modal.viStatus,
                    value = modal.viInput,
                    placeholder = if (modal.type == QuizMode.WORDS) "Nhập nghĩa tiếng Việt..." else "Nhập câu tiếng Việt...",
                    textColor = HskColors.TextPrimary,
                    fontWeight = FontWeight.Normal,
                    tag = "add_vi_input",
                    onValueChange = onViChange,
                    onDone = onSave
                )

                ModalInputField(
                    label = stringResource(R.string.label_chinese),
                    badge = modal.zhStatus,
                    value = modal.zhInput,
                    placeholder = if (modal.type == QuizMode.WORDS) "Nhập từ tiếng Trung..." else "Nhập câu tiếng Trung...",
                    textColor = HskColors.ChineseBlue,
                    fontWeight = FontWeight.SemiBold,
                    tag = "add_zh_input",
                    onValueChange = onZhChange,
                    onDone = onSave
                )

                ModalInputField(
                    label = stringResource(R.string.label_pinyin),
                    badge = modal.pyStatus,
                    helperSuffix = stringResource(R.string.pinyin_hint_note),
                    value = modal.pyInput,
                    placeholder = "Pinyin sẽ tự cập nhật khi gõ tiếng Trung...",
                    textColor = HskColors.TextPrimary,
                    fontWeight = FontWeight.Normal,
                    tag = "add_py_input",
                    onValueChange = onPyChange,
                    onDone = onSave
                )

                if (modal.feedbackText.isNotEmpty()) {
                    Text(
                        text = modal.feedbackText,
                        color = if (modal.feedbackError) HskColors.MiniCountText else HskColors.MasteredGreen,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModalActionButton(
                        text = stringResource(R.string.btn_close),
                        bg = HskColors.Border,
                        fg = HskColors.TextPrimary,
                        enabled = true,
                        tag = "add_cancel_button",
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss
                    )
                    ModalActionButton(
                        text = stringResource(R.string.btn_add_save),
                        bg = HskColors.AccentTeal,
                        fg = Color.White,
                        enabled = true,
                        tag = "add_save_button",
                        modifier = Modifier.weight(1f),
                        onClick = onSave
                    )
                }
            }
        }
    }
}

@Composable
fun EditItemDialog(
    lesson: String,
    modal: EditModalState,
    onDismiss: () -> Unit,
    onSelectType: (QuizMode) -> Unit,
    onSelectLang: (EditLang) -> Unit,
    onSelectItem: (Int) -> Unit,
    onViChange: (String) -> Unit,
    onZhChange: (String) -> Unit,
    onPyChange: (String) -> Unit,
    onTranslateVi: () -> Unit,
    onTranslateZh: () -> Unit,
    onSave: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = HskColors.CardBg,
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                ModalHeader(title = "Chỉnh sửa — $lesson", onClose = onDismiss)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModalTogglePill(
                        text = stringResource(R.string.mode_words),
                        active = modal.type == QuizMode.WORDS,
                        tag = "edit_type_words_button",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectType(QuizMode.WORDS) }
                    )
                    ModalTogglePill(
                        text = stringResource(R.string.mode_sentences),
                        active = modal.type == QuizMode.SENTENCES,
                        tag = "edit_type_sentences_button",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectType(QuizMode.SENTENCES) }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModalTogglePill(
                        text = stringResource(R.string.edit_lang_vi),
                        active = modal.lang == EditLang.VI,
                        tag = "edit_lang_vi_button",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectLang(EditLang.VI) }
                    )
                    ModalTogglePill(
                        text = stringResource(R.string.edit_lang_zh),
                        active = modal.lang == EditLang.ZH,
                        tag = "edit_lang_zh_button",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectLang(EditLang.ZH) }
                    )
                }

                val unitLabel = if (modal.type == QuizMode.WORDS) "từ vựng" else "câu dịch"
                val hint = if (modal.lang == EditLang.VI) {
                    "Chọn $unitLabel tiếng Trung để sửa nghĩa tiếng Việt:"
                } else {
                    "Chọn $unitLabel để sửa lại tiếng Trung và Pinyin:"
                }
                Text(text = hint, color = HskColors.TextMuted, fontSize = 12.sp)

                Surface(
                    color = HskColors.PanelBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HskColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 230.dp)
                ) {
                    if (modal.items.isEmpty()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Chưa có mục nào trong phần này.",
                                color = HskColors.TextMuted,
                                fontSize = 12.5.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(modal.items) { idx, item ->
                                val selected = modal.selectedIndex == idx
                                Surface(
                                    color = if (selected) HskColors.EditBg else HskColors.CardBg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) HskColors.EditBorder else HskColors.BorderStrong
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectItem(idx) }
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                        val main = if (modal.lang == EditLang.VI) {
                                            "${idx + 1}. ${item.zh}"
                                        } else {
                                            "${idx + 1}. ${item.vi}"
                                        }
                                        val sub = if (modal.lang == EditLang.VI) {
                                            "${item.py} • Hiện tại: ${item.vi}"
                                        } else {
                                            "Hiện tại: ${item.zh} (${item.py})"
                                        }
                                        Text(
                                            text = main,
                                            color = if (selected) HskColors.EditBlue else HskColors.ChineseBlue,
                                            fontSize = 14.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = sub,
                                            color = HskColors.TextMuted,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (modal.selectedIndex >= 0) {
                    HorizontalDivider(color = HskColors.BorderStrong, thickness = 1.dp)
                    if (modal.lang == EditLang.VI) {
                        ModalInputField(
                            label = "Nghĩa/câu tiếng Việt mới",
                            badge = modal.viStatus,
                            actionLabel = stringResource(R.string.btn_translate_from_zh),
                            actionEnabled = !modal.isTranslatingVi,
                            onActionClick = onTranslateVi,
                            value = modal.viInput,
                            placeholder = "Nhập lại nghĩa/câu tiếng Việt...",
                            textColor = HskColors.TextPrimary,
                            fontWeight = FontWeight.Normal,
                            tag = "edit_vi_input",
                            onValueChange = onViChange,
                            onDone = onSave
                        )
                    } else {
                        ModalInputField(
                            label = "Tiếng Trung mới",
                            badge = modal.zhStatus,
                            actionLabel = stringResource(R.string.btn_translate_from_vi),
                            actionEnabled = !modal.isTranslatingZh,
                            onActionClick = onTranslateZh,
                            value = modal.zhInput,
                            placeholder = "Nhập lại chữ Hán...",
                            textColor = HskColors.ChineseBlue,
                            fontWeight = FontWeight.SemiBold,
                            tag = "edit_zh_input",
                            onValueChange = onZhChange,
                            onDone = onSave
                        )
                        ModalInputField(
                            label = stringResource(R.string.label_pinyin),
                            badge = modal.pyStatus,
                            helperSuffix = stringResource(R.string.pinyin_hint_note),
                            value = modal.pyInput,
                            placeholder = "Nhập lại phiên âm Pinyin...",
                            textColor = HskColors.TextPrimary,
                            fontWeight = FontWeight.Normal,
                            tag = "edit_py_input",
                            onValueChange = onPyChange,
                            onDone = onSave
                        )
                    }
                }

                if (modal.feedbackText.isNotEmpty()) {
                    Text(
                        text = modal.feedbackText,
                        color = if (modal.feedbackError) HskColors.MiniCountText else HskColors.MasteredGreen,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModalActionButton(
                        text = stringResource(R.string.btn_close),
                        bg = HskColors.Border,
                        fg = HskColors.TextPrimary,
                        enabled = true,
                        tag = "edit_cancel_button",
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss
                    )
                    ModalActionButton(
                        text = stringResource(R.string.btn_update),
                        bg = HskColors.AccentTeal,
                        fg = Color.White,
                        enabled = modal.selectedIndex >= 0,
                        tag = "edit_save_button",
                        modifier = Modifier.weight(1f),
                        onClick = onSave
                    )
                }
            }
        }
    }
}

@Composable
private fun ModalHeader(title: String, onClose: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = HskColors.Primary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onClose)
                .testTag("modal_close_button"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = HskColors.Border,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "×",
                        color = HskColors.TextSecondary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ModalTogglePill(
    text: String,
    active: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) HskColors.Primary else HskColors.PanelBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, if (active) HskColors.Primary else HskColors.BorderStrong),
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
            Text(
                text = text,
                color = if (active) Color.White else HskColors.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ModalInputField(
    label: String,
    badge: TranslateBadge,
    value: String,
    placeholder: String,
    textColor: Color,
    fontWeight: FontWeight,
    tag: String,
    helperSuffix: String? = null,
    actionLabel: String? = null,
    actionEnabled: Boolean = true,
    onActionClick: (() -> Unit)? = null,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = label,
                    color = HskColors.TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(5.dp))
                StatusBadgePill(badge)
                if (helperSuffix != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = helperSuffix,
                        color = HskColors.TextMuted,
                        fontSize = 10.5.sp,
                        maxLines = 1
                    )
                }
            }
            if (actionLabel != null && onActionClick != null) {
                Surface(
                    color = HskColors.AccentTealBg,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, HskColors.AccentTeal),
                    modifier = Modifier
                        .alpha(if (actionEnabled) 1f else 0.55f)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(enabled = actionEnabled, onClick = onActionClick)
                ) {
                    Text(
                        text = actionLabel,
                        color = HskColors.AccentTeal,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
        Surface(
            color = HskColors.PanelBg,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.5.dp, HskColors.BorderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = HskColors.TextMuted,
                        fontSize = 15.sp
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = textColor,
                        fontSize = 16.sp,
                        fontWeight = fontWeight
                    ),
                    cursorBrush = SolidColor(HskColors.Primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onDone() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(tag)
                )
            }
        }
    }
}

@Composable
private fun StatusBadgePill(badge: TranslateBadge) {
    val (bg, fg) = when (badge.tone) {
        BadgeTone.ONLINE -> HskColors.AccentTealBadgeBg to HskColors.AccentTeal
        BadgeTone.OFFLINE -> HskColors.Border to HskColors.TextSubtle
        BadgeTone.LOADING -> HskColors.WarnBg to HskColors.Warn
    }
    Box(
        modifier = Modifier
            .background(bg, RoundedCornerShape(999.dp))
            .padding(horizontal = 6.dp, vertical = 1.dp)
    ) {
        Text(
            text = badge.text,
            color = fg,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun ModalActionButton(
    text: String,
    bg: Color,
    fg: Color,
    enabled: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(
                text = text,
                color = fg,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
