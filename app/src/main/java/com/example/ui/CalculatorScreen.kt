package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AngleMode
import com.example.domain.CalcErrorReason
import com.example.domain.CalculatorEngine
import com.example.domain.HistoryItemUi
import com.example.domain.ThemeMode
import com.example.domain.UiState
import com.example.ui.components.AccountBottomSheet
import com.example.ui.components.HistoryFullScreenDialog
import com.example.ui.components.ScientificQuickRow
import com.example.ui.components.StandardKeypad
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalCalculatorTokens
import com.example.viewmodel.CalculatorUiState
import com.google.firebase.auth.FirebaseUser

@Composable
fun CalculatorScreen(
    uiState: CalculatorUiState,
    currentUser: FirebaseUser?,
    themeMode: ThemeMode,
    historyState: UiState<List<HistoryItemUi>>,
    snackbarHostState: SnackbarHostState,
    onDigit: (String) -> Unit,
    onOperator: (String) -> Unit,
    onParenthesis: () -> Unit,
    onPercent: () -> Unit,
    onConstant: (String) -> Unit,
    onFunction: (String) -> Unit,
    onPower: () -> Unit,
    onFactorial: () -> Unit,
    onSquare: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEquals: () -> Unit,
    onToggleAngleMode: () -> Unit,
    onToggleScientificExpanded: () -> Unit,
    onToggleInverseMode: () -> Unit,
    onRecallExpression: (String) -> Unit,
    onRecallResult: (String) -> Unit,
    onDeleteHistoryItem: (String) -> Unit,
    onUpdateHistoryNote: (String, String) -> Unit,
    onClearHistory: () -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onSignedOut: () -> Unit,
    onCopyFeedback: () -> Unit,
) {
    val tokens = LocalCalculatorTokens.current
    val clipboardManager = LocalClipboardManager.current

    var showHistory by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    val syncedCount = (historyState as? UiState.Success)?.data?.size ?: 0

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = tokens.keypadBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
            )
        },
    ) { _ ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideLayout = maxWidth >= 600.dp && maxWidth > maxHeight

            if (isWideLayout) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DisplayPanel(
                            uiState = uiState,
                            currentUser = currentUser,
                            showOverflowMenu = showOverflowMenu,
                            onShowOverflowChange = { showOverflowMenu = it },
                            onOpenHistory = { showHistory = true },
                            onOpenAccount = { showAccountSheet = true },
                            onOpenThemeDialog = { showThemeDialog = true },
                            onClearHistory = onClearHistory,
                            onToggleAngleMode = onToggleAngleMode,
                            hasHistory = syncedCount > 0,
                            cornerRadiusBottom = 28.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                        ScientificQuickRow(
                            angleMode = uiState.angleMode,
                            isExpanded = true,
                            isInverseMode = uiState.isInverseMode,
                            onSqrt = { onFunction("√") },
                            onPi = { onConstant("π") },
                            onPower = onPower,
                            onFactorial = onFactorial,
                            onToggleExpand = onToggleScientificExpanded,
                            onToggleAngleMode = onToggleAngleMode,
                            onToggleInverse = onToggleInverseMode,
                            onFunction = onFunction,
                            onConstant = onConstant,
                            onSquare = onSquare,
                            showExpandChevron = false,
                        )
                    }

                    StandardKeypad(
                        onClear = onClear,
                        onParenthesis = onParenthesis,
                        onPercent = onPercent,
                        onOperator = onOperator,
                        onDigit = onDigit,
                        onBackspace = onBackspace,
                        onEquals = onEquals,
                        buttonSpacing = 10.dp,
                        fontSize = 26.sp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    DisplayPanel(
                        uiState = uiState,
                        currentUser = currentUser,
                        showOverflowMenu = showOverflowMenu,
                        onShowOverflowChange = { showOverflowMenu = it },
                        onOpenHistory = { showHistory = true },
                        onOpenAccount = { showAccountSheet = true },
                        onOpenThemeDialog = { showThemeDialog = true },
                        onClearHistory = onClearHistory,
                        onToggleAngleMode = onToggleAngleMode,
                        hasHistory = syncedCount > 0,
                        cornerRadiusBottom = 28.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(if (uiState.isScientificExpanded) 0.30f else 0.36f),
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(if (uiState.isScientificExpanded) 0.70f else 0.64f)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ScientificQuickRow(
                            angleMode = uiState.angleMode,
                            isExpanded = uiState.isScientificExpanded,
                            isInverseMode = uiState.isInverseMode,
                            onSqrt = { onFunction("√") },
                            onPi = { onConstant("π") },
                            onPower = onPower,
                            onFactorial = onFactorial,
                            onToggleExpand = onToggleScientificExpanded,
                            onToggleAngleMode = onToggleAngleMode,
                            onToggleInverse = onToggleInverseMode,
                            onFunction = onFunction,
                            onConstant = onConstant,
                            onSquare = onSquare,
                            showExpandChevron = true,
                        )

                        StandardKeypad(
                            onClear = onClear,
                            onParenthesis = onParenthesis,
                            onPercent = onPercent,
                            onOperator = onOperator,
                            onDigit = onDigit,
                            onBackspace = onBackspace,
                            onEquals = onEquals,
                            buttonSpacing = 10.dp,
                            fontSize = if (uiState.isScientificExpanded) 28.sp else 32.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }
                }
            }
        }
    }

    if (showHistory) {
        HistoryFullScreenDialog(
            isSignedIn = currentUser != null,
            historyState = historyState,
            onDismiss = { showHistory = false },
            onRecallExpression = onRecallExpression,
            onRecallResult = onRecallResult,
            onCopyResult = { value ->
                clipboardManager.setText(AnnotatedString(value))
                onCopyFeedback()
            },
            onDeleteItem = onDeleteHistoryItem,
            onUpdateNote = onUpdateHistoryNote,
            onClearAll = onClearHistory,
            onAuthSuccess = onAuthSuccess,
            onAuthError = onAuthError,
        )
    }

    if (showAccountSheet) {
        AccountBottomSheet(
            user = currentUser,
            syncedCount = syncedCount,
            onDismiss = { showAccountSheet = false },
            onAuthSuccess = onAuthSuccess,
            onAuthError = onAuthError,
            onSignedOut = onSignedOut,
        )
    }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentMode = themeMode,
            onSelect = { selected ->
                onThemeModeSelected(selected)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
        )
    }
}

