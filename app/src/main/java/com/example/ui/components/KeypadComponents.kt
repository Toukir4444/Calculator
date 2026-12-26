package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AngleMode
import com.example.domain.CalcKeyRole
import com.example.ui.theme.LocalCalculatorTokens

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpressiveCalcButton(
    label: String,
    role: CalcKeyRole,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    icon: ImageVector? = null,
    contentDesc: String = label,
    fontSize: TextUnit = 28.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    isActiveToggle: Boolean = false,
    testTag: String,
) {
    val tokens = LocalCalculatorTokens.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val baseContainer = when (role) {
        CalcKeyRole.DIGIT -> tokens.digitContainer
        CalcKeyRole.OPERATOR -> tokens.operatorContainer
        CalcKeyRole.CLEAR -> tokens.clearContainer
        CalcKeyRole.EQUALS -> tokens.equalsContainer
        CalcKeyRole.SCIENTIFIC -> if (isActiveToggle) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            tokens.scientificContainer
        }
    }

    val contentColor = when (role) {
        CalcKeyRole.DIGIT -> tokens.digitContent
        CalcKeyRole.OPERATOR -> tokens.operatorContent
        CalcKeyRole.CLEAR -> tokens.clearContent
        CalcKeyRole.EQUALS -> tokens.equalsContent
        CalcKeyRole.SCIENTIFIC -> if (isActiveToggle) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            tokens.scientificContent
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "calc_btn_scale",
    )

    val cornerRadius: Dp by animateDpAsState(
        targetValue = when {
            role == CalcKeyRole.SCIENTIFIC -> 20.dp
            isPressed -> 22.dp
            else -> 48.dp
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "calc_btn_corner",
    )

    val animatedBg: Color by animateColorAsState(
        targetValue = if (isPressed && role == CalcKeyRole.SCIENTIFIC) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            baseContainer
        },
        label = "calc_btn_bg",
    )

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(animatedBg)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = onLongClick?.let { longAction ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        longAction()
                    }
                },
            )
            .semantics {
                this.contentDescription = contentDesc
                this.role = Role.Button
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(26.dp),
            )
        } else {
            Text(
                text = label,
                color = contentColor,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = fontSize,
                    fontWeight = fontWeight,
                    lineHeight = fontSize * 1.1f,
                ),
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        }
    }
}

