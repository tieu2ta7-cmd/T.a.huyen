package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppTab
import com.example.ui.HskViewModel
import com.example.ui.components.AddItemDialog
import com.example.ui.components.EditItemDialog
import com.example.ui.components.QuizPanel
import com.example.ui.components.ReviewPanel
import com.example.ui.components.TopChrome
import com.example.ui.theme.HskColors
import com.example.ui.theme.HskDanhMayTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(HskColors.Primary.toArgb()),
            navigationBarStyle = SystemBarStyle.light(
                HskColors.PanelBg.toArgb(),
                HskColors.PanelBg.toArgb()
            )
        )
        setContent {
            HskDanhMayTheme {
                HskApp()
            }
        }
    }
}

@Composable
private fun HskApp(viewModel: HskViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = state.activeTab == AppTab.REVIEW) {
        viewModel.switchTab(AppTab.QUIZ)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(HskColors.AppBg),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 700.dp

        Surface(
            color = HskColors.CardBg,
            shadowElevation = if (isWide) 6.dp else 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1024.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopChrome(
                    state = state,
                    isWide = isWide,
                    onSelectLevel = viewModel::switchLevel,
                    onReset = viewModel::resetAll,
                    onSelectTab = viewModel::switchTab
                )

                Box(modifier = Modifier.weight(1f)) {
                    if (state.activeTab == AppTab.QUIZ) {
                        QuizPanel(
                            state = state,
                            isWide = isWide,
                            onSelectLesson = viewModel::selectLesson,
                            onSelectMode = viewModel::setMode,
                            onSelectVocabSubMode = viewModel::setVocabSubMode,
                            onSelectMcqDir = viewModel::setMcqDir,
                            onOpenAdd = viewModel::openAddModal,
                            onOpenEdit = viewModel::openEditModal,
                            onTypingInputChanged = viewModel::updateTypingInput,
                            onSubmitTyping = viewModel::submitTypingAnswer,
                            onSelectMcqOption = viewModel::selectMcqOption
                        )
                    } else {
                        ReviewPanel(
                            state = state,
                            isWide = isWide,
                            reviewItemKey = viewModel::reviewItemKey,
                            onSelectLesson = viewModel::selectReviewLesson,
                            onSelectMode = viewModel::selectReviewMode,
                            onToggleReveal = viewModel::toggleReviewReveal,
                            onMarkMastered = viewModel::markReviewMastered
                        )
                    }
                }
            }
        }
    }

    if (state.addModal.isOpen && state.currentLesson != null) {
        AddItemDialog(
            lesson = state.currentLesson!!,
            modal = state.addModal,
            onDismiss = viewModel::closeAddModal,
            onSelectType = viewModel::setAddType,
            onViChange = viewModel::onAddViChanged,
            onZhChange = viewModel::onAddZhChanged,
            onPyChange = viewModel::onAddPyChanged,
            onSave = viewModel::saveCustomItem
        )
    }

    if (state.editModal.isOpen && state.currentLesson != null) {
        EditItemDialog(
            lesson = state.currentLesson!!,
            modal = state.editModal,
            onDismiss = viewModel::closeEditModal,
            onSelectType = viewModel::setEditType,
            onSelectLang = viewModel::setEditLang,
            onSelectItem = viewModel::selectEditItem,
            onViChange = viewModel::onEditViChanged,
            onZhChange = viewModel::onEditZhChanged,
            onPyChange = viewModel::onEditPyChanged,
            onTranslateVi = viewModel::translateEditVi,
            onTranslateZh = viewModel::translateEditZh,
            onSave = viewModel::saveEditItem
        )
    }
}