@Composable
private fun DisplayPanel(
    uiState: CalculatorUiState,
    currentUser: FirebaseUser?,
    showOverflowMenu: Boolean,
    onShowOverflowChange: (Boolean) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenThemeDialog: () -> Unit,
    onClearHistory: () -> Unit,
    onToggleAngleMode: () -> Unit,
    hasHistory: Boolean,
    cornerRadiusBottom: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCalculatorTokens.current
    val expressionScroll = rememberScrollState()
    var dragDistance by remember { mutableFloatStateOf(0f) }

    val formattedExpression = remember(uiState.expression) {
        CalculatorEngine.formatExpressionForDisplay(uiState.expression)
    }

    LaunchedEffect(formattedExpression) {
        expressionScroll.animateScrollTo(expressionScroll.maxValue)
    }

    val expressionFontSize = when {
        formattedExpression.length <= 8 -> 62.sp
        formattedExpression.length <= 12 -> 48.sp
        formattedExpression.length <= 18 -> 38.sp
        else -> 32.sp
    }

    Surface(
        color = tokens.displayBackground,
        shape = RoundedCornerShape(
            topStart = 0.dp,
            topEnd = 0.dp,
            bottomStart = cornerRadiusBottom,
            bottomEnd = cornerRadiusBottom,
        ),
        modifier = modifier.pointerInput(Unit) {
            detectVerticalDragGestures(
                onDragStart = { dragDistance = 0f },
                onVerticalDrag = { _, dragAmount ->
                    dragDistance += dragAmount
                    if (dragDistance > 120f) {
                        dragDistance = 0f
                        onOpenHistory()
                    }
                },
                onDragEnd = { dragDistance = 0f },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Minimal Google Calculator Top Action Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.testTag("top_history_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = stringResource(R.string.cd_history),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        onClick = onToggleAngleMode,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.6f),
                        modifier = Modifier.testTag("top_angle_badge"),
                    ) {
                        Text(
                            text = uiState.angleMode.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Google Account / Sign-in button
                    IconButton(
                        onClick = onOpenAccount,
                        modifier = Modifier.testTag("top_account_button"),
                    ) {
                        if (currentUser != null) {
                            UserAvatar(
                                photoUrl = currentUser.photoUrl?.toString(),
                                displayName = currentUser.displayName
                                    ?: currentUser.email
                                    ?: "G",
                                size = 30.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.AccountCircle,
                                contentDescription = stringResource(R.string.cd_account),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { onShowOverflowChange(true) },
                            modifier = Modifier.testTag("top_overflow_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = stringResource(R.string.cd_more_options),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { onShowOverflowChange(false) },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_history)) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.History, contentDescription = null)
                                },
                                onClick = {
                                    onShowOverflowChange(false)
                                    onOpenHistory()
                                },
                                modifier = Modifier.testTag("menu_history_item"),
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_choose_theme)) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Contrast, contentDescription = null)
                                },
                                onClick = {
                                    onShowOverflowChange(false)
                                    onOpenThemeDialog()
                                },
                                modifier = Modifier.testTag("menu_theme_item"),
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            if (currentUser != null) R.string.menu_account else R.string.menu_sign_in
                                        )
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.AccountCircle, contentDescription = null)
                                },
                                onClick = {
                                    onShowOverflowChange(false)
                                    onOpenAccount()
                                },
                                modifier = Modifier.testTag("menu_account_item"),
                            )
                            if (hasHistory) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.menu_clear_history)) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null)
                                    },
                                    onClick = {
                                        onShowOverflowChange(false)
                                        onClearHistory()
                                    },
                                    modifier = Modifier.testTag("menu_clear_history_item"),
                                )
                            }
                        }
                    }
                }
            }

            // Expression & live result readout
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Bottom,
            ) {
                uiState.lastEvaluatedExpression?.takeIf { uiState.justEvaluated }?.let { prev ->
                    Text(
                        text = prev,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(bottom = 2.dp)
                            .testTag("display_previous_expression"),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(expressionScroll),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    SelectionContainer {
                        Text(
                            text = formattedExpression.ifEmpty { "0" },
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = expressionFontSize,
                                lineHeight = expressionFontSize * 1.12f,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = if (formattedExpression.isEmpty()) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            modifier = Modifier.testTag("display_expression"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                AnimatedContent(
                    targetState = Pair(uiState.errorReason, uiState.previewResult),
                    transitionSpec = {
                        fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith fadeOut()
                    },
                    label = "preview_result_transition",
                ) { (error, preview) ->
                    val displayText = when {
                        error != null -> errorMessageFor(error)
                        preview.isNotEmpty() -> preview
                        else -> ""
                    }
                    Text(
                        text = displayText,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = if (error != null) 22.sp else 30.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = if (error != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .testTag("display_preview"),
                    )
                }
            }

            // Bottom subtle pull-down handle bar for history (exact official Google Calculator detail)
            val pullDescription = stringResource(R.string.cd_pull_history)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .clickable(onClick = onOpenHistory)
                    .semantics {
                        contentDescription = pullDescription
                        role = Role.Button
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(tokens.dragHandle),
                )
            }
        }
    }
}

@Composable
private fun errorMessageFor(reason: CalcErrorReason): String = when (reason) {
    CalcErrorReason.DIVIDE_BY_ZERO -> stringResource(R.string.error_divide_zero)
    CalcErrorReason.FORMAT_ERROR -> stringResource(R.string.error_format)
    CalcErrorReason.DOMAIN_ERROR -> stringResource(R.string.error_domain)
    CalcErrorReason.OVERFLOW -> stringResource(R.string.error_overflow)
}

@Composable
private fun ThemeSelectionDialog(
    currentMode: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.theme_dialog_title)) },
        text = {
            Column {
                ThemeOptionRow(
                    label = stringResource(R.string.theme_system),
                    selected = currentMode == ThemeMode.SYSTEM,
                    onClick = { onSelect(ThemeMode.SYSTEM) },
                    testTag = "theme_option_system",
                )
                ThemeOptionRow(
                    label = stringResource(R.string.theme_light),
                    selected = currentMode == ThemeMode.LIGHT,
                    onClick = { onSelect(ThemeMode.LIGHT) },
                    testTag = "theme_option_light",
                )
                ThemeOptionRow(
                    label = stringResource(R.string.theme_dark),
                    selected = currentMode == ThemeMode.DARK,
                    onClick = { onSelect(ThemeMode.DARK) },
                    testTag = "theme_option_dark",
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun ThemeOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
