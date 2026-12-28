package com.familyboard.tv.ui.onboarding

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familyboard.tv.R
import com.familyboard.tv.data.DatabaseKind
import com.familyboard.tv.data.idIn
import com.familyboard.tv.ui.OverlayButton
import com.familyboard.tv.ui.theme.FocusCyan

@Composable
private fun DatabaseKind.rowLabelRes(): Int = when (this) {
    DatabaseKind.CALENDAR -> R.string.onboarding_kind_calendar
    DatabaseKind.TODOS -> R.string.onboarding_kind_todos
    DatabaseKind.SHOPPING -> R.string.onboarding_kind_shopping
    DatabaseKind.MOVIES -> R.string.onboarding_kind_movies
    DatabaseKind.SHOWS -> R.string.onboarding_kind_shows
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun NotionOnboardingOverlay(
    state: OnboardingUiState,
    isDarkMode: Boolean,
    onSetToken: (String) -> Unit,
    onConnect: () -> Unit,
    onRetry: () -> Unit,
    onSelect: (DatabaseKind, String) -> Unit,
    onSelectPage: (String) -> Unit,
    onFinish: () -> Unit
) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val errorColor = if (isDarkMode) Color(0xFFFCA5A5) else Color(0xFFDC2626)
    val keyboard = LocalSoftwareKeyboardController.current

    val tokenRequester = remember { FocusRequester() }
    val actionRequester = remember { FocusRequester() }
    val rowRequesters = remember { DatabaseKind.entries.associateWith { FocusRequester() } }
    val pageRequester = remember { FocusRequester() }
    var focusPoint by remember { mutableStateOf(0) }
    var tokenFieldFocused by remember { mutableStateOf(false) }
    var focusedKind by remember { mutableStateOf<DatabaseKind?>(null) }
    var pageFocused by remember { mutableStateOf(false) }
    var actionFocused by remember { mutableStateOf(false) }

    val showPage = state.unmappedKinds.isNotEmpty()
    val focusCount = when {
        state.step == OnboardingStep.TOKEN -> 2
        state.discovering || state.failed -> 1
        else -> 5 + (if (showPage) 1 else 0) + 1
    }
    val lastPoint = focusCount - 1

    fun request(index: Int) {
        when {
            state.step == OnboardingStep.TOKEN -> when (index) {
                0 -> tokenRequester.requestFocus()
                else -> actionRequester.requestFocus()
            }
            state.discovering || state.failed -> actionRequester.requestFocus()
            index < 5 -> rowRequesters.getValue(DatabaseKind.entries[index]).requestFocus()
            showPage && index == 5 -> pageRequester.requestFocus()
            else -> actionRequester.requestFocus()
        }
    }

    fun cycleKind(kind: DatabaseKind, delta: Int) {
        val options = state.databases.map { it.id } + ""
        val size = options.size
        val start = options.indexOf(kind.idIn(state.selections))
        val next = if (start < 0) (if (delta > 0) 0 else size - 1) else ((start + delta) % size + size) % size
        onSelect(kind, options[next])
    }

    fun cyclePage(delta: Int) {
        val options = state.pages.map { it.id } + ""
        val size = options.size
        val start = options.indexOf(state.pageId)
        val next = if (start < 0) (if (delta > 0) 0 else size - 1) else ((start + delta) % size + size) % size
        onSelectPage(options[next])
    }

    fun cycleAt(index: Int, delta: Int) {
        when {
            state.step == OnboardingStep.TOKEN -> Unit
            state.discovering || state.failed -> Unit
            index < 5 -> cycleKind(DatabaseKind.entries[index], delta)
            showPage && index == 5 -> cyclePage(delta)
            else -> Unit
        }
    }

    fun activateAt(index: Int) {
        when {
            state.step == OnboardingStep.TOKEN -> if (index == 1) onConnect()
            state.discovering || state.failed -> onRetry()
            index == lastPoint -> onFinish()
            else -> Unit
        }
    }

    LaunchedEffect(state.step) {
        focusPoint = 0
        request(0)
        if (state.step == OnboardingStep.TOKEN) keyboard?.show() else keyboard?.hide()
    }

    val primaryLabel = stringResource(
        when {
            state.discovering -> R.string.onboarding_discovering
            state.failed -> R.string.onboarding_retry
            state.step == OnboardingStep.TOKEN -> R.string.onboarding_connect
            state.creating -> R.string.onboarding_creating
            showPage && state.pageId.isNotBlank() -> R.string.onboarding_create_bases
            else -> R.string.onboarding_continue
        }
    )
    val primaryAction: () -> Unit = when {
        state.failed -> onRetry
        state.step == OnboardingStep.TOKEN -> onConnect
        else -> onFinish
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .onPreviewKeyEvent { event ->
                val native = event.nativeKeyEvent
                if (native.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                when (native.keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP ->
                        if (focusPoint > 0) {
                            focusPoint--
                            request(focusPoint)
                        }
                    KeyEvent.KEYCODE_DPAD_DOWN ->
                        if (focusPoint < lastPoint) {
                            focusPoint++
                            request(focusPoint)
                        }
                    KeyEvent.KEYCODE_DPAD_LEFT -> cycleAt(focusPoint, -1)
                    KeyEvent.KEYCODE_DPAD_RIGHT -> cycleAt(focusPoint, 1)
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> activateAt(focusPoint)
                    else -> return@onPreviewKeyEvent false
                }
                true
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .padding(top = 20.dp)
                .fillMaxWidth(0.72f)
                .clip(RoundedCornerShape(24.dp))
                .background(if (isDarkMode) Color(0xFF1E293B) else Color.White)
                .border(1.5.dp, FocusCyan, RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Text(
                text = if (state.step == OnboardingStep.TOKEN)
                    stringResource(R.string.onboarding_title)
                else
                    stringResource(R.string.onboarding_mapping_title),
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            Text(
                text = if (state.step == OnboardingStep.TOKEN)
                    stringResource(R.string.onboarding_intro)
                else
                    stringResource(R.string.onboarding_mapping_help),
                fontSize = 12.sp,
                color = subtextColor
            )
            if (state.step == OnboardingStep.MAPPING && state.hasSavedToken) {
                Text(
                    text = stringResource(R.string.onboarding_saved_token_note),
                    fontSize = 12.sp,
                    color = FocusCyan,
                    fontWeight = FontWeight.Medium
                )
            }

            when {
                state.discovering -> Text(
                    text = stringResource(R.string.onboarding_discovering),
                    fontSize = 16.sp,
                    color = subtextColor
                )
                state.failed -> Text(
                    text = stringResource(R.string.onboarding_error),
                    fontSize = 15.sp,
                    color = errorColor
                )
                state.step == OnboardingStep.TOKEN -> TokenField(
                    token = state.token,
                    focused = tokenFieldFocused,
                    isDarkMode = isDarkMode,
                    titleColor = titleColor,
                    subtextColor = subtextColor,
                    tokenRequester = tokenRequester,
                    onSetToken = onSetToken,
                    onFieldFocusChanged = { focused ->
                        tokenFieldFocused = focused
                        if (focused) focusPoint = 0
                        if (!focused) keyboard?.hide()
                    }
                )
                else -> MappingRows(
                    state = state,
                    isDarkMode = isDarkMode,
                    titleColor = titleColor,
                    subtextColor = subtextColor,
                    showPage = showPage,
                    rowRequesters = rowRequesters,
                    pageRequester = pageRequester,
                    focusedKind = focusedKind,
                    pageFocused = pageFocused,
                    onRowFocus = { kind, index ->
                        focusedKind = kind
                        focusPoint = index
                    },
                    onRowBlur = { kind -> if (focusedKind == kind) focusedKind = null },
                    onPageFocus = {
                        pageFocused = true
                        focusPoint = 5
                    },
                    onPageBlur = { pageFocused = false }
                )
            }

            if (state.createFailed) {
                Text(
                    text = stringResource(R.string.onboarding_create_error),
                    fontSize = 13.sp,
                    color = errorColor
                )
            }

            OverlayButton(
                label = primaryLabel,
                focused = actionFocused,
                isDarkMode = isDarkMode,
                onClick = primaryAction,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 4.dp)
                    .focusRequester(actionRequester)
                    .onFocusChanged {
                        actionFocused = it.isFocused
                        if (it.isFocused) focusPoint = lastPoint
                    }
            )
        }
    }
}

@Composable
private fun TokenField(
    token: String,
    focused: Boolean,
    isDarkMode: Boolean,
    titleColor: Color,
    subtextColor: Color,
    tokenRequester: FocusRequester,
    onSetToken: (String) -> Unit,
    onFieldFocusChanged: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.settings_notion_token),
            fontSize = 12.sp,
            color = subtextColor,
            fontWeight = FontWeight.Medium
        )
        BasicTextField(
            value = token,
            onValueChange = onSetToken,
            singleLine = true,
            textStyle = TextStyle(color = titleColor, fontSize = 18.sp),
            cursorBrush = SolidColor(FocusCyan),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(tokenRequester)
                .onFocusChanged { onFieldFocusChanged(it.isFocused) }
                .clip(RoundedCornerShape(12.dp))
                .background(if (isDarkMode) Color(0x22FFFFFF) else Color(0x0F000000))
                .border(
                    width = if (focused) 2.5.dp else 1.dp,
                    color = if (focused) FocusCyan else subtextColor,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            decorationBox = { inner ->
                Box {
                    if (token.isEmpty()) {
                        Text(
                            text = stringResource(R.string.onboarding_token_hint),
                            fontSize = 18.sp,
                            color = subtextColor
                        )
                    }
                    inner()
                }
            }
        )
    }
}