@Composable
fun ScientificQuickRow(
    angleMode: AngleMode,
    isExpanded: Boolean,
    isInverseMode: Boolean,
    onSqrt: () -> Unit,
    onPi: () -> Unit,
    onPower: () -> Unit,
    onFactorial: () -> Unit,
    onToggleExpand: () -> Unit,
    onToggleAngleMode: () -> Unit,
    onToggleInverse: () -> Unit,
    onFunction: (String) -> Unit,
    onConstant: (String) -> Unit,
    onSquare: () -> Unit,
    showExpandChevron: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExpressiveCalcButton(
                label = "√",
                role = CalcKeyRole.SCIENTIFIC,
                onClick = onSqrt,
                contentDesc = "Square root",
                fontSize = 22.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                testTag = "key_sqrt",
            )
            ExpressiveCalcButton(
                label = "π",
                role = CalcKeyRole.SCIENTIFIC,
                onClick = onPi,
                contentDesc = "Pi",
                fontSize = 22.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                testTag = "key_pi",
            )
            ExpressiveCalcButton(
                label = "^",
                role = CalcKeyRole.SCIENTIFIC,
                onClick = onPower,
                contentDesc = "Power",
                fontSize = 22.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                testTag = "key_power",
            )
            ExpressiveCalcButton(
                label = "!",
                role = CalcKeyRole.SCIENTIFIC,
                onClick = onFactorial,
                contentDesc = "Factorial",
                fontSize = 22.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                testTag = "key_factorial",
            )
            if (showExpandChevron) {
                Surface(
                    onClick = onToggleExpand,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("key_expand_scientific"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(
                                if (isExpanded) R.string.cd_collapse_scientific else R.string.cd_expand_scientific
                            ),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isExpanded || !showExpandChevron,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ExpressiveCalcButton(
                        label = if (angleMode == AngleMode.DEG) "DEG" else "RAD",
                        role = CalcKeyRole.SCIENTIFIC,
                        onClick = onToggleAngleMode,
                        contentDesc = "Toggle angle mode",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        isActiveToggle = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        testTag = "key_angle_mode",
                    )
                    ExpressiveCalcButton(
                        label = if (isInverseMode) "sin⁻¹" else "sin",
                        role = CalcKeyRole.SCIENTIFIC,
                        onClick = { onFunction(if (isInverseMode) "sin⁻¹(" else "sin(") },
                        contentDesc = if (isInverseMode) "Arc sine" else "Sine",
                        fontSize = 18.sp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        testTag = "key_sin",
                    )
                    ExpressiveCalcButton(
                        label = if (isInverseMode) "cos⁻¹" else "cos",
                        role = CalcKeyRole.SCIENTIFIC,
                        onClick = { onFunction(if (isInverseMode) "cos⁻¹(" else "cos(") },
                        contentDesc = if (isInverseMode) "Arc cosine" else "Cosine",
                        fontSize = 18.sp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        testTag = "key_cos",
                    )
                    ExpressiveCalcButton(
                        label = if (isInverseMode) "tan⁻¹" else "tan",
                        role = CalcKeyRole.SCIENTIFIC,
                        onClick = { onFunction(if (isInverseMode) "tan⁻¹(" else "tan(") },
                        contentDesc = if (isInverseMode) "Arc tangent" else "Tangent",
                        fontSize = 18.sp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        testTag = "key_tan",
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ExpressiveCalcButton(
                        label = "INV",
                        role = CalcKeyRole.SCIENTIFIC,
                        onClick = onToggleInverse,
                        contentDesc = "Inverse functions",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        isActiveToggle = isInverseMode,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        testTag = "key_inv",
                    )
                    ExpressiveCalcButton(
                        label = "e",
                        role = CalcKeyRole.SCIENTIFIC,
                        onClick = { onConstant("e") },
                        contentDesc = "Euler's number e",
                        fontSize = 20.sp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        testTag = "key_e",
                    )
                    ExpressiveCalcButton(
                        label = if (isInverseMode) "eˣ" else "ln",
                        role = CalcKeyRole.SCIENTIFIC,
                        onClick = { onFunction(if (isInverseMode) "e^(" else "ln(") },
                        contentDesc = if (isInverseMode) "e to the power of x" else "Natural logarithm",
                        fontSize = 19.sp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        testTag = "key_ln",
                    )
                    ExpressiveCalcButton(
                        label = if (isInverseMode) "10ˣ" else "log",
                        role = CalcKeyRole.SCIENTIFIC,
                        onClick = { onFunction(if (isInverseMode) "10^(" else "log(") },
                        contentDesc = if (isInverseMode) "10 to the power of x" else "Logarithm base 10",
                        fontSize = 19.sp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        testTag = "key_log",
                    )
                    ExpressiveCalcButton(
                        label = "x²",
                        role = CalcKeyRole.SCIENTIFIC,
                        onClick = onSquare,
                        contentDesc = "Square",
                        fontSize = 19.sp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        testTag = "key_square",
                    )
                }
            }
        }
    }
}

@Composable
fun StandardKeypad(
    onClear: () -> Unit,
    onParenthesis: () -> Unit,
    onPercent: () -> Unit,
    onOperator: (String) -> Unit,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onEquals: () -> Unit,
    buttonSpacing: Dp = 10.dp,
    fontSize: TextUnit = 30.sp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(buttonSpacing),
    ) {
        // Row 1: AC  ( )  %  ÷
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
        ) {
            ExpressiveCalcButton(
                label = "AC",
                role = CalcKeyRole.CLEAR,
                onClick = onClear,
                contentDesc = stringResource(R.string.cd_clear),
                fontSize = (fontSize.value * 0.85f).sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                testTag = "key_clear",
            )
            ExpressiveCalcButton(
                label = "( )",
                role = CalcKeyRole.OPERATOR,
                onClick = onParenthesis,
                contentDesc = "Parentheses",
                fontSize = (fontSize.value * 0.85f).sp,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                testTag = "key_paren",
            )
            ExpressiveCalcButton(
                label = "%",
                role = CalcKeyRole.OPERATOR,
                onClick = onPercent,
                contentDesc = "Percent",
                fontSize = fontSize,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                testTag = "key_percent",
            )
            ExpressiveCalcButton(
                label = "÷",
                role = CalcKeyRole.OPERATOR,
                onClick = { onOperator("÷") },
                contentDesc = "Divide",
                fontSize = (fontSize.value * 1.15f).sp,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                testTag = "key_divide",
            )
        }

        // Row 2: 7  8  9  ×
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
        ) {
            DigitButton("7", fontSize, onDigit, Modifier.weight(1f).fillMaxHeight())
            DigitButton("8", fontSize, onDigit, Modifier.weight(1f).fillMaxHeight())
            DigitButton("9", fontSize, onDigit, Modifier.weight(1f).fillMaxHeight())
            ExpressiveCalcButton(
                label = "×",
                role = CalcKeyRole.OPERATOR,
                onClick = { onOperator("×") },
                contentDesc = "Multiply",
                fontSize = (fontSize.value * 1.15f).sp,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                testTag = "key_multiply",
            )
        }

        // Row 3: 4  5  6  −
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
        ) {
            DigitButton("4", fontSize, onDigit, Modifier.weight(1f).fillMaxHeight())
            DigitButton("5", fontSize, onDigit, Modifier.weight(1f).fillMaxHeight())
            DigitButton("6", fontSize, onDigit, Modifier.weight(1f).fillMaxHeight())
            ExpressiveCalcButton(
                label = "−",
                role = CalcKeyRole.OPERATOR,
                onClick = { onOperator("−") },
                contentDesc = "Subtract",
                fontSize = (fontSize.value * 1.15f).sp,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                testTag = "key_subtract",
            )
        }

        // Row 4: 1  2  3  +
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
        ) {
            DigitButton("1", fontSize, onDigit, Modifier.weight(1f).fillMaxHeight())
            DigitButton("2", fontSize, onDigit, Modifier.weight(1f).fillMaxHeight())
            DigitButton("3", fontSize, onDigit, Modifier.weight(1f).fillMaxHeight())
            ExpressiveCalcButton(
                label = "+",
                role = CalcKeyRole.OPERATOR,
                onClick = { onOperator("+") },
                contentDesc = "Add",
                fontSize = (fontSize.value * 1.15f).sp,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                testTag = "key_add",
            )
        }

        // Row 5: 0  .  ⌫  =
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
        ) {
            DigitButton("0", fontSize, onDigit, Modifier.weight(1f).fillMaxHeight())
            ExpressiveCalcButton(
                label = ".",
                role = CalcKeyRole.DIGIT,
                onClick = { onDigit(".") },
                contentDesc = "Decimal point",
                fontSize = fontSize,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                testTag = "key_decimal",
            )
            ExpressiveCalcButton(
                label = "",
                icon = Icons.AutoMirrored.Outlined.Backspace,
                role = CalcKeyRole.DIGIT,
                onClick = onBackspace,
                onLongClick = onClear,
                contentDesc = stringResource(R.string.cd_backspace),
                modifier = Modifier.weight(1f).fillMaxHeight(),
                testTag = "key_backspace",
            )
            ExpressiveCalcButton(
                label = "=",
                role = CalcKeyRole.EQUALS,
                onClick = onEquals,
                contentDesc = stringResource(R.string.cd_equals),
                fontSize = (fontSize.value * 1.2f).sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                testTag = "key_equals",
            )
        }
    }
}

@Composable
private fun DigitButton(
    digit: String,
    fontSize: TextUnit,
    onDigit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ExpressiveCalcButton(
        label = digit,
        role = CalcKeyRole.DIGIT,
        onClick = { onDigit(digit) },
        contentDesc = digit,
        fontSize = fontSize,
        modifier = modifier,
        testTag = "key_digit_$digit",
    )
}