@Composable
private fun MappingRows(
    state: OnboardingUiState,
    isDarkMode: Boolean,
    titleColor: Color,
    subtextColor: Color,
    showPage: Boolean,
    rowRequesters: Map<DatabaseKind, FocusRequester>,
    pageRequester: FocusRequester,
    focusedKind: DatabaseKind?,
    pageFocused: Boolean,
    onRowFocus: (DatabaseKind, Int) -> Unit,
    onRowBlur: (DatabaseKind) -> Unit,
    onPageFocus: () -> Unit,
    onPageBlur: () -> Unit
) {
    val unassignedLabel = stringResource(R.string.onboarding_unassigned)
    val createLabel = stringResource(R.string.onboarding_create_entry)
    DatabaseKind.entries.forEachIndexed { index, kind ->
        val selectedId = kind.idIn(state.selections)
        val valueLabel = when {
            selectedId.isBlank() ->
                if (state.pageId.isBlank()) unassignedLabel else createLabel
            else -> state.databases.firstOrNull { it.id == selectedId }?.name ?: selectedId
        }
        val chipFocused = focusedKind == kind
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(kind.rowLabelRes()),
                fontSize = 14.sp,
                color = if (chipFocused) titleColor else subtextColor,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.width(110.dp)
            )
            ValueChip(
                label = valueLabel,
                focused = chipFocused,
                isDarkMode = isDarkMode,
                titleColor = titleColor,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(rowRequesters.getValue(kind))
                    .onFocusChanged {
                        if (it.isFocused) onRowFocus(kind, index) else onRowBlur(kind)
                    }
            )
        }
    }
    if (showPage) {
        val pageValue = when {
            state.pageId.isBlank() -> stringResource(R.string.onboarding_no_page)
            else -> state.pages.firstOrNull { it.id == state.pageId }?.name ?: state.pageId
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                    .padding(top = 4.dp)
        ) {
            Text(
                text = stringResource(R.string.onboarding_page_label),
                fontSize = 14.sp,
                color = if (pageFocused) titleColor else subtextColor,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.width(110.dp)
            )
            ValueChip(
                label = pageValue,
                focused = pageFocused,
                isDarkMode = isDarkMode,
                titleColor = titleColor,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(pageRequester)
                    .onFocusChanged { if (it.isFocused) onPageFocus() else onPageBlur() }
            )
        }
        Text(
            text = stringResource(R.string.onboarding_create_help),
            fontSize = 11.sp,
            color = subtextColor
        )
    }
}

@Composable
private fun ValueChip(
    label: String,
    focused: Boolean,
    isDarkMode: Boolean,
    titleColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (focused) FocusCyan
                else if (isDarkMode) Color(0x22FFFFFF) else Color(0x12000000)
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) FocusCyan else if (isDarkMode) Color(0x44FFFFFF) else Color(0x22000000),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
            color = if (focused) Color.Black else titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}